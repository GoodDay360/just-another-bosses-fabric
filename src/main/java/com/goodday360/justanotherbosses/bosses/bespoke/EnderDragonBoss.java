package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.Vec3;

/** The Ender Dragon: The Last Flight. Three phases, crystals, wing gale, breath, eye, skyfall. */
public final class EnderDragonBoss implements BossBrain {
	private static final String NAME = "ender_dragon";
	private static final double REACH = 100.0;
	private static final String TAG_GREETED = "just_another_bosses.dragon_greeted";
	private static final String TAG_SKYFALL = "just_another_bosses.dragon_skyfall_done";
	private static final String TAG_YIELDED = "just_another_bosses.dragon_yielded";
	private static final String PHASE_TAG = "just_another_bosses.dragon_phase";
	private static final int FIRST_COOLDOWN = 140;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Ender Dragon", BossEvent.BossBarColor.PURPLE);
	private final Set<UUID> crystals = new HashSet<>();
	private final Set<UUID> helpers = new HashSet<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private boolean greeted;
	private boolean skyfallDone;
	private boolean yielded;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int transition = -1;
	private int transitionLength;
	private int crystalClock;
	private int lastMove = -1;
	private int sizeIn;
	private boolean invulnerable;
	private boolean aiPaused;
	private Move attack;
	private double origMax = 200;
	private double origScale = 1;

	public EnderDragonBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private interface Move {
		boolean tick(BossContext cx, EnderDragonBoss boss, Random rng);

		default void cleanUp(BossContext cx, EnderDragonBoss boss) {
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

		if (e.getHealth() <= 0) {
			if (phase < 2) {
				// guard against an accidental kill on a non-final phase
				e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.02)));
				if (transition < 0) beginTransition(cx, mob);
				return;
			}
			died(cx, mob);
			return;
		}
		if (transition < 0 && phase < 2 && e.getHealth() <= phaseMax(cx) * 0.08) {
			beginTransition(cx, mob);
		}
		if (transition >= 0) {
			tickTransition(cx, mob);
			updateBar(cx);
			return;
		}

		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		greet(cx);
		tickCrystals(cx, mob);

		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				Move done = attack;
				attack = null;
				done.cleanUp(cx, this);
				recover = recoveryTicks();
			}
		} else if (recover > 0) {
			pause(mob, true);
			recover--;
			if (recover <= 0) cooldown = cadenceNext();
		} else {
			pause(mob, false);
			if (cooldown > 0) cooldown--;
			else {
				attack = chooseAttack(cx, e);
				if (attack == null) cooldown = 20;
			}
		}
		updateBar(cx);
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		cx.entity().setPermanentlyInvulnerable(false);
		LivingEntity e = cx.entity();
		origMax = e.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
		origScale = BespokeUtil.attr(e, net.minecraft.world.entity.ai.attributes.Attributes.SCALE, 1);
		greeted = e.entityTags().contains(TAG_GREETED);
		skyfallDone = e.entityTags().contains(TAG_SKYFALL);
		yielded = e.entityTags().contains(TAG_YIELDED);
		phase = e.entityTags().contains(PHASE_TAG + "_2") ? 2 : e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		BespokeUtil.setScale(e, 1.5);
	}

	private double[] shares() {
		return new double[] {0.20, 0.35, 0.45};
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 6.0, false, false, 200.0, players, REACH);
		return Math.max(20.0, total * shares()[Math.min(2, phase)]);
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

	private void setInvulnerable(BossContext cx, boolean value) {
		invulnerable = value;
		cx.entity().setPermanentlyInvulnerable(value);
	}

	private void greet(BossContext cx) {
		if (greeted) return;
		if (phase > 0) {
			greeted = true;
			cx.entity().addTag(TAG_GREETED);
			return;
		}
		if (cx.fighters(REACH).isEmpty()) return;
		greeted = true;
		cx.entity().addTag(TAG_GREETED);
		BespokeUtil.chat(cx, REACH, "I have kept the Rift sealed since before your kind existed. If you would end that watch, prove you are strong enough.");
	}

	private int recoveryTicks() {
		double base = cfg.d("boss", "recovery_seconds", 2.0) * 20;
		return Math.max(10, (int) Math.round(base * (rng.nextDouble() * 0.4 + 0.6)));
	}

	private BespokeUtil.CadenceState cadenceState;

	private int cadenceNext() {
		double rate = phase == 2 ? 1.0 + cfg.d("boss", "phase_3_attack_rate", 50.0) / 100.0 : 1.0;
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		cadenceState = c.next(rng, cfg, rate);
		return cadenceState.ticks();
	}

	private Vec3 pivot(BossContext cx) {
		if (cx.entity() instanceof EnderDragon d && d.getFightOrigin() != null) {
			var p = d.getFightOrigin();
			return new Vec3(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
		}
		return new Vec3(0, 65, 0);
	}

	private void beginTransition(BossContext cx, Mob mob) {
		LivingEntity e = cx.entity();
		transitionLength = (int) (cfg.d("boss", "transition_seconds", 8.0) * 20 * (0.85 + rng.nextDouble() * 0.30));
		transition = 0;
		recover = 0;
		attack = null;
		setInvulnerable(cx, true);
		pause(mob, true);
		clearCrystals(cx);
		if (e.getHealth() < 1) e.setHealth(1);
		BespokeUtil.sound(cx.level(), e, SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.7f);
		BespokeUtil.chat(cx, REACH, phase == 0 ? "The Seal Strains|Power leaks through." : "The Last Flight|The end of my watch.");
	}

	private void tickTransition(BossContext cx, Mob mob) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		int t = transition++;
		Vec3 pivot = pivot(cx);
		Vec3 target = new Vec3(pivot.x, pivot.y + 18, pivot.z);
		Vec3 d = target.subtract(e.position());
		if (d.length() > 1.0) e.setPos(e.getX() + d.x * 0.09, e.getY() + d.y * 0.09, e.getZ() + d.z * 0.09);
		// Mark/refill health as the transition progresses.
		float frac = (float) Math.min(1.0, (t + 1) / (double) Math.max(1, transitionLength));
		e.setHealth(Math.max(1f, (float) (phaseMax(cx) * Math.max(0.02, frac))));
		if (t % 3 == 0) {
			BespokeUtil.ring(level, new Vec3(e.getX(), pivot.y, e.getZ()), 10.0, 36, 0xCFE0FF, false);
			BespokeUtil.particles(level, ParticleTypes.END_ROD, e.getX(), e.getY() + 3, e.getZ(), 12, 2.5, 2.0, 2.5, 0.04);
		}
		if (t % 20 == 0) {
			BespokeUtil.sound(level, e, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.6f);
			BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.8f);
		}
		if (t >= transitionLength) {
			transition = -1;
			phase = Math.min(2, phase + 1);
			e.addTag(PHASE_TAG + "_" + phase);
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
			int count = phase == 1 ? cfg.i("boss", "crystals_phase_2", 2) : phase == 2 ? cfg.i("boss", "crystals_phase_3", 4) : 0;
			summonCrystals(cx, count);
			BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_GROWL, 5f, 0.8f);
			BespokeUtil.particles(level, ParticleTypes.EXPLOSION_EMITTER, e.getX(), e.getY() + 2, e.getZ(), 1, 0, 0, 0, 0);
			for (LivingEntity v : BespokeUtil.victims(cx, 20.0, true)) {
				Vec3 push = v.position().subtract(e.position()).multiply(1, 0, 1);
				if (push.lengthSqr() < 0.01) push = new Vec3(0, 0, 1);
				push = push.normalize().scale(1.3);
				v.setDeltaMovement(v.getDeltaMovement().add(push.x, 0.35, push.z));
			}
			if (phase == 1) BespokeUtil.chat(cx, REACH, "The Corrupted stole pieces of the Rift's power. Now you will see what I have kept sealed.");
			else if (phase == 2) BespokeUtil.chat(cx, REACH, "My strength is nearly gone, and the Rift is still sealed. Come, then. End this watch.");
			updateBar(cx);
		}
	}

	private void summonCrystals(BossContext cx, int count) {
		if (count <= 0) return;
		ServerLevel level = cx.level();
		Vec3 p = pivot(cx);
		for (int i = 0; i < count; i++) {
			double a = i * Math.PI * 2 / count + rng.nextDouble() * Math.PI * 2;
			Vec3 at = new Vec3(p.x + Math.cos(a) * 13.0, Math.max(p.y + 24.0, 76.0), p.z + Math.sin(a) * 13.0);
			EndCrystal crystal = EntityTypes.END_CRYSTAL.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
			if (crystal == null) continue;
			BespokeUtil.tagHelper(crystal);
			crystal.setShowBottom(false);
			crystal.setPos(at.x, at.y, at.z);
			level.addFreshEntity(crystal);
			crystals.add(crystal.getUUID());
			helpers.add(crystal.getUUID());
			BespokeUtil.particles(level, ParticleTypes.END_ROD, at.x, at.y, at.z, 30, 1.0, 1.0, 1.0, 0.08);
			BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.RESPAWN_ANCHOR_CHARGE, 2f, 1.2f);
		}
	}

	private void clearCrystals(BossContext cx) {
		ServerLevel level = cx.level();
		Vec3 p = cx.position();
		for (UUID id : crystals) {
			Entity en = find(level, id, p);
			if (en != null) en.discard();
		}
		crystals.clear();
		cx.entity().removeEffect(MobEffects.RESISTANCE);
		crystalClock = 0;
	}

	private void tickCrystals(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		Vec3 p = e.position();
		crystals.removeIf(id -> {
			Entity en = find(level, id, p);
			if (en == null || !en.isAlive()) {
				if (en != null) en.discard();
				return true;
			}
			return false;
		});
		if (crystals.isEmpty()) {
			e.removeEffect(MobEffects.RESISTANCE);
			return;
		}
		int amp = Math.max(0, Math.min(3, crystals.size() - 1));
		e.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, amp, true, false, false));
		if (++crystalClock % 2 == 0) {
			for (UUID id : crystals) {
				Entity en = find(level, id, p);
				if (en != null) {
					Vec3 from = en.position().add(0, 1, 0);
					line(level, from, e.getEyePosition(), ParticleTypes.END_ROD);
				}
			}
		}
		if (crystalClock % 10 == 0) {
			float heal = (float) (cfg.d("boss", "crystal_heal_per_second", 2.0) * crystals.size() * 0.5);
			e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + heal));
		}
	}

	private void died(BossContext cx, Mob mob) {
		dead = true;
		if (attack != null) {
			attack.cleanUp(cx, this);
			attack = null;
		}
		clearCrystals(cx);
		bar.removeAll();
		setInvulnerable(cx, false);
		BespokeUtil.chat(cx, REACH, "The Rift is open. The dead can rest now. Do not let anyone take what lies beyond.");
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		double frac = e.getHealth() / e.getMaxHealth();
		// Last phase: yield once below half.
		if (phase == 2 && !yielded && frac <= cfg.d("yield", "below_health", 0.5)) {
			yielded = true;
			e.addTag(TAG_YIELDED);
			BespokeUtil.chat(cx, REACH, "I Yield|I have held this watch long enough. I am tired. Finish it.");
			BespokeUtil.sound(cx.level(), e, SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.6f);
			return new YieldMove();
		}
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		double w;
		w = cfg.d("downwash", "weight", 1.0);
		if (w > 0) { moves.add(0); weights.add(w); }
		boolean breathAllowed = phase == 2 || (phase == 1 && frac <= cfg.d("breath_of_the_end", "below_health", 0.5));
		w = cfg.d("breath_of_the_end", "weight", 1.0);
		if (w > 0 && breathAllowed) { moves.add(1); weights.add(w); }
		w = cfg.d("turning_eye", "weight", 1.0);
		if (w > 0) { moves.add(2); weights.add(w); }
		w = cfg.d("crystal_guard", "weight", 1.0);
		if (w > 0 && !crystals.isEmpty()) { moves.add(3); weights.add(w); }
		w = cfg.d("skyfall", "weight", 1.0);
		if (w > 0 && phase == 2 && frac <= cfg.d("skyfall", "below_health", 0.5) && !skyfallDone) { moves.add(4); weights.add(w); }
		while (!moves.isEmpty()) {
			double total = 0;
			for (int i = 0; i < weights.size(); i++) {
				if (moves.get(i) == lastMove) weights.set(i, weights.get(i) * 0.4);
				total += weights.get(i);
			}
			if (total <= 0) break;
			double roll = rng.nextDouble() * total;
			int idx = moves.size() - 1;
			for (int i = 0; i < weights.size(); i++) {
				roll -= weights.get(i);
				if (roll < 0) { idx = i; break; }
			}
			int kind = moves.remove(idx);
			weights.remove(idx);
			Move move = switch (kind) {
				case 0 -> new DownwashMove(cfg, cx);
				case 1 -> new BreathMove(cfg, cx, e);
				case 2 -> new TurningEyeMove(cfg, cx, e);
				case 3 -> new CrystalGuardMove(cfg, cx, e);
				default -> null;
			};
			if (kind == 4) {
				skyfallDone = true;
				e.addTag(TAG_SKYFALL);
				move = new SkyfallMove(cfg, cx, pivot(cx));
			}
			if (move != null) {
				lastMove = kind;
				playCue(cx, kind);
				return move;
			}
		}
		return null;
	}

	private void playCue(BossContext cx, int kind) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		switch (kind) {
			case 0 -> {
				BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_FLAP, 3f, 0.7f);
				BespokeUtil.sound(level, e, SoundEvents.BREEZE_CHARGE, 2f, 0.6f);
			}
			case 1 -> {
				BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_SHOOT, 3f, 0.8f);
				BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_AMBIENT, 3f, 0.7f);
			}
			case 2 -> {
				BespokeUtil.sound(level, e, SoundEvents.BEACON_ACTIVATE, 3f, 1.0f);
				BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 2f, 0.6f);
			}
			case 3 -> {
				BespokeUtil.sound(level, e, SoundEvents.BEACON_ACTIVATE, 3f, 0.8f);
				BespokeUtil.sound(level, e, SoundEvents.RESPAWN_ANCHOR_CHARGE, 2f, 1.0f);
			}
			case 4 -> {
				BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_GROWL, 4f, 0.5f);
				BespokeUtil.sound(level, e, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
			}
		}
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.PURPLE : phase == 1 ? BossEvent.BossBarColor.PINK : BossEvent.BossBarColor.RED;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), "Ender Dragon: The Last Flight", col, transition < 0);
	}

	private static Entity find(ServerLevel level, UUID id, Vec3 around) {
		if (around == null) around = Vec3.ZERO;
		var box = new net.minecraft.world.phys.AABB(around.x - 120, around.y - 80, around.z - 120, around.x + 120, around.y + 100, around.z + 120);
		for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
		return null;
	}

	private static void line(ServerLevel level, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions p) {
		Vec3 d = b.subtract(a);
		int n = Math.max(4, (int) (d.length() * 1.2));
		for (int i = 0; i <= n; i++) {
			Vec3 q = a.add(d.scale(i / (double) n));
			level.sendParticles(p, q.x, q.y, q.z, 1, 0, 0, 0, 0);
		}
	}

	@Override
	public void cleanUp(BossContext cx) {
		if (attack != null) {
			attack.cleanUp(cx, this);
			attack = null;
		}
		clearCrystals(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		e.removeEffect(MobEffects.RESISTANCE);
		if (e instanceof Mob mob) mob.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		for (UUID id : helpers) {
			Entity en = find(cx.level(), id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
	}

	@Override
	public boolean shields(BossContext cx) {
		return transition >= 0;
	}

	private static boolean inCone(Vec3 origin, Vec3 dir, double range, double halfAngle, Vec3 target) {
		Vec3 rel = target.subtract(origin);
		double horiz = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
		if (horiz > range || rel.length() > range + 8) return false;
		double dot = (rel.x * dir.x + rel.z * dir.z) / Math.max(0.0001, horiz * Math.sqrt(dir.x * dir.x + dir.z * dir.z));
		return dot >= Math.cos(halfAngle);
	}

	private static final class DownwashMove implements Move {
		final int charge;
		final double inner, radius;
		final float damage;
		final double knockback;
		Vec3 center;
		int tick;
		boolean struck;
		int after;

		DownwashMove(BespokeConfig cfg, BossContext cx) {
			charge = Math.max(1, (int) Math.round(cfg.d("downwash", "charge_seconds", 1.2) * 20));
			inner = cfg.d("downwash", "inner", 4.0);
			radius = cfg.d("downwash", "radius", 12.0);
			damage = (float) cfg.d("downwash", "damage", 14.0);
			knockback = cfg.d("downwash", "knockback", 1.5);
			center = BespokeUtil.groundBelow(cx.level(), cx.position(), 4, 32);
		}

		@Override
		public boolean tick(BossContext cx, EnderDragonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (!struck) {
				center = BespokeUtil.groundBelow(level, cx.position(), 4, 32);
				boolean locked = tick + 9 >= charge;
				BespokeUtil.band(level, center, inner, radius, 48, 0xCFE4FF, locked);
				if (tick % 4 == 0) BespokeUtil.particles(level, ParticleTypes.GUST, center.x, center.y + 1, center.z, 4, 6, 0.2, 6, 0.02);
				if (tick == 0) BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.ENDER_DRAGON_FLAP, 3f, 0.7f);
				tick++;
				if (tick >= charge) {
					struck = true;
					for (LivingEntity v : BespokeUtil.victims(cx, 120, true)) {
						double dx = v.getX() - center.x, dz = v.getZ() - center.z;
						double d = Math.sqrt(dx * dx + dz * dz);
						double dy = v.getY() - center.y;
						if (d >= inner && d <= radius && dy >= -2.0 && dy <= 6.0) {
							BespokeUtil.physical(cx, v, damage, center, knockback, 0.35, true);
						}
					}
					BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.ENDER_DRAGON_FLAP, 4f, 0.5f);
					BespokeUtil.particles(level, ParticleTypes.GUST_EMITTER_LARGE, center.x, center.y + 1, center.z, 1, 0, 0, 0, 0);
					after = 14;
				}
				return false;
			}
			BespokeUtil.band(level, center, inner, radius, 30, 0xCFE4FF, true);
			return --after <= 0;
		}
	}

	private static final class BreathMove implements Move {
		final int charge, duration;
		final double range, halfAngle, turn;
		final float damage;
		Vec3 apex;
		double dirX = 1, dirZ = 0;
		int tick;
		int nextHit;

		BreathMove(BespokeConfig cfg, BossContext cx, LivingEntity e) {
			charge = Math.max(1, (int) Math.round(cfg.d("breath_of_the_end", "charge_seconds", 1.4) * 20));
			duration = Math.max(4, (int) Math.round(cfg.d("breath_of_the_end", "seconds", 3.0) * 20));
			range = cfg.d("breath_of_the_end", "range", 26.0);
			halfAngle = Math.toRadians(cfg.d("breath_of_the_end", "half_angle_degrees", 32.0));
			turn = Math.toRadians(cfg.d("breath_of_the_end", "turn_degrees_per_second", 40.0)) / 20.0;
			damage = (float) cfg.d("breath_of_the_end", "damage", 8.0);
			apex = BespokeUtil.groundBelow(cx.level(), e.position(), 4, 32);
			LivingEntity t = BespokeUtil.nearestTarget(cx, 100);
			if (t != null) {
				double dx = t.getX() - apex.x, dz = t.getZ() - apex.z;
				double l = Math.sqrt(dx * dx + dz * dz);
				if (l > 0.1) { dirX = dx / l; dirZ = dz / l; }
			}
		}

		@Override
		public boolean tick(BossContext cx, EnderDragonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			boolean breathing = tick >= charge && tick < charge + duration;
			if (!breathing) {
				LivingEntity t = BespokeUtil.nearestTarget(cx, 100);
				if (t != null) {
					Vec3 target = new Vec3(t.getX(), apex.y, t.getZ());
					Vec3 want = target.subtract(apex);
					double l = Math.max(0.01, want.horizontalDistance());
					double nx = want.x / l, nz = want.z / l;
					double cur = Math.atan2(dirZ, dirX);
					double ang = Math.atan2(nz, nx);
					double diff = Math.atan2(Math.sin(ang - cur), Math.cos(ang - cur));
					double step = Math.max(-0.095, Math.min(0.095, diff));
					cur += step;
					dirX = Math.cos(cur);
					dirZ = Math.sin(cur);
				}
			} else {
				// Breath follows its prey slowly.
				LivingEntity t = BespokeUtil.nearestTarget(cx, 100);
				if (t != null) {
					double ang = Math.atan2(t.getZ() - apex.z, t.getX() - apex.x);
					double cur = Math.atan2(dirZ, dirX);
					double diff = Math.atan2(Math.sin(ang - cur), Math.cos(ang - cur));
					double step = Math.max(-turn, Math.min(turn, diff));
					cur += step;
					dirX = Math.cos(cur);
					dirZ = Math.sin(cur);
				}
			}
			boolean locked = tick + 10 >= charge && tick < charge;
			BespokeUtil.cone(level, apex, dirX, dirZ, range, halfAngle, 0x9A6CFF, locked || breathing);
			if (breathing) {
				for (double d = 2; d <= range; d += 2.5) {
					Vec3 p = new Vec3(apex.x + dirX * d, apex.y + 0.5, apex.z + dirZ * d);
					BespokeUtil.particles(level, net.minecraft.core.particles.PowerParticleOption.create(ParticleTypes.DRAGON_BREATH, 1.5f), p.x, p.y, p.z, 3, 1.2, 0.5, 1.2, 0.03);
				}
				if (tick >= nextHit) {
					nextHit = tick + 20;
					for (LivingEntity v : BespokeUtil.victims(cx, 120, true)) {
						if (inCone(apex, new Vec3(dirX, 0, dirZ), range, halfAngle, new Vec3(v.getX(), apex.y, v.getZ()))
								&& Math.abs(v.getY() - apex.y) <= 8.0) {
							BespokeUtil.soul(cx, v, damage, apex, 0.1, 0.0, false);
						}
					}
					BespokeUtil.sound(level, (float) apex.x, (float) apex.y, (float) apex.z, SoundEvents.ENDER_DRAGON_SHOOT, 2f, 1.0f);
				}
			}
			tick++;
			return tick > charge + duration + 14;
		}
	}

	private static final class TurningEyeMove implements Move {
		final int charge, sweep;
		final float damage;
		Vec3 pivot;
		double angle;
		int tick;
		final Set<UUID> hit = new HashSet<>();

		TurningEyeMove(BespokeConfig cfg, BossContext cx, LivingEntity e) {
			charge = Math.max(1, (int) Math.round(cfg.d("turning_eye", "charge_seconds", 1.7) * 20));
			sweep = Math.max(10, (int) Math.round(cfg.d("turning_eye", "sweep_seconds", 2.7) * 20));
			damage = (float) cfg.d("turning_eye", "damage", 13.0);
			pivot = cx.entity() instanceof EnderDragon d && d.getFightOrigin() != null
					? new Vec3(d.getFightOrigin().getX() + 0.5, d.getFightOrigin().getY(), d.getFightOrigin().getZ() + 0.5)
					: new Vec3(0, 65, 0);
			LivingEntity t = BespokeUtil.nearestTarget(cx, 100);
			if (t != null) angle = Math.atan2(t.getZ() - pivot.z, t.getX() - pivot.x);
		}

		@Override
		public boolean tick(BossContext cx, EnderDragonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			boolean sweeping = tick >= charge && tick < charge + sweep;
			double sweepAngle = angle;
			if (sweeping) {
				double p = (tick - charge) / (double) sweep;
				sweepAngle = angle + p * Math.PI * 2;
			}
			double dx = Math.cos(sweepAngle), dz = Math.sin(sweepAngle);
			Vec3 start = pivot;
			Vec3 end = new Vec3(pivot.x + dx * 55, pivot.y, pivot.z + dz * 55);
			line(level, start.add(0, 0.2, 0), end.add(0, 0.2, 0), sweeping ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD);
			// Second parallel edge for the 1.9 half-width line.
			double px = -dz * 1.9, pz = dx * 1.9;
			line(level, start.add(px, 0.2, pz), end.add(px, 0.2, pz), ParticleTypes.END_ROD);
			line(level, start.add(-px, 0.2, -pz), end.add(-px, 0.2, -pz), ParticleTypes.END_ROD);
			BespokeUtil.particles(level, ParticleTypes.ENCHANT, pivot.x, pivot.y + 8, pivot.z, 6, 0.6, 0.6, 0.6, 0.05);
			if (sweeping) {
				for (LivingEntity v : BespokeUtil.victims(cx, 120, true)) {
					if (hit.contains(v.getUUID())) continue;
					double relX = v.getX() - pivot.x, relZ = v.getZ() - pivot.z;
					double along = relX * dx + relZ * dz;
					double side = Math.abs(relX * px + relZ * pz) / 1.9;
					if (along >= 0 && along <= 55 && side <= 1.9 && Math.abs(v.getY() - pivot.y) <= 6.0) {
						hit.add(v.getUUID());
						BespokeUtil.soul(cx, v, damage, pivot, 0.3, 0.1, false);
					}
				}
			}
			tick++;
			return tick > charge + sweep + 12;
		}
	}

	private static final class CrystalGuardMove implements Move {
		final int charge;
		final double radius;
		final float damage, edge;
		final double knockback;
		final List<Vec3> marks = new ArrayList<>();
		final Set<UUID> hit = new HashSet<>();
		int tick;
		int after = -1;

		CrystalGuardMove(BespokeConfig cfg, BossContext cx, LivingEntity e) {
			charge = Math.max(1, (int) Math.round(cfg.d("crystal_guard", "charge_seconds", 1.5) * 20));
			radius = cfg.d("crystal_guard", "radius", 5.2);
			damage = (float) cfg.d("crystal_guard", "damage", 11.0);
			edge = (float) cfg.d("crystal_guard", "damage_edge", 6.0);
			knockback = cfg.d("crystal_guard", "knockback", 0.8);
			List<LivingEntity> vs = BespokeUtil.victims(cx, 120, false);
			int maxMarks = cfg.i("crystal_guard", "max_marks", 6);
			for (int i = 0; i < Math.min(maxMarks, vs.size()); i++) {
				LivingEntity v = vs.get(i);
				marks.add(BespokeUtil.groundBelow(cx.level(), v.position(), 2, 16));
			}
			if (marks.size() == 1) {
				double a = 1.0;
				Vec3 m = marks.get(0);
				marks.add(BespokeUtil.groundBelow(cx.level(), new Vec3(m.x + Math.cos(a) * 4, m.y, m.z + Math.sin(a) * 4), 2, 16));
			}
		}

		@Override
		public boolean tick(BossContext cx, EnderDragonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (after < 0) {
				boolean locked = tick + 10 >= charge;
				for (Vec3 m : marks) {
					BespokeUtil.disc(level, m, radius, 0xFFF1D0, locked);
					BespokeUtil.particles(level, ParticleTypes.END_ROD, m.x, m.y + 13, m.z, 2, 0.1, 0.1, 0.1, 0.02);
				}
				tick++;
				if (tick >= charge) {
					for (Vec3 m : marks) {
						for (LivingEntity v : BespokeUtil.victims(cx, 120, true)) {
							if (hit.contains(v.getUUID())) continue;
							double dx = v.getX() - m.x, dz = v.getZ() - m.z;
							double d = Math.sqrt(dx * dx + dz * dz);
							if (d <= radius && Math.abs(v.getY() - m.y) <= 8.0) {
								hit.add(v.getUUID());
								float dmg = (float) (damage + (edge - damage) * Math.min(1.0, d / radius));
								BespokeUtil.soul(cx, v, dmg, m, knockback, 0.2, false);
							}
						}
						BespokeUtil.particles(level, ParticleTypes.EXPLOSION, m.x, m.y + 0.5, m.z, 1, 0, 0, 0, 0);
						BespokeUtil.sound(level, m.x, m.y, m.z, SoundEvents.END_PORTAL_FRAME_FILL, 2f, 0.7f);
					}
					after = 14;
				}
				return false;
			}
			BespokeUtil.disc(level, marks.isEmpty() ? cx.position() : marks.get(0), radius, 0xFFF1D0, true);
			return --after <= 0;
		}
	}

	private static final class SkyfallMove implements Move {
		final int charge;
		final double safeRadius, radius;
		final float damage;
		final double knockback;
		final Vec3 pivot;
		int tick;
		int after = -1;

		SkyfallMove(BespokeConfig cfg, BossContext cx, Vec3 pivot) {
			charge = Math.max(10, (int) Math.round(cfg.d("skyfall", "charge_seconds", 3.0) * 20));
			safeRadius = cfg.d("skyfall", "safe_radius", 11.5);
			radius = cfg.d("skyfall", "radius", 70.0);
			damage = (float) cfg.d("skyfall", "damage", 15.0);
			knockback = cfg.d("skyfall", "knockback", 1.4);
			this.pivot = pivot;
		}

		@Override
		public boolean tick(BossContext cx, EnderDragonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (after < 0) {
				BespokeUtil.ring(level, pivot, safeRadius, 48, 0xCFE0FF, false);
				BespokeUtil.ring(level, pivot, radius, 64, 0x3FE0FF, tick + 10 >= charge);
				if (tick % 10 == 0) {
					BespokeUtil.sound(level, pivot.x, pivot.y + 10, pivot.z, SoundEvents.LIGHTNING_BOLT_THUNDER, 3f, 0.5f);
					BespokeUtil.particles(level, ParticleTypes.CLOUD, pivot.x, pivot.y + 40, pivot.z, 10, 20, 1, 20, 0.02);
				}
				tick++;
				if (tick >= charge) {
					for (ServerPlayer p : cx.fighters(120)) {
						double d = Math.sqrt((p.getX() - pivot.x) * (p.getX() - pivot.x) + (p.getZ() - pivot.z) * (p.getZ() - pivot.z));
						if (d > safeRadius && d <= radius) {
							BespokeUtil.soul(cx, p, damage, pivot, knockback, 0.4, false);
						}
					}
					BespokeUtil.sound(level, pivot.x, pivot.y, pivot.z, SoundEvents.LIGHTNING_BOLT_IMPACT, 5f, 0.5f);
					BespokeUtil.particles(level, ParticleTypes.EXPLOSION_EMITTER, pivot.x, pivot.y + 2, pivot.z, 3, 30, 5, 30, 0);
					after = 22;
				}
				return false;
			}
			return --after <= 0;
		}
	}

	private static final class YieldMove implements Move {
		final int ticks;
		int tick;

		YieldMove() {
			this.ticks = 140;
		}

		@Override
		public boolean tick(BossContext cx, EnderDragonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			Vec3 p = boss.pivot(cx).add(0, 12, 0);
			Vec3 d = p.subtract(e.position());
			if (d.length() > 1) e.setPos(e.getX() + d.x * 0.08, e.getY() + d.y * 0.08, e.getZ() + d.z * 0.08);
			if (tick % 5 == 0) {
				BespokeUtil.particles(level, ParticleTypes.END_ROD, e.getX(), e.getY() + 2, e.getZ(), 12, 0.6, 0.6, 0.6, 0.08);
			}
			if (tick % 20 == 0) BespokeUtil.sound(level, e, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.7f);
			tick++;
			return tick >= ticks;
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (transition >= 0) return true;
		return phase < 2;
	}
}
