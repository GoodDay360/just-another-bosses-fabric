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

/** The Cinder Knight (rust/src/bosses/wither_skeleton): Gate Oath, wave, black flame, slam. */
public final class WitherSkeletonKit implements Kit {
	static final double REACH = 30.0;
	static final int AIM_RGB = 0x8FBF4A;
	static final int LOCKED_RGB = 0xF4FFD9;
	static final int BLIGHT_RGB = 0x6FAE3F;
	static final int GLOW = 0x9BD65C;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.3f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.6f);
	static final KitCore.Look BLIGHT = KitCore.Look.dust(BLIGHT_RGB, 1.4f);
	static final KitCore.Look SOUL_FLAME = KitCore.Look.of("minecraft:soul_fire_flame").spread(0.15, 0.5, 0.15).speed(0.02).count(1);
	static final KitCore.Blast DARK_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:entity.blaze.shoot", new Object[] {"minecraft:soul", 3},
		new Object[] {"minecraft:large_smoke", 2}, new Object[] {"minecraft:smoke", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "block.soul_sand.break", 0.6f, 3.0f),
		KitCore.roll(4, "block.fire.ambient", 0.6f, 2.5f, 3, 5, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.hurt", 0.55f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.7", 0.55f, 4.0f),
		KitCore.roll(3, "block.fire.ambient", 0.55f, 3.0f, 4, 5, 0.04f),
		KitCore.roll(10, "entity.wither_skeleton.ambient", 0.5f, 3.0f, 3, 7, -0.04f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.death", 0.6f, 4.0f),
		KitCore.hit(0, "block.fire.extinguish", 0.55f, 3.5f),
		KitCore.roll(3, "block.soul_sand.break", 0.6f, 2.5f, 3, 5, -0.04f),
		KitCore.hit(16, "block.bell.resonate", 0.5f, 3.0f));
	static final KitCore.Note[] OATH_CUE = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "block.soul_sand.break", 0.6f, 2.5f),
		KitCore.roll(3, "entity.wither_skeleton.step", 0.6f, 2.5f, 3, 4, 0.04f),
		KitCore.hit(14, "block.bell.resonate", 0.55f, 3.5f));
	static final KitCore.Note[] OATH_PLANT = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 3.5f),
		KitCore.hit(0, "block.soul_sand.place", 0.6f, 3.0f),
		KitCore.roll(2, "entity.wither_skeleton.ambient", 0.5f, 3.0f, 3, 5, -0.04f));
	static final KitCore.Note[] WAVE_CUE = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "entity.blaze.shoot", 0.65f, 3.0f),
		KitCore.roll(3, "block.fire.ambient", 0.6f, 2.5f, 3, 4, 0.05f));
	static final KitCore.Note[] WAVE_ROLL = KitCore.score(
		KitCore.hit(0, "entity.wither.shoot", 0.6f, 3.5f),
		KitCore.roll(0, "entity.blaze.burn", 0.6f, 2.5f, 5, 3, 0.04f));
	static final KitCore.Note[] WAVE_WHOOSH = KitCore.score(
		KitCore.hit(0, "entity.blaze.shoot", 0.7f, 3.0f),
		KitCore.hit(0, "entity.wither_skeleton.attack", 0.65f, 3.0f));
	static final KitCore.Note[] FLAME_CUE = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "entity.wither.shoot", 0.65f, 3.0f),
		KitCore.roll(4, "block.soul_sand.break", 0.65f, 2.0f, 3, 4, 0.06f));
	static final KitCore.Note[] FLAME_ERUPT = KitCore.score(
		KitCore.hit(0, "entity.blaze.shoot", 0.6f, 3.0f),
		KitCore.hit(0, "block.soul_fire.ambient", 0.6f, 2.5f),
		KitCore.roll(2, "block.fire.extinguish", 0.7f, 2.0f, 2, 3, -0.05f));
	static final KitCore.Note[] SLAM_CUE = KitCore.score(
		KitCore.hit(0, "entity.wither_skeleton.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "item.goat_horn.sound.1", 0.6f, 3.5f),
		KitCore.roll(4, "block.stone.hit", 0.6f, 2.5f, 3, 4, 0.05f));
	static final KitCore.Note[] SLAM_HIT = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.55f, 4.0f),
		KitCore.hit(0, "block.stone.break", 0.6f, 2.5f),
		KitCore.roll(2, "block.stone_bricks.break", 0.55f, 2.5f, 3, 3, -0.05f));

	static final class Oath {
		Vec3 from;
		double[] dir;
		double len, half;
		int left, total;
	}
	private static final class Settings {
		double seconds, length, half, distance;
		int pulse, stagger;
		float pulseDamage, selfBurn;
	}

	private Oath active;
	private int stagger, frame, lastMove = -1;
	private boolean turned;
	private LivingEntity lastTarget;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.35;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.CHAINMAIL_HELMET, "Blighted Helm");
		equip(e, EquipmentSlot.CHEST, Items.CHAINMAIL_CHESTPLATE, "Blighted Hauberk");
		equip(e, EquipmentSlot.LEGS, Items.CHAINMAIL_LEGGINGS, "Blighted Greaves");
		equip(e, EquipmentSlot.FEET, Items.CHAINMAIL_BOOTS, "Blighted Boots");
		equip(e, EquipmentSlot.MAINHAND, Items.STONE_SWORD, "The Blight");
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

	private Settings settings(KitHost h) {
		Values v = h.values();
		Settings s = new Settings();
		s.seconds = v.ranged("oath_line.seconds", 12.0, 2.0, 60.0);
		s.length = v.ranged("oath_line.length", 7.0, 2.0, 20.0);
		s.half = v.ranged("oath_line.half_width", 0.75, 0.1, 3.0);
		s.distance = v.ranged("oath_line.distance", 1.4, 0.2, 6.0);
		s.pulse = (int) v.ranged("oath_line.pulse_ticks", 12.0, 4.0, 40.0);
		s.pulseDamage = (float) v.ranged("oath_line.pulse_damage", 5.0, 0.0, 200.0);
		s.selfBurn = (float) v.ranged("oath_line.self_burn_damage", 150.0, 0.0, 10000.0);
		s.stagger = (int) v.ranged("oath_line.stagger_ticks", 40.0, 5.0, 200.0);
		return s;
	}

	static void danger(KitHost h, List<Vec3> pts, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, pts, true);
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		double hw = Math.max(half, 0.25);
		Vec3 from = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, length, hw, 10, 3));
		Vec3 mid = KitCore.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * hw, 0.0, dir[0] * hw);
		pts.addAll(KitCore.line(mid.add(side), mid.subtract(side), 5));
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
		KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(0.3, 0.4, 0.3).speed(0.05).count(5), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.25, 0.3, 0.25).speed(0.08).count(4), mid, true);
	}

	Oath lineFrom(KitHost h, Vec3 me, Vec3 aim, Settings s, double k) {
		double[] to = KitCore.flatDir(me, aim);
		double[] perp = new double[] {-to[1], to[0]};
		Vec3 center = KitCore.ahead(me, to, s.distance * k);
		double len = s.length * k;
		Oath o = new Oath();
		o.from = KitCore.ahead(center, perp, -len / 2.0);
		o.dir = perp;
		o.len = len;
		o.half = s.half * k;
		o.total = Math.max(20, (int) Math.round(s.seconds * 20.0));
		o.left = o.total;
		return o;
	}

	@Override
	public void enter(KitHost h, int phase) {
		Vec3 at = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(at, 1.4 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.5, 14, AIM));
		KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(0.8, 1.0, 0.8).speed(0.05).count(20), chest, true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		frame++;
		if (active != null) tickOath(h);
		if (frame % 5 == 0) {
			double k = bulk(h);
			KitCore.puff(h, SOUL_FLAME, KitCore.up(h.entity().position(), 0.6 + 1.2 * k), false);
		}
		if (!turned && phase > 0) {
			turned = true;
			Vec3 at = h.entity().position();
			double k = bulk(h);
			Vec3 chest = KitCore.up(at, 1.4 * k);
			KitCore.stage(h, KitCore.scoreEffect(chest, TURN));
			KitCore.stage(h, new KitCore.Shockwave(at, 7.0, 14, AIM));
			KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(0.8, 1.0, 0.8).speed(0.06).count(22), chest, true);
		}
	}

	private void tickOath(KitHost h) {
		Oath o = active;
		Settings s = settings(h);
		double k = bulk(h);
		KitCore.draw(h, BLIGHT, lanePoints(o.from, o.dir, o.len, o.half), true);
		if (frame % 2 == 0) {
			int n = Math.max(3, (int) (o.len / 1.2));
			for (int i = 0; i < n; i++) {
				double t = (i + 0.5) / n;
				Vec3 at = KitCore.ahead(o.from, o.dir, o.len * t);
				double bob = Math.abs(Math.sin(frame * 0.18 + i)) * 0.6;
				KitCore.puff(h, SOUL_FLAME, KitCore.up(at, 0.15 + bob), false);
			}
		}
		int pulse = Math.max(4, s.pulse);
		int age = o.total - o.left;
		if (age > 0 && age % pulse == 0) {
			KitCore.Blow blow = new KitCore.Blow(s.pulseDamage, true).push(0.0, 0.1);
			KitCore.lane(h, o.from, o.dir, o.len, o.half, 2.6 * k, blow);
			Vec3 me = h.entity().position();
			double dx = me.x - o.from.x, dz = me.z - o.from.z;
			double along = dx * o.dir[0] + dz * o.dir[1];
			double across = Math.abs(dz * o.dir[0] - dx * o.dir[1]);
			if (along >= -0.2 && along <= o.len + 0.2 && across <= o.half + 0.6) {
				burnSelf(h, s);
				stagger = Math.max(5, s.stagger);
				active = null;
				return;
			}
		}
		o.left--;
		if (o.left <= 0) {
			Vec3 mid = KitCore.ahead(o.from, o.dir, o.len * 0.5);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(o.len * 0.35, 0.4, o.len * 0.35).count(10),
				KitCore.up(mid, 0.5), true);
			active = null;
		}
	}

	private void burnSelf(KitHost h, Settings s) {
		Vec3 me = h.entity().position();
		Vec3 eyes = h.entity().getEyePosition();
		BossUtil.soul(h.level(), h.entity(), s.selfBurn, h.entity());
		KitCore.sound(h.level(), "entity.wither_skeleton.hurt", eyes, 3.0f, 0.6f);
		KitCore.sound(h.level(), "block.fire.extinguish", eyes, 2.5f, 0.7f);
		KitCore.sound(h.level(), "block.bell.resonate", eyes, 2.0f, 0.5f);
		KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(0.8, 1.3, 0.8).speed(0.05).count(26),
			KitCore.up(me, 1.2), true);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8, 1.0, 0.8).speed(0.03).count(14),
			KitCore.up(me, 1.0), true);
	}

	@Override
	public void death(KitHost h, boolean last) {
		active = null;
		Vec3 at = h.entity().position();
		double k = bulk(h);
		Vec3 chest = KitCore.up(at, 1.2 * k);
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(0.8, 1.0, 0.8).speed(0.07).count(24), chest, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7, 0.8, 0.7).speed(0.04).count(16), chest, true);
	}

	@Override
	public void clean(KitHost h) {
		active = null;
		stagger = 0;
		frame = 0;
		turned = false;
		lastMove = -1;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		if (stagger > 0) {
			int ticks = stagger;
			stagger = 0;
			return new Stagger(ticks);
		}
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		boolean low = phase > 0;
		boolean hasOath = active != null;
		int[] idx = {0, 1, 2, 3};
		double[] w = {hasOath ? 0.0 : 1.3, 1.0, phase == 0 ? 0.0 : (low ? 1.1 : 0.9), 1.0};
		if (lastMove >= 0) for (int i = 0; i < 4; i++) if (idx[i] == lastMove && w[i] > 0) w[i] *= 0.35;
		double total = 0;
		for (double x : w) total += x;
		int choice = 1;
		if (total > 0) {
			double roll = h.rng().unit() * total;
			for (int i = 0; i < 4; i++) {
				if (w[i] <= 0) continue;
				roll -= w[i];
				if (roll < 0) { choice = idx[i]; break; }
			}
		}
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (choice) {
			case 0 -> OathLine.start(this, h, h.rng(), focus);
			case 1 -> CinderWave.start(this, h, h.rng(), focus, low);
			case 2 -> BlackFlame.start(this, h, h.rng(), focus, low);
			case 3 -> GateSlam.start(this, h, h.rng());
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastMove = choice;
		return attack;
	}

	static final class OathLine implements KitAttack {
		final WitherSkeletonKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		KitCore.Prop prop;
		Oath line;
		double k;
		int left, mode, leaveLeft;
		boolean locked;

		private OathLine(WitherSkeletonKit kit) { this.kit = kit; }

		static OathLine start(WitherSkeletonKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			OathLine a = new OathLine(kit);
			a.focus = focus;
			a.k = bulk(h);
			Settings s = kit.settings(h);
			a.line = kit.lineFrom(h, me, aim, s, a.k);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, 18, 6, 0.2));
			KitCore.Pose pose = KitCore.Pose.sized((float) (1.15 * a.k))
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.3f));
			a.prop = KitCore.spawnItem(h, "minecraft:stone_sword", KitCore.up(me, 2.4 * a.k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(3));
			a.voices.play(KitCore.up(me, 1.8 * a.k), OATH_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) line = kit.lineFrom(h, me, aim, kit.settings(h), k);
				}
				danger(h, lanePoints(line.from, line.dir, line.len, line.half), locked);
				if (prop != null) {
					prop.glide(h, KitCore.up(me, 2.4 * k + Math.sin(left * 0.03) * 0.06));
					if (locked && left == LOCK) {
						KitCore.Pose pose = KitCore.Pose.sized((float) (1.4 * k))
							.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.45f));
						prop.poseDirect(h.level(), pose, 6);
					}
				}
				if (left == LOCK) KitCore.sound(h.level(), "block.amethyst_block.chime", KitCore.up(me, 1.2 * k), 1.6f, 0.55f);
				if (left <= 1) {
					kit.active = line;
					voices.play(me, OATH_PLANT);
					Vec3 mid = KitCore.ahead(line.from, line.dir, line.len * 0.5);
					if (prop != null) {
						prop.glide(h, KitCore.up(mid, 0.5 * k), 90f, 25f, true);
						KitCore.Pose pose = KitCore.Pose.sized((float) (1.3 * k))
							.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.45f));
						prop.poseDirect(h.level(), pose, 6);
					}
					int n = Math.max(4, (int) (line.len / 0.9));
					for (int i = 0; i < n; i++) {
						double t = i / (double) (n - 1);
						Vec3 at = KitCore.ahead(line.from, line.dir, line.len * t);
						KitCore.puff(h, SOUL_FLAME.spread(0.3, 0.5, 0.3).count(3), KitCore.up(at, 0.5), true);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.3, 0.3).count(3),
							KitCore.up(at, 0.3), true);
					}
					mode = 1; leaveLeft = 12;
				} else left--;
			} else {
				if (leaveLeft <= 1) {
					if (prop != null) { prop.remove(h); prop = null; }
					voices.tick(h.level());
					return true;
				}
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}
	}

	static final class CinderWave implements KitAttack {
		final WitherSkeletonKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, len, half, length, halfWidth, damage;
		double[] dir;
		int wind, jitter, travel, left, t, leaveLeft, mode;
		boolean enraged, locked;
		final List<Integer> hitIds = new ArrayList<>();

		private CinderWave(WitherSkeletonKit kit) { this.kit = kit; }

		static CinderWave start(WitherSkeletonKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			CinderWave a = new CinderWave(kit);
			a.focus = focus; a.enraged = enraged; a.k = bulk(h);
			a.damage = v.ranged("cinder_wave.damage", 11.0, 0.0, 500.0);
			a.wind = (int) v.ranged("cinder_wave.wind_up_ticks", 18.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("cinder_wave.wind_up_jitter", 6.0, 0.0, 100.0);
			a.length = v.ranged("cinder_wave.length", 7.0, 1.0, 14.0);
			a.halfWidth = v.ranged("cinder_wave.half_width", 1.2, 0.2, 5.0);
			a.travel = (int) v.ranged("cinder_wave.travel_ticks", 16.0, 4.0, 80.0);
			a.len = a.length * a.k; a.half = a.halfWidth * a.k;
			a.dir = KitCore.flatDir(me, aim);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.25));
			a.voices.play(KitCore.up(me, 1.8 * a.k), WAVE_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				danger(h, lanePoints(me, dir, len, half), locked);
				if (left == LOCK) KitCore.sound(h.level(), "entity.blaze.shoot", KitCore.up(me, 1.2 * k), 1.8f, 0.7f);
				if (left <= 1) {
					voices.play(KitCore.up(me, 1.4 * k), WAVE_ROLL);
					hitIds.clear();
					mode = 1; t = 0;
				} else left--;
			} else if (mode == 1) {
				if (t == 0) voices.play(KitCore.up(me, 1.4 * k), WAVE_WHOOSH);
				int ticks = enraged ? Math.max(4, travel * 4 / 5) : Math.max(4, travel);
				double p = Math.min(1.0, (t + 1) / (double) ticks);
				Vec3 front = KitCore.ahead(me, dir, len * p);
				double rest = len * (1.0 - p);
				if (rest > 0.4) KitCore.draw(h, LOCKED, lanePoints(front, dir, rest, half), true);
				Vec3 g = KitCore.up(front, 0.15);
				Vec3 side = new Vec3(-dir[1] * half, 0.0, dir[0] * half);
				KitCore.draw(h, KitCore.Look.of("minecraft:soul_fire_flame"), KitCore.line(g.subtract(side), g.add(side), 9), true);
				KitCore.puff(h, SOUL_FLAME.spread(half * 0.7, 0.5, half * 0.7).count(6), KitCore.up(front, 0.5), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half * 0.5, 0.4, half * 0.5).count(4),
					KitCore.up(front, 0.3), false);
				KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(0.4, 0.15);
				for (LivingEntity e : KitCore.within(h, front, half + 0.5, 2.4 * k)) {
					if (hitIds.contains(e.getId())) continue;
					Vec3 at = e.position();
					if (!KitCore.onLane(me, dir, len * p + 0.3, half, at)) continue;
					hitIds.add(e.getId());
					if (KitCore.land(h, e, me, blow)) hitSparks(h, at);
				}
				if (p >= 1.0) {
					Vec3 end = KitCore.ahead(me, dir, len);
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half, 0.4, half).speed(0.04).count(8),
						KitCore.up(end, 0.4), true);
					mode = 2; leaveLeft = 8;
				} else t++;
			} else {
				if (leaveLeft <= 1) { voices.tick(h.level()); return true; }
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class BlackFlame implements KitAttack {
		final WitherSkeletonKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Spot { Vec3 at; }
		LivingEntity focus;
		double k, radius, damage;
		int marks, wind, jitter, staggerTicks, left, t, leaveLeft, mode, tick;
		double spread;
		List<Vec3> spots = new ArrayList<>();
		boolean locked;

		private BlackFlame(WitherSkeletonKit kit) { this.kit = kit; }

		static BlackFlame start(WitherSkeletonKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			BlackFlame a = new BlackFlame(kit);
			a.focus = focus; a.k = bulk(h);
			a.damage = v.ranged("black_flame.damage", 11.0, 0.0, 500.0);
			a.marks = (int) v.ranged("black_flame.marks", 3.0, 1.0, 8.0) + (enraged ? 1 : 0);
			a.radius = v.ranged("black_flame.radius", 2.2, 0.4, 6.0);
			a.spread = v.ranged("black_flame.spread", 2.4, 0.4, 8.0);
			a.wind = (int) v.ranged("black_flame.wind_up_ticks", 20.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("black_flame.wind_up_jitter", 6.0, 0.0, 100.0);
			a.staggerTicks = (int) v.ranged("black_flame.stagger_ticks", 6.0, 1.0, 40.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.spots = layout(h, aim, a.marks, a.spread * a.k);
			a.voices.play(KitCore.up(h.entity().position(), 1.6 * a.k), FLAME_CUE);
			return a;
		}

		static List<Vec3> layout(KitHost h, Vec3 aim, int marks, double spread) {
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			if (g == null) g = aim;
			int n = Math.max(1, marks);
			List<Vec3> out = new ArrayList<>();
			out.add(g);
			for (int i = 0; i < n - 1; i++) {
				double a = i / (double) Math.max(1, n - 1) * KitCore.TAU + 0.9;
				double x = g.x + Math.cos(a) * spread, z = g.z + Math.sin(a) * spread;
				Vec3 s = BossUtil.groundBelow(h.level(), new Vec3(x, g.y + 1.5, z), 3.0, 8.0);
				out.add(s != null ? s : new Vec3(x, g.y, z));
			}
			return out;
		}

		void drawSpots(KitHost h, boolean locked) {
			double r = radius * k;
			for (int i = 0; i < spots.size(); i++) {
				Vec3 g = KitCore.up(spots.get(i), 0.12);
				List<Vec3> pts = new ArrayList<>(KitCore.ring(g, r, 18, tick * 0.08 + i));
				pts.addAll(KitCore.ring(g, r * 0.5, 10, -tick * 0.1));
				danger(h, pts, locked);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			double rad = radius * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked && !spots.isEmpty()) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						Vec3 ground = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
						if (ground == null) ground = aim;
						Vec3 first = spots.get(0);
						double dx = ground.x - first.x, dz = ground.z - first.z;
						for (int i = 0; i < spots.size(); i++) {
							Vec3 s = spots.get(i);
							double x = s.x + dx, z = s.z + dz;
							Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(x, s.y + 1.5, z), 3.0, 8.0);
							spots.set(i, g != null ? g : new Vec3(x, ground.y, z));
						}
					}
				}
				drawSpots(h, locked);
				if (left == LOCK) KitCore.sound(h.level(), "block.soul_sand.break", KitCore.up(spots.get(0), 0.6), 2.0f, 0.55f);
				if (left <= 1) { mode = 1; t = 0; }
				else left--;
			} else if (mode == 1) {
				int stagger = Math.max(1, staggerTicks);
				int last = 0;
				for (int i = 0; i < spots.size(); i++) {
					Vec3 spot = spots.get(i);
					int when = i * stagger;
					last = when;
					if (t == when) {
						KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(0.35, 0.3);
						for (LivingEntity e : KitCore.within(h, spot, rad, 2.6 * k)) {
							if (KitCore.land(h, e, spot, blow)) hitSparks(h, e.position());
						}
						KitCore.stage(h, new KitCore.Column(spot, 4.5f * (float) k, 0.55f * (float) k, 4, 8,
							KitCore.Look.of("minecraft:soul_fire_flame").spread(0.2, 0.4, 0.2)));
						KitCore.blast(h, KitCore.up(spot, 0.5), DARK_BLAST);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(rad * 0.5, 0.6, rad * 0.5)
							.speed(0.05).count(10), KitCore.up(spot, 0.7), true);
						voices.play(KitCore.up(spot, 0.5), FLAME_ERUPT);
					} else if (when > t) {
						int l = when - t;
						Vec3 g = KitCore.up(spot, 0.12);
						double frac = Math.max(0.3, Math.min(1.0, l / (double) Math.max(1, stagger * spots.size())));
						List<Vec3> pts = new ArrayList<>(KitCore.ring(g, rad, 16, t * 0.1 + i));
						pts.addAll(KitCore.ring(g, rad * frac * 0.5, 8, 0.0));
						danger(h, pts, l <= LOCK);
					}
				}
				if (t >= last) { mode = 2; leaveLeft = 8; }
				else t++;
			} else {
				if (leaveLeft <= 1) { voices.tick(h.level()); return true; }
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class GateSlam implements KitAttack {
		final WitherSkeletonKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 me;
		KitCore.Prop prop;
		double k, damage, edge, radius;
		int left, mode, settle, tick;

		private GateSlam(WitherSkeletonKit kit) { this.kit = kit; }

		static GateSlam start(WitherSkeletonKit kit, KitHost h, Rng rng) {
			Values v = h.values();
			GateSlam a = new GateSlam(kit);
			a.me = h.entity().position();
			a.k = bulk(h);
			a.damage = v.ranged("gate_slam.damage", 16.0, 0.0, 1000.0);
			a.edge = v.ranged("gate_slam.edge_share", 0.5, 0.0, 1.0);
			a.radius = v.ranged("gate_slam.radius", 3.1, 0.5, 10.0);
			int wind = (int) v.ranged("gate_slam.wind_up_ticks", 20.0, 4.0, 200.0);
			int jitter = (int) v.ranged("gate_slam.wind_up_jitter", 6.0, 0.0, 100.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, wind, jitter, 0.2));
			KitCore.Pose pose = KitCore.Pose.sized((float) (1.15 * a.k))
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.35f));
			a.prop = KitCore.spawnItem(h, "minecraft:stone_sword", KitCore.up(a.me, 2.4 * a.k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(3));
			a.voices.play(KitCore.up(a.me, 1.8 * a.k), SLAM_CUE);
			return a;
		}

		void land(KitHost h, Rng rng) {
			double rad = radius * k;
			for (LivingEntity e : KitCore.within(h, me, rad, 2.6 * k)) {
				Vec3 at = e.position();
				double d = KitCore.flatDist(at, me);
				if (d > rad) continue;
				float share = 1.0f - (1.0f - (float) edge) * (float) (d / rad);
				KitCore.Blow blow = new KitCore.Blow((float) damage * share, false).push(1.2, 0.5);
				if (KitCore.land(h, e, me, blow)) hitSparks(h, at);
			}
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xF4FFD9), KitCore.up(me, 0.5), true);
			KitCore.stage(h, new KitCore.Shockwave(me, rad + 2.0, 12, AIM));
			KitCore.stage(h, new KitCore.Shockwave(me, rad + 3.5, 18, BLIGHT));
			KitCore.Debris.burst(h, "minecraft:stone_bricks", me, 5, 0.5, 0.28f, rng);
			KitCore.puff(h, KitCore.Look.of("minecraft:soul_fire_flame").spread(rad * 0.45, 0.5, rad * 0.45)
				.speed(0.06).count(16), KitCore.up(me, 0.5), true);
			voices.play(KitCore.up(me, 0.6), SLAM_HIT);
			if (prop != null) {
				Vec3 at = KitCore.ahead(me, new double[] {0.0, 1.0}, 0.9 * k);
				prop.glide(h, KitCore.up(at, 0.6 * k), 90f, 25f, true);
				KitCore.Pose pose = KitCore.Pose.sized((float) (1.4 * k))
					.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.5f));
				prop.poseDirect(h.level(), pose, 6);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			double rad = radius * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				danger(h, discPoints(me, rad), locked);
				if (prop != null) {
					prop.glide(h, KitCore.up(me, 2.4 * k + Math.sin(left * 0.03) * 0.06));
					if (locked && left == LOCK) {
						KitCore.Pose pose = KitCore.Pose.sized((float) (1.45 * k))
							.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.5f));
						prop.poseDirect(h.level(), pose, 6);
					}
				}
				if (left == LOCK) KitCore.sound(h.level(), "block.anvil.place", KitCore.up(me, 1.2 * k), 2.0f, 0.5f);
				if (left <= 1) { land(h, h.rng()); mode = 1; settle = 16; }
				else left--;
			} else {
				if (settle % 5 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.6, 0.25, 0.6).speed(0.02).count(3),
						KitCore.up(me, 0.4), false);
				}
				if (settle <= 1) {
					if (prop != null) { prop.remove(h); prop = null; }
					voices.tick(h.level());
					return true;
				}
				settle--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}
	}

	static final class Stagger implements KitAttack {
		int left;
		Stagger(int ticks) { left = Math.max(1, ticks); }
		@Override
		public boolean tick(KitHost h) {
			if (left % 6 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.3, 0.5).speed(0.02).count(3),
					KitCore.up(h.entity().position(), 0.4), false);
			}
			if (left <= 1) return true;
			left--;
			return false;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.witherSkeletonPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.witherSkeletonRite();
	}
}
