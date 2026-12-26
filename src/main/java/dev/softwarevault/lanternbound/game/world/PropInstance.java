package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/** One placed prop. Frames are looked up once so drawing is just a blit. */
public final class PropInstance {
	public final PropDef def;
	public final float x;
	public final float y;
	public final float phase;
	private final Sprite[] frames;
	/** Bends with the wind: standing, pushed one way, pushed the other. */
	private final boolean sways;
	public int tint = Canvas.WHITE;
	/** Its shadow is painted into the ground already. */
	boolean grounded;
	/** How far it has faded because the hero stands right behind it, from 0 to 1. */
	private float veil;

	PropInstance(PropDef def, Atlas atlas, float x, float y, float phase) {
		this.def = def;
		this.x = x;
		this.y = y;
		this.phase = phase;
		String shape = shape(def.name(), atlas, x, y);
		sways = def.sway() && def.frames() <= 1 && atlas.find("p." + shape + ".1") != null;
		int n = sways ? 3 : Math.max(1, def.frames());
		frames = new Sprite[n];
		for (int i = 0; i < n; i++) {
			String name = n == 1 ? "p." + shape : "p." + shape + "." + i;
			Sprite s = atlas.find(name);
			if (s == null && i > 0) {
				s = frames[0];
			}
			frames[i] = s != null ? s : atlas.get("p." + def.name());
		}
	}

	/** A field of one and the same plant looks stamped, so some come in a few shapes: where it stands picks one. */
	private static String shape(String name, Atlas atlas, float x, float y) {
		int shapes = 1;
		while (atlas.find("p." + name + "~" + shapes) != null) {
			shapes++;
		}
		int pick = shapes == 1 ? 0 : Math.floorMod((int) x / Level.T * 7 + (int) y / Level.T * 13 + ((int) x / Level.T ^ (int) y / Level.T), shapes);
		return pick == 0 ? name : name + "~" + pick;
	}

	float wide() {
		return frames[0].w();
	}

	float tall() {
		return frames[0].h();
	}

	/** Nobody should lose their hero behind a tree: whatever stands in front of them turns half clear. */
	void tick(Level level, float dt) {
		Sprite s = frames[0];
		if (s.h() > 26) {
			veil = level.veil(veil, y, x - s.ox(), y - s.oy(), s.w(), s.h(), dt);
		}
	}

	/** The shadow of something that was put here after the ground was painted. */
	void renderShadow(Canvas g, Atlas atlas, float sx, float sy) {
		if (grounded || def.flat()) {
			return;
		}
		Sprite s = atlas.get(def.sw() > 22 ? "fx.shadow_l" : def.sw() > 8 || wide() > 14 ? "fx.shadow" : "fx.shadow_s");
		g.sprite(s, sx - s.w() / 2f + 1, sy - s.h() / 2f, 1, 0x48000000);
	}

	public void render(Canvas g, float sx, float sy, float time) {
		Sprite s;
		if (frames.length == 1) {
			s = frames[0];
		} else if (sways) {
			// the wind comes from the left and goes over a field in waves
			int beat = (int) Math.floor(time * 1.25f - x * 0.018f - y * 0.007f + phase * 0.06f) & 3;
			s = frames[beat == 1 ? 1 : beat == 3 ? 2 : 0];
		} else {
			int f = (int) ((time + phase) / Math.max(0.05f, def.frameTime())) % frames.length;
			s = frames[f];
		}
		g.sprite(s, g.snap(sx) - s.ox(), g.snap(sy) - s.oy(), 1, veil <= 0 ? tint : Math.round((tint >>> 24) * (1 - 0.5f * veil)) << 24 | tint & 0xFFFFFF);
	}
}
