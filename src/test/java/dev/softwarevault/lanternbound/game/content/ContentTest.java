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
			"hats", "rematch", "menu", "did", "letter", "melody", "race", "put", "colour",
			"post", "enclosed", "letterbook", "feel", "cam", "fx", "glow", "now", "air", "layer", "dark", "fly", "stroll", "bring", "loom", "fade", "lift", "critter");
	private static final Set<String> EFFECTS = Set.of("sparks", "ring", "poof", "hearts", "embers", "splash", "dust", "light", "frost", "grey", "moths", "notes", "leaves", "hunt");
	private static final Set<String> WILD = new java.util.HashSet<>();

	static {
		Wildlife.kinds().forEach(k -> WILD.add(k.id()));
	}

	/** The names in sounds.json, each in its quotes. */
	private static final String SOUNDS = sounds();
	private static final Set<String> TESTS = Set.of("flag", "level", "item", "glimmers", "quest", "questdone", "done", "chapter",
			"choice", "coop", "region", "slots", "lamps", "errand");
	/** Deed keys the game itself reports; anything else has to come from a "! deed" line in the story. */
	private static final List<String> ENGINE_DEEDS = List.of("kill:", "kill@", "elite@", "bounty:", "patrol@", "patrol+1@", "patrol+2@",
			"boss:", "loot:", "lamp@", "lamp:", "ghost:");

	private final Script script = Script.loadAll();
	private final Quests quests = QuestTable.build();
	private final List<String> problems = new ArrayList<>();

	/** How many words a place takes up from {@code from} on, counted from the front, or 0 when it isn't one. */
	private static String sounds() {
		try (java.io.InputStream in = ContentTest.class.getResourceAsStream("/assets/lanternbound/sounds.json")) {
			return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static int spot(String[] a, int from) {
		if (a[from].equals("hero") || Npcs.exists(a[from]) || Bosses.exists(a[from])) {
			return from + 1;
		}
		return a.length > from + 1 && a[from].matches("\\d+") && a[from + 1].matches("\\d+") ? from + 2 : 0;
	}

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
	private static final Set<String> VISION_COMMANDS = Set.of("image", "sound", "wait", "end", "now", "air", "layer", "dark");

	private void checkCommand(String where, Script.Cmd cmd) {
		String[] a = cmd.args();
		check(COMMANDS.contains(cmd.name()), where + ": unknown command !" + cmd.name());
		boolean vision = where.startsWith("vision_");
		if (vision) {
			check(VISION_COMMANDS.contains(cmd.name()), where + ": !" + cmd.name() + " can't be used inside a vision");
		} else {
			check(!Set.of("image", "now", "air", "layer", "dark").contains(cmd.name()), where + ": !" + cmd.name() + " only works inside a vision");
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
			case "did" -> check(a.length == 1 && a[0].contains(".") && questWants(a[0].replaceFirst("\\.", ":")),
					where + ": !did " + (a.length > 0 ? a[0] : "?") + " that no quest is waiting for");
			case "letter" -> check(a.length == 1 && script.has("letter_" + a[0]), where + ": !letter without a letter_ label");
			case "post" -> check(a.length == 0 || a.length == 1 && DailyPost.all().stream().anyMatch(l -> l.id().equals(a[0])), where + ": !post nobody writes that");
			case "melody" -> check(a.length == 1 && !cmd.target().isEmpty(), where + ": !melody TUNE -> LABEL");
			case "feel" -> check(a.length == 2 && Npcs.exists(a[0]) && Set.of("happy", "sad", "angry", "surprised", "worried").contains(a[1]), where + ": !feel WHO MOOD");
			case "cam" -> check(a.length == 0 || spot(a, 0) > 0 && (a.length == spot(a, 0) || a.length == spot(a, 0) + 1 && a[a.length - 1].matches("[01]?(\\.\\d+)?")),
					where + ": !cam WHO [MUCH] or !cam X Y [MUCH]");
			case "air" -> check(a.length == 1 && dev.softwarevault.lanternbound.game.scene.VisionScene.AIRS.contains(a[0]), where + ": !air KIND");
			case "layer" -> {
				check(a.length == 2, where + ": !layer NAME CHOICE");
				int ways = 0;
				for (List<Script.Line> lines : script.all().values()) {
					for (Script.Line l : lines) {
						if (l instanceof Script.Cmd c && c.name().equals("choice") && c.args()[0].equals(a[1])) {
							ways++;
							String sprite = "vision." + a[0] + "_" + c.args()[1];
							check(dev.softwarevault.lanternbound.game.gfx.Atlas.load().find(sprite) != null, where + ": no picture " + sprite);
						}
					}
				}
				check(ways > 1, where + ": nobody ever chooses " + a[1]);
			}
			case "fx" -> check(a.length > 1 && EFFECTS.contains(a[0]) && spot(a, 1) == a.length, where + ": !fx KIND WHO or !fx KIND X Y");
			case "glow" -> check(a.length >= 1 && a[0].matches("\\d+(\\.\\d+)?") && (a.length == 1 || a[1].matches("[0-9A-Fa-f]{6}")), where + ": !glow SECONDS [COLOUR]");
			case "loom" -> check(a.length >= 2 && a.length <= 4 && Bosses.exists(a[0]) && (a.length == 2 || a[1].matches("\\d+") && a[2].matches("\\d+"))
					&& (a.length == 3 || Set.of("idle", "wind", "act", "hungry", "hungryact", "hungrywind").contains(a[a.length - 1])), where + ": !loom BOSS X Y [POSE] or !loom BOSS POSE");
			case "critter" -> check((a.length == 1 || a.length == 3 && spot(a, 1) == 3) && WILD.contains(a[0]), where + ": !critter KIND [X Y]");
			case "sound" -> check(a.length >= 1 && SOUNDS.contains("\"" + a[0] + "\""), where + ": no such sound " + a[0]);
			case "lift" -> check(a.length == 2 && Npcs.exists(a[0]) && a[1].matches("\\d+"), where + ": !lift WHO PIXELS");
			case "fade" -> check(a.length >= 1 && Bosses.exists(a[0]) && (a.length == 1 || a.length == 2 && Set.of("up", "smoke").contains(a[1])), where + ": !fade BOSS [up|smoke]");
			case "race" -> check(a.length == 1 && Chases.exists(a[0]) && Chases.get(a[0]).kind() == Chases.Kind.RACE, where + ": !race with no such race");
			case "put", "stroll", "bring" -> check((a.length == 3 || a.length == 4 && cmd.name().equals("stroll") && a[3].matches("\\d+")) && Npcs.exists(a[0]) && a[1].matches("\\d+") && a[2].matches("\\d+"), where + ": !" + cmd.name() + " WHO X Y");
			case "colour" -> check(a.length == 2 && a[0].matches("\\d+") && a[1].matches("\\d+"), where + ": !colour X Y");
			case "deed" -> check(a.length >= 1 && questWants(a[0]), where + ": !deed " + (a.length > 0 ? a[0] : "?") + " that no quest is waiting for");
			case "travel" -> check(a.length >= 1 && Regions.exists(a[0]), where + ": !travel unknown region");
			case "boss" -> check(a.length == 1 && Bosses.exists(a[0]), where + ": !boss unknown boss");
			case "shop" -> check(a.length == 1 && Shops.exists(a[0]), where + ": !shop unknown shop");
			case "vision" -> check(a.length == 1 && script.has("vision_" + a[0]), where + ": !vision without a vision_ label");
			case "face", "emote", "walk", "hide", "show" -> check(a.length >= 1 && (Npcs.exists(a[0]) || cmd.name().equals("emote") && a[0].equals("hero")), where + ": unknown npc in !" + cmd.name());
			case "fly" -> {
				boolean ok = a.length > 2 && dev.softwarevault.lanternbound.game.entity.Fx.flies(a[0]);
				int from = !ok ? 0 : a[1].equals("sky") ? 2 : spot(a, 1);
				int to = from == 0 || from >= a.length ? 0 : a[from].equals("sky") ? from + 1 : spot(a, from);
				check(to > 0 && (a.length == to || a.length == to + 1 && a[to].matches("\\d(\\.\\d+)?")) && !(a[1].equals("sky") && a[from].equals("sky")),
						where + ": !fly WHAT FROM TO [SECONDS]");
			}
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
		for (Chases.Chase c : Chases.all()) {
			MapData m = MapData.load(c.region());
			for (String path : c.doors().isEmpty() ? List.of(c.path()) : List.of(c.path(), c.doors())) {
				int n = 1;
				while (hasPlace(m, path + n)) {
					wanted.add(path + n++);
				}
				check(n > 2, c.id() + ": " + path + " has fewer than two places in " + c.region());
			}
			check(script.has(c.label()), c.id() + ": missing label " + c.label());
			check(c.kind() != Chases.Kind.RACE || script.has(c.lost()), c.id() + ": missing label " + c.lost());
			check(m.things.stream().anyMatch(t -> t.type().equals("npc") && t.id().equals(c.who())), c.id() + ": " + c.who() + " isn't in " + c.region());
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
					case "board" -> check(t.extra().isEmpty() || script.has("board_" + id), id + ": nobody wrote what the board looks like before it can be read");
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

	private static boolean hasPlace(MapData m, String place) {
		return m.things.stream().anyMatch(t -> t.type().equals("place") && t.id().equals(place));
	}

	/** Every long story can be started, followed and finished: somebody is there for each part, and has words for it. */
	@Test
	void everyLongStoryHangsTogether() {
		Set<String> set = new HashSet<>();
		for (List<Script.Line> lines : script.all().values()) {
			for (Script.Line l : lines) {
				if (l instanceof Script.Cmd c && (c.name().equals("flag") || c.name().equals("did")) && c.args().length > 0) {
					set.add(c.args()[0]);
				}
			}
		}
		Set<String> parts = new HashSet<>();
		Set<String> flags = new HashSet<>();
		for (Sagas.Saga saga : Sagas.all()) {
			check(!saga.parts.isEmpty(), saga.id + ": a story without parts");
			check(!saga.title.isBlank() && !saga.teaser.isBlank() && !saga.ending.isBlank(), saga.id + ": something isn't written");
			check(!saga.big || saga.parts.size() >= 7, saga.id + ": that isn't a long story");
			for (Sagas.Part p : saga.parts) {
				check(quests.get(p.quest()) != null, saga.id + ": unknown quest " + p.quest());
				check(parts.add(p.quest()), saga.id + ": " + p.quest() + " is in two stories");
				check(!p.recap().isBlank(), saga.id + ": no recap for " + p.quest());
				if (saga.big) {
					check(script.has(p.label()), saga.id + ": no scene " + p.label() + " to start " + p.quest());
					check(starts(p.label(), p.quest()), saga.id + ": " + p.label() + " never hands out " + p.quest());
					standsIn(saga.id + "/" + p.quest(), p.region(), p.who());
					// the goose is off as soon as she has asked, so there is nobody to ask again
					check(p.who().isEmpty() || p.who().equals("goose") || script.has(p.label() + "_wait"), saga.id + ": no " + p.label() + "_wait for asking again");
					check(p.who().isEmpty() || !p.lead().isBlank(), saga.id + ": nobody says how to start " + p.quest());
					flags.addAll(List.of(p.when().split(",")));
				}
			}
			for (Sagas.Ask a : saga.asks) {
				check(saga.parts.stream().anyMatch(p -> p.quest().equals(a.quest())), saga.id + ": asks during " + a.quest() + ", which isn't one of its parts");
				check(script.has(a.label()), saga.id + ": no scene " + a.label());
				check(set.contains(a.flag()), saga.id + ": nothing ever sets " + a.flag());
				standsIn(saga.id + "/" + a.flag(), a.region(), a.who());
				flags.addAll(List.of(a.needs().split(",")));
			}
			check(set.contains(saga.over), saga.id + ": nothing ever sets " + saga.over);
			if (saga.big) {
				check(script.has(saga.endLabel()), saga.id + ": no last scene");
				check(Regions.exists(saga.endRegion), saga.id + ": ends nowhere");
				standsIn(saga.id + "/end", saga.endRegion, saga.endWho);
			}
		}
		for (String f : flags) {
			// ghosts report by themselves, and the chapters and the ending are set by the main story
			check(f.isEmpty() || set.contains(f) || f.startsWith("ghost.") || f.startsWith("done."), "a story waits for " + f + ", which nothing sets");
		}
		for (QuestDef q : quests.all()) {
			check(q.type != QuestDef.Type.TALE || parts.contains(q.id), q.id + ": a tale that isn't in any story");
		}
		finish();
	}

	/** The book in the menu has a page for every chapter and a face for every page. */
	@Test
	void theBookIsComplete() {
		var atlas = dev.softwarevault.lanternbound.game.gfx.Atlas.load();
		check(Recaps.count() == dev.softwarevault.lanternbound.game.story.Chapters.count(), "the book has " + Recaps.count() + " pages for "
				+ dev.softwarevault.lanternbound.game.story.Chapters.count() + " chapters");
		for (int i = 0; i < Recaps.count(); i++) {
			check(atlas.find("portrait." + Recaps.face(i) + ".neutral") != null, "no picture for chapter " + i);
		}
		for (Sagas.Saga saga : Sagas.big()) {
			for (Sagas.Part p : saga.parts) {
				check(atlas.find("portrait." + Sagas.face(saga, p) + ".happy") != null, saga.id + ": no picture for " + p.quest());
			}
		}
		for (Ghosts.Ghost g : Ghosts.all()) {
			check(g.lamps().size() == 3 && !g.quips().isEmpty(), g.id() + " has too little to say");
			check(dev.softwarevault.lanternbound.game.world.Props.exists(g.cold()) && dev.softwarevault.lanternbound.game.world.Props.exists(g.lit()), g.id() + ": unknown lamps");
			check(MapData.load(g.region()).things.stream().anyMatch(t -> t.type().equals("patrol")), g.id() + ": there are no patrols in " + g.region());
			check(quests.get(g.quest()).goals.stream().anyMatch(x -> x.kind == Goal.Kind.DEED && x.filter.equals("ghost:" + g.id())), g.id() + ": the quest doesn't wait for it");
		}
		finish();
	}

	private void standsIn(String where, String region, String who) {
		if (region.isEmpty() || who.isEmpty()) {
			return;
		}
		check(Regions.exists(region), where + ": unknown region " + region);
		check(MapData.load(region).things.stream().anyMatch(t -> t.type().equals("npc") && t.id().equals(who)), where + ": " + who + " isn't in " + region);
	}

	/** Whether a quest is handed out somewhere along the way from a label. */
	private boolean starts(String label, String quest) {
		Set<String> been = new HashSet<>();
		List<String> todo = new ArrayList<>(List.of(label));
		while (!todo.isEmpty()) {
			String at = todo.remove(todo.size() - 1);
			if (!script.has(at) || !been.add(at)) {
				continue;
			}
			for (Script.Line l : script.all().get(at)) {
				switch (l) {
					case Script.Cmd c -> {
						if (c.name().equals("quest") && c.args()[0].equals(quest)) {
							return true;
						}
						todo.add(c.target());
					}
					case Script.Jump go -> todo.add(go.target());
					case Script.Cond c -> todo.add(c.target());
					case Script.Say say -> say.options().forEach(o -> todo.add(o.target()));
				}
			}
		}
		return false;
	}

	/** Whatever stands in Wickby has to have a grey side, or it would give the game away. */
	@Test
	void everythingInWickbyCanBeGrey() {
		MapData m = MapData.load("wickby");
		var atlas = dev.softwarevault.lanternbound.game.gfx.Atlas.load();
		Set<String> props = new HashSet<>();
		m.props.forEach(p -> props.add(p.prop()));
		for (MapData.Thing t : m.things) {
			switch (t.type()) {
				case "propif" -> props.add(t.id());
				case "sign" -> props.add("sign");
				case "board" -> props.add("notice_board");
				case "npc" -> check(!t.target().contains("still:") || atlas.find("npc." + t.id() + "_still") != null || atlas.find("npc." + t.id() + "_still.d0") != null,
						"nobody has drawn " + t.id() + " in grey");
				default -> {
				}
			}
		}
		// the one is lit from the moment it stands there, and the other came with us
		props.removeAll(Set.of("great_lantern", "ferry"));
		for (String p : props) {
			check(atlas.find("p." + p + ".grey") != null || atlas.find("p." + p + ".grey.0") != null, "nobody has drawn the prop " + p + " in grey");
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
					} else if (l instanceof Script.Cmd c && c.name().equals("did") && c.args().length > 0) {
						storyDeeds.add(c.args()[0].replaceFirst("\\.", ":"));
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

	/** The daily post: every letter has words, whoever sends it has a face, and it can come at all. */
	@Test
	void everyLetterIsWrittenAndCanCome() {
		java.util.Set<String> written = new java.util.TreeSet<>();
		script.all().keySet().stream().filter(l -> l.startsWith("letter_post_")).forEach(written::add);
		java.util.Set<String> set = new java.util.HashSet<>();
		script.all().values().forEach(lines -> lines.forEach(l -> {
			if (l instanceof Script.Cmd c && c.name().equals("flag")) {
				set.add(c.args()[0]);
			}
		}));
		Bosses.all().forEach(b -> set.add("boss." + b.id()));
		for (DailyPost.Letter l : DailyPost.all()) {
			check(written.remove("letter_" + l.label()), "nobody has written " + l.label());
			check(l.face().isEmpty() || Npcs.exists(l.face()), l.id() + " is from somebody unknown");
			check(l.gift().isEmpty() || l.gift().equals("glimmers") || dev.softwarevault.lanternbound.game.data.Items.exists(l.gift()), l.id() + " comes with an unknown gift");
			check(l.gift().isEmpty() == (l.count() == 0), l.id() + " can't count");
			for (String f : l.when().split(",")) {
				check(f.isEmpty() || set.contains(f), l.id() + " waits for " + f + ", which never happens");
			}
			check(DailyPost.all().stream().filter(o -> o.id().equals(l.id())).count() == 1, l.id() + " is there twice");
		}
		check(written.isEmpty(), "nobody sends " + written);
		finish();
	}
}
