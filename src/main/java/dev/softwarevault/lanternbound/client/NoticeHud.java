package dev.softwarevault.lanternbound.client;

import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import dev.softwarevault.lanternbound.game.Core;
import dev.softwarevault.lanternbound.game.scene.Overlay;

/**
 * Puts the little bits of Lanternbound you see while playing SkyBlock on Minecraft's screen: the
 * card when an echo lands and the quest tracker, in the game's own pixels at the size picked in
 * the settings, and the same news as a line in the chat for those who like it there.
 */
final class NoticeHud implements net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement {
	private final Core core;
	private final McAudio audio;
	private final Supplier<String> openKey;
	private final Overlay overlay;
	/** Made when there is something to draw for the first time. */
	private McCanvas canvas;

	NoticeHud(Core core, McAudio audio, Supplier<String> openKey) {
		this.core = core;
		this.audio = audio;
		this.openKey = openKey;
		this.overlay = new Overlay(core);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof GameScreen) {
			return;
		}
		long now = System.currentTimeMillis();
		if (!overlay.update(now, this::arrived)) {
			return;
		}
		if (canvas == null) {
			canvas = new McCanvas(core.atlas());
		}
		var window = mc.getWindow();
		int gui = Math.max(1, window.getGuiScale());
		int k = core.settings.hudPixel(gui);
		int w = (Math.max(1, window.getWidth()) + k - 1) / k;
		int h = (Math.max(1, window.getHeight()) + k - 1) / k;
		g.pose().pushMatrix();
		g.pose().scale(1f / gui, 1f / gui);
		canvas.begin(g, w, h, k);
		overlay.render(canvas, now, openKey.get());
		g.pose().popMatrix();
	}

	private void arrived(Core.Notice n) {
		if (core.settings.toasts && !n.sound().isEmpty()) {
			audio.play(n.sound(), 0.6f, 1f);
		}
		if (core.settings.chatNotices) {
			Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("[Lanternbound] ").withStyle(ChatFormatting.GOLD)
					.append(Component.literal(n.title() + (Character.isLetterOrDigit(n.title().charAt(n.title().length() - 1)) ? ": " : " "))
							.withStyle(ChatFormatting.YELLOW))
					.append(Component.literal(n.detail()).withStyle(ChatFormatting.WHITE)));
		}
	}
}
