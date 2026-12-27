package dev.softwarevault.lanternbound.game.skyblock;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.util.Json;

/**
 * What the game knows about the player up in SkyBlock, one of these per SkyBlock profile:
 * skill and slayer levels, how far down the catacombs and into the mountain they are, and
 * how good their equipment is. Quests are fitted to it (see the quest package). Everything
 * may be unknown, and then it is -1 rather than a guess.
 */
public final class SkyProfile {
	/** The six slayers: their families as quests name them, the XP of each level and their highest tier. */
	public enum Slayer {
		ZOMBIE("zombie", "Zombie", 5, 5, 15, 200, 1_000, 5_000, 20_000, 100_000, 400_000, 1_000_000),
		SPIDER("spider", "Spider", 5, 5, 15, 200, 1_000, 5_000, 20_000, 100_000, 400_000, 1_000_000),
		WOLF("wolf", "Wolf", 5, 10, 30, 250, 1_500, 5_000, 20_000, 100_000, 400_000, 1_000_000),
		ENDERMAN("enderman", "Enderman", 4, 10, 30, 250, 1_500, 5_000, 20_000, 100_000, 400_000, 1_000_000),
		BLAZE("blaze", "Blaze", 4, 10, 30, 250, 1_500, 5_000, 20_000, 100_000, 400_000, 1_000_000),
		VAMPIRE("vampire", "Vampire", 5, 20, 75, 240, 840, 2_400);

		public final String family;
		public final String label;
		/** The highest tier this boss comes in. */
		public final int tiers;
		private final long[] xp;

		Slayer(String family, String label, int tiers, long... xp) {
			this.family = family;
			this.label = label;
			this.tiers = tiers;
			this.xp = xp;
		}

		public int maxLevel() {
			return xp.length;
		}

		public int levelFor(long amount) {
			int level = 0;
			while (level < xp.length && amount >= xp[level]) {
				level++;
			}
			return level;
		}

		public static Slayer of(String family) {
			for (Slayer s : values()) {
				if (s.family.equals(family)) {
					return s;
				}
			}
			return null;
		}

		/** "Zombie", "REVENANT_HORROR", "zombie": whatever a slayer is called somewhere. */
		public static Slayer named(String name) {
			String n = name.toLowerCase(Locale.ROOT);
			for (Slayer s : values()) {
				if (n.contains(s.family)) {
					return s;
				}
			}
			return n.contains("revenant") ? ZOMBIE : n.contains("tarantula") ? SPIDER : n.contains("sven") ? WOLF : n.contains("voidgloom") ? ENDERMAN
					: n.contains("demonlord") ? BLAZE : n.contains("bloodfiend") ? VAMPIRE : null;
		}
	}

	/** The other numbers that say how far someone has come. */
	public enum Stat {
		SKYBLOCK("SkyBlock level"), CATACOMBS("Catacombs"), MOUNTAIN("Heart of the Mountain"), FOREST("Heart of the Forest"),
		/** Accessory power, which used to be called magical power. */
		POWER("Accessory power"),
		/** Standing with the faction on the Crimson Isle. */
		REPUTATION("Reputation"),
		/** Enigma Souls found, and how many there are. */
		ENIGMA("Enigma Souls"), ENIGMA_ALL("all Enigma Souls"),
		/** The deepest floor cleared: 0 the Entrance, 1 to 7, then 8 to 14 for Master Mode. */
		FLOOR("deepest floor"),
		/** The highest tier of Kuudra beaten. */
		KUUDRA("Kuudra tier"),
		/** What the most health and defense ever seen are worth, 0 to 100. */
		TOUGH("toughness");

		public final String label;

		Stat(String label) {
			this.label = label;
		}
	}

	/** What a job is about, for judging how good somebody is at it. */
	public enum Trade {
		FIGHT, DIG, CHOP, FARM, FISH, HUNT, MAGIC, DEEP, RIFT, ANY
	}

	/** How somebody's place in SkyBlock is called, from the first day to the very top. */
	public enum Standing {
		NEWCOMER("Newcomer", 0), WAYFARER("Wayfarer", 12), SEASONED("Seasoned", 28), VETERAN("Veteran", 46), MASTER("Master", 64), LEGEND("Legend", 82);

		public final String label;
		public final int from;

		Standing(String label, int from) {
			this.label = label;
			this.from = from;
		}

		public static Standing of(int might) {
			Standing best = NEWCOMER;
			for (Standing s : values()) {
				if (might >= s.from) {
					best = s;
				}
			}
			return best;
		}
	}

	private final Map<Skill, Integer> skills = new EnumMap<>(Skill.class);
	private final Set<Skill> maxed = EnumSet.noneOf(Skill.class);
	private final Map<Slayer, Integer> slayers = new EnumMap<>(Slayer.class);
	private final Map<Slayer, Integer> beaten = new EnumMap<>(Slayer.class);
	private final Map<Stat, Integer> stats = new EnumMap<>(Stat.class);
	private final Map<SkyGear.Kind, SkyGear.Best> gear = new EnumMap<>(SkyGear.Kind.class);
	/** Islands and zones the player has been seen in: proof that the way there is open. */
	private final Set<String> been = new LinkedHashSet<>();
	private int version;
	private String name = "";

	/** Which SkyBlock profile this is, "" as long as SkyBlock hasn't said. */
	public String name() {
		return name;
	}

	public SkyProfile named(String profile) {
		name = profile;
		return this;
	}

	// --- what is known ------------------------------------------------------------------

	/** Goes up with everything new that is learned, so others can tell when to look again. */
	public int version() {
		return version;
	}

	public int skill(Skill s) {
		return skills.getOrDefault(s, -1);
	}

	/** True when this skill can't go any higher right now: at the very top, or at a limit SkyBlock hasn't raised yet. */
	public boolean maxed(Skill s) {
		return maxed.contains(s) || skill(s) >= s.cap;
	}

	/** How many levels a skill has left to gain, or -1 when its level isn't known. */
	public int room(Skill s) {
		int level = skill(s);
		if (level < 0) {
			return maxed.contains(s) ? 0 : -1;
		}
		if (maxed(s)) {
			return 0;
		}
		// past the first limit SkyBlock lets it go one raise at a time, and doesn't say how far that is
		return level < s.baseCap ? s.baseCap - level : s.raisable() ? 1 : s.cap - level;
	}

	public int slayer(Slayer s) {
		return slayers.getOrDefault(s, -1);
	}

	/** The highest tier of a slayer boss seen beaten, or 0. */
	public int beaten(Slayer s) {
		return beaten.getOrDefault(s, 0);
	}

	public int stat(Stat s) {
		return stats.getOrDefault(s, -1);
	}

	public SkyGear.Best gear(SkyGear.Kind kind) {
		return gear.getOrDefault(kind, SkyGear.Best.NONE);
	}

	public boolean beenTo(String place) {
		return been.contains(place);
	}

	/** True once there is enough to go by for fitting quests. */
	public boolean known() {
		return might() >= 0;
	}

	/** Known skills among the main ones. */
	public int knownSkills() {
		int n = 0;
		for (Skill s : Skill.MAIN) {
			if (skill(s) >= 0) {
				n++;
			}
		}
		return n;
	}

	/** True when every main skill is as high as it goes. */
	public boolean allMaxed() {
		for (Skill s : Skill.MAIN) {
			if (!maxed(s)) {
				return false;
			}
		}
		return true;
	}

	/** The average of the known main skills, or -1. */
	public int averageSkill() {
		int sum = 0;
		int n = 0;
		for (Skill s : Skill.MAIN) {
			int l = skill(s);
			if (l >= 0) {
				sum += l;
				n++;
			}
		}
		return n == 0 ? -1 : Math.round(sum / (float) n);
	}

	/** The highest of the known main skills, or -1. */
	public int bestSkill() {
		int best = -1;
		for (Skill s : Skill.MAIN) {
			best = Math.max(best, skill(s));
		}
		return best;
	}

	// --- how strong that makes someone --------------------------------------------------

	/** A mean of whatever is known; each part counts by its weight. */
	private static final class Mean {
		float sum;
		float weight;

		Mean add(float value, float w) {
			if (value >= 0) {
				sum += Math.min(100, value) * w;
				weight += w;
			}
			return this;
		}

		int get() {
			return weight <= 0 ? -1 : Math.round(sum / weight);
		}
	}

	private static float along(int v, int... points) {
		if (v < 0) {
			return -1;
		}
		for (int i = 2; i < points.length; i += 2) {
			if (v <= points[i]) {
				float t = (v - points[i - 2]) / (float) (points[i] - points[i - 2]);
				return points[i - 1] + (points[i + 1] - points[i - 1]) * t;
			}
		}
		return points[points.length - 1];
	}

	private float skillShare(Skill s) {
		int l = skill(s);
		return l < 0 ? -1 : l * 100f / s.cap;
	}

	private float powerShare() {
		return along(stat(Stat.POWER), 0, 0, 100, 12, 300, 30, 600, 48, 1000, 66, 1500, 85, 1900, 100);
	}

	private float slayerShare() {
		int sum = 0;
		boolean any = false;
		for (Slayer s : Slayer.values()) {
			if (s != Slayer.VAMPIRE && slayer(s) >= 0) {
				sum += slayer(s);
				any = true;
			}
		}
		return any ? sum * 100f / 45 : -1;
	}

	private float fightGear() {
		int items = gear(SkyGear.Kind.FIGHT).score();
		int tough = stat(Stat.TOUGH);
		return Math.max(items, items < 0 ? tough : Math.min(tough, items + 15));
	}

	/**
	 * How far the player has come overall, levels and equipment together: 0 on the first day,
	 * 100 with everything there is. -1 while too little is known to say.
	 */
	public int might() {
		int known = knownSkills();
		if (known < 3 && stat(Stat.SKYBLOCK) < 0) {
			return -1;
		}
		Mean m = new Mean();
		if (known >= 3) {
			float sum = 0;
			for (Skill s : Skill.MAIN) {
				sum += Math.max(0, skillShare(s));
			}
			m.add(sum / known, 3);
		}
		m.add(along(stat(Stat.SKYBLOCK), 0, 0, 20, 8, 60, 24, 150, 50, 280, 75, 420, 95, 500, 100), 3);
		m.add(fightGear(), 2.5f);
		m.add(slayerShare(), 2);
		m.add(stat(Stat.CATACOMBS) * 2f, 1.5f);
		m.add(powerShare(), 1.5f);
		m.add(stat(Stat.MOUNTAIN) * 10f, 0.5f);
		return m.get();
	}

	public Standing standing() {
		int m = might();
		return m < 0 ? null : Standing.of(m);
	}

	/** How good the player is at one sort of job, on the same scale as {@link #might}. */
	public int strength(Trade t) {
		int all = might();
		if (all < 0) {
			return -1;
		}
		Mean m = new Mean();
		switch (t) {
			case FIGHT -> m.add(skillShare(Skill.COMBAT), 3).add(fightGear(), 3).add(slayerShare(), 1.5f).add(powerShare(), 1).add(all, 2);
			case DIG -> m.add(skillShare(Skill.MINING), 3).add(stat(Stat.MOUNTAIN) * 10f, 3).add(gear(SkyGear.Kind.DIG).score(), 1.5f).add(all, 1.5f);
			case CHOP -> m.add(skillShare(Skill.FORAGING), 3).add(stat(Stat.FOREST) * 12.5f, 2).add(gear(SkyGear.Kind.CHOP).score(), 1).add(all, 1.5f);
			case FARM -> m.add(skillShare(Skill.FARMING), 3).add(gear(SkyGear.Kind.FARM).score(), 1).add(all, 1.5f);
			case FISH -> m.add(skillShare(Skill.FISHING), 3).add(gear(SkyGear.Kind.FISH).score(), 1).add(all, 1.5f);
			case HUNT -> m.add(skillShare(Skill.HUNTING), 3).add(skillShare(Skill.FORAGING), 0.5f).add(all, 1);
			case MAGIC -> m.add(skillShare(Skill.ENCHANTING), 1).add(skillShare(Skill.ALCHEMY), 1).add(all, 2);
			case DEEP -> {
				if (stat(Stat.CATACOMBS) >= 0) {
					m.add(stat(Stat.CATACOMBS) * 2f, 4).add(fightGear(), 2).add(all, 1.5f);
				} else {
					// nobody has looked down there yet: a little below what they can do up here
					m.add(strength(Trade.FIGHT) * 0.75f, 1);
				}
			}
			case RIFT -> {
				int all1 = stat(Stat.ENIGMA_ALL);
				m.add(slayer(Slayer.VAMPIRE) < 0 ? -1 : slayer(Slayer.VAMPIRE) * 20f, 3)
						.add(all1 > 0 ? stat(Stat.ENIGMA) * 100f / all1 : -1, 2).add(all * 0.7f, 1.5f);
			}
			default -> m.add(all, 1);
		}
		return m.get();
	}

	// --- learning -----------------------------------------------------------------------

	private boolean changed(boolean yes) {
		if (yes) {
			version++;
		}
		return yes;
	}

	/** A level read straight from SkyBlock. {@code top} when it said there that the skill can't go higher. */
	public boolean read(Skill s, int level, boolean top) {
		if (level < 0) {
			return false;
		}
		Integer old = skills.put(s, Math.min(level, s.cap));
		boolean flag = top ? maxed.add(s) : maxed.remove(s);
		return changed(old == null || old != Math.min(level, s.cap) || flag);
	}

	/** A level worked out from XP: only believed when it is higher than what was known, and never past a limit that may still be there. */
	public boolean learn(Skill s, int level) {
		int l = Math.min(level, s.raisable() && skill(s) <= s.baseCap ? s.baseCap : s.cap);
		if (l <= skill(s)) {
			return false;
		}
		skills.put(s, l);
		if (s.raisable() && l == s.baseCap) {
			// nobody has said yet whether the limit was raised, so better not count on it
			maxed.add(s);
		}
		return changed(true);
	}

	/** The skill has just said it is at its limit, without saying which level that is. */
	public boolean top(Skill s) {
		boolean yes = maxed.add(s);
		if (skill(s) < s.baseCap) {
			skills.put(s, s.baseCap);
			yes = true;
		}
		return changed(yes);
	}

	public boolean slayer(Slayer s, int level) {
		int l = Math.min(level, s.maxLevel());
		if (l <= slayer(s)) {
			return false;
		}
		slayers.put(s, l);
		return changed(true);
	}

	public boolean beat(Slayer s, int tier) {
		if (tier <= beaten(s)) {
			return false;
		}
		beaten.put(s, tier);
		return changed(true);
	}

	/** A number that only ever goes up. */
	public boolean raise(Stat s, int value) {
		if (value <= stat(s)) {
			return false;
		}
		stats.put(s, value);
		return changed(true);
	}

	/** A number that can also go down again. */
	public boolean set(Stat s, int value) {
		Integer old = value < 0 ? stats.remove(s) : stats.put(s, value);
		return changed(old == null ? value >= 0 : old != value);
	}

	/** Remembers the best equipment seen: what someone wears for farming doesn't make them weaker in a fight. */
	public boolean wears(SkyGear.Kind kind, SkyGear.Best best) {
		if (best.score() <= gear(kind).score()) {
			return false;
		}
		gear.put(kind, best);
		return changed(true);
	}

	public boolean went(String place) {
		return !place.isEmpty() && been.size() < 400 && changed(been.add(place));
	}

	// --- saving -------------------------------------------------------------------------

	public Map<String, Object> toJson() {
		Map<String, Object> m = new LinkedHashMap<>();
		Map<String, Object> sk = new LinkedHashMap<>();
		skills.forEach((k, v) -> sk.put(k.name(), (long) v));
		m.put("skills", sk);
		List<Object> top = new ArrayList<>();
		maxed.forEach(s -> top.add(s.name()));
		m.put("maxed", top);
		Map<String, Object> sl = new LinkedHashMap<>();
		slayers.forEach((k, v) -> sl.put(k.name(), (long) v));
		m.put("slayers", sl);
		Map<String, Object> bt = new LinkedHashMap<>();
		beaten.forEach((k, v) -> bt.put(k.name(), (long) v));
		m.put("beaten", bt);
		Map<String, Object> st = new LinkedHashMap<>();
		stats.forEach((k, v) -> st.put(k.name(), (long) v));
		m.put("stats", st);
		Map<String, Object> ge = new LinkedHashMap<>();
		gear.forEach((k, v) -> {
			Map<String, Object> one = new LinkedHashMap<>();
			one.put("score", (long) v.score());
			one.put("name", v.name());
			ge.put(k.name(), one);
		});
		m.put("gear", ge);
		m.put("been", new ArrayList<Object>(been));
		return m;
	}

	@SuppressWarnings("unchecked")
	public static SkyProfile fromJson(Map<String, Object> m) {
		SkyProfile p = new SkyProfile();
		for (Skill s : Skill.values()) {
			int l = (int) Json.num(Json.obj(m, "skills"), s.name(), -1);
			if (l >= 0) {
				p.skills.put(s, Math.min(l, s.cap));
			}
		}
		for (Object o : Json.arr(m, "maxed")) {
			for (Skill s : Skill.values()) {
				if (s.name().equals(o)) {
					p.maxed.add(s);
				}
			}
		}
		for (Slayer s : Slayer.values()) {
			int l = (int) Json.num(Json.obj(m, "slayers"), s.name(), -1);
			if (l >= 0) {
				p.slayers.put(s, Math.min(l, s.maxLevel()));
			}
			int b = (int) Json.num(Json.obj(m, "beaten"), s.name(), 0);
			if (b > 0) {
				p.beaten.put(s, Math.min(b, s.tiers));
			}
		}
		for (Stat s : Stat.values()) {
			int v = (int) Json.num(Json.obj(m, "stats"), s.name(), -1);
			if (v >= 0) {
				p.stats.put(s, v);
			}
		}
		for (SkyGear.Kind k : SkyGear.Kind.values()) {
			if (Json.obj(m, "gear").get(k.name()) instanceof Map<?, ?> one) {
				int score = (int) Json.num((Map<String, Object>) one, "score", -1);
				if (score >= 0) {
					p.gear.put(k, new SkyGear.Best(Math.min(100, score), Json.str((Map<String, Object>) one, "name", "")));
				}
			}
		}
		for (Object o : Json.arr(m, "been")) {
			p.been.add(String.valueOf(o));
		}
		return p;
	}
}
