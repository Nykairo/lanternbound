package dev.softwarevault.lanternbound.game.content;

import static dev.softwarevault.lanternbound.game.content.Deeds.errand;
import static dev.softwarevault.lanternbound.game.content.Deeds.gather;
import static dev.softwarevault.lanternbound.game.content.Deeds.hunt;
import static dev.softwarevault.lanternbound.game.content.QuestTable.notice;
import static dev.softwarevault.lanternbound.game.content.QuestTable.noticeAll;
import static dev.softwarevault.lanternbound.game.content.QuestTable.noticeAny;
import static dev.softwarevault.lanternbound.game.content.QuestTable.tale;
import static dev.softwarevault.lanternbound.game.quest.Goal.commission;
import static dev.softwarevault.lanternbound.game.quest.Goal.dragon;
import static dev.softwarevault.lanternbound.game.quest.Goal.dungeon;
import static dev.softwarevault.lanternbound.game.quest.Goal.hits;
import static dev.softwarevault.lanternbound.game.quest.Goal.levelUp;
import static dev.softwarevault.lanternbound.game.quest.Goal.pests;
import static dev.softwarevault.lanternbound.game.quest.Goal.slayer;
import static dev.softwarevault.lanternbound.game.quest.Goal.visitor;
import static dev.softwarevault.lanternbound.game.quest.Goal.wander;
import static dev.softwarevault.lanternbound.game.quest.Goal.xp;
import static dev.softwarevault.lanternbound.game.quest.Rank.BRUTAL;
import static dev.softwarevault.lanternbound.game.quest.Rank.EASY;
import static dev.softwarevault.lanternbound.game.quest.Rank.HARD;
import static dev.softwarevault.lanternbound.game.quest.Rank.MEDIUM;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRIMSON_ISLE;
import static dev.softwarevault.lanternbound.game.skyblock.Island.CRYSTAL_HOLLOWS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.DEEP_CAVERNS;
import static dev.softwarevault.lanternbound.game.skyblock.Island.DWARVEN_MINES;
import static dev.softwarevault.lanternbound.game.skyblock.Island.END;
import static dev.softwarevault.lanternbound.game.skyblock.Island.SPIDERS_DEN;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.ALCHEMY;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.COMBAT;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.ENCHANTING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FARMING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FISHING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.FORAGING;
import static dev.softwarevault.lanternbound.game.skyblock.Skill.MINING;

/**
 * The quests of the long stories; {@link Sagas} says in which order they come. Every part has
 * something to do down here, and most of them something to do up in SkyBlock that suits it.
 */
final class SagaQuests {
	private SagaQuests() {
	}

	static void build() {
		goosePost();
		amasRound();
		wickby();
		stillFolk();
		brass();
		wickbyBoard();
	}

	/** Wickby has a notice board, like everywhere else. It has had a thousand years to think about what to ask for. */
	private static void wickbyBoard() {
		String r = "wickby";
		noticeAll(r, EASY, "wb_string", "More String", "hettie",
				"Forty wicks a day, and forty bits of string to do it with. Bring some weaver silk off a patrol, and beat up whatever makes the stuff.", null,
				gather("spider_silk", 6), hits(COMBAT, 50));
		notice(r, EASY, "wb_flowers", "Something for the Bees", "ambrose",
				"They've had the same three flowers for a thousand years, and they've been very polite about it. Grow something.", null,
				hits(FARMING, 150));
		notice(r, EASY, "wb_stoker", "I'm the Stoker Now", "barnaby",
				"The wax vat EATS wood! And I'm the STOKER! It's a real job! I'm allowed to touch the poker and everything!", null,
				hits(FORAGING, 100));
		notice(r, EASY, "wb_yesterday", "Where Is Everything Now", "thimble",
				"My map of the sky is a thousand years out of date. Go and look at eight places, any you like, and I'll tell the children.", null,
				wander(8));
		notice(r, MEDIUM, "wb_friday", "Something Other Than Candles", "dunstan",
				"Every Friday the boat goes over with candles on it. Candles, candles, candles. I'd love to unload a fish.", null,
				hits(FISHING, 40));
		noticeAny(r, MEDIUM, "wb_homework", "A Thousand Years of Homework", "thimble",
				"The class is behind. I want somebody to set an example with a book, or with a kettle, and I'm looking at you.", null,
				xp(ENCHANTING, 0.07, 2500), xp(ALCHEMY, 0.09, 1800));
		noticeAny(r, MEDIUM, "wb_hives", "Hive Number Four", "ambrose",
				"Number four's sulking. Something's been eating the flowers up your way, and she takes it personally. See to it.", null,
				pests(8), hits(FARMING, 500));
		noticeAll(r, HARD, "wb_candles", "Hettie Said Yes", "lottie",
				"Every village in the sky wants candles by Friday. Hettie said yes. To ALL of them. So now it's my problem, and now it's yours.", null,
				hits(FARMING, 600), hits(FORAGING, 300), hits(COMBAT, 200));
		noticeAny(r, HARD, "wb_cups", "An Empty Cup", "hester",
				"I'm not one to send anybody off without something in them. If there's visitors in that garden of yours, see they're looked after.", null,
				visitor(0, 12), xp(FARMING, 0.15, 7000));
		noticeAny(r, HARD, "wb_spark", "One Off Another", "barnaby",
				"You can light a big fire off a small one, but it's BETTER off a big one! What's the biggest thing you can beat? Is it a DRAGON?", null,
				dragon("", 2), slayer("blaze", 2, 3), dungeon(4, false, 3), slayer("zombie", 4, 6));
		notice(r, BRUTAL, "wb_catching_up", "What We Missed", "hester",
				"We missed a thousand years, and you can't have that back. But you could get a bit better at something. We'd like to watch.", null,
				levelUp(null, 1));
	}

	private static void goosePost() {
		tale("t_goose_1", "lanternvale", EASY, "Return to Sender", "tamsin",
				"A goose has walked off with the post. Corner it somewhere it can't turn round, and warm your legs up in the sky first.",
				"You got it? You got it back? Oh. One letter. That's... that's a start!",
				errand("goose:caught", "Corner the goose in Lanternvale"), hits(COMBAT, 50));
		tale("t_goose_2", "haybarrow", MEDIUM, "The Wrong Right Letters", "tamsin",
				"Three people in Haybarrow have been given letters that aren't theirs. Ask Burlap, Tuck and Fenn for them back.",
				"Have you got them? What do you mean, \"about that\"?",
				errand("goose:burlap", "Ask Burlap for his letter"), errand("goose:tuck", "Ask Tuck for his letter"),
				errand("goose:fenn", "Ask Fenn for his letter"), hits(FARMING, 400));
		tale("t_goose_3", "lanternvale", MEDIUM, "Fastest Legs", "tamsin",
				"Five doors, five letters, and a goose with a head start. Tell Tamsin when you're ready to run.",
				"I'm still shouting! I've been shouting since you won! Come back, I want to shout at YOU!",
				errand("goose:raced", "Beat the goose round Lanternvale"), hits(FORAGING, 150));
		tale("t_goose_4", "anvilheart", MEDIUM, "Forty Lines About an Anvil", "garran",
				"The goose has taken Garran's \"document\" to King Orrin under the mountain. Get it back. Say you were after ore.",
				"Mm. ...Nobody saw me smile. You didn't either.",
				errand("goose:poem", "Find Garran's document in Anvilheart"), errand("goose:garran", "Bring it back to Garran"),
				hits(MINING, 300, DEEP_CAVERNS).or(hits(MINING, 300, DWARVEN_MINES), hits(MINING, 300, CRYSTAL_HOLLOWS)));
		tale("t_goose_5", "midnight", HARD, "The Dead Letter Office", "crawley",
				"Five letters are loose in the Midnight Market, and there are thieves about. Mister Crawley is nearly at the end of the counter.",
				"That is... all of them. Do come back. I shall start... turning round now.",
				errand("lamp:letter@midnight", 5, "Catch the five letters loose in the Midnight Market"), hunt("pickpocket", 8), hits(COMBAT, 200));
		tale("t_goose_6", "lanternvale", MEDIUM, "One for Tamsin", "crawley",
				"A letter that has waited nine years for somebody to learn to read. Take it to Tamsin, and find out who sent her mother up there.",
				"There is a... gap on the shelf. I have been looking at it all evening. It's a very good gap.",
				errand("goose:letter", "Bring Tamsin her letter"), errand("goose:odile", "Find out who writes to the top of the sky"), wander(5));
		tale("t_goose_7", "seam", HARD, "Follow That Goose", "goose",
				"Duchess knows where Linnet is. She has known for weeks. Follow her into the Seam.",
				"Honk.",
				errand("goose:linnet", "Follow Duchess into the Seam and find Linnet"), xp(null, 0.05, 15000));
		tale("t_goose_8", "lanternvale", MEDIUM, "Last One Home", "tamsin",
				"Two couriers, one lamplighter, one goose, five doors. And some deliveries up there first, to get your eye in.",
				"Come down to the square! The Mayor's got something for Duchess! He's holding it at arm's length!",
				errand("goose:finish", "Run the race with Tamsin, Linnet and Duchess"), visitor(0, 4));
	}

	private static void amasRound() {
		tale("t_ama_1", "whisperwood", MEDIUM, "The Round Without Her", "grandmother",
				"Ama left a letter at every lamp, a thousand years ago, for somebody who never came. Do the round. Start by asking the Oak how she slept.",
				"There. You have the rhythm of it now. Read the end of her letter again, little one.",
				errand("ama:slept", "Ask Grandmother Oak how she slept"), hits(FORAGING, 200));
		tale("t_ama_2", "haybarrow", EASY, "Don't You Dare Fix It", "",
				"\"Where something complains twice, always in the same way. Don't you dare fix it.\"",
				"",
				errand("ama:gate", "Find where Ama hid the second letter"), hits(FARMING, 300));
		tale("t_ama_3", "lanternvale", EASY, "Just Sit", "",
				"\"Where the water never sits still, and you fell asleep on my shoulder. There's a bench. Don't DO anything.\"",
				"",
				errand("ama:bench", "Find the third letter, and do as it says"), hits(FISHING, 15));
		tale("t_ama_4", "silkthorn", MEDIUM, "Half Paid", "",
				"\"A weaver made me a scarf, and I never went to pick it up. Say I'm sorry. Pay her.\"",
				"",
				errand("ama:scarf", "Fetch the scarf Ama ordered"), hits(COMBAT, 120, SPIDERS_DEN));
		tale("t_ama_5", "anvilheart", MEDIUM, "The Last Verse", "",
				"\"They sang at our wedding, and somebody dropped a hammer, and we never heard the end. Go and find out how it goes.\"",
				"",
				errand("ama:orrin", "Ask about the wedding song under the mountain"), errand("ama:song", "Learn the last verse"), hits(MINING, 400));
		tale("t_ama_6", "mirefen", MEDIUM, "About a Minute", "",
				"\"There's a man who rows, and never says where he's going. Ask him how he is. And then WAIT.\"",
				"",
				errand("ama:coil", "Ask him how he is, and wait for the answer"), hits(FISHING, 25));
		tale("t_ama_7", "cinder", MEDIUM, "You Know the Joke", "",
				"\"Two sorts of people shout at each other over a wall, where it's hot. Make them laugh. Both lots. At the same time.\"",
				"",
				errand("ama:joke", "Find out what Vigil's joke was"), errand("ama:laugh", "Tell it halfway between the clans and the books"),
				hits(COMBAT, 150, CRIMSON_ISLE));
		tale("t_ama_8", "ossuary", HARD, "The One With the Window", "",
				"\"Go and see the old ones, where the candles are, and tell them the gossip. And look at the window. I've picked my spot.\"",
				"",
				errand("ama:window", "Find the window in the Ossuary"), dungeon(2, false, 2));
		tale("t_ama_9", "starfall", HARD, "Where You Asked Me", "",
				"\"Next: where you asked me.\" That's all it says. The rest of the line is a small drawing of somebody falling over.",
				"",
				errand("ama:rim", "Find the place where Vigil asked her"), hits(COMBAT, 250, END));
		tale("t_ama_10", "longtable", MEDIUM, "Where It Landed", "",
				"A ring went over the edge of the world, down past everything with the light on it. It has to have landed somewhere.",
				"",
				errand("ama:ring", "Find Ama's ring, somewhere under the world"), hits(FARMING, 1200));
		tale("t_ama_11", "hearthstead", EASY, "It Isn't for You", "",
				"\"There are only two more. One's at home. It isn't for you.\" There's a loose brick in Hearth House. There always has been.",
				"",
				errand("ama:home", "Look for the letter in Hearth House"), hits(FARMING, 500));
		tale("t_ama_12", "stillcourt", HARD, "The Step", "",
				"The last letter is at the end of the round, right at the top, where he sat for a thousand years. Bring everything.",
				"",
				errand("ama:step", "Take it all to the step in the Still Court"), xp(null, 0.12, 20000));
	}

	private static void wickby() {
		tale("t_wick_1", "lanternvale", MEDIUM, "Sixteen", "quill",
				"The book says sixteen lanterns. Quill counts fifteen. Ask the people who would know, and look at as much of the sky as you can.",
				"You're back! Good. Tell me quickly. I've written myself a note that says LISTEN.",
				errand("wick:pell", "Ask Pell where wicks come from"), errand("wick:lamps", "Ask the street lamplighter about his wicks"),
				errand("wick:brin", "Ask Captain Brin about the roads"), wander(6));
		tale("t_wick_2", "hearthstead", MEDIUM, "A Bee on a Tin", "quill",
				"Something with wings, stamped on a tin. What has wings, and makes wax? And who do you know that keeps bees?",
				"What did she say? ...Oh. Oh, that isn't an answer. That's much worse than an answer.",
				errand("wick:odile", "Show Odile the tin"), hits(FARMING, 600));
		tale("t_wick_3", "haybarrow", MEDIUM, "The Shape of a Hole", "quill",
				"You can't look at it, so look at everything next to it. A path, a crossroads, a boat. Start near Odile.",
				"Three edges! That's a SHAPE! There's a whole PLACE there! What was I saying?",
				errand("wick:edge", 3, "Find three places where something is missing"), hits(FISHING, 20));
		tale("t_wick_4", "mirefen", MEDIUM, "The Friday Boat", "coil",
				"There's a crate in Coil's boathouse. He has had his lunch on it for years, and never saw it.",
				"...I've put the lid back on. It didn't feel right, leaving it open.",
				errand("wick:crate", "Open the crate with Coil"), hits(FISHING, 25));
		tale("t_wick_5", "seam", HARD, "Nine Days", "odile",
				"\"Mum sewed a label in it. So that you can always be sent home, she said.\" The coat is still on its peg, in the mirror cottage.",
				"You've been standing out there for an hour with something over your arm. Come in, {hero}. Come in.",
				errand("wick:coat", "Find Odile's old coat in the mirror cottage"), xp(null, 0.06, 15000));
		tale("t_wick_6", "hearthstead", HARD, "Planting a Memory", "odile",
				"Grandmother Oak's seed is in the ground, by the gate that doesn't go anywhere. It wants echoes. Growing ones.",
				"{hero}? Come and look at this. Don't run. Come quickly, but don't run.",
				xp(FARMING, 0.12, 8000), hits(FORAGING, 400));
		tale("t_wick_7", "mirefen", MEDIUM, "Where To?", "odile",
				"For a thousand years Coil has been asking everybody where to. It's about time somebody told him.",
				"",
				errand("wick:coil", "Tell Coil where to go"));
		tale("t_wick_8", "wickby", MEDIUM, "Six Names", "",
				"Everybody in Wickby is standing exactly where they stood. They'll only wake for their own names, and nobody has said those for a very long time.",
				"",
				errand("wick:name", 6, "Wake six people in Wickby by calling them by name"));
		tale("t_wick_9", "wickby", HARD, "Wick, Wax and Fire", "barnaby",
				"The lantern isn't broken. It just needs a wick. The twins need thread, Ambrose needs wax, and the light has to come from home.",
				"Is that all of it? Can I carry it? I won't drop it. I only dropped the last one because of a BEE.",
				errand("wick:thread", "Ask Nix for the thread wicks are made of"), errand("wick:wax", "Ask Odile for wax from her bees"),
				errand("wick:fire", "Take a light from the great lantern in Hearthstead"), xp(null, 0.05, 15000));
		tale("t_wick_10", "wickby", HARD, "The Last of the Grey", "ambrose",
				"The bees have gone quiet. They only do that for one thing. Do something bright up there first, and then light the lantern.",
				"Hear that? That's bees, that is. All of them. Go and fetch her, lad. Lass. Lamplighter.",
				dev.softwarevault.lanternbound.game.quest.Goal.deed("boss:last_grey", 1, "Drive the last of the grey out of Wickby"), slayer("", 2, 1));
		tale("t_wick_11", "wickby", EASY, "You're Late", "odile",
				"One of them won't wake up, whatever you call her. Odile has put her good coat on. Meet her in Wickby, and bring something for supper.",
				"",
				errand("wick:home", "Meet Odile in Wickby"), hits(FARMING, 500));
	}

	private static void stillFolk() {
		tale("t_still_1", "stillcourt", EASY, "Sandwiches", "halden",
				"Seven people went up to see a sunset, a thousand years ago. They've eaten the sandwiches. They could do with a blanket, and something that isn't egg.",
				"Carrots! And these blankets smell of honey. Somebody's been very kind to us. We'd like to know who.",
				errand("still:blankets", "Ask Odile for blankets"), hits(FARMING, 400));
		tale("t_still_2", "stillcourt", MEDIUM, "What Was So Funny?", "posy",
				"Posy was laughing when the world stopped, and she's lost the end of it. Ask Marigold, Pell and Burlap for the funniest thing they know.",
				"Did you get some? Are they REALLY funny? Don't tell me yet! No, tell me!",
				errand("still:marigold", "Ask Marigold for something funny"), errand("still:pell", "Ask Pell for something funny"),
				errand("still:burlap", "Ask Burlap for something funny"), pests(6));
		tale("t_still_3", "lanternvale", MEDIUM, "Mister Pottle's Hat", "pottle",
				"He caught it. After a thousand years, he caught it. Now he daren't let go. What the man needs is a hatpin.",
				"A PIN! Of course! Come back, my dear fellow, my arms are killing me!",
				errand("still:pin", "Ask Toque in Lanternvale for a hatpin"), hits(COMBAT, 150));
		tale("t_still_4", "whisperwood", MEDIUM, "Five More Minutes", "ruth",
				"There's a wood where their street was. Somewhere in it there's a front door. Or there was, before a tree grew through it.",
				"That's ours. That's OUR knocker. Corin. CORIN! The lamplighter found the HOUSE!",
				errand("still:knocker", "Find what's left of a front door in Whisperwood"), hits(FORAGING, 250));
		tale("t_still_5", "stillcourt", HARD, "The Last Colour", "ines",
				"Ines has run out of sunset. Gold from the fields, red from the ash, and the blue that comes just after. And mix something, up there.",
				"Oh, that's it. That's IT. Don't move. Don't breathe on it. Come here and look.",
				errand("still:gold", "Ask Fenn in Haybarrow for gold"), errand("still:red", "Ask Sel in Cinder Reach for red"),
				errand("still:blue", "Ask Quenna on Starfall Rim for blue"), xp(ALCHEMY, 0.08, 3000));
		tale("t_still_6", "stillcourt", MEDIUM, "Eight Minutes Past Six", "tamber",
				"Everybody has a bit of the last minute. Old Tamber would like it back in one piece. Put it in order, and then show Odile.",
				"It's nine minutes past six. Do you know how long I've been waiting to say that?",
				errand("still:order", "Put the last minute back in order, at the Still Court"), errand("still:shown", "Show Odile the painting"),
				xp(null, 0.05, 12000));
		tale("t_still_7", "stillcourt", MEDIUM, "Somewhere to Be", "halden",
				"They can't sit on the path for ever. Talk to each of them, and help them choose where to go.",
				"There's nobody left on the path. It's very tidy. Even the crumbs have gone.",
				errand("still:home", 5, "Help the people of the Still Court find somewhere to be"), visitor(0, 5));
	}

	private static void brass() {
		tale("t_brass_1", "gulf", HARD, "Six Lanterns", "hollis",
				"The Gulp let go of everything it ever swallowed. Six old lanterns are lying about on the stones of the Gulf. They ought to go home.",
				"All six? Bring them here. Let me see them. Let me give them a wipe.",
				errand("lamp:brass@gulf", 6, "Find six old lanterns in the Gulf"), hits(COMBAT, 200, END));
		tale("t_brass_2", "mirefen", HARD, "If Found, Return to the Inn", "",
				"M. Reed, Mirefen. The brass gets warmer the nearer you come to the marsh.",
				"",
				errand("brass:marigold", "Bring Reed's lantern to the Lily Pad Inn"), errand("ghost:reed", "Walk the last of his round with him, on patrol in Mirefen"),
				errand("brass:stew", "Go back to the inn"), hits(FISHING, 30));
		tale("t_brass_3", "lanternvale", HARD, "Hands Off", "",
				"Sgt. M. Brin. You know a Brin. This one seems to have been in charge of him.",
				"",
				errand("brass:brin", "Bring the Sergeant's lantern to Captain Brin"), errand("ghost:maud", "Check the gates with her, on patrol in Lanternvale"),
				errand("brass:relieved", "Report to Captain Brin"), slayer("", 2, 1));
		tale("t_brass_4", "anvilheart", HARD, "Not a Prince Today", "",
				"Dorrin. Not a prince today. There's a second chair in the King's hall, with a cloth over it.",
				"",
				errand("brass:orrin", "Bring Dorrin's lantern to King Orrin"), errand("ghost:dorrin", "Take a turn round the galleries with him, on patrol in Anvilheart"),
				errand("brass:swap", "Go back to the King"), commission(5));
		tale("t_brass_5", "cinder", HARD, "A Handprint in Soot", "",
				"No name on this one. Only a hand, pressed into the soot, with a crooked little finger.",
				"",
				errand("brass:brakka", "Show Brakka the lantern with the handprint"), errand("ghost:skarn", "Do one more round with him, on patrol in Cinder Reach"),
				errand("brass:wall", "Go back to Brakka"), hits(COMBAT, 200, CRIMSON_ISLE));
		tale("t_brass_6", "haybarrow", HARD, "It's Tuck's Fault", "",
				"Hattie. If this has gone out, it's Tuck's fault. He ought to be told.",
				"",
				errand("brass:tuck", "Ask Tuck about Hattie"), errand("brass:burlap", "Show Burlap the lantern"),
				errand("ghost:hattie", "Do the north fields with her and Burlap, on patrol in Haybarrow"), errand("brass:coat", "Talk to Burlap again"));
		tale("t_brass_7", "ossuary", HARD, "Sorry", "",
				"W.P. And one more word, scratched underneath. This one never gets warm, wherever you take it.",
				"",
				errand("brass:ashlo", "Ask Ashlo about the sixth tomb"), errand("brass:rook", "Ask Rook who W.P. was"),
				errand("brass:wilf", "Give it back"), errand("ghost:wilf", "Go down the stairs with him again, on patrol in the Ossuary"));
		tale("t_brass_8", "longtable", HARD, "A Table for Nine", "hollis",
				"Nine of them set out. Hollis would like nine of them to sit down. There's only one table that keeps a place for people who are late.",
				"I've not sat down that long since the duck. Come up to the house, lamplighter. I've got something for you.",
				errand("brass:ladle", "Ask Mother Ladle to lay for nine"), errand("brass:table", "Sit down with them at the Long Table"), hits(FARMING, 2000));
	}
}
