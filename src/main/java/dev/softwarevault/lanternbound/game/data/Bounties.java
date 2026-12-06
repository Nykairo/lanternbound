package dev.softwarevault.lanternbound.game.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wanted posters. A bounty is one particular foe with a name and a reputation, and it only
 * turns up on a patrol of its region while somebody has asked you to find it. Tougher than
 * the usual elite, and a bit vain about it.
 */
public final class Bounties {
	/**
	 * @param foe   the kind of foe it is, which decides how it looks and fights
	 * @param hpMul how much tougher than an ordinary one of its kind
	 * @param tint  colour it is drawn in, so it stands out from the rest of the wave
	 */
	public record BountyDef(String id, String name, String region, String foe, float hpMul, float atkMul, int tint) {
	}

	private static final Map<String, BountyDef> ALL = new LinkedHashMap<>();

	private Bounties() {
	}

	public static BountyDef get(String id) {
		BountyDef d = ALL.get(id);
		if (d == null) {
			throw new IllegalArgumentException("unknown bounty " + id);
		}
		return d;
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static Collection<BountyDef> all() {
		return ALL.values();
	}

	public static List<BountyDef> in(String region) {
		List<BountyDef> out = new ArrayList<>();
		for (BountyDef b : ALL.values()) {
			if (b.region().equals(region)) {
				out.add(b);
			}
		}
		return out;
	}

	private static void add(String id, String name, String region, String foe, float hp, float atk, int tint) {
		ALL.put(id, new BountyDef(id, name, region, foe, hp, atk, tint));
	}

	private static final int GOLD = 0xFFFFE08A;
	private static final int ROSE = 0xFFFFA8B8;
	private static final int FROST = 0xFFB8E4FF;
	private static final int GREEN = 0xFFC8F0A0;
	private static final int ASH = 0xFFB0A8B8;
	private static final int EMBER = 0xFFFFB070;
	private static final int VIOLET = 0xFFD8B0FF;

	static {
		// the sky
		add("the_hat", "The Mayor's Hat", "lanternvale", "bellghoul", 2.2f, 1.1f, VIOLET);
		add("old_gravelguts", "Old Gravelguts", "lanternvale", "gravelurk", 3.0f, 1.2f, ASH);
		add("king_caw", "King Caw", "haybarrow", "crowbat", 4.5f, 1.25f, GOLD);
		add("big_bale", "Big Bale Bertha", "haybarrow", "threshound", 2.0f, 1.15f, EMBER);
		add("mosswife", "The Mosswife", "whisperwood", "mossback", 2.0f, 1.15f, GREEN);
		add("pale_hart", "The Pale Hart", "lunewild", "spirit_stag", 2.0f, 1.2f, FROST);
		add("eight_eyes", "Eight-Eyes Esme", "silkthorn", "broodguard", 2.0f, 1.2f, ROSE);
		add("rustjaw", "Rustjaw", "anvilheart", "forge_sentinel", 2.0f, 1.2f, EMBER);
		add("glitter_gus", "Glitter Gus", "prismdeep", "gem_colossus", 1.8f, 1.15f, VIOLET);
		add("toad_baron", "The Toad Baron", "mirefen", "bogfrog", 6.0f, 1.3f, GOLD);
		add("cinderclaw", "Cinderclaw", "cinder", "ashen_champion", 2.0f, 1.2f, EMBER);
		add("sir_rattles", "Sir Rattles", "ossuary", "ossuary_knight", 2.0f, 1.2f, GOLD);
		add("hollow_queen", "The Hollow Queen", "starfall", "hollowfolk", 5.0f, 1.3f, VIOLET);
		add("twice", "Twice", "seam", "paradox", 2.0f, 1.2f, FROST);
		add("snowgrump", "The Snowgrump", "frostbell", "rimefang", 2.0f, 1.15f, FROST);
		// the Night Road
		add("wickwitch", "The Wick Witch", "gloaming", "old_lamppost", 2.0f, 1.2f, EMBER);
		add("cutlery_king", "The Cutlery King", "longtable", "spoonbat", 6.0f, 1.3f, GOLD);
		add("teapot_dragon", "Scaldwing the Teapot Dragon", "longtable", "teapot_tyrant", 2.4f, 1.2f, EMBER);
		add("big_bad", "The Biggest Bad", "storybook", "grim_quill", 2.0f, 1.2f, ASH);
		add("sleepless", "Old Sleepless", "dreamsea", "insomniac", 2.0f, 1.2f, VIOLET);
		add("silvermane", "Silvermane", "owlwood", "gloomhound", 2.0f, 1.25f, FROST);
		add("velvet_paw", "Velvet Paw", "midnight", "pickpocket", 6.0f, 1.3f, ROSE);
		add("the_last_bite", "The Last Bite", "gulf", "maw", 2.0f, 1.25f, GREEN);
		add("boss_cog", "The Boss Cog", "nightmill", "overseer", 2.0f, 1.2f, GOLD);
		add("what_if_not", "What If Not", "wolfhour", "doubt", 2.0f, 1.25f, ASH);
		add("glasswing", "Glasswing", "rimeglass", "ice_moth", 6.0f, 1.3f, FROST);
		add("stone_quiet", "The Stone Quiet", "choir", "stoneface", 4.0f, 1.25f, ASH);
		add("last_eclipse", "The Last Eclipse", "daybreak", "eclipse_guard", 2.0f, 1.25f, VIOLET);
	}
}
