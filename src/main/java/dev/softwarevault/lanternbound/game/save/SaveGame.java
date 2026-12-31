package dev.softwarevault.lanternbound.game.save;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import dev.softwarevault.lanternbound.game.quest.QuestLog;
import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.util.Json;

/** Everything one save slot remembers. Plain data; game rules live elsewhere. */
public final class SaveGame {
	public static final int FORMAT = 1;

	public int format = FORMAT;
	public UUID owner;
	public String ownerName = "";
	public int slot;
	public long seed;
	public long created;
	public long lastPlayed;
	/** When somebody last stood in this story. Echoes keep coming in and saving it while nobody is here. */
	public long lastHere;
	public long playSeconds;

	public final Hero hero = new Hero();
	public final World world = new World();
	public QuestLog quests = new QuestLog();
	public final Stats stats = new Stats();
	public final List<Reward> pending = new ArrayList<>();
	/** What the shadow did up in SkyBlock lately, a page a day. */
	public final Diary diary = new Diary();
	/** The big moments up in SkyBlock, kept on the shelf at home, oldest first. */
	public final List<Trophy> trophies = new ArrayList<>();
	/** The latest falls up in SkyBlock, each with a little stone in the Ossuary, oldest first. */
	public final List<Grave> graves = new ArrayList<>();

	public boolean retired;
	public long retiredAt;
	public String epitaph = "";

	/** Non-null on co-op saves. */
	public Coop coop;

	public static final class Look {
		public int skin = 1;
		public int hair = 2;
		public int cloak = 0;
		/** Wears the colours of the player's own Minecraft skin instead of the three picked above. */
		public boolean ownSkin;
		/** Colours kept from a skin: a partner's, or the player's own when the hero retired. Null if none. */
		public int[] tones;
		/** The hat from the stall in Lanternvale the hero has on, or "" for none. */
		public String hat = "";

		public void copy(Look other) {
			skin = other.skin;
			hair = other.hair;
			cloak = other.cloak;
			ownSkin = other.ownSkin;
			tones = other.tones == null ? null : other.tones.clone();
			hat = other.hat;
		}

		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("skin", skin);
			m.put("hair", hair);
			m.put("cloak", cloak);
			m.put("ownSkin", ownSkin);
			if (tones != null) {
				m.put("tones", HeroLook.write(tones));
			}
			if (!hat.isEmpty()) {
				m.put("hat", hat);
			}
			return m;
		}

		void read(Map<String, Object> m, boolean ownSkinUnlessSaid) {
			skin = (int) Json.num(m, "skin", 1);
			hair = (int) Json.num(m, "hair", 2);
			cloak = (int) Json.num(m, "cloak", 0);
			ownSkin = Json.bool(m, "ownSkin", ownSkinUnlessSaid);
			tones = HeroLook.read(Json.str(m, "tones", ""));
			hat = Json.str(m, "hat", "");
		}
	}

	public static final class Hero {
		public String name = "Wren";
		public final Look look = new Look();
		public int level = 1;
		public long exp;
		public int hp = -1;
		public int spark = -1;
		public long glimmers;
		public String weapon = "twig_sword";
		public String armor = "traveler_coat";
		public String charm1 = "";
		public String charm2 = "";
		public String quickItem = "honey_bread";
		public final Map<String, Integer> bag = new LinkedHashMap<>();

		public int count(String item) {
			return bag.getOrDefault(item, 0);
		}

		public void give(String item, int n) {
			if (n == 0) {
				return;
			}
			int now = Math.max(0, count(item) + n);
			if (now == 0) {
				bag.remove(item);
			} else {
				bag.put(item, now);
			}
		}

		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("name", name);
			m.put("look", look.toJson());
			m.put("level", level);
			m.put("exp", exp);
			m.put("hp", hp);
			m.put("spark", spark);
			m.put("glimmers", glimmers);
			m.put("weapon", weapon);
			m.put("armor", armor);
			m.put("charm1", charm1);
			m.put("charm2", charm2);
			m.put("quickItem", quickItem);
			m.put("bag", new LinkedHashMap<String, Object>(bag));
			return m;
		}

		/** Heroes from before skins counted start wearing the player's skin; partners never do. */
		void read(Map<String, Object> m, boolean ownSkinUnlessSaid) {
			name = Json.str(m, "name", "Wren");
			look.read(Json.obj(m, "look"), ownSkinUnlessSaid);
			level = (int) Math.max(1, Json.num(m, "level", 1));
			exp = Math.max(0, Json.num(m, "exp", 0));
			hp = (int) Json.num(m, "hp", -1);
			spark = (int) Json.num(m, "spark", -1);
			glimmers = Math.max(0, Json.num(m, "glimmers", 0));
			weapon = Json.str(m, "weapon", "twig_sword");
			armor = Json.str(m, "armor", "traveler_coat");
			charm1 = Json.str(m, "charm1", "");
			charm2 = Json.str(m, "charm2", "");
			quickItem = Json.str(m, "quickItem", "");
			bag.clear();
			for (Map.Entry<String, Object> e : Json.obj(m, "bag").entrySet()) {
				if (e.getValue() instanceof Number n && n.intValue() > 0) {
					bag.put(e.getKey(), n.intValue());
				}
			}
		}
	}

	public static final class World {
		public String region = "hearthstead";
		public float x = -1;
		public float y = -1;
		public int facing;
		public int chapter;
		public final Set<String> flags = new LinkedHashSet<>();
		public final Set<String> unlocked = new LinkedHashSet<>();
		public final Set<String> visited = new LinkedHashSet<>();
		public final Map<String, String> choices = new LinkedHashMap<>();
		public long patrolDay;
		public int patrolsToday;
		/** Lucky chests that came down with golden echoes and haven't been opened, by how rare the drop was. */
		public final List<Integer> lucky = new ArrayList<>();
		/**
		 * Things done once a day or once a festival, by what was done and when: "daily.foxy" holds
		 * the day of the last gift, "fest.spooky" the last festival whose notice was taken.
		 */
		public final Map<String, String> marks = new LinkedHashMap<>();
		/** What the story was in the middle of when the game was closed, or "" (see WorldScene.telling). */
		public String telling = "";

		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("region", region);
			m.put("x", (double) x);
			m.put("y", (double) y);
			m.put("facing", facing);
			m.put("chapter", chapter);
			m.put("flags", new ArrayList<Object>(flags));
			m.put("unlocked", new ArrayList<Object>(unlocked));
			m.put("visited", new ArrayList<Object>(visited));
			m.put("choices", new LinkedHashMap<String, Object>(choices));
			m.put("patrolDay", patrolDay);
			m.put("patrolsToday", patrolsToday);
			m.put("lucky", new ArrayList<Object>(lucky));
			m.put("marks", new LinkedHashMap<String, Object>(marks));
			if (!telling.isEmpty()) {
				m.put("telling", telling);
			}
			return m;
		}

		void read(Map<String, Object> m) {
			region = Json.str(m, "region", "hearthstead");
			x = (float) Json.dbl(m, "x", -1);
			y = (float) Json.dbl(m, "y", -1);
			facing = (int) Json.num(m, "facing", 0);
			chapter = (int) Json.num(m, "chapter", 0);
			flags.clear();
			Json.arr(m, "flags").forEach(o -> flags.add(String.valueOf(o)));
			unlocked.clear();
			Json.arr(m, "unlocked").forEach(o -> unlocked.add(String.valueOf(o)));
			visited.clear();
			Json.arr(m, "visited").forEach(o -> visited.add(String.valueOf(o)));
			choices.clear();
			Json.obj(m, "choices").forEach((k, v) -> choices.put(k, String.valueOf(v)));
			patrolDay = Json.num(m, "patrolDay", 0);
			patrolsToday = (int) Json.num(m, "patrolsToday", 0);
			lucky.clear();
			for (Object o : Json.arr(m, "lucky")) {
				if (o instanceof Number n && n.intValue() >= 1 && n.intValue() <= 4) {
					lucky.add(n.intValue());
				}
			}
			marks.clear();
			Json.obj(m, "marks").forEach((k, v) -> marks.put(k, String.valueOf(v)));
			telling = Json.str(m, "telling", "");
		}
	}

	/** Counters for the memorial card and for balancing. */
	public static final class Stats {
		public final Map<String, Long> counters = new LinkedHashMap<>();

		public void add(String key, long n) {
			counters.merge(key, n, Long::sum);
		}

		public long get(String key) {
			return counters.getOrDefault(key, 0L);
		}

		Map<String, Object> toJson() {
			return new LinkedHashMap<String, Object>(counters);
		}

		void read(Map<String, Object> m) {
			counters.clear();
			m.forEach((k, v) -> {
				if (v instanceof Number n) {
					counters.put(k, n.longValue());
				}
			});
		}
	}

	/** An echo waiting to be collected the next time the game window opens. */
	public static final class Reward {
		public String quest = "";
		public String title = "";
		public int rank;
		public long exp;
		public long glimmers;
		public final Map<String, Integer> items = new LinkedHashMap<>();
		/** 1 to 4 for a golden echo from a rare drop (how rare), 0 for a quest's echo. */
		public int lucky;

		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("quest", quest);
			m.put("title", title);
			m.put("rank", rank);
			m.put("exp", exp);
			m.put("glimmers", glimmers);
			m.put("items", new LinkedHashMap<String, Object>(items));
			if (lucky > 0) {
				m.put("lucky", lucky);
			}
			return m;
		}

		static Reward read(Map<String, Object> m) {
			Reward r = new Reward();
			r.quest = Json.str(m, "quest", "");
			r.title = Json.str(m, "title", "");
			r.rank = (int) Json.num(m, "rank", 0);
			r.exp = Math.max(0, Json.num(m, "exp", 0));
			r.glimmers = Math.max(0, Json.num(m, "glimmers", 0));
			r.lucky = (int) Math.max(0, Math.min(4, Json.num(m, "lucky", 0)));
			Json.obj(m, "items").forEach((k, v) -> {
				if (v instanceof Number n && n.intValue() > 0) {
					r.items.put(k, n.intValue());
				}
			});
			return r;
		}
	}

	/**
	 * A keepsake on the shelf at home.
	 *
	 * @param key   what it was for, so the same thing never gets two ("drop.necron's handle")
	 * @param title what the little card under it says
	 * @param icon  which trophy stands there: cup_gold, gem, egg, medal, ribbon, fish, skull...
	 * @param where the SkyBlock island it happened on
	 * @param when  epoch millis
	 */
	public record Trophy(String key, String title, String icon, String where, long when) {
		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("key", key);
			m.put("title", title);
			m.put("icon", icon);
			m.put("where", where);
			m.put("when", when);
			return m;
		}

		static Trophy read(Map<String, Object> m) {
			return new Trophy(Json.str(m, "key", ""), Json.str(m, "title", ""), Json.str(m, "icon", "cup_bronze"),
					Json.str(m, "where", ""), Json.num(m, "when", 0));
		}
	}

	/**
	 * A little stone for a fall up in SkyBlock.
	 *
	 * @param cause the line after "You", like "fell into the void."
	 * @param where the SkyBlock island it happened on
	 * @param when  epoch millis
	 */
	public record Grave(String cause, String where, long when) {
		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("cause", cause);
			m.put("where", where);
			m.put("when", when);
			return m;
		}

		static Grave read(Map<String, Object> m) {
			return new Grave(Json.str(m, "cause", "died."), Json.str(m, "where", ""), Json.num(m, "when", 0));
		}
	}

	/** Co-op link data. The partner's hero is a read-only copy from the last sync. */
	public static final class Coop {
		public String server = "";
		public String coopId = "";
		public String code = "";
		public String partnerId = "";
		public String partnerName = "";
		public long lastSync;
		public final Hero partner = new Hero();
		public boolean partnerOnline;
		public final Set<String> sharedFlags = new LinkedHashSet<>();

		Map<String, Object> toJson() {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("server", server);
			m.put("coopId", coopId);
			m.put("code", code);
			m.put("partnerId", partnerId);
			m.put("partnerName", partnerName);
			m.put("lastSync", lastSync);
			m.put("partner", partner.toJson());
			m.put("sharedFlags", new ArrayList<Object>(sharedFlags));
			return m;
		}

		static Coop read(Map<String, Object> m) {
			Coop c = new Coop();
			c.server = Json.str(m, "server", "");
			c.coopId = Json.str(m, "coopId", "");
			c.code = Json.str(m, "code", "");
			c.partnerId = Json.str(m, "partnerId", "");
			c.partnerName = Json.str(m, "partnerName", "");
			c.lastSync = Json.num(m, "lastSync", 0);
			c.partner.read(Json.obj(m, "partner"), false);
			c.partner.look.ownSkin = false;
			Json.arr(m, "sharedFlags").forEach(o -> c.sharedFlags.add(String.valueOf(o)));
			return c;
		}
	}

	// --- whole save ---------------------------------------------------------------

	public Map<String, Object> toJson() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("format", format);
		m.put("owner", owner == null ? "" : owner.toString());
		m.put("ownerName", ownerName);
		m.put("slot", slot);
		m.put("seed", seed);
		m.put("created", created);
		m.put("lastPlayed", lastPlayed);
		m.put("lastHere", lastHere);
		m.put("playSeconds", playSeconds);
		m.put("hero", hero.toJson());
		m.put("world", world.toJson());
		m.put("quests", quests.toJson());
		m.put("stats", stats.toJson());
		List<Object> rewards = new ArrayList<>();
		for (Reward r : pending) {
			rewards.add(r.toJson());
		}
		m.put("pending", rewards);
		m.put("diary", diary.toJson());
		List<Object> shelf = new ArrayList<>();
		for (Trophy t : trophies) {
			shelf.add(t.toJson());
		}
		m.put("trophies", shelf);
		List<Object> stones = new ArrayList<>();
		for (Grave g : graves) {
			stones.add(g.toJson());
		}
		m.put("graves", stones);
		m.put("retired", retired);
		m.put("retiredAt", retiredAt);
		m.put("epitaph", epitaph);
		if (coop != null) {
			m.put("coop", coop.toJson());
		}
		return m;
	}

	@SuppressWarnings("unchecked")
	public static SaveGame fromJson(Map<String, Object> m) {
		SaveGame s = new SaveGame();
		s.format = (int) Json.num(m, "format", FORMAT);
		String owner = Json.str(m, "owner", "");
		s.owner = owner.isEmpty() ? null : UUID.fromString(owner);
		s.ownerName = Json.str(m, "ownerName", "");
		s.slot = (int) Json.num(m, "slot", 0);
		s.seed = Json.num(m, "seed", 0);
		s.created = Json.num(m, "created", 0);
		s.lastPlayed = Json.num(m, "lastPlayed", 0);
		s.lastHere = Json.num(m, "lastHere", 0);
		s.playSeconds = Json.num(m, "playSeconds", 0);
		// a hero who retired before skins counted keeps the colours they were remembered in
		s.hero.read(Json.obj(m, "hero"), !Json.bool(m, "retired", false));
		s.world.read(Json.obj(m, "world"));
		s.quests = QuestLog.fromJson(Json.obj(m, "quests"));
		s.stats.read(Json.obj(m, "stats"));
		for (Object o : Json.arr(m, "pending")) {
			if (o instanceof Map) {
				s.pending.add(Reward.read((Map<String, Object>) o));
			}
		}
		s.diary.read(Json.arr(m, "diary"));
		for (Object o : Json.arr(m, "trophies")) {
			if (o instanceof Map) {
				Trophy t = Trophy.read((Map<String, Object>) o);
				if (!t.key().isEmpty()) {
					s.trophies.add(t);
				}
			}
		}
		for (Object o : Json.arr(m, "graves")) {
			if (o instanceof Map) {
				s.graves.add(Grave.read((Map<String, Object>) o));
			}
		}
		s.retired = Json.bool(m, "retired", false);
		s.retiredAt = Json.num(m, "retiredAt", 0);
		s.epitaph = Json.str(m, "epitaph", "");
		if (m.get("coop") instanceof Map) {
			s.coop = Coop.read(Json.obj(m, "coop"));
		}
		return s;
	}
}
