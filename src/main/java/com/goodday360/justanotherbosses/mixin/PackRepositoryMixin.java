package com.goodday360.justanotherbosses.mixin;

import com.goodday360.justanotherbosses.core.ModDataPack;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {
	@Shadow
	@Final
	@Mutable
	private Set<RepositorySource> sources;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void jab$addModDataPack(RepositorySource[] sources, CallbackInfo ci) {
		if (sources == null) return;
		boolean serverData = false;
		for (RepositorySource source : sources) {
			if (source instanceof ServerPacksSource) {
				serverData = true;
				break;
			}
		}
		if (!serverData) return;
		Set<RepositorySource> next = new LinkedHashSet<>(this.sources);
		next.add(ModDataPack.SOURCE);
		this.sources = Set.copyOf(next);
	}
}
