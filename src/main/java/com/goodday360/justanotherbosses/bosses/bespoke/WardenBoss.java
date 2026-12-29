package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.core.Advancements;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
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
	private static final int FIRST_COOLDOWN = 60;
	private static final int RECOVERY = 40;
	private static final int RISE_TICKS = 60;
	private static final int SHOCKWAVE_AT = 44;
	private static final java.util.List<Phases.PhaseSpec> PHASE_SPECS = java.util.List.of(
		new Phases.PhaseSpec("phase_1", "Warden", "blue", 25.0, null, "", "", "", "dark_aqua", 1.0, ""),
		new Phases.PhaseSpec("phase_2", "Warden, What the Silence Hid", "purple", 75.0, 6.0, "", "", "", "dark_purple", 1.5, ""));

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
	private int summonTick = -1;
	private Vec3[] summonSpots;
	private final List<Entity> displays = new ArrayList<>();
	private boolean summoned;
	private boolean opened;
	private boolean tetherActive;
	private int tetherHealIn = 20;
	private int tetherPulse;
	private int tetherSoundIn;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private boolean invulnerable;
	private boolean aiPaused;
	private boolean armorBroken;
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
			setInvulnerable(cx, true);
			tickRise(cx, mob);
			updateBar(cx);
			return;
		}
		if (e.getHealth() <= 0) {
			died(cx);
			return;
		}
		Phases.guard(e.getId(), phase + 1 < 2);
		if (--sizeIn <= 0) {
			sizeIn = 20;
			applyPhaseSize(e);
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
		}

		// Phase 2 opening: summon the mini Wardens, then drink them while they tether.
		if (phase == 1 && !opened) {
			pause(mob, true);
			if (!summoned) {
				if (summonTick < 0) startSummon(cx, mob);
				else tickSummon(cx, mob);
			} else if (tetherActive) {
				tickTether(cx, mob);
			}
			updateBar(cx);
			return;
		}

		// Absorption windup.
		if (absorb != null) {
			pause(mob, true);
			Entity target = find(level, absorb.target, e.position());
			absorb.left--;
			if (target instanceof LivingEntity le && le.isAlive()) {
				if (absorb.left % 2 == 0) {
					Vec3 to = e.getEyePosition();
					Vec3 from = le.getEyePosition();
					line(level, from, to, ParticleTypes.SOUL);
					level.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y, from.z, 3, 0.2, 0.2, 0.2, 0.02);
				}
				if (absorb.left <= 0) {
					int killed = 0;
					if (le.isAlive()) {
						le.hurtServer(level, level.damageSources().genericKill(), 1000f);
						killed++;
					}
					if (killed > 0) e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + (float) (e.getMaxHealth() * 0.25) * killed));
					Vec3 at = e.getEyePosition();
					level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 80, 1.0, 1.0, 1.0, 0.1);
					BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.7f);
					BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.WARDEN_ROAR, 3f, 0.8f);
					absorb = null;
					absorbCooldown = 200 + rng.nextInt(201);
					pause(mob, false);
				}
			} else {
				absorb = null;
				pause(mob, false);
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
			if (phase == 1) {
				if (absorbCooldown > 0) absorbCooldown--;
				if (absorbCooldown <= 0) {
					if (e.getHealth() <= e.getMaxHealth() * 0.6) {
						Warden target = nearestWarden(cx, e, 24);
						if (target != null) {
							absorb = new Absorb(20 + rng.nextInt(81), target.getUUID(), (float) (e.getMaxHealth() * 0.25));
							BespokeUtil.sound(level, e, SoundEvents.WARDEN_HEARTBEAT, 3f, 0.6f);
							BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 2f, 0.7f);
						}
					} else {
						absorbCooldown = 20;
					}
				}
			}
			if (cooldown > 0) cooldown--;
			if (attack == null && absorb == null && cooldown <= 0) {
				if (phase == 1 && !BespokeUtil.victims(cx, REACH, true).isEmpty()
						&& e.getHealth() > e.getMaxHealth() * 0.0075 + 1.0f) {
					attack = new SonicWave(cfg, cx);
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 3f, 0.7f);
					BespokeUtil.sound(level, e, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.6f);
					BespokeUtil.sound(level, e, SoundEvents.SCULK_SHRIEKER_SHRIEK, 2f, 0.8f);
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
		Integer saved = Phases.savedPhase(e);
		if (saved != null) phase = Math.min(1, saved);
		else {
			phase = 0;
			Phases.markPhase(e, 0);
		}
		Phases.Phase phaseDef = phaseDef();
		BespokeUtil.name(e, phaseDef.name);
		// Warden's vanilla armour until broken: keep a sensible baseline.
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor > 0 ? origArmor : 30.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		Phases.applySize(e, phaseDef);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		summoned = false;
		opened = false;
		tetherActive = false;
		summonTick = -1;
		if (Phases.takeRising(e)) {
			e.setHealth(1f);
			rising = true;
			riseTick = 0;
			pause(mob, true);
			setInvulnerable(cx, true);
		}
	}

	private Phases.Phase phaseDef() {
		return PHASE_SPECS.get(Math.max(0, Math.min(PHASE_SPECS.size() - 1, phase))).load(NAME);
	}

	private void applyPhaseSize(LivingEntity e) {
		Phases.applySize(e, phaseDef());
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

	private void tickRise(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = riseTick++;
		Phases.Phase phaseDef = phaseDef();
		if (t == 0) {
			BespokeUtil.name(e, phaseDef.name);
			BespokeUtil.sound(level, e, SoundEvents.WARDEN_ROAR, 5f, 0.7f);
			BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY(), e.getZ(), 60, 1.5, 1.5, 1.5, 0.1);
			BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY(), e.getZ(), 30, 1.0, 1.0, 1.0, 0.05);
		}
		if (t < SHOCKWAVE_AT) {
			double r = 6.0 * (1.0 - t / (double) SHOCKWAVE_AT) + 0.5;
			Vec3 at = e.getEyePosition();
			for (int i = 0; i < 14; i++) {
				double a = i * Math.PI * 2.0 / 14 + t * 0.3;
				level.sendParticles(ParticleTypes.SCULK_SOUL, at.x + Math.cos(a) * r, at.y,
					at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
			}
			if (t < 40) e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * Math.min(1.0, (t + 1) / 40.0))));
		}
		if (t == SHOCKWAVE_AT) {
			BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.6f);
			BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY(), e.getZ(), 50, 1.5, 1.5, 1.5, 0.1);
		}
		if (t + 1 >= RISE_TICKS) {
			rising = false;
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
			summoned = false;
			opened = false;
			summonTick = -1;
			tetherActive = false;
		}
	}

	private void startSummon(BossContext cx, Mob mob) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		summonTick = 0;
		summonSpots = new Vec3[3];
		for (int i = 0; i < 3; i++) {
			double angle = i / 3.0 * Math.PI * 2.0;
			Vec3 spot = new Vec3(e.getX() + Math.cos(angle) * 6.0, e.getY(), e.getZ() + Math.sin(angle) * 6.0);
			summonSpots[i] = BespokeUtil.groundBelow(level, spot, 4.0, 8.0);
		}
		pause(mob, true);
	}

	private void tickSummon(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = summonTick;
		if (t == 0) {
			Vec3 eyes = e.getEyePosition();
			BespokeUtil.sound(level, eyes.x, eyes.y, eyes.z, SoundEvents.WARDEN_ROAR, 6f, 0.8f);
			BossUtil.sound(level, "minecraft:block.sculk_sensor.clicking", eyes, 3.0f, 0.7f);
			BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, eyes.x, eyes.y, eyes.z, 40, 2.0, 2.0, 2.0, 0.05);
			for (Vec3 spot : summonSpots) {
				Entity display = Fx.summonHelper(level, "minecraft:block_display", spot,
					Fx.blockDisplay("minecraft:sculk_shrieker", 0x0a5a5a, 3));
				if (display != null) displays.add(display);
				BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, 2.5f, 0.8f);
			}
		}
		if (t == 30) {
			for (Vec3 spot : summonSpots) {
				makeMini(cx, spot);
				BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, spot.x, spot.y, spot.z, 30, 0.5, 0.5, 0.5, 0.05);
				BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.SCULK_SHRIEKER_SHRIEK, 3.0f, 1.1f);
			}
		}
		if (t == 50) {
			for (Entity display : displays) if (display != null && !display.isRemoved()) display.discard();
			displays.clear();
		}
		if (t + 1 >= 60) {
			summoned = true;
			summonTick = -1;
			tetherActive = true;
			tetherHealIn = 20;
			tetherPulse = 0;
			tetherSoundIn = 0;
			absorbCooldown = 0;
			pause(mob, true);
		} else {
			summonTick = t + 1;
		}
	}

	private void makeMini(BossContext cx, Vec3 at) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		Mob mini = BespokeUtil.summonMob(level, EntityTypes.WARDEN, at, helpers);
		if (mini == null) return;
		double max = phaseMax(cx);
		BespokeUtil.setMaxHealth(mini, max * 0.15);
		mini.setHealth((float) (max * 0.15));
		BespokeUtil.setAttr(mini, Attributes.ARMOR, origArmor * 0.25);
		BespokeUtil.setAttr(mini, Attributes.ATTACK_DAMAGE, origAttack);
		BespokeUtil.setScale(mini, 0.65);
		com.goodday360.justanotherbosses.core.BossEngine.noteMini(mini.getId());
		mini.setPersistenceRequired();
		LivingEntity target = BespokeUtil.nearestTarget(cx, 40);
		if (target != null) mini.setTarget(target);
		minis.add(mini.getUUID());
	}

	private void tickTether(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		List<LivingEntity> alive = new ArrayList<>();
		for (UUID id : new ArrayList<>(minis)) {
			Entity en = find(level, id, e.position());
			if (en instanceof LivingEntity le && le.isAlive()) alive.add(le);
			else minis.remove(id);
		}
		if (alive.isEmpty()) {
			finishTether(cx, mob, false);
			return;
		}
		tetherPulse--;
		if (tetherPulse <= 0) {
			tetherPulse = 5;
			Vec3 to = e.getEyePosition();
			for (LivingEntity fromEntity : alive) {
				Vec3 from = fromEntity.getEyePosition();
				line(level, from, to, ParticleTypes.SOUL);
				level.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y, from.z, 2, 0.3, 0.3, 0.3, 0.02);
			}
		}
		tetherSoundIn--;
		if (tetherSoundIn <= 0) {
			tetherSoundIn = 40;
			for (LivingEntity fromEntity : alive) {
				BossUtil.sound(level, "minecraft:entity.warden.heartbeat", fromEntity.getEyePosition(), 1.2f, 0.5f);
			}
			BossUtil.sound(level, "minecraft:block.sculk_sensor.clicking", e.getEyePosition(), 1.2f, 0.9f);
		}
		tetherHealIn--;
		if (tetherHealIn <= 0) {
			tetherHealIn = 20;
			double max = e.getMaxHealth();
			float health = e.getHealth();
			float healed = (float) Math.min(max, health + max * (cfg.d("boss", "tether_heal_percent", 7.5) / 100.0));
			if (healed > health) {
				e.setHealth(healed);
				BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getEyeY(), e.getZ(), 10, 0.8, 0.8, 0.8, 0.05);
			}
			if (healed >= max - 0.01) finishTether(cx, mob, true);
		}
	}

	private void finishTether(BossContext cx, Mob mob, boolean kill) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		tetherActive = false;
		opened = true;
		if (kill) {
			for (UUID id : new ArrayList<>(minis)) {
				Entity en = find(level, id, e.position());
				if (en instanceof LivingEntity le && le.isAlive()) le.hurtServer(level, level.damageSources().genericKill(), 1000f);
			}
		}
		minis.clear();
		pause(mob, false);
		absorbCooldown = 40;
		Vec3 at = e.getEyePosition();
		BespokeUtil.particles(level, ParticleTypes.SOUL, at.x, at.y, at.z, 50, 1.5, 1.5, 1.5, 0.1);
		BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 50, 1.0, 1.0, 1.0, 0.1);
		BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.7f);
		BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.WARDEN_ROAR, 3f, 0.8f);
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
					if (state.canBeReplaced()) continue;
					float hardness = state.getDestroySpeed(level, p);
					if (hardness < 0) continue;
					level.destroyBlock(p, false);
				}
			}
		}
	}

	private void died(BossContext cx) {
		dead = true;
		if (attack != null) attack = null;
		absorb = null;
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setScale(e, origScale);
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		Phases.Phase p = phaseDef();
		BossEvent.BossBarColor col = p.barColor;
		bar.show(cx, Math.max(0, e.getHealth()), Math.max(1, e.getMaxHealth()), p.name, col == null ? BossEvent.BossBarColor.BLUE : col,
			!dead && col != null);
	}

	private void cleanHelpers(BossContext cx) {
		ServerLevel level = cx.level();
		for (UUID id : new ArrayList<>(helpers)) {
			Entity en = find(level, id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
		minis.clear();
		for (Entity display : displays) {
			if (display != null && !display.isRemoved()) display.discard();
		}
		displays.clear();
		summonTick = -1;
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
		dead = true;
		cleanHelpers(cx);
		bar.removeAll();
		Phases.guard(cx.entity().getId(), false);
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		Phases.clearSize(e);
	}

	@Override
	public boolean shields(BossContext cx) {
		if (rising) return true;
		if (phase == 1 && !opened && cx.entity().getHealth() < cx.entity().getMaxHealth() * 0.5) return true;
		return false;
	}

	private static final class SonicWave implements Move {
		private static final int LOCK = 10;
		private static final double[] WALL = {0.2, 0.7, 1.2};
		final int charge;
		final double radius, speed, band, height;
		final float damage;
		final Vec3 at;
		int tick;
		final Set<UUID> hit = new HashSet<>();

		SonicWave(BespokeConfig cfg, BossContext cx) {
			charge = Math.max(1, (int) Math.round(cfg.d("sonic_wave", "charge_seconds", 1.5) * 20.0));
			radius = cfg.d("sonic_wave", "radius", 16.0);
			speed = cfg.d("sonic_wave", "speed", 0.9);
			band = cfg.d("sonic_wave", "band", 0.7);
			height = cfg.d("sonic_wave", "height", 1.2);
			damage = (float) cfg.d("sonic_wave", "damage", 8.0);
			at = cx.position();
			LivingEntity e = cx.entity();
			Vec3 eyes = e.getEyePosition();
			Vec3 chest = e.position().add(0, e.getBbHeight() * 0.5, 0);
			cx.level().sendParticles(ParticleTypes.SOUL_FIRE_FLAME, chest.x, chest.y, chest.z, 30, 1.2, 0.8, 1.2, 0.08);
			cx.level().sendParticles(ParticleTypes.SOUL, eyes.x, eyes.y, eyes.z, 20, 0.8, 0.8, 0.8, 0.05);
		}

		private static void ring(ServerLevel level, Vec3 center, double r, int points, double phase,
				net.minecraft.core.particles.ParticleOptions particle) {
			for (int i = 0; i < points; i++) {
				double a = phase + i * Math.PI * 2.0 / points;
				level.sendParticles(particle, center.x + Math.cos(a) * r, center.y, center.z + Math.sin(a) * r,
					1, 0, 0, 0, 0);
			}
		}

		@Override
		public boolean tick(BossContext cx, WardenBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			Vec3 eyes = e.getEyePosition();
			if (tick < charge) {
				boolean locked = tick + LOCK >= charge;
				Vec3 lowAt = new Vec3(at.x, at.y + 0.1, at.z);
				ring(level, lowAt, radius, 64, tick * 0.03,
					locked ? ParticleTypes.FLAME : ParticleTypes.SCULK_SOUL);
				double left = 1.0 - tick / (double) charge;
				double inner = radius * left;
				if (inner > 0.6) {
					ring(level, new Vec3(at.x, at.y + 0.4, at.z), inner, 40, -tick * 0.12,
						ParticleTypes.SOUL_FIRE_FLAME);
				}
				if (locked && tick + LOCK == charge) {
					BespokeUtil.sound(level, eyes.x, eyes.y, eyes.z, SoundEvents.WARDEN_ROAR, 2.5f, 0.6f);
				}
				tick++;
				if (tick >= charge) {
					BossUtil.sound(level, "minecraft:entity.warden.sonic_boom", eyes, 4.0f, 0.6f);
					BossUtil.sound(level, "minecraft:entity.warden.roar", eyes, 3.0f, 0.7f);
					BossUtil.sound(level, "minecraft:block.deepslate.break", eyes, 2.0f, 0.5f);
					level.sendParticles(ParticleTypes.SONIC_BOOM, eyes.x, eyes.y, eyes.z, 24, 0.8, 0.8, 0.8, 0.05);
					level.sendParticles(ParticleTypes.SCULK_SOUL, eyes.x, eyes.y, eyes.z, 24, 1.0, 1.0, 1.0, 0.05);
				}
				return false;
			}
			int step = tick - charge;
			double r = step * speed;
			if (r > radius) return true;
			if (step > 0) {
				int n = Math.max(16, Math.min(160, (int) (r * 6.0)));
				for (double h : WALL) {
					ring(level, new Vec3(at.x, at.y + h, at.z), r, n, step * 0.15,
						h < 0.5 ? ParticleTypes.SCULK_SOUL : ParticleTypes.SOUL);
				}
				int en = Math.max(12, Math.min(96, (int) (r * 4.0)));
				ring(level, new Vec3(at.x, at.y + 0.6, at.z), r, en, 0.0, ParticleTypes.SONIC_BOOM);
			}
			if (step >= 0) {
				for (LivingEntity v : BespokeUtil.victims(cx, radius + band, true)) {
					if (hit.contains(v.getUUID())) continue;
					Vec3 pos = v.position();
					double d = Math.hypot(pos.x - at.x, pos.z - at.z);
					if (Math.abs(d - r) > band || pos.y > at.y + height || pos.y < at.y - 1.0) continue;
					hit.add(v.getUUID());
					boolean blocking = v instanceof net.minecraft.world.entity.player.Player p && p.isBlocking()
						&& p.getUseItem().is(net.minecraft.world.item.Items.SHIELD);
					BespokeUtil.soul(cx, v, damage, at, 0.0, 0.0, true);
					if (!blocking) {
						level.sendParticles(ParticleTypes.SONIC_BOOM, pos.x, pos.y + 1.0, pos.z, 8, 0.4, 0.4, 0.4, 0.05);
						level.sendParticles(ParticleTypes.SCULK_SOUL, pos.x, pos.y + 1.0, pos.z, 10, 0.5, 0.5, 0.5, 0.05);
						BossUtil.sound(level, "minecraft:entity.warden.sonic_boom", pos, 1.2f, 0.9f);
					}
				}
			}
			tick++;
			return false;
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return false;
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return phase >= PHASE_SPECS.size() - 1;
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (dead) return;
		LivingEntity e = cx.entity();
		Phases.Phase current = phaseDef();
		BossUtil.say(cx.level(), e.position(), current.name, current.deathLine, current.textColor, REACH);
		died(cx);
		Phases.guard(e.getId(), false);
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		int next = phase + 1;
		boolean fair = !hard && next < PHASE_SPECS.size() && Phases.takeFair(e.getId());
		if (fair) {
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:warden", e.position(),
				next, nextDef.delay);
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker(current.name);
			rise.line = nextDef.riseLine;
			rise.prelude = new WardenRebirth();
			Phases.schedule(rise);
		} else if (!fair && next < PHASE_SPECS.size()) {
			Advancements.forget("warden");
		}
	}
}
