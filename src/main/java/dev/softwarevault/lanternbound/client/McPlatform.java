package dev.softwarevault.lanternbound.client;

import java.nio.file.Path;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import dev.softwarevault.lanternbound.game.Platform;
import dev.softwarevault.lanternbound.game.look.SkinImage;
import dev.softwarevault.lanternbound.game.skyblock.SkyblockTracker;

/** Lanternbound's view of the Minecraft client: who is signed in, where to save, the clipboard. */
final class McPlatform implements Platform {
	static final Logger LOG = LoggerFactory.getLogger("lanternbound");

	private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("lanternbound");
	SkyblockTracker tracker;

	@Override
	public UUID accountId() {
		var user = Minecraft.getInstance().getUser();
		return user == null ? null : user.getProfileId();
	}

	@Override
	public String accountName() {
		var user = Minecraft.getInstance().getUser();
		return user == null ? "Skyfolk" : user.getName();
	}

	@Override
	public Path dataDir() {
		return dir;
	}

	@Override
	public Path pictureDir() {
		return FabricLoader.getInstance().getGameDir().resolve("screenshots");
	}

	@Override
	public void log(String message) {
		LOG.info(message);
	}

	@Override
	public void warn(String message, Throwable error) {
		LOG.warn(message, error);
	}

	@Override
	public void closeGame() {
		Minecraft mc = Minecraft.getInstance();
		mc.execute(() -> {
			if (mc.gui.screen() instanceof GameScreen) {
				mc.gui.setScreen(null);
			}
		});
	}

	@Override
	public String clipboard() {
		String s = Minecraft.getInstance().keyboardHandler.getClipboard();
		return s == null ? "" : s;
	}

	@Override
	public void setClipboard(String text) {
		Minecraft.getInstance().keyboardHandler.setClipboard(text);
	}

	@Override
	public void loadSkin(String known, BiConsumer<String, SkinImage> done) {
		McSkins.load(known, done);
	}

	@Override
	public void fetch(String url, Consumer<String> done) {
		McFetch.fetch(url, done);
	}

	@Override
	public String skyblockStatus() {
		if (tracker == null || !tracker.onSkyblock()) {
			return "";
		}
		String area = tracker.area();
		return "On SkyBlock: " + (area.isEmpty() ? tracker.island().label : area);
	}
}
