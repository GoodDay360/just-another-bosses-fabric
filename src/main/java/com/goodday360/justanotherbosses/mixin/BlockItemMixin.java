package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
	@Inject(method = "placeBlock", at = @At("RETURN"))
	private void jab$placed(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() || !(context.getLevel() instanceof ServerLevel level)) return;
		var againstPos = context.getClickedPos().relative(context.getClickedFace().getOpposite());
		BossEngine.onEntityPlace(level, context.getPlayer(), context.getClickedPos(), state, level.getBlockState(againstPos));
	}
}
