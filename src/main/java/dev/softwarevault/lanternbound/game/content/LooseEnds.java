package dev.softwarevault.lanternbound.game.content;

import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Script;

/**
 * Up to 1.5 a story could get stuck: whoever beat a great foe and closed the game on the results had the foe
 * behind them, but never heard what comes after it, and that's where lanterns are lit and gates are opened.
 * This finds such an ending in a save, so that it can be told after all.
 */
public final class LooseEnds {
	/** An ending nobody has heard: where it happens, and its label. */
	public record End(String region, String label) {
	}

	/** Endings that leave something else behind than a flag of their own. */
	private static final Map<String, String> LEAVES = Map.of("gulp", "hollis.home", "nocturne", "morning");

	private LooseEnds() {
	}

	public static End find(SaveGame save, Script script) {
		Set<String> flags = save.world.flags;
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
