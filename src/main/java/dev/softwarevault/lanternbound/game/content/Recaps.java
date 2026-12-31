package dev.softwarevault.lanternbound.game.content;

import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Chapters;
import dev.softwarevault.lanternbound.game.story.StoryHost;

/**
 * The story so far, a page to a chapter, for whoever comes back after three weeks and can't remember
 * why there's a whale. Each page has two halves: how things stood when the chapter began, and what
 * became of it, which is only written down once it has happened.
 */
public final class Recaps {
	private record Recap(String start, String rest) {
	}

	private static final Recap[] ALL = {
			new Recap("The kettle was singing, and the sky was doing something odd. A spark fell into Odile's flowerbed, a little piece of a lantern, out on its own. "
					+ "It said \"pip\", so that's its name. It chose you.",
					"High up in SkyBlock your shadow was busy, and the echo of it came down like a bell ringing somewhere warm. The lantern on your belt drank it right up. "
							+ "Then you took the path east."),
			new Recap("Something hummed under Lanternvale every evening, and the great lantern was flickering. The Mayor called it a civic matter. Tamsin called it spooky.",
					"It was a bell without a rope, under the chapel. Brother Sexton had been feeding it the lantern's light, so that the dead wouldn't be forgotten. "
							+ "You let them rest. Pip leapt out across the dusk, and the first great lantern was burning again."),
			new Recap("In Haybarrow it was the second Tuesday of spring. It had been for a year. The same bird sang the same three notes from the same fence post.",
					"Out in Tuck's barn the old Thresher was still trying to bring in a harvest that never came. You stopped it, and the wheat turned gold in front of your eyes. "
							+ "Burlap the scarecrow has frightened a crow. He'd like that written down."),
			new Recap("The trees of Whisperwood remember everything that ever happened. Lately they'd been forgetting their own names.",
					"Hollowbark had been eating their memories from below. When it fell, they all drifted home, and Grandmother Oak gave you one of hers: two lamplighters, Vigil and Ama, "
							+ "the brightest lights she ever saw. When Ama died, he climbed up into the sky to catch the sunset she loved."),
			new Recap("Matron Vey had sealed her whole hollow in silk, to keep the grey out, and she couldn't stop weaving. Her daughter Nix is learning to make socks.",
					"She fought you with all eight legs, and then she sat down, and they were still for the first time in years. The grey had never got in. It was the fear. It had been "
							+ "in there with her all along. She gave you the first thread she ever spun, to hold a bridge."),
			new Recap("The great forge under the mountain had been cold for three months. King Orrin told everybody that it was only resting.",
					"You dug until the stones were warm, and wrestled with the old forge spirit until it remembered what it was for. Then Pip dived into the furnace. FWOOM. "
							+ "Every hammer in Anvilheart started to ring at once."),
			new Recap("People in Mirefen were getting up at night, and wading into the shallows, and lying down to sleep there. Something under the lake was ringing.",
					"It was a bell that Coil had ferried over long ago, to call the boats home. You pulled it up and broke the grey out of it, and all the sleepers sat up and asked what day it was. "
							+ "Coil had once ferried a tall man with a lantern like the sun, who said that he wanted to keep an evening."),
			new Recap("Two peoples were shouting at each other over the last flame of Cinder Reach, and all that shouting was waking up something in the pit.",
					"{cinder} Then Qorrath came up out of the lava, crowned in fire, and you sent it back to bed. The flame burns white now, and both sides are speaking to each other. "
							+ "Mostly they're yelling. But they're speaking."),
			new Recap("The old lamplighters rest in the Ossuary, a candle to each. Behind the great gate the Warden keeps their last words, and doesn't let just anybody in.",
					"\"Pass, lamplighter,\" it said, in the end. In the oldest tomb lay Vigil's journal, and you read it out loud, because somebody ought to. "
							+ "The grey isn't a monster. It's a man who couldn't say goodbye."),
			new Recap("At Starfall Rim the world just stops. Light was running out over the edge of it, like water off a table.",
					"The seraph that was put there to keep the world in had gone mad. You fought it until its eyes were clear, and it spread itself along the edge like a great white wall. "
							+ "Seer Quenna had seen you coming. You were taller in the stars."),
			new Recap("Beyond the Rim there's a place where time came unstitched. Somebody lives there, in a cottage you know. She's young. She says that her name is Odile.",
					"She was the day she left her master, and she'd been living it over and over. You fought what was eating her time, and sewed up the tear. Before she faded she asked you "
							+ "to tell Vigil that she isn't angry. She never was."),
			new Recap("The top of the sky, where it's always just about to be evening. Vigil sat there with both hands round the sunset. He'd held it for a thousand years, because it was Ama's last.",
					"He fought you for it. And then he looked away from the sun, for the first time, and Ama had been standing there all along. He opened his hands. "
							+ "It's the most ordinary thing in the world, a sunset. It takes about a minute."),
			new Recap("Every lantern in the sky was burning. The kettle was on. You sat down with Odile to watch them for a bit.",
					"She boiled the kettle four times, and it was still dark. The sun had gone down, but it hadn't come up again. Then Pip dived into the old well, "
							+ "and a very long way down there was a glow."),
			new Recap("Under the world runs the Night Road, twelve hours long, and the sun has to walk it every night. You found it on the bottom step of the first hour, cold, and about as big as a sheep.",
					"Gloam had forgotten which end of the pole goes up. You lit the stars together, and the sun opened its eyes, and you called it {sun}. Old Hinge the gate had forgotten his password. "
							+ "It was \"good evening\"."),
			new Recap("Mother Ladle has been keeping supper warm for a thousand years, at a table that goes on until the dark swallows it. Nobody had come. {sun} was hungry.",
					"You fetched the guests, and one of them lifted her veil. She was Nocturne, the Night herself, who had waited a thousand years for a single evening, and didn't mean to let it end. "
							+ "Her Gobbler ate the supper. Mother Ladle made seconds."),
			new Recap("In Nan Hush's vale every story had lost its last page. The Night's moths had eaten them, and nobody can sleep on a story without an ending.",
					"You gave three stories an end. {sun} found its words, and hasn't stopped using them since. And the Biggest Bad of all, a wolf made of ink, was given a warm basket and a good name."),
			new Recap("Lull the whale was meant to carry the sun across the Sea of Sleep. But he was having a bad dream, and he'd been having it for a thousand years.",
					"There's only one way into somebody else's dream. You lay down in the sand next to him, and went in after the Night-Mare. When you woke up, "
							+ "an eye the size of a door was opening, and then he sang."),
			new Recap("There was a rush of wings in Owlwatch Wood, and a voice that cried \"HUNT!\", and when it was dark again {sun} was gone.",
					"They hadn't wanted to eat it. They'd wanted to look at it, because they'd forgotten what a light was like. You stood your ground against Lady Talon, "
							+ "and {sun} bumped into you like a dog that's been left alone too long."),
			new Recap("Everything is for sale at the Midnight Market. The key to the next gate was Lot Twelve, and a grey gentleman was bidding for it on behalf of the Night.",
					"You got the key. Lot Thirteen, a music box nobody had ever bid for, took it badly, and you said that you'd have it. "
							+ "Then Mister Twelve rang his little brass bell, and it was properly midnight at last."),
			new Recap("In the Gulf there's nothing at all, and the nothing was breathing. It swallowed {sun} like a coin down a drain. Pip dived in after it. You jumped.",
					"It was full of old lanterns in there, all of them out, and one small light: Hollis, who set out with Odile and Rook forty years ago, and had been reading aloud ever since. "
							+ "You got everybody out. Tock's watch struck one. It doesn't get darker than that."),
			new Recap("They make the mornings at the Night Mill. ON STRIKE, said the sign on the door, and underneath: SINCE FOREVER.",
					"You talked the moles back to work. There were moths in the engine, hundreds of them, and they were hers. When it was clean, the Dawnmaker rolled out one small golden loaf, "
							+ "and {sun} ate the first morning in a thousand years in two bites."),
			new Recap("Three in the morning, in the Fretting Fields, with every worry that anybody ever had loose in the grass. What if, what if, what if. The clock had stopped.",
					"Your shadow was waiting on the road. Sometimes it'll go away for a while, it said, and the lantern won't go out. Then came the Wolf at Three, who looked like you, "
							+ "and underneath it was only mist. \"What if it's fine?\" it said, and blew away."),
			new Recap("Four in the morning, the coldest hour, on a frozen lake with stars in the ice. {sun} was getting smaller.",
					"You lit the braziers, and Old Hoar painted it a coat of frost. Nocturne came out onto the ice to make you an offer. She said that Pip is a piece of the sun, "
							+ "and that a sun needs all of itself to rise. She wasn't lying."),
			new Recap("On the Choir Cliffs the birds sing up the sun. They'd forgotten how. It's only eight notes, but the Hush had stolen them out of the air and frozen them into stones.",
					"You gave them back, one after another. When the Hush fell, a thousand years of birdsong came out of it at once. And Maestro Lark told you who the last hour is. "
							+ "It's the Night. Every night, she's the one who has to open the door."),
			new Recap("The road ends at a gate as tall as a tower, with a lock made of stars. In front of it stood the Night.",
					"She made you take the morning from her. Then {sun} sat down beside her, and said sorry. They're the two halves of the day, and they meet twice: at dusk, and at dawn. "
							+ "\"Good morning, little sun,\" she said, and turned the lock. {dawn}"),
			new Recap("Hearthstead, in the morning. There was dew on the grass, and the beehives were humming, and the great lantern was still lit, though it looked shy about it.",
					"There's a kettle on. There's always a kettle on.")};

	/** Whose face stands under a chapter in the book. */
	private static final String[] FACES = {"odile", "sexton", "burlap", "grandmother", "vey", "orrin", "coil", "brakka", "ashlo", "quenna", "young_odile", "vigil",
			"odile", "gloam", "ladle", "nan", "nell", "talon", "twelve", "hollis", "grist", "fret", "hoar", "lark", "nocturne", "sun"};

	public static String face(int chapter) {
		return FACES[Math.max(0, Math.min(FACES.length - 1, chapter))];
	}

	private Recaps() {
	}

	/** Whether a chapter has been told to its end. */
	public static boolean over(SaveGame s, int chapter) {
		return chapter < s.world.chapter || chapter == Chapters.count() - 1;
	}

	/** One chapter as far as it has been told. */
	public static String text(SaveGame s, int chapter) {
		Recap r = ALL[Math.max(0, Math.min(ALL.length - 1, chapter))];
		String all = over(s, chapter) ? r.start + " " + r.rest : r.start;
		return all.replace("{sun}", StoryHost.sunName(s)).replace("{hero}", s.hero.name)
				.replace("{cinder}", switch (s.world.choices.getOrDefault("cinder", "")) {
					case "clans" -> "You said that the flame belonged to the clans.";
					case "archive" -> "You said that the flame belonged to the Archive.";
					case "both" -> "You said that they ought to share it, and there was a silence.";
					default -> "Everybody there has to say where they stand, and so did you.";
				}).replace("{dawn}", switch (s.world.choices.getOrDefault("dawn", "")) {
					case "pip" -> "Pip went into the sun like a key into a lock. It had known all along. There's one star that goes last every morning, and it blinks twice.";
					case "ember" -> "And Vigil's last light, that had held an evening for a thousand years, went to start a morning.";
					case "sparks" -> "And all the sparks you'd gathered went home like bees, and the sun was all there. So is Pip.";
					default -> "And up it went.";
				});
	}

	/** For the test: every chapter has a page, and every page has two halves. */
	static int count() {
		return ALL.length;
	}
}
