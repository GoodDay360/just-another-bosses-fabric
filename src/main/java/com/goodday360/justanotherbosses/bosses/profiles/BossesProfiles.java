package com.goodday360.justanotherbosses.bosses.profiles;

import com.goodday360.justanotherbosses.api.BossRegistry;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossHooks;
import com.goodday360.justanotherbosses.core.ConfigManager;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Entry point for the profile-driven bosses package. Invoked reflectively by the core engine.
 * Public hooks are also exposed for any engine (see PORT_PROFILES.md).
 */
public final class BossesProfiles {
	/** Kinds whose proper brains live in bosses/bespoke; profiles stay only for altar/rite data. */
	private static final Map<String, String> DELEGATED_TO_BESPOKE = Map.of(
			"minecraft:evoker", "just_another_bosses.evoker",
			"minecraft:elder_guardian", "just_another_bosses.elder_guardian",
			"minecraft:ravager", "just_another_bosses.ravager",
			"minecraft:pillager", "just_another_bosses.pillager");

	private static final Map<String, BossProfile> BY_KIND = new LinkedHashMap<>();
	private static final Map<String, BossProfile> BY_NAME = new LinkedHashMap<>();
	private static List<BossProfile> profiles = List.of();
	private static int activeProfiles;
	private static boolean registered;

	private BossesProfiles() {
	}

	public static void register() {
		if (registered) return;
		registered = true;
		List<BossProfile> all = new ArrayList<>();
		all.addAll(MobProfiles.all());
		all.addAll(NeutralAndPassiveProfiles.all());
		all.addAll(VariantProfiles.all());
		profiles = Collections.unmodifiableList(all);
		for (BossProfile profile : profiles) {
			BY_KIND.put(profile.kind, profile);
			BY_NAME.put(profile.name, profile);
			if (isDelegatedToBespoke(profile.kind)) continue;
			activeProfiles++;
			BossRegistry.register(profile.kind, entity -> matches(profile, entity), entity -> new MobProfileBoss(profile, entity));
			try {
				ConfigManager.registerDefault(profile.name, profile.defaultConfigText());
			} catch (Throwable ignored) {
			}
		}
		// Wire the core's optional hooks so natural promotion, rites and ritual ticks work out of the box.
		// Natural promotion runs on mob_spawned with its real natural flag; the engine re-checks
		// BossRegistry afterwards, so the newly marked mob is tracked on the same tick.
		try {
			BossHooks.onMobSpawned((level, mob, natural) -> onMobSpawned(level, mob, natural));
			BossHooks.onItemJoin((level, item) -> onItemJoin(level, item));
			BossHooks.onPlace((level, placer, pos, state, against) -> onBlockPlaced(level, pos, state));
			BossHooks.onServerTick(BossesProfiles::onServerTick);
			BossHooks.onServerStopping(server -> onServerStopping());
		} catch (Throwable ignored) {
		}
	}

	static boolean isDelegatedToBespoke(String kind) {
		return DELEGATED_TO_BESPOKE.containsKey(kind);
	}

	/** Tag the bespoke brain of {@code kind} expects (its rule is otherwise broad, e.g. elder_guardian). */
	static String bespokeTag(String kind) {
		return DELEGATED_TO_BESPOKE.get(kind);
	}

	public static int activeProfileCount() {
		return activeProfiles;
	}

	public static java.util.Set<String> delegatedKinds() {
		return DELEGATED_TO_BESPOKE.keySet();
	}

	public static List<BossProfile> allProfiles() {
		return profiles;
	}

	public static BossProfile profileForKind(String kind) {
		return BY_KIND.get(kind);
	}

	public static BossProfile profileForName(String name) {
		return BY_NAME.get(name);
	}

	public static String kindOf(Entity entity) {
		Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		return key == null ? "minecraft:unknown" : key.toString();
	}

	private static boolean matches(BossProfile profile, LivingEntity entity) {
		if (!profile.kind.equals(kindOf(entity))) return false;
		if (isMarked(entity, profile)) return true;
		return false;
	}

	public static boolean isMarked(Entity entity, BossProfile profile) {
		for (String tag : entity.entityTags()) {
			if (tag.equals(profile.marker) || tag.startsWith("just_another_bosses.phase_")) return true;
		}
		return false;
	}

	// ---- public engine hooks ----

	/** Natural promotion hook: a world-spawned mob may become its profile boss. */
	public static boolean onMobSpawned(ServerLevel level, Mob mob, boolean natural) {
		return tryPromoteNatural(mob, natural);
	}

	public static boolean tryPromoteNatural(LivingEntity entity, boolean natural) {
		String kind = kindOf(entity);
		if (isDelegatedToBespoke(kind)) return false;
		BossProfile profile = BY_KIND.get(kind);
		if (profile == null || entity.entityTags().contains(profile.marker)) return false;
		Values v = ProfileConfig.get(profile.name, entity.level() instanceof ServerLevel sl ? sl : null);
		double chance = v.ranged("spawn.chance", profile.spawnChance, 0.0, 1.0);
		if (chance <= 0.0) return false;
		if (v.flag("spawn.natural_only", profile.naturalOnly) && !natural) return false;
		java.util.Random rng = new java.util.Random(entity.getUUID().getMostSignificantBits() ^ entity.getUUID().getLeastSignificantBits());
		if (rng.nextDouble() >= chance) return false;
		entity.addTag(profile.marker);
		entity.addTag("just_another_bosses.phase_1");
		if (entity instanceof Mob mob) mob.setPersistenceRequired();
		return true;
	}

	/** Offering dropped near an altar centre. */
	public static void onItemJoin(ServerLevel level, ItemEntity item) {
		Rites.onItem(level, item);
	}

	/** A block was placed: a keystone placed in the middle last wakes its altar. */
	public static void onBlockPlaced(ServerLevel level, BlockPos pos, BlockState state) {
		Rites.onPlace(level, pos, state);
	}

	/** Server tick hook: advances pending rites and summons their bosses. */
	public static void onServerTick(MinecraftServer server) {
		Rites.tick(server);
	}

	/** Server stopping hook: clears pending rites. */
	public static void onServerStopping() {
		Rites.forget();
	}
}
