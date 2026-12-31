package dev.softwarevault.lanternbound.game.arena;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.data.RegionDef;

/**
 * Where patrols are fought: a few places for every isle, each with a shape of its own. Half of the time a place
 * turns up the other way round.
 *
 * <p>They are drawn on thirty by twenty tiles, one stroke after the other:
 * <pre>
 * +o C x y rx ry      new ground with a ragged edge, round
 * +e C x y rx ry      the same with a clean edge
 * +h C x y rx ry      a hall: nearly square, with round corners
 * o, e, h             the same three, but only on ground that is there already: ponds, carpets, patches
 * l C x0 y0 x1 y1 w   a way or a stream across it, w tiles wide; +l goes over water, too
 * sow PROP x0 y0 x1 y1   something small on every tile of a field
 * PROP x y            a thing that always stands there
 * </pre>
 * The hero comes in at the bottom, in the middle; nothing may stand there.
 */
final class Grounds {
	static final int W = 30;
	static final int H = 20;

	/**
	 * @param rim     what is all around it: a wall, water, or a space for the open sky
	 * @param scatter how many of the isle's own things stand along the edge
	 */
	record Look(char rim, int scatter, List<String> strokes) {
	}

	private Grounds() {
	}

	private static Look look(char rim, int scatter, String... strokes) {
		return new Look(rim, scatter, List.of(strokes));
	}

	private static final Map<String, List<Look>> ALL = Map.ofEntries(
			Map.entry("lanternvale", List.of(
					// graves in rows, with a way between them
					look('H', 6, "+o : 14.5 9.5 12.6 7.6", "l _ 15 18 15 1 2", "l _ 4 9.5 25 9.5 2", "gravestone 6 7", "grave_cross 9 7", "gravestone 11 7", "gravestone 19 7", "grave_cross 21 7", "gravestone 24 7", "gravestone 6 13", "gravestone 9 13", "grave_cross 11 13", "gravestone 19 13", "gravestone 21 13", "grave_cross 24 13"),
					// the old part: two yards and a gap in the hedge
					look('H', 12, "+o : 8 9 6.4 6.6", "+o : 21.5 10 6.4 6.6", "+h : 14.5 10 6 4.4", "+o : 15 14 4 3.4", "o . 8 9 3 2.6", "o . 22 10 3 2.4", "tree_dead 8 8", "statue 22 9"))),
			Map.entry("haybarrow", List.of(
					// between two fields of wheat
					look('H', 7, "+o . 14.5 9.5 12.8 7.8", "h f 6 9 3.6 4.4", "h f 23 9 3.6 4.4", "sow wheat 3 5 9 13", "sow wheat 20 5 26 13", "l : 15 18 14 1 2", "scarecrow 6 9", "scarecrow 23 9"),
					// round the pond
					look('H', 10, "+o . 14.5 9.5 12.6 7.6", "o ~ 14.5 8.5 3.2 1.8", "sow cattail 10 7 10 9", "sow cattail 19 7 19 9", "haybale 6 6", "haybale 8 6", "cart 23 7"),
					// the pumpkin patch
					look('H', 6, "+o . 12 9 10 7.2", "+o . 20 11 8 6.4", "h f 9 7 4.4 2.4", "h f 20 12 4.4 2.4", "pumpkin 6 7", "pumpkin 9 7", "pumpkin 12 7", "pumpkin 17 13", "pumpkin 20 13", "pumpkin 23 13"))),
			Map.entry("whisperwood", List.of(
					// under one big tree
					look('H', 12, "+o m 14.5 9.5 12.4 7.6", "o . 14.5 8.5 5.4 3.4", "tree_big 15 8", "mushroom_big 11 9", "mushroom_big 19 9", "sow mushroom_s 12 10 18 10"),
					// a brook with two ways over it
					look('H', 10, "+o m 14.5 9.5 12.8 7.8", "l ~ 1 11.5 28 5 2", "+h p 8 9.5 1.3 2.4", "+h p 21 6.5 1.3 2.4", "l : 15 18 8 13 1"),
					// where a tree came down
					look('H', 10, "+o m 9 8 7.4 6.2", "+o m 20 11 8 6.4", "+h m 14.5 10 5 4", "log 12 7", "log 17 12", "stump 8 6", "fern 11 8", "fern 18 13", "fern 6 9"))),
			Map.entry("lunewild", List.of(
					// an islet in the marsh
					look('H', 9, "+o ~ 14.5 9.5 13.4 8.4", "+o m 14.5 9.5 11 6.6", "o . 14.5 9.5 4.6 2.8", "mushroom_s 11 8", "mushroom_s 13 7", "mushroom_s 16 7", "mushroom_s 18 8", "mushroom_s 18 11", "mushroom_s 16 12", "mushroom_s 13 12", "mushroom_s 11 11"),
					// two ponds and the moon in both
					look('H', 10, "+o m 14.5 9.5 12.6 7.8", "o ~ 8 7.6 2.8 1.8", "o ~ 21.6 11.6 2.8 1.8", "sow cattail 5 7 5 8", "sow cattail 24 11 24 12", "lily 8 8", "lily 22 12"))),
			Map.entry("silkthorn", List.of(
					// a larder
					look('W', 6, "+o : 14.5 9.5 12.4 7.6", "o m 14.5 9 5 3", "cocoon 13 8", "cocoon 15 9", "cocoon 17 8", "web 10 6", "web 19 6", "web 14 11", "web 7 10", "web 22 11", "web 24 7"),
					// three chambers
					look('W', 9, "+o : 7.6 8 5.8 5.6", "+o : 21.6 8 5.8 5.6", "+o : 14.8 12.6 7 5", "+h : 14.6 9 5 3", "web 7 7", "web 22 7", "web 15 12", "silk_lantern 11 9", "silk_lantern 19 9"))),
			Map.entry("anvilheart", List.of(
					// a hall with rails through it
					look('W', 6, "+h o 14.5 9.5 12.4 7", "l : 1 10.5 28 10.5 2", "sow rail_h 3 10 26 10", "mine_cart 6 10", "mine_cart 22 10", "support_beam 9 6", "support_beam 20 6", "support_beam 9 14", "support_beam 20 14"),
					// round a pool of what they melt
					look('W', 9, "+o o 14.5 9.5 12.4 7.6", "o L 14.5 8.5 2.9 1.7", "anvil 9 9", "anvil 20 9", "ore_rock 6 5", "ore_rock 23 5"),
					// where two tunnels meet
					look('W', 6, "+h o 14.5 9.5 12.8 4.4", "+h o 15 9.5 5.4 8", "support_beam 10 5", "support_beam 20 5", "support_beam 10 13", "support_beam 20 13", "l : 15 18 15 1 2"))),
			Map.entry("prismdeep", List.of(
					look('W', 8, "+o c 14.5 9.5 12.6 7.8", "crystal_l 9 6", "crystal_violet 20 6", "crystal_violet 9 13", "crystal_l 20 13", "crystal_s 14 9"),
					look('W', 9, "+o c 8 9 6.6 6.4", "+o c 21 10 6.8 6.4", "+h c 14.5 10 5 3.6", "+o c 15 14 4 3.4", "crystal_l 8 8", "crystal_l 21 9"),
					// a spring with light in it
					look('W', 9, "+o c 14.5 9.5 12.4 7.6", "o ~ 14.5 8.5 3.1 1.8", "crystal_s 10 8", "crystal_s 19 8", "crystal_violet 14 5"))),
			Map.entry("mirefen", List.of(
					// boards across the mud
					look('H', 8, "+o u 14.5 9.5 12.8 7.8", "o ~ 8 6.5 2.9 1.7", "o ~ 21.4 6.5 2.7 1.7", "o ~ 7.6 13.5 2.7 1.7", "o ~ 21 13.5 2.9 1.7", "l p 2 9.6 27 9.6 2", "l p 15 18 15 1 2"),
					// an island in the lake
					look('H', 8, "+o ~ 14.5 9.5 13.4 8.4", "+o u 14.5 9.5 11 6.6", "o . 10 7 3 2", "o . 20 12 3 2", "frog_statue 9 9", "frog_statue 20 9", "lily 4 5", "lily 25 14"))),
			Map.entry("cinder", List.of(
					look('W', 8, "+o a 14.5 9.5 12.6 7.8", "o L 14.5 8.5 3.2 1.8", "brazier 9 7", "brazier 20 7"),
					look('W', 8, "+o a 14.5 9.5 12.6 7.8", "o L 7.4 7.5 2.6 1.7", "o L 21.6 11.5 2.6 1.7", "basalt 11 6", "basalt 18 13", "lava_rock 22 6"),
					// the way to the fire
					look('W', 6, "+h a 14.5 9.5 11 7.6", "l o 15 18 15 1 4", "brazier 11 6", "brazier 19 6", "brazier 11 10", "brazier 19 10", "brazier 11 14", "brazier 19 14"))),
			Map.entry("ossuary", List.of(
					// a nave
					look('W', 5, "+h b 14.5 9.5 11.8 7.4", "h k 14.5 9 1.6 9", "pillar 9 6", "pillar 9 9", "pillar 9 13", "pillar 20 6", "pillar 20 9", "pillar 20 13", "candles 12 4", "candles 17 4"),
					// a crossing
					look('W', 4, "+h b 14.5 9.5 12.6 4.4", "+h b 14.5 9.5 5.6 8.2", "h k 14.5 9.5 12 1.2", "h k 14.5 9 1.6 7.6", "pillar 10 6", "pillar 19 6", "pillar 10 13", "pillar 19 13"),
					// graves nobody has looked after
					look('W', 6, "+o b 14.5 9.5 12.4 7.6", "o o 14.5 9.5 6 4", "sarcophagus 9 7", "sarcophagus 20 7", "sarcophagus 9 12", "sarcophagus 20 12", "bone_pile 14 7"))),
			Map.entry("starfall", List.of(
					// out over the edge
					look(' ', 9, "+o e 14.5 9.5 12.4 7.6", "o   8 7.5 2.4 1.7", "o   21.4 11.5 2.4 1.7", "light_leak 11 12", "light_leak 19 7"),
					look(' ', 8, "+o e 8 9 6.6 6.6", "+o e 21 9 6.6 6.6", "+h e 14.5 9.5 6 3.4", "+o e 15 14 4 3.4", "crystal_violet 8 8", "crystal_violet 21 8"),
					look('W', 7, "+o e 14.5 9.5 12.4 7.6", "o m 14.5 8.6 4 2.4", "obelisk 14 7", "end_pillar 9 9", "end_pillar 20 9"))),
			Map.entry("seam", List.of(
					// torn down the middle, with two stitches
					look('H', 8, "+o r 14.5 9.5 12.8 7.8", "l   12.4 -1 17 14 2.6", "+h r 14 5.5 3 1.2", "+h r 16 10.5 3 1.2"),
					// round a hole in the afternoon
					look('H', 9, "+o r 14.5 9.5 12.6 7.8", "o   14.5 8.5 3 1.8", "rift_tear 9 8", "rift_tear 20 10"),
					look(' ', 9, "+o r 10 8 8.6 6.2", "+o r 19 11.4 8.6 6", "tree_mirror 9 7", "tree_mirror 20 11"))),
			Map.entry("frostbell", List.of(
					// a pond to skate on
					look('H', 9, "+o * 14.5 9.5 12.6 7.8", "o i 14.5 9 6.4 3.6", "bench 14 4"),
					// somebody's garden
					look('H', 6, "+o * 14.5 9.5 12.6 7.8", "l _ 15 18 15 1 2", "tree_snow 9 6", "tree_snow 20 6", "tree_snow 9 12", "tree_snow 20 12", "gift_pile 12 4", "snowman 18 4"))),
			Map.entry("stillcourt", List.of(
					look('W', 4, "+h o 14.5 9.5 12 7.4", "h k 14.5 9 1.6 9", "still_statue 9 6", "still_statue 20 6", "still_statue 9 10", "still_statue 20 10", "still_statue 9 14", "still_statue 20 14"),
					// a floor like the face of a clock
					look('W', 7, "+e o 14.5 9.5 12.6 7.8", "e = 14.5 9.5 7.4 4.6", "e o 14.5 9.5 5.6 3.4", "clock_shard 14 5", "clock_shard 22 9", "clock_shard 7 9"))),
			Map.entry("gloaming", List.of(
					look(' ', 9, "+o o 14.5 9.5 12.4 7.6", "l = 15 18 15 1 3", "star_post 11 6", "star_post 19 6", "star_post 11 11", "star_post 19 11"),
					// a landing with nothing in the middle
					look(' ', 9, "+o o 14.5 9.5 12.6 7.8", "o   14.5 8.5 3.2 1.8", "pillar_broken 9 8", "pillar_broken 20 8"),
					look('W', 8, "+h o 9 8.4 6.4 5", "+h o 20 11 6.6 5.2", "+h = 14.6 10 5 3", "star_post 12 7", "star_post 18 12"))),
			Map.entry("longtable", List.of(
					// one end of the table
					look('H', 7, "+h p 14.5 9.5 12.4 7.4", "long_table_laid_a 11 9", "long_table_laid_b 14 9", "long_table_laid_c 17 9", "table_chair 10 7", "table_chair 13 7", "table_chair 16 7", "table_chair 19 7"),
					// two tables for the overflow
					look('H', 6, "+h p 14.5 9.5 12.4 7.4", "h k 14.5 9 1.6 9", "long_table_dark 8 7", "long_table_dark 21 7", "long_table_mess 8 13", "long_table_mess 21 13"),
					look('H', 8, "+o . 14.5 9.5 12.6 7.8", "h p 14.5 8.5 6 3.2", "soup_pot 14 8", "barrel 11 7", "crate 18 7"))),
			Map.entry("storybook", List.of(
					// spilled ink
					look('H', 9, "+o s 14.5 9.5 12.6 7.8", "o ~ 8.4 7.5 2.8 1.7", "o ~ 21.4 11.5 3 1.7", "o ~ 20 5.5 2 1.1", "lost_page 12 11", "lost_page 17 7"),
					// between the lines
					look('H', 6, "+h s 14.5 9.5 12 7.4", "l _ 3 7 26 7 1", "l _ 3 11 26 11 1", "giant_book 9 5", "giant_book 20 5", "lost_page 10 9", "lost_page 19 13"))),
			Map.entry("dreamsea", List.of(
					look('~', 8, "+o s 14.5 9.5 11.6 6.8", "o ~ 14.5 8.5 2.6 1.7", "lily 3 4", "lily 26 5", "lily 4 16", "lily 25 16", "dream_bubble 8 6", "dream_bubble 21 12"),
					// sandbanks
					look('~', 8, "+o s 8.4 7.6 6.4 5", "+o s 21 8.4 6.4 5.2", "+o s 14.6 13.4 7.4 4.6", "+h s 14.5 9 5 2.4", "lighthouse_small 21 7", "lily 14 3", "lily 27 15"))),
			Map.entry("owlwood", List.of(
					// a fire somebody has left
					look('H', 11, "+o m 14.5 9.5 12.4 7.6", "o : 14.5 8.6 4.4 2.6", "campfire 14 8", "stump 11 8", "stump 18 8", "log 14 6"),
					look('H', 10, "+o m 9 9 7.4 6.6", "+o m 20.6 9.6 7.4 6.6", "+h m 14.5 10 5 5", "l : 3 13 27 7 2", "hunt_tree 9 6", "fern 7 11", "fern 22 12", "fern 12 13", "fern 18 6"))),
			Map.entry("midnight", List.of(
					// a street with the stalls shut
					look('W', 6, "+h = 14.5 9.5 12.6 6.8", "l _ 1 11 28 11 3", "night_stall 6 6", "night_stall 10 6", "night_stall 19 6", "night_stall 23 6", "lantern_string 8 8", "lantern_string 21 8"),
					// round the stage
					look('W', 8, "+o = 14.5 9.5 12.6 7.8", "h k 14.5 8.6 4 2", "auction_stage 14 8", "crate 9 6", "barrel 20 6"))),
			Map.entry("gulf", List.of(
					look(' ', 8, "+o o 14.5 9.5 12.4 7.6", "gulf_tooth 10 7", "gulf_tooth 19 7", "gulf_tooth 10 12", "gulf_tooth 19 12"),
					look(' ', 8, "+o o 8 8.4 6.4 5.6", "+o o 21 8.4 6.4 5.6", "+o o 14.6 13 7 4.8", "+h o 14.5 9 5 2.6", "lantern_lost 8 7", "lantern_lost 21 8"))),
			Map.entry("belly", List.of(
					look('W', 6, "+o u 14.5 9.5 12.6 7.8", "o ~ 8 8.5 2.6 1.7", "o ~ 21 11.5 2.7 1.7", "o ~ 19 5.5 2 1.1", "rib_arch 8 5", "rib_arch 14 5", "rib_arch 21 8"),
					look('W', 7, "+o u 14.5 9.5 12.6 7.8", "o ~ 14.5 8.5 3.2 1.8", "rib_arch 7 8", "rib_arch 22 8", "rib_arch 7 13", "rib_arch 22 13"))),
			Map.entry("nightmill", List.of(
					// between two belts
					look('W', 7, "+h p 14.5 9.5 12.6 7.4", "h o 14.5 9.5 12 1.6", "mill_belt 9 6", "mill_belt 20 13", "sack_pile 21 6", "crate 7 13"),
					look('W', 8, "+h p 14.5 9.5 12.6 7.4", "h o 14.5 9 4.4 3", "mill_wheel_still 14 8", "support_beam 9 6", "support_beam 20 6", "support_beam 9 13", "support_beam 20 13"))),
			Map.entry("wolfhour", List.of(
					look('H', 8, "+o : 9 8 7.4 6", "+o : 20 11 8 6.4", "+h : 14.5 10 5 4.4", "fence_h 7 6", "fence_h 8 6", "fence_h 9 6", "fence_h 20 13", "fence_h 21 13", "fence_h 22 13", "worry_sign_a 14 7", "worry_sign_b 22 8"),
					// a field that hasn't slept
					look('H', 8, "+o : 14.5 9.5 12.6 7.8", "l _ 15 18 8 9 1", "l _ 8 9 21 6 1", "h f 21 11 3.6 2.4", "h f 9 13 3 1.6", "sow fret_crop 18 9 24 13", "worry_tree 9 6"))),
			Map.entry("rimeglass", List.of(
					look('H', 9, "+o * 14.5 9.5 12.8 7.9", "o i 14.5 9.5 9.6 5.6", "star_ice_a 10 8", "star_ice_b 19 7", "star_ice_c 15 11", "star_ice_a 21 12", "star_ice_b 8 12"),
					look('H', 8, "+o * 14.5 9.5 12.6 7.8", "o i 8.4 8 3.6 2.4", "o i 21 11.4 3.6 2.4", "ice_spike 12 6", "ice_spike 17 6", "ice_spike 12 12", "ice_spike 18 12", "star_ice_c 8 8", "star_ice_a 21 11"))),
			Map.entry("choir", List.of(
					// a ledge
					look(' ', 9, "+o o 14.5 9.5 12.4 7.6", "o . 8 7 3.6 2.2", "o . 21 12 3.8 2.4", "bird_perch 11 5", "bird_perch 18 5", "nest 8 7", "nest 21 12"),
					look(' ', 8, "+o . 8 9 6.6 6.4", "+o . 21 9 6.6 6.4", "+h o 14.5 9.5 6 3.2", "+o . 15 14 4 3.4", "bird_perch 8 7", "bird_perch 21 7", "l o 15 18 15 9 2"),
					look('W', 9, "+o o 14.5 9.5 12.4 7.6", "o . 14.5 9 6 3.6", "note_stone 10 7", "note_stone 19 7", "note_stone 14 6"))),
			Map.entry("daybreak", List.of(
					look(' ', 6, "+o e 14.5 9.5 12.4 7.6", "l _ 15 18 15 1 3", "sun_obelisk 11 6", "sun_obelisk 19 6", "sun_obelisk 11 12", "sun_obelisk 19 12", "cloud_puff 7 8", "cloud_puff 23 10"),
					look(' ', 8, "+o e 14.5 9.5 12.6 7.8", "o   7.6 11.5 2.4 1.7", "o   21.6 6.5 2.4 1.7", "cloud_puff 12 6", "cloud_puff 18 12", "sun_obelisk 14 7"))));

	/** One of the places of this isle. Isles without any of their own get a plain clearing. */
	static Look of(RegionDef region, int pick) {
		List<Look> all = all(region);
		return all.get(Math.floorMod(pick, all.size()));
	}

	static List<Look> all(RegionDef region) {
		List<Look> all = ALL.get(region.id());
		return all != null ? all : List.of(look(region.arenaWall(), 14, "+o " + region.arenaFloor() + " 14.5 9.5 12.4 7.6"));
	}

	/** Draws the strokes of a place; whatever isn't a stroke is something to put there and comes back as "PROP X Y". */
	static List<String> draw(Look look, char[][] grid, boolean mirror, long seed) {
		List<String> pieces = new ArrayList<>();
		for (char[] row : grid) {
			java.util.Arrays.fill(row, look.rim);
		}
		for (String stroke : look.strokes) {
			// the ground can be a space, so it is taken by where it stands
			boolean adds = stroke.charAt(0) == '+';
			int at = adds ? 1 : 0;
			boolean shape = stroke.charAt(at + 1) == ' ' && "oehl".indexOf(stroke.charAt(at)) >= 0;
			if (!shape) {
				String[] p = stroke.split(" ");
				if (p[0].equals("sow")) {
					for (int y = Integer.parseInt(p[3]); y <= Integer.parseInt(p[5]); y++) {
						for (int x = Integer.parseInt(p[2]); x <= Integer.parseInt(p[4]); x++) {
							int tx = mirror ? W - 1 - x : x;
							if (ArenaMap.walkable(grid[y][tx])) {
								pieces.add(p[1] + " " + tx + " " + y);
							}
						}
					}
				} else {
					int x = Integer.parseInt(p[1]);
					pieces.add(p[0] + " " + (mirror ? W - 1 - x : x) + " " + p[2]);
				}
				continue;
			}
			char kind = stroke.charAt(at);
			char ground = stroke.charAt(at + 2);
			String[] p = stroke.substring(at + 4).trim().split(" ");
			float[] n = new float[p.length];
			for (int i = 0; i < n.length; i++) {
				n[i] = Float.parseFloat(p[i]);
			}
			for (int y = 0; y < H; y++) {
				for (int x = 0; x < W; x++) {
					int tx = mirror ? W - 1 - x : x;
					if ((adds || ArenaMap.walkable(grid[y][tx])) && inside(kind, n, x, y, seed)) {
						grid[y][tx] = ground;
					}
				}
			}
		}
		return pieces;
	}

	private static boolean inside(char kind, float[] n, int x, int y, long seed) {
		if (kind == 'l') {
			float dx = n[2] - n[0];
			float dy = n[3] - n[1];
			float t = Math.max(0, Math.min(1, ((x - n[0]) * dx + (y - n[1]) * dy) / (dx * dx + dy * dy)));
			return Math.hypot(x - n[0] - dx * t, y - n[1] - dy * t) <= n[4] / 2 + 0.05f;
		}
		float dx = (x - n[0]) / n[2];
		float dy = (y - n[1]) / n[3];
		return switch (kind) {
			case 'h' -> dx * dx * dx * dx * dx * dx + dy * dy * dy * dy * dy * dy < 1;
			case 'e' -> dx * dx + dy * dy < 1;
			// a wobbly edge so it reads as something that grew
			default -> dx * dx + dy * dy < 1 - 0.08f * (float) Math.sin(x * 1.7 + seed % 7) - 0.06f * (float) Math.cos(y * 2.3 + seed % 5);
		};
	}
}
