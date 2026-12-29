package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.ConfigManager;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.phys.Vec3;

/** The Devouring Slime (rust/src/bosses/slime): Devour morsels/stacks, five moves, Split. */
public final class SlimeKit implements Kit {
	static final double REACH = 32.0;
	static final int AIM_RGB = 0xA8F0C8;
	static final int LOCKED_RGB = 0xC8FF3C;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.9f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast SLAM_BLAST = new KitCore.Blast(4.8f, "minecraft:explosion",
		"minecraft:block.slime_block.break", new Object[] {"minecraft:item_slime", 5},
		new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast MIRE_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion",
		"minecraft:entity.generic.splash", new Object[] {"minecraft:item_slime", 4},
		new Object[] {"minecraft:poof", 2});
	static final KitCore.Blast WAVE_BLAST = new KitCore.Blast(4.4f, "minecraft:explosion_emitter",
		"minecraft:block.slime_block.break", new Object[] {"minecraft:item_slime", 5},
		new Object[] {"minecraft:poof", 3});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.2f, "minecraft:explosion",
		"minecraft:block.slime_block.break", new Object[] {"minecraft:item_slime", 5},
		new Object[] {"minecraft:poof", 2});
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:block.slime_block.break", new Object[] {"minecraft:item_slime", 5},
		new Object[] {"minecraft:poof", 2});
	static final Identifier GROWTH_ID = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "slime_growth");

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.slime.squish", 0.5f, 4.5f),
		KitCore.hit(0, "block.slime_block.place", 0.55f, 3.5f),
		KitCore.roll(4, "entity.slime.squish", 0.6f, 3.0f, 5, 3, 0.07f),
		KitCore.hit(14, "item.goat_horn.sound.1", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.slime.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.slime_block.break", 0.55f, 4.5f),
		KitCore.roll(2, "entity.slime.squish", 0.55f, 3.5f, 5, 3, -0.03f),
		KitCore.hit(18, "item.goat_horn.sound.3", 0.6f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.slime.hurt", 0.55f, 5.0f),
		KitCore.roll(0, "entity.slime.squish", 0.55f, 4.0f, 6, 3, 0.08f),
		KitCore.hit(20, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(22, "entity.generic.explode", 0.6f, 4.0f));
	static final KitCore.Note[] CRACK = KitCore.score(
		KitCore.hit(0, "block.slime_block.break", 0.55f, 5.0f),
		KitCore.hit(0, "entity.slime.attack", 0.6f, 4.5f),
		KitCore.roll(2, "entity.slime.squish", 0.65f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] SLAM_CALL = KitCore.score(
		KitCore.hit(0, "entity.slime.squish", 0.6f, 4.0f),
		KitCore.hit(0, "entity.slime.jump", 0.55f, 3.5f),
		KitCore.roll(3, "entity.slime.squish", 0.7f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.2", 0.55f, 3.5f));
	static final KitCore.Note[] SPRING = KitCore.score(
		KitCore.hit(0, "entity.slime.jump", 0.45f, 5.0f),
		KitCore.hit(1, "entity.slime.attack", 0.6f, 4.0f));
	static final KitCore.Note[] LAND = KitCore.score(
		KitCore.hit(0, "block.slime_block.break", 0.5f, 5.0f),
		KitCore.hit(0, "item.mace.smash_ground", 0.55f, 4.5f),
		KitCore.hit(1, "entity.slime.squish", 0.5f, 4.5f),
		KitCore.roll(2, "block.slime_block.fall", 0.6f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] PULL_CALL = KitCore.score(
		KitCore.hit(0, "entity.slime.squish", 0.5f, 4.0f),
		KitCore.roll(0, "block.slime_block.step", 0.6f, 3.5f, 5, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 3.5f));
	static final KitCore.Note[] INHALE = KitCore.score(
		KitCore.hit(0, "entity.slime.attack", 0.45f, 5.0f),
		KitCore.roll(0, "entity.slime.squish", 0.55f, 4.0f, 5, 2, 0.06f),
		KitCore.hit(1, "block.slime_block.fall", 0.6f, 4.0f));
	static final KitCore.Note[] MIRE_CALL = KitCore.score(
		KitCore.hit(0, "entity.slime.squish", 0.55f, 4.0f),
		KitCore.hit(0, "block.slime_block.place", 0.6f, 3.5f),
		KitCore.roll(3, "block.slime_block.step", 0.7f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.3", 0.55f, 3.5f));
	static final KitCore.Note[] MIRE_BURST = KitCore.score(
		KitCore.hit(0, "entity.generic.splash", 0.6f, 4.5f),
		KitCore.hit(0, "block.slime_block.break", 0.6f, 4.0f),
		KitCore.roll(2, "entity.slime.squish", 0.6f, 3.5f, 3, 3, 0.06f));
	static final KitCore.Note[] WAVE_CALL = KitCore.score(
		KitCore.hit(0, "entity.slime.squish", 0.5f, 4.0f),
		KitCore.roll(0, "block.slime_block.step", 0.65f, 3.5f, 5, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.0", 0.55f, 3.5f));
	static final KitCore.Note[] SNAP = KitCore.score(
		KitCore.hit(0, "block.slime_block.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.65f, 4.0f),
		KitCore.roll(1, "entity.slime.squish", 0.55f, 4.0f, 4, 2, 0.06f));
	static final KitCore.Note[] SPLIT_CALL = KitCore.score(
		KitCore.hit(0, "entity.slime.squish", 0.55f, 4.0f),
		KitCore.roll(0, "entity.slime.jump", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(10, "item.goat_horn.sound.6", 0.55f, 3.5f));
	static final KitCore.Note[] SPLIT_BURST = KitCore.score(
		KitCore.hit(0, "block.slime_block.break", 0.55f, 4.5f),
		KitCore.hit(0, "entity.slime.attack", 0.6f, 4.0f),
		KitCore.roll(2, "entity.slime.squish", 0.7f, 3.5f, 4, 2, 0.08f));

	static final class Morsel {
		int id, left;
	}
	private final List<Morsel> morsels = new ArrayList<>();
	private int stacks, summonIn, resetIn, tick;
	private boolean enraged, secondWind;
	private int appliedStacks;
	private KitCore.Playing introSound;
	private LivingEntity lastTarget;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.5;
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

	private double power(KitHost h) {
		double per = h.values().ranged("devour.damage_per_stack", 0.06, 0.0, 1.0);
		return 1.0 + per * stacks;
	}

	private double widen(double base) {
		return base + 0.3 * stacks;
	}

	private void applyGrowth(KitHost h) {
		if (stacks == appliedStacks) return;
		appliedStacks = stacks;
		AttributeInstance scale = h.entity().getAttribute(Attributes.SCALE);
		if (scale == null) return;
		if (stacks == 0) {
			scale.removeModifier(GROWTH_ID);
			return;
		}
		double per = h.values().ranged("devour.growth_per_stack", 0.07, 0.0, 0.5);
		scale.addOrUpdateTransientModifier(new AttributeModifier(GROWTH_ID, per * stacks,
			AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
	}

	private void fixSize(KitHost h, double maxHealth) {
		LivingEntity entity = h.entity();
		if (entity instanceof Slime slime && slime.getSize() != 1) {
			float health = entity.getHealth();
			slime.setSize(1, true);
			AttributeInstance max = entity.getAttribute(Attributes.MAX_HEALTH);
			if (max != null) max.setBaseValue(maxHealth);
			entity.setHealth(Math.min(health, (float) Math.max(1.0, maxHealth)));
		}
		AttributeInstance max = entity.getAttribute(Attributes.MAX_HEALTH);
		if (max != null && Math.abs(max.getBaseValue() - maxHealth) > 1e-6) max.setBaseValue(maxHealth);
	}

	private int spawnMorsel(KitHost h, Vec3 at, Vec3 velocity, int ticks) {
		CompoundTag item = new CompoundTag();
		item.putString("id", "minecraft:slime_ball");
		item.putInt("count", 1);
		CompoundTag nbt = new CompoundTag();
		nbt.put("Item", item);
		nbt.putShort("PickupDelay", (short) 0);
		nbt.putShort("Age", (short) 0);
		Entity e = Fx.summonHelper(h.level(), "minecraft:item", at, nbt);
		if (e == null) return -1;
		e.setDeltaMovement(velocity);
		Morsel m = new Morsel();
		m.id = e.getId();
		m.left = ticks;
		morsels.add(m);
		return m.id;
	}

	private int scatter(KitHost h, Vec3 center, int count, int ticks, Rng rng) {
		int born = 0;
		for (int i = 0; i < count; i++) {
			double a = i / (double) Math.max(1, count) * KitCore.TAU + rng.unit() * 0.8;
			double r = 1.8 + rng.unit() * 1.6;
			Vec3 flat = new Vec3(center.x + r * Math.cos(a), center.y, center.z + r * Math.sin(a));
			Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(flat.x, flat.y + 2.0, flat.z), 3.0, 6.0);
			Vec3 at = g != null ? g : flat;
			Vec3 spot = KitCore.up(at, 0.5);
			Vec3 v = new Vec3(Math.cos(a) * 0.22, 0.28, Math.sin(a) * 0.22);
			if (spawnMorsel(h, spot, v, ticks) >= 0) {
				born++;
				KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.4f).spread(0.2, 0.2, 0.2).count(6), spot, true);
				KitCore.sound(h.level(), "entity.slime.attack", spot, 1.8f, 1.3f);
			}
		}
		return born;
	}

	private int tickMorsels(KitHost h, Vec3 bossAt, double radius) {
		int eaten = 0;
		Iterator<Morsel> it = morsels.iterator();
		while (it.hasNext()) {
			Morsel m = it.next();
			Entity e = h.level().getEntity(m.id);
			if (e == null) {
				it.remove();
				continue;
			}
			Vec3 at = e.position();
			boolean close = KitCore.flatDist(bossAt, at) <= radius && Math.abs(at.y - bossAt.y) < 2.6;
			if (close) {
				Fx.discardHelper(h.level(), e);
				it.remove();
				eaten++;
				Vec3 up = KitCore.up(at, 0.5);
				KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.6f).spread(0.4, 0.5, 0.4).count(10), up, true);
				KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.2f).spread(0.3, 0.4, 0.3).count(6), up, false);
				KitCore.sound(h.level(), "entity.slime.squish", up, 2.4f, 1.2f);
			} else if (m.left <= 1) {
				Fx.discardHelper(h.level(), e);
				it.remove();
			} else {
				if (m.left % 14 == 0) {
					KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.2f).spread(0.15, 0.2, 0.15).count(3),
						KitCore.up(at, 0.35), false);
				}
				m.left--;
			}
		}
		return Math.min(5, eaten);
	}

	private void addStacks(KitHost h, int n) {
		int max = (int) h.values().ranged("devour.max_stacks", 5.0, 1.0, 10.0);
		stacks = Math.min(max, stacks + n);
	}

	private List<Integer> morselIds() {
		List<Integer> out = new ArrayList<>();
		for (Morsel m : morsels) out.add(m.id);
		return out;
	}

	@Override
	public void enter(KitHost h, int phase) {
		double maxHealth = h.values().ranged("slime.max_health", 20.0, 1.0, 1024.0);
		fixSize(h, maxHealth);
		h.entity().setHealth((float) maxHealth);
		introSound = new KitCore.Playing(ARRIVE);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 6.0, 12, KitCore.Look.of("minecraft:item_slime").count(2))
			.trail(KitCore.Look.dust(AIM_RGB, 1.2f)));
		KitCore.stage(h, new KitCore.Column(g, 7.0, 0.8, 8, 10,
			KitCore.Look.of("minecraft:item_slime").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 5.0, 5.0, 4, 40,
			KitCore.Look.of("minecraft:item_slime").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.5), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		tick++;
		double maxHealth = h.values().ranged("slime.max_health", 20.0, 1.0, 1024.0);
		if (summonIn > 0) summonIn--;
		resetIn--;
		if (resetIn <= 0) {
			resetIn = 20;
			fixSize(h, maxHealth);
		}
		Vec3 me = h.entity().position();
		double eatRadius = h.values().ranged("devour.eat_radius", 2.0, 0.6, 5.0);
		int eaten = tickMorsels(h, me, eatRadius);
		if (eaten > 0) addStacks(h, eaten);
		applyGrowth(h);
		if (tick % 4 == 0) {
			if (stacks > 0) {
				List<Vec3> pts = KitCore.ring(KitCore.up(me, 0.12), 1.1 + 0.22 * stacks, 16, tick * 0.08);
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.2f), pts, false);
			}
			KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(0.7, 0.1, 0.7).count(2),
				KitCore.up(me, 0.15), false);
		}
		if (!enraged && phase > 0) {
			enraged = true;
			secondWind = true;
		}
		if (introSound != null && !introSound.tick(h.level(), h.entity().getEyePosition())) introSound = null;
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		Rng rng = new Rng(tick + 17);
		KitCore.Debris.burst(h, "minecraft:slime_block", KitCore.up(g, 0.6), 8, 0.6, 0.3f, rng);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 0.6), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 7.0, 12, KitCore.Look.of("minecraft:item_slime").count(2))
			.trail(KitCore.Look.dust(AIM_RGB, 1.2f)));
		KitCore.stage(h, new KitCore.Column(g, 10.0, 0.8, 10, 12,
			KitCore.Look.of("minecraft:item_slime").spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 6.0, 6.0, 5, 60,
			KitCore.Look.of("minecraft:item_slime").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.5), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		for (Morsel m : new ArrayList<>(morsels)) {
			Entity e = h.level().getEntity(m.id);
			if (e != null) Fx.discardHelper(h.level(), e);
		}
		morsels.clear();
		AttributeInstance scale = h.entity().getAttribute(Attributes.SCALE);
		if (scale != null) scale.removeModifier(GROWTH_ID);
		appliedStacks = 0;
		stacks = 0;
		summonIn = 0;
		resetIn = 0;
		secondWind = false;
		enraged = false;
		introSound = null;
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
		double roll = h.rng().unit();
		int choice;
		if (phase == 0) {
			if (roll < 0.40) choice = 0;
			else if (roll < 0.68) choice = 1;
			else choice = 2;
		} else if (!low) {
			if (roll < 0.34) choice = 0;
			else if (roll < 0.58) choice = 1;
			else if (roll < 0.80) choice = 2;
			else choice = 3;
		} else if (roll < 0.24) choice = 0;
		else if (roll < 0.40) choice = 1;
		else if (roll < 0.58) choice = 2;
		else if (roll < 0.74) choice = 3;
		else choice = 4;
		int brood = (int) h.values().ranged("split.count", 3.0, 0.0, 8.0);
		int cooldown = (int) Math.round(h.values().ranged("split.cooldown_seconds", 15.0, 3.0, 120.0) * 20.0);
		boolean splitReady = phase > 0 && brood > 0 && summonIn <= 0 && h.adds().isEmpty();
		if (choice == 4 && (!low || !splitReady)) {
			choice = low && !splitReady ? 0 : phase > 0 ? 3 : 2;
		}
		if (choice == 4) summonIn = cooldown;
		KitAttack attack = startMove(choice, h, h.rng(), focus, low, brood);
		if (attack != null) return attack;
		int[] fallbacks = phase == 0 ? new int[] {0, 2, 1} : new int[] {0, 3, 2, 1};
		for (int fb : fallbacks) {
			if (fb == choice) continue;
			KitAttack a = startMove(fb, h, h.rng(), focus, low, brood);
			if (a != null) return a;
		}
		return null;
	}

	private KitAttack startMove(int choice, KitHost h, Rng rng, LivingEntity focus, boolean low, int brood) {
		return switch (choice) {
			case 0 -> BodySlam.start(this, h, rng, focus, low);
			case 1 -> AbsorbPull.start(this, h, rng, focus);
			case 2 -> Mire.start(this, h, rng, focus, low);
			case 3 -> SlimeWave.start(this, h, rng, focus);
			case 4 -> brood == 0 ? null : Split.start(h, rng, brood);
			default -> null;
		};
	}

	static final class SecondWind implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 at;
		int t;

		static SecondWind start(KitHost h) {
			SecondWind a = new SecondWind();
			a.at = ground(h, h.entity().position());
			a.voices.play(KitCore.up(a.at, 0.8), TURN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			t++;
			at = ground(h, h.entity().position());
			if (t == 1) {
				KitCore.stage(h, new KitCore.Vortex(KitCore.up(at, 0.2), 7.0, 3.0, 24, 6, true,
					KitCore.Look.dust(LOCKED_RGB, 1.4f).count(2)));
			}
			if (t < 24 && t % 3 == 0) {
				double k = t / 24.0;
				List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.14), 6.0 * (1.0 - k) + 0.6, 22, t * 0.2);
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.5f), pts, true);
				KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.2f).spread(1.0, 0.3, 1.0).count(4),
					KitCore.up(at, 0.5), false);
			}
			if (t == 25) {
				KitCore.stage(h, new KitCore.Shockwave(at, 7.5, 10, KitCore.Look.of("minecraft:item_slime").count(2))
					.trail(KitCore.Look.dust(AIM_RGB, 1.2f)));
				KitCore.blast(h, KitCore.up(at, 0.6), TURN_BLAST);
				KitCore.sound(h.level(), "block.slime_block.break", KitCore.up(at, 0.4), 3.4f, 0.55f);
				voices.play(KitCore.up(at, 0.5), CRACK);
			}
			voices.tick(h.level());
			return t >= 44;
		}
	}

	static final class BodySlam implements KitAttack {
		final SlimeKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 center, leapFrom;
		double range, baseRadius, radius;
		float baseDamage, damage;
		int left, total, leapLeft, tail, tick, mode; // 0 aim,1 leap,2 tail
		boolean locked;

		private BodySlam(SlimeKit kit) { this.kit = kit; }

		static BodySlam start(SlimeKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			BodySlam a = new BodySlam(kit);
			a.focus = focus;
			a.range = v.ranged("body_slam.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.center = ground(h, target);
			a.left = KitCore.windup(rng, 18, 6, 0.25) + LOCK;
			a.total = a.left;
			a.baseRadius = v.ranged("body_slam.radius", 5.4, 2.0, 9.0);
			a.baseDamage = (float) v.ranged("body_slam.damage", 16.0, 0.0, 1000.0);
			a.radius = kit.widen(a.baseRadius);
			a.damage = (float) (a.baseDamage * kit.power(h));
			a.leapFrom = h.entity().position();
			a.voices.play(h.entity().getEyePosition(), SLAM_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) center = ground(h, target);
				}
				PALETTE.draw(h, circlePoints(center, radius, left, total), left);
				if (left % 3 == 0) {
					KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.2f).spread(radius * 0.4, 0.1, radius * 0.4).count(3),
						KitCore.up(center, 0.15), false);
				}
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.slime.attack", KitCore.up(center, 0.5), 2.8f, 1.1f);
				}
				left--;
				if (left == 0) {
					leapFrom = h.entity().position();
					leapLeft = 12;
					mode = 1;
					voices.play(KitCore.up(center, 0.5), SPRING);
				}
			} else if (mode == 1) {
				PALETTE.draw(h, circlePoints(center, radius, 1, Math.max(1, total)), 1);
				leapLeft--;
				double p = 1.0 - Math.max(0, leapLeft) / 12.0;
				Vec3 at = leapFrom.add(center.subtract(leapFrom).scale(p));
				at = new Vec3(at.x, at.y + Math.sin(p * Math.PI) * 4.5, at.z);
				h.entity().teleportTo(at.x, at.y, at.z);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(0.3, 0.2, 0.3).count(4), at, true);
				}
				if (leapLeft <= 0) {
					h.entity().teleportTo(center.x, center.y, center.z);
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.9, 0.4);
					KitCore.disc(h, center, radius, 3.2, blow, 0.55f);
					KitCore.blast(h, KitCore.up(center, 0.8), SLAM_BLAST);
					KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.0, 10, KitCore.Look.of("minecraft:item_slime").count(2))
						.trail(KitCore.Look.dust(AIM_RGB, 1.2f)));
					List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.0), radius * 0.6, 8, 0.0);
					KitCore.Spikes.erupt(h, "minecraft:slime_block", ring, 1.4f, 0.7f, 2, 14, 8, h.rng());
					KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(radius * 0.5, 0.5, radius * 0.5).speed(0.1).count(20),
						KitCore.up(center, 0.6), true);
					KitCore.sound(h.level(), "block.slime_block.break", KitCore.up(center, 0.4), 3.4f, 0.6f);
					KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(center, 0.3), 2.8f, 0.6f);
					voices.play(KitCore.up(center, 0.4), LAND);
					float frac = h.entity().getMaxHealth() <= 0 ? 0 : h.entity().getHealth() / h.entity().getMaxHealth();
					int n = 1 + (frac <= 0.5f ? 1 : 0) + (kit.stacks >= 3 ? 1 : 0);
					int ticks = (int) Math.round(h.values().ranged("devour.morsel_seconds", 12.0, 3.0, 60.0) * 20.0);
					kit.scatter(h, center, n, ticks, h.rng());
					mode = 2;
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

	static final class AbsorbPull implements KitAttack {
		final SlimeKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		double radius;
		int left, total, pullLeft, pullTotal, tail, tick, mode; // 0 swell,1 pull,2 tail
		boolean locked;

		private AbsorbPull(SlimeKit kit) { this.kit = kit; }

		static AbsorbPull start(SlimeKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			AbsorbPull a = new AbsorbPull(kit);
			a.center = ground(h, h.entity().position());
			double range = v.ranged("absorb_pull.range", 30.0, 4.0, 64.0);
			if (focus != null && KitCore.aimAt(h, focus, range) == null) return null;
			a.left = KitCore.windup(rng, 18, 6, 0.2) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("absorb_pull.radius", 11.0, 3.0, 16.0);
			a.pullTotal = Math.max(4, (int) Math.round(v.ranged("absorb_pull.pull_seconds", 0.8, 0.2, 3.0) * 20.0));
			a.voices.play(KitCore.up(a.center, 0.5), PULL_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				center = ground(h, h.entity().position());
				double k = 1.0 - left / (double) Math.max(1, total);
				List<Vec3> outer = KitCore.ring(KitCore.up(center, 0.12), radius, 40, left * 0.1);
				PALETTE.draw(h, outer, left);
				for (int j = 0; j < 3; j++) {
					double r = Math.max(0.5, radius * (1.0 - 0.28 * j) * (0.35 + 0.65 * k));
					List<Vec3> pts = KitCore.ring(KitCore.up(center, 0.15), r, 20, -left * (0.15 + 0.05 * j));
					KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.1f), pts, false);
				}
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "entity.slime.attack", KitCore.up(center, 0.6), 3.0f, 0.9f);
				}
				left--;
				if (left == 0) {
					mode = 1;
					pullLeft = pullTotal;
					KitCore.stage(h, new KitCore.Vortex(KitCore.up(center, 0.2), radius, 2.4, pullTotal + 2, 7, true,
						KitCore.Look.dust(LOCKED_RGB, 1.3f).count(2)));
					voices.play(KitCore.up(center, 0.5), INHALE);
				}
			} else if (mode == 1) {
				center = ground(h, h.entity().position());
				List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.12), radius, 36, pullLeft * 0.2);
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.5f), ring, true);
				for (LivingEntity e : KitCore.within(h, center, radius, 3.0)) {
					Vec3 at = e.position();
					double d = KitCore.flatDist(at, center);
					if (d < 1.2) continue;
					double[] dir = KitCore.flatDir(at, center);
					double k = 0.24 * (0.55 + 0.45 * Math.max(0.0, Math.min(1.0, 1.0 - d / radius)));
					e.push(dir[0] * k, 0.015, dir[1] * k);
					if (tick % 2 == 0) {
						List<Vec3> trail = KitCore.line(KitCore.up(at, 0.7),
							KitCore.up(KitCore.ahead(at, dir, 1.6), 0.7), 5);
						KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.1f), trail, false);
					}
				}
				for (int id : kit.morselIds()) {
					Entity e = h.level().getEntity(id);
					if (e == null) continue;
					Vec3 at = e.position();
					double d = KitCore.flatDist(at, center);
					if (d > radius || d < 0.6) continue;
					double[] dir = KitCore.flatDir(at, center);
					double k = 0.38 * (0.5 + 0.5 * Math.max(0.0, Math.min(1.0, 1.0 - d / radius)));
					e.push(dir[0] * k, 0.02, dir[1] * k);
				}
				if (tick % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(0.6, 0.4, 0.6).count(4),
						KitCore.up(center, 0.8), false);
				}
				pullLeft--;
				if (pullLeft <= 0) {
					mode = 2;
					tail = 5;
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

	static final class Mire implements KitAttack {
		final SlimeKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Patch {
			Vec3 at;
			double radius;
			int left, total, linger, tick;
			boolean burst;
		}
		final List<Patch> patches = new ArrayList<>();
		float damage;
		int duration, tick;

		private Mire(SlimeKit kit) { this.kit = kit; }

		static Mire start(SlimeKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Mire a = new Mire(kit);
			double range = v.ranged("mire.range", 28.0, 4.0, 64.0);
			double radius = v.ranged("mire.radius", 5.5, 1.5, 10.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			List<Vec3> spots = new ArrayList<>();
			spots.add(ground(h, first));
			if (enraged) {
				Vec3 other = null;
				for (ServerPlayer p : h.cx().fighters(range)) {
					if (KitCore.flatDist(p.position(), first) > radius * 1.7) {
						other = p.position();
						break;
					}
				}
				if (other == null) {
					double ang = rng.unit() * KitCore.TAU;
					other = new Vec3(first.x + 7.0 * Math.cos(ang), first.y, first.z + 7.0 * Math.sin(ang));
				}
				spots.add(ground(h, other));
			}
			for (int i = 0; i < spots.size(); i++) {
				Patch p = new Patch();
				p.at = spots.get(i);
				p.radius = radius;
				p.left = KitCore.windup(rng, 20, 6, 0.15) + LOCK + i * 12;
				p.total = p.left;
				a.patches.add(p);
				a.voices.play(p.at, MIRE_CALL);
			}
			a.damage = (float) v.ranged("mire.damage", 8.0, 0.0, 1000.0);
			a.duration = (int) Math.round(v.ranged("mire.seconds", 5.0, 1.0, 15.0) * 20.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			List<Integer> bursts = new ArrayList<>();
			for (int i = 0; i < patches.size(); i++) {
				Patch p = patches.get(i);
				if (!p.burst) {
					PALETTE.draw(h, circlePoints(p.at, p.radius, p.left, p.total), p.left);
					if (p.left <= 1) bursts.add(i);
					else p.left--;
				} else if (p.linger > 0) {
					if (p.tick % 2 == 0) {
						List<Vec3> pts = KitCore.ring(KitCore.up(p.at, 0.12), p.radius, 28, p.tick * 0.06);
						KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.3f), pts, true);
						List<Vec3> swirl = KitCore.ring(KitCore.up(p.at, 0.18), p.radius * 0.55, 14, -p.tick * 0.12);
						KitCore.draw(h, KitCore.Look.of("minecraft:item_slime"), swirl, false);
					}
					for (LivingEntity e : KitCore.within(h, p.at, p.radius, 3.0)) {
						KitCore.applyEffect(e, "minecraft:slowness", 60, 1);
					}
					if (p.tick % 18 == 0) {
						double a = rng.unit() * KitCore.TAU;
						KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(0.2, 0.1, 0.2).count(3),
							new Vec3(p.at.x + p.radius * 0.4 * Math.cos(a), p.at.y + 0.2, p.at.z + p.radius * 0.4 * Math.sin(a)), false);
					}
					p.tick++;
					p.linger--;
				}
			}
			for (int i : bursts) {
				Patch p = patches.get(i);
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.2, 0.1);
				KitCore.disc(h, p.at, p.radius, 3.0, blow, 0.5f);
				KitCore.blast(h, KitCore.up(p.at, 0.7), MIRE_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(p.at, p.radius + 1.5, 9, KitCore.Look.of("minecraft:item_slime").count(2))
					.trail(KitCore.Look.dust(AIM_RGB, 1.2f)));
				KitCore.sound(h.level(), "entity.generic.splash", KitCore.up(p.at, 0.4), 3.0f, 0.7f);
				KitCore.sound(h.level(), "block.slime_block.break", KitCore.up(p.at, 0.4), 2.8f, 0.65f);
				voices.play(p.at, MIRE_BURST);
				int ticks = (int) Math.round(h.values().ranged("devour.morsel_seconds", 12.0, 3.0, 60.0) * 20.0);
				kit.scatter(h, p.at, 1, ticks, rng);
				p.burst = true;
				p.linger = Math.max(1, duration);
				p.tick = 0;
			}
			voices.tick(h.level());
			for (Patch p : patches) if (!p.burst || p.linger > 0) return false;
			return true;
		}
	}

	static final class SlimeWave implements KitAttack {
		final SlimeKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 center;
		double[] dir;
		double range, radius, halfAngle;
		float damage;
		int left, tail;
		boolean locked, done;

		private SlimeWave(SlimeKit kit) { this.kit = kit; }

		static SlimeWave start(SlimeKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			SlimeWave a = new SlimeWave(kit);
			a.focus = focus;
			a.center = ground(h, h.entity().position());
			a.range = v.ranged("slime_wave.range", 28.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.dir = KitCore.flatDir(a.center, target);
			a.left = KitCore.windup(rng, 16, 6, 0.2) + LOCK;
			double base = v.ranged("slime_wave.radius", 5.5, 2.5, 12.0);
			a.radius = kit.widen(base);
			a.halfAngle = Math.toRadians(v.ranged("slime_wave.half_angle_degrees", 75.0, 20.0, 120.0));
			a.damage = (float) (v.ranged("slime_wave.damage", 12.0, 0.0, 1000.0) * kit.power(h));
			a.voices.play(KitCore.up(a.center, 0.5), WAVE_CALL);
			return a;
		}

		List<Vec3> arcPoints() {
			Vec3 g = KitCore.up(center, 0.12);
			List<Vec3> pts = new ArrayList<>(KitCore.wedge(g, dir, radius, halfAngle * 2.0, 28));
			pts.addAll(KitCore.arc(g, radius * 0.58, dir, halfAngle * 2.0, 12));
			return pts;
		}

		boolean inside(Vec3 at) {
			double dx = at.x - center.x, dz = at.z - center.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d > radius) return false;
			if (d < 0.05) return true;
			return ((dx * dir[0] + dz * dir[1]) / d) >= Math.cos(halfAngle);
		}

		@Override
		public boolean tick(KitHost h) {
			if (done) {
				tail--;
				voices.tick(h.level());
				return tail <= 0;
			}
			center = ground(h, h.entity().position());
			if (left > LOCK) {
				Vec3 target = KitCore.aimAt(h, focus, range);
				if (target != null) dir = KitCore.flatDir(center, target);
			}
			PALETTE.draw(h, arcPoints(), left);
			if (left % 3 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(radius * 0.35, 0.1, radius * 0.35).count(3),
					KitCore.up(center, 0.15), false);
			}
			if (left == LOCK && !locked) {
				locked = true;
				KitCore.sound(h.level(), "entity.slime.attack", KitCore.up(center, 0.5), 2.8f, 0.95f);
			}
			left--;
			if (left <= 0) {
				done = true;
				tail = 5;
				KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.1, 0.35);
				List<Integer> hitIds = new ArrayList<>();
				for (LivingEntity e : KitCore.within(h, center, radius, 3.0)) {
					Vec3 at = e.position();
					if (inside(at) && !hitIds.contains(e.getId())) {
						hitIds.add(e.getId());
						KitCore.land(h, e, center, blow);
					}
				}
				KitCore.stage(h, new KitCore.Slash(KitCore.up(center, 0.6), radius * 0.94, dir, halfAngle * 2.0, 8,
					KitCore.Look.of("minecraft:item_slime").spread(0.2, 0.2, 0.2).count(2), 2));
				KitCore.blast(h, KitCore.up(center, 0.7), WAVE_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.0, 9, KitCore.Look.of("minecraft:item_slime").count(2))
					.trail(KitCore.Look.dust(LOCKED_RGB, 1.3f)));
				KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(radius * 0.4, 0.4, radius * 0.4).speed(0.12).count(22),
					KitCore.up(center, 0.5), true);
				KitCore.sound(h.level(), "block.slime_block.break", KitCore.up(center, 0.4), 3.2f, 0.6f);
				voices.play(KitCore.up(center, 0.4), SNAP);
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Split implements KitAttack {
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		int left, total, count, after, tick;
		boolean locked, done;

		static Split start(KitHost h, Rng rng, int count) {
			Split a = new Split();
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 12, 4, 0.0) + LOCK;
			a.total = a.left;
			a.count = count;
			a.voices.play(KitCore.up(a.center, 0.5), SPLIT_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!done) {
				center = ground(h, h.entity().position());
				if (left > 0) {
					PALETTE.draw(h, circlePoints(center, 2.8, left, total), left);
					if (left == LOCK && !locked) {
						locked = true;
						KitCore.sound(h.level(), "entity.slime.squish", KitCore.up(center, 0.5), 2.8f, 0.85f);
					}
					left--;
					if (left == 0) {
						done = true;
						after = 8;
						List<Integer> ids = KitCore.summonAdds(h, "minecraft:slime", count, 2.8);
						for (int id : ids) {
							Entity e = h.level().getEntity(id);
							if (e instanceof Slime slime) slime.setSize(1, true);
							if (e != null) {
								Vec3 at = KitCore.up(e.position(), 0.4);
								KitCore.puff(h, KitCore.Look.of("minecraft:item_slime").spread(0.4, 0.4, 0.4).count(10), at, true);
							}
						}
						KitCore.stage(h, new KitCore.Shockwave(center, 4.5, 8, KitCore.Look.of("minecraft:item_slime").count(2))
							.trail(KitCore.Look.dust(AIM_RGB, 1.2f)));
						KitCore.sound(h.level(), "block.slime_block.break", KitCore.up(center, 0.4), 3.0f, 0.75f);
						voices.play(KitCore.up(center, 0.4), SPLIT_BURST);
					}
				}
			} else if (after > 0) after--;
			voices.tick(h.level());
			return done && after <= 0;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.slimePrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.slimeRite();
	}
}
