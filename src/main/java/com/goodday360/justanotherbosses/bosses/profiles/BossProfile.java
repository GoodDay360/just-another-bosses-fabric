package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.List;

/** Static description of one profile-driven boss. */
public final class BossProfile {
	public final String kind;
	public final String name;
	public final String title;
	public final String marker;
	public final List<PhaseSpec> phases = new ArrayList<>();
	public final List<Move> moves = new ArrayList<>();
	public final int[] phase1Pool;
	public final int[] halfPool;
	public final double reach;
	public final int firstCooldown;
	public final double healthScale;
	public final double baseArmor;
	public final double baseToughness;
	public final double meleeDamage;
	public final double knockback;
	public final double spawnChance;
	public final boolean naturalOnly;
	public final boolean fireResistant;
	public final boolean undead;
	public final boolean defuse;
	public final String sound;
	public final int colorAim;
	public final int colorLock;
	public final AltarSpec altar;
	public final String trait;

	private BossProfile(Builder b) {
		this.kind = b.kind;
		this.name = b.name;
		this.title = b.title;
		this.marker = b.marker;
		this.phases.addAll(b.phases);
		this.moves.addAll(b.moves);
		this.phase1Pool = b.phase1Pool;
		this.halfPool = b.halfPool;
		this.reach = b.reach;
		this.firstCooldown = b.firstCooldown;
		this.healthScale = b.healthScale;
		this.baseArmor = b.baseArmor;
		this.baseToughness = b.baseToughness;
		this.meleeDamage = b.meleeDamage;
		this.knockback = b.knockback;
		this.spawnChance = b.spawnChance;
		this.naturalOnly = b.naturalOnly;
		this.fireResistant = b.fireResistant;
		this.undead = b.undead;
		this.defuse = b.defuse;
		this.sound = b.sound;
		this.colorAim = b.colorAim;
		this.colorLock = b.colorLock;
		this.altar = b.altar;
		this.trait = b.trait;
	}

	public static Builder builder(String kind, String name, String title) {
		return new Builder(kind, name, title);
	}

	/** The boss's default config file text (registered with the engine so files are written). */
	public String defaultConfigText() {
		try (java.io.InputStream in = BossProfile.class.getResourceAsStream(
				"/defaults/just_another_bosses/" + name + ".toml")) {
			if (in != null) return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		} catch (java.io.IOException ignored) {
		}
		StringBuilder b = new StringBuilder();
		b.append("# ").append(title).append(". Saved changes apply within a second.\n\n[boss]\n");
		b.append("health_scale = ").append(healthScale).append('\n');
		b.append("extra_player_health_scale = 0.125\n");
		b.append("max_scaled_players = 6\n");
		b.append("min_cooldown_seconds = 1.5\n");
		b.append("max_cooldown_seconds = 6.0\n");
		b.append("chain_chance = 0.35\n");
		b.append("chain_max_seconds = 1.0\n");
		b.append("max_chain = 2\n");
		b.append("recovery_seconds = 1.5\n");
		b.append("phase1_rate = 0.75\n");
		b.append("enraged_rate = 1.25\n");
		boolean armorBelow = name.equals("husk") || name.equals("copper_golem") || name.equals("snow_golem")
				|| name.equals("iron_golem") || name.equals("piglin_brute");
		b.append("armor_below_health = ").append(armorBelow ? "0.5" : "0.0").append('\n');
		b.append("armor = 12\narmor_toughness = 6\n");
		b.append("base_armor = ").append(baseArmor).append('\n');
		b.append("base_toughness = ").append(baseToughness).append('\n');
		b.append("melee_damage = ").append(meleeDamage).append('\n');
		b.append("knockback_resistance = ").append(knockback).append('\n');
		b.append("\n[spawn]\nchance = ").append(spawnChance).append('\n');
		b.append("natural_only = ").append(naturalOnly).append('\n');
		for (int i = 0; i < phases.size(); i++) {
			PhaseSpec p = phases.get(i);
			b.append("\n[phase_").append(i + 1).append("]\n");
			b.append("name = \"").append(p.name()).append("\"\n");
			b.append("bar_color = \"").append(p.color()).append("\"\n");
			b.append("health_percent = ").append(p.healthPercent()).append('\n');
			if (i > 0) b.append("delay_seconds = ").append(p.delayTicks() / 20.0).append('\n');
		}
		for (Move m : moves) {
			b.append("\n[").append(m.section).append("]\n");
			b.append("damage = ").append(m.damage).append('\n');
			if (m.damage2 > 0) b.append("second_damage = ").append(m.damage2).append('\n');
			b.append("radius = ").append(m.radius).append('\n');
			if (m.radius2 > 0) b.append("inner_radius = ").append(m.radius2).append('\n');
			b.append("width = ").append(m.width).append('\n');
			b.append("angle = ").append(m.angle).append('\n');
			b.append("count = ").append(m.count).append('\n');
			b.append("pulses = ").append(m.pulses).append('\n');
			b.append("windup_seconds = ").append(m.windup / 20.0).append('\n');
			if (m.interval > 1) b.append("interval_seconds = ").append(m.interval / 20.0).append('\n');
			if (m.linger > 0) b.append("linger_seconds = ").append(m.linger / 20.0).append('\n');
			if (m.pulse > 0) b.append("pulse_seconds = ").append(m.pulse / 20.0).append('\n');
			b.append("weight = ").append(m.weight).append('\n');
		}
		return b.toString();
	}

	public static final class Builder {
		private final String kind;
		private final String name;
		private final String title;
		private String marker;
		private final List<PhaseSpec> phases = new ArrayList<>();
		private final List<Move> moves = new ArrayList<>();
		private int[] phase1Pool = new int[0];
		private int[] halfPool = new int[0];
		private double reach = 40;
		private int firstCooldown = 45;
		private double healthScale = 3;
		private double baseArmor;
		private double baseToughness;
		private double meleeDamage = 7;
		private double knockback;
		private double spawnChance;
		private boolean naturalOnly;
		private boolean fireResistant;
		private boolean undead;
		private boolean defuse;
		private String sound = "minecraft:entity.generic.hurt";
		private int colorAim = 0x88ccff;
		private int colorLock = 0xffffff;
		private AltarSpec altar;
		private String trait = "";

		private Builder(String kind, String name, String title) {
			this.kind = kind;
			this.name = name;
			this.title = title;
			this.marker = "just_another_bosses." + name;
		}

		public Builder marker(String marker) {
			this.marker = marker;
			return this;
		}

		public Builder phases(PhaseSpec... specs) {
			for (PhaseSpec s : specs) phases.add(s);
			return this;
		}

		public Builder move(Move move) {
			moves.add(move);
			return this;
		}

		public Builder pool(int... phase1Pool) {
			this.phase1Pool = phase1Pool;
			return this;
		}

		public Builder halfPool(int... halfPool) {
			this.halfPool = halfPool;
			return this;
		}

		public Builder reach(double reach) {
			this.reach = reach;
			return this;
		}

		public Builder firstCooldown(int ticks) {
			this.firstCooldown = ticks;
			return this;
		}

		public Builder health(double scale) {
			this.healthScale = scale;
			return this;
		}

		public Builder body(double armor, double toughness, double melee, double knockback) {
			this.baseArmor = armor;
			this.baseToughness = toughness;
			this.meleeDamage = melee;
			this.knockback = knockback;
			return this;
		}

		public Builder spawn(double chance, boolean naturalOnly) {
			this.spawnChance = chance;
			this.naturalOnly = naturalOnly;
			return this;
		}

		public Builder fireResistant() {
			this.fireResistant = true;
			return this;
		}

		public Builder undead() {
			this.undead = true;
			return this;
		}

		public Builder defuse() {
			this.defuse = true;
			return this;
		}

		public Builder sound(String sound) {
			this.sound = sound;
			return this;
		}

		public Builder colors(int aim, int lock) {
			this.colorAim = aim;
			this.colorLock = lock;
			return this;
		}

		public Builder altar(AltarSpec altar) {
			this.altar = altar;
			return this;
		}

		public Builder trait(String trait) {
			this.trait = trait;
			return this;
		}

		public BossProfile build() {
			if (phases.isEmpty()) {
				phases.add(PhaseSpec.of(title, "red", 100));
			}
			return new BossProfile(this);
		}
	}
}
