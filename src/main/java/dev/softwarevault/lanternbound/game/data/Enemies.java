package dev.softwarevault.lanternbound.game.data;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.data.EnemyDef.Ai;

/** Every foe that walks the patrol grounds. Bosses live in {@link Bosses}. */
public final class Enemies {
	private static final Map<String, EnemyDef> ALL = new LinkedHashMap<>();

	public static EnemyDef get(String id) {
		EnemyDef d = ALL.get(id);
		if (d == null) {
			throw new IllegalArgumentException("unknown enemy " + id);
		}
		return d;
	}

	public static Iterable<EnemyDef> all() {
		return ALL.values();
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	private static void add(String id, String name, Ai ai, float hp, float atk, float def, float speed, float radius,
			boolean flying, String proj, float projSpeed, String drop, float dropChance, boolean elite, int glow) {
		ALL.put(id, new EnemyDef(id, name, ai, hp, atk, def, speed, radius, flying, proj, projSpeed, drop, dropChance, elite, glow));
	}

	private static void foe(String id, String name, Ai ai, float hp, float atk, float speed, String drop) {
		add(id, name, ai, hp, atk, 1f, speed, 6, ai == Ai.FLYER || ai == Ai.WISP, "", 0, drop, 0.35f, false, 0);
	}

	private static void shooter(String id, String name, float hp, float atk, float speed, String proj, float projSpeed, String drop) {
		add(id, name, Ai.SHOOTER, hp, atk, 0.8f, speed, 6, false, proj, projSpeed, drop, 0.35f, false, 0);
	}

	private static void elite(String id, String name, Ai ai, float hp, float atk, float speed, float radius, String proj, String drop) {
		add(id, name, ai, hp, atk, 1.4f, speed, radius, ai == Ai.FLYER, proj, proj.isEmpty() ? 0 : 110, drop, 1f, true, 0);
	}

	static {
		// Lanternvale / Hush Hill
		add("dimwisp", "Dimwisp", Ai.WISP, 0.7f, 0.8f, 0.5f, 30, 5, true, "", 0, "wisp_dust", 0.4f, false, 0xFFB4D8FF);
		foe("gravelurk", "Gravelurk", Ai.SHAMBLER, 1.1f, 1.0f, 38, "wisp_dust");
		elite("bellghoul", "Bell Ghoul", Ai.SUMMONER, 3.2f, 1.1f, 26, 9, "p_wisp", "wisp_dust");

		// Haybarrow
		foe("strawling", "Strawling", Ai.SHAMBLER, 0.9f, 0.9f, 52, "straw_twine");
		foe("crowbat", "Crowbat", Ai.FLYER, 0.7f, 0.9f, 64, "straw_twine");
		elite("threshound", "Threshound", Ai.CHARGER, 3.0f, 1.3f, 46, 9, "", "straw_twine");

		// Whisperwood
		foe("barkbeetle", "Barkbeetle", Ai.SHAMBLER, 1.4f, 0.9f, 30, "bark_chip");
		shooter("sporecap", "Sporecap", 0.8f, 0.9f, 26, "p_spore", 80, "bark_chip");
		foe("thornfox", "Thornfox", Ai.CHARGER, 1.0f, 1.0f, 48, "bark_chip");
		elite("mossback", "Mossback", Ai.TANK, 3.4f, 1.25f, 26, 11, "", "bark_chip");

		// Lunewild
		foe("moonmoth", "Moonmoth", Ai.FLYER, 0.8f, 0.9f, 60, "moon_silk");
		shooter("bogged", "Bogged Archer", 0.9f, 1.0f, 34, "p_arrow", 140, "moon_silk");
		foe("antlerling", "Antlerling", Ai.CHARGER, 1.1f, 1.1f, 52, "moon_silk");
		elite("spirit_stag", "Spirit Stag", Ai.BLINKER, 3.0f, 1.3f, 48, 10, "", "moon_silk");

		// Silkthorn Hollow
		add("spiderling", "Spiderling", Ai.SWARM, 0.45f, 0.6f, 0.5f, 70, 4, false, "", 0, "spider_silk", 0.2f, false, 0);
		shooter("webspitter", "Webspitter", 0.9f, 0.9f, 34, "p_web", 100, "spider_silk");
		elite("broodguard", "Broodguard", Ai.TANK, 3.8f, 1.3f, 30, 11, "", "spider_silk");

		// Anvilheart
		add("rockmite", "Rockmite", Ai.SWARM, 0.5f, 0.7f, 1.3f, 60, 4, false, "", 0, "ore_chunk", 0.2f, false, 0);
		foe("goblin_sneak", "Goblin Sneak", Ai.SHAMBLER, 0.9f, 1.0f, 62, "ore_chunk");
		add("glimmer_golem", "Glimmer Golem", Ai.TANK, 2.0f, 1.2f, 1.6f, 24, 8, false, "", 0, "ore_chunk", 0.5f, false, 0xFFFFE07A);
		elite("forge_sentinel", "Forge Sentinel", Ai.CHARGER, 3.6f, 1.4f, 40, 10, "", "ore_chunk");

		// Prismdeep
		add("shardcrawler", "Shardcrawler", Ai.SWARM, 0.55f, 0.8f, 1.2f, 64, 4, false, "", 0, "prism_shard", 0.2f, false, 0xFF8DB5F0);
		add("prismwisp", "Prism Wisp", Ai.SHOOTER, 0.8f, 1.0f, 0.6f, 30, 5, true, "p_prism", 120, "prism_shard", 0.35f, false, 0xFF8DB5F0);
		elite("gem_colossus", "Gem Colossus", Ai.TANK, 4.4f, 1.5f, 22, 12, "", "prism_shard");

		// Mirefen
		foe("bogfrog", "Bog Frog", Ai.HOPPER, 1.0f, 1.0f, 70, "mire_scale");
		foe("mireleech", "Mire Leech", Ai.SHAMBLER, 1.2f, 0.9f, 34, "mire_scale");
		add("lantern_eel", "Lantern Eel", Ai.SHOOTER, 0.9f, 1.0f, 0.8f, 30, 6, false, "p_bubble", 90, "mire_scale", 0.35f, false, 0xFFFFE07A);
		elite("gator_knight", "Gator Knight", Ai.CHARGER, 3.6f, 1.4f, 44, 10, "", "mire_scale");

		// Cinder Reach
		shooter("ember_imp", "Ember Imp", 0.8f, 1.1f, 44, "p_fire", 120, "ember_core");
		foe("ash_brute", "Ash Brute", Ai.CHARGER, 1.4f, 1.2f, 50, "ember_core");
		add("magma_blob", "Magma Blob", Ai.HOPPER, 1.1f, 1.0f, 1.0f, 60, 6, false, "", 0, "ember_core", 0.35f, false, 0xFFF5862A);
		elite("ashen_champion", "Ashen Champion", Ai.TANK, 4.0f, 1.5f, 32, 11, "", "ember_core");

		// The Ossuary
		shooter("bone_rattler", "Bone Rattler", 0.9f, 1.0f, 36, "p_arrow", 150, "old_bone");
		foe("crypt_ghoul", "Crypt Ghoul", Ai.SHAMBLER, 1.1f, 1.1f, 56, "old_bone");
		add("shade", "Shade", Ai.BLINKER, 0.9f, 1.2f, 0.6f, 40, 5, true, "", 0, "old_bone", 0.35f, false, 0);
		elite("ossuary_knight", "Ossuary Knight", Ai.TANK, 4.2f, 1.5f, 28, 11, "", "old_bone");

		// Starfall Rim
		add("hollowfolk", "Hollowfolk", Ai.BLINKER, 1.1f, 1.2f, 0.9f, 46, 6, false, "", 0, "star_glass", 0.35f, false, 0);
		add("void_mote", "Void Mote", Ai.WISP, 0.7f, 1.0f, 0.5f, 40, 5, true, "", 0, "star_glass", 0.35f, false, 0xFFA87FD0);
		add("wyrmling", "Star Wyrmling", Ai.SHOOTER, 1.0f, 1.1f, 0.9f, 50, 6, true, "p_star", 130, "star_glass", 0.35f, false, 0);
		elite("rimewalker", "Rimewalker", Ai.CHARGER, 4.0f, 1.5f, 52, 11, "", "star_glass");

		// The Seam
		add("mirror_imp", "Mirror Imp", Ai.BLINKER, 1.0f, 1.1f, 0.8f, 50, 5, false, "", 0, "seam_thread", 0.35f, false, 0);
		shooter("tick", "Tick", 0.9f, 1.1f, 40, "p_time", 100, "seam_thread");
		foe("echo_knight", "Echo Knight", Ai.SHAMBLER, 1.4f, 1.15f, 40, "seam_thread");
		elite("paradox", "Paradox", Ai.SUMMONER, 3.6f, 1.3f, 34, 10, "p_time", "seam_thread");

		// Frostbell
		foe("snowling", "Snowling", Ai.HOPPER, 0.9f, 0.9f, 60, "frost_crystal");
		add("ice_mite", "Ice Mite", Ai.SWARM, 0.5f, 0.7f, 1.0f, 64, 4, false, "", 0, "frost_crystal", 0.2f, false, 0);
		elite("rimefang", "Rimefang", Ai.CHARGER, 3.6f, 1.4f, 56, 10, "", "frost_crystal");

		// The Still Court
		foe("still_sentinel", "Still Sentinel", Ai.TANK, 2.2f, 1.3f, 28, "");
		add("stilled_shade", "Stilled Shade", Ai.BLINKER, 1.0f, 1.3f, 0.8f, 48, 5, true, "", 0, "", 0f, false, 0);

		// --- the Night Road ---

		// I. the Gloaming Stair
		foe("duskmoth", "Dusk Moth", Ai.FLYER, 0.9f, 1.0f, 62, "star_wick");
		add("wickling", "Wickling", Ai.SWARM, 0.5f, 0.75f, 0.6f, 66, 4, false, "", 0, "star_wick", 0.2f, false, 0xFFFFC45A);
		add("lampwisp", "Lampwisp", Ai.WISP, 0.8f, 1.05f, 0.5f, 34, 5, true, "", 0, "star_wick", 0.35f, false, 0xFFFFE07A);
		elite("old_lamppost", "Old Lamppost", Ai.TANK, 4.0f, 1.4f, 24, 11, "", "star_wick");

		// II. the Long Table
		add("crumbling", "Crumbling", Ai.SWARM, 0.55f, 0.8f, 0.8f, 70, 4, false, "", 0, "silver_spoon", 0.2f, false, 0);
		foe("jelly_mold", "Jelly Mould", Ai.HOPPER, 1.2f, 1.0f, 58, "silver_spoon");
		foe("spoonbat", "Spoonbat", Ai.FLYER, 0.8f, 1.05f, 70, "silver_spoon");
		elite("teapot_tyrant", "Teapot Tyrant", Ai.SHOOTER, 3.8f, 1.35f, 30, 10, "p_tea", "silver_spoon");

		// III. Storybook Vale
		foe("inkblot", "Inkblot", Ai.HOPPER, 1.0f, 1.05f, 64, "ink_drop");
		foe("paper_crow", "Paper Crow", Ai.FLYER, 0.75f, 1.0f, 72, "ink_drop");
		foe("page_soldier", "Page Soldier", Ai.SHAMBLER, 1.4f, 1.1f, 44, "ink_drop");
		elite("grim_quill", "Grim Quill", Ai.SHOOTER, 3.6f, 1.4f, 34, 10, "p_ink", "ink_drop");

		// IV. the Sea of Sleep
		foe("sleepwalker", "Sleepwalker", Ai.SHAMBLER, 1.5f, 1.1f, 30, "dream_pearl");
		add("dream_jelly", "Dream Jelly", Ai.WISP, 0.9f, 1.0f, 0.6f, 36, 6, true, "", 0, "dream_pearl", 0.35f, false, 0xFFE0B8FF);
		foe("snore_crab", "Snore Crab", Ai.CHARGER, 1.2f, 1.15f, 54, "dream_pearl");
		elite("insomniac", "The Insomniac", Ai.BLINKER, 3.8f, 1.45f, 50, 10, "", "dream_pearl");

		// V. Owlwatch Wood
		foe("nightfox", "Nightfox", Ai.CHARGER, 1.1f, 1.15f, 58, "owl_down");
		foe("owlet", "Owlet", Ai.FLYER, 0.7f, 1.0f, 76, "owl_down");
		foe("bramble_boar", "Bramble Boar", Ai.CHARGER, 1.6f, 1.2f, 48, "owl_down");
		elite("gloomhound", "Gloomhound", Ai.CHARGER, 4.2f, 1.45f, 58, 11, "", "owl_down");

		// VI. the Midnight Market
		add("pickpocket", "Pickpocket", Ai.BLINKER, 0.9f, 1.1f, 0.7f, 60, 5, false, "", 0, "midnight_coin", 0.35f, false, 0);
		add("lantern_moth", "Lantern Moth", Ai.FLYER, 0.8f, 1.05f, 0.7f, 66, 6, true, "", 0, "midnight_coin", 0.35f, false, 0xFFFFC45A);
		shooter("masker", "Masker", 1.0f, 1.1f, 40, "p_coin", 130, "midnight_coin");
		elite("bouncer", "The Bouncer", Ai.TANK, 4.8f, 1.5f, 28, 12, "", "midnight_coin");

		// VII. the Gulf, and the inside of the Gulp
		add("gloomling", "Gloomling", Ai.SWARM, 0.55f, 0.85f, 0.7f, 68, 4, false, "", 0, "gulp_scale", 0.2f, false, 0);
		add("nothing", "Nothing", Ai.WISP, 1.0f, 1.15f, 0.4f, 38, 6, true, "", 0, "gulp_scale", 0.35f, false, 0);
		add("gulf_eel", "Gulf Eel", Ai.SHOOTER, 1.0f, 1.1f, 0.8f, 32, 6, false, "p_bubble", 100, "gulp_scale", 0.35f, false, 0xFF71D5C2);
		foe("gutworm", "Gutworm", Ai.SHAMBLER, 1.5f, 1.1f, 40, "gulp_scale");
		foe("acid_blob", "Acid Blob", Ai.HOPPER, 1.1f, 1.15f, 62, "gulp_scale");
		elite("maw", "The Maw", Ai.TANK, 4.6f, 1.5f, 26, 12, "", "gulp_scale");

		// VIII. the Night Mill
		add("cogbug", "Cogbug", Ai.SWARM, 0.6f, 0.85f, 1.4f, 64, 4, false, "", 0, "mill_gear", 0.2f, false, 0);
		shooter("steam_wisp", "Steam Wisp", 0.9f, 1.1f, 36, "p_steam", 110, "mill_gear");
		add("flour_golem", "Flour Golem", Ai.TANK, 2.2f, 1.25f, 1.4f, 26, 8, false, "", 0, "mill_gear", 0.5f, false, 0);
		elite("overseer", "The Overseer", Ai.SUMMONER, 4.0f, 1.4f, 34, 10, "p_steam", "mill_gear");

		// IX. the Fretting Fields
		add("worry", "Worry", Ai.WISP, 0.7f, 1.0f, 0.5f, 44, 5, true, "", 0, "worry_stone", 0.35f, false, 0);
		add("what_if", "What If", Ai.BLINKER, 1.0f, 1.2f, 0.8f, 52, 5, false, "", 0, "worry_stone", 0.35f, false, 0);
		foe("dread_crow", "Dread Crow", Ai.FLYER, 0.85f, 1.15f, 74, "worry_stone");
		elite("doubt", "Doubt", Ai.SUMMONER, 4.2f, 1.45f, 32, 11, "", "worry_stone");

		// X. Rimeglass Mere
		foe("frostling", "Frostling", Ai.HOPPER, 1.1f, 1.1f, 62, "rime_lace");
		add("ice_moth", "Ice Moth", Ai.FLYER, 0.85f, 1.1f, 0.7f, 70, 6, true, "", 0, "rime_lace", 0.35f, false, 0xFFB8E4FF);
		add("glass_crab", "Glass Crab", Ai.CHARGER, 1.4f, 1.2f, 1.6f, 50, 6, false, "", 0, "rime_lace", 0.35f, false, 0);
		elite("rimeknight", "Rimeknight", Ai.CHARGER, 4.4f, 1.5f, 54, 11, "", "rime_lace");

		// XI. the Choir Cliffs
		foe("mute_moth", "Mute Moth", Ai.FLYER, 0.85f, 1.1f, 68, "lark_quill");
		foe("shrike", "Shrike", Ai.CHARGER, 1.0f, 1.25f, 66, "lark_quill");
		add("stoneface", "Stoneface", Ai.TANK, 2.4f, 1.3f, 1.6f, 24, 8, false, "", 0, "lark_quill", 0.5f, false, 0);
		elite("silencer", "The Silencer", Ai.BLINKER, 4.2f, 1.5f, 52, 10, "", "lark_quill");

		// XII. Daybreak Rim
		foe("nightmoth", "Nightmoth", Ai.FLYER, 0.9f, 1.15f, 72, "dawn_dust");
		foe("dusk_knight", "Dusk Knight", Ai.SHAMBLER, 1.6f, 1.25f, 44, "dawn_dust");
		add("falling_star", "Falling Star", Ai.SHOOTER, 1.0f, 1.2f, 0.8f, 46, 6, true, "p_star", 140, "dawn_dust", 0.35f, false, 0xFFFFF0A0);
		elite("eclipse_guard", "Eclipse Guard", Ai.TANK, 5.0f, 1.55f, 30, 12, "", "dawn_dust");

		// --- what bosses bring into their own fights; never met anywhere else ---
		// Moonhart's false stags (they borrow its look and die to one hit)
		add("mirage", "Moon Mirage", Ai.CHARGER, 0.2f, 1.0f, 0.5f, 0, 12, false, "", 0, "", 0f, false, 0);
		// Vigil's lamps: they stand still and take a few good knocks
		add("vigil_lamp", "Vigil's Lamp", Ai.TANK, 0.75f, 0.9f, 0.5f, 0, 6, false, "", 0, "", 0f, false, 0xFFFFE07A);
		// the Gobbler's supper, trotting to the table
		add("morsel", "Morsel", Ai.SWARM, 0.3f, 0.5f, 0.4f, 22, 5, false, "", 0, "", 0f, false, 0);
	}

	/** True for the helpers only a boss fight ever brings out, which never turn up on a patrol. */
	public static boolean bossOnly(String id) {
		return id.equals("mirage") || id.equals("vigil_lamp") || id.equals("morsel");
	}

	private Enemies() {
	}
}
