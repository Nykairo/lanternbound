package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A great foe in a scene of the story: it comes up out of the lake, the lava or the dark, stands there for as
 * long as somebody talks about it, and goes again. Nobody can hit it and it can't hit anybody; that's later.
 */
public final class Apparition extends Entity {
	private final BossDef def;
	/** Who else it is, on the days it isn't frightening anybody; they don't both stand there. */
	private final java.util.Set<String> self;
	private float here;
	private float time;
	/** How it goes: not yet, up and away, or apart into grey. */
	private String leaving = "";
	private float gone;
	private String pose = "";

	public Apparition(String boss, float x, float y) {
		super(x, y);
		def = Bosses.get(boss);
		self = boss.equals("nocturne") ? java.util.Set.of("nocturne", "veiled") : boss.equals("lady_talon") ? java.util.Set.of("talon") : java.util.Set.of(boss);
		radius = 0;
	}

	/** Whether this is what somebody looks like right now. */
	public boolean is(String npc) {
		return leaving.isEmpty() && self.contains(npc);
	}

	/** Where to look to see all of it. */
	public float middle(Level level) {
		return y - frame(level).h() * 0.42f;
	}

	public String id() {
		return def.id();
	}

	/** "wind" or "act" to threaten somebody, "" to just breathe. */
	public void pose(String p) {
		pose = p;
	}

	public void leave(Level level, String how) {
		if (leaving.isEmpty()) {
			leaving = how;
			level.rouse(def.id(), false);
		}
	}

	@Override
	public void tick(Level level, float dt) {
		if (time == 0) {
			level.rouse(def.id(), true);
		}
		time += dt;
		here = Math.min(1, here + dt * 1.6f);
		if (leaving.isEmpty()) {
			return;
		}
		gone += dt;
		float long0 = leaving.equals("up") ? 1.5f : 1.1f;
		if (leaving.equals("smoke") && (int) (gone * 22) != (int) ((gone - dt) * 22)) {
			Sprite s = frame(level);
			level.fx.puff(x + level.rng.range(-0.4f, 0.4f) * s.w(), y - level.rng.range(0.05f, 0.9f) * s.h(), 0xFF9A98AC);
		}
		if (gone >= long0) {
			removed = true;
		}
	}

	private Sprite frame(Level level) {
		String base = "boss." + def.id() + ".";
		int beat = (int) (time * 4.6f) & 3;
		if (!pose.isEmpty()) {
			// a pose may breathe as well, like a mouth that hasn't had anything yet
			Sprite breathes = level.game.atlas().find(base + pose + beat);
			return breathes != null ? breathes : level.game.atlas().get(base + pose);
		}
		return level.game.atlas().get(base + "idle" + beat);
	}

	private float shown() {
		if (leaving.isEmpty()) {
			return Mth.easeOutCubic(here);
		}
		return Math.max(0, 1 - gone / (leaving.equals("up") ? 1.5f : 1.1f));
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		float wide = Math.min(44, frame(level).w() * 0.36f) * (leaving.equals("up") ? shown() : 1);
		int soft = Math.round(0x30 * shown()) << 24;
		Boss.shadow(g, ix, iy - 1, wide, soft);
		Boss.shadow(g, ix, iy - 1, wide * 0.74f, soft);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		draw(g, level, ix, iy, 1);
	}

	@Override
	public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
		// never only half seen, however dark the place is
		draw(g, level, lerpX(alpha) - camX, lerpY(alpha) - camY, 0.55f);
	}

	private void draw(Canvas g, Level level, float ix, float iy, float much) {
		Sprite s = frame(level);
		float a = shown();
		boolean floats = def.style() == BossDef.Style.HOVER || def.style() == BossDef.Style.ORBIT;
		float lift = (1 - Mth.easeOutCubic(here)) * -14 + (floats ? 5 + (float) Math.sin(time * 2.2f) * 2.5f : 0);
		if (leaving.equals("up")) {
			lift += gone * gone * 90;
		}
		// it shakes itself together when it comes and falls apart when it goes
		float shake = leaving.equals("smoke") && !level.calm() ? (float) Math.sin(time * 60) * Math.min(1.5f, gone * 2) : 0;
		g.sprite(s, g.snap(ix + shake) - s.ox(), g.snap(iy - lift) - s.oy(), 1, Mth.withAlpha(Canvas.WHITE, a * much));
	}
}
