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
	/** Where its chimneys end, across and up from where it stands, or null if it has none. */
	private final float[][] chimneys;
	private final Sprite[] puffs;
	/** Bends with the wind: standing, pushed one way, pushed the other. */
	private final boolean sways;
	public int tint = Canvas.WHITE;
	/** Its shadow is painted into the ground already. */
	boolean grounded;
	/** How far it has faded because the hero stands right behind it, from 0 to 1. */
	private float veil;
	/** What it looks like without its colours, for the few things that ever have to stand there like that. */
	private final Sprite drained;
	boolean grey;
	/** What stands here in its place until the lantern of the isle burns again, or null. */
	PropInstance before;
	/** Whether it still does. */
	boolean notYet;
	/** Not here right now, because whatever it is a picture of has just got up. */
	boolean away;

	/** on is what it stands on: ".snow", ".bare" for stone and the like, or nothing where grass grows. Some things look different there. */
	PropInstance(PropDef def, Atlas atlas, float x, float y, float phase, String on) {
		this.def = def;
		this.x = x;
		this.y = y;
		this.phase = phase;
		chimneys = switch (def.name()) {
			case "hearth_house" -> new float[][] {{16.5f, -57}};
			case "house_cottage" -> new float[][] {{14.5f, -52}};
			case "house_town" -> new float[][] {{20.5f, -62}};
			case "house_smith" -> new float[][] {{-19, -59}};
			case "house_inn" -> new float[][] {{22.5f, -69}, {-23.5f, -67}};
			case "dwarf_house" -> new float[][] {{16, -51}};
			case "snow_house" -> new float[][] {{15.5f, -54}};
			case "hive_house_a", "hive_house_c" -> new float[][] {{14.5f, -57}};
			case "hive_house_b" -> new float[][] {{-12.5f, -57}};
			case "wickery" -> new float[][] {{24, -69}};
			case "mill_hall_on" -> new float[][] {{-39.5f, -106}, {36, -98}};
			default -> null;
		};
		puffs = chimneys == null ? null
				: new Sprite[] {atlas.get("fx.puff.0"), atlas.get("fx.puff.1"), atlas.get("fx.puff.2"), atlas.get("fx.puff.3")};
		String shape = shape(def.name(), atlas, x, y);
		if (!on.isEmpty() && atlas.find("p." + shape + on) != null) {
			shape += on;
		}
		Sprite pale = atlas.find("p." + shape + ".grey");
		drained = pale != null ? pale : atlas.find("p." + def.name() + ".grey");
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

	/** Whether any of it is on the screen, with a little to spare for its shadow and its smoke. */
	boolean seen(float cx, float cy, int viewW, int viewH) {
		Sprite s = frames[0];
		float l = x - s.ox() - cx;
		float t = y - s.oy() - cy;
		return l < viewW + 12 && l + s.w() > -12 && t < viewH + 12 && t + s.h() > (chimneys == null ? -12 : -40);
	}

	float wide() {
		return frames[0].w();
	}

	float tall() {
		return frames[0].h();
	}

	/** Without its colours for as long as nobody has thought of the place it stands in. */
	void washed(Level level) {
		grey = drained != null && (level.held.contains(def.name()) || level.wash != null && !level.wash.covers(x, y - 5));
	}

	/** Without its colours, or with them again. */
	void pale(boolean on) {
		grey = on && drained != null;
	}

	/** What there is to see here right now. */
	PropInstance shown() {
		return notYet ? before : this;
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
		Sprite s = atlas.get(def.sw() > 22 || wide() > 20 ? "fx.shadow_l" : def.sw() > 8 || wide() > 14 ? "fx.shadow" : "fx.shadow_s");
		g.sprite(s, sx - s.w() / 2f + 1, sy - s.h() / 2f, 1, 0x48000000);
	}

	public void render(Canvas g, float sx, float sy, float time) {
		if (away) {
			return;
		}
		if (notYet) {
			before.veil = veil;
			before.tint = tint;
			before.render(g, sx, sy, time);
			return;
		}
		Sprite s;
		if (grey) {
			s = drained;
		} else if (frames.length == 1) {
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
		if (chimneys != null && !grey) {
			smoke(g, sx, sy, time);
		}
	}

	/** Somebody is home: puffs that grow, thin out and lean with the wind. A function of time alone, like all weather here. */
	private void smoke(Canvas g, float sx, float sy, float time) {
		for (int c = 0; c < chimneys.length; c++) {
			for (int i = 0; i < 5; i++) {
				float p = (time * 0.15f + i / 5f + phase * 0.13f + c * 0.41f) % 1;
				Sprite puff = puffs[Math.min(3, (int) (p * 4))];
				float px = sx + chimneys[c][0] + (float) Math.sin(p * 5 + i + phase) * 2.2f * p + p * p * 13;
				float py = sy + chimneys[c][1] - p * 25;
				int a = Math.round(120 * (1 - p) * Math.min(1, p * 7) * (1 - 0.5f * veil));
				g.sprite(puff, px - puff.w() / 2f, py - puff.h() / 2f, 1, a << 24 | 0xF6F2FA);
			}
		}
	}
}
