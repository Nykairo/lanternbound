package dev.softwarevault.lanternbound.game.skyblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SkyblockTrackerTest {
	private final List<SbEvent> events = new ArrayList<>();
	private SkyblockTracker tracker;

	@BeforeEach
	void setUp() {
		events.clear();
		tracker = new SkyblockTracker(events::add);
		tracker.onScoreboard("§e§lSKYBLOCK", List.of("§7  §bGraveyard", "Purse: 1,234"), 0);
		tracker.onTabList(List.of("§b§lArea: §7Hub", " Profile: Mango"));
		events.clear();
	}

	@Test
	void detectsSkyblockAndIsland() {
		assertTrue(tracker.onSkyblock());
		assertEquals(Island.HUB, tracker.island());
		assertEquals("Graveyard", tracker.area());
		assertEquals("Mango", tracker.profile());
	}

	@Test
	void actionBarSkillGainCountsOnceDespiteRepeats() {
		String bar = " 1,240/1,240     §3+5 Combat (1,250/5,000)      300/300";
		tracker.onActionBar(bar, 1000);
		tracker.onActionBar(bar, 1500);
		tracker.onActionBar(bar, 2500);
		assertEquals(1, events.size());
		SbEvent.SkillXp xp = (SbEvent.SkillXp) events.get(0);
		assertEquals(Skill.COMBAT, xp.skill());
		assertEquals(5.0, xp.amount(), 1e-9);
		assertEquals(10, xp.level(), "5,000 needed means level 10");
		assertEquals(Island.HUB, xp.island());
	}

	@Test
	void mergedGainsAreSplitIntoKills() {
		tracker.onActionBar("+5 Combat (1,250/5,000)", 1000);
		// three kills landed before the next update
		tracker.onActionBar("+5 Combat (1,265/5,000)", 1300);
		assertEquals(2, events.size());
		SbEvent.SkillXp second = (SbEvent.SkillXp) events.get(1);
		assertEquals(3, second.count());
		assertEquals(15.0, second.amount(), 1e-9);
	}

	@Test
	void sameLineAfterTimeoutIsANewGain() {
		tracker.onActionBar("+5 Combat (1,250/5,000)", 1000);
		tracker.onActionBar("+5 Combat (1,250/5,000)", 9000);
		assertEquals(2, events.size());
	}

	@Test
	void percentAndAbbreviatedForms() {
		tracker.onActionBar("+1.1 Mining (48.39%)", 1000);
		tracker.onActionBar("+207.2 Farming (5,183,244/1.2M)", 1000);
		tracker.onActionBar("+30 Foraging (24,000/300k)", 1000);
		assertEquals(3, events.size());
		assertEquals(29, tracker.level(Skill.FARMING));
		assertEquals(20, tracker.level(Skill.FORAGING));
		assertEquals(-1, tracker.level(Skill.MINING));
	}

	@Test
	void maxedSkillShowsZeroNeeded() {
		tracker.onActionBar("+207.2 Hunting (5,183,244/0)", 1000);
		assertEquals(Skill.HUNTING.cap, tracker.level(Skill.HUNTING));
	}

	@Test
	void playerChatCannotFakeEvents() {
		tracker.onChat("[MVP+] Someone: SOUL! You found a Fairy Soul!", 0);
		tracker.onChat("Party > [VIP] Bob: RARE DROP! Dirt", 0);
		tracker.onChat("From [MVP+] Eve: NICE! SLAYER BOSS SLAIN!", 0);
		assertEquals(0, events.size());
	}

	@Test
	void slayerBossCanBeReadFromChatAlone() {
		tracker.onChat("SLAYER BOSS! The Revenant Horror I spawned!", 1000);
		tracker.onChat("Your Slayer Kill gave you 40 HP healing for 7 seconds!", 1900);
		tracker.onChat("  NICE! SLAYER BOSS SLAIN!", 2000);
		tracker.onChat("   \u00BB Talk to Maddox to claim your Zombie Slayer XP!", 2100);
		assertEquals(1, events.size());
		SbEvent.SlayerKill kill = (SbEvent.SlayerKill) events.get(0);
		assertEquals("Revenant Horror", kill.boss());
		assertEquals(1, kill.tier());
	}

	@Test
	void slayerKillUsesScoreboardTierAndDedupes() {
		tracker.onScoreboard("SKYBLOCK", List.of("Slayer Quest", "Revenant Horror IV", "Slay the boss!"), 1000);
		tracker.onChat("  NICE! SLAYER BOSS SLAIN!", 2000);
		tracker.onChat("  SLAYER QUEST COMPLETE!", 2500);
		assertEquals(1, events.size());
		SbEvent.SlayerKill kill = (SbEvent.SlayerKill) events.get(0);
		assertEquals("Revenant Horror", kill.boss());
		assertEquals(4, kill.tier());
	}

	@Test
	void dungeonRunWithFloorAndScore() {
		tracker.onTabList(List.of("Dungeon: Catacombs"));
		tracker.onScoreboard("SKYBLOCK", List.of(" ⏣ The Catacombs (F5)"), 1000);
		tracker.onScoreboard("SKYBLOCK", List.of("The Catacombs (F5)", "Cleared: 100%"), 1000);
		events.clear();
		tracker.onChat("                      Team Score: 305 (S+)", 2000);
		tracker.onChat("               ☠ Defeated Livid in 04m 12s", 2001);
		assertEquals(2, events.size());
		SbEvent.DungeonScore score = (SbEvent.DungeonScore) events.get(0);
		assertEquals("S+", score.rank());
		assertEquals("F5", score.floor());
		SbEvent.DungeonClear clear = (SbEvent.DungeonClear) events.get(1);
		assertEquals("F5", clear.floor());
	}

	@Test
	void manyChatEvents() {
		tracker.onChat("CITRINE GEMSTONE COLLECTOR Commission Complete! Visit the King to claim your rewards!", 0);
		tracker.onChat("OFFER ACCEPTED with Jacob (LEGENDARY)", 0);
		tracker.onChat(" TROPHY FISH! You caught a Blobfish BRONZE!", 0);
		tracker.onChat("You have angered a legendary creature... Lord Jawbus has arrived.", 0);
		tracker.onChat("CRAZY RARE DROP! (Warden Heart) (+150% ✯ Magic Find)", 0);
		tracker.onChat("SOUL! You found a Fairy Soul!", 0);
		tracker.onChat("                  SUPERIOR DRAGON DOWN!", 0);
		tracker.onChat("You received 6x Enchanted Cocoa Beans for killing a Moth!", 0);
		tracker.onChat("  SKILL LEVEL UP Farming XXIV➜XXV", 0);
		tracker.onChat("A Golden Goblin has spawned!", 0);
		assertEquals(10, events.size());
		assertTrue(events.get(0) instanceof SbEvent.Commission c && c.name().equals("CITRINE GEMSTONE COLLECTOR"));
		assertTrue(events.get(1) instanceof SbEvent.Visitor v && v.rarity().equals("LEGENDARY"));
		assertTrue(events.get(2) instanceof SbEvent.TrophyFish t && t.tier().equals("BRONZE") && t.name().equals("Blobfish"));
		assertTrue(events.get(3) instanceof SbEvent.SeaCreature s && s.rarity() == SbEvent.Rarity.MYTHIC);
		assertTrue(events.get(4) instanceof SbEvent.RareDrop r && r.tier() == 3);
		assertTrue(events.get(5) instanceof SbEvent.SoulFound s && !s.enigma());
		assertTrue(events.get(6) instanceof SbEvent.DragonKill d && d.dragon().equals("SUPERIOR"));
		assertTrue(events.get(7) instanceof SbEvent.PestKill p && p.pest().equals("Moth"));
		assertTrue(events.get(8) instanceof SbEvent.SkillLevelUp l && l.level() == 25);
		assertTrue(events.get(9) instanceof SbEvent.GoldenGoblin);
		assertEquals(25, tracker.level(Skill.FARMING));
	}

	@Test
	void puddleJumperMessageWithLongDash() {
		tracker.onChat("A Puddle Jumper is preparing for liftoff\u2014cast your rod into it and hold on tight!", 0);
		assertEquals(1, events.size());
		assertTrue(SeaCreatures.size() > 80);
	}

	@Test
	void islandChangeEmitsEnterAndLeavingSkyblockStops() {
		tracker.onTabList(List.of("Area: Dwarven Mines"));
		assertTrue(events.get(0) instanceof SbEvent.IslandEnter e && e.island() == Island.DWARVEN_MINES);
		tracker.onScoreboard("HYPIXEL", List.of(), 0);
		events.clear();
		tracker.onActionBar("+5 Combat (1,250/5,000)", 1000);
		tracker.onChat("SOUL! You found a Fairy Soul!", 0);
		assertEquals(0, events.size());
	}

	// --- pets, falls and coins ------------------------------------------------------------------

	private List<String> pets() {
		List<String> out = new ArrayList<>();
		for (SbEvent e : events) {
			if (e instanceof SbEvent.PetOut p) {
				out.add(p.name());
			}
		}
		return out;
	}

	@Test
	void petsComeAndGo() {
		tracker.onChat("\u00a7aYou summoned your \u00a76Golden Dragon\u00a7a!", 0);
		tracker.onChat("\u00a7aYou summoned your \u00a76Golden Dragon\u00a7a!", 10);
		tracker.onChat("\u00a7cAutopet \u00a7eequipped your \u00a77[Lvl 100] \u00a76Black Cat\u00a7d \u2726\u00a7e! \u00a7a\u00a7lVIEW RULE", 20);
		tracker.onChat("\u00a7aYou despawned your \u00a76Black Cat\u00a7d \u2726\u00a7a!", 30);
		assertEquals(List.of("Golden Dragon", "Black Cat", ""), pets(), "each change once, stars and colours gone");
		// players can't make one up
		tracker.onChat("[MVP+] Someone: You summoned your Bee!", 40);
		tracker.onChat("Party > Bob: Autopet equipped your [Lvl 1] Bee! VIEW RULE", 50);
		assertEquals(3, events.size());
	}

	@Test
	void theTabListKnowsThePetToo() {
		tracker.onTabList(List.of("Area: Hub", "Pet:", " \u00a77[Lvl 87] \u00a75Baby Yeti", " 1.2M/3.4M XP (12.3%)"));
		tracker.onTabList(List.of("Area: Hub", "Pet:", " \u00a77[Lvl 88] \u00a75Baby Yeti", " MAX LEVEL"));
		assertEquals(List.of("Baby Yeti"), pets(), "a level up is still the same pet");
		// the widget is off, or says nothing: no news, so nothing changes
		tracker.onTabList(List.of("Area: Hub"));
		tracker.onTabList(List.of("Area: Hub", "Pet:", " No pet selected"));
		assertEquals(List.of("Baby Yeti"), pets());
		// other lines with a level in them are not pets
		tracker.onTabList(List.of("Area: Hub", " [Lvl 100] Somebody"));
		assertEquals(List.of("Baby Yeti"), pets());
	}

	@Test
	void onlyYourOwnFallsCount() {
		tracker.onChat("\u00a7c \u2620 \u00a7r\u00a77You were killed by \u00a7cZombie Villager\u00a77.", 0);
		tracker.onChat(" \u2620 You fell into the void.", 1000);
		tracker.onChat(" \u2620 Bob was killed by Zombie Villager.", 2000);
		tracker.onChat(" \u2620 Bob fell into the void.", 3000);
		tracker.onChat("[VIP] Bob: \u2620 You fell into the void.", 4000);
		assertEquals(2, events.size());
		assertTrue(events.get(0) instanceof SbEvent.Death d && d.cause().equals("were killed by Zombie Villager.") && d.island() == Island.HUB);
		assertTrue(events.get(1) instanceof SbEvent.Death d && d.cause().equals("fell into the void."));
	}

	private List<Long> coins() {
		List<Long> out = new ArrayList<>();
		for (SbEvent e : events) {
			if (e instanceof SbEvent.Coins c) {
				out.add(c.total());
			}
		}
		return out;
	}

	@Test
	void purseAndBankAddUp() {
		tracker.onTabList(List.of("Area: Hub", " Profile: Mango", " Bank: 12.5M"));
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 1,000,000"), 100_000);
		assertEquals(List.of(13_500_000L), coins());
		// a coin here and there is not news, half a minute later it is
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 1,000,005 (+5)"), 101_000);
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 1,000,009"), 110_000);
		assertEquals(1, coins().size());
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 1,000,020"), 140_000);
		assertEquals(List.of(13_500_020L), coins().subList(1, 2));
		// a new digit is told at once, that is when a statue goes up
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 90,000,000"), 141_000);
		assertEquals(List.of(102_500_000L), coins().subList(2, 3));
		// the piggy bank reads the same, and a co-op has two accounts
		tracker.onTabList(List.of("Area: Hub", " Profile: Mango", " Bank: 12.5M / 300k"));
		tracker.onScoreboard("SKYBLOCK", List.of("Piggy: 20,000"), 200_000);
		assertEquals(List.of(12_820_000L), coins().subList(3, 4));
	}

	@Test
	void anotherProfileHasAnotherPurse() {
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 5,000,000"), 100_000);
		tracker.onChat("You summoned your Bee!", 100_000);
		events.clear();
		tracker.onTabList(List.of("Area: Hub", " Profile: Coconut"));
		tracker.onScoreboard("SKYBLOCK", List.of("Purse: 300"), 101_000);
		assertEquals(List.of(300L), coins(), "told at once, and nothing carried over");
		tracker.onChat("You summoned your Bee!", 101_000);
		assertEquals(List.of("Bee"), pets(), "asked afresh");
	}

	@Test
	void islandNames() {
		assertEquals(Island.GALATEA, Island.fromAreaName("Moonglade Marsh"));
		assertEquals(Island.KUUDRA, Island.fromAreaName("Kuudra's Hollow"));
		assertEquals(Island.SAFARI, Island.fromAreaName("Critter Safari"));
		assertEquals(Island.GARDEN, Island.fromAreaName("Garden Guest"));
		assertEquals(Island.MINESHAFT, Island.fromAreaName("Mineshaft"));
		assertEquals(Island.UNKNOWN, Island.fromAreaName("Totally New Island"));
	}

	@Test
	void romanNumerals() {
		assertEquals(24, SkyblockTracker.roman("XXIV"));
		assertEquals(49, SkyblockTracker.roman("XLIX"));
		assertEquals(60, SkyblockTracker.roman("LX"));
	}
}
