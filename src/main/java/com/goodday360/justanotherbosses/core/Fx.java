package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Helper entity tracking and sweeping. Every helper the mod summons is tagged {@link #FX_TAG}
 * so it can be removed before the world's last save, refused on load when it was a display, and
 * swept from the loaded world if a crash or chunk unload saved it anyway.
 */
public final class Fx {
	public static final String FX_TAG = "just_another_bosses.fx";
	private static final double SWEEP_RANGE = 96.0;
	private static final Set<Integer> HELPERS = ConcurrentHashMap.newKeySet();
	private static final Set<Integer> LIVE_FX = ConcurrentHashMap.newKeySet();
	private static final Set<String> EXTRA_DIMENSIONS = ConcurrentHashMap.newKeySet();

	private Fx() {
	}

	/** Summons an entity of {@code kind} at {@code at}, without helper tagging. */
	public static Entity summon(ServerLevel level, String kind, Vec3 at, CompoundTag nbt) {
		if (level == null) return null;
		try {
			Identifier id = BossUtil.id(kind);
			if (id == null) return null;
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
			if (type == null) return null;
			Entity entity = type.create(level, EntitySpawnReason.COMMAND);
			if (entity == null) return null;
			entity.snapTo(at.x, at.y, at.z, 0.0f, 0.0f);
			if (nbt != null && !nbt.isEmpty()) mergeEntityNbt(level.getServer(), entity, nbt);
			if (!level.addFreshEntity(entity)) return null;
			return entity;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Summon {} failed", kind, t);
			return null;
		}
	}

	/** Summons a tracked helper entity tagged {@link #FX_TAG}. */
	public static Entity summonHelper(ServerLevel level, String kind, Vec3 at, CompoundTag nbt) {
		if (level == null) return null;
		try {
			Identifier id = BossUtil.id(kind);
			if (id == null) return null;
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
			if (type == null) return null;
			Entity entity = type.create(level, EntitySpawnReason.COMMAND);
			if (entity == null) return null;
			entity.snapTo(at.x, at.y, at.z, 0.0f, 0.0f);
			entity.addTag(FX_TAG);
			if (nbt != null && !nbt.isEmpty()) mergeEntityNbt(level.getServer(), entity, nbt);
			HELPERS.add(entity.getId());
			LIVE_FX.add(entity.getId());
			if (!level.addFreshEntity(entity)) {
				HELPERS.remove(entity.getId());
				LIVE_FX.remove(entity.getId());
				return null;
			}
			String dim = BossUtil.dimensionId(level);
			if (!dim.equals("minecraft:overworld") && !dim.equals("minecraft:the_nether")
					&& !dim.equals("minecraft:the_end")) {
				EXTRA_DIMENSIONS.add(dim);
			}
			return entity;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Summon helper {} failed", kind, t);
			return null;
		}
	}

	public static Entity summonHelper(ServerLevel level, String kind, Vec3 at) {
		return summonHelper(level, kind, at, null);
	}

	public static boolean isHelper(int entityId) {
		return HELPERS.contains(entityId);
	}

	public static boolean isHelper(Entity entity) {
		return entity != null && HELPERS.contains(entity.getId());
	}

	public static boolean isFx(Entity entity) {
		if (entity == null) return false;
		return HELPERS.contains(entity.getId()) || entity.entityTags().contains(FX_TAG);
	}

	public static boolean isFxTag(Entity entity) {
		return entity != null && entity.entityTags().contains(FX_TAG);
	}

	/** Marks a newly-spawned FX entity as live so sweeps leave it alone while its fight runs. */
	public static void noteLiveFx(Entity entity) {
		if (entity != null) LIVE_FX.add(entity.getId());
	}

	public static boolean isLiveFx(Entity entity) {
		return entity != null && LIVE_FX.contains(entity.getId());
	}

	public static void forgetFx(Entity entity) {
		if (entity != null) {
			LIVE_FX.remove(entity.getId());
			HELPERS.remove(entity.getId());
		}
	}

	public static void clearLiveFx() {
		LIVE_FX.clear();
		HELPERS.clear();
	}

	public static void discardHelper(ServerLevel level, Entity entity) {
		if (entity == null) return;
		HELPERS.remove(entity.getId());
		LIVE_FX.remove(entity.getId());
		try {
			entity.discard();
		} catch (Throwable ignored) {
		}
	}

	public static void discardHelper(MinecraftServer server, int entityId) {
		HELPERS.remove(entityId);
		LIVE_FX.remove(entityId);
		Entity entity = findEntity(server, entityId);
		if (entity != null) {
			try {
				entity.discard();
			} catch (Throwable ignored) {
			}
		}
	}

	public static void discardAll(MinecraftServer server) {
		for (Integer id : List.copyOf(HELPERS)) {
			HELPERS.remove(id);
			LIVE_FX.remove(id);
			Entity entity = findEntity(server, id);
			if (entity != null) {
				try {
					entity.discard();
				} catch (Throwable ignored) {
				}
			}
		}
	}

	public static void sweep(MinecraftServer server) {
		if (server == null) return;
		for (ServerLevel level : server.getAllLevels()) {
			if (!sweepDimension(level)) continue;
			for (Entity entity : level.getAllEntities()) {
				discardIfUnused(entity);
			}
		}
	}

	private static final int SWEEP_BUDGET = 256;
	private static final java.util.concurrent.atomic.AtomicInteger SWEEP_CURSOR =
		new java.util.concurrent.atomic.AtomicInteger();

	public static void sweepNearPlayers(MinecraftServer server) {
		if (server == null) return;
		for (ServerLevel level : server.getAllLevels()) {
			if (!sweepDimension(level)) continue;
			java.util.List<Entity> entities = new java.util.ArrayList<>();
			java.util.Set<Integer> seen = new java.util.HashSet<>();
			for (ServerPlayer player : level.players()) {
				Vec3 at = player.position();
				AABB box = new AABB(at.x - SWEEP_RANGE, at.y - SWEEP_RANGE, at.z - SWEEP_RANGE,
					at.x + SWEEP_RANGE, at.y + SWEEP_RANGE, at.z + SWEEP_RANGE);
				try {
					for (Entity entity : level.getEntities((Entity) null, box, e -> true)) {
						if (seen.add(entity.getId())) entities.add(entity);
					}
				} catch (Throwable ignored) {
				}
			}
			int len = entities.size();
			if (len == 0) continue;
			int count = Math.min(len, SWEEP_BUDGET);
			int start = Math.floorMod(SWEEP_CURSOR.getAndAdd(count), len);
			for (int i = 0; i < count; i++) discardIfUnused(entities.get((start + i) % len));
		}
	}

	private static boolean sweepDimension(ServerLevel level) {
		String dim = BossUtil.dimensionId(level);
		return dim.equals("minecraft:overworld") || dim.equals("minecraft:the_nether")
			|| dim.equals("minecraft:the_end") || EXTRA_DIMENSIONS.contains(dim);
	}

	private static void discardIfUnused(Entity entity) {
		if (entity == null || HELPERS.contains(entity.getId()) || LIVE_FX.contains(entity.getId())) return;
		if (entity.entityTags().contains(FX_TAG)) {
			try {
				entity.discard();
			} catch (Throwable ignored) {
			}
		}
	}

	private static Entity findEntity(MinecraftServer server, int id) {
		if (server == null) return null;
		for (ServerLevel level : server.getAllLevels()) {
			Entity e = level.getEntity(id);
			if (e != null) return e;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getId() == id) return player;
		}
		return null;
	}

	public static void forgetExtraDimensions() {
		EXTRA_DIMENSIONS.clear();
		HELPERS.clear();
		LIVE_FX.clear();
	}

	public static CompoundTag marker() {
		CompoundTag tag = new CompoundTag();
		tag.put("Tags", tags(FX_TAG));
		return tag;
	}

	public static CompoundTag persistent() {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("PersistenceRequired", true);
		return tag;
	}

	public static CompoundTag helperMob() {
		CompoundTag tag = new CompoundTag();
		tag.putBoolean("PersistenceRequired", true);
		tag.put("Tags", tags(FX_TAG));
		return tag;
	}

	public static CompoundTag blockDisplay(String block, int glow, int teleportTicks) {
		CompoundTag tag = new CompoundTag();
		CompoundTag state = new CompoundTag();
		state.putString("Name", block);
		tag.put("block_state", state);
		CompoundTag transform = new CompoundTag();
		transform.put("left_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
		transform.put("right_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
		transform.put("translation", floats(-0.5f, 0.0f, -0.5f));
		transform.put("scale", floats(1.0f, 1.0f, 1.0f));
		tag.put("transformation", transform);
		tag.putInt("teleport_duration", teleportTicks);
		tag.put("brightness", brightness());
		tag.putBoolean("Glowing", true);
		tag.putInt("glow_color_override", glow);
		tag.put("Tags", tags(FX_TAG));
		return tag;
	}

	public static CompoundTag itemDisplay(String item, float scale, int glow, int teleportTicks) {
		CompoundTag tag = new CompoundTag();
		CompoundTag stack = new CompoundTag();
		stack.putString("id", item);
		stack.putInt("count", 1);
		tag.put("item", stack);
		CompoundTag transform = new CompoundTag();
		transform.put("scale", floats(scale, scale, scale));
		transform.put("translation", floats(0.0f, 0.0f, 0.0f));
		transform.put("left_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
		transform.put("right_rotation", floats(0.0f, 0.0f, 0.0f, 1.0f));
		tag.put("transformation", transform);
		tag.putInt("teleport_duration", teleportTicks);
		tag.put("brightness", brightness());
		tag.putBoolean("Glowing", true);
		tag.putInt("glow_color_override", glow);
		tag.putFloat("view_range", 2.0f);
		tag.put("Tags", tags(FX_TAG));
		return tag;
	}

	private static CompoundTag brightness() {
		CompoundTag b = new CompoundTag();
		b.putInt("sky", 15);
		b.putInt("block", 15);
		return b;
	}

	private static ListTag tags(String tag) {
		ListTag list = new ListTag();
		list.add(StringTag.valueOf(tag));
		return list;
	}

	private static ListTag floats(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(net.minecraft.nbt.FloatTag.valueOf(v));
		return list;
	}

	public static CompoundTag entityNbt(MinecraftServer server, Entity entity) {
		if (server == null || entity == null) return new CompoundTag();
		try {
			TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, server.registryAccess());
			entity.saveWithoutId(out);
			return out.buildResult();
		} catch (Throwable t) {
			return new CompoundTag();
		}
	}

	public static void mergeEntityNbt(MinecraftServer server, Entity entity, CompoundTag patch) {
		if (server == null || entity == null || patch == null || patch.isEmpty()) return;
		try {
			CompoundTag full = entityNbt(server, entity);
			mergeTag(full, patch);
			net.minecraft.world.level.storage.ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), full);
			entity.load(input);
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("merge_nbt failed", t);
		}
	}

	public static void mergeTag(CompoundTag target, CompoundTag patch) {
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
}
