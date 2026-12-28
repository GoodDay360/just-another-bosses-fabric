package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.HorizonHost;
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
		HorizonHost.ensureServer((MinecraftServer) (Object) this);
	}

	@Inject(method = "tickServer", at = @At("TAIL"))
	private void jab$tickTail(BooleanSupplier haveTime, CallbackInfo ci) {
		HorizonHost.onServerTick();
	}

	@Inject(method = "reloadResources", at = @At("HEAD"))
	private void jab$reload(Collection<String> packs, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<CompletableFuture<Void>> cir) {
		HorizonHost.onReload();
	}

	@Inject(method = "stopServer", at = @At("HEAD"))
	private void jab$stopping(CallbackInfo ci) {
		HorizonHost.onServerStopping();
	}

	@Inject(method = "stopServer", at = @At("TAIL"))
	private void jab$stopped(CallbackInfo ci) {
		HorizonHost.onServerStopped();
	}
}
