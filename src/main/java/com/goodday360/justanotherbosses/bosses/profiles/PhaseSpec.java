package com.goodday360.justanotherbosses.bosses.profiles;

/** One phase of a profile boss: name, bar colour and share of the whole fight's health. */
public record PhaseSpec(String name, String color, double healthPercent, int delayTicks, double size) {
	public static PhaseSpec of(String name, String color, double percent) {
		return new PhaseSpec(name, color, percent, 0, 1.0);
	}

	public static PhaseSpec of(String name, String color, double percent, double delaySeconds) {
		return new PhaseSpec(name, color, percent, (int) Math.round(delaySeconds * 20.0), 1.0);
	}

	public PhaseSpec withSize(double newSize) {
		return new PhaseSpec(name, color, healthPercent, delayTicks, newSize);
	}
}
