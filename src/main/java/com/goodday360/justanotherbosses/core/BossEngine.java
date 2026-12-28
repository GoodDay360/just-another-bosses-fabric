package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.api.BossRegistry;
import com.mojang.brigadier.CommandDispatcher;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Pure-Java boss engine: tracks bosses per (dimension, entity id), ticks them once per server
 * tick, drives incoming damage/health scaling/loot/knockback hooks, phases, helper sweeping and
 * compendium menus.
 */
public final class BossEngine {
	private record BossKey(String dimension, int id) {
	}

	private static final class Tracked {
		final BossBrain brain;
		final LivingEntity entity;
		final String dimension;
		final int id;

		Tracked(BossBrain brain, LivingEntity entity, String dimension) {
			this.brain = brain;
			this.entity = entity;
			this.dimension = dimension;
			this.id = entity.getId();
		}

		BossContext context(MinecraftServer server) {
			ServerLevel level = BossUtil.levelByDimension(server, dimension);
			if (level == null && entity.level() instanceof ServerLevel sl) level = sl;
			return new BossContext(server, level, entity);
		}
	}

	private static final Object LOCK = new Object();
	private static final Map<BossKey, Tracked> BOSSES = new LinkedHashMap<>();
	private static final List<BossKey> LEFT_WHILE_TICKING = new ArrayList<>();
	private static final Map<Entity, Boolean> NATURAL_SPAWNS =
		Collections.synchronizedMap(new WeakHashMap<>());
	private static final Map<Long, Float> COMBO_BEFORE = new java.util.HashMap<>();
	private static final int SWEEP_EVERY = 100;

	private static MinecraftServer server;
	private static boolean initialized;
	private static boolean ticking;
	private static boolean started;
	private static int sweepIn;
	private static int tickCount;
	private static Path configRoot;
	private static Path worldServerConfigRoot;
	private static final ThreadLocal<Entity> PENDING_ENTITY = new ThreadLocal<>();

	private BossEngine() {
	}

	// ---- bootstrap ----

	public static synchronized void initialize() {
		if (initialized) return;
		initialized = true;
		bootstrapBuiltins();
		Advancements.ensureDefaults();
	}

	private static void bootstrapBuiltins() {
		tryInvokeRegister("com.goodday360.justanotherbosses.bosses.bespoke.BossesBespoke");
		tryInvokeRegister("com.goodday360.justanotherbosses.bosses.profiles.BossesProfiles");
	}

	private static void tryInvokeRegister(String className) {
		try {
			Class<?> type = Class.forName(className);
			Method register = type.getMethod("register");
			register.invoke(null);
			JustAnotherBossesMod.LOGGER.info("Registered boss package {}", className);
		} catch (ClassNotFoundException e) {
			JustAnotherBossesMod.LOGGER.info("Boss package {} is not present yet", className);
		} catch (Throwable t) {
			Throwable cause = t.getCause() != null ? t.getCause() : t;
			JustAnotherBossesMod.LOGGER.error("Boss package {} failed to register", className, cause);
		}
	}

	// ---- server lifecycle ----

	public static void ensureServer(MinecraftServer s) {
		if (s == null) return;
		synchronized (LOCK) {
			if (server == s) return;
			server = s;
			started = false;
			sweepIn = 0;
			tickCount = 0;
		}
		initialize();
		ConfigManager.setRoots(s);
		ConfigManager.loadAll(s);
		writeDataPack(s.getWorldPath(LevelResource.DATAPACK_DIR).resolve(ConfigManager.MOD_ID));
	}

	/** Writes the advancement data pack into a dedicated world's datapacks folder. */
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
			Advancements.ensureDefaults();
			Advancements.writeDataPack(gameDir.resolve(levelName).resolve("datapacks").resolve(ConfigManager.MOD_ID));
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Initial data pack write failed", t);
		}
	}

	private static void writeDataPack(Path packRoot) {
		try {
			Advancements.ensureDefaults();
			Advancements.writeDataPack(packRoot);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Data pack write failed", t);
		}
	}

	public static void onReload() {
		if (server == null) return;
		writeDataPack(server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(ConfigManager.MOD_ID));
		ConfigManager.reloadAll(server);
	}

	public static void onServerTick() {
		MinecraftServer s = server;
		if (s == null) return;
		if (ticking) return;
		tickCount++;
		if (tickCount % 20 == 0) ConfigManager.reloadIfChanged();

		List<Map.Entry<BossKey, Tracked>> active;
		boolean first;
		boolean sweep;
		synchronized (LOCK) {
			if (ticking) return;
			ticking = true;
			first = !started;
			started = true;
			sweepIn--;
			sweep = sweepIn <= 0;
			if (sweep) sweepIn = SWEEP_EVERY;
			active = new ArrayList<>(BOSSES.entrySet());
			LEFT_WHILE_TICKING.clear();
		}
		List<Map.Entry<BossKey, Tracked>> cleanup = new ArrayList<>();
		try {
			try {
				if (first) {
					Phases.sweepBars(s);
					Fx.sweep(s);
				} else if (sweep) {
					Fx.sweepNearPlayers(s);
				}
				BossHooks.dispatchTick(s);
				Phases.tickPending(s);
				Gate.tick(s);
				Compendium.tick(s);
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Server tick systems failed", t);
			}

			for (Map.Entry<BossKey, Tracked> entry : active) {
				BossKey key = entry.getKey();
				Tracked tracked = entry.getValue();
				Entity found = findEntity(s, key);
				if (!(found instanceof LivingEntity living) || !living.isAlive() || living.isRemoved()
						|| !(living.level() instanceof ServerLevel level)
						|| !BossUtil.dimensionId(level).equals(key.dimension())) {
					removeTracked(key, cleanup);
					continue;
				}
				if (Undead.entityIsUndead(living)) {
					Undead.ward(living);
					if (living.getRemainingFireTicks() > 0) living.clearFire();
				}
				BossContext cx = new BossContext(s, level, living);
				try {
					tracked.brain.tick(cx);
				} catch (Throwable t) {
					JustAnotherBossesMod.LOGGER.error("Boss tick failed for {} {}",
						key.dimension(), key.id(), t);
				}
			}
		} finally {
			List<BossKey> left;
			synchronized (LOCK) {
				left = new ArrayList<>(LEFT_WHILE_TICKING);
				LEFT_WHILE_TICKING.clear();
				for (BossKey key : left) removeTracked(key, cleanup);
				ticking = false;
			}
			for (Map.Entry<BossKey, Tracked> entry : cleanup) {
				cleanupTracked(entry.getKey(), entry.getValue());
			}
		}
	}

	private static void removeTracked(BossKey key, List<Map.Entry<BossKey, Tracked>> cleanup) {
		synchronized (LOCK) {
			Tracked removed = BOSSES.remove(key);
			if (removed != null) cleanup.add(Map.entry(key, removed));
		}
	}

	public static void onServerStopping() {
		MinecraftServer s = server;
		if (s == null) return;
		try {
			BossHooks.dispatchStopping(s);
			Phases.flushPending(s);
			List<Map.Entry<BossKey, Tracked>> all;
			synchronized (LOCK) {
				all = new ArrayList<>(BOSSES.entrySet());
				BOSSES.clear();
				LEFT_WHILE_TICKING.clear();
			}
			for (Map.Entry<BossKey, Tracked> entry : all) cleanupTracked(entry.getKey(), entry.getValue());
			Fx.discardAll(s);
			Fx.clearLiveFx();
			Fx.sweep(s);
			Phases.sweepBars(s);
			Compendium.forgetAll();
			Phases.clearAllState();
			HealthTracker.clearAll();
			SoulsPower.clear();
			Gate.clear();
			Advancements.forgetAll();
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("Server stopping cleanup failed", t);
		}
	}

	public static void onServerStopped() {
		synchronized (LOCK) {
			BOSSES.clear();
			LEFT_WHILE_TICKING.clear();
			server = null;
			started = false;
			sweepIn = 0;
			tickCount = 0;
			ticking = false;
		}
		COMBO_BEFORE.clear();
		NATURAL_SPAWNS.clear();
		Fx.forgetExtraDimensions();
		PlayerPersistentData.clear();
		ConfigManager.unloadAll();
	}

	private static void cleanupTracked(BossKey key, Tracked tracked) {
		MinecraftServer s = server;
		try {
			BossContext cx = tracked.context(s);
			if (tracked.brain != null) tracked.brain.cleanUp(cx);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("Boss cleanUp failed for {} {}", key.dimension(), key.id(), t);
		}
		if (s != null) {
			Phases.removeBar(s, key.id());
			Phases.forget(key.id());
			HealthTracker.clear(key.id());
			Phases.clearSize(tracked.entity);
			COMBO_BEFORE.remove(comboKey(tracked.entity));
		}
	}

	private static Entity findEntity(MinecraftServer s, BossKey key) {
		ServerLevel level = BossUtil.levelByDimension(s, key.dimension());
		if (level == null) return null;
		return level.getEntity(key.id());
	}

	// ---- entity and player hooks ----

	public static void setPendingEntity(Entity entity) {
		PENDING_ENTITY.set(entity);
	}

	public static void clearPendingEntity() {
		PENDING_ENTITY.remove();
	}

	public static boolean onEntityJoin(ServerLevel level, Entity entity, boolean loadedFromDisk) {
		if (level == null || entity == null) return true;
		initialize();
		if (Fx.isFxTag(entity)) {
			if (loadedFromDisk && BossUtil.kind(entity).endsWith("_display")) return false;
			if (!loadedFromDisk) Fx.noteLiveFx(entity);
			return true;
		}
		if (!BossHooks.dispatchJoin(level, entity, loadedFromDisk)) return false;
		if (entity instanceof ItemEntity item) {
			BossHooks.dispatchItemJoin(level, item);
		}
		if (entity instanceof LivingEntity living) {
			tryTrack(level, living);
		}
		return true;
	}

	public static void onMobSpawned(ServerLevel level, Entity entity) {
		if (!(entity instanceof Mob mob)) return;
		boolean natural = Boolean.TRUE.equals(NATURAL_SPAWNS.remove(mob));
		BossHooks.dispatchMobSpawned(level, mob, natural);
		// A spawn hook may mark the mob as a boss (e.g. a natural evoker); track it now, as
		// the join hook already ran before this event.
		tryTrack(level, mob);
	}

	private static void tryTrack(ServerLevel level, LivingEntity living) {
		if (level == null || living == null || Fx.isFxTag(living)) return;
		BossKey key = new BossKey(BossUtil.dimensionId(level), living.getId());
		synchronized (LOCK) {
			if (BOSSES.containsKey(key)) return;
		}
		String kind = BossUtil.kind(living);
		BossBrain brain;
		try {
			brain = BossRegistry.create(kind, living);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("Boss factory failed for {}", kind, t);
			return;
		}
		if (brain == null) return;
		synchronized (LOCK) {
			BOSSES.putIfAbsent(key, new Tracked(brain, living, key.dimension()));
		}
	}

	public static void markNaturalSpawn(Entity entity) {
		if (entity != null) NATURAL_SPAWNS.put(entity, Boolean.TRUE);
	}

	public static void onEntityLeave(Entity entity, Entity.RemovalReason reason) {
		if (entity == null) return;
		Fx.forgetFx(entity);
		if (!(entity.level() instanceof ServerLevel level)) return;
		BossKey key = new BossKey(BossUtil.dimensionId(level), entity.getId());
		Tracked removed = null;
		synchronized (LOCK) {
			if (ticking) {
				if (BOSSES.containsKey(key)) LEFT_WHILE_TICKING.add(key);
				return;
			}
			removed = BOSSES.remove(key);
		}
		if (removed != null) cleanupTracked(key, removed);
	}

	public static void onPlayerLogin(ServerPlayer player) {
		if (player != null) SoulsPower.refresh(player);
	}

	// ---- damage and combat hooks ----

	private static long comboKey(LivingEntity entity) {
		return ((long) entity.level().dimension().hashCode() << 32) ^ (entity.getId() & 0xffffffffL);
	}

	public static void markDamageBefore(LivingEntity entity) {
		if (entity == null) return;
		COMBO_BEFORE.putIfAbsent(comboKey(entity), entity.getHealth());
	}

	public static boolean onLivingIncomingDamage(LivingEntity entity, DamageSource source, float amount) {
		if (entity == null) return true;
		String kind = BossUtil.kind(entity);
		String type = BossUtil.damageTypeId(source);
		if ("minecraft:warden".equals(kind) && "minecraft:in_wall".equals(type)) return false;
		if ("minecraft:on_fire".equals(type) && Undead.isUndead(kind) && HealthTracker.isBoss(entity.getId())) {
			return false;
		}
		if ("minecraft:zombie".equals(kind) && "minecraft:in_wall".equals(type)
				&& HealthTracker.isBoss(entity.getId())) {
			return false;
		}
		if (HealthTracker.shrugsOff(entity.getId(), type)) return false;
		Tracked tracked = findTracked(entity);
		if (tracked != null && server != null) {
			try {
				if (tracked.brain.shields(tracked.context(server))) return false;
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss shields hook failed", t);
			}
		}
		return true;
	}

	public static float onLivingDamagePre(LivingEntity entity, DamageSource source, float amount) {
		if (entity == null) return amount;
		markDamageBefore(entity);
		Tracked tracked = findTracked(entity);
		if (tracked != null && server != null) {
			try {
				if (tracked.brain.shields(tracked.context(server))) return 0.0f;
			} catch (Throwable ignored) {
			}
		}
		float damage = amount;
		Entity causing = source != null ? source.getEntity() : null;
		if (causing != null) {
			if (Minis.isMini(causing.getId())) {
				damage *= Minis.DAMAGE_SHARE;
			} else {
				if (causing instanceof ServerPlayer player) SoulsPower.ensure(player);
				float power = SoulsPower.power(causing.getId());
				if (power > 0.0f) damage *= 1.0f + power;
			}
		}
		String type = BossUtil.damageTypeId(source);
		Float scaled = HealthTracker.scaledDamage(entity.getId(), type, damage);
		if (scaled != null) damage = scaled;
		return damage;
	}

	public static void onLivingDamagePost(LivingEntity entity, DamageSource source) {
		if (entity == null) return;
		long key = comboKey(entity);
		Float beforeObj = COMBO_BEFORE.remove(key);
		float before = beforeObj != null ? beforeObj : entity.getMaxHealth();
		float healthDamage = Math.max(0.0f, before - entity.getHealth());
		if (healthDamage <= 0.0f) return;
		Tracked tracked = findTracked(entity);
		if (tracked != null && server != null) {
			try {
				tracked.brain.onDamagePost(tracked.context(server), source, healthDamage);
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss onDamagePost failed", t);
			}
		}
		Entity causing = source != null ? source.getEntity() : null;
		if (causing instanceof ServerPlayer player && HealthTracker.isBoss(entity.getId())) {
			Advancements.BossAdvancement entry = Advancements.byKey(BossUtil.shortKind(entity));
			if (entry != null) Advancements.hurt(entry.key, player.getId());
		}
	}

	public static boolean onLivingDeath(LivingEntity entity, DamageSource source) {
		if (entity == null) return true;
		Tracked tracked = findTracked(entity);
		if (tracked != null && server != null) {
			try {
				if (tracked.brain.holdsDeath(tracked.context(server), source)) return false;
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss holdsDeath failed", t);
			}
		}
		Phases.onDeath(entity.getId(), BossUtil.damageTypeId(source));
		return true;
	}

	public static boolean onLivingDrops(LivingEntity entity, DamageSource source) {
		if (entity == null) return true;
		if (Phases.noLoot(entity.getId()) || Fx.isHelper(entity)) return false;
		return true;
	}

	public static int onLivingExperienceDrop(LivingEntity entity, int original) {
		if (entity == null) return original;
		if (Phases.noLoot(entity.getId()) || Fx.isHelper(entity)) return 0;
		if ("minecraft:warden".equals(BossUtil.kind(entity))) return 150;
		return original;
	}

	public static boolean onLivingKnockback(LivingEntity entity, DamageSource source) {
		if (entity == null) return true;
		if (HealthTracker.shrugsOff(entity.getId(), BossUtil.damageTypeId(source))) return false;
		Tracked tracked = findTracked(entity);
		if (tracked != null && server != null) {
			try {
				if (tracked.brain.shields(tracked.context(server))) return false;
			} catch (Throwable ignored) {
			}
		}
		return true;
	}

	public static void onLivingHeal(LivingEntity entity, float amount) {
		if (entity == null || amount <= 0.0f) return;
		Tracked tracked = findTracked(entity);
		if (tracked != null && server != null) {
			try {
				tracked.brain.onHeal(tracked.context(server), amount);
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss onHeal failed", t);
			}
		}
	}

	public static boolean onAttackEntity(Player player, Entity target) {
		if (!BossHooks.dispatchAttack(player, target)) return false;
		if (player instanceof ServerPlayer sp) SoulsPower.ensure(sp);
		return true;
	}

	public static boolean onEntityTravel(Entity entity, ServerLevel destination) {
		if (entity instanceof ServerPlayer player && destination != null) {
			return Gate.checkTravel(player, BossUtil.dimensionId(destination));
		}
		return true;
	}

	public static void onEntityPlace(ServerLevel level, Player placer, BlockPos pos, BlockState state, BlockState against) {
		BossHooks.dispatchPlace(level, placer, pos, state, against);
	}

	public static boolean onMenuClicked(ServerPlayer player, int containerId, int slot, int button, int mode) {
		return Compendium.clicked(player, containerId, slot, button, mode);
	}

	public static void onMenuClosed(Player player, int containerId) {
		if (player instanceof ServerPlayer sp) Compendium.closed(sp, containerId);
	}

	public static void savePlayerPersisted(ServerPlayer player, net.minecraft.world.level.storage.ValueOutput out) {
		PlayerPersistentData.save(player, out);
	}

	public static void loadPlayerPersisted(ServerPlayer player, net.minecraft.world.level.storage.ValueInput in) {
		PlayerPersistentData.load(player, in);
	}

	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		Compendium.register(dispatcher);
	}

	// ---- lookup and small state helpers ----

	private static Tracked findTracked(LivingEntity entity) {
		if (entity == null || !(entity.level() instanceof ServerLevel level)) return null;
		BossKey key = new BossKey(BossUtil.dimensionId(level), entity.getId());
		synchronized (LOCK) {
			return BOSSES.get(key);
		}
	}

	public static int trackedCount() {
		synchronized (LOCK) {
			return BOSSES.size();
		}
	}

	/** Mini Warden / mini helper damage registry (shared with boss packages). */
	public static final class Minis {
		public static final float DAMAGE_SHARE = 0.25f;
		private static final java.util.Set<Integer> MINIS = java.util.concurrent.ConcurrentHashMap.newKeySet();

		private Minis() {
		}

		public static void note(int entityId) {
			MINIS.add(entityId);
		}

		public static void forget(int entityId) {
			MINIS.remove(entityId);
		}

		public static boolean isMini(int entityId) {
			return MINIS.contains(entityId);
		}

		public static void clear() {
			MINIS.clear();
		}
	}

	public static void noteMini(int entityId) {
		Minis.note(entityId);
	}

	public static boolean isMini(int entityId) {
		return Minis.isMini(entityId);
	}

	public static void forgetMini(int entityId) {
		Minis.forget(entityId);
	}
}
