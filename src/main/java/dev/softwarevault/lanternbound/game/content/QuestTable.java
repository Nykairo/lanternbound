package dev.softwarevault.lanternbound.game.content;

import dev.softwarevault.lanternbound.game.quest.Quests;

public final class QuestTable {
	private QuestTable() {
	}

	public static Quests build() {
		return new Quests();
	}
}
