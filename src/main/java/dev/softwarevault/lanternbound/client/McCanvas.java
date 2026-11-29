package dev.softwarevault.lanternbound.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;

/**
 * Draws the game's virtual pixels onto Minecraft's GUI. The caller scales the pose so one
 * virtual pixel lands on a whole number of real pixels, which keeps the art crisp.
 */
final class McCanvas implements Canvas {
	private final Identifier[] pages;
	private final int[] pageW;
	private final int[] pageH;
	private GuiGraphicsExtractor g;
	private int width;
	private int height;

	McCanvas(Atlas atlas) {
		int n = atlas.pageCount();
		pages = new Identifier[n];
		pageW = new int[n];
		pageH = new int[n];
		for (int i = 0; i < n; i++) {
			pages[i] = Identifier.fromNamespaceAndPath("lanternbound", "textures/atlas/" + atlas.pageFile(i));
			pageW[i] = atlas.pageWidth(i);
			pageH[i] = atlas.pageHeight(i);
		}
	}

	/** Points the canvas at this frame's graphics and virtual size. */
	void begin(GuiGraphicsExtractor graphics, int w, int h) {
		this.g = graphics;
		this.width = w;
		this.height = h;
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
	public void sprite(Sprite s, float x, float y, int scale, int argb) {
		if (s == null || (argb >>> 24) == 0) {
			return;
		}
		int px = Math.round(x);
		int py = Math.round(y);
		int w = s.w() * scale;
		int h = s.h() * scale;
		if (px + w < 0 || py + h < 0 || px > width || py > height) {
			return;
		}
		g.blit(RenderPipelines.GUI_TEXTURED, pages[s.page()], px, py, s.u(), s.v(), w, h, s.w(), s.h(), pageW[s.page()], pageH[s.page()], argb);
	}

	@Override
	public void rect(float x, float y, float w, float h, int argb) {
		if ((argb >>> 24) == 0 || w <= 0 || h <= 0) {
			return;
		}
		int x0 = Math.round(x);
		int y0 = Math.round(y);
		int x1 = Math.round(x + w);
		int y1 = Math.round(y + h);
		if (x1 <= x0 || y1 <= y0) {
			return;
		}
		g.fill(x0, y0, x1, y1, argb);
	}
}
