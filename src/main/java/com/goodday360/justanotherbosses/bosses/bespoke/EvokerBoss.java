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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** Rift Evoker: spoken runes, fang chase, fang jaws, wololo, fang ring and rite unbound. */
public final class EvokerBoss implements BossBrain {
	private static final String NAME = "evoker";
	private static final double REACH = 36.0;
	private static final String PHASE_TAG = "just_another_bosses.evoker_phase";
	private static final int FIRST_COOLDOWN = 50;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Rift Evoker", BossEvent.BossBarColor.GREEN);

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
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origTough;

	public EvokerBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private interface Move {
		boolean tick(BossContext cx, EvokerBoss boss, Random rng);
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
		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				attack = null;
				recover = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.0) * 20));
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
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		BespokeUtil.setScale(e, 1.74);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 9.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 5.0);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		e.addTag("just_another_bosses.evoker");
		if (phase == 1) e.addTag(PHASE_TAG + "_1");
		if (!e.entityTags().contains("just_another_bosses.evoker_greeted")) {
			e.addTag("just_another_bosses.evoker_greeted");
			BespokeUtil.chat(cx, REACH, "The Rift's words spill from the Evoker's mouth.");
		}
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 22.0, false, false, 24.0, players, REACH);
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
		BespokeUtil.chat(cx, REACH, "The Rift's words gather. The Rite will not end here.");
		BespokeUtil.sound(cx.level(), e, SoundEvents.EVOKER_DEATH, 4f, 0.7f);
	}

	private void riseTick(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = rising++;
		if (t < 100) {
			if (t % 12 == 0) BespokeUtil.particles(level, ParticleTypes.ENCHANT, e.getX(), e.getY() + 1, e.getZ(), 12, 1.2, 1.0, 1.2, 0.05);
			return;
		}
		int rt = t - 100;
		BespokeUtil.ring(level, e.position(), 4.0, 36, 0x3FBFA0, false);
		if (rt >= 40) {
			rising = -1;
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
			BespokeUtil.sound(level, e, SoundEvents.EVOKER_CAST_SPELL, 4f, 0.7f);
			BespokeUtil.chat(cx, REACH, "The Rite's Promise rises.");
		}
	}

	private void died(BossContext cx) {
		dead = true;
		attack = null;
		bar.removeAll();
		LivingEntity e = cx.entity();
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.chat(cx, REACH, "The words die in its throat.");
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		boolean enraged = e.getHealth() / e.getMaxHealth() <= 0.5;
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(1.0); // runes
		if (phase == 1) {
			moves.add(1); weights.add(1.0); // chase
			moves.add(2); weights.add(1.0); // jaws
			moves.add(3); weights.add(0.9); // wololo
			moves.add(4); weights.add(1.0); // ring
			if (enraged) { moves.add(5); weights.add(1.0); }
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
			Move m = switch (kind) {
				case 0 -> new RuneMove(cx, cfg, rng, enraged);
				case 1 -> new ChaseMove(cx, cfg, rng, enraged);
				case 2 -> new JawsMove(cx, cfg, rng);
				case 3 -> new WololoMove(cx, cfg, rng);
				case 4 -> new RingMove(cx, cfg, rng, enraged);
				default -> new SpiralMove(cx, cfg);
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
		switch (kind) {
			case 0 -> {
				BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_ATTACK, 2.5f, 0.8f);
				BespokeUtil.sound(level, e, SoundEvents.EVOKER_CAST_SPELL, 2.5f, 0.9f);
			}
			case 1 -> BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_ATTACK, 2.5f, 0.7f);
			case 2 -> BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_SUMMON, 2.5f, 0.7f);
			case 3 -> BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_WOLOLO, 2.5f, 0.8f);
			case 4 -> BespokeUtil.sound(level, e, SoundEvents.EVOKER_CAST_SPELL, 2.5f, 0.7f);
			default -> {
				BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_WOLOLO, 3f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_SUMMON, 2.5f, 0.6f);
			}
		}
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.GREEN : BossEvent.BossBarColor.YELLOW;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), phase == 0 ? "Rift Evoker" : "Rift Evoker: The Rite's Promise", col, rising < 0);
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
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
		return rising >= 0;
	}

	private static final class Rune {
		final Vec3 at;
		final boolean primary;
		int fuse;
		int hold;
		boolean silenced;

		Rune(Vec3 at, int fuse, boolean primary) {
			this.at = at;
			this.fuse = fuse;
			this.primary = primary;
		}
	}

	private static final class RuneMove implements Move {
		final double radius;
		final float damage;
		final int holdTicks;
		final List<Rune> runes = new ArrayList<>();
		int tick;
		int settle;

		RuneMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged) {
			this.radius = cfg.d("spoken_runes", "radius", 2.1);
			this.damage = (float) cfg.d("spoken_runes", "damage", 11.0);
			this.holdTicks = (int) Math.round(cfg.d("spoken_runes", "hold_seconds", 0.5) * 20);
			int count = enraged ? cfg.i("spoken_runes", "runes_enraged", 5) : cfg.i("spoken_runes", "runes", 4);
			int fuse = (int) Math.round(cfg.d("spoken_runes", "fuse_seconds", 1.9) * 20);
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			Vec3 center = t != null ? t.position() : cx.position();
			for (int i = 0; i < count; i++) {
				Vec3 at;
				if (i == 0) at = center;
				else {
					double a = rng.nextDouble() * Math.PI * 2;
					double r = 3.0 + rng.nextDouble() * 6.0;
					at = center.add(Math.cos(a) * r, 0, Math.sin(a) * r);
				}
				at = BespokeUtil.groundBelow(cx.level(), at, 2, 16);
				runes.add(new Rune(at, fuse + i * 5, i == 0));
			}
			if (enraged) {
				Vec3 at = BespokeUtil.groundBelow(cx.level(), cx.position(), 2, 16);
				runes.add(new Rune(at, fuse + 22, false));
			}
		}

		@Override
		public boolean tick(BossContext cx, EvokerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			if (settle > 0) return --settle <= 0;
			boolean any = false;
			for (Rune r : runes) {
				if (r.silenced) continue;
				any = true;
				boolean locked = r.fuse <= 8;
				BespokeUtil.disc(level, r.at, radius, 0x3FBFA0, locked);
				if (r.fuse <= 8) BespokeUtil.particles(level, ParticleTypes.ENCHANT, r.at.x, r.at.y + 0.4, r.at.z, 3, 0.3, 0.3, 0.3, 0.02);
				// Standing inside silences it.
				boolean held = false;
				for (var p : cx.fighters(30)) {
					if (p.position().subtract(r.at).horizontalDistance() <= radius && Math.abs(p.getY() - r.at.y) <= 3.0) {
						held = true;
						break;
					}
				}
				if (held) {
					r.hold++;
					double p = Math.min(1.0, r.hold / (double) Math.max(1, holdTicks));
					BespokeUtil.ring(level, r.at, radius * (1.0 - p * 0.8), 24, 0xE8E4D8, true);
					if (r.hold >= holdTicks) {
						r.silenced = true;
						BespokeUtil.sound(level, r.at.x, r.at.y, r.at.z, SoundEvents.BEACON_DEACTIVATE, 2f, 1.0f);
						BespokeUtil.particles(level, ParticleTypes.POOF, r.at.x, r.at.y + 0.4, r.at.z, 8, 0.3, 0.3, 0.3, 0.02);
					}
				} else {
					r.hold = 0;
				}
				r.fuse--;
				if (r.fuse <= 0) {
					for (LivingEntity v : BespokeUtil.victims(cx, 30, true)) {
						double d = v.position().subtract(r.at).horizontalDistance();
						if (d <= radius && Math.abs(v.getY() - r.at.y) <= 3.5) {
							float share = (float) (1.0 - 0.5 * Math.min(1.0, d / radius));
							BespokeUtil.soul(cx, v, damage * share, r.at, 0.3, 0.1, false);
						}
					}
					BespokeUtil.particles(level, ParticleTypes.SOUL, r.at.x, r.at.y + 0.4, r.at.z, 24, 0.8, 0.5, 0.8, 0.05);
					BespokeUtil.sound(level, r.at.x, r.at.y, r.at.z, SoundEvents.EVOKER_FANGS_ATTACK, 2f, 1.2f);
					r.silenced = true;
				}
			}
			if (!any) settle = 8;
			return false;
		}
	}

	private static final class ChaseMove implements Move {
		final double range, damage, radius, step;
		final int fangs;
		final List<Vec3> spots = new ArrayList<>();
		final List<Integer> fuses = new ArrayList<>();
		final Set<Integer> fired = new HashSet<>();
		int tick;
		final int fuse = 12;

		ChaseMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged) {
			range = cfg.d("fang_chase", "range", 30.0);
			damage = cfg.d("fang_chase", "damage", 11.0);
			radius = cfg.d("fang_chase", "radius", 2.1);
			step = cfg.d("fang_chase", "step_blocks", 1.7);
			fangs = enraged ? cfg.i("fang_chase", "fangs_enraged", 10) : cfg.i("fang_chase", "fangs", 7);
			Vec3 pos = cx.position();
			LivingEntity target = BespokeUtil.nearestTarget(cx, range);
			Vec3 tpos = target != null ? target.position() : pos.add(1, 0, 0);
			Vec3 dir = tpos.subtract(pos).multiply(1, 0, 1);
			if (dir.lengthSqr() < 0.01) dir = new Vec3(1, 0, 0);
			dir = dir.normalize();
			double heading = Math.atan2(dir.z, dir.x);
			for (int i = 0; i < fangs; i++) {
				Vec3 at = BespokeUtil.groundBelow(cx.level(), pos.add(Math.cos(heading) * step * (i + 1), 0, Math.sin(heading) * step * (i + 1)), 3, 12);
				spots.add(at);
				fuses.add(8 + i * 4 + fuse);
				// Turn toward the target's position at this step.
				double want = target != null ? Math.atan2(target.getZ() - at.z, target.getX() - at.x) : heading;
				double diff = Math.atan2(Math.sin(want - heading), Math.cos(want - heading));
				heading += Math.max(-0.40, Math.min(0.40, diff));
			}
		}

		@Override
		public boolean tick(BossContext cx, EvokerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			for (int i = 0; i < spots.size(); i++) {
				Vec3 at = spots.get(i);
				if (fired.contains(i)) continue;
				boolean locked = tick + 8 >= fuses.get(i);
				BespokeUtil.disc(level, at, radius, 0x3FBFA0, locked);
				if (tick >= fuses.get(i)) {
					fired.add(i);
					for (LivingEntity v : BespokeUtil.victims(cx, range, true)) {
						double d = v.position().subtract(at).horizontalDistance();
						if (d <= radius && Math.abs(v.getY() - at.y) <= 3.5) {
							BespokeUtil.physical(cx, v, (float) damage, at, 0.4, 0.1, true);
						}
					}
					BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.EVOKER_FANGS_ATTACK, 2f, 1.0f);
					BespokeUtil.particles(level, ParticleTypes.CRIT, at.x, at.y + 0.3, at.z, 10, 0.5, 0.3, 0.5, 0.04);
				}
			}
			return fired.size() >= spots.size();
		}
	}

	private static final class JawsMove implements Move {
		final double length, halfWidth, wallHalf;
		final float damage;
		final int windup, close;
		final Vec3 center;
		final Vec3 dir;
		final Set<UUID> hit = new HashSet<>();
		int tick;

		JawsMove(BossContext cx, BespokeConfig cfg, Random rng) {
			length = cfg.d("fang_jaws", "length", 12.0);
			halfWidth = cfg.d("fang_jaws", "half_width", 5.5);
			wallHalf = cfg.d("fang_jaws", "wall_half", 1.05);
			damage = (float) cfg.d("fang_jaws", "damage", 13.0);
			windup = (int) Math.round(cfg.d("fang_jaws", "windup_seconds", 1.15) * 20);
			close = (int) Math.round(cfg.d("fang_jaws", "close_seconds", 1.25) * 20);
			LivingEntity t = BespokeUtil.nearestTarget(cx, 28);
			center = t != null ? t.position() : cx.position();
			dir = t != null && t.position().subtract(cx.position()).multiply(1, 0, 1).lengthSqr() > 0.01
					? t.position().subtract(cx.position()).multiply(1, 0, 1).normalize()
					: new Vec3(1, 0, 0);
		}

		@Override
		public boolean tick(BossContext cx, EvokerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			Vec3 perp = new Vec3(-dir.z, 0, dir.x);
			if (tick < windup) {
				boolean locked = tick + 7 >= windup;
				for (int side = -1; side <= 1; side += 2) {
					Vec3 from = center.add(perp.x * halfWidth * side, 0, perp.z * halfWidth * side).subtract(dir.scale(length / 2));
					BespokeUtil.strip(level, from, dir, length, wallHalf, 0x3FBFA0, locked);
				}
				tick++;
				return false;
			}
			int ct = tick - windup;
			double p = Math.min(1.0, ct / (double) Math.max(1, close));
			double offset = halfWidth * (1.0 - p);
			for (int side = -1; side <= 1; side += 2) {
				Vec3 from = center.add(perp.x * offset * side, 0, perp.z * offset * side).subtract(dir.scale(length / 2));
				BespokeUtil.strip(level, from, dir, length, wallHalf, 0xE8E4D8, true);
			}
			for (LivingEntity v : BespokeUtil.victims(cx, 28, true)) {
				if (hit.contains(v.getUUID())) continue;
				Vec3 rel = v.position().subtract(center);
				double along = rel.x * dir.x + rel.z * dir.z;
				double sidePos = Math.abs(rel.x * perp.x + rel.z * perp.z);
				if (Math.abs(along) <= length / 2 && Math.abs(sidePos - offset) <= wallHalf + 0.35 && Math.abs(v.getY() - center.y) <= 4.0) {
					hit.add(v.getUUID());
					BespokeUtil.physical(cx, v, damage, center, 0.5, 0.2, true);
				}
			}
			if (ct % 5 == 0) BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.EVOKER_FANGS_ATTACK, 2f, 0.9f);
			tick++;
			return ct > close + 8;
		}
	}

	private static final class WololoMove implements Move {
		final double range, halfAngle;
		final float damage;
		final int charge;
		final Vec3 apex;
		double dirX = 1, dirZ = 0;
		int tick;
		final int nausea;

		WololoMove(BossContext cx, BespokeConfig cfg, Random rng) {
			range = 12.5;
			halfAngle = Math.toRadians(112.0 / 2);
			damage = 10.5f;
			charge = 30;
			apex = cx.position();
			nausea = 80;
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			if (t != null) {
				double dx = t.getX() - apex.x, dz = t.getZ() - apex.z;
				double l = Math.sqrt(dx * dx + dz * dz);
				if (l > 0.1) { dirX = dx / l; dirZ = dz / l; }
			}
		}

		@Override
		public boolean tick(BossContext cx, EvokerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			boolean locked = tick + 8 >= charge && tick < charge;
			BespokeUtil.cone(level, apex, dirX, dirZ, range, halfAngle, 0x3FBFA0, locked);
			if (tick == charge) {
				Vec3 dir = new Vec3(dirX, 0, dirZ);
				for (LivingEntity v : BespokeUtil.victims(cx, 30, true)) {
					Vec3 rel = v.position().subtract(apex);
					double d = rel.horizontalDistance();
					if (d <= range && Math.abs(v.getY() - apex.y) <= 6.0 && d > 0.01) {
						double ang = Math.atan2(rel.z, rel.x);
						double diff = Math.abs(Math.atan2(Math.sin(ang - Math.atan2(dirZ, dirX)), Math.cos(ang - Math.atan2(dirZ, dirX))));
						if (diff <= halfAngle && v.hasLineOfSight(cx.entity())) {
							BespokeUtil.soul(cx, v, damage, apex, 0.2, 0.0, false);
							BespokeUtil.effect(v, MobEffects.NAUSEA, nausea, 0);
						}
					}
				}
				BespokeUtil.sound(level, apex.x, apex.y, apex.z, SoundEvents.EVOKER_CAST_SPELL, 3f, 0.7f);
				BespokeUtil.particles(level, ParticleTypes.ENCHANT, apex.x, apex.y + 1, apex.z, 30, 2, 1, 2, 0.1);
			}
			tick++;
			return tick > charge + 12;
		}
	}

	private static final class RingMove implements Move {
		final double ringRadius, fangRadius;
		final float damage;
		final int windup, fangs;
		final boolean enraged;
		final Vec3 center;
		final int[] offset;
		int tick;
		int secondAt;
		boolean secondDone;
		final Set<UUID> hit = new HashSet<>();

		RingMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged) {
			this.enraged = enraged;
			ringRadius = cfg.d("fang_ring", "ring_radius", 3.5);
			fangRadius = cfg.d("fang_ring", "fang_radius", 1.55);
			damage = (float) cfg.d("fang_ring", "damage", 12.0);
			windup = (int) Math.round(cfg.d("fang_ring", "windup_seconds", 1.35) * 20);
			fangs = Math.max(4, cfg.i("fang_ring", "fangs", 8));
			LivingEntity t = BespokeUtil.nearestTarget(cx, 28);
			Vec3 at = t != null ? t.position() : cx.position();
			center = BespokeUtil.groundBelow(cx.level(), at, 2, 16);
			offset = new int[0];
			secondAt = windup + 12;
		}

		private Vec3 fangPos(int i, int rot) {
			double a = (i + rot * 0.5) * Math.PI * 2 / fangs;
			return center.add(Math.cos(a) * ringRadius, 0, Math.sin(a) * ringRadius);
		}

		@Override
		public boolean tick(BossContext cx, EvokerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (!secondDone) {
				if (tick < windup) {
					boolean locked = tick + 8 >= windup;
					for (int i = 0; i < fangs; i++) BespokeUtil.disc(level, fangPos(i, 0), fangRadius, 0x3FBFA0, locked);
					tick++;
					return false;
				}
				if (tick == windup) {
					fire(cx, 0);
					if (!enraged) secondDone = true;
				}
				if (enraged && tick >= secondAt) {
					secondDone = true;
					fire(cx, 1);
				}
				return false;
			}
			return true;
		}

		private void fire(BossContext cx, int rot) {
			ServerLevel level = cx.level();
			for (int i = 0; i < fangs; i++) {
				Vec3 at = fangPos(i, rot);
				for (LivingEntity v : BespokeUtil.victims(cx, 30, true)) {
					if (v.position().subtract(at).horizontalDistance() <= fangRadius && Math.abs(v.getY() - at.y) <= 3.5) {
						BespokeUtil.physical(cx, v, damage, at, 0.3, 0.1, true);
					}
				}
			}
			BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.EVOKER_FANGS_ATTACK, 2.5f, 1.0f);
			BespokeUtil.particles(level, ParticleTypes.CRIT, center.x, center.y + 0.4, center.z, 20, ringRadius * 0.5, 0.3, ringRadius * 0.5, 0.05);
		}
	}

	private static final class SpiralMove implements Move {
		final double reach, fangRadius;
		final float damage;
		final int pairs;
		final Vec3 center;
		final List<double[]> arms = new ArrayList<>(); // x,z,radius,angle
		final List<Integer> fuseAt = new ArrayList<>();
		final Set<Integer> fired = new HashSet<>();
		int tick;

		SpiralMove(BossContext cx, BespokeConfig cfg) {
			reach = cfg.d("rite_unbound", "reach", 10.5);
			fangRadius = cfg.d("rite_unbound", "fang_radius", 1.65);
			damage = (float) cfg.d("rite_unbound", "damage", 11.0);
			pairs = Math.max(4, cfg.i("rite_unbound", "pairs", 14));
			center = BespokeUtil.groundBelow(cx.level(), cx.position(), 2, 16);
			double spin = Math.toRadians(cfg.d("rite_unbound", "spin_degrees", 24.0));
			for (int i = 0; i < pairs; i++) {
				double r = reach * (i + 1) / pairs;
				double a = spin * i;
				for (int side = 0; side < 2; side++) {
					double aa = a + side * Math.PI;
					arms.add(new double[] {center.x + Math.cos(aa) * r, center.z + Math.sin(aa) * r, r, aa});
					fuseAt.add(10 + i * 2 + 8);
				}
			}
		}

		@Override
		public boolean tick(BossContext cx, EvokerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			for (int i = 0; i < arms.size(); i++) {
				if (fired.contains(i)) continue;
				double[] arm = arms.get(i);
				Vec3 at = new Vec3(arm[0], center.y, arm[1]);
				boolean locked = tick + 8 >= fuseAt.get(i);
				BespokeUtil.disc(level, at, fangRadius, 0x3FBFA0, locked);
				if (tick >= fuseAt.get(i)) {
					fired.add(i);
					for (LivingEntity v : BespokeUtil.victims(cx, 30, true)) {
						if (v.position().subtract(at).horizontalDistance() <= fangRadius && Math.abs(v.getY() - at.y) <= 4.0) {
							BespokeUtil.physical(cx, v, damage, at, 0.3, 0.1, true);
						}
					}
					BespokeUtil.sound(level, at.x, at.y, at.z, SoundEvents.EVOKER_FANGS_ATTACK, 2f, 1.0f + i * 0.02f);
					BespokeUtil.particles(level, ParticleTypes.CRIT, at.x, at.y + 0.3, at.z, 6, 0.3, 0.3, 0.3, 0.03);
				}
			}
			return fired.size() >= arms.size();
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && rising < 0;
	}
}
