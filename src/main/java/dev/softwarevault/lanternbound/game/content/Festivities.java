package dev.softwarevault.lanternbound.game.content;

import static dev.softwarevault.lanternbound.game.quest.Goal.hits;
import static dev.softwarevault.lanternbound.game.quest.Goal.seaCreature;
import static dev.softwarevault.lanternbound.game.quest.Goal.visit;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.COMBAT;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FARMING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FISHING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.MINING;

import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestLog;
import dev.softwarevault.lanternbound.game.quest.Rank;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent.Rarity;

/**
 * The crier's festival notices. Each festival has two: the first time, it pays out a keepsake
 * you can only get that way; every festival after that, an echo crate instead.
 */
public final class Festivities {
	private Festivities() {
	}

	static void build() {
		festival(Festival.SPOOKY, "Trick or Echo",
				"Every lamp in Lanternvale wears a pumpkin. The crier wants the sky to join in: something to fight, or something to fish.",
				"jack_lantern", 1, true, hits(COMBAT, 60), seaCreature(Rarity.COMMON, 6));
		festival(Festival.WINTER, "Gifts for the Workshop",
				"Snow on the isles means the workshop is open up there. Pay it a visit, or fish the cold water for a while.",
				"snow_globe", 1, true, visit(Island.WINTER), hits(FISHING, 40));
		festival(Festival.NEW_YEAR, "A Little of Everything",
				"Old Lanternvale custom: before the year turns, do a bit of everything once, so the new year knows what you're like.",
				"year_cake", 3, false, hits(FARMING, 100), hits(MINING, 100), hits(COMBAT, 20));
		festival(Festival.ZOO, "Feed the Wagon",
				"The Traveling Zoo is in town and its animals are hungry. They eat crops. They eat fish. They eat a great deal of both.",
				"zoo_whistle", 1, true, hits(FARMING, 200), hits(FISHING, 30));
	}

	/** The first notice of a festival, with its keepsake. */
	public static String first(Festival f) {
		return "fest_" + f.id;
	}

	/** The notice for every festival after the first. */
	public static String again(Festival f) {
		return "fest_" + f.id + "_again";
	}

	/** Which notice the crier hands over: the keepsake one until it has been done once. */
	public static String noticeFor(Festival f, QuestLog log) {
		return log.hasCompleted(first(f)) ? again(f) : first(f);
	}

	private static void festival(Festival f, String title, String text, String keepsake, int count, boolean either, Goal... goals) {
		for (boolean repeat : new boolean[] {false, true}) {
			QuestDef.Builder b = QuestDef.festival(repeat ? again(f) : first(f), "lanternvale", Rank.MEDIUM, title)
					.giver("crier").text(text).exp(Math.round(Rank.MEDIUM.exp * 1.5f)).glimmers(Math.round(Rank.MEDIUM.glimmers * 1.5f))
					.thanks(repeat ? "Lovely! Same again next time, I hope!" : "Hear ye! A keepsake for the one who did the whole thing!");
			if (either) {
				b.either(goals);
			} else {
				for (Goal g : goals) {
					b.goal(g);
				}
			}
			b.item(repeat ? "echo_crate" : keepsake, repeat ? 1 : count);
			QuestTable.add(b.build());
		}
	}
}
