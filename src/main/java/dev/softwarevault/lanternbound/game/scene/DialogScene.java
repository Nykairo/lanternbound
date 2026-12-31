package dev.softwarevault.lanternbound.game.scene;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.content.Hats;
import dev.softwarevault.lanternbound.game.data.Npcs;
import dev.softwarevault.lanternbound.game.entity.Npc;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.story.Script;
import dev.softwarevault.lanternbound.game.story.ScriptRunner;
import dev.softwarevault.lanternbound.game.story.StoryHost;
import dev.softwarevault.lanternbound.game.util.Mth;
import dev.softwarevault.lanternbound.game.world.Level;

/** The talking box: portrait, name, typewriter text with voice blips, and choices. */
public final class DialogScene extends Scene {
	/** Lines in the box at once, and how tall it is: with normal letters, then with large ones. */
	private static final int[] LINES_PER_PAGE = {4, 3};
	private static final int[] BOX_H = {62, 82};
	private static final int[] BOX_W = {312, 430};

	private final WorldScene world;
	private final ScriptRunner runner;
	private final Set<String> barked = new HashSet<>();
	/** Everybody who has said something in this scene, with how they felt about it last. */
	private final Map<String, String> cast = new HashMap<>();
	/** Who has the word right now, if they are standing here. */
	private Npc speaker;
	private Script.Say line;
	private List<String> wrapped = List.of();
	private int page;
	private float reveal;
	private int pageLength;
	private float hold;
	private float muteBlips;
	private int lastBlip = -1;
	/** Whoever is hurrying through the talk gets this long to notice that they are being asked something. */
	private static final float THINK = 0.2f;
	/** How long the answers have been on the screen. */
	private float choosingFor;
	/** Keep the key down and the talk runs on by itself, as far as the next question. */
	private final Hurry hurry = new Hurry(0.14f);
	/** Pages turned in this talk so far; a long one is worth a word about the key. */
	private int turned;
	private static final String HURRIED = "used.hurry";
	/** On how many pages that word has stood by now. After a while it has been read, or it never will be. */
	private static int told;
	private static final int TELL = 16;
	/** How wide the words were wrapped, to notice when the window changes size. */
	private int wrapW;
	private int choice;
	private float open;
	/** 1, or 2 for the large dialogue text from the settings. Only changes between lines. */
	private int scale = 1;

	public DialogScene(Game game, WorldScene world, ScriptRunner runner) {
		super(game);
		this.world = world;
		this.runner = runner;
	}

	/** The choices on screen right now, or an empty list. Used by tests and accessibility tools. */
	public List<String> options() {
		if (line == null || !lastPage() || reveal < pageLength) {
			return List.of();
		}
		List<String> out = new java.util.ArrayList<>();
		for (Script.Option o : line.options()) {
			out.add(o.text());
		}
		return out;
	}

	public int choice() {
		return choice;
	}

	/** Whether an answer can be given yet: a moment after the question is out, see {@link #choosingFor}. */
	public boolean answering() {
		return choosingFor > THINK;
	}

	/** Where the talk is, to go on from there after the game was closed; empty when it is over. */
	public String place() {
		return runner.place();
	}

	/** The line in the box, or null while a cutscene command is running. */
	public Script.Say line() {
		return line;
	}

	/** The part of it that is on the page right now, line by line, without the markup. */
	public List<String> shownLines() {
		List<String> out = new java.util.ArrayList<>();
		for (String l : pageLines()) {
			out.add(l.replaceAll("\\{[^}]*\\}", ""));
		}
		return out;
	}

	@Override
	public boolean pausesBelow() {
		// the world keeps animating (and cutscene walks keep walking) under the box
		return false;
	}

	@Override
	public void enter() {
		next();
	}

	private void next() {
		runner.advance();
		take();
	}

	private void take() {
		line = runner.current();
		if (line == null) {
			if (runner.finished()) {
				close();
			}
			return;
		}
		scale = game.settings().bigText ? 2 : 1;
		wrap();
		page = 0;
		startPage();
		choice = 0;
		speakerSound(line);
		stage(line);
	}

	/**
	 * What everybody does while somebody speaks: whoever has the word shows how they feel about it, the
	 * others turn to them, and the camera leans over to where the talking is.
	 */
	private void stage(Script.Say say) {
		speaker = null;
		Level level = world.level();
		if (level == null || level.hero == null) {
			return;
		}
		Npc who = say.speaker().equals("~") || !Npcs.exists(say.speaker()) ? null : level.npc(say.speaker());
		if (who == null || who.hidden) {
			return; // a voice from somewhere else, or nobody's
		}
		speaker = who;
		String was = cast.put(say.speaker(), say.mood());
		who.feel(say.mood());
		String shows = FEELINGS.get(say.mood());
		if (shows != null && !say.mood().equals(was) && !who.emoting()) {
			who.emote(shows, 1.1f);
		}
		for (String other : cast.keySet()) {
			Npc n = other.equals(say.speaker()) ? null : level.npc(other);
			if (n != null && !n.hidden && !n.walking() && n.distTo(who) < 120) {
				n.face(who);
			}
		}
		if (!world.inArena() && world.camera == null) {
			float far = who.distTo(level.hero);
			level.lookAt(who.x, who.y + 10, far < 64 ? 0.5f : far < 260 ? 0.62f : 0);
		}
	}

	/** What shows over somebody's head when their mood turns. */
	private static final Map<String, String> FEELINGS = Map.of("surprised", "excl", "angry", "anger", "worried", "sweat", "sad", "dots");

	private void wrap() {
		wrapW = (boxWidth(game.viewWidth()) - (hasPortrait(line.speaker()) ? 66 : 18)) / scale;
		wrapped = game.font().wrap(line.text(), wrapW);
	}

	private void startPage() {
		reveal = 0;
		hold = 0;
		lastBlip = -1;
		pageLength = 0;
		for (String l : pageLines()) {
			pageLength += Font.visibleLength(l);
		}
	}

	private int perPage() {
		return LINES_PER_PAGE[scale - 1];
	}

	private int boxWidth(int viewW) {
		return Math.min(BOX_W[scale - 1], viewW - 12);
	}

	private List<String> pageLines() {
		int from = page * perPage();
		return wrapped.subList(Math.min(from, wrapped.size()), Math.min(from + perPage(), wrapped.size()));
	}

	private boolean lastPage() {
		return (page + 1) * perPage() >= wrapped.size();
	}

	private void speakerSound(Script.Say say) {
		Npcs.NpcDef def = Npcs.exists(say.speaker()) ? Npcs.get(say.speaker()) : null;
		if (def == null || def.barks() <= 0 || barked.contains(def.id())) {
			return;
		}
		barked.add(def.id());
		int n = switch (say.mood()) {
			case "happy" -> 2;
			case "sad", "angry", "worried", "surprised", "scared" -> 3;
			default -> 1;
		};
		n = Math.min(n, def.barks());
		String id = "bark_" + def.id() + "_" + n;
		if (!game.audio().has(id)) {
			return; // no recording for this one: the letters keep their blips
		}
		game.audio().play(id, 0.95f, 1f);
		muteBlips = 1.1f;
	}

	/** Whether there is a word about the key in the corner of this page. */
	private boolean hinting() {
		return turned >= 5 && game.save() != null && !game.save().world.flags.contains(HURRIED);
	}

	// --- per tick -------------------------------------------------------------------

	@Override
	public void tick(float dt) {
		super.tick(dt);
		open = Math.min(1, open + dt * 7);
		boolean on = hurry.tick(game.input(), dt);
		if (hurry.on() && game.save() != null) {
			game.save().world.flags.add(HURRIED);
		}
		if (line == null) {
			if (runner.waiting()) {
				if (world.story().waitDone(hurry.on() ? dt * 4 : dt)) {
					runner.resume();
					next();
				}
			} else if (runner.finished()) {
				close();
			}
			return;
		}
		muteBlips -= dt;
		if ((boxWidth(game.viewWidth()) - (hasPortrait(line.speaker()) ? 66 : 18)) / scale != wrapW) {
			// the window changed size in the middle of a sentence
			wrap();
			page = Math.min(page, (wrapped.size() - 1) / perPage());
			startPage();
			reveal = pageLength;
		}
		if (hurry.on()) {
			reveal = pageLength;
		}
		typewriter(dt);
		if (speaker != null && reveal < pageLength && hold <= 0) {
			speaker.speak();
		}

		Input in = game.input();
		boolean revealed = reveal >= pageLength;
		List<Script.Option> options = line.options();
		boolean choosing = revealed && lastPage() && !options.isEmpty();
		choosingFor = choosing ? choosingFor + dt : 0;
		boolean confirm = in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked();
		if (choosing) {
			hurry.stop();
			if (in.repeat(Button.UP)) {
				choice = (choice + options.size() - 1) % options.size();
				game.audio().play("tick", 0.3f, 1.1f);
			} else if (in.repeat(Button.DOWN)) {
				choice = (choice + 1) % options.size();
				game.audio().play("tick", 0.3f, 1.1f);
			}
			int hovered = hoveredOption();
			if (hovered >= 0) {
				if (hovered != choice) {
					game.audio().play("tick", 0.25f, 1.1f);
				}
				choice = hovered;
			}
			// a click has to land on an answer, and whoever is hurrying through the talk doesn't pick one by accident
			confirm &= answering() && (!in.clicked() || hovered >= 0);
		}
		if (on && !choosing) {
			reveal = pageLength;
			revealed = true;
			// the question itself isn't hurried past: it shows, and waits for an answer
			confirm = !(lastPage() && !options.isEmpty());
		}
		if (!confirm) {
			return;
		}
		if (!revealed) {
			reveal = pageLength;
			return;
		}
		if (hinting() && ++told >= TELL) {
			told = 0;
			game.save().world.flags.add(HURRIED);
		}
		turned++;
		if (!lastPage()) {
			page++;
			startPage();
			game.audio().play("talk_next", 0.3f, 1f);
			return;
		}
		if (choosing) {
			game.audio().play("select", 0.5f, 1f);
			runner.choose(choice);
			take();
			return;
		}
		game.audio().play("talk_next", 0.3f, 1f);
		next();
	}

	private void typewriter(float dt) {
		if (reveal >= pageLength) {
			return;
		}
		if (hold > 0) {
			hold -= dt;
			return;
		}
		float before = reveal;
		reveal = Math.min(pageLength, reveal + game.settings().charsPerSecond() * dt);
		int shown = (int) reveal;
		if ((int) before == shown) {
			return;
		}
		// find the character we just revealed, across the page's lines
		String text = String.join("\n", pageLines());
		int idx = shown - 1;
		char c = Font.visibleChar(text, idx);
		if (Font.pauseAfter(text, idx) || c == '.' || c == '!' || c == '?') {
			hold = 0.18f;
		} else if (c == ',') {
			hold = 0.08f;
		}
		if (c != ' ' && c != '\n' && shown - lastBlip >= 2 && muteBlips <= 0) {
			lastBlip = shown;
			blip();
		}
	}

	private void blip() {
		String who = line.speaker();
		if (who.equals("~")) {
			return;
		}
		String sound = "blip_hero";
		float pitch = 1f;
		if (Npcs.exists(who)) {
			Npcs.NpcDef def = Npcs.get(who);
			sound = def.blip();
			pitch = def.pitch();
		} else if (who.equals("partner")) {
			pitch = 1.12f;
		}
		game.audio().play(sound, 0.32f, pitch * game.rng.range(0.94f, 1.06f));
	}

	private int hoveredOption() {
		Input in = game.input();
		Choices c = choices();
		int y = c.y + 4;
		for (int i = 0; i < c.text.size(); i++) {
			if (in.hover(c.x, y, c.w, c.rowH(i))) {
				return i;
			}
			y += c.rowH(i);
		}
		return -1;
	}

	// --- drawing --------------------------------------------------------------------

	private boolean hasPortrait(String who) {
		if (who.equals("hero") || who.equals("partner") || who.equals("shadow")) {
			return true;
		}
		return Npcs.exists(who) && !Npcs.get(who).portrait().isEmpty();
	}

	private String speakerName(String who) {
		SaveGame s = game.save();
		return switch (who) {
			case "~" -> "";
			case "hero" -> s.hero.name;
			case "partner" -> s.coop != null ? s.coop.partner.name : "Friend";
			case "shadow" -> "Your shadow";
			default -> StoryHost.nameOf(s, who);
		};
	}

	private int[] boxRect(Canvas g) {
		int w = boxWidth(g.width());
		int h = BOX_H[scale - 1];
		int x = (g.width() - w) / 2;
		int y = g.height() - h - 6 + Math.round((1 - Mth.easeOutCubic(open)) * 20);
		return new int[] {x, y, w, h};
	}

	/** The choices as they are drawn: long ones wrapped, all of them in one box over the talking box. */
	private record Choices(int scale, List<List<String>> text, int x, int y, int w, int h) {
		int rowH(int i) {
			return text.get(i).size() * 10 * scale + 2 * scale;
		}
	}

	private Choices choices() {
		Font f = game.font();
		int bw = boxWidth(game.viewWidth());
		for (int s = scale;; s--) {
			List<List<String>> text = new java.util.ArrayList<>();
			int inner = 0;
			int h = 8;
			for (Script.Option o : line.options()) {
				List<String> lines = f.wrap(o.text(), (bw - 28) / s);
				text.add(lines);
				for (String l : lines) {
					inner = Math.max(inner, f.width(l) * s);
				}
				h += lines.size() * 10 * s + 2 * s;
			}
			int w = Math.max(150, inner + 26);
			int y = game.viewHeight() - BOX_H[scale - 1] - 6 - h - 4;
			// wide choices sit above the name plate instead of on it
			int plate = (game.viewWidth() - bw) / 2 + 6 + f.width(speakerName(line.speaker())) * scale + 14;
			if ((game.viewWidth() + bw) / 2 - w < plate + 2) {
				y -= scale > 1 ? 13 : 7;
			}
			// if the large letters would run off the top, the choices go back to normal ones
			if (y >= 4 || s == 1) {
				return new Choices(s, text, (game.viewWidth() + bw) / 2 - w, y, w, h);
			}
		}
	}

	@Override
	public void render(Canvas g, float alpha) {
		if (line == null) {
			return;
		}
		Ui ui = game.ui();
		Font f = game.font();
		int[] r = boxRect(g);
		boolean narration = line.speaker().equals("~");
		ui.panel(g, r[0], r[1], r[2], r[3], narration ? Ui.Style.DARK : Ui.Style.NORMAL);

		int textX = r[0] + 10;
		if (hasPortrait(line.speaker())) {
			drawPortrait(g, line.speaker(), line.mood(), r[0] + 8, r[1] + (scale > 1 ? 24 : 9));
			textX = r[0] + 58;
		}
		String name = speakerName(line.speaker());
		if (!name.isEmpty()) {
			int nw = f.width(name) * scale + 14;
			int nh = 7 * scale + 8;
			int ny = r[1] - (scale > 1 ? 15 : 9);
			ui.panel(g, r[0] + 6, ny, nw, nh, Ui.Style.GOLD);
			f.rich(g, name, r[0] + 13, ny + 4, scale, Colors.GOLD_LIGHT, Integer.MAX_VALUE, 0, true);
		}
		int baseColor = narration ? 0xFFCFC4E6 : Colors.TEXT;
		int left = (int) reveal;
		int y = r[1] + (scale > 1 ? 11 : 8);
		for (String l : pageLines()) {
			int len = Font.visibleLength(l);
			f.rich(g, l, textX, y, scale, baseColor, Math.max(0, left), game.time(), true);
			left -= len;
			y += Font.LINE * scale;
		}
		boolean revealed = reveal >= pageLength;
		if (hurry.on()) {
			// two little arrows, one after the other
			for (int i = 0; i < 2; i++) {
				int c = Mth.withAlpha(Colors.GOLD_LIGHT, (int) (game.time() * 9) % 2 == i ? 1 : 0.4f);
				for (int k = 0; k < 4; k++) {
					g.rect(r[0] + r[2] - 20 + i * 6 + k, r[1] + r[3] - (scale > 1 ? 10 : 14) + k, 1, 7 - 2 * k, c);
				}
			}
		} else if (revealed && (line.options().isEmpty() || !lastPage())) {
			float bob = (float) Math.sin(game.time() * 5) * 1.5f;
			g.sprite(game.atlas().get("ui.next"), r[0] + r[2] - 13, r[1] + r[3] - (scale > 1 ? 8 : 11) + Math.round(bob), 1, Canvas.WHITE);
			if (hinting()) {
				String tip = "Hold " + game.input().key(Button.INTERACT) + " to hurry";
				f.draw(g, tip, r[0] + r[2] - 18 - f.width(tip), r[1] + r[3] - (scale > 1 ? 10 : 12), Colors.TEXT_FAINT);
			}
		}
		if (revealed && lastPage() && !line.options().isEmpty()) {
			drawOptions(g);
		}
	}

	private void drawOptions(Canvas g) {
		Choices c = choices();
		Ui ui = game.ui();
		Font f = game.font();
		ui.panel(g, c.x, c.y, c.w, c.h, Ui.Style.NORMAL);
		int oy = c.y + 5;
		for (int i = 0; i < c.text.size(); i++) {
			boolean sel = i == choice;
			if (sel) {
				game.ui().chosen(g, c.x + 3, oy - 1, c.w - 6, c.rowH(i) - 1);
				ui.cursor(g, c.x + 5, oy + (c.scale - 1) * 4, game.time());
			}
			int ly = oy;
			for (String l : c.text.get(i)) {
				f.rich(g, l, c.x + 16, ly, c.scale, sel ? Colors.GOLD_LIGHT : Colors.TEXT, Integer.MAX_VALUE, game.time(), true);
				ly += 10 * c.scale;
			}
			oy += c.rowH(i);
		}
	}

	private void drawPortrait(Canvas g, String who, String mood, int x, int y) {
		g.sprite(game.atlas().get(who.equals("shadow") ? "ui.card_dim" : "ui.card"), x - 2, y - 2, 1, Canvas.WHITE);
		if (who.equals("hero") || who.equals("partner")) {
			SaveGame s = game.save();
			SaveGame.Hero h = who.equals("hero") ? s.hero : s.coop != null ? s.coop.partner : s.hero;
			drawHeroPortrait(g, h.look, x + 2, y + 2, false);
			return;
		}
		if (who.equals("shadow")) {
			// the one up there: your own face, gone dim, on a darker card
			drawHeroPortrait(g, game.save().hero.look, x + 2, y + 2, true);
			return;
		}
		String face = Npcs.get(who).portrait();
		if (face.equals("goose") && game.save().world.flags.contains("goose.over")) {
			face = "goose_hat";
		}
		Sprite p = game.atlas().find("portrait." + face + "." + mood);
		if (p == null) {
			p = game.atlas().get("portrait." + face + ".neutral");
		}
		// a tiny breathing bob keeps faces alive while they talk
		int bob = reveal < pageLength && (int) (game.time() * 8) % 2 == 0 ? 1 : 0;
		g.sprite(p, x + 2, y + 2 + bob, 1, Canvas.WHITE);
	}

	/** The hero's face is drawn in tintable layers, so it wears the same colours as the hero. */
	void drawHeroPortrait(Canvas g, SaveGame.Look look, int x, int y, boolean shadow) {
		int bob = reveal < pageLength && (int) (game.time() * 8) % 2 == 0 ? 1 : 0;
		int[] mine = game.skinTones();
		for (int part : PORTRAIT_PARTS) {
			int tint = HeroLook.tone(look, part, mine);
			if (shadow && tint >>> 24 != 0) {
				tint = Mth.lerpColor(tint, 0xFF140E20, 0.72f);
			}
			if (tint >>> 24 != 0) {
				g.sprite(game.atlas().get("portrait.hero." + HeroLook.LAYER[part]), x, y + bob, 1, tint);
			}
		}
		g.sprite(game.atlas().get("portrait.hero.line"), x, y + bob, 1, shadow ? 0xFF6A5C86 : Canvas.WHITE);
		if (Hats.exists(look.hat)) {
			// cut to the whole card, two pixels out on every side
			g.sprite(game.atlas().get("hat." + look.hat + ".big"), x - 2, y - 2 + bob, 1, shadow ? 0xFF4A3E5E : Canvas.WHITE);
		}
	}

	private static final int[] PORTRAIT_PARTS = {HeroLook.CLOAK, HeroLook.SKIN, HeroLook.HAIR, HeroLook.SCARF, HeroLook.EYES, HeroLook.BEARD};
}
