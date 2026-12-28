package com.goodday360.justanotherbosses.core;

import com.goodday360.justanotherbosses.JustAnotherBossesMod;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.bossevents.CustomBossEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Shared pure-Java helpers for bosses: damage, particles, sound, text, queries, targeting. */
public final class BossUtil {
	public static final double TAU = Math.PI * 2.0;
	private static final String[] CHAT_COLORS = {
		"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold",
		"gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"
	};

	private BossUtil() {
	}

	// ---- identifiers and kinds ----

	public static Identifier id(String value) {
		if (value == null || value.isEmpty()) return null;
		try {
			Identifier parsed = Identifier.tryParse(value);
			if (parsed != null) return parsed;
			int colon = value.indexOf(':');
			if (colon >= 0) {
				return Identifier.fromNamespaceAndPath(value.substring(0, colon), value.substring(colon + 1));
			}
			return Identifier.withDefaultNamespace(value);
		} catch (Throwable t) {
			return null;
		}
	}

	public static String key(Identifier id) {
		return id == null ? "minecraft:unknown" : id.toString();
	}

	public static String kind(Entity entity) {
		if (entity == null) return "minecraft:unknown";
		Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
		return key == null ? "minecraft:unknown" : key.toString();
	}

	public static String shortKind(Entity entity) {
		String kind = kind(entity);
		int colon = kind.indexOf(':');
		return colon >= 0 ? kind.substring(colon + 1) : kind;
	}

	public static String dimensionId(ServerLevel level) {
		return key(level.dimension().identifier());
	}

	public static String damageTypeId(DamageSource source) {
		if (source == null) return "minecraft:generic";
		try {
			var key = source.typeHolder().unwrapKey();
			if (key.isPresent()) return key.get().identifier().toString();
		} catch (Throwable ignored) {
		}
		try {
			MinecraftServer server = null;
			Entity causing = source.getEntity();
			if (causing != null && causing.level() instanceof ServerLevel sl) server = sl.getServer();
			if (server != null) {
				Identifier id = server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getKey(source.type());
				if (id != null) return id.toString();
			}
		} catch (Throwable ignored) {
		}
		return "minecraft:generic";
	}

	// ---- geometry ----

	public static double distance(Vec3 a, Vec3 b) {
		return Math.sqrt(a.distanceToSqr(b));
	}

	public static Vec3 lift(Vec3 at, double dy) {
		return new Vec3(at.x, at.y + dy, at.z);
	}

	public static Vec3 add(Vec3 at, double x, double y, double z) {
		return new Vec3(at.x + x, at.y + y, at.z + z);
	}

	public static List<Vec3> ring(Vec3 center, double radius, int n, double phase) {
		List<Vec3> out = new ArrayList<>(Math.max(0, n));
		int count = Math.max(1, n);
		for (int i = 0; i < count; i++) {
			double a = phase + i / (double) count * TAU;
			out.add(new Vec3(center.x + radius * Math.cos(a), center.y, center.z + radius * Math.sin(a)));
		}
		return out;
	}

	public static List<Vec3> line(Vec3 from, Vec3 to, int n) {
		int steps = Math.max(2, n) - 1;
		List<Vec3> out = new ArrayList<>(steps + 1);
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			out.add(new Vec3(from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t,
				from.z + (to.z - from.z) * t));
		}
		return out;
	}

	// ---- damage ----

	public static DamageSource damageSource(ServerLevel level, String typeId, Entity causing, Entity direct) {
		if (level == null) return null;
		try {
			MinecraftServer server = level.getServer();
			Identifier id = id(typeId);
			ResourceKey<DamageType> key = ResourceKey.create(Registries.DAMAGE_TYPE, id);
			Holder<DamageType> holder = server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE)
				.getOrThrow(key);
			return new DamageSource(holder, causing, direct);
		} catch (Throwable t) {
			if (causing instanceof LivingEntity living) return level.damageSources().mobAttack(living);
			return level.damageSources().generic();
		}
	}

	public static DamageSource physicalSource(ServerLevel level, Entity attacker) {
		if (attacker instanceof LivingEntity living) {
			if (living instanceof Player player) return level.damageSources().playerAttack(player);
			return level.damageSources().mobAttack(living);
		}
		if (attacker != null) {
			return damageSource(level, "minecraft:mob_attack", attacker, attacker);
		}
		return level.damageSources().generic();
	}

	public static DamageSource soulSource(ServerLevel level, Entity caster) {
		if (caster == null) return level.damageSources().magic();
		return damageSource(level, "minecraft:indirect_magic", caster, caster);
	}

	public static boolean hurt(ServerLevel level, LivingEntity victim, float amount, DamageSource source) {
		return victim != null && source != null && victim.hurtServer(level, source, amount);
	}

	/** Physical (mob/player attack) damage; armor applies and shields can block it. */
	public static boolean physical(ServerLevel level, LivingEntity victim, float amount, Entity direct, Entity attacker) {
		if (level == null || victim == null) return false;
		DamageSource source = attacker != null
			? damageSource(level, attacker instanceof Player ? "minecraft:player_attack" : "minecraft:mob_attack", attacker, direct)
			: level.damageSources().generic();
		return victim.hurtServer(level, source, amount);
	}

	public static boolean physical(ServerLevel level, LivingEntity attacker, LivingEntity victim, float amount) {
		return physical(level, victim, amount, attacker, attacker);
	}

	/** Soul magic damage: ignores armor, cannot be blocked by a shield. */
	public static boolean soul(ServerLevel level, LivingEntity victim, float amount, Entity caster) {
		if (level == null || victim == null) return false;
		return victim.hurtServer(level, soulSource(level, caster), amount);
	}

	public static boolean soul(ServerLevel level, Entity caster, LivingEntity victim, float amount) {
		return soul(level, victim, amount, caster);
	}

	public static boolean magic(ServerLevel level, LivingEntity victim, float amount) {
		return level != null && victim != null && victim.hurtServer(level, level.damageSources().magic(), amount);
	}

	public static boolean hurtByType(ServerLevel level, LivingEntity victim, float amount, String typeId,
			Entity causing, Entity direct) {
		return hurt(level, victim, amount, damageSource(level, typeId, causing, direct));
	}

	// ---- particles and sound ----

	public static void particle(ServerLevel level, ParticleOptions options, double x, double y, double z,
			int count, double sx, double sy, double sz, double speed) {
		if (level == null || options == null) return;
		level.sendParticles(options, x, y, z, count, sx, sy, sz, speed);
	}

	public static void burst(ServerLevel level, ParticleOptions options, Vec3 at, Vec3 spread, double speed, int count) {
		particle(level, options, at.x, at.y, at.z, count, spread.x, spread.y, spread.z, speed);
	}

	public static void burst(ServerLevel level, ParticleOptions options, Vec3 at, double spread, double speed, int count) {
		particle(level, options, at.x, at.y, at.z, count, spread, spread, spread, speed);
	}

	public static void points(ServerLevel level, ParticleOptions options, List<Vec3> points) {
		if (level == null || options == null) return;
		for (Vec3 p : points) {
			level.sendParticles(options, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
	}

	public static void dust(ServerLevel level, float r, float g, float b, float scale, Vec3 at,
			double spread, double speed, int count) {
		int rgb = packColor(r, g, b);
		burst(level, new DustParticleOptions(rgb, Math.max(0.01f, scale)), at, spread, speed, count);
	}

	public static void dustPoints(ServerLevel level, float r, float g, float b, float scale, List<Vec3> points) {
		points(level, new DustParticleOptions(packColor(r, g, b), Math.max(0.01f, scale)), points);
	}

	public static int packColor(float r, float g, float b) {
		int ri = Math.max(0, Math.min(255, Math.round(r * 255)));
		int gi = Math.max(0, Math.min(255, Math.round(g * 255)));
		int bi = Math.max(0, Math.min(255, Math.round(b * 255)));
		return (ri << 16) | (gi << 8) | bi;
	}

	public static SoundEvent soundEvent(String id) {
		Identifier key = id(id);
		if (key == null) return SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("empty"));
		SoundEvent ev = BuiltInRegistries.SOUND_EVENT.getOptional(key).orElse(null);
		if (ev == null) ev = SoundEvent.createVariableRangeEvent(key);
		return ev;
	}

	public static void sound(ServerLevel level, String soundId, Vec3 at, float volume, float pitch) {
		sound(level, soundId, at, SoundSource.HOSTILE, volume, pitch);
	}

	public static void sound(ServerLevel level, String soundId, Vec3 at, SoundSource source, float volume, float pitch) {
		if (level == null || at == null) return;
		level.playSound(null, at.x, at.y, at.z, soundEvent(soundId), source, volume, pitch);
	}

	public static void sound(ServerLevel level, SoundEvent sound, Vec3 at, float volume, float pitch) {
		if (level == null || at == null || sound == null) return;
		level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
	}

	public static void explosion(ServerLevel level, Entity source, double x, double y, double z,
			float radius, boolean fire, boolean breakBlocks) {
		if (level == null) return;
		level.explode(source, x, y, z, radius, fire,
			breakBlocks ? net.minecraft.world.level.Level.ExplosionInteraction.MOB : net.minecraft.world.level.Level.ExplosionInteraction.NONE);
	}

	// ---- text and speech ----

	public static MutableComponent literal(String text) {
		return Component.literal(text == null ? "" : text);
	}

	public static MutableComponent colored(String text, String color) {
		MutableComponent component = Component.literal(text == null ? "" : text);
		return component.setStyle(styleFor(color));
	}

	public static Style styleFor(String color) {
		String c = normalizeColor(color);
		if (c == null) return Style.EMPTY;
		if (c.startsWith("#") && c.length() == 7) {
			try {
				return Style.EMPTY.withColor(TextColor.fromRgb(Integer.parseInt(c.substring(1), 16)));
			} catch (NumberFormatException ignored) {
				return Style.EMPTY;
			}
		}
		try {
			return Style.EMPTY.withColor(ChatFormatting.valueOf(c.toUpperCase(Locale.ROOT)));
		} catch (IllegalArgumentException e) {
			return Style.EMPTY;
		}
	}

	public static String normalizeColor(String color) {
		if (color == null) return null;
		String c = color.trim();
		boolean hex = c.length() == 7 && c.startsWith("#") && c.substring(1).chars().allMatch(ch -> Character.digit(ch, 16) >= 0);
		if (hex) return c;
		for (String known : CHAT_COLORS) if (known.equals(c)) return c;
		return null;
	}

	public static String validColor(String color) {
		String c = normalizeColor(color);
		return c != null ? c : "red";
	}

	private static String escapeJson(String text) {
		if (text == null) return "";
		StringBuilder b = new StringBuilder(text.length());
		for (int i = 0; i < text.length(); i++) {
			char c = text.charAt(i);
			switch (c) {
				case '"' -> b.append("\\\"");
				case '\\' -> b.append("\\\\");
				case '\n' -> b.append("\\n");
				default -> {
					if (!Character.isISOControl(c)) b.append(c);
				}
			}
		}
		return b.toString();
	}

	public static String nearSelector(double reach) {
		return "@a[distance=.." + Math.max(0, Math.round(reach)) + "]";
	}

	public static void tell(ServerPlayer player, String line, String color) {
		if (player == null) return;
		player.sendSystemMessage(colored(line, color));
	}

	public static void tell(LivingEntity entity, String line, String color) {
		if (entity instanceof ServerPlayer player) tell(player, line, color);
		else if (entity != null && entity.level() instanceof ServerLevel level) {
			runCommand(level, entity.position(), "tellraw @s " + jsonText(line, color), 4);
		}
	}

	private static String jsonText(String text, String color) {
		return "{\"text\":\"" + escapeJson(text) + "\",\"color\":\"" + validColor(color) + "\"}";
	}

	public static void say(ServerLevel level, Vec3 at, String speaker, String line, String color, double reach) {
		if (level == null || line == null || line.isEmpty()) return;
		String big;
		String words;
		int split = line.indexOf('|');
		if (split >= 0) {
			big = line.substring(0, split).trim();
			words = line.substring(split + 1).trim();
		} else {
			big = "";
			words = line.trim();
		}
		if (!big.isEmpty()) title(level, at, reach, big, "", color);
		if (!words.isEmpty()) {
			String c = validColor(color);
			String json = "[{\"text\":\"" + escapeJson(speaker) + ": \",\"color\":\"" + c
				+ "\",\"bold\":true},{\"text\":\"" + escapeJson(words) + "\",\"color\":\"" + c
				+ "\",\"italic\":true}]";
			runCommand(level, at, "tellraw " + nearSelector(reach) + " " + json, 4);
		}
	}

	public static void say(BossContext cx, String speaker, String line, String color, double reach) {
		if (cx == null) return;
		say(cx.level(), cx.position(), speaker, line, color, reach);
	}

	public static void title(ServerLevel level, Vec3 at, double reach, String title, String subtitle, String color) {
		if (level == null || at == null) return;
		String c = validColor(color);
		if ((title == null || title.trim().isEmpty()) && (subtitle == null || subtitle.trim().isEmpty())) return;
		String who = nearSelector(reach);
		runCommand(level, at, "title " + who + " times 10 50 20", 4);
		if (subtitle != null && !subtitle.trim().isEmpty()) {
			String line = "{\"text\":\"" + escapeJson(subtitle) + "\",\"color\":\"" + c + "\",\"italic\":true}";
			runCommand(level, at, "title " + who + " subtitle " + line, 4);
		}
		String line = "{\"text\":\"" + escapeJson(title == null ? "" : title) + "\",\"color\":\"" + c + "\"}";
		runCommand(level, at, "title " + who + " title " + line, 4);
	}

	public static void actionBar(ServerPlayer player, String text, String color) {
		if (player == null) return;
		runCommandAs(player, "title @s actionbar " + jsonText(text, color), 4);
	}

	// ---- commands ----

	public static boolean runCommandAs(Entity entity, String command, int permission) {
		if (entity == null || command == null) return false;
		if (!(entity.level() instanceof ServerLevel level)) return false;
		MinecraftServer server = level.getServer();
		if (server == null) return false;
		try {
			CommandSourceStack source;
			if (entity instanceof ServerPlayer sp) {
				source = sp.createCommandSourceStack();
			} else {
				source = server.createCommandSourceStack().withEntity(entity).withPosition(entity.position());
			}
			source = source.withLevel(level).withPermission(LevelBasedPermissionSet.forLevel(
				PermissionLevel.byId(Math.max(0, Math.min(4, permission))))).withSuppressedOutput();
			server.getCommands().performPrefixedCommand(source, command);
			return true;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Command failed: {}", command, t);
			return false;
		}
	}

	public static boolean runCommand(ServerLevel level, Vec3 at, String command, int permission) {
		if (level == null || at == null || command == null) return false;
		MinecraftServer server = level.getServer();
		if (server == null) return false;
		try {
			CommandSourceStack source = server.createCommandSourceStack().withLevel(level).withPosition(at)
				.withPermission(LevelBasedPermissionSet.forLevel(
					PermissionLevel.byId(Math.max(0, Math.min(4, permission))))).withSuppressedOutput();
			server.getCommands().performPrefixedCommand(source, command);
			return true;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Command failed: {}", command, t);
			return false;
		}
	}

	// ---- level, block and entity queries ----

	public static BlockState blockState(ServerLevel level, BlockPos pos) {
		return level == null || pos == null ? null : level.getBlockState(pos);
	}

	public static boolean isLoaded(ServerLevel level, BlockPos pos) {
		return level != null && pos != null && level.isLoaded(pos);
	}

	public static boolean canSeeSky(ServerLevel level, BlockPos pos) {
		return level != null && pos != null && level.canSeeSky(pos);
	}

	public static boolean lineOfSight(ServerLevel level, Vec3 from, Vec3 to) {
		if (level == null || from == null || to == null) return false;
		BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, CollisionContext.empty()));
		return hit == null;
	}

	public static boolean hasCollisions(ServerLevel level, AABB box) {
		if (level == null || box == null) return false;
		BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
		BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
		for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) continue;
			var shape = state.getCollisionShape(level, pos);
			if (shape.isEmpty()) continue;
			for (AABB part : shape.toAabbs()) {
				if (part.move(pos).intersects(box)) return true;
			}
		}
		return false;
	}

	/**
	 * The ground under {@code at}: first surface with air over it, searching down from at (or a
	 * hill's top up to {@code up} above) to {@code down} below, in half-block steps.
	 */
	public static Vec3 groundBelow(ServerLevel level, Vec3 at, double up, double down) {
		if (level == null || at == null) return null;
		if (!level.isLoaded(BlockPos.containing(at))) return null;
		double base = Math.floor(at.y * 2.0) / 2.0;
		double top = base;
		while (top < base + up && hasCollisions(level, airBox(at.x, top, at.z))) {
			top += 0.5;
		}
		int steps = (int) ((top - base + down) * 2.0);
		for (int k = 0; k <= steps; k++) {
			double feet = top - k * 0.5;
			AABB floor = new AABB(at.x - 0.2, feet - 0.25, at.z - 0.2, at.x + 0.2, feet - 0.01, at.z + 0.2);
			boolean open = !hasCollisions(level, airBox(at.x, feet, at.z));
			boolean solid = hasCollisions(level, floor);
			if (open && solid) return new Vec3(at.x, feet, at.z);
		}
		return null;
	}

	private static AABB airBox(double x, double feet, double z) {
		return new AABB(x - 0.2, feet + 0.01, z - 0.2, x + 0.2, feet + 1.0, z + 0.2);
	}

	public static Entity findEntity(MinecraftServer server, int id) {
		if (server == null) return null;
		for (ServerLevel level : server.getAllLevels()) {
			Entity e = level.getEntity(id);
			if (e != null) return e;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getId() == id) return player;
		}
		return null;
	}

	public static ServerLevel levelByDimension(MinecraftServer server, String dimensionId) {
		if (server == null || dimensionId == null) return null;
		for (ServerLevel level : server.getAllLevels()) {
			if (dimensionId(level).equals(dimensionId)) return level;
		}
		return null;
	}

	public static List<Entity> entitiesNear(ServerLevel level, Vec3 center, double radius, Predicate<Entity> filter) {
		if (level == null || center == null) return List.of();
		AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
			center.x + radius, center.y + radius, center.z + radius);
		return level.getEntities((Entity) null, box, e -> e != null && (filter == null || filter.test(e)));
	}

	public static List<LivingEntity> livingNear(ServerLevel level, Vec3 center, double radius) {
		List<LivingEntity> out = new ArrayList<>();
		for (Entity e : entitiesNear(level, center, radius, e -> e instanceof LivingEntity living && living.isAlive())) {
			out.add((LivingEntity) e);
		}
		return out;
	}

	public static List<ServerPlayer> playersNear(ServerLevel level, Vec3 center, double reach) {
		List<ServerPlayer> out = new ArrayList<>();
		if (level == null || center == null) return out;
		double reachSq = reach * reach;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative()
					&& player.distanceToSqr(center) <= reachSq) {
				out.add(player);
			}
		}
		return out;
	}

	// ---- targeting and boss context helpers ----

	public static boolean isAlly(BossContext cx, Entity other) {
		if (cx == null || other == null) return false;
		if (other.getId() == cx.entity().getId() || Fx.isHelper(other)) return true;
		return kind(other).equals(kind(cx.entity()));
	}

	public static boolean hits(BossContext cx, Entity other) {
		if (cx == null || !(other instanceof LivingEntity living) || !living.isAlive()) return false;
		if (isAlly(cx, living)) return false;
		if (living instanceof Player) return true;
		LivingEntity target = cx.target();
		return target != null && target.getId() == living.getId();
	}

	public static List<LivingEntity> victims(BossContext cx, double reach) {
		List<LivingEntity> out = new ArrayList<>();
		if (cx == null) return out;
		Vec3 from = cx.position();
		double reachSq = reach * reach;
		for (ServerPlayer player : cx.fighters(reach)) out.add(player);
		LivingEntity target = cx.target();
		if (target != null && !out.contains(target) && hits(cx, target)
				&& target.distanceToSqr(from) <= reachSq) {
			out.add(target);
		}
		return out;
	}

	public static Vec3 targetPosition(BossContext cx, double reach) {
		if (cx == null) return null;
		LivingEntity target = cx.target();
		if (target == null || isAlly(cx, target)) return null;
		Vec3 at = target.position();
		return distance(at, cx.position()) <= reach ? at : null;
	}

	/** Picks a fighter (or the current target) weighted toward nearer candidates. */
	public static LivingEntity pickTarget(BossContext cx, Rng rng, double reach, Integer lastId) {
		if (cx == null || rng == null) return null;
		Vec3 from = cx.position();
		List<LivingEntity> options = new ArrayList<>();
		for (ServerPlayer player : cx.fighters(reach)) options.add(player);
		LivingEntity current = cx.target();
		if (current != null && !options.contains(current) && hits(cx, current)
				&& distance(current.position(), from) <= reach) {
			options.add(current);
		}
		if (options.isEmpty()) return null;
		double totalWeight = 0.0;
		double[] weights = new double[options.size()];
		for (int i = 0; i < options.size(); i++) {
			LivingEntity candidate = options.get(i);
			double d = Math.max(1.0, distance(candidate.position(), from));
			double w = 1.0 / d;
			if (lastId != null && candidate.getId() == lastId) w *= 0.35;
			weights[i] = w;
			totalWeight += w;
		}
		double roll = rng.unit() * totalWeight;
		LivingEntity chosen = options.get(options.size() - 1);
		for (int i = 0; i < options.size(); i++) {
			roll -= weights[i];
			if (roll <= 0.0) {
				chosen = options.get(i);
				break;
			}
		}
		if (cx.entity() instanceof Mob mob) mob.setTarget(chosen);
		return chosen;
	}

	public static boolean isBoss(LivingEntity entity) {
		return entity != null && HealthTracker.isBoss(entity.getId());
	}

	// ---- boss bars ----

	public static CustomBossEvent bossBar(MinecraftServer server, String id, String title) {
		if (server == null || id == null) return null;
		try {
			Identifier bid = BossUtil.id(id);
			CustomBossEvents events = server.getCustomBossEvents();
			CustomBossEvent event = events.get(bid);
			if (event == null) event = events.create(RandomSource.create(), bid, literal(title == null ? "Boss" : title));
			return event;
		} catch (Throwable t) {
			JustAnotherBossesMod.LOGGER.warn("Could not create boss bar {}", id, t);
			return null;
		}
	}

	public static void removeBossBar(MinecraftServer server, String id) {
		if (server == null || id == null) return;
		try {
			Identifier bid = BossUtil.id(id);
			CustomBossEvent event = server.getCustomBossEvents().get(bid);
			if (event != null) server.getCustomBossEvents().remove(event);
		} catch (Throwable ignored) {
		}
	}

	public static void setBarColor(CustomBossEvent event, BossEvent.BossBarColor color) {
		if (event != null && color != null) event.setColor(color);
	}

	public static void heal(LivingEntity entity, float amount) {
		if (entity != null && amount > 0.0f) entity.heal(amount);
	}

	public static int particleCount(int requested) {
		return Math.max(0, Math.min(requested, 4096));
	}

	public static ColorParticleOption entityEffect(float r, float g, float b) {
		return ColorParticleOption.create((net.minecraft.core.particles.ParticleType<ColorParticleOption>) ParticleTypes.ENTITY_EFFECT, r, g, b);
	}
}
