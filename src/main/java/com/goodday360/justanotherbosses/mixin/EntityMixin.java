package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
	@Inject(method = "setRemoved", at = @At("HEAD"))
	private void jab$leave(Entity.RemovalReason reason, CallbackInfo ci) {
		Entity self = (Entity) (Object) this;
		if (self.getRemovalReason() == null) {
			BossEngine.onEntityLeave(self, reason);
		}
	}
}
