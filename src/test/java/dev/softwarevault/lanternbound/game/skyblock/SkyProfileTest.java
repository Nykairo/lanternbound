package dev.softwarevault.lanternbound.game.skyblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.Skies;
import dev.softwarevault.lanternbound.game.skyblock.SkyGear.Item;
import dev.softwarevault.lanternbound.game.skyblock.SkyGear.Kind;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Trade;
import dev.softwarevault.lanternbound.game.util.Json;

/** What the game makes of somebody's levels and equipment. */
class SkyProfileTest {
	@Test
	void nobodyIsJudgedByGuesses() {
		SkyProfile p = new SkyProfile();
		assertEquals(-1, p.might());
		assertNull(p.standing());
		assertFalse(p.known());
		for (Trade t : Trade.values()) {
			assertEquals(-1, p.strength(t), t + " can't be known");
		}
		p.read(Skill.MINING, 40, false);
		p.read(Skill.FISHING, 12, false);
		assertFalse(p.known(), "two skills say too little");
		p.read(Skill.COMBAT, 30, false);
		assertTrue(p.known());
		SkyProfile q = new SkyProfile();
		q.set(Stat.SKYBLOCK, 150);
		assertEquals("Veteran", q.standing().label, "the SkyBlock level alone is enough for a start");
	}

	@Test
	void theFourPlayersOfTheTestsAreFarApart() {
		int[] m = {Skies.beginner().might(), Skies.early().might(), Skies.middle().might(), Skies.everything().might()};
		for (int i = 1; i < m.length; i++) {
			assertTrue(m[i] > m[i - 1] + 10, m[i - 1] + " and " + m[i]);
		}
		assertTrue(m[0] <= 5 && m[3] >= 95, m[0] + " to " + m[3]);
	}

	@Test
	void gettingBetterNeverMakesAnyoneWeaker() {
		for (Stat s : List.of(Stat.SKYBLOCK, Stat.CATACOMBS, Stat.MOUNTAIN, Stat.POWER, Stat.TOUGH)) {
			int top = switch (s) {
				case SKYBLOCK -> 500;
				case POWER -> 1900;
				case MOUNTAIN -> 10;
				case CATACOMBS -> 50;
				default -> 100;
			};
			rises(s.label, top, p -> v -> p.set(s, v));
		}
		for (Skill s : Skill.MAIN) {
			rises(s.label, s.cap, p -> v -> p.read(s, v, false));
		}
		for (Slayer s : Slayer.values()) {
			rises(s.label, s.maxLevel(), p -> v -> p.slayer(s, v));
		}
		rises("armour", 100, p -> v -> p.wears(Kind.FIGHT, new SkyGear.Best(v, "Armour")));
	}

	private static void rises(String what, int top, java.util.function.Function<SkyProfile, IntConsumer> change) {
		SkyProfile p = Skies.early();
		IntConsumer c = change.apply(p);
		int might = -1;
		int fight = -1;
		for (int v = 0; v <= top; v += Math.max(1, top / 40)) {
			c.accept(v);
			assertTrue(p.might() >= might, what + " " + v + " makes it " + p.might() + " after " + might);
			assertTrue(p.strength(Trade.FIGHT) >= fight, what + " " + v);
			might = p.might();
			fight = p.strength(Trade.FIGHT);
		}
	}

	@Test
	void limitsAreWhereSkyBlockPutsThem() {
		SkyProfile p = new SkyProfile();
		p.read(Skill.ENCHANTING, 59, false);
		assertEquals(1, p.room(Skill.ENCHANTING));
		p.read(Skill.ENCHANTING, 60, true);
		assertEquals(0, p.room(Skill.ENCHANTING));
		assertTrue(p.maxed(Skill.ENCHANTING));
		p.read(Skill.CARPENTRY, 50, false);
		assertTrue(p.maxed(Skill.CARPENTRY), "50 is the end of it, whether it says so or not");
		// taming stops at 50 until somebody raises it
		p.read(Skill.TAMING, 48, false);
		assertEquals(2, p.room(Skill.TAMING));
		p.top(Skill.TAMING);
		assertEquals(50, p.skill(Skill.TAMING));
		assertEquals(0, p.room(Skill.TAMING));
		p.read(Skill.TAMING, 50, false);
		assertFalse(p.maxed(Skill.TAMING), "raised");
		assertEquals(-1, p.room(Skill.HUNTING), "nobody knows");
		// XP alone says nothing about a raised limit
		p.learn(Skill.FARMING, 57);
		assertEquals(50, p.skill(Skill.FARMING));
		assertTrue(p.maxed(Skill.FARMING));
		p.read(Skill.FARMING, 53, false);
		p.learn(Skill.FARMING, 54);
		assertEquals(54, p.skill(Skill.FARMING));
	}

	@Test
	void xpAndLevelsFitTogether() {
		assertEquals(0, Skill.MINING.levelFor(49));
		assertEquals(1, Skill.MINING.levelFor(50));
		assertEquals(60, Skill.MINING.levelFor(1e12));
		assertEquals(57, Skill.FORAGING.levelFor(1e12));
		for (Skill s : Skill.MAIN) {
			for (int l = 1; l <= s.cap; l++) {
				assertEquals(l, s.levelFor(s.totalFor(l)), s + " " + l);
				assertEquals(l - 1, s.levelFor(s.totalFor(l) - 1), s + " just before " + l);
			}
		}
		assertEquals(55_172_425L, Skill.ALCHEMY.totalFor(50), "the number every wiki has for level 50");
		assertEquals(111_672_425L, Skill.MINING.totalFor(60), "and for level 60");
		assertEquals(6, Slayer.ZOMBIE.levelFor(20_000));
		assertEquals(7, Slayer.ZOMBIE.levelFor(100_000));
		assertEquals(9, Slayer.WOLF.levelFor(5_000_000));
		assertEquals(5, Slayer.VAMPIRE.levelFor(2_400));
	}

	@Test
	void everythingComesThroughTheFile() {
		SkyProfile p = Skies.middle();
		p.beat(Slayer.BLAZE, 3);
		p.went("RIFT");
		p.read(Skill.ALCHEMY, 50, true);
		SkyProfile q = SkyProfile.fromJson(Json.parseObject(Json.write(p.toJson())));
		assertEquals(Json.write(p.toJson()), Json.write(q.toJson()));
		assertEquals(p.might(), q.might());
		assertEquals(3, q.beaten(Slayer.BLAZE));
		assertTrue(q.beenTo("RIFT") && q.maxed(Skill.ALCHEMY));
		// something odd in the file is left out rather than believed
		SkyProfile odd = SkyProfile.fromJson(Json.parseObject("{\"skills\":{\"FARMING\":900,\"JUGGLING\":3},\"slayers\":{\"WOLF\":77},\"gear\":{\"FIGHT\":{\"score\":4000}}}"));
		assertEquals(60, odd.skill(Skill.FARMING));
		assertEquals(9, odd.slayer(Slayer.WOLF));
		assertEquals(100, odd.gear(Kind.FIGHT).score());
	}

	private static List<Item> suit(String set, String look, String rarity) {
		List<Item> out = new ArrayList<>();
		for (String piece : List.of("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS")) {
			out.add(new Item(set + "_" + piece, look + " " + piece.charAt(0) + piece.substring(1).toLowerCase(), rarity, piece, 0));
		}
		return out;
	}

	@Test
	void betterEquipmentIsWorthMore() {
		int before = -1;
		for (List<Item> set : List.of(suit("LEATHER", "Leather", "COMMON"), suit("LAPIS_ARMOR", "Lapis", "UNCOMMON"), suit("HARDENED_DIAMOND", "Hardened Diamond", "RARE"),
				suit("CRYSTAL", "Crystal", "EPIC"), suit("ADAPTIVE", "Adaptive", "EPIC"), suit("SUPERIOR_DRAGON", "Superior Dragon", "LEGENDARY"),
				suit("CRIMSON", "Crimson", "LEGENDARY"), suit("POWER_WITHER", "Necron's", "LEGENDARY"), suit("FIERY_TERROR", "Fiery Terror", "MYTHIC"), suit("INFERNAL_CRIMSON", "Infernal Crimson", "MYTHIC"))) {
			SkyGear.Best b = SkyGear.fight(set);
			assertTrue(b.score() > before, b.name() + ": " + b.score() + " after " + before);
			assertFalse(b.name().isEmpty());
			before = b.score();
		}
		List<Item> all = new ArrayList<>(suit("INFERNAL_CRIMSON", "Infernal Crimson", "MYTHIC"));
		all.add(new Item("HYPERION", "Heroic Hyperion \u272a\u272a\u272a\u272a\u272a", "MYTHIC", "DUNGEON SWORD", 5));
		SkyGear.Best best = SkyGear.fight(all);
		assertTrue(best.score() >= 95, "" + best.score());
		assertEquals("Heroic Hyperion", best.name(), "stars are left out of the name");
	}

	@Test
	void farmingClothesSayNothingAboutFighting() {
		List<Item> farmer = new ArrayList<>(suit("FERMENTO", "Fermento", "LEGENDARY"));
		farmer.add(new Item("THEORETICAL_HOE_WHEAT_3", "Euclid's Wheat Hoe", "LEGENDARY", "HOE", 0));
		assertEquals(SkyGear.Best.NONE, SkyGear.fight(farmer));
		assertTrue(SkyGear.tool(Kind.FARM, farmer).score() > 40);
		assertEquals(SkyGear.Best.NONE, SkyGear.tool(Kind.DIG, farmer));
		// and what somebody wore yesterday still counts today
		SkyProfile p = Skies.middle();
		int might = p.might();
		assertFalse(p.wears(Kind.FIGHT, SkyGear.fight(farmer)));
		assertEquals(might, p.might());
		assertEquals("Superior Dragon Armor", p.gear(Kind.FIGHT).name());
		assertTrue(SkyGear.tool(Kind.DIG, List.of(new Item("DIVAN_DRILL", "Divan's Drill", "MYTHIC", "DRILL", 0))).score()
				> SkyGear.tool(Kind.DIG, List.of(new Item("MITHRIL_DRILL_1", "Mithril Drill SX-R226", "RARE", "DRILL", 0))).score());
		assertTrue(SkyGear.tool(Kind.CHOP, List.of(new Item("TREECAPITATOR_AXE", "Treecapitator", "EPIC", "AXE", 0))).score() > 0);
	}

	@Test
	void healthAndDefenseAreWorthSomethingToo() {
		assertEquals(-1, SkyGear.tough(0, 0));
		int fresh = SkyGear.tough(100, 0);
		int mid = SkyGear.tough(900, 400);
		int top = SkyGear.tough(9_000, 1_800);
		assertTrue(fresh == 0 && mid > 20 && mid < 60 && top >= 80, fresh + ", " + mid + ", " + top);
	}

	@Test
	void theDungeoneeringMenuTellsTheCatacombsLevel() {
		SkyProfile[] me = {new SkyProfile()};
		SkyblockTracker t = new SkyblockTracker(e -> { }, name -> me[0]);
		List<SkyblockTracker.MenuItem> items = List.of(new SkyblockTracker.MenuItem("\u00a7cCatacombs XXXII", List.of("\u00a77Progress")),
				new SkyblockTracker.MenuItem("\u00a7aHealer XX", List.of()));
		t.onMenu("Dungeoneering", items);
		assertEquals(-1, me[0].stat(Stat.CATACOMBS), "not on SkyBlock, so it is somebody else's menu");
		t.onScoreboard("SKYBLOCK", List.of(" \u23e3 Village"), 0);
		t.onMenu("Dungeoneering", items);
		assertEquals(32, me[0].stat(Stat.CATACOMBS));
		assertTrue(SkyblockTracker.readsMenu("Your Skills"));
		assertFalse(SkyblockTracker.readsMenu("Large Chest"));
	}

	@Test
	void whatIsNewCanBeTold() {
		SkyProfile p = new SkyProfile();
		int v = p.version();
		assertTrue(p.read(Skill.MINING, 20, false));
		assertNotEquals(v, p.version());
		v = p.version();
		assertFalse(p.read(Skill.MINING, 20, false));
		assertFalse(p.set(Stat.POWER, -1));
		assertFalse(p.raise(Stat.FLOOR, -1));
		assertEquals(v, p.version(), "the same again is nothing new, so nothing is saved or fitted again");
	}
}
