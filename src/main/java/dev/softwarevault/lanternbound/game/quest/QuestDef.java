package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A quest template. The quest tables build these once at startup. */
public final class QuestDef {
	public enum Type {
		/** Offered on a region's notice board, repeatable. */
		BOARD,
		/** Handed out by the story, once per save. */
		STORY,
		/** Only on co-op saves; both players' progress adds up. */
		COOP
	}

	public final String id;
	public final Type type;
	public final String region;
	public final Rank rank;
	public final String title;
	public final String giver;
	public final String text;
	public final List<Goal> goals;
	public final boolean anyOf;
	public final int exp;
	public final int glimmers;
	public final Map<String, Integer> items;
	public final String note;
	public final String requires;

	private QuestDef(Builder b) {
		this.id = b.id;
		this.type = b.type;
		this.region = b.region;
		this.rank = b.rank;
		this.title = b.title;
		this.giver = b.giver;
		this.text = b.text;
		this.goals = Collections.unmodifiableList(new ArrayList<>(b.goals));
		this.anyOf = b.anyOf;
		this.exp = b.exp >= 0 ? b.exp : b.rank.exp;
		this.glimmers = b.glimmers >= 0 ? b.glimmers : b.rank.glimmers;
		this.items = Collections.unmodifiableMap(new LinkedHashMap<>(b.items));
		this.note = b.note;
		this.requires = b.requires;
	}

	/**
	 * What sort of job this is, ignoring how much of it: "Farming XP anywhere", "kills in the
	 * Graveyard", "Revenant Horrors". Boards use it so two notices side by side don't ask
	 * for the same thing in different amounts.
	 */
	public String sort() {
		StringBuilder sb = new StringBuilder();
		for (Goal g : goals) {
			sb.append(g.kind).append(':').append(g.skill).append(':').append(g.filter).append(':')
					.append(g.islands).append(':').append(g.areas).append(anyOf ? '|' : '&');
		}
		return sb.toString();
	}

	public static Builder board(String id, String region, Rank rank, String title) {
		return new Builder(id, Type.BOARD, region, rank, title);
	}

	public static Builder story(String id, String region, Rank rank, String title) {
		return new Builder(id, Type.STORY, region, rank, title);
	}

	public static Builder coop(String id, String region, Rank rank, String title) {
		return new Builder(id, Type.COOP, region, rank, title);
	}

	public static final class Builder {
		private final String id;
		private final Type type;
		private final String region;
		private final Rank rank;
		private final String title;
		private String giver = "";
		private String text = "";
		private final List<Goal> goals = new ArrayList<>();
		private boolean anyOf;
		private int exp = -1;
		private int glimmers = -1;
		private final Map<String, Integer> items = new LinkedHashMap<>();
		private String note = "";
		private String requires = "";

		private Builder(String id, Type type, String region, Rank rank, String title) {
			this.id = id;
			this.type = type;
			this.region = region;
			this.rank = rank;
			this.title = title;
		}

		public Builder giver(String npc) {
			this.giver = npc;
			return this;
		}

		public Builder text(String flavor) {
			this.text = flavor;
			return this;
		}

		public Builder goal(Goal goal) {
			goals.add(goal);
			return this;
		}

		/** Any one of the listed goals finishes the quest (used to give players choices). */
		public Builder either(Goal... options) {
			anyOf = true;
			goals.addAll(List.of(options));
			return this;
		}

		public Builder exp(int exp) {
			this.exp = exp;
			return this;
		}

		public Builder glimmers(int glimmers) {
			this.glimmers = glimmers;
			return this;
		}

		public Builder item(String id, int count) {
			items.merge(id, count, Integer::sum);
			return this;
		}

		public Builder note(String note) {
			this.note = note;
			return this;
		}

		public Builder requires(String flag) {
			this.requires = flag;
			return this;
		}

		public QuestDef build() {
			if (goals.isEmpty()) {
				throw new IllegalStateException("quest " + id + " has no goals");
			}
			return new QuestDef(this);
		}
	}
}
