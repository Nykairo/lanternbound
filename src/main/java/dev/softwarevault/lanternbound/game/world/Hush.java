package dev.softwarevault.lanternbound.game.world;

import java.util.Map;
import java.util.Set;

/**
 * The grey hush over the first isles. Until a place's lantern burns again it hangs over everything there except
 * right around the hero's own light: the great forge is cold, the wheat never ripens, nobody has lit a lamp.
 * The moment the lantern is lit it goes, from where the hero stands to the last corner, and what was cold is warm.
 */
public final class Hush {
	/** What it is made of nearly everywhere. */
	static final int GREY = 0xFF9290AC;

	/**
	 * @param colour grey, but for the one place where it's the light of an evening that won't end
	 * @param grey   how thick it is, 0 to 1
	 * @param dark   how much darker the place is than it will be afterwards
	 * @param before what stands in for a thing until then, by name
	 * @param after  what a thing turns into for good
	 * @param pale   things that have lost their colours until then
	 */
	public record Look(int colour, float grey, float dark, Map<String, String> before, Map<String, String> after, Set<String> pale) {
	}

	private static final Map<String, Look> LOOKS = Map.ofEntries(
			Map.entry("lanternvale", look(0.16f, 0.05f, Map.of("great_lantern", "great_lantern_low", "lamp", "lamp_cold"))),
			Map.entry("haybarrow", look(0.17f, 0, Map.of("wheat", "wheat_green", "lamp", "lamp_cold"))),
			Map.entry("whisperwood", new Look(GREY, 0.2f, 0.06f, Map.of("tree_grandmother", "tree_grandmother"),
					Map.of("tree_grandmother", "tree_grandmother_lit"), Set.of("flowers_b"))),
			Map.entry("silkthorn", look(0.12f, 0.1f, Map.of("silk_lantern", "silk_lantern_cold"))),
			Map.entry("anvilheart", look(0.12f, 0.12f, Map.of("great_forge", "great_forge_cold"))),
			Map.entry("mirefen", look(0.2f, 0.05f, Map.of("lamp", "lamp_cold"))),
			Map.entry("cinder", new Look(GREY, 0.12f, 0.06f, Map.of("brazier", "brazier_low"), Map.of("brazier", "brazier_white"), Set.of())),
			Map.entry("ossuary", look(0.16f, 0.08f, Map.of("lamp", "lamp_cold"))),
			Map.entry("starfall", new Look(GREY, 0.14f, 0, Map.of("obelisk", "obelisk"), Map.of("obelisk", "obelisk_lit"), Set.of())),
			Map.entry("seam", new Look(GREY, 0.16f, 0, Map.of("rift_tear", "rift_tear"), Map.of("rift_tear", "rift_stitched"), Set.of())),
			Map.entry("lunewild", new Look(GREY, 0.2f, 0.06f, Map.of(), Map.of(), Set.of("mushroom_glow", "fern"))),
			Map.entry("prismdeep", new Look(GREY, 0.2f, 0.05f, Map.of(), Map.of(), Set.of("crystal_violet", "crystal_l", "crystal_s", "tree_crystal"))),
			Map.entry("frostbell", look(0.15f, 0.06f, Map.of("snow_house", "snow_house_dark"))),
			Map.entry("stillcourt", new Look(0xFFFF9440, 0.22f, 0, Map.of("tree_still", "tree_still"), Map.of("tree_still", "tree_fruit"), Set.of())));

	private Hush() {
	}

	private static Look look(float grey, float dark, Map<String, String> before) {
		return new Look(GREY, grey, dark, before, Map.of(), Set.of());
	}

	/** What a place looks like before and after, or null where there never was a hush. */
	public static Look of(String map) {
		return LOOKS.get(map);
	}

	public static Set<String> places() {
		return LOOKS.keySet();
	}
}
