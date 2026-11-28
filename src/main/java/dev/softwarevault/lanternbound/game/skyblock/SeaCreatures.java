package dev.softwarevault.lanternbound.game.skyblock;

import java.util.HashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.skyblock.SbEvent.Rarity;

/** The chat line Hypixel sends when each sea creature is reeled in. */
final class SeaCreatures {
	record Entry(String name, Rarity rarity) {
	}

	private static final Map<String, Entry> BY_MESSAGE = new HashMap<>();

	private static void add(String name, Rarity rarity, String message) {
		BY_MESSAGE.put(message, new Entry(name, rarity));
	}

	static Entry match(String strippedLine) {
		return BY_MESSAGE.get(strippedLine.trim());
	}

	static int size() {
		return BY_MESSAGE.size();
	}

	static {
		// water
		add("Squid", Rarity.COMMON, "A Squid appeared.");
		add("Sea Walker", Rarity.COMMON, "You caught a Sea Walker.");
		add("Sea Witch", Rarity.UNCOMMON, "It looks like you've disrupted the Sea Witch's brewing session. Watch out, she's furious!");
		add("Sea Archer", Rarity.UNCOMMON, "You reeled in a Sea Archer.");
		add("Rider of the Deep", Rarity.UNCOMMON, "The Rider of the Deep has emerged.");
		add("Catfish", Rarity.RARE, "Huh? A Catfish!");
		add("Sea Leech", Rarity.RARE, "Gross! A Sea Leech!");
		add("Guardian Defender", Rarity.EPIC, "You've discovered a Guardian Defender of the sea.");
		add("Deep Sea Protector", Rarity.EPIC, "You have awoken the Deep Sea Protector, prepare for a battle!");
		add("Water Hydra", Rarity.LEGENDARY, "The Water Hydra has come to test your strength.");
		// Backwater Bayou
		add("Dumpster Diver", Rarity.UNCOMMON, "A Dumpster Diver has emerged from the swamp!");
		add("Trash Gobbler", Rarity.COMMON, "The Trash Gobbler is hungry for you!");
		add("Banshee", Rarity.RARE, "The desolate wail of a Banshee breaks the silence.");
		add("Bayou Sludge", Rarity.EPIC, "A swampy mass of slime emerges, the Bayou Sludge!");
		add("Alligator", Rarity.LEGENDARY, "A long snout breaks the surface of the water. It's an Alligator!");
		add("Titanoboa", Rarity.MYTHIC, "A massive Titanoboa surfaces. It's body stretches as far as the eye can see.");
		// Lotus Atoll (Hypixel's own text uses a long dash here, kept as an escape)
		add("Atoll Croaker", Rarity.COMMON, "An inquisitive Atoll Croaker takes the bait!");
		add("Puddle Jumper", Rarity.LEGENDARY, "A Puddle Jumper is preparing for liftoff\u2014cast your rod into it and hold on tight!");
		add("Lotus Guardian", Rarity.UNCOMMON, "A Lotus Guardian emerges, ready to protect the Atoll.");
		add("gorF", Rarity.RARE, "What even is that?! A... gorF?");
		add("Frog Prince", Rarity.MYTHIC, "Bow down before the Frog Prince... or pay the hefty price!");
		add("Drowned Captain", Rarity.EPIC, "A Drowned Captain takes hold of your bobber!");
		// Moonglade Marsh
		add("Bogged", Rarity.COMMON, "You've hooked a Bogged!");
		add("Wetwing", Rarity.UNCOMMON, "Look! A Wetwing emerges!");
		add("Tadgang", Rarity.RARE, "A gang of Liltads!");
		add("Ent", Rarity.EPIC, "You've hooked an Ent, as ancient as the forest itself.");
		add("Stridersurfer", Rarity.RARE, "You caught a Stridersurfer.");
		add("The Loch Emperor", Rarity.LEGENDARY, "The Loch Emperor arises from the depths.");
		add("Nessie", Rarity.MYTHIC, "You've caused a disturbance in the loch. Could it be... Nessie?");
		// Torrhus Canyon
		add("Haggard", Rarity.COMMON, "A Haggard stumbles to the shore, ready for a fight!");
		add("Brineling", Rarity.UNCOMMON, "A Brineling interrupts you with a stream of bubbles!");
		add("Sprawl", Rarity.RARE, "A Sprawl emerges from the blue, and it's looking for you!");
		add("Torrid", Rarity.EPIC, "The laughter of a Torrid echoes through the air.");
		add("Silkbreeze", Rarity.LEGENDARY, "Something zips through the air - it's a Silkbreeze!");
		add("Giant Isopod", Rarity.MYTHIC, "A Giant Isopod was dredged up from the depths!");
		// Crimson Isle
		add("Fried Chicken", Rarity.COMMON, "Smells of burning. Must be a Fried Chicken.");
		add("Volcanic Snail", Rarity.UNCOMMON, "You feel a burning sensation as you reel in a Volcanic Snail!");
		add("Fireproof Witch", Rarity.RARE, "Trouble's brewing, it's a Fireproof Witch!");
		add("Magma Slug", Rarity.UNCOMMON, "From beneath the lava appears a Magma Slug.");
		add("Moogma", Rarity.UNCOMMON, "You hear a faint Moo from the lava... A Moogma appears.");
		add("Lava Leech", Rarity.RARE, "A small but fearsome Lava Leech emerges.");
		add("Pyroclastic Worm", Rarity.RARE, "You feel the heat radiating as a Pyroclastic Worm surfaces.");
		add("Magma Pillar", Rarity.EPIC, "A Magma Pillar rises from the lava.");
		add("Lava Flame", Rarity.RARE, "A Lava Flame flies out from beneath the lava.");
		add("Fire Eel", Rarity.RARE, "A Fire Eel slithers out from the depths.");
		add("Taurus", Rarity.EPIC, "Taurus and his steed emerge.");
		add("Thunder", Rarity.MYTHIC, "You hear a massive rumble as Thunder emerges.");
		add("Fiery Scuttler", Rarity.LEGENDARY, "A Fiery Scuttler inconspicuously waddles up to you, friends in tow.");
		add("Lord Jawbus", Rarity.MYTHIC, "You have angered a legendary creature... Lord Jawbus has arrived.");
		add("Ragnarok", Rarity.MYTHIC, "The sky darkens and the air thickens. The end times are upon us: Ragnarok is here.");
		// Jerry's Workshop
		add("Frosty", Rarity.COMMON, "It's a snowman! He looks harmless.");
		add("Frozen Steve", Rarity.COMMON, "Frozen Steve fell into the pond long ago, never to resurface...until now!");
		add("Grinch", Rarity.UNCOMMON, "The Grinch stole Jerry's Gifts...get them back!");
		add("Yeti", Rarity.LEGENDARY, "What is this creature!?");
		add("Nutcracker", Rarity.LEGENDARY, "You found a forgotten Nutcracker laying beneath the ice.");
		add("Reindrake", Rarity.LEGENDARY, "A Reindrake forms from the depths.");
		// Spooky Festival
		add("Jumpin' Jack", Rarity.COMMON, "Watch out! It's Jumpin' Jack.");
		add("Scarecrow", Rarity.COMMON, "Phew! It's only a Scarecrow.");
		add("Nightmare", Rarity.RARE, "You hear trotting from beneath the waves, you caught a Nightmare.");
		add("Werewolf", Rarity.EPIC, "It must be a full moon, a Werewolf appears.");
		add("Phantom Fisher", Rarity.LEGENDARY, "The spirit of a long lost Phantom Fisher has come to haunt you.");
		add("Grim Reaper", Rarity.LEGENDARY, "This can't be! The manifestation of death himself!");
		// Fishing Festival sharks
		add("Nurse Shark", Rarity.COMMON, "A tiny fin emerges from the water, you've caught a Nurse Shark.");
		add("Blue Shark", Rarity.UNCOMMON, "You spot a fin as blue as the water it came from, it's a Blue Shark.");
		add("Tiger Shark", Rarity.EPIC, "A striped beast bounds from the depths, the wild Tiger Shark!");
		add("Great White Shark", Rarity.LEGENDARY, "Hide no longer, a Great White Shark has tracked your scent and thirsts for your blood!");
		// hotspots
		add("Frog Man", Rarity.COMMON, "Is it a frog? Is it a man? Well, yes, sorta, IT'S FROG MAN!!!!!!");
		add("Inkling", Rarity.UNCOMMON, "You get an inkling that you've caught... an Inkling!");
		add("Snapping Turtle", Rarity.RARE, "A Snapping Turtle is coming your way, and it's ANGRY!");
		add("Blue Ringed Octopus", Rarity.LEGENDARY, "A garish set of tentacles arise. It's a Blue Ringed Octopus!");
		add("Wiki Tiki", Rarity.MYTHIC, "The water bubbles and froths. A massive form emerges- you have disturbed the Wiki Tiki! You shall pay the price.");
		// special waters
		add("Mithril Grubber", Rarity.UNCOMMON, "A leech of the mines surfaces... you've caught a Mithril Grubber.");
		add("Medium Mithril Grubber", Rarity.UNCOMMON, "A leech of the mines surfaces... you've caught a Medium Mithril Grubber.");
		add("Large Mithril Grubber", Rarity.UNCOMMON, "A leech of the mines surfaces... you've caught a Large Mithril Grubber.");
		add("Bloated Mithril Grubber", Rarity.UNCOMMON, "A leech of the mines surfaces... you've caught a Bloated Mithril Grubber.");
		add("Oasis Sheep", Rarity.UNCOMMON, "An Oasis Sheep appears from the water.");
		add("Oasis Rabbit", Rarity.UNCOMMON, "An Oasis Rabbit appears from the water.");
		add("Carrot King", Rarity.RARE, "Is this even a fish? It's the Carrot King!");
		add("Agarimoo", Rarity.RARE, "Your Chumcap Bucket trembles, it's an Agarimoo.");
		add("Water Worm", Rarity.RARE, "A Water Worm surfaces!");
		add("Poisoned Water Worm", Rarity.RARE, "A Poisoned Water Worm surfaces!");
		add("Flaming Worm", Rarity.RARE, "A Flaming Worm surfaces from the depths!");
		add("Lava Blaze", Rarity.EPIC, "A Lava Blaze has surfaced from the depths!");
		add("Lava Pigman", Rarity.EPIC, "A Lava Pigman arose from the depths!");
		add("Abyssal Miner", Rarity.LEGENDARY, "An Abyssal Miner breaks out of the water!");
		add("Plhlegblast", Rarity.MYTHIC, "WOAH! A Plhlegblast appeared.");
	}

	private SeaCreatures() {
	}
}
