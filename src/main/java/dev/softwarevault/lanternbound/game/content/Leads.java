package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.world.MapData;

/**
 * Everybody with a "!" over their head, in every place the hero knows the way to, read off the maps
 * without going there. So the map can say where a story goes on, and nobody has to search eleven isles
 * for the one person who has something to say.
 */
public final class Leads {
	public record Lead(String region, String who) {
	}

	private Leads() {
	}

	public static List<Lead> all(SaveGame save, Sagas.Flags flags) {
		List<Lead> out = new ArrayList<>();
		for (RegionDef r : Regions.all()) {
			if (save.world.unlocked.contains(r.id()) || save.world.visited.contains(r.id())) {
				in(save, flags, r.id(), out);
			}
		}
		return out;
	}

	private static void in(SaveGame save, Sagas.Flags flags, String region, List<Lead> out) {
		Set<String> f = save.world.flags;
		for (MapData.Thing t : WorldScene.map(region).things) {
			if (!t.type().equals("npc") || t.target().isEmpty() || f.contains("hide." + t.id())) {
				continue;
			}
			boolean there = true;
			boolean marked = false;
			for (String rule : t.target().split(" ")) {
				if (rule.startsWith("if:")) {
					there &= flags.allFlags(rule.substring(3));
				} else if (rule.startsWith("mark:")) {
					marked |= flags.allFlags(rule.substring(5));
				}
			}
			if (there && marked) {
				out.add(new Lead(region, t.id()));
			}
		}
	}
}
