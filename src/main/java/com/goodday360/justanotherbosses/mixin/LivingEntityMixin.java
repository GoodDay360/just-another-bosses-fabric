package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Shadow
	protected abstract float getDamageAfterMagicAbsorb(DamageSource source, float damage);

	@Unique
	private Set<Integer> jab$dropsBefore;

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, index = 3)
	private float jab$tuneBossDamage(float amount, ServerLevel level, DamageSource source) {
		return BossEngine.tuneBossDamage((LivingEntity) (Object) this, source, amount);
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void jab$incoming(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		// Mirror the vanilla guards before the Rust living_incoming_damage hook point.
		if (self.isInvulnerableTo(level, source) || self.isDeadOrDying()) return;
		if (source.is(DamageTypeTags.IS_FIRE) && self.hasEffect(MobEffects.FIRE_RESISTANCE)) return;
		if (!BossEngine.onLivingIncomingDamage(self, source, amount)) {
			cir.setReturnValue(false);
		}
	}

	/**
	 * Rust's living_damage_pre fires after armor and magic (Resistance) reductions and before
	 * absorption; redirecting getDamageAfterMagicAbsorb lands this hook on that exact value.
	 */
	@Redirect(method = "actuallyHurt",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
	private float jab$damagePre(LivingEntity self, DamageSource source, float amount) {
		float afterMagic = this.getDamageAfterMagicAbsorb(source, amount);
		BossEngine.markDamageBefore(self);
		return BossEngine.onLivingDamagePre(self, source, afterMagic);
	}

	@Inject(method = "actuallyHurt", at = @At("RETURN"))
	private void jab$postDamage(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
		BossEngine.onLivingDamagePost((LivingEntity) (Object) this, source);
	}

	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void jab$die(DamageSource source, CallbackInfo ci) {
		if (!BossEngine.onLivingDeath((LivingEntity) (Object) this, source)) {
			ci.cancel();
		}
	}

	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void jab$drops(ServerLevel level, DamageSource source, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!BossEngine.onLivingDrops(self, source)) {
			this.jab$dropsBefore = null;
			ci.cancel();
			return;
		}
		this.jab$dropsBefore = BossEngine.snapshotDrops(self);
	}

	@Inject(method = "dropAllDeathLoot", at = @At("RETURN"))
	private void jab$dropsAfter(ServerLevel level, DamageSource source, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		Set<Integer> before = this.jab$dropsBefore;
		this.jab$dropsBefore = null;
		if (before != null) {
			BossEngine.boostWardenDrops(self, before);
		}
	}

	@Inject(method = "getExperienceReward", at = @At("RETURN"), cancellable = true)
	private void jab$xp(ServerLevel level, Entity killer, CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(BossEngine.onLivingExperienceDrop((LivingEntity) (Object) this, cir.getReturnValue()));
	}

	@Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
	private void jab$knockback(double strength, double x, double z, DamageSource source, float something, boolean flag, CallbackInfo ci) {
		if (!BossEngine.onLivingKnockback((LivingEntity) (Object) this, source)) {
			ci.cancel();
		}
	}

	@Inject(method = "heal", at = @At("HEAD"))
	private void jab$heal(float amount, CallbackInfo ci) {
		BossEngine.onLivingHeal((LivingEntity) (Object) this, amount);
	}
}
