package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.ConfigManager;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** The Glacier Bear (rust/src/bosses/polar_bear): Long Winter cold meter, Ice Armor, five moves. */
public final class PolarBearKit implements Kit {
	static final double REACH = 42.0;
	static final int FROST = 0xBFE8FF;
	static final int FREEZE = 0x4D9BFF;
	static final int GLINT = 0xEAF6FF;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(FROST, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(FREEZE, 1.8f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast SNOW_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:entity.polar_bear.warning", new Object[] {"minecraft:snowflake", 3},
		new Object[] {"minecraft:white_ash", 2}, new Object[] {"minecraft:cloud", 2});
	static final Identifier ARMOR_ID = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "ice_armor");
	static final Identifier TOUGH_ID = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "ice_armor_toughness");

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.warning", 0.55f, 4.5f),
		KitCore.hit(0, "block.powder_snow.place", 0.55f, 3.5f),
		KitCore.roll(4, "block.snow.break", 0.55f, 3.0f, 4, 5, 0.05f),
		KitCore.hit(28, "entity.polar_bear.ambient", 0.6f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.warning", 0.45f, 5.0f),
		KitCore.roll(0, "block.powder_snow.break", 0.5f, 3.5f, 5, 7, 0.08f),
		KitCore.roll(4, "entity.polar_bear.growl", 0.5f, 3.5f, 4, 8, 0.07f),
		KitCore.hit(44, "entity.warden.roar", 0.55f, 3.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.glass.break", 0.6f, 4.0f),
		KitCore.roll(4, "block.snow.break", 0.6f, 3.0f, 4, 5, -0.05f),
		KitCore.hit(26, "block.powder_snow.break", 0.6f, 3.5f));
	static final KitCore.Note[] QUAKE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.growl", 0.55f, 4.5f),
		KitCore.hit(0, "entity.polar_bear.warning", 0.7f, 3.0f),
		KitCore.roll(4, "block.snow.break", 0.7f, 2.8f, 2, 4, 0.06f));
	static final KitCore.Note[] QUAKE_HIT = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 4.5f),
		KitCore.hit(0, "entity.generic.explode", 0.7f, 4.0f),
		KitCore.hit(1, "block.powder_snow.break", 0.7f, 3.5f),
		KitCore.hit(2, "entity.polar_bear.hurt", 0.8f, 2.5f));
	static final KitCore.Note[] CHARGE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.warning", 0.6f, 4.5f),
		KitCore.hit(0, "entity.polar_bear.growl", 0.7f, 3.5f),
		KitCore.roll(4, "block.snow.break", 0.7f, 2.8f, 2, 4, 0.06f));
	static final KitCore.Note[] RUSH = KitCore.score(
		KitCore.hit(0, "entity.ravager.roar", 0.6f, 4.0f),
		KitCore.hit(0, "block.powder_snow.break", 0.7f, 3.5f),
		KitCore.hit(1, "entity.player.attack.sweep", 0.9f, 3.5f));
	static final KitCore.Note[] CRASH = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 4.0f),
		KitCore.hit(0, "entity.generic.explode", 0.6f, 3.5f),
		KitCore.hit(1, "block.glass.break", 0.75f, 3.0f));
	static final KitCore.Note[] BLIZZARD_CALL = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.warning", 0.5f, 4.5f),
		KitCore.hit(0, "block.powder_snow.place", 0.6f, 3.5f),
		KitCore.roll(4, "entity.polar_bear.growl", 0.6f, 3.2f, 2, 6, 0.06f));
	static final KitCore.Note[] BLIZZARD_PULSE = KitCore.score(
		KitCore.hit(0, "block.powder_snow.break", 0.7f, 4.0f),
		KitCore.hit(0, "entity.polar_bear.ambient", 0.7f, 3.5f),
		KitCore.hit(1, "entity.wind_charge.wind_burst", 1.2f, 2.5f));
	static final KitCore.Note[] COAT = KitCore.score(
		KitCore.hit(0, "block.powder_snow.place", 0.5f, 4.0f),
		KitCore.hit(0, "block.glass.break", 0.8f, 3.5f),
		KitCore.hit(1, "entity.polar_bear.growl", 0.8f, 3.0f),
		KitCore.roll(4, "block.snow.break", 0.7f, 3.0f, 3, 4, 0.05f));
	static final KitCore.Note[] HIBERNATE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.ambient", 0.45f, 4.5f),
		KitCore.hit(0, "entity.polar_bear.growl", 0.8f, 3.5f),
		KitCore.roll(4, "block.snow.break", 0.8f, 2.5f, 2, 5, 0.05f));
	static final KitCore.Note[] WAKE = KitCore.score(
		KitCore.hit(0, "entity.polar_bear.warning", 0.55f, 4.5f),
		KitCore.hit(0, "entity.polar_bear.hurt", 0.8f, 3.5f),
		KitCore.hit(2, "block.powder_snow.break", 0.7f, 3.0f));

	private static final class ColdEntry {
		float cold;
		boolean applied;
		int freezeIn = 20;
	}

	private final Map<UUID, ColdEntry> cold = new HashMap<>();
	private final List<KitCore.Prop> shards = new ArrayList<>();
	private final List<KitCore.Prop> extra = new ArrayList<>();
	private final List<KitCore.Prop> shell = new ArrayList<>();
	private boolean hot, iceArmor, armorApplied;
	private double spin, spread = 1.0;
	private int tick;
	private KitCore.Playing turnSound;
	private Vec3 blizzardCenter;
	private double blizzardRadius;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 50;
	}

	static double scaled(KitHost h) {
		double base = KitCore.scaleFor(h, "polar_bear", "phase_1", 3.21);
		return base / 3.21;
	}

	static Vec3 groundAt(KitHost h, Vec3 spot) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 0.5), 2.0, 8.0);
		return g != null ? g : spot;
	}

	static Vec3 landing(KitHost h, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(56, (int) (radius * 7.0)));
		List<Vec3> points = new ArrayList<>(KitCore.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.22, radius * grow);
		points.addAll(KitCore.ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
		return points;
	}

	static List<LivingEntity> hitDisc(KitHost h, Vec3 center, double radius, double height, Vec3 from,
			KitCore.Blow blow, float edge) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			double d = KitCore.flatDist(e.position(), center);
			float kk = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
			if (KitCore.land(h, e, from, blow.scale(kk))) struck.add(e);
		}
		return struck;
	}

	static void warn(KitHost h, String sound, Vec3 at, float vol, float pitch) {
		KitCore.sound(h.level(), sound, at, vol, pitch);
	}

	static KitCore.Prop shard(KitHost h, String item, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, item, at, 0f, 0f, KitCore.Pose.sized(scale),
			KitCore.Style.glowing(glow).glide(2));
	}

	private void ensure(KitHost h) {
		if (!shards.isEmpty() || tick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		int glow = hot ? 0x33CCFF : 0xAADDFF;
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(feet.x + 1.9 * Math.cos(a), feet.y + 1.6, feet.z + 1.9 * Math.sin(a));
			KitCore.Prop p = shard(h, "minecraft:packed_ice", at, 0.75f, glow);
			if (p != null) shards.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, shards.size());
		for (int i = 0; i < shards.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.15 + i) * 0.12;
			shards.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)), KitCore.yawOf(new double[] {Math.cos(a), Math.sin(a)}), 0f, true);
		}
		int m = Math.max(1, extra.size());
		for (int i = 0; i < extra.size(); i++) {
			double a = -spin * 1.35 + i / (double) m * KitCore.TAU;
			extra.get(i).glide(h, new Vec3(feet.x + radius * 1.6 * Math.cos(a), feet.y + lift * 0.85,
				feet.z + radius * 1.6 * Math.sin(a)));
		}
		if (!shell.isEmpty()) {
			int sm = shell.size();
			for (int i = 0; i < shell.size(); i++) {
				double a = -spin * 1.2 + i / (double) sm * KitCore.TAU;
				double bob = Math.sin(tick * 0.2 + i) * 0.08;
				shell.get(i).glide(h, new Vec3(feet.x + radius * 0.85 * Math.cos(a), feet.y + lift * 0.7 + bob,
					feet.z + radius * 0.85 * Math.sin(a)), KitCore.yawOf(new double[] {Math.cos(a), Math.sin(a)}), 0f, true);
			}
		}
	}

	private void syncShell(KitHost h) {
		if (iceArmor && shell.isEmpty()) {
			Vec3 feet = h.entity().position();
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * KitCore.TAU;
				Vec3 at = new Vec3(feet.x + Math.cos(a), feet.y + 1.1, feet.z + Math.sin(a));
				KitCore.Prop p = shard(h, "minecraft:blue_ice", at, 0.85f, GLINT);
				if (p != null) shell.add(p);
			}
		} else if (!iceArmor && !shell.isEmpty()) {
			for (KitCore.Prop p : shell) p.remove(h);
			shell.clear();
		}
	}

	private void applyArmor(KitHost h, boolean on, double bonus, double toughness) {
		if (on) {
			AttributeInstance armor = h.entity().getAttribute(Attributes.ARMOR);
			if (armor != null) armor.addOrUpdateTransientModifier(new AttributeModifier(ARMOR_ID, bonus, AttributeModifier.Operation.ADD_VALUE));
			AttributeInstance tough = h.entity().getAttribute(Attributes.ARMOR_TOUGHNESS);
			if (tough != null) tough.addOrUpdateTransientModifier(new AttributeModifier(TOUGH_ID, toughness, AttributeModifier.Operation.ADD_VALUE));
			iceArmor = true;
			armorApplied = true;
		} else if (armorApplied) {
			AttributeInstance armor = h.entity().getAttribute(Attributes.ARMOR);
			if (armor != null) armor.removeModifier(ARMOR_ID);
			AttributeInstance tough = h.entity().getAttribute(Attributes.ARMOR_TOUGHNESS);
			if (tough != null) tough.removeModifier(TOUGH_ID);
			iceArmor = false;
			armorApplied = false;
		}
	}

	void addCold(KitHost h, LivingEntity e, float amount) {
		if (!(e instanceof ServerPlayer p)) return;
		ColdEntry c = cold.computeIfAbsent(p.getUUID(), id -> new ColdEntry());
		c.cold = Math.max(0.0f, Math.min(100.0f, c.cold + amount));
	}

	void setBlizzard(Vec3 center, double radius) {
		blizzardCenter = center;
		blizzardRadius = radius;
	}

	void clearBlizzard() {
		blizzardCenter = null;
		blizzardRadius = 0;
	}

	void setIceArmor(KitHost h, boolean on, double armor, double tough) {
		applyArmor(h, on, armor, tough);
	}

	void forgetCold(KitHost h) {
		clearBlizzard();
		if (armorApplied) applyArmor(h, false, 0, 0);
		iceArmor = false;
		for (UUID id : new ArrayList<>(cold.keySet())) {
			ColdEntry e = cold.get(id);
			if (e != null && e.applied) {
				LivingEntity p = h.level().getPlayerByUUID(id);
				if (p != null) KitCore.removeEffect(p, "minecraft:slowness");
			}
		}
		cold.clear();
	}

	private void tickCold(KitHost h, int phase) {
		Values v = h.values();
		double scale = scaled(h);
		double baseRadius = v.ranged("cold.aura_radius", 8.0, 2.0, 20.0) * scale;
		double auraRadius = baseRadius * (phase >= 1 ? 1.25 : 1.0) * (iceArmor ? 1.15 : 1.0);
		float rate = (float) (v.ranged("cold.aura_rate", 0.65, 0.01, 10.0)
			* (phase >= 1 ? v.ranged("cold.phase2_multiplier", 1.5, 1.0, 5.0) : 1.0)
			* (iceArmor ? 1.5 : 1.0));
		float fieldMult = (float) v.ranged("cold.field_multiplier", 3.0, 1.0, 10.0);
		float decay = (float) v.ranged("cold.decay_rate", 0.25, 0.01, 5.0);
		float fireMult = (float) v.ranged("cold.fire_decay_multiplier", 4.0, 1.0, 20.0);
		float freezeDamage = (float) v.ranged("cold.freeze_damage", 2.0, 0.0, 100.0);
		int freezeEvery = (int) v.ranged("cold.freeze_every_ticks", 20.0, 4.0, 200.0);
		Vec3 bear = h.entity().position();
		List<ServerPlayer> players = h.cx().fighters(64.0);
		Set<UUID> seen = new HashSet<>();
		for (ServerPlayer p : players) {
			Vec3 pos = p.position();
			if (KitCore.flatDist(pos, bear) > 64.0) continue;
			seen.add(p.getUUID());
			ColdEntry e = cold.computeIfAbsent(p.getUUID(), id -> new ColdEntry());
			if (e.cold > 0 && e.applied && !KitCore.hasEffect(p, "minecraft:slowness")) {
				e.cold = 0;
				e.freezeIn = freezeEvery;
			}
			boolean inAura = KitCore.flatDist(pos, bear) <= auraRadius;
			boolean inField = blizzardCenter != null && KitCore.flatDist(pos, blizzardCenter) <= blizzardRadius;
			boolean onFire = p.getRemainingFireTicks() > 0;
			if ((inAura || inField) && !onFire) {
				float gain = rate * (inField ? fieldMult : 1.0f);
				if (e.cold < 100.0f) {
					e.cold = Math.min(100.0f, e.cold + gain);
					if (e.cold >= 100.0f) e.freezeIn = freezeEvery;
				}
			} else if (onFire) {
				e.cold = Math.max(0.0f, e.cold - decay * fireMult);
			} else {
				e.cold = Math.max(0.0f, e.cold - decay);
			}
			if (e.cold >= 15.0f) {
				int amp = e.cold >= 90 ? 3 : e.cold >= 65 ? 2 : e.cold >= 40 ? 1 : 0;
				KitCore.applyEffect(p, "minecraft:slowness", 30, amp);
				if (e.cold >= 100.0f) {
					e.freezeIn--;
					if (e.freezeIn <= 0) {
						e.freezeIn = freezeEvery;
						BossUtil.hurtByType(h.level(), p, freezeDamage, "minecraft:freeze", h.entity(), h.entity());
						KitCore.sound(h.level(), "entity.player.hurt_freeze", KitCore.up(pos, 1.0), 1.6f, 1.0f);
					}
				}
				double tier = Math.max(1.0, Math.min(4.0, e.cold / 25.0));
				List<Vec3> ring = KitCore.ring(KitCore.up(pos, 0.12), 0.45 + 0.18 + 0.18 * (tier - 1.0), 10, e.cold * 0.01);
				KitCore.draw(h, KitCore.Look.dust(0xBFE9FF, 1.2f), ring, false);
				if (((int) e.cold) % 12 < 2) {
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.3, 0.4, 0.3).count(1),
						KitCore.up(pos, 1.2), false);
				}
			} else {
				KitCore.removeEffect(p, "minecraft:slowness");
			}
			e.applied = e.cold >= 15.0f;
		}
		Iterator<Map.Entry<UUID, ColdEntry>> it = cold.entrySet().iterator();
		while (it.hasNext()) {
			if (!seen.contains(it.next().getKey())) it.remove();
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		tick = 1;
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.0, 16, KitCore.Look.dust(FROST, 1.7f))
			.trail(KitCore.Look.of("minecraft:snowflake")));
		KitCore.stage(h, new KitCore.Column(at, 4.4, 0.8, 14, 24,
			KitCore.Look.of("minecraft:snowflake").spread(0.2, 0.35, 0.2)));
		KitCore.blast(h, KitCore.up(feet, 0.6), new KitCore.Blast(3.0f, "minecraft:explosion",
			"minecraft:block.powder_snow.place", new Object[] {"minecraft:snowflake", 3},
			new Object[] {"minecraft:white_ash", 2}));
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		float frac = h.entity().getMaxHealth() <= 0 ? 0 : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		tickCold(h, phase);
		if (enr && !hot) {
			hot = true;
			for (KitCore.Prop p : shards) p.remove(h);
			shards.clear();
			tick = 0;
		}
		syncShell(h);
		ensure(h);
		tick++;
		spin += hot ? 0.2 : 0.1;
		if (tick % 2 == 0) {
			double radius = (enr ? 2.2 : 1.9) * spread;
			place(h, radius, 1.6);
		}
		if (tick % 4 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.9, 0.5, 0.9).count(1),
				KitCore.up(feet, 1.2), false);
			if (h.rng().unit() < 0.3) {
				KitCore.puff(h, KitCore.Look.dust(FROST, 1.1f).spread(0.8, 0.4, 0.8).count(1),
					KitCore.up(feet, 0.8), false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(feet, 8.0, 5.0, 42, 6, true,
				KitCore.Look.of("minecraft:snowflake")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 1.2))) turnSound = null;
		tick++;
		if (t < 38) spread = 1.0 + 2.2 * KitCore.easeOut(t / 28.0);
		else spread = 1.0 + 2.2 * (1.0 - KitCore.easeIn((t - 38) / 6.0));
		if (t % 2 == 0) place(h, 1.9 * spread, 1.6 + 0.4 * (spread - 1.0));
		if (t == 38 && extra.isEmpty()) {
			hot = true;
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * KitCore.TAU;
				Vec3 spot = new Vec3(feet.x + 3.0 * Math.cos(a), feet.y + 1.4, feet.z + 3.0 * Math.sin(a));
				KitCore.Prop p = shard(h, "minecraft:blue_ice", spot, 0.65f, 0x33CCFF);
				if (p != null) extra.add(p);
			}
		}
		if (t == 42) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), KitCore.up(feet, 1.4), true);
			KitCore.blast(h, KitCore.up(feet, 1.0), new KitCore.Blast(5.5f, "minecraft:explosion_emitter",
				"minecraft:entity.polar_bear.warning", new Object[] {"minecraft:snowflake", 3},
				new Object[] {"minecraft:white_ash", 2}, new Object[] {"minecraft:cloud", 2}));
			KitCore.stage(h, new KitCore.Shockwave(at, 12.0, 16, KitCore.Look.dust(FROST, 1.8f))
				.trail(KitCore.Look.of("minecraft:snowflake")));
			KitCore.stage(h, new KitCore.Column(at, 9.0, 0.8, 6, 14,
				KitCore.Look.of("minecraft:white_ash").spread(0.2, 0.4, 0.2)));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.Prop.removeAll(h, shards);
		KitCore.Prop.removeAll(h, extra);
		KitCore.Prop.removeAll(h, shell);
		forgetCold(h);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 8.0, 0.7, 18, 34,
			KitCore.Look.of("minecraft:snowflake").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 11.0 : 5.0, 18, KitCore.Look.dust(FROST, 1.8f))
			.trail(KitCore.Look.of("minecraft:white_ash")));
		KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(last ? 5.0f : 2.5f, "minecraft:explosion",
			"minecraft:entity.polar_bear.death", new Object[] {"minecraft:snowflake", 3},
			new Object[] {"minecraft:white_ash", 3}, new Object[] {"minecraft:cloud", 1}));
		if (last) KitCore.Debris.burst(h, "minecraft:packed_ice", at, 6, 0.5, 0.24f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, shards);
		KitCore.Prop.removeAll(h, extra);
		KitCore.Prop.removeAll(h, shell);
		forgetCold(h);
		turnSound = null;
		hot = false;
		spread = 1.0;
		tick = 0;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0 && h.profile().phase1Pool.length > 0) {
			for (int i : h.profile().phase1Pool) pool.add(i);
		} else if (phase == 0 && frac > 0.5f && h.profile().halfPool.length > 0) {
			for (int i : h.profile().halfPool) pool.add(i);
		} else {
			for (int i = 0; i < 5; i++) pool.add(i);
		}
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			double w = pool.get(i) == lastAbility && pool.size() > 1 ? 0.35 : 1.0;
			weights[i] = w;
			total += w;
		}
		double roll = h.rng().unit() * total;
		int index = pool.get(pool.size() - 1);
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll < 0) {
				index = pool.get(i);
				break;
			}
		}
		boolean enr = phase > 0 || frac <= 0.5f;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		double k = scaled(h);
		KitAttack attack = switch (index) {
			case 0 -> SnowQuake.start(this, h, h.rng(), enr, k);
			case 1 -> IceCharge.start(this, h, h.rng(), focus, enr, k);
			case 2 -> BlizzardAura.start(this, h, h.rng(), enr, k);
			case 3 -> IceArmorMove.start(this, h, enr, k);
			case 4 -> HibernateMove.start(this, h, enr, k);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class SnowQuake implements KitAttack {
		final PolarBearKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double radius, push, lift, k;
		float damage, edge, cold;
		int left, total, settle, tick;
		boolean warned, settlePhase;
		Vec3 center;

		private SnowQuake(PolarBearKit kit) { this.kit = kit; }

		static SnowQuake start(PolarBearKit kit, KitHost h, Rng rng, boolean enraged, double k) {
			Values v = h.values();
			SnowQuake a = new SnowQuake(kit);
			a.k = k;
			a.radius = v.ranged("snow_quake.radius", 8.5, 2.0, 14.0);
			a.damage = (float) v.ranged("snow_quake.damage", 13.5, 0.0, 1000.0);
			a.edge = (float) v.ranged("snow_quake.edge_share", 0.4, 0.0, 1.0);
			int wind = (int) Math.round(v.ranged("snow_quake.windup_seconds", 1.05, 0.2, 10.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.84);
			a.push = v.ranged("snow_quake.push", 0.8, 0.0, 5.0);
			a.lift = v.ranged("snow_quake.lift", 0.7, 0.0, 3.0);
			a.cold = (float) v.ranged("snow_quake.cold", 25.0, 0.0, 100.0);
			a.center = groundAt(h, h.entity().position());
			a.total = Math.max(LOCK + 4, KitCore.windup(rng, Math.max(wind - 6, LOCK + 4), 6, 0.2));
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), QUAKE_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!settlePhase) {
				double rad = radius * k;
				PALETTE.draw(h, markPoints(center, rad, left, total), left);
				if (left % 4 == 0) {
					List<Vec3> swirl = KitCore.ring(KitCore.up(center, 0.14), rad * 0.6, 16, left * 0.1);
					KitCore.draw(h, KitCore.Look.of("minecraft:snowflake").spread(0.15, 0.1, 0.15).count(1), swirl, false);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					warn(h, "entity.polar_bear.warning", KitCore.up(center, 1.0), 2.0f, 1.0f);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(damage, false, push, lift);
					hitDisc(h, center, rad, 4.0 * k, center, blow, edge);
					for (LivingEntity e : KitCore.within(h, center, rad, 4.0 * k)) kit.addCold(h, e, cold);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), KitCore.up(center, 0.7), true);
					KitCore.blast(h, KitCore.up(center, 0.4), SNOW_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), rad + 1.8, 10,
						KitCore.Look.dust(FROST, 1.8f)).trail(KitCore.Look.of("minecraft:snowflake")));
					KitCore.stage(h, new KitCore.Column(KitCore.up(center, 0.05), 4.0 * k, 0.8 * k, 4, 6,
						KitCore.Look.block("minecraft:snow_block").spread(0.25, 0.3, 0.25)));
					KitCore.draw(h, KitCore.Look.block("minecraft:snow_block").spread(0.3, 0.15, 0.3).count(2),
						KitCore.ring(KitCore.up(center, 0.3), rad * 0.8, 18, 0.0), true);
					voices.play(KitCore.up(center, 0.7), QUAKE_HIT);
					settlePhase = true;
					settle = 10;
				} else left--;
			} else {
				voices.tick(h.level());
				if (settle <= 1) return true;
				settle--;
				return false;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class IceCharge implements KitAttack {
		final PolarBearKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, length, half, crashRadius, k;
		float damage, crashDamage, cold, crashCold, edge;
		int wind, jitter, dash, left, total, settle, tick, mode;
		boolean warned;
		double[] dir;
		Vec3 start;

		private IceCharge(PolarBearKit kit) { this.kit = kit; }

		static IceCharge start(PolarBearKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			IceCharge a = new IceCharge(kit);
			a.k = k;
			a.focus = focus;
			a.range = v.ranged("ice_charge.range", 40.0, 8.0, 64.0);
			a.length = v.ranged("ice_charge.length", 15.0, 4.0, 30.0);
			a.half = v.ranged("ice_charge.half_width", 1.7, 0.4, 5.0);
			a.damage = (float) v.ranged("ice_charge.damage", 16.0, 0.0, 1000.0);
			int wind = (int) Math.round(v.ranged("ice_charge.windup_seconds", 1.0, 0.2, 10.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.84);
			a.wind = wind;
			a.jitter = 6;
			a.dash = (int) v.ranged("ice_charge.dash_ticks", 9.0, 2.0, 30.0);
			a.crashRadius = v.ranged("ice_charge.crash_radius", 4.2, 1.0, 8.0);
			a.crashDamage = (float) v.ranged("ice_charge.crash_damage", 11.5, 0.0, 1000.0);
			a.edge = (float) v.ranged("ice_charge.edge_share", 0.4, 0.0, 1.0);
			a.cold = (float) v.ranged("ice_charge.cold", 25.0, 0.0, 100.0);
			a.crashCold = (float) v.ranged("ice_charge.crash_cold", 15.0, 0.0, 100.0);
			Vec3 aim = KitCore.aimAt(h, focus, a.range * 1.5);
			if (aim == null) return null;
			Vec3 target = landing(h, aim);
			a.start = groundAt(h, h.entity().position());
			a.dir = KitCore.flatDir(a.start, target);
			a.left = Math.max(LOCK + 4, KitCore.windup(rng, Math.max(a.wind - 6, LOCK + 4), 6, 0.2));
			a.total = a.left;
			a.voices.play(h.entity().getEyePosition(), CHARGE_OPEN);
			return a;
		}

		List<Vec3> strip(double[] dir, int left, int total) {
			double len = length * k, halfW = half * k;
			Vec3 from = KitCore.up(start, 0.12);
			List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, len, halfW, 13, 3));
			double grow = Math.max(0.05, Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			pts.addAll(KitCore.line(from, KitCore.up(KitCore.ahead(start, dir, len * grow), 0.12), 9));
			return pts;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				if (left > LOCK) {
					Vec3 aim = KitCore.aimAt(h, focus, range * 1.5);
					if (aim != null) dir = KitCore.flatDir(start, landing(h, aim));
				}
				PALETTE.draw(h, strip(dir, left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					warn(h, "entity.polar_bear.growl", KitCore.up(start, 1.0), 2.0f, 1.1f);
				}
				if (left <= 1) {
					double len = length * k, halfW = half * k;
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.1, 0.6);
					KitCore.lane(h, start, dir, len, halfW, 3.6 * k, blow);
					for (LivingEntity e : KitCore.within(h, KitCore.ahead(start, dir, len * 0.5), len * 0.5 + halfW + 1.0, 3.6 * k)) {
						if (KitCore.onLane(start, dir, len, halfW, e.position())) kit.addCold(h, e, cold);
					}
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), KitCore.up(start, 1.0), true);
					voices.play(KitCore.up(start, 1.0), RUSH);
					mode = 1;
					left = dash;
					total = dash;
				} else left--;
			} else if (mode == 1) {
				double len = length * k;
				double progress = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
				Vec3 pos = KitCore.ahead(start, dir, len * progress);
				h.entity().teleportTo(pos.x, pos.y + 0.1, pos.z);
				KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.5 * k, 0.5 * k, 0.5 * k).count(3),
					KitCore.up(pos, 1.0 * k), true);
				KitCore.puff(h, KitCore.Look.block("minecraft:snow_block").spread(0.4 * k, 0.2, 0.4 * k).speed(0.1).count(3),
					KitCore.up(pos, 0.3), true);
				if (left <= 1) {
					Vec3 end = KitCore.ahead(start, dir, len);
					double rad = crashRadius * k;
					KitCore.Blow blow = new KitCore.Blow(crashDamage, false).push(0.9, 0.5);
					hitDisc(h, end, rad, 3.5 * k, end, blow, edge);
					for (LivingEntity e : KitCore.within(h, end, rad, 3.5 * k)) kit.addCold(h, e, crashCold);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), KitCore.up(end, 0.8), true);
					KitCore.blast(h, KitCore.up(end, 0.4), SNOW_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(end, 0.08), rad + 1.4, 9,
						KitCore.Look.dust(FROST, 1.7f)).trail(KitCore.Look.of("minecraft:snowflake")));
					KitCore.draw(h, KitCore.Look.block("minecraft:snow_block").spread(0.3, 0.15, 0.3).count(2),
						KitCore.ring(KitCore.up(end, 0.3), rad * 0.8, 14, 0.0), true);
					voices.play(KitCore.up(end, 0.8), CRASH);
					mode = 2;
					settle = 12;
				} else left--;
			} else {
				voices.tick(h.level());
				if (settle <= 1) return true;
				settle--;
				return false;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class BlizzardAura implements KitAttack {
		final PolarBearKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double radius, k;
		int wind, duration, pulseEvery, left, total, tick, pulseIn, settle, mode;
		float pulseDamage, cold;
		boolean warned;
		Vec3 center;

		private BlizzardAura(PolarBearKit kit) { this.kit = kit; }

		static BlizzardAura start(PolarBearKit kit, KitHost h, Rng rng, boolean enraged, double k) {
			Values v = h.values();
			BlizzardAura a = new BlizzardAura(kit);
			a.k = k;
			int wind = (int) Math.round(v.ranged("blizzard_aura.windup_seconds", 0.9, 0.1, 30.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.84);
			a.radius = v.ranged("blizzard_aura.radius", 11.0, 3.0, 16.0);
			a.duration = Math.max(10, (int) Math.round(v.ranged("blizzard_aura.duration_seconds", 6.0, 0.1, 30.0) * 20.0));
			a.pulseEvery = Math.max(6, (int) Math.round(v.ranged("blizzard_aura.pulse_seconds", 1.0, 0.1, 30.0) * 20.0));
			a.pulseDamage = (float) v.ranged("blizzard_aura.pulse_damage", 7.5, 0.0, 1000.0);
			a.cold = (float) v.ranged("blizzard_aura.cold", 15.0, 0.0, 100.0);
			a.center = groundAt(h, h.entity().position());
			a.total = Math.max(LOCK + 4, KitCore.windup(rng, Math.max(wind - 4, LOCK + 4), 5, 0.2));
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), BLIZZARD_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			double rad = radius * k;
			if (mode == 0) {
				PALETTE.draw(h, markPoints(center, rad, left, total), left);
				if (left % 3 == 0) {
					List<Vec3> swirl = KitCore.ring(KitCore.up(center, 0.14), rad * 0.7, 18, left * 0.08);
					KitCore.draw(h, KitCore.Look.of("minecraft:snowflake").spread(0.15, 0.1, 0.15).count(1), swirl, false);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					warn(h, "entity.polar_bear.warning", KitCore.up(center, 1.0), 2.0f, 1.0f);
				}
				if (left <= 1) {
					kit.setBlizzard(center, rad);
					mode = 1;
					left = duration;
					pulseIn = 4;
				} else left--;
			} else if (mode == 1) {
				kit.setBlizzard(center, rad);
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.12), rad, 28, tick * 0.02);
				KitCore.draw(h, KitCore.Look.dust(FREEZE, 1.8f), ring, true);
				if (tick % 2 == 0) {
					List<Vec3> inner = KitCore.ring(KitCore.up(center, 0.14), rad * 0.65, 16, -tick * 0.05);
					KitCore.draw(h, KitCore.Look.dust(FROST, 1.3f), inner, false);
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(rad * 0.6, 0.5, rad * 0.6).count(4),
						KitCore.up(center, 1.5 * k), false);
				}
				pulseIn--;
				if (pulseIn <= 0) {
					pulseIn = pulseEvery;
					KitCore.Blow blow = new KitCore.Blow(pulseDamage, true).push(0.0, 0.15);
					hitDisc(h, center, rad, 3.5 * k, center, blow, 0.8f);
					for (LivingEntity e : KitCore.within(h, center, rad, 3.5 * k)) kit.addCold(h, e, cold);
					KitCore.draw(h, KitCore.Look.of("minecraft:cloud").spread(0.3, 0.2, 0.3).count(2),
						KitCore.ring(KitCore.up(center, 0.4), rad * 0.7, 16, 0.0), true);
					KitCore.sound(h.level(), "block.powder_snow.break", KitCore.up(center, 0.8), 2.0f, 1.1f);
					voices.play(h.entity().getEyePosition(), BLIZZARD_PULSE);
				}
				if (left <= 1) {
					kit.clearBlizzard();
					mode = 2;
					settle = 8;
				} else left--;
			} else {
				voices.tick(h.level());
				if (settle <= 1) return true;
				settle--;
				return false;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			kit.clearBlizzard();
		}
	}

	static final class IceArmorMove implements KitAttack {
		final PolarBearKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double k, armorBonus, toughnessBonus, fireMult;
		int duration, wind, left, total, tick, mode;
		boolean applied;

		private IceArmorMove(PolarBearKit kit) { this.kit = kit; }

		static IceArmorMove start(PolarBearKit kit, KitHost h, boolean enraged, double k) {
			Values v = h.values();
			IceArmorMove a = new IceArmorMove(kit);
			a.k = k;
			a.duration = Math.max(10, (int) Math.round(v.ranged("ice_armor.duration_seconds", 6.0, 0.1, 30.0) * 20.0));
			int wind = (int) Math.round(v.ranged("ice_armor.windup_seconds", 0.5, 0.1, 30.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.8);
			a.wind = wind;
			a.armorBonus = v.ranged("ice_armor.armor_bonus", 10.0, 0.0, 30.0);
			a.toughnessBonus = v.ranged("ice_armor.toughness_bonus", 5.0, 0.0, 20.0);
			a.fireMult = v.ranged("ice_armor.fire_melt_multiplier", 2.0, 1.0, 10.0);
			a.total = Math.max(4, wind);
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), COAT);
			return a;
		}

		private void apply(KitHost h, boolean on) {
			if (on) {
				kit.setIceArmor(h, true, armorBonus, toughnessBonus);
				applied = true;
			} else if (applied) {
				kit.setIceArmor(h, false, 0, 0);
				applied = false;
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				double frac = 1.0 - left / (double) Math.max(1, total);
				Vec3 feet = h.entity().position();
				List<Vec3> ring = KitCore.ring(KitCore.up(feet, 0.15), 0.8 + 1.4 * frac, 16, left * 0.12);
				KitCore.draw(h, KitCore.Look.dust(FROST, 1.5f), ring, true);
				if (left % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.9, 0.5, 0.9).count(3),
						KitCore.up(feet, 1.2 * k), true);
				}
				if (left <= 1) {
					apply(h, true);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLINT), h.entity().getEyePosition(), true);
					mode = 1;
					left = duration;
					total = duration;
				} else left--;
			} else if (mode == 1) {
				boolean burning = h.entity().getRemainingFireTicks() > 0;
				int step = 1;
				if (burning) {
					int extra = Math.max(0, (int) Math.round(fireMult - 1.0));
					step += extra;
					if (applied && left % 2 == 0) {
						Vec3 feet = h.entity().position();
						KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(0.7, 0.5, 0.7).count(3),
							KitCore.up(feet, 1.4 * k), true);
					}
				}
				if (left <= step) {
					apply(h, false);
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(1.0, 0.6, 1.0).count(10),
						KitCore.up(feet, 1.2 * k), true);
					mode = 2;
				} else left -= step;
			} else {
				voices.tick(h.level());
				return true;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			apply(h, false);
		}
	}

	static final class HibernateMove implements KitAttack {
		final PolarBearKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double k;
		int hibernate, wake, healEvery, left, healIn, tick, mode, subLeft;
		float healPerSec, lastHealth;

		private HibernateMove(PolarBearKit kit) { this.kit = kit; }

		static HibernateMove start(PolarBearKit kit, KitHost h, boolean enraged, double k) {
			Values v = h.values();
			HibernateMove a = new HibernateMove(kit);
			a.k = k;
			int hib = (int) Math.round(v.ranged("hibernate.hibernate_seconds", 4.5, 0.1, 30.0) * 20.0);
			if (enraged) hib = (int) Math.round(hib * 0.9);
			a.hibernate = hib;
			a.wake = (int) Math.round(v.ranged("hibernate.wake_seconds", 2.0, 0.1, 30.0) * 20.0);
			a.healPerSec = (float) v.ranged("hibernate.heal_per_second", 2.5, 0.0, 100.0);
			a.healEvery = (int) v.ranged("hibernate.heal_every_ticks", 10.0, 2.0, 40.0);
			a.left = Math.max(10, a.hibernate);
			a.healIn = a.healEvery;
			a.lastHealth = h.entity().getHealth();
			a.voices.play(h.entity().getEyePosition(), HIBERNATE_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				float health = h.entity().getHealth();
				if (health < lastHealth - 0.001f) {
					kit.setIceArmor(h, false, 0, 0);
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.9, 0.6, 0.9).speed(0.05).count(16),
						KitCore.up(feet, 1.2 * k), true);
					voices.play(h.entity().getEyePosition(), WAKE);
					mode = 1;
					subLeft = Math.max(4, wake);
				} else {
					float now = health;
					healIn--;
					if (healIn <= 0) {
						healIn = Math.max(1, healEvery);
						float amount = healPerSec * healIn / 20.0f;
						h.entity().heal(amount);
						now = h.entity().getHealth();
					}
					Vec3 feet = h.entity().position();
					if (tick % 4 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:cloud").spread(0.6 * k, 0.4, 0.6 * k).speed(0.03).count(2),
							KitCore.up(feet, 1.0 * k), false);
						KitCore.puff(h, KitCore.Look.dust(FROST, 1.2f).spread(0.7 * k, 0.4, 0.7 * k).count(2),
							KitCore.up(feet, 0.6 * k), false);
					}
					if (tick % 20 == 0) {
						KitCore.sound(h.level(), "entity.polar_bear.ambient", KitCore.up(feet, 1.2 * k), 2.0f, 0.6f);
					}
					if (left <= 1) {
						mode = 2;
						subLeft = 8;
					} else {
						left--;
						lastHealth = now;
					}
				}
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					List<Vec3> ring = KitCore.ring(KitCore.up(feet, 2.0 * k), 0.9 * k, 8, subLeft * 0.3);
					KitCore.draw(h, KitCore.Look.dust(FROST, 1.5f), ring, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:snowflake").spread(0.6 * k, 0.2, 0.6 * k).count(2),
						KitCore.up(feet, 1.4 * k), false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			} else if (mode == 2) {
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.polarBearPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.polarBearRite();
	}
}
