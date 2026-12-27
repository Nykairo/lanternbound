package dev.softwarevault.lanternbound.game;

import dev.softwarevault.lanternbound.game.gfx.Canvas;

/** A screen inside the game: the title, the world, a menu, a dialog box. They stack. */
public abstract class Scene {
	protected final Game game;
	protected float age;

	protected Scene(Game game) {
		this.game = game;
	}

	/** Called when it becomes the top scene for the first time. */
	public void enter() {
	}

	/** Called when it is removed from the stack. */
	public void exit() {
	}

	public void tick(float dt) {
		age += dt;
	}

	public abstract void render(Canvas g, float alpha);

	/** If false, the scene below keeps ticking too (the world under a dialog box). */
	public boolean pausesBelow() {
		return true;
	}

	/** If false, the scene below is drawn first (overlays). */
	public boolean opaque() {
		return false;
	}

	/** If true, the world's HUD steps aside while this is on top (big menus, cutscenes). */
	public boolean coversHud() {
		return false;
	}

	/** Letters typed while this is on top go to a text field instead of acting as keys. */
	public boolean wantsText() {
		return false;
	}

	/** Whether the right mouse button steps back from here, the way Esc does. Not where leaving is a decision. */
	public boolean rightClickLeaves() {
		return true;
	}

	public void close() {
		game.pop(this);
	}
}
