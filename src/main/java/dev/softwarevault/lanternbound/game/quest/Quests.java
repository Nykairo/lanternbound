package dev.softwarevault.lanternbound.game.quest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Every quest template in the game, by id. */
public final class Quests {
	private final Map<String, QuestDef> byId = new LinkedHashMap<>();
	private final Map<String, List<QuestDef>> boardByRegion = new LinkedHashMap<>();
	private final List<QuestDef> coop = new ArrayList<>();

	public void add(QuestDef def) {
		if (byId.put(def.id, def) != null) {
			throw new IllegalStateException("duplicate quest id " + def.id);
		}
		if (def.type == QuestDef.Type.BOARD) {
			boardByRegion.computeIfAbsent(def.region, r -> new ArrayList<>()).add(def);
		} else if (def.type == QuestDef.Type.COOP) {
			coop.add(def);
		}
	}

	public QuestDef get(String id) {
		return byId.get(id);
	}

	public List<QuestDef> boardQuests(String region) {
		return boardByRegion.getOrDefault(region, List.of());
	}

	public List<QuestDef> coopQuests() {
		return coop;
	}

	public Collection<QuestDef> all() {
		return byId.values();
	}
}
