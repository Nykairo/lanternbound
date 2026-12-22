package dev.softwarevault.lanternbound.game.content;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The story's birthday: once a year, on the day it was started, Hearthstead throws a party.
 * There's a cake, people you've met come by, and the cake has a present in it, once a year.
 * A story started on the 29th of February has its party on the 28th in other years.
 */
public final class Birthday {
	/** Friends who might come, in the order you would have met them, with where they live. */
	private static final String[][] GUESTS = {
			{"tamsin", "lanternvale"}, {"bramble", "lanternvale"}, {"tuck", "haybarrow"}, {"sable", "whisperwood"},
			{"ysolde", "lunewild"}, {"nix", "silkthorn"}, {"gizzle", "anvilheart"}, {"marigold", "mirefen"},
			{"brakka", "cinder"}, {"quenna", "starfall"}, {"tinsel", "frostbell"}, {"ladle", "longtable"},
			{"crumb", "longtable"}, {"nan", "storybook"}, {"nell", "dreamsea"}, {"talon", "owlwood"},
			{"tock", "gulf"}, {"grist", "nightmill"}, {"lark", "choir"}, {"hoar", "rimeglass"}};
	public static final int MAX_GUESTS = 8;
	public static final String[] TOASTS = {
			"Happy story-day!", "Another year of you!", "Many happy returns, little lamplighter.", "Cake! Finally!",
			"To many more!", "Make a wish before Pip eats the candles.", "You don't look a day older.",
			"I brought nothing, but I sang loudly."};

	private Birthday() {
	}

	/** True on the story's birthday, from the first anniversary on. */
	public static boolean today(SaveGame save, long now, ZoneId zone) {
		return age(save, now, zone) > 0;
	}

	/** How many years old the story turns today, or 0 when today isn't its birthday. */
	public static int age(SaveGame save, long now, ZoneId zone) {
		if (save == null || save.created <= 0) {
			return 0;
		}
		LocalDate born = Instant.ofEpochMilli(save.created).atZone(zone).toLocalDate();
		LocalDate day = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
		int years = day.getYear() - born.getYear();
		if (years <= 0) {
			return 0;
		}
		// plusYears turns the 29th of February into the 28th when the year has none
		return born.plusYears(years).equals(day) ? years : 0;
	}

	/** Who comes this year: friends from places you've been, at most eight, never one already here. */
	public static List<String> guests(SaveGame save, java.util.Set<String> alreadyHere) {
		List<String> out = new ArrayList<>();
		for (String[] g : GUESTS) {
			if (out.size() >= MAX_GUESTS) {
				break;
			}
			boolean known = save.world.visited.contains(g[1]) || save.world.flags.contains("met." + g[0]);
			if (known && !alreadyHere.contains(g[0])) {
				out.add(g[0]);
			}
		}
		return out;
	}

	/** True when this year's present has not been taken yet. */
	public static boolean giftWaiting(SaveGame save, long now, ZoneId zone) {
		int year = Instant.ofEpochMilli(now).atZone(zone).getYear();
		return today(save, now, zone) && !String.valueOf(year).equals(save.world.marks.get("birthday"));
	}
}
