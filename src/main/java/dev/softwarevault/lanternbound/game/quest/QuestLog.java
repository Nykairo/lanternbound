package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

import dev.softwarevault.lanternbound.game.skyblock.SbEvent;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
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

	public QuestState byUid(long uid) {
		for (QuestState q : active) {
			if (q.uid == uid) {
				return q;
			}
		}
		return null;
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

	/** Takes on a quest, working out level-scaled targets right away when the level is known. */
	public QuestState accept(QuestDef def, ToIntFunction<Skill> levels, long now) {
		QuestState q = new QuestState(def, nextUid++, now);
		for (int i = 0; i < def.goals.size(); i++) {
			Goal g = def.goals.get(i);
			q.target[i] = g.target(g.levelFor(levels));
		}
		active.add(q);
		for (Board b : boards.values()) {
			b.offers.remove(def.id);
		}
		return q;
	}

	/** A quest may have gained or lost a goal since it was taken in an older version: gives it the goals it has now. */
	public void mend(Quests quests, ToIntFunction<Skill> levels) {
		for (QuestState q : active) {
			QuestDef def = quests.get(q.id);
			int had = q.target.length;
			if (def == null || had == def.goals.size()) {
				continue;
			}
			q.target = Arrays.copyOf(q.target, def.goals.size());
			q.progress = Arrays.copyOf(q.progress, def.goals.size());
			q.partner = Arrays.copyOf(q.partner, def.goals.size());
			for (int i = had; i < q.target.length; i++) {
				Goal g = def.goals.get(i);
				q.target[i] = g.target(g.levelFor(levels));
			}
		}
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
			for (int i = 0; i < def.goals.size(); i++) {
				Goal g = def.goals.get(i);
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
			for (int i = 0; i < def.goals.size(); i++) {
				Goal g = def.goals.get(i);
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
			for (int i = 0; i < def.goals.size(); i++) {
				Goal g = def.goals.get(i);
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
	 * same notices, which they do: it depends only on the shared seed and the day.
	 */
	public List<String> offers(String region, long day, long seed, Quests quests, Set<String> flags) {
		Board board = boards.get(region);
		if (board == null || board.day != day) {
			Set<String> before = new HashSet<>();
			if (board != null && !region.equals(COOP_BOARD)) {
				before.addAll(board.rolled.isEmpty() ? board.offers : board.rolled);
			}
			Board fresh = new Board();
			fresh.day = day;
			fresh.rolled.addAll(pick(region, day, seed, quests, flags, before));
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
	 * by side, and whatever hung there yesterday mostly makes way for something new.
	 */
	private List<String> pick(String region, long day, long seed, Quests quests, Set<String> flags, Set<String> avoid) {
		List<QuestDef> pool = new ArrayList<>();
		List<QuestDef> source = region.equals(COOP_BOARD) ? quests.coopQuests() : quests.boardQuests(region);
		for (QuestDef d : source) {
			if ((d.requires.isEmpty() || flags.contains(d.requires)) && !isActive(d.id)) {
				pool.add(d);
			}
		}
		Rng rng = new Rng(Rng.hash(seed, region, day));
		List<String> picked = new ArrayList<>();
		Set<String> sorts = new HashSet<>();
		int[] weights = {340, 320, 200, 90, 50};
		boolean easyOrMedium = false;
		int size = region.equals(COOP_BOARD) ? 3 : BOARD_SIZE;
		while (picked.size() < size && !pool.isEmpty()) {
			int total = 0;
			int[] w = new int[pool.size()];
			for (int i = 0; i < w.length; i++) {
				QuestDef d = pool.get(i);
				int weight = weights[d.rank.ordinal()];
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
