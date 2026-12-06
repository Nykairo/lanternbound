package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/** What you see past the edge of a floating island: a sky gradient with drifting clouds. */
final class Sky {
	private Sky() {
	}

	private static final int[][] GRADIENTS = {
			// day
			{0xFF7EC3E8, 0xFF9FD3EE, 0xFFC4E4F0, 0xFFE7F0E6},
			// dusk
			{0xFF3D2F6B, 0xFF7A4F8C, 0xFFD98A7A, 0xFFF6C08A},
			// night
			{0xFF0E0C24, 0xFF1A1740, 0xFF2B2660, 0xFF3D3678},
			// void
			{0xFF07050F, 0xFF120C24, 0xFF1F1438, 0xFF2E1D4E},
			// deep: under the world, where the night is thickest
			{0xFF03020A, 0xFF08071A, 0xFF100D2A, 0xFF181338},
			// dawn: the last of the night, going pink at the bottom
			{0xFF15183E, 0xFF3E3670, 0xFFB0708A, 0xFFF2B07E},
	};

	static void draw(Canvas g, Atlas atlas, String sky, float time, float camX, float camY) {
		int idx = switch (sky) {
			case "day" -> 0;
			case "dusk" -> 1;
			case "night" -> 2;
			case "void" -> 3;
			case "deep" -> 4;
			case "dawn" -> 5;
			default -> -1;
		};
		if (idx < 0) {
			return;
		}
		int[] grad = GRADIENTS[idx];
		int h = g.height();
		int band = (h + 3) / 4;
		for (int i = 0; i < 4; i++) {
			g.rect(0, i * band, g.width(), band + 1, grad[i]);
		}
		if (idx >= 2) {
			Sprite star = atlas.get("fx.star");
			for (int i = 0; i < 40; i++) {
				float sx = Math.floorMod((int) (i * 97 - camX * 0.1f), g.width());
				float sy = Math.floorMod((int) (i * 53 - camY * 0.1f), Math.max(1, h));
				int a = (int) (120 + 120 * Math.sin(time * 1.7 + i));
				g.sprite(star, sx, sy, 1, (Math.max(30, Math.min(255, a)) << 24) | 0xFFFFFF);
			}
		}
		Sprite cloud = atlas.get(idx == 3 || idx == 4 ? "fx.void_cloud" : "fx.cloud");
		for (int i = 0; i < 6; i++) {
			float speed = 3 + i * 1.3f;
			float span = g.width() + cloud.w() * 2f;
			float cx = (float) (Math.floorMod((int) (i * 131 + time * speed - camX * 0.25f), (int) span)) - cloud.w();
			float cy = 20 + i * 29 - camY * 0.2f;
			cy = Math.floorMod((int) cy, Math.max(1, h + 40)) - 20;
			int alpha = idx == 0 ? 220 : idx == 4 ? 90 : 140;
			g.sprite(cloud, cx, cy, 1, (alpha << 24) | 0xFFFFFF);
		}
	}
}
