package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.HorizonHost;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Unique
	private DamageSource jab$source;

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void jab$incoming(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		this.jab$source = source;
		LivingEntity self = (LivingEntity) (Object) this;
		HorizonHost.markDamageBefore(self);
		if (!HorizonHost.onLivingIncomingDamage(self, source, amount)) {
			cir.setReturnValue(false);
		}
	}

	@ModifyVariable(method = "actuallyHurt", at = @At("HEAD"), argsOnly = true, index = 3)
	private float jab$preDamage(float amount) {
		LivingEntity self = (LivingEntity) (Object) this;
		HorizonHost.markDamageBefore(self);
		return HorizonHost.onLivingDamagePre(self, this.jab$source, amount);
	}

	@Inject(method = "actuallyHurt", at = @At("RETURN"))
	private void jab$postDamage(ServerLevel level, DamageSource source, float amount, CallbackInfo ci) {
		HorizonHost.onLivingDamagePost((LivingEntity) (Object) this, source);
	}

	@Inject(method = "die", at = @At("HEAD"), cancellable = true)
	private void jab$die(DamageSource source, CallbackInfo ci) {
		if (!HorizonHost.onLivingDeath((LivingEntity) (Object) this, source)) {
			ci.cancel();
		}
	}

	@Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
	private void jab$drops(ServerLevel level, DamageSource source, CallbackInfo ci) {
		if (!HorizonHost.onLivingDrops((LivingEntity) (Object) this, source)) {
			ci.cancel();
		}
	}

	@Inject(method = "getExperienceReward", at = @At("RETURN"), cancellable = true)
	private void jab$xp(ServerLevel level, Entity killer, CallbackInfoReturnable<Integer> cir) {
		cir.setReturnValue(HorizonHost.onLivingExperienceDrop((LivingEntity) (Object) this, cir.getReturnValue()));
	}

	@Inject(method = "knockback", at = @At("HEAD"), cancellable = true)
	private void jab$knockback(double strength, double x, double z, DamageSource source, float something, boolean flag, CallbackInfo ci) {
		if (!HorizonHost.onLivingKnockback((LivingEntity) (Object) this, source)) {
			ci.cancel();
		}
	}

	@Inject(method = "heal", at = @At("HEAD"))
	private void jab$heal(float amount, CallbackInfo ci) {
		HorizonHost.onLivingHeal((LivingEntity) (Object) this, amount);
	}
}
