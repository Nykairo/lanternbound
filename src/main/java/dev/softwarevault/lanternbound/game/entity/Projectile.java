package dev.softwarevault.lanternbound.game.entity;

import dev.softwarevault.lanternbound.game.combat.Damage;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.Terrain;

/** Bolts, spores, arrows. Flies straight, stops at walls, hurts the other side. */
public final class Projectile extends Entity {
	private final boolean friendly;
	private final String sprite;
	private float vx;
	private float vy;
	private final int power;
	private final int ownerLevel;
	private final Hero heroOwner;
	private float life;
	private float age;
	private int pierce;
	private boolean quiet;
	/** The boss that fired it, so it can call its shots back. */
	Entity source;
	private boolean homeward;
	// a prism shard that breaks into smaller ones partway
	private float splitAt;
	private int splitGens;
	private float splitSpread;
	private String pieces = "";
	private final java.util.Set<Entity> hit = new java.util.HashSet<>();

	private Projectile(boolean friendly, String sprite, float x, float y, float vx, float vy, int power, int ownerLevel, Hero heroOwner, float life) {
		super(x, y);
		this.friendly = friendly;
		this.sprite = sprite;
		this.vx = vx;
		this.vy = vy;
		this.power = power;
		this.ownerLevel = ownerLevel;
		this.heroOwner = heroOwner;
		this.life = life;
		this.radius = 3;
	}

	/** A standing bit of a boss's sweeping beam: short lived and gone without a puff. */
	public static Projectile beam(String sprite, float x, float y, int atk, int level, float life) {
		Projectile p = new Projectile(false, sprite, x, y, 0, 0, atk, level, null, life);
		p.z = 6;
		p.quiet = true;
		return p;
	}

	/** Fired by an enemy, so it hurts heroes. */
	public boolean hostile() {
		return !friendly;
	}

	public static Projectile heroBolt(Hero owner, float x, float y, float vx, float vy) {
		Projectile p = new Projectile(true, "p_bolt", x, y + 8, vx, vy, 0, owner.level(), owner, 0.9f);
		p.z = 8;
		p.pierce = 1;
		return p;
	}

	public static Projectile enemyShot(Enemy owner, String sprite, float x, float y, float vx, float vy, int atk) {
		Projectile p = new Projectile(false, sprite, x, owner.y, vx, vy, atk, owner.level(), null, 2.6f);
		p.z = owner.y - y;
		return p;
	}

	/** Bosses fire these directly with their own numbers. */
	public static Projectile bossShot(String sprite, float x, float groundY, float height, float vx, float vy, int atk, int level, float life) {
		Projectile p = new Projectile(false, sprite, x, groundY, vx, vy, atk, level, null, life);
		p.z = height;
		return p;
	}

	/** Turns it round so it flies back to where it was fired from, and no further. */
	void rewind() {
		if (homeward) {
			return;
		}
		homeward = true;
		vx = -vx;
		vy = -vy;
		life = age;
		splitAt = 0;
	}

	/** After "at" seconds it breaks into three, spread apart; those break again while gens lasts. */
	Projectile splitting(float at, int gens, float spreadDeg, String pieces) {
		this.splitAt = at;
		this.splitGens = gens;
		this.splitSpread = (float) Math.toRadians(spreadDeg);
		this.pieces = pieces;
		return this;
	}

	@Override
	public void tick(Level level, float dt) {
		life -= dt;
		age += dt;
		x += vx * dt;
		y += vy * dt;
		if (splitAt > 0 && age >= splitAt && !friendly) {
			removed = true;
			level.fx.sparks(x, y - z, 4, 0xFFE8F4FF);
			double ang = Math.atan2(vy / 0.8f, vx);
			float speed = (float) Math.hypot(vx, vy / 0.8f) * 1.08f;
			for (int k = -1; k <= 1; k++) {
				double a = ang + k * splitSpread;
				Projectile p = bossShot(splitGens > 1 ? sprite : pieces, x, y, z, (float) Math.cos(a) * speed,
						(float) Math.sin(a) * speed * 0.8f, Math.max(1, Math.round(power * 0.8f)), ownerLevel, Math.max(0.8f, life));
				p.source = source;
				if (splitGens > 1) {
					p.splitting(splitAt * 0.8f, splitGens - 1, (float) Math.toDegrees(splitSpread), pieces);
				}
				level.add(p);
			}
			level.game.audio().play("split", 0.35f, level.rng.range(0.95f, 1.1f));
			return;
		}
		Terrain t = level.terrainAt(x, y);
		if (life <= 0 || t.kind == Terrain.Kind.WALL || level.inked(x, y) || x < 0 || y < 0 || x > level.pw || y > level.ph) {
			removed = true;
			if (!quiet || life > 0) {
				level.fx.puff(x, y - z, friendly ? 0xFFFFE07A : 0xFFCFCDD6);
			}
			return;
		}
		if (friendly) {
			for (Enemy e : level.enemies()) {
				if (!hit.contains(e) && Math.abs(e.x - x) < e.radius + 5 && Math.abs((e.y - e.z) - (y - z + 8)) < e.radius + 10) {
					hit.add(e);
					heroOwner.strike(level, e, 1.2f, 90);
					if (pierce-- <= 0) {
						removed = true;
						return;
					}
				}
			}
		} else {
			for (Entity e : level.entities) {
				if (e instanceof Hero h && !h.down() && Math.abs(h.x - x) < h.radius + 3 && Math.abs(h.y - y) < h.radius + 4) {
					Damage.Hit dmg = Damage.roll(power, 0.9f, h.defense(), ownerLevel, 0, level.rng);
					float len = Math.max(1, (float) Math.sqrt(vx * vx + vy * vy));
					if (h.hurt(level, dmg.amount(), vx / len * 80, vy / len * 80, false)) {
						removed = true;
						level.fx.puff(x, y - z, 0xFFFFB0A0);
					}
					return;
				}
			}
		}
	}

	@Override
	public void renderGround(Canvas g, Level level, float ix, float iy) {
		Sprite shadow = level.sprite("fx.shadow_s");
		g.sprite(shadow, Math.round(ix) - shadow.w() / 2f, Math.round(iy) - shadow.h() / 2f, 1, 0x40000000);
	}

	@Override
	public void render(Canvas g, Level level, float ix, float iy) {
		int frame = (int) (level.time * 12) % 2;
		Sprite s = level.game.atlas().get("fx." + sprite + "." + frame);
		// shots on their way back home have a cold, washed-out look
		g.sprite(s, Math.round(ix - s.w() / 2f), Math.round(iy - z - s.h() / 2f), 1, homeward ? 0xFFA8F0E8 : Canvas.WHITE);
	}
}
