package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.BossProfile;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** The view a profile kit has of its running boss, implemented by {@code MobProfileBoss}. */
public interface KitHost {
	BossContext cx();

	ServerLevel level();

	LivingEntity entity();

	Mob mob();

	BossProfile profile();

	Rng rng();

	Values values();

	int phase();

	boolean enraged();

	boolean attacking();

	int age();

	int tickCount();

	String dimension();

	/** Summons a helper add (tagged, tracked and cleaned on death/clean-up). */
	int spawnAdd(String kind, Vec3 at);

	List<Integer> adds();

	void forgetAdd(int id);

	void discardAdds();

	void face(Vec3 target);

	void setAiPaused(boolean paused);

	void setEnraged(boolean enraged);

	/** Permanently stores a kit-specific string value on the boss entity (for reloads). */
	void putFlag(String key, boolean value);

	boolean getFlag(String key, boolean def);
}
