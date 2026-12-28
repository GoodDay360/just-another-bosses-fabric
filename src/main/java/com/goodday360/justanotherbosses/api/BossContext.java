package com.goodday360.justanotherbosses.api;

import com.goodday360.justanotherbosses.core.BossConfig;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.ConfigManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Per-tick view of the game handed to a {@link BossBrain}. */
public final class BossContext {
	private final MinecraftServer server;
	private final ServerLevel level;
	private final LivingEntity entity;

	public BossContext(MinecraftServer server, ServerLevel level, LivingEntity entity) {
		this.server = server;
		this.level = level;
		this.entity = entity;
	}

	public MinecraftServer server() {
		return server;
	}

	public ServerLevel level() {
		return level;
	}

	public LivingEntity entity() {
		return entity;
	}

	public String kind() {
		return BossUtil.kind(entity);
	}

	public Vec3 position() {
		return entity.position();
	}

	public Vec3 eyePosition() {
		return entity.getEyePosition();
	}

	public LivingEntity target() {
		return entity instanceof net.minecraft.world.entity.Mob mob ? mob.getTarget() : null;
	}

	public boolean isAlive(Entity other) {
		return other instanceof LivingEntity living ? living.isAlive() : other != null && other.isAlive();
	}

	public float health() {
		return entity.getHealth();
	}

	public float maxHealth() {
		return entity.getMaxHealth();
	}

	public float healthFraction() {
		float max = entity.getMaxHealth();
		return max <= 0.0f ? 1.0f : Math.max(0.0f, Math.min(1.0f, entity.getHealth() / max));
	}

	/** Survival/adventure players within reach, alive, nearest first. */
	public List<ServerPlayer> fighters(double reach) {
		List<ServerPlayer> out = new ArrayList<>();
		Vec3 from = position();
		double reachSq = reach * reach;
		for (ServerPlayer player : level.players()) {
			if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
			if (player.distanceToSqr(from) <= reachSq) out.add(player);
		}
		out.sort(Comparator.comparingDouble(p -> p.distanceToSqr(from)));
		return out;
	}

	/** The active config values for boss config {@code name}. */
	public BossConfig config(String name) {
		return ConfigManager.current(name);
	}

	/** The config values for this entity's own config name (kind path). */
	public BossConfig config() {
		return ConfigManager.current(BossUtil.shortKind(entity));
	}

	/** Ground point under {@code at} (see {@link BossUtil#groundBelow}). */
	public Vec3 groundBelow(Vec3 at, double up, double down) {
		return BossUtil.groundBelow(level, at, up, down);
	}
}
