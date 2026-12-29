package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Rimebound Archer (rust/src/bosses/stray): Rime & Freeze plus its five moves. */
public final class StrayKit implements Kit {
	static final int AIM = 0x7FC8F8;
	static final int LOCKED = 0xEAF8FF;
	static final int LOCK = 7;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(AIM, 1.4f),
		KitCore.Look.dust(LOCKED, 1.8f), LOCK);

	static final KitCore.Look AIM_LOOK = KitCore.Look.dust(AIM, 1.1f);
	static final KitCore.Look AIM_LOOK_12 = KitCore.Look.dust(AIM, 1.2f);
	static final KitCore.Look AIM_LOOK_13 = KitCore.Look.dust(AIM, 1.3f);
	static final KitCore.Look AIM_LOOK_14 = KitCore.Look.dust(AIM, 1.4f);
	static final KitCore.Look LOCKED_LOOK_12 = KitCore.Look.dust(LOCKED, 1.2f);
	static final KitCore.Look LOCKED_LOOK_13 = KitCore.Look.dust(LOCKED, 1.3f);
	static final KitCore.Look LOCKED_LOOK_14 = KitCore.Look.dust(LOCKED, 1.4f);
	static final KitCore.Look LOCKED_LOOK_16 = KitCore.Look.dust(LOCKED, 1.6f);
	static final KitCore.Look LOCKED_LOOK_18 = KitCore.Look.dust(LOCKED, 1.8f);
	static final KitCore.Look LOCKED_LOOK_20 = KitCore.Look.dust(LOCKED, 2.0f);
	static final KitCore.Look LOCKED_LOOK_22 = KitCore.Look.dust(LOCKED, 2.2f);
	static final KitCore.Look SNOW = KitCore.Look.of("minecraft:snowflake");

	static final KitCore.Blast SNOW_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:block.snow.break",
		new Object[] {"minecraft:snowflake", 4}, new Object[] {"minecraft:large_smoke", 1});
	static final KitCore.Blast ICE_BLAST = new KitCore.Blast(3.2f, "minecraft:explosion", "minecraft:block.glass.break",
		new Object[] {"minecraft:snowflake", 4}, new Object[] {"minecraft:poof", 3},
		new Object[] {"minecraft:large_smoke", 1});
	static final KitCore.Blast SNAP_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter", "minecraft:block.glass.break",
		new Object[] {"minecraft:snowflake", 4}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast CRACK_BLAST = new KitCore.Blast(4.5f, "minecraft:explosion_emitter", "minecraft:block.glass.break",
		new Object[] {"minecraft:snowflake", 5}, new Object[] {"minecraft:large_smoke", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.stray.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.snow.place", 0.5f, 3.0f),
		KitCore.roll(4, "block.powder_snow.step", 0.9f, 2.5f, 6, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.stray.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.glass.break", 0.55f, 4.5f),
		KitCore.roll(2, "block.snow.break", 0.55f, 3.5f, 6, 3, -0.03f),
		KitCore.hit(22, "item.goat_horn.sound.3", 0.6f, 4.0f));

	static final KitCore.Note[] DRAW = KitCore.score(
		KitCore.hit(0, "item.crossbow.loading_start", 0.5f, 4.0f),
		KitCore.roll(0, "entity.skeleton.ambient", 0.75f, 2.0f, 3, 7, 0.06f),
		KitCore.roll(8, "block.powder_snow.step", 0.9f, 2.0f, 4, 4, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 3.0f));
	static final KitCore.Note[] REFIT = KitCore.score(
		KitCore.hit(0, "item.crossbow.loading_middle", 0.55f, 3.5f),
		KitCore.hit(4, "block.glass.place", 0.7f, 2.5f));
	static final KitCore.Note[] LOOSE = KitCore.score(
		KitCore.hit(0, "entity.arrow.shoot", 0.5f, 5.0f),
		KitCore.hit(0, "block.glass.break", 0.7f, 4.0f),
		KitCore.hit(1, "item.trident.throw", 0.6f, 3.5f));

	static final KitCore.Note[] CALL = KitCore.score(
		KitCore.hit(0, "entity.stray.ambient", 0.55f, 4.2f),
		KitCore.hit(0, "item.crossbow.loading_start", 0.5f, 3.5f),
		KitCore.roll(4, "block.snow.place", 0.5f, 3.0f, 5, 5, 0.1f),
		KitCore.hit(14, "item.goat_horn.sound.0", 0.55f, 3.0f));
	static final KitCore.Note[] ERUPT = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.55f, 5.0f),
		KitCore.hit(1, "entity.player.attack.sweep", 0.55f, 4.5f),
		KitCore.roll(0, "block.snow.break", 0.5f, 4.0f, 8, 2, 0.06f),
		KitCore.roll(2, "entity.stray.ambient", 0.6f, 3.0f, 2, 8, 0.08f));

	static final KitCore.Note[] RIME_CALL = KitCore.score(
		KitCore.hit(0, "entity.stray.ambient", 0.5f, 4.0f),
		KitCore.roll(0, "block.powder_snow.place", 0.5f, 3.0f, 6, 4, 0.05f),
		KitCore.hit(12, "item.goat_horn.sound.3", 0.55f, 3.0f));
	static final KitCore.Note[] RIME_BURST = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.5f, 5.0f),
		KitCore.hit(0, "block.snow.break", 0.55f, 4.0f),
		KitCore.roll(1, "entity.generic.explode", 0.8f, 3.0f, 2, 5, -0.1f),
		KitCore.roll(6, "block.powder_snow.step", 0.6f, 3.0f, 4, 5, -0.04f));

	static final KitCore.Note[] SNAP_CALL = KitCore.score(
		KitCore.hit(0, "entity.stray.hurt", 0.55f, 4.0f),
		KitCore.hit(0, "block.snow.place", 0.5f, 3.5f),
		KitCore.roll(3, "block.glass.place", 0.5f, 3.0f, 4, 3, 0.12f),
		KitCore.hit(10, "item.goat_horn.sound.6", 0.55f, 3.5f));
	static final KitCore.Note[] SNAP_BURST = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.65f, 4.0f),
		KitCore.roll(1, "block.snow.break", 0.5f, 4.0f, 5, 2, 0.08f));

	static final KitCore.Note[] GUARD_CALL = KitCore.score(
		KitCore.hit(0, "item.goat_horn.sound.5", 0.5f, 5.0f),
		KitCore.hit(0, "entity.stray.ambient", 0.55f, 4.0f),
		KitCore.roll(6, "block.snow.place", 0.5f, 3.0f, 6, 3, 0.07f),
		KitCore.roll(14, "entity.skeleton.ambient", 0.7f, 3.0f, 2, 6, 0.06f));
	static final KitCore.Note[] GUARD_ANSWER = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.6f, 4.0f),
		KitCore.hit(0, "entity.stray.ambient", 0.5f, 4.0f),
		KitCore.hit(1, "entity.generic.explode", 0.8f, 3.0f),
		KitCore.roll(3, "block.snow.break", 0.6f, 3.0f, 4, 2, 0.05f));

	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.stray.hurt", 0.5f, 5.0f),
		KitCore.roll(0, "block.powder_snow.place", 0.5f, 4.0f, 8, 3, 0.06f),
		KitCore.roll(4, "entity.wither_skeleton.ambient", 0.7f, 2.0f, 2, 6, 0.05f),
		KitCore.hit(24, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(27, "block.glass.break", 0.5f, 4.0f));
	static final KitCore.Note[] CRACK = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.6f, 4.0f),
		KitCore.roll(0, "block.glass.break", 0.5f, 4.0f, 5, 2, 0.1f),
		KitCore.roll(2, "block.snow.break", 0.55f, 4.0f, 5, 2, 0.05f));

	private final AddList adds = new AddList();
	private final List<FrostEvent> events = new ArrayList<>();
	private Frost frost;
	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private LivingEntity lastTarget;
	private double spin;
	private int watchTick;
	private boolean enraged;
	private boolean secondWind;
	private int summonIn;
	private boolean initialized;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public void init(KitHost h) {
		if (initialized) return;
		initialized = true;
		frost = new Frost(events);
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.LEATHER_HELMET, "Rimebound Hood", true);
		equip(e, EquipmentSlot.CHEST, Items.LEATHER_CHESTPLATE, "Rimebound Coat", true);
		equip(e, EquipmentSlot.LEGS, Items.LEATHER_LEGGINGS, "Rimebound Wraps", true);
		equip(e, EquipmentSlot.FEET, Items.LEATHER_BOOTS, "Rimebound Boots", true);
		equip(e, EquipmentSlot.MAINHAND, Items.BOW, "The Long Watch", true);
		equip(e, EquipmentSlot.OFFHAND, Items.TIPPED_ARROW, "Frosted Quiver", false);
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, net.minecraft.world.item.Item item, String name, boolean glint) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		if (glint) stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	@Override
	public void enter(KitHost h, int phase) {
		if (phase > 0) {
			enraged = true;
			h.setEnraged(true);
		}
		Vec3 feet = h.entity().position();
		Vec3 ground = KitCore.aimGround(h, feet);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.5), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(ground, 7.0, 14, SNOW.count(3)).trail(AIM_LOOK_13));
		KitCore.stage(h, new KitCore.Column(ground, 8.0, 0.7, 8, 12,
			SNOW.spread(0.2, 0.4, 0.2).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(ground, 0.0), 6.0, 6.0, 4, 50, SNOW.count(2)));
		KitCore.blast(h, KitCore.up(ground, 1.0), SNOW_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		watchTick++;
		if (summonIn > 0) summonIn--;
		adds.prune(h);
		frost.tick(h);
		if (!enraged && phase > 0) {
			enraged = true;
			secondWind = true;
			h.setEnraged(true);
		}
		ensurePieces(h);
		spin += enraged ? 0.2 : 0.11;
		if (watchTick % 2 == 0) placePieces(h);
		if (watchTick % 3 == 0) {
			Vec3 eyes = h.entity().getEyePosition();
			Vec3 at = h.entity().position();
			KitCore.puff(h, SNOW.spread(0.5, 0.8, 0.5).speed(0.02).count(3), eyes, false);
			KitCore.puff(h, AIM_LOOK.spread(0.9, 0.08, 0.9).count(3), KitCore.up(at, 0.15), false);
		}
		if (enraged && watchTick % 5 == 0) {
			KitCore.puff(h, LOCKED_LOOK_13.spread(0.6, 0.9, 0.6).count(4), h.entity().getEyePosition(), false);
		}
	}

	private void ensurePieces(KitHost h) {
		if (!pieces.isEmpty() || watchTick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		for (int i = 0; i < 3; i++) {
			KitCore.Pose pose = KitCore.Pose.blockCentred(0.14f, 0.62f, 0.14f)
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.32f))
				.turned(KitCore.quat(0.0f, 1.0f, 0.0f, i * 2.1f));
			KitCore.Prop prop = KitCore.spawnBlock(h, "minecraft:packed_ice", eyes, 0f, 0f, pose,
				KitCore.Style.glowing(LOCKED).glide(3));
			if (prop != null) pieces.add(prop);
		}
	}

	private void placePieces(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth();
		double height = h.entity().getBbHeight();
		double radius = width * 0.62;
		double lift = height * 0.72;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(watchTick * 0.11 + i * 1.7) * 0.08;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	private void setEnragedIfNeeded(KitHost h) {
		if (enraged && !h.enraged() && h.phase() > 0) h.setEnraged(true);
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		setEnragedIfNeeded(h);
		Rng rng = h.rng();
		if (secondWind) {
			secondWind = false;
			return new SecondWind();
		}
		Vec3 me = h.entity().position();
		LivingEntity target = KitCore.pickTarget(h, 40.0, lastTarget);
		if (target == null) return null;
		lastTarget = target;
		Vec3 targetAt = target.position();
		boolean canSee = KitCore.sight(h, h.entity().getEyePosition(), KitCore.up(targetAt, 1.2));
		boolean low = phase > 0;
		double roll = rng.unit();
		int choice;
		if (phase == 0) {
			if (roll < 0.42) choice = 0;
			else if (roll < 0.74) choice = 1;
			else choice = 2;
		} else if (!low) {
			if (roll < 0.38) choice = 0;
			else if (roll < 0.66) choice = 1;
			else if (roll < 0.92) choice = 2;
			else choice = 4;
		} else if (roll < 0.24) choice = 0;
		else if (roll < 0.44) choice = 1;
		else if (roll < 0.64) choice = 2;
		else if (roll < 0.84) choice = 3;
		else choice = 4;
		Values v = h.values();
		int guardCount = v.count("guard.count", 2, 0, 8);
		int guardCooldown = (int) Math.round(v.ranged("guard.cooldown_seconds", 15.0, 3.0, 120.0) * 20.0);
		boolean guardReady = phase > 0 && guardCount > 0 && summonIn <= 0 && h.adds().isEmpty();
		if (choice == 4 && !guardReady) choice = 2;
		if ((choice == 0 || choice == 1) && !canSee) choice = 2;
		if (choice == 3) {
			double snapRadius = v.ranged("snap.radius", 8.0, 2.0, 12.0);
			if (KitCore.flatDist(me, targetAt) > snapRadius + 1.5) choice = 2;
		}
		boolean enr = enraged || low;
		KitAttack attack = startMove(h, choice, rng, target, low, enr);
		if (attack != null) {
			if (choice == 4) summonIn = guardCooldown;
			return attack;
		}
		if (choice != 2) {
			attack = startMove(h, 2, rng, target, low, enr);
			if (attack != null) return attack;
		}
		return null;
	}

	private KitAttack startMove(KitHost h, int choice, Rng rng, LivingEntity target, boolean low, boolean enr) {
		return switch (choice) {
			case 0 -> FrostShot.start(h, rng, target, enr, events);
			case 1 -> IceBloom.start(h, rng, target, enr, events);
			case 2 -> RimeField.start(h, rng, target, enr, events);
			case 3 -> GlacialSnap.start(h, rng, events);
			case 4 -> LongWatch.start(h, rng, h.values().count("guard.count", 2, 0, 8), events);
			default -> null;
		};
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.4;
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 ground = KitCore.aimGround(h, feet);
		Rng rng = new Rng(watchTick + 7);
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			KitCore.Prop p = pieces.get(i);
			Vec3 from = p.position(h);
			if (from != null) {
				double a = i / (double) n * KitCore.TAU;
				KitCore.Debris.fling(h, "minecraft:packed_ice", from,
					new Vec3(Math.cos(a) * 0.1, 0.24, Math.sin(a) * 0.1), ground.y, 0.22f, rng);
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(ground, 1.0), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(ground, 7.0, 14, SNOW.count(3)).trail(AIM_LOOK_12));
		KitCore.stage(h, new KitCore.Column(ground, 12.0, 0.6, 10, 16,
			SNOW.spread(0.25, 0.4, 0.25).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(ground, 0.0), 7.0, 8.0, 6, 70, SNOW.count(2)));
		KitCore.blast(h, KitCore.up(ground, 1.0), SNOW_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		if (frost != null) frost.clean(h);
		adds.discard(h);
	}

	// ---- Rime & Freeze ----

	record FrostEvent(int entityId, int stacks, boolean field) {
	}

	static final class AddList {
		final List<Integer> ids = new ArrayList<>();

		void add(int id) {
			ids.add(id);
		}

		void prune(KitHost h) {
			ids.removeIf(id -> !KitCore.isAlive(h, id));
		}

		boolean hasAlive(KitHost h) {
			return ids.stream().anyMatch(id -> KitCore.isAlive(h, id));
		}

		void discard(KitHost h) {
			for (int id : new ArrayList<>(ids)) h.forgetAdd(id);
			ids.clear();
		}
	}

	static final class Frost {
		private final List<FrostEvent> events;
		private final Map<Integer, Chill> entries = new HashMap<>();
		private int clock;

		Frost(List<FrostEvent> events) {
			this.events = events;
		}

		static final class Chill {
			int cold;
			int decayIn;
			int frozen;
			int fieldTicks;
			int fieldSeen = Integer.MIN_VALUE / 2;
			int slowIn;
			boolean shown;
			Vec3 sampleAt;
			int sampleIn;
			boolean moving;
			int heatIn;
			boolean heat;
			final List<Object[]> cages = new ArrayList<>(); // {Prop, offset Vec3}
		}

		void addHit(int entityId, int stacks) {
			events.add(new FrostEvent(entityId, stacks, false));
		}

		void addField(int entityId) {
			events.add(new FrostEvent(entityId, 0, true));
		}

		void tick(KitHost h) {
			Values v = h.values();
			int max = v.count("chill.max_charges", 4, 1, 8);
			int decay = Math.max(1, (int) Math.round(v.ranged("chill.decay_seconds", 1.7, 0.2, 10.0) * 20.0));
			int movingDecay = Math.max(1, (int) Math.round(v.ranged("chill.moving_decay_seconds", 0.7, 0.1, 10.0) * 20.0));
			int heatDecay = Math.max(1, (int) Math.round(v.ranged("chill.heat_decay_seconds", 0.3, 0.05, 10.0) * 20.0));
			int freezeTicks = Math.max(1, (int) Math.round(v.ranged("chill.freeze_seconds", 1.4, 0.2, 5.0) * 20.0));
			int fieldGain = Math.max(1, (int) Math.round(v.ranged("chill.field_gain_seconds", 0.9, 0.1, 10.0) * 20.0));
			clock++;
			List<FrostEvent> drained = new ArrayList<>(events);
			events.clear();
			List<Integer> fresh = new ArrayList<>();
			for (FrostEvent ev : drained) {
				int id = ev.entityId();
				if (!entries.containsKey(id) && !fresh.contains(id)) fresh.add(id);
			}
			for (int id : fresh) {
				LivingEntity e = living(h, id);
				if (e == null || !e.isAlive()) continue;
				Chill c = new Chill();
				c.decayIn = decay;
				c.sampleAt = e.position();
				entries.put(id, c);
			}
			for (FrostEvent ev : drained) {
				Chill c = entries.get(ev.entityId());
				if (c == null) continue;
				if (!ev.field()) {
					if (c.frozen == 0) c.cold = Math.min(max, c.cold + ev.stacks());
					c.decayIn = decay;
				} else {
					c.fieldSeen = clock;
					if (c.frozen == 0) {
						c.fieldTicks++;
						if (c.fieldTicks >= fieldGain) {
							c.fieldTicks = 0;
							c.cold = Math.min(max, c.cold + 1);
						}
					}
					c.decayIn = decay;
				}
			}
			for (int id : new ArrayList<>(entries.keySet())) {
				tickOne(h, max, decay, movingDecay, heatDecay, freezeTicks, id);
			}
		}

		private LivingEntity living(KitHost h, int id) {
			net.minecraft.world.entity.Entity e = h.level().getEntity(id);
			return e instanceof LivingEntity le ? le : null;
		}

		private void tickOne(KitHost h, int max, int decay, int movingDecay, int heatDecay, int freezeTicks, int id) {
			LivingEntity e = living(h, id);
			if (e == null || !e.isAlive()) {
				clear(h, id);
				return;
			}
			Vec3 at = e.position();
			Chill c = entries.get(id);
			if (c == null) return;
			int cold = c.cold;
			int frozen = c.frozen;
			boolean shown = c.shown;
			if (shown && cold > 0 && !KitCore.hasEffect(e, "minecraft:slowness")) {
				clear(h, id);
				return;
			}
			if (frozen > 0) {
				int left = frozen - 1;
				if (left == 0) {
					thaw(h, id, e);
					return;
				}
				c.frozen = left;
				if (left % 2 == 0) {
					for (Object[] cage : c.cages) {
						KitCore.Prop prop = (KitCore.Prop) cage[0];
						Vec3 off = (Vec3) cage[1];
						prop.glide(h, KitCore.add(at, off.x, off.y, off.z));
					}
				}
				applySlow(e, 6, left + 12);
				if (left % 4 == 0) {
					KitCore.puff(h, SNOW.spread(0.5, 0.7, 0.5).count(3), KitCore.up(at, 0.9), false);
				}
				return;
			}
			c.sampleIn--;
			if (c.sampleIn <= 0) {
				c.sampleIn = 10;
				c.moving = KitCore.flatDist(at, c.sampleAt) > 1.4;
				c.sampleAt = at;
			}
			c.heatIn--;
			if (c.heatIn <= 0) {
				c.heatIn = 16;
				c.heat = KitCore.nearHeat(h, at);
			}
			boolean inField = clock - c.fieldSeen <= 2;
			if (!inField) {
				c.decayIn--;
			} else {
				c.decayIn = decay;
			}
			boolean decayNow = !inField && c.decayIn <= 0;
			if (decayNow) {
				c.cold = Math.max(0, c.cold - 1);
				c.decayIn = c.heat ? heatDecay : c.moving ? movingDecay : decay;
				cold = c.cold;
			}
			if (cold == 0) {
				clear(h, id);
				return;
			}
			if (cold >= max) {
				freeze(h, max, freezeTicks, e, id, at);
				return;
			}
			int amp = Math.max(0, Math.min(2, cold - 1));
			c.shown = true;
			c.slowIn--;
			boolean refresh = false;
			if (c.slowIn <= 0) {
				c.slowIn = 20;
				refresh = true;
			}
			boolean stale = !KitCore.hasEffect(e, "minecraft:slowness") || KitCore.effectAmp(e, "minecraft:slowness") != amp;
			if (refresh || stale) applySlow(e, amp, 80);
			List<Vec3> points = KitCore.ring(KitCore.up(at, 0.3 + 0.3 * cold), 0.8, cold * 2, clock * 0.16);
			KitCore.draw(h, SNOW, points, false);
			if (cold + 1 >= max) {
				List<Vec3> inner = KitCore.ring(KitCore.up(at, 0.2), 0.55, 6, -clock * 0.1);
				KitCore.draw(h, KitCore.Look.dust(LOCKED, 1.0f), inner, false);
			}
		}

		private void applySlow(LivingEntity e, int amp, int ticks) {
			var holder = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
				.get(net.minecraft.resources.Identifier.parse("minecraft:slowness")).orElse(null);
			if (holder != null) {
				e.addEffect(new MobEffectInstance(holder, Math.max(1, ticks), Math.max(0, amp), false, false, true));
			}
		}

		private void freeze(KitHost h, int max, int freezeTicks, LivingEntity e, int id, Vec3 at) {
			applySlow(e, 6, freezeTicks + 12);
			Chill c = entries.get(id);
			if (c == null) return;
			c.cages.clear();
			for (int i = 0; i < 6; i++) {
				double a = i / 6.0 * KitCore.TAU + h.rng().unit() * 0.3;
				Vec3 off = new Vec3(0.82 * Math.cos(a), 0.2 + (i % 2) * 0.78, 0.82 * Math.sin(a));
				KitCore.Pose pose = KitCore.Pose.blockCentred(0.16f, 1.05f, 0.16f)
					.turned(KitCore.quat(0.0f, 1.0f, 0.0f, (float) a));
				KitCore.Prop prop = KitCore.spawnBlock(h, "minecraft:blue_ice", KitCore.add(at, off.x, off.y, off.z),
					0f, 0f, pose, KitCore.Style.glowing(0xC8E8FF).glide(2));
				if (prop != null) c.cages.add(new Object[] {prop, off});
			}
			c.cold = max;
			c.frozen = freezeTicks;
			c.shown = true;
			c.slowIn = 20;
			Vec3 up = KitCore.up(at, 1.0);
			KitCore.sound(h.level(), "block.glass.break", up, 3.0f, 0.55f);
			KitCore.sound(h.level(), "entity.player.hurt_freeze", up, 2.5f, 0.7f);
			KitCore.puff(h, SNOW.spread(0.7, 0.9, 0.7).speed(0.15).count(26), up, false);
			KitCore.puff(h, LOCKED_LOOK_16.spread(0.6, 0.9, 0.6).count(14), up, false);
		}

		private void thaw(KitHost h, int id, LivingEntity e) {
			Chill c = entries.remove(id);
			if (c == null) return;
			for (Object[] cage : c.cages) ((KitCore.Prop) cage[0]).remove(h);
			c.cages.clear();
			KitCore.removeEffect(e, "minecraft:slowness");
			Vec3 at = e.position();
			KitCore.sound(h.level(), "block.glass.break", KitCore.up(at, 0.9), 1.8f, 1.7f);
			KitCore.puff(h, SNOW.spread(0.6, 0.8, 0.6).speed(0.1).count(18), KitCore.up(at, 0.9), false);
		}

		private void clear(KitHost h, int id) {
			Chill c = entries.remove(id);
			if (c == null) return;
			for (Object[] cage : c.cages) ((KitCore.Prop) cage[0]).remove(h);
			c.cages.clear();
			LivingEntity e = living(h, id);
			if (e != null) KitCore.removeEffect(e, "minecraft:slowness");
		}

		void clean(KitHost h) {
			for (Integer id : new ArrayList<>(entries.keySet())) {
				Chill c = entries.remove(id);
				if (c == null) continue;
				for (Object[] cage : c.cages) ((KitCore.Prop) cage[0]).remove(h);
				c.cages.clear();
				LivingEntity e = living(h, id);
				if (e != null) KitCore.removeEffect(e, "minecraft:slowness");
			}
		}
	}

	// ---- Attacks ----

	static final class FrostShot implements KitAttack {
		Vec3 from;
		double[] dir;
		double length;
		double half;
		double range;
		float damage;
		int left;
		int delay;
		int shotsLeft;
		LivingEntity focus;
		final List<Flying> flying = new ArrayList<>();
		final KitCore.Voices voices = new KitCore.Voices();
		List<FrostEvent> events;
		boolean lockedClicked;
		int tick;

		record Flying(KitCore.Prop prop, Vec3 from, double[] dir, double length, double at) {
		}

		static FrostShot start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, List<FrostEvent> events) {
			double range = h.values().ranged("glacial_shot.range", 40.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			Vec3 from = KitCore.aimGround(h, h.entity().position());
			double[] dir = KitCore.flatDir(from, target);
			double half = h.values().ranged("glacial_shot.width", 1.5, 0.4, 4.0) * 0.5;
			double length = KitCore.laneCover(h, from, dir, range, 2.4);
			if (length < 2.0) return null;
			boolean follow = enraged && rng.unit() < h.values().ranged("glacial_shot.follow_chance", 0.55, 0.0, 1.0);
			FrostShot a = new FrostShot();
			a.from = from;
			a.dir = dir;
			a.length = length;
			a.half = half;
			a.range = range;
			a.damage = (float) h.values().ranged("glacial_shot.damage", 14.0, 0.0, 1000.0);
			a.left = KitCore.windup(rng, 18, 6, 0.25) + LOCK;
			a.shotsLeft = follow ? 2 : 1;
			a.focus = focus;
			a.events = events;
			a.voices.play(h.entity().getEyePosition(), DRAW);
			return a;
		}

		static KitCore.Pose arrowPose(float scale) {
			return KitCore.Pose.sized(scale).turned(KitCore.quat(0.0f, 0.0f, 1.0f, (float) (-Math.PI / 4)));
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			for (int i = 0; i < flying.size(); i++) {
				Flying f = flying.get(i);
				double at = f.at + 2.8;
				if (at >= f.length) {
					if (f.prop != null) {
						List<int[]> kt = List.of(new int[] {10}, new int[] {6});
						List<KitCore.Pose> kp = List.of(arrowPose(1.8f), arrowPose(0.01f));
						KitCore.stageLater(h, 0, new KitCore.Keyframed(f.prop, kt, kp, 0));
					}
					KitCore.puff(h, SNOW.spread(0.4, 0.4, 0.4).count(8),
						KitCore.up(KitCore.ahead(f.from, f.dir, f.length), 1.0), false);
					flying.set(i, new Flying(null, f.from, f.dir, f.length, at));
				} else {
					if (f.prop != null) {
						Vec3 pos = KitCore.up(KitCore.ahead(f.from, f.dir, at), 1.0);
						f.prop.glide(h, pos, KitCore.yawOf(f.dir), 90.0f, true);
					}
					flying.set(i, new Flying(f.prop, f.from, f.dir, f.length, at));
				}
			}
			flying.removeIf(f -> f.prop == null);
			if (left > 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						dir = KitCore.flatDir(from, target);
						length = KitCore.laneCover(h, from, dir, range, 2.4);
					}
				}
				PALETTE.draw(h, KitCore.lanePoints(from, dir, length, half), left);
				if (tick % 3 == 0) {
					Vec3 at = KitCore.ahead(from, dir, (tick * 1.3) % Math.max(1.0, length));
					KitCore.puff(h, SNOW.count(2), KitCore.up(at, 0.4), false);
				}
				if (left == LOCK && !lockedClicked) {
					lockedClicked = true;
					KitCore.sound(h.level(), "block.glass.place", KitCore.up(from, 1.0), 2.6f, 1.7f);
				}
				left--;
				if (left == 0) {
					fire(h, h.rng());
					shotsLeft--;
					if (shotsLeft > 0) {
						delay = 8 + (int) (h.rng().unit() * 8.0);
						voices.play(h.entity().getEyePosition(), REFIT);
					}
				}
			} else if (delay > 0) {
				delay--;
				if (delay == 0) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) {
						dir = KitCore.flatDir(from, target);
						length = KitCore.laneCover(h, from, dir, range, 2.4);
					}
					left = KitCore.windup(h.rng(), 11, 4, 0.3) + LOCK;
					lockedClicked = false;
				}
			}
			voices.tick(h.level());
			return left <= 0 && delay <= 0 && shotsLeft == 0 && flying.isEmpty();
		}

		private void fire(KitHost h, Rng rng) {
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.5, 0.2);
			List<LivingEntity> struck = KitCore.lane(h, from, dir, length, half, 2.6, blow);
			for (LivingEntity e : struck) events.add(new FrostEvent(e.getId(), 1, false));
			KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:arrow", KitCore.up(from, 1.0),
				KitCore.yawOf(dir), 90.0f, arrowPose(1.8f), KitCore.Style.glowing(LOCKED).glide(2));
			flying.add(new Flying(prop, from, dir, length, 0.0));
			voices.play(from, LOOSE);
			Vec3 tip = KitCore.ahead(from, dir, length);
			KitCore.stage(h, new KitCore.Shockwave(from, 1.0, 6, SNOW.count(2)));
			KitCore.puff(h, LOCKED_LOOK_16.spread(0.3, 0.3, 0.3).count(10), KitCore.up(tip, 1.0), true);
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Flying f : flying) if (f.prop != null) f.prop.remove(h);
			flying.clear();
		}
	}

	static final class IceBloom implements KitAttack {
		Vec3 at;
		double range;
		LivingEntity focus;
		double coreRadius;
		double spokeLength;
		double half;
		float damage;
		int spokes;
		int left;
		boolean locked;
		boolean erupted;
		int tail;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<FrostEvent> events;
		final Rng rng;

		IceBloom(Rng rng, List<FrostEvent> events) {
			this.rng = rng;
			this.events = events;
		}

		static IceBloom start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, List<FrostEvent> events) {
			IceBloom a = new IceBloom(rng, events);
			a.range = h.values().ranged("ice_bloom.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.at = KitCore.aimGround(h, target);
			a.left = KitCore.windup(rng, 20, 6, 0.25) + LOCK;
			a.focus = focus;
			a.voices.play(KitCore.up(a.at, 0.5), CALL);
			a.coreRadius = h.values().ranged("ice_bloom.core_radius", 2.0, 0.8, 5.0);
			a.spokeLength = h.values().ranged("ice_bloom.spoke_length", 7.5, 3.0, 14.0);
			a.half = h.values().ranged("ice_bloom.spoke_width", 2.2, 0.6, 5.0) * 0.5;
			a.damage = (float) h.values().ranged("ice_bloom.damage", 12.0, 0.0, 1000.0);
			a.spokes = enraged ? 8 : 4;
			a.tail = 8;
			return a;
		}

		List<double[]> dirs() {
			int n = Math.max(4, spokes);
			List<double[]> out = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				double a = i / (double) n * KitCore.TAU + Math.PI / 4.0;
				out.add(new double[] {Math.cos(a), Math.sin(a)});
			}
			return out;
		}

		double spokeReach(KitHost h, double[] dir) {
			return Math.max(1.5, KitCore.laneCover(h, at, dir, spokeLength, 2.0));
		}

		@Override
		public boolean tick(KitHost h) {
			if (erupted) {
				tail--;
				voices.tick(h.level());
				return tail <= 0;
			}
			if (left > 0) {
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) at = KitCore.aimGround(h, target);
				}
				List<Vec3> pts = new ArrayList<>(new KitCore.Mark(at, coreRadius, Math.max(1, left), 0).points());
				List<double[]> dirs = dirs();
				List<Double> reaches = new ArrayList<>();
				for (double[] d : dirs) {
					double len = spokeReach(h, d);
					reaches.add(len);
					pts.addAll(KitCore.lanePoints(at, d, len, half));
				}
				PALETTE.draw(h, pts, left);
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "block.glass.place", KitCore.up(at, 1.0), 2.6f, 1.5f);
				}
				left--;
				if (left == 0) {
					erupt(h, dirs, reaches);
					erupted = true;
					tail = 8;
				}
			}
			voices.tick(h.level());
			return false;
		}

		private void erupt(KitHost h, List<double[]> dirs, List<Double> reaches) {
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.45, 0.55);
			List<Integer> hitIds = new ArrayList<>();
			for (LivingEntity e : KitCore.within(h, at, spokeLength, 3.2)) {
				Vec3 p = e.position();
				double d = KitCore.flatDist(p, at);
				boolean inside = d <= coreRadius;
				if (!inside) {
					for (int i = 0; i < dirs.size(); i++) {
						double[] dir = dirs.get(i);
						double len = reaches.get(i);
						double dx = p.x - at.x, dz = p.z - at.z;
						double along = dx * dir[0] + dz * dir[1];
						double across = Math.abs(dz * dir[0] - dx * dir[1]);
						if (along >= 0 && along <= len && across <= half) {
							inside = true;
							break;
						}
					}
				}
				if (inside && !hitIds.contains(e.getId())) {
					hitIds.add(e.getId());
					KitCore.land(h, e, at, blow);
					events.add(new FrostEvent(e.getId(), 1, false));
				}
			}
			for (int i = 0; i < dirs.size(); i++) {
				double[] dir = dirs.get(i);
				double len = reaches.get(i);
				List<Vec3> points = new ArrayList<>();
				for (double d = 1.2; d <= len; d += 1.1) points.add(KitCore.ahead(at, dir, d));
				if (!points.isEmpty()) {
					KitCore.Spikes.erupt(h, "minecraft:packed_ice", points, 2.2f, 0.7f, 2, 16, 8, rng);
				}
			}
			KitCore.stage(h, new KitCore.Shockwave(at, coreRadius + 2.5, 10, SNOW.count(3)).trail(AIM_LOOK_12));
			KitCore.puff(h, SNOW.spread(coreRadius * 0.8, 0.6, coreRadius * 0.8).speed(0.12).count(24),
				KitCore.up(at, 0.6), true);
			KitCore.sound(h.level(), "block.glass.break", KitCore.up(at, 0.6), 3.0f, 0.8f);
			voices.play(at, ERUPT);
		}
	}

	static final class RimeField implements KitAttack {
		static final class Field {
			Vec3 at;
			double radius;
			KitCore.Mark mark;
			boolean burst;
			int linger;
			int tick;
		}

		final List<Field> fields = new ArrayList<>();
		float damage;
		int duration;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<FrostEvent> events;
		final Rng rng;
		int tick;

		RimeField(Rng rng, List<FrostEvent> events) {
			this.rng = rng;
			this.events = events;
		}

		static RimeField start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, List<FrostEvent> events) {
			RimeField a = new RimeField(rng, events);
			double range = h.values().ranged("rime.range", 28.0, 4.0, 64.0);
			double radius = h.values().ranged("rime.radius", 5.5, 1.5, 10.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			List<Vec3> spots = new ArrayList<>();
			spots.add(KitCore.aimGround(h, first));
			if (enraged) {
				Vec3 other = null;
				for (net.minecraft.server.level.ServerPlayer p : h.cx().fighters(range)) {
					if (KitCore.flatDist(p.position(), first) > radius * 1.6) {
						other = p.position();
						break;
					}
				}
				if (other == null) {
					double ang = rng.unit() * KitCore.TAU;
					other = new Vec3(first.x + 7.5 * Math.cos(ang), first.y, first.z + 7.5 * Math.sin(ang));
				}
				spots.add(KitCore.aimGround(h, other));
			}
			for (int i = 0; i < spots.size(); i++) {
				Vec3 at = spots.get(i);
				int wind = KitCore.windup(rng, 22, 6, 0.15) + LOCK + i * 10;
				a.voices.play(at, RIME_CALL);
				Field f = new Field();
				f.at = at;
				f.radius = radius;
				f.mark = new KitCore.Mark(at, radius, wind, 0);
				a.fields.add(f);
			}
			a.duration = (int) Math.round(h.values().ranged("rime.seconds", 4.5, 0.5, 15.0) * 20.0);
			a.damage = (float) h.values().ranged("rime.damage", 9.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			List<Integer> bursts = new ArrayList<>();
			for (int index = 0; index < fields.size(); index++) {
				Field f = fields.get(index);
				if (f.burst) {
					if (f.linger > 0) {
						Vec3 at = f.at;
						double radius = f.radius;
						if (f.tick % 2 == 0) {
							double phase = f.tick * 0.08;
							List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.14), radius, 30, phase);
							PALETTE.draw(h, pts, 0);
							List<Vec3> inner = KitCore.ring(KitCore.up(at, 0.14),
								radius * (0.35 + 0.55 * (1.0 - f.linger / (double) Math.max(1, duration))), 16, -phase);
							KitCore.draw(h, AIM_LOOK, inner, false);
						}
						for (LivingEntity e : KitCore.within(h, at, radius, 3.0)) {
							events.add(new FrostEvent(e.getId(), 0, true));
						}
						if (f.tick % 6 == 0 && f.tick < 26) {
							double a = rng.unit() * KitCore.TAU;
							Vec3 pt = new Vec3(at.x + radius * 0.7 * Math.cos(a), at.y + 0.15,
								at.z + radius * 0.7 * Math.sin(a));
							KitCore.puff(h, SNOW.spread(0.4, 0.05, 0.4).count(4), pt, false);
						}
						if (f.tick == 10 || f.tick % 24 == 0) {
							KitCore.sound(h.level(), "block.powder_snow.step", KitCore.up(at, 0.3), 1.6f, 0.6f);
						}
						f.linger--;
						f.tick++;
					}
				} else {
					List<KitCore.Mark> one = new ArrayList<>();
					one.add(f.mark);
					List<KitCore.Mark> landed = KitCore.tickMarks(h, PALETTE, one);
					if (!one.isEmpty()) f.mark = one.get(0);
					if (!landed.isEmpty()) bursts.add(index);
					else if (f.mark.left % 5 == 0) {
						Vec3 at = f.at;
						List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.2), f.radius * 0.3, 8, tick * 0.1);
						KitCore.draw(h, SNOW, pts, false);
					}
				}
			}
			for (int index : bursts) burst(h, index);
			voices.tick(h.level());
			for (Field f : fields) if (!f.burst || f.linger > 0) return false;
			return true;
		}

		private void burst(KitHost h, int index) {
			Field f = fields.get(index);
			Vec3 at = f.at;
			double radius = f.radius;
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.6, 0.4);
			for (LivingEntity e : KitCore.disc(h, at, radius, 4.0, blow, 0.5f)) {
				events.add(new FrostEvent(e.getId(), 1, false));
			}
			KitCore.blast(h, KitCore.up(at, 1.0), ICE_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(at, radius + 1.5, 10, SNOW.count(2)).trail(AIM_LOOK_14));
			KitCore.stage(h, new KitCore.Column(at, 7.0, radius * 0.55, 6, 12,
				SNOW.spread(0.6, 0.3, 0.6).count(2)));
			List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.2), radius * 0.6, 7, 0.0);
			KitCore.Spikes.erupt(h, "minecraft:blue_ice", ring, 1.9f, 0.6f, 2, 16, 9, rng);
			KitCore.puff(h, LOCKED_LOOK_22.spread(radius * 0.6, 0.8, radius * 0.6).count(26),
				KitCore.up(at, 1.0), true);
			voices.play(at, RIME_BURST);
			f.burst = true;
			f.linger = duration;
			f.tick = 0;
		}
	}

	static final class GlacialSnap implements KitAttack {
		Vec3 center;
		int left;
		int total;
		boolean locked;
		double radius;
		float damage;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<FrostEvent> events;
		final Rng rng;
		boolean done;
		int after;

		GlacialSnap(Rng rng, List<FrostEvent> events) {
			this.rng = rng;
			this.events = events;
		}

		static GlacialSnap start(KitHost h, Rng rng, List<FrostEvent> events) {
			GlacialSnap a = new GlacialSnap(rng, events);
			a.center = KitCore.aimGround(h, h.entity().position());
			a.radius = h.values().ranged("snap.radius", 8.0, 2.0, 12.0);
			a.voices.play(a.center, SNAP_CALL);
			a.left = KitCore.windup(rng, 13, 5, 0.25) + LOCK;
			a.total = a.left;
			a.damage = (float) h.values().ranged("snap.damage", 10.0, 0.0, 1000.0);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (!done) {
				if (left > 0) {
					center = KitCore.aimGround(h, h.entity().position());
					List<Vec3> pts = KitCore.ring(KitCore.up(center, 0.16), radius, 30, left * 0.12);
					List<Vec3> inner = KitCore.ring(KitCore.up(center, 0.16),
						radius * (1.0 - left / (double) Math.max(1, total)), 12, 0.0);
					PALETTE.draw(h, pts, left);
					if (left > 1) PALETTE.draw(h, inner, left);
					if (left == LOCK && !locked) {
						locked = true;
						KitCore.sound(h.level(), "block.glass.place", KitCore.up(center, 0.5), 2.6f, 1.7f);
					}
					left--;
					if (left == 0) {
						done = true;
						KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.6, 0.55);
						for (LivingEntity e : KitCore.disc(h, center, radius, 3.5, blow, 0.6f)) {
							events.add(new FrostEvent(e.getId(), 1, false));
						}
						List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.0), radius * 0.72, 10, 0.0);
						KitCore.Spikes.erupt(h, "minecraft:packed_ice", ring, 2.4f, 0.7f, 2, 16, 9, rng);
						KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.5, 10, SNOW.count(2)).trail(AIM_LOOK_13));
						KitCore.blast(h, KitCore.up(center, 1.0), SNAP_BLAST);
						KitCore.puff(h, LOCKED_LOOK_20.spread(radius * 0.5, 1.0, radius * 0.5).count(30),
							KitCore.up(center, 1.0), true);
						voices.play(center, SNAP_BURST);
						after = 6;
					}
				}
			} else if (after > 0) {
				after--;
			}
			voices.tick(h.level());
			return done && after <= 0;
		}
	}

	static final class LongWatch implements KitAttack {
		int left;
		int total;
		int count;
		final List<FrostEvent> events;
		Vec3 center;
		final KitCore.Voices voices = new KitCore.Voices();
		boolean done;
		int after;
		final Rng rng;

		LongWatch(Rng rng, List<FrostEvent> events) {
			this.rng = rng;
			this.events = events;
		}

		static LongWatch start(KitHost h, Rng rng, int count, List<FrostEvent> events) {
			LongWatch a = new LongWatch(rng, events);
			a.center = KitCore.aimGround(h, h.entity().position());
			a.left = KitCore.windup(rng, 17, 5, 0.0) + LOCK;
			a.total = a.left;
			a.count = count;
			a.voices.play(h.entity().getEyePosition(), GUARD_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			center = KitCore.aimGround(h, h.entity().position());
			if (!done) {
				if (left > 0) {
					double grow = 1.0 - left / (double) Math.max(1, total);
					List<Vec3> pts = KitCore.ring(KitCore.up(center, 0.2), 1.5 + 2.5 * grow, 18, left * 0.15);
					PALETTE.draw(h, pts, left);
					if (left == LOCK) {
						KitCore.sound(h.level(), "block.glass.place", KitCore.up(center, 1.0), 2.6f, 1.6f);
					}
					left--;
					if (left == 0) {
						done = true;
						List<Integer> ids = KitCore.summonAdds(h, "minecraft:stray", count, 3.5);
						voices.play(KitCore.up(center, 1.0), GUARD_ANSWER);
						KitCore.stage(h, new KitCore.Vortex(KitCore.up(center, 0.3), 5.0, 3.0, 26, 5, true,
							SNOW.count(2)));
						KitCore.stage(h, new KitCore.Shockwave(center, 6.5, 12, SNOW.count(3)).trail(AIM_LOOK_12));
						KitCore.stage(h, new KitCore.Column(center, 8.0, 0.8, 6, 8,
							SNOW.spread(0.25, 0.4, 0.25).count(3)));
						KitCore.stage(h, new KitCore.Rain(KitCore.up(center, 0.0), 6.0, 5.0, 4, 40,
							SNOW.count(2)));
						for (int id : ids) {
							net.minecraft.world.entity.Entity e = h.level().getEntity(id);
							if (e != null) {
								KitCore.puff(h, SNOW.spread(0.5, 0.8, 0.5).speed(0.1).count(20),
									KitCore.up(e.position(), 0.8), true);
							}
						}
						after = 10;
					}
				}
			} else if (after > 0) {
				after--;
			}
			voices.tick(h.level());
			return done && after <= 0;
		}
	}

	final class SecondWind implements KitAttack {
		Vec3 at;
		int t;
		final KitCore.Voices voices = new KitCore.Voices();

		SecondWind() {
			at = null;
		}

		@Override
		public boolean tick(KitHost h) {
			t++;
			at = KitCore.aimGround(h, h.entity().position());
			if (t == 1) {
				voices.play(KitCore.up(at, 1.2), TURN);
				KitCore.stage(h, new KitCore.Vortex(KitCore.up(at, 0.2), 7.0, 4.5, 30, 6, true, SNOW.count(2)));
				KitCore.stage(h, new KitCore.Column(at, 10.0, 0.7, 12, 16,
					SNOW.spread(0.2, 0.4, 0.2).count(3)));
			}
			if (t < 26 && t % 3 == 0) {
				double k = t / 26.0;
				List<Vec3> pts = KitCore.ring(KitCore.up(at, 0.2), 6.5 * (1.0 - k) + 0.6, 22, t * 0.2);
				PALETTE.draw(h, pts, 1);
				KitCore.puff(h, LOCKED_LOOK_14.spread(1.2, 0.5, 1.2).count(6), KitCore.up(at, 1.2), false);
			}
			if (t == 27) {
				List<Vec3> ring = KitCore.ring(KitCore.up(at, 0.0), 3.4, 9, 0.0);
				KitCore.Spikes.erupt(h, "minecraft:blue_ice", ring, 2.6f, 0.7f, 2, 30, 10, h.rng());
				KitCore.stage(h, new KitCore.Shockwave(at, 8.0, 12, SNOW.count(3)).trail(AIM_LOOK_13));
				KitCore.blast(h, KitCore.up(at, 1.0), CRACK_BLAST);
				voices.play(KitCore.up(at, 1.0), CRACK);
				KitCore.sound(h.level(), "entity.player.hurt_freeze", KitCore.up(at, 1.2), 2.5f, 0.6f);
			}
			voices.tick(h.level());
			return t >= 46;
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.strayPrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.strayRite();
	}

}
