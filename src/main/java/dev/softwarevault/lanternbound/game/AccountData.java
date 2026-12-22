package dev.softwarevault.lanternbound.game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.look.SkinTones;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.util.Json;

/**
 * Small per-account notes: which slot is active, the SkyBlock skill levels last seen on each
 * profile (so quests can be sized before Hypixel shows the level again), the colours read
 * from the player's skin (so the hero wears them from the first frame) and the music heard so
 * far, for the songbook, which stays with the account from one story to the next.
 */
final class AccountData {
	/** The slot SkyBlock progress counts toward, or -1 for none. */
	int activeSlot = -1;
	private final Map<String, Map<String, Object>> levels = new LinkedHashMap<>();
	/** Which skin the colours were read from; null when they should be read again. */
	private String skinKey;
	private int[] skinTones;
	private final Set<String> songs = new LinkedHashSet<>();
	private boolean changed;

	@SuppressWarnings("unchecked")
	void load(Path folder) {
		activeSlot = -1;
		levels.clear();
		skinKey = null;
		skinTones = null;
		songs.clear();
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
			for (Object o : Json.arr(m, "songs")) {
				songs.add(String.valueOf(o));
			}
			Map<String, Object> skin = Json.obj(m, "skin");
			skinTones = HeroLook.read(Json.str(skin, "tones", ""));
			// colours from an older way of reading skins are worn until the skin has been read again
			if (skinTones != null && Json.num(skin, "version", 0) == SkinTones.VERSION) {
				String key = Json.str(skin, "key", "");
				skinKey = key.isEmpty() ? null : key;
			}
		} catch (IOException | RuntimeException e) {
			activeSlot = -1;
		}
	}

	void save(Path folder) {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("activeSlot", activeSlot);
		m.put("skillLevels", new LinkedHashMap<String, Object>(levels));
		m.put("songs", new java.util.ArrayList<Object>(songs));
		if (skinTones != null) {
			Map<String, Object> skin = new LinkedHashMap<>();
			skin.put("key", skinKey == null ? "" : skinKey);
			skin.put("version", SkinTones.VERSION);
			skin.put("tones", HeroLook.write(skinTones));
			m.put("skin", skin);
		}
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

	String skinKey() {
		return skinKey;
	}

	int[] skinTones() {
		return skinTones;
	}

	void skin(String key, int[] tones) {
		skinKey = key;
		skinTones = tones;
		changed = true;
	}

	/** Notes a piece of music as heard; true the first time. */
	boolean hear(String track) {
		if (songs.add(track)) {
			changed = true;
			return true;
		}
		return false;
	}

	Set<String> songs() {
		return Collections.unmodifiableSet(songs);
	}

	boolean changed() {
		return changed;
	}
}
