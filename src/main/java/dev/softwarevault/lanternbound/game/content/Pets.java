package dev.softwarevault.lanternbound.game.content;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The SkyBlock pet that tags along down in the isles. Nobody from up there is drawn as they
 * are: each pet is matched by name to one of a handful of little critters made for the isles
 * and painted in a colour of its own. Anything not on the list goes by the words in its name,
 * and anything left over comes down as a lantern sprite.
 */
public final class Pets {
	/** A kind of critter. Floaters bob along in the air, the rest trot. */
	public enum Kind {
		DRAGON(true), CAT(false), DOG(false), BIRD(true), BEE(true), BLOB(false), GOLEM(false), FLUFF(false),
		FISH(true), GHOST(true), BONES(false), BUG(false), MONKEY(false), TURTLE(false), CRITTER(false), LANTERN(true);

		public final boolean floats;

		Kind(boolean floats) {
			this.floats = floats;
		}

		/** What it sounds like when it is patted. */
		public String voice() {
			return switch (this) {
				case BIRD, BEE, BUG, CRITTER, MONKEY -> "pet_chirp";
				case CAT, DOG, FLUFF, DRAGON -> "pet_purr";
				default -> "pet_boop";
			};
		}

		/** The sprite family name, "pet.dragon" and so on. */
		public String sprite() {
			return "pet." + name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * How one pet comes down.
	 *
	 * @param what how the isles describe it: "a little dragon"
	 */
	public record Look(String name, Kind kind, int tint, String what) {
	}

	private static final Map<String, Look> KNOWN = new HashMap<>();

	private static void pet(String name, Kind kind, int tint, String what) {
		KNOWN.put(name.toLowerCase(Locale.ROOT), new Look(name, kind, tint, what));
	}

	static {
		pet("Ender Dragon", Kind.DRAGON, 0xFF9A6BD6, "a little violet dragon");
		pet("Golden Dragon", Kind.DRAGON, 0xFFF2C04A, "a little golden dragon");
		pet("Tyrannosaurus", Kind.DRAGON, 0xFF6E9A4A, "a small, very proud lizard");
		pet("Spinosaurus", Kind.DRAGON, 0xFF4E8A86, "a small, very proud lizard");
		pet("Ankylosaurus", Kind.TURTLE, 0xFF9A8456, "a spiky little tortoise");
		pet("Pterodactyl", Kind.BIRD, 0xFF8A7A5A, "a leathery little bird");

		pet("Black Cat", Kind.CAT, 0xFF3A3346, "a little black cat");
		pet("Ocelot", Kind.CAT, 0xFFD9B04A, "a spotted little cat");
		pet("Tiger", Kind.CAT, 0xFFE0782A, "a tiny tiger");
		pet("Lion", Kind.CAT, 0xFFD8A24E, "a very small lion");
		pet("Jaguar", Kind.CAT, 0xFFC9963E, "a spotted little cat");

		pet("Wolf", Kind.DOG, 0xFFA2A8B2, "a little grey wolf");
		pet("Hound", Kind.DOG, 0xFF55506A, "a shadowy little hound");
		pet("Grandma Wolf", Kind.DOG, 0xFFD6D0DA, "a kindly old wolf");
		pet("Reindeer", Kind.FLUFF, 0xFF9A6A44, "a little reindeer");

		pet("Parrot", Kind.BIRD, 0xFFD8432E, "a chatty red parrot");
		pet("Phoenix", Kind.BIRD, 0xFFF26B2A, "a little bird made of fire");
		pet("Griffin", Kind.BIRD, 0xFFC9A066, "a little griffin");
		pet("Owl", Kind.BIRD, 0xFF8A6A4A, "a round little owl");
		pet("Penguin", Kind.BIRD, 0xFF3E4252, "a very serious penguin");
		pet("Chicken", Kind.BIRD, 0xFFF2EEE6, "a chicken, unbothered");
		pet("Bat", Kind.BIRD, 0xFF4A3A4E, "a little bat");
		pet("Flying Fish", Kind.FISH, 0xFF5AA8E0, "a fish who decided to fly");

		pet("Bee", Kind.BEE, 0xFFF2C230, "a busy little bee");

		pet("Magma Cube", Kind.BLOB, 0xFFC0482E, "a warm little blob");
		pet("Jellyfish", Kind.BLOB, 0xFFE88AD8, "a wobbly jellyfish");
		pet("Slug", Kind.BLOB, 0xFF8AB84A, "a slug, at its own pace");
		pet("Snail", Kind.BLOB, 0xFFB08A5A, "a snail, at its own pace");
		pet("Frog", Kind.BLOB, 0xFF5EAA4A, "a little frog");
		pet("Snowman", Kind.BLOB, 0xFFF2F4FA, "a snowman the size of a snowball");
		pet("Kuudra", Kind.BLOB, 0xFFE0603A, "a small, grumpy lump of magma");
		pet("Bal", Kind.BLOB, 0xFFE89A3A, "a small, grumpy lump of magma");

		pet("Golem", Kind.GOLEM, 0xFFC0B8B0, "a tiny iron golem");
		pet("Mithril Golem", Kind.GOLEM, 0xFF5AD0C0, "a tiny mithril golem");
		pet("Glacite Golem", Kind.GOLEM, 0xFF9AD8F2, "a tiny golem of ice");
		pet("Rock", Kind.GOLEM, 0xFF8E8E94, "a rock, which follows you somehow");

		pet("Sheep", Kind.FLUFF, 0xFFF2F0EA, "a fluffy little sheep");
		pet("Pig", Kind.FLUFF, 0xFFF2A0A8, "a cheerful little pig");
		pet("Elephant", Kind.FLUFF, 0xFFA0A0B0, "a pocket elephant");
		pet("Rabbit", Kind.FLUFF, 0xFFC8A27A, "a little rabbit");
		pet("Mooshroom Cow", Kind.FLUFF, 0xFFC0392B, "a spotty little cow");
		pet("Giraffe", Kind.FLUFF, 0xFFE0B04A, "a short giraffe, somehow");
		pet("Horse", Kind.FLUFF, 0xFF8A5A3A, "a pony");
		pet("Skeleton Horse", Kind.FLUFF, 0xFFD8D4C8, "a very bony pony");
		pet("Mammoth", Kind.FLUFF, 0xFF7A5A4A, "a woolly little mammoth");
		pet("Baby Yeti", Kind.FLUFF, 0xFFF2F2F8, "a baby yeti, still small");

		pet("Squid", Kind.FISH, 0xFF4A5A9A, "a squid, floating politely");
		pet("Dolphin", Kind.FISH, 0xFF7A9AC8, "a little dolphin in the air");
		pet("Blue Whale", Kind.FISH, 0xFF3A6AB8, "a whale the size of a loaf");
		pet("Megalodon", Kind.FISH, 0xFF6A7A8A, "a small but toothy fish");
		pet("Ammonite", Kind.FISH, 0xFFD89A6A, "a curly old shell");
		pet("Guardian", Kind.FISH, 0xFF5AA89A, "a one-eyed fish");
		pet("Turtle", Kind.TURTLE, 0xFF5A9A4A, "a little turtle");

		pet("Spirit", Kind.GHOST, 0xFFDCE6F2, "a friendly little spirit");
		pet("Wisp", Kind.GHOST, 0xFF8AF2D8, "a drifting wisp");
		pet("Blaze", Kind.GHOST, 0xFFF2A030, "a little flame with opinions");
		pet("Enderman", Kind.GHOST, 0xFF3A2A4A, "a shy, tall shadow, made small");
		pet("Phantom", Kind.GHOST, 0xFF6A7AB8, "a little night phantom");

		pet("Skeleton", Kind.BONES, 0xFFE8E4D8, "a rattly little skeleton");
		pet("Wither Skeleton", Kind.BONES, 0xFF46464E, "a sooty little skeleton");
		pet("Zombie", Kind.BONES, 0xFF6A9A5A, "a slow little zombie");
		pet("Ghoul", Kind.BONES, 0xFF7A8A6A, "a sleepy little ghoul");
		pet("Pigman", Kind.BONES, 0xFFE8A0A0, "a scruffy little pigman");

		pet("Spider", Kind.BUG, 0xFF5A4646, "a small spider with good manners");
		pet("Tarantula", Kind.BUG, 0xFF3E2E2E, "a fuzzy little spider");
		pet("Silverfish", Kind.BUG, 0xFFA8A8B8, "a silverfish, skittering");
		pet("Endermite", Kind.BUG, 0xFF8A5AC8, "a twitchy little mite");
		pet("Scatha", Kind.BUG, 0xFF8A6A4A, "a burrowing little worm");
		pet("Hermit Crab", Kind.BUG, 0xFFD8603A, "a crab carrying its house");

		pet("Monkey", Kind.MONKEY, 0xFF8A5A3A, "a cheeky little monkey");
		pet("Goblin", Kind.MONKEY, 0xFF6E9A44, "a small goblin who means well");

		pet("Rat", Kind.CRITTER, 0xFF8A7A6A, "a rat with a good heart");
		pet("Mole", Kind.CRITTER, 0xFF5A4A4A, "a mole, blinking at the light");
		pet("Armadillo", Kind.CRITTER, 0xFFB08A6A, "a rolling armadillo");
		pet("Rift Ferret", Kind.CRITTER, 0xFFC8A0F2, "a ferret from somewhere odd");
		pet("Bingo", Kind.CRITTER, 0xFFF2D04A, "a cheerful little critter");
		pet("Jerry", Kind.LANTERN, 0xFF9ADB6A, "a green lantern sprite who insists it is a pet");
	}

	private Pets() {
	}

	/** How a pet up there comes down to the isles; never null. */
	public static Look of(String name) {
		String key = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
		Look known = KNOWN.get(key);
		if (known != null) {
			return known;
		}
		// a pet newer than this list, by the words in its name
		String n = key;
		Kind kind;
		String what;
		if (n.contains("dragon")) {
			kind = Kind.DRAGON;
			what = "a little dragon";
		} else if (n.contains("golem")) {
			kind = Kind.GOLEM;
			what = "a tiny golem";
		} else if (n.contains("cat") || n.contains("lynx")) {
			kind = Kind.CAT;
			what = "a little cat";
		} else if (n.contains("wolf") || n.contains("hound") || n.contains("dog") || n.contains("fox")) {
			kind = Kind.DOG;
			what = "a little hound";
		} else if (n.contains("fish") || n.contains("whale") || n.contains("shark") || n.contains("squid")) {
			kind = Kind.FISH;
			what = "a fish floating along";
		} else if (n.contains("spirit") || n.contains("soul") || n.contains("wisp") || n.contains("ghost")) {
			kind = Kind.GHOST;
			what = "a drifting spirit";
		} else if (n.contains("skeleton") || n.contains("zombie")) {
			kind = Kind.BONES;
			what = "a rattly little skeleton";
		} else if (n.contains("spider") || n.contains("mite") || n.contains("worm") || n.contains("crab")) {
			kind = Kind.BUG;
			what = "a scuttling little thing";
		} else if (n.contains("bird") || n.contains("owl") || n.contains("parrot") || n.contains("bat")) {
			kind = Kind.BIRD;
			what = "a little bird";
		} else {
			kind = Kind.LANTERN;
			what = "a lantern sprite";
		}
		String shown = name == null || name.isBlank() ? "Lantern Sprite" : name.trim();
		return new Look(shown, kind, kind == Kind.LANTERN ? 0xFFF6C24A : tintFor(key), what);
	}

	/** A steady, soft colour from the name, so a new pet looks the same every time. */
	static int tintFor(String key) {
		float hue = (key.hashCode() & 0xFFFF) / 65536f * 6f;
		int sector = (int) hue;
		float f = hue - sector;
		float v = 0.85f;
		float p = v * (1 - 0.45f);
		float q = v * (1 - 0.45f * f);
		float t = v * (1 - 0.45f * (1 - f));
		float[] rgb = switch (sector % 6) {
			case 0 -> new float[] {v, t, p};
			case 1 -> new float[] {q, v, p};
			case 2 -> new float[] {p, v, t};
			case 3 -> new float[] {p, q, v};
			case 4 -> new float[] {t, p, v};
			default -> new float[] {v, p, q};
		};
		return 0xFF000000 | Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
	}

	/** Every pet on the list, for tests. */
	public static Iterable<Look> known() {
		return KNOWN.values();
	}
}
