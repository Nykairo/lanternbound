package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.Loot;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.util.Rng;

/**
 * Lucky echoes. When the shadow gets a rare drop in SkyBlock, the echo of it comes down
 * golden, and a little chest lands next to the hero with something good inside: better the
 * rarer the drop was.
 */
public final class Lucky {
	/** How many plain RARE DROPs a day turn golden; the rarer ones always do, up to the daily cap. */
	public static final int RARE_PER_DAY = 3;
	public static final int PER_DAY = 8;
	/** Chests that wait unopened; past this, a lucky echo pays its chest out in glimmers. */
	public static final int MAX_WAITING = 12;
	public static final String[] NAMES = {"", "Rare drop", "Very rare drop", "Crazy rare drop", "Insane drop"};
	/** The charms only lucky chests hold, best saved for the rarest drops. */
	public static final List<String> CHARMS = List.of("golden_horseshoe", "wishbone", "loaded_die", "rainbow_thread", "shooting_star");

	private static final Pattern TAG = Pattern.compile("^.*?(?:PRAY TO RNGESUS|INSANE|CRAZY RARE|VERY RARE|RARE|PET) DROP!\\s*");
	private static final Pattern MAGIC_FIND = Pattern.compile("\\(\\+[\\d,.]+%[^)]*\\)");
	private static final Pattern FOUND = Pattern.compile("^(?:You (?:dug out|found|caught)|Dug out)\\s+(?:an?\\s+|the\\s+)?", Pattern.CASE_INSENSITIVE);
	private static final Pattern COUNT = Pattern.compile("^\\d+x\\s+|\\s+x\\d+$");

	private Lucky() {
	}

	/** 1 rare, 2 very rare, 3 crazy rare, 4 insane. A pet drop counts as very rare. */
	public static int tier(SbEvent.RareDrop d) {
		return d.tier() == 0 ? 2 : Math.max(1, Math.min(4, d.tier()));
	}

	/**
	 * The thing that dropped, read out of the chat line: "VERY RARE DROP! Beheaded Horror
	 * (+152% ✯ Magic Find)" gives "Beheaded Horror", "RARE DROP! You dug out a Griffin
	 * Feather!" gives "Griffin Feather". Anything unreadable becomes "something rare".
	 */
	public static String dropName(String text) {
		return shorten(fullName(text));
	}

	/** At most thirty letters, for places with room for one line. */
	public static String shorten(String s) {
		return s.length() > 30 ? s.substring(0, 28).trim() + "..." : s;
	}

	/** The same name with nothing cut off, however long the enchanted book's is. */
	public static String fullName(String text) {
		if (text == null) {
			return "something rare";
		}
		String s = TAG.matcher(text.trim()).replaceFirst("");
		s = MAGIC_FIND.matcher(s).replaceAll("").trim();
		if (s.startsWith("(") && s.indexOf(')') > 1) {
			// slayer drops put the item in brackets: "(Scythe Blade)"
			s = s.substring(1, s.indexOf(')'));
		}
		s = FOUND.matcher(s.trim()).replaceFirst("");
		s = COUNT.matcher(s.trim()).replaceAll("");
		s = s.replaceAll("[!?.]+$", "").replaceAll("\\s+", " ").trim();
		if (s.isEmpty() || !s.matches(".*[A-Za-z].*")) {
			return "something rare";
		}
		return s.length() > 60 ? s.substring(0, 58).trim() + "..." : s;
	}

	/** Experience a lucky echo carries: a slice of the hero's next level, bigger for rarer drops. */
	public static long exp(int tier, int heroLevel) {
		double[] share = {0, 0.05, 0.10, 0.18, 0.35};
		long need = HeroStats.expToNext(Math.min(heroLevel, HeroStats.MAX_LEVEL - 1));
		return Math.max(10, Math.round(need * share[Math.max(1, Math.min(4, tier))]));
	}

	/** Glimmers for a lucky echo whose chest wouldn't fit any more. */
	public static long chestValue(int tier, int heroLevel) {
		return (long) (40 + heroLevel * 12) * tier * tier;
	}

	/**
	 * What one lucky chest holds. Rarer drops add more of everything, and from very rare up,
	 * a chance at one of the lucky charms, the ones not yet owned first.
	 */
	public static List<Loot.Prize> chest(int tier, int heroLevel, Rng rng, Set<String> owned) {
		List<Loot.Prize> out = new ArrayList<>();
		int t = Math.max(1, Math.min(4, tier));
		out.add(new Loot.Prize("glimmers", (int) (25 + heroLevel * 8 * t + t * t * 20)));
		String[] small = {"honey_bread", "lantern_oil", "swiftleaf"};
		String[] big = heroLevel >= 44 ? new String[] {"dawn_bread", "star_tea", "night_draught", "moonmilk"}
				: new String[] {"hearty_stew", "ember_tonic", "iron_draught", "lantern_oil"};
		out.add(t == 1 ? new Loot.Prize(rng.pick(small), 2) : new Loot.Prize(rng.pick(big), t));
		if (t >= 2 || rng.chance(0.35)) {
			Loot.Prize crate = Loot.crate(heroLevel, rng);
			if (!crate.item().equals("glimmers")) {
				out.add(crate);
			}
		}
		if (t >= 3) {
			out.add(new Loot.Prize("echo_crate", t - 2));
			out.add(new Loot.Prize(t == 4 ? "dawn_feather" : "phoenix_feather", 1));
		}
		double charm = switch (t) {
			case 2 -> 0.2;
			case 3 -> 0.6;
			case 4 -> 1.0;
			default -> 0.0;
		};
		if (rng.chance(charm)) {
			List<String> missing = new ArrayList<>();
			for (String c : CHARMS) {
				if (!owned.contains(c)) {
					missing.add(c);
				}
			}
			out.add(new Loot.Prize(missing.isEmpty() ? "echo_crate" : rng.pick(missing), 1));
		}
		return out;
	}
}
