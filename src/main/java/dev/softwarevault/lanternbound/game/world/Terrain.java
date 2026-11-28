package dev.softwarevault.lanternbound.game.world;

/**
 * Ground types. The character is what map files use. Priority decides which ground
 * draws its soft edge over its neighbour (higher spills onto lower).
 */
public enum Terrain {
	GRASS('.', "grass", 6, Kind.FLOOR, 4),
	FLOWERS(',', "grass", 6, Kind.FLOOR, 4),
	TALLGRASS(';', "grass", 6, Kind.FLOOR, 4),
	DIRT(':', "dirt", 4, Kind.FLOOR, 4),
	PATH('_', "path", 3, Kind.FLOOR, 4),
	COBBLE('=', "cobble", 5, Kind.FLOOR, 4),
	SAND('s', "sand", 2, Kind.FLOOR, 4),
	FARMLAND('f', "farmland", 3, Kind.FLOOR, 2),
	PLANKS('p', "planks", 9, Kind.FLOOR, 2),
	STONE('o', "stone", 4, Kind.FLOOR, 4),
	MOSS('m', "moss", 5, Kind.FLOOR, 4),
	MUD('u', "mud", 3, Kind.FLOOR, 3),
	SNOW('*', "snow", 7, Kind.FLOOR, 4),
	ICE('i', "ice", 1, Kind.FLOOR, 2),
	CRYSTAL('c', "crystal", 4, Kind.FLOOR, 3),
	BONE('b', "bone", 4, Kind.FLOOR, 3),
	ENDSTONE('e', "endstone", 4, Kind.FLOOR, 4),
	ASH('a', "ash", 4, Kind.FLOOR, 4),
	RIFT('r', "rift", 4, Kind.FLOOR, 4),
	CARPET('k', "carpet", 9, Kind.FLOOR, 1),
	WATER('~', "water", 0, Kind.WATER, 3),
	DEEP('w', "deep", 0, Kind.WATER, 3),
	LAVA('L', "lava", 0, Kind.WATER, 3),
	CLIFF('#', "cliff", 8, Kind.WALL, 2),
	ROCKWALL('W', "rockwall", 8, Kind.WALL, 2),
	HEDGE('H', "hedge", 8, Kind.WALL, 2),
	VOID(' ', "void", -1, Kind.VOID, 1);

	public enum Kind {
		FLOOR, WATER, WALL, VOID
	}

	public final char code;
	public final String sprite;
	public final int priority;
	public final Kind kind;
	public final int variants;

	Terrain(char code, String sprite, int priority, Kind kind, int variants) {
		this.code = code;
		this.sprite = sprite;
		this.priority = priority;
		this.kind = kind;
		this.variants = variants;
	}

	private static final Terrain[] BY_CODE = new Terrain[128];

	static {
		for (Terrain t : values()) {
			BY_CODE[t.code] = t;
		}
	}

	public static Terrain of(char c) {
		Terrain t = c < 128 ? BY_CODE[c] : null;
		return t == null ? GRASS : t;
	}

	public boolean walkable() {
		return kind == Kind.FLOOR;
	}

	/** Water and lava animate through a few frames. */
	public boolean animated() {
		return kind == Kind.WATER;
	}

	/** Terrains that share a look blend into each other without an edge. */
	public boolean blendsWith(Terrain other) {
		return sprite.equals(other.sprite);
	}

	public String footstep() {
		return switch (this) {
			case PLANKS, CARPET -> "step_wood";
			case STONE, COBBLE, CRYSTAL, BONE, ENDSTONE, ICE -> "step_stone";
			case SNOW -> "step_snow";
			case SAND, ASH -> "step_sand";
			default -> "step_grass";
		};
	}
}
