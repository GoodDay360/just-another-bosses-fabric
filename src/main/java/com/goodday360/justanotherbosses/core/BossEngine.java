package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.api.BossRegistry;
import com.goodday360.justanotherbosses.bosses.bespoke.BespokePaths;
import com.mojang.brigadier.CommandDispatcher;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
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
 * compendium menus. Mirrors the Rust hooks in {@code rust/src/lib.rs}.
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

	private record Before(float health, int tick) {
	}

	private static final Object LOCK = new Object();
	private static final Map<BossKey, Tracked> BOSSES = new LinkedHashMap<>();
	private static final List<BossKey> LEFT_WHILE_TICKING = new ArrayList<>();
	private static final Map<Entity, Boolean> NATURAL_SPAWNS =
		Collections.synchronizedMap(new WeakHashMap<>());
	private static final Map<Long, Before> COMBO_BEFORE = new HashMap<>();
	private static final int SWEEP_EVERY = 100;
	private static final int BEFORE_TTL = 200;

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
		configRoot = s.getServerDirectory().resolve("config");
		worldServerConfigRoot = s.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
		BespokePaths.set(configRoot, worldServerConfigRoot);
		ConfigManager.loadAll(s);
		cleanupLegacyDataPack(s.getWorldPath(LevelResource.DATAPACK_DIR).resolve(ConfigManager.MOD_ID));
	}

	/** Removes stale runtime-generated datapacks; advancements ship as mod resources. */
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
			cleanupLegacyDataPack(gameDir.resolve(levelName).resolve("datapacks").resolve(ConfigManager.MOD_ID));
			Path saves = gameDir.resolve("saves");
			if (Files.isDirectory(saves)) {
				try (var stream = Files.list(saves)) {
					for (Path save : (Iterable<Path>) stream::iterator) {
						cleanupLegacyDataPack(save.resolve("datapacks").resolve(ConfigManager.MOD_ID));
					}
				}
			}
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Legacy data pack cleanup failed", t);
		}
	}

	private static void cleanupLegacyDataPack(Path packRoot) {
		if (packRoot == null || !Files.exists(packRoot)) return;
		try (var stream = Files.walk(packRoot)) {
			stream.sorted(java.util.Comparator.reverseOrder()).forEach(path -> {
				try {
					Files.deleteIfExists(path);
				} catch (java.io.IOException ignored) {
				}
			});
		} catch (java.io.IOException ignored) {
		}
	}

	public static void onReload() {
		if (server == null) return;
		cleanupLegacyDataPack(server.getWorldPath(LevelResource.DATAPACK_DIR).resolve(ConfigManager.MOD_ID));
		ConfigManager.reloadAll(server);
		com.goodday360.justanotherbosses.bosses.profiles.ProfileConfigBridge.invalidate();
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
			Cine.reset(active.size() + Cine.stageLen() / 16);
			try {
				if (first) {
					Phases.sweepBars(s);
					Fx.sweep(s);
				} else if (sweep) {
					Fx.sweepNearPlayers(s);
				}
				if (tickCount % 100 == 0) sweepBefore();
				BossHooks.dispatchTick(s);
				Gate.tick(s);
				Compendium.tick(s);
				Phases.tickPending(s);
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
				Vigil.hold(level, living);
				if (Undead.entityIsUndead(living)) {
					Undead.ward(living);
					if (living.getRemainingFireTicks() > 0) living.clearFire();
				}
				BossContext cx = new BossContext(s, level, living);
				try {
					tracked.brain.tick(cx);
					// Rust's common::souls::Souls state is carried only by the Wither; other
					// brains never render drain streams.
					if ("minecraft:wither".equals(BossUtil.kind(living))) SoulFx.tick(cx);
				} catch (Throwable t) {
					JustAnotherBossesMod.LOGGER.error("Boss tick failed for {} {}",
						key.dimension() + " " + key.id(), t);
				}
			}
			try {
				Cine.tick(s);
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Cinematic stage tick failed", t);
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

	private static void sweepBefore() {
		int cutoff = tickCount - BEFORE_TTL;
		COMBO_BEFORE.entrySet().removeIf(e -> e.getValue().tick() < cutoff);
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
			SoulFx.clear();
			Kills.clear();
			Strikes.clear();
			Cine.clear(s);
			Vigil.clear(s);
			Minis.clear();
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
		SoulFx.clear();
		Kills.clear();
		Strikes.clear();
		Cine.clear(null);
		Vigil.clear(null);
		Minis.clear();
		Fx.forgetExtraDimensions();
		Phases.clearAllState();
		HealthTracker.clearAll();
		SoulsPower.clear();
		Gate.clear();
		Compendium.forgetAll();
		Advancements.forgetAll();
		PlayerPersistentData.clear();
		PENDING_ENTITY.remove();
		ConfigManager.unloadAll();
		com.goodday360.justanotherbosses.bosses.profiles.ProfileConfigBridge.invalidate();
		BespokePaths.clear();
	}

	private static void cleanupTracked(BossKey key, Tracked tracked) {
		MinecraftServer s = server;
		try {
			BossContext cx = tracked.context(s);
			if (tracked.brain != null) tracked.brain.cleanUp(cx);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.error("Boss cleanUp failed for {} {}", key.dimension() + " " + key.id(), t);
		}
		Vigil.release(tracked.id, s == null ? null : BossUtil.levelByDimension(s, key.dimension()));
		Vigil.forget(tracked.id);
		SoulFx.forget(tracked.id);
		Kills.forget(tracked.id);
		Minis.forget(tracked.id);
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
		if (entity instanceof ServerPlayer player) {
			Advancements.migrate(player);
			SoulsPower.refresh(player);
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
		if (level == null || living == null || living.isRemoved() || Fx.isFxTag(living)) return;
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
		// Every tracked boss counts as a boss for health/fair-death/advancement hooks; scaling
		// brains overwrite this with their real scale on tick.
		HealthTracker.update(living.getId(), 1.0f);
		synchronized (LOCK) {
			BOSSES.putIfAbsent(key, new Tracked(brain, living, key.dimension()));
		}
	}

	public static void markNaturalSpawn(Entity entity) {
		if (entity != null) NATURAL_SPAWNS.put(entity, Boolean.TRUE);
	}

	public static void onEntityLeave(Entity entity, Entity.RemovalReason reason) {
		if (entity == null) return;
		// Client-side entity removal shares class statics in an integrated server: never let
		// a client removal clear server-side boss/helper bookkeeping by reused numeric id.
		if (!(entity.level() instanceof ServerLevel level)) return;
		Fx.forgetFx(entity);
		Minis.forget(entity.getId());
		Strikes.forget(entity.getId());
		if (entity instanceof ServerPlayer player) {
			SoulsPower.forget(player.getId());
			Gate.forgetPlayer(player.getId());
			Compendium.forgetPlayer(player.getUUID());
		}
		NATURAL_SPAWNS.remove(entity);
		COMBO_BEFORE.remove(comboKey(entity));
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
		if (player != null) {
			Advancements.migrate(player);
			SoulsPower.refresh(player);
		}
	}

	public static void onPlayerLogout(ServerPlayer player) {
		if (player == null) return;
		SoulsPower.forget(player.getId());
		Gate.forgetPlayer(player.getId());
		Compendium.forgetPlayer(player.getUUID());
		Advancements.forgetPlayer(player.getId());
		PlayerPersistentData.forget(player.getUUID());
	}

	// ---- damage and combat hooks ----

	private static long comboKey(Entity entity) {
		if (entity == null) return 0L;
		return ((long) entity.level().dimension().hashCode() << 32) ^ (entity.getId() & 0xffffffffL);
	}

	public static void markDamageBefore(LivingEntity entity) {
		if (entity == null) return;
		COMBO_BEFORE.put(comboKey(entity), new Before(entity.getHealth(), tickCount));
	}

	public static boolean onLivingIncomingDamage(LivingEntity entity, DamageSource source, float amount) {
		if (entity == null) return true;
		if (!(entity.level() instanceof ServerLevel)) return true;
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
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		Tracked tracked = findTracked(entity);
		if (!hard && tracked != null && server != null) {
			try {
				BossContext cx = tracked.context(server);
				if (!tracked.brain.acceptsDamage(cx, source)) {
					COMBO_BEFORE.remove(comboKey(entity));
					return false;
				}
				if (tracked.brain.shields(cx)) {
					COMBO_BEFORE.remove(comboKey(entity));
					return false;
				}
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss shields hook failed", t);
			}
		}
		return true;
	}

	/** common/tuning.rs: every non-reference boss's blows deal 35% more before armor. */
	public static float tuneBossDamage(LivingEntity victim, DamageSource source, float amount) {
		if (victim == null || source == null) return amount;
		Entity causing = source.getEntity();
		if (causing == null || causing == victim) return amount;
		if (!HealthTracker.isBoss(causing.getId())) return amount;
		String bossKind = BossUtil.kind(causing);
		if ("minecraft:wither".equals(bossKind) || "minecraft:warden".equals(bossKind)) return amount;
		return amount * 1.35f;
	}

	public static float onLivingDamagePre(LivingEntity entity, DamageSource source, float amount) {
		if (entity == null) return amount;
		if (!(entity.level() instanceof ServerLevel)) return amount;
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		Tracked tracked = findTracked(entity);
		if (!hard && tracked != null && server != null) {
			try {
				BossContext cx = tracked.context(server);
				if (!tracked.brain.acceptsDamage(cx, source) || tracked.brain.shields(cx)) {
					COMBO_BEFORE.remove(comboKey(entity));
					return 0.0f;
				}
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
		Float scaled = HealthTracker.scaledDamage(entity.getId(), type, damage);
		if (scaled != null) damage = scaled;
		if (!hard && tracked != null && server != null) {
			try {
				damage = tracked.brain.adjustDamage(tracked.context(server), source, damage);
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss adjustDamage hook failed", t);
			}
		}
		return damage;
	}

	public static void onLivingDamagePost(LivingEntity entity, DamageSource source) {
		if (entity == null) return;
		if (!(entity.level() instanceof ServerLevel)) return;
		long key = comboKey(entity);
		Before beforeObj = COMBO_BEFORE.remove(key);
		float before = beforeObj != null ? beforeObj.health() : entity.getHealth();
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
		if (causing instanceof ServerPlayer player && player.getId() != 0 && HealthTracker.isBoss(entity.getId())) {
			Advancements.BossAdvancement entry = Advancements.byKey(advancementKey(entity));
			if (entry != null) Advancements.hurt(entry.key, player.getId());
		}
		if (causing != null && healthDamage > 0.0f && HealthTracker.isBoss(causing.getId())) {
			SoulFx.onHit(causing.getId(), entity.getId());
		}
	}

	public static boolean onLivingDeath(LivingEntity entity, DamageSource source) {
		if (entity == null) return true;
		if (!(entity.level() instanceof ServerLevel)) return true;
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		Tracked tracked = findTracked(entity);
		if (!hard && tracked != null && server != null) {
			try {
				if (tracked.brain.holdsDeath(tracked.context(server), source)) {
					// A held death is a phase transition: keep the body alive so its own tick can
					// run the rise (health 0 would be swept by the tracker as a dead entity).
					if (entity.getHealth() <= 0.0f) entity.setHealth(1.0f);
					return false;
				}
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss holdsDeath failed", t);
			}
		}
		Phases.onDeath(entity.getId(), type);
		if (tracked != null && server != null) {
			try {
				BossContext cx = tracked.context(server);
				boolean finalPhase = tracked.brain.isFinalPhase(cx);
				if (!finalPhase && !hard) {
					// A false-end body's drops and experience are cancelled (Rust's NO_LOOT).
					Phases.markNoLoot(entity.getId());
				}
				tracked.brain.onDeath(cx, source);
				boolean fair = Phases.takeFair(entity.getId());
				Advancements.BossAdvancement entry = Advancements.byKey(advancementKey(entity));
				if (!finalPhase) {
					// A false-end phase: its fair death was spent by the brain's next-phase
					// schedule; nothing is granted for it. A hard kill (FINAL) still forgets
					// who hurt it, like every Rust brain's unfair-death branch.
					if (hard && entry != null) Advancements.forget(entry.key);
				} else if (fair) {
					grantAdvancement(cx, tracked, entity);
				} else if (entry != null) {
					Advancements.forget(entry.key);
				}
			} catch (Throwable t) {
				JustAnotherBossesMod.LOGGER.error("Boss death hook failed", t);
			}
		}
		// A boss's killing blow on a player (e.g. the Wither's kill-heal).
		Entity causing = source != null ? source.getEntity() : null;
		if (causing != null && entity instanceof ServerPlayer && HealthTracker.isBoss(causing.getId())) {
			Kills.note(causing.getId());
		}
		return true;
	}

	private static void grantAdvancement(BossContext cx, Tracked tracked, LivingEntity entity) {
		Advancements.BossAdvancement entry = Advancements.byKey(advancementKey(entity));
		if (entry == null) return;
		double reach = advancementReach(cx, tracked, entity);
		List<ServerPlayer> earned = Advancements.grant(cx.server(), entity, reach, entry);
		if (!earned.isEmpty()) {
			SoulsPower.granted(earned);
			SoulsPower.announce(earned, entry);
		}
	}

	/** The Rust REACH constant for bosses whose Java brain still uses the default reach. */
	private static double advancementReach(BossContext cx, Tracked tracked, LivingEntity entity) {
		double reach = tracked.brain.advancementReach(cx);
		return switch (BossUtil.kind(entity)) {
			case "minecraft:pillager", "minecraft:ravager" -> 44.0;
			case "minecraft:villager", "minecraft:zombie_villager" -> 28.0;
			case "minecraft:ender_dragon" -> 100.0;
			default -> reach;
		};
	}

	/** Maps a boss entity kind to its Rust advancement key (skeleton bonewright, villager zombie_villager). */
	public static String advancementKey(Entity entity) {
		String kind = BossUtil.shortKind(entity);
		if ("villager".equals(kind) || "zombie_villager".equals(kind)) return "zombie_villager";
		if ("skeleton".equals(kind)) return "bonewright";
		return kind;
	}

	public static boolean onLivingDrops(LivingEntity entity, DamageSource source) {
		if (entity == null) return true;
		if (!(entity.level() instanceof ServerLevel)) return true;
		if (Phases.noLoot(entity.getId()) || Fx.isHelper(entity)) return false;
		return true;
	}

	public static int onLivingExperienceDrop(LivingEntity entity, int original) {
		if (entity == null) return original;
		if (!(entity.level() instanceof ServerLevel)) return original;
		if (Phases.noLoot(entity.getId()) || Fx.isHelper(entity)) return 0;
		if ("minecraft:warden".equals(BossUtil.kind(entity))) return 150;
		return original;
	}

	/** Snapshot of nearby dropped items before a Warden's loot rolls (null for other kinds). */
	public static java.util.Set<Integer> snapshotDrops(LivingEntity entity) {
		if (entity == null || !(entity.level() instanceof ServerLevel level)) return null;
		if (!"minecraft:warden".equals(BossUtil.kind(entity))) return null;
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		var box = entity.getBoundingBox().inflate(8.0, 4.0, 8.0);
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) ids.add(item.getId());
		return ids;
	}

	/** Rust's Warden spoils: each freshly dropped stack has a 25% chance of one more. */
	public static void boostWardenDrops(LivingEntity entity, java.util.Set<Integer> existing) {
		if (entity == null || !(entity.level() instanceof ServerLevel level)) return;
		if (!"minecraft:warden".equals(BossUtil.kind(entity))) return;
		if (Phases.noLoot(entity.getId()) || Fx.isHelper(entity)) return;
		Rng rng = new Rng((entity.getId() & 0xffffffffL) ^ 0x9e3779b97f4a7c15L);
		var box = entity.getBoundingBox().inflate(8.0, 4.0, 8.0);
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
			if (existing.contains(item.getId())) continue;
			if (rng.unit() < 0.25) {
				net.minecraft.world.item.ItemStack stack = item.getItem();
				stack.grow(1);
				item.setItem(stack);
			}
		}
	}

	public static boolean onLivingKnockback(LivingEntity entity, DamageSource source) {
		if (entity == null) return true;
		if (!(entity.level() instanceof ServerLevel)) return true;
		String type = BossUtil.damageTypeId(source);
		if (HealthTracker.shrugsOff(entity.getId(), type)) return false;
		if ("minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type)) return true;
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
		if (!(entity.level() instanceof ServerLevel)) return;
		if (HealthTracker.isBoss(entity.getId())) SoulFx.onHeal(entity.getId(), amount);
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
		if (!(player instanceof ServerPlayer sp)) return true;
		if (target != null && Strikes.onAttack(target.getId())) return false;
		if (!BossHooks.dispatchAttack(player, target)) return false;
		SoulsPower.ensure(sp);
		return true;
	}

	public static boolean onEntityTravel(Entity entity, ServerLevel destination) {
		if (entity instanceof ServerPlayer player && destination != null) {
			return Gate.checkTravel(player, BossUtil.dimensionId(destination));
		}
		return true;
	}

	public static void onEntityPlace(ServerLevel level, Player placer, BlockPos pos, BlockState state, BlockState against) {
		if (placer == null) return;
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

	/** Current server instance for core stage/cleanup helpers. */
	static MinecraftServer currentServer() {
		return server;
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
