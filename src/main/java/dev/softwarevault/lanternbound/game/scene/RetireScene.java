package dev.softwarevault.lanternbound.game.scene;

import java.util.Locale;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.quest.Rank;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.util.Rng;

/**
 * The ending after the ending: the hero walks home, builds a little house, grows old
 * through the seasons and one night falls asleep for good. Played once when a story is
 * retired, and again from the memorial whenever someone wants to.
 */
public final class RetireScene extends Scene {
	/** Asks first. Retiring is the one thing in the game that can't be undone. */
	public static final class Confirm extends Scene {
		private final ConfirmScene inner;

		public Confirm(Game game) {
			super(game);
			String name = game.save().hero.name;
			inner = new ConfirmScene(game, "Put down the lantern for good? " + name
					+ "'s story ends here and this save becomes a memorial you can visit, but not play.",
					"Rest now", "Not yet", () -> {
						game.storePosition();
						game.push(new RetireScene(game, game.save(), false));
					});
		}

		@Override
		public void enter() {
			close();
			game.push(inner);
		}

		@Override
		public void render(Canvas g, float alpha) {
		}
	}

	private static final float[] STARTS = {0, 11, 24, 46, 58, 74, 86};
	private static final float END = 96;
	private static final int W = 320;
	private static final int H = 180;

	private final SaveGame save;
	private final boolean replay;
	private final int yearsAfter;
	private final String[] captions;
	private float t;
	private int lastHammer = -1;
	private float speed = 1;
	private boolean done;
	private final float[] snowX = new float[60];
	private final float[] snowY = new float[60];

	public RetireScene(Game game, SaveGame save, boolean replay) {
		super(game);
		this.save = save;
		this.replay = replay;
		Rng rng = new Rng(save.seed ^ 0x5EA5L);
		this.yearsAfter = 48 + rng.nextInt(20);
		for (int i = 0; i < snowX.length; i++) {
			snowX[i] = rng.range(0f, W);
			snowY[i] = rng.range(0f, H);
		}
		String name = save.hero.name;
		String partner = save.coop != null && !save.coop.partnerName.isEmpty() ? save.coop.partnerName : null;
		long quests = save.stats.get("quests");
		String told = quests > 1 ? quests + " echoes from the sky, and made most of them sound easy."
				: quests == 1 ? "the one echo they caught from the sky, and made it sound easy."
				: "the echoes from the sky, and made catching them sound easy.";
		this.captions = new String[] {
				"When the last lantern was lit, " + name + " walked home.",
				"On the hill above Hearthstead they built a small house, with a round door and a lantern by it.",
				partner != null ? partner + " lived just down the road, and never once knocked before coming in."
						: "Tamsin brought letters from every isle. Odile came by to argue about bread.",
				"They told the children about " + told,
				"The years went by like lanterns on the wind.",
				"One quiet night, with the window open and the lantern turned low, " + name + " fell asleep.",
				"And in the morning the light they had carried was not in the house anymore.",
				"Some say there is a new star over Hearthstead now. It's the warm one."};
	}

	@Override
	public boolean opaque() {
		return true;
	}

	@Override
	public void enter() {
		game.music("ending");
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		t += dt * speed;
		for (int i = 0; i < snowX.length; i++) {
			snowY[i] += dt * (12 + i % 5 * 3);
			snowX[i] += (float) Math.sin(t + i) * dt * 6;
			if (snowY[i] > H) {
				snowY[i] = -2;
			}
		}
		if (scene() == 1 && local() < 8) {
			int beat = (int) (local() / 0.6f);
			if (beat != lastHammer) {
				lastHammer = beat;
				game.audio().play("hammer", 0.35f, game.rng.range(0.9f, 1.1f));
			}
		}
		Input in = game.input();
		boolean press = in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked();
		speed = in.held(Button.CONFIRM) || in.held(Button.ATTACK) ? 4 : 1;
		if (t >= END && press && !done) {
			finish();
		} else if (in.pressed(Button.BACK) && replay) {
			close();
		}
	}

	private void finish() {
		done = true;
		if (!replay) {
			save.retired = true;
			save.retiredAt = game.now();
			// remembered as they looked on the day, whatever skin the player wears later
			if (save.hero.look.ownSkin) {
				save.hero.look.tones = HeroLook.resolve(save.hero.look, game.skinTones());
				save.hero.look.ownSkin = false;
			}
			save.epitaph = epitaph();
			game.core.markDirty();
			game.core.saveActive(true);
		}
		game.music(null);
		if (replay) {
			close();
		} else {
			game.toTitle();
		}
	}

	public String epitaph() {
		return "Lamplighter of Hearthstead. Lived " + yearsAfter + " quiet years after the last lantern.";
	}

	private int scene() {
		for (int i = STARTS.length - 1; i >= 0; i--) {
			if (t >= STARTS[i]) {
				return i;
			}
		}
		return 0;
	}

	private float local() {
		return t - STARTS[scene()];
	}

	private float length(int scene) {
		return (scene + 1 < STARTS.length ? STARTS[scene + 1] : END) - STARTS[scene];
	}

	// --- drawing --------------------------------------------------------------------

	@Override
	public void render(Canvas g, float alpha) {
		g.rect(0, 0, g.width(), g.height(), 0xFF000000);
		float scale = g.fit(Math.min(g.width() / (float) W, g.height() / (float) H));
		// everything is drawn on a 320x180 stage, then scaled up as a whole
		Stage s = new Stage(g, g.snap((g.width() - W * scale) / 2), g.snap((g.height() - H * scale) / 2), scale);
		if (g.width() >= W * scale + 8 && g.height() >= H * scale + 8) {
			// a thin frame, like an old picture on a wall, when the window leaves room for one
			g.rect(s.ox - 2, s.oy - 2, W * scale + 4, H * scale + 4, 0xFF2A2140);
			g.rect(s.ox - 1, s.oy - 1, W * scale + 2, H * scale + 2, 0xFF120D1C);
		}
		int sc = scene();
		float lt = local();
		switch (sc) {
			case 0 -> roadHome(s, lt);
			case 1 -> building(s, lt);
			case 2 -> seasons(s, lt);
			case 3 -> evening(s, lt);
			case 4 -> night(s, lt);
			case 5 -> star(s, lt);
			default -> epitaphCard(s, lt);
		}
		// fade between the parts
		float edge = Math.min(lt, length(sc) - lt);
		if (sc < 6 && edge < 0.8f) {
			s.rect(0, 0, W, H, Mth.withAlpha(0xFF000000, 1 - edge / 0.8f));
		}
		if (sc == 6 && lt < 1) {
			s.rect(0, 0, W, H, Mth.withAlpha(0xFF000000, 1 - lt));
		}
		caption(s, sc, lt);
		if (t >= END) {
			Font f = game.font();
			String key = game.input().key(Button.CONFIRM);
			game.ui().hint(g, g.width() - game.ui().hintWidth(key, "Continue") - 8, g.height() - 14, key, "Continue");
		} else if (age < 4) {
			// up in the corner, out of the way of the words
			game.font().shadow(g, "hold " + game.input().key(Button.CONFIRM) + " to speed up", 6, 5,
					Mth.withAlpha(Colors.TEXT_DIM, Math.max(0, 1 - age / 4)));
		}
	}

	private void caption(Stage s, int sc, float lt) {
		int line = switch (sc) {
			case 0 -> 0;
			case 1 -> 1;
			case 2 -> lt < length(2) / 2 ? 2 : 3;
			case 3 -> 4;
			case 4 -> lt < length(4) * 0.55f ? 5 : 6;
			case 5 -> 7;
			default -> -1;
		};
		if (line < 0) {
			return;
		}
		float into = sc == 2 && line == 3 ? lt - length(2) / 2 : sc == 4 && line == 6 ? lt - length(4) * 0.55f : lt;
		float a = Mth.clamp((into - 0.8f) / 1.2f, 0, 1);
		Font f = game.font();
		var lines = f.balance(captions[line], 280);
		int y = H - 7 - lines.size() * 10;
		s.rect(0, y - 4, W, lines.size() * 10 + 8, Mth.withAlpha(0xFF000000, 0.45f * a));
		for (String l : lines) {
			s.text(l, (W - f.width(l)) / 2, y, Mth.withAlpha(0xFFF4EEDC, a));
			y += 10;
		}
	}

	/** Where the house stands on the hill, and where its lamp, chimney and door are. */
	private static final int HOUSE_X = 186;
	private static final int HOUSE_Y = 71;
	private static final int FEET = 145;

	private Sprite art(String name) {
		return game.atlas().get("retire." + name);
	}

	/** One painting for the whole stage, let through the one that is there already by a. */
	private void backdrop(Stage s, String name, float a) {
		if (a > 0) {
			s.sprite(art(name), 0, 0, Mth.withAlpha(0xFFFFFFFF, Math.min(1, a)));
		}
	}

	private void hero(Stage s, String frame, float x, float y, float age, int alpha) {
		s.hero(save.hero.look, frame, x, y, age, alpha);
	}

	/** The house as it looks at this time of day. Its windows keep their own light. */
	private void house(Stage s, boolean snow, int tint, float light) {
		s.sprite(art(snow ? "house_snow" : "house"), HOUSE_X, HOUSE_Y, tint);
		if (light > 0) {
			s.sprite(art(snow ? "glow_snow" : "glow"), HOUSE_X, HOUSE_Y, Mth.withAlpha(0xFFFFFFFF, light));
			s.glow(HOUSE_X + 50, HOUSE_Y + 46, 0, Mth.withAlpha(0xFFFFC870, 0.4f * light));
		}
	}

	private void roadHome(Stage s, float lt) {
		backdrop(s, "road", 1);
		boolean walking = lt < 9.5f;
		float x = Mth.lerp(-20, 158, Math.min(1, lt / 9.5f));
		s.shadow(x, FEET, 0.3f);
		hero(s, walking ? "walkr" + ((int) (lt * 10) % Hero.WALK) : "idlel" + ((int) (lt * 2) % 2), x, FEET, 0, 255);
		// Pip, the little lantern spark, bobbing along
		float px = x - 17;
		float py = FEET - 6 + (float) Math.sin(lt * 4) * 2;
		s.glow(px, py - 11, 0, 0x66FFD27A);
		Sprite pip = game.atlas().get("npc.pip.r" + ((int) (lt * 4) % 2));
		s.sprite(pip, px - pip.ox(), py - pip.oy(), 0xFFFFFFFF);
	}

	private void building(Stage s, float lt) {
		backdrop(s, "hill1", 1);
		float rise = Mth.clamp((lt - 2.4f) / 6f, 0, 1);
		if (rise <= 0) {
			s.sprite(art("planks"), HOUSE_X + 16, HOUSE_Y + 46, 0xFFFFFFFF);
		} else {
			// it goes up from the ground, a course at a time
			Sprite whole = art("house");
			int course = Math.round(whole.h() * rise / 4) * 4;
			int top = Math.max(0, whole.h() - course);
			Sprite built = whole.within(0, 0, 0, top, whole.w(), whole.h());
			if (built != null) {
				s.sprite(built, HOUSE_X, HOUSE_Y + top, 0xFFFFFFFF);
			}
			if (rise < 1) {
				s.sprite(art("planks"), HOUSE_X - 34, HOUSE_Y + 52, 0xFFFFFFFF);
				for (int i = 0; i < 5; i++) {
					float p = (lt * 1.7f + i * 0.37f) % 1;
					float dx = (i * 29 + (int) (lt * 1.7f + i * 0.37f) * 17) % 64;
					s.puff((int) (p * 3), HOUSE_X + 4 + dx, HOUSE_Y + top - p * 5, Mth.withAlpha(0xFFE8DCC8, 0.6f * (1 - p)));
				}
			}
		}
		int knock = (int) (lt * 7) % 4;
		String frame = rise < 1 ? "atkr" + (knock == 0 ? 0 : 1) : "idler" + ((int) (lt * 2) % 2);
		s.shadow(HOUSE_X - 8, FEET, 0.3f);
		hero(s, frame, HOUSE_X - 8, FEET, 0, 255);
		if (rise < 1) {
			hammer(s, Math.min(knock, 2));
		}
		if (rise >= 1) {
			smoke(s, lt);
		}
	}

	private void hammer(Stage s, int pose) {
		Sprite h = game.atlas().get("fx.hammer." + pose);
		s.sprite(h, HOUSE_X - (pose == 0 ? 2 : 5) - h.ox(), FEET - (pose == 0 ? 11 : 7) - h.oy(), 0xFFFFFFFF);
	}

	private void smoke(Stage s, float lt) {
		for (int i = 0; i < 6; i++) {
			float p = (lt * 0.22f + i / 6f) % 1;
			float x = HOUSE_X + 56 + (float) Math.sin(p * 5 + i) * 3 * p + p * p * 12;
			s.puff(Math.min(3, (int) (p * 4)), x, HOUSE_Y + 1 - p * 34, Mth.withAlpha(0xFFF4F0F8, 0.55f * (1 - p)));
		}
	}

	private void seasons(Stage s, float lt) {
		float len = length(2);
		float part = len / 4;
		int season = Math.min(3, (int) (lt / part));
		float age = Mth.clamp(lt / len, 0, 1) * 0.75f;
		// the next season comes in over the last one
		float in = season == 0 ? 1 : Math.min(1, (lt - season * part) / 0.9f);
		if (in < 1) {
			backdrop(s, "hill" + (season - 1), 1);
		}
		backdrop(s, "hill" + season, in);
		house(s, false, 0xFFFFFFFF, 0);
		if (season == 3) {
			s.sprite(art("house_snow"), HOUSE_X, HOUSE_Y, Mth.withAlpha(0xFFFFFFFF, in));
		}
		smoke(s, lt);
		// the garden grows in spring and summer, gets harvested in autumn and sleeps under the snow
		s.sprite(art("soil"), 84, 128, season == 3 ? Mth.lerpColor(0xFFFFFFFF, 0xFFD8E4F4, in) : 0xFFFFFFFF);
		if (season < 3) {
			Sprite crop = art("crop" + (season + (season < 2 && lt - season * part > part * 0.5f ? 1 : season == 2 ? 1 : 0)));
			for (int i = 0; i < 5; i++) {
				s.sprite(crop, 85 + i * 16, 124 + i % 2 * 3, 0xFFFFFFFF);
			}
		}
		s.sprite(art("bench"), HOUSE_X - 34, 122, 0xFFFFFFFF);
		int sitX = HOUSE_X - 20;
		switch (season) {
			case 0 -> {
				s.shadow(126, FEET + 4, 0.3f);
				hero(s, "idleu" + ((int) (lt * 2) % 2), 126, FEET + 4, age, 255);
				falling(s, lt, "fx.petal", 0xFFF8C4D8);
			}
			case 1 -> {
				hero(s, "sit", sitX, 137, age, 255);
				visitor(s, save.coop != null && !save.coop.partnerName.isEmpty(), HOUSE_X - 48, FEET, lt);
				for (int i = 0; i < 7; i++) {
					// butterflies, or bees, or whatever it is that has nothing to do in summer
					float x = 40 + (i * 41) % 230 + (float) Math.sin(lt * 1.3f + i * 2) * 9;
					float y = 122 + (i * 17) % 34 + (float) Math.sin(lt * 3 + i) * 4;
					s.rect(x, y, (int) (lt * 9 + i) % 2 == 0 ? 2 : 1, 1, i % 2 == 0 ? 0xFFFFFFFF : 0xFFFFD84A);
				}
			}
			case 2 -> {
				float x = 126 + (float) Math.sin(lt * 0.6f) * 12;
				s.shadow(x, FEET + 4, 0.3f);
				hero(s, (Math.cos(lt * 0.6f) > 0 ? "walkr" : "walkl") + ((int) (lt * 6) % Hero.WALK), x, FEET + 4, age, 255);
				falling(s, lt, "fx.leaf", 0xFFE08A2C);
			}
			default -> {
				hero(s, "sit", sitX, 137, age, 255);
				for (int i = 0; i < snowX.length; i++) {
					s.rect(snowX[i], snowY[i], i % 7 == 0 ? 2 : 1, i % 7 == 0 ? 2 : 1, Mth.withAlpha(0xFFFFFFFF, 0.85f * in));
				}
			}
		}
	}

	private void visitor(Stage s, boolean partner, float x, float y, float lt) {
		s.shadow(x, y, 0.3f);
		if (partner) {
			s.hero(save.coop.partner.look, "idler" + ((int) (lt * 2) % 2), x, y, 0.4f, 255);
		} else {
			Sprite v = game.atlas().get("npc.tamsin.r" + ((int) (lt * 2) % 2));
			s.sprite(v, x - v.ox(), y - v.oy(), 0xFFFFFFFF);
		}
	}

	/** Petals in spring, leaves in autumn, off the old tree and across the hill. */
	private void falling(Stage s, float lt, String what, int color) {
		Sprite leaf = game.atlas().get(what);
		for (int i = 0; i < 20; i++) {
			float p = (lt * 0.13f + i / 20f) % 1;
			float x = (i * 53 + lt * 14) % (W + 20) - 10 + (float) Math.sin(lt * 2 + i) * 5;
			int tint = i % 3 == 0 ? Mth.lerpColor(color, 0xFFFFFFFF, 0.35f) : color;
			s.sprite(leaf, x, 60 + p * 100, Mth.withAlpha(tint, 0.9f * Math.min(1, (1 - p) * 5)));
		}
	}

	private void evening(Stage s, float lt) {
		float night = Mth.clamp((lt - 1.5f) / (length(3) - 4), 0, 1);
		backdrop(s, "dusk", 1);
		backdrop(s, "night", night);
		int tint = Mth.lerpColor(0xFFD8B4C0, 0xFF5C5488, night);
		s.sprite(art("patch"), HOUSE_X - 40, 130, Mth.withAlpha(0xFFFFFFFF, 0.45f + 0.55f * night));
		house(s, false, tint, 1);
		smoke(s, lt);
		s.sprite(art("bench"), HOUSE_X - 34, 122, tint);
		hero(s, "sit", HOUSE_X - 20, 137, 1, 255);
		// lanterns rising from the town below
		for (int i = 0; i < 16; i++) {
			float p = (lt * 0.045f + i / 16f) % 1;
			boolean near = i % 3 == 0;
			Sprite lantern = game.atlas().get(near ? "title.lantern_big" : "title.lantern");
			float x = 16 + (i * 47) % 120 + p * 40 + (float) Math.sin(lt * 0.7f + i) * 5;
			float y = 118 - p * 140;
			float a = Math.min(1, Math.min(p * 8, (1 - p) * 4));
			s.glow(x, y, 0, Mth.withAlpha(0xFFFFC060, (near ? 0.36f : 0.22f) * a));
			s.sprite(lantern, x - lantern.ox(), y - lantern.oy(), Mth.withAlpha(0xFFFFFFFF, a));
		}
		fireflies(s, lt, night);
	}

	private void fireflies(Stage s, float lt, float much) {
		for (int i = 0; i < 10; i++) {
			float on = Math.max(0, (float) Math.sin(lt * 1.4f + i * 2.3f)) * much;
			if (on > 0.05f) {
				Sprite f = game.atlas().get("fx.firefly." + ((int) (lt * 5 + i) % 2));
				s.sprite(f, 30 + (i * 67) % 250 + (float) Math.sin(lt * 0.7f + i) * 10, 134 + (i * 23) % 36 + (float) Math.cos(lt + i) * 4, Mth.withAlpha(0xFFFFFFFF, on));
			}
		}
	}

	/** Inside the little house, for the last time. */
	private void night(Stage s, float lt) {
		float dim = Mth.clamp((lt - 4) / 5f, 0, 1);
		backdrop(s, "room", 1);
		int breath = (int) (lt * 0.8f) % 2;
		s.sprite(art("bed"), 100, 96, 0xFFFFFFFF);
		hero(s, "sleep", 122, 113 - (lt < 13 ? breath : 0), 1, 255);
		s.sprite(art("quilt"), 124, 106 - (lt < 13 ? breath : 0), 0xFFFFFFFF);
		float flicker = 0.88f + 0.12f * (float) Math.sin(lt * 9) * (float) Math.sin(lt * 5.3f);
		float light = (1 - dim) * flicker;
		// the fire burns down along with the lamp
		s.sprite(art("shade"), 0, 0, Mth.withAlpha(0xFFFFFFFF, 0.25f + 0.75f * dim));
		s.glow(82, 87, 1, Mth.withAlpha(0xFFFFC870, 0.55f * light));
		s.sprite(art("lantern"), 76, 83, Mth.lerpColor(0xFFFFFFFF, 0xFF585878, dim));
		if (light > 0.04f) {
			s.rect(81, 91, 3, 4, Mth.withAlpha(0xFFFFB84A, light));
			s.rect(82, 90, 1, 4, Mth.withAlpha(0xFFFFF6DE, light));
		}
		// after the lamp goes out, a little light leaves through the window
		float rise = Mth.clamp((lt - 9.5f) / 5f, 0, 1);
		if (rise > 0 && rise < 1) {
			float e = Mth.easeOutCubic(rise);
			float x = Mth.lerp(116, 222, rise) + (float) Math.sin(rise * 9) * 4;
			float y = Mth.lerp(104, 46, e);
			for (int i = 1; i < 9; i++) {
				float q = Math.max(0, rise - i * 0.014f);
				s.rect(Mth.lerp(116, 222, q) + (float) Math.sin(q * 9) * 4, Mth.lerp(104, 46, Mth.easeOutCubic(q)), 1, 1, Mth.withAlpha(0xFFFFE9A8, 0.6f - i * 0.065f));
			}
			s.glow(x, y, 0, 0xA0FFE0A0);
			s.rect(x - 1, y - 1, 2, 2, 0xFFFFFFF0);
		}
	}

	private void star(Stage s, float lt) {
		backdrop(s, "night", 1);
		house(s, false, 0xFF3C3660, 0);
		s.sprite(art("bench"), HOUSE_X - 34, 122, 0xFF3C3660);
		float rise = Mth.clamp(lt / 6f, 0, 1);
		float x = Mth.lerp(HOUSE_X + 24, 160, rise);
		float y = Mth.lerp(HOUSE_Y + 22, 30, Mth.easeOutCubic(rise));
		newStar(s, x, y, rise, lt);
	}

	/** The warm one. */
	private void newStar(Stage s, float x, float y, float grown, float lt) {
		float pulse = 0.7f + 0.3f * (float) Math.sin(lt * 2);
		s.glow(x, y, 1, Mth.withAlpha(0xFFFFD890, 0.34f * pulse * grown));
		s.glow(x, y, 0, Mth.withAlpha(0xFFFFE8B8, 0.75f * pulse));
		int ray = Math.round(9 * grown * (0.75f + 0.25f * pulse));
		for (int i = ray; i > 0; i--) {
			int c = Mth.withAlpha(0xFFFFF0C8, 0.75f * (1 - i / (float) (ray + 1)));
			s.rect(x - i, y, 1, 1, c);
			s.rect(x + i, y, 1, 1, c);
			s.rect(x, y - i, 1, 1, c);
			s.rect(x, y + i, 1, 1, c);
		}
		s.rect(x - 1, y - 1, 3, 3, 0xFFFFFFF4);
	}

	private void epitaphCard(Stage s, float lt) {
		s.sprite(art("night"), 0, 0, 0xFF4A4668);
		s.rect(0, 0, W, H, 0x70080612);
		newStar(s, 160, 14, 1, lt);
		Font f = game.font();
		String name = save.hero.name;
		s.big(name, (W - f.bigWidth(name, 2)) / 2, 28, Colors.GOLD_LIGHT);
		var lines = f.balance(epitaph(), 260);
		int y = 52;
		for (String l : lines) {
			s.text(l, (W - f.width(l)) / 2, y, Colors.TEXT);
			y += 10;
		}
		y += 8;
		StringBuilder ranks = new StringBuilder();
		for (Rank r : Rank.values()) {
			long n = save.stats.get("quests." + r.name().toLowerCase(Locale.ROOT));
			if (n > 0) {
				ranks.append(ranks.length() > 0 ? ", " : "").append(n).append(' ').append(r.label.toLowerCase(Locale.ROOT));
			}
		}
		String[] facts = {
				"Reached level " + save.hero.level,
				count("quests", " echo gathered", " echoes gathered") + (ranks.length() > 0 ? " (" + ranks + ")" : ""),
				count("bosses", " great foe calmed, ", " great foes calmed, ") + count("kills", " smaller one", " smaller ones"),
				count("patrols", " patrol walked", " patrols walked"),
				"Played for " + PauseScene.playTime(save.playSeconds)};
		for (String fact : facts) {
			for (String l : f.wrap(fact, 280)) {
				s.text(l, (W - f.width(l)) / 2, y, Colors.TEXT_DIM);
				y += 10;
			}
		}
		float a = Mth.clamp((lt - 2) / 2, 0, 1);
		String thanks = "Thank you for playing Lanternbound.";
		s.text(thanks, (W - f.width(thanks)) / 2, H - 34, Mth.withAlpha(Colors.GOLD, a));
		String by = "A SoftwareVault game";
		s.text(by, (W - f.width(by)) / 2, H - 22, Mth.withAlpha(Colors.TEXT_FAINT, a));
	}

	/** "1 echo", "2 echoes": a number from the hero's life with the word that fits it. */
	private String count(String stat, String one, String many) {
		long n = save.stats.get(stat);
		return n + (n == 1 ? one : many);
	}

	/** A 320x180 drawing surface placed and scaled inside the real canvas. */
	private final class Stage {
		final Canvas g;
		final float ox;
		final float oy;
		final float scale;

		Stage(Canvas g, float ox, float oy, float scale) {
			this.g = g;
			this.ox = ox;
			this.oy = oy;
			this.scale = scale;
		}

		void rect(float x, float y, float w, float h, int color) {
			int x0 = Math.max(0, Math.round(x));
			int y0 = Math.max(0, Math.round(y));
			int x1 = Math.min(W, Math.round(x) + Math.round(w));
			int y1 = Math.min(H, Math.round(y) + Math.round(h));
			if (x1 > x0 && y1 > y0) {
				g.rect(ox + x0 * scale, oy + y0 * scale, (x1 - x0) * scale, (y1 - y0) * scale, color);
			}
		}

		/** With its corner at (x, y). Whatever would stick out over the edge of the picture is cut off. */
		void sprite(Sprite s, float x, float y, int color) {
			int ax = Math.round(x) + s.ox();
			int ay = Math.round(y) + s.oy();
			Sprite shown = s.within(ax, ay, 0, 0, W, H);
			if (shown != null) {
				g.sprite(shown, ox + (ax - shown.ox()) * scale, oy + (ay - shown.oy()) * scale, scale, color);
			}
		}

		void hero(SaveGame.Look look, String frame, float x, float y, float age, int alpha) {
			Hero.paint(g, game, look, frame, ox + Math.round(x) * scale, oy + Math.round(y) * scale, scale, alpha, age);
		}

		/** Round light with its middle at (x, y): size 0 is as wide as a lantern's, 1 fills a corner of a room. */
		void glow(float x, float y, int size, int color) {
			Sprite glow = game.atlas().get(size == 0 ? "fx.glow_s" : "fx.glow_m");
			sprite(glow, x - glow.w() / 2f, y - glow.h() / 2f, color);
		}

		void puff(int size, float x, float y, int color) {
			Sprite p = game.atlas().get("fx.puff." + size);
			sprite(p, x - p.w() / 2f, y - p.h() / 2f, color);
		}

		void shadow(float x, float y, float much) {
			Sprite p = game.atlas().get("fx.shadow");
			sprite(p, x - p.w() / 2f, y - p.h() / 2f, Mth.withAlpha(0xFF000000, much));
		}

		void text(String text, float x, float y, int color) {
			// scaled with the stage so the whole picture keeps one pixel size
			game.font().big(g, text, ox + Math.round(x) * scale, oy + Math.round(y) * scale, scale, color, Mth.withAlpha(0xFF000000, ((color >>> 24) / 255f) * 0.6f));
		}

		void big(String text, float x, float y, int color) {
			game.font().big(g, text, ox + Math.round(x) * scale, oy + Math.round(y) * scale, 2 * scale, color, 0xFF120D1C);
		}
	}
}
