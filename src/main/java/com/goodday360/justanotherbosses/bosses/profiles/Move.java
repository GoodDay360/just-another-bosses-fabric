package com.goodday360.justanotherbosses.bosses.profiles;

/** One telegraphable attack; the runner turns these fields into a faithful generic shape. */
public final class Move {
	public final String section;
	public final Shape shape;
	public float damage;
	public float damage2;
	public double radius;
	public double radius2;
	public double width = 1.2;
	public double angle = 360;
	public int count = 1;
	public int windup = 24;
	public int interval = 6;
	public int linger;
	public int pulse;
	public int pulses = 1;
	public boolean soul;
	public boolean blockable;
	public double weight = 1.0;
	public double pull;
	public double launch;
	public int effectTicks;
	public int effectAmp;
	public String effect;
	public String summon;
	public int summonCount = 1;
	public int requiredPhase; // 0: any, 1: below half, 2: phase 2 only (informational)
	public String sound;

	public Move(String section, Shape shape) {
		this.section = section;
		this.shape = shape;
	}

	public static Move of(String section, Shape shape) {
		return new Move(section, shape);
	}

	public Move damage(double damage) {
		this.damage = (float) damage;
		return this;
	}

	public Move damage2(double damage2) {
		this.damage2 = (float) damage2;
		return this;
	}

	public Move radius(double radius) {
		this.radius = radius;
		return this;
	}

	public Move radius2(double radius2) {
		this.radius2 = radius2;
		return this;
	}

	public Move width(double width) {
		this.width = width;
		return this;
	}

	public Move angle(double angle) {
		this.angle = angle;
		return this;
	}

	public Move count(int count) {
		this.count = count;
		return this;
	}

	public Move windup(int windup) {
		this.windup = windup;
		return this;
	}

	public Move interval(int interval) {
		this.interval = interval;
		return this;
	}

	public Move linger(int linger) {
		this.linger = linger;
		return this;
	}

	public Move pulse(int pulse) {
		this.pulse = pulse;
		return this;
	}

	public Move pulses(int pulses) {
		this.pulses = pulses;
		return this;
	}

	public Move soul() {
		this.soul = true;
		this.blockable = false;
		return this;
	}

	public Move blockable() {
		this.blockable = true;
		this.soul = false;
		return this;
	}

	public Move weight(double weight) {
		this.weight = weight;
		return this;
	}

	public Move pull(double pull) {
		this.pull = pull;
		return this;
	}

	public Move launch(double launch) {
		this.launch = launch;
		return this;
	}

	public Move effect(String effect, int ticks, int amp) {
		this.effect = effect;
		this.effectTicks = ticks;
		this.effectAmp = amp;
		return this;
	}

	public Move summon(String kind, int count) {
		this.summon = kind;
		this.summonCount = count;
		return this;
	}

	public Move sound(String sound) {
		this.sound = sound;
		return this;
	}
}
