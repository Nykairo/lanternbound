package dev.softwarevault.lanternbound.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.scene.RetireScene;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;

/**
 * Starts the real client, opens Lanternbound with real key presses and plays the start of
 * a story, taking a screenshot at each stop. Any exception on the client fails the run.
 */
public final class LanternboundSmokeTest implements FabricClientGameTest {
	private static String top(ClientGameTestContext ctx) {
		return ctx.computeOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			return g.top() == null ? "none" : g.top().getClass().getSimpleName();
		});
	}

	private static void press(ClientGameTestContext ctx, int key, int wait) {
		ctx.getInput().pressKey(key);
		ctx.waitTicks(wait);
	}

	/** Presses Enter until the given scene is on top; fails the run if it never shows up. */
	private static void enterUntil(ClientGameTestContext ctx, String scene, int tries) {
		for (int i = 0; i < tries && !top(ctx).equals(scene); i++) {
			press(ctx, InputConstants.KEY_RETURN, 3);
		}
		expect(ctx, scene);
	}

	private static void expect(ClientGameTestContext ctx, String scene) {
		String now = top(ctx);
		if (!now.equals(scene)) {
			throw new AssertionError("expected " + scene + " on top but found " + now);
		}
	}

	/** Screenshot plus a log line, so the CI log tells the story even without the pictures. */
	private static void shot(ClientGameTestContext ctx, String name) {
		System.out.println("[lanternbound-smoke] " + name + " on " + top(ctx));
		ctx.takeScreenshot(name);
	}

	/**
	 * The same stop again in a 1920x1080 window, the size most players have in fullscreen.
	 * The game has to pick 480x270 there, and the screenshot shows whether everything fits.
	 */
	private static void shotFullHd(ClientGameTestContext ctx, String name) {
		ctx.getInput().resizeWindow(1920, 1080);
		ctx.waitTicks(4);
		String view = ctx.computeOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			return g.viewWidth() + "x" + g.viewHeight();
		});
		if (!view.equals("480x270")) {
			throw new AssertionError("a 1920x1080 window should show the game at 480x270, not " + view);
		}
		shot(ctx, name);
		ctx.getInput().resizeWindow(854, 480);
		ctx.waitTicks(4);
	}

	/** Every song the mod ships, read from its sounds.json. */
	private static java.util.List<String> tracks() {
		try (var in = LanternboundSmokeTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
			java.util.List<String> out = new java.util.ArrayList<>();
			var m = java.util.regex.Pattern.compile("\"music\\.([a-z_]+)\"\\s*:").matcher(json);
			while (m.find()) {
				out.add(m.group(1));
			}
			if (out.isEmpty()) {
				throw new AssertionError("no songs found in sounds.json");
			}
			return out;
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	/** Asks Minecraft whether one of Lanternbound's songs is still its current music. */
	private static boolean ourMusicPlaying(ClientGameTestContext ctx) {
		java.util.List<String> tracks = tracks();
		return ctx.computeOnClient(mc -> {
			Object manager = mc.getMusicManager();
			try {
				java.lang.reflect.Method check = manager.getClass().getMethod("isPlayingMusic", Music.class);
				for (String track : tracks) {
					Music m = new Music(Holder.direct(SoundEvent.createVariableRangeEvent(
							Identifier.fromNamespaceAndPath("lanternbound", "music." + track))), 0, 0, false);
					if ((boolean) check.invoke(manager, m)) {
						System.out.println("[lanternbound-smoke] still playing: " + track);
						return true;
					}
				}
				return false;
			} catch (NoSuchMethodException e) {
				System.out.println("[lanternbound-smoke] can't ask the music manager in this version, skipping");
				return false;
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.waitForScreen(TitleScreen.class);
		ctx.setScreen(LanternboundClient::newScreen);
		ctx.waitTicks(40);
		expect(ctx, "TitleScene");
		shot(ctx, "lanternbound-01-title");

		// a new story in the first slot, alone
		press(ctx, InputConstants.KEY_RETURN, 10);
		shot(ctx, "lanternbound-02-new-story");
		press(ctx, InputConstants.KEY_RETURN, 10);
		ctx.getInput().typeChars("Wren");
		ctx.waitTicks(5);
		shot(ctx, "lanternbound-03-name");
		press(ctx, InputConstants.KEY_RETURN, 5);
		press(ctx, InputConstants.KEY_RIGHT, 3);
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_RIGHT, 3);
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_LEFT, 3);
		shot(ctx, "lanternbound-04-look");
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_RETURN, 30);
		shot(ctx, "lanternbound-05-prologue");

		// through the prologue: the title card, Odile, Pip
		enterUntil(ctx, "TitleCardScene", 60);
		ctx.waitTicks(50);
		shot(ctx, "lanternbound-06-chapter-card");
		enterUntil(ctx, "WorldScene", 400);
		ctx.waitTicks(30);
		if (!ctx.computeOnClient(mc -> "hearthstead".equals(LanternboundClient.core().game().world().region().id()))) {
			throw new AssertionError("the story should start in Hearthstead");
		}
		shot(ctx, "lanternbound-07-hearthstead");
		shotFullHd(ctx, "lanternbound-07b-hearthstead-1080p");

		// walk a little, then the bag and the map
		ctx.getInput().holdKeyFor(InputConstants.KEY_D, 40);
		ctx.getInput().holdKeyFor(InputConstants.KEY_S, 20);
		ctx.waitTicks(10);
		shot(ctx, "lanternbound-08-walking");
		press(ctx, InputConstants.KEY_TAB, 15);
		expect(ctx, "MenuScene");
		shot(ctx, "lanternbound-09-bag");
		shotFullHd(ctx, "lanternbound-09b-bag-1080p");
		press(ctx, InputConstants.KEY_ESCAPE, 10);
		press(ctx, InputConstants.KEY_L, 15);
		shot(ctx, "lanternbound-10-quests");
		press(ctx, InputConstants.KEY_ESCAPE, 10);
		press(ctx, InputConstants.KEY_M, 15);
		expect(ctx, "MapScene");
		shot(ctx, "lanternbound-11-map");
		shotFullHd(ctx, "lanternbound-11b-map-1080p");
		press(ctx, InputConstants.KEY_ESCAPE, 10);

		// SkyBlock does its part: the first echo rains down
		ctx.runOnClient(mc -> LanternboundClient.core().inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 400, 40, 12)));
		ctx.waitTicks(60);
		shot(ctx, "lanternbound-12-echo-rain");
		enterUntil(ctx, "WorldScene", 40);

		// a boss fight, straight in
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.save().hero.level = 6;
			g.world().startArena(new BossArena("sexton", ""));
		});
		ctx.waitTicks(150);
		ctx.getInput().holdKeyFor(InputConstants.KEY_W, 30);
		for (int i = 0; i < 8; i++) {
			press(ctx, InputConstants.KEY_J, 6);
		}
		if (!ctx.computeOnClient(mc -> LanternboundClient.core().game().world().inArena())) {
			throw new AssertionError("the boss arena did not open");
		}
		shot(ctx, "lanternbound-13-boss");

		// F lets the wanderer fight alone; F again hands the fight back
		press(ctx, InputConstants.KEY_F, 10);
		if (!ctx.computeOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			return g.settings().autoCombat && g.world().level().hero.autoFighting(g.world().level());
		})) {
			throw new AssertionError("F did not switch on auto combat");
		}
		ctx.waitTicks(150);
		shot(ctx, "lanternbound-14-auto-fight");
		press(ctx, InputConstants.KEY_F, 10);
		if (ctx.computeOnClient(mc -> LanternboundClient.core().game().settings().autoCombat)) {
			throw new AssertionError("F did not switch auto combat off again");
		}

		// the ending, as the memorial plays it back
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.push(new RetireScene(g, g.save(), true));
		});
		ctx.waitTicks(200);
		expect(ctx, "RetireScene");
		shot(ctx, "lanternbound-15-retirement");
		ctx.waitTicks(700);
		shot(ctx, "lanternbound-16-retirement-later");
		press(ctx, InputConstants.KEY_ESCAPE, 20);

		// back to Minecraft through the pause menu
		press(ctx, InputConstants.KEY_ESCAPE, 15);
		shot(ctx, "lanternbound-17-pause");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		ctx.waitTicks(20);
		// the songs belong to the game window and have to stop with it
		if (ourMusicPlaying(ctx)) {
			throw new AssertionError("Lanternbound music kept playing after going back to Minecraft");
		}
		System.out.println("[lanternbound-smoke] all stops reached");
	}
}
