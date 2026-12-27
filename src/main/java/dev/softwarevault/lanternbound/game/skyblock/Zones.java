package dev.softwarevault.lanternbound.game.skyblock;

import java.text.Normalizer;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The named places inside SkyBlock islands, as the sidebar shows them next to the ⏣ sign.
 * Names follow the SkyBlock wiki and the SkyBlock API, as they are since the mining islands
 * were rebuilt in December 2026. Quests use them for "do this in the Graveyard" and "find
 * your way around the Dwarven Mines".
 */
public final class Zones {
	private static final Map<Island, Set<String>> BY_ISLAND = new EnumMap<>(Island.class);
	private static final Map<String, Island> ISLAND_OF = new HashMap<>();
	private static final Map<String, String> PROPER = new HashMap<>();
	/** How to say "in the X" when the plain rule reads wrong. */
	private static final Map<String, String> PHRASE = new HashMap<>();
	/** Small places inside bigger ones, like the Tavern in the Graveyard. */
	private static final Map<String, String> PARENT = new HashMap<>();

	private Zones() {
	}

	private static void add(Island island, String... names) {
		Set<String> set = BY_ISLAND.computeIfAbsent(island, k -> new LinkedHashSet<>());
		for (String n : names) {
			String key = key(n);
			set.add(key);
			ISLAND_OF.put(key, island);
			PROPER.put(key, n);
		}
	}

	private static void say(String zone, String phrase) {
		PHRASE.put(key(zone), phrase);
	}

	static {
		add(Island.HUB, "Village", "Auction House", "Bank", "Bazaar Alley", "Builder's House", "Community Center", "Library",
				"Flower House", "Museum", "Carnival", "Coal Mine", "Colosseum", "Crypts", "Election Room", "Farm", "Farmhouse",
				"Fishing Outpost", "Fisherman's Hut", "Forest", "Foraging Camp", "Graveyard", "Tavern", "Mining District",
				"Blacksmith", "Mountain", "Ruins", "Unincorporated", "Wilderness", "Wizard Tower", "Catacombs Entrance",
				"Combat Settlement", "Archery Range", "Trade Center", "Thaumaturgist", "Canvas Room", "Weaponsmith", "Pet Care",
				"Rabbit House", "Artist's Abode", "Weather Station", "Hexatorum", "Sewer", "Abiphones & Co.", "Security Hall",
				"Fashion Shop", "Shen's Auction", "Regalia Room", "Taylor's Shop");
		add(Island.PARK, "The Park", "Birch Park", "Spruce Woods", "Dark Thicket", "Trials of Fire", "Savanna Woodland",
				"Jungle Island", "Howling Cave", "Soul Cave", "Spirit Cave", "Melody's Plateau", "Lonely Island", "Viking Longhouse");
		add(Island.SPIDERS_DEN, "Spider's Den", "Arachne's Burrow", "Arachne's Sanctuary", "Archaeologist's Camp",
				"Grandma's House", "Gravel Mines", "Spider Mound", "Michael's Crib");
		add(Island.END, "The End", "Dragon's Nest", "Void Slate", "Zealot Bruiser Hideout", "Void Sepulture");
		add(Island.GOLEMFORGE, "Golemforge", "Copper Mine", "Iron Mine", "Gold Mine", "The Mint", "Golemheart Mine", "Golemforge Bank",
				"Cole's Home", "Rock Petting Zoo", "Poppy Garden", "Rusty's Closet", "Pickaxes 'N More");
		add(Island.DEEP_CAVERNS, "Deep Caverns", "Hidden Cavern", "Lapis Quarry", "Enchanted Cultgrounds", "Enchanting Shop", "Cult Library",
				"Cult Baths", "Redstone Caverns", "Piglin's Den", "Piglin's Den Bank", "Slimehill", "Slimehold", "Diamond Reserve");
		add(Island.DWARVEN_MINES, "Dwarven Mines", "Dwarven Village", "Dwarven Tavern", "The Lift", "Palace Bridge", "Royal Palace",
				"Royal Quarters", "Barracks of Heroes", "Grand Library", "Hanging Court", "Lava Springs", "Forge Basin", "The Forge",
				"Rampart's Quarry", "Upper Mines", "Cliffside Veins", "Divan's Gateway", "Great Ice Wall", "Aristocrat Passage",
				"Royal Mines", "Goblin Burrows", "Far Reserve", "Ironman's Guild", "Gates to the Mines", "The Mist", "Abandoned Quarry",
				"Dwarven Base Camp", "Fossil Research Center", "Glacite Tunnels", "Great Glacite Lake", "Grandpa Wolf's Cave");
		add(Island.CRYSTAL_HOLLOWS, "Crystal Hollows", "Jungle", "Jungle Temple", "Mithril Deposits", "Mines of Divan", "Goblin Holdout",
				"Goblin Queen's Den", "Precursor Remnants", "Lost Precursor City", "Crystal Nucleus", "Magma Fields", "Khazad-dûm",
				"Fairy Grotto", "Dragon's Lair");
		add(Island.CRIMSON_ISLE, "Crimson Isle", "Stronghold", "Scarleton", "Scarleton Plaza", "Dojo", "Burning Desert",
				"Blazing Volcano", "Mystic Marsh", "Dragontail", "Dragontail Townsquare", "Forgotten Skull", "Smoldering Tomb",
				"The Wasteland", "Cathedral", "Barbarian Outpost", "Mage Outpost", "Magma Chamber", "Crimson Fields",
				"Ruins of Ashfang", "Plhlegblast Pool", "Belly of the Beast", "Matriarch's Lair", "Odger's Hut", "Courtyard",
				"The Dukedom", "The Bastion", "Chief's Hut", "Aura's Lab", "Throne Room", "Mage Council", "Dojo Arena", "Minion Shop",
				"Igrupan's House", "Igrupan's Chicken Coop", "Dragontail Bank", "Dragontail Bazaar", "Dragontail Auction House",
				"Dragontail Blacksmith", "Scarleton Bank", "Scarleton Bazaar", "Scarleton Auction House", "Scarleton Blacksmith",
				"Scarleton Minion Shop");
		add(Island.FARMING_ISLANDS, "The Barn", "Windmill", "Mushroom Desert", "Oasis", "Desert Settlement", "Trapper's Den",
				"Shepherd's Keep", "Jake's House", "The Observatory", "Mushroom Gorge", "Overgrown Mushroom Cave",
				"Glowing Mushroom Cave", "Archaeological Site", "Desert Mountain", "Underground Lab", "Treasure Hunter Camp");
		add(Island.GALATEA, "Moonglade Marsh", "Tangleburg", "Tangleburg's Path", "Evergreen Plateau", "North Reaches",
				"South Reaches", "West Reaches", "Verdant Summit", "Murkwater Outpost", "Moonglade's Edge", "Tranquil Pass",
				"Tranquility Sanctum", "North Wetlands", "South Wetlands", "Westbound Wetlands", "Murkwater Loch",
				"Murkwater Shallows", "Murkwater Depths", "Driptoad Pass", "Driptoad Delve", "Kelpwoven Tunnels",
				"Reefguard Pass", "Drowned Reliquary", "Ancient Ruins", "Forest Temple", "Squid Cave", "Red House",
				"Wyrmgrove Tomb", "Restless Cave", "Fusion House", "Tangleburg Bank", "Tangleburg Library", "SwampCut Inc.",
				"Dive-Ember Pass", "Stride-Ember Fissure", "Side-Ember Way", "Reefguard Depths", "Bubbleboost Column", "Tomb Floodway");
		add(Island.TORRHUS, "Torrhus Canyon", "Torrhus Heights", "Miria's Hut", "Spring Path", "Torrhus Springs",
				"Spring Shallows", "Spring Depths", "Ant's Cave", "Desert Temple", "Hotspot Haven", "Pangolin Hideaway",
				"Critter Safari Entrance");
		add(Island.SAFARI, "Critter Safari");
		add(Island.WINTER, "Jerry's Workshop", "Glacial Cave", "Hot Springs", "Jerry Pond", "Mount Jerry", "Reflective Pond",
				"Sunken Jerry Pond", "Gary's Shack", "Terry's Shack", "Einary's Emporium", "Sherry's Showroom");
		add(Island.RIFT, "Wyld Woods", "Broken Cage", "Enigma's Crib", "Pumpgrotto", "Shifted Tavern", "Black Lagoon",
				"Lagoon Cave", "Lagoon Hut", "Leeches Lair", "West Village", "Dolphin Trainer", "Cake House", "Infested House",
				"Mirrorverse", "Dreadfarm", "Great Beanstalk", "Village Plaza", "Empty Bank", "Déjà Vu Alley", "Murder House",
				"Half-Eaten Cave", "Lonely Terrace", "Barry Center", "Book in a Book", "Living Cave", "Living Stillness",
				"Barrier Street", "Photon Pathway", "Stillgore Château", "Oubliette", "Fairylosophy Tower", "The Mountaintop",
				"Continuum", "Time Chamber", "Trial Grounds", "Time-Torn Isles", "Rose's End", "Cerebral Citadel",
				"Walk of Fame", "Wizardman Bureau", "Otherside", "Rift Gallery", "Rift Gallery Entrance", "Around Colosseum", "Barry HQ",
				"The Vents", "Wizardman Brawl");
		add(Island.DUNGEON_HUB, "Dungeon Hub");
		add(Island.BACKWATER_BAYOU, "Backwater Bayou");
		add(Island.LOTUS_ATOLL, "Lotus Atoll", "Lotus Eater's Cave", "Tewtil Tunnel", "Lotus Highlands");

		inside("Graveyard", "Tavern");
		inside("Farm", "Farmhouse");
		inside("Forest", "Foraging Camp");
		inside("Fishing Outpost", "Fisherman's Hut");
		inside("Arachne's Burrow", "Arachne's Sanctuary");
		inside("Goblin Holdout", "Goblin Queen's Den");
		inside("Jungle", "Jungle Temple");
		inside("The Barn", "Windmill");
		inside("Mushroom Desert", "Mushroom Gorge", "Overgrown Mushroom Cave", "Glowing Mushroom Cave", "Desert Settlement", "Oasis",
				"Trapper's Den", "Shepherd's Keep", "Jake's House", "The Observatory", "Archaeological Site", "Desert Mountain");
		inside("Gold Mine", "The Mint");
		inside("Lapis Quarry", "Enchanted Cultgrounds", "Enchanting Shop", "Cult Library", "Cult Baths");
		inside("Redstone Caverns", "Piglin's Den", "Piglin's Den Bank");
		inside("Slimehill", "Slimehold");
		inside("Mithril Deposits", "Mines of Divan");
		inside("Precursor Remnants", "Lost Precursor City");

		say("Mountain", "on the Mountain");
		say("Spider Mound", "on the Spider Mound");
		say("Slimehill", "on Slimehill");
		say("Slimehold", "in Slimehold");
		say("Jungle Island", "on Jungle Island");
		say("Lonely Island", "on Lonely Island");
		say("Melody's Plateau", "on Melody's Plateau");
		say("Mount Jerry", "on Mount Jerry");
		say("Blazing Volcano", "on the Blazing Volcano");
		say("Great Ice Wall", "at the Great Ice Wall");
		say("Scarleton", "in Scarleton");
		say("Dragontail", "in Dragontail");
		say("Tangleburg", "in Tangleburg");
		say("Galatea", "in Galatea");
		say("Khazad-dûm", "in Khazad-dûm");
		say("Moonglade Marsh", "in Moonglade Marsh");
		say("Mirrorverse", "in the Mirrorverse");
		say("Stillgore Château", "in Stillgore Château");
		say("Wyld Woods", "in the Wyld Woods");
		// places named after someone go without "the"
		for (String own : new String[] {"Arachne's Burrow", "Arachne's Sanctuary", "Grandma's House", "Rampart's Quarry",
				"Divan's Gateway", "Jake's House", "Miria's Hut", "Gary's Shack", "Terry's Shack", "Einary's Emporium",
				"Sherry's Showroom", "Odger's Hut", "Aura's Lab", "Michael's Crib", "Cole's Home", "Rusty's Closet", "Igrupan's House", "Enigma's Crib", "Rose's End", "Jerry's Workshop"}) {
			say(own, "in " + own);
		}
	}

	private static void inside(String parent, String... children) {
		for (String c : children) {
			PARENT.put(key(c), key(parent));
		}
	}

	/** The bigger place a zone lies in, as a key, or null. */
	public static String parent(String name) {
		return PARENT.get(key(name));
	}

	/** Lower case letters, digits and single spaces, without accents or symbols. */
	public static String key(String name) {
		if (name == null) {
			return "";
		}
		String plain = Normalizer.normalize(name, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9& ]", "").replaceAll("\\s+", " ").trim();
	}

	public static boolean known(String name) {
		return PROPER.containsKey(key(name));
	}

	/** The zones of an island, as keys. Empty for islands that don't have named zones. */
	public static Set<String> of(Island island) {
		Set<String> s = BY_ISLAND.get(island);
		return s == null ? Set.of() : s;
	}

	/** The island a zone belongs to, or UNKNOWN for names we don't know. */
	public static Island islandOf(String name) {
		return ISLAND_OF.getOrDefault(key(name), Island.UNKNOWN);
	}

	/** The name as the sidebar spells it. */
	public static String proper(String name) {
		return PROPER.getOrDefault(key(name), name);
	}

	/** "in the Graveyard", "in the Piglin's Den", "in Arachne's Burrow", "on the Mountain". */
	public static String where(String name) {
		String key = key(name);
		String phrase = PHRASE.get(key);
		if (phrase != null) {
			return phrase;
		}
		String proper = proper(name);
		return "in the " + (proper.startsWith("The ") ? proper.substring(4) : proper);
	}

	/** Every zone we know, for the tests. */
	public static List<String> all() {
		return List.copyOf(PROPER.values());
	}
}
