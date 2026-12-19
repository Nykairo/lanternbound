package dev.softwarevault.lanternbound.game.skyblock;

import static dev.softwarevault.lanternbound.game.skyblock.SkyCalendar.AUTUMN;
import static dev.softwarevault.lanternbound.game.skyblock.SkyCalendar.EARLY_SPRING;
import static dev.softwarevault.lanternbound.game.skyblock.SkyCalendar.EARLY_SUMMER;
import static dev.softwarevault.lanternbound.game.skyblock.SkyCalendar.EARLY_WINTER;
import static dev.softwarevault.lanternbound.game.skyblock.SkyCalendar.LATE_WINTER;

import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * The SkyBlock events the isles celebrate along with the sky. Up there most of them last an
 * hour; down here the lamps stay dressed a while longer, so a player who wasn't online for the
 * hour itself still gets to see it.
 * <ul>
 * <li>The Spooky Festival is on Autumn 29th to 31st. The isles keep it all of Autumn.</li>
 * <li>Jerry's Workshop opens for all of Late Winter, and for the whole of December down here.</li>
 * <li>The New Year is Late Winter 29th to 31st. The fireworks go on into Early Spring 3rd, and
 * come out again on the real New Year's Eve and New Year's Day.</li>
 * <li>The Traveling Zoo stops by on Early Summer and Early Winter 1st to 3rd. Its wagon waits in
 * Lanternvale until the 6th.</li>
 * </ul>
 */
public enum Festival {
	SPOOKY("spooky", "The Spooky Festival", "A pumpkin on every lamp"),
	WINTER("winter", "Jerry's Workshop is open", "Snow on the isles, gifts by the lamps"),
	NEW_YEAR("new_year", "A new year in the sky", "Cake in the square, fireworks after dark"),
	ZOO("zoo", "The Traveling Zoo", "A wagon of odd pets in Lanternvale");

	public final String id;
	public final String title;
	public final String sub;

	Festival(String id, String title, String sub) {
		this.id = id;
		this.title = title;
		this.sub = sub;
	}

	/** Whether the isles are dressed for it at this moment. */
	public boolean on(long millis, ZoneId zone) {
		return !occurrence(millis, zone).isEmpty();
	}

	/**
	 * Names this stretch of the festival, like "spooky.528" or "winter.d2026", or "" when it isn't
	 * on. Each stretch has one notice to take, so the key is what remembers it was taken.
	 */
	public String occurrence(long millis, ZoneId zone) {
		SkyCalendar.Date d = SkyCalendar.at(millis);
		LocalDate real = SkyCalendar.realDate(millis, zone);
		return switch (this) {
			case SPOOKY -> d.month() == AUTUMN ? id + "." + d.year() : "";
			case WINTER -> d.month() == LATE_WINTER ? id + "." + d.year()
					: real.getMonth() == Month.DECEMBER ? id + ".d" + real.getYear() : "";
			case NEW_YEAR -> {
				if (d.between(LATE_WINTER, 29, LATE_WINTER, 31)) {
					yield id + "." + d.year();
				}
				if (d.between(EARLY_SPRING, 1, EARLY_SPRING, 3)) {
					yield id + "." + (d.year() - 1);
				}
				boolean eve = real.getMonth() == Month.DECEMBER && real.getDayOfMonth() == 31;
				boolean day = real.getMonth() == Month.JANUARY && real.getDayOfMonth() == 1;
				yield eve || day ? id + ".r" + (eve ? real.getYear() : real.getYear() - 1) : "";
			}
			case ZOO -> (d.month() == EARLY_SUMMER || d.month() == EARLY_WINTER) && d.day() <= 6
					? id + "." + d.year() + "." + d.month() : "";
		};
	}

	/** Every festival on right now, in the order they're declared. */
	public static List<Festival> active(long millis, ZoneId zone) {
		List<Festival> out = new ArrayList<>(2);
		for (Festival f : values()) {
			if (f.on(millis, zone)) {
				out.add(f);
			}
		}
		return out;
	}

	/**
	 * When this festival next starts by the SkyBlock calendar (the real-world dates aside), or
	 * now if it's on. Used by the menu to say how long there is to wait.
	 */
	public long nextStart(long millis) {
		SkyCalendar.Date d = SkyCalendar.at(millis);
		long best = Long.MAX_VALUE;
		for (int y = d.year(); y <= d.year() + 1; y++) {
			for (long s : starts(y)) {
				if (s + span() > millis && s < best) {
					best = s;
				}
			}
		}
		return Math.max(millis, best);
	}

	private long[] starts(int year) {
		return switch (this) {
			case SPOOKY -> new long[] {SkyCalendar.start(year, AUTUMN, 1)};
			case WINTER -> new long[] {SkyCalendar.start(year, LATE_WINTER, 1)};
			case NEW_YEAR -> new long[] {SkyCalendar.start(year, LATE_WINTER, 29)};
			case ZOO -> new long[] {SkyCalendar.start(year, EARLY_SUMMER, 1), SkyCalendar.start(year, EARLY_WINTER, 1)};
		};
	}

	/** How long one stretch lasts by the SkyBlock calendar. */
	private long span() {
		return switch (this) {
			case SPOOKY, WINTER -> SkyCalendar.MONTH;
			case NEW_YEAR -> 6 * SkyCalendar.DAY;
			case ZOO -> 6 * SkyCalendar.DAY;
		};
	}

	public static Festival byId(String id) {
		for (Festival f : values()) {
			if (f.id.equals(id)) {
				return f;
			}
		}
		return null;
	}
}
