package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.util.Json;

/** A quest someone has taken on. Lives inside the save file. */
public final class QuestState {
	public String id;
	public long uid;
	public long accepted;
	public double[] target;
	public double[] progress;
	public boolean done;
	public long doneAt;
	/** Co-op only: the partner's progress per goal, as last synced. */
	public double[] partner;
	/** Places already found for exploring goals, as "goal index:place". */
	public final Set<String> seen = new LinkedHashSet<>();
	/** The goals the way they were fitted to the player, or null for a quest from before that was done. */
	private List<Goal> fitted;
	/** The SkyBlock profile they were fitted for, "" when it had no name yet. */
	private String fittedFor = "";
	/** How often its goals were traded for others because they couldn't be done. */
	public int swaps;
	/** The one the player wants to keep an eye on: it comes first wherever quests are shown. */
	public boolean pinned;

	public QuestState() {
	}

	QuestState(QuestDef def, long uid, long now) {
		this.id = def.id;
		this.uid = uid;
		this.accepted = now;
		this.target = new double[def.goals.size()];
		this.progress = new double[def.goals.size()];
		this.partner = new double[def.goals.size()];
	}

	/** What this quest asks of this player: the goals it was written with, or the ones fitted to them. */
	public List<Goal> goals(QuestDef def) {
		return fitted != null && fitted.size() == def.goals.size() ? fitted : def.goals;
	}

	/** True once its goals have been looked over with the player in mind. */
	boolean fitted() {
		return fitted != null;
	}

	void fit(List<Goal> goals, String profile) {
		fitted = List.copyOf(goals);
		fittedFor = profile;
	}

	/** Whether its goals were picked for this SkyBlock profile. A short visit to another one changes nothing about them. */
	boolean fittedFor(String profile) {
		return fittedFor.isEmpty() || profile.isEmpty() || fittedFor.equals(profile);
	}

	/** What the giver says about it, with the tiers and places this player got. */
	public String text(QuestDef def) {
		return Words.text(def, goals(def));
	}

	/** Combined progress on one goal (own plus partner on co-op quests). */
	public double total(int goal) {
		return progress[goal] + (partner != null && goal < partner.length ? partner[goal] : 0);
	}

	/** 0..1 for the bars: every goal is an equal share of the way, and for either-or quests only the best one counts. */
	public float fraction(QuestDef def) {
		float sum = 0;
		float best = 0;
		for (int i = 0; i < target.length; i++) {
			float f = target[i] <= 0 ? 0 : (float) Math.min(1, total(i) / target[i]);
			sum += f;
			best = Math.max(best, f);
		}
		return def.anyOf ? best : sum / Math.max(1, target.length);
	}

	/** The same in whole percent. The first step shows, and nothing says 100 before it is done. */
	public int percent(QuestDef def) {
		float f = fraction(def);
		return f <= 0 ? 0 : f >= 0.99999f ? 100 : Math.max(1, Math.min(99, (int) (f * 100 + 0.001f)));
	}

	/** The goal worth reading: with a choice the one furthest along, else the first one still open. */
	public int nextGoal(QuestDef def) {
		int pick = 0;
		double far = -1;
		for (int i = 0; i < target.length; i++) {
			double f = target[i] <= 0 ? 0 : total(i) / target[i];
			if (!def.anyOf && f < 1) {
				return i;
			}
			if (f > far) {
				far = f;
				pick = i;
			}
		}
		return pick;
	}

	public boolean calibrating() {
		for (double t : target) {
			if (t < 0) {
				return true;
			}
		}
		return false;
	}

	/** Remembers a place found for goal {@code goal}; false if it was found before. */
	public boolean discover(int goal, String place) {
		return seen.add(goal + ":" + place);
	}

	public Map<String, Object> toJson() {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("id", id);
		m.put("uid", uid);
		m.put("accepted", accepted);
		m.put("target", list(target));
		m.put("progress", list(progress));
		if (partner != null) {
			m.put("partner", list(partner));
		}
		m.put("done", done);
		m.put("doneAt", doneAt);
		if (!seen.isEmpty()) {
			m.put("seen", new ArrayList<Object>(seen));
		}
		if (fitted != null) {
			List<Object> list = new ArrayList<>();
			for (Goal g : fitted) {
				list.add(g.toJson());
			}
			m.put("goals", list);
			m.put("for", fittedFor);
		}
		if (swaps > 0) {
			m.put("swaps", (long) swaps);
		}
		if (pinned) {
			m.put("pinned", true);
		}
		return m;
	}

	public static QuestState fromJson(Map<String, Object> m) {
		QuestState q = new QuestState();
		q.id = Json.str(m, "id", "");
		q.uid = Json.num(m, "uid", 0);
		q.accepted = Json.num(m, "accepted", 0);
		q.target = array(Json.arr(m, "target"));
		q.progress = array(Json.arr(m, "progress"));
		q.partner = m.containsKey("partner") ? array(Json.arr(m, "partner")) : new double[q.target.length];
		if (q.progress.length != q.target.length) {
			q.progress = java.util.Arrays.copyOf(q.progress, q.target.length);
		}
		if (q.partner.length != q.target.length) {
			q.partner = java.util.Arrays.copyOf(q.partner, q.target.length);
		}
		q.done = Json.bool(m, "done", false);
		q.doneAt = Json.num(m, "doneAt", 0);
		for (Object o : Json.arr(m, "seen")) {
			q.seen.add(String.valueOf(o));
		}
		q.swaps = (int) Json.num(m, "swaps", 0);
		q.pinned = Json.bool(m, "pinned", false);
		if (m.containsKey("goals")) {
			List<Goal> goals = new ArrayList<>();
			for (Object o : Json.arr(m, "goals")) {
				@SuppressWarnings("unchecked")
				Goal g = o instanceof Map ? Goal.fromJson((Map<String, Object>) o) : null;
				if (g == null) {
					// from another version: it is fitted afresh when the save is opened
					return q;
				}
				goals.add(g);
			}
			q.fitted = goals;
			q.fittedFor = Json.str(m, "for", "");
		}
		return q;
	}

	private static List<Object> list(double[] values) {
		List<Object> out = new ArrayList<>(values.length);
		for (double v : values) {
			out.add(v);
		}
		return out;
	}

	private static double[] array(List<Object> values) {
		double[] out = new double[values.size()];
		for (int i = 0; i < out.length; i++) {
			out[i] = values.get(i) instanceof Number n ? n.doubleValue() : 0;
		}
		return out;
	}
}
