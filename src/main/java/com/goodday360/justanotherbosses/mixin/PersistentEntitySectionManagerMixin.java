package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PersistentEntitySectionManager.class)
public abstract class PersistentEntitySectionManagerMixin {
	@Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
	private void jab$join(EntityAccess access, boolean loadedFromDisk, CallbackInfoReturnable<Boolean> cir) {
		if (!(access instanceof Entity entity) || !(entity.level() instanceof ServerLevel level)) return;
		BossEngine.setPendingEntity(entity);
		try {
			if (!BossEngine.onEntityJoin(level, entity, loadedFromDisk)) {
				cir.setReturnValue(false);
			}
		} finally {
			BossEngine.clearPendingEntity();
		}
	}
}
