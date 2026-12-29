package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.bossevents.CustomBossEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Boss phases: per-phase health share, bar colour, name, delay and rising entity, with the
 * false-end death guard and the saved phase tag.
 */
public final class Phases {
	public static final int TEXT_REVISION = 2;
	public static final String RISING_TAG = "just_another_bosses.rising";
	public static final String PHASE_TAG = "just_another_bosses.phase_";
	public static final String BAR_PREFIX = "just_another_bosses:boss_";
	public static final int BAR_MAX = 1000;
	public static final double BAR_RANGE = 64.0;
	private static final int TITLE_LEAD = 50;
	private static final Identifier SIZE_MODIFIER =
		Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "phase_size");
	private static final Set<String> FINAL = Set.of("minecraft:generic_kill", "minecraft:out_of_world");

	private static final Set<Integer> GUARDED = ConcurrentHashMap.newKeySet();
	private static final Set<Integer> DIED = ConcurrentHashMap.newKeySet();
	private static final Set<Integer> NO_LOOT = ConcurrentHashMap.newKeySet();
	private static final Set<Integer> FAIR = ConcurrentHashMap.newKeySet();
	private static final ConcurrentLinkedQueue<Rise> PENDING = new ConcurrentLinkedQueue<>();

	private Phases() {
	}

	public static final class PhaseSpec {
		public final String key;
		public final String name;
		public final String barColor;
		public final double healthPercent;
		public final Double delaySeconds;
		public final String deathLine;
		public final String riseTitle;
		public final String riseSubtitle;
		public final String textColor;
		public final double size;
		public final String riseLine;

		public PhaseSpec(String key, String name, String barColor, double healthPercent, Double delaySeconds,
				String deathLine, String riseTitle, String riseSubtitle, String textColor, double size,
				String riseLine) {
			this.key = key;
			this.name = name == null ? "" : name;
			this.barColor = barColor == null ? "none" : barColor;
			this.healthPercent = healthPercent;
			this.delaySeconds = delaySeconds;
			this.deathLine = deathLine == null ? "" : deathLine;
			this.riseTitle = riseTitle == null ? "" : riseTitle;
			this.riseSubtitle = riseSubtitle == null ? "" : riseSubtitle;
			this.textColor = textColor == null ? "red" : textColor;
			this.size = size;
			this.riseLine = riseLine == null ? "" : riseLine;
		}

		public String config() {
			StringBuilder text = new StringBuilder();
			text.append("[").append(key).append("]\n");
			text.append("text_revision = ").append(TEXT_REVISION).append('\n');
			text.append("name = \"").append(esc(name)).append("\"\n");
			text.append("bar_color = \"").append(barColor).append("\"\n");
			text.append("health_percent = ").append((long) Math.round(healthPercent)).append('\n');
			text.append("rise_line = \"").append(esc(riseLine)).append("\"\n");
			text.append("death_line = \"").append(esc(deathLine)).append("\"\n");
			text.append("text_color = \"").append(textColor).append("\"\n");
			if (delaySeconds != null) {
				text.append("delay_seconds = ").append((long) Math.round(delaySeconds)).append('\n');
				text.append("rise_title = \"").append(esc(riseTitle)).append("\"\n");
				text.append("rise_subtitle = \"").append(esc(riseSubtitle)).append("\"\n");
			}
			return text.toString();
		}

		private static String esc(String s) {
			return s.replace("\"", "\\\"");
		}

		public Phase load(String boss) {
			BossConfig values = ConfigManager.current(boss);
			String prefix = key + ".";
			String bar = values.text(prefix + "bar_color", barColor);
			BossEvent.BossBarColor parsedBar = parseColor(bar);
			if (parsedBar == null && !bar.trim().equalsIgnoreCase("none")) parsedBar = parseColor(barColor);
			double delay = values.ranged(prefix + "delay_seconds", delaySeconds == null ? 0.0 : delaySeconds, 0.0, 600.0);
			boolean currentText = (int) values.number(prefix + "text_revision", 0.0) >= TEXT_REVISION;
			Phase phase = new Phase();
			phase.name = currentText ? values.text(prefix + "name", name) : name;
			phase.barColor = bar.trim().equalsIgnoreCase("none") ? null : parsedBar;
			phase.healthShare = values.ranged(prefix + "health_percent", healthPercent, 0.0, 100.0) / 100.0;
			phase.delay = (int) Math.round(delay * 20.0);
			phase.deathLine = currentText ? values.text(prefix + "death_line", deathLine) : deathLine;
			phase.riseTitle = currentText ? values.text(prefix + "rise_title", riseTitle) : riseTitle;
			phase.riseSubtitle = currentText ? values.text(prefix + "rise_subtitle", riseSubtitle) : riseSubtitle;
			phase.riseLine = currentText ? values.text(prefix + "rise_line", riseLine) : riseLine;
			phase.textColor = values.text(prefix + "text_color", textColor);
			phase.size = sizesFor(boss, key, values.ranged(prefix + "size", size, 0.1, 10.0));
			return phase;
		}
	}

	public static final class Phase {
		public String name = "";
		public BossEvent.BossBarColor barColor;
		public double healthShare = 1.0;
		public int delay;
		public String deathLine = "";
		public String riseTitle = "";
		public String riseSubtitle = "";
		public String riseLine = "";
		public String textColor = "red";
		public double size = 1.0;

		public String speaker(String own) {
			return name == null || name.isEmpty() ? own : name;
		}
	}

	private static double sizesFor(String boss, String phaseKey, double fallback) {
		BossConfig sizes = ConfigManager.current("sizes");
		boolean fresh = (int) sizes.number("revision", 0.0) >= 1;
		double phase = fresh ? sizes.number("sizes." + boss + "." + phaseKey, -1.0) : -1.0;
		double bossValue = fresh ? sizes.number("sizes." + boss, -1.0) : -1.0;
		double value = phase > 0.0 ? phase : bossValue > 0.0 ? bossValue : fallback;
		return Double.isFinite(value) ? Math.max(0.1, Math.min(20.0, value)) : fallback;
	}

	public static List<Phase> loadAll(List<PhaseSpec> specs, String boss) {
		List<Phase> phases = new ArrayList<>();
		for (PhaseSpec spec : specs) phases.add(spec.load(boss));
		double total = 0.0;
		for (Phase phase : phases) total += phase.healthShare;
		int count = phases.size();
		for (Phase phase : phases) {
			phase.healthShare = total > 0.0 ? phase.healthShare / total : (count > 0 ? 1.0 / count : 1.0);
			phase.healthShare = Math.max(0.01, phase.healthShare);
		}
		return phases;
	}

	public static BossEvent.BossBarColor parseColor(String name) {
		if (name == null) return null;
		return switch (name.trim().toLowerCase(java.util.Locale.ROOT)) {
			case "pink" -> BossEvent.BossBarColor.PINK;
			case "blue" -> BossEvent.BossBarColor.BLUE;
			case "red" -> BossEvent.BossBarColor.RED;
			case "green" -> BossEvent.BossBarColor.GREEN;
			case "yellow" -> BossEvent.BossBarColor.YELLOW;
			case "purple" -> BossEvent.BossBarColor.PURPLE;
			case "white" -> BossEvent.BossBarColor.WHITE;
			default -> null;
		};
	}

	// ---- false end state ----

	public static void guard(int id, boolean on) {
		if (on) GUARDED.add(id);
		else GUARDED.remove(id);
	}

	public static void onDeath(int id, String damageTypeId) {
		if (HealthTracker.isBoss(id) && !FINAL.contains(damageTypeId)) FAIR.add(id);
		if (!FINAL.contains(damageTypeId) && GUARDED.remove(id)) {
			DIED.add(id);
			NO_LOOT.add(id);
		}
	}

	public static boolean noLoot(int id) {
		return NO_LOOT.contains(id);
	}

	/** Marks a phase death's drops cancelled even if its tick had not yet set the guard. */
	public static void markNoLoot(int id) {
		NO_LOOT.add(id);
	}

	public static boolean takeDied(int id) {
		return DIED.remove(id);
	}

	public static boolean takeFair(int id) {
		return FAIR.remove(id);
	}

	public static void forget(int id) {
		GUARDED.remove(id);
		DIED.remove(id);
		NO_LOOT.remove(id);
		FAIR.remove(id);
	}

	public static void clearAllState() {
		GUARDED.clear();
		DIED.clear();
		NO_LOOT.clear();
		FAIR.clear();
		Rise rise;
		while ((rise = PENDING.poll()) != null) {
			if (rise.prelude != null) {
				try {
					rise.prelude.cleanUp();
				} catch (Throwable ignored) {
				}
				rise.prelude = null;
			}
		}
	}

	// ---- pending rises ----

	public interface Prelude {
		int ticks();

		void tick(ServerLevel level, Vec3 at, int t);

		default void cleanUp() {
		}
	}

	public static final class Rise {
		public String dimension;
		public String kind;
		public Vec3 at;
		public int phase;
		public int delay;
		public String title = "";
		public String subtitle = "";
		public String color = "red";
		public double reach = 64.0;
		public boolean titled;
		public String speaker = "";
		public String line = "";
		public boolean spoke;
		public Prelude prelude;

		public Rise(String dimension, String kind, Vec3 at, int phase, int delay) {
			this.dimension = dimension;
			this.kind = kind;
			this.at = at;
			this.phase = phase;
			this.delay = delay;
		}
	}

	public static void schedule(Rise rise) {
		if (rise == null) return;
		if (rise.prelude != null) rise.delay = Math.max(rise.delay, rise.prelude.ticks());
		PENDING.add(rise);
	}

	public static void tickPending(MinecraftServer server) {
		if (server == null || PENDING.isEmpty()) return;
		List<Rise> all = new ArrayList<>();
		Rise r;
		while ((r = PENDING.poll()) != null) all.add(r);
		for (Rise rise : all) {
			rise.delay--;
			ServerLevel level = BossUtil.levelByDimension(server, rise.dimension);
			if (!rise.titled && rise.delay <= TITLE_LEAD) {
				rise.titled = true;
				if (level != null && (!rise.title.isEmpty() || !rise.subtitle.isEmpty())) {
					BossUtil.title(level, rise.at, rise.reach, rise.title, rise.subtitle, rise.color);
				}
			}
			boolean starting = rise.prelude != null ? rise.delay < rise.prelude.ticks() : rise.delay <= 0;
			if (starting && !rise.spoke) {
				rise.spoke = true;
				if (level != null && !rise.line.isEmpty()) {
					BossUtil.say(level, rise.at, rise.speaker, rise.line, rise.color, rise.reach);
				}
			}
			if (rise.prelude != null && level != null && rise.delay < rise.prelude.ticks()) {
				try {
					rise.prelude.tick(level, rise.at, rise.prelude.ticks() - 1 - rise.delay);
				} catch (Throwable t) {
					com.goodday360.justanotherbosses.JustAnotherBossesMod.LOGGER.warn("Phase prelude failed", t);
				}
			}
			if (rise.delay > 0) {
				PENDING.add(rise);
				continue;
			}
			if (rise.prelude != null) {
				try {
					rise.prelude.cleanUp();
				} catch (Throwable ignored) {
				}
				rise.prelude = null;
			}
			if (!raise(server, rise)) {
				rise.delay = 20;
				PENDING.add(rise);
			}
		}
	}

	public static void flushPending(MinecraftServer server) {
		if (server == null) return;
		Rise rise;
		while ((rise = PENDING.poll()) != null) {
			if (rise.prelude != null) {
				try {
					rise.prelude.cleanUp();
				} catch (Throwable ignored) {
				}
				rise.prelude = null;
			}
			raise(server, rise);
		}
	}

	private static boolean raise(MinecraftServer server, Rise rise) {
		ServerLevel level = BossUtil.levelByDimension(server, rise.dimension);
		if (level == null || !level.isLoaded(BlockPos.containing(rise.at))) return false;
		Identifier id = BossUtil.id(rise.kind);
		if (id == null) return false;
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
		if (type == null) return false;
		CompoundTag nbt = new CompoundTag();
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(PHASE_TAG + rise.phase));
		tags.add(StringTag.valueOf(RISING_TAG));
		nbt.put("Tags", tags);
		nbt.putBoolean("PersistenceRequired", true);
		if ("minecraft:warden".equals(rise.kind)) {
			// Rust seeds the Warden brain's dig cooldown because a summoned Warden skips
			// finalizeSpawn; persistence alone only refreshes an existing memory.
			CompoundTag dig = new CompoundTag();
			dig.put("value", new CompoundTag());
			dig.putLong("ttl", 1200L);
			CompoundTag memories = new CompoundTag();
			memories.put("minecraft:dig_cooldown", dig);
			CompoundTag brain = new CompoundTag();
			brain.put("memories", memories);
			nbt.put("Brain", brain);
		}
		Entity entity = Fx.summon(level, rise.kind, rise.at, nbt);
		return entity != null;
	}

	public static boolean takeRising(Entity entity) {
		if (entity == null) return false;
		if (entity.entityTags().contains(RISING_TAG)) {
			entity.removeTag(RISING_TAG);
			return true;
		}
		return false;
	}

	public static boolean isPhaseTag(String tag) {
		if (tag == null || !tag.startsWith(PHASE_TAG)) return false;
		try {
			Integer.parseInt(tag.substring(PHASE_TAG.length()));
			return true;
		} catch (NumberFormatException e) {
			return false;
		}
	}

	public static boolean isMarked(Entity entity, String marker) {
		if (entity == null) return false;
		for (String tag : entity.entityTags()) {
			if (tag.equals(marker) || isPhaseTag(tag)) return true;
		}
		return false;
	}

	public static Integer savedPhase(Entity entity) {
		if (entity == null) return null;
		for (String tag : entity.entityTags()) {
			if (!tag.startsWith(PHASE_TAG)) continue;
			try {
				return Integer.parseInt(tag.substring(PHASE_TAG.length()));
			} catch (NumberFormatException ignored) {
			}
		}
		return null;
	}

	public static void markPhase(Entity entity, int index) {
		if (entity != null) entity.addTag(PHASE_TAG + index);
	}

	public static void applySize(Entity entity, Phase phase) {
		if (!(entity instanceof LivingEntity living)) return;
		AttributeInstance scale = living.getAttribute(Attributes.SCALE);
		if (scale == null) return;
		if (Math.abs(phase.size - 1.0) < 1e-6) {
			scale.removeModifier(SIZE_MODIFIER);
			return;
		}
		scale.addOrUpdateTransientModifier(new AttributeModifier(SIZE_MODIFIER, phase.size - 1.0,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
	}

	public static void clearSize(Entity entity) {
		if (!(entity instanceof LivingEntity living)) return;
		AttributeInstance scale = living.getAttribute(Attributes.SCALE);
		if (scale != null) scale.removeModifier(SIZE_MODIFIER);
	}

	public static void applyName(Entity entity, Phase phase) {
		if (entity == null || phase.name == null || phase.name.isEmpty()) return;
		entity.setCustomName(BossUtil.literal(phase.name));
		entity.setCustomNameVisible(true);
	}

	// ---- custom boss bar ----

	public static final class Bar {
		private CustomBossEvent event;
		private BossEvent.BossBarColor shownColor;
		private String shownName;
		private int shownValue = -1;
		private int viewersIn;
		private MinecraftServer server;

		public void tick(BossContext cx, Phase phase) {
			if (cx == null) return;
			server = cx.server();
			if (phase == null || phase.barColor == null) {
				remove();
				return;
			}
			if (server == null) return;
			String id = BAR_PREFIX + cx.entity().getId();
			if (event == null) {
				Identifier bid = BossUtil.id(id);
				if (bid == null) return;
				CustomBossEvents events = server.getCustomBossEvents();
				event = events.get(bid);
				if (event == null) {
					event = events.create(RandomSource.create(), bid,
						BossUtil.literal(displayName(phase)));
				}
				event.setMax(BAR_MAX);
			}
			float health = Math.max(0.0f, cx.health());
			float max = Math.max(1.0f, cx.maxHealth());
			int value = (int) (Math.max(0.0f, Math.min(1.0f, health / max)) * BAR_MAX);
			String name = displayName(phase);
			if (shownColor != phase.barColor) {
				event.setColor(phase.barColor);
				shownColor = phase.barColor;
			}
			if (!name.equals(shownName)) {
				event.setName(BossUtil.literal(name));
				shownName = name;
			}
			if (value != shownValue) {
				event.setValue(value);
				shownValue = value;
			}
			viewersIn--;
			if (viewersIn <= 0) {
				viewersIn = 20;
				updateViewers(cx);
			}
		}

		private void updateViewers(BossContext cx) {
			if (event == null) return;
			Vec3 from = cx.position();
			List<ServerPlayer> near = new ArrayList<>();
			for (ServerPlayer player : cx.level().players()) {
				if (player.distanceToSqr(from) <= BAR_RANGE * BAR_RANGE) near.add(player);
			}
			for (ServerPlayer player : new ArrayList<>(event.getPlayers())) {
				if (!near.contains(player)) event.removePlayer(player);
			}
			for (ServerPlayer player : near) {
				if (!event.getPlayers().contains(player)) event.addPlayer(player);
			}
		}

		public void remove() {
			shownColor = null;
			shownName = null;
			shownValue = -1;
			viewersIn = 0;
			if (event != null && server != null) {
				try {
					server.getCustomBossEvents().remove(event);
				} catch (Throwable ignored) {
				}
			}
			event = null;
		}
	}

	private static String displayName(Phase phase) {
		return phase.name == null || phase.name.isEmpty() ? "Boss" : phase.name;
	}

	public static void removeBar(MinecraftServer server, int entityId) {
		if (server == null) return;
		try {
			Identifier id = BossUtil.id(BAR_PREFIX + entityId);
			if (id == null) return;
			CustomBossEvent event = server.getCustomBossEvents().get(id);
			if (event != null) server.getCustomBossEvents().remove(event);
		} catch (Throwable ignored) {
		}
	}

	public static void sweepBars(MinecraftServer server) {
		if (server == null) return;
		try {
			for (CustomBossEvent event : new ArrayList<>(server.getCustomBossEvents().getEvents())) {
				String id = event.customId().toString();
				if (id.startsWith(BAR_PREFIX)) server.getCustomBossEvents().remove(event);
			}
		} catch (Throwable ignored) {
		}
	}
}
