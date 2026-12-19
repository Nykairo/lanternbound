package dev.softwarevault.lanternbound.game.save;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.util.Json;

/**
 * What the shadow got up to, day by day: plain counts of what SkyBlock showed the mod, kept
 * for the last two weeks. The diary page turns them into words.
 */
public final class Diary {
	public static final int KEEP = 14;

	public static final class Day {
		public final long day;
		public final Map<String, Long> counts = new LinkedHashMap<>();
		/** The rarest thing that dropped, and how rare. */
		public String drop = "";
		public int dropTier;
		public final Set<String> islands = new LinkedHashSet<>();
		public final Set<String> levels = new LinkedHashSet<>();

		Day(long day) {
			this.day = day;
		}

		public void add(String key, long n) {
			if (n > 0) {
				counts.merge(key, n, Long::sum);
			}
		}

		public long get(String key) {
			return counts.getOrDefault(key, 0L);
		}

		public boolean empty() {
			return counts.isEmpty() && drop.isEmpty() && islands.isEmpty() && levels.isEmpty();
		}

		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("day", day);
			m.put("counts", new LinkedHashMap<String, Object>(counts));
			if (!drop.isEmpty()) {
				m.put("drop", drop);
				m.put("dropTier", dropTier);
			}
			m.put("islands", new ArrayList<Object>(islands));
			m.put("levels", new ArrayList<Object>(levels));
			return m;
		}

		static Day read(Map<String, Object> m) {
			Day d = new Day(Json.num(m, "day", 0));
			Json.obj(m, "counts").forEach((k, v) -> {
				if (v instanceof Number n && n.longValue() > 0) {
					d.counts.put(k, n.longValue());
				}
			});
			d.drop = Json.str(m, "drop", "");
			d.dropTier = (int) Json.num(m, "dropTier", 0);
			Json.arr(m, "islands").forEach(o -> d.islands.add(String.valueOf(o)));
			Json.arr(m, "levels").forEach(o -> d.levels.add(String.valueOf(o)));
			return d;
		}
	}

	private final Map<Long, Day> days = new LinkedHashMap<>();

	/** The page for a day, started if need be; pages older than two weeks are let go. */
	public Day day(long day) {
		Day d = days.get(day);
		if (d == null) {
			d = new Day(day);
			days.put(day, d);
			days.keySet().removeIf(k -> k <= day - KEEP);
		}
		return d;
	}

	public Day peek(long day) {
		return days.get(day);
	}

	/** Every day with something written, newest first. */
	public List<Day> pages() {
		List<Day> out = new ArrayList<>(days.values());
		out.removeIf(Day::empty);
		out.sort((a, b) -> Long.compare(b.day, a.day));
		return out;
	}

	List<Object> toJson() {
		List<Object> out = new ArrayList<>();
		for (Day d : days.values()) {
			if (!d.empty()) {
				out.add(d.toJson());
			}
		}
		return out;
	}

	@SuppressWarnings("unchecked")
	void read(List<Object> list) {
		days.clear();
		for (Object o : list) {
			if (o instanceof Map) {
				Day d = Day.read((Map<String, Object>) o);
				days.put(d.day, d);
			}
		}
	}
}
