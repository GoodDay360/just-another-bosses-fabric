package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.HealthTracker;
import com.goodday360.justanotherbosses.core.Phases;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Generic profile boss: load, bar, scaling, phases, cadence, move runner and clean-up. */
final class MobProfileBoss implements BossBrain {
	private enum State {
		RISING, IDLE, ATTACKING, RECOVER
	}

	private final BossProfile profile;
	private boolean loaded;
	private State state = State.IDLE;
	private int stateTicks;
	private int cooldown = -1;
	private MoveRunner runner;
	private int attackTicks;
	private int lastMove = -1;
	private int chained;
	private int phase;
	private boolean enraged;
	private int aggroIn;
	private int settingsIn;
	private int auraIn;
	private int pollIn;
	private final Random rng;
	private ServerBossEvent bar;
	private final Set<UUID> barPlayers = new HashSet<>();
	private boolean pausedByUs;
	private boolean gravityChanged;
	private boolean leftHanded;
	private int tickCount;
	private boolean deadHandled;

	private double origMaxHealth;
	private double origArmor;
	private double origToughness;
	private double origKnockback;
	private double origAttack;
	private double bonusArmor;
	private boolean armorWorn;
	private int eyeWindow;
	private boolean watched;
	private HealthTracker.Scaling scaling;

	MobProfileBoss(BossProfile profile, LivingEntity entity) {
		this.profile = profile;
		this.rng = new Random(entity.getUUID().getLeastSignificantBits() ^ 0x51ed2701L);
		this.cooldown = profile.firstCooldown;
	}

	@Override
	public void tick(BossContext cx) {
		LivingEntity entity = cx.entity();
		if (!(entity instanceof Mob mob)) return;
		tickCount++;
		if (deadHandled) return;
		if (!entity.isAlive()) {
			deadHandled = true;
			removeBar();
			MoveRunnerState.cleanup(entity.getId());
			return;
		}
		if (!loaded) load(cx, mob);
		if (!loaded) return;

		Values values = ProfileConfig.get(profile.name, cx.level());
		updateBar(cx, entity);
		if (scaling != null) scaling.tick(cx, currentPhaseShare());
		updateScaling(cx, entity, values);
		MoveRunnerState.tick(entity.getId());

		// Nearest-player target upkeep so vanilla AI stays on a fighter.
		aggroIn--;
		if (aggroIn <= 0) {
			aggroIn = 15;
			List<ServerPlayer> fighters = cx.fighters(profile.reach);
			LivingEntity current = mob.getTarget();
			if (current == null || !current.isAlive() || current.distanceToSqr(entity) > profile.reach * profile.reach
					|| (current instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator()))) {
				if (!fighters.isEmpty()) mob.setTarget(fighters.get(0));
				else mob.setTarget(null);
			}
		}
		LivingEntity target = mob.getTarget();
		if (target != null && target.isAlive()) {
			face(entity, target);
		}

		// Ambient aura and trait visuals.
		if (profile.defuse) suppressCreeper(entity);
		if (profile.undead || profile.fireResistant) entity.setRemainingFireTicks(0);
		auraIn--;
		if (auraIn <= 0) {
			auraIn = 5;
			Vec3 pos = entity.position();
			int color = enraged ? profile.colorLock : profile.colorAim;
			int n = 10;
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2.0 * i / n + tickCount * 0.04;
				double r = Math.max(0.8, entity.getBbWidth() * 0.7);
				cx.level().sendParticles(ProfileFx.dust(color), pos.x + Math.cos(a) * r, pos.y + 0.4, pos.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
			}
			if ("creaking".equals(profile.trait) && phase == 0) updateWatcher(cx, entity);
		}

		// Below-half turn within the current phase.
		float frac = entity.getMaxHealth() <= 0 ? 0 : entity.getHealth() / entity.getMaxHealth();
		if (!enraged && frac <= 0.5f && phase >= 0 && state != State.RISING) {
			enraged = true;
			state = State.RISING;
			stateTicks = 24;
			String sound = profile.sound;
			ProfileFx.sound(cx.level(), entity.getX(), entity.getY(), entity.getZ(), sound, 3.0f, 0.55f);
			cx.level().sendParticles(ProfileFx.dust(profile.colorLock), entity.getX(), entity.getEyeY(), entity.getZ(), 30, 1.2, 1.0, 1.2, 0.05);
		}

		if (eyeWindow > 0) eyeWindow--;

		switch (state) {
			case RISING -> {
				stateTicks--;
				Vec3 pos = entity.position();
				ProfileFx.circle(cx.level(), pos, 3.0 + (24 - stateTicks) * 0.25, profile.colorLock);
				if (stateTicks <= 0) {
					state = State.IDLE;
					cooldown = nextCooldown(values);
				}
			}
			case IDLE -> {
				cooldown--;
				if (cooldown <= 0) {
					if (target == null || !target.isAlive()) {
						cooldown = 10;
						return;
					}
					Move chosen = chooseMove(cx, entity, (float) (entity.getMaxHealth() <= 0 ? 0 : entity.getHealth() / entity.getMaxHealth()), values);
					if (chosen != null) {
						runner = new MoveRunner(profile, cx, chosen);
						attackTicks = 0;
						state = State.ATTACKING;
						lastMove = profile.moves.indexOf(chosen);
						setAi(mob, true);
					} else {
						cooldown = 20;
					}
				} else {
					steerIdle(cx, entity, target);
				}
			}
			case ATTACKING -> {
				attackTicks++;
				if (target != null && target.isAlive()) face(entity, target);
				if (runner == null) {
					finishAttack(cx, entity);
					return;
				}
				boolean done = runner.tick(cx);
				if (done || attackTicks > 1200) {
					finishAttack(cx, entity);
				}
			}
			case RECOVER -> {
				stateTicks--;
				if (stateTicks <= 0) {
					state = State.IDLE;
					cooldown = nextCooldown(values);
				}
			}
		}
	}

	private void load(BossContext cx, Mob mob) {
		LivingEntity entity = cx.entity();
		loaded = true;
		Values values = ProfileConfig.get(profile.name, cx.level());
		Integer saved = Phases.savedPhase(entity);
		phase = saved == null ? 0 : Math.max(0, Math.min(saved, phasesCount() - 1));
		if (saved == null) entity.addTag("just_another_bosses.phase_1");
		entity.addTag(profile.marker);
		mob.setPersistenceRequired();
		if (mob.getAttribute(Attributes.MAX_HEALTH) != null) {
			origMaxHealth = mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
		} else {
			origMaxHealth = entity.getMaxHealth();
		}
		origArmor = baseOf(entity, Attributes.ARMOR);
		origToughness = baseOf(entity, Attributes.ARMOR_TOUGHNESS);
		origKnockback = baseOf(entity, Attributes.KNOCKBACK_RESISTANCE);
		origAttack = baseOf(entity, Attributes.ATTACK_DAMAGE);
		applyAttributes(entity, values);
		entity.addTag("just_another_bosses." + profile.name);
		setPhaseName(entity, phase);
		scaling = new HealthTracker.Scaling(profile.name, profile.reach, profile.healthScale);
		scaling.tick(cx, currentPhaseShare());
		String kind = profile.kind;
		if (kind.equals("minecraft:ghast") || kind.equals("minecraft:phantom") || kind.equals("minecraft:breeze")
				|| kind.equals("minecraft:vex") || kind.equals("minecraft:ender_dragon")) {
			entity.setNoGravity(true);
			gravityChanged = true;
		}
		if (kind.equals("minecraft:shulker")) {
			entity.setNoGravity(true);
			gravityChanged = true;
		}
		if (profile.defuse) {
			setAi(mob, true);
			suppressCreeper(entity);
		}
		ProfileFx.sound(cx.level(), entity.getX(), entity.getY(), entity.getZ(), profile.sound, 3.0f, 0.7f);
		bar = new ServerBossEvent(UUID.randomUUID(), Component.literal(phaseName(phase)), colorFor(profile.phases.get(phase).color()), BossEvent.BossBarOverlay.PROGRESS);
		bar.setProgress(1.0f);
	}

	@Override
	public boolean holdsDeath(BossContext cx, DamageSource source) {
		if (!loaded || phase + 1 >= phasesCount()) return false;
		String type = BossUtil.damageTypeId(source);
		if ("minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type)) return false;
		LivingEntity entity = cx.entity();
		phase++;
		state = State.RISING;
		stateTicks = 40;
		runner = null;
		enraged = false;
		eyeWindow = 0;
		entity.setHealth(entity.getMaxHealth());
		if ("creaking".equals(profile.trait)) entity.removeEffect(MobEffects.RESISTANCE);
		entity.removeTag("just_another_bosses.phase_" + phase);
		entity.addTag("just_another_bosses.phase_" + (phase + 1));
		setPhaseName(entity, phase);
		if (bar != null) {
			bar.setName(Component.literal(phaseName(phase)));
			bar.setColor(colorFor(profile.phases.get(phase).color()));
		}
		if (entity instanceof Mob mob) setAi(mob, false);
		if (scaling != null) {
			scaling.refresh();
			scaling.tick(cx, currentPhaseShare());
		}
		Vec3 pos = entity.position();
		ProfileFx.circle(cx.level(), pos, 5.0, profile.colorLock);
		cx.level().sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y + 1, pos.z, 1, 0, 0, 0, 0);
		ProfileFx.sound(cx.level(), pos.x, pos.y, pos.z, "minecraft:entity.wither.spawn", 3.0f, 0.7f);
		ProfileFx.sound(cx.level(), pos.x, pos.y, pos.z, profile.sound, 3.0f, 0.55f);
		for (ServerPlayer sp : cx.fighters(profile.reach)) {
			sp.sendSystemMessage(Component.literal("\u00a76" + phaseName(phase) + " rises."));
		}
		return true;
	}

	private double currentPhaseShare() {
		int n = phasesCount();
		double total = 0;
		for (PhaseSpec p : profile.phases) total += Math.max(0.001, p.healthPercent());
		double share = Math.max(0.001, profile.phases.get(Math.max(0, Math.min(phase, n - 1))).healthPercent()) / total;
		return Math.max(0.01, share);
	}

	private void finishAttack(BossContext cx, LivingEntity entity) {
		runner = null;
		if (entity instanceof Mob mob) setAi(mob, !profile.defuse);
		Values values = ProfileConfig.get(profile.name, cx.level());
		int recovery = (int) Math.round(values.ranged("boss.recovery_seconds", 1.5, 0.0, 30.0) * 20.0);
		if ("vex".equals(profile.trait)) recovery = 14;
		if ("guardian".equals(profile.trait)) recovery = Math.max(recovery, 20);
		recovery = Math.max(6, recovery);
		state = State.RECOVER;
		stateTicks = recovery;
		if ("guardian".equals(profile.trait) || "vex".equals(profile.trait)) eyeWindow = recovery;
	}

	private Move chooseMove(BossContext cx, LivingEntity entity, float frac, Values values) {
		List<Integer> pool = new ArrayList<>();
		if (profile.phase1Pool.length > 0 && phasesCount() > 1 && phase == 0) {
			for (int i : profile.phase1Pool) if (i >= 0 && i < profile.moves.size()) pool.add(i);
		}
		if (pool.isEmpty()) {
			if (profile.halfPool.length > 0 && phase == 0 && frac > 0.5f) {
				for (int i : profile.halfPool) if (i >= 0 && i < profile.moves.size()) pool.add(i);
			} else {
				for (int i = 0; i < profile.moves.size(); i++) pool.add(i);
			}
		}
		if (pool.isEmpty()) return null;
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			Move m = profile.moves.get(pool.get(i));
			double w = values.ranged(m.section + ".weight", m.weight, 0.0, 100.0);
			if (pool.get(i) == lastMove && pool.size() > 1) w *= 0.35;
			weights[i] = Math.max(0.0001, w);
			total += weights[i];
		}
		double roll = rng.nextDouble() * total;
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll <= 0) return profile.moves.get(pool.get(i));
		}
		return profile.moves.get(pool.get(pool.size() - 1));
	}

	private int nextCooldown(Values v) {
		int min = (int) Math.round(v.ranged("boss.min_cooldown_seconds", 1.5, 0.0, 120.0) * 20.0);
		int max = (int) Math.round(v.ranged("boss.max_cooldown_seconds", 6.0, 0.0, 120.0) * 20.0);
		double chainChance = v.ranged("boss.chain_chance", 0.35, 0.0, 1.0);
		int chainMax = (int) Math.round(v.ranged("boss.chain_max_seconds", 1.0, 0.0, 30.0) * 20.0);
		int maxChain = v.count("boss.max_chain", 2, 0, 10);
		if (chained < maxChain && rng.nextDouble() < chainChance) {
			chained++;
			return (int) Math.round(rng.nextDouble() * chainMax) + 5;
		}
		chained = 0;
		double lo = Math.min(min, max);
		double hi = Math.max(min, max);
		double p = (rng.nextDouble() + rng.nextDouble()) * 0.5;
		double rate = 1.0;
		if (phasesCount() > 1 && phase == 0) {
			rate = v.ranged("boss.phase1_rate", 0.75, 0.1, 4.0);
		} else if (v.has("boss.cadence_rate_below")) {
			rate = v.ranged("boss.cadence_rate_below", 1.0, 0.1, 4.0);
		} else if (v.has("boss.cadence_rate_above") && v.ranged("boss.cadence_rate_below", 1.0, 0.1, 4.0) <= 1.0) {
			rate = v.ranged("boss.cadence_rate_above", 0.85, 0.1, 4.0);
		}
		if (enraged) rate = Math.max(rate, v.ranged("boss.enraged_rate", 1.25, 0.1, 4.0));
		return Math.max(20, (int) Math.round((lo + (hi - lo) * p) / Math.max(0.01, rate)));
	}

	@Override
	public boolean shields(BossContext cx) {
		if (!loaded) return true;
		if (state == State.RISING) return true;
		String trait = profile.trait;
		if ("guardian".equals(trait)) {
			return eyeWindow <= 0;
		}
		if ("vex".equals(trait)) {
			return state != State.RECOVER && eyeWindow <= 0;
		}
		return false;
	}

	@Override
	public void cleanUp(BossContext cx) {
		LivingEntity entity = cx.entity();
		removeBar();
		MoveRunnerState.cleanup(entity.getId());
		HealthTracker.clear(entity.getId());
		if (!loaded) return;
		if (!entity.isAlive() && phase + 1 >= phasesCount()) {
			try {
				var entry = com.goodday360.justanotherbosses.core.Advancements.byKey(profile.name);
				if (entry != null) {
					com.goodday360.justanotherbosses.core.Advancements.grant(cx.server(), entity, profile.reach, entry);
				}
			} catch (Throwable ignored) {
			}
		}
		restoreAttribute(entity, Attributes.MAX_HEALTH, origMaxHealth);
		restoreAttribute(entity, Attributes.ARMOR, origArmor);
		restoreAttribute(entity, Attributes.ARMOR_TOUGHNESS, origToughness);
		restoreAttribute(entity, Attributes.KNOCKBACK_RESISTANCE, origKnockback);
		restoreAttribute(entity, Attributes.ATTACK_DAMAGE, origAttack);
		entity.removeEffect(MobEffects.FIRE_RESISTANCE);
		entity.removeEffect(MobEffects.RESISTANCE);
		if (entity instanceof Mob mob) mob.setNoAi(false);
		if (gravityChanged) entity.setNoGravity(false);
		pausedByUs = false;
		scaling = null;
	}

	private void removeBar() {
		if (bar != null) {
			bar.removeAllPlayers();
			bar.setVisible(false);
			bar = null;
		}
		barPlayers.clear();
	}

	private void updateBar(BossContext cx, LivingEntity entity) {
		if (bar == null) return;
		float frac = entity.getMaxHealth() <= 0 ? 0 : Math.max(0, Math.min(1, entity.getHealth() / entity.getMaxHealth()));
		bar.setProgress(frac);
		pollIn--;
		if (pollIn > 0) return;
		pollIn = 10;
		Set<UUID> want = new HashSet<>();
		for (ServerPlayer sp : cx.level().players()) {
			if (sp.isAlive() && sp.distanceToSqr(entity) <= (profile.reach + 16) * (profile.reach + 16)) {
				want.add(sp.getUUID());
				if (barPlayers.add(sp.getUUID())) bar.addPlayer(sp);
			}
		}
		for (UUID id : new ArrayList<>(barPlayers)) {
			if (!want.contains(id)) {
				barPlayers.remove(id);
				for (ServerPlayer sp : cx.level().players()) if (sp.getUUID().equals(id)) bar.removePlayer(sp);
			}
		}
	}

	private void updateScaling(BossContext cx, LivingEntity entity, Values values) {
		settingsIn--;
		if (settingsIn > 0) return;
		settingsIn = 20;
		// Below-half armor.
		double below = values.ranged("boss.armor_below_health", defaultArmorBelow(), 0.0, 1.0);
		double bonus = values.ranged("boss.armor", 12.0, 0.0, 30.0);
		double bonusTough = values.ranged("boss.armor_toughness", 6.0, 0.0, 20.0);
		float frac = entity.getMaxHealth() <= 0 ? 0 : entity.getHealth() / entity.getMaxHealth();
		boolean wear = below > 0.0 && frac <= below;
		if (wear != armorWorn) {
			armorWorn = wear;
			AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
			AttributeInstance tough = entity.getAttribute(Attributes.ARMOR_TOUGHNESS);
			if (armor != null) armor.setBaseValue(armorBase(entity, values) + (wear ? bonus : 0));
			if (tough != null) tough.setBaseValue(toughBase(entity, values) + (wear ? bonusTough : 0));
			ProfileFx.sound(cx.level(), entity.getX(), entity.getY(), entity.getZ(), "minecraft:item.armor.equip_netherite", 2.0f, 0.6f);
		}
	}

	private double defaultArmorBelow() {
		return switch (profile.name) {
			case "husk", "copper_golem", "snow_golem", "iron_golem", "piglin_brute" -> 0.5;
			default -> 0.0;
		};
	}

	private void applyAttributes(LivingEntity entity, Values v) {
		double armor = v.ranged("boss.base_armor", v.ranged("body.base_armor", profile.baseArmor, 0, 60), 0, 60);
		double tough = v.ranged("boss.base_toughness", v.ranged("body.base_toughness", profile.baseToughness, 0, 40), 0, 40);
		double knockback = v.ranged("boss.knockback_resistance", v.ranged("body.knockback_resistance", profile.knockback, 0, 1), 0, 1);
		double melee = v.ranged("body.melee_damage", v.ranged("boss.melee_damage", profile.meleeDamage, 0, 200), 0, 200);
		setBase(entity, Attributes.ARMOR, Math.min(30.0, armor + (armor < 8.0 ? 7.0 : 4.0)));
		setBase(entity, Attributes.ARMOR_TOUGHNESS, Math.min(20.0, tough + (tough < 4.0 ? 3.0 : 2.0)));
		setBase(entity, Attributes.KNOCKBACK_RESISTANCE, knockback);
		setBase(entity, Attributes.ATTACK_DAMAGE, melee);
		if (profile.fireResistant || profile.undead) {
			entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false, false));
		}
	}

	private double armorBase(LivingEntity entity, Values v) {
		double armor = v.ranged("boss.base_armor", v.ranged("body.base_armor", profile.baseArmor, 0, 60), 0, 60);
		return Math.min(30.0, armor + (armor < 8.0 ? 7.0 : 4.0));
	}

	private double toughBase(LivingEntity entity, Values v) {
		double tough = v.ranged("boss.base_toughness", v.ranged("body.base_toughness", profile.baseToughness, 0, 40), 0, 40);
		return Math.min(20.0, tough + (tough < 4.0 ? 3.0 : 2.0));
	}

	private void transitionNameColor() {
	}

	private void setPhaseName(LivingEntity entity, int phaseIndex) {
		entity.setCustomName(Component.literal(phaseName(phaseIndex)));
		entity.setCustomNameVisible(true);
	}

	private String phaseName(int index) {
		if (profile.phases.isEmpty()) return profile.title;
		int i = Math.max(0, Math.min(index, profile.phases.size() - 1));
		String n = profile.phases.get(i).name();
		return n == null || n.isEmpty() ? profile.title : n;
	}

	private int phasesCount() {
		return Math.max(1, profile.phases.size());
	}

	private int phaseForFractionUnused(float frac) {
		return 0;
	}

	private void updateWatcher(BossContext cx, LivingEntity entity) {
		boolean seen = false;
		Vec3 eye = entity.getEyePosition();
		for (ServerPlayer sp : cx.level().players()) {
			if (sp.isCreative() || sp.isSpectator() || !sp.isAlive()) continue;
			if (sp.distanceToSqr(entity) > 24 * 24) continue;
			Vec3 to = eye.subtract(sp.getEyePosition());
			double len = to.length();
			if (len < 0.1) continue;
			Vec3 look = sp.getViewVector(1.0f);
			if (look.dot(to.scale(1.0 / len)) > Math.cos(Math.toRadians(25)) && entity.hasLineOfSight(sp)) {
				seen = true;
				break;
			}
		}
		watched = seen;
		if (seen) {
			entity.removeEffect(MobEffects.RESISTANCE);
		} else {
			entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 1, false, false, false));
		}
	}

	private void suppressCreeper(LivingEntity entity) {
		if (entity instanceof net.minecraft.world.entity.monster.Creeper creeper) {
			creeper.setSwellDir(-1);
		}
	}

	private void setAi(Mob mob, boolean paused) {
		if (paused) {
			if (!mob.isNoAi()) {
				mob.setNoAi(true);
				pausedByUs = true;
			}
		} else {
			if (pausedByUs || mob.isNoAi()) {
				mob.setNoAi(false);
				pausedByUs = false;
			}
		}
	}

	private void steerIdle(BossContext cx, LivingEntity entity, LivingEntity target) {
		if (profile.defuse || (profile.trait != null && !profile.trait.isEmpty())) {
			// Alter ego traits (and the Creeper's suppressed fuse) use direct movement so vanilla AI
			// cannot override the staging.
		}
		if (target == null || !target.isAlive()) return;
		Vec3 pos = entity.position();
		Vec3 tp = target.position();
		double dist = ProfileFx.dist2D(pos, tp);
		if (dist < 2.6) return;
		if (profile.defuse) setAi((Mob) entity, true);
		Vec3 dir = ProfileFx.flatDir(pos, tp);
		boolean flying = profile.kind.equals("minecraft:ghast") || profile.kind.equals("minecraft:phantom")
				|| profile.kind.equals("minecraft:breeze") || profile.kind.equals("minecraft:vex");
		if (flying) {
			Vec3 full = target.getEyePosition().subtract(entity.getEyePosition());
			double len = full.length();
			if (len > 0.1) {
				Vec3 n = full.scale(1.0 / len);
				entity.setDeltaMovement(n.x * 0.18, n.y * 0.12, n.z * 0.18);
			}
		} else if (entity.onGround() || profile.defuse) {
			double speed = profile.defuse ? 0.16 : 0.22;
			entity.setDeltaMovement(dir.x * speed, entity.getDeltaMovement().y, dir.z * speed);
		}
	}

	private void face(LivingEntity entity, LivingEntity target) {
		Vec3 d = target.position().subtract(entity.position());
		float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
		entity.setYRot(yaw);
		entity.setYHeadRot(yaw);
		entity.setYBodyRot(yaw);
	}

	private static double baseOf(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr) {
		AttributeInstance inst = entity.getAttribute(attr);
		return inst == null ? 0 : inst.getBaseValue();
	}

	private static void setBase(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
		AttributeInstance inst = entity.getAttribute(attr);
		if (inst != null) inst.setBaseValue(value);
	}

	private static void restoreAttribute(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
		AttributeInstance inst = entity.getAttribute(attr);
		if (inst != null) inst.setBaseValue(value);
	}

	private static BossEvent.BossBarColor colorFor(String name) {
		if (name == null) return BossEvent.BossBarColor.RED;
		return switch (name.toLowerCase()) {
			case "yellow" -> BossEvent.BossBarColor.YELLOW;
			case "blue" -> BossEvent.BossBarColor.BLUE;
			case "green" -> BossEvent.BossBarColor.GREEN;
			case "purple" -> BossEvent.BossBarColor.PURPLE;
			case "white" -> BossEvent.BossBarColor.WHITE;
			case "pink" -> BossEvent.BossBarColor.PINK;
			default -> BossEvent.BossBarColor.RED;
		};
	}

	private static boolean specializedUnused(String kind) {
		return false;
	}

	private static void playSoundAt(BossContext cx, double x, double y, double z, String id, float vol, float pitch) {
		ProfileFx.sound(cx.level(), x, y, z, id, vol, pitch);
	}
}
