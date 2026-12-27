package dev.softwarevault.lanternbound.game;

import dev.softwarevault.lanternbound.game.quest.Sky;
import dev.softwarevault.lanternbound.game.skyblock.SkyGear;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;
import dev.softwarevault.lanternbound.game.skyblock.Skill;

/** Pretend SkyBlock players for the tests, from the first day to somebody who has everything. */
public final class Skies {
	private Skies() {
	}

	public static Sky of(SkyProfile me) {
		return new Sky(me, true, -1, 0);
	}

	/** Tells the game everything there is to know about one of these players, the way the tracker and the SkyBlock API would. */
	static void teach(Core core, SkyProfile from) {
		SkyProfile me = core.skyProfile();
		for (Skill s : Skill.values()) {
			me.read(s, from.skill(s), from.maxed(s));
		}
		for (Slayer s : Slayer.values()) {
			me.slayer(s, from.slayer(s));
			me.beat(s, from.beaten(s));
		}
		for (Stat s : Stat.values()) {
			me.set(s, from.stat(s));
		}
		for (SkyGear.Kind k : SkyGear.Kind.values()) {
			me.wears(k, from.gear(k));
		}
	}

	/** Every main skill at the same level, as far as it goes. */
	public static SkyProfile skills(SkyProfile p, int level) {
		for (Skill s : Skill.MAIN) {
			int l = Math.min(level, s.cap);
			p.read(s, l, l >= s.cap);
		}
		return p;
	}

	private static void slayers(SkyProfile p, int level) {
		for (Slayer s : Slayer.values()) {
			p.slayer(s, level);
		}
	}

	/** Somebody who made their island an hour ago. */
	public static SkyProfile beginner() {
		SkyProfile p = new SkyProfile();
		skills(p, 0);
		p.read(Skill.FARMING, 3, false);
		p.read(Skill.COMBAT, 2, false);
		p.read(Skill.MINING, 4, false);
		p.set(Stat.SKYBLOCK, 2);
		p.set(Stat.CATACOMBS, 0);
		slayers(p, 0);
		return p;
	}

	/** A few weeks in: past the End, first dungeons, first slayers. */
	public static SkyProfile early() {
		SkyProfile p = skills(new SkyProfile(), 14);
		p.read(Skill.COMBAT, 17, false);
		p.read(Skill.MINING, 15, false);
		p.set(Stat.SKYBLOCK, 38);
		p.set(Stat.CATACOMBS, 4);
		p.set(Stat.MOUNTAIN, 2);
		p.set(Stat.POWER, 120);
		p.slayer(Slayer.ZOMBIE, 3);
		p.slayer(Slayer.SPIDER, 1);
		p.slayer(Slayer.WOLF, 0);
		p.slayer(Slayer.ENDERMAN, 0);
		p.slayer(Slayer.BLAZE, 0);
		p.wears(SkyGear.Kind.FIGHT, new SkyGear.Best(28, "Hardened Diamond"));
		return p;
	}

	/** Months in: the Crimson Isle, the middle floors, most slayers at tier IV. */
	public static SkyProfile middle() {
		SkyProfile p = skills(new SkyProfile(), 30);
		p.read(Skill.COMBAT, 36, false);
		p.read(Skill.FISHING, 22, false);
		p.set(Stat.SKYBLOCK, 140);
		p.set(Stat.CATACOMBS, 24);
		p.set(Stat.MOUNTAIN, 6);
		p.set(Stat.FOREST, 3);
		p.set(Stat.POWER, 620);
		p.set(Stat.REPUTATION, 2400);
		slayers(p, 5);
		p.slayer(Slayer.VAMPIRE, 2);
		p.wears(SkyGear.Kind.FIGHT, new SkyGear.Best(56, "Superior Dragon Armor"));
		return p;
	}

	/** Every skill, slayer and dungeon level there is, and the best things money can't buy. */
	public static SkyProfile everything() {
		SkyProfile p = skills(new SkyProfile(), 60);
		p.set(Stat.SKYBLOCK, 480);
		p.set(Stat.CATACOMBS, 50);
		p.set(Stat.MOUNTAIN, 10);
		p.set(Stat.FOREST, 8);
		p.set(Stat.POWER, 1900);
		p.set(Stat.REPUTATION, 24_000);
		p.set(Stat.ENIGMA_ALL, 52);
		p.set(Stat.ENIGMA, 52);
		slayers(p, 9);
		for (SkyGear.Kind k : SkyGear.Kind.values()) {
			p.wears(k, new SkyGear.Best(97, "Infernal " + k.label));
		}
		return p;
	}
}
