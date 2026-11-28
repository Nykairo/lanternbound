package dev.softwarevault.lanternbound.game.data;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.util.Rng;

/** What comes out of an echo crate. Gear near your level is the usual prize. */
public final class Loot {
	public record Prize(String item, int count) {
	}

	private Loot() {
	}

	public static Prize crate(int heroLevel, Rng rng) {
		double roll = rng.nextFloat();
		if (roll < 0.42) {
			List<ItemDef> gear = new ArrayList<>();
			for (ItemDef d : Items.all()) {
				boolean gearType = d.type() == ItemDef.Type.WEAPON || d.type() == ItemDef.Type.ARMOR || d.type() == ItemDef.Type.CHARM;
				if (gearType && d.price() > 0 && d.level() <= heroLevel + 2 && d.level() >= heroLevel - 8) {
					gear.add(d);
				}
			}
			if (!gear.isEmpty()) {
				return new Prize(gear.get(rng.nextInt(gear.size())).id(), 1);
			}
		}
		if (roll < 0.75) {
			String[] treats = {"hearty_stew", "lantern_oil", "ember_tonic", "iron_draught", "swiftleaf", "phoenix_feather"};
			String pick = treats[rng.nextInt(treats.length)];
			return new Prize(pick, pick.equals("phoenix_feather") ? 1 : 2 + rng.nextInt(2));
		}
		if (roll < 0.9) {
			List<ItemDef> mats = new ArrayList<>();
			for (ItemDef d : Items.all()) {
				if (d.type() == ItemDef.Type.MATERIAL) {
					mats.add(d);
				}
			}
			return new Prize(mats.get(rng.nextInt(mats.size())).id(), 3 + rng.nextInt(3));
		}
		return new Prize("glimmers", 40 + heroLevel * 30);
	}
}
