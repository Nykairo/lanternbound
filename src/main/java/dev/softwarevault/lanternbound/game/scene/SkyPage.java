package dev.softwarevault.lanternbound.game.scene;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.skyblock.Election;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.SkyCalendar;
import dev.softwarevault.lanternbound.game.skyblock.SkyGear;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Standing;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyblockTracker;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * The SkyBlock tab of the menu, two pages of it. The first is about the player up there: a
 * lantern for how far they have come, every skill with its level, the slayers and the rest of
 * what quests go by. The second is about the sky itself: its date, its mayor and its festivals.
 */
final class SkyPage {
	static final int PAGES = 2;

	private static final Stat[] WAYS = {Stat.CATACOMBS, Stat.MOUNTAIN, Stat.FOREST, Stat.POWER};
	private static final String[] WAY_ICONS = {"catacombs", "mountain", "forest", "power"};
	private static final String[] WAY_NAMES = {"Catacombs", "Mountain", "Forest", "Power"};
	private static final int[] WAY_TOPS = {50, 10, 7, Integer.MAX_VALUE};

	private final Game game;

	SkyPage(Game game) {
		this.game = game;
	}

	void render(Canvas g, int[] r, int page) {
		if (page == 0) {
			you(g, r);
		} else {
			sky(g, r);
		}
		// two dots for the two pages, and what waits on the other one
		int y = r[1] + r[3] - 14;
		int x = r[0] + 12;
		for (int i = 0; i < PAGES; i++) {
			g.rect(x + i * 8, y + 2, 4, 4, 0xFF120D1C);
			g.rect(x + i * 8 + 1, y + 3, 2, 2, i == page ? Colors.GOLD_LIGHT : 0xFF6E5A96);
			if (i == page) {
				g.frame(x + i * 8, y + 2, 4, 4, Colors.GOLD);
			}
		}
		String key = game.input().key(page == 0 ? Button.DOWN : Button.UP);
		game.font().draw(g, key + ": " + (page == 0 ? "the sky today" : "you up there"), x + 20, y, Colors.TEXT_FAINT);
	}

	// --- the player -----------------------------------------------------------------------

	private void you(Canvas g, int[] r) {
		Font f = game.font();
		SkyProfile me = game.core.skyProfile();
		SkyblockTracker t = game.core.tracker;
		Standing standing = me.standing();
		int x = r[0] + 12;
		int right = r[0] + r[2] - 12;
		int y = r[1] + 26;

		// a lantern on its hook, brighter the further somebody is; nobody knows yet: the candle, unlit
		Sprite lamp = game.atlas().get("sky.standing." + (standing == null ? 0 : standing.ordinal()));
		int lx = x + 19;
		int ly = y + 47;
		if (standing != null) {
			Sprite glow = game.atlas().get("fx.glow_m");
			float beat = game.settings().calm ? 0.9f : 0.85f + 0.15f * (float) Math.sin(game.time() * 2.1f);
			int warm = standing == Standing.MASTER ? 0xFF8CC4FF : 0xFFFFC46A;
			// the light stays inside the frame of the page
			int gx = lx - glow.w() / 2;
			int gy = y + 28 - glow.h() / 2;
			Sprite inside = glow.within(gx + glow.ox(), gy + glow.oy(), r[0] + 3, r[1] + 3, r[0] + r[2] - 3, r[1] + r[3] - 3);
			if (inside != null) {
				g.draw(inside, gx + glow.ox(), gy + glow.oy(), Mth.withAlpha(warm, (0.12f + 0.06f * standing.ordinal()) * beat));
			}
		}
		g.draw(lamp, lx, ly, standing == null ? 0xFF6E6884 : Canvas.WHITE);

		int tx = x + 46;
		boolean on = t.onSkyblock();
		String state = on ? "on SkyBlock now" : "not up there now";
		f.draw(g, state, right - f.width(state), y + 4, on ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
		String profile = t.profile().isEmpty() ? "" : "Profile: " + t.profile();
		f.draw(g, profile, right - f.width(profile), y + 15, Colors.TEXT_DIM);
		if (standing == null) {
			f.big(g, "Unknown", tx, y + 3, 2, Colors.TEXT_DIM, 0xFF120D1C);
			int yy = y + 24;
			for (String l : f.wrap("Go on SkyBlock and open your skills once (/skills). From then on your quests only ask for what you can do.", right - tx)) {
				f.draw(g, l, tx, yy, Colors.TEXT);
				yy += 10;
			}
		} else {
			int might = me.might();
			f.big(g, standing.label, tx, y + 3, 2, Colors.GOLD_LIGHT, 0xFF120D1C);
			f.draw(g, might + " of 100, by your levels and equipment", tx, y + 23, Colors.TEXT_DIM);
			int bw = 200;
			game.ui().bar(g, tx + 1, y + 34, bw, 4, might / 100f, Colors.GOLD, 0xFF1A1426);
			// a notch for every standing on the way
			for (Standing s : Standing.values()) {
				if (s.from > 0) {
					int nx = tx + 1 + Math.round(bw * s.from / 100f);
					g.rect(nx, y + 33, 1, 6, might >= s.from ? 0xFFFFF6D2 : 0xFF6E5A96);
				}
			}
			Standing next = standing.ordinal() + 1 < Standing.values().length ? Standing.values()[standing.ordinal() + 1] : null;
			f.draw(g, next == null ? "There is nobody above you." : "At " + next.from + " they'll call you a " + next.label + ".", tx, y + 41, Colors.TEXT_FAINT);
		}

		int top = r[1] + 80;
		g.rect(x, top - 4, right - x, 1, 0xFF3D2F57);
		skills(g, me, x, top);
		int cx = r[0] + r[2] - 128;
		slayers(g, me, cx, top);
		ways(g, me, cx, top + 41);
		equipment(g, me, x, top + 91, right - x);
	}

	private void skills(Canvas g, SkyProfile me, int x, int y) {
		Font f = game.font();
		f.draw(g, "Skills", x, y, Colors.GOLD);
		int i = 0;
		for (Skill s : Skill.MAIN) {
			int sx = x + i % 2 * 118;
			int sy = y + 12 + i / 2 * 15;
			int level = me.skill(s);
			boolean top = me.maxed(s);
			g.sprite(game.atlas().get("sky.skill." + s.name().toLowerCase(Locale.ROOT)), sx, sy - 2, 1, level < 0 && !top ? 0xFF6E6884 : Canvas.WHITE);
			f.draw(g, s.label, sx + 15, sy, top ? Colors.GOLD_LIGHT : Colors.TEXT);
			String v = top ? level < 0 ? "max" : "max " + level : level < 0 ? "?" : Integer.toString(level);
			f.draw(g, v, sx + 110 - f.width(v), sy, top ? Colors.GOLD : level < 0 ? Colors.TEXT_FAINT : Colors.TEXT_DIM);
			float frac = top ? 1 : Math.max(0, level) / (float) s.cap;
			g.rect(sx + 15, sy + 10, 95, 1, 0xFF120D1C);
			g.rect(sx + 15, sy + 10, Math.round(95 * frac), 1, top ? Colors.GOLD : 0xFF9A86C2);
			i++;
		}
	}

	private void slayers(Canvas g, SkyProfile me, int x, int y) {
		Font f = game.font();
		f.draw(g, "Slayers", x, y, Colors.GOLD);
		int i = 0;
		for (Slayer s : Slayer.values()) {
			int sx = x + i % 3 * 40;
			int sy = y + 12 + i / 3 * 14;
			int level = me.slayer(s);
			g.sprite(game.atlas().get("sky.slayer." + s.family), sx, sy - 2, 1, level < 0 ? 0xFF6E6884 : Canvas.WHITE);
			f.draw(g, level < 0 ? "?" : Integer.toString(level), sx + 15, sy, level < 0 ? Colors.TEXT_FAINT : level >= s.maxLevel() ? Colors.GOLD : Colors.TEXT);
			i++;
		}
	}

	private void ways(Canvas g, SkyProfile me, int x, int y) {
		Font f = game.font();
		for (int i = 0; i < WAYS.length; i++) {
			int v = me.stat(WAYS[i]);
			int sy = y + i * 12;
			g.sprite(game.atlas().get("sky.way." + WAY_ICONS[i]), x, sy - 2, 1, v < 0 ? 0xFF6E6884 : Canvas.WHITE);
			f.draw(g, WAY_NAMES[i], x + 15, sy, Colors.TEXT);
			String text = v < 0 ? "?" : Mth.compact(v);
			f.draw(g, text, x + 112 - f.width(text), sy, v < 0 ? Colors.TEXT_FAINT : v >= WAY_TOPS[i] ? Colors.GOLD : Colors.TEXT_DIM);
		}
	}

	private void equipment(Canvas g, SkyProfile me, int x, int y, int w) {
		Font f = game.font();
		List<SkyGear.Kind> known = new ArrayList<>();
		for (SkyGear.Kind k : SkyGear.kinds()) {
			if (me.gear(k).score() >= 0 && !me.gear(k).name().isEmpty()) {
				known.add(k);
			}
		}
		if (known.isEmpty()) {
			String none = me.known() ? "Your equipment counts as soon as you have been up there with it." : "";
			f.draw(g, none, x, y + 4, Colors.TEXT_FAINT);
			return;
		}
		int half = w / 2;
		for (int i = 0; i < known.size(); i++) {
			SkyGear.Kind k = known.get(i);
			int sx = x + i % 2 * half;
			int sy = y + i / 2 * 11;
			f.draw(g, k.label, sx, sy, Colors.GOLD);
			int lead = f.width(k.label) + 5;
			f.draw(g, Hud.clip(f, me.gear(k).name(), half - lead - 8), sx + lead, sy, Colors.TEXT);
		}
	}

	// --- the sky --------------------------------------------------------------------------

	private void sky(Canvas g, int[] r) {
		Font f = game.font();
		SkyblockTracker t = game.core.tracker;
		int x = r[0] + 14;
		int w = r[2] - 28;
		int y = r[1] + 32;
		long now = game.now();
		f.shadow(g, SkyCalendar.at(now).label(), x, y, Colors.GOLD_LIGHT);
		String where = t.onSkyblock() ? "You're " + t.island().where() : "";
		f.draw(g, where, x + w - f.width(where), y, Colors.GREEN_LIGHT);
		y += 18;

		Election e = game.core.election();
		String mayor;
		String perk;
		if (e != null) {
			Mayors.Office office = Mayors.of(e);
			Mayors.Office acting = game.core.office();
			mayor = e.name() + (e.minister().isEmpty() ? "" : ", with " + e.minister() + " as minister");
			perk = office.id().equals("jerry")
					? "In the isles: " + acting.title() + " for another " + SkyCalendar.until(now, Mayors.nextShift(e, now)) + ". " + acting.text()
					: "In the isles: " + office.title() + ". " + office.text();
		} else if (!game.settings().mayorNews) {
			mayor = "Not asked: mayor news is off in the settings.";
			perk = "";
		} else {
			mayor = "Waiting for word from the Hypixel API.";
			perk = "";
		}
		f.draw(g, "Mayor", x, y, Colors.GOLD);
		y += 11;
		f.draw(g, Hud.clip(f, mayor, w), x, y, Colors.TEXT);
		y += 11;
		if (!perk.isEmpty()) {
			for (String l : f.wrap(perk, w)) {
				f.draw(g, l, x, y, Colors.GREEN_LIGHT);
				y += 10;
			}
		}
		y += 8;

		f.draw(g, "Festivals", x, y, Colors.GOLD);
		y += 11;
		ZoneId zone = ZoneId.systemDefault();
		List<Festival> order = new ArrayList<>(List.of(Festival.values()));
		order.sort(Comparator.comparing((Festival fe) -> !fe.on(now, zone)).thenComparingLong(fe -> fe.nextStart(now)));
		for (Festival fe : order) {
			boolean open = fe.on(now, zone);
			String when = open ? "on right now" : "in " + SkyCalendar.until(now, fe.nextStart(now));
			mark(g, x + 2, y + 1, color(fe));
			f.draw(g, name(fe), x + 11, y, open ? Colors.TEXT : Colors.TEXT_DIM);
			f.draw(g, when, x + w - f.width(when), y, open ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
			y += 11;
		}
		year(g, x, r[1] + r[3] - 39, w, SkyCalendar.at(now));
	}

	private static String name(Festival f) {
		return switch (f) {
			case SPOOKY -> "The Spooky Festival";
			case WINTER -> "Jerry's Workshop";
			case NEW_YEAR -> "The New Year";
			case ZOO -> "The Traveling Zoo";
		};
	}

	private static int color(Festival f) {
		return switch (f) {
			case SPOOKY -> Colors.ORANGE;
			case WINTER -> 0xFFEEF8FF;
			case NEW_YEAR -> Colors.RANK_IMPOSSIBLE;
			case ZOO -> Colors.PINK;
		};
	}

	/** A little lozenge, five pixels across. */
	private static void mark(Canvas g, int x, int y, int color) {
		g.rect(x + 1, y - 1, 3, 7, 0xFF120D1C);
		g.rect(x - 1, y + 1, 7, 3, 0xFF120D1C);
		g.rect(x, y, 5, 5, 0xFF120D1C);
		g.rect(x + 2, y, 1, 5, color);
		g.rect(x + 1, y + 1, 3, 3, color);
		g.rect(x, y + 2, 5, 1, color);
	}

	private static final String[] SEASONS = {"Spring", "Summer", "Autumn", "Winter"};
	/** Three months of each season, the middle one the brightest. */
	private static final int[][] SEASON_COLORS = {{0xFF4F9145, 0xFF7CB54F, 0xFF6FAE4A}, {0xFFD19B2C, 0xFFF2CB52, 0xFFE0AC34},
			{0xFFD9782A, 0xFFC25030, 0xFF8F3C45}, {0xFF6B93BA, 0xFFC4E0F0, 0xFF94BDD9}};

	/** The whole SkyBlock year on one ribbon, with the festivals where they fall and a pointer at today. */
	private void year(Canvas g, int x, int y, int w, SkyCalendar.Date today) {
		Font f = game.font();
		float month = w / 12f;
		g.rect(x - 1, y - 1, w + 2, 8, 0xFF120D1C);
		for (int m = 0; m < 12; m++) {
			int from = Math.round(m * month);
			int to = Math.round((m + 1) * month);
			int c = SEASON_COLORS[m / 3][m % 3];
			g.rect(x + from, y, to - from, 6, c);
			g.rect(x + from, y, to - from, 1, Mth.lerpColor(c, 0xFFFFFFFF, 0.3f));
			g.rect(x + from, y + 5, to - from, 1, Mth.lerpColor(c, 0xFF000000, 0.3f));
		}
		for (int s = 0; s < 4; s++) {
			String name = SEASONS[s];
			f.draw(g, name, Math.round(x + (s * 3 + 1.5f) * month - f.width(name) / 2f), y + 11, today.month() / 3 == s ? Colors.TEXT : Colors.TEXT_FAINT);
		}
		int[][] days = {{SkyCalendar.EARLY_SUMMER, 2, Festival.ZOO.ordinal()}, {SkyCalendar.EARLY_WINTER, 2, Festival.ZOO.ordinal()},
				{SkyCalendar.AUTUMN, 30, Festival.SPOOKY.ordinal()}, {SkyCalendar.LATE_WINTER, 8, Festival.WINTER.ordinal()},
				{SkyCalendar.LATE_WINTER, 30, Festival.NEW_YEAR.ordinal()}};
		for (int[] d : days) {
			int at = Math.round((d[0] * SkyCalendar.MONTH_DAYS + d[1] - 1) / (12f * SkyCalendar.MONTH_DAYS) * w);
			mark(g, x + at - 2, y, color(Festival.values()[d[2]]));
		}
		// today: a small lantern hanging over its day
		int now = x + Math.round((today.dayOfYear() + 0.5f) / (12f * SkyCalendar.MONTH_DAYS) * w);
		g.rect(now, y - 3, 1, 10, 0xFFFFF6D2);
		g.sprite(game.atlas().get("ui.cursor"), now - 3, y - 10, 1, Canvas.WHITE);
	}
}
