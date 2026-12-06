package dev.softwarevault.lanternbound.game;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import dev.softwarevault.lanternbound.game.content.QuestTable;
import dev.softwarevault.lanternbound.game.look.SkinTones;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.quest.Quests;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.SkyblockTracker;

/**
 * The part of Lanternbound that runs all the time, even with the game window closed:
 * it keeps the active save loaded, listens to SkyBlock, ticks quests forward and queues
 * the little notices the HUD shows.
 */
public final class Core {
	private static final long AUTOSAVE_MS = 30_000;

	public record Notice(String title, String detail, int color, String sound) {
	}

	public final Platform platform;
	public final Settings settings;
	public final Quests quests;
	public final SkyblockTracker tracker;
	private SaveStore store;
	private UUID account;
	private SaveGame active;
	private boolean dirty;
	private long lastSave;
	private long lastAccountSave;
	private final Deque<Notice> notices = new ArrayDeque<>();
	private Game game;
	private final AccountData accountData = new AccountData();
	/** A freshly read skin, handed over by the platform's loader thread. */
	private volatile ReadSkin readSkin;

	private record ReadSkin(UUID account, String key, int[] tones) {
	}

	public Core(Platform platform) {
		this.platform = platform;
		this.settings = Settings.load(platform.dataDir());
		this.quests = QuestTable.build();
		this.tracker = new SkyblockTracker(this::onEvent);
	}

	/** Makes sure saves belong to the account that is signed in right now. */
	public void ensureAccount() {
		UUID now = platform.accountId();
		if (now == null || now.equals(account)) {
			return;
		}
		if (store != null) {
			saveActive(true);
			if (accountData.changed()) {
				accountData.save(store.folder());
			}
			store.close();
		}
		account = now;
		store = new SaveStore(platform.dataDir(), now, e -> platform.warn("Lanternbound could not save", e));
		accountData.load(store.folder());
		readSkinOf(now);
		active = null;
		int slot = accountData.activeSlot;
		if (slot >= 0 && slot < SaveStore.SLOTS) {
			SaveStore.Loaded l = store.load(slot);
			if (l.save() != null && !l.save().retired) {
				active = l.save();
			}
		}
		if (game != null) {
			game.accountChanged();
		}
	}

	/**
	 * The colours of the player's own skin, or null while they are not known. They come from
	 * the last time the skin was read, so the hero wears them from the very first frame, and
	 * are read again once per session in case the skin changed.
	 */
	public int[] skinTones() {
		return accountData.skinTones();
	}

	private void readSkinOf(UUID who) {
		platform.loadSkin(accountData.skinKey(), (key, image) -> {
			try {
				readSkin = new ReadSkin(who, key, SkinTones.of(image));
			} catch (RuntimeException e) {
				platform.warn("Lanternbound could not read the skin", e);
			}
		});
	}

	public SaveStore store() {
		ensureAccount();
		return store;
	}

	public UUID account() {
		return account;
	}

	public SaveGame active() {
		return active;
	}

	/** Makes a save the one SkyBlock progress counts toward. */
	public void setActive(SaveGame save) {
		if (active != null && active != save) {
			saveActive(true);
		}
		active = save;
		accountData.activeSlot = save == null ? -1 : save.slot;
		accountData.save(store.folder());
		lastAccountSave = platform.now();
	}

	public void markDirty() {
		dirty = true;
	}

	public void saveActive(boolean immediate) {
		if (active == null || store == null) {
			return;
		}
		active.lastPlayed = platform.now();
		if (immediate) {
			try {
				store.saveNow(active);
			} catch (java.io.IOException e) {
				platform.warn("Lanternbound could not save", e);
			}
		} else {
			store.saveAsync(active);
		}
		dirty = false;
		lastSave = platform.now();
	}

	/** Called every client tick (20 per second). Keeps this cheap. */
	public void clientTick() {
		ensureAccount();
		ReadSkin read = readSkin;
		if (read != null) {
			readSkin = null;
			if (read.account().equals(account)) {
				accountData.skin(read.key(), read.tones());
			}
		}
		long now = platform.now();
		if (dirty && now - lastSave > AUTOSAVE_MS) {
			saveActive(false);
		}
		if (accountData.changed() && store != null && now - lastAccountSave > AUTOSAVE_MS) {
			accountData.save(store.folder());
			lastAccountSave = now;
		}
	}

	public void shutdown() {
		saveActive(true);
		if (store != null) {
			if (accountData.changed()) {
				accountData.save(store.folder());
			}
			store.close();
		}
	}

	// --- SkyBlock ---------------------------------------------------------------------

	private void onEvent(SbEvent e) {
		SaveGame save = active;
		if (save == null || save.retired) {
			return;
		}
		long now = platform.now();
		if (e instanceof SbEvent.SkillXp xp) {
			save.stats.add("sb.xp." + xp.skill().name().toLowerCase(java.util.Locale.ROOT), Math.round(xp.amount()));
		} else if (!(e instanceof SbEvent.AreaEnter)) {
			save.stats.add("sb." + e.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT), 1);
		}
		reward(save, save.quests.onEvent(e, quests, now));
		markDirty();
	}

	/**
	 * Something done in Lanternbound itself that quests may be waiting for: a foe beaten, a
	 * lamp lit, a patrol held, a word passed on. Every key is offered to every deed goal.
	 */
	public void deed(int amount, String... keys) {
		SaveGame save = active;
		if (save == null || save.retired || amount <= 0) {
			return;
		}
		List<QuestState> finished = save.quests.onDeed(quests, platform.now(), amount, keys);
		reward(save, finished);
		if (!finished.isEmpty()) {
			markDirty();
		}
	}

	/** Queues the echoes for quests that just finished; the game window rains them down later. */
	private void reward(SaveGame save, List<QuestState> finished) {
		for (QuestState q : finished) {
			QuestDef def = quests.get(q.id);
			if (def == null) {
				continue;
			}
			SaveGame.Reward r = new SaveGame.Reward();
			r.quest = def.id;
			r.title = def.title;
			r.rank = def.rank.ordinal();
			r.exp = def.exp;
			r.glimmers = def.glimmers;
			r.items.putAll(def.items);
			save.pending.add(r);
			String head = def.deedsOnly() ? "Quest done!" : "Echo gathered!";
			notice(new Notice(head, def.title, def.rank.color, def.rank.ordinal() >= 3 ? "quest_done_big" : "quest_done"));
		}
	}

	/** Looks again at every quest of a save, e.g. after a partner's progress came in from their card. */
	public void recheck(SaveGame save) {
		if (save == null || save.retired) {
			return;
		}
		List<QuestState> finished = save.quests.recheck(quests, platform.now());
		if (!finished.isEmpty()) {
			reward(save, finished);
			markDirty();
		}
	}

	/**
	 * Tells freshly taken quests where the player already stands in SkyBlock, so "set foot
	 * in the Wizard Tower" counts even if they are standing in it.
	 */
	public void locateNow() {
		if (!tracker.onSkyblock()) {
			return;
		}
		if (tracker.island() != dev.softwarevault.lanternbound.game.skyblock.Island.UNKNOWN) {
			onEvent(new SbEvent.IslandEnter(tracker.island()));
		}
		if (!tracker.area().isEmpty()) {
			onEvent(new SbEvent.AreaEnter(tracker.island(), tracker.area()));
		}
	}

	/** Lets tests and the debug command feed events directly. */
	public void inject(SbEvent e) {
		onEvent(e);
	}

	public void notice(Notice n) {
		if (notices.size() < 12) {
			notices.add(n);
		}
	}

	public Notice pollNotice() {
		return notices.poll();
	}

	/** Levels known for the current SkyBlock profile, used to size skill quests. */
	public int skillLevel(dev.softwarevault.lanternbound.game.skyblock.Skill skill) {
		int live = tracker.level(skill);
		if (live >= 0) {
			accountData.remember(tracker.profile(), skill, live);
			return live;
		}
		return accountData.recall(tracker.profile(), skill);
	}

	public Game game() {
		if (game == null) {
			game = new Game(this);
		}
		return game;
	}

	public boolean gameStarted() {
		return game != null;
	}
}
