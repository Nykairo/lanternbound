package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The post, once there is somebody to bring it: a letter a day from whoever has something to tell,
 * now and then with something in the envelope. The words are in post.txt under {@code letter_post_ID};
 * this knows who writes when, which ones have been read, and which one is in the bag today.
 */
public final class DailyPost {
	/**
	 * @param from who it is from, for the heading in the shoebox
	 * @param face whose portrait goes with it, or ""
	 * @param when flags that have to hold before anybody could write it
	 * @param gift an item that comes with it, or ""
	 */
	public record Letter(String id, String from, String face, String when, String gift, int count) {
		/** The label and the paper of it. */
		public String label() {
			return "post_" + id;
		}
	}

	private static final String READ = "post.read";
	private static final List<Letter> ALL = new ArrayList<>();

	private DailyPost() {
	}

	private static void letter(String id, String from, String face, String when, String gift, int count) {
		ALL.add(new Letter(id, from, face, when, gift, count));
	}

	private static void letter(String id, String from, String face, String when) {
		letter(id, from, face, when, "", 0);
	}

	static {
		letter("odile", "From Odile, next door", "odile", "");
		letter("tamsin", "From Tamsin, at a run", "tamsin", "");
		letter("bramble", "From the Committee", "bramble", "");
		letter("brin", "From Captain Brin", "brin", "");
		letter("pell", "From Pell's Provisions", "pell", "", "lantern_oil", 1);
		letter("garran", "From Garran. Burn this", "garran", "");
		letter("quill", "From the library", "quill", "");
		letter("rook", "From Old Rook", "rook", "");
		letter("sexton", "From Brother Sexton", "sexton", "boss.sexton");
		letter("crawley", "From Mister Crawley, last spring", "crawley", "");
		letter("linnet", "From Linnet", "linnet", "");

		letter("moon4", "For somebody else entirely", "", "");
		letter("chain", "A lucky letter", "", "");
		letter("key", "For whoever comes next", "", "");
		letter("caw", "From King Caw, probably", "", "", "glimmers", 40);
		letter("shadow", "From up there", "", "");
		letter("shadow2", "From up there again", "", "");

		letter("tuck", "From Farmer Tuck", "tuck", "boss.thresher", "honey_bread", 2);
		letter("burlap", "From Burlap, by hand", "burlap", "boss.thresher");
		letter("grandmother", "From Grandmother Oak", "grandmother", "boss.hollowbark");
		letter("sable", "From Sable", "sable", "boss.hollowbark");
		letter("nix", "From Nix", "nix", "boss.vey", "spider_silk", 2);
		letter("vey", "From Matron Vey", "vey", "boss.vey");
		letter("orrin", "From King Orrin, sealed", "orrin", "boss.cold_forge");
		letter("delva", "From Forewoman Delva", "delva", "boss.cold_forge", "ore_chunk", 2);
		letter("gizzle", "From Gizzle, with a bill", "gizzle", "boss.cold_forge", "glimmers", 1);
		letter("lumen", "From Lumen", "lumen", "boss.prism_heart", "prism_shard", 1);
		letter("ysolde", "From Ysolde", "ysolde", "boss.moonhart", "moon_silk", 1);
		letter("tinsel", "From Gaffer Tinsel", "tinsel", "boss.winterjaw", "frost_crystal", 2);

		letter("marigold", "From Marigold", "marigold", "boss.drowned_bell");
		letter("coil", "From Coil", "coil", "boss.drowned_bell");
		letter("accord", "From Brakka and Sel", "brakka", "boss.qorrath", "ember_tonic", 1);
		letter("ashlo", "From Brother Ashlo", "ashlo", "boss.warden");
		letter("quenna", "From Seer Quenna, in advance", "quenna", "boss.seraph");

		letter("gloam", "From Gloam", "gloam", "boss.old_hinge", "star_wick", 1);
		letter("ladle", "From Mother Ladle", "ladle", "boss.gobbler", "hearty_stew", 1);
		letter("crumb", "From Sir Crumb (Knight)", "crumb", "boss.gobbler");
		letter("nan", "From Nan Hush", "nan", "boss.ink_wolf");
		letter("moon", "From the Moon", "moon", "boss.ink_wolf");
		letter("nell", "From Nell Nod", "nell", "boss.night_mare", "dream_pearl", 1);
		letter("talon", "From Lady Talon", "talon", "boss.lady_talon", "owl_down", 1);
		letter("twelve", "From Mister Twelve", "twelve", "boss.lot_thirteen");
		letter("sly", "From nobody, says Sly", "sly", "boss.lot_thirteen", "midnight_coin", 1);
		letter("tock", "From Tock", "tock", "boss.gulp");
		letter("hollis", "From Hollis, who lives next door", "hollis", "hollis.home");
		letter("grist", "From the Union", "grist", "boss.dawnmaker");
		letter("kettlebell", "From Kettlebell", "kettlebell", "boss.dawnmaker", "dawn_bread", 1);
		letter("fret", "From Fret, one of three", "fret", "boss.wolf_at_three");
		letter("hoar", "From Old Hoar", "hoar", "boss.hoarwing");
		letter("lark", "From Maestro Lark", "lark", "boss.the_hush", "lark_quill", 1);
		letter("nocturne", "Not a letter", "nocturne", "morning");
		letter("sun", "From up there, very bright", "sun", "morning", "dawn_dust", 1);

		letter("barnaby", "From Barnaby (9)", "barnaby", "wick.over");
		letter("twins", "From Hettie and Lottie", "hettie", "wick.over", "star_wick", 1);
		letter("dunstan", "From Dunstan", "dunstan", "wick.over");
		letter("ambrose", "From Ambrose and the bees", "ambrose", "wick.over", "honey_bread", 3);
		letter("hester", "From Hester", "hester", "wick.over");
		letter("posy", "From Posy", "posy", "still.over");
		letter("pottle", "From Mister Pottle", "pottle", "still.over");
		letter("halden", "From Guard Halden", "halden", "still.over");
		letter("polish", "From Hollis, every morning", "hollis", "brass.over");
	}

	public static List<Letter> all() {
		return Collections.unmodifiableList(ALL);
	}

	public static Letter get(String id) {
		for (Letter l : ALL) {
			if (l.id().equals(id)) {
				return l;
			}
		}
		throw new IllegalArgumentException("nobody writes " + id);
	}

	/** The letters that have come, oldest first. */
	public static List<Letter> read(SaveGame save) {
		List<Letter> out = new ArrayList<>();
		for (String id : ids(save)) {
			for (Letter l : ALL) {
				if (l.id().equals(id)) {
					out.add(l);
				}
			}
		}
		return out;
	}

	private static List<String> ids(SaveGame save) {
		String have = save.world.marks.getOrDefault(READ, "");
		return have.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(have.split(" ")));
	}

	/**
	 * What is in the bag today: one that hasn't come yet, the same one until it has been read. Once
	 * everybody has written, the goose starts again with the one that came first.
	 */
	public static Letter today(SaveGame save, Sagas.Flags flags, long day) {
		List<String> had = ids(save);
		List<Letter> fresh = new ArrayList<>();
		for (Letter l : ALL) {
			if (!had.contains(l.id()) && flags.allFlags(l.when())) {
				fresh.add(l);
			}
		}
		if (!fresh.isEmpty()) {
			return fresh.get(new Random(save.seed ^ day * 0x9E3779B97F4A7C15L).nextInt(fresh.size()));
		}
		List<Letter> read = read(save);
		return read.isEmpty() ? null : read.get(0);
	}

	/** Puts it in the shoebox, at the bottom if it was in there already. */
	public static void keep(SaveGame save, Letter letter) {
		List<String> had = ids(save);
		had.remove(letter.id());
		had.add(letter.id());
		save.world.marks.put(READ, String.join(" ", had));
	}
}
