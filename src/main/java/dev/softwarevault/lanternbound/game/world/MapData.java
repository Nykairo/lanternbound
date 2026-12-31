package dev.softwarevault.lanternbound.game.world;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A parsed map file from assets/lanternbound/content/maps. Format, by section:
 * <pre>
 *   name Lanternvale        display name
 *   set town                tileset prefix for ground sprites
 *   size 56 40              width and height in tiles
 *   dark 0.4                0 = daylight, 1 = pitch black (the hero's lantern lights the way)
 *   sky dusk                what shows through void tiles
 *   music town
 *   ground                  then one text row per tile row, see {@link Terrain}
 *   props                   then one row per tile row, letters from the legend
 *   legend                  "T tree_oak" lines, adding to or overriding the default legend
 *   things                  npc, sign, exit, spawn, chest, board, patrol, trigger, light lines
 * </pre>
 */
public final class MapData {
	public record Placed(String prop, int tx, int ty) {
	}

	public record Thing(String type, String id, int x, int y, int x2, int y2, String target, String extra) {
	}

	public String id;
	public String name = "";
	public String set = "meadow";
	public int width;
	public int height;
	public float dark;
	public String sky = "none";
	public String music = "";
	public Terrain[] ground;
	public final List<Placed> props = new ArrayList<>();
	public final List<Thing> things = new ArrayList<>();
	public final Map<String, int[]> spawns = new LinkedHashMap<>();
	/** Other tunes for the place once something has happened: {flags, track}, first match wins. */
	public final List<String[]> musicRules = new ArrayList<>();

	private static final Map<Character, String> DEFAULT_LEGEND = new HashMap<>();

	static {
		String[] pairs = {
				"T tree_oak", "P tree_pine", "B tree_birch", "F tree_fruit", "G tree_big", "Y tree_mossy",
				"D tree_dead", "V tree_willow", "X tree_snow", "Z tree_crystal", "J tree_star",
				"b bush", "e bush_berry", "h bush_thorn", "M mushroom_big", "n mushroom_glow",
				"r rock_s", "R rock_l", "O ore_rock", "c crystal_s", "C crystal_l",
				"f flowers_a", "g flowers_b", "q flowers_c", "t grass_tuft", "w wheat", "l lily", "a cattail", "k fern",
				"- fence_h", "| fence_v", "+ fence_post", "L lamp", "W well", "x crate", "o barrel", "y haybale",
				"s scarecrow", "u stump", "j log", "m mushroom_s", "p pebbles", "v leaves", "i ice_spike",
				"z cactus", "d gravestone", "1 grave_cross", "Q pumpkin", "K web", "N cocoon", "E end_pillar",
				"I pillar", "U candles", "A brazier", "H bone_pile", "S snowman", "%" + " basalt", "& lava_rock"};
		for (String p : pairs) {
			DEFAULT_LEGEND.put(p.charAt(0), p.substring(2));
		}
	}

	public Terrain at(int tx, int ty) {
		if (tx < 0 || ty < 0 || tx >= width || ty >= height) {
			return Terrain.VOID;
		}
		return ground[ty * width + tx];
	}

	public int[] spawn(String name) {
		int[] s = spawns.get(name);
		if (s == null) {
			s = spawns.get("start");
		}
		if (s == null) {
			s = new int[] {width / 2, height / 2};
		}
		return s;
	}

	public List<Thing> things(String type) {
		List<Thing> out = new ArrayList<>();
		for (Thing t : things) {
			if (t.type.equals(type)) {
				out.add(t);
			}
		}
		return out;
	}

	// --- loading ------------------------------------------------------------------

	public static MapData load(String id) {
		String path = "/assets/lanternbound/content/maps/" + id + ".map";
		try (InputStream in = MapData.class.getResourceAsStream(path)) {
			if (in == null) {
				throw new IllegalStateException("missing map " + path);
			}
			BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			List<String> lines = new ArrayList<>();
			String line;
			while ((line = r.readLine()) != null) {
				lines.add(line);
			}
			return parse(id, lines);
		} catch (IOException e) {
			throw new IllegalStateException("could not read map " + id, e);
		}
	}

	public static MapData parse(String id, List<String> lines) {
		MapData m = new MapData();
		m.id = id;
		Map<Character, String> legend = new HashMap<>(DEFAULT_LEGEND);
		List<String> groundRows = new ArrayList<>();
		List<String> propRows = new ArrayList<>();
		String section = "head";
		for (String raw : lines) {
			if (raw.startsWith("#")) {
				continue;
			}
			String line = raw.stripTrailing();
			switch (line) {
				case "ground", "props", "legend", "things" -> {
					section = line;
					continue;
				}
				default -> {
				}
			}
			switch (section) {
				case "ground" -> groundRows.add(raw);
				case "props" -> propRows.add(raw);
				case "legend" -> {
					if (line.length() > 2) {
						legend.put(line.charAt(0), line.substring(2).trim());
					}
				}
				case "things" -> {
					if (!line.isBlank()) {
						m.readThing(line.trim());
					}
				}
				default -> m.readHeader(line.trim());
			}
		}
		if (m.width <= 0 || m.height <= 0) {
			throw new IllegalStateException(id + ": missing size line");
		}
		m.ground = new Terrain[m.width * m.height];
		for (int y = 0; y < m.height; y++) {
			String row = y < groundRows.size() ? groundRows.get(y) : "";
			for (int x = 0; x < m.width; x++) {
				m.ground[y * m.width + x] = x < row.length() ? Terrain.of(row.charAt(x)) : Terrain.VOID;
			}
		}
		for (int y = 0; y < Math.min(m.height, propRows.size()); y++) {
			String row = propRows.get(y);
			for (int x = 0; x < Math.min(m.width, row.length()); x++) {
				char c = row.charAt(x);
				if (c == '.' || c == ' ') {
					continue;
				}
				String prop = legend.get(c);
				if (prop == null) {
					throw new IllegalStateException(id + ": no legend entry for '" + c + "' at " + x + "," + y);
				}
				if (!Props.exists(prop)) {
					throw new IllegalStateException(id + ": unknown prop " + prop);
				}
				m.props.add(new Placed(prop, x, y));
			}
		}
		return m;
	}

	private void readHeader(String line) {
		if (line.isEmpty()) {
			return;
		}
		String[] p = line.split("\\s+", 2);
		String v = p.length > 1 ? p[1] : "";
		switch (p[0]) {
			case "name" -> name = v;
			case "set" -> set = v;
			case "size" -> {
				String[] s = v.split("\\s+");
				width = Integer.parseInt(s[0]);
				height = Integer.parseInt(s[1]);
			}
			case "dark" -> dark = Float.parseFloat(v);
			case "sky" -> sky = v;
			case "music" -> music = v;
			case "music_if" -> {
				String[] r = v.split("\\s+");
				musicRules.add(new String[] {r[0], r[1]});
			}
			default -> throw new IllegalStateException(id + ": unknown header " + p[0]);
		}
	}

	/**
	 * Thing lines:
	 * <pre>
	 * spawn NAME X Y
	 * npc ID X Y [FACING] [if:FLAG,!FLAG] [mark:FLAG,!FLAG]
	 * sign X Y text...
	 * exit X1 Y1 X2 Y2 REGION SPAWN
	 * chest ID X Y ITEM COUNT
	 * board X Y          (the region's quest notice board)
	 * patrol X Y         (patrol post)
	 * trigger ID X1 Y1 X2 Y2 LABEL [if:FLAG,!FLAG]
	 * use ID X Y LABEL VERB [if:FLAGS]
	 *                    (something to use, like a well to climb down: runs LABEL; VERB is the
	 *                    word on the button, with _ for spaces)
	 * lamp ID X Y KIND [if:FLAGS | need:FLAGS]
	 *                    (something to light, pop or pull: if hides it until, need shows it but
	 *                    keeps it cold until)
	 * propif NAME X Y FLAGS
	 *                    (a prop that is only there once the story says so, like an open gate)
	 * place NAME X Y     (a tile the code keeps something on: the statue, the graves, the party)
	 * prop NAME X Y      (a prop that has no legend letter)
	 * </pre>
	 */
	private void readThing(String line) {
		String[] p = line.split("\\s+");
		switch (p[0]) {
			case "spawn" -> spawns.put(p[1], new int[] {i(p[2]), i(p[3])});
			case "npc" -> {
				// optional trailing words: if:FLAG,!FLAG (present only then) and mark:FLAG,!FLAG (shows a "!")
				StringBuilder rest = new StringBuilder();
				for (int k = 5; k < p.length; k++) {
					rest.append(k > 5 ? " " : "").append(p[k]);
				}
				things.add(new Thing("npc", p[1], i(p[2]), i(p[3]), 0, 0, rest.toString(), p.length > 4 ? p[4] : "down"));
			}
			case "sign" -> things.add(new Thing("sign", "", i(p[1]), i(p[2]), 0, 0, "", line.split("\\s+", 4)[3]));
			case "exit" -> things.add(new Thing("exit", p[5], i(p[1]), i(p[2]), i(p[3]), i(p[4]), p[5], p[6]));
			case "chest" -> things.add(new Thing("chest", p[1], i(p[2]), i(p[3]), 0, 0, p[4], p.length > 5 ? p[5] : "1"));
			// optional if:FLAG: until then the board is there, but nobody can read it (label board_REGION)
			case "board" -> things.add(new Thing("board", "", i(p[1]), i(p[2]), 0, 0, "", p.length > 3 ? p[3].substring(3) : ""));
			case "patrol" -> things.add(new Thing("patrol", "", i(p[1]), i(p[2]), 0, 0, "", ""));
			case "trigger" -> things.add(new Thing("trigger", p[1], i(p[2]), i(p[3]), i(p[4]), i(p[5]), p[6],
					p.length > 7 && p[7].startsWith("if:") ? p[7].substring(3) : ""));
			case "lamp" -> things.add(new Thing("lamp", p[1], i(p[2]), i(p[3]), 0, 0, p[4], p.length > 5 ? p[5] : ""));
			case "use" -> things.add(new Thing("use", p[1], i(p[2]), i(p[3]), 0, 0, p[4], p[5] + (p.length > 6 ? " " + p[6] : "")));
			case "place" -> things.add(new Thing("place", p[1], i(p[2]), i(p[3]), 0, 0, "", ""));
			case "propif" -> {
				if (!Props.exists(p[1])) {
					throw new IllegalStateException(id + ": unknown prop " + p[1]);
				}
				things.add(new Thing("propif", p[1], i(p[2]), i(p[3]), 0, 0, "", p[4]));
			}
			case "prop" -> {
				if (!Props.exists(p[1])) {
					throw new IllegalStateException(id + ": unknown prop " + p[1]);
				}
				props.add(new Placed(p[1], i(p[2]), i(p[3])));
			}
			default -> throw new IllegalStateException(id + ": unknown thing '" + p[0] + "'");
		}
	}

	private static int i(String s) {
		return Integer.parseInt(s);
	}
}
