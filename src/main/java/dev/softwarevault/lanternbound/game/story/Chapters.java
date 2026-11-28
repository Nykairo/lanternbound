package dev.softwarevault.lanternbound.game.story;

/** Chapter names, shown on title cards, the pause menu and the save slots. */
public final class Chapters {
	private static final String[] NAMES = {
			"Prologue: The Fallen Lantern",
			"I. The Town That Hums",
			"II. Fields That Forgot",
			"III. The Memory Trees",
			"IV. The Weaver's Knot",
			"V. The Cold Forge",
			"VI. The Drowned Bell",
			"VII. One Last Flame",
			"VIII. The Lamplighters' Rest",
			"IX. Where Light Leaks",
			"X. A Tear in Time",
			"XI. The Last Sunset",
			"Epilogue: Lanterns Over Hearthstead"};

	private Chapters() {
	}

	public static String name(int chapter) {
		return NAMES[Math.max(0, Math.min(NAMES.length - 1, chapter))];
	}

	public static int count() {
		return NAMES.length;
	}
}
