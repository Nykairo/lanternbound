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
	public int tint = Canvas.WHITE;

	PropInstance(PropDef def, Atlas atlas, float x, float y, float phase) {
		this.def = def;
		this.x = x;
		this.y = y;
		this.phase = phase;
		int n = Math.max(def.frames(), def.sway() ? 2 : 1);
		frames = new Sprite[n];
		for (int i = 0; i < n; i++) {
			String name = n == 1 ? "p." + def.name() : "p." + def.name() + "." + i;
			Sprite s = atlas.find(name);
			if (s == null && i > 0) {
				s = frames[0];
			}
			frames[i] = s != null ? s : atlas.get("p." + def.name());
		}
	}

	public void render(Canvas g, float sx, float sy, float time) {
		Sprite s;
		if (frames.length == 1) {
			s = frames[0];
		} else if (def.sway()) {
			// plants rock between two poses at their own pace
			s = frames[((int) ((time * 0.9f + phase) % 2)) % frames.length];
		} else {
			int f = (int) ((time + phase) / Math.max(0.05f, def.frameTime())) % frames.length;
			s = frames[f];
		}
		g.sprite(s, Math.round(sx) - s.ox(), Math.round(sy) - s.oy(), 1, tint);
	}
}
