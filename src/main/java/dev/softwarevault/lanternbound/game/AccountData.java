package dev.softwarevault.lanternbound.game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.util.Json;

/**
 * Small per-account notes: which slot is active and the SkyBlock skill levels last seen
 * on each profile (so quests can be sized before Hypixel shows the level again).
 */
final class AccountData {
	/** The slot SkyBlock progress counts toward, or -1 for none. */
	int activeSlot = -1;
	private final Map<String, Map<String, Object>> levels = new LinkedHashMap<>();
	private boolean changed;

	@SuppressWarnings("unchecked")
	void load(Path folder) {
		activeSlot = -1;
		levels.clear();
		Path f = folder.resolve("account.json");
		if (!Files.exists(f)) {
			return;
		}
		try {
			Map<String, Object> m = Json.parseObject(Files.readString(f, StandardCharsets.UTF_8));
			activeSlot = (int) Json.num(m, "activeSlot", -1);
			for (Map.Entry<String, Object> e : Json.obj(m, "skillLevels").entrySet()) {
				if (e.getValue() instanceof Map) {
					levels.put(e.getKey(), new LinkedHashMap<>((Map<String, Object>) e.getValue()));
				}
			}
		} catch (IOException | RuntimeException e) {
			activeSlot = -1;
		}
	}

	void save(Path folder) {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("activeSlot", activeSlot);
		m.put("skillLevels", new LinkedHashMap<String, Object>(levels));
		try {
			Files.createDirectories(folder);
			Files.writeString(folder.resolve("account.json"), Json.writePretty(m), StandardCharsets.UTF_8);
			changed = false;
		} catch (IOException e) {
			// best effort
		}
	}

	void remember(String profile, Skill skill, int level) {
		String key = profile.isEmpty() ? "default" : profile;
		Map<String, Object> p = levels.computeIfAbsent(key, k -> new LinkedHashMap<>());
		Object old = p.put(skill.name(), (long) level);
		if (old == null || ((Number) old).intValue() != level) {
			changed = true;
		}
	}

	int recall(String profile, Skill skill) {
		Map<String, Object> p = levels.get(profile.isEmpty() ? "default" : profile);
		if (p == null && !profile.isEmpty()) {
			p = levels.get("default");
		}
		if (p != null && p.get(skill.name()) instanceof Number n) {
			return n.intValue();
		}
		return -1;
	}

	boolean changed() {
		return changed;
	}
}
