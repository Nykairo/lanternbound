package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.content.Bestiary;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** What a piece of gear does, in numbers and in plain words, next to what the hero wears now. */
final class Gear {
	private static final int LINE = 10;
	private static final String[] NAMES = {"ATK", "DEF", "HP", "CRIT", "SPD", "SPARK"};
	private static final String[] UNITS = {"", "", "", "%", "%", ""};

	private Gear() {
	}

	/** The power some gear has on top of its numbers, or "" for plain things. */
	static String power(ItemDef d) {
		float p = d.power();
		int percent = Math.round(p * 100);
		return switch (d.effect()) {
			case BURN -> "Hits burn for " + Math.round(p * Hero.BURN_TICKS * Hero.BURN_SHARE * 100) + "% more";
			case LIFESTEAL -> "Heals " + percent + "% of your damage";
			case REGEN -> "Mends " + plain(p) + "% HP a second";
			case MAGNET -> "Pulls loot from " + plain(1 + p) + "x as far";
			case FORTUNE -> "Foes pay " + percent + "% more";
			case COOLDOWN -> "Skills are back " + percent + "% sooner";
			case REACH -> "Reaches " + Math.round(p / Hero.REACH * 100) + "% further";
			case SWING -> "Swings " + percent + "% faster";
			case KNOCKBACK -> "Pushes " + percent + "% harder";
			case DODGE -> "Rolls are back " + percent + "% sooner";
			default -> "";
		};
	}

	/** 3 rather than 3.0, but 1.5 as it is. */
	static String plain(float n) {
		return n == Math.round(n) ? Integer.toString(Math.round(n)) : Float.toString(Math.round(n * 10) / 10f);
	}

	/** Where to find a material: the first place on the road whose foes drop it, once the hero knows the way there. */
	static String source(SaveGame save, String material) {
		for (Bestiary.Page p : Bestiary.pages()) {
			for (String foe : p.foes()) {
				if (Enemies.get(foe).drop().equals(material)) {
					String name = p.region().name();
					return !save.world.unlocked.contains(p.region().id()) ? "from further down the road"
							: "patrol " + (name.startsWith("The ") ? "the " + name.substring(4) : name);
				}
			}
		}
		return "";
	}

	/** What is worn where this would go. Nothing for charms, which have two places, and for things nobody wears. */
	private static ItemDef worn(SaveGame.Hero h, ItemDef d) {
		return switch (d.type()) {
			case WEAPON -> Items.get(h.weapon);
			case ARMOR -> Items.get(h.armor);
			default -> null;
		};
	}

	private static int[] numbers(ItemDef d) {
		return d == null ? new int[NAMES.length] : new int[] {d.atk(), d.def(), d.hp(), d.crit(), d.speed(), d.spark()};
	}

	/** How much more this is than what is worn now, going by the number that counts for it. 0 for charms. */
	static int better(SaveGame.Hero h, ItemDef d) {
		ItemDef now = worn(h, d);
		return now == null ? 0 : d.atk() + d.def() - now.atk() - now.def();
	}

	/** Marks a row of a list, left of whatever stands at its right end, if the thing in it is an upgrade that can be worn now. */
	static void mark(Canvas g, SaveGame.Hero h, ItemDef d, float right, float y) {
		if (d.level() <= h.level && better(h, d) > 0) {
			arrow(g, right - 9, y + 2, true);
		}
	}

	/** A little arrow, up and green or down and red, 5 pixels wide. */
	static void arrow(Canvas g, float x, float y, boolean up) {
		for (int i = 0; i < 3; i++) {
			g.rect(x + 2 - i, y + (up ? i : 2 - i), 1 + 2 * i, 1, up ? Colors.GREEN_LIGHT : Colors.RED_LIGHT);
		}
	}

	/**
	 * Writes what an item gives into a column: every number with how much more or less that is than what is worn
	 * now, then its power, then the level it asks for if the hero isn't there yet. Returns the height it took.
	 */
	static int draw(Canvas g, Font f, SaveGame.Hero h, ItemDef d, int x, int y, int w) {
		if (!d.equippable()) {
			return 0;
		}
		ItemDef now = worn(h, d);
		int[] mine = numbers(d);
		int[] theirs = numbers(now);
		int row = 0;
		int at = 0;
		for (int i = 0; i < mine.length; i++) {
			int more = now == null ? 0 : mine[i] - theirs[i];
			if (mine[i] == 0 && more == 0) {
				continue;
			}
			String text = NAMES[i] + " +" + mine[i] + UNITS[i];
			String by = more == 0 ? "" : Integer.toString(Math.abs(more));
			int wide = f.width(text) + (more == 0 ? 0 : 10 + f.width(by));
			if (at > 0 && at + wide > w) {
				at = 0;
				row++;
			}
			f.draw(g, text, x + at, y + row * LINE, Colors.TEXT);
			if (more != 0) {
				int ax = x + at + f.width(text) + 3;
				arrow(g, ax, y + row * LINE + 2, more > 0);
				f.draw(g, by, ax + 7, y + row * LINE, more > 0 ? Colors.GREEN_LIGHT : Colors.RED_LIGHT);
			}
			at += wide + 9;
		}
		row += at > 0 ? 1 : 0;
		String power = power(d);
		if (!power.isEmpty()) {
			f.draw(g, power, x, y + row * LINE, Colors.TEAL);
			row++;
		}
		if (d.level() > h.level) {
			f.draw(g, "Needs level " + d.level(), x, y + row * LINE, Colors.ORANGE);
			row++;
		}
		return row == 0 ? 0 : row * LINE + 3;
	}
}
