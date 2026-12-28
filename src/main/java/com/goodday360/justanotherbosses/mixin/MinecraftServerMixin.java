package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.BossEngine;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	@Inject(method = "tickServer", at = @At("HEAD"))
	private void jab$tickHead(BooleanSupplier haveTime, CallbackInfo ci) {
		BossEngine.ensureServer((MinecraftServer) (Object) this);
	}

	@Inject(method = "tickServer", at = @At("TAIL"))
	private void jab$tickTail(BooleanSupplier haveTime, CallbackInfo ci) {
		BossEngine.onServerTick();
	}

	@Inject(method = "reloadResources", at = @At("HEAD"))
	private void jab$reload(Collection<String> packs, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompletableFuture<Void>> cir) {
		BossEngine.onReload();
	}

	@Inject(method = "stopServer", at = @At("HEAD"))
	private void jab$stopping(CallbackInfo ci) {
		BossEngine.onServerStopping();
	}

	@Inject(method = "stopServer", at = @At("TAIL"))
	private void jab$stopped(CallbackInfo ci) {
		BossEngine.onServerStopped();
	}
}
