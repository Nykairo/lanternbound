package dev.softwarevault.lanternbound.game.data;

import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.skyblock.Island;

/**
 * A place in the Underisles and the SkyBlock islands it mirrors. Quests posted on its
 * notice board ask for deeds on those islands.
 *
 * @param level      patrol level for Patrol I (II and III add 3 and 6), 0 = follows the hero
 * @param mapX       position on the world map, in map pixels
 * @param ambience   particles drifting over the region: fireflies, snow, ash, motes, spores, bubbles, petals, none
 * @param arena      patrol arena style: floor terrain char, wall terrain char, obstacle props
 */
public record RegionDef(
		String id, String name, String tagline, Set<Island> islands,
		int level, List<String> foes, String elite,
		String music, String ambience, int mapX, int mapY,
		char arenaFloor, char arenaWall, List<String> arenaProps, String set, boolean side) {
}
