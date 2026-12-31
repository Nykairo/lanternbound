package dev.softwarevault.lanternbound.game.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.entity.Apparition;
import dev.softwarevault.lanternbound.game.entity.Boss;
import dev.softwarevault.lanternbound.game.entity.Enemy;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Fx;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Passer;
import dev.softwarevault.lanternbound.game.gfx.Atlas;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.util.Rng;

/**
 * A loaded map with everything standing on it. Owns collision, the depth-sorted draw
 * list, lighting and the camera. Exploration, patrols and boss fights all run on one.
 */
public final class Level {
	public static final int T = 16;

	public final Game game;
	public final MapData map;
	public final RegionDef region;
	public final int tw;
	public final int th;
	public final int pw;
	public final int ph;
	public final Camera camera = new Camera();
	public final Fx fx;
	public final Rng rng;
	public final List<Entity> entities = new ArrayList<>();
	public final List<PropInstance> props = new ArrayList<>();
	public Hero hero;
	public float time;
	public int hitstop;
	/** Seconds of everything going slowly, for a moment that deserves it. */
	public float slow;
	/** How much of it fits in the window. Known from the start, or the first moments would look at the wrong spot. */
	public int viewW;
	public int viewH;

	private final Terrain[] ground;
	private final boolean[] wallTile;
	private final List<int[]>[] solidsByTile;
	private final List<PropInstance> decals = new ArrayList<>();
	private final Ground groundPicture;
	private final Lighting lighting;
	private final Shade shade;
	/** Extra reach for the hero's light, from whatever walks with them (the sun, mostly). */
	public float extraLight;
	/** Seconds left of a boss putting the lights out; the darkness fades in and out around it. */
	public float blackout;
	private float blackoutShown;
	/** While the sun walks the Night Road, the sky isles above are dark too; this fades it in. */
	public boolean night;
	private float nightShown = -1;
	/** Festival weather in place of the region's own air (snow, falling leaves), or empty. */
	public String festAir = "";
	/** The sky that hangs here for now instead of the one from the map, or empty. */
	public String skyNow = "";
	/** How many isles have their light back; at night they can be seen from everywhere. */
	public int lanterns;
	/** A festival layer on top of the air (bats, confetti, fireworks), or empty. */
	public String festExtra = "";
	/** True while a postcard is being taken: markers and speech bubbles step out of the picture. */
	public boolean posing;
	/** Set while this place is still without its colours, and says where they have come back already. */
	public Wash wash;
	/** Props that stay grey whatever happens around them, by name. */
	public Set<String> held = Set.of();
	private boolean washing;
	/** What this place looks like before and after its lantern is lit, or null where nobody ever put one out. */
	private final Hush.Look look;
	private boolean hushed;
	/** While the hush is going: from where, and how far it has gone already. */
	private float liftX;
	private float liftY;
	private float lift = -1;
	private float liftPace;
	private static final float NIGHT_DARK = 0.66f;
	/** Something besides the hero that the camera should keep in view, and how much of its attention it gets. */
	private int glowColor;
	private float glowFor = 1;
	private float glowLeft;
	private float lookX;
	private float lookY;
	private float lookWant;
	private float lookShown;
	/** On the way from one place to look at to the next one: where it has got to, and how fast it is going. */
	private float lookNowX;
	private float lookNowY;
	private float lookGoX;
	private float lookGoY;
	private final List<Entity> pending = new ArrayList<>();
	private final List<Object> drawList = new ArrayList<>();
	private boolean firstTick = true;

	@SuppressWarnings("unchecked")
	public Level(Game game, MapData map, RegionDef region, long seed) {
		this.game = game;
		this.viewW = game.viewWidth();
		this.viewH = game.viewHeight();
		this.map = map;
		this.region = region;
		this.tw = map.width;
		this.th = map.height;
		this.pw = tw * T;
		this.ph = th * T;
		this.rng = new Rng(seed);
		this.ground = map.ground;
		this.wallTile = new boolean[tw * th];
		for (int i = 0; i < ground.length; i++) {
			wallTile[i] = !ground[i].walkable();
		}
		this.solidsByTile = new List[tw * th];
		Atlas atlas = game.atlas();
		this.look = Hush.of(map.id);
		for (MapData.Placed p : map.props) {
			addProp(atlas, Props.get(p.prop()), p.tx() * T + T / 2f, p.ty() * T + T - 1);
		}
		this.groundPicture = new Ground(map, props);
		this.lighting = new Lighting(atlas);
		this.shade = new Shade(map);
		this.fx = new Fx(game);
	}

	public PropInstance addProp(Atlas atlas, PropDef def, float ax, float ay) {
		float phase = rng.nextFloat() * 10f;
		String on = footing(ax, ay);
		PropInstance inst;
		if (look == null) {
			inst = new PropInstance(def, atlas, ax, ay, phase, on);
		} else {
			String before = look.before().get(def.name());
			String after = look.after().get(def.name());
			inst = new PropInstance(after == null ? def : Props.get(after), atlas, ax, ay, phase, on);
			if (before != null) {
				inst.before = new PropInstance(Props.get(before), atlas, ax, ay, phase, on);
			}
			hush(inst);
		}
		if (def.sway() || GREENS.contains(def.name())) {
			inst.tint = leaves(map.set);
		}
		if (def.flat()) {
			decals.add(inst);
		} else {
			props.add(inst);
		}
		if (def.solid()) {
			int[] rect = {Math.round(ax + def.sx()), Math.round(ay + def.sy() + 1), def.sw(), def.sh()};
			int x0 = Math.max(0, rect[0] / T);
			int y0 = Math.max(0, rect[1] / T);
			int x1 = Math.min(tw - 1, (rect[0] + rect[2] - 1) / T);
			int y1 = Math.min(th - 1, (rect[1] + rect[3] - 1) / T);
			for (int ty = y0; ty <= y1; ty++) {
				for (int tx = x0; tx <= x1; tx++) {
					int i = ty * tw + tx;
					if (solidsByTile[i] == null) {
						solidsByTile[i] = new ArrayList<>(2);
					}
					solidsByTile[i].add(rect);
				}
			}
		}
		return inst;
	}

	private static final Set<String> GREENS = Set.of("lily", "fern", "mushroom_s", "stump", "log");

	/** Green is a different green under a different sky: what grows takes on a little of the colour of the place. */
	private static int leaves(String set) {
		return switch (set) {
			case "lune" -> 0xFFA4C4E4;
			case "owl" -> 0xFFA8BCC4;
			case "table", "stair" -> 0xFFBCC4DC;
			case "dream" -> 0xFFC4A8F4;
			case "rift" -> 0xFFC0B8F0;
			case "swamp" -> 0xFFE4E6CC;
			case "worry" -> 0xFFC8C4D4;
			default -> Canvas.WHITE;
		};
	}

	/** What there is about the feet of a thing: grass grows up round it, snow lies on it, and on stone it stands bare. */
	private String footing(float x, float y) {
		return switch (terrainAt(x, y - 2)) {
			case SNOW, ICE -> ".snow";
			case GRASS, FLOWERS, TALLGRASS, MOSS, MUD, DIRT, PATH, SAND, FARMLAND -> "";
			default -> ".bare";
		};
	}

	// --- the hush ---------------------------------------------------------------------

	/** Puts the hush over the place, or leaves it as it is once its lantern burns. */
	public void hushed(boolean on) {
		hushed = on && look != null;
		lift = -1;
		props.forEach(this::hush);
		decals.forEach(this::hush);
	}

	public boolean hushed() {
		return hushed;
	}

	public boolean lifting() {
		return lift >= 0;
	}

	/** The lantern burns: from here the hush goes, all the way to the last corner. */
	public void lift(float x, float y) {
		liftX = x;
		liftY = y;
		lift = 50;
		liftPace = 90;
	}

	private void hush(PropInstance p) {
		boolean yet = hushed && (lift < 0 || Math.hypot(p.x - liftX, (p.y - liftY) / 0.78f) > lift);
		p.notYet = yet && p.before != null;
		if (look != null && look.pale().contains(p.def.name())) {
			p.pale(yet);
		}
	}

	private void tickHush(float dt) {
		if (!hushed || lift < 0) {
			return;
		}
		liftPace *= 1 + 1.1f * dt;
		lift += liftPace * dt;
		if (lift > Math.hypot(pw, ph) / 0.78f) {
			hushed(false);
			return;
		}
		props.forEach(this::hush);
		decals.forEach(this::hush);
	}

	/** Removes a prop (and its collision), used when chests open or scenery changes. */
	public void removeProp(PropInstance inst) {
		props.remove(inst);
		decals.remove(inst);
		groundPicture.forget(inst);
		if (inst.def.solid()) {
			for (List<int[]> list : solidsByTile) {
				if (list != null) {
					list.removeIf(r -> r[0] == Math.round(inst.x + inst.def.sx()) && r[1] == Math.round(inst.y + inst.def.sy() + 1));
				}
			}
		}
	}

	public PropInstance propNear(String name, float x, float y, float range) {
		PropInstance best = null;
		float bestD = range;
		for (PropInstance p : props) {
			if (p.def.name().equals(name)) {
				float d = (float) Math.hypot(p.x - x, p.y - y);
				if (d < bestD) {
					bestD = d;
					best = p;
				}
			}
		}
		return best;
	}

	public void add(Entity e) {
		pending.add(e);
		visited |= e instanceof Apparition;
	}

	/** A great foe stands in a scene here, or did a moment ago. */
	private boolean visited;

	/** Whether the player asked for a calm screen: nothing shakes, nothing flickers, flashes are soft. */
	public boolean calm() {
		return game.settings().calm;
	}

	/** The quick on and off of a warning, {@code rate} times a second; on a calm screen it just stays on. */
	public boolean blink(float t, float rate) {
		return calm() || ((int) (t * rate) & 1) == 0;
	}

	/** A flash over something, turned well down on a calm screen. */
	public int soften(int argb) {
		return calm() ? (argb >>> 24) * 2 / 5 << 24 | argb & 0xFFFFFF : argb;
	}

	public Terrain terrainAt(float px, float py) {
		return map.at((int) Math.floor(px / T), (int) Math.floor(py / T));
	}

	// --- collision ----------------------------------------------------------------

	/** True if a circle of radius r at (x, y) overlaps walls, water or solid props. */
	public boolean blocked(float x, float y, float r, boolean flying) {
		if (x - r < 0 || y - r < 0 || x + r > pw || y + r > ph) {
			return true;
		}
		if (inkLeft > 0 && inkNear(x, y, r)) {
			return true;
		}
		int x0 = (int) ((x - r) / T);
		int y0 = (int) ((y - r) / T);
		int x1 = (int) ((x + r) / T);
		int y1 = (int) ((y + r) / T);
		for (int ty = y0; ty <= y1; ty++) {
			for (int tx = x0; tx <= x1; tx++) {
				if (tx < 0 || ty < 0 || tx >= tw || ty >= th) {
					return true;
				}
				int i = ty * tw + tx;
				Terrain t = ground[i];
				boolean wall = flying ? (t.kind == Terrain.Kind.WALL || t.kind == Terrain.Kind.VOID && !flyOverVoid()) : wallTile[i];
				if (wall && circleRect(x, y, r, tx * T, ty * T, T, T)) {
					return true;
				}
				if (!flying && solidsByTile[i] != null) {
					for (int[] rect : solidsByTile[i]) {
						if (circleRect(x, y, r, rect[0], rect[1], rect[2], rect[3])) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	private boolean flyOverVoid() {
		return false;
	}

	// --- ink: walls a boss draws, which dry hard and fade again ---------------------

	private float[] ink;
	private int inkLeft;

	/** Makes a tile a wall for the next few seconds. */
	public void ink(int tx, int ty, float seconds) {
		if (tx < 0 || ty < 0 || tx >= tw || ty >= th) {
			return;
		}
		if (ink == null) {
			ink = new float[tw * th];
		}
		int i = ty * tw + tx;
		if (ink[i] <= 0) {
			inkLeft++;
		}
		ink[i] = Math.max(ink[i], seconds);
	}

	public boolean inkedTile(int tx, int ty) {
		return inkLeft > 0 && tx >= 0 && ty >= 0 && tx < tw && ty < th && ink[ty * tw + tx] > 0;
	}

	public boolean inked(float px, float py) {
		return inkedTile((int) Math.floor(px / T), (int) Math.floor(py / T));
	}

	private boolean inkNear(float x, float y, float r) {
		int x0 = (int) ((x - r) / T);
		int y0 = (int) ((y - r) / T);
		int x1 = (int) ((x + r) / T);
		int y1 = (int) ((y + r) / T);
		for (int ty = y0; ty <= y1; ty++) {
			for (int tx = x0; tx <= x1; tx++) {
				if (inkedTile(tx, ty) && circleRect(x, y, r, tx * T, ty * T, T, T)) {
					return true;
				}
			}
		}
		return false;
	}

	private void tickInk(float dt) {
		if (inkLeft <= 0) {
			return;
		}
		for (int i = 0; i < ink.length; i++) {
			if (ink[i] > 0) {
				ink[i] -= dt;
				if (ink[i] <= 0) {
					inkLeft--;
				}
			}
		}
	}

	private static boolean circleRect(float cx, float cy, float r, float rx, float ry, float rw, float rh) {
		float nx = Math.max(rx, Math.min(cx, rx + rw));
		float ny = Math.max(ry, Math.min(cy, ry + rh));
		float dx = cx - nx;
		float dy = cy - ny;
		return dx * dx + dy * dy < r * r;
	}

	/**
	 * Moves an entity, sliding along whatever it bumps into. Returns false if it hit
	 * something on either axis.
	 */
	public boolean move(Entity e, float dx, float dy, boolean flying) {
		boolean free = true;
		// split big steps so fast things (rolls, charges) can't tunnel through thin walls
		int steps = (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / 4f);
		steps = Math.max(1, steps);
		float sx = dx / steps;
		float sy = dy / steps;
		for (int i = 0; i < steps; i++) {
			if (sx != 0) {
				if (!blocked(e.x + sx, e.y, e.radius, flying) && !bumpsSolidEntity(e, e.x + sx, e.y)) {
					e.x += sx;
				} else {
					free = false;
					sx = 0;
				}
			}
			if (sy != 0) {
				if (!blocked(e.x, e.y + sy, e.radius, flying) && !bumpsSolidEntity(e, e.x, e.y + sy)) {
					e.y += sy;
				} else {
					free = false;
					sy = 0;
				}
			}
		}
		return free;
	}

	private boolean bumpsSolidEntity(Entity mover, float nx, float ny) {
		if (!(mover instanceof Hero)) {
			return false;
		}
		for (Entity o : entities) {
			if (o != mover && o.solid && !o.removed) {
				float rr = o.radius + mover.radius;
				float dx = o.x - nx;
				float dy = o.y - ny;
				if (dx * dx + dy * dy < rr * rr) {
					// allow moving away from something we already overlap
					float cdx = o.x - mover.x;
					float cdy = o.y - mover.y;
					return dx * dx + dy * dy < cdx * cdx + cdy * cdy;
				}
			}
		}
		return false;
	}

	/** Finds a walkable spot near the wanted one, spiralling outward. */
	public float[] nearestFree(float x, float y, float r) {
		if (!blocked(x, y, r, false)) {
			return new float[] {x, y};
		}
		for (int ring = 1; ring < 40; ring++) {
			for (int i = 0; i < ring * 8; i++) {
				double a = Math.PI * 2 * i / (ring * 8);
				float nx = x + (float) Math.cos(a) * ring * 6;
				float ny = y + (float) Math.sin(a) * ring * 6;
				if (!blocked(nx, ny, r, false)) {
					return new float[] {nx, ny};
				}
			}
		}
		return new float[] {x, y};
	}

	/**
	 * The nearest spot outside a box of tiles that can be walked to from (x, y), and isn't on the way out of the
	 * isle either; where it was if there is none.
	 */
	public float[] outside(float x, float y, float r, int x0, int y0, int x1, int y1, List<MapData.Thing> ways) {
		boolean[] seen = new boolean[tw * th];
		for (MapData.Thing w : ways) {
			for (int ty = Math.max(0, w.y() - 1); ty <= Math.min(th - 1, w.y2() + 1); ty++) {
				for (int tx = Math.max(0, w.x() - 1); tx <= Math.min(tw - 1, w.x2() + 1); tx++) {
					seen[ty * tw + tx] = true;
				}
			}
		}
		int from = Mth.clamp((int) (y / T), 0, th - 1) * tw + Mth.clamp((int) (x / T), 0, tw - 1);
		seen[from] = true;
		pathQueue.clear();
		pathQueue.add(from);
		while (!pathQueue.isEmpty()) {
			int c = pathQueue.poll();
			int cx = c % tw;
			int cy = c / tw;
			if (cx < x0 || cx > x1 || cy < y0 || cy > y1) {
				return new float[] {cx * T + T / 2f, cy * T + T / 2f};
			}
			for (int k = 0; k < 4; k++) {
				int nx = cx + (k == 0 ? 1 : k == 1 ? -1 : 0);
				int ny = cy + (k == 2 ? 1 : k == 3 ? -1 : 0);
				if (nx >= 0 && ny >= 0 && nx < tw && ny < th && !seen[ny * tw + nx] && openTile(nx, ny, r)) {
					seen[ny * tw + nx] = true;
					pathQueue.add(ny * tw + nx);
				}
			}
		}
		return new float[] {x, y};
	}

	/**
	 * Where somebody who ought to be at (x, y) can stand and walk away from: right there if that works, else the
	 * nearest spot that can be reached from the map's own entrances. Maps change between versions, and things get
	 * put up where somebody saved their game, so a remembered place can't be trusted.
	 */
	public float[] openSpot(float x, float y, float r) {
		boolean[] seen = new boolean[tw * th];
		pathQueue.clear();
		for (int[] s : map.spawns.values()) {
			int i = s[1] * tw + s[0];
			if (s[0] >= 0 && s[1] >= 0 && s[0] < tw && s[1] < th && !seen[i] && openTile(s[0], s[1], r)) {
				seen[i] = true;
				pathQueue.add(i);
			}
		}
		while (!pathQueue.isEmpty()) {
			int c = pathQueue.poll();
			for (int k = 0; k < 4; k++) {
				int nx = c % tw + (k == 0 ? 1 : k == 1 ? -1 : 0);
				int ny = c / tw + (k == 2 ? 1 : k == 3 ? -1 : 0);
				if (nx >= 0 && ny >= 0 && nx < tw && ny < th && !seen[ny * tw + nx] && openTile(nx, ny, r)) {
					seen[ny * tw + nx] = true;
					pathQueue.add(ny * tw + nx);
				}
			}
		}
		boolean stands = !blocked(x, y, r, false);
		float[] best = null;
		float bestD = Float.MAX_VALUE;
		for (int i = 0; i < seen.length; i++) {
			if (!seen[i]) {
				continue;
			}
			float cx = i % tw * T + T / 2f;
			float cy = i / tw * T + T / 2f;
			float d = (cx - x) * (cx - x) + (cy - y) * (cy - y);
			if (stands && d < T * T * 4 && clearPath(x, y, cx, cy, r)) {
				return new float[] {x, y};
			}
			if (d < bestD) {
				bestD = d;
				best = new float[] {cx, cy};
			}
		}
		return best != null ? best : nearestFree(x, y, r);
	}

	private boolean openTile(int tx, int ty, float r) {
		return !blocked(tx * T + T / 2f, ty * T + T / 2f, r, false);
	}

	/** A free spot at (x, y) for whoever keeps the hero company, but never on the far side of a wall. */
	public float[] beside(Entity who, float x, float y, float r) {
		float[] p = nearestFree(x, y, r);
		return clearPath(who.x, who.y, p[0], p[1], r) ? p : new float[] {who.x, who.y};
	}

	/** Straight-line visibility check over walls only, for ranged foes. */
	public boolean lineOfSight(float x0, float y0, float x1, float y1) {
		float d = (float) Math.hypot(x1 - x0, y1 - y0);
		int n = (int) (d / 6) + 1;
		for (int i = 1; i < n; i++) {
			float t = i / (float) n;
			Terrain tr = terrainAt(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t);
			if (tr.kind == Terrain.Kind.WALL) {
				return false;
			}
		}
		return true;
	}

	/** Could something of radius r walk straight from one point to the other? */
	public boolean clearPath(float x0, float y0, float x1, float y1, float r) {
		float d = (float) Math.hypot(x1 - x0, y1 - y0);
		int n = (int) (d / 4) + 1;
		for (int i = 1; i <= n; i++) {
			float t = i / (float) n;
			if (blocked(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, r, false)) {
				return false;
			}
		}
		return true;
	}

	private int[] pathDist;
	private final java.util.ArrayDeque<Integer> pathQueue = new java.util.ArrayDeque<>();

	/**
	 * Which way to walk from (fx, fy) to get to (tx, ty) around walls, lava and big props,
	 * as an unnormalised {dx, dy}. Straight at it when the way is clear. Used by the co-op
	 * partner so it doesn't get stuck behind a rock.
	 */
	public float[] wayTo(float fx, float fy, float tx, float ty, float r) {
		if (clearPath(fx, fy, tx, ty, r)) {
			return new float[] {tx - fx, ty - fy};
		}
		int sx = Math.max(0, Math.min(tw - 1, (int) (fx / T)));
		int sy = Math.max(0, Math.min(th - 1, (int) (fy / T)));
		int gx = Math.max(0, Math.min(tw - 1, (int) (tx / T)));
		int gy = Math.max(0, Math.min(th - 1, (int) (ty / T)));
		if (pathDist == null || pathDist.length != tw * th) {
			pathDist = new int[tw * th];
		}
		java.util.Arrays.fill(pathDist, -1);
		pathQueue.clear();
		int goal = gy * tw + gx;
		pathDist[goal] = 0;
		pathQueue.add(goal);
		int start = sy * tw + sx;
		int[] dx = {1, -1, 0, 0};
		int[] dy = {0, 0, 1, -1};
		while (!pathQueue.isEmpty() && pathDist[start] < 0) {
			int c = pathQueue.poll();
			int cx = c % tw;
			int cy = c / tw;
			for (int k = 0; k < 4; k++) {
				int nx = cx + dx[k];
				int ny = cy + dy[k];
				if (nx < 0 || ny < 0 || nx >= tw || ny >= th) {
					continue;
				}
				int n = ny * tw + nx;
				if (pathDist[n] >= 0) {
					continue;
				}
				if (n != start && blocked(nx * T + T / 2f, ny * T + T / 2f, Math.min(r, 6), false)) {
					continue;
				}
				pathDist[n] = pathDist[c] + 1;
				pathQueue.add(n);
			}
		}
		if (pathDist[start] < 0) {
			float[] out = squeezeOut(fx, fy, r);
			return out != null ? out : new float[] {tx - fx, ty - fy};
		}
		int best = -1;
		int bestD = pathDist[start];
		for (int k = 0; k < 4; k++) {
			int nx = sx + dx[k];
			int ny = sy + dy[k];
			if (nx < 0 || ny < 0 || nx >= tw || ny >= th) {
				continue;
			}
			int n = ny * tw + nx;
			if (pathDist[n] >= 0 && pathDist[n] < bestD) {
				bestD = pathDist[n];
				best = n;
			}
		}
		if (best < 0) {
			return new float[] {tx - fx, ty - fy};
		}
		return new float[] {(best % tw) * T + T / 2f - fx, (best / tw) * T + T / 2f - fy};
	}

	/** About how far it is to walk from one place to another, in pixels, around whatever is in the way. */
	public float walk(float fx, float fy, float tx, float ty, float r) {
		float straight = (float) Math.hypot(tx - fx, ty - fy);
		if (clearPath(fx, fy, tx, ty, r)) {
			return straight;
		}
		wayTo(fx, fy, tx, ty, r);
		int start = Math.max(0, Math.min(th - 1, (int) (fy / T))) * tw + Math.max(0, Math.min(tw - 1, (int) (fx / T)));
		// steps are counted from tile to tile; whoever walks it cuts the corners
		return pathDist[start] < 0 ? straight * 1.5f : Math.max(straight, pathDist[start] * T * 0.86f);
	}

	/**
	 * The way out of a nook that whole tiles are too coarse to see: feels around in steps of two pixels until it
	 * reaches ground the search from the goal has been to. Null if there is none nearby.
	 */
	private float[] squeezeOut(float fx, float fy, float r) {
		int reach = 28;
		int side = reach * 2 + 1;
		float step = 2;
		int[] from = new int[side * side];
		java.util.Arrays.fill(from, -1);
		java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<>();
		int start = reach * side + reach;
		from[start] = start;
		todo.add(start);
		while (!todo.isEmpty()) {
			int c = todo.poll();
			int cx = c % side;
			int cy = c / side;
			float px = fx + (cx - reach) * step;
			float py = fy + (cy - reach) * step;
			int tile = (int) (py / T) * tw + (int) (px / T);
			if (tile >= 0 && tile < pathDist.length && pathDist[tile] >= 0) {
				// as far along that way as can be walked in one go
				int at = c;
				while (from[at] != start && !clearPath(fx, fy, fx + (at % side - reach) * step, fy + (at / side - reach) * step, r)) {
					at = from[at];
				}
				return new float[] {(at % side - reach) * step, (at / side - reach) * step};
			}
			for (int k = 0; k < 4; k++) {
				int nx = cx + (k == 0 ? 1 : k == 1 ? -1 : 0);
				int ny = cy + (k == 2 ? 1 : k == 3 ? -1 : 0);
				int n = ny * side + nx;
				if (nx < 0 || ny < 0 || nx >= side || ny >= side || from[n] >= 0
						|| blocked(fx + (nx - reach) * step, fy + (ny - reach) * step, r, false)) {
					continue;
				}
				from[n] = c;
				todo.add(n);
			}
		}
		return null;
	}

	// --- queries ------------------------------------------------------------------

	public List<Enemy> enemies() {
		List<Enemy> out = new ArrayList<>();
		for (Entity e : entities) {
			if (e instanceof Enemy en && !en.removed && !en.dead()) {
				out.add(en);
			}
		}
		return out;
	}

	/** How many are left that have to be dealt with. */
	public int livingEnemies() {
		int n = 0;
		for (Entity e : entities) {
			if (e instanceof Enemy en && !en.removed && !en.dead() && !en.guest) {
				n++;
			}
		}
		for (Entity e : pending) {
			if (e instanceof Enemy en && !en.guest) {
				n++;
			}
		}
		return n;
	}

	/** The great foe that is standing in this scene, or null. */
	public Apparition apparition(String boss) {
		for (List<Entity> list : List.of(entities, pending)) {
			for (Entity e : list) {
				if (e instanceof Apparition a && a.id().equals(boss) && !a.removed) {
					return a;
				}
			}
		}
		return null;
	}

	/** Whether somebody is here as the great foe they also are, and so not as themselves. */
	public boolean standsIn(String npc) {
		if (!visited) {
			return false;
		}
		for (Entity e : entities) {
			if (e instanceof Apparition a && a.is(npc)) {
				return true;
			}
		}
		return false;
	}

	/** Where every one of these stands. */
	public List<float[]> where(String prop) {
		List<float[]> out = new ArrayList<>();
		for (PropInstance p : props) {
			if (p.def.name().equals(prop)) {
				out.add(new float[] {p.x, p.y});
			}
		}
		return out;
	}

	/** A great foe that has always stood here as part of the place gets up, or sits down again. */
	public void rouse(String boss, boolean up) {
		for (PropInstance p : props) {
			if (p.def.name().startsWith(boss + "_")) {
				p.away = up;
			}
		}
	}

	/** The scene is over, and whatever was only there for the scene goes. */
	public void clearApparitions() {
		if (!visited) {
			return;
		}
		visited = !pending.isEmpty();
		for (Entity e : entities) {
			if (e instanceof Apparition a) {
				a.leave(this, "smoke");
			}
		}
	}

	public Npc npc(String id) {
		// someone actually standing here wins over a hidden copy kept for later in the story
		for (Entity e : entities) {
			if (e instanceof Npc n && n.def.id().equals(id) && !n.hidden) {
				return n;
			}
		}
		for (Entity e : entities) {
			if (e instanceof Npc n && n.def.id().equals(id)) {
				return n;
			}
		}
		for (Entity e : pending) {
			if (e instanceof Npc n && n.def.id().equals(id)) {
				return n;
			}
		}
		return null;
	}

	// --- simulation ---------------------------------------------------------------

	public void tick(float dt) {
		if (!pending.isEmpty()) {
			entities.addAll(pending);
			pending.clear();
		}
		if (slow > 0) {
			slow -= dt;
			dt *= 0.35f;
		}
		time += dt;
		camera.steady = !game.settings().screenShake || calm();
		tickInk(dt);
		blackout = Math.max(0, blackout - dt);
		blackoutShown += ((blackout > 0 ? 1 : 0) - blackoutShown) * Math.min(1, dt * 4);
		if (nightShown < 0) {
			// a map loaded at night starts dark rather than fading in
			nightShown = night ? 1 : 0;
		}
		nightShown += ((night ? 1 : 0) - nightShown) * Math.min(1, dt * 1.2f);
		for (Entity e : entities) {
			e.savePrevious();
		}
		camera.prevX = camera.x;
		camera.prevY = camera.y;
		if (hitstop > 0) {
			hitstop--;
			fx.tick(this, dt);
			return;
		}
		for (int i = 0; i < entities.size(); i++) {
			Entity e = entities.get(i);
			if (!e.removed) {
				e.tick(this, dt);
			}
		}
		entities.removeIf(e -> e.removed);
		if (!pending.isEmpty()) {
			entities.addAll(pending);
			pending.clear();
		}
		for (PropInstance p : props) {
			p.tick(this, dt);
		}
		tickWash(dt);
		tickHush(dt);
		glowLeft = Math.max(0, glowLeft - dt);
		fx.tick(this, dt);
		if (hero != null) {
			if (firstTick) {
				lookShown = lookWant;
			}
			pan(firstTick || lookShown < 0.02f, dt);
			lookShown += (lookWant - lookShown) * Math.min(1, dt * 2.6f);
			float toX = hero.x + (lookNowX - hero.x) * lookShown;
			float toY = hero.y - 8 + (lookNowY - hero.y + 8) * lookShown;
			if (firstTick) {
				camera.snap(toX, toY, viewW, viewH, pw, ph);
				firstTick = false;
			} else {
				camera.follow(toX, toY, viewW, viewH, pw, ph, dt);
			}
		}
	}

	/** How long a look takes to get to the next place, more or less, however far away that is. */
	private static final float PAN = 0.25f;

	/** Moves the look on to where it ought to be: off slowly, then quickly, and slowly again at the end. */
	private void pan(boolean atOnce, float dt) {
		if (atOnce) {
			lookNowX = lookX;
			lookNowY = lookY;
			lookGoX = lookGoY = 0;
			return;
		}
		float w = 2 / PAN;
		float k = w * dt;
		float ease = 1 / (1 + k + 0.48f * k * k + 0.235f * k * k * k);
		float dx = lookNowX - lookX;
		float dy = lookNowY - lookY;
		float gx = (lookGoX + w * dx) * dt;
		float gy = (lookGoY + w * dy) * dt;
		lookGoX = (lookGoX - w * gx) * ease;
		lookGoY = (lookGoY - w * gy) * ease;
		lookNowX = lookX + (dx + gx) * ease;
		lookNowY = lookY + (dy + gy) * ease;
	}

	private void tickWash(float dt) {
		if (wash != null) {
			wash.tick(dt);
			if (wash.over()) {
				wash = null;
			}
		}
		boolean now = wash != null || !held.isEmpty();
		if (now || washing) {
			for (PropInstance p : props) {
				p.washed(this);
			}
			for (PropInstance p : decals) {
				p.washed(this);
			}
		}
		washing = now;
	}

	/**
	 * Eases a thing toward half clear while it stands in front of the hero, and back when it doesn't.
	 * @param was   how clear it is now, 0 to 1
	 * @param foot  where it touches the ground; the rest is the picture's place in the world
	 */
	public float veil(float was, float foot, float left, float top, float w, float h, float dt) {
		boolean over = hero != null && hero.y < foot && hero.x > left + 4 && hero.x < left + w - 4 && hero.y - 6 > top + 4 && hero.y - 18 < top + h;
		if (!over && was < 0.02f) {
			return 0;
		}
		return was + ((over ? 1 : 0) - was) * Math.min(1, dt * 9);
	}

	/** Lets a great light flare up over everything and fade again. */
	public void glow(int color, float seconds) {
		glowColor = color;
		glowFor = Math.max(0.1f, seconds);
		glowLeft = glowFor;
	}

	/** Leans the camera toward a place, from 0 (only the hero counts) to 1 (only the place does). */
	public void lookAt(float x, float y, float much) {
		lookX = x;
		lookY = y;
		lookWant = much;
	}

	/** Lets the camera go this far up past the top of the map. */
	public void roomAbove(int px) {
		camera.above = px;
		groundPicture.beyond = Math.max(groundPicture.beyond, px);
	}

	/** Somebody may be talking down at the edge of this map, and the words take up room as well. */
	public void roomForWords() {
		groundPicture.beyond = Math.max(groundPicture.beyond, WORDS);
	}

	/** @param much 0 while nobody is talking, 1 while somebody is */
	public void talking(float much) {
		camera.below = WORDS * much;
	}

	private static final int WORDS = 64;

	/** Puts the camera right where it wants to be, without a way there. */
	public void snapCamera() {
		firstTick = true;
		if (hero != null) {
			camera.snap(hero.x + (lookX - hero.x) * lookWant, hero.y - 8 + (lookY - hero.y + 8) * lookWant, viewW, viewH, pw, ph);
		}
	}

	// --- drawing ------------------------------------------------------------------

	private static final Comparator<Object> BY_Y = (a, b) -> Float.compare(sortY(a), sortY(b));

	private static float sortY(Object o) {
		return o instanceof Entity e ? e.sortY() : ((PropInstance) o).y;
	}

	public void render(Canvas g, float alpha) {
		LayoutProbe.world = true;
		try {
			renderLevel(g, alpha);
		} finally {
			LayoutProbe.world = false;
		}
	}

	private void renderLevel(Canvas g, float alpha) {
		viewW = g.width();
		viewH = g.height();
		float cx = g.snap(camera.viewX(alpha));
		float cy = g.snap(camera.viewY(alpha));

		if (groundPicture.skyShows) {
			String sky = skyNow.isEmpty() ? map.sky : skyNow;
			boolean dark = nightShown > 0.5f && (sky.equals("day") || sky.equals("dusk"));
			Sky.draw(g, game.atlas(), wash != null && !wash.flooding() ? "mist" : dark ? "night" : sky, time, cx, cy, lanterns, pw / 2f + T / 2f);
		}
		groundPicture.draw(g, cx, cy, time, wash);

		int left = (int) cx - 48;
		int right = (int) cx + viewW + 48;
		int top = (int) cy - 16;
		int bottom = (int) cy + viewH + 96;

		for (PropInstance d : decals) {
			if (d.seen(cx, cy, viewW, viewH)) {
				d.render(g, d.x - cx, d.y - cy, time);
			}
		}
		boolean awake = !hushed && wash == null;
		if (awake) {
			shade.under(g, time, cx, cy);
		}
		for (Entity e : entities) {
			e.renderFloor(g, this, cx, cy, alpha);
		}
		for (Entity e : entities) {
			float ex = e.lerpX(alpha);
			float ey = e.lerpY(alpha);
			if (ex > left && ex < right && ey > top && ey < bottom) {
				e.renderGround(g, this, g.snap(ex - cx), g.snap(ey - cy));
			}
		}

		drawList.clear();
		for (PropInstance p : props) {
			if (p.seen(cx, cy, viewW, viewH)) {
				p.renderShadow(g, game.atlas(), p.x - cx, p.y - cy);
				drawList.add(p);
			}
		}
		for (Entity e : entities) {
			float ex = e.lerpX(alpha);
			float ey = e.lerpY(alpha);
			if (ex > left && ex < right && ey > top && ey < bottom) {
				drawList.add(e);
			}
		}
		drawList.sort(BY_Y);
		for (Object o : drawList) {
			if (o instanceof PropInstance p) {
				p.render(g, p.x - cx, p.y - cy, time);
			} else {
				Entity e = (Entity) o;
				e.render(g, this, g.snap(e.lerpX(alpha) - cx), g.snap(e.lerpY(alpha) - cy));
			}
		}
		fx.render(g, this, cx, cy, alpha);
		if (awake && nightShown < 0.4f) {
			shade.over(g, time, cx, cy);
		}

		float dark = Math.max(Math.max(map.dark, NIGHT_DARK * Math.max(0, nightShown)), 0.82f * blackoutShown);
		if (hushed) {
			// thickest far away, and never right around whoever carries the light
			float still = lift < 0 ? 1 : Math.max(0, 1 - lift / 620);
			lighting.begin(look.grey() * Math.min(1, still * 2.4f), look.colour());
			if (look.colour() != Hush.GREY && lift < 0) {
				lighting.heroLight(-9999, 0, 0); // the light of the evening is on everybody
			} else if (lift >= 0) {
				lighting.heroLight(liftX - cx, liftY - cy - 8, Math.min(lift, 620));
			} else if (hero != null) {
				lighting.heroLight(hero.lerpX(alpha) - cx, hero.lerpY(alpha) - cy - 10, 50);
			}
			lighting.draw(g);
			dark += look.dark() * still;
		}
		// lamps flicker like flames do; on a calm screen they only breathe
		float glowTime = calm() ? time * 0.12f : time;
		if (dark > 0.01f) {
			lighting.begin(dark, tint());
			if (hero != null) {
				lighting.heroLight(hero.lerpX(alpha) - cx, hero.lerpY(alpha) - cy - 10, hero.lanternRadius() + extraLight);
			}
			lighting.draw(g);
			for (PropInstance q : props) {
				PropInstance p = q.shown();
				if (p.def.light() > 0 && !p.grey && p.x > left - 60 && p.x < right + 60) {
					lighting.glow(g, p.x - cx, p.y - cy - 12, p.def.light(), p.def.lightColor(), glowTime, p.phase);
				}
			}
			for (Entity e : entities) {
				int glow = e instanceof Enemy en ? en.def.glow() : 0;
				if (glow != 0) {
					lighting.glow(g, e.lerpX(alpha) - cx, e.lerpY(alpha) - cy - 6, 30, glow, glowTime, 0);
				} else if (e instanceof Npc n && n.glowRadius > 0 && !n.hidden) {
					lighting.glow(g, e.lerpX(alpha) - cx, e.lerpY(alpha) - cy - 10, n.glowRadius, n.glowColor, glowTime, 1.7f);
				}
			}
		}
		if (dark > 0.05f) {
			// whoever the fight is about is never only half seen, except when the lights are out on purpose
			for (Entity e : entities) {
				if (e instanceof Npc n && !n.hidden) {
					n.renderAglow(g, this, g.snap(e.lerpX(alpha) - cx), g.snap(e.lerpY(alpha) - cy), Math.min(0.5f, dark * 0.7f) * (1 - blackoutShown));
				} else if (e instanceof Passer p) {
					p.renderAglow(g, this, g.snap(e.lerpX(alpha) - cx), g.snap(e.lerpY(alpha) - cy), Math.min(0.4f, dark * 0.55f) * (1 - blackoutShown));
				}
				if (e instanceof Boss b) {
					b.renderAglow(g, this, g.snap(e.lerpX(alpha) - cx), g.snap(e.lerpY(alpha) - cy), dark * 0.8f * (1 - blackoutShown));
					if (hero != null && hero.y > b.y && Math.abs(hero.x - b.x) < 80) {
						// the hero stands in front of it, and in the middle of their own light
						hero.render(g, this, g.snap(hero.lerpX(alpha) - cx), g.snap(hero.lerpY(alpha) - cy));
					}
				}
			}
		}
		if (awake && blackoutShown < 0.1f) {
			shade.beams(g, game.atlas(), time, cx, cy);
		}
		fx.renderLit(g, this, cx, cy, alpha);
		if (glowLeft > 0) {
			// a great light that has just come on, going back to what it always is
			float t = glowLeft / glowFor;
			g.rect(0, 0, g.width(), g.height(), Mth.withAlpha(glowColor, t * t * (calm() ? 0.14f : 0.5f)));
		}
		for (Entity e : entities) {
			e.renderLit(g, this, cx, cy, alpha);
		}
		String air = !festAir.isEmpty() ? festAir : region == null ? "none" : wash != null || hushed && lift < 0 && look.colour() == Hush.GREY ? "motes" : skyNow.equals("held") ? "held" : region.ambience();
		Ambience.draw(g, game.atlas(), air, time, cx, cy, dark);
		if (!festExtra.isEmpty() && (!festExtra.equals("fireworks") || nightShown > 0.5f || dark > 0.2f)) {
			Ambience.draw(g, game.atlas(), calm() && festExtra.equals("fireworks") ? "calm_fireworks" : festExtra, time, cx, cy, dark);
		}
	}

	private int tint() {
		return switch (map.set) {
			case "cinder" -> 0xFF2A0C10;
			case "void" -> 0xFF0C0818;
			case "crystal" -> 0xFF081428;
			case "crypt" -> 0xFF0E0C14;
			case "swamp", "lune" -> 0xFF0A1420;
			case "still" -> 0xFF141218;
			default -> 0xFF0B0816;
		};
	}

	/** World pixel to screen pixel, for UI that points at things. */
	public float screenX(float wx, float alpha) {
		return wx - camera.viewX(alpha);
	}

	/** The plates that lay over the picture when it was last drawn: left, top, width and height of each. */
	private final float[][] covered = new float[8][4];
	private int covers;

	/** Something of the heads-up display lies here, so nobody should hang a speech bubble under it. */
	public void cover(float x, float y, float w, float h) {
		if (covers < covered.length) {
			float[] p = covered[covers++];
			p[0] = x;
			p[1] = y;
			p[2] = w;
			p[3] = h;
		}
	}

	/** Forgets the plates of the last picture; whatever is drawn over the new one says so again. */
	public void uncover() {
		covers = 0;
	}

	/** Left, top, width and height of plate {@code i}, or null when there are not that many. For looking at only. */
	public float[] plate(int i) {
		return i < covers ? covered[i] : null;
	}

	public float screenY(float wy, float alpha) {
		return wy - camera.viewY(alpha);
	}

	public Sprite sprite(String name) {
		return game.atlas().get(name);
	}
}
