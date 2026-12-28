package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
	@Inject(method = "removed", at = @At("HEAD"))
	private void jab$removed(Player player, CallbackInfo ci) {
		BossEngine.onMenuClosed(player, ((AbstractContainerMenu) (Object) this).containerId);
	}
}
