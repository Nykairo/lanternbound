package dev.softwarevault.lanternbound.game.data;

import static dev.softwarevault.lanternbound.game.data.BossDef.Move.charge;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.fan;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.leap;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.nova;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.rain;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.ring;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.slam;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.spiral;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.summon;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.sweep;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.teleport;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.wave;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.data.BossDef.Move;
import dev.softwarevault.lanternbound.game.data.BossDef.Stage;
import dev.softwarevault.lanternbound.game.data.BossDef.Style;

/** Every boss in the game. Numbers were tuned against a hero of the boss's level in common gear. */
public final class Bosses {
	private static final Map<String, BossDef> ALL = new LinkedHashMap<>();

	private Bosses() {
	}

	public static BossDef get(String id) {
		BossDef d = ALL.get(id);
		if (d == null) {
			throw new IllegalArgumentException("unknown boss " + id);
		}
		return d;
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static Collection<BossDef> all() {
		return ALL.values();
	}

	/** First-win experience for a boss of this level: a bit over half a level's worth. */
	public static int expFor(int level) {
		return Math.round(60 + 6.5f * (float) Math.pow(level, 1.45) * 0.6f);
	}

	private static Stage stage(float below, float rest, float speed, String shout, Move... moves) {
		return new Stage(below, rest, speed, shout, List.of(moves));
	}

	private static void add(String id, String name, String title, String region, int level, float hp, float atk, float def,
			float radius, float speed, Style style, char floor, char wall, String music, Stage... stages) {
		int exp = level <= 0 ? 0 : expFor(level);
		ALL.put(id, new BossDef(id, name, title, region, level, hp, atk, def, radius, speed, style, List.of(stages),
				"", exp, Math.max(150, level * 25), music, floor, wall));
	}

	static {
		add("sexton", "Brother Sexton", "Keeper of the Hush", "lanternvale", 6, 12f, 0.9f, 1f, 10, 22, Style.HOVER, ':', 'H', "boss",
				stage(1f, 1.5f, 1f, "",
						ring(10, 58, "b_bell"), fan(3, 30, 90, 2, "b_bell"), summon("dimwisp", 2), teleport()),
				stage(0.5f, 1.15f, 1.15f, "Let them stay a little longer!",
						wave(18, 3, 52, "b_bell"), slam(3, 22, 0.85f), summon("dimwisp", 3), ring(14, 66, "b_bell"), teleport()));

		add("thresher", "The Thresher", "Harvest Engine", "haybarrow", 10, 14f, 1f, 1.1f, 13, 26, Style.CHASE, '.', 'H', "boss",
				stage(1f, 1.35f, 1f, "",
						charge(150, 2), fan(5, 50, 100, 1, "b_hay"), slam(2, 24, 0.9f), summon("strawling", 2)),
				stage(0.45f, 1.1f, 1.2f, "HARVEST. HARVEST. HARVEST.",
						charge(180, 3), spiral(2, 2.5f, 2.2f, 80, "b_hay"), rain(5, 18, 1f), summon("crowbat", 2)));

		add("hollowbark", "Hollowbark", "the Rot in the Roots", "whisperwood", 13, 15f, 1f, 1.2f, 15, 0, Style.ROOTED, 'm', 'H', "boss",
				stage(1f, 1.4f, 1f, "",
						rain(6, 20, 1.1f), fan(5, 70, 85, 2, "b_spore"), summon("sporecap", 2), ring(12, 55, "b_spore")),
				stage(0.5f, 1.1f, 1f, "I will eat every memory you have left.",
						slam(4, 26, 0.8f), spiral(3, 3, 1.8f, 70, "b_spore"), nova(52), summon("barkbeetle", 3)));

		add("vey", "Matron Vey", "Weaver of the Hollow", "silkthorn", 18, 16f, 0.95f, 1f, 12, 40, Style.ORBIT, ':', 'W', "boss",
				stage(1f, 1.3f, 1f, "",
						fan(5, 40, 110, 3, "b_web"), leap(26, 10, "b_web"), summon("spiderling", 4)),
				stage(0.5f, 1.05f, 1.2f, "Stay inside the web, little ones. Stay safe.",
						wave(20, 4, 68, "b_web"), leap(30, 14, "b_web"), spiral(4, 2.5f, 2.6f, 88, "b_web"), summon("webspitter", 2)));

		add("cold_forge", "The Cold Forge", "Heart of Anvilheart", "anvilheart", 22, 20f, 1.05f, 1.3f, 16, 14, Style.HOVER, 'o', 'W', "boss",
				stage(1f, 1.35f, 1f, "",
						slam(3, 28, 0.8f), ring(16, 78, "b_ember"), fan(3, 20, 140, 3, "b_ember"), summon("rockmite", 4)),
				stage(0.6f, 1.15f, 1f, "",
						rain(8, 22, 1f), spiral(3, 3, 2f, 88, "b_ember"), nova(56)),
				stage(0.25f, 1f, 1.1f, "THE FIRE REMEMBERS",
						sweep(2, 4, 1.4f, "b_ember"), slam(5, 26, 0.6f), wave(24, 4, 80, "b_ember")));

		add("drowned_bell", "The Drowned Bell", "It Rings Under the Mire", "mirefen", 26, 21f, 1f, 1.1f, 14, 18, Style.HOVER, 'u', 'H', "boss",
				stage(1f, 1.3f, 1f, "",
						wave(22, 4, 58, "b_ripple"), ring(12, 50, "b_ripple"), summon("mireleech", 3), teleport()),
				stage(0.5f, 1.05f, 1.1f, "Sleep. Sleep in the still water.",
						wave(26, 3, 68, "b_ripple"), spiral(4, 3, -2f, 70, "b_ripple"), rain(6, 22, 1f), teleport()));

		add("qorrath", "Qorrath", "the Deep Flame", "cinder", 29, 20f, 1f, 1.2f, 18, 0, Style.ROOTED, 'a', 'W', "boss",
				stage(1f, 1.3f, 1f, "",
						slam(4, 26, 0.75f), fan(5, 60, 100, 2, "b_fire"), rain(6, 20, 1f), summon("ember_imp", 2)),
				stage(0.6f, 1.1f, 1f, "",
						spiral(4, 3.5f, 2.2f, 88, "b_fire"), nova(64), slam(5, 24, 0.6f)),
				stage(0.3f, 0.95f, 1f, "The last flame is MINE.",
						sweep(3, 4.5f, 1.2f, "b_fire"), rain(8, 20, 0.95f), wave(26, 5, 84, "b_fire")));

		add("warden", "The Ossuary Warden", "Last Guard of the Lamplighters", "ossuary", 34, 23f, 1f, 1.4f, 12, 34, Style.CHASE, 'b', 'W', "boss",
				stage(1f, 1.25f, 1f, "",
						charge(190, 2), fan(5, 40, 112, 2, "b_bone"), slam(3, 24, 0.7f), summon("bone_rattler", 2)),
				stage(0.5f, 1f, 1.2f, "None pass who have not carried the light.",
						charge(220, 3), leap(30, 16, "b_bone"), spiral(4, 3, 2.2f, 98, "b_bone"), summon("crypt_ghoul", 2)));

		add("seraph", "The Rim Seraph", "Wings over the Void", "starfall", 38, 23f, 1f, 1.1f, 14, 50, Style.ORBIT, 'e', 'W', "boss",
				stage(1f, 1.2f, 1f, "",
						charge(240, 2), fan(7, 80, 104, 2, "b_star"), rain(8, 20, 1f)),
				stage(0.55f, 1f, 1.15f, "The edge is falling. Let it fall!",
						spiral(5, 3.5f, 2.6f, 96, "b_star"), leap(34, 18, "b_star"), wave(30, 4, 84, "b_star"), summon("void_mote", 3)));

		add("unwound", "The Unwound", "What Time Forgot", "seam", 42, 25f, 1.05f, 1.2f, 13, 30, Style.HOVER, 'r', 'H', "boss",
				stage(1f, 1.2f, 1f, "",
						sweep(2, 4, 1.6f, "b_clock"), fan(5, 40, 118, 3, "b_clock"), teleport(), ring(20, 70, "b_clock")),
				stage(0.6f, 1.05f, 1f, "",
						sweep(3, 4, -1.8f, "b_clock"), rain(8, 22, 0.9f), summon("echo_knight", 2), teleport()),
				stage(0.3f, 0.95f, 1.1f, "Tick. Tock. Tick.",
						spiral(6, 4, 3f, 102, "b_clock"), wave(32, 5, 88, "b_clock"), nova(70), teleport()));

		add("vigil", "Vigil", "the Last Lamplighter", "stillcourt", 45, 24f, 1.05f, 1.3f, 12, 30, Style.HOVER, 'o', 'W', "boss_final",
				stage(1f, 1.2f, 1f, "",
						fan(6, 56, 112, 3, "b_sun"), slam(3, 28, 0.7f), ring(24, 78, "b_sun"), teleport()),
				stage(0.66f, 1.05f, 1.1f, "You would take her sunset from me?",
						sweep(4, 5, 1.3f, "b_sun"), rain(10, 22, 0.9f), summon("stilled_shade", 3), wave(30, 4, 84, "b_sun")),
				stage(0.33f, 1f, 1.15f, "Then let it end in light.",
						spiral(6, 4.5f, 2.4f, 100, "b_sun"), nova(72), leap(36, 20, "b_sun"), sweep(3, 4, -1.6f, "b_sun"), teleport()));

		// side stories
		add("moonhart", "Moonhart", "Spirit of Lunewild", "lunewild", 17, 14f, 1f, 1f, 13, 46, Style.ORBIT, 'm', 'H', "boss",
				stage(1f, 1.3f, 1f, "",
						charge(220, 3), ring(14, 70, "b_moon"), fan(5, 40, 108, 2, "b_moon")),
				stage(0.5f, 1.05f, 1.15f, "",
						leap(28, 12, "b_moon"), spiral(3, 3, 2.4f, 88, "b_moon"), summon("moonmoth", 3)));

		add("prism_heart", "The Prism Heart", "Light Split Seven Ways", "prismdeep", 27, 20f, 1f, 1.35f, 16, 0, Style.ROOTED, 'c', 'W', "boss",
				stage(1f, 1.3f, 1f, "",
						spiral(7, 3, 1.6f, 84, "b_gem"), rain(6, 22, 1f), summon("shardcrawler", 3)),
				stage(0.5f, 1.05f, 1f, "",
						sweep(7, 4, 1.2f, "b_gem"), wave(28, 4, 80, "b_gem"), nova(60)));

		add("winterjaw", "Winterjaw", "the Bell-Wolf of Frostbell", "frostbell", 0, 15f, 1f, 1.1f, 13, 38, Style.CHASE, '*', 'H', "boss",
				stage(1f, 1.25f, 1f, "",
						charge(220, 3), fan(5, 45, 118, 2, "b_ice"), rain(6, 20, 1f), summon("snowling", 3)),
				stage(0.5f, 1f, 1.15f, "",
						ring(20, 80, "b_ice"), leap(30, 14, "b_ice"), spiral(4, 3, 2.2f, 94, "b_ice")));
	}
}
