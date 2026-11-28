package dev.softwarevault.lanternbound.game.combat;

import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** Derived numbers for a hero: level curve plus whatever they're wearing. */
public final class HeroStats {
	public static final int MAX_LEVEL = 50;
	public static final int PATROL_LEVEL = 3;

	public int level;
	public int maxHp;
	public int atk;
	public int def;
	/** percent */
	public int crit;
	/** percent bonus */
	public int speed;
	public int maxSpark;
	public float burn;
	public float lifesteal;
	public float regen;
	public float magnet;
	public float fortune;
	public float cooldown;
	public float reach;
	public float swing;
	public float knockback;
	public float dodge;

	public static long expToNext(int level) {
		if (level >= MAX_LEVEL) {
			return Long.MAX_VALUE;
		}
		return Math.round(60 + 6.5 * Math.pow(level, 1.45));
	}

	/** Total experience needed to reach a level from level 1. */
	public static long totalExpFor(int level) {
		long total = 0;
		for (int l = 1; l < level; l++) {
			total += expToNext(l);
		}
		return total;
	}

	public static HeroStats of(SaveGame.Hero hero) {
		HeroStats s = new HeroStats();
		int l = Math.max(1, Math.min(MAX_LEVEL, hero.level));
		s.level = l;
		s.maxHp = 60 + 14 * (l - 1);
		s.atk = 8 + 2 * (l - 1);
		s.def = 2 + (l - 1);
		s.crit = 5;
		s.maxSpark = 100;
		s.add(Items.get(hero.weapon), l);
		s.add(Items.get(hero.armor), l);
		s.add(Items.get(hero.charm1), l);
		if (!hero.charm2.equals(hero.charm1)) {
			s.add(Items.get(hero.charm2), l);
		}
		return s;
	}

	private void add(ItemDef item, int level) {
		if (item == null || !item.equippable() || item.level() > level) {
			return;
		}
		atk += item.atk();
		def += item.def();
		maxHp += item.hp();
		crit += item.crit();
		speed += item.speed();
		maxSpark += item.spark();
		switch (item.effect()) {
			case BURN -> burn += item.power();
			case LIFESTEAL -> lifesteal += item.power();
			case REGEN -> regen += item.power();
			case MAGNET -> magnet += item.power();
			case FORTUNE -> fortune += item.power();
			case COOLDOWN -> cooldown += item.power();
			case REACH -> reach += item.power();
			case SWING -> swing += item.power();
			case KNOCKBACK -> knockback += item.power();
			case DODGE -> dodge += item.power();
			default -> {
			}
		}
	}

	/** Skills unlock with level; index 0..3 matches the skill keys. */
	public static int skillLevel(int skill) {
		return switch (skill) {
			case 0 -> 4;
			case 1 -> 10;
			case 2 -> 18;
			default -> 40;
		};
	}

	public static boolean hasSkill(int level, int skill) {
		return level >= skillLevel(skill);
	}
}
