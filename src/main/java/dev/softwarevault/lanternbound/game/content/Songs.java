package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The songbook: every piece of music in the game with a title, in the order the road plays
 * them. A song shows up in the book once it has been heard, and the book belongs to the
 * account, so a new story starts with the songs the old ones found.
 */
public final class Songs {
	/** @param where where it plays, for the line under the title */
	public record Song(String track, String title, String where) {
	}

	private static final List<Song> ALL = new ArrayList<>();

	private static void song(String track, String title, String where) {
		ALL.add(new Song(track, title, where));
	}

	static {
		song("title", "A Story Told in Echoes", "The title screen");
		song("home", "Kettle On at Hearthstead", "Hearthstead");
		song("town", "Lanternvale Hums", "Lanternvale");
		song("fields", "Hay Days", "Haybarrow");
		song("forest", "Under Whisperwood", "Whisperwood");
		song("lune", "Lunewild Lullaby", "Lunewild");
		song("silk", "Silk and Thorns", "Silkthorn Hollow");
		song("mines", "Hammers in the Dark", "Anvilheart");
		song("crystal", "Glimmer and Hum", "Prismdeep");
		song("mire", "Mirefen Fog", "Mirefen");
		song("cinder", "Cinder Reach Stomp", "Cinder Reach");
		song("ossuary", "Candles in the Ossuary", "The Ossuary");
		song("starfall", "Falling Stars, Slowly", "Starfall Rim");
		song("seam", "Through the Seam", "The Seam");
		song("frost", "Frostbell Bells", "Frostbell");
		song("still", "The Still Court", "The Still Court");
		song("boss", "Something Big", "Boss fights on the Lantern Road");
		song("boss_final", "The Last Lantern", "The last fight of the first act");
		song("gloaming", "Gloaming Stair Waltz", "The Gloaming Stair");
		song("supper", "Supper at the Long Table", "The Long Table");
		song("story", "Once Upon a Page", "Storybook Vale");
		song("dream", "The Sea of Sleep", "The Sea of Sleep");
		song("hunt", "Owlwatch Wood", "Owlwatch Wood");
		song("midnight", "Midnight Market Tango", "The Midnight Market");
		song("gulf", "Down in the Gulf", "The Gulf, inside and out");
		song("mill", "The Night Mill Turns", "The Night Mill");
		song("worry", "A Five-Beat Worry", "The Fretting Fields");
		song("rime", "Rimeglass Mere", "Rimeglass Mere");
		song("choir", "The Choir Cliffs", "The Choir Cliffs");
		song("choir_full", "Every Voice", "The Choir Cliffs, all together");
		song("daybreak", "Daybreak Rim", "Daybreak Rim");
		song("boss_night", "Fighting in the Dark", "Boss fights on the Night Road");
		song("boss_dawn", "Before the Dawn", "The last fight of the night");
		song("ending", "Walking Home", "The very end");
		song("goose", "Honk", "Running after the post");
		song("letters", "Eleven Letters", "Letters that took a long time");
		song("wickby_grey", "Washing on the Line", "A place nobody remembers");
		song("last_grey", "What Was It Called", "The last of the grey");
		song("wickby", "The Sixteenth Lantern", "Wickby");
	}

	private Songs() {
	}

	public static List<Song> all() {
		return List.copyOf(ALL);
	}

	/**
	 * What the book has in it: everything the account has heard, plus the music of every place
	 * this story has been to and every boss it has beaten, for saves older than the book.
	 */
	public static Set<String> known(Set<String> heard, SaveGame save) {
		Set<String> out = new HashSet<>(heard);
		out.add("title");
		for (String r : save.world.visited) {
			if (Regions.exists(r) && (!r.equals("wickby") || save.world.flags.contains("wick.lit"))) {
				out.add(Regions.get(r).music());
			}
		}
		for (BossDef b : Bosses.all()) {
			if (save.world.flags.contains("boss." + b.id())) {
				out.add(b.music());
			}
		}
		return out;
	}

	public static Song get(String track) {
		for (Song s : ALL) {
			if (s.track.equals(track)) {
				return s;
			}
		}
		return null;
	}
}
