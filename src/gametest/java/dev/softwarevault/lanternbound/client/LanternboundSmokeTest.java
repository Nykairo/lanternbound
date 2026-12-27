package dev.softwarevault.lanternbound.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.look.SkinImage;
import dev.softwarevault.lanternbound.game.look.SkinTones;
import dev.softwarevault.lanternbound.game.scene.EchoRainScene;
import dev.softwarevault.lanternbound.game.scene.HatScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.RematchScene;
import dev.softwarevault.lanternbound.game.scene.RetireScene;
import dev.softwarevault.lanternbound.game.scene.TrophyScene;
import dev.softwarevault.lanternbound.game.skyblock.Election;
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

	/**
	 * Waits for this account's skin to be read (a default skin, offline in CI) and checks that
	 * Minecraft's own image reader gives the same pixels as Java's, so colours are not swapped.
	 */
	private static void skinRead(ClientGameTestContext ctx) {
		for (int i = 0; i < 60 && ctx.computeOnClient(mc -> LanternboundClient.core().skinTones() == null); i++) {
			ctx.waitTicks(10);
		}
		int[] tones = ctx.computeOnClient(mc -> LanternboundClient.core().skinTones());
		if (tones == null) {
			throw new AssertionError("the player's skin was never read");
		}
		System.out.println("[lanternbound-smoke] skin colours " + HeroLook.write(tones));
		ctx.runOnClient(mc -> {
			PlayerSkin skin = DefaultPlayerSkin.get(mc.getUser().getProfileId());
			try (var in = mc.getResourceManager().open(skin.body().texturePath())) {
				byte[] png = in.readAllBytes();
				SkinImage ours = McSkins.decode(png, skin.model() == PlayerModelType.SLIM);
				java.awt.image.BufferedImage ref = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(png));
				int[] expected = ref.getRGB(0, 0, ref.getWidth(), ref.getHeight(), null, 0, ref.getWidth());
				for (int i = 0; i < expected.length; i++) {
					int a = ours.argb()[i];
					int b = expected[i];
					if (a != b && ((a >>> 24) != 0 || (b >>> 24) != 0)) {
						throw new AssertionError("pixel " + i + " of " + skin.body().texturePath() + " reads as "
								+ Integer.toHexString(a) + " in game but " + Integer.toHexString(b) + " in Java");
					}
				}
				if (!java.util.Arrays.equals(SkinTones.of(ours), LanternboundClient.core().skinTones())) {
					throw new AssertionError("the hero's colours do not match the default skin " + skin.body().texturePath());
				}
				System.out.println("[lanternbound-smoke] default skin " + skin.body().texturePath() + " reads the same in game and in Java");
			} catch (java.io.IOException e) {
				throw new java.io.UncheckedIOException(e);
			}
		});
	}

	/**
	 * The hero in the colours of a few real skins, fetched the way the mod fetches the player's:
	 * a profile, its skin texture, the download. Needs the internet, so a failure to reach
	 * Mojang only gets logged. LANTERNBOUND_PREVIEW_PLAYERS can name other players.
	 */
	private static void realSkins(ClientGameTestContext ctx) {
		String names = System.getenv().getOrDefault("LANTERNBOUND_PREVIEW_PLAYERS", "");
		if (names.isBlank()) {
			names = "Notch,jeb_,Dinnerbone";
		}
		int n = 0;
		for (String name : names.split(",")) {
			n++;
			try {
				java.util.UUID id = uuidOf(name.strip());
				var texture = ctx.computeOnClient(mc -> {
					var result = mc.services().sessionService().fetchProfile(id, false);
					return result == null ? null : McSkins.skinOf(mc, result.profile());
				});
				if (texture == null) {
					System.out.println("[lanternbound-smoke] preview " + n + ": no skin");
					continue;
				}
				java.net.Proxy proxy = ctx.computeOnClient(mc -> mc.getProxy());
				byte[] png = McSkins.download(texture.getUrl(), proxy);
				// kept next to the screenshots, to compare the hero with the skin it came from
				java.nio.file.Files.write(java.nio.file.Path.of("lanternbound-07d-source-" + n + ".png"), png);
				int[] tones = SkinTones.of(McSkins.decode(png, "slim".equals(texture.getMetadata("model"))));
				System.out.println("[lanternbound-smoke] preview " + n + ": " + HeroLook.write(tones));
				ctx.runOnClient(mc -> {
					var look = LanternboundClient.core().game().save().hero.look;
					look.ownSkin = false;
					look.tones = tones;
				});
				ctx.waitTicks(5);
				shot(ctx, "lanternbound-07c-skin-" + n);
			} catch (Exception e) {
				System.out.println("[lanternbound-smoke] preview " + n + " skipped: " + e);
			}
		}
		ctx.runOnClient(mc -> {
			var look = LanternboundClient.core().game().save().hero.look;
			look.ownSkin = true;
			look.tones = null;
		});
	}

	private static java.util.UUID uuidOf(String name) throws java.io.IOException {
		var c = (java.net.HttpURLConnection) java.net.URI.create("https://api.mojang.com/users/profiles/minecraft/" + name).toURL().openConnection();
		c.setConnectTimeout(8000);
		c.setReadTimeout(8000);
		try (var in = c.getInputStream()) {
			String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
			var m = java.util.regex.Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-f]{32})\"").matcher(json);
			if (!m.find()) {
				throw new java.io.IOException("no such player");
			}
			String hex = m.group(1);
			return new java.util.UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16), 16));
		} finally {
			c.disconnect();
		}
	}

	/** Puts a scene up, waits a little, takes its picture and leaves it again with Escape. */
	private static void look(ClientGameTestContext ctx, String name, java.util.function.Function<Game, Scene> scene) {
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.push(scene.apply(g));
		});
		ctx.waitTicks(15);
		shot(ctx, name);
		press(ctx, InputConstants.KEY_ESCAPE, 10);
		expect(ctx, "WorldScene");
	}

	private static void go(ClientGameTestContext ctx, String region) {
		ctx.runOnClient(mc -> LanternboundClient.core().game().world().travel(region, "start"));
		ctx.waitTicks(40);
		enterUntil(ctx, "WorldScene", 60);
		if (!ctx.computeOnClient(mc -> region.equals(LanternboundClient.core().game().world().region().id()))) {
			throw new AssertionError("could not get to " + region);
		}
	}

	/**
	 * The keepsakes: a pet at the hero's heels, trophies on the shelf at home, the hats, the bell
	 * and the two books, and a postcard that has to turn up in the real screenshots folder.
	 */
	private static void keepsakes(ClientGameTestContext ctx) {
		ctx.runOnClient(mc -> {
			var core = LanternboundClient.core();
			core.inject(new SbEvent.PetOut(Island.HUB, "Golden Dragon"));
			core.inject(new SbEvent.DragonKill(Island.END, "SUPERIOR"));
			core.inject(new SbEvent.KuudraKill(Island.KUUDRA, 5));
			core.inject(new SbEvent.SkillLevelUp(Island.GARDEN, Skill.FARMING, 60));
			core.inject(new SbEvent.Coins(Island.HUB, 25_000_000));
			core.inject(new SbEvent.Death(Island.DUNGEON, "were killed by Zombie Villager."));
			var save = core.game().save();
			save.hero.look.hat = "wizard";
			save.world.flags.add("boss.sexton");
			save.world.flags.add("boss.vey");
			save.stats.counters.put("best.sexton", 38_400L);
			save.stats.counters.put("kills.dimwisp", 12L);
		});
		go(ctx, "home");
		ctx.getInput().holdKeyFor(InputConstants.KEY_W, 20);
		ctx.waitTicks(40);
		shot(ctx, "lanternbound-20-home");
		shotFullHd(ctx, "lanternbound-20b-home-1080p");
		look(ctx, "lanternbound-21-trophies", g -> new TrophyScene(g, 0));
		look(ctx, "lanternbound-22-hats", g -> new HatScene(g, true));
		look(ctx, "lanternbound-23-rematch", g -> new RematchScene(g, g.world(), "sexton"));
		look(ctx, "lanternbound-24-bestiary", g -> new MenuScene(g, g.world(), MenuScene.Tab.BEASTS));

		// a song from the songbook plays, and is really Minecraft's music while it does
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.push(new MenuScene(g, g.world(), MenuScene.Tab.SONGS));
		});
		ctx.waitTicks(10);
		press(ctx, InputConstants.KEY_RETURN, 30);
		shot(ctx, "lanternbound-25-songbook");
		if (!ourMusicPlaying(ctx)) {
			System.out.println("[lanternbound-smoke] the songbook's song is not playing (no sound device here?)");
		}
		press(ctx, InputConstants.KEY_ESCAPE, 10);

		// the statue on the square, then a postcard of it
		go(ctx, "lanternvale");
		ctx.waitTicks(100);
		shot(ctx, "lanternbound-26-lanternvale");
		java.nio.file.Path folder = ctx.computeOnClient(mc -> mc.gameDirectory.toPath().resolve("screenshots"));
		press(ctx, InputConstants.KEY_P, 2);
		java.nio.file.Path card = null;
		for (int i = 0; i < 60 && card == null; i++) {
			ctx.waitTicks(5);
			String said = ctx.computeOnClient(mc -> LanternboundClient.core().game().world().cardNote);
			if (!said.isEmpty()) {
				if (!said.contains("saved with")) {
					throw new AssertionError("the postcard went wrong: " + said);
				}
				try (var files = java.nio.file.Files.list(folder)) {
					card = files.filter(f -> f.getFileName().toString().startsWith("postcard_lanternvale_")).findFirst()
							.orElseThrow(() -> new AssertionError("no postcard in " + folder));
				} catch (java.io.IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			}
		}
		if (card == null) {
			throw new AssertionError("the postcard never arrived");
		}
		shot(ctx, "lanternbound-27-postcard-note");
		try {
			var picture = javax.imageio.ImageIO.read(card.toFile());
			System.out.println("[lanternbound-smoke] postcard " + card.getFileName() + " " + picture.getWidth() + "x" + picture.getHeight());
			java.nio.file.Files.copy(card, java.nio.file.Path.of("lanternbound-28-postcard.png"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}

		// large letters and a calm screen
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.settings().bigText = true;
			g.settings().calm = true;
			g.world().runScript("talk_toque");
		});
		ctx.waitTicks(120);
		expect(ctx, "DialogScene");
		shot(ctx, "lanternbound-29-large-letters");
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.settings().bigText = false;
			g.settings().calm = false;
			g.pop(g.top());
			g.save().hero.look.hat = "";
		});
		go(ctx, "hearthstead");
	}

	/** The card, the tracker and the chat line over a real world, as they look while SkyBlock is played. */
	private static void overlay(ClientGameTestContext ctx) {
		// before the first card comes up, so that its words are in the chat as well
		ctx.runOnClient(mc -> LanternboundClient.core().settings.chatNotices = true);
		try (var world = ctx.worldBuilder().create()) {
			ctx.waitTicks(100);
			ctx.runOnClient(mc -> {
				var core = LanternboundClient.core();
				long now = System.currentTimeMillis();
				core.tracker.onScoreboard("SKYBLOCK", java.util.List.of(" \u23E3 Village", "Purse: 1,234"), now);
				core.tracker.onTabList(java.util.List.of("Area: Hub", " Profile: Mango"));
				var quests = core.active().quests;
				quests.active.clear();
				quests.accept(core.quests.get("lv_market"), dev.softwarevault.lanternbound.game.quest.Sky.unknown(), now);
				core.inject(new SbEvent.RareDrop(Island.HUB, 2, "VERY RARE DROP! Griffin Feather (+30% Magic Find)"));
			});
			ctx.waitTicks(15);
			// one goal moves while the player looks on
			ctx.runOnClient(mc -> LanternboundClient.core().active().quests.active.get(0).progress[1] += 130);
			ctx.waitTicks(25);
			shot(ctx, "lanternbound-30-overlay");
			ctx.getInput().resizeWindow(1920, 1080);
			ctx.runOnClient(mc -> LanternboundClient.core().settings.hudCorner = dev.softwarevault.lanternbound.game.Settings.Corner.MIDDLE_LEFT);
			ctx.waitTicks(10);
			shot(ctx, "lanternbound-30b-overlay-1080p");
			ctx.runOnClient(mc -> LanternboundClient.core().settings.hudScale = 2);
			ctx.waitTicks(10);
			shot(ctx, "lanternbound-30c-overlay-large");
			ctx.getInput().resizeWindow(854, 480);
			ctx.runOnClient(mc -> {
				var core = LanternboundClient.core();
				core.settings.hudScale = 1;
				core.settings.hudCorner = dev.softwarevault.lanternbound.game.Settings.Corner.TOP_RIGHT;
				core.settings.chatNotices = false;
			});
			skillsMenu(ctx, world);
		}
	}

	/**
	 * A chest that looks like SkyBlock's skills menu, opened by the server the way SkyBlock does
	 * it: one look at it and the quests know that Enchanting is at its limit.
	 */
	private static void skillsMenu(ClientGameTestContext ctx, TestSingleplayerContext world) {
		ctx.runOnClient(mc -> {
			var core = LanternboundClient.core();
			core.active().quests.active.clear();
			core.active().quests.accept(core.quests.get("sb_longbook"), core.sky(), System.currentTimeMillis());
			core.active().quests.accept(core.quests.get("lv_slayer"), core.sky(), System.currentTimeMillis());
		});
		world.getServer().runOnServer(server -> {
			SimpleContainer chest = new SimpleContainer(54);
			int slot = 19;
			for (Skill s : Skill.MAIN) {
				boolean top = s == Skill.ENCHANTING;
				ItemStack item = new ItemStack(Items.PAPER);
				item.set(DataComponents.CUSTOM_NAME, Component.literal(s.label + (top ? " LX" : " XXXI")));
				item.set(DataComponents.LORE, new ItemLore(java.util.List.of(Component.literal("Some words about it."),
						Component.literal(top ? "Max Skill level reached!" : "Progress to Level XXXII: 12%"))));
				chest.setItem(slot++, item);
			}
			ServerPlayer player = server.getPlayerList().getPlayers().get(0);
			player.openMenu(new SimpleMenuProvider((id, bag, p) -> ChestMenu.sixRows(id, bag, chest), Component.literal("Your Skills")));
		});
		ctx.waitTicks(20);
		String level = "";
		for (int i = 0; i < 20 && !level.equals("60 max"); i++) {
			ctx.runOnClient(mc -> {
				var tracker = LanternboundClient.core().tracker;
				tracker.onScoreboard("SKYBLOCK", java.util.List.of(" \u23E3 Village"), System.currentTimeMillis());
				tracker.onTabList(java.util.List.of("Area: Hub", " Profile: Mango", " SB Level: [184] 12/100 XP", " Catacombs 27: 41.2%"));
			});
			ctx.waitTicks(4);
			level = ctx.computeOnClient(mc -> {
				var me = LanternboundClient.core().skyProfile();
				return me.skill(Skill.ENCHANTING) + (me.maxed(Skill.ENCHANTING) ? " max" : "");
			});
		}
		if (!level.equals("60 max") || ctx.computeOnClient(mc -> LanternboundClient.core().skillLevel(Skill.MINING)) != 31) {
			throw new AssertionError("the skills menu was not read, Enchanting is " + level);
		}
		ctx.waitTicks(60);
		String jobs = ctx.computeOnClient(mc -> {
			var core = LanternboundClient.core();
			StringBuilder sb = new StringBuilder();
			for (var q : core.active().quests.active) {
				for (var goal : q.goals(core.quests.get(q.id))) {
					sb.append(q.id).append(": ").append(goal.describe(goal.amount)).append("; ");
				}
			}
			return sb.toString();
		});
		System.out.println("[lanternbound-smoke] with Enchanting at 60: " + jobs);
		if (jobs.contains("Enchanting level")) {
			throw new AssertionError("a quest still asks for an Enchanting level: " + jobs);
		}
		shot(ctx, "lanternbound-31-skills-menu");
		ctx.runOnClient(mc -> mc.player.closeContainer());
		ctx.waitTicks(10);
		shot(ctx, "lanternbound-31b-skills-known");
		ctx.setScreen(LanternboundClient::newScreen);
		ctx.waitTicks(40);
		// the echo that came in meanwhile first, then the two pages about the player and the quests
		for (int i = 0; i < 6 && ctx.computeOnClient(mc -> LanternboundClient.core().game().top() instanceof EchoRainScene); i++) {
			press(ctx, InputConstants.KEY_RETURN, 20);
		}
		openTab(ctx, MenuScene.Tab.SKYBLOCK);
		shotFullHd(ctx, "lanternbound-32-skyblock-you");
		press(ctx, InputConstants.KEY_DOWN, 10);
		shotFullHd(ctx, "lanternbound-32b-skyblock-sky");
		press(ctx, InputConstants.KEY_ESCAPE, 10);
		openTab(ctx, MenuScene.Tab.QUESTS);
		shotFullHd(ctx, "lanternbound-33-fitted-quests");
		ctx.runOnClient(mc -> mc.gui.setScreen(null));
		ctx.waitTicks(10);
	}

	private static void openTab(ClientGameTestContext ctx, MenuScene.Tab tab) {
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.push(new MenuScene(g, g.world(), tab));
		});
		ctx.waitTicks(15);
		expect(ctx, "MenuScene");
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
		// the hero wears this account's skin; picking a colour switches to picked colours
		skinRead(ctx);
		shot(ctx, "lanternbound-04-look");
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_RIGHT, 3);
		press(ctx, InputConstants.KEY_DOWN, 3);
		press(ctx, InputConstants.KEY_LEFT, 3);
		shot(ctx, "lanternbound-04b-look-chosen");
		press(ctx, InputConstants.KEY_UP, 3);
		press(ctx, InputConstants.KEY_UP, 3);
		press(ctx, InputConstants.KEY_RIGHT, 3);
		for (int i = 0; i < 4; i++) {
			press(ctx, InputConstants.KEY_DOWN, 3);
		}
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
		if (!ctx.computeOnClient(mc -> LanternboundClient.core().game().save().hero.look.ownSkin)) {
			throw new AssertionError("the new hero should wear the player's skin");
		}
		realSkins(ctx);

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

		// the mayor, from the real Hypixel API: the runner is online, so this is the live reply.
		// No answer (rate limit, outage) is not a failure, the mayor just stays up in the sky.
		for (int i = 0; i < 40 && ctx.computeOnClient(mc -> LanternboundClient.core().election() == null); i++) {
			ctx.waitTicks(10);
		}
		String mayor = ctx.computeOnClient(mc -> {
			Election e = LanternboundClient.core().election();
			return e == null ? "no answer" : e.name() + ", so " + Mayors.of(e).title() + " in the isles";
		});
		System.out.println("Lanternbound mayor from the Hypixel API: " + mayor);
		ctx.runOnClient(mc -> {
			Game g = LanternboundClient.core().game();
			g.push(new MenuScene(g, g.world(), MenuScene.Tab.SKYBLOCK));
		});
		ctx.waitTicks(15);
		expect(ctx, "MenuScene");
		shot(ctx, "lanternbound-11c-skyblock");
		press(ctx, InputConstants.KEY_ESCAPE, 10);

		// SkyBlock does its part: the first echo rains down
		ctx.runOnClient(mc -> LanternboundClient.core().inject(new SbEvent.SkillXp(Island.HUB, Skill.FARMING, 400, 40, 12)));
		ctx.waitTicks(60);
		shot(ctx, "lanternbound-12-echo-rain");
		enterUntil(ctx, "WorldScene", 40);

		keepsakes(ctx);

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
		overlay(ctx);
		System.out.println("[lanternbound-smoke] all stops reached");
	}
}
