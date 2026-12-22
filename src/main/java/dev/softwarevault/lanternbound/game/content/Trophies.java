package dev.softwarevault.lanternbound.game.content;

import java.util.Locale;

import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;

/**
 * The big moments up in SkyBlock that earn a place on the shelf at home: very rare drops and
 * pet drops, a first dragon, a first Kuudra of each tier, a first S+ on each floor, the top
 * slayer tiers, mythic catches, diamond trophy fish and skills reaching 50 and 60. Each thing
 * only ever gets one trophy.
 */
public final class Trophies {
	/** How many stand on the shelves at once; older ones stay in the ledger beside them. */
	public static final int ON_SHELVES = 24;

	private static final String[] KUUDRA = {"", "Basic", "Hot", "Burning", "Fiery", "Infernal"};
	private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};

	private Trophies() {
	}

	/** The trophy this event earns, or null for none (or one the shelf already has). */
	public static SaveGame.Trophy earned(SaveGame save, SbEvent e, long now) {
		SaveGame.Trophy t = make(e, now);
		if (t == null || has(save, t.key())) {
			return null;
		}
		return t;
	}

	public static boolean has(SaveGame save, String key) {
		for (SaveGame.Trophy t : save.trophies) {
			if (t.key().equals(key)) {
				return true;
			}
		}
		return false;
	}

	private static SaveGame.Trophy make(SbEvent e, long now) {
		String where = e.island() == Island.UNKNOWN ? "" : e.island().label;
		switch (e) {
			case SbEvent.RareDrop r -> {
				int tier = Lucky.tier(r);
				String name = Lucky.fullName(r.text());
				if (tier < 2 || name.equals("something rare")) {
					return null;
				}
				String icon = r.tier() == 0 ? "egg" : switch (tier) {
					case 2 -> "cup_silver";
					case 3 -> "cup_gold";
					default -> "gem";
				};
				return new SaveGame.Trophy("drop." + name.toLowerCase(Locale.ROOT), name, icon, where, now);
			}
			case SbEvent.DragonKill d -> {
				String kind = cap(d.dragon());
				return new SaveGame.Trophy("dragon." + kind.toLowerCase(Locale.ROOT), "First " + kind + " Dragon", "scale", where, now);
			}
			case SbEvent.KuudraKill k -> {
				int t = Math.max(0, Math.min(5, k.tier()));
				String title = t == 0 ? "Kuudra, beaten" : "Kuudra, " + KUUDRA[t] + " tier";
				return new SaveGame.Trophy("kuudra." + t, title, "tooth", where, now);
			}
			case SbEvent.DungeonScore s -> {
				if (!s.rank().equals("S+")) {
					return null;
				}
				String floor = s.floor().isEmpty() ? "" : " (" + s.floor() + ")";
				return new SaveGame.Trophy("dungeon.s+." + s.floor(), "An S+ run" + floor, "medal", where, now);
			}
			case SbEvent.SlayerKill k -> {
				if (k.tier() < 4 || k.boss().isEmpty()) {
					return null;
				}
				String title = k.boss() + " " + ROMAN[Math.min(5, k.tier())];
				return new SaveGame.Trophy("slayer." + k.boss().toLowerCase(Locale.ROOT) + "." + k.tier(), title, "skull", where, now);
			}
			case SbEvent.SeaCreature c -> {
				if (c.rarity() != SbEvent.Rarity.MYTHIC) {
					return null;
				}
				return new SaveGame.Trophy("sea." + c.name().toLowerCase(Locale.ROOT), c.name() + ", from the deep", "shell", where, now);
			}
			case SbEvent.TrophyFish f -> {
				if (!f.tier().equals("DIAMOND")) {
					return null;
				}
				return new SaveGame.Trophy("fish." + f.name().toLowerCase(Locale.ROOT), "Diamond " + f.name(), "fish", where, now);
			}
			case SbEvent.SkillLevelUp l -> {
				if (l.level() != 50 && l.level() != 60) {
					return null;
				}
				return new SaveGame.Trophy("skill." + l.skill().name().toLowerCase(Locale.ROOT) + "." + l.level(),
						l.skill().label + " " + l.level(), l.level() == 60 ? "star" : "ribbon", where, now);
			}
			default -> {
				return null;
			}
		}
	}

	private static String cap(String upper) {
		String s = upper.trim().toLowerCase(Locale.ROOT);
		return s.isEmpty() ? "Unknown" : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	/** The day it happened, as the card under it says: "28 May 2026". */
	public static String date(long when, java.time.ZoneId zone) {
		return java.time.Instant.ofEpochMilli(when).atZone(zone).toLocalDate()
				.format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH));
	}
}
