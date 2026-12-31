package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.content.Festivities;
import dev.softwarevault.lanternbound.game.content.Lucky;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.content.Secrets;
import dev.softwarevault.lanternbound.game.content.ShadowDiary;
import dev.softwarevault.lanternbound.game.data.Loot;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.save.Diary;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.LuckyChestScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.skyblock.Election;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyCalendar;
import dev.softwarevault.lanternbound.game.util.Rng;

/** The add-ons that follow the sky: the calendar, festivals, the mayor, lucky echoes, the diary and secrets. */
class IslesTest {
	private static final UUID ME = UUID.fromString("11111111-2222-3333-4444-555555555555");

	/** The real API's answer from late November 2026, trimmed: Diaz in office, Diana as minister. */
	private static String election(int year, String name, String key) {
		return """
				{"success":true,"lastUpdated":1795891359731,
				 "mayor":{"key":"%s","name":"%s","perks":[{"name":"Long Term Investment","description":"..."},
				   {"name":"Shopping Spree","description":"..."}],
				   "minister":{"key":"pets","name":"Diana","perk":{"name":"Huntress' Intuition","description":"..."}},
				   "election":{"year":%d,"candidates":[]}},
				 "current":{"year":%d,"candidates":[
				   {"key":"mining","name":"Cole","perks":[],"votes":120},
				   {"key":"fishing","name":"Marina","perks":[],"votes":480},
				   {"key":"farming","name":"Finnegan","perks":[],"votes":300}]}}
				""".formatted(key, name, year, year + 1);
	}

	// --- the calendar ---------------------------------------------------------------------------

	@Test
	void calendarMatchesTheSky() {
		// the wiki: "Late Spring 27th, Year 473 ... Sat Feb 14 2026 15:15:00 GMT"
		long ls27 = SkyCalendar.start(473, SkyCalendar.LATE_SPRING, 27);
		assertEquals(Instant.parse("2026-02-14T15:15:00Z").toEpochMilli(), ls27);
		SkyCalendar.Date d = SkyCalendar.at(ls27);
		assertEquals(473, d.year());
		assertEquals(SkyCalendar.LATE_SPRING, d.month());
		assertEquals(27, d.day());
		assertEquals("Late Spring 27th, Year 473", d.label());
		assertEquals(1, SkyCalendar.at(SkyCalendar.EPOCH).year());
		assertEquals(1, SkyCalendar.at(SkyCalendar.EPOCH).day());
		// a day is twenty minutes and its clock goes round once
		SkyCalendar.Date noon = SkyCalendar.at(ls27 + SkyCalendar.DAY / 2);
		assertEquals(12, noon.hour());
		for (long t = SkyCalendar.EPOCH + 12345; t < SkyCalendar.EPOCH + 3 * SkyCalendar.YEAR; t += SkyCalendar.DAY * 7 + 777) {
			SkyCalendar.Date x = SkyCalendar.at(t);
			long start = SkyCalendar.start(x.year(), x.month(), x.day());
			assertTrue(t >= start && t < start + SkyCalendar.DAY, "every moment sits inside its own day");
		}
		assertEquals("2h 5m", SkyCalendar.until(0, 125 * 60_000L));
		assertEquals("3d 1h", SkyCalendar.until(0, (73 * 60) * 60_000L));
	}

	@Test
	void festivalsFollowTheCalendar() {
		ZoneId utc = ZoneOffset.UTC;
		long autumn29 = SkyCalendar.start(530, SkyCalendar.AUTUMN, 29) + 60_000;
		assertEquals("spooky.530", Festival.SPOOKY.occurrence(autumn29, utc));
		assertEquals("spooky.530", Festival.SPOOKY.occurrence(SkyCalendar.start(530, SkyCalendar.AUTUMN, 1), utc));
		assertEquals("", Festival.SPOOKY.occurrence(SkyCalendar.start(530, SkyCalendar.AUTUMN + 1, 1), utc));
		long lw24 = SkyCalendar.start(530, SkyCalendar.LATE_WINTER, 24);
		assertEquals("winter.530", Festival.WINTER.occurrence(lw24, utc));
		assertEquals("new_year.530", Festival.NEW_YEAR.occurrence(SkyCalendar.start(530, SkyCalendar.LATE_WINTER, 30), utc));
		assertEquals("new_year.530", Festival.NEW_YEAR.occurrence(SkyCalendar.start(531, SkyCalendar.EARLY_SPRING, 2), utc),
				"the new year's fireworks carry on into Early Spring");
		assertEquals("zoo.530.3", Festival.ZOO.occurrence(SkyCalendar.start(530, SkyCalendar.EARLY_SUMMER, 6), utc));
		assertEquals("", Festival.ZOO.occurrence(SkyCalendar.start(530, SkyCalendar.EARLY_SUMMER, 7), utc));
		// December down here is winter, whatever the sky says; New Year's Eve brings the fireworks
		long dec19 = Instant.parse("2026-12-19T15:00:00Z").toEpochMilli();
		assertEquals("winter.d2026", Festival.WINTER.occurrence(dec19, utc));
		long eve = Instant.parse("2026-12-31T22:00:00Z").toEpochMilli();
		long day = Instant.parse("2027-01-01T10:00:00Z").toEpochMilli();
		assertEquals(Festival.NEW_YEAR.occurrence(eve, utc).replace("new_year.", "").startsWith("r2026")
				|| Festival.NEW_YEAR.occurrence(eve, utc).matches("new_year\\.\\d+"), true);
		assertTrue(Festival.NEW_YEAR.on(day, utc), "New Year's Day counts too");
		// next starts are never in the past and always the right month
		long now = SkyCalendar.start(530, SkyCalendar.EARLY_SUMMER, 23);
		for (Festival f : Festival.values()) {
			long next = f.nextStart(now);
			assertTrue(next >= now);
			assertTrue(f.on(next, utc) || f == Festival.NEW_YEAR, f + " is on when it starts");
		}
	}

	// --- the mayor --------------------------------------------------------------------------------

	@Test
	void readsTheElection() {
		long now = SkyCalendar.start(528, SkyCalendar.EARLY_WINTER, 5);
		Election e = Election.parse(election(527, "Diaz", "economist"), now);
		assertEquals("Diaz", e.name());
		assertEquals("diaz", e.id());
		assertEquals("Diana", e.minister());
		assertEquals("Huntress' Intuition", e.ministerPerk());
		assertEquals(List.of("Long Term Investment", "Shopping Spree"), e.perks());
		assertEquals(List.of("Marina", "Finnegan", "Cole"), e.candidates(), "most votes first");
		assertEquals(SkyCalendar.start(528, SkyCalendar.LATE_SPRING, 27), e.termStart());
		assertEquals(SkyCalendar.start(529, SkyCalendar.LATE_SPRING, 27), e.termEnd());
		assertTrue(e.serving(now));
		assertFalse(e.serving(e.termEnd()));
		assertEquals(e, Election.fromJson(e.toJson()), "survives being written down");
		for (String bad : new String[] {"", "{}", "not json", "{\"success\":false}", "{\"success\":true,\"mayor\":{}}",
				"{\"success\":true,\"mayor\":{\"name\":\"" + "x".repeat(80) + "\"}}"}) {
			try {
				Election.parse(bad, now);
				fail("should not have read " + bad);
			} catch (IllegalArgumentException expected) {
				// a broken reply never replaces a good one
			}
		}
		// no election year in the reply: work it out from the calendar
		Election guess = Election.parse("{\"success\":true,\"mayor\":{\"name\":\"Paul\",\"perks\":[]}}", now);
		assertEquals(527, guess.year());
		assertTrue(guess.serving(now));
	}

	@Test
	void everyMayorHasAnOffice() {
		long now = SkyCalendar.start(528, SkyCalendar.EARLY_WINTER, 5);
		assertEquals(Mayors.Perk.SHOPS, Mayors.of(Election.parse(election(527, "Diaz", "economist"), now)).perk());
		assertEquals("ledger", Mayors.of(Election.parse(election(527, "Diaz", "economist"), now)).npc());
		assertEquals("newcomer", Mayors.of(Election.parse(election(527, "Zelda", "new"), now)).npc(), "a name nobody knows");
		// Jerry lends out a perk, six hours each, all round the regular mayors
		Election jerry = Election.parse(election(527, "Jerry", "jerry"), now);
		Set<String> lent = new HashSet<>();
		for (int i = 0; i < 8; i++) {
			Mayors.Office o = Mayors.acting(jerry, jerry.termStart() + i * Mayors.JERRY_SHIFT + 1000);
			assertFalse(o.id().equals("jerry"));
			lent.add(o.id());
			assertEquals(jerry.termStart() + (i + 1) * Mayors.JERRY_SHIFT, Mayors.nextShift(jerry, jerry.termStart() + i * Mayors.JERRY_SHIFT + 1000));
		}
		assertEquals(8, lent.size(), "everyone gets a turn");
		// the perks
		SbEvent fish = new SbEvent.SkillXp(Island.HUB, Skill.FISHING, 40, 1, 10);
		assertTrue(Mayors.doubles(Mayors.Perk.FISHING, fish));
		assertFalse(Mayors.doubles(Mayors.Perk.MINING, fish));
		assertTrue(Mayors.doubles(Mayors.Perk.MINING, new SbEvent.GoldenGoblin(Island.DWARVEN_MINES)));
		assertEquals(80, Mayors.price(Mayors.Perk.SHOPS, 100));
		assertEquals(200, Mayors.price(Mayors.Perk.DERPY, 100));
		assertEquals(100, Mayors.price(Mayors.Perk.NONE, 100));
		assertEquals(150, Mayors.echoExp(Mayors.Perk.DERPY, 100));
		assertEquals(110, Mayors.glimmers(Mayors.Perk.AURA, 100));
	}

	@Test
	void theMayorComesDownToLanternvale() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-mayor"), ME, "Skyfolk");
		// put the clock in the middle of a term the reply below describes
		SkyCalendar.Date d = SkyCalendar.at(p.clock);
		int elected = d.dayOfYear() >= SkyCalendar.LATE_SPRING * SkyCalendar.MONTH_DAYS + 26 ? d.year() - 1 : d.year() - 2;
		p.election = election(elected, "Marina", "fishing");
		GameBot bot = new GameBot(p);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		assertTrue(p.fetches >= 1, "asked the API");
		Election e = bot.core.election();
		assertNotNull(e, "the election was read and is current");
		assertEquals("Marina", e.name());
		assertEquals(Mayors.Perk.FISHING, bot.core.perk());
		assertTrue(bot.flag("mayor.known") && bot.flag("mayor.marina") && bot.flag("perk.fishing") && bot.flag("mayor.new"));
		assertFalse(bot.flag("mayor.diana"));
		assertTrue(bot.flag("mayor.voting"), "next year's candidates are running");
		// it was written down, and isn't asked for again straight away
		assertTrue(Files.exists(p.dataDir().resolve("mayor.json")));
		int asked = p.fetches;
		bot.ticks(200);
		assertEquals(asked, p.fetches, "no second request within the hour");

		// Marina's perk: a fishing echo counts double toward a quest that wants fish
		SaveGame s = bot.save();
		QuestDef fishy = null;
		for (QuestDef q : bot.core.quests.all()) {
			if (q.type == QuestDef.Type.BOARD && q.goals.size() == 1 && q.goals.get(0).kind == dev.softwarevault.lanternbound.game.quest.Goal.Kind.SKILL_HITS
					&& q.goals.get(0).skill == Skill.FISHING) {
				fishy = q;
				break;
			}
		}
		assertNotNull(fishy, "some notice wants fish");
		s.quests.accept(fishy, bot.core.sky(), p.now());
		var state = s.quests.byId(fishy.id);
		bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FISHING, 30, 1, 10));
		bot.settle();
		assertEquals(2.0, state.progress[0], "one catch, counted twice by the perk");

		// switched off in the settings: no mayor at all, and nothing asked
		bot.game.settings().mayorNews = false;
		assertNull(bot.core.election());
		assertEquals(Mayors.Perk.NONE, bot.core.perk());
		assertTrue(bot.flag("mayor.off"));
	}

	// --- lucky echoes -------------------------------------------------------------------------------

	@Test
	void readsTheDropOutOfTheChatLine() {
		assertEquals("Enchanted Diamond", Lucky.dropName("RARE DROP! Enchanted Diamond (+168% \u272F Magic Find)"));
		assertEquals("Scythe Blade", Lucky.dropName("VERY RARE DROP!  (Scythe Blade) (+250% \u272F Magic Find)"));
		assertEquals("Griffin Feather", Lucky.dropName("RARE DROP! You dug out a Griffin Feather!"));
		assertEquals("Baby Yeti", Lucky.dropName("PET DROP! Baby Yeti (+20% \u272F Magic Find)"));
		assertEquals("Warden Heart", Lucky.dropName("CRAZY RARE DROP! (Warden Heart)"));
		assertEquals("Judgement Core", Lucky.dropName("INSANE DROP! Judgement Core"));
		assertEquals("Enchanted Book", Lucky.dropName("\u00a76\u00a7lRARE DROP! Enchanted Book"));
		assertEquals("something rare", Lucky.dropName("RARE DROP! (+30% \u272F Magic Find)"));
		assertEquals("something rare", Lucky.dropName(null));
		assertTrue(Lucky.dropName("RARE DROP! " + "Very Long Name ".repeat(5)).length() <= 31);
		assertEquals(2, Lucky.tier(new SbEvent.RareDrop(Island.HUB, 0, "PET DROP! Baby Yeti")), "a pet drop counts as very rare");
		// the rarest drops always bring a charm, one not owned yet
		Set<String> owned = new HashSet<>(Lucky.CHARMS.subList(0, 4));
		for (int seed = 0; seed < 20; seed++) {
			List<Loot.Prize> prizes = Lucky.chest(4, 30, new Rng(seed), owned);
			assertTrue(prizes.stream().anyMatch(x -> x.item().equals(Lucky.CHARMS.get(4))), "the missing charm comes first");
			assertTrue(prizes.stream().anyMatch(x -> x.item().equals("glimmers") && x.count() > 0));
		}
		assertTrue(Lucky.exp(4, 40) > Lucky.exp(1, 40));
	}

	@Test
	void aRareDropRainsGoldAndLeavesAChest() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-lucky"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		s.pending.clear();
		bot.core.inject(new SbEvent.RareDrop(Island.DUNGEON, 3, "CRAZY RARE DROP! (Necron's Handle) (+300% \u272F Magic Find)"));
		assertEquals(1, s.pending.size());
		SaveGame.Reward r = s.pending.get(0);
		assertEquals(3, r.lucky);
		assertEquals("Necron's Handle", r.title);
		assertTrue(r.exp > 0);
		// plain rare drops: only the first few a day turn golden
		for (int i = 0; i < 6; i++) {
			bot.core.inject(new SbEvent.RareDrop(Island.HUB, 1, "RARE DROP! Foul Flesh"));
		}
		assertEquals(1 + Lucky.RARE_PER_DAY, s.pending.size(), "three plain rare drops a day, then no more");
		assertEquals("Necron's Handle", s.diary.day(Core.today(p.now())).drop, "the diary keeps the rarest");
		assertEquals(7, s.diary.day(Core.today(p.now())).get("drops"), "and counts them all");
		long before = s.hero.glimmers;
		bot.settle();
		assertTrue(s.pending.isEmpty(), "the rain came down");
		WorldScene w = bot.world();
		assertEquals(1 + Lucky.RARE_PER_DAY, s.world.lucky.size(), "a chest for every golden echo");
		assertEquals(3, w.luckyChests().size(), "three stand beside the hero at a time");
		// open one: the prizes are handed over at once, the next waiting chest comes down
		WorldScene.Spot chest = w.luckyChests().get(0);
		bot.place(chest.x(), chest.y() + 12, dev.softwarevault.lanternbound.game.entity.Actor.UP);
		bot.press(dev.softwarevault.lanternbound.game.input.Input.Button.INTERACT);
		assertTrue(bot.top() instanceof LuckyChestScene, "the chest opens");
		assertTrue(s.hero.glimmers > before, "glimmers right away");
		bot.settle();
		assertEquals(Lucky.RARE_PER_DAY, s.world.lucky.size());
		assertEquals(3, w.luckyChests().size(), "the fourth one came down");
		assertEquals(1, s.stats.get("lucky.opened"));
	}

	// --- the diary ----------------------------------------------------------------------------------

	@Test
	void theShadowWritesItAllDown() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-diary"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		for (int i = 0; i < 31; i++) {
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FISHING, 30, 1, 10));
		}
		bot.core.inject(new SbEvent.GoldenGoblin(Island.DWARVEN_MINES));
		bot.core.inject(new SbEvent.SkillLevelUp(Island.DWARVEN_MINES, Skill.MINING, 25));
		bot.core.inject(new SbEvent.IslandEnter(Island.HUB));
		Diary.Day today = s.diary.day(Core.today(p.now()));
		assertEquals(31, today.get("hits.fishing"));
		assertEquals(1, today.get("goblin"));
		assertTrue(today.levels.contains("Mining"));
		List<String> page = ShadowDiary.write(today);
		String text = String.join(" ", page);
		assertTrue(text.contains("Argued with a Golden Goblin. Lost."), text);
		assertTrue(text.contains("31"), "the fish are counted: " + text);
		assertTrue(page.size() <= 6, "fits the page");
		assertEquals(page, ShadowDiary.write(today), "the same day always reads the same");
		for (String line : page) {
			assertFalse(line.contains("\u2014") || line.contains("\u2013"), "no dashes: " + line);
		}
		List<String> quiet = ShadowDiary.write(s.diary.day(Core.today(p.now()) - 3));
		assertEquals(2, quiet.size(), "a quiet day still gets a line and a signature");
		// two weeks are kept, and the diary comes back with the save
		s.diary.day(Core.today(p.now()) - 20).add("hits.mining", 5);
		s.diary.day(Core.today(p.now()) + 1).add("hits.mining", 5);
		assertNull(s.diary.peek(Core.today(p.now()) - 20), "older pages are let go");
		SaveGame back = SaveGame.fromJson(dev.softwarevault.lanternbound.game.util.Json.parseObject(
				dev.softwarevault.lanternbound.game.util.Json.write(s.toJson())));
		assertEquals(31, back.diary.peek(Core.today(p.now())).get("hits.fishing"));
	}

	// --- festivals ----------------------------------------------------------------------------------

	@Test
	void theCrierHandsOutOneNoticePerFestival() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-fest"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SkyCalendar.Date d = SkyCalendar.at(p.clock);
		p.clock = SkyCalendar.start(d.year() + 1, SkyCalendar.AUTUMN, 29) + 60_000;
		assertTrue(bot.flag("fest.spooky") && bot.flag("fest.any") && bot.flag("fest.open"));
		SaveGame s = bot.save();
		s.quests.active.clear();
		bot.world().runScript("crier_give");
		bot.settle();
		assertTrue(s.quests.isActive(Festivities.first(Festival.SPOOKY)), "the first notice, with the keepsake");
		assertFalse(bot.flag("fest.open"), "one per festival");
		// finish it, then come back next year: the repeat notice
		var q = s.quests.byId(Festivities.first(Festival.SPOOKY));
		for (int i = 0; i < 60; i++) {
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 20, 1, 10));
		}
		bot.settle();
		assertTrue((s.hero.count("jack_lantern") > 0), "the keepsake came with the echo");
		assertFalse(s.quests.isActive(q.id));
		p.clock += SkyCalendar.YEAR;
		assertTrue(bot.flag("fest.open"), "a new year, a new notice");
		bot.world().runScript("crier_give");
		bot.settle();
		assertTrue(s.quests.isActive(Festivities.again(Festival.SPOOKY)), "the second time, the repeat notice");
	}

	// --- secrets ------------------------------------------------------------------------------------

	@Test
	void secretsCountUpToTheirCharms() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-secrets"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		// all but the one in Hearthstead, which is found by hand further down
		List<Secrets.Secret> all = Secrets.all().stream().filter(x -> !x.id().equals("hs_hive")).toList();
		assertTrue(bot.game.findSecret(all.get(0).id()));
		assertFalse(bot.game.findSecret(all.get(0).id()), "only once");
		for (int i = 1; i < 10; i++) {
			bot.game.findSecret(all.get(i).id());
		}
		assertEquals(10, Secrets.found(s.world.flags));
		assertTrue((s.hero.count("odd_compass") > 0), "the tenth brings the Odd Compass");
		assertFalse(bot.game.findSecret("no_such_secret"));
		// the hidden spot in Hearthstead: stand in front of the hive, poke it, and it's found
		bot.goTo("hearthstead");
		WorldScene w = bot.world();
		WorldScene.Spot hive = null;
		for (int i = 0; i < 4 && hive == null; i++) {
			bot.tick();
			for (Object o : w.spotsForTest()) {
				if (o instanceof WorldScene.Spot sp && sp.data().startsWith("secret_hs_hive")) {
					hive = sp;
				}
			}
		}
		assertNotNull(hive, "the hive's secret is there to find");
		bot.place(hive.x(), hive.y() + 14, dev.softwarevault.lanternbound.game.entity.Actor.UP);
		bot.tick();
		assertTrue(w.focus() == hive, "standing in front of the hive, it's the thing to poke");
		bot.press(dev.softwarevault.lanternbound.game.input.Input.Button.INTERACT);
		bot.settle();
		assertTrue(bot.flag("secret.hs_hive"), "found");
		assertTrue((s.hero.count("honey_bread") > 0));
		bot.ticks(40);
		assertTrue(w.spotsForTest().stream().noneMatch(o -> o instanceof WorldScene.Spot sp && sp.data().startsWith("secret_hs_hive")),
				"and gone once found");
	}
}
