package com.goodday360.justanotherbosses.api;

import net.minecraft.world.entity.LivingEntity;

@FunctionalInterface
public interface BossFactory {
	BossBrain create(LivingEntity entity);
}
