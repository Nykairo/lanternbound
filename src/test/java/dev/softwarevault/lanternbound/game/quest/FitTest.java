package dev.softwarevault.lanternbound.game.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.Skies;
import dev.softwarevault.lanternbound.game.content.QuestTable;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;
import dev.softwarevault.lanternbound.game.skyblock.Skill;

/** Quests suit whoever takes them: nothing impossible, as much of it for everyone, and harder for those who are further along. */
class FitTest {
	private static final Quests QUESTS = QuestTable.build();

	private static Map<String, SkyProfile> players() {
		Map<String, SkyProfile> m = new LinkedHashMap<>();
		m.put("nobody knows", new SkyProfile());
		m.put("beginner", Skies.beginner());
		m.put("early", Skies.early());
		m.put("middle", Skies.middle());
		m.put("everything", Skies.everything());
		// one skill at its limit and the rest far from it, and the other way round
		for (Skill s : Skill.MAIN) {
			SkyProfile one = Skies.middle();
			one.read(s, s.cap, true);
			m.put(s.label + " maxed", one);
			SkyProfile all = Skies.everything();
			all.read(s, 20, false);
			m.put("all but " + s.label, all);
		}
		return m;
	}

	@Test
	void nobodyIsEverAskedForSomethingImpossible() {
		List<String> bad = new ArrayList<>();
		players().forEach((who, p) -> {
			Sky sky = Skies.of(p);
			for (QuestDef d : QUESTS.all()) {
				List<Goal> goals = Fit.goals(d, sky);
				assertEquals(d.goals.size(), goals.size());
				for (Goal g : goals) {
					if (!Fit.doable(g, sky) && d.type != QuestDef.Type.COOP) {
						bad.add(who + ", " + d.id + ": " + g.describe(g.amount));
					}
				}
			}
		});
		assertTrue(bad.isEmpty(), bad.size() + " impossible: " + bad.stream().limit(12).toList());
	}

	@Test
	void whoeverHasMaxedASkillIsNeverAskedToLevelIt() {
		for (Skill s : Skill.MAIN) {
			SkyProfile p = Skies.middle();
			p.read(s, s.cap, true);
			Sky sky = Skies.of(p);
			for (QuestDef d : QUESTS.all()) {
				for (Goal g : Fit.goals(d, sky)) {
					assertFalse(g.kind == Goal.Kind.LEVEL_UP && g.skill == s, d.id + " asks for another " + s.label + " level");
					assertFalse(g.kind == Goal.Kind.SKILL_XP && g.skill == s && g.scaled(), d.id + " asks for a share of a " + s.label + " level there isn't");
				}
			}
		}
		SkyProfile p = Skies.middle();
		p.read(Skill.ENCHANTING, 60, true);
		Goal other = Fit.goals(QUESTS.get("sb_longbook"), Skies.of(p)).get(0);
		assertEquals("Gain 1 Alchemy level", other.describe(1), "the nearest skill takes its place, with just as much of it");
	}

	@Test
	void twoLevelsBelowTheTopThereAreNoFiveLevelsLeft() {
		SkyProfile p = Skies.middle();
		p.read(Skill.MINING, 58, false);
		Sky sky = Skies.of(p);
		assertEquals("Gain 2 Mining levels", Fit.goal(Goal.levelUp(Skill.MINING, 2), Rank.BRUTAL, sky).describe(2));
		assertEquals(null, Fit.goal(Goal.levelUp(Skill.MINING, 5), Rank.IMPOSSIBLE, sky));
		// farming ends at 50 until SkyBlock raises the limit
		p.read(Skill.FARMING, 50, true);
		assertEquals(0, p.room(Skill.FARMING));
		assertEquals(null, Fit.goal(Goal.levelUp(Skill.FARMING, 1), Rank.BRUTAL, sky));
		p.read(Skill.FARMING, 50, false);
		assertEquals(1, p.room(Skill.FARMING), "raised, but nobody says how far");
	}

	@Test
	void theAmountsAreTheSameForEveryone() {
		players().forEach((who, p) -> {
			Sky sky = Skies.of(p);
			for (QuestDef d : QUESTS.all()) {
				List<Goal> goals = Fit.goals(d, sky);
				for (int i = 0; i < goals.size(); i++) {
					Goal was = d.goals.get(i);
					Goal is = goals.get(i);
					if (!Fit.swapped(was, is)) {
						assertEquals(was.amount, is.amount, 1e-9, who + ", " + d.id + " asks for more or less of it");
						assertTrue(is.scale == was.scale || is.scale == 0, who + ", " + d.id + " asks for another share of a level");
					}
				}
			}
		});
	}

	@Test
	void theFurtherSomebodyIsTheHarderItGets() {
		List<SkyProfile> order = List.of(Skies.beginner(), Skies.early(), Skies.middle(), Skies.everything());
		float[] sum = new float[order.size()];
		int n = 0;
		for (QuestDef d : QUESTS.all()) {
			for (Goal g : d.goals) {
				if (g.kind == Goal.Kind.DEED) {
					continue;
				}
				int before = -1;
				for (int i = 0; i < order.size(); i++) {
					Goal f = Fit.goal(g, d.rank, Skies.of(order.get(i)));
					if (f == null) {
						continue;
					}
					int hard = Hardness.of(f);
					assertTrue(hard >= before, d.id + " gets easier for a stronger player: " + f.describe(f.amount));
					before = hard;
				}
			}
			if (d.id.equals("lv_graves") || d.id.equals("os_floors") || d.id.equals("lv_watch")) {
				n++;
				for (int i = 0; i < order.size(); i++) {
					sum[i] += Hardness.of(Fit.goals(d, Skies.of(order.get(i))).get(0));
				}
			}
		}
		assertEquals(3, n);
		assertTrue(sum[0] < sum[2] && sum[2] < sum[3], "the same three notices grow with the player");
		assertEquals("Defeat 2 Revenant Horrors", graves(Skies.beginner()));
		assertEquals("Defeat 2 Revenant Horrors (Tier IV or higher)", graves(Skies.middle()));
		assertEquals("Defeat 2 Revenant Horrors (Tier V)", graves(Skies.everything()));
	}

	private static String graves(SkyProfile p) {
		Goal g = Fit.goals(QUESTS.get("lv_graves"), Skies.of(p)).get(0);
		return g.describe(g.amount);
	}

	@Test
	void harderRanksAskForMoreOfTheSamePlayer() {
		Sky sky = Skies.of(Skies.middle());
		int easy = Hardness.of(Fit.goal(Goal.slayer("zombie", 1, 2), Rank.EASY, sky));
		int hard = Hardness.of(Fit.goal(Goal.slayer("zombie", 1, 2), Rank.HARD, sky));
		assertTrue(easy < hard, easy + " / " + hard);
		Sky bold = new Sky(Skies.middle(), true, -1, 1);
		Sky gentle = new Sky(Skies.middle(), true, -1, -1);
		Goal floors = Goal.dungeon(3, false, 3);
		assertTrue(Hardness.of(Fit.goal(floors, Rank.MEDIUM, gentle)) < Hardness.of(Fit.goal(floors, Rank.MEDIUM, bold)), "the setting makes them gentler or bolder");
	}

	@Test
	void whenNothingIsKnownQuestsStayAsTheyWereWritten() {
		for (QuestDef d : QUESTS.all()) {
			List<Goal> goals = Fit.goals(d, Sky.unknown());
			for (int i = 0; i < goals.size(); i++) {
				assertTrue(goals.get(i).same(d.goals.get(i)), d.id);
			}
			assertFalse(Words.text(d, goals).replace("{hero}", "").contains("{"), d.id + " has a gap nobody fills: " + Words.text(d, goals));
		}
	}

	@Test
	void theWordsOfAQuestFollowItsGoals() {
		players().forEach((who, p) -> {
			Sky sky = Skies.of(p);
			for (QuestDef d : QUESTS.all()) {
				String text = Words.text(d, Fit.goals(d, sky)).replace("{hero}", "");
				assertFalse(text.contains("{") || text.contains("}"), who + ", " + d.id + ": " + text);
				assertFalse(text.contains("null"), who + ", " + d.id + ": " + text);
			}
		});
		assertTrue(Words.text(QUESTS.get("lv_slayer"), Fit.goals(QUESTS.get("lv_slayer"), Skies.of(Skies.everything()))).contains("tier V, no complaining"));
		assertEquals(QUESTS.get("st_flame").text, Words.text(QUESTS.get("st_flame"), Fit.goals(QUESTS.get("st_flame"), Skies.of(Skies.beginner()))), "the story keeps its own words");
	}

	@Test
	void boardsNeverHangEmptyAndNeverAskForTooMuch() {
		players().forEach((who, p) -> {
			Sky sky = new Sky(p, false, 0, 0);
			for (var r : Regions.all()) {
				if (QUESTS.boardQuests(r.id()).isEmpty()) {
					continue;
				}
				QuestLog log = new QuestLog();
				for (long day = 10; day < 40; day++) {
					List<String> offers = log.offers(r.id(), day, 9L, QUESTS, Set.of(), sky);
					assertEquals(Math.min(4, QUESTS.boardQuests(r.id()).size()), offers.size(), who + " in " + r.id());
					int fine = 0;
					int open = 0;
					for (String id : offers) {
						fine += Fit.suits(QUESTS.get(id), sky) > 0 ? 1 : 0;
					}
					for (QuestDef d : QUESTS.boardQuests(r.id())) {
						open += Fit.suits(d, sky) > 0 ? 1 : 0;
					}
					assertTrue(fine >= Math.min(4, open) || open < 4, who + " in " + r.id() + ": " + offers);
				}
			}
		});
	}

	@Test
	void winterAndDianaAreOnlyAskedForWhenTheyAreThere() {
		SkyProfile p = Skies.middle();
		assertEquals(0f, Fit.suits(QUESTS.get("fb_yeti"), new Sky(p, false, -1, 0)), 0);
		assertTrue(Fit.suits(QUESTS.get("fb_yeti"), new Sky(p, true, -1, 0)) > 0);
		assertTrue(Fit.suits(QUESTS.get("fb_cold"), new Sky(p, false, -1, 0)) > 0, "there is something to do out of season");
		assertEquals(0f, Fit.suits(QUESTS.get("lv_burrows"), new Sky(p, true, 0, 0)), 0);
		assertTrue(Fit.suits(QUESTS.get("lv_burrows"), new Sky(p, true, 1, 0)) > 0);
	}

	private static Quests with(QuestDef... defs) {
		Quests q = new Quests();
		for (QuestDef d : defs) {
			q.add(d);
		}
		return q;
	}

	@Test
	void aQuestThatBecomesImpossibleOnTheWayIsTraded() {
		QuestDef d = QuestDef.board("t_five", "lanternvale", Rank.IMPOSSIBLE, "Five levels").goal(Goal.levelUp(Skill.FARMING, 5)).build();
		Quests quests = with(d);
		SkyProfile p = Skies.middle();
		p.read(Skill.FARMING, 47, false);
		p.read(Skill.FARMING, 45, false);
		QuestLog log = new QuestLog();
		QuestState q = log.accept(d, Skies.of(p), 0);
		assertEquals(Skill.FARMING, q.goals(d).get(0).skill);
		for (int level = 46; level <= 48; level++) {
			p.read(Skill.FARMING, level, false);
			log.onEvent(new SbEvent.SkillLevelUp(Island.GARDEN, Skill.FARMING, level), quests, 1);
			assertTrue(log.mend(quests, Skies.of(p)).isEmpty(), "there is still room for the rest");
		}
		assertEquals(3, q.progress[0], 1e-9);
		// it turns out there is a limit at 48
		p.read(Skill.FARMING, 48, true);
		assertEquals(List.of(q), log.mend(quests, Skies.of(p)));
		assertNotEquals(Skill.FARMING, q.goals(d).get(0).skill);
		assertEquals(Goal.Kind.LEVEL_UP, q.goals(d).get(0).kind);
		assertEquals(3, q.progress[0], 1e-9, "three of five levels are still three of five levels");
		assertTrue(log.mend(quests, Skies.of(p)).isEmpty(), "once is enough");
	}

	@Test
	void questsFromBeforeAreFittedOnceTheLevelsAreKnown() {
		QuestDef d = QUESTS.get("lv_slayer");
		QuestLog old = new QuestLog();
		QuestState q = old.accept(d, Sky.unknown(), 0);
		Map<String, Object> json = old.toJson();
		// a save from 1.4 has no goals of its own in it
		@SuppressWarnings("unchecked")
		Map<String, Object> one = (Map<String, Object>) ((List<Object>) json.get("active")).get(0);
		one.remove("goals");
		QuestLog log = QuestLog.fromJson(json);
		q = log.byId("lv_slayer");
		assertTrue(log.mend(QUESTS, Sky.unknown()).isEmpty());
		assertEquals(3, q.goals(d).get(0).min, "as it was written, while nobody knows better");
		log.mend(QUESTS, Skies.of(Skies.everything()));
		assertEquals(5, q.goals(d).get(0).min);
		assertEquals(3, q.target[0], 1e-9);
	}

	@Test
	void fittedGoalsComeThroughASave() {
		for (SkyProfile p : List.of(Skies.beginner(), Skies.middle(), Skies.everything())) {
			for (QuestDef d : QUESTS.all()) {
				QuestLog log = new QuestLog();
				QuestState q = log.accept(d, Skies.of(p), 0);
				QuestState again = QuestLog.fromJson(log.toJson()).byId(d.id);
				List<Goal> a = q.goals(d);
				List<Goal> b = again.goals(d);
				for (int i = 0; i < a.size(); i++) {
					assertTrue(a.get(i).same(b.get(i)), d.id + ": " + a.get(i).describe(1) + " / " + b.get(i).describe(1));
					assertEquals(q.target[i], again.target[i], 1e-9);
				}
			}
		}
	}

	@Test
	void aJobCanBeTradedByHandAndComesOutJustAsHard() {
		QuestDef d = QUESTS.get("lv_souls");
		SkyProfile p = Skies.early();
		QuestLog log = new QuestLog();
		QuestState q = log.accept(d, Skies.of(p), 0);
		assertEquals(Goal.Kind.SOUL, q.goals(d).get(0).kind);
		Set<String> seen = new java.util.HashSet<>();
		for (int i = 0; i < 6; i++) {
			assertTrue(log.trade(q, d, Skies.of(p)));
			Goal g = q.goals(d).get(0);
			assertNotEquals(Goal.Kind.SOUL, g.kind);
			assertTrue(Fit.doable(g, Skies.of(p)));
			assertEquals(0, q.progress[0], 1e-9);
			assertEquals(g.amount, q.target[0], 1e-9);
			seen.add(g.describe(g.amount));
		}
		assertTrue(seen.size() >= 3, "a different one each time: " + seen);
	}

	@Test
	void doorsOpenWithTheRightLevels() {
		SkyProfile p = Skies.early();
		assertTrue(dev.softwarevault.lanternbound.game.skyblock.Doors.island(p, Island.END));
		assertFalse(dev.softwarevault.lanternbound.game.skyblock.Doors.island(p, Island.CRIMSON_ISLE));
		assertEquals("Combat 22", dev.softwarevault.lanternbound.game.skyblock.Doors.missing(p, Island.CRIMSON_ISLE, null));
		p.went(Island.CRIMSON_ISLE.name());
		assertTrue(dev.softwarevault.lanternbound.game.skyblock.Doors.island(p, Island.CRIMSON_ISLE), "whoever has been there can go there");
		assertFalse(dev.softwarevault.lanternbound.game.skyblock.Doors.floor(p, 4), "floor 4 takes Catacombs 9");
		p.set(Stat.CATACOMBS, 9);
		assertTrue(dev.softwarevault.lanternbound.game.skyblock.Doors.floor(p, 4));
		assertFalse(dev.softwarevault.lanternbound.game.skyblock.Doors.slayer(p, Slayer.ZOMBIE, 5));
		assertFalse(dev.softwarevault.lanternbound.game.skyblock.Doors.slayer(p, Slayer.ENDERMAN, 1), "Endermen come after tier IV wolves");
	}
}
