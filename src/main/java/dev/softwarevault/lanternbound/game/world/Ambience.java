package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/**
 * Drifting particles that give each place its air: fireflies, snow, ash. They're a pure
 * function of time and camera, so there's nothing to simulate or allocate.
 */
final class Ambience {
	private Ambience() {
	}

	static void draw(Canvas g, Atlas atlas, String kind, float time, float camX, float camY, float dark) {
		int count;
		String sprite;
		int color;
		float fall;
		float sway;
		switch (kind) {
			case "fireflies" -> {
				count = 14;
				sprite = "fx.mote";
				color = 0xFFFFE07A;
				fall = 0;
				sway = 10;
			}
			case "snow" -> {
				count = 46;
				sprite = "fx.snow";
				color = 0xFFFFFFFF;
				fall = 18;
				sway = 6;
			}
			case "ash" -> {
				count = 36;
				sprite = "fx.ash";
				color = 0xFFFFA060;
				fall = -9;
				sway = 8;
			}
			case "spores" -> {
				count = 20;
				sprite = "fx.mote";
				color = 0xFFB4D86B;
				fall = -4;
				sway = 12;
			}
			case "petals" -> {
				count = 12;
				sprite = "fx.petal";
				color = 0xFFF8BDD3;
				fall = 9;
				sway = 14;
			}
			case "motes" -> {
				count = 16;
				sprite = "fx.mote";
				color = 0xFFD8C0EF;
				fall = -3;
				sway = 9;
			}
			default -> {
				return;
			}
		}
		Sprite s = atlas.get(sprite);
		int w = g.width() + 40;
		int h = g.height() + 40;
		for (int i = 0; i < count; i++) {
			float seed = i * 12.9898f;
			float bx = (float) ((Math.sin(seed) * 43758.5453) % 1 + 1) % 1 * w;
			float by = (float) ((Math.sin(seed * 1.7) * 24634.6345) % 1 + 1) % 1 * h;
			float px = bx + (float) Math.sin(time * 0.6 + i) * sway - camX * 0.6f;
			float py = by + time * fall - camY * 0.6f;
			px = Math.floorMod((int) px, w) - 20;
			py = Math.floorMod((int) py, h) - 20;
			float pulse = kind.equals("fireflies") || kind.equals("motes")
					? 0.35f + 0.65f * (float) Math.max(0, Math.sin(time * 2.1 + i * 1.3)) : 1f;
			int a = (int) (pulse * (kind.equals("fireflies") ? 230 : 190) * (kind.equals("fireflies") ? 0.6f + dark : 1f));
			a = Math.max(0, Math.min(255, a));
			g.sprite(s, px, py, 1, (a << 24) | (color & 0xFFFFFF));
		}
	}
}
