package dev.softwarevault.lanternbound.game.skyblock;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns raw SkyBlock text (chat, action bar, sidebar, tab list) into {@link SbEvent}s.
 * Everything here works on plain strings so it can be tested without Minecraft.
 *
 * <p>Message formats follow what Hypixel sends on modern versions, cross-checked against
 * the open source Skyblocker and SkyHanni mods.
 */
public final class SkyblockTracker {
	private static final String SKILLS = "Farming|Mining|Combat|Foraging|Fishing|Enchanting|Alchemy|Taming|Carpentry|Runecrafting|Social|Hunting";
	private static final String NUM = "[\\d,]+(?:\\.\\d+)?";

	static final Pattern ACTION_SKILL = Pattern.compile("\\+(?<gain>" + NUM + ") (?<skill>" + SKILLS + ") \\((?:(?<pct>" + NUM
			+ ")%|(?<cur>" + NUM + ")/(?<need>" + NUM + "[kKmMbB]?))\\)");
	static final Pattern LEVEL_UP = Pattern.compile("^SKILL LEVEL UP (?<skill>" + SKILLS + ") (?:\\S+\\s*)?(?:➜|→|->|>)\\s*(?<level>[IVXLC]+|\\d+)");
	static final Pattern DUNGEON_DEFEATED = Pattern.compile("^(?:\\S\\s+)?Defeated (?<boss>.+?) in 0?\\d");
	static final Pattern TEAM_SCORE = Pattern.compile("Team Score: (?<score>\\d+) \\((?<rank>[SABCD]\\+?)\\)");
	static final Pattern COMMISSION = Pattern.compile("^(?<name>[A-Za-z0-9' -]+?) Commission Complete!");
	static final Pattern VISITOR = Pattern.compile("^OFFER ACCEPTED with (?<name>.+) \\((?<rarity>[A-Z]+)\\)");
	static final Pattern TROPHY = Pattern.compile("TROPHY FISH! You caught (?:an? )?(?<name>.+?) (?<tier>BRONZE|SILVER|GOLD|DIAMOND)!");
	static final Pattern RARE_DROP = Pattern.compile("^(?:[^A-Za-z0-9\\[]{1,3}\\s*)?(?<tag>PRAY TO RNGESUS DROP!|INSANE DROP!|CRAZY RARE DROP!|VERY RARE DROP!|RARE DROP!|PET DROP!)");
	static final Pattern DRAGON = Pattern.compile("^(?<dragon>[A-Z]+) DRAGON DOWN!");
	static final Pattern PEST = Pattern.compile("^You received \\d+x .+ for killing an? (?<pest>.+?)!$");
	static final Pattern PROFILE_CHAT = Pattern.compile("^You are playing on profile: (?<name>[A-Za-z]+)");

	static final Pattern SLAYER_LINE = Pattern.compile("\\b(?<boss>Revenant Horror|Atoned Horror|Tarantula Broodfather|Conjoined Brood|Sven Packmaster|Voidgloom Seraph|Inferno Demonlord|Riftstalker Bloodfiend|Bloodfiend)(?:\\s+(?<tier>V|IV|III|II|I))?\\b");
	static final Pattern DUNGEON_FLOOR = Pattern.compile("The Catacombs \\((?<floor>[EFM]\\d?)\\)");
	static final Pattern KUUDRA_TIER = Pattern.compile("Kuudra's Hollow \\(T(?<tier>[1-5])\\)");
	static final Pattern TAB_AREA = Pattern.compile("(?:^|\\s)(?:Area|Dungeon): (?<name>.+)$");
	static final Pattern TAB_PROFILE = Pattern.compile("(?:^|\\s)Profile: (?<name>[A-Za-z]+)");
	static final Pattern TAB_SKILL = Pattern.compile("^(?<skill>" + SKILLS + ") (?<level>\\d+): ");
	// "You summoned your Golden Dragon!", "You despawned your Bee!"; skinned pets carry a star
	static final Pattern PET_CHAT = Pattern.compile("^You (?<what>summoned|despawned) your (?:\\[Lvl \\d+\\] )?(?<name>[^!]+?)(?: ✦)?!$");
	static final Pattern AUTOPET = Pattern.compile("^Autopet equipped your \\[Lvl \\d+\\] (?<name>[^!]+?)(?: ✦)?! VIEW RULE$");
	// the tab list's pet widget: "Pet:" and then "[Lvl 100] Golden Dragon", or both on one line
	static final Pattern TAB_PET = Pattern.compile("^(?:Pet: )?(?:⭐ ?)?\\[Lvl \\d+\\] (?<name>[A-Za-z' -]+?)(?: ✦)?$");
	// " ☠ You were killed by Zombie." and friends; other players' deaths start with their name
	static final Pattern DEATH = Pattern.compile("^☠ You (?<cause>.+)$");
	static final Pattern PURSE = Pattern.compile("^(?:Purse|Piggy): (?<coins>[0-9,]+)(?:\\.\\d+)?");
	// "Bank: 249M", or "Bank: 12.5M / 300k" on a co-op: the shared account and the player's own
	static final Pattern TAB_BANK = Pattern.compile("^Bank: (?<shared>[\\d,.]+[kKmMbB]?)(?: ?/ ?(?<own>[\\d,.]+[kKmMbB]?))?");

	private static final char[] AREA_ICONS = {'', '', '⏣', 'ф'};
	private static final long ACTIONBAR_REPEAT_MS = 4500;
	private static final long SLAYER_DEDUPE_MS = 15_000;

	private final Consumer<SbEvent> sink;

	private boolean onSkyblock;
	private Island island = Island.UNKNOWN;
	private String area = "";
	private String profile = "";
	private String slayerBoss = "";
	private int slayerTier;
	private String dungeonFloor = "";
	private int kuudraTier;
	private long lastSlayerKill = Long.MIN_VALUE / 4;
	/** The pet that is out, "" for none, null until SkyBlock has said either way. */
	private String pet;
	private long purse = -1;
	private long bank;
	private long coinsSent = -1;
	private long coinsSentAt = Long.MIN_VALUE / 4;
	private String pendingDungeonFloor = "";
	private final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
	private final Map<Skill, Progress> lastProgress = new EnumMap<>(Skill.class);

	private record Progress(String key, double current, long need, long at) {
	}

	public SkyblockTracker(Consumer<SbEvent> sink) {
		this.sink = sink;
	}

	// --- state accessors --------------------------------------------------------

	public boolean onSkyblock() {
		return onSkyblock;
	}

	public Island island() {
		return island;
	}

	public String area() {
		return area;
	}

	public String profile() {
		return profile;
	}

	/** Known level for a skill on the current profile, or -1. */
	public int level(Skill skill) {
		return levels.getOrDefault(skill, -1);
	}

	public Map<Skill, Integer> levels() {
		return levels;
	}

	public void forgetConnection() {
		onSkyblock = false;
		island = Island.UNKNOWN;
		area = "";
		slayerBoss = "";
		slayerTier = 0;
		dungeonFloor = "";
		kuudraTier = 0;
		lastProgress.clear();
		forgetCoins();
	}

	private void forgetCoins() {
		purse = -1;
		bank = 0;
		coinsSent = -1;
	}

	// --- inputs -----------------------------------------------------------------

	public void onActionBar(String raw, long now) {
		if (!onSkyblock || raw == null) {
			return;
		}
		String text = strip(raw);
		Matcher m = ACTION_SKILL.matcher(text);
		while (m.find()) {
			Skill skill = Skill.byLabel(m.group("skill"));
			if (skill == null) {
				continue;
			}
			double gain = parseNumber(m.group("gain"));
			String key = m.group(0);
			Progress last = lastProgress.get(skill);
			if (last != null && last.key.equals(key) && now - last.at < ACTIONBAR_REPEAT_MS) {
				// Hypixel keeps re-sending the same line for a few seconds, it's not a new gain
				lastProgress.put(skill, new Progress(key, last.current, last.need, last.at));
				continue;
			}
			double amount = gain;
			int count = 1;
			double current = -1;
			long need = -1;
			if (m.group("cur") != null) {
				current = parseNumber(m.group("cur"));
				need = parseAbbreviated(m.group("need"));
				int level = need == 0 ? skill.cap : skill.levelFromNeed(need);
				if (level >= 0) {
					levels.put(skill, level);
				}
				if (last != null && last.need == need && current > last.current && gain > 0) {
					// several kills or blocks can land between two action bar updates
					double delta = current - last.current;
					count = (int) Math.max(1, Math.min(50, Math.round(delta / gain)));
					amount = Math.max(gain, delta);
				}
			}
			lastProgress.put(skill, new Progress(key, current, need, now));
			if (amount > 0) {
				emit(new SbEvent.SkillXp(island, skill, amount, count, level(skill), area));
			}
		}
	}

	public void onChat(String raw, long now) {
		if (raw == null) {
			return;
		}
		String text = strip(raw).trim();
		if (text.isEmpty()) {
			return;
		}
		Matcher m = PROFILE_CHAT.matcher(text);
		if (m.find()) {
			switchProfile(m.group("name"));
			return;
		}
		if (!onSkyblock) {
			return;
		}

		if ((m = PET_CHAT.matcher(text)).find()) {
			setPet(m.group("what").equals("summoned") ? m.group("name") : "");
			return;
		}
		if ((m = AUTOPET.matcher(text)).find()) {
			setPet(m.group("name"));
			return;
		}
		if ((m = DEATH.matcher(text)).find()) {
			emit(new SbEvent.Death(island, m.group("cause").trim()));
			return;
		}
		if (text.equals("NICE! SLAYER BOSS SLAIN!") || text.equals("SLAYER QUEST COMPLETE!")) {
			if (now - lastSlayerKill > SLAYER_DEDUPE_MS) {
				lastSlayerKill = now;
				emit(new SbEvent.SlayerKill(island, slayerBoss, slayerTier));
			}
			return;
		}
		if ((m = LEVEL_UP.matcher(text)).find()) {
			Skill skill = Skill.byLabel(m.group("skill"));
			int level = parseLevel(m.group("level"));
			if (skill != null && level > 0) {
				levels.put(skill, level);
				emit(new SbEvent.SkillLevelUp(island, skill, level));
			}
			return;
		}
		SeaCreatures.Entry creature = SeaCreatures.match(text);
		if (creature != null) {
			emit(new SbEvent.SeaCreature(island, creature.name(), creature.rarity()));
			return;
		}
		if ((m = TEAM_SCORE.matcher(text)).find()) {
			emit(new SbEvent.DungeonScore(island, floorOrPending(), Integer.parseInt(m.group("score")), m.group("rank")));
			return;
		}
		if ((m = DUNGEON_DEFEATED.matcher(text)).find() && (island == Island.DUNGEON || !dungeonFloor.isEmpty())) {
			emit(new SbEvent.DungeonClear(island, floorOrPending()));
			return;
		}
		if ((m = COMMISSION.matcher(text)).find()) {
			emit(new SbEvent.Commission(island, m.group("name").trim()));
			return;
		}
		if ((m = VISITOR.matcher(text)).find()) {
			emit(new SbEvent.Visitor(island, m.group("name").trim(), m.group("rarity")));
			return;
		}
		if ((m = TROPHY.matcher(text)).find()) {
			emit(new SbEvent.TrophyFish(island, m.group("name").trim(), m.group("tier")));
			return;
		}
		if ((m = RARE_DROP.matcher(text)).find()) {
			String tag = m.group("tag");
			int tier = switch (tag) {
				case "RARE DROP!" -> 1;
				case "VERY RARE DROP!" -> 2;
				case "CRAZY RARE DROP!" -> 3;
				case "PET DROP!" -> 0;
				default -> 4;
			};
			if (text.contains("You dug out")) {
				emit(new SbEvent.Burrow(island));
			}
			emit(new SbEvent.RareDrop(island, tier, text));
			return;
		}
		if (text.equals("SOUL! You found a Fairy Soul!")) {
			emit(new SbEvent.SoulFound(island, false));
			return;
		}
		if (text.equals("SOUL! You unlocked an Enigma Soul!")) {
			emit(new SbEvent.SoulFound(island, true));
			return;
		}
		if ((m = DRAGON.matcher(text)).find()) {
			emit(new SbEvent.DragonKill(island, m.group("dragon")));
			return;
		}
		if (text.equals("KUUDRA DOWN!") || text.endsWith(" KUUDRA DOWN!")) {
			emit(new SbEvent.KuudraKill(island, kuudraTier));
			return;
		}
		if ((m = PEST.matcher(text)).find()) {
			emit(new SbEvent.PestKill(island, m.group("pest")));
			return;
		}
		if (text.equals("A Golden Goblin has spawned!")) {
			emit(new SbEvent.GoldenGoblin(island));
			return;
		}
		if (text.equals("You dug out a Griffin Burrow!")) {
			emit(new SbEvent.Burrow(island));
		}
	}

	/** Called about once a second with the sidebar title and its lines, top to bottom. */
	public void onScoreboard(String title, List<String> lines, long now) {
		boolean skyblock = title != null && strip(title).toUpperCase(Locale.ROOT).contains("SKYBLOCK");
		if (skyblock != onSkyblock) {
			onSkyblock = skyblock;
			if (!skyblock) {
				slayerBoss = "";
				slayerTier = 0;
			}
		}
		if (!skyblock) {
			return;
		}
		boolean slayerSeen = false;
		boolean floorSeen = false;
		for (String raw : lines) {
			String line = strip(raw).trim();
			if (line.isEmpty()) {
				continue;
			}
			String areaName = areaFromLine(line);
			if (areaName != null) {
				if (!areaName.equals(area)) {
					area = areaName;
					emit(new SbEvent.AreaEnter(island, area));
				}
				continue;
			}
			Matcher m = SLAYER_LINE.matcher(line);
			if (m.find()) {
				slayerBoss = m.group("boss");
				slayerTier = m.group("tier") == null ? 0 : parseLevel(m.group("tier"));
				slayerSeen = true;
				continue;
			}
			if ((m = DUNGEON_FLOOR.matcher(line)).find()) {
				dungeonFloor = m.group("floor");
				pendingDungeonFloor = dungeonFloor;
				floorSeen = true;
				continue;
			}
			if ((m = KUUDRA_TIER.matcher(line)).find()) {
				kuudraTier = Integer.parseInt(m.group("tier"));
				continue;
			}
			if ((m = PURSE.matcher(line)).find()) {
				purse = (long) parseNumber(m.group("coins"));
				tellCoins(now);
			}
		}
		if (!slayerSeen && !slayerBoss.isEmpty() && now - lastSlayerKill > SLAYER_DEDUPE_MS) {
			// quest finished or cancelled, but keep it around briefly so the kill message still knows the tier
			slayerBoss = "";
			slayerTier = 0;
		}
		if (!floorSeen) {
			dungeonFloor = "";
		}
	}

	/** Called every few seconds with the tab list lines. */
	public void onTabList(List<String> lines) {
		if (!onSkyblock) {
			return;
		}
		Island found = null;
		boolean petNext = false;
		for (String raw : lines) {
			String line = strip(raw).trim();
			if (line.equals("Pet:")) {
				petNext = true;
				continue;
			}
			if (petNext || line.startsWith("Pet: ")) {
				petNext = false;
				Matcher pm = TAB_PET.matcher(line);
				if (pm.find()) {
					setPet(pm.group("name"));
					continue;
				}
			}
			Matcher m = TAB_AREA.matcher(line);
			if (m.find() && found == null) {
				found = Island.fromAreaName(m.group("name"));
				continue;
			}
			if ((m = TAB_PROFILE.matcher(line)).find()) {
				switchProfile(m.group("name"));
				continue;
			}
			if ((m = TAB_BANK.matcher(line)).find()) {
				String own = m.group("own");
				bank = Math.max(0, parseAbbreviated(m.group("shared"))) + (own == null ? 0 : Math.max(0, parseAbbreviated(own)));
				continue;
			}
			if ((m = TAB_SKILL.matcher(line)).find()) {
				Skill skill = Skill.byLabel(m.group("skill"));
				if (skill != null) {
					levels.put(skill, Integer.parseInt(m.group("level")));
				}
			}
		}
		if (found != null && found != island) {
			island = found;
			if (island != Island.DUNGEON) {
				pendingDungeonFloor = "";
			}
			emit(new SbEvent.IslandEnter(island));
			if (!area.isEmpty()) {
				// the sidebar usually names the new zone before the tab list names the island
				emit(new SbEvent.AreaEnter(island, area));
			}
		}
	}

	// --- helpers ----------------------------------------------------------------

	private void switchProfile(String name) {
		if (!name.equals(profile)) {
			profile = name;
			levels.clear();
			lastProgress.clear();
			// another profile has another purse and other pets
			forgetCoins();
			pet = null;
		}
	}

	private void setPet(String name) {
		String clean = name.replace("⭐", "").replace("✦", "").replaceAll("\\s+", " ").trim();
		if (!clean.equals(pet)) {
			pet = clean;
			emit(new SbEvent.PetOut(island, clean));
		}
	}

	/**
	 * The purse ticks up with every coin, so the total is only passed on every half minute or
	 * so, and straight away when it gains a digit (that is when statues go up).
	 */
	private void tellCoins(long now) {
		long total = purse + bank;
		if (total == coinsSent) {
			return;
		}
		boolean grew = coinsSent >= 0 && Long.toString(total).length() > Long.toString(coinsSent).length();
		if (coinsSent < 0 || grew || now - coinsSentAt > 30_000) {
			coinsSent = total;
			coinsSentAt = now;
			emit(new SbEvent.Coins(island, total));
		}
	}

	private String floorOrPending() {
		return !dungeonFloor.isEmpty() ? dungeonFloor : pendingDungeonFloor;
	}

	private void emit(SbEvent e) {
		sink.accept(e);
	}

	static String areaFromLine(String line) {
		for (char icon : AREA_ICONS) {
			int i = line.indexOf(icon);
			if (i >= 0) {
				String name = line.substring(i + 1).trim();
				return name.isEmpty() ? null : name;
			}
		}
		return null;
	}

	public static String strip(String s) {
		if (s.indexOf('§') < 0) {
			return s;
		}
		StringBuilder sb = new StringBuilder(s.length());
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			if (c == '§' && i + 1 < s.length()) {
				i++;
				continue;
			}
			sb.append(c);
		}
		return sb.toString();
	}

	static double parseNumber(String s) {
		try {
			return Double.parseDouble(s.replace(",", ""));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	static long parseAbbreviated(String s) {
		String t = s.replace(",", "").trim();
		if (t.isEmpty()) {
			return -1;
		}
		char last = Character.toLowerCase(t.charAt(t.length() - 1));
		double mult = 1;
		if (last == 'k' || last == 'm' || last == 'b') {
			mult = last == 'k' ? 1e3 : last == 'm' ? 1e6 : 1e9;
			t = t.substring(0, t.length() - 1);
		}
		try {
			return Math.round(Double.parseDouble(t) * mult);
		} catch (NumberFormatException e) {
			return -1;
		}
	}

	static int parseLevel(String s) {
		if (s == null || s.isEmpty()) {
			return 0;
		}
		if (Character.isDigit(s.charAt(0))) {
			try {
				return Integer.parseInt(s);
			} catch (NumberFormatException e) {
				return 0;
			}
		}
		return roman(s);
	}

	static int roman(String s) {
		int total = 0;
		int prev = 0;
		for (int i = s.length() - 1; i >= 0; i--) {
			int v = switch (s.charAt(i)) {
				case 'I' -> 1;
				case 'V' -> 5;
				case 'X' -> 10;
				case 'L' -> 50;
				case 'C' -> 100;
				default -> 0;
			};
			total += v < prev ? -v : v;
			prev = Math.max(prev, v);
		}
		return total;
	}
}
