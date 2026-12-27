package dev.softwarevault.lanternbound.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import dev.softwarevault.lanternbound.game.Core;

/**
 * Hooks Lanternbound into the client: one key opens the game, chat and the sidebar feed
 * the SkyBlock tracker, and a small HUD element shows echoes as they land.
 */
public final class LanternboundClient implements ClientModInitializer {
	private static Core core;
	private static McAudio audio;
	private static McPlatform platform;
	private static SkyblockFeed feed;
	private static SkyApi api;
	private static KeyMapping openKey;
	private static SelfTest selfTest;
	private static final List<Runnable> LATER = new ArrayList<>();

	@Override
	public void onInitializeClient() {
		platform = new McPlatform();
		core = new Core(platform);
		platform.tracker = core.tracker;
		audio = new McAudio();
		feed = new SkyblockFeed(core.tracker);
		try {
			api = new SkyApi(core);
		} catch (LinkageError e) {
			// a SkyBlock API so different that nothing can be asked: the game itself still runs
			platform.warn("This SkyBlock API isn't one Lanternbound knows", e);
		}
		selfTest = SelfTest.fromSystem();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("lanternbound", "main"));
		openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lanternbound.open", InputConstants.KEY_J, category));

		ClientTickEvents.END_CLIENT_TICK.register(LanternboundClient::tick);
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			long now = System.currentTimeMillis();
			String text = message.getString();
			if (overlay) {
				core.tracker.onActionBar(text, now);
			} else {
				core.tracker.onChat(text, now);
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> core.tracker.forgetConnection());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> core.shutdown());
		HudElementRegistry.attachElementAfter(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("lanternbound", "notices"),
				new NoticeHud(core, audio, LanternboundClient::openKeyName));
	}

	/** A fresh game window, also used by the in-game smoke test. */
	static GameScreen newScreen() {
		return new GameScreen(core.game(), audio);
	}

	static Core core() {
		return core;
	}

	/** What the SkyBlock API mod can't answer, by name; for the self test. */
	static List<String> unanswered(Minecraft mc) {
		return api == null ? List.of("anything") : api.check(mc);
	}

	/** The key that opens the game as it is written on the keyboard, or nothing for one with a long name. */
	private static String openKeyName() {
		if (openKey.isUnbound()) {
			return "";
		}
		String name = openKey.getTranslatedKeyMessage().getString();
		return name.length() <= 3 ? name.toUpperCase(java.util.Locale.ROOT) : "";
	}

	/** Runs something on the next client tick, when no frame is being put together. Call on the client thread. */
	static void nextTick(Runnable what) {
		LATER.add(what);
	}

	private static void tick(Minecraft mc) {
		if (!LATER.isEmpty()) {
			List<Runnable> now = List.copyOf(LATER);
			LATER.clear();
			now.forEach(Runnable::run);
		}
		feed.tick(mc, System.currentTimeMillis());
		if (api != null) {
			api.tick(mc);
		}
		core.clientTick();
		while (openKey.consumeClick()) {
			if (mc.gui.screen() == null) {
				mc.gui.setScreen(newScreen());
			}
		}
		if (selfTest != null) {
			selfTest.tick(mc);
		}
	}
}
