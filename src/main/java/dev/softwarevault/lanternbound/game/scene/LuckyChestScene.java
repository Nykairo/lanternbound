package dev.softwarevault.lanternbound.game.scene;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.Lucky;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Loot;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * Opening a lucky chest: the lid flies up, light pours out and the prizes hop out one by one.
 * Everything is handed over the moment it opens, so closing the game halfway loses nothing.
 */
public final class LuckyChestScene extends Scene {
	private static final float LID = 0.7f;
	private static final float EACH = 0.45f;

	private final WorldScene world;
	private final int tier;
	private final List<Loot.Prize> prizes;
	private int shown;
	private float clock;
	private boolean opened;

	public LuckyChestScene(Game game, WorldScene world, int tier, float x, float y) {
		super(game);
		this.world = world;
		this.tier = Math.max(1, Math.min(4, tier));
		SaveGame s = game.save();
		Set<String> owned = new HashSet<>(s.hero.bag.keySet());
		owned.add(s.hero.charm1);
		owned.add(s.hero.charm2);
		prizes = Lucky.chest(this.tier, s.hero.level, game.rng, owned);
		for (Loot.Prize p : prizes) {
			game.giveItem(p.item(), p.count());
		}
		s.stats.add("lucky.opened", 1);
		game.core.saveActive(false);
		if (world.level() != null) {
			world.level().fx.sparks(x, y - 8, 14, 0xFFFFE07A);
		}
	}

	@Override
	public void enter() {
		game.audio().play("chest", 0.6f, 1.1f);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		clock += dt;
		if (!opened && clock >= LID) {
			opened = true;
			game.audio().play(tier >= 3 ? "lucky_big" : "lucky", 0.8f, 1f);
		}
		while (opened && shown < prizes.size() && clock >= LID + 0.3f + shown * EACH) {
			Loot.Prize p = prizes.get(shown);
			boolean charm = Lucky.CHARMS.contains(p.item());
			game.audio().play(charm ? "level_up" : "pickup", charm ? 0.7f : 0.5f, 1f + shown * 0.06f);
			shown++;
		}
		Input in = game.input();
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.pressed(Button.BACK) || in.clicked()) {
			if (shown >= prizes.size()) {
				game.audio().play("select", 0.5f, 1f);
				close();
				world.placeLucky();
			} else {
				clock = LID + 0.3f + prizes.size() * EACH;
			}
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		Font f = game.font();
		float t = Math.min(1, age * 3);
		g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(0xFF07050F, 0.72f * t));
		float cx = g.width() / 2f;
		float cy = Math.min(g.height() * 0.4f, g.height() / 2f - 20);
		if (opened) {
			Sprite glow = game.atlas().get("fx.glow_l");
			float up = Math.min(1, (clock - LID) * 4);
			g.sprite(glow, cx - glow.w() / 2f, cy - 14 - glow.h() / 2f, 1, Mth.withAlpha(0xFFFFD060, 0.55f * up));
			rays(g, cx, cy - 10);
		}
		String head = Lucky.NAMES[tier] + "!";
		int scale = f.bigWidth(head, 2) <= g.width() - 20 ? 2 : 1;
		f.big(g, head, cx - f.bigWidth(head, scale) / 2f, 12, scale, Colors.GOLD_LIGHT, 0xFF2A1A08);
		Sprite chest = game.atlas().get("ui.lucky." + tier + (opened ? ".open" : ""));
		float bob = opened || game.settings().calm ? 0 : (float) Math.sin(age * 30) * Math.min(2, age * 3);
		// it jumps a little when the lid flies up
		float hop = opened && !game.settings().calm ? (float) Math.sin(Math.min(1, (clock - LID) / 0.25f) * Math.PI) * 5 : 0;
		g.draw(chest, g.snap(cx + bob), g.snap(cy + 26 - hop));

		// the prizes: each hops out of the chest and lands in the list underneath
		int rowH = 14;
		int listTop = Math.round(cy + 30);
		int listW = 200;
		int lx = Math.round(cx - listW / 2f);
		if (shown > 0) {
			g.rect(lx - 6, listTop - 4, listW + 12, prizes.size() * rowH + 8, 0xC0120D1C);
			g.frame(lx - 6, listTop - 4, listW + 12, prizes.size() * rowH + 8, Mth.withAlpha(Colors.GOLD, 0.8f));
		}
		for (int i = 0; i < shown; i++) {
			Loot.Prize p = prizes.get(i);
			float since = clock - (LID + 0.3f + i * EACH);
			float way = Math.min(1, since / 0.35f);
			float ix = Mth.lerp(cx, lx + 8, Mth.ease(way));
			float iy = Mth.lerp(cy - 14, listTop + i * rowH + 6, Mth.ease(way)) - (float) Math.sin(way * Math.PI) * 18;
			String icon = p.item().equals("glimmers") ? "ui.icon.glimmer" : "i." + p.item();
			game.ui().centered(g, icon, ix, iy, Canvas.WHITE);
			if (way >= 1) {
				boolean charm = Lucky.CHARMS.contains(p.item());
				String name = p.item().equals("glimmers") ? p.count() + " glimmers" : (p.count() > 1 ? p.count() + "x " : "") + label(p.item());
				f.shadow(g, Hud.clip(f, "+" + name, listW - 22), lx + 20, listTop + i * rowH + 2, charm ? Colors.GOLD_LIGHT : Colors.TEXT);
			}
		}
		if (shown >= prizes.size() && clock >= LID + 0.3f + (prizes.size() - 1) * EACH + 0.35f) {
			String key = game.input().key(Button.CONFIRM);
			int w = game.ui().hintWidth(key, "Continue");
			game.ui().hint(g, cx - w / 2f, Math.min(g.height() - 14, listTop + prizes.size() * rowH + 10), key, "Continue");
		}
	}

	private static String label(String item) {
		ItemDef d = Items.get(item);
		return d == null ? item : d.name();
	}

	/** Slow-turning rays of gold behind the open chest. */
	private void rays(Canvas g, float cx, float cy) {
		boolean calm = game.settings().calm;
		float spinT = calm ? 0.2f : age * 0.5f;
		int rays = 10 + tier * 2;
		for (int i = 0; i < rays; i++) {
			double a = spinT + i * Math.PI * 2 / rays;
			for (int d = 14; d < 70 + tier * 10; d += 5) {
				float fade = 1 - d / (80f + tier * 10);
				int c = Mth.withAlpha(i % 2 == 0 ? Colors.GOLD_LIGHT : Colors.GOLD, (calm ? 0.12f : 0.35f) * fade);
				g.rect(Math.round(cx + Math.cos(a) * d), Math.round(cy + Math.sin(a) * d * 0.8), 2, 2, c);
			}
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
