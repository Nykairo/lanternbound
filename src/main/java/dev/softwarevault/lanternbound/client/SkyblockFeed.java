package dev.softwarevault.lanternbound.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import dev.softwarevault.lanternbound.game.skyblock.SkyblockTracker;

/**
 * Reads the sidebar and the tab list now and then, and the skills menu while it is open, and
 * hands the text to the tracker. Chat and the action bar arrive as events instead; see
 * {@link LanternboundClient}.
 */
final class SkyblockFeed {
	private final SkyblockTracker tracker;
	private int clock;

	SkyblockFeed(SkyblockTracker tracker) {
		this.tracker = tracker;
	}

	/** Called every client tick; does real work once a second, the tab list every five. */
	void tick(Minecraft mc, long now) {
		clock++;
		if (clock % 10 == 0 && tracker.onSkyblock() && mc.gui.screen() instanceof AbstractContainerScreen<?> open) {
			menu(open);
		}
		if (clock % 20 != 0) {
			return;
		}
		ClientPacketListener conn = mc.getConnection();
		if (conn == null || mc.getCurrentServer() == null) {
			return;
		}
		Scoreboard board = conn.scoreboard();
		Objective objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
		if (objective == null) {
			tracker.onScoreboard("", List.of(), now);
			return;
		}
		List<PlayerScoreEntry> entries = new ArrayList<>(board.listPlayerScores(objective));
		entries.removeIf(PlayerScoreEntry::isHidden);
		entries.sort((a, b) -> Integer.compare(b.value(), a.value()));
		List<String> lines = new ArrayList<>(entries.size());
		for (PlayerScoreEntry e : entries) {
			PlayerTeam team = board.getPlayersTeam(e.owner());
			lines.add(PlayerTeam.formatNameForTeam(team, Component.literal(e.owner())).getString());
		}
		tracker.onScoreboard(objective.getDisplayName().getString(), lines, now);
		if (clock % 100 == 0 && tracker.onSkyblock()) {
			List<String> tab = new ArrayList<>();
			for (PlayerInfo info : conn.getListedOnlinePlayers()) {
				Component name = info.getTabListDisplayName();
				if (name != null) {
					tab.add(name.getString());
				}
			}
			tracker.onTabList(tab);
		}
	}

	/** The few SkyBlock menus that say something about the player's levels. */
	private void menu(AbstractContainerScreen<?> open) {
		String title = open.getTitle().getString();
		if (!SkyblockTracker.readsMenu(title)) {
			return;
		}
		List<SkyblockTracker.MenuItem> items = new ArrayList<>();
		for (Slot slot : open.getMenu().slots) {
			ItemStack stack = slot.getItem();
			ItemLore lore = stack.isEmpty() ? null : stack.get(DataComponents.LORE);
			if (lore != null) {
				List<String> lines = new ArrayList<>(lore.lines().size());
				for (Component line : lore.lines()) {
					lines.add(line.getString());
				}
				items.add(new SkyblockTracker.MenuItem(stack.getHoverName().getString(), lines));
			}
		}
		tracker.onMenu(title, items);
	}
}
