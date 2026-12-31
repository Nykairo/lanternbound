package dev.softwarevault.lanternbound.client;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import dev.softwarevault.lanternbound.game.audio.Audio;

/**
 * Plays the game's sounds through Minecraft, so the player's own volume sliders apply.
 * Music goes through the screen's background music, which keeps vanilla tracks out of
 * the way while the game window is open.
 */
final class McAudio implements Audio {
	private final Map<String, SoundEvent> events = new HashMap<>();
	private final Set<String> missing = new HashSet<>();
	private String track;
	private Music music;
	private static final Music SILENCE = new Music(Holder.direct(
			SoundEvent.createVariableRangeEvent(SoundManager.INTENTIONALLY_EMPTY_SOUND_LOCATION)), 0, 0, true);

	private SoundEvent event(String id) {
		SoundEvent e = events.get(id);
		if (e == null && !missing.contains(id)) {
			Identifier loc = Identifier.fromNamespaceAndPath("lanternbound", id);
			if (Minecraft.getInstance().getSoundManager().getSoundEvent(loc) == null) {
				// a sound without a file yet; stay quiet rather than spamming the log
				missing.add(id);
				return null;
			}
			e = SoundEvent.createVariableRangeEvent(loc);
			events.put(id, e);
		}
		return e;
	}

	@Override
	public boolean has(String id) {
		return event(id) != null;
	}

	@Override
	public void play(String id, float volume, float pitch) {
		SoundEvent e = event(id);
		if (e == null) {
			return;
		}
		float p = Math.max(0.5f, Math.min(2f, pitch));
		float v = Math.max(0f, Math.min(1f, volume));
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, p, v));
	}

	/** The same songs again at other volumes; sounds.json lists each of them three times. */
	private static final String[] LEVELS = {"", ".1", ".2", ""};

	@Override
	public void music(String id, int level) {
		if (id == null) {
			track = null;
			music = SILENCE;
			return;
		}
		String name = "music." + id + LEVELS[level];
		if (name.equals(track)) {
			return;
		}
		track = name;
		SoundEvent e = event(name);
		music = e == null ? SILENCE : new Music(Holder.direct(e), 0, 10, true);
	}

	/** Stops any of our songs still playing; called when the player goes back to Minecraft. */
	void stopMusic() {
		var sounds = Minecraft.getInstance().getSoundManager();
		for (String id : events.keySet()) {
			if (id.startsWith("music.")) {
				sounds.stop(Identifier.fromNamespaceAndPath("lanternbound", id), SoundSource.MUSIC);
			}
		}
	}

	/** What the game screen should report as its background music. */
	Music current() {
		return music == null ? SILENCE : music;
	}
}
