package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.bespoke.BespokeFx.Voices;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Pose;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Prop;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Style;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

/** The Bonewright / The Bonewright Ascendant: exact port of {@code rust/src/bosses/skeleton/**}. */
public final class SkeletonBoss implements BossBrain {
	private static final String NAME = "skeleton";
	private static final double REACH = 40.0;
	private static final String VOICE = "minecraft:entity.skeleton.ambient";
	private static final int FIRST_COOLDOWN = 50;
	private static final int LOCK = 7;
	private static final int GLOW = 0xBFD3E6;
	private static final int STUCK_GLOW = 0x8FB2D9;
	private static final Look AIM = BespokeFx.dust(0x9FB4C7, 1.3f);
	private static final Look LOCKED = BespokeFx.dust(0xF2F7FF, 1.6f);

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "The Bonewright", "white", 35.0, null,
			"The Watch Ends|The bow is still. I can put it down at last.",
			"", "", "gray", 2.11,
			"Still on Watch|The Rift will not let me rest, so I keep my watch. You will not pass it either."),
		new Phases.PhaseSpec("phase_2", "The Bonewright Ascendant", "yellow", 65.0, 7.0,
			"The Watch Is Kept|Then let the quiver empty. I have held the line long enough.",
			"The Rift Opens", "The Bonewright Ascendant", "gray", 2.11,
			"The Rift splits wide, and every arrow of every watch it ever kept answers the call."));

	private static final Item[] ARMOR_ITEMS = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE,
		Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
		EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final String[] BREAK_LINES = {
		"The helm breaks. It was borrowed from another dead man.",
		"The chestplate splits. There is no heart left to wound.",
		"The leggings fail. The dead do not need them to stand guard.",
		"The boots crumble. I will not leave my post."
	};

	private static final Note[] CUE_VOLLEY = BespokeFx.score(
		BespokeFx.hit(0, "entity.skeleton.ambient", 0.6f, 3.5f),
		BespokeFx.hit(0, "item.crossbow.loading_start", 0.65f, 2.5f),
		BespokeFx.roll(4, "item.crossbow.loading_middle", 0.65f, 2.5f, 2, 4, 0.05f),
		BespokeFx.hit(12, "entity.skeleton.shoot", 0.7f, 3.0f));
	private static final Note[] LOOSE_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.shoot", 0.9f, 3.0f),
		BespokeFx.roll(1, "entity.arrow.shoot", 1.0f, 2.5f, 3, 2, 0.04f));
	private static final Note[] LAND_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.hit", 0.7f, 2.5f),
		BespokeFx.hit(0, "block.bone_block.break", 0.6f, 1.6f));
	private static final Note[] CUE_SHOT = BespokeFx.score(
		BespokeFx.hit(0, "entity.skeleton.ambient", 0.6f, 3.5f),
		BespokeFx.roll(0, "item.crossbow.loading_start", 0.65f, 2.5f, 2, 5, 0.05f),
		BespokeFx.hit(8, "entity.skeleton.shoot", 0.7f, 3.0f));
	private static final Note[] FIRE_SHOT = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.shoot", 0.85f, 3.5f),
		BespokeFx.hit(0, "entity.skeleton.shoot", 0.8f, 3.0f),
		BespokeFx.roll(2, "item.trident.riptide_1", 0.7f, 2.0f, 2, 4, 0.08f));
	private static final Note[] CUE_KNOCK = BespokeFx.score(
		BespokeFx.hit(0, "entity.skeleton.ambient", 0.55f, 3.5f),
		BespokeFx.roll(0, "item.crossbow.loading_middle", 0.6f, 2.5f, 2, 4, 0.05f),
		BespokeFx.hit(8, "entity.skeleton.hurt", 0.65f, 3.0f));
	private static final Note[] FIRE_KNOCK = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.shoot", 0.7f, 3.5f),
		BespokeFx.hit(0, "item.trident.throw", 0.75f, 3.0f),
		BespokeFx.hit(2, "entity.player.attack.knockback", 0.7f, 2.5f));
	private static final Note[] CUE_WHEEL = BespokeFx.score(
		BespokeFx.hit(0, "entity.skeleton.ambient", 0.55f, 3.5f),
		BespokeFx.roll(0, "item.crossbow.loading_start", 0.6f, 2.5f, 3, 5, 0.04f),
		BespokeFx.hit(14, "item.goat_horn.sound.6", 0.6f, 3.5f));
	private static final Note[] FIRE_WHEEL = BespokeFx.score(
		BespokeFx.hit(0, "entity.arrow.shoot", 0.8f, 3.5f),
		BespokeFx.hit(0, "entity.skeleton.shoot", 0.75f, 3.0f),
		BespokeFx.roll(1, "entity.arrow.shoot", 0.95f, 2.5f, 3, 1, 0.03f));
	private static final Note[] TURN_AGAIN = BespokeFx.score(
		BespokeFx.hit(0, "entity.skeleton.hurt", 0.65f, 3.5f),
		BespokeFx.hit(0, "block.bell.resonate", 0.6f, 3.0f));

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Bonewright", BossEvent.BossBarColor.WHITE);
	private final List<Vec3> pendingStuck = new ArrayList<>();
	private final List<StuckArrow> arrows = new ArrayList<>();
	private int quiverFrame = 0;

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int cooldown = FIRST_COOLDOWN;
	private int recoverLeft;
	private int attackTicks;
	private boolean rising;
	private int riseTick;
	private final boolean[] worn = new boolean[4];
	private float lastHealth;
	private int refreshIn;
	private Integer lastAbility;
	private UUID lastTarget;
	private boolean paused;
	private Move attack;
	private Phases.Phase cachedPhase;
	private int cacheIn;
	private int lastCadenceChained;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default boolean shields() {
			return false;
		}

		default void cleanUp(BossContext cx) {
		}
	}

	private static final class StuckArrow {
		final Vec3 at;
		Prop prop;
		int hitbox = -1;
		boolean winding;
		int left;
		int total;
		double[] dir;
		double len;

		StuckArrow(Vec3 at, Prop prop, int hitbox, int left) {
			this.at = at;
			this.prop = prop;
			this.hitbox = hitbox;
			this.left = left;
			this.total = Math.max(1, left);
		}
	}

	public SkeletonBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	private double bulk(BossContext cx) {
		return Math.max(0.6, Math.min(4.0, cx.entity().getBbHeight() / 1.95));
	}

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cacheIn > 0) return cachedPhase;
		cachedPhase = PHASE_SPECS.get(Math.min(phase, PHASE_SPECS.size() - 1)).load(NAME);
		cacheIn = 20;
		return cachedPhase;
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		LivingEntity e = cx.entity();
		boolean risingNow = Phases.takeRising(e);
		Fx.mergeEntityNbt(cx.server(), e, Fx.persistent());
		Integer saved = Phases.savedPhase(e);
		if (saved != null) phase = Math.min(saved, PHASE_SPECS.size() - 1);
		else {
			phase = 0;
			Phases.markPhase(e, 0);
		}
		if (risingNow || saved == null) {
			dress(cx, e);
			if (saved == null) greet(cx, e);
		} else {
			adoptGear(cx, e);
		}
		resistance(cx, e);
		Phases.Phase def = currentPhase();
		Phases.applyName(e, def);
		Phases.applySize(e, def);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		if (risingNow) {
			rising = true;
			riseTick = 0;
			pause(mob, true);
		}
		lastHealth = e.getHealth();
	}

	private ItemStack armorPiece(BossContext cx, Item item, double remaining) {
		ItemStack stack = new ItemStack(item);
		try {
			var reg = cx.server().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			mut.set(reg.getOrThrow(Enchantments.PROTECTION), 5);
			mut.set(reg.getOrThrow(Enchantments.UNBREAKING), 1);
			stack.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
		} catch (Throwable ignored) {
		}
		wornDown(stack, remaining);
		return stack;
	}

	private ItemStack bow(BossContext cx) {
		ItemStack stack = new ItemStack(Items.BOW);
		try {
			var reg = cx.server().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			mut.set(reg.getOrThrow(Enchantments.POWER), 5);
			mut.set(reg.getOrThrow(Enchantments.PUNCH), 2);
			mut.set(reg.getOrThrow(Enchantments.FLAME), 1);
			mut.set(reg.getOrThrow(Enchantments.INFINITY), 1);
			mut.set(reg.getOrThrow(Enchantments.UNBREAKING), 3);
			stack.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
		} catch (Throwable ignored) {
		}
		return stack;
	}

	private static void wornDown(ItemStack stack, double remaining) {
		int max = stack.getMaxDamage();
		if (max <= 0) return;
		double r = Math.max(0.0, Math.min(1.0, remaining));
		int damage = (int) Math.round((1.0 - r) * max);
		stack.setDamageValue(Math.min(max - 1, Math.max(0, damage)));
	}

	private void dress(BossContext cx, LivingEntity e) {
		for (int i = 0; i < 4; i++) {
			double remaining = 0.05 + rng.unit() * (0.15 - 0.05);
			e.setItemSlot(ARMOR_SLOTS[i], armorPiece(cx, ARMOR_ITEMS[i], remaining));
			worn[i] = true;
		}
		e.setItemSlot(EquipmentSlot.MAINHAND, bow(cx));
	}

	private void adoptGear(BossContext cx, LivingEntity e) {
		for (int i = 0; i < 4; i++) {
			ItemStack stack = e.getItemBySlot(ARMOR_SLOTS[i]);
			worn[i] = !stack.isEmpty() && stack.is(ARMOR_ITEMS[i]);
		}
		ItemStack main = e.getItemBySlot(EquipmentSlot.MAINHAND);
		if (main.isEmpty() || !main.is(Items.BOW)) e.setItemSlot(EquipmentSlot.MAINHAND, bow(cx));
	}

	private void resistance(BossContext cx, LivingEntity e) {
		double[] hide = BespokeUtil.bossHide(NAME, cfg.d("boss", "base_armor", 10.0),
			cfg.d("boss", "base_toughness", 4.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR, hide[0]);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, hide[1]);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("boss", "knockback_resistance", 1.0));
		e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, true, false, false));
	}

	private void greet(BossContext cx, LivingEntity e) {
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), e.position(), def.speaker("The Bonewright"), def.riseLine, def.textColor, REACH);
		Vec3 at = cx.eyePosition();
		BossUtil.sound(cx.level(), "minecraft:entity.skeleton.ambient", at, 3.0f, 0.6f);
		BossUtil.sound(cx.level(), "minecraft:item.armor.equip_diamond", at, 2.0f, 0.7f);
		BespokeUtil.particles(cx.level(), net.minecraft.core.particles.ParticleTypes.SOUL, at.x, at.y, at.z, 30,
			1.2, 1.2, 1.2, 0.05);
	}

	private void checkBreaks(BossContext cx, LivingEntity e) {
		for (int i = 0; i < 4; i++) {
			if (!worn[i]) continue;
			if (e.getItemBySlot(ARMOR_SLOTS[i]).isEmpty()) {
				worn[i] = false;
				say(cx, BREAK_LINES[i]);
			}
		}
	}

	private void wearArmor(BossContext cx, LivingEntity e) {
		for (int i = 0; i < 4; i++) {
			if (!worn[i]) continue;
			ItemStack piece = e.getItemBySlot(ARMOR_SLOTS[i]);
			if (piece.isEmpty()) {
				worn[i] = false;
				say(cx, BREAK_LINES[i]);
				continue;
			}
			if (rng.unit() < 0.5) continue;
			int max = piece.getMaxDamage();
			if (max <= 0) continue;
			int damage = piece.getDamageValue() + 4;
			if (damage >= max) {
				e.setItemSlot(ARMOR_SLOTS[i], ItemStack.EMPTY);
				worn[i] = false;
				say(cx, BREAK_LINES[i]);
			} else {
				piece.setDamageValue(damage);
				e.setItemSlot(ARMOR_SLOTS[i], piece);
			}
		}
	}

	private void say(BossContext cx, String line) {
		BossUtil.say(cx.level(), cx.position(), "The Bonewright", line, "gray", REACH);
	}

	private void refreshHealth(BossContext cx, boolean reset) {
		LivingEntity e = cx.entity();
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 25.0, false, true, 20.0, players, REACH);
		double max = Math.max(20.0, total * (phase == 0 ? 0.35 : 0.65));
		double oldMax = Math.max(1.0, e.getMaxHealth());
		float frac = reset ? 1.0f : (float) Math.min(1.0, e.getHealth() / oldMax);
		BespokeUtil.setMaxHealth(e, max);
		if (reset) e.setHealth((float) max);
		else e.setHealth((float) Math.min(max, Math.max(1.0, max * frac)));
	}

	private void pause(Mob mob, boolean p) {
		if (mob == null || paused == p) return;
		paused = p;
		mob.setNoAi(p);
	}

	private void updateBar(BossContext cx, Phases.Phase def) {
		LivingEntity e = cx.entity();
		bar.show(cx, e.getHealth(), e.getMaxHealth(), def.name,
			def.barColor == null ? BossEvent.BossBarColor.WHITE : def.barColor, !rising && def.barColor != null);
	}

	// ---- boss tick ----

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		if (dead) return;
		Phases.Phase def = currentPhase();
		if (rising) {
			pause(mob, true);
			e.setPermanentlyInvulnerable(true);
			BespokeRise.playRise(cx, riseTick, VOICE, NAME, def);
			if (riseTick + 1 >= BespokeRise.RISE_TICKS) {
				pause(mob, false);
				rising = false;
				cooldown = FIRST_COOLDOWN / 2;
				Phases.applySize(e, def);
				e.setPermanentlyInvulnerable(false);
			} else {
				riseTick++;
			}
			refreshHealth(cx, false);
			updateBar(cx, def);
			return;
		}
		if (e.getHealth() <= 0) {
			die(cx, true);
			return;
		}
		Phases.guard(e.getId(), phase + 1 < PHASE_SPECS.size());
		float health = e.getHealth();
		if (health < lastHealth - 1e-4f) wearArmor(cx, e);
		lastHealth = health;
		updateBar(cx, def);
		if (attack != null && attack.shields()) {
			e.setPermanentlyInvulnerable(true);
		} else {
			e.setPermanentlyInvulnerable(false);
		}
		if (--refreshIn <= 0) {
			refreshIn = 20;
			resistance(cx, e);
			Phases.applyName(e, def);
			Phases.applySize(e, def);
			refreshHealth(cx, false);
		}
		checkBreaks(cx, e);
		e.clearFire();
		tickQuiver(cx, phase > 0);

		if (attack != null) {
			pause(mob, true);
			attackTicks++;
			boolean stuck = attackTicks > 1200;
			boolean done = attack.tick(cx, rng);
			if (stuck || done) {
				attack.cleanUp(cx);
				attack = null;
				attackTicks = 0;
				pause(mob, false);
				recoverLeft = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.25) * 20.0));
			}
		} else if (recoverLeft > 0) {
			pause(mob, true);
			if (recoverLeft <= 1) {
				pause(mob, false);
				cooldown = nextCooldown(cx.healthFraction());
			}
			recoverLeft--;
		} else {
			pause(mob, false);
			cooldown--;
			if (cooldown > 0) {
				// waiting on the vanilla bow
			} else {
				Move next = startAttack(cx);
				if (next != null) {
					attack = next;
					attackTicks = 0;
					pause(mob, true);
				} else {
					cooldown = 20;
				}
			}
		}
	}

	private int nextCooldown(float fraction) {
		double rate = fraction <= 0.5 ? 1.35 : (phase > 0 ? 1.15 : 1.0);
		BespokeUtil.CadenceState st = new BespokeUtil.Cadence(lastCadenceChained)
			.next(new java.util.Random(rng.nextU64()), cfg, rate);
		lastCadenceChained = st.chained();
		return st.ticks();
	}

	private Move startAttack(BossContext cx) {
		LivingEntity target = pickTarget(cx, REACH, lastTarget);
		if (target == null) return null;
		lastTarget = target.getUUID();
		boolean low = cx.healthFraction() <= 0.5;
		List<Integer> indices = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		indices.add(0);
		weights.add(1.0);
		indices.add(1);
		weights.add(1.0);
		indices.add(2);
		weights.add(0.9);
		if (phase > 0) {
			indices.add(3);
			weights.add(1.0);
		}
		if (arrows.isEmpty()) weights.set(0, weights.get(0) * 1.3);
		if (lastAbility != null) {
			for (int i = 0; i < indices.size(); i++) {
				if (indices.get(i).equals(lastAbility)) weights.set(i, weights.get(i) * 0.35);
			}
		}
		double total = 0;
		for (double w : weights) total += w;
		double roll = rng.unit() * total;
		int pick = indices.get(indices.size() - 1);
		for (int i = 0; i < indices.size(); i++) {
			roll -= weights.get(i);
			if (roll < 0) {
				pick = indices.get(i);
				break;
			}
		}
		Move move = switch (pick) {
			case 0 -> VolleyMove.start(this, cx, rng, target);
			case 1 -> BoneShotMove.start(this, cx, rng, target);
			case 2 -> KnockbackShotMove.start(this, cx, rng, target);
			case 3 -> WheelMove.start(this, cx, rng, low);
			default -> null;
		};
		if (move != null) lastAbility = pick;
		return move;
	}

	private LivingEntity pickTarget(BossContext cx, double reach, UUID last) {
		Vec3 from = cx.position();
		List<LivingEntity> options = new ArrayList<>();
		for (var p : cx.fighters(reach)) if (p.isAlive()) options.add(p);
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !options.contains(t) && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.distanceToSqr(from) <= reach * reach) options.add(t);
		if (options.isEmpty()) return null;
		double[] weights = new double[options.size()];
		double total = 0;
		for (int i = 0; i < options.size(); i++) {
			double d = options.get(i).position().distanceTo(from);
			double near = 1.0 / (1.0 + d / 12.0);
			if (last != null && options.get(i).getUUID().equals(last) && options.size() > 1) near *= 0.35;
			weights[i] = near;
			total += near;
		}
		if (total <= 0) return null;
		double pick = rng.unit() * total;
		LivingEntity chosen = options.get(options.size() - 1);
		for (int i = 0; i < options.size(); i++) {
			pick -= weights[i];
			if (pick < 0) {
				chosen = options.get(i);
				break;
			}
		}
		if (cx.entity() instanceof Mob m) m.setTarget(chosen);
		return chosen;
	}

	private LivingEntity aimAt(BossContext cx, LivingEntity focus, double reach) {
		Vec3 from = cx.position();
		if (focus != null && focus.isAlive() && focus.distanceToSqr(from) <= reach * reach) return focus;
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (var p : cx.fighters(reach)) {
			double d = p.position().distanceTo(from);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		if (best != null) return best;
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.position().distanceTo(from) <= reach) return t;
		return null;
	}

	// ---- Endless Quiver ----

	private void tickQuiver(BossContext cx, boolean ascendant) {
		ServerLevel level = cx.level();
		quiverFrame++;
		int refire = (int) Math.round(cfg.d("endless_quiver", "refire_seconds", 2.8) * 20.0);
		refire = Math.max(10, Math.min(400, refire));
		if (ascendant) refire = (int) Math.round(refire * 0.75);
		int max = Math.max(1, cfg.i("endless_quiver", "max_arrows", 10)) + (ascendant ? 4 : 0);
		double k = bulk(cx);
		List<Vec3> incoming = new ArrayList<>(pendingStuck);
		pendingStuck.clear();
		for (Vec3 at : incoming) {
			if (arrows.size() >= max) break;
			arrows.add(plantArrow(cx, at, refire, k));
		}
		int i = 0;
		while (i < arrows.size()) {
			StuckArrow arrow = arrows.get(i);
			if (arrow.hitbox >= 0 && Strikes.take(arrow.hitbox)) {
				arrows.remove(i);
				breakArrow(cx, arrow, k);
				continue;
			}
			Vec3 at = arrow.at;
			if (!arrow.winding) {
				if (quiverFrame % 4 == 0) {
					double frac = Math.max(0.2, Math.min(1.0, arrow.left / (double) Math.max(1, arrow.total)));
					List<Vec3> ring = BespokeFx.ring(BespokeFx.up(at, 0.14), 0.55 * frac * k, 10,
						quiverFrame * 0.1 + i);
					BespokeFx.draw(level, arrow.left <= LOCK ? LOCKED : AIM, ring);
				}
				if (arrow.left <= 1) {
					if (!beginWind(cx, arrow, k)) {
						arrows.remove(i);
						removeHelpers(level, arrow);
						continue;
					}
					i++;
					continue;
				} else {
					arrow.left--;
					i++;
				}
			} else {
				double half = 0.45 * k;
				BespokeFx.draw(level, arrow.left <= LOCK ? LOCKED : AIM,
					BespokeFx.lanePoints(at, arrow.dir, arrow.len, half));
				if (arrow.left == LOCK && arrow.prop != null) {
					arrow.prop.glideAt(level, BespokeFx.up(at, 0.9 * k), BespokeFx.yawOf(arrow.dir), -40.0f, true);
					BespokeFx.sound(level, "block.amethyst_block.chime", BespokeFx.up(at, 0.8), 1.2f, 0.7f);
				}
				if (arrow.left <= 1) {
					float damage = (float) cfg.d("endless_quiver", "refire_damage", 12.0);
					laneHit(cx, at, arrow.dir, arrow.len, half, 2.4 * k, damage, false, 0.5, 0.2);
					Vec3 start = BespokeFx.ahead(at, arrow.dir, 0.4);
					Vec3 end = BespokeFx.ahead(at, arrow.dir, arrow.len);
					List<Vec3> trail = BespokeFx.line(BespokeFx.up(start, 0.9 * k),
						BespokeFx.up(end, 0.9 * k), 12);
					BespokeFx.draw(level, Look.of("minecraft:crit").spread(0.15, 0.15, 0.15).count(2), trail);
					BespokeFx.sound(level, "entity.arrow.shoot", BespokeFx.up(at, 0.9 * k), 2.0f, 1.0f);
					arrows.remove(i);
					removeHelpers(level, arrow);
					continue;
				}
				arrow.left--;
				i++;
			}
		}
	}

	private StuckArrow plantArrow(BossContext cx, Vec3 at, int refire, double k) {
		ServerLevel level = cx.level();
		Pose pose = Pose.sized((float) (0.9 * k)).turned(BespokeFx.quat(1.0f, 0.0f, 0.2f, 0.85f));
		Prop prop = KitCore.Prop.spawnAt(level, "item:minecraft:arrow", BespokeFx.up(at, 0.5 * k), 0.0f, 0.0f,
			pose, Style.glowing(STUCK_GLOW).glide(2));
		int hitbox = spawnHitbox(cx, at, k);
		BespokeFx.sound(level, "entity.arrow.hit", at, 1.4f, 1.0f);
		BespokeFx.puff(level, Look.block("minecraft:bone_block").spread(0.2, 0.15, 0.2).speed(0.05).count(3),
			BespokeFx.up(at, 0.3));
		StuckArrow arrow = new StuckArrow(at, prop, hitbox, refire);
		arrow.total = Math.max(1, refire);
		return arrow;
	}

	private int spawnHitbox(BossContext cx, Vec3 at, double k) {
		float height = (float) (1.2 * k);
		CompoundTag nbt = new CompoundTag();
		nbt.putFloat("width", (float) (0.6 * k));
		nbt.putFloat("height", height);
		nbt.putByte("response", (byte) 1);
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(Fx.FX_TAG));
		nbt.put("Tags", tags);
		var e = Fx.summonHelper(cx.level(), "minecraft:interaction",
			BespokeFx.up(at, height / 2.0), nbt);
		if (e == null) return -1;
		Strikes.watch(e.getId());
		return e.getId();
	}

	private boolean beginWind(BossContext cx, StuckArrow arrow, double k) {
		LivingEntity aimEnt = aimAt(cx, null, REACH);
		if (aimEnt == null) return false;
		Vec3 aim = aimEnt.position();
		double[] dir = BespokeFx.flatDir(arrow.at, aim);
		double half = 0.45 * k;
		double len = BespokeFx.traceLen(cx, arrow.at, dir, cfg.d("endless_quiver", "refire_range", 10.0), half);
		if (len < 0.6) return false;
		int wind = Math.max(LOCK + 2, cfg.i("endless_quiver", "refire_wind_ticks", 12));
		if (arrow.prop != null) {
			arrow.prop.glideAt(cx.level(), BespokeFx.up(arrow.at, 0.8 * k), BespokeFx.yawOf(dir), -20.0f, true);
		}
		BespokeFx.sound(cx.level(), "entity.skeleton.ambient", BespokeFx.up(arrow.at, 0.8), 1.0f, 1.4f);
		arrow.winding = true;
		arrow.left = wind;
		arrow.dir = dir;
		arrow.len = len;
		return true;
	}

	private void breakArrow(BossContext cx, StuckArrow arrow, double k) {
		ServerLevel level = cx.level();
		Vec3 at = arrow.at;
		removeHelpers(level, arrow);
		BespokeFx.puff(level, Look.of("minecraft:crit").spread(0.3, 0.3, 0.3).speed(0.08).count(8),
			BespokeFx.up(at, 0.6 * k));
		BespokeFx.puff(level, Look.of("minecraft:poof").spread(0.25, 0.25, 0.25).speed(0.05).count(5),
			BespokeFx.up(at, 0.5 * k));
		BespokeFx.sound(level, "entity.arrow.hit", at, 1.8f, 0.6f);
		BespokeFx.sound(level, "block.bone_block.break", at, 1.2f, 1.3f);
	}

	private void removeHelpers(ServerLevel level, StuckArrow arrow) {
		if (arrow.prop != null) {
			arrow.prop.removeAt(level);
			arrow.prop = null;
		}
		if (arrow.hitbox >= 0) {
			Strikes.forget(arrow.hitbox);
			var e = level.getEntity(arrow.hitbox);
			if (e != null) Fx.discardHelper(level, e);
			arrow.hitbox = -1;
		}
	}

	private void cleanQuiver(BossContext cx) {
		for (StuckArrow arrow : arrows) removeHelpers(cx.level(), arrow);
		arrows.clear();
		pendingStuck.clear();
	}

	// ---- hit helpers ----

	private void hitSparks(ServerLevel level, Vec3 at) {
		Vec3 mid = BespokeFx.up(at, 1.0);
		BespokeFx.puff(level, Look.of("minecraft:crit").spread(0.25, 0.35, 0.25).speed(0.08).count(5), mid);
		BespokeFx.puff(level, Look.of("minecraft:enchanted_hit").spread(0.25, 0.3, 0.25).speed(0.05).count(3), mid);
	}

	private boolean discHit(BossContext cx, Vec3 center, double radius, double height, float damage, boolean soul,
			double push, double lift) {
		boolean landed = false;
		for (LivingEntity e : BespokeFx.within(cx, center, radius, height)) {
			if (BespokeFx.land(cx, e, center, damage, soul, push, lift)) {
				landed = true;
				hitSparks(cx.level(), e.position());
			}
		}
		return landed;
	}

	private boolean laneHit(BossContext cx, Vec3 from, double[] dir, double length, double half, double height,
			float damage, boolean soul, double push, double lift) {
		Vec3 mid = BespokeFx.ahead(from, dir, length / 2.0);
		boolean landed = false;
		for (LivingEntity e : BespokeFx.within(cx, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!BespokeFx.onLane(from, dir, length, half, at) || at.y < from.y - 1.0 || at.y > from.y + height) {
				continue;
			}
			if (BespokeFx.land(cx, e, from, damage, soul, push, lift)) {
				landed = true;
				hitSparks(cx.level(), at);
			}
		}
		return landed;
	}

	// ---- Stuck Arrow Volley ----

	private static final List<Vec3> layout(BossContext cx, Vec3 aim, double spread, double k, int marks) {
		Vec3 ground = BossUtil.groundBelow(cx.level(), BespokeFx.up(aim, 0.6), 2.0, 8.0);
		if (ground == null) ground = aim;
		int n = Math.max(1, marks);
		List<Vec3> spots = new ArrayList<>();
		spots.add(ground);
		double r = spread * k;
		for (int i = 0; i < Math.max(0, n - 1); i++) {
			double a = i / (double) Math.max(1, n - 1) * BespokeFx.TAU + 0.6;
			double x = ground.x + Math.cos(a) * r;
			double z = ground.z + Math.sin(a) * r;
			Vec3 g = BossUtil.groundBelow(cx.level(), new Vec3(x, ground.y + 1.5, z), 3.0, 8.0);
			spots.add(g != null ? g : new Vec3(x, ground.y, z));
		}
		return spots;
	}

	private final class VolleyMove implements Move {
		final double k;
		final LivingEntity focus;
		final Voices sound = new Voices();
		final List<Prop> props = new ArrayList<>();
		List<Vec3> spots;
		int stage; // 0 wind, 1 fly, 2 leave
		int left;
		int tick;
		int flyT;
		int leave;
		boolean haveSpots;

		VolleyMove(double k, LivingEntity focus, List<Vec3> spots, int wind) {
			this.k = k;
			this.focus = focus;
			this.spots = spots;
			this.left = wind;
		}

		static VolleyMove start(SkeletonBoss boss, BossContext cx, Rng rng, LivingEntity focus) {
			if (cx.position() == null) return null;
			Vec3 aim = focus != null ? focus.position() : null;
			if (focus == null || !focus.isAlive() || aim.distanceTo(cx.position()) > REACH) {
				LivingEntity alt = boss.aimAt(cx, null, REACH);
				if (alt == null) return null;
				focus = alt;
				aim = alt.position();
			}
			double k = boss.bulk(cx);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, boss.cfg.i("stuck_volley", "wind_up_ticks", 18),
				boss.cfg.i("stuck_volley", "wind_up_jitter", 6), 0.2));
			int marks = Math.max(1, Math.min(9, boss.cfg.i("stuck_volley", "marks", 5)));
			List<Vec3> spots = layout(cx, aim, boss.cfg.d("stuck_volley", "spread", 2.0), k, marks);
			Vec3 me = cx.position();
			VolleyMove move = boss.new VolleyMove(k, focus, spots, wind);
			move.sound.play(BespokeFx.up(me, 1.6 * k), CUE_VOLLEY);
			return move;
		}

		void drawMarks(BossContext cx, boolean locked, boolean extra) {
			double radius = cfg.d("stuck_volley", "mark_radius", 1.0) * k;
			for (int i = 0; i < spots.size(); i++) {
				Vec3 ground = BespokeFx.up(spots.get(i), 0.12);
				List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, 16, tick * 0.1 + i));
				if (extra) pts.addAll(BespokeFx.ring(ground, radius * 0.5, 8, -tick * 0.12));
				BespokeFx.draw(cx.level(), locked ? LOCKED : AIM, pts);
			}
		}

		void removeProps(BossContext cx) {
			for (Prop p : props) p.removeAt(cx.level());
			props.clear();
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			double k = this.k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked && !spots.isEmpty()) {
					LivingEntity aimEnt = aimAt(cx, focus, REACH * 1.5);
					if (aimEnt != null) {
						Vec3 aim = aimEnt.position();
						Vec3 g = BossUtil.groundBelow(level, BespokeFx.up(aim, 0.6), 2.0, 8.0);
						Vec3 ground = g != null ? g : aim;
						Vec3 first = spots.get(0);
						double dx = ground.x - first.x, dz = ground.z - first.z;
						List<Vec3> shifted = new ArrayList<>();
						for (Vec3 spot : spots) {
							double x = spot.x + dx, z = spot.z + dz;
							Vec3 ng = BossUtil.groundBelow(level, new Vec3(x, spot.y + 1.5, z), 3.0, 8.0);
							shifted.add(ng != null ? ng : new Vec3(x, ground.y, z));
						}
						spots = shifted;
					}
				}
				drawMarks(cx, locked, true);
				if (left == LOCK && !spots.isEmpty()) {
					BespokeFx.sound(level, "block.amethyst_block.chime", BespokeFx.up(spots.get(0), 1.0), 1.6f, 0.7f);
				}
				if (left <= 1) {
					Vec3 sndAt = !spots.isEmpty() ? BespokeFx.up(spots.get(0), 2.0) : Vec3.ZERO;
					sound.play(sndAt, LOOSE_SCORE);
					double height = cfg.d("stuck_volley", "fall_height", 12.0);
					Pose pose = Pose.sized((float) (1.1 * k))
						.turned(BespokeFx.quat(1.0f, 0.0f, 0.0f, (float) Math.PI));
					for (Vec3 spot : spots) {
						Vec3 at = BespokeFx.up(spot, height);
						Prop p = KitCore.Prop.spawnAt(level, "item:minecraft:arrow", at, 0.0f, 0.0f, pose,
							Style.glowing(GLOW).glide(2));
						if (p != null) props.add(p);
					}
					stage = 1;
					flyT = 0;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				int ticks = Math.max(2, cfg.i("stuck_volley", "fall_ticks", 10));
				double p = Math.min(1.0, (flyT + 1) / (double) ticks);
				double drop = 1.0 - p * p;
				double height = cfg.d("stuck_volley", "fall_height", 12.0);
				for (int i = 0; i < spots.size(); i++) {
					Vec3 at = BespokeFx.up(spots.get(i), height * drop + 0.25);
					if (i < props.size()) props.get(i).glideAt(level, at);
					if (tick % 2 == 0) {
						BespokeFx.puff(level, Look.of("minecraft:crit").spread(0.1, 0.1, 0.1).count(1), at);
					}
				}
				drawMarks(cx, true, false);
				if (p >= 1.0) {
					double radius = cfg.d("stuck_volley", "mark_radius", 1.0) * k;
					float damage = (float) cfg.d("stuck_volley", "damage", 12.0);
					List<Vec3> missed = new ArrayList<>();
					for (Vec3 spot : spots) {
						boolean landed = discHit(cx, spot, radius, 2.6 * k, damage, false, 0.35, 0.15);
						BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(radius * 0.4, 0.15, radius * 0.4)
							.speed(0.04).count(5), BespokeFx.up(spot, 0.3));
						if (!landed) missed.add(spot);
					}
					if (!missed.isEmpty()) pendingStuck.addAll(missed);
					if (!spots.isEmpty()) sound.play(BespokeFx.up(spots.get(0), 0.3), LAND_SCORE);
					removeProps(cx);
					stage = 2;
					leave = 6;
				} else {
					flyT++;
				}
				sound.tick(level);
				return false;
			}
			sound.tick(level);
			if (leave <= 1) return true;
			leave--;
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			removeProps(cx);
		}
	}

	// ---- Bone Shot ----

	private final class BoneShotMove implements Move {
		final double k;
		final LivingEntity focus;
		final Voices sound = new Voices();
		Prop prop;
		int stage; // 0 wind, 1 fly, 2 leave
		int left;
		int tick;
		double[] dir;
		double len;
		boolean haveLen;
		int flyT;
		int leave;

		BoneShotMove(double k, LivingEntity focus, double[] dir, double len, int wind, Prop prop) {
			this.k = k;
			this.focus = focus;
			this.dir = dir;
			this.len = len;
			this.left = wind;
			this.prop = prop;
		}

		static BoneShotMove start(SkeletonBoss boss, BossContext cx, Rng rng, LivingEntity focus) {
			Vec3 me = cx.position();
			if (me == null) return null;
			Vec3 aim = focus != null && focus.isAlive() && focus.position().distanceTo(me) <= REACH
				? focus.position() : null;
			if (aim == null) {
				LivingEntity alt = boss.aimAt(cx, null, REACH);
				if (alt == null) return null;
				focus = alt;
				aim = alt.position();
			}
			double k = boss.bulk(cx);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, boss.cfg.i("bone_shot", "wind_up_ticks", 18),
				boss.cfg.i("bone_shot", "wind_up_jitter", 6), 0.25));
			double[] dir = BespokeFx.flatDir(me, aim);
			double half = boss.cfg.d("bone_shot", "half_width", 0.40) * k;
			double len = BespokeFx.traceLen(cx, me, dir, boss.cfg.d("bone_shot", "length", 6.25) * k, half);
			Pose pose = Pose.sized((float) (1.0 * k)).turned(BespokeFx.quat(1.0f, 0.0f, 0.0f, (float) (Math.PI / 2)));
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:arrow", BespokeFx.up(me, 1.5 * k),
				BespokeFx.yawOf(dir), 0.0f, pose, Style.glowing(GLOW).glide(2));
			BoneShotMove move = boss.new BoneShotMove(k, focus, dir, len, wind, prop);
			move.sound.play(BespokeFx.up(me, 1.5 * k), CUE_SHOT);
			return move;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			Vec3 me = cx.position();
			if (me == null) return true;
			double k = this.k;
			double half = cfg.d("bone_shot", "half_width", 0.40) * k;
			double maxLen = cfg.d("bone_shot", "length", 6.25) * k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					LivingEntity aimEnt = aimAt(cx, focus, REACH * 1.5);
					if (aimEnt != null) dir = BespokeFx.flatDir(me, aimEnt.position());
					len = BespokeFx.traceLen(cx, me, dir, maxLen, half);
				} else if (!haveLen) {
					haveLen = true;
					if (len < 0.8) {
						if (prop != null) {
							prop.removeAt(level);
							prop = null;
						}
						sound.tick(level);
						return true;
					}
				}
				BespokeFx.draw(level, locked ? LOCKED : AIM, BespokeFx.lanePoints(me, dir, len, half));
				if (prop != null) {
					prop.glideAt(level, BespokeFx.up(me, 1.5 * k), BespokeFx.yawOf(dir), -20.0f, true);
				}
				if (left == LOCK) {
					BespokeFx.sound(level, "block.amethyst_block.chime", BespokeFx.up(me, 1.2 * k), 1.6f, 0.7f);
				}
				if (left <= 1) {
					sound.play(BespokeFx.up(me, 1.5 * k), FIRE_SHOT);
					stage = 1;
					flyT = 0;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				int ticks = Math.max(1, cfg.i("bone_shot", "flight_ticks", 3));
				double p = Math.min(1.0, (flyT + 1) / (double) ticks);
				Vec3 from = BespokeFx.up(me, 1.3 * k);
				Vec3 to = BespokeFx.up(BespokeFx.ahead(me, dir, len), 1.1 * k);
				Vec3 at = from.add(to.subtract(from).scale(p));
				if (prop != null) prop.glideAt(level, at, BespokeFx.yawOf(dir), -10.0f, true);
				BespokeFx.puff(level, Look.of("minecraft:crit").spread(0.08, 0.08, 0.08).count(2), at);
				if (p >= 1.0) {
					float damage = (float) cfg.d("bone_shot", "damage", 18.0);
					boolean landed = laneHit(cx, me, dir, len, half, 2.6 * k, damage, false, 0.6, 0.25);
					Vec3 trailFrom = BespokeFx.up(BespokeFx.ahead(me, dir, 0.5), 1.2 * k);
					BespokeFx.draw(level, Look.of("minecraft:crit").spread(0.12, 0.12, 0.12).count(2),
						BespokeFx.line(trailFrom, to, 12));
					if (!landed) {
						pendingStuck.add(BespokeFx.ahead(me, dir, Math.max(len - 0.3, 0.2)));
					}
					if (prop != null) {
						prop.removeAt(level);
						prop = null;
					}
					stage = 2;
					leave = 8;
				} else {
					flyT++;
				}
				sound.tick(level);
				return false;
			}
			sound.tick(level);
			if (leave <= 1) {
				if (prop != null) {
					prop.removeAt(level);
					prop = null;
				}
				return true;
			}
			leave--;
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
		}
	}

	// ---- Knockback Shot ----

	private final class KnockbackShotMove implements Move {
		final double k;
		final LivingEntity focus;
		final Voices sound = new Voices();
		Prop prop;
		int stage;
		int left;
		int tick;
		double[] dir;
		double len;
		int flyT;
		int leave;

		KnockbackShotMove(double k, LivingEntity focus, double[] dir, double len, int wind, Prop prop) {
			this.k = k;
			this.focus = focus;
			this.dir = dir;
			this.len = len;
			this.left = wind;
			this.prop = prop;
		}

		static KnockbackShotMove start(SkeletonBoss boss, BossContext cx, Rng rng, LivingEntity focus) {
			Vec3 me = cx.position();
			if (me == null) return null;
			Vec3 aim = focus != null && focus.isAlive() && focus.position().distanceTo(me) <= REACH
				? focus.position() : null;
			if (aim == null) {
				LivingEntity alt = boss.aimAt(cx, null, REACH);
				if (alt == null) return null;
				focus = alt;
				aim = alt.position();
			}
			double k = boss.bulk(cx);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, boss.cfg.i("knockback_shot", "wind_up_ticks", 14),
				boss.cfg.i("knockback_shot", "wind_up_jitter", 5), 0.25));
			double[] dir = BespokeFx.flatDir(me, aim);
			double half = boss.cfg.d("knockback_shot", "half_width", 0.70) * k;
			double len = BespokeFx.traceLen(cx, me, dir, boss.cfg.d("knockback_shot", "length", 11.25) * k, half);
			Pose pose = Pose.sized((float) (1.3 * k));
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:spectral_arrow", BespokeFx.up(me, 1.4 * k),
				BespokeFx.yawOf(dir), 0.0f, pose, Style.glowing(GLOW).glide(2));
			KnockbackShotMove move = boss.new KnockbackShotMove(k, focus, dir, len, wind, prop);
			move.sound.play(BespokeFx.up(me, 1.5 * k), CUE_KNOCK);
			return move;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			Vec3 me = cx.position();
			if (me == null) return true;
			double k = this.k;
			double half = cfg.d("knockback_shot", "half_width", 0.70) * k;
			double maxLen = cfg.d("knockback_shot", "length", 11.25) * k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					LivingEntity aimEnt = aimAt(cx, focus, REACH * 1.5);
					if (aimEnt != null) dir = BespokeFx.flatDir(me, aimEnt.position());
					len = BespokeFx.traceLen(cx, me, dir, maxLen, half);
				}
				BespokeFx.draw(level, locked ? LOCKED : AIM, BespokeFx.lanePoints(me, dir, len, half));
				if (prop != null) {
					Vec3 at = BespokeFx.up(me, 1.4 * k + Math.sin(tick * 0.25) * 0.05);
					prop.glideAt(level, at, BespokeFx.yawOf(dir), -15.0f, true);
				}
				if (left == LOCK) {
					BespokeFx.sound(level, "block.anvil.place", BespokeFx.up(me, 1.2 * k), 1.6f, 0.7f);
				}
				if (left <= 1) {
					if (len < 0.8) {
						if (prop != null) {
							prop.removeAt(level);
							prop = null;
						}
						sound.tick(level);
						return true;
					}
					sound.play(BespokeFx.up(me, 1.5 * k), FIRE_KNOCK);
					stage = 1;
					flyT = 0;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				int ticks = Math.max(1, cfg.i("knockback_shot", "flight_ticks", 3));
				double p = Math.min(1.0, (flyT + 1) / (double) ticks);
				Vec3 from = BespokeFx.up(me, 1.3 * k);
				Vec3 to = BespokeFx.up(BespokeFx.ahead(me, dir, len), 1.1 * k);
				Vec3 at = from.add(to.subtract(from).scale(p));
				if (prop != null) prop.glideAt(level, at, BespokeFx.yawOf(dir), -10.0f, true);
				BespokeFx.puff(level, Look.of("minecraft:enchanted_hit").spread(0.12, 0.12, 0.12).count(2), at);
				if (p >= 1.0) {
					float damage = (float) cfg.d("knockback_shot", "damage", 10.0);
					double push = cfg.d("knockback_shot", "push", 3.4);
					double lift = cfg.d("knockback_shot", "lift", 0.8);
					boolean landed = laneHit(cx, me, dir, len, half, 2.6 * k, damage, false, push, lift);
					Vec3 trailFrom = BespokeFx.up(BespokeFx.ahead(me, dir, 0.5), 1.2 * k);
					BespokeFx.draw(level, Look.of("minecraft:enchanted_hit").spread(0.15, 0.15, 0.15).count(2),
						BespokeFx.line(trailFrom, to, 12));
					BespokeFx.puff(level, Look.of("minecraft:poof").spread(half, 0.3, half).speed(0.05).count(8), to);
					if (!landed) {
						pendingStuck.add(BespokeFx.ahead(me, dir, Math.max(len - 0.3, 0.2)));
					}
					if (prop != null) {
						prop.removeAt(level);
						prop = null;
					}
					stage = 2;
					leave = 8;
				} else {
					flyT++;
				}
				sound.tick(level);
				return false;
			}
			sound.tick(level);
			if (leave <= 1) {
				if (prop != null) {
					prop.removeAt(level);
					prop = null;
				}
				return true;
			}
			leave--;
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
		}
	}

	// ---- Wheel ----

	private final class WheelMove implements Move {
		final double k;
		final Vec3 me;
		final int spokes;
		final double spin;
		final Voices sound = new Voices();
		int stage; // 0 wind, 1 second wind, 2 leave
		int left;
		double angle;
		double[] lens;
		int tick;
		int leave;

		WheelMove(double k, Vec3 me, int spokes, double angle, int wind) {
			this.k = k;
			this.me = me;
			this.spokes = spokes;
			this.angle = angle;
			this.left = wind;
			this.spin = Math.toRadians(cfg.d("wheel", "spin_degrees_per_tick", 2.0));
		}

		static WheelMove start(SkeletonBoss boss, BossContext cx, Rng rng, boolean enraged) {
			Vec3 me = cx.position();
			if (me == null) return null;
			if (boss.aimAt(cx, null, REACH) == null) return null;
			double k = boss.bulk(cx);
			int spokes = enraged ? boss.cfg.i("wheel", "spokes_enraged", 10) : boss.cfg.i("wheel", "spokes", 8);
			spokes = Math.max(3, Math.min(18, spokes));
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, boss.cfg.i("wheel", "wind_up_ticks", 22),
				boss.cfg.i("wheel", "wind_up_jitter", 6), 0.2));
			double angle = rng.unit() * BespokeFx.TAU;
			WheelMove move = boss.new WheelMove(k, me, spokes, angle, wind);
			move.sound.play(BespokeFx.up(me, 1.6 * k), CUE_WHEEL);
			return move;
		}

		double[] spokeDir(double ang, int i) {
			double a = ang + i / (double) Math.max(1, spokes) * BespokeFx.TAU;
			return new double[] {Math.cos(a), Math.sin(a)};
		}

		double[] lens(BossContext cx, double ang) {
			double half = cfg.d("wheel", "half_width", 0.43) * k;
			double max = cfg.d("wheel", "radius", 4.25) * k;
			double[] out = new double[spokes];
			for (int i = 0; i < spokes; i++) {
				out[i] = BespokeFx.traceLen(cx, me, spokeDir(ang, i), max, half);
			}
			return out;
		}

		void draw(BossContext cx, double ang, double[] ls, boolean locked) {
			ServerLevel level = cx.level();
			double half = cfg.d("wheel", "half_width", 0.43) * k;
			List<Vec3> pts = new ArrayList<>();
			for (int i = 0; i < ls.length; i++) {
				if (ls[i] < 0.5) continue;
				pts.addAll(BespokeFx.lanePoints(me, spokeDir(ang, i), ls[i], half));
			}
			BespokeFx.draw(level, locked ? LOCKED : AIM, pts);
			List<Vec3> rim = BespokeFx.ring(BespokeFx.up(me, 0.12), cfg.d("wheel", "radius", 4.25) * k * 0.98, 28,
				ang);
			BespokeFx.draw(level, locked ? LOCKED : AIM, rim);
		}

		void fire(BossContext cx, double ang, double[] ls, float damage) {
			ServerLevel level = cx.level();
			double half = cfg.d("wheel", "half_width", 0.43) * k;
			for (int i = 0; i < ls.length; i++) {
				if (ls[i] < 0.5) continue;
				double[] dir = spokeDir(ang, i);
				laneHit(cx, me, dir, ls[i], half, 2.6 * k, damage, false, 0.4, 0.2);
				Vec3 from = BespokeFx.up(BespokeFx.ahead(me, dir, 0.5), 1.2 * k);
				Vec3 to = BespokeFx.up(BespokeFx.ahead(me, dir, ls[i]), 1.2 * k);
				BespokeFx.draw(level, Look.of("minecraft:crit").spread(0.12, 0.12, 0.12).count(2),
					BespokeFx.line(from, to, 10));
			}
			BespokeFx.sound(level, "entity.arrow.shoot", BespokeFx.up(me, 1.2 * k), 2.5f, 1.0f);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			tick++;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					angle += spin;
					if (tick % 2 == 0 || lens == null) lens = lens(cx, angle);
				}
				double[] lensNow = lens != null ? lens : lens(cx, angle);
				draw(cx, angle, lensNow, locked);
				if (left == LOCK) {
					BespokeFx.sound(cx.level(), "block.bell.resonate", BespokeFx.up(me, 1.4 * k), 1.6f, 0.6f);
				}
				if (left <= 1) {
					sound.play(BespokeFx.up(me, 1.4 * k), FIRE_WHEEL);
					fire(cx, angle, lensNow, (float) cfg.d("wheel", "damage", 13.0));
					int secondBeat = cfg.i("wheel", "second_beat_ticks", 12);
					if (secondBeat > 0 && cx.healthFraction() <= 0.5) {
						sound.play(BespokeFx.up(me, 1.4 * k), TURN_AGAIN);
						double nextAngle = angle + Math.PI / spokes;
						double[] nextLens = lens(cx, nextAngle);
						stage = 1;
						left = Math.max(LOCK + 2, secondBeat);
						angle = nextAngle;
						lens = nextLens;
					} else {
						stage = 2;
						leave = 12;
					}
				} else {
					left--;
				}
				sound.tick(cx.level());
				return false;
			}
			if (stage == 1) {
				boolean locked = left <= LOCK;
				draw(cx, angle, lens, locked);
				if (left <= 1) {
					sound.play(BespokeFx.up(me, 1.4 * k), FIRE_WHEEL);
					fire(cx, angle, lens, (float) cfg.d("wheel", "second_damage", 11.0));
					stage = 2;
					leave = 12;
				} else {
					left--;
				}
				sound.tick(cx.level());
				return false;
			}
			sound.tick(cx.level());
			if (leave <= 1) return true;
			leave--;
			return false;
		}
	}

	// ---- death / hooks ----

	private void die(BossContext cx, boolean rises) {
		if (dead) return;
		dead = true;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		cleanQuiver(cx);
		if (cx.entity() instanceof Mob m) pause(m, false);
		bar.hide(cx);
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), cx.position(), def.speaker("The Bonewright"), def.deathLine, def.textColor, REACH);
		int next = phase + 1;
		if (next < PHASE_SPECS.size() && rises) {
			Phases.takeFair(cx.entity().getId());
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			int delay = (int) Math.round(nextDef.delay * rng.range(0.8, 1.2));
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:skeleton",
				cx.position(), next, Math.max(40, delay));
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker("The Bonewright");
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.BonewrightAscendant();
			Phases.schedule(rise);
		}
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		int next = phase + 1;
		boolean nextExists = next < PHASE_SPECS.size();
		boolean rises = nextExists && !"minecraft:generic_kill".equals(BossUtil.damageTypeId(source))
			&& !"minecraft:out_of_world".equals(BossUtil.damageTypeId(source));
		die(cx, rises);
		if (!nextExists) {
			// engine grants/forgets on final death
		}
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return phase >= PHASE_SPECS.size() - 1;
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising;
	}

	@Override
	public void cleanUp(BossContext cx) {
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		cleanQuiver(cx);
		if (cx.entity() instanceof Mob m) pause(m, false);
		bar.removeAll();
		Phases.guard(cx.entity().getId(), false);
		Phases.clearSize(cx.entity());
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		e.removeEffect(MobEffects.FIRE_RESISTANCE);
		e.clearFire();
		BespokeUtil.setAttr(e, Attributes.ARMOR, 2.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0.0);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, 0.0);
	}
}
