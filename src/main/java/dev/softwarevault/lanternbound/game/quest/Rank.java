package dev.softwarevault.lanternbound.game.quest;

import dev.softwarevault.lanternbound.game.gfx.Colors;

/** Quest difficulty. Rewards climb faster than effort so the hard ones feel worth it. */
public enum Rank {
	EASY("Easy", 1, Colors.RANK_EASY, 50, 25),
	MEDIUM("Medium", 2, Colors.RANK_MEDIUM, 140, 70),
	HARD("Hard", 3, Colors.RANK_HARD, 340, 170),
	BRUTAL("Brutal", 4, Colors.RANK_BRUTAL, 900, 450),
	IMPOSSIBLE("Impossible", 5, Colors.RANK_IMPOSSIBLE, 2800, 1400);

	public final String label;
	public final int stars;
	public final int color;
	public final int exp;
	public final int glimmers;

	Rank(String label, int stars, int color, int exp, int glimmers) {
		this.label = label;
		this.stars = stars;
		this.color = color;
		this.exp = exp;
		this.glimmers = glimmers;
	}

	/** Five star characters, filled up to this rank. */
	public String starString() {
		StringBuilder sb = new StringBuilder();
		for (int i = 1; i <= 5; i++) {
			sb.append(i <= stars ? '★' : '☆');
		}
		return sb.toString();
	}
}
