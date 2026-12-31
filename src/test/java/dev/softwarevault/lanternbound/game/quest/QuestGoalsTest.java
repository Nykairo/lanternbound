package dev.softwarevault.lanternbound.game.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.content.QuestTable;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.Zones;

class QuestGoalsTest {
	private static final Quests QUESTS = QuestTable.build();

	private static QuestState take(QuestLog log, QuestDef def) {
		return log.accept(def, Sky.unknown(), 0);
	}

	private static QuestDef one(String id, Goal... goals) {
		QuestDef.Builder b = QuestDef.board(id, "lanternvale", Rank.EASY, id);
		for (Goal g : goals) {
			b.goal(g);
		}
		return b.build();
	}

	private static Quests with(QuestDef... defs) {
		Quests q = new Quests();
		for (QuestDef d : defs) {
			q.add(d);
		}
		return q;
	}

	@Test
	void everyGoalCountsTowardsThePercentage() {
		Goal[] goals = {Goal.hitsIn(Skill.FARMING, 800, "Farm"), Goal.hitsIn(Skill.MINING, 400, "Coal Mine"), Goal.hitsIn(Skill.FORAGING, 300, "Forest")};
		QuestDef def = one("t_market", goals);
		QuestState q = take(new QuestLog(), def);
		assertEquals(0, q.percent(def));
		q.progress[1] = 1;
		assertEquals(1, q.percent(def), "the first step shows");
		q.progress[1] = 130;
		assertEquals(10, q.percent(def), "a third of the way there on one goal of three");
		q.progress[0] = 5000;
		q.progress[1] = 400;
		q.progress[2] = 299;
		assertEquals(99, q.percent(def), "not done before it is done, however much there is of the rest");
		q.progress[2] = 300;
		assertEquals(100, q.percent(def));
		QuestDef.Builder b = QuestDef.board("t_either", "lanternvale", Rank.EASY, "Either").either();
		for (Goal g : goals) {
			b.goal(g);
		}
		QuestDef either = b.build();
		QuestState e = take(new QuestLog(), either);
		e.progress[0] = 80;
		e.progress[1] = 200;
		assertEquals(50, e.percent(either), "one of them is enough, so the best one counts");
	}

	@Test
	void zoneJobsOnlyCountInTheirZone() {
		QuestDef def = one("t_grave", Goal.hitsIn(Skill.COMBAT, 3, "Graveyard", "Tavern"));
		Quests quests = with(def);
		QuestLog log = new QuestLog();
		QuestState q = take(log, def);
		log.onEvent(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 5, 2, 10, "Coal Mine"), quests, 1);
		log.onEvent(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 5, 1, 10, ""), quests, 1);
		assertEquals(0, q.progress[0], 1e-9);
		log.onEvent(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 5, 2, 10, "Tavern"), quests, 1);
		List<QuestState> done = log.onEvent(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 5, 1, 10, "graveyard"), quests, 1);
		assertEquals(List.of(q), done);
		assertEquals("Defeat 3 creatures in the Graveyard", def.goals.get(0).describe(3), "the Tavern is part of the Graveyard");
		assertEquals("Mine 5 blocks in the Diamond Reserve or the Lapis Quarry",
				Goal.hitsIn(Skill.MINING, 5, "Diamond Reserve", "Lapis Quarry").describe(5));
		assertEquals("Mine 9 blocks in the mithril veins",
				Goal.hitsIn(Skill.MINING, 9, "Royal Mines", "Upper Mines").called("in the mithril veins").describe(9));
	}

	@Test
	void shortLinesLeaveOutTheSmallWords() {
		assertEquals("Defeat 400 creatures, Crimson Isle", Goal.hits(Skill.COMBAT, 400, Island.CRIMSON_ISLE).brief(400));
		assertEquals("Mine 5 blocks, Diamond Reserve or Lapis Quarry", Goal.hitsIn(Skill.MINING, 5, "Diamond Reserve", "Lapis Quarry").brief(5));
		assertEquals("8% of a Farming level", Goal.xp(Skill.FARMING, 0.08, 100).brief(5));
		assertEquals("20% of an Alchemy level", Goal.xp(Skill.ALCHEMY, 0.2, 100).brief(5));
		assertEquals("50% of a level, any skill", Goal.xp(null, 0.5, 100).brief(5));
		assertEquals("1.6 levels of any XP", Goal.xp(null, 1.6, 100).brief(5));
		assertEquals("3 Inferno Demonlords, tier III+", Goal.slayer("blaze", 3, 3).brief(3));
		assertEquals("1 Inferno Demonlord, tier IV", Goal.slayer("blaze", 4, 1).brief(1));
		assertEquals("Defeat 1 Inferno Demonlord (Tier IV)", Goal.slayer("blaze", 4, 1).describe(1), "there is none above it");
		assertEquals("Defeat Kuudra 2 times (Tier II or higher)", Goal.kuudra(2, 2).describe(2));
		assertEquals("Defeat Kuudra 2 times, tier II+", Goal.kuudra(2, 2).brief(2));
		assertEquals("Defeat Kuudra 1 time", Goal.kuudra(1, 1).brief(1));
		assertEquals("Clear 3 dungeon runs, floor 6+", Goal.dungeon(6, false, 3).brief(3));
		assertEquals("Clear 3 dungeon runs", Goal.dungeon(0, false, 3).brief(3));
		assertEquals("Clear 1 dungeon run, Master floor 2+", Goal.dungeon(2, true, 1).brief(1));
		assertEquals("2 dungeon runs, S rank, floor 5+", Goal.dungeonRank("S", 5, 2).brief(2));
		assertEquals("Catch 5 Diamond trophy fish", Goal.trophy(3, 5).describe(5));
	}

	@Test
	void settingFootSomewhereCountsOnce() {
		QuestDef def = one("t_tower", Goal.area("Wizard Tower"));
		Quests quests = with(def);
		QuestLog log = new QuestLog();
		QuestState q = take(log, def);
		log.onEvent(new SbEvent.AreaEnter(Island.HUB, "Village"), quests, 1);
		assertFalse(q.done);
		log.onEvent(new SbEvent.AreaEnter(Island.HUB, "Wizard Tower"), quests, 1);
		assertTrue(q.done);
		assertEquals("Set foot in the Wizard Tower", def.goals.get(0).describe(1));
	}

	@Test
	void exploringCountsEachPlaceOnceAndRemembersThemInTheSave() {
		QuestDef def = one("t_explore", Goal.explore(Island.PARK, 3));
		Quests quests = with(def);
		QuestLog log = new QuestLog();
		QuestState q = take(log, def);
		log.onEvent(new SbEvent.AreaEnter(Island.PARK, "Birch Park"), quests, 1);
		log.onEvent(new SbEvent.AreaEnter(Island.PARK, "Birch Park"), quests, 1);
		log.onEvent(new SbEvent.AreaEnter(Island.HUB, "Graveyard"), quests, 1);
		assertEquals(1, q.progress[0], 1e-9, "the same place twice, and a place elsewhere, count once in total");

		// through a save and back
		QuestLog loaded = QuestLog.fromJson(log.toJson());
		QuestState again = loaded.byId("t_explore");
		loaded.onEvent(new SbEvent.AreaEnter(Island.PARK, "Birch Park"), quests, 2);
		assertEquals(1, again.progress[0], 1e-9, "places found before a reload stay found");
		loaded.onEvent(new SbEvent.AreaEnter(Island.HUB, "Spruce Woods"), quests, 2);
		List<QuestState> done = loaded.onEvent(new SbEvent.AreaEnter(Island.PARK, "Dark Thicket"), quests, 2);
		assertEquals(1, done.size(), "a Park zone counts even while the tab list still says Hub");
		assertEquals("Find 3 different places in the Park", def.goals.get(0).describe(3));
	}

	@Test
	void wanderingCountsIslands() {
		QuestDef def = one("t_wander", Goal.wander(2));
		Quests quests = with(def);
		QuestLog log = new QuestLog();
		QuestState q = take(log, def);
		log.onEvent(new SbEvent.IslandEnter(Island.HUB), quests, 1);
		log.onEvent(new SbEvent.IslandEnter(Island.HUB), quests, 1);
		assertFalse(q.done);
		log.onEvent(new SbEvent.IslandEnter(Island.PARK), quests, 1);
		assertTrue(q.done);
	}

	@Test
	void levelUpsCountFromTwentyOn() {
		QuestDef def = one("t_level", Goal.levelUp(Skill.FARMING, 1));
		Quests quests = with(def);
		QuestLog log = new QuestLog();
		QuestState q = take(log, def);
		log.onEvent(new SbEvent.SkillLevelUp(Island.HUB, Skill.FARMING, 12), quests, 1);
		assertFalse(q.done, "a quick early level is not what the quest is about");
		log.onEvent(new SbEvent.SkillLevelUp(Island.HUB, Skill.FARMING, 20), quests, 1);
		assertTrue(q.done);
		assertEquals("Gain 1 Farming level (level 20+)", def.goals.get(0).describe(1));
	}

	@Test
	void aQuestThatGainedOrLostAGoalSinceItWasTakenStillWorks() {
		QuestDef two = one("t_changed", Goal.wander(2), Goal.levelUp(Skill.FARMING, 1));
		QuestDef single = one("t_changed", Goal.wander(2));
		for (QuestDef[] change : new QuestDef[][] {{single, two}, {two, single}}) {
			QuestLog log = new QuestLog();
			log.accept(change[0], Sky.unknown(), 0);
			Quests now = with(change[1]);
			log.mend(now, Sky.unknown());
			QuestState q = log.active.get(0);
			assertEquals(change[1].goals.size(), q.target.length);
			assertEquals(change[1].goals.size(), q.progress.length);
			assertEquals(change[1].goals.size(), q.partner.length);
			log.onEvent(new SbEvent.IslandEnter(Island.PARK), now, 1);
			log.onEvent(new SbEvent.IslandEnter(Island.HUB), now, 1);
			log.onEvent(new SbEvent.SkillLevelUp(Island.HUB, Skill.FARMING, 30), now, 1);
			assertTrue(q.done, change[0].goals.size() + " goals before, " + change[1].goals.size() + " now");
		}
	}

	@Test
	void unknownLevelsStillGiveAConcreteAsk() {
		Goal g = Goal.xp(Skill.ALCHEMY, 0.08, 1500);
		assertEquals("Earn 8% of your next Alchemy level", g.describe(-1));
		assertEquals("Earn 2.5% of your next Farming level in your Garden",
				Goal.xp(Skill.FARMING, 0.025, 800, Island.GARDEN).describe(-1));
		for (QuestDef d : QUESTS.all()) {
			for (Goal goal : d.goals) {
				// (what somebody asks for down here is written out by hand, so there the word is fine)
				assertFalse(goal.kind != Goal.Kind.DEED && goal.describe(-1).contains("some"), d.id + " still says \"some\"");
			}
		}
	}

	@Test
	void boardsAreVariedAndChangeFromDayToDay() {
		int boards = 0;
		int sameSort = 0;
		int repeats = 0;
		int shown = 0;
		for (String region : List.of("lanternvale", "haybarrow", "whisperwood", "anvilheart", "cinder", "silkthorn")) {
			QuestLog log = new QuestLog();
			List<String> yesterday = List.of();
			for (long day = 100; day < 220; day++) {
				List<String> offers = List.copyOf(log.offers(region, day, 42L, QUESTS, Set.of(), Sky.unknown()));
				assertEquals(new QuestLog().offers(region, day, 42L, QUESTS, Set.of(), Sky.unknown()),
						new QuestLog().offers(region, day, 42L, QUESTS, Set.of(), Sky.unknown()), "a first look at a board is the same for everyone");
				Set<String> sorts = new HashSet<>();
				boolean dup = false;
				for (String id : offers) {
					dup |= !sorts.add(QUESTS.get(id).sort());
				}
				sameSort += dup ? 1 : 0;
				for (String id : offers) {
					repeats += yesterday.contains(id) ? 1 : 0;
				}
				shown += offers.size();
				boards++;
				yesterday = offers;
			}
		}
		assertTrue(sameSort < boards / 10, sameSort + " of " + boards + " boards pinned up two notices of the same sort");
		assertTrue(repeats < shown / 8, repeats + " of " + shown + " notices were already up the day before");
	}

	@Test
	void theSharedCoopBoardDependsOnlyOnTheDay() {
		QuestLog mine = new QuestLog();
		QuestLog theirs = new QuestLog();
		for (long day = 300; day < 320; day++) {
			// one partner looks every day, the other only now and then
			List<String> a = List.copyOf(mine.offers(QuestLog.COOP_BOARD, day, 7L, QUESTS, Set.of(), Sky.unknown()));
			if (day % 5 == 0) {
				assertEquals(a, theirs.offers(QuestLog.COOP_BOARD, day, 7L, QUESTS, Set.of(), dev.softwarevault.lanternbound.game.Skies.of(dev.softwarevault.lanternbound.game.Skies.everything())));
			}
		}
	}

	@Test
	void everyRegionHasPlentyToChooseFrom() {
		Map<String, Integer> perRegion = new HashMap<>();
		for (QuestDef d : QUESTS.all()) {
			if (d.type == QuestDef.Type.BOARD) {
				perRegion.merge(d.region, 1, Integer::sum);
			}
		}
		perRegion.forEach((region, n) -> assertTrue(n >= 7, region + " has only " + n + " notices"));
		assertTrue(Zones.known("Graveyard"));
	}
}
