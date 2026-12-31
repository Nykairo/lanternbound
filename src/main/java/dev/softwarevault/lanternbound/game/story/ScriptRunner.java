package dev.softwarevault.lanternbound.game.story;

import java.util.List;

/**
 * Steps through a label one line at a time. Plain lines are shown by the dialog box,
 * conditions and jumps resolve immediately, commands go to the {@link Host}. A command
 * can ask the runner to wait (a walk, a fade, a boss fight) and resume later.
 */
public final class ScriptRunner {
	/** What the runner needs from the game. */
	public interface Host {
		boolean test(String test, String[] args);

		/** Runs a command. Returns true if the script should pause until {@link #resume} is called. */
		boolean command(ScriptRunner runner, Script.Cmd cmd);

		String expand(String text);
	}

	/** Told about every label a runner enters. Tests use it to see which parts of the story were played. */
	public static volatile java.util.function.Consumer<String> watcher;

	private final Script script;
	private final Host host;
	private List<Script.Line> lines;
	private String label;
	private int index;
	private Script.Say current;
	/** The command that is being waited for shows something: whoever leaves in the middle of it sees it again. */
	private boolean showing;
	private boolean waiting;
	private boolean finished;
	private int guard;

	public ScriptRunner(Script script, Host host, String label) {
		this.script = script;
		this.host = host;
		goTo(label);
	}

	public String label() {
		return label;
	}

	/**
	 * Where it is, as a few words that go into the save: the label, the number of the line, and what that
	 * line says, boiled down to a number. Empty when there is nothing left to tell.
	 */
	public String place() {
		if (finished) {
			return "";
		}
		int at = current != null || waiting && showing ? index - 1 : index;
		return label + " " + at + " " + said(lines, at);
	}

	private static int said(List<Script.Line> lines, int at) {
		return at >= 0 && at < lines.size() && lines.get(at) instanceof Script.Say s ? s.text().hashCode() : 0;
	}

	/**
	 * Goes on from a {@link #place()}, or null when that label is gone. Should the story have been rewritten in
	 * the meantime, it looks for the same words, and starts the label over if they aren't there any more.
	 */
	public static ScriptRunner from(Script script, Host host, String place) {
		String[] a = place.split(" ");
		if (a.length != 3 || !script.has(a[0])) {
			return null;
		}
		ScriptRunner r = new ScriptRunner(script, host, a[0]);
		int at = Integer.parseInt(a[1]);
		int words = Integer.parseInt(a[2]);
		if (at < 0 || at > r.lines.size() || said(r.lines, at) != words) {
			at = 0;
			for (int i = 0; i < r.lines.size() && words != 0; i++) {
				if (said(r.lines, i) == words) {
					at = i;
				}
			}
		}
		r.index = at;
		return r;
	}

	public boolean finished() {
		return finished;
	}

	public boolean waiting() {
		return waiting;
	}

	public Script.Say current() {
		return current;
	}

	public void goTo(String target) {
		List<Script.Line> l = script.label(target);
		if (l == null) {
			throw new IllegalStateException("story label not found: " + target);
		}
		label = target;
		lines = l;
		index = 0;
		java.util.function.Consumer<String> w = watcher;
		if (w != null) {
			w.accept(target);
		}
	}

	/** Called by the host when an async command is done. */
	public void resume() {
		waiting = false;
	}

	public void stop() {
		finished = true;
		current = null;
	}

	/**
	 * Advances to the next line that needs the player (a Say), or until a command asks to
	 * wait, or to the end.
	 */
	public void advance() {
		current = null;
		guard = 0;
		while (!finished && !waiting) {
			if (index >= lines.size()) {
				finished = true;
				return;
			}
			if (++guard > 2000) {
				throw new IllegalStateException("story loop without dialog in " + label);
			}
			Script.Line line = lines.get(index++);
			switch (line) {
				case Script.Say say -> {
					current = new Script.Say(say.speaker(), say.mood(), host.expand(say.text()), say.options());
					return;
				}
				case Script.Jump jump -> goTo(jump.target());
				case Script.Cond cond -> {
					if (host.test(cond.test(), cond.args()) != cond.negate()) {
						goTo(cond.target());
					}
				}
				case Script.Cmd cmd -> {
					if (cmd.name().equals("end")) {
						finished = true;
						return;
					}
					if (host.command(this, cmd)) {
						waiting = true;
						showing = List.of("vision", "title", "letter").contains(cmd.name());
						return;
					}
				}
			}
		}
	}

	/** The player picked option i of the current line. */
	public void choose(int i) {
		if (current == null || i < 0 || i >= current.options().size()) {
			return;
		}
		String target = current.options().get(i).target();
		goTo(target);
		advance();
	}
}
