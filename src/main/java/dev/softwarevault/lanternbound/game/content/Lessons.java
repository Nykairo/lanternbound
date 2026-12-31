package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.BossDef.Move.Kind;

/** What there is to learn from losing: one line about the thing that hurt the most, and another one next time. */
public final class Lessons {
	private Lessons() {
	}

	private static final Map<Kind, String> ABOUT = new EnumMap<>(Kind.class);

	static {
		// what everybody does
		ABOUT.put(Kind.RING, "A ring of shots gets thinner the further it goes. Wait for it a few steps back.");
		ABOUT.put(Kind.SPIRAL, "When shots come out in arms, walk round with them instead of against them.");
		ABOUT.put(Kind.FAN, "A fan is aimed at where you are. Step aside when it is thrown, not before.");
		ABOUT.put(Kind.SLAM, "The circles come down where you stand, one after the other. Keep walking until they stop.");
		ABOUT.put(Kind.RAIN, "A red circle fills up before it hits. The empty ones still have time.");
		ABOUT.put(Kind.CHARGE, "The dotted line is where it is going to run. Step off it sideways, not backwards.");
		ABOUT.put(Kind.LEAP, "When it jumps, it lands where you were. Then come the shots, so don't stand close.");
		ABOUT.put(Kind.SUMMON, "Its helpers are weak on their own. Clear them away before they are many.");
		ABOUT.put(Kind.SWEEP, "The turning lines are like the hands of a clock. Go round with them, close to the middle.");
		ABOUT.put(Kind.NOVA, "When the whole ground round it lights up, get out first and hit later.");
		ABOUT.put(Kind.WAVE, "There is always a gap in the ring. Look for it early and walk to it.");
		ABOUT.put(Kind.CURTAIN, "The wall of shots has a gap in it. Running away only means it finds you in a corner.");
		ABOUT.put(Kind.DARK, "When the lights are out, what is dangerous still glows. Stay near the middle and wait.");
		// what only one of them does
		ABOUT.put(Kind.TOLL, "The rings of the bell go right over you if you roll through them. Far away they can't reach you.");
		ABOUT.put(Kind.REAP, "Its blades only come round in front. When it winds up, be behind it.");
		ABOUT.put(Kind.ROOTS, "The roots run after you in a line. Turn off sharply at the last moment and they go past.");
		ABOUT.put(Kind.WEB, "The threads don't hurt, they hold your feet. Never fight between two of them.");
		ABOUT.put(Kind.PLATES, "Only the plates that glow will burn. Then it's the other ones, so step back again.");
		ABOUT.put(Kind.DIVE, "While it is under the mud, keep moving. It comes up beneath whoever waits for it.");
		ABOUT.put(Kind.MAGMA, "Fire that lands stays there. Lead it to the edges and keep the middle free.");
		ABOUT.put(Kind.GUARD, "Leave the shield alone. A blow from behind breaks it.");
		ABOUT.put(Kind.GALE, "Lean against the wind, and be on the side it blows from before it starts.");
		ABOUT.put(Kind.REWIND, "Every shot that missed you comes home again. Don't stand on its way back.");
		ABOUT.put(Kind.LAMPS, "While one of his lamps burns he can hardly be hurt. The lamps first, then him.");
		ABOUT.put(Kind.MIRAGE, "Only the real stag has a shadow. The others are moonlight, but they still trample you.");
		ABOUT.put(Kind.REFRACT, "The big shards break into three on the way. Far back there is more room between them.");
		ABOUT.put(Kind.SHARDS, "Every crystal it leaves standing breaks when it howls. Don't fight next to one.");
		ABOUT.put(Kind.HOWL, "When it lifts its head to howl, all the crystals break at once. Be nowhere near them.");
		ABOUT.put(Kind.KEYS, "A key in the floor strikes along its row and its column. Diagonal from it you're safe.");
		ABOUT.put(Kind.FEAST, "Whatever reaches it gets eaten and makes it stronger. When the bell rings, catch its supper.");
		ABOUT.put(Kind.SCRIBBLE, "Wet ink dries into a wall. Be on the open side of it before it does.");
		ABOUT.put(Kind.STAMPEDE, "The herd runs in lanes and one of them stays empty. Find it before you hear them.");
		ABOUT.put(Kind.GAZE, "Her eyes sweep round like a lamp. Walk behind the light, and roll if it catches up with you.");
		ABOUT.put(Kind.SOLD, "When the price tag is on you, hit the lot until it comes off. Don't run.");
		ABOUT.put(Kind.SWALLOW, "When it breathes in, turn round and run at once. Its shots are drawn in as well.");
		ABOUT.put(Kind.COGS, "The cogwheels roll straight on and bounce off the walls. Stay away from the walls.");
		ABOUT.put(Kind.FOOTSTEPS, "The ground bites where you have just been. Keep going, and never turn back.");
		ABOUT.put(Kind.RIME, "On the ice your feet don't stop when you do. Fight from the bare ground.");
		ABOUT.put(Kind.SILENCE, "When it goes quiet, be quiet too. No swing, no roll, no skill. Walking is all right.");
		ABOUT.put(Kind.SUNSPOT, "Stay in the last patch of sunlight and go where it goes. Outside it the night bites.");
		ABOUT.put(Kind.MIDNIGHT, "The strokes go round like the hours on a clock. Follow them round, and don't wait in the middle.");
		ABOUT.put(Kind.FORGET, "Without your name you have no skills. Pick up the letters first, then fight.");
	}

	private static final List<String> ALWAYS = List.of(
			"Roll at the very last moment, right through the blow, and your next hit lands twice as well.",
			"Something to eat on the quick key is worth a second try. A cook always has some.",
			"Nobody minds if you come back with a better blade. Boards, patrols and the smith can help.");

	/**
	 * @param pain how much each kind of move has taken from the hero in this fight
	 * @param lost how many times in a row it has been lost now, from one
	 */
	public static String after(BossDef boss, Map<Kind, Integer> pain, int lost) {
		List<Kind> own = new ArrayList<>();
		List<Kind> other = new ArrayList<>();
		for (BossDef.Stage s : boss.stages()) {
			for (BossDef.Move m : s.moves()) {
				List<Kind> to = m.kind().signature() ? own : other;
				if (!to.contains(m.kind()) && ABOUT.containsKey(m.kind())) {
					to.add(m.kind());
				}
			}
		}
		// its own trick first, then whatever hurt the most, then what works everywhere
		other.sort((a, b) -> pain.getOrDefault(b, 0) - pain.getOrDefault(a, 0));
		own.sort((a, b) -> pain.getOrDefault(b, 0) - pain.getOrDefault(a, 0));
		List<String> all = new ArrayList<>();
		own.forEach(k -> all.add(ABOUT.get(k)));
		all.add(ALWAYS.get(0));
		other.stream().filter(k -> pain.getOrDefault(k, 0) > 0).limit(3).forEach(k -> all.add(ABOUT.get(k)));
		all.addAll(ALWAYS.subList(1, ALWAYS.size()));
		return all.get(Math.floorMod(lost - 1, all.size()));
	}

	/** The line about a move, or null. For tests. */
	public static String about(Kind kind) {
		return ABOUT.get(kind);
	}
}
