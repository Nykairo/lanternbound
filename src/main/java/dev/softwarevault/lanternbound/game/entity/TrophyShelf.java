package dev.softwarevault.lanternbound.game.entity;

import java.util.List;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * What stands in one of the cases at home: up to eight trophies on two shelves. The case itself
 * is an ordinary prop; this only draws what is in it, just in front of the case.
 */
public final class TrophyShelf extends Entity {
	public static final int HOLDS = 8;
	/** Where the slots are, from the top left of the case's picture (see tools/art/home.py). */
	private static final int CASE_OX = 27;
	private static final int CASE_OY = 50;
	private static final int[] FLOOR = {20, 35};

	public final List<SaveGame.Trophy> trophies;
	/** How many of them, from the end, have not been looked at yet; they glitter. */
	private int fresh;
	private float clock;

	/** @param x the case's anchor, like the prop's */
	public TrophyShelf(float x, float y, List<SaveGame.Trophy> trophies, int fresh) {
		super(x, y);
		this.trophies = trophies;
		this.fresh = Math.min(fresh, trophies.size());
		this.radius = 0;
	}

	public void seen() {
		fresh = 0;
	}

	@Override
	public void tick(Level level, float dt) {
		clock += dt;
		if (fresh > 0 && clock > 0.35f) {
			clock = 0;
			int i = trophies.size() - 1 - level.rng.nextInt(fresh);
			level.fx.sparks(slotX(i) + level.rng.range(-4f, 4f), slotY(i) - 7, 1, 0xFFFFF2B0);
		}
	}

	private float slotX(int i) {
		return x - CASE_OX + 9 + i % 4 * 12;
	}

	private float slotY(int i) {
		return y - CASE_OY + FLOOR[i / 4];
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		for (int i = 0; i < trophies.size() && i < HOLDS; i++) {
			float sx = Math.round(ix) + slotX(i) - x;
			float sy = Math.round(iy) + slotY(i) - y;
			g.draw(level.sprite("trophy." + trophies.get(i).icon()), sx, sy);
		}
	}

	@Override
	public float sortY() {
		return y + 0.5f;
	}
}
