package dev.softwarevault.lanternbound.game.arena;

import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.PropDef;
import dev.softwarevault.lanternbound.game.world.Props;

/** Every arena, with lots of different dice rolls: the hero starts on open ground and can walk to the boss. */
class ArenaTest {
	private static final int T = 16;

	@Test
	void arenasAlwaysLeaveRoomToFight() {
		List<String> problems = new ArrayList<>();
		for (BossDef def : Bosses.all()) {
			RegionDef region = Regions.get(def.region());
			char water = switch (def.id()) {
				case "drowned_bell" -> '~';
				case "qorrath" -> 'L';
				default -> 0;
			};
			for (long seed = 1; seed <= 300; seed++) {
				MapData map = ArenaMap.build("boss_" + def.id(), def.name(), region.set(), def.music(), "dusk", 0.3f, 28, 20,
						def.floor(), def.wall(), region.arenaProps(), water, seed * 7919);
				check(map, def.id() + " seed " + seed, problems);
			}
		}
		for (RegionDef region : Regions.all()) {
			for (long seed = 1; seed <= 120; seed++) {
				MapData map = ArenaMap.build("patrol_" + region.id(), region.name(), region.set(), region.music(), "day", 0f, 30, 20,
						region.arenaFloor(), region.arenaWall(), region.arenaProps(), (char) 0, seed * 104729);
				check(map, "patrol " + region.id() + " seed " + seed, problems);
			}
		}
		if (!problems.isEmpty()) {
			fail(problems.size() + " arena problem(s), first ones:\n  " + String.join("\n  ", problems.subList(0, Math.min(12, problems.size()))));
		}
	}

	/** Tile-level check: the start tile and the one below it are open floor, and the boss spot is reachable. */
	private static void check(MapData map, String what, List<String> problems) {
		int[] s = map.spawn("start");
		int[] b = map.spawn("boss");
		// the hero's feet sit near the bottom of the start tile, so the tile below must be open too
		if (!open(map, s[0], s[1]) || !open(map, s[0], s[1] + 1)) {
			problems.add(what + ": start " + s[0] + "," + s[1] + " isn't open floor");
			return;
		}
		boolean[][] seen = new boolean[map.height][map.width];
		java.util.ArrayDeque<int[]> todo = new java.util.ArrayDeque<>();
		todo.add(s);
		seen[s[1]][s[0]] = true;
		int reached = 0;
		while (!todo.isEmpty()) {
			int[] c = todo.poll();
			reached++;
			int[][] next = {{c[0] + 1, c[1]}, {c[0] - 1, c[1]}, {c[0], c[1] + 1}, {c[0], c[1] - 1}};
			for (int[] n : next) {
				if (n[0] >= 0 && n[1] >= 0 && n[0] < map.width && n[1] < map.height && !seen[n[1]][n[0]] && open(map, n[0], n[1])) {
					seen[n[1]][n[0]] = true;
					todo.add(n);
				}
			}
		}
		boolean near = false;
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				int x = b[0] + dx;
				int y = b[1] + dy;
				near |= x >= 0 && y >= 0 && x < map.width && y < map.height && seen[y][x];
			}
		}
		if (!near) {
			problems.add(what + ": the boss spot can't be walked to");
		}
		if (reached < map.width * map.height / 4) {
			problems.add(what + ": only " + reached + " open tiles to fight on");
		}
		// a hero who gets knocked about must never land somewhere that pinches
		boolean[][] free = new boolean[map.height][map.width];
		for (int y = 0; y < map.height; y++) {
			for (int x = 0; x < map.width; x++) {
				free[y][x] = open(map, x, y);
			}
		}
		for (int y = 1; y < map.height - 1; y++) {
			for (int x = 1; x < map.width - 1; x++) {
				int ways = (free[y][x + 1] ? 1 : 0) + (free[y][x - 1] ? 1 : 0) + (free[y + 1][x] ? 1 : 0) + (free[y - 1][x] ? 1 : 0);
				if (free[y][x] && ways < 2) {
					problems.add(what + ": " + x + "," + y + " is a dead end");
				} else if (free[y][x] && !seen[y][x]) {
					problems.add(what + ": " + x + "," + y + " can't be walked to");
				}
			}
		}
	}

	/** Whether a hero standing here would be inside something solid. */
	private static boolean covered(MapData map, float cx, float cy) {
		for (MapData.Placed p : map.props) {
			PropDef d = Props.get(p.prop());
			float left = p.tx() * T + T / 2f + d.sx();
			float top = p.ty() * T + T + d.sy();
			float dx = cx - Math.max(left, Math.min(cx, left + d.sw()));
			float dy = cy - Math.max(top, Math.min(cy, top + d.sh()));
			if (d.solid() && dx * dx + dy * dy < 36) {
				return true;
			}
		}
		return false;
	}

	/** Walkable ground with nothing solid on it. */
	private static boolean open(MapData map, int x, int y) {
		return map.at(x, y).walkable() && !covered(map, x * T + T / 2f, y * T + T / 2f);
	}
}
