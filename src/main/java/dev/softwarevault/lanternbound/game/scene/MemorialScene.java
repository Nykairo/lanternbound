package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/** A retired story: a stone on the hill, and the option to watch their later life again. */
public final class MemorialScene extends Scene {
	private final SaveGame save;
	private final MenuList menu;
	private final float[] lx = new float[10];
	private final float[] ly = new float[10];
	private final float[] ls = new float[10];

	public MemorialScene(Game game, SaveGame save, Runnable onChange) {
		super(game);
		this.save = save;
		this.menu = new MenuList(game);
		menu.add("Watch their story again", () -> game.push(new RetireScene(game, save, true)));
		menu.add("Let them rest (delete)", () -> game.push(new ConfirmScene(game,
				"Remove " + save.hero.name + "'s memorial and free the slot?", "Remove", "Keep", () -> {
					game.deleteSlot(save.slot);
					close();
					onChange.run();
				})));
		menu.add("Back", this::close);
		for (int i = 0; i < lx.length; i++) {
			lx[i] = TitleScene.beside(game.rng);
			ly[i] = game.rng.range(0f, 1.2f);
			ls[i] = game.rng.range(0.5f, 1f);
		}
	}

	@Override
	public boolean opaque() {
		return true;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		for (int i = 0; i < lx.length; i++) {
			ly[i] -= dt * 0.015f * ls[i];
			if (ly[i] < -0.1f) {
				ly[i] = 1.1f;
			}
		}
		if (game.input().pressed(Button.BACK)) {
			close();
			return;
		}
		menu.tick();
	}

	@Override
	public void render(Canvas g, float alpha) {
		TitleScene.drawSky(g, game, game.time(), lx, ly, ls);
		Font f = game.font();
		int cx = g.width() / 2;
		int sy = g.height() / 2 - 10;
		f.big(g, save.hero.name, cx - f.bigWidth(save.hero.name, 2) / 2f, 14, 2, Colors.GOLD_LIGHT, 0xFF120D1C);
		String ep = save.epitaph == null || save.epitaph.isEmpty() ? "Lamplighter of Hearthstead." : save.epitaph;
		int y = 36;
		for (String l : f.balance(ep, 260)) {
			f.shadow(g, l, cx - f.width(l) / 2f, y, Colors.TEXT);
			y += 10;
		}
		long echoes = save.stats.get("quests");
		String lvl = "Level " + save.hero.level + "  \u2022  " + echoes + (echoes == 1 ? " echo" : " echoes") + "  \u2022  "
				+ PauseScene.playTime(save.playSeconds);
		f.shadow(g, lvl, cx - f.width(lvl) / 2f, y + 2, Colors.TEXT_DIM);
		// the stone, as big as fits between the words and the menu, with a light in it that never quite goes out
		Sprite stone = game.atlas().get("retire.stone");
		float size = g.fit(Math.min(2, (sy - y - 14f) / stone.h()));
		float sx = g.snap(cx - stone.w() * size / 2);
		g.sprite(stone, sx, sy - stone.h() * size, size, Canvas.WHITE);
		float glow = 0.6f + 0.4f * (float) Math.sin(game.time() * 1.5f);
		Sprite halo = game.atlas().get("fx.glow_s");
		g.sprite(halo, sx + 12 * size - halo.w() / 2f, sy - (stone.h() - 11.5f) * size - halo.h() / 2f, 1, Mth.withAlpha(0xFFFFD27A, 0.5f * glow));
		int mw = 170;
		menu.x = cx - mw / 2;
		menu.y = sy + 12;
		menu.w = mw;
		game.ui().panel(g, menu.x - 6, menu.y - 6, mw + 12, menu.height() + 10, dev.softwarevault.lanternbound.game.gfx.Ui.Style.DARK);
		menu.render(g);
	}
}
