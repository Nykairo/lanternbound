package dev.softwarevault.lanternbound.game.entity;

import java.util.List;

import dev.softwarevault.lanternbound.game.content.Passers;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Somebody with somewhere to be: up the street, a look at a stall, and back again. They talk to themselves
 * and to nobody in particular, they step round the hero, and there is no talking to them.
 */
public final class Passer extends Entity {
	private final String sprite;
	private final List<Passers.Stop> way;
	private final List<String> lines;
	private final float speed;
	private final Passers.Hum hum;
	private final Bubble bubble = new Bubble();
	private int at;
	private int step = 1;
	private float pause;
	private float clock;
	private int facing = Actor.DOWN;
	private boolean walking;
	private float here;

	public Passer(Passers.Walk walk, Passers.Hum hum, int start, float seed) {
		super(Passers.px(walk.way().get(start).x()), Passers.py(walk.way().get(start).y()));
		sprite = "npc.crowd_" + walk.look() + ".";
		way = walk.way();
		lines = walk.lines();
		speed = walk.speed();
		this.hum = hum;
		at = start;
		radius = 4;
		clock = seed * 5;
		arrive(seed * 3);
	}

	public boolean saying() {
		return bubble.up();
	}

	private void arrive(float wait) {
		Passers.Stop s = way.get(at);
		pause = wait;
		walking = false;
		if (s.look() >= 0) {
			facing = s.look();
		}
	}

	@Override
	public void tick(Level level, float dt) {
		clock += dt;
		here = Math.min(1, here + dt);
		bubble.tick(dt);
		Hero h = level.hero;
		float near = h == null ? 999 : h.distTo(this);
		// near enough to be overheard, and not up where the numbers are
		if (hum.quiet <= 0 && near < 92 && y > h.y - 18 && !lines.isEmpty() && level.game.top() instanceof dev.softwarevault.lanternbound.game.scene.WorldScene) {
			hum.quiet = level.rng.range(7f, 13f);
			bubble.say(hum.next(lines, level.rng));
		}
		if (pause > 0) {
			pause -= dt;
			return;
		}
		if (way.size() < 2) {
			pause = 5;
			return;
		}
		int to = at + step;
		if (to < 0 || to >= way.size()) {
			step = -step;
			to = at + step;
		}
		float dx = Passers.px(way.get(to).x()) - x;
		float dy = Passers.py(way.get(to).y()) - y;
		float d = (float) Math.sqrt(dx * dx + dy * dy);
		if (d < 1) {
			at = to;
			boolean end = at == 0 || at == way.size() - 1;
			boolean look = way.get(at).look() >= 0;
			arrive(look ? level.rng.range(2.5f, 7f) : end ? level.rng.range(1f, 4f) : 0);
			return;
		}
		if (near < 13 && h != null && (h.x - x) * dx + (h.y - y) * dy > 0) {
			// after you. No, after you
			walking = false;
			return;
		}
		walking = true;
		facing = Actor.facingOf(dx, dy, facing);
		float go = Math.min(d, speed * dt);
		x += dx / d * go;
		y += dy / d * go;
	}

	/** Once more on top of the darkness, like everybody else's face. */
	public void renderAglow(Canvas g, Level level, float ix, float iy, float much) {
		float was = here;
		here *= much;
		render(g, level, ix, iy);
		here = was;
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite s = level.sprite("fx.shadow");
		g.sprite(s, g.snap(ix) - s.w() / 2f, g.snap(iy) - s.h() / 2f, 1, Math.round(0x55 * here) << 24);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		Atlas atlas = level.game.atlas();
		String d = Actor.DIR[facing];
		Sprite s = walking ? atlas.find(sprite + d + (2 + (int) (clock * speed / 5.2f) % 4)) : null;
		if (s == null) {
			// whoever has no legs to speak of just beats faster
			s = atlas.get(sprite + d + (int) (clock / (walking ? 0.16f : 0.7f)) % 2);
		}
		g.sprite(s, g.snap(ix) - s.ox(), g.snap(iy) - s.oy(), 1, Mth.withAlpha(Canvas.WHITE, here));
	}

	@Override
	public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
		if (bubble.up()) {
			Hero h = level.hero;
			bubble.draw(g, level, g.snap(lerpX(alpha) - camX), g.snap(lerpY(alpha) - camY), h == null ? -999 : h.lerpX(alpha) - camX, h == null ? -999 : h.lerpY(alpha) - camY);
		}
	}
}
