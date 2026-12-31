package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.entity.Companion;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Pet;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Lamps;
import dev.softwarevault.lanternbound.game.world.Level;

/** Everything drawn over the world: bars, skills, the quest tracker and prompts. */
public final class Hud {
	private final Game game;
	private final WorldScene world;
	private float hpShown = -1;
	private float hpLag = -1;
	private float expShown = -1;
	/** The game's clock when the bars were last drawn, so they drain and fill at the same pace on every screen. */
	private float barClock;

	public Hud(Game game, WorldScene world) {
		this.game = game;
		this.world = world;
	}

	/** @param aside 0 when everything is in its place, 1 when the numbers have slid off to both sides for a talk */
	void render(Canvas g, float alpha, Banner banner, boolean onTop, float aside) {
		Level level = world.level();
		SaveGame save = game.save();
		if (level == null || level.hero == null || save == null) {
			return;
		}
		Hero hero = level.hero;
		if (aside < 1) {
			float out = aside * aside * (3 - 2 * aside);
			int left = 4 - Math.round(out * 170);
			LayoutProbe.passing = out > 0;
			heroPlate(g, hero, save, left, 4);
			Companion partner = world.partner();
			if (partner != null) {
				partnerPlate(g, partner, left, 46);
			}
			if (!world.inArena()) {
				float make = Math.max(out, onTop ? room(g, banner) : 0);
				LayoutProbe.passing = make > 0;
				if (make < 1) {
					tracker(g, save, g.width() - 4 + Math.round(make * 170));
				}
				LayoutProbe.passing = out > 0;
			} else {
				combatMode(g, left, partner != null ? 68 : 46);
			}
			boosts(g, hero, left, partner != null ? world.inArena() ? 86 : 68 : world.inArena() ? 64 : 46);
			LayoutProbe.passing = false;
		}
		if (!onTop) {
			return; // a dialog box or a popup owns the middle and the bottom of the screen
		}
		if (!world.inArena()) {
			prompt(g, level, alpha, bannerBox(g, banner));
			hints(g);
		}
		skills(g, hero, save, 4, g.height() - 26);
		banner(g, level, alpha, banner);
		autoNote(g, bannerBox(g, banner));
		postcard(g);
	}

	/** The click of the shutter, then a little card sliding in to say where the picture went. */
	private void postcard(Canvas g) {
		if (world.shutter > 0) {
			float bright = game.settings().calm ? 0.12f : 0.55f;
			g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFFFFF6E0, bright * Math.min(1, world.shutter / 0.6f)));
		}
		if (world.cardTime <= 0) {
			return;
		}
		Font f = game.font();
		float in = Mth.easeOutCubic(Math.min(1, (3.4f - world.cardTime) * 4)) * Math.min(1, world.cardTime * 3);
		int w = f.width(world.cardNote) + 46;
		int x = g.width() - Math.round((w + 4) * in);
		int y = g.height() - 48;
		game.ui().panel(g, x, y, w, 26, Ui.Style.GOLD);
		g.sprite(game.atlas().get("ui.postcard"), x + 4, y + 2, 1, Canvas.WHITE);
		f.shadow(g, world.cardNote, x + 38, y + 9, Colors.TEXT);
	}

	// --- fighting by hand or by itself ---------------------------------------------------

	/** The little plate under the hero's that says who is fighting, and which key flips it. */
	private void combatMode(Canvas g, int x, int y) {
		Ui ui = game.ui();
		Font f = game.font();
		boolean auto = game.settings().autoCombat;
		String key = game.input().key(Button.AUTO);
		String label = auto ? "Auto fight" : "Manual";
		int kw = ui.keycapWidth(key);
		int w = kw + f.width(label) + 14;
		ui.panel(g, x, y, w, 15, Ui.Style.DARK);
		world.level().cover(x, y, w, 15);
		ui.keycap(g, x + 5, y + 3, key);
		int color = Colors.TEXT_DIM;
		if (auto) {
			// a slow breathing glow, so it is plain the wanderer is acting alone
			float glow = 0.82f + 0.18f * (float) Math.sin(game.time() * 3.2f);
			color = Mth.withAlpha(Colors.GOLD_LIGHT, glow);
		}
		f.shadow(g, label, x + 5 + kw + 4, y + 4, color);
	}

	private static final int[] BOOST = {Colors.RED, 0xFF7FA8E0, Colors.GREEN};

	/** What the hero drank, each with a line that shrinks as it wears off. */
	private void boosts(Canvas g, Hero hero, int x, int y) {
		for (int i = 0; i < BOOST.length; i++) {
			ItemDef drink = hero.boost(i);
			if (drink == null) {
				continue;
			}
			float left = hero.boostLeft(i);
			boolean going = left < 5 && !game.settings().calm && left * 3 % 1 < 0.4f;
			g.rect(x + 1, y + 19, 18, 4, 0xFF120D1C);
			g.sprite(game.atlas().get("ui.slot.on"), x, y, 1, Canvas.WHITE);
			game.ui().centered(g, drink.icon(), x + 10, y + 10, going ? 0x70FFFFFF : Canvas.WHITE);
			g.rect(x + 2, y + 20, Math.max(1, 16 * left / drink.seconds()), 2, BOOST[i]);
			x += 22;
		}
	}

	private void autoNote(Canvas g, int[] banner) {
		if (world.autoNote <= 0) {
			return;
		}
		Font f = game.font();
		boolean auto = game.settings().autoCombat;
		String text;
		if (world.inArena()) {
			text = auto ? "Auto fight: your wanderer fights on their own" : "Manual: you are fighting";
		} else {
			text = auto ? "Fights will play themselves" : "You will fight by hand";
		}
		float a = Math.min(1f, world.autoNote / 0.4f);
		int y = banner == null ? 50 : Math.max(50, banner[3] + 3);
		f.outline(g, text, g.width() / 2f - f.width(text) / 2f, y, Mth.withAlpha(auto ? Colors.GOLD_LIGHT : Colors.TEXT, a),
				Mth.withAlpha(0xFF120D1C, a));
	}

	// --- hero ---------------------------------------------------------------------------

	private void heroPlate(Canvas g, Hero hero, SaveGame save, int x, int y) {
		Ui ui = game.ui();
		Font f = game.font();
		// the plate grows with the numbers on it, which get long later on
		String health = hero.hp + "/" + hero.maxHp;
		int w = Math.max(118, 81 + f.width(hero.maxHp + "/" + hero.maxHp) + 6);
		ui.panel(g, x, y, w, 40, Ui.Style.DARK);
		world.level().cover(x, y, w, 40);
		f.shadow(g, hero.knownName(save.hero.name), x + 6, y + 4, Colors.TEXT);
		String lv = "Lv " + save.hero.level;
		f.shadow(g, lv, x + w - 6 - f.width(lv), y + 4, Colors.GOLD_LIGHT);

		float hpFrac = hero.maxHp <= 0 ? 0 : hero.hp / (float) hero.maxHp;
		if (hpShown < 0) {
			hpShown = hpLag = hpFrac;
		}
		// the white "lag" part of the bar drains a moment after a hit
		float dt = Math.max(0, Math.min(0.1f, game.time() - barClock));
		barClock = game.time();
		hpShown = hpFrac;
		hpLag = hpLag > hpFrac ? Math.max(hpFrac, hpLag - dt * 0.72f) : hpFrac;
		int barX = x + 15;
		int barW = 62;
		ui.icon(g, "heart", x + 5, y + 14);
		ui.bar(g, barX, y + 16, barW, 4, hpLag, 0xFFFFF1E0, 0xFF2A1426);
		if (hpShown > 0) {
			int fw = Math.round(barW * hpShown);
			int col = hpShown < 0.3f && (game.settings().calm || (game.time() * 3 % 1) < 0.5f) ? 0xFFFF7A7A : Colors.RED;
			g.rect(barX, y + 16, fw, 4, col);
			g.rect(barX, y + 16, fw, 1, Mth.lerpColor(col, 0xFFFFFFFF, 0.35f));
		}
		f.draw(g, health, barX + barW + 4, y + 14, Colors.TEXT_DIM);

		float sp = hero.stats.maxSpark <= 0 ? 0 : hero.spark / hero.stats.maxSpark;
		ui.icon(g, "spark", x + 5, y + 23);
		ui.bar(g, barX, y + 25, barW, 3, sp, Colors.TEAL, 0xFF14202A);
		f.draw(g, Math.round(hero.spark) + "", barX + barW + 4, y + 23, Colors.TEXT_FAINT);

		float expFrac = save.hero.level >= HeroStats.MAX_LEVEL ? 1f
				: save.hero.exp / (float) HeroStats.expToNext(save.hero.level);
		if (expShown < 0 || expShown > expFrac) {
			expShown = expFrac;
		}
		expShown = Mth.approach(expShown, expFrac, dt * 0.6f);
		ui.bar(g, x + 5, y + 33, w - 10, 2, expShown, Colors.GOLD, 0xFF241A12);
	}

	private void partnerPlate(Canvas g, Companion partner, int x, int y) {
		Ui ui = game.ui();
		Font f = game.font();
		ui.panel(g, x, y, 92, 20, Ui.Style.DARK);
		world.level().cover(x, y, 92, 20);
		f.shadow(g, partner.data.name, x + 6, y + 3, partner.down() ? Colors.TEXT_FAINT : Colors.TEXT);
		float frac = partner.maxHp <= 0 ? 0 : partner.hp / (float) partner.maxHp;
		ui.bar(g, x + 6, y + 13, 80, 3, frac, partner.down() ? 0xFF6A6A7A : Colors.GREEN, 0xFF14202A);
		if (partner.down()) {
			String t = "down";
			f.draw(g, t, x + 86 - f.width(t), y + 3, Colors.RED_LIGHT);
		}
	}

	// --- quests -------------------------------------------------------------------------

	/** How far the list steps aside for big letters that need its place, 0 to 1. */
	private float room(Canvas g, Banner b) {
		int[] box = bannerBox(g, b);
		if (box == null || box[2] < g.width() - 4 - trackerWidth(g)) {
			return 0;
		}
		float t = Mth.clamp(Math.min(b.shown() / 0.25f, b.left() / 0.45f), 0, 1);
		return t * t * (3 - 2 * t);
	}

	private static int trackerWidth(Canvas g) {
		// a wide window has room for whole titles
		return Mth.clamp(g.width() / 3 - 4, 126, 164);
	}

	private void tracker(Canvas g, SaveGame save, int right) {
		List<QuestState> active = save.quests.shown();
		if (active.isEmpty()) {
			return;
		}
		Font f = game.font();
		int w = trackerWidth(g);
		int x = right - w;
		int y = 4;
		int shown = Math.min(3, active.size());
		// the pinned one says what there is to do
		QuestState first = active.get(0);
		QuestDef firstDef = game.core.quests.get(first.id);
		List<String> what = List.of();
		String numbers = "";
		if (first.pinned && !first.done && firstDef != null && first.target.length > 0) {
			int goal = first.nextGoal(firstDef);
			double target = first.target[goal];
			what = f.wrap(first.goals(firstDef).get(goal).brief(target < 0 ? -1 : target), w - 12);
			what = what.subList(0, Math.min(3, what.size()));
			numbers = target > 1 ? Mth.compact((long) first.total(goal)) + "/" + Mth.compact((long) target) : "";
		}
		int extra = what.size() * 10 + (what.isEmpty() ? 0 : 2);
		int h = 6 + shown * 21 + extra;
		g.rect(x, y, w, h, 0x99120D1C);
		world.level().cover(x, y, w, h + (active.size() > shown ? Font.LINE : 0));
		g.rect(x, y, 2, h, Colors.GOLD_DARK);
		if (first.pinned) {
			g.rect(x, y, 2, 23 + extra, Colors.GOLD_LIGHT);
		}
		int qy = y + 4;
		for (int i = 0; i < shown; i++) {
			QuestState q = active.get(i);
			QuestDef def = game.core.quests.get(q.id);
			if (def == null) {
				continue;
			}
			String stars = def.rank.starString();
			String name = clip(f, def.title, w - 14 - f.width(stars));
			f.shadow(g, name, x + 6, qy, q.done ? Colors.GOLD_LIGHT : Colors.TEXT);
			f.draw(g, stars, x + w - 4 - f.width(stars), qy, def.rank.color);
			if (i == 0) {
				for (String l : what) {
					qy += 10;
					f.draw(g, l, x + 6, qy, Colors.TEXT_DIM);
				}
				qy += what.isEmpty() ? 0 : 2;
			}
			float frac = q.fraction(def);
			if (q.done) {
				float p = 0.5f + 0.5f * (float) Math.sin(game.time() * 5);
				f.draw(g, "Echo ready", x + 6, qy + 10, Mth.lerpColor(Colors.GOLD, Colors.GOLD_LIGHT, p));
			} else if (q.calibrating()) {
				f.draw(g, "Waiting for SkyBlock", x + 6, qy + 10, Colors.TEXT_FAINT);
			} else {
				String pct = i == 0 && !numbers.isEmpty() ? numbers : q.percent(def) + "%";
				int room = Math.max(26, f.width(pct));
				game.ui().bar(g, x + 7, qy + 12, w - 18 - room, 3, frac, def.rank.color, 0xFF1A1426);
				f.draw(g, pct, x + w - 6 - f.width(pct), qy + 9, Colors.TEXT_DIM);
			}
			qy += 21;
		}
		if (active.size() > shown) {
			String more = "+" + (active.size() - shown) + " more";
			f.draw(g, more, right - 4 - f.width(more), y + 1 + h, Colors.TEXT_FAINT);
		}
	}

	static String clip(Font f, String text, int max) {
		if (f.width(text) <= max) {
			return text;
		}
		String t = text;
		while (t.length() > 1 && f.width(t + "...") > max) {
			t = t.substring(0, t.length() - 1);
		}
		return t.stripTrailing() + "...";
	}

	// --- skills -------------------------------------------------------------------------

	private void skills(Canvas g, Hero hero, SaveGame save, int x, int y) {
		Ui ui = game.ui();
		Font f = game.font();
		Button[] keys = {Button.SKILL1, Button.SKILL2, Button.SKILL3, Button.SKILL4};
		for (int i = 0; i < 4; i++) {
			int sx = x + i * 22;
			boolean known = HeroStats.hasSkill(save.hero.level, i);
			boolean ready = known && !hero.blank() && hero.skillCooldown[i] <= 0 && hero.spark >= Hero.SKILL_COST[i];
			g.sprite(game.atlas().get("ui.slot." + (ready ? "ready" : known ? "on" : "off")), sx, y, 1, Canvas.WHITE);
			if (!known) {
				// the lock, and under it the level that opens it
				ui.icon(g, "lock", sx + 6, y + 2);
				String need = "" + HeroStats.skillLevel(i);
				f.draw(g, need, sx + 10 - f.width(need) / 2f, y + 12, Colors.TEXT_FAINT);
				continue;
			}
			if (hero.blank()) {
				// it was on the tip of the tongue
				g.sprite(game.atlas().get("skill." + i), sx + 2, y + 2, 1, 0x50A0A0B0);
				f.outline(g, "?", sx + 8, y + 6 + (float) Math.sin(game.time() * 4 + i) * 1.4f, 0xFFECEBF2, 0xFF1A1426);
				continue;
			}
			g.sprite(game.atlas().get("skill." + i), sx + 2, y + 2, 1, hero.spark >= Hero.SKILL_COST[i] ? Canvas.WHITE : 0xFF7A7090);
			float cd = hero.skillCooldown[i];
			if (cd > 0) {
				float frac = Math.min(1, cd / Hero.SKILL_COOLDOWN[i]);
				int hgt = Math.round(16 * frac);
				g.rect(sx + 2, y + 2 + (16 - hgt), 16, hgt, 0xAA07050F);
			}
			ui.keycap(g, sx + 12, y - 6, game.input().key(keys[i]));
		}
		// quick item
		int qx = x + 4 * 22 + 6;
		g.sprite(game.atlas().get("ui.slot.bag"), qx, y, 1, Canvas.WHITE);
		String id = save.hero.quickItem;
		int n = id == null ? 0 : save.hero.count(id);
		if (n > 0) {
			ItemDef def = Items.get(id);
			g.sprite(game.atlas().get(def.icon()), qx + 2, y + 2, 1, Canvas.WHITE);
			String c = "" + n;
			f.outline(g, c, qx + 19 - f.width(c), y + 12, Colors.TEXT, 0xFF120D1C);
		}
		ui.keycap(g, qx + 12, y - 6, game.input().key(Button.ITEM));
	}

	private void hints(Canvas g) {
		Ui ui = game.ui();
		var in = game.input();
		int y = g.height() - 12;
		String[][] list = {{in.key(Button.MENU), "Menu"}, {in.key(Button.MAP), "Map"}, {in.key(Button.QUESTS), "Quests"},
				{in.key(Button.PHOTO), "Postcard"}};
		int x = g.width() - 4;
		for (int i = list.length - 1; i >= 0; i--) {
			x -= ui.hintWidth(list[i][0], list[i][1]);
			ui.hint(g, x, y, list[i][0], list[i][1]);
			x -= 8;
		}
	}

	// --- prompts and banners --------------------------------------------------------------

	private void prompt(Canvas g, Level level, float alpha, int[] banner) {
		Object focus = world.focus();
		if (focus == null) {
			return;
		}
		float wx;
		float wy;
		String label;
		if (focus instanceof Npc n) {
			wx = n.lerpX(alpha);
			wy = n.lerpY(alpha) - 30;
			label = "Talk";
		} else if (focus instanceof WorldScene.Spot s) {
			wx = s.x() + Sideshow.promptSide(s);
			wy = s.y() - Sideshow.promptHeight(s);
			String extra = Sideshow.label(s);
			label = extra != null ? extra : switch (s.type()) {
				case "sign" -> "Read";
				case "chest", "lucky" -> "Open";
				case "board" -> "Quest board";
				case "patrol" -> "Patrols";
				case "lamp" -> Lamps.kind(s.data().split(" ")[0]).prompt();
				case "use" -> s.data().split(" ")[1].replace('_', ' ');
				default -> "Look";
			};
		} else if (focus instanceof Pet p) {
			wx = p.lerpX(alpha);
			wy = p.lerpY(alpha) - 38;
			label = "Pat";
		} else {
			return;
		}
		Ui ui = game.ui();
		String key = game.input().key(Button.INTERACT);
		int w = ui.hintWidth(key, label);
		float sx = g.snap(level.screenX(wx, alpha) - w / 2f);
		float sy = g.snap(level.screenY(wy, alpha) + (float) Math.sin(game.time() * 4) * 1.2f);
		if (banner != null && sx - 3 < banner[2] && sx + w + 3 > banner[0] && sy - 2 < banner[3] && sy + 11 > banner[1]) {
			// a place's name is in the way up there, so the prompt waits at the hero's feet
			sy = Math.max(banner[3] + 3, g.snap(level.screenY(level.hero.lerpY(alpha), alpha)) + 6);
		}
		level.cover(sx - 3, sy - 2, w + 6, 13);
		g.rect(sx - 3, sy - 2, w + 6, 13, 0xB0120D1C);
		ui.hint(g, sx, sy, key, label);
	}

	/** Where the banner is on the screen right now: left, top, right, bottom. Null while there is none up there. */
	private int[] bannerBox(Canvas g, Banner b) {
		if (!b.up() || !b.onTop()) {
			return null;
		}
		Font f = game.font();
		int cx = g.width() / 2;
		int scale = bannerScale(f, b, g.width());
		int wide = f.bigWidth(b.title, scale);
		int bottom = 30 + (scale == 2 ? 19 : 11) + 2;
		for (String l : bannerLines(f, b, g.width())) {
			wide = Math.max(wide, f.width(l));
			bottom += Font.LINE;
		}
		int half = wide / 2 + 12;
		return new int[] {cx - half, 24, cx + half, bottom};
	}

	/**
	 * The hero's plate sits on the left and the quest list on the right: on a small window a long
	 * name like "The Midnight Market" would run into them, so it comes down to plain size.
	 */
	private static int bannerScale(Font f, Banner b, int viewW) {
		return f.bigWidth(b.title, 2) <= (b.whose != null ? viewW - 28 : viewW - 256) ? 2 : 1;
	}

	/** A long second line is broken in two rather than run off the sides, or in a fight under what hangs below the hero's plate. */
	private List<String> bannerLines(Font f, Banner b, int viewW) {
		int most = Math.min(380, viewW - 28);
		if (b.whose == null && (world.inArena() || world.partner() != null)) {
			most = Math.min(most, viewW - 2 * (world.partner() != null ? 102 : 82));
		}
		return b.sub.isEmpty() ? List.of() : f.balance(b.sub, most);
	}

	private void banner(Canvas g, Level level, float alpha, Banner b) {
		float a = b.alpha();
		if (!b.up() || a <= 0) {
			return;
		}
		Font f = game.font();
		int cx = g.width() / 2;
		int scale = bannerScale(f, b, g.width());
		int tw = f.bigWidth(b.title, scale);
		int under = scale == 2 ? 19 : 11;
		List<String> lines = bannerLines(f, b, g.width());
		int subW = 0;
		for (String l : lines) {
			subW = Math.max(subW, f.width(l));
		}
		int lineW = Math.max(tw, subW) + 24;
		if (b.unplaced()) {
			int high = under + 4 + lines.size() * Font.LINE;
			float feet = level.screenY(level.hero.y, alpha);
			if (b.whose != null) {
				b.between(level.screenY(b.whose.y, alpha), feet - 26, high, g.height());
			} else {
				b.clearOf(feet - 30, feet, Math.abs(level.screenX(level.hero.x, alpha) - cx) > lineW / 2f + 10, high, g.height());
			}
		}
		int y = b.y();
		level.cover(cx - lineW / 2f, y, lineW, under + 6 + lines.size() * Font.LINE);
		g.rect(cx - lineW / 2f, y + under, lineW, 1, Mth.withAlpha(Colors.GOLD, a * 0.8f));
		f.big(g, b.title, cx - tw / 2f, y, scale, Mth.withAlpha(Colors.GOLD_LIGHT, a), Mth.withAlpha(0xFF120D1C, a));
		int ly = y + under + 4;
		for (String l : lines) {
			f.outline(g, l, cx - f.width(l) / 2f, ly, Mth.withAlpha(Colors.TEXT, a), Mth.withAlpha(0xFF120D1C, a));
			ly += Font.LINE;
		}
	}
}
