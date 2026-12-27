package dev.softwarevault.lanternbound.game.quest;

import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;

/**
 * Everything about SkyBlock that matters when a quest is handed out: who is asking, and what
 * the season and the mayor allow right now.
 *
 * @param me       what is known about the player
 * @param workshop whether Jerry's Workshop is open
 * @param diana    1 while Diana's burrows can be dug, 0 when they can't, -1 when nobody has said
 * @param nudge    the player's own wish for gentler (-1) or bolder (1) quests
 */
public record Sky(SkyProfile me, boolean workshop, int diana, int nudge) {
	/** How far above or below someone's own strength each rank reaches. */
	private static final int[] REACH = {-22, -8, 5, 15, 28};
	private static final int NUDGE = 14;

	/** For quests handed out before anything is known: everything stays as it was written. */
	public static Sky unknown() {
		return new Sky(new SkyProfile(), true, -1, 0);
	}

	/** How hard a job of this rank should be for this player, 0 to 100, or -1 when too little is known. */
	public int want(SkyProfile.Trade trade, Rank rank) {
		int strength = me.strength(trade);
		return strength < 0 ? -1 : Math.max(0, strength + REACH[rank.ordinal()] + nudge * NUDGE);
	}
}
