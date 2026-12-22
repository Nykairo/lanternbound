package dev.softwarevault.lanternbound.game.scene;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.content.Birthday;
import dev.softwarevault.lanternbound.game.content.Gossip;
import dev.softwarevault.lanternbound.game.content.Graves;
import dev.softwarevault.lanternbound.game.content.Pets;
import dev.softwarevault.lanternbound.game.content.Statue;
import dev.softwarevault.lanternbound.game.content.Trophies;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.entity.Actor;
import dev.softwarevault.lanternbound.game.entity.Entity;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.entity.Idle;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.entity.Pet;
import dev.softwarevault.lanternbound.game.entity.TrophyShelf;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.scene.WorldScene.Spot;
import dev.softwarevault.lanternbound.game.world.Level;
import dev.softwarevault.lanternbound.game.world.MapData;
import dev.softwarevault.lanternbound.game.world.PropInstance;
import dev.softwarevault.lanternbound.game.world.Props;

/**
 * Everything on the isles that isn't the story: the pet at the hero's heels, what they get up to
 * when nobody is steering, what the townsfolk mutter, and the keepsakes that come down from
 * SkyBlock (the statue, the little graves, the trophies at home, the story's birthday).
 *
 * <p>The map files only say where such things go, with "place" lines. This puts them there when a
 * region is loaded and keeps them up to date while the hero walks about.
 */
final class Sideshow {
	/** People with time to talk about your day. Anybody with a "!" has something better to say. */
	private static final Set<String> CHATTY = Set.of("townsfolk_a", "townsfolk_b", "townsfolk_c", "pell", "bramble", "garran",
			"quill", "toque", "tamsin", "brin");
	private static final String[] STONES = {"little_stone_a", "little_stone_b", "little_stone_c"};
	private static final String CANDLE = "story_candle";

	private final Game game;
	private final WorldScene world;
	private Level level;
	private final Map<String, float[]> places = new HashMap<>();
	private Idle idle = new Idle();
	private Pet pet;
	private String petName = "";

	private float chatClock;
	private int chatNext;
	private long chatDay;
	private List<String> chat = List.of();

	private int statueTier = -1;
	private PropInstance statue;
	private Spot statueSpot;
	private boolean statueNew;

	private long gravesFrom = -1;
	private final List<PropInstance> stones = new ArrayList<>();
	private final List<Spot> stoneSpots = new ArrayList<>();

	private final List<TrophyShelf> shelves = new ArrayList<>();

	private boolean party;
	private final List<PropInstance> partyProps = new ArrayList<>();
	private final List<Npc> guests = new ArrayList<>();
	private Spot cake;

	Sideshow(Game game, WorldScene world) {
		this.game = game;
		this.world = world;
	}

	private SaveGame save() {
		return game.save();
	}

	private static ZoneId zone() {
		return ZoneId.systemDefault();
	}

	// --- setting up -------------------------------------------------------------------------

	/** Called once a region has been loaded and the hero stands in it. */
	void dress(Level fresh) {
		level = fresh;
		places.clear();
		for (MapData.Thing t : fresh.map.things) {
			if (t.type().equals("place")) {
				places.put(t.id(), new float[] {t.x() * Level.T + Level.T / 2f, t.y() * Level.T + Level.T - 1});
			}
		}
		idle = new Idle();
		pet = null;
		petName = "";
		chatClock = 4;
		chatNext = 0;
		chatDay = -1;
		statueTier = -1;
		statue = null;
		statueSpot = null;
		gravesFrom = -1;
		stones.clear();
		stoneSpots.clear();
		shelves.clear();
		party = false;
		partyProps.clear();
		guests.clear();
		cake = null;
		shelf();
		sync();
	}

	/** Called when the region is about to be swapped for another: nothing more happens on the old one. */
	void leave() {
		level = null;
	}

	/** Looks whether anything has changed up in the sky since last time; cheap when nothing has. */
	void sync() {
		if (level == null || save() == null) {
			return;
		}
		syncPet();
		syncStatue();
		syncGraves();
		syncParty();
	}

	// --- the pet ----------------------------------------------------------------------------

	private void syncPet() {
		String want = game.settings().petFollows ? save().world.marks.getOrDefault("pet", "") : "";
		if (want.equals(petName) && (want.isEmpty() || pet != null && !pet.removed)) {
			return;
		}
		boolean arriving = petName.isEmpty() && pet == null && level.time < 0.5f;
		if (pet != null) {
			pet.removed = true;
			level.fx.poof(pet.x, pet.y - 6, 0xFFE8E0FF);
			pet = null;
		}
		petName = want;
		if (want.isEmpty()) {
			return;
		}
		Hero h = level.hero;
		float[] p = level.nearestFree(h.x + (h.facing == Actor.RIGHT ? -14 : 14), h.y + 3, 4);
		pet = new Pet(Pets.of(want), h, p[0], p[1]);
		float[] basket = places.get("basket");
		if (basket != null) {
			pet.bed(basket[0], basket[1] - 2);
		}
		level.add(pet);
		if (!arriving) {
			level.fx.poof(p[0], p[1] - 6, 0xFFE8E0FF);
		}
	}

	/** The pet, if the hero has turned to it. Not while they are standing about, or the prompt would never go. */
	Pet petAt(float x, float y) {
		return pet != null && !pet.removed && !pet.pleased() && idle.still() < 6 && pet.distTo(x, y) < 11 ? pet : null;
	}

	Pet pet() {
		return pet;
	}

	void pat(Pet p) {
		p.pat(level);
		game.audio().play(p.look.kind().voice(), 0.5f, level.rng.range(0.95f, 1.12f));
		if (!save().world.flags.contains("pet.patted")) {
			save().world.flags.add("pet.patted");
			game.core.markDirty();
		}
		save().stats.add("pats", 1);
	}

	// --- the statue ---------------------------------------------------------------------------

	private void syncStatue() {
		float[] at = places.get("statue");
		int tier = at == null ? -1 : Statue.standing(save());
		if (tier == statueTier) {
			return;
		}
		boolean grew = statueTier >= 0;
		if (statue != null) {
			level.removeProp(statue);
		}
		if (statueSpot != null) {
			world.removeSpot(statueSpot);
		}
		statueSpot = new Spot("statue", at[0], at[1], "statue", String.valueOf(tier));
		world.addSpot(statueSpot);
		statueTier = tier;
		statue = level.addProp(game.atlas(), Props.get(tier == 0 ? "spare_plinth" : "hero_statue_" + tier), at[0], at[1]);
		if (grew) {
			level.fx.poof(at[0], at[1] - 30, 0xFFFFE07A);
		}
		statueNew = tier > 0 && !save().world.marks.containsKey("statue.seen");
	}

	/** A new statue gets its moment the first time its hero walks up to it. */
	private void unveil() {
		if (!statueNew || statue == null || level.hero.distTo(statue.x, statue.y) > 72) {
			return;
		}
		statueNew = false;
		save().world.marks.put("statue.seen", String.valueOf(statueTier));
		game.core.markDirty();
		game.audio().play("unveil", 0.7f, 1f);
		for (int i = 0; i < 5; i++) {
			level.fx.sparks(statue.x + level.rng.range(-14f, 14f), statue.y - level.rng.range(16f, 60f), 5, 0xFFFFE07A);
		}
		world.banner("That's you!", "Lanternvale's new statue, in " + Statue.MATERIAL[statueTier]);
	}

	// --- the little graves ----------------------------------------------------------------------

	private void syncGraves() {
		if (!places.containsKey("grave1")) {
			return;
		}
		List<SaveGame.Grave> all = save().graves;
		long from = all.isEmpty() ? 0 : all.get(all.size() - 1).when() * 31 + all.size();
		if (from == gravesFrom) {
			return;
		}
		boolean more = gravesFrom >= 0;
		gravesFrom = from;
		for (PropInstance p : stones) {
			level.removeProp(p);
		}
		for (Spot s : stoneSpots) {
			world.removeSpot(s);
		}
		stones.clear();
		stoneSpots.clear();
		float[] board = places.get("graves");
		stones.add(level.addProp(game.atlas(), Props.get("sign"), board[0], board[1]));
		addStoneSpot(new Spot("sign", board[0], board[1], "", gravesSign()));
		for (int i = 0; i < all.size() && i < Graves.KEPT; i++) {
			float[] at = places.get("grave" + (i + 1));
			SaveGame.Grave g = all.get(i);
			int look = (int) Math.floorMod(g.when() / 1000, (long) STONES.length);
			stones.add(level.addProp(game.atlas(), Props.get(STONES[look]), at[0], at[1]));
			addStoneSpot(new Spot("grave", at[0], at[1], String.valueOf(i), ""));
			if (more && i == all.size() - 1) {
				level.fx.puff(at[0], at[1] - 6, 0xFFB9B4D0);
			}
		}
	}

	private void addStoneSpot(Spot s) {
		stoneSpots.add(s);
		world.addSpot(s);
	}

	private String gravesSign() {
		long falls = save().stats.get("deaths");
		if (falls == 0) {
			return "Little stones | One for every fall up in SkyBlock. None so far. Let's keep it that way.";
		}
		return "Little stones | " + (falls == 1 ? "One fall" : falls + " falls") + " up in SkyBlock so far."
				+ (falls > Graves.KEPT ? " There's only room for the last dozen." : "") + " Everybody here got up again.";
	}

	// --- the shelf at home --------------------------------------------------------------------------

	private void shelf() {
		if (!places.containsKey("shelf1")) {
			return;
		}
		List<SaveGame.Trophy> all = save().trophies;
		int from = Math.max(0, all.size() - Trophies.ON_SHELVES);
		int fresh = all.size() - seenTrophies();
		for (int i = 0; places.containsKey("shelf" + (i + 1)); i++) {
			float[] at = places.get("shelf" + (i + 1));
			int a = Math.min(all.size(), from + i * TrophyShelf.HOLDS);
			int b = Math.min(all.size(), a + TrophyShelf.HOLDS);
			// new ones are always at the end of the list
			TrophyShelf shelf = new TrophyShelf(at[0], at[1], List.copyOf(all.subList(a, b)), Math.max(0, fresh - (all.size() - b)));
			shelves.add(shelf);
			level.add(shelf);
			world.addSpot(new Spot("shelf", at[0], at[1], String.valueOf(i), String.valueOf(a)));
		}
	}

	private int seenTrophies() {
		try {
			return Math.min(save().trophies.size(), Integer.parseInt(save().world.marks.getOrDefault("shelf.seen", "0")));
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	// --- the story's birthday --------------------------------------------------------------------------

	private void syncParty() {
		float[] table = places.get("party");
		boolean on = table != null && Birthday.today(save(), game.now(), zone());
		if (on == party) {
			return;
		}
		party = on;
		if (!on) {
			for (PropInstance p : partyProps) {
				level.removeProp(p);
			}
			for (Npc n : guests) {
				n.removed = true;
				level.fx.poof(n.x, n.y - 8, 0xFFE8E0FF);
			}
			partyProps.clear();
			guests.clear();
			world.removeSpot(cake);
			cake = null;
			return;
		}
		partyProps.add(level.addProp(game.atlas(), Props.get("birthday_table"), table[0], table[1]));
		for (int i = 1; places.containsKey("balloons" + i); i++) {
			float[] b = places.get("balloons" + i);
			partyProps.add(level.addProp(game.atlas(), Props.get("balloons"), b[0], b[1]));
		}
		cake = new Spot("cake", table[0], table[1], "cake", "");
		world.addSpot(cake);
		Set<String> here = new HashSet<>();
		for (Entity e : level.entities) {
			if (e instanceof Npc n) {
				here.add(n.def.id());
			}
		}
		for (MapData.Thing t : level.map.things) {
			if (t.type().equals("npc")) {
				here.add(t.id());
			}
		}
		int i = 1;
		for (String id : Birthday.guests(save(), here)) {
			float[] at = places.get("guest" + i++);
			if (at == null) {
				break;
			}
			Npc n = new Npc(Npcs.get(id), at[0], at[1] - 1, Actor.facingOf(table[0] - at[0], table[1] - 10 - at[1], Actor.DOWN));
			guests.add(n);
			level.add(n);
		}
	}

	boolean partying() {
		return party;
	}

	/** Whether this one only came for the cake, and has nothing to say but well done. */
	boolean guest(Npc n) {
		return guests.contains(n);
	}

	void toast(Npc n) {
		n.say(Birthday.TOASTS[Math.floorMod(guests.indexOf(n) + chatNext++, Birthday.TOASTS.length)]);
	}

	private void cutCake() {
		int age = Birthday.age(save(), game.now(), zone());
		String years = age == 1 ? "One year" : age + " years";
		if (!Birthday.giftWaiting(save(), game.now(), zone())) {
			game.audio().play("page", 0.4f, 1f);
			game.push(new SignScene(game, "Happy story-day! | " + years + " of " + save().hero.name + ", and there's always one more slice."));
			return;
		}
		save().world.marks.put("birthday", String.valueOf(java.time.Instant.ofEpochMilli(game.now()).atZone(zone()).getYear()));
		boolean first = save().world.flags.add("birthday.candle");
		String gift;
		if (first) {
			game.giveItem(CANDLE, 1);
			gift = Items.get(CANDLE).name();
		} else {
			int glimmers = 200 + 50 * Math.min(10, age);
			game.giveItem("glimmers", glimmers);
			gift = glimmers + " glimmers";
		}
		game.giveItem("honey_bread", 3);
		level.hero.healFull();
		game.core.markDirty();
		game.audio().play("party_horn", 0.8f, 1f);
		int[] paper = {0xFFEF7F62, 0xFFFFE07A, 0xFFB4D86B, 0xFF62B6DF, 0xFFE486AD};
		for (int i = 0; i < 10; i++) {
			level.fx.sparks(cake.x() + level.rng.range(-26f, 26f), cake.y() - level.rng.range(14f, 44f), 5, paper[i % paper.length]);
		}
		for (Npc n : guests) {
			n.emote = "heart";
			n.emoteTime = 2f;
		}
		world.banner("Happy story-day!", years + " of " + save().hero.name + ". There was a present in the cake: " + gift);
	}

	// --- using any of it --------------------------------------------------------------------------------

	/** What the prompt over one of these says, or null for a spot that belongs to somebody else. */
	static String label(Spot s) {
		return switch (s.type()) {
			case "statue", "grave" -> "Read";
			case "shelf" -> "Trophies";
			case "cake" -> "Cake!";
			default -> null;
		};
	}

	/** How far over a spot its prompt floats: clear of the cake, and beside the statue rather than on it. */
	static int promptHeight(Spot s) {
		return switch (s.type()) {
			case "statue" -> s.data().equals("0") ? 34 : 22;
			case "cake" -> 58;
			default -> 26;
		};
	}

	static int promptSide(Spot s) {
		return s.type().equals("statue") && !s.data().equals("0") ? 48 : 0;
	}

	/** Handles a spot of this class; false when it isn't one. */
	boolean use(Spot s) {
		switch (s.type()) {
			case "statue" -> {
				game.audio().play("page", 0.4f, 0.9f);
				game.push(new SignScene(game, statueTier <= 0
						? "A spare plinth, freshly swept. | Lanternvale puts up a statue once your purse and bank up in SkyBlock hold a million coins."
						: Statue.plaque(statueTier, save().hero.name)));
			}
			case "grave" -> {
				int i = Integer.parseInt(s.id());
				if (i < save().graves.size()) {
					SaveGame.Grave g = save().graves.get(i);
					game.audio().play("page", 0.4f, 0.8f);
					game.push(new SignScene(game, Graves.epitaph(g) + " | " + Trophies.date(g.when(), zone())
							+ (g.where().isEmpty() ? "" : ", " + g.where())));
				}
			}
			case "shelf" -> {
				for (TrophyShelf t : shelves) {
					t.seen();
				}
				save().world.marks.put("shelf.seen", String.valueOf(save().trophies.size()));
				game.core.markDirty();
				game.push(new TrophyScene(game, Integer.parseInt(s.data())));
			}
			case "cake" -> cutCake();
			default -> {
				return false;
			}
		}
		return true;
	}

	// --- every tick ------------------------------------------------------------------------------------------

	/** @param free true while the hero could walk about: nothing on top, no fight, no scene on its way */
	void tick(boolean free, float dt) {
		if (level == null || level.hero == null) {
			return;
		}
		idle.tick(level, level.hero, free, dt);
		if (free) {
			unveil();
			chatter(dt);
		}
	}

	Idle idle() {
		return idle;
	}

	/** Now and then somebody nearby says what everybody is saying. */
	private void chatter(float dt) {
		chatClock -= dt;
		if (chatClock > 0 || world.bannerUp()) {
			return;
		}
		chatClock = 1.5f;
		if (party) {
			List<Npc> close = new ArrayList<>();
			for (Npc n : guests) {
				if (!n.saying() && n.distTo(level.hero) < 110) {
					close.add(n);
				}
			}
			if (!close.isEmpty()) {
				toast(close.get(level.rng.nextInt(close.size())));
				chatClock = level.rng.range(5f, 8f);
			}
			return;
		}
		if (!level.map.id.equals("lanternvale")) {
			return;
		}
		List<Npc> close = new ArrayList<>();
		for (Entity e : level.entities) {
			if (e instanceof Npc n && !n.hidden && n.marker.isEmpty() && CHATTY.contains(n.def.id())) {
				float d = n.distTo(level.hero);
				if (d > 18 && d < 120) {
					close.add(n);
				}
			}
		}
		if (close.isEmpty()) {
			return;
		}
		if (chatDay != game.day() || chatNext >= chat.size()) {
			// a new day, or everything has been said: read the diary again, it may have more in it by now
			chat = Gossip.today(save(), game.day(), game.now());
			if (chatDay == game.day()) {
				chatClock = 45;
				chatNext = 0;
				return;
			}
			chatDay = game.day();
			chatNext = 0;
		}
		close.get(level.rng.nextInt(close.size())).say(chat.get(chatNext++));
		chatClock = level.rng.range(9f, 15f);
	}
}
