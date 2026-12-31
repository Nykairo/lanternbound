package dev.softwarevault.lanternbound.game.content;

import java.util.List;

/**
 * The six lamplighters of the brass story. Each of them never got to the end of a round, forty
 * years ago, and walks the last bit of it with the hero: one patrol in their own place, with three
 * lamps to light between the waves.
 */
public final class Ghosts {
	/**
	 * @param id     who, as an npc; winning the patrol sets the flag "ghost.ID"
	 * @param region where the round was
	 * @param quest  the quest it belongs to
	 * @param when   the flag that says they are ready to go
	 * @param cold   what one of their lamps looks like before
	 * @param lit    and after
	 * @param joins  what they say setting out
	 * @param lamps  what they say at each of the three lamps
	 * @param quips  things said in the thick of it
	 */
	public record Ghost(String id, String region, String quest, String when, String cold, String lit, String joins, List<String> lamps, List<String> quips) {
		public String flag() {
			return "ghost." + id;
		}
	}

	private static final List<Ghost> ALL = List.of(
			new Ghost("reed", "mirefen", "t_brass_2", "brass.marigold", "lamp_cold", "lamp",
					"Out past the frogs, and back. It isn't far.",
					List.of("That's one. She used to count them from the window.", "Two. The wick's a bit damp. It's always a bit damp.",
							"And there's the last of them. ...I can smell that stew from here."),
					List.of("Got him. Mind the hook.", "In you come.", "They never did like the light.")),
			new Ghost("maud", "lanternvale", "t_brass_3", "brass.brin", "lamp_cold", "lamp",
					"Shoulders back. Lantern up. Walk as if you own the place.",
					List.of("North gate. Secure.", "East gate. He's oiled the hinges. ...Good lad.",
							"And the lane behind the library. Nobody ever guards this lane. He's put a LAMP here."),
					List.of("Not on MY watch!", "Chin UP!", "Sloppy. Do it again.")),
			new Ghost("dorrin", "anvilheart", "t_brass_4", "brass.orrin", "brazier_cold", "brazier",
					"Smell that! ROCK! I've missed rock!",
					List.of("There. Now the lads can see what they're hitting.", "I scratched my name on this one when I was ten. Look. Still there.",
							"Last one, deepest one. Nobody comes down here but me. ...Somebody's been dusting it."),
					List.of("HA! Again!", "Mind your toes!", "That's for making me late!")),
			new Ghost("skarn", "cinder", "t_brass_5", "brass.brakka", "brazier_cold", "brazier",
					"Who's cold? YOU'RE cold! Come on!",
					List.of("One for the book people. They sit too far away from it.", "One for the goat. He'll know.",
							"And one for my brother. He'll say that he doesn't need it. Leave it burning."),
					List.of("Have some fire! Have some MORE!", "HA! Warm NOW, are you?", "Plenty to go round!")),
			new Ghost("hattie", "haybarrow", "t_brass_6", "brass.burlap", "lamp_cold", "lamp",
					"All together now! Lamps, hitting, looming!",
					List.of("That's the gate. Tuck can see this one from his bed.", "That's the barn. Don't let anybody blow it out.",
							"And that's the north field. I never got this far. ...Isn't it a lovely big sky?"),
					List.of("Over here, you lot!", "Mind the wheat, dear.", "Ooh, well LOOMED!")),
			new Ghost("wilf", "ossuary", "t_brass_7", "brass.wilf", "candle_cold", "candles",
					"One foot. Then the other one. That's how you do stairs.",
					List.of("That's one. My hands are all right. Look at that.", "This is where I put it down. Just here.",
							"And that's the bottom. ...It's only a room. It's only a room with candles in it."),
					List.of("I'm not running. I'm NOT running.", "There's one behind you!", "S-steady, Wilf.")));

	private Ghosts() {
	}

	public static List<Ghost> all() {
		return ALL;
	}

	/** Whoever would come along on a patrol in this region right now, or null. */
	public static Ghost joins(Sagas.Flags flags, String region) {
		for (Ghost g : ALL) {
			if (g.region().equals(region) && flags.allFlags("quest." + g.quest() + "," + g.when() + ",!" + g.flag())) {
				return g;
			}
		}
		return null;
	}
}
