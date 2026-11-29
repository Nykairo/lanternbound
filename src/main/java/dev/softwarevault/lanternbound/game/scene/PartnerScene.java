package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.coop.PartnerCard;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/** Swapping partner cards with a friend in a co-op story. */
public final class PartnerScene extends Scene {
	private final SaveGame save;
	private final MenuList menu;
	private String note = "";
	private float noteTime;

	public PartnerScene(Game game, SaveGame save) {
		super(game);
		this.save = save;
		this.menu = new MenuList(game);
		menu.add("Copy my card", () -> {
			game.core.platform.setClipboard(PartnerCard.encode(save, game.core.quests, game.skinTones()));
			say("Copied! Send it to your friend however you like.");
		});
		menu.add("Use my friend's card", () -> {
			PartnerCard.Card card = PartnerCard.decode(game.core.platform.clipboard());
			if (card == null) {
				say("No partner card on the clipboard yet.");
				game.audio().play("deny", 0.4f, 1f);
				return;
			}
			PartnerCard.apply(card, save);
			game.core.recheck(save);
			persist();
			say(card.name() + " joins you. Their co-op progress is counted now.");
		});
		menu.add("Done", this::close);
	}

	private void persist() {
		if (game.save() == save) {
			game.core.markDirty();
			if (game.world() != null && game.world().level() != null && !game.world().inArena()) {
				game.storePosition();
				game.world().load(save.world.region, null, save.world.x, save.world.y, save.world.facing);
			}
		} else {
			game.core.store().saveAsync(save);
		}
	}

	private void say(String text) {
		note = text;
		noteTime = 3.5f;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		noteTime -= dt;
		if (game.input().pressed(Button.BACK)) {
			close();
			return;
		}
		menu.tick();
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		int w = 280;
		List<String> about = f.wrap("Swap cards whenever you like. Each card carries the hero and their progress on shared quests.", w - 20);
		int body = Math.max(menu.height(), 86);
		int h = 24 + body + 6 + about.size() * 11 + 6;
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2;
		g.rect(0, 0, g.width(), g.height(), 0x88000000);
		ui.panel(g, x, y, w, h, Ui.Style.NORMAL);
		f.shadow(g, "Partner card", x + 10, y + 8, Colors.GOLD_LIGHT);
		SaveGame.Coop c = save.coop;
		if (c != null && !c.partnerName.isEmpty()) {
			// the partner stands on the right, with who they are under their feet
			int cx = x + w - 58;
			int colW = 104;
			Hero.paint(g, game, c.partner.look, "idled" + ((int) (game.time() * 2) % 2), cx, y + 62, 2, 255, 0);
			String who = Hud.clip(f, c.partnerName + ", Lv " + c.partner.level, colW);
			f.draw(g, who, cx - f.width(who) / 2f, y + 68, Colors.TEXT);
			String kind = c.code.equals("card") ? "from a friend's card" : "your own companion";
			int ky = y + 79;
			for (String line : f.wrap(kind, colW)) {
				f.draw(g, line, cx - f.width(line) / 2f, ky, Colors.TEXT_FAINT);
				ky += 10;
			}
		}
		menu.x = x + 6;
		menu.y = y + 24;
		menu.w = 150;
		menu.render(g);
		int ty = y + 24 + body + 6;
		for (String line : about) {
			f.draw(g, line, x + 10, ty, Colors.TEXT_DIM);
			ty += 11;
		}
		if (noteTime > 0) {
			f.centered(g, note, g.width() / 2f, y + h + 6, Mth.withAlpha(Colors.GOLD_LIGHT, Math.min(1, noteTime)));
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
