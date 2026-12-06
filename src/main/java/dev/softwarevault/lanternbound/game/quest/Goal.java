package dev.softwarevault.lanternbound.game.quest;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.ToIntFunction;

import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.Zones;
import dev.softwarevault.lanternbound.game.util.Mth;

/** One thing a quest asks you to do in SkyBlock. Immutable, shared by every save. */
public final class Goal {
	public enum Kind {
		SKILL_XP, SKILL_HITS, LEVEL_UP, SLAYER, DUNGEON, DUNGEON_RANK, COMMISSION, VISITOR, SEA_CREATURE,
		TROPHY_FISH, RARE_DROP, SOUL, DRAGON, KUUDRA, PEST, GOLDEN_GOBLIN, BURROW, VISIT,
		/** Walk into one named zone. */
		AREA,
		/** Find a number of different zones of an island, or different islands if none is given. */
		EXPLORE,
		/**
		 * Something done in Lanternbound itself rather than in SkyBlock: foes beaten on patrol,
		 * a lamp lit, a word passed on. The filter is the key the game reports it under.
		 */
		DEED
	}

	/** Used when a skill level is unknown even after the first XP arrives. */
	public static final int FALLBACK_LEVEL = 22;

	public final Kind kind;
	public final Skill skill;
	public final Set<Island> islands;
	/** Zone keys (see {@link Zones#key}) the goal is tied to; empty means anywhere on its islands. */
	public final Set<String> areas;
	/** How the places read in quest text, when listing every zone would be too long. */
	public final String place;
	public final String filter;
	public final int min;
	public final double amount;
	public final double scale;

	private Goal(Kind kind, Skill skill, Set<Island> islands, String filter, int min, double amount, double scale) {
		this(kind, skill, islands, Set.of(), filter, min, amount, scale);
	}

	private Goal(Kind kind, Skill skill, Set<Island> islands, Set<String> areas, String filter, int min, double amount, double scale) {
		this(kind, skill, islands, areas, "", filter, min, amount, scale);
	}

	private Goal(Kind kind, Skill skill, Set<Island> islands, Set<String> areas, String place, String filter, int min, double amount,
			double scale) {
		this.kind = kind;
		this.skill = skill;
		this.islands = islands;
		this.areas = areas;
		this.place = place == null ? "" : place;
		this.filter = filter == null ? "" : filter;
		this.min = min;
		this.amount = amount;
		this.scale = scale;
	}

	private static Set<String> zones(String... names) {
		Set<String> keys = new LinkedHashSet<>();
		for (String n : names) {
			keys.add(Zones.key(n));
		}
		return Collections.unmodifiableSet(keys);
	}

	/** The islands the named zones lie on, so island filters and zone filters agree. */
	private static Set<Island> islandsOf(String... zones) {
		Set<Island> out = EnumSet.noneOf(Island.class);
		for (String z : zones) {
			Island i = Zones.islandOf(z);
			if (i != Island.UNKNOWN) {
				out.add(i);
			}
		}
		return out;
	}

	// --- builders, used by the quest tables ---------------------------------------

	private static Set<Island> set(Island... islands) {
		return islands.length == 0 ? EnumSet.noneOf(Island.class) : EnumSet.of(islands[0], islands);
	}

	/** Skill XP scaled to the player's level: {@code scale} times the XP of their next level, at least {@code floor}. */
	public static Goal xp(Skill skill, double scale, double floor, Island... where) {
		return new Goal(Kind.SKILL_XP, skill, set(where), null, 0, floor, scale);
	}

	public static Goal xpFixed(Skill skill, double amount, Island... where) {
		return new Goal(Kind.SKILL_XP, skill, set(where), null, 0, amount, 0);
	}

	/** Counted actions: kills for combat, blocks for mining, catches for fishing and so on. */
	public static Goal hits(Skill skill, int count, Island... where) {
		return new Goal(Kind.SKILL_HITS, skill, set(where), null, 0, count, 0);
	}

	/**
	 * Skill levels gained. Only levels from 20 up count: below that a level takes minutes, and
	 * these quests are meant to be a long pull at any stage.
	 */
	public static Goal levelUp(Skill skill, int count) {
		return new Goal(Kind.LEVEL_UP, skill, set(), null, LEVEL_FLOOR, count, 0);
	}

	/** The lowest skill level a level-up quest counts. */
	public static final int LEVEL_FLOOR = 20;

	/** family: zombie, spider, wolf, enderman, blaze, vampire or "" for any. */
	public static Goal slayer(String family, int minTier, int count) {
		return new Goal(Kind.SLAYER, null, set(), family, minTier, count, 0);
	}

	/** minFloor 0 is the Entrance, master true for Master Mode only. */
	public static Goal dungeon(int minFloor, boolean master, int count) {
		return new Goal(Kind.DUNGEON, null, set(), master ? "M" : "", minFloor, count, 0);
	}

	public static Goal dungeonRank(String rank, int minFloor, int count) {
		return new Goal(Kind.DUNGEON_RANK, null, set(), rank, minFloor, count, 0);
	}

	public static Goal commission(int count, Island... where) {
		return new Goal(Kind.COMMISSION, null, set(where), null, 0, count, 0);
	}

	/** minRarity: 1 uncommon, 2 rare, 3 legendary, 4 mythic. */
	public static Goal visitor(int minRarity, int count) {
		return new Goal(Kind.VISITOR, null, set(Island.GARDEN), null, minRarity, count, 0);
	}

	public static Goal seaCreature(SbEvent.Rarity minRarity, int count, Island... where) {
		return new Goal(Kind.SEA_CREATURE, null, set(where), null, minRarity.ordinal(), count, 0);
	}

	/** minTier: 0 bronze, 1 silver, 2 gold, 3 diamond. */
	public static Goal trophy(int minTier, int count) {
		return new Goal(Kind.TROPHY_FISH, null, set(), null, minTier, count, 0);
	}

	/** minTier: 1 rare, 2 very rare, 3 crazy rare, 4 insane or RNGesus. */
	public static Goal rareDrop(int minTier, int count, Island... where) {
		return new Goal(Kind.RARE_DROP, null, set(where), null, minTier, count, 0);
	}

	public static Goal petDrop(int count) {
		return new Goal(Kind.RARE_DROP, null, set(), "PET", 0, count, 0);
	}

	public static Goal soul(boolean enigma, int count) {
		return new Goal(Kind.SOUL, null, set(), enigma ? "enigma" : "fairy", 0, count, 0);
	}

	public static Goal dragon(String type, int count) {
		return new Goal(Kind.DRAGON, null, set(Island.END), type, 0, count, 0);
	}

	public static Goal kuudra(int minTier, int count) {
		return new Goal(Kind.KUUDRA, null, set(), null, minTier, count, 0);
	}

	public static Goal pests(int count) {
		return new Goal(Kind.PEST, null, set(Island.GARDEN), null, 0, count, 0);
	}

	public static Goal goldenGoblin(int count) {
		return new Goal(Kind.GOLDEN_GOBLIN, null, set(), null, 0, count, 0);
	}

	public static Goal burrows(int count) {
		return new Goal(Kind.BURROW, null, set(Island.HUB), null, 0, count, 0);
	}

	public static Goal visit(Island island) {
		return new Goal(Kind.VISIT, null, set(island), null, 0, 1, 0);
	}

	/** Counted actions in particular zones, like kills in the Graveyard or logs in the Dark Thicket. */
	public static Goal hitsIn(Skill skill, int count, String... zones) {
		return new Goal(Kind.SKILL_HITS, skill, Set.of(), zones(zones), null, 0, count, 0);
	}

	/** Skill XP earned in particular zones, scaled like {@link #xp}. */
	public static Goal xpIn(Skill skill, double scale, double floor, String... zones) {
		return new Goal(Kind.SKILL_XP, skill, Set.of(), zones(zones), null, 0, floor, scale);
	}

	/** The same goal, with its places described in a few words, like "in the mithril veins". */
	public Goal called(String place) {
		return new Goal(kind, skill, islands, areas, place, filter, min, amount, scale);
	}

	/** Set foot in one zone. */
	public static Goal area(String zone) {
		return new Goal(Kind.AREA, null, islandsOf(zone), zones(zone), null, 0, 1, 0);
	}

	/** Find {@code count} different zones of an island. */
	public static Goal explore(Island island, int count) {
		return new Goal(Kind.EXPLORE, null, set(island), null, 0, count, 0);
	}

	/** Set foot on {@code count} different islands. */
	public static Goal wander(int count) {
		return new Goal(Kind.EXPLORE, null, set(), null, 0, count, 0);
	}

	/**
	 * A deed in Lanternbound: {@code key} is what the game reports (kill:FOE, kill@REGION,
	 * patrol@REGION, bounty:ID, boss:ID, lamp@REGION, lamp:KIND@REGION, loot:ITEM, or anything
	 * a story line passes to "! deed"), {@code text} how the quest log puts it.
	 */
	public static Goal deed(String key, int count, String text) {
		return new Goal(Kind.DEED, null, set(), Set.of(), text, key, 0, count, 0);
	}

	// --- runtime ------------------------------------------------------------------

	/** True if this goal's target depends on the player's skill level. */
	public boolean scaled() {
		return scale > 0;
	}

	/** Works out the target for a player at the given level (-1 if unknown, returns -1 then). */
	public double target(int level) {
		if (!scaled()) {
			return amount;
		}
		if (level < 0) {
			return -1;
		}
		// "any skill" goals use the common table, so they grow like everything else
		double raw = scale * (skill == null ? Skill.FARMING : skill).needFrom(level);
		return nice(Math.max(amount, raw));
	}

	/** Rounds to two significant digits so targets read like 12,000 instead of 12,347. */
	static double nice(double v) {
		if (v < 100) {
			return Math.ceil(v);
		}
		double mag = Math.pow(10, Math.floor(Math.log10(v)) - 1);
		return Math.round(v / mag) * mag;
	}

	private boolean where(Island island) {
		return islands.isEmpty() || islands.contains(island);
	}

	private boolean where(Island island, String area) {
		if (!areas.isEmpty()) {
			return areas.contains(Zones.key(area));
		}
		return where(island);
	}

	/** How much this event moves the goal forward, 0 if it doesn't apply. */
	public double progress(SbEvent e) {
		return switch (kind) {
			case SKILL_XP -> e instanceof SbEvent.SkillXp x && (skill == null || x.skill() == skill) && where(x.island(), x.area())
					? x.amount() : 0;
			case SKILL_HITS -> e instanceof SbEvent.SkillXp x && (skill == null || x.skill() == skill) && where(x.island(), x.area())
					? x.count() : 0;
			case LEVEL_UP -> e instanceof SbEvent.SkillLevelUp l && (skill == null || l.skill() == skill) && l.level() >= min ? 1 : 0;
			case SLAYER -> e instanceof SbEvent.SlayerKill s && slayerMatches(s) ? 1 : 0;
			case DUNGEON -> e instanceof SbEvent.DungeonClear d && floorMatches(d.floor()) ? 1 : 0;
			case DUNGEON_RANK -> e instanceof SbEvent.DungeonScore d && floorMatches(d.floor())
					&& rankValue(d.rank()) >= rankValue(filter) ? 1 : 0;
			case COMMISSION -> e instanceof SbEvent.Commission c && where(c.island()) ? 1 : 0;
			case VISITOR -> e instanceof SbEvent.Visitor v && visitorRarity(v.rarity()) >= min ? 1 : 0;
			case SEA_CREATURE -> e instanceof SbEvent.SeaCreature s && s.rarity().ordinal() >= min && where(s.island()) ? 1 : 0;
			case TROPHY_FISH -> e instanceof SbEvent.TrophyFish t && trophyTier(t.tier()) >= min ? 1 : 0;
			case RARE_DROP -> e instanceof SbEvent.RareDrop r && where(r.island())
					&& (filter.equals("PET") ? r.tier() == 0 : r.tier() >= Math.max(1, min)) ? 1 : 0;
			case SOUL -> e instanceof SbEvent.SoulFound s && s.enigma() == filter.equals("enigma") ? 1 : 0;
			case DRAGON -> e instanceof SbEvent.DragonKill d && (filter.isEmpty() || d.dragon().equalsIgnoreCase(filter)) ? 1 : 0;
			case KUUDRA -> e instanceof SbEvent.KuudraKill k && k.tier() >= min ? 1 : 0;
			case PEST -> e instanceof SbEvent.PestKill ? 1 : 0;
			case GOLDEN_GOBLIN -> e instanceof SbEvent.GoldenGoblin ? 1 : 0;
			case BURROW -> e instanceof SbEvent.Burrow ? 1 : 0;
			case VISIT -> e instanceof SbEvent.IslandEnter v && islands.contains(v.island()) ? 1 : 0;
			case AREA -> e instanceof SbEvent.AreaEnter a && areas.contains(Zones.key(a.area())) ? 1 : 0;
			// counted by the quest log, which remembers the places already found
			case EXPLORE -> 0;
			// counted by the quest log too, from things done in the game itself
			case DEED -> 0;
		};
	}

	/**
	 * For exploring goals: what this event found (a zone or an island), so the quest log can
	 * count each place once. Null if the event doesn't count for this goal.
	 */
	public String discovery(SbEvent e) {
		if (kind != Kind.EXPLORE) {
			return null;
		}
		if (islands.isEmpty()) {
			return e instanceof SbEvent.IslandEnter v && v.island() != Island.UNKNOWN ? v.island().name() : null;
		}
		if (e instanceof SbEvent.AreaEnter a) {
			String key = Zones.key(a.area());
			for (Island island : islands) {
				if (Zones.of(island).contains(key)) {
					return key;
				}
			}
		}
		return null;
	}

	private boolean slayerMatches(SbEvent.SlayerKill s) {
		if (s.tier() < min && !(s.tier() == 0 && min <= 1)) {
			return false;
		}
		if (filter.isEmpty()) {
			return true;
		}
		return filter.equals(slayerFamily(s.boss()));
	}

	public static String slayerFamily(String boss) {
		String b = boss.toLowerCase(Locale.ROOT);
		if (b.contains("revenant") || b.contains("atoned")) {
			return "zombie";
		}
		if (b.contains("tarantula") || b.contains("brood")) {
			return "spider";
		}
		if (b.contains("sven")) {
			return "wolf";
		}
		if (b.contains("voidgloom")) {
			return "enderman";
		}
		if (b.contains("demonlord")) {
			return "blaze";
		}
		if (b.contains("bloodfiend")) {
			return "vampire";
		}
		return "";
	}

	private boolean floorMatches(String floor) {
		if (floor == null || floor.isEmpty()) {
			return min <= 0 && !filter.equals("M");
		}
		boolean master = floor.startsWith("M");
		if (filter.equals("M") && !master) {
			return false;
		}
		int n = floor.equals("E") ? 0 : parseInt(floor.substring(1));
		// master floors count as harder than any normal floor
		int effective = master && !filter.equals("M") ? n + 7 : n;
		return effective >= min;
	}

	private static int parseInt(String s) {
		try {
			return Integer.parseInt(s);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	static int rankValue(String rank) {
		return switch (rank) {
			case "S+" -> 6;
			case "S" -> 5;
			case "A" -> 4;
			case "B" -> 3;
			case "C" -> 2;
			case "D" -> 1;
			default -> 0;
		};
	}

	static int visitorRarity(String rarity) {
		return switch (rarity.toUpperCase(Locale.ROOT)) {
			case "UNCOMMON" -> 1;
			case "RARE" -> 2;
			case "LEGENDARY" -> 3;
			case "MYTHIC" -> 4;
			case "SPECIAL" -> 5;
			default -> 0;
		};
	}

	static int trophyTier(String tier) {
		return switch (tier) {
			case "SILVER" -> 1;
			case "GOLD" -> 2;
			case "DIAMOND" -> 3;
			default -> 0;
		};
	}

	// --- text ---------------------------------------------------------------------

	private String whereText() {
		if (!areas.isEmpty()) {
			return " " + placeText();
		}
		if (islands.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder(" ");
		int i = 0;
		for (Island island : islands) {
			if (i > 0) {
				sb.append(i == islands.size() - 1 ? " or " : ", ");
				String w = island.where();
				// "in the X or in the Y" reads badly, drop the repeated preposition
				int space = w.indexOf(' ');
				sb.append(space > 0 && i > 0 ? w.substring(space + 1) : w);
			} else {
				sb.append(island.where());
			}
			i++;
		}
		return sb.toString();
	}

	/** "in the Graveyard" or "in the Gunpowder Mines or the Lapis Quarry" for zone goals. */
	private String placeText() {
		if (!place.isEmpty()) {
			return place;
		}
		// small places inside a listed bigger one go without saying
		java.util.List<String> named = new java.util.ArrayList<>();
		for (String key : areas) {
			String parent = Zones.parent(key);
			if (parent == null || !areas.contains(parent)) {
				named.add(key);
			}
		}
		StringBuilder sb = new StringBuilder();
		int i = 0;
		for (String key : named) {
			String w = Zones.where(key);
			if (i > 0) {
				sb.append(i == named.size() - 1 ? " or " : ", ");
				// "in the A or in the B" reads badly: keep only the article for the later ones
				w = w.startsWith("in ") || w.startsWith("on ") || w.startsWith("at ") ? w.substring(3) : w;
			}
			sb.append(w);
			i++;
		}
		return sb.toString();
	}

	/** Two or three significant figures, like "8%" or "2.5%". */
	private static String percent(double fraction) {
		double p = fraction * 100;
		return (Math.abs(p - Math.round(p)) < 0.05 ? Long.toString(Math.round(p)) : String.format(Locale.ROOT, "%.1f", p)) + "%";
	}

	/**
	 * A shorter form for one-line lists, with the skill up front so two level-scaled goals
	 * don't read the same once the line is cut.
	 */
	public String brief(double target) {
		if (target < 0 && scaled() && kind == Kind.SKILL_XP) {
			return (skill == null ? "Any skill" : skill.label) + " XP, " + percent(scale) + " of a level" + whereText();
		}
		return describe(target);
	}

	/**
	 * Objective text in SkyBlock terms. A {@code target} of -1 means the player's level isn't
	 * known yet; level-scaled goals then say how big a share of a level they ask for.
	 */
	public String describe(double target) {
		if (target < 0 && scaled() && kind == Kind.SKILL_XP) {
			String share = percent(scale);
			return skill == null ? "Earn " + share + " of a level in any skill" + whereText()
					: "Earn " + share + " of your next " + skill.label + " level" + whereText();
		}
		String n = target < 0 ? Mth.group((long) amount) : Mth.group((long) target);
		long t = (long) Math.max(0, target < 0 ? amount : target);
		String s = t == 1 ? "" : "s";
		return switch (kind) {
			case SKILL_XP -> skill == null ? "Gain " + n + " XP in any skill" + whereText()
					: "Gain " + n + " " + skill.label + " XP" + whereText();
			case SKILL_HITS -> switch (skill == null ? Skill.COMBAT : skill) {
				case COMBAT -> "Defeat " + n + " creature" + s + whereText();
				case MINING -> "Mine " + n + " block" + s + whereText();
				case FARMING -> "Harvest " + n + " crop" + s + whereText();
				case FORAGING -> "Chop " + n + " log" + s + whereText();
				case FISHING -> "Reel in " + n + " catch" + (t == 1 ? "" : "es") + whereText();
				default -> "Earn " + skill.label + " XP " + n + " time" + s + whereText();
			};
			case LEVEL_UP -> "Gain " + n + " " + (skill == null ? "skill" : skill.label) + " level" + s + (min > 0 ? " (level " + min + "+)" : "");
			case SLAYER -> "Defeat " + n + " " + slayerName(t != 1) + (min > 1 ? " (Tier " + roman(min) + " or higher)" : "");
			case DUNGEON -> "Clear " + n + " " + (filter.equals("M") ? "Master Mode " : "") + "dungeon run" + s
					+ (min > 0 ? " on floor " + min + " or higher" : "");
			case DUNGEON_RANK -> "Finish " + n + " dungeon run" + s + " with " + filter + " rank or better"
					+ (min > 0 ? " on floor " + min + "+" : "");
			case COMMISSION -> "Complete " + n + " commission" + s + whereText();
			case VISITOR -> "Accept " + n + " Garden visitor offer" + s + (min > 0 ? " from " + visitorRarityName(min) + "+ visitors" : "");
			case SEA_CREATURE -> "Reel in " + n + " " + (min > 0 ? SbEvent.Rarity.values()[min].name().charAt(0)
					+ SbEvent.Rarity.values()[min].name().substring(1).toLowerCase(Locale.ROOT) + "+ " : "") + "sea creature" + s + whereText();
			case TROPHY_FISH -> "Catch " + n + " " + (min > 0 ? new String[] {"Bronze", "Silver", "Gold", "Diamond"}[min] + "+ " : "") + "trophy fish";
			case RARE_DROP -> filter.equals("PET") ? "Get " + n + " PET DROP" + s
					: "Get " + n + " " + new String[] {"", "RARE", "VERY RARE", "CRAZY RARE", "INSANE"}[Mth.clamp(min, 1, 4)] + " DROP" + s + (min < 4 ? " or better" : "") + whereText();
			case SOUL -> "Find " + n + " " + (filter.equals("enigma") ? "Enigma" : "Fairy") + " Soul" + s;
			case DRAGON -> "Defeat " + n + " " + (filter.isEmpty() ? "" : cap(filter) + " ") + "dragon" + s + " in the End";
			case KUUDRA -> "Defeat Kuudra " + n + " time" + s + (min > 1 ? " (Tier " + min + "+)" : "");
			case PEST -> "Squash " + n + " Garden pest" + s;
			case GOLDEN_GOBLIN -> "Uncover " + n + " Golden Goblin" + s;
			case BURROW -> "Dig up " + n + " Griffin Burrow" + s + " (Diana's event)";
			case VISIT -> "Travel to " + (islands.isEmpty() ? "anywhere" : islands.iterator().next().label);
			case AREA -> "Set foot " + placeText();
			case EXPLORE -> islands.isEmpty() ? "Set foot on " + n + " different island" + s
					: "Find " + n + " different place" + s + " " + islands.iterator().next().where();
			case DEED -> place;
		};
	}

	private String slayerName(boolean plural) {
		String base = switch (filter) {
			case "zombie" -> "Revenant Horror";
			case "spider" -> "Tarantula Broodfather";
			case "wolf" -> "Sven Packmaster";
			case "enderman" -> "Voidgloom Seraph";
			case "blaze" -> "Inferno Demonlord";
			case "vampire" -> "Riftstalker Bloodfiend";
			default -> "Slayer boss";
		};
		if (!plural) {
			return base;
		}
		return base.endsWith("boss") ? base + "es" : base + "s";
	}

	private static String visitorRarityName(int r) {
		return new String[] {"", "Uncommon", "Rare", "Legendary", "Mythic", "Special"}[Mth.clamp(r, 0, 5)];
	}

	private static String cap(String s) {
		return s.charAt(0) + s.substring(1).toLowerCase(Locale.ROOT);
	}

	static String roman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> Integer.toString(n);
		};
	}

	/** Helper for quest tables: the player's level in this goal's skill. */
	public int levelFor(ToIntFunction<Skill> levels) {
		if (skill != null) {
			return levels.applyAsInt(skill);
		}
		// any skill: go by the player's usual level across the main skills
		int sum = 0;
		int n = 0;
		for (Skill s : MAIN_SKILLS) {
			int l = levels.applyAsInt(s);
			if (l >= 0) {
				sum += l;
				n++;
			}
		}
		return n == 0 ? -1 : Math.round(sum / (float) n);
	}

	private static final Skill[] MAIN_SKILLS = {
			Skill.FARMING, Skill.MINING, Skill.COMBAT, Skill.FORAGING, Skill.FISHING, Skill.ENCHANTING, Skill.ALCHEMY, Skill.TAMING};
}
