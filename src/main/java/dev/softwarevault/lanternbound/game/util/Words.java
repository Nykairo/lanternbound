package dev.softwarevault.lanternbound.game.util;

import java.util.Locale;

/** The small print of English: which article a name takes, and how a number of things is said. */
public final class Words {
	private Words() {
	}

	/**
	 * A name the way a sentence takes it: "a Griffin Feather", "an Aspect of the End", but plain
	 * "Shadow Boots" and "something rare".
	 */
	public static String a(String name) {
		if (name.isEmpty() || !Character.isUpperCase(name.charAt(0)) || name.startsWith("The ")) {
			return name;
		}
		// what it is comes before "of": the Aspect of the Dragons is one aspect
		int of = name.indexOf(" of ");
		String thing = (of > 0 ? name.substring(0, of) : name).toLowerCase(Locale.ROOT);
		if (thing.endsWith("s") && !thing.endsWith("ss") && !thing.endsWith("us") && !thing.endsWith("is") && !thing.endsWith("'s")) {
			return name;
		}
		boolean vowel = "aeiou".indexOf(thing.charAt(0)) >= 0 && !thing.matches("(uni(?!n|m)|use|euro|one\\b|ute|uti).*");
		return (vowel ? "an " : "a ") + name;
	}

	/** "1 block" or "1,204 blocks". */
	public static String count(long n, String thing) {
		return Mth.group(n) + " " + thing + (n == 1 ? "" : "s");
	}

	/** "once", "twice" or "12 times". */
	public static String times(long n) {
		return n == 1 ? "once" : n == 2 ? "twice" : Mth.group(n) + " times";
	}

	/** The same words at the start of a sentence. */
	public static String capital(String s) {
		return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}
}
