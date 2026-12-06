package dev.softwarevault.lanternbound.game.scene;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.data.Npcs;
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

/** The talking box: portrait, name, typewriter text with voice blips, and choices. */
public final class DialogScene extends Scene {
	private static final int LINES_PER_PAGE = 4;

	private final WorldScene world;
	private final ScriptRunner runner;
	private final Set<String> barked = new HashSet<>();
	private Script.Say line;
	private List<String> wrapped = List.of();
	private int page;
	private float reveal;
	private int pageLength;
	private float hold;
	private float muteBlips;
	private int lastBlip = -1;
	private int choice;
	private float open;
	private int boxW;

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

	/** The line in the box, or null while a cutscene command is running. */
	public Script.Say line() {
		return line;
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
		boxW = Math.min(312, game.viewWidth() - 12);
		int textW = boxW - (hasPortrait(line.speaker()) ? 66 : 18);
		wrapped = game.font().wrap(line.text(), textW);
		page = 0;
		startPage();
		choice = 0;
		speakerSound(line);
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

	private List<String> pageLines() {
		int from = page * LINES_PER_PAGE;
		return wrapped.subList(Math.min(from, wrapped.size()), Math.min(from + LINES_PER_PAGE, wrapped.size()));
	}

	private boolean lastPage() {
		return (page + 1) * LINES_PER_PAGE >= wrapped.size();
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

	// --- per tick -------------------------------------------------------------------

	@Override
	public void tick(float dt) {
		super.tick(dt);
		open = Math.min(1, open + dt * 7);
		if (line == null) {
			if (runner.waiting()) {
				if (world.story().waitDone(dt)) {
					runner.resume();
					next();
				}
			} else if (runner.finished()) {
				close();
			}
			return;
		}
		muteBlips -= dt;
		typewriter(dt);

		Input in = game.input();
		boolean revealed = reveal >= pageLength;
		List<Script.Option> options = line.options();
		boolean choosing = revealed && lastPage() && !options.isEmpty();
		if (choosing) {
			if (in.repeat(Button.UP)) {
				choice = (choice + options.size() - 1) % options.size();
				game.audio().play("tick", 0.3f, 1.1f);
			} else if (in.repeat(Button.DOWN)) {
				choice = (choice + 1) % options.size();
				game.audio().play("tick", 0.3f, 1.1f);
			}
			int hovered = hoveredOption(options.size());
			if (hovered >= 0) {
				if (hovered != choice) {
					game.audio().play("tick", 0.25f, 1.1f);
				}
				choice = hovered;
			}
		}
		boolean confirm = in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked();
		if (!confirm) {
			return;
		}
		if (!revealed) {
			reveal = pageLength;
			return;
		}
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

	private int hoveredOption(int count) {
		Input in = game.input();
		int[] r = optionsRect(count);
		for (int i = 0; i < count; i++) {
			if (in.hover(r[0], r[1] + 4 + i * 12, r[2], 12)) {
				return i;
			}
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
			case "sun" -> StoryHost.sunName(s);
			default -> Npcs.exists(who) ? Npcs.get(who).name() : who.replace('_', ' ');
		};
	}

	private int[] boxRect(Canvas g) {
		int w = Math.min(312, g.width() - 12);
		int h = 62;
		int x = (g.width() - w) / 2;
		int y = g.height() - h - 6 + Math.round((1 - Mth.easeOutCubic(open)) * 20);
		return new int[] {x, y, w, h};
	}

	private int[] optionsRect(int count) {
		int w = 150;
		for (Script.Option o : line.options()) {
			w = Math.max(w, game.font().width(o.text()) + 26);
		}
		int bw = Math.min(312, game.viewWidth() - 12);
		int x = (game.viewWidth() + bw) / 2 - w;
		int h = 8 + count * 12;
		int y = game.viewHeight() - 62 - 6 - h - 4;
		return new int[] {x, y, w, h};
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
			drawPortrait(g, line.speaker(), line.mood(), r[0] + 8, r[1] + 9);
			textX = r[0] + 58;
		}
		String name = speakerName(line.speaker());
		if (!name.isEmpty()) {
			int nw = f.width(name) + 14;
			ui.panel(g, r[0] + 6, r[1] - 9, nw, 15, Ui.Style.GOLD);
			f.shadow(g, name, r[0] + 13, r[1] - 5, Colors.GOLD_LIGHT);
		}
		int baseColor = narration ? 0xFFCFC4E6 : Colors.TEXT;
		int left = (int) reveal;
		int y = r[1] + 8;
		for (String l : pageLines()) {
			int len = Font.visibleLength(l);
			f.rich(g, l, textX, y, baseColor, Math.max(0, left), game.time(), true);
			left -= len;
			y += Font.LINE;
		}
		boolean revealed = reveal >= pageLength;
		if (revealed && (line.options().isEmpty() || !lastPage())) {
			float bob = (float) Math.sin(game.time() * 5) * 1.5f;
			g.sprite(game.atlas().get("ui.next"), r[0] + r[2] - 13, r[1] + r[3] - 11 + Math.round(bob), 1, Canvas.WHITE);
		}
		if (revealed && lastPage() && !line.options().isEmpty()) {
			drawOptions(g);
		}
	}

	private void drawOptions(Canvas g) {
		List<Script.Option> options = line.options();
		int[] r = optionsRect(options.size());
		Ui ui = game.ui();
		Font f = game.font();
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		for (int i = 0; i < options.size(); i++) {
			int oy = r[1] + 5 + i * 12;
			boolean sel = i == choice;
			if (sel) {
				g.rect(r[0] + 3, oy - 1, r[2] - 6, 11, 0x40F6B93B);
				ui.cursor(g, r[0] + 5, oy, game.time());
			}
			f.shadow(g, options.get(i).text(), r[0] + 16, oy, sel ? Colors.GOLD_LIGHT : Colors.TEXT);
		}
	}

	private void drawPortrait(Canvas g, String who, String mood, int x, int y) {
		g.rect(x - 1, y - 1, 46, 46, 0xFF120D1C);
		g.rect(x, y, 44, 44, 0xFF3A2E56);
		g.rect(x, y + 30, 44, 14, 0xFF2E2347);
		if (who.equals("hero") || who.equals("partner")) {
			SaveGame s = game.save();
			SaveGame.Hero h = who.equals("hero") ? s.hero : s.coop != null ? s.coop.partner : s.hero;
			drawHeroPortrait(g, h.look, x + 2, y + 2, false);
			return;
		}
		if (who.equals("shadow")) {
			// the one up there: your own face, gone dim, on a darker card
			g.rect(x, y, 44, 44, 0xFF1C1628);
			drawHeroPortrait(g, game.save().hero.look, x + 2, y + 2, true);
			return;
		}
		String face = Npcs.get(who).portrait();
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
	}

	private static final int[] PORTRAIT_PARTS = {HeroLook.CLOAK, HeroLook.SKIN, HeroLook.HAIR, HeroLook.SCARF, HeroLook.EYES, HeroLook.BEARD};
}
