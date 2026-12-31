package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.softwarevault.lanternbound.game.arena.PatrolArena;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The bell in Lanternvale that calls beaten bosses back for another go, against the clock. They
 * have been practising: a boss never comes back weaker than the hero, so an early one is still a
 * fight at level eighty. Best times stay on the board with a medal, and nothing here touches
 * the story.
 */
public final class Rematch {
	/** Rematches a day that pay properly; after that it's for the time and the medal. */
	public static final int PAID = 3;
	public static final int GOLD = 3;
	public static final int SILVER = 2;
	public static final int BRONZE = 1;
	/**
	 * Seconds for gold, boss by boss. Measured, not guessed: a middling player of level eighty
	 * needs a little longer than this, so gold wants a clean fight, silver a good one, and
	 * bronze falls to anyone who wins at a normal pace.
	 */
	private static final Map<String, Integer> PAR = Map.ofEntries(
			Map.entry("sexton", 30), Map.entry("thresher", 40), Map.entry("hollowbark", 50), Map.entry("vey", 65),
			Map.entry("cold_forge", 85), Map.entry("drowned_bell", 75), Map.entry("qorrath", 115), Map.entry("warden", 60),
			Map.entry("seraph", 85), Map.entry("unwound", 75), Map.entry("vigil", 130), Map.entry("moonhart", 55),
			Map.entry("prism_heart", 75), Map.entry("winterjaw", 40), Map.entry("old_hinge", 80), Map.entry("gobbler", 135),
			Map.entry("ink_wolf", 65), Map.entry("night_mare", 105), Map.entry("lady_talon", 100), Map.entry("lot_thirteen", 80),
			Map.entry("gulp", 120), Map.entry("dawnmaker", 140), Map.entry("wolf_at_three", 110), Map.entry("hoarwing", 105),
			Map.entry("the_hush", 110), Map.entry("nocturne", 155), Map.entry("last_grey", 75));

	private Rematch() {
	}

	/** Everyone who can be called back, in the order the road goes. */
	public static List<BossDef> beaten(SaveGame save) {
		List<BossDef> out = new ArrayList<>();
		for (BossDef b : Bosses.all()) {
			if (save.world.flags.contains("boss." + b.id())) {
				out.add(b);
			}
		}
		return out;
	}

	/** The level a boss comes back at: its own, or the hero's once they have outgrown it. */
	public static int level(BossDef def, int heroLevel) {
		int own = def.level() <= 0 ? Math.max(5, heroLevel + 1) : def.level();
		return Math.max(own, heroLevel);
	}

	/** Best time in milliseconds, or 0 when there is none yet. */
	public static long best(SaveGame save, String boss) {
		return save.stats.get("best." + boss);
	}

	/** Notes a time; true when it beats the old one (or is the first). */
	public static boolean record(SaveGame save, String boss, long millis) {
		save.stats.add("rematches", 1);
		long old = best(save, boss);
		if (old > 0 && old <= millis) {
			return false;
		}
		save.stats.counters.put("best." + boss, millis);
		return true;
	}

	/** The time to beat for each medal, in seconds. */
	public static int target(BossDef def, int medal) {
		int par = PAR.getOrDefault(def.id(), 90);
		return medal == GOLD ? par : medal == SILVER ? Math.round(par * 1.35f / 5) * 5 : par * 2;
	}

	/** True when somebody has timed this boss, so its medals mean something. */
	public static boolean timed(String boss) {
		return PAR.containsKey(boss);
	}

	/** 0 for none, then bronze, silver and gold. */
	public static int medal(BossDef def, long millis) {
		if (millis <= 0) {
			return 0;
		}
		for (int m = GOLD; m >= BRONZE; m--) {
			if (millis <= target(def, m) * 1000L) {
				return m;
			}
		}
		return 0;
	}

	/** Rematches won today, before this one. */
	public static int today(SaveGame save, long day) {
		String[] p = save.world.marks.getOrDefault("rematch", "").split(":");
		return p.length == 2 && p[0].equals(Long.toString(day)) && p[1].matches("\\d{1,4}") ? Integer.parseInt(p[1]) : 0;
	}

	public static void count(SaveGame save, long day) {
		save.world.marks.put("rematch", day + ":" + (today(save, day) + 1));
	}

	public static long exp(SaveGame save, long day) {
		long full = PatrolArena.baseExp(save.hero.level, 1);
		return today(save, day) < PAID ? full : Math.max(1, full / 10);
	}

	public static int glimmers(int bossLevel, SaveGame save, long day) {
		int full = 40 + bossLevel * 5;
		return today(save, day) < PAID ? full : full / 5;
	}

	/** "1:04.2" */
	public static String time(long millis) {
		long tenths = millis / 100;
		return String.format(Locale.ROOT, "%d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10);
	}

	public static String medalName(int medal) {
		return switch (medal) {
			case GOLD -> "Gold";
			case SILVER -> "Silver";
			case BRONZE -> "Bronze";
			default -> "No medal";
		};
	}
}
