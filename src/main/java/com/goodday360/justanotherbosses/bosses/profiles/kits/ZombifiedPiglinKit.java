package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Wrathful Dead (rust/src/bosses/zombified_piglin): Wrath Meter and four moves. */
public final class ZombifiedPiglinKit implements Kit {
	static final double REACH = 40.0;
	static final int AIM_RGB = 0xB71C1C;
	static final int LOCKED_RGB = 0xFFD6C9;
	static final int GLOW = 0xC62828;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.4f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.7f);
	static final KitCore.Blast FURY_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:entity.zombified_piglin.angry", new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:soul", 2});
	static final KitCore.Blast WRATH_BLAST = new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
		"minecraft:entity.generic.explode", new Object[] {"minecraft:soul", 4},
		new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:small_flame", 3});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "entity.zombified_piglin.angry", 0.55f, 3.5f),
		KitCore.roll(3, "entity.zombie.step", 0.55f, 3.0f, 3, 4, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.angry", 0.45f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.2", 0.5f, 4.5f),
		KitCore.roll(4, "entity.warden.heartbeat", 0.5f, 3.5f, 5, 5, 0.06f),
		KitCore.hit(38, "entity.generic.explode", 0.6f, 3.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.death", 0.55f, 4.0f),
		KitCore.hit(0, "entity.generic.extinguish_fire", 0.55f, 3.0f),
		KitCore.roll(4, "block.soul_sand.break", 0.6f, 2.5f, 3, 5, -0.05f),
		KitCore.hit(16, "entity.warden.heartbeat", 0.6f, 3.0f));
	static final KitCore.Note[] REAP_CUE = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.angry", 0.6f, 3.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.65f, 3.0f),
		KitCore.roll(3, "entity.zombified_piglin.ambient", 0.6f, 2.5f, 2, 4, 0.05f));
	static final KitCore.Note[] REAP_CUT = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.6f, 3.0f),
		KitCore.hit(1, "block.anvil.use", 0.6f, 2.0f));
	static final KitCore.Note[] HAUNT_CUE = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.soul_sand.place", 0.65f, 3.5f),
		KitCore.roll(3, "block.soul_sand.step", 0.7f, 2.5f, 3, 4, 0.06f),
		KitCore.hit(12, "entity.player.attack.sweep", 0.65f, 2.2f));
	static final KitCore.Note[] HAUNT_LAND = KitCore.score(
		KitCore.hit(0, "entity.player.attack.sweep", 0.6f, 4.5f),
		KitCore.hit(0, "entity.zombie.attack_iron_door", 0.6f, 3.0f),
		KitCore.roll(2, "block.soul_sand.break", 0.6f, 2.5f, 2, 3, -0.05f));
	static final KitCore.Note[] MIASMA_CUE = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "entity.warden.heartbeat", 0.6f, 3.5f),
		KitCore.roll(4, "block.soul_sand.break", 0.6f, 2.5f, 3, 4, 0.05f));
	static final KitCore.Note[] MIASMA_BLOOM = KitCore.score(
		KitCore.hit(0, "block.soul_sand.place", 0.55f, 3.0f),
		KitCore.hit(0, "entity.zombified_piglin.ambient", 0.6f, 3.0f),
		KitCore.roll(2, "particle.soul_escape", 0.6f, 2.5f, 3, 4, 0.05f));
	static final KitCore.Note[] UNBOUND_CUE = KitCore.score(
		KitCore.hit(0, "entity.zombified_piglin.angry", 0.45f, 4.5f),
		KitCore.roll(0, "entity.warden.heartbeat", 0.5f, 3.5f, 4, 4, 0.06f),
		KitCore.hit(6, "item.goat_horn.sound.0", 0.5f, 4.0f));
	static final KitCore.Note[] UNBOUND_ERUPT = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.45f, 5.0f),
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.5f, 4.0f),
		KitCore.hit(1, "entity.warden.roar", 0.5f, 4.0f),
		KitCore.roll(4, "block.fire.extinguish", 0.6f, 2.5f, 3, 3, -0.04f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private float rage, lastHealth;
	private boolean seen;
	private double spin;
	private int tick, flash, lastMove = -1;
	private KitCore.Playing turnSound;
	private LivingEntity lastTarget;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 52;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.GOLDEN_HELMET, "Rusted Crown");
		equip(e, EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE, "Corroded Plate");
		equip(e, EquipmentSlot.MAINHAND, Items.GOLDEN_SWORD, "The Fallen Blade");
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static double size(KitHost h) {
		return Math.max(0.5, KitCore.scaleFor(h, "zombified_piglin", "phase_1", 2.05));
	}

	static void danger(KitHost h, List<Vec3> pts, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, pts, true);
	}

	static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double halfAngle) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.wedge(g, dir, radius, halfAngle * 2.0, 28));
		pts.addAll(KitCore.arc(g, radius * 0.58, dir, halfAngle * 2.0, 10));
		return pts;
	}

	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, 26, 0.0));
		pts.addAll(KitCore.ring(g, radius * 0.55, 14, 0.0));
		return pts;
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.0);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.4, 0.3).speed(0.08).count(6), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.3, 0.3, 0.3).speed(0.03).count(4), mid, true);
	}

	static boolean arcHit(KitHost h, Vec3 center, double[] dir, double radius, double halfAngle, double height, KitCore.Blow blow) {
		double cos = Math.cos(halfAngle);
		boolean any = false;
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			Vec3 at = e.position();
			double[] to = KitCore.flatDir(center, at);
			if (to[0] * dir[0] + to[1] * dir[1] < cos) continue;
			if (KitCore.land(h, e, center, blow)) { hitSparks(h, at); any = true; }
		}
		return any;
	}

	private double maxRage(KitHost h) {
		return h.values().ranged("wrath_meter.max_rage", 10.0, 1.0, 100.0);
	}

	private double perHit(KitHost h) {
		return h.values().ranged("wrath_meter.rage_per_hit", 1.0, 0.1, 20.0);
	}

	private boolean isFull(KitHost h, boolean enraged) {
		double max = maxRage(h);
		return rage >= (enraged ? max * 0.75 : max);
	}

	private void ensure(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		for (int i = 0; i < 3; i++) {
			KitCore.Pose pose = KitCore.Pose.sized((float) (0.95 * k))
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.6f + i * 0.6f));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:golden_sword", KitCore.up(feet, 1.6 * k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(2));
			if (p != null) pieces.add(p);
		}
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.16 + i) * 0.07;
			pieces.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.4 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(feet, 7.0, 14, AIM));
		KitCore.stage(h, new KitCore.Column(feet, 6.0 * k, 0.7 * k, 8, 10,
			KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.3, 0.2)));
		KitCore.blast(h, chest, FURY_BLAST);
		KitCore.Debris.burst(h, "minecraft:netherrack", feet, 6, 0.5, 0.3f, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		double k = bulk(h);
		float health = h.entity().getHealth();
		if (!seen) { seen = true; lastHealth = health; }
		else if (health < lastHealth - 0.001f) {
			rage = (float) Math.min(maxRage(h), rage + perHit(h));
			lastHealth = health;
			flash = 5;
		} else lastHealth = health;
		double sz = size(h);
		spin += enraged ? 0.2 : 0.1;
		if (tick % 2 == 0) {
			double radius = (enraged ? 1.75 : 1.5) * sz;
			place(h, radius, 1.6 * sz);
		}
		if (tick % 4 == 0) {
			Vec3 body = KitCore.up(h.entity().position(), 1.0 * k);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5 * sz, 0.5 * sz, 0.5 * sz).speed(0.03).count(2), body, false);
			KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.7 * sz, 0.5 * sz, 0.7 * sz).speed(0.02).count(2), body, false);
		}
		if (flash > 0) {
			flash--;
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.6 * k, 0.7 * k, 0.6 * k).speed(0.08).count(6),
				KitCore.up(h.entity().position(), 1.3 * k), true);
		}
		meter(h, enraged, k, sz);
	}

	private void meter(KitHost h, boolean enraged, double k, double sz) {
		Vec3 feet = h.entity().position();
		double frac = Math.max(0.0, Math.min(1.0, rage / Math.max(1.0, maxRage(h))));
		boolean full = isFull(h, enraged);
		if (tick % 2 == 0) {
			double radius = 1.3 * sz;
			int lit = (int) Math.ceil(frac * 12);
			for (int i = 0; i < 12; i++) {
				double a = i / 12.0 * KitCore.TAU + tick * 0.03;
				Vec3 at = new Vec3(feet.x + radius * Math.cos(a), feet.y + 0.18, feet.z + radius * Math.sin(a));
				KitCore.Look look = i < lit ? (full ? LOCKED : KitCore.Look.of("minecraft:small_flame")) : KitCore.Look.dust(0x3A1414, 0.9f);
				KitCore.puff(h, look, at, false);
			}
		}
		if (full && tick % 3 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.8 * k, 0.8 * k, 0.8 * k).speed(0.05).count(3),
				KitCore.up(feet, 1.3 * k), true);
		}
		if (tick % 10 == 0) {
			int filled = Math.min(10, (int) Math.ceil(frac * 10.0));
			String bar = "Wrath [" + "#".repeat(filled) + "-".repeat(10 - filled) + "]";
			String color = full ? "dark_red" : frac >= 0.6 ? "red" : "gold";
			for (ServerPlayer p : h.cx().fighters(REACH)) {
				if (KitCore.flatDist(p.position(), feet) <= REACH) BossUtil.actionBar(p, bar, color);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.4 * k);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(chest, 6.0, 4.0, 38, 6, true,
				KitCore.Look.of("minecraft:small_flame")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), chest)) turnSound = null;
		spin += 0.3;
		tick++;
		if (t % 2 == 0) place(h, (1.5 + 0.4 * Math.abs(Math.sin(t * 0.2))) * k, 1.6);
		if (t % 3 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.9 * k, 0.8 * k, 0.9 * k).speed(0.04).count(8), chest, true);
		}
		if (t == 38) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFD6C9), KitCore.up(feet, 1.4), true);
			KitCore.blast(h, KitCore.up(feet, 1.0), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
				"minecraft:entity.zombified_piglin.angry", new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:soul", 2}));
			KitCore.stage(h, new KitCore.Shockwave(feet, 10.0, 16, AIM));
			KitCore.Debris.burst(h, "minecraft:netherrack", feet, 8, 0.6, 0.3f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(feet, 1.3 * k);
		for (KitCore.Prop p : new ArrayList<>(pieces)) {
			Vec3 at = p.position(h);
			if (at != null) KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.2, 0.2, 0.2).count(4), at, true);
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.stage(h, new KitCore.Column(feet, 13.0, 0.7, 24, 34,
			KitCore.Look.of("minecraft:campfire_signal_smoke").spread(0.2, 0.4, 0.2).speed(0.02)));
		KitCore.blast(h, chest, FURY_BLAST);
		KitCore.Debris.burst(h, "minecraft:netherrack", feet, 10, 0.7, 0.3f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		rage = 0;
		lastHealth = 0;
		seen = false;
		flash = 0;
		tick = 0;
		spin = 0;
		lastMove = -1;
		turnSound = null;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		if (isFull(h, enraged)) {
			rage = 0;
			return WrathUnbound.start(this, h, h.rng(), enraged);
		}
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
			for (int i = 0; i < 4; i++) pool.add(i);
		}
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			int idx = pool.get(i);
			double w = idx == lastMove && pool.size() > 1 ? 0.35 : 1.0;
			weights[i] = w; total += w;
		}
		double roll = h.rng().unit() * total;
		int index = pool.get(pool.size() - 1);
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll < 0) { index = pool.get(i); break; }
		}
		index = index == 3 ? 0 : index;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack a = switch (index) {
			case 0 -> ReapingArc.start(this, h, h.rng(), focus, enraged);
			case 1 -> ButchersHaunt.start(this, h, h.rng(), focus, enraged);
			case 2 -> GraveMiasma.start(this, h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (a != null) lastMove = index;
		return a;
	}

	static final class ReapingArc implements KitAttack {
		final ZombifiedPiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double[] dir;
		double k, radius, damage, push, lift, halfAngle;
		int left, wind, jitter, beat, mode, leaveLeft, tick;
		double sweep;
		boolean enr, locked;

		private ReapingArc(ZombifiedPiglinKit kit) { this.kit = kit; }

		static ReapingArc start(ZombifiedPiglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			ReapingArc a = new ReapingArc(kit);
			a.focus = focus; a.enr = enraged; a.k = bulk(h);
			a.damage = v.ranged("reaping_arc.damage", 15.5, 0.0, 1000.0);
			a.push = v.ranged("reaping_arc.push", 0.8, 0.0, 10.0);
			a.lift = v.ranged("reaping_arc.lift", 0.35, 0.0, 4.0);
			a.radius = v.ranged("reaping_arc.radius", 2.9, 0.5, 8.0) * a.k;
			a.halfAngle = Math.toRadians(v.ranged("reaping_arc.half_angle_degrees", 58.0, 20.0, 120.0));
			a.wind = (int) v.ranged("reaping_arc.wind_up_ticks", 16.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("reaping_arc.wind_up_jitter", 5.0, 0.0, 100.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.25));
			a.dir = KitCore.flatDir(me, aim);
			a.sweep = rng.unit() < 0.5 ? 1.0 : -1.0;
			a.voices.play(KitCore.up(me, 1.4 * a.k), REAP_CUE);
			return a;
		}

		void cut(KitHost h, Vec3 me, double[] dir, double sweep) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
			arcHit(h, me, dir, radius, halfAngle, 2.6 * k, blow);
			KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 1.0 * k), radius * 0.93, dir,
				sweep * 2.0 * halfAngle, 6, AIM, 2));
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(radius * 0.4, 0.3, radius * 0.4).speed(0.06).count(8),
				KitCore.up(me, 0.8 * k), true);
			voices.play(KitCore.up(me, 1.4 * k), REAP_CUT);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				danger(h, arcPoints(me, dir, radius, halfAngle), locked);
				if (left == LOCK) KitCore.sound(h.level(), "entity.zombified_piglin.angry", KitCore.up(me, 1.2 * k), 1.8f, 0.75f);
				if (left <= 1) {
					cut(h, me, dir, sweep);
					beat++;
					double chance = enr ? 0.5 : 0.35;
					if (beat == 1 && h.rng().unit() < chance) {
						int wind = 7 + (int) (h.rng().unit() * 3.0);
						left = Math.max(LOCK + 1, wind);
						sweep = -sweep;
					} else { mode = 1; leaveLeft = 8; }
				} else left--;
			} else {
				if (leaveLeft <= 1) { voices.tick(h.level()); return true; }
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class ButchersHaunt implements KitAttack {
		final ZombifiedPiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		static final class MarkState { Vec3 spot; }
		final List<KitCore.Prop> blades = new ArrayList<>();
		double k, radius, damage, push, lift;
		int count, aimTicks, jitter, fallTicks, spacing, settleTicks;
		int mode, index, left, total, t, next, subLeft, tick;
		Vec3 spot;
		boolean warned, locked;

		private ButchersHaunt(ZombifiedPiglinKit kit) { this.kit = kit; }

		static ButchersHaunt start(ZombifiedPiglinKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			ButchersHaunt a = new ButchersHaunt(kit);
			a.focus = focus; a.k = bulk(h);
			a.damage = v.ranged("butchers_haunt.damage", 10.5, 0.0, 1000.0);
			a.push = v.ranged("butchers_haunt.push", 0.7, 0.0, 10.0);
			a.lift = v.ranged("butchers_haunt.lift", 0.3, 0.0, 4.0);
			a.radius = v.ranged("butchers_haunt.radius", 1.5, 0.4, 8.0) * a.k;
			a.count = (int) v.ranged(enraged ? "butchers_haunt.count_low" : "butchers_haunt.count", enraged ? 4.0 : 3.0, 1.0, 6.0);
			a.aimTicks = (int) v.ranged("butchers_haunt.aim_ticks", 13.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("butchers_haunt.jitter", 5.0, 0.0, 100.0);
			a.fallTicks = (int) v.ranged("butchers_haunt.fall_ticks", 7.0, 2.0, 60.0);
			a.spacing = (int) v.ranged("butchers_haunt.spacing_ticks", 7.0, 0.0, 60.0);
			a.settleTicks = (int) v.ranged("butchers_haunt.settle_ticks", 10.0, 2.0, 60.0);
			// Fallback key: config uses aim_jitter.
			a.jitter = (int) v.ranged("butchers_haunt.aim_jitter", 5.0, 0.0, 100.0);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			a.spot = g != null ? g : aim;
			a.total = Math.max(LOCK + 2, KitCore.windup(rng, a.aimTicks, a.jitter, 0.2));
			a.left = a.total;
			int n = Math.max(1, a.count);
			for (int i = 0; i < n; i++) {
				double ang = i / (double) n * KitCore.TAU;
				Vec3 at = new Vec3(me.x + Math.cos(ang) * 2.0 * a.k, me.y + 2.6 * a.k, me.z + Math.sin(ang) * 2.0 * a.k);
				KitCore.Prop p = KitCore.spawnItem(h, "minecraft:golden_sword", at, 0f, 0f,
					KitCore.Pose.sized(1.35f), KitCore.Style.glowing(GLOW).glide(2));
				a.blades.add(p);
			}
			a.voices.play(KitCore.up(me, 1.6 * a.k), HAUNT_CUE);
			return a;
		}

		void placeBlade(KitHost h, int idx, Vec3 at, float yaw) {
			if (idx < 0 || idx >= blades.size()) return;
			KitCore.Prop p = blades.get(idx);
			if (p != null) p.glide(h, at, yaw, 0f, true);
		}

		void orbit(KitHost h, int active) {
			Vec3 me = h.entity().position();
			int n = Math.max(1, blades.size());
			for (int i = 0; i < blades.size(); i++) {
				if (i == active) continue;
				double a = tick * 0.13 + i / (double) n * KitCore.TAU;
				double bob = Math.sin(tick * 0.2 + i) * 0.14;
				Vec3 at = new Vec3(me.x + Math.cos(a) * 2.0 * k, me.y + (2.6 + bob) * k, me.z + Math.sin(a) * 2.0 * k);
				KitCore.Prop p = blades.get(i);
				if (p != null) p.glide(h, at, (float) Math.toDegrees(a) + 90.0f, 0f, true);
			}
		}

		Vec3 nextMark(KitHost h, Rng rng) {
			if (focus == null || !focus.isAlive()) {
				List<ServerPlayer> fighters = h.cx().fighters(REACH);
				focus = fighters.isEmpty() ? null : fighters.get(0);
			}
			if (focus == null) return null;
			Vec3 aim = focus.position();
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			return g != null ? g : aim;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
						spot = g != null ? g : aim;
					}
				}
				danger(h, discPoints(spot, radius), locked);
				orbit(h, index);
				float yaw = KitCore.yawOf(KitCore.flatDir(me, spot));
				placeBlade(h, index, KitCore.up(spot, 4.6), yaw);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.zombified_piglin.angry", KitCore.up(spot, 0.8), 1.9f, 0.85f);
					KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.5, 0.2, 0.5).count(6),
						KitCore.up(spot, 0.4), true);
				}
				if (left <= 1) { mode = 1; t = 0; total = Math.max(2, fallTicks); }
				else left--;
			} else if (mode == 1) {
				danger(h, discPoints(spot, radius), true);
				double p = Math.max(0.0, Math.min(1.0, (t + 1) / (double) Math.max(1, total)));
				double height = 4.6 * (1 - p) + 0.45;
				orbit(h, index);
				float yaw = KitCore.yawOf(KitCore.flatDir(me, spot));
				placeBlade(h, index, KitCore.up(spot, height), yaw);
				if (t + 1 >= total) {
					KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(push, lift);
					for (LivingEntity e : KitCore.within(h, spot, radius, 2.6 * k)) {
						if (KitCore.land(h, e, spot, blow)) hitSparks(h, e.position());
					}
					Vec3 center = KitCore.up(spot, 0.6);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFD6C9), center, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(radius * 0.4, 0.4, radius * 0.4).speed(0.08).count(10), center, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(radius * 0.35, 0.3, radius * 0.35).speed(0.05).count(8), center, true);
					KitCore.Debris.burst(h, "minecraft:soul_sand", KitCore.up(spot, 0.3), 4, 0.45, 0.26f, rng);
					KitCore.sound(h.level(), "entity.player.attack.sweep", center, 3.0f, 0.65f);
					voices.play(center, HAUNT_LAND);
					if (index < blades.size() && blades.get(index) != null) blades.get(index).remove(h);
					if (index < blades.size()) blades.set(index, null);
					int nx = index + 1;
					if (nx < blades.size()) {
						if (spacing > 0) { mode = 2; next = nx; subLeft = spacing; }
						else {
							Vec3 s2 = nextMark(h, rng);
							if (s2 != null) {
								VectorSet:
								{
									index = nx;
									spot = s2;
									total = Math.max(LOCK + 2, KitCore.windup(rng, aimTicks, jitter, 0.2));
									left = total; warned = false; mode = 0;
									break VectorSet;
								}
							} else { mode = 3; subLeft = Math.max(2, settleTicks); }
						}
					} else { mode = 3; subLeft = Math.max(2, settleTicks); }
				} else t++;
			} else if (mode == 2) {
				orbit(h, -1);
				if (subLeft <= 1) {
					Vec3 s2 = nextMark(h, rng);
					if (s2 != null) {
						index = next; spot = s2;
						total = Math.max(LOCK + 2, KitCore.windup(rng, aimTicks, jitter, 0.2));
						left = total; warned = false; mode = 0;
					} else { mode = 3; subLeft = Math.max(2, settleTicks); }
				} else subLeft--;
			} else {
				orbit(h, -1);
				if (subLeft <= 1) { voices.tick(h.level()); return true; }
				subLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (KitCore.Prop p : blades) if (p != null) p.remove(h);
			blades.clear();
		}
	}

	static final class GraveMiasma implements KitAttack {
		final ZombifiedPiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 spot;
		double k, radius, damage;
		int cloud, pulse, wither, wind, jitter, left, tick, mode;
		boolean locked;

		private GraveMiasma(ZombifiedPiglinKit kit) { this.kit = kit; }

		static GraveMiasma start(ZombifiedPiglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			GraveMiasma a = new GraveMiasma(kit);
			a.focus = focus; a.k = bulk(h);
			a.damage = v.ranged("grave_miasma.damage", 9.5, 0.0, 500.0);
			a.radius = v.ranged("grave_miasma.radius", 2.8, 0.5, 8.0) * a.k;
			a.cloud = (int) (v.ranged("grave_miasma.cloud_seconds", 2.4, 0.5, 20.0) * 20.0);
			a.pulse = (int) v.ranged("grave_miasma.pulse_ticks", 12.0, 4.0, 80.0);
			a.wither = (int) v.ranged("grave_miasma.wither_ticks", 40.0, 0.0, 400.0);
			a.wind = (int) v.ranged("grave_miasma.wind_up_ticks", 18.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("grave_miasma.wind_up_jitter", 5.0, 0.0, 100.0);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			a.spot = g != null ? g : aim;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.voices.play(KitCore.up(me, 1.2 * a.k), MIASMA_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
						spot = g != null ? g : aim;
					}
				}
				danger(h, discPoints(spot, radius), locked);
				if (left == LOCK) KitCore.sound(h.level(), "block.soul_sand.place", KitCore.up(spot, 0.5), 1.8f, 0.6f);
				if (left <= 1) {
					voices.play(KitCore.up(spot, 0.6), MIASMA_BLOOM);
					mode = 1; left = Math.max(4, cloud);
				} else left--;
			} else {
				int total = Math.max(4, cloud);
				Vec3 ground = KitCore.up(spot, 0.14);
				List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, radius, 28, tick * 0.08));
				pts.addAll(KitCore.ring(ground, radius * 0.6, 18, -tick * 0.12));
				KitCore.draw(h, KitCore.Look.dust(0x6E3A2A, 1.4f), pts, true);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(radius * 0.5, 0.3, radius * 0.5).speed(0.03).count(4),
						KitCore.up(spot, 0.4), false);
					KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(radius * 0.45, 0.3, radius * 0.45).count(3),
						KitCore.up(spot, 0.5), false);
				}
				int pulse = Math.max(4, this.pulse);
				if ((total - left) % pulse == 0) {
					KitCore.Blow blow = new KitCore.Blow((float) damage, true);
					for (LivingEntity e : KitCore.within(h, spot, radius, 2.4 * k)) {
						if (KitCore.land(h, e, spot, blow) && wither > 0) {
							KitCore.applyEffect(e, "minecraft:wither", wither, 0);
						}
					}
				}
				if (left <= 1) {
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(radius * 0.5, 0.4, radius * 0.5).count(10),
						KitCore.up(spot, 0.4), true);
					voices.tick(h.level());
					return true;
				}
				left--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class WrathUnbound implements KitAttack {
		final ZombifiedPiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 me;
		double k, radius, damage, push, lift;
		int wind, fervor, left, mode, leaveLeft, tick;
		boolean enr, locked;

		private WrathUnbound(ZombifiedPiglinKit kit) { this.kit = kit; }

		static WrathUnbound start(ZombifiedPiglinKit kit, KitHost h, Rng rng, boolean enraged) {
			Values v = h.values();
			WrathUnbound a = new WrathUnbound(kit);
			a.me = h.entity().position();
			a.k = bulk(h);
			a.enr = enraged;
			a.damage = v.ranged("wrath_unbound.damage", 14.5, 0.0, 1000.0);
			a.push = v.ranged("wrath_unbound.push", 2.0, 0.0, 10.0);
			a.lift = v.ranged("wrath_unbound.lift", 0.6, 0.0, 4.0);
			a.radius = v.ranged("wrath_unbound.radius", 3.0, 0.5, 10.0) * a.k;
			a.wind = (int) v.ranged("wrath_unbound.wind_up_ticks", 16.0, 4.0, 200.0);
			a.fervor = (int) Math.round(v.ranged("wrath_unbound.fervor_seconds", 7.0, 0.0, 30.0) * 20.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, 4, 0.15));
			a.voices.play(KitCore.up(a.me, 1.6 * a.k), UNBOUND_CUE);
			return a;
		}

		void erupt(KitHost h) {
			KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(push, lift);
			for (LivingEntity e : KitCore.within(h, me, radius, 2.8 * k)) {
				KitCore.land(h, e, me, blow);
			}
			Vec3 center = KitCore.up(me, 1.2 * k);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFD6C9), center, true);
			KitCore.blast(h, KitCore.up(me, 0.6), WRATH_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(me, radius + 3.0, 14, AIM));
			KitCore.stage(h, new KitCore.Column(me, 5.0 * (float) k, 0.9f * (float) k, 6, 12,
				KitCore.Look.of("minecraft:small_flame").spread(0.3, 0.5, 0.3)));
			KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(radius * 0.5, 0.8, radius * 0.5).speed(0.1).count(24),
				center, true);
			voices.play(center, UNBOUND_ERUPT);
			int ticks = enr ? fervor + 40 : fervor;
			if (ticks > 0) {
				KitCore.applyEffect(h.entity(), "minecraft:speed", ticks, 0);
				KitCore.applyEffect(h.entity(), "minecraft:strength", ticks, enr ? 1 : 0);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				danger(h, discPoints(me, radius), locked);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.8 * k, 0.8 * k, 0.8 * k).speed(0.05).count(4),
						KitCore.up(me, 1.2 * k), true);
				}
				if (left == LOCK) KitCore.sound(h.level(), "block.bell.resonate", KitCore.up(me, 1.4 * k), 2.0f, 0.55f);
				if (left <= 1) { erupt(h); mode = 1; leaveLeft = 12; }
				else left--;
			} else {
				if (leaveLeft <= 1) { voices.tick(h.level()); return true; }
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.zombifiedPiglinPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.zombifiedPiglinRite();
	}
}
