package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.data.EnemyDef;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Supper on legs, trotting to the Gobbler when it rings the dinner bell. Every one that
 * gets there is eaten, and the Gobbler is the better for it. It never fights back.
 */
final class Morsel extends Enemy {
	private final Boss eater;
	private float t;

	Morsel(EnemyDef def, int level, float x, float y, Boss eater) {
		super(def, level, x, y);
		this.eater = eater;
		this.minion = true;
	}

	@Override
	public boolean telegraphing() {
		return false;
	}

	@Override
	public void tick(Level level, float dt) {
		tickStatus(level, dt);
		t += dt;
		if (dead()) {
			removed = true;
			return;
		}
		if (eater.removed || eater.dying()) {
			hurt(level, hp + 1, 0, 0, false);
			return;
		}
		float dx = eater.x - x;
		float dy = eater.y - y;
		float d = Math.max(1, (float) Math.hypot(dx, dy));
		if (d < eater.radius + radius + 3) {
			removed = true;
			eater.eat(level, this);
			return;
		}
		if (t > 0.5f) {
			level.move(this, dx / d * def.speed() * dt, dy / d * def.speed() * dt, false);
			facing = dx < 0 ? LEFT : RIGHT;
		}
		applyKnockback(level, dt, false);
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite shadow = level.sprite("fx.shadow");
		g.sprite(shadow, Math.round(ix) - shadow.w() / 2f, Math.round(iy) - shadow.h() / 2f, 1, 0x55000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		int frame = (int) (t * 7) & 1;
		Sprite s = level.sprite(def.sprite() + "." + (facing == LEFT ? "l" : "r") + "." + frame);
		float hop = Math.abs((float) Math.sin(t * 11)) * 2;
		int alpha = Math.round(255 * Math.min(1, t / 0.3f));
		float sx = Math.round(ix) - s.ox();
		float sy = Math.round(iy - hop) - s.oy();
		g.sprite(s, sx, sy, 1, (alpha << 24) | 0xFFFFFF);
		if (flash > 0) {
			g.sprite(level.sprite(def.sprite() + "." + (facing == LEFT ? "l" : "r") + "." + frame + ".flash"), sx, sy, 1, level.soften(0xE0FFFFFF));
		}
	}
}
