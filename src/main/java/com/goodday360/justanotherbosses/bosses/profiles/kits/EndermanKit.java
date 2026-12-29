package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Rift Seer (rust/src/bosses/enderman): Staring Tether and four rift moves. */
public final class EndermanKit implements Kit {
	static final int VIOLET = 0x9D4DFF;
	static final int FLARE = 0xFFE6FF;
	static final int LOCK = 7;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(VIOLET, 1.5f),
		KitCore.Look.dust(FLARE, 1.8f), LOCK);
	static final KitCore.Blast RIFT_BLAST = new KitCore.Blast(2.6f, "minecraft:explosion",
		"minecraft:entity.enderman.scream", new Object[] {"minecraft:reverse_portal", 3},
		new Object[] {"minecraft:portal", 2}, new Object[] {"minecraft:large_smoke", 1});
	static final KitCore.Blast SLASH_BLAST = new KitCore.Blast(2.2f, "minecraft:sweep_attack",
		"minecraft:entity.player.attack.sweep", new Object[] {"minecraft:crit", 3},
		new Object[] {"minecraft:enchanted_hit", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.enderman.scream", 0.85f, 4.5f),
		KitCore.hit(0, "entity.enderman.teleport", 0.75f, 3.5f),
		KitCore.roll(4, "block.portal.ambient", 0.55f, 3.0f, 4, 6, 0.06f),
		KitCore.hit(26, "block.respawn_anchor.charge", 0.6f, 3.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.enderman.death", 0.7f, 4.5f),
		KitCore.hit(0, "entity.enderman.teleport", 0.6f, 4.0f),
		KitCore.roll(4, "entity.enderman.ambient", 0.55f, 3.0f, 3, 6, -0.06f),
		KitCore.hit(24, "block.respawn_anchor.deplete", 0.6f, 3.5f));

	static final KitCore.Note[] TETHER_OPEN = KitCore.score(
		KitCore.hit(0, "entity.enderman.stare", 0.7f, 4.5f),
		KitCore.hit(0, "entity.enderman.ambient", 0.8f, 3.0f),
		KitCore.roll(8, "block.respawn_anchor.charge", 0.6f, 2.5f, 3, 8, 0.08f));
	static final KitCore.Note[] TETHER_SNAP = KitCore.score(
		KitCore.hit(0, "entity.enderman.scream", 0.6f, 4.5f),
		KitCore.hit(0, "block.respawn_anchor.deplete", 0.6f, 3.5f),
		KitCore.hit(2, "entity.enderman.death", 0.85f, 2.5f));
	static final KitCore.Note[] TETHER_BROKEN = KitCore.score(
		KitCore.hit(0, "entity.enderman.scream", 0.9f, 3.5f),
		KitCore.hit(0, "block.beacon.deactivate", 0.7f, 3.0f),
		KitCore.hit(4, "entity.enderman.ambient", 0.6f, 2.5f));

	static final KitCore.Note[] BLINK_OPEN = KitCore.score(
		KitCore.hit(0, "entity.enderman.teleport", 0.75f, 3.5f),
		KitCore.hit(0, "entity.enderman.scream", 0.65f, 3.0f),
		KitCore.hit(2, "entity.player.attack.sweep", 1.3f, 2.0f));
	static final KitCore.Note[] BLINK_STRIKE = KitCore.score(
		KitCore.hit(0, "entity.enderman.teleport", 0.55f, 4.0f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.85f, 3.5f),
		KitCore.hit(1, "entity.enderman.scream", 1.15f, 2.5f));

	static final KitCore.Note[] PILLAR_OPEN = KitCore.score(
		KitCore.hit(0, "entity.enderman.stare", 0.55f, 4.5f),
		KitCore.hit(0, "block.stone.break", 0.55f, 3.5f),
		KitCore.roll(4, "block.basalt.break", 0.6f, 2.5f, 3, 6, 0.05f));
	static final KitCore.Note[] PILLAR_ERUPT = KitCore.score(
		KitCore.hit(0, "block.anvil.land", 0.55f, 4.0f),
		KitCore.hit(0, "block.stone.break", 0.5f, 4.0f),
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 3.0f),
		KitCore.hit(2, "entity.enderman.scream", 0.9f, 2.5f));

	static final KitCore.Note[] STEP_OPEN = KitCore.score(
		KitCore.hit(0, "block.portal.trigger", 0.7f, 3.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.8f, 3.0f),
		KitCore.roll(4, "block.portal.ambient", 0.6f, 2.0f, 3, 6, 0.05f));
	static final KitCore.Note[] STEP_STEP = KitCore.score(
		KitCore.hit(0, "entity.enderman.teleport", 0.6f, 4.0f),
		KitCore.hit(0, "block.portal.travel", 0.65f, 3.5f),
		KitCore.hit(2, "entity.enderman.ambient", 1.1f, 2.5f));
	static final KitCore.Note[] STEP_BURST = KitCore.score(
		KitCore.hit(0, "block.portal.travel", 0.65f, 4.0f),
		KitCore.hit(0, "entity.enderman.scream", 0.7f, 3.0f),
		KitCore.hit(1, "entity.generic.explode", 0.85f, 2.5f));

	static final KitCore.Note[] BLOOM_OPEN = KitCore.score(
		KitCore.hit(0, "entity.enderman.ambient", 0.6f, 4.5f),
		KitCore.hit(0, "entity.enderman.stare", 0.8f, 3.0f),
		KitCore.roll(5, "block.portal.ambient", 0.7f, 2.5f, 3, 5, 0.05f));
	static final KitCore.Note[] BLOOM_ERUPT = KitCore.score(
		KitCore.hit(0, "entity.enderman.death", 0.7f, 4.0f),
		KitCore.hit(0, "block.respawn_anchor.deplete", 0.65f, 3.5f),
		KitCore.hit(1, "entity.generic.explode", 0.8f, 2.5f));

	private final List<KitCore.Prop> eyes = new ArrayList<>();
	private boolean hot;
	private double spin;
	private int tick;
	private boolean ownerInit;
	private LivingEntity lastTarget;

	static final class Pillar {
		Vec3 at;
		double width, height;
		KitCore.Prop prop;
		int left;
		boolean raised, sinking;
	}
	private final List<Pillar> pillars = new ArrayList<>();

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public int recoveryTicks(KitHost h, int phase) {
		return 1;
	}

	@Override
	public double rate(int phase, float frac) {
		return phase > 0 || frac <= 0.5f ? 1.35 : 0.95;
	}

	private double baseScale(KitHost h) {
		return KitCore.scaleFor(h, "enderman", "phase_1", 1.21) / 1.21;
	}

	private double k(KitHost h) {
		return baseScale(h);
	}

	static Vec3 groundAt(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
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

	static boolean clearLine(KitHost h, Vec3 from, Vec3 to) {
		Vec3 delta = to.subtract(from);
		double len = delta.length();
		if (len < 0.3) return true;
		int steps = (int) Math.ceil(len / 0.6);
		for (int i = 1; i < steps; i++) {
			Vec3 p = from.add(delta.scale(i / (double) steps));
			double hh = 0.12;
			if (BossUtil.hasCollisions(h.level(), new AABB(p.x - hh, p.y - hh, p.z - hh, p.x + hh, p.y + hh, p.z + hh)))
				return false;
		}
		return true;
	}

	boolean gazeClear(KitHost h, Vec3 from, Vec3 to) {
		return clearLine(h, from, to) && !blocksLine(from, to);
	}

	boolean blocksLine(Vec3 from, Vec3 to) {
		if (pillars.isEmpty()) return false;
		Vec3 delta = to.subtract(from);
		double len = delta.length();
		if (len < 0.2) return false;
		int steps = (int) Math.ceil(len / 0.45);
		for (int i = 1; i < steps; i++) {
			Vec3 p = from.add(delta.scale(i / (double) steps));
			for (Pillar pillar : pillars) {
				double r = pillar.width * 0.5 + 0.45;
				if (KitCore.flatDist(p, pillar.at) <= r && p.y >= pillar.at.y - 0.2
					&& p.y <= pillar.at.y + pillar.height + 0.3) return true;
			}
		}
		return false;
	}

	static boolean inWater(KitHost h, Vec3 at) {
		int x = (int) Math.floor(at.x), y = (int) Math.floor(at.y), z = (int) Math.floor(at.z);
		for (int dy = 0; dy < 3; dy++) {
			BlockPos pos = new BlockPos(x, y + dy, z);
			if (!BossUtil.isLoaded(h.level(), pos)) continue;
			BlockState state = h.level().getBlockState(pos);
			var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
			if (id != null && id.toString().contains("water")) return true;
		}
		return false;
	}

	static List<LivingEntity> hitDisc(KitHost h, Vec3 center, double radius, double height, Vec3 from,
			KitCore.Blow blow, float edge) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			Vec3 at = e.position();
			double d = KitCore.flatDist(at, center);
			float kk = 1.0f - (1.0f - edge) * (float) (d / Math.max(0.01, radius));
			if (KitCore.land(h, e, from, blow.scale(kk))) struck.add(e);
		}
		return struck;
	}

	private void raisePillar(KitHost h, Vec3 at, double width, double height, int ticks) {
		KitCore.Prop prop = KitCore.spawnBlock(h, "minecraft:obsidian", at, 0f, 0f,
			KitCore.Pose.block((float) width, 0.05f, (float) width), KitCore.Style.glowing(0xB46BFF).glide(2));
		if (prop == null) return;
		Pillar p = new Pillar();
		p.at = at;
		p.width = width;
		p.height = height;
		p.prop = prop;
		p.left = Math.max(1, ticks);
		pillars.add(p);
	}

	private void tickPillars(KitHost h) {
		List<Pillar> keep = new ArrayList<>();
		for (Pillar p : pillars) {
			if (!p.raised) {
				p.raised = true;
				p.prop.pose(h, KitCore.Pose.block((float) p.width, (float) p.height, (float) p.width), 3);
			}
			p.left--;
			if (p.left <= 12 && !p.sinking) {
				p.sinking = true;
				p.prop.pose(h, KitCore.Pose.block((float) p.width, 0.02f, (float) p.width), 10);
			}
			if (p.left <= 0) p.prop.remove(h);
			else keep.add(p);
		}
		pillars.clear();
		pillars.addAll(keep);
	}

	private void clearPillars(KitHost h) {
		for (Pillar p : pillars) if (p.prop != null) p.prop.remove(h);
		pillars.clear();
	}

	private void ensureEyes(KitHost h) {
		if (!eyes.isEmpty() || tick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		int glow = hot ? 0xFF3D8B : 0xB46BFF;
		for (int i = 0; i < 2; i++) {
			double a = i * Math.PI + spin;
			Vec3 at = new Vec3(feet.x + 0.8 * size * Math.cos(a), feet.y + 2.65 * size,
				feet.z + 0.8 * size * Math.sin(a));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:ender_eye", at, 0f, 0f,
				KitCore.Pose.sized((float) (0.7 * size)), KitCore.Style.glowing(glow).glide(2));
			if (p != null) eyes.add(p);
		}
	}

	private void placeEyes(KitHost h) {
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		int n = eyes.size();
		for (int i = 0; i < eyes.size(); i++) {
			double a = spin + i / (double) Math.max(1, n) * KitCore.TAU;
			double bob = Math.sin(tick * 0.18 + i) * 0.06 * size;
			Vec3 at = new Vec3(feet.x + 0.8 * size * Math.cos(a), feet.y + 2.65 * size + bob,
				feet.z + 0.8 * size * Math.sin(a));
			eyes.get(i).glide(h, at, KitCore.yawOf(new double[] {Math.cos(a), Math.sin(a)}), 0f, true);
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ownerInit = true;
		ensureEyes(h);
		tick = 1;
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4 * size), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.0 * size, 16, KitCore.Look.dust(VIOLET, 1.7f))
			.trail(KitCore.Look.of("minecraft:reverse_portal")));
		KitCore.stage(h, new KitCore.Column(at, 4.0 * size, 0.6 * size, 12, 18,
			KitCore.Look.of("minecraft:reverse_portal").spread(0.15, 0.3, 0.15)));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7 * size, 0.5, 0.7 * size).count(22),
			KitCore.up(feet, 0.5), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		float frac = h.entity().getMaxHealth() <= 0 ? 1.0f : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		if (h.enraged() != enr) h.setEnraged(enr);
		tickPillars(h);
		if (enr && !hot) {
			hot = true;
			KitCore.Prop.removeAll(h, eyes);
			tick = 0;
		}
		ensureEyes(h);
		tick++;
		spin += hot ? 0.26 : 0.13;
		if (tick % 2 == 0) placeEyes(h);
		double size = KitCore.scaleFor(h, "enderman", "phase_" + (phase + 1), 1.21);
		if (tick % 4 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.dust(hot ? 0xFF3D8B : VIOLET, 1.2f)
				.spread(0.5 * size, 0.3, 0.5 * size).count(1), KitCore.up(feet, 0.3 * size + 1.2), false);
			if (h.rng().unit() < 0.35) {
				KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.35, 0.2, 0.35).count(2),
					KitCore.up(feet, 0.4), false);
			}
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		double size = baseScale(h);
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.Prop.removeAll(h, eyes);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.5 * size), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 8.0 * size, 0.7 * size, 18, 30,
			KitCore.Look.of("minecraft:reverse_portal").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 10.0 * size : 5.0 * size, 18,
			KitCore.Look.dust(VIOLET, 1.8f)).trail(KitCore.Look.of("minecraft:portal")));
		KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(4.0f, "minecraft:explosion",
			"minecraft:entity.enderman.death", new Object[] {"minecraft:reverse_portal", 3},
			new Object[] {"minecraft:portal", 2}, new Object[] {"minecraft:large_smoke", 1}));
		KitCore.Debris.burst(h, "minecraft:obsidian", KitCore.up(feet, 0.6), last ? 6 : 3, 0.5, 0.26f, h.rng());
		clearPillars(h);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, eyes);
		clearPillars(h);
	}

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
		String[] secs = {"staring_tether", "blink_strike", "pillar_take", "rift_step", "rift_bloom"};
		double[] defs = {1.15, 1.0, 0.95, 0.9, 0.85};
		Values v = h.values();
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			weights[i] = Math.max(0.0, v.ranged(secs[pool.get(i)] + ".weight", defs[pool.get(i)], 0.0, 100.0));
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
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : null;
		KitAttack attack = switch (index) {
			case 0 -> StaringTether.start(this, h, h.rng(), focus, enr);
			case 1 -> BlinkStrike.start(this, h, h.rng(), focus, enr);
			case 2 -> PillarTake.start(this, h, h.rng(), focus, enr);
			case 3 -> RiftStep.start(this, h, h.rng(), focus, enr);
			case 4 -> RiftBloom.start(this, h, h.rng(), focus, enr);
			default -> null;
		};
		lastTarget = KitCore.pickTarget(h, h.profile().reach, focus);
		return attack;
	}

	// ---- Staring Tether ----
	static final class StaringTether implements KitAttack {
		final EndermanKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, k;
		float damage, edge;
		int channel, blind;
		int left, total;
		boolean warned;
		int mode; // 0 gaze, 1 broken, 2 settle, 3 done
		int subLeft;

		private StaringTether(EndermanKit kit) {
			this.kit = kit;
		}

		static StaringTether start(EndermanKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			StaringTether a = new StaringTether(kit);
			a.range = v.ranged("staring_tether.range", 44.0, 8.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.radius = v.ranged("staring_tether.radius", 3.8, 1.0, 10.0);
			a.damage = (float) v.ranged("staring_tether.damage", 12.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("staring_tether.edge_share", 0.4, 0.0, 1.0);
			int ch = (int) Math.round(v.ranged("staring_tether.channel_seconds", 2.1, 0.1, 30.0) * 20.0);
			a.channel = enraged ? (int) Math.round(ch * 0.8) : ch;
			a.blind = (int) Math.round(v.ranged("staring_tether.blind_seconds", 5.0, 0.1, 30.0) * 20.0);
			int tot = KitCore.windup(rng, Math.max(a.channel - 8, LOCK + 8), 8, 0.25);
			a.total = Math.max(tot, LOCK + 6);
			a.left = a.total;
			a.focus = focus;
			a.k = kit.k(h);
			a.voices.play(h.entity().getEyePosition(), TETHER_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				Vec3 eyes = h.entity().getEyePosition();
				Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
				Vec3 at = target == null ? null : landing(h, target);
				boolean hold = at != null
					&& kit.gazeClear(h, eyes, KitCore.up(at, 1.6)) && !inWater(h, at);
				if (hold) {
					Vec3 torso = KitCore.up(at, 1.6);
					List<Vec3> line = KitCore.line(eyes, torso, 12);
					KitCore.draw(h, KitCore.Look.fade(VIOLET, 0xD9A6FF, 1.25f), line, true);
					KitCore.puff(h, KitCore.Look.dust(FLARE, 1.5f).spread(0.1, 0.1, 0.1).count(2),
						eyes.add(torso.subtract(eyes).scale(0.5)), true);
					double rad = radius * k;
					PALETTE.draw(h, markPoints(at, rad, left, total), left);
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "minecraft:entity.enderman.stare", torso, 1.8f, 1.3f);
					}
					if (left <= 1) {
						KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.5, 0.4);
						List<LivingEntity> struck = hitDisc(h, at, rad, 4.0 * k, at, blow, edge);
						for (LivingEntity e : struck) KitCore.applyEffect(e, "minecraft:blindness", blind, 0);
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLARE), torso, true);
						KitCore.blast(h, KitCore.up(at, 0.5), RIFT_BLAST);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.8, 9,
							KitCore.Look.dust(VIOLET, 1.8f)).trail(KitCore.Look.of("minecraft:reverse_portal")));
						KitCore.stage(h, new KitCore.Column(KitCore.up(at, 0.05), 4.5 * k, 0.5 * k, 4, 6,
							KitCore.Look.of("minecraft:reverse_portal").spread(0.15, 0.35, 0.15)));
						voices.play(torso, TETHER_SNAP);
						mode = 2;
						subLeft = 11;
					} else {
						left--;
					}
				} else {
					Vec3 a0 = at != null ? at : eyes;
					Vec3 torso = KitCore.up(a0, 1.6);
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.5, 0.4).speed(0.04).count(14),
						torso, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.3, 0.4, 0.3).count(8),
						eyes.add(torso.subtract(eyes).scale(0.5)), true);
					voices.play(torso, TETHER_BROKEN);
					mode = 1;
					subLeft = 15;
				}
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 eyes = h.entity().getEyePosition();
					List<Vec3> ring = KitCore.ring(KitCore.up(eyes, 0.25 * k), 0.55 * k, 6, subLeft * 0.35);
					KitCore.draw(h, KitCore.Look.tinted("minecraft:entity_effect", VIOLET).sized(1.4f), ring, true);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			} else if (mode == 2) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.4, 0.2, 0.4).count(2), feet, false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	// ---- Blink Strike ----
	static final class BlinkStrike implements KitAttack {
		static final double BEHIND = 2.2;
		final EndermanKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, arm, half, k;
		float damage, edge;
		int windup, strikesLeft;
		int mode; // 0 aim, 1 beat, 2 settle, 3 done
		int left, total, subLeft;
		Vec3 at;
		double[] dir;
		boolean warned;

		private BlinkStrike(EndermanKit kit) {
			this.kit = kit;
		}

		static BlinkStrike start(EndermanKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			BlinkStrike a = new BlinkStrike(kit);
			a.range = v.ranged("blink_strike.range", 40.0, 8.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.radius = v.ranged("blink_strike.radius", 2.8, 0.8, 8.0);
			a.arm = v.ranged("blink_strike.arm", 5.7, 1.5, 12.0);
			a.half = v.ranged("blink_strike.half_width", 1.1, 0.3, 4.0);
			a.damage = (float) v.ranged("blink_strike.damage", 14.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("blink_strike.edge_share", 0.6, 0.0, 1.0);
			int wind = (int) Math.round(v.ranged("blink_strike.windup_seconds", 0.9, 0.2, 5.0) * 20.0);
			a.windup = enraged ? (int) Math.round(wind * 0.82) : wind;
			a.k = kit.k(h);
			a.focus = focus;
			a.strikesLeft = enraged ? 2 : 1;
			int first = KitCore.windup(rng, Math.max(a.windup - 6, LOCK + 4), 6, 0.3);
			a.begin(h, first, true);
			return a;
		}

		void begin(KitHost h, int total, boolean announce) {
			Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
			if (target == null) {
				mode = 3;
				return;
			}
			Vec3 ground = landing(h, target);
			Vec3 me = h.entity().position();
			double[] toward = KitCore.flatDir(me, ground);
			Vec3 behind = KitCore.ahead(ground, toward, BEHIND * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(behind, 1.5), 2.5, 7.0);
			at = g != null ? g : behind;
			dir = KitCore.flatDir(at, ground);
			if (announce) voices.play(h.entity().getEyePosition(), BLINK_OPEN);
			mode = 0;
			left = total;
			this.total = total;
			warned = false;
		}

		List<Vec3> telegraph(Vec3 at, double[] dir, int left, int total) {
			double armK = arm * k, halfK = half * k;
			List<Vec3> points = new ArrayList<>(markPoints(at, radius * k, left, total));
			for (double sign : new double[] {1.0, -1.0}) {
				double[] d = KitCore.turn(dir, sign * Math.PI / 4.0);
				Vec3 from = KitCore.up(KitCore.ahead(at, d, -armK), 0.12);
				points.addAll(KitCore.strip(from, d, armK * 2.0, halfK, 8, 3));
			}
			return points;
		}

		void cut(KitHost h, Vec3 at, double[] dir) {
			double rad = radius * k, armK = arm * k, halfK = half * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.6, 0.45);
			for (LivingEntity e : KitCore.within(h, at, armK + halfK, 3.2 * k)) {
				Vec3 pos = e.position();
				boolean inCircle = KitCore.flatDist(pos, at) <= rad;
				boolean inCross = false;
				for (double sign : new double[] {1.0, -1.0}) {
					double[] d = KitCore.turn(dir, sign * Math.PI / 4.0);
					Vec3 from = KitCore.ahead(at, d, -armK);
					if (KitCore.onLane(from, d, armK * 2.0, halfK, pos)) {
						inCross = true;
						break;
					}
				}
				if (!(inCircle || inCross)) continue;
				float fall = inCircle
					? 1.0f - (1.0f - edge) * (float) (KitCore.flatDist(pos, at) / Math.max(0.01, rad))
					: edge;
				KitCore.land(h, e, at, blow.scale(fall));
			}
			for (double sign : new double[] {1.0, -1.0}) {
				double[] d = KitCore.turn(dir, sign * Math.PI / 4.0);
				Vec3 from = KitCore.ahead(at, d, -armK);
				List<Vec3> line = KitCore.line(from, KitCore.ahead(at, d, armK), 7);
				KitCore.draw(h, KitCore.Look.dust(FLARE, 1.8f), line, true);
				List<Vec3> sparks = new ArrayList<>();
				for (Vec3 p : line) sparks.add(KitCore.up(p, 0.6));
				KitCore.draw(h, KitCore.Look.of("minecraft:crit").spread(0.15, 0.2, 0.15).count(2), sparks, true);
			}
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLARE), KitCore.up(at, 0.9), true);
			KitCore.blast(h, KitCore.up(at, 0.5), SLASH_BLAST);
			KitCore.puff(h, KitCore.Look.dust(VIOLET, 1.6f).spread(rad * 0.5, 0.4, rad * 0.5).count(14),
				KitCore.up(at, 0.4), true);
			voices.play(KitCore.up(at, 0.8), BLINK_STRIKE);
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) {
						Vec3 ground = landing(h, target);
						Vec3 me = h.entity().position();
						double[] toward = KitCore.flatDir(me, ground);
						Vec3 behind = KitCore.ahead(ground, toward, BEHIND * k);
						Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(behind, 1.5), 2.5, 7.0);
						at = g != null ? g : behind;
						dir = KitCore.flatDir(at, ground);
					}
				}
				PALETTE.draw(h, telegraph(at, dir, left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.enderman.stare", KitCore.up(at, 0.8), 1.6f, 1.5f);
				}
				if (left <= 1) {
					Vec3 p = KitCore.up(at, 0.05);
					h.entity().teleportTo(p.x, p.y, p.z);
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.5, 0.6, 0.5).count(14),
						KitCore.up(at, 1.0), true);
					cut(h, at, dir);
					strikesLeft--;
					if (strikesLeft > 0) {
						mode = 1;
						subLeft = 8;
					} else {
						mode = 2;
						subLeft = 12;
					}
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 eyes = h.entity().getEyePosition();
					List<Vec3> ring = KitCore.ring(KitCore.up(eyes, 0.25 * k), 0.6 * k, 8, subLeft * 0.3);
					KitCore.draw(h, KitCore.Look.dust(VIOLET, 1.4f), ring, false);
				}
				if (subLeft <= 1) {
					int second = KitCore.windup(h.rng(), 11, 6, 0.25);
					begin(h, second, false);
				} else subLeft--;
			} else if (mode == 2) {
				Vec3 eyes = h.entity().getEyePosition();
				if (subLeft == 12) {
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.4, 0.6, 0.4).count(10), eyes, true);
				}
				if (subLeft % 4 == 0) {
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.dust(VIOLET, 1.2f).spread(0.4, 0.3, 0.4).count(1), feet, false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	// ---- Pillar Take ----
	static final class PillarTake implements KitAttack {
		static final class Mark {
			Vec3 at;
			boolean tracks;
		}
		final EndermanKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, width, height, offset, k;
		float damage;
		int fuse, stand, pillarsCount;
		final List<Mark> marks = new ArrayList<>();
		int mode; // 0 aim, 1 settle, 2 done
		int left, total, subLeft;
		boolean warned;

		private PillarTake(EndermanKit kit) {
			this.kit = kit;
		}

		static PillarTake start(EndermanKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			PillarTake a = new PillarTake(kit);
			a.range = v.ranged("pillar_take.range", 40.0, 8.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target == null) return null;
			a.pillarsCount = (int) v.ranged(enraged ? "pillar_take.pillars_enraged" : "pillar_take.pillars",
				enraged ? 4.0 : 3.0, 1.0, 6.0);
			a.radius = v.ranged("pillar_take.radius", 2.4, 0.8, 5.0);
			a.width = v.ranged("pillar_take.pillar_width", 1.5, 0.6, 3.0);
			a.height = v.ranged("pillar_take.pillar_height", 4.5, 1.5, 8.0);
			a.damage = (float) v.ranged("pillar_take.damage", 13.0, 0.0, 1000.0);
			a.fuse = Math.max(LOCK + 6, (int) Math.round(v.ranged("pillar_take.fuse_seconds", 1.2, 0.2, 20.0) * 20.0));
			a.stand = Math.max(24, (int) Math.round(v.ranged("pillar_take.stand_seconds", 4.0, 0.2, 20.0) * 20.0));
			a.offset = v.ranged("pillar_take.offset", 3.6, 1.5, 8.0);
			a.k = kit.k(h);
			a.focus = focus;
			Vec3 me = h.entity().position();
			Vec3 ground = landing(h, target);
			double[] toward = KitCore.flatDir(me, ground);
			double[] side = KitCore.turn(toward, Math.PI / 2.0);
			Mark first = new Mark();
			first.at = ground;
			first.tracks = true;
			a.marks.add(first);
			Vec3[] raw = {KitCore.ahead(ground, side, a.offset * a.k),
				KitCore.ahead(ground, side, -a.offset * a.k),
				KitCore.ahead(ground, toward, a.offset * a.k)};
			for (int i = 0; i < raw.length && 1 + i < a.pillarsCount; i++) {
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw[i], 1.5), 2.5, 7.0);
				Mark m = new Mark();
				m.at = g != null ? g : raw[i];
				m.tracks = false;
				a.marks.add(m);
			}
			int tot = KitCore.windup(rng, Math.max(a.fuse - 6, LOCK + 4), 6, 0.3);
			a.total = Math.max(tot, LOCK + 4);
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), PILLAR_OPEN);
			return a;
		}

		void erupt(KitHost h) {
			double rad = radius * k, w = width * k, hh = height * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.4, 0.55);
			for (Mark mark : marks) {
				Vec3 at = mark.at;
				hitDisc(h, at, rad, 3.2 * k, at, blow, 0.7f);
				KitCore.Spikes.erupt(h, "minecraft:obsidian", List.of(at), (float) (3.6 * k), (float) (w * 0.85),
					3, 10, 10, h.rng());
				kit.raisePillar(h, at, w, hh, stand);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xB46BFF), KitCore.up(at, 0.6), true);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.6, 8,
					KitCore.Look.of("minecraft:reverse_portal")));
				KitCore.puff(h, KitCore.Look.block("minecraft:obsidian").spread(0.7, 0.3, 0.7).speed(0.15).count(14),
					KitCore.up(at, 0.8), true);
				voices.play(KitCore.up(at, 0.8), PILLAR_ERUPT);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) {
						Vec3 ground = landing(h, target);
						for (Mark mark : marks) if (mark.tracks) mark.at = ground;
					}
				}
				double rad = radius * k;
				for (Mark mark : marks) {
					PALETTE.draw(h, markPoints(mark.at, rad, left, total), left);
				}
				if (!warned && left <= LOCK && !marks.isEmpty()) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.enderman.stare", KitCore.up(marks.get(0).at, 0.8), 1.7f, 1.35f);
				}
				if (left <= 1) {
					erupt(h);
					mode = 1;
					subLeft = 6;
				} else left--;
			} else if (mode == 1) {
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	// ---- Rift Step ----
	static final class RiftStep implements KitAttack {
		final EndermanKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double range, radius, k;
		float damage, edge;
		int fuse, exits;
		int mode; // 0 exit, 1 between, 2 settle, 3 done
		Vec3 at;
		int left, total, teleportAt, exitsDone, subLeft;
		boolean teleported, warned;

		private RiftStep(EndermanKit kit) {
			this.kit = kit;
		}

		static RiftStep start(EndermanKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			RiftStep a = new RiftStep(kit);
			a.range = v.ranged("rift_step.range", 40.0, 8.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target == null) return null;
			a.radius = v.ranged("rift_step.radius", 3.0, 0.8, 8.0);
			a.damage = (float) v.ranged("rift_step.damage", 11.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("rift_step.edge_share", 0.5, 0.0, 1.0);
			a.fuse = Math.max(LOCK + 6, (int) Math.round(v.ranged("rift_step.fuse_seconds", 1.1, 0.4, 5.0) * 20.0));
			a.exits = enraged ? 2 : 1;
			a.k = kit.k(h);
			a.focus = focus;
			Vec3 at = landing(h, target);
			int tot = KitCore.windup(rng, Math.max(a.fuse - 6, LOCK + 4), 6, 0.3);
			a.openExit(h, at, Math.max(tot, LOCK + 4), true);
			return a;
		}

		void openExit(KitHost h, Vec3 at, int total, boolean announce) {
			if (announce) voices.play(h.entity().getEyePosition(), STEP_OPEN);
			this.at = at;
			mode = 0;
			left = total;
			this.total = total;
			teleportAt = Math.max(LOCK + 1, total / 2);
			teleported = false;
			warned = false;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				double rad = radius * k;
				PALETTE.draw(h, markPoints(at, rad, left, total), left);
				if (!teleported && left <= teleportAt) {
					teleported = true;
					Vec3 from = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke")
						.spread(0.6 * k, 0.8 * k, 0.6 * k).speed(0.05).count(18),
						KitCore.up(from, 1.2 * k), true);
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.5, 0.7, 0.5).count(16),
						KitCore.up(from, 1.0 * k), true);
					Vec3 p = KitCore.up(at, 0.05);
					h.entity().teleportTo(p.x, p.y, p.z);
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.5, 0.7, 0.5).count(16),
						KitCore.up(at, 1.0 * k), true);
					voices.play(KitCore.up(at, 1.0), STEP_STEP);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.enderman.stare", KitCore.up(at, 0.8), 1.6f, 1.5f);
				}
				if (left > 1) {
					left--;
				} else {
					KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.5, 0.4);
					hitDisc(h, at, rad, 3.2 * k, at, blow, edge);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLARE), KitCore.up(at, 1.0), true);
					KitCore.blast(h, KitCore.up(at, 0.5), RIFT_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), rad + 1.6, 8,
						KitCore.Look.dust(VIOLET, 1.8f)).trail(KitCore.Look.of("minecraft:portal")));
					KitCore.stage(h, new KitCore.Column(KitCore.up(at, 0.05), 4.0 * k, 0.45 * k, 4, 6,
						KitCore.Look.of("minecraft:reverse_portal").spread(0.15, 0.35, 0.15)));
					KitCore.puff(h, KitCore.Look.dust(VIOLET, 1.6f).spread(rad * 0.5, 0.35, rad * 0.5).count(12),
						KitCore.up(at, 0.4), true);
					voices.play(KitCore.up(at, 0.8), STEP_BURST);
					exitsDone++;
					if (exitsDone < exits) {
						mode = 1;
						subLeft = 8;
					} else {
						mode = 2;
						subLeft = 9;
					}
				}
			} else if (mode == 1) {
				if (subLeft <= 1) {
					Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
					if (target != null) openExit(h, landing(h, target), 16, false);
					else mode = 3;
				} else subLeft--;
			} else if (mode == 2) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.4, 0.3, 0.4).count(2), feet, false);
				}
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}
	}

	// ---- Rift Bloom ----
	static final class RiftBloom implements KitAttack {
		final EndermanKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		double ring, petalRadius, k;
		float damage, edge;
		int petalsCount, windup;
		final List<Vec3> petals = new ArrayList<>();
		int mode; // 0 aim, 1 settle, 2 done
		int left, total, subLeft;
		boolean warned;

		private RiftBloom(EndermanKit kit) {
			this.kit = kit;
		}

		static RiftBloom start(EndermanKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			RiftBloom a = new RiftBloom(kit);
			a.petalsCount = (int) v.ranged(enraged ? "rift_bloom.petals_enraged" : "rift_bloom.petals",
				enraged ? 8.0 : 6.0, 3.0, 16.0);
			a.ring = v.ranged("rift_bloom.ring_radius", 4.2, 2.0, 10.0);
			a.petalRadius = v.ranged("rift_bloom.petal_radius", 2.0, 0.6, 4.0);
			a.damage = (float) v.ranged("rift_bloom.damage", 12.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("rift_bloom.edge_share", 0.6, 0.0, 1.0);
			int wind = (int) Math.round(v.ranged("rift_bloom.windup_seconds", 1.3, 0.3, 10.0) * 20.0);
			a.windup = enraged ? (int) Math.round(wind * 0.82) : wind;
			a.k = kit.k(h);
			Vec3 feet = h.entity().position();
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(feet, 0.6), 1.0, 6.0);
			Vec3 center = g != null ? g : feet;
			int n = Math.max(1, a.petalsCount);
			double base = rng.range(0.0, KitCore.TAU);
			double ringK = a.ring * a.k;
			for (int i = 0; i < n; i++) {
				double ang = base + i / (double) n * KitCore.TAU;
				Vec3 raw = new Vec3(center.x + ringK * Math.cos(ang), center.y, center.z + ringK * Math.sin(ang));
				Vec3 gg = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.5), 2.5, 7.0);
				a.petals.add(gg != null ? gg : raw);
			}
			int tot = KitCore.windup(rng, Math.max(a.windup - 8, LOCK + 4), 6, 0.3);
			a.total = Math.max(tot, LOCK + 4);
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), BLOOM_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (mode == 0) {
				double rad = petalRadius * k;
				for (Vec3 petal : petals) {
					PALETTE.draw(h, markPoints(petal, rad, left, total), left);
				}
				if (!warned && left <= LOCK && !petals.isEmpty()) {
					warned = true;
					KitCore.sound(h.level(), "minecraft:entity.enderman.stare", KitCore.up(petals.get(0), 0.8), 1.7f, 1.35f);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.3, 0.5);
					Vec3 sum = Vec3.ZERO;
					for (Vec3 petal : petals) {
						hitDisc(h, petal, rad, 3.0 * k, petal, blow, edge);
						KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.35, 0.35, 0.35).count(5),
							KitCore.up(petal, 0.5), true);
						KitCore.puff(h, KitCore.Look.dust(FLARE, 1.7f).spread(0.5, 0.3, 0.5).count(5),
							KitCore.up(petal, 0.35), true);
						sum = sum.add(petal);
					}
					double n = Math.max(1, petals.size());
					Vec3 center = sum.scale(1.0 / n);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", FLARE), KitCore.up(center, 1.0), true);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), (ring + rad) * k, 10,
						KitCore.Look.dust(VIOLET, 1.6f)).trail(KitCore.Look.of("minecraft:portal")));
					voices.play(KitCore.up(center, 0.8), BLOOM_ERUPT);
					mode = 1;
					subLeft = 10;
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 3 == 0) {
					Vec3 feet = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:reverse_portal").spread(0.5, 0.3, 0.5).count(3), feet, false);
				}
				if (subLeft <= 1) mode = 2;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.endermanPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.endermanRite();
	}
}
