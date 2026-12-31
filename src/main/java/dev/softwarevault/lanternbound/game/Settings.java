package dev.softwarevault.lanternbound.game;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import dev.softwarevault.lanternbound.game.util.Json;

/** Options shared by every account on this computer. Stored as plain, editable JSON. */
public final class Settings {
	public enum Corner {
		TOP_RIGHT, TOP_LEFT, MIDDLE_LEFT, MIDDLE_RIGHT
	}

	public boolean hud = true;
	/** The tracker says what the quest asks for, not just its name. */
	public boolean hudGoal = true;
	public Corner hudCorner = Corner.TOP_RIGHT;
	/** 1, 2 or 3: as large as Minecraft's own letters, half as large again, or twice. */
	public int hudScale = 1;
	/** A card for every echo and other news, and the same words as a line in the chat. */
	public boolean toasts = true;
	public boolean chatNotices = false;
	public boolean screenShake = true;
	public int textSpeed = 2;
	/** 0 for none, 1 quiet, 2 in between, 3 as loud as they were made; on top of Minecraft's own sliders. */
	public int musicLevel = 3;
	public int soundLevel = 3;
	/** Fights play themselves; manual by default. */
	public boolean autoCombat = false;
	/** Asks the public Hypixel API who the SkyBlock mayor is, now and then; nothing else is sent. */
	public boolean mayorNews = true;
	/** The SkyBlock pet that is out tags along in the isles. */
	public boolean petFollows = true;
	/** No shaking, no flashes, and light effects that move slowly. */
	public boolean calm = false;
	/** Dialogue, signs and story scenes in letters twice the size. */
	public boolean bigText = false;
	/** Quests a little gentler (-1) or bolder (1) than the player's SkyBlock levels and equipment would suggest. */
	public int challenge = 0;
	public String coopServer = "";
	/** The last version whose news have been read; empty for somebody who has only just come. */
	public String newsRead = "";

	private transient Path file;

	public static Settings load(Path dataDir) {
		Settings s = new Settings();
		s.file = dataDir.resolve("settings.json");
		if (Files.exists(s.file)) {
			try {
				Map<String, Object> m = Json.parseObject(Files.readString(s.file, StandardCharsets.UTF_8));
				s.hud = Json.bool(m, "hud", true);
				s.hudGoal = Json.bool(m, "hudGoal", true);
				try {
					s.hudCorner = Corner.valueOf(Json.str(m, "hudCorner", "TOP_RIGHT"));
				} catch (IllegalArgumentException e) {
					s.hudCorner = Corner.TOP_RIGHT;
				}
				s.hudScale = (int) Math.max(1, Math.min(3, Json.num(m, "hudScale", 1)));
				s.toasts = Json.bool(m, "toasts", true);
				s.chatNotices = Json.bool(m, "chatNotices", false);
				s.screenShake = Json.bool(m, "screenShake", true);
				s.textSpeed = (int) Math.max(0, Math.min(3, Json.num(m, "textSpeed", 2)));
				// before there were levels it was on or off
				s.musicLevel = level(m, "musicLevel", Json.bool(m, "music", true) ? 3 : 0);
				s.soundLevel = level(m, "soundLevel", 3);
				s.autoCombat = Json.bool(m, "autoCombat", false);
				s.mayorNews = Json.bool(m, "mayorNews", true);
				s.petFollows = Json.bool(m, "petFollows", true);
				s.calm = Json.bool(m, "calm", false);
				s.bigText = Json.bool(m, "bigText", false);
				s.challenge = (int) Math.max(-1, Math.min(1, Json.num(m, "challenge", 0)));
				s.coopServer = Json.str(m, "coopServer", "");
				s.newsRead = Json.str(m, "newsRead", "");
			} catch (IOException | RuntimeException e) {
				// a broken settings file just means defaults
			}
		}
		return s;
	}

	private static int level(Map<String, Object> m, String key, int otherwise) {
		return (int) Math.max(0, Math.min(3, Json.num(m, key, otherwise)));
	}

	public void save() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("hud", hud);
		m.put("hudGoal", hudGoal);
		m.put("hudCorner", hudCorner.name());
		m.put("hudScale", hudScale);
		m.put("toasts", toasts);
		m.put("chatNotices", chatNotices);
		m.put("screenShake", screenShake);
		m.put("textSpeed", textSpeed);
		m.put("musicLevel", (long) musicLevel);
		m.put("soundLevel", (long) soundLevel);
		m.put("autoCombat", autoCombat);
		m.put("mayorNews", mayorNews);
		m.put("petFollows", petFollows);
		m.put("calm", calm);
		m.put("bigText", bigText);
		m.put("challenge", (long) challenge);
		m.put("coopServer", coopServer);
		m.put("newsRead", newsRead);
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, Json.writePretty(m), StandardCharsets.UTF_8);
		} catch (IOException e) {
			// not worth crashing over
		}
	}

	/** How many real pixels one pixel of the tracker covers, next to a Minecraft GUI drawn at {@code guiScale}. */
	public int hudPixel(int guiScale) {
		return Math.max(1, Math.round(guiScale * (0.5f + 0.5f * hudScale)));
	}

	/** Characters revealed per second by the dialog typewriter. */
	public float charsPerSecond() {
		return switch (textSpeed) {
			case 0 -> 22;
			case 1 -> 34;
			case 3 -> 90;
			default -> 50;
		};
	}
}
