package dev.softwarevault.lanternbound.game.data;

import java.util.Map;

/** What every weapon is made of, as the colour of its blade and of the arc it draws in the air. */
public final class Blades {
	private static final int STEEL = 0xDCE0EE;
	private static final Map<String, Integer> METAL = Map.ofEntries(
			Map.entry("twig_sword", 0xC08A58), Map.entry("copper_blade", 0xEBA468), Map.entry("lamplighter_blade", 0xE4E6F2),
			Map.entry("thornedge", 0xA6D474), Map.entry("silkfang", 0xF4F0FC), Map.entry("anvil_cleaver", 0xB4B8CA),
			Map.entry("tidecutter", 0x8ED0F4), Map.entry("ember_brand", 0xFF9C54), Map.entry("bonewarden", 0xF0E8D2),
			Map.entry("starsplitter", 0xC8A2FF), Map.entry("seamblade", 0x8AE6D6), Map.entry("dawnbringer", 0xFFE27C),
			Map.entry("starpole_spear", 0xECDCA4), Map.entry("carving_knife", 0xE8ECF4), Map.entry("quill_rapier", 0xDCD4F6),
			Map.entry("lullaby_blade", 0xBCC8FF), Map.entry("hunters_talon", 0xD2BC98), Map.entry("coin_edge", 0xFFDA62),
			Map.entry("gulf_fang", 0xE6F2DE), Map.entry("millstone_maul", 0xBAB6BE), Map.entry("worrybreaker", 0xA8B0CC),
			Map.entry("rimeglass_edge", 0xC4F0FF), Map.entry("songblade", 0xF8CCE4), Map.entry("first_light", 0xFFECB4));

	private Blades() {
	}

	/** RGB, without alpha. Plain steel for anything unknown. */
	public static int color(String weapon) {
		return METAL.getOrDefault(weapon, STEEL);
	}

	public static boolean known(String weapon) {
		return METAL.containsKey(weapon);
	}
}
