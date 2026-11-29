package dev.softwarevault.lanternbound.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.TitleScreen;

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

	/** Presses Enter until the given scene is on top, or gives up after a while. */
	private static void enterUntil(ClientGameTestContext ctx, String scene, int tries) {
		for (int i = 0; i < tries && !top(ctx).equals(scene); i++) {
			press(ctx, InputConstants.KEY_RETURN, 3);
		}
	}

	@Override
	public void runTest(ClientGameTestContext ctx) {
		ctx.waitForScreen(TitleScreen.class);
		ctx.setScreen(LanternboundClient::newScreen);
		ctx.waitTicks(40);
		ctx.takeScreenshot("lanternbound-01-title");

		// a new story in the first slot, alone
		press(ctx, InputConstants.KEY_RETURN, 10);
		ctx.takeScreenshot("lanternbound-02-new-story");
		press(ctx, InputConstants.KEY_RETURN, 10);
		ctx.getInput().typeChars("Wren");
		ctx.waitTicks(5);
		ctx.takeScreenshot("lanternbound-03-name");
		press(ctx, InputConstants.KEY_RETURN, 5);
		press(ctx, InputConstants.KEY_RIGHT, 3);
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_RIGHT, 3);
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_LEFT, 3);
		ctx.takeScreenshot("lanternbound-04-look");
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_RETURN, 30);
		ctx.takeScreenshot("lanternbound-05-prologue");

		// through the prologue: the title card, Odile, Pip
		enterUntil(ctx, "TitleCardScene", 60);
		ctx.waitTicks(50);
		ctx.takeScreenshot("lanternbound-06-chapter-card");
		enterUntil(ctx, "WorldScene", 400);
		ctx.waitTicks(30);
		ctx.takeScreenshot("lanternbound-07-hearthstead");

		// walk a little, then the bag and the map
		ctx.getInput().holdKeyFor(InputConstants.KEY_D, 40);
		ctx.getInput().holdKeyFor(InputConstants.KEY_S, 20);
		ctx.waitTicks(10);
		ctx.takeScreenshot("lanternbound-08-walking");
		press(ctx, InputConstants.KEY_TAB, 15);
		ctx.takeScreenshot("lanternbound-09-bag");
		press(ctx, InputConstants.KEY_ESCAPE, 10);
		press(ctx, InputConstants.KEY_L, 15);
		ctx.takeScreenshot("lanternbound-10-quests");
		press(ctx, InputConstants.KEY_ESCAPE, 10);
		press(ctx, InputConstants.KEY_M, 15);
		ctx.takeScreenshot("lanternbound-11-map");
		press(ctx, InputConstants.KEY_ESCAPE, 10);

		// SkyBlock does its part: the first echo rains down
		ctx.runOnClient(mc -> LanternboundClient.core().inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 400, 40, 12)));
		ctx.waitTicks(60);
		ctx.takeScreenshot("lanternbound-12-echo-rain");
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
		ctx.takeScreenshot("lanternbound-13-boss");

		// the ending, as the memorial plays it back
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.push(new RetireScene(g, g.save(), true));
		});
		ctx.waitTicks(200);
		ctx.takeScreenshot("lanternbound-14-retirement");
		ctx.waitTicks(700);
		ctx.takeScreenshot("lanternbound-15-retirement-later");
		press(ctx, InputConstants.KEY_ESCAPE, 20);

		// back to Minecraft through the pause menu
		press(ctx, InputConstants.KEY_ESCAPE, 15);
		ctx.takeScreenshot("lanternbound-16-pause");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		ctx.waitTicks(20);
	}
}
