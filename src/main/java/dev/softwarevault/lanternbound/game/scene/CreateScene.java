package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.coop.PartnerCard;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
import dev.softwarevault.lanternbound.game.gfx.Sprite;
import dev.softwarevault.lanternbound.game.gfx.Ui;
import dev.softwarevault.lanternbound.game.input.Input;
import dev.softwarevault.lanternbound.game.input.Input.Button;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Mth;

/** Naming the hero and picking how they look. Co-op stories also set up the second hero. */
public final class CreateScene extends Scene {
	private static final int MAX_NAME = 12;
	private static final String[] SUGGESTIONS = {"Wren", "Juniper", "Ash", "Tomas", "Ivy", "Rook", "Nell", "Odo", "Marlow", "Kit", "Sorrel", "Bea"};

	private enum Step {
		NAME, LOOK, PARTNER_KIND, PARTNER_NAME, PARTNER_LOOK, CARD
	}

	private final int slot;
	private final boolean coop;
	private Step step = Step.NAME;
	private final StringBuilder name = new StringBuilder();
	private final StringBuilder partnerName = new StringBuilder();
	private final SaveGame.Look look = new SaveGame.Look();
	private final SaveGame.Look partnerLook = new SaveGame.Look();
	private int row;
	private int kind;
	private PartnerCard.Card card;
	private String error = "";
	private float errorTime;
	private int suggestion;

	public CreateScene(Game game, int slot, boolean coop) {
		super(game);
		this.slot = slot;
		this.coop = coop;
		suggestion = game.rng.nextInt(SUGGESTIONS.length);
		// your own hero wears your Minecraft skin unless you pick colours yourself
		look.ownSkin = true;
		partnerLook.hair = 3;
		partnerLook.cloak = 2;
		partnerLook.skin = 1;
	}

	@Override
	public boolean wantsText() {
		return step == Step.NAME || step == Step.PARTNER_NAME;
	}

	@Override
	public boolean opaque() {
		return true;
	}

	private StringBuilder field() {
		return step == Step.PARTNER_NAME ? partnerName : name;
	}

	@Override
	public void tick(float dt) {
		super.tick(dt);
		errorTime -= dt;
		Input in = game.input();
		switch (step) {
			case NAME, PARTNER_NAME -> tickName(in);
			case LOOK -> tickLook(in, look, () -> step = coop ? Step.PARTNER_KIND : null, () -> step = Step.NAME);
			case PARTNER_LOOK -> tickLook(in, partnerLook, () -> step = null, () -> step = Step.PARTNER_NAME);
			case PARTNER_KIND -> tickKind(in);
			case CARD -> {
				if (in.pressed(Button.BACK)) {
					step = Step.PARTNER_KIND;
				} else if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || in.clicked()) {
					step = null;
				}
			}
		}
		if (step == null) {
			begin();
		}
	}

	private static final int W = 260;
	private static final int H = 150;

	private int left() {
		return (game.viewWidth() - W) / 2;
	}

	private int top() {
		return (game.viewHeight() - H) / 2;
	}

	/** The two buttons under the name: 0 goes on, 1 goes back. */
	private int[] button(int i) {
		return new int[] {left() + 12 + i * 72, top() + 122, 66, 15};
	}

	private boolean onButton(Input in, int i) {
		int[] b = button(i);
		return in.clicked() && in.mouseIn(b[0], b[1], b[2], b[3]);
	}

	private void tickName(Input in) {
		StringBuilder f = field();
		for (char c : in.typed().toCharArray()) {
			if (f.length() < MAX_NAME && (Character.isLetterOrDigit(c) || c == ' ' && f.length() > 0 || c == '-' || c == '\'')) {
				f.append(c);
				game.audio().play("type", 0.3f, game.rng.range(0.95f, 1.1f));
			}
		}
		for (int i = 0; i < in.backspaces() && f.length() > 0; i++) {
			f.setLength(f.length() - 1);
		}
		if (in.pressed(Button.UP) || in.pressed(Button.DOWN)) {
			suggestion = Math.floorMod(suggestion + (in.pressed(Button.UP) ? -1 : 1), SUGGESTIONS.length);
			f.setLength(0);
			f.append(SUGGESTIONS[suggestion]);
		}
		if (in.pressed(Button.BACK) || onButton(in, 1)) {
			if (step == Step.PARTNER_NAME) {
				step = Step.PARTNER_KIND;
			} else {
				close();
			}
			return;
		}
		if (in.pressed(Button.CONFIRM) || onButton(in, 0)) {
			String n = f.toString().strip();
			if (n.isEmpty()) {
				f.append(SUGGESTIONS[suggestion]);
				return;
			}
			f.setLength(0);
			f.append(n);
			game.audio().play("select", 0.5f, 1f);
			step = step == Step.NAME ? Step.LOOK : Step.PARTNER_LOOK;
			row = 0;
		}
	}

	/**
	 * Rows of the look screen: whose colours to wear (your own hero only), skin, hair, cloak, done.
	 * {@code row} counts from the first row shown.
	 */
	private static final int WEAR = 0;
	private static final int SKIN = 1;
	private static final int HAIR = 2;
	private static final int CLOAK = 3;
	private static final int DONE = 4;

	private int firstRow(SaveGame.Look l) {
		return l == look ? WEAR : SKIN;
	}

	private void tickLook(Input in, SaveGame.Look l, Runnable next, Runnable back) {
		int rows = DONE + 1 - firstRow(l);
		if (in.repeat(Button.UP)) {
			row = (row + rows - 1) % rows;
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.DOWN)) {
			row = (row + 1) % rows;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		int dir = in.repeat(Button.LEFT) ? -1 : in.repeat(Button.RIGHT) ? 1 : 0;
		boolean done = false;
		for (int i = 0; i < rows; i++) {
			if (in.hover(left() + 8, top() + 29 + i * 19, 140, 16)) {
				row = i;
				if (in.clicked()) {
					// the arrow on the left goes back, a click anywhere else on the row goes on
					dir = in.mouseX() > left() + 62 && in.mouseX() < left() + 76 ? -1 : 1;
					done = row + firstRow(l) == DONE;
				}
			}
		}
		int at = row + firstRow(l);
		if (dir != 0 && at != DONE) {
			switch (at) {
				case WEAR -> l.ownSkin = !l.ownSkin;
				case SKIN -> l.skin = Math.floorMod(l.skin + dir, Hero.SKIN.length);
				case HAIR -> l.hair = Math.floorMod(l.hair + dir, Hero.HAIR.length);
				default -> l.cloak = Math.floorMod(l.cloak + dir, Hero.CLOAK.length);
			}
			if (at != WEAR) {
				// picking a colour means wearing the picked colours
				l.ownSkin = false;
			}
			game.audio().play("tick", 0.35f, 1.2f);
		}
		if (in.pressed(Button.BACK)) {
			back.run();
			return;
		}
		if (done || (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT)) && at == DONE) {
			game.audio().play("select", 0.5f, 1f);
			next.run();
		} else if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT)) {
			row = rows - 1;
		}
	}

	private void tickKind(Input in) {
		if (in.repeat(Button.UP) || in.repeat(Button.DOWN)) {
			kind = 1 - kind;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		boolean hit = false;
		for (int i = 0; i < 2; i++) {
			if (in.hover(left() + 8, top() + 34 + i * 34, W - 16, 30)) {
				kind = i;
				hit = in.clicked();
			}
		}
		if (in.pressed(Button.BACK)) {
			step = Step.LOOK;
			return;
		}
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT) || hit) {
			if (kind == 0) {
				card = PartnerCard.decode(game.core.platform.clipboard());
				if (card == null) {
					error = "No partner card on the clipboard. Your friend copies theirs from their story menu.";
					errorTime = 4;
					game.audio().play("deny", 0.4f, 1f);
					return;
				}
				step = Step.CARD;
			} else {
				step = Step.PARTNER_NAME;
			}
			game.audio().play("select", 0.5f, 1f);
		}
	}

	private void begin() {
		String heroName = name.toString();
		game.audio().play("begin", 0.7f, 1f);
		game.newGame(slot, heroName, look, coop, save -> {
			if (!coop) {
				return;
			}
			if (card != null) {
				// joining a friend: take their co-op id outright
				String own = save.coop.coopId;
				save.coop.coopId = "";
				PartnerCard.apply(card, save);
				if (save.coop.coopId.isEmpty()) {
					save.coop.coopId = own;
				}
			} else {
				PartnerCard.localPartner(save, partnerName.toString(), partnerLook);
			}
		});
	}

	// --- drawing --------------------------------------------------------------------

	@Override
	public void render(Canvas g, float alpha) {
		TitleScene.drawSky(g, game, game.time(), new float[0], new float[0], new float[0]);
		Ui ui = game.ui();
		Font f = game.font();
		int w = W;
		int h = H;
		int x = left();
		int y = top();
		ui.panel(g, x, y, w, h, Ui.Style.NORMAL);
		switch (step == null ? Step.LOOK : step) {
			case NAME, PARTNER_NAME -> {
				boolean partner = step == Step.PARTNER_NAME;
				f.shadow(g, partner ? "Who travels with you?" : "What is your name, little lamplighter?", x + 12, y + 12, Colors.GOLD_LIGHT);
				ui.panel(g, x + 12, y + 44, w - 96, 22, Ui.Style.LIGHT);
				String text = field().toString();
				boolean blink = (int) (game.time() * 2) % 2 == 0;
				f.draw(g, text + (blink && text.length() < MAX_NAME ? "_" : ""), x + 22, y + 51, 0xFF3A2618);
				f.draw(g, "Type a name. Up and down for", x + 12, y + 80, Colors.TEXT_DIM);
				f.draw(g, "ideas.", x + 12, y + 90, Colors.TEXT_DIM);
				f.draw(g, "Enter to go on, Esc to go back.", x + 12, y + 104, Colors.TEXT_FAINT);
				for (int i = 0; i < 2; i++) {
					int[] b = button(i);
					ui.button(g, b[0], b[1], b[2], b[3], i == 0 ? "Go on" : "Back", game.input().mouseIn(b[0], b[1], b[2], b[3]), true);
				}
				stand(g, partner ? partnerLook : look, x + w - 40, y + 30, true);
			}
			case LOOK, PARTNER_LOOK -> drawLook(g, x, y, w, step == Step.PARTNER_LOOK ? partnerLook : look,
					step == Step.PARTNER_LOOK ? partnerName.toString() : name.toString());
			case PARTNER_KIND -> {
				f.shadow(g, "Your co-op partner", x + 12, y + 12, Colors.GOLD_LIGHT);
				String[] options = {"Use my friend's partner card", "Make a travelling companion"};
				String[] notes = {"Your friend copies their card, then you press Enter here.",
						"Someone of your own making. Swap in a friend's card any time."};
				for (int i = 0; i < 2; i++) {
					int oy = y + 36 + i * 34;
					if (kind == i) {
						game.ui().chosen(g, x + 8, oy - 2, w - 16, 30);
						ui.cursor(g, x + 12, oy + 1, game.time());
					}
					f.shadow(g, options[i], x + 26, oy + 1, kind == i ? Colors.GOLD_LIGHT : Colors.TEXT);
					f.draw(g, notes[i], x + 26, oy + 13, Colors.TEXT_FAINT);
				}
				f.draw(g, "Both of you fight in every battle. Co-op quests count", x + 12, y + 110, Colors.TEXT_DIM);
				f.draw(g, "what you both do in SkyBlock once you swap cards.", x + 12, y + 121, Colors.TEXT_DIM);
				if (errorTime > 0) {
					for (int i = 0; i < f.wrap(error, w - 20).size(); i++) {
						f.draw(g, f.wrap(error, w - 20).get(i), x + 12, y + h + 6 + i * 10, Mth.withAlpha(Colors.RED_LIGHT, Math.min(1, errorTime)));
					}
				}
			}
			case CARD -> {
				f.shadow(g, "Partner found!", x + 12, y + 12, Colors.GOLD_LIGHT);
				Hero.paintTall(g, game, card.look(), x + w / 2, y + 93, true, false);
				f.centered(g, card.name() + ", level " + card.level(), x + w / 2f, y + 98, Colors.TEXT);
				if (!card.player().isEmpty()) {
					f.centered(g, "played by " + card.player(), x + w / 2f, y + 110, Colors.TEXT_DIM);
				}
				f.centered(g, "Enter to begin together", x + w / 2f, y + 130, Colors.TEXT_FAINT);
			}
		}
	}

	/** Someone in full in a lit corner, with its top edge at y. */
	private void stand(Canvas g, SaveGame.Look l, int cx, int y, boolean wave) {
		g.sprite(game.atlas().get("ui.niche.hero"), cx - 30, y, 1, Canvas.WHITE);
		Hero.paintTall(g, game, l, cx, y + 80, wave && game.time() % 6 < 1.5f, false);
	}

	private void drawLook(Canvas g, int x, int y, int w, SaveGame.Look l, String who) {
		Font f = game.font();
		f.shadow(g, who, x + 12, y + 12, Colors.GOLD_LIGHT);
		String[] dirs = {"d", "r", "u", "l"};
		String dir = dirs[(int) (game.time() / 1.4f) % 4];
		stand(g, l, x + 188, y + 30, false);
		// the same hero the size they walk the isles, going round
		Sprite dark = game.atlas().get("fx.shadow");
		g.sprite(dark, x + 236 - dark.w() / 2f, y + 117 - dark.h() / 2f, 1, 0x60000000);
		Hero.paint(g, game, l, "walk" + dir + ((int) (game.time() * 9) % Hero.WALK), x + 236, y + 117, 1, 255, 0);
		boolean known = game.skinTones() != null;
		String[] labels = {"Wear", "Skin", "Hair", "Cloak", "Done"};
		String[] values = {l.ownSkin ? known ? "Your skin" : "Your skin..." : "Chosen", (l.skin + 1) + " / " + Hero.SKIN.length,
				Hero.HAIR_NAMES[l.hair % Hero.HAIR_NAMES.length], Hero.CLOAK_NAMES[l.cloak % Hero.CLOAK_NAMES.length], ""};
		int first = firstRow(l);
		for (int i = first; i <= DONE; i++) {
			int ry = y + 32 + (i - first) * 19;
			boolean sel = row == i - first;
			if (sel) {
				game.ui().chosen(g, x + 8, ry - 3, 140, 16);
				game.ui().cursor(g, x + 11, ry, game.time());
			}
			f.shadow(g, labels[i], x + 24, ry, sel ? Colors.GOLD_LIGHT : Colors.TEXT);
			if (!values[i].isEmpty()) {
				// the picked colours rest while the skin's colours are worn
				boolean resting = l.ownSkin && i != WEAR;
				f.draw(g, "< " + values[i] + " >", x + 66, ry, resting ? Colors.TEXT_FAINT : sel ? Colors.TEXT : Colors.TEXT_DIM);
			}
		}
		f.draw(g, "Left and right to change.", x + 12, y + 126, Colors.TEXT_FAINT);
		if (l.ownSkin) {
			f.draw(g, "The colours of your Minecraft skin.", x + 12, y + 137, Colors.TEXT_FAINT);
		}
	}
}
