package dev.softwarevault.lanternbound.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import tech.thatgravyboat.skyblockapi.api.area.rift.RiftAPI;
import tech.thatgravyboat.skyblockapi.api.area.slayer.SlayerType;
import tech.thatgravyboat.skyblockapi.api.data.SkyBlockCategory;
import tech.thatgravyboat.skyblockapi.api.data.SkyBlockRarity;
import tech.thatgravyboat.skyblockapi.api.datatype.DataTypeItemStackKt;
import tech.thatgravyboat.skyblockapi.api.datatype.DataTypes;
import tech.thatgravyboat.skyblockapi.api.profile.StatsAPI;
import tech.thatgravyboat.skyblockapi.api.profile.hotf.HotfAPI;
import tech.thatgravyboat.skyblockapi.api.profile.hotm.HotmAPI;
import tech.thatgravyboat.skyblockapi.api.profile.items.loadout.ArmorWardrobeAPI;
import tech.thatgravyboat.skyblockapi.api.profile.items.loadout.WardrobeSlot;
import tech.thatgravyboat.skyblockapi.api.profile.maxwell.MaxwellAPI;
import tech.thatgravyboat.skyblockapi.api.profile.profile.ProfileAPI;
import tech.thatgravyboat.skyblockapi.api.profile.reputation.ReputationAPI;
import tech.thatgravyboat.skyblockapi.api.profile.skillxp.SkillExpAPI;
import tech.thatgravyboat.skyblockapi.api.profile.slayer.SlayerEntry;
import tech.thatgravyboat.skyblockapi.api.profile.slayer.SlayerProgressAPI;
import tech.thatgravyboat.skyblockapi.api.remote.hypixel.HypixelSkillAPI;

import dev.softwarevault.lanternbound.game.Core;
import dev.softwarevault.lanternbound.game.skyblock.Island;
import dev.softwarevault.lanternbound.game.skyblock.Skill;
import dev.softwarevault.lanternbound.game.skyblock.SkyGear;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Slayer;
import dev.softwarevault.lanternbound.game.skyblock.SkyProfile.Stat;

/**
 * Asks the SkyBlock API mod what it knows about the player and writes it into Lanternbound's
 * own notes: skill XP, slayers, the hearts of the mountain and the forest, accessory power,
 * reputation, souls and equipment. That mod reads many more of SkyBlock's screens than
 * Lanternbound does and remembers them from one session to the next. Each part is asked on
 * its own, so if one of them ever changes, the others and the game carry on.
 */
final class SkyApi {
	private static final int LEVELS = 40;
	private static final int ITEMS = 100;
	private static final int WARDROBE = 1200;
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private final Core core;
	private final Map<String, Integer> trouble = new HashMap<>();
	private int clock;

	SkyApi(Core core) {
		this.core = core;
	}

	/** Called every client tick; asks every two seconds, for items every five and for the wardrobe once a minute. */
	void tick(Minecraft mc) {
		clock++;
		if (clock % 20 != 0 || !core.tracker.onSkyblock() || !sameProfile()) {
			return;
		}
		if (clock % LEVELS == 0) {
			levels(core.skyProfile(), core.tracker.island());
		}
		if (clock % ITEMS == 0) {
			part("equipment", () -> equipment(core.skyProfile(), carried(mc)));
		}
		if (clock % WARDROBE == ITEMS) {
			part("the wardrobe", () -> equipment(core.skyProfile(), wardrobe()));
		}
	}

	/** Both must be talking about the same SkyBlock profile, which takes a moment after joining. */
	private boolean sameProfile() {
		boolean[] same = {false};
		part("the profile", () -> {
			String name = ProfileAPI.INSTANCE.getProfileName();
			// the sign behind the name of an Ironman or Bingo profile doesn't matter
			same[0] = ProfileAPI.INSTANCE.isLoaded() && name != null && name.replaceAll("[^A-Za-z]", "").equalsIgnoreCase(core.tracker.profile());
		});
		return same[0];
	}

	private void levels(SkyProfile me, Island where) {
		part("skills", () -> skills(me));
		part("slayers", () -> slayers(me));
		part("the SkyBlock level", () -> known(me, Stat.SKYBLOCK, ProfileAPI.INSTANCE.getSbLevel()));
		part("the Heart of the Mountain", () -> known(me, Stat.MOUNTAIN, HotmAPI.INSTANCE.getTier()));
		part("the Heart of the Forest", () -> known(me, Stat.FOREST, HotfAPI.INSTANCE.getTier()));
		part("accessories", () -> known(me, Stat.POWER, power()));
		part("reputation", () -> {
			int best = 0;
			for (Integer amount : ReputationAPI.INSTANCE.getReputation().values()) {
				best = Math.max(best, amount == null ? 0 : amount);
			}
			known(me, Stat.REPUTATION, best);
		});
		part("the Rift", () -> {
			int all = RiftAPI.INSTANCE.getEnigmaSouls().getSecond();
			if (all > 0) {
				me.set(Stat.ENIGMA_ALL, all);
				me.set(Stat.ENIGMA, RiftAPI.INSTANCE.getEnigmaSouls().getFirst());
			}
		});
		// a dungeon lends everybody more health than they have, and the Rift takes it all away
		if (where != Island.DUNGEON && where != Island.RIFT) {
			part("stats", () -> me.raise(Stat.TOUGH, SkyGear.tough(StatsAPI.INSTANCE.getMaxHealth(), StatsAPI.INSTANCE.getDefense())));
		}
	}

	/** SkyBlock gave Magical Power a new name in December 2026, and the API followed. */
	private static int power() {
		try {
			return MaxwellAPI.INSTANCE.getAccessoryPower();
		} catch (NoSuchMethodError older) {
			return MaxwellAPI.INSTANCE.getMagicalPower();
		}
	}

	/** The API says 0 for what it hasn't seen yet. */
	private static void known(SkyProfile me, Stat stat, int value) {
		if (value > 0) {
			me.set(stat, value);
		}
	}

	private static void skills(SkyProfile me) {
		for (Map.Entry<HypixelSkillAPI.Skill, Float> e : SkillExpAPI.INSTANCE.getSkills().entrySet()) {
			Skill skill = Skill.byLabel(e.getKey().name());
			if (skill != null && e.getValue() != null && e.getValue() > 0) {
				// it counts in floats, which are a few points off by the time somebody has millions
				me.learn(skill, skill.levelFor(e.getValue() + 8.0));
			}
		}
	}

	private static void slayers(SkyProfile me) {
		for (Map.Entry<SlayerType, SlayerEntry> e : SlayerProgressAPI.INSTANCE.getSlayerData().entrySet()) {
			Slayer slayer = Slayer.named(e.getKey().name());
			if (slayer != null && e.getValue().getXp() > 0) {
				me.slayer(slayer, slayer.levelFor(e.getValue().getXp()));
			}
		}
	}

	// --- equipment ------------------------------------------------------------------------

	private static void equipment(SkyProfile me, List<SkyGear.Item> items) {
		if (items.isEmpty()) {
			return;
		}
		me.wears(SkyGear.Kind.FIGHT, SkyGear.fight(items));
		for (SkyGear.Kind kind : SkyGear.kinds()) {
			if (kind != SkyGear.Kind.FIGHT) {
				me.wears(kind, SkyGear.tool(kind, items));
			}
		}
	}

	private static List<SkyGear.Item> carried(Minecraft mc) {
		List<SkyGear.Item> out = new ArrayList<>();
		LocalPlayer player = mc.player;
		if (player == null) {
			return out;
		}
		for (EquipmentSlot slot : WORN) {
			add(out, player.getItemBySlot(slot));
		}
		Inventory bag = player.getInventory();
		for (ItemStack stack : bag.getNonEquipmentItems()) {
			add(out, stack);
		}
		return out;
	}

	private static List<SkyGear.Item> wardrobe() {
		List<SkyGear.Item> out = new ArrayList<>();
		for (WardrobeSlot slot : ArmorWardrobeAPI.INSTANCE.getSlots()) {
			for (ItemStack stack : slot.getSlots()) {
				add(out, stack);
			}
		}
		return out;
	}

	private static void add(List<SkyGear.Item> out, ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return;
		}
		String id = DataTypeItemStackKt.getData(stack, DataTypes.INSTANCE.getID());
		if (id == null || id.isEmpty()) {
			return;
		}
		SkyBlockRarity rarity = DataTypeItemStackKt.getData(stack, DataTypes.INSTANCE.getRARITY());
		SkyBlockCategory category = DataTypeItemStackKt.getData(stack, DataTypes.INSTANCE.getCATEGORY());
		Integer stars = DataTypeItemStackKt.getData(stack, DataTypes.INSTANCE.getSTAR_COUNT());
		out.add(new SkyGear.Item(id, stack.getHoverName().getString(), rarity == null ? "" : rarity.name(), category == null ? "" : category.toString(),
				stars == null ? 0 : stars));
	}

	// --- if something changes over there ----------------------------------------------------

	/** Asks for one part. If it isn't there any more, or goes wrong three times, it isn't asked again this session. */
	private boolean part(String name, Runnable ask) {
		int failed = trouble.getOrDefault(name, 0);
		if (failed >= 3) {
			return false;
		}
		try {
			ask.run();
			return true;
		} catch (LinkageError | RuntimeException e) {
			trouble.put(name, e instanceof LinkageError ? 3 : failed + 1);
			if (trouble.get(name) >= 3) {
				core.platform.warn("The SkyBlock API has nothing to say about " + name + " any more, quests go by the rest", e);
			}
			return false;
		}
	}

	/** Asks for everything once, into notes nobody keeps, and names whatever didn't answer. For the self test. */
	List<String> check(Minecraft mc) {
		SkyProfile nobody = new SkyProfile();
		levels(nobody, Island.HUB);
		part("the profile", () -> ProfileAPI.INSTANCE.getProfileName());
		part("equipment", () -> {
			equipment(nobody, carried(mc));
			DataTypes types = DataTypes.INSTANCE;
			for (var type : List.of(types.getID(), types.getRARITY(), types.getCATEGORY(), types.getSTAR_COUNT())) {
				DataTypeItemStackKt.getData(ItemStack.EMPTY, type);
			}
		});
		part("the wardrobe", () -> equipment(nobody, wardrobe()));
		return new ArrayList<>(trouble.keySet());
	}
}
