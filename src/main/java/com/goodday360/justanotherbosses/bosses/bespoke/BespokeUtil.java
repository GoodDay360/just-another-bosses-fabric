package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.core.BossUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared combat, telegraph, scaling and cleanup helpers for the bespoke bosses. */
final class BespokeUtil {
	static final String MARKER_PREFIX = "just_another_bosses.";
	static final String HELPER_TAG = "just_another_bosses.helper";
	static final String FX_TAG = "just_another_bosses.fx";

	static void tagHelper(Entity e) {
		e.addTag(HELPER_TAG);
		e.addTag(FX_TAG);
	}

	private BespokeUtil() {
	}

	record Cadence(int chained) {
		static Cadence fresh() {
			return new Cadence(0);
		}

		CadenceState next(java.util.Random rng, BespokeConfig cfg, double rate) {
			int maxChain = cfg.i("boss", "max_chain", 2);
			double chainChance = cfg.d("boss", "chain_chance", 0.35);
			if (chained < maxChain && rng.nextDouble() < chainChance) {
				int chainMax = (int) Math.round(cfg.d("boss", "chain_max_seconds", 1.0) * 20);
				return new CadenceState(chained + 1, (int) Math.round(rng.nextDouble() * chainMax) + 5);
			}
			double lo = cfg.d("boss", "min_cooldown_seconds", 1.5) * 20;
			double hi = cfg.d("boss", "max_cooldown_seconds", 6.0) * 20;
			double min = Math.min(lo, hi);
			double max = Math.max(lo, hi);
			double p = (rng.nextDouble() + rng.nextDouble()) / 2.0;
			return new CadenceState(0, Math.max(20, (int) Math.round((min + (max - min) * p) / Math.max(0.01, rate))));
		}
	}

	record CadenceState(int chained, int ticks) {
	}

	/** Rust {@code common::health::boss_hide}: roster hide on top of the body's base armor. */
	static double[] bossHide(String name, double armor, double toughness) {
		if ("wither".equals(name) || "warden".equals(name)) return new double[] {armor, toughness};
		armor += armor < 8.0 ? 7.0 : 4.0;
		toughness += toughness < 4.0 ? 3.0 : 2.0;
		return new double[] {Math.min(30.0, armor), Math.min(20.0, toughness)};
	}

	static double healthScaleTotal(BespokeConfig cfg, double defaultScale, boolean exemptFromRosterBoost, boolean undead, double vanillaMax, int players, double reach) {
		double scale = cfg.d("boss", "health_scale", defaultScale);
		double extra = cfg.d("boss", "extra_player_health_scale", 0.125);
		int maxPlayers = cfg.i("boss", "max_scaled_players", 6);
		int counted = maxPlayers > 0 ? Math.min(players, maxPlayers) : players;
		double factor = 1.0 + extra * Math.max(0, counted - 1);
		double fight = scale * factor;
		if (!exemptFromRosterBoost) {
			fight *= 1.35;
			double floor = 700.0 * factor / Math.max(1.0, vanillaMax);
			if (fight < floor) fight = floor;
			if (undead) fight *= 1.25;
		}
		return fight * vanillaMax;
	}

	static int aliveFighters(BossContext cx, double reach) {
		return cx.fighters(reach).size();
	}

	/** Players in survival/adventure plus the boss's current mob target, never allies. */
	static List<LivingEntity> victims(BossContext cx, double reach, boolean includeTarget) {
		List<LivingEntity> out = new ArrayList<>();
		for (ServerPlayer p : cx.fighters(reach)) out.add(p);
		if (includeTarget) {
			LivingEntity t = cx.target();
			if (t != null && t != cx.entity() && t.isAlive() && !isAlly(cx.entity(), t)
					&& t.distanceToSqr(cx.position()) <= reach * reach && !(t instanceof Player)) {
				out.add(t);
			}
		}
		return out;
	}

	static boolean isAlly(LivingEntity boss, LivingEntity other) {
		if (other == boss) return true;
		if (other.entityTags().contains(HELPER_TAG)) return true;
		if (other.getType() == boss.getType()) return true;
		return false;
	}

	static boolean canBeTargeted(LivingEntity e) {
		return e.isAlive() && !e.isSpectator() && !e.isRemoved()
				&& !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
	}

	static LivingEntity nearestTarget(BossContext cx, double reach) {
		List<ServerPlayer> ps = cx.fighters(reach);
		if (!ps.isEmpty()) return ps.get(0);
		LivingEntity t = cx.target();
		if (t != null && canBeTargeted(t) && !isAlly(cx.entity(), t)) return t;
		return null;
	}

	static void sound(ServerLevel level, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, x, y, z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	static void sound(ServerLevel level, Entity at, SoundEvent sound, float volume, float pitch) {
		sound(level, at.getX(), at.getY(), at.getZ(), sound, volume, pitch);
	}

	static void sound(ServerLevel level, double x, double y, double z, net.minecraft.core.Holder<SoundEvent> sound, float volume, float pitch) {
		level.playSound(null, x, y, z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	static void sound(ServerLevel level, Entity at, net.minecraft.core.Holder<SoundEvent> sound, float volume, float pitch) {
		sound(level, at.getX(), at.getY(), at.getZ(), sound, volume, pitch);
	}

	static void particles(ServerLevel level, ParticleOptions p, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
		level.sendParticles(p, x, y, z, count, dx, dy, dz, speed);
	}

	static DustParticleOptions dust(int rgb, float scale) {
		return new DustParticleOptions(rgb, scale);
	}

	static void ring(ServerLevel level, Vec3 c, double radius, int points, int rgb, boolean locked) {
		ParticleOptions dust = dust(locked ? 0xff7a1a : rgb, locked ? 1.8f : 1.4f);
		ParticleOptions flame = locked ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME;
		for (int i = 0; i < points; i++) {
			double a = i * Math.PI * 2 / points;
			double x = c.x + Math.cos(a) * radius;
			double z = c.z + Math.sin(a) * radius;
			level.sendParticles(dust, x, c.y + 0.12, z, 1, 0, 0, 0, 0);
			if (i % 2 == 0) level.sendParticles(flame, x, c.y + 0.15, z, 1, 0, 0, 0, 0);
		}
	}

	static void band(ServerLevel level, Vec3 c, double inner, double outer, int points, int rgb, boolean locked) {
		ring(level, c, outer, points, rgb, locked);
		if (inner > 0.2) ring(level, c, inner, Math.max(8, points / 2), rgb, locked);
	}

	static void disc(ServerLevel level, Vec3 c, double radius, int rgb, boolean locked) {
		ring(level, c, radius, 32, rgb, locked);
		ring(level, c, radius * 0.55, 16, rgb, locked);
	}

	static void strip(ServerLevel level, Vec3 from, Vec3 dirFlat, double length, double halfWidth, int rgb, boolean locked) {
		ParticleOptions dust = dust(locked ? 0xff7a1a : rgb, 1.5f);
		ParticleOptions flame = locked ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME;
		Vec3 perp = new Vec3(-dirFlat.z, 0, dirFlat.x).normalize();
		for (double d = 0; d <= length; d += 0.75) {
			Vec3 p = from.add(dirFlat.x * d, 0, dirFlat.z * d);
			for (double s = -halfWidth; s <= halfWidth + 0.01; s += halfWidth <= 0.01 ? 1 : halfWidth) {
				Vec3 q = p.add(perp.x * s, 0.12, perp.z * s);
				level.sendParticles(dust, q.x, q.y, q.z, 1, 0, 0, 0, 0);
			}
			if (((int) (d / 0.75)) % 2 == 0) {
				Vec3 q = p.add(perp.x * halfWidth, 0.15, perp.z * halfWidth);
				level.sendParticles(flame, q.x, q.y, q.z, 1, 0, 0, 0, 0);
			}
		}
	}

	static void arc(ServerLevel level, Vec3 c, double dirX, double dirZ, double radius, double halfAngle, int rgb, boolean locked) {
		ParticleOptions dust = dust(locked ? 0xff7a1a : rgb, 1.5f);
		double base = Math.atan2(dirZ, dirX);
		int pts = 26;
		for (int i = 0; i <= pts; i++) {
			double a = base - halfAngle + (2 * halfAngle) * i / pts;
			for (double r : new double[] {radius * 0.55, radius}) {
				double x = c.x + Math.cos(a) * r;
				double z = c.z + Math.sin(a) * r;
				level.sendParticles(dust, x, c.y + 0.12, z, 1, 0, 0, 0, 0);
			}
		}
	}

	static void cone(ServerLevel level, Vec3 apex, double dirX, double dirZ, double range, double halfAngle, int rgb, boolean locked) {
		ParticleOptions dust = dust(locked ? 0xff7a1a : rgb, 1.5f);
		double base = Math.atan2(dirZ, dirX);
		for (double r = 1.0; r <= range; r += 1.5) {
			double span = Math.sin(halfAngle) * r;
			for (int i = 0; i <= 10; i++) {
				double a = base - halfAngle + 2 * halfAngle * i / 10.0;
				double x = apex.x + Math.cos(a) * r;
				double z = apex.z + Math.sin(a) * r;
				level.sendParticles(dust, x, apex.y + 0.1, z, 1, 0, 0, 0, 0);
			}
		}
	}

	static Vec3 groundBelow(ServerLevel level, Vec3 from, double up, double down) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (double y = from.y + up; y >= from.y - down; y -= 0.5) {
			pos.set((int) Math.floor(from.x), (int) Math.floor(y), (int) Math.floor(from.z));
			var state = level.getBlockState(pos);
			if (!state.isAir() && state.isSolid()) {
				return new Vec3(from.x, y + 0.5, from.z);
			}
		}
		return from;
	}

	static boolean hasLineOfSight(LivingEntity from, Entity to) {
		return from.hasLineOfSight(to);
	}

	/** Ray-marches blocks; returns the first hit distance or max if clear. */
	static double clearDistance(ServerLevel level, Vec3 from, Vec3 dir, double max) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (double d = 1.0; d <= max; d += 0.5) {
			Vec3 p = from.add(dir.x * d, 0, dir.z * d);
			pos.set((int) Math.floor(p.x), (int) Math.floor(from.y + 0.5), (int) Math.floor(p.z));
			var state = level.getBlockState(pos);
			if (!state.isAir() && state.isSolid()) return d;
		}
		return max;
	}

	/** Physical hit. Returns true if it killed. */
	static boolean physical(BossContext cx, LivingEntity target, float amount, Vec3 sourcePos, double push, double lift, boolean blockable) {
		return hit(cx, target, amount, false, sourcePos, push, lift, blockable);
	}

	/** Soul hit: bypasses armor, never blocked unless blockableSoul is true. */
	static boolean soul(BossContext cx, LivingEntity target, float amount, Vec3 sourcePos, double push, double lift, boolean blockableSoul) {
		return hit(cx, target, amount, true, sourcePos, push, lift, blockableSoul);
	}

	private static boolean hit(BossContext cx, LivingEntity target, float amount, boolean isSoul, Vec3 sourcePos, double push, double lift, boolean blockable) {
		if (target == null || target == cx.entity() || !target.isAlive() || isAlly(cx.entity(), target)) return false;
		if (target instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
		ServerLevel level = cx.level();
		boolean blocked = false;
		if (blockable && target instanceof Player p && p.isBlocking() && p.getUseItem().is(Items.SHIELD)) {
			Vec3 toSource = sourcePos.subtract(p.position()).multiply(1, 0, 1);
			if (toSource.lengthSqr() < 0.001) toSource = p.getLookAngle();
			Vec3 look = p.getLookAngle();
			boolean overhead = sourcePos.y - p.getY() > 2.5;
			if (overhead || look.x * toSource.x + look.z * toSource.z > 0.15 * Math.max(0.01, look.horizontalDistance() * toSource.length())) {
				blocked = true;
				p.getUseItem().hurtAndBreak((int) Math.max(1, amount * 0.6), p,
						p.getMainHandItem() == p.getUseItem() ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
				sound(level, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, 1.0f, 1.0f);
			}
		}
		boolean dead = false;
		if (!blocked) {
			boolean wasAlive = target.isAlive();
			var src = isSoul ? level.damageSources().indirectMagic(cx.entity(), cx.entity())
					: level.damageSources().mobAttack(cx.entity());
			target.setInvulnerableTime(0);
			target.hurtServer(level, src, amount);
			dead = wasAlive && !target.isAlive();
		}
		if (push > 0 || lift > 0) {
			double scale = blocked ? 0.25 : 1.0;
			Vec3 delta = target.position().subtract(sourcePos).multiply(1, 0, 1);
			if (delta.lengthSqr() < 0.01) delta = new Vec3(0, 0, 1);
			delta = delta.normalize().scale(push * scale);
			target.setDeltaMovement(target.getDeltaMovement().add(delta.x, lift * scale, delta.z));
		}
		return dead;
	}

	static void effect(LivingEntity target, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int ticks, int amp) {
		if (target != null && target.isAlive()) target.addEffect(new MobEffectInstance(effect, Math.max(1, ticks), amp, false, true, true));
	}

	static void setMaxHealth(LivingEntity entity, double max) {
		var attr = entity.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
		if (attr != null) attr.setBaseValue(Math.max(1.0, max));
	}

	static void setAttr(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
		var attr = entity.getAttribute(attribute);
		if (attr != null) attr.setBaseValue(value);
	}

	static double attr(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double def) {
		var attr = entity.getAttribute(attribute);
		return attr == null ? def : attr.getValue();
	}

	static void setScale(LivingEntity entity, double scale) {
		setAttr(entity, net.minecraft.world.entity.ai.attributes.Attributes.SCALE, scale);
	}

	static ItemStack named(Item item, String name, boolean glint) {
		ItemStack stack = new ItemStack(item);
		if (name != null && !name.isEmpty()) {
			stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
				net.minecraft.network.chat.Component.literal(name));
		}
		if (glint) stack.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		return stack;
	}

	static ItemStack agedArmor(net.minecraft.world.item.Item item, java.util.Random rng, boolean heavy) {
		ItemStack stack = new ItemStack(item);
		int max = stack.getMaxDamage();
		int damage = (int) Math.round(max * (1.0 - (0.05 + rng.nextDouble() * 0.10)));
		stack.setDamageValue(Math.min(max - 1, Math.max(0, damage)));
		return stack;
	}

	static void equip(LivingEntity entity, EquipmentSlot slot, ItemStack stack) {
		entity.setItemSlot(slot, stack);
	}

	/** Summons a tagged helper mob at a position. */
	@SuppressWarnings("unchecked")
	static Mob summonMob(ServerLevel level, EntityType<? extends Mob> type, Vec3 pos, Set<UUID> helpers) {
		Mob mob = (Mob) type.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (mob == null) return null;
		tagHelper(mob);
		mob.setPos(pos.x, pos.y, pos.z);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		if (helpers != null) helpers.add(mob.getUUID());
		return mob;
	}

	static Entity summonEntity(ServerLevel level, EntityType<?> type, Vec3 pos, Set<UUID> helpers) {
		Entity e = type.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (e == null) return null;
		tagHelper(e);
		e.setPos(pos.x, pos.y, pos.z);
		level.addFreshEntity(e);
		if (helpers != null) helpers.add(e.getUUID());
		return e;
	}

	static void removeHelpers(BossContext cx, Set<UUID> helpers) {
		ServerLevel level = cx.level();
		AABB box = new AABB(cx.position().add(-96, -64, -96), cx.position().add(96, 64, 96));
		for (Entity e : level.getEntities((Entity) null, box, en -> en.entityTags().contains(HELPER_TAG))) {
			e.discard();
		}
		helpers.clear();
	}

	static void removeTaggedHelpers(ServerLevel level, String ownerTag) {
		// Fallback world sweep when the boss is already gone.
		for (ServerPlayer p : level.players()) {
			AABB box = p.getBoundingBox().inflate(128);
			for (Entity e : level.getEntities((Entity) null, box, en -> en.entityTags().contains(ownerTag))) e.discard();
		}
	}

	static ServerPlayer playerByUuid(ServerLevel level, UUID uuid) {
		for (ServerPlayer p : level.players()) if (p.getUUID().equals(uuid)) return p;
		return null;
	}

	static void name(net.minecraft.world.entity.LivingEntity entity, String name) {
		if (entity == null || name == null || name.isEmpty()) return;
		entity.setCustomName(Component.literal(name));
		entity.setCustomNameVisible(true);
	}

	static void chat(BossContext cx, double reach, String text) {
		BossUtil.say(cx.level(), cx.position(), "", text, "white", reach);
	}

	static void chatColored(BossContext cx, double reach, String text, String color) {
		BossUtil.say(cx.level(), cx.position(), "", text, color, reach);
	}

	static void chatNear(ServerLevel level, double x, double y, double z, double reach, String text) {
		BossUtil.say(level, new Vec3(x, y, z), "", text, "white", reach);
	}

	static void actionBar(BossContext cx, double reach, String text) {
		for (ServerPlayer p : cx.fighters(reach)) p.sendOverlayMessage(Component.literal(text));
	}

	/** Boss bar helper. */
	static final class Bar {
		private final ServerBossEvent event;
		private boolean visible;

		Bar(String name, BossEvent.BossBarColor color) {
			this.event = new ServerBossEvent(UUID.randomUUID(), Component.literal(name), color, BossEvent.BossBarOverlay.PROGRESS);
			this.event.setVisible(false);
		}

		void show(BossContext cx, double health, double max, String name, BossEvent.BossBarColor color, boolean visible) {
			event.setName(Component.literal(name));
			event.setColor(color);
			event.setProgress((float) Math.max(0.0, Math.min(1.0, max > 0 ? health / max : 0)));
			if (event.isVisible() != visible) event.setVisible(visible);
			if (!visible) return;
			Set<ServerPlayer> in = new HashSet<>();
			for (ServerPlayer p : cx.level().players()) {
				if (p.position().distanceToSqr(cx.position()) <= 64.0 * 64.0) in.add(p);
			}
			for (ServerPlayer p : in) if (!event.getPlayers().contains(p)) event.addPlayer(p);
			for (ServerPlayer p : new ArrayList<>(event.getPlayers())) {
				if (!in.contains(p)) event.removePlayer(p);
			}
		}

		void hide(BossContext cx) {
			show(cx, 0, 1, "", BossEvent.BossBarColor.WHITE, false);
		}

		void removeAll() {
			event.removeAllPlayers();
			event.setVisible(false);
		}
	}

	static BossEvent.BossBarColor color(String name, BossEvent.BossBarColor def) {
		return switch (name == null ? "" : name.toLowerCase()) {
			case "red" -> BossEvent.BossBarColor.RED;
			case "blue" -> BossEvent.BossBarColor.BLUE;
			case "green" -> BossEvent.BossBarColor.GREEN;
			case "yellow" -> BossEvent.BossBarColor.YELLOW;
			case "purple" -> BossEvent.BossBarColor.PURPLE;
			case "pink" -> BossEvent.BossBarColor.PINK;
			case "white" -> BossEvent.BossBarColor.WHITE;
			default -> def;
		};
	}
}
