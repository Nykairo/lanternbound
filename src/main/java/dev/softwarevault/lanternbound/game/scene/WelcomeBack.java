package dev.softwarevault.lanternbound.game.scene;

import java.util.ArrayList;
import java.util.List;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.content.Leads;
import dev.softwarevault.lanternbound.game.content.Recaps;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Chapters;
import dev.softwarevault.lanternbound.game.story.StoryHost;

/**
 * For whoever comes back after a while: Odile's notes, on two pages. How things stood, and who is
 * waiting. Everything in it can be read again on the stories page; this only saves looking.
 */
public final class WelcomeBack {
	/** After this long away somebody may have lost the thread. */
	public static final long AFTER = 4 * 86_400_000L;
	private static final int LINES = 4;

	private WelcomeBack() {
	}

	/** Days since anybody was last here, or 0 when it hasn't been long enough to matter. */
	public static int days(SaveGame s, long now) {
		long last = s.lastHere > 0 ? s.lastHere : s.lastPlayed;
		if (s.retired || last <= 0 || now - last < AFTER || !Sagas.done(s, "st_first_echo")) {
			return 0;
		}
		return (int) Math.min(9999, (now - last) / 86_400_000L);
	}

	public static BookScene book(Game game, int days) {
		SaveGame s = game.save();
		int ch = Math.min(s.world.chapter, Chapters.count() - 1);
		List<BookScene.Page> pages = new ArrayList<>();
		pages.add(new BookScene.Page("It's been " + days + " days", greeting(days) + "\n\n" + Recaps.text(s, ch), false, ""));
		pages.add(new BookScene.Page("And now?", String.join("\n\n", waiting(game)), false, "portrait.odile.happy"));
		return new BookScene(game, "Where were we?", pages).fromTheFront();
	}

	private static String greeting(int days) {
		return days < 10 ? "\"I wrote down where we'd got to,\" says Odile. \"The kettle's still warm.\""
				: days < 40 ? "\"I wrote it all down for you,\" says Odile. \"One forgets things. I should know. Tea?\""
				: "\"There you are,\" says Odile, as if you'd only been round the back of the house. \"I wrote it all down. Sit.\"";
	}

	/** Who has something to say, which story stands open, and what is on the list. */
	private static List<String> waiting(Game game) {
		SaveGame s = game.save();
		StoryHost story = game.world().story();
		List<String> out = new ArrayList<>();
		if (!s.pending.isEmpty()) {
			int n = s.pending.size();
			out.add("Your shadow has been busy. " + (n == 1 ? "An echo is" : n + " echoes are") + " waiting for you.");
		}
		List<Leads.Lead> leads = Leads.all(s, story);
		if (!leads.isEmpty()) {
			Leads.Lead l = leads.get(0);
			out.add("{rust}" + StoryHost.nameOf(s, l.who()) + "{/} in " + Regions.get(l.region()).name() + " has something to say.");
		}
		for (Sagas.Saga saga : Sagas.big()) {
			Sagas.State state = Sagas.state(s, story, saga);
			int told = Sagas.told(s, saga);
			if (out.size() < LINES && told > 0 && state != Sagas.State.OVER && state != Sagas.State.WAITING) {
				String who = Sagas.nextWho(s, story, saga);
				String where = Sagas.nextRegion(s, story, saga);
				out.add("{rust}" + saga.title + "{/}: " + told + " of " + saga.parts.size() + " parts told"
						+ (who.isEmpty() || where.isEmpty() ? "." : ". Go and see " + StoryHost.nameOf(s, who) + " in " + Regions.get(where).name() + "."));
			}
		}
		// what has come along since, or was there all the time without anybody asking
		for (Sagas.Saga saga : Sagas.big()) {
			String where = Sagas.nextRegion(s, story, saga);
			String who = Sagas.nextWho(s, story, saga);
			if (out.size() < LINES && Sagas.state(s, story, saga) == Sagas.State.READY && !who.isEmpty() && !where.isEmpty()) {
				out.add("A new story: {rust}" + saga.title + "{/}. It begins with " + StoryHost.nameOf(s, who) + " in " + Regions.get(where).name() + ".");
			}
		}
		for (QuestState q : s.quests.shown()) {
			QuestDef d = game.core.quests.get(q.id);
			if (out.size() < LINES && d != null && !q.done && Sagas.of(q.id) == null) {
				out.add("On your list: {rust}" + d.title + "{/}, " + q.percent(d) + "%.");
			}
		}
		if (out.isEmpty()) {
			out.add("Nothing's on fire. The notice boards have new notices every day, and there's always somebody who needs a hand.");
		}
		return out;
	}
}
