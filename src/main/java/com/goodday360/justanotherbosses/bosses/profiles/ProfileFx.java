package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.List;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Small vanilla-only toolkit: bounded particle telegraphs, sounds, damage and target helpers. */
final class ProfileFx {
	private ProfileFx() {
	}

	static DustParticleOptions dust(int rgb) {
		return new DustParticleOptions(rgb & 0xFFFFFF, 1.15f);
	}

	static void circle(ServerLevel level, Vec3 center, double radius, int rgb) {
		if (radius <= 0.05) return;
		int points = (int) Math.max(8, Math.min(56, Math.round(radius * 7.0)));
		ParticleOptions p = dust(rgb);
		for (int i = 0; i < points; i++) {
			double a = Math.PI * 2.0 * i / points;
			level.sendParticles(p, center.x + Math.cos(a) * radius, center.y + 0.12, center.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
		}
	}

	static void disc(ServerLevel level, Vec3 center, double radius, int rgb) {
		circle(level, center, radius, rgb);
		if (radius > 1.5) circle(level, center, radius * 0.5, rgb);
	}

	static void lane(ServerLevel level, Vec3 from, Vec3 to, double halfWidth, int rgb) {
		Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
		double len = d.length();
		if (len < 0.1) return;
		Vec3 n = new Vec3(-d.z / len, 0, d.x / len).scale(halfWidth);
		ParticleOptions p = dust(rgb);
		int steps = (int) Math.max(2, Math.min(64, Math.ceil(len / 1.2)));
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / steps;
			Vec3 c = new Vec3(from.x + d.x * t, from.y + 0.14, from.z + d.z * t);
			for (int s = -1; s <= 1; s++) {
				level.sendParticles(p, c.x + n.x * s, c.y, c.z + n.z * s, 1, 0, 0, 0, 0);
			}
		}
	}

	static void cone(ServerLevel level, Vec3 from, double angle, double range, double angleDeg, int rgb) {
		double half = Math.toRadians(Math.min(360, Math.max(5, angleDeg))) * 0.5;
		ParticleOptions p = dust(rgb);
		int arc = (int) Math.max(8, Math.min(48, Math.round(angleDeg / 5.0)));
		for (int i = 0; i <= arc; i++) {
			double a = angle - half + 2 * half * i / arc;
			double x = from.x + Math.cos(a) * range;
			double z = from.z + Math.sin(a) * range;
			level.sendParticles(p, x, from.y + 0.14, z, 1, 0, 0, 0, 0);
		}
		for (int side = -1; side <= 1; side += 2) {
			double a = angle + half * side;
			int steps = (int) Math.max(2, Math.min(24, range / 1.2));
			for (int i = 1; i <= steps; i++) {
				double r = range * i / steps;
				level.sendParticles(p, from.x + Math.cos(a) * r, from.y + 0.14, from.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
			}
		}
	}

	static void ringBand(ServerLevel level, Vec3 center, double inner, double outer, int rgb) {
		circle(level, center, outer, rgb);
		if (inner > 0.2) circle(level, center, inner, rgb);
	}

	static void sound(Level level, double x, double y, double z, String id, float volume, float pitch) {
		SoundEvent event = BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(id)).orElse(null);
		if (event != null) {
			level.playSound(null, x, y, z, event, SoundSource.HOSTILE, volume, pitch);
		}
	}

	static SoundSource source() {
		return SoundSource.HOSTILE;
	}

	static double dist2D(Vec3 a, Vec3 b) {
		double dx = a.x - b.x;
		double dz = a.z - b.z;
		return Math.sqrt(dx * dx + dz * dz);
	}

	static Vec3 flatDir(Vec3 from, Vec3 to) {
		Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
		double len = d.length();
		return len < 1.0e-4 ? new Vec3(1, 0, 0) : d.scale(1.0 / len);
	}

	static List<LivingEntity> victims(BossContext cx, Vec3 center, double radius) {
		List<LivingEntity> out = new ArrayList<>();
		Vec3 bossPos = cx.position();
		double r2 = radius * radius;
		for (ServerPlayer player : cx.level().players()) {
			if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
			if (player.position().distanceToSqr(center) <= r2) out.add(player);
		}
		LivingEntity target = cx.target();
		if (target != null && target.isAlive() && !(target instanceof Player) && target.position().distanceToSqr(center) <= r2
				&& !target.getType().equals(cx.entity().getType())) {
			out.add(target);
		}
		return out;
	}

	static boolean shieldBlocks(LivingEntity victim, Vec3 sourcePos) {
		if (!(victim instanceof Player)) return false;
		if (!victim.isBlocking()) return false;
		ItemStack use = victim.getUseItem();
		if (!use.is(Items.SHIELD)) return false;
		Vec3 look = victim.getViewVector(1.0f);
		Vec3 to = sourcePos.subtract(victim.getEyePosition());
		if (to.lengthSqr() < 1.0e-6) return false;
		to = to.normalize();
		return look.dot(to) > 0.05;
	}

	static boolean hit(BossContext cx, LivingEntity victim, float amount, boolean soul, boolean blockable) {
		if (!victim.isAlive() || amount <= 0) return false;
		if (blockable && shieldBlocks(victim, cx.position())) {
			sound(cx.level(), victim.getX(), victim.getY(), victim.getZ(), "minecraft:item.shield.block", 1.0f, 1.0f);
			return false;
		}
		var source = soul ? cx.level().damageSources().indirectMagic(cx.entity(), cx.entity())
				: cx.level().damageSources().mobAttack(cx.entity());
		return victim.hurtServer(cx.level(), source, amount);
	}

	static void push(LivingEntity victim, Vec3 from, double power, double lift) {
		Vec3 d = new Vec3(victim.getX() - from.x, 0, victim.getZ() - from.z);
		double len = d.length();
		if (len < 1.0e-4) return;
		Vec3 n = d.scale(1.0 / len);
		victim.push(n.x * power, lift, n.z * power);
	}

	static void applyEffect(LivingEntity victim, String id, int ticks, int amp) {
		if (id == null || ticks <= 0) return;
		Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(id)).orElse(null);
		if (holder == null) return;
		victim.addEffect(new MobEffectInstance(holder, ticks, Math.max(0, amp), false, true));
	}

	static boolean clearLine(ServerLevel level, Vec3 from, Vec3 to, Entity ctx) {
		if (from.distanceToSqr(to) < 0.01) return true;
		BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, ctx));
		return hit.getType() == HitResult.Type.MISS;
	}

	static void dropDenyItem(ServerLevel level, Vec3 at, String itemId) {
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
		if (item == null || item == Items.AIR) return;
		ItemEntity drop = new ItemEntity(level, at.x, at.y + 0.2, at.z, new ItemStack(item));
		drop.setPickUpDelay(20);
		level.addFreshEntity(drop);
	}

	static String configString(Values v, String key, String def) {
		return v.text(key, def);
	}

	static double tune(Values v, String section, String key, double def, double lo, double hi) {
		return v.ranged(section + "." + key, def, lo, hi);
	}

	static boolean isHelper(Entity e) {
		return e.entityTags().contains("just_another_bosses.helper");
	}
}
