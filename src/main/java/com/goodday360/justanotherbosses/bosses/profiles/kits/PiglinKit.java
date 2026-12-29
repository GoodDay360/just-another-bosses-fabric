package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.ConfigManager;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Hoardkeeper (rust/src/bosses/piglin): The Toll coins/armor and four gold moves. */
public final class PiglinKit implements Kit {
	static final double REACH = 40.0;
	static final int AIM_RGB = 0xE0A92A;
	static final int LOCKED_RGB = 0xFFF4C2;
	static final int GLOW = 0xF2C230;
	static final int LOCK = 7;
	static final Identifier ARMOR_ID = Identifier.fromNamespaceAndPath(ConfigManager.MOD_ID, "toll_armor");
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.3f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.6f);
	static final KitCore.Look GOLD = KitCore.Look.of("minecraft:glow").spread(0.25, 0.25, 0.25).speed(0.03).count(1);
	static final KitCore.Blast GOLD_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion", "minecraft:entity.piglin.celebrate",
		new Object[] {"minecraft:enchanted_hit", 3}, new Object[] {"minecraft:poof", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.piglin.celebrate", 0.55f, 4.0f),
		KitCore.hit(0, "block.bell.resonate", 0.6f, 4.0f),
		KitCore.roll(3, "block.amethyst_block.chime", 0.65f, 2.5f, 4, 4, 0.06f),
		KitCore.hit(14, "item.goat_horn.sound.7", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.piglin.angry", 0.5f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.7", 0.55f, 4.5f),
		KitCore.roll(3, "item.armor.equip_gold", 0.6f, 2.5f, 4, 4, 0.05f),
		KitCore.hit(38, "block.anvil.land", 0.55f, 3.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.piglin.death", 0.55f, 4.0f),
		KitCore.hit(0, "block.netherite_block.break", 0.55f, 3.5f),
		KitCore.roll(4, "item.armor.equip_gold", 0.6f, 2.0f, 4, 5, -0.05f),
		KitCore.hit(18, "block.bell.resonate", 0.55f, 3.0f));

	static final KitCore.Note[] TOLL_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "block.bell.resonate", 0.65f, 3.5f),
		KitCore.roll(3, "block.amethyst_block.chime", 0.7f, 2.0f, 3, 5, 0.06f));
	static final KitCore.Note[] TOLL_BURST = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground", 0.6f, 3.5f),
		KitCore.hit(0, "entity.piglin.celebrate", 0.65f, 3.0f),
		KitCore.roll(2, "entity.experience_orb.pickup", 0.8f, 2.5f, 4, 2, 0.1f));
	static final KitCore.Note[] LANES_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "block.anvil.use", 0.65f, 3.0f),
		KitCore.roll(4, "entity.piglin_brute.angry", 0.6f, 2.5f, 2, 5, 0.05f));
	static final KitCore.Note[] LANES_FLOOD = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.6f, 3.5f),
		KitCore.hit(0, "block.netherite_block.break", 0.55f, 3.0f),
		KitCore.roll(2, "entity.experience_orb.pickup", 0.8f, 2.5f, 3, 2, 0.08f));
	static final KitCore.Note[] CAGE_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "block.chain.place", 0.65f, 3.0f),
		KitCore.roll(4, "block.netherite_block.place", 0.6f, 2.0f, 2, 6, 0.06f));
	static final KitCore.Note[] CAGE_RISE = KitCore.score(
		KitCore.hit(0, "block.iron_trapdoor.close", 0.55f, 3.5f),
		KitCore.hit(0, "block.anvil.land", 0.6f, 3.5f),
		KitCore.roll(2, "entity.piglin_brute.angry", 0.65f, 2.5f, 2, 4, 0.05f));
	static final KitCore.Note[] CHAIN_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin.angry", 0.55f, 3.5f),
		KitCore.hit(0, "block.chain.place", 0.65f, 3.0f),
		KitCore.roll(4, "block.chain.break", 0.7f, 2.5f, 2, 5, 0.06f));
	static final KitCore.Note[] CHAIN_HOOK = KitCore.score(
		KitCore.hit(0, "block.chain.break", 0.6f, 3.0f),
		KitCore.hit(0, "entity.piglin.celebrate", 0.65f, 3.0f),
		KitCore.hit(2, "entity.player.attack.knockback", 0.7f, 2.5f));

	static final class TollSettings {
		int coinTicks, magnetDelay, armorTicks, speedTicks, maxStacks;
		double magnetSpeed, absorbRadius, pickupRadius, armorPerCoin;
	}

	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private static final class Coin {
		Vec3 at;
		int left, delay;
		KitCore.Prop prop;
	}
	private static final class Stack {
		int left;
		KitCore.Prop prop;
	}
	private final List<Coin> coins = new ArrayList<>();
	private final List<Stack> stacks = new ArrayList<>();
	private final List<Vec3> pendingDrops = new ArrayList<>();
	private boolean started;
	private double spin, armorApplied, k = 1.0;
	private int tick, flash;
	private KitCore.Playing turnSound;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 52;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.GOLDEN_HELMET, "Crown of the Hoard");
		equip(e, EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE, "Gilded Plate");
		equip(e, EquipmentSlot.MAINHAND, Items.GOLDEN_AXE, "The Hoardkeeper's Axe");
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 ground = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, radius, 26, 0.0));
		pts.addAll(KitCore.ring(ground, radius * 0.55, 14, 0.0));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		Vec3 from = KitCore.up(center, 0.12);
		double hw = Math.max(half, 0.25);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, length, hw, 10, 3));
		Vec3 mid = KitCore.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * hw, 0.0, dir[0] * hw);
		pts.addAll(KitCore.line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	static List<Vec3> ringPoints(Vec3 center, double radius, double half) {
		Vec3 ground = KitCore.up(center, 0.12);
		double inner = Math.max(radius - half, 0.2);
		double outer = radius + half;
		List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, outer, 30, 0.0));
		pts.addAll(KitCore.ring(ground, inner, 26, 0.0));
		return pts;
	}

	static void drawDanger(KitHost h, List<Vec3> pts, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, pts, true);
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.0);
		KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.3, 0.4, 0.3).speed(0.06).count(6), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(0.3, 0.3, 0.3).speed(0.04).count(4), mid, true);
	}

	static List<LivingEntity> discHit(KitHost h, Vec3 center, double radius, double height, KitCore.Blow blow) {
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			if (KitCore.land(h, e, center, blow)) {
				struck.add(e);
				hitSparks(h, e.position());
			}
		}
		return struck;
	}

	static List<LivingEntity> laneHit(KitHost h, Vec3 from, double[] dir, double length, double half,
			double height, KitCore.Blow blow) {
		Vec3 mid = KitCore.ahead(from, dir, length / 2.0);
		List<LivingEntity> struck = new ArrayList<>();
		for (LivingEntity e : KitCore.within(h, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!KitCore.onLane(from, dir, length, half, at)) continue;
			if (at.y < from.y - 1.0 || at.y > from.y + height) continue;
			if (KitCore.land(h, e, from, blow)) {
				struck.add(e);
				hitSparks(h, at);
			}
		}
		return struck;
	}

	private TollSettings tollSettings(KitHost h) {
		Values v = h.values();
		TollSettings s = new TollSettings();
		s.coinTicks = Math.max(20, (int) Math.round(v.ranged("the_toll.coin_seconds", 6.0, 0.0, 600.0) * 20.0));
		s.magnetDelay = (int) Math.round(v.ranged("the_toll.magnet_delay_ticks", 1.0, 0.0, 600.0) * 20.0);
		s.magnetSpeed = v.ranged("the_toll.magnet_speed", 0.15, 0.0, 2.0);
		s.absorbRadius = v.ranged("the_toll.absorb_radius", 1.8, 0.2, 10.0);
		s.pickupRadius = v.ranged("the_toll.pickup_radius", 1.25, 0.2, 5.0);
		s.armorPerCoin = v.ranged("the_toll.armor_per_coin", 2.5, 0.0, 20.0);
		s.maxStacks = (int) v.ranged("the_toll.max_stacks", 6.0, 1.0, 20.0);
		s.armorTicks = (int) Math.round(v.ranged("the_toll.armor_seconds", 10.0, 0.0, 600.0) * 20.0);
		s.speedTicks = (int) Math.round(v.ranged("the_toll.player_speed_seconds", 5.0, 0.0, 600.0) * 20.0);
		return s;
	}

	void addDrops(List<Vec3> spots) {
		pendingDrops.addAll(spots);
	}

	private void applyArmor(KitHost h, double amount) {
		if (Math.abs(armorApplied - amount) < 1e-6) return;
		armorApplied = amount;
		AttributeInstance inst = h.entity().getAttribute(Attributes.ARMOR);
		if (inst == null) return;
		if (amount <= 0.0) {
			inst.removeModifier(ARMOR_ID);
			return;
		}
		inst.addOrUpdateTransientModifier(new AttributeModifier(ARMOR_ID, amount,
			AttributeModifier.Operation.ADD_VALUE));
	}

	private void absorb(KitHost h, TollSettings s) {
		if (stacks.size() >= Math.max(1, s.maxStacks)) {
			if (!stacks.isEmpty()) stacks.get(0).left = Math.max(1, s.armorTicks);
		} else {
			double kk = Math.max(0.5, k);
			Vec3 feet = h.entity().position();
			KitCore.Prop prop = null;
			if (stacks.size() < 6) {
				prop = KitCore.spawnItem(h, "minecraft:gold_ingot", KitCore.up(feet, 2.35 * kk), 0f, 0f,
					KitCore.Pose.sized((float) (0.45 * kk)), KitCore.Style.glowing(GLOW).glide(2));
			}
			Stack st = new Stack();
			st.left = Math.max(1, s.armorTicks);
			st.prop = prop;
			stacks.add(st);
		}
		Vec3 center = KitCore.up(h.entity().position(), 1.6 * k);
		KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(0.6, 0.6, 0.6).speed(0.05).count(10), center, true);
		KitCore.sound(h.level(), "minecraft:entity.piglin.celebrate", center, 1.6f, 0.8f);
		KitCore.sound(h.level(), "minecraft:block.amethyst_block.chime", center, 1.4f, 0.9f);
		flash = 8;
	}

	private void ensure(KitHost h) {
		if (!started) {
			started = true;
			k = bulk(h);
		}
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 feet = h.entity().position();
		double kk = Math.max(0.5, k);
		for (int i = 0; i < 3; i++) {
			KitCore.Pose pose = KitCore.Pose.sized((float) (0.6 * kk))
				.turned(KitCore.quat(0.2f, 1.0f, 0.1f, i * 1.1f));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:gold_ingot", KitCore.up(feet, 1.3 * kk), 0f, 0f,
				pose, KitCore.Style.glowing(GLOW).glide(2));
			if (p != null) pieces.add(p);
		}
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.16 + i) * 0.07;
			pieces.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)));
		}
	}

	private void placeStacks(KitHost h, double kk) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, stacks.size());
		for (int i = 0; i < stacks.size(); i++) {
			double a = spin * 1.4 + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.2 + i * 1.7) * 0.08;
			Vec3 at = new Vec3(feet.x + 0.85 * kk * Math.cos(a), feet.y + 2.35 * kk + bob,
				feet.z + 0.85 * kk * Math.sin(a));
			Stack st = stacks.get(i);
			if (st.prop != null) st.prop.glide(h, at);
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double kk = Math.max(0.5, k);
		Vec3 chest = KitCore.up(feet, 1.4 * kk);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(feet, 7.0, 14, AIM));
		KitCore.stage(h, new KitCore.Column(feet, 6.0, 0.7 * kk, 8, 10,
			KitCore.Look.of("minecraft:glow").spread(0.2, 0.3, 0.2)));
		KitCore.blast(h, chest, GOLD_BLAST);
		KitCore.Debris.burst(h, "minecraft:gold_block", feet, 6, 0.5, 0.3f, h.rng());
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		ensure(h);
		tick++;
		double kk = Math.max(0.5, k);
		TollSettings s = tollSettings(h);
		spin += enraged ? 0.2 : 0.1;
		double size = Math.max(0.5, KitCore.scaleFor(h, "piglin", "phase_" + (phase + 1), 1.64));
		if (tick % 2 == 0) {
			place(h, (enraged ? 1.35 : 1.15) * size, 1.35 * size);
			placeStacks(h, kk);
		}
		if (tick % 4 == 0) {
			KitCore.puff(h, GOLD, KitCore.up(h.entity().position(), 1.2 * kk), false);
		}
		if (flash > 0) flash--;
		else if (armorApplied > 0.0 && tick % 10 == 0) {
			Vec3 feet = h.entity().position();
			List<Vec3> ring = KitCore.ring(KitCore.up(feet, 0.15), 1.3 * kk, 12, tick * 0.2);
			KitCore.draw(h, KitCore.Look.dust(0xF2C230, 1.1f), ring, false);
		}
		if (!pendingDrops.isEmpty()) {
			for (Vec3 at : new ArrayList<>(pendingDrops)) {
				KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:gold_ingot", KitCore.up(at, 0.55), 0f, 0f,
					KitCore.Pose.sized((float) (0.7 * kk)), KitCore.Style.glowing(GLOW).glide(2));
				KitCore.sound(h.level(), "minecraft:entity.experience_orb.pickup", at, 1.0f, 1.3f);
				KitCore.puff(h, GOLD.spread(0.2, 0.15, 0.2).count(4), KitCore.up(at, 0.4), true);
				Coin c = new Coin();
				c.at = at;
				c.left = s.coinTicks;
				c.delay = s.magnetDelay;
				c.prop = prop;
				coins.add(c);
			}
			pendingDrops.clear();
		}
		Vec3 bossPos = h.entity().position();
		List<ServerPlayer> fighters = h.cx().fighters(REACH);
		int i = 0;
		while (i < coins.size()) {
			Coin c = coins.get(i);
			double dx = KitCore.flatDist(c.at, bossPos);
			ServerPlayer grabbed = null;
			for (ServerPlayer p : fighters) {
				Vec3 pos = p.position();
				if (KitCore.flatDist(pos, c.at) <= s.pickupRadius && Math.abs(pos.y - c.at.y) <= 2.0) {
					grabbed = p;
					break;
				}
			}
			if (grabbed != null) {
				if (c.prop != null) c.prop.remove(h);
				KitCore.applyEffect(grabbed, "minecraft:speed", Math.max(1, s.speedTicks), 0);
				Vec3 chest = KitCore.up(grabbed.position(), 1.0);
				KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.3, 0.4, 0.3).count(8), chest, true);
				KitCore.sound(h.level(), "minecraft:entity.experience_orb.pickup", chest, 1.4f, 1.5f);
				KitCore.sound(h.level(), "minecraft:block.amethyst_block.chime", chest, 1.2f, 1.2f);
				coins.remove(i);
				continue;
			}
			c.left--;
			c.delay--;
			if (dx <= s.absorbRadius || c.left <= 0) {
				if (c.prop != null) c.prop.remove(h);
				if (c.left > 0) absorb(h, s);
				coins.remove(i);
				continue;
			}
			if (c.delay <= 0) {
				double step = s.magnetSpeed;
				double[] to = KitCore.flatDir(c.at, bossPos);
				c.at = new Vec3(c.at.x + to[0] * step,
					c.at.y + Math.max(-0.1, Math.min(0.1, bossPos.y - c.at.y)), c.at.z + to[1] * step);
			}
			if (c.prop != null) {
				double bob = Math.sin(tick * 0.2 + i) * 0.08;
				c.prop.glide(h, KitCore.up(c.at, 0.55 + bob));
				if (tick % 4 == 0 && i % 2 == 0) {
					KitCore.puff(h, GOLD.spread(0.08, 0.08, 0.08).count(1), KitCore.up(c.at, 0.6), false);
				}
			}
			i++;
		}
		boolean changed = false;
		int j = 0;
		while (j < stacks.size()) {
			stacks.get(j).left--;
			if (stacks.get(j).left <= 0) {
				Stack st = stacks.remove(j);
				if (st.prop != null) st.prop.remove(h);
				changed = true;
			} else j++;
		}
		double want = stacks.size() * s.armorPerCoin;
		if (changed || Math.abs(armorApplied - want) > 1e-6) applyArmor(h, want);
		placeStacks(h, kk);
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensure(h);
		Vec3 feet = h.entity().position();
		double kk = Math.max(0.5, k);
		Vec3 chest = KitCore.up(feet, 1.4 * kk);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(chest, 6.0, 3.5, 38, 6, true,
				KitCore.Look.of("minecraft:glow")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), chest)) turnSound = null;
		spin += 0.3;
		tick++;
		if (t % 2 == 0) place(h, (1.15 + 0.3 * Math.abs(Math.sin(t * 0.2))) * kk, 1.35);
		if (t % 3 == 0) {
			KitCore.puff(h, GOLD.spread(0.9, 0.7, 0.9).speed(0.04).count(10), KitCore.up(feet, 1.4), true);
		}
		if (t == 38) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFF4C2), KitCore.up(feet, 1.5), true);
			KitCore.blast(h, KitCore.up(feet, 1.2), new KitCore.Blast(5.0f, "minecraft:explosion_emitter",
				"minecraft:entity.piglin.celebrate", new Object[] {"minecraft:enchanted_hit", 3},
				new Object[] {"minecraft:poof", 2}));
			KitCore.stage(h, new KitCore.Shockwave(feet, 10.0, 16, AIM));
			KitCore.Debris.burst(h, "minecraft:gold_block", feet, 8, 0.6, 0.3f, h.rng());
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		if (feet == null) {
			clean(h);
			return;
		}
		double kk = Math.max(0.5, k);
		Vec3 chest = KitCore.up(feet, 1.3 * kk);
		for (Coin c : new ArrayList<>(coins)) if (c.prop != null) c.prop.remove(h);
		coins.clear();
		for (Stack st : new ArrayList<>(stacks)) if (st.prop != null) st.prop.remove(h);
		stacks.clear();
		applyArmor(h, 0.0);
		for (KitCore.Prop p : new ArrayList<>(pieces)) {
			Vec3 from = p.position(h);
			if (from != null) {
				Vec3 v = new Vec3(h.rng().range(-0.15, 0.15), 0.22, h.rng().range(-0.15, 0.15));
				KitCore.Debris.fling(h, "minecraft:gold_block", from, v, feet.y, 0.25f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.stage(h, new KitCore.Column(feet, 13.0, 0.7, 24, 34,
			KitCore.Look.of("minecraft:campfire_signal_smoke").spread(0.2, 0.4, 0.2).speed(0.02)));
		KitCore.blast(h, chest, GOLD_BLAST);
		KitCore.Debris.burst(h, "minecraft:gold_block", feet, 10, 0.7, 0.3f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		for (Coin c : coins) if (c.prop != null) c.prop.remove(h);
		coins.clear();
		for (Stack st : stacks) if (st.prop != null) st.prop.remove(h);
		stacks.clear();
		applyArmor(h, 0.0);
		KitCore.Prop.removeAll(h, pieces);
		pendingDrops.clear();
		started = false;
		armorApplied = 0;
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
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> CoinToll.start(this, h, h.rng(), focus);
			case 1 -> GoldenLanes.start(this, h, h.rng(), focus);
			case 2 -> GildedCage.start(this, h, h.rng());
			case 3 -> DebtChain.start(this, h, h.rng(), focus);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class CoinToll implements KitAttack {
		final PiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, radius, spread;
		float damage;
		int coinsCount, wind, jitter, mode; // 0 wind,1 leave,2 done
		int left, subLeft, tick;
		Vec3 spot;

		private CoinToll(PiglinKit kit) {
			this.kit = kit;
		}

		static CoinToll start(PiglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			CoinToll a = new CoinToll(kit);
			a.damage = (float) v.ranged("coin_toll.damage", 13.0, 0.0, 500.0);
			a.radius = v.ranged("coin_toll.radius", 2.6, 0.5, 8.0);
			a.coinsCount = (int) v.ranged("coin_toll.coins", 6.0, 1.0, 12.0);
			a.spread = v.ranged("coin_toll.spread", 2.8, 0.4, 8.0);
			a.wind = (int) v.ranged("coin_toll.wind_up_ticks", 18.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("coin_toll.wind_up_jitter", 5.0, 0.0, 100.0);
			a.k = bulk(h);
			a.focus = focus;
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			a.spot = g != null ? g : aim;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.voices.play(KitCore.up(me, 1.4 * a.k), TOLL_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			double r = radius * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
						spot = g != null ? g : aim;
					}
				}
				drawDanger(h, discPoints(spot, r), locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.bell.use", KitCore.up(spot, 1.0), 1.8f, 0.7f);
					KitCore.draw(h, KitCore.Look.of("minecraft:glow"),
						KitCore.ring(KitCore.up(spot, 0.2), r * 0.6, 12, tick * 0.2), true);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.6, 0.25);
					discHit(h, spot, r, 2.6 * k, blow);
					Vec3 center = KitCore.up(spot, 0.6);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFF4C2), center, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(r * 0.5, 0.5, r * 0.5)
						.speed(0.06).count(18), center, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(r * 0.6, 0.4, r * 0.6)
						.speed(0.04).count(12), center, true);
					int n = Math.max(1, coinsCount);
					double ring = spread * k;
					double phase = tick * 0.7;
					List<Vec3> spots = new ArrayList<>();
					for (int i = 0; i < n; i++) {
						double a = phase + i / (double) n * KitCore.TAU;
						double x = spot.x + Math.cos(a) * ring;
						double z = spot.z + Math.sin(a) * ring;
						Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(x, spot.y + 1.5, z), 3.0, 8.0);
						spots.add(g != null ? g : new Vec3(x, spot.y, z));
					}
					kit.addDrops(spots);
					voices.play(center, TOLL_BURST);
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

	static final class GoldenLanes implements KitAttack {
		final PiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, spacing, length, half;
		float damage;
		int lanes, wind, jitter, mode; // 0 wind,1 leave,2 done
		int left, subLeft, tick;
		double[] dir;
		double len;

		private GoldenLanes(PiglinKit kit) {
			this.kit = kit;
		}

		static GoldenLanes start(PiglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			GoldenLanes a = new GoldenLanes(kit);
			a.damage = (float) v.ranged("golden_lanes.damage", 14.0, 0.0, 500.0);
			a.lanes = (int) v.ranged("golden_lanes.lanes", 3.0, 1.0, 7.0);
			a.spacing = v.ranged("golden_lanes.spacing", 1.6, 0.4, 5.0);
			a.length = v.ranged("golden_lanes.length", 6.0, 1.0, 12.0);
			a.half = v.ranged("golden_lanes.half_width", 0.6, 0.15, 3.0);
			a.wind = (int) v.ranged("golden_lanes.wind_up_ticks", 20.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("golden_lanes.wind_up_jitter", 5.0, 0.0, 100.0);
			a.k = bulk(h);
			a.focus = focus;
			a.dir = KitCore.flatDir(me, aim);
			double dist = KitCore.flatDist(me, aim);
			a.len = Math.min(a.length * a.k, dist + 1.5 * a.k);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.voices.play(KitCore.up(me, 1.4 * a.k), LANES_CUE);
			return a;
		}

		static Vec3 laneFrom(Vec3 me, double[] dir, int i, int n, double spacing) {
			double[] perp = {-dir[1], dir[0]};
			double offset = (i - (n - 1) / 2.0) * spacing;
			return KitCore.ahead(me, perp, offset);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			int n = Math.max(1, lanes);
			double sp = spacing * k;
			double hw = half * k;
			double maxLen = length * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						dir = KitCore.flatDir(me, aim);
						len = Math.min(maxLen, KitCore.flatDist(me, aim) + 1.5 * k);
					}
				}
				for (int i = 0; i < n; i++) {
					Vec3 from = laneFrom(me, dir, i, n, sp);
					drawDanger(h, lanePoints(from, dir, len, hw), locked);
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.anvil.place", KitCore.up(me, 1.2 * k), 1.8f, 0.6f);
				}
				if (left <= 1) {
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.7, 0.25);
					for (int i = 0; i < n; i++) {
						Vec3 from = laneFrom(me, dir, i, n, sp);
						laneHit(h, from, dir, len, hw, 2.6 * k, blow);
						KitCore.draw(h, KitCore.Look.of("minecraft:glow"),
							KitCore.line(KitCore.up(KitCore.ahead(from, dir, 0.4), 0.2),
								KitCore.up(KitCore.ahead(from, dir, len), 0.2), 12), true);
					}
					KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit")
						.spread(sp * n * 0.5, 0.2, hw).speed(0.05).count(14), KitCore.up(me, 0.4), true);
					voices.play(KitCore.up(me, 0.6), LANES_FLOOD);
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

	static final class GildedCage implements KitAttack {
		final PiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		final List<KitCore.Prop> bars = new ArrayList<>();
		Vec3 me;
		double k, radius, band, push, lift;
		float damage;
		int coins, wind, jitter, hold, mode; // 0 wind,1 hold,2 done
		int left, subLeft, tick;

		private GildedCage(PiglinKit kit) {
			this.kit = kit;
		}

		static GildedCage start(PiglinKit kit, KitHost h, Rng rng) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			if (KitCore.aimAt(h, null, REACH) == null && h.cx().fighters(REACH).isEmpty()) return null;
			GildedCage a = new GildedCage(kit);
			a.damage = (float) v.ranged("gilded_cage.damage", 13.0, 0.0, 500.0);
			a.radius = v.ranged("gilded_cage.radius", 2.9, 0.8, 8.0);
			a.band = v.ranged("gilded_cage.band", 0.7, 0.1, 3.0);
			a.push = v.ranged("gilded_cage.push", 1.7, 0.0, 10.0);
			a.lift = v.ranged("gilded_cage.lift", 0.5, 0.0, 4.0);
			a.coins = (int) v.ranged("gilded_cage.coins", 4.0, 0.0, 8.0);
			a.wind = (int) v.ranged("gilded_cage.wind_up_ticks", 21.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("gilded_cage.wind_up_jitter", 5.0, 0.0, 100.0);
			a.hold = (int) v.ranged("gilded_cage.hold_ticks", 22.0, 4.0, 100.0);
			a.k = bulk(h);
			a.me = me;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.voices.play(KitCore.up(me, 1.2 * a.k), CAGE_CUE);
			return a;
		}

		void removeBars(KitHost h) {
			for (KitCore.Prop p : bars) p.remove(h);
			bars.clear();
		}

		void rise(KitHost h) {
			double r = radius * k;
			double b = band * k;
			double height = 2.6 * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(push, lift);
			for (LivingEntity e : KitCore.within(h, me, r + b, height)) {
				Vec3 at = e.position();
				double d = KitCore.flatDist(at, me);
				if (Math.abs(d - r) > b) continue;
				if (KitCore.land(h, e, me, blow)) hitSparks(h, at);
			}
			for (int i = 0; i < 10; i++) {
				double a = i / 10.0 * KitCore.TAU;
				double x = me.x + Math.cos(a) * r;
				double z = me.z + Math.sin(a) * r;
				Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(x, me.y + 1.5, z), 3.0, 8.0);
				Vec3 ground = g != null ? g : new Vec3(x, me.y, z);
				KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:gold_block", ground, 0f, 0f,
					KitCore.Pose.block((float) (0.32 * k), (float) (1.5 * k), (float) (0.32 * k)),
					KitCore.Style.glowing(GLOW).glide(2));
				if (p != null) bars.add(p);
			}
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFF4C2), KitCore.up(me, 0.6), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(r * 0.8, 0.4, r * 0.8)
				.speed(0.06).count(18), KitCore.up(me, 0.5), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(r * 0.7, 0.3, r * 0.7).count(12),
				KitCore.up(me, 0.3), true);
			voices.play(KitCore.up(me, 0.8), CAGE_RISE);
			if (coins > 0) {
				double phase = tick * 0.9;
				List<Vec3> spots = new ArrayList<>();
				for (int i = 0; i < coins; i++) {
					double a = phase + i / (double) coins * KitCore.TAU + 0.4;
					double rr = (radius + band + 0.8) * k;
					double x = me.x + Math.cos(a) * rr;
					double z = me.z + Math.sin(a) * rr;
					Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(x, me.y + 1.5, z), 3.0, 8.0);
					spots.add(g != null ? g : new Vec3(x, me.y, z));
				}
				kit.addDrops(spots);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			double r = radius * k, b = band * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				drawDanger(h, ringPoints(me, r, b), locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.chain.place", KitCore.up(me, 1.2 * k), 1.8f, 0.6f);
				}
				if (left <= 1) {
					rise(h);
					mode = 1;
					subLeft = Math.max(4, hold);
				} else left--;
			} else if (mode == 1) {
				if (subLeft % 5 == 0) {
					KitCore.draw(h, KitCore.Look.of("minecraft:glow"),
						KitCore.ring(KitCore.up(me, 0.3), r, 18, tick * 0.1), false);
				}
				if (subLeft <= 1) {
					removeBars(h);
					mode = 2;
				} else subLeft--;
			}
			voices.tick(h.level());
			return mode == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			removeBars(h);
		}
	}

	static final class DebtChain implements KitAttack {
		final PiglinKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		KitCore.Prop prop;
		double k, pull, lift, length, half;
		float damage;
		int slowness, wind, jitter, mode; // 0 wind,1 fly,2 leave,3 done
		int left, subLeft, tick;
		double[] dir;

		private DebtChain(PiglinKit kit) {
			this.kit = kit;
		}

		static DebtChain start(PiglinKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			DebtChain a = new DebtChain(kit);
			a.damage = (float) v.ranged("debt_chain.damage", 13.0, 0.0, 500.0);
			a.pull = v.ranged("debt_chain.pull", 2.4, 0.0, 10.0);
			a.lift = v.ranged("debt_chain.lift", 0.3, 0.0, 4.0);
			a.slowness = (int) Math.round(v.ranged("debt_chain.slowness_seconds", 4.0, 0.0, 30.0) * 20.0);
			a.wind = (int) v.ranged("debt_chain.wind_up_ticks", 16.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("debt_chain.wind_up_jitter", 5.0, 0.0, 100.0);
			a.length = v.ranged("debt_chain.length", 6.0, 1.0, 12.0);
			a.half = v.ranged("debt_chain.half_width", 0.85, 0.15, 4.0);
			a.k = bulk(h);
			a.focus = focus;
			a.dir = KitCore.flatDir(me, aim);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, 0.2));
			a.voices.play(KitCore.up(me, 1.4 * a.k), CHAIN_CUE);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			double hw = half * k, len = length * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				drawDanger(h, lanePoints(me, dir, len, hw), locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.chain.place", KitCore.up(me, 1.2 * k), 1.8f, 0.6f);
				}
				if (left <= 1) {
					prop = KitCore.spawnItem(h, "minecraft:chain", KitCore.up(me, 1.4 * k), 0f, 0f,
						KitCore.Pose.sized((float) (0.7 * k)), KitCore.Style.glowing(GLOW).glide(2));
					mode = 1;
					subLeft = 0;
				} else left--;
			} else if (mode == 1) {
				double p = Math.min(1.0, (subLeft + 1) / 4.0);
				Vec3 from = KitCore.up(me, 1.4 * k);
				Vec3 to = KitCore.up(KitCore.ahead(me, dir, len), 1.0);
				Vec3 at = from.add(to.subtract(from).scale(p));
				if (prop != null) prop.glide(h, at, KitCore.yawOf(dir), 0f, true);
				KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(0.1, 0.1, 0.1).count(2), at, true);
				if (p >= 1.0) {
					KitCore.Blow blow = new KitCore.Blow(damage, false);
					List<LivingEntity> struck = laneHit(h, me, dir, len, hw, 2.6 * k, blow);
					for (LivingEntity victim : struck) {
						Vec3 pos = victim.position();
						double[] toMe = KitCore.flatDir(pos, me);
						victim.push(toMe[0] * pull, lift, toMe[1] * pull);
						if (slowness > 0) KitCore.applyEffect(victim, "minecraft:slowness", slowness, 0);
					}
					KitCore.draw(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.12, 0.12, 0.12).count(2),
						KitCore.line(KitCore.up(me, 1.2 * k), to, 10), true);
					voices.play(KitCore.up(me, 1.2 * k), CHAIN_HOOK);
					if (prop != null) {
						prop.remove(h);
						prop = null;
					}
					mode = 2;
					subLeft = 10;
				} else subLeft++;
			} else if (mode == 2) {
				if (subLeft <= 1) mode = 3;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) {
				prop.remove(h);
				prop = null;
			}
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.piglinPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.piglinRite();
	}
}
