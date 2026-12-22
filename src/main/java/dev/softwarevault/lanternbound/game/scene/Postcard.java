package dev.softwarevault.lanternbound.game.scene;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sketch;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Png;
import dev.softwarevault.lanternbound.game.world.Level;

/**
 * A postcard from wherever the hero is standing: the view without anything written over it, in a
 * paper frame with the name of the place, the date and a stamp. The view is only noted down on
 * the game's own thread; painting it and saving the file happen on another one, so nothing
 * stutters.
 */
final class Postcard {
	/** Paper around the picture, and the strip under it for the words. */
	private static final int EDGE = 10;
	private static final int STRIP = 42;
	/** How much bigger the saved picture is than the game's own pixels. */
	private static final int ZOOM = 3;
	private static final int PAPER = 0xFFF7F0DE;
	private static final int INK = 0xFF3A2618;
	private static final int FAINT = 0xFF8A6A50;

	private Postcard() {
	}

	/** Takes one, and says how it went once it is saved. */
	static void take(Game game, WorldScene world, Consumer<String> done) {
		Level level = world.level();
		int vw = game.viewWidth();
		int vh = game.viewHeight();
		Sketch s = new Sketch();
		int w = vw + EDGE * 2;
		int h = vh + EDGE + STRIP;
		LocalDateTime when = LocalDateTime.ofInstant(Instant.ofEpochMilli(game.now()), ZoneId.systemDefault());
		s.frameAt(0, 0, w, h);
		s.rect(0, 0, w, h, PAPER);
		s.frameAt(EDGE, EDGE, vw, vh);
		level.posing = true;
		try {
			level.render(s, 1);
		} finally {
			level.posing = false;
		}
		s.frameAt(0, 0, w, h);
		words(s, game, world.region(), when, w, h);
		Path dir = game.core.platform.pictureDir();
		String name = "postcard_" + world.region().id() + "_" + when.format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss", Locale.ROOT));
		Atlas atlas = game.atlas();
		Thread t = new Thread(() -> {
			try {
				save(dir, name, s.paint(atlas, w, h), w, h);
				done.accept("Postcard saved with your screenshots");
			} catch (IOException | RuntimeException e) {
				game.core.platform.warn("could not save a postcard", e);
				done.accept("The postcard couldn't be saved");
			}
		}, "lanternbound postcard");
		t.setDaemon(true);
		t.start();
	}

	private static void words(Canvas g, Game game, RegionDef place, LocalDateTime when, int w, int h) {
		Font f = game.font();
		int top = h - STRIP;
		// the picture sits a hair deeper than the paper
		g.frame(EDGE - 1, EDGE - 1, w - EDGE * 2 + 2, h - EDGE - STRIP + 2, 0xFFB9A888);
		g.frame(0, 0, w, h, 0xFFD9CDB0);
		g.rect(1, h - 2, w - 2, 1, 0xFFE6DCC2);
		for (int i = 0; i < 60; i++) {
			// flecks in the paper, the same on every card
			int x = (i * 73 + 11) % (w - 4) + 2;
			int y = top + 2 + (i * 37 + 5) % (STRIP - 5);
			g.rect(x, y, 1, 1, i % 3 == 0 ? 0xFFEADFC4 : 0xFFFCF7E8);
		}
		f.rich(g, place.name(), EDGE + 2, top + 8, 2, INK, Integer.MAX_VALUE, 0, false);
		String line = when.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)) + ", with love from " + game.save().hero.name;
		f.draw(g, line, EDGE + 2, top + 27, FAINT);
		// one stamp for the isles, one for the road under them, one for home, and a postmark half over it
		Sprite stamp = game.atlas().get("ui.stamp." + (place.indoors() ? 2 : place.below() ? 1 : 0));
		int sx = w - EDGE - stamp.w() - 2;
		int sy = top + (STRIP - stamp.h()) / 2;
		g.sprite(stamp, sx, sy, 1, Canvas.WHITE);
		Sprite mark = game.atlas().get("ui.postmark");
		g.sprite(mark, sx - mark.w() + 14, sy + (stamp.h() - mark.h()) / 2f, 1, 0xB03A2E56);
	}

	/** Never writes over a picture that is already there. */
	private static void save(Path dir, String name, int[] pixels, int w, int h) throws IOException {
		Files.createDirectories(dir);
		Path file = dir.resolve(name + ".png");
		for (int i = 1; Files.exists(file); i++) {
			file = dir.resolve(name + "_" + i + ".png");
		}
		try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(file))) {
			Png.write(out, pixels, w, h, ZOOM);
		}
	}
}
