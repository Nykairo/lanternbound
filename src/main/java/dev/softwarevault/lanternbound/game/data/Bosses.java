package dev.softwarevault.lanternbound.game.data;

import static dev.softwarevault.lanternbound.game.data.BossDef.Move.charge;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.cogs;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.curtain;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.dark;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.dive;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.fan;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.feast;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.footsteps;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.forget;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.gale;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.gaze;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.guard;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.howl;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.keys;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.lamps;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.leap;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.magma;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.midnight;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.mirage;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.nova;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.plates;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.rain;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.reap;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.refract;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.rewind;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.rime;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.ring;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.roots;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.scribble;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.shards;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.silence;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.slam;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.sold;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.spiral;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.stampede;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.summon;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.sunspot;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.swallow;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.sweep;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.teleport;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.toll;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.wave;
import static dev.softwarevault.lanternbound.game.data.BossDef.Move.web;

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
		// Every boss opens each stage with its own move (the first in the list) and has at
		// least one that no other boss has. BossDesignTest keeps it that way.
		add("sexton", "Brother Sexton", "Keeper of the Hush", "lanternvale", 6, 12f, 0.9f, 1f, 10, 22, Style.HOVER, ':', 'H', "boss",
				stage(1f, 1.5f, 1f, "",
						toll(2, 64, 118, 1.1f), fan(3, 30, 90, 2, "b_bell"), summon("dimwisp", 2), teleport()),
				stage(0.5f, 1.15f, 1.15f, "Let them stay a little longer!",
						toll(3, 74, 136, 0.85f), wave(18, 3, 52, "b_bell"), slam(3, 22, 0.85f), summon("dimwisp", 3), teleport()));

		add("thresher", "The Thresher", "Harvest Engine", "haybarrow", 10, 14f, 1f, 1.1f, 13, 26, Style.CHASE, '.', 'H', "boss",
				stage(1f, 1.35f, 1f, "",
						reap(1, 54, 150), charge(150, 2), fan(5, 50, 100, 1, "b_hay"), summon("strawling", 2)),
				stage(0.45f, 1.1f, 1.2f, "HARVEST. HARVEST. HARVEST.",
						reap(2, 60, 170), charge(180, 3), rain(5, 18, 1f), summon("crowbat", 2)));

		add("hollowbark", "Hollowbark", "the Rot in the Roots", "whisperwood", 13, 15f, 1f, 1.2f, 15, 0, Style.ROOTED, 'm', 'H', "boss",
				stage(1f, 1.4f, 1f, "",
						roots(1, 14), rain(6, 20, 1.1f), fan(5, 70, 85, 2, "b_spore"), summon("sporecap", 2)),
				stage(0.5f, 1.1f, 1f, "I will eat every memory you have left.",
						roots(2, 16), ring(12, 55, "b_spore"), nova(52), summon("barkbeetle", 3)));

		add("vey", "Matron Vey", "Weaver of the Hollow", "silkthorn", 18, 16f, 0.95f, 1f, 12, 40, Style.ORBIT, ':', 'W', "boss",
				stage(1f, 1.3f, 1f, "",
						web(3, 9), fan(5, 40, 110, 3, "b_web"), leap(26, 10, "b_web"), summon("spiderling", 4)),
				stage(0.5f, 1.05f, 1.2f, "Stay inside the web, little ones. Stay safe.",
						web(4, 10), leap(30, 14, "b_web"), wave(20, 4, 68, "b_web"), summon("webspitter", 2)));

		add("cold_forge", "The Cold Forge", "Heart of Anvilheart", "anvilheart", 22, 18f, 1.08f, 1.3f, 16, 14, Style.HOVER, 'o', 'W', "boss",
				stage(1f, 1.35f, 1f, "",
						plates(1, 1.15f), slam(3, 28, 0.8f), fan(3, 20, 140, 3, "b_ember"), summon("rockmite", 4)),
				stage(0.6f, 1.15f, 1f, "",
						plates(2, 1.05f), rain(8, 22, 1f), ring(16, 78, "b_ember")),
				stage(0.25f, 1f, 1.1f, "THE FIRE REMEMBERS",
						plates(2, 0.9f), sweep(2, 4, 1.4f, "b_ember"), nova(56)));

		add("drowned_bell", "The Drowned Bell", "It Rings Under the Mire", "mirefen", 26, 21f, 1f, 1.1f, 14, 18, Style.HOVER, 'u', 'H', "boss",
				stage(1f, 1.3f, 1f, "",
						dive(1, 44, 30, "b_ripple"), wave(22, 4, 58, "b_ripple"), summon("mireleech", 3)),
				stage(0.5f, 1.05f, 1.1f, "Sleep. Sleep in the still water.",
						dive(2, 50, 32, "b_ripple"), spiral(4, 3, -2f, 70, "b_ripple"), rain(6, 22, 1f)));

		add("qorrath", "Qorrath", "the Deep Flame", "cinder", 29, 18.5f, 1f, 1.2f, 18, 0, Style.ROOTED, 'a', 'W', "boss",
				stage(1f, 1.3f, 1f, "",
						magma(2, 22, 5), slam(4, 26, 0.75f), fan(5, 60, 100, 2, "b_fire"), summon("ember_imp", 2)),
				stage(0.6f, 1.1f, 1f, "",
						magma(3, 23, 4.5f), spiral(4, 3.5f, 2.2f, 88, "b_fire"), nova(64)),
				stage(0.3f, 0.95f, 1f, "The last flame is MINE.",
						magma(3, 24, 4.5f), sweep(3, 4, 1.2f, "b_fire"), wave(26, 5, 84, "b_fire")));

		add("warden", "The Ossuary Warden", "Last Guard of the Lamplighters", "ossuary", 34, 23f, 1f, 1.4f, 12, 34, Style.CHASE, 'b', 'W', "boss",
				stage(1f, 1.25f, 1f, "",
						guard(3, "b_bone"), charge(190, 2), slam(3, 24, 0.7f), summon("bone_rattler", 2)),
				stage(0.5f, 1f, 1.2f, "None pass who have not carried the light.",
						guard(3.5f, "b_bone"), charge(220, 3), leap(30, 16, "b_bone"), fan(5, 40, 112, 2, "b_bone"), summon("crypt_ghoul", 2)));

		add("seraph", "The Rim Seraph", "Wings over the Void", "starfall", 38, 21.5f, 1f, 1.1f, 14, 50, Style.ORBIT, 'e', 'W', "boss",
				stage(1f, 1.2f, 1f, "",
						gale(3, 60, 5, "b_star"), charge(240, 2), fan(7, 80, 104, 2, "b_star"), rain(8, 20, 1f)),
				stage(0.55f, 1f, 1.15f, "The edge is falling. Let it fall!",
						gale(3.5f, 74, 6, "b_star"), spiral(5, 3.5f, 2.6f, 96, "b_star"), leap(34, 18, "b_star"), summon("void_mote", 3)));

		add("unwound", "The Unwound", "What Time Forgot", "seam", 42, 25f, 1.05f, 1.2f, 13, 30, Style.HOVER, 'r', 'H', "boss",
				stage(1f, 1.2f, 1f, "",
						rewind(16, 3, 70, 1.4f, "b_clock"), sweep(2, 4, 1.6f, "b_clock"), fan(5, 40, 118, 3, "b_clock"), teleport()),
				stage(0.6f, 1.05f, 1f, "",
						rewind(20, 3, 78, 1.25f, "b_clock"), sweep(3, 4, -1.8f, "b_clock"), summon("echo_knight", 2), teleport()),
				stage(0.3f, 0.95f, 1.1f, "Tick. Tock. Tick.",
						rewind(24, 4, 86, 1.1f, "b_clock"), spiral(6, 4, 3f, 102, "b_clock"), nova(70), teleport()));

		add("vigil", "Vigil", "the Last Lamplighter", "stillcourt", 45, 19.5f, 1.05f, 1.3f, 12, 30, Style.HOVER, 'o', 'W', "boss_final",
				stage(1f, 1.2f, 1f, "",
						lamps(2, "b_sun"), fan(6, 56, 112, 3, "b_sun"), slam(3, 28, 0.7f), teleport()),
				stage(0.66f, 1.05f, 1.1f, "You would take her sunset from me?",
						lamps(3, "b_sun"), sweep(4, 5, 1.3f, "b_sun"), rain(10, 22, 0.9f), summon("stilled_shade", 2)),
				stage(0.33f, 1f, 1.15f, "Then let it end in light.",
						lamps(3, "b_sun"), spiral(6, 4.5f, 2.4f, 100, "b_sun"), nova(72), leap(36, 20, "b_sun"), teleport()));

		// side stories
		add("moonhart", "Moonhart", "Spirit of Lunewild", "lunewild", 17, 14f, 1f, 1f, 13, 46, Style.ORBIT, 'm', 'H', "boss",
				stage(1f, 1.3f, 1f, "",
						mirage(2, 220), ring(14, 70, "b_moon"), fan(5, 40, 108, 2, "b_moon")),
				stage(0.5f, 1.05f, 1.15f, "",
						mirage(2, 250), leap(28, 12, "b_moon"), spiral(3, 3, 2.4f, 88, "b_moon"), summon("moonmoth", 3)));

		add("prism_heart", "The Prism Heart", "Light Split Seven Ways", "prismdeep", 27, 20f, 1f, 1.35f, 16, 0, Style.ROOTED, 'c', 'W', "boss",
				stage(1f, 1.3f, 1f, "",
						refract(3, 40, 70, 0.8f, 1, "b_prism", "b_gem"), rain(6, 22, 1f), summon("shardcrawler", 3)),
				stage(0.5f, 1.05f, 1f, "",
						refract(5, 64, 76, 0.7f, 2, "b_prism", "b_gem"), sweep(7, 4, 1.2f, "b_gem"), nova(60)));

		add("winterjaw", "Winterjaw", "the Bell-Wolf of Frostbell", "frostbell", 0, 15f, 1f, 1.1f, 13, 38, Style.CHASE, '*', 'H', "boss",
				stage(1f, 1.25f, 1f, "",
						shards(5, "b_ice"), howl(26, "b_ice"), charge(220, 3), fan(5, 45, 118, 2, "b_ice"), summon("snowling", 3)),
				stage(0.5f, 1f, 1.15f, "",
						shards(7, "b_ice"), howl(30, "b_ice"), leap(30, 14, "b_ice"), spiral(4, 3, 2.2f, 94, "b_ice")));

		// Wickby's: it grows with whoever comes for it, because that's all it has to go by
		add("last_grey", "The Last of the Grey", "Nobody Ever Told It to Leave", "wickby", 0, 17f, 1f, 1.4f, 15, 30, Style.HOVER, '.', 'H', "last_grey",
				stage(1f, 1.25f, 1f, "",
						forget(4, 9), fan(5, 46, 104, 3, "b_grey"), wave(24, 4, 72, "b_grey"), teleport()),
				stage(0.62f, 1.1f, 1.1f, "Who are you?",
						forget(5, 9), curtain(12, 2, 78, "b_grey"), sweep(3, 4, 1.5f, "b_grey"), rain(7, 22, 0.95f), teleport()),
				stage(0.3f, 1f, 1.2f, "Nobody lives here.",
						forget(6, 9), spiral(5, 3.5f, 2.4f, 94, "b_grey"), nova(66), dark(4), fan(7, 70, 116, 2, "b_grey"), teleport()));

		// --- the Night Road: one keeper or one trouble for every hour ---
		add("old_hinge", "The Old Hinge", "Gate of the First Hour", "gloaming", 46, 24f, 1f, 1.4f, 15, 0, Style.ROOTED, 'o', 'W', "boss_night",
				stage(1f, 1.3f, 1f, "",
						keys(3, 64, 1.15f, "b_key"), curtain(9, 2, 60, "b_key"), fan(5, 50, 104, 2, "b_key"), summon("wickling", 4)),
				stage(0.5f, 1.05f, 1f, "A GATE MUST BE A GATE.",
						keys(5, 72, 1f, "b_key"), sweep(2, 4, 1.5f, "b_key"), rain(7, 22, 0.9f), summon("lampwisp", 2)));

		add("gobbler", "The Gobbler", "It Lives Under the Table", "longtable", 49, 23f, 1.08f, 1.2f, 15, 34, Style.CHASE, 'p', 'H', "boss_night",
				stage(1f, 1.25f, 1f, "",
						feast(3, "morsel"), charge(200, 2), fan(7, 70, 100, 2, "b_crumb"), leap(30, 14, "b_crumb")),
				stage(0.5f, 1f, 1.2f, "MORE. MORE. MORE.",
						feast(5, "morsel"), charge(230, 3), spiral(4, 3, 2.3f, 90, "b_plate"), slam(4, 26, 0.7f), summon("spoonbat", 2)));

		add("ink_wolf", "The Ink Wolf", "Every Wolf in Every Story", "storybook", 52, 25f, 1.05f, 1.25f, 13, 44, Style.CHASE, 's', 'H', "boss_night",
				stage(1f, 1.25f, 1f, "",
						scribble(3, 6), charge(220, 2), fan(5, 40, 116, 3, "b_ink"), summon("inkblot", 3)),
				stage(0.5f, 1f, 1.15f, "Little sun, little sun. Let me in.",
						scribble(4, 7), curtain(12, 2, 78, "b_page"), charge(250, 3), rain(8, 22, 0.9f), summon("page_soldier", 2)));

		add("night_mare", "The Night-Mare", "It Gallops Through Dreams", "dreamsea", 55, 26f, 1.05f, 1.2f, 14, 56, Style.ORBIT, 's', 'H', "boss_night",
				stage(1f, 1.2f, 1f, "",
						stampede(2, 250, 1.15f), ring(18, 76, "b_dream"), fan(5, 50, 112, 2, "b_dream"), summon("dream_jelly", 2)),
				stage(0.55f, 1f, 1.15f, "",
						stampede(1, 290, 1f), dark(4), charge(280, 3), wave(30, 4, 84, "b_dream"), summon("sleepwalker", 2)));

		add("lady_talon", "Lady Talon", "the Fifth Hour", "owlwood", 57, 26f, 1.05f, 1.25f, 13, 52, Style.ORBIT, 'm', 'H', "boss_night",
				stage(1f, 1.2f, 1f, "",
						gaze(5, 1.2f, 300), fan(7, 60, 120, 2, "b_feather"), rain(7, 22, 0.95f), teleport()),
				stage(0.5f, 1f, 1.15f, "Now we hunt properly.",
						gaze(6, 1.5f, 330), spiral(5, 3.5f, 2.5f, 96, "b_feather"), summon("owlet", 3), sweep(3, 4, 1.6f, "b_feather")));

		add("lot_thirteen", "Lot Thirteen", "Nobody Wants Me", "midnight", 60, 27f, 1.05f, 1.35f, 15, 0, Style.ROOTED, '=', 'W', "boss_night",
				stage(1f, 1.25f, 1f, "",
						sold(4, 7, "b_coin"), sweep(3, 4, 1.4f, "b_note"), fan(5, 40, 118, 3, "b_coin"), summon("pickpocket", 2)),
				stage(0.6f, 1.05f, 1f, "NO. BIDS.",
						sold(5, 7, "b_coin"), wave(30, 4, 84, "b_note"), curtain(12, 2, 80, "b_coin"), nova(66), summon("masker", 2)),
				stage(0.3f, 0.95f, 1.1f, "SOMEBODY. PLEASE.",
						sold(6, 6.5f, "b_coin"), spiral(6, 4, 2.6f, 98, "b_note"), rain(8, 22, 0.9f)));

		add("gulp", "The Gulp", "Hunger at the Seventh Hour", "belly", 62, 24f, 1.12f, 1.2f, 18, 0, Style.ROOTED, 'u', 'W', "boss_night",
				stage(1f, 1.25f, 1f, "",
						swallow(3, 60), ring(20, 70, "b_acid"), rain(8, 22, 0.95f), summon("gutworm", 2)),
				stage(0.6f, 1.05f, 1f, "",
						swallow(3.5f, 72), dark(4), wave(30, 4, 82, "b_acid"), summon("acid_blob", 3)),
				stage(0.3f, 0.95f, 1f, "COLD. SO COLD.",
						swallow(4, 82), curtain(13, 2, 82, "b_acid"), nova(76), dark(5)));

		add("dawnmaker", "The Dawnmaker", "Engine of the Morning", "nightmill", 65, 25f, 1.12f, 1.4f, 16, 16, Style.HOVER, 'p', 'W', "boss_night",
				stage(1f, 1.25f, 1f, "",
						cogs(2, 90, 7), sweep(3, 4, 1.5f, "b_gear"), fan(5, 50, 120, 3, "b_steam"), summon("cogbug", 4)),
				stage(0.6f, 1.05f, 1f, "",
						cogs(3, 100, 8), curtain(13, 2, 84, "b_gear"), spiral(5, 3.5f, 2.4f, 96, "b_steam"), summon("duskmoth", 3)),
				stage(0.3f, 0.95f, 1.1f, "GRIND. GRIND. GRIND.",
						cogs(4, 110, 8), sweep(4, 5, -1.7f, "b_gear"), rain(9, 22, 0.85f), nova(70)));

		add("wolf_at_three", "The Wolf at Three", "Every Worry, Wearing Your Face", "wolfhour", 67, 28f, 1.1f, 1.25f, 13, 48, Style.CHASE, ':', 'H', "boss_night",
				stage(1f, 1.2f, 1f, "",
						footsteps(4), charge(260, 2), ring(20, 76, "b_worry"), leap(32, 16, "b_worry"), summon("worry", 3)),
				stage(0.55f, 1f, 1.15f, "What if they forget you?",
						footsteps(5), dark(5), teleport(), fan(7, 70, 120, 3, "b_worry"), summon("what_if", 2)),
				stage(0.25f, 0.95f, 1.2f, "What if. What if. WHAT IF.",
						footsteps(6), charge(300, 3), spiral(6, 4, 2.8f, 100, "b_worry"), curtain(14, 2, 90, "b_worry")));

		add("hoarwing", "Hoarwing", "the Coldest Hour", "rimeglass", 70, 27f, 1.1f, 1.3f, 17, 22, Style.HOVER, '*', 'H', "boss_night",
				stage(1f, 1.25f, 1f, "",
						rime(2, 34, 10), rain(9, 22, 0.9f), fan(7, 70, 116, 2, "b_flake"), summon("frostling", 3)),
				stage(0.55f, 1.05f, 1.1f, "HUSH NOW. FREEZE.",
						rime(3, 38, 11), spiral(6, 4, 2.5f, 96, "b_flake"), curtain(13, 2, 80, "b_flake"), summon("ice_moth", 3), nova(72)));

		add("the_hush", "The Hush", "the Silence Before Dawn", "choir", 72, 21.5f, 1.14f, 1.25f, 14, 46, Style.ORBIT, 'o', 'W', "boss_night",
				stage(1f, 1.2f, 1f, "",
						silence(2.5f), wave(32, 4, 86, "b_hush"), fan(5, 40, 124, 3, "b_hush"), summon("mute_moth", 2), teleport()),
				stage(0.6f, 1.05f, 1f, "",
						silence(3), dark(5), curtain(14, 2, 88, "b_hush"), teleport(), spiral(5, 4, 2.6f, 98, "b_hush")),
				stage(0.3f, 0.95f, 1.15f, "",
						silence(3.5f), sweep(4, 5, 1.7f, "b_hush"), rain(10, 22, 0.85f), summon("stoneface", 1), teleport()));

		add("nocturne", "Nocturne", "the Night Itself", "daybreak", 76, 28f, 1.1f, 1.35f, 15, 32, Style.HOVER, 'e', 'W', "boss_dawn",
				stage(1f, 1.2f, 1f, "",
						midnight(18), fan(7, 64, 122, 3, "b_night"), ring(24, 80, "b_night"), curtain(13, 2, 84, "b_night"), teleport()),
				stage(0.7f, 1.05f, 1.1f, "One evening. I had ONE.",
						sunspot(6, 36, 26), midnight(20), sweep(4, 5, 1.5f, "b_night"), summon("nightmoth", 3), wave(34, 4, 90, "b_night")),
				stage(0.4f, 1f, 1.15f, "Then take it. Take all of it.",
						sunspot(7, 34, 30), spiral(6, 4.5f, 2.6f, 104, "b_night"), rain(10, 22, 0.85f), summon("dusk_knight", 2), nova(74), teleport()),
				stage(0.15f, 0.9f, 1.2f, "...",
						sunspot(8, 32, 34), midnight(22), curtain(15, 2, 94, "b_night"), sweep(5, 5, -1.8f, "b_night"), leap(36, 20, "b_night")));
	}
}
