package dev.softwarevault.lanternbound.game.content;

import java.util.List;

/** What is new since last time, as a little book on the title page. */
public final class News {
	private News() {
	}

	/** @param face whose picture goes under the words, or an empty string */
	public record Item(String heading, String text, String face) {
	}

	public static final String TITLE = "Drawn anew";

	public static final List<Item> ITEMS = List.of(
			new Item("Drawn anew",
					"Somebody has gone through every picture in the game with a very fine pencil. It is the same world with the same people in it, and now you can see their buttons.\n\n"
							+ "Nothing has moved. Your stories go on exactly where you left them.",
					"posy"),
			new Item("Everybody you meet",
					"People have hands, light on their hair and a walk of six steps, and so do you. On their portraits they wear what they wear in the street.\n\n"
							+ "Look at the animal folk when they talk to you. Some of them have combed their fur for this.",
					"kettlebell"),
			new Item("Everything you fight",
					"The small foes walk instead of sliding. A wyrmling is a dragon now, a crow has feathers, and an old lamppost has had enough of its corner.\n\n"
							+ "The great ones have been gone over as well, and there is room for their wings now. Mind the wings.",
					"brin"),
			new Item("Every isle",
					"Trees have boughs, bark and roots, and no two of them grow alike. Hedges are made of leaves, and the leaves take on the colour of the place.\n\n"
							+ "The twelve gates of the night look like the hours they stand for, and islands hang on real rock.",
					"rue"),
			new Item("In your hands",
					"The notice board is cork in a wooden frame. Books are bound in leather. And a letter comes on whatever somebody had lying about: torn paper, a piece of a sack, a slab of stone.\n\n"
							+ "One of them is a leaf.",
					"grandmother"),
			new Item("Over the door",
					"The name of the game is cut out of lamplight now. Look at the O. It is a lantern, and somebody has lit it.\n\n"
							+ "There are heaps of cloud under it and a whole town asleep on a rock. It comes past every few minutes.",
					"odile"));
}
