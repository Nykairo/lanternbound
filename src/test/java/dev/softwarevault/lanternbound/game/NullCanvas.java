package dev.softwarevault.lanternbound.game;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/** Draws nothing, but complains about the things a real renderer would choke on. */
final class NullCanvas implements Canvas {
	private final int w;
	private final int h;
	long sprites;
	long rects;
	String problem;

	NullCanvas(int w, int h) {
		this.w = w;
		this.h = h;
	}

	@Override
	public int width() {
		return w;
	}

	@Override
	public int height() {
		return h;
	}

	@Override
	public void sprite(Sprite s, float x, float y, int scale, int argb) {
		sprites++;
		if (s == null) {
			note("null sprite drawn");
		} else if (!Float.isFinite(x) || !Float.isFinite(y)) {
			note("sprite " + s.name() + " drawn at " + x + "," + y);
		} else if (scale < 1 || scale > 16) {
			note("sprite " + s.name() + " drawn at scale " + scale);
		}
	}

	@Override
	public void rect(float x, float y, float rw, float rh, int argb) {
		rects++;
		if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(rw) || !Float.isFinite(rh)) {
			note("rect with bad numbers " + x + "," + y + " " + rw + "x" + rh);
		}
	}

	private void note(String what) {
		if (problem == null) {
			problem = what;
		}
	}
}
