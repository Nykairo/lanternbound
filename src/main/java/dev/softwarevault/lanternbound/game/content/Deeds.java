package dev.softwarevault.lanternbound.game.content;

import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.data.Bounties;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.quest.Goal;

/**
 * Goals done down here rather than up in SkyBlock: patrols, wanted posters, pest control and
 * the odd errand. The keys match what the game reports (see Core.deed and its callers).
 */
final class Deeds {
	/** How each place is talked about: you walk on a stair, sit at a table, live in a town. */
	private static final Map<String, String> AT = Map.of(
			"gloaming", "on", "longtable", "at", "choir", "on", "daybreak", "on", "starfall", "on",
			"midnight", "at", "dreamsea", "on");
	/** Things that don't take an s. */
	private static final Set<String> UNCOUNTED = Set.of("Dust", "Twine", "Silk", "Down", "Lace", "Glass", "Hollowfolk", "Nothing");

	private Deeds() {
	}

	static String where(String region) {
		String name = Regions.get(region).name();
		if (name.startsWith("The ")) {
			name = "the " + name.substring(4);
		}
		return AT.getOrDefault(region, "in") + " " + name;
	}

	static String plural(String name, int n) {
		if (n == 1) {
			return name;
		}
		String last = name.substring(name.lastIndexOf(' ') + 1);
		if (UNCOUNTED.contains(last)) {
			return name;
		}
		if (name.endsWith("y") && !name.endsWith("ey")) {
			return name.substring(0, name.length() - 1) + "ies";
		}
		if (name.endsWith("x") || name.endsWith("ch") || name.endsWith("sh") || name.endsWith("s")) {
			return name + "es";
		}
		return name + "s";
	}

	static Goal patrols(String region, int n) {
		return Goal.deed("patrol@" + region, n, "Win " + n + " patrol" + (n == 1 ? "" : "s") + " " + where(region));
	}

	/** Hard patrols, or Nightwatches, which count too. */
	static Goal hardPatrols(String region, int n) {
		return Goal.deed("patrol+1@" + region, n, "Win " + n + " Hard patrol" + (n == 1 ? "" : "s") + " or tougher " + where(region));
	}

	static Goal nightwatches(String region, int n) {
		return Goal.deed("patrol+2@" + region, n, "Stand " + n + " Nightwatch" + (n == 1 ? "" : "es") + " " + where(region));
	}

	static Goal anyPatrols(int n) {
		return Goal.deed("patrol", n, "Win " + n + " patrols anywhere");
	}

	static Goal hunt(String foe, int n) {
		return Goal.deed("kill:" + foe, n, "Defeat " + n + " " + plural(Enemies.get(foe).name(), n));
	}

	static Goal huntIn(String region, int n) {
		return Goal.deed("kill@" + region, n, "Defeat " + n + " foes on patrol " + where(region));
	}

	static Goal elites(String region, int n) {
		return Goal.deed("elite@" + region, n, "Defeat " + n + " elite foe" + (n == 1 ? "" : "s") + " " + where(region));
	}

	/** A wanted poster: the foe only turns up on that region's patrols while somebody's asked for it. */
	static Goal wanted(String bounty) {
		Bounties.BountyDef b = Bounties.get(bounty);
		return Goal.deed("bounty:" + bounty, 1, "Bring down " + b.name() + ", on patrol " + where(b.region()));
	}

	static Goal gather(String item, int n) {
		return Goal.deed("loot:" + item, n, "Gather " + n + " " + plural(Items.get(item).name(), n) + " on patrol");
	}

	/** Something the story reports, like a postcard written or a recipe given. */
	static Goal errand(String key, String text) {
		return Goal.deed(key, 1, text);
	}

	static Goal errand(String key, int n, String text) {
		return Goal.deed(key, n, text);
	}
}
