package dev.softwarevault.lanternbound.game.scene;

import dev.softwarevault.lanternbound.game.Game;
import dev.softwarevault.lanternbound.game.Scene;
import dev.softwarevault.lanternbound.game.coop.PartnerCard;
import dev.softwarevault.lanternbound.game.entity.Hero;
import dev.softwarevault.lanternbound.game.gfx.Canvas;
import dev.softwarevault.lanternbound.game.gfx.Colors;
import dev.softwarevault.lanternbound.game.gfx.Font;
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
		if (in.pressed(Button.BACK)) {
			if (step == Step.PARTNER_NAME) {
				step = Step.PARTNER_KIND;
			} else {
				close();
			}
			return;
		}
		if (in.pressed(Button.CONFIRM)) {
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

	private void tickLook(Input in, SaveGame.Look l, Runnable next, Runnable back) {
		if (in.repeat(Button.UP)) {
			row = (row + 3) % 4;
			game.audio().play("tick", 0.3f, 1.1f);
		} else if (in.repeat(Button.DOWN)) {
			row = (row + 1) % 4;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		int dir = in.repeat(Button.LEFT) ? -1 : in.repeat(Button.RIGHT) ? 1 : 0;
		if (dir != 0 && row < 3) {
			switch (row) {
				case 0 -> l.skin = Math.floorMod(l.skin + dir, Hero.SKIN.length);
				case 1 -> l.hair = Math.floorMod(l.hair + dir, Hero.HAIR.length);
				default -> l.cloak = Math.floorMod(l.cloak + dir, Hero.CLOAK.length);
			}
			game.audio().play("tick", 0.35f, 1.2f);
		}
		if (in.pressed(Button.BACK)) {
			back.run();
			return;
		}
		if ((in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT)) && row == 3) {
			game.audio().play("select", 0.5f, 1f);
			next.run();
		} else if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT)) {
			row = 3;
		}
	}

	private void tickKind(Input in) {
		if (in.repeat(Button.UP) || in.repeat(Button.DOWN)) {
			kind = 1 - kind;
			game.audio().play("tick", 0.3f, 1.1f);
		}
		if (in.pressed(Button.BACK)) {
			step = Step.LOOK;
			return;
		}
		if (in.pressed(Button.CONFIRM) || in.pressed(Button.INTERACT)) {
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
		int w = 260;
		int h = 150;
		int x = (g.width() - w) / 2;
		int y = (g.height() - h) / 2;
		ui.panel(g, x, y, w, h, Ui.Style.NORMAL);
		switch (step == null ? Step.LOOK : step) {
			case NAME, PARTNER_NAME -> {
				boolean partner = step == Step.PARTNER_NAME;
				f.shadow(g, partner ? "Who travels with you?" : "What is your name, little lamplighter?", x + 12, y + 12, Colors.GOLD_LIGHT);
				ui.panel(g, x + 40, y + 50, w - 80, 22, Ui.Style.LIGHT);
				String text = field().toString();
				boolean blink = (int) (game.time() * 2) % 2 == 0;
				f.draw(g, text + (blink && text.length() < MAX_NAME ? "_" : ""), x + 50, y + 57, 0xFF3A2618);
				f.draw(g, "Type a name. Up and down for ideas.", x + 12, y + 86, Colors.TEXT_DIM);
				f.draw(g, "Enter to go on, Esc to go back.", x + 12, y + 98, Colors.TEXT_FAINT);
				Hero.paint(g, game, partner ? partnerLook : look, "idled" + ((int) (game.time() * 2) % 2), x + w - 30, y + 120, 2, 255, 0);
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
						g.rect(x + 8, oy - 2, w - 16, 30, 0x40F6B93B);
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
				Hero.paint(g, game, card.look(), "walkd" + ((int) (game.time() * 6) % 4), x + w / 2f, y + 90, 3, 255, 0);
				f.centered(g, card.name() + ", level " + card.level(), x + w / 2f, y + 98, Colors.TEXT);
				if (!card.player().isEmpty()) {
					f.centered(g, "played by " + card.player(), x + w / 2f, y + 110, Colors.TEXT_DIM);
				}
				f.centered(g, "Enter to begin together", x + w / 2f, y + 130, Colors.TEXT_FAINT);
			}
		}
	}

	private void drawLook(Canvas g, int x, int y, int w, SaveGame.Look l, String who) {
		Font f = game.font();
		f.shadow(g, who, x + 12, y + 12, Colors.GOLD_LIGHT);
		String[] dirs = {"d", "r", "u", "l"};
		String dir = dirs[(int) (game.time() / 1.4f) % 4];
		Hero.paint(g, game, l, "walk" + dir + ((int) (game.time() * 6) % 4), x + 196, y + 112, 4, 255, 0);
		String[] labels = {"Skin", "Hair", "Cloak", "Done"};
		String[] values = {(l.skin + 1) + " / " + Hero.SKIN.length, Hero.HAIR_NAMES[l.hair % Hero.HAIR_NAMES.length],
				Hero.CLOAK_NAMES[l.cloak % Hero.CLOAK_NAMES.length], ""};
		for (int i = 0; i < 4; i++) {
			int ry = y + 36 + i * 22;
			boolean sel = row == i;
			if (sel) {
				g.rect(x + 8, ry - 3, 140, 16, 0x40F6B93B);
				game.ui().cursor(g, x + 11, ry, game.time());
			}
			f.shadow(g, labels[i], x + 24, ry, sel ? Colors.GOLD_LIGHT : Colors.TEXT);
			if (!values[i].isEmpty()) {
				f.draw(g, "< " + values[i] + " >", x + 66, ry, sel ? Colors.TEXT : Colors.TEXT_DIM);
			}
		}
		f.draw(g, "Left and right to change.", x + 12, y + 128, Colors.TEXT_FAINT);
	}
}
