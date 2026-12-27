package dev.softwarevault.lanternbound.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModDependency;
import net.minecraft.client.Minecraft;

import dev.softwarevault.lanternbound.game.look.HeroLook;

/**
 * A look at itself for CI, in a game started with -Dlanternbound.selfTest=report.txt and
 * nothing installed but what the mod needs: once the first menu is up it checks that all of
 * that was found and that the SkyBlock API answers, opens the Lanternbound window, waits for
 * the player's skin to be read, closes the window again, writes what it saw to the report and
 * quits. Without the property it never runs.
 */
final class SelfTest {
	private static final int TITLE_TIMEOUT = 20 * 90;
	private static final int SKIN_TIMEOUT = 20 * 30;

	private final Path report;
	private final List<String> lines = new ArrayList<>();
	private int step;
	private int ticks;

	private SelfTest(Path report) {
		this.report = report;
	}

	/** The check, if this game was started for one. */
	static SelfTest fromSystem() {
		String file = System.getProperty("lanternbound.selfTest");
		return file == null || file.isBlank() ? null : new SelfTest(Path.of(file));
	}

	void tick(Minecraft mc) {
		ticks++;
		try {
			switch (step) {
				case 0 -> {
					// loading is over and a menu is up: the title screen, or the accessibility
					// screen a brand new game shows first
					if (mc.gui.overlay() == null && mc.gui.screen() != null && ticks > 40) {
						ok("menu up after " + ticks + " ticks: " + mc.gui.screen().getClass().getSimpleName());
						dependencies();
						skyblockApi(mc);
						mc.gui.setScreen(LanternboundClient.newScreen());
						next();
					} else if (ticks > TITLE_TIMEOUT) {
						fail("the game never got past loading (" + mc.gui.overlay() + ", " + mc.gui.screen() + ")");
					}
				}
				case 1 -> {
					if (ticks >= 60) {
						if (!(mc.gui.screen() instanceof GameScreen)) {
							fail("the Lanternbound window did not stay open, found " + mc.gui.screen());
						} else {
							ok("the Lanternbound window is open and drawing (" + LanternboundClient.core().game().top().getClass().getSimpleName() + ")");
							next();
						}
					}
				}
				case 2 -> {
					int[] tones = LanternboundClient.core().skinTones();
					if (tones != null) {
						ok("skin read after " + ticks + " ticks: " + HeroLook.write(tones));
						mc.gui.setScreen(null);
						next();
					} else if (ticks > SKIN_TIMEOUT) {
						fail("the skin was never read");
					}
				}
				case 3 -> {
					if (ticks >= 20) {
						ok("closed again, back in Minecraft");
						finish(mc);
					}
				}
				default -> {
				}
			}
		} catch (RuntimeException | LinkageError e) {
			fail("step " + step + " threw " + e);
		}
		if (step == -1) {
			finish(mc);
		}
	}

	/** Everything in "depends" is there, and who brought it. */
	private void dependencies() {
		FabricLoader loader = FabricLoader.getInstance();
		ModContainer self = loader.getModContainer("lanternbound").orElseThrow();
		for (ModDependency dep : self.getMetadata().getDependencies()) {
			if (dep.getKind() != ModDependency.Kind.DEPENDS) {
				continue;
			}
			var found = loader.getModContainer(dep.getModId());
			if (found.isEmpty()) {
				fail("missing " + dep.getModId());
				continue;
			}
			ModContainer mod = found.get();
			String from = mod.getContainingMod().map(c -> " inside " + c.getMetadata().getId()).orElse("");
			ok(dep.getModId() + " " + mod.getMetadata().getVersion().getFriendlyString() + from);
		}
	}

	/** The SkyBlock API answers everything the quests go by. */
	private void skyblockApi(Minecraft mc) {
		List<String> silent = LanternboundClient.unanswered(mc);
		if (silent.isEmpty()) {
			ok("the SkyBlock API answers");
		} else {
			fail("the SkyBlock API has no answer for " + String.join(", ", silent));
		}
	}

	private void next() {
		if (step >= 0) {
			step++;
			ticks = 0;
		}
	}

	private void ok(String what) {
		lines.add("ok " + what);
		McPlatform.LOG.info("[self-test] ok {}", what);
	}

	private void fail(String what) {
		lines.add("fail " + what);
		McPlatform.LOG.error("[self-test] fail {}", what);
		step = -1;
	}

	private void finish(Minecraft mc) {
		lines.add("done");
		try {
			Files.createDirectories(report.toAbsolutePath().getParent());
			Files.write(report, lines, StandardCharsets.UTF_8);
		} catch (IOException e) {
			McPlatform.LOG.error("[self-test] could not write " + report, e);
		}
		step = 99;
		mc.stop();
	}
}
