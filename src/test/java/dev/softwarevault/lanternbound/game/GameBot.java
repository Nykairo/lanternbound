package dev.softwarevault.lanternbound.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import dev.softwarevault.lanternbound.game.content.Chases;
import dev.softwarevault.lanternbound.game.content.Ghosts;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.data.Bounties;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.quest.Rank;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BoardScene;
import dev.softwarevault.lanternbound.game.scene.BookScene;
import dev.softwarevault.lanternbound.game.scene.ChoiceScene;
import dev.softwarevault.lanternbound.game.scene.ConfirmScene;
import dev.softwarevault.lanternbound.game.scene.CreateScene;
import dev.softwarevault.lanternbound.game.scene.DefeatScene;
import dev.softwarevault.lanternbound.game.scene.DialogScene;
import dev.softwarevault.lanternbound.game.scene.EchoRainScene;
import dev.softwarevault.lanternbound.game.scene.FadeScene;
import dev.softwarevault.lanternbound.game.scene.LetterScene;
import dev.softwarevault.lanternbound.game.scene.LuckyChestScene;
import dev.softwarevault.lanternbound.game.scene.MelodyScene;
import dev.softwarevault.lanternbound.game.scene.MemorialScene;
import dev.softwarevault.lanternbound.game.scene.PatrolMenuScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.RetireScene;
import dev.softwarevault.lanternbound.game.scene.SignScene;
import dev.softwarevault.lanternbound.game.scene.TitleCardScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.scene.VisionScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.Zones;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.world.Lamps;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;

/**
 * Plays Lanternbound the way a patient player would, through the real input and scene
 * code: talks to people, walks into cutscenes, takes notices, does the SkyBlock side by
 * feeding the same events the chat parser makes, and fights (bluntly) when it must.
 * Fails loudly when the story has nowhere left to go.
 */
final class GameBot {
	static final int SECOND = 60;

	final TestPlatform platform;
	Core core;
	Game game;
	NullCanvas canvas = new NullCanvas(384, 216);
	final RecordingAudio audio = new RecordingAudio();
	long ticks;
	int renderEvery = 2;

	/** Options leading to "! retire" are only picked once this is set. */
	boolean allowRetire;
	/** When false the bot heals the hero in arenas so fights always end. */
	boolean letHeroFall = true;
	/** How the bot answers "are you sure?" boxes. */
	boolean confirmYes = true;
	final List<String> notes = new ArrayList<>();
	final Map<String, Integer> chosen = new HashMap<>();
	private final Set<String> thisTalk = new HashSet<>();
	private DialogScene talking;
	private final Map<String, Set<Script.Cmd>> effectsMemo = new HashMap<>();

	// numbers for the pacing report
	int boardQuestsDone;
	int storyQuestsDone;
	int patrolsDone;
	int bossFights;
	int defeats;
	int days;
	long expFromPatrols;
	final Map<Rank, Integer> ranksDone = new LinkedHashMap<>();
	final List<String> timeline = new ArrayList<>();

	GameBot(TestPlatform platform) {
		this.platform = platform;
		boot();
	}

	/** A bot whose screen is a given size, for the layout tests. */
	GameBot(TestPlatform platform, int width, int height) {
		this.platform = platform;
		this.canvas = new NullCanvas(width, height);
		boot();
	}

	void boot() {
		core = new Core(platform);
		game = core.game();
		game.setAudio(audio);
		game.open();
		game.frame(Game.TICK, canvas);
	}

	/** Closes Minecraft and starts it again with the same folder and account. */
	void restart() {
		game.closed();
		core.shutdown();
		boot();
	}

	/** Every so many pages of talk the game is closed right there and opened again; 0 for players who stay. */
	int restless;
	private int pagesRead;
	/** How often it was closed in the middle of something. */
	int timesLeft;
	/** Closed the way it was before 1.6, when a save didn't know what it was in the middle of. */
	boolean forgetful;

	/** True when the player has just left and come back, so everything that was on the screen is gone. */
	private boolean leaves(int weight) {
		if (restless == 0) {
			return false;
		}
		pagesRead += weight;
		if (pagesRead < restless) {
			return false;
		}
		pagesRead = 0;
		timesLeft++;
		String at = System.getenv("LB_TRACE") == null ? null : region() + (world().inArena() ? " (arena)" : "") + " on " + top().getClass().getSimpleName();
		restart();
		SaveGame s = core.store().load(0).save();
		if (at != null) {
			System.out.println("    left " + at + ", in the middle of '" + s.world.telling + "', quests " + s.quests.active.stream().map(q -> q.id).toList());
		}
		if (forgetful) {
			s.world.telling = "";
			// a little more patience every time, or the longest scenes would never come to an end
			restless = timesLeft % 12 == 0 ? 9 : restless + 5;
		}
		game.continueGame(s);
		return true;
	}

	/** Where the game was closed in the middle of a patrol, a race or a chase; only once at each point of the story. */
	private final Set<String> leftRunning = new HashSet<>();

	private boolean leavesRunning() {
		return restless > 0 && ticks % 150 == 149 && leftRunning.add(progressKey()) && leaves(restless);
	}

	/** Doesn't win a great fight the first time, but gets out of it: knocked out, by the pause menu, to the title, or by closing Minecraft. */
	boolean timid;
	/** The great foes that have seen the hero's back, and how. */
	final Map<String, String> fled = new LinkedHashMap<>();
	private static final String[] WAYS_OUT = {"knocked out", "left", "to the title", "closed"};

	/** True when the hero has just got out of a great fight, or is about to be knocked out of it. */
	private boolean flees(WorldScene w) {
		if (!timid || !(w.arena() instanceof dev.softwarevault.lanternbound.game.arena.BossArena a)) {
			return false;
		}
		Boss boss = (Boss) w.level().enemies().stream().filter(e -> e instanceof Boss).findFirst().orElse(null);
		if (boss == null || !boss.awake()) {
			return false;
		}
		String foe = boss.bd.id();
		if (WAYS_OUT[0].equals(fled.get(foe)) && w.level().hero.hp <= 0) {
			tick();
			return true;
		}
		if (fled.containsKey(foe)) {
			return false;
		}
		String way = WAYS_OUT[fled.size() % WAYS_OUT.length];
		fled.put(foe, way);
		switch (way) {
			case "knocked out" -> w.level().hero.hp = 0;
			case "left" -> a.forfeit(w);
			case "to the title" -> {
				a.forfeit(w);
				game.toTitle();
				game.tick();
				game.continueGame(core.store().load(0).save());
			}
			default -> {
				restart();
				game.continueGame(core.store().load(0).save());
			}
		}
		tick();
		return true;
	}

	// --- the clock and the keyboard ------------------------------------------------------

	/** Somebody who watches over the bot's shoulder, once a tick. */
	Runnable watcher;

	void tick() {
		if (ticks % renderEvery == 0) {
			game.frame(Game.TICK, canvas);
		} else {
			game.tick();
		}
		ticks++;
		if (watcher != null) {
			watcher.run();
		}
		platform.advance(17);
		if (ticks % 3 == 0) {
			core.clientTick();
		}
		if (canvas.problem != null) {
			throw stuck("drawing went wrong: " + canvas.problem);
		}
		if (audio.problem != null) {
			throw stuck("odd sound request: " + audio.problem);
		}
		if (!platform.errors.isEmpty()) {
			throw stuck("the game reported a problem: " + platform.warnings);
		}
	}

	void ticks(int n) {
		for (int i = 0; i < n; i++) {
			tick();
		}
	}

	void press(Button b) {
		game.input().press(b);
		tick();
		game.input().setHeld(b, false);
	}

	void hold(Button b, int n) {
		game.input().setHeld(b, true);
		ticks(n);
		game.input().setHeld(b, false);
	}

	void type(String text) {
		for (char c : text.toCharArray()) {
			game.input().type(c);
		}
		tick();
	}

	// --- looking around ------------------------------------------------------------------

	Scene top() {
		return game.top();
	}

	WorldScene world() {
		return game.world();
	}

	Level level() {
		return world().level();
	}

	SaveGame save() {
		return game.save();
	}

	boolean flag(String f) {
		return world().story().flag(f);
	}

	String region() {
		return level().map.id;
	}

	AssertionError stuck(String why) {
		StringBuilder sb = new StringBuilder(why);
		sb.append("\n  scene: ").append(top() == null ? "none" : top().getClass().getSimpleName());
		if (top() instanceof DialogScene d && d.line() != null) {
			sb.append(" saying \"").append(d.line().text()).append('"');
		}
		if (game.save() != null && world() != null && world().level() != null) {
			SaveGame s = save();
			sb.append("\n  region: ").append(region()).append(world().inArena() ? " (arena)" : "")
					.append("  hero: lv ").append(s.hero.level).append(" at ").append((int) level().hero.x).append(',')
					.append((int) level().hero.y);
			sb.append("\n  chapter: ").append(s.world.chapter).append("  unlocked: ").append(new TreeSet<>(s.world.unlocked));
			List<String> quests = new ArrayList<>();
			for (QuestState q : s.quests.active) {
				StringBuilder how = new StringBuilder();
				for (int i = 0; i < q.target.length; i++) {
					how.append(i > 0 ? " " : "").append(q.total(i)).append('/').append(q.target[i]);
				}
				quests.add(q.id + (q.done ? "(done)" : " " + how));
			}
			sb.append("\n  quests: ").append(quests);
			if (world().inArena()) {
				List<String> foes = new ArrayList<>();
				for (Entity e : level().entities) {
					if (e instanceof dev.softwarevault.lanternbound.game.entity.Enemy n) {
						foes.add(n.def.id() + " " + n.hp + "/" + n.maxHp + " at " + (int) n.x + "," + (int) n.y);
					} else if (e instanceof dev.softwarevault.lanternbound.game.entity.Boss b) {
						foes.add(b.def.id() + " " + b.hp + "/" + b.maxHp + " at " + (int) b.x + "," + (int) b.y);
					}
				}
				sb.append("\n  foes: ").append(foes).append("  hero hp ").append(level().hero.hp).append('/').append(level().hero.maxHp);
			}
			sb.append("\n  flags: ").append(new TreeSet<>(s.world.flags));
		}
		sb.append("\n  ticks: ").append(ticks);
		for (String n : new TreeSet<>(notes)) {
			sb.append("\n  note: ").append(n);
		}
		for (String h : heard) {
			sb.append("\n  heard: ").append(h.length() > 110 ? h.substring(0, 110) + "..." : h);
		}
		return new AssertionError(sb.toString());
	}

	// --- running the scenes ----------------------------------------------------------

	/** Clicks through whatever is on screen until the hero is free to walk again (or we're on the title). */
	void settle() {
		long start = ticks;
		while (true) {
			if (ticks - start > SECOND * 60 * 8) {
				throw stuck("the screen never let go");
			}
			Scene top = top();
			if (top == null) {
				throw stuck("no scene at all");
			}
			if (top instanceof TitleScene) {
				return;
			}
			if (top instanceof WorldScene w) {
				if (w.inArena()) {
					if (!flees(w) && !leavesRunning()) {
						fight(w);
					}
					continue;
				}
				if (w.scriptQueued() || !save().pending.isEmpty()) {
					tick();
					continue;
				}
				if (!w.raceDoors().isEmpty()) {
					// a race: to the next door, whichever it is
					float[] door = w.raceDoors().get(0);
					place(door[0], door[1], Actor.UP);
					if (restless > 0 && leftRunning.add(progressKey())) {
						leaves(restless);
						continue;
					}
					tick();
					continue;
				}
				tick();
				if (top() == w && !w.scriptQueued() && save().pending.isEmpty()) {
					nothingCutOff();
					return;
				}
				continue;
			}
			drive(top);
		}
	}

	/** Whether to look now and then that nothing counts as cut off while the story is in one piece. */
	boolean careful;
	private int looked;

	private void nothingCutOff() {
		if (careful && ++looked % 5 == 0) {
			Set<String> back = dev.softwarevault.lanternbound.game.content.LooseEnds.takeBack(save(), game.script(), core.quests);
			if (!back.isEmpty()) {
				throw stuck("taken back although nothing was cut off: " + back);
			}
		}
	}

	/** One small step on a screen that isn't the overworld. */
	void drive(Scene top) {
		if (top instanceof DialogScene d) {
			talkStep(d);
		} else if (top instanceof FadeScene) {
			tick();
		} else if (top instanceof ResultsScene && !game.world().telling().isEmpty() && leaves(restless / 2)) {
			tick();
		} else if (top instanceof TitleCardScene || top instanceof VisionScene || top instanceof EchoRainScene
				|| top instanceof ResultsScene || top instanceof SignScene || top instanceof LuckyChestScene || top instanceof LetterScene
				|| top instanceof BookScene) {
			press(Button.CONFIRM);
		} else if (top instanceof MelodyScene m) {
			int anvil = m.wanted();
			if (anvil < 0) {
				tick();
			} else {
				press(new Button[] {Button.LEFT, Button.UP, Button.DOWN, Button.RIGHT}[anvil]);
			}
		} else if (top instanceof DefeatScene) {
			defeats++;
			ticks(40);
			if (timid) {
				press(Button.DOWN); // not again, not now
			}
			press(Button.CONFIRM);
		} else if (top instanceof ConfirmScene c) {
			ticks(2);
			int guard = 0;
			while (c.choice() != (confirmYes ? 0 : 1) && guard++ < 4) {
				press(Button.LEFT);
			}
			press(Button.CONFIRM);
		} else if (top instanceof RetireScene) {
			game.input().setHeld(Button.CONFIRM, true);
			ticks(29);
			press(Button.CONFIRM);
			game.input().setHeld(Button.CONFIRM, true);
		} else if (top instanceof BoardScene b) {
			boardStep(b);
		} else if (top instanceof PatrolMenuScene) {
			if (wantPatrol) {
				wantPatrol = false;
				for (int i = 0; i < wantTier; i++) {
					press(Button.DOWN);
				}
				press(Button.CONFIRM);
				if (top() == top) {
					// that tier is still locked; the menu stays open
					press(Button.BACK);
				}
			} else {
				press(Button.BACK);
			}
		} else if (top instanceof CreateScene || top instanceof ChoiceScene || top instanceof MemorialScene) {
			throw stuck("the bot doesn't expect " + top.getClass().getSimpleName() + " here");
		} else {
			// shops, the smith, menus, the map, pause: just leave them
			press(Button.BACK);
		}
	}

	// --- talking -------------------------------------------------------------------------

	final java.util.ArrayDeque<String> heard = new java.util.ArrayDeque<>();
	private Script.Say lastLine;

	private void talkStep(DialogScene d) {
		if (talking != d) {
			talking = d;
			thisTalk.clear();
		}
		Script.Say line = d.line();
		if (line == null) {
			tick();
			return;
		}
		if (line != lastLine) {
			if (leaves(1)) {
				lastLine = line;
				return;
			}
			lastLine = line;
			heard.addLast(line.speaker() + ": " + line.text());
			if (heard.size() > 12) {
				heard.removeFirst();
			}
		}
		if (line.text().contains("{") && line.text().matches(".*\\{(hero|partner|skyfolk|key:[a-z0-9]+)\\}.*")) {
			throw stuck("a placeholder was not filled in: " + line.text());
		}
		if (!d.options().isEmpty()) {
			if (!d.answering()) {
				tick();
				return;
			}
			int pick = pickOption(line);
			int guard = 0;
			while (d.choice() != pick && guard++ < 12) {
				press(Button.DOWN);
			}
			press(Button.CONFIRM);
			return;
		}
		if (hasty) {
			// the key stays down until somebody asks something, or there is nothing more to say
			game.input().setHeld(Button.CONFIRM, true);
			for (int i = 0; i < 60 * 40 && top() == d && d.options().isEmpty(); i++) {
				tick();
			}
			game.input().setHeld(Button.CONFIRM, false);
			tick();
			return;
		}
		press(Button.CONFIRM);
	}

	/** For somebody who has heard it all before and keeps the key down. */
	boolean hasty;

	/** A choice the bot takes whenever it is offered, like a player who knows which ending they want. */
	String prefer;

	/** For somebody who answers whatever comes to mind, instead of whatever gets the story on. */
	java.util.Random whim;

	int pickOption(Script.Say line) {
		List<Script.Option> options = line.options();
		if (whim != null && whim.nextInt(4) > 0) {
			int i = whim.nextInt(options.size());
			if (effects(options.get(i).target()).stream().noneMatch(c -> c.name().equals("retire"))) {
				return i;
			}
		}
		for (int i = 0; prefer != null && i < options.size(); i++) {
			if (options.get(i).target().equals(prefer)) {
				chosen.merge(prefer, 1, Integer::sum);
				return i;
			}
		}
		int best = 0;
		double bestScore = -1e18;
		for (int i = 0; i < options.size(); i++) {
			String target = options.get(i).target();
			Set<Script.Cmd> fx = effects(target);
			double score = 0;
			boolean retires = false;
			for (Script.Cmd c : fx) {
				retires |= c.name().equals("retire");
				score += fresh(c) ? 3 : 0;
			}
			if (retires) {
				score += allowRetire ? 10_000 : -10_000;
			}
			if (!chosen.containsKey(target)) {
				score += 0.5;
			}
			if (thisTalk.contains(target)) {
				score -= 100;
			}
			if (target.equals("end_talk")) {
				score -= 1;
			}
			if (score > bestScore) {
				bestScore = score;
				best = i;
			}
		}
		String target = options.get(best).target();
		if (System.getenv("LB_BOT_DEBUG") != null) {
			StringBuilder dbg = new StringBuilder("pick " + best + " of");
			for (Script.Option o : options) {
				dbg.append(" [").append(o.target()).append(" fx=").append(effects(o.target()).size()).append(" seen=")
						.append(chosen.getOrDefault(o.target(), 0)).append(']');
			}
			System.out.println(dbg);
		}
		chosen.merge(target, 1, Integer::sum);
		thisTalk.add(target);
		return best;
	}

	/** Would running this command change the save in a way that moves things along? */
	private boolean fresh(Script.Cmd c) {
		SaveGame s = save();
		String[] a = c.args();
		return switch (c.name()) {
			case "flag", "did" -> !s.world.flags.contains(a[0]);
			case "quest" -> !s.quests.isActive(a[0]) && !s.world.flags.contains("done." + a[0]) && !s.quests.hasCompleted(a[0]);
			case "unlock" -> !s.world.unlocked.contains(a[0]);
			case "chapter" -> Integer.parseInt(a[0]) > s.world.chapter;
			case "boss" -> !s.world.flags.contains("boss." + a[0]);
			case "travel", "retire" -> true;
			default -> false;
		};
	}

	/** Every command a label can reach without the player choosing anything. */
	Set<Script.Cmd> effects(String label) {
		Set<Script.Cmd> memo = effectsMemo.get(label);
		if (memo != null) {
			return memo;
		}
		Set<Script.Cmd> out = new HashSet<>();
		effectsMemo.put(label, out);
		collect(label, out, new HashSet<>(), 0);
		return out;
	}

	private void collect(String label, Set<Script.Cmd> out, Set<String> seen, int depth) {
		if (depth > 8 || !seen.add(label) || !game.script().has(label)) {
			return;
		}
		for (Script.Line l : game.script().label(label)) {
			switch (l) {
				case Script.Cmd c -> {
					out.add(c);
					if (!c.target().isEmpty()) {
						collect(c.target(), out, seen, depth + 1);
					}
				}
				case Script.Jump j -> collect(j.target(), out, seen, depth + 1);
				case Script.Cond c -> collect(c.target(), out, seen, depth + 1);
				case Script.Say s -> {
				}
			}
		}
	}

	// --- moving about ----------------------------------------------------------------

	void place(float x, float y, int facing) {
		Hero h = level().hero;
		h.x = h.prevX = x;
		h.y = h.prevY = y;
		h.facing = facing;
		h.walkToX = h.walkToY = -1;
	}

	boolean unlocked(String region) {
		return save().world.unlocked.contains(region) || flag("unlock." + region);
	}

	void goTo(String region) {
		settle();
		if (region().equals(region) && !world().inArena()) {
			return;
		}
		if (!unlocked(region)) {
			throw stuck("tried to go to locked region " + region);
		}
		world().travel(region, "start");
		settle();
		if (!region().equals(region)) {
			// arriving can start a scene that sends us on; that's fine as long as we got somewhere
			notes.add("arriving in " + region + " moved us on to " + region());
		}
	}

	/** Every visible person in the current region, nearest first. */
	List<Npc> people() {
		List<Npc> out = new ArrayList<>();
		for (Entity e : level().entities) {
			if (e instanceof Npc n && !n.hidden) {
				out.add(n);
			}
		}
		return out;
	}

	Npc person(String id) {
		for (Npc n : people()) {
			if (n.def.id().equals(id)) {
				return n;
			}
		}
		return null;
	}

	/**
	 * Places where a player could stand to talk to something at (tx, ty): free of walls and
	 * props, facing it, close enough that it gets the interact focus. Nearest first.
	 */
	List<float[]> standSpots(float tx, float ty) {
		List<float[]> out = new ArrayList<>();
		Level l = level();
		for (int dy = -22; dy <= 22; dy += 2) {
			for (int dx = -22; dx <= 22; dx += 2) {
				float x = tx + dx;
				float y = ty + dy;
				if ((dx == 0 && dy == 0) || l.blocked(x, y, l.hero.radius, false)) {
					continue;
				}
				int facing = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? Actor.LEFT : Actor.RIGHT) : (dy > 0 ? Actor.UP : Actor.DOWN);
				float fx = x + Actor.dirX(facing) * 10;
				float fy = y + Actor.dirY(facing) * 8 - 2;
				float d = (float) Math.hypot(fx - tx, fy - ty);
				if (d < 15 && Math.hypot(dx, dy) > 7) {
					out.add(new float[] {x, y, facing, d});
				}
			}
		}
		out.sort((a, b) -> Float.compare(a[3], b[3]));
		return out;
	}

	/** Walks up to someone and presses interact. True if a conversation happened. */
	boolean talkTo(Npc npc) {
		WorldScene w = world();
		Level l = level();
		int tries = 0;
		for (float[] s : standSpots(npc.x, npc.y)) {
			if (++tries > 12) {
				break;
			}
			place(s[0], s[1], (int) s[2]);
			tick();
			if (top() != w || w.level() != l) {
				settle();
				return false;
			}
			if (w.focus() == npc) {
				press(Button.INTERACT);
				if (top() instanceof DialogScene) {
					settle();
					return true;
				}
			}
		}
		notes.add("couldn't get in front of " + npc.def.id() + " in " + l.map.id);
		return false;
	}

	boolean talkTo(String id) {
		Npc n = person(id);
		if (n == null) {
			throw stuck(id + " isn't around in " + region());
		}
		return talkTo(n);
	}

	/** Stands somewhere outside, then steps into a trigger box. */
	void enter(MapData.Thing t) {
		int[] s = level().map.spawn("start");
		place(s[0] * Level.T + Level.T / 2f, s[1] * Level.T + Level.T - 2, Actor.DOWN);
		tick();
		if (top() != world()) {
			settle();
			return;
		}
		for (int ty = t.y(); ty <= t.y2(); ty++) {
			for (int tx = t.x(); tx <= t.x2(); tx++) {
				float px = tx * Level.T + Level.T / 2f;
				float py = ty * Level.T + Level.T - 2;
				if (!level().blocked(px, py, level().hero.radius, false)) {
					place(px, py, Actor.UP);
					tick();
					settle();
					return;
				}
			}
		}
		notes.add("trigger " + t.id() + " has no free tile");
	}

	List<MapData.Thing> things(String type) {
		List<MapData.Thing> out = new ArrayList<>();
		for (MapData.Thing t : level().map.things) {
			if (t.type().equals(type)) {
				out.add(t);
			}
		}
		return out;
	}

	/** Steps in front of a board or patrol post and presses interact. */
	boolean use(String type) {
		List<MapData.Thing> list = things(type);
		if (list.isEmpty()) {
			return false;
		}
		MapData.Thing t = list.get(0);
		float px = t.x() * Level.T + Level.T / 2f;
		float py = t.y() * Level.T + Level.T - 2;
		int tries = 0;
		for (float[] s : standSpots(px, py)) {
			if (++tries > 12) {
				break;
			}
			place(s[0], s[1], (int) s[2]);
			tick();
			if (top() != world()) {
				settle();
				return false;
			}
			if (world().focus() instanceof WorldScene.Spot spot && spot.type().equals(type)) {
				press(Button.INTERACT);
				if (top() != world()) {
					settle();
					return true;
				}
			}
		}
		notes.add("couldn't reach the " + type + " in " + region());
		return false;
	}

	// --- the title screen ---------------------------------------------------------------

	/** Title screen, empty slot, alone or co-op, a name, a look, and off we go. */
	void newStory(int slot, String name, boolean coop, String partnerName) {
		if (!(top() instanceof TitleScene)) {
			throw stuck("expected the title screen");
		}
		for (int i = 0; i < slot; i++) {
			press(Button.DOWN);
		}
		press(Button.CONFIRM);
		tick();
		if (!(top() instanceof ChoiceScene)) {
			throw stuck("an empty slot should ask alone or co-op");
		}
		if (coop) {
			press(Button.DOWN);
		}
		press(Button.CONFIRM);
		tick();
		if (!(top() instanceof CreateScene)) {
			throw stuck("expected the hero creator");
		}
		type(name);
		press(Button.CONFIRM);
		// try every row, then go back to wearing the player's own skin
		press(Button.DOWN);
		press(Button.RIGHT);
		press(Button.DOWN);
		press(Button.RIGHT);
		press(Button.RIGHT);
		press(Button.DOWN);
		press(Button.LEFT);
		press(Button.UP);
		press(Button.UP);
		press(Button.UP);
		press(Button.RIGHT);
		press(Button.CONFIRM);
		press(Button.CONFIRM);
		if (coop) {
			if (partnerName == null) {
				press(Button.CONFIRM);
				press(Button.CONFIRM);
			} else {
				press(Button.DOWN);
				press(Button.CONFIRM);
				type(partnerName);
				press(Button.CONFIRM);
				press(Button.DOWN);
				press(Button.DOWN);
				press(Button.DOWN);
				press(Button.CONFIRM);
			}
		}
		tick();
		if (game.save() == null || world() == null) {
			throw stuck("the story didn't start");
		}
	}

	/** Title screen, a saved slot, Continue. */
	void continueStory(int slot) {
		if (!(top() instanceof TitleScene)) {
			throw stuck("expected the title screen");
		}
		for (int i = 0; i < slot; i++) {
			press(Button.DOWN);
		}
		press(Button.CONFIRM);
		tick();
		if (!(top() instanceof ChoiceScene)) {
			throw stuck("a saved slot should offer Continue");
		}
		press(Button.CONFIRM);
		tick();
		settle();
	}

	// --- the story loop ----------------------------------------------------------------

	String progressKey() {
		SaveGame s = save();
		StringBuilder sb = new StringBuilder();
		sb.append(new TreeSet<>(s.world.flags)).append('|').append(new TreeSet<>(s.world.unlocked)).append('|')
				.append(s.world.chapter).append('|');
		for (QuestState q : s.quests.active) {
			sb.append(q.id).append(q.done ? "+" : "").append(',');
		}
		return sb.toString();
	}

	/** Plays until a story flag is set. */
	void playUntil(String flag) {
		playUntil(flag, () -> save().world.flags.contains(flag));
	}

	/** Plays until the condition holds: quests, people, cutscenes, notices when stuck. */
	void playUntil(String what, java.util.function.BooleanSupplier done) {
		Set<String> states = new HashSet<>();
		int quiet = 0;
		for (int round = 0; round < 3000; round++) {
			settle();
			if (done.getAsBoolean()) {
				timeline.add(what + " at level " + save().hero.level + " (chapter " + save().world.chapter + ", "
						+ boardQuestsDone + " notices, " + days + " days)");
				return;
			}
			if (explorer && save().world.chapter != exploredChapter) {
				exploredChapter = save().world.chapter;
				chatWithEveryone();
				bumpIntoExits();
				settle();
			}
			String before = progressKey();
			// a tale waiting on somebody to talk to keeps "doing" its quest without getting anywhere,
			// so only real progress counts here; otherwise go and look for whoever has a '!'
			boolean moved = finishStoryQuests() && !progressKey().equals(before);
			if (!moved) {
				moved = sweep(true);
			}
			if (!moved) {
				String unmarked = progressKey();
				moved = sweep(false);
				if (moved && !progressKey().equals(unmarked)) {
					notes.add("progress came from someone without a '!' marker (" + progressBy + ")");
				}
			}
			String after = progressKey();
			if (moved && !after.equals(before) && states.add(after)) {
				quiet = 0;
				continue;
			}
			// nothing new: grow a little and try again, like the game tells you to
			quiet++;
			int gate = nextGate();
			if (gate < 0 || quiet > 40) {
				throw stuck("the story has nowhere to go (gate " + gate + ", tries " + quiet + ")");
			}
			grind(gate);
		}
		throw stuck("too many rounds");
	}

	/** Plays long stories to their end, one step after another, wherever the next one is. With several, all at the same time. */
	void play(Sagas.Saga... sagas) {
		int quiet = 0;
		String was = "";
		for (int round = 1; ; round++) {
			StringBuilder open = new StringBuilder();
			for (Sagas.Saga saga : sagas) {
				if (!flag(saga.over)) {
					open.append(open.isEmpty() ? "" : "; ").append(saga.id).append(" stops after ").append(Sagas.told(save(), saga)).append(" of ")
							.append(saga.parts.size()).append(" parts, ").append(Sagas.state(save(), world().story(), saga)).append(": ")
							.append(Sagas.next(save(), world().story(), saga));
				}
			}
			if (open.isEmpty()) {
				break;
			}
			if (quiet > 3) {
				throw stuck(open.toString());
			}
			settle();
			finishStoryQuests();
			ticks(SECOND * 5); // some parts begin by themselves, once the big letters are gone
			settle();
			for (String r : openRegions()) {
				if (regionHasLeads(r)) {
					visit(r, true);
				}
			}
			if (progressKey().equals(was) || sagas.length > 1 && round % 6 == 0) {
				// nobody was waiting, so it's something to look at: everywhere
				for (String r : openRegions()) {
					visit(r, false);
				}
			}
			String now = progressKey();
			quiet = now.equals(was) ? quiet + 1 : 0;
			was = now;
		}
		for (Sagas.Saga saga : sagas) {
			timeline.add(saga.id + " told in " + saga.parts.size() + " parts");
		}
	}

	/** Goes somewhere and does whatever there is to do for a story: runs after people, looks at things, talks. */
	void visit(String r, boolean onlyMarked) {
		lastAction = "walking into " + r;
		goTo(r);
		if (!region().equals(r)) {
			return;
		}
		ticks(70); // some parts begin by themselves, a moment after arriving
		settle();
		if (region().equals(r)) {
			runDown();
		}
		if (region().equals(r)) {
			lightLamps(null);
		}
		if (region().equals(r)) {
			useThings();
		}
		if (!region().equals(r)) {
			return;
		}
		for (Npc n : people()) {
			if (onlyMarked && !n.marker.equals("!") || n.hidden || !level().entities.contains(n)) {
				continue;
			}
			lastAction = "talking to " + n.def.id() + " in " + r;
			talkTo(n);
			if (!region().equals(r)) {
				return;
			}
		}
		takeTheFerry();
	}

	String lastAction = "";

	/** When set, the bot also chats with everybody and walks into every exit once per chapter. */
	boolean explorer;
	private int exploredChapter = -1;

	List<String> openRegions() {
		List<String> out = new ArrayList<>();
		for (var r : Regions.all()) {
			if (unlocked(r.id())) {
				out.add(r.id());
			}
		}
		return out;
	}

	/** Talks to every visible person in every open region, twice, so second visits get played too. */
	void chatWithEveryone() {
		for (String r : openRegions()) {
			for (int pass = 0; pass < 2; pass++) {
				goTo(r);
				if (!region().equals(r)) {
					continue;
				}
				List<String> ids = new ArrayList<>();
				for (Npc n : people()) {
					ids.add(n.def.id());
				}
				for (String id : ids) {
					if (!region().equals(r)) {
						goTo(r);
					}
					Npc n = person(id);
					if (n != null) {
						lastAction = "chatting with " + id + " in " + r;
						talkTo(n);
					}
				}
			}
		}
	}

	/** Steps onto every exit tile in every open region: travel or the "you can't go there yet" scene. */
	void bumpIntoExits() {
		for (String r : openRegions()) {
			goTo(r);
			if (!region().equals(r)) {
				continue;
			}
			List<MapData.Thing> exits = things("exit");
			for (MapData.Thing e : exits) {
				goTo(r);
				if (!region().equals(r)) {
					break;
				}
				// exits rest for a moment after arriving or after a "not yet"
				ticks(130);
				boolean placed = false;
				for (int ty = e.y(); ty <= e.y2() && !placed; ty++) {
					for (int tx = e.x(); tx <= e.x2() && !placed; tx++) {
						float px = tx * Level.T + Level.T / 2f;
						float py = ty * Level.T + Level.T / 2f;
						if (!level().blocked(px, py, 3, false)) {
							place(px, py, Actor.DOWN);
							placed = true;
						}
					}
				}
				if (!placed) {
					notes.add("exit to " + e.target() + " in " + r + " has no free tile");
					continue;
				}
				lastAction = "walking out of " + r + " toward " + e.target();
				tick();
				settle();
				boolean through = region().equals(e.target());
				boolean refused = !through && region().equals(r);
				if (refused) {
					int tx = (int) (level().hero.x / Level.T);
					int ty = (int) (level().hero.y / Level.T);
					if (tx >= e.x() && tx <= e.x2() && ty >= e.y() && ty <= e.y2()) {
						notes.add("a closed exit to " + e.target() + " in " + r + " left the hero standing on it");
					}
				}
				if (!through && !refused) {
					notes.add("exit to " + e.target() + " in " + r + " led to " + region());
				}
				if (through && !e.extra().isEmpty() && level().map.spawns.get(e.extra()) == null) {
					notes.add("exit to " + e.target() + " uses missing spawn " + e.extra());
				}
			}
		}
	}

	/** Talks to people and walks into scenes across every open region. */
	boolean sweep(boolean onlyMarked) {
		boolean any = false;
		progressBy = null;
		List<String> regions = new ArrayList<>();
		regions.add(region());
		for (var r : Regions.all()) {
			if (!regions.contains(r.id()) && unlocked(r.id())) {
				regions.add(r.id());
			}
		}
		for (String r : regions) {
			if (!unlocked(r)) {
				continue;
			}
			if (onlyMarked && !regionHasLeads(r)) {
				continue;
			}
			lastAction = "walking into " + r;
			String beforeWalk = progressKey();
			goTo(r);
			any |= madeProgress(beforeWalk);
			if (!region().equals(r)) {
				any = true;
				continue;
			}
			for (MapData.Thing t : things("trigger")) {
				if (!flag("trig." + t.id()) && (t.extra().isEmpty() || world().story().allFlags(t.extra()))) {
					String before = progressKey();
					lastAction = "trigger " + t.id() + " in " + r;
					enter(t);
					any |= madeProgress(before);
					if (!region().equals(r)) {
						break;
					}
				}
			}
			if (!region().equals(r)) {
				continue;
			}
			lastAction = "running after somebody in " + r;
			any |= runDown();
			if (!region().equals(r)) {
				continue;
			}
			String beforeLamps = progressKey();
			lastAction = "lighting lamps and using things in " + r;
			lightLamps(null);
			useThings();
			any |= madeProgress(beforeLamps);
			if (!region().equals(r)) {
				continue;
			}
			for (Npc n : people()) {
				if (onlyMarked && !n.marker.equals("!")) {
					continue;
				}
				if (n.hidden || !level().entities.contains(n)) {
					continue;
				}
				String before = progressKey();
				lastAction = "talking to " + n.def.id() + " in " + r;
				talkTo(n);
				any |= madeProgress(before);
				if (!region().equals(r) || world().level() == null) {
					break;
				}
			}
		}
		return any;
	}

	/** What first moved the story along in the last sweep, with the flags it set. */
	String progressBy;

	private boolean madeProgress(String before) {
		String after = progressKey();
		if (after.equals(before)) {
			return false;
		}
		if (progressBy == null) {
			Set<String> gained = new TreeSet<>(java.util.Arrays.asList(after.substring(1, after.indexOf(']')).split(", ")));
			gained.removeAll(java.util.Arrays.asList(before.substring(1, before.indexOf(']')).split(", ")));
			progressBy = lastAction + (gained.isEmpty() ? "" : ", which set " + gained);
		}
		return true;
	}

	/** Somebody is on the run here: after them, until they've had enough. */
	private boolean runDown() {
		if (world().runner() == null || !world().raceDoors().isEmpty()) {
			return false;
		}
		String before = progressKey();
		long start = ticks;
		String map = region();
		while (world().runner() != null && region().equals(map)) {
			if (ticks - start > SECOND * 60 * 3) {
				throw stuck("couldn't catch " + world().runner().def.id() + " in " + map);
			}
			Npc r = world().runner();
			float[] p = level().nearestFree(r.x + 7, r.y + 5, level().hero.radius);
			place(p[0], p[1], Actor.UP);
			ticks(4);
			if (top() != world()) {
				break;
			}
			if (restless > 0 && leftRunning.add(before + " chase") && leaves(restless)) {
				settle(); // and there it is again, or the chase has to be asked for once more
				if (!region().equals(map)) {
					break;
				}
			}
		}
		settle();
		return !progressKey().equals(before);
	}

	/** Does a region have a marked person or a live trigger right now? Read from the map, no travel. */
	private boolean regionHasLeads(String r) {
		if (!Sagas.marks(save(), world().story(), r).isEmpty()) {
			return true;
		}
		for (Chases.Chase c : Chases.all()) {
			if (c.kind() != Chases.Kind.RACE && c.region().equals(r) && world().story().allFlags(c.when())) {
				return true;
			}
		}
		MapData data = WorldScene.map(r);
		for (MapData.Thing t : data.things) {
			if (t.type().equals("trigger") && !flag("trig." + t.id()) && (t.extra().isEmpty() || world().story().allFlags(t.extra()))) {
				return true;
			}
			if (t.type().equals("npc") && !flag("hide." + t.id())) {
				boolean present = true;
				boolean marked = false;
				for (String rule : t.target().isEmpty() ? new String[0] : t.target().split(" ")) {
					if (rule.startsWith("if:")) {
						present &= world().story().allFlags(rule.substring(3));
					} else if (rule.startsWith("mark:") && world().story().allFlags(rule.substring(5))) {
						marked = true;
					}
				}
				if (present && marked) {
					return true;
				}
			}
		}
		// the sun walks along with you, so its '!' can turn up in any hour (the game works it out the same way)
		if (flag("sun.with") && !flag("sun.away") && !flag("morning")) {
			String talk = game.script().has("talk_sun_" + r) ? "talk_sun_" + r : "talk_sun";
			return world().story().hasNews(talk);
		}
		return false;
	}

	/** The lowest level the script ever asks for that the hero hasn't reached yet, or -1. */
	int nextGate() {
		int lvl = save().hero.level;
		int best = -1;
		for (var e : game.script().all().entrySet()) {
			for (Script.Line l : e.getValue()) {
				if (l instanceof Script.Cond c && c.test().equals("level")) {
					int need = Integer.parseInt(c.args()[0]);
					if (need > lvl && (best < 0 || need < best)) {
						best = need;
					}
				}
			}
		}
		return best;
	}

	// --- SkyBlock, as far as Lanternbound can tell -------------------------------------

	/** Does the SkyBlock part of every active story or co-op quest. */
	boolean finishStoryQuests() {
		boolean any = false;
		// what the story waits for comes first; and after somebody has left and come back it's another log with the same quests
		List<String> ids = new ArrayList<>();
		for (QuestState q : save().quests.active) {
			ids.add(q.id.startsWith("st") ? 0 : ids.size(), q.id);
		}
		for (String id : ids) {
			QuestState q = save().quests.byId(id);
			QuestDef def = q == null ? null : core.quests.get(id);
			if (def != null && def.type != QuestDef.Type.BOARD && !q.done) {
				doSkyblock(q, def);
				storyQuestsDone++;
				any = true;
			}
		}
		if (any) {
			settle();
		}
		return any;
	}

	void doSkyblock(QuestState q, QuestDef def) {
		boolean waiting = false;
		SaveGame mine = save();
		if (restless > 0 && !mine.quests.active.contains(q)) {
			return;
		}
		for (int i = 0; i < def.goals.size() && !q.done; i++) {
			if (save() != mine) {
				return; // left and came back in between: this is an old copy of the quest
			}
			Goal g = q.goals(def).get(i);
			if (g.kind == Goal.Kind.DEED) {
				// done down here, not up in SkyBlock: patrols, lamps, or somebody to talk to
				if (!doDeed(q, i, g)) {
					waiting = true;
				}
				if (def.anyOf && !waiting) {
					break;
				}
				continue;
			}
			int guard = 0;
			while (!q.done && (q.target[i] < 0 || q.total(i) < q.target[i] - 1e-6)) {
				if (++guard > 400) {
					throw stuck("quest " + q.id + " goal " + i + " (" + g.kind + ") never filled up");
				}
				double need = q.target[i] < 0 ? 1 : q.target[i] - q.total(i);
				// what the game learns along the way can turn a job into another one
				g = q.goals(def).get(i);
				for (SbEvent e : events(g, need)) {
					core.inject(e);
				}
			}
			if (def.anyOf) {
				break;
			}
		}
		if (!q.done && !waiting && save() == mine) {
			throw stuck("quest " + q.id + " didn't finish after its goals were met");
		}
	}

	// --- deeds: the parts of a quest done in Lanternbound itself --------------------------

	int wantTier;
	int deedsDone;

	/**
	 * Fills one deed goal the way a player would: patrols for anything fought or found on
	 * patrol, lamps for lamps. False when it can't be done yet, or when it's a story errand,
	 * which the sweep does by talking to whoever has the "!" over their head.
	 */
	boolean doDeed(QuestState q, int i, Goal g) {
		String key = g.filter;
		if (key.startsWith("lamp")) {
			return lampDeed(q, i, key);
		}
		String region = deedRegion(key);
		if (region == null || !unlocked(region)) {
			return false;
		}
		if (key.startsWith("ghost:") && Ghosts.joins(world().story(), region) == null) {
			return false; // nobody has lit that lantern yet
		}
		int tier = key.startsWith("patrol+2") ? 2 : key.startsWith("patrol+1") ? 1 : 0;
		int guard = 0;
		SaveGame mine = save();
		while (!q.done && q.total(i) < q.target[i] - 1e-6) {
			if (++guard > 40) {
				throw stuck("deed " + key + " for " + q.id + " never filled up after 40 patrols");
			}
			goTo(region);
			if (save() != mine) {
				return false;
			}
			if (!region().equals(region)) {
				return false;
			}
			int need = Regions.get(region).level() + (tier == 1 ? 2 : tier == 2 ? 6 : 0);
			if (tier > 0 && save().hero.level < need) {
				grind(need);
				if (save().hero.level < need) {
					return false;
				}
				goTo(region);
			}
			int patrolsBefore = patrolsDone;
			patrol(tier);
			if (patrolsDone == patrolsBefore) {
				return false;
			}
			deedsDone++;
		}
		return true;
	}

	/** Would a player be able to finish this notice right now? Locked patrol tiers say no. */
	boolean canDo(QuestDef def) {
		boolean any = false;
		boolean all = true;
		for (Goal g : def.goals) {
			boolean ok = g.kind != Goal.Kind.DEED || deedPossible(g.filter);
			any |= ok;
			all &= ok;
		}
		return def.anyOf ? any : all;
	}

	private boolean deedPossible(String key) {
		if (key.startsWith("lamp")) {
			return false;
		}
		String region = deedRegion(key);
		if (region == null || !unlocked(region)) {
			return false;
		}
		if (key.startsWith("patrol+")) {
			for (var b : dev.softwarevault.lanternbound.game.data.Bosses.all()) {
				if (b.region().equals(region) && !flag("boss." + b.id())) {
					return false;
				}
			}
		}
		return true;
	}

	/** Where a deed can be done: the place in its key, or wherever its foe, bounty or loot lives. */
	String deedRegion(String key) {
		int at = key.indexOf('@');
		if (at >= 0) {
			return key.substring(at + 1);
		}
		if (key.startsWith("bounty:")) {
			return Bounties.get(key.substring(7)).region();
		}
		for (Ghosts.Ghost g : Ghosts.all()) {
			if (key.equals("ghost:" + g.id())) {
				return g.region();
			}
		}
		for (RegionDef r : Regions.all()) {
			if (!unlocked(r.id()) || WorldScene.map(r.id()).things.stream().noneMatch(t -> t.type().equals("patrol"))) {
				continue;
			}
			if (key.equals("patrol") || key.equals("kill")) {
				return r.id();
			}
			for (String foe : r.foes()) {
				if (key.equals("kill:" + foe) || key.equals("loot:" + Enemies.get(foe).drop())) {
					return r.id();
				}
			}
			if (!r.elite().isEmpty() && (key.equals("kill:" + r.elite()) || key.equals("loot:" + Enemies.get(r.elite()).drop()))) {
				return r.id();
			}
		}
		return null;
	}

	private boolean lampDeed(QuestState q, int i, String key) {
		String map;
		String kind = null;
		if (key.startsWith("lamp@")) {
			map = key.substring(5);
		} else if (key.contains("@")) {
			map = key.substring(key.indexOf('@') + 1);
			kind = key.substring(5, key.indexOf('@'));
		} else {
			return false;
		}
		if (!unlocked(map)) {
			return false;
		}
		goTo(map);
		lightLamps(kind);
		return q.done || q.total(i) >= q.target[i] - 1e-6;
	}

	/** Walks up to every lamp on this map that's ready to light and lights it. */
	boolean lightLamps(String onlyKind) {
		boolean any = false;
		String map = region();
		for (MapData.Thing t : things("lamp")) {
			if (onlyKind != null && !onlyKind.equals(t.target())) {
				continue;
			}
			if (flag(Lamps.flag(map, t.target(), t.id()))) {
				continue;
			}
			String cond = t.extra();
			if (cond.startsWith("if:") && !world().story().allFlags(cond.substring(3))
					|| cond.startsWith("need:") && !world().story().allFlags(cond.substring(5))) {
				continue;
			}
			if (useSpot(t, "lamp")) {
				any = true;
				if (!region().equals(map)) {
					return true;
				}
			}
		}
		return any;
	}

	private boolean beenHome;

	/**
	 * Goes into Hearth House once, tries everything in it, and walks out through the door again
	 * the way a player does. Leaves the hero where they came from.
	 */
	private void visitHome(MapData.Thing door) {
		beenHome = true;
		String map = region();
		useSpot(door, "use");
		if (!region().equals("home")) {
			throw stuck("the door of Hearth House led to " + region());
		}
		useThings();
		MapData.Thing out = things("exit").get(0);
		ticks(130);
		place(out.x() * Level.T + Level.T * 1.5f, out.y() * Level.T + 4, Actor.DOWN);
		hold(Button.DOWN, 40);
		settle();
		if (!region().equals(map)) {
			throw stuck("walking out of Hearth House led to " + region());
		}
	}

	/** Uses things like an old lantern on the stairs, but never climbs down the well by itself. */
	void useThings() {
		String map = region();
		for (MapData.Thing t : things("use")) {
			String[] u = t.extra().split(" ", 2);
			if (t.target().equals("hs_well") || u.length > 1 && !world().story().allFlags(u[1].substring(3))) {
				continue;
			}
			if (t.target().equals("home_door")) {
				if (!beenHome || save().quests.isActive("t_ama_11")) {
					visitHome(t);
				}
				continue;
			}
			if (t.id().endsWith("_ferry")) {
				continue; // that one leads away from here: only once everybody has been talked to
			}
			useSpot(t, "use");
			if (!region().equals(map)) {
				return;
			}
		}
	}

	private final Set<String> ferries = new HashSet<>();

	/** Every boat gets taken once, when there's nothing left to do on this side. */
	private void takeTheFerry() {
		for (MapData.Thing t : things("use")) {
			String[] u = t.extra().split(" ", 2);
			if (t.id().endsWith("_ferry") && (u.length < 2 || world().story().allFlags(u[1].substring(3))) && ferries.add(t.id())) {
				useSpot(t, "use");
				return;
			}
		}
	}

	private boolean useSpot(MapData.Thing t, String type) {
		float px = t.x() * Level.T + Level.T / 2f;
		float py = t.y() * Level.T + Level.T - 2;
		int tries = 0;
		for (float[] spot : standSpots(px, py)) {
			if (++tries > 14) {
				break;
			}
			place(spot[0], spot[1], (int) spot[2]);
			tick();
			if (top() != world()) {
				settle();
				return false;
			}
			if (world().focus() instanceof WorldScene.Spot sp && sp.type().equals(type) && sp.id().equals(t.id())) {
				press(Button.INTERACT);
				settle();
				return true;
			}
		}
		notes.add("couldn't reach " + type + " " + t.id() + " in " + region());
		return false;
	}

	static Island islandFor(Goal g, Island fallback) {
		return g.islands.isEmpty() ? fallback : g.islands.iterator().next();
	}

	/** SkyBlock events that move one goal forward by about {@code need}. */
	static List<SbEvent> events(Goal g, double need) {
		List<SbEvent> out = new ArrayList<>();
		int n = (int) Math.max(1, Math.min(60, Math.ceil(need)));
		Skill skill = g.skill == null ? Skill.FARMING : g.skill;
		// zone goals happen in their zone, on that zone's island
		String zone = g.areas.isEmpty() ? "" : Zones.proper(g.areas.iterator().next());
		Island here = zone.isEmpty() ? islandFor(g, Island.HUB) : Zones.islandOf(zone);
		switch (g.kind) {
			case SKILL_XP -> out.add(new SbEvent.SkillXp(here, skill, Math.ceil(need) + 1, 1, 20, zone));
			case SKILL_HITS -> out.add(new SbEvent.SkillXp(here, skill, 8, n, 20, zone));
			case LEVEL_UP -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.SkillLevelUp(Island.HUB, skill, 21 + i));
				}
			}
			case SLAYER -> {
				String boss = switch (g.filter) {
					case "spider" -> "Tarantula Broodfather";
					case "wolf" -> "Sven Packmaster";
					case "enderman" -> "Voidgloom Seraph";
					case "blaze" -> "Inferno Demonlord";
					case "vampire" -> "Riftstalker Bloodfiend";
					default -> "Revenant Horror";
				};
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.SlayerKill(Island.HUB, boss, Math.max(1, g.min)));
				}
			}
			case DUNGEON -> {
				String floor = g.filter.equals("M") ? "M" + Math.max(1, g.min) : g.min <= 0 ? "E" : "F" + g.min;
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.DungeonClear(Island.DUNGEON, floor));
				}
			}
			case DUNGEON_RANK -> {
				String floor = g.min <= 0 ? "E" : "F" + Math.min(7, g.min);
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.DungeonScore(Island.DUNGEON, floor, 300, g.filter.isEmpty() ? "S" : g.filter));
				}
			}
			case COMMISSION -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.Commission(islandFor(g, Island.DWARVEN_MINES), "Goblin Slayer"));
				}
			}
			case VISITOR -> {
				String rarity = switch (g.min) {
					case 0, 1 -> "UNCOMMON";
					case 2 -> "RARE";
					case 3 -> "LEGENDARY";
					default -> "MYTHIC";
				};
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.Visitor(Island.GARDEN, "Visitor", rarity));
				}
			}
			case SEA_CREATURE -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.SeaCreature(islandFor(g, Island.HUB), "Sea Walker", SbEvent.Rarity.values()[g.min]));
				}
			}
			case TROPHY_FISH -> {
				String tier = switch (g.min) {
					case 0 -> "BRONZE";
					case 1 -> "SILVER";
					case 2 -> "GOLD";
					default -> "DIAMOND";
				};
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.TrophyFish(Island.CRIMSON_ISLE, "Sulphur Skitter", tier));
				}
			}
			case RARE_DROP -> {
				int tier = g.filter.equals("PET") ? 0 : Math.max(1, g.min);
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.RareDrop(islandFor(g, Island.HUB), tier, "a drop"));
				}
			}
			case SOUL -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.SoulFound(Island.HUB, g.filter.equals("enigma")));
				}
			}
			case DRAGON -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.DragonKill(Island.END, g.filter.isEmpty() ? "Superior" : g.filter));
				}
			}
			case KUUDRA -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.KuudraKill(Island.KUUDRA, Math.max(1, g.min)));
				}
			}
			case PEST -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.PestKill(Island.GARDEN, "Beetle"));
				}
			}
			case GOLDEN_GOBLIN -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.GoldenGoblin(Island.DWARVEN_MINES));
				}
			}
			case BURROW -> {
				for (int i = 0; i < n; i++) {
					out.add(new SbEvent.Burrow(Island.HUB));
				}
			}
			case VISIT -> out.add(new SbEvent.IslandEnter(g.islands.iterator().next()));
			case AREA -> out.add(new SbEvent.AreaEnter(here, zone));
			case EXPLORE -> {
				// walk everywhere; the quest counts each place once
				if (g.islands.isEmpty()) {
					for (Island island : Island.values()) {
						if (island != Island.UNKNOWN) {
							out.add(new SbEvent.IslandEnter(island));
						}
					}
				} else {
					Island island = g.islands.iterator().next();
					for (String z : Zones.of(island)) {
						out.add(new SbEvent.AreaEnter(island, Zones.proper(z)));
					}
				}
			}
		}
		return out;
	}

	// --- growing stronger --------------------------------------------------------------

	boolean takingNotices;
	Rank highestRank = Rank.HARD;
	boolean wantPatrol;

	/** Takes notices, does them in SkyBlock and runs the odd patrol until the hero reaches a level. */
	void grind(int target) {
		if (grinding) {
			// a notice that needs a stronger hero can't be what makes the hero stronger
			return;
		}
		grinding = true;
		try {
			growTo(target);
		} finally {
			grinding = false;
		}
	}

	private boolean grinding;

	private void growTo(int target) {
		// notices that turned out to need a stronger hero first; they wait until the growing is done
		List<QuestState> tooHard = new ArrayList<>();
		int rounds = 0;
		while (save().hero.level < target) {
			if (++rounds > 400) {
				throw stuck("couldn't reach level " + target);
			}
			takeNotices();
			List<QuestState> mine = new ArrayList<>();
			for (QuestState q : save().quests.active) {
				QuestDef def = core.quests.get(q.id);
				if (def != null && def.type == QuestDef.Type.BOARD && !q.done && !tooHard.contains(q)) {
					mine.add(q);
				}
			}
			if (mine.isEmpty()) {
				platform.nextDay();
				days++;
				// a brutal notice now and then, like a player having a good week
				highestRank = days % 3 == 0 ? Rank.BRUTAL : Rank.HARD;
				continue;
			}
			for (QuestState q : mine) {
				QuestDef def = core.quests.get(q.id);
				doSkyblock(q, def);
				if (!q.done) {
					tooHard.add(q);
					continue;
				}
				boardQuestsDone++;
				ranksDone.merge(def.rank, 1, Integer::sum);
			}
			settle();
			if (flag("patrols") && save().hero.level >= dev.softwarevault.lanternbound.game.combat.HeroStats.PATROL_LEVEL
					&& rounds % 3 == 0) {
				patrol();
			}
		}
		timeline.add("lv " + save().hero.level + " after " + boardQuestsDone + " notices, " + patrolsDone + " patrols, "
				+ days + " days, chapter " + save().world.chapter);
	}

	/** Visits every open notice board and takes what fits until the log is full. */
	void takeNotices() {
		List<String> regions = new ArrayList<>();
		regions.add(region());
		for (var r : Regions.all()) {
			if (!regions.contains(r.id()) && unlocked(r.id())) {
				regions.add(r.id());
			}
		}
		for (String r : regions) {
			if (!save().quests.hasFreeSlot(core.quests)) {
				return;
			}
			if (WorldScene.map(r).things.stream().noneMatch(t -> t.type().equals("board"))) {
				continue;
			}
			goTo(r);
			if (!region().equals(r)) {
				continue;
			}
			takingNotices = true;
			use("board");
			takingNotices = false;
		}
	}

	private void boardStep(BoardScene b) {
		List<String> offers = b.offers();
		if (!takingNotices || offers.isEmpty() || !save().quests.hasFreeSlot(core.quests)) {
			press(Button.BACK);
			return;
		}
		// take the first notice that suits; skip the rest; leave when nothing suits
		for (int i = 0; i < offers.size(); i++) {
			QuestDef def = core.quests.get(offers.get(i));
			if (def.rank.ordinal() <= highestRank.ordinal() && canDo(def)) {
				int guard = 0;
				while (b.index() != i && guard++ < 10) {
					press(Button.RIGHT);
				}
				int before = save().quests.active.size();
				press(Button.CONFIRM);
				if (save().quests.active.size() != before + 1) {
					throw stuck("taking notice " + def.id + " did nothing");
				}
				return;
			}
		}
		press(Button.BACK);
	}

	void patrol() {
		patrol(0);
	}

	void patrol(int tier) {
		if (things("patrol").isEmpty()) {
			return;
		}
		long expBefore = totalExp();
		wantPatrol = true;
		wantTier = tier;
		boolean started = use("patrol");
		wantPatrol = false;
		wantTier = 0;
		settle();
		if (started && totalExp() > expBefore) {
			patrolsDone++;
		}
		expFromPatrols += totalExp() - expBefore;
	}

	long totalExp() {
		return dev.softwarevault.lanternbound.game.combat.HeroStats.totalExpFor(save().hero.level) + save().hero.exp;
	}

	// --- fighting, bluntly -------------------------------------------------------------

	private int hitClock;

	/** One tick of an arena: chip away at whatever is awake so every phase of a boss gets played. */
	void fight(WorldScene w) {
		Level l = w.level();
		Hero h = l.hero;
		if (!letHeroFall || defeats >= 2) {
			h.hp = Math.max(h.hp, h.maxHp / 2);
		}
		if (++hitClock >= 18) {
			hitClock = 0;
			for (Enemy e : l.enemies()) {
				if (e.dead()) {
					continue;
				}
				if (e instanceof Boss b) {
					if (!b.awake() || b.dying()) {
						continue;
					}
					e.invulnerable = 0;
					e.hurt(l, Math.max(1, Math.min(e.hp, e.maxHp / 5 + 1)), 0, 0, false);
				} else {
					e.invulnerable = 0;
					e.hurt(l, e.hp, 0, 0, false);
				}
				break;
			}
		}
		tick();
	}
}
