package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Wither: Devourer of Souls. Two phases, false death, meteors, sword, tether and rift. */
public final class WitherBoss implements BossBrain {
	private static final String NAME = "wither";
	private static final double REACH = 40.0;
	private static final String TAG_TETHER_DONE = "just_another_bosses.soul_tether_done";
	private static final String TAG_RIFT_DONE = "just_another_bosses.soul_rift_done";
	private static final String PHASE_TAG = "just_another_bosses.wither_phase";
	private static final int FIRST_COOLDOWN = 200;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Wither", BossEvent.BossBarColor.WHITE);
	private final Set<UUID> helpers = new HashSet<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private boolean tetherDone;
	private boolean riftDone;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int risingTick = -1;
	private int barrageIn;
	private int lastMove = -1;
	private int sizeIn;
	private int armorCheck;
	private boolean armorOn;
	private boolean aiPaused;
	private boolean invulnerable;
	private Move attack;
	private int lastPlayerHits;

	// Saved vanilla-ish attributes for clean-up.
	private double origMaxHealth = 300;
	private double origArmor;
	private double origToughness;
	private double origScale = 1;

	public WitherBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private static final class Spot {
		final Vec3 at;
		final int dropAt;
		final boolean delayed;
		boolean landed;
		boolean falling;
		final int landAt;
		final Set<UUID> hit;

		Spot(Vec3 at, int dropAt, boolean delayed, boolean landed, boolean falling, int landAt, Set<UUID> hit) {
			this.at = at;
			this.dropAt = dropAt;
			this.delayed = delayed;
			this.landed = landed;
			this.falling = falling;
			this.landAt = landAt;
			this.hit = hit;
		}
	}

	private enum MoveKind { BARRAGE, BLADE, WHIRL, REND, TETHER, RIFT }

	private interface Move {
		boolean shields();

		/** Returns true when done. */
		boolean tick(BossContext cx, WitherBoss boss, Random rng);

		default void cleanUp(BossContext cx, WitherBoss boss) {
		}
	}

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		if (dead) return;
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		ServerLevel level = cx.level();

		// Death / phase boundary: phase 1 dies only into the rebirth.
		if (risingTick < 0 && phase == 0 && !invulnerable && e.getHealth() <= phaseMax(cx) * 0.08) {
			startRising(cx, mob);
		}
		if (risingTick < 0 && e.getHealth() <= 0.0f && phase >= 1) {
			died(cx, mob);
			return;
		}

		if (risingTick >= 0) {
			pause(mob, true);
			tickRising(cx, mob);
			updateBar(cx);
			return;
		}

		// Scale health once a second.
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		armorCheck--;
		if (armorCheck <= 0 && !armorOn) {
			armorCheck = 5;
			if (e.getHealth() <= e.getMaxHealth() * 0.5) setArmor(cx, true);
		} else if (armorOn && e.getHealth() > e.getMaxHealth() * 0.5) {
			setArmor(cx, false);
		}

		barrageIn--;
		if (attack != null) {
			pause(mob, true);
			boolean done = attack.tick(cx, this, rng);
			if (done) {
				Move finished = attack;
				attack = null;
				finished.cleanUp(cx, this);
				if (finished instanceof TetherMove) {
					tetherDone = true;
					e.addTag(TAG_TETHER_DONE);
					recover = ticks("boss", "shield_break_recovery_seconds", 3.0);
				} else if (finished instanceof RiftMove rift) {
					riftDone = true;
					e.addTag(TAG_RIFT_DONE);
					if (mob.getTarget() instanceof LivingEntity t && t.entityTags().contains(BespokeUtil.HELPER_TAG)) mob.setTarget(null);
					recover = rift.outcome == 1 ? ticks("soul_rift", "stun_seconds", 4.0) : 0;
				} else {
					boolean barrage = lastMove == 0;
					if (lastMove == 3) {
						cooldown = cadenceNext(cx);
						recover = 0;
					} else {
						double base = barrage ? cfg.d("soul_meteor_barrage", "recovery_seconds", 1.2) : cfg.d("boss", "recovery_seconds", 3.0);
						double spread = barrage ? 0.6 + rng.nextDouble() * 0.8 : 0.6 + rng.nextDouble() * 0.4;
						recover = Math.max(1, (int) Math.round(base * 20 * spread));
						if (barrage) {
							double interval = cfg.d("soul_meteor_barrage", "min_interval_seconds", 14.0);
							barrageIn = (int) (interval * 20 * (0.75 + rng.nextDouble() * 0.5));
						}
					}
				}
				if (lastMove == 0) {
					double interval = cfg.d("soul_meteor_barrage", "min_interval_seconds", 14.0);
					barrageIn = (int) (interval * 20 * (0.75 + rng.nextDouble() * 0.5));
				}
			}
		} else if (recover > 0) {
			pause(mob, true);
			exhausted(cx);
			recover--;
			if (recover <= 0) cooldown = cadenceNext(cx);
		} else {
			pause(mob, false);
			if (phase == 1 && !tetherDone && e.getHealth() / e.getMaxHealth() <= cfg.d("soul_tether", "at_health", 0.6)
					&& cfg.d("soul_tether", "at_health", 0.6) > 0) {
				lastMove = -1;
				attack = new TetherMove();
			} else if (phase == 1 && !riftDone && cfg.d("soul_rift", "at_health", 0.25) > 0
					&& e.getHealth() / e.getMaxHealth() <= cfg.d("soul_rift", "at_health", 0.25)) {
				RiftMove rift = new RiftMove();
				if (rift.begin(cx, this)) {
					attack = rift;
					lastMove = -1;
					double cost = cfg.d("soul_rift", "health_cost_percent", 5.0) / 100.0;
					e.setHealth(Math.max(1f, e.getHealth() - (float) (e.getMaxHealth() * cost)));
					BespokeUtil.chat(cx, REACH, "No... NO! I will not fall, not to you! Come forth... feed me... FEED ME!");
					BespokeUtil.sound(level, e, SoundEvents.WITHER_HURT, 4f, 0.6f);
				}
			} else if (cooldown > 0) {
				cooldown--;
			} else {
				attack = chooseAttack(cx, e);
				if (attack == null) cooldown = 20;
			}
		}

		// Kill-heal: its own blow killing a player gives back 25% of max health.
		if (lastPlayerHits > 0) {
			float gain = (float) (e.getMaxHealth() * cfg.d("boss", "kill_heal_percent", 25.0) / 100.0 * lastPlayerHits);
			e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + gain));
			BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 20, 0.7, 0.7, 0.7, 0.05);
			lastPlayerHits = 0;
		}
		updateBar(cx);
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		cx.entity().setPermanentlyInvulnerable(false);
		LivingEntity e = cx.entity();
		origMaxHealth = e.getAttributeValue(Attributes.MAX_HEALTH);
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 0);
		origToughness = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		origScale = BespokeUtil.attr(e, Attributes.SCALE, 1);
		tetherDone = e.entityTags().contains(TAG_TETHER_DONE);
		riftDone = e.entityTags().contains(TAG_RIFT_DONE);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		if (phase == 1) BespokeUtil.setScale(e, 1.5);
		refreshHealth(cx, true);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, Math.max(8, BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 8)));
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		if (phase == 0 && !e.entityTags().contains("just_another_bosses.greeted")) {
			e.addTag("just_another_bosses.greeted");
			BespokeUtil.chat(cx, REACH, "Soul and skull, bound by your own hand. Now see what you have woken.");
		}
	}

	private double phaseShare() {
		return phase == 0 ? 0.25 : 0.75;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 3.0, true, false, 300.0, players, REACH);
		return Math.max(20.0, total * phaseShare());
	}

	private void refreshHealth(BossContext cx, boolean reset) {
		LivingEntity e = cx.entity();
		double oldMax = Math.max(1.0, e.getMaxHealth());
		float frac = reset ? 1.0f : (float) Math.min(1.0, e.getHealth() / oldMax);
		double max = phaseMax(cx);
		BespokeUtil.setMaxHealth(e, max);
		if (reset) e.setHealth((float) max);
		else e.setHealth((float) Math.min(max, Math.max(1.0, max * frac)));
	}

	private int ticks(String section, String key, double def) {
		return Math.max(1, (int) Math.round(cfg.d(section, key, def) * 20.0));
	}

	private int cadenceNext(BossContext cx) {
		double rate = phase == 1 ? 1.0 + cfg.d("boss", "phase_2_attack_rate", 2.5) / 100.0 : 1.0;
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		BespokeUtil.CadenceState next = c.next(rng, cfg, rate);
		cadenceState = next;
		return next.ticks();
	}

	private BespokeUtil.CadenceState cadenceState;

	private void pause(Mob mob, boolean paused) {
		if (aiPaused == paused) return;
		aiPaused = paused;
		mob.setNoAi(paused);
	}

	private void setArmor(BossContext cx, boolean on) {
		armorOn = on;
		LivingEntity e = cx.entity();
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor + (on ? 12 : 0));
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origToughness + (on ? 6 : 0));
		if (on) {
			BespokeUtil.sound(cx.level(), e, SoundEvents.ANVIL_LAND, 2.0f, 0.7f);
			BespokeUtil.particles(cx.level(), ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 20, 0.7, 0.7, 0.7, 0.03);
		}
	}

	private void setInvulnerable(BossContext cx, boolean value) {
		invulnerable = value;
		cx.entity().setPermanentlyInvulnerable(value);
	}

	private void startRising(BossContext cx, Mob mob) {
		setInvulnerable(cx, true);
		risingTick = 0;
		recover = 0;
		attack = null;
		pause(mob, true);
		LivingEntity e = cx.entity();
		e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.08)));
		bar.hide(cx);
		BespokeUtil.sound(cx.level(), e, SoundEvents.WITHER_DEATH, 4f, 0.7f);
		BespokeUtil.chat(cx, REACH, "So... you can break what you built...");
		for (ServerPlayer p : cx.fighters(REACH)) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Not Yet..."));
	}

	private void tickRising(BossContext cx, Mob mob) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		int t = risingTick++;
		if (t == 0) {
			BespokeUtil.particles(level, ParticleTypes.SMOKE, e.getX(), e.getY() + 1, e.getZ(), 30, 1.0, 1.0, 1.0, 0.04);
		}
		if (t < 90) {
			// silence; a few gathering souls
			if (t % 10 == 0) BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + 1.5, e.getZ(), 3, 0.6, 0.6, 0.6, 0.01);
			return;
		}
		int rb = t - 90;
		if (rb == 0) {
			BespokeUtil.sound(level, e, SoundEvents.WITHER_SPAWN, 5f, 0.8f);
			BespokeUtil.chat(cx, REACH, "Every soul you ever walked upon cried out for me. I answered.");
		}
		// Orbits of soul sand / soul fire while rebuilding.
		if (rb < 190) {
			double ang = rb * 0.22;
			Vec3 c = e.position();
			for (int i = 0; i < 4; i++) {
				double a = ang + i * Math.PI / 2;
				BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, c.x + Math.cos(a) * 2.2, c.y + 1.0, c.z + Math.sin(a) * 2.2, 1, 0, 0, 0, 0);
			}
			// Soul-fire ring: after one second, burns inside in 2-heart pulses.
			if (rb > 20 && rb % 20 == 0) {
				for (LivingEntity v : BespokeUtil.victims(cx, 8.0, true)) {
					double d = v.position().distanceTo(c);
					if (d <= 5.0 && d > 0.2) {
						BespokeUtil.soul(cx, v, Math.min(4f, Math.max(1f, v.getHealth() - 1f)), c, 0.2, 0.0, false);
						BespokeUtil.particles(level, ParticleTypes.FLAME, v.getX(), v.getY() + 0.5, v.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
					}
				}
				BespokeUtil.ring(level, c, 5.0, 32, 0x3FE0FF, false);
			}
			if (rb % 4 == 0) {
				BespokeUtil.ring(level, e.position(), 5.0, 24, 0x3FE0FF, false);
				BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + 1.5, e.getZ(), 5, 1.0, 1.0, 1.0, 0.04);
			}
			// health bar refills
			e.setHealth(Math.max(1f, (float) (phaseMax(cx) * Math.min(1.0, rb / 80.0))));
			return;
		}
		// Rise complete: phase 2.
		phase = 1;
		e.addTag(PHASE_TAG + "_1");
		risingTick = -1;
		setInvulnerable(cx, false);
		BespokeUtil.setScale(e, 1.5);
		refreshHealth(cx, true);
		pause(mob, false);
		cooldown = FIRST_COOLDOWN; // 10 s
		BespokeUtil.sound(level, e, SoundEvents.WITHER_SPAWN, 5f, 0.7f);
		BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_BOOM, 4f, 0.7f);
		BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 1, 0, 0, 0, 0);
		for (LivingEntity v : BespokeUtil.victims(cx, 7.0, true)) {
			Vec3 d = v.position().subtract(e.position()).multiply(1, 0, 1);
			if (d.lengthSqr() < 0.01) d = new Vec3(0, 0, 1);
			d = d.normalize().scale(1.6);
			v.setDeltaMovement(v.getDeltaMovement().add(d.x, 0.4, d.z));
		}
		for (ServerPlayer p : cx.fighters(REACH)) p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Wither: Devourer of Souls rises."));
	}

	private void died(BossContext cx, Mob mob) {
		dead = true;
		setInvulnerable(cx, false);
		if (attack != null) {
			attack.cleanUp(cx, this);
			attack = null;
		}
		cleanHelpers(cx);
		bar.removeAll();
		BespokeUtil.chat(cx, REACH, "The souls... are free... at last...");
		BespokeUtil.setScale(cx.entity(), origScale);
		BespokeUtil.setAttr(cx.entity(), Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(cx.entity(), Attributes.ARMOR_TOUGHNESS, origToughness);
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		double frac = e.getHealth() / e.getMaxHealth();
		boolean phase2 = phase == 1;
		boolean below = phase2 && frac <= cfg.d("soul_rend", "below_health", 0.5);
		List<Integer> options = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		if (barrageIn <= 0) {
			options.add(0);
			weights.add(cfg.d("soul_meteor_barrage", "weight", 1.0));
		}
		if (below && cfg.d("soul_blade", "weight", 1.0) > 0 && nearest(cx, cfg.d("soul_blade", "range", 24.0)) != null) {
			options.add(1);
			weights.add(cfg.d("soul_blade", "weight", 1.0));
		}
		if (below && cfg.d("soul_whirl", "weight", 1.0) > 0 && nearest(cx, cfg.d("soul_whirl", "range", 12.0)) != null) {
			options.add(2);
			weights.add(cfg.d("soul_whirl", "weight", 1.0));
		}
		if (below && cfg.d("soul_rend", "weight", 1.2) > 0 && nearest(cx, cfg.d("soul_rend", "range", 16.0)) != null) {
			options.add(3);
			weights.add(cfg.d("soul_rend", "weight", 1.2));
		}
		while (!options.isEmpty()) {
			double total = 0;
			for (int i = 0; i < weights.size(); i++) {
				if (options.get(i) == lastMove) weights.set(i, weights.get(i) * 0.4);
				total += weights.get(i);
			}
			double roll = rng.nextDouble() * total;
			int idx = 0;
			for (int i = 0; i < weights.size(); i++) {
				roll -= weights.get(i);
				if (roll < 0) {
					idx = i;
					break;
				}
			}
			int kind = options.remove(idx);
			weights.remove(idx);
			Move move = null;
			if (kind == 0) {
				BarrageMove b = new BarrageMove(cfg, rng, cx);
				if (b.active) move = b;
			} else if (kind == 1) {
				BladeMove b = new BladeMove(cx, rng, cfg);
				if (b.active) move = b;
			} else if (kind == 2) {
				WhirlMove w = new WhirlMove(cx, rng, cfg);
				if (w.active) move = w;
			} else {
				RendMove r = new RendMove(cx, rng, cfg);
				if (r.active) move = r;
			}
			if (move != null) {
				lastMove = kind;
				playCue(cx, kind);
				return move;
			}
		}
		return null;
	}

	private LivingEntity nearest(BossContext cx, double reach) {
		LivingEntity target = BespokeUtil.nearestTarget(cx, reach);
		return target != null && target.distanceToSqr(cx.position()) <= reach * reach ? target : null;
	}

	private void playCue(BossContext cx, int kind) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		switch (kind) {
			case 0 -> {
				BespokeUtil.sound(level, e, SoundEvents.ENDER_DRAGON_GROWL, 3f, 0.5f);
				BespokeUtil.sound(level, e, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.5f);
			}
			case 1 -> {
				BespokeUtil.sound(level, e, SoundEvents.ANVIL_USE, 2f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 2f, 0.7f);
			}
			case 2 -> {
				BespokeUtil.sound(level, e, SoundEvents.WITHER_AMBIENT, 2.5f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.BREEZE_CHARGE, 2f, 0.6f);
			}
			case 3 -> {
				BespokeUtil.sound(level, e, SoundEvents.RAVAGER_ROAR, 2.5f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.WARDEN_SONIC_CHARGE, 2f, 0.7f);
			}
		}
	}

	private void exhausted(BossContext cx) {
		LivingEntity e = cx.entity();
		BespokeUtil.particles(cx.level(), ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + 1, e.getZ(), 2, 0.6, 0.3, 0.6, 0.01);
		if (recover % 8 == 0) BespokeUtil.sound(cx.level(), e, SoundEvents.WITHER_AMBIENT, 1.5f, 0.35f);
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		String name = phase == 0 ? "Wither" : "Wither: Devourer of Souls";
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.RED;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), name, col, risingTick < 0);
	}

	private void cleanHelpers(BossContext cx) {
		for (UUID id : new ArrayList<>(helpers)) {
			Entity found = findEntity(cx.level(), id, cx.position());
			if (found != null) found.discard();
		}
		helpers.clear();
	}

	private static Entity findEntity(ServerLevel level, UUID id, Vec3 around) {
		for (ServerPlayer p : level.players()) {
			if (!p.getUUID().equals(id)) continue;
			return p;
		}
		AABBbox:
		{
			var box = new net.minecraft.world.phys.AABB(around.x - 64, around.y - 32, around.z - 64, around.x + 64, around.y + 48, around.z + 64);
			for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
		}
		return null;
	}

	@Override
	public void cleanUp(BossContext cx) {
		if (attack != null) {
			attack.cleanUp(cx, this);
			attack = null;
		}
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		if (e instanceof Mob mob) mob.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origToughness);
	}

	@Override
	public boolean shields(BossContext cx) {
		if (risingTick >= 0) return true;
		return attack != null && attack.shields();
	}

	// ----- Attacks -----

	private final class BarrageMove implements Move {
		final List<Spot> spots = new ArrayList<>();
		final int damage;
		final int edge;
		final int witherTicks;
		final boolean breakBlocks;
		int tick;
		int lastLand;
		boolean active;

		BarrageMove(BespokeConfig cfg, Random rng, BossContext cx) {
			this.damage = (int) Math.round(cfg.d("soul_meteor_barrage", "damage", 9.0));
			this.edge = (int) Math.round(cfg.d("soul_meteor_barrage", "damage_edge", 4.0));
			this.witherTicks = (int) Math.round(cfg.d("soul_meteor_barrage", "wither_seconds", 4.0) * 20);
			this.breakBlocks = cfg.b("soul_meteor_barrage", "break_blocks", true);
			List<LivingEntity> targets = BespokeUtil.victims(cx, REACH, false);
			if (targets.isEmpty()) return;
			// pay cost
			LivingEntity e = cx.entity();
			double cost = cfg.d("soul_meteor_barrage", "health_cost_percent", 0.75) / 100.0;
			if (cost > 0) e.setHealth(Math.max(1f, e.getHealth() - (float) (e.getMaxHealth() * cost)));
			int spotsPer = cfg.i("soul_meteor_barrage", "spots_per_player", 10);
			int perWave = Math.max(1, cfg.i("soul_meteor_barrage", "meteors_per_wave", 2));
			double extraRate = cfg.d("soul_meteor_barrage", "extra_player_rate", 1.0);
			int cap = cfg.i("soul_meteor_barrage", "max_spots", 72);
			int n = targets.size();
			int total = (int) Math.round(spotsPer * (1 + extraRate * (n - 1)));
			total = Math.min(cap, Math.max(n * 2, total));
			int perTarget = Math.max(2, (total + n - 1) / n);
			int extra = perTarget - 1;
			int waves = (extra + perWave - 1) / perWave + 1;
			int dropAt = 40;
			double delayedChance = cfg.d("soul_meteor_barrage", "delayed_chance", 0.2);
			for (int wave = 0; wave < waves; wave++) {
				boolean delayed = rng.nextDouble() < delayedChance;
				boolean last = wave + 1 == waves;
				int inWave = last ? 1 : Math.min(perWave, extra - wave * perWave);
				for (LivingEntity target : targets) {
					double start = rng.nextDouble() * Math.PI * 2;
					for (int k = 0; k < inWave; k++) {
						Vec3 at;
						if (last) at = target.position();
						else {
							double slice = Math.PI * 2 / inWave;
							double ang = start + k * slice + (rng.nextDouble() - 0.5) * 0.6 * slice;
							double r = 4.5 + rng.nextDouble() * 7.5;
							at = target.position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
						}
						at = BespokeUtil.groundBelow(cx.level(), at, 4, 32);
						int flight = delayed ? 25 : 16;
						spots.add(new Spot(at, dropAt, delayed, false, false, dropAt + flight, new HashSet<>()));
					}
				}
				int jitter = (int) Math.round((rng.nextDouble() * 2 - 1) * 2);
				dropAt += 7 + jitter + (delayed ? 9 : 0);
			}
			lastLand = dropAt;
			active = true;
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.WITHER_AMBIENT, 4f, 0.5f);
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.END_PORTAL_SPAWN, 2f, 0.7f);
		}

		@Override
		public boolean shields() {
			return false;
		}

		@Override
		public boolean tick(BossContext cx, WitherBoss boss, Random rng) {
			ServerLevel level = cx.level();
			for (Spot s : spots) {
				if (s.landed) continue;
				boolean locked = tick >= s.dropAt - 6;
				BespokeUtil.ring(level, s.at, 2.5, 16, 0x3FE0FF, locked);
				if (tick == s.dropAt) {
					BespokeUtil.sound(level, s.at.x, s.at.y, s.at.z, SoundEvents.WITHER_SHOOT, 1.5f, 0.7f);
				}
				if (tick >= s.dropAt && tick < s.landAt) {
					int flight = s.landAt - s.dropAt;
					double p = (tick - s.dropAt + 1.0) / flight;
					double y = s.at.y + 18.0 * (1.0 - p);
					BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, s.at.x, y, s.at.z, 4, 0.3, 0.6, 0.3, 0.02);
					BespokeUtil.particles(level, ParticleTypes.SMOKE, s.at.x, y, s.at.z, 2, 0.2, 0.4, 0.2, 0.01);
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						if (s.hit.contains(v.getUUID())) continue;
						if (v.position().distanceToSqr(s.at.x, v.getY(), s.at.z) < 1.1 * 1.1 && v.getY() + v.getBbHeight() >= y && v.getY() <= y + 1.4) {
							s.hit.add(v.getUUID());
							boolean killed = BespokeUtil.soul(cx, v, damage, s.at, 0.6, 0.25, false);
							if (killed && v instanceof ServerPlayer) boss.lastPlayerHits++;
							BespokeUtil.effect(v, MobEffects.WITHER, witherTicks, 0);
						}
					}
				}
				if (tick >= s.landAt) {
					s.landed = true;
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						if (s.hit.contains(v.getUUID())) continue;
						double dx = v.getX() - s.at.x, dz = v.getZ() - s.at.z;
						double d = Math.sqrt(dx * dx + dz * dz);
						double dy = v.getY() - s.at.y;
						if (d <= 2.5 && dy >= -1.0 && dy <= 3.0) {
							float dmg = (float) (damage + (edge - damage) * Math.min(1.0, d / 2.5));
							boolean killed = BespokeUtil.soul(cx, v, dmg, s.at, 0.6, 0.2, false);
							if (killed && v instanceof ServerPlayer) boss.lastPlayerHits++;
							BespokeUtil.effect(v, MobEffects.WITHER, witherTicks, 0);
						}
					}
					BespokeUtil.particles(level, ParticleTypes.EXPLOSION, s.at.x, s.at.y + 0.4, s.at.z, 1, 0, 0, 0, 0);
					BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, s.at.x, s.at.y + 0.4, s.at.z, 30, 1.5, 0.6, 1.5, 0.05);
					BespokeUtil.sound(level, s.at.x, s.at.y, s.at.z, SoundEvents.GENERIC_EXPLODE, 2f, 0.7f);
					if (breakBlocks) breakBlocks(level, s.at);
				}
			}
			tick++;
			return tick > lastLand + 48;
		}

		private void breakBlocks(ServerLevel level, Vec3 at) {
			BlockPos base = BlockPos.containing(at.x, at.y, at.z);
			for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
				BlockPos p = base.offset(dx, dy, dz);
				var state = level.getBlockState(p);
				if (!state.isAir() && state.getDestroySpeed(level, p) >= 0 && state.getDestroySpeed(level, p) < 50) {
					level.destroyBlock(p, false);
				}
			}
		}
	}

	private final class BladeMove implements Move {
		int damage;
		int cleaves;
		int wind;
		int windJitter;
		int fall;
		int buried;
		int shatter;
		boolean active;
		Vec3 hilt;
		double dirX = 1, dirZ = 0;
		boolean locked;
		int tick;
		long seed;

		BladeMove(BossContext cx, Random rng, BespokeConfig cfg) {
			LivingEntity target = BespokeUtil.nearestTarget(cx, cfg.d("soul_blade", "range", 24.0));
			if (target == null) return;
			this.damage = (int) Math.round(cfg.d("soul_blade", "damage", 12.0));
			int min = cfg.i("soul_blade", "min_cleaves", 2);
			int max = Math.max(min, cfg.i("soul_blade", "max_cleaves", 3));
			this.cleaves = min + rng.nextInt(max - min + 1);
			this.wind = 18 + rng.nextInt(21);
			this.windJitter = 0;
			this.seed = rng.nextLong();
			this.active = true;
			aim(cx, target);
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.ANVIL_USE, 2.5f, 0.5f);
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.WARDEN_SONIC_CHARGE, 2.5f, 0.5f);
		}

		private void aim(BossContext cx, LivingEntity target) {
			if (target == null) target = BespokeUtil.nearestTarget(cx, 36);
			if (target == null) return;
			Vec3 from = cx.position();
			double dx = target.getX() - from.x, dz = target.getZ() - from.z;
			double len = Math.sqrt(dx * dx + dz * dz);
			if (len > 0.1) {
				dirX = dx / len;
				dirZ = dz / len;
			}
			double back = 6.5 * 0.55;
			hilt = new Vec3(target.getX() - dirX * back, target.getY(), target.getZ() - dirZ * back);
		}

		@Override
		public boolean shields() {
			return false;
		}

		@Override
		public boolean tick(BossContext cx, WitherBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (hilt == null) {
				LivingEntity t = BespokeUtil.nearestTarget(cx, 24);
				if (t == null) return true;
				aim(cx, t);
			}
			tick++;
			if (shatter > 0) {
				shatter--;
				BespokeUtil.particles(level, ParticleTypes.CRIT, hilt.x + dirX * 3, hilt.y + 1, hilt.z + dirZ * 3, 8, 0.8, 0.8, 0.8, 0.05);
				return shatter <= 0;
			}
			if (buried > 0) {
				buried--;
				BespokeUtil.strip(level, hilt, new Vec3(dirX, 0, dirZ), 6.5, 1.3, 0x3FE0FF, true);
				if (buried == 0) {
					if (--cleaves <= 0) {
						shatter = 10;
						BespokeUtil.sound(level, hilt.x, hilt.y, hilt.z, SoundEvents.ITEM_BREAK, 3f, 0.6f);
					} else {
						wind = 12 + rng.nextInt(6);
						if (rng.nextDouble() < 0.3) wind = 24 + rng.nextInt(11);
						locked = false;
					}
				}
				return false;
			}
			if (fall > 0) {
				fall--;
				BespokeUtil.strip(level, hilt, new Vec3(dirX, 0, dirZ), 6.5, 1.3, 0x3FE0FF, true);
				if (fall == 2) {
					Vec3 perp = new Vec3(-dirZ, 0, dirX);
					for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
						Vec3 rel = v.position().subtract(hilt);
						double along = rel.x * dirX + rel.z * dirZ;
						double side = rel.x * perp.x + rel.z * perp.z;
						if (along >= -0.2 && along <= 6.7 && Math.abs(side) <= 1.45 && Math.abs(v.getY() - hilt.y) <= 3.2) {
							boolean killed = BespokeUtil.physical(cx, v, damage, cx.position(), 1.4, 0.45, true);
							if (killed && v instanceof ServerPlayer) boss.lastPlayerHits++;
							v.setDeltaMovement(v.getDeltaMovement().add(perp.x * side * 0.8, 0.2, perp.z * side * 0.8));
						}
					}
					BespokeUtil.sound(level, hilt.x, hilt.y, hilt.z, SoundEvents.PLAYER_ATTACK_SWEEP, 3f, 0.7f);
					BespokeUtil.particles(level, ParticleTypes.SWEEP_ATTACK, hilt.x + dirX * 3, hilt.y + 0.5, hilt.z + dirZ * 3, 3, 1.5, 0.2, 1.5, 0.02);
				}
				if (fall == 0) buried = 4 + rng.nextInt(13);
				return false;
			}
			// Wind up / aiming.
			if (!locked) {
				aim(cx, BespokeUtil.nearestTarget(cx, 36));
			}
			wind--;
			locked = wind <= 8;
			BespokeUtil.strip(level, hilt, new Vec3(dirX, 0, dirZ), 6.5, 1.3, 0x3FE0FF, locked);
			if (wind <= 0) {
				fall = 3;
				BespokeUtil.sound(level, hilt.x, hilt.y, hilt.z, SoundEvents.PLAYER_ATTACK_SWEEP, 2.5f, 0.8f);
			}
			return false;
		}
	}

	private final class WhirlMove implements Move {
		int draw = 14;
		int wind;
		int spin;
		int shatter;
		int spinsLeft;
		int hits = 0;
		boolean active;
		Vec3 chase;
		Vec3 center;
		double blade = 1.0;
		int tick;

		WhirlMove(BossContext cx, Random rng, BespokeConfig cfg) {
			LivingEntity target = BespokeUtil.nearestTarget(cx, cfg.d("soul_whirl", "range", 12.0));
			if (target == null) return;
			init(rng, cfg);
			chase = target.position();
			center = cx.position();
			active = true;
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.WITHER_AMBIENT, 3f, 0.7f);
		}

		private void init(Random rng, BespokeConfig cfg) {
			int min = cfg.i("soul_whirl", "min_spins", 2);
			int max = Math.max(min, cfg.i("soul_whirl", "max_spins", 3));
			spinsLeft = min + rng.nextInt(max - min + 1);
			wind = 20 + rng.nextInt(17);
			draw = 14;
		}

		@Override
		public boolean shields() {
			return false;
		}

		@Override
		public boolean tick(BossContext cx, WitherBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			BespokeConfig cfg = boss.cfg;
			tick++;
			if (draw > 0) {
				draw--;
				LivingEntity t = BespokeUtil.nearestTarget(cx, 16);
				if (t != null) chase = t.position();
				Vec3 goal = new Vec3(chase.x, chase.y - 0.3, chase.z);
				Vec3 step = goal.subtract(e.position()).scale(0.15);
				e.setPos(e.getX() + step.x, e.getY() + step.y, e.getZ() + step.z);
				center = e.position();
				BespokeUtil.ring(level, center, 7.0, 40, 0x3FE0FF, false);
				return false;
			}
			if (shatter > 0) {
				shatter--;
				BespokeUtil.ring(level, center, 7.0, 32, 0x3FE0FF, true);
				BespokeUtil.particles(level, ParticleTypes.CRIT, center.x, center.y + 1, center.z, 10, 1.5, 0.5, 1.5, 0.05);
				return shatter <= 0;
			}
			if (spin > 0) {
				spin--;
				moveToward(e, chase, 0.2);
				center = e.position();
				blade = center.y + 0.9;
				BespokeUtil.ring(level, new Vec3(center.x, center.y, center.z), 7.0, 44, 0x3FE0FF, true);
				if (spin == 9) {
					float dmg = (float) cfg.d("soul_whirl", "damage", 10.0);
					for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
						double dx = v.getX() - center.x, dz = v.getZ() - center.z;
						double d = Math.sqrt(dx * dx + dz * dz);
						double relY = v.getY() - blade;
						if (d <= 7.0 && d > 0.2 && relY >= -2.4 && relY <= 0.6) {
							boolean killed = BespokeUtil.physical(cx, v, dmg, center, 1.4, 0.4, true);
							if (killed && v instanceof ServerPlayer) boss.lastPlayerHits++;
						}
					}
					BespokeUtil.sound(level, center.x, center.y + 1, center.z, SoundEvents.PLAYER_ATTACK_SWEEP, 3f, 0.6f);
				}
				if (spin == 0) {
					if (--spinsLeft <= 0) {
						shatter = 10;
						BespokeUtil.sound(level, center.x, center.y + 1, center.z, SoundEvents.ITEM_BREAK, 3f, 0.6f);
					} else {
						wind = 10 + rng.nextInt(5);
						if (rng.nextDouble() < 0.3) wind = 24 + rng.nextInt(11);
					}
				}
				return false;
			}
			// windup
			LivingEntity t = BespokeUtil.nearestTarget(cx, 16);
			if (t != null) chase = t.position();
			e.setPos(e.getX(), chase.y - 0.3, e.getZ());
			center = e.position();
			blade = center.y + 0.9;
			wind--;
			boolean locked = wind <= 8;
			BespokeUtil.ring(level, center, 7.0, 40, 0x3FE0FF, locked);
			if (wind <= 0) {
				spin = 10;
				hits = 0;
				BespokeUtil.sound(level, center.x, center.y + 1, center.z, SoundEvents.PLAYER_ATTACK_SWEEP, 2.5f, 0.9f);
			}
			return false;
		}

		private void moveToward(LivingEntity e, Vec3 goal, double speed) {
			Vec3 d = goal.subtract(e.position()).multiply(1, 0, 1);
			double len = d.length();
			if (len < 1.5) return;
			Vec3 step = d.normalize().scale(Math.min(speed, len));
			e.setPos(e.getX() + step.x, e.getY(), e.getZ() + step.z);
		}
	}

	private final class RendMove implements Move {
		int wind;
		int more;
		int windMax;
		boolean lunging;
		int lungeT;
		int lungeMax;
		Vec3 aim;
		Vec3 from;
		Vec3 to;
		Set<UUID> hit = new HashSet<>();
		boolean active;
		int tick;
		float lungeDamage;
		float crashDamage;
		float crashEdge;

		RendMove(BossContext cx, Random rng, BespokeConfig cfg) {
			LivingEntity target = BespokeUtil.nearestTarget(cx, cfg.d("soul_rend", "range", 16.0));
			if (target == null) return;
			int min = cfg.i("soul_rend", "min_lunges", 1);
			int max = Math.max(min, cfg.i("soul_rend", "max_lunges", 2));
			this.more = min + rng.nextInt(max - min + 1) - 1;
			this.windMax = 30 + rng.nextInt(17);
			this.wind = windMax;
			this.aim = target.position();
			this.lungeDamage = (float) cfg.d("soul_rend", "lunge_damage", 14.0);
			this.crashDamage = (float) cfg.d("soul_rend", "crash_damage", 8.0);
			this.crashEdge = (float) cfg.d("soul_rend", "crash_damage_edge", 4.0);
			this.active = true;
			double cost = cfg.d("soul_rend", "health_cost_percent", 0.75) / 100.0;
			if (cost > 0) cx.entity().setHealth(Math.max(1f, cx.entity().getHealth() - (float) (cx.entity().getMaxHealth() * cost)));
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.WITHER_AMBIENT, 3f, 0.5f);
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.WARDEN_SONIC_CHARGE, 2f, 0.7f);
		}

		@Override
		public boolean shields() {
			return false;
		}

		@Override
		public boolean tick(BossContext cx, WitherBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			tick++;
			if (lunging) {
				lungeT++;
				double p = Math.min(1.0, lungeT / (double) lungeMax);
				Vec3 pos = from.add(to.subtract(from).scale(p));
				e.setPos(pos.x, pos.y, pos.z);
				// Hit along the path segment.
				for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
					if (hit.contains(v.getUUID())) continue;
					if (Math.abs(v.getY() - pos.y) > 3.5) continue;
					double dx = v.getX() - pos.x, dz = v.getZ() - pos.z;
					if (dx * dx + dz * dz <= 1.6 * 1.6) {
						hit.add(v.getUUID());
						boolean killed = BespokeUtil.physical(cx, v, lungeDamage, from, 1.2, 0.3, true);
						if (killed && v instanceof ServerPlayer) boss.lastPlayerHits++;
					}
				}
				BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y + 0.6, pos.z, 6, 0.6, 0.5, 0.6, 0.03);
				if (p >= 1.0) {
					lunging = false;
					// Crash.
					for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
						double dx = v.getX() - to.x, dz = v.getZ() - to.z;
						double d = Math.sqrt(dx * dx + dz * dz);
						if (d <= 3.5 && Math.abs(v.getY() - to.y) <= 4.0) {
							float dmg = (float) (crashDamage + (crashEdge - crashDamage) * Math.min(1.0, d / 3.5));
							boolean killed = BespokeUtil.physical(cx, v, dmg, to, 1.4, 0.4, true);
							if (killed && v instanceof ServerPlayer) boss.lastPlayerHits++;
						}
					}
					BespokeUtil.ring(level, to, 3.5, 28, 0x3FE0FF, true);
					BespokeUtil.particles(level, ParticleTypes.EXPLOSION, to.x, to.y + 0.3, to.z, 1, 0, 0, 0, 0);
					BespokeUtil.sound(level, to.x, to.y, to.z, SoundEvents.GENERIC_EXPLODE, 2.5f, 0.7f);
					if (more-- > 0) {
						windMax = 18;
						wind = windMax;
						aim = BespokeUtil.nearestTarget(cx, 24) != null ? BespokeUtil.nearestTarget(cx, 24).position() : to;
						return false;
					}
					return true;
				}
				return false;
			}
			if (wind > 0) {
				boolean locked = wind <= 10;
				if (!locked) {
					LivingEntity t = BespokeUtil.nearestTarget(cx, 24);
					if (t != null) aim = t.position();
				}
				from = e.position();
				Vec3 dir = aim.subtract(from).multiply(1, 0, 1);
				double len = Math.max(0.01, dir.length());
				double reach = Math.min(22.0, len + 3.0);
				Vec3 end = new Vec3(from.x + dir.x / len * reach, aim.y, from.z + dir.z / len * reach);
				BespokeUtil.strip(level, from, dir.scale(1 / len), reach, 1.6, 0x3FE0FF, locked);
				BespokeUtil.ring(level, end, 3.5, 28, 0x3FE0FF, locked);
				wind--;
				if (wind <= 0) {
					from = e.position();
					Vec3 d = aim.subtract(from).multiply(1, 0, 1);
					double l = Math.max(0.01, d.length());
					double r = Math.min(22.0, l + 3.0);
					to = new Vec3(from.x + d.x / l * r, aim.y, from.z + d.z / l * r);
					lungeMax = Math.max(7, Math.min(11, (int) Math.ceil(r / 3.5)));
					lungeT = 0;
					hit.clear();
					lunging = true;
					BespokeUtil.sound(level, from.x, from.y, from.z, SoundEvents.WITHER_SHOOT, 3f, 0.6f);
				}
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx, WitherBoss boss) {
			LivingEntity e = cx.entity();
			if (e.getY() < -100) e.setPos(e.getX(), 80, e.getZ());
		}
	}

	private final class TetherMove implements Move {
		final List<UUID> skeletons = new ArrayList<>();
		final List<Vec3> spots = new ArrayList<>();
		int tick;
		int healClock;
		int callAt = 40;
		final int count;
		final float healPercent;

		TetherMove() {
			int players = 1;
			count = Math.max(1, Math.min(cfg.i("soul_tether", "max_skeletons", 16),
					(int) Math.round(cfg.d("soul_tether", "skeletons", 5.0) * (1 + cfg.d("soul_tether", "extra_player_rate", 0.3) * (players - 1)))));
			healPercent = (float) (cfg.d("soul_tether", "heal_percent_per_second", 0.4) / 100.0);
		}

		@Override
		public boolean shields() {
			return true;
		}

		@Override
		public boolean tick(BossContext cx, WitherBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			if (tick == 0) {
				int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
				int wanted = Math.max(1, Math.min(cfg.i("soul_tether", "max_skeletons", 16),
						(int) Math.round(cfg.d("soul_tether", "skeletons", 5.0) * (1 + cfg.d("soul_tether", "extra_player_rate", 0.3) * (players - 1)))));
				for (int i = 0; i < wanted; i++) {
					double a = i * Math.PI * 2 / wanted;
					Vec3 at = BespokeUtil.groundBelow(level, e.position().add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5), 4, 16);
					spots.add(at);
				}
				BespokeUtil.sound(level, e, SoundEvents.EVOKER_PREPARE_SUMMON, 3f, 0.5f);
				BespokeUtil.sound(level, e, SoundEvents.CONDUIT_ACTIVATE, 3f, 0.5f);
			}
			tick++;
			if (tick < callAt) {
				for (Vec3 s : spots) {
					BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, s.x, s.y + 0.2, s.z, 2, 0.2, 0.1, 0.2, 0.02);
					if (tick % 4 == 0) BespokeUtil.particles(level, ParticleTypes.SOUL, s.x, s.y + 1, s.z, 4, 0.1, 1.0, 0.1, 0.02);
				}
				return false;
			}
			if (tick == callAt) {
				for (int i = 0; i < spots.size(); i++) {
					Vec3 s = spots.get(i);
					Mob sk = BespokeUtil.summonMob(level, EntityTypes.WITHER_SKELETON, s, boss.helpers);
					if (sk == null) continue;
					sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_AXE));
					sk.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
					sk.addTag("just_another_bosses.tether_" + i);
					skeletons.add(sk.getUUID());
					LivingEntity target = BespokeUtil.nearestTarget(cx, 40);
					if (target != null && sk instanceof Mob sm) sm.setTarget(target);
				}
				BespokeUtil.sound(level, e, SoundEvents.WITHER_SPAWN, 3f, 0.7f);
			}
			// Tick guard cycle: 3s shield up, 2s down, staggered.
			List<LivingEntity> alive = new ArrayList<>();
			for (UUID id : new ArrayList<>(skeletons)) {
				Entity en = findEntity(level, id, e.position());
				if (en instanceof LivingEntity le && le.isAlive()) {
					alive.add(le);
					int offset = Math.abs(le.getUUID().hashCode()) % 100;
					int cyc = (tick + offset) % 100;
					boolean guardUp = cyc < 60;
					le.setPermanentlyInvulnerable(guardUp);
					if (cyc == 0 || cyc == 60) {
												if (guardUp) BespokeUtil.sound(level, le, SoundEvents.SHIELD_BLOCK, 1.0f, 1.0f);
						else BespokeUtil.sound(level, le, SoundEvents.ITEM_BREAK, 1.0f, 1.0f);
					}
					// Soul tether line
					if (tick % 3 == 0) {
						line(level, le.getEyePosition(), e.getEyePosition(), ParticleTypes.SOUL_FIRE_FLAME);
					}
				} else {
					skeletons.remove(id);
					if (en != null) en.discard();
				}
			}
			if (alive.isEmpty()) {
				BespokeUtil.sound(level, e, SoundEvents.ITEM_BREAK, 4f, 0.5f);
				BespokeUtil.sound(level, e, SoundEvents.WITHER_HURT, 4f, 0.6f);
				BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 60, 1.2, 1.2, 1.2, 0.2);
				return true;
			}
			if (++healClock >= 10) {
				healClock = 0;
				float gain = (float) (e.getMaxHealth() * healPercent * alive.size() * 10 / 20.0);
				e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + gain));
				BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1, e.getZ(), 8, 0.5, 0.5, 0.5, 0.03);
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx, WitherBoss boss) {
			for (UUID id : skeletons) {
				Entity en = findEntity(cx.level(), id, cx.position());
				if (en != null) en.discard();
			}
			skeletons.clear();
		}
	}

	private final class RiftMove implements Move {
		Vec3 center;
		final List<UUID> anchors = new ArrayList<>();
		final List<UUID> mobs = new ArrayList<>();
		int orderIndex;
		int tick;
		int waveIn;
		int outcome; // 0 open, 1 sealed, 2 sated
		boolean active;
		final int anchorsCount;
		final int waveTicks;
		final int maxMobs;

		RiftMove() {
			anchorsCount = cfg.i("soul_rift", "anchors", 3);
			waveTicks = (int) Math.round(cfg.d("soul_rift", "wave_seconds", 7.5) * 20);
			maxMobs = cfg.i("soul_rift", "max_mobs", 4);
		}

		boolean begin(BossContext cx, WitherBoss boss) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			Vec3 pos = BespokeUtil.groundBelow(level, e.position().add(rng.nextDouble() * 10 - 5, 0, rng.nextDouble() * 10 - 5), 4, 16);
			center = pos;
			for (int i = 0; i < anchorsCount; i++) {
				double a = i * Math.PI * 2 / anchorsCount;
				Vec3 at = pos.add(Math.cos(a) * 5.5, 1.3, Math.sin(a) * 5.5);
				ArmorStand stand = (ArmorStand) EntityTypes.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
				if (stand == null) continue;
				BespokeUtil.tagHelper(stand);
				stand.setPos(at.x, at.y, at.z);
				stand.setNoGravity(true);
				stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHER_STAR));
				stand.setCustomName(net.minecraft.network.chat.Component.literal("\u2726 Soul Anchor"));
				stand.setCustomNameVisible(true);
				stand.setPermanentlyInvulnerable(i != 0);
				level.addFreshEntity(stand);
				anchors.add(stand.getUUID());
				boss.helpers.add(stand.getUUID());
			}
			orderIndex = 0;
			spawnWave(cx, boss, cfg.i("soul_rift", "first_wave", 2));
			waveIn = waveTicks;
			active = true;
			BespokeUtil.sound(level, pos.x, pos.y, pos.z, SoundEvents.END_PORTAL_SPAWN, 3f, 0.5f);
			BespokeUtil.sound(level, e, SoundEvents.WITHER_AMBIENT, 4f, 0.6f);
			return true;
		}

		@Override
		public boolean shields() {
			return true;
		}

		private void spawnWave(BossContext cx, WitherBoss boss, int amount) {
			ServerLevel level = cx.level();
			int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
			int extra = cfg.i("soul_rift", "extra_mobs_per_player", 1);
			int cap = maxMobs + extra * Math.max(0, players - 1);
			int alive = 0;
			for (UUID id : new ArrayList<>(mobs)) {
				Entity en = findEntity(level, id, center);
				if (en instanceof LivingEntity le && le.isAlive()) alive++;
				else mobs.remove(id);
			}
			for (int i = 0; i < amount && alive < cap; i++) {
				double a = rng.nextDouble() * Math.PI * 2;
				Vec3 at = BespokeUtil.groundBelow(level, center.add(Math.cos(a) * 1.2, 0, Math.sin(a) * 1.2), 3, 8);
				int pick = rng.nextInt(4);
				Mob mob = switch (pick) {
					case 0 -> BespokeUtil.summonMob(level, EntityTypes.ZOMBIE, at, boss.helpers);
					case 1 -> BespokeUtil.summonMob(level, EntityTypes.ZOMBIE_VILLAGER, at, boss.helpers);
					case 2 -> BespokeUtil.summonMob(level, EntityTypes.HUSK, at, boss.helpers);
					default -> BespokeUtil.summonMob(level, EntityTypes.SKELETON, at, boss.helpers);
				};
				if (mob == null) continue;
				if (pick == 3) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
				else if (pick == 0) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
				else if (pick == 2) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_AXE));
				mob.addTag("just_another_bosses.rift_mob");
				LivingEntity target = BespokeUtil.nearestTarget(cx, 40);
				if (target != null) mob.setTarget(target);
				mobs.add(mob.getUUID());
				alive++;
			}
		}

		@Override
		public boolean tick(BossContext cx, WitherBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			tick++;
			// Blade of the rift: vertical portal-like column.
			Vec3 c = center;
			for (int i = 0; i < 8; i++) {
				double y = c.y + 0.2 + i * 0.55;
				BespokeUtil.particles(level, ParticleTypes.PORTAL, c.x + (rng.nextDouble() - 0.5) * 1.6, y, c.z + (rng.nextDouble() - 0.5) * 0.5, 2, 0.2, 0.2, 0.2, 0.05);
			}
			if (tick % 10 == 0) {
				for (UUID id : anchors) {
					Entity en = findEntity(level, id, center);
					if (en != null) BespokeUtil.ring(level, en.position().add(0, -1.2, 0), 0.9, 10, 0x3FE0FF, false);
				}
			}
			// Sated: full health closes the rift.
			if (e.getHealth() >= e.getMaxHealth() - 0.5f) {
				outcome = 2;
				return close(cx, boss, false);
			}
			// Anchor hits: only the next anchor in order is vulnerable.
			while (orderIndex < anchors.size()) {
				UUID id = anchors.get(orderIndex);
				Entity en = findEntity(level, id, center);
				if (en != null && en.isAlive()) {
					en.setPermanentlyInvulnerable(false);
					for (int i = orderIndex + 1; i < anchors.size(); i++) {
						Entity other = findEntity(level, anchors.get(i), center);
						if (other != null) other.setPermanentlyInvulnerable(true);
					}
					break;
				}
				// Bound!
				orderIndex++;
				if (en != null) en.discard();
				BespokeUtil.sound(level, c.x, c.y + 1, c.z, SoundEvents.END_PORTAL_FRAME_FILL, 3f, 1.0f);
				BespokeUtil.ring(level, c, 5.5, 32, 0x3FE0FF, false);
				if (orderIndex >= anchors.size()) {
					outcome = 1;
					return close(cx, boss, true);
				}
			}
			// Waves.
			boolean anyAlive = false;
			for (UUID id : new ArrayList<>(mobs)) {
				Entity en = findEntity(level, id, center);
				if (en instanceof LivingEntity le && le.isAlive()) {
					anyAlive = true;
					if (le instanceof Mob m && (m.getTarget() == null || !m.getTarget().isAlive())) {
						LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
						if (t != null) m.setTarget(t);
					}
				} else {
					// Eaten / died: the Wither heals for its feast.
					mobs.remove(id);
					if (en != null) en.discard();
					e.setHealth(Math.min(e.getMaxHealth(), e.getHealth() + e.getMaxHealth() * 0.08f));
					BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 10, 0.6, 0.6, 0.6, 0.06);
				}
			}
			if (!anyAlive) waveIn = Math.min(waveIn, 60);
			// The Wither hunts what comes out of the rift.
			LivingEntity prey = null;
			for (UUID id : mobs) {
				Entity en = findEntity(level, id, center);
				if (en instanceof LivingEntity le && le.isAlive()) {
					if (prey == null || le.distanceToSqr(e) < prey.distanceToSqr(e)) prey = le;
				}
			}
			if (prey != null && e instanceof Mob wm) wm.setTarget(prey);
			if (--waveIn <= 0) {
				waveIn = waveTicks;
				spawnWave(cx, boss, cfg.i("soul_rift", "mobs_per_wave", 1));
			}
			return false;
		}

		private boolean close(BossContext cx, WitherBoss boss, boolean sealed) {
			ServerLevel level = cx.level();
			for (UUID id : anchors) {
				Entity en = findEntity(level, id, center);
				if (en != null) en.discard();
			}
			for (UUID id : mobs) {
				Entity en = findEntity(level, id, center);
				if (en != null) en.discard();
			}
			anchors.clear();
			mobs.clear();
			BespokeUtil.sound(level, center.x, center.y, center.z, SoundEvents.WITHER_DEATH, 3f, 0.8f);
			BespokeUtil.particles(level, ParticleTypes.EXPLOSION, center.x, center.y + 1, center.z, 2, 0.5, 0.5, 0.5, 0);
			if (sealed && cx.entity() instanceof Mob wm) wm.setTarget(null);
			return true;
		}

		@Override
		public void cleanUp(BossContext cx, WitherBoss boss) {
			ServerLevel level = cx.level();
			for (UUID id : anchors) {
				Entity en = findEntity(level, id, center == null ? cx.position() : center);
				if (en != null) en.discard();
			}
			for (UUID id : mobs) {
				Entity en = findEntity(level, id, center == null ? cx.position() : center);
				if (en != null) en.discard();
			}
			anchors.clear();
			mobs.clear();
		}
	}

	private static void line(ServerLevel level, Vec3 a, Vec3 b, net.minecraft.core.particles.ParticleOptions p) {
		Vec3 d = b.subtract(a);
		int n = Math.max(4, (int) (d.length() * 1.4));
		for (int i = 0; i <= n; i++) {
			Vec3 q = a.add(d.scale(i / (double) n));
			level.sendParticles(p, q.x, q.y, q.z, 1, 0, 0, 0, 0);
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && risingTick < 0;
	}
}
