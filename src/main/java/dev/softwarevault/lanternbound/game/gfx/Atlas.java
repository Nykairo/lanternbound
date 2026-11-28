package dev.softwarevault.lanternbound.game.gfx;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The sprite index written by tools/art/build.py. */
public final class Atlas {
	public static final String INDEX = "/assets/lanternbound/content/atlas.txt";

	private final Map<String, Sprite> sprites = new HashMap<>();
	private final Map<Integer, Integer> advances = new HashMap<>();
	private final List<String> pageFiles = new ArrayList<>();
	private final List<int[]> pageSizes = new ArrayList<>();
	private final Sprite missing;

	private Atlas(BufferedReader in) throws IOException {
		String line;
		while ((line = in.readLine()) != null) {
			if (line.isEmpty() || line.startsWith("#")) {
				continue;
			}
			String[] p = line.split(" ");
			switch (p[0]) {
				case "page" -> {
					pageFiles.add(p[2]);
					pageSizes.add(new int[] {Integer.parseInt(p[3]), Integer.parseInt(p[4])});
				}
				case "s" -> sprites.put(p[1], new Sprite(p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]),
						Integer.parseInt(p[4]), Integer.parseInt(p[5]), Integer.parseInt(p[6]),
						Integer.parseInt(p[7]), Integer.parseInt(p[8])));
				case "f" -> advances.put(Integer.parseInt(p[1]), Integer.parseInt(p[2]));
				default -> {
				}
			}
		}
		Sprite m = sprites.get("ui.missing");
		missing = m != null ? m : new Sprite("missing", 0, 0, 0, 1, 1, 0, 0);
	}

	public static Atlas load() {
		try (InputStream raw = Atlas.class.getResourceAsStream(INDEX)) {
			if (raw == null) {
				throw new IllegalStateException("atlas index missing: " + INDEX);
			}
			return new Atlas(new BufferedReader(new InputStreamReader(raw, StandardCharsets.UTF_8)));
		} catch (IOException e) {
			throw new IllegalStateException("could not read atlas index", e);
		}
	}

	/** Returns the sprite or a visible placeholder, never null. */
	public Sprite get(String name) {
		Sprite s = sprites.get(name);
		return s != null ? s : missing;
	}

	public Sprite find(String name) {
		return sprites.get(name);
	}

	public boolean has(String name) {
		return sprites.containsKey(name);
	}

	public int advance(int codepoint) {
		Integer a = advances.get(codepoint);
		return a != null ? a : -1;
	}

	public int pageCount() {
		return pageFiles.size();
	}

	public String pageFile(int page) {
		return pageFiles.get(page);
	}

	public int pageWidth(int page) {
		return pageSizes.get(page)[0];
	}

	public int pageHeight(int page) {
		return pageSizes.get(page)[1];
	}

	public int size() {
		return sprites.size();
	}
}
