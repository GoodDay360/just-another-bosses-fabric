package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Deep Stalker (rust/src/bosses/cave_spider): Venom Brood meter, five moves, nest. */
public final class CaveSpiderKit implements Kit {
	static final int AIM = 0x3FA7A0;
	static final int LOCKED = 0xC8F25A;
	static final int LOCK = 7;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(AIM, 1.5f),
		KitCore.Look.dust(LOCKED, 1.9f), LOCK);

	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:entity.spider.hiss", new Object[] {"minecraft:poof", 4},
		new Object[] {"minecraft:spore_blossom_air", 3});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.cobweb.break", new Object[] {"minecraft:poof", 4},
		new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast DROP_BLAST = new KitCore.Blast(2.8f, "minecraft:explosion",
		"minecraft:entity.spider.death", new Object[] {"minecraft:poof", 4},
		new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast CEILING_BLAST = new KitCore.Blast(3.4f, "minecraft:explosion",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:poof", 4},
		new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast VEIL_BLAST = new KitCore.Blast(3.2f, "minecraft:explosion",
		"minecraft:entity.spider.hiss", new Object[] {"minecraft:poof", 4},
		new Object[] {"minecraft:spore_blossom_air", 3});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.cobweb.place", 0.6f, 3.5f),
		KitCore.roll(4, "entity.spider.step", 0.55f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.1", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.hurt", 0.5f, 5.0f),
		KitCore.hit(0, "entity.spider.hiss", 0.6f, 4.5f),
		KitCore.roll(0, "block.cobweb.place", 0.6f, 3.5f, 5, 3, 0.08f),
		KitCore.hit(18, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(22, "entity.generic.explode", 0.65f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.death", 0.55f, 5.0f),
		KitCore.hit(0, "entity.spider.death", 0.6f, 4.5f),
		KitCore.roll(2, "entity.spider.step", 0.55f, 3.5f, 4, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));

	static final KitCore.Note[] CALL = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.ambient", 0.65f, 3.5f),
		KitCore.hit(0, "entity.spider.hiss", 1.0f, 3.0f),
		KitCore.roll(3, "entity.spider.step", 0.55f, 3.0f, 3, 2, 0.1f),
		KitCore.hit(8, "entity.player.attack.strong", 1.3f, 2.5f));
	static final KitCore.Note[] SNAP = KitCore.score(
		KitCore.hit(0, "entity.player.attack.strong", 0.55f, 4.0f),
		KitCore.hit(0, "entity.cave_spider.ambient", 0.5f, 4.0f),
		KitCore.hit(1, "entity.spider.hiss", 0.85f, 3.5f));

	static final KitCore.Note[] SPIT = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "entity.spider.hiss", 0.9f, 3.5f),
		KitCore.roll(3, "block.cobweb.place", 0.8f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.3", 0.55f, 3.5f));
	static final KitCore.Note[] LOOSE = KitCore.score(
		KitCore.hit(0, "entity.spider.hiss", 0.5f, 5.0f),
		KitCore.roll(0, "block.bubble_column.upwards_inside", 0.7f, 3.0f, 5, 2, 0.08f),
		KitCore.hit(1, "entity.spider.ambient", 0.55f, 4.0f));

	static final KitCore.Note[] CLIMB = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "entity.spider.step", 0.55f, 3.5f),
		KitCore.roll(2, "block.cobweb.place", 0.8f, 3.0f, 4, 3, 0.09f),
		KitCore.hit(10, "entity.spider.hiss", 0.85f, 3.5f));
	static final KitCore.Note[] CEIL_DROP = KitCore.score(
		KitCore.hit(0, "entity.spider.hiss", 0.5f, 5.0f),
		KitCore.hit(0, "entity.arrow.shoot", 0.6f, 4.0f),
		KitCore.hit(1, "item.mace.smash_ground", 0.6f, 4.5f));
	static final KitCore.Note[] LAND = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 4.5f),
		KitCore.hit(0, "entity.cave_spider.ambient", 0.55f, 4.5f),
		KitCore.hit(1, "entity.spider.ambient", 0.5f, 4.0f));

	static final KitCore.Note[] HANG = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.cobweb.place", 0.6f, 3.5f),
		KitCore.roll(4, "block.tripwire.attach", 0.7f, 3.0f, 4, 4, 0.07f),
		KitCore.hit(16, "item.goat_horn.sound.6", 0.55f, 3.5f));
	static final KitCore.Note[] POP = KitCore.score(
		KitCore.hit(0, "block.cobweb.break", 0.55f, 4.0f),
		KitCore.hit(0, "entity.spider.hiss", 0.9f, 3.5f),
		KitCore.hit(1, "block.tripwire.detach", 0.7f, 3.5f));
	static final KitCore.Note[] HATCH = KitCore.score(
		KitCore.hit(0, "entity.spider.death", 0.55f, 4.5f),
		KitCore.hit(0, "block.cobweb.break", 0.6f, 4.0f),
		KitCore.hit(2, "entity.cave_spider.ambient", 0.65f, 4.0f),
		KitCore.hit(4, "entity.spider.hiss", 0.75f, 4.0f));

	static final KitCore.Note[] VEIL_SPIT = KitCore.score(
		KitCore.hit(0, "entity.cave_spider.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "entity.spider.hiss", 0.75f, 3.5f),
		KitCore.roll(4, "block.cobweb.place", 0.75f, 3.0f, 4, 3, 0.07f),
		KitCore.hit(14, "item.goat_horn.sound.5", 0.55f, 3.5f));
	static final KitCore.Note[] VEIL_BURST = KitCore.score(
		KitCore.hit(0, "entity.spider.death", 0.65f, 4.5f),
		KitCore.hit(0, "entity.generic.explode", 0.75f, 3.5f),
		KitCore.roll(2, "block.bubble_column.upwards_inside", 0.7f, 3.0f, 4, 3, -0.04f));

	static final int MAX_CHARGES = 4;
	static final int DECAY_TICKS = 90;
	static final int WEAK_TICKS = 120;
	static final float BURST_DAMAGE = 9.0f;

	// ---- Presence ----
	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private double spin;
	private int tick;
	private boolean enraged;
	private int turnT;
	private KitCore.Playing turnSound;
	private KitCore.Playing introSound;

	// ---- Venom Brood meter ----
	static final class Venom {
		int entityId;
		int charges;
		int decayIn;
		boolean shown;
		double haloPhase;
		boolean warned;
	}
	private final List<Integer> bites = new ArrayList<>();
	private final List<Venom> venoms = new ArrayList<>();
	private final List<int[]> timedAdds = new ArrayList<>();

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		return phase > 0 || frac <= 0.5f ? 1.4 : 1.0;
	}

	@Override
	public int recoveryTicks(KitHost h, int phase) {
		return 1;
	}

	void queueBite(LivingEntity entity) {
		if (entity != null) bites.add(entity.getId());
	}

	private void layWeak(KitHost h, LivingEntity victim, int ticks, int amp) {
		var holder = BuiltInRegistries.MOB_EFFECT.get(BossUtil.id("minecraft:weakness")).orElse(null);
		if (holder != null) victim.addEffect(new MobEffectInstance(holder, ticks, Math.max(0, amp), false, false, true));
	}

	private void removeWeak(KitHost h, int entityId) {
		Entity e = h.level().getEntity(entityId);
		if (e instanceof LivingEntity le) KitCore.removeEffect(le, "minecraft:weakness");
	}

	private void venomTick(KitHost h) {
		List<Venom> mine = new ArrayList<>(venoms);
		venoms.clear();
		for (Integer id : bites) {
			Venom found = null;
			for (Venom v : mine) if (v.entityId == id) found = v;
			if (found == null) {
				found = new Venom();
				found.entityId = id;
				found.charges = 1;
				found.decayIn = DECAY_TICKS;
				found.shown = false;
				found.haloPhase = Math.sin(id * 0.37);
				found.warned = false;
				mine.add(found);
			} else if (found.charges < MAX_CHARGES) {
				found.charges = Math.min(MAX_CHARGES, found.charges + 1);
				found.decayIn = DECAY_TICKS;
			}
		}
		bites.clear();
		List<Integer> burst = new ArrayList<>();
		List<Venom> keep = new ArrayList<>();
		for (Venom v : mine) {
			Entity e = h.level().getEntity(v.entityId);
			if (!(e instanceof LivingEntity living) || !living.isAlive()) {
				removeWeak(h, v.entityId);
				continue;
			}
			Vec3 at = living.position();
			if (v.shown && v.charges > 0 && !KitCore.hasEffect(living, "minecraft:weakness")) {
				v.charges = 0;
				v.warned = false;
			}
			if (v.charges == 0) {
				removeWeak(h, v.entityId);
				continue;
			}
			v.decayIn--;
			if (v.decayIn <= 0) {
				v.decayIn = DECAY_TICKS;
				v.charges--;
				v.warned = v.charges + 1 >= MAX_CHARGES;
				if (v.charges == 0) {
					removeWeak(h, v.entityId);
					continue;
				}
			}
			if (v.charges >= MAX_CHARGES) {
				burst.add(v.entityId);
				keep.add(v);
				continue;
			}
			int amp = Math.max(0, Math.min(2, v.charges - 1));
			if (!v.shown || !KitCore.hasEffect(living, "minecraft:weakness") || KitCore.effectAmp(living, "minecraft:weakness") != amp) {
				v.shown = true;
				layWeak(h, living, WEAK_TICKS, amp);
			}
			v.haloPhase += 0.16;
			int n = v.charges;
			List<Vec3> halo = KitCore.ring(KitCore.up(at, 0.9), 0.75, n * 2, v.haloPhase);
			KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.3f), halo, false);
			if (v.charges + 1 >= MAX_CHARGES) {
				if (!v.warned) {
					v.warned = true;
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(at, 1.0), 2.0f, 1.3f);
				}
				List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.15), 0.9, 12, -v.haloPhase);
				KitCore.draw(h, KitCore.Look.dust(AIM, 1.4f), ring, true);
			}
			keep.add(v);
		}
		for (Integer id : burst) {
			Entity e = h.level().getEntity(id);
			if (e instanceof LivingEntity living) {
				Vec3 at = living.position();
				BossUtil.soul(h.level(), living, BURST_DAMAGE, h.entity());
				KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.8f).spread(0.6, 0.9, 0.6).speed(0.15).count(22),
					KitCore.up(at, 1.0), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.6, 1.0, 0.6).speed(0.1).count(14),
					KitCore.up(at, 1.0), true);
				KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(at, 1.0), 2.8f, 0.8f);
				KitCore.sound(h.level(), "minecraft:entity.player.hurt", KitCore.up(at, 1.0), 2.0f, 1.2f);
				removeWeak(h, id);
			}
			keep.removeIf(v -> v.entityId == id);
		}
		venoms.addAll(keep);
	}

	private void cleanVenom(KitHost h) {
		for (Venom v : venoms) removeWeak(h, v.entityId);
		venoms.clear();
		bites.clear();
	}

	void summonTimed(KitHost h, String kind, List<Vec3> spots, int ticks, int rgb) {
		for (Vec3 spot : spots) {
			if (timedAdds.size() >= 48) break;
			int id = h.spawnAdd(kind, spot);
			if (id >= 0) timedAdds.add(new int[] {id, ticks});
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7, 0.7, 0.7).speed(0.04).count(16), spot, false);
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.9, 0.9, 0.9).speed(0.25).count(14), spot, false);
			KitCore.puff(h, KitCore.Look.dust(rgb, 1.4f).spread(0.9, 0.9, 0.9).speed(0.15).count(20), spot, false);
			KitCore.sound(h.level(), "minecraft:entity.zombie.infect", spot, 1.4f, 0.7f);
		}
	}

	private void tickTimed(KitHost h) {
		if (timedAdds.isEmpty()) return;
		List<int[]> keep = new ArrayList<>();
		for (int[] a : timedAdds) {
			a[1]--;
			Entity e = h.level().getEntity(a[0]);
			if (a[1] > 0 && e != null) {
				keep.add(a);
				continue;
			}
			if (e != null) {
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6, 0.6, 0.6).speed(0.06).count(10),
					e.position(), false);
			}
			h.forgetAdd(a[0]);
		}
		timedAdds.clear();
		timedAdds.addAll(keep);
	}

	private void ensurePieces(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		LivingEntity e = h.entity();
		Vec3 eyes = e.getEyePosition();
		double width = e.getBbWidth(), height = e.getBbHeight();
		for (int i = 0; i < 2; i++) {
			double a = i * Math.PI;
			Vec3 at = new Vec3(eyes.x + width * 0.5 * Math.cos(a), eyes.y + height * 0.4,
				eyes.z + width * 0.5 * Math.sin(a));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:spider_eye", at, 0f, 0f,
				KitCore.Pose.sized(1.1f), KitCore.Style.glowing(enraged ? LOCKED : AIM).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void placePieces(KitHost h) {
		LivingEntity e = h.entity();
		Vec3 eyes = e.getEyePosition();
		double width = e.getBbWidth(), height = e.getBbHeight();
		double radius = width * 0.62;
		double lift = height * 0.55;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.13 + i * 1.6) * 0.08;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		introSound = new KitCore.Playing(ARRIVE);
		ensurePieces(h);
		Vec3 at = h.entity().position();
		Vec3 ground = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(ground, 6.0, 12, KitCore.Look.dust(AIM, 1.4f))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(ground, 8.0, 0.7, 8, 12,
			KitCore.Look.of("minecraft:spore_blossom_air").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(ground, 0.0), 6.0, 6.0, 4, 46,
			KitCore.Look.of("minecraft:spore_blossom_air").count(2)));
		KitCore.blast(h, KitCore.up(ground, 0.6), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		float frac = h.entity().getMaxHealth() <= 0 ? 1.0f : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		if (h.enraged() != enr) h.setEnraged(enr);
		tick++;
		venomTick(h);
		tickTimed(h);
		ensurePieces(h);
		spin += enraged ? 0.22 : 0.11;
		if (tick % 2 == 0) placePieces(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.dust(AIM, 1.1f).spread(0.7, 0.1, 0.7).count(3),
				KitCore.up(at, 0.15), false);
			KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.4, 0.5, 0.4).count(2), eyes, false);
			if (enraged) {
				KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.3f).spread(0.5, 0.7, 0.5).count(3), eyes, false);
			}
		}
		if (!enraged && enr) {
			enraged = true;
			turnT = 28;
			turnSound = new KitCore.Playing(TURN);
			Vec3 at = h.entity().position();
			Vec3 ground = ground(h, at);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(ground, 0.2), 7.0, 4.0, 24, 6, true,
				KitCore.Look.of("minecraft:spore_blossom_air").count(2)));
		}
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
		if (turnT > 0) {
			turnT--;
			Vec3 ground = ground(h, h.entity().position());
			if (turnT % 3 == 0) {
				double k = turnT / 28.0;
				List<Vec3> pts = KitCore.ring(KitCore.up(ground, 0.2), 6.0 * k + 0.6, 22, turnT * 0.2);
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.5f), pts, true);
			}
			if (turnT == 14) {
				KitCore.stage(h, new KitCore.Shockwave(ground, 7.0, 10, KitCore.Look.dust(LOCKED, 1.5f))
					.trail(KitCore.Look.of("minecraft:spore_blossom_air")));
				KitCore.blast(h, KitCore.up(ground, 0.6), TURN_BLAST);
			}
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 ground = ground(h, at);
		int n = Math.max(1, pieces.size());
		int i = 0;
		for (KitCore.Prop p : new ArrayList<>(pieces)) {
			Vec3 from = p.position(h);
			if (from != null) {
				double a = i / (double) n * KitCore.TAU;
				KitCore.Debris.fling(h, "minecraft:cobweb", from,
					new Vec3(Math.cos(a) * 0.1, 0.24, Math.sin(a) * 0.1), ground.y, 0.26f, h.rng());
			}
			p.remove(h);
			i++;
		}
		pieces.clear();
		cleanVenom(h);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(ground, 0.8), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(ground, 6.5, 12, KitCore.Look.dust(AIM, 1.4f))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(ground, 10.0, 0.7, 10, 12,
			KitCore.Look.of("minecraft:spore_blossom_air").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(ground, 0.0), 7.0, 7.0, 5, 60,
			KitCore.Look.of("minecraft:spore_blossom_air").count(2)));
		KitCore.blast(h, KitCore.up(ground, 0.6), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		cleanVenom(h);
		timedAdds.clear();
		turnSound = null;
		introSound = null;
	}

	// ---- Aim / geometry helpers ----
	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(48, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, n, 0.0));
		double grow = 1.0 - Math.max(left - 1, 0) / (double) Math.max(1, total);
		double inner = Math.max(radius * grow, 0.25);
		pts.addAll(KitCore.ring(g, inner, (int) (n * grow) + 4, left * 0.12));
		return pts;
	}

	static List<Vec3> conePoints(Vec3 apex, double[] dir, double length, double width, double close) {
		List<Vec3> pts = new ArrayList<>(KitCore.wedge(KitCore.up(apex, 0.12), dir, length, width, 30));
		if (close < 0.999) {
			pts.addAll(KitCore.arc(KitCore.up(apex, 0.12), length * Math.max(0.08, Math.min(1.0, close)),
				dir, width, 12));
		}
		return pts;
	}

	static boolean inCone(Vec3 apex, double[] dir, double length, double half, Vec3 at) {
		double dx = at.x - apex.x, dz = at.z - apex.z;
		double d = Math.sqrt(dx * dx + dz * dz);
		if (d > length || at.y < apex.y - 1.0 || at.y > apex.y + 3.0) return false;
		if (d < 0.6) return true;
		double dot = (dx * dir[0] + dz * dir[1]) / d;
		return dot >= Math.cos(half);
	}

	static Double ceilingAbove(KitHost h, Vec3 at, double maxUp) {
		double d = 1.0;
		while (d <= maxUp) {
			AABB probe = new AABB(at.x - 0.3, at.y + d, at.z - 0.3, at.x + 0.3, at.y + d + 0.3, at.z + 0.3);
			if (BossUtil.hasCollisions(h.level(), probe)) return at.y + d;
			d += 0.5;
		}
		return null;
	}

	static Vec3 sacSpot(KitHost h, Vec3 at) {
		Vec3 base = ground(h, at);
		Double top = ceilingAbove(h, base, 5.0);
		double y;
		if (top != null) {
			y = Math.max(Math.min(top - 0.6, base.y + 3.4), base.y + 2.0);
		} else {
			y = base.y + 3.0;
		}
		return new Vec3(base.x, y, base.z);
	}

	static List<LivingEntity> near(KitHost h, Vec3 at, double radius) {
		AABB box = new AABB(at.x - radius, at.y - 1.0, at.z - radius, at.x + radius, at.y + 3.0, at.z + radius);
		List<LivingEntity> out = new ArrayList<>();
		for (Entity e : h.level().getEntities((Entity) null, box, e -> true)) {
			if (e instanceof LivingEntity le && KitCore.hits(h, le)
				&& KitCore.flatDist(le.position(), at) <= radius) out.add(le);
		}
		LivingEntity target = h.cx().target();
		if (target != null && target.isAlive() && KitCore.hits(h, target) && !out.contains(target)
			&& KitCore.flatDist(target.position(), at) <= radius) out.add(target);
		return out;
	}

	// ---- Brain ----
	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		float now = h.entity().getMaxHealth() <= 0 ? 1.0f : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || now <= 0.5f;
		boolean mini = h.profile().phases.size() > 1;
		List<Integer> pool = new ArrayList<>();
		for (int i = 0; i < 5; i++) {
			boolean allowed;
			if (mini && phase == 0) allowed = i <= 2;
			else allowed = phase > 0 || enr || i <= 2;
			if (allowed) pool.add(i);
		}
		String[] sections = {"venom_bite", "venom_spray", "ceiling_drop", "egg_sacs", "toxic_veil"};
		double[] defaults = {1.0, 1.1, 1.0, 1.1, 1.0};
		Values v = h.values();
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			double w = v.ranged(sections[pool.get(i)] + ".weight", defaults[pool.get(i)], 0.0, 100.0);
			weights[i] = Math.max(0.0, w);
			total += weights[i];
		}
		if (pool.isEmpty() || total <= 0) return null;
		double roll = h.rng().unit() * total;
		int index = pool.get(pool.size() - 1);
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll < 0) {
				index = pool.get(i);
				break;
			}
		}
		LivingEntity focus = null;
		LivingEntity cur = h.cx().target();
		LivingEntity lastFocus = lastTarget;
		if (lastFocus != null && lastFocus.isAlive()) focus = lastFocus;
		else if (cur != null && cur.isAlive()) focus = cur;
		KitAttack attack = switch (index) {
			case 0 -> new VenomBite().start(h, h.rng(), focus, enr);
			case 1 -> new VenomSpray().start(h, h.rng(), focus, enr);
			case 2 -> new CeilingDrop().start(h, h.rng(), focus, enr);
			case 3 -> new EggSacs().start(h, h.rng(), focus, enr);
			case 4 -> new ToxicVeil().start(h, h.rng(), focus, enr);
			default -> null;
		};
		lastTarget = KitCore.pickTarget(h, h.profile().reach, lastFocus);
		return attack;
	}

	private LivingEntity lastTarget;

	// ---- Venom Bite ----
	final class VenomBite implements KitAttack {
		static final int SWEEP = 4;
		Vec3 apex;
		double[] dir;
		double range, half;
		float damage;
		LivingEntity focus;
		int left, total;
		int bitesLeft;
		boolean enraged;
		boolean locked;
		int sweep;
		final List<Integer> struck = new ArrayList<>();
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 5;
		int tick;

		KitAttack start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			range = v.ranged("venom_bite.range", 5.75, 2.0, 9.0);
			Vec3 target = KitCore.aimAt(h, focus, range * 3.0);
			if (target == null) return null;
			apex = ground(h, h.entity().position());
			dir = KitCore.flatDir(apex, target);
			left = KitCore.windup(rng, 11, 5, 0.3) + LOCK;
			voices.play(h.entity().getEyePosition(), CALL);
			this.focus = focus;
			this.half = Math.toRadians(v.ranged("venom_bite.angle", 120.0, 30.0, 180.0) * 0.5);
			this.damage = (float) v.ranged("venom_bite.damage", 15.0, 0.0, 1000.0);
			this.total = left;
			this.bitesLeft = enraged ? 2 : 1;
			this.enraged = enraged;
			return this;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (sweep > 0) {
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.2);
				for (LivingEntity e : near(h, apex, range)) {
					if (struck.contains(e.getId())) continue;
					if (inCone(apex, dir, range, half, e.position())) {
						struck.add(e.getId());
						if (KitCore.land(h, e, apex, blow)) queueBite(e);
					}
				}
				double k = 1.0 - sweep / (double) SWEEP;
				double[] from = KitCore.turn(dir, -half);
				double sweepAngle = half * 2.0 * k;
				KitCore.stage(h, new KitCore.Slash(KitCore.up(apex, 0.9), range, from, Math.max(sweepAngle, 0.15),
					3, KitCore.Look.dust(LOCKED, 1.5f).count(2), 3));
				sweep--;
				if (sweep == 0) {
					if (bitesLeft > 1) {
						bitesLeft--;
						struck.clear();
						left = KitCore.windup(h.rng(), 8, 3, 0.25) + LOCK;
						total = left;
						locked = false;
						voices.play(apex, SNAP);
					} else {
						tail = enraged ? 6 : 2;
					}
				}
				voices.tick(h.level());
				return false;
			}
			if (left > 0) {
				apex = ground(h, h.entity().position());
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 3.0);
					if (target != null) dir = KitCore.flatDir(apex, target);
				}
				double close = 1.0 - left / (double) Math.max(1, total);
				List<Vec3> pts = conePoints(apex, dir, range, half * 2.0, close);
				PALETTE.draw(h, pts, left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(apex, 0.8), 2.6f, 1.25f);
				}
				left--;
				if (left == 0) {
					sweep = SWEEP;
					voices.play(KitCore.up(apex, 0.8), SNAP);
				}
			} else {
				tail--;
			}
			voices.tick(h.level());
			return left <= 0 && sweep <= 0 && tail <= 0;
		}
	}

	// ---- Venom Spray ----
	final class VenomSpray implements KitAttack {
		Vec3 apex;
		double[] dir;
		double range, half;
		float damage;
		LivingEntity focus;
		int left, total;
		int sweepsLeft;
		boolean locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 5;
		int tick;

		KitAttack start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			range = v.ranged("venom_spray.range", 10.0, 3.0, 16.0);
			Vec3 target = KitCore.aimAt(h, focus, range * 1.9);
			if (target == null) return null;
			apex = ground(h, h.entity().position());
			dir = KitCore.flatDir(apex, target);
			left = KitCore.windup(rng, 19, 6, 0.25) + LOCK;
			voices.play(h.entity().getEyePosition(), SPIT);
			this.half = Math.toRadians(v.ranged("venom_spray.angle", 58.0, 10.0, 140.0) * 0.5);
			this.damage = (float) v.ranged("venom_spray.damage", 10.0, 0.0, 1000.0);
			this.focus = focus;
			this.total = left;
			this.sweepsLeft = enraged ? 2 : 1;
			return this;
		}

		void spray(KitHost h) {
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.4, 0.2);
			for (LivingEntity e : near(h, apex, range)) {
				if (inCone(apex, dir, range, half, e.position()) && KitCore.land(h, e, apex, blow)) queueBite(e);
			}
			Vec3 level = KitCore.up(apex, 1.0);
			for (int k = 0; k < 5; k++) {
				double a = -half + 2.0 * half * k / 4.0;
				double[] d = KitCore.turn(dir, a);
				List<Vec3> pts = new ArrayList<>();
				for (int i = 0; i < 8; i++) {
					double r = range * (i + 0.5) / 8.0;
					Vec3 p = KitCore.ahead(level, d, r);
					pts.add(new Vec3(p.x, p.y + r * 0.08, p.z));
				}
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.6f).count(2), pts, true);
				KitCore.draw(h, KitCore.Look.of("minecraft:spore_blossom_air"), pts, true);
			}
			KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.5, 0.5, 0.5).speed(0.12).count(16),
				level, true);
			KitCore.sound(h.level(), "minecraft:entity.spider.hiss", level, 3.0f, 0.85f);
			voices.play(level, LOOSE);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (left > 0) {
				apex = ground(h, h.entity().position());
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 2.4);
					if (target != null) dir = KitCore.flatDir(apex, target);
				}
				double close = 1.0 - left / (double) Math.max(1, total);
				PALETTE.draw(h, conePoints(apex, dir, range, half * 2.0, close), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(apex, 1.0), 2.8f, 1.1f);
				}
				left--;
				if (left == 0) {
					spray(h);
					if (sweepsLeft > 1) {
						sweepsLeft--;
						left = KitCore.windup(h.rng(), 8, 3, 0.2) + LOCK;
						total = left;
						locked = false;
						Vec3 target = KitCore.aimAt(h, focus, range * 2.4);
						if (target != null) dir = KitCore.flatDir(apex, target);
					} else {
						tail = 5;
					}
				}
			} else if (tail > 0) {
				tail--;
			}
			voices.tick(h.level());
			return left <= 0 && tail <= 0;
		}
	}

	// ---- Ceiling Drop ----
	final class CeilingDrop implements KitAttack {
		static final double HANG = 7.0;
		static final int HANG_PHASE = 0, FALL_PHASE = 1, TAIL_PHASE = 2;
		Vec3 center, hang;
		double radius, range;
		float damage;
		LivingEntity focus;
		int left, total;
		int dropsLeft;
		int phase = HANG_PHASE;
		int fallLeft;
		boolean hung, locked;
		final KitCore.Voices voices = new KitCore.Voices();
		int tail = 5;
		int tick;

		Vec3 hangPoint(KitHost h, Vec3 at) {
			Double top = ceilingAbove(h, at, HANG + 0.5);
			double y = top != null ? Math.max(top - 1.4, at.y + 2.2) : at.y + HANG;
			return new Vec3(at.x, y, at.z);
		}

		KitAttack start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			range = v.ranged("ceiling_drop.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			center = ground(h, target);
			left = KitCore.windup(rng, 19, 6, 0.2) + LOCK;
			voices.play(h.entity().getEyePosition(), CLIMB);
			Vec3 me = ground(h, h.entity().position());
			hang = hangPoint(h, me);
			radius = v.ranged("ceiling_drop.radius", 4.25, 1.2, 8.0);
			damage = (float) v.ranged("ceiling_drop.damage", 16.0, 0.0, 1000.0);
			this.focus = focus;
			this.total = left;
			this.dropsLeft = enraged ? 2 : 1;
			return this;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (phase == HANG_PHASE) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						center = ground(h, target);
						hang = hangPoint(h, ground(h, h.entity().position()));
					}
				}
				Vec3 groundAt = ground(h, hang);
				KitCore.draw(h, KitCore.Look.dust(AIM, 1.0f), KitCore.line(KitCore.up(groundAt, 0.4), hang, 10), false);
				PALETTE.draw(h, circlePoints(center, radius, left, total), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", hang, 2.8f, 1.15f);
				}
				if (left <= LOCK && !hung && left > 0) {
					hung = true;
					h.entity().teleportTo(hang.x, hang.y, hang.z);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.4, 0.4, 0.4).count(10), hang, true);
					KitCore.sound(h.level(), "minecraft:block.cobweb.place", hang, 2.4f, 0.9f);
				}
				left--;
				if (left == 0) {
					phase = FALL_PHASE;
					fallLeft = 6;
					voices.play(hang, CEIL_DROP);
				}
			} else if (phase == FALL_PHASE) {
				fallLeft--;
				double p = 1.0 - Math.max(0, fallLeft) / 6.0;
				Vec3 at = hang.add(center.subtract(hang).scale(p));
				h.entity().teleportTo(at.x, at.y, at.z);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.4f).spread(0.25, 0.25, 0.25).count(5), at, true);
				}
				if (fallLeft <= 0) {
					h.entity().teleportTo(center.x, center.y, center.z);
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.6, 0.3);
					for (LivingEntity e : near(h, center, radius)) {
						if (KitCore.land(h, e, hang, blow)) queueBite(e);
					}
					KitCore.blast(h, KitCore.up(center, 0.8), CEILING_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.0, 8,
						KitCore.Look.dust(LOCKED, 1.4f)).trail(KitCore.Look.of("minecraft:poof")));
					KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.8, 0.4, 0.8).speed(0.12).count(16),
						KitCore.up(center, 0.6), true);
					KitCore.sound(h.level(), "minecraft:item.mace.smash_ground", KitCore.up(center, 0.3), 3.0f, 0.65f);
					voices.play(center, LAND);
					if (dropsLeft > 1) {
						dropsLeft--;
						Vec3 target = KitCore.aimAt(h, focus, range);
						if (target != null) center = ground(h, target);
						hang = hangPoint(h, center);
						left = KitCore.windup(h.rng(), 10, 4, 0.2) + LOCK;
						total = left;
						hung = false;
						locked = false;
						phase = HANG_PHASE;
					} else {
						phase = TAIL_PHASE;
					}
				}
			} else {
				tail--;
				if (tail <= 0) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Egg Sacs ----
	final class EggSacs implements KitAttack {
		static final class Sac {
			Vec3 spot, ground;
			double radius;
			int left, total;
			KitCore.Prop prop;
			int hitbox = -1;
			boolean resolved;
			int tick;
			final KitCore.Voices voices = new KitCore.Voices();
		}
		final List<Sac> sacs = new ArrayList<>();
		float damage;
		int spiders;
		int spiderTicks;
		int tail = 8;
		int tick;

		KitAttack start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			if (!enraged) return null;
			Values v = h.values();
			double range = v.ranged("egg_sacs.range", 28.0, 4.0, 64.0);
			double radius = v.ranged("egg_sacs.radius", 3.75, 1.2, 8.0);
			int count = (int) v.ranged("egg_sacs.count", 3.0, 1.0, 5.0);
			int hatch = (int) Math.round(v.ranged("egg_sacs.hatch_seconds", 2.2, 0.8, 6.0) * 20.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			List<Vec3> fighterPos = new ArrayList<>();
			for (var p : h.cx().fighters(range)) fighterPos.add(p.position());
			List<Vec3> bases = new ArrayList<>();
			bases.add(first);
			for (int i = 1; i < count; i++) {
				Vec3 base = fighterPos.isEmpty() ? first : fighterPos.get(i % fighterPos.size());
				double a = i * 2.1 + rng.unit() * 0.6;
				bases.add(new Vec3(base.x + 3.2 * Math.cos(a), base.y, base.z + 3.2 * Math.sin(a)));
			}
			int i = 0;
			for (Vec3 base : bases) {
				Vec3 gr = ground(h, base);
				Vec3 spot = sacSpot(h, base);
				int left = hatch + i * 8 + LOCK;
				CompoundTag nbt = new CompoundTag();
				nbt.putFloat("width", 1.4f);
				nbt.putFloat("height", 1.4f);
				nbt.putByte("response", (byte) 1);
				ListTag tags = new ListTag();
				tags.add(StringTag.valueOf(Fx.FX_TAG));
				nbt.put("Tags", tags);
				Entity hit = Fx.summonHelper(h.level(), "minecraft:interaction", KitCore.up(spot, -0.7), nbt);
				int hitbox = -1;
				if (hit != null) {
					hitbox = hit.getId();
					Strikes.watch(hitbox);
				}
				Sac s = new Sac();
				s.spot = spot;
				s.ground = gr;
				s.radius = radius;
				s.left = left;
				s.total = left;
				s.prop = KitCore.spawnItem(h, "minecraft:spider_eye", spot, 0f, 0f,
					KitCore.Pose.sized(2.0f), KitCore.Style.glowing(LOCKED).glide(2));
				s.hitbox = hitbox;
				s.voices.play(spot, HANG);
				sacs.add(s);
				i++;
			}
			if (sacs.isEmpty()) return null;
			damage = (float) v.ranged("egg_sacs.damage", 8.0, 0.0, 1000.0);
			spiders = (int) v.ranged("egg_sacs.spiders", 2.0, 0.0, 4.0);
			spiderTicks = (int) Math.round(v.ranged("egg_sacs.spider_seconds", 12.0, 2.0, 60.0) * 20.0);
			return this;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			for (Sac sac : sacs) {
				if (sac.resolved) {
					sac.voices.tick(h.level());
					continue;
				}
				sac.tick++;
				if (sac.hitbox >= 0 && Strikes.take(sac.hitbox)) {
					if (sac.prop != null) {
						sac.prop.remove(h);
						sac.prop = null;
					}
					Strikes.forget(sac.hitbox);
					Entity e = h.level().getEntity(sac.hitbox);
					if (e != null) Fx.discardHelper(h.level(), e);
					sac.hitbox = -1;
					sac.resolved = true;
					Vec3 at = sac.spot;
					KitCore.puff(h, KitCore.Look.dust(AIM, 1.5f).spread(0.4, 0.4, 0.4).count(14), at, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.4, 0.4, 0.4).count(8), at, true);
					KitCore.sound(h.level(), "minecraft:block.cobweb.break", at, 2.4f, 1.15f);
					sac.voices.play(at, POP);
					sac.voices.tick(h.level());
					continue;
				}
				KitCore.draw(h, KitCore.Look.dust(AIM, 0.9f),
					KitCore.line(KitCore.up(sac.ground, 0.2), sac.spot, 10), false);
				PALETTE.draw(h, circlePoints(sac.ground, sac.radius, sac.left, sac.total), sac.left);
				if (sac.prop != null && sac.tick % 5 == 0) {
					float pulse = 2.0f + 0.25f * (float) Math.sin(sac.tick * 0.6);
					sac.prop.pose(h, KitCore.Pose.sized(pulse), 5);
				}
				if (sac.tick % 4 == 0) {
					KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.1f).spread(0.2, 0.2, 0.2).count(2), sac.spot, false);
				}
				sac.left--;
				if (sac.left <= 0) {
					sac.resolved = true;
					if (sac.prop != null) {
						sac.prop.remove(h);
						sac.prop = null;
					}
					if (sac.hitbox >= 0) {
						Strikes.forget(sac.hitbox);
						Entity e = h.level().getEntity(sac.hitbox);
						if (e != null) Fx.discardHelper(h.level(), e);
						sac.hitbox = -1;
					}
					KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.3, 0.2);
					for (LivingEntity e : near(h, sac.ground, sac.radius)) {
						if (KitCore.land(h, e, sac.ground, blow)) queueBite(e);
					}
					KitCore.blast(h, KitCore.up(sac.ground, 0.6), DROP_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(sac.ground, sac.radius + 1.4, 8,
						KitCore.Look.dust(LOCKED, 1.4f)).trail(KitCore.Look.of("minecraft:spore_blossom_air")));
					KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air")
						.spread(sac.radius * 0.5, 0.4, sac.radius * 0.5).count(18), KitCore.up(sac.ground, 0.6), true);
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(sac.ground, 0.5), 2.8f, 0.8f);
					sac.voices.play(sac.spot, HATCH);
					if (spiders > 0) {
						List<Vec3> spots = new ArrayList<>();
						for (int k = 0; k < spiders; k++) {
							double a = k / (double) spiders * KitCore.TAU + h.rng().unit() * 0.6;
							spots.add(new Vec3(sac.ground.x + 1.3 * Math.cos(a), sac.ground.y,
								sac.ground.z + 1.3 * Math.sin(a)));
						}
						summonTimed(h, "minecraft:cave_spider", spots, spiderTicks, LOCKED);
					}
				}
				sac.voices.tick(h.level());
			}
			boolean all = true;
			for (Sac s : sacs) if (!s.resolved) all = false;
			if (all) {
				tail--;
				if (tail <= 0) return true;
			}
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Sac s : sacs) {
				if (s.prop != null) {
					s.prop.remove(h);
					s.prop = null;
				}
				if (s.hitbox >= 0) {
					Strikes.forget(s.hitbox);
					Entity e = h.level().getEntity(s.hitbox);
					if (e != null) Fx.discardHelper(h.level(), e);
					s.hitbox = -1;
				}
			}
		}
	}

	// ---- Toxic Veil ----
	final class ToxicVeil implements KitAttack {
		static final int BITE_EVERY = 22;
		Vec3 at;
		double radius;
		KitCore.Mark mark;
		float damage;
		boolean burst;
		int linger;
		int biteIn;
		final KitCore.Voices voices = new KitCore.Voices();
		int tick;

		KitAttack start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			if (!enraged) return null;
			Values v = h.values();
			double range = v.ranged("toxic_veil.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			at = ground(h, target);
			radius = v.ranged("toxic_veil.radius", 5.25, 1.5, 10.0);
			int wind = KitCore.windup(rng, 21, 6, 0.2) + LOCK;
			voices.play(at, VEIL_SPIT);
			mark = new KitCore.Mark(at, radius, wind, 0);
			damage = (float) v.ranged("toxic_veil.damage", 9.0, 0.0, 1000.0);
			linger = (int) Math.round(v.ranged("toxic_veil.seconds", 2.8, 0.5, 12.0) * 20.0);
			return this;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!burst) {
				PALETTE.draw(h, mark.points(), mark.left);
				mark.left--;
				if (mark.left <= 0) {
					burst = true;
					biteIn = 18;
					KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.4, 0.2);
					for (LivingEntity e : near(h, at, radius)) {
						if (KitCore.land(h, e, at, blow)) queueBite(e);
					}
					KitCore.blast(h, KitCore.up(at, 0.8), VEIL_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(at, radius + 1.6, 9,
						KitCore.Look.dust(LOCKED, 1.4f)).trail(KitCore.Look.of("minecraft:spore_blossom_air")));
					KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air")
						.spread(radius * 0.5, 0.6, radius * 0.5).speed(0.1).count(22), KitCore.up(at, 0.8), true);
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(at, 0.6), 3.0f, 0.8f);
					voices.play(KitCore.up(at, 0.6), VEIL_BURST);
				}
			} else if (linger > 0) {
				if (biteIn <= 0) {
					biteIn = BITE_EVERY;
					for (LivingEntity e : near(h, at, radius)) queueBite(e);
					KitCore.sound(h.level(), "minecraft:entity.spider.hiss", KitCore.up(at, 0.5), 2.0f, 1.25f);
				}
				biteIn--;
				if (tick % 3 == 0) {
					List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.16), radius, 26, tick * 0.1);
					KitCore.draw(h, KitCore.Look.dust(AIM, 1.3f), pts, false);
					List<Vec3> swirl = KitCore.ring(KitCore.up(at, 0.35), radius * 0.55, 14, -tick * 0.16);
					KitCore.draw(h, KitCore.Look.of("minecraft:spore_blossom_air"), swirl, false);
				}
				if (tick % 24 == 0) {
					KitCore.stage(h, new KitCore.Vortex(KitCore.up(at, 0.15), radius * 0.8, 1.6, 20, 4, true,
						KitCore.Look.of("minecraft:spore_blossom_air")));
				}
				linger--;
			}
			voices.tick(h.level());
			return burst && linger <= 0;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.caveSpiderPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.caveSpiderRite();
	}
}
