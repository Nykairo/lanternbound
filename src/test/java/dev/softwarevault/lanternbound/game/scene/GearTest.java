package dev.softwarevault.lanternbound.game.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** The shop, the forge and the bag say what a thing does, and say it in the room they have. */
class GearTest {
	/** The narrowest column gear is described in: the one in the shop and the forge. */
	private static final int COLUMN = 138;

	private static final Canvas BLIND = new Canvas() {
		@Override
		public int width() {
			return 480;
		}

		@Override
		public int height() {
			return 270;
		}

		@Override
		public void sprite(Sprite s, float x, float y, float scale, int argb) {
		}

		@Override
		public void rect(float x, float y, float w, float h, int argb) {
		}

		@Override
		public void picture(Picture p, float x, float y, int u, int v, int w, int h) {
		}
	};

	private record Word(String text, float right, float y) {
	}

	private static List<Word> written(Font font, SaveGame.Hero hero, ItemDef d, int[] height) {
		List<Word> out = new ArrayList<>();
		LayoutProbe.listener = new LayoutProbe.Listener() {
			@Override
			public void text(String text, float x, float y, float w, float h, int argb, boolean world, int layer) {
				out.add(new Word(text, x + w, y));
			}

			@Override
			public void panel(float x, float y, float w, float h, int layer) {
			}

			@Override
			public void cover(float x, float y, float w, float h, int layer) {
			}
		};
		try {
			height[0] = Gear.draw(BLIND, font, hero, d, 0, 0, COLUMN);
		} finally {
			LayoutProbe.listener = null;
		}
		return out;
	}

	@Test
	void everythingWornSaysWhatItDoesAndFits() throws Exception {
		Font font = new Font(Atlas.load());
		SaveGame.Hero hero = new SaveGame.Hero();
		hero.level = 1;
		hero.weapon = "first_light";
		hero.armor = "dawnplate";
		for (ItemDef d : Items.all()) {
			int[] height = {0};
			List<Word> words = written(font, hero, d, height);
			if (!d.equippable()) {
				assertEquals(0, height[0], d.name() + " is not worn, its text says it all");
				continue;
			}
			assertTrue(!words.isEmpty(), d.name() + " says what it does");
			assertEquals(d.effect() == ItemDef.Effect.NONE, Gear.power(d).isEmpty(), d.name() + " names its power");
			assertEquals(d.level() > 1, words.stream().anyMatch(w -> w.text().equals("Needs level " + d.level())), d.name());
			for (Word w : words) {
				assertTrue(w.right() <= COLUMN, d.name() + ": \"" + w.text() + "\" ends at " + w.right());
				assertTrue(w.y() < height[0], d.name() + " takes the height it says it takes");
			}
			assertTrue(height[0] <= 43, d.name() + " takes " + height[0] + " pixels, and the forge has no more");
		}
	}

	@Test
	void itIsComparedWithWhatIsWorn() {
		SaveGame.Hero hero = new SaveGame.Hero();
		hero.level = 30;
		hero.weapon = "ember_brand";
		hero.armor = "traveler_coat";
		assertTrue(Gear.better(hero, Items.get("bonewarden")) > 0);
		assertTrue(Gear.better(hero, Items.get("tidecutter")) < 0);
		assertEquals(0, Gear.better(hero, Items.get("ember_brand")));
		assertTrue(Gear.better(hero, Items.get("padded_vest")) > 0);
		assertEquals(0, Gear.better(hero, Items.get("whetstone")), "charms have two places, so there is nothing to compare with");
		assertEquals("Reaches 19% further", Gear.power(Items.get("tidecutter")));
		assertEquals("Mends 1.5% HP a second", Gear.power(Items.get("moss_amulet")));
		assertEquals("Pulls loot from 3x as far", Gear.power(Items.get("magnet_ring")));
	}

	@Test
	void everyMaterialComesFromSomewhere() {
		SaveGame save = new SaveGame();
		for (ItemDef d : Items.all()) {
			if (d.type() == ItemDef.Type.MATERIAL) {
				save.world.unlocked.clear();
				assertEquals("from further down the road", Gear.source(save, d.id()), d.name());
				Regions.all().forEach(r -> save.world.unlocked.add(r.id()));
				assertTrue(Gear.source(save, d.id()).startsWith("patrol "), d.name());
			}
		}
		assertEquals("patrol the Choir Cliffs", Gear.source(save, "lark_quill"));
	}
}
