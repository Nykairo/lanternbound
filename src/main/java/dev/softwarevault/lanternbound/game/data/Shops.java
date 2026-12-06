package dev.softwarevault.lanternbound.game.data;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Who sells what. Gear is mostly made at Garran's forge; shops carry the everyday things. */
public final class Shops {
	public record Shop(String id, String name, String keeper, List<String> stock) {
	}

	private static final Map<String, Shop> ALL = new LinkedHashMap<>();

	private Shops() {
	}

	public static Shop get(String id) {
		Shop s = ALL.get(id);
		if (s == null) {
			throw new IllegalArgumentException("unknown shop " + id);
		}
		return s;
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static Iterable<Shop> all() {
		return ALL.values();
	}

	private static void add(String id, String name, String keeper, String... stock) {
		ALL.put(id, new Shop(id, name, keeper, List.of(stock)));
	}

	static {
		add("pell", "Pell's Provisions", "pell", "honey_bread", "hearty_stew", "lantern_oil", "swiftleaf", "iron_draught",
				"copper_blade", "padded_vest", "lantern_charm", "clover_charm", "magnet_ring");
		add("tuck", "Tuck's Barn Stall", "tuck", "honey_bread", "hearty_stew", "swiftleaf", "padded_vest", "heart_locket");
		add("sable", "Sable's Trade Stump", "sable", "hearty_stew", "lantern_oil", "swift_feather", "thornedge", "bark_mail");
		add("nix", "Nix's Thread Shop", "nix", "hearty_stew", "ember_tonic", "iron_draught", "silkfang", "silk_guard", "turtle_shell");
		add("gizzle", "Gizzle's Gadgets", "gizzle", "lantern_oil", "ember_tonic", "whetstone", "turtle_shell", "magnet_ring",
				"fortune_coin", "anvil_cleaver", "dwarven_plate");
		add("marigold", "The Lily Pad Inn", "marigold", "honey_bread", "hearty_stew", "iron_draught", "swiftleaf", "phoenix_feather",
				"tidecutter", "mire_scales", "moss_amulet");
		add("sel", "The Ember Archive", "sel", "lantern_oil", "ember_tonic", "iron_draught", "phoenix_feather", "ember_stone",
				"echo_bell", "ember_brand", "ash_plate");
		add("ashlo", "Ossuary Alms", "ashlo", "hearty_stew", "lantern_oil", "phoenix_feather", "bonewarden", "bone_mail");
		add("quenna", "Quenna's Star Tent", "quenna", "hearty_stew", "ember_tonic", "phoenix_feather", "starsplitter", "starcloak", "echo_bell");
		add("tinsel", "Tinsel's Winter Wares", "tinsel", "hearty_stew", "swiftleaf", "heart_locket", "phoenix_feather", "frost_crystal");
		// the Night Road
		add("ladle", "Second Helpings", "ladle", "hearty_stew", "dawn_bread", "lantern_oil", "star_tea", "moonmilk", "phoenix_feather",
				"carving_knife", "tablecloth_cloak", "lull_shell");
		add("midnight", "Fizzle's Hour Stall", "fizzle", "dawn_bread", "star_tea", "night_draught", "moonmilk", "dawn_feather",
				"star_compass", "hourglass_charm", "coin_edge", "velvet_coat");
	}
}
