package dev.softwarevault.lanternbound.game.world;

import dev.softwarevault.lanternbound.game.util.Rng;

/** Smoothly follows a point and keeps the view inside the map. */
public final class Camera {
	public float x;
	public float y;
	public float prevX;
	public float prevY;
	/** True when nothing may shake the view, whatever happens in it. */
	public boolean steady;
	private float shake;
	private float shakeX;
	private float shakeY;
	private final Rng rng = new Rng(7);

	public void snap(float tx, float ty, int viewW, int viewH, int mapW, int mapH) {
		x = clampAxis(tx - viewW / 2f, viewW, mapW);
		y = clampAxis(ty - viewH / 2f, viewH, mapH);
		prevX = x;
		prevY = y;
	}

	public void follow(float tx, float ty, int viewW, int viewH, int mapW, int mapH, float dt) {
		prevX = x;
		prevY = y;
		float wantX = clampAxis(tx - viewW / 2f, viewW, mapW);
		float wantY = clampAxis(ty - viewH / 2f, viewH, mapH);
		float k = 1 - (float) Math.exp(-dt * 7.5);
		x += (wantX - x) * k;
		y += (wantY - y) * k;
		if (shake > 0) {
			shake = Math.max(0, shake - dt * 18);
			shakeX = rng.range(-shake, shake);
			shakeY = rng.range(-shake, shake);
		} else {
			shakeX = shakeY = 0;
		}
	}

	private static float clampAxis(float v, int view, int map) {
		if (map <= view) {
			return (map - view) / 2f;
		}
		return Math.max(0, Math.min(map - view, v));
	}

	public void shake(float amount) {
		if (!steady) {
			shake = Math.max(shake, amount);
		}
	}

	public float viewX(float alpha) {
		return prevX + (x - prevX) * alpha + shakeX;
	}

	public float viewY(float alpha) {
		return prevY + (y - prevY) * alpha + shakeY;
	}
}
