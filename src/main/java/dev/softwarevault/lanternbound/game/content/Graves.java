package dev.softwarevault.lanternbound.game.content;

import java.util.List;
import java.util.Locale;

import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * Little stones in the Ossuary for the falls up in SkyBlock. The newest dozen get a stone
 * each; the count of all of them goes in the stats. Every stone gets an epitaph that fits
 * what happened, picked the same way every time so it never changes on you.
 */
public final class Graves {
	public static final int KEPT = 12;

	private Graves() {
	}

	/** Adds a stone for a fall, letting the oldest go once there are a dozen. */
	public static void dig(SaveGame save, String cause, String where, long now) {
		save.graves.add(new SaveGame.Grave(cause, where, now));
		while (save.graves.size() > KEPT) {
			save.graves.remove(0);
		}
		save.stats.add("deaths", 1);
	}

	/** What the stone says. */
	public static String epitaph(SaveGame.Grave g) {
		String c = g.cause().toLowerCase(Locale.ROOT).replaceAll("[.!]+$", "").trim();
		int pick = (int) Math.floorMod(g.when() / 1000 * 31 + c.hashCode(), 3);
		String killer = killer(g.cause());
		if (c.contains("became a ghost")) {
			return pick(pick, "Became a ghost. Still came to work.",
					"Kept helping the team, from slightly further away.",
					"A ghost now, briefly. Haunted the boss out of spite.");
		}
		if (c.contains("void")) {
			return pick(pick, "Fell into the void. Again.", "Took one step too many.",
					"The void said hello. You said it back.");
		}
		if (c.contains("burn") || c.contains("fire") || c.contains("lava")) {
			return pick(pick, "Got a bit too warm.", "Stood in the fire. It was not a good idea.",
					"Toasted, lightly, on both sides.");
		}
		if (c.contains("drown")) {
			return pick(pick, "Forgot to breathe. Happens to the best of us.", "Tried to live in the sea. The sea said no.",
					"Went for a swim. A long one.");
		}
		if (c.contains("suffocat")) {
			return pick(pick, "Wanted a little more air.", "Got stuck in a wall, somehow.", "Ran out of room, then out of air.");
		}
		if (c.contains("fell") || c.contains("fall")) {
			return pick(pick, "Found the ground, quickly.", "Jumped, did not land well.", "Fell a long way, bravely.");
		}
		if (!killer.isEmpty()) {
			return pick(pick, "Bested by " + killer + ". We don't talk about it.",
					"Here lies a brave soul. " + killer + " was braver, just this once.",
					"Lost an argument with " + killer + ".");
		}
		return pick(pick, "Simply fell over. Got up again.", "Fell up in the sky. Respawned, as one does.",
				"A small setback, on a big adventure.");
	}

	/** Who did it, from "were killed by Zombie Villager and became a ghost.", or "". */
	public static String killer(String cause) {
		String c = cause.replaceAll("[.!]+$", "").trim();
		int at = c.indexOf("killed by ");
		if (at < 0) {
			at = c.indexOf("slain by ");
			if (at >= 0) {
				at += "slain by ".length();
			}
		} else {
			at += "killed by ".length();
		}
		if (at < 0 || at >= c.length()) {
			return "";
		}
		String who = c.substring(at);
		int and = who.indexOf(" and became");
		if (and >= 0) {
			who = who.substring(0, and);
		}
		who = who.trim();
		return who.length() > 26 ? who.substring(0, 26).trim() : who;
	}

	private static String pick(int i, String a, String b, String c) {
		return List.of(a, b, c).get(i);
	}
}
