package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.entity.Companion;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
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

	public Hud(Game game, WorldScene world) {
		this.game = game;
		this.world = world;
	}

	public void render(Canvas g, float alpha, float bannerTime, String title, String sub, boolean onTop) {
		Level level = world.level();
		SaveGame save = game.save();
		if (level == null || level.hero == null || save == null) {
			return;
		}
		Hero hero = level.hero;
		heroPlate(g, hero, save, 4, 4);
		Companion partner = world.partner();
		if (partner != null) {
			partnerPlate(g, partner, 4, 46);
		}
		if (!world.inArena()) {
			tracker(g, save, g.width() - 4);
		}
		if (world.inArena()) {
			combatMode(g, 4, partner != null ? 68 : 46);
		}
		if (!onTop) {
			return; // a dialog box or a popup owns the middle and the bottom of the screen
		}
		if (!world.inArena()) {
			prompt(g, level, alpha);
			hints(g);
		}
		skills(g, hero, save, 4, g.height() - 26);
		banner(g, bannerTime, title, sub);
		autoNote(g);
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
		ui.keycap(g, x + 5, y + 3, key);
		int color = Colors.TEXT_DIM;
		if (auto) {
			// a slow breathing glow, so it is plain the wanderer is acting alone
			float glow = 0.6f + 0.4f * (float) Math.sin(game.time() * 3.2f);
			color = Mth.withAlpha(Colors.GOLD_LIGHT, glow);
		}
		f.shadow(g, label, x + 5 + kw + 4, y + 4, color);
	}

	private void autoNote(Canvas g) {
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
		f.outline(g, text, g.width() / 2f - f.width(text) / 2f, 50, Mth.withAlpha(auto ? Colors.GOLD_LIGHT : Colors.TEXT, a),
				Mth.withAlpha(0xFF120D1C, a));
	}

	// --- hero ---------------------------------------------------------------------------

	private void heroPlate(Canvas g, Hero hero, SaveGame save, int x, int y) {
		Ui ui = game.ui();
		Font f = game.font();
		int w = 118;
		ui.panel(g, x, y, w, 40, Ui.Style.DARK);
		f.shadow(g, save.hero.name, x + 6, y + 4, Colors.TEXT);
		String lv = "Lv " + save.hero.level;
		f.shadow(g, lv, x + w - 6 - f.width(lv), y + 4, Colors.GOLD_LIGHT);

		float hpFrac = hero.maxHp <= 0 ? 0 : hero.hp / (float) hero.maxHp;
		if (hpShown < 0) {
			hpShown = hpLag = hpFrac;
		}
		// the white "lag" part of the bar drains a moment after a hit
		hpShown = hpFrac;
		hpLag = hpLag > hpFrac ? Math.max(hpFrac, hpLag - 0.012f) : hpFrac;
		int barX = x + 15;
		int barW = 62;
		ui.icon(g, "heart", x + 5, y + 14);
		ui.bar(g, barX, y + 16, barW, 4, hpLag, 0xFFFFF1E0, 0xFF2A1426);
		if (hpShown > 0) {
			int fw = Math.round(barW * hpShown);
			int col = hpShown < 0.3f && (game.time() * 3 % 1) < 0.5f ? 0xFFFF7A7A : Colors.RED;
			g.rect(barX, y + 16, fw, 4, col);
			g.rect(barX, y + 16, fw, 1, Mth.lerpColor(col, 0xFFFFFFFF, 0.35f));
		}
		f.draw(g, hero.hp + "/" + hero.maxHp, barX + barW + 4, y + 14, Colors.TEXT_DIM);

		float sp = hero.stats.maxSpark <= 0 ? 0 : hero.spark / hero.stats.maxSpark;
		ui.icon(g, "spark", x + 5, y + 23);
		ui.bar(g, barX, y + 25, barW, 3, sp, Colors.TEAL, 0xFF14202A);
		f.draw(g, Math.round(hero.spark) + "", barX + barW + 4, y + 23, Colors.TEXT_FAINT);

		float expFrac = save.hero.level >= HeroStats.MAX_LEVEL ? 1f
				: save.hero.exp / (float) HeroStats.expToNext(save.hero.level);
		if (expShown < 0 || expShown > expFrac) {
			expShown = expFrac;
		}
		expShown = Mth.approach(expShown, expFrac, 0.01f);
		ui.bar(g, x + 5, y + 33, w - 10, 2, expShown, Colors.GOLD, 0xFF241A12);
	}

	private void partnerPlate(Canvas g, Companion partner, int x, int y) {
		Ui ui = game.ui();
		Font f = game.font();
		ui.panel(g, x, y, 92, 20, Ui.Style.DARK);
		f.shadow(g, partner.data.name, x + 6, y + 3, partner.down() ? Colors.TEXT_FAINT : Colors.TEXT);
		float frac = partner.maxHp <= 0 ? 0 : partner.hp / (float) partner.maxHp;
		ui.bar(g, x + 6, y + 13, 80, 3, frac, partner.down() ? 0xFF6A6A7A : Colors.GREEN, 0xFF14202A);
		if (partner.down()) {
			String t = "down";
			f.draw(g, t, x + 86 - f.width(t), y + 3, Colors.RED_LIGHT);
		}
	}

	// --- quests -------------------------------------------------------------------------

	private void tracker(Canvas g, SaveGame save, int right) {
		List<QuestState> active = save.quests.active;
		if (active.isEmpty()) {
			return;
		}
		Font f = game.font();
		int w = 126;
		int x = right - w;
		int y = 4;
		int shown = Math.min(3, active.size());
		g.rect(x, y, w, 6 + shown * 21, 0x99120D1C);
		g.rect(x, y, 2, 6 + shown * 21, Colors.GOLD_DARK);
		for (int i = 0; i < shown; i++) {
			QuestState q = active.get(i);
			QuestDef def = game.core.quests.get(q.id);
			if (def == null) {
				continue;
			}
			int qy = y + 4 + i * 21;
			String name = clip(f, def.title, w - 26);
			f.shadow(g, name, x + 6, qy, q.done ? Colors.GOLD_LIGHT : Colors.TEXT);
			f.draw(g, def.rank.starString(), x + w - 4 - f.width(def.rank.starString()), qy, def.rank.color);
			float frac = q.fraction(def);
			if (q.done) {
				float p = 0.5f + 0.5f * (float) Math.sin(game.time() * 5);
				f.draw(g, "Echo ready", x + 6, qy + 10, Mth.lerpColor(Colors.GOLD, Colors.GOLD_LIGHT, p));
			} else if (q.calibrating()) {
				f.draw(g, "Waiting for SkyBlock", x + 6, qy + 10, Colors.TEXT_FAINT);
			} else {
				game.ui().bar(g, x + 7, qy + 12, w - 44, 3, frac, def.rank.color, 0xFF1A1426);
				String pct = Math.round(frac * 100) + "%";
				f.draw(g, pct, x + w - 6 - f.width(pct), qy + 9, Colors.TEXT_DIM);
			}
		}
		if (active.size() > shown) {
			String more = "+" + (active.size() - shown) + " more";
			f.draw(g, more, right - 4 - f.width(more), y + 7 + shown * 21, Colors.TEXT_FAINT);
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
			g.rect(sx, y, 20, 20, 0xFF120D1C);
			g.rect(sx + 1, y + 1, 18, 18, known ? 0xFF2E2347 : 0xFF1A1426);
			if (!known) {
				// the lock, and under it the level that opens it
				ui.icon(g, "lock", sx + 6, y + 2);
				String need = "" + HeroStats.skillLevel(i);
				f.draw(g, need, sx + 10 - f.width(need) / 2f, y + 12, Colors.TEXT_FAINT);
				continue;
			}
			g.sprite(game.atlas().get("skill." + i), sx + 2, y + 2, 1, hero.spark >= Hero.SKILL_COST[i] ? Canvas.WHITE : 0xFF7A7090);
			float cd = hero.skillCooldown[i];
			if (cd > 0) {
				float frac = Math.min(1, cd / Hero.SKILL_COOLDOWN[i]);
				int hgt = Math.round(18 * frac);
				g.rect(sx + 1, y + 1 + (18 - hgt), 18, hgt, 0xAA07050F);
			} else if (hero.spark >= Hero.SKILL_COST[i]) {
				g.rect(sx + 1, y + 1, 18, 1, 0x66FFE07A);
			}
			ui.keycap(g, sx + 11, y - 4, game.input().key(keys[i]));
		}
		// quick item
		int qx = x + 4 * 22 + 6;
		g.rect(qx, y, 20, 20, 0xFF120D1C);
		g.rect(qx + 1, y + 1, 18, 18, 0xFF2A2238);
		String id = save.hero.quickItem;
		int n = id == null ? 0 : save.hero.count(id);
		if (n > 0) {
			ItemDef def = Items.get(id);
			g.sprite(game.atlas().get(def.icon()), qx + 2, y + 2, 1, Canvas.WHITE);
			String c = "" + n;
			f.outline(g, c, qx + 19 - f.width(c), y + 12, Colors.TEXT, 0xFF120D1C);
		}
		ui.keycap(g, qx + 11, y - 4, game.input().key(Button.ITEM));
	}

	private void hints(Canvas g) {
		Ui ui = game.ui();
		var in = game.input();
		int y = g.height() - 12;
		String[][] list = {{in.key(Button.MENU), "Menu"}, {in.key(Button.MAP), "Map"}, {in.key(Button.QUESTS), "Quests"}};
		int x = g.width() - 4;
		for (int i = list.length - 1; i >= 0; i--) {
			x -= ui.hintWidth(list[i][0], list[i][1]);
			ui.hint(g, x, y, list[i][0], list[i][1]);
			x -= 8;
		}
	}

	// --- prompts and banners --------------------------------------------------------------

	private void prompt(Canvas g, Level level, float alpha) {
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
			wx = s.x();
			wy = s.y() - 26;
			label = switch (s.type()) {
				case "sign" -> "Read";
				case "chest", "lucky" -> "Open";
				case "board" -> "Quest board";
				case "patrol" -> "Patrols";
				case "lamp" -> Lamps.kind(s.data().split(" ")[0]).prompt();
				case "use" -> s.data().split(" ")[1].replace('_', ' ');
				default -> "Look";
			};
		} else {
			return;
		}
		Ui ui = game.ui();
		String key = game.input().key(Button.INTERACT);
		int w = ui.hintWidth(key, label);
		float sx = Math.round(level.screenX(wx, alpha) - w / 2f);
		float sy = Math.round(level.screenY(wy, alpha) + (float) Math.sin(game.time() * 4) * 1.2f);
		g.rect(sx - 3, sy - 2, w + 6, 13, 0xB0120D1C);
		ui.hint(g, sx, sy, key, label);
	}

	private void banner(Canvas g, float time, String title, String sub) {
		if (time <= 0 || title == null || title.isEmpty()) {
			return;
		}
		float shown = 3.2f - time;
		float a = Math.min(1f, Math.min(shown / 0.45f, time / 0.8f));
		if (a <= 0) {
			return;
		}
		Font f = game.font();
		int cx = g.width() / 2;
		int y = 30 - Math.round((1 - Mth.easeOutCubic(Math.min(1, shown / 0.45f))) * 6);
		// the hero's plate sits on the left and the quest list on the right: on a small window a
		// long name like "The Midnight Market" would run into them, so it comes down to plain size
		int room = 2 * (cx - 128);
		int scale = f.bigWidth(title, 2) <= room ? 2 : 1;
		int tw = f.bigWidth(title, scale);
		int under = scale == 2 ? 19 : 11;
		int lineW = Math.max(tw, f.width(sub)) + 24;
		g.rect(cx - lineW / 2f, y + under, lineW, 1, Mth.withAlpha(Colors.GOLD, a * 0.8f));
		f.big(g, title, cx - tw / 2f, y, scale, Mth.withAlpha(Colors.GOLD_LIGHT, a), Mth.withAlpha(0xFF120D1C, a));
		if (!sub.isEmpty()) {
			f.outline(g, sub, cx - f.width(sub) / 2f, y + under + 4, Mth.withAlpha(Colors.TEXT, a), Mth.withAlpha(0xFF120D1C, a));
		}
	}
}
