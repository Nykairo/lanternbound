package dev.softwarevault.lanternbound.game.arena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.Props;
import dev.softwarevault.lanternbound.game.world.Terrain;

/** The places patrols are fought in: that there is room in all of them, and that all of it can be walked to. */
class GroundsTest {
	@Test
	void everyPlaceHasRoomToFight() {
		Set<String> thin = new HashSet<>();
		int places = 0;
		for (RegionDef region : Regions.all()) {
			if (region.foes().isEmpty()) {
				continue;
			}
			assertTrue(Grounds.all(region).size() >= 2, region.id() + " has only one place for its patrols");
			for (int k = 0; k < Grounds.all(region).size(); k++) {
				places++;
				for (int seed = 0; seed < 14; seed++) {
					boolean mirror = seed % 2 == 1;
					MapData map = ArenaMap.patrol(region, region.name(), "day", 0f, Grounds.of(region, k), mirror, seed * 7919L);
					String where = region.id() + " " + k + " seed " + seed;
					assertEquals(Grounds.W, map.width);
					assertEquals(Grounds.H, map.height);
					int[] start = map.spawn("start");
					boolean[] seen = new boolean[map.width * map.height];
					ArrayDeque<Integer> todo = new ArrayDeque<>();
					int from = start[1] * map.width + start[0];
					assertTrue(map.ground[from].walkable(), where + ": the hero starts in a wall");
					seen[from] = true;
					todo.add(from);
					int open = 0;
					while (!todo.isEmpty()) {
						int c = todo.poll();
						open++;
						for (int d : new int[] {1, -1, map.width, -map.width}) {
							int n = c + d;
							if (n >= 0 && n < seen.length && !seen[n] && map.ground[n].walkable()) {
								seen[n] = true;
								todo.add(n);
							}
						}
					}
					int all = 0;
					for (int i = 0; i < map.ground.length; i++) {
						all += map.ground[i].walkable() ? 1 : 0;
						int x = i % map.width;
						int y = i / map.width;
						if (map.ground[i].walkable()) {
							assertTrue(x > 0 && y > 0 && x < map.width - 1 && y < map.height - 1, where + ": open to the edge at " + x + "," + y);
						}
					}
					assertEquals(all, open, where + ": some of it can't be walked to");
					if (open < 190) {
						thin.add(where + ": only " + open + " tiles");
					}
				}
			}
		}
		assertTrue(thin.isEmpty(), String.join("\n", thin));
		assertTrue(places >= 60, "only " + places + " places");
	}

	@Test
	void whatStandsThereExists() {
		for (RegionDef region : Regions.all()) {
			for (Grounds.Look look : Grounds.all(region)) {
				for (String stroke : look.strokes()) {
					String[] p = stroke.split(" ");
					String prop = p[0].equals("sow") ? p[1] : p[0].length() > 2 ? p[0] : "";
					if (!prop.isEmpty()) {
						assertTrue(Props.exists(prop), region.id() + ": no such thing as " + prop);
						int x = Integer.parseInt(p[p[0].equals("sow") ? 2 : 1]);
						assertTrue(x > 0 && x < Grounds.W, region.id() + ": " + stroke);
					} else {
						int at = stroke.charAt(0) == '+' ? 3 : 2;
						char ground = stroke.charAt(at);
						assertTrue(ground == ' ' || Terrain.of(ground).code == ground, region.id() + ": no such ground in " + stroke);
					}
				}
			}
		}
	}
}
