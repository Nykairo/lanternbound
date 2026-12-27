package dev.softwarevault.lanternbound.game.save;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import dev.softwarevault.lanternbound.game.util.Json;

/**
 * Reads and writes save slots for one Minecraft account.
 *
 * <p>Each account gets its own folder named after its UUID. Every file starts with a
 * header line holding an HMAC of the body keyed by that UUID, so a save copied into
 * another account's folder (or edited by hand) is recognised and refused instead of
 * silently loading. It's a binding, not DRM: the code is open source.
 */
public final class SaveStore {
	public static final int SLOTS = 3;
	private static final String MAGIC = "LANTERNBOUND-SAVE";
	private static final int BACKUPS = 3;
	private static final long BACKUP_EVERY_MS = 10 * 60 * 1000L;

	public enum Status {
		EMPTY, OK, RECOVERED, WRONG_ACCOUNT, DAMAGED
	}

	public record Loaded(Status status, SaveGame save, String detail) {
	}

	private final Path dir;
	private final UUID account;
	private final byte[] key;
	private final Consumer<Throwable> errors;
	private final ExecutorService io;
	private final long[] lastBackup = new long[SLOTS + 1];
	/** Counts every save asked for, so one still waiting in line never lands on top of a newer one. */
	private final AtomicLong asked = new AtomicLong();
	private final long[] written = new long[SLOTS + 1];

	public SaveStore(Path dataDir, UUID account, Consumer<Throwable> errors) {
		this.account = account;
		this.dir = dataDir.resolve("saves").resolve(account.toString().replace("-", ""));
		this.key = keyFor(account);
		this.errors = errors;
		this.io = Executors.newSingleThreadExecutor(r -> {
			Thread t = new Thread(r, "Lanternbound save writer");
			t.setDaemon(true);
			return t;
		});
	}

	public UUID account() {
		return account;
	}

	public Path folder() {
		return dir;
	}

	static byte[] keyFor(UUID account) {
		try {
			MessageDigest sha = MessageDigest.getInstance("SHA-256");
			return sha.digest(("lanternbound/save-binding/" + account).getBytes(StandardCharsets.UTF_8));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	private String sign(String body) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(key, "HmacSHA256"));
			return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	private Path file(int slot) {
		return dir.resolve("slot" + slot + ".lbs");
	}

	private Path backup(int slot, int n) {
		return dir.resolve("slot" + slot + ".lbs.bak" + n);
	}

	// --- reading ------------------------------------------------------------------

	public Loaded load(int slot) {
		Path f = file(slot);
		if (!Files.exists(f)) {
			// a crash between rotate and move could leave only backups behind
			for (int n = 1; n <= BACKUPS; n++) {
				Loaded b = read(backup(slot, n));
				if (b.status == Status.OK) {
					return new Loaded(Status.RECOVERED, b.save, "restored from backup " + n);
				}
			}
			return new Loaded(Status.EMPTY, null, "");
		}
		Loaded main = read(f);
		if (main.status == Status.OK || main.status == Status.WRONG_ACCOUNT) {
			return main;
		}
		for (int n = 1; n <= BACKUPS; n++) {
			Loaded b = read(backup(slot, n));
			if (b.status == Status.OK) {
				return new Loaded(Status.RECOVERED, b.save, "the save was damaged, restored backup " + n);
			}
		}
		return main;
	}

	Loaded read(Path f) {
		if (!Files.exists(f)) {
			return new Loaded(Status.EMPTY, null, "");
		}
		String text;
		try {
			text = Files.readString(f, StandardCharsets.UTF_8);
		} catch (IOException e) {
			return new Loaded(Status.DAMAGED, null, "could not read file: " + e.getMessage());
		}
		int nl = text.indexOf('\n');
		if (nl < 0 || !text.startsWith(MAGIC + " ")) {
			return new Loaded(Status.DAMAGED, null, "not a Lanternbound save");
		}
		String[] header = text.substring(0, nl).trim().split(" ");
		String body = text.substring(nl + 1);
		if (header.length < 3) {
			return new Loaded(Status.DAMAGED, null, "broken header");
		}
		Map<String, Object> json;
		try {
			json = Json.parseObject(body);
		} catch (RuntimeException e) {
			return new Loaded(Status.DAMAGED, null, "unreadable save data");
		}
		String owner = Json.str(json, "owner", "");
		if (!owner.equalsIgnoreCase(account.toString())) {
			return new Loaded(Status.WRONG_ACCOUNT, null, "this save belongs to another Minecraft account");
		}
		if (!MessageDigest.isEqual(sign(body).getBytes(StandardCharsets.US_ASCII), header[2].getBytes(StandardCharsets.US_ASCII))) {
			return new Loaded(Status.DAMAGED, null, "the save was changed outside the game");
		}
		try {
			return new Loaded(Status.OK, SaveGame.fromJson(json), "");
		} catch (RuntimeException e) {
			return new Loaded(Status.DAMAGED, null, "save data didn't make sense: " + e.getMessage());
		}
	}

	// --- writing ------------------------------------------------------------------

	/** Serialises on the caller's thread (so nothing changes mid-write), writes in the background. */
	public void saveAsync(SaveGame save) {
		final int slot = save.slot;
		final String text = encode(save);
		final long turn = asked.incrementAndGet();
		io.execute(() -> {
			try {
				write(slot, text, turn);
			} catch (IOException e) {
				errors.accept(e);
			}
		});
	}

	public void saveNow(SaveGame save) throws IOException {
		write(save.slot, encode(save), asked.incrementAndGet());
	}

	String encode(SaveGame save) {
		save.owner = account;
		String body = Json.writePretty(save.toJson());
		return MAGIC + " " + SaveGame.FORMAT + " " + sign(body) + "\n" + body;
	}

	private synchronized void write(int slot, String text, long turn) throws IOException {
		if (turn < written[slot]) {
			return;
		}
		Files.createDirectories(dir);
		Path target = file(slot);
		Path tmp = dir.resolve("slot" + slot + ".lbs.tmp");
		Files.writeString(tmp, text, StandardCharsets.UTF_8);
		long now = System.currentTimeMillis();
		if (Files.exists(target) && now - lastBackup[slot] > BACKUP_EVERY_MS) {
			for (int n = BACKUPS - 1; n >= 1; n--) {
				if (Files.exists(backup(slot, n))) {
					Files.move(backup(slot, n), backup(slot, n + 1), StandardCopyOption.REPLACE_EXISTING);
				}
			}
			Files.copy(target, backup(slot, 1), StandardCopyOption.REPLACE_EXISTING);
			lastBackup[slot] = now;
		}
		try {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
		}
		written[slot] = turn;
	}

	/** Deletes a slot and its backups. */
	public void delete(int slot) {
		if (slot >= 0 && slot < lastBackup.length) {
			lastBackup[slot] = 0;
		}
		io.execute(() -> {
			try {
				Files.deleteIfExists(file(slot));
				for (int n = 1; n <= BACKUPS; n++) {
					Files.deleteIfExists(backup(slot, n));
				}
			} catch (IOException e) {
				errors.accept(e);
			}
		});
	}

	/** Waits for pending writes; call when Minecraft is shutting down. */
	public void flush() {
		try {
			io.submit(() -> {
			}).get(10, TimeUnit.SECONDS);
		} catch (Exception e) {
			errors.accept(e);
		}
	}

	public void close() {
		flush();
		io.shutdown();
	}
}
