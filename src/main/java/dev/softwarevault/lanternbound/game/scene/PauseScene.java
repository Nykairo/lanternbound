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

		int ix = g.width() / 2 + 4;
		int iw = 150;
		ui.panel(g, ix, y, iw, 82, Ui.Style.DARK);
		f.shadow(g, s.hero.name, ix + 10, y + 8, Colors.TEXT);
		f.draw(g, "Level " + s.hero.level, ix + 10, y + 20, Colors.GOLD_LIGHT);
		f.draw(g, Chapters.name(s.world.chapter), ix + 10, y + 32, Colors.TEXT_DIM);
		f.draw(g, game.world().region().name(), ix + 10, y + 44, Colors.TEXT_DIM);
		f.draw(g, "Played " + playTime(s.playSeconds), ix + 10, y + 56, Colors.TEXT_FAINT);
		f.draw(g, s.hero.glimmers + " glimmers", ix + 10, y + 68, Colors.GOLD);
	}

	static String playTime(long seconds) {
		long h = seconds / 3600;
		long m = seconds / 60 % 60;
		return h > 0 ? h + "h " + m + "m" : m + "m";
	}
}
