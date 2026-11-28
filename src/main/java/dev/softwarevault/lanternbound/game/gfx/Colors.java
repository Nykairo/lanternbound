package dev.softwarevault.lanternbound.game.gfx;

import java.util.Map;

/** UI colors, all ARGB. Kept in step with tools/art/palette.py. */
public final class Colors {
	private Colors() {
	}

	public static final int INK = 0xFF1B1426;
	public static final int SHADOW = 0xFF120D1C;
	public static final int NIGHT = 0xFF221C3A;
	public static final int PANEL = 0xFF2C2140;
	public static final int PANEL_LIGHT = 0xFF3D2F57;
	public static final int TEXT = 0xFFF4EEDC;
	public static final int TEXT_DIM = 0xFFA7A0B8;
	public static final int TEXT_FAINT = 0xFF6E6884;
	public static final int GOLD = 0xFFF6B93B;
	public static final int GOLD_LIGHT = 0xFFFFE07A;
	public static final int GOLD_DARK = 0xFFB25A17;
	public static final int RED = 0xFFD14A46;
	public static final int RED_LIGHT = 0xFFEF7F62;
	public static final int GREEN = 0xFF7CB54F;
	public static final int GREEN_LIGHT = 0xFFB4D86B;
	public static final int BLUE = 0xFF62B6DF;
	public static final int BLUE_DARK = 0xFF23649A;
	public static final int VIOLET = 0xFFA87FD0;
	public static final int TEAL = 0xFF71D5C2;
	public static final int STILL = 0xFFA7A5B3;
	public static final int PINK = 0xFFE486AD;
	public static final int ORANGE = 0xFFF5862A;
	public static final int WHITE = 0xFFFFFFFF;

	// quest ranks
	public static final int RANK_EASY = 0xFF8FD36B;
	public static final int RANK_MEDIUM = 0xFF62B6DF;
	public static final int RANK_HARD = 0xFFF6B93B;
	public static final int RANK_BRUTAL = 0xFFEF7F62;
	public static final int RANK_IMPOSSIBLE = 0xFFC88BFF;

	private static final Map<String, Integer> NAMED = Map.ofEntries(
			Map.entry("gold", GOLD), Map.entry("red", RED_LIGHT), Map.entry("green", GREEN_LIGHT),
			Map.entry("blue", BLUE), Map.entry("violet", VIOLET), Map.entry("teal", TEAL),
			Map.entry("still", STILL), Map.entry("pink", PINK), Map.entry("orange", ORANGE),
			Map.entry("dim", TEXT_DIM), Map.entry("white", WHITE), Map.entry("text", TEXT));

	public static Integer named(String name) {
		return NAMED.get(name);
	}

	public static int alpha(int argb, int alpha) {
		return (alpha << 24) | (argb & 0xFFFFFF);
	}
}
