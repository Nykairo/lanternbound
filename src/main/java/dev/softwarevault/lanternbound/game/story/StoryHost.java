package dev.softwarevault.lanternbound.game.story;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.arena.BossArena;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.DailyPost;
import dev.softwarevault.lanternbound.game.content.Festivities;
import dev.softwarevault.lanternbound.game.content.Mayors;
import dev.softwarevault.lanternbound.game.content.Sagas;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.content.Wildlife;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Animal;
import dev.softwarevault.lanternbound.game.entity.Apparition;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.BoardScene;
import dev.softwarevault.lanternbound.game.scene.BookScene;
import dev.softwarevault.lanternbound.game.scene.HatScene;
import dev.softwarevault.lanternbound.game.scene.LetterScene;
import dev.softwarevault.lanternbound.game.scene.MelodyScene;
import dev.softwarevault.lanternbound.game.scene.MenuScene;
import dev.softwarevault.lanternbound.game.scene.PatrolMenuScene;
import dev.softwarevault.lanternbound.game.scene.RematchScene;
import dev.softwarevault.lanternbound.game.scene.RetireScene;
import dev.softwarevault.lanternbound.game.scene.ShopScene;
import dev.softwarevault.lanternbound.game.scene.SmithScene;
import dev.softwarevault.lanternbound.game.scene.TitleCardScene;
import dev.softwarevault.lanternbound.game.scene.VisionScene;
import dev.softwarevault.lanternbound.game.scene.WorldScene;
import dev.softwarevault.lanternbound.game.skyblock.Election;
import dev.softwarevault.lanternbound.game.skyblock.Festival;
import dev.softwarevault.lanternbound.game.skyblock.SkyCalendar;
import dev.softwarevault.lanternbound.game.world.Level;

/** Carries out story commands and answers story conditions against the current save. */
public final class StoryHost implements ScriptRunner.Host, Sagas.Flags {
	private final Game game;
	private final WorldScene world;
	private BooleanSupplier waitUntil;
	private Runnable giveUp;
	private float waitTimer;
	private float waitLimit;

	public StoryHost(Game game, WorldScene world) {
		this.game = game;
		this.world = world;
	}

	private SaveGame save() {
		return game.save();
	}

	/**
	 * A story flag on this save. A co-op partner's flags never count here: each save plays
	 * its own story, and borrowing a friend's beaten boss would skip the scene after it.
	 */
	public boolean flag(String name) {
		SaveGame s = save();
		if (s == null) {
			return false;
		}
		int dot = name.indexOf('.');
		if (dot > 0) {
			String rest = name.substring(dot + 1);
			switch (name.substring(0, dot)) {
				case "mayor" -> {
					return mayor(rest);
				}
				case "perk" -> {
					return game.core.perk().name().toLowerCase(Locale.ROOT).equals(rest);
				}
				case "fest" -> {
					return festival(rest);
				}
				case "daily" -> {
					return String.valueOf(game.day()).equals(s.world.marks.get(name));
				}
				default -> {
				}
			}
		}
		return s.world.flags.contains(name);
	}

	// --- things that come from the sky rather than the save: the mayor and the calendar ---

	/**
	 * "known", "new" (not greeted yet this year), "voting" (an election is open up there), "off"
	 * (mayor news switched off in the settings), or the id of whoever is in office, like "diana".
	 */
	private boolean mayor(String what) {
		if (what.equals("off")) {
			return !game.settings().mayorNews;
		}
		Election e = game.core.election();
		if (e == null) {
			return false;
		}
		return switch (what) {
			case "known" -> true;
			case "new" -> !String.valueOf(e.year()).equals(save().world.marks.get("mayor.met"));
			case "voting" -> !e.candidates().isEmpty();
			default -> Mayors.of(e).id().equals(what);
		};
	}

	/** "any", "open" (a notice not yet taken), or a festival id like "spooky". */
	private boolean festival(String what) {
		List<Festival> on = Festival.active(game.now(), ZoneId.systemDefault());
		return switch (what) {
			case "any" -> !on.isEmpty();
			case "open" -> openFestival() != null;
			default -> {
				Festival f = Festival.byId(what);
				yield f != null && on.contains(f);
			}
		};
	}

	/** The first festival on right now whose notice hasn't been taken this time round. */
	public Festival openFestival() {
		SaveGame s = save();
		for (Festival f : Festival.active(game.now(), ZoneId.systemDefault())) {
			String occ = f.occurrence(game.now(), ZoneId.systemDefault());
			boolean taking = s.quests.isActive(Festivities.first(f)) || s.quests.isActive(Festivities.again(f));
			if (!taking && !occ.equals(s.world.marks.get("fest." + f.id))) {
				return f;
			}
		}
		return null;
	}

	/** "a,!b,c" style lists: every entry must hold. "quest.ID" holds while that quest is open. */
	@Override
	public boolean allFlags(String list) {
		for (String part : list.split(",")) {
			if (part.isEmpty()) {
				continue;
			}
			boolean neg = part.startsWith("!");
			String name = neg ? part.substring(1) : part;
			boolean holds = name.startsWith("quest.") ? questOpen(name.substring(6)) : flag(name);
			if (holds == neg) {
				return false;
			}
		}
		return true;
	}

	private boolean questOpen(String id) {
		SaveGame s = save();
		return s != null && s.quests.isActive(id);
	}

	public void setFlag(String name) {
		save().world.flags.add(name);
		game.core.markDirty();
	}

	// --- waiting ----------------------------------------------------------------------

	/** Called by the dialog scene each tick; true once whatever we're waiting for is done. */
	public boolean waitDone(float dt) {
		if (waitTimer > 0) {
			waitTimer -= dt;
			return waitTimer <= 0;
		}
		if (waitUntil != null) {
			waitLimit -= dt;
			if (!waitUntil.getAsBoolean() && waitLimit > 0) {
				return false;
			}
			if (waitLimit <= 0 && giveUp != null) {
				// something was in the way; don't leave the cutscene hanging
				giveUp.run();
			}
			waitUntil = null;
			giveUp = null;
			return true;
		}
		return true;
	}

	// --- has somebody got news? ---------------------------------------------------------

	/** Commands that move a story along. A talk that reaches one of them is worth a '!'. */
	private static final Set<String> NEWS = Set.of("quest", "flag", "unflag", "give", "take", "unlock", "boss", "chapter",
			"deed", "did", "choice", "travel", "slots", "glimmers", "hide", "fest", "daily", "secret", "greet", "allowance");

	/**
	 * Whether talking from this label on would move anything along. It follows the script's
	 * checks and jumps without running any of it, and looks down every answer of a choice.
	 */
	public boolean hasNews(String label) {
		return news(label, new HashSet<>(), 0);
	}

	private boolean news(String label, Set<String> seen, int depth) {
		if (depth > 16 || !seen.add(label) || !game.script().has(label)) {
			return false;
		}
		for (Script.Line line : game.script().label(label)) {
			switch (line) {
				case Script.Cond c -> {
					if (test(c.test(), c.args()) != c.negate()) {
						return news(c.target(), seen, depth + 1);
					}
				}
				case Script.Jump j -> {
					return news(j.target(), seen, depth + 1);
				}
				case Script.Cmd c -> {
					if (c.name().equals("end")) {
						return false;
					}
					if (NEWS.contains(c.name())) {
						return true;
					}
				}
				case Script.Say say -> {
					for (Script.Option o : say.options()) {
						if (news(o.target(), seen, depth + 1)) {
							return true;
						}
					}
					if (!say.options().isEmpty()) {
						return false;
					}
				}
			}
		}
		return false;
	}

	// --- conditions -------------------------------------------------------------------

	@Override
	public boolean test(String test, String[] a) {
		SaveGame s = save();
		return switch (test) {
			case "flag" -> flag(a[0]);
			case "level" -> s.hero.level >= Integer.parseInt(a[0]);
			case "item" -> s.hero.count(a[0]) >= (a.length > 1 ? Integer.parseInt(a[1]) : 1);
			case "glimmers" -> s.hero.glimmers >= Long.parseLong(a[0]);
			case "quest" -> s.quests.isActive(a[0]);
			// an errand: the quest is open and this part of it hasn't happened yet
			case "errand" -> s.quests.isActive(a[0]) && !flag(a[1]);
			case "questdone" -> {
				var q = s.quests.byId(a[0]);
				yield q != null && q.done;
			}
			case "done" -> flag("done." + a[0]) || s.quests.hasCompleted(a[0]);
			case "chapter" -> s.world.chapter >= Integer.parseInt(a[0]);
			case "choice" -> a[1].equals(s.world.choices.get(a[0]));
			case "coop" -> s.coop != null;
			case "region" -> world.level() != null && world.level().map.id.equals(a[0]);
			case "slots" -> s.quests.hasFreeSlot(game.core.quests);
			case "lamps" -> lamps(a[0], a.length > 2 ? a[2] : "") >= Integer.parseInt(a[1]);
			default -> throw new IllegalStateException("unknown story condition " + test);
		};
	}

	/** How many lamps of a map are lit, optionally only those of one kind (star, brazier, note...). */
	public int lamps(String map, String kind) {
		SaveGame s = save();
		if (s == null) {
			return 0;
		}
		String prefix = "lamp." + map + "." + (kind.isEmpty() ? "" : kind + ".");
		int n = 0;
		for (String f : s.world.flags) {
			if (f.startsWith(prefix)) {
				n++;
			}
		}
		return n;
	}

	/** What the hero knows somebody as, which can change as the story goes on. */
	public static String nameOf(SaveGame s, String who) {
		return switch (who) {
			case "sun" -> sunName(s);
			// nobody had called her anything for nine years
			case "goose" -> s != null && s.world.flags.contains("goose.named") ? "Duchess" : "Goose";
			default -> Npcs.exists(who) ? Npcs.get(who).name() : who.replace('_', ' ');
		};
	}

	/** The name the hero gave the sun, once there was a sun to name. */
	public static String sunName(SaveGame s) {
		String n = s == null ? null : s.world.choices.get("sun");
		return n == null || n.isEmpty() ? "Sunny" : n;
	}

	@Override
	public String expand(String text) {
		SaveGame s = save();
		String partner = s != null && s.coop != null && !s.coop.partnerName.isEmpty() ? s.coop.partner.name : "";
		String out = text.replace("{hero}", s == null ? "Wren" : s.hero.name)
				.replace("{sun}", sunName(s))
				.replace("{partner}", partner)
				.replace("{skyfolk}", game.core.platform.accountName());
		if (out.indexOf('{') >= 0) {
			out = expandSky(out);
		}
		if (out.contains("{key:")) {
			for (dev.softwarevault.lanternbound.game.input.Input.Button b : dev.softwarevault.lanternbound.game.input.Input.Button.values()) {
				out = out.replace("{key:" + b.name().toLowerCase(java.util.Locale.ROOT) + "}", "{gold}" + game.input().key(b) + "{/}");
			}
		}
		return out;
	}

	/** Names and dates from SkyBlock: who is mayor, what the perk is, what day it is up there. */
	private String expandSky(String text) {
		Election e = game.core.election();
		Mayors.Office acting = game.core.office();
		String out = text.replace("{skydate}", SkyCalendar.at(game.now()).label());
		if (e != null) {
			out = out.replace("{mayor}", e.name())
					.replace("{minister}", e.minister().isEmpty() ? "nobody in particular" : e.minister())
					.replace("{ministerperk}", e.ministerPerk().isEmpty() ? "nothing much" : e.ministerPerk())
					.replace("{candidates}", list(e.candidates()))
					.replace("{nextshift}", SkyCalendar.until(game.now(), Mayors.nextShift(e, game.now())));
		}
		if (acting != null) {
			String guest = acting.id().substring(0, 1).toUpperCase(Locale.ROOT) + acting.id().substring(1);
			out = out.replace("{perk}", acting.title()).replace("{perktext}", acting.text()).replace("{guest}", guest);
		}
		Festival f = openFestival();
		if (f == null) {
			List<Festival> on = Festival.active(game.now(), ZoneId.systemDefault());
			f = on.isEmpty() ? null : on.get(0);
		}
		if (f != null) {
			out = out.replace("{festival}", f.title);
		}
		return out;
	}

	/** "A", "A and B", "A, B and C". */
	private static String list(List<String> names) {
		if (names.isEmpty()) {
			return "nobody yet";
		}
		if (names.size() == 1) {
			return names.get(0);
		}
		return String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.get(names.size() - 1);
	}

	// --- commands ---------------------------------------------------------------------

	@Override
	public boolean command(ScriptRunner runner, Script.Cmd cmd) {
		String[] a = cmd.args();
		SaveGame s = save();
		Level level = world.level();
		switch (cmd.name()) {
			case "flag" -> setFlag(a[0]);
			case "unflag" -> s.world.flags.remove(a[0]);
			case "chapter" -> s.world.chapter = Math.max(s.world.chapter, Integer.parseInt(a[0]));
			case "give" -> {
				hand(level, a[0], a.length > 1 ? Integer.parseInt(a[1]) : 1);
			}
			case "take" -> game.giveItem(a[0], -(a.length > 1 ? Integer.parseInt(a[1]) : 1));
			case "glimmers" -> game.giveItem("glimmers", Integer.parseInt(a[0]));
			case "allowance" -> {
				// a little something that grows with the hero, for the daily gifts by the town hall
				int n = 30 + s.hero.level * 6;
				game.giveItem("glimmers", n);
				game.audio().play("coin", 0.6f, 1f);
				if (level != null && level.hero != null) {
					level.fx.text(level.hero.x, level.hero.y - 26, "+" + n + " glimmers", 0xFFFFE07A, 1.6f);
				}
			}
			case "exp" -> {
				int levels = game.giveExp(Long.parseLong(a[0]));
				if (levels > 0) {
					game.audio().play("level_up", 0.7f, 1f);
				}
			}
			case "quest" -> {
				QuestDef def = game.core.quests.get(a[0]);
				if (def != null && !s.quests.isActive(def.id) && !flag("done." + def.id) && !s.quests.hasCompleted(def.id)) {
					s.quests.accept(def, game.core.sky(), game.now());
					game.core.locateNow();
					game.audio().play("quest_new", 0.6f, 1f);
					world.banner(def.type == QuestDef.Type.TALE ? "New tale" : "New story quest", def.title);
				}
			}
			case "unlock" -> {
				s.world.unlocked.add(a[0]);
				setFlag("unlock." + a[0]);
				if (Regions.exists(a[0])) {
					world.banner("New place on your map", Regions.get(a[0]).name());
					game.audio().play("unlock", 0.6f, 1f);
				}
			}
			case "slots" -> s.quests.slots = Math.max(s.quests.slots, Integer.parseInt(a[0]));
			case "deed" -> game.core.deed(a.length > 1 ? Integer.parseInt(a[1]) : 1, a[0]);
			case "did" -> {
				// a part of a long story: remembered as a flag, and reported to whichever quest waits for it
				setFlag(a[0]);
				game.core.deed(1, a[0].replaceFirst("\\.", ":"));
			}
			case "choice" -> s.world.choices.put(a[0], a[1]);
			case "letter" -> {
				game.push(new LetterScene(game, a[0]));
				waitFor(() -> game.find(LetterScene.class) == null, 900f, null);
				return true;
			}
			case "post" -> {
				// today's letter, or a certain one, and whatever is in the envelope with it
				DailyPost.Letter l = a.length > 0 ? DailyPost.get(a[0]) : DailyPost.today(s, this, game.day());
				if (l == null) {
					return false;
				}
				DailyPost.keep(s, l);
				s.world.marks.put("daily.post", String.valueOf(game.day()));
				game.core.markDirty();
				world.refreshNpcs();
				game.push(new LetterScene(game, l.label()));
				waitFor(() -> game.find(LetterScene.class) == null, 900f, null);
				return true;
			}
			case "enclosed" -> {
				// what came with the letter that has just been read
				List<DailyPost.Letter> had = DailyPost.read(s);
				DailyPost.Letter l = had.isEmpty() ? null : had.get(had.size() - 1);
				if (l != null && !l.gift().isEmpty()) {
					hand(level, l.gift(), l.count());
				}
			}
			case "letterbook" -> {
				List<BookScene.Page> pages = new ArrayList<>();
				for (DailyPost.Letter l : DailyPost.read(s)) {
					String face = l.face().isEmpty() ? "" : "portrait." + l.face() + ".neutral";
					pages.add(new BookScene.Page(l.from(), String.join("\n\n", LetterScene.words(game, l.label())), false, face));
				}
				if (!pages.isEmpty()) {
					game.push(new BookScene(game, "Your letters", pages));
				}
			}
			case "melody" -> {
				String then = cmd.target();
				runner.stop();
				game.push(new MelodyScene(game, () -> world.afterTravel(then)));
				return false;
			}
			case "race" -> {
				runner.stop();
				world.race(a[0]);
				return false;
			}
			case "travel" -> {
				String after = cmd.target();
				runner.stop();
				world.travel(a[0], a.length > 1 ? a[1] : "start");
				if (!after.isEmpty()) {
					world.afterTravel(after);
				}
				return false;
			}
			case "boss" -> {
				runner.stop();
				// the second time the two of them know each other, and it needs no long scene any more
				setFlag("seen." + a[0]);
				world.startArena(new BossArena(a[0], cmd.target()));
				return false;
			}
			case "sound" -> game.audio().play(a[0], a.length > 1 ? Float.parseFloat(a[1]) : 0.8f, 1f);
			case "music" -> game.music(a[0].equals("none") ? null : a[0]);
			case "bark" -> game.audio().play("bark_" + a[0] + "_" + a[1], 0.9f, 1f);
			case "wait" -> {
				waitTimer = Float.parseFloat(a[0]);
				return true;
			}
			case "face" -> {
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					if (a[1].equals("hero")) {
						npc.face(level.hero);
					} else {
						npc.facing = dir(a[1]);
					}
				}
			}
			case "heroface" -> {
				if (a[0].equals("npc")) {
					Npc npc = level.npc(a[1]);
					if (npc != null) {
						level.hero.facing = Actor.facingOf(npc.x - level.hero.x, npc.y - level.hero.y, level.hero.facing);
					}
				} else {
					level.hero.facing = dir(a[0]);
				}
			}
			case "emote" -> {
				if (a[0].equals("hero")) {
					level.hero.emote(a[1], 1.6f);
					game.audio().play("emote", 0.5f, 1.1f);
				}
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					npc.emote(a[1], 1.6f);
					game.audio().play("emote", 0.5f, 1f);
				}
			}
			case "walk" -> {
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					npc.hidden = false;
					float tx = Integer.parseInt(a[1]) * Level.T + Level.T / 2f;
					float ty = Integer.parseInt(a[2]) * Level.T + Level.T - 2;
					npc.walkTo(tx, ty);
					waitFor(() -> !npc.walking(), 10f, () -> {
						npc.x = npc.prevX = tx;
						npc.y = npc.prevY = ty;
					});
					return true;
				}
			}
			case "stroll" -> {
				// off they go, and the talk goes on in the meantime
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					npc.hidden = false;
					npc.walkTo(Integer.parseInt(a[1]) * Level.T + Level.T / 2f, Integer.parseInt(a[2]) * Level.T + Level.T - 2, a.length > 3 ? Float.parseFloat(a[3]) : 52);
				}
			}
			case "feel" -> {
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					npc.feel(a[1]);
				}
			}
			case "cam" -> {
				// over to somebody, or to a tile; with nothing at all it goes back to whoever is talking
				if (a.length == 0) {
					world.camera = null;
					level.lookAt(level.hero.x, level.hero.y, 0);
				} else {
					float[] p = spot(level, a, 0);
					float much = a.length > p[2] ? Float.parseFloat(a[(int) p[2]]) : 0.85f;
					Apparition big = level.apparition(a[0]);
					world.camera = new float[] {p[0], big != null ? big.middle(level) : p[1], much};
				}
			}
			case "fx" -> {
				float[] p = spot(level, a, 1);
				effect(level, a[0], p[0], p[1]);
			}
			case "fly" -> {
				// fly WHAT FROM TO [SECONDS]; the sky is a place too, high above the other end
				boolean down = a[1].equals("sky");
				float[] from = down ? null : spot(level, a, 1);
				int next = down ? 2 : (int) from[2];
				boolean up = a[next].equals("sky");
				float[] to = up ? null : spot(level, a, next);
				next = up ? next + 1 : (int) to[2];
				if (down) {
					from = new float[] {to[0] + 90, to[1] - 230};
				} else if (up) {
					to = new float[] {from[0] - 60, from[1] - 230};
				}
				float seconds = a.length > next ? Float.parseFloat(a[next]) : 1.1f;
				level.fx.fly(a[0], from[0], from[1] - 12, to[0], to[1] - 12, seconds);
				waitTimer = seconds;
				return true;
			}
			case "loom" -> {
				// loom BOSS X Y [POSE] makes it stand there, loom BOSS POSE changes what it does
				Apparition there = level.apparition(a[0]);
				boolean pose = a.length == 2 || a.length == 4;
				if (a.length > 2) {
					if (there != null) {
						there.removed = true;
					}
					there = new Apparition(a[0], Integer.parseInt(a[1]) * Level.T + Level.T / 2f, Integer.parseInt(a[2]) * Level.T + Level.T - 2);
					level.add(there);
				}
				if (there != null) {
					String p = pose ? a[a.length - 1] : "";
					there.pose(p.equals("idle") ? "" : p);
				}
			}
			case "fade" -> {
				// fade BOSS [up|smoke]
				Apparition there = level.apparition(a[0]);
				if (there != null) {
					there.leave(level, a.length > 1 ? a[1] : "smoke");
				}
			}
			case "glow" -> level.glow(a.length > 1 ? (int) Long.parseLong("FF" + a[1], 16) : 0xFFFFE8B0, Float.parseFloat(a[0]));
			case "herowalk" -> {
				Hero h = level.hero;
				float tx = Integer.parseInt(a[0]) * Level.T + Level.T / 2f;
				float ty = Integer.parseInt(a[1]) * Level.T + Level.T - 2;
				world.scriptedWalk(tx, ty);
				waitFor(() -> h.walkToX < 0, 10f, () -> {
					h.walkToX = h.walkToY = -1;
					h.x = h.prevX = tx;
					h.y = h.prevY = ty;
				});
				return true;
			}
			case "put", "bring" -> {
				// already standing there when the lights come up; somebody who is brought stays until the scene is over, whoever they are
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					if (cmd.name().equals("bring")) {
						world.brought.add(a[0]);
					}
					npc.hidden = false;
					npc.x = npc.prevX = Integer.parseInt(a[1]) * Level.T + Level.T / 2f;
					npc.y = npc.prevY = Integer.parseInt(a[2]) * Level.T + Level.T - 2;
				}
			}
			case "colour" -> {
				// from this tile outwards, until there is nothing grey left
				if (level.wash != null) {
					level.wash.flood((Integer.parseInt(a[0]) + 0.5f) * Level.T, (Integer.parseInt(a[1]) + 0.5f) * Level.T,
							(float) Math.hypot(level.pw, level.ph));
				}
				game.audio().play("colour", 0.9f, 1f);
			}
			case "critter" -> {
				// critter KIND X Y puts an animal there; critter KIND sends every one of them running
				if (a.length > 1) {
					level.add(new Animal(Wildlife.get(a[0]), new Wildlife.Peace(), Integer.parseInt(a[1]) * Level.T + Level.T / 2f, Integer.parseInt(a[2]) * Level.T + Level.T - 2, 0.6f));
				} else {
					level.entities.forEach(e -> {
						if (e instanceof Animal beast && beast.kind.id().equals(a[0]) && beast.distTo(level.hero) < 200) {
							beast.startle(level, level.hero.x, level.hero.y);
						}
					});
				}
			}
			case "lift" -> {
				Npc npc = level.npc(a[0]);
				if (npc != null) {
					npc.lift = Float.parseFloat(a[1]);
				}
			}
			case "hide" -> {
				setFlag("hide." + a[0]);
				world.refreshNpcs();
			}
			case "show" -> {
				s.world.flags.remove("hide." + a[0]);
				world.refreshNpcs();
			}
			case "shake" -> {
				level.camera.shake(a.length > 0 ? Float.parseFloat(a[0]) : 3f);
			}
			case "title" -> {
				game.push(new TitleCardScene(game, a[0].replace('_', ' '), Script.rest(a, 1)));
				waitFor(() -> game.find(TitleCardScene.class) == null, 30f, null);
				return true;
			}
			case "vision" -> {
				game.push(new VisionScene(game, a[0]));
				waitFor(() -> game.find(VisionScene.class) == null, 600f, null);
				return true;
			}
			case "shop" -> {
				runner.stop();
				game.push(new ShopScene(game, a[0]));
				return false;
			}
			case "board" -> {
				runner.stop();
				game.push(new BoardScene(game, world, a.length > 0 ? a[0] : world.region().id()));
				return false;
			}
			case "patrol" -> {
				runner.stop();
				game.push(new PatrolMenuScene(game, world));
				return false;
			}
			case "hats" -> {
				// "! hats" at the stall, "! hats mine" at the stand by the door
				runner.stop();
				game.push(new HatScene(game, a.length == 0));
				return false;
			}
			case "rematch" -> {
				runner.stop();
				game.push(new RematchScene(game, world, ""));
				return false;
			}
			case "menu" -> {
				runner.stop();
				game.push(new MenuScene(game, world, MenuScene.Tab.valueOf(a[0].toUpperCase(Locale.ROOT))));
				return false;
			}
			case "smith" -> {
				runner.stop();
				game.push(new SmithScene(game));
				return false;
			}
			case "inn" -> {
				if (level.hero != null) {
					level.hero.healFull();
				}
				game.storePosition();
				game.core.saveActive(false);
				game.audio().play("rest", 0.7f, 1f);
			}
			case "heal" -> {
				if (level.hero != null) {
					level.hero.healFull();
				}
			}
			case "save" -> {
				game.storePosition();
				game.core.saveActive(false);
			}
			case "retire" -> {
				runner.stop();
				game.push(new RetireScene.Confirm(game));
				return false;
			}
			case "refresh" -> {
				world.brought.clear();
				world.refreshNpcs();
			}
			case "banner" -> world.banner(a[0].replace('_', ' '), Script.rest(a, 1));
			case "secret" -> game.findSecret(a[0]);
			case "daily" -> s.world.marks.put("daily." + a[0], String.valueOf(game.day()));
			case "greet" -> {
				Election e = game.core.election();
				if (e != null) {
					s.world.marks.put("mayor.met", String.valueOf(e.year()));
				}
			}
			case "fest" -> {
				Festival f = openFestival();
				if (f != null && s.quests.hasFreeSlot(game.core.quests)) {
					QuestDef def = game.core.quests.get(Festivities.noticeFor(f, s.quests));
					s.quests.accept(def, game.core.sky(), game.now());
					s.world.marks.put("fest." + f.id, f.occurrence(game.now(), ZoneId.systemDefault()));
					game.core.locateNow();
					game.audio().play("quest_new", 0.6f, 1f);
					world.banner("Festival notice", def.title);
				}
			}
			default -> throw new IllegalStateException("unknown story command !" + cmd.name());
		}
		world.refreshNpcs();
		return false;
	}

	/** Where a stage direction means: somebody's feet, "hero", or a tile. Third comes the index of what follows it. */
	private static float[] spot(Level level, String[] a, int from) {
		if (a[from].equals("hero")) {
			return new float[] {level.hero.x, level.hero.y, from + 1};
		}
		if (a[from].matches("-?\\d+")) {
			return new float[] {Integer.parseInt(a[from]) * Level.T + Level.T / 2f, Integer.parseInt(a[from + 1]) * Level.T + Level.T - 2, from + 2};
		}
		Apparition big = level.apparition(a[from]);
		if (big != null) {
			return new float[] {big.x, big.y, from + 1};
		}
		Npc n = level.npc(a[from]);
		return n == null ? new float[] {level.hero.x, level.hero.y, from + 1} : new float[] {n.x, n.y, from + 1};
	}

	/** The little effects a scene can ask for. */
	private static void effect(Level level, String kind, float x, float y) {
		switch (kind) {
			case "sparks" -> level.fx.sparks(x, y - 14, 16, 0xFFFFE07A);
			case "ring" -> level.fx.ring(x, y - 6, 60, 0xFFFFE07A);
			case "poof" -> level.fx.poof(x, y - 8, 0xFFF4EEDC);
			case "hearts" -> {
				for (int i = -1; i < 2; i++) {
					level.fx.heart(x + i * 7, y - 22 - (i == 0 ? 5 : 0));
				}
			}
			case "embers" -> {
				for (int i = 0; i < 14; i++) {
					level.fx.ember(x + level.rng.range(-16f, 16f), y - level.rng.range(0f, 20f));
				}
			}
			case "splash" -> level.fx.splash(x, y, 0xFFBFE8F4);
			case "dust" -> {
				for (int i = 0; i < 8; i++) {
					level.fx.dust(x + level.rng.range(-14f, 14f), y + level.rng.range(-3f, 3f));
				}
			}
			case "moths" -> level.fx.swarm("moth", x, y - 10, 11);
			case "hunt" -> level.fx.rush(x, y);
			case "notes" -> level.fx.swarm("note", x, y - 10, 11);
			case "leaves" -> level.fx.swarm("leaf", x, y - 12, 12);
			case "light" -> {
				level.fx.sparks(x, y - 14, 22, 0xFFFFF6D0);
				level.fx.ring(x, y - 10, 90, 0xFFFFF6D0);
				level.fx.ring(x, y - 10, 46, 0xFFFFE07A);
			}
			case "frost" -> {
				level.fx.sparks(x, y - 12, 16, 0xFFDFF4FF);
				level.fx.ring(x, y - 6, 50, 0xFFB8E0F8);
			}
			case "grey" -> {
				level.fx.sparks(x, y - 12, 14, 0xFFB8B6C4);
				level.fx.ring(x, y - 6, 50, 0xFFB8B6C4);
			}
			default -> throw new IllegalArgumentException("no such effect: " + kind);
		}
	}

	/** Gives something to the hero, and says so over their head. */
	private void hand(Level level, String item, int n) {
		game.giveItem(item, n);
		String name = item.equals("glimmers") ? n == 1 ? "glimmer" : "glimmers" : Items.get(item).name();
		game.audio().play("pickup", 0.6f, 1f);
		if (level != null && level.hero != null) {
			level.fx.text(level.hero.x, level.hero.y - 26, "+" + (n > 1 || item.equals("glimmers") ? n + " " : "") + name, 0xFFFFE07A, 1.6f);
		}
	}

	private void waitFor(BooleanSupplier done, float limit, Runnable onTimeout) {
		waitUntil = done;
		waitLimit = limit;
		giveUp = onTimeout;
	}

	private static int dir(String s) {
		return switch (s) {
			case "up" -> Actor.UP;
			case "left" -> Actor.LEFT;
			case "right" -> Actor.RIGHT;
			default -> Actor.DOWN;
		};
	}

	/** Used by tests: is this hero level enough for the given chapter gate? */
	public static boolean gate(int level, int need) {
		return level >= Math.min(HeroStats.MAX_LEVEL, need);
	}
}
