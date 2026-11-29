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
	}

	private Enemies() {
	}
}
