package dev.softwarevault.lanternbound.game.scene;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.Bestiary;
import dev.softwarevault.lanternbound.game.content.Secrets;
import dev.softwarevault.lanternbound.game.content.ShadowDiary;
import dev.softwarevault.lanternbound.game.content.Songs;
import dev.softwarevault.lanternbound.game.data.Enemies;
import dev.softwarevault.lanternbound.game.data.Regions;
import dev.softwarevault.lanternbound.game.data.ItemDef;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.data.Loot;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.LayoutProbe;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.quest.Goal;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.quest.Rank;
import dev.softwarevault.lanternbound.game.save.Diary;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.util.Mth;

/**
 * The big menu: hero and equipment, the bag, quests, the stories, the shadow's diary, the secrets found so
 * far, the bestiary, the songbook, and what the mod sees of SkyBlock. The tabs are little
 * pictures, with a name on the one that is open.
 */
public final class MenuScene extends Scene {
	public enum Tab {
		HERO("Hero"), BAG("Bag"), QUESTS("Quests"), TALES("Stories"), DIARY("Diary"), SECRETS("Secrets"), BEASTS("Bestiary"), SONGS("Songbook"),
		SKYBLOCK("SkyBlock");

		final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	/** A closed tab is just its picture. */
	private static final int TAB_W = 24;
	private static final int TAB_H = 15;
	private static final int CARD_H = 42;
	private static final int PICKER_ROWS = 10;
	/** Room under the choices for what the chosen one does. */
	private static final int PICKER_NOTES = 38;
	static final Button[] SKILL_KEYS = {Button.SKILL1, Button.SKILL2, Button.SKILL3, Button.SKILL4};
	private static final String[] SLOT_NAMES = {"Weapon", "Armor", "Charm", "Charm", "Quick item"};

	private final WorldScene world;
	private Tab tab;
	private final ListCursor cursor = new ListCursor();
	private List<String> picker;
	private final ListCursor pickerCursor = new ListCursor();
	private int pickerSlot;
	private String message = "";
	private float messageTime;
	private final TalesPage tales;
	/** Which page of the diary or of the SkyBlock tab is open: 0 is the newest day, or the player. */
	private int page;

	public MenuScene(Game game, WorldScene world, Tab tab) {
		super(game);
		this.world = world;
		this.tab = tab;
		this.tales = new TalesPage(game, world);
	}

	private SaveGame save() {
		return game.save();
	}

	private Hero hero() {
		return world.level().hero;
	}

	private void say(String text) {
		message = text;
		messageTime = 2.5f;
	}

	@Override
	public void enter() {
		game.audio().play("menu_open", 0.4f, 1f);
		opened();
	}

	/** Some tabs have something to do when they are turned to. */
	private void opened() {
		if (tab == Tab.TALES) {
			tales.open();
		} else if (tab == Tab.BEASTS) {
			// pages that were already full before there was a bestiary
			int n = game.fillPages();
			if (n > 0) {
				say((n == 1 ? "A page was" : n + " pages were") + " full already! +" + n * Bestiary.PAGE_GLIMMERS + " glimmers");
			}
		} else if (tab == Tab.SONGS) {
			known = Songs.known(game.core.songs(), save());
			for (int i = 0; i < Songs.all().size(); i++) {
				if (Songs.all().get(i).track().equals(world.songbookSong())) {
					cursor.pick(i, Songs.all().size(), visibleRows());
				}
			}
		}
	}

	// --- input ----------------------------------------------------------------------

	@Override
	public void tick(float dt) {
		super.tick(dt);
		messageTime -= dt;
		Input in = game.input();
		if (picker != null) {
			tickPicker(in);
			return;
		}
		if (in.pressed(Button.BACK)) {
			game.audio().play("back", 0.4f, 1f);
			close();
			return;
		}
		int tabs = Tab.values().length;
		int newTab = tab.ordinal();
		if (in.pressed(Button.MENU) || in.repeat(Button.RIGHT)) {
			newTab = (newTab + 1) % tabs;
		} else if (in.repeat(Button.LEFT)) {
			newTab = (newTab + tabs - 1) % tabs;
		} else if (in.pressed(Button.QUESTS)) {
			newTab = Tab.QUESTS.ordinal();
		}
		int[] r = rect();
		for (int i = 0; i < tabs; i++) {
			int[] t = tabRect(i);
			if (in.clicked() && in.mouseIn(t[0], t[1], t[2], t[3])) {
				newTab = i;
			}
		}
		if (newTab != tab.ordinal()) {
			tab = Tab.values()[newTab];
			cursor.reset();
			page = 0;
			game.audio().play("tab", 0.4f, 1f);
			opened();
			return;
		}
		if (tab == Tab.DIARY || tab == Tab.SKYBLOCK) {
			int pages = tab == Tab.DIARY ? save().diary.pages().size() : SkyPage.PAGES;
			// a click on the right half of the page leafs on (in the diary that is back in time), one on the left half back
			boolean turn = in.clicked() && in.mouseIn(r[0], r[1] + 26, r[2], r[3] - 26);
			boolean right = in.mouseX() > r[0] + r[2] / 2f;
			if ((in.repeat(Button.DOWN) || in.scrolled() > 0 || turn && right) && page < pages - 1) {
				page++;
				game.audio().play("page", 0.4f, 1.05f);
			} else if ((in.repeat(Button.UP) || in.scrolled() < 0 || turn && !right) && page > 0) {
				page--;
				game.audio().play("page", 0.4f, 0.95f);
			}
			return;
		}
		int count = rows();
		boolean hit = tab == Tab.HERO ? tickHero(in) : cursor.tick(game, count, visibleRows(), r[0] + 10, listTop(), listWidth(), 13);
		if (count > 0 && (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit)) {
			activate();
		}
	}

	private int[] rect() {
		int w = Math.min(380, game.viewWidth() - 12);
		int h = Math.min(220, game.viewHeight() - 12);
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	/** Where a tab sits: closed ones in a row, the open one wide enough for its name. */
	private int[] tabRect(int i) {
		int x = rect()[0] + 8;
		for (int k = 0; k < i; k++) {
			x += tabWidth(k) + 3;
		}
		return new int[] {x, rect()[1] + 5, tabWidth(i), TAB_H};
	}

	private int tabWidth(int i) {
		return i == tab.ordinal() ? TAB_W + game.font().width(tab.label) + 6 : TAB_W;
	}

	private int listWidth() {
		// stories have longer names than anything else
		return tab == Tab.TALES ? 174 : 150;
	}

	/** Five places for gear on the left, four skills on the right; one cursor goes through all nine. */
	private boolean tickHero(Input in) {
		int n = rows();
		int before = cursor.index;
		if (in.repeat(Button.UP)) {
			cursor.index = (cursor.index + n - 1) % n;
		} else if (in.repeat(Button.DOWN)) {
			cursor.index = (cursor.index + 1) % n;
		}
		boolean hit = false;
		for (int i = 0; i < n; i++) {
			int[] b = heroRow(i);
			if (in.hover(b[0], b[1], b[2], b[3])) {
				cursor.index = i;
				hit = in.clicked();
			}
		}
		if (cursor.index != before) {
			game.audio().play("tick", 0.3f, 1.1f);
		}
		return hit;
	}

	/** Where a row of the hero page is: the gear has its name over it, the skills are plain lines. */
	private int[] heroRow(int i) {
		int[] r = rect();
		return i < SLOT_NAMES.length ? new int[] {r[0] + 10, listTop() + i * 26, listWidth(), 26}
				: new int[] {r[0] + r[2] - 124, listTop() + 90 + (i - SLOT_NAMES.length) * 11, 116, 11};
	}

	private int visibleRows() {
		int spare = switch (tab) {
			case SECRETS, SONGS -> 60;
			case QUESTS -> 57;
			case BEASTS -> 62 + Bestiary.MILESTONES.length * 10 + 11;
			default -> 44;
		};
		return Math.max(4, (rect()[3] - spare) / 13);
	}

	/** Where the rows of the list start; some tabs have a count above them. */
	private int listTop() {
		return rect()[1] + (tab == Tab.SECRETS || tab == Tab.BEASTS || tab == Tab.SONGS ? 44 : 30);
	}

	private int rows() {
		return switch (tab) {
			case HERO -> SLOT_NAMES.length + Hero.SKILL_NAMES.length;
			case BAG -> bagItems().size();
			case QUESTS -> save().quests.active.size();
			case TALES -> tales.rows();
			case SECRETS -> Secrets.total();
			case BEASTS -> Bestiary.pages().size();
			case SONGS -> Songs.all().size();
			case DIARY, SKYBLOCK -> 0;
		};
	}

	private void activate() {
		switch (tab) {
			case HERO -> {
				int skill = cursor.index - SLOT_NAMES.length;
				if (skill < 0) {
					openPicker(cursor.index);
				} else if (HeroStats.hasSkill(save().hero.level, skill)) {
					say("Press " + game.input().key(SKILL_KEYS[skill]) + " in a fight.");
				} else {
					say("You'll learn it at level " + HeroStats.skillLevel(skill) + ".");
				}
			}
			case BAG -> useBagItem(bagItems().get(cursor.index));
			case SONGS -> playSong(Songs.all().get(cursor.index).track());
			case TALES -> {
				if (!tales.read(cursor.index)) {
					say("Nobody has written any of that one down yet.");
				}
			}
			case QUESTS -> {
				QuestState q = save().quests.shown().get(cursor.index);
				questChoices(q, game.core.quests.get(q.id));
			}
			default -> {
			}
		}
	}

	/** What can be done about a quest: keep an eye on it, ask for another job in SkyBlock, or give the whole thing up. */
	private void questChoices(QuestState q, QuestDef def) {
		if (q.done) {
			say("This one is finished. Its echo arrives when you close the menu.");
			return;
		}
		if (def == null) {
			giveUp(q, def);
			return;
		}
		List<String> options = new ArrayList<>(List.of("Keep at it", q.pinned ? "Take the pin out" : "Pin it, so it's always in sight"));
		List<Runnable> what = new ArrayList<>(List.of(() -> {
		}, () -> pin(q)));
		if (jobs(def)) {
			options.add("Ask for another job");
			what.add(() -> trade(q, def));
		}
		if (!def.told()) {
			options.add("Give it up");
			what.add(() -> giveUp(q, def));
		}
		game.push(new ChoiceScene(game, def.title, options, i -> {
			if (i >= 0 && i < what.size()) {
				what.get(i).run();
			}
		}));
	}

	private void pin(QuestState q) {
		save().quests.pin(q);
		game.core.markDirty();
		game.audio().play("select", 0.6f, q.pinned ? 1.15f : 0.9f);
		cursor.index = save().quests.shown().indexOf(q);
		if (q.pinned) {
			say("Pinned. Here and up in SkyBlock, it comes first now.");
		}
	}

	/** Whether it has jobs up in SkyBlock that can be traded. A co-op quest belongs to two, so nobody changes it alone. */
	private static boolean jobs(QuestDef def) {
		return def.type != QuestDef.Type.COOP && !def.deedsOnly();
	}

	private void giveUp(QuestState q, QuestDef def) {
		String what = def == null ? "this quest" : "\"" + def.title + "\"";
		game.push(new ConfirmScene(game, "Give up " + what + "? Progress on it is lost.", "Give up", "Keep it", () -> {
			save().quests.abandon(q.uid);
			game.core.markDirty();
			cursor.reset();
		}));
	}

	/** Another job just as hard, for when one can't be done or is no fun. What was done on it is gone. */
	private void trade(QuestState q, QuestDef def) {
		Runnable swap = () -> {
			if (game.core.trade(q)) {
				game.audio().play("quest_new", 0.5f, 1.1f);
				say("Rewritten. Just as hard, but something else.");
			}
		};
		if (q.percent(def) > 0) {
			game.push(new ConfirmScene(game, "Trade it for another job that's just as hard? What you've done on this one so far is lost.", "Trade it", "Keep it", swap));
		} else {
			swap.run();
		}
	}

	// --- equipment --------------------------------------------------------------------

	private String slotItem(int slot) {
		SaveGame.Hero h = save().hero;
		return switch (slot) {
			case 0 -> h.weapon;
			case 1 -> h.armor;
			case 2 -> h.charm1;
			case 3 -> h.charm2;
			default -> h.quickItem == null ? "" : h.quickItem;
		};
	}

	private ItemDef.Type slotType(int slot) {
		return switch (slot) {
			case 0 -> ItemDef.Type.WEAPON;
			case 1 -> ItemDef.Type.ARMOR;
			case 2, 3 -> ItemDef.Type.CHARM;
			default -> ItemDef.Type.CONSUMABLE;
		};
	}

	private void openPicker(int slot) {
		List<String> options = new ArrayList<>();
		if (slot >= 2) {
			options.add("");
		}
		for (Map.Entry<String, Integer> e : save().hero.bag.entrySet()) {
			ItemDef d = Items.get(e.getKey());
			// a feather works by itself when you fall, there is nothing to press a key for
			if (d != null && e.getValue() > 0 && d.type() == slotType(slot) && d.effect() != ItemDef.Effect.REVIVE) {
				options.add(d.id());
			}
		}
		options.sort(Comparator.comparingInt((String id) -> id.isEmpty() ? -1 : Items.get(id).level())
				.thenComparing(id -> id.isEmpty() ? "" : Items.get(id).name()));
		if (options.isEmpty() || options.size() == 1 && options.get(0).isEmpty() && slotItem(slot).isEmpty()) {
			say("Nothing in your bag fits there yet.");
			game.audio().play("deny", 0.4f, 1f);
			return;
		}
		picker = options;
		pickerSlot = slot;
		pickerCursor.reset();
	}

	private void tickPicker(Input in) {
		if (in.pressed(Button.BACK)) {
			picker = null;
			game.audio().play("back", 0.4f, 1f);
			return;
		}
		int[] pr = pickerRect();
		boolean hit = pickerCursor.tick(game, picker.size(), Math.min(PICKER_ROWS, picker.size()), pr[0] + 4, pr[1] + 18, pr[2] - 8, 13);
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit) {
			equip(pickerSlot, picker.get(pickerCursor.index));
			picker = null;
		} else if (in.clicked() && !in.mouseIn(pr[0], pr[1], pr[2], pr[3])) {
			// a click beside it puts it away
			picker = null;
			game.audio().play("back", 0.4f, 1f);
		}
	}

	private void equip(int slot, String id) {
		SaveGame.Hero h = save().hero;
		if (slot == 4) {
			h.quickItem = id;
			game.audio().play("equip", 0.5f, 1f);
			game.core.markDirty();
			return;
		}
		ItemDef def = id.isEmpty() ? null : Items.get(id);
		if (def != null && def.level() > h.level) {
			say(def.name() + " needs level " + def.level() + ".");
			game.audio().play("deny", 0.4f, 1f);
			return;
		}
		String old = slotItem(slot);
		if (!id.isEmpty()) {
			h.give(id, -1);
		}
		if (!old.isEmpty()) {
			h.give(old, 1);
		}
		switch (slot) {
			case 0 -> h.weapon = id;
			case 1 -> h.armor = id;
			case 2 -> h.charm1 = id;
			default -> h.charm2 = id;
		}
		hero().refresh();
		game.audio().play("equip", 0.6f, 1f);
		game.core.markDirty();
	}

	// --- bag ------------------------------------------------------------------------

	private List<String> bagItems() {
		List<String> list = new ArrayList<>();
		for (Map.Entry<String, Integer> e : save().hero.bag.entrySet()) {
			if (e.getValue() > 0 && Items.exists(e.getKey())) {
				list.add(e.getKey());
			}
		}
		list.sort(Comparator.comparingInt((String id) -> Items.get(id).type().ordinal()).thenComparing(id -> Items.get(id).name()));
		return list;
	}

	private void useBagItem(String id) {
		ItemDef def = Items.get(id);
		SaveGame.Hero h = save().hero;
		switch (def.type()) {
			case CONSUMABLE -> {
				if (def.effect() == ItemDef.Effect.REVIVE) {
					say("It works on its own if you fall.");
					return;
				}
				if (hero().useItem(world.level(), def)) {
					h.give(id, -1);
					game.audio().play("use_item", 0.6f, 1f);
					say("Used " + def.name() + ".");
					game.core.markDirty();
				} else {
					say("That wouldn't do anything right now.");
					game.audio().play("deny", 0.4f, 1f);
				}
			}
			case CRATE -> {
				h.give(id, -1);
				Loot.Prize prize = Loot.crate(h.level, game.rng);
				game.giveItem(prize.item(), prize.count());
				String name = prize.item().equals("glimmers") ? "glimmers" : Items.get(prize.item()).name();
				say("The crate held " + prize.count() + " " + name + "!");
				game.audio().play("crate", 0.7f, 1f);
				save().stats.add("crates", 1);
			}
			case WEAPON -> equip(0, id);
			case ARMOR -> equip(1, id);
			case CHARM -> equip(h.charm1.isEmpty() || !h.charm2.isEmpty() ? 2 : 3, id);
			default -> {
				say(def.type() == ItemDef.Type.KEY ? "Something important. Keep it safe." : "Smiths and shops want these.");
			}
		}
	}

	// --- drawing --------------------------------------------------------------------

	@Override
	public void render(Canvas g, float alpha) {
		Ui ui = game.ui();
		Font f = game.font();
		int[] r = rect();
		g.rect(0, 0, g.width(), g.height(), 0x88080612);
		ui.panel(g, r[0], r[1], r[2], r[3], Ui.Style.NORMAL);
		switch (tab) {
			case HERO -> renderHero(g, r);
			case BAG -> renderBag(g, r);
			case QUESTS -> renderQuests(g, r);
			case TALES -> tales.render(g, r, cursor, visibleRows(), listTop(), listWidth());
			case DIARY -> renderDiary(g, r);
			case SECRETS -> renderSecrets(g, r);
			case BEASTS -> renderBeasts(g, r);
			case SONGS -> renderSongs(g, r);
			case SKYBLOCK -> new SkyPage(game).render(g, r, page);
		}
		renderTabs(g);
		if (tab != Tab.DIARY && tab != Tab.SECRETS && tab != Tab.BEASTS) {
			String hint = game.input().key(Button.BACK) + " to close";
			f.draw(g, hint, r[0] + r[2] - 8 - f.width(hint), r[1] + r[3] - 14, Colors.TEXT_FAINT);
		}
		if (messageTime > 0) {
			// a tag that opens on the lower edge of the panel, just under the last line of every tab
			int my = Math.min(r[1] + r[3] - 2, g.height() - 16);
			float wide = Mth.easeOutCubic(Math.min(1, Math.min((2.5f - messageTime) * 6, messageTime * 6)));
			int mw = Math.max(12, Math.round((f.width(message) + 18) * wide));
			ui.panel(g, (g.width() - mw) / 2, my, mw, 15, Ui.Style.GOLD);
			if (wide > 0.98f) {
				f.centered(g, message, g.width() / 2f, my + 4, Colors.GOLD_LIGHT);
			}
		}
		if (picker != null) {
			// it lies on top of the page like a scene of its own
			LayoutProbe.layer++;
			renderPicker(g);
			LayoutProbe.layer--;
		}
	}

	private void renderTabs(Canvas g) {
		Font f = game.font();
		String under = null;
		int[] at = null;
		for (Tab t : Tab.values()) {
			int[] b = tabRect(t.ordinal());
			boolean open = t == tab;
			game.ui().panel(g, b[0], b[1], b[2], b[3], open ? Ui.Style.SELECTED : Ui.Style.NORMAL);
			g.sprite(game.atlas().get("ui.tab." + t.name().toLowerCase(Locale.ROOT)), b[0] + 6, b[1] + 2, 1, open ? Canvas.WHITE : 0xFFB8AED0);
			if (open) {
				f.shadow(g, t.label, b[0] + TAB_W - 1, b[1] + 4, Colors.GOLD_LIGHT);
			} else if (picker == null && game.input().mouseIn(b[0], b[1], b[2], b[3])) {
				under = t.label;
				at = b;
			}
		}
		if (under != null) {
			// the name of whatever the mouse is over, on a little tag
			int w = f.width(under) + 8;
			int x = at[0] + at[2] / 2 - w / 2;
			g.rect(x, at[1] + TAB_H + 1, w, 12, 0xFF120D1C);
			g.frame(x, at[1] + TAB_H + 1, w, 12, 0xFF6E5A96);
			f.draw(g, under, x + 4, at[1] + TAB_H + 3, Colors.TEXT);
		}
	}

	private void row(Canvas g, int x, int y, int w, boolean sel, String icon, String text, String right, int color) {
		Font f = game.font();
		if (sel) {
			g.rect(x, y, w, 12, 0x40F6B93B);
		}
		if (icon != null) {
			g.sprite(game.atlas().get(icon), x + 2, y - 2, 1, Canvas.WHITE);
		}
		f.shadow(g, Hud.clip(f, text, w - 22 - (right.isEmpty() ? 0 : f.width(right) + 4)), x + 20, y + 2, sel ? Colors.GOLD_LIGHT : color);
		if (!right.isEmpty()) {
			f.draw(g, right, x + w - 3 - f.width(right), y + 2, Colors.TEXT_DIM);
		}
	}

	/** A row without a picture, for the longer lists. */
	private void plainRow(Canvas g, int x, int y, int w, boolean sel, String text, String right, int color) {
		Font f = game.font();
		if (sel) {
			g.rect(x, y, w, 12, 0x40F6B93B);
		}
		int rw = right.isBlank() ? right.length() * 3 : f.width(right) + 6;
		f.shadow(g, Hud.clip(f, text, w - 6 - rw), x + 4, y + 2, sel ? Colors.GOLD_LIGHT : color);
		if (!right.isBlank()) {
			f.draw(g, right, x + w - 3 - f.width(right), y + 2, Colors.TEXT_DIM);
		}
	}

	private void renderHero(Canvas g, int[] r) {
		Font f = game.font();
		SaveGame s = save();
		Hero hero = hero();
		HeroStats st = hero.stats;
		int lx = r[0] + 10;
		int top = r[1] + 30;
		for (int i = 0; i < SLOT_NAMES.length; i++) {
			String id = slotItem(i);
			ItemDef d = id.isEmpty() ? null : Items.get(id);
			String label = d == null ? "(empty)" : d.name();
			if (i == 4 && d != null) {
				label += " x" + s.hero.count(id);
			}
			int y = top + i * 26;
			f.draw(g, SLOT_NAMES[i], lx + 20, y, Colors.TEXT_FAINT);
			row(g, lx, y + 9, listWidth(), cursor.index == i, d == null ? "ui.icon.empty" : d.icon(), label, "", d == null ? Colors.TEXT_FAINT : Colors.TEXT);
		}
		// the hero in full, with room over the head for a hat
		int px = r[0] + 190;
		int py = r[1] + 106;
		g.sprite(game.atlas().get("ui.niche.hero"), px - 30, r[1] + 26, 1, Canvas.WHITE);
		Hero.paintTall(g, game, s.hero.look, px, py, false, false);
		f.centered(g, s.hero.name, px, py + 10, Colors.TEXT);
		f.centered(g, "Level " + s.hero.level, px, py + 21, Colors.GOLD_LIGHT);
		long need = HeroStats.expToNext(s.hero.level);
		float frac = s.hero.level >= HeroStats.MAX_LEVEL ? 1 : s.hero.exp / (float) need;
		game.ui().bar(g, px - 34, py + 33, 68, 3, frac, Colors.GOLD, 0xFF241A12);
		String expText = s.hero.level >= HeroStats.MAX_LEVEL ? "max level" : s.hero.exp + " / " + need;
		f.centered(g, expText, px, py + 39, Colors.TEXT_FAINT);

		int sx = r[0] + r[2] - 120;
		int sy = r[1] + 30;
		int col = 108;
		String[][] stats = {
				{"Health", hero.hp + " / " + st.maxHp},
				{"Attack", "" + st.atk},
				{"Defense", "" + st.def},
				{"Critical", st.crit + "%"},
				{"Speed", (st.speed >= 0 ? "+" : "") + st.speed + "%"},
				{"Spark", Math.round(hero.spark) + " / " + st.maxSpark}};
		for (int i = 0; i < stats.length; i++) {
			f.draw(g, stats[i][0], sx, sy + i * 12, Colors.TEXT_DIM);
			f.draw(g, stats[i][1], sx + col - f.width(stats[i][1]), sy + i * 12, Colors.TEXT);
		}
		f.draw(g, "Skills", sx, sy + stats.length * 12 + 8, Colors.GOLD);
		for (int i = 0; i < Hero.SKILL_NAMES.length; i++) {
			boolean known = HeroStats.hasSkill(s.hero.level, i);
			int[] b = heroRow(SLOT_NAMES.length + i);
			boolean sel = cursor.index == SLOT_NAMES.length + i;
			int ry = b[1] + 2;
			if (sel) {
				g.rect(b[0], b[1], b[2], b[3], 0x40F6B93B);
			}
			f.draw(g, game.input().key(SKILL_KEYS[i]), sx, ry, Colors.TEXT_FAINT);
			f.draw(g, Hero.SKILL_NAMES[i], sx + 12, ry, sel ? Colors.GOLD_LIGHT : known ? Colors.TEXT : Colors.TEXT_FAINT);
			if (!known) {
				String opens = "Lv " + HeroStats.skillLevel(i);
				f.draw(g, opens, sx + col - f.width(opens), ry, Colors.GOLD_DARK);
			}
		}
		int skill = cursor.index - SLOT_NAMES.length;
		String id = skill >= 0 ? "" : slotItem(cursor.index);
		int ty = r[1] + r[3] - 47;
		if (skill >= 0) {
			boolean known = HeroStats.hasSkill(s.hero.level, skill);
			String cost = Hero.SKILL_COST[skill] + " Spark, ready again after " + Gear.plain(Hero.SKILL_COOLDOWN[skill] * (1 - st.cooldown)) + " s";
			f.draw(g, known ? cost : "Opens at level " + HeroStats.skillLevel(skill), r[0] + 10, ty, known ? Colors.TEAL : Colors.ORANGE);
			text(g, Hero.SKILL_TEXTS[skill], r[0] + 10, ty + 13, 270, 2);
		} else if (!id.isEmpty() && Items.exists(id)) {
			describe(g, Items.get(id), r[0] + 10, ty, 270);
		}
	}

	private void describe(Canvas g, ItemDef d, int x, int y, int w) {
		text(g, d.desc(), x, y + Gear.draw(g, game.font(), save().hero, d, x, y, w), w, 2);
	}

	/** A few lines of small print. */
	private void text(Canvas g, String what, int x, int y, int w, int most) {
		Font f = game.font();
		List<String> lines = f.wrap(what, w);
		for (int i = 0; i < Math.min(most, lines.size()); i++) {
			f.draw(g, lines.get(i), x, y + i * 10, Colors.TEXT_DIM);
		}
	}

	private void renderBag(Canvas g, int[] r) {
		Font f = game.font();
		List<String> items = bagItems();
		int lx = r[0] + 10;
		int top = r[1] + 30;
		if (items.isEmpty()) {
			f.draw(g, "Your bag is empty.", lx + 4, top + 4, Colors.TEXT_FAINT);
		}
		for (int i = 0; i < visibleRows() && cursor.scroll + i < items.size(); i++) {
			String id = items.get(cursor.scroll + i);
			ItemDef d = Items.get(id);
			String many = "x" + save().hero.count(id);
			row(g, lx, top + i * 13, listWidth(), cursor.scroll + i == cursor.index, d.icon(), d.name(), many, Colors.TEXT);
			Gear.mark(g, save().hero, d, lx + listWidth() - 3 - f.width(many), top + i * 13 + 2);
		}
		f.draw(g, save().hero.glimmers + " glimmers", r[0] + r[2] - 10 - f.width(save().hero.glimmers + " glimmers"), r[1] + 30, Colors.GOLD);
		if (!items.isEmpty()) {
			ItemDef d = Items.get(items.get(Math.min(cursor.index, items.size() - 1)));
			int dx = lx + listWidth() + 14;
			int dy = top + 14;
			g.sprite(game.atlas().get(d.icon()), dx, dy, 2, Canvas.WHITE);
			f.shadow(g, d.name(), dx + 38, dy + 2, Colors.GOLD_LIGHT);
			f.draw(g, d.type().name().charAt(0) + d.type().name().substring(1).toLowerCase(Locale.ROOT), dx + 38, dy + 13, Colors.TEXT_FAINT);
			describe(g, d, dx, dy + 40, r[0] + r[2] - dx - 10);
			String action = switch (d.type()) {
				case CONSUMABLE -> d.effect() == ItemDef.Effect.REVIVE ? "" : "Use";
				case CRATE -> "Open";
				case WEAPON, ARMOR, CHARM -> "Equip";
				default -> "";
			};
			if (!action.isEmpty()) {
				game.ui().hint(g, dx, r[1] + r[3] - 34, game.input().key(Button.CONFIRM), action);
			}
		}
	}

	/** The id of the quest picked on the quests tab, or "" (used by the layout tests). */
	public String selectedQuest() {
		List<QuestState> active = save().quests.shown();
		return tab != Tab.QUESTS || active.isEmpty() ? "" : active.get(Math.min(cursor.index, active.size() - 1)).id;
	}

	private void renderQuests(Canvas g, int[] r) {
		Font f = game.font();
		SaveGame s = save();
		List<QuestState> active = s.quests.shown();
		int lx = r[0] + 10;
		int top = r[1] + 30;
		String slots = "Slots " + s.quests.sideQuestCount(game.core.quests) + "/" + s.quests.slots;
		f.draw(g, slots, r[0] + r[2] - 10 - f.width(slots), r[1] + 9, Colors.TEXT_DIM);
		if (active.isEmpty()) {
			f.draw(g, "No quests right now.", lx + 4, top + 4, Colors.TEXT_FAINT);
			f.draw(g, "Notice boards in each town have new ones every day.", lx + 4, top + 16, Colors.TEXT_FAINT);
		}
		for (int i = 0; i < visibleRows() && cursor.scroll + i < active.size(); i++) {
			QuestState q = active.get(cursor.scroll + i);
			QuestDef def = game.core.quests.get(q.id);
			if (def == null) {
				continue;
			}
			String right = q.done ? "done" : q.percent(def) + "%";
			row(g, lx, top + i * 13, listWidth(), cursor.scroll + i == cursor.index, "ui.icon.rank" + def.rank.ordinal(), def.title, right,
					def.type == QuestDef.Type.STORY ? Colors.GOLD : def.type == QuestDef.Type.TALE ? Colors.TEAL : Colors.TEXT);
			if (q.pinned) {
				tack(g, lx - 5, top + i * 13 + 2);
			}
		}
		if (!active.isEmpty()) {
			QuestState q = active.get(Math.min(cursor.index, active.size() - 1));
			QuestDef def = game.core.quests.get(q.id);
			if (def != null) {
				questDetail(g, def, q, lx + listWidth() + 14, top, r[0] + r[2] - (lx + listWidth() + 14) - 10, r[1] + r[3] - 17);
				String can = q.done ? "" : jobs(def) ? def.told() ? "pin or trade" : "pin, trade, give up" : def.told() ? q.pinned ? "take the pin out" : "pin it" : "pin or give up";
				if (!can.isEmpty()) {
					game.ui().hint(g, lx, r[1] + r[3] - 28, game.input().key(Button.CONFIRM), can);
				}
			}
		}
		int cy = r[1] + r[3] - 14;
		int cx = lx;
		for (Rank rank : Rank.values()) {
			long n = s.stats.get("quests." + rank.name().toLowerCase(Locale.ROOT));
			String t = rank.label + " " + n;
			f.draw(g, t, cx, cy, rank.color);
			cx += f.width(t) + 10;
		}
	}

	/** A drawing pin, stuck in askew. */
	private static void tack(Canvas g, int x, int y) {
		g.rect(x + 1, y, 3, 1, 0xFF7A1C28);
		g.rect(x, y + 1, 5, 3, 0xFFE0485A);
		g.rect(x + 1, y + 1, 2, 1, 0xFFFFB0B8);
		g.rect(x + 1, y + 4, 3, 1, 0xFF7A1C28);
		g.rect(x + 2, y + 5, 1, 3, 0xFFD6D4DE);
	}

	/** Everything about one quest between y and bottom. */
	private void questDetail(Canvas g, QuestDef def, QuestState q, int x, int y, int w, int bottom) {
		Font f = game.font();
		f.shadow(g, Hud.clip(f, def.title, w), x, y, Colors.GOLD_LIGHT);
		String kind = switch (def.type) {
			case STORY -> "Story  ";
			case TALE -> "Tale  ";
			default -> "";
		};
		f.draw(g, kind + def.rank.label + "  " + def.rank.starString(), x, y + 11, def.type == QuestDef.Type.TALE ? Colors.TEAL : def.rank.color);
		SkyProfile.Standing suits = def.deedsOnly() ? null : game.core.skyProfile().standing();
		if (suits != null) {
			// whom the jobs were picked for
			String who = "for a " + suits.label;
			f.draw(g, who, x + w - f.width(who), y + 11, Colors.TEXT_FAINT);
		}
		int ly = y + 24;
		for (String l : f.wrap(q.text(def).replace("{hero}", save().hero.name), w)) {
			if (ly > y + 64) {
				break;
			}
			f.draw(g, l, x, ly, Colors.TEXT_DIM);
			ly += 10;
		}
		ly += 4;
		String spoils = BoardScene.spoils(def);
		// every goal in full if there is room for it, else in short words, else on one line each
		// with the "or" in front of it
		int left = bottom - ly - 12 - (spoils.isEmpty() ? 0 : 10);
		boolean apart = def.anyOf;
		List<List<String>> goals = goalLines(def, q, w - 4, false);
		if (goalHeight(goals, apart, q, w) > left) {
			goals = goalLines(def, q, w - 4, true);
		}
		if (goalHeight(goals, apart, q, w) > left) {
			apart = false;
			int most = w - 4 - (def.anyOf ? OR : 0);
			goals = goals.stream().map(l -> List.of(Hud.clip(f, String.join(" ", l), most))).toList();
		}
		for (int i = 0; i < def.goals.size(); i++) {
			double target = q.target[i];
			int in = 4;
			if (def.anyOf && i > 0) {
				f.draw(g, "or", apart ? x : x + 4, ly, Colors.TEXT_FAINT);
				if (apart) {
					ly += 9;
				} else {
					in += OR;
				}
			}
			for (String l : goals.get(i)) {
				f.draw(g, l, x + in, ly, Colors.TEXT);
				ly += 10;
			}
			if (target > 0) {
				// the numbers go behind the last words if they fit there, else beside the bar
				String p = progress(q, i);
				boolean beside = beside(goals.get(i), p, w - in + 4);
				f.draw(g, p, x + w - f.width(p), beside ? ly - 10 : ly, Colors.TEXT_DIM);
				float frac = (float) Math.min(1, q.total(i) / target);
				game.ui().bar(g, x + 4, beside ? ly : ly + 2, beside ? w - 4 : w - 60, 3, frac, def.rank.color, 0xFF1A1426);
				ly += beside ? 8 : 10;
			} else {
				f.draw(g, "Target set on your next SkyBlock visit", x + 4, ly, Colors.TEXT_FAINT);
				ly += 10;
			}
		}
		String reward = "+" + def.exp + " exp  +" + def.glimmers + " glimmers";
		int ry = Math.max(ly + 4, y + 110);
		f.draw(g, reward, x, ry, Colors.GOLD);
		if (!spoils.isEmpty()) {
			f.draw(g, Hud.clip(f, spoils, w), x, ry + 10, Colors.GREEN_LIGHT);
		}
	}

	/** Room for an "or" in front of a line. */
	private static final int OR = 14;

	private List<List<String>> goalLines(QuestDef def, QuestState q, int w, boolean brief) {
		List<List<String>> out = new ArrayList<>();
		for (int i = 0; i < def.goals.size(); i++) {
			double target = q.target[i] < 0 ? -1 : q.target[i];
			Goal goal = q.goals(def).get(i);
			out.add(game.font().wrap(brief ? goal.brief(target) : goal.describe(target), w));
		}
		return out;
	}

	private static String progress(QuestState q, int i) {
		return Mth.compact((long) q.total(i)) + "/" + Mth.compact((long) q.target[i]);
	}

	/** Whether the numbers fit behind the last line of a goal. */
	private boolean beside(List<String> lines, String numbers, int w) {
		Font f = game.font();
		return 4 + f.width(lines.get(lines.size() - 1)) + 8 + f.width(numbers) <= w;
	}

	/** Every line of the goals and the bar under each, with an "or" between choices if they stand apart. */
	private int goalHeight(List<List<String>> goals, boolean apart, QuestState q, int w) {
		int h = apart ? (goals.size() - 1) * 9 : 0;
		for (int i = 0; i < goals.size(); i++) {
			h += goals.get(i).size() * 10 + (q.target[i] > 0 && beside(goals.get(i), progress(q, i), w) ? 8 : 10);
		}
		return h;
	}

	// --- the shadow's diary ------------------------------------------------------------------

	/** From one ruled line of the diary to the next; the writing keeps to it. */
	private static final int RULE = 11;

	private void renderDiary(Canvas g, int[] r) {
		Font f = game.font();
		List<Diary.Day> pages = save().diary.pages();
		int px = r[0] + 10;
		int py = r[1] + 26;
		int pw = r[2] - 20;
		int ph = r[3] - 34;
		// a page torn from a little notebook
		g.rect(px + 2, py + 2, pw, ph, 0x55000000);
		g.rect(px, py, pw, ph, 0xFFF0E2C4);
		g.rect(px, py, pw, 1, 0xFFFFF6DE);
		g.frame(px, py, pw, ph, 0xFF8A6A50);
		for (int ly = py + 22 + RULE; ly < py + ph - 14; ly += RULE) {
			g.rect(px + 8, ly - 3, pw - 96, 1, 0x38A08060);
		}
		g.rect(px + 22, py + 1, 1, ph - 2, 0x40C05050);
		int ink = 0xFF3A2618;
		int textX = px + 28;
		int textW = pw - 120;
		// the shadow itself, in the margin, waving now and then
		int sx = px + pw - 46;
		int sy = py + ph - 22;
		Hero.paintTall(g, game, save().hero.look, sx, sy, game.time() % 7 < 1.6f, true);
		if (pages.isEmpty()) {
			f.draw(g, "your shadow", sx - f.width("your shadow") / 2f, sy + 6, 0xFF8A6A50);
			f.draw(g, "The Shadow's Diary", textX, py + 7, 0xFF8C5A10);
			int y = py + 22;
			for (String l : f.wrap("Nothing written yet. Go up to SkyBlock and do anything at all: your shadow keeps a page for every day.", textW)) {
				f.draw(g, l, textX, y, ink);
				y += RULE;
			}
			return;
		}
		page = Math.max(0, Math.min(page, pages.size() - 1));
		Diary.Day day = pages.get(page);
		LocalDate date = LocalDate.ofEpochDay(day.day);
		long today = game.day();
		String when = day.day == today ? "Today" : day.day == today - 1 ? "Yesterday"
				: date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
		String head = when + ", " + date.getDayOfMonth() + " " + date.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
		f.draw(g, head, textX, py + 7, 0xFF8C5A10);
		String count = (page + 1) + " / " + pages.size();
		f.draw(g, count, px + pw - 10 - f.width(count), py + 7, 0xFF8A6A50);
		List<String> lines = ShadowDiary.write(day);
		int y = py + 22;
		int bottom = py + ph - 14 - RULE;
		for (int i = 0; i < lines.size(); i++) {
			boolean signature = i == lines.size() - 1;
			List<String> wrapped = f.wrap(lines.get(i), textW);
			// the last line belongs to whoever signs
			if (y + wrapped.size() * RULE > bottom && !signature) {
				continue;
			}
			for (String l : wrapped) {
				f.draw(g, l, signature ? textX + textW - f.width(l) : textX, y, signature ? 0xFF6A4A30 : ink);
				y += RULE;
			}
		}
		String hint = pages.size() > 1 ? game.input().key(Button.UP) + "/" + game.input().key(Button.DOWN) + " turn the page" : "";
		if (!hint.isEmpty()) {
			f.draw(g, hint, textX, py + ph - 11, 0xFF8A6A50);
		}
	}

	// --- secrets --------------------------------------------------------------------------------

	private void renderSecrets(Canvas g, int[] r) {
		Font f = game.font();
		SaveGame s = save();
		List<Secrets.Secret> all = Secrets.all();
		int found = Secrets.found(s.world.flags);
		int lx = r[0] + 10;
		String head = "Secrets found: " + found + " of " + all.size();
		f.shadow(g, head, lx, r[1] + 28, Colors.GOLD_LIGHT);
		game.ui().bar(g, lx + f.width(head) + 8, r[1] + 31, 80, 3, found / (float) all.size(), Colors.GOLD, 0xFF241A12);
		int top = listTop();
		for (int i = 0; i < visibleRows() && cursor.scroll + i < all.size(); i++) {
			Secrets.Secret sec = all.get(cursor.scroll + i);
			boolean has = s.world.flags.contains(sec.flag());
			String where = sec.region().isEmpty() ? "" : Regions.exists(sec.region()) ? Regions.get(sec.region()).name() : "";
			String name = has ? sec.name() : "???";
			row(g, lx, top + i * 13, listWidth(), cursor.scroll + i == cursor.index, has ? "ui.icon.secret" : "ui.icon.secret_dim", name,
					"", has ? Colors.TEXT : Colors.TEXT_FAINT);
		}
		if (all.isEmpty()) {
			return;
		}
		Secrets.Secret sel = all.get(Math.max(0, Math.min(cursor.index, all.size() - 1)));
		boolean has = s.world.flags.contains(sel.flag());
		int dx = lx + listWidth() + 14;
		int dw = r[0] + r[2] - dx - 10;
		int dy = top;
		boolean somewhere = sel.region().isEmpty();
		boolean been = somewhere || s.world.visited.contains(sel.region());
		String place = somewhere ? "Anywhere at all" : been ? Regions.get(sel.region()).name() : "Somewhere you haven't been";
		f.shadow(g, Hud.clip(f, has ? sel.name() : "Not found yet", dw), dx, dy, has ? Colors.GOLD_LIGHT : Colors.TEXT_DIM);
		f.draw(g, Hud.clip(f, place, dw), dx, dy + 11, Colors.TEAL);
		int ly = dy + 25;
		String text = has ? sel.kept() : been ? sel.hint() : "Go and see the place first.";
		for (String l : f.wrap(text, dw)) {
			f.draw(g, l, dx, ly, has ? Colors.TEXT : Colors.TEXT_DIM);
			ly += 10;
		}
		int my = r[1] + r[3] - 12 - Secrets.MILESTONES.size() * 10;
		f.draw(g, "For finding them", dx, my - 11, Colors.GOLD);
		for (Secrets.Milestone m : Secrets.MILESTONES) {
			int need = m.count() < 0 ? all.size() : m.count();
			boolean got = found >= need;
			String label = (m.count() < 0 ? "All" : need + "") + ": " + Items.get(m.item()).name();
			f.draw(g, Hud.clip(f, label, dw - 10), dx, my, got ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
			my += 10;
		}
	}

	// --- the bestiary ----------------------------------------------------------------------------

	private void renderBeasts(Canvas g, int[] r) {
		Font f = game.font();
		SaveGame s = save();
		List<Bestiary.Page> pages = Bestiary.pages();
		int full = Bestiary.fullPages(s);
		int lx = r[0] + 10;
		String head = "Full pages: " + full + " of " + pages.size();
		f.shadow(g, head, lx, r[1] + 28, Colors.GOLD_LIGHT);
		int top = listTop();
		for (int i = 0; i < visibleRows() && cursor.scroll + i < pages.size(); i++) {
			Bestiary.Page p = pages.get(cursor.scroll + i);
			int met = 0;
			for (String foe : p.foes()) {
				if (Bestiary.kills(s, foe) > 0) {
					met++;
				}
			}
			boolean been = met > 0 || s.world.visited.contains(p.region().id());
			boolean done = met == p.foes().size();
			plainRow(g, lx, top + i * 13, listWidth(), cursor.scroll + i == cursor.index, been ? p.region().name() : "???",
					met + "/" + p.foes().size(), done ? Colors.GREEN_LIGHT : been ? Colors.TEXT : Colors.TEXT_FAINT);
		}
		int my = r[1] + r[3] - 9 - Bestiary.MILESTONES.length * 10;
		f.draw(g, "For full pages", lx, my - 11, Colors.GOLD);
		for (int[] m : Bestiary.MILESTONES) {
			int need = m[0] < 0 ? pages.size() : m[0];
			String label = (m[0] < 0 ? "All" : need + "") + ": " + Items.get(Bestiary.CHARMS[m[1]]).name();
			f.draw(g, Hud.clip(f, label, listWidth()), lx, my, full >= need ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
			my += 10;
		}
		Bestiary.Page p = pages.get(Math.max(0, Math.min(cursor.index, pages.size() - 1)));
		int dx = lx + listWidth() + 12;
		int dw = r[0] + r[2] - dx - 10;
		int dy = r[1] + 28;
		boolean charm = s.world.flags.contains(Bestiary.flag(p.region().id()));
		String note = charm ? "Page charm: +10% damage" : "Beat them all once";
		int nw = f.width(note);
		boolean been = s.world.visited.contains(p.region().id());
		f.shadow(g, Hud.clip(f, been ? p.region().name() : "Not been there", dw - nw - 6), dx, dy, Colors.TEAL);
		f.draw(g, note, dx + dw - nw, dy, charm ? Colors.GREEN_LIGHT : Colors.TEXT_FAINT);
		dy += 13;
		for (String foe : p.foes()) {
			beast(g, dx, dy, dw, foe, Bestiary.kills(s, foe));
			dy += CARD_H;
		}
	}

	/** One foe's card: its picture (a shape until it has been beaten), its name, the count and a line about it. */
	private void beast(Canvas g, int x, int y, int w, String foe, long kills) {
		Font f = game.font();
		boolean met = kills > 0;
		// a foe not met yet is a dark shape against a little light
		g.rect(x, y, 44, CARD_H - 3, met ? 0xFF150F22 : 0xFF2C2440);
		g.rect(x, y + CARD_H - 11, 44, 8, met ? 0xFF241A36 : 0xFF3A3052);
		g.frame(x, y, 44, CARD_H - 3, met ? 0xFF6E5A96 : 0xFF3D2F57);
		int beat = met ? (int) (game.time() / 0.4f + foe.length()) % 2 : 0;
		g.draw(game.atlas().get(Enemies.get(foe).sprite() + ".l." + beat), x + 22, y + CARD_H - 6, met ? Canvas.WHITE : 0xFF100A18);
		int tx = x + 50;
		String count = met ? "x " + kills : "";
		f.shadow(g, Hud.clip(f, met ? Enemies.get(foe).name() : "???", w - 54 - f.width(count)), tx, y + 2,
				met ? Enemies.get(foe).elite() ? Colors.ORANGE : Colors.TEXT : Colors.TEXT_FAINT);
		f.draw(g, count, x + w - f.width(count), y + 2, Colors.GOLD);
		int ly = y + 14;
		for (String l : f.wrap(met ? Bestiary.line(foe) : "Not beaten yet.", w - 50)) {
			f.draw(g, l, tx, ly, met ? Colors.TEXT_DIM : Colors.TEXT_FAINT);
			ly += 10;
		}
	}

	// --- the songbook ------------------------------------------------------------------------------

	private java.util.Set<String> known = java.util.Set.of();

	private void playSong(String track) {
		if (!known.contains(track)) {
			say("You haven't heard this one yet.");
			game.audio().play("deny", 0.4f, 1f);
		} else if (game.settings().musicLevel == 0) {
			say("The music is off in the settings.");
			game.audio().play("deny", 0.4f, 1f);
		} else if (track.equals(world.songbookSong())) {
			world.playSong(null);
			say("Back to what this place plays.");
		} else {
			world.playSong(track);
		}
	}

	private void renderSongs(Canvas g, int[] r) {
		Font f = game.font();
		List<Songs.Song> all = Songs.all();
		int have = 0;
		for (Songs.Song s : all) {
			if (known.contains(s.track())) {
				have++;
			}
		}
		int lx = r[0] + 10;
		f.shadow(g, "Songs heard: " + have + " of " + all.size(), lx, r[1] + 28, Colors.GOLD_LIGHT);
		String on = world.songbookSong();
		int top = listTop();
		for (int i = 0; i < visibleRows() && cursor.scroll + i < all.size(); i++) {
			Songs.Song s = all.get(cursor.scroll + i);
			boolean has = known.contains(s.track());
			boolean plays = s.track().equals(on);
			plainRow(g, lx, top + i * 13, listWidth(), cursor.scroll + i == cursor.index, has ? s.title() : "???", plays ? "    " : "",
					plays ? Colors.GREEN_LIGHT : has ? Colors.TEXT : Colors.TEXT_FAINT);
			if (plays) {
				bars(g, lx + listWidth() - 10, top + i * 13 + 9, 6, Colors.GREEN_LIGHT);
			}
		}
		Songs.Song sel = all.get(Math.max(0, Math.min(cursor.index, all.size() - 1)));
		boolean has = known.contains(sel.track());
		boolean plays = sel.track().equals(on);
		int dx = lx + listWidth() + 14;
		int dw = r[0] + r[2] - dx - 10;
		int cx = dx + dw / 2;
		int by = top + 82;
		// the music box from home, on a shelf, with the notes coming out of it while it plays
		Sprite corner = game.atlas().get("ui.song_corner").within(cx, top, dx, top, dx + dw, top + 84);
		g.draw(corner, cx, top);
		g.frame(dx, top, dw, 84, 0xFF3D2F57);
		int hop = plays && (int) (game.time() * 4) % 2 == 0 ? 1 : 0;
		int foot = by - 5;
		g.draw(game.atlas().get("ui.gramophone"), cx, foot - hop, has ? Canvas.WHITE : 0xFF4A3E5E);
		if (plays) {
			// the light runs round on the record
			for (int i = 0; i < 2; i++) {
				double turn = game.time() * 4.2 + i * Math.PI;
				for (int k = 0; k < 3; k++) {
					float far = 9 + k * 3.4f;
					g.rect(Math.round(cx - 3 + Math.cos(turn) * far), Math.round(foot - hop - 23.2f + Math.sin(turn) * far * 0.27f), 2, 1, 0x70FFFFFF);
				}
			}
			for (int i = 0; i < 5; i++) {
				float t = (game.time() * 0.4f + i * 0.2f) % 1f;
				int a = (int) (240 * Math.min(1, (1 - t) * 1.6f));
				float side = i % 2 == 0 ? 1 : -1;
				g.draw(game.atlas().get("fx.note." + i % 2), g.snap(cx + side * (18 + t * 56) + (float) Math.sin(t * 9 + i) * 3), g.snap(foot - 50 - (float) Math.sin(t * 2.6f) * 18),
						a << 24 | new int[] {0xFFE07A, 0xB4D86B, 0x62B6DF, 0xE486AD, 0xF6B93B}[i]);
			}
			bars(g, dx + 8, by - 9, 22, Colors.GREEN_LIGHT);
			bars(g, dx + 20, by - 9, 16, Colors.TEAL);
		}
		int y = top + 90;
		f.shadow(g, Hud.clip(f, has ? sel.title() : "Not heard yet", dw), dx, y, has ? Colors.GOLD_LIGHT : Colors.TEXT_DIM);
		y += 12;
		for (String l : f.wrap(has ? sel.where() : "It's out there somewhere. Keep walking.", dw)) {
			f.draw(g, l, dx, y, has ? Colors.TEAL : Colors.TEXT_FAINT);
			y += 10;
		}
		if (has) {
			String key = game.input().key(Button.CONFIRM);
			f.draw(g, plays ? key + " to stop" : key + " to play", dx, y + 4, Colors.TEXT_DIM);
			if (plays) {
				f.draw(g, Hud.clip(f, "Stays on till you travel", dw), dx, y + 15, Colors.TEXT_FAINT);
			}
		}
	}

	/** Four little bars that jump about while a song is on. */
	private void bars(Canvas g, int x, int bottom, int tall, int color) {
		for (int i = 0; i < 4; i++) {
			int h = 1 + Math.round((tall - 1) * (0.5f + 0.5f * (float) Math.sin(game.time() * (5 + i * 1.7f) + i * 2)));
			g.rect(x + i * 2, bottom - h, 1, h, color);
		}
	}

	private int[] pickerRect() {
		int w = 200;
		int h = 24 + Math.min(PICKER_ROWS, picker.size()) * 13 + PICKER_NOTES;
		return new int[] {(game.viewWidth() - w) / 2, (game.viewHeight() - h) / 2, w, h};
	}

	private void renderPicker(Canvas g) {
		Font f = game.font();
		int[] r = pickerRect();
		g.rect(0, 0, g.width(), g.height(), 0x66000000);
		game.ui().panel(g, r[0], r[1], r[2], r[3], Ui.Style.GOLD);
		f.shadow(g, "Choose " + SLOT_NAMES[pickerSlot].toLowerCase(Locale.ROOT), r[0] + 8, r[1] + 6, Colors.GOLD_LIGHT);
		int start = pickerCursor.scroll;
		for (int i = 0; i < PICKER_ROWS && start + i < picker.size(); i++) {
			String id = picker.get(start + i);
			ItemDef d = id.isEmpty() ? null : Items.get(id);
			String name = d == null ? "(nothing)" : d.name();
			String right = d == null ? "" : pickerSlot == 4 ? "x" + save().hero.count(id) : d.level() > save().hero.level ? "Lv " + d.level() : statShort(d);
			int color = d != null && d.equippable() && d.level() > save().hero.level ? Colors.TEXT_FAINT : Colors.TEXT;
			int y = r[1] + 18 + i * 13;
			row(g, r[0] + 4, y, r[2] - 8, start + i == pickerCursor.index, d == null ? "ui.icon.empty" : d.icon(), name, right, color);
			int better = d == null || right.isEmpty() || color == Colors.TEXT_FAINT ? 0 : Gear.better(save().hero, d);
			if (better != 0) {
				Gear.arrow(g, r[0] + r[2] - 16 - f.width(right), y + 4, better > 0);
			}
		}
		int line = r[1] + r[3] - PICKER_NOTES - 1;
		g.rect(r[0] + 8, line, r[2] - 16, 1, 0x40F6B93B);
		String id = picker.get(pickerCursor.index);
		if (id.isEmpty()) {
			text(g, pickerSlot == 4 ? "Nothing on the quick key." : "Nothing in this place.", r[0] + 8, line + 5, r[2] - 16, 1);
		} else {
			ItemDef d = Items.get(id);
			int used = Gear.draw(g, f, save().hero, d, r[0] + 8, line + 5, r[2] - 16);
			if (used == 0) {
				text(g, d.desc(), r[0] + 8, line + 5, r[2] - 16, 3);
			}
		}
	}

	private static String statShort(ItemDef d) {
		if (d.atk() > 0) {
			return "ATK " + d.atk();
		}
		if (d.def() > 0) {
			return "DEF " + d.def();
		}
		return "";
	}

	@Override
	public boolean coversHud() {
		return true;
	}
}
