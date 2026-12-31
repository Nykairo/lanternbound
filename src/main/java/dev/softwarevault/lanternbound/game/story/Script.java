package dev.softwarevault.lanternbound.game.story;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The parsed story files (assets/lanternbound/content/story/*.txt). The format is meant
 * to be written by hand:
 * <pre>
 * === label
 * odile: A line of dialog, {gold}markup{/} allowed.
 * odile(happy): The bit in brackets picks a portrait mood.
 * ~: Narration, no speaker.
 * * A choice -> some_label
 * -> another_label
 * ?flag met_odile -> label     (also ?!flag, ?level N, ?item ID, ?quest ID, ?done ID, ?chapter N, ?choice KEY VALUE, ?coop)
 * ! command args
 * </pre>
 */
public final class Script {
	public sealed interface Line {
	}

	public record Say(String speaker, String mood, String text, List<Option> options) implements Line {
	}

	public record Option(String text, String target) {
	}

	public record Jump(String target) implements Line {
	}

	public record Cond(String test, String[] args, boolean negate, String target) implements Line {
	}

	public record Cmd(String name, String[] args, String target) implements Line {
	}

	private final Map<String, List<Line>> labels = new LinkedHashMap<>();
	private final Map<String, String> origin = new LinkedHashMap<>();

	public List<Line> label(String name) {
		return labels.get(name);
	}

	public boolean has(String name) {
		return labels.containsKey(name);
	}

	public Map<String, List<Line>> all() {
		return labels;
	}

	public String origin(String label) {
		return origin.getOrDefault(label, "?");
	}

	public static final String[] FILES = {
			"prologue", "lanternvale", "haybarrow", "whisperwood", "silkthorn", "anvilheart", "mirefen",
			"cinder", "ossuary", "starfall", "seam", "stillcourt", "side", "people", "tales",
			// Act II: the Night Road, one file per hour, then the tales told along it
			"night", "gloaming", "longtable", "storybook", "dreamsea", "owlwood", "midnight", "gulf",
			"nightmill", "wolfhour", "rimeglass", "choir", "daybreak", "nighttales",
			// the sky's festivals and mayors, and the secrets hidden all over
			"isles", "secrets",
			// the house, the hat stall and the rematch bell
			"keepsakes",
			// the long stories, told alongside all of it
			"goosepost", "amasround", "wickby", "brass", "stillfolk",
			// and what comes of it: a letter a day
			"post",
			// the big moments, painted
			"moments"};

	public static Script loadAll() {
		Script s = new Script();
		for (String file : FILES) {
			String path = "/assets/lanternbound/content/story/" + file + ".txt";
			try (InputStream in = Script.class.getResourceAsStream(path)) {
				if (in == null) {
					throw new IllegalStateException("missing story file " + path);
				}
				BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
				List<String> lines = new ArrayList<>();
				String line;
				while ((line = r.readLine()) != null) {
					lines.add(line);
				}
				s.parse(file, lines);
			} catch (IOException e) {
				throw new IllegalStateException("could not read " + path, e);
			}
		}
		return s;
	}

	public void parse(String file, List<String> lines) {
		List<Line> current = null;
		String currentName = null;
		int n = 0;
		for (String raw : lines) {
			n++;
			String line = raw.strip();
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			if (line.startsWith("===")) {
				currentName = line.substring(3).strip();
				if (labels.containsKey(currentName)) {
					throw new IllegalStateException(file + ":" + n + " duplicate label " + currentName);
				}
				current = new ArrayList<>();
				labels.put(currentName, current);
				origin.put(currentName, file + ":" + n);
				continue;
			}
			if (current == null) {
				throw new IllegalStateException(file + ":" + n + " text before any label");
			}
			if (line.startsWith("* ")) {
				int arrow = line.lastIndexOf("->");
				if (arrow < 0 || current.isEmpty() || !(current.get(current.size() - 1) instanceof Say say)) {
					throw new IllegalStateException(file + ":" + n + " a choice must follow a line of dialog");
				}
				say.options().add(new Option(line.substring(2, arrow).strip(), line.substring(arrow + 2).strip()));
				continue;
			}
			if (line.startsWith("->")) {
				current.add(new Jump(line.substring(2).strip()));
				continue;
			}
			if (line.startsWith("?")) {
				int arrow = line.lastIndexOf("->");
				if (arrow < 0) {
					throw new IllegalStateException(file + ":" + n + " condition without ->");
				}
				String[] parts = line.substring(1, arrow).strip().split("\\s+");
				boolean negate = parts[0].startsWith("!");
				String test = negate ? parts[0].substring(1) : parts[0];
				String[] args = new String[parts.length - 1];
				System.arraycopy(parts, 1, args, 0, args.length);
				current.add(new Cond(test, args, negate, line.substring(arrow + 2).strip()));
				continue;
			}
			if (line.startsWith("!")) {
				String body = line.substring(1).strip();
				String target = "";
				int arrow = body.lastIndexOf("->");
				if (arrow >= 0) {
					target = body.substring(arrow + 2).strip();
					body = body.substring(0, arrow).strip();
				}
				String[] parts = body.split("\\s+");
				String[] args = new String[parts.length - 1];
				System.arraycopy(parts, 1, args, 0, args.length);
				current.add(new Cmd(parts[0], args, target));
				continue;
			}
			int colon = line.indexOf(':');
			if (colon <= 0) {
				throw new IllegalStateException(file + ":" + n + " can't read line: " + line);
			}
			String who = line.substring(0, colon).strip();
			String text = line.substring(colon + 1).strip();
			String mood = "neutral";
			int paren = who.indexOf('(');
			if (paren > 0 && who.endsWith(")")) {
				mood = who.substring(paren + 1, who.length() - 1);
				who = who.substring(0, paren);
			}
			current.add(new Say(who, mood, text, new ArrayList<>()));
		}
	}

	/** Joins the args from a command back into free text (for !title and friends). */
	public static String rest(String[] args, int from) {
		StringBuilder sb = new StringBuilder();
		for (int i = from; i < args.length; i++) {
			if (i > from) {
				sb.append(' ');
			}
			sb.append(args[i]);
		}
		return sb.toString();
	}
}
