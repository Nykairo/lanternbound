package dev.softwarevault.lanternbound.game;

import java.nio.file.Path;
import java.util.UUID;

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
}
