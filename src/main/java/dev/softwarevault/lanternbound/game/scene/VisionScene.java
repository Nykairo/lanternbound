package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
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
import dev.softwarevault.lanternbound.game.util.Noise;

/**
 * A memory, a dream or a big moment: painted panels with captions, played from a "vision_ID" label.
 * Inside it, "! image NAME" swaps the picture (sprite vision.NAME) with a slow dissolve, "! air KIND" says what
 * drifts through it, and "! now" that this is happening right now and isn't somebody's memory. "! layer NAME CHOICE"
 * lays the sprite vision.NAME_whatever-was-chosen over it, so a picture can show how the player decided.
 * "! dark" keeps the world out of sight before it and after it, until the next time somebody speaks.
 */
public final class VisionScene extends Scene implements ScriptRunner.Host {
	/** A picture deserves a moment longer than a sentence. */
	private final Hurry hurry = new Hurry(0.4f);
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
	private boolean now;
	private String air = "";
	private final List<Sprite> layers = new ArrayList<>();

	public VisionScene(Game game, String id) {
		super(game);
		this.runner = new ScriptRunner(game.script(), this, "vision_" + id);
	}

	@Override
	public void enter() {
		next();
		if (now) {
			game.audio().play("page", 0.5f, 0.8f);
		} else {
			game.audio().play("vision", 0.7f, 1f);
		}
	}

	/** What the caption says at the moment, or null in between. */
	public Script.Say line() {
		return line;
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
		lines = game.font().balance(line.text(), scale > 1 ? (game.viewWidth() - 40) / 2 : Math.min(340, game.viewWidth() - 40));
		if (scale > 1 && lines.size() > 4) {
			scale = 1;
			lines = game.font().balance(line.text(), Math.min(340, game.viewWidth() - 40));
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
				layers.clear();
			}
			case "layer" -> {
				WorldScene w = game.world();
				String chosen = w == null ? null : game.save().world.choices.get(a[1]);
				if (chosen != null) {
					layers.add(game.atlas().get("vision." + a[0] + "_" + chosen));
				}
			}
			case "now" -> now = true;
			case "dark" -> {
				if (game.world() != null) {
					game.world().veil = 1;
				}
			}
			case "air" -> air = a.length == 0 ? "" : a[0];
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
		boolean on = hurry.tick(game.input(), dt);
		if (runner.waiting()) {
			wait -= hurry.on() ? dt * 4 : dt;
			if (wait <= 0) {
				runner.resume();
				next();
			}
			return;
		}
		if (line == null) {
			return;
		}
		reveal = hurry.on() ? length : Math.min(length, reveal + game.settings().charsPerSecond() * 0.8f * dt);
		Input in = game.input();
		if (on) {
			next();
		} else if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked()) {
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
		int words = game.settings().bigText ? 116 : 54;
		float scale = g.fit(Math.min((g.width() - 20) / 192f, (g.height() - words) / 108f));
		float iw = 192 * scale;
		float ih = 108 * scale;
		float ix = g.snap(cx - iw / 2);
		float iy = Math.max(4, g.snap((g.height() - ih) / 2 - (words - 18) / 2f));
		g.rect(ix - 2, iy - 2, iw + 4, ih + 4, Mth.withAlpha(0xFF3A2E56, a));
		if (previous != null && swap < 1) {
			g.sprite(previous, ix, iy, scale, Mth.withAlpha(0xFFFFFFFF, a * (1 - swap)));
		}
		if (image != null) {
			g.sprite(image, ix, iy, scale, Mth.withAlpha(0xFFFFFFFF, a * swap));
			for (Sprite s : layers) {
				g.sprite(s, ix, iy, scale, Mth.withAlpha(0xFFFFFFFF, a * swap));
			}
		}
		if (image != null && !air.isEmpty()) {
			air(g, ix, iy, scale, a * swap);
		}
		// soft vignette edges sell the "memory" look
		for (int i = 0; i < 6; i++) {
			int c = Mth.withAlpha(0xFF0B0814, a * (0.5f - i * 0.08f));
			g.rect(ix + i, iy + i, iw - i * 2, 1, c);
			g.rect(ix + i, iy + ih - 1 - i, iw - i * 2, 1, c);
		}
		if (line != null) {
			Font f = game.font();
			int y = Math.round(iy + ih) + 8;
			int left = (int) reveal;
			for (String l : lines) {
				f.rich(g, l, cx - f.width(l) * this.scale / 2f, y, this.scale, Mth.withAlpha(0xFFE8DDF8, a), Math.max(0, left), game.time(), true);
				left -= Font.visibleLength(l);
				y += Font.LINE * this.scale;
			}
			if (reveal >= length && !lines.isEmpty()) {
				// behind the last word, where there is always room for it
				float end = cx + f.width(lines.get(lines.size() - 1)) * this.scale / 2f;
				g.sprite(game.atlas().get("ui.next"), end + 5, y - Font.LINE * this.scale + (Font.CAP * this.scale - 5) / 2f + Math.round(Math.sin(game.time() * 5)), 1, Mth.withAlpha(0xFFFFFFFF, a));
			}
		}
		if (age < 3 && !now) {
			game.font().draw(g, "memory", 6, g.height() - 12, Mth.withAlpha(Colors.TEXT_FAINT, a * Math.max(0, 1 - age / 3)));
		}
	}

	/** What can drift through a picture. */
	public static final List<String> AIRS = List.of("motes", "embers", "snow", "stars", "petals", "leaves", "notes", "bubbles", "ash");

	/** Little things that move, in the picture's own pixels, so that it isn't only a picture. */
	private void air(Canvas g, float ix, float iy, float scale, float alpha) {
		boolean calm = game.settings().calm;
		int n = calm ? 8 : switch (air) {
			case "snow", "ash" -> 30;
			case "notes", "bubbles" -> 10;
			default -> 20;
		};
		for (int i = 0; i < n; i++) {
			float u = Noise.unit(i, 3, 91), v = Noise.unit(i, 7, 91), w = Noise.unit(i, 11, 91);
			float life = 4.5f + w * 5;
			float t = age / life + v;
			int turn = (int) t;
			t -= turn;
			// it comes back somewhere else every time
			float x = 6 + 180 * Noise.unit(i, turn, 92);
			float sway = (float) Math.sin(age * (0.7f + u) + i * 2.1f);
			float show = (float) Math.sin(t * Math.PI) * alpha;
			float y;
			Sprite s = null;
			int c = 0xFFFFFFFF;
			switch (air) {
				case "embers" -> {
					y = 104 - t * (50 + 40 * u);
					x += sway * 4;
					c = w > 0.5f ? 0xFFFFC860 : 0xFFFF8A3C;
				}
				case "snow", "ash" -> {
					y = 4 + t * 98;
					x += sway * 5;
					c = air.equals("ash") ? 0xFFB8AEC4 : 0xFFF4F8FF;
				}
				case "stars" -> {
					x = 6 + 180 * u;
					y = 5 + 46 * w;
					show = alpha * Math.max(0, (float) Math.sin(age * (1.1f + v * 1.7f) + i * 1.7f));
					s = i % 3 == 0 ? game.atlas().get("fx.star") : null;
					c = 0xFFFFF6D8;
				}
				case "petals", "leaves" -> {
					y = 6 + t * 90;
					x += t * 22 + sway * 5;
					s = game.atlas().get(air.equals("petals") ? "fx.petal" : "fx.leaf");
				}
				case "notes" -> {
					y = 92 - t * 62;
					x += sway * 5;
					s = game.atlas().get("fx.note." + i % 2);
				}
				case "bubbles" -> {
					y = 100 - t * 70;
					x += sway * 3;
					c = i % 3 == 0 ? 0xFFFFD0F0 : 0xFFD6F0FF;
				}
				default -> {
					y = 14 + 84 * u - t * 14;
					x += sway * 6;
					c = 0xFFFFE9A8;
				}
			}
			if (x < 3 || x > 188 || y < 3 || y > 104 || show <= 0.02f) {
				continue;
			}
			float px = ix + Math.round(x) * scale, py = iy + Math.round(y) * scale;
			if (s != null) {
				g.sprite(s, px, py, scale, Mth.withAlpha(c, show));
			} else if (air.equals("bubbles")) {
				int soft = Mth.withAlpha(c, show * 0.85f);
				g.rect(px, py - scale, scale, scale, soft);
				g.rect(px - scale, py, scale, scale, soft);
				g.rect(px + scale, py, scale, scale, soft);
				g.rect(px, py + scale, scale, scale, soft);
			} else {
				g.rect(px, py, scale, scale, Mth.withAlpha(c, show * 0.9f));
			}
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
