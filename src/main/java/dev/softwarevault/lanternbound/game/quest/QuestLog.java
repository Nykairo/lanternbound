package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.util.Json;
import dev.softwarevault.lanternbound.game.util.Rng;

/** Active quests, notice boards and history for one save. */
public final class QuestLog {
	public static final int MAX_SLOTS = 5;
	private static final int BOARD_SIZE = 4;
	/** The board id for co-op notices; both partners roll the same ones from their shared id. */
	public static final String COOP_BOARD = "coop";

	public final List<QuestState> active = new ArrayList<>();
	public final Map<String, Integer> completed = new LinkedHashMap<>();
	public final Map<String, Board> boards = new LinkedHashMap<>();
	public long nextUid = 1;
	public int slots = 3;

	public static final class Board {
		public long day;
		public final List<String> offers = new ArrayList<>();
		/** Everything pinned up that day, including notices taken since. */
		public final List<String> rolled = new ArrayList<>();
	}

	// --- queries ------------------------------------------------------------------

	public int sideQuestCount(Quests quests) {
		int n = 0;
		for (QuestState q : active) {
			QuestDef def = quests.get(q.id);
			if (def != null && !def.told()) {
				n++;
			}
		}
		return n;
	}

	public boolean hasFreeSlot(Quests quests) {
		return sideQuestCount(quests) < slots;
	}

	/** The open quests the way they are shown: the one that is pinned first, then as they came. */
	public List<QuestState> shown() {
		for (int i = 1; i < active.size(); i++) {
			if (active.get(i).pinned) {
				List<QuestState> out = new ArrayList<>(active);
				out.add(0, out.remove(i));
				return out;
			}
		}
		return active;
	}

	/** Pins a quest, or takes the pin out again. There is only one pin. */
	public void pin(QuestState q) {
		boolean on = !q.pinned;
		for (QuestState o : active) {
			o.pinned = false;
		}
		q.pinned = on;
	}

	public boolean isActive(String id) {
		for (QuestState q : active) {
			if (q.id.equals(id)) {
				return true;
			}
		}
		return false;
	}

	public boolean hasCompleted(String id) {
		return completed.getOrDefault(id, 0) > 0;
	}

	public QuestState byId(String id) {
		for (QuestState q : active) {
			if (q.id.equals(id)) {
				return q;
			}
		}
		return null;
	}

	// --- changes ------------------------------------------------------------------

	/** Takes on a quest the way it suits the player, working out level-scaled targets right away when the level is known. */
	public QuestState accept(QuestDef def, Sky sky, long now) {
		QuestState q = new QuestState(def, nextUid++, now);
		List<Goal> goals = Fit.goals(def, sky);
		if (sky.me().known() || !goals.equals(def.goals)) {
			// taken while nothing is known about the player it stays open, to be fitted later
			q.fit(goals, sky.me().name());
		}
		for (int i = 0; i < def.goals.size(); i++) {
			q.target[i] = target(q.goals(def).get(i), sky);
		}
		active.add(q);
		for (Board b : boards.values()) {
			b.offers.remove(def.id);
		}
		return q;
	}

	private static double target(Goal g, Sky sky) {
		return g.target(g.levelFor(sky.me()::skill));
	}

	/**
	 * Puts running quests right. A quest may have gained or lost a goal since it was taken in
	 * an older version, and gets the goals it has now. One taken before quests were fitted to
	 * the player is fitted, except for goals that are already under way. And a goal that can't
	 * be done any more, say because the skill has reached its limit since, is traded for one
	 * that can. Returns the quests whose jobs were traded.
	 */
	public List<QuestState> mend(Quests quests, Sky sky) {
		List<QuestState> traded = new ArrayList<>();
		for (QuestState q : active) {
			QuestDef def = quests.get(q.id);
			if (def == null) {
				continue;
			}
			int had = q.target.length;
			if (had != def.goals.size()) {
				q.target = Arrays.copyOf(q.target, def.goals.size());
				q.progress = Arrays.copyOf(q.progress, def.goals.size());
				q.partner = Arrays.copyOf(q.partner, def.goals.size());
				for (int i = had; i < q.target.length; i++) {
					q.target[i] = target(def.goals.get(i), sky);
				}
			}
			if (q.done) {
				continue;
			}
			// quests from before all this wait for the levels, then they are fitted once
			boolean fresh = !q.fitted() && sky.me().known();
			boolean anew = false;
			List<Goal> goals = new ArrayList<>(q.goals(def));
			for (int i = 0; i < goals.size(); i++) {
				Goal g = goals.get(i);
				if (g.kind == Goal.Kind.DEED || q.target[i] >= 0 && q.total(i) >= q.target[i]) {
					continue;
				}
				boolean stuck = q.fittedFor(sky.me().name()) && stuck(q, i, g, sky);
				if (!stuck && !(fresh && q.total(i) <= 0)) {
					continue;
				}
				if (stuck && def.type == QuestDef.Type.COOP) {
					continue;
				}
				Goal better = Fit.goal(def.goals.get(i), def.rank, sky);
				if (better == null) {
					better = Fit.instead(def.goals.get(i), def, sky, goals, q.swaps);
				}
				if (better.same(g)) {
					continue;
				}
				anew |= stuck && Fit.swapped(g, better);
				put(q, i, better, goals, sky);
			}
			if (fresh || !goals.equals(q.goals(def))) {
				q.fit(goals, sky.me().name());
			}
			if (anew) {
				q.swaps++;
				traded.add(q);
			}
		}
		return traded;
	}

	/** Whether the rest of a goal is out of reach. What somebody has already begun up there, they evidently can do. */
	private static boolean stuck(QuestState q, int i, Goal g, Sky sky) {
		boolean levels = g.kind == Goal.Kind.LEVEL_UP || g.kind == Goal.Kind.SKILL_XP;
		if (q.total(i) > 0 && !levels) {
			return false;
		}
		return !Fit.doable(g, sky, q.target[i] < 0 ? g.amount : q.target[i] - q.total(i));
	}

	/** Gives a quest another goal in place of one. Whoever was halfway there still is. */
	private static void put(QuestState q, int i, Goal g, List<Goal> goals, Sky sky) {
		double done = q.target[i] > 0 ? Math.min(1, q.total(i) / q.target[i]) : 0;
		Goal was = goals.get(i);
		goals.set(i, g);
		double before = q.target[i];
		q.target[i] = target(g, sky);
		boolean sameThing = was.kind == g.kind && before == q.target[i];
		if (!sameThing) {
			q.progress[i] = q.target[i] > 0 ? Math.floor(q.target[i] * done) : 0;
			if (q.partner != null && i < q.partner.length) {
				q.partner[i] = 0;
			}
			q.seen.removeIf(s -> s.startsWith(i + ":"));
		}
	}

	/**
	 * Trades the unfinished SkyBlock jobs of a quest for others just as hard, for when one
	 * can't be done for a reason the game doesn't know about. What was done on them so far is
	 * lost. False when there is nothing to trade.
	 */
	public boolean trade(QuestState q, QuestDef def, Sky sky) {
		if (q.done || def.type == QuestDef.Type.COOP) {
			return false;
		}
		List<Goal> goals = new ArrayList<>(q.goals(def));
		boolean any = false;
		q.swaps++;
		for (int i = 0; i < goals.size(); i++) {
			Goal g = goals.get(i);
			if (g.kind == Goal.Kind.DEED || q.target[i] >= 0 && q.total(i) >= q.target[i]) {
				continue;
			}
			// the job it was written with comes round again once all the others have been tried
			Goal next = Fit.instead(def.goals.get(i), def, sky, goals, q.swaps - 1);
			q.progress[i] = 0;
			put(q, i, next, goals, sky);
			q.progress[i] = 0;
			any = true;
		}
		if (any) {
			q.fit(goals, sky.me().name());
		}
		return any;
	}

	public boolean abandon(long uid) {
		return active.removeIf(q -> q.uid == uid && !q.done);
	}

	/** Removes a finished quest after its reward was handed out. */
	public void retire(QuestState q) {
		active.remove(q);
		completed.merge(q.id, 1, Integer::sum);
	}

	/**
	 * Feeds one SkyBlock event to every active quest. Returns the quests that finished
	 * because of it, so the caller can hand out rewards and show a toast.
	 */
	public List<QuestState> onEvent(SbEvent e, Quests quests, long now) {
		List<QuestState> finished = null;
		for (QuestState q : active) {
			if (q.done) {
				continue;
			}
			QuestDef def = quests.get(q.id);
			if (def == null) {
				continue;
			}
			boolean changed = false;
			List<Goal> goals = q.goals(def);
			for (int i = 0; i < goals.size(); i++) {
				Goal g = goals.get(i);
				double add = g.progress(e);
				String found = g.discovery(e);
				if (found != null && q.discover(i, found)) {
					add = 1; // a place this quest hasn't counted yet
				}
				if (add <= 0) {
					continue;
				}
				if (q.target[i] < 0) {
					// first XP for a quest that was waiting to learn the player's level
					int level = e instanceof SbEvent.SkillXp x && x.level() >= 0 ? x.level() : Goal.FALLBACK_LEVEL;
					q.target[i] = g.target(level);
				}
				q.progress[i] += add;
				changed = true;
			}
			if (changed && isSatisfied(def, q)) {
				q.done = true;
				q.doneAt = now;
				if (finished == null) {
					finished = new ArrayList<>();
				}
				finished.add(q);
			}
		}
		return finished == null ? List.of() : finished;
	}

	/**
	 * Feeds something done in Lanternbound itself (a foe beaten, a lamp lit, a word passed
	 * on) to every active quest with a deed goal listening for one of these keys. Returns the
	 * quests that finished.
	 */
	/** Whether a quest is still waiting for a certain deed. */
	public boolean awaits(Quests quests, String deed) {
		for (QuestState q : active) {
			QuestDef def = quests.get(q.id);
			if (def == null || q.done) {
				continue;
			}
			List<Goal> goals = q.goals(def);
			for (int i = 0; i < goals.size(); i++) {
				if (goals.get(i).kind == Goal.Kind.DEED && goals.get(i).filter.equals(deed) && q.total(i) < q.target[i]) {
					return true;
				}
			}
		}
		return false;
	}

	public List<QuestState> onDeed(Quests quests, long now, int amount, String... keys) {
		List<QuestState> finished = null;
		for (QuestState q : active) {
			if (q.done) {
				continue;
			}
			QuestDef def = quests.get(q.id);
			if (def == null) {
				continue;
			}
			boolean changed = false;
			List<Goal> goals = q.goals(def);
			for (int i = 0; i < goals.size(); i++) {
				Goal g = goals.get(i);
				if (g.kind != Goal.Kind.DEED || q.total(i) >= q.target[i]) {
					continue;
				}
				for (String key : keys) {
					if (!key.isEmpty() && g.filter.equals(key)) {
						q.progress[i] = Math.min(q.target[i], q.progress[i] + amount);
						changed = true;
						break;
					}
				}
			}
			if (changed && isSatisfied(def, q)) {
				q.done = true;
				q.doneAt = now;
				if (finished == null) {
					finished = new ArrayList<>();
				}
				finished.add(q);
			}
		}
		return finished == null ? List.of() : finished;
	}

	/** True if an active, unfinished quest has a deed goal listening for this key. */
	public boolean wants(Quests quests, String key) {
		for (QuestState q : active) {
			QuestDef def = q.done ? null : quests.get(q.id);
			if (def == null) {
				continue;
			}
			List<Goal> goals = q.goals(def);
			for (int i = 0; i < goals.size(); i++) {
				Goal g = goals.get(i);
				if (g.kind == Goal.Kind.DEED && g.filter.equals(key) && q.total(i) < q.target[i]) {
					return true;
				}
			}
		}
		return false;
	}

	/** Re-checks completion, used after co-op partner progress arrives. */
	public List<QuestState> recheck(Quests quests, long now) {
		List<QuestState> finished = new ArrayList<>();
		for (QuestState q : active) {
			QuestDef def = quests.get(q.id);
			if (!q.done && def != null && isSatisfied(def, q)) {
				q.done = true;
				q.doneAt = now;
				finished.add(q);
			}
		}
		return finished;
	}

	public static boolean isSatisfied(QuestDef def, QuestState q) {
		boolean any = false;
		boolean all = true;
		for (int i = 0; i < def.goals.size(); i++) {
			boolean ok = q.target[i] >= 0 && q.total(i) >= q.target[i] - 1e-6;
			any |= ok;
			all &= ok;
		}
		return def.anyOf ? any : all;
	}

	/**
	 * Today's offers for a region's board. A new day rolls a fresh set, and whatever was pinned
	 * up the last time you looked mostly makes way for something new. Offers you already took
	 * are left out. The shared co-op board skips that step, since both partners must see the
	 * same notices, which they do: it depends only on the shared seed and the day. What the
	 * player can do up in SkyBlock decides which notices are likely to hang there at all.
	 */
	public List<String> offers(String region, long day, long seed, Quests quests, Set<String> flags, Sky sky) {
		Board board = boards.get(region);
		if (board == null || board.day != day) {
			Set<String> before = new HashSet<>();
			if (board != null && !region.equals(COOP_BOARD)) {
				before.addAll(board.rolled.isEmpty() ? board.offers : board.rolled);
			}
			Board fresh = new Board();
			fresh.day = day;
			fresh.rolled.addAll(pick(region, day, seed, quests, flags, before, sky));
			fresh.offers.addAll(fresh.rolled);
			boards.put(region, fresh);
			board = fresh;
		}
		board.offers.removeIf(this::isActive);
		return board.offers;
	}

	/**
	 * Draws a board: harder notices are rarer, there is always something approachable, two
	 * notices of the same sort (two farming jobs, two slayer hunts) are unlikely to hang side
	 * by side, and whatever hung there yesterday mostly makes way for something new. Notices
	 * asking for something the player can't do stay away, and ones far below them are rare.
	 */
	private List<String> pick(String region, long day, long seed, Quests quests, Set<String> flags, Set<String> avoid, Sky sky) {
		List<QuestDef> pool = new ArrayList<>();
		List<QuestDef> closed = new ArrayList<>();
		Map<String, Float> suits = new HashMap<>();
		List<QuestDef> source = region.equals(COOP_BOARD) ? quests.coopQuests() : quests.boardQuests(region);
		for (QuestDef d : source) {
			if ((d.requires.isEmpty() || flags.contains(d.requires)) && !isActive(d.id)) {
				float s = Fit.suits(d, sky);
				suits.put(d.id, s);
				(s > 0 ? pool : closed).add(d);
			}
		}
		Rng rng = new Rng(Rng.hash(seed, region, day));
		List<String> picked = new ArrayList<>();
		Set<String> sorts = new HashSet<>();
		int[] weights = {340, 320, 200, 90, 50};
		boolean easyOrMedium = false;
		int size = region.equals(COOP_BOARD) ? 3 : BOARD_SIZE;
		if (pool.size() < size) {
			// a board that would hang half empty takes the others too, with their jobs traded for doable ones
			pool.addAll(closed);
		}
		while (picked.size() < size && !pool.isEmpty()) {
			int total = 0;
			int[] w = new int[pool.size()];
			for (int i = 0; i < w.length; i++) {
				QuestDef d = pool.get(i);
				int weight = Math.max(1, Math.round(weights[d.rank.ordinal()] * Math.max(0.05f, suits.get(d.id))));
				if (avoid.contains(d.id)) {
					weight = Math.max(1, weight / 8);
				}
				if (sorts.contains(d.sort())) {
					weight = Math.max(1, weight / 10);
				}
				w[i] = weight;
				total += weight;
			}
			int r = rng.nextInt(Math.max(1, total));
			int chosen = 0;
			for (int i = 0; i < w.length; i++) {
				r -= w[i];
				if (r < 0) {
					chosen = i;
					break;
				}
			}
			QuestDef choice = pool.get(chosen);
			// leave the last spot for something approachable if the roll was all hard ones
			if (picked.size() == size - 1 && !easyOrMedium && choice.rank.ordinal() > 1) {
				for (QuestDef d : pool) {
					if (d.rank.ordinal() <= 1) {
						choice = d;
						break;
					}
				}
			}
			picked.add(choice.id);
			sorts.add(choice.sort());
			pool.remove(choice);
			easyOrMedium |= choice.rank.ordinal() <= 1;
		}
		return picked;
	}

	// --- saving -------------------------------------------------------------------

	public Map<String, Object> toJson() {
		Map<String, Object> m = new LinkedHashMap<>();
		List<Object> list = new ArrayList<>();
		for (QuestState q : active) {
			list.add(q.toJson());
		}
		m.put("active", list);
		m.put("completed", new LinkedHashMap<String, Object>(completed));
		Map<String, Object> b = new LinkedHashMap<>();
		for (Map.Entry<String, Board> e : boards.entrySet()) {
			Map<String, Object> bm = new LinkedHashMap<>();
			bm.put("day", e.getValue().day);
			bm.put("offers", new ArrayList<Object>(e.getValue().offers));
			bm.put("rolled", new ArrayList<Object>(e.getValue().rolled));
			b.put(e.getKey(), bm);
		}
		m.put("boards", b);
		m.put("nextUid", nextUid);
		m.put("slots", slots);
		return m;
	}

	@SuppressWarnings("unchecked")
	public static QuestLog fromJson(Map<String, Object> m) {
		QuestLog log = new QuestLog();
		for (Object o : Json.arr(m, "active")) {
			if (o instanceof Map) {
				log.active.add(QuestState.fromJson((Map<String, Object>) o));
			}
		}
		for (Map.Entry<String, Object> e : Json.obj(m, "completed").entrySet()) {
			if (e.getValue() instanceof Number n) {
				log.completed.put(e.getKey(), n.intValue());
			}
		}
		for (Map.Entry<String, Object> e : Json.obj(m, "boards").entrySet()) {
			if (e.getValue() instanceof Map) {
				Map<String, Object> bm = (Map<String, Object>) e.getValue();
				Board board = new Board();
				board.day = Json.num(bm, "day", 0);
				for (Object o : Json.arr(bm, "offers")) {
					board.offers.add(String.valueOf(o));
				}
				for (Object o : Json.arr(bm, "rolled")) {
					board.rolled.add(String.valueOf(o));
				}
				log.boards.put(e.getKey(), board);
			}
		}
		log.nextUid = Math.max(1, Json.num(m, "nextUid", 1));
		for (QuestState q : log.active) {
			log.nextUid = Math.max(log.nextUid, q.uid + 1);
		}
		log.slots = (int) Math.max(1, Math.min(MAX_SLOTS, Json.num(m, "slots", 3)));
		return log;
	}
}
