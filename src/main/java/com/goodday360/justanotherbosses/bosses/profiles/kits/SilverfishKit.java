package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Infested Nest (rust/src/bosses/silverfish): Stone Hide, Skitter, Crumble, Gnaw, Swarm. */
public final class SilverfishKit implements Kit {
	static final double REACH = 32.0;
	static final int AIM = 0xA8B0B8;
	static final int LOCKED = 0xFF5F2E;
	static final int LOCK = 7;
	static final KitCore.Look AIM_LOOK = KitCore.Look.dust(AIM, 1.5f);
	static final KitCore.Look LOCKED_LOOK = KitCore.Look.dust(LOCKED, 1.9f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM_LOOK, LOCKED_LOOK, LOCK);
	static final KitCore.Palette FAST = new KitCore.Palette(AIM_LOOK, LOCKED_LOOK, 4);
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:block.stone.break", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.stone.break", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast CRUMBLE_BLAST = new KitCore.Blast(3.8f, "minecraft:explosion",
		"minecraft:block.stone.break", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast GNAW_BLAST = new KitCore.Blast(2.2f, "minecraft:explosion",
		"minecraft:entity.silverfish.hurt", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:crit", 2});

	static final String[] DISGUISES = {
		"minecraft:stone", "minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:stone_bricks",
		"minecraft:mossy_stone_bricks", "minecraft:cracked_stone_bricks", "minecraft:deepslate",
		"minecraft:cobbled_deepslate", "minecraft:andesite", "minecraft:diorite", "minecraft:granite",
		"minecraft:tuff", "minecraft:dripstone_block"
	};

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.stone.break", 0.55f, 4.0f),
		KitCore.roll(4, "block.stone.place", 0.65f, 3.0f, 5, 3, 0.07f),
		KitCore.hit(14, "item.goat_horn.sound.1", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.silverfish.hurt", 0.5f, 5.0f),
		KitCore.hit(0, "entity.silverfish.ambient", 0.45f, 4.5f),
		KitCore.roll(0, "block.stone.hit", 0.6f, 3.5f, 6, 3, 0.08f),
		KitCore.hit(18, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(22, "entity.generic.explode", 0.65f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.silverfish.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.stone.break", 0.55f, 4.5f),
		KitCore.roll(2, "block.gravel.break", 0.55f, 3.5f, 5, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));
	static final KitCore.Note[] HIDE_CALL = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.6f, 4.0f),
		KitCore.hit(0, "block.stone.place", 0.55f, 3.5f),
		KitCore.roll(3, "block.stone.hit", 0.7f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.2", 0.55f, 3.5f));
	static final KitCore.Note[] MERGE = KitCore.score(
		KitCore.hit(0, "block.stone.place", 0.5f, 4.5f),
		KitCore.hit(1, "entity.silverfish.ambient", 0.45f, 4.0f),
		KitCore.roll(2, "block.gravel.place", 0.7f, 3.0f, 3, 3, 0.06f));
	static final KitCore.Note[] CRACK = KitCore.score(
		KitCore.hit(0, "block.stone.hit", 0.5f, 4.0f),
		KitCore.hit(0, "entity.silverfish.hurt", 0.75f, 3.5f),
		KitCore.roll(1, "block.stone.break", 0.6f, 3.5f, 3, 2, 0.08f));
	static final KitCore.Note[] FLUSH = KitCore.score(
		KitCore.hit(0, "block.stone.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.silverfish.ambient", 0.55f, 4.5f),
		KitCore.hit(1, "item.mace.smash_ground", 0.6f, 4.0f),
		KitCore.hit(2, "block.gravel.break", 0.55f, 3.5f));
	static final KitCore.Note[] SLIP = KitCore.score(
		KitCore.hit(0, "block.stone.place", 0.65f, 3.5f),
		KitCore.hit(0, "entity.silverfish.ambient", 0.7f, 3.5f),
		KitCore.hit(2, "block.stone.hit", 0.8f, 3.0f));
	static final KitCore.Note[] CRUMBLE_CALL = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.6f, 4.0f),
		KitCore.roll(2, "block.stone.step", 0.55f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(10, "block.stone.place", 0.55f, 3.5f),
		KitCore.hit(14, "item.goat_horn.sound.3", 0.55f, 3.5f));
	static final KitCore.Note[] CRACK_SCORE = KitCore.score(
		KitCore.hit(0, "block.stone.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.7f, 4.0f),
		KitCore.roll(1, "block.gravel.break", 0.55f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] GIVE = KitCore.score(
		KitCore.hit(0, "block.stone.break", 0.55f, 5.0f),
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 4.0f),
		KitCore.roll(1, "block.stone.hit", 0.5f, 4.0f, 4, 2, 0.08f));
	static final KitCore.Note[] SKITTER_CALL = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.55f, 4.0f),
		KitCore.roll(0, "entity.silverfish.step", 0.65f, 3.0f, 5, 2, 0.1f),
		KitCore.hit(6, "block.stone.hit", 0.75f, 3.0f),
		KitCore.hit(12, "item.goat_horn.sound.0", 0.55f, 3.5f));
	static final KitCore.Note[] SKITTER_RUSH = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.5f, 5.0f),
		KitCore.roll(0, "entity.silverfish.step", 0.6f, 4.0f, 6, 1, 0.1f),
		KitCore.hit(1, "entity.player.attack.sweep", 0.65f, 4.0f));
	static final KitCore.Note[] BROKEN = KitCore.score(
		KitCore.hit(0, "entity.silverfish.hurt", 0.55f, 4.0f),
		KitCore.hit(0, "block.stone.break", 0.6f, 3.5f),
		KitCore.roll(2, "block.gravel.break", 0.55f, 3.0f, 4, 3, 0.05f),
		KitCore.hit(4, "item.goat_horn.sound.4", 0.5f, 4.0f));
	static final KitCore.Note[] GNAW_CALL = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.5f, 4.0f),
		KitCore.hit(0, "entity.silverfish.step", 0.7f, 3.0f),
		KitCore.roll(3, "entity.silverfish.ambient", 0.7f, 3.0f, 3, 3, 0.1f),
		KitCore.hit(10, "entity.player.attack.sweep", 0.8f, 3.0f));
	static final KitCore.Note[] BITE = KitCore.score(
		KitCore.hit(0, "entity.silverfish.hurt", 0.65f, 4.0f),
		KitCore.hit(0, "block.stone.hit", 0.8f, 3.0f),
		KitCore.hit(1, "entity.player.attack.strong", 0.9f, 3.5f));
	static final KitCore.Note[] SWARM_CALL = KitCore.score(
		KitCore.hit(0, "entity.silverfish.ambient", 0.55f, 4.5f),
		KitCore.roll(0, "entity.silverfish.step", 0.7f, 3.0f, 6, 2, 0.12f),
		KitCore.roll(4, "entity.silverfish.ambient", 0.8f, 3.0f, 4, 3, 0.06f),
		KitCore.hit(12, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] ANSWER = KitCore.score(
		KitCore.hit(0, "block.stone.break", 0.5f, 5.0f),
		KitCore.roll(0, "entity.silverfish.ambient", 0.5f, 4.0f, 5, 2, 0.05f),
		KitCore.hit(1, "block.gravel.break", 0.55f, 4.0f));

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private boolean enraged, secondWind;
	private int summonIn, tick;
	private double spin;
	private KitCore.Playing introSound;
	private LivingEntity lastTarget;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.4;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(44, (int) (radius * 8.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(KitCore.ring(ground, inner, (int) (n * grow) + 4, left * 0.12));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 from, double[] dir, double length, double half) {
		List<Vec3> pts = new ArrayList<>(KitCore.strip(KitCore.up(from, 0.12), dir, length, half, 16, 3));
		double d = 0.9;
		while (d < length) {
			pts.add(KitCore.up(KitCore.ahead(from, dir, d), 0.12));
			d += 1.5;
		}
		return pts;
	}

	static double laneCover(KitHost h, Vec3 from, double[] dir, double max, double height) {
		double d = 0.5;
		while (d <= max) {
			Vec3 p = KitCore.ahead(from, dir, d);
			AABB box = new AABB(p.x - 0.15, p.y + 0.25, p.z - 0.15, p.x + 0.15, p.y + height, p.z + 0.15);
			if (BossUtil.hasCollisions(h.level(), box)) return Math.max(0.5, Math.min(max, d - 0.5));
			d += 0.5;
		}
		return max;
	}

	static String disguiseFor(KitHost h, Vec3 at) {
		int bx = (int) Math.floor(at.x), by = (int) Math.floor(at.y), bz = (int) Math.floor(at.z);
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				for (int dy = -1; dy <= 2; dy++) {
					var state = h.level().getBlockState(new BlockPos(bx + dx, by + dy, bz + dz));
					String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
					for (String block : DISGUISES) {
						if (block.equals(name)) counts.merge(block, 1, Integer::sum);
					}
				}
			}
		}
		String best = "minecraft:stone";
		int n = 0;
		for (Map.Entry<String, Integer> e : counts.entrySet()) {
			if (e.getValue() >= n) {
				n = e.getValue();
				best = e.getKey();
			}
		}
		return best;
	}

	private void ensurePieces(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 3; i++) {
			KitCore.Pose pose = KitCore.Pose.blockCentred(0.2f, 0.32f, 0.2f)
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.35f))
				.turned(KitCore.quat(0.0f, 1.0f, 0.0f, i * 2.1f));
			KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:cobblestone", eyes, 0f, 0f, pose,
				KitCore.Style.glowing(enraged ? LOCKED : AIM).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void placePieces(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth();
		double height = h.entity().getBbHeight();
		double radius = width * 0.75;
		double lift = height * 0.55;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.14 + i * 1.6) * 0.07;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensurePieces(h);
		introSound = new KitCore.Playing(ARRIVE);
		Vec3 at = h.entity().position();
		Vec3 ground = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(ground, 5.5, 12, KitCore.Look.block("minecraft:stone"))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(ground, 7.0, 0.6, 8, 10,
			KitCore.Look.block("minecraft:stone").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(ground, 0.0), 5.0, 5.0, 4, 40,
			KitCore.Look.block("minecraft:stone").count(2)));
		KitCore.blast(h, KitCore.up(ground, 0.4), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		tick++;
		if (summonIn > 0) summonIn--;
		if (!enraged && phase > 0) {
			enraged = true;
			secondWind = true;
		}
		ensurePieces(h);
		spin += enraged ? 0.22 : 0.12;
		if (tick % 2 == 0) placePieces(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.block("minecraft:stone").spread(0.4, 0.1, 0.4).count(2),
				KitCore.up(at, 0.1), false);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.4, 0.3).count(2), eyes, false);
			if (enraged) {
				KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.2f).spread(0.4, 0.5, 0.4).count(3), eyes, false);
			}
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 ground = ground(h, at);
		Rng rng = new Rng(tick + 13);
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			KitCore.Prop p = pieces.get(i);
			Vec3 from = p.position(h);
			if (from != null) {
				double a = i / (double) n * KitCore.TAU;
				KitCore.Debris.fling(h, "minecraft:cobblestone", from,
					new Vec3(Math.cos(a) * 0.1, 0.24, Math.sin(a) * 0.1), ground.y, 0.22f, rng);
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.Debris.burst(h, "minecraft:stone", KitCore.up(ground, 0.4), 8, 0.55, 0.28f, rng);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(ground, 0.6), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(ground, 5.5, 12, KitCore.Look.block("minecraft:stone"))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(ground, 9.0, 0.6, 10, 12,
			KitCore.Look.block("minecraft:stone").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(ground, 0.0), 6.0, 6.0, 5, 60,
			KitCore.Look.block("minecraft:stone").count(2)));
		KitCore.blast(h, KitCore.up(ground, 0.4), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		introSound = null;
		secondWind = false;
		summonIn = 0;
		enraged = false;
	}

	private boolean hasAdds(KitHost h) {
		return !h.adds().isEmpty();
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enragedFlag, float frac) {
		if (secondWind) {
			secondWind = false;
			return SecondWind.start(h);
		}
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		lastTarget = target;
		boolean low = phase > 0;
		double gnawRadius = h.values().ranged("gnaw.radius", 3.4, 1.5, 8.0);
		boolean close = KitCore.flatDist(h.entity().position(), target.position()) <= gnawRadius + 1.5;
		int swarmCount = (int) h.values().ranged("swarm.count", 5.0, 0.0, 10.0);
		int swarmCooldown = (int) Math.round(h.values().ranged("swarm.cooldown_seconds", 15.0, 3.0, 120.0) * 20.0);
		boolean swarmReady = phase > 0 && swarmCount > 0 && summonIn <= 0 && !hasAdds(h);
		double roll = h.rng().unit();
		int choice;
		if (phase == 0) {
			if (roll < 0.36) choice = 0;
			else if (roll < 0.68) choice = 1;
			else choice = 3;
		} else if (!low) {
			if (roll < 0.34) choice = 0;
			else if (roll < 0.60) choice = 1;
			else if (roll < 0.88) choice = 2;
			else choice = 3;
		} else if (roll < 0.22) choice = 0;
		else if (roll < 0.42) choice = 1;
		else if (roll < 0.62) choice = 2;
		else if (roll < 0.76) choice = 3;
		else choice = 4;
		if (choice == 3 && !close) {
			choice = low && swarmReady ? 4 : phase > 0 ? 2 : 1;
		}
		if (choice == 4 && !swarmReady) choice = 1;
		if (choice == 4) summonIn = swarmCooldown;
		KitAttack attack = startMove(choice, h, focus, low, swarmCount);
		if (attack != null) return attack;
		int[] fallbacks = phase == 0 ? new int[] {1, 0, 3} : new int[] {2, 1, 0, 3};
		for (int fb : fallbacks) {
			if (fb == choice) continue;
			KitAttack a = startMove(fb, h, focus, low, swarmCount);
			if (a != null) return a;
		}
		return null;
	}

	private KitAttack startMove(int choice, KitHost h, LivingEntity focus, boolean low, int swarmCount) {
		return switch (choice) {
			case 0 -> StoneHide.start(h);
			case 1 -> Crumble.start(h, h.rng(), focus, low);
			case 2 -> Skitter.start(h, h.rng(), focus, low);
			case 3 -> Gnaw.start(h, h.rng(), low);
			case 4 -> swarmCount == 0 ? null : Call.start(h, h.rng(), swarmCount);
			default -> null;
		};
	}

	static final class SecondWind implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 at;
		int t;
		Rng rng;

		static SecondWind start(KitHost h) {
			SecondWind a = new SecondWind();
			a.at = ground(h, h.entity().position());
			a.rng = new Rng(h.entity().getId() ^ 0x51ed2701L);
			a.voices.play(KitCore.up(a.at, 0.6), TURN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			t++;
			at = ground(h, h.entity().position());
			if (t == 1) {
				KitCore.stage(h, new KitCore.Vortex(KitCore.up(at, 0.15), 6.0, 3.0, 24, 6, true,
					KitCore.Look.block("minecraft:stone").count(2)));
			}
			if (t < 24 && t % 3 == 0) {
				double k = t / 24.0;
				List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.14), 5.5 * (1.0 - k) + 0.5, 20, t * 0.2);
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.5f), pts, true);
			}
			if (t == 25) {
				List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.0), 2.6, 8, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:cobblestone", ring, 1.8f, 0.6f, 2, 18, 8, rng);
				KitCore.Debris.burst(h, "minecraft:stone", KitCore.up(at, 0.4), 8, 0.6, 0.3f, rng);
				KitCore.stage(h, new KitCore.Shockwave(at, 6.5, 10, KitCore.Look.block("minecraft:stone"))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.blast(h, KitCore.up(at, 0.4), TURN_BLAST);
			}
			voices.tick(h.level());
			return t >= 44;
		}
	}

	static final class StoneHide implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		final KitHost host;
		final int owner;
		Vec3 at;
		String block;
		int left, total, hideLeft, hitsLeft, staggerLeft, tick, hitbox = -1, mode;
		// 0 merge, 1 hidden, 2 stagger, 3 tail
		KitCore.Prop prop;
		float hpAtHide;
		boolean locked;

		private StoneHide(KitHost h) {
			host = h;
			owner = h.entity().getId();
			voices.play(h.entity().getEyePosition(), HIDE_CALL);
		}

		static StoneHide start(KitHost h) {
			StoneHide a = new StoneHide(h);
			a.at = ground(h, h.entity().position());
			a.block = disguiseFor(h, a.at);
			a.left = KitCore.windup(h.rng(), 10, 4, 0.0) + LOCK;
			a.total = a.left;
			a.hideLeft = (int) Math.round(h.values().ranged("stone_hide.hide_seconds", 4.5, 1.0, 20.0) * 20.0);
			a.hitsLeft = (int) h.values().ranged("stone_hide.hits", 3.0, 1.0, 10.0);
			return a;
		}

		void vanish(KitHost h) {
			KitCore.applyEffect(h.entity(), "minecraft:invisibility", 600, 0);
		}

		void show(KitHost h) {
			KitCore.removeEffect(h.entity(), "minecraft:invisibility");
		}

		void merge(KitHost h) {
			mode = 1;
			vanish(h);
			hpAtHide = h.entity().getHealth();
			prop = KitCore.spawnBlock(h, block, KitCore.up(at, 0.85), 0f, 0f,
				KitCore.Pose.blockCentred(1.8f, 1.7f, 1.8f), KitCore.Style.plain().glide(2));
			Entity e = spawnInteraction(h, at);
			hitbox = e == null ? -1 : e.getId();
			if (hitbox >= 0) Strikes.watch(hitbox);
			KitCore.puff(h, KitCore.Look.block(block).spread(0.6, 0.6, 0.6).speed(0.15).count(18),
				KitCore.up(at, 0.8), true);
			KitCore.sound(h.level(), "block.stone.place", KitCore.up(at, 0.8), 3.0f, 0.6f);
			KitCore.sound(h.level(), "entity.silverfish.ambient", KitCore.up(at, 0.8), 2.4f, 0.75f);
			voices.play(KitCore.up(at, 0.8), MERGE);
		}

		static Entity spawnInteraction(KitHost h, Vec3 at) {
			CompoundTag nbt = new CompoundTag();
			nbt.putFloat("width", 1.9f);
			nbt.putFloat("height", 1.7f);
			nbt.putByte("response", (byte) 1);
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			nbt.put("Tags", tags);
			return Fx.summonHelper(h.level(), "minecraft:interaction", at, nbt);
		}

		void discardHitbox(KitHost h) {
			if (hitbox >= 0) {
				Strikes.forget(hitbox);
				Entity e = h.level().getEntity(hitbox);
				if (e != null) Fx.discardHelper(h.level(), e);
				hitbox = -1;
			}
		}

		void flush(KitHost h, Rng rng, boolean flushed) {
			if (prop != null) {
				prop.remove(h);
				prop = null;
			}
			discardHitbox(h);
			show(h);
			Vec3 top = KitCore.up(at, 0.8);
			KitCore.puff(h, KitCore.Look.block(block).spread(0.7, 0.7, 0.7).speed(0.2).count(26), top, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6, 0.5, 0.6).count(12), top, true);
			if (flushed) {
				KitCore.Debris.burst(h, block, KitCore.up(at, 0.6), 9, 0.65, 0.32f, rng);
				KitCore.stage(h, new KitCore.Shockwave(at, 3.5, 8, KitCore.Look.dust(LOCKED, 1.4f))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.sound(h.level(), "block.stone.break", top, 3.4f, 0.6f);
				KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(at, 0.2), 2.6f, 0.6f);
				voices.play(top, FLUSH);
				staggerLeft = (int) Math.round(h.values().ranged("stone_hide.stagger_seconds", 2.8, 0.5, 8.0) * 20.0);
				mode = 2;
			} else {
				KitCore.sound(h.level(), "block.stone.hit", top, 2.2f, 0.8f);
				KitCore.sound(h.level(), "entity.silverfish.ambient", top, 2.2f, 1.05f);
				voices.play(top, SLIP);
				staggerLeft = 8;
				mode = 3;
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (mode == 0) {
				at = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.12), 3.2 * (1.0 - k) + 0.5, 20, left * 0.15);
				PALETTE.draw(h, pts, left);
				KitCore.puff(h, KitCore.Look.block(block).spread(0.4, 0.5, 0.4).count(3),
					KitCore.up(at, 0.7), false);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "block.stone.hit", KitCore.up(at, 0.6), 2.4f, 0.7f);
				}
				left--;
				if (left == 0) merge(h);
			} else if (mode == 1) {
				if (hideLeft <= 0) {
					flush(h, rng, false);
				} else {
					hideLeft--;
					if (prop != null) {
						if (tick % 14 == 0) {
							double jx = (tick / 14) % 2 == 0 ? 0.05 : -0.05;
							prop.poseDirect(h.level(), KitCore.Pose.blockCentred(1.8f, 1.7f, 1.8f).moved((float) jx, 0f, 0f), 3);
						}
						if (tick % 14 == 5) {
							prop.poseDirect(h.level(), KitCore.Pose.blockCentred(1.8f, 1.7f, 1.8f), 3);
						}
					}
					if (tick % 4 == 0) {
						KitCore.puff(h, KitCore.Look.block(block).spread(0.35, 0.4, 0.35).count(2),
							KitCore.up(at, 1.5), false);
					}
					if (tick % 26 == 3) {
						float pitch = 0.8f + (float) Math.abs(Math.sin(tick * 0.7)) * 0.3f;
						KitCore.sound(h.level(), "entity.silverfish.ambient", KitCore.up(at, 0.7), 1.4f, pitch);
					}
					if (hitbox >= 0 && Strikes.take(hitbox)) {
						hitsLeft--;
						KitCore.puff(h, KitCore.Look.block(block).spread(0.4, 0.4, 0.4).speed(0.2).count(12),
							KitCore.up(at, 0.9), true);
						KitCore.sound(h.level(), "block.stone.hit", KitCore.up(at, 0.9), 2.6f, 0.75f);
						if (prop != null) {
							prop.poseDirect(h.level(), KitCore.Pose.blockCentred(1.8f, 1.7f, 1.8f).moved(0.09f, 0f, 0.05f), 2);
						}
						voices.play(KitCore.up(at, 0.9), CRACK);
						if (hitsLeft <= 0) flush(h, rng, true);
					} else if (h.entity().getHealth() < hpAtHide - 0.001f) {
						flush(h, rng, true);
					}
				}
			} else if (mode == 2) {
				if (tick % 4 == 0) {
					List<Vec3> pts = KitCore.ring(KitCore.up(at, 1.2), 0.9, 6, tick * 0.25);
					KitCore.draw(h, KitCore.Look.of("minecraft:poof"), pts, true);
				}
				staggerLeft--;
				if (staggerLeft <= 0) {
					mode = 3;
					staggerLeft = 2;
				}
			} else {
				staggerLeft--;
				if (staggerLeft <= 0) {
					voices.tick(h.level());
					return true;
				}
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) {
				prop.remove(h);
				prop = null;
			}
			discardHitbox(h);
			show(h);
		}
	}

	static final class Crumble implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		static final int SECOND = 18;
		static final class Spot {
			Vec3 at;
			double radius;
			int left, total, secondLeft, tail;
			boolean burst;
		}
		final List<Spot> spots = new ArrayList<>();
		float damage, secondDamage;
		int tick;

		static Crumble start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("crumble.range", 30.0, 4.0, 64.0);
			double radius = v.ranged("crumble.radius", 4.0, 1.2, 8.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			Crumble a = new Crumble();
			a.damage = (float) v.ranged("crumble.damage", 12.0, 0.0, 1000.0);
			a.secondDamage = (float) v.ranged("crumble.second_damage", 14.0, 0.0, 1000.0);
			List<Vec3> spotsAt = new ArrayList<>();
			spotsAt.add(ground(h, first));
			if (enraged) {
				Vec3 other = null;
				for (ServerPlayer p : h.cx().fighters(range)) {
					if (KitCore.flatDist(p.position(), first) > radius * 1.8) {
						other = p.position();
						break;
					}
				}
				if (other == null) {
					double ang = rng.unit() * KitCore.TAU;
					other = new Vec3(first.x + 6.5 * Math.cos(ang), first.y, first.z + 6.5 * Math.sin(ang));
				}
				spotsAt.add(ground(h, other));
			}
			for (int i = 0; i < spotsAt.size(); i++) {
				Spot s = new Spot();
				s.at = spotsAt.get(i);
				s.radius = radius;
				s.left = KitCore.windup(rng, 17, 6, 0.2) + LOCK + i * 8;
				s.total = s.left;
				a.spots.add(s);
				a.voices.play(s.at, CRUMBLE_CALL);
			}
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			List<Integer> bursts = new ArrayList<>();
			List<Integer> seconds = new ArrayList<>();
			for (int i = 0; i < spots.size(); i++) {
				Spot s = spots.get(i);
				if (s.tail > 0) {
					s.tail--;
					continue;
				}
				if (!s.burst) {
					PALETTE.draw(h, circlePoints(s.at, s.radius, s.left, s.total), s.left);
					if (s.left <= 1) bursts.add(i);
					else s.left--;
				} else if (s.secondLeft > 0) {
					double rad = s.radius * 0.72;
					PALETTE.draw(h, circlePoints(s.at, rad, s.secondLeft, SECOND), s.secondLeft);
					if (s.secondLeft == LOCK) {
						KitCore.sound(h.level(), "block.stone.hit", KitCore.up(s.at, 0.5), 2.6f, 0.7f);
					}
					s.secondLeft--;
					if (s.secondLeft <= 0) seconds.add(i);
				}
			}
			for (int i : bursts) {
				Spot s = spots.get(i);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.3);
				KitCore.disc(h, s.at, s.radius, 3.0, blow, 0.6f);
				KitCore.blast(h, KitCore.up(s.at, 0.6), CRUMBLE_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(s.at, s.radius + 1.5, 8, KitCore.Look.block("minecraft:stone"))
					.trail(KitCore.Look.of("minecraft:poof")));
				List<Vec3> ring = KitCore.ring(KitCore.up(s.at, 0.0), s.radius * 0.6, 7, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:stone", ring, 1.4f, 0.7f, 2, 12, 8, rng);
				KitCore.Debris.burst(h, "minecraft:stone", KitCore.up(s.at, 0.3), 6, 0.5, 0.28f, rng);
				KitCore.sound(h.level(), "block.stone.break", KitCore.up(s.at, 0.5), 3.0f, 0.65f);
				voices.play(s.at, CRACK_SCORE);
				s.burst = true;
				s.secondLeft = SECOND;
			}
			for (int i : seconds) {
				Spot s = spots.get(i);
				double rad = s.radius * 0.72;
				KitCore.Blow blow = new KitCore.Blow(secondDamage, false).push(0.6, 0.35);
				KitCore.disc(h, s.at, rad, 3.0, blow, 0.6f);
				KitCore.stage(h, new KitCore.Shockwave(s.at, rad + 1.2, 7, KitCore.Look.block("minecraft:cobblestone"))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.Debris.burst(h, "minecraft:cobblestone", KitCore.up(s.at, 0.4), 7, 0.55, 0.3f, rng);
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(rad * 0.5, 0.4, rad * 0.5).count(14),
					KitCore.up(s.at, 0.5), true);
				KitCore.sound(h.level(), "block.deepslate.break", KitCore.up(s.at, 0.5), 3.2f, 0.6f);
				KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(s.at, 0.2), 2.6f, 0.6f);
				voices.play(s.at, GIVE);
				s.tail = 6;
			}
			voices.tick(h.level());
			for (Spot s : spots) {
				if (!s.burst || s.secondLeft > 0 || s.tail > 0) return false;
			}
			return true;
		}
	}

	static final class Skitter implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 from;
		double[] dir;
		double length, half, range, maxLen, head;
		float damage, startHealth;
		int left, total, dazeTicks, tail, mode; // 0 aim, 1 rush, 2 dazed, 3 tail
		int dashesLeft, dazeLeft;
		boolean locked;
		final List<Integer> struck = new ArrayList<>();

		static Skitter start(KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("skitter.range", 26.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Skitter a = new Skitter();
			a.focus = focus;
			a.range = range;
			a.maxLen = v.ranged("skitter.length", 7.0, 3.0, 18.0);
			a.from = ground(h, h.entity().position());
			a.dir = KitCore.flatDir(a.from, target);
			a.length = Math.max(3.0, laneCover(h, a.from, a.dir, a.maxLen, 2.0));
			a.half = v.ranged("skitter.width", 1.3, 0.4, 3.0) * 0.5;
			a.damage = (float) v.ranged("skitter.damage", 11.0, 0.0, 1000.0);
			a.left = KitCore.windup(rng, 13, 4, 0.25) + LOCK;
			a.total = a.left;
			a.dashesLeft = enraged ? 2 : 1;
			a.startHealth = h.entity().getHealth();
			a.dazeTicks = (int) v.ranged("skitter.daze_ticks", 30.0, 10.0, 80.0);
			a.voices.play(h.entity().getEyePosition(), SKITTER_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (mode == 0) {
				float now = h.entity().getHealth();
				if (now < startHealth - 0.001f) {
					dazeLeft = Math.max(10, dazeTicks);
					Vec3 at = h.entity().position();
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.4, 0.4, 0.4).count(8),
						KitCore.up(at, 0.6), true);
					voices.play(KitCore.up(at, 0.5), BROKEN);
					mode = 2;
					voices.tick(h.level());
					return false;
				}
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						from = ground(h, h.entity().position());
						dir = KitCore.flatDir(from, target);
						length = Math.max(3.0, laneCover(h, from, dir, maxLen, 2.0));
					}
				}
				PALETTE.draw(h, lanePoints(from, dir, length, half), left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.silverfish.ambient", KitCore.up(from, 0.5), 2.6f, 1.2f);
				}
				left--;
				if (left == 0) {
					mode = 1;
					head = 0.0;
					voices.play(KitCore.up(from, 0.4), SKITTER_RUSH);
				}
			} else if (mode == 1) {
				double prev = head;
				head = Math.min(length, head + 2.4);
				Vec3 segFrom = KitCore.ahead(from, dir, prev);
				Vec3 segTo = KitCore.ahead(from, dir, head);
				Vec3 mid = segFrom.add(segTo).scale(0.5);
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.6, 0.2);
				for (LivingEntity e : KitCore.within(h, mid, (head - prev) * 0.5 + half + 1.2, 3.0)) {
					if (struck.contains(e.getId())) continue;
					Vec3 at = e.position();
					double dx = at.x - from.x, dz = at.z - from.z;
					double along = dx * dir[0] + dz * dir[1];
					double across = Math.abs(dz * dir[0] - dx * dir[1]);
					if (across <= half && along >= prev - 0.15 && along <= head + 0.15
							&& at.y >= from.y - 1.0 && at.y <= from.y + 3.0) {
						struck.add(e.getId());
						KitCore.land(h, e, from, blow);
					}
				}
				Vec3 pos = KitCore.ahead(from, dir, head);
				h.entity().teleportTo(pos.x, pos.y, pos.z);
				if (head % 1.2 < 2.4) {
					KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.4f).spread(0.25, 0.15, 0.25).count(4),
						KitCore.up(pos, 0.4), true);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.2, 0.1, 0.2).count(2),
						KitCore.up(pos, 0.1), false);
				}
				if (head >= length) {
					if (dashesLeft > 1) {
						dashesLeft--;
						struck.clear();
						from = ground(h, pos);
						Vec3 tgt = KitCore.aimAt(h, focus, range);
						dir = tgt != null ? KitCore.flatDir(from, tgt) : new double[] {-dir[0], -dir[1]};
						maxLen = Math.max(3.0, maxLen * 0.7);
						length = Math.max(3.0, laneCover(h, from, dir, maxLen, 2.0));
						left = KitCore.windup(rng, 8, 4, 0.25) + LOCK;
						total = left;
						locked = false;
						startHealth = h.entity().getHealth();
						mode = 0;
					} else {
						mode = 3;
						tail = 5;
					}
				}
			} else if (mode == 2) {
				Vec3 at = h.entity().position();
				if (dazeLeft % 4 == 0) {
					List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.25), 0.9, 10, dazeLeft * 0.3);
					KitCore.draw(h, KitCore.Look.of("minecraft:crit"), ring, false);
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.25, 0.3).speed(0.02).count(2),
						KitCore.up(at, 0.5), false);
				}
				if (dazeLeft <= 1) {
					mode = 3;
					tail = 5;
				} else dazeLeft--;
			} else {
				tail--;
				if (tail <= 0) return true;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Gnaw implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius;
		float damage;
		int left, total, bitsLeft, tail, tick, mode; // 0 windup, 1 tail
		boolean locked;

		static Gnaw start(KitHost h, Rng rng, boolean enraged) {
			Values v = h.values();
			Gnaw a = new Gnaw();
			a.center = ground(h, h.entity().position());
			a.bitsLeft = Math.max(1, (int) v.ranged("gnaw.bits", 3.0, 1.0, 6.0));
			a.left = KitCore.windup(rng, 7, 3, 0.2) + 4;
			a.total = a.left;
			a.radius = v.ranged("gnaw.radius", 4.2, 1.5, 8.0);
			a.damage = (float) v.ranged("gnaw.damage", 9.0, 0.0, 1000.0);
			a.voices.play(KitCore.up(a.center, 0.5), GNAW_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (mode == 0) {
				center = ground(h, h.entity().position());
				FAST.draw(h, circlePoints(center, radius, left, total), left);
				if (left == 4 && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.silverfish.ambient", KitCore.up(center, 0.4), 2.6f, 1.25f);
				}
				left--;
				if (left == 0) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.4, 0.15);
					KitCore.disc(h, center, radius, 3.0, blow, 0.7f);
					KitCore.blast(h, KitCore.up(center, 0.4), GNAW_BLAST);
					KitCore.puff(h, KitCore.Look.dust(LOCKED, 1.5f).spread(radius * 0.5, 0.2, radius * 0.5).count(14),
						KitCore.up(center, 0.4), true);
					voices.play(KitCore.up(center, 0.4), BITE);
					bitsLeft--;
					if (bitsLeft == 0) {
						mode = 1;
						tail = 4;
					} else {
						left = KitCore.windup(rng, 5, 2, 0.2) + 4;
						total = left;
						locked = false;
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

	static final class Call implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		int left, total, count, after, tick;
		boolean locked, done;

		static Call start(KitHost h, Rng rng, int count) {
			Call a = new Call();
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 15, 4, 0.0) + LOCK;
			a.total = a.left;
			a.count = count;
			a.voices.play(KitCore.up(a.center, 0.4), SWARM_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!done) {
				center = ground(h, h.entity().position());
				if (left > 0) {
					double k = 1.0 - left / (double) Math.max(1, total);
					List<Vec3> pts = KitCore.ring(KitCore.up(center, 0.14), 1.2 + 2.8 * k, 22, left * 0.2);
					PALETTE.draw(h, pts, left);
					if (left % 3 == 0) {
						KitCore.puff(h, KitCore.Look.block("minecraft:stone").spread(2.0, 0.1, 2.0).count(3),
							KitCore.up(center, 0.1), false);
					}
					if (left == LOCK && !locked) {
						locked = true;
						KitCore.sound(h.level(), "entity.silverfish.ambient", KitCore.up(center, 0.5), 2.8f, 0.85f);
					}
					left--;
					if (left == 0) {
						done = true;
						after = 10;
						List<Integer> ids = KitCore.summonAdds(h, "minecraft:silverfish", count, 3.5);
						for (int id : ids) {
							Entity e = h.level().getEntity(id);
							if (e == null) continue;
							Vec3 at = KitCore.up(e.position(), 0.3);
							KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4, 0.5, 0.4).count(10), at, true);
							KitCore.puff(h, KitCore.Look.block("minecraft:stone").spread(0.4, 0.3, 0.4).count(8), at, true);
						}
						KitCore.stage(h, new KitCore.Shockwave(center, 6.0, 10, KitCore.Look.block("minecraft:stone"))
							.trail(KitCore.Look.of("minecraft:poof")));
						KitCore.stage(h, new KitCore.Column(center, 6.0, 0.8, 6, 8,
							KitCore.Look.block("minecraft:stone").spread(0.25, 0.3, 0.25).count(3)));
						KitCore.sound(h.level(), "block.stone.break", KitCore.up(center, 0.4), 3.2f, 0.6f);
						voices.play(KitCore.up(center, 0.4), ANSWER);
					}
				}
			} else if (after > 0) after--;
			voices.tick(h.level());
			return done && after <= 0;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.silverfishPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.silverfishRite();
	}
}
