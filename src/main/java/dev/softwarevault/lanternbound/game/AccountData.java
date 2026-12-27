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
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.util.Json;

/**
 * Small per-account notes: which slot is active, what is known about the player on each of
 * their SkyBlock profiles (so quests can be fitted before Hypixel shows it again), the colours read
 * from the player's skin (so the hero wears them from the first frame) and the music heard so
 * far, for the songbook, which stays with the account from one story to the next.
 */
final class AccountData {
	/** The slot SkyBlock progress counts toward, or -1 for none. */
	int activeSlot = -1;
	/** What is known about each SkyBlock profile, by its name; "default" until SkyBlock has said one. */
	private final Map<String, SkyProfile> sky = new LinkedHashMap<>();
	private final Map<String, Integer> skySaved = new LinkedHashMap<>();
	private String lastProfile = "default";
	/** Which skin the colours were read from; null when they should be read again. */
	private String skinKey;
	private int[] skinTones;
	private final Set<String> songs = new LinkedHashSet<>();
	private boolean changed;

	@SuppressWarnings("unchecked")
	void load(Path folder) {
		activeSlot = -1;
		sky.clear();
		skySaved.clear();
		lastProfile = "default";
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
			for (Map.Entry<String, Object> e : Json.obj(m, "skyblock").entrySet()) {
				if (e.getValue() instanceof Map) {
					sky.put(e.getKey(), named(e.getKey(), SkyProfile.fromJson((Map<String, Object>) e.getValue())));
				}
			}
			// before 1.5 only the skill levels were kept
			for (Map.Entry<String, Object> e : Json.obj(m, "skillLevels").entrySet()) {
				if (e.getValue() instanceof Map && !sky.containsKey(e.getKey())) {
					SkyProfile old = new SkyProfile();
					for (Skill s : Skill.values()) {
						int level = (int) Json.num((Map<String, Object>) e.getValue(), s.name(), -1);
						if (level >= 0) {
							old.learn(s, level);
						}
					}
					sky.put(e.getKey(), named(e.getKey(), old));
				}
			}
			lastProfile = Json.str(m, "lastProfile", sky.isEmpty() ? "default" : sky.keySet().iterator().next());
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
		Map<String, Object> all = new LinkedHashMap<>();
		sky.forEach((name, p) -> {
			all.put(name, p.toJson());
			skySaved.put(name, p.version());
		});
		m.put("skyblock", all);
		m.put("lastProfile", lastProfile);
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

	private static SkyProfile named(String name, SkyProfile p) {
		return p.named(name.equals("default") ? "" : name);
	}

	/**
	 * What is known about a SkyBlock profile. An empty name means nobody is up there right now,
	 * and then it is the one played last.
	 */
	SkyProfile sky(String profile) {
		if (profile.isEmpty()) {
			return sky.computeIfAbsent(lastProfile, k -> new SkyProfile());
		}
		if (!sky.containsKey(profile)) {
			// what was seen before SkyBlock named the profile belongs to the first one it names
			SkyProfile nameless = sky.remove("default");
			sky.put(profile, named(profile, nameless != null ? nameless : new SkyProfile()));
			changed = true;
		}
		if (!profile.equals(lastProfile)) {
			lastProfile = profile;
			changed = true;
		}
		return sky.get(profile);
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
		if (!changed) {
			for (Map.Entry<String, SkyProfile> e : sky.entrySet()) {
				if (e.getValue().version() != skySaved.getOrDefault(e.getKey(), 0)) {
					return true;
				}
			}
		}
		return changed;
	}
}
