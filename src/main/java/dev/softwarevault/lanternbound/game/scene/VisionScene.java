package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * A memory or a dream: painted panels with captions, played from a "vision_ID" label.
 * Inside it, "! image NAME" swaps the picture (sprite vision.NAME) with a slow dissolve.
 */
public final class VisionScene extends Scene implements ScriptRunner.Host {
	private final ScriptRunner runner;
	private Sprite image;
	private Sprite previous;
	private float swap = 1;
	private Script.Say line;
	private List<String> lines = List.of();
	private int scale = 1;
	private float reveal;
	private int length;
	private float wait;
	private float leaving = -1;

	public VisionScene(Game game, String id) {
		super(game);
		this.runner = new ScriptRunner(game.script(), this, "vision_" + id);
	}

	@Override
	public void enter() {
		game.audio().play("vision", 0.7f, 1f);
		next();
	}

	private void next() {
		runner.advance();
		line = runner.current();
		if (line == null) {
			if (runner.finished()) {
				leaving = age;
			}
			return;
		}
		// large letters from the settings, unless the words need more than four lines that way
		scale = game.settings().bigText ? 2 : 1;
		lines = game.font().wrap(line.text(), scale > 1 ? (game.viewWidth() - 24) / 2 : Math.min(280, game.viewWidth() - 40));
		if (scale > 1 && lines.size() > 4) {
			scale = 1;
			lines = game.font().wrap(line.text(), Math.min(280, game.viewWidth() - 40));
		}
		reveal = 0;
		length = 0;
		for (String l : lines) {
			length += Font.visibleLength(l);
		}
	}

	@Override
	public boolean test(String test, String[] args) {
		WorldScene w = game.world();
		return w != null && w.story().test(test, args);
	}

	@Override
	public String expand(String text) {
		WorldScene w = game.world();
		return w == null ? text : w.story().expand(text);
	}

	@Override
	public boolean command(ScriptRunner r, Script.Cmd cmd) {
		String[] a = cmd.args();
		switch (cmd.name()) {
			case "image" -> {
				previous = image;
				image = game.atlas().get("vision." + a[0]);
				swap = 0;
			}
			case "sound" -> game.audio().play(a[0], a.length > 1 ? Float.parseFloat(a[1]) : 0.7f, 1f);
			case "wait" -> {
				wait = Float.parseFloat(a[0]);
				return true;
			}
			default -> {
				// visions are only pictures and words; anything else is a writing mistake
				throw new IllegalStateException("command !" + cmd.name() + " is not allowed in a vision");
			}
		}
		return false;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		swap = Math.min(1, swap + dt / 1.1f);
		if (leaving >= 0) {
			if (age - leaving > 0.9f) {
				close();
			}
			return;
		}
		if (runner.waiting()) {
			wait -= dt;
			if (wait <= 0) {
				runner.resume();
				next();
			}
			return;
		}
		if (line == null) {
			return;
		}
		reveal = Math.min(length, reveal + game.settings().charsPerSecond() * 0.8f * dt);
		Input in = game.input();
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked()) {
			if (reveal < length) {
				reveal = length;
			} else {
				game.audio().play("talk_next", 0.25f, 0.8f);
				next();
			}
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		float a = Math.min(1, age / 0.8f);
		if (leaving >= 0) {
			a = Math.max(0, 1 - (age - leaving) / 0.9f);
		}
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF0B0814, Math.min(1, a * 1.3f)));
		int cx = g.width() / 2;
		// room for the words underneath: three lines, or four large ones
		int words = game.settings().bigText ? 116 : 62;
		float scale = g.fit(Math.min((g.width() - 20) / 192f, (g.height() - words) / 108f));
		float iw = 192 * scale;
		float ih = 108 * scale;
		float ix = g.snap(cx - iw / 2);
		float iy = Math.max(8, g.snap((g.height() - ih) / 2 - (words - 26) / 2f));
		g.rect(ix - 2, iy - 2, iw + 4, ih + 4, Mth.withAlpha(0xFF3A2E56, a));
		if (previous != null && swap < 1) {
			g.sprite(previous, ix, iy, scale, Mth.withAlpha(0xFFFFFFFF, a * (1 - swap)));
		}
		if (image != null) {
			g.sprite(image, ix, iy, scale, Mth.withAlpha(0xFFFFFFFF, a * swap));
		}
		// soft vignette edges sell the "memory" look
		for (int i = 0; i < 6; i++) {
			int c = Mth.withAlpha(0xFF0B0814, a * (0.5f - i * 0.08f));
			g.rect(ix + i, iy + i, iw - i * 2, 1, c);
			g.rect(ix + i, iy + ih - 1 - i, iw - i * 2, 1, c);
		}
		if (line != null) {
			Font f = game.font();
			int y = Math.round(iy + ih) + 9;
			int left = (int) reveal;
			for (String l : lines) {
				f.rich(g, l, cx - f.width(l) * this.scale / 2f, y, this.scale, Mth.withAlpha(0xFFE8DDF8, a), Math.max(0, left), game.time(), true);
				left -= Font.visibleLength(l);
				y += Font.LINE * this.scale;
			}
			if (reveal >= length) {
				g.sprite(game.atlas().get("ui.next"), cx - 3, y + 2 + Math.round(Math.sin(game.time() * 5)), 1, Mth.withAlpha(0xFFFFFFFF, a));
			}
		}
		if (age < 3) {
			game.font().draw(g, "memory", 6, g.height() - 12, Mth.withAlpha(Colors.TEXT_FAINT, a * Math.max(0, 1 - age / 3)));
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
