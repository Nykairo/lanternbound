package dev.softwarevault.lanternbound.game.skyblock;

/**
 * Something that happened in SkyBlock that quests can count. Every event remembers the
 * island it happened on so quests can be tied to places.
 */
public sealed interface SbEvent {
	Island island();

	/**
	 * XP gained in a skill. {@code count} is how many separate gains it covers (kills, catches,
	 * blocks); {@code area} is the zone the sidebar showed at the time, like "Graveyard".
	 */
	record SkillXp(Island island, Skill skill, double amount, int count, int level, String area) implements SbEvent {
		public SkillXp(Island island, Skill skill, double amount, int count, int level) {
			this(island, skill, amount, count, level, "");
		}
	}

	record SkillLevelUp(Island island, Skill skill, int level) implements SbEvent {
	}

	/** {@code boss} is the slayer line, e.g. "Revenant Horror"; tier 0 when unknown. */
	record SlayerKill(Island island, String boss, int tier) implements SbEvent {
	}

	/** floor like "F5", "M3" or "E"; empty when the scoreboard never showed it. */
	record DungeonClear(Island island, String floor) implements SbEvent {
	}

	record DungeonScore(Island island, String floor, int score, String rank) implements SbEvent {
	}

	/** {@code area} is the zone it was finished in, empty when the sidebar hadn't named one. */
	record Commission(Island island, String name, String area) implements SbEvent {
		public Commission(Island island, String name) {
			this(island, name, "");
		}
	}

	record Visitor(Island island, String name, String rarity) implements SbEvent {
	}

	record SeaCreature(Island island, String name, Rarity rarity) implements SbEvent {
	}

	record TrophyFish(Island island, String name, String tier) implements SbEvent {
	}

	/** tier: 1 RARE DROP, 2 VERY RARE, 3 CRAZY RARE, 4 INSANE / PRAY TO RNGESUS, 0 pet drop. */
	record RareDrop(Island island, int tier, String text) implements SbEvent {
	}

	record SoulFound(Island island, boolean enigma) implements SbEvent {
	}

	record DragonKill(Island island, String dragon) implements SbEvent {
	}

	record KuudraKill(Island island, int tier) implements SbEvent {
	}

	record PestKill(Island island, String pest) implements SbEvent {
	}

	record GoldenGoblin(Island island) implements SbEvent {
	}

	record Burrow(Island island) implements SbEvent {
	}

	record IslandEnter(Island island) implements SbEvent {
	}

	/** Walked into a named zone of an island, like "Dark Thicket" in the Park. */
	record AreaEnter(Island island, String area) implements SbEvent {
	}

	/** A pet came out up there, like "Golden Dragon"; an empty name means it was put away. */
	record PetOut(Island island, String name) implements SbEvent {
	}

	/** The player died up there. {@code cause} is the line after "You", like "fell into the void." */
	record Death(Island island, String cause) implements SbEvent {
	}

	/** All the coins the game shows: the purse, plus the bank when the tab list has it. Sent now and then. */
	record Coins(Island island, long total) implements SbEvent {
	}

	enum Rarity {
		COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC
	}
}
