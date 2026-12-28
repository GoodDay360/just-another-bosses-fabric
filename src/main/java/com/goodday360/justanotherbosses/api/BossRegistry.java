package com.goodday360.justanotherbosses.api;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;

/** Registry of boss brains by entity kind. */
public final class BossRegistry {
	public record Registration(String kind, Predicate<LivingEntity> matcher, BossFactory factory) {
	}

	private static final List<Registration> REGISTRATIONS = new ArrayList<>();

	private BossRegistry() {
	}

	public static synchronized void register(String kind, Predicate<LivingEntity> matcher, BossFactory factory) {
		if (kind == null || matcher == null || factory == null) {
			JustAnotherBossesMod.LOGGER.warn("Ignoring incomplete boss registration for {}", kind);
			return;
		}
		String normalized = normalize(kind);
		int existing = 0;
		for (Registration registration : REGISTRATIONS) {
			if (registration.kind().equals(normalized)) existing++;
		}
		REGISTRATIONS.add(new Registration(normalized, matcher, factory));
		if (existing > 0) {
			JustAnotherBossesMod.LOGGER.warn(
				"Duplicate boss registration for {} ({} before, {} total); first matching registration wins",
				normalized, existing, existing + 1);
		}
	}

	public static void register(String kind, BossFactory factory) {
		register(kind, entity -> true, factory);
	}

	public static synchronized List<Registration> registrations() {
		return Collections.unmodifiableList(new ArrayList<>(REGISTRATIONS));
	}

	public static synchronized void clear() {
		REGISTRATIONS.clear();
	}

	public static synchronized BossBrain create(String kind, LivingEntity entity) {
		if (kind == null || entity == null) return null;
		String full = normalize(kind);
		List<String> candidates = new ArrayList<>(2);
		candidates.add(kind);
		if (!full.equals(kind)) candidates.add(full);
		int colon = kind.indexOf(':');
		if (colon >= 0 && colon + 1 < kind.length()) candidates.add(kind.substring(colon + 1));
		for (String candidate : candidates) {
			for (Registration registration : REGISTRATIONS) {
				if (registration.kind().equals(candidate) && registration.matcher().test(entity)) {
					return registration.factory().create(entity);
				}
			}
		}
		return null;
	}

	private static String normalize(String kind) {
		return kind.indexOf(':') < 0 ? "minecraft:" + kind : kind;
	}
}
