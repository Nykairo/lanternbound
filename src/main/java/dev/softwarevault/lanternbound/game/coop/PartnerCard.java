package dev.softwarevault.lanternbound.game.coop;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.CRC32;

import dev.softwarevault.lanternbound.game.combat.HeroStats;
import dev.softwarevault.lanternbound.game.content.Hats;
import dev.softwarevault.lanternbound.game.look.HeroLook;
import dev.softwarevault.lanternbound.game.quest.Quests;
import dev.softwarevault.lanternbound.game.data.Items;
import dev.softwarevault.lanternbound.game.quest.QuestDef;
import dev.softwarevault.lanternbound.game.quest.QuestState;
import dev.softwarevault.lanternbound.game.save.SaveGame;
import dev.softwarevault.lanternbound.game.util.Json;

/**
 * Co-op without a server: each player copies a short "partner card" and sends it to the
 * other (Discord, chat, anywhere). Importing a card brings in the friend's character and
 * their progress on the co-op quests you share.
 */
public final class PartnerCard {
	public static final String PREFIX = "LBP1:";

	public record Card(String name, SaveGame.Look look, int level, String weapon, String armor, String charm1, String charm2,
			String coopId, String player, Map<String, double[]> progress, List<String> flags) {
	}

	private PartnerCard() {
	}

	/** {@code mine}: the colours of the player's own skin (or null), so a friend sees the hero as they do. */
	public static String encode(SaveGame save, Quests quests, int[] mine) {
		Map<String, Object> m = new LinkedHashMap<>();
		m.put("name", save.hero.name);
		m.put("skin", (long) save.hero.look.skin);
		m.put("hair", (long) save.hero.look.hair);
		m.put("cloak", (long) save.hero.look.cloak);
		if (save.hero.look.ownSkin && mine != null || save.hero.look.tones != null) {
			m.put("tones", HeroLook.write(HeroLook.resolve(save.hero.look, mine)));
		}
		if (!save.hero.look.hat.isEmpty()) {
			m.put("hat", save.hero.look.hat);
		}
		m.put("level", (long) save.hero.level);
		m.put("weapon", save.hero.weapon);
		m.put("armor", save.hero.armor);
		m.put("charm1", save.hero.charm1);
		m.put("charm2", save.hero.charm2);
		m.put("coop", save.coop == null ? "" : save.coop.coopId);
		m.put("player", save.ownerName == null ? "" : save.ownerName);
		Map<String, Object> progress = new LinkedHashMap<>();
		for (QuestState q : save.quests.active) {
			QuestDef def = quests.get(q.id);
			if (def != null && def.type == QuestDef.Type.COOP) {
				List<Object> values = new ArrayList<>();
				for (double v : q.progress) {
					values.add(v);
				}
				progress.put(q.id, values);
			}
		}
		m.put("progress", progress);
		List<Object> flags = new ArrayList<>();
		for (String f : save.world.flags) {
			if (f.startsWith("boss.") || f.startsWith("lit.")) {
				flags.add(f);
			}
		}
		m.put("flags", flags);
		byte[] body = Json.write(m).getBytes(StandardCharsets.UTF_8);
		String data = Base64.getUrlEncoder().withoutPadding().encodeToString(body);
		return PREFIX + data + ":" + checksum(data);
	}

	/** Reads a card, or returns null if it isn't one (or got mangled on the way). */
	@SuppressWarnings("unchecked")
	public static Card decode(String text) {
		if (text == null) {
			return null;
		}
		String t = text.strip();
		int start = t.indexOf(PREFIX);
		if (start < 0) {
			return null;
		}
		t = t.substring(start + PREFIX.length());
		int colon = t.lastIndexOf(':');
		if (colon <= 0) {
			return null;
		}
		String data = t.substring(0, colon);
		String sum = t.substring(colon + 1).split("\\s")[0];
		if (!checksum(data).equals(sum)) {
			return null;
		}
		try {
			String json = new String(Base64.getUrlDecoder().decode(data), StandardCharsets.UTF_8);
			Map<String, Object> m = (Map<String, Object>) Json.parse(json);
			SaveGame.Look look = new SaveGame.Look();
			look.skin = (int) Json.num(m, "skin", 0);
			look.hair = (int) Json.num(m, "hair", 0);
			look.cloak = (int) Json.num(m, "cloak", 0);
			look.tones = HeroLook.read(Json.str(m, "tones", ""));
			String hat = Json.str(m, "hat", "");
			look.hat = Hats.exists(hat) ? hat : "";
			Map<String, double[]> progress = new LinkedHashMap<>();
			for (Map.Entry<String, Object> e : Json.obj(m, "progress").entrySet()) {
				List<Object> values = (List<Object>) e.getValue();
				double[] arr = new double[values.size()];
				for (int i = 0; i < arr.length; i++) {
					arr[i] = ((Number) values.get(i)).doubleValue();
				}
				progress.put(e.getKey(), arr);
			}
			List<String> flags = new ArrayList<>();
			for (Object o : Json.arr(m, "flags")) {
				flags.add(String.valueOf(o));
			}
			String name = Json.str(m, "name", "Friend");
			if (name.isBlank() || name.length() > 16) {
				name = "Friend";
			}
			return new Card(name, look, (int) Math.max(1, Math.min(HeroStats.MAX_LEVEL, Json.num(m, "level", 1))),
					known(Json.str(m, "weapon", "twig_sword"), "twig_sword"), known(Json.str(m, "armor", "traveler_coat"), "traveler_coat"),
					known(Json.str(m, "charm1", ""), ""), known(Json.str(m, "charm2", ""), ""),
					Json.str(m, "coop", ""), Json.str(m, "player", ""), progress, flags);
		} catch (RuntimeException e) {
			return null;
		}
	}

	private static String known(String id, String fallback) {
		return id.isEmpty() || Items.exists(id) ? id : fallback;
	}

	/** Puts a friend's card into a co-op save. */
	public static void apply(Card card, SaveGame save) {
		if (save.coop == null) {
			save.coop = new SaveGame.Coop();
		}
		SaveGame.Coop c = save.coop;
		c.partnerName = card.name();
		c.partnerId = card.player();
		c.partner.name = card.name();
		c.partner.look.copy(card.look());
		c.partner.look.ownSkin = false;
		c.partner.level = card.level();
		c.partner.weapon = card.weapon();
		c.partner.armor = card.armor();
		c.partner.charm1 = card.charm1();
		c.partner.charm2 = card.charm2();
		c.partner.hp = -1;
		c.partner.spark = -1;
		// both saves settle on the same id (the smaller one), so they share one notice board
		if (!card.coopId().isEmpty() && (c.coopId.isEmpty() || card.coopId().compareTo(c.coopId) < 0)) {
			c.coopId = card.coopId();
			save.quests.boards.remove(dev.softwarevault.lanternbound.game.quest.QuestLog.COOP_BOARD);
		}
		c.code = "card";
		c.sharedFlags.clear();
		c.sharedFlags.addAll(card.flags());
		for (QuestState q : save.quests.active) {
			double[] theirs = card.progress().get(q.id);
			if (theirs != null) {
				q.partner = theirs.clone();
			}
		}
	}

	/** A travelling companion of your own making, for co-op saves without a friend's card yet. */
	public static void localPartner(SaveGame save, String name, SaveGame.Look look) {
		if (save.coop == null) {
			save.coop = new SaveGame.Coop();
		}
		SaveGame.Coop c = save.coop;
		c.partnerName = name;
		c.partner.name = name;
		c.partner.look.copy(look);
		c.partner.look.ownSkin = false;
		c.code = "local";
		keepUp(save);
	}

	/** A companion you made yourself grows with you and borrows sensible gear. */
	public static void keepUp(SaveGame save) {
		if (save.coop == null || !save.coop.code.equals("local")) {
			return;
		}
		SaveGame.Hero p = save.coop.partner;
		p.level = Math.max(1, save.hero.level);
		String bestWeapon = "twig_sword";
		String bestArmor = "traveler_coat";
		for (var d : Items.all()) {
			if (d.level() > p.level || d.price() <= 0) {
				continue;
			}
			if (d.type() == dev.softwarevault.lanternbound.game.data.ItemDef.Type.WEAPON && d.level() >= Items.get(bestWeapon).level() && d.level() <= p.level - 2) {
				bestWeapon = d.id();
			} else if (d.type() == dev.softwarevault.lanternbound.game.data.ItemDef.Type.ARMOR && d.level() >= Items.get(bestArmor).level() && d.level() <= p.level - 2) {
				bestArmor = d.id();
			}
		}
		p.weapon = bestWeapon;
		p.armor = bestArmor;
	}

	private static String checksum(String data) {
		CRC32 crc = new CRC32();
		crc.update(data.getBytes(StandardCharsets.US_ASCII));
		return Long.toString(crc.getValue(), 36);
	}
}
