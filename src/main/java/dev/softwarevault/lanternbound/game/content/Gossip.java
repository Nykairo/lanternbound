package dev.softwarevault.lanternbound.game.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import dev.softwarevault.lanternbound.game.save.Diary;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * What the townsfolk say to each other as you walk past: mostly about what your shadow got up
 * to in SkyBlock today and yesterday, read off the diary, plus the odd word about your statue,
 * your pet or your latest fall. The lines change every day; on a quiet day they talk about the
 * weather, as townsfolk do.
 */
public final class Gossip {
	private Gossip() {
	}

	/** Today's lines, shuffled the same way all day so nobody repeats themselves too soon. */
	public static List<String> today(SaveGame save, long day, long now) {
		List<String> lines = new ArrayList<>();
		Diary.Day d = save.diary.peek(day);
		Diary.Day y = save.diary.peek(day - 1);
		about(lines, d, "today");
		about(lines, y, "yesterday");
		int statue = Statue.standing(save);
		if (statue > 0) {
			lines.add(switch (statue) {
				case 1 -> "Have you seen the wooden statue? Good likeness, round the nose.";
				case 2 -> "Your statue is stone now. The pigeons are thrilled.";
				case 3 -> "I polish your bronze statue on Sundays. Don't tell anyone.";
				default -> "A gold statue! I had to sit down when I heard.";
			});
		}
		String pet = save.world.marks.getOrDefault("pet", "");
		if (!pet.isEmpty()) {
			lines.add("Your " + pet + " is the talk of the square.");
			lines.add("Does your " + pet + " want a biscuit? I have biscuits.");
		}
		if (!save.graves.isEmpty()) {
			SaveGame.Grave g = save.graves.get(save.graves.size() - 1);
			if (now - g.when() < 2 * 86_400_000L) {
				String c = g.cause().toLowerCase();
				lines.add(c.contains("void") ? "Heard you fell into the void again. Mind your step up there."
						: c.contains("ghost") ? "They say you were a ghost for a bit. Very fashionable."
								: "Heard you took a tumble up there. Hope you're all right.");
			}
		}
		if (!save.trophies.isEmpty()) {
			SaveGame.Trophy t = save.trophies.get(save.trophies.size() - 1);
			if (now - t.when() < 3 * 86_400_000L) {
				lines.add("A new trophy on your shelf, I hear! " + t.title() + "!");
			}
		}
		if (lines.size() < 3) {
			lines.add("Lovely evening for lamplighting.");
			lines.add("The great lantern's bright today. Somebody's been busy.");
			lines.add("My cousin swears she saw a shooting star go up, not down.");
			lines.add("Quiet day. I like a quiet day.");
		}
		Random r = new Random(day * 7919L + save.seed);
		for (int i = lines.size() - 1; i > 0; i--) {
			int j = r.nextInt(i + 1);
			String t = lines.get(i);
			lines.set(i, lines.get(j));
			lines.set(j, t);
		}
		return lines;
	}

	private static void about(List<String> lines, Diary.Day d, String when) {
		if (d == null || d.empty()) {
			return;
		}
		long fish = d.get("hits.fishing");
		if (fish >= 50) {
			lines.add("Heard you caught " + fish + " fish " + when + ". The fish heard too.");
		}
		if (d.get("sea.big") > 0) {
			lines.add("Something enormous came out of the water for you " + when + ", they say.");
		}
		if (d.get("goblin") > 0) {
			lines.add("Is it true you argued with a Golden Goblin " + when + "? Did you win?");
		}
		if (!d.drop.isEmpty() && d.dropTier >= 2) {
			lines.add(Character.isUpperCase(d.drop.charAt(0)) ? "Everyone's talking about your " + d.drop + "!" : "Everyone's talking about what you found up there!");
		}
		if (d.get("dragon") > 0) {
			lines.add("A dragon! You! Up in the sky! I need a sit down.");
		}
		if (d.get("slayer") > 0) {
			lines.add("They say you took down a slayer boss " + when + ". Was it very big?");
		}
		if (d.get("dungeon.s") > 0) {
			lines.add("An S run in the Catacombs, I hear. The Ossuary folk are impressed.");
		} else if (d.get("dungeon") > 0) {
			lines.add("Down the Catacombs again " + when + "? You're braver than me.");
		}
		if (d.get("hits.mining") >= 200) {
			lines.add("You've been mining so much your shadow came home dusty.");
		}
		if (d.get("hits.farming") >= 300) {
			lines.add("All that farming " + when + "! Save me a carrot.");
		}
		if (d.get("kuudra") > 0) {
			lines.add("Kuudra? On purpose? Goodness.");
		}
		if (d.get("deaths") >= 3) {
			lines.add("Fell over " + d.get("deaths") + " times " + when + ", I heard. Still standing, though.");
		}
		for (String skill : d.levels) {
			lines.add(skill + " went up a level " + when + "! Congratulations, dear.");
			break;
		}
	}
}
