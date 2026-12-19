package dev.softwarevault.lanternbound.game.skyblock;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * SkyBlock's own calendar. A SkyBlock day lasts twenty real minutes, a month has 31 of them
 * and a year has twelve months, so a whole year goes by in five days and four hours. Day one
 * of year one began on the 11th of June 2019 at 17:55 UTC, and every date since follows from
 * that, so the calendar can be worked out offline, with nothing to download.
 */
public final class SkyCalendar {
	public static final long EPOCH = 1_560_275_700_000L;
	public static final long DAY = 20 * 60_000L;
	public static final int MONTH_DAYS = 31;
	public static final long MONTH = MONTH_DAYS * DAY;
	public static final long YEAR = 12 * MONTH;

	public static final int EARLY_SPRING = 0;
	public static final int LATE_SPRING = 2;
	public static final int EARLY_SUMMER = 3;
	public static final int LATE_SUMMER = 5;
	public static final int AUTUMN = 7;
	public static final int EARLY_WINTER = 9;
	public static final int LATE_WINTER = 11;

	private static final String[] MONTHS = {"Early Spring", "Spring", "Late Spring", "Early Summer", "Summer", "Late Summer",
			"Early Autumn", "Autumn", "Late Autumn", "Early Winter", "Winter", "Late Winter"};

	private SkyCalendar() {
	}

	/** A SkyBlock date. Months count from 0 (Early Spring), days from 1. */
	public record Date(int year, int month, int day, int hour, int minute) {
		public String monthName() {
			return MONTHS[month];
		}

		/** "Autumn 29th, Year 528" */
		public String label() {
			return MONTHS[month] + " " + day + ordinal(day) + ", Year " + year;
		}

		/** Days since the start of the year, 0 to 371. */
		public int dayOfYear() {
			return month * MONTH_DAYS + day - 1;
		}

		/** True from the start of one day to the end of another, both in this year. */
		public boolean between(int fromMonth, int fromDay, int toMonth, int toDay) {
			int d = dayOfYear();
			return d >= fromMonth * MONTH_DAYS + fromDay - 1 && d <= toMonth * MONTH_DAYS + toDay - 1;
		}
	}

	public static Date at(long millis) {
		long since = Math.max(0, millis - EPOCH);
		int year = (int) (since / YEAR) + 1;
		long inYear = since % YEAR;
		int month = (int) (inYear / MONTH);
		long inMonth = inYear % MONTH;
		int day = (int) (inMonth / DAY) + 1;
		// a SkyBlock hour is fifty real seconds; the clock in the sidebar only ever shows tens of minutes
		long inDay = inMonth % DAY;
		int minutes = (int) (inDay * 24 * 60 / DAY);
		return new Date(year, month, day, minutes / 60, minutes % 60);
	}

	/** The real time at which a SkyBlock day begins. */
	public static long start(int year, int month, int day) {
		return EPOCH + (year - 1L) * YEAR + month * MONTH + (day - 1L) * DAY;
	}

	public static String monthName(int month) {
		return MONTHS[Math.floorMod(month, 12)];
	}

	/** The local calendar date on this computer, for things that follow the real year (December). */
	public static LocalDate realDate(long millis, ZoneId zone) {
		return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
	}

	/** "3h 20m" or "14m": how long until a moment, for menus. */
	public static String until(long now, long then) {
		long mins = Math.max(0, (then - now + 59_999) / 60_000);
		if (mins >= 48 * 60) {
			return mins / (24 * 60) + "d " + mins / 60 % 24 + "h";
		}
		return mins >= 60 ? mins / 60 + "h " + mins % 60 + "m" : mins + "m";
	}

	static String ordinal(int n) {
		if (n % 100 >= 11 && n % 100 <= 13) {
			return "th";
		}
		return switch (n % 10) {
			case 1 -> "st";
			case 2 -> "nd";
			case 3 -> "rd";
			default -> "th";
		};
	}
}
