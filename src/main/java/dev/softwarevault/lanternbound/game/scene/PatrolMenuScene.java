package dev.softwarevault.lanternbound.game.scene;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.content.Ghosts;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Npcs;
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
		int w = 260;
		int inner = w - 20;
		// measure everything first so the box fits its words at any window size
		List<String> blurb = f.wrap(BLURBS[menu.index], inner);
		StringBuilder foes = new StringBuilder();
		for (int i = 0; i < region.foes().size(); i++) {
			foes.append(i > 0 ? ", " : "Foes: ").append(Enemies.get(region.foes().get(i)).name());
		}
		List<String> foeLines = foes.isEmpty() ? List.of() : f.wrap(foes.toString(), inner);
		// what the forge is waiting for, by its name
		Set<String> drops = new LinkedHashSet<>();
		for (String foe : region.foes()) {
			ItemDef d = Items.get(Enemies.get(foe).drop());
			if (d != null) {
				drops.add(d.name());
			}
		}
		List<String> dropLines = drops.isEmpty() ? List.of() : f.wrap("They drop: " + String.join(", ", drops), inner);
		Ghosts.Ghost ghost = Ghosts.joins(world.story(), region.id());
		List<String> company = ghost == null ? List.of()
				: f.wrap(Npcs.get(ghost.id()).name() + " is coming along, for the last bit of an old round.", inner);
		long day = game.day();
		int done = s.world.patrolDay == day ? s.world.patrolsToday : 0;
		int full = Math.max(0, PatrolArena.FULL_PATROLS - done);
		String today = full > 0 ? full + " more patrol" + (full == 1 ? "" : "s") + " today at full experience"
				: "Experience is lower until tomorrow (loot isn't)";
		List<String> todayLines = f.wrap(today, inner);
		List<String> worth = f.wrap("A patrol gives about " + PatrolArena.baseExp(s.hero.level, menu.index)
				+ " exp. Quests give far more.", inner);
		int h = 24 + menu.height() + 4 + blurb.size() * 10 + (foeLines.isEmpty() ? 0 : 2 + (foeLines.size() + dropLines.size()) * 10)
				+ 8 + (todayLines.size() + worth.size() + company.size()) * 11 + 6;
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2;
		ui.panel(g, x, y, w, h, Ui.Style.NORMAL);
		f.shadow(g, region.name() + " patrols", x + 10, y + 8, Colors.GOLD_LIGHT);
		menu.x = x + 6;
		menu.y = y + 24;
		menu.w = w - 12;
		menu.render(g);
		int ty = y + 24 + menu.height() + 4;
		for (String l : blurb) {
			f.draw(g, l, x + 10, ty, Colors.TEXT_DIM);
			ty += 10;
		}
		if (!foeLines.isEmpty()) {
			ty += 2;
			for (String l : foeLines) {
				f.draw(g, l, x + 10, ty, Colors.TEXT_FAINT);
				ty += 10;
			}
			for (String l : dropLines) {
				f.draw(g, l, x + 10, ty, Colors.TEAL);
				ty += 10;
			}
		}
		ty += 8;
		for (String l : company) {
			f.draw(g, l, x + 10, ty, 0xFFB4E4F0);
			ty += 11;
		}
		for (String l : todayLines) {
			f.draw(g, l, x + 10, ty, full > 0 ? Colors.GREEN_LIGHT : Colors.ORANGE);
			ty += 11;
		}
		for (String l : worth) {
			f.draw(g, l, x + 10, ty, Colors.TEXT_FAINT);
			ty += 11;
		}
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
