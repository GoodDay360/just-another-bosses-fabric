package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "attack", at = @At("HEAD"), cancellable = true)
	private void jab$attack(Entity target, CallbackInfo ci) {
		if (!BossEngine.onAttackEntity((Player) (Object) this, target)) {
			ci.cancel();
		}
	}
}
