package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.BossProfile;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitHost;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Minimal {@link KitHost} view used by the bespoke package to reuse the shared pure-Java
 * {@code common/cine} stage/prop/look implementation ({@code KitCore}) without a profile boss.
 */
final class BespokeHost implements KitHost {
	private final BossContext cx;
	private final ServerLevel level;
	private final LivingEntity entity;
	private final Rng rng = new Rng(0x5EED);

	BespokeHost(ServerLevel level) {
		this(null, level, null);
	}

	BespokeHost(BossContext cx) {
		this(cx, cx == null ? null : cx.level(), cx == null ? null : cx.entity());
	}

	private BespokeHost(BossContext cx, ServerLevel level, LivingEntity entity) {
		this.cx = cx;
		this.level = level;
		this.entity = entity;
	}

	@Override
	public BossContext cx() {
		return cx;
	}

	@Override
	public ServerLevel level() {
		return level;
	}

	@Override
	public LivingEntity entity() {
		return entity;
	}

	@Override
	public Mob mob() {
		return entity instanceof Mob m ? m : null;
	}

	@Override
	public BossProfile profile() {
		return null;
	}

	@Override
	public Rng rng() {
		return rng;
	}

	@Override
	public Values values() {
		return null;
	}

	@Override
	public int phase() {
		return 0;
	}

	@Override
	public boolean enraged() {
		return false;
	}

	@Override
	public boolean attacking() {
		return false;
	}

	@Override
	public int age() {
		return entity == null ? 0 : entity.tickCount;
	}

	@Override
	public int tickCount() {
		return age();
	}

	@Override
	public String dimension() {
		return level == null ? "minecraft:overworld" : BossUtil.dimensionId(level);
	}

	@Override
	public int spawnAdd(String kind, Vec3 at) {
		return -1;
	}

	@Override
	public List<Integer> adds() {
		return List.of();
	}

	@Override
	public void forgetAdd(int id) {
	}

	@Override
	public void discardAdds() {
	}

	@Override
	public void face(Vec3 target) {
		if (entity != null && target != null) {
			Vec3 d = target.subtract(entity.position());
			float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)) - 90.0f;
			entity.setYRot(yaw);
			entity.setYHeadRot(yaw);
		}
	}

	@Override
	public void setAiPaused(boolean paused) {
		if (entity instanceof Mob m) m.setNoAi(paused);
	}

	@Override
	public void setEnraged(boolean enraged) {
	}

	@Override
	public void putFlag(String key, boolean value) {
		if (entity != null) {
			if (value) entity.addTag(key);
			else entity.removeTag(key);
		}
	}

	@Override
	public boolean getFlag(String key, boolean def) {
		return entity != null && entity.entityTags().contains(key) || def;
	}
}
