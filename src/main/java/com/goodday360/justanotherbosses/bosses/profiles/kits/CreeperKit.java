package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Fuse Creeper (rust/src/bosses/creeper): fuse timer, four explosive moves, prelude/rite. */
public final class CreeperKit implements Kit {
	static final int GREEN = 0x5FCB3A;
	static final int FLASH = 0xFFFFFF;
	static final int CHARGE = 0x7FD4FF;
	static final int LOCK = 8;
	static final int RISE_GREEN = 0x5BD85B;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(GREEN, 1.5f),
		KitCore.Look.dust(FLASH, 1.9f), LOCK);
	static final KitCore.Blast BOOM = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:entity.generic.explode",
		new Object[] {"minecraft:large_smoke", 3}, new Object[] {"minecraft:smoke", 2},
		new Object[] {"minecraft:flame", 1});
	static final KitCore.Blast BIG_BOOM = new KitCore.Blast(6.0f, "minecraft:explosion_emitter",
		"minecraft:entity.generic.explode", new Object[] {"minecraft:large_smoke", 3},
		new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:flame", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.creeper.primed", 0.5f, 4.0f),
		KitCore.hit(0, "entity.tnt.primed", 0.5f, 3.0f),
		KitCore.hit(10, "block.fire.extinguish", 0.5f, 3.0f),
		KitCore.hit(12, "item.goat_horn.sound.0", 0.5f, 3.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.creeper.primed", 0.5f, 4.0f),
		KitCore.roll(0, "entity.tnt.primed", 0.5f, 3.0f, 4, 10, 0.12f),
		KitCore.hit(20, "entity.lightning_bolt.thunder", 0.6f, 4.0f),
		KitCore.roll(24, "block.beacon.power_select", 0.5f, 2.0f, 3, 6, 0.2f),
		KitCore.hit(45, "item.goat_horn.sound.0", 0.5f, 5.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.creeper.primed", 0.5f, 4.0f),
		KitCore.hit(0, "entity.creeper.death", 0.5f, 4.0f),
		KitCore.roll(4, "entity.tnt.primed", 0.6f, 3.0f, 3, 6, 0.15f),
		KitCore.hit(24, "entity.generic.explode", 0.5f, 6.0f),
		KitCore.hit(25, "entity.lightning_bolt.thunder", 0.5f, 3.0f));

	static final KitCore.Note[] LIGHT_FUSE = KitCore.score(
		KitCore.hit(0, "entity.creeper.primed", 0.5f, 5.0f),
		KitCore.roll(0, "entity.tnt.primed", 0.5f, 3.5f, 4, 5, 0.12f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 3.5f));
	static final KitCore.Note[] FUSE_BOOM = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.5f, 5.5f),
		KitCore.hit(0, "block.stone.break", 0.5f, 4.0f),
		KitCore.roll(2, "block.gravel.break", 0.5f, 3.5f, 5, 2, 0.08f));
	static final KitCore.Note[] LIGHT = KitCore.score(
		KitCore.hit(0, "item.flintandsteel.use", 0.5f, 4.0f),
		KitCore.hit(0, "entity.tnt.primed", 0.5f, 3.0f),
		KitCore.roll(2, "block.fire.ambient", 0.8f, 2.0f, 8, 4, 0.05f));
	static final KitCore.Note[] HISS = KitCore.score(
		KitCore.hit(0, "entity.creeper.primed", 0.5f, 5.0f),
		KitCore.roll(0, "entity.tnt.primed", 0.5f, 3.0f, 3, 8, 0.15f));
	static final KitCore.Note[] BLOOM = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.5f, 5.0f),
		KitCore.hit(0, "block.stone.break", 0.5f, 4.0f),
		KitCore.roll(2, "block.gravel.break", 0.5f, 3.0f, 4, 2, 0.1f));
	static final KitCore.Note[] ASCEND = KitCore.score(
		KitCore.hit(0, "entity.creeper.primed", 0.5f, 5.0f),
		KitCore.hit(0, "item.goat_horn.sound.0", 0.5f, 4.0f),
		KitCore.roll(4, "entity.tnt.primed", 0.5f, 3.0f, 6, 8, 0.1f),
		KitCore.roll(10, "block.beacon.power_select", 0.6f, 2.5f, 4, 10, 0.15f));
	static final KitCore.Note[] STRIKE = KitCore.score(
		KitCore.hit(0, "entity.lightning_bolt.impact", 0.6f, 4.0f));
	static final KitCore.Note[] CRATER = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.5f, 6.0f),
		KitCore.hit(0, "entity.lightning_bolt.thunder", 0.5f, 4.0f),
		KitCore.hit(1, "item.mace.smash_ground_heavy", 0.5f, 5.0f),
		KitCore.roll(4, "block.stone.break", 0.5f, 3.0f, 5, 3, 0.05f));

	private final List<KitCore.Prop> tnt = new ArrayList<>();
	private int tick;
	private KitCore.Playing sound;
	private boolean fuseInit;
	private int fuseLeft, flash, guard;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 60;
	}

	private Stats fuseStats(KitHost h) {
		Values v = h.values();
		return new Stats((int) Math.round(v.ranged("fuse.seconds", 6.0, 2.0, 30.0) * 20.0),
			(int) Math.round(v.ranged("fuse.charge_seconds", 1.5, 0.0, 10.0) * 20.0),
			v.ranged("fuse.detonate_radius", 9.5, 2.0, 16.0),
			(float) v.ranged("fuse.detonate_damage", 15.0, 0.0, 1000.0),
			v.ranged("fuse.knockback_speed", 0.32, 0.1, 2.0),
			(int) Math.round(v.ranged("fuse.grace_seconds", 0.5, 0.1, 3.0)));
	}

	record Stats(int total, int charge, double detRadius, float detDamage, double kbSpeed, int grace) {
	}

	private void fuseEnsure(KitHost h) {
		if (!fuseInit) {
			fuseInit = true;
			fuseLeft = Math.max(1, fuseStats(h).total());
			flash = 0;
			guard = 0;
		}
	}

	void fuseCharge(KitHost h, int ticks) {
		fuseEnsure(h);
		Stats s = fuseStats(h);
		fuseLeft = Math.max(Math.max(1, s.grace()), fuseLeft - Math.max(0, ticks));
		flash = 10;
	}

	private int fuseEvent(KitHost h) {
		fuseEnsure(h);
		Stats s = fuseStats(h);
		int total = Math.max(1, s.total());
		Vec3 vel = h.entity().getDeltaMovement();
		double horizontal = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
		if (flash > 0) flash--;
		if (guard > 0) guard--;
		if (horizontal > s.kbSpeed() && guard == 0) {
			fuseLeft = total;
			guard = 8;
			return 1;
		}
		if (fuseLeft > total) fuseLeft = total;
		fuseLeft--;
		if (fuseLeft <= 0) {
			fuseLeft = total;
			return 2;
		}
		return 0;
	}

	private void ensureTnt(KitHost h) {
		if (!tnt.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 4; i++) {
			KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:tnt", eyes, 0f, 0f,
				KitCore.Pose.blockCentred(0.38f, 0.38f, 0.38f), KitCore.Style.lit().glide(2));
			if (p != null) tnt.add(p);
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		fuseEnsure(h);
		Vec3 at = h.entity().position();
		KitCore.stage(h, KitCore.scoreEffect(at, ARRIVE));
		KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLASH), KitCore.up(at, 1.5), true);
		KitCore.blast(h, KitCore.up(at, 0.5), BOOM);
		KitCore.stage(h, new KitCore.Shockwave(at, 8.0, 12,
			KitCore.Look.of("minecraft:large_smoke").speed(0.02)).trail(KitCore.Look.of("minecraft:smoke")));
		KitCore.Debris.burst(h, "minecraft:mossy_cobblestone", at, 5, 0.5, 0.4f, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensureTnt(h);
		tick++;
		fuseEnsure(h);
		int event = fuseEvent(h);
		if (event == 1) {
			Vec3 at = h.entity().position();
			Vec3 g = ground(h, at);
			Stats s = fuseStats(h);
			List<Vec3> snap = KitCore.ring(KitCore.up(g, 0.12), s.detRadius(), 44, 0.0);
			KitCore.draw(h, KitCore.Look.dust(FLASH, 1.6f), snap, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.5, 0.5).count(10),
				KitCore.up(g, 1.0), true);
			KitCore.sound(h.level(), "minecraft:block.fire.extinguish", KitCore.up(g, 1.0), 2.6f, 0.8f);
		} else if (event == 2) {
			detonate(h);
		}
		Stats s = fuseStats(h);
		int left = Math.max(0, fuseLeft);
		int total = Math.max(1, s.total());
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		double radius = s.detRadius();
		double grow = 1.0 - Math.max(left - 1, 0) / (double) total;
		List<Vec3> pts = new ArrayList<>(KitCore.ring(KitCore.up(g, 0.12), radius, 44, 0.0));
		pts.addAll(KitCore.ring(KitCore.up(g, 0.12), Math.max(radius * grow, 0.25), 24, left * 0.1));
		PALETTE.draw(h, pts, left);
		if (flash > 0) {
			KitCore.puff(h, KitCore.Look.dust(FLASH, 2.4f).spread(0.6, 0.9, 0.6).count(8),
				KitCore.up(g, 1.0), true);
		}
		int every = left < 40 ? 5 : left < 90 ? 8 : 12;
		if (tick % every == 0) {
			double progress = 1.0 - Math.max(0.0, Math.min(1.0, left / (double) total));
			float pitch = (float) (0.55 + 0.95 * progress);
			Vec3 from = h.entity().getEyePosition();
			KitCore.sound(h.level(), "minecraft:entity.creeper.primed", from, 1.6f, pitch);
		}
		Vec3 eyes = h.entity().getEyePosition();
		double size = KitCore.scaleFor(h, "creeper", "phase_" + (phase + 1), 2.0);
		if (tick % 2 == 0 && sound == null) {
			int n = Math.max(1, tnt.size());
			for (int i = 0; i < tnt.size(); i++) {
				double a = tick * (enraged ? 0.16 : 0.09) + i / (double) n * KitCore.TAU;
				double r = 0.75 * size;
				tnt.get(i).glide(h, new Vec3(eyes.x + r * Math.cos(a), eyes.y + 0.65 * size,
					eyes.z + r * Math.sin(a)), (float) Math.toDegrees(a) * 2.0f, 0f, true);
			}
		}
		if (tick % 3 == 0) {
			for (KitCore.Prop p : tnt) {
				if (h.rng().unit() < 0.35) {
					Vec3 pos = p.position(h);
					if (pos != null) {
						KitCore.puff(h, KitCore.Look.of("minecraft:small_flame").spread(0.05, 0.05, 0.05),
							KitCore.up(pos, 0.25), false);
						KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.05, 0.1, 0.05).speed(0.02),
							KitCore.up(pos, 0.35), false);
					}
				}
			}
		}
		if (enraged && tick % 4 == 0) {
			double a = h.rng().unit() * KitCore.TAU;
			Vec3 to = new Vec3(eyes.x + 2.2 * Math.cos(a), eyes.y - h.rng().unit() * 2.0,
				eyes.z + 2.2 * Math.sin(a));
			KitCore.stage(h, new KitCore.Beam(KitCore.up(eyes, -0.3), to, 2,
				KitCore.Look.of("minecraft:electric_spark"), 3.0));
			KitCore.puff(h, KitCore.Look.dust(CHARGE, 1.3f).spread(0.7, 1.0, 0.7).count(6),
				KitCore.up(eyes, -0.6), false);
		}
	}

	private void detonate(KitHost h) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		Stats s = fuseStats(h);
		double radius = s.detRadius();
		KitCore.Blow blow = new KitCore.Blow(s.detDamage(), false).push(1.6, 0.6);
		KitCore.disc(h, g, radius, 4.5, blow, 0.5f);
		KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLASH), KitCore.up(g, 1.2), true);
		KitCore.blast(h, KitCore.up(g, 0.6), BIG_BOOM);
		KitCore.stage(h, new KitCore.Shockwave(g, radius + 4.0, 14,
			KitCore.Look.of("minecraft:large_smoke").speed(0.03))
			.trail(KitCore.Look.block("minecraft:coarse_dirt").count(2)));
		KitCore.stage(h, new KitCore.Shockwave(g, radius + 1.5, 9, KitCore.Look.dust(GREEN, 2.4f)));
		KitCore.stage(h, new KitCore.Column(g, 12.0, 1.2, 6, 20,
			KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.6, 0.4).speed(0.03)));
		KitCore.Debris.burst(h, "minecraft:mossy_cobblestone", KitCore.up(g, 0.5), 8, 0.8, 0.48f, h.rng());
		KitCore.sound(h.level(), "minecraft:entity.generic.explode", KitCore.up(g, 0.5), 4.5f, 0.55f);
		KitCore.sound(h.level(), "minecraft:item.mace.smash_ground_heavy", KitCore.up(g, 0.4), 3.5f, 0.6f);
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		if (t == 0) sound = new KitCore.Playing(TURN);
		if (sound != null && !sound.tick(h.level(), at)) sound = null;
		if (t % 6 < 3) {
			KitCore.puff(h, KitCore.Look.dust(FLASH, 2.5f).spread(0.6, 1.0, 0.6).count(12),
				KitCore.up(at, 1.2), true);
		}
		if (t == 20) {
			KitCore.lightningVisual(h.level(), at);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", CHARGE), KitCore.up(at, 1.5), true);
		}
		if (t > 20 && t % 2 == 0) {
			for (int k = 0; k < 2; k++) {
				double a = h.rng().unit() * KitCore.TAU;
				Vec3 to = new Vec3(at.x + 4.0 * Math.cos(a), at.y + h.rng().unit() * 3.0,
					at.z + 4.0 * Math.sin(a));
				KitCore.stage(h, new KitCore.Beam(KitCore.up(at, 1.4), to, 2,
					KitCore.Look.of("minecraft:electric_spark"), 3.0));
			}
		}
		if (t == 45) {
			KitCore.blast(h, KitCore.up(at, 1.0), BIG_BOOM);
			KitCore.stage(h, new KitCore.Shockwave(at, 13.0, 14,
				KitCore.Look.of("minecraft:electric_spark").count(2))
				.trail(KitCore.Look.of("minecraft:large_smoke")));
			KitCore.stage(h, new KitCore.Shockwave(at, 9.0, 10, KitCore.Look.dust(CHARGE, 2.0f)));
			KitCore.Debris.burst(h, "minecraft:mossy_cobblestone", at, 7, 0.65, 0.45f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		for (KitCore.Prop p : tnt) {
			KitCore.stage(h, new KitCore.Keyframed(p, List.of(new int[] {12, 10}),
				List.of(KitCore.Pose.blockCentred(0.6f, 0.6f, 0.6f),
					KitCore.Pose.blockCentred(0.01f, 0.01f, 0.01f)), 0));
		}
		tnt.clear();
		KitCore.stage(h, KitCore.scoreEffect(at, DEATH));
		for (int k = 0; k < 4; k++) {
			KitCore.stageLater(h, k * 6, new KitCore.Shockwave(at, 1.5, 3, KitCore.Look.dust(FLASH, 3.0f)));
		}
		KitCore.stageLater(h, 24, new KitCore.Shockwave(at, 12.0, 16,
			KitCore.Look.of("minecraft:large_smoke").speed(0.03)));
		KitCore.stageLater(h, 24, new KitCore.Column(at, 14.0, 1.2, 8, 30,
			KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.6, 0.4).speed(0.03)));
		KitCore.blast(h, KitCore.up(at, 1.0), BIG_BOOM);
		KitCore.Debris.burst(h, "minecraft:mossy_cobblestone", at, 8, 0.7, 0.45f, h.rng());
		KitCore.Debris.burst(h, "minecraft:tnt", at, 3, 0.8, 0.35f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, tnt);
		fuseInit = false;
		sound = null;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static Vec3 spot(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 2.0, 6.0);
		return g != null ? g : at;
	}

	// ---- Brain ----
	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null && h.cx().fighters(h.profile().reach).isEmpty()) return null;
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
		boolean enraged = h.enraged();
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> FuseBlast.start(this, h, h.rng());
			case 1 -> ChainBlast.start(this, h, h.rng(), focus, enraged);
			case 2 -> ShrapnelBloom.start(this, h, h.rng(), focus, enraged);
			case 3 -> LastFuse.start(this, h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	// ---- Fuse ----
	static final class FuseBlast implements KitAttack {
		final CreeperKit kit;
		Vec3 center;
		double radius;
		float damage;
		int left, total;
		boolean locked, done;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 4;
		int tick;

		private FuseBlast(CreeperKit kit) {
			this.kit = kit;
		}

		static FuseBlast start(CreeperKit kit, KitHost h, Rng rng) {
			Values v = h.values();
			FuseBlast a = new FuseBlast(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 15, 5, 0.2) + LOCK;
			a.total = a.left;
			a.voices.play(KitCore.up(a.center, 1.0), LIGHT_FUSE);
			a.radius = v.ranged("fuse.radius", 7.5, 2.5, 12.0);
			a.damage = (float) v.ranged("fuse.damage", 16.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (done) {
				tail--;
				voices.tick(h.level());
				return tail <= 0;
			}
			center = ground(h, h.entity().position());
			List<Vec3> ring = new ArrayList<>(KitCore.ring(KitCore.up(center, 0.12), radius, 34, 0.0));
			double grow = 1.0 - Math.max(left - 1, 0) / (double) Math.max(1, total);
			ring.addAll(KitCore.ring(KitCore.up(center, 0.12), Math.max(radius * grow, 0.25), 20, left * 0.12));
			PALETTE.draw(h, ring, left);
			if (tick % 3 == 0) {
				KitCore.puff(h, KitCore.Look.dust(FLASH, 2.2f).spread(0.5, 0.8, 0.5).count(6),
					KitCore.up(center, 1.0), true);
			}
			if (left == LOCK && !locked) {
				locked = true;
				KitCore.sound(h.level(), "minecraft:entity.creeper.primed", KitCore.up(center, 1.0), 3.0f, 1.3f);
			}
			left--;
			if (left <= 0) {
				done = true;
				tail = 4;
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.5, 0.5);
				KitCore.disc(h, center, radius, 4.0, blow, 0.55f);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLASH), KitCore.up(center, 1.0), true);
				KitCore.blast(h, KitCore.up(center, 0.6), BIG_BOOM);
				KitCore.stage(h, new KitCore.Shockwave(center, radius + 4.0, 13,
					KitCore.Look.of("minecraft:large_smoke").speed(0.03))
					.trail(KitCore.Look.block("minecraft:coarse_dirt").count(2)));
				KitCore.stage(h, new KitCore.Shockwave(center, radius + 1.5, 9, KitCore.Look.dust(GREEN, 2.2f)));
				KitCore.Debris.burst(h, "minecraft:mossy_cobblestone", KitCore.up(center, 0.5), 8, 0.7, 0.42f, h.rng());
				KitCore.sound(h.level(), "minecraft:entity.generic.explode", KitCore.up(center, 0.5), 3.8f, 0.6f);
				voices.play(KitCore.up(center, 0.5), FUSE_BOOM);
				kit.fuseCharge(h, kit.fuseStats(h).charge());
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Chain Blast ----
	static final class ChainBlast implements KitAttack {
		static final double LINE_HALF = 1.3, SPARK_SPEED = 1.05;
		static final int FUSE_DELAY = 5;
		static final class Stretch {
			Vec3 from;
			double[] dir;
			double length;
			int fuse = -1;
		}
		final CreeperKit kit;
		final List<Stretch> stretches = new ArrayList<>();
		int left;
		double spark;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();

		private ChainBlast(CreeperKit kit) {
			this.kit = kit;
		}

		static ChainBlast start(CreeperKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("chain_blast.range", 26.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Vec3 me = h.entity().position();
			double[] toward = KitCore.flatDir(me, target);
			double total = KitCore.flatDist(me, target) + 6.0;
			int n = enraged ? 6 : 4;
			Vec3 at = ground(h, me);
			ChainBlast a = new ChainBlast(kit);
			for (int i = 0; i < n; i++) {
				double swing = (i % 2 == 0 ? 0.55 : -0.55) + rng.range(-0.15, 0.15);
				double[] dir = KitCore.turn(toward, swing);
				double length = total / n / Math.cos(swing);
				Stretch s = new Stretch();
				s.from = at;
				s.dir = dir;
				s.length = length;
				a.stretches.add(s);
				at = ground(h, KitCore.ahead(at, dir, length));
			}
			a.voices.play(me, LIGHT);
			a.left = KitCore.windup(rng, 18, 7, 0.0) + LOCK;
			a.damage = (float) v.ranged("chain_blast.damage", 11.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			for (Stretch s : stretches) {
				if (s.fuse == 0) continue;
				int leftVal = s.fuse >= 0 ? s.fuse : Math.max(left, LOCK + 1);
				List<Vec3> pts = KitCore.strip(KitCore.up(s.from, 0.12), s.dir, s.length, LINE_HALF,
					(int) (s.length * 1.4) + 3, 3);
				PALETTE.draw(h, pts, leftVal);
			}
			if (left > 0) {
				left--;
			} else {
				double walked = 0.0;
				for (Stretch s : stretches) {
					double start = walked;
					walked += s.length;
					if (s.fuse < 0 && spark >= start) {
						s.fuse = Math.max(1, (int) (s.length / SPARK_SPEED)) + FUSE_DELAY;
					}
					if (spark >= start && spark < walked) {
						Vec3 at = KitCore.ahead(s.from, s.dir, spark - start);
						KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(0.1, 0.1, 0.1).count(4),
							KitCore.up(at, 0.2), true);
						KitCore.puff(h, KitCore.Look.of("minecraft:electric_spark").spread(0.2, 0.2, 0.2).count(3),
							KitCore.up(at, 0.3), true);
						KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.1, 0.2, 0.1).speed(0.02).count(2),
							KitCore.up(at, 0.4), false);
					}
				}
				spark += SPARK_SPEED;
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.7, 0.7);
				for (Stretch s : stretches) {
					if (s.fuse > 0) {
						s.fuse--;
						if (s.fuse == 0) {
							KitCore.lane(h, s.from, s.dir, s.length, LINE_HALF, 3.0, blow);
							for (int k = 0; k < 3; k++) {
								Vec3 at = KitCore.ahead(s.from, s.dir, s.length * (k + 0.5) / 3.0);
								KitCore.blast(h, KitCore.up(at, 0.4), new KitCore.Blast(2.0f, "minecraft:explosion",
									"minecraft:entity.generic.explode", new Object[] {"minecraft:large_smoke", 3},
									new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:flame", 1}));
							}
							KitCore.puff(h, KitCore.Look.block("minecraft:coarse_dirt")
								.spread(s.length * 0.3, 0.3, s.length * 0.3).speed(0.3).count(20),
								KitCore.ahead(s.from, s.dir, s.length / 2.0), true);
							KitCore.Debris.burst(h, "minecraft:coarse_dirt",
								KitCore.ahead(s.from, s.dir, s.length / 2.0), 2, 0.45, 0.3f, h.rng());
							kit.fuseCharge(h, kit.fuseStats(h).charge() / 2);
						}
					}
				}
			}
			voices.tick(h.level());
			for (Stretch s : stretches) if (s.fuse != 0) return false;
			return true;
		}
	}

	// ---- Shrapnel Bloom ----
	static final class ShrapnelBloom implements KitAttack {
		static final double WEDGE = 0.85;
		final CreeperKit kit;
		LivingEntity focus;
		Vec3 apex;
		final List<double[]> dirs = new ArrayList<>();
		int count;
		double reach;
		int left;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int after = 7;

		private ShrapnelBloom(CreeperKit kit) {
			this.kit = kit;
		}

		static ShrapnelBloom start(CreeperKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double reach = v.ranged("shrapnel_bloom.reach", 13.5, 3.0, 24.0);
			if (KitCore.aimAt(h, focus, reach * 2.0) == null) return null;
			ShrapnelBloom a = new ShrapnelBloom(kit);
			a.focus = focus;
			a.voices.play(h.entity().position(), HISS);
			a.apex = h.entity().position();
			a.count = enraged ? 5 : 3;
			a.reach = reach;
			a.left = KitCore.windup(rng, 18, 7, 0.2) + LOCK;
			a.damage = (float) v.ranged("shrapnel_bloom.damage", 13.0, 0.0, 1000.0);
			a.aim(h);
			return a;
		}

		void aim(KitHost h) {
			Vec3 me = h.entity().position();
			Vec3 target = KitCore.aimAt(h, focus, 48.0);
			if (target == null) return;
			apex = ground(h, me);
			double[] toward = KitCore.flatDir(me, target);
			double step = KitCore.TAU / count;
			dirs.clear();
			for (int i = 0; i < count; i++) dirs.add(KitCore.turn(toward, i * step));
		}

		@Override
		public boolean tick(KitHost h) {
			if (left > 0) {
				if (left > LOCK) aim(h);
				for (double[] d : dirs) {
					PALETTE.draw(h, KitCore.wedge(KitCore.up(apex, 0.12), d, reach, WEDGE, 24), left);
				}
				if (left % 4 < 2) {
					KitCore.puff(h, KitCore.Look.dust(FLASH, 2.4f).spread(0.6, 1.0, 0.6).count(10),
						KitCore.up(apex, 1.2), true);
				}
				left--;
				if (left == 0) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.3, 0.5);
					for (double[] d : dirs) {
						for (LivingEntity e : KitCore.within(h, apex, reach, 3.5)) {
							double[] to = KitCore.flatDir(apex, e.position());
							double dot = Math.max(-1.0, Math.min(1.0, to[0] * d[0] + to[1] * d[1]));
							if (Math.acos(dot) <= WEDGE / 2.0) KitCore.land(h, e, apex, blow);
						}
						for (int k = 0; k < 4; k++) {
							double[] a = KitCore.turn(d, h.rng().range(-WEDGE / 2.0, WEDGE / 2.0));
							Vec3 v = new Vec3(a[0] * 0.75, 0.25 + 0.1 * k, a[1] * 0.75);
							KitCore.Debris.fling(h, "minecraft:cobblestone", KitCore.up(apex, 0.8), v, apex.y, 0.35f, h.rng());
						}
						List<Vec3> line = new ArrayList<>(KitCore.arc(KitCore.up(apex, 0.6), reach * 0.5, d, WEDGE, 6));
						line.addAll(KitCore.arc(KitCore.up(apex, 0.6), reach, d, WEDGE, 9));
						KitCore.draw(h, KitCore.Look.of("minecraft:crit").speed(0.3).count(3), line, true);
						KitCore.draw(h, KitCore.Look.block("minecraft:cobblestone").speed(0.2).count(3), line, true);
					}
					KitCore.blast(h, KitCore.up(apex, 1.0), BIG_BOOM);
					voices.play(apex, BLOOM);
					kit.fuseCharge(h, kit.fuseStats(h).charge());
				}
			} else {
				after--;
				if (after <= 0) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Last Fuse ----
	static final class LastFuse implements KitAttack {
		static final int CLIMB = 12;
		static final double HIGH = 6.0;
		static final class Bolt {
			Vec3 at;
			double radius;
			int left, total;
			Bolt(Vec3 at, double radius, int left) {
				this.at = at;
				this.radius = radius;
				this.left = left;
				this.total = left;
			}
		}
		final CreeperKit kit;
		Vec3 ground;
		int t;
		final List<Bolt> bolts = new ArrayList<>();
		Vec3 craterAt;
		double craterRadius;
		int craterLeft, craterTotal;
		int boltsLeft = 3;
		float lightning, damage;
		final KitCore.Voices voices = new KitCore.Voices();
		int fall = -1;

		private LastFuse(CreeperKit kit) {
			this.kit = kit;
		}

		static LastFuse start(CreeperKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 target = KitCore.aimAt(h, focus, 36.0);
			if (target == null) return null;
			Vec3 me = h.entity().position();
			Vec3 land = ground(h, me.add(target.subtract(me).scale(0.5)));
			LastFuse a = new LastFuse(kit);
			a.ground = ground(h, me);
			double radius = v.ranged("last_fuse.radius", 8.5, 2.0, 14.0);
			a.voices.play(KitCore.up(a.ground, 2.0), ASCEND);
			KitCore.stage(h, new KitCore.Column(a.ground, HIGH, 0.8, CLIMB, 40,
				KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.4, 0.3).speed(0.02)));
			int wind = CLIMB + 70 + KitCore.windup(rng, 0, 10, 0.0);
			a.craterAt = land;
			a.craterRadius = radius;
			a.craterLeft = wind;
			a.craterTotal = wind;
			a.lightning = (float) v.ranged("last_fuse.lightning_damage", 10.0, 0.0, 1000.0);
			a.damage = (float) v.ranged("last_fuse.damage", 16.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			int tt = t;
			t++;
			if (tt <= CLIMB) {
				double k = KitCore.ease(tt / (double) CLIMB);
				Vec3 p = KitCore.up(ground, HIGH * k);
				h.entity().teleportTo(p.x, p.y, p.z);
			} else if (fall < 0) {
				Vec3 p = KitCore.up(ground, HIGH + Math.sin(tt * 0.2) * 0.2);
				h.entity().teleportTo(p.x, p.y, p.z);
				if (tt % 3 == 0) {
					Vec3 me = KitCore.up(ground, HIGH + 1.0);
					double a = h.rng().unit() * KitCore.TAU;
					KitCore.stage(h, new KitCore.Beam(me, new Vec3(me.x + 3.0 * Math.cos(a),
						me.y - h.rng().unit() * 3.0, me.z + 3.0 * Math.sin(a)), 2,
						KitCore.Look.of("minecraft:electric_spark"), 3.0));
				}
			}
			if (tt > CLIMB && boltsLeft > 0 && (tt - CLIMB) % 20 == 1) {
				boltsLeft--;
				List<ServerPlayer> fighters = h.cx().fighters(36.0);
				for (int i = 0; i < Math.min(4, fighters.size()); i++) {
					Vec3 g = ground(h, fighters.get(i).position());
					int wind = KitCore.windup(h.rng(), 14, 4, 0.0) + LOCK;
					bolts.add(new Bolt(g, 2.7, wind));
				}
			}
			List<Bolt> landedBolts = new ArrayList<>();
			for (Bolt b : bolts) {
				PALETTE.draw(h, KitCore.markPoints(b.at, b.radius, b.left, b.total), b.left);
				b.left--;
				if (b.left <= 0) landedBolts.add(b);
			}
			bolts.removeAll(landedBolts);
			for (Bolt b : landedBolts) {
				KitCore.lightningVisual(h.level(), b.at);
				KitCore.Blow blow = new KitCore.Blow(lightning, true).push(0.5, 0.4);
				KitCore.disc(h, b.at, b.radius, 3.0, blow, 1.0f);
				KitCore.puff(h, KitCore.Look.dust(CHARGE, 2.2f).spread(1.0, 0.4, 1.0).count(20),
					KitCore.up(b.at, 0.5), true);
				KitCore.stage(h, new KitCore.Shockwave(b.at, 3.0, 5, KitCore.Look.of("minecraft:electric_spark")));
				voices.play(b.at, STRIKE);
				kit.fuseCharge(h, kit.fuseStats(h).charge() / 3);
			}
			if (craterLeft > 0) {
				if (craterLeft == 6) fall = 0;
				PALETTE.draw(h, KitCore.markPoints(craterAt, craterRadius, craterLeft, craterTotal), craterLeft);
				craterLeft--;
				if (craterLeft <= 0) {
					Vec3 at = craterAt;
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.8, 0.8);
					KitCore.disc(h, at, craterRadius, 4.0, blow, 0.45f);
					KitCore.lightningVisual(h.level(), at);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLASH), KitCore.up(at, 1.0), true);
					KitCore.blast(h, KitCore.up(at, 0.6), BIG_BOOM);
					KitCore.stage(h, new KitCore.Shockwave(at, craterRadius + 5.0, 14,
						KitCore.Look.of("minecraft:large_smoke").speed(0.03))
						.trail(KitCore.Look.block("minecraft:coarse_dirt").count(2)));
					KitCore.stage(h, new KitCore.Shockwave(at, craterRadius + 2.0, 9, KitCore.Look.dust(GREEN, 2.5f)));
					KitCore.stage(h, new KitCore.Column(at, 14.0, 1.4, 6, 24,
						KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.6, 0.5).speed(0.03)));
					KitCore.Debris.burst(h, "minecraft:coarse_dirt", at, 8, 0.8, 0.5f, h.rng());
					KitCore.Debris.burst(h, "minecraft:cobblestone", at, 6, 0.7, 0.45f, h.rng());
					voices.play(at, CRATER);
					kit.fuseCharge(h, kit.fuseStats(h).charge() * 2);
				}
			}
			if (fall >= 0 && fall <= 6) {
				double k = KitCore.easeIn(fall / 6.0);
				Vec3 from = KitCore.up(ground, HIGH);
				Vec3 p = from.add(craterAt.subtract(from).scale(k));
				h.entity().teleportTo(p.x, p.y, p.z);
				fall++;
			}
			voices.tick(h.level());
			if (craterLeft <= 0 && bolts.isEmpty() && fall > 6) {
				fall++;
				if (fall > 22) return true;
			}
			return tt <= 400;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.creeperPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.creeperRite();
	}
}
