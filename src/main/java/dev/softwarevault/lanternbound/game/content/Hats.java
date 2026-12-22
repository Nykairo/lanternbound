package dev.softwarevault.lanternbound.game.content;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.Festival;

/**
 * Milliner Toque's stall in Lanternvale: hats for spare glimmers. They do nothing at all but
 * look good, on the hero and everywhere the hero is drawn. Four of them are only sold while
 * their festival is on; once bought they are yours for good.
 */
public final class Hats {
	/**
	 * @param festival only sold while this one is on, or null for always
	 */
	public record Hat(String id, String name, int price, Festival festival, String blurb) {
		public String flag() {
			return "hat." + id;
		}
	}

	private static final Map<String, Hat> ALL = new LinkedHashMap<>();

	private static void hat(String id, String name, int price, Festival festival, String blurb) {
		ALL.put(id, new Hat(id, name, price, festival, blurb));
	}

	static {
		hat("crown", "Paper Crown", 150, null, "Folded from an old notice. Rules nothing, looks wonderful.");
		hat("strawhat", "Straw Hat", 200, null, "Keeps the sun off and the crows guessing.");
		hat("daisies", "Daisy Crown", 220, null, "Picked fresh every morning, somehow.");
		hat("feather", "Griffin Feather", 240, null, "Tucked behind the ear, for luck and for looks.");
		hat("propeller", "Propeller Beanie", 280, null, "Does not fly. Has tried.");
		hat("captain", "Captain's Cap", 300, null, "Makes any puddle feel like the open sea.");
		hat("tricorn", "Crier's Tricorn", 320, null, "Three corners, every one of them important.");
		hat("candlehelm", "Delver's Candle Helm", 340, null, "Light where you need it, wax where you don't.");
		hat("bowler", "Very Good Bowler", 360, null, "Somebody important wore one once. Probably.");
		hat("jester", "Jester's Cap", 380, null, "Jingles, very quietly, when you're not looking.");
		hat("wizard", "Pointy Wizard Hat", 420, null, "The stars on it move about when nobody is watching.");
		hat("lamplighter", "Lamplighter's Cap", 450, null, "With a little lantern on top. Very much on theme.");
		hat("pumpkin", "Pumpkin Head", 300, Festival.SPOOKY, "Carved with a smile. Mostly a smile.");
		hat("snowcap", "Woolly Snow Cap", 300, Festival.WINTER, "Knitted for the Workshop, bobble included.");
		hat("partyhat", "Party Hat", 250, Festival.NEW_YEAR, "Every year deserves one, and so do you.");
		hat("zooears", "Zookeeper's Ears", 280, Festival.ZOO, "Round and fuzzy. The odd pets approve.");
	}

	private Hats() {
	}

	public static Hat get(String id) {
		return ALL.get(id);
	}

	public static boolean exists(String id) {
		return ALL.containsKey(id);
	}

	public static List<Hat> all() {
		return new ArrayList<>(ALL.values());
	}

	public static boolean owned(SaveGame save, String id) {
		return save.world.flags.contains("hat." + id);
	}

	/** What the stall has today: every year-round hat, the festival ones while theirs is on, and any already owned. */
	public static List<Hat> onSale(SaveGame save, long now, ZoneId zone) {
		List<Festival> on = Festival.active(now, zone);
		List<Hat> out = new ArrayList<>();
		for (Hat h : ALL.values()) {
			if (h.festival == null || on.contains(h.festival) || owned(save, h.id)) {
				out.add(h);
			}
		}
		return out;
	}
}
