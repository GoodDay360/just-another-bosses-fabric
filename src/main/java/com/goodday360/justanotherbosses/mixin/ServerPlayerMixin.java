package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
	@Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;", at = @At("HEAD"), cancellable = true)
	private void jab$travel(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> cir) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (transition != null && transition.newLevel() != null
				&& transition.newLevel().dimension() != self.level().dimension()
				&& !BossEngine.onEntityTravel(self, transition.newLevel())) {
			cir.setReturnValue(self);
		}
	}

	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void jab$savePersisted(ValueOutput out, CallbackInfo ci) {
		BossEngine.savePlayerPersisted((ServerPlayer) (Object) this, out);
	}

	@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
	private void jab$loadPersisted(ValueInput in, CallbackInfo ci) {
		BossEngine.loadPlayerPersisted((ServerPlayer) (Object) this, in);
	}
}
