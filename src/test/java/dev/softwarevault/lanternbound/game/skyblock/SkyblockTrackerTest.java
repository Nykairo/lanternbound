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
