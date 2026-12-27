package dev.softwarevault.lanternbound.game.skyblock;

import java.util.Locale;

/** SkyBlock islands, matched against the tab list's "Area:" / "Dungeon:" line. */
public enum Island {
	PRIVATE_ISLAND("Private Island", "private island", "your island"),
	HUB("Hub", "hub"),
	FARMING_ISLANDS("The Farming Islands", "farming islands", "the farming islands", "the barn", "mushroom desert"),
	GARDEN("Garden", "garden"),
	PARK("The Park", "the park", "park"),
	GALATEA("Galatea", "galatea", "moonglade marsh"),
	TORRHUS("Torrhus Canyon", "torrhus canyon"),
	SAFARI("Safari", "safari", "critter safari"),
	SPIDERS_DEN("Spider's Den", "spider's den", "spiders den"),
	END("The End", "the end"),
	CRIMSON_ISLE("Crimson Isle", "crimson isle"),
	KUUDRA("Kuudra", "kuudra", "kuudra's hollow"),
	/** The first mining island; it was called the Gold Mine until December 2026. */
	GOLEMFORGE("Golemforge", "golemforge", "gold mine"),
	DEEP_CAVERNS("Deep Caverns", "deep caverns"),
	DWARVEN_MINES("Dwarven Mines", "dwarven mines"),
	CRYSTAL_HOLLOWS("Crystal Hollows", "crystal hollows"),
	MINESHAFT("Glacite Mineshaft", "mineshaft", "glacite mineshaft", "glacite mineshafts"),
	BACKWATER_BAYOU("Backwater Bayou", "backwater bayou"),
	LOTUS_ATOLL("Lotus Atoll", "lotus atoll"),
	DUNGEON_HUB("Dungeon Hub", "dungeon hub"),
	DUNGEON("The Catacombs", "catacombs", "the catacombs", "dungeon"),
	WINTER("Jerry's Workshop", "jerry's workshop", "jerry workshop"),
	RIFT("The Rift", "the rift", "rift"),
	DARK_AUCTION("Dark Auction", "dark auction"),
	UNKNOWN("Somewhere");

	public final String label;
	private final String[] names;

	Island(String label, String... names) {
		this.label = label;
		this.names = names;
	}

	/** "on the Hub", "in the Dwarven Mines" and so on, for quest text. */
	public String where() {
		return switch (this) {
			case PRIVATE_ISLAND -> "on your Private Island";
			case HUB -> "on the Hub";
			case FARMING_ISLANDS -> "on the Farming Islands";
			case GARDEN -> "in your Garden";
			case PARK -> "in the Park";
			case GALATEA -> "in Galatea";
			case TORRHUS -> "in Torrhus Canyon";
			case SAFARI -> "on the Safari";
			case SPIDERS_DEN -> "in the Spider's Den";
			case END -> "in the End";
			case CRIMSON_ISLE -> "on the Crimson Isle";
			case KUUDRA -> "in Kuudra's Hollow";
			case GOLEMFORGE -> "in the Golemforge";
			case DEEP_CAVERNS -> "in the Deep Caverns";
			case DWARVEN_MINES -> "in the Dwarven Mines";
			case CRYSTAL_HOLLOWS -> "in the Crystal Hollows";
			case MINESHAFT -> "in a Glacite Mineshaft";
			case BACKWATER_BAYOU -> "in the Backwater Bayou";
			case LOTUS_ATOLL -> "on the Lotus Atoll";
			case DUNGEON_HUB -> "in the Dungeon Hub";
			case DUNGEON -> "in the Catacombs";
			case WINTER -> "in Jerry's Workshop";
			case RIFT -> "in the Rift";
			case DARK_AUCTION -> "at the Dark Auction";
			case UNKNOWN -> "anywhere";
		};
	}

	/** Matches the island name Hypixel shows, ignoring case and stray symbols. */
	public static Island fromAreaName(String raw) {
		if (raw == null) {
			return UNKNOWN;
		}
		String n = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z' ]", " ").replaceAll("\\s+", " ").trim();
		for (Island island : values()) {
			for (String name : island.names) {
				if (n.equals(name)) {
					return island;
				}
			}
		}
		// tolerate decorations Hypixel sometimes appends, like "Garden Guest"
		for (Island island : values()) {
			for (String name : island.names) {
				if (n.startsWith(name + " ")) {
					return island;
				}
			}
		}
		return UNKNOWN;
	}
}
