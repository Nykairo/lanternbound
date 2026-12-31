package dev.softwarevault.lanternbound.game.data;

import java.util.LinkedHashMap;
import java.util.Map;

/** The people of the Underisles: name, how they look, how they sound. */
public final class Npcs {
	/**
	 * @param portrait atlas portrait prefix (por.NAME.mood), empty for a sprite-only speaker
	 * @param blip     voice blip sound for the typewriter, pitch varies per character
	 * @param barks    how many voiced barks exist (bark_ID_1 .. n), 0 for none
	 * @param wander   ambles around its spot instead of standing still
	 */
	public record NpcDef(String id, String name, String portrait, String blip, float pitch, int barks, boolean wander) {
		public String sprite() {
			return "npc." + id;
		}

		/** Forty years gone, and only here for the last bit of a round. */
		public boolean ghost() {
			return GHOSTS.contains(id);
		}
	}

	private static final java.util.Set<String> GHOSTS = java.util.Set.of("reed", "maud", "dorrin", "skarn", "hattie");
	private static final Map<String, NpcDef> ALL = new LinkedHashMap<>();

	public static NpcDef get(String id) {
		NpcDef d = ALL.get(id);
		if (d == null) {
			throw new IllegalArgumentException("unknown npc " + id);
		}
		return d;
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static Iterable<NpcDef> all() {
		return ALL.values();
	}

	private static void add(String id, String name, boolean portrait, String blip, float pitch, int barks, boolean wander) {
		ALL.put(id, new NpcDef(id, name, portrait ? id : "", blip, pitch, barks, wander));
	}

	static {
		// the hero's corner of the world
		add("odile", "Odile", true, "blip_soft", 0.95f, 3, false);
		add("pip", "Pip", true, "blip_tiny", 1.6f, 0, false);
		// Lanternvale
		add("tamsin", "Tamsin", true, "blip_bright", 1.35f, 3, true);
		add("bramble", "Mayor Bramble", true, "blip_round", 0.85f, 3, false);
		add("brin", "Captain Brin", true, "blip_firm", 0.9f, 3, false);
		add("pell", "Pell", true, "blip_bright", 1.15f, 3, false);
		add("garran", "Garran", true, "blip_low", 0.7f, 2, false);
		add("quill", "Quill", true, "blip_soft", 1.2f, 2, false);
		add("rook", "Old Rook", true, "blip_low", 0.8f, 3, false);
		add("sexton", "Brother Sexton", true, "blip_low", 0.75f, 0, false);
		add("townsfolk_a", "Lamplighter", true, "blip_soft", 1.0f, 0, true);
		add("townsfolk_b", "Baker", true, "blip_round", 1.05f, 0, true);
		add("townsfolk_c", "Watch Guard", true, "blip_firm", 0.95f, 0, false);
		// only out while a festival is on
		add("crier", "Crier Pomfrey", true, "blip_bright", 1.0f, 0, false);
		// whoever SkyBlock elects, one of these stands in for them by the town hall
		add("vask", "Hunter Vask", true, "blip_firm", 0.8f, 0, false);
		add("hobb", "Digger Hobb", true, "blip_low", 0.75f, 0, false);
		add("briar", "Keeper Briar", true, "blip_soft", 1.1f, 0, false);
		add("ledger", "Madame Ledger", true, "blip_firm", 1.05f, 0, false);
		add("gus", "Farmer Gus", true, "blip_round", 0.85f, 0, false);
		add("twirl", "Fairmaker Twirl", true, "blip_bright", 1.3f, 0, false);
		add("kelp", "Captain Kelp", true, "blip_low", 0.9f, 0, false);
		add("dunn", "Delver Dunn", true, "blip_firm", 0.95f, 0, false);
		add("bumble", "Bumble", true, "blip_tiny", 1.45f, 0, false);
		add("jem", "Little Jem", true, "blip_tiny", 1.6f, 0, false);
		add("sting", "Mister Sting", true, "blip_soft", 0.7f, 0, false);
		add("aurel", "Sister Aurel", true, "blip_soft", 1.15f, 0, false);
		add("toque", "Milliner Toque", true, "blip_round", 1.15f, 0, false);
		add("newcomer", "The Newcomer", true, "blip_soft", 1.0f, 0, false);
		// Haybarrow
		add("tuck", "Farmer Tuck", true, "blip_round", 0.95f, 3, false);
		add("burlap", "Burlap", true, "blip_low", 0.6f, 2, false);
		add("fenn", "Fenn", true, "blip_soft", 1.1f, 0, false);
		// Whisperwood
		add("sable", "Sable", true, "blip_bright", 1.3f, 3, true);
		add("elm", "Warden Elm", true, "blip_soft", 0.8f, 0, false);
		add("grandmother", "Grandmother Oak", true, "blip_low", 0.55f, 0, false);
		// Lunewild
		add("ysolde", "Ysolde", true, "blip_firm", 1.05f, 0, false);
		// Silkthorn
		add("nix", "Nix", true, "blip_tiny", 1.25f, 3, false);
		add("vey", "Matron Vey", true, "blip_soft", 0.8f, 2, false);
		// Anvilheart
		add("orrin", "King Orrin", true, "blip_low", 0.7f, 3, false);
		add("delva", "Forewoman Delva", true, "blip_firm", 0.95f, 0, false);
		add("gizzle", "Gizzle", true, "blip_tiny", 1.5f, 3, true);
		// Prismdeep
		add("lumen", "Lumen", true, "blip_tiny", 0.9f, 0, false);
		// Mirefen
		add("marigold", "Marigold", true, "blip_round", 1.2f, 3, false);
		add("coil", "Ferryman Coil", true, "blip_low", 0.85f, 0, false);
		// Cinder Reach
		add("brakka", "Chieftain Brakka", true, "blip_firm", 0.75f, 2, false);
		add("sel", "Archivist Sel", true, "blip_soft", 1.05f, 2, false);
		// The Ossuary
		add("ashlo", "Brother Ashlo", true, "blip_low", 0.85f, 0, false);
		// Starfall Rim
		add("quenna", "Seer Quenna", true, "blip_soft", 1.0f, 2, false);
		// The Seam
		add("young_odile", "Odile?", true, "blip_bright", 1.25f, 0, false);
		// Frostbell
		add("tinsel", "Gaffer Tinsel", true, "blip_round", 1.1f, 0, false);
		// The Still Court
		add("vigil", "Vigil", true, "blip_low", 0.65f, 3, false);
		add("ama", "Ama", true, "blip_soft", 1.05f, 0, false);

		// --- the Night Road ---
		// the sun's name is whatever you called it; DialogScene puts that in for "sun"
		add("sun", "The Sun", true, "blip_soft", 1.3f, 3, false);
		add("caged_sun", "The Sun", false, "blip_soft", 1.3f, 0, false);
		add("shadow", "Your shadow", false, "blip_hero", 1.0f, 0, false);
		add("hollis", "Hollis", true, "blip_low", 0.8f, 3, false);
		// I. the Gloaming Stair
		add("gloam", "Gloam", true, "blip_low", 0.85f, 3, false);
		add("mote", "Mote", true, "blip_tiny", 1.55f, 0, false);
		// II. the Long Table
		add("ladle", "Mother Ladle", true, "blip_round", 0.9f, 3, false);
		add("crumb", "Sir Crumb", true, "blip_tiny", 1.45f, 3, false);
		add("grumbleton", "Grumbleton", true, "blip_low", 0.6f, 0, false);
		add("hoot", "Hoot", true, "blip_round", 1.2f, 0, false);
		add("veiled", "The Veiled Lady", true, "blip_soft", 0.75f, 0, false);
		// III. Storybook Vale
		add("nan", "Nan Hush", true, "blip_soft", 0.9f, 3, false);
		add("dauntless", "Sir Dauntless", true, "blip_firm", 1.15f, 0, false);
		add("wenna", "Wenna", true, "blip_bright", 1.3f, 0, false);
		add("moon", "The Moon", true, "blip_soft", 1.15f, 0, false);
		// IV. the Sea of Sleep
		add("nell", "Nell Nod", true, "blip_round", 1.05f, 3, false);
		// V. Owlwatch Wood
		add("talon", "Lady Talon", true, "blip_firm", 0.72f, 3, false);
		add("burrow", "Burrow", true, "blip_tiny", 1.5f, 0, false);
		add("rue", "Rue", true, "blip_bright", 1.2f, 0, false);
		// VI. the Midnight Market
		add("twelve", "Mister Twelve", true, "blip_firm", 0.8f, 3, false);
		add("vesper", "Lord Vesper", true, "blip_soft", 0.7f, 0, false);
		add("fizzle", "Fizzle", true, "blip_bright", 1.25f, 0, true);
		add("sly", "Sly", true, "blip_soft", 1.1f, 3, false);
		add("madame_moth", "Madame Moth", true, "blip_soft", 0.95f, 0, false);
		// VII. the Gulf
		add("tock", "Tock", true, "blip_tiny", 1.4f, 3, false);
		add("gulpling", "The Gulpling", false, "blip_round", 1.6f, 0, false);
		// VIII. the Night Mill
		add("grist", "Grist", true, "blip_low", 0.75f, 3, false);
		add("kettlebell", "Kettlebell", true, "blip_round", 0.85f, 0, false);
		add("weft", "Weft", true, "blip_soft", 1.1f, 0, false);
		add("pim", "Pim", true, "blip_bright", 1.35f, 0, true);
		// IX. the Fretting Fields
		add("fret", "Fret", true, "blip_tiny", 1.25f, 3, false);
		// X. Rimeglass Mere
		add("hoar", "Old Hoar", true, "blip_soft", 0.85f, 3, false);
		// XI. the Choir Cliffs
		add("lark", "Maestro Lark", true, "blip_bright", 1.3f, 3, false);
		add("pipit", "Pipit", true, "blip_tiny", 1.6f, 0, false);
		add("cawdor", "Cawdor", true, "blip_low", 0.7f, 0, false);
		// XII. Daybreak Rim
		add("nocturne", "Nocturne", true, "blip_low", 0.7f, 3, false);

		// --- the long stories ---
		// the Goose Post; DialogScene gives the goose her name once you've heard it
		add("goose", "A goose", true, "blip_goose", 1.0f, 0, false);
		add("crawley", "Mister Crawley", true, "blip_low", 0.6f, 0, false);
		add("linnet", "Linnet", true, "blip_bright", 1.2f, 0, false);
		// Wickby, and the man who has been guarding the way there without knowing it
		add("dobbin", "Dobbin", true, "blip_round", 0.8f, 0, false);
		add("hester", "Hester", true, "blip_soft", 0.9f, 0, false);
		add("barnaby", "Barnaby", true, "blip_tiny", 1.35f, 0, false);
		add("ambrose", "Ambrose", true, "blip_low", 0.8f, 0, false);
		add("hettie", "Hettie", true, "blip_bright", 1.15f, 0, false);
		add("lottie", "Lottie", true, "blip_bright", 1.05f, 0, false);
		add("thimble", "Miss Thimble", true, "blip_firm", 1.1f, 0, false);
		add("dunstan", "Dunstan", true, "blip_low", 0.75f, 0, false);
		// the ones who stood still
		add("halden", "Guard Halden", true, "blip_firm", 0.85f, 0, false);
		add("pottle", "Mister Pottle", true, "blip_round", 0.95f, 0, false);
		add("posy", "Posy", true, "blip_tiny", 1.5f, 0, false);
		add("ruth", "Ruth", true, "blip_soft", 1.0f, 0, false);
		add("corin", "Corin", true, "blip_round", 0.85f, 0, false);
		add("ines", "Ines", true, "blip_bright", 1.05f, 0, false);
		add("tamber", "Old Tamber", true, "blip_low", 0.9f, 0, false);
		// the names in the brass
		add("reed", "Reed", true, "blip_low", 0.85f, 0, false);
		add("maud", "Sergeant Maud", true, "blip_firm", 1.0f, 0, false);
		add("dorrin", "Dorrin", true, "blip_low", 0.75f, 0, false);
		add("skarn", "Skarn", true, "blip_firm", 0.65f, 0, false);
		add("hattie", "Hattie", true, "blip_bright", 1.2f, 0, false);
		add("wilf", "Wilf Penny", true, "blip_soft", 0.9f, 0, false);
	}

	private Npcs() {
	}
}
