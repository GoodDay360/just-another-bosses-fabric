package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Rootkeeper (rust/src/bosses/sniffer): Buried Things, five earth/root moves, presence. */
public final class SnifferKit implements Kit {
	static final double REACH = 42.0;
	static final int AIM_RGB = 0xC9A24A;
	static final int LOCKED_RGB = 0x9BE04A;
	static final int LOCK = 8;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.9f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast DIG_BLAST = new KitCore.Blast(4.2f, "minecraft:explosion_emitter",
		"minecraft:block.rooted_dirt.break", new Object[] {"minecraft:mycelium", 5}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast POD_RELIC_BLAST = new KitCore.Blast(3.4f, "minecraft:explosion",
		"minecraft:block.mangrove_roots.break", new Object[] {"minecraft:mycelium", 4}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast ROOT_BLAST = new KitCore.Blast(3.3f, "minecraft:explosion",
		"minecraft:block.mangrove_roots.break", new Object[] {"minecraft:mycelium", 4}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast POD_BLAST = new KitCore.Blast(3.4f, "minecraft:explosion",
		"minecraft:block.mangrove_roots.break", new Object[] {"minecraft:spore_blossom_air", 4}, new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast STOMP_BLAST = new KitCore.Blast(5.0f, "minecraft:explosion",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:mycelium", 5}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.5f, "minecraft:explosion_emitter",
		"minecraft:block.rooted_dirt.break", new Object[] {"minecraft:mycelium", 5}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.5f, "minecraft:explosion",
		"minecraft:block.rooted_dirt.break", new Object[] {"minecraft:mycelium", 5}, new Object[] {"minecraft:large_smoke", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.sniffer.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.rooted_dirt.break", 0.55f, 3.5f),
		KitCore.roll(4, "block.mangrove_roots.break", 0.6f, 3.0f, 5, 3, 0.07f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.sniffer.hurt", 0.55f, 5.0f),
		KitCore.hit(0, "entity.sniffer.ambient", 0.45f, 4.5f),
		KitCore.roll(0, "block.rooted_dirt.place", 0.55f, 3.5f, 6, 3, 0.07f),
		KitCore.hit(20, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(24, "entity.generic.explode", 0.65f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.sniffer.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.rooted_dirt.break", 0.55f, 4.5f),
		KitCore.roll(2, "block.mangrove_roots.break", 0.6f, 3.5f, 5, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));
	static final KitCore.Note[] ERUPTION_CALL = KitCore.score(
		KitCore.hit(0, "entity.sniffer.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "block.rooted_dirt.place", 0.6f, 3.5f),
		KitCore.roll(3, "block.mangrove_roots.place", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 3.5f));
	static final KitCore.Note[] ERUPTION_BURST = KitCore.score(
		KitCore.hit(0, "block.mangrove_roots.break", 0.55f, 4.5f),
		KitCore.hit(0, "block.rooted_dirt.break", 0.55f, 4.0f),
		KitCore.roll(1, "block.roots.break", 0.6f, 3.5f, 4, 2, 0.08f));
	static final KitCore.Note[] STOMP_CALL = KitCore.score(
		KitCore.hit(0, "entity.sniffer.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "entity.ravager.step", 0.55f, 4.0f),
		KitCore.roll(3, "block.rooted_dirt.step", 0.6f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.0", 0.55f, 3.5f));
	static final KitCore.Note[] STOMP_HIT = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.5f, 5.0f),
		KitCore.hit(0, "entity.ravager.step", 0.5f, 4.5f),
		KitCore.roll(1, "block.rooted_dirt.break", 0.55f, 4.0f, 4, 2, 0.08f));
	static final KitCore.Note[] DIG_CALL = KitCore.score(
		KitCore.hit(0, "entity.sniffer.digging", 0.6f, 4.0f),
		KitCore.hit(0, "block.rooted_dirt.place", 0.6f, 3.5f),
		KitCore.roll(3, "block.gravel.break", 0.6f, 3.0f, 5, 2, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] DIG_HIT = KitCore.score(
		KitCore.hit(0, "block.rooted_dirt.break", 0.5f, 5.0f),
		KitCore.roll(0, "block.mud.break", 0.55f, 4.0f, 5, 2, 0.08f),
		KitCore.hit(1, "entity.sniffer.sniffing", 0.6f, 4.0f));
	static final KitCore.Note[] POD_SCORE = KitCore.score(
		KitCore.hit(0, "block.mangrove_roots.break", 0.55f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.7f, 4.0f),
		KitCore.roll(1, "block.roots.break", 0.6f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] RELIC_SCORE = KitCore.score(
		KitCore.hit(0, "entity.experience_orb.pickup", 0.7f, 3.5f),
		KitCore.roll(1, "block.amethyst_block.chime", 0.8f, 3.0f, 3, 2, 0.1f));
	static final KitCore.Note[] PODS_CALL = KitCore.score(
		KitCore.hit(0, "entity.sniffer.happy", 0.6f, 4.0f),
		KitCore.hit(0, "block.mangrove_roots.place", 0.55f, 3.5f),
		KitCore.roll(3, "block.pitcher_crop.place", 0.7f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.5", 0.55f, 3.5f));
	static final KitCore.Note[] PODS_POP = KitCore.score(
		KitCore.hit(0, "block.mangrove_roots.break", 0.6f, 4.0f),
		KitCore.hit(0, "entity.sniffer.happy", 0.8f, 3.5f),
		KitCore.roll(1, "block.roots.break", 0.65f, 3.5f, 3, 2, 0.08f));
	static final KitCore.Note[] WAVE_CALL = KitCore.score(
		KitCore.hit(0, "entity.sniffer.ambient", 0.5f, 5.0f),
		KitCore.hit(0, "block.rooted_dirt.place", 0.6f, 4.0f),
		KitCore.roll(0, "block.mangrove_roots.place", 0.65f, 3.5f, 5, 3, 0.06f),
		KitCore.hit(12, "entity.warden.sonic_boom", 0.5f, 2.5f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private boolean hot;
	private double spin;
	private int tick;
	private KitCore.Playing turnSound, introSound;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 50;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(48, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(KitCore.ring(g, inner, (int) (n * grow) + 4, left * 0.12));
		return pts;
	}

	private void ensure(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 spot = new Vec3(eyes.x + width * 0.5 * Math.cos(a), eyes.y - height * 0.25,
				eyes.z + width * 0.5 * Math.sin(a));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:pitcher_pod", spot, 0f, 0f,
				KitCore.Pose.sized(1.6f), KitCore.Style.glowing(AIM_RGB).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void place(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		double radius = width * 0.62, lift = height * 0.15;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.1 + i * 1.6) * 0.1;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		introSound = new KitCore.Playing(ARRIVE);
		ensure(h);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 8.0, 12, KitCore.Look.of("minecraft:mycelium").count(2))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 9.0, 0.9, 8, 10,
			KitCore.Look.of("minecraft:spore_blossom_air").spread(0.3, 0.4, 0.3).count(3)));
		KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(g, 0.5), 6, 0.55, 0.32f, h.rng());
		KitCore.blast(h, KitCore.up(g, 0.6), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		tick++;
		ensure(h);
		spin += enraged ? 0.2 : 0.1;
		if (tick % 2 == 0) place(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(0.5, 0.6, 0.5).speed(0.02).count(2),
				eyes, false);
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.1f).spread(0.8, 0.08, 0.8).count(3),
				KitCore.up(at, 0.15), false);
			if (enraged) {
				KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.3f).spread(0.5, 0.7, 0.5).count(3), eyes, false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(g, 0.2), 8.0, 4.0, 30, 6, true,
				KitCore.Look.of("minecraft:mycelium").count(2)));
		}
		if (t < 34 && t % 3 == 0) {
			double k = t / 34.0;
			List<Vec3> pts = KitCore.ring(KitCore.up(g, 0.15), 7.5 * (1.0 - k) + 0.7, 24, t * 0.2);
			KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.5f), pts, true);
		}
		if (t == 34) {
			List<Vec3> ring = KitCore.ring(KitCore.up(g, 0.0), 3.0, 8, 0.0);
			KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 2.0f, 0.7f, 2, 18, 9, h.rng());
			KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(g, 0.5), 8, 0.6, 0.34f, h.rng());
			KitCore.stage(h, new KitCore.Shockwave(g, 8.5, 10, KitCore.Look.of("minecraft:mycelium").count(2))
				.trail(KitCore.Look.of("minecraft:poof")));
			KitCore.blast(h, KitCore.up(g, 0.6), TURN_BLAST);
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			KitCore.Prop p = pieces.get(i);
			Vec3 from = p.position(h);
			if (from != null) {
				double a = i / (double) n * KitCore.TAU;
				KitCore.Debris.fling(h, "minecraft:rooted_dirt", from,
					new Vec3(Math.cos(a) * 0.1, 0.24, Math.sin(a) * 0.1), g.y, 0.3f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(g, 0.5), 9, 0.65, 0.34f, h.rng());
		KitCore.Debris.burst(h, "minecraft:mangrove_roots", KitCore.up(g, 0.5), 5, 0.6, 0.3f, h.rng());
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 0.8), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 8.0, 12, KitCore.Look.of("minecraft:mycelium").count(2))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 11.0, 0.8, 10, 12,
			KitCore.Look.of("minecraft:spore_blossom_air").spread(0.3, 0.4, 0.3).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 7.0, 7.0, 5, 60,
			KitCore.Look.of("minecraft:mycelium").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.6), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		turnSound = null;
		introSound = null;
		hot = false;
		tick = 0;
		spin = 0;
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
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		boolean enr = enraged || h.enraged();
		KitAttack attack = switch (index) {
			case 0 -> RootEruption.start(this, h, h.rng(), focus, enr);
			case 1 -> AncientStomp.start(this, h, h.rng(), enr);
			case 2 -> BurrowDig.start(this, h, h.rng(), focus);
			case 3 -> SeedPods.start(this, h, h.rng(), focus, enr);
			case 4 -> PrimordialWave.start(this, h, h.rng(), enr);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class RootEruption implements KitAttack {
		final SnifferKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Mk { Vec3 at; int left; }
		final List<Mk> marks = new ArrayList<>();
		double radius;
		float damage;
		int tail = 5;

		private RootEruption(SnifferKit kit) { this.kit = kit; }

		static RootEruption start(SnifferKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("root_eruption.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			RootEruption a = new RootEruption(kit);
			Vec3 centre = ground(h, target);
			a.radius = v.ranged("root_eruption.radius", 3.0, 1.0, 6.0);
			int count = (int) v.ranged(enraged ? "root_eruption.count_low" : "root_eruption.count", enraged ? 4.0 : 3.0, 1.0, 6.0);
			int base = KitCore.windup(rng, 17, 5, 0.15) + LOCK;
			a.voices.play(h.entity().getEyePosition(), ERUPTION_CALL);
			double spin = rng.unit() * KitCore.TAU;
			for (int i = 0; i < count; i++) {
				double ang = spin + i * 2.399963;
				double r = i == 0 ? 0.0 : a.radius * (1.2 + 0.45 * (i - 1));
				Vec3 at = ground(h, new Vec3(centre.x + r * Math.cos(ang), centre.y, centre.z + r * Math.sin(ang)));
				Mk m = new Mk();
				m.at = at;
				m.left = base + i * 7;
				a.marks.add(m);
			}
			a.damage = (float) v.ranged("root_eruption.damage", 12.5, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			List<Mk> landed = new ArrayList<>();
			for (Mk m : marks) {
				PALETTE.draw(h, circlePoints(m.at, radius, Math.max(1, m.left), Math.max(1, m.left)), m.left);
				if (m.left <= 1) landed.add(m);
				else m.left--;
			}
			for (Mk m : landed) {
				marks.remove(m);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.9, 0.45);
				Vec3 source = ground(h, h.entity().position());
				for (LivingEntity e : KitCore.within(h, m.at, radius, 3.0)) KitCore.land(h, e, source, blow);
				List<Vec3> ring = KitCore.ring(KitCore.up(m.at, 0.0), radius * 0.6, 5, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 1.8f, 0.6f, 2, 14, 9, rng);
				KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(m.at, 0.4), 5, 0.55, 0.3f, rng);
				KitCore.stage(h, new KitCore.Shockwave(m.at, radius + 1.2, 7, KitCore.Look.of("minecraft:mycelium").count(2))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.blast(h, KitCore.up(m.at, 0.6), ROOT_BLAST);
				KitCore.sound(h.level(), "block.mangrove_roots.break", KitCore.up(m.at, 0.4), 2.8f, 0.75f);
				voices.play(KitCore.up(m.at, 0.4), ERUPTION_BURST);
			}
			voices.tick(h.level());
			if (marks.isEmpty()) {
				tail--;
				return tail <= 0;
			}
			return false;
		}
	}

	static final class AncientStomp implements KitAttack {
		final SnifferKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius;
		float damage;
		int left, total, tail, tick;
		boolean locked, done;

		private AncientStomp(SnifferKit kit) { this.kit = kit; }

		static AncientStomp start(SnifferKit kit, KitHost h, Rng rng, boolean enraged) {
			Values v = h.values();
			AncientStomp a = new AncientStomp(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 20, 6, 0.2) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("ancient_stomp.radius", 6.8, 2.5, 10.0) + (enraged ? 0.7 : 0.0);
			a.damage = (float) v.ranged("ancient_stomp.damage", 13.5, 0.0, 1000.0);
			a.tail = 10;
			a.voices.play(KitCore.up(a.center, 0.8), STOMP_CALL);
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
			PALETTE.draw(h, circlePoints(center, radius, Math.max(1, left), Math.max(1, total)), left);
			if (left % 3 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:dust_plume").spread(radius * 0.4, 0.1, radius * 0.4).count(3),
					KitCore.up(center, 0.15), false);
			}
			if (left == LOCK && !locked) {
				locked = true;
				KitCore.sound(h.level(), "entity.ravager.roar", KitCore.up(center, 1.2), 2.8f, 0.65f);
			}
			left--;
			if (left <= 0) {
				done = true;
				tail = 10;
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.8, 0.7);
				KitCore.disc(h, center, radius, 3.0, blow, 0.65f);
				KitCore.blast(h, KitCore.up(center, 0.6), STOMP_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.5, 10, KitCore.Look.of("minecraft:mycelium").count(2))
					.trail(KitCore.Look.of("minecraft:poof")));
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.0), radius * 0.55, 8, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 1.6f, 0.6f, 2, 14, 9, h.rng());
				KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(center, 0.4), 8, 0.6, 0.34f, h.rng());
				KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(center, 0.4), 3.4f, 0.6f);
				KitCore.sound(h.level(), "block.rooted_dirt.break", KitCore.up(center, 0.4), 3.0f, 0.65f);
				voices.play(KitCore.up(center, 0.4), STOMP_HIT);
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class BurrowDig implements KitAttack {
		final SnifferKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Pod { Vec3 at; double radius; int left, total; KitCore.Prop prop; }
		static final class Relic { int id; Vec3 at; int left; }
		LivingEntity focus;
		Vec3 center;
		double range, radius, podRadius;
		float damage, podDamage;
		int podTicks, wind, jitter, left, total, after, tick;
		boolean dug, locked;
		final List<Pod> pods = new ArrayList<>();
		final List<Relic> relics = new ArrayList<>();

		private BurrowDig(SnifferKit kit) { this.kit = kit; }

		static BurrowDig start(SnifferKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			BurrowDig a = new BurrowDig(kit);
			a.focus = focus;
			a.range = v.ranged("burrow_dig.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.center = ground(h, target);
			a.radius = v.ranged("burrow_dig.radius", 4.2, 1.5, 8.0);
			a.damage = (float) v.ranged("burrow_dig.damage", 13.0, 0.0, 1000.0);
			a.podDamage = (float) v.ranged("burrow_dig.pod_damage", 9.5, 0.0, 1000.0);
			a.podRadius = v.ranged("burrow_dig.pod_radius", 3.0, 1.2, 6.0);
			a.podTicks = Math.max(8, (int) Math.round(v.ranged("burrow_dig.pod_seconds", 1.3, 0.4, 4.0) * 20.0));
			a.wind = (int) v.ranged("burrow_dig.wind_up_ticks", 20.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("burrow_dig.wind_up_jitter", 5.0, 0.0, 100.0);
			a.left = KitCore.windup(rng, a.wind, a.jitter, 0.15) + LOCK;
			a.total = a.left;
			a.voices.play(h.entity().getEyePosition(), DIG_CALL);
			return a;
		}

		private int spawnRelic(KitHost h, Vec3 spot, Rng rng) {
			CompoundTag item = new CompoundTag();
			item.putString("id", "minecraft:torchflower_seeds");
			item.putInt("count", 1);
			CompoundTag nbt = new CompoundTag();
			nbt.put("Item", item);
			nbt.putShort("PickupDelay", (short) 0);
			nbt.putShort("Age", (short) 0);
			nbt.putInt("GlowColorOverride", 0xffd76a);
			Entity e = Fx.summonHelper(h.level(), "minecraft:item", KitCore.up(spot, 0.4), nbt);
			if (e == null) return -1;
			e.setDeltaMovement(new Vec3(rng.range(-0.1, 0.1), 0.26, rng.range(-0.1, 0.1)));
			return e.getId();
		}

		private void dig(KitHost h, Rng rng) {
			dug = true;
			Vec3 source = ground(h, h.entity().position());
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.9, 0.4);
			for (LivingEntity e : KitCore.within(h, center, radius, 3.0)) KitCore.land(h, e, source, blow);
			Vec3 up = KitCore.up(center, 0.6);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", LOCKED_RGB), up, true);
			KitCore.blast(h, KitCore.up(center, 0.4), DIG_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), radius + 1.6, 10,
				KitCore.Look.of("minecraft:mycelium").count(2)).trail(KitCore.Look.of("minecraft:poof")));
			KitCore.puff(h, KitCore.Look.block("minecraft:rooted_dirt").spread(radius * 0.5, 0.25, radius * 0.5)
				.speed(0.2).count(20), KitCore.up(center, 0.4), true);
			List<Vec3> ring = new ArrayList<>();
			for (int k = 0; k < 10; k++) {
				double ang = k / 10.0 * KitCore.TAU;
				ring.add(KitCore.ahead(center, new double[] {Math.cos(ang), Math.sin(ang)}, radius * 0.66));
			}
			KitCore.Spikes.erupt(h, "minecraft:rooted_dirt", ring, 2.0f, 0.65f, 2, 16, 9, rng);
			KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(center, 0.4), 8, 0.6, 0.3f, rng);
			KitCore.sound(h.level(), "block.rooted_dirt.break", KitCore.up(center, 0.4), 3.4f, 0.6f);
			voices.play(KitCore.up(center, 0.4), DIG_HIT);
			int n = 3;
			double baseA = rng.unit() * KitCore.TAU;
			int hazard = (int) (rng.unit() * n) % n;
			double ringR = radius + 1.5;
			for (int i = 0; i < n; i++) {
				double ang = baseA + i / (double) n * KitCore.TAU;
				Vec3 flat = new Vec3(center.x + ringR * Math.cos(ang), center.y, center.z + ringR * Math.sin(ang));
				Vec3 spot = ground(h, flat);
				if (i == hazard) {
					KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:pitcher_pod", KitCore.up(spot, 0.6), 0f, 0f,
						KitCore.Pose.sized(2.2f), KitCore.Style.glowing(LOCKED_RGB).glide(2));
					KitCore.puff(h, KitCore.Look.block("minecraft:rooted_dirt").spread(0.4, 0.3, 0.4).count(10),
						KitCore.up(spot, 0.5), true);
					KitCore.sound(h.level(), "entity.sniffer.sniffing", KitCore.up(spot, 0.5), 2.4f, 0.8f);
					Pod pod = new Pod();
					pod.at = spot;
					pod.radius = podRadius;
					pod.left = podTicks;
					pod.total = podTicks;
					pod.prop = prop;
					pods.add(pod);
				} else {
					int id = spawnRelic(h, spot, rng);
					if (id >= 0) {
						KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.5f).spread(0.3, 0.3, 0.3).count(10),
							KitCore.up(spot, 0.5), true);
						Relic r = new Relic();
						r.id = id;
						r.at = spot;
						r.left = 300;
						relics.add(r);
					}
				}
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (!dug) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) center = ground(h, target);
				}
				PALETTE.draw(h, circlePoints(center, radius, Math.max(1, left), Math.max(1, total)), left);
				if (tick % 4 == 0) {
					Vec3 me = ground(h, h.entity().position());
					KitCore.puff(h, KitCore.Look.block("minecraft:rooted_dirt").spread(1.2, 0.2, 1.2).speed(0.08).count(4),
						KitCore.up(me, 0.3), false);
				}
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.sniffer.digging", KitCore.up(center, 0.8), 3.0f, 0.9f);
				}
				left--;
				if (left <= 0) dig(h, rng);
			} else {
				for (Pod pod : new ArrayList<>(pods)) {
					PALETTE.draw(h, circlePoints(pod.at, pod.radius, Math.max(1, pod.left), pod.total), pod.left);
					if (pod.prop != null && tick % 4 == 0) {
						KitCore.puff(h, KitCore.Look.block("minecraft:mangrove_roots").spread(0.2, 0.2, 0.2).count(3),
							KitCore.up(pod.at, 0.7), false);
						KitCore.sound(h.level(), "block.roots.break", KitCore.up(pod.at, 0.5), 1.4f, 0.8f);
					}
					pod.left--;
					if (pod.left <= 0) {
						if (pod.prop != null) {
							pod.prop.remove(h);
							pod.prop = null;
						}
						KitCore.Blow blow = new KitCore.Blow(podDamage, true).push(0.7, 0.3);
						for (LivingEntity e : KitCore.within(h, pod.at, pod.radius, 3.0)) {
							KitCore.land(h, e, pod.at, blow);
						}
						KitCore.blast(h, KitCore.up(pod.at, 0.6), POD_RELIC_BLAST);
						KitCore.stage(h, new KitCore.Shockwave(pod.at, pod.radius + 1.4, 8, KitCore.Look.of("minecraft:mycelium").count(2))
							.trail(KitCore.Look.of("minecraft:poof")));
						List<Vec3> ring = KitCore.ring(KitCore.up(pod.at, 0.0), pod.radius * 0.5, 6, 0.0);
						KitCore.Spikes.erupt(h, "minecraft:mangrove_roots", ring, 1.9f, 0.6f, 2, 14, 9, rng);
						KitCore.Debris.burst(h, "minecraft:rooted_dirt", KitCore.up(pod.at, 0.4), 5, 0.55, 0.3f, rng);
						KitCore.sound(h.level(), "block.mangrove_roots.break", KitCore.up(pod.at, 0.4), 3.0f, 0.75f);
						voices.play(KitCore.up(pod.at, 0.4), POD_SCORE);
						pods.remove(pod);
					}
				}
				for (Relic r : new ArrayList<>(relics)) {
					Entity e = h.level().getEntity(r.id);
					if (e == null) {
						LivingEntity winner = null;
						double best = Double.MAX_VALUE;
						for (LivingEntity le : KitCore.within(h, r.at, 4.0, 3.0)) {
							double d = KitCore.flatDist(le.position(), r.at);
							if (d < best) {
								best = d;
								winner = le;
							}
						}
						if (winner != null) {
							KitCore.applyEffect(winner, "minecraft:absorption", 200, 1);
							KitCore.applyEffect(winner, "minecraft:speed", 120, 0);
							Vec3 up = KitCore.up(r.at, 0.9);
							KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.6f).spread(0.4, 0.6, 0.4).count(14), up, true);
							KitCore.sound(h.level(), "entity.experience_orb.pickup", up, 2.2f, 1.2f);
							voices.play(up, RELIC_SCORE);
						}
						relics.remove(r);
					} else if (r.left <= 1) {
						Fx.discardHelper(h.level(), e);
						relics.remove(r);
					} else {
						r.left--;
					}
				}
				if (pods.isEmpty()) {
					if (relics.isEmpty()) {
						voices.tick(h.level());
						return true;
					}
					if (after <= 0) after = 30;
					after--;
					if (after <= 1) {
						for (Relic r : new ArrayList<>(relics)) {
							Entity e = h.level().getEntity(r.id);
							if (e != null) Fx.discardHelper(h.level(), e);
						}
						relics.clear();
						voices.tick(h.level());
						return true;
					}
				}
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Pod pod : pods) {
				if (pod.prop != null) pod.prop.remove(h);
			}
			pods.clear();
			for (Relic r : relics) {
				Entity e = h.level().getEntity(r.id);
				if (e != null) Fx.discardHelper(h.level(), e);
			}
			relics.clear();
		}
	}

	static final class SeedPods implements KitAttack {
		final SnifferKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Mk { Vec3 at; int left; }
		final List<Mk> marks = new ArrayList<>();
		double radius;
		float damage;
		int tail = 5;

		private SeedPods(SnifferKit kit) { this.kit = kit; }

		static SeedPods start(SnifferKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("seed_pods.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			SeedPods a = new SeedPods(kit);
			Vec3 centre = ground(h, target);
			a.radius = v.ranged("seed_pods.radius", 3.25, 1.2, 6.0);
			int count = (int) v.ranged(enraged ? "seed_pods.count_low" : "seed_pods.count", enraged ? 6.0 : 4.0, 1.0, 10.0);
			int base = KitCore.windup(rng, 19, 5, 0.15) + LOCK;
			a.voices.play(h.entity().getEyePosition(), PODS_CALL);
			double spin = rng.unit() * KitCore.TAU;
			for (int i = 0; i < count; i++) {
				double ang = spin + i * 2.399963;
				double r = i == 0 ? 0.0 : a.radius * 1.35 * Math.sqrt(i);
				Vec3 at = ground(h, new Vec3(centre.x + r * Math.cos(ang), centre.y, centre.z + r * Math.sin(ang)));
				Mk m = new Mk();
				m.at = at;
				m.left = base + i * 6;
				a.marks.add(m);
			}
			a.damage = (float) v.ranged("seed_pods.damage", 9.5, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			List<Mk> landed = new ArrayList<>();
			for (Mk m : marks) {
				PALETTE.draw(h, circlePoints(m.at, radius, Math.max(1, m.left), Math.max(1, m.left)), m.left);
				if (m.left <= 1) landed.add(m);
				else m.left--;
			}
			for (Mk m : landed) {
				marks.remove(m);
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.4, 0.25);
				for (LivingEntity e : KitCore.within(h, m.at, radius, 3.0)) KitCore.land(h, e, m.at, blow);
				KitCore.blast(h, KitCore.up(m.at, 0.6), POD_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(m.at, radius + 1.2, 7, KitCore.Look.of("minecraft:spore_blossom_air").count(2))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.puff(h, KitCore.Look.of("minecraft:spore_blossom_air").spread(radius * 0.5, 0.5, radius * 0.5)
					.speed(0.1).count(14), KitCore.up(m.at, 0.6), true);
				KitCore.puff(h, KitCore.Look.block("minecraft:rooted_dirt").spread(0.5, 0.2, 0.5).speed(0.2).count(8),
					KitCore.up(m.at, 0.4), true);
				KitCore.sound(h.level(), "block.mangrove_roots.break", KitCore.up(m.at, 0.4), 2.8f, 0.8f);
				voices.play(KitCore.up(m.at, 0.4), PODS_POP);
			}
			voices.tick(h.level());
			if (marks.isEmpty()) {
				tail--;
				return tail <= 0;
			}
			return false;
		}
	}

	static final class PrimordialWave implements KitAttack {
		final SnifferKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius;
		float damage;
		int left, total, waveT, phase, tail = 6;
		boolean locked;
		final List<Integer> struck = new ArrayList<>();

		private PrimordialWave(SnifferKit kit) { this.kit = kit; }

		static PrimordialWave start(SnifferKit kit, KitHost h, Rng rng, boolean enraged) {
			if (!enraged) return null;
			Values v = h.values();
			PrimordialWave a = new PrimordialWave(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 19, 5, 0.15) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("primordial_wave.radius", 10.0, 3.0, 12.0);
			a.damage = (float) v.ranged("primordial_wave.damage", 9.5, 0.0, 1000.0);
			a.voices.play(KitCore.up(a.center, 0.8), WAVE_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (phase == 0) {
				center = ground(h, h.entity().position());
				PALETTE.draw(h, circlePoints(center, radius, Math.max(1, left), Math.max(1, total)), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.sniffer.ambient", KitCore.up(center, 1.0), 3.2f, 0.7f);
				}
				left--;
				if (left <= 0) {
					phase = 1;
					waveT = 0;
				}
			} else if (phase == 1) {
				double k = (waveT + 1.0) / 15.0;
				double r = 1.0 + (radius - 1.0) * KitCore.easeOut(k);
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.14), r, 34, 0.0);
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.7f), ring, true);
				List<Vec3> back = KitCore.ring(KitCore.up(center, 0.2), Math.max(0.3, r - 1.1), 22, 0.0);
				KitCore.draw(h, KitCore.Look.of("minecraft:mycelium"), back, true);
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.8, 0.4);
				for (LivingEntity e : KitCore.within(h, center, r, 3.0)) {
					if (struck.contains(e.getId())) continue;
					Vec3 at = e.position();
					double d = KitCore.flatDist(at, center);
					if (d <= r && d >= r - 1.0) {
						struck.add(e.getId());
						boolean blocked = false;
						Vec3 from = KitCore.up(center, 0.6);
						Vec3 to = KitCore.up(at, 0.6);
						double dist = KitCore.flatDist(from, to);
						int steps = Math.max(1, (int) Math.ceil(dist / 0.4));
						for (int i = 1; i < steps; i++) {
							double p = i / (double) steps;
							Vec3 q = from.add(to.subtract(from).scale(p));
							AABB box = new AABB(q.x - 0.12, q.y - 0.5, q.z - 0.12, q.x + 0.12, q.y + 0.5, q.z + 0.12);
							if (BossUtil.hasCollisions(h.level(), box)) {
								blocked = true;
								break;
							}
						}
						if (!blocked) KitCore.land(h, e, center, blow);
					}
				}
				if (waveT % 3 == 0) {
					KitCore.sound(h.level(), "block.rooted_dirt.step", KitCore.up(center, 0.4), 2.0f, 0.7f);
				}
				waveT++;
				if (waveT > 15) {
					KitCore.stage(h, new KitCore.Shockwave(center, radius + 1.0, 8, KitCore.Look.of("minecraft:mycelium").count(2)));
					phase = 2;
					tail = 6;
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

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.snifferPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.snifferRite();
	}
}
