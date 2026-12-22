package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * One of Vigil's lamps. It stands where he lit it, throws a ring of light now and then, and
 * while any of them burns he can hardly be hurt. Three good knocks put one out.
 */
final class BossLamp extends Enemy {
	private final Boss keeper;
	private final String shot;
	private final float every;
	private final float shotSpeed;
	private float clock;
	private float age;

	BossLamp(EnemyDef def, int level, float x, float y, Boss keeper, String shot, float every, float shotSpeed) {
		super(def, level, x, y);
		this.keeper = keeper;
		this.shot = shot;
		this.every = every;
		this.shotSpeed = shotSpeed;
		this.minion = true;
		this.solid = true;
		// so a ring of lamps doesn't all fire on the same beat
		this.clock = every * (0.4f + (x * 13 + y * 7) % 100 / 160f);
	}

	@Override
	public boolean telegraphing() {
		return clock < 0.45f;
	}

	@Override
	public float knockbackTaken() {
		return 0;
	}

	@Override
	public void tick(Level level, float dt) {
		tickStatus(level, dt);
		age += dt;
		if (dead()) {
			removed = true;
			return;
		}
		if (keeper.removed || keeper.dying()) {
			hurt(level, hp + 1, 0, 0, false);
			return;
		}
		clock -= dt;
		if (clock <= 0) {
			clock = every;
			keeper.ringFrom(level, x, y - 14, 6, 0, shotSpeed, shot);
			level.fx.sparks(x, y - 22, 5, 0xFFFFE07A);
		}
	}

	@Override
	protected void onDeath(Level level) {
		super.onDeath(level);
		level.fx.puff(x, y - 22, 0xFF5A5070);
		level.game.audio().play("lantern_fall", 0.6f, 1.2f);
		keeper.lampOut(level);
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite shadow = level.sprite("fx.shadow");
		g.sprite(shadow, Math.round(ix) - shadow.w() / 2f, Math.round(iy) - shadow.h() / 2f, 1, 0x55000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		int frame = (int) (age * 5) & 1;
		Sprite s = level.sprite(def.sprite() + ".r." + frame);
		float sx = Math.round(ix) - s.ox();
		float sy = Math.round(iy) - s.oy();
		int alpha = Math.round(255 * Math.min(1, age / 0.4f));
		g.sprite(s, sx, sy, 1, (alpha << 24) | 0xFFFFFF);
		boolean tell = telegraphing() && level.blink(clock, 14);
		if (flash > 0 || tell) {
			g.sprite(level.sprite(def.sprite() + ".r." + frame + ".flash"), sx, sy, 1, level.soften(flash > 0 ? 0xE0FFFFFF : 0x90FFE07A));
		}
		if (hp < maxHp) {
			float bx = Math.round(ix) - 7;
			float by = sy - 4;
			g.rect(bx - 1, by - 1, 16, 4, 0xC0140E1E);
			g.rect(bx, by, Math.max(1, 14 * hp / (float) maxHp), 2, 0xFFF6B93B);
		}
	}

	@Override
	public void renderLit(Canvas g, Level level, float cx, float cy, float alpha) {
		Sprite glow = level.sprite("fx.glow_s");
		float flicker = 0.75f + 0.25f * (float) Math.sin(age * 9 + x);
		g.sprite(glow, Math.round(x - cx - glow.w() / 2f), Math.round(y - cy - 22 - glow.h() / 2f), 1,
				Hazards.alpha(0xFFD27A, 0.5f * flicker));
	}
}
