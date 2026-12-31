package dev.softwarevault.lanternbound.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.softwarevault.lanternbound.game.audio.Audio;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.Bestiary;
import dev.softwarevault.lanternbound.game.content.LooseEnds;
import dev.softwarevault.lanternbound.game.content.Lucky;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.content.Secrets;
import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Pickup;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.scene.BookScene;
import dev.softwarevault.lanternbound.game.scene.EchoRainScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.scene.WelcomeBack;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.util.Rng;

/**
 * One play session inside the game window: scenes, the current save, the world. Runs on
 * a fixed 60 Hz tick so behaviour is the same at 60 or 240 frames per second.
 */
public final class Game {
	public static final float TICK = 1f / 60f;
	private static final int MAX_TICKS_PER_FRAME = 5;

	public final Core core;
	private final Atlas atlas;
	private final Font font;
	private final Ui ui;
	private final Input input = new Input();
	private final Script script;
	private Audio audio = Audio.SILENT;
	public final Rng rng = new Rng(System.nanoTime());
	private final List<Scene> scenes = new ArrayList<>();
	private final List<Scene> toAdd = new ArrayList<>();
	private double accumulator;
	private float time;
	private WorldScene world;
	private int[] lastView = {320, 180};

	Game(Core core) {
		this.core = core;
		this.atlas = core.atlas();
		this.font = new Font(atlas);
		this.ui = new Ui(atlas, font);
		this.script = Script.loadAll();
	}

	// --- services ---------------------------------------------------------------------

	public Atlas atlas() {
		return atlas;
	}

	public Font font() {
		return font;
	}

	public Ui ui() {
		return ui;
	}

	public Input input() {
		return input;
	}

	public Audio audio() {
		return mixer;
	}

	private static final float[] LOUD = {0, 0.3f, 0.62f, 1};
	/** What everybody plays through, so the volume in the settings counts for all of it. */
	private final Audio mixer = new Audio() {
		@Override
		public void play(String id, float volume, float pitch) {
			int level = settings().soundLevel;
			if (level > 0) {
				audio.play(id, volume * LOUD[level], pitch);
			}
		}

		@Override
		public boolean has(String id) {
			return audio.has(id);
		}

		@Override
		public void music(String track, int level) {
			audio.music(track, level);
		}
	};

	public void setAudio(Audio audio) {
		this.audio = audio == null ? Audio.SILENT : audio;
	}

	/**
	 * Starts a piece of music, or stops it for null. All music goes through here, so a song is
	 * noted in the songbook the first time it plays and the music setting always counts.
	 */
	public void music(String track) {
		int level = settings().musicLevel;
		if (track == null || level == 0) {
			audio.music(null, 0);
			return;
		}
		core.heard(track);
		audio.music(track, level);
	}

	public Script script() {
		return script;
	}

	public Settings settings() {
		return core.settings;
	}

	public float time() {
		return time;
	}

	public SaveGame save() {
		return core.active();
	}

	public WorldScene world() {
		return world;
	}

	public Hero hero() {
		return world != null && world.level() != null ? world.level().hero : null;
	}

	/** Today's date as a day number in the player's own time zone; boards and patrols reset with it. */
	public long day() {
		return java.time.Instant.ofEpochMilli(now()).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay();
	}

	public long now() {
		return core.platform.now();
	}

	// --- scene stack --------------------------------------------------------------------

	public void push(Scene s) {
		toAdd.add(s);
	}

	public void pop(Scene s) {
		if (scenes.remove(s)) {
			s.exit();
		}
		toAdd.remove(s);
	}

	/** Whether a scene is still on the stack (it may have closed itself). */
	public boolean showing(Scene s) {
		return scenes.contains(s);
	}

	public Scene top() {
		if (!toAdd.isEmpty()) {
			return toAdd.get(toAdd.size() - 1);
		}
		return scenes.isEmpty() ? null : scenes.get(scenes.size() - 1);
	}

	public <T extends Scene> T find(Class<T> type) {
		for (Scene s : scenes) {
			if (type.isInstance(s)) {
				return type.cast(s);
			}
		}
		for (Scene s : toAdd) {
			if (type.isInstance(s)) {
				return type.cast(s);
			}
		}
		return null;
	}

	public void clearScenes() {
		for (int i = scenes.size() - 1; i >= 0; i--) {
			scenes.get(i).exit();
		}
		scenes.clear();
		toAdd.clear();
		world = null;
	}

	private void flushAdds() {
		while (!toAdd.isEmpty()) {
			Scene s = toAdd.remove(0);
			scenes.add(s);
			if (s instanceof WorldScene w) {
				world = w;
			}
			s.enter();
		}
	}

	// --- the window opening and closing ---------------------------------------------

	/** True while the top scene wants typed text rather than key presses (name entry). */
	public boolean wantsText() {
		Scene top = top();
		return top != null && top.wantsText();
	}

	/** The right mouse button in a menu: one step back. */
	public void rightClick() {
		Scene top = top();
		if (top != null && top.rightClickLeaves()) {
			input.press(Input.Button.BACK);
			input.setHeld(Input.Button.BACK, false);
		}
	}

	/** The game window was opened. */
	public void open() {
		core.ensureAccount();
		input.releaseAll();
		if (scenes.isEmpty() && toAdd.isEmpty()) {
			push(new TitleScene(this));
		} else if (world != null && save() != null && !save().pending.isEmpty() && find(EchoRainScene.class) == null) {
			push(new EchoRainScene(this));
		}
		if (world != null) {
			world.resumed();
		}
	}

	/** The game window was closed (the session stays around for next time). */
	public void closed() {
		input.releaseAll();
		storePosition();
		core.saveActive(false);
		audio.music(null, 0);
	}

	/** Asks the platform to close the window. */
	public void requestClose() {
		core.platform.closeGame();
	}

	void accountChanged() {
		clearScenes();
	}

	/** The colours of the player's own Minecraft skin, or null while they are not known. */
	public int[] skinTones() {
		return core.skinTones();
	}

	// --- main loop ----------------------------------------------------------------------

	/** Advances by real elapsed time and draws one frame. */
	public void frame(double seconds, Canvas g) {
		lastView[0] = g.width();
		lastView[1] = g.height();
		accumulator += Math.min(seconds, 0.25);
		int ticks = 0;
		while (accumulator >= TICK && ticks < MAX_TICKS_PER_FRAME) {
			tick();
			accumulator -= TICK;
			ticks++;
		}
		if (ticks == MAX_TICKS_PER_FRAME) {
			accumulator = 0;
		}
		render(g, (float) (accumulator / TICK));
	}

	public void tick() {
		flushAdds();
		font.steady = settings().calm;
		input.beginTick(TICK);
		time += TICK;
		// tick from the top down until a scene pauses what's beneath it
		int lowest = scenes.size() - 1;
		while (lowest > 0 && !scenes.get(lowest).pausesBelow()) {
			lowest--;
		}
		List<Scene> snapshot = new ArrayList<>(scenes.subList(Math.max(0, lowest), scenes.size()));
		for (int i = snapshot.size() - 1; i >= 0; i--) {
			Scene s = snapshot.get(i);
			if (scenes.contains(s)) {
				s.tick(TICK);
			}
			// only the top scene gets keyboard presses
			if (i == snapshot.size() - 1) {
				input.consumeAll();
			}
		}
		flushAdds();
		playClock += TICK;
		if (playClock >= 1f) {
			playClock -= 1f;
			if (save() != null && world != null) {
				save().playSeconds++;
			}
		}
	}

	private float playClock;

	public void render(Canvas g, float alpha) {
		int first = scenes.size() - 1;
		while (first > 0 && !scenes.get(first).opaque()) {
			first--;
		}
		for (int i = Math.max(0, first); i < scenes.size(); i++) {
			LayoutProbe.layer = i;
			scenes.get(i).render(g, alpha);
		}
	}

	public int viewWidth() {
		return lastView[0];
	}

	public int viewHeight() {
		return lastView[1];
	}

	// --- starting and loading saves ----------------------------------------------------

	public SaveGame newGame(int slot, String name, SaveGame.Look look, boolean coop, java.util.function.Consumer<SaveGame> setup) {
		SaveGame s = new SaveGame();
		s.slot = slot;
		s.owner = core.account();
		s.ownerName = core.platform.accountName();
		s.seed = rng.nextLong();
		s.created = now();
		s.lastPlayed = now();
		s.hero.name = name;
		s.hero.look.copy(look);
		s.hero.give("honey_bread", 3);
		s.world.unlocked.add("hearthstead");
		if (coop) {
			s.coop = new SaveGame.Coop();
			s.coop.server = core.settings.coopServer;
			s.coop.coopId = Long.toString(rng.nextLong() & Long.MAX_VALUE, 36);
		}
		if (setup != null) {
			setup.accept(s);
		}
		core.setActive(s);
		core.saveActive(true);
		startWorld(s);
		world.runScene("prologue_start");
		return s;
	}

	/** Writes down what the story is in the middle of, as long as somebody is playing. */
	void noteTelling(SaveGame s) {
		if (world != null && scenes.contains(world) && s == save()) {
			s.world.telling = world.telling();
		}
	}

	public void continueGame(SaveGame s) {
		int away = WelcomeBack.days(s, now());
		if (!script().has(s.world.telling.split(" ")[0])) {
			s.world.telling = ""; // an update has taken those words out of the story
		}
		String telling = s.world.telling;
		if (telling.isEmpty()) {
			LooseEnds.takeBack(s, script(), core.quests);
		}
		core.setActive(s);
		startWorld(s);
		LooseEnds.End untold = telling.isEmpty() ? LooseEnds.find(s, script(), world.story()) : null;
		if (!telling.isEmpty()) {
			world.goOn(telling);
		} else if (untold != null) {
			if (!untold.region().equals(s.world.region)) {
				world.travel(untold.region(), "start");
			}
			world.afterTravel(untold.label());
		} else if (s.world.chapter == 0 && s.world.flags.stream().noneMatch(f -> f.startsWith("pro."))) {
			// the game was closed before Odile had said a word
			world.runScene("prologue_start");
		}
		BookScene notes = away > 0 ? WelcomeBack.book(this, away) : null;
		if (!s.pending.isEmpty()) {
			push(new EchoRainScene(this));
		}
		if (notes != null) {
			push(notes);
		}
		s.lastHere = now();
	}

	private void startWorld(SaveGame s) {
		clearScenes();
		world = new WorldScene(this);
		push(world);
		flushAdds();
		String region = Regions.exists(s.world.region) ? s.world.region : "hearthstead";
		if (s.world.x >= 0 && s.world.y >= 0) {
			world.load(region, null, s.world.x, s.world.y, s.world.facing);
		} else {
			world.load(region, "start", -1, -1, 0);
		}
		if (s.pending.isEmpty()) {
			world.fadeIn(); // not when there are echoes: they fall over the isle, and that wants to be seen
		}
	}

	/** Back to the title screen, saving first. */
	public void toTitle() {
		storePosition();
		core.saveActive(true);
		clearScenes();
		push(new TitleScene(this));
	}

	public void storePosition() {
		SaveGame s = save();
		if (s == null || world == null || world.level() == null || world.inArena()) {
			return;
		}
		Hero h = world.level().hero;
		if (h != null) {
			s.world.region = world.level().map.id;
			s.world.x = h.x;
			s.world.y = h.y;
			s.world.facing = h.facing;
			s.hero.hp = h.hp;
			s.hero.spark = Math.round(h.spark);
			s.lastHere = now();
		}
	}

	public SaveStore.Loaded loadSlot(int slot) {
		return core.store().load(slot);
	}

	public void deleteSlot(int slot) {
		SaveGame a = core.active();
		if (a != null && a.slot == slot) {
			core.setActive(null);
		}
		core.store().delete(slot);
		core.store().flush();
	}

	// --- progress -----------------------------------------------------------------------

	/** Adds experience, levelling up as many times as it covers. Returns levels gained. */
	public int giveExp(long amount) {
		SaveGame s = save();
		if (s == null || amount <= 0) {
			return 0;
		}
		s.hero.exp += amount;
		int gained = 0;
		while (s.hero.level < HeroStats.MAX_LEVEL && s.hero.exp >= HeroStats.expToNext(s.hero.level)) {
			s.hero.exp -= HeroStats.expToNext(s.hero.level);
			s.hero.level++;
			gained++;
		}
		if (s.hero.level >= HeroStats.MAX_LEVEL) {
			s.hero.exp = 0;
		}
		if (gained > 0) {
			Hero h = hero();
			if (h != null) {
				h.refresh();
				h.healFull();
			}
			s.stats.add("levels", gained);
		}
		core.markDirty();
		return gained;
	}

	public void giveItem(String id, int count) {
		SaveGame s = save();
		if (s == null || count == 0) {
			return;
		}
		if (id.equals("glimmers")) {
			s.hero.glimmers = Math.max(0, s.hero.glimmers + count);
		} else {
			s.hero.give(id, count);
		}
		core.markDirty();
	}

	/** Collects every echo waiting from SkyBlock. Returns what was collected for the scene to show. */
	public List<SaveGame.Reward> collectEchoes() {
		SaveGame s = save();
		List<SaveGame.Reward> out = new ArrayList<>();
		if (s == null) {
			return out;
		}
		out.addAll(s.pending);
		s.pending.clear();
		for (QuestState q : new ArrayList<>(s.quests.active)) {
			if (q.done) {
				s.quests.retire(q);
				QuestDef def = core.quests.get(q.id);
				if (def != null) {
					s.stats.add("quests." + def.rank.name().toLowerCase(Locale.ROOT), 1);
					s.stats.add("quests", 1);
					if (def.type == QuestDef.Type.STORY || def.type == QuestDef.Type.TALE) {
						s.world.flags.add("done." + def.id);
					}
				}
			}
		}
		for (SaveGame.Reward r : out) {
			s.hero.glimmers += r.glimmers;
			for (var e : r.items.entrySet()) {
				s.hero.give(e.getKey(), e.getValue());
			}
			if (r.lucky > 0) {
				// the chest lands beside the hero; if too many are already waiting, it pays in glimmers
				if (s.world.lucky.size() < Lucky.MAX_WAITING) {
					s.world.lucky.add(r.lucky);
				} else {
					s.hero.glimmers += Lucky.chestValue(r.lucky, s.hero.level);
				}
			}
		}
		if (!out.isEmpty()) {
			s.stats.add("echoes", out.size());
			s.diary.day(day()).add("lb.echoes", out.size());
		}
		core.markDirty();
		return out;
	}

	/**
	 * Remembers a secret as found, says so, and hands over a charm at the milestones. Returns
	 * false when it had been found before.
	 */
	public boolean findSecret(String id) {
		SaveGame s = save();
		Secrets.Secret secret = Secrets.get(id);
		if (s == null || secret == null || !s.world.flags.add(secret.flag())) {
			return false;
		}
		int found = Secrets.found(s.world.flags);
		audio.play("secret", 0.8f, 1f);
		String reward = Secrets.rewardAt(found);
		if (reward != null) {
			giveItem(reward, 1);
		}
		if (world != null) {
			String sub = secret.name() + "  (" + found + " of " + Secrets.total() + ")";
			world.banner("Secret found!", reward == null ? sub : sub + "  +" + Items.get(reward).name());
		}
		core.markDirty();
		return true;
	}

	/**
	 * Pays out every bestiary page that is full and hasn't been paid for: glimmers, the page's own
	 * charm (its foes take more from you from then on), and something to wear at the milestones.
	 * Returns how many pages that was.
	 */
	public int fillPages() {
		SaveGame s = save();
		if (s == null) {
			return 0;
		}
		int filled = 0;
		String last = "";
		String extra = "";
		int total = Bestiary.pages().size();
		for (Bestiary.Page p : Bestiary.pages()) {
			if (Bestiary.full(s, p) && s.world.flags.add(Bestiary.flag(p.region().id()))) {
				filled++;
				last = p.region().name();
				giveItem("glimmers", Bestiary.PAGE_GLIMMERS);
				String charm = Bestiary.charmAt(Bestiary.fullPages(s), total);
				if (charm != null) {
					giveItem(charm, 1);
					extra += " +" + Items.get(charm).name();
				}
			}
		}
		if (filled > 0) {
			core.markDirty();
			audio.play("page_full", 0.7f, 1f);
			if (world != null) {
				world.banner("Bestiary page full!", filled == 1
						? last + ": +" + Bestiary.PAGE_GLIMMERS + " glimmers, and its foes take 10% more from you." + extra
						: filled + " pages at once: +" + filled * Bestiary.PAGE_GLIMMERS + " glimmers." + extra);
			}
		}
		return filled;
	}

	/** Set on the title screen by the old code, and turned into a secret once a save is loaded. */
	public boolean oldCode;

	public void onEnemyKilled(Enemy e, dev.softwarevault.lanternbound.game.world.Level level) {
		SaveGame s = save();
		if (s == null) {
			return;
		}
		s.stats.add("kills", 1);
		s.stats.add("kills." + e.def.id(), 1);
		s.diary.day(day()).add("lb.kills", 1);
		if (s.stats.get("kills." + e.def.id()) == 1) {
			fillPages();
		}
		if (world != null) {
			world.enemyKilled(e);
		}
		if (e.minion) {
			return;
		}
		String where = level.region == null ? "" : level.region.id();
		core.deed(1, "kill:" + e.def.id(), "kill@" + where, e.def.elite() ? "elite@" + where : "", "kill",
				e.bounty.isEmpty() ? "" : "bounty:" + e.bounty);
		Hero h = level.hero;
		float fortune = h == null ? 0 : h.stats.fortune;
		int glimmers = (int) Mayors.glimmers(core.perk(), Math.max(1, Math.round((2 + e.lvl * 0.9f) * (e.def.elite() ? 4 : 1) * (1 + fortune))));
		int coins = Math.min(5, 1 + glimmers / 12);
		for (int i = 0; i < coins; i++) {
			int part = glimmers / coins + (i < glimmers % coins ? 1 : 0);
			level.add(new Pickup("glimmers", part, e.x, e.y, level.rng.range(-50f, 50f), level.rng.range(-40f, 30f)));
		}
		EnemyDef def = e.def;
		if (!def.drop().isEmpty() && level.rng.chance(def.dropChance())) {
			level.add(new Pickup(def.drop(), 1, e.x, e.y, level.rng.range(-40f, 40f), level.rng.range(-40f, 30f)));
		}
		if (level.rng.chance(def.elite() ? 0.35 : 0.035)) {
			String[] treats = {"honey_bread", "lantern_oil", "hearty_stew", "ember_tonic", "iron_draught", "swiftleaf"};
			level.add(new Pickup(treats[level.rng.nextInt(def.elite() ? treats.length : 2)], 1, e.x, e.y,
					level.rng.range(-40f, 40f), level.rng.range(-40f, 30f)));
		}
	}

	public void collect(Pickup p, dev.softwarevault.lanternbound.game.world.Level level) {
		if (p.item.equals("glimmers")) {
			giveItem("glimmers", p.amount);
			audio.play("coin", 0.35f, level.rng.range(1.0f, 1.25f));
			if (world != null) {
				world.tallyLoot("glimmers", p.amount);
			}
		} else {
			giveItem(p.item, p.amount);
			core.deed(p.amount, "loot:" + p.item);
			ItemDef def = Items.get(p.item);
			audio.play("pickup", 0.5f, 1f);
			// over the head of whoever picked it up, not across their face
			float x = level.hero == null ? p.x : level.hero.x;
			float y = level.hero == null ? p.y : level.hero.y;
			level.fx.gain(x, y - 36, def == null ? p.item : def.name(), p.amount, 0xFFB4D86B, 1.0f);
			if (world != null) {
				world.tallyLoot(p.item, p.amount);
			}
		}
	}

	public RegionDef region() {
		return world != null && world.level() != null ? world.level().region : null;
	}
}
