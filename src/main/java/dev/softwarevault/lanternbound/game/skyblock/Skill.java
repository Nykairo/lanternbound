package dev.softwarevault.lanternbound.game.skyblock;

import java.util.List;
import java.util.Locale;

/** SkyBlock skills, how far each one goes and the XP each level costs. */
public enum Skill {
	FARMING("Farming", 50, 60, Table.DEFAULT),
	MINING("Mining", 60, Table.DEFAULT),
	COMBAT("Combat", 60, Table.DEFAULT),
	FORAGING("Foraging", 50, 57, Table.DEFAULT),
	FISHING("Fishing", 50, Table.DEFAULT),
	ENCHANTING("Enchanting", 60, Table.DEFAULT),
	ALCHEMY("Alchemy", 50, Table.DEFAULT),
	TAMING("Taming", 50, 60, Table.DEFAULT),
	CARPENTRY("Carpentry", 50, Table.DEFAULT),
	RUNECRAFTING("Runecrafting", 25, Table.RUNECRAFTING),
	SOCIAL("Social", 25, Table.SOCIAL),
	HUNTING("Hunting", 50, Table.DEFAULT);

	/** The skills SkyBlock counts towards a player's skill average, and quests with "any skill" go by. */
	public static final List<Skill> MAIN = List.of(FARMING, MINING, COMBAT, FORAGING, FISHING, ENCHANTING, ALCHEMY, TAMING, HUNTING, CARPENTRY);

	public final String label;
	/** Where the skill ends for everyone who hasn't had its limit raised. */
	public final int baseCap;
	/** The highest level there is. */
	public final int cap;
	private final long[] perLevel;

	Skill(String label, int cap, long[] perLevel) {
		this(label, cap, cap, perLevel);
	}

	Skill(String label, int baseCap, int cap, long[] perLevel) {
		this.label = label;
		this.baseCap = baseCap;
		this.cap = cap;
		this.perLevel = perLevel;
	}

	/** True for skills whose limit has to be raised by hand in SkyBlock, from {@link #baseCap} towards {@link #cap}. */
	public boolean raisable() {
		return cap > baseCap;
	}

	public static Skill byLabel(String label) {
		String l = label.trim().toLowerCase(Locale.ROOT);
		for (Skill s : values()) {
			if (s.label.toLowerCase(Locale.ROOT).equals(l)) {
				return s;
			}
		}
		return null;
	}

	/** All the XP it takes to reach a level from nothing. */
	public long totalFor(int level) {
		long sum = 0;
		for (int i = 0; i < Math.min(level, Math.min(cap, perLevel.length)); i++) {
			sum += perLevel[i];
		}
		return sum;
	}

	/** The level an amount of XP is good for, not counting any limit below {@link #cap}. */
	public int levelFor(double xp) {
		int level = 0;
		double left = xp;
		while (level < Math.min(cap, perLevel.length) && left >= perLevel[level]) {
			left -= perLevel[level++];
		}
		return level;
	}

	/** XP needed to go from {@code level} to {@code level + 1}. Maxed skills use the last step. */
	public long needFrom(int level) {
		int next = Math.max(1, Math.min(level + 1, Math.min(cap, perLevel.length)));
		return perLevel[next - 1];
	}

	/**
	 * Works out the current level from the "needed" number Hypixel prints in the action bar,
	 * e.g. 5,000 needed means level 10. Returns -1 if the number fits no level.
	 */
	public int levelFromNeed(long need) {
		if (need <= 0) {
			return cap;
		}
		int best = -1;
		long bestDiff = Long.MAX_VALUE;
		for (int i = 0; i < Math.min(cap, perLevel.length); i++) {
			long diff = Math.abs(perLevel[i] - need);
			// abbreviated values like "1.2M" are rounded, so allow a little slack
			if (diff < bestDiff && diff <= Math.max(1, perLevel[i] / 40)) {
				bestDiff = diff;
				best = i;
			}
		}
		return best;
	}

	private static final class Table {
		static final long[] DEFAULT = {
				50, 125, 200, 300, 500, 750, 1_000, 1_500, 2_000, 3_500,
				5_000, 7_500, 10_000, 15_000, 20_000, 30_000, 50_000, 75_000, 100_000, 200_000,
				300_000, 400_000, 500_000, 600_000, 700_000, 800_000, 900_000, 1_000_000, 1_100_000, 1_200_000,
				1_300_000, 1_400_000, 1_500_000, 1_600_000, 1_700_000, 1_800_000, 1_900_000, 2_000_000, 2_100_000, 2_200_000,
				2_300_000, 2_400_000, 2_500_000, 2_600_000, 2_750_000, 2_900_000, 3_100_000, 3_400_000, 3_700_000, 4_000_000,
				4_300_000, 4_600_000, 4_900_000, 5_200_000, 5_500_000, 5_800_000, 6_100_000, 6_400_000, 6_700_000, 7_000_000};
		static final long[] RUNECRAFTING = {
				50, 100, 125, 160, 200, 250, 315, 400, 500, 625,
				785, 1_000, 1_250, 1_600, 2_000, 2_465, 3_125, 4_000, 5_000, 6_200,
				7_800, 9_800, 12_200, 15_300, 19_050};
		static final long[] SOCIAL = {
				50, 100, 150, 250, 500, 750, 1_000, 1_250, 1_500, 2_000,
				2_500, 3_000, 3_750, 4_500, 6_000, 8_000, 10_000, 12_500, 15_000, 20_000,
				25_000, 30_000, 35_000, 40_000, 50_000};
	}
}
