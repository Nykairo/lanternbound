package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Chapters;

/** Escape menu. The world below stops while it is open. */
public final class PauseScene extends Scene {
	private final WorldScene world;
	private final MenuList menu;

	/** The menu as it reads right now, top to bottom (for tests). */
	public java.util.List<String> options() {
		return menu.entries.stream().map(MenuList.Entry::label).toList();
	}

	public PauseScene(Game game, WorldScene world) {
		super(game);
		this.world = world;
		this.menu = new MenuList(game);
		menu.add("Resume", this::close);
		menu.add("Hero and bag", () -> swap(new MenuScene(game, world, MenuScene.Tab.HERO)));
		menu.add("Quests", () -> swap(new MenuScene(game, world, MenuScene.Tab.QUESTS)));
		if (!world.inArena()) {
			menu.add("World map", () -> swap(new MapScene(game, world)));
		} else {
			menu.add(game.settings().autoCombat ? "Fight by hand" : "Let it fight on its own", () -> {
				world.toggleAutoCombat();
				close();
			});
			menu.add("Leave this fight", () -> {
				close();
				game.push(new ConfirmScene(game, "Leave this fight? You keep what you picked up.", "Leave", "Stay", () -> world.arena().forfeit(world)));
			});
		}
		if (game.save().coop != null && !world.inArena()) {
			menu.add("Partner card", () -> game.push(new PartnerScene(game, game.save())));
		}
		menu.add("Settings", () -> game.push(new SettingsScene(game)));
		menu.add("Save and go to title", () -> {
			if (world.inArena()) {
				world.arena().forfeit(world);
			}
			game.toTitle();
		});
		menu.add("Back to Minecraft", () -> {
			close();
			game.requestClose();
		});
	}

	private void swap(Scene next) {
		close();
		game.push(next);
	}

	@Override
	public void enter() {
		game.audio().play("pause", 0.4f, 1f);
		game.storePosition();
		game.core.saveActive(false);
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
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
		SaveGame s = game.save();
		g.rect(0, 0, g.width(), g.height(), 0x99080612);
		int w = 170;
		int h = menu.height() + 34;
		int x = g.width() / 2 - w - 4;
		int y = (g.height() - h) / 2;
		ui.panel(g, x, y, w, h, Ui.Style.NORMAL);
		f.shadow(g, "Paused", x + 10, y + 8, Colors.GOLD_LIGHT);
		menu.x = x + 6;
		menu.y = y + 24;
		menu.w = w - 12;
		menu.render(g);

		// the card beside it grows with the longest line, up to the edge of the screen
		int ix = g.width() / 2 + 4;
		String[] lines = {s.hero.name, "Level " + s.hero.level, Chapters.name(s.world.chapter), game.world().region().name(),
				"Played " + playTime(s.playSeconds), s.hero.glimmers + " glimmers"};
		int[] colors = {Colors.TEXT, Colors.GOLD_LIGHT, Colors.TEXT_DIM, Colors.TEXT_DIM, Colors.TEXT_FAINT, Colors.GOLD};
		int iw = 150;
		for (String l : lines) {
			iw = Math.max(iw, f.width(l) + 20);
		}
		iw = Math.min(iw, g.width() - ix - 4);
		ui.panel(g, ix, y, iw, 82, Ui.Style.DARK);
		for (int i = 0; i < lines.length; i++) {
			String l = Hud.clip(f, lines[i], iw - 20);
			if (i == 0) {
				f.shadow(g, l, ix + 10, y + 8, colors[i]);
			} else {
				f.draw(g, l, ix + 10, y + 8 + i * 12, colors[i]);
			}
		}
	}

	static String playTime(long seconds) {
		long h = seconds / 3600;
		long m = seconds / 60 % 60;
		return h > 0 ? h + "h " + m + "m" : m + "m";
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
