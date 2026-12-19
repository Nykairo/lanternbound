package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Shops;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/** Buying and selling. Selling gives back half of what a thing is worth. */
public final class ShopScene extends Scene {
	private final Shops.Shop shop;
	private boolean selling;
	private int index;
	private String message = "";
	private float messageTime;

	public ShopScene(Game game, String shopId) {
		super(game);
		this.shop = Shops.get(shopId);
	}

	@Override
	public void enter() {
		game.audio().play("shop_bell", 0.5f, 1f);
	}

	private List<String> list() {
		if (!selling) {
			return shop.stock();
		}
		List<String> out = new ArrayList<>();
		for (Map.Entry<String, Integer> e : game.save().hero.bag.entrySet()) {
			ItemDef d = Items.get(e.getKey());
			if (d != null && e.getValue() > 0 && d.type() != ItemDef.Type.KEY && d.sellPrice() > 0) {
				out.add(d.id());
			}
		}
		out.sort(Comparator.comparing(id -> Items.get(id).name()));
		return out;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		messageTime -= dt;
		Input in = game.input();
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		if (in.repeat(Button.LEFT) || in.repeat(Button.RIGHT) || in.pressed(Button.MENU)) {
			selling = !selling;
			index = 0;
			game.audio().play("tab", 0.4f, 1f);
		}
		List<String> items = list();
		if (items.isEmpty()) {
			return;
		}
		if (in.repeat(Button.UP)) {
			index = (index + items.size() - 1) % items.size();
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.DOWN)) {
			index = (index + 1) % items.size();
			game.audio().play("tick", 0.3f, 1.1f);
		}
		int[] r = rect();
		boolean hit = false;
		for (int i = 0; i < Math.min(items.size(), rows()); i++) {
			if (in.hover(r[0] + 8, r[1] + 40 + i * 13, 170, 13)) {
				index = top(items.size()) + i;
				hit = true;
			}
		}
		index = Math.min(index, items.size() - 1);
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked() && hit) {
			trade(items.get(index));
		}
	}

	private int rows() {
		return Math.max(4, (rect()[3] - 60) / 13);
	}

	private int top(int count) {
		return Math.max(0, Math.min(index - rows() + 1, count - rows()));
	}

	private void trade(String id) {
		SaveGame.Hero h = game.save().hero;
		ItemDef d = Items.get(id);
		if (selling) {
			h.give(id, -1);
			h.glimmers += d.sellPrice();
			game.audio().play("coin", 0.5f, 1.05f);
			say("Sold " + d.name() + " for " + d.sellPrice() + ".");
		} else {
			int price = price(d);
			if (h.glimmers < price) {
				say("Not enough glimmers.");
				game.audio().play("deny", 0.4f, 1f);
				return;
			}
			h.glimmers -= price;
			h.give(id, 1);
			game.audio().play("buy", 0.6f, 1f);
			say("Bought " + d.name() + ".");
		}
		game.core.markDirty();
	}

	private void say(String text) {
		message = text;
		messageTime = 2f;
	}

	/** What it costs today: the mayor up in the sky has a say in that. */
	private int price(ItemDef d) {
		return Mayors.price(game.core.perk(), d.price());
	}

	private int[] rect() {
		int w = Math.min(340, game.viewWidth() - 12);
		int h = Math.min(200, game.viewHeight() - 12);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		int[] r = rect();
		SaveGame.Hero h = game.save().hero;
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		f.shadow(g, shop.name(), r[0] + 10, r[1] + 8, Colors.GOLD_LIGHT);
		String money = h.glimmers + " glimmers";
		f.draw(g, money, r[0] + r[2] - 10 - f.width(money), r[1] + 8, Colors.GOLD);
		ui.button(g, r[0] + 8, r[1] + 21, 60, 14, "Buy", !selling, true);
		ui.button(g, r[0] + 72, r[1] + 21, 60, 14, "Sell", selling, true);
		Mayors.Perk perk = game.core.perk();
		if (!selling && (perk == Mayors.Perk.SHOPS || perk == Mayors.Perk.DERPY)) {
			String note = perk == Mayors.Perk.SHOPS ? "A fifth off, by order of the mayor" : "Prices doubled, by order of the mayor";
			f.draw(g, Hud.clip(f, note, r[2] - 150), r[0] + 140, r[1] + 24, perk == Mayors.Perk.SHOPS ? Colors.GREEN_LIGHT : Colors.RED_LIGHT);
		}
		List<String> items = list();
		if (items.isEmpty()) {
			f.draw(g, selling ? "Nothing to sell." : "Sold out.", r[0] + 14, r[1] + 44, Colors.TEXT_FAINT);
		}
		int first = top(items.size());
		for (int i = 0; i < Math.min(items.size() - first, rows()); i++) {
			String id = items.get(first + i);
			ItemDef d = Items.get(id);
			int y = r[1] + 40 + i * 13;
			boolean sel = first + i == index;
			if (sel) {
				g.rect(r[0] + 8, y, 172, 12, 0x40F6B93B);
			}
			g.sprite(game.atlas().get(d.icon()), r[0] + 10, y - 2, 1, Canvas.WHITE);
			int price = selling ? d.sellPrice() : price(d);
			boolean afford = selling || h.glimmers >= price;
			f.shadow(g, Hud.clip(f, d.name(), 110), r[0] + 28, y + 2, sel ? Colors.GOLD_LIGHT : afford ? Colors.TEXT : Colors.TEXT_FAINT);
			String p = "" + price;
			f.draw(g, p, r[0] + 176 - f.width(p), y + 2, afford ? Colors.GOLD : Colors.RED_LIGHT);
		}
		if (!items.isEmpty()) {
			ItemDef d = Items.get(items.get(index));
			int dx = r[0] + 192;
			int dy = r[1] + 42;
			int dw = r[0] + r[2] - dx - 10;
			g.sprite(game.atlas().get(d.icon()), dx, dy, 2, Canvas.WHITE);
			f.shadow(g, Hud.clip(f, d.name(), dw - 38), dx + 38, dy + 2, Colors.GOLD_LIGHT);
			f.draw(g, "You have " + h.count(d.id()), dx + 38, dy + 13, Colors.TEXT_FAINT);
			int ly = dy + 40;
			for (String l : f.wrap(d.desc(), dw)) {
				f.draw(g, l, dx, ly, Colors.TEXT_DIM);
				ly += 10;
			}
			if (d.equippable() && d.level() > h.level) {
				f.draw(g, "Needs level " + d.level(), dx, ly + 4, Colors.ORANGE);
			}
		}
		if (messageTime > 0) {
			f.centered(g, message, g.width() / 2f, r[1] + r[3] - 14, Mth.withAlpha(Colors.GOLD_LIGHT, Math.min(1, messageTime)));
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
