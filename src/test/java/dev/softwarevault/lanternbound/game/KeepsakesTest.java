package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.content.Bestiary;
import dev.softwarevault.lanternbound.game.content.Birthday;
import dev.softwarevault.lanternbound.game.content.DailyPost;
import dev.softwarevault.lanternbound.game.content.Gossip;
import dev.softwarevault.lanternbound.game.content.Graves;
import dev.softwarevault.lanternbound.game.content.Hats;
import dev.softwarevault.lanternbound.game.content.Pets;
import dev.softwarevault.lanternbound.game.content.Rematch;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.content.Songs;
import dev.softwarevault.lanternbound.game.content.Statue;
import dev.softwarevault.lanternbound.game.content.Trophies;
import dev.softwarevault.lanternbound.game.coop.PartnerCard;
import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Pet;
import dev.softwarevault.lanternbound.game.entity.TrophyShelf;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.Sky;
import dev.softwarevault.lanternbound.game.save.Diary;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BookScene;
import dev.softwarevault.lanternbound.game.scene.DialogScene;
import dev.softwarevault.lanternbound.game.scene.HatScene;
import dev.softwarevault.lanternbound.game.scene.MapScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.RematchScene;
import dev.softwarevault.lanternbound.game.scene.ResultsScene;
import dev.softwarevault.lanternbound.game.scene.SignScene;
import dev.softwarevault.lanternbound.game.scene.TrophyScene;
import dev.softwarevault.lanternbound.game.scene.WelcomeBack;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyCalendar;
import dev.softwarevault.lanternbound.game.util.Json;
import dev.softwarevault.lanternbound.game.util.Png;
import dev.softwarevault.lanternbound.game.world.Level;

/** Pets, trophies, gossip, the statue, graves, hats, songs, the bestiary, idling, rematches, postcards, the birthday. */
class KeepsakesTest {
	private static final UUID ME = UUID.fromString("11111111-2222-3333-4444-555555555555");
	private static final ZoneId ZONE = ZoneId.systemDefault();

	private static GameBot story(int level) throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-keep"), ME, "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.game.newGame(0, "Wren", new SaveGame.Look(), false, s -> {
			s.hero.level = level;
			s.world.chapter = 3;
			// arriving somewhere for the first time shouldn't start a scene in these tests
			for (RegionDef r : Regions.all()) {
				s.world.unlocked.add(r.id());
				for (var t : WorldScene.map(r.id()).things) {
					if (t.type().equals("trigger")) {
						s.world.flags.add("trig." + t.id());
					}
				}
			}
		});
		bot.settle();
		return bot;
	}

	private static void go(GameBot bot, String region) {
		bot.world().load(region, "start", -1, -1, Actor.DOWN);
		bot.ticks(3);
		bot.settle();
	}

	private static WorldScene.Spot spot(GameBot bot, String type) {
		return bot.world().spotsForTest().stream().filter(s -> s.type().equals(type)).findFirst().orElse(null);
	}

	/** Walks up to a spot from below and presses the key. */
	private static void use(GameBot bot, WorldScene.Spot s) {
		float[] free = bot.level().nearestFree(s.x(), s.y() + 12, 5);
		bot.place(free[0], free[1], Actor.UP);
		bot.tick();
		assertEquals(s, bot.world().focus(), "standing below it, facing it, it is what the key is for");
		bot.press(Button.INTERACT);
		bot.tick();
	}

	private static SaveGame reread(SaveGame s) {
		return SaveGame.fromJson(Json.parseObject(Json.write(s.toJson())));
	}

	private static void noDashes(String line) {
		assertFalse(line.contains("\u2014") || line.contains("\u2013") || line.isBlank(), "reads well: " + line);
	}

	// --- pets ---------------------------------------------------------------------------------------

	@Test
	void everyPetHasAPictureAndAVoice() {
		Atlas atlas = Atlas.load();
		Set<Pets.Kind> used = new HashSet<>();
		for (Pets.Look l : Pets.known()) {
			used.add(l.kind());
			assertEquals(0xFF, l.tint() >>> 24, l.name() + " is solid");
			noDashes(l.what());
			assertEquals(l, Pets.of(l.name().toUpperCase()), "found whatever the case");
		}
		assertEquals(Pets.Kind.values().length, used.size(), "every kind of critter is somebody's pet");
		for (Pets.Kind k : Pets.Kind.values()) {
			for (String side : List.of("l", "r")) {
				for (String pose : List.of("stand0", "stand1", "go0", "go1", "rest")) {
					assertTrue(atlas.has(k.sprite() + "." + side + "." + pose), k + " " + pose);
					assertTrue(atlas.has(k.sprite() + "." + side + "." + pose + ".o"), k + " " + pose + " lines");
				}
			}
			assertTrue(k.voice().startsWith("pet_"));
		}
		// pets nobody has told the isles about yet
		assertEquals(Pets.Kind.DRAGON, Pets.of("Sapphire Dragon").kind());
		assertEquals(Pets.Kind.GOLEM, Pets.of("Hardstone Golem").kind());
		assertEquals(Pets.Kind.LANTERN, Pets.of("Quibble").kind());
		assertEquals("Lantern Sprite", Pets.of(null).name());
		assertEquals(Pets.of("Moon Fox").tint(), Pets.of("Moon Fox").tint(), "always the same colour");
	}

	@Test
	void thePetTagsAlong() throws Exception {
		GameBot bot = story(10);
		go(bot, "hearthstead");
		assertNull(bot.world().pet(), "nobody there yet");
		bot.core.inject(new SbEvent.PetOut(Island.HUB, "Golden Dragon"));
		bot.ticks(40);
		Pet pet = bot.world().pet();
		assertNotNull(pet, "it came down while the game was open");
		assertEquals(Pets.Kind.DRAGON, pet.look.kind());
		// a walk along the road: it keeps close, never on top, never through anything for long
		bot.place(27 * 16, 14 * 16, Actor.RIGHT);
		bot.game.input().setHeld(Button.RIGHT, true);
		for (int i = 0; i < 180; i++) {
			bot.tick();
			assertTrue(pet.distTo(bot.level().hero) < 135, "never left behind for good");
		}
		bot.game.input().setHeld(Button.RIGHT, false);
		bot.ticks(90);
		float d = pet.distTo(bot.level().hero);
		assertTrue(d > 6 && d < 45, "just behind the hero: " + d);
		assertFalse(pet.solid, "and never in the way");
		// turn round and pat it
		Hero h = bot.level().hero;
		bot.place(pet.x + 13, pet.y, Actor.LEFT);
		bot.ticks(2);
		assertEquals(pet, bot.world().focus());
		bot.press(Button.INTERACT);
		assertEquals(1, bot.save().stats.get("pats"));
		assertTrue(bot.audio.sounds.containsKey(pet.look.kind().voice()));
		bot.ticks(2);
		assertNull(bot.world().focus(), "it is busy being pleased, and the prompt gets out of the way");
		// through a door it is still there, in the house it goes to its basket
		go(bot, "home");
		pet = bot.world().pet();
		assertNotNull(pet);
		bot.place(12 * 16, 11 * 16, Actor.DOWN);
		bot.ticks(60 * 16);
		var basket = WorldScene.map("home").things.stream().filter(t -> t.id().equals("basket")).findFirst().orElseThrow();
		assertTrue(pet.distTo(basket.x() * 16 + 8, basket.y() * 16 + 13) < 6, "asleep in the basket");
		// swapped up there, swapped down here; put away, gone
		bot.core.inject(new SbEvent.PetOut(Island.HUB, "Black Cat"));
		bot.ticks(40);
		assertEquals(Pets.Kind.CAT, bot.world().pet().look.kind());
		bot.game.settings().petFollows = false;
		bot.ticks(40);
		assertNull(bot.world().pet(), "switched off in the settings");
		bot.game.settings().petFollows = true;
		bot.ticks(40);
		assertNotNull(bot.world().pet());
		bot.core.inject(new SbEvent.PetOut(Island.HUB, ""));
		bot.ticks(40);
		assertNull(bot.world().pet(), "put away");
		assertNotNull(h);
	}

	// --- the shelf at home --------------------------------------------------------------------------

	@Test
	void bigMomentsEarnOneTrophyEach() throws Exception {
		GameBot bot = story(10);
		SaveGame s = bot.save();
		SbEvent[] big = {
				new SbEvent.RareDrop(Island.DUNGEON, 3, "CRAZY RARE DROP! (Necron's Handle) (+300% \u272F Magic Find)"),
				new SbEvent.RareDrop(Island.HUB, 0, "PET DROP! Baby Yeti (+20% \u272F Magic Find)"),
				new SbEvent.DragonKill(Island.END, "SUPERIOR"), new SbEvent.KuudraKill(Island.KUUDRA, 5),
				new SbEvent.DungeonScore(Island.DUNGEON, "F7", 305, "S+"), new SbEvent.SlayerKill(Island.HUB, "Revenant Horror", 5),
				new SbEvent.SeaCreature(Island.HUB, "Thunder", SbEvent.Rarity.MYTHIC), new SbEvent.TrophyFish(Island.CRIMSON_ISLE, "Lavahorse", "DIAMOND"),
				new SbEvent.SkillLevelUp(Island.GARDEN, Skill.FARMING, 60)};
		SbEvent[] small = {
				new SbEvent.RareDrop(Island.HUB, 1, "RARE DROP! Foul Flesh"), new SbEvent.DungeonScore(Island.DUNGEON, "F1", 240, "A"),
				new SbEvent.SlayerKill(Island.HUB, "Revenant Horror", 2), new SbEvent.SkillLevelUp(Island.GARDEN, Skill.FARMING, 41),
				new SbEvent.TrophyFish(Island.CRIMSON_ISLE, "Blobfish", "BRONZE"), new SbEvent.Commission(Island.DWARVEN_MINES, "Mithril Miner")};
		for (SbEvent e : small) {
			bot.core.inject(e);
		}
		assertEquals(0, s.trophies.size(), "everyday things get none");
		for (SbEvent e : big) {
			bot.core.inject(e);
			bot.core.inject(e);
		}
		assertEquals(big.length, s.trophies.size(), "one each, and never a second for the same thing");
		Atlas atlas = Atlas.load();
		for (SaveGame.Trophy t : s.trophies) {
			assertTrue(atlas.has("trophy." + t.icon()), t.title() + " has a picture");
			noDashes(t.title());
			assertTrue(Math.abs(bot.platform.clock - t.when()) < 60_000, t.title() + " has the day it happened");
		}
		assertEquals("Necron's Handle", s.trophies.get(0).title());
		assertEquals("The Catacombs", s.trophies.get(0).where());
		assertEquals("egg", s.trophies.get(1).icon());
		assertEquals("First Superior Dragon", s.trophies.get(2).title());
		assertEquals("Kuudra, Infernal tier", s.trophies.get(3).title());
		assertEquals("An S+ run (F7)", s.trophies.get(4).title());
		assertEquals("Revenant Horror V", s.trophies.get(5).title());
		assertEquals("28 May 2026", Trophies.date(java.time.Instant.parse("2026-05-28T12:00:00Z").toEpochMilli(), java.time.ZoneOffset.UTC));
		assertEquals(s.trophies, reread(s).trophies, "they are in the save");
		boolean told = false;
		for (Core.Notice n = bot.core.pollNotice(); n != null; n = bot.core.pollNotice()) {
			told |= n.sound().equals("trophy");
		}
		assertTrue(told, "and Minecraft was told");

		// thirty of them: the newest two dozen stand on the shelves, the ledger has them all
		for (int i = s.trophies.size(); i < 30; i++) {
			s.trophies.add(new SaveGame.Trophy("x" + i, "Number " + i, "cup_gold", "Hub", bot.platform.clock));
		}
		bot.settle();
		s.world.lucky.clear();
		go(bot, "home");
		List<SaveGame.Trophy> shown = new ArrayList<>();
		for (Entity e : bot.level().entities) {
			if (e instanceof TrophyShelf t) {
				assertTrue(t.trophies.size() <= TrophyShelf.HOLDS);
				shown.addAll(t.trophies);
			}
		}
		assertEquals(s.trophies.subList(6, 30), shown);
		// the first few stand beside the hearth, not in the corner under the hero's plate
		TrophyShelf first = bot.level().entities.stream().filter(e -> e instanceof TrophyShelf t && t.trophies.contains(s.trophies.get(6)))
				.map(e -> (TrophyShelf) e).findFirst().orElseThrow();
		assertTrue(first.x > 5 * 16, "at " + first.x);
		use(bot, spot(bot, "shelf"));
		assertTrue(bot.top() instanceof TrophyScene);
		assertEquals("30", s.world.marks.get("shelf.seen"));
		bot.press(Button.BACK);
		bot.ticks(20);
		bot.press(Button.BACK);
		bot.settle();
	}

	@Test
	void theHouseHasADoorBothWays() throws Exception {
		GameBot bot = story(10);
		go(bot, "hearthstead");
		WorldScene.Spot door = bot.world().spotsForTest().stream().filter(s -> s.id().equals("home_door")).findFirst().orElseThrow();
		use(bot, door);
		bot.settle();
		assertEquals("home", bot.region());
		assertTrue(bot.world().region().indoors());
		// on the map it is still Hearthstead, and the house has no pin of its own
		MapScene map = new MapScene(bot.game, bot.world());
		assertEquals(0, map.page());
		assertTrue(Regions.all().stream().noneMatch(r -> r.id().equals("home")));
		assertEquals("hearthstead", bot.world().region().shownAs());
		// everything in it answers
		for (String id : List.of("desk", "music_box", "hat_stand", "tea", "bed")) {
			WorldScene.Spot s = bot.world().spotsForTest().stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
			use(bot, s);
			assertTrue(bot.top() != bot.world(), id + " does something");
			bot.settle();
			while (bot.top() != bot.world()) {
				bot.press(Button.BACK);
				bot.ticks(3);
			}
		}
		// and out again
		var way = WorldScene.map("home").things("exit").get(0);
		bot.place(way.x() * 16 + 24, way.y() * 16 - 12, Actor.DOWN);
		bot.ticks(60);
		bot.game.input().setHeld(Button.DOWN, true);
		bot.ticks(60);
		bot.game.input().setHeld(Button.DOWN, false);
		bot.settle();
		assertEquals("hearthstead", bot.region());
		assertTrue(Math.hypot(bot.level().hero.x - (16 * 16 + 8), bot.level().hero.y - (11 * 16 + 14)) < 24, "right outside the door");
	}

	// --- gossip --------------------------------------------------------------------------------------

	@Test
	void theTownTalksAboutYourDay() throws Exception {
		GameBot bot = story(10);
		SaveGame s = bot.save();
		long day = bot.game.day();
		List<String> quiet = Gossip.today(s, day, bot.platform.clock);
		assertTrue(quiet.size() >= 3, "there's always the weather");
		for (int i = 0; i < 80; i++) {
			bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FISHING, 25, 1, 10));
		}
		bot.core.inject(new SbEvent.GoldenGoblin(Island.DWARVEN_MINES));
		bot.core.inject(new SbEvent.Death(Island.HUB, "fell into the void."));
		bot.core.inject(new SbEvent.PetOut(Island.HUB, "Bee"));
		s.world.marks.put("statue", "3");
		List<String> lines = Gossip.today(s, day, bot.platform.clock);
		String all = String.join(" ", lines);
		assertTrue(all.contains("80 fish") && all.contains("Golden Goblin") && all.contains("void") && all.contains("Bee") && all.contains("bronze"), all);
		assertEquals(lines, Gossip.today(s, day, bot.platform.clock), "the same all day");
		assertEquals(lines.size(), new HashSet<>(lines).size(), "nobody says the same thing twice");
		for (String l : lines) {
			noDashes(l);
			assertTrue(l.length() < 90, "short enough for a bubble: " + l);
		}
		// overheard on the square, one voice at a time
		go(bot, "lanternvale");
		bot.place(29 * 16, 23 * 16, Actor.DOWN);
		Set<String> heard = new TreeSet<>();
		for (int i = 0; i < 60 * 60; i++) {
			bot.tick();
			int talking = 0;
			for (Entity e : bot.level().entities) {
				if (e instanceof Npc n && n.saying()) {
					talking++;
					heard.add(n.said());
				}
			}
			assertTrue(talking <= 1, "they take turns");
		}
		assertTrue(heard.size() >= 3 && lines.containsAll(heard), "heard " + heard);
	}

	// --- the statue ------------------------------------------------------------------------------------

	@Test
	void theStatueGrowsAndNeverShrinks() throws Exception {
		assertEquals(0, Statue.tier(999_999));
		assertEquals(1, Statue.tier(1_000_000));
		assertEquals(2, Statue.tier(10_000_000));
		assertEquals(3, Statue.tier(999_999_999));
		assertEquals(4, Statue.tier(5_000_000_000L));
		GameBot bot = story(10);
		SaveGame s = bot.save();
		go(bot, "lanternvale");
		assertNotNull(bot.level().propNear("spare_plinth", 33 * 16, 12 * 16, 40), "an empty plinth to begin with");
		use(bot, spot(bot, "statue"));
		assertTrue(bot.top() instanceof SignScene);
		bot.settle();
		bot.core.inject(new SbEvent.Coins(Island.HUB, 12_345_678));
		bot.ticks(40);
		assertEquals(2, Statue.standing(s));
		assertNotNull(bot.level().propNear("hero_statue_2", 33 * 16, 12 * 16, 40), "swapped while standing there");
		assertNull(bot.level().propNear("spare_plinth", 33 * 16, 12 * 16, 40));
		assertEquals("2", s.world.marks.get("statue.seen"), "and it had its moment");
		assertTrue(bot.audio.sounds.containsKey("unveil"));
		bot.core.inject(new SbEvent.Coins(Island.HUB, 12));
		bot.ticks(40);
		assertEquals(2, Statue.standing(s), "spending it all doesn't take the statue down");
		assertEquals(2, Statue.standing(reread(s)));
		for (int t = 1; t <= 4; t++) {
			noDashes(Statue.plaque(t, "Wren"));
			noDashes(Statue.news(t));
			assertTrue(Statue.plaque(t, "Wren").contains("Wren"));
		}
	}

	// --- little graves -----------------------------------------------------------------------------------

	@Test
	void everyFallGetsAStone() throws Exception {
		GameBot bot = story(10);
		SaveGame s = bot.save();
		go(bot, "ossuary");
		assertNull(spot(bot, "grave"));
		String[] falls = {"fell into the void.", "were killed by Zombie Villager and became a ghost.", "burned to death.",
				"were slain by Sven Packmaster.", "drowned.", "suffocated in a wall.", "fell from a high place.", "died.", "burned to death in lava.",
				"were killed by Voidgloom Seraph.", "were killed by a Very Long Named Monster Of The Deepest Deep."};
		Set<String> texts = new HashSet<>();
		for (String f : falls) {
			bot.core.inject(new SbEvent.Death(Island.DUNGEON, f));
			bot.platform.advance(61_000);
		}
		assertEquals(falls.length, s.graves.size());
		for (SaveGame.Grave g : s.graves) {
			String e = Graves.epitaph(g);
			noDashes(e);
			assertEquals(e, Graves.epitaph(g), "written once, never changed");
			texts.add(e);
		}
		assertTrue(texts.size() >= 9, "they don't all say the same: " + texts);
		assertEquals("Zombie Villager", Graves.killer(falls[1]));
		assertEquals("Sven Packmaster", Graves.killer(falls[3]));
		assertEquals("", Graves.killer(falls[0]));
		assertTrue(Graves.killer(falls[10]).length() <= 26);
		bot.ticks(40);
		assertEquals(falls.length, bot.world().spotsForTest().stream().filter(x -> x.type().equals("grave")).count(), "they turn up while you watch");
		for (int i = 0; i < 5; i++) {
			bot.core.inject(new SbEvent.Death(Island.HUB, "died."));
			bot.platform.advance(61_000);
		}
		bot.ticks(40);
		assertEquals(Graves.KEPT, s.graves.size(), "a dozen plots");
		assertEquals(falls.length + 5, s.stats.get("deaths"), "but every one is counted");
		assertEquals(s.graves, reread(s).graves);
		use(bot, spot(bot, "grave"));
		assertTrue(bot.top() instanceof SignScene);
		bot.settle();
		Diary.Day d = s.diary.peek(bot.game.day());
		assertTrue(d.get("deaths") > 0, "the shadow wrote it down too");
	}

	// --- hats --------------------------------------------------------------------------------------------

	@Test
	void everyHatFitsEveryPicture() {
		Atlas atlas = Atlas.load();
		assertEquals(16, Hats.all().size());
		int festive = 0;
		for (Hats.Hat h : Hats.all()) {
			for (String view : List.of("d", "u", "l", "r")) {
				for (int i = 0; i < 2; i++) {
					assertTrue(atlas.has("hat." + h.id() + "." + view + i), h.id() + " from " + view);
				}
			}
			assertTrue(atlas.has("hat." + h.id() + ".big"), h.id() + " in portraits");
			assertTrue(h.price() >= 100 && h.price() <= 500);
			noDashes(h.blurb());
			festive += h.festival() == null ? 0 : 1;
		}
		assertEquals(4, festive, "one for each festival");
	}

	@Test
	void hatsAreBoughtOnceAndWornAnywhere() throws Exception {
		GameBot bot = story(10);
		SaveGame s = bot.save();
		s.hero.glimmers = 500;
		// not a festival day, whatever the sky thinks it is
		int y = SkyCalendar.at(bot.platform.clock).year() + 1;
		bot.platform.clock = SkyCalendar.start(y, SkyCalendar.EARLY_SPRING, 25);
		while (!Festival.active(bot.platform.clock, ZONE).isEmpty()) {
			bot.platform.clock += SkyCalendar.DAY;
		}
		List<Hats.Hat> plain = Hats.onSale(s, bot.platform.clock, ZONE);
		assertEquals(12, plain.size(), "festival hats stay under the counter");
		HatScene stall = new HatScene(bot.game, true);
		bot.game.push(stall);
		bot.ticks(12);
		bot.press(Button.CONFIRM);
		assertEquals("crown", s.hero.look.hat, "bought and on");
		assertTrue(Hats.owned(s, "crown"));
		assertEquals(350, s.hero.glimmers);
		bot.press(Button.CONFIRM);
		assertEquals("", s.hero.look.hat, "again takes it off");
		assertEquals(350, s.hero.glimmers, "and costs nothing");
		bot.press(Button.CONFIRM);
		for (int i = 0; i < 11; i++) {
			bot.press(Button.DOWN);
		}
		bot.press(Button.CONFIRM);
		assertFalse(Hats.owned(s, "lamplighter"), "too dear for now");
		assertEquals("crown", s.hero.look.hat);
		bot.press(Button.BACK);
		bot.ticks(2);
		// it stays on: in the save, in every frame of the hero, on a friend's screen
		assertEquals("crown", reread(s).hero.look.hat);
		SaveGame.Look seen = PartnerCard.decode(PartnerCard.encode(s, bot.core.quests, null)).look();
		assertEquals("crown", seen.hat);
		for (String frame : List.of("idled0", "walkl2", "atkr1", "rolld1", "hurtu0", "yawnd1", "sitd0", "dozed1", "sit", "sleep")) {
			Hero.paint(new ImageCanvas(bot.game.atlas(), 64, 64), bot.game, s.hero.look, frame, 32, 48, 1, 255, 0);
		}
		s.hero.look.hat = "no_such_hat";
		bot.ticks(3);
		s.hero.look.hat = "crown";
		// festival hats: on sale while it is on, yours for good afterwards
		bot.platform.clock = SkyCalendar.start(y + 1, SkyCalendar.AUTUMN, 20);
		assertTrue(Hats.onSale(s, bot.platform.clock, ZONE).stream().anyMatch(h -> h.id().equals("pumpkin")));
		s.world.flags.add("hat.pumpkin");
		assertTrue(Hats.onSale(s, SkyCalendar.start(y, SkyCalendar.EARLY_SPRING, 25), ZONE).stream().anyMatch(h -> h.id().equals("pumpkin")));
		// the stall in town opens it, and Toque talks
		bot.platform.clock = SkyCalendar.start(y, SkyCalendar.EARLY_SPRING, 25);
		go(bot, "lanternvale");
		WorldScene.Spot hats = bot.world().spotsForTest().stream().filter(x -> x.id().equals("hat_stall")).findFirst().orElseThrow();
		use(bot, hats);
		for (int i = 0; i < 40 && !(bot.top() instanceof HatScene); i++) {
			bot.press(Button.CONFIRM);
			bot.ticks(4);
		}
		assertTrue(bot.top() instanceof HatScene, "a sign the first time, then the hats");
		bot.press(Button.BACK);
		bot.settle();
	}

	// --- the songbook -------------------------------------------------------------------------------------

	@Test
	void theSongbookKnowsEveryTune() throws Exception {
		Set<String> made = new TreeSet<>();
		try (var in = KeepsakesTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			Matcher m = Pattern.compile("\"music\\.([a-z0-9_]+)\"\\s*:").matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			while (m.find()) {
				made.add(m.group(1));
			}
		}
		Set<String> listed = new TreeSet<>();
		Set<String> titles = new HashSet<>();
		for (Songs.Song s : Songs.all()) {
			listed.add(s.track());
			assertTrue(titles.add(s.title()), "two songs called " + s.title());
			noDashes(s.title());
			noDashes(s.where());
		}
		assertEquals(made, listed, "every piece of music is in the book, and nothing else");
	}

	@Test
	void songsAreHeardThenPlayedBack() throws Exception {
		GameBot bot = story(20);
		go(bot, "haybarrow");
		assertEquals("fields", bot.audio.playing);
		assertTrue(bot.core.songs().contains("fields"));
		assertFalse(bot.core.songs().contains("boss"));
		// a boss fight has its own music
		bot.world().startArena(new BossArena("thresher", ""));
		for (int i = 0; i < 400 && !bot.world().inArena(); i++) {
			bot.tick();
		}
		assertEquals("boss", bot.audio.playing, "the fight brings its own tune");
		assertTrue(bot.core.songs().contains("boss"));
		bot.world().arena().forfeit(bot.world());
		bot.ticks(3);
		assertEquals("fields", bot.audio.playing, "and hands it back");
		// the book: an old save has heard the places it has been to
		SaveGame s = bot.save();
		s.world.visited.add("mirefen");
		Set<String> known = Songs.known(bot.core.songs(), s);
		assertTrue(known.containsAll(Set.of("title", "fields", "mire", "boss")));
		assertFalse(known.contains("ending"));
		MenuScene menu = new MenuScene(bot.game, bot.world(), MenuScene.Tab.SONGS);
		bot.game.push(menu);
		bot.ticks(3);
		bot.press(Button.CONFIRM);
		assertEquals("title", bot.audio.playing, "the first song in the book");
		bot.press(Button.BACK);
		bot.ticks(30);
		assertEquals("title", bot.audio.playing, "it stays on while walking about");
		go(bot, "lanternvale");
		assertEquals("town", bot.audio.playing, "until the hero goes somewhere else");
		// with the music off nothing plays, and nothing counts as heard
		bot.game.settings().musicLevel = 0;
		go(bot, "starfall");
		assertNull(bot.audio.playing);
		assertFalse(bot.core.songs().contains("starfall"));
		bot.game.settings().musicLevel = 2;
		bot.core.saveActive(true);
		bot.restart();
		assertTrue(bot.core.songs().contains("fields") && bot.core.songs().contains("boss"), "the book belongs to the account");
	}

	// --- the bestiary -----------------------------------------------------------------------------------------

	@Test
	void everyFoeHasALineAndAPicture() {
		Atlas atlas = Atlas.load();
		Set<String> lines = new HashSet<>();
		Set<String> onPages = new HashSet<>();
		for (Bestiary.Page p : Bestiary.pages()) {
			assertTrue(p.foes().size() <= 4, p.region().name() + " fits on a page");
			for (String foe : p.foes()) {
				assertTrue(Bestiary.hasLine(foe), foe + " has nothing said about it");
				if (onPages.add(foe)) {
					assertTrue(lines.add(Bestiary.line(foe)), "said twice: " + Bestiary.line(foe));
				}
				noDashes(Bestiary.line(foe));
				assertTrue(Bestiary.line(foe).length() <= 60, Bestiary.line(foe));
				assertTrue(atlas.has(Enemies.get(foe).sprite() + ".l.0") && atlas.has(Enemies.get(foe).sprite() + ".l.1"), foe);
			}
		}
		for (RegionDef r : Regions.all()) {
			for (String foe : r.foes()) {
				assertTrue(onPages.contains(foe), foe + " is on a page");
			}
		}
		for (String c : Bestiary.CHARMS) {
			assertTrue(Items.exists(c));
		}
	}

	@Test
	void fullPagesPayOnceAndTeachYouSomething() throws Exception {
		GameBot bot = story(20);
		SaveGame s = bot.save();
		Bestiary.Page first = Bestiary.pages().get(0);
		long before = s.hero.glimmers;
		assertEquals(1f, Bestiary.edge(s, first.foes().get(0)), 0);
		for (String foe : first.foes()) {
			assertEquals(0, bot.game.fillPages(), "not yet");
			s.stats.add("kills." + foe, 1);
		}
		assertEquals(1, bot.game.fillPages());
		assertEquals(before + Bestiary.PAGE_GLIMMERS, s.hero.glimmers);
		assertEquals(0, bot.game.fillPages(), "paid once");
		assertEquals(1 + Bestiary.EDGE, Bestiary.edge(s, first.foes().get(0)), 1e-6);
		// fill the rest: the milestones bring their charms
		for (Bestiary.Page p : Bestiary.pages()) {
			for (String foe : p.foes()) {
				s.stats.counters.putIfAbsent("kills." + foe, 1L);
			}
		}
		assertEquals(Bestiary.pages().size() - 1, bot.game.fillPages(), "an old save gets all of it at once");
		for (String c : Bestiary.CHARMS) {
			assertEquals(1, s.hero.count(c), c);
		}
		// a real fight counts too
		GameBot b2 = story(12);
		b2.world().startArena(new dev.softwarevault.lanternbound.game.arena.PatrolArena("lanternvale", 0));
		b2.settle();
		long kills = b2.save().stats.counters.keySet().stream().filter(k -> k.startsWith("kills.")).count();
		assertTrue(kills > 0, "beaten foes are counted by name");
	}

	// --- idling ------------------------------------------------------------------------------------------------

	@Test
	void theHeroFindsSomethingToDo() throws Exception {
		GameBot bot = story(10);
		go(bot, "hearthstead");
		bot.place(27 * 16, 15 * 16, Actor.DOWN);
		Hero h = bot.level().hero;
		float x = h.x;
		float y = h.y;
		List<String> poses = new ArrayList<>();
		boolean leaned = false;
		for (int i = 0; i < 60 * 45; i++) {
			bot.tick();
			if (h.pose != null) {
				String kind = h.pose.replaceAll("[0-9]$", "");
				if (poses.isEmpty() || !poses.get(poses.size() - 1).equals(kind)) {
					poses.add(kind);
				}
			}
			leaned |= Math.abs(h.poseX) > 5;
			assertEquals(x, h.x, "it is all for show");
			assertEquals(y, h.y, "it is all for show");
		}
		assertEquals("yawnd", poses.get(0));
		assertTrue(leaned, "ran after the firefly");
		assertTrue(poses.contains("sitd"));
		assertEquals("dozed", poses.get(poses.size() - 1));
		assertTrue(bot.audio.sounds.containsKey("yawn"));
		// one key and they are up
		bot.game.input().setHeld(Button.RIGHT, true);
		bot.ticks(3);
		bot.game.input().setHeld(Button.RIGHT, false);
		assertNull(h.pose);
		assertEquals(0f, h.poseX, 0);
		assertTrue(h.x > x);
		// not in the middle of a talk
		bot.world().runScript("talk_toque");
		bot.ticks(60 * 12);
		assertNull(h.pose, "nobody yawns at a person who is talking");
		bot.settle();
	}

	// --- rematches ------------------------------------------------------------------------------------------------

	@Test
	void theBellCallsThemBack() throws Exception {
		SaveGame s = new SaveGame();
		assertTrue(Rematch.beaten(s).isEmpty());
		s.world.flags.add("boss.sexton");
		s.world.flags.add("boss.vigil");
		assertEquals(List.of("sexton", "vigil"), Rematch.beaten(s).stream().map(BossDef::id).toList());
		for (BossDef b : Bosses.all()) {
			assertTrue(Rematch.timed(b.id()), b.id() + " has medal times of its own");
			assertTrue(Rematch.target(b, Rematch.GOLD) < Rematch.target(b, Rematch.SILVER) && Rematch.target(b, Rematch.SILVER) < Rematch.target(b, Rematch.BRONZE));
			assertTrue(Rematch.level(b, 80) >= 80, "nobody comes back weaker than the hero");
			assertEquals(Math.max(3, b.level() <= 0 ? 5 : b.level()), Rematch.level(b, 3));
		}
		BossDef sexton = Bosses.get("sexton");
		assertEquals(0, Rematch.medal(sexton, 0));
		assertEquals(Rematch.GOLD, Rematch.medal(sexton, 1000));
		assertEquals(0, Rematch.medal(sexton, 3_600_000));
		assertEquals("1:04.2", Rematch.time(64_250));
		assertEquals("0:09.9", Rematch.time(9_999));
		assertTrue(Rematch.record(s, "sexton", 50_000));
		assertFalse(Rematch.record(s, "sexton", 60_000));
		assertTrue(Rematch.record(s, "sexton", 40_000));
		assertEquals(40_000, Rematch.best(reread(s), "sexton"));
		s.hero.level = 40;
		long full = Rematch.exp(s, 100);
		for (int i = 0; i < Rematch.PAID; i++) {
			assertEquals(full, Rematch.exp(s, 100));
			Rematch.count(s, 100);
		}
		assertTrue(Rematch.exp(s, 100) < full / 5, "after a few it is for the medal");
		assertEquals(full, Rematch.exp(s, 101), "and tomorrow is another day");

		// the real thing, rung from the bell
		GameBot bot = story(30);
		SaveGame me = bot.save();
		BossBalanceTest.gearUp(me, 30);
		me.world.flags.add("boss.sexton");
		me.world.flags.add("bell.known");
		go(bot, "lanternvale");
		WorldScene.Spot bell = bot.world().spotsForTest().stream().filter(x -> x.id().equals("rematch_bell")).findFirst().orElseThrow();
		use(bot, bell);
		bot.ticks(12);
		assertTrue(bot.top() instanceof RematchScene);
		Set<String> flags = new HashSet<>(me.world.flags);
		bot.press(Button.CONFIRM);
		for (int i = 0; i < 400 && !bot.world().inArena(); i++) {
			bot.tick();
		}
		assertTrue(bot.world().arena() instanceof BossArena a && a.isRematch());
		assertEquals("boss", bot.audio.playing);
		bot.letHeroFall = false;
		bot.game.settings().autoCombat = true;
		for (int i = 0; i < 60 * 60 * 5 && !(bot.top() instanceof ResultsScene); i++) {
			bot.level().hero.hp = bot.level().hero.maxHp;
			bot.tick();
		}
		assertTrue(bot.top() instanceof ResultsScene, "beaten again");
		assertTrue(Rematch.best(me, "sexton") > 3_000, "with a time on the board");
		assertEquals(1, me.stats.get("rematches"));
		assertEquals(flags, new HashSet<>(me.world.flags), "and the story none the wiser");
		bot.ticks(200);
		for (int i = 0; i < 30 && !(bot.top() instanceof RematchScene); i++) {
			bot.press(Button.CONFIRM);
			bot.ticks(10);
		}
		assertTrue(bot.top() instanceof RematchScene, "back at the board");
		assertEquals("lanternvale", bot.region());
		bot.press(Button.BACK);
		bot.settle();
	}

	// --- postcards ---------------------------------------------------------------------------------------------------

	@Test
	void pngsComeBackTheWayTheyWent() throws Exception {
		int w = 37;
		int h = 19;
		int[] px = new int[w * h];
		for (int i = 0; i < px.length; i++) {
			px[i] = 0xFF000000 | i * 7919 & 0xFFFFFF;
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		Png.write(out, px, w, h, 3);
		BufferedImage back = ImageIO.read(new ByteArrayInputStream(out.toByteArray()));
		assertEquals(w * 3, back.getWidth());
		assertEquals(h * 3, back.getHeight());
		for (int y = 0; y < h * 3; y++) {
			for (int x = 0; x < w * 3; x++) {
				assertEquals(px[y / 3 * w + x / 3], back.getRGB(x, y));
			}
		}
		// the reader against Java's own, on every page of the real atlas
		Atlas atlas = Atlas.load();
		for (int p = 0; p < atlas.pageCount(); p++) {
			String file = "/assets/lanternbound/textures/atlas/" + atlas.pageFile(p);
			BufferedImage want;
			try (var in = KeepsakesTest.class.getResourceAsStream(file)) {
				want = ImageIO.read(in);
			}
			int[] rows = {0};
			int[] wrong = {0};
			try (var in = KeepsakesTest.class.getResourceAsStream(file)) {
				Png.read(in, (y, row) -> {
					rows[0]++;
					for (int x = 0; x < want.getWidth(); x++) {
						int c = (row[x * 4 + 3] & 255) << 24 | (row[x * 4] & 255) << 16 | (row[x * 4 + 1] & 255) << 8 | row[x * 4 + 2] & 255;
						if (c != want.getRGB(x, y)) {
							wrong[0]++;
						}
					}
				});
			}
			assertEquals(want.getHeight(), rows[0]);
			assertEquals(0, wrong[0], "page " + p);
		}
		for (byte[] bad : new byte[][] {{}, "not a picture at all".getBytes(StandardCharsets.UTF_8), java.util.Arrays.copyOf(out.toByteArray(), 60)}) {
			try {
				Png.read(new ByteArrayInputStream(bad), (y, row) -> {
				});
				assertTrue(false, "read nonsense");
			} catch (IOException expected) {
				// told apart from a picture
			}
		}
	}

	@Test
	void aPostcardShowsTheViewAndNothingElse() throws Exception {
		GameBot bot = story(10);
		go(bot, "whisperwood");
		bot.ticks(20);
		int w = bot.game.viewWidth();
		int h = bot.game.viewHeight();
		Path dir = bot.platform.pictureDir();
		bot.press(Button.PHOTO);
		assertTrue(bot.audio.sounds.containsKey("shutter"));
		assertEquals(1, bot.save().stats.get("postcards"));
		for (int i = 0; i < 400 && !(Files.isDirectory(dir) && bot.world().cardTime > 0); i++) {
			Thread.sleep(10);
			bot.tick();
		}
		assertTrue(bot.world().cardNote.contains("saved"), "said so: " + bot.world().cardNote + " " + bot.platform.warnings);
		Path file;
		try (var files = Files.list(dir)) {
			file = files.findFirst().orElseThrow();
		}
		assertTrue(file.getFileName().toString().matches("postcard_whisperwood_\\d{4}-\\d\\d-\\d\\d_\\d\\d\\.\\d\\d\\.\\d\\d\\.png"), file.toString());
		BufferedImage card = ImageIO.read(file.toFile());
		assertEquals((w + 20) * 3, card.getWidth());
		assertEquals((h + 52) * 3, card.getHeight());
		// a second one right away gets a name of its own
		bot.ticks(60);
		bot.press(Button.PHOTO);
		for (int i = 0; i < 400; i++) {
			try (var files = Files.list(dir)) {
				if (files.count() == 2) {
					break;
				}
			}
			Thread.sleep(10);
			bot.tick();
		}
		try (var files = Files.list(dir)) {
			assertEquals(2, files.count());
		}
		// the painter does what the screen does: the same frame through both, side by side
		Level lv = bot.level();
		ImageCanvas screen = new ImageCanvas(bot.game.atlas(), w, h);
		lv.render(screen, 1);
		var sketch = new dev.softwarevault.lanternbound.game.gfx.Sketch();
		sketch.frameAt(0, 0, w, h);
		lv.render(sketch, 1);
		int[] painted = sketch.paint(bot.game.atlas(), w, h);
		int off = 0;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int a = screen.image().getRGB(x, y);
				int b = painted[y * w + x];
				int d = Math.max(Math.abs((a >> 16 & 255) - (b >> 16 & 255)), Math.max(Math.abs((a >> 8 & 255) - (b >> 8 & 255)), Math.abs((a & 255) - (b & 255))));
				if (d > 6) {
					off++;
				}
			}
		}
		assertTrue(off < w * h / 200, off + " of " + w * h + " pixels differ");
	}

	// --- the story's birthday --------------------------------------------------------------------------------------------

	private static long at(int y, int m, int d, int hour) {
		return LocalDateTime.of(y, m, d, hour, 0).atZone(ZONE).toInstant().toEpochMilli();
	}

	@Test
	void birthdaysComeOnceAYear() {
		SaveGame s = new SaveGame();
		s.created = at(2026, 7, 14, 21);
		assertFalse(Birthday.today(s, at(2026, 7, 14, 22), ZONE), "the first day is not a birthday yet");
		assertEquals(1, Birthday.age(s, at(2027, 7, 14, 0), ZONE));
		assertEquals(1, Birthday.age(s, at(2027, 7, 14, 23), ZONE), "all day");
		assertEquals(0, Birthday.age(s, at(2027, 7, 15, 0), ZONE));
		assertEquals(5, Birthday.age(s, at(2031, 7, 14, 12), ZONE));
		s.created = at(2028, 2, 29, 12);
		assertEquals(1, Birthday.age(s, at(2029, 2, 28, 12), ZONE), "a leap day story keeps the 28th");
		assertEquals(0, Birthday.age(s, at(2029, 3, 1, 12), ZONE));
		assertEquals(4, Birthday.age(s, at(2032, 2, 29, 12), ZONE), "and the 29th when there is one");
		assertEquals(0, Birthday.age(s, at(2032, 2, 28, 12), ZONE));
		s.created = 0;
		assertFalse(Birthday.today(s, at(2032, 2, 28, 12), ZONE), "a save from before dates were kept");
		for (String t : Birthday.TOASTS) {
			noDashes(t);
		}
	}

	@Test
	void thereIsCake() throws Exception {
		GameBot bot = story(10);
		SaveGame s = bot.save();
		s.world.visited.addAll(Set.of("lanternvale", "haybarrow", "whisperwood", "mirefen", "cinder"));
		s.created = bot.platform.clock;
		LocalDate born = java.time.Instant.ofEpochMilli(s.created).atZone(ZONE).toLocalDate();
		go(bot, "hearthstead");
		assertFalse(bot.world().partying());
		assertNull(spot(bot, "cake"));
		// a year later, to the day
		bot.platform.clock = born.plusYears(1).atTime(18, 0).atZone(ZONE).toInstant().toEpochMilli();
		bot.ticks(40);
		assertTrue(bot.world().partying(), "it starts while you stand there");
		List<Npc> guests = new ArrayList<>();
		for (Entity e : bot.level().entities) {
			if (e instanceof Npc n && !n.hidden && !List.of("odile", "pip", "hollis", "sun").contains(n.def.id())) {
				guests.add(n);
			}
		}
		assertTrue(guests.size() >= 4 && guests.size() <= Birthday.MAX_GUESTS, guests.size() + " guests");
		assertEquals(guests.size(), guests.stream().map(n -> n.def.id()).distinct().count(), "nobody comes twice");
		for (Npc n : guests) {
			assertFalse(bot.level().blocked(n.x, n.y - 1, 2, false), n.def.name() + " stands on the grass");
			assertTrue(Npcs.exists(n.def.id()));
		}
		// they toast, they don't start their own stories
		Npc g = guests.get(0);
		float[] beside = bot.level().nearestFree(g.x, g.y + 13, 5);
		bot.place(beside[0], beside[1], Actor.UP);
		bot.tick();
		assertEquals(g, bot.world().focus());
		bot.press(Button.INTERACT);
		bot.tick();
		assertTrue(bot.top() == bot.world(), "no talk box");
		assertTrue(g.saying());
		// the present, once a year
		use(bot, spot(bot, "cake"));
		assertEquals(1, s.hero.count("story_candle"));
		assertTrue(bot.audio.sounds.containsKey("party_horn"));
		int bread = s.hero.count("honey_bread");
		use(bot, spot(bot, "cake"));
		assertTrue(bot.top() instanceof SignScene, "seconds are only cake");
		assertEquals(bread, s.hero.count("honey_bread"));
		bot.settle();
		// midnight: everybody goes home
		bot.platform.clock = born.plusYears(1).plusDays(1).atTime(0, 5).atZone(ZONE).toInstant().toEpochMilli();
		bot.ticks(60);
		assertFalse(bot.world().partying());
		assertNull(spot(bot, "cake"));
		assertTrue(bot.level().entities.stream().noneMatch(guests::contains));
		// next year there are glimmers in it
		bot.platform.clock = born.plusYears(2).atTime(9, 0).atZone(ZONE).toInstant().toEpochMilli();
		go(bot, "hearthstead");
		long before = s.hero.glimmers;
		use(bot, spot(bot, "cake"));
		assertEquals(1, s.hero.count("story_candle"), "only ever one candle");
		assertEquals(before + 300, s.hero.glimmers);
	}

	// --- the calm screen and large letters -----------------------------------------------------------------------------------

	@Test
	void aCalmScreenHoldsStill() throws Exception {
		GameBot bot = story(10);
		go(bot, "hearthstead");
		bot.ticks(60);
		Level lv = bot.level();
		float still = lv.camera.viewX(1);
		lv.camera.shake(9);
		bot.ticks(3);
		boolean moved = lv.camera.viewX(1) != still || lv.camera.viewY(1) != lv.camera.y;
		assertTrue(moved, "it shakes by default");
		bot.ticks(60);
		assertFalse(lv.blink(0.05f, 20) && lv.blink(0.1f, 20), "warnings blink");
		assertEquals(0xE0FFFFFF, lv.soften(0xE0FFFFFF));
		bot.game.settings().calm = true;
		bot.ticks(2);
		lv.camera.shake(9);
		bot.ticks(1);
		assertEquals(lv.camera.x, lv.camera.viewX(1), 0);
		assertEquals(lv.camera.y, lv.camera.viewY(1), 0);
		for (float t = 0; t < 1; t += 0.03f) {
			assertTrue(lv.blink(t, 14), "a warning stays on");
		}
		assertTrue(lv.soften(0xE0FFFFFF) >>> 24 < 0x60);
		// the older setting on its own keeps fights still too now
		bot.game.settings().calm = false;
		bot.game.settings().screenShake = false;
		bot.ticks(1);
		lv.camera.shake(9);
		bot.ticks(1);
		assertEquals(lv.camera.x, lv.camera.viewX(1), 0);
		// all of them survive a restart
		var set = bot.game.settings();
		set.calm = true;
		set.bigText = true;
		set.petFollows = false;
		set.save();
		Settings back = Settings.load(bot.platform.dataDir());
		assertTrue(back.calm && back.bigText && !back.petFollows && !back.screenShake);
	}

	@Test
	void largeLettersLoseNoWords() throws Exception {
		GameBot bot = story(10);
		go(bot, "lanternvale");
		bot.game.settings().bigText = true;
		// every page of a long talk, read off the screen in large letters
		bot.world().runScript("home_tea_two");
		bot.ticks(2);
		DialogScene d = (DialogScene) bot.top();
		String full = d.line().text();
		StringBuilder read = new StringBuilder();
		for (int guard = 0; guard < 40 && bot.top() == d && d.line() != null && d.line().text().equals(full); guard++) {
			bot.press(Button.CONFIRM);
			for (String l : d.shownLines()) {
				read.append(l).append(' ');
				assertTrue(new Font(bot.game.atlas()).width(l) * 2 <= bot.game.viewWidth(), "fits: " + l);
			}
			bot.press(Button.CONFIRM);
		}
		assertEquals(full.replaceAll("\\s+", " ").trim(), read.toString().replaceAll("\\s+", " ").trim());
		bot.settle();
	}

	@Test
	void olderSavesKnowNothingOfAllThis() {
		Map<String, Object> old = new SaveGame().toJson();
		old.remove("trophies");
		old.remove("graves");
		SaveGame s = SaveGame.fromJson(Json.parseObject(Json.write(old)));
		assertTrue(s.trophies.isEmpty() && s.graves.isEmpty());
		assertEquals("", s.hero.look.hat);
		assertEquals(0, Statue.standing(s));
	}

	// --- the post, the pin and Odile's notes ----------------------------------------------------------------------

	@Test
	void theGooseBringsOneLetterADay() throws Exception {
		GameBot bot = story(40);
		PlaythroughTest.afterTheMorning(bot);
		SaveGame s = bot.save();
		s.quests.active.clear();
		go(bot, "lanternvale");
		assertNull(bot.person("goose"), "no Postmistress yet");
		for (Sagas.Saga saga : Sagas.big()) {
			s.world.flags.add(saga.over);
			saga.parts.forEach(p -> s.world.flags.add("done." + p.quest()));
		}
		s.world.flags.add("goose.named");
		Set<String> had = new HashSet<>();
		long glimmers = s.hero.glimmers;
		int gifts = 0;
		int everybody = DailyPost.all().size();
		for (int day = 0; day < everybody + 3; day++) {
			go(bot, "lanternvale");
			Npc goose = bot.person("goose");
			assertEquals("post", goose.marker, "there's something in her bag on day " + day);
			assertEquals(DailyPost.today(s, bot.world().story(), bot.game.day()), DailyPost.today(s, bot.world().story(), bot.game.day()));
			DailyPost.Letter l = DailyPost.today(s, bot.world().story(), bot.game.day());
			assertEquals(day < everybody, had.add(l.id()), l.id() + " comes once until everybody has written");
			int before = l.gift().isEmpty() || l.gift().equals("glimmers") ? 0 : s.hero.count(l.gift());
			bot.talkTo("goose");
			bot.settle();
			if (!l.gift().isEmpty() && !l.gift().equals("glimmers")) {
				assertEquals(before + l.count(), s.hero.count(l.gift()), l.id() + " came with something");
				gifts++;
			}
			assertEquals("", bot.person("goose").marker, "one a day");
			assertTrue(bot.world().story().flag("daily.post"));
			bot.platform.clock += 86_400_000L;
		}
		assertEquals(everybody, DailyPost.read(s).size());
		assertEquals(everybody, DailyPost.read(reread(s)).size(), "the shoebox is saved");
		assertTrue(gifts > 12 && s.hero.glimmers > glimmers, "now and then there's something in it");
		// all of them can be read again at home
		go(bot, "home");
		WorldScene.Spot box = bot.world().spotsForTest().stream().filter(x -> x.id().equals("shoebox")).findFirst().orElseThrow();
		use(bot, box);
		for (int i = 0; i < 40 && !(bot.top() instanceof BookScene); i++) {
			bot.press(Button.CONFIRM);
			bot.ticks(20);
		}
		assertTrue(bot.top() instanceof BookScene, "the shoebox opens");
		bot.settle();
	}

	@Test
	void thereIsOnePin() throws Exception {
		GameBot bot = story(20);
		SaveGame s = bot.save();
		s.quests.active.clear();
		for (String id : List.of("lv_market", "lv_wizard", "sc_steady")) {
			s.quests.accept(bot.core.quests.get(id), Sky.unknown(), bot.game.now());
		}
		assertEquals("lv_market", s.quests.shown().get(0).id);
		MenuScene log = new MenuScene(bot.game, bot.world(), MenuScene.Tab.QUESTS);
		bot.game.push(log);
		bot.ticks(5);
		bot.press(Button.DOWN);
		bot.press(Button.DOWN);
		assertEquals("sc_steady", log.selectedQuest());
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.DOWN);
		bot.press(Button.CONFIRM);
		bot.ticks(3);
		assertTrue(s.quests.active.get(2).pinned);
		assertEquals("sc_steady", s.quests.shown().get(0).id, "it comes first");
		assertEquals("sc_steady", log.selectedQuest(), "and it is still the one that's picked");
		assertEquals("lv_market", s.quests.active.get(0).id, "the list itself keeps its order");
		assertTrue(reread(s).quests.shown().get(0).pinned);
		// another one: the first loses its pin
		s.quests.pin(s.quests.active.get(1));
		assertEquals(List.of("lv_wizard", "lv_market", "sc_steady"), s.quests.shown().stream().map(q -> q.id).toList());
		assertEquals(1, s.quests.active.stream().filter(q -> q.pinned).count());
		s.quests.pin(s.quests.active.get(1));
		assertEquals(0, s.quests.active.stream().filter(q -> q.pinned).count(), "and out it comes");
		bot.settle();
	}

	@Test
	void whoeverComesBackGetsTheNotes() throws Exception {
		GameBot bot = story(20);
		SaveGame s = bot.save();
		s.world.flags.add("done.st_first_echo");
		s.world.flags.add("ch2.done");
		s.world.chapter = 3;
		bot.settle();
		bot.game.toTitle();
		bot.tick();
		bot.platform.clock += 86_400_000L;
		bot.continueStory(0);
		s = bot.save();
		bot.game.toTitle();
		bot.tick();
		assertEquals(0, WelcomeBack.days(s, bot.platform.clock + 3 * 86_400_000L));
		assertEquals(9, WelcomeBack.days(s, bot.platform.clock + 9 * 86_400_000L + 5000));
		// echoes that come in while nobody is here don't count as being here
		bot.platform.clock += 12 * 86_400_000L;
		bot.core.inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 50, 5, 10));
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.CONFIRM);
		for (int i = 0; i < 30 && !(bot.top() instanceof BookScene); i++) {
			bot.tick();
		}
		assertTrue(bot.top() instanceof BookScene, "Odile has written it down, but there is only " + bot.top());
		bot.settle();
		assertTrue(bot.top() == bot.world());
		// and only once
		bot.game.toTitle();
		bot.tick();
		bot.press(Button.CONFIRM);
		bot.tick();
		bot.press(Button.CONFIRM);
		bot.ticks(20);
		assertFalse(bot.top() instanceof BookScene);
	}
}
