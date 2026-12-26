package dev.softwarevault.lanternbound.game.arena;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.entity.Companion;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.world.Level;

/** A fight that happens away from the overworld: a patrol or a boss. */
public abstract class Arena {
	protected static final float REVIVE_TIME = 1.8f;

	protected Level level;
	protected float time;
	private float reviveProgress;
	private Hero reviveTarget;
	protected boolean over;

	/** Makes the arena's level and puts the hero in it. */
	public abstract Level build(WorldScene world);

	public abstract void start(WorldScene world);

	public abstract void renderHud(WorldScene world, Canvas g, float alpha);

	public abstract String title();

	public void onKill(WorldScene world, Enemy e) {
	}

	/** Gives up the fight from the pause menu. */
	public abstract void forfeit(WorldScene world);

	public void tick(WorldScene world, float dt) {
		time += dt;
		if (over) {
			return;
		}
		Hero hero = level.hero;
		Companion partner = world.partner();
		if (partner == null) {
			return;
		}
		// whoever is still standing can help the other one up
		Hero downed = hero.down() ? hero : partner.down() ? partner : null;
		Hero helper = downed == hero ? partner : hero;
		if (downed != null && !helper.down() && helper.distTo(downed) < 20) {
			if (reviveTarget != downed) {
				reviveTarget = downed;
				reviveProgress = 0;
			}
			reviveProgress += dt;
			if (reviveProgress >= REVIVE_TIME) {
				downed.revive(0.4f);
				level.fx.healBurst(downed.x, downed.y - 8, Math.round(downed.maxHp * 0.4f));
				level.game.audio().play("revive", 0.7f, 1f);
				reviveProgress = 0;
				reviveTarget = null;
			}
		} else {
			reviveProgress = Math.max(0, reviveProgress - dt * 2);
		}
	}

	/** True once every hero in the fight is down. */
	protected boolean wiped(WorldScene world) {
		Companion partner = world.partner();
		return level.hero.down() && (partner == null || partner.down());
	}

	protected void drawRevive(Canvas g, float alpha) {
		if (reviveTarget == null || reviveProgress <= 0) {
			return;
		}
		float sx = g.snap(level.screenX(reviveTarget.x, alpha));
		float sy = g.snap(level.screenY(reviveTarget.y - 30, alpha));
		float frac = reviveProgress / REVIVE_TIME;
		g.rect(sx - 13, sy - 1, 26, 5, 0xC0120D1C);
		g.rect(sx - 12, sy, Math.round(24 * frac), 3, Colors.GREEN_LIGHT);
	}

	protected static Game game(WorldScene w) {
		return w.level().game;
	}
}
