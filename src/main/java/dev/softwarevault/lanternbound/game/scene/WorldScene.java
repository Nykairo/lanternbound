package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.arena.Arena;
import dev.softwarevault.lanternbound.game.entity.Companion;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;
import dev.softwarevault.lanternbound.game.story.StoryHost;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.PropInstance;
import dev.softwarevault.lanternbound.game.world.Props;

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
	private Arena arena;
	private Level overworld;
	private float bannerTime;
	private String bannerTitle = "";
	private String bannerSub = "";
	private Object focus;
	private float markerClock;
	private float exitCooldown;
	private final Map<String, Integer> loot = new LinkedHashMap<>();
	private Companion partner;
	private String pendingScript;
	/** Triggers the hero is standing in; they fire on the way in, not every tick. */
	private final java.util.Set<String> insideTriggers = new java.util.HashSet<>();

	public WorldScene(Game game) {
		super(game);
		this.story = new StoryHost(game, this);
		this.hud = new Hud(game, this);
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

	public static MapData map(String id) {
		return MAPS.computeIfAbsent(id, MapData::load);
	}

	// --- loading ----------------------------------------------------------------------

	/** Loads a region and places the hero at a named spawn, or at (x, y) when spawn is null. */
	public void load(String regionId, String spawn, float x, float y, int facing) {
		SaveGame save = game.save();
		region = Regions.get(regionId);
		MapData data = map(regionId);
		level = new Level(game, data, region, save.seed ^ regionId.hashCode());
		spots.clear();
		exits.clear();
		triggers.clear();
		insideTriggers.clear();
		npcRules.clear();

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
		float[] free = level.nearestFree(hx, hy, 5);
		Hero hero = new Hero(save.hero, free[0], free[1]);
		hero.facing = facing;
		level.hero = hero;
		level.add(hero);
		spawnPartner(hero);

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
					spots.add(new Spot("board", px, py, "", ""));
					level.addProp(game.atlas(), Props.get("notice_board"), px, py + 1);
				}
				case "patrol" -> {
					spots.add(new Spot("patrol", px, py, "", ""));
					level.addProp(game.atlas(), Props.get("patrol_post"), px, py + 1);
				}
				case "exit" -> exits.add(t);
				case "trigger" -> triggers.add(t);
				default -> {
				}
			}
		}
		refreshNpcs();
		save.world.region = regionId;
		save.world.visited.add(regionId);
		save.world.unlocked.add(regionId);
		level.tick(0);
		level.snapCamera();
		game.audio().music(game.settings().music ? data.music : null);
		banner(data.name, region.tagline());
		exitCooldown = 0.6f;
		game.core.markDirty();
	}

	private void spawnPartner(Hero hero) {
		SaveGame save = game.save();
		partner = null;
		if (save.coop != null && !save.coop.partnerName.isEmpty()) {
			partner = new Companion(save.coop.partner, hero, hero.x + 12, hero.y + 4);
			float[] free = level.nearestFree(partner.x, partner.y, 5);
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

	/** Re-evaluates which people are around and who has something to say. */
	public void refreshNpcs() {
		for (Map.Entry<Npc, String[]> e : npcRules.entrySet()) {
			Npc npc = e.getKey();
			boolean present = !story.flag("hide." + npc.def.id());
			String mark = "";
			for (String rule : e.getValue()) {
				if (rule.startsWith("if:")) {
					present &= story.allFlags(rule.substring(3));
				} else if (rule.startsWith("mark:") && story.allFlags(rule.substring(5))) {
					mark = "!";
				}
			}
			npc.hidden = !present;
			npc.solid = present;
			npc.marker = present ? mark : "";
		}
	}

	public void banner(String title, String sub) {
		bannerTitle = title;
		bannerSub = sub == null ? "" : sub;
		bannerTime = 3.2f;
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
			level.snapCamera();
			game.audio().music(game.settings().music ? level.map.music : null);
		}
		refreshNpcs();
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
			game.audio().music(game.settings().music ? level.map.music : null);
		}
		refreshNpcs();
	}

	// --- story ------------------------------------------------------------------------

	public void runScript(String label) {
		ScriptRunner runner = new ScriptRunner(game.script(), story, label);
		DialogScene dialog = new DialogScene(game, this, runner);
		game.push(dialog);
	}

	/** Runs a label once the current fade or travel has finished. */
	public void afterTravel(String label) {
		pendingScript = label;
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
		level.tick(dt);
		bannerTime -= dt;
		exitCooldown -= dt;
		markerClock -= dt;
		if (markerClock <= 0) {
			markerClock = 0.5f;
			refreshNpcs();
		}
		autoNote -= dt;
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
		if (!onTop) {
			return;
		}
		if (pendingScript != null) {
			String label = pendingScript;
			pendingScript = null;
			runScript(label);
			return;
		}
		if (!game.save().pending.isEmpty()) {
			game.push(new EchoRainScene(game));
			return;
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
		checkExits(hero);
		checkTriggers(hero);
		if (hero.down()) {
			// the overworld is safe, this only happens with odd scripted damage
			hero.revive(1f);
		}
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
		return best;
	}

	public Object focus() {
		return focus;
	}

	private void interact(Object target) {
		Hero hero = level.hero;
		if (target instanceof Npc npc) {
			npc.face(hero);
			npc.talkLock = 0.4f;
			game.audio().play("talk_open", 0.4f, 1f);
			String label = "talk_" + npc.def.id();
			if (game.script().has(label + "_" + level.map.id)) {
				label = label + "_" + level.map.id;
			}
			if (!game.script().has(label)) {
				label = "talk_generic";
			}
			runScript(label);
			return;
		}
		Spot s = (Spot) target;
		switch (s.type()) {
			case "sign" -> {
				game.audio().play("page", 0.4f, 1f);
				game.push(new SignScene(game, s.data()));
			}
			case "chest" -> openChest(s);
			case "board" -> game.push(new BoardScene(game, this, region.id()));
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
		String name = item.equals("glimmers") ? count + " glimmers" : count + "x " + dev.softwarevault.lanternbound.game.data.Items.get(item).name();
		level.fx.text(s.x(), s.y() - 18, "+" + name, Colors.GOLD_LIGHT, 1.4f);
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
		int tx = (int) (hero.x / Level.T);
		int ty = (int) (hero.y / Level.T);
		for (MapData.Thing t : triggers) {
			boolean inside = tx >= t.x() && tx <= t.x2() && ty >= t.y() && ty <= t.y2();
			if (!inside) {
				insideTriggers.remove(t.id());
				continue;
			}
			if (!insideTriggers.add(t.id())) {
				continue;
			}
			if (!story.flag("trig." + t.id()) && (t.extra().isEmpty() || story.allFlags(t.extra()))) {
				game.save().world.flags.add("trig." + t.id());
				runScript(t.target());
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
		Scene top = game.top();
		boolean onTop = top == this;
		if (onTop || !top.coversHud()) {
			if (arena != null) {
				arena.renderHud(this, g, alpha);
			}
			hud.render(g, alpha, bannerTime, bannerTitle, bannerSub, onTop);
		}
	}
}
