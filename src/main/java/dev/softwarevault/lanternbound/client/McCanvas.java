package dev.softwarevault.lanternbound.client;

import java.util.IdentityHashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Picture;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/**
 * Draws the game's pixels onto Minecraft's GUI. Every game pixel covers the same whole number of
 * real pixels, which keeps the art crisp, but a thing may start on any real pixel, so walking and
 * scrolling glide instead of jumping. The caller scales the pose so that one unit is one real pixel.
 */
final class McCanvas implements Canvas {
	/** A painted picture leaves video memory when it wasn't drawn for this many frames. */
	private static final int IDLE_FRAMES = 240;
	/** A page of sprites stays a good deal longer, because reading it again takes a moment. */
	private static final int IDLE_PAGE = 5400;

	private final Identifier[] pages;
	private final int[] pageW;
	private final int[] pageH;
	/** The frame each page was last drawn from, 0 for never or not any more. */
	private final int[] pageDrawn;
	private final Map<Picture, Painted> painted = new IdentityHashMap<>();
	private GuiGraphicsExtractor g;
	private int width;
	private int height;
	private int grain = 1;
	private int frame;
	private int names;

	private static final class Painted {
		final Identifier id;
		int drawn;

		Painted(Identifier id) {
			this.id = id;
		}
	}

	McCanvas(Atlas atlas) {
		int n = atlas.pageCount();
		pages = new Identifier[n];
		pageW = new int[n];
		pageH = new int[n];
		pageDrawn = new int[n];
		for (int i = 0; i < n; i++) {
			pages[i] = Identifier.fromNamespaceAndPath("lanternbound", "textures/atlas/" + atlas.pageFile(i));
			pageW[i] = atlas.pageWidth(i);
			pageH[i] = atlas.pageHeight(i);
		}
	}

	/** Points the canvas at this frame's graphics, its size in game pixels, and how many real pixels one of those is. */
	void begin(GuiGraphicsExtractor graphics, int w, int h, int k) {
		this.g = graphics;
		this.width = w;
		this.height = h;
		this.grain = k;
		frame++;
		if (frame % IDLE_FRAMES == 0) {
			// not now: something in this very frame may still be drawn from one of them
			int now = frame;
			LanternboundClient.nextTick(() -> forget(now - IDLE_FRAMES, now - IDLE_PAGE));
		}
	}

	/** Gives back the video memory of every picture and every page. They come back when they are drawn again. */
	void release() {
		forget(Integer.MAX_VALUE, Integer.MAX_VALUE);
	}

	private void forget(int before, int pagesBefore) {
		for (int i = 0; i < pages.length; i++) {
			if (pageDrawn[i] > 0 && pageDrawn[i] < pagesBefore) {
				pageDrawn[i] = 0;
				Minecraft.getInstance().getTextureManager().release(pages[i]);
			}
		}
		painted.values().removeIf(p -> {
			if (p.drawn >= before) {
				return false;
			}
			Minecraft.getInstance().getTextureManager().release(p.id);
			return true;
		});
	}

	@Override
	public int width() {
		return width;
	}

	@Override
	public int height() {
		return height;
	}

	@Override
	public int grain() {
		return grain;
	}

	private boolean outside(int px, int py, int w, int h) {
		return px + w <= 0 || py + h <= 0 || px >= width * grain || py >= height * grain;
	}

	@Override
	public void sprite(Sprite s, float x, float y, float scale, int argb) {
		if (s == null || (argb >>> 24) == 0) {
			return;
		}
		int px = Math.round(x * grain);
		int py = Math.round(y * grain);
		int k = Math.max(1, Math.round(scale * grain));
		int w = s.w() * k;
		int h = s.h() * k;
		if (outside(px, py, w, h)) {
			return;
		}
		int page = s.page();
		pageDrawn[page] = frame;
		g.blit(RenderPipelines.GUI_TEXTURED, pages[page], px, py, s.u(), s.v(), w, h, s.w(), s.h(), pageW[page], pageH[page], argb);
	}

	@Override
	public void rect(float x, float y, float w, float h, int argb) {
		if ((argb >>> 24) == 0 || w <= 0 || h <= 0) {
			return;
		}
		int x0 = Math.round(x * grain);
		int y0 = Math.round(y * grain);
		int x1 = Math.round((x + w) * grain);
		int y1 = Math.round((y + h) * grain);
		if (x1 <= x0 || y1 <= y0 || outside(x0, y0, x1 - x0, y1 - y0)) {
			return;
		}
		g.fill(x0, y0, x1, y1, argb);
	}

	@Override
	public void picture(Picture p, float x, float y, int u, int v, int w, int h) {
		int px = Math.round(x * grain);
		int py = Math.round(y * grain);
		if (w <= 0 || h <= 0 || outside(px, py, w * grain, h * grain)) {
			return;
		}
		Painted t = painted.computeIfAbsent(p, this::upload);
		t.drawn = frame;
		g.blit(RenderPipelines.GUI_TEXTURED, t.id, px, py, u, v, w * grain, h * grain, w, h, p.w, p.h, WHITE);
	}

	private Painted upload(Picture p) {
		NativeImage image = new NativeImage(NativeImage.Format.RGBA, p.w, p.h, false);
		for (int y = 0; y < p.h; y++) {
			for (int x = 0; x < p.w; x++) {
				image.setPixel(x, y, p.argb[y * p.w + x]);
			}
		}
		Identifier id = Identifier.fromNamespaceAndPath("lanternbound", "painted/" + names++);
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "Lanternbound " + id.getPath(), image));
		return new Painted(id);
	}
}
