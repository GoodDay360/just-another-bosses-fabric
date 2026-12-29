package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.List;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Runs one profile move from telegraph to impact. Every number is re-read from the boss's
 * config file with the profile's defaults, so server owners can retune a move live.
 */
final class MoveRunner {
	final Move move;
	final BossProfile profile;
	final float damage;
	final float damage2;
	final double radius;
	final double radius2;
	final double width;
	final double angle;
	final int count;
	final int windup;
	final int interval;
	final int linger;
	final int pulse;
	final int pulses;
	final boolean soul;
	final boolean blockable;
	final int lockTicks;

	private int elapsed;
	private Vec3 origin;
	private Vec3 target;
	private Vec3 locked;
	private boolean lockedNow;
	private double lockAngle;
	private final List<Mark> marks = new ArrayList<>();
	private boolean impacted;
	private int pulsesDone;
	private int nextPulse;
	private int doneAt;

	MoveRunner(BossProfile profile, BossContext cx, Move move) {
		this.profile = profile;
		this.move = move;
		Values v = ProfileConfig.get(profile.name, cx.level());
		String key = move.section + ".";
		this.damage = (float) number(v, key, move.damage, 0.0, 250.0,
			"damage", "impact_damage", "strike_damage", "slam_damage", "out_damage",
			"lane_damage", "land_damage", "pulse_damage", "dive_damage");
		this.damage2 = (float) number(v, key, move.damage2, 0.0, 250.0,
			"second_damage", "cross_damage", "snare_damage", "echo_damage", "crash_damage",
			"slam_damage", "return_damage", "overhead_damage", "verdict_damage", "pod_damage",
			"burst_damage", "final_damage", "detonate_damage", "lightning_damage", "arrow_damage",
			"flask_damage", "reflect_damage", "rebuke_damage", "counter_damage", "self_burn_damage");
		this.radius = number(v, key, move.radius, 0.5, 48.0,
			"radius", "burst_radius", "blast_radius", "hit_radius", "orbit_radius",
			"ring_radius", "outer_radius", "outer", "slam_radius", "trigger_radius",
			"spoke_length", "petal_radius", "sigil_radius", "core_radius");
		this.radius2 = number(v, key, move.radius2, 0.0, 48.0,
			"inner_radius", "inner", "safe_radius", "core_radius");
		this.width = number(v, key, move.width, 0.1, 20.0,
			"width", "half_width", "band", "lane_half_width", "wall_half", "spoke_width",
			"tile_half");
		double angleVal = number(v, key, move.angle, 5.0, 360.0, "angle");
		double half = number(v, key, Double.NaN, 1.0, 180.0, "half_angle_degrees");
		if (!Double.isNaN(half)) angleVal = half * 2.0;
		double arc = number(v, key, Double.NaN, 1.0, 360.0, "arc_degrees");
		if (!Double.isNaN(arc)) angleVal = arc;
		this.angle = Math.max(5.0, Math.min(360.0, angleVal));
		this.count = (int) Math.round(number(v, key, move.count, 0.0, 32.0,
			"count", "rods", "lanes", "arrows", "squares", "trunks", "pearls", "runes",
			"fangs", "shots", "tears", "petals", "pylons", "bits", "flasks", "cuts", "arms",
			"blades", "marks", "pits", "mines", "wolves", "coins", "strokes", "turns",
			"bands", "windows", "drops", "pairs", "bolts", "spiders", "parts"));
		double windupSec = number(v, key, move.windup / 20.0, 0.1, 20.0,
			"windup_seconds", "wind_up_seconds", "charge_seconds", "fuse_seconds",
			"channel_seconds", "prep_seconds");
		if (Double.isNaN(windupSec)) windupSec = move.windup / 20.0;
		double windupTicks = number(v, key, Double.NaN, 1.0, 400.0,
			"wind_up_ticks", "windup_ticks", "prep_ticks", "plant_ticks", "cast_ticks",
			"first_windup_ticks", "spawn_ticks");
		if (!Double.isNaN(windupTicks)) windupSec = windupTicks / 20.0;
		this.windup = (int) Math.round(Math.max(1.0, windupSec) * 20.0);
		double intervalSec = number(v, key, move.interval / 20.0, 0.0, 20.0,
			"interval_seconds", "step_seconds", "spacing_seconds", "gap_seconds", "beat_seconds");
		if (Double.isNaN(intervalSec)) intervalSec = move.interval / 20.0;
		double intervalTicks = number(v, key, Double.NaN, 0.0, 400.0,
			"interval_ticks", "step_ticks", "spacing_ticks", "gap_ticks", "pulse_ticks",
			"cast_ticks", "plant_ticks", "stagger_ticks", "travel_ticks", "fall_ticks",
			"flight_ticks", "settle_ticks", "first_windup_ticks");
		if (!Double.isNaN(intervalTicks)) intervalSec = intervalTicks / 20.0;
		this.interval = Math.max(1, (int) Math.round(intervalSec * 20.0));
		double lingerSec = number(v, key, move.linger / 20.0, 0.0, 60.0,
			"linger_seconds", "seconds", "duration_seconds", "cloud_seconds", "snare_seconds",
			"hibernate_seconds", "channel_seconds", "window_seconds", "root_seconds",
			"latch_seconds", "fuse_seconds", "hide_seconds");
		if (Double.isNaN(lingerSec)) lingerSec = move.linger / 20.0;
		if (Double.isNaN(lingerSec)) {
			double lingerTicks = number(v, key, Double.NaN, 0.0, 1200.0,
				"linger_ticks", "duration_ticks", "pulse_ticks", "guard_ticks", "hold_ticks");
			if (!Double.isNaN(lingerTicks)) lingerSec = lingerTicks / 20.0;
		}
		this.linger = (int) Math.round(Math.max(0.0, lingerSec) * 20.0);
		double pulseSec = number(v, key, move.pulse / 20.0, 0.0, 20.0, "pulse_seconds");
		if (Double.isNaN(pulseSec)) pulseSec = move.pulse / 20.0;
		if (Double.isNaN(pulseSec)) {
			double pulseTicks = number(v, key, Double.NaN, 0.0, 400.0, "pulse_ticks");
			if (!Double.isNaN(pulseTicks)) pulseSec = pulseTicks / 20.0;
		}
		this.pulse = Math.max(0, (int) Math.round(Math.max(0.0, pulseSec) * 20.0));
		this.pulses = Math.max(1, (int) Math.round(number(v, key, move.pulses, 1.0, 20.0,
			"pulses", "strokes", "turns", "bands", "windows", "hits")));
		this.soul = move.soul;
		this.blockable = move.blockable;
		this.lockTicks = Math.max(4, Math.min(12, windup / 4));
		this.origin = cx.position();
		this.target = targetPos(cx);
		this.locked = target;
		this.doneAt = -1;
		if (move.shape == Shape.MARK || move.shape == Shape.VOLLEY || move.shape == Shape.CHAIN) {
			buildMarks(cx, v);
		} else if (move.shape == Shape.POOL) {
			this.doneAt = windup + linger + 4;
		} else if (move.shape == Shape.NOVA || move.shape == Shape.RING || move.shape == Shape.WAVE
				|| move.shape == Shape.CONE || move.shape == Shape.LINE || move.shape == Shape.SPOKES) {
			int hits = Math.max(1, (move.shape == Shape.CONE || move.shape == Shape.LINE || move.shape == Shape.SPOKES)
					? count : pulses);
			this.doneAt = windup + (hits - 1) * interval + 3;
		} else {
			this.doneAt = windup + 4;
		}
		this.nextPulse = windup;
		ProfileFx.sound(cx.level(), origin.x, origin.y, origin.z, soundId(), 1.6f, 0.75f + 0.04f * moveIndex());
	}


	private static double number(Values v, String prefix, double def, double lo, double hi, String... keys) {
		if (!Double.isNaN(def)) {
			for (String k : keys) {
				if (v.present(prefix + k)) return v.ranged(prefix + k, def, lo, hi);
			}
		}
		for (String k : keys) {
			if (v.has(prefix + k)) {
				String raw = v.text(prefix + k, "");
				if (!raw.isEmpty()) {
					try {
						double parsed = Double.parseDouble(raw.replace("_", ""));
						if (Double.isFinite(parsed)) return Math.max(lo, Math.min(hi, parsed));
					} catch (NumberFormatException ignored) {
					}
				}
				// Use the bundled/code default under the matched key when the file has no value.
				if (!Double.isNaN(def)) return v.ranged(prefix + k, def, lo, hi);
			}
		}
		return def;
	}

	private int moveIndex() {
		return Math.max(0, profile.moves.indexOf(move));
	}

	private String soundId() {
		if (move.sound != null) return move.sound;
		return profile.sound;
	}

	private static Vec3 targetPos(BossContext cx) {
		LivingEntity target = cx.target();
		if (target != null && target.isAlive()) return target.position();
		List<ServerPlayer> fighters = cx.fighters(80);
		if (!fighters.isEmpty()) return fighters.get(0).position();
		return cx.position();
	}

	private void buildMarks(BossContext cx, Values v) {
		Vec3 base = target;
		Vec3 dir = ProfileFx.flatDir(origin, base);
		Vec3 side = new Vec3(-dir.z, 0, dir.x);
		int n = Math.max(1, count);
		for (int i = 0; i < n; i++) {
			Vec3 pos;
			if (move.shape == Shape.CHAIN) {
				double t = (i + 1.0) / n;
				pos = origin.add(dir.scale(ProfileFx.dist2D(origin, base) * t));
			} else if (i == 0) {
				pos = base;
			} else {
				double offset = 2.0 + (i % 3) * 1.2;
				double sign = (i % 2 == 0) ? 1 : -1;
				pos = base.add(side.scale(sign * offset)).add(dir.scale((i % 4 - 1.5) * 1.2));
			}
			pos = new Vec3(pos.x, groundY(cx.level(), pos), pos.z);
			int hitAt = windup + i * Math.max(1, interval);
			marks.add(new Mark(pos, hitAt));
		}
	}

	private static double groundY(ServerLevel level, Vec3 at) {
		var pos = net.minecraft.core.BlockPos.containing(at.x, at.y, at.z);
		for (int i = 0; i < 10; i++) {
			if (!level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()) {
				return pos.getY() + 1.0;
			}
			pos = pos.below();
		}
		return at.y;
	}

	/** True in the short "swing window" around this move's impact (Vex solidity). */
	boolean swingWindow() {
		return elapsed >= Math.max(1, windup - lockTicks) && elapsed <= windup + 2;
	}

	boolean tick(BossContext cx) {
		elapsed++;
		ServerLevel level = cx.level();
		if (move.shape == Shape.MARK || move.shape == Shape.VOLLEY || move.shape == Shape.CHAIN) {
			return tickMarks(cx, level);
		}
		if (move.shape == Shape.POOL) return tickPool(cx, level);
		if (move.shape == Shape.SUMMON) return tickSummon(cx, level);
		// Track until lock.
		if (elapsed < windup - lockTicks) {
			target = targetPos(cx);
			locked = target;
		} else if (!lockedNow) {
			lockedNow = true;
			locked = target;
			origin = cx.position();
			lockAngle = Math.atan2(locked.z - origin.z, locked.x - origin.x);
		}
		Vec3 c = cx.position();
		Vec3 at = locked;
		int color = elapsed > windup - lockTicks ? profile.colorLock : profile.colorAim;
		switch (move.shape) {
			case NOVA -> {
				ProfileFx.circle(level, c, radius, color);
				tickPulses(cx, c, false);
			}
			case RING, WAVE -> {
				ProfileFx.ringBand(level, c, radius2, radius, color);
				tickPulses(cx, c, true);
			}
			case LINE, SPOKES -> tickLine(cx, level, c, at, color);
			case CONE -> {
				double dirAngle = Math.atan2(at.z - c.z, at.x - c.x);
				ProfileFx.cone(level, c, dirAngle, radius, angle, color);
				tickRepeated(cx, () -> hitCone(cx, c, at));
			}
			case PULL -> {
				ProfileFx.circle(level, at, radius, color);
				if (elapsed >= windup - lockTicks && elapsed < windup) drag(cx, at, radius);
				if (elapsed == windup) {
					Vec3 bossPos = cx.position();
					for (LivingEntity victim : ProfileFx.victims(cx, at, radius)) {
						boolean hit = damage <= 0 || ProfileFx.hit(cx, victim, damage, soul, false);
						if (hit) applyExtras(cx, victim);
						double power = move.pull > 0 ? move.pull : 1.1;
						Vec3 to = bossPos.subtract(victim.position());
						double len = to.length();
						if (len > 0.2) {
							Vec3 n = to.scale(1.0 / len);
							victim.push(n.x * power, 0.15, n.z * power);
						}
					}
					impactFx(level, at, radius);
				}
			}
			case LEAP, BLINK, AMBUSH -> tickTeleport(cx, level, c, at, color);
			case CROSS -> {
				Vec3 dir = ProfileFx.flatDir(origin, at);
				Vec3 side = new Vec3(-dir.z, 0, dir.x);
				Vec3 a1 = at.add(side.scale(Math.max(radius, 6)));
				Vec3 a2 = at.subtract(side.scale(Math.max(radius, 6)));
				Vec3 b1 = at.add(dir.scale(Math.max(radius, 6)));
				Vec3 b2 = at.subtract(dir.scale(Math.max(radius, 6)));
				ProfileFx.lane(level, a1, a2, width, color);
				ProfileFx.lane(level, b1, b2, width, color);
				ProfileFx.circle(level, at, radius, color);
				tickRepeated(cx, () -> hitCircle(cx, at, Math.max(radius, 3.0)));
			}
			default -> {
				ProfileFx.circle(level, at, radius, color);
				tickRepeated(cx, () -> hitCircle(cx, at, radius));
			}
		}
		return elapsed >= doneAt;
	}

	private void tickPulses(BossContext cx, Vec3 center, boolean ring) {
		int hits = Math.max(1, pulses);
		int total = (elapsed - windup);
		if (elapsed >= windup && total % Math.max(1, interval) == 0 && pulsesDone < hits) {
			pulsesDone++;
			if (ring) {
				for (LivingEntity victim : ProfileFx.victims(cx, center, radius)) {
					double d = ProfileFx.dist2D(center, victim.position());
					if (d < radius2) continue;
					hitVictim(cx, victim, center);
				}
			} else {
				hitCircle(cx, center, radius);
			}
			impactFx(cx.level(), center, radius);
		}
	}

	private void tickRepeated(BossContext cx, Runnable action) {
		int hits = Math.max(1, count);
		if (move.shape == Shape.CONE || move.shape == Shape.LINE || move.shape == Shape.SPOKES) {
			hits = Math.max(1, count);
		} else {
			hits = 1;
		}
		if (elapsed >= windup && (elapsed - windup) % Math.max(1, interval) == 0) {
			int done = (elapsed - windup) / Math.max(1, interval);
			if (done < hits) action.run();
		}
	}

	private void tickLine(BossContext cx, ServerLevel level, Vec3 c, Vec3 at, int color) {
		List<Vec3> dirs = new ArrayList<>();
		double liveAngle = Math.atan2(at.z - c.z, at.x - c.x);
		if (move.shape == Shape.SPOKES) {
			int n = Math.max(1, count);
			double baseAngle = lockedNow ? Math.atan2(at.z - c.z, at.x - c.x) : liveAngle;
			for (int i = 0; i < n; i++) {
				double a = baseAngle + Math.PI * 2.0 * i / n;
				dirs.add(new Vec3(Math.cos(a), 0, Math.sin(a)));
			}
		} else {
			double a = lockedNow ? lockAngle : liveAngle;
			dirs.add(new Vec3(Math.cos(a), 0, Math.sin(a)));
		}
		for (Vec3 dir : dirs) {
			Vec3 end = c.add(dir.scale(radius));
			ProfileFx.lane(level, c, end, width, color);
		}
		int hits = move.shape == Shape.SPOKES ? 1 : Math.max(1, count);
		if (elapsed >= windup && (elapsed - windup) % Math.max(1, interval) == 0
				&& (elapsed - windup) / Math.max(1, interval) < hits) {
			for (Vec3 dir : dirs) {
				Vec3 end = c.add(dir.scale(radius));
				for (LivingEntity victim : ProfileFx.victims(cx, c.add(dir.scale(radius * 0.5)), radius * 0.75 + 2)) {
					Vec3 rel = victim.position().subtract(c);
					double along = rel.x * dir.x + rel.z * dir.z;
					double perp = Math.abs(rel.x * dir.z - rel.z * dir.x);
					if (along >= -0.5 && along <= radius && perp <= width * 0.5 + 0.4) {
						hitVictim(cx, victim, c);
					}
				}
				ProfileFx.sound(level, end.x, end.y, end.z, "minecraft:entity.player.attack.sweep", 1.0f, 1.0f);
			}
			ProfileFx.sound(level, c.x, c.y, c.z, soundId(), 2.0f, 0.65f + 0.04f * moveIndex());
		}
	}

	private void hitCone(BossContext cx, Vec3 c, Vec3 at) {
		Vec3 dir = ProfileFx.flatDir(c, at);
		double half = Math.toRadians(Math.min(360, angle)) * 0.5;
		for (ServerPlayer player : cx.level().players()) {
			if (player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
			Vec3 rel = player.position().subtract(c);
			double d = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
			if (d > radius || d < 0.01) continue;
			Vec3 n = new Vec3(rel.x / d, 0, rel.z / d);
			double dot = Math.max(-1, Math.min(1, n.dot(dir)));
			if (Math.acos(dot) <= half) hitVictim(cx, player, c);
		}
		LivingEntity target = cx.target();
		if (target != null && target.isAlive() && !(target instanceof ServerPlayer)) {
			Vec3 rel = target.position().subtract(c);
			double d = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
			if (d <= radius && d > 0.01) {
				Vec3 n = new Vec3(rel.x / d, 0, rel.z / d);
				if (Math.acos(Math.max(-1, Math.min(1, n.dot(dir)))) <= half) hitVictim(cx, target, c);
			}
		}
	}

	private void tickTeleport(BossContext cx, ServerLevel level, Vec3 c, Vec3 at, int color) {
		ProfileFx.circle(level, at, radius, color);
		if (move.shape == Shape.LEAP && elapsed > windup / 2 && elapsed < windup) {
			// Arc the body toward the mark during the readable wind-up.
			double t = (elapsed - windup / 2.0) / Math.max(1, windup / 2.0);
			Vec3 p = origin.add(at.subtract(origin).scale(t * 0.75)).add(0, Math.sin(t * Math.PI) * 2.5, 0);
			cx.entity().teleportTo(p.x, p.y, p.z);
		}
		if (move.shape == Shape.AMBUSH && elapsed == Math.max(1, windup - 10)) {
			cx.entity().teleportTo(at.x, at.y + 5.0, at.z);
		}
		if (elapsed == windup) {
			Vec3 land = at;
			if (move.shape == Shape.BLINK) {
				Vec3 away = ProfileFx.flatDir(target, origin);
				land = at.add(away.scale(Math.min(2.5, radius)));
			}
			cx.entity().teleportTo(land.x, groundY(level, land), land.z);
			cx.entity().setDeltaMovement(0, 0, 0);
			hitCircle(cx, at, radius);
			impactFx(level, at, radius);
		}
	}

	private boolean tickSummon(BossContext cx, ServerLevel level) {
		Vec3 c = cx.position();
		ProfileFx.circle(level, target, radius, elapsed > windup - lockTicks ? profile.colorLock : profile.colorAim);
		if (elapsed == windup) {
			if (damage > 0) hitCircle(cx, target, Math.max(2.0, radius));
			int n = Math.max(1, count);
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2.0 * i / n;
				Vec3 p = c.add(Math.cos(a) * 1.8, 0.2, Math.sin(a) * 1.8);
				spawnHelper(cx, move.summon, p);
			}
			impactFx(level, c, Math.max(2.0, radius));
		}
		return elapsed >= doneAt;
	}

	private void spawnHelper(BossContext cx, String kind, Vec3 at) {
		if (kind == null) return;
		var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.parse(kind));
		if (type == null) return;
		Entity entity = type.create(cx.level(), net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
		if (entity == null) return;
		entity.setPos(at.x, at.y, at.z);
		entity.addTag("just_another_bosses.helper");
		entity.addTag("just_another_bosses.fx");
		if (entity instanceof net.minecraft.world.entity.Mob mob) {
			mob.setPersistenceRequired();
			mob.setTarget(cx.target());
		}
		cx.level().addFreshEntity(entity);
		MoveRunnerState.trackHelper(cx.entity().getId(), entity);
		ProfileFx.sound(cx.level(), at.x, at.y, at.z, "minecraft:entity.evoker.prepare_summon", 1.2f, 1.0f);
	}

	private boolean tickMarks(BossContext cx, ServerLevel level) {
		int color = elapsed > windup - lockTicks ? profile.colorLock : profile.colorAim;
		boolean anyPending = false;
		for (Mark mark : marks) {
			if (elapsed <= mark.hitAt) {
				anyPending = true;
				int c = elapsed > mark.hitAt - Math.min(8, lockTicks) ? profile.colorLock : color;
				ProfileFx.circle(level, mark.pos, radius, c);
				if (elapsed == mark.hitAt) {
					hitCircle(cx, mark.pos, radius);
					ProfileFx.sound(level, mark.pos.x, mark.pos.y, mark.pos.z, "minecraft:entity.arrow.shoot", 1.2f, 0.8f);
					if (move.shape == Shape.CHAIN) {
						ProfileFx.sound(level, mark.pos.x, mark.pos.y, mark.pos.z, "minecraft:entity.generic.explode", 1.0f, 1.1f);
					}
					impactFx(level, mark.pos, radius);
				}
			}
		}
		return !anyPending && elapsed > windup;
	}

	private boolean tickPool(BossContext cx, ServerLevel level) {
		int color = elapsed > windup - lockTicks ? profile.colorLock : profile.colorAim;
		ProfileFx.disc(level, locked, radius, color);
		if (elapsed == windup) {
			hitCircle(cx, locked, radius);
			impactFx(level, locked, radius);
		} else if (elapsed > windup && linger > 0 && pulse > 0 && (elapsed - windup) % pulse == 0 && elapsed < windup + linger) {
			hitCircle(cx, locked, radius);
			ProfileFx.circle(level, locked, radius * 0.8, profile.colorLock);
		}
		return elapsed >= windup + linger + 2;
	}

	private void drag(BossContext cx, Vec3 center, double r) {
		Vec3 bossPos = cx.position();
		for (LivingEntity victim : ProfileFx.victims(cx, center, r)) {
			Vec3 to = bossPos.subtract(victim.position());
			double len = to.length();
			if (len < 0.4) continue;
			double strength = (move.pull > 0 ? move.pull : 1.0) * 0.18;
			victim.push(to.x / len * strength, 0.0, to.z / len * strength);
		}
	}

	private void hitCircle(BossContext cx, Vec3 center, double r) {
		for (LivingEntity victim : ProfileFx.victims(cx, center, r)) {
			hitVictim(cx, victim, center);
		}
	}

	private void hitVictim(BossContext cx, LivingEntity victim, Vec3 center) {
		boolean hurt = ProfileFx.hit(cx, victim, damage, soul, blockable);
		if (!hurt) return;
		if (move.launch > 0) victim.push(0, move.launch, 0);
		else if (move.shape == Shape.RING || move.shape == Shape.NOVA || move.shape == Shape.WAVE) {
			ProfileFx.push(victim, center, 0.45, 0.2);
		}
		applyExtras(cx, victim);
		if (damage2 > 0 && radius2 > 0 && ProfileFx.dist2D(center, victim.position()) > radius2) {
			ProfileFx.hit(cx, victim, damage2, soul, blockable);
		}
	}

	private void applyExtras(BossContext cx, LivingEntity victim) {
		if (move.effect != null && move.effectTicks > 0) {
			ProfileFx.applyEffect(victim, move.effect, move.effectTicks, move.effectAmp);
		}
	}

	private void impactFx(ServerLevel level, Vec3 at, double r) {
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 3, r * 0.25, 0.2, r * 0.25, 0.0);
		ProfileFx.sound(level, at.x, at.y, at.z, soundId(), 2.2f, 0.65f + 0.04f * moveIndex());
	}

	private record Mark(Vec3 pos, int hitAt) {
	}
}
