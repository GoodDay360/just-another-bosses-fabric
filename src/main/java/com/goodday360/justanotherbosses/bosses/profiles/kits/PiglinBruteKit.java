package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Gilded Warden (rust/src/bosses/piglin_brute): Gilded Crown, Reel, Cyclone, Hook, Guard, Reforge. */
public final class PiglinBruteKit implements Kit {
	static final double REACH = 40.0;
	static final int AIM_RGB = 0xD9831C;
	static final int LOCKED_RGB = 0xFFF0C8;
	static final int GLOW = 0xF2C230;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.4f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.7f);
	static final KitCore.Blast HOOK_BLAST = new KitCore.Blast(2.6f, "minecraft:explosion",
		"minecraft:block.chain.break", new Object[] {"minecraft:enchanted_hit", 3},
		new Object[] {"minecraft:poof", 2}, new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.55f, 4.0f),
		KitCore.hit(0, "item.armor.equip_gold", 0.6f, 3.0f),
		KitCore.roll(3, "block.amethyst_block.chime", 0.65f, 2.5f, 3, 5, 0.06f),
		KitCore.hit(12, "item.goat_horn.sound.1", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.5f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.7", 0.55f, 4.5f),
		KitCore.roll(3, "item.armor.equip_gold", 0.6f, 2.5f, 4, 4, 0.05f),
		KitCore.hit(38, "block.anvil.land", 0.55f, 3.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.death", 0.55f, 4.0f),
		KitCore.hit(0, "block.netherite_block.break", 0.55f, 3.5f),
		KitCore.roll(4, "item.armor.equip_gold", 0.6f, 2.0f, 4, 5, -0.05f),
		KitCore.hit(18, "block.bell.resonate", 0.55f, 3.0f));
	static final KitCore.Note[] CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.55f, 3.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.6f, 3.0f),
		KitCore.roll(3, "entity.piglin.angry", 0.6f, 2.5f, 2, 5, 0.05f));
	static final KitCore.Note[] SWEEP = KitCore.score(
		KitCore.hit(0, "entity.player.attack.sweep", 0.55f, 3.5f),
		KitCore.hit(0, "entity.piglin_brute.attack", 0.65f, 3.0f),
		KitCore.hit(1, "item.trident.riptide_1", 0.7f, 2.5f));
	static final KitCore.Note[] HOOK_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.55f, 4.2f),
		KitCore.roll(1, "block.chain.place", 0.7f, 3.0f, 6, 4, 0.08f),
		KitCore.hit(10, "item.goat_horn.sound.5", 0.55f, 4.0f));
	static final KitCore.Note[] YANK = KitCore.score(
		KitCore.hit(0, "block.chain.break", 0.85f, 3.5f),
		KitCore.hit(1, "item.trident.riptide_2", 0.6f, 4.0f));
	static final KitCore.Note[] SNAP = KitCore.score(
		KitCore.hit(0, "block.chain.break", 0.6f, 4.0f),
		KitCore.hit(2, "item.shield.block", 0.8f, 2.5f));
	static final KitCore.Note[] GUARD_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.55f, 3.5f),
		KitCore.hit(0, "item.shield.block", 0.8f, 2.5f),
		KitCore.roll(3, "item.armor.equip_gold", 0.6f, 2.5f, 3, 4, 0.05f),
		KitCore.hit(12, "block.bell.resonate", 0.6f, 3.5f));
	static final KitCore.Note[] BURST = KitCore.score(
		KitCore.hit(0, "item.shield.block", 1.0f, 3.5f),
		KitCore.hit(0, "block.anvil.land", 0.6f, 3.5f),
		KitCore.hit(1, "item.goat_horn.sound.7", 0.6f, 3.5f));
	static final KitCore.Note[] DROP = KitCore.score(
		KitCore.hit(0, "item.armor.equip_gold", 0.5f, 3.0f),
		KitCore.hit(2, "block.amethyst_block.chime", 0.7f, 2.5f));
	static final KitCore.Note[] FORGE_CUE = KitCore.score(
		KitCore.hit(0, "entity.piglin_brute.angry", 0.55f, 3.5f),
		KitCore.hit(0, "block.anvil.use", 0.65f, 3.0f),
		KitCore.roll(3, "item.armor.equip_gold", 0.65f, 2.5f, 3, 5, 0.06f));
	static final KitCore.Note[] FORGE_DONE = KitCore.score(
		KitCore.hit(0, "block.anvil.land", 0.55f, 3.5f),
		KitCore.hit(0, "block.bell.resonate", 0.6f, 3.5f),
		KitCore.roll(1, "block.amethyst_block.chime", 0.65f, 2.5f, 4, 3, 0.08f));

	private final List<KitCore.Prop> crown = new ArrayList<>();
	private static final class CrownSettings {
		int blocks;
		double soak;
		int stagger;
	}
	private boolean crownBroken, started, guardActive, forged, swellDone;
	private int stagger, frame;
	private double spin, k = 1.0;
	private KitCore.Playing turnSound;
	private LivingEntity lastTarget;
	private int lastMove = -1;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.GOLDEN_HELMET, "Crown of the Hall");
		equip(e, EquipmentSlot.CHEST, Items.GOLDEN_CHESTPLATE, "Gilded Plate");
		equip(e, EquipmentSlot.LEGS, Items.GOLDEN_LEGGINGS, "Gilded Greaves");
		equip(e, EquipmentSlot.FEET, Items.GOLDEN_BOOTS, "Gilded Sabatons");
		equip(e, EquipmentSlot.MAINHAND, Items.GOLDEN_AXE, "Goldtooth");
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

	private CrownSettings crownSettings(KitHost h) {
		Values v = h.values();
		CrownSettings s = new CrownSettings();
		s.blocks = Math.max(1, (int) v.ranged("gilded_crown.crown_blocks", 5.0, 1.0, 9.0));
		s.soak = v.ranged("gilded_crown.soak_share", 0.5, 0.0, 1.0);
		s.stagger = (int) v.ranged("gilded_crown.stagger_ticks", 40.0, 5.0, 200.0);
		return s;
	}

	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 ground = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.ring(ground, radius, 26, 0.0));
		pts.addAll(KitCore.ring(ground, radius * 0.55, 14, 0.0));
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

	private void clang(KitHost h) {
		Vec3 feet = h.entity().position();
		double kk = bulk(h);
		Vec3 at = KitCore.up(feet, 1.8 * kk);
		KitCore.sound(h.level(), "minecraft:item.shield.block", at, 1.6f, 1.1f);
		KitCore.sound(h.level(), "minecraft:block.amethyst_block.chime", at, 1.2f, 0.8f);
		KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.5, 0.6, 0.5).speed(0.06).count(8), at, true);
	}

	private void spawnCrown(KitHost h, int count) {
		double kk = bulk(h);
		Vec3 feet = h.entity().position();
		for (int i = 0; i < count; i++) {
			KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:gold_block", KitCore.up(feet, 2.35 * kk), 0f, 0f,
				KitCore.Pose.blockCentred((float) (0.3 * kk), (float) (0.3 * kk), (float) (0.3 * kk)), KitCore.Style.glowing(GLOW).glide(2));
			if (p != null) crown.add(p);
		}
	}

	private void placeCrown(KitHost h) {
		if (crown.isEmpty()) return;
		Vec3 feet = h.entity().position();
		double kk = bulk(h);
		int n = Math.max(1, crown.size());
		spin += 0.06;
		for (int i = 0; i < crown.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(frame * 0.16 + i) * 0.05;
			Vec3 at = new Vec3(feet.x + 0.95 * kk * Math.cos(a), feet.y + 2.35 * kk + bob,
				feet.z + 0.95 * kk * Math.sin(a));
			crown.get(i).glide(h, at);
		}
	}

	private void knockBlock(KitHost h) {
		if (crown.isEmpty()) return;
		KitCore.Prop p = crown.remove(crown.size() - 1);
		Vec3 feet = h.entity().position();
		Vec3 from = p.position(h);
		if (from == null) from = KitCore.up(feet, 2.3);
		Vec3 v = new Vec3(h.rng().range(-0.18, 0.18), 0.28, h.rng().range(-0.18, 0.18));
		KitCore.Debris.fling(h, "minecraft:gold_block", from, v, feet.y, 0.28f, h.rng());
		p.remove(h);
		KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.4, 0.4, 0.4).speed(0.08).count(12), from, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(0.35, 0.35, 0.35).count(8), from, true);
		KitCore.sound(h.level(), "minecraft:block.anvil.land", from, 1.4f, 1.3f);
		KitCore.sound(h.level(), "minecraft:item.armor.equip_gold", from, 1.2f, 1.2f);
	}

	@Override
	public void onDamagePost(KitHost h, net.minecraft.world.damagesource.DamageSource source, float healthDamage) {
		if (healthDamage <= 0.0f) return;
		if (guardActive) {
			h.entity().heal(healthDamage);
			clang(h);
		} else if (!crownBroken && !crown.isEmpty()) {
			CrownSettings s = crownSettings(h);
			if (s.soak > 0.0) h.entity().heal((float) (healthDamage * s.soak));
			knockBlock(h);
			if (crown.isEmpty()) {
				crownBroken = true;
				stagger = Math.max(5, s.stagger);
				Vec3 at = h.entity().position();
				double kk = bulk(h);
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6, 0.6, 0.6).speed(0.05).count(10),
					KitCore.up(at, 1.8 * kk), true);
				KitCore.sound(h.level(), "minecraft:block.bell.resonate", KitCore.up(at, 1.6 * kk), 2.0f, 0.6f);
			}
		}
	}

	@Override
	public void init(KitHost h) {
		started = true;
		k = bulk(h);
	}

	@Override
	public void enter(KitHost h, int phase) {
		started = true;
		k = bulk(h);
		Vec3 at = h.entity().position();
		double kk = bulk(h);
		Vec3 chest = KitCore.up(at, 1.5 * kk);
		KitCore.stage(h, KitCore.scoreEffect(chest, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 7.0, 14, AIM));
		KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(0.9, 0.9, 0.9).speed(0.05).count(20), chest, true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		frame++;
		if (!started) {
			started = true;
			k = bulk(h);
		}
		if (forged) {
			forged = false;
			crownBroken = false;
			stagger = 0;
		}
		if (!crownBroken && crown.isEmpty()) spawnCrown(h, crownSettings(h).blocks);
		placeCrown(h);
		if (!swellDone && started && h.entity().getMaxHealth() > 0
				&& h.entity().getHealth() / h.entity().getMaxHealth() <= 0.5f) {
			swellDone = true;
			Vec3 at = h.entity().position();
			double kk = bulk(h);
			Vec3 chest = KitCore.up(at, 1.5 * kk);
			KitCore.stage(h, KitCore.scoreEffect(chest, TURN));
			KitCore.stage(h, new KitCore.Shockwave(at, 8.0, 14, AIM));
			KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(0.9, 0.9, 0.9).speed(0.05).count(24), chest, true);
		}
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.6;
		return frac > 0.5f ? 1.0 : 1.35;
	}

	@Override
	public void death(KitHost h, boolean last) {
		for (KitCore.Prop p : new ArrayList<>(crown)) {
			Vec3 at = p.position(h);
			if (at != null) {
				KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.25, 0.25, 0.25).count(4), at, true);
			}
			p.remove(h);
		}
		crown.clear();
		Vec3 at = h.entity().position();
		double kk = bulk(h);
		Vec3 chest = KitCore.up(at, 1.5 * kk);
		KitCore.stage(h, KitCore.scoreEffect(chest, DEATH));
		KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(1.0, 1.0, 1.0).speed(0.06).count(26), chest, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8, 0.8, 0.8).speed(0.04).count(18), chest, true);
	}

	@Override
	public void clean(KitHost h) {
		for (KitCore.Prop p : new ArrayList<>(crown)) p.remove(h);
		crown.clear();
		guardActive = false;
		forged = false;
		stagger = 0;
		crownBroken = false;
		swellDone = false;
		started = false;
		turnSound = null;
	}

	@Override
	public boolean shields(KitHost h) {
		return guardActive;
	}

	private int pickWeighted(Rng rng, boolean hasCrown, boolean low) {
		int[] idx = {0, 1, 2, 3};
		double[] w = {low ? 1.1 : 0.95, 1.1, hasCrown ? 1.0 : 0.0, hasCrown ? 0.0 : 2.8};
		if (lastMove >= 0 && lastMove < w.length && w[lastMove] > 0.0) w[lastMove] *= 0.35;
		double total = 0;
		for (double x : w) total += x;
		if (total <= 0) return 0;
		double roll = rng.unit() * total;
		for (int i = 0; i < w.length; i++) {
			if (w[i] <= 0.0) continue;
			roll -= w[i];
			if (roll < 0) return idx[i];
		}
		for (int i = w.length - 1; i >= 0; i--) if (w[i] > 0.0) return idx[i];
		return 0;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		if (stagger > 0) {
			int ticks = stagger;
			stagger = 0;
			return new Reel(ticks);
		}
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<net.minecraft.server.level.ServerPlayer> fighters = h.cx().fighters(REACH);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		lastTarget = target;
		boolean low = phase > 0;
		if (phase == 0) {
			if (h.rng().unit() < 0.45) return null;
			KitAttack a;
			if (h.rng().unit() < 0.5) a = GoldenHook.start(this, h, h.rng(), focus, false);
			else a = AxeCyclone.start(this, h, h.rng(), focus, false);
			if (a != null) lastMove = 0;
			return a;
		}
		boolean hasCrown = !crownBroken;
		int choice = pickWeighted(h.rng(), hasCrown, low);
		KitAttack a = switch (choice) {
			case 0 -> AxeCyclone.start(this, h, h.rng(), focus, low);
			case 1 -> GoldenHook.start(this, h, h.rng(), focus, low);
			case 2 -> CrownGuard.start(this, h, h.rng(), low);
			case 3 -> Reforge.start(this, h);
			default -> null;
		};
		if (a != null) lastMove = choice;
		return a;
	}

	static final class Reel implements KitAttack {
		int left;
		Reel(int ticks) {
			left = Math.max(1, ticks);
		}
		@Override
		public boolean tick(KitHost h) {
			if (left % 5 == 0) {
				Vec3 me = h.entity().position();
				double k = bulk(h);
				KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.6, 0.3, 0.6).speed(0.02).count(3),
					KitCore.up(me, 1.6 * k), false);
				List<Vec3> ring = KitCore.ring(KitCore.up(me, 2.0 * k), 0.8 * k, 8, left * 0.4);
				KitCore.draw(h, KitCore.Look.of("minecraft:crit"), ring, false);
			}
			if (left <= 1) return true;
			left--;
			return false;
		}
	}

	static final class AxeCyclone implements KitAttack {
		final PiglinBruteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, radius, sweep;
		float damage;
		int turns, firstWind, firstJitter, gap, settle;
		int left, totalTurns, doneTurns, settleLeft, tick;
		boolean settlePhase, first = true;
		Vec3 me;

		private AxeCyclone(PiglinBruteKit kit) {
			this.kit = kit;
		}

		static AxeCyclone start(PiglinBruteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			if (KitCore.aimAt(h, focus, REACH) == null && h.cx().fighters(REACH).isEmpty()) return null;
			AxeCyclone a = new AxeCyclone(kit);
			a.focus = focus;
			a.k = bulk(h);
			a.damage = (float) v.ranged("axe_cyclone.damage", 12.0, 0.0, 500.0);
			a.turns = Math.max(1, (int) v.ranged("axe_cyclone.turns", 3.0, 1.0, 6.0));
			a.radius = v.ranged("axe_cyclone.radius", 2.8, 0.5, 8.0);
			a.firstWind = (int) v.ranged("axe_cyclone.first_windup_ticks", 10.0, 4.0, 100.0);
			a.firstJitter = (int) v.ranged("axe_cyclone.first_jitter", 3.0, 0.0, 50.0);
			a.gap = (int) v.ranged("axe_cyclone.gap_ticks", 8.0, 3.0, 40.0);
			a.settle = (int) v.ranged("axe_cyclone.settle_ticks", 11.0, 2.0, 60.0);
			a.totalTurns = a.turns + (enraged ? 1 : 0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.firstWind, a.firstJitter, 0.2));
			a.sweep = rng.unit() < 0.5 ? 1.0 : -1.0;
			a.me = h.entity().position();
			a.voices.play(KitCore.up(a.me, 1.6 * a.k), CUE);
			return a;
		}

		void cut(KitHost h) {
			Vec3 me = h.entity().position();
			double rad = radius * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.9, 0.3);
			for (LivingEntity e : KitCore.within(h, me, rad, 2.6 * k)) {
				if (KitCore.land(h, e, me, blow)) hitSparks(h, e.position());
			}
			KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 1.0 * k), rad * 0.94, new double[] {1.0, 0.0},
				sweep * KitCore.TAU * 0.97, 6, AIM, 2));
			KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(rad * 0.55, 0.3, rad * 0.55)
				.speed(0.08).count(10), KitCore.up(me, 0.6), true);
			voices.play(KitCore.up(me, 1.4 * k), SWEEP);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			double rad = radius * k;
			if (!settlePhase) {
				boolean locked = left <= LOCK;
				drawDanger(h, discPoints(me, rad), locked);
				if (left == LOCK) KitCore.sound(h.level(), "minecraft:entity.player.attack.sweep", KitCore.up(me, 1.2 * k), 1.8f, 0.6f);
				if (left <= 1) {
					cut(h);
					doneTurns++;
					if (doneTurns < totalTurns) {
						boolean held = h.rng().unit() < 0.3;
						int g = held ? gap + 8 + (int) (h.rng().unit() * 6.0) : gap + (int) (h.rng().unit() * 3.0);
						left = Math.max(LOCK + 1, g);
						sweep = -sweep;
					} else {
						settlePhase = true;
						settleLeft = Math.max(2, settle);
					}
				} else left--;
			} else {
				if (settleLeft % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.6, 0.3, 0.6).speed(0.02).count(3),
						KitCore.up(me, 0.4), false);
				}
				if (settleLeft <= 1) {
					voices.tick(h.level());
					return true;
				}
				settleLeft--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class GoldenHook implements KitAttack {
		final PiglinBruteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		double k, radius, hold, pull, lift, secondChance;
		float damage;
		int wind, jitter, left, after, tick;
		boolean enraged, stopped, doneSecond;
		Vec3 at;
		static final int AFTER = 6;

		private GoldenHook(PiglinBruteKit kit) {
			this.kit = kit;
		}

		static GoldenHook start(PiglinBruteKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			GoldenHook a = new GoldenHook(kit);
			a.k = bulk(h);
			a.focus = focus;
			a.enraged = enraged;
			a.damage = (float) v.ranged("golden_hook.damage", 11.0, 0.0, 1000.0);
			a.radius = v.ranged("golden_hook.radius", 2.6, 0.8, 8.0);
			a.wind = (int) v.ranged("golden_hook.wind_up_ticks", 16.0, 4.0, 200.0);
			a.jitter = (int) v.ranged("golden_hook.wind_up_jitter", 4.0, 0.0, 100.0);
			a.hold = v.ranged("golden_hook.hold_chance", 0.35, 0.0, 1.0);
			a.pull = v.ranged("golden_hook.pull", 1.3, 0.0, 6.0);
			a.lift = v.ranged("golden_hook.lift", 0.2, 0.0, 2.0);
			a.secondChance = v.ranged("golden_hook.second_chance", 0.45, 0.0, 1.0);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
			a.at = g != null ? g : aim;
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, a.jitter, a.hold));
			a.voices.play(KitCore.up(me, 1.4 * a.k), HOOK_CUE);
			return a;
		}

		private void telegraph(KitHost h, Vec3 me, boolean locked) {
			List<Vec3> pts = discPoints(at, radius * k);
			pts.addAll(KitCore.line(KitCore.up(me, 0.25), KitCore.up(at, 0.2), 12));
			drawDanger(h, pts, locked);
		}

		private void lash(KitHost h) {
			Vec3 me = h.entity().position();
			double rad = radius * k;
			double height = 2.8 * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false);
			int caught = 0;
			for (LivingEntity e : KitCore.within(h, at, rad, height)) {
				Vec3 pos = e.position();
				if (KitCore.land(h, e, me, blow)) {
					caught++;
					double[] dir = KitCore.flatDir(pos, me);
					e.push(dir[0] * pull, lift, dir[1] * pull);
					hitSparks(h, pos);
				}
			}
			KitCore.blast(h, KitCore.up(at, 0.5), HOOK_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(at, rad + 2.0, 10, AIM));
			KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(rad * 0.5, 0.4, rad * 0.5)
				.speed(0.1).count(14), KitCore.up(at, 0.6), true);
			voices.play(KitCore.up(at, 0.5), caught > 0 ? YANK : SNAP);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			if (after > 0) {
				after--;
				if (after % 4 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.25, 0.5).speed(0.02).count(3),
						KitCore.up(me, 0.4), false);
				}
				voices.tick(h.level());
				return after == 0;
			}
			boolean locked = left <= LOCK;
			if (!locked) {
				Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
				if (aim != null) {
					Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
					at = g != null ? g : aim;
				}
			}
			telegraph(h, me, locked);
			if (!stopped && left == LOCK) {
				stopped = true;
				KitCore.sound(h.level(), "minecraft:block.anvil.place", KitCore.up(at, 0.8), 1.8f, 0.6f);
			}
			left--;
			if (left <= 0) {
				lash(h);
				if (enraged && !doneSecond && h.rng().unit() < secondChance) {
					doneSecond = true;
					Vec3 aim = KitCore.aimAt(h, focus, REACH);
					if (aim != null) {
						Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(aim, 0.6), 2.0, 8.0);
						at = g != null ? g : aim;
					}
					left = Math.max(LOCK + 2, KitCore.windup(h.rng(), 9, 4, 0.15));
					stopped = false;
				} else {
					after = AFTER;
				}
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class CrownGuard implements KitAttack {
		final PiglinBruteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 me;
		double k, radius, band, push, lift;
		float damage;
		int wind, guard, left, guardLeft, leaveLeft, tick;
		int mode; // 0 wind, 1 guard, 2 leave

		private CrownGuard(PiglinBruteKit kit) {
			this.kit = kit;
		}

		static CrownGuard start(PiglinBruteKit kit, KitHost h, Rng rng, boolean enraged) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			CrownGuard a = new CrownGuard(kit);
			a.k = bulk(h);
			a.me = me;
			a.damage = (float) v.ranged("crown_guard.damage", 9.0, 0.0, 500.0);
			a.push = v.ranged("crown_guard.push", 1.8, 0.0, 10.0);
			a.lift = v.ranged("crown_guard.lift", 0.3, 0.0, 4.0);
			a.radius = v.ranged("crown_guard.radius", 2.3, 0.5, 8.0);
			a.band = v.ranged("crown_guard.band", 0.65, 0.1, 3.0);
			a.wind = (int) v.ranged("crown_guard.wind_up_ticks", 11.0, 4.0, 100.0);
			a.guard = (int) v.ranged("crown_guard.guard_ticks", 30.0, 10.0, 200.0);
			a.left = Math.max(LOCK + 2, KitCore.windup(rng, a.wind, 4, 0.2));
			a.guardLeft = enraged ? Math.max(10, a.guard * 3 / 4) : Math.max(10, a.guard);
			kit.guardActive = false;
			a.voices.play(KitCore.up(me, 1.4 * a.k), GUARD_CUE);
			return a;
		}

		void burst(KitHost h) {
			double rad = radius * k, b = band * k;
			KitCore.Blow blow = new KitCore.Blow(damage, false, push, lift);
			for (LivingEntity e : KitCore.within(h, me, rad + b, 2.8 * k)) {
				Vec3 at = e.position();
				double d = KitCore.flatDist(at, me);
				if (Math.abs(d - rad) > b) continue;
				if (KitCore.land(h, e, me, blow)) hitSparks(h, at);
			}
			Vec3 center = KitCore.up(me, 0.6);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFF0C8), center, true);
			KitCore.stage(h, new KitCore.Shockwave(me, rad + b + 1.5, 10, AIM));
			KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(rad * 0.7, 0.4, rad * 0.7)
				.speed(0.06).count(16), center, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(rad * 0.7, 0.3, rad * 0.7).count(10),
				KitCore.up(me, 0.3), true);
			voices.play(KitCore.up(me, 1.2 * k), BURST);
			kit.guardActive = true;
			mode = 1;
			guardLeft = guardLeft;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			double rad = radius * k, b = band * k;
			if (mode == 0) {
				boolean locked = left <= LOCK;
				drawDanger(h, ringPoints(me, rad, b), locked);
				if (left == LOCK) {
					KitCore.sound(h.level(), "minecraft:block.amethyst_block.chime", KitCore.up(me, 1.2 * k), 1.8f, 0.6f);
				}
				if (left <= 1) {
					burst(h);
				} else left--;
			} else if (mode == 1) {
				Vec3 ground = KitCore.up(me, 0.16);
				List<Vec3> a = KitCore.ring(ground, rad + b, 26, tick * 0.12);
				List<Vec3> bb = KitCore.ring(ground, rad - b, 22, -tick * 0.12);
				KitCore.draw(h, LOCKED, a, true);
				KitCore.draw(h, AIM, bb, true);
				if (tick % 5 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:glow").spread(rad * 0.6, 0.8 * k, rad * 0.6)
						.speed(0.03).count(4), KitCore.up(me, 1.2 * k), false);
				}
				if (guardLeft <= 1) {
					kit.guardActive = false;
					voices.play(KitCore.up(me, 1.4 * k), DROP);
					mode = 2;
					leaveLeft = 8;
				} else guardLeft--;
			} else {
				if (leaveLeft <= 1) {
					kit.guardActive = false;
					voices.tick(h.level());
					return true;
				}
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public boolean shields() {
			return kit.guardActive;
		}

		@Override
		public void cleanUp(KitHost h) {
			kit.guardActive = false;
		}
	}

	static final class Reforge implements KitAttack {
		final PiglinBruteKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		KitCore.Prop prop;
		Vec3 me;
		double k;
		int total, left, grow, tick, mode; // 0 channel,1 leave
		int leaveLeft;
		static final KitCore.Look FORGE = KitCore.Look.dust(0xFFD24A, 1.2f);

		private Reforge(PiglinBruteKit kit) {
			this.kit = kit;
		}

		static Reforge start(PiglinBruteKit kit, KitHost h) {
			Values v = h.values();
			Vec3 me = h.entity().position();
			double k = bulk(h);
			Reforge a = new Reforge(kit);
			a.me = me;
			a.k = k;
			a.total = Math.max(10, (int) v.ranged("reforge.channel_ticks", 40.0, 10.0, 200.0));
			a.left = a.total;
			kit.forged = false;
			a.prop = KitCore.spawnBlock(h, "minecraft:gold_block", KitCore.up(me, 2.2 * k), 0f, 0f,
				KitCore.Pose.blockCentred((float) (0.22 * k), (float) (0.22 * k), (float) (0.22 * k)), KitCore.Style.glowing(GLOW).glide(2));
			a.voices.play(KitCore.up(me, 1.6 * k), FORGE_CUE);
			return a;
		}

		private void removeProp(KitHost h) {
			if (prop != null) {
				prop.remove(h);
				prop = null;
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				double frac = 1.0 - left / (double) total;
				Vec3 ground = KitCore.up(me, 0.14);
				List<Vec3> pts = KitCore.ring(ground, 1.2 * k * (0.5 + 0.5 * frac), 18, tick * 0.15);
				KitCore.draw(h, FORGE, pts, true);
				KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.3, 0.35, 0.3).speed(0.03).count(2),
					KitCore.up(me, 2.2 * k), false);
				int beat = frac >= 0.66 ? 2 : frac >= 0.33 ? 1 : 0;
				if (beat > grow && prop != null) {
					grow = beat;
					float size = (float) ((beat == 1 ? 0.38 : 0.55) * k);
					prop.poseDirect(h.level(), KitCore.Pose.blockCentred(size, size, size), 8);
				}
				if (tick % 5 == 0) {
					float pitch = (float) (0.7 + frac * 0.3);
					KitCore.sound(h.level(), (tick / 5) % 2 == 0 ? "minecraft:block.anvil.use" : "minecraft:item.armor.equip_gold",
						KitCore.up(me, 2.2 * k), 1.4f, pitch);
				}
				if (left <= 1) {
					kit.forged = true;
					Vec3 at = KitCore.up(me, 2.2 * k);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFF0C8), at, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.6, 0.6, 0.6).speed(0.08).count(16), at, true);
					voices.play(at, FORGE_DONE);
					removeProp(h);
					mode = 1;
					leaveLeft = 8;
				} else left--;
			} else {
				if (leaveLeft <= 1) {
					removeProp(h);
					voices.tick(h.level());
					return true;
				}
				leaveLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			removeProp(h);
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.piglinBrutePrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.piglinBruteRite();
	}
}
