package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.SkinPainter;
import dev.softwarevault.lanternbound.game.look.SkinTones;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.save.SaveStore;
import dev.softwarevault.lanternbound.game.scene.MemorialScene;
import dev.softwarevault.lanternbound.game.scene.TitleScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;

/** Plays the whole game, start to finish, through the same code paths a player uses. */
class PlaythroughTest {
	private static final UUID ME = UUID.fromString("5f3b2c1a-0d4e-4b7a-9c21-6a8e0f1d2b3c");
	private static final SkinPainter.Outfit MY_OUTFIT = new SkinPainter.Outfit(0xFF3B2A1E, 0xFFC8946A, 0xFF4A3A80, 0xFF8C2A3A, 0xFF2E3A4E, 0xFF6A6A6A);
	private static final SkinPainter.Outfit FRIEND_OUTFIT = new SkinPainter.Outfit(0xFFE8D27A, 0xFFF2D2B8, 0xFF2F7A4A, 0xFF5A3A8C, 0xFF9A8A6A, 0xFF3A2A20);

	@Test
	void prologueAndFirstChapter() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-first"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		assertTrue(bot.top() instanceof TitleScene, "starts on the title screen");
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		SaveGame s = bot.save();
		assertEquals("Wren", s.hero.name);
		assertEquals(ME, s.owner);
		assertTrue(bot.flag("pro.started"), "the prologue ran");
		assertTrue(s.quests.isActive("st_first_echo"), "the first echo quest was given");

		// the very first echo: a few minutes of anything in SkyBlock (150 XP), a single crop isn't enough
		bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 4, 1, 3));
		bot.settle();
		assertTrue(!bot.flag("done.st_first_echo") && bot.save().pending.isEmpty(), "one crop is not an echo yet");
		for (int i = 0; i < 40; i++) {
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 4, 1, 3));
		}
		bot.settle();
		assertTrue(bot.flag("done.st_first_echo"), "the echo arrived");
		bot.playUntil("ch1.done");
		report(bot);
	}

	@Test
	void soloStoryFromTitleToRetirement() throws Exception {
		Path dir = Files.createTempDirectory("lb-solo");
		TestPlatform p = new TestPlatform(dir, ME, "Skyfolk");
		p.skin = SkinPainter.person(MY_OUTFIT, false, false, 1).image();
		int[] myColours = SkinTones.of(p.skin);
		java.util.Set<String> played = java.util.concurrent.ConcurrentHashMap.newKeySet();
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = played::add;
		GameBot bot = new GameBot(p);
		bot.newStory(0, "Wren", false, null);
		bot.settle();
		assertTrue(bot.save().hero.look.ownSkin, "a new hero wears the player's skin");
		assertArrayEquals(myColours, bot.core.skinTones(), "the skin was read");
		assertEquals(1, p.skinReads, "once");
		bot.playUntil("ch2.done");

		// close Minecraft, open it again, continue from the title screen
		bot.game.storePosition();
		String before = bot.progressKey();
		int level = bot.save().hero.level;
		long glimmers = bot.save().hero.glimmers;
		bot.restart();
		assertTrue(bot.top() instanceof TitleScene);
		assertTrue(bot.core.active() != null && bot.core.active().slot == 0, "the active slot comes back after a restart");
		assertArrayEquals(myColours, bot.core.skinTones(), "the skin's colours are there from the first frame");
		p.skin = null;
		bot.ticks(10);
		assertEquals(2, p.skinReads, "asked again in case the skin changed, without a second reading when it did not");
		assertArrayEquals(myColours, bot.core.skinTones());
		bot.continueStory(0);
		assertEquals(before, bot.progressKey(), "the story is exactly where we left it");
		assertEquals(level, bot.save().hero.level);
		assertEquals(glimmers, bot.save().hero.glimmers);

		bot.playUntil("ending");
		bot.playUntil("side stories", () -> bot.save().world.flags.containsAll(
				java.util.List.of("side.moon_done", "side.prism_done", "side.frost_done")));
		bot.playUntil("epi.home");

		// put the lantern down
		bot.allowRetire = true;
		bot.goTo("hearthstead");
		for (int i = 0; i < 6 && !(bot.top() instanceof TitleScene); i++) {
			bot.talkTo("odile");
		}
		if (!(bot.top() instanceof TitleScene)) {
			throw bot.stuck("retiring should end on the title screen");
		}
		SaveStore.Loaded l = bot.core.store().load(0);
		assertEquals(SaveStore.Status.OK, l.status());
		assertTrue(l.save().retired, "the save is a memorial now");
		assertTrue(!l.save().hero.look.ownSkin, "a retired hero keeps the colours they had");
		assertArrayEquals(myColours, l.save().hero.look.tones);
		assertTrue(l.save().epitaph.contains("Lamplighter"), l.save().epitaph);

		// SkyBlock goes on, but a retired hero gets nothing more
		bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.MINING, 5000, 10, 30));
		assertTrue(l.save().pending.isEmpty() && (bot.core.active() == null || bot.core.active().pending.isEmpty()));

		// the slot now opens the memorial
		bot.press(Button.CONFIRM);
		bot.tick();
		assertTrue(bot.top() instanceof MemorialScene, "a retired slot opens the memorial");
		bot.press(Button.BACK);
		bot.tick();
		assertTrue(bot.top() instanceof TitleScene);
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = null;
		java.util.Set<String> never = new TreeSet<>(bot.game.script().all().keySet());
		never.removeAll(played);
		System.out.println("    story labels played: " + played.size() + " of " + bot.game.script().all().size());
		System.out.println("    never played: " + never);
		report(bot);
	}

	@Test
	void explorerTalksToEveryoneAndTriesEveryDoor() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-explore"), ME, "Skyfolk");
		java.util.Set<String> played = java.util.concurrent.ConcurrentHashMap.newKeySet();
		dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = played::add;
		try {
			GameBot bot = new GameBot(p);
			bot.explorer = true;
			bot.newStory(0, "Juniper", false, null);
			bot.settle();
			// a patrol post before the hero is ready for patrols
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.COMBAT, 200, 5, 10));
			bot.settle();
			bot.playUntil("ch1.arrived");
			bot.use("patrol");
			bot.settle();
			bot.playUntil("ending");
			bot.chatWithEveryone();
			bot.bumpIntoExits();
			java.util.Set<String> never = new TreeSet<>(bot.game.script().all().keySet());
			never.removeAll(played);
			System.out.println("    explorer played " + played.size() + " of " + bot.game.script().all().size() + " labels");
			System.out.println("    never played: " + never);
			report(bot);
		} finally {
			dev.softwarevault.lanternbound.game.story.ScriptRunner.watcher = null;
		}
	}

	private static final UUID FRIEND = UUID.fromString("a1b2c3d4-e5f6-4711-8899-aabbccddeeff");

	/** Pause menu, Partner card, Copy my card, Done, back to the game. */
	static String copyCard(GameBot bot) {
		bot.settle();
		bot.press(Button.BACK);
		bot.tick();
		for (int i = 0; i < 4; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.CONFIRM);
		bot.press(Button.DOWN);
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.BACK);
		bot.settle();
		return bot.platform.clipboard;
	}

	/** Pause menu, Partner card, Use my friend's card, Done. */
	static void useCard(GameBot bot, String card) {
		bot.platform.clipboard = card;
		bot.settle();
		bot.press(Button.BACK);
		bot.tick();
		for (int i = 0; i < 4; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.BACK);
		bot.settle();
	}

	@Test
	void coopWithAFriendsCard() throws Exception {
		// the friend starts first, with a companion of their own making
		TestPlatform pb = new TestPlatform(Files.createTempDirectory("lb-friend"), FRIEND, "Pal");
		pb.skin = SkinPainter.person(FRIEND_OUTFIT, false, true, 1).image();
		GameBot b = new GameBot(pb);
		b.newStory(0, "Ash", true, "Bea");
		b.settle();
		assertTrue(b.save().coop != null && b.save().coop.partnerName.equals("Bea"), "local partner made");
		assertTrue(!b.save().coop.partner.look.ownSkin && b.save().coop.partner.look.tones == null, "a companion wears picked colours");
		assertTrue(b.world().partner() != null, "the companion walks with you");
		String card = copyCard(b);
		assertTrue(card.startsWith("LBP1:"), "partner card copied: " + card);

		// we start a co-op story straight from their card
		TestPlatform pa = new TestPlatform(Files.createTempDirectory("lb-coop"), ME, "Skyfolk");
		pa.clipboard = card;
		GameBot a = new GameBot(pa);
		a.newStory(1, "Wren", true, null);
		a.settle();
		assertEquals("Ash", a.save().coop.partnerName);
		assertTrue(!a.save().coop.partner.look.ownSkin, "the friend's hero does not wear my skin");
		assertArrayEquals(SkinTones.of(pb.skin), a.save().coop.partner.look.tones, "it wears my friend's");
		assertEquals(b.save().coop.coopId, a.save().coop.coopId, "both saves share one co-op id");
		assertTrue(a.world().partner() != null);

		// both reach the patrol roster, then take notices for two from Brin
		a.playUntil("patrols");
		b.playUntil("patrols");
		a.goTo("lanternvale");
		a.takingNotices = true;
		a.highestRank = dev.softwarevault.lanternbound.game.quest.Rank.IMPOSSIBLE;
		a.talkTo("brin");
		a.takingNotices = false;
		java.util.List<String> mine = new java.util.ArrayList<>();
		for (var q : a.save().quests.active) {
			if (a.core.quests.get(q.id).type == dev.softwarevault.lanternbound.game.quest.QuestDef.Type.COOP) {
				mine.add(q.id);
			}
		}
		assertTrue(!mine.isEmpty() && mine.size() <= 3, "notices for two taken: " + mine);
		String shared = mine.get(0);
		java.util.List<String> theirs = b.save().quests.offers(dev.softwarevault.lanternbound.game.quest.QuestLog.COOP_BOARD,
				b.game.day(), b.save().coop.coopId.hashCode(), b.core.quests, b.save().world.flags);
		assertTrue(theirs.contains(shared) || b.save().quests.isActive(shared), "the friend sees the same notice: " + theirs);
		var def = b.core.quests.get(shared);
		b.save().quests.accept(def, b.core::skillLevel, pb.now());

		// each does a bit more than half
		var qa = a.save().quests.byId(shared);
		var qb = b.save().quests.byId(shared);
		for (int i = 0; i < def.goals.size(); i++) {
			var g = def.goals.get(i);
			if (qa.target[i] < 0) {
				for (SbEvent e : GameBot.events(g, 1)) {
					a.core.inject(e);
					b.core.inject(e);
				}
			}
			double half = Math.ceil(qa.target[i] * 0.55);
			while (qa.progress[i] < half) {
				for (SbEvent e : GameBot.events(g, half - qa.progress[i])) {
					a.core.inject(e);
				}
			}
			while (qb.progress[i] < half) {
				for (SbEvent e : GameBot.events(g, half - qb.progress[i])) {
					b.core.inject(e);
				}
			}
		}
		assertTrue(!qa.done && !qb.done, "half each isn't done on its own");

		// trading cards adds it up, and the echo arrives without another SkyBlock event
		long expBefore = a.totalExp();
		useCard(a, copyCard(b));
		a.settle();
		assertTrue(a.save().quests.hasCompleted(shared), "the shared notice completed from the card");
		assertTrue(a.totalExp() > expBefore, "and paid out");

		// the friend being further along never skips our own story
		b.playUntil("ch1.done");
		useCard(a, copyCard(b));
		assertTrue(a.save().coop.sharedFlags.contains("boss.sexton"));
		assertTrue(!a.flag("boss.sexton"), "their boss is not our boss");
		a.playUntil("ch1.done");
		assertTrue(a.flag("boss.sexton") && a.flag("lit.lanternvale"), "we fought the Sexton ourselves");
		report(a);
	}

	static void report(GameBot bot) {
		System.out.println("  --- " + bot.ticks / 60 / 60 + " game minutes, " + bot.boardQuestsDone + " notices "
				+ bot.ranksDone + ", " + bot.storyQuestsDone + " story quests, " + bot.patrolsDone + " patrols ("
				+ bot.expFromPatrols + " exp), " + bot.days + " days, " + bot.defeats + " defeats");
		for (String t : bot.timeline) {
			System.out.println("    " + t);
		}
		for (String n : new TreeSet<>(bot.notes)) {
			System.out.println("    note: " + n);
		}
		System.out.println("    sounds: " + bot.audio.sounds.keySet());
		System.out.println("    music: " + bot.audio.songs.keySet());
		checkSoundsExist(bot);
	}

	/** Every sound and song a run asked for must be in sounds.json; voice barks are optional. */
	static void checkSoundsExist(GameBot bot) {
		Set<String> known = new HashSet<>();
		try (InputStream in = PlaythroughTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			assertTrue(in != null, "sounds.json is missing");
			String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			Matcher m = Pattern.compile("\"([a-z0-9_.]+)\"\\s*:\\s*\\{").matcher(text);
			while (m.find()) {
				known.add(m.group(1));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		Set<String> missing = new TreeSet<>();
		for (String id : bot.audio.sounds.keySet()) {
			if (!known.contains(id) && !id.startsWith("bark_")) {
				missing.add(id);
			}
		}
		for (String song : bot.audio.songs.keySet()) {
			if (!known.contains("music." + song)) {
				missing.add("music." + song);
			}
		}
		assertTrue(missing.isEmpty(), "no sound file for " + missing);
	}
}
