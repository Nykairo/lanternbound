package dev.softwarevault.lanternbound.game.world;

import java.util.Map;

/**
 * Things on a map you can light, pop or pull: star posts on the Gloaming Stair, braziers on
 * the ice, the notes of the dawn song. Each kind has a prop while it waits and another once
 * it's done (or none, when it is gone for good).
 */
public final class Lamps {
	/**
	 * @param waiting prop shown before
	 * @param done    prop shown after, empty when the thing goes away
	 * @param verb    the little word that floats up when it happens
	 * @param sound   what it sounds like
	 * @param prompt  the word on the button when you stand next to it
	 */
	public record Kind(String waiting, String done, String verb, String sound, String prompt) {
	}

	private static final Map<String, Kind> KINDS = Map.ofEntries(
			Map.entry("star", new Kind("star_post", "star_post_lit", "A star!", "relight", "Light")),
			Map.entry("brazier", new Kind("brazier_cold", "brazier", "Warm!", "relight", "Light")),
			Map.entry("dream", new Kind("dream_bubble", "", "A dream...", "pop", "Peek")),
			Map.entry("lever", new Kind("mill_lever", "mill_lever_on", "Clunk!", "lever", "Pull")),
			Map.entry("note", new Kind("note_stone", "note_stone_lit", "A note!", "note", "Listen")),
			Map.entry("candle", new Kind("candle_cold", "candles", "Lit", "relight", "Light")),
			Map.entry("minute", new Kind("minute_shard", "", "A lost minute!", "pickup", "Take")),
			Map.entry("spark", new Kind("spark_glint", "", "A spark!", "relight", "Catch")),
			Map.entry("page", new Kind("lost_page", "", "A page!", "page", "Take")),
			Map.entry("letter", new Kind("loose_letter", "", "Got it!", "page", "Catch")),
			Map.entry("brass", new Kind("lantern_lost", "", "A lantern", "pickup", "Pick up")));

	private Lamps() {
	}

	public static Kind kind(String name) {
		Kind k = KINDS.get(name);
		if (k == null) {
			throw new IllegalArgumentException("unknown lamp kind " + name);
		}
		return k;
	}

	public static boolean exists(String name) {
		return KINDS.containsKey(name);
	}

	public static Iterable<String> kinds() {
		return KINDS.keySet();
	}

	/** The story flag that remembers one lamp is done. */
	public static String flag(String map, String kind, String id) {
		return "lamp." + map + "." + kind + "." + id;
	}
}
