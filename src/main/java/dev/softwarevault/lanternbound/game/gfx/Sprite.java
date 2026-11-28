package dev.softwarevault.lanternbound.game.gfx;

/**
 * A rectangle on one atlas page. {@code ox, oy} is the sprite's anchor (feet for
 * characters, top-left for UI), so world code can place sprites by their logical point.
 */
public record Sprite(String name, int page, int u, int v, int w, int h, int ox, int oy) {
}
