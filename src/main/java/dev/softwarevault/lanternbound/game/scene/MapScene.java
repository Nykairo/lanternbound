package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.util.Mth;

/** The painted world map. Places you know the way to can be travelled to straight away. */
public final class MapScene extends Scene {
	private final WorldScene world;
	private final List<RegionDef> known = new ArrayList<>();
	private int index;

	public MapScene(Game game, WorldScene world) {
		super(game);
		this.world = world;
		SaveGame s = game.save();
		for (RegionDef r : Regions.all()) {
			if (s.world.unlocked.contains(r.id()) || s.world.visited.contains(r.id())) {
				known.add(r);
				if (r.id().equals(world.region().id())) {
					index = known.size() - 1;
				}
			}
		}
	}

	@Override
	public void enter() {
		game.audio().play("map", 0.5f, 1f);
	}

	private int[] origin(Canvas g) {
		int scale = Math.max(1, Math.min(g.width() / 320, g.height() / 180));
		return new int[] {(g.width() - 320 * scale) / 2, (g.height() - 180 * scale) / 2, scale};
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		Input in = game.input();
		if (in.pressed(Button.BACK) || in.pressed(Button.MAP)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		if (known.isEmpty()) {
			return;
		}
		int dx = in.repeat(Button.LEFT) ? -1 : in.repeat(Button.RIGHT) ? 1 : 0;
		int dy = in.repeat(Button.UP) ? -1 : in.repeat(Button.DOWN) ? 1 : 0;
		if (dx != 0 || dy != 0) {
			step(dx, dy);
		}
		int scale = Math.max(1, Math.min(game.viewWidth() / 320, game.viewHeight() / 180));
		int ox = (game.viewWidth() - 320 * scale) / 2;
		int oy = (game.viewHeight() - 180 * scale) / 2;
		boolean hit = false;
		for (int i = 0; i < known.size(); i++) {
			RegionDef r = known.get(i);
			if (in.hover(ox + (r.mapX() - 8) * scale, oy + (r.mapY() - 8) * scale, 16 * scale, 16 * scale)) {
				index = i;
				hit = true;
			}
		}
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked() && hit) {
			RegionDef target = known.get(index);
			if (target.id().equals(world.region().id())) {
				close();
				return;
			}
			game.audio().play("travel", 0.6f, 1f);
			close();
			world.travel(target.id(), "start");
		}
	}

	/** Moves the cursor to the closest known place in roughly that direction. */
	private void step(int dx, int dy) {
		RegionDef cur = known.get(index);
		int best = -1;
		double bestScore = Double.MAX_VALUE;
		for (int i = 0; i < known.size(); i++) {
			if (i == index) {
				continue;
			}
			RegionDef r = known.get(i);
			double vx = r.mapX() - cur.mapX();
			double vy = r.mapY() - cur.mapY();
			double along = vx * dx + vy * dy;
			if (along <= 0) {
				continue;
			}
			double across = Math.abs(vx * dy - vy * dx);
			double score = along + across * 2;
			if (score < bestScore) {
				bestScore = score;
				best = i;
			}
		}
		if (best >= 0) {
			index = best;
			game.audio().play("tick", 0.3f, 1.1f);
		}
	}

	private boolean lit(SaveGame s, RegionDef r) {
		if (s.world.flags.contains("lit." + r.id())) {
			return true;
		}
		for (BossDef b : Bosses.all()) {
			if (b.region().equals(r.id()) && s.world.flags.contains("boss." + b.id())) {
				return true;
			}
		}
		return false;
	}

	private boolean questHere(SaveGame s, RegionDef r) {
		for (QuestState q : s.quests.active) {
			QuestDef d = game.core.quests.get(q.id);
			if (d != null && d.type == QuestDef.Type.STORY && d.region.equals(r.id())) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void render(Canvas g, float alpha) {
		SaveGame s = game.save();
		Font f = game.font();
		g.rect(0, 0, g.width(), g.height(), 0xFF0B0814);
		int[] o = origin(g);
		int scale = o[2];
		Sprite map = game.atlas().get("map.world");
		g.sprite(map, o[0], o[1], scale, Canvas.WHITE);
		// fog over places you haven't found yet
		for (RegionDef r : Regions.all()) {
			if (!known.contains(r)) {
				Sprite fog = game.atlas().get("map.fog");
				g.sprite(fog, o[0] + (r.mapX() - fog.w() / 2f) * scale, o[1] + (r.mapY() - fog.h() / 2f) * scale, scale, 0xF0FFFFFF);
			}
		}
		for (int i = 0; i < known.size(); i++) {
			RegionDef r = known.get(i);
			float px = o[0] + r.mapX() * scale;
			float py = o[1] + r.mapY() * scale;
			boolean litHere = lit(s, r);
			Sprite node = game.atlas().get(litHere ? "map.node_lit" : "map.node");
			g.sprite(node, px - node.w() * scale / 2f, py - node.h() * scale / 2f, scale, Canvas.WHITE);
			if (litHere) {
				float glow = 0.5f + 0.5f * (float) Math.sin(game.time() * 2 + i);
				g.rect(px - scale, py - 6 * scale, 2 * scale, scale, Mth.withAlpha(0xFFFFE07A, glow));
			}
			if (questHere(s, r)) {
				float bob = (float) Math.sin(game.time() * 4) * scale;
				g.sprite(game.atlas().get("ui.mark"), px + 3 * scale, py - 12 * scale + bob, scale, Canvas.WHITE);
			}
			if (r.id().equals(world.region().id())) {
				String frame = "idled" + ((int) (game.time() * 2) % 2);
				dev.softwarevault.lanternbound.game.entity.Hero.paint(g, game, s.hero.look, frame, px - 7 * scale, py + 2 * scale, scale, 255, 0);
			}
		}
		if (known.isEmpty()) {
			return;
		}
		RegionDef sel = known.get(index);
		float sx = o[0] + sel.mapX() * scale;
		float sy = o[1] + sel.mapY() * scale;
		float pulse = (float) Math.sin(game.time() * 5) * scale;
		g.frame(sx - 9 * scale - pulse, sy - 9 * scale - pulse, 18 * scale + pulse * 2, 18 * scale + pulse * 2, Colors.GOLD_LIGHT);

		Ui ui = game.ui();
		int pw = 150;
		int px = sel.mapX() > 160 ? 6 : g.width() - pw - 6;
		int py = 6;
		ui.panel(g, px, py, pw, 70, Ui.Style.DARK);
		f.shadow(g, sel.name(), px + 8, py + 7, Colors.GOLD_LIGHT);
		f.draw(g, Hud.clip(f, sel.tagline(), pw - 16), px + 8, py + 18, Colors.TEXT_DIM);
		String lvl = sel.level() <= 0 ? "Grows with you" : "Suggested level " + sel.level();
		f.draw(g, lvl, px + 8, py + 30, s.hero.level >= sel.level() ? Colors.TEXT : Colors.ORANGE);
		if (lit(s, sel)) {
			f.draw(g, "Lantern relit", px + 8, py + 41, Colors.GOLD);
		} else if (s.coop != null && s.coop.sharedFlags.contains("lit." + sel.id()) && !s.coop.partnerName.isEmpty()) {
			f.draw(g, Hud.clip(f, "Dark here. " + s.coop.partnerName + " relit theirs", pw - 16), px + 8, py + 41, Colors.TEAL);
		} else {
			f.draw(g, "Lantern dark", px + 8, py + 41, Colors.TEXT_FAINT);
		}
		StringBuilder isl = new StringBuilder();
		for (Island island : sel.islands()) {
			if (isl.length() > 0) {
				isl.append(", ");
			}
			isl.append(island.label);
		}
		if (isl.length() > 0) {
			f.draw(g, Hud.clip(f, "Echoes of: " + isl, pw - 16), px + 8, py + 53, Colors.TEAL);
		}
		String key = game.input().key(Button.CONFIRM);
		String what = sel.id().equals(world.region().id()) ? "You are here" : "Travel";
		ui.hint(g, 8, g.height() - 14, key, what);
	}
}
