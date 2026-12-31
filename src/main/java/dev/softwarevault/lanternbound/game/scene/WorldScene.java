package dev.softwarevault.lanternbound.game.scene;

import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.arena.Arena;
import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.content.Birthday;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Companion;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Pet;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;
import dev.softwarevault.lanternbound.game.story.StoryHost;
import dev.softwarevault.lanternbound.game.world.Festoons;
import dev.softwarevault.lanternbound.game.world.Lamps;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.PropInstance;
import dev.softwarevault.lanternbound.game.world.Props;
import dev.softwarevault.lanternbound.game.world.Wash;

/** Walking around a region: talking, reading signs, finding exits. Hosts patrols and bosses too. */
public final class WorldScene extends Scene {
	private static final Map<String, MapData> MAPS = new HashMap<>();

	/** Something the hero can press interact on. */
	public record Spot(String type, float x, float y, String id, String data) {
	}

	private Level level;
	private RegionDef region;
	private final List<Spot> spots = new ArrayList<>();
	private final List<MapData.Thing> exits = new ArrayList<>();
	private final List<MapData.Thing> triggers = new ArrayList<>();
	private final Map<Npc, String[]> npcRules = new LinkedHashMap<>();
	private final StoryHost story;
	private final Hud hud;
	private final Sideshow side;
	private final Locals locals = new Locals(this);
	private final Soundscape soundscape = new Soundscape(this);
	private final Pursuit pursuit;
	private Arena arena;
	private Level overworld;
	private final Banner banner = new Banner();
	/** Where a scene has turned the camera to: x, y and how far. Null when it just goes along with the talking. */
	public float[] camera;
	/** A scene of the story is playing: black bars above and below, and how far they have come in. */
	private boolean cinema;
	private float bars;
	/** How dark it is in front of the world, 0 to 1. A picture that starts in the dark sets it, and it lifts by itself. */
	float veil;
	/** How far the bars and lists of the hero have slid out of the way, 0 to 1. */
	private float aside;
	private Object focus;
	/** How tall the black bars are. */
	private static final int BAR = 15;
	private float markerClock;
	private float sagaClock = 2;
	private float exitCooldown;
	private final Map<String, Integer> loot = new LinkedHashMap<>();
	private Companion partner;
	/** Props that come and go with the story, like a gate that stands open once its keeper is beaten. */
	private static final class StoryProp {
		final MapData.Thing thing;
		PropInstance shown;

		StoryProp(MapData.Thing thing, PropInstance shown) {
			this.thing = thing;
			this.shown = shown;
		}
	}

	private final List<StoryProp> storyProps = new ArrayList<>();

	/** Lamps and things to use that wait for the story, like candles nobody has asked you to light yet. */
	private static final class StorySpot {
		final MapData.Thing thing;
		final float x;
		final float y;
		final String cond;
		Spot spot;
		boolean placed;

		StorySpot(MapData.Thing thing, float x, float y, String cond) {
			this.thing = thing;
			this.x = x;
			this.y = y;
			this.cond = cond;
		}
	}

	private final List<StorySpot> storySpots = new ArrayList<>();
	/** The sun, once it walks the Night Road with you; it lives on the overworld level. */
	private Npc sun;
	private String pendingScript;
	/** What will be told once the hero is back from a fight that is already won. */
	private String owed = "";
	/** Triggers the hero is standing in; they fire on the way in, not every tick. */
	private final java.util.Set<String> insideTriggers = new java.util.HashSet<>();
	/** Lucky chests standing beside the hero, waiting to be opened. */
	private final List<Spot> luckySpots = new ArrayList<>();
	private float glintClock;
	private float secretClock;
	/** How long the hero has stood still, for the bench. */
	private float stillTime;
	/** How far round the nearest great lantern the hero has walked, in radians, and from where. */
	private float spin;
	private float spinAngle = Float.NaN;

	public WorldScene(Game game) {
		super(game);
		this.story = new StoryHost(game, this);
		this.hud = new Hud(game, this);
		this.side = new Sideshow(game, this);
		this.pursuit = new Pursuit(game, this);
	}

	/** The pet at the hero's heels, or null while none is out. */
	public Pet pet() {
		return side.pet();
	}

	/** Whether the story's birthday is being kept on this map right now. */
	public boolean partying() {
		return side.partying();
	}

	void addSpot(Spot s) {
		spots.add(s);
	}

	void removeSpot(Spot s) {
		spots.remove(s);
	}

	public Level level() {
		return level;
	}

	public StoryHost story() {
		return story;
	}

	public boolean inArena() {
		return arena != null;
	}

	public Arena arena() {
		return arena;
	}

	public RegionDef region() {
		return region;
	}

	/** Everything comes up out of the dark, for a moment that isn't a way from one place to the next. */
	public void fadeIn() {
		veil = 1;
	}

	public static MapData map(String id) {
		return MAPS.computeIfAbsent(id, MapData::load);
	}

	// --- loading ----------------------------------------------------------------------

	/** Loads a region and places the hero at a named spawn, or at (x, y) when spawn is null. */
	public void load(String regionId, String spawn, float x, float y, int facing) {
		SaveGame save = game.save();
		region = Regions.get(regionId);
		MapData data = map(regionId);
		if (regionId.equals("stillcourt") && save.world.flags.contains("ama.step")) {
			// somebody has been by since, and fetched what was left on the step
			save.world.flags.add("ama.gone");
		}
		side.leave();
		locals.leave();
		pursuit.leave();
		level = new Level(game, data, region, save.seed ^ regionId.hashCode());
		level.hushed(!story.flag("lit." + regionId));
		level.roomForWords();
		if (regionId.equals("stillcourt")) {
			level.roomAbove(96); // to see how big it is, the sun that somebody is holding up
		}
		spots.clear();
		exits.clear();
		triggers.clear();
		insideTriggers.clear();
		npcRules.clear();
		storyProps.clear();
		storySpots.clear();

		float hx;
		float hy;
		if (spawn != null || x < 0) {
			int[] s = data.spawn(spawn == null ? "start" : spawn);
			hx = s[0] * Level.T + Level.T / 2f;
			hy = s[1] * Level.T + Level.T - 2;
		} else {
			hx = x;
			hy = y;
		}
		Hero hero = new Hero(save.hero, hx, hy);
		hero.facing = facing;
		level.hero = hero;
		level.add(hero);

		for (MapData.Thing t : data.things) {
			float px = t.x() * Level.T + Level.T / 2f;
			float py = t.y() * Level.T + Level.T - 2;
			switch (t.type()) {
				case "npc" -> {
					Npc npc = new Npc(Npcs.get(t.id()), px, py, facingOf(t.extra()));
					String[] rules = t.target().isEmpty() ? new String[0] : t.target().split(" ");
					npcRules.put(npc, rules);
					level.add(npc);
				}
				case "sign" -> {
					spots.add(new Spot("sign", px, py, "", t.extra()));
					level.addProp(game.atlas(), Props.get("sign"), px, py + 1);
				}
				case "chest" -> {
					boolean opened = save.world.flags.contains("chest." + t.id());
					level.addProp(game.atlas(), Props.get(opened ? "chest_open" : "chest"), px, py + 1);
					if (!opened) {
						spots.add(new Spot("chest", px, py, t.id(), t.target() + " " + t.extra()));
					}
				}
				case "board" -> {
					spots.add(new Spot("board", px, py, "", t.extra()));
					level.addProp(game.atlas(), Props.get("notice_board"), px, py + 1);
				}
				case "patrol" -> {
					spots.add(new Spot("patrol", px, py, "", ""));
					level.addProp(game.atlas(), Props.get("patrol_post"), px, py + 1);
				}
				case "exit" -> exits.add(t);
				case "trigger" -> triggers.add(t);
				case "lamp" -> {
					if (t.extra().startsWith("if:")) {
						storySpots.add(new StorySpot(t, px, py, t.extra().substring(3)));
					} else {
						placeLamp(level, data.id, t, px, py);
					}
				}
				case "propif" -> storyProps.add(new StoryProp(t, null));
				case "use" -> {
					String[] u = t.extra().split(" ", 2);
					if (u.length < 2) {
						spots.add(new Spot("use", px, py, t.id(), t.target() + " " + u[0]));
					} else {
						storySpots.add(new StorySpot(t, px, py, u[1].substring(3)));
					}
				}
				default -> {
				}
			}
		}
		sun = null;
		if (save.world.telling.isEmpty() && game.find(DialogScene.class) == null) {
			reopen();
		}
		refreshNpcs();
		// signs, gates and chests stand now, so this is the time to see where there is room for the hero
		float[] open = level.openSpot(hx, hy, hero.radius);
		if (open[0] != hx || open[1] != hy) {
			hero.x = hero.prevX = open[0];
			hero.y = hero.prevY = open[1];
			if (sun != null) {
				sun.removed = true;
				syncSun();
			}
		}
		spawnPartner(hero);
		save.world.region = regionId;
		save.world.visited.add(regionId);
		save.world.unlocked.add(regionId);
		luckySpots.clear();
		List<Festival> festivals = Festival.active(game.now(), ZoneId.systemDefault());
		Festival festival = Festoons.dress(level, game.atlas(), regionId, festivals, game.core.perk() == Mayors.Perk.FAIR);
		level.tick(0);
		side.dress(level);
		locals.dress(level, regionId);
		soundscape.arrive();
		level.tick(0);
		level.snapCamera();
		placeLucky();
		spin = 0;
		spinAngle = Float.NaN;
		stillTime = 0;
		songbook = null;
		startMusic();
		String sub = festival != null ? festival.title + "! " + festival.sub : region.tagline();
		if (Birthday.giftWaiting(save, game.now(), ZoneId.systemDefault())) {
			sub = side.partying() ? "Happy story-day! There's cake." : "It's your story's birthday! There's cake at Hearthstead.";
		}
		banner(data.name, sub);
		exitCooldown = 0.6f;
		game.core.markDirty();
	}

	// --- lucky chests ---------------------------------------------------------------------

	/** Sets the lucky chests that are waiting down beside the hero, three at most at a time. */
	public void placeLucky() {
		SaveGame save = game.save();
		if (arena != null || level == null || level.hero == null || save == null) {
			return;
		}
		int want = Math.min(3, save.world.lucky.size());
		Hero h = level.hero;
		for (int k = 0; luckySpots.size() < want && k < 24; k++) {
			// round the hero in a loose spiral, so they come down in a little ring
			double ang = k * 2.39996 + 0.6;
			float r = 22 + k * 2f;
			float x = h.x + (float) Math.cos(ang) * r;
			float y = h.y + (float) Math.sin(ang) * r * 0.75f;
			if (x < 24 || y < 24 || x > level.pw - 24 || y > level.ph - 24 || level.blocked(x, y - 2, 7, false) || crowded(x, y)) {
				continue;
			}
			int tier = save.world.lucky.get(luckySpots.size());
			level.addProp(game.atlas(), Props.get("lucky_chest"), x, y);
			Spot spot = new Spot("lucky", x, y, "lucky", String.valueOf(tier));
			spots.add(spot);
			luckySpots.add(spot);
			level.fx.poof(x, y - 6, 0xFFFFE07A);
			level.fx.sparks(x, y - 8, 6, 0xFFFFE07A);
		}
	}

	private boolean crowded(float x, float y) {
		for (Spot s : spots) {
			if (Math.hypot(s.x() - x, s.y() - y) < 18) {
				return true;
			}
		}
		for (Entity e : level.entities) {
			if (e instanceof Npc n && !n.hidden && n.distTo(x, y) < 16) {
				return true;
			}
		}
		return false;
	}

	private void openLucky(Spot s) {
		SaveGame save = game.save();
		int tier = Integer.parseInt(s.data());
		spots.remove(s);
		luckySpots.remove(s);
		PropInstance closed = level.propNear("lucky_chest", s.x(), s.y(), 4);
		if (closed != null) {
			level.removeProp(closed);
			level.addProp(game.atlas(), Props.get("lucky_chest_open"), closed.x, closed.y);
		}
		if (save.world.lucky.remove(Integer.valueOf(tier))) {
			game.push(new LuckyChestScene(game, this, tier, s.x(), s.y()));
		}
	}

	/** Every spot on the map right now, for tests. */
	public List<Spot> spotsForTest() {
		return List.copyOf(spots);
	}

	/** The lucky chests standing beside the hero right now (for tests and the bot). */
	public List<Spot> luckyChests() {
		return List.copyOf(luckySpots);
	}

	// --- secrets ---------------------------------------------------------------------------

	/**
	 * Hidden things give themselves away with a glint now and then, more often with the Odd
	 * Compass on. The odd-behaviour secrets are watched for here too.
	 */
	private boolean secretsTick(float dt, Hero hero) {
		SaveGame save = game.save();
		boolean compass = save.hero.charm1.equals("odd_compass") || save.hero.charm2.equals("odd_compass");
		glintClock -= dt;
		if (glintClock <= 0) {
			glintClock = compass ? 0.7f : 1.5f;
			float reach = compass ? 420 : 84;
			for (Spot s : spots) {
				if (s.type().equals("use") && s.data().startsWith("secret_") && Math.hypot(s.x() - hero.x, s.y() - hero.y) < reach
						&& (compass || level.rng.chance(0.45))) {
					level.fx.sparks(s.x() + level.rng.range(-4f, 4f), s.y() - 10, 1, 0xFFFFF2B0);
				} else if (s.type().equals("use") && !s.data().startsWith("secret_") && Math.hypot(s.x() - hero.x, s.y() - hero.y) < 130
						&& story.hasNews(s.data().split(" ")[0])) {
					// something a story is waiting for; it doesn't say so, but it does catch the light
					level.fx.sparks(s.x() + level.rng.range(-7f, 7f), s.y() - level.rng.range(8f, 16f), 2, 0xFFFFD86A);
				}
			}
		}
		boolean still = Math.abs(hero.x - hero.prevX) < 0.01f && Math.abs(hero.y - hero.prevY) < 0.01f;
		stillTime = still ? stillTime + dt : 0;
		if (stillTime > 20 && !story.flag("secret.bench") && level.propNear("bench", hero.x, hero.y, 20) != null) {
			stillTime = 0;
			runScript("secret_bench");
			return true;
		}
		PropInstance lantern = story.flag("secret.dizzy") ? null : level.propNear("great_lantern", hero.x, hero.y, 72);
		if (lantern == null) {
			spin = 0;
			spinAngle = Float.NaN;
		} else {
			float a = (float) Math.atan2(hero.y - lantern.y, hero.x - lantern.x);
			if (!Float.isNaN(spinAngle)) {
				float d = a - spinAngle;
				d -= (float) (Math.PI * 2 * Math.round(d / (Math.PI * 2)));
				spin += d;
			}
			spinAngle = a;
			if (Math.abs(spin) > Math.PI * 6) {
				spin = 0;
				runScript("secret_dizzy");
				return true;
			}
		}
		secretClock -= dt;
		if (secretClock > 0) {
			return false;
		}
		secretClock = 1f;
		int hour = Instant.ofEpochMilli(game.now()).atZone(ZoneId.systemDefault()).getHour();
		String label = null;
		if (hour < 4 && !story.flag("secret.owl_hours")) {
			label = "secret_owl";
		} else if (game.oldCode && !story.flag("secret.old_code")) {
			game.oldCode = false;
			label = "secret_code";
		} else if (save.stats.get("echoes") >= 100 && !story.flag("secret.hundred")) {
			label = "secret_hundred";
		}
		if (label != null) {
			runScript(label);
			return true;
		}
		return false;
	}

	/** A song picked from the songbook, in place of the map's own until the hero goes somewhere else. */
	private String songbook;

	/** Plays what belongs here: the boss's tune in a boss fight, the songbook's pick, or the map's own. */
	public void startMusic() {
		if (level == null) {
			return;
		}
		if (arena instanceof BossArena) {
			game.music(level.map.music);
		} else {
			game.music(songbook != null ? songbook : tune(overworld != null ? overworld.map : level.map));
		}
	}

	/** Puts a song on (or takes it off again, for null) while the hero walks about. */
	public void playSong(String track) {
		songbook = track;
		startMusic();
	}

	/** The song the songbook has on, or null while the place plays its own. */
	public String songbookSong() {
		return songbook;
	}

	/** The map's music, or another tune for it once the story has moved on. */
	private String tune(MapData data) {
		for (String[] rule : data.musicRules) {
			if (story.allFlags(rule[0])) {
				return rule[1];
			}
		}
		return data.music;
	}

	/** Puts a lamp on the map, lit or waiting. */
	private void placeLamp(Level into, String mapId, MapData.Thing t, float px, float py) {
		Lamps.Kind kind = Lamps.kind(t.target());
		boolean lit = story.flag(Lamps.flag(mapId, t.target(), t.id()));
		String prop = lit ? kind.done() : kind.waiting();
		if (!prop.isEmpty()) {
			into.addProp(game.atlas(), Props.get(prop), px, py + 1);
		}
		if (!lit) {
			spots.add(new Spot("lamp", px, py, t.id(), t.target() + " " + t.extra()));
		}
	}

	/**
	 * Lamps appear once the story gets to them and then stay, lit or not. Things to use come and go:
	 * a lantern on the stairs is only there until somebody picks it up.
	 */
	private void syncSpots(Level home) {
		for (StorySpot ss : storySpots) {
			boolean want = story.allFlags(ss.cond);
			if (want && !ss.placed) {
				ss.placed = true;
				if (ss.thing.type().equals("lamp")) {
					placeLamp(home, home.map.id, ss.thing, ss.x, ss.y);
				} else {
					ss.spot = new Spot("use", ss.x, ss.y, ss.thing.id(), ss.thing.target() + " " + ss.thing.extra().split(" ", 2)[0]);
					spots.add(ss.spot);
				}
			} else if (!want && ss.placed && ss.spot != null) {
				spots.remove(ss.spot);
				ss.spot = null;
				ss.placed = false;
			}
		}
	}

	private void lightLamp(Spot s) {
		String[] d = s.data().split(" ", 2);
		String kindName = d[0];
		String cond = d.length > 1 ? d[1] : "";
		String map = level.map.id;
		if (cond.startsWith("need:") && !story.allFlags(cond.substring(5))) {
			String dim = "dim_" + map + "_" + kindName;
			if (game.script().has(dim)) {
				runScript(dim);
			} else {
				level.fx.text(s.x(), s.y() - 18, "Not yet...", Colors.TEXT_DIM, 1.2f);
			}
			return;
		}
		Lamps.Kind kind = Lamps.kind(kindName);
		story.setFlag(Lamps.flag(map, kindName, s.id()));
		spots.remove(s);
		PropInstance waiting = level.propNear(kind.waiting(), s.x(), s.y() + 1, 6);
		if (waiting != null) {
			level.removeProp(waiting);
		}
		if (!kind.done().isEmpty()) {
			level.addProp(game.atlas(), Props.get(kind.done()), s.x(), s.y() + 1);
		}
		game.audio().play(kind.sound(), 0.6f, 1f);
		level.fx.poof(s.x(), s.y() - 10, 0xFFFFE07A);
		level.fx.text(s.x(), s.y() - 22, kind.verb(), Colors.GOLD_LIGHT, 1.3f);
		game.core.deed(1, "lamp@" + map, "lamp:" + kindName + "@" + map, "lamp:" + s.id());
		game.core.markDirty();
		String label = "lit_" + s.id();
		if (!game.script().has(label)) {
			label = "lit_" + map + "_" + kindName;
		}
		if (game.script().has(label)) {
			runScript(label);
		}
	}

	/**
	 * Keeps the sun at the hero's side on the Night Road, the right size for how far it has
	 * come, and out of the way everywhere else.
	 */
	private void syncSun() {
		if (level == null || overworld != null && level != overworld) {
			return;
		}
		Level home = arena != null ? overworld : level;
		if (home == null || home.hero == null) {
			return;
		}
		// the sun sets at the end of the first act, and nobody sees it again until the end of the second
		boolean court = home.map.id.equals("stillcourt");
		home.night = !region.below() && story.flag(court ? "lit.stillcourt" : "ending") && !story.flag("morning");
		home.lanterns = 0;
		for (String f : game.save().world.flags) {
			home.lanterns += f.startsWith("lit.") ? 1 : 0;
		}
		if (court) {
			home.skyNow = !story.flag("lit.stillcourt") ? "held" : story.flag("morning") ? "day" : "dusk";
		}
		// once found, the sun walks with you everywhere until it rises, up in the isles too
		boolean want = story.flag("sun.with") && !story.flag("sun.away") && !story.flag("morning") && !story.flag("hide.sun");
		if (!want) {
			if (sun != null) {
				sun.removed = true;
				sun = null;
			}
			home.extraLight = 0;
			return;
		}
		if (sun == null || sun.removed) {
			Hero h = home.hero;
			sun = new Npc(Npcs.get("sun"), h.x - 12, h.y + 4, Actor.DOWN);
			float[] free = home.beside(h, sun.x, sun.y, 4);
			sun.x = sun.prevX = free[0];
			sun.y = sun.prevY = free[1];
			sun.follow = h;
			sun.solid = false;
			home.add(sun);
		}
		int stage = sunStage();
		sun.look = "npc.sun" + stage;
		// the sun has no line in the map files, so its '!' comes from what its talk would do here
		String talk = game.script().has("talk_sun_" + home.map.id) ? "talk_sun_" + home.map.id : "talk_sun";
		sun.marker = story.hasNews(talk) ? "!" : "";
		sun.glowColor = 0xFFFFC45A;
		sun.glowRadius = 30 + stage * 12;
		home.extraLight = 10 + stage * 8;
	}

	/** 1 to 4: how much of its warmth the sun has got back. */
	public int sunStage() {
		if (story.flag("sun.cold")) {
			// the frost at Rimeglass takes the warmth back out of it until the braziers are lit
			return 1;
		}
		return story.flag("sun.s4") ? 4 : story.flag("sun.s3") ? 3 : story.flag("sun.s2") ? 2 : 1;
	}

	public Npc sun() {
		return sun;
	}

	private void spawnPartner(Hero hero) {
		SaveGame save = game.save();
		partner = null;
		if (save.coop != null && !save.coop.partnerName.isEmpty()) {
			partner = new Companion(save.coop.partner, hero, hero.x + 12, hero.y + 4);
			float[] free = level.beside(hero, partner.x, partner.y, 5);
			partner.x = partner.prevX = free[0];
			partner.y = partner.prevY = free[1];
			level.add(partner);
		}
	}

	private static int facingOf(String s) {
		return switch (s) {
			case "up" -> Actor.UP;
			case "left" -> Actor.LEFT;
			case "right" -> Actor.RIGHT;
			default -> Actor.DOWN;
		};
	}

	/** People a scene has called for who wouldn't be here otherwise; they leave when it ends. */
	public final Set<String> brought = new java.util.HashSet<>();

	/** Re-evaluates which people are around and who has something to say. */
	public void refreshNpcs() {
		syncSun();
		Level home = overworld != null ? overworld : level;
		for (StoryProp sp : storyProps) {
			boolean want = story.allFlags(sp.thing.extra());
			if (want && sp.shown == null && home != null) {
				MapData.Thing t = sp.thing;
				sp.shown = home.addProp(game.atlas(), Props.get(t.id()), t.x() * Level.T + Level.T / 2f, t.y() * Level.T + Level.T - 1);
			} else if (!want && sp.shown != null && home != null) {
				home.removeProp(sp.shown);
				sp.shown = null;
			}
		}
		if (home != null) {
			syncSpots(home);
			side.sync();
		}
		Set<String> wanted = home == null || game.save() == null ? Set.of() : Sagas.marks(game.save(), story, home.map.id);
		for (Map.Entry<Npc, String[]> e : npcRules.entrySet()) {
			Npc npc = e.getKey();
			boolean present = !story.flag("hide." + npc.def.id());
			String mark = "";
			String look = "";
			boolean post = false;
			for (String rule : e.getValue()) {
				if (rule.startsWith("if:")) {
					present &= story.allFlags(rule.substring(3));
				} else if (rule.startsWith("mark:") && story.allFlags(rule.substring(5))) {
					mark = "!";
				} else if (rule.startsWith("post:")) {
					post = story.allFlags(rule.substring(5));
				} else if (rule.startsWith("still:") && story.allFlags(rule.substring(6))) {
					look = "npc." + npc.def.id() + "_still";
				} else if (rule.startsWith("look:")) {
					look = "npc." + rule.substring(5);
				} else if (rule.startsWith("at:")) {
					stand(npc, rule.split(":"));
				} else if (rule.startsWith("lift:")) {
					npc.lift = Integer.parseInt(rule.substring(5));
				}
			}
			present |= brought.contains(npc.def.id());
			npc.hidden = !present;
			npc.solid = present && (npc != pursuit.runner());
			npc.main = !mark.isEmpty();
			npc.marker = !present ? "" : !mark.isEmpty() || wanted.contains(npc.def.id()) ? "!" : post ? "post" : "";
			npc.look = look;
		}
		if (home != null && home.map.id.equals("wickby")) {
			colours(home);
		}
		pursuit.sync();
	}

	/** Somebody who stands somewhere else for a while: "at:X,Y:FLAGS". */
	private void stand(Npc npc, String[] rule) {
		if (!story.allFlags(rule[2])) {
			return;
		}
		String[] at = rule[1].split(",");
		float x = Integer.parseInt(at[0]) * Level.T + Level.T / 2f;
		float y = Integer.parseInt(at[1]) * Level.T + Level.T - 2;
		if (Math.hypot(npc.x - x, npc.y - y) > Level.T) {
			npc.x = npc.prevX = x;
			npc.y = npc.prevY = y;
		}
	}

	/** Wickby has no colours until its lantern is lit, apart from a little round everybody who has been woken. */
	private void colours(Level home) {
		if (story.flag("wick.lit")) {
			if (home.wash != null && !home.wash.flooding()) {
				home.wash = null;
			}
		} else {
			if (home.wash == null) {
				home.wash = new Wash();
			}
			for (Map.Entry<Npc, String[]> e : npcRules.entrySet()) {
				Npc npc = e.getKey();
				if (!npc.hidden && npc.look.isEmpty() && String.join(" ", e.getValue()).contains("still:")) {
					home.wash.wake(npc.def.id(), npc.x, npc.y - 4, 46, home.time < 0.1f);
				}
			}
		}
		home.held = story.flag("wick.home") ? Set.of() : Set.of("wickery");
	}

	/** Starts a race that somebody has called for. */
	public void race(String id) {
		pursuit.race(id);
	}

	/** Whoever is on the run here, for the bot and the pictures; null when nobody is. */
	public Npc runner() {
		return pursuit.runner();
	}

	/** The doors still to do in a race, for the bot. */
	public List<float[]> raceDoors() {
		return pursuit.open();
	}

	public void banner(String title, String sub) {
		banner.show(title, sub);
		quiet();
	}

	/** The name of a great foe, in the open ground between it and the hero, where it hides neither of them. */
	public void name(Entity whose, String title, String sub, float seconds) {
		banner.name(whose, title, sub, seconds);
		quiet();
	}

	/** Takes the big letters away, for when something else needs the top of the picture. */
	void noBanner() {
		banner.clear();
	}

	private void quiet() {
		if (level != null) {
			// nobody talks over the big letters
			for (Entity e : level.entities) {
				if (e instanceof Npc n) {
					n.hush();
				}
			}
		}
	}

	/** Whether big letters are across the top right now. */
	boolean bannerUp() {
		return banner.up() && banner.left() > 0.3f;
	}

	// --- arenas -----------------------------------------------------------------------

	/** Swaps the world for a patrol or boss arena; the overworld waits underneath. */
	public void enterArena(Arena a) {
		if (arena == null) {
			game.storePosition();
			overworld = level;
		}
		arena = a;
		loot.clear();
		level = a.build(this);
		spawnPartner(level.hero);
		level.tick(0);
		level.snapCamera();
		if (a instanceof BossArena) {
			startMusic();
		}
		a.start(this);
	}

	/** Returns from an arena to where the hero was standing. */
	public void leaveArena() {
		Hero arenaHero = level.hero;
		arena = null;
		level = overworld;
		overworld = null;
		if (level != null && level.hero != null && arenaHero != null) {
			level.hero.hp = Math.max(1, arenaHero.hp);
			level.hero.spark = arenaHero.spark;
			level.hero.refresh();
			level.hero.healFull();
		}
		if (level != null) {
			if (level.hero != null) {
				level.lookAt(level.hero.x, level.hero.y, 0); // whatever it looked at before the fight is over
			}
			level.snapCamera();
			startMusic();
			fadeIn(); // the isle comes back out of the dark, the way the fight went into it
		}
		for (MapData.Thing t : reopen()) {
			stepBack(t);
		}
		refreshNpcs();
	}

	/**
	 * A place where a scene begins by itself is used up once somebody has walked into it. But when what it is
	 * for hasn't happened (a fight that was lost or left, a scene cut short by an older version), it has to be
	 * there again the next time, or the way on would be gone for good.
	 *
	 * @return the places that are open again
	 */
	private List<MapData.Thing> reopen() {
		List<MapData.Thing> open = new ArrayList<>();
		for (MapData.Thing t : triggers) {
			if (!t.extra().isEmpty() && story.allFlags(t.extra()) && game.save().world.flags.remove("trig." + t.id())) {
				open.add(t);
			}
		}
		return open;
	}

	/** Out of such a place, so that nothing begins again before somebody walks back in. */
	private void stepBack(MapData.Thing t) {
		Hero h = level == null ? null : level.hero;
		if (h == null || !inside(h, t)) {
			return;
		}
		float cx = h.x;
		float cy = h.y;
		float[] p = level.outside(h.x, h.y, h.radius, t.x() - 1, t.y() - 1, t.x2() + 1, t.y2() + 1, exits);
		h.x = h.prevX = p[0];
		h.y = h.prevY = p[1];
		h.facing = Math.abs(cx - h.x) > Math.abs(cy - h.y) ? cx > h.x ? Actor.RIGHT : Actor.LEFT : cy > h.y ? Actor.DOWN : Actor.UP;
		level.snapCamera();
	}

	private static boolean inside(Hero h, MapData.Thing t) {
		int tx = (int) (h.x / Level.T);
		int ty = (int) (h.y / Level.T);
		return tx >= t.x() && tx <= t.x2() && ty >= t.y() && ty <= t.y2();
	}

	public void enemyKilled(Enemy e) {
		if (arena != null) {
			arena.onKill(this, e);
		}
	}

	public void tallyLoot(String item, int n) {
		loot.merge(item, n, Integer::sum);
	}

	public Map<String, Integer> loot() {
		return loot;
	}

	public void resumed() {
		if (level != null) {
			level.snapCamera();
			startMusic();
		}
		refreshNpcs();
	}

	// --- story ------------------------------------------------------------------------

	/** Plays a scene that begins by itself: somewhere the story takes over for a moment. */
	public void runScene(String label) {
		runScript(label);
		cinema = true;
	}

	public void runScript(String label) {
		ScriptRunner runner = new ScriptRunner(game.script(), story, label);
		DialogScene dialog = new DialogScene(game, this, runner);
		game.push(dialog);
	}

	/** Runs a label once the current fade or travel has finished. */
	public void afterTravel(String label) {
		pendingScript = label;
		owed = "";
	}

	/** Remembers a label that comes after the screen that's open now, in case the game is closed on it. */
	public void owe(String label) {
		owed = label;
	}

	/**
	 * What the story is in the middle of: a place in a talk, or something that is about to be told. It goes
	 * into the save, so that quitting on the wrong screen never swallows a piece of the story.
	 */
	public String telling() {
		DialogScene talk = game.find(DialogScene.class);
		if (talk != null && !talk.place().isEmpty()) {
			return talk.place();
		}
		String next = pendingScript != null ? pendingScript : owed;
		return next.isEmpty() ? "" : next + " 0 0";
	}

	/** Goes on with what {@link #telling()} said when the game was closed. */
	public void goOn(String place) {
		ScriptRunner runner = ScriptRunner.from(game.script(), story, place);
		if (runner != null) {
			game.push(new DialogScene(game, this, runner));
			cinema = !place.startsWith("talk_");
		}
	}

	/** Walks the hero to a world position during a cutscene. */
	public void scriptedWalk(float x, float y) {
		if (level != null && level.hero != null) {
			level.hero.walkToX = x;
			level.hero.walkToY = y;
		}
	}

	public Companion partner() {
		return partner;
	}

	/** True while a story label is queued to run after a fade. */
	public boolean scriptQueued() {
		return pendingScript != null;
	}

	/** Seconds left on the little "auto combat on/off" note. */
	public float autoNote;

	/** Flips between fighting by hand and letting the wanderer fight; remembered for next time. */
	public void toggleAutoCombat() {
		var s = game.settings();
		s.autoCombat = !s.autoCombat;
		s.save();
		autoNote = 1.8f;
		game.audio().play(s.autoCombat ? "select" : "back", 0.5f, s.autoCombat ? 1.15f : 0.95f);
	}

	/** What became of the last postcard, and how much longer to say so. */
	public String cardNote = "";
	public float cardTime;
	/** Handed over by the thread that writes the picture. */
	private final java.util.concurrent.atomic.AtomicReference<String> cardNews = new java.util.concurrent.atomic.AtomicReference<>();
	/** The moment the shutter clicks, fading out. */
	public float shutter;

	private void takePostcard() {
		if (shutter > 0) {
			return;
		}
		shutter = 0.6f;
		game.audio().play("shutter", 0.6f, 1f);
		game.save().stats.add("postcards", 1);
		Postcard.take(game, this, cardNews::set);
	}

	/** Fades into an arena. */
	public void startArena(Arena a) {
		game.push(new FadeScene(game, () -> enterArena(a)));
	}

	public void travel(String regionId, String spawn) {
		game.storePosition();
		game.push(new FadeScene(game, () -> {
			if (arena != null) {
				arena = null;
				overworld = null;
			}
			load(regionId, spawn, -1, -1, Actor.DOWN);
			game.save().world.x = level.hero.x;
			game.save().world.y = level.hero.y;
		}));
	}

	// --- per tick -------------------------------------------------------------------

	@Override
	public void tick(float dt) {
		super.tick(dt);
		if (level == null) {
			return;
		}
		Hero hero = level.hero;
		boolean onTop = game.top() == this;
		hero.locked = !onTop;
		if (partner != null) {
			partner.locked = !onTop && arena == null;
		}
		staging(onTop, dt);
		if (arena == null && level.hushed() && !level.lifting() && !(game.top() instanceof VisionScene) && story.flag("lit." + level.map.id)) {
			// the lantern of this isle burns again: the grey goes, and everybody can watch it go
			level.lift(hero.x, hero.y - 8);
			game.audio().play("colour", 0.6f, 1f);
		}
		level.tick(dt);
		banner.tick(dt);
		exitCooldown -= dt;
		markerClock -= dt;
		if (markerClock <= 0) {
			markerClock = 0.5f;
			refreshNpcs();
		}
		autoNote -= dt;
		cardTime -= dt;
		shutter -= dt;
		String news = cardNews.getAndSet(null);
		if (news != null) {
			cardNote = news;
			cardTime = 3.4f;
		}
		side.tick(onTop && arena == null && pendingScript == null, dt);
		if (arena == null) {
			locals.tick(dt);
			soundscape.tick(level, game.top() instanceof VisionScene || game.top() instanceof TitleCardScene || game.top() instanceof FadeScene, dt);
		}
		if (onTop && arena == null && pendingScript == null) {
			pursuit.tick(dt);
			if (game.top() != this) {
				return;
			}
		}
		if (onTop && game.input().pressed(Button.PHOTO)) {
			takePostcard();
		}
		if (arena != null) {
			arena.tick(this, dt);
			if (onTop) {
				Input in = game.input();
				if (in.pressed(Button.BACK)) {
					game.push(new PauseScene(game, this));
				} else if (in.pressed(Button.AUTO)) {
					toggleAutoCombat();
				}
			}
			return;
		}
		if (level.blocked(hero.x, hero.y, hero.radius - 0.5f, false)) {
			// something went up right where the hero stands, like the cake stall at midnight
			float[] open = level.openSpot(hero.x, hero.y, hero.radius);
			hero.x = hero.prevX = open[0];
			hero.y = hero.prevY = open[1];
			level.fx.puff(hero.x, hero.y - 4, 0xFFE8E0FF);
		}
		if (!onTop) {
			return;
		}
		if (pendingScript != null) {
			String label = pendingScript;
			pendingScript = null;
			runScene(label);
			return;
		}
		if (!game.save().pending.isEmpty()) {
			game.push(new EchoRainScene(game));
			return;
		}
		sagaClock -= dt;
		if (sagaClock <= 0 && !pursuit.on() && !bannerUp()) {
			// a part of a long story that nobody has to start, like reading the end of a letter again
			sagaClock = 1;
			String label = Sagas.byItself(game.save(), story);
			if (label != null) {
				runScene(label);
				return;
			}
		}
		focus = findFocus(hero);
		Input in = game.input();
		if (in.pressed(Button.INTERACT) && focus != null && !hero.busy()) {
			interact(focus);
			return;
		}
		if (in.pressed(Button.BACK)) {
			game.push(new PauseScene(game, this));
		} else if (in.pressed(Button.AUTO)) {
			toggleAutoCombat();
		} else if (in.pressed(Button.MENU)) {
			game.push(new MenuScene(game, this, MenuScene.Tab.HERO));
		} else if (in.pressed(Button.QUESTS)) {
			game.push(new MenuScene(game, this, MenuScene.Tab.QUESTS));
		} else if (in.pressed(Button.MAP)) {
			game.push(new MapScene(game, this));
		}
		if (secretsTick(dt, hero)) {
			return;
		}
		checkExits(hero);
		checkTriggers(hero);
		if (hero.down()) {
			// the overworld is safe, this only happens with odd scripted damage
			hero.revive(1f);
		}
	}

	/** What the screen does around a talk: the numbers step aside, a scene of the story gets its black bars. */
	private void staging(boolean onTop, float dt) {
		boolean talking = game.top() instanceof DialogScene || game.top() instanceof VisionScene;
		if (onTop) {
			camera = null;
			cinema = false;
			level.clearApparitions();
			if (!brought.isEmpty()) {
				brought.clear();
				refreshNpcs();
			}
			if (arena == null) {
				level.lookAt(level.hero.x, level.hero.y, 0);
			}
		} else if (camera != null && arena == null) {
			level.lookAt(camera[0], camera[1], camera[2]);
		}
		if (veil > 0 && !(game.top() instanceof VisionScene) && !(game.top() instanceof TitleCardScene)) {
			veil = Mth.approach(veil, 0, dt * 1.3f);
		}
		aside = Mth.approach(aside, talking ? 1 : 0, dt * 4.5f);
		level.talking(arena == null ? aside : 0);
		bars = Mth.approach(bars, cinema && !onTop ? 1 : 0, dt * 3.2f);
	}

	private Object findFocus(Hero hero) {
		float fx = hero.x + Actor.dirX(hero.facing) * 10;
		float fy = hero.y + Actor.dirY(hero.facing) * 8 - 2;
		Object best = null;
		float bestD = 17;
		for (Entity e : level.entities) {
			if (e instanceof Npc n && !n.hidden) {
				float d = n.distTo(fx, fy);
				if (d < bestD) {
					bestD = d;
					best = n;
				}
			}
		}
		for (Spot s : spots) {
			float d = (float) Math.hypot(s.x() - fx, s.y() - fy);
			if (d < bestD) {
				bestD = d;
				best = s;
			}
		}
		// the pet is always underfoot, so it only gets a turn when there is nothing else to press at
		return best != null ? best : side.petAt(fx, fy);
	}

	public Object focus() {
		return focus;
	}

	private void interact(Object target) {
		Hero hero = level.hero;
		if (target instanceof Pet pet) {
			side.pat(pet);
			return;
		}
		if (target instanceof Npc npc) {
			npc.face(hero);
			if (side.guest(npc)) {
				game.audio().play("talk_open", 0.4f, 1.1f);
				side.toast(npc);
				return;
			}
			npc.talkLock = 0.4f;
			game.audio().play("talk_open", 0.4f, 1f);
			runScript(talk(npc));
			return;
		}
		Spot s = (Spot) target;
		if (side.use(s)) {
			return;
		}
		switch (s.type()) {
			case "sign" -> {
				game.audio().play("page", 0.4f, 1f);
				game.push(new SignScene(game, s.data()));
			}
			case "chest" -> openChest(s);
			case "lucky" -> openLucky(s);
			case "lamp" -> lightLamp(s);
			case "use" -> runScript(s.data().split(" ")[0]);
			case "board" -> {
				if (story.allFlags(s.data())) {
					game.push(new BoardScene(game, this, region.id()));
				} else {
					runScript("board_" + region.id());
				}
			}
			case "patrol" -> {
				if (game.save().hero.level < dev.softwarevault.lanternbound.game.combat.HeroStats.PATROL_LEVEL
						|| !story.flag("patrols")) {
					runScript("patrol_locked");
				} else {
					game.push(new PatrolMenuScene(game, this));
				}
			}
			default -> {
			}
		}
	}

	/**
	 * What somebody says when spoken to. The main story and their own tale come first, then whatever a
	 * long story needs them for, then a word about the part they gave you; else it's just a chat.
	 */
	private String talk(Npc npc) {
		String who = npc.def.id();
		if (!npc.main) {
			String scene = Sagas.scene(game.save(), story, level.map.id, who);
			if (scene == null) {
				scene = Sagas.reminder(game.save(), game.script(), level.map.id, who);
			}
			if (scene != null && game.script().has(scene)) {
				return scene;
			}
		}
		String label = "talk_" + who;
		if (game.script().has(label + "_" + level.map.id)) {
			label = label + "_" + level.map.id;
		}
		return game.script().has(label) ? label : "talk_generic";
	}

	private void openChest(Spot s) {
		SaveGame save = game.save();
		save.world.flags.add("chest." + s.id());
		String[] parts = s.data().trim().split(" ");
		String item = parts[0];
		int count = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
		game.giveItem(item, count);
		game.audio().play("chest", 0.6f, 1f);
		spots.remove(s);
		PropInstance closed = level.propNear("chest", s.x(), s.y() + 1, 6);
		if (closed != null) {
			level.removeProp(closed);
			level.addProp(game.atlas(), Props.get("chest_open"), closed.x, closed.y);
		}
		String name = item.equals("glimmers") ? item : dev.softwarevault.lanternbound.game.data.Items.get(item).name();
		level.fx.gain(s.x(), s.y() - 18, name, count, Colors.GOLD_LIGHT, 1.4f);
		game.core.markDirty();
	}

	private void checkExits(Hero hero) {
		if (exitCooldown > 0) {
			return;
		}
		int tx = (int) (hero.x / Level.T);
		int ty = (int) (hero.y / Level.T);
		for (MapData.Thing e : exits) {
			if (tx >= e.x() && tx <= e.x2() && ty >= e.y() && ty <= e.y2()) {
				String target = e.target();
				if (!game.save().world.unlocked.contains(target) && !story.flag("unlock." + target)) {
					exitCooldown = 1.5f;
					stepBack(hero, e);
					runScript("locked_" + target);
					return;
				}
				exitCooldown = 2f;
				travel(target, e.extra());
				return;
			}
		}
	}

	/** Nudges the hero back off a closed exit, so the "not yet" scene doesn't play again and again. */
	private void stepBack(Hero hero, MapData.Thing e) {
		float dx = 0;
		float dy = 0;
		if (e.x() <= 0) {
			dx = 1;
		} else if (e.x2() >= level.tw - 1) {
			dx = -1;
		} else if (e.y() <= 0) {
			dy = 1;
		} else if (e.y2() >= level.th - 1) {
			dy = -1;
		} else {
			dx = -Actor.dirX(hero.facing);
			dy = -Actor.dirY(hero.facing);
		}
		for (int i = 0; i < 10; i++) {
			level.move(hero, dx * 2, dy * 2, false);
		}
		hero.prevX = hero.x;
		hero.prevY = hero.y;
	}

	private void checkTriggers(Hero hero) {
		for (MapData.Thing t : triggers) {
			if (!inside(hero, t)) {
				insideTriggers.remove(t.id());
				continue;
			}
			if (!insideTriggers.add(t.id())) {
				continue;
			}
			if (!story.flag("trig." + t.id()) && (t.extra().isEmpty() || story.allFlags(t.extra()))) {
				game.save().world.flags.add("trig." + t.id());
				runScene(t.target());
				return;
			}
		}
	}

	// --- drawing ----------------------------------------------------------------------

	@Override
	public boolean opaque() {
		return true;
	}

	@Override
	public void render(Canvas g, float alpha) {
		if (level == null) {
			g.rect(0, 0, g.width(), g.height(), Colors.INK);
			return;
		}
		level.render(g, alpha);
		level.uncover();
		Scene top = game.top();
		boolean onTop = top == this;
		if (onTop || !top.coversHud()) {
			if (arena != null) {
				arena.renderHud(this, g, alpha);
			} else {
				pursuit.render(g, alpha);
			}
			if (bars > 0) {
				int h = Math.round(Mth.easeOutCubic(bars) * BAR);
				g.rect(0, 0, g.width(), h, 0xFF07050F);
				g.rect(0, g.height() - h, g.width(), h, 0xFF07050F);
			}
			hud.render(g, alpha, banner, onTop, aside);
		}
		if (veil > 0) {
			g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, veil));
		}
	}
}
