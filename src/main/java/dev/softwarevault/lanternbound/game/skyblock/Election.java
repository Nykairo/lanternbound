package dev.softwarevault.lanternbound.game.skyblock;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.softwarevault.lanternbound.game.util.Json;

/**
 * Who runs SkyBlock this year, as the public Hypixel API tells it
 * (api.hypixel.net/v2/resources/skyblock/election, no key needed). A mayor serves from the
 * Late Spring 27th after their election until the next one ends a year later.
 *
 * @param year       the election the mayor won; they serve through the following year
 * @param candidates names running in the election that is open right now, most votes first
 * @param fetched    when the API was last read, in real time
 */
public record Election(String key, String name, List<String> perks, String minister, String ministerPerk,
		int year, List<String> candidates, long fetched) {

	public static final String URL = "https://api.hypixel.net/v2/resources/skyblock/election";

	/** When the mayor took office. */
	public long termStart() {
		return SkyCalendar.start(year + 1, SkyCalendar.LATE_SPRING, 27);
	}

	/** When the next election ends and somebody else may take over. */
	public long termEnd() {
		return SkyCalendar.start(year + 2, SkyCalendar.LATE_SPRING, 27);
	}

	/** True while this mayor is the one in office. */
	public boolean serving(long now) {
		return now >= termStart() && now < termEnd();
	}

	/** The mayor's name in lower case, which is how the isles look them up. */
	public String id() {
		return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
	}

	/**
	 * Reads the API's answer. Throws IllegalArgumentException when it isn't one, so a broken or
	 * half-downloaded reply never replaces a good one.
	 */
	@SuppressWarnings("unchecked")
	public static Election parse(String json, long now) {
		Map<String, Object> root;
		try {
			root = Json.parseObject(json);
		} catch (RuntimeException e) {
			throw new IllegalArgumentException("not JSON", e);
		}
		if (!Json.bool(root, "success", false) || !(root.get("mayor") instanceof Map)) {
			throw new IllegalArgumentException("no mayor in the reply");
		}
		Map<String, Object> mayor = (Map<String, Object>) root.get("mayor");
		String name = Json.str(mayor, "name", "").trim();
		if (name.isEmpty() || name.length() > 40) {
			throw new IllegalArgumentException("a mayor without a name");
		}
		List<String> perks = new ArrayList<>();
		for (Object o : Json.arr(mayor, "perks")) {
			if (o instanceof Map && perks.size() < 8) {
				String p = Json.str((Map<String, Object>) o, "name", "").trim();
				if (!p.isEmpty()) {
					perks.add(clip(p));
				}
			}
		}
		String minister = "";
		String ministerPerk = "";
		if (mayor.get("minister") instanceof Map) {
			Map<String, Object> m = (Map<String, Object>) mayor.get("minister");
			minister = clip(Json.str(m, "name", ""));
			if (m.get("perk") instanceof Map) {
				ministerPerk = clip(Json.str((Map<String, Object>) m.get("perk"), "name", ""));
			}
		}
		int year = (int) Json.num(Json.obj(mayor, "election"), "year", 0);
		if (year <= 0) {
			// whoever is in office now won the election that ended at the last Late Spring 27th
			SkyCalendar.Date d = SkyCalendar.at(now);
			year = d.year() - (d.dayOfYear() >= SkyCalendar.LATE_SPRING * SkyCalendar.MONTH_DAYS + 26 ? 1 : 2);
		}
		List<Map<String, Object>> running = new ArrayList<>();
		for (Object o : Json.arr(Json.obj(root, "current"), "candidates")) {
			if (o instanceof Map) {
				running.add((Map<String, Object>) o);
			}
		}
		running.sort((a, b) -> Long.compare(Json.num(b, "votes", 0), Json.num(a, "votes", 0)));
		List<String> candidates = new ArrayList<>();
		for (Map<String, Object> c : running) {
			String n = clip(Json.str(c, "name", ""));
			if (!n.isEmpty() && candidates.size() < 6) {
				candidates.add(n);
			}
		}
		return new Election(clip(Json.str(mayor, "key", "")), clip(name), List.copyOf(perks), minister, ministerPerk, year,
				List.copyOf(candidates), now);
	}

	private static String clip(String s) {
		String t = s == null ? "" : s.replaceAll("[\\p{Cntrl}§]", "").trim();
		return t.length() > 32 ? t.substring(0, 32) : t;
	}

	// --- remembered between sessions ----------------------------------------------------------

	public Map<String, Object> toJson() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("key", key);
		m.put("name", name);
		m.put("perks", new ArrayList<Object>(perks));
		m.put("minister", minister);
		m.put("ministerPerk", ministerPerk);
		m.put("year", year);
		m.put("candidates", new ArrayList<Object>(candidates));
		m.put("fetched", fetched);
		return m;
	}

	public static Election fromJson(Map<String, Object> m) {
		String name = Json.str(m, "name", "");
		if (name.isEmpty()) {
			return null;
		}
		List<String> perks = new ArrayList<>();
		Json.arr(m, "perks").forEach(o -> perks.add(String.valueOf(o)));
		List<String> candidates = new ArrayList<>();
		Json.arr(m, "candidates").forEach(o -> candidates.add(String.valueOf(o)));
		return new Election(Json.str(m, "key", ""), name, List.copyOf(perks), Json.str(m, "minister", ""),
				Json.str(m, "ministerPerk", ""), (int) Json.num(m, "year", 0), List.copyOf(candidates), Json.num(m, "fetched", 0));
	}
}
