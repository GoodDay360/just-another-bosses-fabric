package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
	@Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
	private void jab$menuClick(ServerboundContainerClickPacket packet, CallbackInfo ci) {
		ServerPlayer player = ((ServerGamePacketListenerImpl) (Object) this).player;
		if (player == null) return;
		int mode = packet.containerInput().id();
		if (BossEngine.onMenuClicked(player, packet.containerId(), packet.slotNum(), packet.buttonNum(), mode)) {
			ci.cancel();
		}
	}
}
