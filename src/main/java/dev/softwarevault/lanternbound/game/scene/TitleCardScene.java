package dev.softwarevault.lanternbound.game.scene;

import java.util.Locale;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Mth;

/** "Chapter Three: The Weaver's Knot" over black, between acts. */
public final class TitleCardScene extends Scene {
	private static final float LENGTH = 5f;
	private final String title;
	private final String sub;
	/** A little isle that goes with the title, or null. */
	private final Sprite isle;
	private float leave = -1;

	public TitleCardScene(Game game, String title, String sub) {
		super(game);
		this.title = title;
		this.sub = sub;
		this.isle = game.atlas().find("card." + title.toLowerCase(Locale.ROOT).replace(' ', '_'));
	}

	@Override
	public void enter() {
		game.audio().play("chapter", 0.8f, 1f);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (leave < 0 && age > 1.2f && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked())) {
			leave = age;
		}
		if (leave < 0 && age > LENGTH) {
			leave = age;
		}
		if (leave >= 0 && age - leave > 0.6f) {
			close();
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		float a = Math.min(1, age / 0.5f);
		if (leave >= 0) {
			a = 1 - (age - leave) / 0.6f;
		}
		a = Math.max(0, a);
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, Math.min(1, a * 1.2f)));
		Font f = game.font();
		int cx = g.width() / 2;
		int cy = g.height() / 2;
		if (isle != null) {
			stars(g, a);
			// it comes up out of the dark and hangs there, turning over nothing
			float in = Mth.easeOutCubic(Math.min(1, age / 1.6f));
			float bob = game.settings().calm ? 0 : (float) Math.sin(age * 1.1f) * 2.5f;
			int room = g.height() - 44;
			float k = g.height() >= 2 * (isle.h() + 44) ? 2 : 1;
			float x = g.snap(cx - isle.w() * k / 2f);
			float y = g.snap(Math.max(2, (room - isle.h() * k) / 2f + 3) + (1 - in) * 14 + bob);
			g.sprite(isle, x, y, k, Mth.withAlpha(0xFFFFFFFF, a * in));
			cy = Math.min(g.height() - 24, Math.round((room + isle.h() * k) / 2f) + 28);
		}
		float t = Math.min(1, Math.max(0, (age - 0.3f) / 0.8f));
		int tw = f.bigWidth(title, 2);
		f.big(g, title, cx - tw / 2f, cy - 18 + (1 - Mth.easeOutCubic(t)) * 4, 2, Mth.withAlpha(Colors.GOLD_LIGHT, a * t), Mth.withAlpha(0xFF120D1C, a * t));
		float lw = (tw + 30) * Mth.easeOutCubic(t);
		g.rect(cx - lw / 2, cy + 2, lw, 1, Mth.withAlpha(Colors.GOLD, a * 0.7f));
		float s = Math.min(1, Math.max(0, (age - 0.9f) / 0.8f));
		f.centered(g, sub, cx, cy + 8, Mth.withAlpha(Colors.TEXT, a * s));
	}

	/** A few stars round the isle, each twinkling to its own clock. */
	private void stars(Canvas g, float a) {
		for (int i = 0; i < 46; i++) {
			int h = i * 0x9E3779B1 ^ title.hashCode();
			h ^= h >>> 15;
			h *= 0x85EBCA6B;
			h ^= h >>> 13;
			int x = (h >>> 1) % g.width();
			int y = (h >>> 9) % (g.height() - 30);
			float glint = game.settings().calm ? 0.5f : 0.45f + 0.4f * (float) Math.sin(age * (0.8f + i % 5 * 0.35f) + i);
			g.rect(x, y, 1, 1, Mth.withAlpha(i % 6 == 0 ? 0xFFFFE6B8 : 0xFFD8DCFF, a * glint));
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
