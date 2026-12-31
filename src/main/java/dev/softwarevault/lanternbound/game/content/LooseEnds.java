package dev.softwarevault.lanternbound.game.content;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.Quests;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;

/**
 * Up to 1.5 a story could get stuck when the game was closed at the wrong moment. Whoever beat a great foe and
 * left on the results had the foe behind them, but never heard what comes after it, and that's where lanterns
 * are lit and gates are opened. Whoever left in the middle of a talk had begun it, but never got to the quest at
 * the end of it. This finds such places in a save, so that everything can be told after all.
 */
public final class LooseEnds {
	/** An ending nobody has heard: where it happens, and its label. */
	public record End(String region, String label) {
	}

	/** Endings that leave something else behind than a flag of their own. */
	private static final Map<String, String> LEAVES = Map.of("gulp", "hollis.home", "nocturne", "morning");

	/** Things that are counted: where, the label that does it, and what the last one of them leaves behind. */
	private record Count(String region, String label, String leaves) {
	}

	private static final List<Count> COUNTS = List.of(
			new Count("gloaming", "lit_gloaming_star", "h1.stars"),
			new Count("longtable", "lt_check_seated", "h2.seated"),
			new Count("storybook", "sb_check_endings", "h3.endings"),
			new Count("dreamsea", "ds_dream_count", "h4.dreams_done"),
			new Count("nightmill", "nm_levers_count", "h8.levers"),
			new Count("rimeglass", "lit_rimeglass_brazier", "h10.warm"),
			new Count("choir", "lit_choir_note", "h11.song"));

	/** A scene that says when it begins and when it is over, the isle it ends on, and what else it has done by then. */
	private record Half(String begun, String over, String isle, List<String> also) {
	}

	private static final List<Half> HALVES = List.of(
			new Half("h1.stars", "h1.sun_named", "", List.of()),
			new Half("h7.swallowed", "h7.in", "belly", List.of("sun.away")));

	private LooseEnds() {
	}

	/**
	 * Takes back the beginning of whatever was cut off before it had got anywhere, so that it can begin once more:
	 * the people have their mark back, and the places where something happens by itself are open again. Apart from
	 * old saves this is for a talk whose words have been changed by an update while somebody was in the middle of it.
	 *
	 * @return the flags that are gone now
	 */
	public static Set<String> takeBack(SaveGame save, Script script, Quests quests) {
		Set<String> flags = save.world.flags;
		Set<String> back = new TreeSet<>();
		for (Half h : HALVES) {
			if (flags.contains(h.begun()) && !flags.contains(h.over()) && !save.world.region.equals(h.isle())) {
				back.add(h.begun());
				back.addAll(h.also());
			}
		}
		// what every talk is bound to end with, whichever way it goes, once it has set a flag
		Map<String, Set<String>> known = new HashMap<>();
		Map<String, Set<String>> owed = new HashMap<>();
		script.all().forEach((label, lines) -> {
			for (int i = 0; i < lines.size(); i++) {
				if (lines.get(i) instanceof Script.Cmd c && c.name().equals("flag") && flags.contains(c.args()[0])) {
					Set<String> bound = bound(script, label, i + 1, known);
					owed.merge(c.args()[0], bound == null ? Set.of() : bound, LooseEnds::both);
				}
			}
		});
		owed.forEach((flag, given) -> {
			for (String what : given) {
				if (what.startsWith(DID)) {
					if (save.quests.awaits(quests, what.substring(DID.length()))) {
						back.add(flag);
					}
					continue;
				}
				QuestDef def = quests.get(what);
				if (def != null && (def.type == QuestDef.Type.STORY || def.type == QuestDef.Type.TALE) && !save.quests.isActive(what)
						&& !flags.contains("done." + what) && !save.quests.hasCompleted(what)) {
					back.add(flag);
				}
			}
		});
		back.retainAll(flags);
		flags.removeAll(back);
		return back;
	}

	private static final String DID = "did ";

	/**
	 * The quests that are sure to be given from a certain line of a talk on, and the deeds that are sure to be
	 * done; null for a way that only goes round in a circle.
	 */
	private static Set<String> bound(Script script, String label, int from, Map<String, Set<String>> known) {
		String place = label + " " + from;
		if (known.containsKey(place)) {
			return known.get(place);
		}
		known.put(place, null);
		Set<String> out = new HashSet<>();
		List<Script.Line> lines = script.has(label) ? script.label(label) : List.of();
		for (int i = from; i < lines.size(); i++) {
			Set<String> then = Set.of();
			switch (lines.get(i)) {
				case Script.Cmd c when c.name().equals("quest") -> {
					out.add(c.args()[0]);
					continue;
				}
				case Script.Cmd c when c.name().equals("did") -> {
					out.add(DID + c.args()[0].replaceFirst("\\.", ":"));
					continue;
				}
				case Script.Cmd c when c.name().equals("travel") -> then = c.target().isEmpty() ? then : bound(script, c.target(), 0, known);
				case Script.Cmd c when !STOPS.contains(c.name()) -> {
					continue;
				}
				case Script.Say s when s.options().isEmpty() -> {
					continue;
				}
				case Script.Say s -> {
					then = null;
					for (Script.Option o : s.options()) {
						then = both(then, bound(script, o.target(), 0, known));
					}
				}
				case Script.Cond c -> then = both(bound(script, c.target(), 0, known), bound(script, label, i + 1, known));
				case Script.Jump j -> then = bound(script, j.target(), 0, known);
				default -> {
				}
			}
			if (then != null) {
				out.addAll(then);
			}
			break;
		}
		known.put(place, out);
		return out;
	}

	/** Commands after which a talk is over, and nobody can say what comes next. */
	private static final Set<String> STOPS = Set.of("boss", "race", "melody", "shop", "board", "patrol", "hats", "rematch", "menu", "smith", "retire");

	private static Set<String> both(Set<String> a, Set<String> b) {
		if (a == null || b == null) {
			return a == null ? b : a;
		}
		Set<String> out = new HashSet<>(a);
		out.retainAll(b);
		return out;
	}

	public static End find(SaveGame save, Script script, ScriptRunner.Host host) {
		Set<String> flags = save.world.flags;
		for (Count c : COUNTS) {
			if (!flags.contains(c.leaves()) && leads(script, c.label(), c.leaves(), host)) {
				return new End(c.region(), c.label());
			}
		}
		for (List<Script.Line> lines : script.all().values()) {
			for (Script.Line line : lines) {
				if (!(line instanceof Script.Cmd c) || !c.name().equals("boss") || c.target().isEmpty()) {
					continue;
				}
				String boss = c.args()[0];
				if (flags.contains("boss." + boss) && untold(boss, script.label(c.target()), flags)) {
					return new End(Bosses.get(boss).region(), c.target());
				}
			}
		}
		return null;
	}

	/** Whether this label would set that flag, the way things are. */
	private static boolean leads(Script script, String label, String flag, ScriptRunner.Host host) {
		for (Script.Line line : script.label(label)) {
			if (line instanceof Script.Cond c && host.test(c.test(), c.args()) != c.negate()) {
				return script.has(c.target()) && leads(script, c.target(), flag, host);
			}
			if (line instanceof Script.Jump j) {
				return script.has(j.target()) && leads(script, j.target(), flag, host);
			}
			if (line instanceof Script.Say s && !s.options().isEmpty()) {
				String first = s.options().get(0).target();
				return script.has(first) && leads(script, first, flag, host);
			}
			if (line instanceof Script.Cmd c && c.name().equals("flag") && c.args()[0].equals(flag)) {
				return true;
			}
		}
		return false;
	}

	private static boolean untold(String boss, List<Script.Line> ending, Set<String> flags) {
		String leaves = LEAVES.get(boss);
		if (leaves != null) {
			return !flags.contains(leaves);
		}
		if (boss.equals("lady_talon")) {
			// she only lets go of the sun; later on it gets lost once more, and that's another story
			return flags.contains("sun.away") && !flags.contains("h7.swallowed");
		}
		for (Script.Line line : ending) {
			if (line instanceof Script.Cmd c && c.name().equals("flag") && !flags.contains(c.args()[0])) {
				return true;
			}
		}
		return false;
	}
}
