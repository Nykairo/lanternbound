package dev.softwarevault.lanternbound.game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.Graves;
import dev.softwarevault.lanternbound.game.content.Lucky;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.content.Pets;
import dev.softwarevault.lanternbound.game.content.QuestTable;
import dev.softwarevault.lanternbound.game.content.Statue;
import dev.softwarevault.lanternbound.game.content.Trophies;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.look.SkinTones;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.quest.Quests;
import dev.softwarevault.lanternbound.game.quest.Sky;
import dev.softwarevault.lanternbound.game.save.Diary;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.skyblock.Election;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyblockTracker;
import dev.softwarevault.lanternbound.game.skyblock.Zones;
import dev.softwarevault.lanternbound.game.util.Json;

/**
 * The part of Lanternbound that runs all the time, even with the game window closed:
 * it keeps the active save loaded, listens to SkyBlock, ticks quests forward and queues
 * the little notices the HUD shows.
 */
public final class Core {
	private static final long ASK_FOR_SKILLS = 25_000;
	private static final long AUTOSAVE_MS = 30_000;
	/** The mayor only changes once a SkyBlock year, so a look every few hours is plenty. */
	private static final long ELECTION_REFRESH = 6 * 3_600_000L;
	private static final long ELECTION_RETRY = 15 * 60_000L;
	private static final int GOLD = 0xFFFFE07A;

	/** A bit of news for the card over Minecraft; {@code icon} is a sprite and {@code sound} may be empty. */
	public record Notice(String title, String detail, int color, String sound, String icon) {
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
	private Atlas atlas;
	private final AccountData accountData = new AccountData();
	/** A freshly read skin, handed over by the platform's loader thread. */
	private volatile ReadSkin readSkin;

	private record ReadSkin(UUID account, String key, int[] tones) {
	}

	/** Who runs SkyBlock, as last read from the Hypixel API; null until it has been read once. */
	private Election election;
	private long nextElectionFetch;
	/** A fresh reply from the API, handed over by the download thread. */
	private volatile String electionReply;
	private boolean electionWarned;
	/** When the time spent on SkyBlock was last written in the diary. */
	private long skyMinute;
	/** The profile the running quests were last looked over for, and how much was known then. */
	private SkyProfile fittedFor;
	private int fittedAt = -1;
	private long fittedCheck;
	/** Since when somebody has been up there without the game knowing all their skills; asked for once per session. */
	private long skillsMissingSince = -1;
	private boolean askedForSkills;

	public Core(Platform platform) {
		this.platform = platform;
		this.settings = Settings.load(platform.dataDir());
		this.quests = QuestTable.build();
		this.tracker = new SkyblockTracker(this::onEvent, accountData::sky);
		loadElection();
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
				active.quests.mend(quests, sky());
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

	/** Notes a piece of music in the songbook; true when it was not in there yet. */
	public boolean heard(String track) {
		return account != null && accountData.hear(track);
	}

	/** Every piece of music this account has heard, by track name. */
	public Set<String> songs() {
		return accountData.songs();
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
		if (save != null) {
			save.quests.mend(quests, sky());
		}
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
		if (game != null) {
			game.noteTelling(active);
		}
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
		String reply = electionReply;
		if (reply != null) {
			electionReply = null;
			electionArrived(reply, now);
		}
		if (settings.mayorNews && now >= nextElectionFetch) {
			nextElectionFetch = now + ELECTION_RETRY;
			platform.fetch(Election.URL, text -> electionReply = text);
		}
		if (now - fittedCheck >= 2_000) {
			fittedCheck = now;
			refit();
			askForSkills(now);
		}
		if (now - skyMinute >= 60_000) {
			skyMinute = now;
			SaveGame save = active;
			if (save != null && !save.retired && tracker.onSkyblock()) {
				save.diary.day(today(now)).add("minutes", 1);
				markDirty();
			}
		}
	}

	// --- fitting quests to the player ---------------------------------------------------

	/** What is known about the player on the SkyBlock profile they play, or played last. */
	public SkyProfile skyProfile() {
		return accountData.sky(tracker.profile());
	}

	/** Everything a quest goes by when it is handed out right now. */
	public Sky sky() {
		long now = platform.now();
		boolean workshop = Festival.active(now, ZoneId.systemDefault()).contains(Festival.WINTER);
		return new Sky(skyProfile(), workshop, diana(), settings.challenge);
	}

	/** Diana's burrows can only be dug while she is mayor or minister with that perk. */
	private int diana() {
		Election e = election();
		if (e == null || e.id().equals("jerry")) {
			return -1;
		}
		String ritual = "Mythological Ritual";
		return e.perks().contains(ritual) || ritual.equals(e.ministerPerk()) ? 1 : 0;
	}

	/** Whenever something new is known about the player, running quests that no longer suit them are put right. */
	private void refit() {
		SkyProfile me = skyProfile();
		if (me == fittedFor && me.version() == fittedAt) {
			return;
		}
		boolean first = me.known() && me.went("greeted");
		fittedFor = me;
		fittedAt = me.version();
		SaveGame save = active;
		if (save == null || save.retired) {
			return;
		}
		if (first) {
			notice(new Notice("Your quests know you now", me.standing().label + " up in the sky. They'll ask for what suits you.", GOLD, "quest_done", "ui.tab.skyblock"));
		}
		for (QuestState q : save.quests.mend(quests, sky())) {
			QuestDef def = quests.get(q.id);
			notice(new Notice("A quest was rewritten", def.title + " asked for something you can't do any more", GOLD, "quest_new", "ui.icon.rank" + def.rank.ordinal()));
		}
		markDirty();
	}

	/** Only the skills menu says for every skill how high it is and whether it can go higher, so somebody has to open it once. */
	private void askForSkills(long now) {
		SaveGame save = active;
		if (askedForSkills || save == null || save.retired) {
			return;
		}
		if (!tracker.onSkyblock() || skyProfile().knownSkills() >= Skill.MAIN.size()) {
			skillsMissingSince = -1;
			return;
		}
		if (skillsMissingSince < 0) {
			skillsMissingSince = now;
		} else if (now - skillsMissingSince >= ASK_FOR_SKILLS) {
			askedForSkills = true;
			notice(new Notice("Open your skills once", "Type /skills and your quests know what you can still gain", GOLD, "quest_new", "ui.tab.skyblock"));
		}
	}

	/** Trades the jobs of a running quest for others just as hard. False if there is nothing to trade. */
	public boolean trade(QuestState q) {
		QuestDef def = quests.get(q.id);
		if (def == null || active == null || !active.quests.trade(q, def, sky())) {
			return false;
		}
		markDirty();
		return true;
	}

	// --- the SkyBlock mayor -------------------------------------------------------------

	private Path electionFile() {
		return platform.dataDir().resolve("mayor.json");
	}

	private void loadElection() {
		try {
			Path f = electionFile();
			if (Files.exists(f)) {
				election = Election.fromJson(Json.parseObject(Files.readString(f, StandardCharsets.UTF_8)));
			}
		} catch (IOException | RuntimeException e) {
			election = null;
		}
		long now = platform.now();
		if (election != null && election.serving(now)) {
			nextElectionFetch = Math.min(election.fetched() + ELECTION_REFRESH, election.termEnd() + 60_000);
		}
	}

	private void electionArrived(String reply, long now) {
		try {
			election = Election.parse(reply, now);
		} catch (IllegalArgumentException e) {
			if (!electionWarned) {
				electionWarned = true;
				platform.warn("Lanternbound could not read the SkyBlock election", e);
			}
			return;
		}
		// look again after a while, and right after the next election ends
		nextElectionFetch = Math.max(now + 60_000, Math.min(now + ELECTION_REFRESH, election.termEnd() + 60_000));
		try {
			Files.createDirectories(platform.dataDir());
			Files.writeString(electionFile(), Json.writePretty(election.toJson()), StandardCharsets.UTF_8);
		} catch (IOException e) {
			// it will simply be read again next time
		}
	}

	/** The mayor in office right now, or null when unknown, out of date or switched off in the settings. */
	public Election election() {
		Election e = election;
		return settings.mayorNews && e != null && e.serving(platform.now()) ? e : null;
	}

	/** The office whose perk counts right now (for Jerry, whoever's turn it is), or null. */
	public Mayors.Office office() {
		Election e = election();
		return e == null ? null : Mayors.acting(e, platform.now());
	}

	public Mayors.Perk perk() {
		Mayors.Office o = office();
		return o == null ? Mayors.Perk.NONE : o.perk();
	}

	/** Lets tests hand in an election as if it had just been downloaded. */
	public void electionReply(String json) {
		electionArrived(json, platform.now());
	}

	/** Today's date as a day number in the player's own time zone. */
	public static long today(long now) {
		return Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay();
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

	/** Everything done up there says something about what the player can do. */
	private void learn(SbEvent e) {
		SkyProfile me = skyProfile();
		switch (e) {
			case SbEvent.SlayerKill k -> {
				SkyProfile.Slayer s = SkyProfile.Slayer.of(Goal.slayerFamily(k.boss()));
				if (s != null && k.tier() > 0) {
					me.beat(s, k.tier());
				}
			}
			case SbEvent.DungeonClear d -> me.raise(SkyProfile.Stat.FLOOR, Goal.floor(d.floor()));
			case SbEvent.KuudraKill k -> me.raise(SkyProfile.Stat.KUUDRA, k.tier());
			case SbEvent.IslandEnter i -> {
				if (i.island() != Island.UNKNOWN) {
					me.went(i.island().name());
				}
			}
			case SbEvent.AreaEnter a -> {
				if (Zones.known(a.area()) && Zones.islandOf(a.area()) == a.island()) {
					me.went(Zones.key(a.area()));
				}
			}
			case SbEvent.SoulFound f -> {
				if (f.enigma() && me.stat(SkyProfile.Stat.ENIGMA) >= 0) {
					me.raise(SkyProfile.Stat.ENIGMA, me.stat(SkyProfile.Stat.ENIGMA) + 1);
				}
			}
			default -> {
			}
		}
	}

	private void onEvent(SbEvent e) {
		learn(e);
		SaveGame save = active;
		if (save == null || save.retired) {
			return;
		}
		long now = platform.now();
		if (e instanceof SbEvent.PetOut p) {
			petOut(save, p.name());
			return;
		}
		if (e instanceof SbEvent.Coins c) {
			coins(save, c.total());
			return;
		}
		if (e instanceof SbEvent.SkillXp xp) {
			save.stats.add("sb.xp." + xp.skill().name().toLowerCase(Locale.ROOT), Math.round(xp.amount()));
		} else if (!(e instanceof SbEvent.AreaEnter)) {
			save.stats.add("sb." + e.getClass().getSimpleName().toLowerCase(Locale.ROOT), 1);
		}
		write(save.diary.day(today(now)), e);
		List<QuestState> finished = save.quests.onEvent(e, quests, now);
		if (Mayors.doubles(perk(), e)) {
			// the mayor's perk: this sort of thing counts twice this year
			List<QuestState> more = save.quests.onEvent(e, quests, now);
			if (!more.isEmpty()) {
				finished = new ArrayList<>(finished);
				finished.addAll(more);
			}
		}
		reward(save, finished);
		if (e instanceof SbEvent.RareDrop drop) {
			lucky(save, drop, now);
		}
		if (e instanceof SbEvent.Death death) {
			fell(save, death, now);
		}
		SaveGame.Trophy trophy = Trophies.earned(save, e, now);
		if (trophy != null) {
			save.trophies.add(trophy);
			notice(new Notice("One for the shelf!", Lucky.shorten(trophy.title()), GOLD, "trophy", "trophy.cup_gold"));
		}
		markDirty();
	}

	/** The pet that is out up there tags along down here, and goes when it is put away. */
	private void petOut(SaveGame save, String name) {
		if (name.isEmpty()) {
			save.world.marks.remove("pet");
		} else {
			save.world.marks.put("pet", name);
			if (save.world.flags.add("pet.first")) {
				notice(new Notice("Somebody followed you down", "It's " + Pets.of(name).what() + "!", GOLD, "quest_done", "ui.tab.beasts"));
			}
		}
		markDirty();
	}

	/** Lanternvale puts up a statue once there are enough coins, and never takes it down again. */
	private void coins(SaveGame save, long total) {
		int tier = Statue.tier(total);
		if (tier > Statue.standing(save)) {
			save.world.marks.put("statue", Integer.toString(tier));
			save.world.marks.remove("statue.seen");
			notice(new Notice("News from Lanternvale", Statue.news(tier), GOLD, "quest_done_big", "ui.icon.glimmer"));
			markDirty();
		}
	}

	private void fell(SaveGame save, SbEvent.Death death, long now) {
		Graves.dig(save, death.cause(), death.island() == Island.UNKNOWN ? "" : death.island().label, now);
		if (save.world.visited.contains("ossuary") && save.world.flags.add("grave.first")) {
			notice(new Notice("A small stone was laid", "The Ossuary keeps count of your falls now", 0xFFB9B4D0, "quest_done", "p.little_stone_a"));
		}
	}

	/** Notes the event on today's page of the shadow's diary. */
	private static void write(Diary.Day d, SbEvent e) {
		switch (e) {
			case SbEvent.SkillXp x -> d.add("hits." + x.skill().name().toLowerCase(Locale.ROOT), x.count());
			case SbEvent.SkillLevelUp l -> d.levels.add(l.skill().label);
			case SbEvent.SeaCreature c -> {
				d.add("sea", 1);
				if (c.rarity().ordinal() >= SbEvent.Rarity.LEGENDARY.ordinal()) {
					d.add("sea.big", 1);
				}
			}
			case SbEvent.TrophyFish t -> d.add("trophy", 1);
			case SbEvent.RareDrop r -> {
				d.add("drops", 1);
				int tier = Lucky.tier(r);
				if (tier >= d.dropTier) {
					d.drop = Lucky.dropName(r.text());
					d.dropTier = tier;
				}
			}
			case SbEvent.SlayerKill k -> d.add("slayer", 1);
			case SbEvent.DungeonClear c -> d.add("dungeon", 1);
			case SbEvent.DungeonScore s -> {
				if (s.rank().startsWith("S")) {
					d.add("dungeon.s", 1);
				}
			}
			case SbEvent.Commission c -> d.add("commission", 1);
			case SbEvent.Visitor v -> d.add("visitor", 1);
			case SbEvent.PestKill p -> d.add("pest", 1);
			case SbEvent.GoldenGoblin g -> d.add("goblin", 1);
			case SbEvent.Burrow b -> d.add("burrow", 1);
			case SbEvent.DragonKill k -> d.add("dragon", 1);
			case SbEvent.KuudraKill k -> d.add("kuudra", 1);
			case SbEvent.SoulFound f -> d.add("soul", 1);
			case SbEvent.IslandEnter i -> {
				if (i.island() != Island.UNKNOWN) {
					d.islands.add(i.island().label);
				}
			}
			case SbEvent.Death x -> d.add("deaths", 1);
			case SbEvent.AreaEnter a -> {
			}
			case SbEvent.PetOut p -> {
			}
			case SbEvent.Coins c -> {
			}
		}
	}

	/**
	 * A rare drop up there comes down as a golden echo with a chest of its own. Plain rare
	 * drops are common in some grinds, so only the first few a day turn golden.
	 */
	private void lucky(SaveGame save, SbEvent.RareDrop drop, long now) {
		int tier = Lucky.tier(drop);
		long day = today(now);
		if (save.stats.get("lucky.day") != day) {
			save.stats.counters.put("lucky.day", day);
			save.stats.counters.put("lucky.today", 0L);
			save.stats.counters.put("lucky.rare", 0L);
		}
		if (save.stats.get("lucky.today") >= Lucky.PER_DAY || tier == 1 && save.stats.get("lucky.rare") >= Lucky.RARE_PER_DAY) {
			return;
		}
		save.stats.add("lucky.today", 1);
		save.stats.add("lucky", 1);
		if (tier == 1) {
			save.stats.add("lucky.rare", 1);
		}
		SaveGame.Reward r = new SaveGame.Reward();
		r.title = Lucky.dropName(drop.text());
		r.lucky = tier;
		r.rank = Math.min(4, tier);
		r.exp = Mayors.echoExp(perk(), Lucky.exp(tier, save.hero.level));
		save.pending.add(r);
		notice(new Notice("Lucky echo!", Lucky.NAMES[tier] + ": " + r.title, GOLD, tier >= 3 ? "lucky_big" : "lucky", "p.lucky_chest"));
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
			Mayors.Perk perk = perk();
			long exp = def.exp;
			long glimmers = def.glimmers;
			if (def.type == QuestDef.Type.FESTIVAL) {
				// a festival comes round for everyone, so its notice grows with the hero
				exp = Math.max(exp, Math.round(HeroStats.expToNext(Math.min(save.hero.level, HeroStats.MAX_LEVEL - 1)) * 0.15));
				glimmers = Math.max(glimmers, save.hero.level * 12L);
			}
			r.exp = Mayors.echoExp(perk, exp);
			r.glimmers = Mayors.glimmers(perk, glimmers);
			r.items.putAll(def.items);
			save.pending.add(r);
			String head = def.deedsOnly() ? "Quest done!" : "Echo gathered!";
			notice(new Notice(head, def.title, def.rank.color, def.rank.ordinal() >= 3 ? "quest_done_big" : "quest_done",
					def.deedsOnly() ? "ui.icon.rank" + def.rank.ordinal() : "fx.echo_orb"));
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
		if (tracker.island() != Island.UNKNOWN) {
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

	/** The level of a skill on the SkyBlock profile being played, or -1. */
	public int skillLevel(Skill skill) {
		return skyProfile().skill(skill);
	}

	/** The game's pictures, read once for the game itself and the overlay on Minecraft's screen. */
	public Atlas atlas() {
		if (atlas == null) {
			atlas = Atlas.load();
		}
		return atlas;
	}

	public Game game() {
		if (game == null) {
			game = new Game(this);
		}
		return game;
	}
}
