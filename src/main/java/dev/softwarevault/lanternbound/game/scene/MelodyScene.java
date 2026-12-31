package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * A tune to play back on four anvils: somebody strikes a bit of it, then it's your turn, and every
 * time a little more. Getting it wrong only means hearing it again, and after two goes at the same
 * bit the next anvil starts to glow.
 */
public final class MelodyScene extends Scene {
	private static final Button[] KEYS = {Button.LEFT, Button.UP, Button.DOWN, Button.RIGHT};
	/** The four anvils, as notes: a step, a third, a fifth and the octave of a slow old song. */
	private static final float[] PITCH = {0.75f, 1f, 1.189f, 1.498f};
	/** The last verse of the Long Wedding; each round plays a bit more of it. */
	private static final int[] TUNE = {0, 1, 2, 1, 3, 2, 1, 0};
	private static final int[] ROUNDS = {3, 5, 8};
	private static final float BEAT = 0.52f;

	private enum Phase {
		LISTEN, PLAY, WRONG, RIGHT, DONE
	}

	private final Runnable after;
	private Phase phase = Phase.LISTEN;
	private float clock = -0.9f;
	private int round;
	private int note;
	private int misses;
	private final float[] struck = {9, 9, 9, 9};
	private String said = "Listen first.";

	public MelodyScene(Game game, Runnable after) {
		super(game);
		this.after = after;
	}

	private void strike(int i) {
		struck[i] = 0;
		game.audio().play("anvil_note", 0.75f, PITCH[i]);
	}

	/** The anvil that comes next, or -1 while it isn't the hero's turn (for the bot). */
	public int wanted() {
		return phase == Phase.PLAY ? TUNE[note] : -1;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		for (int i = 0; i < 4; i++) {
			struck[i] += dt;
		}
		clock += dt;
		switch (phase) {
			case LISTEN -> {
				if (clock >= BEAT) {
					clock = 0;
					if (note < ROUNDS[round]) {
						strike(TUNE[note++]);
					} else {
						note = 0;
						phase = Phase.PLAY;
						said = "Now you.";
					}
				}
			}
			case PLAY -> {
				int hit = pressed();
				if (hit < 0) {
					break;
				}
				strike(hit);
				if (hit != TUNE[note]) {
					misses++;
					phase = Phase.WRONG;
					clock = 0;
					said = misses == 1 ? "Nearly. Listen again." : misses == 2 ? "It wants a slower hand. Again." : "Watch the one that glows.";
					game.audio().play("deny", 0.25f, 0.8f);
				} else if (++note == ROUNDS[round]) {
					phase = Phase.RIGHT;
					clock = 0;
					misses = 0;
					said = round == ROUNDS.length - 1 ? "..." : "That's it. There's more.";
				}
			}
			case WRONG, RIGHT -> {
				if (clock > 1.1f) {
					if (phase == Phase.RIGHT && ++round == ROUNDS.length) {
						phase = Phase.DONE;
						clock = 0;
						break;
					}
					phase = Phase.LISTEN;
					note = 0;
					clock = 0;
				}
			}
			case DONE -> {
				if (clock > 1.2f) {
					close();
					after.run();
				}
			}
		}
	}

	private int pressed() {
		Input in = game.input();
		for (int i = 0; i < 4; i++) {
			int[] b = anvil(i);
			if (in.pressed(KEYS[i]) || in.clicked() && in.mouseIn(b[0] - 26, b[1] - 34, 52, 50)) {
				return i;
			}
		}
		return -1;
	}

	/** Where an anvil's feet are. */
	private int[] anvil(int i) {
		int step = Math.min(74, (game.viewWidth() - 40) / 4);
		return new int[] {Math.round(game.viewWidth() / 2f + (i - 1.5f) * step), game.viewHeight() / 2 + 18};
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		float in = Math.min(1, age * 4);
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF0B0814, 0.62f * in));
		int pw = Math.min(330, g.width() - 16);
		int px = (g.width() - pw) / 2;
		int py = g.height() / 2 - 75;
		game.ui().panel(g, px, py, pw, 131, Ui.Style.DARK);
		f.centered(g, "The Last Verse", g.width() / 2f, py + 9, Colors.GOLD_LIGHT);
		f.centered(g, said, g.width() / 2f, py + 21, phase == Phase.WRONG ? Colors.ORANGE : Colors.TEXT_DIM);
		Sprite s = game.atlas().get("p.anvil");
		for (int i = 0; i < 4; i++) {
			int[] b = anvil(i);
			float ring = struck[i];
			boolean hint = phase == Phase.PLAY && misses >= 2 && TUNE[note] == i;
			if (ring < 0.4f || hint) {
				float a = hint ? 0.35f + 0.2f * (float) Math.sin(game.time() * 6) : 1 - ring / 0.4f;
				Sprite glow = game.atlas().get("fx.glow_m");
				g.sprite(glow, b[0] - glow.w() / 2f, b[1] - 12 - glow.h() / 2f, 1, Mth.withAlpha(0xFFFFC45A, a * 0.8f));
			}
			int hop = ring < 0.1f ? 1 : 0;
			g.sprite(s, b[0] - s.w(), b[1] - s.h() * 2 + hop, 2, ring < 0.25f ? 0xFFFFFFFF : 0xFFD8D0E0);
			if (ring < 0.5f) {
				for (int k = 0; k < 5; k++) {
					double way = -Math.PI * (0.15 + 0.175 * k);
					float far = 10 + ring * 46;
					g.rect(g.snap(b[0] + (float) Math.cos(way) * far), g.snap(b[1] - 22 + (float) Math.sin(way) * far * 0.7f), 2, 2,
							Mth.withAlpha(k % 2 == 0 ? 0xFFFFE07A : 0xFFF5862A, 1 - ring * 2));
				}
			}
			String key = game.input().key(KEYS[i]);
			int kw = game.ui().keycapWidth(key);
			game.ui().keycap(g, b[0] - kw / 2, b[1] + 8, key);
		}
		// how much of the verse there is, and how far you've got
		int dots = ROUNDS[Math.min(round, ROUNDS.length - 1)];
		for (int i = 0; i < dots; i++) {
			boolean on = phase == Phase.RIGHT || phase == Phase.DONE || (phase == Phase.PLAY || phase == Phase.LISTEN) && i < note;
			g.rect(g.width() / 2 - dots * 4 + i * 8, py + 118, 5, 3, on ? phase == Phase.LISTEN ? Colors.TEAL : Colors.GOLD : 0xFF3A2E56);
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
