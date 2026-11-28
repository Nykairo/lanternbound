package dev.softwarevault.lanternbound.game.skyblock;

import java.util.Locale;

/** SkyBlock skills and the XP each level costs. */
public enum Skill {
	FARMING("Farming", 60, Table.DEFAULT),
	MINING("Mining", 60, Table.DEFAULT),
	COMBAT("Combat", 60, Table.DEFAULT),
	FORAGING("Foraging", 54, Table.DEFAULT),
	FISHING("Fishing", 50, Table.DEFAULT),
	ENCHANTING("Enchanting", 60, Table.DEFAULT),
	ALCHEMY("Alchemy", 50, Table.DEFAULT),
	TAMING("Taming", 60, Table.DEFAULT),
	CARPENTRY("Carpentry", 50, Table.DEFAULT),
	RUNECRAFTING("Runecrafting", 25, Table.RUNECRAFTING),
	SOCIAL("Social", 25, Table.SOCIAL),
	HUNTING("Hunting", 25, Table.DEFAULT);

	public final String label;
	public final int cap;
	private final long[] perLevel;

	Skill(String label, int cap, long[] perLevel) {
		this.label = label;
		this.cap = cap;
		this.perLevel = perLevel;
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
