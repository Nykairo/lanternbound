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
 * @param ambience   what drifts through the air there, one of the kinds in Ambience or several joined with a plus; none for nothing
 * @param arena      patrol arena style: floor terrain char, wall terrain char, obstacle props
 * @param page       which painting of the world map shows it: 0 the sky, 1 the Night Road, -1 none
 * @param shownAs    the region whose spot on the map stands for it: itself, or the one it lies inside
 */
public record RegionDef(
		String id, String name, String tagline, Set<Island> islands,
		int level, List<String> foes, String elite,
		String music, String ambience, int mapX, int mapY,
		char arenaFloor, char arenaWall, List<String> arenaProps, String set, boolean side, int page, String shownAs) {

	/** True for the places of the second act, under the world. */
	public boolean below() {
		return page == 1 || page < 0;
	}

	/** True for a room inside somewhere else, like the house at Hearthstead. */
	public boolean indoors() {
		return page == 0 && !shownAs.equals(id);
	}
}
