package dev.softwarevault.lanternbound.game.content;

import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * Lanternvale's statue of the hero. It goes up when the purse up in SkyBlock first passes a
 * million coins and gets grander at ten million, a hundred million and a billion: wood,
 * stone, bronze, then gold. It never comes down again, whatever happens to the purse later.
 */
public final class Statue {
	public static final long[] AT = {0, 1_000_000L, 10_000_000L, 100_000_000L, 1_000_000_000L};
	public static final String[] MATERIAL = {"", "wood", "stone", "bronze", "gold"};

	private Statue() {
	}

	/** Which statue a purse this full earns: 0 for none yet, up to 4 for gold. */
	public static int tier(long coins) {
		int t = 0;
		for (int i = 1; i < AT.length; i++) {
			if (coins >= AT[i]) {
				t = i;
			}
		}
		return t;
	}

	/** The statue that stands in Lanternvale right now, 0 for none. */
	public static int standing(SaveGame save) {
		String mark = save.world.marks.get("statue");
		return mark != null && mark.matches("[1-4]") ? mark.charAt(0) - '0' : 0;
	}

	/** The words on the plinth. */
	public static String plaque(int tier, String name) {
		return switch (clamp(tier)) {
			case 1 -> "To " + name + ", who once had a million coins up in the sky. Carved by grateful neighbours, out of a fence.";
			case 2 -> name + ", in stone. Ten million coins, and still says hello to everybody.";
			case 3 -> name + ", in bronze. A hundred million coins. The pigeons are honoured.";
			case 4 -> name + ", in gold, which seemed only fair. One billion coins. Please do not lick the statue.";
			default -> "";
		};
	}

	/** What the crier says when it goes up or changes. */
	public static String news(int tier) {
		return switch (clamp(tier)) {
			case 1 -> "Lanternvale has carved a statue of you!";
			case 2 -> "Your statue is stone now. Very solid.";
			case 3 -> "Your statue has been cast in bronze!";
			case 4 -> "Your statue is solid gold. Of course it is.";
			default -> "";
		};
	}

	private static int clamp(int tier) {
		return Math.max(0, Math.min(4, tier));
	}
}
