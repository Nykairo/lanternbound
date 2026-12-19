package dev.softwarevault.lanternbound.game.content;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.softwarevault.lanternbound.game.skyblock.Election;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;

/**
 * Whoever SkyBlock elects, Lanternvale gets a stand-in: a local who cares about the same things
 * and climbs onto the podium by the town hall for the year. Each brings one perk down with them.
 */
public final class Mayors {
	public enum Perk {
		NONE,
		/** Fishing in SkyBlock counts double toward quests. */
		FISHING,
		/** Mining, commissions and goblins count double. */
		MINING,
		/** Farming, visitors and pests count double. */
		FARMING,
		/** Slayer bosses and combat count double. */
		SLAYER,
		/** Dungeon runs count double. */
		DUNGEONS,
		/** Elites and wanted beasts turn up twice as often on patrol; burrows count double. */
		BEASTS,
		/** Shops charge a fifth less. */
		SHOPS,
		/** A fair in Lanternvale all year, and a little gift every day. */
		FAIR,
		/** Prices doubled, but every echo brings half as much experience again. */
		DERPY,
		/** A pouch of glimmers slipped into your hand every day. */
		BRIBE,
		/** A tenth more glimmers from echoes and foes. */
		AURA,
		/** Echoes bring a little more experience. */
		STRANGER
	}

	/**
	 * @param npc   who stands on the podium for them
	 * @param title what Lanternvale calls the perk
	 * @param text  what it does, in a line
	 */
	public record Office(String id, Perk perk, String npc, String title, String text) {
	}

	private static final Map<String, Office> OFFICES = new LinkedHashMap<>();
	/** The perks Jerry hands around, six hours each, like his own Perkpocalypse up there. */
	private static final List<String> JERRY_ROUND = List.of("aatrox", "paul", "diana", "cole", "marina", "finnegan", "diaz", "foxy");
	public static final long JERRY_SHIFT = 6 * 3_600_000L;

	private static void office(String id, Perk perk, String npc, String title, String text) {
		OFFICES.put(id, new Office(id, perk, npc, title, text));
	}

	static {
		office("aatrox", Perk.SLAYER, "vask", "Slayer Season", "Slayer bosses and fights up there count double for quests.");
		office("cole", Perk.MINING, "hobb", "Mining Fiesta", "Mining, commissions and goblins count double for quests.");
		office("diana", Perk.BEASTS, "briar", "Beast Season", "Elites and wanted beasts turn up on patrol twice as often.");
		office("diaz", Perk.SHOPS, "ledger", "Shopping Spree", "Every shop in the isles charges a fifth less.");
		office("finnegan", Perk.FARMING, "gus", "Harvest Rush", "Farming, garden visitors and pests count double for quests.");
		office("foxy", Perk.FAIR, "twirl", "The Lantern Fair", "A fair in Lanternvale all year, and a gift every day.");
		office("marina", Perk.FISHING, "kelp", "Fishing Festival", "Fishing up there counts double for quests.");
		office("paul", Perk.DUNGEONS, "dunn", "Delver's Year", "Dungeon runs count double for quests.");
		office("derpy", Perk.DERPY, "bumble", "Quad Taxes", "Prices are doubled. Echoes bring half again as much experience.");
		office("jerry", Perk.NONE, "jem", "Perkpocalypse", "Somebody else's perk every six hours.");
		office("scorpius", Perk.BRIBE, "sting", "A Small Consideration", "A pouch of glimmers for you, every day. Don't mention it.");
		office("aura", Perk.AURA, "aurel", "Universal Income", "A tenth more glimmers from echoes and foes.");
		office("stranger", Perk.STRANGER, "newcomer", "Fresh Ideas", "Echoes bring a little more experience.");
	}

	private Mayors() {
	}

	public static Iterable<Office> all() {
		return OFFICES.values();
	}

	public static Office get(String id) {
		return OFFICES.get(id);
	}

	/** The office for a mayor, or the stranger's for a name the isles have never heard. */
	public static Office of(Election e) {
		if (e == null) {
			return null;
		}
		Office o = OFFICES.get(e.id());
		return o != null ? o : OFFICES.get("stranger");
	}

	/** The office whose perk is in effect: Jerry's moves around, everyone else's stays put. */
	public static Office acting(Election e, long now) {
		Office o = of(e);
		if (o == null || !o.id().equals("jerry")) {
			return o;
		}
		long shift = Math.floorDiv(now - e.termStart(), JERRY_SHIFT);
		return OFFICES.get(JERRY_ROUND.get((int) Math.floorMod(shift, JERRY_ROUND.size())));
	}

	/** When Jerry next hands his perk to somebody else. */
	public static long nextShift(Election e, long now) {
		long shift = Math.floorDiv(now - e.termStart(), JERRY_SHIFT);
		return e.termStart() + (shift + 1) * JERRY_SHIFT;
	}

	/** True when this event is the sort the perk counts twice. */
	public static boolean doubles(Perk perk, SbEvent e) {
		return switch (perk) {
			case FISHING -> skill(e, Skill.FISHING) || e instanceof SbEvent.SeaCreature || e instanceof SbEvent.TrophyFish;
			case MINING -> skill(e, Skill.MINING) || e instanceof SbEvent.Commission || e instanceof SbEvent.GoldenGoblin;
			case FARMING -> skill(e, Skill.FARMING) || e instanceof SbEvent.Visitor || e instanceof SbEvent.PestKill;
			case SLAYER -> skill(e, Skill.COMBAT) || e instanceof SbEvent.SlayerKill;
			case DUNGEONS -> e instanceof SbEvent.DungeonClear || e instanceof SbEvent.DungeonScore;
			case BEASTS -> e instanceof SbEvent.Burrow;
			default -> false;
		};
	}

	private static boolean skill(SbEvent e, Skill skill) {
		return e instanceof SbEvent.SkillXp x && x.skill() == skill;
	}

	/** What shops charge under this perk, out of the usual price. */
	public static int price(Perk perk, int price) {
		return switch (perk) {
			case SHOPS -> Math.max(1, Math.round(price * 0.8f));
			case DERPY -> price * 2;
			default -> price;
		};
	}

	/** Experience an echo brings under this perk. */
	public static long echoExp(Perk perk, long exp) {
		return switch (perk) {
			case DERPY -> Math.round(exp * 1.5);
			case STRANGER -> Math.round(exp * 1.05);
			default -> exp;
		};
	}

	/** Glimmers an echo or a foe brings under this perk. */
	public static long glimmers(Perk perk, long glimmers) {
		return perk == Perk.AURA ? Math.round(glimmers * 1.1) : glimmers;
	}
}
