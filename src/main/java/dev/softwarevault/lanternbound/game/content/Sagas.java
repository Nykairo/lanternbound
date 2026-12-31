package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Script;

/**
 * Everything the people of the isles have to tell besides the main story: the long stories that
 * run through half the game, and the short tales. This knows in which order the parts come, who
 * starts them and what has happened so far, so the menu can keep the thread, the map can point
 * at whoever is waiting, and nobody has to remember where a story stopped three weeks ago.
 *
 * <p>A part is one quest. Its scenes are found by name: part {@code t_goose_2} starts with the
 * label {@code goose_2}, whoever gave it says {@code goose_2_wait} while it is open, and somebody
 * it sends you to says the label named after the flag that remembers it ({@code goose.burlap}
 * becomes {@code goose_burlap}). The short tales came first and are started by the talk of
 * whoever tells them, so for those this only keeps the book.
 */
public final class Sagas {
	/**
	 * @param quest  the quest that is this part
	 * @param region where somebody starts it, empty when it starts by itself
	 * @param who    and who that is, empty when it starts by itself
	 * @param when   flags it waits for, on top of the part before
	 * @param lead   how to get it started, for the menu
	 * @param until  what the menu says while {@code when} doesn't hold yet
	 * @param recap  what happened in it, once it is done
	 */
	public record Part(String quest, String region, String who, String when, String lead, String until, String recap) {
		public String label() {
			return quest.substring(2);
		}
	}

	/**
	 * Somebody an open part sends you to.
	 *
	 * @param needs flags that have to hold first, like having found the thing you bring them
	 * @param flag  set once it has happened; the scene is named after it
	 */
	public record Ask(String quest, String region, String who, String needs, String flag) {
		public String label() {
			return flag.replace('.', '_');
		}
	}

	/** What a story is waiting for right now. */
	public enum State {
		/** Not to be had yet. */
		HIDDEN,
		/** Somebody would start it if you asked. */
		READY,
		/** One of its quests is open. */
		RUNNING,
		/** The last part is done and somebody has more to say. */
		TALK,
		/** The next part has to wait for the main story. */
		WAITING,
		/** Told to the end. */
		OVER
	}

	public static final class Saga {
		public final String id;
		public final String title;
		/** One line about it for before it has begun. */
		public final String teaser;
		/** One of the long ones. */
		public final boolean big;
		public final List<Part> parts = new ArrayList<>();
		public final List<Ask> asks = new ArrayList<>();
		/** The flag that says it has been told to the end, and who says the last word. */
		public String over = "";
		public String endRegion = "";
		public String endWho = "";
		public String endWhen = "";
		public String endLead = "";
		/** How it came out. */
		public String ending = "";

		private Saga(String id, String title, String teaser, boolean big) {
			this.id = id;
			this.title = title;
			this.teaser = teaser;
			this.big = big;
		}

		private Saga part(String quest, String region, String who, String when, String lead, String until, String recap) {
			parts.add(new Part(quest, region, who, when, lead, until, recap));
			return this;
		}

		private Saga ask(String quest, String region, String who, String needs, String flag) {
			asks.add(new Ask(quest, region, who, needs, flag));
			return this;
		}

		private Saga end(String over, String region, String who, String when, String lead, String ending) {
			this.over = over;
			this.endRegion = region;
			this.endWho = who;
			this.endWhen = when;
			this.endLead = lead;
			this.ending = ending;
			return this;
		}

		/** The label of its last scene. */
		public String endLabel() {
			return id + "_end";
		}
	}

	/** Answers whether a list of flags holds; the story host does. */
	public interface Flags {
		boolean allFlags(String list);
	}

	private static final List<Saga> ALL = new ArrayList<>();

	private Sagas() {
	}

	public static List<Saga> all() {
		return Collections.unmodifiableList(ALL);
	}

	/** The long ones, in the order you come across them. */
	public static List<Saga> big() {
		return ALL.stream().filter(s -> s.big).toList();
	}

	/** The short ones. */
	public static List<Saga> small() {
		return ALL.stream().filter(s -> !s.big).toList();
	}

	public static Saga get(String id) {
		for (Saga s : ALL) {
			if (s.id.equals(id)) {
				return s;
			}
		}
		throw new IllegalArgumentException("unknown story " + id);
	}

	/** The story a quest belongs to, or null. */
	public static Saga of(String quest) {
		for (Saga s : ALL) {
			for (Part p : s.parts) {
				if (p.quest().equals(quest)) {
					return s;
				}
			}
		}
		return null;
	}

	// --- where a story stands ------------------------------------------------------------------

	public static boolean done(SaveGame save, String quest) {
		return save.world.flags.contains("done." + quest) || save.quests.hasCompleted(quest);
	}

	/** How many parts of it are behind you. */
	public static int told(SaveGame save, Saga saga) {
		int n = 0;
		for (Part p : saga.parts) {
			if (!done(save, p.quest())) {
				break;
			}
			n++;
		}
		return n;
	}

	public static State state(SaveGame save, Flags flags, Saga saga) {
		int at = told(save, saga);
		if (at == saga.parts.size()) {
			return save.world.flags.contains(saga.over) ? State.OVER : flags.allFlags(saga.endWhen) ? State.TALK : State.WAITING;
		}
		Part p = saga.parts.get(at);
		if (save.quests.isActive(p.quest())) {
			return State.RUNNING;
		}
		boolean may = flags.allFlags(p.when());
		return at == 0 ? may ? State.READY : State.HIDDEN : may ? State.TALK : State.WAITING;
	}

	/** What to do next, in a line, or "" when there is nothing to be done. */
	public static String next(SaveGame save, Flags flags, Saga saga) {
		int at = told(save, saga);
		boolean last = at == saga.parts.size();
		return switch (state(save, flags, saga)) {
			case READY, TALK -> last ? saga.endLead : saga.parts.get(at).lead();
			case WAITING -> last ? "It isn't quite over. Give it a little time." : saga.parts.get(at).until();
			default -> "";
		};
	}

	/** Where the next step is, or "" when it is nowhere in particular. */
	public static String nextRegion(SaveGame save, Flags flags, Saga saga) {
		int at = told(save, saga);
		return switch (state(save, flags, saga)) {
			case READY, TALK -> at == saga.parts.size() ? saga.endRegion : saga.parts.get(at).region();
			case RUNNING -> {
				String quest = saga.parts.get(at).quest();
				for (Ask a : saga.asks) {
					if (a.quest().equals(quest) && open(save, flags, a)) {
						yield a.region();
					}
				}
				yield "";
			}
			default -> "";
		};
	}

	private static boolean open(SaveGame save, Flags flags, Ask a) {
		return save.quests.isActive(a.quest()) && !save.world.flags.contains(a.flag()) && flags.allFlags(a.needs());
	}

	/** Whose face goes with the parts of the long ones, in order. */
	private static final java.util.Map<String, String[]> FACES = java.util.Map.of(
			"goose", new String[] {"goose", "burlap", "goose", "garran", "crawley", "odile", "linnet", "tamsin"},
			"ama", new String[] {"grandmother", "tuck", "ama", "vey", "delva", "coil", "brakka", "ashlo", "ama", "crumb", "odile", "vigil"},
			"wick", new String[] {"quill", "odile", "quill", "coil", "odile", "grandmother", "odile", "barnaby", "hettie", "ambrose", "hester"},
			"still", new String[] {"halden", "posy", "pottle", "ruth", "ines", "tamber", "corin"},
			"brass", new String[] {"hollis", "reed", "maud", "dorrin", "skarn", "hattie", "wilf", "hollis"});

	/** Whose face goes with a part, for the picture in the book. */
	public static String face(Saga saga, Part part) {
		String[] own = FACES.get(saga.id);
		return own != null ? own[saga.parts.indexOf(part)] : part.who();
	}

	/** Who has the next word in a story, or "" for nobody. */
	public static String nextWho(SaveGame save, Flags flags, Saga saga) {
		int at = told(save, saga);
		return switch (state(save, flags, saga)) {
			case READY, TALK -> at == saga.parts.size() ? saga.endWho : saga.parts.get(at).who();
			case RUNNING -> {
				String quest = saga.parts.get(at).quest();
				for (Ask a : saga.asks) {
					if (a.quest().equals(quest) && open(save, flags, a)) {
						yield a.who();
					}
				}
				yield "";
			}
			default -> "";
		};
	}

	// --- what people have to say ------------------------------------------------------------------

	/** Everybody in a region one of the long stories is waiting for. */
	public static Set<String> marks(SaveGame save, Flags flags, String region) {
		Set<String> out = new LinkedHashSet<>();
		for (Saga saga : ALL) {
			if (!saga.big) {
				continue;
			}
			for (Ask a : saga.asks) {
				if (a.region().equals(region) && open(save, flags, a)) {
					out.add(a.who());
				}
			}
			State state = state(save, flags, saga);
			if (state != State.READY && state != State.TALK) {
				continue;
			}
			int at = told(save, saga);
			boolean last = at == saga.parts.size();
			if ((last ? saga.endRegion : saga.parts.get(at).region()).equals(region)) {
				out.add(last ? saga.endWho : saga.parts.get(at).who());
			}
		}
		out.remove("");
		return out;
	}

	/** The scene a long story has for somebody here, or null when none needs them right now. */
	public static String scene(SaveGame save, Flags flags, String region, String who) {
		for (Saga saga : ALL) {
			if (!saga.big) {
				continue;
			}
			for (Ask a : saga.asks) {
				if (a.region().equals(region) && a.who().equals(who) && open(save, flags, a)) {
					return a.label();
				}
			}
			State state = state(save, flags, saga);
			if (state != State.READY && state != State.TALK) {
				continue;
			}
			int at = told(save, saga);
			if (at == saga.parts.size()) {
				if (saga.endRegion.equals(region) && saga.endWho.equals(who)) {
					return saga.endLabel();
				}
			} else if (saga.parts.get(at).region().equals(region) && saga.parts.get(at).who().equals(who)) {
				return saga.parts.get(at).label();
			}
		}
		return null;
	}

	/** What whoever gave an open part says when asked about it again, or null. */
	public static String reminder(SaveGame save, Script script, String region, String who) {
		for (Saga saga : ALL) {
			if (!saga.big) {
				continue;
			}
			int at = told(save, saga);
			if (at < saga.parts.size() && save.quests.isActive(saga.parts.get(at).quest())) {
				Part p = saga.parts.get(at);
				String label = p.label() + "_wait";
				if (p.region().equals(region) && p.who().equals(who) && script.has(label)) {
					return label;
				}
			}
		}
		return null;
	}

	/** A part that begins by itself, wherever you are, like reading the end of a letter again. Null if none is due. */
	public static String byItself(SaveGame save, Flags flags) {
		for (Saga saga : ALL) {
			State state = saga.big ? state(save, flags, saga) : State.HIDDEN;
			if (state != State.READY && state != State.TALK) {
				continue;
			}
			int at = told(save, saga);
			if (at < saga.parts.size() && saga.parts.get(at).who().isEmpty()) {
				return saga.parts.get(at).label();
			}
		}
		return null;
	}

	// --- the stories ----------------------------------------------------------------------------

	private static Saga saga(String id, String title, String teaser, boolean big) {
		Saga s = new Saga(id, title, teaser, big);
		ALL.add(s);
		return s;
	}

	static {
		goosePost();
		amasRound();
		wickby();
		stillFolk();
		brass();
		tales();
	}

	private static void goosePost() {
		String lv = "lanternvale";
		saga("goose", "The Goose Post", "Something is stealing the post in Lanternvale. It honks.", true)
				.part("t_goose_1", lv, "tamsin", "ch2.done",
						"Tamsin is standing in the square in Lanternvale without her bag. She never stands still, and she's never without her bag.", "",
						"A goose walked off with Tamsin's mailbag, in the middle of the square. You cornered it behind the bell tower. It gave you one letter back, looked at you as if you'd failed a test, and flew off with the rest.")
				.part("t_goose_2", lv, "tamsin", "",
						"Tamsin should see the letter the goose gave you. Somebody has changed the address.", "",
						"The goose has been handing out the wrong letters in Haybarrow, and nobody will give them back. Burlap keeps a brave boy's letter in his hat. Tuck has written to his sister after eleven years. Fenn is very proud of his bill.")
				.part("t_goose_3", lv, "tamsin", "",
						"Tell Tamsin why nobody in Haybarrow will part with their post.", "",
						"Five doors, five letters, and a goose with a head start. You beat it to the last door by a wingbeat, with the whole town watching. Pell lost money. He cheered anyway.")
				.part("t_goose_4", lv, "garran", "ch5.done",
						"The goose dropped an envelope addressed to Garran, from Garran, and it's empty. He'll want to know.",
						"The goose flew east, over the mountain, and it had an envelope of Garran's in its beak. There's no following it until the way to Anvilheart is clear and the forge is lit.",
						"The goose had taken Garran's poem to King Orrin. Forty lines, about an anvil. Two hundred dwarves cried into their beards, and now it's cut into the stone above the forge.")
				.part("t_goose_5", "midnight", "crawley", "h6.done",
						"There's a new door open in the Midnight Market: DEAD LETTER OFFICE, PLEASE QUEUE.",
						"The goose hasn't been seen for a while. Tamsin says it must have gone wherever letters go when there's nobody left to read them. You'll know the place when you see it.",
						"Every letter that never arrived ends up with Mister Crawley, who is a snail, at the Midnight Market. The goose comes on Thursdays, signs for a bag, and takes them to whoever needs them most.")
				.part("t_goose_6", "midnight", "crawley", "",
						"One of the letters you caught is for Tamsin. Mister Crawley has been looking after it for nine years.", "",
						"The letter was from Tamsin's mother, Linnet, a courier, who climbed to the top of the sky nine years ago with one last letter and never came home. Odile had written it. The goose was hers. Its name is Duchess.")
				.part("t_goose_7", "hearthstead", "goose", "",
						"Duchess is waiting at the edge of Odile's garden. She keeps looking back to see if you're coming.", "",
						"Duchess led you into the Seam, where Linnet had been running straight on, past the same tree, ever since the sunset ended. She thought it was still Tuesday. You caught her. It took two of you, and one was a goose.")
				.part("t_goose_8", lv, "tamsin", "",
						"Somebody in Lanternvale has been waiting nine years for this. Go and see Tamsin.", "",
						"You're late, said Tamsin. And then there was a race, because it was that or cry in front of the baker.")
				.end("goose.over", lv, "bramble", "",
						"Mayor Bramble has an announcement to make about the post. He's holding a very small hat.",
						"Duchess is Postmistress now, with a hat to prove it. She knows the rounds, she reads the letters, and nobody has ever won an argument with her. There's a letter for you most days.")
				.ask("t_goose_2", "haybarrow", "burlap", "", "goose.burlap")
				.ask("t_goose_2", "haybarrow", "tuck", "", "goose.tuck")
				.ask("t_goose_2", "haybarrow", "fenn", "", "goose.fenn")
				.ask("t_goose_3", lv, "tamsin", "", "goose.raced")
				.ask("t_goose_4", "anvilheart", "orrin", "", "goose.poem")
				.ask("t_goose_4", lv, "garran", "goose.poem", "goose.garran")
				.ask("t_goose_6", lv, "tamsin", "", "goose.letter")
				.ask("t_goose_6", "hearthstead", "odile", "goose.letter", "goose.odile")
				.ask("t_goose_8", lv, "tamsin", "", "goose.finish");
	}

	private static void amasRound() {
		saga("ama", "Ama's Last Round", "Grandmother Oak has been keeping a small memory for somebody who never came for it.", true)
				.part("t_ama_1", "whisperwood", "grandmother", "ch3.done",
						"Grandmother Oak has a small memory under the big one, and it itches. Go and sit with her.", "",
						"The autumn before the sunset stuck, Ama walked the whole round by herself and hid a letter for Vigil at every lamp. He never did the round again. The first one was in Grandmother Oak's roots. You asked her how she slept.")
				.part("t_ama_2", "", "", "", "", "",
						"The second letter was in a gatepost in Haybarrow. The gate squeaks twice, always the same way. You stopped Tuck from oiling it, just in time.")
				.part("t_ama_3", "", "", "", "", "",
						"The third was under the bench by the fountain, where Vigil fell asleep on her shoulder when he was twenty-two. You had to sit there until the lamps came on, and not do anything. It was harder than it sounds.")
				.part("t_ama_4", "", "", "ch4.done", "",
						"A weaver made Ama a scarf. There's only one place in the sky where they weave like that, and the hollow isn't open to visitors yet.",
						"Ama ordered a scarf in Silkthorn and never went to fetch it. The weavers have kept it for a thousand years, because it was half paid. You still owe the other half: tell them where it was worn first.")
				.part("t_ama_5", "", "", "ch5.done", "",
						"They sang at the wedding, under the mountain. The King's halls will have to be warm again before anybody there feels like singing.",
						"At the wedding under the mountain somebody dropped a hammer, and nobody heard the last verse. Delva knew it. It isn't sung, it's struck, on four anvils. There are no words to it at all.")
				.part("t_ama_6", "", "", "ch6.done", "",
						"There's a man with a boat who never says where he's going. He isn't in the mood for questions while his bell is at the bottom of the lake.",
						"You asked Coil how he was, and then you waited. It took about a minute and a half. His back's not good. He'd had the answer ready for a thousand years.")
				.part("t_ama_7", "", "", "ch7.done", "",
						"Two sorts of people who shout at each other across a wall, where it's hot. You'd have to get between them first.",
						"You told Vigil's only joke, at the top of your voice, exactly halfway between the clans and the books. Both sides laughed at the same time. Then the letter fell out of the wall.")
				.part("t_ama_8", "", "", "ch8.done", "",
						"The old ones, where the candles are. The gates there don't open to just anybody.",
						"There's a window in the Ossuary, with a ledge under it. She had picked her spot. You can see every lamp in the sky from there. Nobody ever came to use it.")
				.part("t_ama_9", "", "", "ch9.done", "",
						"Where he asked her. That's somewhere right at the edge of things, a long way past the candles.",
						"At the Rim, Vigil went down on one knee and the ring went over the edge of the world. \"Well,\" he said, \"that's gone.\" And she said yes. He hadn't even asked yet.")
				.part("t_ama_10", "", "", "h2.done", "",
						"A ring that falls off the edge of the world has to land somewhere. It would have to be a long way down. Under everything.",
						"The ring had landed in the soup at the Long Table, and Sir Crumb had been wearing it to hold his trousers up. He gave it back on one knee. Then he needed some string.")
				.part("t_ama_11", "", "", "ending", "", "One of the last two letters is at home. It isn't for Vigil.",
						"The third brick from the left in Hearth House has always been loose. Behind it was a letter for Odile. She had minded that brick for sixty years and never looked. It said that it wasn't her fault.")
				.part("t_ama_12", "", "", "", "", "",
						"The last letter was under the step where he sat for a thousand years. You left everything there: the scarf, the ring, and all the letters, opened.")
				.end("ama.over", "stillcourt", "", "",
						"Go up to the Still Court once more, and look at the step.",
						"The cups had been rinsed and turned upside down to dry. There was a note under one of them. \"You were right about the gate,\" it said.")
				.ask("t_ama_1", "whisperwood", "grandmother", "", "ama.slept")
				.ask("t_ama_4", "silkthorn", "vey", "", "ama.scarf")
				.ask("t_ama_5", "anvilheart", "orrin", "", "ama.orrin")
				.ask("t_ama_5", "anvilheart", "delva", "ama.orrin", "ama.song")
				.ask("t_ama_6", "mirefen", "coil", "", "ama.coil")
				.ask("t_ama_7", "hearthstead", "odile", "", "ama.joke")
				.ask("t_ama_10", "longtable", "crumb", "", "ama.ring");
	}

	private static void wickby() {
		saga("wick", "The Isle Nobody Remembers", "The oldest book says sixteen lanterns. Quill can only count fifteen.", true)
				.part("t_wick_1", "lanternvale", "quill", "ch5.done",
						"Quill in the library has counted the lanterns in the sky four times, and it keeps coming out wrong.", "",
						"Sixteen lanterns, says the book, and there are fifteen. Nobody can read line sixteen: you always turn out to be reading line fifteen. Pell has a box of wicks nobody ever ordered. Captain Brin has seven guards on six roads.")
				.part("t_wick_2", "lanternvale", "quill", "",
						"Tell Quill about the box, the tin and the seventh guard, before you forget.", "",
						"There's a bee stamped on the tin the old wicks come in. You showed it to Odile. She cried, and didn't know why. She has kept bees since the week she came to Hearthstead, and can't remember where she learned it.")
				.part("t_wick_3", "lanternvale", "quill", "ch6.done",
						"Quill has worked out how to look at something you can't look at.",
						"Quill is still thinking about how to look at something you can't look at. She'll need somebody who knows about boats, and the ferry isn't running.",
						"You looked at everything around the hole instead. A garden gate with no garden. A signpost pointing over the edge, painted white. A mooring post worn down by a boat that came every Friday. There's something there, and it has a shape.")
				.part("t_wick_4", "mirefen", "coil", "",
						"Coil has been staring at something in his boathouse ever since you asked him about Fridays.", "",
						"The Friday boat carried candles and wicks. In the last crate was a drawing by somebody very small: a house, a bee, three people holding hands. MUM. ME. ODIE.")
				.part("t_wick_5", "hearthstead", "odile", "ch10.odile",
						"You know whose picture it is. Put it on the table in front of Odile.",
						"You know whose picture it is. But there's something about Odile you don't know yet, and it's at the end of the road you're on. Follow the lanterns up first.",
						"Odile was nine days at the top of the sky with Vigil. When she came down, nine hundred and forty years had gone by, and the village she was born in had been forgotten so well that she forgot it too. Its name is sewn in her old coat. You read it. You couldn't keep it.")
				.part("t_wick_6", "hearthstead", "odile", "",
						"Take the coat to Odile. And something in your bag, something small, has gone warm.", "",
						"You planted Grandmother Oak's memory seed by the gate that doesn't go anywhere, with the label from the coat underneath. Odile patted the earth down twice, like putting somebody to bed.")
				.part("t_wick_7", "hearthstead", "odile", "ending",
						"The little tree by the gate has come up. Odile is standing beside it, listening.",
						"The little tree is growing by the gate. It isn't ready. Something at the top of the sky is still holding everything still.",
						"Wickby. It's called Wickby. She said it out loud, and all over the sky everybody remembered at once. Then you told Coil where to. He knew the way without looking.")
				.part("t_wick_8", "", "", "wick.arrived", "",
						"Coil is waiting at his dock. For once, you know where to.",
						"Wickby was still there, and still grey, with its washing blowing sideways. Everybody in it woke when you called them by the right name. All but one.")
				.part("t_wick_9", "wickby", "barnaby", "",
						"Barnaby is climbing on the great lantern. It isn't broken. It just needs a wick, which is embarrassing, in Wickby.", "",
						"A wick from the twins, thread from the hollow, wax from Odile's bees, and a light from the one lantern in the sky that never went out.")
				.part("t_wick_10", "wickby", "ambrose", "",
						"Ambrose says the bees have gone quiet, and they only do that for one thing. It's time to light the lantern.", "",
						"The last of the grey was in Wickby, all of it, because nobody had ever told it to leave. It tried to make you forget your own name. The whole village shouted it back at you.")
				.part("t_wick_11", "hearthstead", "odile", "",
						"Everybody in Wickby is awake but one. Odile will have to come herself.", "",
						"Odile went home in her good coat. It didn't fit. Her mother was standing in the door with the kettle, and there was only one name she would have woken up for. \"You're late,\" she said.")
				.end("wick.over", "wickby", "hester", "",
						"There's a kettle on in Wickby. You've been asked to stop by.",
						"There are sixteen lanterns in the sky again. The Friday boat runs on Fridays. Odile takes it, and she's home by dark.")
				.ask("t_wick_1", "lanternvale", "pell", "", "wick.pell")
				.ask("t_wick_1", "lanternvale", "townsfolk_a", "", "wick.lamps")
				.ask("t_wick_1", "lanternvale", "brin", "", "wick.brin")
				.ask("t_wick_2", "hearthstead", "odile", "", "wick.odile")
				.ask("t_wick_4", "mirefen", "coil", "", "wick.crate")
				.ask("t_wick_7", "mirefen", "coil", "", "wick.coil")
				.ask("t_wick_8", "wickby", "barnaby", "", "wick.barnaby")
				.ask("t_wick_8", "wickby", "ambrose", "", "wick.ambrose")
				.ask("t_wick_8", "wickby", "hettie", "", "wick.hettie")
				.ask("t_wick_8", "wickby", "lottie", "", "wick.lottie")
				.ask("t_wick_8", "wickby", "thimble", "", "wick.thimble")
				.ask("t_wick_8", "wickby", "dunstan", "", "wick.dunstan")
				.ask("t_wick_9", "silkthorn", "nix", "", "wick.thread")
				.ask("t_wick_9", "hearthstead", "odile", "", "wick.wax")
				.ask("t_wick_11", "wickby", "odile", "", "wick.home");
	}

	private static void stillFolk() {
		String sc = "stillcourt";
		saga("still", "The Ones Who Stood Still", "There are lights on at the Still Court, and somebody up there is arguing about sandwiches.", true)
				.part("t_still_1", sc, "halden", "ending",
						"The people on the golden path woke up when the sun went down. Nobody has asked what became of them.", "",
						"Seven people had gone up to the Still Court with a picnic, to see the sunset, a thousand years ago. They tried to go home. There's a wood where their street was. Odile gave you the blankets off her own bed for them.")
				.part("t_still_2", sc, "posy", "",
						"Little Posy was laughing when it all stopped, and now she can't remember what about. It was the funniest thing that ever happened.", "",
						"Posy wanted her laugh back. You brought her the three funniest things in the sky, and none of them was it. But she remembered one thing: there was something on somebody's head that shouldn't have been there.")
				.part("t_still_3", sc, "pottle", "",
						"Mister Pottle caught his hat after a thousand years, and he hasn't dared to let go of it since.", "",
						"Mister Pottle needed a hatpin. Toque had one, and she found a long red hair in the lining, and it wasn't his. For a moment, at the end of the world, somebody else had been wearing that hat.")
				.part("t_still_4", sc, "ruth", "",
						"Ruth and Corin have been having the same argument for a thousand years. Neither of them knows what it's about.", "",
						"She had said the wind was getting up. He had said five more minutes. You brought them the knocker from their own front door, out of the oak that had grown round it, and they stopped arguing. For a bit.")
				.part("t_still_5", sc, "ines", "",
						"Ines was painting the sunset. It went before she was done, and she's run out of the last colour.", "",
						"Ines finished her painting. There are two people in it, very small, on the step at the end of the path. The woman is wearing Mister Pottle's hat, and she's laughing.")
				.part("t_still_6", sc, "tamber", "",
						"Old Tamber keeps clocks. His stopped at a very particular minute, and he'd like to have it back.", "",
						"You put the last minute of the world back in order. A gust of wind, a hat, a shout, and a woman on a step who laughed. He never held the sunset because it was the end. He held it because it was the best bit.")
				.part("t_still_7", sc, "halden", "",
						"They can't stay on the path for ever. Halden wants to talk about where people go when they've nowhere to go back to.", "",
						"You found somewhere for all of them to be.")
				.end("still.over", "hearthstead", "odile", "",
						"Odile has something to hang on the wall, and she wants you to hold the other end.",
						"The painting hangs in Hearth House, over the kettle. Odile says good evening to it. She says somebody ought to.")
				.ask("t_still_1", "hearthstead", "odile", "", "still.blankets")
				.ask("t_still_2", "mirefen", "marigold", "", "still.marigold")
				.ask("t_still_2", "lanternvale", "pell", "", "still.pell")
				.ask("t_still_2", "haybarrow", "burlap", "", "still.burlap")
				.ask("t_still_3", "lanternvale", "toque", "", "still.pin")
				.ask("t_still_5", "haybarrow", "fenn", "", "still.gold")
				.ask("t_still_5", "cinder", "sel", "", "still.red")
				.ask("t_still_5", "starfall", "quenna", "", "still.blue")
				.ask("t_still_6", sc, "tamber", "", "still.order")
				.ask("t_still_6", "hearthstead", "odile", "still.order", "still.shown")
				.ask("t_still_7", sc, "ruth", "", "still.home1")
				.ask("t_still_7", sc, "pottle", "", "still.home2")
				.ask("t_still_7", sc, "ines", "", "still.home3")
				.ask("t_still_7", sc, "tamber", "", "still.home4")
				.ask("t_still_7", sc, "halden", "still.home1,still.home2,still.home3,still.home4", "still.home5");
	}

	private static void brass() {
		saga("brass", "Names in the Brass", "Hollis left something behind in the Gulp. Six things, with names on.", true)
				.part("t_brass_1", "hearthstead", "hollis", "h7.done,hollis.home_talked",
						"Hollis is sitting in Odile's garden, polishing something that isn't there.", "",
						"Nine lamplighters set out forty years ago, and six of them never came home. Their lanterns had fallen into the Gulp. You picked them up off the stones in the Gulf, all six, and read the names on the bottom.")
				.part("t_brass_2", "", "", "", "", "",
						"M. Reed, Mirefen. If found, return to the inn. He was Marigold's father. You walked the last bit of his round with him, and then he came in and hung up his lantern, and she put a bowl of stew in front of him.")
				.part("t_brass_3", "", "", "", "", "",
						"Sgt. M. Brin. Hands off. She told her boy to mind the door, and that she'd be ten minutes. She relieved him of it, after forty years. The Captain took an evening off. He didn't know how.")
				.part("t_brass_4", "", "", "", "", "",
						"Dorrin, not a prince today. It should have been him on the throne. King Orrin held out the crown, and his brother looked inside it and gave it back: it had Orrin's head in it.")
				.part("t_brass_5", "", "", "", "", "",
						"A handprint in soot. Skarn gave clan fire to anybody who was cold, and once to a goat, and they turned his name to the wall. You and Brakka turned it round again.")
				.part("t_brass_6", "", "", "", "", "",
						"Hattie. If this has gone out, it's Tuck's fault. Burlap wears her coat, and there was still a spark in the pocket. That's why he can talk. She let him keep it.")
				.part("t_brass_7", "", "", "", "", "",
						"W.P. And under it: sorry. He didn't fall. He ran, and he has lit the street lamps of Lanternvale every night for forty years to make up for it. Rook had known all along. Wilf whistles.")
				.part("t_brass_8", "hearthstead", "hollis", "",
						"Nine of them went up. Hollis would like nine of them to sit down, just once.", "",
						"There's only one table in the world that keeps a place for people who are late. Hollis read out the names, and every one of them said: here.")
				.end("brass.over", "hearthstead", "hollis", "",
						"Hollis has something for you. He's had it under his chair since supper.",
						"Nine lanterns hang in a row on the wall of the Long Table now, all of them lit. Mother Ladle dusts them on Sundays. She always lays nine places.")
				.ask("t_brass_2", "mirefen", "marigold", "", "brass.marigold")
				.ask("t_brass_2", "mirefen", "marigold", "ghost.reed", "brass.stew")
				.ask("t_brass_3", "lanternvale", "brin", "", "brass.brin")
				.ask("t_brass_3", "lanternvale", "brin", "ghost.maud", "brass.relieved")
				.ask("t_brass_4", "anvilheart", "orrin", "", "brass.orrin")
				.ask("t_brass_4", "anvilheart", "orrin", "ghost.dorrin", "brass.swap")
				.ask("t_brass_5", "cinder", "brakka", "", "brass.brakka")
				.ask("t_brass_5", "cinder", "brakka", "ghost.skarn", "brass.wall")
				.ask("t_brass_6", "haybarrow", "tuck", "", "brass.tuck")
				.ask("t_brass_6", "haybarrow", "burlap", "brass.tuck", "brass.burlap")
				.ask("t_brass_6", "haybarrow", "burlap", "ghost.hattie", "brass.coat")
				.ask("t_brass_7", "ossuary", "ashlo", "", "brass.ashlo")
				.ask("t_brass_7", "lanternvale", "rook", "brass.ashlo", "brass.rook")
				.ask("t_brass_7", "lanternvale", "townsfolk_a", "brass.rook", "brass.wilf")
				.ask("t_brass_8", "longtable", "ladle", "", "brass.ladle")
				.ask("t_brass_8", "longtable", "hollis", "brass.ladle", "brass.table");
	}

	private static void tale(String id, String title, String teaser, String region, String who, String when, String over, String ending, String... parts) {
		Saga s = saga(id, title, teaser, false);
		for (int i = 0; i < parts.length; i += 2) {
			s.part(parts[i], region, who, i == 0 ? when : "", i == 0 ? teaser : "Go back. There's more to it.", "Not yet. It needs a little more time.", parts[i + 1]);
		}
		s.end(over, region, who, "", "Go back and hear how it ends.", ending);
	}

	private static void tales() {
		tale("pell", "Pell's Big Bet", "Pell has taken up gambling. He'd like somebody to gamble with.", "lanternvale", "pell", "boss.sexton", "tale.pell_done",
				"The Mayor's hat is back, and Pell has given up gambling. He bet himself that he could.",
				"t_pell_1", "Pell bet a hundred glimmers that you couldn't do an honest day's work. He lost.",
				"t_pell_2", "Double or nothing. He lost that, too.",
				"t_pell_3", "He had bet the Mayor's hat, which then got up and walked off by itself, and had to be hunted down on top of a bellghoul.");
		tale("burlap", "Burlap's First Scare", "Burlap is scary now, officially. One crow hasn't heard.", "haybarrow", "burlap", "ch2.burlap_thanked", "tale.burlap_done",
				"King Caw is gone. Burlap loomed at him. You hit him a lot first, but then Burlap loomed.",
				"t_burlap_1", "Burlap studied something truly frightening, and worked out that you don't shout. You loom.",
				"t_burlap_2", "The King of the crows came out on patrol. Burlap stood right behind you, quite far behind you.");
		tale("nix", "Postcards for Nix", "Nix would like to see the sky, in pictures first.", "silkthorn", "nix", "ch4.done", "tale.nix_done",
				"Three postcards on the wall of the hollow, and one small spider at the top of the stairs.",
				"t_nix_1", "Marigold drew the lilies, Tamsin drew the bell tower, and Delva drew a cart, and a sun she tried to rub out.");
		tale("gizzle", "Gizzle's Golden Plan", "Gizzle has a scheme. It's golden. Literally.", "anvilheart", "gizzle", "ch5.done", "tale.gizzle_done",
				"It was his nan's birthday. She's three hundred and two, and she got to sit on a pile of gold for three whole hours.",
				"t_gizzle_1", "A golden goblin, and some honest digging. Nearly enough gold.",
				"t_gizzle_2", "Commissions up there, patrols down here, and nobody was to ask what it was for.");
		tale("letters", "Letters Across the Ash", "Sel has a letter for Brakka. It's purely procedural, and you are not to read it.", "cinder", "sel", "ch7.done", "tale.letters_done",
				"They write every day now, through the crack in the wall. Sel corrects the spelling in red and sends it back.",
				"t_letters_1", "Brakka read the letter, twice, and went red from the ears up. Then she wrote back.",
				"t_letters_2", "They were nine. They wrote to each other every day, until their people decided to hate each other. The crack in the wall is still there. She had checked.");
		tale("rook", "Rook's Old Lantern", "Old Rook left something in the Ossuary, forty years ago. It wasn't his knees that kept him from going back.", "lanternvale", "rook", "ch8.done", "tale.rook_done",
				"Odile brought the pie herself and shouted at him for an hour. She comes round on Tuesdays now.",
				"t_rook_1", "You found his lantern under a step in the Ossuary, with a dent in it shaped like his thumb.",
				"t_rook_2", "You took it up the hill to Odile. She knew it at once.");
		tale("ashlo", "Ashlo's Candles", "Six candles by six tombs have never been lit. Ashlo never had the heart, or the fire.", "ossuary", "ashlo", "ch8.done", "tale.ashlo_done",
				"The candles haven't gone out since. Ashlo doesn't trim them. He thinks somebody else does.",
				"t_ashlo_1", "All six burned at once, and somewhere very far off a lot of people laughed.");
		tale("sparks", "The Sun's Lost Sparks", "Bits of the sun fell off on the way down, all over the sky. It can feel them.", "", "sun", "sun.words", "sparks.whole",
				"All the sparks that fell are home again, and the sun is a little more itself.",
				"t_sparks_1", "Lumen in Prismdeep had been keeping one, deep in the colours.",
				"t_sparks_2", "The second was in Odile's kettle. That explains a lot about the kettle.",
				"t_sparks_3", "Brakka had been carrying one in her hands, under the ash, without knowing what it was.",
				"t_sparks_4", "The last one had kept Hollis alive inside the Gulp for forty years.");
		tale("mote", "Mote's Way Home", "A very small star is sitting on the edge of the stair, too heavy to float.", "gloaming", "mote", "h1.done", "tale.mote_done",
				"Mote is up where it belongs. It blinks twice when you look.",
				"t_mote_1", "Something clever and sparkly, and Mote's feet left the ground.",
				"t_mote_2", "You kept the moths off the stair for long enough, and up it went.");
		tale("crumb", "Sir Crumb's Grand Quest", "Sir Crumb isn't a knight yet, not truly. There's the matter of the dragon.", "longtable", "crumb", "h2.done", "tale.crumb_done",
				"Arise, Sir Crumb, Knight of the Long Table, Slayer of the Teapot. A little soup went on his ear.",
				"t_crumb_1", "You slew a dragon and told him about it. He decided on something more his size.",
				"t_crumb_2", "Scaldwing the Teapot Dragon fell on patrol. He did the shouting.",
				"t_crumb_3", "Every knighting needs a feast, and Mother Ladle cooked one.");
		tale("recipes", "Ladle's Lost Recipes", "Hoot is planning a surprise. Hoo. Not a word to Mother Ladle.", "longtable", "hoot", "h2.done", "tale.recipes_done",
				"Ten thousand years of suppers, and somebody finally gave Mother Ladle something. She reads it out loud every night, to the soup.",
				"t_recipe_1", "Things grown and things caught, for the first chapter.",
				"t_recipe_2", "Kettlebell's dawn bread and Odile's honey bread. The humming is the important part.");
		tale("nan", "Nan's New Story", "Nan Hush would like to write a new story. It has you in it.", "storybook", "nan", "h3.done", "tale.nan_done",
				"\"The Lamplighter Who Climbed Down the Well\". It's a bit long for a title. Titles are, when they're true.",
				"t_nan_1", "It takes a lot of ink to write somebody down.",
				"t_nan_2", "The wind took the first chapters all over the vale, and you fetched them back.",
				"t_nan_3", "You told her how it ends.");
		tale("dream", "The Dreamcatcher", "Nell used to keep a dreamcatcher at the end of the jetty. It rotted in the long evening.", "dreamsea", "nell", "h4.done", "tale.dream_done",
				"A thread of every dream on the Sea of Sleep, woven on a ring of fishbone. It keeps the bad ones off.",
				"t_dream_1", "You peeked into all ten dreams, gently.");
		tale("talon", "Talon's Wanted Board", "Lady Talon has a board of beasts that have earned a name.", "owlwood", "talon", "h5.done", "tale.talon_done",
				"The board is clear, for the first time since she nailed it up.",
				"t_talon_1", "Silvermane, who had bitten six hunters, and Lady Talon.",
				"t_talon_2", "The Wick Witch on the stair, and Old Sleepless on the sea.",
				"t_talon_3", "The Biggest Bad, and the one thing the Gulp was afraid of.");
		tale("sly", "Sly's Big Score", "Sly has been planning a job for three hundred years. He needs an honest face for it.", "midnight", "sly", "h6.done", "tale.sly_done",
				"The Moon gave her shoe away without being asked twice. Sly hasn't been the same since.",
				"t_sly_1", "You asked the Moon for her silver shoe, and she simply handed it over.",
				"t_sly_2", "Velvet Paw, the second-best thief in the market, wanted it too.");
		tale("moth", "Madame Moth's Fortunes", "Madame Moth can tell you the good ones, now that it's past midnight.", "midnight", "madame_moth", "h6.done", "tale.moth_done",
				"Three fortunes, and all three came true. The deck has been showing off ever since.",
				"t_moth_1", "A small man made of gold, who runs.",
				"t_moth_2", "Something rare, in hands that hadn't expected it.",
				"t_moth_3", "The sun, rising. That one you had to walk to.");
		tale("gulpling", "The Gulpling", "The little black blob in the Gulf is very small, with a very big tummy.", "gulf", "gulpling", "h7.done", "tale.gulpling_done",
				"It lives in your lantern now, beside the flame. It snores.",
				"t_gulp_1", "Bits of foes nobody wanted, and a fish. It burped very politely.");
		tale("tock", "Tock's Lost Minutes", "Tock has been counting, and he's three minutes short.", "gulf", "tock", "h7.done", "tale.tock_done",
				"All three minutes are back in the watch, ticking in a row.",
				"t_tock_1", "They were lying about in the Gulf, going round and round, with nothing to do.");
		tale("union", "The Night Mill Union", "The moles have drawn up a list of demands. There's nobody to give it to.", "nightmill", "grist", "h8.done", "tale.union_done",
				"Day off approved, by Grist, who is management now, apparently. He hates it.",
				"t_union_1", "Biscuits, and a song from Maestro Lark to work to.",
				"t_union_2", "A bit of overtime, banked, and then everybody took tomorrow off.");
		tale("fret", "Fret's Worry Jar", "Fret has had an idea. What if it's a bad idea? He'll tell you anyway.", "wolfhour", "fret", "h9.done", "tale.fret_done",
				"He let them all go. The jar he gave to you. It's the lightest thing he ever owned.",
				"t_fret_1", "You caught his worries for him. They're very small, in a jar.",
				"t_fret_2", "What if it's fine? The other Hours all thought it might be.");
		tale("hoar", "Old Hoar's Gallery", "Old Hoar wants to paint you properly. You never sit still.", "rimeglass", "hoar", "h10.done", "tale.hoar_done",
				"You're on the big window by the shore, in frost. You melt every morning, and she paints you again every night.",
				"t_hoar_1", "You sat still, with a line in the water, and chased Glasswing off the shore.");
		tale("lark", "Voices for the Choir", "A choir is never finished. Maestro Lark has heard of two more voices.", "choir", "lark", "h11.done", "tale.lark_done",
				"Two owls sing in the dawn chorus now. The cliffs have been weeping ever since, in a good way.",
				"t_lark_1", "Hoot said yes before you had finished asking. Lady Talon took a little longer.");
	}
}
