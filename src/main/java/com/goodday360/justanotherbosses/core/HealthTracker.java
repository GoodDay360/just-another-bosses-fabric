package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.api.BossContext;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Boss health scaling: damage taken is divided by an effective-health multiplier rather than
 * raising max health, so cooperative scaling never hits the vanilla attribute cap and leaves
 * nothing saved on the entity.
 */
public final class HealthTracker {
	public static final double HEALTH_SCALE = 3.0;
	public static final double ROSTER_HEALTH_BOOST = 1.35;
	public static final double UNDEAD_HEALTH_BOOST = 1.25;
	public static final double MIN_EFFECTIVE_HEALTH = 700.0;
	public static final double EXTRA_PLAYER_HEALTH_SCALE = 0.125;
	public static final int MAX_SCALED_PLAYERS = 6;

	public static final String CONFIG = """
		# The whole fight's health, in times vanilla's (every phase together): 3 takes three times as
		# many hits as vanilla. Each phase's health_percent says how much of it that phase gets.
		health_scale = 3.0
		# Added per extra player in the fight, as a share of health_scale: 0.125 makes two players
		# face 1.125 times the health, four players 1.375 times. 0 for no scaling.
		extra_player_health_scale = 0.125
		# The most players that count toward it (anyone in survival nearby counts, watching or not).
		# 0 for no cap.
		max_scaled_players = 6
		""";

	private static final Set<String> ARTHROPOD_KINDS = Set.of(
		"minecraft:spider", "minecraft:cave_spider", "minecraft:silverfish", "minecraft:endermite");
	private static final Set<String> AQUATIC_KINDS = Set.of(
		"minecraft:drowned", "minecraft:guardian", "minecraft:elder_guardian");
	private static final Set<String> UNSCALED = Set.of("minecraft:generic_kill", "minecraft:out_of_world");
	private static final int RECOUNT = 20;

	private static final Map<Integer, Float> SCALES = new ConcurrentHashMap<>();

	private HealthTracker() {
	}

	public static String config(double scale) {
		return """
			# The whole fight's health, in times vanilla's (every phase together): %s takes %s
			# times as many hits as vanilla. Each phase's health_percent says how much of it that phase gets.
			health_scale = %s
			# Added per extra player in the fight, as a share of health_scale: 0.125 makes two players
			# face 1.125 times the health, four players 1.375 times. 0 for no scaling.
			extra_player_health_scale = 0.125
			# The most players that count toward it (anyone in survival nearby counts, watching or not).
			# 0 for no cap.
			max_scaled_players = 6
			""".formatted(scale, scale, scale);
	}

	public static boolean specializedAgainst(String kind) {
		return Undead.isUndead(kind) || ARTHROPOD_KINDS.contains(kind) || AQUATIC_KINDS.contains(kind);
	}

	public static boolean exemptFromRosterBoost(String name) {
		return "wither".equals(name) || "warden".equals(name);
	}

	public static double[] bossHide(String name, double armor, double toughness) {
		if (exemptFromRosterBoost(name)) return new double[] {armor, toughness};
		double a = armor + (armor < 8.0 ? 7.0 : 4.0);
		double t = toughness + (toughness < 4.0 ? 3.0 : 2.0);
		return new double[] {Math.min(30.0, a), Math.min(20.0, t)};
	}

	public static float scaleFor(double healthScale, double extraPlayer, int players, int maxPlayers) {
		int counted = maxPlayers > 0 ? Math.min(players, maxPlayers) : players;
		int extra = Math.max(0, counted - 1);
		return (float) Math.max(0.01, healthScale * (1.0 + extraPlayer * extra));
	}

	public static void update(int id, float scale) {
		SCALES.put(id, scale);
	}

	public static boolean isBoss(int id) {
		return SCALES.containsKey(id);
	}

	public static void setInvulnerable(int id) {
		update(id, Float.POSITIVE_INFINITY);
	}

	public static void clear(int id) {
		SCALES.remove(id);
	}

	public static void clearAll() {
		SCALES.clear();
	}

	public static boolean shrugsOff(int id, String damageTypeId) {
		if (UNSCALED.contains(damageTypeId)) return false;
		Float scale = SCALES.get(id);
		return scale != null && Float.isInfinite(scale);
	}

	public static Float scaledDamage(int id, String damageTypeId, float damage) {
		if (UNSCALED.contains(damageTypeId)) return null;
		Float scale = SCALES.get(id);
		if (scale == null || scale == 0.0f) return null;
		return damage / scale;
	}

	/** Keeps one boss's scale current: give it the config name and fight reach. */
	public static final class Scaling {
		private final String name;
		private final double reach;
		private final double defaultScale;
		private int countdown;

		public Scaling(String name, double reach) {
			this(name, reach, HEALTH_SCALE);
		}

		public Scaling(String name, double reach, double defaultScale) {
			this.name = name;
			this.reach = reach;
			this.defaultScale = defaultScale;
		}

		public void tick(BossContext cx, double share) {
			countdown--;
			if (countdown > 0) return;
			countdown = RECOUNT;
			BossConfig values = ConfigManager.current(name);
			double healthScale = values.ranged("boss.health_scale", defaultScale, 0.01, 1000.0);
			double extra = values.ranged("boss.extra_player_health_scale", EXTRA_PLAYER_HEALTH_SCALE, 0.0, 100.0);
			int maxPlayers = values.count("boss.max_scaled_players", MAX_SCALED_PLAYERS, 0, 1000);
			int players = cx.fighters(reach).size();
			double fight = scaleFor(healthScale, extra, players, maxPlayers);
			if (!exemptFromRosterBoost(name)) {
				int capped = maxPlayers > 0 ? Math.min(players, maxPlayers) : players;
				double factor = 1.0 + extra * Math.max(0, capped - 1);
				fight *= ROSTER_HEALTH_BOOST;
				double vanilla = Math.max(1.0, cx.maxHealth());
				double floor = MIN_EFFECTIVE_HEALTH * factor / vanilla;
				if (fight < floor) fight = floor;
				if (specializedAgainst(BossUtil.kind(cx.entity()))) fight *= UNDEAD_HEALTH_BOOST;
			}
			update(cx.entity().getId(), (float) (fight * share));
		}

		public void refresh() {
			countdown = 0;
		}
	}
}
