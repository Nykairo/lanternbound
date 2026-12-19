package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.skyblock.Festival;

/**
 * Dresses the isles for whatever the sky is celebrating: the weather to go with it, and a little
 * something beside every street lamp in the towns. Nothing here is solid, so a pumpkin can never
 * block a road, and all of it goes away again with the region.
 */
public final class Festoons {
	/** Out in the open air, where the weather can reach. */
	private static final Set<String> OUTDOORS = Set.of("hearthstead", "lanternvale", "haybarrow", "whisperwood", "lunewild",
			"silkthorn", "mirefen");
	/** Places with street lamps worth dressing up. */
	private static final Set<String> TOWNS = Set.of("hearthstead", "lanternvale", "haybarrow");
	private static final Set<String> LAMPS = Set.of("lamp", "lamp_hang");

	private Festoons() {
	}

	/** Whether this place joins in at all. */
	public static boolean festive(String region) {
		return OUTDOORS.contains(region);
	}

	/**
	 * @param fair Foxy's year-long fair, which only Lanternvale holds
	 * @return what the banner should add on arrival, or null for nothing
	 */
	public static Festival dress(Level level, Atlas atlas, String region, List<Festival> on, boolean fair) {
		level.festAir = "";
		level.festExtra = "";
		if (!OUTDOORS.contains(region)) {
			return null;
		}
		boolean spooky = on.contains(Festival.SPOOKY);
		boolean winter = on.contains(Festival.WINTER);
		boolean party = on.contains(Festival.NEW_YEAR);
		level.festAir = winter ? "snow" : spooky ? "leaves" : "";
		if (party) {
			level.festExtra = level.map.dark > 0.2f || level.night ? "fireworks" : "confetti";
		} else if (spooky) {
			level.festExtra = "bats";
		} else if (fair && region.equals("lanternvale")) {
			level.festExtra = "confetti";
		}
		if (TOWNS.contains(region)) {
			List<PropInstance> lamps = new ArrayList<>();
			for (PropInstance p : level.props) {
				if (LAMPS.contains(p.def.name())) {
					lamps.add(p);
				}
			}
			int i = 0;
			for (PropInstance lamp : lamps) {
				if (spooky) {
					put(level, atlas, "pumpkin_lantern", lamp.x + 10, lamp.y + 1);
				}
				if (winter) {
					put(level, atlas, i % 3 == 2 ? "snowman_small" : "gift_small", lamp.x - 10, lamp.y + 1);
				}
				if (party || fair && region.equals("lanternvale")) {
					put(level, atlas, "bunting", lamp.x + (spooky ? -10 : 10), lamp.y);
				}
				i++;
			}
		}
		for (Festival f : on) {
			if (f != Festival.ZOO || region.equals("lanternvale")) {
				return f;
			}
		}
		return null;
	}

	private static void put(Level level, Atlas atlas, String prop, float x, float y) {
		// beside the lamp if the ground is open there, otherwise not at all
		if (level.blocked(x, y - 2, 3, false)) {
			return;
		}
		level.addProp(atlas, Props.get(prop), x, y);
	}
}
