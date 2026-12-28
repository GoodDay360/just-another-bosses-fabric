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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The Unyoked Ravager: shatterfloor pits, stomp, horn sweep, gore, roar and unstoppable charge. */
public final class RavagerBoss implements BossBrain {
	private static final String NAME = "ravager";
	private static final double REACH = 40.0;
	private static final String PHASE_TAG = "just_another_bosses.ravager_phase";
	private static final int FIRST_COOLDOWN = 50;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Unyoked Ravager", BossEvent.BossBarColor.YELLOW);
	private final List<Pit> pits = new ArrayList<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int rising = -1;
	private int dazed;
	private int lastMove = -1;
	private int sizeIn;
	private boolean invulnerable;
	private boolean aiPaused;
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origTough;
	private double origAttack;

	public RavagerBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private static final class Pit {
		final Vec3 pos;
		int left = 200;
		int pulse = 10;

		Pit(Vec3 pos) {
			this.pos = pos;
		}
	}

	private interface Move {
		boolean tick(BossContext cx, RavagerBoss boss, Random rng);

		default int daze() {
			return 0;
		}
	}

	private double bulk(BossContext cx) {
		return Math.max(0.6, Math.min(4.0, cx.entity().getBbHeight() / 1.95));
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
		if (phase == 0 && e.getHealth() <= e.getMaxHealth() * 0.08) {
			beginRise(cx, mob);
			return;
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		tickPits(cx);
		if (dazed > 0) {
			pause(mob, true);
			dazed--;
			BespokeUtil.particles(level, ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight(), e.getZ(), 4, 0.5, 0.3, 0.5, 0.02);
			if (dazed == 0) cooldown = 30;
			updateBar(cx);
			return;
		}
		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				int dz = attack.daze();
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
				if (BespokeUtil.nearestTarget(cx, REACH) != null) attack = chooseAttack(cx, e);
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
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 0);
		origTough = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		origAttack = BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 12);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		BespokeUtil.setScale(e, 2.05);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 13.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 6.0);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		if (phase == 1) e.addTag(PHASE_TAG + "_1");
		if (!e.entityTags().contains("just_another_bosses.ravager_greeted")) {
			e.addTag("just_another_bosses.ravager_greeted");
			BespokeUtil.chat(cx, REACH, "The Unyoked Ravager answers the call.");
		}
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 8.5, false, false, 100.0, players, REACH);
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
		BespokeUtil.chat(cx, REACH, "The Unyoked Ravager falls... and the ground splits as it rises.");
		BespokeUtil.sound(cx.level(), e, SoundEvents.RAVAGER_DEATH, 4f, 0.6f);
	}

	private void riseTick(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = rising++;
		if (t < 100) {
			if (t % 12 == 0) BespokeUtil.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 8, 1.2, 0.5, 1.2, 0.02);
			return;
		}
		int rt = t - 100;
		BespokeUtil.ring(level, e.position(), 4.5, 36, 0xB08A5A, false);
		if (rt >= 40) {
			rising = -1;
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
			BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ROAR, 4f, 0.7f);
			BespokeUtil.chat(cx, REACH, "The Unyoked Ravager rises, unbroken.");
		}
	}

	private void died(BossContext cx) {
		dead = true;
		pits.clear();
		bar.removeAll();
		LivingEntity e = cx.entity();
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, origAttack);
		BespokeUtil.chat(cx, REACH, "The Unyoked Ravager finally kneels.");
	}

	private void addPit(Vec3 at) {
		for (Pit p : pits) {
			if (p.pos.distanceToSqr(at) < 1.0) {
				p.left = 200;
				p.pulse = Math.max(p.pulse, 10);
				return;
			}
		}
		pits.add(new Pit(at));
	}

	private void tickPits(BossContext cx) {
		ServerLevel level = cx.level();
		pits.removeIf(p -> --p.left <= 0);
		for (Pit p : pits) {
			BespokeUtil.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, p.pos.x, p.pos.y + 0.15, p.pos.z, 1, 0.5, 0.1, 0.5, 0.01);
			BespokeUtil.particles(level, ParticleTypes.SMOKE, p.pos.x, p.pos.y + 0.2, p.pos.z, 1, 0.4, 0.1, 0.4, 0.01);
			if (--p.pulse <= 0) {
				p.pulse = 10;
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(p.pos).horizontalDistance();
					if (d <= 1.35 && Math.abs(v.getY() - p.pos.y) <= 3.0) {
						BespokeUtil.soul(cx, v, 3f, p.pos, 0.1, 0.0, false);
					}
				}
				BespokeUtil.sound(level, p.pos.x, p.pos.y, p.pos.z, SoundEvents.RAVAGER_STEP, 1.5f, 0.6f);
			}
		}
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		double frac = e.getHealth() / e.getMaxHealth();
		boolean enraged = frac <= 0.5;
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(1.0); // gore
		moves.add(1); weights.add(1.0); // stomp
		if (phase == 1) {
			moves.add(2); weights.add(1.0); // horn sweep
			moves.add(3); weights.add(1.0); // roar
			moves.add(4); weights.add(1.0); // charge
		}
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
			double k = bulk(cx);
			Move m = switch (kind) {
				case 0 -> new GoreMove(cx, cfg, rng, k);
				case 1 -> new StompMove(cx, cfg, rng, k, enraged, this);
				case 2 -> new SweepMove(cx, cfg, k, this);
				case 3 -> new RoarMove(cx, cfg, k);
				default -> new ChargeMove(cx, cfg, rng, this);
			};
			lastMove = kind;
			playCue(cx, kind);
			return m;
		}
		return null;
	}

	private void playCue(BossContext cx, int kind) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		BespokeUtil.sound(level, e, SoundEvents.RAVAGER_AMBIENT, 3f, 0.7f);
		switch (kind) {
			case 0 -> BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ATTACK, 3f, 0.7f);
			case 1 -> BespokeUtil.sound(level, e, SoundEvents.RAVAGER_STEP, 3f, 0.5f);
			case 2 -> BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ATTACK, 3f, 0.9f);
			case 3 -> BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ROAR, 3f, 0.8f);
			default -> {
				BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ROAR, 4f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.RAVAGER_STEP, 3f, 0.4f);
			}
		}
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), "The Unyoked Ravager", col, rising < 0);
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
		pits.clear();
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, origAttack);
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising >= 0;
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && rising < 0;
	}

	private static final class GoreMove implements Move {
		final double k, length, halfWidth;
		final float damage;
		final int wind = 20;
		int tick;
		Vec3 dir = new Vec3(1, 0, 0);
		Vec3 from;
		boolean lunging;
		int lungeT;
		int lungeMax = 8;
		Vec3 to;

		GoreMove(BossContext cx, BespokeConfig cfg, Random rng, double k) {
			this.k = k;
			this.length = 2.4 * k;
			this.halfWidth = 1.1 * k;
			this.damage = 16f;
			from = cx.position();
			aim(cx);
		}

		private void aim(BossContext cx) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			if (t != null) {
				Vec3 d = t.position().subtract(cx.position()).multiply(1, 0, 1);
				if (d.lengthSqr() > 0.01) dir = d.normalize();
			}
		}

		@Override
		public boolean tick(BossContext cx, RavagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			from = e.position();
			if (lunging) {
				lungeT++;
				double p = Math.min(1.0, lungeT / (double) lungeMax);
				Vec3 pos = from.add(to.subtract(from).scale(p));
				e.setPos(pos.x, pos.y, pos.z);
				if (lungeT == 1) {
					Vec3 perp = new Vec3(-dir.z, 0, dir.x);
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						Vec3 rel = v.position().subtract(from);
						double along = rel.x * dir.x + rel.z * dir.z;
						double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
						if (along >= -0.5 && along <= length + 1.0 && side <= halfWidth + 0.35 && Math.abs(v.getY() - from.y) <= 4.0) {
							BespokeUtil.physical(cx, v, damage, from, 0.7, 0.2, true);
						}
					}
					BespokeUtil.sound(level, from.x, from.y, from.z, SoundEvents.RAVAGER_ATTACK, 3f, 0.8f);
				}
				return p >= 1.0;
			}
			if (tick < wind - 6) aim(cx);
			BespokeUtil.strip(level, from, dir, length, halfWidth, 0xB08A5A, tick >= wind - 7);
			tick++;
			if (tick >= wind) {
				Vec3 d = dir.scale(length);
				to = new Vec3(from.x + d.x, from.y, from.z + d.z);
				lungeT = 0;
				lunging = true;
			}
			return false;
		}
	}

	private static final class StompMove implements Move {
		final double k, radius, tileRadius;
		final float damage;
		final boolean enraged;
		final RavagerBoss bossRef;
		final List<Vec3> tiles = new ArrayList<>();
		Vec3 center;
		int tick;
		int wind = 34;
		int kneel;

		StompMove(BossContext cx, BespokeConfig cfg, Random rng, double k, boolean enraged, RavagerBoss boss) {
			this.k = k;
			this.enraged = enraged;
			this.bossRef = boss;
			this.radius = 1.9 * k;
			this.tileRadius = 1.2 * k;
			this.damage = 16f;
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			Vec3 at = t != null ? t.position() : cx.position();
			center = BespokeUtil.groundBelow(cx.level(), at, 2, 16);
			int n = enraged ? 9 : 5;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / n;
				Vec3 p = center.add(Math.cos(a) * 2.2 * k, 0, Math.sin(a) * 2.2 * k);
				tiles.add(BespokeUtil.groundBelow(cx.level(), p, 2, 12));
			}
		}

		@Override
		public boolean tick(BossContext cx, RavagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (kneel > 0) return --kneel <= 0;
			boolean locked = tick >= wind - 8;
			BespokeUtil.disc(level, center, radius, 0xB08A5A, locked);
			for (Vec3 p : tiles) BespokeUtil.disc(level, p, tileRadius, 0x6B4F3A, locked);
			tick++;
			if (tick >= wind) {
				for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
					double d = v.position().subtract(center).horizontalDistance();
					if (d <= radius && Math.abs(v.getY() - center.y) <= 4.0) {
						float dmg = (float) (damage * (1.0 - 0.5 * Math.min(1.0, d / radius)));
						BespokeUtil.physical(cx, v, dmg, center, 1.2, 0.4, true);
					}
				}
				boss.addPit(center);
				for (Vec3 p : tiles) boss.addPit(p);
				BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, 3f, 0.6f);
				BespokeUtil.particles(level, ParticleTypes.EXPLOSION, center.x, center.y + 0.4, center.z, 1, 0, 0, 0, 0);
				kneel = 14;
			}
			return false;
		}
	}

	private static final class SweepMove implements Move {
		final double k, radius, halfAngle;
		final float damage;
		final RavagerBoss bossRef;
		final int wind = 22;
		int tick;
		Vec3 dir = new Vec3(1, 0, 0);
		int settle;

		SweepMove(BossContext cx, BespokeConfig cfg, double k, RavagerBoss boss) {
			this.k = k;
			this.bossRef = boss;
			this.radius = 2.8 * k;
			this.halfAngle = Math.toRadians(80);
			this.damage = 16f;
			aim(cx);
		}

		private void aim(BossContext cx) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			if (t != null) {
				Vec3 d = t.position().subtract(cx.position()).multiply(1, 0, 1);
				if (d.lengthSqr() > 0.01) dir = d.normalize();
			}
		}

		@Override
		public boolean tick(BossContext cx, RavagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			if (settle > 0) return --settle <= 0;
			Vec3 c = e.position();
			if (tick < wind - 7) aim(cx);
			BespokeUtil.arc(level, c, dir.x, dir.z, radius, halfAngle, 0xB08A5A, tick >= wind - 7);
			tick++;
			if (tick >= wind) {
				double base = Math.atan2(dir.z, dir.x);
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					Vec3 rel = v.position().subtract(c);
					double d = rel.horizontalDistance();
					if (d > radius || Math.abs(v.getY() - c.y) > 4.0) continue;
					double ang = Math.atan2(rel.z, rel.x);
					double diff = Math.abs(Math.atan2(Math.sin(ang - base), Math.cos(ang - base)));
					if (diff <= halfAngle) {
						BespokeUtil.physical(cx, v, damage, c, 1.2, 0.35, true);
						boss.addPit(BespokeUtil.groundBelow(level, v.position(), 2, 8));
					}
				}
				BespokeUtil.sound(level, c.x, c.y, c.z, SoundEvents.RAVAGER_ATTACK, 3f, 0.7f);
				settle = 12;
			}
			return false;
		}
	}

	private static final class RoarMove implements Move {
		final double maxRadius;
		final float damage;
		int tick;
		double radius;
		final Set<UUID> hit = new HashSet<>();
		final Vec3 center;

		RoarMove(BossContext cx, BespokeConfig cfg, double k) {
			maxRadius = 5.0 * k;
			damage = 11f;
			center = cx.position();
		}

		@Override
		public boolean tick(BossContext cx, RavagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			if (tick < 22) {
				BespokeUtil.ring(level, center, maxRadius, 40, 0xB08A5A, tick >= 15);
				return false;
			}
			radius += 0.55;
			BespokeUtil.ring(level, center, Math.min(maxRadius, radius), 44, 0xB08A5A, true);
			for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
				if (hit.contains(v.getUUID())) continue;
				double d = v.position().subtract(center).horizontalDistance();
				if (Math.abs(d - radius) <= 0.8 && Math.abs(v.getY() - center.y) <= 4.0) {
					hit.add(v.getUUID());
					BespokeUtil.physical(cx, v, damage, center, 1.3, 0.3, true);
				}
			}
			if (tick % 3 == 0) BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.RAVAGER_ROAR, 2f, 0.8f);
			return radius >= maxRadius;
		}
	}

	private static final class ChargeMove implements Move {
		final double length = 20.0, halfWidth = 1.4;
		final RavagerBoss bossRef;
		final List<Vec3> newPits = new ArrayList<>();
		Vec3 dir = new Vec3(1, 0, 0);
		Vec3 from;
		int tick;
		int wind = 40;
		boolean charging;
		int chargeTicks;
		boolean hitOne;
		int stun;

		ChargeMove(BossContext cx, BespokeConfig cfg, Random rng, RavagerBoss boss) {
			this.bossRef = boss;
			from = cx.position();
			aim(cx);
		}

		private void aim(BossContext cx) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			if (t != null) {
				Vec3 d = t.position().subtract(cx.position()).multiply(1, 0, 1);
				if (d.lengthSqr() > 0.01) dir = d.normalize();
			}
		}

		@Override
		public boolean tick(BossContext cx, RavagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			if (stun > 0) return --stun <= 0;
			if (!charging) {
				from = e.position();
				if (tick < wind - 10) aim(cx);
				BespokeUtil.strip(level, from, dir, length, halfWidth, 0xB08A5A, tick >= wind - 10);
				tick++;
				if (tick >= wind) {
					charging = true;
					chargeTicks = 0;
					BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ROAR, 4f, 0.6f);
				}
				return false;
			}
			chargeTicks++;
			Vec3 perp = new Vec3(-dir.z, 0, dir.x);
			double travelled = 0;
			boolean blocked = false;
			for (double d = 0; d <= 2.2; d += 0.6) {
				Vec3 p = e.position().add(dir.x * d, 0, dir.z * d);
				BlockPos pos = BlockPos.containing(p.x, e.getY() + 0.5, p.z);
				var state = level.getBlockState(pos);
				if (!state.isAir() && state.isSolid()) {
					float hardness = state.getDestroySpeed(level, pos);
					if (hardness < 0 || hardness > 50) {
						blocked = true;
						break;
					}
					level.destroyBlock(pos, false, e);
				}
				BlockPos above = pos.above();
				var up = level.getBlockState(above);
				if (!up.isAir() && up.isSolid()) {
					float h = up.getDestroySpeed(level, above);
					if (h >= 0 && h < 50) level.destroyBlock(above, false, e);
				}
			}
			if (!blocked) {
				Vec3 next = e.position().add(dir.scale(2.2));
				e.setPos(next.x, next.y, next.z);
				travelled = 2.2;
				if (!hitOne) {
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						Vec3 rel = v.position().subtract(from);
						double along = rel.x * dir.x + rel.z * dir.z;
						double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
						if (along >= 0 && along <= length + 2.0 && side <= halfWidth + 0.45 && Math.abs(v.getY() - from.y) <= 4.0) {
							hitOne = true;
							BespokeUtil.physical(cx, v, 20f, from, 2.0, 0.5, true);
						}
					}
				}
				BespokeUtil.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, e.getX(), e.getY() + 0.4, e.getZ(), 4, 0.6, 0.2, 0.6, 0.02);
			}
			boolean done = blocked || velocityDone(e, from) || chargeTicks > 12;
			if (done) {
				BespokeUtil.sound(level, e, SoundEvents.RAVAGER_STUNNED, 3f, 0.8f);
				stun = 56;
			}
			return false;
		}

		private boolean velocityDone(LivingEntity e, Vec3 start) {
			return e.position().subtract(start).horizontalDistance() >= length;
		}

		@Override
		public int daze() {
			return 0;
		}
	}
}
