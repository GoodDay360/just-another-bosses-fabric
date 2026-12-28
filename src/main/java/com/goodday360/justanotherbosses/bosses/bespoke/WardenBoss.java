package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Warden / What the Silence Hid: phase 2 rise, mini Wardens, tether, absorption, sonic wave. */
public final class WardenBoss implements BossBrain {
	private static final String NAME = "warden";
	private static final double REACH = 40.0;
	private static final String PHASE_TAG = "just_another_bosses.warden_phase";
	private static final int FIRST_COOLDOWN = 60;
	private static final int RECOVERY = 40;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Warden", BossEvent.BossBarColor.BLUE);
	private final Set<UUID> helpers = new HashSet<>();
	private final Set<UUID> minis = new HashSet<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private boolean rising;
	private int riseTick;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private boolean invulnerable;
	private boolean aiPaused;
	private boolean armorBroken;
	private boolean tetherDone;
	private int tetherClock;
	private int absorbCooldown;
	private int breakClock;
	private Move attack;
	private Absorb absorb;
	private double origMax = 500;
	private double origArmor;
	private double origTough;
	private double origScale = 1;
	private double origAttack;
	private int sizeIn;

	public WardenBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private interface Move {
		boolean tick(BossContext cx, WardenBoss boss, Random rng);
	}

	private static final class Absorb {
		int left;
		final UUID target;
		final float heal;

		Absorb(int left, UUID target, float heal) {
			this.left = left;
			this.target = target;
			this.heal = heal;
		}
	}

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		if (dead) return;
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		ServerLevel level = cx.level();

		if (rising) {
			pause(mob, true);
			tickRise(cx, mob);
			updateBar(cx);
			return;
		}
		if (e.getHealth() <= 0) {
			if (phase == 0) {
				e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.08)));
				beginRise(cx, mob);
				return;
			}
			died(cx);
			return;
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		// Break solid blocks inside body, and ignore suffocation.
		if (--breakClock <= 0) {
			breakClock = 2;
			breakInside(level, e);
		}
		e.setAirSupply(e.getMaxAirSupply());

		// Armor breaks off at 60% health each phase.
		if (!armorBroken && e.getHealth() <= e.getMaxHealth() * 0.6) {
			armorBroken = true;
			BespokeUtil.setAttr(e, Attributes.ARMOR, 0);
			BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0);
			BespokeUtil.sound(level, e, SoundEvents.ANVIL_DESTROY, 3f, 0.7f);
			BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1.5, e.getZ(), 40, 1.0, 1.2, 1.0, 0.08);
			BespokeUtil.chat(cx, REACH, "The shell of sculk cracks away.");
		}

		if (phase == 0 && e.getHealth() <= e.getMaxHealth() * 0.08) {
			beginRise(cx, mob);
			return;
		}

		// Phase 2 tether to its mini Wardens.
		if (phase == 1 && !tetherDone) {
			int alive = tickTether(cx, mob);
			if (alive <= 0 || e.getHealth() >= e.getMaxHealth() - 0.5f) {
				for (UUID id : minis) {
					Entity en = find(level, id, e.position());
					if (en != null) en.discard();
				}
				minis.clear();
				tetherDone = true;
				BespokeUtil.sound(level, e, SoundEvents.WARDEN_ROAR, 4f, 0.7f);
				pause(mob, false);
				cooldown = FIRST_COOLDOWN;
			}
			if (!tetherDone) {
				pause(mob, true);
				updateBar(cx);
				return;
			}
		}

		// Absorption windup.
		if (absorb != null) {
			pause(mob, true);
			Entity target = find(level, absorb.target, e.position());
			absorb.left--;
			if (target instanceof LivingEntity le && le.isAlive()) {
				line(level, e.getEyePosition(), le.getEyePosition(), ParticleTypes.SCULK_SOUL);
				if (absorb.left <= 0) {
					le.hurtServer(level, level.damageSources().magic(), le.getMaxHealth() * 10);
					e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + absorb.heal));
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_BOOM, 3f, 0.6f);
					BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 2, e.getZ(), 40, 1.0, 1.0, 1.0, 0.08);
					absorb = null;
					absorbCooldown = 200;
				}
			} else {
				absorb = null;
			}
			updateBar(cx);
			return;
		}

		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				attack = null;
				recover = RECOVERY;
			}
		} else if (recover > 0) {
			pause(mob, true);
			recover--;
			if (recover <= 0) cooldown = cadenceNext();
		} else {
			pause(mob, false);
			if (absorbCooldown > 0) absorbCooldown--;
			if (cooldown > 0) cooldown--;
			if (phase == 1 && absorbCooldown <= 0 && e.getHealth() <= e.getMaxHealth() * 0.6) {
				Warden target = nearestWarden(cx, e, 24);
				if (target != null) {
					absorb = new Absorb(20 + rng.nextInt(81), target.getUUID(), (float) (e.getMaxHealth() * 0.25));
					absorbCooldown = 400;
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 3f, 0.7f);
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.6f);
				}
			}
			if (attack == null && absorb == null && cooldown <= 0) {
				if (phase == 1 && e.getHealth() > e.getMaxHealth() * 0.0075 + 1.0f) {
					attack = new SonicWave(cfg, cx);
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 3f, 0.7f);
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.6f);
					BespokeUtil.sound(level, e, SoundEvents.SCULK_SHRIEKER_SHRIEK, 2f, 0.8f);
					// pay the price
					double cost = cfg.d("sonic_wave", "health_cost_percent", 0.75) / 100.0;
					e.setHealth(Math.max(1f, e.getHealth() - (float) (e.getMaxHealth() * cost)));
				} else {
					cooldown = 20;
				}
			}
		}
		updateBar(cx);
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		cx.entity().setPermanentlyInvulnerable(false);
		LivingEntity e = cx.entity();
		origMax = e.getAttributeValue(Attributes.MAX_HEALTH);
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 0);
		origTough = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		origScale = BespokeUtil.attr(e, Attributes.SCALE, 1);
		origAttack = BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 30);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		// Warden's vanilla armour until broken: keep a sensible baseline.
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor > 0 ? origArmor : 30.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setScale(e, phase == 1 ? 1.5 : 1.0);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		if (phase == 1) {
			e.addTag(PHASE_TAG + "_1");
			tetherDone = true;
		}
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 1.5, true, false, 500.0, players, REACH);
		return Math.max(20.0, total * (phase == 0 ? 0.25 : 0.75));
	}

	private void refreshHealth(BossContext cx, boolean reset) {
		LivingEntity e = cx.entity();
		double oldMax = Math.max(1.0, e.getMaxHealth());
		float frac = reset ? 1.0f : (float) Math.min(1.0, e.getHealth() / oldMax);
		double max = phaseMax(cx);
		BespokeUtil.setMaxHealth(e, max);
		if (reset) e.setHealth((float) max);
		else e.setHealth((float) Math.min(max, Math.max(1.0, max * frac)));
	}

	private void pause(Mob mob, boolean paused) {
		if (aiPaused == paused) return;
		aiPaused = paused;
		mob.setNoAi(paused);
	}

	private void setInvulnerable(BossContext cx, boolean v) {
		invulnerable = v;
		cx.entity().setPermanentlyInvulnerable(v);
	}

	private BespokeUtil.CadenceState cadenceState;

	private int cadenceNext() {
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		cadenceState = c.next(rng, cfg, 1.0);
		return cadenceState.ticks();
	}

	private void beginRise(BossContext cx, Mob mob) {
		rising = true;
		riseTick = 0;
		attack = null;
		absorb = null;
		pause(mob, true);
		setInvulnerable(cx, true);
		LivingEntity e = cx.entity();
		e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.08)));
		bar.hide(cx);
		BespokeUtil.sound(cx.level(), e, SoundEvents.WARDEN_DEATH, 4f, 0.6f);
		BespokeUtil.chat(cx, REACH, "It falls silent... then the sculk answers.");
	}

	private void tickRise(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = riseTick++;
		int delay = 120;
		if (t < delay) {
			if (t % 15 == 0) BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1, e.getZ(), 10, 1.2, 1.0, 1.2, 0.03);
			return;
		}
		int rt = t - delay;
		// Phase 2 rise: bigger, refill health, roar and shockwave, summon minis.
		if (rt == 0) {
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			armorBroken = false;
			BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor > 0 ? origArmor : 30.0);
			BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
			BespokeUtil.setScale(e, 1.5);
			BespokeUtil.setMaxHealth(e, phaseMax(cx));
			e.setHealth(1);
			BespokeUtil.sound(level, e, SoundEvents.WARDEN_ROAR, 5f, 0.7f);
			BespokeUtil.chat(cx, REACH, "Warden, What the Silence Hid");
		}
		if (rt < 40) e.setHealth(Math.max(1f, (float) (phaseMax(cx) * Math.min(1.0, (rt + 1) / 40.0))));
		if (rt % 4 == 0) BespokeUtil.ring(level, e.position(), 6.0, 36, 0x6C3FB5, false);
		if (rt == 30) {
			spawnMinis(cx, mob);
		}
		if (rt == 44) {
			BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.7f);
			BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 2, 0.5, 0.5, 0.5, 0);
			for (LivingEntity v : BespokeUtil.victims(cx, 7.0, true)) {
				Vec3 d = v.position().subtract(e.position()).multiply(1, 0, 1);
				if (d.lengthSqr() < 0.01) d = new Vec3(0, 0, 1);
				d = d.normalize().scale(1.6);
				v.setDeltaMovement(v.getDeltaMovement().add(d.x, 0.4, d.z));
			}
		}
		if (rt >= 60) {
			rising = false;
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			tetherDone = false;
			tetherClock = 0;
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
		}
	}

	private void spawnMinis(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		double max = phaseMax(cx);
		for (int i = 0; i < 3; i++) {
			double a = i * Math.PI * 2 / 3;
			Vec3 at = BespokeUtil.groundBelow(level, e.position().add(Math.cos(a) * 6, 0, Math.sin(a) * 6), 4, 16);
			Mob mini = BespokeUtil.summonMob(level, EntityTypes.WARDEN, at, helpers);
			if (mini == null) continue;
			BespokeUtil.setMaxHealth(mini, max * 0.15);
			mini.setHealth((float) (max * 0.15));
			BespokeUtil.setAttr(mini, Attributes.ARMOR, origArmor * 0.25);
			BespokeUtil.setAttr(mini, Attributes.ATTACK_DAMAGE, origAttack * 0.25);
			BespokeUtil.setScale(mini, 0.65);
			mini.setPersistenceRequired();
			LivingEntity target = BespokeUtil.nearestTarget(cx, 40);
			if (target != null) mini.setTarget(target);
			minis.add(mini.getUUID());
		}
		BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 3, 3, 1, 3, 0);
	}

	private int tickTether(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int alive = 0;
		for (UUID id : new ArrayList<>(minis)) {
			Entity en = find(level, id, e.position());
			if (en instanceof LivingEntity le && le.isAlive()) {
				alive++;
				if (en.tickCount % 4 == 0) line(level, le.getEyePosition(), e.getEyePosition(), ParticleTypes.SCULK_SOUL);
			} else {
				en = en == null ? null : en;
				if (en != null) en.discard();
				minis.remove(id);
			}
		}
		if (alive > 0) {
			if (++tetherClock >= 20) {
				tetherClock = 0;
				double heal = cfg.d("boss", "tether_heal_percent", 7.5) / 100.0;
				float gain = (float) (e.getMaxHealth() * heal * alive);
				e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + gain));
				BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 2, e.getZ(), 6, 0.6, 0.6, 0.6, 0.03);
			}
		}
		return alive;
	}

	private Warden nearestWarden(BossContext cx, LivingEntity boss, double reach) {
		AABB box = boss.getBoundingBox().inflate(reach);
		Warden best = null;
		double bestD = reach * reach;
		for (Warden w : cx.level().getEntitiesOfClass(Warden.class, box)) {
			if (w == boss || !w.isAlive()) continue;
			if (w.entityTags().contains(BespokeUtil.HELPER_TAG)) continue;
			double d = w.distanceToSqr(boss);
			if (d < bestD) {
				bestD = d;
				best = w;
			}
		}
		return best;
	}

	private void breakInside(ServerLevel level, LivingEntity e) {
		AABB box = e.getBoundingBox().deflate(1.0 / 64.0);
		BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
		BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
		for (int x = min.getX(); x <= max.getX(); x++) {
			for (int y = min.getY(); y <= max.getY(); y++) {
				for (int z = min.getZ(); z <= max.getZ(); z++) {
					BlockPos p = new BlockPos(x, y, z);
					var state = level.getBlockState(p);
					if (state.isAir() || !state.isSolid()) continue;
					float hardness = state.getDestroySpeed(level, p);
					if (hardness <= 0 || hardness >= 50) continue;
					level.destroyBlock(p, false, e);
				}
			}
		}
	}

	private void died(BossContext cx) {
		dead = true;
		if (attack != null) attack = null;
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setScale(e, origScale);
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		String name = phase == 0 ? "Warden" : "Warden, What the Silence Hid";
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.PURPLE;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), name, col, !rising);
	}

	private void cleanHelpers(BossContext cx) {
		for (UUID id : helpers) {
			Entity en = find(cx.level(), id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
		minis.clear();
	}

	private static Entity find(ServerLevel level, UUID id, Vec3 around) {
		if (around == null) around = Vec3.ZERO;
		var box = new AABB(around.x - 64, around.y - 32, around.z - 64, around.x + 64, around.y + 48, around.z + 64);
		for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
		return null;
	}

	private static void line(ServerLevel level, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions p) {
		Vec3 d = b.subtract(a);
		int n = Math.max(3, (int) (d.length() * 1.5));
		for (int i = 0; i <= n; i++) {
			Vec3 q = a.add(d.scale(i / (double) n));
			level.sendParticles(p, q.x, q.y, q.z, 1, 0, 0, 0, 0);
		}
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
		absorb = null;
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
	}

	@Override
	public boolean shields(BossContext cx) {
		if (rising) return true;
		if (phase == 1 && !tetherDone && !minis.isEmpty() && cx.entity().getHealth() < cx.entity().getMaxHealth() * 0.5) return true;
		return false;
	}

	private static final class SonicWave implements Move {
		final int charge;
		final double radius, speed, band, height;
		final float damage;
		final Vec3 at;
		int tick;
		int waveTicks;
		int waveAge;
		final Set<UUID> hit = new HashSet<>();

		SonicWave(BespokeConfig cfg, BossContext cx) {
			charge = Math.max(1, (int) Math.round(cfg.d("sonic_wave", "charge_seconds", 1.5) * 20.0));
			radius = cfg.d("sonic_wave", "radius", 16.0);
			speed = cfg.d("sonic_wave", "speed", 0.9);
			band = cfg.d("sonic_wave", "band", 0.7);
			height = cfg.d("sonic_wave", "height", 1.2);
			damage = (float) cfg.d("sonic_wave", "damage", 8.0);
			at = cx.position();
		}

		@Override
		public boolean tick(BossContext cx, WardenBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (tick < charge) {
				boolean locked = tick + 10 >= charge;
				BespokeUtil.ring(level, at, radius, 64, 0x3FA8B8, locked);
				double left = 1.0 - tick / (double) charge;
				double inner = radius * left;
				if (inner > 0.6) BespokeUtil.ring(level, at, inner, 40, 0x3FE0FF, false);
				if (locked && tick + 10 == charge) {
					BespokeUtil.sound(level, cx.entity(), SoundEvents.WARDEN_ROAR, 3f, 0.6f);
				}
				tick++;
				if (tick >= charge) {
					BespokeUtil.sound(level, cx.entity(), SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.8f);
					waveAge = 0;
				}
				return false;
			}
			double r = waveAge * speed;
			BespokeUtil.ring(level, at, Math.max(0.2, r), 48, 0x3FA8B8, true);
			if (r > 1.0) {
				for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
					if (hit.contains(v.getUUID())) continue;
					double d = v.position().subtract(at).horizontalDistance();
					if (Math.abs(d - r) <= band && v.getY() - at.y <= height && v.getY() - at.y >= -0.5) {
						hit.add(v.getUUID());
						BespokeUtil.soul(cx, v, damage, at, 0.5, 0.2, true);
					}
				}
			}
			waveAge++;
			return r >= radius;
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && !rising;
	}
}
