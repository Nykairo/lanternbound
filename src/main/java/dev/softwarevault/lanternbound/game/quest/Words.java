package dev.softwarevault.lanternbound.game.quest;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;

/**
 * The words of a quest once it has been fitted to somebody. Texts leave gaps for what differs
 * from player to player: {tierup} ("tier III or higher"), {floorup}, {rarityup}, {rank} and
 * {arank}, {drop} and {adrop}, and {place}. Each comes from the first goal that has one, or
 * from a certain goal with its number in front, like {2floorup}.
 */
public final class Words {
	private static final Pattern GAP = Pattern.compile("\\{(\\d?)([a-z]+)\\}");
	private static final String[] DROPS = {"", "RARE", "VERY RARE", "CRAZY RARE", "INSANE"};
	private static final String[] PAST = {
			"The first job on this notice is crossed out. Underneath, in the same hand: \"You're past that one already. Do this instead.\"",
			"Somebody has thought about how far you've come up there, crossed out the old job and written this one in its place."};
	private static final String[] NOT_YET = {
			"The first job on this notice is crossed out. Underneath, in the same hand: \"That one can wait till you're further along. Do this instead.\"",
			"\"The old one is still a bit far off for you,\" says a little note pinned to it. \"This one isn't.\""};
	private static final String CHANGED = "What was asked at first can't be done where you stand up there. This will do just as well, and the story goes on all the same.";

	private Words() {
	}

	/** What the giver says about a quest, for the goals somebody actually got. */
	public static String text(QuestDef def, List<Goal> goals) {
		int other = 0;
		for (int i = 0; i < goals.size() && i < def.goals.size(); i++) {
			other += Fit.swapped(def.goals.get(i), goals.get(i)) ? 1 : 0;
		}
		String text = fill(def.text, goals);
		if (def.type == QuestDef.Type.STORY || other == 0) {
			// the story is told the way it goes, whatever somebody does up there for it
			return text;
		}
		if (def.anyOf && other < goals.size() && !gaps(text)) {
			// one of several ways to do it is another one now, and the rest still stands
			return text;
		}
		if (def.type == QuestDef.Type.TALE) {
			return CHANGED;
		}
		boolean past = false;
		for (Goal g : def.goals) {
			past |= g.kind == Goal.Kind.LEVEL_UP || g.kind == Goal.Kind.SKILL_XP || g.kind == Goal.Kind.SOUL;
		}
		String[] lines = past ? PAST : NOT_YET;
		return lines[Math.floorMod(def.id.hashCode(), lines.length)];
	}

	/** Whether a text still waits for something none of the goals has. */
	private static boolean gaps(String text) {
		Matcher m = GAP.matcher(text);
		while (m.find()) {
			if (!m.group().equals("{hero}")) {
				return true;
			}
		}
		return false;
	}

	static String fill(String text, List<Goal> goals) {
		if (text.indexOf('{') < 0) {
			return text;
		}
		Matcher m = GAP.matcher(text);
		StringBuilder sb = new StringBuilder();
		while (m.find()) {
			String word = null;
			if (!m.group(1).isEmpty()) {
				int i = Integer.parseInt(m.group(1)) - 1;
				word = i >= 0 && i < goals.size() ? word(goals.get(i), m.group(2)) : null;
			} else {
				for (Goal g : goals) {
					word = word(g, m.group(2));
					if (word != null) {
						break;
					}
				}
			}
			// something else in braces, like the hero's name, is somebody else's to fill in
			m.appendReplacement(sb, Matcher.quoteReplacement(word == null ? m.group() : sb.isEmpty() && m.start() == 0 ? capital(word) : word));
		}
		return m.appendTail(sb).toString();
	}

	/** "rare or better", "mythic" for the best there is, or "any kind" when the lowest will do. */
	private static String up(int min, String... names) {
		int i = Math.min(names.length - 1, min);
		return i <= 0 ? "any kind" : names[i] + (i < names.length - 1 ? " or better" : "");
	}

	private static String capital(String s) {
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}

	/** One gap filled from one goal, or null if this goal has nothing of the kind. */
	private static String word(Goal g, String gap) {
		return switch (gap) {
			case "tierup" -> {
				if (g.kind != Goal.Kind.SLAYER && g.kind != Goal.Kind.KUUDRA) {
					yield null;
				}
				SkyProfile.Slayer s = SkyProfile.Slayer.of(g.filter);
				int top = s == null ? 5 : s.tiers;
				yield g.min <= 1 ? "any tier" : "tier " + Goal.roman(g.min) + (g.min < top ? " or higher" : "");
			}
			case "floorup" -> {
				if (g.kind != Goal.Kind.DUNGEON && g.kind != Goal.Kind.DUNGEON_RANK) {
					yield null;
				}
				boolean master = g.filter.equals("M") && g.kind == Goal.Kind.DUNGEON || g.min > 7;
				int floor = g.min > 7 ? g.min - 7 : g.min;
				yield floor <= (master ? 1 : 0) ? master ? "any Master Mode floor" : "any floor"
						: (master ? "Master Mode floor " : "floor ") + floor + (floor < 7 ? " or deeper" : "");
			}
			case "rank" -> g.kind == Goal.Kind.DUNGEON_RANK ? g.filter : null;
			case "arank" -> g.kind == Goal.Kind.DUNGEON_RANK ? (g.filter.equals("B") ? "a " : "an ") + g.filter : null;
			case "rarityup" -> switch (g.kind) {
				case SEA_CREATURE -> up(g.min, "common", "uncommon", "rare", "epic", "legendary", "mythic");
				case VISITOR -> up(g.min, "common", "uncommon", "rare", "legendary", "mythic", "special");
				case TROPHY_FISH -> up(g.min, "bronze", "silver", "gold", "diamond");
				default -> null;
			};
			case "drop" -> g.kind == Goal.Kind.RARE_DROP && g.filter.isEmpty() ? DROPS[Math.min(4, Math.max(1, g.min))] : null;
			case "adrop" -> g.kind == Goal.Kind.RARE_DROP && g.filter.isEmpty() ? (g.min >= 4 ? "an " : "a ") + DROPS[Math.min(4, Math.max(1, g.min))] : null;
			case "place" -> switch (g.kind) {
				case SKILL_HITS, SKILL_XP, COMMISSION, SEA_CREATURE, AREA -> g.placeWords().isEmpty() ? "anywhere" : g.placeWords();
				default -> null;
			};
			default -> null;
		};
	}
}
