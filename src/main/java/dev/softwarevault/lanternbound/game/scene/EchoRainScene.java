package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.coop.PartnerCard;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.Rank;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * Quests finished in SkyBlock arrive here as falling echoes. Everything is granted the
 * moment the scene opens (so nothing is lost if the game closes); the show just plays it back.
 */
public final class EchoRainScene extends Scene {
	private static final float GAP = 0.85f;
	private static final float FALL = 1.1f;

	private final List<SaveGame.Reward> rewards;
	private final int[] levelAfter;
	private final float[] fracAfter;
	private final int startLevel;
	private final float startFrac;
	private final float[] startX;
	private final long totalExp;
	private final long totalGlimmers;
	private final List<String> items = new ArrayList<>();
	private float clock;
	private int landed;
	private float speed = 1;
	private float flash;
	private String levelText = "";
	private float levelTime;
	private boolean finished;

	public EchoRainScene(Game game) {
		super(game);
		SaveGame s = game.save();
		startLevel = s.hero.level;
		startFrac = frac(s.hero.level, s.hero.exp);
		rewards = game.collectEchoes();
		levelAfter = new int[rewards.size()];
		fracAfter = new float[rewards.size()];
		startX = new float[rewards.size()];
		int lvl = s.hero.level;
		long exp = s.hero.exp;
		long sumExp = 0;
		long sumGlim = 0;
		for (int i = 0; i < rewards.size(); i++) {
			SaveGame.Reward r = rewards.get(i);
			sumExp += r.exp;
			sumGlim += r.glimmers;
			exp += r.exp;
			while (lvl < HeroStats.MAX_LEVEL && exp >= HeroStats.expToNext(lvl)) {
				exp -= HeroStats.expToNext(lvl);
				lvl++;
			}
			levelAfter[i] = lvl;
			fracAfter[i] = frac(lvl, exp);
			startX[i] = game.rng.range(0.15f, 0.85f);
			for (Map.Entry<String, Integer> e : r.items.entrySet()) {
				items.add(e.getValue() + "x " + (Items.exists(e.getKey()) ? Items.get(e.getKey()).name() : e.getKey()));
			}
		}
		totalExp = sumExp;
		totalGlimmers = sumGlim;
		game.giveExp(totalExp);
		PartnerCard.keepUp(s);
		game.core.saveActive(false);
	}

	private static float frac(int level, long exp) {
		return level >= HeroStats.MAX_LEVEL ? 1f : exp / (float) HeroStats.expToNext(level);
	}

	@Override
	public void enter() {
		game.audio().play("echo_rain", 0.7f, 1f);
		if (rewards.isEmpty()) {
			close();
		}
	}

	private float arrival(int i) {
		return 0.6f + i * GAP + FALL;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		clock += dt * speed;
		flash = Math.max(0, flash - dt * 2);
		levelTime -= dt;
		while (landed < rewards.size() && clock >= arrival(landed)) {
			land(landed);
			landed++;
		}
		finished = landed >= rewards.size() && clock > arrival(rewards.size() - 1) + 0.6f;
		Input in = game.input();
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.pressed(Button.BACK) || in.clicked()) {
			if (finished) {
				game.audio().play("select", 0.5f, 1f);
				close();
				WorldScene w = game.world();
				if (w != null) {
					w.refreshNpcs();
					if (w.level() != null && w.level().hero != null) {
						w.level().hero.refresh();
					}
					thanks(w);
				}
			} else if (speed < 4) {
				speed = 4;
			} else {
				clock = arrival(rewards.size() - 1) + 1;
			}
		}
	}

	/** The people whose requests these were get a word in, a line each, like a short conversation. */
	private void thanks(WorldScene w) {
		List<String> lines = new ArrayList<>();
		lines.add("=== thanks");
		java.util.Set<String> said = new java.util.HashSet<>();
		for (SaveGame.Reward r : rewards) {
			QuestDef def = game.core.quests.get(r.quest);
			if (def == null || def.thanks.isEmpty() || def.giver.isEmpty() || !said.add(def.giver) || lines.size() > 4) {
				continue;
			}
			String who = Npcs.exists(def.giver) ? def.giver : "~";
			lines.add(who + (who.equals("~") ? "" : "(happy)") + ": " + def.thanks);
		}
		if (lines.size() > 1) {
			Script script = new Script();
			script.parse("thanks", lines);
			game.push(new DialogScene(game, w, new ScriptRunner(script, w.story(), "thanks")));
		}
	}

	private void land(int i) {
		SaveGame.Reward r = rewards.get(i);
		Rank rank = Rank.values()[Math.max(0, Math.min(Rank.values().length - 1, r.rank))];
		flash = rank.ordinal() >= 3 ? 1 : 0.6f;
		game.audio().play(rank.ordinal() >= 3 ? "echo_land_big" : "echo_land", 0.7f, game.rng.range(0.95f, 1.05f));
		int before = i == 0 ? startLevel : levelAfter[i - 1];
		if (levelAfter[i] > before) {
			levelText = "Level " + levelAfter[i] + "!";
			for (int k = 0; k < 4; k++) {
				if (!HeroStats.hasSkill(before, k) && HeroStats.hasSkill(levelAfter[i], k)) {
					levelText += "  New skill: " + Hero.SKILL_NAMES[k];
				}
			}
			levelTime = 2.6f;
			game.audio().play("level_up", 0.8f, 1f);
		}
	}

	// --- drawing --------------------------------------------------------------------

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		Ui ui = game.ui();
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, Math.min(0.78f, age * 1.5f)));
		float hx = g.width() / 2f;
		float hy = g.height() * 0.62f;
		WorldScene w = game.world();
		if (w != null && w.level() != null && w.level().hero != null) {
			Level level = w.level();
			hx = level.screenX(level.hero.x, alpha);
			hy = level.screenY(level.hero.y - 10, alpha);
		}
		if (flash > 0) {
			game.ui().fade(g, 0);
			int r = Math.round(30 + (1 - flash) * 40);
			for (int k = 0; k < 3; k++) {
				g.frame(hx - r - k * 6, hy - r * 0.7f - k * 4, (r + k * 6) * 2, (r * 0.7f + k * 4) * 2, Mth.withAlpha(Colors.GOLD_LIGHT, flash * (0.6f - k * 0.18f)));
			}
		}
		Sprite orb = game.atlas().get("fx.echo_orb");
		for (int i = landed; i < rewards.size(); i++) {
			float t = (clock - 0.6f - i * GAP) / FALL;
			if (t < 0 || t > 1) {
				continue;
			}
			float e = t * t;
			float sx = Mth.lerp(startX[i] * g.width(), hx, e);
			float sy = Mth.lerp(-12, hy, e);
			Rank rank = Rank.values()[Math.max(0, Math.min(4, rewards.get(i).rank))];
			for (int k = 1; k <= 5; k++) {
				float tt = Math.max(0, t - k * 0.035f);
				float ee = tt * tt;
				float px = Mth.lerp(startX[i] * g.width(), hx, ee);
				float py = Mth.lerp(-12, hy, ee);
				g.rect(Math.round(px), Math.round(py), 2, 2, Mth.withAlpha(rank.color, 0.5f - k * 0.08f));
			}
			g.sprite(orb, Math.round(sx - orb.w() / 2f), Math.round(sy - orb.h() / 2f), 1, Canvas.WHITE);
		}

		String head = rewards.size() == 1 ? "An echo from the sky" : rewards.size() + " echoes from the sky";
		f.big(g, head, g.width() / 2f - f.bigWidth(head, 2) / 2f, 12, 2, Colors.GOLD_LIGHT, 0xFF120D1C);

		int listX = 10;
		int listY = 44;
		for (int i = 0; i < landed && i < 9; i++) {
			int idx = landed - 1 - i;
			SaveGame.Reward r = rewards.get(idx);
			Rank rank = Rank.values()[Math.max(0, Math.min(4, r.rank))];
			float in = Math.min(1, (clock - arrival(idx)) * 4);
			int a = Math.round(255 * Math.max(0.35f, in) * (i == 0 ? 1 : 0.85f));
			int x = listX - Math.round((1 - in) * 30);
			int y = listY + i * 20;
			g.rect(x, y, 150, 18, (a * 2 / 3 << 24) | 0x120D1C);
			g.rect(x, y, 2, 18, (a << 24) | (rank.color & 0xFFFFFF));
			f.draw(g, Hud.clip(f, r.title, 138), x + 6, y + 2, (a << 24) | (Colors.TEXT & 0xFFFFFF));
			f.draw(g, rank.starString() + "  +" + r.exp + " exp", x + 6, y + 10, (a << 24) | (rank.color & 0xFFFFFF));
		}

		int lvl;
		float frac;
		if (landed == 0) {
			lvl = startLevel;
			frac = startFrac;
		} else {
			lvl = levelAfter[landed - 1];
			frac = fracAfter[landed - 1];
		}
		int bw = 160;
		int bx = (g.width() - bw) / 2;
		int by = g.height() - 28;
		f.shadow(g, "Lv " + lvl, bx - 28, by - 2, Colors.GOLD_LIGHT);
		ui.bar(g, bx, by, bw, 4, frac, Colors.GOLD, 0xFF241A12);
		if (levelTime > 0) {
			float p = 0.5f + 0.5f * (float) Math.sin(game.time() * 8);
			f.centered(g, levelText, g.width() / 2f, by - 16, Mth.lerpColor(Colors.GOLD, Colors.GOLD_LIGHT, p));
		}
		if (finished) {
			int pw = 170;
			int ph = 44 + Math.min(4, items.size()) * 10;
			int px = g.width() - pw - 10;
			int py = 44;
			ui.panel(g, px, py, pw, ph, Ui.Style.GOLD);
			f.shadow(g, "+" + totalExp + " experience", px + 10, py + 8, Colors.GOLD_LIGHT);
			f.draw(g, "+" + totalGlimmers + " glimmers", px + 10, py + 20, Colors.GOLD);
			for (int i = 0; i < Math.min(4, items.size()); i++) {
				f.draw(g, "+" + items.get(i), px + 10, py + 32 + i * 10, Colors.TEXT);
			}
			String key = game.input().key(Button.CONFIRM);
			ui.hint(g, px + pw - ui.hintWidth(key, "Continue") - 6, py + ph + 4, key, "Continue");
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
