package dev.softwarevault.lanternbound.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import dev.softwarevault.lanternbound.game.Core;
import dev.softwarevault.lanternbound.game.Settings;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;

/**
 * The little bits of Lanternbound you see while playing SkyBlock: a toast when an echo
 * lands, and an optional line tracking the quest you're closest to finishing.
 */
final class NoticeHud implements net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement {
	private static final long SHOW_MS = 4200;

	private final Core core;
	private final McAudio audio;
	private Core.Notice showing;
	private long shownAt;
	private long nextTrackerCheck;
	private String trackerText = "";
	private float trackerFrac;

	NoticeHud(Core core, McAudio audio) {
		this.core = core;
		this.audio = audio;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, DeltaTracker delta) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() instanceof GameScreen) {
			return;
		}
		Settings settings = core.settings;
		long now = System.currentTimeMillis();
		if (showing == null || now - shownAt > SHOW_MS) {
			showing = core.pollNotice();
			shownAt = now;
			if (showing != null && settings.toasts && !showing.sound().isEmpty()) {
				audio.play(showing.sound(), 0.6f, 1f);
			}
		}
		Font font = mc.font;
		int sw = g.guiWidth();
		boolean right = settings.hudCorner == Settings.Corner.TOP_RIGHT || settings.hudCorner == Settings.Corner.MIDDLE_RIGHT;
		boolean middle = settings.hudCorner == Settings.Corner.MIDDLE_LEFT || settings.hudCorner == Settings.Corner.MIDDLE_RIGHT;
		int y = middle ? g.guiHeight() / 2 - 30 : 4;
		if (showing != null && settings.toasts) {
			float age = (now - shownAt) / (float) SHOW_MS;
			float a = age < 0.08f ? age / 0.08f : age > 0.85f ? (1 - age) / 0.15f : 1;
			int alpha = Math.max(0, Math.min(255, Math.round(a * 230)));
			if (alpha > 8) {
				int w = Math.max(font.width(showing.title()), font.width(showing.detail())) + 16;
				int x = right ? sw - w - 4 : 4;
				g.fill(x, y, x + w, y + 24, alpha << 24 | 0x120D1C);
				g.fill(x, y, x + 2, y + 24, alpha << 24 | (showing.color() & 0xFFFFFF));
				g.text(font, showing.title(), x + 8, y + 3, alpha << 24 | 0xFFE07A, true);
				g.text(font, showing.detail(), x + 8, y + 13, alpha << 24 | 0xF0E2C4, true);
				y += 28;
			}
		}
		if (settings.hud) {
			if (now > nextTrackerCheck) {
				nextTrackerCheck = now + 1000;
				updateTracker();
			}
			if (!trackerText.isEmpty()) {
				int w = font.width(trackerText) + 12;
				int x = right ? sw - w - 4 : 4;
				g.fill(x, y, x + w, y + 14, 0x9A120D1C);
				g.fill(x, y + 12, x + Math.round(w * trackerFrac), y + 14, 0xFFF6B93B);
				g.text(font, trackerText, x + 6, y + 3, 0xFFF0E2C4, true);
			}
		}
	}

	/** Picks the active quest closest to done, so the line moves while you play. */
	private void updateTracker() {
		trackerText = "";
		SaveGame s = core.active();
		if (s == null || s.retired || !core.tracker.onSkyblock()) {
			return;
		}
		QuestState best = null;
		float bestFrac = -1;
		for (QuestState q : s.quests.active) {
			QuestDef def = core.quests.get(q.id);
			if (def == null || q.done) {
				continue;
			}
			float f = q.fraction(def);
			if (f > bestFrac) {
				bestFrac = f;
				best = q;
			}
		}
		if (best != null) {
			QuestDef def = core.quests.get(best.id);
			trackerText = def.title + "  " + Math.round(bestFrac * 100) + "%";
			trackerFrac = Math.max(0, Math.min(1, bestFrac));
		} else if (!s.pending.isEmpty()) {
			trackerText = s.pending.size() + (s.pending.size() == 1 ? " echo" : " echoes") + " waiting in Lanternbound";
			trackerFrac = 1;
		}
	}
}
