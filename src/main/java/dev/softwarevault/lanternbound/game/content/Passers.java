package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Passer;
import dev.softwarevault.lanternbound.game.util.Rng;

/** Who walks up and down where, once a place has woken up, and what they mutter on the way. */
public final class Passers {
	/** A place to walk to, in tiles; with somewhere to look (0 and up) they stop there for a while. */
	public record Stop(float x, float y, int look) {
	}

	/** @param look the name in crowd.py */
	public record Walk(String look, float speed, List<Stop> way, List<String> lines) {
	}

	/** @param when flags in the way of the map files: all of them, "!" for not */
	private record Street(String when, List<Walk> walks) {
	}

	/** One of these for everybody on an isle, so they don't all talk at once and nobody says a thing twice running. */
	public static final class Hum {
		public float quiet = 3;
		private final List<String> lately = new ArrayList<>();

		public String next(List<String> lines, Rng rng) {
			String pick = lines.get(rng.nextInt(lines.size()));
			for (int i = 0; i < 6 && lately.contains(pick); i++) {
				pick = lines.get(rng.nextInt(lines.size()));
			}
			lately.add(pick);
			if (lately.size() > 5) {
				lately.remove(0);
			}
			return pick;
		}
	}

	private static final Map<String, Street> STREETS = new LinkedHashMap<>();
	private static final int UP = Actor.UP;

	private Passers() {
	}

	static {
		List<String> town = List.of("Red socks! On the line! Look at that red!", "It's evening. It's actually evening. I've nothing planned!", "I'd forgotten the baker hums.",
				"Mind the puddle. We've got puddles again!", "Is it late? How late is late?", "I'm going home. I've always wanted to say that.",
				"My shadow's moved. Did you see? It moved!", "Smell that? That's supper. That's what supper smells like.");
		street("lanternvale", "lit.lanternvale",
				walk("town_lady", 30, town, at(6, 19), at(19, 19), stop(24, 19.6f, UP), at(34, 19.6f)),
				walk("town_man", 28, town, at(7.5f, 4), at(7.5f, 13), at(10, 17.4f), at(17, 19)),
				walk("town_kid", 56, List.of("Tag! You're it! You didn't hear me but you're it!", "I'm not in bed! It's night and I'm not in bed!", "Odile's nice. She gave me a honey thing."), at(24.5f, 22.5f), at(24.5f, 13), at(24.5f, 18), at(19.5f, 18)),
				walk("town_old", 17, List.of("In my day it was always day.", "My knees say rain. We haven't had rain in a thousand years. Listen to them.", "Good evening. Ha! Good EVENING."), at(35.6f, 19.2f), at(41.5f, 19.2f)),
				walk("town_blue", 30, town, at(28.4f, 24), at(28.4f, 30.5f)));
		List<String> farm = List.of("It's hot! It's really hot! It's horrible! I love it!", "Third load today. There was never a third before.", "Bees. Actual bees. One of them shouted at me.", "That's gold, that is. Not real gold. Better.");
		street("haybarrow", "lit.haybarrow",
				walk("farm_man", 27, farm, at(6, 5.6f), at(11, 11.6f), at(17, 14.6f), at(23, 18), at(27.5f, 18.6f)),
				walk("farm_girl", 30, farm, at(33.5f, 26.4f), at(45, 27.8f)));
		List<String> dwarves = List.of("Hot stuff! Coming through! Hot stuff!", "Hear that? Forty hammers. I'm the one that's late.", "It's too heavy. It's perfect.", "Beard's singed again. Lovely.", "The King smiled. I saw teeth.");
		street("anvilheart", "lit.anvilheart",
				walk("dwarf_a", 26, dwarves, at(4, 17), at(19, 17), at(24, 16.6f), stop(24, 13, UP)),
				walk("dwarf_b", 25, dwarves, at(47, 16.8f), at(28.5f, 16.8f), at(27.4f, 13.4f)),
				walk("dwarf_c", 24, dwarves, at(6, 23.6f), at(12.8f, 23.6f)));
		street("mirefen", "lit.mirefen",
				walk("marsh_a", 20, List.of("Shh. They're awake now too.", "I caught a boot. It's my boot. I've been looking for that.", "I had the longest dream. It was mostly fish."), stop(17.4f, 11.4f, UP), stop(13, 11.4f, UP)),
				walk("marsh_b", 28, List.of("I slept for ages. What did I miss? Everything? Oh, good.", "Everybody's up! Marigold's run out of eggs!", "Don't wander near the edge at night. Force of habit, sorry."), at(37, 21), at(46, 21.4f)));
		street("cinder", "lit.cinder",
				walk("clan_a", 26, List.of("She lent me a book. It's about soup. I cried.", "I haven't hit anybody since Tuesday. We have Tuesdays now.", "The scholars can shout, you know. You just have to hide their pencils."), at(9, 21), at(17, 18.4f), stop(22.6f, 17.4f, Actor.RIGHT)),
				walk("archivist", 24, List.of("They let me hold the axe. I have never been so happy.", "He wants to know how the soup book ends. It ends with soup.", "Note to self: the clans hug. Bring a cushion."), at(38.6f, 16.4f), at(36, 15), at(32.5f, 15.6f), stop(28.4f, 16.6f, Actor.LEFT)));
		street("frostbell", "lit.frostbell",
				walk("snow_a", 26, List.of("New snow! It's this year's! We've got a this year!", "The bell woke my gran. She's out sledging.", "Careful. My sister's behind that snowman and she's armed."), at(16, 9), at(23.6f, 11.4f), at(30, 9.4f), at(35, 6.4f)),
				walk("snow_b", 50, List.of("You didn't see me. I'm behind a snowman.", "I've made eleven. That one's you."), at(16.4f, 17.4f), at(23.4f, 17.6f), at(23.4f, 14.4f)));

		List<String> market = List.of("Is this hour fresh?", "I'm only looking.", "Don't tell anybody you saw me. Who am I? Exactly.", "I came for a candle. I've bought a Thursday.", "Two minutes for that? I'll give you one.",
				"I've lost my mask. No, wait.", "Slightly used, he said. There's a whole afternoon missing!", "My wife thinks I'm asleep.", "You can hear it ticking through the paper.", "I sold a Monday once. Nobody's ever complained.");
		street("midnight", "",
				walk("mask_moon", 24, market, at(3.4f, 14.6f), stop(13, 14.2f, UP), at(22, 14.6f), stop(33, 14.2f, UP), at(44, 14.6f)),
				walk("mask_fox", 27, market, at(45, 16.2f), at(36, 16.2f), at(27, 16.2f), at(10, 16.2f)),
				walk("mask_plain", 23, market, stop(5, 14, UP), at(9, 14.8f), stop(33.8f, 14.4f, UP), stop(41, 14, UP)),
				walk("mask_cat", 22, market, stop(16.6f, 20.6f, UP), stop(23.8f, 20.6f, UP)),
				walk("mask_star", 54, List.of("I've got a whole coin! What's a coin buy? What's THAT buy?", "I'm a star. Obviously."), at(27.6f, 13.6f), at(22.6f, 13.6f), at(22.6f, 10.4f), at(27.6f, 10.8f)),
				walk("mask_owl", 20, List.of("He'll never sell Thirteen. He never has.", "Shh. Lot eleven. I've been saving."), stop(27.4f, 10, UP)),
				walk("mask_toad", 20, List.of("I bid a yawn. It was a good yawn.", "Is he going to start? I've only got all night."), stop(22.4f, 9.6f, UP)),
				walk("mask_moth", 21, market, stop(33.4f, 20.6f, UP)));
		List<String> moles = List.of("Mind your backs! Dew coming through!", "Sack of fog. Don't drop it. You'd never find it.", "Tea in four minutes. Three. I love three.", "Whose hat is this? It's mine. Good hat.", "We're making a MORNING! I've never made a morning!");
		street("nightmill", "h8.levers",
				walk("mole_a", 30, moles, stop(7, 15.4f, UP), at(13.4f, 15.4f), at(24, 16.6f), at(33.4f, 16.6f), at(34, 9), stop(35, 7.6f, UP)),
				walk("mole_b", 28, moles, at(40.4f, 9), at(40.4f, 12.8f), at(40.6f, 16.6f), at(28, 17)),
				walk("mole_c", 32, moles, stop(18.4f, 12, UP), at(18, 17), at(17.2f, 23), stop(22, 28, UP)));
	}

	private static Stop at(float x, float y) {
		return new Stop(x, y, -1);
	}

	private static Stop stop(float x, float y, int look) {
		return new Stop(x, y, look);
	}

	private static Walk walk(String look, float speed, List<String> lines, Stop... way) {
		return new Walk(look, speed, List.of(way), lines);
	}

	private static void street(String region, String when, Walk... walks) {
		STREETS.put(region, new Street(when, List.of(walks)));
	}

	public static float px(float tile) {
		return tile * 16;
	}

	public static float py(float tile) {
		return tile * 16;
	}

	/** Every way there is, for checking that nobody walks through a wall. */
	public static Map<String, List<Walk>> all() {
		Map<String, List<Walk>> out = new LinkedHashMap<>();
		STREETS.forEach((k, v) -> out.put(k, v.walks()));
		return out;
	}

	/** Under what circumstances anybody walks here at all; null if nobody ever does. */
	public static String when(String region) {
		Street s = STREETS.get(region);
		return s == null ? null : s.when();
	}

	public static List<Passer> out(String region, Hum hum, Rng rng) {
		List<Passer> all = new ArrayList<>();
		Street s = STREETS.get(region);
		if (s != null) {
			for (Walk w : s.walks()) {
				all.add(new Passer(w, hum, rng.nextInt(w.way().size()), rng.nextFloat()));
			}
		}
		return all;
	}
}
