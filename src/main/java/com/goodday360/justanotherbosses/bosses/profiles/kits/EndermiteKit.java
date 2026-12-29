package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Pearl Endermite (rust/src/bosses/endermite): pearl gates, four moves, prelude and rite. */
public final class EndermiteKit implements Kit {
	static final int PEARL = 0x2FE0B8;
	static final int MINT = 0xEAFFF8;
	static final int DEEP = 0x1E6F60;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(PEARL, 1.4f),
		KitCore.Look.dust(MINT, 1.8f), LOCK);
	static final KitCore.Blast PEARL_BLAST = new KitCore.Blast(2.2f, "minecraft:explosion",
		"minecraft:entity.endermite.hurt", new Object[] {"minecraft:reverse_portal", 3},
		new Object[] {"minecraft:portal", 2}, new Object[] {"minecraft:crit", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.endermite.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.7f, 3.5f),
		KitCore.roll(4, "block.portal.ambient", 0.6f, 2.5f, 3, 6, 0.06f),
		KitCore.hit(26, "entity.endermite.hurt", 0.6f, 3.5f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.endermite.hurt", 0.45f, 5.0f),
		KitCore.roll(0, "block.respawn_anchor.charge", 0.55f, 3.0f, 5, 7, 0.1f),
		KitCore.roll(4, "block.portal.ambient", 0.5f, 3.0f, 4, 7, 0.07f),
		KitCore.hit(38, "entity.endermite.death", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.endermite.death", 0.5f, 5.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.65f, 4.0f),
		KitCore.roll(4, "block.portal.ambient", 0.6f, 3.0f, 3, 5, -0.07f),
		KitCore.hit(22, "block.glass.break", 0.7f, 3.5f));

	static final KitCore.Note[] RUSH_OPEN = KitCore.score(
		KitCore.hit(0, "entity.endermite.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "entity.enderman.teleport", 0.75f, 3.5f),
		KitCore.roll(5, "block.portal.ambient", 0.6f, 2.5f, 3, 5, 0.06f));
	static final KitCore.Note[] RUSH_BURST = KitCore.score(
		KitCore.hit(0, "entity.endermite.hurt", 0.55f, 4.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.6f, 4.0f),
		KitCore.hit(1, "entity.player.attack.sweep", 1.1f, 3.0f));
	static final KitCore.Note[] FIZZLE = KitCore.score(
		KitCore.hit(0, "block.beacon.deactivate", 0.7f, 3.5f),
		KitCore.hit(0, "entity.endermite.death", 0.8f, 3.0f),
		KitCore.hit(2, "entity.endermite.hurt", 0.6f, 4.0f));

	static final KitCore.Note[] BITE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.endermite.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.6f, 3.5f),
		KitCore.roll(4, "block.portal.ambient", 0.65f, 2.5f, 2, 5, 0.05f));
	static final KitCore.Note[] BITE_HIT = KitCore.score(
		KitCore.hit(0, "entity.endermite.hurt", 0.5f, 4.5f),
		KitCore.hit(0, "entity.enderman.teleport", 0.55f, 4.0f),
		KitCore.hit(0, "entity.player.attack.sweep", 1.2f, 3.5f),
		KitCore.hit(2, "entity.endermite.death", 0.85f, 2.5f));
	static final KitCore.Note[] BITE_FIZZLE = KitCore.score(
		KitCore.hit(0, "block.beacon.deactivate", 0.7f, 3.0f),
		KitCore.hit(0, "entity.endermite.hurt", 0.65f, 3.5f),
		KitCore.hit(3, "entity.endermite.ambient", 0.7f, 3.0f));

	static final KitCore.Note[] DEBT_OPEN = KitCore.score(
		KitCore.hit(0, "entity.endermite.ambient", 0.7f, 4.0f),
		KitCore.hit(0, "block.chorus_flower.grow", 0.55f, 2.5f),
		KitCore.roll(4, "entity.endermite.ambient", 1.1f, 2.5f, 3, 5, 0.05f));
	static final KitCore.Note[] DEBT_COLLECT = KitCore.score(
		KitCore.hit(0, "entity.endermite.hurt", 0.6f, 4.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.7f, 3.5f),
		KitCore.hit(2, "block.beacon.deactivate", 0.75f, 2.5f));
	static final KitCore.Note[] DEBT_DISCHARGE = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.8f, 3.5f),
		KitCore.hit(0, "entity.endermite.ambient", 0.8f, 3.0f),
		KitCore.hit(2, "entity.enderman.teleport", 0.85f, 2.5f));

	static final KitCore.Note[] SPIN_OPEN = KitCore.score(
		KitCore.hit(0, "entity.endermite.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.chorus_flower.grow", 0.55f, 2.5f),
		KitCore.hit(4, "entity.enderman.teleport", 0.8f, 2.5f));
	static final KitCore.Note[] SPIN_SPIN = KitCore.score(
		KitCore.hit(0, "entity.endermite.hurt", 0.5f, 4.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.9f, 3.5f),
		KitCore.roll(4, "entity.endermite.ambient", 1.2f, 3.0f, 4, 5, 0.05f));

	static final KitCore.Note[] BURROW_OPEN = KitCore.score(
		KitCore.hit(0, "entity.endermite.ambient", 0.45f, 4.5f),
		KitCore.hit(0, "block.stone.break", 0.6f, 3.5f),
		KitCore.roll(4, "block.portal.ambient", 0.7f, 2.5f, 3, 5, 0.05f));
	static final KitCore.Note[] BURROW_EMERGE = KitCore.score(
		KitCore.hit(0, "entity.endermite.hurt", 0.5f, 4.5f),
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 3.5f),
		KitCore.hit(0, "entity.endermite.ambient", 1.1f, 3.0f),
		KitCore.hit(2, "block.stone.break", 0.7f, 3.0f));

	static final class PearlProp {
		Vec3 at;
		KitCore.Prop prop;
		int hitbox = -1;
		int tick;
	}
	private final List<PearlProp> pearls = new ArrayList<>();
	private final List<KitCore.Prop> orbs = new ArrayList<>();
	private final List<KitCore.Prop> extra = new ArrayList<>();
	private boolean hot;
	private double spin;
	private int tick;
	private double spread = 1.0;
	private KitCore.Playing turnSound;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 44;
	}

	private double k(KitHost h) {
		return KitCore.scaleFor(h, "endermite", "phase_1", 4.5) / 4.5;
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
		int n = Math.max(12, Math.min(52, (int) (radius * 8.0)));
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

	// ---- Pearls ----
	private void plantPearl(KitHost h, Vec3 at) {
		KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:ender_pearl", KitCore.up(at, 0.85), 0f, 0f,
			KitCore.Pose.sized(0.9f), KitCore.Style.glowing(PEARL).glide(2));
		if (prop == null) return;
		CompoundTag nbt = new CompoundTag();
		nbt.putFloat("width", 0.95f);
		nbt.putFloat("height", 0.95f);
		nbt.putByte("response", (byte) 1);
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(Fx.FX_TAG));
		nbt.put("Tags", tags);
		Entity hit = Fx.summonHelper(h.level(), "minecraft:interaction", KitCore.up(at, 0.85), nbt);
		if (hit == null) {
			prop.remove(h);
			return;
		}
		PearlProp pearl = new PearlProp();
		pearl.at = at;
		pearl.prop = prop;
		pearl.hitbox = hit.getId();
		Strikes.watch(pearl.hitbox);
		pearls.add(pearl);
		KitCore.draw(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.25, 0.3, 0.25).count(2),
			KitCore.ring(KitCore.up(at, 0.15), 0.55, 10, 0.0), true);
		KitCore.sound(h.level(), "minecraft:entity.ender_eye.launch", KitCore.up(at, 0.8), 1.6f, 1.4f);
	}

	private void destroyPearl(KitHost h, PearlProp p) {
		if (p.hitbox >= 0) {
			Strikes.forget(p.hitbox);
			Entity e = h.level().getEntity(p.hitbox);
			if (e != null) Fx.discardHelper(h.level(), e);
			p.hitbox = -1;
		}
		if (p.prop != null) p.prop.remove(h);
		Vec3 at = KitCore.up(p.at, 0.85);
		KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.4, 0.4, 0.4).speed(0.06).count(14), at, true);
		KitCore.puff(h, KitCore.Look.dust(PEARL, 1.6f).spread(0.35, 0.35, 0.35).count(8), at, true);
		KitCore.sound(h.level(), "minecraft:entity.item.break", at, 1.8f, 1.1f);
		KitCore.sound(h.level(), "minecraft:block.glass.break", at, 1.2f, 1.6f);
	}

	private void tickPearls(KitHost h) {
		List<PearlProp> broken = new ArrayList<>();
		for (PearlProp p : pearls) {
			if (p.hitbox >= 0 && Strikes.take(p.hitbox)) {
				broken.add(p);
				continue;
			}
			p.tick++;
			if (p.tick % 2 == 0 && p.prop != null) {
				double bob = Math.sin(p.tick * 0.12) * 0.07;
				p.prop.glide(h, KitCore.up(p.at, 0.85 + bob));
			}
			if (p.tick % 15 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:portal").spread(0.2, 0.25, 0.2).count(1),
					KitCore.up(p.at, 0.85), false);
			}
		}
		for (PearlProp p : broken) {
			pearls.remove(p);
			destroyPearl(h, p);
		}
	}

	private List<Vec3> pearlPositions() {
		List<Vec3> out = new ArrayList<>();
		for (PearlProp p : pearls) out.add(p.at);
		return out;
	}

	private Vec3 pearlNearest(Vec3 at) {
		Vec3 best = null;
		double bestD = Double.MAX_VALUE;
		for (PearlProp p : pearls) {
			double d = KitCore.flatDist(p.at, at);
			if (d < bestD) {
				bestD = d;
				best = p.at;
			}
		}
		return best;
	}

	private Vec3 shatterNear(KitHost h, Vec3 at, double radius) {
		for (PearlProp p : pearls) {
			if (KitCore.flatDist(p.at, at) <= radius) {
				pearls.remove(p);
				Vec3 spot = p.at;
				destroyPearl(h, p);
				return spot;
			}
		}
		return null;
	}

	private boolean shatterAt(KitHost h, Vec3 at, double tol) {
		for (PearlProp p : pearls) {
			if (KitCore.flatDist(p.at, at) <= tol) {
				pearls.remove(p);
				destroyPearl(h, p);
				return true;
			}
		}
		return false;
	}

	private void clearPearls(KitHost h) {
		for (PearlProp p : pearls) {
			if (p.hitbox >= 0) {
				Strikes.forget(p.hitbox);
				Entity e = h.level().getEntity(p.hitbox);
				if (e != null) Fx.discardHelper(h.level(), e);
			}
			if (p.prop != null) p.prop.remove(h);
		}
		pearls.clear();
	}

	// ---- Presence ----
	private KitCore.Prop orb(KitHost h, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, "minecraft:ender_pearl", at, 0f, 0f,
			KitCore.Pose.sized(scale), KitCore.Style.glowing(glow).glide(2));
	}

	private void ensure(KitHost h) {
		if (!orbs.isEmpty() || tick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		int glow = hot ? 0xFF5C8A : PEARL;
		for (int i = 0; i < 2; i++) {
			double a = i * Math.PI + spin;
			Vec3 at = new Vec3(feet.x + 0.55 * Math.cos(a), feet.y + 0.85, feet.z + 0.55 * Math.sin(a));
			KitCore.Prop p = orb(h, at, 0.45f, glow);
			if (p != null) orbs.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, orbs.size());
		for (int i = 0; i < orbs.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.2 + i) * 0.05;
			orbs.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)));
		}
		int m = Math.max(1, extra.size());
		for (int i = 0; i < extra.size(); i++) {
			double a = -spin * 1.4 + i / (double) m * KitCore.TAU;
			extra.get(i).glide(h, new Vec3(feet.x + radius * 1.7 * Math.cos(a), feet.y + lift * 0.8,
				feet.z + radius * 1.7 * Math.sin(a)));
		}
	}

	private void seed(KitHost h, Rng rng) {
		Vec3 feet = h.entity().position();
		double base = rng.range(0.0, KitCore.TAU);
		for (int i = 0; i < 3; i++) {
			double a = base + i / 3.0 * KitCore.TAU;
			Vec3 raw = new Vec3(feet.x + 3.4 * Math.cos(a), feet.y, feet.z + 3.4 * Math.sin(a));
			plantPearl(h, groundAt(h, raw));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		tick = 1;
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 0.6), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 4.5, 14, KitCore.Look.dust(PEARL, 1.6f))
			.trail(KitCore.Look.of("minecraft:reverse_portal")));
		KitCore.stage(h, new KitCore.Column(at, 3.0, 0.45, 10, 16,
			KitCore.Look.of("minecraft:reverse_portal").spread(0.12, 0.3, 0.12)));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.35, 0.5).count(18),
			KitCore.up(feet, 0.4), true);
		seed(h, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		tickPearls(h);
		if (enraged && !hot) {
			hot = true;
			KitCore.Prop.removeAll(h, orbs);
			tick = 0;
		}
		ensure(h);
		tick++;
		spin += hot ? 0.26 : 0.14;
		if (tick % 2 == 0) place(h, 0.55 * spread, 0.85);
		if (tick % 5 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:portal").spread(0.35, 0.2, 0.35).count(1),
				KitCore.up(feet, 0.3), false);
			if (h.rng().unit() < 0.3) {
				KitCore.puff(h, KitCore.Look.dust(hot ? 0xFF5C8A : PEARL, 1.1f).spread(0.3, 0.2, 0.3).count(1),
					KitCore.up(feet, 0.6), false);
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
			KitCore.stage(h, new KitCore.Vortex(feet, 6.0, 3.0, 38, 6, true,
				KitCore.Look.of("minecraft:reverse_portal")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 0.7))) turnSound = null;
		tick++;
		if (t < 36) spread = 1.0 + 2.2 * KitCore.easeOut(t / 26.0);
		else spread = 1.0 + 2.2 * (1.0 - KitCore.easeIn((t - 36) / 6.0));
		if (t % 2 == 0) place(h, 0.55 * spread, 0.85 + 0.2 * (spread - 1.0));
		if (t == 36 && extra.isEmpty()) {
			hot = true;
			for (int i = 0; i < 2; i++) {
				double a = i * Math.PI;
				Vec3 spot = new Vec3(feet.x + 1.3 * Math.cos(a), feet.y + 0.7, feet.z + 1.3 * Math.sin(a));
				KitCore.Prop p = orb(h, spot, 0.36f, 0xFF5C8A);
				if (p != null) extra.add(p);
			}
		}
		if (t == 38) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MINT), KitCore.up(feet, 0.7), true);
			KitCore.blast(h, KitCore.up(feet, 0.5), new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
				"minecraft:entity.endermite.hurt", new Object[] {"minecraft:reverse_portal", 3},
				new Object[] {"minecraft:portal", 2}, new Object[] {"minecraft:crit", 1}));
			KitCore.stage(h, new KitCore.Shockwave(at, 8.0, 14, KitCore.Look.dust(PEARL, 1.7f))
				.trail(KitCore.Look.of("minecraft:portal")));
			KitCore.stage(h, new KitCore.Column(at, 6.0, 0.5, 5, 12,
				KitCore.Look.of("minecraft:reverse_portal").spread(0.15, 0.35, 0.15)));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.Prop.removeAll(h, orbs);
		KitCore.Prop.removeAll(h, extra);
		clearPearls(h);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 0.6), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 5.0, 0.5, 16, 26,
			KitCore.Look.of("minecraft:reverse_portal").spread(0.15, 0.35, 0.15)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 7.0 : 4.0, 16, KitCore.Look.dust(PEARL, 1.7f))
			.trail(KitCore.Look.of("minecraft:portal")));
		KitCore.blast(h, KitCore.up(feet, 0.6), new KitCore.Blast(last ? 3.5f : 2.0f, "minecraft:explosion",
			"minecraft:entity.endermite.death", new Object[] {"minecraft:reverse_portal", 3},
			new Object[] {"minecraft:portal", 2}, new Object[] {"minecraft:large_smoke", 1}));
		if (last) KitCore.Debris.burst(h, "minecraft:obsidian", KitCore.up(feet, 0.4), 5, 0.4, 0.16f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, orbs);
		KitCore.Prop.removeAll(h, extra);
		clearPearls(h);
		h.entity().setInvisible(false);
		turnSound = null;
	}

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
		boolean enraged = h.enraged();
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> GateRush.start(this, h, h.rng(), focus, enraged);
			case 1 -> BlinkBite.start(this, h, h.rng(), focus, enraged);
			case 2 -> DebtMark.start(this, h, h.rng(), focus, enraged);
			case 3 -> OrbitSpin.start(this, h, h.rng(), focus, enraged);
			case 4 -> BurrowBite.start(this, h, h.rng(), focus, enraged);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class GateRush implements KitAttack {
		final EndermiteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double range, radius, k;
		float damage, edge;
		int pearlCount, fuseLeft, mode; // 0 fuse,1 rush,2 fizzle,3 settle,4 done
		int left, total, subLeft;
		boolean warned, hidden;
		final List<Vec3> rest = new ArrayList<>();

		private GateRush(EndermiteKit kit) {
			this.kit = kit;
		}

		static GateRush start(EndermiteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			GateRush a = new GateRush(kit);
			a.range = v.ranged("gate_rush.range", 40.0, 8.0, 64.0);
			Vec3 target0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			Vec3 from = h.entity().position();
			double[] fwd = KitCore.flatDir(from, target);
			double[] side = KitCore.turn(fwd, Math.PI / 2.0);
			double off = 3.4 * kit.k(h);
			a.pearlCount = (int) v.ranged("gate_rush.pearls", 3.0, 1.0, 6.0);
			Vec3[] rawSpots = {target, KitCore.ahead(target, side, off), KitCore.ahead(target, side, -off),
				KitCore.ahead(target, fwd, off)};
			int planted = 0;
			for (Vec3 raw : rawSpots) {
				if (kit.pearls.size() >= a.pearlCount) break;
				Vec3 spot = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.5), 2.5, 7.0);
				if (spot == null) spot = raw;
				boolean near = false;
				for (Vec3 p : kit.pearlPositions()) if (KitCore.flatDist(p, spot) < 1.2) near = true;
				if (near) continue;
				kit.plantPearl(h, spot);
				planted++;
				if (planted >= a.pearlCount) break;
			}
			int fuse = (int) Math.round(v.ranged("gate_rush.fuse_seconds", 1.0, 0.3, 5.0) * 20.0);
			if (enraged) fuse = (int) Math.round(fuse * 0.84);
			a.total = Math.max(KitCore.windup(rng, Math.max(fuse - 6, LOCK + 4), 8, 0.3), LOCK + 4);
			a.left = a.total;
			a.radius = v.ranged("gate_rush.radius", 2.8, 0.8, 8.0);
			a.damage = (float) v.ranged("gate_rush.damage", 11.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("gate_rush.edge_share", 0.6, 0.0, 1.0);
			a.k = kit.k(h);
			a.voices.play(h.entity().getEyePosition(), RUSH_OPEN);
			a.hidden = true;
			h.entity().setInvisible(true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.4, 0.4).speed(0.04).count(14),
				KitCore.up(from, 0.4), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.35, 0.35, 0.35).count(10),
				KitCore.up(from, 0.5), true);
			return a;
		}

		void fizzle(KitHost h) {
			h.entity().setInvisible(false);
			hidden = false;
			Vec3 at = groundAt(h, h.entity().position());
			Vec3 p = KitCore.up(at, 0.05);
			h.entity().teleportTo(p.x, p.y, p.z);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.4, 0.4).speed(0.04).count(14),
				KitCore.up(at, 0.4), true);
			voices.play(KitCore.up(at, 0.4), FIZZLE);
			mode = 2;
			subLeft = 40;
		}

		void stop(KitHost h, Vec3 spot) {
			h.entity().setInvisible(false);
			Vec3 p = KitCore.up(spot, 0.08);
			h.entity().teleportTo(p.x, p.y, p.z);
			double rad = radius * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.45);
			hitDisc(h, spot, rad, 3.0 * k, spot, blow, edge);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MINT), KitCore.up(spot, 0.6), true);
			KitCore.blast(h, KitCore.up(spot, 0.4), PEARL_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(spot, 0.08), rad + 1.6, 8,
				KitCore.Look.dust(PEARL, 1.7f)).trail(KitCore.Look.of("minecraft:portal")));
			KitCore.stage(h, new KitCore.Column(KitCore.up(spot, 0.05), rad * 2.0, 0.4 * k, 3, 5,
				KitCore.Look.of("minecraft:reverse_portal").spread(0.1, 0.3, 0.1)));
			KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal")
				.spread(rad * 0.45, 0.4, rad * 0.45).speed(0.06).count(16), KitCore.up(spot, 0.5), true);
			voices.play(KitCore.up(spot, 0.5), RUSH_BURST);
			kit.shatterAt(h, spot, 0.4);
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				List<Vec3> live = new ArrayList<>();
				for (int i = 0; i < Math.min(pearlCount, kit.pearls.size()); i++) live.add(kit.pearls.get(i).at);
				if (live.isEmpty()) {
					fizzle(h);
				} else {
					double rad = radius * k;
					for (Vec3 spot : live) PALETTE.draw(h, markPoints(spot, rad, left, total), left);
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "minecraft:entity.enderman.teleport", KitCore.up(live.get(0), 0.6), 1.7f, 1.4f);
					}
					if (left <= 1) {
						rest.clear();
						rest.addAll(live);
						Vec3 first = rest.remove(0);
						stop(h, first);
						if (rest.isEmpty()) {
							mode = 3;
							subLeft = 12;
						} else {
							mode = 1;
							subLeft = 6;
						}
					} else left--;
				}
			} else if (mode == 1) {
				if (subLeft <= 1) {
					if (rest.isEmpty()) {
						mode = 3;
						subLeft = 10;
					} else {
						stop(h, rest.remove(0));
						subLeft = 6;
					}
				} else subLeft--;
			} else if (mode == 2) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					List<Vec3> ring = KitCore.ring(KitCore.up(feet, 0.5), 0.45, 7, subLeft * 0.35);
					KitCore.draw(h, KitCore.Look.tinted("minecraft:entity_effect", PEARL).sized(1.2f), ring, true);
				}
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			} else if (mode == 3) {
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 4;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (hidden) h.entity().setInvisible(false);
			hidden = false;
		}
	}

	static final class BlinkBite implements KitAttack {
		final EndermiteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double range, halfW, extraLen, radius, k;
		float damage, biteDamage;
		LivingEntity focus;
		int mode; // 0 aim,1 fizzle,2 settle,3 done
		int left, total, subLeft;
		Vec3 from, bite;
		boolean warned;

		private BlinkBite(EndermiteKit kit) {
			this.kit = kit;
		}

		static BlinkBite start(EndermiteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			BlinkBite a = new BlinkBite(kit);
			a.range = v.ranged("blink_bite.range", 40.0, 8.0, 64.0);
			Vec3 target0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			a.voices.play(h.entity().getEyePosition(), BITE_OPEN);
			Vec3 from = kit.pearlNearest(target);
			a.k = kit.k(h);
			a.focus = focus;
			if (from == null) {
				Vec3 at = groundAt(h, h.entity().position());
				a.voices.play(KitCore.up(at, 0.4), BITE_FIZZLE);
				a.mode = 1;
				a.subLeft = 34;
				return a;
			}
			a.halfW = v.ranged("blink_bite.lane_half_width", 1.05, 0.3, 3.0);
			a.extraLen = v.ranged("blink_bite.lane_extra", 2.0, 0.5, 5.0);
			a.radius = v.ranged("blink_bite.bite_radius", 2.6, 0.8, 6.0);
			a.damage = (float) v.ranged("blink_bite.damage", 12.0, 0.0, 1000.0);
			a.biteDamage = (float) v.ranged("blink_bite.bite_damage", 14.0, 0.0, 1000.0);
			int fuse = (int) Math.round(v.ranged("blink_bite.fuse_seconds", 0.85, 0.2, 5.0) * 20.0);
			if (enraged) fuse = (int) Math.round(fuse * 0.84);
			a.total = Math.max(KitCore.windup(rng, Math.max(fuse - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			a.from = from;
			a.bite = target;
			return a;
		}

		void fizzle(KitHost h) {
			Vec3 at = groundAt(h, h.entity().position());
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.35, 0.35, 0.35).speed(0.04).count(12),
				KitCore.up(at, 0.4), true);
			voices.play(KitCore.up(at, 0.4), BITE_FIZZLE);
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				boolean still = false;
				for (Vec3 p : kit.pearlPositions()) if (KitCore.flatDist(p, from) <= 0.4) still = true;
				if (!still) {
					Vec3 target0 = KitCore.aimAt(h, focus, range * 1.5);
					Vec3 next = target0 == null ? null : kit.pearlNearest(landing(h, target0));
					if (next == null) {
						fizzle(h);
						mode = 1;
						subLeft = 34;
						voices.tick(h.level());
						return false;
					}
					from = next;
				}
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) bite = landing(h, target);
				}
				double[] dir = KitCore.flatDir(from, bite);
				double len = KitCore.flatDist(from, bite) + extraLen * k;
				double hw = halfW * k;
				List<Vec3> points = new ArrayList<>(KitCore.strip(KitCore.up(from, 0.12), dir, len, hw, 10, 3));
				points.addAll(markPoints(bite, radius * k, left, total));
				PALETTE.draw(h, points, left);
				List<Vec3> anchorRing = KitCore.ring(KitCore.up(from, 0.15), 0.6, 10, left * 0.1);
				KitCore.draw(h, KitCore.Look.dust(PEARL, 1.5f), anchorRing, true);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.enderman.teleport", KitCore.up(from, 0.6), 1.7f, 1.4f);
				}
				if (left <= 1) {
					Vec3 p = KitCore.up(from, 0.08);
					h.entity().teleportTo(p.x, p.y, p.z);
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.35, 0.4, 0.35).count(12),
						KitCore.up(from, 0.5), true);
					double rad = radius * k;
					Vec3 mid = KitCore.ahead(from, dir, len * 0.5);
					for (LivingEntity e : KitCore.within(h, mid, len * 0.5 + hw + 2.0, 3.0 * k)) {
						Vec3 pos = e.position();
						boolean inBite = KitCore.flatDist(pos, bite) <= rad;
						boolean onLane = KitCore.onLane(from, dir, len, hw, pos);
						if (!(inBite || onLane)) continue;
						KitCore.Blow blow = new KitCore.Blow(inBite ? biteDamage : damage, false)
							.push(inBite ? 0.8 : 0.5, 0.4);
						KitCore.land(h, e, from, blow);
					}
					List<Vec3> lane = KitCore.line(KitCore.up(from, 0.5), KitCore.up(bite, 0.5), 9);
					KitCore.draw(h, KitCore.Look.dust(MINT, 1.7f), lane, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.3, 0.3).count(6),
						KitCore.up(bite, 0.6), true);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MINT), KitCore.up(bite, 0.7), true);
					KitCore.blast(h, KitCore.up(bite, 0.4), new KitCore.Blast(2.4f, "minecraft:sweep_attack",
						"minecraft:entity.endermite.hurt", new Object[] {"minecraft:crit", 3},
						new Object[] {"minecraft:reverse_portal", 2}));
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(bite, 0.08), rad + 1.4, 8,
						KitCore.Look.dust(PEARL, 1.6f)).trail(KitCore.Look.of("minecraft:portal")));
					voices.play(KitCore.up(from, 0.5), BITE_HIT);
					voices.play(KitCore.up(bite, 0.5), BITE_HIT);
					mode = 2;
					subLeft = 14;
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					List<Vec3> ring = KitCore.ring(KitCore.up(feet, 0.5), 0.45, 7, subLeft * 0.35);
					KitCore.draw(h, KitCore.Look.tinted("minecraft:entity_effect", PEARL).sized(1.2f), ring, true);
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

	static final class DebtMark implements KitAttack {
		final EndermiteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double range, radius, k;
		float damage, edge;
		int fuse, slow, mode; // 0 mark,1 settle,2 done
		int left, total, subLeft;
		Vec3 at;
		boolean warned;
		LivingEntity focus;

		private DebtMark(EndermiteKit kit) {
			this.kit = kit;
		}

		static DebtMark start(EndermiteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			DebtMark a = new DebtMark(kit);
			a.range = v.ranged("debt_mark.range", 40.0, 8.0, 64.0);
			Vec3 target0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			a.fuse = (int) Math.round(v.ranged("debt_mark.fuse_seconds", 1.15, 0.1, 20.0) * 20.0);
			if (enraged) a.fuse = (int) Math.round(a.fuse * 0.84);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.fuse - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			a.radius = v.ranged("debt_mark.radius", 3.5, 1.0, 10.0);
			a.damage = (float) v.ranged("debt_mark.damage", 10.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("debt_mark.edge_share", 0.4, 0.0, 1.0);
			a.slow = (int) Math.round(v.ranged("debt_mark.slow_seconds", 3.5, 0.1, 20.0) * 20.0);
			a.k = kit.k(h);
			a.focus = focus;
			a.at = target;
			a.voices.play(h.entity().getEyePosition(), DEBT_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				double rad = radius * k;
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) at = landing(h, target);
				}
				PALETTE.draw(h, markPoints(at, rad, left, total), left);
				if (left % 3 == 0) {
					for (Vec3 p : kit.pearlPositions()) {
						if (KitCore.flatDist(p, at) <= rad) {
							List<Vec3> ring = KitCore.ring(KitCore.up(p, 0.14), 0.7, 10, left * 0.1);
							KitCore.draw(h, KitCore.Look.dust(PEARL, 1.5f), ring, true);
						}
					}
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.endermite.ambient", KitCore.up(at, 0.6), 1.8f, 1.3f);
				}
				if (left <= 1) {
					Vec3 spot = kit.shatterNear(h, at, rad);
					if (spot != null) {
						KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal")
							.spread(rad * 0.35, 0.4, rad * 0.35).count(16), KitCore.up(spot, 0.6), true);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.2, 9,
							KitCore.Look.dust(PEARL, 1.7f)));
						voices.play(KitCore.up(spot, 0.5), DEBT_DISCHARGE);
					} else {
						KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.3, 0.3);
						List<LivingEntity> struck = hitDisc(h, at, rad, 3.2 * k, at, blow, edge);
						for (LivingEntity e : struck) KitCore.applyEffect(e, "minecraft:slowness", slow, 0);
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MINT), KitCore.up(at, 0.6), true);
						KitCore.blast(h, KitCore.up(at, 0.4), PEARL_BLAST);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.6, 9,
							KitCore.Look.dust(PEARL, 1.7f)).trail(KitCore.Look.of("minecraft:portal")));
						KitCore.stage(h, new KitCore.Column(KitCore.up(at, 0.05), rad * 1.8, 0.4 * k, 3, 5,
							KitCore.Look.of("minecraft:reverse_portal").spread(0.12, 0.3, 0.12)));
						voices.play(KitCore.up(at, 0.5), DEBT_COLLECT);
					}
					mode = 1;
					subLeft = 10;
				} else left--;
			} else if (mode == 1) {
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	static final class OrbitSpin implements KitAttack {
		final EndermiteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double range, orbitR, hitR, k;
		float damage, edge;
		int windup, spinTicks, turn, mode; // 0 wind,1 spin,2 settle,3 done
		int left, total, subLeft;
		Vec3 center;
		double angle;
		final List<Integer> hit = new ArrayList<>();
		boolean warned;

		private OrbitSpin(EndermiteKit kit) {
			this.kit = kit;
		}

		static OrbitSpin start(EndermiteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			OrbitSpin a = new OrbitSpin(kit);
			a.range = v.ranged("orbit_spin.range", 40.0, 8.0, 64.0);
			Vec3 target0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			Vec3 from = h.entity().position();
			double[] fwd = KitCore.flatDir(target, from);
			a.angle = Math.atan2(fwd[1], fwd[0]);
			a.k = kit.k(h);
			a.orbitR = v.ranged("orbit_spin.orbit_radius", 4.2, 1.5, 10.0);
			a.hitR = v.ranged("orbit_spin.hit_radius", 2.3, 0.8, 6.0);
			a.damage = (float) v.ranged("orbit_spin.damage", 11.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("orbit_spin.edge_share", 0.7, 0.0, 1.0);
			int wind = (int) Math.round(v.ranged("orbit_spin.windup_seconds", 0.65, 0.2, 5.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.82);
			a.spinTicks = (int) v.ranged("orbit_spin.spin_ticks", 24.0, 6.0, 120.0);
			a.turn = 0;
			// turn_per_tick is a double stored separately below
			a.turnRate = v.ranged("orbit_spin.turn_per_tick", 0.42, 0.05, 1.2);
			a.total = Math.max(KitCore.windup(rng, Math.max(wind - 4, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			a.center = target;
			a.voices.play(h.entity().getEyePosition(), SPIN_OPEN);
			return a;
		}

		double turnRate;

		Vec3 point(Vec3 c, double ang, double r) {
			return new Vec3(c.x + r * Math.cos(ang), c.y, c.z + r * Math.sin(ang));
		}

		static void rotate(Entity e, float yaw) {
			e.setYRot(yaw);
			e.setYHeadRot(yaw);
			e.setYBodyRot(yaw);
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				double orbit = orbitR * k;
				List<Vec3> track = KitCore.ring(KitCore.up(center, 0.1), orbit, 30, 0.0);
				KitCore.draw(h, KitCore.Look.dust(DEEP, 1.3f), track, true);
				Vec3 start = point(center, angle, orbit);
				PALETTE.draw(h, markPoints(start, hitR * k, left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.enderman.teleport", KitCore.up(start, 0.5), 1.7f, 1.5f);
				}
				if (left <= 1) {
					Vec3 pos = point(center, angle, orbit);
					Vec3 p = KitCore.up(pos, 0.08);
					h.entity().teleportTo(p.x, p.y, p.z);
					rotate(h.entity(), KitCore.yawOf(new double[] {-Math.sin(angle), Math.cos(angle)}));
					voices.play(KitCore.up(center, 0.5), SPIN_SPIN);
					mode = 1;
					subLeft = spinTicks;
					hit.clear();
				} else left--;
			} else if (mode == 1) {
				double orbit = orbitR * k;
				double radius = hitR * k;
				Vec3 pos = point(center, angle, orbit);
				Vec3 p = KitCore.up(pos, 0.08);
				h.entity().teleportTo(p.x, p.y, p.z);
				rotate(h.entity(), KitCore.yawOf(new double[] {-Math.sin(angle), Math.cos(angle)}));
				KitCore.draw(h, KitCore.Look.dust(DEEP, 1.3f),
					KitCore.ring(KitCore.up(center, 0.1), orbit, 30, 0.0), true);
				PALETTE.draw(h, markPoints(pos, radius, 1, 1), 1);
				if (subLeft % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.25, 0.2, 0.25).count(2),
						KitCore.up(pos, 0.4), false);
				}
				for (LivingEntity e : KitCore.within(h, pos, radius, 2.6 * k)) {
					if (hit.contains(e.getId())) continue;
					double d = KitCore.flatDist(e.position(), pos);
					float fall = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
					KitCore.Blow blow = new KitCore.Blow(damage * fall, false).push(0.5, 0.4);
					if (KitCore.land(h, e, pos, blow)) hit.add(e.getId());
				}
				angle += turnRate;
				if (subLeft <= 1) {
					mode = 2;
					subLeft = 10;
				} else subLeft--;
			} else if (mode == 2) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.3, 0.2, 0.3).count(2), feet, false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	static final class BurrowBite implements KitAttack {
		final EndermiteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double range, radius, k;
		float damage, edge;
		int fuse, mode; // 0 burrow,1 settle,2 done
		int left, total, subLeft;
		Vec3 at, start;
		boolean warned, hidden;
		LivingEntity focus;

		private BurrowBite(EndermiteKit kit) {
			this.kit = kit;
		}

		static BurrowBite start(EndermiteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			BurrowBite a = new BurrowBite(kit);
			a.range = v.ranged("burrow_bite.range", 40.0, 8.0, 64.0);
			Vec3 target0 = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target0 == null) return null;
			a.at = landing(h, target0);
			a.start = groundAt(h, h.entity().position());
			int fuse = (int) Math.round(v.ranged("burrow_bite.fuse_seconds", 1.05, 0.3, 5.0) * 20.0);
			if (enraged) fuse = (int) Math.round(fuse * 0.84);
			a.fuse = fuse;
			a.total = Math.max(KitCore.windup(rng, Math.max(fuse - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			a.radius = v.ranged("burrow_bite.radius", 3.0, 1.0, 8.0);
			a.damage = (float) v.ranged("burrow_bite.damage", 13.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("burrow_bite.edge_share", 0.5, 0.0, 1.0);
			a.k = kit.k(h);
			a.focus = focus;
			a.voices.play(h.entity().getEyePosition(), BURROW_OPEN);
			a.hidden = true;
			h.entity().setInvisible(true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.2, 0.4).speed(0.05).count(16),
				KitCore.up(a.start, 0.3), true);
			KitCore.puff(h, KitCore.Look.block("minecraft:stone").spread(0.35, 0.15, 0.35).speed(0.12).count(12),
				KitCore.up(a.start, 0.2), true);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				double rad = radius * k;
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) at = landing(h, target);
				}
				PALETTE.draw(h, markPoints(at, rad, left, total), left);
				if (left % 2 == 0 && left > 1) {
					double progress = 1.0 - left / (double) Math.max(1, total);
					Vec3 trail = new Vec3(start.x + (at.x - start.x) * progress, at.y,
						start.z + (at.z - start.z) * progress);
					KitCore.puff(h, KitCore.Look.block("minecraft:stone").spread(0.25, 0.1, 0.25).speed(0.06).count(2),
						KitCore.up(trail, 0.15), false);
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.2, 0.15, 0.2).count(1),
						KitCore.up(trail, 0.3), false);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.endermite.ambient", KitCore.up(at, 0.6), 1.8f, 1.3f);
				}
				if (left <= 1) {
					h.entity().setInvisible(false);
					hidden = false;
					Vec3 p = KitCore.up(at, 0.06);
					h.entity().teleportTo(p.x, p.y, p.z);
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.55);
					hitDisc(h, at, rad, 3.0 * k, at, blow, edge);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", MINT), KitCore.up(at, 0.6), true);
					KitCore.blast(h, KitCore.up(at, 0.4), PEARL_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.6, 8,
						KitCore.Look.dust(PEARL, 1.7f)).trail(KitCore.Look.of("minecraft:large_smoke")));
					KitCore.stage(h, new KitCore.Column(KitCore.up(at, 0.05), rad * 2.0, 0.45 * k, 3, 6,
						KitCore.Look.block("minecraft:stone").spread(0.15, 0.3, 0.15)));
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke")
						.spread(rad * 0.45, 0.3, rad * 0.45).speed(0.06).count(16), KitCore.up(at, 0.4), true);
					voices.play(KitCore.up(at, 0.5), BURROW_EMERGE);
					mode = 1;
					subLeft = 12;
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25, 0.15, 0.25).count(1),
						feet, false);
				}
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (hidden) h.entity().setInvisible(false);
			hidden = false;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.endermitePrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.endermiteRite();
	}
}
