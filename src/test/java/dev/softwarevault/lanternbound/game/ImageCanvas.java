package dev.softwarevault.lanternbound.game;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import javax.imageio.ImageIO;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/**
 * Draws for real, into an image, with the same atlas the game uses. Lets the tests look
 * at a menu or a whole map exactly as the player would, without starting Minecraft.
 */
final class ImageCanvas implements Canvas {
	private static BufferedImage[] pages;
	private static final Map<String, BufferedImage> TINTED = new HashMap<>();
	private static final Map<String, Boolean> SOLID = new HashMap<>();

	private final BufferedImage image;
	private final Graphics2D g;
	private final int grain;

	ImageCanvas(Atlas atlas, int w, int h) {
		this(atlas, w, h, 1);
	}

	/** The way a real screen shows it, with grain by grain real pixels for each of the game's. */
	ImageCanvas(Atlas atlas, int w, int h, int grain) {
		load(atlas);
		this.grain = grain;
		image = new BufferedImage(w * grain, h * grain, BufferedImage.TYPE_INT_ARGB);
		g = image.createGraphics();
		g.setColor(new Color(0xFF0B0814, true));
		g.fillRect(0, 0, w * grain, h * grain);
	}

	private static synchronized void load(Atlas atlas) {
		if (pages != null) {
			return;
		}
		pages = new BufferedImage[atlas.pageCount()];
		for (int i = 0; i < pages.length; i++) {
			try (InputStream in = ImageCanvas.class.getResourceAsStream("/assets/lanternbound/textures/atlas/" + atlas.pageFile(i))) {
				pages[i] = ImageIO.read(in);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}

	@Override
	public int width() {
		return image.getWidth() / grain;
	}

	@Override
	public int height() {
		return image.getHeight() / grain;
	}

	@Override
	public int grain() {
		return grain;
	}

	@Override
	public void sprite(Sprite s, float x, float y, float scale, int argb) {
		if (s == null || s.w() <= 0 || s.h() <= 0 || (argb >>> 24) == 0) {
			return;
		}
		BufferedImage src = tinted(s, argb);
		int k = Math.max(1, Math.round(scale * grain));
		g.drawImage(src, Math.round(x * grain), Math.round(y * grain), s.w() * k, s.h() * k, null);
		if ((argb >>> 24) >= 0xD0 && s.w() * scale >= 12 && s.h() * scale >= 12 && solid(s)) {
			LayoutProbe.cover(x, y, s.w() * scale, s.h() * scale);
		}
	}

	/** True for pictures that are mostly solid, like a map or a portrait frame's fill. */
	private static synchronized boolean solid(Sprite s) {
		return SOLID.computeIfAbsent(s.name(), k -> {
			BufferedImage raw = pages[s.page()].getSubimage(s.u(), s.v(), s.w(), s.h());
			int full = 0;
			for (int yy = 0; yy < s.h(); yy++) {
				for (int xx = 0; xx < s.w(); xx++) {
					if ((raw.getRGB(xx, yy) >>> 24) >= 0xD0) {
						full++;
					}
				}
			}
			return full >= 0.85f * s.w() * s.h();
		});
	}

	private static synchronized BufferedImage tinted(Sprite s, int argb) {
		String key = s.name() + "/" + Integer.toHexString(argb);
		BufferedImage done = TINTED.get(key);
		if (done != null) {
			return done;
		}
		BufferedImage raw = pages[s.page()].getSubimage(s.u(), s.v(), s.w(), s.h());
		BufferedImage out = new BufferedImage(s.w(), s.h(), BufferedImage.TYPE_INT_ARGB);
		float ta = (argb >>> 24) / 255f;
		float tr = (argb >> 16 & 0xFF) / 255f;
		float tg = (argb >> 8 & 0xFF) / 255f;
		float tb = (argb & 0xFF) / 255f;
		for (int yy = 0; yy < s.h(); yy++) {
			for (int xx = 0; xx < s.w(); xx++) {
				int p = raw.getRGB(xx, yy);
				int a = Math.round((p >>> 24) * ta);
				int r = Math.round((p >> 16 & 0xFF) * tr);
				int gg = Math.round((p >> 8 & 0xFF) * tg);
				int b = Math.round((p & 0xFF) * tb);
				out.setRGB(xx, yy, a << 24 | r << 16 | gg << 8 | b);
			}
		}
		if (TINTED.size() > 20000) {
			TINTED.clear();
		}
		TINTED.put(key, out);
		return out;
	}

	@Override
	public void rect(float x, float y, float w, float h, int argb) {
		int x0 = Math.round(x * grain);
		int y0 = Math.round(y * grain);
		int x1 = Math.round((x + w) * grain);
		int y1 = Math.round((y + h) * grain);
		if (x1 <= x0 || y1 <= y0 || (argb >>> 24) == 0) {
			return;
		}
		g.setColor(new Color(argb, true));
		g.fillRect(x0, y0, x1 - x0, y1 - y0);
		if ((argb >>> 24) >= 0xD0 && w >= 4 && h >= 4) {
			LayoutProbe.cover(x, y, w, h);
		}
	}

	private static final Map<Picture, BufferedImage> PICTURES = new WeakHashMap<>();

	@Override
	public void picture(Picture p, float x, float y, int u, int v, int w, int h) {
		BufferedImage src;
		synchronized (PICTURES) {
			src = PICTURES.computeIfAbsent(p, k -> {
				BufferedImage made = new BufferedImage(k.w, k.h, BufferedImage.TYPE_INT_ARGB);
				made.setRGB(0, 0, k.w, k.h, k.argb, 0, k.w);
				return made;
			});
		}
		int px = Math.round(x * grain);
		int py = Math.round(y * grain);
		g.drawImage(src, px, py, px + w * grain, py + h * grain, u, v, u + w, v + h, null);
	}

	BufferedImage image() {
		return image;
	}

	void save(Path file, int zoom) {
		try {
			Files.createDirectories(file.getParent());
			BufferedImage out = image;
			if (zoom > 1) {
				out = new BufferedImage(image.getWidth() * zoom, image.getHeight() * zoom, BufferedImage.TYPE_INT_ARGB);
				Graphics2D z = out.createGraphics();
				z.drawImage(image, 0, 0, out.getWidth(), out.getHeight(), null);
				z.dispose();
			}
			ImageIO.write(out, "png", file.toFile());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
