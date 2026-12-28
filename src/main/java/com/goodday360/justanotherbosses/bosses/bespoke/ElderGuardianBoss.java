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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Elder Guardian: Ancient Guardian. Curse pylons, beam cross, tide push, pressure, whirlpool, sweep. */
public final class ElderGuardianBoss implements BossBrain {
	private static final String NAME = "elder_guardian";
	private static final double REACH = 40.0;
	private static final String PHASE_TAG = "just_another_bosses.elder_phase";
	private static final int FIRST_COOLDOWN = 60;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Ancient Guardian", BossEvent.BossBarColor.BLUE);
	private final Set<UUID> helpers = new HashSet<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int rising = -1;
	private int lastMove = -1;
	private int sizeIn;
	private boolean invulnerable;
	private boolean aiPaused;
	private int dazed;
	private boolean pylonCooldown;
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origTough;
	private double origAttack;

	public ElderGuardianBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private interface Move {
		boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng);

		default int daze() {
			return 0;
		}

		default void cleanUp(BossContext cx, ElderGuardianBoss boss) {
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

		if (rising >= 0) {
			pause(mob, true);
			riseTick(cx, mob);
			updateBar(cx);
			return;
		}
		if (e.getHealth() <= 0) {
			if (phase == 0) {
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
		if (phase == 0 && e.getHealth() <= e.getMaxHealth() * 0.08) {
			beginRise(cx, mob);
			return;
		}
		if (dazed > 0) {
			pause(mob, true);
			dazed--;
			BespokeUtil.particles(level, ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight(), e.getZ(), 4, 0.4, 0.3, 0.4, 0.02);
			if (dazed == 0) cooldown = 20;
			updateBar(cx);
			return;
		}

		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				int dz = attack.daze();
				attack.cleanUp(cx, this);
				attack = null;
				recover = 20;
				if (dz > 0) dazed = dz;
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
		origScale = BespokeUtil.attr(e, Attributes.SCALE, 1);
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 11);
		origTough = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 5);
		origAttack = BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 8);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		BespokeUtil.setScale(e, 5.6);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 11.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 5.0);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		if (phase == 1) e.addTag(PHASE_TAG + "_1");
		if (!e.entityTags().contains("just_another_bosses.elder_greeted")) {
			e.addTag("just_another_bosses.elder_greeted");
			BespokeUtil.chat(cx, REACH, "The deep dark's warden wakes. Something older than the hall stirs.");
		}
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 12.0, false, false, 80.0, players, REACH);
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
		double rate = phase == 1 ? 1.0 + cfg.d("boss", "phase_2_attack_rate", 25.0) / 100.0 : 1.0;
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		cadenceState = c.next(rng, cfg, rate);
		return cadenceState.ticks();
	}

	private void beginRise(BossContext cx, Mob mob) {
		rising = 0;
		attack = null;
		recover = 0;
		pause(mob, true);
		setInvulnerable(cx, true);
		LivingEntity e = cx.entity();
		e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.08)));
		bar.hide(cx);
		BespokeUtil.chat(cx, REACH, "The Ancient Guardian sinks into the dark... and rises again.");
		BespokeUtil.sound(cx.level(), e, SoundEvents.ELDER_GUARDIAN_CURSE, 4f, 0.6f);
	}

	private void riseTick(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = rising++;
		int delay = 100;
		if (t < delay) {
			if (t % 12 == 0) BespokeUtil.particles(level, ParticleTypes.BUBBLE, e.getX(), e.getY() + 1, e.getZ(), 20, 1.5, 1.0, 1.5, 0.04);
			return;
		}
		int rt = t - delay;
		BespokeUtil.ring(level, e.position(), 5.0, 36, 0x2C6E8F, false);
		BespokeUtil.particles(level, ParticleTypes.BUBBLE, e.getX(), e.getY() + 1, e.getZ(), 10, 1.5, 1.2, 1.5, 0.05);
		if (rt >= 50) {
			rising = -1;
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
			BespokeUtil.sound(level, e, SoundEvents.ELDER_GUARDIAN_AMBIENT, 4f, 0.6f);
			BespokeUtil.sound(level, e, SoundEvents.ELDER_GUARDIAN_CURSE, 4f, 0.7f);
			BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 2, 0.5, 0.5, 0.5, 0);
			BespokeUtil.chat(cx, REACH, "The Ancient Guardian rises anew.");
		}
	}

	private void died(BossContext cx) {
		dead = true;
		if (attack != null) {
			attack = null;
		}
		cleanHelpers(cx);
		bar.removeAll();
		BespokeUtil.chat(cx, REACH, "The deep sea's oldest watcher falls still.");
		LivingEntity e = cx.entity();
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		double frac = e.getHealth() / e.getMaxHealth();
		boolean enraged = frac <= 0.5;
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		if (!pylonCooldown) { moves.add(0); weights.add(1.0); }
		moves.add(1); weights.add(1.0); // beam cross
		if (phase == 1) { moves.add(2); weights.add(1.0); moves.add(3); weights.add(1.0); }
		if (phase == 1 && enraged) { moves.add(4); weights.add(1.0); moves.add(5); weights.add(1.0); }
		while (!moves.isEmpty()) {
			double total = 0;
			for (int i = 0; i < weights.size(); i++) {
				if (moves.get(i) == lastMove) weights.set(i, weights.get(i) * 0.4);
				total += weights.get(i);
			}
			double roll = rng.nextDouble() * total;
			int idx = 0;
			for (int i = 0; i < weights.size(); i++) {
				roll -= weights.get(i);
				if (roll < 0) { idx = i; break; }
			}
			int kind = moves.remove(idx);
			weights.remove(idx);
			Move m = switch (kind) {
				case 0 -> new CurseMove(cx, cfg, this);
				case 1 -> new BeamCrossMove(cx, cfg, rng);
				case 2 -> new TidePushMove(cx, cfg);
				case 3 -> new PressureMove(cx, cfg, rng);
				case 4 -> new WhirlpoolMove(cx, cfg);
				default -> new SweepMove(cx, cfg, rng);
			};
			if (kind == 0) pylonCooldown = true;
			lastMove = kind;
			BespokeUtil.sound(cx.level(), e, SoundEvents.ELDER_GUARDIAN_AMBIENT, 3f, 0.7f);
			return m;
		}
		return null;
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.BLUE : BossEvent.BossBarColor.PURPLE;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), "Ancient Guardian", col, rising < 0);
	}

	private void cleanHelpers(BossContext cx) {
		for (UUID id : new ArrayList<>(helpers)) {
			Entity en = find(cx.level(), id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
	}

	private static Entity find(ServerLevel level, UUID id, Vec3 around) {
		if (around == null) around = Vec3.ZERO;
		var box = new net.minecraft.world.phys.AABB(around.x - 64, around.y - 48, around.z - 64, around.x + 64, around.y + 64, around.z + 64);
		for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
		return null;
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		e.removeEffect(MobEffects.DARKNESS);
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising >= 0;
	}

	private static final class CurseMove implements Move {
		final int plant, channel, hallRadius, darkness, fatigue, broken;
		final double healPercent;
		final List<UUID> pylons = new ArrayList<>();
		final List<Vec3> positions = new ArrayList<>();
		int tick;
		int healClock;
		int dazeResult;

		CurseMove(BossContext cx, BespokeConfig cfg, ElderGuardianBoss boss) {
			plant = Math.max(1, cfg.i("hall_curse", "plant_ticks", 18));
			channel = (int) Math.round(cfg.d("hall_curse", "channel_seconds", 6.5) * 20);
			hallRadius = (int) Math.round(cfg.d("hall_curse", "hall_radius", 34.0));
			darkness = (int) Math.round(cfg.d("hall_curse", "curse_darkness_seconds", 3.5) * 20);
			fatigue = (int) Math.round(cfg.d("hall_curse", "curse_fatigue_seconds", 2.5) * 20);
			broken = (int) Math.round(cfg.d("hall_curse", "broken_seconds", 2.0) * 20);
			healPercent = cfg.d("hall_curse", "heal_percent_per_second", 1.5) / 100.0;
			int count = Math.max(1, cfg.i("hall_curse", "pylons", 3));
			double ring = cfg.d("hall_curse", "pylon_ring", 7.5);
			Vec3 c = cx.position();
			for (int i = 0; i < count; i++) {
				double a = i * Math.PI * 2 / count;
				Vec3 at = BespokeUtil.groundBelow(cx.level(), c.add(Math.cos(a) * ring, 0, Math.sin(a) * ring), 4, 20);
				positions.add(at);
			}
		}

		@Override
		public boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			tick++;
			if (tick <= plant) {
				for (Vec3 at : positions) {
					BespokeUtil.particles(level, ParticleTypes.BUBBLE, at.x, at.y + 0.3, at.z, 3, 0.3, 0.4, 0.3, 0.02);
				}
				if (tick == plant) plantPylons(cx, boss);
				return false;
			}
			int live = 0;
			for (UUID id : new ArrayList<>(pylons)) {
				Entity en = find(level, id, e.position());
				if (en instanceof LivingEntity le && le.isAlive()) {
					live++;
				} else {
					if (en != null) en.discard();
					pylons.remove(id);
					boss.helpers.remove(id);
				}
			}
			if (live == 0) {
				// Every pylon broken: curse lifts and it reels.
				boss.pylonCooldown = false;
				dazeResult = broken;
				BespokeUtil.sound(level, e, SoundEvents.BEACON_DEACTIVATE, 4f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.ELDER_GUARDIAN_HURT, 4f, 0.6f);
				BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 1, 0, 0, 0, 0);
				return true;
			}
			// Curse pulses.
			if (tick % 20 == 0) {
				for (ServerPlayer p : cx.fighters(hallRadius)) {
					p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, Math.max(20, darkness), 0, false, true, true));
					p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, Math.max(20, fatigue), 0, false, true, true));
				}
				double heal = healPercent;
				e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + (float) (e.getMaxHealth() * heal * Math.min(3, live))));
				BespokeUtil.sound(level, e, SoundEvents.ELDER_GUARDIAN_AMBIENT, 3f, 0.7f);
			}
			if (tick % 5 == 0) {
				for (UUID id : pylons) {
					Entity en = find(level, id, e.position());
					if (en != null) {
						BespokeUtil.ring(level, en.position().add(0, -0.9, 0), 1.2, 10, 0x2C6E8F, false);
						BespokeUtil.particles(level, ParticleTypes.BUBBLE, en.getX(), en.getY() + 1, en.getZ(), 2, 0.2, 0.4, 0.2, 0.02);
					}
				}
			}
			if (tick >= plant + channel) {
				// Unchanneled: scatters remaining pylons, no daze.
				for (UUID id : pylons) {
					Entity en = find(level, id, e.position());
					if (en != null) en.discard();
				}
				pylons.clear();
				boss.pylonCooldown = false;
				return true;
			}
			return false;
		}

		private void plantPylons(BossContext cx, ElderGuardianBoss boss) {
			ServerLevel level = cx.level();
			for (Vec3 at : positions) {
				ArmorStand stand = (ArmorStand) EntityTypes.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
				if (stand == null) continue;
				BespokeUtil.tagHelper(stand);
				stand.setPos(at.x, at.y + 0.1, at.z);
				stand.setNoGravity(true);
				stand.setGlowingTag(true);
				stand.setCustomName(net.minecraft.network.chat.Component.literal("Prismarine Pylon"));
				stand.setCustomNameVisible(true);
				stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PRISMARINE_BRICKS));
				BespokeUtil.setMaxHealth(stand, 20.0);
				stand.setHealth(20.0f);
				level.addFreshEntity(stand);
				boss.helpers.add(stand.getUUID());
				pylons.add(stand.getUUID());
				BespokeUtil.particles(level, ParticleTypes.BUBBLE, at.x, at.y + 1, at.z, 20, 0.4, 1.0, 0.4, 0.05);
			}
			BespokeUtil.sound(level, cx.entity(), SoundEvents.ELDER_GUARDIAN_CURSE, 4f, 0.7f);
		}

		@Override
		public int daze() {
			return dazeResult;
		}

		@Override
		public void cleanUp(BossContext cx, ElderGuardianBoss boss) {
			for (UUID id : pylons) {
				Entity en = find(cx.level(), id, cx.position());
				if (en != null) en.discard();
			}
			pylons.clear();
		}
	}

	private static final class BeamCrossMove implements Move {
		final double length, halfWidth;
		final float damage, edge;
		final int charge;
		Vec3 center;
		double angle;
		int tick;

		BeamCrossMove(BossContext cx, BespokeConfig cfg, Random rng) {
			length = cfg.d("beam_cross", "length", 17.0);
			halfWidth = cfg.d("beam_cross", "half_width", 1.4);
			damage = (float) cfg.d("beam_cross", "damage", 12.0);
			edge = (float) cfg.d("beam_cross", "edge_share", 0.6);
			charge = Math.max(1, (int) Math.round(cfg.d("beam_cross", "charge_seconds", 1.1) * 20));
			center = cx.position();
			LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
			angle = t != null ? Math.atan2(t.getZ() - center.z, t.getX() - center.x) : rng.nextDouble() * Math.PI * 2;
		}

		@Override
		public boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng) {
			ServerLevel level = cx.level();
			boolean locked = tick + 8 >= charge && tick < charge;
			draw(level, locked, tick >= charge);
			if (tick == charge) {
				Vec3 dx = new Vec3(Math.cos(angle), 0, Math.sin(angle));
				Vec3 dz = new Vec3(-dx.z, 0, dx.x);
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					Vec3 rel = v.position().subtract(center);
					double along1 = Math.abs(rel.x * dx.x + rel.z * dx.z);
					double side1 = Math.abs(rel.x * dx.z + rel.z * dx.z * 0 + rel.x * 0); // recomputed below
					double perp1 = Math.abs(rel.x * (-dx.z) + rel.z * dx.x);
					double along2 = Math.abs(rel.x * dz.x + rel.z * dz.z);
					double perp2 = Math.abs(rel.x * (-dz.z) + rel.z * dz.x);
					boolean on1 = perp1 <= halfWidth && along1 <= length;
					boolean on2 = perp2 <= halfWidth && along2 <= length;
					if ((on1 || on2) && Math.abs(v.getY() - center.y) <= 6.0) {
						double d = Math.max(along1, along2);
						if (!on1) d = along2;
						if (!on2) d = along1;
						float dmg = (float) (damage * (1.0 - (1.0 - edge) * Math.min(1.0, d / length)));
						BespokeUtil.soul(cx, v, dmg, center, 0.4, 0.1, false);
					}
				}
				BespokeUtil.sound(level, cx.entity(), SoundEvents.ELDER_GUARDIAN_AMBIENT, 4f, 0.8f);
				BespokeUtil.sound(level, cx.entity(), SoundEvents.GENERIC_EXPLODE, 3f, 1.2f);
			}
			tick++;
			return tick > charge + 12;
		}

		private void draw(ServerLevel level, boolean locked, boolean fire) {
			Vec3 dx = new Vec3(Math.cos(angle), 0, Math.sin(angle));
			Vec3 dz = new Vec3(-dx.z, 0, dx.x);
			BespokeUtil.strip(level, center, dx, length, halfWidth, 0x2C6E8F, locked);
			BespokeUtil.strip(level, center, new Vec3(-dx.x, 0, -dx.z), length, halfWidth, 0x2C6E8F, locked);
			BespokeUtil.strip(level, center, dz, length, halfWidth, 0x2C6E8F, locked);
			BespokeUtil.strip(level, center, new Vec3(-dz.x, 0, -dz.z), length, halfWidth, 0x2C6E8F, locked);
		}
	}

	private static final class TidePushMove implements Move {
		final double radius;
		final float damage, edge;
		final double push, lift;
		final int charge;
		Vec3 center;
		int tick;

		TidePushMove(BossContext cx, BespokeConfig cfg) {
			radius = cfg.d("tide_push", "radius", 11.0);
			damage = (float) cfg.d("tide_push", "damage", 11.0);
			edge = (float) cfg.d("tide_push", "edge_share", 0.5);
			push = cfg.d("tide_push", "push", 1.5);
			lift = cfg.d("tide_push", "lift", 0.45);
			charge = Math.max(1, (int) Math.round(cfg.d("tide_push", "windup_seconds", 1.0) * 20));
			center = cx.position();
		}

		@Override
		public boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng) {
			ServerLevel level = cx.level();
			center = cx.position();
			boolean locked = tick + 7 >= charge && tick < charge;
			BespokeUtil.disc(level, center, radius, 0x2C6E8F, locked);
			if (tick % 5 == 0) BespokeUtil.particles(level, ParticleTypes.BUBBLE, center.x, center.y + 0.5, center.z, 8, radius * 0.4, 0.4, radius * 0.4, 0.03);
			if (tick == charge) {
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(center).horizontalDistance();
					if (d <= radius && Math.abs(v.getY() - center.y) <= 6.0) {
						float dmg = (float) (damage * (1.0 - (1.0 - edge) * Math.min(1.0, d / radius)));
						BespokeUtil.physical(cx, v, dmg, center, push, lift, true);
					}
				}
				BespokeUtil.sound(level, cx.entity(), SoundEvents.GENERIC_SPLASH, 4f, 0.8f);
				BespokeUtil.particles(level, ParticleTypes.GUST_EMITTER_LARGE, center.x, center.y + 0.5, center.z, 1, 0, 0, 0, 0);
			}
			tick++;
			return tick > charge + 10;
		}
	}

	private static final class PressureMove implements Move {
		final double radius, safeRadius, safeDistance;
		final float damage;
		final int charge;
		final Vec3 center;
		final Vec3 pocket;
		int tick;

		PressureMove(BossContext cx, BespokeConfig cfg, Random rng) {
			radius = cfg.d("deep_pressure", "radius", 11.5);
			safeRadius = cfg.d("deep_pressure", "safe_radius", 3.0);
			safeDistance = cfg.d("deep_pressure", "safe_distance", 5.5);
			damage = (float) cfg.d("deep_pressure", "damage", 12.0);
			charge = Math.max(1, (int) Math.round(cfg.d("deep_pressure", "windup_seconds", 1.3) * 20));
			center = cx.position();
			double a = rng.nextDouble() * Math.PI * 2;
			pocket = center.add(Math.cos(a) * safeDistance, 0, Math.sin(a) * safeDistance);
		}

		@Override
		public boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng) {
			ServerLevel level = cx.level();
			boolean locked = tick + 8 >= charge && tick < charge;
			BespokeUtil.disc(level, center, radius, 0x2C6E8F, locked);
			BespokeUtil.disc(level, pocket, safeRadius, 0x8FFFD0, false);
			if (tick == charge) {
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(center).horizontalDistance();
					double pd = v.position().subtract(pocket).horizontalDistance();
					if (d <= radius && pd > safeRadius && Math.abs(v.getY() - center.y) <= 6.0) {
						BespokeUtil.soul(cx, v, damage, center, 0.3, 0.1, false);
					}
				}
				BespokeUtil.sound(level, cx.entity(), SoundEvents.GENERIC_SPLASH, 4f, 0.6f);
				BespokeUtil.sound(level, cx.entity(), SoundEvents.CONDUIT_DEACTIVATE, 3f, 0.7f);
			}
			tick++;
			return tick > charge + 12;
		}
	}

	private static final class WhirlpoolMove implements Move {
		final double radius, pull;
		final float pulseDamage;
		final int fuse, duration, pulse;
		final Vec3 center;
		int tick;
		int pulseClock;

		WhirlpoolMove(BossContext cx, BespokeConfig cfg) {
			radius = cfg.d("whirlpool", "radius", 5.7);
			pull = cfg.d("whirlpool", "pull", 0.16);
			pulseDamage = (float) cfg.d("whirlpool", "pulse_damage", 3.5);
			fuse = (int) Math.round(cfg.d("whirlpool", "fuse_seconds", 0.8) * 20);
			duration = (int) Math.round(cfg.d("whirlpool", "duration_seconds", 3.0) * 20);
			pulse = Math.max(4, (int) Math.round(cfg.d("whirlpool", "pulse_seconds", 0.8) * 20));
			center = cx.position();
		}

		@Override
		public boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng) {
			ServerLevel level = cx.level();
			int total = fuse + duration;
			if (tick < fuse) {
				BespokeUtil.disc(level, center, radius, 0x2C6E8F, tick + 8 >= fuse);
				BespokeUtil.particles(level, ParticleTypes.BUBBLE, center.x, center.y + 0.5, center.z, 4, radius * 0.3, 0.3, radius * 0.3, 0.02);
				tick++;
				return false;
			}
			int active = tick - fuse;
			BespokeUtil.ring(level, center, radius, 36, 0x2C6E8F, false);
			BespokeUtil.ring(level, center, radius * 0.55, 24, 0x2C6E8F, false);
			BespokeUtil.particles(level, ParticleTypes.BUBBLE, center.x, center.y + 0.5, center.z, 6, radius * 0.35, 0.5, radius * 0.35, 0.02);
			for (ServerPlayer p : cx.fighters(REACH)) {
				double d = p.position().subtract(center).horizontalDistance();
				if (d <= radius && Math.abs(p.getY() - center.y) <= 6.0 && d > 0.4) {
					Vec3 dir = center.subtract(p.position()).multiply(1, 0, 1).normalize().scale(pull);
					p.setDeltaMovement(p.getDeltaMovement().add(dir.x, 0.0, dir.z));
				}
			}
			if (--pulseClock <= 0) {
				pulseClock = pulse;
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(center).horizontalDistance();
					if (d <= radius && Math.abs(v.getY() - center.y) <= 6.0) {
						BespokeUtil.soul(cx, v, pulseDamage, center, 0.1, 0.0, false);
					}
				}
				BespokeUtil.sound(level, cx.entity(), SoundEvents.GUARDIAN_ATTACK, 2f, 0.8f);
			}
			tick++;
			return tick >= total;
		}
	}

	private static final class SweepMove implements Move {
		final double length, width, arc;
		final float damage, edge;
		final int charge, sweep;
		final Vec3 center;
		double baseAngle;
		int tick;
		final Set<UUID> hit = new HashSet<>();

		SweepMove(BossContext cx, BespokeConfig cfg, Random rng) {
			length = cfg.d("sweeping_beam", "length", 17.0);
			width = cfg.d("sweeping_beam", "width", 1.4);
			arc = Math.toRadians(cfg.d("sweeping_beam", "arc_degrees", 165.0));
			damage = (float) cfg.d("sweeping_beam", "damage", 11.0);
			edge = (float) cfg.d("sweeping_beam", "edge_share", 0.6);
			charge = Math.max(1, (int) Math.round(cfg.d("sweeping_beam", "charge_seconds", 0.5) * 20));
			sweep = Math.max(4, (int) Math.round(cfg.d("sweeping_beam", "sweep_seconds", 1.0) * 20));
			center = cx.position();
			LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
			baseAngle = t != null ? Math.atan2(t.getZ() - center.z, t.getX() - center.x) : rng.nextDouble() * Math.PI * 2;
		}

		@Override
		public boolean tick(BossContext cx, ElderGuardianBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (tick < charge) {
				BespokeUtil.arc(level, center, Math.cos(baseAngle), Math.sin(baseAngle), length, arc / 2, 0x2C6E8F, tick + 4 >= charge);
				tick++;
				return false;
			}
			int st = tick - charge;
			if (st <= sweep) {
				double p = st / (double) sweep;
				double a = baseAngle - arc / 2 + arc * p;
				double dx = Math.cos(a), dz = Math.sin(a);
				BespokeUtil.strip(level, center, new Vec3(dx, 0, dz), length, width, 0x8FFFD0, true);
				Vec3 perp = new Vec3(-dz, 0, dx);
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					if (hit.contains(v.getUUID())) continue;
					Vec3 rel = v.position().subtract(center);
					double along = rel.x * dx + rel.z * dz;
					double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
					if (along >= 0 && along <= length && side <= width + 0.4 && Math.abs(v.getY() - center.y) <= 6.0) {
						hit.add(v.getUUID());
						float dmg = (float) (damage * (1.0 - (1.0 - edge) * Math.min(1.0, along / length)));
						BespokeUtil.soul(cx, v, dmg, center, 0.2, 0.0, false);
					}
				}
				if (st % 4 == 0) BespokeUtil.sound(level, cx.entity(), SoundEvents.GUARDIAN_ATTACK, 2.5f, 0.9f);
				tick++;
				return false;
			}
			return true;
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && rising < 0;
	}
}
