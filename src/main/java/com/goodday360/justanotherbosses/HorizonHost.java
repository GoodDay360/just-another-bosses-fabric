package com.goodday360.justanotherbosses;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.goodday360.justanotherbosses.mixin.MobAccessor;
import com.mojang.serialization.DataResult;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.SequencedSet;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.bossevents.CustomBossEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

/** Java implementation of the Horizon host API subset used by Just Another Bosses. */
public final class HorizonHost {
	private static final int EPOCH = 1;
	private static final int PICKUP = 0;
	private static MinecraftServer server;

	// Key tables: Horizon handles are opaque slots into these tables.
	private static final List<ParticleType<?>> PARTICLE_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> PARTICLE_SLOT = new HashMap<>();
	private static final List<Holder<MobEffect>> EFFECT_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> EFFECT_SLOT = new HashMap<>();
	private static final List<Item> ITEM_BY_SLOT = new ArrayList<>();
	private static final Map<Item, Integer> ITEM_SLOT = new HashMap<>();
	private static final List<Block> BLOCK_BY_SLOT = new ArrayList<>();
	private static final Map<Block, Integer> BLOCK_SLOT = new HashMap<>();
	private static final List<EntityType<?>> ENTITY_TYPE_BY_SLOT = new ArrayList<>();
	private static final Map<EntityType<?>, Integer> ENTITY_TYPE_SLOT = new HashMap<>();
	private static final List<Holder<Attribute>> ATTRIBUTE_BY_SLOT = new ArrayList<>();
	private static final Map<Identifier, Integer> ATTRIBUTE_SLOT = new HashMap<>();
	private static final Map<String, Integer> DIM_SLOT = new HashMap<>();
	private static final List<String> DIM_BY_SLOT = new ArrayList<>();
	private static final List<String> BIOME_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> BIOME_SLOT = new HashMap<>();
	private static final List<String> GAME_EVENT_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> GAME_EVENT_SLOT = new HashMap<>();
	private static final List<String> FLUID_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> FLUID_SLOT = new HashMap<>();
	private static final List<String> BLOCK_ENTITY_TYPE_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> BLOCK_ENTITY_TYPE_SLOT = new HashMap<>();
	private static final List<String> MENU_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> MENU_SLOT = new HashMap<>();
	private static final List<String> ENCHANTMENT_BY_SLOT = new ArrayList<>();
	private static final Map<String, Integer> ENCHANTMENT_SLOT = new HashMap<>();

	private static final Map<String, EnchantmentInfo> CONFIGS = new LinkedHashMap<>();
	private static final Map<String, Long> CONFIG_MTIME = new HashMap<>();
	private static final Map<Integer, CustomBossBar> BARS = new HashMap<>();
	private static final Map<UUID, Integer> BAR_BY_UUID = new HashMap<>();
	private static int nextBarSlot = 1;
	private static int nextTicketSlot = 1;
	private static final Map<Integer, Integer> TICKET_FOOTPRINT = new HashMap<>();
	private static final Map<String, Integer> ACTIVE_TICKETS = new HashMap<>();
	private static final TicketType JAB_TICKET = new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);
	private static int tickCounter;
	private static ServerPlayer actingPlayer;
	private static boolean commandsRegistered;
	private static Path configRoot;
	private static Path worldServerConfigRoot;

	private record CustomBossBar(int slot, UUID uuid, String horizonId, CustomBossEvent event) {}
	private record EnchantmentInfo(String modId, int kind, String file, String def) {}
	private record LevelData(int dimSlot) {}
	private record PlayerData(int entityId, UUID uuid) {}
	private record MenuData(UUID uuid, int window) {}

	private HorizonHost() {}

	public static void setServer(MinecraftServer s) {
		server = s;
		if (s != null) {
			configRoot = s.getServerDirectory().resolve("config");
			worldServerConfigRoot = s.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
		}
	}

	static MinecraftServer server() {
		return server;
	}

	static void setActingPlayer(ServerPlayer p) {
		actingPlayer = p;
	}

	static int nextTick() {
		return ++tickCounter;
	}

	private static Identifier id(String s) {
		Identifier parsed = Identifier.tryParse(s);
		if (parsed != null) return parsed;
		int colon = s.indexOf(':');
		if (colon >= 0) {
			return Identifier.fromNamespaceAndPath(s.substring(0, colon), s.substring(colon + 1));
		}
		return Identifier.withDefaultNamespace(s);
	}

	private static String key(Identifier id) {
		return id.toString();
	}

	private static int particleSlot(String name) {
		return PARTICLE_SLOT.computeIfAbsent(name, n -> {
			int slot = PARTICLE_BY_SLOT.size();
			ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getOptional(id(n)).orElse(null);
			PARTICLE_BY_SLOT.add(type);
			return slot;
		});
	}

	private static ParticleType<?> particle(int slot) {
		return slot >= 0 && slot < PARTICLE_BY_SLOT.size() ? PARTICLE_BY_SLOT.get(slot) : null;
	}

	private static int effectSlot(String name) {
		return effectSlot0(id(name));
	}

	private static int effectSlot(Identifier id) {
		return effectSlot0(id);
	}

	private static int effectSlot0(Identifier id) {
		String key = key(id);
		Integer have = EFFECT_SLOT.get(key);
		if (have != null) return have;
		Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.get(id).map(h -> (Holder<MobEffect>) h).orElse(null);
		if (holder == null) return -1;
		int slot = EFFECT_BY_SLOT.size();
		EFFECT_BY_SLOT.add(holder);
		EFFECT_SLOT.put(key, slot);
		return slot;
	}

	private static Holder<MobEffect> effect(int slot) {
		return slot >= 0 && slot < EFFECT_BY_SLOT.size() ? EFFECT_BY_SLOT.get(slot) : null;
	}

	private static int itemSlot(Item item) {
		return ITEM_SLOT.computeIfAbsent(item, it -> {
			int slot = ITEM_BY_SLOT.size();
			ITEM_BY_SLOT.add(it);
			return slot;
		});
	}

	private static Item item(int slot) {
		return slot >= 0 && slot < ITEM_BY_SLOT.size() ? ITEM_BY_SLOT.get(slot) : null;
	}

	private static int itemSlot(String id) {
		Item it = BuiltInRegistries.ITEM.getOptional(id(id)).orElse(null);
		return it == null ? -1 : itemSlot(it);
	}

	private static int blockSlot(Block b) {
		return BLOCK_SLOT.computeIfAbsent(b, bl -> {
			int slot = BLOCK_BY_SLOT.size();
			BLOCK_BY_SLOT.add(bl);
			return slot;
		});
	}

	private static Block block(int slot) {
		return slot >= 0 && slot < BLOCK_BY_SLOT.size() ? BLOCK_BY_SLOT.get(slot) : null;
	}

	private static int dimensionSlot(String name) {
		return DIM_SLOT.computeIfAbsent(name, n -> {
			int slot = DIM_BY_SLOT.size();
			DIM_BY_SLOT.add(n);
			return slot;
		});
	}

	private static String dimensionName(int slot) {
		return slot >= 0 && slot < DIM_BY_SLOT.size() ? DIM_BY_SLOT.get(slot) : "minecraft:overworld";
	}

	private static ServerLevel levelByName(String name) {
		if (server == null) return null;
		for (ServerLevel l : server.getAllLevels()) {
			if (key(l.dimension().identifier()).equals(name)) return l;
		}
		return null;
	}

	private static ServerLevel levelBySlot(int slot) {
		return levelByName(dimensionName(slot));
	}

	private static ServerLevel currentLevel() {
		if (server == null) return null;
		return server.overworld();
	}

	private static int entityId(Entity e) {
		return e == null ? 0 : e.getId();
	}

	private static final ThreadLocal<Entity> PENDING_ENTITY = new ThreadLocal<>();

	public static void setPendingEntity(Entity e) {
		PENDING_ENTITY.set(e);
	}

	public static void clearPendingEntity() {
		PENDING_ENTITY.remove();
	}

	private static Entity findEntity(int id) {
		if (server != null) {
			for (ServerLevel l : server.getAllLevels()) {
				Entity e = l.getEntity(id);
				if (e != null) return e;
			}
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (p.getId() == id) return p;
			}
		}
		Entity pending = PENDING_ENTITY.get();
		if (pending != null && pending.getId() == id) return pending;
		return null;
	}

	private static ServerPlayer findPlayerByUuid(UUID uuid) {
		if (uuid == null) return null;
		if (server != null) {
			ServerPlayer p = server.getPlayerList().getPlayer(uuid);
			if (p != null) return p;
		}
		Entity pending = PENDING_ENTITY.get();
		if (pending instanceof ServerPlayer sp && uuid.equals(sp.getUUID())) return sp;
		return null;
	}

	private static ServerLevel levelOf(Entity e) {
		if (e != null && e.level() instanceof ServerLevel sl) return sl;
		return currentLevel();
	}

	// ---- wire primitive helpers ----
	private static Entity readEntityRef(WireReader r) {
		r.i64();
		int id = r.i32();
		return findEntity(id);
	}

	private static int readEntityId(WireReader r) {
		r.i64();
		return r.i32();
	}

	private static PlayerData readPlayerRef(WireReader r) {
		int id = readEntityId(r);
		UUID uuid = r.uuid();
		return new PlayerData(id, uuid);
	}

	private static ServerPlayer player(PlayerData d) {
		ServerPlayer p = findPlayerByUuid(d.uuid());
		if (p == null) {
			Entity e = findEntity(d.entityId());
			if (e instanceof ServerPlayer sp) return sp;
		}
		return p;
	}

	private static UUID readBossBarUuid(WireReader r) {
		r.i64();
		return r.uuid();
	}

	private static void writeEntityRef(WireWriter w, Entity e) {
		if (e == null) {
			w.bool(false);
		} else {
			w.bool(true);
			w.i64(EPOCH);
			w.u32(entityId(e));
		}
	}

	private static void writeEntityRefRaw(WireWriter w, int id) {
		w.i64(EPOCH);
		w.u32(id);
	}

	private static void writePlayerRef(WireWriter w, ServerPlayer p) {
		if (p == null) {
			w.bool(false);
		} else {
			w.bool(true);
			writeEntityRefRaw(w, p.getId());
			w.uuid(p.getUUID());
		}
	}

	private static ServerLevel readLevel(WireReader r) {
		r.i64(); // epoch
		int dim = r.i32();
		r.i32(); // generation
		return levelBySlot(dim);
	}

	private static void writeLevelRef(WireWriter w, ServerLevel level) {
		if (level == null) {
			w.bool(false);
		} else {
			w.bool(true);
			w.i64(EPOCH);
			w.u32(dimensionSlot(key(level.dimension().identifier())));
			w.u32(0);
		}
	}

	private static Identifier readIdentifier(WireReader r) {
		String ns = r.string();
		String path = r.string();
		return Identifier.fromNamespaceAndPath(ns, path);
	}

	private static void writeIdentifier(WireWriter w, Identifier id) {
		w.string(id.getNamespace());
		w.string(id.getPath());
	}

	private static BlockState readBlockState(WireReader r) {
		int slot = r.i32();
		int ord = r.u16();
		Block b = block(slot);
		if (b == null) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
		List<BlockState> states = b.getStateDefinition().getPossibleStates();
		return ord >= 0 && ord < states.size() ? states.get(ord) : b.defaultBlockState();
	}

	private static void writeBlockState(WireWriter w, BlockState st) {
		Block b = st.getBlock();
		int slot = blockSlot(b);
		int ord = b.getStateDefinition().getPossibleStates().indexOf(st);
		w.u32(slot);
		w.u16(ord < 0 ? 0 : ord);
	}

	private static CompoundTag readTagMap(WireReader r) {
		return r.tagMap();
	}

	private static void writeTagMap(WireWriter w, CompoundTag c) {
		w.tagMap(c);
	}

	private static Component readText(WireReader r) {
		return HText.decode(r).toComponent();
	}

	private static String readOptionalString(WireReader r) {
		return r.present() ? r.string() : null;
	}

	private static void writeText(WireWriter w, Component c) {
		w.tag(new HTextPlain(c).toNbt());
	}

	private static final class HTextPlain {
		private final Component c;
		HTextPlain(Component c) { this.c = c; }
		Tag toNbt() {
			return componentToNbt(c);
		}
	}

	private static Tag componentToNbt(Component c) {
		CompoundTag tag = new CompoundTag();
		// Component contents: literal or translatable, fall back to string.
		var contents = c.getContents();
		if (contents instanceof net.minecraft.network.chat.contents.PlainTextContents plain) {
			if (c.getSiblings().isEmpty() && c.getStyle().isEmpty()) return net.minecraft.nbt.StringTag.valueOf(plain.text());
			tag.putString("text", plain.text());
		} else if (contents instanceof net.minecraft.network.chat.contents.TranslatableContents tr) {
			tag.putString("translate", tr.getKey());
			if (tr.getFallback() != null) tag.putString("fallback", tr.getFallback());
			Object[] args = tr.getArgs();
			if (args != null && args.length > 0) {
				ListTag with = new ListTag();
				for (Object a : args) {
					if (a instanceof Component ac) with.add(componentToNbt(ac));
					else with.add(net.minecraft.nbt.StringTag.valueOf(String.valueOf(a)));
				}
				tag.put("with", with);
			}
		} else {
			tag.putString("text", c.getString());
		}
		var st = c.getStyle();
		if (st.getColor() != null) tag.putString("color", st.getColor().serialize());
		if (st.isBold()) tag.putBoolean("bold", true);
		if (st.isItalic()) tag.putBoolean("italic", true);
		if (st.isUnderlined()) tag.putBoolean("underlined", true);
		if (st.isStrikethrough()) tag.putBoolean("strikethrough", true);
		if (st.isObfuscated()) tag.putBoolean("obfuscated", true);
		if (st.getInsertion() != null) tag.putString("insertion", st.getInsertion());
		if (!c.getSiblings().isEmpty()) {
			ListTag extra = new ListTag();
			for (Component child : c.getSiblings()) extra.add(componentToNbt(child));
			tag.put("extra", extra);
		}
		return tag;
	}

	private static Component textFromNbt(Tag t) {
		if (t == null) return null;
		if (t instanceof net.minecraft.nbt.StringTag s) return Component.literal(s.value());
		if (t instanceof CompoundTag c) {
			String text = c.getStringOr("text", null);
			if (text != null) {
				MutableComponent comp = Component.literal(text);
				applyNbtStyle(comp, c);
				ListTag extra = c.getListOrEmpty("extra");
				for (int i = 0; i < extra.size(); i++) {
					Tag e = extra.get(i);
					Component child = textFromNbt(e);
					if (child != null) comp.append(child);
				}
				return comp;
			}
			String tr = c.getStringOr("translate", null);
			if (tr != null) {
				MutableComponent comp = Component.translatable(tr);
				applyNbtStyle(comp, c);
				ListTag with = c.getListOrEmpty("with");
				for (int i = 0; i < with.size(); i++) {
					Component child = textFromNbt(with.get(i));
					if (child != null) comp.append(child);
				}
				return comp;
			}
		}
		return Component.literal(t.toString());
	}

	private static void applyNbtStyle(MutableComponent comp, CompoundTag c) {
		String color = c.getStringOr("color", null);
		if (color != null) {
			if (color.startsWith("#") && color.length() == 7) {
				try { comp.withColor(Integer.parseInt(color.substring(1), 16)); } catch (NumberFormatException ignored) {}
			} else {
				try { comp.withStyle(ChatFormatting.valueOf(color.toUpperCase(Locale.ROOT))); } catch (IllegalArgumentException ignored) {}
			}
		}
		if (c.getBooleanOr("bold", false)) comp.withStyle(ChatFormatting.BOLD);
		if (c.getBooleanOr("italic", false)) comp.withStyle(ChatFormatting.ITALIC);
		if (c.getBooleanOr("underlined", false)) comp.withStyle(ChatFormatting.UNDERLINE);
		if (c.getBooleanOr("strikethrough", false)) comp.withStyle(ChatFormatting.STRIKETHROUGH);
		if (c.getBooleanOr("obfuscated", false)) comp.withStyle(ChatFormatting.OBFUSCATED);
	}

	// ---- item stack conversion ----
	private static ItemStack readItemStack(WireReader r) {
		int slot = r.i32();
		long count = r.u32();
		boolean hasDamage = r.present();
		long damage = hasDamage ? r.u32() : 0;
		boolean hasComponents = r.present();
		CompoundTag patch = hasComponents ? readTagMap(r) : null;
		Item item = item(slot);
		if (item == null || count <= 0) return ItemStack.EMPTY;
		ItemStack stack = new ItemStack(item, (int) Math.min(count, Integer.MAX_VALUE));
		if (hasDamage) {
			try { stack.setDamageValue((int) damage); } catch (Throwable ignored) {}
		}
		if (patch != null && !patch.isEmpty()) applyPatch(stack, patch);
		return stack;
	}

	private static void applyPatch(ItemStack stack, CompoundTag patch) {
		DataComponentPatch dcp = decodePatch(patch);
		if (dcp != null) {
			try {
				stack.applyComponents(dcp);
				return;
			} catch (Throwable ignored) {
			}
		}
		// Fallback for the components the mod uses.
		Tag customName = patch.get("minecraft:custom_name");
		if (customName != null) {
			Component c = textFromNbt(customName);
			if (c != null) stack.set(DataComponents.CUSTOM_NAME, c);
		}
		Tag lore = patch.get("minecraft:lore");
		if (lore instanceof ListTag list) {
			List<Component> lines = new ArrayList<>();
			for (int i = 0; i < list.size(); i++) {
				Component c = textFromNbt(list.get(i));
				if (c != null) lines.add(c);
			}
			stack.set(DataComponents.LORE, new ItemLore(lines));
		}
		Tag glint = patch.get("minecraft:enchantment_glint_override");
		if (glint != null) {
			boolean on = glint.asBoolean().orElse(false);
			stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, on);
		}
	}

	private static DataComponentPatch decodePatch(CompoundTag patch) {
		if (server == null) return null;
		try {
			var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
			DataResult<DataComponentPatch> res = DataComponentPatch.CODEC.parse(ops, patch);
			return res.result().orElse(null);
		} catch (Throwable t) {
			return null;
		}
	}

	private static void writeItemStack(WireWriter w, ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			// Wire Option<ItemStack> is written by callers; direct non-option stack is never empty.
			w.u32(0);
			w.u32(0);
			w.bool(false);
			w.bool(false);
			return;
		}
		w.u32(itemSlot(stack.getItem()));
		w.u32(stack.getCount());
		boolean damaged = stack.isDamaged() || (stack.hasNonDefault(DataComponents.DAMAGE) && stack.getDamageValue() != 0);
		if (damaged) {
			w.bool(true);
			w.u32(stack.getDamageValue());
		} else {
			w.bool(false);
		}
		CompoundTag patch = encodePatch(stack);
		if (patch == null || patch.isEmpty()) {
			w.bool(false);
		} else {
			w.bool(true);
			writeTagMap(w, patch);
		}
	}

	private static CompoundTag encodePatch(ItemStack stack) {
		if (server == null) return null;
		try {
			DataComponentPatch dcp = stack.getComponentsPatch();
			if (dcp.isEmpty()) return null;
			var ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
			DataResult<Tag> res = DataComponentPatch.CODEC.encodeStart(ops, dcp);
			Tag t = res.result().orElse(null);
			if (t instanceof CompoundTag c) {
				c.remove("minecraft:damage");
				c.remove("!minecraft:damage");
				return c;
			}
		} catch (Throwable ignored) {
		}
		return null;
	}

	private static void writeOptionItemStack(WireWriter w, ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			w.bool(false);
		} else {
			w.bool(true);
			writeItemStack(w, stack);
		}
	}

	private static ItemStack readOptionItemStack(WireReader r) {
		if (!r.present()) return ItemStack.EMPTY;
		return readItemStack(r);
	}

	private static SoundSource soundSource(int tag) {
		return switch (tag) {
			case 0 -> SoundSource.MASTER;
			case 1 -> SoundSource.MUSIC;
			case 2 -> SoundSource.RECORDS;
			case 3 -> SoundSource.WEATHER;
			case 4 -> SoundSource.BLOCKS;
			case 5 -> SoundSource.HOSTILE;
			case 6 -> SoundSource.NEUTRAL;
			case 7 -> SoundSource.PLAYERS;
			case 8 -> SoundSource.AMBIENT;
			case 9 -> SoundSource.VOICE;
			default -> SoundSource.UI;
		};
	}

	private static SoundEvent soundEvent(String id) {
		Identifier key = id(id);
		SoundEvent ev = BuiltInRegistries.SOUND_EVENT.getOptional(key).orElse(null);
		if (ev == null) {
			ev = SoundEvent.createVariableRangeEvent(key);
		}
		return ev;
	}

	private static EquipmentSlot equipmentSlot(int tag) {
		return switch (tag) {
			case 0 -> EquipmentSlot.MAINHAND;
			case 1 -> EquipmentSlot.OFFHAND;
			case 2 -> EquipmentSlot.FEET;
			case 3 -> EquipmentSlot.LEGS;
			case 4 -> EquipmentSlot.CHEST;
			case 5 -> EquipmentSlot.HEAD;
			case 6 -> EquipmentSlot.BODY;
			default -> EquipmentSlot.SADDLE;
		};
	}

	private static int equipmentSlotTag(EquipmentSlot slot) {
		return switch (slot) {
			case MAINHAND -> 0;
			case OFFHAND -> 1;
			case FEET -> 2;
			case LEGS -> 3;
			case CHEST -> 4;
			case HEAD -> 5;
			case BODY -> 6;
			case SADDLE -> 7;
		};
	}

	private static String entityTypeId(Entity e) {
		Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
		return key == null ? "minecraft:unknown" : key.toString();
	}

	private static int keySlot(List<String> bySlot, Map<String, Integer> slotMap, String name) {
		return slotMap.computeIfAbsent(name, n -> {
			int slot = bySlot.size();
			bySlot.add(n);
			return slot;
		});
	}

	private static String keyAt(List<String> bySlot, long slot) {
		return slot >= 0 && slot < bySlot.size() ? bySlot.get((int) slot) : "";
	}

	private static String entityTypeName(int slot) {
		if (slot < 0 || slot >= ENTITY_TYPE_BY_SLOT.size()) return "";
		Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(ENTITY_TYPE_BY_SLOT.get(slot));
		return key == null ? "" : key.toString();
	}

	private static String blockName(int slot) {
		Block b = block(slot);
		Identifier key = b == null ? null : BuiltInRegistries.BLOCK.getKey(b);
		return key == null ? "" : key.toString();
	}

	private static String itemName(int slot) {
		Item it = item(slot);
		Identifier key = it == null ? null : BuiltInRegistries.ITEM.getKey(it);
		return key == null ? "" : key.toString();
	}

	private static String effectName(int slot) {
		Holder<MobEffect> h = effect(slot);
		Identifier key = h == null ? null : BuiltInRegistries.MOB_EFFECT.getKey(h.value());
		return key == null ? "" : key.toString();
	}

	private static void writeKeyList(WireWriter w, List<String> ids, List<String> bySlot, Map<String, Integer> slotMap) {
		w.u32(ids.size());
		for (String n : ids) w.u32(keySlot(bySlot, slotMap, n));
	}

	private static int entityTypeSlot(EntityType<?> type) {
		return ENTITY_TYPE_SLOT.computeIfAbsent(type, t -> {
			int slot = ENTITY_TYPE_BY_SLOT.size();
			ENTITY_TYPE_BY_SLOT.add(t);
			return slot;
		});
	}

	private static Holder<Attribute> attribute(String name) {
		try {
			return BuiltInRegistries.ATTRIBUTE.get(id(name)).map(x -> (Holder<Attribute>) x).orElse(null);
		} catch (Throwable t) {
			return null;
		}
	}

	private static AttributeModifier.Operation attributeOperation(int tag) {
		return switch (tag) {
			case 0 -> AttributeModifier.Operation.ADD_VALUE;
			case 1 -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
			default -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
		};
	}

	private static int attributeOperationTag(AttributeModifier.Operation op) {
		return switch (op) {
			case ADD_VALUE -> 0;
			case ADD_MULTIPLIED_BASE -> 1;
			case ADD_MULTIPLIED_TOTAL -> 2;
		};
	}

	private static Entity readEntity(WireReader r) {
		return readEntityRef(r);
	}

	private static LivingEntity readLiving(WireReader r) {
		Entity e = readEntityRef(r);
		return e instanceof LivingEntity l ? l : null;
	}

	private static Mob readMob(WireReader r) {
		Entity e = readEntityRef(r);
		return e instanceof Mob m ? m : null;
	}

	private static ServerPlayer readPlayerArg(WireReader r) {
		return player(readPlayerRef(r));
	}

	// ---- particles / explosions ----
	private record ParticleSpec(int tySlot, float cr, float cg, float cb, float ca, float scale, float tr, float tg, float tb) {}

	private static ParticleSpec readParticleSpec(WireReader r) {
		int tySlot = r.i32();
		if (r.present()) { r.string(); r.u32(); }
		float cr = r.f32(), cg = r.f32(), cb = r.f32(), ca = r.f32();
		float scale = r.f32();
		float tr = r.f32(), tg = r.f32(), tb = r.f32();
		if (r.present()) { r.f64(); r.f64(); r.f64(); r.i32(); }
		if (r.present()) { int n = r.count(); for (int i = 0; i < n; i++) r.string(); }
		if (r.present()) { readItemStack(r); }
		if (r.present()) { r.i32(); r.f32(); }
		if (r.present()) {
			int kind = r.i32();
			if (kind == 0) { r.i32(); r.i32(); r.i32(); }
			else { r.i32(); r.f32(); }
			r.f64(); r.f64(); r.f64(); r.i32();
		}
		if (r.present()) r.bool();
		r.bool();
		return new ParticleSpec(tySlot, cr, cg, cb, ca, scale, tr, tg, tb);
	}

	private static ParticleOptions buildParticleOptions(ParticleSpec spec, BlockState state) {
		ParticleType<?> type = particle(spec.tySlot());
		if (type == null) return null;
		float[] col = {spec.cr(), spec.cg(), spec.cb(), spec.ca()};
		int rgb = packColor(col);
		if (type == ParticleTypes.DUST) return new DustParticleOptions(rgb, Math.max(0.01f, spec.scale()));
		if (type == ParticleTypes.DUST_COLOR_TRANSITION) {
			return new DustColorTransitionOptions(rgb, packColor(new float[] {spec.tr(), spec.tg(), spec.tb(), 1.0f}), Math.max(0.01f, spec.scale()));
		}
		if (type == ParticleTypes.ENTITY_EFFECT) return ColorParticleOption.create((ParticleType<ColorParticleOption>) type, spec.cr(), spec.cg(), spec.cb());
		if (type == ParticleTypes.SCULK_CHARGE) return new net.minecraft.core.particles.SculkChargeParticleOptions(spec.scale());
		if (type == ParticleTypes.SHRIEK) return new net.minecraft.core.particles.ShriekParticleOption((int) spec.scale());
		if (type instanceof SimpleParticleType simple) return simple;
		if (type == ParticleTypes.BLOCK || type == ParticleTypes.BLOCK_CRUMBLE || type == ParticleTypes.FALLING_DUST || type == ParticleTypes.DUST_PILLAR || type == ParticleTypes.BLOCK_MARKER) {
			return new BlockParticleOption((ParticleType<BlockParticleOption>) type, state != null ? state : net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
		}
		return null;
	}

	private static int packColor(float[] c) {
		int r = Math.max(0, Math.min(255, Math.round(c[0] * 255)));
		int g = Math.max(0, Math.min(255, Math.round(c[1] * 255)));
		int b = Math.max(0, Math.min(255, Math.round(c[2] * 255)));
		return (r << 16) | (g << 8) | b;
	}

	private static final class ExplosionSettingsData {
		String damageType;
		Boolean explodesBlocks;
		Boolean damagesEntities;
		Float knockback;
		String immuneBlocks;
	}

	private static ExplosionSettingsData readExplosionSettings(WireReader r) {
		ExplosionSettingsData d = new ExplosionSettingsData();
		d.damageType = readOptionalString(r);
		if (r.present()) {
			d.explodesBlocks = r.bool();
			d.damagesEntities = r.bool();
			if (r.present()) d.knockback = r.f32(); else d.knockback = 1.0f;
			d.immuneBlocks = readOptionalString(r);
		}
		readOptionalString(r); // small particle
		readOptionalString(r); // large particle
		if (r.present()) {
			int n = r.count();
			for (int i = 0; i < n; i++) {
				r.string(); r.f32(); r.f32(); r.u32();
			}
		}
		readOptionalString(r); // sound
		return d;
	}

	// ---- text form reading for text_to_nbt ----
	// (HText.decode consumes a WireReader and returns a text tree.)

	private static HText readHText(WireReader r) {
		return HText.decode(r);
	}

	// ---- host calls ----
	static byte[] handle(int id, byte[] input) {
		WireReader r = new WireReader(input);
		WireWriter w = new WireWriter();
		switch (id) {
			case 1939 -> { // Registrar::particle_key
				String name = r.string();
				w.u32(particleSlot(name));
			}
			case 1954 -> { // register_ticket_controller_with_footprint
				String name = r.string();
				r.bool();
				int footprint = r.i32();
				int slot = nextTicketSlot++;
				TICKET_FOOTPRINT.put(slot, footprint);
				w.u32(slot);
				w.string(name);
			}
			case 30 -> { // Host::entity
				int eid = r.i32();
				Entity e = findEntity(eid);
				writeEntityRef(w, e);
			}
			case 32 -> { // Host::level
				String dim = r.string();
				ServerLevel l = levelByName(dim);
				writeLevelRef(w, l);
			}
			case 33 -> { // entity_is_valid
				Entity e = readEntityRef(r);
				w.bool(e != null && e.isAlive() && !e.isRemoved());
			}
			case 34 -> { // entity_type_exists
				String name = r.string();
				w.bool(BuiltInRegistries.ENTITY_TYPE.getOptional(id(name)).isPresent());
			}
			case 35 -> { // entity_type_is_enemy
				String name = r.string();
				EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.getOptional(id(name)).orElse(null);
				w.bool(t != null && Enemy.class.isAssignableFrom(t.getBaseClass()));
			}
			case 36 -> { // entity_type_is_animal
				String name = r.string();
				EntityType<?> t = BuiltInRegistries.ENTITY_TYPE.getOptional(id(name)).orElse(null);
				w.bool(t != null && net.minecraft.world.entity.animal.Animal.class.isAssignableFrom(t.getBaseClass()));
			}
			case 40 -> { // Host::item_entity
				Entity e = readEntityRef(r);
				if (e instanceof ItemEntity ie) {
					w.bool(true); writeEntityRefRaw(w, ie.getId());
				} else w.bool(false);
			}
			case 42 -> { // max_damage
				int slot = r.i32();
				Item it = item(slot);
				if (it == null) w.bool(false);
				else {
					ItemStack st = new ItemStack(it);
					w.bool(true);
					w.u32(st.getMaxDamage());
				}
			}
			case 43 -> { // item_key(Identifier)
				Identifier iid = readIdentifier(r);
				Item it = BuiltInRegistries.ITEM.getOptional(iid).orElse(null);
				if (it == null) w.bool(false);
				else { w.bool(true); w.u32(itemSlot(it)); }
			}
			case 45 -> { // item_default_component
				r.i32(); r.string();
				w.bool(false);
			}
			case 3 -> { // Host::fluid_key
				String name = r.string();
				if (!BuiltInRegistries.FLUID.getOptional(id(name)).isPresent()) w.bool(false);
				else { w.bool(true); w.u32(keySlot(FLUID_BY_SLOT, FLUID_SLOT, name)); }
			}
			case 7 -> { // block_state_from_nbt
				CompoundTag c = readTagMap(r);
				String name = c.getStringOr("Name", "minecraft:air");
				BlockState st = parseBlockState(name);
				if (st == null) w.bool(false);
				else { w.bool(true); writeBlockState(w, st); }
			}
			case 8 -> { // block_state_default
				Block b = block(r.i32());
				if (b == null) w.bool(false);
				else { w.bool(true); writeBlockState(w, b.defaultBlockState()); }
			}
			case 10 -> { // block_item
				Block b = block(r.i32());
				if (b == null) w.bool(false);
				else {
					Item it = b.asItem();
					if (it == null || it == net.minecraft.world.item.Items.AIR) w.bool(false);
					else { w.bool(true); w.u32(itemSlot(it)); }
				}
			}
			case 11 -> { // item_block
				Item it = item(r.i32());
				Block b = it instanceof net.minecraft.world.item.BlockItem bi ? bi.getBlock() : null;
				if (b == null) w.bool(false);
				else { w.bool(true); w.u32(blockSlot(b)); }
			}
			case 26 -> { // Host::dimension
				if (actingPlayer != null && actingPlayer.level() instanceof ServerLevel sl) w.string(key(sl.dimension().identifier()));
				else w.string("minecraft:overworld");
			}
			case 27 -> { // server_has_time
				w.bool(server != null);
			}
			case 28 -> { // block_state_registry_size
				int n = 0;
				for (Block b : BuiltInRegistries.BLOCK) n += b.getStateDefinition().getPossibleStates().size();
				w.u32(n);
			}
			case 29 -> { // biome_registry_size
				long n = 0;
				if (server != null) n = server.registryAccess().lookupOrThrow(Registries.BIOME).size();
				w.u32(n);
			}
			case 31 -> { // entity_residency
				Entity e = readEntityRef(r);
				w.u32(e == null ? 0 : (e.isAlwaysTicking() ? 0 : (e.level().isLoaded(e.blockPosition()) ? 1 : 2)));
			}
			case 41 -> { // max_stack_size
				Item it = item(r.i32());
				if (it == null) w.bool(false);
				else { w.bool(true); w.u32(new ItemStack(it).getMaxStackSize()); }
			}
			case 64 -> { // biome_key
				String name = r.string();
				if (server == null || server.registryAccess().lookupOrThrow(Registries.BIOME).getOptional(id(name)).isEmpty()) w.bool(false);
				else { w.bool(true); w.u32(keySlot(BIOME_BY_SLOT, BIOME_SLOT, name)); }
			}
			case 65 -> { // game_event_key
				String name = r.string();
				if (BuiltInRegistries.GAME_EVENT.getOptional(id(name)).isEmpty()) w.bool(false);
				else { w.bool(true); w.u32(keySlot(GAME_EVENT_BY_SLOT, GAME_EVENT_SLOT, name)); }
			}
			case 66 -> { // block_key
				String name = r.string();
				Block b = BuiltInRegistries.BLOCK.getOptional(id(name)).orElse(null);
				if (b == null) w.bool(false);
				else { w.bool(true); w.u32(blockSlot(b)); }
			}
			case 71 -> { // block_keys
				List<String> ids = new ArrayList<>();
				for (Block b : BuiltInRegistries.BLOCK) ids.add(key(BuiltInRegistries.BLOCK.getKey(b)));
				w.u32(ids.size());
				for (String n : ids) w.u32(blockSlot(BuiltInRegistries.BLOCK.getOptional(id(n)).orElse(net.minecraft.world.level.block.Blocks.AIR)));
			}
			case 72 -> { // item_keys
				List<String> ids = new ArrayList<>();
				for (Item it : BuiltInRegistries.ITEM) ids.add(key(BuiltInRegistries.ITEM.getKey(it)));
				w.u32(ids.size());
				for (String n : ids) w.u32(itemSlot(BuiltInRegistries.ITEM.getOptional(id(n)).orElse(net.minecraft.world.item.Items.AIR)));
			}
			case 73 -> { // entity_type_keys
				List<EntityType<?>> list = new ArrayList<>();
				for (EntityType<?> t : BuiltInRegistries.ENTITY_TYPE) list.add(t);
				w.u32(list.size());
				for (EntityType<?> t : list) w.u32(entityTypeSlot(t));
			}
			case 74 -> { // menu_keys
				List<String> ids = new ArrayList<>();
				for (net.minecraft.world.inventory.MenuType<?> t : BuiltInRegistries.MENU) ids.add(key(BuiltInRegistries.MENU.getKey(t)));
				writeKeyList(w, ids, MENU_BY_SLOT, MENU_SLOT);
			}
			case 75 -> { // enchantment_keys
				List<String> ids = new ArrayList<>();
				if (server != null) {
					for (Identifier i : server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).keySet()) ids.add(i.toString());
				}
				writeKeyList(w, ids, ENCHANTMENT_BY_SLOT, ENCHANTMENT_SLOT);
			}
			case 76 -> { // registry_protocol_id
				readIdentifier(r); readIdentifier(r);
				w.bool(false);
			}
			case 77 -> { // is_loaded
				String name = r.string();
				w.bool(name.equals("minecraft") || name.equals("just_another_bosses"));
			}
			case 792 -> { // biome_key_id
				w.u8(0); w.string(keyAt(BIOME_BY_SLOT, r.u32()));
			}
			case 793 -> { // game_event_key_id
				w.u8(0); w.string(keyAt(GAME_EVENT_BY_SLOT, r.u32()));
			}
			case 794 -> w.string(blockName((int) r.u32())); // block_key_id
			case 795 -> w.string(itemName((int) r.u32())); // item_key_id
			case 796 -> w.string(effectName((int) r.u32())); // effect_key_id
			case 798 -> w.string(keyAt(FLUID_BY_SLOT, r.u32())); // fluid_key_id
			case 799 -> w.string(keyAt(BLOCK_ENTITY_TYPE_BY_SLOT, r.u32())); // block_entity_type_key_id
			case 800 -> w.string(entityTypeName((int) r.u32())); // entity_type_key_id
			case 801 -> { // entity_type_category
				int slot = (int) r.u32();
				EntityType<?> t = slot >= 0 && slot < ENTITY_TYPE_BY_SLOT.size() ? ENTITY_TYPE_BY_SLOT.get(slot) : null;
				if (t == null) w.u8(0);
				else { w.u8(1); w.u32(t.getCategory().ordinal()); }
			}
			case 802 -> w.string(keyAt(MENU_BY_SLOT, r.u32())); // menu_key_id
			case 803 -> w.string(keyAt(ENCHANTMENT_BY_SLOT, r.u32())); // enchantment_key_id
			case 4 -> { // block_state_id
				String text = r.string();
				BlockState st = parseBlockState(text);
				if (st == null) w.bool(false);
				else { w.bool(true); writeBlockState(w, st); }
			}
			case 5 -> { // block_state_string
				BlockState st = readBlockState(r);
				w.bool(true);
				w.string(BlockStateParser.serialize(st));
			}
			case 67 -> { // effect_key
				String name = r.string();
				int slot = effectSlot(name);
				if (slot < 0) w.bool(false);
				else { w.bool(true); w.u32(slot); }
			}
			case 79 -> { // living
				Entity e = readEntityRef(r);
				if (e instanceof LivingEntity le) { w.bool(true); writeEntityRefRaw(w, le.getId()); }
				else w.bool(false);
			}
			case 81 -> { // mob
				Entity e = readEntityRef(r);
				if (e instanceof Mob m) { w.bool(true); writeEntityRefRaw(w, m.getId()); }
				else w.bool(false);
			}
			case 86 -> { // player(u128)
				UUID uuid = r.uuid();
				ServerPlayer p = findPlayerByUuid(uuid);
				writePlayerRef(w, p);
			}
			case 87 -> { // acting_player
				writePlayerRef(w, actingPlayer);
			}
			case 111 -> { // text_to_nbt
				HText text = readHText(r);
				w.u8(0);
				w.tag(text.toNbt());
			}
			case 112 -> { // text_from_nbt
				Tag t = r.tag();
				if (t == null) { w.u8(0); w.u8(0); }
				else { w.u8(1); w.u32(0); } // Err(TextFormError::Unavailable)
			}
			case 118 -> { // ServerHost::boss_bar
				String bid = r.string();
				CustomBossBar bar = findBar(bid);
				writeBossBar(w, bar);
			}
			case 119 -> { // boss_bars
				List<CustomBossBar> list = allBars();
				w.u32(list.size());
				for (CustomBossBar b : list) {
					w.i64(EPOCH);
					w.uuid(b.uuid());
				}
			}
			case 120 -> { // create_boss_bar
				String bid = r.string();
				Component title = readText(r);
				CustomBossBar bar = createBar(bid, title);
				w.u8(0);
				if (bar == null) w.bool(false);
				else { w.bool(true); w.i64(EPOCH); w.uuid(bar.uuid()); }
			}
			case 143 -> { // translate
				String key = r.string();
				w.bool(false);
			}
			case 151 -> { // entity_by_uuid
				UUID uuid = r.uuid();
				Entity e = null;
				if (server != null) {
					for (ServerLevel l : server.getAllLevels()) {
						e = l.getEntityInAnyDimension(uuid);
						if (e == null) e = l.getPlayerInAnyDimension(uuid);
						if (e != null) break;
					}
				}
				writeEntityRef(w, e);
			}
			case 152 -> { // summon
				String dim = r.string();
				String kind = r.string();
				double[] pos = r.f64Array3();
				CompoundTag nbt = readTagMap(r);
				ServerLevel level = levelByName(dim);
				Entity spawned = summon(level, kind, pos, nbt);
				if (spawned == null) w.bool(false);
				else { w.bool(true); w.u32(spawned.getId()); }
			}
			case 166 -> { // open_menu
				UUID uuid = r.uuid();
				int rows = r.u8();
				Component title = readText(r);
				int count = r.count();
				List<ItemStack> slots = new ArrayList<>();
				for (int i = 0; i < count; i++) slots.add(readOptionItemStack(r));
				int replace = r.i32();
				Integer window = openMenu(uuid, rows, title, slots, replace);
				w.u8(window == null ? 0 : 0); // Result Ok
				if (window == null) w.bool(false);
				else { w.bool(true); w.i32(window); }
			}
			case 175 -> { // dragon
				Entity e = readEntityRef(r);
				if (e instanceof EnderDragon d) { w.bool(true); writeEntityRefRaw(w, d.getId()); }
				else w.bool(false);
			}
			// ---- Backend reads ----
			case 552 -> { // block_entity_kind
				w.bool(false);
			}
			case 553 -> { // block_entity_position
				w.bool(false);
			}
			case 554 -> { // block_entity_level
				w.bool(false);
			}
			case 556 -> { // block_entity_lock
				w.bool(false);
			}
			case 566 -> { // block_state_replaceable
				BlockState st = readBlockState(r);
				w.bool(true);
				w.bool(st.canBeReplaced());
			}
			case 567 -> { // block_state_destroy_speed
				BlockState st = readBlockState(r);
				w.bool(true);
				w.f32(st.getDestroySpeed(null, null));
			}
			case 607 -> { // boss_bar_id
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				if (bar == null) w.bool(false);
				else { w.bool(true); w.string(bar.horizonId()); }
			}
			case 609 -> { // boss_bar_color
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				if (bar == null) w.bool(false);
				else {
					w.bool(true);
					w.u32(bar.event().getColor().ordinal());
				}
			}
			case 614 -> { // boss_bar_value (i32)
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				if (bar == null) w.bool(false);
				else { w.bool(true); w.i32(bar.event().value()); }
			}
			case 615 -> { // boss_bar_max
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				if (bar == null) w.bool(false);
				else { w.bool(true); w.i32(bar.event().max()); }
			}
			case 617 -> { // boss_bar_players
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				if (bar == null) w.bool(false);
				else {
					w.bool(true);
					Collection<ServerPlayer> ps = bar.event().getPlayers();
					w.u32(ps.size());
					for (ServerPlayer p : ps) writePlayerRefBody(w, p);
				}
			}
			case 652 -> { // entity_tags
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else {
					w.bool(true);
					Collection<String> tags = e.entityTags();
					w.u32(tags.size());
					for (String t : tags) w.string(t);
				}
			}
			case 660 -> { // entity_position
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { w.bool(true); w.f64(e.getX()); w.f64(e.getY()); w.f64(e.getZ()); }
			}
			case 663 -> { // entity_rotation
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { w.bool(true); w.f32(e.getYRot()); w.f32(e.getXRot()); }
			}
			case 666 -> { // entity_kind
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { w.bool(true); w.u32(entityTypeSlot(e.getType())); }
			}
			case 668 -> { // entity_level
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else {
					ServerLevel l = levelOf(e);
					if (l == null) w.bool(false); else { w.bool(true); writeLevelRefBody(w, l); }
				}
			}
			case 676 -> { // entity_velocity
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { Vec3 v = e.getDeltaMovement(); w.bool(true); w.f64(v.x); w.f64(v.y); w.f64(v.z); }
			}
			case 682 -> { // entity_bounding_box
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else {
					AABB b = e.getBoundingBox();
					w.bool(true);
					w.f64(b.minX); w.f64(b.minY); w.f64(b.minZ);
					w.f64(b.maxX); w.f64(b.maxY); w.f64(b.maxZ);
				}
			}
			case 684 -> { // eye_position
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { Vec3 v = e.getEyePosition(); w.bool(true); w.f64(v.x); w.f64(v.y); w.f64(v.z); }
			}
			case 685 -> { // view_vector
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { Vec3 v = e.getLookAngle(); w.bool(true); w.f64(v.x); w.f64(v.y); w.f64(v.z); }
			}
			case 688 -> { // entity_pick
				Entity e = readEntityRef(r);
				double dist = r.f64();
				// ClipHit complex; currently unused by gameplay paths before summoning; return none.
				w.bool(false);
			}
			case 697 -> { // entity_dimensions
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { var d = e.getDimensions(e.getPose()); w.bool(true); w.f64(d.width()); w.f64(d.height()); }
			}
			case 717 -> { // entity_is_in_water
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false); else { w.bool(true); w.bool(e.isInWater()); }
			}
			case 722 -> { // entity_fire_ticks
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false); else { w.bool(true); w.i32(e.getRemainingFireTicks()); }
			}
			case 731 -> { // entity_glowing
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false); else { w.bool(true); w.bool(e.isCurrentlyGlowing()); }
			}
			case 736 -> { // entity_pose
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false); else { w.bool(true); w.string(e.getPose().getSerializedName()); }
			}
			case 748 -> { // item_entity_stack
				Entity e = readEntityRef(r);
				if (e instanceof ItemEntity ie) { w.bool(true); writeItemStack(w, ie.getItem()); }
				else w.bool(false);
			}
			case 750 -> { // item_entity_age
				Entity e = readEntityRef(r);
				if (e instanceof ItemEntity ie) { w.bool(true); w.i32(ie.getAge()); }
				else w.bool(false);
			}
			case 751 -> { // item_entity_target
				Entity e = readEntityRef(r);
				if (e instanceof ItemEntity ie) {
					// target uuid is private; report none
					w.bool(false);
				} else w.bool(false);
			}
			case 752 -> { // item_entity_owner
				Entity e = readEntityRef(r);
				if (e instanceof ItemEntity ie) writeEntityRef(w, ie.getOwner());
				else w.bool(false);
			}
			case 831 -> { // dimension_key_id
				int slot = r.i32();
				w.bool(true);
				w.string(dimensionName(slot));
			}
			case 832 -> { // level_chunk_ref
				ServerLevel l = readLevel(r);
				int cx = r.i32(), cz = r.i32();
				if (l == null || !l.hasChunk(cx, cz)) w.bool(false);
				else {
					w.bool(true);
					// ChunkRef: LevelRef fields then [i32;2]
					w.i64(EPOCH); w.u32(dimensionSlot(key(l.dimension().identifier()))); w.u32(0);
					w.i32(cx); w.i32(cz);
				}
			}
			case 838 -> { // chunk_full_status
				ServerLevel l = readLevel(r);
				int cx = r.i32(), cz = r.i32();
				var chunk = l == null ? null : l.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) w.bool(false);
				else { w.bool(true); w.u32(chunk.getFullStatus().ordinal()); }
			}
			case 843 -> { // chunk_request_ticket_state
				r.i32(); r.i32(); r.i32(); r.i64(); // approximate
				w.bool(false);
			}
			case 849 -> { // level_all_entities
				ServerLevel l = readLevel(r);
				if (l == null) w.bool(false);
				else {
					List<Entity> list = new ArrayList<>();
					for (Entity e : l.getAllEntities()) list.add(e);
					w.bool(true);
					w.u32(list.size());
					for (Entity e : list) writeEntityRefBody(w, e);
				}
			}
			case 852 -> { // level_entities_in
				ServerLevel l = readLevel(r);
				double[] min = r.f64Array3();
				double[] max = r.f64Array3();
				if (l == null) w.bool(false);
				else {
					AABB box = new AABB(min[0], min[1], min[2], max[0], max[1], max[2]);
					List<Entity> list = l.getEntities((Entity) null, box, e -> true);
					w.bool(true);
					w.u32(list.size());
					for (Entity e : list) writeEntityRefBody(w, e);
				}
			}
			case 853 -> { // level_online_players
				ServerLevel l = readLevel(r);
				if (l == null) w.bool(false);
				else {
					List<ServerPlayer> ps = l.players();
					w.bool(true);
					w.u32(ps.size());
					for (ServerPlayer p : ps) writePlayerRefBody(w, p);
				}
			}
			case 854 -> { // level_block_state
				ServerLevel l = readLevel(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				if (l == null || !l.isLoaded(new BlockPos(x, y, z))) w.bool(false);
				else { w.bool(true); writeBlockState(w, l.getBlockState(new BlockPos(x, y, z))); }
			}
			case 856 -> { // level_block
				ServerLevel l = readLevel(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				if (l == null) w.bool(false);
				else { w.bool(true); w.u32(blockSlot(l.getBlockState(new BlockPos(x, y, z)).getBlock())); }
			}
			case 863 -> { // level_height
				ServerLevel l = readLevel(r);
				if (l == null) w.bool(false);
				else { w.bool(true); w.i32(l.getMinY()); w.i32(l.getHeight()); }
			}
			case 887 -> { // level_seed
				ServerLevel l = readLevel(r);
				if (l == null) w.bool(false);
				else { w.bool(true); w.i64(l.getSeed()); }
			}
			case 911 -> { // level_can_see_sky
				ServerLevel l = readLevel(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				if (l == null) w.bool(false);
				else { w.bool(true); w.bool(l.canSeeSky(new BlockPos(x, y, z))); }
			}
			case 913 -> { // level_line_of_sight
				ServerLevel l = readLevel(r);
				double[] from = r.f64Array3();
				double[] to = r.f64Array3();
				if (l == null) w.bool(false);
				else {
					boolean clear = l.clip(new net.minecraft.world.level.ClipContext(
						new Vec3(from[0], from[1], from[2]), new Vec3(to[0], to[1], to[2]),
						net.minecraft.world.level.ClipContext.Block.COLLIDER,
						net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())) == null;
					w.bool(true); w.bool(clear);
				}
			}
			case 914 -> { // level_has_collisions
				ServerLevel l = readLevel(r);
				double[] b = new double[6];
				for (int i = 0; i < 6; i++) b[i] = r.f64();
				if (l == null) w.bool(false);
				else {
					AABB box = new AABB(b[0], b[1], b[2], b[3], b[4], b[5]);
					boolean collides = false;
					for (BlockPos p : BlockPos.betweenClosed(
						BlockPos.containing(b[0], b[1], b[2]), BlockPos.containing(b[3], b[4], b[5]))) {
						BlockState st = l.getBlockState(p);
						if (!st.isAir() && !st.getCollisionShape(l, p).isEmpty()) {
							if (st.getCollisionShape(l, p).toAabbs().stream().anyMatch(a -> a.move(p).intersects(box))) {
								collides = true; break;
							}
						}
					}
					w.bool(true); w.bool(collides);
				}
			}
			case 930 -> { // living_effect
				LivingEntity le = readLiving(r);
				int slot = r.i32();
				Holder<MobEffect> holder = effect(slot);
				MobEffectInstance inst = le == null || holder == null ? null : le.getEffect(holder);
				if (inst == null) w.bool(false);
				else { w.bool(true); writeActiveEffect(w, inst, holder); }
			}
			case 940 -> { // living_health
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false); else { w.bool(true); w.f32(le.getHealth()); }
			}
			case 942 -> { // living_max_health
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false); else { w.bool(true); w.f32(le.getMaxHealth()); }
			}
			case 943 -> { // living_alive
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false); else { w.bool(true); w.bool(le.isAlive()); }
			}
			case 949 -> { // living_attribute_base
				LivingEntity le = readLiving(r);
				String attrName = r.string();
				Holder<Attribute> attr = attribute(attrName);
				if (le == null || attr == null) w.bool(false);
				else { w.bool(true); w.f64(le.getAttributeBaseValue(attr)); }
			}
			case 950 -> { // living_attributes
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false);
				else {
					w.bool(true);
					// Encode all registry attribute names? mod probably rarely calls. Send none.
					w.u32(0);
				}
			}
			case 952 -> { // living_equipment
				LivingEntity le = readLiving(r);
				int slotTag = r.i32();
				writeOptionItemStack(w, le == null ? ItemStack.EMPTY : le.getItemBySlot(equipmentSlot(slotTag)));
			}
			case 958 -> { // living_owner
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false);
				else {
					Entity owner = le instanceof net.minecraft.world.entity.TamableAnimal ta ? ta.getOwner() : null;
					if (owner == null) w.bool(false);
					else { w.bool(true); w.uuid(owner.getUUID()); }
				}
			}
			case 960 -> { // living_used_item_hand
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false);
				else { w.bool(true); w.u32(le.getUsedItemHand() == net.minecraft.world.InteractionHand.MAIN_HAND ? 0 : 1); }
			}
			case 961 -> { // living_is_blocking
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false); else { w.bool(true); w.bool(le.isBlocking()); }
			}
			case 968 -> { // living_player
				LivingEntity le = readLiving(r);
				if (le instanceof ServerPlayer p) { w.bool(true); writePlayerRefBody(w, p); }
				else w.bool(false);
			}
			case 1008 -> { // dragon_phase
				Entity e = readEntityRef(r);
				if (e instanceof EnderDragon d) {
					w.bool(true);
					var phase = d.getPhaseManager().getCurrentPhase().getPhase();
					w.u32(dragonPhaseTag(phase));
				} else w.bool(false);
			}
			case 1011 -> { // mob_goals
				Mob m = readMob(r);
				if (m == null) w.bool(false);
				else {
					w.bool(true);
					List<GoalEntry> list = listGoals(m.getGoalSelector(), false);
					w.u32(list.size());
					for (GoalEntry g : list) writeGoalEntry(w, g);
				}
			}
			case 1012 -> { // mob_target_goals
				Mob m = readMob(r);
				if (m == null) w.bool(false);
				else {
					w.bool(true);
					List<GoalEntry> list = listGoals(targetSelector(m), true);
					w.u32(list.size());
					for (GoalEntry g : list) writeGoalEntry(w, g);
				}
			}
			case 1022 -> { // mob_target
				Mob m = readMob(r);
				LivingEntity t = m == null ? null : m.getTarget();
				if (t == null) w.bool(false);
				else { w.bool(true); writeEntityRefBody(w, t); }
			}
			case 1095 -> { // player_persistent_data
				ServerPlayer p = readPlayerArg(r);
				if (p == null) w.bool(false);
				else {
					CompoundTag data = new CompoundTag();
					// MC has no generic persistent compound; use Forge-like "PlayerPersisted" stored in player's entity NBT via custom command? We keep separate attachment map.
					CompoundTag persisted = PERSISTED.get(p.getUUID());
					if (persisted != null) data.put("PlayerPersisted", persisted.copy());
					w.bool(true);
					writeTagMap(w, data);
				}
			}
			case 1098 -> { // player_is_creative
				ServerPlayer p = readPlayerArg(r);
				if (p == null) w.bool(false); else { w.bool(true); w.bool(p.isCreative()); }
			}
			case 1099 -> { // player_is_spectator
				ServerPlayer p = readPlayerArg(r);
				if (p == null) w.bool(false); else { w.bool(true); w.bool(p.isSpectator()); }
			}
			case 1059 -> { // player_level
				ServerPlayer p = readPlayerArg(r);
				if (p == null) w.bool(false); else { w.bool(true); writeLevelRefBody(w, p.level()); }
			}
			case 1060 -> { // player_dimension
				ServerPlayer p = readPlayerArg(r);
				if (p == null) w.bool(false);
				else {
					w.bool(true);
					writeIdentifier(w, p.level().dimension().identifier());
				}
			}
			case 1102 -> { // player_abilities
				ServerPlayer p = readPlayerArg(r);
				if (p == null) w.bool(false);
				else {
					w.bool(true);
					var ab = p.getAbilities();
					w.bool(ab.invulnerable); w.bool(ab.flying); w.bool(ab.mayfly); w.bool(ab.instabuild);
					w.bool(ab.mayBuild); w.f32(ab.getFlyingSpeed()); w.f32(ab.getWalkingSpeed());
				}
			}
			// ---- Backend writes ----
			case 1162 -> { // block_entity_set_name
				w.u8(1); w.u32(0); // Err(Stale)
			}
			case 1166 -> { // boss_bar_set_name
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				Component name = readText(r);
				if (bar == null) { w.u8(0); w.bool(false); }
				else { bar.event().setName(name); w.u8(0); w.bool(true); }
			}
			case 1167 -> { // boss_bar_set_color
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				int color = r.i32();
				if (bar != null) bar.event().setColor(BossEvent.BossBarColor.values()[Math.floorMod(color, BossEvent.BossBarColor.values().length)]);
				w.bool(bar != null);
			}
			case 1172 -> { // boss_bar_set_value
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				int value = r.i32();
				if (bar != null) bar.event().setValue(value);
				w.bool(bar != null);
			}
			case 1173 -> { // boss_bar_set_max
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				int max = r.i32();
				if (bar != null) bar.event().setMax(max);
				w.bool(bar != null);
			}
			case 1175 -> { // boss_bar_add_player
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				ServerPlayer p = readPlayerArg(r);
				if (bar != null && p != null) bar.event().addPlayer(p);
				w.bool(bar != null && p != null);
			}
			case 1176 -> { // boss_bar_remove_player
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				ServerPlayer p = readPlayerArg(r);
				if (bar != null && p != null) bar.event().removePlayer(p);
				w.bool(bar != null && p != null);
			}
			case 1177 -> { // boss_bar_remove
				CustomBossBar bar = barByUuid(readBossBarUuid(r));
				if (bar != null) removeBar(bar);
				w.bool(bar != null);
			}
			case 1162 + 100000 -> {}
			case 1201 -> { // entity_nbt
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { w.bool(true); writeTagMap(w, entityNbt(e)); }
			}
			case 1202 -> { // entity_merge_nbt
				Entity e = readEntityRef(r);
				CompoundTag nbt = readTagMap(r);
				if (e == null) w.bool(false);
				else {
					mergeEntityNbt(e, nbt);
					w.bool(true);
				}
			}
			case 1204 -> { // entity_add_tag
				Entity e = readEntityRef(r);
				String tag = r.string();
				w.bool(e != null && e.addTag(tag));
			}
			case 1205 -> { // entity_remove_tag
				Entity e = readEntityRef(r);
				String tag = r.string();
				w.bool(e != null && e.removeTag(tag));
			}
			case 1206 -> { // entity_set_custom_name
				Entity e = readEntityRef(r);
				Component name = r.present() ? readText(r) : null;
				if (e == null) { w.u8(0); w.bool(false); }
				else {
					e.setCustomName(name);
					e.setCustomNameVisible(name != null);
					w.u8(0); w.bool(true);
				}
			}
			case 1223 -> { // entity_uuid
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { w.bool(true); w.uuid(e.getUUID()); }
			}
			case 1224 -> { // entity_set_invulnerable
				Entity e = readEntityRef(r);
				boolean inv = r.bool();
				if (e == null) w.bool(false);
				else { e.setPermanentlyInvulnerable(inv); w.bool(true); }
			}
			case 1228 -> { // entity_hurt
				Entity e = readEntityRef(r);
				String damageType = r.string();
				float amount = r.f32();
				Entity direct = r.present() ? readEntityRef(r) : null;
				Entity causing = r.present() ? readEntityRef(r) : null;
				if (e == null) w.bool(false);
				else {
					ServerLevel l = levelOf(e);
					DamageSource src = damageSource(l, damageType, causing, direct);
					w.bool(true);
					w.bool(l != null && e.hurtServer(l, src, amount));
				}
			}
			case 1229 -> { // entity_set_velocity
				Entity e = readEntityRef(r);
				double x = r.f64(), y = r.f64(), z = r.f64();
				if (e == null) w.bool(false);
				else { e.setDeltaMovement(x, y, z); w.bool(true); }
			}
			case 1231 -> { // entity_teleport_to
				Entity e = readEntityRef(r);
				double x = r.f64(), y = r.f64(), z = r.f64();
				boolean hasRot = r.present();
				float yaw = hasRot ? r.f32() : e != null ? e.getYRot() : 0;
				float pitch = hasRot ? r.f32() : e != null ? e.getXRot() : 0;
				if (e == null) w.bool(false);
				else if (e instanceof ServerPlayer sp) {
					sp.connection.teleport(x, y, z, yaw, pitch);
					w.bool(true);
				} else {
					ServerLevel l = levelOf(e);
					boolean ok = l != null && e.teleportTo(l, x, y, z, java.util.Set.of(), yaw, pitch, true);
					if (!ok) { e.snapTo(x, y, z, yaw, pitch); ok = true; }
					w.bool(ok);
				}
			}
			case 1235 -> { // entity_run_command
				Entity e = readEntityRef(r);
				String cmd = r.string();
				int perm = r.i32();
				if (e == null || server == null) w.bool(false);
				else {
					w.bool(runCommandAs(e, cmd, perm));
				}
			}
			case 1238 -> { // entity_set_rotation
				Entity e = readEntityRef(r);
				float yaw = r.f32(), pitch = r.f32();
				if (e == null) w.bool(false);
				else { e.setYRot(yaw); e.setXRot(pitch); e.setYHeadRot(yaw); w.bool(true); }
			}
			case 1241 -> { // entity_push
				Entity e = readEntityRef(r);
				double x = r.f64(), y = r.f64(), z = r.f64();
				if (e == null) w.bool(false);
				else {
					e.push(x, y, z);
					w.bool(true);
				}
			}
			case 1243 -> { // entity_discard
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { e.discard(); w.bool(true); }
			}
			case 1244 -> { // entity_remove
				Entity e = readEntityRef(r);
				int reason = r.i32();
				if (e == null) w.bool(false);
				else {
					e.remove(reason == 0 ? Entity.RemovalReason.KILLED : Entity.RemovalReason.DISCARDED);
					w.bool(true);
				}
			}
			case 1252 -> { // entity_play_sound
				Entity e = readEntityRef(r);
				String sound = r.string();
				float vol = r.f32(), pitch = r.f32();
				if (e == null) w.bool(false);
				else {
					ServerLevel l = levelOf(e);
					if (l != null) l.playSound(null, e.getX(), e.getY(), e.getZ(), soundEvent(sound), SoundSource.HOSTILE, vol, pitch);
					w.bool(l != null);
				}
			}
			case 1257 -> { // entity_extinguish_fire
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else { e.extinguishFire(); e.setRemainingFireTicks(0); w.bool(true); }
			}
			case 1264 -> { // entity_set_activation_range
				Entity e = readEntityRef(r);
				boolean has = r.present();
				double range = has ? r.f64() : 0;
				if (e instanceof Mob m && has && range > 0) m.setPersistenceRequired();
				w.bool(e != null);
			}
			case 1266 -> { // entity_detonate
				Entity e = readEntityRef(r);
				if (e == null) w.bool(false);
				else {
					ServerLevel l = levelOf(e);
					if (l == null) w.bool(false);
					else {
						// Creeper-like detonation: explode without breaking blocks.
						l.explode(e, e.getX(), e.getY(), e.getZ(), 3.0f, false, Level.ExplosionInteraction.NONE);
						w.bool(true);
					}
				}
			}
			case 1277 -> { // entity_set_invisible
				Entity e = readEntityRef(r);
				boolean inv = r.bool();
				if (e == null) w.bool(false);
				else { e.setInvisible(inv); w.bool(true); }
			}
			case 1294 -> { // item_entity_set_target
				Entity e = readEntityRef(r);
				if (r.present()) r.uuid();
				if (e instanceof ItemEntity ie) w.bool(true);
				else w.bool(false);
			}
			case 1315 -> { // water_ticket_remove
				r.i32(); r.i32(); r.i32(); r.i64();
				w.bool(false);
			}
			case 1326 -> { // chunk_set_transient_forced
				ServerLevel l = readLevel(r);
				int cx = r.i32(), cz = r.i32();
				int controller = r.i32();
				String registered = r.string();
				UUID uuid = r.uuid();
				boolean forced = r.bool();
				boolean naturalSpawning = r.bool();
				if (l == null) w.bool(false);
				else {
					String key = l.dimension().identifier() + "|" + controller + "|" + uuid + "|" + cx + "|" + cz;
					int footprint = TICKET_FOOTPRINT.getOrDefault(controller, 1);
					int radius = footprint == 2 ? 3 : 2;
					var pos = new net.minecraft.world.level.ChunkPos(cx, cz);
					try {
						if (forced) {
							l.getChunkSource().addTicketWithRadius(JAB_TICKET, pos, radius);
							ACTIVE_TICKETS.put(key, radius);
						} else {
							Integer had = ACTIVE_TICKETS.remove(key);
							if (had != null) l.getChunkSource().removeTicketWithRadius(JAB_TICKET, pos, had);
						}
						w.bool(true);
					} catch (Throwable t) {
						w.bool(false);
					}
				}
			}
			case 1329 -> { // level_set_block
				ServerLevel l = readLevel(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				BlockState st = readBlockState(r);
				int flags = r.i32();
				if (l == null) { w.u8(1); w.u32(0); }
				else { w.u8(0); w.bool(l.setBlock(new BlockPos(x, y, z), st, flags | 2, 512)); }
			}
			case 1333 -> { // level_remove_block
				ServerLevel l = readLevel(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				boolean moving = r.bool();
				if (l == null) w.bool(false);
				else w.bool(l.removeBlock(new BlockPos(x, y, z), moving));
			}
			case 1338 -> { // level_destroy_block
				ServerLevel l = readLevel(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				boolean drop = r.bool();
				ItemStack tool = r.present() ? readItemStack(r) : ItemStack.EMPTY;
				boolean flag = r.bool();
				if (l == null) { w.u8(1); w.u32(0); }
				else {
					BlockPos pos = new BlockPos(x, y, z);
					BlockState st = l.getBlockState(pos);
					l.destroyBlock(pos, drop);
					w.u8(0);
					if (drop) {
						List<ItemStack> drops = Block.getDrops(st, l, pos, null, null, tool);
						w.bool(true);
						w.u32(drops.size());
						for (ItemStack s : drops) writeItemStack(w, s);
					} else w.bool(false);
				}
			}
			case 1353 -> { // chunk_request_ticket_release
				r.i32(); r.i32(); r.i32(); r.i64();
				w.bool(true);
			}
			case 1375 -> { // level_play_sound
				ServerLevel l = readLevel(r);
				String sound = r.string();
				double x = r.f64(), y = r.f64(), z = r.f64();
				int source = r.i32();
				float vol = r.f32(), pitch = r.f32();
				if (l == null) w.bool(false);
				else {
					l.playSound(null, x, y, z, soundEvent(sound), soundSource(source), vol, pitch);
					w.bool(true);
				}
			}
			case 1379 -> { // level_send_particles
				ServerLevel l = readLevel(r);
				ParticleSpec spec = readParticleSpec(r);
				BlockState state = r.present() ? readBlockState(r) : null;
				double x = r.f64(), y = r.f64(), z = r.f64();
				double sx = r.f64(), sy = r.f64(), sz = r.f64();
				double speed = r.f64();
				int count = r.i32();
				ParticleOptions opt = buildParticleOptions(spec, state);
				if (l == null || opt == null) w.bool(false);
				else {
					l.sendParticles(opt, x, y, z, count, sx, sy, sz, speed);
					w.bool(true);
				}
			}
			case 1387 -> { // level_explode
				ServerLevel l = readLevel(r);
				Entity source = r.present() ? readEntityRef(r) : null;
				double x = r.f64(), y = r.f64(), z = r.f64();
				float radius = r.f32();
				boolean fire = r.bool();
				int interaction = r.i32();
				ExplosionSettingsData settings = readExplosionSettings(r);
				if (l == null) { w.u8(1); w.u32(0); }
				else {
					Level.ExplosionInteraction mode = switch (interaction) {
						case 0 -> Level.ExplosionInteraction.NONE;
						case 1 -> Level.ExplosionInteraction.BLOCK;
						case 2 -> Level.ExplosionInteraction.MOB;
						case 3 -> Level.ExplosionInteraction.TNT;
						default -> Level.ExplosionInteraction.TRIGGER;
					};
					DamageSource src = settings.damageType != null
						? damageSource(l, settings.damageType, source, source)
						: (source != null ? l.damageSources().explosion(source, source) : l.damageSources().explosion(null));
					ExplosionDamageCalculator calc = null;
					if (settings.explodesBlocks != null || settings.damagesEntities != null) {
						calc = new ExplosionDamageCalculator() {
							@Override public boolean shouldBlockExplode(net.minecraft.world.level.Explosion explosion, net.minecraft.world.level.BlockGetter reader, BlockPos pos, BlockState st, float power) {
								return settings.explodesBlocks == null || settings.explodesBlocks;
							}
							@Override public boolean shouldDamageEntity(net.minecraft.world.level.Explosion explosion, Entity entity) {
								return settings.damagesEntities == null || settings.damagesEntities;
							}
							@Override public float getKnockbackMultiplier(Entity entity) {
								return settings.knockback == null ? 1.0f : settings.knockback;
							}
						};
					}
					l.explode(source, src, calc, x, y, z, radius, fire, mode);
					w.u8(0);
				}
			}
			case 1391 -> { // level_strike_lightning
				ServerLevel l = readLevel(r);
				double x = r.f64(), y = r.f64(), z = r.f64();
				boolean effect = r.bool();
				if (l == null) w.bool(false);
				else {
					net.minecraft.world.entity.LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
					if (bolt == null) w.bool(false);
					else {
						bolt.snapTo(x, y, z, 0.0f, 0.0f);
						if (effect) bolt.setVisualOnly(true);
						l.addFreshEntity(bolt);
						w.bool(true);
					}
				}
			}
			case 1410 -> { // living_add_effect
				LivingEntity le = readLiving(r);
				int slot = r.i32();
				int duration = r.i32(), amp = r.i32();
				boolean ambient = r.bool(), visible = r.bool(), showIcon = r.bool();
				Holder<MobEffect> holder = effect(slot);
				if (le == null || holder == null) w.bool(false);
				else {
					MobEffectInstance inst = new MobEffectInstance(holder, duration, amp, ambient, visible, showIcon);
					w.bool(le.addEffect(inst));
				}
			}
			case 1411 -> { // living_remove_effect
				LivingEntity le = readLiving(r);
				int slot = r.i32();
				Holder<MobEffect> holder = effect(slot);
				if (le == null || holder == null) w.bool(false);
				else w.bool(le.removeEffect(holder));
			}
			case 1423 -> { // living_set_health
				LivingEntity le = readLiving(r);
				float health = r.f32();
				if (le == null) w.bool(false);
				else { le.setHealth(health); w.bool(true); }
			}
			case 1425 -> { // living_heal
				LivingEntity le = readLiving(r);
				float amount = r.f32();
				if (le == null) w.bool(false);
				else { le.heal(amount); w.bool(true); }
			}
			case 1427 -> { // living_add_attribute_modifier
				LivingEntity le = readLiving(r);
				String attrId = r.string();
				Identifier modId = readIdentifier(r);
				double amount = r.f64();
				int op = r.i32();
				int lifetime = r.i32();
				Holder<Attribute> attr = attribute(attrId);
				if (le == null || attr == null) w.bool(false);
				else {
					AttributeInstance ai = le.getAttribute(attr);
					if (ai == null) w.bool(false);
					else {
						AttributeModifier mod = new AttributeModifier(modId, amount, attributeOperation(op));
						if (lifetime == 1) ai.addOrReplacePermanentModifier(mod); else ai.addTransientModifier(mod);
						w.bool(true);
					}
				}
			}
			case 1428 -> { // replace_attribute_modifier
				LivingEntity le = readLiving(r);
				String attrId = r.string();
				Identifier modId = readIdentifier(r);
				double amount = r.f64();
				int op = r.i32();
				int lifetime = r.i32();
				Holder<Attribute> attr = attribute(attrId);
				if (le == null || attr == null) w.bool(false);
				else {
					AttributeInstance ai = le.getAttribute(attr);
					if (ai == null) w.bool(false);
					else {
						AttributeModifier mod = new AttributeModifier(modId, amount, attributeOperation(op));
						if (lifetime == 1) ai.addOrReplacePermanentModifier(mod); else ai.addOrUpdateTransientModifier(mod);
						w.bool(true);
					}
				}
			}
			case 1429 -> { // remove_attribute_modifier
				LivingEntity le = readLiving(r);
				String attrId = r.string();
				Identifier modId = readIdentifier(r);
				Holder<Attribute> attr = attribute(attrId);
				if (le == null || attr == null) w.bool(false);
				else {
					AttributeInstance ai = le.getAttribute(attr);
					w.bool(ai != null && ai.removeModifier(modId));
				}
			}
			case 1430 -> { // set_attribute_base
				LivingEntity le = readLiving(r);
				String attrId = r.string();
				double value = r.f64();
				Holder<Attribute> attr = attribute(attrId);
				if (le == null || attr == null) w.bool(false);
				else {
					AttributeInstance ai = le.getAttribute(attr);
					if (ai == null) w.bool(false);
					else { ai.setBaseValue(value); w.bool(true); }
				}
			}
			case 1431 -> { // living_set_equipment
				LivingEntity le = readLiving(r);
				int slotTag = r.i32();
				ItemStack stack = r.present() ? readItemStack(r) : ItemStack.EMPTY;
				if (le == null) { w.u8(0); w.bool(false); }
				else {
					le.setItemSlot(equipmentSlot(slotTag), stack);
					w.u8(0); w.bool(true);
				}
			}
			case 1433 -> { // living_hurt_and_break
				LivingEntity le = readLiving(r);
				int slotTag = r.i32();
				int amount = r.i32();
				if (le == null) w.bool(false);
				else {
					EquipmentSlot eq = equipmentSlot(slotTag);
					ItemStack st = le.getItemBySlot(eq);
					if (st.isEmpty()) w.bool(false);
					else {
						ServerLevel l = levelOf(le);
						if (l != null) st.hurtAndBreak(amount, l, le instanceof ServerPlayer sp ? sp : null, s -> le.setItemSlot(eq, s));
						ItemStack after = le.getItemBySlot(eq);
						if (after.isEmpty()) w.bool(false);
						else { w.bool(true); writeItemStack(w, after); }
					}
				}
			}
			case 1434 -> { // living_drop
				LivingEntity le = readLiving(r);
				ItemStack stack = readItemStack(r);
				boolean dropAround = r.bool();
				boolean includeThrower = r.bool();
				if (le == null) { w.u8(0); w.bool(false); }
				else {
					ServerLevel l = levelOf(le);
					if (l == null) { w.u8(0); w.bool(false); }
					else {
						ItemEntity entity = new ItemEntity(l, le.getX(), le.getY() + 1.0, le.getZ(), stack);
						entity.setPickUpDelay(40);
						l.addFreshEntity(entity);
						w.u8(0); w.bool(true); writeEntityRefBody(w, entity);
					}
				}
			}
			case 1443 -> { // living_start_using_item
				LivingEntity le = readLiving(r);
				int hand = r.i32();
				if (le == null) w.bool(false);
				else { le.startUsingItem(hand == 0 ? net.minecraft.world.InteractionHand.MAIN_HAND : net.minecraft.world.InteractionHand.OFF_HAND); w.bool(true); }
			}
			case 1444 -> { // living_release_using_item
				LivingEntity le = readLiving(r);
				if (le == null) w.bool(false);
				else { le.releaseUsingItem(); w.bool(true); }
			}
			case 1467 -> { // dragon_set_phase
				Entity e = readEntityRef(r);
				int phaseTag = r.i32();
				if (e instanceof EnderDragon d) {
					EnderDragonPhase<?> phase = dragonPhase(phaseTag);
					if (phase != null) { d.getPhaseManager().setPhase(phase); w.bool(true); }
					else w.bool(false);
				} else w.bool(false);
			}
			case 1468, 1469 -> { // mob_add_goal / mob_add_target_goal
				Mob m = readMob(r);
				int priority = r.i32();
				int goalSpec = r.i32();
				boolean handled = false;
				if (m != null) handled = addGoal(m, priority, goalSpec, id == 1469, r);
				w.bool(handled);
			}
			case 1475 -> { // mob_stop
				Mob m = readMob(r);
				if (m == null) w.bool(false);
				else { m.getNavigation().stop(); w.bool(true); }
			}
			case 1481 -> { // mob_set_target
				Mob m = readMob(r);
				LivingEntity target = r.present() ? readLiving(r) : null;
				if (m == null) w.bool(false);
				else { m.setTarget(target); w.bool(true); }
			}
			case 1485 -> { // mob_set_ai_paused
				Mob m = readMob(r);
				boolean paused = r.bool();
				if (m == null) { w.u8(1); w.u32(0); } // Stale
				else {
					m.setNoAi(paused);
					if (paused) m.getNavigation().stop();
					w.u8(0);
				}
			}
			case 1491 -> { // mob_attack
				Mob m = readMob(r);
				LivingEntity target = readLiving(r);
				if (m == null || target == null) w.bool(false);
				else {
					ServerLevel l = levelOf(m);
					w.bool(l != null && m.doHurtTarget(l, target));
				}
			}
			case 1504 -> { // player_tell
				ServerPlayer p = readPlayerArg(r);
				Component text = readText(r);
				if (p == null) { w.u8(0); w.bool(false); }
				else { p.sendSystemMessage(text); w.u8(0); w.bool(true); }
			}
			case 1505 -> { // action_bar
				ServerPlayer p = readPlayerArg(r);
				Component text = readText(r);
				if (p == null) { w.u8(0); w.bool(false); }
				else { p.sendOverlayMessage(text); w.u8(0); w.bool(true); }
			}
			case 1506 -> { // player_title
				ServerPlayer p = readPlayerArg(r);
				Component text = readText(r);
				if (p == null) { w.u8(0); w.bool(false); }
				else {
					p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(text));
					w.u8(0); w.bool(true);
				}
			}
			case 1530 -> { // player_hide
				ServerPlayer p = readPlayerArg(r);
				boolean hide = r.present();
				if (p == null) w.bool(false);
				else {
					if (hide) p.setInvisible(r.u8() == 0); // approximate
					w.bool(true);
				}
			}
			case 1535 -> { // player_open_menu
				ServerPlayer p = readPlayerArg(r);
				readLevel(r);
				r.i32(); r.i32(); r.i32();
				r.i64();
				w.u8(0); w.bool(false);
			}
			case 1551 -> { // player_attack
				ServerPlayer p = readPlayerArg(r);
				Entity target = readEntityRef(r);
				if (p == null || target == null) { w.u8(1); w.u32(0); }
				else { p.attack(target); w.u8(0); w.bool(true); }
			}
			case 1580 -> { // player_play_sound
				ServerPlayer p = readPlayerArg(r);
				String sound = r.string();
				int source = r.i32();
				float vol = r.f32(), pitch = r.f32();
				if (p == null) w.bool(false);
				else {
					p.level().playSound(null, p.getX(), p.getY(), p.getZ(), soundEvent(sound), soundSource(source), vol, pitch);
					w.bool(true);
				}
			}
			case 1584 -> { // player_destroy_block
				ServerPlayer p = readPlayerArg(r);
				int x = r.i32(), y = r.i32(), z = r.i32();
				boolean drop = r.bool();
				if (p == null) w.bool(false);
				else {
					ServerLevel l = p.level();
					l.destroyBlock(new BlockPos(x, y, z), drop, p);
					w.bool(true);
				}
			}
			case 1606 -> { // player_set_persistent_data
				ServerPlayer p = readPlayerArg(r);
				CompoundTag data = readTagMap(r);
				if (p == null) { w.u8(1); w.u32(0); }
				else {
					CompoundTag persisted = data.getCompoundOrEmpty("PlayerPersisted");
					PERSISTED.put(p.getUUID(), persisted.copy());
					w.u8(0);
				}
			}
			case 1612 -> { // player_refresh
				ServerPlayer p = readPlayerArg(r);
				w.bool(p != null);
			}
			case 1614 -> { // player_set_velocity
				ServerPlayer p = readPlayerArg(r);
				double x = r.f64(), y = r.f64(), z = r.f64();
				if (p == null) w.bool(false);
				else {
					p.setDeltaMovement(x, y, z);
					try { p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p)); } catch (Throwable ignored) {}
					w.bool(true);
				}
			}
			case 1629 -> { // raid_stop
				w.bool(false);
			}
			case 1809 -> { // Players::server_players
				List<ServerPlayer> ps = server == null ? List.of() : server.getPlayerList().getPlayers();
				w.u32(ps.size());
				for (ServerPlayer p : ps) writePlayerRefBody(w, p);
			}
			case 1811 -> { // Players::acting_player
				writePlayerRef(w, actingPlayer);
			}
			case 1795 -> { // Commands::feedback
				Component text = readText(r);
				CommandSourceStack src = CURRENT_COMMAND_SOURCE.get();
				if (src != null) src.sendSuccess(() -> text, false);
				w.u8(0);
			}
			case 1796 -> { // Commands::feedback_broadcast
				Component text = readText(r);
				if (server != null) server.getPlayerList().broadcastSystemMessage(text, false);
				w.u8(0);
			}
			case 1797 -> { // Commands::failure
				Component text = readText(r);
				CommandSourceStack src = CURRENT_COMMAND_SOURCE.get();
				if (src != null) src.sendFailure(text);
				w.u8(0);
			}
			case 1298, 1299, 1309, 1403, 1405, 1407, 1410 + 100000 -> {}
			default -> {
				JustAnotherBossesMod.LOGGER.warn("Unhandled Horizon host call id {}", id);
				return new byte[0];
			}
		}
		return w.bytes();
	}

	// ---- helpers used by handle ----
	private static final Map<UUID, CompoundTag> PERSISTED = new HashMap<>();
	public static final String PERSISTED_KEY = "JustAnotherBossesPersisted";

	public static void savePlayerPersisted(ServerPlayer player, net.minecraft.world.level.storage.ValueOutput out) {
		CompoundTag tag = PERSISTED.get(player.getUUID());
		if (tag != null && !tag.isEmpty()) out.store(PERSISTED_KEY, CompoundTag.CODEC, tag.copy());
	}

	public static void loadPlayerPersisted(ServerPlayer player, net.minecraft.world.level.storage.ValueInput in) {
		in.read(PERSISTED_KEY, CompoundTag.CODEC).ifPresent(tag -> PERSISTED.put(player.getUUID(), tag.copy()));
	}
	private static final Map<UUID, Integer> MOD_MENUS = new HashMap<>();

	private static ServerPlayer firstPlayer() {
		if (server == null) return null;
		List<ServerPlayer> ps = server.getPlayerList().getPlayers();
		return ps.isEmpty() ? null : ps.get(0);
	}

	private static void writeEntityRefBody(WireWriter w, Entity e) {
		w.i64(EPOCH);
		w.u32(entityId(e));
	}

	private static void writeLevelRefBody(WireWriter w, ServerLevel l) {
		w.i64(EPOCH);
		w.u32(dimensionSlot(key(l.dimension().identifier())));
		w.u32(0);
	}

	private static void writePlayerRefBody(WireWriter w, ServerPlayer p) {
		writeEntityRefRaw(w, p.getId());
		w.uuid(p.getUUID());
	}

	private static void writeBossBar(WireWriter w, CustomBossBar bar) {
		if (bar == null) w.bool(false);
		else { w.bool(true); w.i64(EPOCH); w.uuid(bar.uuid()); }
	}

	private static void writeActiveEffect(WireWriter w, MobEffectInstance inst, Holder<MobEffect> holder) {
		int slot = -1;
		for (int i = 0; i < EFFECT_BY_SLOT.size(); i++) if (EFFECT_BY_SLOT.get(i).equals(holder)) { slot = i; break; }
		w.u32(slot);
		w.i32(inst.getDuration());
		w.i32(inst.getAmplifier());
		w.bool(inst.isAmbient());
		w.bool(inst.isVisible());
		w.bool(inst.showIcon());
	}

	private static BlockState parseBlockState(String text) {
		if (server == null) return null;
		try {
			return BlockStateParser.parseForBlock(server.registryAccess().lookupOrThrow(Registries.BLOCK), text, false).blockState();
		} catch (Throwable t) {
			try {
				Block b = BuiltInRegistries.BLOCK.getValue(id(text));
				return b == null ? null : b.defaultBlockState();
			} catch (Throwable t2) {
				return null;
			}
		}
	}

	private static void syncBars() {
		if (server == null) return;
		try {
			for (CustomBossEvent event : server.getCustomBossEvents().getEvents()) {
				UUID uuid = event.getId();
				if (!BAR_BY_UUID.containsKey(uuid)) {
					String id = event.customId().toString();
					CustomBossBar bar = new CustomBossBar(nextBarSlot++, uuid, id, event);
					BARS.put(bar.slot(), bar);
					BAR_BY_UUID.put(uuid, bar.slot());
				}
			}
		} catch (Throwable ignored) {}
	}

	private static CustomBossBar findBar(String id) {
		for (CustomBossBar bar : BARS.values()) if (bar.horizonId().equals(id)) return bar;
		syncBars();
		for (CustomBossBar bar : BARS.values()) if (bar.horizonId().equals(id)) return bar;
		return null;
	}

	private static CustomBossBar barByUuid(UUID uuid) {
		Integer slot = BAR_BY_UUID.get(uuid);
		return slot == null ? null : BARS.get(slot);
	}

	private static List<CustomBossBar> allBars() {
		syncBars();
		return new ArrayList<>(BARS.values());
	}

	private static CustomBossBar createBar(String id, Component title) {
		if (server == null) return null;
		CustomBossBar existing = findBar(id);
		if (existing != null) return existing;
		try {
			CustomBossEvents events = server.getCustomBossEvents();
			Identifier bid = Identifier.parse(id);
			CustomBossEvent event = events.get(bid);
			if (event == null) event = events.create(RandomSource.create(), bid, title);
			CustomBossBar bar = new CustomBossBar(nextBarSlot++, event.getId(), id, event);
			BARS.put(bar.slot(), bar);
			BAR_BY_UUID.put(bar.uuid(), bar.slot());
			return bar;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Could not create boss bar {}", id, t);
			return null;
		}
	}

	private static void removeBar(CustomBossBar bar) {
		BARS.remove(bar.slot());
		BAR_BY_UUID.remove(bar.uuid());
		if (server != null) {
			try { server.getCustomBossEvents().remove(bar.event()); } catch (Throwable ignored) {}
		}
	}

	private static Entity summon(ServerLevel level, String kind, double[] pos, CompoundTag nbt) {
		if (level == null) return null;
		try {
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id(kind)).orElse(null);
			if (type == null) return null;
			Entity e = type.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			if (e == null) return null;
			e.snapTo(pos[0], pos[1], pos[2], 0.0f, 0.0f);
			if (nbt != null && !nbt.isEmpty()) mergeEntityNbt(e, nbt);
			if (!level.addFreshEntity(e)) return null;
			return e;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Summon {} failed", kind, t);
			return null;
		}
	}

	private static CompoundTag entityNbt(Entity e) {
		try {
			TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
			e.saveWithoutId(out);
			return out.buildResult();
		} catch (Throwable t) {
			return new CompoundTag();
		}
	}

	private static void mergeEntityNbt(Entity e, CompoundTag nbt) {
		try {
			CompoundTag full = entityNbt(e);
			mergeTag(full, nbt);
			var input = TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), full);
			e.load(input);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("merge_nbt failed", t);
		}
	}

	private static void mergeTag(CompoundTag target, CompoundTag patch) {
		for (String key : patch.keySet()) {
			Tag value = patch.get(key);
			Tag existing = target.get(key);
			if (value instanceof CompoundTag patchCompound && existing instanceof CompoundTag existingCompound) {
				mergeTag(existingCompound, patchCompound);
			} else if (value != null) {
				target.put(key, value.copy());
			}
		}
	}

	private static boolean runCommandAs(Entity e, String command, int perm) {
		if (server == null) return false;
		try {
			CommandSourceStack source;
			if (e instanceof ServerPlayer sp) source = sp.createCommandSourceStack();
			else source = server.createCommandSourceStack().withEntity(e).withPosition(e.position())
				.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.forLevel(net.minecraft.server.permissions.PermissionLevel.byId(Math.max(0, Math.min(4, perm)))));
			server.getCommands().performPrefixedCommand(source.withSuppressedOutput(), command);
			return true;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Command failed: {}", command, t);
			return false;
		}
	}

	private static DamageSource damageSource(ServerLevel l, String type, Entity causing, Entity direct) {
		try {
			ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, id(type));
			var holder = server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(key);
			return new DamageSource(holder, causing, direct);
		} catch (Throwable t) {
			if (causing instanceof LivingEntity le) return l.damageSources().mobAttack(le);
			return l.damageSources().generic();
		}
	}

	private static int dragonPhaseTag(EnderDragonPhase<?> phase) {
		if (phase == EnderDragonPhase.HOLDING_PATTERN) return 0;
		if (phase == EnderDragonPhase.STRAFE_PLAYER) return 1;
		if (phase == EnderDragonPhase.LANDING_APPROACH) return 2;
		if (phase == EnderDragonPhase.LANDING) return 3;
		if (phase == EnderDragonPhase.TAKEOFF) return 4;
		if (phase == EnderDragonPhase.SITTING_FLAMING) return 5;
		if (phase == EnderDragonPhase.SITTING_SCANNING) return 6;
		if (phase == EnderDragonPhase.SITTING_ATTACKING) return 7;
		if (phase == EnderDragonPhase.CHARGING_PLAYER) return 8;
		if (phase == EnderDragonPhase.DYING) return 9;
		return 10;
	}

	private static EnderDragonPhase<?> dragonPhase(int tag) {
		return switch (tag) {
			case 0 -> EnderDragonPhase.HOLDING_PATTERN;
			case 1 -> EnderDragonPhase.STRAFE_PLAYER;
			case 2 -> EnderDragonPhase.LANDING_APPROACH;
			case 3 -> EnderDragonPhase.LANDING;
			case 4 -> EnderDragonPhase.TAKEOFF;
			case 5 -> EnderDragonPhase.SITTING_FLAMING;
			case 6 -> EnderDragonPhase.SITTING_SCANNING;
			case 7 -> EnderDragonPhase.SITTING_ATTACKING;
			case 8 -> EnderDragonPhase.CHARGING_PLAYER;
			case 9 -> EnderDragonPhase.DYING;
			default -> EnderDragonPhase.HOVERING;
		};
	}

	private record GoalEntry(int priority, String id, boolean running) {}

	private static net.minecraft.world.entity.ai.goal.GoalSelector targetSelector(Mob m) {
		return ((MobAccessor) (Object) m).jab$targetSelector();
	}

	private static List<GoalEntry> listGoals(net.minecraft.world.entity.ai.goal.GoalSelector selector, boolean target) {
		List<GoalEntry> out = new ArrayList<>();
		if (selector == null) return out;
		for (var wrapped : selector.getAvailableGoals()) {
			// WrappedGoal exposes priority and goal; map class to the names the mod queries.
			net.minecraft.world.entity.ai.goal.Goal g = wrapped.getGoal();
			String id = goalId(g);
			out.add(new GoalEntry(wrapped.getPriority(), id, wrapped.isRunning()));
		}
		return out;
	}

	private static String goalId(net.minecraft.world.entity.ai.goal.Goal g) {
		String n = g.getClass().getSimpleName();
		if (n.contains("NearestAttackableTarget")) return "nearest_target";
		if (n.contains("MeleeAttack")) return "melee_attack";
		return n.toLowerCase(Locale.ROOT);
	}

	private static void writeGoalEntry(WireWriter w, GoalEntry g) {
		w.i32(g.priority());
		w.string(g.id());
		w.bool(g.running());
	}

	private static boolean addGoal(Mob m, int priority, int variant, boolean targetSelector, WireReader r) {
		if (variant == 18) { // NearestTarget
			MobFilterData filter = readMobFilter(r);
			boolean mustSee = r.bool();
			boolean mustReach = r.bool();
			int interval = r.i32();
			if (!targetSelector) return false;
			net.minecraft.world.entity.ai.targeting.TargetingConditions.Selector sel = (e, lvl) -> {
				if (e instanceof Player) return filter.player;
				if (filter.player) return false;
				return filter.species.contains(entityTypeId(e));
			};
			if (filter.player) {
				targetSelector(m).addGoal(priority, new NearestAttackableTargetGoal<Player>(m, Player.class, interval, mustSee, mustReach, sel));
			} else {
				targetSelector(m).addGoal(priority, new NearestAttackableTargetGoal<LivingEntity>(m, LivingEntity.class, interval, mustSee, mustReach, sel));
			}
			return true;
		}
		if (variant == 6) { // MeleeAttack
			double speed = r.f64();
			boolean followUnseen = r.bool();
			if (!(m instanceof PathfinderMob pm)) return false;
			if (targetSelector) return false;
			m.getGoalSelector().addGoal(priority, new MeleeAttackGoal(pm, speed, followUnseen));
			return true;
		}
		return false;
	}

	private record MobFilterData(boolean player, List<String> species) {}

	private static MobFilterData readMobFilter(WireReader r) {
		int tag = r.i32();
		if (tag == 0) return new MobFilterData(true, List.of());
		int n = r.count();
		List<String> list = new ArrayList<>();
		for (int i = 0; i < n; i++) list.add(r.string());
		return new MobFilterData(false, list);
	}

	private static Integer openMenu(UUID uuid, int rows, Component title, List<ItemStack> slots, int replace) {
		ServerPlayer p = findPlayerByUuid(uuid);
		if (p == null) return null;
		try {
			// Close existing first (also for InPlace until an in-place menu update is implemented).
			p.closeContainer();
			int size = Math.max(9, Math.min(54, rows * 9));
			SimpleContainer container = new SimpleContainer(size);
			for (int i = 0; i < size && i < slots.size(); i++) container.setItem(i, slots.get(i));
			SimpleMenuProvider provider = new SimpleMenuProvider((id, inv, player) ->
				new ChestMenu(MenuType.GENERIC_9x6, id, inv, container, Math.min(6, Math.max(1, rows))), title);
			OptionalInt result = p.openMenu(provider);
			if (result.isPresent()) MOD_MENUS.put(uuid, result.getAsInt());
			return result.isPresent() ? result.getAsInt() : null;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("open_menu failed", t);
			return null;
		}
	}

	// ---- hook event helpers (called from mixins) ----

	private static JsonObject sourceJson(DamageSource source) {
		JsonObject o = new JsonObject();
		String type = "minecraft:generic";
		try {
			if (source != null) {
				if (server != null) {
					Identifier key = server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getKey(source.type());
					if (key != null) type = key.toString();
				}
				if ("minecraft:generic".equals(type) && source.typeHolder().unwrapKey().isPresent()) {
					type = source.typeHolder().unwrapKey().get().identifier().toString();
				}
			}
		} catch (Throwable ignored) {}
		o.addProperty("damage_type", type);
		Entity causing = source == null ? null : source.getEntity();
		Entity direct = source == null ? null : source.getDirectEntity();
		o.addProperty("causing", causing == null ? 0 : causing.getId());
		o.addProperty("direct", direct == null ? 0 : direct.getId());
		try {
			Vec3 p = source.getSourcePosition();
			if (p != null) {
				JsonArray arr = new JsonArray();
				arr.add(p.x); arr.add(p.y); arr.add(p.z);
				o.add("position", arr);
			}
		} catch (Throwable ignored) {}
		return o;
	}

	private static String uuidHex(UUID u) {
		return String.format("%016x%016x", u.getMostSignificantBits(), u.getLeastSignificantBits());
	}

	private static final Map<Entity, Boolean> NATURAL_SPAWNS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	public static void markNaturalSpawn(Entity e) {
		if (e != null) NATURAL_SPAWNS.put(e, Boolean.TRUE);
	}

	public static boolean onEntityJoin(ServerLevel level, Entity e, boolean loadedFromDisk) {
		if (level == null || e == null) return true;
		try {
			JsonObject v = new JsonObject();
			v.addProperty("dimension", key(level.dimension().identifier()));
			v.addProperty("entity", e.getId());
			v.addProperty("kind", entityTypeId(e));
			JsonArray pos = new JsonArray();
			pos.add(e.getX()); pos.add(e.getY()); pos.add(e.getZ());
			v.add("pos", pos);
			v.addProperty("loaded_from_disk", loadedFromDisk);
			String res = NativeBridge.callHook(2, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) {
				JustAnotherBossesMod.LOGGER.error("entity_join_level error: {}", out.get("__error").getAsString());
				return true;
			}
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("entity_join_level failed", t);
			return true;
		}
	}

	public static void onMobSpawned(ServerLevel level, Entity e) {
		if (!(e instanceof Mob)) return;
		try {
			JsonObject v = new JsonObject();
			v.addProperty("dimension", key(level.dimension().identifier()));
			v.addProperty("kind", entityTypeId(e));
			JsonArray pos = new JsonArray();
			pos.add(e.getX()); pos.add(e.getY()); pos.add(e.getZ());
			v.add("pos", pos);
			v.addProperty("natural", Boolean.TRUE.equals(NATURAL_SPAWNS.remove(e)));
			NativeBridge.callHook(20, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("mob_spawned failed", t);
		}
	}

	public static void onEntityLeave(Entity e, Entity.RemovalReason reason) {
		if (e == null || !(e.level() instanceof ServerLevel level)) return;
		try {
			JsonObject v = new JsonObject();
			v.addProperty("dimension", key(level.dimension().identifier()));
			v.addProperty("entity", e.getId());
			v.addProperty("kind", entityTypeId(e));
			v.addProperty("reason", reason == null ? 1 : reason.ordinal());
			NativeBridge.callHook(3, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("entity_leave_level failed", t);
		}
	}

	public static void onPlayerLogin(ServerPlayer p) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("uuid", uuidHex(p.getUUID()));
			v.addProperty("name", p.getPlainTextName());
			NativeBridge.callHook(5, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("player_logged_in failed", t);
		}
	}

	public static boolean onLivingIncomingDamage(LivingEntity le, DamageSource source, float amount) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.add("source", sourceJson(source));
			v.addProperty("amount", amount);
			String res = NativeBridge.callHook(13, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return true;
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_incoming_damage failed", t);
			return true;
		}
	}

	public static float onLivingDamagePre(LivingEntity le, DamageSource source, float amount) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.add("source", sourceJson(source));
			v.addProperty("amount", amount);
			String res = NativeBridge.callHook(15, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("new_damage")) return out.get("new_damage").getAsFloat();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_damage_pre failed", t);
		}
		return amount;
	}

	public static void onLivingDamagePost(LivingEntity le, DamageSource source) {
		try {
			float before = COMBO_BEFORE.getOrDefault(le.getId(), Float.NaN);
			if (Float.isNaN(before)) before = le.getMaxHealth();
			float after = le.getHealth();
			float healthDamage = Math.max(0.0f, before - after);
			COMBO_BEFORE.remove(le.getId());
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.add("source", sourceJson(source));
			v.addProperty("health_damage", healthDamage);
			NativeBridge.callHook(16, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_damage_post failed", t);
		}
	}

	private static final Map<Integer, Float> COMBO_BEFORE = new HashMap<>();
	private static final ThreadLocal<CommandSourceStack> CURRENT_COMMAND_SOURCE = new ThreadLocal<>();

	public static void markDamageBefore(LivingEntity le) {
		COMBO_BEFORE.putIfAbsent(le.getId(), le.getHealth());
	}

	public static boolean onLivingDeath(LivingEntity le, DamageSource source) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.add("source", sourceJson(source));
			String res = NativeBridge.callHook(10, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return true;
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_death failed", t);
			return true;
		}
	}

	public static boolean onLivingDrops(LivingEntity le, DamageSource source) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.add("source", sourceJson(source));
			String res = NativeBridge.callHook(11, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return true;
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_drops failed", t);
			return true;
		}
	}

	public static int onLivingExperienceDrop(LivingEntity le, int original) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.addProperty("original", original);
			v.addProperty("amount", original);
			String res = NativeBridge.callHook(12, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return original;
			if (out.has("cancel") && out.get("cancel").getAsBoolean()) return 0;
			if (out.has("amount")) return out.get("amount").getAsInt();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_experience_drop failed", t);
		}
		return original;
	}

	public static boolean onLivingKnockback(LivingEntity le, DamageSource source) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("kind", entityTypeId(le));
			v.add("source", sourceJson(source));
			String res = NativeBridge.callHook(14, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return true;
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_knockback failed", t);
			return true;
		}
	}

	public static void onLivingHeal(LivingEntity le, float amount) {
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", le.getId());
			v.addProperty("amount", amount);
			NativeBridge.callHook(19, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("living_heal failed", t);
		}
	}

	public static boolean onAttackEntity(Player player, Entity target) {
		try {
			setActingPlayer(player instanceof ServerPlayer sp ? sp : null);
			JsonObject v = new JsonObject();
			ServerLevel level = levelOf(player);
			v.addProperty("dimension", level == null ? "minecraft:overworld" : key(level.dimension().identifier()));
			v.addProperty("entity", target.getId());
			v.addProperty("kind", entityTypeId(target));
			JsonArray pos = new JsonArray();
			pos.add(target.getX()); pos.add(target.getY()); pos.add(target.getZ());
			v.add("pos", pos);
			String res = NativeBridge.callHook(18, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return true;
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("attack_entity failed", t);
			return true;
		} finally {
			setActingPlayer(null);
		}
	}

	public static boolean onEntityTravel(Entity entity, ServerLevel destination) {
		if (entity == null || destination == null) return true;
		try {
			JsonObject v = new JsonObject();
			v.addProperty("entity", entity.getId());
			v.addProperty("dimension", key(destination.dimension().identifier()));
			v.addProperty("cause", "teleport");
			String res = NativeBridge.callHook(4, v);
			JsonObject out = JsonParser.parseString(res).getAsJsonObject();
			if (out.has("__error")) return true;
			return !out.has("cancel") || !out.get("cancel").getAsBoolean();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("entity_travel_to_dimension failed", t);
			return true;
		}
	}

	public static void onEntityPlace(ServerLevel level, Player placer, BlockPos pos, BlockState state, BlockState against) {
		if (level == null || pos == null || state == null) return;
		try {
			JsonObject v = new JsonObject();
			JsonArray p = new JsonArray();
			p.add(pos.getX()); p.add(pos.getY()); p.add(pos.getZ());
			v.add("pos", p);
			v.addProperty("state_block", blockSlot(state.getBlock()));
			v.addProperty("state_ord", state.getBlock().getStateDefinition().getPossibleStates().indexOf(state));
			BlockState ag = against == null ? level.getBlockState(pos.below()) : against;
			v.addProperty("against_block", blockSlot(ag.getBlock()));
			v.addProperty("against_ord", ag.getBlock().getStateDefinition().getPossibleStates().indexOf(ag));
			if (placer != null) v.addProperty("placer", placer.getId());
			NativeBridge.callHook(17, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("entity_place failed", t);
		}
	}

	public static boolean onMenuClicked(ServerPlayer player, int containerId, int slot, int button, int mode) {
		if (player == null || player.containerMenu == null || player.containerMenu.containerId != containerId) return false;
		Integer tracked = MOD_MENUS.get(player.getUUID());
		try {
			JsonObject v = new JsonObject();
			v.addProperty("uuid", uuidHex(player.getUUID()));
			v.addProperty("window", containerId);
			v.addProperty("slot", slot);
			v.addProperty("button", button);
			v.addProperty("mode", mode);
			NativeBridge.callHook(7, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("menu_clicked failed", t);
		}
		return tracked != null && tracked == containerId;
	}

	public static void onMenuClosed(Player player, int containerId) {
		if (!(player instanceof ServerPlayer sp)) return;
		Integer tracked = MOD_MENUS.get(sp.getUUID());
		if (tracked != null && tracked == containerId) MOD_MENUS.remove(sp.getUUID());
		try {
			JsonObject v = new JsonObject();
			v.addProperty("uuid", uuidHex(sp.getUUID()));
			v.addProperty("window", containerId);
			NativeBridge.callHook(8, v);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("menu_closed failed", t);
		}
	}

	public static void ensureServer(MinecraftServer s) {
		if (server == null) {
			setServer(s);
			onServerStarted(s);
		}
	}

	private static void onServerStarted(MinecraftServer s) {
		setServer(s);
		// register commands hook once
		loadConfigs(false);
		sendDataPackFiles();
	}

	private static void loadConfigs(boolean reloading) {
		try {
			String res = NativeBridge.callHook(30, new JsonObject());
			JsonObject obj = JsonParser.parseString(res).getAsJsonObject();
			JsonArray arr = obj.getAsJsonArray("configs");
			if (arr == null) return;
			for (JsonElement el : arr) {
				JsonObject c = el.getAsJsonObject();
				String modId = c.get("mod_id").getAsString();
				int kind = c.get("kind").getAsInt();
				String file = c.get("file").getAsString();
				String def = c.get("default").getAsString();
				if (!MOD_ID.equals(modId)) continue;
				Path worldFile = worldServerConfigRoot.resolve(file);
				Path globalFile = configRoot.resolve(file);
				Path chosen;
				String text;
				if (Files.exists(worldFile)) {
					chosen = worldFile;
					text = Files.readString(worldFile, StandardCharsets.UTF_8);
				} else {
					chosen = globalFile;
					if (!Files.exists(globalFile)) {
						Files.createDirectories(globalFile.getParent());
						Files.writeString(globalFile, def, StandardCharsets.UTF_8);
					}
					text = Files.readString(globalFile, StandardCharsets.UTF_8);
				}
				CONFIGS.put(file, new EnchantmentInfo(modId, kind, file, def));
				try { CONFIG_MTIME.put(file, Files.getLastModifiedTime(chosen).toMillis()); } catch (IOException ignored) {}
				JsonObject ev = new JsonObject();
				ev.addProperty("mod_id", modId);
				ev.addProperty("kind", kind);
				ev.addProperty("file", file);
				ev.addProperty("text", text);
				NativeBridge.callHook(reloading ? 32 : 31, ev);
			}
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Config setup failed", t);
		}
	}

	private static void reloadConfigsIfChanged() {
		for (EnchantmentInfo info : CONFIGS.values()) {
			Path worldFile = worldServerConfigRoot.resolve(info.file);
			Path chosen = Files.exists(worldFile) ? worldFile : configRoot.resolve(info.file);
			try {
				long mtime = Files.getLastModifiedTime(chosen).toMillis();
				Long prev = CONFIG_MTIME.get(info.file);
				if (prev != null && prev != mtime) {
					CONFIG_MTIME.put(info.file, mtime);
					JsonObject ev = new JsonObject();
					ev.addProperty("mod_id", info.modId());
					ev.addProperty("kind", info.kind());
					ev.addProperty("file", info.file());
					ev.addProperty("text", Files.readString(chosen, StandardCharsets.UTF_8));
					NativeBridge.callHook(32, ev);
				}
			} catch (IOException ignored) {}
		}
	}

	public static void registerCommands(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
		try {
			String res = NativeBridge.callHook(34, new JsonObject());
			JsonObject obj = JsonParser.parseString(res).getAsJsonObject();
			JsonArray arr = obj.getAsJsonArray("commands");
			if (arr == null) return;
			for (JsonElement el : arr) {
				JsonObject cmd = el.getAsJsonObject();
				String usage = cmd.get("usage").getAsString();
				String root = usage.split(" ", 2)[0];
				if (root.isEmpty()) continue;
				int level = cmd.has("level") ? cmd.get("level").getAsInt() : 0;
				dispatcher.register(com.mojang.brigadier.builder.LiteralArgumentBuilder.<CommandSourceStack>literal(root)
					.executes(ctx -> {
						CommandSourceStack src = ctx.getSource();
						ServerPlayer p = src.getPlayer();
						JsonObject ev = new JsonObject();
						ev.addProperty("uuid", p == null ? "0" : String.format("%016x%016x", p.getUUID().getMostSignificantBits(), p.getUUID().getLeastSignificantBits()));
						ev.addProperty("entity", p == null ? 0 : p.getId());
						ev.addProperty("literal", root);
						ev.addProperty("permission", p == null ? 4 : 0);
						JsonArray pos = new JsonArray();
						Vec3 at = src.getPosition();
						pos.add(at.x); pos.add(at.y); pos.add(at.z);
						ev.add("pos", pos);
						CURRENT_COMMAND_SOURCE.set(src);
						try {
							String out = NativeBridge.callHook(35, ev);
							JsonObject jo = JsonParser.parseString(out).getAsJsonObject();
							return jo.has("cancel") && jo.get("cancel").getAsBoolean() ? 1 : 0;
						} finally {
							CURRENT_COMMAND_SOURCE.remove();
						}
					}));
			}
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Could not register commands", t);
		}
	}

	public static boolean writeDataPackFiles(Path packRoot) {
		try {
			String res = NativeBridge.callHook(6, new JsonObject());
			JsonObject obj = JsonParser.parseString(res).getAsJsonObject();
			JsonArray files = obj.getAsJsonArray("files");
			if (files == null) return false;
			boolean changed = false;
			for (JsonElement el : files) {
				JsonObject f = el.getAsJsonObject();
				String path = f.get("path").getAsString();
				String text = f.get("text").getAsString();
				int slash = path.indexOf('/');
				if (slash <= 0) continue;
				String kind = path.substring(0, slash);
				String rest = path.substring(slash + 1);
				int colon = rest.indexOf(':');
				String ns;
				String fn;
				if (colon >= 0) {
					ns = rest.substring(0, colon);
					fn = rest.substring(colon + 1);
				} else {
					ns = MOD_ID;
					fn = rest;
				}
				Path target = packRoot.resolve("data").resolve(ns).resolve(kind).resolve(fn + (fn.endsWith(".json") ? "" : ".json"));
				if (!Files.exists(target) || !text.equals(Files.readString(target, StandardCharsets.UTF_8))) {
					Files.createDirectories(target.getParent());
					Files.writeString(target, text, StandardCharsets.UTF_8);
					changed = true;
				}
			}
			Path meta = packRoot.resolve("pack.mcmeta");
			String metaText = "{\"pack\":{\"pack_format\":48,\"description\":\"Just Another Bosses advancements\"}}\n";
			if (!Files.exists(meta) || !metaText.equals(Files.readString(meta, StandardCharsets.UTF_8))) {
				Files.writeString(meta, metaText, StandardCharsets.UTF_8);
				changed = true;
			}
			return changed;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Data pack files failed", t);
			return false;
		}
	}

	/** Writes the mod's injected data pack before a dedicated server opens its world. */
	public static void prepareInitialDataPack() {
		try {
			Path gameDir = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
			Path props = gameDir.resolve("server.properties");
			String levelName = "world";
			if (Files.exists(props)) {
				for (String line : Files.readAllLines(props, StandardCharsets.UTF_8)) {
					if (line.startsWith("level-name=")) {
						levelName = line.substring("level-name=".length()).trim();
						break;
					}
				}
			}
			if (levelName.isEmpty()) levelName = "world";
			writeDataPackFiles(gameDir.resolve(levelName).resolve("datapacks").resolve(MOD_ID));
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Initial data pack write failed", t);
		}
	}

	private static void sendDataPackFiles() {
		if (server == null) return;
		Path packRoot = server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(MOD_ID);
		writeDataPackFiles(packRoot);
	}

	public static void onServerTick() {
		if (server == null) return;
		int tick = nextTick();
		JsonObject ev = new JsonObject();
		ev.addProperty("tick", tick);
		ev.addProperty("world_running", true);
		ev.addProperty("authority", server.isDedicatedServer() ? 2 : 1);
		NativeBridge.callHook(1, ev);
		if (tickCounter % 20 == 0) reloadConfigsIfChanged();
	}

	public static void onServerStopping() {
		if (server == null) return;
		for (EnchantmentInfo info : new ArrayList<>(CONFIGS.values())) {
			try {
				JsonObject ev = new JsonObject();
				ev.addProperty("mod_id", info.modId());
				ev.addProperty("kind", info.kind());
				ev.addProperty("file", info.file());
				NativeBridge.callHook(33, ev);
			} catch (Throwable ignored) {}
		}
		JsonObject ev = new JsonObject();
		ev.addProperty("dedicated", server.isDedicatedServer());
		NativeBridge.callHook(9, ev);
	}

	public static void onServerStopped() {
		setServer(null);
		BARS.clear();
		BAR_BY_UUID.clear();
		MOD_MENUS.clear();
		PERSISTED.clear();
		ACTIVE_TICKETS.clear();
		CONFIGS.clear();
		CONFIG_MTIME.clear();
	}

	public static void onReload() {
		if (server == null) return;
		sendDataPackFiles();
		for (EnchantmentInfo info : new ArrayList<>(CONFIGS.values())) {
			try {
				Path worldFile = worldServerConfigRoot.resolve(info.file());
				Path chosen = Files.exists(worldFile) ? worldFile : configRoot.resolve(info.file());
				JsonObject ev = new JsonObject();
				ev.addProperty("mod_id", info.modId());
				ev.addProperty("kind", info.kind());
				ev.addProperty("file", info.file());
				ev.addProperty("text", Files.readString(chosen, StandardCharsets.UTF_8));
				NativeBridge.callHook(32, ev);
			} catch (Throwable ignored) {}
		}
	}

	static final String MOD_ID = "just_another_bosses";
}
