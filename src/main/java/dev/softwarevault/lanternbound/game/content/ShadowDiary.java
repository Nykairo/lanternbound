package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.save.Diary;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.util.Words;

/**
 * Turns a day of SkyBlock into the shadow's own diary: short, dry, a little proud of itself.
 * The same day always reads the same, because the wording is picked by the date.
 */
public final class ShadowDiary {
	/** The most a page says before signing off, so it fits the menu. */
	private static final int MAX_LINES = 6;

	private ShadowDiary() {
	}

	private record Fact(int weight, String line) {
	}

	/** The entry for one day, a sentence or two per line, signed at the end. */
	public static List<String> write(Diary.Day d) {
		Rng rng = new Rng(d.day * 7919L + 17);
		List<Fact> facts = new ArrayList<>();

		long fish = d.get("hits.fishing");
		if (fish > 0) {
			facts.add(new Fact(fish >= 100 ? 90 : 40, pick(rng, n(fish) + " fish caught. Named " + (fish > 8 ? "about four of them." : fish == 1 ? "it." : "all of them."),
					"Caught " + n(fish) + " fish. The sea has stopped returning my calls.",
					"Fished " + Words.times(fish) + ". I could do it in my sleep, and I think I did.")));
		}
		long sea = d.get("sea");
		if (sea > 0) {
			facts.add(new Fact(55 + (int) Math.min(30, sea), sea == 1 ? "Pulled a sea creature out of the water. It was not pleased."
					: pick(rng, "Pulled " + n(sea) + " sea creatures out of the water. Several of them were unhappy about it.",
							n(sea) + " sea creatures. I keep saying sorry and keep fishing.")));
		}
		if (d.get("sea.big") > 0) {
			facts.add(new Fact(85, "Hooked something with far too many teeth. We came to an arrangement."));
		}
		long goblins = d.get("goblin");
		if (goblins > 0) {
			facts.add(new Fact(95, goblins == 1 ? "Argued with a Golden Goblin. Lost." : "Argued with " + n(goblins) + " Golden Goblins. Lost every time."));
		}
		long mined = d.get("hits.mining");
		if (mined > 0) {
			facts.add(new Fact(mined >= 1000 ? 80 : 35, pick(rng, "Mined " + Words.count(mined, "block") + ". My arms have opinions now.",
					Words.count(mined, "block") + " of stone. The stone started it.", "Mined " + Words.count(mined, "block") + ". I hum while I do it. The cave hums back.")));
		}
		long crops = d.get("hits.farming");
		if (crops > 0) {
			facts.add(new Fact(crops >= 1000 ? 75 : 35, pick(rng, "Harvested " + Words.count(crops, "crop") + ". " + (crops == 1 ? "It" : "They") + " did not get a vote.",
					Words.count(crops, "crop") + " in. I said thank you" + (crops == 1 ? "" : " to every one") + ". Out loud. People stared.",
					"Farmed " + Words.times(crops) + ". Smell of hay in my coat for a week now.")));
		}
		long logs = d.get("hits.foraging");
		if (logs > 0) {
			facts.add(new Fact(logs >= 500 ? 70 : 30, pick(rng, "Chopped " + Words.count(logs, "log") + ". Apologised to the last one.",
					Words.count(logs, "log") + " came down. I planted none. I will think about that.")));
		}
		long fights = d.get("hits.combat");
		if (fights > 0) {
			facts.add(new Fact(fights >= 300 ? 75 : 35, pick(rng, "Hit " + Words.count(fights, "thing") + " that had it coming. Mostly.",
					"Won " + Words.count(fights, "fight") + ". Lost zero. Do not check that.", Words.count(fights, "monster") + " said hello. I said goodbye.")));
		}
		long slayers = d.get("slayer");
		if (slayers > 0) {
			facts.add(new Fact(88, slayers == 1 ? "Took down a slayer boss. It was very big and now it is very not."
					: "Took down " + n(slayers) + " slayer bosses. They were very big and now they are very not."));
		}
		long runs = d.get("dungeon");
		if (runs > 0) {
			facts.add(new Fact(82, runs == 1 ? "Went into the Catacombs. Came back out. Proud of that part."
					: "Went into the Catacombs " + Words.times(runs) + ". Came back out " + Words.times(runs) + ". Proud of that part."));
		}
		if (d.get("dungeon.s") > 0) {
			facts.add(new Fact(70, "Got an S. Not telling you which subject."));
		}
		if (!d.drop.isEmpty()) {
			facts.add(new Fact(100, d.dropTier >= 3 ? "Found " + Words.a(d.drop) + ". Screamed a little. Telling only you."
					: pick(rng, "Found " + Words.a(d.drop) + ". Told nobody. Telling you.",
							Words.capital(Words.a(d.drop)) + " fell out of something. Lucky. Don't make a thing of it.")));
		}
		long drops = d.get("drops");
		if (drops >= 3) {
			facts.add(new Fact(60, n(drops) + " rare drops today. I have started to suspect the sky likes me."));
		}
		long falls = d.get("deaths");
		if (falls > 0) {
			facts.add(new Fact(falls >= 5 ? 93 : 72, falls == 1 ? "Fell over once. Got up once. The books balance."
					: pick(rng, "Fell over " + Words.times(falls) + ". Got up " + Words.times(falls) + ". The books balance.",
							"Died " + Words.times(falls) + ". It's fine. I'm a shadow, I'm mostly lying down anyway.")));
		}
		long comms = d.get("commission");
		if (comms > 0) {
			facts.add(new Fact(60, "Did " + Words.count(comms, "commission") + " for the dwarves. They paid in nods."));
		}
		long visitors = d.get("visitor");
		if (visitors > 0) {
			facts.add(new Fact(55, "Let " + Words.count(visitors, "visitor") + " into the garden. " + (visitors == 1 ? "They" : "One of them") + " took a carrot. I saw."));
		}
		long pests = d.get("pest");
		if (pests > 0) {
			facts.add(new Fact(50, "Squashed " + Words.count(pests, "pest") + ". The garden is grateful, quietly."));
		}
		long holes = d.get("burrow");
		if (holes > 0) {
			facts.add(new Fact(65, "Dug " + Words.count(holes, "hole") + " on a griffin's say-so. " + (holes == 1 ? "It had things in." : "Some of them had things in.")));
		}
		if (d.get("dragon") > 0) {
			facts.add(new Fact(90, "Helped fight a dragon. I mostly ran in circles. It counts."));
		}
		if (d.get("kuudra") > 0) {
			facts.add(new Fact(90, "Went down to see Kuudra. Came back up. My coat still smells of lava."));
		}
		if (d.get("soul") > 0) {
			facts.add(new Fact(68, "Found a soul tucked somewhere silly. It was very pleased to be found."));
		}
		if (d.get("trophy") > 0) {
			facts.add(new Fact(58, "Caught a trophy fish. Hung it on the wall inside my head."));
		}
		if (!d.levels.isEmpty()) {
			String skill = d.levels.iterator().next();
			facts.add(new Fact(92, d.levels.size() == 1 ? skill + " went up a level. Did a small dance. Nobody saw."
					: d.levels.size() + " skills went up a level. Did a small dance for each. Nobody saw any of them."));
		}
		if (d.islands.size() >= 3) {
			facts.add(new Fact(45, "Saw " + d.islands.size() + " islands. Took the long way round on purpose."));
		}
		long minutes = d.get("minutes");
		if (minutes >= 30) {
			facts.add(new Fact(30, minutes >= 120 ? "Up there for " + minutes / 60 + " hours. The sky was nice. The sky is always nice."
					: "Up there for " + minutes + " minutes. Short and sweet."));
		}
		long beaten = d.get("lb.kills");
		if (beaten > 0) {
			facts.add(new Fact(40, "You beat " + Words.count(beaten, "thing") + " down in the isles. I felt " + (beaten == 1 ? "it" : "every one") + ". Nice."));
		}
		long echoes = d.get("lb.echoes");
		if (echoes > 0) {
			facts.add(new Fact(38, echoes == 1 ? "Sent you an echo. Hope it landed soft." : "Sent you " + n(echoes) + " echoes. Hope they landed soft."));
		}

		List<String> out = new ArrayList<>();
		if (facts.isEmpty()) {
			out.add(pick(rng, "Didn't go up today. Stood in the light for a bit instead. It was fine.",
					"Quiet day. I looked at a cloud for a long time. It looked back.",
					"Nothing happened. I'm writing it down anyway, so you know I'm still here."));
		} else {
			facts.sort((a, b) -> Integer.compare(b.weight, a.weight));
			for (int i = 0; i < Math.min(MAX_LINES - 1, facts.size()); i++) {
				out.add(facts.get(i).line);
			}
		}
		out.add(pick(rng, "Your shadow.", "Back tomorrow. Shadows always come back.", "Write back. (You can't. I know. Still.)",
				"That's all. Go and stand in the light.", "Your shadow, who is tired but fine."));
		return out;
	}

	private static String n(long v) {
		return Mth.group(v);
	}

	private static String pick(Rng rng, String... options) {
		return options[rng.nextInt(options.length)];
	}
}
