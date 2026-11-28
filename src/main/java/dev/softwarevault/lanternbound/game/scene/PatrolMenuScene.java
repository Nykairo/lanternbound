package dev.softwarevault.lanternbound.game.scene;

import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** The patrol post: pick how hard a sweep of the area you want. */
public final class PatrolMenuScene extends Scene {
	private static final String[] BLURBS = {
			"Clear three waves of the local foes. Good for materials.",
			"Tougher foes, a guaranteed elite and a chance at an echo crate.",
			"Four waves under the night sky, two elites. The best loot there is."};

	private final WorldScene world;
	private final RegionDef region;
	private final MenuList menu;

	public PatrolMenuScene(Game game, WorldScene world) {
		super(game);
		this.world = world;
		this.region = world.region();
		this.menu = new MenuList(game);
		SaveGame s = game.save();
		for (int tier = 0; tier < 3; tier++) {
			String lock = lockReason(s, tier);
			int lvl = PatrolArena.foeLevel(region, tier, s.hero.level);
			int t = tier;
			menu.add(PatrolArena.TIER_NAMES[tier], lock.isEmpty() ? "Lv " + lvl : lock, lock.isEmpty(), () -> {
				close();
				world.startArena(new PatrolArena(region.id(), t));
			});
		}
		menu.rowH = 15;
	}

	private String lockReason(SaveGame s, int tier) {
		if (tier == 0) {
			return "";
		}
		String boss = regionBoss();
		if (boss != null && !s.world.flags.contains("boss." + boss)) {
			return "beat the area's boss";
		}
		int need = Math.max(1, region.level()) + (tier == 1 ? 2 : 6);
		if (region.level() > 0 && s.hero.level < need) {
			return "needs Lv " + need;
		}
		return "";
	}

	private String regionBoss() {
		for (BossDef b : Bosses.all()) {
			if (b.region().equals(region.id())) {
				return b.id();
			}
		}
		return null;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		if (game.input().pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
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
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		int w = 250;
		int h = 150;
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2;
		ui.panel(g, x, y, w, h, Ui.Style.NORMAL);
		f.shadow(g, region.name() + " patrols", x + 10, y + 8, Colors.GOLD_LIGHT);
		menu.x = x + 6;
		menu.y = y + 24;
		menu.w = w - 12;
		menu.render(g);
		int ty = y + 24 + menu.height() + 4;
		List<String> lines = f.wrap(BLURBS[menu.index], w - 20);
		for (String l : lines) {
			f.draw(g, l, x + 10, ty, Colors.TEXT_DIM);
			ty += 10;
		}
		StringBuilder foes = new StringBuilder("Foes: ");
		for (int i = 0; i < region.foes().size(); i++) {
			foes.append(i > 0 ? ", " : "").append(Enemies.get(region.foes().get(i)).name());
		}
		for (String l : f.wrap(foes.toString(), w - 20)) {
			f.draw(g, l, x + 10, ty + 2, Colors.TEXT_FAINT);
			ty += 10;
		}
		long day = game.day();
		int done = s.world.patrolDay == day ? s.world.patrolsToday : 0;
		int full = Math.max(0, PatrolArena.FULL_PATROLS - done);
		String today = full > 0 ? full + " more patrol" + (full == 1 ? "" : "s") + " today at full experience"
				: "Experience is lower until tomorrow (loot isn't)";
		f.draw(g, today, x + 10, y + h - 24, full > 0 ? Colors.GREEN_LIGHT : Colors.ORANGE);
		f.draw(g, "Each patrol gives about " + PatrolArena.baseExp(s.hero.level, menu.index) + " exp. Quests give far more.",
				x + 10, y + h - 13, Colors.TEXT_FAINT);
	}
}
