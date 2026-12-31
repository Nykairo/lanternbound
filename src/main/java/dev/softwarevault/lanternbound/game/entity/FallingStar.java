package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/** A star on its way down. It hits whoever stands there, friend or foe, and foes don't look up. */
public final class FallingStar extends Entity {
	public static final float WAIT = 1.15f;
	private static final float REACH = 20;
	private static final int[] TINT = {0xFFFFE9A8, 0xFFBEE0FF, 0xFFF4C4FF};

	private final int foeLevel;
	private final int colour;
	private float t;

	public FallingStar(float x, float y, int foeLevel, int look) {
		super(x, y);
		this.foeLevel = foeLevel;
		this.colour = TINT[Math.floorMod(look, TINT.length)];
	}

	@Override
	public void tick(Level level, float dt) {
		t += dt;
		if (t < WAIT) {
			return;
		}
		removed = true;
		level.fx.ring(x, y, 26, colour);
		level.fx.sparks(x, y - 4, 12, colour);
		level.camera.shake(1.2f);
		level.game.audio().play("echo_land", 0.5f, level.rng.range(0.9f, 1.25f));
		Hero h = level.hero;
		for (Enemy e : level.enemies()) {
			if (!e.guest && e.distTo(x, y) < REACH + 4 + e.radius) {
				Damage.Hit hit = Damage.roll(h.stats.atk, 1.5f, e.defense(), h.level(), 0, level.rng);
				float d = Math.max(1, e.distTo(x, y));
				e.hurt(level, hit.amount(), (e.x - x) / d * 90, (e.y - y) / d * 90, false);
			}
		}
		if (!h.down() && h.distTo(x, y) < REACH - 2) {
			Damage.Hit hit = Damage.roll(Damage.enemyAtk(foeLevel), 0.8f, h.defense(), foeLevel, 0, level.rng);
			float d = Math.max(1, h.distTo(x, y));
			h.hurt(level, hit.amount(), (h.x - x) / d * 120, (h.y - y) / d * 120, false);
		}
		level.add(new Pickup("glimmers", Math.max(1, Math.round(1 + foeLevel * 0.35f)), x, y, level.rng.range(-20f, 20f), level.rng.range(-16f, 16f)));
	}

	@Override
	public void renderFloor(Canvas g, Level level, float camX, float camY, float alpha) {
		float p = Math.min(1, t / WAIT);
		float cx = x - camX;
		float cy = y - camY;
		// red for danger, like everywhere else, with a rim in the star's own colour
		Boss.disc(g, cx, cy, REACH, Math.round(30 + 50 * p) << 24 | 0xFF4030);
		Boss.disc(g, cx, cy, REACH * p, 0x50FF8060);
		Boss.ellipse(g, cx, cy, REACH, Mth.withAlpha(colour, 0.95f));
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		// all there is to see of it is on the ground and up in the air
	}

	@Override
	public void renderLit(Canvas g, Level level, float camX, float camY, float alpha) {
		// it comes from the upper right, with its tail behind it
		float left = Math.max(0, WAIT - t) / WAIT;
		if (left > 0.5f) {
			return;
		}
		float k = left / 0.5f;
		float px = x - camX + k * 70;
		float py = y - camY - 6 - k * 190;
		Sprite star = level.sprite("air.twinkle.2");
		for (int i = 1; i < 16; i++) {
			g.rect(g.snap(px + i * 1.5f), g.snap(py - i * 4), i < 6 ? 2 : 1, i < 6 ? 3 : 2, Mth.withAlpha(colour, 0.6f * (1 - i / 16f)));
		}
		g.sprite(star, g.snap(px) - 4, g.snap(py) - 4, 2, colour);
	}
}
