package dev.softwarevault.lanternbound.game.audio;

/** Sound output. Ids are file names under assets/lanternbound/sounds without the extension. */
public interface Audio {
	Audio SILENT = new Audio() {
		@Override
		public void play(String id, float volume, float pitch) {
		}

		@Override
		public void music(String track, int level) {
		}
	};

	void play(String id, float volume, float pitch);

	default void play(String id) {
		play(id, 1f, 1f);
	}

	/** Whether a sound file exists for this id; optional sounds (voice barks) check first. */
	default boolean has(String id) {
		return true;
	}

	/**
	 * Starts a looping music track, or stops music when track is null.
	 * @param level 1 for quiet, 2 for in between, 3 for as loud as it was made
	 */
	void music(String track, int level);
}
