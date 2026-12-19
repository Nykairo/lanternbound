package dev.softwarevault.lanternbound.game;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

import dev.softwarevault.lanternbound.game.look.SkinImage;

/** A pretend Minecraft for tests: a fixed account, a temp folder and a clock we control. */
final class TestPlatform implements Platform {
	UUID account;
	String name;
	final Path dir;
	long clock = 1_780_000_000_000L;
	String clipboard = "";
	final List<String> warnings = new ArrayList<>();
	final List<Throwable> errors = new ArrayList<>();
	int closeRequests;
	/** The skin handed over when the game asks for one; null for a host without skins. */
	SkinImage skin;
	String skinKey = "test-skin";
	int skinReads;

	TestPlatform(Path dir, UUID account, String name) {
		this.dir = dir;
		this.account = account;
		this.name = name;
	}

	@Override
	public UUID accountId() {
		return account;
	}

	@Override
	public String accountName() {
		return name;
	}

	@Override
	public Path dataDir() {
		return dir;
	}

	@Override
	public long now() {
		return clock;
	}

	@Override
	public void log(String message) {
	}

	@Override
	public void warn(String message, Throwable error) {
		warnings.add(message + (error == null ? "" : ": " + error));
		if (error != null) {
			errors.add(error);
		}
	}

	@Override
	public void closeGame() {
		closeRequests++;
	}

	@Override
	public String clipboard() {
		return clipboard;
	}

	@Override
	public void setClipboard(String text) {
		clipboard = text;
	}

	/** What a download of the SkyBlock election hands back; null for no answer at all, like being offline. */
	String election;
	int fetches;

	@Override
	public void fetch(String url, java.util.function.Consumer<String> done) {
		fetches++;
		if (election != null) {
			done.accept(election);
		}
	}

	@Override
	public void loadSkin(String known, BiConsumer<String, SkinImage> done) {
		skinReads++;
		if (skin != null && !skinKey.equals(known)) {
			done.accept(skinKey, skin);
		}
	}

	void advance(long ms) {
		clock += ms;
	}

	/** Jumps to the next local midnight plus a bit, like a player coming back the next day. */
	void nextDay() {
		java.time.ZonedDateTime t = java.time.Instant.ofEpochMilli(clock).atZone(java.time.ZoneId.systemDefault());
		clock = t.toLocalDate().plusDays(1).atTime(9, 0).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
	}
}
