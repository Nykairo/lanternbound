package dev.softwarevault.lanternbound.game.content;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import dev.softwarevault.lanternbound.game.data.BossDef;
import dev.softwarevault.lanternbound.game.data.Bosses;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.RegionDef;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.data.Shops;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.Quests;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.Zones;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.world.MapData;

/** Checks that the story, maps, quests and data all agree with each other. */
class ContentTest {
	private static final Set<String> COMMANDS = Set.of("flag", "unflag", "chapter", "give", "take", "glimmers", "exp", "quest",
			"unlock", "slots", "choice", "travel", "boss", "sound", "music", "bark", "wait", "face", "heroface", "emote", "walk",
			"herowalk", "hide", "show", "shake", "title", "vision", "shop", "board", "patrol", "smith", "inn", "heal", "save",
			"retire", "refresh", "banner", "end", "image", "deed", "secret", "daily", "greet", "fest", "allowance",
			"hats", "rematch", "menu");
	private static final Set<String> TESTS = Set.of("flag", "level", "item", "glimmers", "quest", "questdone", "done", "chapter",
			"choice", "coop", "region", "slots", "lamps", "errand");
	/** Deed keys the game itself reports; anything else has to come from a "! deed" line in the story. */
	private static final List<String> ENGINE_DEEDS = List.of("kill:", "kill@", "elite@", "bounty:", "patrol@", "patrol+1@", "patrol+2@",
			"boss:", "loot:", "lamp@", "lamp:");

	private final Script script = Script.loadAll();
	private final Quests quests = QuestTable.build();
	private final List<String> problems = new ArrayList<>();

	private void check(boolean ok, String problem) {
		if (!ok) {
			problems.add(problem);
		}
	}

	private void finish() {
		if (!problems.isEmpty()) {
			fail(problems.size() + " problem(s):\n  " + String.join("\n  ", problems));
		}
	}

	@Test
	void storyLinesPointSomewhereReal() {
		for (Map.Entry<String, List<Script.Line>> e : script.all().entrySet()) {
			String where = e.getKey() + " (" + script.origin(e.getKey()) + ")";
			for (Script.Line line : e.getValue()) {
				switch (line) {
					case Script.Say say -> {
						String who = say.speaker();
						check(who.equals("~") || who.equals("hero") || who.equals("partner") || Npcs.exists(who),
								where + ": unknown speaker " + who);
						for (Script.Option o : say.options()) {
							check(script.has(o.target()), where + ": choice goes to missing label " + o.target());
						}
						check(!say.text().contains("\u2014") && !say.text().contains("\u2013"), where + ": dash in text");
					}
					case Script.Jump j -> check(script.has(j.target()), where + ": jump to missing label " + j.target());
					case Script.Cond c -> {
						check(TESTS.contains(c.test()), where + ": unknown condition " + c.test());
						check(script.has(c.target()), where + ": condition goes to missing label " + c.target());
						if (c.test().equals("quest") || c.test().equals("done") || c.test().equals("questdone") || c.test().equals("errand")) {
							check(quests.get(c.args()[0]) != null, where + ": unknown quest " + c.args()[0]);
						}
						if (c.test().equals("item")) {
							check(Items.exists(c.args()[0]), where + ": unknown item " + c.args()[0]);
						}
						if (c.test().equals("lamps")) {
							check(c.args().length >= 2 && Regions.exists(c.args()[0]), where + ": ?lamps MAP COUNT [KIND]");
						}
					}
					case Script.Cmd cmd -> checkCommand(where, cmd);
				}
			}
		}
		finish();
	}

	@Test
	void everySecretCanBeFound() {
		Map<String, Integer> placed = new java.util.HashMap<>();
		for (RegionDef r : Regions.all()) {
			String region = r.id();
			MapData m = MapData.load(region);
			for (MapData.Thing t : m.things) {
				if (t.type().equals("use") && t.target().startsWith("secret_")) {
					String id = t.target().substring("secret_".length());
					placed.merge(id, 1, Integer::sum);
					Secrets.Secret sec = Secrets.get(id);
					check(sec != null, region + ": a secret spot for an unknown secret " + id);
					check(sec == null || sec.region().equals(region), region + ": secret " + id + " belongs to " + (sec == null ? "?" : sec.region()));
					check(t.extra().endsWith("if:!secret." + id), region + ": secret spot " + id + " should go once it's found");
				}
			}
		}
		Map<String, String> actions = Map.of("bench", "secret_bench", "owl_hours", "secret_owl", "old_code", "secret_code",
				"dizzy", "secret_dizzy", "hundred", "secret_hundred");
		for (Secrets.Secret sec : Secrets.all()) {
			String label = sec.region().isEmpty() ? actions.get(sec.id()) : "secret_" + sec.id();
			check(label != null && script.has(label), "secret " + sec.id() + " has no scene");
			if (!sec.region().isEmpty()) {
				check(Regions.exists(sec.region()), "secret " + sec.id() + " is in an unknown place");
				check(placed.getOrDefault(sec.id(), 0) == 1, "secret " + sec.id() + " should be in its map exactly once");
			}
			if (label != null && script.has(label)) {
				boolean counts = script.all().get(label).stream()
						.anyMatch(l -> l instanceof Script.Cmd c && c.name().equals("secret") && c.args().length == 1 && c.args()[0].equals(sec.id()));
				check(counts, label + " never says ! secret " + sec.id());
			}
		}
		for (Secrets.Milestone m : Secrets.MILESTONES) {
			check(Items.exists(m.item()), "a milestone gives an unknown item " + m.item());
		}
		finish();
	}

	@Test
	void everyMayorHasAStandIn() {
		MapData vale = MapData.load("lanternvale");
		for (Mayors.Office o : Mayors.all()) {
			check(Npcs.exists(o.npc()), "no npc " + o.npc() + " for " + o.id());
			check(script.has("talk_" + o.npc()), "the stand-in " + o.npc() + " has nothing to say");
			boolean onStage = vale.things.stream().anyMatch(t -> t.type().equals("npc") && t.id().equals(o.npc())
					&& t.target().contains("if:mayor." + o.id()));
			check(onStage, o.npc() + " never takes the podium for " + o.id());
		}
		for (Festival f : Festival.values()) {
			check(quests.get(Festivities.first(f)) != null && quests.get(Festivities.again(f)) != null, "festival " + f.id + " has no notices");
		}
		finish();
	}

	/** Visions run on their own little host that only knows pictures, sounds and pauses. */
	private static final Set<String> VISION_COMMANDS = Set.of("image", "sound", "wait", "end");

	private void checkCommand(String where, Script.Cmd cmd) {
		String[] a = cmd.args();
		check(COMMANDS.contains(cmd.name()), where + ": unknown command !" + cmd.name());
		boolean vision = where.startsWith("vision_");
		if (vision) {
			check(VISION_COMMANDS.contains(cmd.name()), where + ": !" + cmd.name() + " can't be used inside a vision");
		} else {
			check(!cmd.name().equals("image"), where + ": !image only works inside a vision");
		}
		if (cmd.name().equals("image")) {
			check(a.length == 1 && dev.softwarevault.lanternbound.game.gfx.Atlas.load().find("vision." + a[0]) != null,
					where + ": no picture vision." + (a.length > 0 ? a[0] : "?"));
		}
		if (!cmd.target().isEmpty()) {
			check(script.has(cmd.target()), where + ": !" + cmd.name() + " continues at missing label " + cmd.target());
		}
		switch (cmd.name()) {
			case "give", "take" -> check(a.length >= 1 && (a[0].equals("glimmers") || Items.exists(a[0])), where + ": bad item in !" + cmd.name());
			case "quest" -> {
				QuestDef d = a.length == 1 ? quests.get(a[0]) : null;
				check(d != null, where + ": !quest with unknown quest " + String.join(" ", a));
				check(d == null || d.type == QuestDef.Type.STORY || d.type == QuestDef.Type.TALE, where + ": !quest should give story quests or tales only");
			}
			case "unlock" -> check(a.length == 1 && Regions.exists(a[0]), where + ": !unlock unknown region");
			case "deed" -> check(a.length >= 1 && questWants(a[0]), where + ": !deed " + (a.length > 0 ? a[0] : "?") + " that no quest is waiting for");
			case "travel" -> check(a.length >= 1 && Regions.exists(a[0]), where + ": !travel unknown region");
			case "boss" -> check(a.length == 1 && Bosses.exists(a[0]), where + ": !boss unknown boss");
			case "shop" -> check(a.length == 1 && Shops.exists(a[0]), where + ": !shop unknown shop");
			case "vision" -> check(a.length == 1 && script.has("vision_" + a[0]), where + ": !vision without a vision_ label");
			case "face", "emote", "walk", "hide", "show" -> check(a.length >= 1 && Npcs.exists(a[0]), where + ": unknown npc in !" + cmd.name());
			case "title" -> check(a.length >= 2, where + ": !title needs a title and a subtitle");
			case "choice" -> check(a.length == 2, where + ": !choice KEY VALUE");
			case "secret" -> check(a.length == 1 && Secrets.exists(a[0]), where + ": !secret with no such secret");
			case "daily" -> check(a.length == 1 && a[0].matches("[a-z_]+"), where + ": !daily KEY");
			case "hats" -> check(a.length == 0 || a.length == 1 && a[0].equals("mine"), where + ": !hats or !hats mine");
			case "rematch" -> check(a.length == 0, where + ": !rematch takes nothing");
			case "menu" -> {
				Set<String> tabs = new HashSet<>();
				for (dev.softwarevault.lanternbound.game.scene.MenuScene.Tab t : dev.softwarevault.lanternbound.game.scene.MenuScene.Tab.values()) {
					tabs.add(t.name().toLowerCase(java.util.Locale.ROOT));
				}
				check(a.length == 1 && tabs.contains(a[0]), where + ": !menu with no such tab");
			}
			case "chapter", "slots", "exp", "glimmers" -> {
				try {
					Long.parseLong(a[0]);
				} catch (RuntimeException e) {
					problems.add(where + ": !" + cmd.name() + " needs a number");
				}
			}
			default -> {
			}
		}
	}

	/** The version is written down in a few places people read; none of them may lag behind. */
	@Test
	void theVersionIsTheSameEverywhere() throws IOException {
		String props = Files.readString(Path.of("gradle.properties"));
		var m = java.util.regex.Pattern.compile("(?m)^mod_version=(\\S+)$").matcher(props);
		check(m.find(), "gradle.properties has no mod_version");
		String v = m.group(1);
		check(dev.softwarevault.lanternbound.game.scene.TitleScene.VERSION.equals(v), "the title screen says "
				+ dev.softwarevault.lanternbound.game.scene.TitleScene.VERSION + ", the build says " + v);
		String readme = Files.readString(Path.of("README.md"));
		for (String file : List.of("Lanternbound-" + v + "-Setup.exe", "Lanternbound-" + v + ".zip", "lanternbound-" + v + "+")) {
			check(readme.contains(file), "the README doesn't mention " + file);
		}
		check(Files.readString(Path.of("CHANGELOG.md")).startsWith("# Changelog\n\n## " + v + ":"), "the changelog doesn't start with " + v);
		finish();
	}

	@Test
	void mapsAreWiredUp() {
		Set<String> regions = new HashSet<>();
		for (RegionDef r : Regions.all()) {
			regions.add(r.id());
		}
		for (RegionDef r : Regions.rooms()) {
			regions.add(r.id());
			check(Regions.all().stream().anyMatch(x -> x.id().equals(r.shownAs())), r.id() + ": a room has to be inside a region");
		}
		// spots the code itself puts things on; each has to be somewhere, and only once
		Set<String> wanted = new HashSet<>(Set.of("statue", "graves", "party", "balloons1", "balloons2", "basket", "shelf1", "shelf2", "shelf3"));
		for (int i = 1; i <= Graves.KEPT; i++) {
			wanted.add("grave" + i);
		}
		for (int i = 1; i <= Birthday.MAX_GUESTS; i++) {
			wanted.add("guest" + i);
		}
		Set<String> places = new HashSet<>();
		for (String id : regions) {
			MapData m = MapData.load(id);
			check(m.spawns.containsKey("start"), id + ": no start spawn");
			for (MapData.Thing t : m.things) {
				switch (t.type()) {
					case "place" -> {
						check(wanted.contains(t.id()), id + ": nothing ever stands on place " + t.id());
						check(places.add(t.id()), id + ": place " + t.id() + " is there twice");
						check(t.x() >= 0 && t.y() >= 0 && t.x() < m.width && t.y() < m.height, id + ": place " + t.id() + " is off the map");
					}
					case "npc" -> {
						check(Npcs.exists(t.id()), id + ": unknown npc " + t.id());
						boolean talk = script.has("talk_" + t.id()) || script.has("talk_" + t.id() + "_" + id);
						check(talk, id + ": nobody wrote anything for " + t.id() + " to say");
					}
					case "exit" -> {
						check(regions.contains(t.target()), id + ": exit to unknown region " + t.target());
						if (regions.contains(t.target())) {
							check(MapData.load(t.target()).spawns.containsKey(t.extra()), id + ": exit lands on missing spawn " + t.target() + "/" + t.extra());
							check(script.has("locked_" + t.target()), id + ": no locked_" + t.target() + " label");
						}
					}
					case "trigger" -> check(script.has(t.target()), id + ": trigger " + t.id() + " runs missing label " + t.target());
					case "use" -> check(script.has(t.target()), id + ": " + t.id() + " runs missing label " + t.target());
					case "lamp" -> check(dev.softwarevault.lanternbound.game.world.Lamps.exists(t.target()), id + ": lamp " + t.id() + " of unknown kind " + t.target());
					case "propif" -> check(dev.softwarevault.lanternbound.game.world.Props.exists(t.id()), id + ": unknown prop " + t.id());
					case "chest" -> check(t.target().equals("glimmers") || Items.exists(t.target()), id + ": chest with unknown item " + t.target());
					default -> {
					}
				}
			}
		}
		for (String p : wanted) {
			check(places.contains(p), "no map has a place for " + p);
		}
		finish();
	}

	@Test
	void questsAndBossesMakeSense() {
		for (QuestDef q : quests.all()) {
			check(Regions.exists(q.region), q.id + ": unknown region " + q.region);
			check(q.giver.isEmpty() || Npcs.exists(q.giver), q.id + ": unknown giver " + q.giver);
			check(!q.title.contains("\u2014") && !q.text.contains("\u2014"), q.id + ": dash in text");
			for (var e : q.items.entrySet()) {
				check(Items.exists(e.getKey()), q.id + ": unknown reward item " + e.getKey());
			}
			check(q.goals.size() <= 4, q.id + ": more goals than a notice can show");
			for (Goal g : q.goals) {
				// a misspelt zone would make a quest impossible, so every name must be one we know
				for (String zone : g.areas) {
					check(Zones.known(zone), q.id + ": unknown zone " + zone);
				}
				if (g.kind == Goal.Kind.EXPLORE && !g.islands.isEmpty()) {
					int places = Zones.of(g.islands.iterator().next()).size();
					check(g.amount <= places * 0.85, q.id + ": asks for " + (int) g.amount + " of only " + places + " places");
				}
				check(!g.describe(g.target(Goal.FALLBACK_LEVEL)).contains("null"), q.id + ": goal text has a hole in it");
				check(!g.describe(-1).contains("null"), q.id + ": goal text has a hole in it");
			}
			for (Goal g : q.goals) {
				if (g.kind == Goal.Kind.DEED) {
					String key = g.filter;
					boolean engine = key.equals("kill") || key.equals("patrol") || key.equals("boss");
					for (String prefix : ENGINE_DEEDS) {
						engine |= key.startsWith(prefix);
					}
					check(engine || storyDeeds().contains(key), q.id + ": waits for deed " + key + " that nothing ever does");
					if (key.startsWith("bounty:")) {
						check(dev.softwarevault.lanternbound.game.data.Bounties.exists(key.substring(7)), q.id + ": unknown bounty " + key);
					}
					if (key.startsWith("boss:")) {
						check(Bosses.exists(key.substring(5)), q.id + ": unknown boss " + key);
					}
					if (key.startsWith("loot:")) {
						check(Items.exists(key.substring(5)), q.id + ": unknown loot " + key);
					}
					if (key.startsWith("kill:")) {
						check(exists(key.substring(5)), q.id + ": unknown foe " + key);
					}
					int at = key.indexOf('@');
					if (at > 0) {
						check(Regions.exists(key.substring(at + 1)), q.id + ": unknown place in " + key);
					}
				}
			}
			if (q.type == QuestDef.Type.STORY || q.type == QuestDef.Type.TALE) {
				boolean given = false;
				for (List<Script.Line> lines : script.all().values()) {
					for (Script.Line l : lines) {
						given |= l instanceof Script.Cmd c && c.name().equals("quest") && c.args()[0].equals(q.id);
					}
				}
				check(given, q.id + ": story quest or tale that nobody hands out");
			}
		}
		for (RegionDef r : Regions.all()) {
			boolean board = MapData.load(r.id()).things.stream().anyMatch(t -> t.type().equals("board"));
			check(!board || !quests.boardQuests(r.id()).isEmpty(), r.id() + ": a notice board with no quests on it");
			for (String foe : r.foes()) {
				check(exists(foe), r.id() + ": unknown foe " + foe);
			}
			check(r.elite().isEmpty() || exists(r.elite()), r.id() + ": unknown elite " + r.elite());
		}
		for (BossDef b : Bosses.all()) {
			check(Regions.exists(b.region()), b.id() + ": unknown region");
			check(script.has(b.id() + "_after") || b.id().isEmpty(), b.id() + ": no " + b.id() + "_after label");
			for (BossDef.Stage s : b.stages()) {
				for (BossDef.Move m : s.moves()) {
					if (m.kind() == BossDef.Move.Kind.SUMMON) {
						check(exists(m.extra()), b.id() + ": summons unknown foe " + m.extra());
					}
				}
			}
		}
		for (Shops.Shop s : Shops.all()) {
			for (String item : s.stock()) {
				check(Items.exists(item) && Items.get(item).price() > 0, s.id() + ": sells " + item + " which has no price");
			}
		}
		finish();
	}

	private Set<String> storyDeeds;

	/** Every key a "! deed" line in the story can report. */
	private Set<String> storyDeeds() {
		if (storyDeeds == null) {
			storyDeeds = new HashSet<>();
			for (List<Script.Line> lines : script.all().values()) {
				for (Script.Line l : lines) {
					if (l instanceof Script.Cmd c && c.name().equals("deed") && c.args().length > 0) {
						storyDeeds.add(c.args()[0]);
					}
				}
			}
		}
		return storyDeeds;
	}

	private boolean questWants(String key) {
		for (QuestDef q : quests.all()) {
			for (Goal g : q.goals) {
				if (g.kind == Goal.Kind.DEED && key.equals(g.filter)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean exists(String foe) {
		try {
			return Enemies.get(foe) != null;
		} catch (RuntimeException e) {
			return false;
		}
	}

	@Test
	void noTypographicDashesAnywhere() throws IOException {
		Path root = Path.of("src");
		if (!Files.isDirectory(root)) {
			return;
		}
		try (Stream<Path> files = Files.walk(root)) {
			for (Path p : (Iterable<Path>) files.filter(Files::isRegularFile)
					.filter(f -> f.toString().endsWith(".java") || f.toString().endsWith(".txt") || f.toString().endsWith(".json"))::iterator) {
				String text = Files.readString(p, StandardCharsets.UTF_8);
				check(!text.contains("\u2014") && !text.contains("\u2013"), p + ": contains a long dash");
			}
		}
		finish();
		assertTrue(problems.isEmpty());
	}
}
