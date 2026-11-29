package dev.softwarevault.lanternbound.game.look;

import java.util.Locale;

import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The seven colours a hero is drawn with, and where each one comes from: the player's own
 * Minecraft skin, colours kept from someone else's skin, or the palette picked at the start.
 */
public final class HeroLook {
	public static final int SKIN = 0;
	public static final int HAIR = 1;
	public static final int CLOAK = 2;
	public static final int LEGS = 3;
	public static final int BOOTS = 4;
	public static final int SCARF = 5;
	public static final int EYES = 6;
	/** Fully transparent when there is none. */
	public static final int BEARD = 7;
	public static final int PARTS = 8;

	/** Sprite layer of each part. */
	public static final String[] LAYER = {"skin", "hair", "cloak", "legs", "boots", "scarf", "eyes", "beard"};
	/** The order the layers go down in; "body" (outline, mouth, belt, lantern, sword) comes last. */
	public static final int[] DRAW_ORDER = {SKIN, CLOAK, HAIR, BEARD, LEGS, BOOTS, SCARF, EYES};

	/**
	 * What the parts a palette look cannot pick are painted with: navy trousers, brown boots,
	 * a lantern-gold scarf, no beard.
	 */
	static final int[] DEFAULT = {0xFFF2C9A5, 0xFF8A4F2D, 0xFF3B7FBF, 0xFF2E3152, 0xFF5D3527, 0xFFF6B93B, 0xFF231A33, 0};

	private HeroLook() {
	}

	/**
	 * The colour of one part. {@code mine} holds the colours of the player's own skin, or null
	 * while they are not known yet.
	 */
	public static int tone(SaveGame.Look look, int part, int[] mine) {
		int[] from = look.ownSkin && mine != null ? mine : look.tones;
		if (from != null) {
			return from[part];
		}
		return switch (part) {
			case SKIN -> Hero.SKIN[Math.floorMod(look.skin, Hero.SKIN.length)];
			case HAIR -> Hero.HAIR[Math.floorMod(look.hair, Hero.HAIR.length)];
			case CLOAK -> Hero.CLOAK[Math.floorMod(look.cloak, Hero.CLOAK.length)];
			default -> DEFAULT[part];
		};
	}

	/** All seven colours as they would be drawn right now. */
	public static int[] resolve(SaveGame.Look look, int[] mine) {
		int[] out = new int[PARTS];
		for (int i = 0; i < PARTS; i++) {
			out[i] = tone(look, i, mine);
		}
		return out;
	}

	/** "f2c9a5 8a4f2d ... -" for save files and partner cards; "-" is a part that is not there. */
	public static String write(int[] tones) {
		StringBuilder sb = new StringBuilder();
		for (int t : tones) {
			if (sb.length() > 0) {
				sb.append(' ');
			}
			sb.append(t >>> 24 == 0 ? "-" : String.format(Locale.ROOT, "%06x", t & 0xFFFFFF));
		}
		return sb.toString();
	}

	/**
	 * The reverse of {@link #write}; null for anything else. Seven colours (written before
	 * beards counted) read as no beard.
	 */
	public static int[] read(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		String[] parts = text.trim().split("\\s+");
		if (parts.length != PARTS && parts.length != PARTS - 1) {
			return null;
		}
		int[] out = new int[PARTS];
		for (int i = 0; i < parts.length; i++) {
			if (parts[i].equals("-")) {
				out[i] = 0;
			} else if (parts[i].matches("[0-9a-fA-F]{6}")) {
				out[i] = 0xFF000000 | Integer.parseInt(parts[i], 16);
			} else {
				return null;
			}
		}
		return out;
	}
}
