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
import com.goodday360.justanotherbosses.core.WornArmor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

/** The Hollow Lord / Lord of Echoes: exact port of {@code rust/src/bosses/zombie/**}. */
public final class ZombieBoss implements BossBrain {
	private static final String NAME = "zombie";
	private static final double REACH = 40.0;
	private static final double ATTACK_RANGE = 8.0;
	private static final int FIRST_COOLDOWN = 60;
	private static final String VOICE = "minecraft:entity.zombie.ambient";
	private static final double SHIELD_Y = 4.9;
	private static final double SHIELD_RADIUS = 1.1;
	private static final int SHIELD_EVERY = 3;
	private static final int LOCK = 7;
	private static final int GLOW = 0x8E5CE6;
	private static final int ECHO_GLOW = 0x3FD6C8;
	private static final Look AIM = BespokeFx.dust(0x6E3FB5, 1.5f);
	private static final Look LOCKED = BespokeFx.dust(0xD8F6FF, 1.8f);
	private static final Look ECHO_AIM = BespokeFx.dust(0x3FD6C8, 1.5f);
	private static final Look ECHO_LOCKED = BespokeFx.dust(0xC8FFF6, 1.8f);

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "The Hollow Lord", "red", 35.0, null,
			"The Rift is quiet|I can rest now. Let no one wake me again.",
			"", "", "dark_red", 2.31, ""),
		new Phases.PhaseSpec("phase_2", "The Lord of Echoes", "purple", 65.0, 7.0,
			"The court falls silent|Then let the Rift keep what is left of me.",
			"The Rift Opens", "The Lord of Echoes", "dark_red", 2.31,
			"The Rift tears wider for its lord. Every voice he ever kept answers it now."));

	private static final Item[] ARMOR_ITEMS = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE,
		Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
	private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
		EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final String[] BREAK_LINES = {
		"The helm is gone. A dead man's face looks back at you.",
		"The chestplate breaks. There is no heart beneath it.",
		"The greaves split. It keeps standing.",
		"The boots crumble. It has stood in this tomb for centuries."
	};
	private static final String SWORD_LINE = "The blade is breaking. It only has to last a little longer.";

	private static final Note[] CUE_CLEAVE = BespokeFx.score(
		BespokeFx.hit(0, "entity.zombie.ambient", 0.45f, 4.0f),
		BespokeFx.hit(4, "item.goat_horn.sound.3", 0.5f, 4.0f),
		BespokeFx.roll(6, "entity.phantom.flap", 0.5f, 2.0f, 3, 5, 0.07f),
		BespokeFx.hit(14, "entity.zombie.hurt", 0.45f, 3.0f));
	private static final Note[] SWEEP_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.player.attack.sweep", 0.65f, 3.0f),
		BespokeFx.hit(0, "entity.phantom.swoop", 0.6f, 2.6f),
		BespokeFx.hit(0, "item.trident.riptide_2", 0.55f, 3.0f),
		BespokeFx.roll(2, "block.stone.break", 0.5f, 2.5f, 2, 3, 0.05f));
	private static final Note[] SECOND_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.3", 0.55f, 4.5f),
		BespokeFx.hit(0, "entity.zombie.hurt", 0.5f, 3.5f),
		BespokeFx.roll(2, "entity.phantom.swoop", 0.55f, 2.2f, 3, 3, 0.07f));
	private static final Note[] CUE_SCEPTER = BespokeFx.score(
		BespokeFx.hit(0, "entity.zombie.ambient", 0.45f, 4.0f),
		BespokeFx.hit(0, "item.goat_horn.sound.1", 0.5f, 4.0f),
		BespokeFx.roll(4, "item.trident.riptide_1", 0.6f, 2.0f, 4, 5, 0.08f));
	private static final Note[] SLAM_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "item.mace.smash_ground_heavy", 0.5f, 4.0f),
		BespokeFx.hit(0, "entity.zombie.attack_iron_door", 0.5f, 3.0f),
		BespokeFx.hit(2, "block.anvil.land", 0.5f, 3.0f),
		BespokeFx.roll(4, "block.stone.break", 0.55f, 2.5f, 2, 4, -0.05f));
	private static final Note[] RING_BEAT_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "block.bell.resonate", 0.5f, 3.5f),
		BespokeFx.hit(0, "entity.zombie.ambient", 0.5f, 3.5f),
		BespokeFx.roll(3, "entity.iron_golem.step", 0.5f, 3.0f, 4, 3, 0.04f));
	private static final Note[] SCEPTER_SECOND_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.7", 0.55f, 4.0f),
		BespokeFx.roll(2, "item.trident.riptide_2", 0.6f, 2.5f, 4, 4, 0.07f));
	private static final Note[] CUE_AUDIENCE = BespokeFx.score(
		BespokeFx.hit(0, "entity.zombie.ambient", 0.45f, 4.0f),
		BespokeFx.hit(0, "block.conduit.ambient", 0.6f, 3.0f),
		BespokeFx.roll(4, "block.amethyst_block.chime", 0.6f, 2.0f, 4, 6, 0.08f),
		BespokeFx.hit(18, "item.goat_horn.sound.7", 0.5f, 4.0f));
	private static final Note[] CALL_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "block.beacon.activate", 0.6f, 3.5f),
		BespokeFx.hit(0, "entity.vex.charge", 0.6f, 3.0f),
		BespokeFx.roll(2, "block.amethyst_block.chime", 0.6f, 2.5f, 4, 4, 0.1f));
	private static final Note[] SHATTER_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "block.glass.break", 0.55f, 3.0f),
		BespokeFx.hit(0, "entity.zombie.hurt", 0.6f, 3.0f),
		BespokeFx.roll(2, "block.amethyst_block.chime", 0.5f, 2.0f, 3, 3, -0.1f));
	private static final Note[] CUE_PULL = BespokeFx.score(
		BespokeFx.hit(0, "entity.zombie.ambient", 0.45f, 4.0f),
		BespokeFx.roll(0, "entity.wither.hurt", 0.5f, 2.5f, 3, 7, 0.06f),
		BespokeFx.hit(6, "particle.soul_escape", 0.6f, 2.5f));
	private static final Note[] YANK_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.wither.shoot", 0.55f, 4.0f),
		BespokeFx.hit(0, "entity.enderman.teleport", 0.7f, 2.5f),
		BespokeFx.roll(2, "particle.soul_escape", 0.6f, 2.5f, 3, 3, 0.08f));
	private static final Note[] BURST_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.generic.explode", 0.5f, 4.0f),
		BespokeFx.hit(0, "entity.wither.hurt", 0.45f, 4.0f),
		BespokeFx.hit(1, "entity.warden.sonic_boom", 0.6f, 2.0f),
		BespokeFx.roll(3, "particle.soul_escape", 0.55f, 2.5f, 4, 3, 0.1f));
	private static final Note[] CUE_FALL = BespokeFx.score(
		BespokeFx.hit(0, "entity.zombie.ambient", 0.4f, 4.5f),
		BespokeFx.hit(0, "entity.ender_dragon.growl", 0.5f, 3.0f),
		BespokeFx.roll(4, "entity.wither.hurt", 0.45f, 2.5f, 4, 8, 0.05f),
		BespokeFx.hit(20, "item.goat_horn.sound.0", 0.45f, 4.5f));
	private static final Note[] FALL_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ender_dragon.flap", 0.45f, 4.0f),
		BespokeFx.roll(0, "block.fire.ambient", 0.4f, 3.0f, 8, 5, 0.03f),
		BespokeFx.hit(10, "item.trident.thunder", 0.5f, 4.0f));
	private static final Note[] IMPACT_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.generic.explode", 0.4f, 5.0f),
		BespokeFx.hit(0, "item.mace.smash_ground_heavy", 0.45f, 4.5f),
		BespokeFx.hit(1, "entity.warden.sonic_boom", 0.5f, 2.0f),
		BespokeFx.roll(4, "block.stone.break", 0.5f, 3.0f, 4, 3, -0.04f));

	private final WornArmor wornArmor = new WornArmor();
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Hollow Lord", BossEvent.BossBarColor.RED);
	private final Rng rng;
	private final Voices voices = new Voices();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private boolean roared;
	private Phases.Phase cachedPhase;
	private int cacheIn;
	private int sizeIn = 0;
	private int shieldIn = 0;
	private double shieldPhase = 0.0;
	private final boolean[] worn = new boolean[4];
	private float lastHealth = 0f;
	private int attackTicks = 0;
	private boolean paused = false;
	private UUID lastTarget;
	private Integer lastAbility;
	private boolean fallen;
	private boolean immune;
	private int auraIn = 0;
	private double auraPhase = 0.0;
	private boolean takenHit = false;
	private boolean rising = false;
	private int riseTick = 0;
	private int cooldown = FIRST_COOLDOWN;
	private int recoverLeft = 0;
	private int lastCadenceChained = 0;
	private Move attack;

	// Court state (Rust static map keyed by boss id; one instance per boss).
	private final List<Courtier> courtiers = new ArrayList<>();
	private final List<Echo> echoes = new ArrayList<>();
	private int mimicsLeft = 0;
	private int courtTick = 0;
	private double courtK = 1.0;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default boolean shields() {
			return false;
		}

		default void cleanUp(BossContext cx) {
		}
	}

	private static final class Courtier {
		final List<Prop> props = new ArrayList<>();
		final Vec3 at;
		final double phase;

		Courtier(Vec3 at, double phase) {
			this.at = at;
			this.phase = phase;
		}
	}

	private record Echo(int courtier, int delay, boolean cleave, UUID target, Vec3 origin, double[] dir, int left) {
	}

	public ZombieBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	private double bulk(BossContext cx) {
		double h = cx.entity().getBbHeight();
		return Math.max(0.6, Math.min(4.0, h / 1.95));
	}

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cacheIn > 0) return cachedPhase;
		int index = Math.min(phase, PHASE_SPECS.size() - 1);
		cachedPhase = PHASE_SPECS.get(index).load(NAME);
		cacheIn = 20;
		return cachedPhase;
	}

	// ---- loading and gear ----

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
		if (risingNow || saved == null) dress(cx, e);
		else adoptGear(e);
		resistance(cx, e);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("boss", "melee_damage", 18.0));
		if (!worn[0]) showFace(e);
		Phases.Phase def = currentPhase();
		Phases.applyName(e, def);
		Phases.applySize(e, def);
		if (risingNow) {
			roared = true;
			rising = true;
			riseTick = 0;
			pause(mob, true);
		} else if (saved == null) {
			roared = false;
		} else {
			roared = true;
		}
		lastHealth = e.getHealth();
		mob.setPersistenceRequired();
		mob.setNoAi(false);
	}

	private ItemStack armored(BossContext cx, Item item, double remaining) {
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
			e.setItemSlot(ARMOR_SLOTS[i], armored(cx, ARMOR_ITEMS[i], remaining));
			worn[i] = true;
		}
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		wornDown(sword, 0.20);
		e.setItemSlot(EquipmentSlot.MAINHAND, sword);
	}

	private void adoptGear(LivingEntity e) {
		for (int i = 0; i < 4; i++) {
			ItemStack stack = e.getItemBySlot(ARMOR_SLOTS[i]);
			worn[i] = !stack.isEmpty() && stack.is(ARMOR_ITEMS[i]);
		}
	}

	private void showFace(LivingEntity e) {
		if (!e.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
		e.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.ZOMBIE_HEAD));
	}

	private void resistance(BossContext cx, LivingEntity e) {
		double[] hide = BespokeUtil.bossHide(NAME, cfg.d("boss", "base_armor", 10.0),
			cfg.d("boss", "base_toughness", 4.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR, hide[0]);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, hide[1]);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("boss", "knockback_resistance", 1.0));
		e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, true, false, false));
	}

	private void checkBreaks(BossContext cx, LivingEntity e) {
		for (int i = 0; i < 4; i++) {
			if (!worn[i]) continue;
			if (e.getItemBySlot(ARMOR_SLOTS[i]).isEmpty()) {
				worn[i] = false;
				say(cx, BREAK_LINES[i]);
				if (i == 0) showFace(e);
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
				if (i == 0) showFace(e);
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
				if (i == 0) showFace(e);
			} else {
				piece.setDamageValue(damage);
				e.setItemSlot(ARMOR_SLOTS[i], piece);
			}
		}
	}

	private void wearSword(BossContext cx, LivingEntity e) {
		LivingEntity t = cx.target();
		if (t == null || t.distanceTo(e) > 5.5) return;
		ItemStack sword = e.getItemBySlot(EquipmentSlot.MAINHAND);
		if (!sword.is(Items.DIAMOND_SWORD)) return;
		int max = sword.getMaxDamage();
		if (max <= 0) return;
		int damage = sword.getDamageValue() + 4;
		if (damage >= max) {
			e.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			say(cx, SWORD_LINE);
		} else {
			sword.setDamageValue(damage);
			e.setItemSlot(EquipmentSlot.MAINHAND, sword);
		}
	}

	private void say(BossContext cx, String line) {
		BossUtil.say(cx.level(), cx.position(), "The Hollow Lord", line, "dark_red", REACH);
	}

	// ---- ambient tick ----

	private void roar(BossContext cx) {
		Vec3 at = cx.eyePosition();
		BossUtil.sound(cx.level(), "minecraft:entity.wither.spawn", at, 4.0f, 0.6f);
		BespokeUtil.particles(cx.level(), ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 50, 1.6, 1.6, 1.6, 0.1);
		BespokeUtil.particles(cx.level(), ParticleTypes.SOUL, at.x, at.y, at.z, 34, 1.2, 1.2, 1.2, 0.1);
	}

	private void tickShield(BossContext cx) {
		shieldIn--;
		if (shieldIn > 0) return;
		shieldIn = SHIELD_EVERY;
		Vec3 feet = cx.position();
		shieldPhase += 0.22;
		Vec3 center = new Vec3(feet.x, feet.y + SHIELD_Y, feet.z);
		BespokeFx.draw(cx.level(), Look.of("minecraft:large_smoke"),
			BespokeFx.ring(center, SHIELD_RADIUS, 12, shieldPhase));
		BespokeFx.draw(cx.level(), Look.of("minecraft:smoke"),
			BespokeFx.ring(center, SHIELD_RADIUS * 0.55, 6, -shieldPhase));
	}

	private void aura(BossContext cx) {
		auraIn--;
		if (auraIn > 0) return;
		auraIn = 3;
		auraPhase += 0.28;
		Vec3 feet = cx.position();
		Vec3 chest = BespokeFx.up(feet, 2.2);
		BespokeFx.draw(cx.level(), Look.of("minecraft:soul_fire_flame"),
			BespokeFx.ring(BespokeFx.up(chest, -1.2), 1.6, 24, auraPhase));
		BespokeFx.draw(cx.level(), Look.of("minecraft:sculk_soul"),
			BespokeFx.ring(BespokeFx.up(chest, 0.8), 1.1, 16, -auraPhase));
	}

	// ---- boss loop ----

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		ServerLevel level = cx.level();
		if (!dead) {
			wornArmor.tick(cx, new WornArmor.Settings(cfg.d("boss", "armor_below_health", 0.5),
				cfg.d("boss", "armor", 12.0), cfg.d("boss", "armor_toughness", 6.0)));
		}
		if (dead) return;

		Phases.Phase def = currentPhase();
		if (rising) {
			pause(mob, true);
			BespokeRise.playRise(cx, riseTick, VOICE, NAME, def);
			if (riseTick + 1 >= BespokeRise.RISE_TICKS) {
				pause(mob, false);
				rising = false;
				cooldown = FIRST_COOLDOWN / 2;
				Phases.applySize(e, def);
				lastHealth = e.getHealth();
			} else {
				riseTick++;
			}
			updateBar(cx, def);
			return;
		}

		Phases.guard(e.getId(), phase + 1 < PHASE_SPECS.size());
		float health = e.getHealth();
		if (health < lastHealth - 1e-4f) {
			wearArmor(cx, e);
			takenHit = true;
		}
		lastHealth = health;

		updateBar(cx, def);
		if (attack != null && attack.shields()) {
			e.setPermanentlyInvulnerable(true);
		} else {
			e.setPermanentlyInvulnerable(false);
		}
		tickCourt(cx);
		if (--sizeIn <= 0) {
			sizeIn = 20;
			CompoundTag reset = new CompoundTag();
			reset.putInt("InWaterTime", 0);
			reset.putInt("DrownedConversionTime", 0);
			Fx.mergeEntityNbt(cx.server(), e, reset);
			Phases.applyName(e, def);
			Phases.applySize(e, def);
			wearSword(cx, e);
		}
		checkBreaks(cx, e);
		e.clearFire();
		e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false, false));
		tickShield(cx);
		if (!roared) {
			roared = true;
			roar(cx);
		}
		if (wornArmor.worn()) {
			immune = true;
			aura(cx);
		} else {
			immune = false;
		}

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
				recoverLeft = recoveryTicks();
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
			if (!fallen && cx.healthFraction() <= cfg.d("boss", "enrage_below_health", 0.5)) {
				Move fall = SovereignsFall.start(this, cx, rng);
				if (fall != null) {
					fallen = true;
					attack = fall;
					attackTicks = 0;
					pause(mob, true);
				}
			} else if (cooldown > 1) {
				cooldown--;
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

	private int recoveryTicks() {
		return Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.2) * 20.0));
	}

	private int nextCooldown(float fraction) {
		double rate = fraction <= cfg.d("boss", "enrage_below_health", 0.5) ? 1.3 : (phase > 0 ? 1.12 : 1.0);
		BespokeUtil.CadenceState st = new BespokeUtil.Cadence(lastCadenceChained)
			.next(new java.util.Random(rng.nextU64()), cfg, rate);
		lastCadenceChained = st.chained();
		return st.ticks();
	}

	private Move startAttack(BossContext cx) {
		if (BespokeUtil.victims(cx, ATTACK_RANGE, true).isEmpty()) return null;
		LivingEntity target = pickTarget(cx, REACH, lastTarget);
		if (target == null) return null;
		lastTarget = target.getUUID();
		boolean low = cx.healthFraction() <= cfg.d("boss", "enrage_below_health", 0.5);
		boolean courtLive = courtActive();
		List<Integer> indices = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		indices.add(0);
		weights.add(1.0);
		indices.add(1);
		weights.add(1.0);
		if (phase > 0) {
			indices.add(2);
			weights.add(0.85);
		}
		if (!courtLive) {
			indices.add(3);
			weights.add(1.0);
		}
		if (low) {
			for (int i = 0; i < indices.size(); i++) {
				if (indices.get(i) == 0 || indices.get(i) == 1) weights.set(i, weights.get(i) * 1.15);
			}
		}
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
		Move move = null;
		switch (pick) {
			case 0 -> move = CleaveMove.start(this, cx, rng, target, low);
			case 1 -> move = ScepterMove.start(this, cx, rng, target, low);
			case 2 -> move = PullMove.start(this, cx, rng, target);
			case 3 -> move = AudienceMove.start(this, cx, rng);
			default -> {
			}
		}
		if (move != null) lastAbility = pick;
		return move;
	}

	private LivingEntity pickTarget(BossContext cx, double reach, UUID last) {
		Vec3 from = cx.position();
		List<LivingEntity> options = new ArrayList<>();
		for (var p : cx.fighters(reach)) {
			if (p.isAlive()) options.add(p);
		}
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !options.contains(t) && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.distanceToSqr(from) <= reach * reach) {
			options.add(t);
		}
		if (options.isEmpty()) return null;
		double[] weights = new double[options.size()];
		double total = 0;
		for (int i = 0; i < options.size(); i++) {
			LivingEntity o = options.get(i);
			double d = o.position().distanceTo(from);
			double near = 1.0 / (1.0 + d / 12.0);
			if (last != null && o.getUUID().equals(last) && options.size() > 1) near *= 0.35;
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

	private void pause(Mob mob, boolean p) {
		if (mob == null || paused == p) return;
		paused = p;
		mob.setNoAi(p);
	}

	private void updateBar(BossContext cx, Phases.Phase def) {
		LivingEntity e = cx.entity();
		bar.show(cx, e.getHealth(), e.getMaxHealth(), def.name,
			def.barColor == null ? BossEvent.BossBarColor.RED : def.barColor, !rising && def.barColor != null);
	}

	// ---- court ----

	private boolean courtActive() {
		return mimicsLeft > 0 && !courtiers.isEmpty();
	}

	private void clearCourt(BossContext cx) {
		ServerLevel level = cx.level();
		for (Courtier c : courtiers) {
			for (Prop p : c.props) p.removeAt(level);
			c.props.clear();
		}
		courtiers.clear();
		echoes.clear();
	}

	private void callCourt(BossContext cx, int count, int mimics) {
		clearCourt(cx);
		ServerLevel level = cx.level();
		Vec3 me = cx.position();
		double k = bulk(cx);
		LivingEntity t = aimAt(cx, null, REACH);
		Vec3 aim = t != null ? t.position() : new Vec3(me.x, me.y, me.z + 1.0);
		double[] dir = BespokeFx.flatDir(me, aim);
		double[] side = {-dir[1], dir[0]};
		int n = Math.max(1, count);
		for (int i = 0; i < n; i++) {
			double sign = i % 2 == 0 ? 1.0 : -1.0;
			double ring = i / 2;
			double offset = (2.4 + 0.6 * ring) * k * sign;
			double fx = me.x + dir[0] * 1.6 * k + side[0] * offset;
			double fz = me.z + dir[1] * 1.6 * k + side[1] * offset;
			Vec3 g = BossUtil.groundBelow(level, new Vec3(fx, me.y + 1.5, fz), 3.0, 6.0);
			if (g == null) g = new Vec3(fx, me.y, fz);
			Vec3 at = BespokeFx.up(g, 0.35);
			Courtier courtier = new Courtier(at, i * 1.7);
			String[] items = {"minecraft:diamond_helmet", "minecraft:diamond_chestplate",
				"minecraft:diamond_sword"};
			double[] ys = {2.5 * k, 1.55 * k, 0.75 * k};
			double[] scales = {1.15 * k, 1.5 * k, 1.6 * k};
			for (int j = 0; j < 3; j++) {
				Prop p = KitCore.Prop.spawnAt(level, "item:" + items[j], BespokeFx.up(at, ys[j]), 0.0f, 0.0f,
					Pose.sized((float) scales[j]), Style.glowing(ECHO_GLOW).glide(3));
				if (p != null) courtier.props.add(p);
			}
			BespokeFx.puff(level, Look.of("minecraft:soul").spread(0.4, 0.9, 0.4).speed(0.06).count(12),
				BespokeFx.up(at, 1.5 * k));
			courtiers.add(courtier);
		}
		mimicsLeft = mimics;
		echoes.clear();
		courtTick = 0;
		courtK = k;
	}

	private void mimic(BossContext cx, boolean cleave, UUID target) {
		if (mimicsLeft <= 0 || courtiers.isEmpty()) return;
		mimicsLeft--;
		int delay = cfg.i("audience", "echo_delay_ticks", 10);
		delay = Math.max(2, Math.min(60, delay));
		for (int index = 0; index < courtiers.size(); index++) {
			echoes.add(new Echo(index, delay, cleave, target, courtiers.get(index).at,
				new double[] {0.0, 1.0}, 0));
		}
	}

	private void tickCourt(BossContext cx) {
		if (courtiers.isEmpty() && echoes.isEmpty()) return;
		ServerLevel level = cx.level();
		courtTick++;
		double k = courtK;
		LivingEntity aimEnt = aimAt(cx, null, REACH);
		Vec3 aim = aimEnt != null ? aimEnt.position() : null;
		for (Courtier c : courtiers) {
			if (courtTick % 2 == 0) {
				double bob = Math.sin(courtTick * 0.12 + c.phase) * 0.12 * k;
				float yaw = aim != null ? BespokeFx.yawOf(BespokeFx.flatDir(c.at, aim)) : 0.0f;
				double[] heights = {2.5 * k, 1.55 * k, 0.75 * k};
				for (int j = 0; j < c.props.size(); j++) {
					double y = j < heights.length ? heights[j] : 1.0;
					c.props.get(j).glideAt(level, BespokeFx.up(c.at, y + bob), yaw, 0.0f, true);
				}
			}
			if (courtTick % 8 == 0) {
				BespokeFx.puff(level, Look.of("minecraft:soul").spread(0.25, 0.4, 0.25).speed(0.02).count(1),
					BespokeFx.up(c.at, 1.2 * k));
			}
		}
		List<Echo> keep = new ArrayList<>();
		for (Echo echo : echoes) {
			Echo next = advanceEcho(cx, echo, k);
			if (next != null) keep.add(next);
		}
		echoes.clear();
		echoes.addAll(keep);
		if (mimicsLeft <= 0 && echoes.isEmpty()) {
			Vec3 soundAt = aim != null ? aim : (courtiers.isEmpty() ? cx.position() : courtiers.get(0).at);
			for (Courtier c : courtiers) {
				for (Prop p : c.props) {
					Vec3 at = p.positionAt(level);
					if (at != null) {
						BespokeFx.puff(level, Look.of("minecraft:poof").spread(0.2, 0.3, 0.2).speed(0.04).count(6), at);
					}
					p.removeAt(level);
				}
				c.props.clear();
			}
			courtiers.clear();
			BespokeFx.sound(level, "block.amethyst_block.chime", BespokeFx.up(soundAt, 1.0), 1.4f, 0.6f);
		}
	}

	private Echo advanceEcho(BossContext cx, Echo echo, double k) {
		if (echo.courtier >= courtiers.size()) return null;
		ServerLevel level = cx.level();
		Vec3 origin = courtiers.get(echo.courtier).at;
		int delay = echo.delay;
		if (delay > 0) {
			delay--;
			if (delay <= 6) {
				BespokeFx.draw(level, ECHO_AIM, BespokeFx.ring(BespokeFx.up(origin, 0.14), 0.9 * k, 12, delay * 0.3));
			}
			return new Echo(echo.courtier, delay, echo.cleave, echo.target, origin, echo.dir, echo.left);
		}
		double[] dir = echo.dir;
		int left = echo.left;
		if (left == 0) {
			Vec3 aimAt;
			LivingEntity focus = echo.target == null ? null : playerById(cx, echo.target);
			LivingEntity aimed = null;
			if (focus != null && focus.isAlive() && focus.position().distanceTo(origin) <= REACH * 1.5) aimed = focus;
			if (aimed == null) {
				LivingEntity alt = aimAt(cx, null, REACH * 1.5);
				if (alt != null) aimed = alt;
			}
			if (aimed != null) aimAt = aimed.position();
			else aimAt = new Vec3(origin.x, origin.y, origin.z + 1.0);
			dir = BespokeFx.flatDir(origin, aimAt);
			left = Math.max(2, cfg.i("audience", "echo_wind_ticks", 12));
			BespokeFx.sound(level, "entity.vex.charge", BespokeFx.up(origin, 1.2), 1.6f, 0.6f);
			BespokeFx.sound(level, "block.amethyst_block.chime", BespokeFx.up(origin, 1.2), 1.4f, 0.5f);
		}
		boolean locked = left <= LOCK;
		double damage = echo.cleave ? cfg.d("audience", "echo_cleave_damage", 10.5)
			: cfg.d("audience", "echo_scepter_damage", 10.5);
		if (echo.cleave) {
			double radius = cfg.d("audience", "echo_cleave_radius", 2.2) * k;
			double half = cfg.d("audience", "echo_cleave_half_angle", 1.25);
			List<Vec3> pts = BespokeFx.arcPoints(origin, dir, radius, half, 34);
			BespokeFx.draw(level, locked ? ECHO_LOCKED : ECHO_AIM, pts);
			if (left == LOCK) {
				BespokeFx.sound(level, "block.amethyst_block.chime", BespokeFx.up(origin, 1.0), 1.6f, 0.7f);
			}
			if (left <= 1) {
				arcHit(cx, origin, dir, radius, half, 2.6 * k, (float) damage, false, 0.8, 0.3);
				List<Vec3> trail = BespokeFx.arc(BespokeFx.up(origin, 0.9 * k), radius * 0.9, dir, half * 2.0, 18);
				BespokeFx.draw(level, Look.of("minecraft:soul").spread(0.2, 0.2, 0.2).count(2), trail);
				BespokeFx.sound(level, "entity.vex.ambient", BespokeFx.up(origin, 1.0), 2.0f, 0.8f);
				return null;
			}
			left--;
		} else {
			double radius = cfg.d("audience", "echo_scepter_radius", 2.4) * k;
			List<Vec3> pts = BespokeFx.discPoints(origin, radius);
			BespokeFx.draw(level, locked ? ECHO_LOCKED : ECHO_AIM, pts);
			if (left <= 1) {
				discHit(cx, origin, radius, 2.6 * k, (float) damage, false, 0.6, 0.3);
				List<Vec3> ring = BespokeFx.ring(BespokeFx.up(origin, 0.16), radius, 24, 0.0);
				BespokeFx.draw(level, Look.of("minecraft:soul").spread(0.15, 0.1, 0.15).count(2), ring);
				BespokeFx.sound(level, "entity.vex.ambient", BespokeFx.up(origin, 1.0), 2.0f, 0.7f);
				return null;
			}
			left--;
		}
		return new Echo(echo.courtier, 0, echo.cleave, echo.target, origin, dir, left);
	}

	private LivingEntity playerById(BossContext cx, UUID id) {
		for (var p : cx.level().players()) if (p.getUUID().equals(id)) return p;
		return null;
	}

	// ---- hits ----

	private static EquipmentSlot facingShield(LivingEntity entity, Vec3 from) {
		if (!(entity instanceof Player p)) return null;
		if (!p.isBlocking()) return null;
		Vec3 eye = p.getEyePosition();
		Vec3 look = p.getViewVector(1.0f);
		double tx = from.x - eye.x, tz = from.z - eye.z;
		double len = Math.sqrt(tx * tx + tz * tz);
		if (len < 0.5 || look.x * tx + look.z * tz > 0.0 || look.y > 0.5) {
			return p.getMainHandItem() == p.getUseItem() ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
		}
		return null;
	}

	private boolean land(BossContext cx, LivingEntity entity, Vec3 from, float damage, boolean soul, double push,
			double lift) {
		if (entity == null || !entity.isAlive()) return false;
		Vec3 at = entity.position();
		boolean took;
		EquipmentSlot guard = soul ? null : facingShield(entity, from);
		if (guard != null) {
			if (damage >= 3.0f) {
				int wear = 1 + (int) Math.floor(damage);
				entity.getUseItem().hurtAndBreak(wear, entity, guard);
			}
			BossUtil.sound(cx.level(), "minecraft:item.shield.block", at, SoundSource.HOSTILE, 1.0f, 0.8f);
			took = false;
		} else {
			entity.setInvulnerableTime(0);
			took = soul ? BossUtil.soul(cx.level(), entity, damage, cx.entity())
				: BossUtil.physical(cx.level(), cx.entity(), entity, damage);
		}
		double[] dir = BespokeFx.flatDir(from, at);
		double scale = took ? 1.0 : 0.35;
		if (push > 0.0 || lift > 0.0) {
			entity.push(dir[0] * push * scale, lift * scale, dir[1] * push * scale);
		}
		return took;
	}

	private void hitSparks(ServerLevel level, Vec3 at) {
		Vec3 mid = BespokeFx.up(at, 1.2);
		BespokeFx.puff(level, Look.of("minecraft:soul").spread(0.35, 0.5, 0.35).speed(0.08).count(6), mid);
		BespokeFx.puff(level, Look.of("minecraft:crit").spread(0.3, 0.3, 0.3).speed(0.1).count(4), mid);
	}

	private List<LivingEntity> within(BossContext cx, Vec3 at, double radius, double height) {
		List<LivingEntity> out = new ArrayList<>();
		for (LivingEntity e : BespokeUtil.victims(cx, REACH, true)) {
			Vec3 p = e.position();
			if (BespokeFx.flatDist(p, at) <= radius && p.y >= at.y - 1.0 && p.y <= at.y + height) out.add(e);
		}
		return out;
	}

	private void discHit(BossContext cx, Vec3 center, double radius, double height, float damage, boolean soul,
			double push, double lift) {
		for (LivingEntity e : within(cx, center, radius, height)) {
			if (land(cx, e, center, damage, soul, push, lift)) hitSparks(cx.level(), e.position());
		}
	}

	private void arcHit(BossContext cx, Vec3 center, double[] dir, double radius, double halfAngle, double height,
			float damage, boolean soul, double push, double lift) {
		double cos = Math.cos(halfAngle);
		for (LivingEntity e : within(cx, center, radius, height)) {
			Vec3 at = e.position();
			double dx = at.x - center.x, dz = at.z - center.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d > radius) continue;
			if (d > 0.35 && (dx * dir[0] + dz * dir[1]) / d < cos) continue;
			if (land(cx, e, center, damage, soul, push, lift)) hitSparks(cx.level(), at);
		}
	}

	private static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double half) {
		return BespokeFx.arcPoints(center, dir, radius, half, 34);
	}

	// ---- Cleave ----

	private final class CleaveMove implements Move {
		final double k;
		final LivingEntity focus;
		final boolean enraged;
		final double[] dir;
		final double sweep;
		final int secondBeat;
		final Vec3 me;
		final Voices sound = new Voices();
		int stage; // 0 wind, 1 second wind, 2 settle
		int left;
		int settle;
		int beat;
		Prop prop;
		double[] currentDir;

		CleaveMove(Vec3 me, double k, LivingEntity focus, boolean enraged, double[] dir, double sweep, int wind,
				int secondBeat, Prop prop) {
			this.me = me;
			this.k = k;
			this.focus = focus;
			this.enraged = enraged;
			this.dir = dir;
			this.currentDir = dir;
			this.sweep = sweep;
			this.secondBeat = secondBeat;
			this.prop = prop;
			this.left = wind;
			this.stage = 0;
		}

		static CleaveMove start(ZombieBoss boss, BossContext cx, Rng rng, LivingEntity focus, boolean enraged) {
			Vec3 me = cx.position();
			LivingEntity target = focus;
			if (target == null || !target.isAlive()) return null;
			Vec3 aim = target.position();
			if (aim.distanceTo(me) > REACH) {
				LivingEntity alt = nearestFighter(cx, REACH);
				if (alt == null) return null;
				target = alt;
				aim = alt.position();
			}
			double k = boss.bulk(cx);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, boss.cfg.i("hollow_cleave", "wind_up_ticks", 18),
				boss.cfg.i("hollow_cleave", "wind_up_jitter", 8), 0.25));
			double[] dir = BespokeFx.flatDir(me, aim);
			double sweep = rng.unit() < 0.5 ? 1.0 : -1.0;
			double half = boss.cfg.d("hollow_cleave", "half_angle", 1.31);
			Prop prop = boss.new CleaveMove(me, k, target, enraged, dir, sweep, wind, 0, null).blade(cx.level(), me, dir, half, sweep, k);
			CleaveMove move = boss.new CleaveMove(me, k, target, enraged, dir, sweep, wind,
				boss.cfg.i("hollow_cleave", "second_beat_ticks", 12), prop);
			move.sound.play(BespokeFx.up(me, 2.0 * k), CUE_CLEAVE);
			return move;
		}

		Prop blade(ServerLevel level, Vec3 me, double[] dir, double half, double sweep, double k) {
			double[] start = BespokeFx.turn(dir, -sweep * half);
			Vec3 at = BespokeFx.up(BespokeFx.ahead(me, start, 1.5 * k), 2.5 * k);
			Pose pose = Pose.sized((float) (1.7 * k)).turned(BespokeFx.quat(0.0f, 1.0f, 0.0f, 0.6f));
			return KitCore.Prop.spawnAt(level, "item:minecraft:diamond_sword", at, BespokeFx.yawOf(dir), -20.0f,
				pose, Style.glowing(GLOW).glide(2));
		}

		double arcReach() {
			return beat == 0 ? cfg.d("hollow_cleave", "reach", 2.6) : cfg.d("hollow_cleave", "second_reach", 3.1);
		}

		double arcHalf() {
			return beat == 0 ? cfg.d("hollow_cleave", "half_angle", 1.31)
				: cfg.d("hollow_cleave", "second_half_angle", 1.48);
		}

		void holdBlade(BossContext cx, Vec3 me, double[] dir, double half, boolean locked) {
			if (prop == null) return;
			double[] start = BespokeFx.turn(dir, -sweep * half);
			Vec3 at = BespokeFx.up(BespokeFx.ahead(me, start, 1.5 * k), (locked ? 2.9 : 2.5) * k);
			prop.glideAt(cx.level(), at, BespokeFx.yawOf(dir), -20.0f, true);
		}

		void cut(BossContext cx, Vec3 me, double[] dir) {
			double radius = arcReach() * k;
			double half = arcHalf();
			float damage = (float) (beat == 0 ? cfg.d("hollow_cleave", "damage", 17.0)
				: cfg.d("hollow_cleave", "second_damage", 14.0));
			arcHit(cx, me, dir, radius, half, 3.0 * k, damage, false, 1.2, 0.35);
			if (prop != null) {
				prop.removeAt(cx.level());
				prop = null;
			}
			BespokeFx.stage(cx.level(), new KitCore.Slash(BespokeFx.up(me, 0.9 * k), radius * 0.95, dir,
				sweep * half * 2.0, 6, Look.of("minecraft:soul").spread(0.25, 0.25, 0.25).count(1), 2));
			BespokeUtil.particles(cx.level(), ParticleTypes.SOUL, me.x, me.y + 1.4 * k, me.z, 18,
				radius * 0.35, 0.5, radius * 0.35, 0.08);
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(radius * 0.45, 0.2, radius * 0.45)
				.speed(0.05).count(6), BespokeFx.up(me, 0.4));
			sound.play(BespokeFx.up(me, 1.4 * k), SWEEP_SCORE);
			if (beat == 0) mimic(cx, true, focus == null ? null : focus.getUUID());
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			Vec3 me = this.me;
			double k = this.k;
			if (stage == 0 || stage == 1) {
				boolean locked = left <= LOCK;
				if (!locked) {
					LivingEntity aim = aimAt(cx, focus, REACH * 1.5);
					if (aim != null) currentDir = BespokeFx.flatDir(me, aim.position());
				}
				double[] dir = currentDir;
				List<Vec3> pts = arcPoints(me, dir, arcReach() * k, arcHalf());
				BespokeFx.draw(level, locked ? LOCKED : AIM, pts);
				holdBlade(cx, me, dir, arcHalf(), locked);
				if (left == LOCK) {
					if (stage == 0) BespokeFx.sound(level, "item.trident.throw", BespokeFx.up(me, 1.6 * k), 1.6f, 0.6f);
					else BespokeFx.sound(level, "item.trident.throw", BespokeFx.up(me, 1.6 * k), 1.8f, 0.5f);
				}
				if (left <= 1) {
					cut(cx, me, dir);
					if (stage == 0 && enraged) {
						beat = 1;
						sound.play(BespokeFx.up(me, 1.8 * k), SECOND_SCORE);
						prop = blade(level, me, dir, cfg.d("hollow_cleave", "second_half_angle", 1.48), sweep, k);
						stage = 1;
						left = Math.max(LOCK + 2, secondBeat);
					} else {
						stage = 2;
						settle = 13;
					}
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (settle % 5 == 0) {
				BespokeFx.puff(level, Look.of("minecraft:smoke").spread(0.6, 0.25, 0.6).speed(0.02).count(3),
					BespokeFx.up(me, 0.3 * k));
			}
			sound.tick(level);
			if (settle <= 1) return true;
			settle--;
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

	// ---- Scepter ----

	private final class ScepterMove implements Move {
		final double k;
		final LivingEntity focus;
		final boolean enraged;
		final Vec3 me;
		final double[] dir;
		final List<LivingEntity> hitIds = new ArrayList<>();
		final Voices sound = new Voices();
		int stage; // 0 wind, 1 ring, 2 second wind, 3 settle
		int left;
		int total;
		int pulse;
		int ringT;
		int settle;
		int tick;
		Prop prop;
		boolean propPlanted;

		ScepterMove(Vec3 me, double k, LivingEntity focus, boolean enraged, double[] dir, int wind, Prop prop) {
			this.me = me;
			this.k = k;
			this.focus = focus;
			this.enraged = enraged;
			this.dir = dir;
			this.prop = prop;
			this.left = wind;
			this.total = wind;
			this.stage = 0;
		}

		static ScepterMove start(ZombieBoss boss, BossContext cx, Rng rng, LivingEntity focus, boolean enraged) {
			Vec3 me = cx.position();
			LivingEntity target = focus;
			if (target == null || !target.isAlive()) return null;
			Vec3 aim = target.position();
			if (aim.distanceTo(me) > REACH) {
				LivingEntity alt = nearestFighter(cx, REACH);
				if (alt == null) return null;
				target = alt;
				aim = alt.position();
			}
			double k = boss.bulk(cx);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, 19, 6, 0.2));
			double[] dir = BespokeFx.flatDir(me, aim);
			Pose pose = Pose.sized((float) (1.2 * k)).turned(BespokeFx.quat(0.0f, 0.0f, 1.0f, -0.35f));
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "item:minecraft:mace", BespokeFx.up(me, 2.6 * k), 0.0f, 0.0f,
				pose, Style.glowing(GLOW).glide(3));
			ScepterMove move = boss.new ScepterMove(me, k, target, enraged, dir, wind, prop);
			move.sound.play(BespokeFx.up(me, 2.0 * k), CUE_SCEPTER);
			return move;
		}

		double[] annulus(int p) {
			if (p == 0) {
				return new double[] {cfg.d("hollow_scepter", "ring_start", 0.6) * k,
					cfg.d("hollow_scepter", "ring_end", 3.25) * k};
			}
			return new double[] {cfg.d("hollow_scepter", "second_start", 1.6) * k,
				cfg.d("hollow_scepter", "second_end", 3.9) * k};
		}

		void drawAnnulus(BossContext cx, Vec3 me, int p, boolean locked, int tt) {
			double[] a = annulus(p);
			double inner = a[0], outer = a[1];
			Vec3 ground = BespokeFx.up(me, 0.12);
			List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, outer, 40, 0.0));
			pts.addAll(BespokeFx.ring(ground, inner, 20, 0.0));
			double mid = (inner + outer) * 0.5;
			pts.addAll(BespokeFx.ring(ground, mid, 28, tt * 0.1));
			BespokeFx.draw(cx.level(), locked ? LOCKED : AIM, pts);
		}

		boolean ringTick(BossContext cx, Vec3 me, int p, int tt) {
			double[] a = annulus(p);
			double inner = a[0], outer = a[1];
			int ticks = Math.max(4, cfg.i("hollow_scepter", "ring_ticks", 16));
			double kt = BespokeFx.easeOut((tt + 1) / (double) ticks);
			double r = inner + (outer - inner) * kt;
			double band = cfg.d("hollow_scepter", "ring_band", 0.5) * k;
			Vec3 ground = BespokeFx.up(me, 0.15);
			BespokeFx.draw(cx.level(), LOCKED, BespokeFx.ring(ground, r, 36, 0.0));
			BespokeFx.draw(cx.level(), AIM, BespokeFx.ring(ground, Math.max(r - band * 0.7, 0.1), 24, 0.0));
			double height = 2.8 * k;
			float damage = (float) (p == 0 ? cfg.d("hollow_scepter", "damage", 18.0)
				: cfg.d("hollow_scepter", "second_damage", 14.0));
			for (LivingEntity e : within(cx, me, outer, height)) {
				if (hitIds.contains(e)) continue;
				double d = BespokeFx.flatDist(e.position(), me);
				double low = Math.max(r - band, inner);
				double high = Math.min(r + band, outer);
				if (d >= low && d <= high) {
					hitIds.add(e);
					if (land(cx, e, me, damage, false, 0.8, 0.3)) hitSparks(cx.level(), e.position());
				}
			}
			return tt + 1 >= ticks;
		}

		void settleProp(BossContext cx) {
			if (propPlanted) return;
			propPlanted = true;
			if (prop != null) {
				Vec3 at = BespokeFx.ahead(me, dir, 0.8 * k);
				prop.glideAt(cx.level(), BespokeFx.up(at, 0.6 * k), 90.0f, 25.0f, true);
				Pose pose = Pose.sized((float) (1.4 * k)).turned(BespokeFx.quat(0.0f, 0.0f, 1.0f, 0.45f));
				prop.poseAt(cx.level(), pose, 6);
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			Vec3 me = this.me;
			double k = this.k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				drawAnnulus(cx, me, 0, locked, tick);
				if (prop != null) {
					double size = locked ? 1.45 : 1.2;
					prop.glideAt(level, BespokeFx.up(me, 2.6 * k + Math.sin(left * 0.02) * 0.06));
					if (locked && left == LOCK) {
						prop.poseAt(level, Pose.sized((float) (size * k))
							.turned(BespokeFx.quat(0.0f, 0.0f, 1.0f, -0.5f)), 6);
					}
				}
				if (left == LOCK) {
					BespokeFx.sound(level, "block.anvil.place", BespokeFx.up(me, 1.2 * k), 2.0f, 0.5f);
				}
				if (left <= 1) {
					sound.play(me, SLAM_SCORE);
					settleProp(cx);
					BespokeFx.flash(level, BespokeFx.up(me, 0.5), 0xD8F6FF);
					KitCore.Debris.burstAt(level, "minecraft:stone", me, 4, 0.4, 0.28f, rng);
					BespokeFx.stage(level, new KitCore.Shockwave(me,
						cfg.d("hollow_scepter", "ring_end", 3.25) * k + 1.5, 10, AIM));
					mimic(cx, false, focus == null ? null : focus.getUUID());
					hitIds.clear();
					stage = 1;
					pulse = 0;
					ringT = 0;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				if (ringT == 0) sound.play(me, RING_BEAT_SCORE);
				boolean done = ringTick(cx, me, pulse, ringT);
				if (done) {
					if (enraged && pulse == 0) {
						sound.play(BespokeFx.up(me, 1.6 * k), SCEPTER_SECOND_SCORE);
						stage = 2;
						left = 10;
					} else {
						stage = 3;
						settle = 13;
					}
				} else {
					ringT++;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 2) {
				boolean locked = left <= LOCK;
				drawAnnulus(cx, me, 1, locked, tick);
				if (left <= 1) {
					hitIds.clear();
					stage = 1;
					pulse = 1;
					ringT = 0;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (settle % 5 == 0) {
				BespokeFx.puff(level, Look.of("minecraft:smoke").spread(0.6, 0.25, 0.6).speed(0.02).count(3),
					BespokeFx.up(me, 0.3));
			}
			sound.tick(level);
			if (settle <= 1) {
				if (prop != null) {
					prop.removeAt(level);
					prop = null;
				}
				return true;
			}
			settle--;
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

	// ---- Audience ----

	private final class AudienceMove implements Move {
		final double k;
		final int courtiersCount;
		final int mimics;
		final Voices sound = new Voices();
		int left;
		int total;
		int tick;
		int leave;
		boolean leaving;

		AudienceMove(double k, int courtiersCount, int mimics, int total) {
			this.k = k;
			this.courtiersCount = courtiersCount;
			this.mimics = mimics;
			this.left = total;
			this.total = total;
		}

		static AudienceMove start(ZombieBoss boss, BossContext cx, Rng rng) {
			if (aimAtStatic(cx) == null) return null;
			double k = boss.bulk(cx);
			int boost = boss.phase > 0 ? 1 : 0;
			int count = Math.min(4, boss.cfg.i("audience", "courtiers", 2) + boost);
			int mimics = boss.cfg.i("audience", "mimics", 3) + boost;
			int jitter = (int) (rng.unit() * 8.0);
			int total = Math.max(10, Math.min(200, boss.cfg.i("audience", "channel_ticks", 40))) + jitter;
			boss.takenHit = false;
			AudienceMove move = boss.new AudienceMove(k, count, mimics, total);
			move.sound.play(BespokeFx.up(cx.position(), 1.6 * k), CUE_AUDIENCE);
			return move;
		}

		static LivingEntity aimAtStatic(BossContext cx) {
			Vec3 from = cx.position();
			LivingEntity best = null;
			double bestD = Double.MAX_VALUE;
			for (var p : cx.fighters(REACH)) {
				double d = p.position().distanceTo(from);
				if (d < bestD) {
					bestD = d;
					best = p;
				}
			}
			if (best != null) return best;
			LivingEntity t = cx.target();
			if (t != null && t.isAlive() && !BespokeUtil.isAlly(cx.entity(), t)
					&& t.position().distanceTo(from) <= REACH) return t;
			return null;
		}

		List<Vec3> flankSpots(BossContext cx, Vec3 me) {
			LivingEntity t = aimAtStatic(cx);
			Vec3 aim = t != null ? t.position() : new Vec3(me.x, me.y, me.z + 1.0);
			double[] dir = BespokeFx.flatDir(me, aim);
			double[] side = {-dir[1], dir[0]};
			List<Vec3> spots = new ArrayList<>();
			int n = Math.max(1, courtiersCount);
			for (int i = 0; i < n; i++) {
				double sign = i % 2 == 0 ? 1.0 : -1.0;
				double offset = (2.4 + 0.6 * (i / 2)) * k * sign;
				double fx = me.x + dir[0] * 1.6 * k + side[0] * offset;
				double fz = me.z + dir[1] * 1.6 * k + side[1] * offset;
				Vec3 g = BossUtil.groundBelow(cx.level(), new Vec3(fx, me.y + 1.5, fz), 3.0, 6.0);
				if (g == null) g = new Vec3(fx, me.y, fz);
				spots.add(BespokeFx.up(g, 0.35));
			}
			return spots;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			Vec3 me = cx.position();
			double k = this.k;
			if (!leaving) {
				List<Vec3> spots = flankSpots(cx, me);
				if (takenHit) {
					takenHit = false;
					sound.play(BespokeFx.up(me, 1.4 * k), SHATTER_SCORE);
					for (Vec3 spot : spots) {
						BespokeFx.flash(level, BespokeFx.up(spot, 1.2 * k), 0x3FD6C8);
						BespokeFx.puff(level, Look.of("minecraft:poof").spread(0.5, 0.9, 0.5).speed(0.06).count(10),
							BespokeFx.up(spot, 1.2 * k));
					}
					leaving = true;
					leave = 12;
					sound.tick(level);
					return false;
				}
				double frac = 1.0 - left / (double) Math.max(1, total);
				Vec3 ground = BespokeFx.up(me, 0.14);
				double r = (2.2 - 0.9 * frac) * k;
				BespokeFx.draw(level, left <= LOCK ? ECHO_LOCKED : ECHO_AIM,
					BespokeFx.ring(ground, r, 26, tick * 0.2));
				for (int i = 0; i < spots.size(); i++) {
					Vec3 spot = spots.get(i);
					BespokeFx.draw(level, left <= LOCK ? ECHO_LOCKED : ECHO_AIM,
						BespokeFx.ring(BespokeFx.up(spot, 0.05), (0.5 + 0.6 * frac) * k, 16, tick * 0.15 + i));
					if (tick % 4 == 0) {
						List<Vec3> column = BespokeFx.helix(BespokeFx.up(spot, 0.1), 0.35 * k, 2.4 * k * frac, 2.0,
							tick * 0.2, 10);
						BespokeFx.draw(level, left <= LOCK ? ECHO_LOCKED : ECHO_AIM, column);
					}
				}
				if (left <= 1) {
					callCourt(cx, courtiersCount, mimics);
					sound.play(BespokeFx.up(me, 1.5 * k), CALL_SCORE);
					BespokeFx.flash(level, BespokeFx.up(me, 1.4 * k), 0x3FD6C8);
					for (Vec3 spot : spots) {
						BespokeFx.puff(level, Look.of("minecraft:soul").spread(0.5, 1.0, 0.5).speed(0.08).count(16),
							BespokeFx.up(spot, 1.4 * k));
					}
					leaving = true;
					leave = 14;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			sound.tick(level);
			if (leave <= 1) return true;
			leave--;
			return false;
		}
	}

	// ---- Soul Pull ----

	private final class PullMove implements Move {
		final double k;
		final Vec3 me;
		final Voices sound = new Voices();
		int stage; // 0 wind, 1 burst wind, 2 leave
		int left;
		int leave;
		int tick;

		PullMove(Vec3 me, double k, int wind) {
			this.me = me;
			this.k = k;
			this.left = wind;
		}

		static PullMove start(ZombieBoss boss, BossContext cx, Rng rng, LivingEntity focus) {
			if (focus == null || !focus.isAlive() || focus.position().distanceTo(cx.position()) > REACH) {
				if (nearestFighter(cx, REACH) == null) return null;
			}
			Vec3 me = cx.position();
			double k = boss.bulk(cx);
			int wind = Math.max(LOCK + 2, BespokeFx.windup(rng, 18, 6, 0.25));
			PullMove move = boss.new PullMove(me, k, wind);
			move.sound.play(BespokeFx.up(me, 1.5 * k), CUE_PULL);
			BespokeFx.stage(cx.level(), new KitCore.Vortex(BespokeFx.up(me, 1.2 * k),
				boss.cfg.d("soul_pull", "pull_radius", 5.25) * k, 1.5 * k, wind, 8, true,
				Look.of("minecraft:soul")));
			return move;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			Vec3 me = this.me;
			double k = this.k;
			double height = 3.0 * k;
			if (stage == 0) {
				boolean locked = left <= LOCK;
				double radius = cfg.d("soul_pull", "pull_radius", 5.25) * k;
				Vec3 ground = BespokeFx.up(me, 0.12);
				List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, 44, 0.0));
				pts.addAll(BespokeFx.ring(ground, radius * 0.66, 28, tick * 0.08));
				pts.addAll(BespokeFx.ring(ground, radius * 0.33, 18, -tick * 0.12));
				BespokeFx.draw(level, locked ? LOCKED : AIM, pts);
				if (left == LOCK) {
					BespokeFx.sound(level, "block.anvil.place", BespokeFx.up(me, 1.2 * k), 1.8f, 0.5f);
				}
				if (left <= 1) {
					Vec3 eyes = cx.eyePosition();
					double yank = cfg.d("soul_pull", "yank", 1.9);
					for (LivingEntity e : within(cx, me, radius, height)) {
						if (!cx.entity().hasLineOfSight(e)) continue;
						double[] to = BespokeFx.flatDir(BespokeFx.up(e.position(), 1.0), eyes);
						e.push(to[0] * yank, 0.26, to[1] * yank);
						Vec3 at = e.position();
						List<Vec3> trail = BespokeFx.line(BespokeFx.up(at, 1.0), eyes, 10);
						BespokeFx.draw(level, Look.of("minecraft:sculk_soul").spread(0.1, 0.1, 0.1).count(1), trail);
					}
					sound.play(BespokeFx.up(me, 1.4 * k), YANK_SCORE);
					stage = 1;
					left = Math.max(2, cfg.i("soul_pull", "burst_wind_ticks", 11));
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				boolean locked = left <= LOCK;
				double radius = cfg.d("soul_pull", "burst_radius", 2.5) * k;
				BespokeFx.draw(level, locked ? LOCKED : AIM, BespokeFx.discPoints(me, radius));
				if (left == LOCK) {
					BespokeFx.sound(level, "entity.wither.hurt", BespokeFx.up(me, 1.0 * k), 1.8f, 0.5f);
				}
				if (left <= 1) {
					float damage = (float) cfg.d("soul_pull", "burst_damage", 14.0);
					discHit(cx, me, radius, 3.2 * k, damage, true, 1.0, 0.5);
					Vec3 center = BespokeFx.up(me, 1.0 * k);
					BespokeFx.flash(level, center, 0xD8F6FF);
					BespokeFx.stage(level, new KitCore.Shockwave(me, radius + 2.5, 12, Look.of("minecraft:soul")));
					BespokeFx.puff(level, Look.of("minecraft:soul").spread(radius * 0.5, 0.6, radius * 0.5)
						.speed(0.1).count(22), center);
					BespokeFx.puff(level, Look.of("minecraft:sculk_soul").spread(radius * 0.4, 0.5, radius * 0.4)
						.speed(0.06).count(14), center);
					sound.play(center, BURST_SCORE);
					stage = 2;
					leave = 10;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			sound.tick(level);
			if (leave <= 1) return true;
			leave--;
			return false;
		}
	}

	// ---- Sovereign's Fall ----

	private final class SovereignsFall implements Move {
		final double k;
		final Vec3 spot;
		final double radius;
		final Voices sound = new Voices();
		int stage; // 0 rise, 1 fall, 2 settle
		int left;
		int riseT;
		int fallT;
		int settle;
		int tick;
		Prop prop;

		SovereignsFall(Vec3 spot, double k, double radius, int rise, Prop prop) {
			this.spot = spot;
			this.k = k;
			this.radius = radius;
			this.left = rise;
			this.prop = prop;
		}

		static SovereignsFall start(ZombieBoss boss, BossContext cx, Rng rng) {
			LivingEntity target = pickTargetStatic(cx, rng);
			if (target == null) return null;
			Vec3 at = target.position();
			Vec3 g = BossUtil.groundBelow(cx.level(), at, 3.0, 10.0);
			Vec3 spot = g != null ? g : at;
			double k = boss.bulk(cx);
			double radius = boss.cfg.d("sovereign_fall", "radius", 4.0) * k;
			Vec3 high = BespokeFx.up(spot, 6.5 * k);
			Pose pose = Pose.blockCentred((float) (0.6 * k), (float) (0.6 * k), (float) (0.6 * k))
				.turned(BespokeFx.quat(0.4f, 1.0f, 0.3f, 0.8f));
			Prop prop = KitCore.Prop.spawnAt(cx.level(), "block:minecraft:crying_obsidian", high, 0.0f, 0.0f,
				pose, Style.glowing(GLOW).glide(2));
			int rise = Math.max(LOCK + 2, boss.cfg.i("sovereign_fall", "rise_ticks", 22));
			SovereignsFall fall = boss.new SovereignsFall(spot, k, radius, rise, prop);
			fall.sound.play(high, CUE_FALL);
			BespokeFx.stage(cx.level(), new KitCore.Vortex(high, radius, 4.0,
				Math.max(4, boss.cfg.i("sovereign_fall", "rise_ticks", 22)), 6, true,
				Look.of("minecraft:sculk_soul")));
			return fall;
		}

		Vec3 sunAt() {
			return BespokeFx.up(spot, 6.5 * k + 2.0);
		}

		void mark(BossContext cx, boolean locked, double frac) {
			Vec3 ground = BespokeFx.up(spot, 0.12);
			List<Vec3> pts = new ArrayList<>(BespokeFx.ring(ground, radius, 46, 0.0));
			double inner = Math.max(radius * Math.max(0.0, frac), 0.5);
			int n = Math.min(36, (int) (36.0 * frac) + 6);
			pts.addAll(BespokeFx.ring(ground, inner, n, tick * 0.1));
			BespokeFx.draw(cx.level(), locked ? LOCKED : AIM, pts);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			double k = this.k;
			if (stage == 0) {
				int total = Math.max(LOCK + 2, cfg.i("sovereign_fall", "rise_ticks", 22));
				double frac = 1.0 - left / (double) total;
				boolean locked = left <= LOCK;
				mark(cx, locked, frac);
				Vec3 high = sunAt();
				if (prop != null) {
					prop.glideAt(level, high);
					if (left == total - 1) {
						prop.poseAt(level, Pose.blockCentred((float) (1.1 * k), (float) (1.1 * k), (float) (1.1 * k))
							.turned(BespokeFx.quat(0.4f, 1.0f, 0.3f, 2.4f)), Math.min(total, 59));
					}
				}
				if (tick % 3 == 0) {
					BespokeFx.puff(level, Look.of("minecraft:sculk_soul").spread(0.6, 0.6, 0.6).speed(0.04).count(3),
						high);
				}
				if (left == LOCK) {
					BespokeFx.sound(level, "block.respawn_anchor.charge", BespokeFx.up(spot, 0.5), 3.0f, 0.5f);
					BespokeFx.flash(level, high, 0xD8F6FF);
				}
				if (left <= 1) {
					sound.play(sunAt(), FALL_SCORE);
					stage = 1;
					fallT = 0;
				} else {
					left--;
				}
				sound.tick(level);
				return false;
			}
			if (stage == 1) {
				int ticks = Math.max(6, cfg.i("sovereign_fall", "fall_ticks", 38));
				mark(cx, true, 1.0);
				double kf = (fallT + 1) / (double) ticks;
				double down = kf * kf;
				Vec3 at = BespokeFx.up(spot, (6.5 * k + 2.0) * (1.0 - down) + 1.2 * k * down);
				if (prop != null) prop.glideAt(level, at);
				BespokeFx.puff(level, Look.of("minecraft:soul").spread(0.5, 0.7, 0.5).speed(0.05).count(4), at);
				if (fallT % 3 == 0) {
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.7, 0.7, 0.7).speed(0.03).count(3),
						at);
					BespokeFx.sound(level, "block.fire.ambient", at, 2.5f, 0.4f);
				}
				if (fallT + 1 >= ticks) {
					float damage = (float) cfg.d("sovereign_fall", "damage", 15.0);
					float edge = (float) cfg.d("sovereign_fall", "edge_share", 0.45);
					if (prop != null) {
						prop.removeAt(level);
						prop = null;
					}
					for (LivingEntity e : within(cx, spot, radius, 4.0 * k)) {
						double d = BespokeFx.flatDist(e.position(), spot);
						if (d > radius) continue;
						float share = (float) (1.0 - (1.0 - edge) * (d / radius));
						if (land(cx, e, spot, damage * share, true, 1.2, 0.6)) hitSparks(level, e.position());
					}
					BespokeFx.flash(level, BespokeFx.up(spot, 1.2), 0xD8F6FF);
					KitCore.blastAt(level, cx.entity(), BespokeFx.up(spot, 0.6),
						new KitCore.Blast(8.0f, "minecraft:explosion_emitter", "minecraft:entity.generic.explode",
							new Object[] {"minecraft:soul", 4}, new Object[] {"minecraft:large_smoke", 3},
							new Object[] {"minecraft:squid_ink", 2}));
					BespokeFx.stage(level, new KitCore.Shockwave(spot, radius + 4.0, 16, AIM));
					BespokeFx.stage(level, new KitCore.Column(spot, 5.0 * k, 1.0 * k, 6, 14,
						Look.of("minecraft:sculk_soul").spread(0.3, 0.5, 0.3)));
					KitCore.Debris.burstAt(level, "minecraft:crying_obsidian", spot, 8, 0.7, 0.4f, rng);
					BespokeFx.puff(level, Look.of("minecraft:soul").spread(radius * 0.5, 0.8, radius * 0.5)
						.speed(0.12).count(36), BespokeFx.up(spot, 1.0));
					sound.play(spot, IMPACT_SCORE);
					stage = 2;
					settle = 16;
				} else {
					fallT++;
				}
				sound.tick(level);
				return false;
			}
			if (settle % 5 == 0) {
				BespokeFx.puff(level, Look.of("minecraft:smoke").spread(1.2, 0.3, 1.2).speed(0.02).count(3),
					BespokeFx.up(spot, 0.3));
			}
			sound.tick(level);
			if (settle <= 1) return true;
			settle--;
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

	private static LivingEntity pickTargetStatic(BossContext cx, Rng rng) {
		Vec3 from = cx.position();
		List<LivingEntity> options = new ArrayList<>();
		for (var p : cx.fighters(REACH)) if (p.isAlive()) options.add(p);
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !options.contains(t) && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.distanceToSqr(from) <= REACH * REACH) options.add(t);
		if (options.isEmpty()) return null;
		double[] w = new double[options.size()];
		double total = 0;
		for (int i = 0; i < options.size(); i++) {
			double d = options.get(i).position().distanceTo(from);
			w[i] = 1.0 / (1.0 + d / 12.0);
			total += w[i];
		}
		double pick = rng.unit() * total;
		LivingEntity chosen = options.get(options.size() - 1);
		for (int i = 0; i < options.size(); i++) {
			pick -= w[i];
			if (pick < 0) {
				chosen = options.get(i);
				break;
			}
		}
		if (cx.entity() instanceof Mob m) m.setTarget(chosen);
		return chosen;
	}

	private static LivingEntity nearestFighter(BossContext cx, double reach) {
		Vec3 from = cx.position();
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

	// ---- death / cleanup / hooks ----

	private void die(BossContext cx) {
		if (dead) return;
		dead = true;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (cx.entity() instanceof Mob m) pause(m, false);
		bar.hide(cx);
		wornArmor.clear(cx.entity());
		clearCourt(cx);
		takenHit = false;
		Vec3 at = cx.position();
		BespokeRiteShows.startHollowDeath(cx.level(), new Vec3(at.x, at.y + 2.0, at.z));
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (dead) return;
		LivingEntity e = cx.entity();
		Phases.Phase phaseDef = currentPhase();
		die(cx);
		BossUtil.say(cx.level(), e.position(), phaseDef.speaker("The Hollow Lord"), phaseDef.deathLine,
			phaseDef.textColor, REACH);
		int next = phase + 1;
		String damageType = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(damageType) || "minecraft:out_of_world".equals(damageType);
		boolean rises = next < PHASE_SPECS.size() && !hard;
		if (rises) {
			Phases.takeFair(e.getId());
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			int delay = (int) Math.round(nextDef.delay * (0.8 + rng.unit() * 0.4));
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:zombie", e.position(), next,
				Math.max(40, delay));
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker("The Hollow Lord");
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.LordOfEchoes();
			Phases.schedule(rise);
		}
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return phase >= PHASE_SPECS.size() - 1;
	}

	@Override
	public boolean acceptsDamage(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (wornArmor.worn()) {
			String type = BossUtil.damageTypeId(source);
			if (type.equals("minecraft:arrow") || type.equals("minecraft:trident")
					|| type.equals("minecraft:snowball") || type.equals("minecraft:egg")
					|| type.equals("minecraft:thrown") || type.equals("minecraft:mob_projectile")) {
				return false;
			}
		}
		return true;
	}

	@Override
	public void onDamagePost(BossContext cx, net.minecraft.world.damagesource.DamageSource source, float healthDamage) {
		if (healthDamage > 0f) takenHit = true;
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising || (attack != null && attack.shields());
	}

	@Override
	public void cleanUp(BossContext cx) {
		wornArmor.clear(cx.entity());
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (cx.entity() instanceof Mob m) pause(m, false);
		bar.removeAll();
		clearCourt(cx);
		takenHit = false;
		Phases.guard(cx.entity().getId(), false);
		Phases.clearSize(cx.entity());
		LivingEntity e = cx.entity();
		e.removeEffect(MobEffects.FIRE_RESISTANCE);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, 3.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 2.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0.0);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, 0.0);
		e.setPermanentlyInvulnerable(false);
	}
}
