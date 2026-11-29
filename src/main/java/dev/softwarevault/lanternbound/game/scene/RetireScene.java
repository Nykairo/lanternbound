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
		this.captions = new String[] {
				"When the last lantern was lit, " + name + " walked home.",
				"On the hill above Hearthstead they built a small house, with a round door and a lantern by it.",
				partner != null ? partner + " lived just down the road, and never once knocked before coming in."
						: "Tamsin brought letters from every isle. Odile came by to argue about bread.",
				"They told the children about " + quests + " echoes from the sky, and made most of them sound easy.",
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
		game.audio().music(game.settings().music ? "ending" : null);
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
		game.audio().music(null);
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
		int scale = Math.max(1, Math.min(g.width() / W, g.height() / H));
		// everything is drawn on a 320x180 stage, then scaled up as a whole
		Stage s = new Stage(g, (g.width() - W * scale) / 2, (g.height() - H * scale) / 2, scale);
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
			game.font().draw(g, "hold " + game.input().key(Button.CONFIRM) + " to speed up", 6, g.height() - 12,
					Mth.withAlpha(Colors.TEXT_FAINT, Math.max(0, 1 - age / 4)));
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
		var lines = f.wrap(captions[line], 280);
		int y = H - 14 - lines.size() * 10;
		s.rect(0, y - 4, W, lines.size() * 10 + 8, Mth.withAlpha(0xFF000000, 0.45f * a));
		for (String l : lines) {
			s.text(l, (W - f.width(l)) / 2, y, Mth.withAlpha(0xFFF4EEDC, a));
			y += 10;
		}
	}

	// sky colours from late afternoon to deep night
	private static int skyTop(float night) {
		return Mth.lerpColor(0xFF6E8FD0, 0xFF0B0820, night);
	}

	private static int skyLow(float night) {
		return Mth.lerpColor(0xFFF3B27A, 0xFF2A1740, night);
	}

	private void sky(Stage s, float night, int groundY) {
		int bands = 10;
		for (int i = 0; i < bands; i++) {
			s.rect(0, i * groundY / bands, W, groundY / bands + 1, Mth.lerpColor(skyTop(night), skyLow(night), i / (float) (bands - 1)));
		}
		if (night > 0.35f) {
			for (int i = 0; i < 70; i++) {
				int x = (int) (Math.abs(Math.sin(i * 12.9898) * 43758.5453) % W);
				int y = (int) (Math.abs(Math.sin(i * 78.233) * 12543.123) % (groundY - 20));
				float tw = 0.5f + 0.5f * (float) Math.sin(t * (1 + i % 4) + i);
				s.rect(x, y, 1, 1, Mth.withAlpha(0xFFFFF6DE, (night - 0.35f) * 1.5f * (0.4f + tw * 0.6f)));
			}
		}
		// far hills, near hills
		for (int x = 0; x < W; x += 2) {
			int far = groundY - 18 - (int) (8 * Math.sin(x * 0.021) + 5 * Math.sin(x * 0.053 + 1));
			s.rect(x, far, 2, groundY - far, Mth.lerpColor(0xFF7C88B8, 0xFF1A1430, night));
			int near = groundY - 6 - (int) (5 * Math.sin(x * 0.035 + 2) + 3 * Math.sin(x * 0.09));
			s.rect(x, near, 2, groundY - near, Mth.lerpColor(0xFF5E8A5A, 0xFF152018, night));
		}
	}

	private void ground(Stage s, int groundY, int season, float night) {
		int[] grass = {0xFF6FA84E, 0xFF5E9A40, 0xFFB0803A, 0xFFE8EEF4};
		int base = Mth.lerpColor(grass[season], 0xFF101A14, night * 0.8f);
		s.rect(0, groundY, W, H - groundY, base);
		s.rect(0, groundY, W, 1, Mth.lerpColor(base, 0xFFFFFFFF, 0.25f));
		for (int i = 0; i < 40; i++) {
			int x = (i * 37) % W;
			int y = groundY + 3 + (i * 13) % (H - groundY - 6);
			s.rect(x, y, 2, 1, Mth.lerpColor(base, 0xFF000000, 0.18f));
		}
	}

	private void hero(Stage s, String frame, float x, float y, float age, int alpha) {
		s.hero(save.hero.look, frame, x, y, age, alpha);
	}

	private void roadHome(Stage s, float lt) {
		int gy = 130;
		sky(s, 0.15f, gy);
		ground(s, gy, 1, 0.1f);
		s.rect(0, gy + 10, W, 6, 0xFFC9A46A);
		float x = Mth.lerp(-20, 150, Math.min(1, lt / 9.5f));
		boolean walking = lt < 9.5f;
		String frame = walking ? "walkr" + ((int) (lt * 7) % 4) : "idled" + ((int) (lt * 2) % 2);
		hero(s, frame, x, gy + 14, 0, 255);
		// Pip, the little lantern spark, bobbing along
		float px = x - 14;
		float py = gy - 2 + (float) Math.sin(lt * 4) * 3;
		s.sprite(game.atlas().get("npc.pip.d0"), px - 4, py - 8, 0xFFFFFFFF);
		s.glow(px, py - 4, 10, 0x40FFE07A);
	}

	private void building(Stage s, float lt) {
		int gy = 130;
		sky(s, 0.25f, gy);
		ground(s, gy, 1, 0.2f);
		Sprite house = game.atlas().get("retire.house");
		float hx = 190;
		float rise = Mth.clamp((lt - 3) / 5f, 0, 1);
		if (lt < 3) {
			s.sprite(game.atlas().get("retire.planks"), hx + 4, gy - 10, 0xFFFFFFFF);
		} else {
			int a = Math.round(255 * rise);
			s.sprite(house, hx, gy + 4 - house.h() + (1 - Mth.easeOutBack(rise)) * 10, (a << 24) | 0xFFFFFF);
		}
		if (lt > 2 && lt < 8 && (int) (lt * 3) % 2 == 0) {
			s.rect(hx + 10 + (int) (lt * 37) % 40, gy - 4 - (int) (lt * 13) % 8, 3, 3, 0x80E8DCC8);
		}
		boolean hammering = lt < 8;
		String frame = hammering ? "atkr" + ((int) (lt * 5) % 3) : "idler" + ((int) (lt * 2) % 2);
		hero(s, frame, hx - 14, gy + 14, 0, 255);
		if (rise >= 1) {
			smoke(s, hx + 46, gy - house.h() + 8, lt);
			s.glow(hx + 18, gy - 14, 14, 0x50FFD27A);
		}
	}

	private void smoke(Stage s, float x, float y, float lt) {
		for (int i = 0; i < 6; i++) {
			float p = (lt * 0.35f + i / 6f) % 1;
			s.rect(x + (float) Math.sin(p * 6 + i) * 3 * p, y - p * 26, 3, 3, Mth.withAlpha(0xFFE6E2EE, 0.5f * (1 - p)));
		}
	}

	private void seasons(Stage s, float lt) {
		int gy = 130;
		float len = length(2);
		int season = Math.min(3, (int) (lt / (len / 4)));
		float age = Mth.clamp(lt / len, 0, 1) * 0.75f;
		sky(s, 0.1f + season * 0.04f, gy);
		ground(s, gy, season, 0.05f);
		Sprite house = game.atlas().get("retire.house");
		float hx = 190;
		s.sprite(house, hx, gy + 4 - house.h(), season == 3 ? 0xFFF0F4FF : 0xFFFFFFFF);
		if (season == 3) {
			s.rect(hx + 2, gy + 4 - house.h(), house.w() - 4, 3, 0xFFF4F8FF);
		}
		smoke(s, hx + 46, gy - house.h() + 8, lt);
		// the garden grows in spring and summer, gets harvested in autumn
		Sprite crop = game.atlas().get("retire.crop" + Math.min(3, season == 3 ? 0 : season + 1));
		for (int i = 0; i < 5; i++) {
			s.sprite(crop, 92 + i * 14, gy + 2 - crop.h(), 0xFFFFFFFF);
		}
		s.sprite(game.atlas().get("retire.bench"), hx - 40, gy - 10, 0xFFFFFFFF);
		switch (season) {
			case 0 -> {
				hero(s, "idlel" + ((int) (lt * 2) % 2), 130, gy + 14, age, 255);
				petals(s, lt, 0xFFF4B8D0);
			}
			case 1 -> {
				hero(s, "sit", hx - 30, gy + 2, age, 255);
				visitor(s, save.coop != null && !save.coop.partnerName.isEmpty(), hx - 60, gy + 14, lt);
				for (int i = 0; i < 8; i++) {
					s.glow(60 + (i * 41) % 200, 90 + (float) Math.sin(lt + i) * 10, 3, 0x70FFF090);
				}
			}
			case 2 -> {
				hero(s, "walkl" + ((int) (lt * 4) % 4), 120 + (float) Math.sin(lt * 0.6f) * 12, gy + 14, age, 255);
				petals(s, lt, 0xFFD87A2A);
			}
			default -> {
				hero(s, "sit", hx - 30, gy + 2, age, 255);
				for (int i = 0; i < snowX.length; i++) {
					s.rect(snowX[i], snowY[i] * gy / H, 1, 1, 0xD0FFFFFF);
				}
			}
		}
	}

	private void visitor(Stage s, boolean partner, float x, float y, float lt) {
		if (partner) {
			s.hero(save.coop.partner.look, "idler" + ((int) (lt * 2) % 2), x, y, 0.4f, 255);
		} else {
			Sprite v = game.atlas().get("npc.tamsin.r" + ((int) (lt * 2) % 2));
			s.sprite(v, x - v.w() / 2f, y - v.h() + 2, 0xFFFFFFFF);
		}
	}

	private void petals(Stage s, float lt, int color) {
		for (int i = 0; i < 18; i++) {
			float p = (lt * 0.12f + i / 18f) % 1;
			float x = (i * 53 + lt * 14) % W;
			s.rect(x + (float) Math.sin(lt * 2 + i) * 4, p * 130, 2, 1, Mth.withAlpha(color, 0.8f));
		}
	}

	private void evening(Stage s, float lt) {
		int gy = 130;
		float night = Mth.clamp(0.45f + lt / 12f * 0.45f, 0, 0.9f);
		sky(s, night, gy);
		ground(s, gy, 1, night);
		Sprite house = game.atlas().get("retire.house");
		float hx = 190;
		s.sprite(house, hx, gy + 4 - house.h(), Mth.lerpColor(0xFFFFFFFF, 0xFF6A6080, night));
		s.glow(hx + 18, gy - 14, 16, 0x60FFD27A);
		s.sprite(game.atlas().get("retire.bench"), hx - 40, gy - 10, Mth.lerpColor(0xFFFFFFFF, 0xFF6A6080, night));
		hero(s, "sit", hx - 30, gy + 2, 1, 255);
		// lanterns rising from the town below
		Sprite lantern = game.atlas().get("title.lantern");
		for (int i = 0; i < 14; i++) {
			float p = (lt * 0.05f + i / 14f) % 1;
			float x = 20 + (i * 47) % 150 + (float) Math.sin(lt * 0.7f + i) * 5;
			float y = gy + 10 - p * 150;
			s.sprite(lantern, x, y, Mth.withAlpha(0xFFFFFFFF, Math.min(1, (1 - p) * 2)));
		}
	}

	private void night(Stage s, float lt) {
		// inside the little house
		float dim = Mth.clamp((lt - 4) / 5f, 0, 1);
		s.rect(0, 0, W, H, Mth.lerpColor(0xFF3A2A3A, 0xFF120C18, dim));
		s.rect(0, 120, W, 60, Mth.lerpColor(0xFF5A3E2E, 0xFF1C140E, dim));
		Sprite window = game.atlas().get("retire.window");
		s.sprite(window, 200, 36, 0xFFFFFFFF);
		Sprite bed = game.atlas().get("retire.bed");
		s.sprite(bed, 92, 124 - bed.h(), Mth.lerpColor(0xFFFFFFFF, 0xFF8070A0, dim));
		hero(s, "sleep", 92 + bed.w() / 2f, 124 - bed.h() + 16, 1, 255);
		Sprite lamp = game.atlas().get("retire.lantern");
		float flicker = 0.85f + 0.15f * (float) Math.sin(lt * 9) * (float) Math.sin(lt * 5.3f);
		float light = (1 - dim) * flicker;
		s.glow(80, 98, 40 * light + 4, Mth.withAlpha(0xFFFFC870, 0.35f * light));
		s.sprite(lamp, 74, 92, 0xFFFFFFFF);
		if (light > 0.05f) {
			s.rect(79, 96, 2, 3, Mth.withAlpha(0xFFFFE07A, light));
		}
		// after the lamp goes out, a little light leaves through the window
		float rise = Mth.clamp((lt - 9.5f) / 5f, 0, 1);
		if (rise > 0 && rise < 1) {
			float x = Mth.lerp(110, 216, rise);
			float y = Mth.lerp(100, 40, Mth.easeOutCubic(rise));
			s.glow(x, y, 7, 0x80FFF0B0);
			s.rect(x - 1, y - 1, 2, 2, 0xFFFFF6DE);
		}
	}

	private void star(Stage s, float lt) {
		int gy = 140;
		sky(s, 1, gy);
		ground(s, gy, 3, 1);
		Sprite house = game.atlas().get("retire.house");
		s.sprite(house, 190, gy + 4 - house.h(), 0xFF4A4060);
		float rise = Mth.clamp(lt / 6f, 0, 1);
		float x = Mth.lerp(214, 160, rise);
		float y = Mth.lerp(gy - 40, 30, Mth.easeOutCubic(rise));
		float pulse = 0.6f + 0.4f * (float) Math.sin(lt * 2);
		s.glow(x, y, 6 + pulse * 4, Mth.withAlpha(0xFFFFE0A0, 0.4f * pulse));
		s.rect(x - 1, y - 1, 3, 3, 0xFFFFF6DE);
		if (rise >= 1) {
			s.rect(x - 4, y, 9, 1, Mth.withAlpha(0xFFFFF6DE, 0.6f * pulse));
			s.rect(x, y - 4, 1, 9, Mth.withAlpha(0xFFFFF6DE, 0.6f * pulse));
		}
	}

	private void epitaphCard(Stage s, float lt) {
		s.rect(0, 0, W, H, 0xFF0B0814);
		Font f = game.font();
		String name = save.hero.name;
		s.big(name, (W - f.bigWidth(name, 2)) / 2, 22, Colors.GOLD_LIGHT);
		var lines = f.wrap(epitaph(), 260);
		int y = 48;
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
				save.stats.get("quests") + " echoes gathered" + (ranks.length() > 0 ? " (" + ranks + ")" : ""),
				save.stats.get("bosses") + " great foes calmed, " + save.stats.get("kills") + " smaller ones",
				save.stats.get("patrols") + " patrols walked",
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

	/** A 320x180 drawing surface placed and scaled inside the real canvas. */
	private final class Stage {
		final Canvas g;
		final int ox;
		final int oy;
		final int scale;

		Stage(Canvas g, int ox, int oy, int scale) {
			this.g = g;
			this.ox = ox;
			this.oy = oy;
			this.scale = scale;
		}

		void rect(float x, float y, float w, float h, int color) {
			g.rect(ox + Math.round(x) * scale, oy + Math.round(y) * scale, Math.round(w) * scale, Math.round(h) * scale, color);
		}

		void sprite(Sprite s, float x, float y, int color) {
			g.sprite(s, ox + Math.round(x) * scale, oy + Math.round(y) * scale, scale, color);
		}

		void hero(SaveGame.Look look, String frame, float x, float y, float age, int alpha) {
			Hero.paint(g, game, look, frame, ox + Math.round(x) * scale, oy + Math.round(y) * scale, scale, alpha, age);
		}

		void glow(float x, float y, float r, int color) {
			for (int i = 3; i >= 1; i--) {
				float rr = r * i / 3f;
				rect(x - rr, y - rr * 0.8f, rr * 2, rr * 1.6f, Mth.withAlpha(color, ((color >>> 24) / 255f) * (0.5f / i)));
			}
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
