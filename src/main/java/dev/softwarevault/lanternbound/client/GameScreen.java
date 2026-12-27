package dev.softwarevault.lanternbound.client;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.Music;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.scene.WorldScene;

/**
 * The game window. Picks a virtual resolution of at least 426 by 240 that divides the real
 * window into whole pixels (so 1920x1080 fullscreen and a 1920 wide window both get 4x),
 * hands the game a canvas, and turns keys into game buttons.
 */
final class GameScreen extends Screen {
	private static final int MIN_W = 426;
	private static final int MIN_H = 240;

	private final Game game;
	private final McCanvas canvas;
	private final McAudio audio;
	/** Keys and mouse buttons down right now (mouse buttons stored as -1 - button). */
	private final Set<Integer> down = new HashSet<>();
	private long lastFrame;
	private float scaleToGui = 1;

	GameScreen(Game game, McAudio audio) {
		super(Component.literal("Lanternbound"));
		this.game = game;
		this.audio = audio;
		this.canvas = new McCanvas(game.atlas());
		game.setAudio(audio);
	}

	@Override
	public void added() {
		super.added();
		lastFrame = System.nanoTime();
		nameKeys();
		game.open();
	}

	/** Keys are told apart by where they are, so hints show the letter this keyboard has there (Z for W in France). */
	private void nameKeys() {
		Object[][] letters = {{Button.UP, "w"}, {Button.DOWN, "s"}, {Button.LEFT, "a"}, {Button.RIGHT, "d"}, {Button.ATTACK, "j"},
				{Button.INTERACT, "e"}, {Button.ITEM, "q"}, {Button.MAP, "m"}, {Button.QUESTS, "l"}, {Button.AUTO, "f"},
				{Button.PHOTO, "p"}};
		for (Object[] l : letters) {
			String name = InputConstants.getKey("key.keyboard." + l[1]).getDisplayName().getString().toUpperCase(Locale.ROOT);
			game.input().setKey((Button) l[0], name.matches("[A-Z]") ? name : ((String) l[1]).toUpperCase(Locale.ROOT));
		}
	}

	@Override
	public void removed() {
		// Minecraft would let our song play out over the world, so stop it here
		audio.stopMusic();
		// this can happen halfway through a frame that still draws the pictures
		LanternboundClient.nextTick(canvas::release);
		game.closed();
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		// Esc is the game's back button; the pause menu has the way out
		return false;
	}

	@Override
	public Music getBackgroundMusic() {
		return audio.current();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		// the game paints every pixel itself
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		Minecraft mc = Minecraft.getInstance();
		var window = mc.getWindow();
		int realW = Math.max(1, window.getWidth());
		int realH = Math.max(1, window.getHeight());
		int k = Math.max(1, Math.min(realW / MIN_W, realH / MIN_H));
		// a window that isn't a whole number of game pixels wide cuts the last one off, rather than leaving a gap
		int vw = (realW + k - 1) / k;
		int vh = (realH + k - 1) / k;
		float realToGui = 1f / Math.max(1, window.getGuiScale());
		scaleToGui = k * realToGui;
		if (!mc.isWindowActive() && !down.isEmpty()) {
			game.input().releaseAll();
			down.clear();
		}
		game.input().mouse((float) (mouseX / scaleToGui), (float) (mouseY / scaleToGui));
		long now = System.nanoTime();
		double seconds = Math.min(0.25, (now - lastFrame) / 1e9);
		lastFrame = now;
		g.fill(0, 0, width, height, 0xFF0B0814);
		g.pose().pushMatrix();
		g.pose().scale(realToGui, realToGui);
		canvas.begin(g, vw, vh, k);
		game.frame(seconds, canvas);
		g.pose().popMatrix();
	}

	// --- keys -------------------------------------------------------------------------

	/** Which game buttons a key stands for outside of text boxes. */
	private static Button[] buttonsFor(int key) {
		return switch (key) {
			case InputConstants.KEY_W, InputConstants.KEY_UP -> new Button[] {Button.UP};
			case InputConstants.KEY_S, InputConstants.KEY_DOWN -> new Button[] {Button.DOWN};
			case InputConstants.KEY_A, InputConstants.KEY_LEFT -> new Button[] {Button.LEFT};
			case InputConstants.KEY_D, InputConstants.KEY_RIGHT -> new Button[] {Button.RIGHT};
			case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> new Button[] {Button.CONFIRM};
			case InputConstants.KEY_SPACE -> new Button[] {Button.CONFIRM, Button.DODGE};
			case InputConstants.KEY_E -> new Button[] {Button.INTERACT};
			case InputConstants.KEY_J -> new Button[] {Button.ATTACK};
			case InputConstants.KEY_K, InputConstants.KEY_LSHIFT -> new Button[] {Button.DODGE};
			case InputConstants.KEY_1 -> new Button[] {Button.SKILL1};
			case InputConstants.KEY_2 -> new Button[] {Button.SKILL2};
			case InputConstants.KEY_3 -> new Button[] {Button.SKILL3};
			case InputConstants.KEY_4 -> new Button[] {Button.SKILL4};
			case InputConstants.KEY_Q -> new Button[] {Button.ITEM};
			case InputConstants.KEY_TAB, InputConstants.KEY_I -> new Button[] {Button.MENU};
			case InputConstants.KEY_M -> new Button[] {Button.MAP};
			case InputConstants.KEY_F -> new Button[] {Button.AUTO};
			case InputConstants.KEY_L -> new Button[] {Button.QUESTS};
			case InputConstants.KEY_P -> new Button[] {Button.PHOTO};
			case InputConstants.KEY_ESCAPE, InputConstants.KEY_BACKSPACE -> new Button[] {Button.BACK};
			default -> new Button[0];
		};
	}

	/** While a name is being typed, letters are letters; only a few keys still steer. */
	private static Button[] textButtonsFor(int key) {
		return switch (key) {
			case InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> new Button[] {Button.CONFIRM};
			case InputConstants.KEY_ESCAPE -> new Button[] {Button.BACK};
			case InputConstants.KEY_UP -> new Button[] {Button.UP};
			case InputConstants.KEY_DOWN -> new Button[] {Button.DOWN};
			default -> new Button[0];
		};
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		Input in = game.input();
		if (game.wantsText() && event.key() == InputConstants.KEY_BACKSPACE) {
			in.backspace();
			return true;
		}
		Button[] buttons = game.wantsText() ? textButtonsFor(event.key()) : buttonsFor(event.key());
		// the system's own key repeat would double the game's, so a held key only counts once
		if (!down.add(event.key())) {
			return buttons.length > 0;
		}
		for (Button b : buttons) {
			in.press(b);
		}
		return buttons.length > 0 || super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		down.remove(event.key());
		refreshHeld();
		return true;
	}

	/** A button stays held while any key or mouse button that means it is still down. */
	private void refreshHeld() {
		boolean text = game.wantsText();
		boolean[] held = new boolean[Button.values().length];
		for (int key : down) {
			Button[] buttons;
			if (key == -1 - InputConstants.MOUSE_BUTTON_LEFT) {
				buttons = new Button[] {Button.ATTACK};
			} else if (key == -1 - InputConstants.MOUSE_BUTTON_RIGHT) {
				buttons = new Button[] {Button.DODGE};
			} else {
				buttons = text ? textButtonsFor(key) : buttonsFor(key);
			}
			for (Button b : buttons) {
				held[b.ordinal()] = true;
			}
		}
		Input in = game.input();
		for (Button b : Button.values()) {
			if (!held[b.ordinal()] && in.held(b)) {
				in.setHeld(b, false);
			}
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (game.wantsText()) {
			String s = event.codepointAsString();
			for (int i = 0; i < s.length(); i++) {
				game.input().type(s.charAt(i));
			}
			return true;
		}
		return false;
	}

	// --- mouse ------------------------------------------------------------------------

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		Input in = game.input();
		in.mouse((float) (event.x() / scaleToGui), (float) (event.y() / scaleToGui));
		boolean inWorld = game.top() instanceof WorldScene;
		if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			if (inWorld) {
				down.add(-1 - InputConstants.MOUSE_BUTTON_LEFT);
				in.press(Button.ATTACK);
			} else {
				in.click();
			}
			return true;
		}
		if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
			if (inWorld) {
				down.add(-1 - InputConstants.MOUSE_BUTTON_RIGHT);
				in.press(Button.DODGE);
			} else {
				game.rightClick();
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		down.remove(-1 - event.button());
		refreshHeld();
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		game.input().scroll(scrollY > 0 ? -1 : scrollY < 0 ? 1 : 0);
		return true;
	}
}
