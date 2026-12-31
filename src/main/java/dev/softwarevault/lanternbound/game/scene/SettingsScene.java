package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.Settings;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** Options that are saved per computer, not per save slot. */
public final class SettingsScene extends Scene {
	private static final String[] SPEEDS = {"Slow", "Normal", "Fast", "Very fast"};
	private static final String[] LEVELS = {"Off", "Quiet", "Medium", "Full"};
	private static final String[] CHALLENGES = {"Gentler", "Just right", "Bolder"};
	private int index;

	public SettingsScene(Game game) {
		super(game);
	}

	private String[][] rows() {
		Settings s = game.settings();
		List<String[]> rows = new ArrayList<>(List.of(
				new String[] {"Text speed", SPEEDS[Math.max(0, Math.min(3, s.textSpeed))]},
				new String[] {"Fights", s.autoCombat ? "Auto" : "Manual"},
				new String[] {"SkyBlock quests", CHALLENGES[s.challenge + 1]},
				new String[] {"Music", LEVELS[s.musicLevel]},
				new String[] {"Sounds", LEVELS[s.soundLevel]},
				new String[] {"Dialogue text", s.bigText ? "Large" : "Normal"},
				new String[] {"Screen shake", s.calm ? "Off (calm)" : s.screenShake ? "On" : "Off"},
				new String[] {"Calm screen", s.calm ? "On" : "Off"},
				new String[] {"SkyBlock pet follows you", s.petFollows ? "On" : "Off"},
				new String[] {"Tracker in Minecraft", !s.hud ? "Off" : s.hudGoal ? "Name and goal" : "Name only"},
				new String[] {"Tracker corner", s.hudCorner.name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ')},
				new String[] {"Tracker size", new String[] {"Normal", "Large", "Huge"}[s.hudScale - 1]},
				new String[] {"Echo pop-ups", s.toasts ? "On" : "Off"},
				new String[] {"Chat messages", s.chatNotices ? "On" : "Off"},
				new String[] {"Mayor news from Hypixel", s.mayorNews ? "On" : "Off"}));
		// this one belongs to the hero being played, so it only shows while there is one
		SaveGame save = game.save();
		if (save != null && !save.retired) {
			rows.add(new String[] {HERO_WEARS, save.hero.look.ownSkin ? "Your skin" : "Chosen colours"});
		}
		rows.add(new String[] {"Done", ""});
		return rows.toArray(new String[0][]);
	}

	private static final String HERO_WEARS = "Hero wears";

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		int n = rows().length;
		if (in.repeat(Button.UP)) {
			index = (index + n - 1) % n;
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.DOWN)) {
			index = (index + 1) % n;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		int[] r = rect();
		boolean hit = false;
		for (int i = 0; i < n; i++) {
			if (in.hover(r[0] + 6, r[1] + 24 + i * rowH(), r[2] - 12, rowH())) {
				index = i;
				hit = true;
			}
		}
		int dir = in.repeat(Button.LEFT) ? -1 : in.repeat(Button.RIGHT) ? 1 : 0;
		boolean confirm = in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked() && hit;
		if (in.pressed(Button.BACK) || confirm && index == n - 1) {
			game.settings().save();
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		if (confirm) {
			dir = 1;
		}
		if (dir != 0) {
			change(rows()[index][0], dir);
			game.audio().play("select", 0.4f, 1f);
		}
	}

	private void change(String row, int dir) {
		Settings s = game.settings();
		switch (row) {
			case "Text speed" -> s.textSpeed = Math.floorMod(s.textSpeed + dir, SPEEDS.length);
			case "Fights" -> s.autoCombat = !s.autoCombat;
			case "SkyBlock quests" -> s.challenge = Math.floorMod(s.challenge + 1 + dir, 3) - 1;
			case "Music" -> {
				s.musicLevel = Math.floorMod(s.musicLevel + dir, LEVELS.length);
				var w = game.world();
				if (w != null && w.level() != null) {
					w.startMusic();
				} else {
					game.music("title");
				}
			}
			case "Sounds" -> s.soundLevel = Math.floorMod(s.soundLevel + dir, LEVELS.length);
			case "Dialogue text" -> s.bigText = !s.bigText;
			case "Screen shake" -> s.screenShake = !s.screenShake;
			case "Calm screen" -> s.calm = !s.calm;
			case "SkyBlock pet follows you" -> s.petFollows = !s.petFollows;
			case "Tracker in Minecraft" -> {
				// off, name only, name and goal
				int now = Math.floorMod((!s.hud ? 0 : s.hudGoal ? 2 : 1) + dir, 3);
				s.hud = now > 0;
				s.hudGoal = now != 1;
			}
			case "Tracker corner" -> {
				Settings.Corner[] all = Settings.Corner.values();
				s.hudCorner = all[Math.floorMod(s.hudCorner.ordinal() + dir, all.length)];
			}
			case "Tracker size" -> s.hudScale = Math.floorMod(s.hudScale - 1 + dir, 3) + 1;
			case "Echo pop-ups" -> s.toasts = !s.toasts;
			case "Chat messages" -> s.chatNotices = !s.chatNotices;
			case "Mayor news from Hypixel" -> s.mayorNews = !s.mayorNews;
			case HERO_WEARS -> {
				SaveGame.Look look = game.save().hero.look;
				look.ownSkin = !look.ownSkin;
				game.core.markDirty();
			}
			default -> {
			}
		}
	}

	private int rowH() {
		return Math.min(14, (game.viewHeight() - 12 - 30) / rows().length);
	}

	private int[] rect() {
		int w = 240;
		int h = 30 + rows().length * rowH();
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		int[] r = rect();
		g.rect(0, 0, g.width(), g.height(), 0x66000000);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		f.shadow(g, "Settings", r[0] + 10, r[1] + 8, Colors.GOLD_LIGHT);
		String[][] rows = rows();
		for (int i = 0; i < rows.length; i++) {
			int y = r[1] + 24 + i * rowH();
			boolean sel = i == index;
			if (sel) {
				game.ui().chosen(g, r[0] + 6, y, r[2] - 12, 12);
				ui.cursor(g, r[0] + 9, y + 2, game.time());
			}
			f.shadow(g, rows[i][0], r[0] + 21, y + 2, sel ? Colors.GOLD_LIGHT : Colors.TEXT);
			if (!rows[i][1].isEmpty()) {
				String v = "< " + rows[i][1] + " >";
				f.draw(g, v, r[0] + r[2] - 12 - f.width(v), y + 2, sel ? Colors.TEXT : Colors.TEXT_DIM);
			}
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
