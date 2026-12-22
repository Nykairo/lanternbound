package dev.softwarevault.lanternbound.game;

import java.nio.file.Path;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import dev.softwarevault.lanternbound.game.look.SkinImage;

/** What the game needs from whoever hosts it (Minecraft in practice, a test harness otherwise). */
public interface Platform {
	/** The signed-in Minecraft account. Saves are bound to this id. */
	UUID accountId();

	String accountName();

	/** Folder for saves and settings, e.g. .minecraft/config/lanternbound. */
	Path dataDir();

	default long now() {
		return System.currentTimeMillis();
	}

	/** Where the player's own pictures go, e.g. .minecraft/screenshots. */
	default Path pictureDir() {
		return dataDir().resolve("postcards");
	}

	void log(String message);

	void warn(String message, Throwable error);

	/** Closes the game window and returns to Minecraft. */
	default void closeGame() {
	}

	/** Text on the system clipboard, used to swap co-op partner cards. */
	default String clipboard() {
		return "";
	}

	default void setClipboard(String text) {
	}

	/** Short status line shown on the title screen, e.g. "On SkyBlock: Hub". */
	default String skyblockStatus() {
		return "";
	}

	/**
	 * Looks up the player's skin in the background and hands it over, from any thread, unless it
	 * is still the one handed over last time ({@code known} is the key it came with then, or
	 * null). Hosts without skins never call back.
	 */
	default void loadSkin(String known, BiConsumer<String, SkinImage> done) {
	}

	/**
	 * Downloads a small text file (the SkyBlock election, say) in the background and hands it
	 * over from any thread. Nothing comes back if it can't be read; hosts without a network
	 * never call back at all.
	 */
	default void fetch(String url, Consumer<String> done) {
	}
}
