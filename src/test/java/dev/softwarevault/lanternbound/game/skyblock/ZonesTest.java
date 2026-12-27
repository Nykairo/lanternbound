package dev.softwarevault.lanternbound.game.skyblock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ZonesTest {
	@Test
	void namesMatchWhateverTheSidebarDoesToThem() {
		assertEquals(Zones.key("Khazad-dûm"), Zones.key("Khazad-dum"));
		assertEquals(Zones.key("Arachne's Burrow"), Zones.key("  arachne's   burrow "));
		assertEquals(Island.PARK, Zones.islandOf("Dark Thicket"));
		assertEquals(Island.CRIMSON_ISLE, Zones.islandOf("Smoldering Tomb"));
		assertEquals(Island.UNKNOWN, Zones.islandOf("Narnia"));
		assertTrue(Zones.of(Island.HUB).contains(Zones.key("Graveyard")));
	}

	@Test
	void placesReadLikeEnglish() {
		assertEquals("in the Graveyard", Zones.where("Graveyard"));
		assertEquals("in the Forge", Zones.where("The Forge"));
		assertEquals("in Arachne's Burrow", Zones.where("Arachne's Burrow"));
		assertEquals("in the Piglin's Den", Zones.where("Piglin's Den"));
		assertEquals("on the Mountain", Zones.where("Mountain"));
		assertEquals("at the Great Ice Wall", Zones.where("Great Ice Wall"));
	}

	@Test
	void placesTakenOutOfSkyBlockAreGone() {
		// the update of 8 December 2026 rebuilt the mining islands
		for (String gone : List.of("Gunpowder Mines", "Pigmen's Den", "Obsidian Sanctuary")) {
			assertEquals(false, Zones.known(gone), gone);
		}
		assertEquals(Island.GOLEMFORGE, Zones.islandOf("Golemheart Mine"));
		assertEquals(Island.GOLEMFORGE, Island.fromAreaName("Golemforge"));
		assertEquals(Island.GOLEMFORGE, Island.fromAreaName("Gold Mine"), "older servers and other mods still say so");
	}

	@Test
	void trackerReportsZonesAndTagsSkillGainsWithThem() {
		List<SbEvent> events = new ArrayList<>();
		SkyblockTracker t = new SkyblockTracker(events::add);
		t.onScoreboard("SKYBLOCK", List.of(" ⏣ Graveyard"), 0);
		t.onTabList(List.of("Area: Hub"));
		events.clear();

		t.onScoreboard("SKYBLOCK", List.of(" ⏣ Graveyard"), 1000);
		assertTrue(events.isEmpty(), "standing still is not a new place");
		t.onScoreboard("SKYBLOCK", List.of(" ⏣ Coal Mine"), 2000);
		assertEquals(1, events.size());
		SbEvent.AreaEnter a = (SbEvent.AreaEnter) events.get(0);
		assertEquals("Coal Mine", a.area());
		assertEquals(Island.HUB, a.island());

		t.onActionBar("+5 Mining (1,250/5,000)", 3000);
		SbEvent.SkillXp xp = (SbEvent.SkillXp) events.get(1);
		assertEquals("Coal Mine", xp.area());
	}

	@Test
	void anIslandChangeRepeatsTheZoneWithTheRightIsland() {
		List<SbEvent> events = new ArrayList<>();
		SkyblockTracker t = new SkyblockTracker(events::add);
		t.onScoreboard("SKYBLOCK", List.of(" ⏣ Village"), 0);
		t.onTabList(List.of("Area: Hub"));
		events.clear();
		// the sidebar names the new zone first, the tab list catches up a moment later
		t.onScoreboard("SKYBLOCK", List.of(" ⏣ Dwarven Village"), 1000);
		t.onTabList(List.of("Area: Dwarven Mines"));
		SbEvent last = events.get(events.size() - 1);
		assertTrue(last instanceof SbEvent.AreaEnter e && e.island() == Island.DWARVEN_MINES && e.area().equals("Dwarven Village"));
	}
}
