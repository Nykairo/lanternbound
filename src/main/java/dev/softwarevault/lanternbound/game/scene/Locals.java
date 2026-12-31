package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.content.Passers;
import dev.softwarevault.lanternbound.game.content.Wildlife;
import dev.softwarevault.lanternbound.game.util.Rng;
import dev.softwarevault.lanternbound.game.world.Level;

/** Sees to it that an isle has its animals and its passers-by as soon as it is awake, and not a moment before. */
final class Locals {
	private final WorldScene world;
	private Level level;
	private String region = "";
	private boolean animals;
	private boolean people;
	private Wildlife.Peace peace = new Wildlife.Peace();
	private Passers.Hum hum = new Passers.Hum();
	private float look;

	Locals(WorldScene world) {
		this.world = world;
	}

	/** Called once a region has been loaded and the hero stands in it. */
	void dress(Level fresh, String id) {
		level = fresh;
		region = id;
		animals = people = false;
		peace = new Wildlife.Peace();
		hum = new Passers.Hum();
		sync();
	}

	void leave() {
		level = null;
	}

	void sync() {
		if (level == null || animals && people) {
			return;
		}
		if (!animals && !level.hushed() && level.wash == null) {
			animals = true;
			Wildlife.settle(level, region, peace, new Rng(level.rng.nextLong())).forEach(level::add);
		}
		String when = Passers.when(region);
		if (when == null) {
			people = true;
		} else if (!people && !level.hushed() && world.story().allFlags(when)) {
			people = true;
			Passers.out(region, hum, new Rng(level.rng.nextLong())).forEach(level::add);
		}
	}

	void tick(float dt) {
		peace.quiet -= dt;
		hum.quiet -= dt;
		look -= dt;
		if (look <= 0) {
			look = 0.5f;
			sync();
		}
	}
}
