package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.content.Chases;
import dev.softwarevault.lanternbound.game.content.Chases.Chase;
import dev.softwarevault.lanternbound.game.content.Chases.Kind;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.story.StoryHost;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;

/**
 * Somebody on the loose in the region the hero walks in: a goose with a mailbag, a courier who is
 * nine years late, a race from door to door. {@link Chases} says who runs where; this moves them,
 * watches how close the hero gets and says when it's over.
 */
final class Pursuit {
	/** How near the hero gets before somebody who is being chased has had enough. */
	private static final float SHY = 48;
	/** Being at a door, or in the way. */
	private static final float NEAR = 17;
	/** How often somebody running in circles has to be stopped. */
	private static final int BUMPS = 3;

	private final Game game;
	private final WorldScene world;
	private Level level;
	private Chase chase;
	private Npc runner;
	private final List<float[]> path = new ArrayList<>();
	private final List<float[]> doors = new ArrayList<>();
	private boolean[] done = {};
	/** The place it is standing at or running to. */
	private int at;
	private boolean running;
	private float clock;
	private float call;
	private float stuck;
	private float pace;
	private int bumps;
	private float slippery;
	/** How often this race has been lost, so that it gets a little easier. */
	private int losses;
	private float countdown;

	Pursuit(Game game, WorldScene world) {
		this.game = game;
		this.world = world;
	}

	/** The region has changed, or is about to: whoever was running is out of sight. */
	void leave() {
		chase = null;
		runner = null;
		level = null;
	}

	boolean on() {
		return chase != null;
	}

	Kind kind() {
		return chase == null ? null : chase.kind();
	}

	Npc runner() {
		return runner;
	}

	/** Every door of the race that is still to do. */
	List<float[]> open() {
		List<float[]> out = new ArrayList<>();
		for (int i = 0; chase != null && i < doors.size(); i++) {
			if (!done[i]) {
				out.add(doors.get(i));
			}
		}
		return out;
	}

	/** Looks whether anybody here ought to be running; called now and then while the hero walks about. */
	void sync() {
		if (chase != null || world.level() == null || world.inArena()) {
			return;
		}
		for (Chase c : Chases.all()) {
			if (c.kind() != Kind.RACE && c.region().equals(world.level().map.id) && world.story().allFlags(c.when())) {
				begin(c);
				return;
			}
		}
	}

	void race(String id) {
		Chase c = Chases.get(id);
		if (world.level() != null && c.region().equals(world.level().map.id)) {
			begin(c);
			countdown = 1.2f;
			// how the race stands is written where the name of the place would be
			world.noBanner();
		}
	}

	private void begin(Chase c) {
		Level here = world.level();
		Npc n = here.npc(c.who());
		if (n == null || n.hidden) {
			return;
		}
		path.clear();
		doors.clear();
		for (int i = 1; place(here, c.path() + i) != null; i++) {
			path.add(place(here, c.path() + i));
		}
		for (int i = 1; !c.doors().isEmpty() && place(here, c.doors() + i) != null; i++) {
			doors.add(place(here, c.doors() + i));
		}
		if (path.size() < 2) {
			return;
		}
		level = here;
		chase = c;
		runner = n;
		runner.solid = false;
		done = new boolean[doors.size()];
		at = 0;
		running = c.kind() == Kind.LOOP;
		clock = 0;
		stuck = 0;
		bumps = 0;
		slippery = 0;
		call = 2;
		pace = c.speed();
		float[] from = path.get(0);
		runner.x = runner.prevX = from[0];
		runner.y = runner.prevY = from[1];
		if (c.kind() != Kind.LEAD && world.songbookSong() == null) {
			game.music("goose");
		}
		if (c.kind() == Kind.RACE) {
			pace = fair(c);
			running = true;
			at = 1;
		}
	}

	private static float[] place(Level level, String id) {
		for (MapData.Thing t : level.map.things) {
			if (t.type().equals("place") && t.id().equals(id)) {
				return new float[] {t.x() * Level.T + Level.T / 2f, t.y() * Level.T + Level.T - 2};
			}
		}
		return null;
	}

	/**
	 * How fast a rival has to be to lose narrowly to a hero who knows the way: the hero's round is
	 * walked in the best order there is, at the hero's own speed, and the rival needs a bit longer
	 * for its own. Every race lost gives a little more room.
	 */
	private float fair(Chase c) {
		float far = 0;
		for (int i = 1; i < path.size(); i++) {
			far += level.walk(path.get(i - 1)[0], path.get(i - 1)[1], path.get(i)[0], path.get(i)[1], runner.radius);
		}
		Hero h = level.hero;
		float best = round(h.x, h.y, new boolean[doors.size()], 0);
		float seconds = best / h.pace() * (c.speed() + losses * 0.1f);
		return far / Math.max(4, seconds);
	}

	/** The shortest way round every door that is left, from here. */
	private float round(float x, float y, boolean[] been, int n) {
		if (n == doors.size()) {
			return 0;
		}
		float best = Float.MAX_VALUE;
		for (int i = 0; i < doors.size(); i++) {
			if (!been[i]) {
				been[i] = true;
				float[] d = doors.get(i);
				best = Math.min(best, level.walk(x, y, d[0], d[1], level.hero.radius) + round(d[0], d[1], been, n + 1));
				been[i] = false;
			}
		}
		return best;
	}

	/** One tick; only while nothing is on top of the world. */
	void tick(float dt) {
		if (chase == null) {
			return;
		}
		if (world.level() != level || runner.hidden || runner.removed || chase.kind() != Kind.RACE && !world.story().allFlags(chase.when())) {
			end();
			return;
		}
		clock += dt;
		slippery -= dt;
		Hero hero = level.hero;
		switch (chase.kind()) {
			case FLEE -> flee(hero, dt);
			case LEAD -> lead(hero, dt);
			case LOOP -> loop(hero, dt);
			case RACE -> race(hero, dt);
		}
	}

	private void end() {
		if (runner != null) {
			runner.solid = false;
		}
		chase = null;
		runner = null;
		world.startMusic();
	}

	private void over(String label) {
		end();
		world.runScript(label);
	}

	private void honk(float pitch) {
		if (chase.who().equals("goose")) {
			game.audio().play("honk", 0.55f, pitch * level.rng.range(0.95f, 1.06f));
			runner.emote("excl", 0.7f);
		}
	}

	/** Runs toward the place it is heading for; true once it is there. */
	private boolean run(float speed, float dt) {
		float[] to = path.get(at);
		float dx = to[0] - runner.x;
		float dy = to[1] - runner.y;
		if (dx * dx + dy * dy < 9) {
			runner.drive(0, 0);
			return true;
		}
		float[] way = level.wayTo(runner.x, runner.y, to[0], to[1], runner.radius);
		float len = (float) Math.max(0.01, Math.hypot(way[0], way[1]));
		float wasX = runner.x;
		float wasY = runner.y;
		runner.drive(way[0] / len * speed, way[1] / len * speed);
		// something in the way that wasn't on the map: after a moment it simply gets there
		stuck = Math.abs(wasX - runner.prevX) + Math.abs(wasY - runner.prevY) < 0.05f ? stuck + dt : 0;
		if (stuck > 1.5f) {
			stuck = 0;
			runner.x = runner.prevX = to[0];
			runner.y = runner.prevY = to[1];
		}
		if ((int) (clock * 9) != (int) ((clock - dt) * 9)) {
			level.fx.dust(runner.x, runner.y);
		}
		return false;
	}

	private void flee(Hero hero, float dt) {
		if (running) {
			if (run(chase.speed(), dt)) {
				running = false;
				runner.face(hero);
			}
			return;
		}
		runner.drive(0, 0);
		runner.face(hero);
		float d = runner.distTo(hero.x, hero.y);
		boolean corner = at == path.size() - 1;
		if (corner ? d < NEAR + 5 : d < SHY) {
			honk(corner ? 0.8f : 1f);
			if (corner) {
				over(chase.label());
				return;
			}
			at++;
			running = true;
			return;
		}
		call -= dt;
		if (call <= 0) {
			// let the hero hear where it is
			call = 6;
			honk(1.1f);
		}
	}

	private void lead(Hero hero, float dt) {
		float d = runner.distTo(hero.x, hero.y);
		if (running && d < 150) {
			if (run(chase.speed(), dt)) {
				running = false;
			}
			return;
		}
		runner.drive(0, 0);
		runner.face(hero);
		if (d < SHY) {
			if (!running && at == path.size() - 1) {
				over(chase.label());
				return;
			}
			if (!running) {
				at++;
				running = true;
			}
			return;
		}
		call -= dt;
		if (call <= 0) {
			call = 4;
			honk(1.05f);
		}
	}

	private void loop(Hero hero, float dt) {
		if (run(chase.speed() * (slippery > 0 ? 1.25f : 1), dt)) {
			at = (at + 1) % path.size();
		}
		if (slippery <= 0 && runner.distTo(hero.x, hero.y) < NEAR - 2) {
			bumps++;
			slippery = 1.6f;
			level.fx.puff(runner.x, runner.y - 6, 0xFFE8E0FF);
			game.audio().play("bump", 0.5f, 1f);
			if (bumps >= BUMPS) {
				over(chase.label());
				return;
			}
			runner.say(bumps == 1 ? "Sorry! Can't stop!" : "Sorry! So sorry! LATE!");
		}
	}

	private void race(Hero hero, float dt) {
		if (countdown > 0) {
			countdown -= dt;
			hero.rooted = Math.max(hero.rooted, 0.05f);
			runner.drive(0, 0);
			if (countdown <= 0) {
				honk(1.2f);
			}
			return;
		}
		int left = 0;
		for (int i = 0; i < doors.size(); i++) {
			float[] d = doors.get(i);
			if (!done[i] && Math.hypot(hero.x - d[0], hero.y - d[1]) < NEAR + 4) {
				done[i] = true;
				level.fx.sparks(d[0], d[1] - 12, 6, 0xFFFFE07A);
				level.fx.text(d[0], d[1] - 24, "Post!", Colors.GOLD_LIGHT, 0.9f);
				game.audio().play("letterbox", 0.6f, 1f + 0.05f * i);
			}
			left += done[i] ? 0 : 1;
		}
		if (left == 0) {
			losses = 0;
			over(chase.label());
			return;
		}
		if (run(pace, dt)) {
			at++;
			if (at >= path.size()) {
				losses++;
				honk(0.9f);
				over(chase.lost());
			} else {
				game.audio().play("letterbox", 0.35f, 0.8f);
			}
		}
	}

	/** How much of its round the runner has behind it, 0 to 1. */
	private float gone() {
		float all = 0;
		float been = 0;
		for (int i = 1; i < path.size(); i++) {
			float[] a = path.get(i - 1);
			float[] b = path.get(i);
			float leg = (float) Math.hypot(b[0] - a[0], b[1] - a[1]);
			all += leg;
			if (i < at) {
				been += leg;
			} else if (i == at) {
				been += Math.max(0, leg - Math.hypot(b[0] - runner.x, b[1] - runner.y));
			}
		}
		return all <= 0 ? 0 : Mth.clamp(been / all, 0, 1);
	}

	// --- what is drawn over the world ---------------------------------------------------------------

	/** The doors still to do, an arrow to whoever has run out of sight, and how a race stands. */
	void render(Canvas g, float alpha) {
		if (chase == null || level != world.level()) {
			return;
		}
		if (chase.kind() != Kind.RACE) {
			arrow(g, runner.lerpX(alpha), runner.lerpY(alpha) - 10, alpha, 0xFFFFF1D0);
			return;
		}
		for (int i = 0; i < doors.size(); i++) {
			if (done[i]) {
				continue;
			}
			float[] d = doors.get(i);
			float bob = (float) Math.sin(game.time() * 5 + i) * 2;
			Sprite mark = level.sprite("ui.letter");
			g.sprite(mark, g.snap(level.screenX(d[0], alpha) - mark.w() / 2f), g.snap(level.screenY(d[1] - 34, alpha) + bob), 1, Canvas.WHITE);
			arrow(g, d[0], d[1] - 14, alpha, 0xFFFFE07A);
		}
		Font f = game.font();
		int n = 0;
		for (boolean b : done) {
			n += b ? 1 : 0;
		}
		String mine = "You " + n + "/" + doors.size();
		int w = 150;
		int x = (g.width() - w) / 2;
		int y = 5;
		g.rect(x, y, w, 25, 0xB0120D1C);
		level.cover(x, y, w, 25);
		g.rect(x, y, w, 1, Colors.GOLD_DARK);
		f.shadow(g, mine, x + 6, y + 4, Colors.GOLD_LIGHT);
		game.ui().bar(g, x + 48, y + 7, w - 56, 3, n / (float) doors.size(), Colors.GOLD, 0xFF241A12);
		String who = StoryHost.nameOf(game.save(), chase.who());
		f.draw(g, who, x + 6, y + 14, Colors.TEXT_DIM);
		float far = gone();
		game.ui().bar(g, x + 48, y + 17, w - 56, 3, far, far > 0.75f ? Colors.RED : 0xFFE8E4F0, 0xFF241A2A);
		if (countdown > 0) {
			String ready = countdown > 0.6f ? "Ready..." : "Set...";
			int bw = f.bigWidth(ready, 2);
			f.big(g, ready, g.width() / 2f - bw / 2f, g.height() / 2f - 44, 2, Colors.GOLD_LIGHT, 0xFF120D1C);
		}
	}

	/** A little arrow at the edge of the picture when somebody is beyond it. */
	private void arrow(Canvas g, float wx, float wy, float alpha, int color) {
		float sx = level.screenX(wx, alpha);
		float sy = level.screenY(wy, alpha);
		int m = 14;
		if (sx > m && sy > m && sx < g.width() - m && sy < g.height() - m) {
			return;
		}
		float cx = g.width() / 2f;
		float cy = g.height() / 2f;
		float dx = sx - cx;
		float dy = sy - cy;
		float k = Math.min((cx - m) / Math.max(1, Math.abs(dx)), (cy - m - 20) / Math.max(1, Math.abs(dy)));
		float ax = g.snap(cx + dx * k);
		float ay = g.snap(cy + dy * k);
		int way = Math.floorMod(Math.round((float) (Math.atan2(dy, dx) / (Math.PI / 4))), 8);
		Sprite s = level.sprite("ui.arrow." + way);
		float beat = 0.75f + 0.25f * (float) Math.sin(game.time() * 6);
		g.sprite(s, ax - s.w() / 2f, ay - s.h() / 2f, 1, Mth.withAlpha(color, beat));
	}
}
