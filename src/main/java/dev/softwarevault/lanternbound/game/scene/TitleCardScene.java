package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Mth;

/** "Chapter Three: The Weaver's Knot" over black, between acts. */
public final class TitleCardScene extends Scene {
	private static final float LENGTH = 4.2f;
	private final String title;
	private final String sub;
	private float leave = -1;

	public TitleCardScene(Game game, String title, String sub) {
		super(game);
		this.title = title;
		this.sub = sub;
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
		float t = Math.min(1, Math.max(0, (age - 0.3f) / 0.8f));
		int tw = f.bigWidth(title, 2);
		f.big(g, title, cx - tw / 2f, cy - 18 + (1 - Mth.easeOutCubic(t)) * 4, 2, Mth.withAlpha(Colors.GOLD_LIGHT, a * t), Mth.withAlpha(0xFF120D1C, a * t));
		float lw = (tw + 30) * Mth.easeOutCubic(t);
		g.rect(cx - lw / 2, cy + 2, lw, 1, Mth.withAlpha(Colors.GOLD, a * 0.7f));
		float s = Math.min(1, Math.max(0, (age - 0.9f) / 0.8f));
		f.centered(g, sub, cx, cy + 8, Mth.withAlpha(Colors.TEXT, a * s));
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
