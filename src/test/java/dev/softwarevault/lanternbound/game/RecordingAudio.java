package dev.softwarevault.lanternbound.game;

import java.util.Map;
import java.util.TreeMap;

import dev.softwarevault.lanternbound.game.audio.Audio;

/** Remembers every sound and song the game asked for, so tests can check they all exist. */
final class RecordingAudio implements Audio {
	final Map<String, Integer> sounds = new TreeMap<>();
	final Map<String, Integer> songs = new TreeMap<>();
	String playing;
	/** How loud the last sound and the song are. */
	float loudness;
	int level;
	String problem;

	@Override
	public void play(String id, float volume, float pitch) {
		sounds.merge(id, 1, Integer::sum);
		loudness = volume;
		if (!Float.isFinite(volume) || volume < 0 || volume > 1.5f || !Float.isFinite(pitch) || pitch <= 0.1f || pitch > 4f) {
			problem = "sound " + id + " at volume " + volume + " pitch " + pitch;
		}
	}

	@Override
	public void music(String track, int level) {
		playing = track;
		this.level = level;
		if (track != null) {
			songs.merge(track, 1, Integer::sum);
		}
	}
}
