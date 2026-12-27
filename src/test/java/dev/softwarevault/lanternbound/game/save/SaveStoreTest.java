package dev.softwarevault.lanternbound.game.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.util.Json;

/** Saves belong to one Minecraft account, survive crashes, and refuse to be edited by hand. */
class SaveStoreTest {
	private static final UUID ME = UUID.fromString("11111111-2222-4333-8444-555555555555");
	private static final UUID SOMEONE = UUID.fromString("99999999-8888-4777-8666-555555555555");

	private final List<Throwable> errors = new ArrayList<>();

	private static SaveGame make(int slot, UUID owner, String name, long glimmers) {
		SaveGame s = new SaveGame();
		s.slot = slot;
		s.owner = owner;
		s.ownerName = "Tester";
		s.hero.name = name;
		s.hero.glimmers = glimmers;
		s.hero.level = 7;
		s.world.flags.add("pro.started");
		s.world.unlocked.add("hearthstead");
		s.hero.give("honey_bread", 3);
		return s;
	}

	@Test
	void savesComeBackExactly() throws Exception {
		Path dir = Files.createTempDirectory("lb-store");
		SaveStore store = new SaveStore(dir, ME, errors::add);
		SaveGame s = make(0, ME, "Wren", 1234);
		store.saveNow(s);
		SaveStore.Loaded l = store.load(0);
		assertEquals(SaveStore.Status.OK, l.status(), l.detail());
		assertEquals(Json.write(s.toJson()), Json.write(l.save().toJson()), "every field survives a round trip");
		assertEquals(SaveStore.Status.EMPTY, store.load(1).status(), "slots don't bleed into each other");
		store.close();
		assertTrue(errors.isEmpty(), errors.toString());
	}

	@Test
	@SuppressWarnings("unchecked")
	void heroesFromBeforeSkinsCountedWearTheSkinButPartnersAndMemorialsDoNot() {
		SaveGame s = make(0, ME, "Wren", 10);
		s.coop = new SaveGame.Coop();
		Map<String, Object> m = s.toJson();
		// saves written before skins counted have no "ownSkin" at all
		((Map<String, Object>) ((Map<String, Object>) m.get("hero")).get("look")).remove("ownSkin");
		Map<String, Object> partner = (Map<String, Object>) ((Map<String, Object>) m.get("coop")).get("partner");
		((Map<String, Object>) partner.get("look")).remove("ownSkin");
		SaveGame back = SaveGame.fromJson(m);
		assertTrue(back.hero.look.ownSkin, "the hero starts wearing the player's skin");
		assertTrue(!back.coop.partner.look.ownSkin, "a partner never wears the player's skin");
		m.put("retired", true);
		assertTrue(!SaveGame.fromJson(m).hero.look.ownSkin, "a hero who retired long ago keeps the colours they were remembered in");

		back.hero.look.ownSkin = false;
		back.hero.look.tones = new int[] {0xFF111111, 0xFF222222, 0xFF333333, 0xFF444444, 0xFF555555, 0xFF666666, 0xFF777777, 0};
		SaveGame again = SaveGame.fromJson(back.toJson());
		assertTrue(!again.hero.look.ownSkin);
		assertEquals(java.util.Arrays.toString(back.hero.look.tones), java.util.Arrays.toString(again.hero.look.tones), "kept colours survive");
	}

	@Test
	void anotherAccountCannotUseMySave() throws Exception {
		Path dir = Files.createTempDirectory("lb-store");
		SaveStore mine = new SaveStore(dir, ME, errors::add);
		mine.saveNow(make(0, ME, "Wren", 10));
		SaveStore theirs = new SaveStore(dir, SOMEONE, errors::add);
		assertEquals(SaveStore.Status.EMPTY, theirs.load(0).status(), "each account has its own folder");
		// copy my save into their folder by hand
		Files.createDirectories(theirs.folder());
		Files.copy(mine.folder().resolve("slot0.lbs"), theirs.folder().resolve("slot0.lbs"));
		assertEquals(SaveStore.Status.WRONG_ACCOUNT, theirs.load(0).status());
		// even rewriting the owner inside doesn't help, the signature is keyed to the account
		String text = Files.readString(theirs.folder().resolve("slot0.lbs"), StandardCharsets.UTF_8);
		Files.writeString(theirs.folder().resolve("slot0.lbs"), text.replace(ME.toString(), SOMEONE.toString()), StandardCharsets.UTF_8);
		assertEquals(SaveStore.Status.DAMAGED, theirs.load(0).status());
		mine.close();
		theirs.close();
	}

	@Test
	void handEditsAreCaughtAndTheBackupWins() throws Exception {
		Path dir = Files.createTempDirectory("lb-store");
		SaveStore store = new SaveStore(dir, ME, errors::add);
		store.saveNow(make(2, ME, "Wren", 100));
		store.saveNow(make(2, ME, "Wren", 200));
		Path f = store.folder().resolve("slot2.lbs");
		assertTrue(Files.exists(store.folder().resolve("slot2.lbs.bak1")), "the older save was kept as a backup");
		String text = Files.readString(f, StandardCharsets.UTF_8);
		String edited = text.replaceFirst("(\"glimmers\"\\s*:\\s*)200", "$1999999");
		assertTrue(!edited.equals(text), "the test managed to edit the file");
		Files.writeString(f, edited, StandardCharsets.UTF_8);
		SaveStore.Loaded l = store.load(2);
		assertEquals(SaveStore.Status.RECOVERED, l.status(), l.detail());
		assertEquals(100, l.save().hero.glimmers, "the last good version came back");

		// a file cut off half way (power loss) also falls back
		Files.writeString(f, text.substring(0, text.length() / 2), StandardCharsets.UTF_8);
		assertEquals(SaveStore.Status.RECOVERED, store.load(2).status());

		// garbage with no backups left is reported, not loaded
		store.delete(2);
		store.flush();
		Files.createDirectories(store.folder());
		Files.writeString(f, "hello", StandardCharsets.UTF_8);
		assertEquals(SaveStore.Status.DAMAGED, store.load(2).status());
		store.close();
	}

	@Test
	void aSaveStillWaitingInLineNeverLandsOnANewerOne() throws Exception {
		Path dir = Files.createTempDirectory("lb-store");
		SaveStore store = new SaveStore(dir, ME, errors::add);
		SaveGame s = make(1, ME, "Wren", 0);
		for (int i = 1; i <= 200; i++) {
			s.hero.glimmers = i;
			store.saveAsync(s);
		}
		s.hero.glimmers = 5000;
		store.saveNow(s);
		store.flush();
		assertEquals(5000, store.load(1).save().hero.glimmers);
		store.close();
		assertTrue(errors.isEmpty(), errors.toString());
	}

	@Test
	void backgroundWritesFinishAndDeleteCleansUp() throws Exception {
		Path dir = Files.createTempDirectory("lb-store");
		SaveStore store = new SaveStore(dir, ME, errors::add);
		SaveGame s = make(1, ME, "Wren", 0);
		for (int i = 1; i <= 50; i++) {
			s.hero.glimmers = i;
			store.saveAsync(s);
		}
		store.flush();
		SaveStore.Loaded l = store.load(1);
		assertEquals(SaveStore.Status.OK, l.status());
		assertEquals(50, l.save().hero.glimmers, "the last write wins");
		store.delete(1);
		store.flush();
		assertEquals(SaveStore.Status.EMPTY, store.load(1).status());
		try (var files = Files.list(store.folder())) {
			assertTrue(files.noneMatch(p -> p.getFileName().toString().startsWith("slot1")), "no backups left behind");
		}
		store.close();
		assertTrue(errors.isEmpty(), errors.toString());
	}
}
