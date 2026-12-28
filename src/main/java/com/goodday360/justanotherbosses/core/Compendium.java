package com.goodday360.justanotherbosses.core;

import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** The `/boss` compendium: a vanilla chest menu listing every boss in the advancement tab. */
public final class Compendium {
	private static final int ROWS = 6;
	private static final int SLOTS = 54;
	private static final int PER_PAGE = 28;
	private static final int PICKUP = 0;
	private static final int PREV_SLOT = 45;
	private static final int NEXT_SLOT = 53;
	private static final int SUMMARY_SLOT = 49;
	private static final int BACK_SLOT = 49;
	private static final String FRAME_ITEM = "minecraft:black_stained_glass_pane";
	private static final String FALLBACK_ICON = "minecraft:paper";
	private static final String PREV_ICON = "minecraft:arrow";
	private static final String NEXT_ICON = "minecraft:spectral_arrow";

	private record Open(int window, boolean ritePage, int index, int listPage) {
	}

	private record PageRequest(UUID uuid, boolean ritePage, int index, int listPage) {
	}

	private static final Map<UUID, Open> OPEN = new HashMap<>();
	private static final ConcurrentLinkedQueue<PageRequest> QUEUE = new ConcurrentLinkedQueue<>();

	private Compendium() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("boss").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayer();
			if (player == null) {
				ctx.getSource().sendSystemMessage(Component.literal("Only a player can open the boss compendium"));
				return 0;
			}
			QUEUE.add(new PageRequest(player.getUUID(), false, 0, 0));
			return 1;
		}));
	}

	public static void tick(MinecraftServer server) {
		if (server == null) return;
		PageRequest request;
		while ((request = QUEUE.poll()) != null) {
			ServerPlayer player = server.getPlayerList().getPlayer(request.uuid());
			if (player == null) continue;
			openPage(player, request);
		}
	}

	private static void openPage(ServerPlayer player, PageRequest request) {
		List<Advancements.BossAdvancement> bosses = new ArrayList<>(Advancements.all());
		SimpleContainer container = new SimpleContainer(SLOTS);
		String title;
		if (!request.ritePage()) {
			int pages = Math.max(1, (bosses.size() + PER_PAGE - 1) / PER_PAGE);
			int page = Math.max(0, Math.min(pages - 1, request.listPage()));
			title = "Boss Compendium";
			fillFrame(container);
			int start = page * PER_PAGE;
			for (int i = 0; i < PER_PAGE && start + i < bosses.size(); i++) {
				int slot = innerSlot(i);
				Advancements.BossAdvancement boss = bosses.get(start + i);
				boolean earned = Advancements.hasEarned(player, boss.key);
				ItemStack stack = icon(boss.head != null ? boss.head : boss.icon, FALLBACK_ICON);
				stack.set(DataComponents.CUSTOM_NAME, BossUtil.colored(boss.title, earned ? "gold" : "red"));
				List<Component> lore = new ArrayList<>();
				lore.add(BossUtil.colored(boss.description, "gray"));
				lore.add(BossUtil.colored(Advancements.bonusLine(boss.tier), "light_purple"));
				if (!boss.encounter.hint.isEmpty()) lore.add(BossUtil.colored(boss.encounter.hint, "yellow"));
				if (boss.encounter.hasRite()) lore.add(BossUtil.colored("Click to view", "gray"));
				stack.set(DataComponents.LORE, new ItemLore(lore));
				if (earned) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
				container.setItem(slot, stack);
			}
			if (page > 0) container.setItem(PREV_SLOT, namedIcon(PREV_ICON, "Previous page"));
			if (page + 1 < pages) container.setItem(NEXT_SLOT, namedIcon(NEXT_ICON, "Next page"));
			ItemStack summary = icon("minecraft:experience_bottle", FALLBACK_ICON);
			summary.set(DataComponents.CUSTOM_NAME, BossUtil.colored("Souls Power", "light_purple"));
			float power = SoulsPower.refresh(player);
			summary.set(DataComponents.LORE, new ItemLore(List.of(
				BossUtil.colored(String.format(java.util.Locale.ROOT, "+%.1f%% damage", power * 100.0), "gray"))));
			container.setItem(SUMMARY_SLOT, summary);
			open(player, container, title, new Open(-1, false, 0, page));
		} else {
			if (request.index() < 0 || request.index() >= bosses.size()) return;
			Advancements.BossAdvancement boss = bosses.get(request.index());
			title = boss.title;
			fillFrame(container);
			container.setItem(BACK_SLOT, namedIcon("minecraft:arrow", "Back"));
			ItemStack note = icon("minecraft:book", FALLBACK_ICON);
			note.set(DataComponents.CUSTOM_NAME, BossUtil.colored(boss.title, "red"));
			List<Component> lore = new ArrayList<>();
			lore.add(BossUtil.colored(boss.description, "gray"));
			if (!boss.encounter.hint.isEmpty()) lore.add(BossUtil.colored(boss.encounter.hint, "yellow"));
			for (String line : boss.encounter.note) lore.add(BossUtil.colored(line, "gray"));
			note.set(DataComponents.LORE, new ItemLore(lore));
			container.setItem(0, note);
			String[] grid = boss.encounter.grid;
			int[] cells = {20, 21, 22, 29, 30, 31, 38, 39, 40};
			for (int i = 0; i < grid.length && i < cells.length; i++) {
				String block = grid[i];
				if (block == null || block.isEmpty()) continue;
				ItemStack stack = blockIcon(block);
				if (stack.isEmpty()) continue;
				container.setItem(cells[i], stack);
			}
			if (boss.encounter.offering != null) {
				ItemStack offering = icon(boss.encounter.offering, FALLBACK_ICON);
				offering.setCount(Math.max(1, Math.min(64, boss.encounter.offeringCount)));
				container.setItem(30, offering);
			}
			open(player, container, title, new Open(-1, true, request.index(), request.listPage()));
		}
	}

	private static void open(ServerPlayer player, SimpleContainer container, String title, Open open) {
		try {
			player.closeContainer();
			SimpleMenuProvider provider = new SimpleMenuProvider((id, inv, p) ->
				new ChestMenu(MenuType.GENERIC_9x6, id, inv, container, ROWS), BossUtil.literal(title));
			OptionalInt result = player.openMenu(provider);
			if (result.isPresent()) {
				OPEN.put(player.getUUID(), new Open(result.getAsInt(), open.ritePage(), open.index(), open.listPage()));
			}
		} catch (Throwable ignored) {
		}
	}

	private static void fillFrame(SimpleContainer container) {
		ItemStack frame = icon(FRAME_ITEM, FALLBACK_ICON);
		for (int i = 0; i < SLOTS; i++) {
			int row = i / 9;
			int col = i % 9;
			if (row == 0 || row == ROWS - 1 || col == 0 || col == 8) container.setItem(i, frame.copy());
		}
	}

	private static int innerSlot(int index) {
		int row = index / 7;
		int col = index % 7;
		return (row + 1) * 9 + (col + 1);
	}

	private static ItemStack namedIcon(String itemId, String name) {
		ItemStack stack = icon(itemId, FALLBACK_ICON);
		stack.set(DataComponents.CUSTOM_NAME, BossUtil.colored(name, "gold"));
		return stack;
	}

	private static ItemStack icon(String itemId, String fallback) {
		Item item = BuiltInRegistries.ITEM.getOptional(BossUtil.id(itemId)).orElse(null);
		if (item == null) item = BuiltInRegistries.ITEM.getOptional(BossUtil.id(fallback)).orElse(null);
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}

	private static ItemStack blockIcon(String blockId) {
		try {
			var block = BuiltInRegistries.BLOCK.getOptional(BossUtil.id(blockId)).orElse(null);
			if (block == null) return ItemStack.EMPTY;
			Item item = block.asItem();
			return item == null ? ItemStack.EMPTY : new ItemStack(item);
		} catch (Throwable t) {
			return ItemStack.EMPTY;
		}
	}

	/** Returns true when the click belongs to a mod menu and should be cancelled. */
	public static boolean clicked(ServerPlayer player, int containerId, int slot, int button, int mode) {
		if (player == null) return false;
		Open open = OPEN.get(player.getUUID());
		if (open == null || open.window() != containerId) return false;
		if (mode != PICKUP || button != 0) return true;
		List<Advancements.BossAdvancement> bosses = new ArrayList<>(Advancements.all());
		if (!open.ritePage()) {
			int pages = Math.max(1, (bosses.size() + PER_PAGE - 1) / PER_PAGE);
			if (slot == PREV_SLOT && open.listPage() > 0) {
				QUEUE.add(new PageRequest(player.getUUID(), false, 0, open.listPage() - 1));
				return true;
			}
			if (slot == NEXT_SLOT && open.listPage() + 1 < pages) {
				QUEUE.add(new PageRequest(player.getUUID(), false, 0, open.listPage() + 1));
				return true;
			}
			for (int i = 0; i < PER_PAGE; i++) {
				if (innerSlot(i) != slot) continue;
				int index = open.listPage() * PER_PAGE + i;
				if (index >= bosses.size()) return true;
				if (bosses.get(index).encounter.hasRite()) {
					QUEUE.add(new PageRequest(player.getUUID(), true, index, open.listPage()));
				}
				return true;
			}
		} else if (slot == BACK_SLOT || slot == 0) {
			QUEUE.add(new PageRequest(player.getUUID(), false, 0, open.listPage()));
		}
		return true;
	}

	public static void closed(ServerPlayer player, int containerId) {
		if (player == null) return;
		Open open = OPEN.get(player.getUUID());
		if (open != null && open.window() == containerId) OPEN.remove(player.getUUID());
	}

	public static void forgetAll() {
		OPEN.clear();
		QUEUE.clear();
	}
}
