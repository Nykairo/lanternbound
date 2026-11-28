package dev.softwarevault.lanternbound.game.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimal JSON reader and writer. Objects become {@link LinkedHashMap}s (so key order
 * survives a round trip), arrays become {@link ArrayList}s, numbers become {@link Long}
 * when they have no fraction and {@link Double} otherwise.
 *
 * <p>The game core cannot see Minecraft's bundled Gson, and saves only need the basics.
 */
public final class Json {
	private Json() {
	}

	public static Object parse(String text) {
		Reader r = new Reader(text);
		r.skipWs();
		Object value = r.value();
		r.skipWs();
		if (r.pos != text.length()) {
			throw r.error("trailing data");
		}
		return value;
	}

	@SuppressWarnings("unchecked")
	public static Map<String, Object> parseObject(String text) {
		Object value = parse(text);
		if (!(value instanceof Map)) {
			throw new IllegalArgumentException("expected a JSON object");
		}
		return (Map<String, Object>) value;
	}

	public static String write(Object value) {
		StringBuilder sb = new StringBuilder(256);
		write(sb, value, -1, 0);
		return sb.toString();
	}

	/** Same as {@link #write} but indented with tabs, for files people may open. */
	public static String writePretty(Object value) {
		StringBuilder sb = new StringBuilder(512);
		write(sb, value, 0, 0);
		sb.append('\n');
		return sb.toString();
	}

	private static void write(StringBuilder sb, Object v, int indent, int depth) {
		if (v == null) {
			sb.append("null");
		} else if (v instanceof String s) {
			quote(sb, s);
		} else if (v instanceof Boolean b) {
			sb.append(b ? "true" : "false");
		} else if (v instanceof Double d) {
			if (d.isNaN() || d.isInfinite()) {
				sb.append('0');
			} else if (d == Math.rint(d) && Math.abs(d) < 1e15) {
				sb.append((long) (double) d).append(".0");
			} else {
				sb.append(d);
			}
		} else if (v instanceof Float f) {
			write(sb, (double) f, indent, depth);
		} else if (v instanceof Number n) {
			sb.append(n.longValue());
		} else if (v instanceof Map<?, ?> map) {
			sb.append('{');
			boolean first = true;
			for (Map.Entry<?, ?> e : map.entrySet()) {
				if (!first) {
					sb.append(',');
				}
				first = false;
				newline(sb, indent, depth + 1);
				quote(sb, String.valueOf(e.getKey()));
				sb.append(indent >= 0 ? ": " : ":");
				write(sb, e.getValue(), indent, depth + 1);
			}
			if (!map.isEmpty()) {
				newline(sb, indent, depth);
			}
			sb.append('}');
		} else if (v instanceof Iterable<?> list) {
			sb.append('[');
			boolean first = true;
			boolean any = false;
			for (Object o : list) {
				if (!first) {
					sb.append(',');
				}
				first = false;
				any = true;
				newline(sb, indent, depth + 1);
				write(sb, o, indent, depth + 1);
			}
			if (any) {
				newline(sb, indent, depth);
			}
			sb.append(']');
		} else {
			quote(sb, v.toString());
		}
	}

	private static void newline(StringBuilder sb, int indent, int depth) {
		if (indent < 0) {
			return;
		}
		sb.append('\n');
		for (int i = 0; i < depth; i++) {
			sb.append('\t');
		}
	}

	private static void quote(StringBuilder sb, String s) {
		sb.append('"');
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
				case '"' -> sb.append("\\\"");
				case '\\' -> sb.append("\\\\");
				case '\n' -> sb.append("\\n");
				case '\r' -> sb.append("\\r");
				case '\t' -> sb.append("\\t");
				default -> {
					if (c < 0x20) {
						sb.append(String.format("\\u%04x", (int) c));
					} else {
						sb.append(c);
					}
				}
			}
		}
		sb.append('"');
	}

	private static final class Reader {
		final String s;
		int pos;

		Reader(String s) {
			this.s = s;
		}

		IllegalArgumentException error(String what) {
			return new IllegalArgumentException("bad JSON at " + pos + ": " + what);
		}

		void skipWs() {
			while (pos < s.length()) {
				char c = s.charAt(pos);
				if (c == ' ' || c == '\n' || c == '\r' || c == '\t') {
					pos++;
				} else {
					break;
				}
			}
		}

		Object value() {
			if (pos >= s.length()) {
				throw error("unexpected end");
			}
			char c = s.charAt(pos);
			return switch (c) {
				case '{' -> object();
				case '[' -> array();
				case '"' -> string();
				case 't' -> literal("true", Boolean.TRUE);
				case 'f' -> literal("false", Boolean.FALSE);
				case 'n' -> literal("null", null);
				default -> number();
			};
		}

		Object literal(String word, Object result) {
			if (!s.startsWith(word, pos)) {
				throw error("expected " + word);
			}
			pos += word.length();
			return result;
		}

		Map<String, Object> object() {
			Map<String, Object> map = new LinkedHashMap<>();
			pos++;
			skipWs();
			if (peek() == '}') {
				pos++;
				return map;
			}
			while (true) {
				skipWs();
				if (peek() != '"') {
					throw error("expected key");
				}
				String key = string();
				skipWs();
				if (peek() != ':') {
					throw error("expected ':'");
				}
				pos++;
				skipWs();
				map.put(key, value());
				skipWs();
				char c = peek();
				pos++;
				if (c == '}') {
					return map;
				}
				if (c != ',') {
					throw error("expected ',' or '}'");
				}
			}
		}

		List<Object> array() {
			List<Object> list = new ArrayList<>();
			pos++;
			skipWs();
			if (peek() == ']') {
				pos++;
				return list;
			}
			while (true) {
				skipWs();
				list.add(value());
				skipWs();
				char c = peek();
				pos++;
				if (c == ']') {
					return list;
				}
				if (c != ',') {
					throw error("expected ',' or ']'");
				}
			}
		}

		char peek() {
			if (pos >= s.length()) {
				throw error("unexpected end");
			}
			return s.charAt(pos);
		}

		String string() {
			StringBuilder sb = new StringBuilder();
			pos++;
			while (true) {
				if (pos >= s.length()) {
					throw error("unterminated string");
				}
				char c = s.charAt(pos++);
				if (c == '"') {
					return sb.toString();
				}
				if (c != '\\') {
					sb.append(c);
					continue;
				}
				if (pos >= s.length()) {
					throw error("bad escape");
				}
				char e = s.charAt(pos++);
				switch (e) {
					case '"', '\\', '/' -> sb.append(e);
					case 'n' -> sb.append('\n');
					case 'r' -> sb.append('\r');
					case 't' -> sb.append('\t');
					case 'b' -> sb.append('\b');
					case 'f' -> sb.append('\f');
					case 'u' -> {
						if (pos + 4 > s.length()) {
							throw error("bad unicode escape");
						}
						sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16));
						pos += 4;
					}
					default -> throw error("bad escape \\" + e);
				}
			}
		}

		Object number() {
			int start = pos;
			boolean fraction = false;
			while (pos < s.length()) {
				char c = s.charAt(pos);
				if ((c >= '0' && c <= '9') || c == '-' || c == '+') {
					pos++;
				} else if (c == '.' || c == 'e' || c == 'E') {
					fraction = true;
					pos++;
				} else {
					break;
				}
			}
			if (start == pos) {
				throw error("unexpected character");
			}
			String num = s.substring(start, pos);
			try {
				if (!fraction) {
					return Long.parseLong(num);
				}
				return Double.parseDouble(num);
			} catch (NumberFormatException ex) {
				throw error("bad number " + num);
			}
		}
	}

	// Helpers for reading loosely typed values without a pile of casts at call sites.

	public static String str(Map<String, Object> m, String key, String def) {
		Object v = m.get(key);
		return v instanceof String s ? s : def;
	}

	public static long num(Map<String, Object> m, String key, long def) {
		Object v = m.get(key);
		return v instanceof Number n ? n.longValue() : def;
	}

	public static double dbl(Map<String, Object> m, String key, double def) {
		Object v = m.get(key);
		return v instanceof Number n ? n.doubleValue() : def;
	}

	public static boolean bool(Map<String, Object> m, String key, boolean def) {
		Object v = m.get(key);
		return v instanceof Boolean b ? b : def;
	}

	@SuppressWarnings("unchecked")
	public static Map<String, Object> obj(Map<String, Object> m, String key) {
		Object v = m.get(key);
		return v instanceof Map ? (Map<String, Object>) v : new LinkedHashMap<>();
	}

	@SuppressWarnings("unchecked")
	public static List<Object> arr(Map<String, Object> m, String key) {
		Object v = m.get(key);
		return v instanceof List ? (List<Object>) v : new ArrayList<>();
	}
}
