package dev.softwarevault.lanternbound.game.look;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.look.SkinPainter.Outfit;
import dev.softwarevault.lanternbound.game.look.SkinPainter.Part;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** The hero wears what the skin shows: hair, skin, eyes, shirt, trousers, shoes and an accent. */
class SkinTonesTest {
	private static final Outfit PLAIN = new Outfit(0xFF8B3A1E, 0xFFE0AC80, 0xFF3355AA, 0xFF2E8B57, 0xFF3A4A8A, 0xFF5A3A22);
	private static final int GOLD = 0xFFF6B93B;

	private static int[] read(SkinPainter p) {
		return SkinTones.of(p.image());
	}

	private static void near(int expected, int actual, String what) {
		float d = Oklab.distance(Oklab.of(expected), Oklab.of(actual));
		assertTrue(d < 0.03f, what + ": expected about " + hex(expected) + " but got " + hex(actual) + " (off by " + d + ")");
	}

	private static String hex(int c) {
		return String.format("#%06x", c & 0xFFFFFF);
	}

	private static float lightness(int c) {
		return Oklab.of(c)[0];
	}

	@Test
	void readsEveryPartOfAPlainOutfit() {
		int[] t = read(SkinPainter.person(PLAIN, false, false, 1));
		near(PLAIN.skin(), t[HeroLook.SKIN], "skin");
		near(PLAIN.hair(), t[HeroLook.HAIR], "hair");
		near(PLAIN.shirt(), t[HeroLook.CLOAK], "shirt");
		near(PLAIN.pants(), t[HeroLook.LEGS], "trousers");
		near(PLAIN.shoes(), t[HeroLook.BOOTS], "shoes");
		near(PLAIN.eyes(), t[HeroLook.EYES], "eyes");
		assertEquals(GOLD, t[HeroLook.SCARF], "nothing else in the outfit, so the scarf stays lantern gold");
		for (int c : t) {
			assertEquals(0xFF, c >>> 24, "every colour is opaque");
		}
	}

	@Test
	void everySkinFormatReadsTheSame() {
		int[] wide = read(SkinPainter.person(PLAIN, false, false, 1));
		assertArrayEquals(wide, read(SkinPainter.person(PLAIN, false, true, 1)), "slim arms");
		assertArrayEquals(wide, read(SkinPainter.person(PLAIN, true, false, 1)), "old 64x32 skins");
		assertArrayEquals(wide, read(SkinPainter.person(PLAIN, false, false, 2)), "HD skins");
		assertArrayEquals(wide, read(SkinPainter.person(PLAIN, true, true, 4)), "old HD skins with slim arms");
	}

	@Test
	void shadesOfOneShirtStayOneColourAndReadLit() {
		int light = 0xFF4FA3D9;
		SkinPainter p = SkinPainter.person(PLAIN, false, false, 1);
		for (Part part : new Part[] {Part.BODY, Part.ARM_RIGHT, Part.ARM_LEFT}) {
			p.sides(part, 0, 3, light).sides(part, 3, 6, SkinPainter.shade(light, 0.88f)).sides(part, 6, 9, SkinPainter.shade(light, 0.76f));
		}
		int cloak = read(p)[HeroLook.CLOAK];
		assertTrue(lightness(cloak) > lightness(SkinPainter.shade(light, 0.88f)) - 0.01f, "the lit side, not the average: " + hex(cloak));
		near(light, cloak, "the shirt as it looks in the light");
	}

	@Test
	void longHairOverTheBackIsNotTheShirt() {
		SkinPainter p = SkinPainter.person(PLAIN, false, false, 1);
		p.fill(32, 20, 8, 12, PLAIN.hair());       // all of the body's back
		p.fill(20, 20, 1, 9, PLAIN.hair());        // and a lock over each shoulder
		p.fill(27, 20, 1, 9, PLAIN.hair());
		near(PLAIN.shirt(), read(p)[HeroLook.CLOAK], "shirt");
	}

	@Test
	void aShirtTheColourOfTheHairStaysThatColour() {
		Outfit same = new Outfit(0xFF2B2B33, 0xFFE0AC80, 0xFF3355AA, 0xFF2B2B33, 0xFF6A4A2A, 0xFF1E1E1E);
		int[] t = read(SkinPainter.person(same, false, false, 1));
		assertTrue(Oklab.distance(Oklab.of(t[HeroLook.CLOAK]), Oklab.of(t[HeroLook.HAIR])) < 0.05f,
				"all in black: " + hex(t[HeroLook.CLOAK]) + " / " + hex(t[HeroLook.HAIR]));
	}

	@Test
	void eyesStandOutEvenWhenCloseToTheSkin() {
		Outfit dark = new Outfit(0xFF1C1210, 0xFF4A3426, 0xFF3A2618, 0xFFC7871A, 0xFFA24D4B, 0xFF3A3633);
		int[] t = read(SkinPainter.person(dark, false, false, 1));
		assertTrue(lightness(t[HeroLook.EYES]) <= lightness(t[HeroLook.SKIN]) - 0.15f,
				"eyes " + hex(t[HeroLook.EYES]) + " on skin " + hex(t[HeroLook.SKIN]));
	}

	@Test
	void theWhitesOfTheEyesAreNotTheEyeColour() {
		SkinPainter p = SkinPainter.person(PLAIN, false, false, 1);
		p.facePixel(2, 4, 0xFFF4F4F4).facePixel(5, 4, 0xFFF4F4F4);
		int eyes = read(p)[HeroLook.EYES];
		assertTrue(lightness(eyes) < 0.45f, "dark eyes when the skin only has whites: " + hex(eyes));
	}

	@Test
	void aFringeOverTheEyesDoesNotFoolIt() {
		SkinPainter p = SkinPainter.person(PLAIN, false, false, 1);
		p.face(2, 3, PLAIN.hair());
		p.facePixel(0, 3, PLAIN.hair()).facePixel(7, 3, PLAIN.hair());
		near(PLAIN.eyes(), read(p)[HeroLook.EYES], "eyes below a long fringe");
	}

	@Test
	void aStripeOnTheShirtBecomesTheScarf() {
		int red = 0xFFC8323C;
		SkinPainter p = SkinPainter.person(PLAIN, false, false, 1);
		p.fill(23, 20, 2, 9, red);
		int[] t = read(p);
		near(PLAIN.shirt(), t[HeroLook.CLOAK], "the shirt is still the shirt");
		near(red, t[HeroLook.SCARF], "accent");
	}

	@Test
	void aGoldShirtGetsADifferentScarf() {
		Outfit gold = new Outfit(0xFF2B1A12, 0xFFE0AC80, 0xFF3355AA, 0xFFE0A63A, 0xFF3A4A8A, 0xFF5A3A22);
		int[] t = read(SkinPainter.person(gold, false, false, 1));
		assertNotEquals(GOLD, t[HeroLook.SCARF]);
		assertTrue(SkinTones.apart(Oklab.of(t[HeroLook.SCARF]), Oklab.of(t[HeroLook.CLOAK])) >= 0.15f, "the scarf stands out from the shirt");
	}

	@Test
	void noShoesOfTheirOwnMeansDarkerTrousers() {
		Outfit barefoot = new Outfit(0xFF8B3A1E, 0xFFE0AC80, 0xFF3355AA, 0xFF2E8B57, 0xFF4F6FB0, 0xFF4F6FB0);
		int[] t = read(SkinPainter.person(barefoot, false, false, 1));
		assertTrue(lightness(t[HeroLook.BOOTS]) < lightness(t[HeroLook.LEGS]) - 0.08f, "boots still show");
	}

	@Test
	void hatsAndJacketsOnTheSecondLayerCount() {
		int hat = 0xFFB02E2E;
		int jacket = 0xFF6B6B6B;
		SkinPainter p = SkinPainter.person(PLAIN, false, false, 1);
		p.fill(40, 0, 8, 8, hat).fill(32, 8, 32, 2, hat);
		for (Part part : new Part[] {Part.BODY, Part.ARM_RIGHT, Part.ARM_LEFT}) {
			p.overlayFront(part, 0, 9, jacket);
		}
		p.fill(32, 36, 8, 9, jacket);
		int[] t = read(p);
		near(hat, t[HeroLook.HAIR], "a hat on top");
		near(jacket, t[HeroLook.CLOAK], "a jacket over the shirt");
	}

	@Test
	void anOldSkinWithASolidHatAreaIgnoresIt() {
		SkinPainter p = SkinPainter.person(PLAIN, true, false, 1);
		int[] clean = read(p);
		p.fill(32, 0, 32, 16, 0xFFFF00FF);
		assertArrayEquals(clean, read(p), "Minecraft ignores a fully solid hat on old skins, and so does the hero");
	}

	@Test
	void anEmptySkinStillGivesSevenColours() {
		int[] t = SkinTones.of(new SkinImage(64, 64, new int[64 * 64], false));
		assertEquals(HeroLook.PARTS, t.length);
		for (int c : t) {
			assertEquals(0xFF, c >>> 24);
		}
	}

	@Test
	void readingIsQuick() {
		SkinImage img = SkinPainter.person(PLAIN, false, false, 1).image();
		for (int i = 0; i < 20; i++) {
			SkinTones.of(img);
		}
		long t0 = System.nanoTime();
		for (int i = 0; i < 50; i++) {
			SkinTones.of(img);
		}
		long each = (System.nanoTime() - t0) / 50;
		assertTrue(each < 5_000_000, "about a millisecond, not " + each / 1000 + " microseconds");
	}

	@Test
	void coloursSurviveBeingWrittenDown() {
		int[] t = read(SkinPainter.person(PLAIN, false, false, 1));
		assertArrayEquals(t, HeroLook.read(HeroLook.write(t)));
		assertNull(HeroLook.read(""));
		assertNull(HeroLook.read("ffffff ffffff"), "too few");
		assertNull(HeroLook.read("ffffff ffffff ffffff ffffff ffffff ffffff zzzzzz"), "not colours");
		assertNull(HeroLook.read("ffffff ffffff ffffff ffffff ffffff ffffff ffffff ffffff"), "too many");
	}

	@Test
	void eachLookWearsTheRightColours() {
		int[] mine = read(SkinPainter.person(PLAIN, false, false, 1));
		int[] kept = mine.clone();
		kept[HeroLook.CLOAK] = 0xFF123456;
		SaveGame.Look look = new SaveGame.Look();
		look.ownSkin = true;
		assertEquals(mine[HeroLook.CLOAK], HeroLook.tone(look, HeroLook.CLOAK, mine), "your own skin");
		assertEquals(Hero.CLOAK[look.cloak], HeroLook.tone(look, HeroLook.CLOAK, null), "the picked colours until the skin is read");
		look.tones = kept;
		assertEquals(0xFF123456, HeroLook.tone(look, HeroLook.CLOAK, null), "kept colours until the skin is read");
		look.ownSkin = false;
		assertEquals(0xFF123456, HeroLook.tone(look, HeroLook.CLOAK, mine), "a friend's colours stay theirs");
		look.tones = null;
		assertEquals(Hero.HAIR[look.hair], HeroLook.tone(look, HeroLook.HAIR, mine), "picked colours");
		assertEquals(HeroLook.DEFAULT[HeroLook.SCARF], HeroLook.tone(look, HeroLook.SCARF, mine), "lantern-gold scarf");
	}
}
