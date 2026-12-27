package dev.softwarevault.lanternbound.game;

import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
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

	/** A real screen of 1920 by 1080 has four real pixels for each of the game's. */
	@Override
	public int grain() {
		return 4;
	}

	@Override
	public boolean seen() {
		return false;
	}

	@Override
	public void sprite(Sprite s, float x, float y, float scale, int argb) {
		sprites++;
		if (s == null) {
			note("null sprite drawn");
		} else if (!Float.isFinite(x) || !Float.isFinite(y)) {
			note("sprite " + s.name() + " drawn at " + x + "," + y);
		} else if (scale < 1 || scale > 16 || Math.abs(scale * grain() - Math.round(scale * grain())) > 0.01f) {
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

	@Override
	public void picture(Picture p, float x, float y, int u, int v, int pw, int ph) {
		sprites++;
		if (p == null) {
			note("null picture drawn");
		} else if (!Float.isFinite(x) || !Float.isFinite(y)) {
			note("picture drawn at " + x + "," + y);
		} else if (u < 0 || v < 0 || pw <= 0 || ph <= 0 || u + pw > p.w || v + ph > p.h) {
			note("part " + u + "," + v + " " + pw + "x" + ph + " of a picture that is " + p.w + "x" + p.h);
		}
	}

	private void note(String what) {
		if (problem == null) {
			problem = what;
		}
	}
}
