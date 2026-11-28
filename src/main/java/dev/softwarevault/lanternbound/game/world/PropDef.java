package dev.softwarevault.lanternbound.game.world;

/**
 * A placeable object: tree, house, lamp. Positions are anchored at the bottom centre of
 * the tile it's placed on. The solid box is relative to that anchor, in pixels.
 */
public record PropDef(String name, int frames, float frameTime, int sx, int sy, int sw, int sh,
		int light, int lightColor, boolean flat, boolean sway) {

	public boolean solid() {
		return sw > 0 && sh > 0;
	}

	static PropDef decal(String name) {
		return new PropDef(name, 1, 0, 0, 0, 0, 0, 0, 0, true, false);
	}

	static PropDef decal(String name, int frames, float frameTime) {
		return new PropDef(name, frames, frameTime, 0, 0, 0, 0, 0, 0, true, false);
	}

	static PropDef solid(String name, int sx, int sy, int sw, int sh) {
		return new PropDef(name, 1, 0, sx, sy, sw, sh, 0, 0, false, false);
	}

	static PropDef plant(String name, int sx, int sy, int sw, int sh) {
		return new PropDef(name, 1, 0, sx, sy, sw, sh, 0, 0, false, true);
	}

	static PropDef standing(String name) {
		return new PropDef(name, 1, 0, 0, 0, 0, 0, 0, 0, false, false);
	}

	PropDef lit(int radius, int color) {
		return new PropDef(name, frames, frameTime, sx, sy, sw, sh, radius, color, flat, sway);
	}

	PropDef animated(int frames, float frameTime) {
		return new PropDef(name, frames, frameTime, sx, sy, sw, sh, light, lightColor, flat, sway);
	}
}
