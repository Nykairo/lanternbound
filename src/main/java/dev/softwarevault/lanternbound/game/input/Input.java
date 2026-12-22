package dev.softwarevault.lanternbound.game.input;

/**
 * Logical controls. The platform layer maps real keys onto these and the game only ever
 * asks about buttons, so remapped Minecraft keys (or AZERTY layouts) just work.
 */
public final class Input {
	public enum Button {
		UP, DOWN, LEFT, RIGHT,
		CONFIRM, BACK,
		ATTACK, DODGE, INTERACT,
		SKILL1, SKILL2, SKILL3, SKILL4,
		ITEM, MENU, MAP, QUESTS,
		AUTO, PHOTO
	}

	private static final int N = Button.values().length;
	private static final float REPEAT_DELAY = 0.32f;
	private static final float REPEAT_RATE = 0.075f;

	private final boolean[] held = new boolean[N];
	private final boolean[] queued = new boolean[N];
	private final boolean[] pressed = new boolean[N];
	private final float[] heldTime = new float[N];
	private final float[] repeatClock = new float[N];
	private final boolean[] repeated = new boolean[N];

	private final StringBuilder typedQueue = new StringBuilder();
	private final String[] names = {"W", "S", "A", "D", "Enter", "Esc", "J", "Space", "E", "1", "2", "3", "4", "Q", "Tab", "M", "L", "F", "P"};
	private String typed = "";
	private int backspaceQueue;
	private int backspaces;

	private float mouseX = -1;
	private float mouseY = -1;
	private float seenX = -1;
	private float seenY = -1;
	private boolean mouseMoved;
	private boolean clickQueued;
	private boolean clicked;
	private int scrollQueued;
	private int scroll;

	// --- called by the platform ------------------------------------------------

	public void setHeld(Button b, boolean down) {
		held[b.ordinal()] = down;
	}

	/** A key went down this frame. Kept until the next game tick reads it. */
	public void press(Button b) {
		queued[b.ordinal()] = true;
		held[b.ordinal()] = true;
	}

	public void type(char c) {
		typedQueue.append(c);
	}

	public void backspace() {
		backspaceQueue++;
	}

	public void mouse(float x, float y) {
		mouseX = x;
		mouseY = y;
	}

	public void click() {
		clickQueued = true;
	}

	public void scroll(int amount) {
		scrollQueued += amount;
	}

	/** Forget everything, e.g. when the window loses focus. */
	public void releaseAll() {
		for (int i = 0; i < N; i++) {
			held[i] = false;
			queued[i] = false;
			heldTime[i] = 0;
		}
	}

	// --- called once per game tick -----------------------------------------------

	public void beginTick(float dt) {
		for (int i = 0; i < N; i++) {
			pressed[i] = queued[i];
			queued[i] = false;
			repeated[i] = pressed[i];
			if (held[i]) {
				heldTime[i] += dt;
				if (heldTime[i] > REPEAT_DELAY) {
					repeatClock[i] += dt;
					if (repeatClock[i] >= REPEAT_RATE) {
						repeatClock[i] -= REPEAT_RATE;
						repeated[i] = true;
					}
				}
			} else {
				heldTime[i] = 0;
				repeatClock[i] = 0;
			}
		}
		typed = typedQueue.toString();
		typedQueue.setLength(0);
		backspaces = backspaceQueue;
		backspaceQueue = 0;
		clicked = clickQueued;
		clickQueued = false;
		mouseMoved = mouseX != seenX || mouseY != seenY;
		seenX = mouseX;
		seenY = mouseY;
		scroll = scrollQueued;
		scrollQueued = 0;
	}

	// --- what the game reads -----------------------------------------------------

	public boolean held(Button b) {
		return held[b.ordinal()];
	}

	public boolean pressed(Button b) {
		return pressed[b.ordinal()];
	}

	/** Pressed, or held long enough to auto-repeat. For menu cursors. */
	public boolean repeat(Button b) {
		return repeated[b.ordinal()];
	}

	/** Consumes a press so another listener in the same tick doesn't also act on it. */
	public void consume(Button b) {
		pressed[b.ordinal()] = false;
		repeated[b.ordinal()] = false;
	}

	public void consumeAll() {
		for (int i = 0; i < N; i++) {
			pressed[i] = false;
			repeated[i] = false;
		}
		clicked = false;
		typed = "";
		backspaces = 0;
	}

	public String typed() {
		return typed;
	}

	public int backspaces() {
		return backspaces;
	}

	public float mouseX() {
		return mouseX;
	}

	public float mouseY() {
		return mouseY;
	}

	public boolean clicked() {
		return clicked;
	}

	public int scrolled() {
		return scroll;
	}

	public boolean mouseIn(float x, float y, float w, float h) {
		return mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
	}

	/**
	 * The mouse is over this box and was moved or clicked this tick. Menus use this to
	 * follow the pointer, so a cursor left resting on a row doesn't fight the keyboard.
	 */
	public boolean hover(float x, float y, float w, float h) {
		return (mouseMoved || clicked) && mouseIn(x, y, w, h);
	}

	/** -1, 0 or 1 on each axis from the held direction buttons. */
	public int axisX() {
		return (held(Button.RIGHT) ? 1 : 0) - (held(Button.LEFT) ? 1 : 0);
	}

	public int axisY() {
		return (held(Button.DOWN) ? 1 : 0) - (held(Button.UP) ? 1 : 0);
	}

	/** The key the player presses for a button, as shown in hints. */
	public String key(Button b) {
		return names[b.ordinal()];
	}

	public void setKey(Button b, String name) {
		if (name != null && !name.isBlank()) {
			names[b.ordinal()] = name;
		}
	}
}
