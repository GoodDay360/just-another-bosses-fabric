package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Note;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Playing;
import com.goodday360.justanotherbosses.core.Advancements;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.HealthTracker;
import com.goodday360.justanotherbosses.core.Kills;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import com.goodday360.justanotherbosses.core.WornArmor;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Wither: Devourer of Souls: exact port of {@code rust/src/bosses/wither/**}. */
public final class WitherBoss implements BossBrain {
	private static final String NAME = "wither";
	private static final double REACH = 40.0;
	private static final String OWN_NAME = "Wither";
	private static final String TAG_TETHER_DONE = "just_another_bosses.soul_tether_done";
	private static final String TAG_RIFT_DONE = "just_another_bosses.soul_rift_done";
	private static final String RIFT_LINE = "No... NO! I will not fall, not to you! Come forth... feed me... FEED ME!";
	private static final int FIRST_COOLDOWN = 200;
	private static final int BREAK_OFF = 20;
	private static final double RECOVERY_SPREAD = 0.4;
	private static final double REPEAT_WEIGHT = 0.4;
	private static final int RISE = 60;
	private static final int REFILL = 40;
	private static final int SHOCKWAVE_AT = 44;
	private static final float SHOCKWAVE_RADIUS = 7.0f;
	private static final float SHOCKWAVE_KNOCKBACK = 1.6f;

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "", "none", 25.0, null,
			"So... you can break what you built...", "", "", "dark_purple", 1.0,
			"Soul and skull, bound by your own hand. Now see what you have woken."),
		new Phases.PhaseSpec("phase_2", "Wither: Devourer of Souls", "none", 75.0, 19.0,
			"The souls... are free... at last...", "", "", "red", 1.5,
			"Not Yet...|Every soul you ever walked upon cried out for me. I answered."));

	private static final Note[] BARRAGE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.7", 0.7f, 5.0f),
		BespokeFx.hit(0, "block.end_portal.spawn", 0.6f, 2.5f),
		BespokeFx.hit(14, "entity.lightning_bolt.thunder", 0.5f, 3.0f));
	private static final Note[] BLADE_CUE = BespokeFx.score(
		BespokeFx.hit(0, "block.trial_spawner.ominous_activate", 0.7f, 3.0f),
		BespokeFx.hit(4, "block.anvil.use", 0.5f, 2.5f),
		BespokeFx.hit(8, "entity.warden.sonic_charge", 1.3f, 2.5f));
	private static final Note[] WHIRL_CUE = BespokeFx.score(
		BespokeFx.hit(0, "item.goat_horn.sound.1", 0.9f, 5.0f),
		BespokeFx.hit(4, "entity.breeze.charge", 0.5f, 3.0f),
		BespokeFx.hit(10, "item.trident.riptide_3", 0.6f, 3.0f));
	private static final Note[] REND_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.ravager.roar", 0.6f, 4.0f),
		BespokeFx.hit(0, "entity.warden.heartbeat", 0.7f, 4.0f),
		BespokeFx.hit(8, "entity.warden.sonic_charge", 0.8f, 3.0f));
	private static final Note[] TETHER_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_summon", 0.5f, 4.0f),
		BespokeFx.hit(0, "block.conduit.activate", 0.5f, 3.0f),
		BespokeFx.hit(16, "block.bell.resonate", 0.5f, 3.0f),
		BespokeFx.hit(24, "block.respawn_anchor.deplete", 0.5f, 3.0f));
	private static final Note[] RIFT_CUE = BespokeFx.score(
		BespokeFx.hit(0, "entity.wither.hurt", 0.5f, 4.0f),
		BespokeFx.hit(0, "entity.elder_guardian.curse", 0.5f, 4.0f),
		BespokeFx.hit(6, "block.portal.trigger", 0.5f, 4.0f),
		BespokeFx.hit(20, "block.end_portal.spawn", 0.5f, 3.0f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_ATTACKING = 1;
	private static final int STATE_RECOVERING = 2;
	private static final int STATE_RISING = 3;
	private static final int STATE_DEAD = 4;

	private static final int MOVE_BARRAGE = 0;
	private static final int MOVE_BLADE = 1;
	private static final int MOVE_WHIRL = 2;
	private static final int MOVE_REND = 3;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final Phases.Bar bar = new Phases.Bar();
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private final WornArmor worn = new WornArmor();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int state = STATE_IDLE;
	private int cooldown = FIRST_COOLDOWN;
	private int recoverLeft;
	private int risingTick;
	private Move attack;
	private RiftMove rift;
	private boolean tetherDone;
	private boolean riftDone;
	private int sizeIn;
	private int cacheIn;
	private Phases.Phase cachedPhase;
	private int cachedPhaseIndex = -1;
	private float tetherAt;
	private float riftAt;
	private Integer lastMove;
	private Integer lastFocus;
	private Playing cue;
	private int barrageIn;
	private boolean paused = true;
	private boolean healthShield;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default boolean shields() {
			return false;
		}

		default void cleanUp(BossContext cx) {
		}
	}

	private record SpendResult(Refund refund, Vec3 chest) {
	}

	private static final class Refund {
		float amount;
		final Set<Integer> paid = new HashSet<>();

		void pay(BossContext cx, int victim) {
			if (amount <= 0.0f || paid.contains(victim)) return;
			paid.add(victim);
			cx.entity().heal(amount);
		}
	}

	public WitherBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId());
	}

	// ---- config helpers ----

	private static double ranged(BespokeConfig cfg, String section, String key, double def, double lo, double hi) {
		double v = cfg.d(section, key, def);
		if (!Double.isFinite(v)) return def;
		return Math.max(lo, Math.min(hi, v));
	}

	private static int count(BespokeConfig cfg, String section, String key, int def, int lo, int hi) {
		double v = cfg.d(section, key, def);
		if (!Double.isFinite(v)) return def;
		int n = (int) Math.max(0.0, Math.floor(v + 0.5));
		return Math.max(lo, Math.min(hi, n));
	}

	private static int ticksValue(BespokeConfig cfg, String section, String key, double defSec) {
		return (int) Math.round(ranged(cfg, section, key, defSec, 0.0, 600.0) * 20.0);
	}

	// ---- phase / health ----

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cachedPhaseIndex == phase && cacheIn > 0) return cachedPhase;
		List<Phases.Phase> all = Phases.loadAll(PHASE_SPECS, NAME);
		cachedPhase = all.get(Math.min(phase, all.size() - 1));
		cachedPhaseIndex = phase;
		cacheIn = 20;
		tetherAt = (float) ranged(cfg, "soul_tether", "at_health", 0.6, 0.0, 1.0);
		riftAt = (float) ranged(cfg, "soul_rift", "at_health", 0.25, 0.0, 1.0);
		return cachedPhase;
	}

	private double phaseShare() {
		return cachedPhase == null ? (phase == 0 ? 0.25 : 0.75) : cachedPhase.healthShare;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, fighterEntities(cx, REACH).size());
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

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		LivingEntity e = cx.entity();
		tetherDone = e.entityTags().contains(TAG_TETHER_DONE);
		riftDone = e.entityTags().contains(TAG_RIFT_DONE);
		Integer saved = Phases.savedPhase(e);
		if (saved != null) {
			phase = Math.min(PHASE_SPECS.size() - 1, saved);
		} else {
			phase = 0;
			Phases.Phase def = currentPhase();
			BossUtil.say(cx.level(), e.position(), def.speaker(OWN_NAME), def.riseLine, def.textColor, REACH);
			Phases.markPhase(e, 0);
		}
		boolean risingNow = Phases.takeRising(e);
		cachedPhase = null;
		cachedPhaseIndex = -1;
		cacheIn = 0;
		Phases.Phase def = currentPhase();
		double oldMax = Math.max(1.0, e.getMaxHealth());
		float oldHealth = e.getHealth();
		double max = phaseMax(cx);
		BespokeUtil.setMaxHealth(e, max);
		if (risingNow) {
			e.setHealth(1.0f);
			state = STATE_RISING;
			risingTick = 0;
		} else {
			if (saved == null) {
				e.setHealth((float) max);
				state = STATE_IDLE;
				cooldown = FIRST_COOLDOWN;
			} else {
				float frac = (float) Math.max(0.0, Math.min(1.0, oldHealth / oldMax));
				e.setHealth((float) Math.max(1.0, max * frac));
				state = STATE_IDLE;
				cooldown = phase > 0 ? FIRST_COOLDOWN / 2 : FIRST_COOLDOWN;
			}
		}
		if (phase > 0) Phases.applyName(e, def);
		mob.setPersistenceRequired();
		sizeIn = 0;
		cue = null;
		attack = null;
		rift = null;
		lastMove = null;
		lastFocus = null;
		barrageIn = 0;
		paused = true;
		healthShield = false;
		HealthTracker.update(e.getId(), 1.0f);
	}

	// ---- targeting (exact common/boss Ctx) ----

	private static boolean isAlly(LivingEntity boss, LivingEntity other) {
		if (other == null || other == boss) return true;
		if (Fx.isHelper(other) || other.entityTags().contains(BespokeUtil.HELPER_TAG)
				|| other.entityTags().contains(Fx.FX_TAG)) return true;
		return other.getType() == boss.getType();
	}

	private static boolean isAliveLiving(LivingEntity e) {
		return e != null && e.isAlive() && !e.isRemoved() && e.getHealth() > 0.0f;
	}

	private static boolean hits(BossContext cx, LivingEntity e) {
		if (e == null || isAlly(cx.entity(), e)) return false;
		if (!isAliveLiving(e)) return false;
		if (e instanceof Player) return true;
		return cx.target() == e;
	}

	private static List<LivingEntity> fighterEntities(BossContext cx, double reach) {
		List<LivingEntity> out = new ArrayList<>();
		Vec3 from = cx.position();
		if (from == null) return out;
		double r2 = reach * reach;
		for (ServerPlayer p : cx.level().players()) {
			if (p.isCreative() || p.isSpectator() || !isAliveLiving(p)) continue;
			if (p.position().distanceToSqr(from) <= r2) out.add(p);
		}
		return out;
	}

	private static Vec3 targetPosition(BossContext cx, double reach) {
		LivingEntity t = cx.target();
		if (t == null || isAlly(cx.entity(), t) || !isAliveLiving(t)) return null;
		Vec3 from = cx.position();
		if (from == null) return null;
		Vec3 at = t.position();
		return at.distanceTo(from) <= reach ? at : null;
	}

	private static LivingEntity findLiving(BossContext cx, int id) {
		for (ServerPlayer p : cx.level().players()) if (p.getId() == id) return p;
		Entity e = cx.level().getEntity(id);
		return e instanceof LivingEntity le ? le : null;
	}

	private Vec3 aimAt(BossContext cx, Integer focus, double reach) {
		Vec3 from = cx.position();
		if (from == null) return null;
		if (focus != null) {
			LivingEntity f = findLiving(cx, focus);
			if (f != null && isAliveLiving(f) && f.position().distanceTo(from) <= reach) return f.position();
		}
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (LivingEntity p : fighterEntities(cx, reach)) {
			double d = p.position().distanceTo(from);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		if (best != null) return best.position();
		return targetPosition(cx, reach);
	}

	private LivingEntity pickTarget(BossContext cx, double reach, Integer last) {
		Vec3 from = cx.position();
		if (from == null) return null;
		List<LivingEntity> options = fighterEntities(cx, reach);
		LivingEntity t = cx.target();
		if (t != null && !options.contains(t) && hits(cx, t) && t.position().distanceTo(from) <= reach) {
			options.add(t);
		}
		if (options.isEmpty()) return null;
		double[] weights = new double[options.size()];
		double total = 0.0;
		for (int i = 0; i < options.size(); i++) {
			LivingEntity e = options.get(i);
			double d = e.position().distanceTo(from);
			double near = 1.0 / (1.0 + d / 12.0);
			if (last != null && e.getId() == last && options.size() > 1) near *= 0.35;
			weights[i] = near;
			total += near;
		}
		if (total <= 0.0) return null;
		double pick = rng.unit() * total;
		int index = options.size() - 1;
		for (int i = 0; i < options.size(); i++) {
			pick -= weights[i];
			if (pick < 0.0) {
				index = i;
				break;
			}
		}
		LivingEntity chosen = options.get(index);
		if (cx.entity() instanceof Mob mob) mob.setTarget(chosen);
		return chosen;
	}

	// ---- damage / guard helpers ----

	private static boolean hurtPhysical(BossContext cx, LivingEntity target, float damage, net.minecraft.world.entity.Entity direct) {
		LivingEntity boss = cx.entity();
		DamageSource src = BossUtil.damageSource(cx.level(), "minecraft:mob_attack", boss,
			direct != null ? direct : boss);
		return target.hurtServer(cx.level(), src, damage);
	}

	private static boolean hurtSoul(BossContext cx, LivingEntity target, float damage) {
		return BossUtil.soul(cx.level(), target, damage, cx.entity());
	}

	private static EquipmentSlot guardSlot(LivingEntity entity, Vec3 from) {
		if (entity == null || !entity.isBlocking()) return null;
		InteractionHand hand = entity.getUsedItemHand();
		EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
		Vec3 eye = entity.getEyePosition();
		Vec3 look = entity.getViewVector(1.0f);
		double tx = from.x - eye.x;
		double tz = from.z - eye.z;
		double len = Math.sqrt(tx * tx + tz * tz);
		if (len < 0.5 || look.x * tx + look.z * tz > 0.0 || look.y > 0.5) return slot;
		return null;
	}

	private static void blockHit(LivingEntity entity, EquipmentSlot slot, float damage) {
		if (damage >= 3.0f) {
			int wear = 1 + (int) Math.floor(damage);
			if (wear > 0) entity.getUseItem().hurtAndBreak(wear, entity, slot);
		}
	}

	private static void push(LivingEntity entity, double x, double y, double z) {
		if (entity != null) entity.push(x, y, z);
	}

	private static boolean land(BossContext cx, LivingEntity entity, Vec3 from, float damage, boolean soul,
			double pushAmount, double lift) {
		if (entity == null || !entity.isAlive()) return false;
		Vec3 at = entity.position();
		EquipmentSlot guard = soul ? null : guardSlot(entity, from);
		boolean took;
		if (guard != null) {
			blockHit(entity, guard, damage);
			BossUtil.sound(cx.level(), "minecraft:item.shield.block", at, 1.0f, 0.8f);
			took = false;
		} else {
			took = soul ? hurtSoul(cx, entity, damage) : hurtPhysical(cx, entity, damage, cx.entity());
		}
		double[] dir = BespokeFx.flatDir(from, at);
		double scale = took ? 1.0 : 0.35;
		if (pushAmount > 0.0 || lift > 0.0) {
			push(entity, dir[0] * pushAmount * scale, lift * scale, dir[1] * pushAmount * scale);
		}
		return took;
	}

	// ---- soul spend / refunds ----

	private static Vec3 chest(BossContext cx) {
		LivingEntity e = cx.entity();
		return e.position().add(0.0, e.getBbHeight() * 0.7, 0.0);
	}

	private static SpendResult spend(BossContext cx, double percent) {
		float cost = (float) (percent / 100.0);
		LivingEntity boss = cx.entity();
		float health = boss.getHealth();
		float max = boss.getMaxHealth();
		if (cost <= 0.0f || health <= 1.0f) return null;
		float left = Math.max(1.0f, health - max * cost);
		boss.setHealth(left);
		Refund refund = new Refund();
		refund.amount = health - left;
		Vec3 at = chest(cx);
		ServerLevel level = cx.level();
		BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(0.6, 0.6, 0.6).speed(0.06).count(25), at);
		BespokeFx.puff(level, BespokeFx.look("minecraft:sculk_soul").spread(0.5, 0.5, 0.5).speed(0.04).count(15), at);
		BossUtil.sound(level, "minecraft:particle.soul_escape", at, 3.0f, 0.5f);
		BossUtil.sound(level, "minecraft:entity.wither.hurt", at, 2.0f, 0.6f);
		return new SpendResult(refund, at);
	}

	// ---- boss tick ----

	private void setPaused(Mob mob, boolean p) {
		if (paused == p) return;
		if (mob != null) mob.setNoAi(p);
		paused = p;
	}

	private void drink(BossContext cx, int killed) {
		float share = (float) (ranged(cfg, "boss", "kill_heal_percent", 25.0, 0.0, 100.0) / 100.0);
		if (share <= 0.0f) return;
		LivingEntity e = cx.entity();
		float health = e.getHealth();
		float max = e.getMaxHealth();
		float gain = Math.min(max * share * killed, Math.max(0.0f, max - health));
		if (gain > 0.0f) e.heal(gain);
	}

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		if (dead) return;
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		if (dead) return;
		if (e.getHealth() <= 0.0f) {
			die(cx, false, false);
			return;
		}
		int killed = Kills.take(e.getId());
		if (killed > 0) drink(cx, killed);
		boolean rising = state == STATE_RISING;
		Phases.guard(e.getId(), phase + 1 < PHASE_SPECS.size() && !rising);
		Phases.Phase ph = currentPhase();

		barrageIn--;

		if (state == STATE_ATTACKING) {
			if (healedPast(cx)) {
				if (attack != null) {
					attack.cleanUp(cx);
					attack = null;
				}
				Vec3 eyes = cx.eyePosition();
				if (eyes != null) {
					BossUtil.sound(cx.level(), "minecraft:entity.wither.ambient", eyes, 2.0f, 1.2f);
				}
				state = STATE_RECOVERING;
				recoverLeft = BREAK_OFF;
			} else {
				setPaused(mob, true);
				Move current = attack;
				boolean done = current != null && current.tick(cx, rng);
				if (done) {
					attack = null;
					boolean rested = lastMove != null && lastMove == MOVE_REND && !current.shields();
					if (!rested) exhausted(cx, true);
					int left;
					if (current.shields()) {
						tetherDone = true;
						e.addTag(TAG_TETHER_DONE);
						left = ticksValue(cfg, "boss", "shield_break_recovery_seconds", 3.0);
					} else {
						boolean barrage = lastMove != null && lastMove == MOVE_BARRAGE;
						double spread = barrage
							? rng.range(1.0 - RECOVERY_SPREAD, 1.0 + RECOVERY_SPREAD)
							: rng.range(1.0 - RECOVERY_SPREAD, 1.0);
						double base = barrage
							? ranged(cfg, "soul_meteor_barrage", "recovery_seconds", 1.2, 0.0, 60.0) * 20.0
							: ticksValue(cfg, "boss", "recovery_seconds", 3.0);
						left = (int) Math.round(base * spread);
					}
					if (lastMove != null && lastMove == MOVE_BARRAGE) {
						double interval = ranged(cfg, "soul_meteor_barrage", "min_interval_seconds", 14.0, 0.0, 600.0);
						barrageIn = (int) (interval * 20.0 * rng.range(0.75, 1.25));
					}
					if (rested) {
						state = STATE_IDLE;
						cooldown = cadenceNext(cx);
					} else {
						state = STATE_RECOVERING;
						recoverLeft = left;
					}
					current.cleanUp(cx);
				}
			}
		} else if (state == STATE_RECOVERING) {
			setPaused(mob, true);
			exhausted(cx, false);
			if (recoverLeft <= 0) {
				state = STATE_IDLE;
				cooldown = cadenceNext(cx);
			} else {
				recoverLeft--;
			}
		} else if (state == STATE_RISING) {
			setPaused(mob, true);
			riseTick(cx, risingTick, ph);
			if (risingTick + 1 >= RISE) {
				state = STATE_IDLE;
				cooldown = FIRST_COOLDOWN / 2;
				e.setPermanentlyInvulnerable(false);
			} else {
				risingTick++;
			}
		} else if (state == STATE_IDLE) {
			setPaused(mob, false);
			if (rift != null) {
				// The rift is open: no attacks, it hunts what comes out instead.
			} else if (tetherDue(cx)) {
				lastMove = null;
				cue = new Playing(TETHER_CUE);
				attack = new TetherMove(cx, rng);
				state = STATE_ATTACKING;
			} else if (riftDue(cx)) {
				int players = fighterEntities(cx, REACH).size();
				RiftMove created = startRift(cx, players);
				if (created != null) {
					spend(cx, ranged(cfg, "soul_rift", "health_cost_percent", 5.0, 0.0, 50.0));
					Phases.Phase sayPhase = currentPhase();
					BossUtil.say(cx.level(), e.position(), sayPhase.speaker(OWN_NAME), RIFT_LINE,
						sayPhase.textColor, REACH);
					cue = new Playing(RIFT_CUE);
					lastMove = null;
					rift = created;
				}
			} else if (cooldown > 0) {
				cooldown--;
			} else {
				Move chosen = chooseAttack(cx);
				if (chosen != null) {
					attack = chosen;
					state = STATE_ATTACKING;
				} else {
					cooldown = 20;
				}
			}
		}

		if (rift != null) {
			RiftMove r = rift;
			int outcome = r.tick(cx, rng);
			if (outcome == RiftMove.OPEN) {
				rift = r;
			} else {
				rift = null;
				riftDone = true;
				e.addTag(TAG_RIFT_DONE);
				if (e instanceof Mob wm) wm.setTarget(null);
				LivingEntity chosen = pickTarget(cx, REACH, null);
				if (chosen != null) lastFocus = chosen.getId();
				if (outcome == RiftMove.SEALED) {
					exhausted(cx, true);
					state = STATE_RECOVERING;
					recoverLeft = (int) (ranged(cfg, "soul_rift", "stun_seconds", 4.0, 0.0, 60.0) * 20.0);
				}
			}
		}

		bar.tick(cx, ph);

		if (cue != null) {
			Playing c = cue;
			cue = null;
			Vec3 eyes = cx.eyePosition();
			if (eyes != null && c.tick(cx.level(), eyes)) cue = c;
		}

		if (sizeIn % 5 == 0 && state != STATE_RISING && state != STATE_DEAD) {
			worn.tick(cx, new WornArmor.Settings(
				ranged(cfg, "boss", "armor_below_health", 0.5, 0.0, 1.0),
				ranged(cfg, "boss", "armor", 12.0, 0.0, 30.0),
				ranged(cfg, "boss", "armor_toughness", 6.0, 0.0, 20.0)));
		}
		sizeIn--;
		if (sizeIn <= 0) {
			sizeIn = 20;
			Phases.applySize(e, currentPhase());
			if (state != STATE_RISING && state != STATE_DEAD) refreshHealth(cx, false);
		}
		syncHealthShield(cx);
	}

	private void syncHealthShield(BossContext cx) {
		boolean want = state == STATE_RISING
			|| (state == STATE_ATTACKING && attack != null && attack.shields())
			|| rift != null;
		if (want == healthShield) return;
		healthShield = want;
		if (want) HealthTracker.setInvulnerable(cx.entity().getId());
		else HealthTracker.update(cx.entity().getId(), 1.0f);
	}

	private boolean tetherDue(BossContext cx) {
		return phase == 1 && !tetherDone && tetherAt > 0.0f && cx.healthFraction() <= tetherAt;
	}

	private boolean riftDue(BossContext cx) {
		return phase == 1 && !riftDone && rift == null && riftAt > 0.0f && cx.healthFraction() <= riftAt;
	}

	private boolean healedPast(BossContext cx) {
		if (lastMove == null) return false;
		double below = switch (lastMove) {
			case MOVE_BLADE -> ranged(cfg, "soul_blade", "below_health", 0.5, 0.0, 1.0);
			case MOVE_WHIRL -> ranged(cfg, "soul_whirl", "below_health", 0.5, 0.0, 1.0);
			case MOVE_REND -> ranged(cfg, "soul_rend", "below_health", 0.5, 0.0, 1.0);
			default -> -1.0;
		};
		if (below < 0.0) return false;
		return cx.healthFraction() > below;
	}

	private int cadenceNext(BossContext cx) {
		double rate = phase == 1
			? 1.0 + ranged(cfg, "boss", "phase_2_attack_rate", 2.5, 0.0, 1000.0) / 100.0
			: 1.0;
		return cadence.next(rng, cfg, rate);
	}

	private Move chooseAttack(BossContext cx) {
		float health = cx.healthFraction();
		double rendBelow = ranged(cfg, "soul_rend", "below_health", 0.5, 0.0, 1.0);
		double bladeBelow = ranged(cfg, "soul_blade", "below_health", 0.5, 0.0, 1.0);
		double whirlBelow = ranged(cfg, "soul_whirl", "below_health", 0.5, 0.0, 1.0);
		double barrageWeight = ranged(cfg, "soul_meteor_barrage", "weight", 1.0, 0.0, 100.0);
		List<Integer> options = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		if (barrageIn <= 0) {
			options.add(MOVE_BARRAGE);
			weights.add(barrageWeight);
		}
		if (phase == 1 && bladeBelow > 0.0 && health <= bladeBelow) {
			options.add(MOVE_BLADE);
			weights.add(ranged(cfg, "soul_blade", "weight", 1.0, 0.0, 100.0));
		}
		if (phase == 1 && whirlBelow > 0.0 && health <= whirlBelow) {
			options.add(MOVE_WHIRL);
			weights.add(ranged(cfg, "soul_whirl", "weight", 1.0, 0.0, 100.0));
		}
		if (phase == 1 && rendBelow > 0.0 && health <= rendBelow) {
			options.add(MOVE_REND);
			weights.add(ranged(cfg, "soul_rend", "weight", 1.2, 0.0, 100.0));
		}
		for (int i = 0; i < options.size(); i++) {
			if (lastMove != null && options.get(i).equals(lastMove)) weights.set(i, weights.get(i) * REPEAT_WEIGHT);
		}
		Integer focusId = null;
		LivingEntity focus = pickTarget(cx, REACH, lastFocus);
		if (focus != null) {
			focusId = focus.getId();
			lastFocus = focusId;
		}
		while (!options.isEmpty()) {
			double total = 0.0;
			for (double w : weights) total += w;
			double pick = rng.unit() * total;
			int index = options.size() - 1;
			for (int i = 0; i < options.size(); i++) {
				pick -= weights.get(i);
				if (pick < 0.0) {
					index = i;
					break;
				}
			}
			int choice = options.remove(index);
			weights.remove(index);
			Move attackToStart = null;
			if (choice == MOVE_REND) attackToStart = startRend(cx, focusId);
			else if (choice == MOVE_BLADE) attackToStart = startBlade(cx, focusId);
			else if (choice == MOVE_WHIRL) attackToStart = startWhirl(cx, focusId);
			else attackToStart = startBarrage(cx);
			if (attackToStart != null) {
				lastMove = choice;
				cue = new Playing(switch (choice) {
					case MOVE_BARRAGE -> BARRAGE_CUE;
					case MOVE_BLADE -> BLADE_CUE;
					case MOVE_WHIRL -> WHIRL_CUE;
					default -> REND_CUE;
				});
				return attackToStart;
			}
		}
		return null;
	}

	private void exhausted(BossContext cx, boolean start) {
		Vec3 eyes = cx.eyePosition();
		if (eyes == null) return;
		if (start) {
			BossUtil.sound(cx.level(), "minecraft:entity.wither.ambient", eyes, 3.0f, 0.35f);
			BossUtil.sound(cx.level(), "minecraft:block.fire.extinguish", eyes, 2.0f, 0.6f);
		}
		BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:large_smoke").spread(0.6, 0.3, 0.6).speed(0.01).count(2), eyes);
		BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:smoke").spread(0.8, 0.2, 0.8).speed(0.02).count(3),
			BespokeFx.up(eyes, 0.4));
	}

	private void riseTick(BossContext cx, int tick, Phases.Phase phaseDef) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		Vec3 at = cx.eyePosition();
		if (at == null) return;
		if (tick == 0) {
			BossUtil.sound(level, "minecraft:entity.wither.spawn", at, 5.0f, 0.8f);
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(1.5, 1.5, 1.5).speed(0.1).count(60), at);
			BespokeFx.puff(level, BespokeFx.look("minecraft:large_smoke").spread(1.0, 1.0, 1.0).speed(0.05).count(30), at);
			Phases.applyName(e, phaseDef);
		}
		if (tick <= REFILL) {
			float max = Math.max(1.0f, e.getMaxHealth());
			float health = max * Math.max(1.0f / max, tick / (float) REFILL);
			e.setHealth(health);
		}
		if (tick < SHOCKWAVE_AT) {
			double r = 6.0 * (1.0 - tick / (double) SHOCKWAVE_AT) + 0.5;
			List<Vec3> ring = BespokeFx.ring(at, r, 14, tick * 0.3);
			BespokeFx.draw(level, BespokeFx.look("minecraft:soul"), ring);
			BespokeFx.puff(level, BespokeFx.look("minecraft:sculk_soul").spread(0.5, 0.5, 0.5).speed(0.01).count(2), at);
		} else if (tick == SHOCKWAVE_AT) {
			BespokeRise.pushExplosion(level, e, at, SHOCKWAVE_RADIUS, SHOCKWAVE_KNOCKBACK);
			BossUtil.sound(level, "minecraft:entity.warden.sonic_boom", at, 4.0f, 0.7f);
		} else {
			double r = 1.5 + (tick - SHOCKWAVE_AT) * 1.2;
			List<Vec3> ring = BespokeFx.ring(BespokeFx.up(at, -1.0), r, 32, 0.0);
			BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), ring);
		}
	}

	// ---- death / cleanup ----

	private void die(BossContext cx, boolean rises, boolean fair) {
		if (dead) return;
		dead = true;
		healthShield = false;
		HealthTracker.update(cx.entity().getId(), 1.0f);
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (rift != null) {
			rift.cleanUp(cx);
			rift = null;
		}
		LivingEntity e = cx.entity();
		Phases.Phase phaseDef = currentPhase();
		bar.remove();
		BossUtil.say(cx.level(), e.position(), phaseDef.speaker(OWN_NAME), phaseDef.deathLine,
			phaseDef.textColor, REACH);
		int next = phase + 1;
		if (!rises || next >= PHASE_SPECS.size()) {
			BespokeDeathFx.startDeathLook(cx.level(), e.position(), "minecraft:nether_star", 0xcc99ff,
				"minecraft:soul", "minecraft:explosion", "minecraft:entity.wither.death", 24);
		}
		if (!fair) Advancements.forget("wither");
		if (rises && next < PHASE_SPECS.size()) {
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:wither",
				e.position(), next, nextDef.delay);
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker(OWN_NAME);
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.WitherRebirth();
			Phases.schedule(rise);
		}
		state = STATE_DEAD;
	}

	@Override
	public void onDeath(BossContext cx, DamageSource source) {
		if (dead) return;
		String type = source == null ? "" : BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		LivingEntity e = cx.entity();
		boolean rises = !hard && Phases.takeDied(e.getId());
		int next = phase + 1;
		boolean fair;
		if (next >= PHASE_SPECS.size()) {
			// The engine grants the final advancement when it takes FAIR after this hook.
			fair = !hard && HealthTracker.isBoss(e.getId());
		} else {
			fair = !hard && HealthTracker.isBoss(e.getId());
			if (fair) Phases.takeFair(e.getId());
		}
		die(cx, rises, fair);
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return phase >= PHASE_SPECS.size() - 1;
	}

	@Override
	public boolean shields(BossContext cx) {
		return false;
	}

	@Override
	public void cleanUp(BossContext cx) {
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (rift != null) {
			rift.cleanUp(cx);
			rift = null;
		}
		LivingEntity e = cx.entity();
		if (e != null) {
			healthShield = false;
			HealthTracker.update(e.getId(), 1.0f);
			bar.remove();
			Phases.guard(e.getId(), false);
			Phases.clearSize(e);
			worn.clear(e);
			Kills.forget(e.getId());
			e.setPermanentlyInvulnerable(false);
			if (e instanceof Mob mob) setPaused(mob, false);
		}
		cue = null;
		loaded = false;
	}

	// =====================================================================
	// Attacks
	// =====================================================================

	// ---- Soul Meteor Barrage ----

	private static final int BARRAGE_CHARGE = 40;
	private static final int BARRAGE_STAGGER = 7;
	private static final int BARRAGE_JITTER = 2;
	private static final int BARRAGE_FALL = 16;
	private static final int BARRAGE_FALL_DELAYED = 7;
	private static final int BARRAGE_HANG = 18;
	private static final double BARRAGE_DROP_HEIGHT = 18.0;
	private static final double BARRAGE_RADIUS = 2.5;
	private static final double BARRAGE_SPREAD_MIN = 4.5;
	private static final double BARRAGE_SPREAD_MAX = 12.0;
	private static final float BARRAGE_KNOCKBACK = 0.6f;
	private static final float BARRAGE_BLOCK_RADIUS = 1.8f;
	private static final int BARRAGE_METEOR_ITEM_GLOW = 0x3FE0FF;

	private static final class BarrageSettings {
		int spots;
		int perWave;
		double extraPlayerRate;
		int maxSpots;
		float damage;
		float damageEdge;
		int witherTicks;
		double delayedChance;
		boolean breakBlocks;
	}

	private BarrageSettings loadBarrageSettings() {
		BarrageSettings s = new BarrageSettings();
		s.spots = count(cfg, "soul_meteor_barrage", "spots_per_player", 10, 2, 64);
		s.perWave = count(cfg, "soul_meteor_barrage", "meteors_per_wave", 2, 1, 8);
		s.extraPlayerRate = ranged(cfg, "soul_meteor_barrage", "extra_player_rate", 1.0, 0.0, 10.0);
		s.maxSpots = count(cfg, "soul_meteor_barrage", "max_spots", 72, 2, 256);
		s.damage = (float) ranged(cfg, "soul_meteor_barrage", "damage", 9.0, 0.0, 1000.0);
		s.damageEdge = (float) ranged(cfg, "soul_meteor_barrage", "damage_edge", 4.0, 0.0, 1000.0);
		s.witherTicks = (int) (ranged(cfg, "soul_meteor_barrage", "wither_seconds", 4.0, 0.0, 60.0) * 20.0);
		s.delayedChance = ranged(cfg, "soul_meteor_barrage", "delayed_chance", 0.2, 0.0, 1.0);
		s.breakBlocks = cfg.b("soul_meteor_barrage", "break_blocks", true);
		return s;
	}

	private static int barragePerTarget(BarrageSettings s, int targets) {
		double one = s.spots;
		int n = Math.max(1, targets);
		double total = one * (1.0 + s.extraPlayerRate * (n - 1));
		int rounded = (int) Math.min(s.maxSpots, Math.floor(total + 0.5));
		int ceil = (rounded + n - 1) / n;
		return Math.max(2, ceil);
	}

	private static float barrageDamageAt(BarrageSettings s, double distance) {
		double t = Math.max(0.0, Math.min(1.0, distance / BARRAGE_RADIUS));
		return (float) (s.damage + (s.damageEdge - s.damage) * t);
	}

	private static final class BarrageSpot {
		final Vec3 at;
		final int dropAt;
		final boolean delayed;
		int meteorId = -1;
		boolean landed;
		final List<Integer> struck = new ArrayList<>();
		final List<Integer> hurt = new ArrayList<>();

		BarrageSpot(Vec3 at, int dropAt, boolean delayed) {
			this.at = at;
			this.dropAt = dropAt;
			this.delayed = delayed;
		}

		int flight() {
			return delayed ? BARRAGE_HANG + BARRAGE_FALL_DELAYED : BARRAGE_FALL;
		}
	}

	private Move startBarrage(BossContext cx) {
		ServerLevel level = cx.level();
		List<Vec3> targets = new ArrayList<>();
		for (LivingEntity v : victims(cx, REACH)) {
			if (v != null) targets.add(v.position());
		}
		if (targets.isEmpty()) return null;
		BarrageSettings settings = loadBarrageSettings();
		SpendResult spent = spend(cx, ranged(cfg, "soul_meteor_barrage", "health_cost_percent", 0.75, 0.0, 50.0));
		Refund refund = spent == null ? new Refund() : spent.refund();
		if (spent != null) {
			Vec3 chest = spent.chest();
			List<Vec3> column = BespokeFx.line(chest, BespokeFx.up(chest, BARRAGE_DROP_HEIGHT), 24);
			BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), column);
			BespokeFx.draw(level, BespokeFx.look("minecraft:sculk_soul"), column);
		}
		int perTarget = barragePerTarget(settings, targets.size());
		double delayedChance = settings.delayedChance;
		int extra = perTarget - 1;
		int waves = (extra + settings.perWave - 1) / settings.perWave + 1;
		List<BarrageSpot> spots = new ArrayList<>();
		int dropAt = BARRAGE_CHARGE;
		for (int wave = 0; wave < waves; wave++) {
			boolean delayed = rng.unit() < delayedChance;
			boolean last = wave + 1 == waves;
			int inWave = last ? 1 : Math.min(settings.perWave, extra - wave * settings.perWave);
			for (Vec3 target : targets) {
				double start = rng.range(0.0, BespokeFx.TAU);
				for (int k = 0; k < inWave; k++) {
					Vec3 at;
					if (last) {
						at = target;
					} else {
						double slice = BespokeFx.TAU / inWave;
						double angle = start + k * slice + rng.range(-0.3, 0.3) * slice;
						double r = rng.range(BARRAGE_SPREAD_MIN, BARRAGE_SPREAD_MAX);
						at = new Vec3(target.x + r * Math.cos(angle), target.y, target.z + r * Math.sin(angle));
					}
					Vec3 ground = BossUtil.groundBelow(level, at, 4.0, 32.0);
					if (ground != null) at = ground;
					spots.add(new BarrageSpot(at, dropAt, delayed));
				}
			}
			int jitter = (int) Math.round(rng.range(-1.0, 1.0) * BARRAGE_JITTER);
			dropAt += BARRAGE_STAGGER + jitter + (delayed ? BARRAGE_HANG / 2 : 0);
		}
		Vec3 pos = cx.position();
		if (pos != null) {
			BossUtil.sound(level, "minecraft:entity.wither.ambient", pos, 4.0f, 0.5f);
			BossUtil.sound(level, "minecraft:block.respawn_anchor.charge", pos, 4.0f, 0.6f);
		}
		return new BarrageMove(settings, spots, refund);
	}

	private List<LivingEntity> victims(BossContext cx, double reach) {
		List<LivingEntity> out = new ArrayList<>(fighterEntities(cx, reach));
		LivingEntity t = cx.target();
		if (t != null && !out.contains(t) && hits(cx, t)) {
			Vec3 from = cx.position();
			if (from != null && t.position().distanceTo(from) <= reach) out.add(t);
		}
		return out;
	}

	private final class BarrageMove implements Move {
		final BarrageSettings settings;
		final List<BarrageSpot> spots;
		final Refund refund;
		int tick;

		BarrageMove(BarrageSettings settings, List<BarrageSpot> spots, Refund refund) {
			this.settings = settings;
			this.spots = spots;
			this.refund = refund;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			int t = tick;
			Vec3 eyes = cx.eyePosition();
			boolean crowded = spots.size() > 20;
			boolean waitingNow = t % (crowded ? 4 : 2) == 0;
			if (t % 2 == 0) {
				double phase = t * 0.15;
				int n = crowded ? 10 : 16;
				List<Vec3> waiting = new ArrayList<>();
				List<Vec3> armed = new ArrayList<>();
				for (BarrageSpot spot : spots) {
					if (spot.landed) continue;
					if (t >= spot.dropAt) {
						armed.addAll(BespokeFx.ring(BespokeFx.up(spot.at, 0.1), BARRAGE_RADIUS, n, phase));
					} else if (waitingNow) {
						waiting.addAll(BespokeFx.ring(BespokeFx.up(spot.at, 0.1), BARRAGE_RADIUS, n, phase));
					}
				}
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), waiting);
				BespokeFx.draw(level, BespokeFx.look("minecraft:flame"), armed);
			}
			if (t < BARRAGE_CHARGE && eyes != null) {
				BespokeFx.puff(level, BespokeFx.look("minecraft:sculk_soul").spread(1.2, 1.2, 1.2).speed(0.02).count(3), eyes);
				if (t == BARRAGE_CHARGE - 10) {
					BossUtil.sound(level, "minecraft:entity.warden.sonic_charge", eyes, 4.0f, 1.2f);
				}
			}
			for (BarrageSpot spot : spots) {
				int elapsed = t - spot.dropAt;
				if (spot.landed || elapsed < 0) continue;
				if (elapsed == 0) summonMeteor(cx, spot, eyes);
				if (elapsed < spot.flight()) fly(cx, spot, elapsed, settings);
				else landMeteor(cx, spot, settings);
				for (int victim : spot.hurt) refund.pay(cx, victim);
				spot.hurt.clear();
			}
			tick++;
			for (BarrageSpot spot : spots) if (!spot.landed) return false;
			return true;
		}

		private void summonMeteor(BossContext cx, BarrageSpot spot, Vec3 eyes) {
			ServerLevel level = cx.level();
			Vec3 top = BespokeFx.up(spot.at, BARRAGE_DROP_HEIGHT);
			if (eyes != null) {
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul"), BespokeFx.line(eyes, top, 16));
			}
			BossUtil.sound(level, "minecraft:entity.wither.shoot", top, 3.0f, 0.6f);
			if (spot.delayed) {
				BossUtil.sound(level, "minecraft:entity.warden.heartbeat", spot.at, 2.5f, 0.6f);
			}
			CompoundTag nbt = itemDisplayNbt("minecraft:wither_skeleton_skull", 4.0f,
				BARRAGE_METEOR_ITEM_GLOW, 1, identityQuat(), 0.0f, 0.0f, 0.0f, null);
			Entity meteor = summonDisplay(level, "minecraft:item_display", top, 0.0f, 0.0f, nbt);
			spot.meteorId = meteor == null ? -1 : meteor.getId();
		}

		private void fly(BossContext cx, BarrageSpot spot, int elapsed, BarrageSettings settings) {
			ServerLevel level = cx.level();
			double[] hs = meteorHeight(spot, elapsed);
			double height = hs[0];
			int spin = (int) hs[1];
			double[] beforeHs = elapsed > 0 ? meteorHeight(spot, elapsed - 1) : new double[] {BARRAGE_DROP_HEIGHT, 0};
			double before = beforeHs[0];
			if (height < before) strikeInAir(cx, spot, height, before, settings);
			Vec3 at = BespokeFx.up(spot.at, height);
			if (spot.meteorId >= 0) {
				Entity meteor = level.getEntity(spot.meteorId);
				if (meteor != null) {
					float yaw = (elapsed * spin % 360) == 0 ? 0.0f : (float) (elapsed * spin % 360);
					moveDisplay(meteor, at, yaw, 0.0f);
				}
			}
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame").spread(0.3, 0.3, 0.3).speed(0.01).count(4),
				BespokeFx.up(at, 1.0));
			BespokeFx.puff(level, BespokeFx.look("minecraft:large_smoke").spread(0.2, 0.2, 0.2).speed(0.0).count(1),
				BespokeFx.up(at, 1.5));
		}

		private double[] meteorHeight(BarrageSpot spot, int elapsed) {
			if (spot.delayed && elapsed < BARRAGE_HANG) {
				double shudder = elapsed % 2 == 0 ? 0.15 : -0.15;
				return new double[] {BARRAGE_DROP_HEIGHT + shudder, 10};
			}
			int since = spot.delayed ? elapsed - BARRAGE_HANG : elapsed;
			int fall = spot.delayed ? BARRAGE_FALL_DELAYED : BARRAGE_FALL;
			double p = Math.max(0.0, (since + 1) / (double) fall);
			return new double[] {BARRAGE_DROP_HEIGHT * (1.0 - p * p), 35};
		}

		private void strikeInAir(BossContext cx, BarrageSpot spot, double to, double from, BarrageSettings settings) {
			ServerLevel level = cx.level();
			Vec3 at = spot.at;
			AABB box = new AABB(at.x - BARRAGE_RADIUS, at.y + 3.0 - 2.0, at.z - BARRAGE_RADIUS,
				at.x + BARRAGE_RADIUS, at.y + from + 1.0, at.z + BARRAGE_RADIUS);
			for (Entity en : level.getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				LivingEntity e = (LivingEntity) en;
				if (!hits(cx, e) || spot.struck.contains(e.getId())) continue;
				Vec3 pos = e.position();
				double distance = Math.sqrt(Math.pow(pos.x - at.x, 2.0) + Math.pow(pos.z - at.z, 2.0));
				double feet = pos.y - at.y;
				double height = e.getBbHeight();
				boolean crossed = feet <= from + 1.0 && feet + height >= to - 1.0;
				if (distance > BARRAGE_RADIUS || feet <= 3.0 || !crossed) continue;
				spot.struck.add(e.getId());
				if (meteorHit(cx, e, distance, settings)) spot.hurt.add(e.getId());
			}
		}

		private boolean meteorHit(BossContext cx, LivingEntity e, double distance, BarrageSettings settings) {
			boolean hurt = hurtSoul(cx, e, barrageDamageAt(settings, distance));
			if (hurt && settings.witherTicks > 0) {
				e.addEffect(new MobEffectInstance(MobEffects.WITHER, settings.witherTicks, 0, false, true, true));
			}
			return hurt;
		}

		private void landMeteor(BossContext cx, BarrageSpot spot, BarrageSettings settings) {
			ServerLevel level = cx.level();
			spot.landed = true;
			if (spot.meteorId >= 0) {
				Entity meteor = level.getEntity(spot.meteorId);
				if (meteor != null) Fx.discardHelper(level, meteor);
				spot.meteorId = -1;
			}
			Vec3 at = spot.at;
			explode(cx, BespokeFx.up(at, 0.5), BARRAGE_BLOCK_RADIUS, false, settings.breakBlocks, BARRAGE_KNOCKBACK);
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(1.0, 0.4, 1.0).speed(0.08).count(30),
				BespokeFx.up(at, 0.5));
			BespokeFx.puff(level, BespokeFx.look("minecraft:sculk_soul").spread(0.6, 1.5, 0.6).speed(0.05).count(20),
				BespokeFx.up(at, 1.0));
			BespokeFx.puff(level, BespokeFx.look("minecraft:explosion").spread(0.5, 0.2, 0.5).speed(0.0).count(2),
				BespokeFx.up(at, 0.5));
			KitCore.lightningVisual(level, at);
			AABB box = new AABB(at.x - BARRAGE_RADIUS, at.y - 1.0, at.z - BARRAGE_RADIUS,
				at.x + BARRAGE_RADIUS, at.y + 3.0, at.z + BARRAGE_RADIUS);
			for (Entity en : level.getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				LivingEntity e = (LivingEntity) en;
				if (!hits(cx, e) || spot.struck.contains(e.getId())) continue;
				Vec3 pos = e.position();
				double distance = Math.sqrt(Math.pow(pos.x - at.x, 2.0) + Math.pow(pos.z - at.z, 2.0));
				if (distance > BARRAGE_RADIUS) continue;
				if (meteorHit(cx, e, distance, settings)) spot.hurt.add(e.getId());
			}
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (BarrageSpot spot : spots) {
				if (spot.meteorId >= 0) {
					Entity meteor = cx.level().getEntity(spot.meteorId);
					if (meteor != null) Fx.discardHelper(cx.level(), meteor);
					spot.meteorId = -1;
				}
			}
		}
	}

	// ---- Soul Blade ----

	private static final float BLADE_SCALE = 5.0f;
	private static final float BLADE_HILT_OFFSET = 0.55f * BLADE_SCALE;
	private static final double BLADE_LENGTH = 6.5;
	private static final double BLADE_HALF_WIDTH = 1.3;
	private static final double BLADE_HILT_HEIGHT = 0.6;
	private static final double BLADE_TARGET_AT = 0.55;
	private static final int BLADE_SUMMON = 12;
	private static final int BLADE_WIND_UP = 18;
	private static final int BLADE_WIND_UP_JITTER = 20;
	private static final int BLADE_WIND_UP_LATER = 12;
	private static final int BLADE_HOLD = 24;
	private static final double BLADE_HOLD_CHANCE = 0.3;
	private static final int BLADE_LOCK = 8;
	private static final int BLADE_FALL = 3;
	private static final int BLADE_BURIED = 4;
	private static final int BLADE_BURIED_JITTER = 12;
	private static final int BLADE_SHATTER = 10;
	private static final int ITEM_GLOW = 0x3FE0FF;

	private static float[] multiplyQuat(float[] a, float[] b) {
		float ax = a[0], ay = a[1], az = a[2], aw = a[3];
		float bx = b[0], by = b[1], bz = b[2], bw = b[3];
		return new float[] {
			aw * bx + ax * bw + ay * bz - az * by,
			aw * by - ax * bz + ay * bw + az * bx,
			aw * bz + ax * by - ay * bx + az * bw,
			aw * bw - ax * bx - ay * by - az * bz
		};
	}

	private static float[] identityQuat() {
		return new float[] {0.0f, 0.0f, 0.0f, 1.0f};
	}

	private static float[] uprightRotation() {
		double z = Math.toRadians(-45.0) / 2.0;
		return new float[] {0.0f, 0.0f, (float) Math.sin(z), (float) Math.cos(z)};
	}

	private static float[] bladeRotation() {
		double z = Math.toRadians(-45.0) / 2.0;
		double y = Math.toRadians(90.0) / 2.0;
		float[] upright = {0.0f, 0.0f, (float) Math.sin(z), (float) Math.cos(z)};
		float[] edge = {0.0f, (float) Math.sin(y), 0.0f, (float) Math.cos(y)};
		return multiplyQuat(edge, upright);
	}

	private static ListTag floatList(float... values) {
		ListTag list = new ListTag();
		for (float v : values) list.add(FloatTag.valueOf(v));
		return list;
	}

	private static ListTag tagList(String... tags) {
		ListTag list = new ListTag();
		for (String t : tags) list.add(StringTag.valueOf(t));
		return list;
	}

	private static CompoundTag itemDisplayNbt(String item, float scale, int glow, int teleportTicks,
			float[] leftRot, float tx, float ty, float tz, String bannerColor) {
		CompoundTag nbt = new CompoundTag();
		CompoundTag stack = new CompoundTag();
		stack.putString("id", item);
		stack.putInt("count", 1);
		if (bannerColor != null) {
			CompoundTag components = new CompoundTag();
			components.putString("minecraft:base_color", bannerColor);
			stack.put("components", components);
		}
		nbt.put("item", stack);
		CompoundTag transform = new CompoundTag();
		transform.put("left_rotation", floatList(leftRot));
		transform.put("right_rotation", floatList(identityQuat()));
		transform.put("translation", floatList(tx, ty, tz));
		transform.put("scale", floatList(scale, scale, scale));
		nbt.put("transformation", transform);
		nbt.putInt("teleport_duration", teleportTicks);
		CompoundTag brightness = new CompoundTag();
		brightness.putInt("sky", 15);
		brightness.putInt("block", 15);
		nbt.put("brightness", brightness);
		nbt.putBoolean("Glowing", true);
		nbt.putInt("glow_color_override", glow);
		nbt.putFloat("view_range", 2.0f);
		nbt.put("Tags", tagList(Fx.FX_TAG));
		return nbt;
	}

	private static Entity summonDisplay(ServerLevel level, String kind, Vec3 at, float yaw, float pitch, CompoundTag nbt) {
		Entity e = Fx.summonHelper(level, kind, at, nbt);
		if (e != null) {
			e.setYRot(yaw);
			e.setXRot(pitch);
		}
		return e;
	}

	private static void moveDisplay(Entity e, Vec3 at, Float yaw, Float pitch) {
		if (e == null) return;
		e.teleportTo(at.x, at.y, at.z);
		if (yaw != null) e.setYRot(yaw);
		if (pitch != null) e.setXRot(pitch);
	}

	private Move startBlade(BossContext cx, Integer focus) {
		double below = ranged(cfg, "soul_blade", "below_health", 0.5, 0.0, 1.0);
		double weight = ranged(cfg, "soul_blade", "weight", 1.0, 0.0, 100.0);
		double range = ranged(cfg, "soul_blade", "range", 24.0, 1.0, 64.0);
		float damage = (float) ranged(cfg, "soul_blade", "damage", 12.0, 0.0, 1000.0);
		int minCleaves = (int) ranged(cfg, "soul_blade", "min_cleaves", 2.0, 1.0, 10.0);
		int maxCleaves = Math.max(minCleaves,
			(int) ranged(cfg, "soul_blade", "max_cleaves", 3.0, 1.0, 10.0));
		Vec3 eyes = cx.eyePosition();
		if (eyes == null) return null;
		if (aimAt(cx, focus, range) == null) return null;
		double span = maxCleaves - minCleaves + 1;
		int cleavesLeft = minCleaves + (int) (rng.unit() * span);
		CompoundTag nbt = itemDisplayNbt("minecraft:netherite_sword", BLADE_SCALE, ITEM_GLOW, 2,
			bladeRotation(), 0.0f, BLADE_HILT_OFFSET, 0.0f, null);
		Vec3 from = BespokeFx.up(eyes, 1.0);
		Entity sword = summonDisplay(cx.level(), "minecraft:item_display", from, 0.0f, 0.0f, nbt);
		BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:soul_fire_flame").spread(0.6, 2.0, 0.6).speed(0.05).count(40),
			BespokeFx.up(from, 2.0));
		BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:sculk_soul").spread(0.4, 2.0, 0.4).speed(0.03).count(15),
			BespokeFx.up(from, 2.0));
		BossUtil.sound(cx.level(), "minecraft:entity.wither.ambient", eyes, 3.0f, 0.6f);
		BossUtil.sound(cx.level(), "minecraft:block.respawn_anchor.charge", eyes, 3.0f, 0.6f);
		return new BladeMove(focus, damage, cleavesLeft, sword == null ? -1 : sword.getId(), from);
	}

	private final class BladeMove implements Move {
		final Integer focus;
		final float damage;
		final int swordId;
		Vec3 hilt;
		double[] dir = {0.0, 1.0};
		int cleavesLeft;
		int tick;
		int step; // 0 summon, 1 windup, 2 fall, 3 buried, 4 shatter
		int left;
		int fallT;
		boolean dropped;

		BladeMove(Integer focus, float damage, int cleavesLeft, int swordId, Vec3 hilt) {
			this.focus = focus;
			this.damage = damage;
			this.cleavesLeft = cleavesLeft;
			this.swordId = swordId;
			this.hilt = hilt;
			this.step = 0;
			this.left = BLADE_SUMMON;
		}

		private Entity swordEntity(BossContext cx) {
			return swordId < 0 ? null : cx.level().getEntity(swordId);
		}

		private void place(BossContext cx, Vec3 at, float pitch) {
			Entity sword = swordEntity(cx);
			if (sword == null) return;
			float yaw = (float) Math.toDegrees(Math.atan2(-dir[0], dir[1]));
			moveDisplay(sword, at, yaw, pitch);
		}

		private void aim(BossContext cx) {
			double range = ranged(cfg, "soul_blade", "range", 24.0, 1.0, 64.0);
			Vec3 target = aimAt(cx, focus, range * 1.5);
			if (target == null) return;
			Vec3 from = cx.position();
			if (from == null) from = target;
			double dx = target.x - from.x;
			double dz = target.z - from.z;
			double len = Math.sqrt(dx * dx + dz * dz);
			if (len > 0.1) dir = new double[] {dx / len, dz / len};
			double back = BLADE_LENGTH * BLADE_TARGET_AT;
			hilt = new Vec3(target.x - dir[0] * back, target.y, target.z - dir[1] * back);
		}

		private void telegraph(BossContext cx, boolean locked) {
			Vec3 ground = BespokeFx.up(hilt, 0.1);
			Vec3 tip = new Vec3(ground.x + dir[0] * BLADE_LENGTH, ground.y, ground.z + dir[1] * BLADE_LENGTH);
			double sx = -dir[1] * BLADE_HALF_WIDTH;
			double sz = dir[0] * BLADE_HALF_WIDTH;
			java.util.function.BiFunction<Vec3, Double, Vec3> shift = (p, k) ->
				new Vec3(p.x + sx * k, p.y, p.z + sz * k);
			List<Vec3> points = new ArrayList<>(BespokeFx.line(shift.apply(ground, 1.0), shift.apply(tip, 1.0), 10));
			points.addAll(BespokeFx.line(shift.apply(ground, -1.0), shift.apply(tip, -1.0), 10));
			points.addAll(BespokeFx.line(shift.apply(ground, 1.0), shift.apply(ground, -1.0), 3));
			points.addAll(BespokeFx.line(shift.apply(tip, 1.0), shift.apply(tip, -1.0), 3));
			BespokeFx.draw(cx.level(), BespokeFx.look(locked ? "minecraft:flame" : "minecraft:soul_fire_flame"), points);
		}

		private boolean onStrip(Vec3 h, double[] d, double px, double pz) {
			double dx = px - h.x;
			double dz = pz - h.z;
			double along = dx * d[0] + dz * d[1];
			double across = Math.abs(dz * d[0] - dx * d[1]);
			return along >= 0.0 && along <= BLADE_LENGTH && across <= BLADE_HALF_WIDTH;
		}

		private void land(BossContext cx) {
			ServerLevel level = cx.level();
			Vec3 h = hilt;
			Vec3 tip = new Vec3(h.x + dir[0] * BLADE_LENGTH, h.y, h.z + dir[1] * BLADE_LENGTH);
			AABB box = new AABB(Math.min(h.x, tip.x) - BLADE_HALF_WIDTH, h.y - 1.0,
				Math.min(h.z, tip.z) - BLADE_HALF_WIDTH, Math.max(h.x, tip.x) + BLADE_HALF_WIDTH,
				h.y + 3.0, Math.max(h.z, tip.z) + BLADE_HALF_WIDTH);
			Entity sword = swordEntity(cx);
			for (Entity en : level.getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				LivingEntity e = (LivingEntity) en;
				if (!hits(cx, e)) continue;
				Vec3 pos = e.position();
				if (!onStrip(h, dir, pos.x, pos.z)) continue;
				Entity direct = sword != null ? sword : cx.entity();
				EquipmentSlot guard = guardSlot(e, BespokeFx.up(h, BLADE_HILT_HEIGHT));
				boolean took;
				if (guard != null) {
					blockHit(e, guard, damage);
					BossUtil.sound(level, "minecraft:item.shield.block", pos, 1.0f, 0.8f);
					took = false;
				} else {
					took = hurtPhysical(cx, e, damage, direct);
				}
				double dx = pos.x - h.x;
				double dz = pos.z - h.z;
				double across = dz * dir[0] - dx * dir[1];
				double side = across >= 0.0 ? 1.0 : -1.0;
				double awayX = -dir[1] * side;
				double awayZ = dir[0] * side;
				double flat = took ? 1.6 : 0.6;
				double up = took ? 0.45 : 0.1;
				push(e, awayX * flat, up, awayZ * flat);
			}
			Vec3 middle = new Vec3(h.x + dir[0] * BLADE_LENGTH / 2.0, h.y + 0.5,
				h.z + dir[1] * BLADE_LENGTH / 2.0);
			explode(cx, middle, 2.5f, false, false, 0.0f);
			BossUtil.sound(level, "minecraft:block.anvil.land", middle, 3.0f, 0.5f);
			BossUtil.sound(level, "minecraft:entity.generic.explode", middle, 2.0f, 0.8f);
			BespokeFx.draw(level, BespokeFx.look("minecraft:soul"),
				BespokeFx.line(BespokeFx.up(h, 0.2), BespokeFx.up(tip, 0.2), 14));
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame")
				.spread(BLADE_LENGTH / 3.0, 0.3, BLADE_LENGTH / 3.0).speed(0.05).count(30), middle);
		}

		private void dropSword(BossContext cx) {
			if (dropped) return;
			dropped = true;
			Entity sword = swordEntity(cx);
			if (sword != null) Fx.discardHelper(cx.level(), sword);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (swordId < 0 || dropped) return true;
			tick++;
			if (step == 0) {
				Vec3 eyes = cx.eyePosition();
				if (eyes != null) {
					double rise = 1.0 + 2.0 * (1.0 - left / (double) BLADE_SUMMON);
					hilt = BespokeFx.up(eyes, rise);
					place(cx, hilt, 0.0f);
				}
				if (left <= 1) {
					aim(cx);
					left = BLADE_WIND_UP + (int) (rng.unit() * BLADE_WIND_UP_JITTER);
					step = 1;
				} else left--;
			} else if (step == 1) {
				boolean locked = left <= BLADE_LOCK;
				if (!locked) aim(cx);
				if (left == BLADE_LOCK) {
					BossUtil.sound(cx.level(), "minecraft:item.trident.return", BespokeFx.up(hilt, 2.0), 3.0f, 0.5f);
				}
				double draw = 1.5 * Math.max(0.0, Math.min(1.0,
					1.0 - left / (double) (BLADE_WIND_UP + BLADE_WIND_UP_JITTER)));
				place(cx, BespokeFx.up(hilt, BLADE_HILT_HEIGHT + draw), 0.0f);
				if (tick % 2 == 0) telegraph(cx, locked);
				if (left <= 1) {
					BossUtil.sound(cx.level(), "minecraft:entity.player.attack.sweep", BespokeFx.up(hilt, 2.0), 4.0f, 0.5f);
					step = 2;
					fallT = 0;
				} else left--;
			} else if (step == 2) {
				float pitch = (float) Math.min(90.0, 90.0 * (fallT + 1) / (double) BLADE_FALL);
				place(cx, BespokeFx.up(hilt, BLADE_HILT_HEIGHT), pitch);
				if (fallT + 1 >= BLADE_FALL) {
					land(cx);
					cleavesLeft--;
					left = BLADE_BURIED + (int) (rng.unit() * BLADE_BURIED_JITTER);
					step = 3;
				} else fallT++;
			} else if (step == 3) {
				if (left > 1) {
					left--;
				} else if (cleavesLeft > 0) {
					aim(cx);
					left = rng.unit() < BLADE_HOLD_CHANCE
						? BLADE_HOLD + (int) (rng.unit() * 10.0)
						: BLADE_WIND_UP_LATER + (int) (rng.unit() * 6.0);
					step = 1;
				} else {
					BossUtil.sound(cx.level(), "minecraft:block.glass.break", hilt, 3.0f, 0.5f);
					BossUtil.sound(cx.level(), "minecraft:entity.wither.hurt", hilt, 2.0f, 0.5f);
					step = 4;
					left = BLADE_SHATTER;
				}
			} else if (step == 4) {
				Vec3 tip = new Vec3(hilt.x + dir[0] * BLADE_LENGTH, hilt.y + 0.5, hilt.z + dir[1] * BLADE_LENGTH);
				List<Vec3> line = BespokeFx.line(BespokeFx.up(hilt, 0.5), tip, 8);
				BespokeFx.draw(cx.level(), BespokeFx.look("minecraft:large_smoke"), line);
				if (left == BLADE_SHATTER) {
					BespokeFx.draw(cx.level(), BespokeFx.look("minecraft:soul_fire_flame"), line);
				}
				if (left == BLADE_SHATTER - 2) dropSword(cx);
				if (left <= 1) {
					dropSword(cx);
					return true;
				}
				left--;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			dropSword(cx);
		}
	}

	// ---- Soul Whirl ----

	private static final double WHIRL_REACH = 7.0;
	private static final double WHIRL_DRAW = 14;
	private static final int WHIRL_WIND_UP = 20;
	private static final int WHIRL_WIND_UP_JITTER = 16;
	private static final int WHIRL_WIND_UP_LATER = 10;
	private static final int WHIRL_HOLD = 24;
	private static final double WHIRL_HOLD_CHANCE = 0.3;
	private static final int WHIRL_LOCK = 8;
	private static final int WHIRL_SPIN = 10;
	private static final int WHIRL_SHATTER = 10;

	private static boolean passedSweep(double a0, double a1, double a) {
		double lo = Math.min(a0, a1);
		double hi = Math.max(a0, a1);
		double d = a - lo;
		d = d - Math.floor(d / BespokeFx.TAU) * BespokeFx.TAU;
		return d <= hi - lo;
	}

	private Move startWhirl(BossContext cx, Integer focus) {
		double below = ranged(cfg, "soul_whirl", "below_health", 0.5, 0.0, 1.0);
		double weight = ranged(cfg, "soul_whirl", "weight", 1.0, 0.0, 100.0);
		double range = ranged(cfg, "soul_whirl", "range", 12.0, 1.0, 64.0);
		float damage = (float) ranged(cfg, "soul_whirl", "damage", 10.0, 0.0, 1000.0);
		int minSpins = (int) ranged(cfg, "soul_whirl", "min_spins", 2.0, 1.0, 10.0);
		int maxSpins = Math.max(minSpins, (int) ranged(cfg, "soul_whirl", "max_spins", 3.0, 1.0, 10.0));
		Vec3 from = cx.position();
		if (from == null) return null;
		if (fighterEntities(cx, range).isEmpty() && targetPosition(cx, range) == null) return null;
		double width = cx.entity().getBbWidth();
		double height = cx.entity().getBbHeight();
		double blade = height * 0.15;
		Vec3 target = aimAt(cx, focus, range);
		if (target == null) target = from;
		Vec3 level = new Vec3(from.x, target.y + 1.0 - blade, from.z);
		double half = width / 2.0;
		AABB body = new AABB(level.x - half, level.y + 0.05, level.z - half,
			level.x + half, level.y + height, level.z + half);
		boolean open = !BossUtil.hasCollisions(cx.level(), body);
		Vec3 centre = open ? level : from;
		double span = maxSpins - minSpins + 1;
		int spinsLeft = minSpins + (int) (rng.unit() * span);
		CompoundTag nbt = itemDisplayNbt("minecraft:netherite_sword", BLADE_SCALE, ITEM_GLOW, 1,
			uprightRotation(), 0.0f, BLADE_HILT_OFFSET, 0.0f, null);
		Entity sword = summonDisplay(cx.level(), "minecraft:item_display", BespokeFx.up(from, blade), 0.0f, 0.0f, nbt);
		Vec3 eyes = cx.eyePosition();
		if (eyes != null) {
			BossUtil.sound(cx.level(), "minecraft:entity.wither.ambient", eyes, 3.0f, 0.7f);
			BossUtil.sound(cx.level(), "minecraft:block.respawn_anchor.charge", eyes, 3.0f, 0.8f);
		}
		double angle = rng.range(0.0, BespokeFx.TAU);
		double turn = rng.unit() < 0.5 ? 1.0 : -1.0;
		return new WhirlMove(focus, damage, sword == null ? -1 : sword.getId(), blade,
			from, centre, angle, turn, spinsLeft, range);
	}

	private final class WhirlMove implements Move {
		final Integer focus;
		final float damage;
		final int swordId;
		final double blade;
		final double range;
		Vec3 chase;
		Vec3 centre;
		double angle;
		final double turn;
		int spinsLeft;
		final Set<Integer> hit = new HashSet<>();
		int step; // 0 draw, 1 windup, 2 spin, 3 shatter
		int left;
		int spinT;
		int drawLeft;
		Vec3 drawFrom;
		Vec3 drawTo;
		boolean dropped;

		WhirlMove(Integer focus, float damage, int swordId, double blade, Vec3 from, Vec3 centre,
				double angle, double turn, int spinsLeft, double range) {
			this.focus = focus;
			this.damage = damage;
			this.swordId = swordId;
			this.blade = blade;
			this.range = range;
			this.centre = centre;
			this.angle = angle;
			this.turn = turn;
			this.spinsLeft = spinsLeft;
			this.step = 0;
			this.drawLeft = 14;
			this.drawFrom = from;
			this.drawTo = centre;
		}

		private Entity swordEntity(BossContext cx) {
			return swordId < 0 ? null : cx.level().getEntity(swordId);
		}

		private void hold(BossContext cx, double a) {
			Entity sword = swordEntity(cx);
			if (sword == null) return;
			double[] dir = {Math.cos(a), Math.sin(a)};
			float yaw = (float) Math.toDegrees(Math.atan2(-dir[0], dir[1]));
			moveDisplay(sword, BespokeFx.up(centre, blade), yaw, 90.0f);
		}

		private void telegraph(BossContext cx, boolean locked, int t) {
			List<Vec3> ring = BespokeFx.ring(BespokeFx.up(centre, blade), WHIRL_REACH, 40, t * 0.1);
			BespokeFx.draw(cx.level(), BespokeFx.look(locked ? "minecraft:flame" : "minecraft:soul_fire_flame"), ring);
		}

		private void sweep(BossContext cx, double a0, double a1) {
			ServerLevel level = cx.level();
			double cxx = centre.x;
			double y = centre.y + blade;
			double czz = centre.z;
			AABB box = new AABB(cxx - WHIRL_REACH, y - 2.4, czz - WHIRL_REACH,
				cxx + WHIRL_REACH, y + 0.6 + 2.0, czz + WHIRL_REACH);
			for (Entity en : level.getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				LivingEntity e = (LivingEntity) en;
				if (!hits(cx, e)) continue;
				Vec3 pos = e.position();
				if (pos.y < y - 2.4 || pos.y > y + 0.6) continue;
				double dx = pos.x - cxx;
				double dz = pos.z - czz;
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > WHIRL_REACH || hit.contains(e.getId())) continue;
				double heading = Math.atan2(dz, dx);
				if (!passedSweep(a0, a1, heading) && d > 1.0) continue;
				hit.add(e.getId());
				Vec3 from = BespokeFx.up(centre, blade);
				double[] away = d > 0.01 ? new double[] {dx / d, dz / d} : new double[] {1.0, 0.0};
				EquipmentSlot guard = guardSlot(e, from);
				double flat;
				double up;
				if (guard != null) {
					blockHit(e, guard, damage);
					BossUtil.sound(level, "minecraft:item.shield.block", pos, 1.0f, 0.8f);
					flat = 0.5;
					up = 0.1;
				} else {
					Entity sword = swordEntity(cx);
					hurtPhysical(cx, e, damage, sword != null ? sword : cx.entity());
					flat = 1.4;
					up = 0.4;
				}
				push(e, away[0] * flat, up, away[1] * flat);
			}
		}

		private void drift(BossContext cx) {
			if (chase == null) return;
			double dx = chase.x - centre.x;
			double dz = chase.z - centre.z;
			double d = Math.sqrt(dx * dx + dz * dz);
			if (d <= 1.5) return;
			Vec3 next = new Vec3(centre.x + dx / d * 0.2, centre.y, centre.z + dz / d * 0.2);
			double half = cx.entity().getBbWidth() / 2.0;
			double height = cx.entity().getBbHeight();
			AABB body = new AABB(next.x - half, next.y + 0.05, next.z - half,
				next.x + half, next.y + height, next.z + half);
			if (BossUtil.hasCollisions(cx.level(), body)) return;
			cx.entity().teleportTo(next.x, next.y, next.z);
			centre = next;
		}

		private int windUp(Rng rng) {
			if (rng.unit() < WHIRL_HOLD_CHANCE) return WHIRL_HOLD + (int) (rng.unit() * 10.0);
			return WHIRL_WIND_UP_LATER + (int) (rng.unit() * 6.0);
		}

		private void dropSword(BossContext cx) {
			if (dropped) return;
			dropped = true;
			Entity sword = swordEntity(cx);
			if (sword != null) Fx.discardHelper(cx.level(), sword);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (swordId < 0 || dropped) return true;
			ServerLevel level = cx.level();
			if (step == 0) {
				double p = 1.0 - (drawLeft - 1) / WHIRL_DRAW;
				Vec3 at = new Vec3(drawFrom.x + (drawTo.x - drawFrom.x) * p,
					drawFrom.y + (drawTo.y - drawFrom.y) * p,
					drawFrom.z + (drawTo.z - drawFrom.z) * p);
				cx.entity().teleportTo(at.x, at.y, at.z);
				centre = at;
				hold(cx, angle - turn * (1.0 - p) * 1.5);
				if (drawLeft <= 1) {
					BossUtil.sound(level, "minecraft:item.trident.return", BespokeFx.up(centre, blade), 2.0f, 0.7f);
					left = WHIRL_WIND_UP + (int) (rng.unit() * WHIRL_WIND_UP_JITTER);
					step = 1;
				} else drawLeft--;
			} else if (step == 1) {
				boolean locked = left <= WHIRL_LOCK;
				double draw = -turn * 0.4 * (1.0 - Math.min(1.0, left / 40.0));
				hold(cx, angle + draw);
				if (left % 2 == 0) telegraph(cx, locked, left);
				if (left == WHIRL_LOCK) {
					chase = aimAt(cx, focus, range * 1.5);
					BossUtil.sound(level, "minecraft:item.trident.return", centre, 3.0f, 0.6f);
				}
				if (left <= 1) {
					angle += draw;
					hit.clear();
					BossUtil.sound(level, "minecraft:entity.player.attack.sweep", centre, 4.0f, 0.5f);
					BossUtil.sound(level, "minecraft:item.trident.riptide_2", centre, 3.0f, 0.8f);
					step = 2;
					spinT = 0;
				} else left--;
			} else if (step == 2) {
				drift(cx);
				double astep = turn * BespokeFx.TAU / WHIRL_SPIN;
				double a0 = angle;
				double a1 = angle + astep;
				hold(cx, a1);
				sweep(cx, a0, a1);
				java.util.function.DoubleFunction<Vec3> tip = a -> {
					Vec3 c = BespokeFx.up(centre, blade);
					return new Vec3(c.x + Math.cos(a) * WHIRL_REACH * 0.9, c.y,
						c.z + Math.sin(a) * WHIRL_REACH * 0.9);
				};
				if (spinT % 2 == 0) telegraph(cx, true, spinT);
				List<Vec3> trail = BespokeFx.line(tip.apply(a0), tip.apply(a1), 5);
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), trail);
				angle = a1;
				if (spinT + 1 < WHIRL_SPIN) {
					spinT++;
				} else {
					spinsLeft--;
					if (spinsLeft > 0) {
						left = windUp(rng);
						step = 1;
					} else {
						BossUtil.sound(level, "minecraft:block.glass.break", centre, 3.0f, 0.5f);
						BossUtil.sound(level, "minecraft:entity.wither.hurt", centre, 2.0f, 0.5f);
						step = 3;
						left = WHIRL_SHATTER;
					}
				}
			} else if (step == 3) {
				Vec3 c = BespokeFx.up(centre, blade);
				Vec3 tip = new Vec3(c.x + Math.cos(angle) * WHIRL_REACH, c.y,
					c.z + Math.sin(angle) * WHIRL_REACH);
				List<Vec3> line = BespokeFx.line(c, tip, 8);
				BespokeFx.draw(level, BespokeFx.look("minecraft:large_smoke"), line);
				if (left == WHIRL_SHATTER) {
					BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), line);
				}
				if (left <= WHIRL_SHATTER - 2) dropSword(cx);
				if (left <= 1) {
					dropSword(cx);
					return true;
				}
				left--;
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			dropSword(cx);
		}
	}

	// ---- Soul Rend ----

	private static final int REND_WIND_UP = 30;
	private static final int REND_WIND_UP_JITTER = 16;
	private static final int REND_WIND_UP_SECOND = 18;
	private static final int REND_LOCK = 10;
	private static final double REND_REAR_UP = 2.0;
	private static final double REND_REAR_BACK = 1.5;
	private static final int REND_LUNGE = 7;
	private static final double REND_LUNGE_SPEED = 3.5;
	private static final int REND_LUNGE_MAX_TICKS = 11;
	private static final double REND_OVERSHOOT = 3.0;
	private static final double REND_MAX_LUNGE = 22.0;
	private static final double REND_PATH_HALF_WIDTH = 1.6;
	private static final double REND_CRASH_RADIUS = 3.5;

	private Move startRend(BossContext cx, Integer focus) {
		double range = ranged(cfg, "soul_rend", "range", 16.0, 1.0, 64.0);
		Vec3 from = cx.position();
		if (from == null) return null;
		Vec3 aim = aimAt(cx, focus, range);
		if (aim == null) return null;
		float lungeDamage = (float) ranged(cfg, "soul_rend", "lunge_damage", 14.0, 0.0, 1000.0);
		float crashDamage = (float) ranged(cfg, "soul_rend", "crash_damage", 8.0, 0.0, 1000.0);
		float crashEdge = (float) ranged(cfg, "soul_rend", "crash_damage_edge", 4.0, 0.0, 1000.0);
		int minLunges = (int) ranged(cfg, "soul_rend", "min_lunges", 1.0, 1.0, 6.0);
		int maxLunges = (int) ranged(cfg, "soul_rend", "max_lunges", 2.0, 1.0, 6.0);
		int lo = Math.min(minLunges, maxLunges);
		int hi = Math.max(minLunges, maxLunges);
		SpendResult spent = spend(cx, ranged(cfg, "soul_rend", "health_cost_percent", 0.75, 0.0, 50.0));
		Refund refund = spent == null ? new Refund() : spent.refund();
		if (spent != null) {
			BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:soul_fire_flame")
				.spread(1.2, 0.8, 1.2).speed(0.08).count(30), spent.chest());
		}
		int more = lo + (int) (rng.unit() * (hi - lo + 1)) - 1;
		int left = REND_WIND_UP + (int) (rng.unit() * REND_WIND_UP_JITTER);
		Vec3 eyes = cx.eyePosition();
		if (eyes != null) {
			BossUtil.sound(cx.level(), "minecraft:entity.wither.ambient", eyes, 3.0f, 0.5f);
			BossUtil.sound(cx.level(), "minecraft:entity.warden.sonic_charge", eyes, 2.0f, 0.7f);
			BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:soul_fire_flame")
				.spread(0.8, 0.8, 0.8).speed(0.05).count(20), eyes);
		}
		return new RendMove(focus, range, lungeDamage, crashDamage, crashEdge, more, left, from, aim, refund);
	}

	private final class RendMove implements Move {
		final Integer focus;
		final double range;
		final float lungeDamage;
		final float crashDamage;
		final float crashEdge;
		final Refund refund;
		int more;
		int windLeft;
		Vec3 aim;
		Vec3 windFrom;
		int step; // 0 windup, 1 lunge
		int tick;
		int lungeT;
		int lungeTicks;
		Vec3 lungeFrom;
		Vec3 lungeTo;
		final Set<Integer> hit = new HashSet<>();

		RendMove(Integer focus, double range, float lungeDamage, float crashDamage, float crashEdge,
				int more, int windLeft, Vec3 from, Vec3 aim, Refund refund) {
			this.focus = focus;
			this.range = range;
			this.lungeDamage = lungeDamage;
			this.crashDamage = crashDamage;
			this.crashEdge = crashEdge;
			this.more = more;
			this.windLeft = windLeft;
			this.windFrom = from;
			this.aim = aim;
			this.refund = refund;
		}

		private float crashAt(double d) {
			double p = Math.max(0.0, Math.min(1.0, d / REND_CRASH_RADIUS));
			return (float) (crashDamage + (crashEdge - crashDamage) * p);
		}

		private boolean blockedByUnbreakable(BossContext cx, Vec3 at) {
			double half = cx.entity().getBbWidth() / 2.0;
			double height = cx.entity().getBbHeight();
			AABB body = new AABB(at.x - half, at.y, at.z - half, at.x + half, at.y + height, at.z + half);
			double inset = 1.0 / 64.0;
			int x0 = (int) Math.floor(body.minX + inset);
			int x1 = (int) Math.floor(body.maxX - inset);
			int y0 = (int) Math.floor(body.minY + inset);
			int y1 = (int) Math.floor(body.maxY - inset);
			int z0 = (int) Math.floor(body.minZ + inset);
			int z1 = (int) Math.floor(body.maxZ - inset);
			for (int x = x0; x <= x1; x++) {
				for (int y = y0; y <= y1; y++) {
					for (int z = z0; z <= z1; z++) {
						BlockPos p = new BlockPos(x, y, z);
						if (!cx.level().isLoaded(p)) continue;
						BlockState state = cx.level().getBlockState(p);
						if (state.canBeReplaced()) continue;
						if (state.getDestroySpeed(cx.level(), p) < 0.0f) return true;
					}
				}
			}
			return false;
		}

		private Vec3 lungeEnd(BossContext cx, Vec3 from) {
			double dx = aim.x - from.x;
			double dz = aim.z - from.z;
			double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
			double reach = Math.min(len + REND_OVERSHOOT, REND_MAX_LUNGE);
			double dirX = dx / len;
			double dirZ = dz / len;
			Vec3 end = from;
			double s = 0.5;
			while (s <= reach) {
				double y = from.y + (aim.y - from.y) * Math.min(1.0, s / len);
				Vec3 at = new Vec3(from.x + dirX * s, y, from.z + dirZ * s);
				if (blockedByUnbreakable(cx, at)) break;
				end = at;
				s += 0.5;
			}
			return end;
		}

		private void telegraph(BossContext cx, Vec3 from, boolean locked, int t) {
			if (t % 2 != 0) return;
			Vec3 to = lungeEnd(cx, from);
			Vec3 a = new Vec3(from.x, aim.y + 0.1, from.z);
			Vec3 b = new Vec3(to.x, aim.y + 0.1, to.z);
			double dist = a.distanceTo(b);
			int n = (int) Math.max(4.0, Math.min(30.0, dist * 1.2));
			double dx = b.x - a.x;
			double dz = b.z - a.z;
			double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
			double sx = -dz / len * REND_PATH_HALF_WIDTH;
			double sz = dx / len * REND_PATH_HALF_WIDTH;
			java.util.function.BiFunction<Vec3, Double, Vec3> shift = (p, k) ->
				new Vec3(p.x + sx * k, p.y, p.z + sz * k);
			List<Vec3> points = new ArrayList<>(BespokeFx.line(shift.apply(a, 1.0), shift.apply(b, 1.0), n));
			points.addAll(BespokeFx.line(shift.apply(a, -1.0), shift.apply(b, -1.0), n));
			points.addAll(BespokeFx.ring(b, REND_CRASH_RADIUS, 20, t * 0.2));
			BespokeFx.draw(cx.level(), BespokeFx.look(locked ? "minecraft:flame" : "minecraft:soul_fire_flame"), points);
		}

		private void strike(BossContext cx, Vec3 at, double radius, boolean crash, Vec3 source) {
			double height = cx.entity().getBbHeight();
			AABB box = new AABB(at.x - radius, at.y - 1.0, at.z - radius,
				at.x + radius, at.y + height, at.z + radius);
			for (Entity en : cx.level().getEntities((Entity) null, box, e -> e instanceof LivingEntity)) {
				LivingEntity e = (LivingEntity) en;
				if (!hits(cx, e)) continue;
				Vec3 pos = e.position();
				double d = Math.sqrt(Math.pow(pos.x - at.x, 2.0) + Math.pow(pos.z - at.z, 2.0));
				if (d > radius) continue;
				if (!crash) {
					if (hit.contains(e.getId())) continue;
					hit.add(e.getId());
				}
				float damage = crash ? crashAt(d) : lungeDamage;
				EquipmentSlot guard = guardSlot(e, source);
				if (guard != null) {
					blockHit(e, guard, damage);
					BossUtil.sound(cx.level(), "minecraft:item.shield.block", pos, 1.0f, 0.8f);
					continue;
				}
				if (hurtPhysical(cx, e, damage, cx.entity())) refund.pay(cx, e.getId());
			}
		}

		private void explodePush(BossContext cx, Vec3 at, float radius, float knockback) {
			explode(cx, at, radius, false, false, knockback);
		}

		private void breakPath(BossContext cx, Vec3 at) {
			double half = cx.entity().getBbWidth() / 2.0;
			double height = cx.entity().getBbHeight();
			AABB body = new AABB(at.x - half, at.y, at.z - half, at.x + half, at.y + height, at.z + half);
			double inset = 1.0 / 64.0;
			int x0 = (int) Math.floor(body.minX + inset);
			int x1 = (int) Math.floor(body.maxX - inset);
			int y0 = (int) Math.floor(body.minY + inset);
			int y1 = (int) Math.floor(body.maxY - inset);
			int z0 = (int) Math.floor(body.minZ + inset);
			int z1 = (int) Math.floor(body.maxZ - inset);
			for (int x = x0; x <= x1; x++) {
				for (int y = y0; y <= y1; y++) {
					for (int z = z0; z <= z1; z++) {
						BlockPos p = new BlockPos(x, y, z);
						if (!cx.level().isLoaded(p)) continue;
						BlockState state = cx.level().getBlockState(p);
						if (state.canBeReplaced()) continue;
						if (state.getDestroySpeed(cx.level(), p) < 0.0f) continue;
						if (keepsItems(state)) continue;
						cx.level().destroyBlock(p, false);
					}
				}
			}
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			int t = tick;
			if (step == 0) {
				double total = Math.max(1.0, windLeft + t);
				double p = Math.min(1.0, t / total);
				double dx = windFrom.x - aim.x;
				double dz = windFrom.z - aim.z;
				double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
				double awayX = dx / len;
				double awayZ = dz / len;
				Vec3 at = new Vec3(windFrom.x + awayX * REND_REAR_BACK * p,
					windFrom.y + REND_REAR_UP * p,
					windFrom.z + awayZ * REND_REAR_BACK * p);
				float yaw = (float) (Math.toDegrees(Math.atan2(-awayX, awayZ)) + 180.0);
				teleportBoss(cx.entity(), at, yaw, 0.0f);
				Vec3 eyes = cx.eyePosition();
				if (eyes != null) {
					BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame")
						.spread(0.6, 0.6, 0.6).speed(0.02).count(3), eyes);
				}
				boolean locked = windLeft <= REND_LOCK;
				if (!locked) {
					Vec3 target = aimAt(cx, focus, range * 1.5);
					if (target != null) aim = target;
				}
				if (windLeft == REND_LOCK) {
					BossUtil.sound(level, "minecraft:item.trident.riptide_1", at, 3.0f, 0.6f);
				}
				telegraph(cx, at, locked, t);
				if (windLeft <= 1) {
					Vec3 to = lungeEnd(cx, at);
					BossUtil.sound(level, "minecraft:entity.wither.shoot", at, 4.0f, 0.5f);
					BossUtil.sound(level, "minecraft:item.trident.riptide_3", at, 4.0f, 0.8f);
					hit.clear();
					lungeFrom = at;
					lungeTo = to;
					lungeT = 0;
					step = 1;
				} else {
					windLeft--;
				}
			} else {
				int ticks = lungeTicks(lungeFrom.distanceTo(lungeTo));
				double p = Math.min(1.0, (lungeT + 1) / (double) ticks);
				Vec3 at = new Vec3(lungeFrom.x + (lungeTo.x - lungeFrom.x) * p,
					lungeFrom.y + (lungeTo.y - lungeFrom.y) * p,
					lungeFrom.z + (lungeTo.z - lungeFrom.z) * p);
				cx.entity().teleportTo(at.x, at.y, at.z);
				breakPath(cx, at);
				BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame")
					.spread(0.8, 1.0, 0.8).speed(0.05).count(10), BespokeFx.up(at, 1.5));
				strike(cx, at, REND_PATH_HALF_WIDTH, false, lungeFrom);
				if (lungeT + 1 < ticks) {
					lungeT++;
				} else {
					explodePush(cx, at, (float) (REND_PATH_HALF_WIDTH + 1.0), 1.2f);
					if (more > 0) {
						more--;
						Vec3 target = aimAt(cx, focus, range * 1.5);
						if (target != null) aim = target;
						BossUtil.sound(level, "minecraft:entity.wither.ambient", at, 3.0f, 0.7f);
						int left = REND_WIND_UP_SECOND + (int) (rng.unit() * 6.0);
						windLeft = left;
						windFrom = at;
						step = 0;
						tick = 0;
					} else {
						Vec3 ground = at;
						explodePush(cx, BespokeFx.up(ground, 0.5), (float) REND_CRASH_RADIUS, 1.4f);
						strike(cx, ground, REND_CRASH_RADIUS, true, ground);
						BossUtil.sound(level, "minecraft:entity.generic.explode", ground, 4.0f, 0.6f);
						BossUtil.sound(level, "minecraft:entity.wither.break_block", ground, 3.0f, 0.5f);
						BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(1.5, 0.3, 1.5).speed(0.1).count(40),
							BespokeFx.up(ground, 0.5));
						BespokeFx.puff(level, BespokeFx.look("minecraft:explosion").spread(1.0, 0.2, 1.0).speed(0.0).count(3),
							BespokeFx.up(ground, 0.5));
						BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"),
							BespokeFx.ring(BespokeFx.up(ground, 0.2), REND_CRASH_RADIUS, 24, 0.0));
						return true;
					}
				}
			}
			return false;
		}
	}

	private static int lungeTicks(double length) {
		int v = (int) Math.ceil(length / REND_LUNGE_SPEED);
		return Math.max(REND_LUNGE, Math.min(REND_LUNGE_MAX_TICKS, v));
	}

	private static boolean keepsItems(BlockState state) {
		var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
		String name = id == null ? "" : id.toString();
		return name.contains("shulker_box") || name.equals("minecraft:chest")
			|| name.equals("minecraft:trapped_chest") || name.equals("minecraft:barrel")
			|| name.equals("minecraft:hopper") || name.equals("minecraft:dispenser")
			|| name.equals("minecraft:dropper") || name.equals("minecraft:furnace")
			|| name.equals("minecraft:blast_furnace") || name.equals("minecraft:smoker")
			|| name.equals("minecraft:brewing_stand") || name.equals("minecraft:beacon")
			|| name.equals("minecraft:lectern") || name.equals("minecraft:decorated_pot")
			|| name.equals("minecraft:flower_pot") || name.equals("minecraft:campfire")
			|| name.equals("minecraft:soul_campfire") || name.equals("minecraft:jukebox")
			|| name.equals("minecraft:chiseled_bookshelf") || name.equals("minecraft:crafter")
			|| name.equals("minecraft:ender_chest") || name.equals("minecraft:enchanting_table")
			|| name.equals("minecraft:anvil") || name.equals("minecraft:chipped_anvil")
			|| name.equals("minecraft:damaged_anvil") || name.equals("minecraft:grindstone")
			|| name.equals("minecraft:smithing_table") || name.equals("minecraft:cartography_table")
			|| name.equals("minecraft:loom") || name.equals("minecraft:stonecutter")
			|| name.equals("minecraft:fletching_table");
	}

	private static void teleportBoss(LivingEntity boss, Vec3 at, float yaw, float pitch) {
		boss.teleportTo(at.x, at.y, at.z);
		boss.setYRot(yaw);
		boss.setYHeadRot(yaw);
		boss.setXRot(pitch);
	}

	// ---- Soul Tether ----

	private static final int TETHER_CALL = 40;
	private static final double TETHER_RING_MIN = 6.0;
	private static final double TETHER_RING_MAX = 10.0;
	private static final int TETHER_SLOW_FALL_TICKS = 200;
	private static final double TETHER_LEASH = 48.0;
	private static final int TETHER_TRIES = 6;
	private static final double TETHER_HALF_WIDTH = 0.4;
	private static final double TETHER_HEIGHT = 2.5;
	private static final float SHIELD_SCALE = 2.5f;
	private static final double SHIELD_RADIUS = 5.0;
	private static final double SHIELD_SPEED = 0.15;
	private static final int GUARD_UP = 60;
	private static final int GUARD_CYCLE = 100;
	private static final int TETHER_HEAL_EVERY = 10;

	private final class TetherMove implements Move {
		final List<Vec3> spots = new ArrayList<>();
		final List<Integer> skeletons = new ArrayList<>();
		final List<int[]> guards = new ArrayList<>();
		final int[] shields = {-1, -1, -1};
		final float heal;
		int tick;

		TetherMove(BossContext cx, Rng rng) {
			int maxPlayers = count(cfg, "boss", "max_scaled_players", 6, 0, 1000);
			double skeletonsBase = ranged(cfg, "soul_tether", "skeletons", 5.0, 1.0, 64.0);
			double extraRate = ranged(cfg, "soul_tether", "extra_player_rate", 0.3, 0.0, 10.0);
			int maxSkeletons = count(cfg, "soul_tether", "max_skeletons", 16, 1, 64);
			int players = fighterEntities(cx, REACH).size();
			int counted = maxPlayers > 0 ? Math.min(players, maxPlayers) : players;
			counted = Math.max(1, counted);
			int wanted = (int) Math.max(1, Math.min(maxSkeletons,
				Math.floor(skeletonsBase * (1.0 + extraRate * (counted - 1)) + 0.5)));
			heal = (float) (ranged(cfg, "soul_tether", "heal_percent_per_second", 0.4, 0.0, 100.0) / 100.0);
			Vec3 center = cx.position();
			if (center == null) center = Vec3.ZERO;
			List<LivingEntity> fighters = fighterEntities(cx, REACH);
			double turn = rng.range(0.0, BespokeFx.TAU);
			for (int i = 0; i < wanted; i++) {
				Vec3 spot = null;
				for (int attempt = 0; attempt < TETHER_TRIES; attempt++) {
					double angle = turn + i * BespokeFx.TAU / wanted
						+ rng.range(-0.25, 0.25) + attempt * 0.7;
					double r = rng.range(TETHER_RING_MIN, TETHER_RING_MAX);
					spot = tetherGround(cx, center.x + r * Math.cos(angle), center.y,
						center.z + r * Math.sin(angle));
					if (spot != null) break;
				}
				if (spot == null && !fighters.isEmpty()) {
					LivingEntity near = fighters.get(i % fighters.size());
					Vec3 npos = near.position();
					double angle = rng.range(0.0, BespokeFx.TAU);
					spot = tetherGround(cx, npos.x + 2.0 * Math.cos(angle), npos.y,
						npos.z + 2.0 * Math.sin(angle));
					if (spot == null) spot = tetherGround(cx, npos.x, npos.y, npos.z);
				}
				if (spot != null) spots.add(spot);
			}
			Vec3 eyes = cx.eyePosition();
			if (eyes != null) {
				BossUtil.sound(cx.level(), "minecraft:entity.wither.spawn", eyes, 4.0f, 1.4f);
				BossUtil.sound(cx.level(), "minecraft:block.beacon.activate", eyes, 3.0f, 0.5f);
				BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:soul").spread(1.5, 1.5, 1.5).speed(0.1).count(50), eyes);
			}
		}

		private Vec3 tetherGround(BossContext cx, double x, double y, double z) {
			double gx = Math.floor(x) + 0.5;
			double gz = Math.floor(z) + 0.5;
			int top = (int) Math.floor(y) + 4;
			for (int down = 0; down <= 4 + 32; down++) {
				double feet = top - down;
				AABB body = new AABB(gx - TETHER_HALF_WIDTH, feet + 0.01, gz - TETHER_HALF_WIDTH,
					gx + TETHER_HALF_WIDTH, feet + TETHER_HEIGHT, gz + TETHER_HALF_WIDTH);
				AABB floor = new AABB(gx - 0.3, feet - 0.5, gz - 0.3,
					gx + 0.3, feet - 0.01, gz + 0.3);
				BlockPos pos = BlockPos.containing(gx, feet + 0.01, gz);
				if (!cx.level().isLoaded(pos)) return null;
				if (!BossUtil.hasCollisions(cx.level(), body) && BossUtil.hasCollisions(cx.level(), floor)) {
					return new Vec3(gx, feet, gz);
				}
			}
			return null;
		}

		@Override
		public boolean shields() {
			return true;
		}

		private void turnShields(BossContext cx, Vec3 eyes, int t) {
			for (int i = 0; i < shields.length; i++) {
				double angle = t * SHIELD_SPEED + i * BespokeFx.TAU / 3.0;
				Vec3 at = new Vec3(eyes.x + SHIELD_RADIUS * Math.cos(angle),
					eyes.y - 0.5 + Math.sin(t * 0.1 + i * 2.0) * 0.3,
					eyes.z + SHIELD_RADIUS * Math.sin(angle));
				float yaw = (float) (Math.toDegrees(angle) + 90.0);
				Entity entity = shields[i] >= 0 ? cx.level().getEntity(shields[i]) : null;
				if (entity != null) {
					moveDisplay(entity, at, yaw, 0.0f);
				} else if (shields[i] < 0) {
					CompoundTag nbt = itemDisplayNbt("minecraft:shield", SHIELD_SCALE, ITEM_GLOW, 2,
						identityQuat(), 0.0f, 0.0f, 0.0f, "black");
					Entity spawned = summonDisplay(cx.level(), "minecraft:item_display", at, yaw, 0.0f, nbt);
					if (spawned != null) shields[i] = spawned.getId();
				}
			}
		}

		private void dropShields(BossContext cx) {
			for (int i = 0; i < shields.length; i++) {
				if (shields[i] >= 0) {
					Entity e = cx.level().getEntity(shields[i]);
					if (e != null) Fx.discardHelper(cx.level(), e);
					shields[i] = -1;
				}
			}
		}

		private void summon(BossContext cx) {
			for (Vec3 at : spots) {
				CompoundTag nbt = skeletonNbt();
				Entity summoned = Fx.summonHelper(cx.level(), "minecraft:wither_skeleton", at, nbt);
				if (summoned != null) {
					int n = Math.max(1, spots.size());
					int offset = skeletons.size() * GUARD_CYCLE / n;
					guards.add(new int[] {summoned.getId(), offset});
					skeletons.add(summoned.getId());
				}
				BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:soul_fire_flame")
					.spread(0.4, 1.0, 0.4).speed(0.05).count(25), BespokeFx.up(at, 1.0));
				BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:large_smoke")
					.spread(0.5, 0.5, 0.5).speed(0.02).count(8), at);
				BossUtil.sound(cx.level(), "minecraft:entity.wither_skeleton.ambient", at, 2.5f, 0.7f);
			}
			if (!spots.isEmpty()) {
				BossUtil.sound(cx.level(), "minecraft:particle.soul_escape", spots.get(0), 3.0f, 0.6f);
			}
		}

		private void guard(BossContext cx, int t) {
			guards.removeIf(g -> !skeletons.contains(g[0]));
			for (int[] g : new ArrayList<>(guards)) {
				int id = g[0];
				int offset = g[1];
				int at = ((t - TETHER_CALL + offset) % GUARD_CYCLE + GUARD_CYCLE) % GUARD_CYCLE;
				if (at != 0 && at != GUARD_UP) continue;
				Entity en = cx.level().getEntity(id);
				if (!(en instanceof LivingEntity living)) continue;
				Vec3 pos = en.position();
				if (at == 0) {
					living.startUsingItem(InteractionHand.OFF_HAND);
					BossUtil.sound(cx.level(), "minecraft:item.armor.equip_generic", pos, 1.0f, 0.7f);
				} else {
					living.releaseUsingItem();
				}
			}
		}

		private List<Vec3> standing(BossContext cx) {
			Vec3 from = cx.position();
			if (from == null) from = Vec3.ZERO;
			List<Vec3> chests = new ArrayList<>();
			List<Integer> gone = new ArrayList<>();
			for (int id : skeletons) {
				Entity en = cx.level().getEntity(id);
				LivingEntity le = en instanceof LivingEntity ? (LivingEntity) en : null;
				if (le != null && isAliveLiving(le)) {
					Vec3 at = le.position();
					if (at.distanceTo(from) <= TETHER_LEASH) {
						chests.add(BespokeFx.up(at, 1.4));
						continue;
					}
				}
				gone.add(id);
			}
			for (int id : gone) {
				skeletons.remove(Integer.valueOf(id));
				Entity en = cx.level().getEntity(id);
				if (en != null) Fx.discardHelper(cx.level(), en);
			}
			return chests;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			int t = tick;
			tick++;
			Vec3 eyes = cx.eyePosition();
			if (eyes == null) return true;
			turnShields(cx, eyes, t);
			if (t % 2 == 0) {
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul"), BespokeFx.ring(eyes, 2.2, 12, t * 0.25));
			}
			if (t < TETHER_CALL) {
				for (Vec3 at : spots) {
					BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame")
						.spread(0.2, 0.0, 0.2).speed(0.02).count(2), BespokeFx.up(at, 0.2));
					if (t % 4 == 0) {
						BespokeFx.draw(level, BespokeFx.look("minecraft:soul"),
							BespokeFx.line(at, BespokeFx.up(at, 3.0), 6));
					}
				}
				return false;
			}
			if (t == TETHER_CALL) summon(cx);
			List<Vec3> chests = standing(cx);
			guard(cx, t);
			if (chests.isEmpty()) {
				dropShields(cx);
				BossUtil.sound(level, "minecraft:block.glass.break", eyes, 4.0f, 0.5f);
				BossUtil.sound(level, "minecraft:entity.wither.hurt", eyes, 4.0f, 0.6f);
				BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(1.2, 1.2, 1.2).speed(0.25).count(60), eyes);
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), BespokeFx.ring(eyes, 3.0, 24, 0.0));
				return true;
			}
			double pulse = (t % TETHER_HEAL_EVERY) / (double) TETHER_HEAL_EVERY;
			for (Vec3 chest : chests) {
				int n = (int) Math.max(5.0, Math.min(24.0, chest.distanceTo(eyes) * 0.8));
				if (t % 3 == 0) {
					BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"),
						BespokeFx.line(chest, eyes, n));
				}
				Vec3 at = new Vec3(chest.x + (eyes.x - chest.x) * pulse,
					chest.y + (eyes.y - chest.y) * pulse,
					chest.z + (eyes.z - chest.z) * pulse);
				BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(0.1, 0.1, 0.1).speed(0.0).count(2), at);
			}
			if (t % TETHER_HEAL_EVERY == 0 && heal > 0.0f) {
				LivingEntity boss = cx.entity();
				float health = boss.getHealth();
				float max = boss.getMaxHealth();
				float gain = max * heal * chests.size() * TETHER_HEAL_EVERY / 20.0f;
				boss.setHealth(Math.min(max, health + gain));
				BespokeFx.puff(level, BespokeFx.look("minecraft:sculk_soul").spread(0.6, 0.6, 0.6).speed(0.02).count(3), eyes);
			}
			return false;
		}

		@Override
		public void cleanUp(BossContext cx) {
			for (int id : new ArrayList<>(skeletons)) {
				Entity en = cx.level().getEntity(id);
				if (en != null) Fx.discardHelper(cx.level(), en);
			}
			skeletons.clear();
			guards.clear();
			dropShields(cx);
		}
	}

	private static CompoundTag skeletonNbt() {
		CompoundTag nbt = new CompoundTag();
		nbt.put("Tags", tagList(Fx.FX_TAG));
		nbt.putByte("Glowing", (byte) 1);
		nbt.putByte("PersistenceRequired", (byte) 1);
		CompoundTag equipment = new CompoundTag();
		CompoundTag weapon = new CompoundTag();
		weapon.putString("id", "minecraft:diamond_axe");
		weapon.putInt("count", 1);
		equipment.put("mainhand", weapon);
		CompoundTag shield = new CompoundTag();
		shield.putString("id", "minecraft:shield");
		shield.putInt("count", 1);
		CompoundTag comps = new CompoundTag();
		comps.putString("minecraft:base_color", "black");
		shield.put("components", comps);
		equipment.put("offhand", shield);
		nbt.put("equipment", equipment);
		CompoundTag effect = new CompoundTag();
		effect.putString("id", "minecraft:slow_falling");
		effect.putInt("duration", TETHER_SLOW_FALL_TICKS);
		effect.putByte("show_particles", (byte) 0);
		ListTag effects = new ListTag();
		effects.add(effect);
		nbt.put("active_effects", effects);
		return nbt;
	}

	// ---- Soul Rift ----

	private static final int RIFT_TEAR = 40;
	private static final double RIFT_HEIGHT = 4.5;
	private static final double RIFT_HALF_WIDTH = 1.1;
	private static final double RIFT_ANCHOR_RING = 5.5;
	private static final double RIFT_ORBIT_SPEED = 0.025;
	private static final double RIFT_BOB = 0.3;
	private static final double RIFT_ANCHOR_UP = 1.3;
	private static final double RIFT_HITBOX_W = 1.2;
	private static final double RIFT_HITBOX_H = 1.9;
	private static final float RIFT_STAR_SCALE = 1.3f;
	private static final float RIFT_STAR_SPIN = 14.0f;

	private static final class RiftAnchor {
		double angle;
		Vec3 at;
		int starId = -1;
		boolean glowing;
		int hitboxId = -1;
		boolean bound;
	}

	private static Vec3 anchorOrbit(Vec3 at, double angle, int t) {
		double a = angle + t * RIFT_ORBIT_SPEED;
		return new Vec3(at.x + Math.cos(a) * RIFT_ANCHOR_RING,
			at.y + RIFT_ANCHOR_UP + RIFT_BOB * Math.sin(t * 0.08 + angle),
			at.z + Math.sin(a) * RIFT_ANCHOR_RING);
	}

	private final class RiftMove {
		static final int OPEN = 0;
		static final int SEALED = 1;
		static final int SATED = 2;

		final int anchorsCount;
		final int firstWave;
		final int perWave;
		final int extraPerPlayer;
		final int maxMobs;
		final int waveTicks;
		final int stunTicks;
		final Vec3 at;
		final double[] axis;
		final List<RiftAnchor> anchors = new ArrayList<>();
		final List<Integer> order = new ArrayList<>();
		final List<Integer> mobs = new ArrayList<>();
		int bound;
		int tick;
		int waveIn;
		final int players;

		RiftMove(Vec3 at, double[] axis, List<RiftAnchor> anchors, List<Integer> order, int players,
				int anchorsCount, int firstWave, int perWave, int extraPerPlayer, int maxMobs,
				int waveTicks, int stunTicks) {
			this.at = at;
			this.axis = axis;
			this.anchors.addAll(anchors);
			this.order.addAll(order);
			this.players = players;
			this.anchorsCount = anchorsCount;
			this.firstWave = firstWave;
			this.perWave = perWave;
			this.extraPerPlayer = extraPerPlayer;
			this.maxMobs = maxMobs;
			this.waveTicks = waveTicks;
			this.stunTicks = stunTicks;
		}

		private Vec3 middle() {
			return BespokeFx.up(at, RIFT_HEIGHT / 2.0 + 0.3);
		}

		private void sound(BossContext cx, int t) {
			ServerLevel level = cx.level();
			Vec3 m = middle();
			if (t == 0) {
				BossUtil.sound(level, "minecraft:block.portal.trigger", m, 4.0f, 0.5f);
				BossUtil.sound(level, "minecraft:entity.warden.dig", m, 4.0f, 0.6f);
			} else if (t == 12) {
				BossUtil.sound(level, "minecraft:block.sculk_shrieker.shriek", m, 3.0f, 0.5f);
			} else if (t == 24) {
				BossUtil.sound(level, "minecraft:entity.warden.dig", m, 4.0f, 0.5f);
			} else if (t == RIFT_TEAR) {
				BossUtil.sound(level, "minecraft:entity.lightning_bolt.thunder", m, 5.0f, 0.5f);
				BossUtil.sound(level, "minecraft:block.end_portal.spawn", m, 5.0f, 0.6f);
				BossUtil.sound(level, "minecraft:entity.warden.roar", m, 4.0f, 0.5f);
				BossUtil.sound(level, "minecraft:entity.ender_dragon.growl", m, 4.0f, 0.5f);
			} else if (t > RIFT_TEAR && (t - RIFT_TEAR) % 80 == 0) {
				BossUtil.sound(level, "minecraft:block.portal.ambient", m, 3.0f, 0.5f);
				BossUtil.sound(level, "minecraft:block.respawn_anchor.ambient", m, 3.0f, 0.5f);
			}
		}

		private void draw(BossContext cx, double grow, int t) {
			ServerLevel level = cx.level();
			double ax = axis[0];
			double az = axis[1];
			double tall = RIFT_HEIGHT * Math.max(0.2, grow);
			int steps = 20;
			List<Vec3> edges = new ArrayList<>(steps * 2 + 2);
			List<Vec3> inner = new ArrayList<>(steps * 2 + 2);
			for (int k = 0; k <= steps; k++) {
				double f = k / (double) steps;
				double w = RIFT_HALF_WIDTH * Math.sin(f * Math.PI) * grow;
				double y = at.y + 0.3 + f * tall;
				edges.add(new Vec3(at.x + ax * w, y, at.z + az * w));
				edges.add(new Vec3(at.x - ax * w, y, at.z - az * w));
				double v = w * 0.6;
				inner.add(new Vec3(at.x + ax * v, y, at.z + az * v));
				inner.add(new Vec3(at.x - ax * v, y, at.z - az * v));
			}
			BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), edges);
			if (t % 2 == 0) BespokeFx.draw(level, BespokeFx.look("minecraft:sculk_soul"), inner);
			int rows = 8;
			for (int k = 0; k < rows; k++) {
				double f = (k + 0.5) / rows;
				double w = RIFT_HALF_WIDTH * Math.sin(f * Math.PI) * grow * 0.5;
				Vec3 rAt = BespokeFx.up(at, 0.3 + f * tall);
				double sx = w * Math.abs(ax) + 0.05;
				double sz = w * Math.abs(az) + 0.05;
				BespokeFx.puff(level, BespokeFx.look("minecraft:reverse_portal").spread(sx, 0.2, sz).speed(0.02).count(5), rAt);
			}
			Vec3 mid = BespokeFx.up(at, 0.3 + tall / 2.0);
			BespokeFx.puff(level, BespokeFx.look("minecraft:large_smoke").spread(0.15, tall * 0.25, 0.15).speed(0.0).count(3), mid);
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul").spread(0.3, tall * 0.3, 0.3).speed(0.02).count(2), mid);
			if (t % 4 == 0) {
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"),
					BespokeFx.ring(BespokeFx.up(at, 0.1), 1.8 * grow, 16, t * 0.05));
				BespokeFx.puff(level, BespokeFx.look("minecraft:large_smoke").spread(0.8, 0.05, 0.8).speed(0.01).count(4),
					BespokeFx.up(at, 0.2));
			}
			for (RiftAnchor anchor : anchors) {
				if (!anchor.bound) continue;
				BespokeFx.draw(level, BespokeFx.look("minecraft:soul_fire_flame"), BespokeFx.line(anchor.at, mid, 12));
			}
		}

		private void floatAnchors(BossContext cx, int t) {
			float yaw = (t / 2) * RIFT_STAR_SPIN % 360.0f;
			for (RiftAnchor anchor : anchors) {
				anchor.at = anchorOrbit(at, anchor.angle, t);
				Entity star = anchor.starId >= 0 ? cx.level().getEntity(anchor.starId) : null;
				if (star != null) moveDisplay(star, anchor.at, yaw, 0.0f);
				Entity hitbox = anchor.hitboxId >= 0 ? cx.level().getEntity(anchor.hitboxId) : null;
				if (hitbox != null) moveDisplay(hitbox, BespokeFx.up(anchor.at, -RIFT_HITBOX_H / 2.0), null, null);
				if (anchor.glowing && t % 6 == 0) {
					BespokeFx.puff(cx.level(), BespokeFx.look("minecraft:soul_fire_flame")
						.spread(0.25, 0.25, 0.25).speed(0.02).count(4), anchor.at);
				}
			}
		}

		private CompoundTag starNbt(boolean glow) {
			CompoundTag nbt = itemDisplayNbt("minecraft:nether_star", RIFT_STAR_SCALE, ITEM_GLOW, 2,
				identityQuat(), 0.0f, 0.0f, 0.0f, null);
			if (!glow) nbt.putBoolean("Glowing", false);
			return nbt;
		}

		private void dress(BossContext cx) {
			Integer next = bound < order.size() ? order.get(bound) : null;
			for (int index = 0; index < anchors.size(); index++) {
				RiftAnchor anchor = anchors.get(index);
				boolean glow = next != null && next == index;
				if (anchor.starId >= 0 && anchor.glowing == glow) continue;
				if (anchor.starId >= 0) {
					Entity old = cx.level().getEntity(anchor.starId);
					if (old != null) Fx.discardHelper(cx.level(), old);
					anchor.starId = -1;
				}
				Entity star = summonDisplay(cx.level(), "minecraft:item_display", anchor.at, 0.0f, 0.0f, starNbt(glow));
				anchor.starId = star == null ? -1 : star.getId();
				anchor.glowing = glow;
			}
		}

		private void raiseAnchors(BossContext cx) {
			ServerLevel level = cx.level();
			for (RiftAnchor anchor : anchors) {
				CompoundTag nbt = new CompoundTag();
				nbt.putFloat("width", (float) RIFT_HITBOX_W);
				nbt.putFloat("height", (float) RIFT_HITBOX_H);
				nbt.putByte("response", (byte) 1);
				nbt.put("Tags", tagList(Fx.FX_TAG));
				Vec3 foot = BespokeFx.up(anchor.at, -RIFT_HITBOX_H / 2.0);
				Entity hit = Fx.summonHelper(level, "minecraft:interaction", foot, nbt);
				anchor.hitboxId = hit == null ? -1 : hit.getId();
				if (hit != null) Strikes.watch(hit.getId());
				BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame").spread(0.3, 0.8, 0.3).speed(0.04).count(20),
					anchor.at);
				BossUtil.sound(level, "minecraft:block.respawn_anchor.charge", anchor.at, 2.0f, 0.6f);
			}
			dress(cx);
		}

		private void wave(BossContext cx, Rng rng, int count) {
			ServerLevel level = cx.level();
			int cap = maxMobs + extraPerPlayer * (players - 1);
			int room = Math.max(0, cap - mobs.size());
			int spawnCount = Math.min(count, room);
			if (spawnCount == 0) return;
			String[][] kinds = {
				{"minecraft:zombie", "minecraft:iron_sword"},
				{"minecraft:zombie_villager", null},
				{"minecraft:husk", "minecraft:stone_axe"},
				{"minecraft:skeleton", "minecraft:bow"}
			};
			double[] weights = {0.3, 0.25, 0.2, 0.25};
			for (int n = 0; n < spawnCount; n++) {
				double pick = rng.unit();
				int kind = 0;
				for (int i = 0; i < weights.length; i++) {
					pick -= weights[i];
					if (pick < 0.0) {
						kind = i;
						break;
					}
				}
				String[] chosen = kinds[kind];
				CompoundTag nbt = new CompoundTag();
				nbt.put("Tags", tagList(Fx.FX_TAG));
				nbt.putByte("PersistenceRequired", (byte) 1);
				nbt.putByte("IsBaby", (byte) 0);
				CompoundTag effect = new CompoundTag();
				effect.putString("id", "minecraft:fire_resistance");
				effect.putInt("duration", -1);
				effect.putByte("show_particles", (byte) 0);
				ListTag effects = new ListTag();
				effects.add(effect);
				nbt.put("active_effects", effects);
				if (chosen[1] != null) {
					CompoundTag equipment = new CompoundTag();
					CompoundTag weapon = new CompoundTag();
					weapon.putString("id", chosen[1]);
					weapon.putInt("count", 1);
					equipment.put("mainhand", weapon);
					nbt.put("equipment", equipment);
				}
				double side = rng.range(-1.0, 1.0);
				Vec3 pos = new Vec3(at.x + axis[1] * side, at.y, at.z - axis[0] * side);
				Entity summoned = Fx.summonHelper(level, chosen[0], pos, nbt);
				if (summoned != null) mobs.add(summoned.getId());
				BespokeFx.puff(level, BespokeFx.look("minecraft:reverse_portal").spread(0.4, 0.9, 0.4).speed(0.3).count(25),
					BespokeFx.up(pos, 1.0));
			}
			BossUtil.sound(level, "minecraft:entity.evoker.prepare_summon", middle(), 3.0f, 0.6f);
		}

		private void hunt(BossContext cx) {
			ServerLevel level = cx.level();
			List<LivingEntity> players = fighterEntities(cx, 64.0);
			for (int id : new ArrayList<>(mobs)) {
				Entity en = level.getEntity(id);
				if (!(en instanceof Mob mob)) continue;
				Vec3 at = en.position();
				LivingEntity nearest = null;
				double best = Double.MAX_VALUE;
				for (LivingEntity p : players) {
					double d = p.position().distanceTo(at);
					if (d < best) {
						best = d;
						nearest = p;
					}
				}
				if (nearest != null) mob.setTarget(nearest);
			}
			Vec3 from = cx.position();
			if (from == null) return;
			LivingEntity prey = null;
			double best = Double.MAX_VALUE;
			for (int id : mobs) {
				Entity en = level.getEntity(id);
				if (!(en instanceof LivingEntity le) || !isAliveLiving(le)) continue;
				double d = le.position().distanceTo(from);
				if (d < best) {
					best = d;
					prey = le;
				}
			}
			if (prey == null) {
				AABB box = new AABB(from.x - 32.0, from.y - 32.0, from.z - 32.0,
					from.x + 32.0, from.y + 32.0, from.z + 32.0);
				for (Entity en : level.getEntities((Entity) null, box, e -> e instanceof Mob)) {
					if (en == cx.entity() || Fx.isHelper(en.getId())) continue;
					if (!(en instanceof LivingEntity le) || !isAliveLiving(le)) continue;
					double d = le.position().distanceTo(from);
					if (d < best) {
						best = d;
						prey = le;
					}
				}
			}
			if (prey != null && cx.entity() instanceof Mob wither) wither.setTarget(prey);
		}

		private void bind(BossContext cx, int index) {
			RiftAnchor anchor = anchors.get(index);
			anchor.bound = true;
			bound++;
			dress(cx);
			ServerLevel level = cx.level();
			BespokeFx.draw(level, BespokeFx.look("minecraft:sculk_soul"), BespokeFx.line(anchor.at, middle(), 20));
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame").spread(0.4, 0.4, 0.4).speed(0.1).count(25),
				anchor.at);
			BossUtil.sound(level, "minecraft:block.end_portal_frame.fill", anchor.at, 3.0f, 0.6f);
			BossUtil.sound(level, "minecraft:block.beacon.power_select", anchor.at, 2.5f, 0.5f);
		}

		private void miss(BossContext cx, Rng rng, int index) {
			for (RiftAnchor anchor : anchors) anchor.bound = false;
			bound = 0;
			ServerLevel level = cx.level();
			RiftAnchor anchor = anchors.get(index);
			BespokeFx.puff(level, BespokeFx.look("minecraft:large_smoke").spread(0.4, 0.4, 0.4).speed(0.05).count(20), anchor.at);
			BossUtil.sound(level, "minecraft:block.beacon.deactivate", anchor.at, 3.0f, 0.5f);
			BossUtil.sound(level, "minecraft:entity.elder_guardian.curse", middle(), 2.0f, 0.7f);
			wave(cx, rng, 1);
			dress(cx);
		}

		private void seal(BossContext cx) {
			ServerLevel level = cx.level();
			Vec3 m = middle();
			for (int id : mobs) {
				Entity en = level.getEntity(id);
				if (en != null) {
					BespokeFx.draw(level, BespokeFx.look("minecraft:sculk_soul"),
						BespokeFx.line(BespokeFx.up(en.position(), 1.0), m, 12));
				}
			}
			BespokeFx.puff(level, BespokeFx.look("minecraft:soul_fire_flame").spread(0.8, 1.5, 0.8).speed(0.25).count(80), m);
			BespokeFx.puff(level, BespokeFx.look("minecraft:reverse_portal").spread(0.5, 1.5, 0.5).speed(1.0).count(80), m);
			BespokeFx.puff(level, BespokeFx.look("minecraft:explosion").spread(0.5, 0.5, 0.5).speed(0.0).count(4), m);
			BossUtil.sound(level, "minecraft:block.respawn_anchor.deplete", m, 4.0f, 0.5f);
			BossUtil.sound(level, "minecraft:entity.warden.sonic_boom", m, 4.0f, 0.6f);
			BossUtil.sound(level, "minecraft:block.end_portal.spawn", m, 3.0f, 0.7f);
			explode(cx, m, 5.0f, false, false, 1.2f);
			cleanUp(cx);
		}

		private int readHits(BossContext cx, Rng rng) {
			for (int index = 0; index < anchors.size(); index++) {
				RiftAnchor anchor = anchors.get(index);
				if (anchor.hitboxId < 0) continue;
				if (!Strikes.take(anchor.hitboxId)) continue;
				if (anchor.bound) continue;
				if (bound < order.size() && order.get(bound) == index) {
					bind(cx, index);
					if (bound >= order.size()) {
						seal(cx);
						return SEALED;
					}
				} else {
					miss(cx, rng, index);
				}
			}
			return OPEN;
		}

		int tick(BossContext cx, Rng rng) {
			int t = tick;
			tick++;
			double grow = Math.min(1.0, t / (double) RIFT_TEAR);
			draw(cx, grow, t);
			sound(cx, t);
			if (t < RIFT_TEAR) return OPEN;
			if (t == RIFT_TEAR) {
				raiseAnchors(cx);
				wave(cx, rng, firstWave);
				waveIn = waveTicks;
			}
			if (cx.healthFraction() >= 1.0f) {
				seal(cx);
				return SATED;
			}
			mobs.removeIf(id -> {
				Entity en = cx.level().getEntity(id);
				return !(en instanceof LivingEntity le) || !isAliveLiving(le);
			});
			if (mobs.isEmpty()) waveIn = Math.min(waveIn, 60);
			waveIn--;
			if (waveIn <= 0) {
				wave(cx, rng, perWave + extraPerPlayer * (players - 1));
				waveIn = waveTicks;
			}
			if (t % 10 == 0) hunt(cx);
			if (t % 2 == 0) floatAnchors(cx, t);
			if (t % 2 == 0) {
				int out = readHits(cx, rng);
				if (out != OPEN) return out;
			}
			return OPEN;
		}

		void cleanUp(BossContext cx) {
			ServerLevel level = cx.level();
			for (RiftAnchor anchor : anchors) {
				if (anchor.hitboxId >= 0) {
					Strikes.forget(anchor.hitboxId);
					Entity hb = level.getEntity(anchor.hitboxId);
					if (hb != null) Fx.discardHelper(level, hb);
					anchor.hitboxId = -1;
				}
				if (anchor.starId >= 0) {
					Entity star = level.getEntity(anchor.starId);
					if (star != null) Fx.discardHelper(level, star);
					anchor.starId = -1;
				}
			}
			for (int id : new ArrayList<>(mobs)) {
				Entity en = level.getEntity(id);
				if (en != null) Fx.discardHelper(level, en);
			}
			mobs.clear();
		}
	}

	private RiftMove startRift(BossContext cx, int players) {
		ServerLevel level = cx.level();
		Vec3 from = cx.position();
		if (from == null) return null;
		Vec3 at = null;
		for (int attempt = 0; attempt < 8 && at == null; attempt++) {
			double angle = rng.range(0.0, BespokeFx.TAU);
			double d = rng.range(5.0, 8.0);
			Vec3 spot = new Vec3(from.x + Math.cos(angle) * d, from.y, from.z + Math.sin(angle) * d);
			at = BossUtil.groundBelow(level, spot, 6.0, 32.0);
		}
		if (at == null) at = BossUtil.groundBelow(level, from, 2.0, 48.0);
		if (at == null) return null;
		int anchorsCount = count(cfg, "soul_rift", "anchors", 3, 2, 6);
		int firstWave = count(cfg, "soul_rift", "first_wave", 2, 0, 32);
		int perWave = count(cfg, "soul_rift", "mobs_per_wave", 1, 0, 32);
		int extraPerPlayer = count(cfg, "soul_rift", "extra_mobs_per_player", 1, 0, 32);
		int waveTicks = (int) (ranged(cfg, "soul_rift", "wave_seconds", 7.5, 1.0, 600.0) * 20.0);
		int maxMobs = count(cfg, "soul_rift", "max_mobs", 4, 1, 64);
		int stunTicks = (int) (ranged(cfg, "soul_rift", "stun_seconds", 4.0, 0.0, 60.0) * 20.0);
		double turn = rng.range(0.0, BespokeFx.TAU);
		List<RiftAnchor> anchors = new ArrayList<>();
		for (int k = 0; k < anchorsCount; k++) {
			RiftAnchor a = new RiftAnchor();
			a.angle = turn + k * BespokeFx.TAU / anchorsCount;
			a.at = anchorOrbit(at, a.angle, 0);
			anchors.add(a);
		}
		List<Integer> order = new ArrayList<>();
		for (int i = 0; i < anchorsCount; i++) order.add(i);
		for (int i = anchorsCount - 1; i >= 1; i--) {
			int j = (int) (rng.unit() * (i + 1));
			j = Math.min(j, i);
			int tmp = order.get(i);
			order.set(i, order.get(j));
			order.set(j, tmp);
		}
		double axisAngle = rng.range(0.0, BespokeFx.TAU);
		double[] axis = {Math.cos(axisAngle), Math.sin(axisAngle)};
		return new RiftMove(at, axis, anchors, order, Math.max(1, players), anchorsCount,
			firstWave, perWave, extraPerPlayer, maxMobs, waveTicks, stunTicks);
	}

	// ---- explosion helper ----

	private static void explode(BossContext cx, Vec3 at, float radius, boolean damageEntities,
			boolean breakBlocks, float knockback) {
		ServerLevel level = cx.level();
		ExplosionDamageCalculator calc = new ExplosionDamageCalculator() {
			@Override
			public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
				return damageEntities;
			}

			@Override
			public float getKnockbackMultiplier(Entity entity) {
				return knockback;
			}

			@Override
			public boolean shouldBlockExplode(Explosion explosion, net.minecraft.world.level.BlockGetter reader,
					BlockPos pos, BlockState state, float power) {
				return breakBlocks;
			}
		};
		try {
			level.explode(cx.entity(), null, calc, at.x, at.y, at.z, radius, false,
				breakBlocks ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
		} catch (Throwable ignored) {
		}
	}
}
