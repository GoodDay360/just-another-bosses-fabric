package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The soul drain look, ported from {@code common/souls.rs}: every time a boss hurts something
 * souls tear out of the victim and arc into it; a heal shows souls flying in. Pure particles
 * and sound, state freed on clean-up/stop.
 */
public final class SoulFx {
	private static final int FLIGHT = 14;
	private static final double ARC = 2.0;
	private static final int MAX_STREAMS = 8;
	private static final float BIG_HEAL = 2.0f;
	private static final int HEAL_EVERY = 60;
	private static final double HEAL_FROM = 5.0;

	private static final Map<Integer, List<Event>> PENDING = new HashMap<>();
	private static final Map<Integer, State> STATES = new HashMap<>();

	private SoulFx() {
	}

	private sealed interface Event permits Hit, Heal {
	}

	private record Hit(int victim) implements Event {
	}

	private record Heal(float amount) implements Event {
	}

	private static final class Stream {
		final Vec3 from;
		Vec3 last;
		int t;

		Stream(Vec3 from) {
			this.from = from;
			this.last = from;
		}
	}

	private static final class State {
		final List<Stream> streams = new ArrayList<>();
		int healIn;
		Float lastHealth;
		double turn;
	}

	private static void note(int boss, Event event) {
		List<Event> list = PENDING.computeIfAbsent(boss, k -> new ArrayList<>());
		if (list.size() < 32) list.add(event);
	}

	/** A boss hurt {@code victim}. Hook-safe: no host calls. */
	public static void onHit(int boss, int victim) {
		if (boss != victim) note(boss, new Hit(victim));
	}

	/** A boss healed by {@code amount}. Hook-safe: no host calls. */
	public static void onHeal(int boss, float amount) {
		if (amount > 0.0f) note(boss, new Heal(amount));
	}

	public static void forget(int boss) {
		PENDING.remove(boss);
		STATES.remove(boss);
	}

	public static void clear() {
		PENDING.clear();
		STATES.clear();
	}

	/** Ticks one boss's streams; call from the boss loop after its brain tick. */
	public static void tick(BossContext cx) {
		if (cx == null || cx.entity() == null) return;
		int bossId = cx.entity().getId();
		State st = STATES.computeIfAbsent(bossId, k -> new State());
		st.healIn--;
		LivingEntity e = cx.entity();
		float health = e.getHealth();
		boolean gained = st.lastHealth != null && health > st.lastHealth + 0.001f;
		st.lastHealth = health;
		Vec3 to = chest(e);
		List<Event> events = PENDING.remove(bossId);
		if (events != null) {
			for (Event ev : events) {
				if (ev instanceof Hit hit) {
					Vec3 at = BossUtil.findEntity(cx.server(), hit.victim()) != null
						? BossUtil.findEntity(cx.server(), hit.victim()).position().add(0, 1.0, 0) : null;
					if (at != null) tear(cx.level(), st, at);
				} else if (ev instanceof Heal heal && st.healIn <= 0 && gained && to != null) {
					st.healIn = HEAL_EVERY;
					int n = heal.amount() >= BIG_HEAL ? 3 : 1;
					for (int k = 0; k < n; k++) {
						st.turn += 2.399;
						double angle = st.turn + k * Math.PI * 2.0 / n;
						double rise = Math.sin(st.turn * 1.7) * 1.5;
						Vec3 from = new Vec3(to.x + Math.cos(angle) * HEAL_FROM,
							to.y - 1.0 + rise, to.z + Math.sin(angle) * HEAL_FROM);
						tear(cx.level(), st, from);
					}
				}
			}
		}
		if (to == null) return;
		int arrived = 0;
		ServerLevel level = cx.level();
		for (int i = st.streams.size() - 1; i >= 0; i--) {
			Stream s = st.streams.get(i);
			s.t++;
			double p = Math.min(1.0, s.t / (double) FLIGHT);
			double ease = p * p;
			double liftBy = ARC * Math.sin(Math.PI * p);
			Vec3 at = new Vec3(s.from.x + (to.x - s.from.x) * ease,
				s.from.y + (to.y - s.from.y) * ease + liftBy,
				s.from.z + (to.z - s.from.z) * ease);
			level.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y, at.z, 4, 0.2, 0.2, 0.2, 0.0);
			level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 2, 0.15, 0.15, 0.15, 0.0);
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.0);
			for (Vec3 q : BossUtil.line(s.last, at, 4)) {
				level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, q.x, q.y, q.z, 1, 0, 0, 0, 0);
			}
			s.last = at;
			if (p >= 1.0) {
				arrived++;
				st.streams.remove(i);
			}
		}
		if (arrived > 0) {
			level.sendParticles(ParticleTypes.SOUL, to.x, to.y, to.z, 6 * arrived, 0.5, 0.7, 0.5, 0.02);
			BossUtil.sound(level, "minecraft:block.sculk.charge", to, 1.5f, 0.6f);
		}
	}

	private static void tear(ServerLevel level, State st, Vec3 from) {
		if (st.streams.size() >= MAX_STREAMS) return;
		level.sendParticles(ParticleTypes.SOUL, from.x, from.y, from.z, 10, 0.3, 0.5, 0.3, 0.03);
		level.sendParticles(ParticleTypes.SCULK_SOUL, from.x, from.y, from.z, 8, 0.3, 0.6, 0.3, 0.02);
		BossUtil.sound(level, "minecraft:particle.soul_escape", from, 2.0f, 0.6f);
		BossUtil.sound(level, "minecraft:block.respawn_anchor.charge", from, 1.5f, 0.5f);
		st.streams.add(new Stream(from));
	}

	private static Vec3 chest(LivingEntity e) {
		return e.position().add(0, e.getBbHeight() * 0.7, 0);
	}
}
