package dev.softwarevault.lanternbound.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/** Whatever an item says it does, it does. */
class HeroItemsTest {
	private static GameBot story() throws Exception {
		TestPlatform p = new TestPlatform(Files.createTempDirectory("lb-items"), UUID.randomUUID(), "Skyfolk");
		GameBot bot = new GameBot(p);
		bot.game.newGame(0, "Wren", new SaveGame.Look(), false, s -> s.hero.level = 80);
		bot.settle();
		return bot;
	}

	@Test
	void everyFeatherCatchesOneFall() throws Exception {
		GameBot bot = story();
		Hero hero = bot.level().hero;
		SaveGame.Hero data = bot.save().hero;
		data.give("dawn_feather", 1);
		data.give("phoenix_feather", 1);
		hero.hp = 0;
		hero.tick(bot.level(), 0.016f);
		assertFalse(hero.down());
		assertEquals(Math.round(hero.maxHp * 0.5f), hero.hp, "the plain one goes first and brings half of it back");
		assertEquals(0, data.count("phoenix_feather"));
		assertEquals(1, data.count("dawn_feather"));
		hero.hp = 0;
		hero.tick(bot.level(), 0.016f);
		assertFalse(hero.down());
		assertEquals(hero.maxHp, hero.hp, "the Dawn Feather brings back all of it");
		assertEquals(0, data.count("dawn_feather"));
		hero.hp = 0;
		hero.tick(bot.level(), 0.016f);
		assertTrue(hero.down(), "and then there are none left");
	}

	@Test
	void everythingInTheBagCanBeUsedForSomething() throws Exception {
		GameBot bot = story();
		Set<String> asked = new HashSet<>();
		for (Items.Recipe r : Items.recipes()) {
			assertTrue(Items.exists(r.result()), r.result());
			asked.addAll(r.materials().keySet());
		}
		for (ItemDef d : Items.all()) {
			switch (d.type()) {
				case CONSUMABLE -> {
					if (d.effect() == ItemDef.Effect.REVIVE) {
						continue;
					}
					Hero hero = bot.level().hero;
					hero.hp = 1;
					hero.spark = 0;
					assertTrue(hero.useItem(bot.level(), d), d.name() + " does something");
					boolean lasts = d.seconds() > 0;
					assertTrue(lasts || hero.hp > 1 || hero.spark > 0, d.name());
					if (lasts) {
						int which = switch (d.effect()) {
							case ATK_UP -> 0;
							case DEF_UP -> 1;
							default -> 2;
						};
						assertEquals(d, hero.boost(which));
						assertEquals(d.seconds(), hero.boostLeft(which), 0.01f);
						assertTrue(d.desc().contains(Math.round(d.power() * 100) + "%") && d.desc().contains(Math.round(d.seconds()) + " seconds"), d.desc());
					}
				}
				case MATERIAL -> assertTrue(asked.contains(d.id()), "the smith can use " + d.name());
				case WEAPON, ARMOR, CHARM -> {
					// putting it on changes the numbers or adds something special
					SaveGame.Hero bare = new SaveGame.Hero();
					bare.level = 80;
					bare.weapon = bare.armor = bare.charm1 = bare.charm2 = "";
					SaveGame.Hero worn = new SaveGame.Hero();
					worn.level = 80;
					worn.weapon = worn.armor = worn.charm2 = "";
					worn.charm1 = d.id();
					assertNotNull(d.effect());
					assertFalse(numbers(HeroStats.of(bare)).equals(numbers(HeroStats.of(worn))), d.name() + " does something");
				}
				default -> {
				}
			}
		}
		Hero hero = bot.level().hero;
		for (int i = 0; i < 100 * 60; i++) {
			hero.tick(bot.level(), 1 / 60f);
		}
		for (int i = 0; i < 3; i++) {
			assertNull(hero.boost(i), "drinks wear off");
		}
	}

	@Test
	void noDrinkIsPouredAway() throws Exception {
		GameBot bot = story();
		Hero hero = bot.level().hero;
		ItemDef ember = Items.get("ember_tonic");
		ItemDef night = Items.get("night_draught");
		assertTrue(hero.useItem(bot.level(), ember));
		assertFalse(hero.useItem(bot.level(), ember), "it has only just started to work");
		assertTrue(hero.useItem(bot.level(), night), "a stronger one is worth it");
		assertFalse(hero.useItem(bot.level(), ember), "a weaker one is not");
		assertEquals(night, hero.boost(0));
		for (int i = 0; i < 40 * 60; i++) {
			hero.tick(bot.level(), 1 / 60f);
		}
		assertTrue(hero.useItem(bot.level(), night), "with most of it gone, another one makes sense");
		assertEquals(night.seconds(), hero.boostLeft(0), 0.01f);
		// on the quick key it stays in the bag when it would do nothing
		SaveGame.Hero data = bot.save().hero;
		data.give("honey_bread", 5 - data.count("honey_bread"));
		data.quickItem = "honey_bread";
		hero.hp = hero.maxHp;
		bot.press(Button.ITEM);
		assertEquals(5, data.count("honey_bread"), "nobody eats when they are not hungry");
		hero.hp = 1;
		bot.ticks(60);
		bot.press(Button.ITEM);
		assertEquals(4, data.count("honey_bread"));
	}

	@Test
	void theAutomaticFighterEatsFoodAndSavesDrinksForBosses() throws Exception {
		GameBot bot = story();
		SaveGame.Hero data = bot.save().hero;
		data.bag.clear();
		data.give("ember_tonic", 6);
		data.give("hearty_stew", 4);
		data.give("honey_bread", 9); // more than anybody can eat in twelve seconds
		data.give("ladle_pie", 1);
		data.quickItem = "ember_tonic";
		bot.save().world.flags.add("boss.sexton");
		bot.game.settings().autoCombat = true;
		bot.world().startArena(BossArena.rematch(Bosses.all().iterator().next().id()));
		for (int i = 0; i < 600 && !bot.world().inArena(); i++) {
			bot.tick();
		}
		assertTrue(bot.world().inArena());
		Hero hero = bot.level().hero;
		int start = data.count("honey_bread");
		for (int i = 0; i < 12 * 60 && bot.world().inArena(); i++) {
			// the boss never goes down, and the hero is always a little hurt
			bot.level().enemies().forEach(e -> e.hp = e.maxHp);
			hero.hp = Math.max(1, Math.min(hero.hp, Math.round(hero.maxHp * 0.3f)));
			bot.tick();
		}
		assertTrue(data.count("honey_bread") < start, "it eats what fills it");
		assertEquals(4, data.count("hearty_stew"), "the plain bread first");
		assertEquals(1, data.count("ladle_pie"), "presents are for the player to eat");
		assertEquals(5, data.count("ember_tonic"), "one drink for the fight, not the whole bag");
	}

	private static String numbers(HeroStats s) {
		return s.atk + " " + s.def + " " + s.maxHp + " " + s.crit + " " + s.speed + " " + s.maxSpark + " " + s.burn + " " + s.lifesteal + " " + s.regen + " " + s.magnet
				+ " " + s.fortune + " " + s.cooldown + " " + s.reach + " " + s.swing + " " + s.knockback + " " + s.dodge;
	}
}
