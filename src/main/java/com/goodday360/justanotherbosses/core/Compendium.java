package com.goodday360.justanotherbosses.core;

import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * The `/boss` compendium: a vanilla chest menu listing every boss in the advancement tab,
 * with rite/altar pages for bosses that are summoned by a pattern. This is a direct port of
 * Rust `common/compendium.rs`.
 */
public final class Compendium {
	private static final int ROWS = 6;
	private static final int SLOTS = 54;
	private static final int PER_PAGE = 28;
	private static final int PICKUP = 0;
	private static final int PREV_SLOT = 45;
	private static final int NEXT_SLOT = 53;
	private static final int SUMMARY_SLOT = 49;
	private static final int BACK_SLOT = 49;
	private static final int NOTE_SLOT = 0;
	private static final int FILLS_PER_TICK = 6;
	private static final String FRAME_ITEM = "minecraft:black_stained_glass_pane";
	private static final String FALLBACK_ICON = "minecraft:paper";
	private static final String PREV_ICON = "minecraft:arrow";
	private static final String NEXT_ICON = "minecraft:arrow";
	private static final String BACK_ICON = "minecraft:arrow";
	private static final String NOTE_ICON = "minecraft:book";
	private static final String SUMMARY_ICON = "minecraft:experience_bottle";

	private record Page(boolean rite, int index) {
	}

	private record Open(int window, Page page, int playerEntityId) {
	}

	private record Pending(UUID uuid, Page page) {
	}

	private record Fill(int slot, String id, boolean fallback, Integer count, boolean hideTooltip,
			boolean glint, Component name, List<Component> lore) {
	}

	private record Rendered(Component title, List<ItemStack> slots) {
	}

	private record Planned(Component title, List<Fill> fills) {
	}

	private static final class Job {
		final UUID uuid;
		final Page page;
		final Component title;
		final boolean[] wins;
		final List<Fill> fills;
		int nextFill;
		SimpleContainer slots;

		Job(UUID uuid, Page page, Component title, boolean[] wins, List<Fill> fills) {
			this.uuid = uuid;
			this.page = page;
			this.title = title;
			this.wins = wins;
			this.fills = fills;
		}
	}

	private static final Map<UUID, Open> OPEN = new HashMap<>();
	private static final ConcurrentLinkedQueue<Pending> QUEUE = new ConcurrentLinkedQueue<>();
	private static final Map<String, Rendered> CACHE = new LinkedHashMap<>();
	private static Job building;

	private Compendium() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		if (dispatcher == null || dispatcher.getRoot().getChild("boss") != null) return;
		dispatcher.register(Commands.literal("boss").executes(ctx -> {
			ServerPlayer player = ctx.getSource().getPlayer();
			if (player == null) {
				ctx.getSource().sendSystemMessage(Component.literal("Only a player can open the boss compendium"));
				return 0;
			}
			enqueue(player.getUUID(), new Page(false, 0));
			return 1;
		}));
	}

	private static void enqueue(UUID uuid, Page page) {
		QUEUE.removeIf(pending -> pending.uuid().equals(uuid));
		QUEUE.add(new Pending(uuid, page));
	}

	public static void tick(MinecraftServer server) {
		if (server == null) return;
		pruneOffline(server);
		Job job = building;
		if (job == null) {
			Pending pending = QUEUE.poll();
			if (pending == null) return;
			job = planJob(server, pending);
			if (job == null) return;
			building = job;
		}
		if (job.slots == null) {
			job.slots = job.page.rite() ? boardBlank() : blank();
		}
		int built = 0;
		while (built < FILLS_PER_TICK && job.nextFill < job.fills.size()) {
			render(server, job.fills.get(job.nextFill++), job.slots);
			built++;
		}
		if (job.nextFill < job.fills.size()) return;
		Rendered rendered = new Rendered(job.title, snapshot(job.slots));
		putCache(cacheKey(job.page, job.wins), rendered);
		openRendered(server, job.uuid, job.page, rendered);
		building = null;
	}

	private static void pruneOffline(MinecraftServer server) {
		if (OPEN.isEmpty()) return;
		OPEN.entrySet().removeIf(entry -> {
			ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
			return player == null || player.getId() != entry.getValue().playerEntityId();
		});
	}

	private static void putCache(String key, Rendered rendered) {
		if (CACHE.containsKey(key)) return;
		CACHE.put(key, rendered);
		while (CACHE.size() > 256) {
			var it = CACHE.keySet().iterator();
			if (!it.hasNext()) break;
			it.next();
			it.remove();
		}
	}

	private static Job planJob(MinecraftServer server, Pending pending) {
		List<Advancements.BossAdvancement> bosses = new ArrayList<>(Advancements.all());
		ServerPlayer online = server.getPlayerList().getPlayer(pending.uuid());
		CompoundTag data = online == null ? new CompoundTag() : PlayerPersistentData.get(pending.uuid());
		boolean[] wins = new boolean[bosses.size()];
		for (int i = 0; i < bosses.size(); i++) wins[i] = Advancements.recorded(data, bosses.get(i).key);
		String key = cacheKey(pending.page(), wins);
		Rendered cached = CACHE.get(key);
		if (cached != null) {
			openRendered(server, pending.uuid(), pending.page(), cached);
			return null;
		}
		Page page = pending.page();
		Planned planned;
		if (!page.rite()) {
			planned = planList(page.index(), bosses, data, wins);
		} else if (page.index() >= 0 && page.index() < bosses.size()) {
			planned = planRite(bosses.get(page.index()), wins[page.index()]);
		} else {
			planned = planList(0, bosses, data, wins);
		}
		return new Job(pending.uuid(), page, planned.title(), wins, planned.fills());
	}

	private static String cacheKey(Page page, boolean[] wins) {
		StringBuilder key = new StringBuilder();
		key.append(page.rite() ? 'R' : 'L').append(page.index()).append(':');
		for (boolean won : wins) key.append(won ? '1' : '0');
		return key.toString();
	}

	private static List<ItemStack> snapshot(SimpleContainer container) {
		List<ItemStack> slots = new ArrayList<>(SLOTS);
		for (int i = 0; i < SLOTS; i++) {
			ItemStack stack = container.getItem(i);
			slots.add(stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
		}
		return slots;
	}

	private static void openRendered(MinecraftServer server, UUID uuid, Page page, Rendered rendered) {
		OPEN.remove(uuid);
		ServerPlayer player = server.getPlayerList().getPlayer(uuid);
		if (player == null) return;
		SimpleContainer container = new SimpleContainer(SLOTS);
		for (int i = 0; i < SLOTS; i++) {
			ItemStack stack = rendered.slots().get(i);
			container.setItem(i, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
		}
		try {
			SimpleMenuProvider provider = new SimpleMenuProvider((id, inv, p) ->
				new ChestMenu(MenuType.GENERIC_9x6, id, inv, container, ROWS), rendered.title());
			OptionalInt result = player.openMenu(provider);
			if (result.isPresent()) OPEN.put(uuid, new Open(result.getAsInt(), page, player.getId()));
		} catch (Throwable ignored) {
		}
	}

	private static Planned planList(int page, List<Advancements.BossAdvancement> bosses,
			CompoundTag data, boolean[] wins) {
		int pages = pageCount(bosses.size());
		int start = page * PER_PAGE;
		int shown = shownOnPage(bosses.size(), page);
		List<Integer> entrySlots = entrySlots(shown);
		List<Fill> fills = new ArrayList<>(shown + 3);
		for (int offset = 0; offset < entrySlots.size(); offset++) {
			int index = start + offset;
			Advancements.BossAdvancement boss = bosses.get(index);
			boolean won = wins[index];
			Component name = styled(boss.title, "red", true);
			List<Component> lore = new ArrayList<>();
			Advancements.Encounter encounter = boss.encounter;
			if (encounter.kind == Advancements.Encounter.Kind.LINGERING
					|| encounter.kind == Advancements.Encounter.Kind.SUMMONED) {
				lore.add(styled(boss.description, "gray", false));
				lore.add(Component.literal(""));
				lore.add(styled(encounter.hint, "dark_purple", false));
			} else {
				lore.add(styled(boss.description, "gray", false));
				lore.add(styled("A rite calls it \u2014 click", "gold", false));
			}
			lore.add(Component.literal(""));
			if (won) lore.add(styled("Defeated", "green", false));
			lore.add(styled(Advancements.bonusLine(boss.tier), "light_purple", false));
			fills.add(new Fill(entrySlots.get(offset), boss.head != null ? boss.head : boss.icon,
				true, null, true, won, name, lore));
		}
		if (page > 0) fills.add(arrowFill(PREV_SLOT, PREV_ICON, "Previous", page, pages));
		if (start + PER_PAGE < bosses.size()) {
			fills.add(arrowFill(NEXT_SLOT, NEXT_ICON, "Next", page + 2, pages));
		}
		fills.add(summaryFill(bosses, data, wins));
		String titleText = pages > 1 ? "The Corrupted (" + (page + 1) + "/" + pages + ")" : "The Corrupted";
		return new Planned(styled(titleText, "dark_red", true), fills);
	}

	private static Fill summaryFill(List<Advancements.BossAdvancement> bosses, CompoundTag data, boolean[] wins) {
		int count = 0;
		for (boolean won : wins) if (won) count++;
		double power = (double) SoulsPower.powerOf(data);
		double toughness = SoulsPower.toughnessOf(data);
		String percent = percentText(power);
		List<Component> lore = new ArrayList<>();
		lore.add(styled("Bosses defeated: " + count + " / " + bosses.size(), "gray", false));
		lore.add(Component.literal(""));
		lore.add(styled("Souls Power: +" + percent, "light_purple", false));
		lore.add(styled("Damage: +" + percent, "gray", false));
		lore.add(styled("Armor Toughness: +" + numberText(toughness), "gray", false));
		if (count == 0) lore.add(styled("Defeat bosses to gain Souls Power", "dark_gray", false));
		return new Fill(SUMMARY_SLOT, SUMMARY_ICON, false, null, true, count > 0,
			styled("Souls Power", "gold", true), lore);
	}

	private static String percentText(double power) {
		double percent = Math.round(power * 100.0 * 10.0) / 10.0;
		if (Math.abs(percent - Math.round(percent)) < 1e-9) {
			return Long.toString(Math.round(percent));
		}
		return String.format(Locale.ROOT, "%.1f", percent);
	}

	private static String numberText(double value) {
		if (Double.isFinite(value) && value == Math.rint(value)) return Long.toString((long) value);
		return Double.toString(value);
	}

	private static Fill arrowFill(int slot, String icon, String name, int page, int pages) {
		return new Fill(slot, icon, false, null, true, false,
			styled(name, "white", true),
			List.of(styled("Page " + page + " of " + pages, "gray", false)));
	}

	private static Planned planRite(Advancements.BossAdvancement boss, boolean won) {
		List<Fill> fills = new ArrayList<>();
		String bossId = boss.head != null ? boss.head : boss.icon;
		fills.add(new Fill(8, bossId, true, null, true, won,
			styled(boss.title, "red", true),
			List.of(won ? styled("Defeated", "green", false) : styled("Not yet defeated", "gray", false))));
		Advancements.Encounter encounter = boss.encounter;
		String[][] board = new String[5][5];
		String[] note;
		String offering;
		int offeringCount;
		if (encounter.kind == Advancements.Encounter.Kind.RITE) {
			for (int row = 0; row < 3; row++) {
				for (int col = 0; col < 3; col++) {
					int cell = row * 3 + col;
					if (cell < encounter.grid.length) board[row + 1][col + 1] = encounter.grid[cell];
				}
			}
			note = encounter.note;
			offering = encounter.offering;
			offeringCount = encounter.offeringCount;
		} else if (encounter.kind == Advancements.Encounter.Kind.ALTAR) {
			board = encounter.altarBoard();
			if (encounter.keystone != null && !encounter.keystone.isEmpty()) {
				Component blockName = Component.translatable("block." + encounter.keystone.replace(':', '.'))
					.setStyle(plain("white", false));
				fills.add(new Fill(riteSlot(2, 2), encounter.keystone, false, null, false, false,
					styled("The Keystone", "gold", true),
					List.of(blockName, styled("Placed in the middle last", "gray", false))));
				board[2][2] = null;
			}
			note = encounter.note;
			offering = encounter.offering;
			offeringCount = encounter.offeringCount;
		} else {
			return new Planned(styled(boss.title, "dark_red", true), fills);
		}
		for (int row = 0; row < 5; row++) {
			for (int col = 0; col < 5; col++) {
				String id = board[row][col];
				if (id == null || id.isEmpty()) continue;
				fills.add(new Fill(riteSlot(row, col), id, false, null, true, false, null, null));
			}
		}
		if (offering != null && !offering.isEmpty()) {
			fills.add(new Fill(riteSlot(2, 2), offering, false, offeringCount, true, false, null, null));
		}
		List<Component> noteLore = new ArrayList<>();
		for (String line : note) noteLore.add(styled(line, "gray", false));
		fills.add(new Fill(NOTE_SLOT, NOTE_ICON, false, null, true, false,
			styled("The Rite", "gold", true), noteLore));
		fills.add(new Fill(BACK_SLOT, BACK_ICON, false, null, true, false,
			styled("Back", "white", true),
			List.of(styled("Return to the list", "gray", false))));
		return new Planned(styled(boss.title, "dark_red", true), fills);
	}

	private static int riteSlot(int row, int col) {
		return row * 9 + 2 + col;
	}

	private static List<Integer> entrySlots(int count) {
		List<Integer> slots = new ArrayList<>(Math.min(count, PER_PAGE));
		int left = count;
		int row = 1;
		while (left > 0 && row <= 4) {
			int inRow = Math.min(left, 7);
			int start = row * 9 + 1 + (7 - inRow) / 2;
			for (int offset = 0; offset < inRow; offset++) slots.add(start + offset);
			left -= inRow;
			row++;
		}
		return slots;
	}

	private static int pageCount(int count) {
		return Math.max(1, (count + PER_PAGE - 1) / PER_PAGE);
	}

	private static int shownOnPage(int count, int page) {
		int start = page * PER_PAGE;
		return Math.max(0, Math.min(PER_PAGE, count - start));
	}

	private static SimpleContainer blank() {
		SimpleContainer container = new SimpleContainer(SLOTS);
		ItemStack frame = itemStack(FRAME_ITEM);
		for (int i = 0; i < SLOTS; i++) container.setItem(i, frame.isEmpty() ? ItemStack.EMPTY : frame.copy());
		for (int row = 1; row <= 4; row++) {
			for (int col = 1; col <= 7; col++) container.setItem(row * 9 + col, ItemStack.EMPTY);
		}
		return container;
	}

	private static SimpleContainer boardBlank() {
		SimpleContainer container = new SimpleContainer(SLOTS);
		ItemStack frame = itemStack(FRAME_ITEM);
		for (int i = 0; i < SLOTS; i++) container.setItem(i, frame.isEmpty() ? ItemStack.EMPTY : frame.copy());
		for (int row = 0; row < 5; row++) {
			for (int col = 0; col < 5; col++) container.setItem(riteSlot(row, col), ItemStack.EMPTY);
		}
		return container;
	}

	private static void render(MinecraftServer server, Fill fill, SimpleContainer container) {
		ItemStack stack = itemStack(fill.id());
		if (stack.isEmpty() && fill.fallback()) stack = itemStack(FALLBACK_ICON);
		if (stack.isEmpty()) return;
		if (fill.hideTooltip()) {
			TooltipDisplay display = TooltipDisplay.DEFAULT
				.withHidden(DataComponents.ATTRIBUTE_MODIFIERS, true)
				.withHidden(DataComponents.EQUIPPABLE, true);
			stack.set(DataComponents.TOOLTIP_DISPLAY, display);
		}
		if (fill.glint()) {
			stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
			try {
				var lookup = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
				var unbreaking = lookup.getOrThrow(Enchantments.UNBREAKING);
				ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
				mutable.set(unbreaking, 1);
				stack.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
			} catch (Throwable ignored) {
			}
		}
		if (fill.count() != null) stack.setCount(fill.count());
		if (fill.name() != null) stack.set(DataComponents.CUSTOM_NAME, fill.name());
		if (fill.lore() != null) stack.set(DataComponents.LORE, new ItemLore(fill.lore()));
		if (fill.slot() >= 0 && fill.slot() < SLOTS) container.setItem(fill.slot(), stack);
	}

	private static ItemStack itemStack(String itemId) {
		if (itemId == null || itemId.isEmpty()) return ItemStack.EMPTY;
		var location = BossUtil.id(itemId);
		if (location == null) return ItemStack.EMPTY;
		Item item = BuiltInRegistries.ITEM.getOptional(location).orElse(null);
		return item == null ? ItemStack.EMPTY : new ItemStack(item);
	}

	private static Style plain(String color, boolean bold) {
		return BossUtil.styleFor(color).withBold(bold).withItalic(false);
	}

	private static MutableComponent styled(String words, String color, boolean bold) {
		return Component.literal(words == null ? "" : words).setStyle(plain(color, bold));
	}

	/** Returns true when the click belongs to a mod menu and should be cancelled. */
	public static boolean clicked(ServerPlayer player, int containerId, int slot, int button, int mode) {
		if (player == null) return false;
		Open open = OPEN.get(player.getUUID());
		if (open == null || open.window() != containerId) return false;
		if (mode != PICKUP) return true;
		if (slot < 0 || slot >= SLOTS) return true;
		List<Advancements.BossAdvancement> bosses = new ArrayList<>(Advancements.all());
		Page current = open.page();
		if (!current.rite()) {
			int page = current.index();
			int start = page * PER_PAGE;
			int shown = shownOnPage(bosses.size(), page);
			if (slot == PREV_SLOT && page > 0) {
				enqueue(player.getUUID(), new Page(false, page - 1));
				return true;
			}
			if (slot == NEXT_SLOT && start + PER_PAGE < bosses.size()) {
				enqueue(player.getUUID(), new Page(false, page + 1));
				return true;
			}
			List<Integer> slots = entrySlots(shown);
			int offset = slots.indexOf(slot);
			if (offset < 0) return true;
			int index = start + offset;
			if (index >= bosses.size()) return true;
			if (bosses.get(index).encounter.hasRite()) {
				enqueue(player.getUUID(), new Page(true, index));
			}
			return true;
		}
		if (slot == BACK_SLOT) {
			enqueue(player.getUUID(), new Page(false, current.index() / PER_PAGE));
		}
		return true;
	}

	public static void closed(ServerPlayer player, int containerId) {
		if (player == null) return;
		Open open = OPEN.get(player.getUUID());
		if (open != null && open.window() == containerId) OPEN.remove(player.getUUID());
	}

	public static void forgetPlayer(UUID uuid) {
		if (uuid == null) return;
		OPEN.remove(uuid);
		QUEUE.removeIf(pending -> pending.uuid().equals(uuid));
		if (building != null && building.uuid.equals(uuid)) building = null;
	}

	public static void forgetAll() {
		OPEN.clear();
		QUEUE.clear();
		CACHE.clear();
		building = null;
	}
}
