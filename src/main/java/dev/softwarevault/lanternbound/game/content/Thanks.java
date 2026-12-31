package dev.softwarevault.lanternbound.game.content;

import java.util.Map;

/**
 * What people up in the isles say when the echo of a job they asked for comes down. Notices
 * written with their own thank-you use that; the rest pick one of these, the same one every
 * time for the same notice, so a quest you've done before sounds the way you remember it.
 */
final class Thanks {
	private static final Map<String, String[]> LINES = Map.ofEntries(
			Map.entry("odile", new String[] {
					"There! I felt that one all the way down in my teacup.",
					"Lovely work, {hero}. The kettle's on, if you've time for a cup."}),
			Map.entry("pip", new String[] {
					"Pip! Pip pip!",
					"Pip pip pip! Pip!"}),
			Map.entry("brin", new String[] {
					"Good work. The watch sleeps easier. Well, the watch sleeps. That's new.",
					"Clean job, no complaints. I'll think of some later."}),
			Map.entry("townsfolk_a", new String[] {
					"That'll keep the lamps fed till the weekend. Ta.",
					"Coal and gossip, lamplighter. You brought the coal. Fancy some gossip?"}),
			Map.entry("townsfolk_b", new String[] {
					"Fresh flour! I could hug you. I won't. I've got dough on my hands.",
					"That's a week of loaves, that is. Come by for a crust."}),
			Map.entry("townsfolk_c", new String[] {
					"Noted, logged, appreciated. Carry on."}),
			Map.entry("pell", new String[] {
					"Ha! Knew you could. Well, I bet you couldn't, but I'm delighted to lose."}),
			Map.entry("rook", new String[] {
					"Hmph. Not bad. Back in my day we'd have done it slower.",
					"Good. My knees thank you. The rest of me is still deciding."}),
			Map.entry("quill", new String[] {
					"Marvellous. I'm writing it down. Footnote seventeen: the lamplighter was splendid.",
					"Shh. I'm very excited, but quietly."}),
			Map.entry("bramble", new String[] {
					"Splendid! I'll mention you in my next speech. There's always a next speech.",
					"The Mayor's office thanks you. And the Mayor thanks you. I'm the Mayor."}),
			Map.entry("tamsin", new String[] {
					"You did it! I'm telling everyone. I've already told three people."}),
			Map.entry("garran", new String[] {
					"Mm. Good. That's a story for the forge."}),
			Map.entry("tuck", new String[] {
					"That's a proper harvest echo. The barley's standing up straighter already.",
					"Lovely. In the barn it goes. The barn's getting awful full of echoes."}),
			Map.entry("burlap", new String[] {
					"I felt that one right up my straw! Thank you!",
					"Was that you? It was, wasn't it. I'm going to tell the crows."}),
			Map.entry("fenn", new String[] {
					"Wow! Did you see that? Of course you saw it, you did it!",
					"I'm going to be a lamplighter when I grow up. I've decided. Just now."}),
			Map.entry("sable", new String[] {
					"Nicely done. The trees are gossiping about you. I hope you don't mind.",
					"Good wood, good work. Come and trade when you're passing."}),
			Map.entry("elm", new String[] {
					"The roots felt that. Old wood remembers kindness.",
					"Well done. The forest breathes a little easier."}),
			Map.entry("grandmother", new String[] {
					"Ahh. That reached all the way down to my oldest root, little one.",
					"I will remember this. I am very good at remembering, now."}),
			Map.entry("ysolde", new String[] {
					"A clean hunt. The moonlight approves.",
					"Well tracked. Lunewild will remember your footsteps."}),
			Map.entry("nix", new String[] {
					"You did it! I'm doing a little dance. With all my legs.",
					"Thank you thank you thank you! Mother says thank you too. Very quietly."}),
			Map.entry("vey", new String[] {
					"The threads are calmer. Thank you, lamplighter.",
					"A fine piece of work. Even the silk agrees."}),
			Map.entry("orrin", new String[] {
					"By my beard! A worthy echo. The forge sings of it.",
					"Well struck, lamplighter. Anvilheart owes you a mug."}),
			Map.entry("delva", new String[] {
					"Tidy work. I'll mark it on the tally board.",
					"Good shift. Go have a sit down. That's an order."}),
			Map.entry("gizzle", new String[] {
					"Ooh, shiny! That one goes straight in the plan.",
					"Lovely doing business with you! Mostly legal business!"}),
			Map.entry("lumen", new String[] {
					"oh. that was warm. thank you.",
					"i felt that all the way through. like sunlight. almost."}),
			Map.entry("marigold", new String[] {
					"Oh, you darling! Supper's on the house tonight.",
					"Well done, love! Coil even smiled. Don't tell him I saw."}),
			Map.entry("coil", new String[] {
					"...Good.",
					"The water heard that. It's quieter now."}),
			Map.entry("brakka", new String[] {
					"HAH! That is how it is done! The clans will sing about you!",
					"Strong work! You smell of fire and victory. Mostly fire."}),
			Map.entry("sel", new String[] {
					"Excellent. I've filed it under Extraordinary. It's a short file.",
					"Most satisfactory. I may add a footnote in your honour."}),
			Map.entry("ashlo", new String[] {
					"The old ones would be glad. I'm glad.",
					"Rest well tonight, lamplighter. You've earned it."}),
			Map.entry("quenna", new String[] {
					"I saw this coming. I'm still pleased.",
					"The stars said you would. The stars are rarely this polite."}),
			Map.entry("young_odile", new String[] {
					"Wow. Are all lamplighters this good at things?",
					"One more knot tied. Thanks, stranger. Funny, you don't feel like a stranger."}),
			Map.entry("tinsel", new String[] {
					"Ho! That warms an old heart. There's cocoa at the workshop with your name on it.",
					"Splendid! I'll ring a bell for that. I'll ring several."}),
			Map.entry("ama", new String[] {
					"Thank you. It's beautiful, all of it.",
					"I felt that. Like the light through a window."}),
			Map.entry("hester", new String[] {
					"There's a good soul. Sit down, you're letting the tea go cold.",
					"Look at that. And not a scratch on you. Eat something anyway."}),
			Map.entry("barnaby", new String[] {
					"I saw it from the LANTERN! I saw it FIRST!",
					"YES! That's going in my LOG! I've got a log now!"}),
			Map.entry("ambrose", new String[] {
					"The bees told me before you got here. They're very pleased.",
					"Listen to that. That's the happy one."}),
			Map.entry("hettie", new String[] {
					"Lottie said you wouldn't. She owes me a wick.",
					"That's the lot! Until tomorrow. It's always until tomorrow."}),
			Map.entry("lottie", new String[] {
					"Finally. Somebody who finishes things.",
					"Hettie says thank you. I say it was about time. We mean the same."}),
			Map.entry("thimble", new String[] {
					"Full marks. I don't give those out.",
					"Very neat work. I've pinned it up where the children can see it."}),
			Map.entry("dunstan", new String[] {
					"Wha? Oh. That's grand, that is. Put it in the boat.",
					"Much obliged. I'd have done it myself, only I was busy lying down."}));

	private Thanks() {
	}

	/** A thank-you from this person for this notice, or nothing if they're the quiet sort. */
	static String line(String giver, String questId) {
		String[] lines = LINES.get(giver);
		if (lines == null) {
			return "";
		}
		return lines[Math.floorMod(questId.hashCode(), lines.length)];
	}
}
