package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Greedy Villager: trades, pearls, building, golden apple, bargain, feast and plague. */
public final class ZombieVillagerBoss implements BossBrain {
	private static final String NAME = "zombie_villager";
	private static final double REACH = 28.0;
	private static final int FIRST_COOLDOWN = 12;
	private static final int GOOD = 0x7CE86A;
	private static final int BAD = 0x4C7A3C;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Greedy Villager", BossEvent.BossBarColor.GREEN);
	private final List<Trade> trades = new ArrayList<>();
	private final List<PlacedBlock> placed = new ArrayList<>();

	private boolean loaded;
	private boolean dead;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int lastMove = -1;
	private int sizeIn;
	private boolean aiPaused;
	private int meleeCooldown;
	private int appleCooldown;
	private int buildCooldown;
	private float lastHealth = -1;
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origTough;
	private double origAttack;

	public ZombieVillagerBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private static final class Trade {
		final Vec3 pos;
		final boolean good;
		int left;

		Trade(Vec3 pos, boolean good, int left) {
			this.pos = pos;
			this.good = good;
			this.left = left;
		}
	}

	private record PlacedBlock(BlockPos pos, BlockState old) {
	}

	private interface Move {
		boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng);
	}

	private double bulk(BossContext cx) {
		return Math.max(0.6, Math.min(4.0, cx.entity().getBbHeight() / 1.95));
	}

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		if (dead) return;
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		ServerLevel level = cx.level();
		if (e.getHealth() <= 0) {
			died(cx);
			return;
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx);
		}
		tickTrades(cx);
		wearCheck(cx, e);

		if (meleeCooldown > 0) meleeCooldown--;
		if (appleCooldown > 0) appleCooldown--;
		if (buildCooldown > 0) buildCooldown--;

		// Keep chasing when free.
		LivingEntity target = BespokeUtil.nearestTarget(cx, REACH);
		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				attack = null;
				recover = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 0.4) * 20));
			}
		} else if (recover > 0) {
			pause(mob, true);
			recover--;
			if (recover <= 0) cooldown = cadenceNext();
		} else {
			pause(mob, true); // controlled manually
			if (target != null) {
				chase(e, target, 0.16);
				if (meleeCooldown <= 0 && e.distanceTo(target) <= 2.8) {
					meleeCooldown = 20;
					BespokeUtil.physical(cx, target, 11f, e.position(), 0.2, 0.1, true);
					BespokeUtil.sound(level, e, SoundEvents.PLAYER_ATTACK_STRONG, 1.5f, 1.0f);
				}
			}
			if (cooldown > 0) cooldown--;
			else {
				attack = chooseAttack(cx, e);
				if (attack == null) cooldown = 10;
			}
		}
		updateBar(cx);
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		cx.entity().setPermanentlyInvulnerable(false);
		LivingEntity e = cx.entity();
		origScale = BespokeUtil.attr(e, Attributes.SCALE, 1);
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 0);
		origTough = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		origAttack = BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 3);
		BespokeUtil.setScale(e, 1.44);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 6.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 2.0);
		refreshHealth(cx);
		mob.setPersistenceRequired();
		mob.setNoAi(true);
		aiPaused = true;
		if (e.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) e.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.EMERALD));
		if (e.getItemBySlot(EquipmentSlot.OFFHAND).isEmpty()) e.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.EMERALD));
		if (!e.entityTags().contains("just_another_bosses.greedy_greeted")) {
			e.addTag("just_another_bosses.greedy_greeted");
			BespokeUtil.chat(cx, REACH, "I kept my emerald, and I am still waiting for a customer.");
		}
	}

	private void refreshHealth(BossContext cx) {
		LivingEntity e = cx.entity();
		double oldMax = Math.max(1.0, e.getMaxHealth());
		float frac = e.getHealth() > 0 ? (float) Math.min(1.0, e.getHealth() / oldMax) : 1f;
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double max = Math.max(20.0, BespokeUtil.healthScaleTotal(cfg, 22.0, false, false, 20.0, players, REACH));
		BespokeUtil.setMaxHealth(e, max);
		if (lastHealth < 0) e.setHealth((float) max);
		else e.setHealth((float) Math.min(max, Math.max(1.0, max * frac)));
		lastHealth = e.getHealth();
	}

	private void pause(Mob mob, boolean paused) {
		if (aiPaused == paused) return;
		aiPaused = paused;
		mob.setNoAi(paused);
	}

	private void chase(LivingEntity e, LivingEntity target, double speed) {
		Vec3 d = target.position().subtract(e.position()).multiply(1, 0, 1);
		double len = d.length();
		if (len < 2.2) return;
		Vec3 step = d.scale(Math.min(speed, len) / len);
		e.setPos(e.getX() + step.x, e.getY(), e.getZ() + step.z);
		e.setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
	}

	private void wearCheck(BossContext cx, LivingEntity e) {
		float h = e.getHealth();
		if (lastHealth < 0) lastHealth = h;
		lastHealth = h;
	}

	private BespokeUtil.CadenceState cadenceState;

	private int cadenceNext() {
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		cadenceState = c.next(rng, cfg, 1.0);
		return cadenceState.ticks();
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		bar.show(cx, e.getHealth(), e.getMaxHealth(), "The Greedy Villager", BossEvent.BossBarColor.GREEN, true);
	}

	private void tickTrades(BossContext cx) {
		ServerLevel level = cx.level();
		Iterator<Trade> it = trades.iterator();
		while (it.hasNext()) {
			Trade t = it.next();
			BespokeUtil.ring(level, t.pos, 1.35, 18, t.good ? GOOD : BAD, t.left <= 10);
			BespokeUtil.particles(level, t.good ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.SMOKE,
					t.pos.x, t.pos.y + 1.0, t.pos.z, 2, 0.2, 0.2, 0.2, 0.01);
			boolean bought = false;
			for (ServerPlayer p : cx.fighters(REACH)) {
				if (p.position().distanceToSqr(t.pos.x, p.getY(), t.pos.z) <= 1.35 * 1.35) {
					buy(cx, p, t);
					bought = true;
					break;
				}
			}
			if (bought) {
				it.remove();
				continue;
			}
			if (--t.left <= 0) it.remove();
		}
	}

	private void buy(BossContext cx, ServerPlayer p, Trade t) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		if (t.good) {
			p.removeEffect(MobEffects.POISON);
			p.removeEffect(MobEffects.WITHER);
			p.removeEffect(MobEffects.SLOWNESS);
			p.removeEffect(MobEffects.HUNGER);
			int regen = Math.max(1, (int) Math.round(cfg.d("the_bad_trade", "good_regen_seconds", 3.0) * 20));
			p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regen, 0, false, true, true));
			p.heal(6f);
			BespokeUtil.sound(level, p, SoundEvents.VILLAGER_CELEBRATE, 2f, 1.1f);
			BespokeUtil.particles(level, ParticleTypes.HEART, p.getX(), p.getY() + 1.2, p.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
		} else {
			int hex = Math.max(1, (int) Math.round(cfg.d("the_bad_trade", "bad_hex_seconds", 5.0) * 20));
			p.addEffect(new MobEffectInstance(MobEffects.POISON, hex, 0, false, true, true));
			p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, hex, 0, false, true, true));
			float heal = (float) cfg.d("the_bad_trade", "bad_heal", 0.5);
			e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + heal));
			BespokeUtil.sound(level, p, SoundEvents.VILLAGER_TRADE, 2f, 0.55f);
			BespokeUtil.particles(level, ParticleTypes.SMOKE, p.getX(), p.getY() + 1.0, p.getZ(), 10, 0.4, 0.4, 0.4, 0.03);
		}
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		double frac = e.getHealth() / e.getMaxHealth();
		boolean enraged = frac <= 0.5;
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(1.0); // emerald toss
		moves.add(1); weights.add(1.0); // bargain
		moves.add(2); weights.add(1.0); // feast
		moves.add(3); weights.add(0.9); // plague
		moves.add(4); weights.add(0.7); // pearl
		if (buildCooldown <= 0) { moves.add(5); weights.add(0.6); }
		if (appleCooldown <= 0 && frac <= 0.65) { moves.add(6); weights.add(1.2); }
		while (!moves.isEmpty()) {
			double total = 0;
			for (int i = 0; i < weights.size(); i++) {
				if (moves.get(i) == lastMove) weights.set(i, weights.get(i) * 0.4);
				total += weights.get(i);
			}
			double roll = rng.nextDouble() * total;
			int idx = 0;
			for (int i = 0; i < weights.size(); i++) {
				roll -= weights.get(i);
				if (roll < 0) { idx = i; break; }
			}
			int kind = moves.remove(idx);
			weights.remove(idx);
			Move m = switch (kind) {
				case 0 -> new EmeraldTossMove(cx, cfg, rng, bulk(cx), enraged, this);
				case 1 -> new BargainMove(cx, cfg, rng, bulk(cx));
				case 2 -> new FeastMove(cx, cfg, rng, bulk(cx));
				case 3 -> new PlagueMove(cx, cfg, rng, bulk(cx));
				case 4 -> new PearlMove(cx, rng, bulk(cx));
				case 5 -> new BuildMove(cx, rng, this, e.getHealth() <= e.getMaxHealth() * 0.5);
				default -> new AppleMove(cfg, cx);
			};
			if (m == null) continue;
			if (kind == 5) buildCooldown = 120;
			if (kind == 6) appleCooldown = 200;
			lastMove = kind;
			playCue(cx, kind);
			return m;
		}
		return null;
	}

	private void playCue(BossContext cx, int kind) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		BespokeUtil.sound(level, e, SoundEvents.VILLAGER_AMBIENT, 2.5f, 0.8f);
		switch (kind) {
			case 0 -> BespokeUtil.sound(level, e, SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 1.0f);
			case 1 -> BespokeUtil.sound(level, e, SoundEvents.BREWING_STAND_BREW, 2f, 0.8f);
			case 2 -> BespokeUtil.sound(level, e, SoundEvents.VILLAGER_HURT, 2f, 0.7f);
			case 3 -> BespokeUtil.sound(level, e, SoundEvents.BREWING_STAND_BREW, 2f, 0.6f);
			case 4 -> BespokeUtil.sound(level, e, SoundEvents.ENDER_PEARL_THROW, 2f, 1.0f);
			case 5 -> BespokeUtil.sound(level, e, SoundEvents.ARMOR_STAND_PLACE, 2f, 0.8f);
			case 6 -> BespokeUtil.sound(level, e, SoundEvents.GENERIC_EAT, 2f, 0.8f);
		}
	}

	private void died(BossContext cx) {
		dead = true;
		cleanupWorld(cx);
		bar.removeAll();
		BespokeUtil.chat(cx, REACH, "The rot is gone, and the villager finally rests.");
		LivingEntity e = cx.entity();
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, origAttack);
	}

	private void cleanupWorld(BossContext cx) {
		ServerLevel level = cx.level();
		for (PlacedBlock pb : placed) {
			var state = level.getBlockState(pb.pos);
			if (state.is(Blocks.OAK_PLANKS)) level.setBlock(pb.pos, pb.old, 3, 512);
		}
		placed.clear();
		trades.clear();
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
		cleanupWorld(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, origAttack);
	}

	@Override
	public boolean shields(BossContext cx) {
		return false;
	}

	private static final class EmeraldTossMove implements Move {
		final List<Vec3> spots = new ArrayList<>();
		final List<Boolean> good = new ArrayList<>();
		int tick;
		final int flight = 10;
		final int tradeTicks;

		EmeraldTossMove(BossContext cx, BespokeConfig cfg, Random rng, double k, boolean enraged, ZombieVillagerBoss boss) {
			int n = enraged ? cfg.i("emerald_toss", "emeralds_enraged", 4) : cfg.i("emerald_toss", "emeralds", 3);
			double share = Math.max(0, Math.min(1, enraged ? cfg.d("emerald_toss", "good_share_enraged", 0.35) : cfg.d("emerald_toss", "good_share", 0.5)));
			tradeTicks = (int) Math.round(cfg.d("emerald_toss", "trade_seconds", 4.0) * 20);
			LivingEntity target = BespokeUtil.nearestTarget(cx, REACH);
			Vec3 center = target != null ? target.position() : cx.position();
			double spread = cfg.d("emerald_toss", "spread", 2.0) * k;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / Math.max(1, n) + rng.nextDouble() * 0.5;
				double r = i == 0 ? 0 : spread * (0.6 + rng.nextDouble() * 0.5);
				Vec3 at = BespokeUtil.groundBelow(cx.level(), center.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2, 12);
				spots.add(at);
				good.add(rng.nextDouble() < share);
			}
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			if (tick < flight) {
				for (int i = 0; i < spots.size(); i++) {
					Vec3 s = spots.get(i);
					double p = tick / (double) flight;
					Vec3 hand = cx.entity().position().add(0, 1.4, 0);
					Vec3 at = hand.add(s.subtract(hand).scale(p)).add(0, Math.sin(p * Math.PI) * 2.0, 0);
					BespokeUtil.particles(level, ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0.02);
					if (tick == 1) BespokeUtil.sound(level, cx.entity(), SoundEvents.VILLAGER_TRADE, 2f, 0.8f);
				}
				return false;
			}
			if (tick == flight) {
				for (int i = 0; i < spots.size(); i++) boss.trades.add(new Trade(spots.get(i), good.get(i), tradeTicks));
				BespokeUtil.sound(level, cx.entity(), SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 1.1f);
			}
			return tick > flight + 6;
		}
	}

	private static final class BargainMove implements Move {
		final float damage;
		final double radius;
		final int hex;
		final int wind;
		final Vec3 spot;
		int tick;
		int leave;

		BargainMove(BossContext cx, BespokeConfig cfg, Random rng, double k) {
			this.damage = (float) cfg.d("rot_bargain", "damage", 9.0);
			this.radius = cfg.d("rot_bargain", "radius", 2.6) * k;
			this.hex = (int) Math.round(cfg.d("rot_bargain", "hex_seconds", 4.0) * 20);
			this.wind = 20 + rng.nextInt(7);
			LivingEntity t = BespokeUtil.nearestTarget(cx, REACH);
			Vec3 at = t != null ? t.position() : cx.position();
			this.spot = BespokeUtil.groundBelow(cx.level(), at, 2, 16);
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (leave > 0) return --leave <= 0;
			boolean locked = tick >= wind - 7;
			BespokeUtil.disc(level, spot, radius, 0x6E9E44, locked);
			BespokeUtil.particles(level, ParticleTypes.SMOKE, spot.x, spot.y + 1.4, spot.z, 2, 0.2, 0.2, 0.2, 0.02);
			tick++;
			if (tick >= wind) {
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(spot).horizontalDistance();
					if (d <= radius && Math.abs(v.getY() - spot.y) <= 4.0) {
						BespokeUtil.soul(cx, v, damage, spot, 0.3, 0.1, false);
						BespokeUtil.effect(v, MobEffects.POISON, hex, 0);
						BespokeUtil.effect(v, MobEffects.SLOWNESS, hex, 0);
					}
				}
				BespokeUtil.particles(level, ParticleTypes.SMOKE, spot.x, spot.y + 0.5, spot.z, 24, 1.2, 0.6, 1.2, 0.05);
				BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.BREWING_STAND_BREW, 2.5f, 0.7f);
				leave = 8;
			}
			return false;
		}
	}

	private static final class FeastMove implements Move {
		final double radius;
		final float damage, healPer, maxHeal;
		final int wind;
		int tick;
		int leave;

		FeastMove(BossContext cx, BespokeConfig cfg, Random rng, double k) {
			this.radius = cfg.d("rot_feast", "radius", 3.6) * k;
			this.damage = (float) cfg.d("rot_feast", "damage", 9.0);
			this.healPer = (float) cfg.d("rot_feast", "heal_per_victim", 3.0);
			this.maxHeal = (float) cfg.d("rot_feast", "max_heal", 8.0);
			this.wind = cfg.i("rot_feast", "wind_up_ticks", 16) + rng.nextInt(Math.max(1, cfg.i("rot_feast", "wind_up_jitter", 5) + 1));
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			if (leave > 0) return --leave <= 0;
			Vec3 c = e.position();
			tick++;
			double p = Math.min(1.0, tick / (double) wind);
			double r = radius * (1.0 - p * 0.65);
			boolean locked = wind - tick <= 7;
			BespokeUtil.ring(level, c, radius, 36, 0x6E9E44, locked);
			BespokeUtil.ring(level, c, r, 28, 0x6E9E44, locked);
			if (tick >= wind) {
				float heal = 0;
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(c).horizontalDistance();
					if (d <= radius && Math.abs(v.getY() - c.y) <= 4.0) {
						BespokeUtil.soul(cx, v, damage, c, 0.4, 0.1, false);
						heal = Math.min(maxHeal, heal + healPer);
					}
				}
				if (heal > 0) e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + heal));
				BespokeUtil.sound(level, e, SoundEvents.GENERIC_EXPLODE, 2f, 1.0f);
				BespokeUtil.particles(level, ParticleTypes.SOUL, c.x, c.y + 1, c.z, 30, radius * 0.5, 0.6, radius * 0.5, 0.05);
				leave = 8;
				return false;
			}
			return false;
		}
	}

	private static final class PlagueMove implements Move {
		final float damage;
		final double radius;
		final int cloud, pulse;
		final Vec3 spot;
		final int wind = 24;
		int tick;
		int cloudLeft;
		int pulseClock;

		PlagueMove(BossContext cx, BespokeConfig cfg, Random rng, double k) {
			this.damage = (float) cfg.d("plague_cloud", "damage", 6.0);
			this.radius = cfg.d("plague_cloud", "radius", 2.8) * k;
			this.cloud = (int) Math.round(cfg.d("plague_cloud", "cloud_seconds", 2.6) * 20);
			this.pulse = Math.max(4, cfg.i("plague_cloud", "pulse_ticks", 12));
			LivingEntity t = BespokeUtil.nearestTarget(cx, REACH);
			Vec3 at = t != null ? t.position() : cx.position();
			this.spot = BespokeUtil.groundBelow(cx.level(), at, 2, 16);
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			if (cloudLeft <= 0) {
				boolean locked = tick >= wind - 7;
				BespokeUtil.disc(level, spot, radius, 0x6E9E44, locked);
				if (tick >= wind) {
					cloudLeft = cloud;
					pulseClock = pulse;
					BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.BREWING_STAND_BREW, 2.5f, 0.6f);
				}
				return false;
			}
			BespokeUtil.disc(level, spot, radius, 0x5E8C3A, true);
			BespokeUtil.particles(level, ParticleTypes.CLOUD, spot.x, spot.y + 0.6, spot.z, 3, radius * 0.4, 0.3, radius * 0.4, 0.02);
			if (--pulseClock <= 0) {
				pulseClock = pulse;
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					double d = v.position().subtract(spot).horizontalDistance();
					if (d <= radius && Math.abs(v.getY() - spot.y) <= 4.0) {
						BespokeUtil.soul(cx, v, damage, spot, 0.1, 0.0, false);
					}
				}
				BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.VILLAGER_HURT, 1.8f, 0.6f);
			}
			return --cloudLeft <= 0;
		}
	}

	private static final class PearlMove implements Move {
		Vec3 from;
		Vec3 to;
		final int hops;
		int hop;
		int flight;
		final double k;

		PearlMove(BossContext cx, Random rng, double k) {
			this.k = k;
			this.hops = 2;
			this.from = cx.position();
			this.to = landing(cx, rng);
		}

		private Vec3 landing(BossContext cx, Random rng) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, REACH);
			Vec3 center = t != null ? t.position() : cx.position();
			double a = rng.nextDouble() * Math.PI * 2;
			double r = 5.0 + rng.nextDouble() * 4.0;
			return BespokeUtil.groundBelow(cx.level(), center.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2, 12);
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (flight < 10) {
				flight++;
				double p = flight / 10.0;
				Vec3 at = from.add(to.subtract(from).scale(p)).add(0, Math.sin(p * Math.PI) * 2.6, 0);
				BespokeUtil.particles(level, ParticleTypes.PORTAL, at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.04);
				BespokeUtil.particles(level, ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
				return false;
			}
			// Land and blink.
			cx.entity().setPos(to.x, to.y, to.z);
			BespokeUtil.sound(level, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, 2.4f, 1.25f);
			BespokeUtil.particles(level, ParticleTypes.PORTAL, to.x, to.y + 1, to.z, 24, 0.5, 0.9, 0.5, 0.1);
			BespokeUtil.particles(level, ParticleTypes.REVERSE_PORTAL, from.x, from.y + 1, from.z, 16, 0.5, 0.8, 0.5, 0.08);
			hop++;
			if (hop >= hops) return true;
			from = to;
			to = landing(cx, rng);
			flight = 0;
			BespokeUtil.sound(level, cx.entity(), SoundEvents.ENDER_PEARL_THROW, 2f, 1f);
			return false;
		}
	}

	private static final class BuildMove implements Move {
		final ZombieVillagerBoss boss;
		final BuildMode mode;
		int tick;
		int placedCount;
		int wait = 4;

		enum BuildMode { TOWER, WALL }

		BuildMove(BossContext cx, Random rng, ZombieVillagerBoss boss, boolean tower) {
			this.boss = boss;
			mode = tower ? BuildMode.TOWER : BuildMode.WALL;
			if (mode == BuildMode.WALL) {
				// Precompute the wall cells.
				LivingEntity t = BespokeUtil.nearestTarget(cx, REACH);
				Vec3 me = cx.position();
				Vec3 aim = t != null ? t.position() : me.add(1, 0, 0);
				Vec3 d = aim.subtract(me).multiply(1, 0, 1);
				if (d.lengthSqr() < 0.01) d = new Vec3(1, 0, 0);
				d = d.normalize();
				Vec3 perp = new Vec3(-d.z, 0, d.x);
				BlockPos base = BlockPos.containing(me.x + d.x * 2.6, me.y, me.z + d.z * 2.6);
				for (int row = 0; row < 2; row++) {
					for (int col = -1; col <= 1; col++) {
						BlockPos p = base.offset((int) Math.round(perp.x * col), row, (int) Math.round(perp.z * col));
						if (!cx.level().getBlockState(p).isAir()) continue;
						AABB box = new AABB(p);
						boolean occupied = !cx.level().getEntitiesOfClass(LivingEntity.class, box.inflate(0.05), en -> true).isEmpty();
						if (occupied) continue;
						BlockState old = cx.level().getBlockState(p);
						cx.level().setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 3, 512);
						boss.placed.add(new PlacedBlock(p, old));
						BespokeUtil.sound(cx.level(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.ARMOR_STAND_PLACE, 1.5f, 0.9f);
					}
				}
				wait = 10;
			}
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (mode == BuildMode.TOWER) {
				tick++;
				if (placedCount < 3 && --wait <= 0) {
					wait = 4;
					BlockPos base = BlockPos.containing(cx.entity().getX(), cx.entity().getY() - 0.1, cx.entity().getZ());
					BlockPos p = base;
					// find top of tower
					while (!level.getBlockState(p.above()).isAir() && p.getY() < base.getY() + 5) p = p.above();
					if (level.getBlockState(p).isAir()) {
						BlockState old = level.getBlockState(p);
						level.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), 3, 512);
						boss.placed.add(new PlacedBlock(p, old));
						BespokeUtil.sound(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, SoundEvents.ARMOR_STAND_PLACE, 1.5f, 0.9f);
					}
					placedCount++;
				}
				if (placedCount >= 3) {
					if (wait > 0) wait--;
					else {
						cx.entity().setPos(cx.entity().getX(), cx.entity().getY() + 0.6, cx.entity().getZ());
						wait = 4;
						return tick > 30;
					}
				}
				return false;
			}
			return --wait <= 0;
		}
	}

	private static final class AppleMove implements Move {
		final int bite = 26;
		final float startHealth;
		int tick;

		AppleMove(BespokeConfig cfg, BossContext cx) {
			this.startHealth = cx.entity().getHealth();
		}

		@Override
		public boolean tick(BossContext cx, ZombieVillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			tick++;
			BespokeUtil.particles(level, ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + 1.4, e.getZ(), 2, 0.2, 0.2, 0.2, 0.01);
			if (tick % 6 == 0) BespokeUtil.sound(level, e, SoundEvents.GENERIC_EAT, 1.5f, 0.9f);
			if (e.getHealth() < startHealth - 0.2f) {
				BespokeUtil.chat(cx, REACH, "The bite is spoiled.");
				return true;
			}
			if (tick >= bite) {
				e.heal(6f);
				e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, false, true, true));
				e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0, false, true, true));
				BespokeUtil.sound(level, e, SoundEvents.PLAYER_BURP, 2f, 1f);
				return true;
			}
			return false;
		}
	}
}
