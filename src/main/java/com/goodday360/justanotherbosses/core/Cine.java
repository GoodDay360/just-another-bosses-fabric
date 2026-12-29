package com.goodday360.justanotherbosses.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The cinematic budget and stage, ported from {@code common/cine/budget.rs} and
 * {@code common/cine/stage.rs}: per-tick effect pools by tier and a bounded ticked stage for
 * fire-and-forget cosmetic effects. Pure Java, nothing saved, cleared on server stop.
 */
public final class Cine {
	public enum Tier {
		DANGER, SHOW, AMBIENT
	}

	private static final int[] CALLS = {700, 600, 160};
	private static final int[] POSITIONS = {2400, 2600, 700};
	private static final int COMMANDS = 48;
	private static final int COMMAND_RESERVE = 10;
	private static final int[] CALLS_LEFT = new int[3];
	private static final int[] POSITIONS_LEFT = new int[3];
	private static final AtomicInteger COMMANDS_LEFT = new AtomicInteger(COMMANDS + COMMAND_RESERVE);
	private static int active = 1;

	private static final int MAX_EFFECTS = 220;
	private static final List<Running> STAGE = new ArrayList<>();
	private static boolean ticking;

	public interface Effect {
		/** One tick; false once finished. */
		boolean tick(ServerLevel level, int age);

		default void cleanUp(ServerLevel level) {
		}
	}

	private record Running(String dimension, Effect effect, int age) {
	}

	private Cine() {
	}

	public static void reset(int activeBosses) {
		for (int i = 0; i < 3; i++) {
			CALLS_LEFT[i] = CALLS[i];
			POSITIONS_LEFT[i] = POSITIONS[i];
		}
		COMMANDS_LEFT.set(COMMANDS + COMMAND_RESERVE);
		active = Math.max(1, activeBosses);
	}

	private static boolean take(int[] counter, int index, int n, int floor) {
		if (counter[index] >= n + floor) {
			counter[index] -= n;
			return true;
		}
		return false;
	}

	public static boolean spend(Tier tier, int positions) {
		return spendCalls(tier, 1, positions);
	}

	public static boolean spendCalls(Tier tier, int calls, int positions) {
		int i = tier.ordinal();
		if (!take(POSITIONS_LEFT, i, positions, 0)) return false;
		if (!take(CALLS_LEFT, i, calls, 0)) {
			POSITIONS_LEFT[i] += positions;
			return false;
		}
		return true;
	}

	public static boolean spendCommand(Tier tier) {
		int floor = tier == Tier.DANGER ? 0 : COMMAND_RESERVE;
		while (true) {
			int cur = COMMANDS_LEFT.get();
			if (cur < 1 + floor) return false;
			if (COMMANDS_LEFT.compareAndSet(cur, cur - 1)) return true;
		}
	}

	public static double detail(Tier tier) {
		if (tier == Tier.DANGER) return 1.0;
		double base = Math.sqrt(2.0 / Math.max(2.0, active));
		int i = tier.ordinal();
		double left = POSITIONS_LEFT[i] / (double) POSITIONS[i];
		return Math.max(0.25, Math.min(1.0, base * (0.4 + 0.6 * left)));
	}

	public static int points(Tier tier, int n, int min) {
		return Math.max(min, (int) Math.round(n * detail(tier)));
	}

	public static void play(String dimension, Effect effect) {
		if (dimension == null || effect == null) return;
		Running evicted = null;
		synchronized (STAGE) {
			if (STAGE.size() >= MAX_EFFECTS) evicted = STAGE.remove(0);
			STAGE.add(new Running(dimension, effect, 0));
		}
		if (evicted != null) cleanUpLater(evicted);
	}

	private static void cleanUpLater(Running running) {
		// Effects only hold pure-Java state; cleaning is best effort and never throws.
		try {
			MinecraftServer server = BossEngine.currentServer();
			ServerLevel level = server == null ? null : BossUtil.levelByDimension(server, running.dimension());
			running.effect().cleanUp(level);
		} catch (Throwable ignored) {
		}
	}

	public static void later(String dimension, int delay, Effect effect) {
		play(dimension, new Effect() {
			int left = Math.max(0, delay);

			@Override
			public boolean tick(ServerLevel level, int age) {
				if (left > 0) {
					left--;
					return true;
				}
				return effect.tick(level, age);
			}

			@Override
			public void cleanUp(ServerLevel level) {
				effect.cleanUp(level);
			}
		});
	}

	public static int stageLen() {
		synchronized (STAGE) {
			return STAGE.size();
		}
	}

	public static void tick(MinecraftServer server) {
		if (server == null) return;
		List<Running> all;
		synchronized (STAGE) {
			if (STAGE.isEmpty() || ticking) return;
			ticking = true;
			all = new ArrayList<>(STAGE);
			STAGE.clear();
		}
		List<Running> continuing = new ArrayList<>();
		try {
			for (Running r : all) {
				ServerLevel level = BossUtil.levelByDimension(server, r.dimension());
				if (level == null) {
					try {
						r.effect().cleanUp(null);
					} catch (Throwable ignored) {
					}
					continue;
				}
				boolean more;
				try {
					more = r.effect().tick(level, r.age());
				} catch (Throwable t) {
					more = false;
				}
				if (more) continuing.add(new Running(r.dimension(), r.effect(), r.age() + 1));
				else {
					try {
						r.effect().cleanUp(level);
					} catch (Throwable ignored) {
					}
				}
			}
		} finally {
			synchronized (STAGE) {
				continuing.addAll(new ArrayList<>(STAGE));
				STAGE.clear();
				STAGE.addAll(continuing);
				ticking = false;
			}
		}
	}

	public static void clear(MinecraftServer server) {
		List<Running> all;
		synchronized (STAGE) {
			all = new ArrayList<>(STAGE);
			STAGE.clear();
		}
		for (Running r : all) {
			ServerLevel level = server == null ? null : BossUtil.levelByDimension(server, r.dimension());
			try {
				r.effect().cleanUp(level);
			} catch (Throwable ignored) {
			}
		}
	}

	/** A fixed spot with a delayed ring burst: harmless vanilla particles + sound. */
	public static void flash(String dimension, Vec3 at, int delayTicks, String sound, float volume, float pitch) {
		later(dimension, delayTicks, (level, age) -> {
			BossUtil.sound(level, sound, at, volume, pitch);
			return false;
		});
	}

	/** A ground ring rolling outward over ticks (cosmetic). */
	public static void shockwave(String dimension, Vec3 center, double from, double to, int ticks,
			int rgb, int points) {
		play(dimension, (level, age) -> {
			if (age > ticks) return false;
			double p = Math.min(1.0, age / (double) Math.max(1, ticks));
			double eased = 1.0 - (1.0 - p) * (1.0 - p);
			double r = from + (to - from) * eased;
			int n = Math.max(8, points);
			net.minecraft.core.particles.DustParticleOptions dust =
				new net.minecraft.core.particles.DustParticleOptions(rgb & 0xFFFFFF, 1.4f);
			for (int i = 0; i < n; i++) {
				double a = Math.PI * 2.0 * i / n;
				level.sendParticles(dust, center.x + Math.cos(a) * r, center.y + 0.06,
					center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
			}
			return age < ticks;
		});
	}
}
