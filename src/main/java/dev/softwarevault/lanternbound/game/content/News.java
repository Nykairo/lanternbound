package dev.softwarevault.lanternbound.game.content;

import java.util.List;

/** What is new since last time, as a little book on the title page. */
public final class News {
	private News() {
	}

	/** @param face whose picture goes under the words, or an empty string */
	public record Item(String heading, String text, String face) {
	}

	public static final String TITLE = "Everybody has a story";

	public static final List<Item> ITEMS = List.of(
			new Item("Everybody has a story",
					"Five long stories have begun in the sky. Something steals the post, and it honks. Ama wants to walk one last round. And there is an isle that nobody remembers.\n\n"
							+ "They begin when somebody has something on their mind, and they go on for a good while. The Stories page in the menu knows them all, and what comes next.",
					"tamsin"),
			new Item("It happens in front of you",
					"The story is the one you know. But now people walk over to each other, get a fright, look away and run. The great ones step out into their own scenes, and every chapter begins with a card of its isle.\n\n"
							+ "Half told is told again: whoever closes the game in the middle of a talk comes back to that talk.",
					"odile"),
			new Item("The isles wake up",
					"Where a lantern has gone out, an isle is grey and hushed. Light it, and you can watch the colour come back, and the hens, the frogs and the people.\n\n"
							+ "Every isle has an air and a sound of its own. The second half of the story has been built again from the ground up.",
					"bramble"),
			new Item("Out on patrol",
					"There are sixty-five places to fight in now, and you never get the same one twice running. Foes walk round a pond instead of against it.\n\n"
							+ "And halfway through, something may turn up that nobody planned for. If it honks, let it.",
					"brin"),
			new Item("Close one!",
					"Roll at the very last moment, right through a blow, and your next swing lands twice as well.\n\n"
							+ "Whoever loses to one of the great foes is told what to do differently. The longest fights have become shorter, and sharper.",
					"garran"),
			new Item("Small comforts",
					"Hold the talk key to hurry through what you have heard before. Pin a quest in the log to keep it on the screen. Turn music and sounds up and down in the settings.\n\n"
							+ "And once somebody has put the post in order, a letter comes for you every day.",
					"posy"));
}
