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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Ancient Guardian: exact port of {@code rust/src/bosses/elder_guardian/**} + common::mob brain. */
public final class ElderGuardianBoss implements BossBrain {
	private static final String NAME = "elder_guardian";
	private static final double REACH = 40.0;
	private static final String VOICE = "minecraft:entity.elder_guardian.ambient";
	private static final int FIRST_COOLDOWN = 45;
	private static final int LOCK = 8;
	private static final int ABYSS = 0x2E9BFF;
	private static final int CURSE = 0xC36BFF;
	private static final int GLINT = 0x9FE8FF;
	private static final Look AIM = BespokeFx.dust(ABYSS, 1.5f);
	private static final Look LOCKED = BespokeFx.dust(CURSE, 1.8f);

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "Ancient Guardian", "blue", 25.0, null,
			"The deep still calls|You have broken my body, but the deep still needs a keeper.",
			"", "", "dark_aqua", 5.6,
			"I have guarded these drowned halls since long before you came."),
		new Phases.PhaseSpec("phase_2", "Ancient Guardian", "red", 75.0, 5.0,
			"My watch is over, and the drowned halls can finally rest.",
			"The Deep Rises", "The ancient guardian returns", "dark_blue", 5.6,
			"I took the Rift's power to keep this watch, and I will keep it."));

	private static final Note[] ARRIVE_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient", 0.5f, 4.5f),
		BespokeFx.hit(0, "block.conduit.activate", 0.55f, 3.5f),
		BespokeFx.roll(4, "entity.elder_guardian.curse", 0.6f, 3.0f, 3, 6, 0.05f),
		BespokeFx.hit(28, "entity.elder_guardian.ambient_land", 0.6f, 4.0f));
	private static final Note[] TURN_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.curse", 0.5f, 5.0f),
		BespokeFx.roll(0, "block.respawn_anchor.charge", 0.5f, 3.5f, 6, 7, 0.09f),
		BespokeFx.roll(6, "block.bubble_column.whirlpool_inside", 0.55f, 3.5f, 4, 8, 0.06f),
		BespokeFx.hit(44, "entity.elder_guardian.ambient_land", 0.45f, 5.0f),
		BespokeFx.hit(46, "entity.elder_guardian.curse", 0.5f, 4.5f));
	private static final Note[] DEATH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.death", 0.5f, 5.0f),
		BespokeFx.hit(0, "block.conduit.deactivate", 0.55f, 4.0f),
		BespokeFx.roll(4, "entity.elder_guardian.ambient", 0.55f, 3.0f, 4, 6, -0.06f),
		BespokeFx.hit(28, "block.glass.break", 0.8f, 3.0f));
	private static final Note[] OPEN_CURSE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.curse", 0.55f, 4.5f),
		BespokeFx.hit(0, "block.conduit.activate", 0.6f, 3.5f),
		BespokeFx.roll(4, "block.bubble_column.upwards_inside", 0.6f, 3.0f, 3, 6, 0.05f));
	private static final Note[] PULSE_CURSE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient", 0.7f, 3.5f),
		BespokeFx.hit(0, "block.conduit.ambient", 0.8f, 3.0f));
	private static final Note[] LIFT_CURSE = BespokeFx.score(
		BespokeFx.hit(0, "block.beacon.deactivate", 0.7f, 4.5f),
		BespokeFx.hit(0, "entity.elder_guardian.hurt", 0.6f, 4.0f),
		BespokeFx.hit(2, "block.glass.break", 0.7f, 3.5f));
	private static final Note[] FADE_CURSE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.curse", 0.7f, 3.5f),
		BespokeFx.hit(0, "block.conduit.deactivate", 0.7f, 3.0f),
		BespokeFx.roll(2, "block.bubble_column.upwards_inside", 0.7f, 3.0f, 3, 5, 0.06f));
	private static final Note[] OPEN_CROSS = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient", 0.7f, 4.5f),
		BespokeFx.hit(0, "block.conduit.activate", 0.9f, 3.0f),
		BespokeFx.roll(6, "entity.guardian.ambient", 0.8f, 3.0f, 2, 6, 0.06f));
	private static final Note[] FIRE_CROSS = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient_land", 0.6f, 5.0f),
		BespokeFx.hit(0, "block.conduit.attack.target", 0.8f, 4.0f),
		BespokeFx.hit(1, "entity.generic.explode", 0.85f, 3.0f));
	private static final Note[] OPEN_PUSH = BespokeFx.score(
		BespokeFx.hit(0, "entity.guardian.ambient", 0.6f, 4.5f),
		BespokeFx.hit(0, "block.bubble_column.upwards_inside", 0.8f, 3.0f),
		BespokeFx.roll(4, "entity.elder_guardian.ambient", 0.6f, 3.0f, 2, 6, 0.06f));
	private static final Note[] PUSH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.generic.splash", 0.6f, 5.0f),
		BespokeFx.hit(0, "entity.guardian.attack", 0.8f, 4.0f),
		BespokeFx.hit(1, "block.conduit.attack.target", 0.8f, 3.5f));
	private static final Note[] OPEN_PRESSURE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient_land", 0.6f, 3.8f),
		BespokeFx.hit(0, "block.bubble_column.whirlpool_inside", 0.55f, 3.5f),
		BespokeFx.roll(4, "item.goat_horn.sound.4", 0.6f, 3.0f, 2, 8, 0.05f));
	private static final Note[] CRUSH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.hurt", 0.55f, 4.5f),
		BespokeFx.hit(0, "entity.generic.splash", 0.9f, 3.0f),
		BespokeFx.hit(1, "block.conduit.deactivate", 0.6f, 3.5f),
		BespokeFx.hit(2, "entity.player.attack.sweep", 0.8f, 3.0f));
	private static final Note[] OPEN_WHIRL = BespokeFx.score(
		BespokeFx.hit(0, "block.bubble_column.whirlpool_inside", 0.6f, 4.5f),
		BespokeFx.hit(0, "entity.elder_guardian.ambient", 0.7f, 3.5f),
		BespokeFx.hit(4, "block.conduit.ambient", 0.75f, 3.0f));
	private static final Note[] PULSE_WHIRL = BespokeFx.score(
		BespokeFx.hit(0, "entity.guardian.ambient", 0.9f, 3.5f),
		BespokeFx.hit(0, "block.bubble_column.upwards_inside", 0.9f, 3.0f));
	private static final Note[] OPEN_SWEEP = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient", 0.6f, 4.5f),
		BespokeFx.hit(0, "block.conduit.activate", 0.85f, 3.0f),
		BespokeFx.roll(4, "entity.guardian.ambient", 0.9f, 2.5f, 2, 5, 0.07f));
	private static final Note[] SWEEP_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.elder_guardian.ambient_land", 0.7f, 4.5f),
		BespokeFx.hit(0, "block.conduit.attack.target", 0.7f, 4.0f),
		BespokeFx.roll(2, "entity.guardian.attack", 0.9f, 3.0f, 2, 6, 0.05f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_RECOVERING = 1;
	private static final int STATE_ATTACKING = 2;
	private static final int STATE_ENRAGE = 3;
	private static final int STATE_DEAD = 4;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Ancient Guardian", BossEvent.BossBarColor.BLUE);
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private final PylonManager pylons = new PylonManager();
	private Deep deep;

	private int phase;
	private boolean loaded;
	private boolean dead;
	private boolean rising;
	private int riseTick;
	private boolean enraged;
	private int enrageTotal;
	private int state = STATE_IDLE;
	private int stateLeft;
	private int cooldown = FIRST_COOLDOWN;
	private int attackTicks;
	private int refreshIn;
	private int aggroIn;
	private boolean paused;
	private UUID lastTarget;
	private Integer lastAbility;
	private Move attack;
	private Phases.Phase cachedPhase;
	private int cacheIn;
	private float fraction = 1f;

	private interface Move {
		boolean tick(BossContext cx, Rng rng);

		default void cleanUp(BossContext cx) {
		}
	}

	private interface ValidCheck {
		boolean valid();
	}

	public ElderGuardianBoss(LivingEntity entity) {
		this.rng = new Rng(entity.getId() ^ 0x51ED_2701L);
	}

	private Phases.Phase currentPhase() {
		cacheIn--;
		if (cachedPhase != null && cacheIn > 0) return cachedPhase;
		cachedPhase = PHASE_SPECS.get(Math.min(phase, PHASE_SPECS.size() - 1)).load(NAME);
		cacheIn = 20;
		return cachedPhase;
	}

	private double scaled(BossContext cx) {
		double sizes = KitCore.scaleFor(new BespokeHost(cx), NAME, "phase_1", 5.6);
		return sizes / 5.6;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 12.0, false, false, 80.0, players, REACH);
		return Math.max(20.0, total * (phase == 0 ? 0.25 : 0.75));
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

	private void pause(Mob mob, boolean p) {
		if (mob == null || paused == p) return;
		paused = p;
		mob.setNoAi(p);
	}

	private boolean lastPhase() {
		return phase + 1 >= PHASE_SPECS.size();
	}

	private void attributes(BossContext cx, LivingEntity e) {
		double[] hide = BespokeUtil.bossHide(NAME, cfg.d("body", "base_armor", 11.0),
			cfg.d("body", "base_toughness", 5.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR, hide[0]);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, hide[1]);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("body", "knockback_resistance", 0.8));
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("body", "melee_damage", 11.0));
		e.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 400, 0, true, false, false));
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		LivingEntity e = cx.entity();
		Fx.mergeEntityNbt(cx.server(), e, Fx.persistent());
		Integer saved = Phases.savedPhase(e);
		if (saved != null) phase = Math.min(saved, PHASE_SPECS.size() - 1);
		else {
			phase = 0;
			Phases.markPhase(e, 0);
		}
		boolean risingNow = Phases.takeRising(e);
		attributes(cx, e);
		deep = new Deep();
		Phases.Phase def = currentPhase();
		if (saved == null) {
			BossUtil.say(cx.level(), e.position(), def.speaker("Ancient Guardian"), def.riseLine, def.textColor, REACH);
		}
		if (saved == null || risingNow) deep.arrive(cx, rng);
		Phases.applyName(e, def);
		Phases.applySize(e, def);
		refreshHealth(cx, true);
		rising = risingNow;
		riseTick = 0;
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		paused = false;
		state = STATE_IDLE;
		cooldown = FIRST_COOLDOWN;
		cacheIn = 0;
	}

	private void updateBar(BossContext cx, Phases.Phase def) {
		LivingEntity e = cx.entity();
		bar.show(cx, e.getHealth(), e.getMaxHealth(), def.name,
			def.barColor == null ? BossEvent.BossBarColor.BLUE : def.barColor, !rising && def.barColor != null);
	}

	private LivingEntity resolve(BossContext cx, UUID id) {
		if (id == null) return null;
		for (Player p : cx.level().players()) if (p.getUUID().equals(id)) return p;
		LivingEntity target = cx.target();
		if (target != null && target.getUUID().equals(id)) return target;
		return null;
	}

	private Vec3 aimAt(BossContext cx, UUID focus, double reach) {
		Vec3 from = cx.position();
		LivingEntity f = resolve(cx, focus);
		if (f != null && f.isAlive() && f.position().distanceTo(from) <= reach) return f.position();
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (var p : cx.fighters(reach)) {
			double d = p.position().distanceTo(from);
			if (d < bestD) {
				bestD = d;
				best = p;
			}
		}
		if (best != null) return best.position();
		LivingEntity t = cx.target();
		if (t != null && t.isAlive() && !BespokeUtil.isAlly(cx.entity(), t)
				&& t.position().distanceTo(from) <= reach) return t.position();
		return null;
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

	private void aggravate(BossContext cx) {
		aggroIn--;
		if (aggroIn > 0) return;
		aggroIn = 20;
		LivingEntity t = cx.target();
		if (t instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator()) return;
		LivingEntity picked = pickTarget(cx, REACH, lastTarget);
		if (picked != null) lastTarget = picked.getUUID();
	}

	// ---- shared helpers ----

	private static void drawDanger(BossContext cx, List<Vec3> pts, int left) {
		BespokeFx.draw(cx.level(), left <= LOCK ? LOCKED : AIM, pts);
	}

	private static Vec3 groundAt(BossContext cx, Vec3 spot) {
		Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(spot, 0.5), 2.0, 8.0);
		return g != null ? g : spot;
	}

	private static Vec3 landing(BossContext cx, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	private static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = BespokeFx.up(at, 0.12);
		int n = Math.max(12, Math.min(56, (int) (radius * 7.0)));
		List<Vec3> points = new ArrayList<>(BespokeFx.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.22, radius * grow);
		points.addAll(BespokeFx.ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
		return points;
	}

	private static boolean clearLine(BossContext cx, Vec3 from, Vec3 to) {
		Vec3 delta = to.subtract(from);
		double len = delta.length();
		if (len < 0.3) return true;
		int steps = (int) Math.ceil(len / 1.0);
		for (int i = 1; i < steps; i++) {
			double k = i / (double) steps;
			Vec3 p = from.add(delta.scale(k));
			double h = 0.12;
			if (BossUtil.hasCollisions(cx.level(), new net.minecraft.world.phys.AABB(p.x - h, p.y - h,
				p.z - h, p.x + h, p.y + h, p.z + h))) return false;
		}
		return true;
	}

	private boolean hitDisc(BossContext cx, Vec3 center, double radius, double height, Vec3 from, float damage,
			boolean soul, double push, double lift, float edge) {
		boolean any = false;
		for (LivingEntity e : BespokeFx.within(cx, center, radius, height)) {
			double d = BespokeFx.flatDist(e.position(), center);
			float k = (float) (1.0 - (1.0 - edge) * (d / Math.max(0.01, radius)));
			if (BespokeFx.land(cx, e, from, damage * k, soul, push, lift)) any = true;
		}
		return any;
	}

	private static void blastDeep(BossContext cx, Vec3 at, float radius, String centre) {
		BespokeFx.blast(cx.level(), cx.entity(), at, radius, centre, "minecraft:entity.guardian.attack",
			new Object[] {"minecraft:splash", 3}, new Object[] {"minecraft:bubble", 2},
			new Object[] {"minecraft:reverse_portal", 2});
	}

	// ---- Pylons ----

	private final class Pylon {
		final Vec3 at;
		Prop prop;
		int hitbox = -1;
		int tick;
		boolean raised;

		Pylon(Vec3 at, Prop prop, int hitbox) {
			this.at = at;
			this.prop = prop;
			this.hitbox = hitbox;
		}
	}

	private final class PylonManager {
		final List<Pylon> list = new ArrayList<>();

		void plant(BossContext cx, Vec3 at) {
			ServerLevel level = cx.level();
			Prop prop = KitCore.Prop.spawnAt(level, "block:minecraft:prismarine_bricks", at, 0.0f, 0.0f,
				Pose.block(1.1f, 0.05f, 1.1f), Style.glowing(0xB060FF).glide(2));
			if (prop == null) return;
			CompoundTag nbt = new CompoundTag();
			nbt.putFloat("width", 1.3f);
			nbt.putFloat("height", 2.2f);
			nbt.putByte("response", (byte) 1);
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			nbt.put("Tags", tags);
			Entity hit = Fx.summonHelper(level, "minecraft:interaction", BespokeFx.up(at, 1.25), nbt);
			if (hit == null) {
				prop.removeAt(level);
				return;
			}
			Strikes.watch(hit.getId());
			list.add(new Pylon(at, prop, hit.getId()));
			BespokeFx.draw(level, Look.of("minecraft:reverse_portal").spread(0.25, 0.3, 0.25).count(2),
				BespokeFx.ring(BespokeFx.up(at, 0.15), 0.7, 10, 0.0));
			BespokeFx.sound(level, "block.conduit.activate", BespokeFx.up(at, 1.0), 1.8f, 1.3f);
		}

		void destroy(BossContext cx, Pylon pylon) {
			ServerLevel level = cx.level();
			if (pylon.hitbox >= 0) {
				Strikes.forget(pylon.hitbox);
				Entity h = level.getEntity(pylon.hitbox);
				if (h != null) Fx.discardHelper(level, h);
				pylon.hitbox = -1;
			}
			if (pylon.prop != null) {
				pylon.prop.removeAt(level);
				pylon.prop = null;
			}
			Vec3 at = BespokeFx.up(pylon.at, 1.4);
			BespokeFx.puff(level, Look.of("minecraft:reverse_portal").spread(0.5, 0.6, 0.5).speed(0.06).count(16), at);
			BespokeFx.puff(level, BespokeFx.dust(0xB060FF, 1.6f).spread(0.45, 0.5, 0.45).count(10), at);
			BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.4, 0.5, 0.4).count(10), at);
			BespokeFx.sound(level, "block.glass.break", at, 1.6f, 1.4f);
			BespokeFx.sound(level, "block.beacon.deactivate", at, 1.5f, 1.4f);
		}

		void tick(BossContext cx) {
			if (list.isEmpty()) return;
			ServerLevel level = cx.level();
			List<Pylon> broken = new ArrayList<>();
			List<Pylon> keep = new ArrayList<>();
			for (Pylon pylon : list) {
				if (pylon.hitbox >= 0 && Strikes.take(pylon.hitbox)) {
					broken.add(pylon);
					continue;
				}
				pylon.tick++;
				if (!pylon.raised) {
					pylon.raised = true;
					if (pylon.prop != null) pylon.prop.poseAt(level, Pose.block(1.1f, 3.0f, 1.1f), 6);
				}
				if (pylon.tick % 10 == 0) {
					BespokeFx.puff(level, BespokeFx.dust(0xB060FF, 1.2f).spread(0.2, 0.5, 0.2).count(1),
						BespokeFx.up(pylon.at, 2.6 + Math.sin(pylon.tick * 0.1) * 0.15));
				}
				if (pylon.tick % 14 == 0) {
					BespokeFx.puff(level, Look.of("minecraft:reverse_portal").spread(0.2, 0.3, 0.2).count(1),
						BespokeFx.up(pylon.at, 3.0));
				}
				keep.add(pylon);
			}
			list.clear();
			list.addAll(keep);
			for (Pylon p : broken) destroy(cx, p);
		}

		int count() {
			return list.size();
		}

		List<Vec3> positions() {
			List<Vec3> out = new ArrayList<>();
			for (Pylon p : list) out.add(p.at);
			return out;
		}

		int shatterAll(BossContext cx) {
			int n = list.size();
			List<Pylon> all = new ArrayList<>(list);
			list.clear();
			for (Pylon p : all) destroy(cx, p);
			return n;
		}

		void clearBoss(BossContext cx) {
			ServerLevel level = cx.level();
			for (Pylon p : list) {
				if (p.hitbox >= 0) {
					Strikes.forget(p.hitbox);
					Entity h = level.getEntity(p.hitbox);
					if (h != null) Fx.discardHelper(level, h);
					p.hitbox = -1;
				}
				if (p.prop != null) {
					p.prop.removeAt(level);
					p.prop = null;
				}
			}
			list.clear();
		}
	}

	// ---- boss tick ----

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		if (dead) return;
		if (e.getHealth() <= 0f) {
			die(cx, false);
			return;
		}
		fraction = cx.healthFraction();
		Phases.Phase def = currentPhase();
		if (rising) {
			pause(mob, true);
			e.setPermanentlyInvulnerable(true);
			BespokeRise.playRise(cx, riseTick, VOICE, NAME, def);
			if (riseTick + 1 >= BespokeRise.RISE_TICKS) {
				pause(mob, false);
				rising = false;
				e.setPermanentlyInvulnerable(false);
				cooldown = FIRST_COOLDOWN / 2;
				state = STATE_IDLE;
			} else {
				riseTick++;
			}
			updateBar(cx, def);
			return;
		}
		if (deep != null) deep.tick(cx, enraged, def.size, rng);
		updateBar(cx, def);
		aggravate(cx);
		Phases.guard(e.getId(), !lastPhase());

		if (--refreshIn <= 0) {
			refreshIn = 20;
			attributes(cx, e);
			Phases.applyName(e, def);
			Phases.applySize(e, def);
			refreshHealth(cx, false);
		}

		if (!enraged && lastPhase() && fraction <= 0.5f && 3 < 6 && state != STATE_ENRAGE) {
			enraged = true;
			pause(mob, true);
			enrageTotal = deep != null ? deep.enrageTicks() : 52;
			if (attack != null) {
				attack.cleanUp(cx);
				attack = null;
			}
			state = STATE_ENRAGE;
			stateLeft = enrageTotal;
			return;
		}

		switch (state) {
			case STATE_ATTACKING -> {
				pause(mob, true);
				attackTicks++;
				boolean stuck = attackTicks > 1200;
				boolean done = attack != null && attack.tick(cx, rng);
				if (stuck || done) {
					if (attack != null) attack.cleanUp(cx);
					attack = null;
					attackTicks = 0;
					pause(mob, false);
					state = STATE_RECOVERING;
					stateLeft = recoveryTicks();
				}
			}
			case STATE_RECOVERING -> {
				if (stateLeft <= 1) {
					double rate = enraged ? cfg.d("boss", "enraged_rate", 1.25)
						: (phase == 0 ? cfg.d("boss", "phase1_rate", 0.75) : 1.0);
					cooldown = cadence.next(rng, cfg, rate * 1.2);
					state = STATE_IDLE;
				} else {
					stateLeft--;
				}
			}
			case STATE_ENRAGE -> {
				pause(mob, true);
				if (stateLeft <= 1) {
					pause(mob, false);
					state = STATE_RECOVERING;
					stateLeft = recoveryTicks();
				} else {
					if (deep != null) deep.enrage(cx, enrageTotal - stateLeft, rng);
					stateLeft--;
				}
			}
			case STATE_IDLE -> {
				pause(mob, false);
				cooldown--;
				if (cooldown > 0) {
					// waiting
				} else {
					Move next = startAttack(cx);
					if (next != null) {
						attack = next;
						attackTicks = 0;
						state = STATE_ATTACKING;
						pause(mob, true);
					} else {
						cooldown = 20;
					}
				}
			}
			default -> {
			}
		}
	}

	private int recoveryTicks() {
		return Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.5) * 20.0));
	}

	private Move startAttack(BossContext cx) {
		if (cx.fighters(REACH).isEmpty() && cx.target() == null) return null;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0 && true) {
			pool.add(0);
			pool.add(1);
		} else if (phase == 0 && fraction > 0.5f) {
			pool.add(0);
			pool.add(1);
			pool.add(2);
		} else {
			for (int i = 0; i < 6; i++) pool.add(i);
		}
		if (pool.isEmpty()) return null;
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			weights[i] = (lastAbility != null && pool.get(i).equals(lastAbility) && pool.size() > 1) ? 0.35 : 1.0;
			total += weights[i];
		}
		double roll = rng.unit() * total;
		int pick = pool.get(pool.size() - 1);
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll < 0) {
				pick = pool.get(i);
				break;
			}
		}
		double k = scaled(cx);
		Move move = switch (pick) {
			case 0 -> new CurseMove(cx, rng, lastTarget, enraged, k);
			case 1 -> new CrossMove(cx, rng, lastTarget, enraged, k);
			case 2 -> new PushMove(cx, rng, lastTarget, enraged, k);
			case 3 -> new PressureMove(cx, rng, lastTarget, enraged, k);
			case 4 -> new WhirlMove(cx, rng, lastTarget, enraged, k);
			case 5 -> new SweepMove(cx, rng, lastTarget, enraged, k);
			default -> null;
		};
		if (move instanceof ValidCheck vc && !vc.valid()) move = null;
		if (cx.target() != null) lastTarget = cx.target().getUUID();
		if (move != null) lastAbility = pick;
		return move;
	}

	// ---- Hall Curse ----

	private final class CurseMove implements Move, ValidCheck {
		final double k;
		final double range;
		final int count;
		final double ring;
		final int plantTicks;
		final int channel;
		final double hall;
		final int dark;
		final int fatigue;
		final int broken;
		final UUID focus;
		final Voices sound = new Voices();
		int stage; // 0 plant, 1 channel, 2 broken, 3 fade, 4 done
		int left;
		int total;
		int pulseIn;
		int tick;
		List<Vec3> spots = new ArrayList<>();
		boolean planted;
		boolean valid = true;

		CurseMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("hall_curse", "range", 40.0);
			this.count = cfg.i("hall_curse", "pylons", 3);
			this.ring = cfg.d("hall_curse", "pylon_ring", 7.5);
			this.plantTicks = Math.max(4, (int) Math.round(cfg.d("hall_curse", "plant_ticks", 18.0 / 20.0) * 20.0));
			this.channel = Math.max(20, (int) Math.round(cfg.d("hall_curse", "channel_seconds", 6.5) * 20.0));
			this.hall = cfg.d("hall_curse", "hall_radius", 34.0);
			this.dark = (int) Math.round(cfg.d("hall_curse", "curse_darkness_seconds", 3.5) * 20.0);
			this.fatigue = (int) Math.round(cfg.d("hall_curse", "curse_fatigue_seconds", 2.5) * 20.0);
			this.broken = (int) Math.round(cfg.d("hall_curse", "broken_seconds", 2.0) * 20.0);
			if (aimAt(cx, focus, range * 1.5) == null) {
				valid = false;
				return;
			}
			Vec3 from = cx.position();
			Vec3 center = groundAt(cx, from);
			double base = rng.range(0.0, Math.PI * 2.0);
			int n = Math.max(1, count);
			double r = ring * k;
			for (int i = 0; i < n; i++) {
				double a = base + i / (double) n * Math.PI * 2.0;
				Vec3 raw = new Vec3(center.x + r * Math.cos(a), center.y, center.z + r * Math.sin(a));
				Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(raw, 1.5), 2.5, 8.0);
				spots.add(g != null ? g : raw);
			}
			stage = 0;
			left = plantTicks;
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void plantAll(BossContext cx) {
			for (Vec3 spot : spots) {
				pylons.plant(cx, spot);
				BespokeFx.flash(cx.level(), BespokeFx.up(spot, 1.2), CURSE);
				BespokeFx.puff(cx.level(), Look.of("minecraft:bubble").spread(0.4, 0.5, 0.4).count(10),
					BespokeFx.up(spot, 1.2));
			}
			sound.play(cx.eyePosition(), OPEN_CURSE);
			Vec3 feet = cx.position();
			BespokeFx.stage(cx.level(), new KitCore.Vortex(feet, ring * k, 4.0 * k, plantTicks + 8, 6, false,
				BespokeFx.dust(CURSE, 1.4f)));
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			if (stage == 0) {
				if (!planted) {
					plantAll(cx);
					planted = true;
				}
				for (Vec3 spot : spots) {
					BespokeFx.draw(level, BespokeFx.dust(CURSE, 1.4f),
						BespokeFx.ring(BespokeFx.up(spot, 0.12), 0.8 * k, 12, tick * 0.1));
				}
				if (left <= 1) {
					stage = 1;
					left = channel;
					total = channel;
					pulseIn = 4;
				} else {
					left--;
				}
			} else if (stage == 1) {
				List<Vec3> live = pylons.positions();
				if (live.isEmpty()) {
					sound.play(cx.eyePosition(), LIFT_CURSE);
					Vec3 feet = cx.position();
					Vec3 ground = groundAt(cx, feet);
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(1.0 * k, 0.8 * k, 1.0 * k)
						.speed(0.05).count(26), BespokeFx.up(feet, 1.0));
					BespokeFx.puff(level, BespokeFx.dust(ABYSS, 1.8f).spread(1.0 * k, 0.8 * k, 1.0 * k).count(18),
						BespokeFx.up(feet, 1.0));
					BespokeFx.stage(level, new KitCore.Shockwave(BespokeFx.up(ground, 0.08), 7.0 * k, 12,
						BespokeFx.dust(ABYSS, 1.8f)).trail(Look.of("minecraft:bubble")));
					stage = 2;
					left = broken;
					total = broken;
				} else {
					if (tick % 2 == 0) {
						Vec3 eyes = cx.eyePosition();
						for (Vec3 spot : live) {
							BespokeFx.draw(level, BespokeFx.dust(CURSE, 1.35f),
								BespokeFx.line(BespokeFx.up(spot, 3.0), eyes, 10));
						}
					}
					pulseIn--;
					if (pulseIn <= 0) {
						pulseIn = 20;
						List<Player> players = new ArrayList<>();
						for (var p : cx.fighters(hall)) players.add(p);
						for (Player p : players) {
							p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, dark, 0, false, true, true));
							p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, fatigue, 0, false, true, true));
						}
						LivingEntity e = cx.entity();
						double heal = e.getMaxHealth() * 0.015 * Math.min(3, live.size());
						e.heal((float) heal);
						if (cx.position() != null) {
							Vec3 feet = cx.position();
							BespokeFx.puff(level, Look.of("minecraft:totem_of_undying").spread(0.5 * k, 0.6, 0.5 * k)
								.count(6), BespokeFx.up(feet, 1.2));
							List<Vec3> rr = BespokeFx.ring(BespokeFx.up(feet, 0.3), 2.4 * k, 16, tick * 0.1);
							BespokeFx.draw(level, BespokeFx.dust(CURSE, 1.7f), rr);
							BespokeFx.puff(level, Look.of("minecraft:reverse_portal").spread(1.0 * k, 0.5, 1.0 * k)
								.count(10), BespokeFx.up(feet, 1.4 * k));
							sound.play(BespokeFx.up(feet, 1.4), PULSE_CURSE);
						}
					}
					if (left <= 1) {
						pylons.shatterAll(cx);
						sound.play(cx.eyePosition(), FADE_CURSE);
						stage = 3;
						left = 18;
					} else {
						left--;
					}
				}
			} else if (stage == 2) {
				if (left % 3 == 0) {
					Vec3 eyes = cx.eyePosition();
					double t = left * 0.3;
					List<Vec3> rr = BespokeFx.ring(BespokeFx.up(eyes, 0.4), 1.3 * k, 8, t);
					BespokeFx.draw(level, Look.tinted("minecraft:effect", CURSE).sized(1.6f), rr);
					BespokeFx.puff(level, Look.of("minecraft:bubble").spread(0.6 * k, 0.4 * k, 0.6 * k).count(2),
						BespokeFx.up(eyes, -0.6));
				}
				if (left <= 1) stage = 4;
				else left--;
			} else if (stage == 3) {
				if (left % 4 == 0) {
					Vec3 feet = cx.position();
					BespokeFx.puff(level, Look.of("minecraft:large_smoke").spread(0.6 * k, 0.4 * k, 0.6 * k).count(2),
						BespokeFx.up(feet, 1.2 * k));
				}
				if (left <= 1) stage = 4;
				else left--;
			}
			sound.tick(level);
			return stage == 4;
		}

		@Override
		public void cleanUp(BossContext cx) {
			pylons.clearBoss(cx);
		}
	}

	// ---- Beam Cross ----

	private final class CrossMove implements Move, ValidCheck {
		final double k;
		final double range;
		final double length;
		final double half;
		final float damage;
		final float edge;
		final int charge;
		final Vec3 center;
		final UUID focus;
		final Voices sound = new Voices();
		double[] dir;
		int stage; // 0 charge, 1 settle, 2 done
		int left;
		int total;
		boolean warned;
		boolean valid = true;

		CrossMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("beam_cross", "range", 40.0);
			this.length = cfg.d("beam_cross", "length", 17.0);
			this.half = cfg.d("beam_cross", "half_width", 1.4);
			this.damage = (float) cfg.d("beam_cross", "damage", 12.0);
			this.edge = (float) cfg.d("beam_cross", "edge_share", 0.6);
			int c = (int) Math.round(cfg.d("beam_cross", "charge_seconds", 1.1) * 20.0);
			this.charge = enraged ? (int) Math.round(c * 0.84) : c;
			Vec3 target = aimAt(cx, focus, range * 1.5);
			if (target == null) {
				valid = false;
				this.center = cx.position();
				this.dir = new double[] {0, 1};
				return;
			}
			Vec3 landing = landing(cx, target);
			this.center = groundAt(cx, cx.position());
			this.dir = BespokeFx.flatDir(center, landing);
			int tot = Math.max(LOCK + 4, BespokeFx.windup(rng, Math.max(charge - 6, LOCK + 4), 8, 0.25));
			this.left = tot;
			this.total = tot;
			sound.play(cx.eyePosition(), OPEN_CROSS);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		double[] perp(double[] d) {
			return BespokeFx.turn(d, Math.PI / 2.0);
		}

		List<Vec3> strips(double[] d, int left, int total) {
			double len = length * k;
			double h = half * k;
			List<Vec3> points = new ArrayList<>();
			for (double[] dd : new double[][] {d, perp(d)}) {
				Vec3 from = BespokeFx.up(BespokeFx.ahead(center, dd, -len), 0.12);
				points.addAll(BespokeFx.strip(from, dd, len * 2.0, h, 14, 3));
			}
			double grow = Math.max(0.05, Math.min(1.0,
				1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			points.addAll(BespokeFx.ring(BespokeFx.up(center, 0.12), 2.4 * k * grow, 12, left * 0.1));
			return points;
		}

		void fire(BossContext cx, double[] d) {
			ServerLevel level = cx.level();
			double len = length * k;
			double h = half * k;
			double[] pp = perp(d);
			Vec3 lineA = BespokeFx.ahead(center, d, -len);
			Vec3 lineB = BespokeFx.ahead(center, pp, -len);
			for (LivingEntity e : BespokeFx.within(cx, center, len + h, 4.0 * k)) {
				Vec3 at = e.position();
				boolean onA = BespokeFx.onLane(lineA, d, len * 2.5, h, at);
				boolean onB = BespokeFx.onLane(lineB, pp, len * 2.5, h, at);
				if (!(onA || onB)) continue;
				double dist = BespokeFx.flatDist(at, center);
				float fall = (float) (1.0 - (1.0 - edge) * Math.min(1.0, dist / len));
				BespokeFx.land(cx, e, center, damage * fall, true, 0.5, 0.4);
			}
			List<Vec3> beams = new ArrayList<>();
			for (double[] dd : new double[][] {d, BespokeFx.turn(d, Math.PI), pp, BespokeFx.turn(pp, Math.PI)}) {
				beams.addAll(BespokeFx.line(BespokeFx.up(center, 0.9 * k),
					BespokeFx.up(BespokeFx.ahead(center, dd, len), 0.9 * k), 11));
			}
			BespokeFx.draw(level, BespokeFx.dust(GLINT, 1.8f), beams);
			BespokeFx.flash(level, BespokeFx.up(center, 0.9), GLINT);
			blastDeep(cx, BespokeFx.up(center, 0.6), 3.0f, "minecraft:explosion");
			BespokeFx.stage(level, new KitCore.Shockwave(BespokeFx.up(center, 0.08), 6.0 * k, 10,
				BespokeFx.dust(CURSE, 1.7f)).trail(Look.of("minecraft:bubble")));
			sound.play(BespokeFx.up(center, 1.0), FIRE_CROSS);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (stage == 0) {
				if (left > LOCK) {
					Vec3 target = aimAt(cx, focus, range * 1.5);
					if (target != null) dir = BespokeFx.flatDir(center, landing(cx, target));
				}
				drawDanger(cx, strips(dir, left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(cx.level(), "entity.elder_guardian.curse", BespokeFx.up(center, 1.2), 1.9f, 1.3f);
				}
				if (left <= 1) {
					fire(cx, dir);
					stage = 1;
					left = 10;
				} else {
					left--;
				}
			} else if (stage == 1) {
				if (left <= 1) stage = 2;
				else left--;
			}
			sound.tick(cx.level());
			return stage == 2;
		}
	}

	// ---- Tide Push ----

	private final class PushMove implements Move, ValidCheck {
		final double k;
		final double radius;
		final float damage;
		final float edge;
		final double push;
		final double lift;
		final int windup;
		final Vec3 center;
		final Voices sound = new Voices();
		int stage;
		int left;
		int total;
		boolean warned;
		boolean valid = true;

		PushMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.radius = cfg.d("tide_push", "radius", 11.0);
			this.damage = (float) cfg.d("tide_push", "damage", 11.0);
			this.edge = (float) cfg.d("tide_push", "edge_share", 0.5);
			this.push = cfg.d("tide_push", "push", 1.5);
			this.lift = cfg.d("tide_push", "lift", 0.45);
			int w = (int) Math.round(cfg.d("tide_push", "windup_seconds", 1.0) * 20.0);
			this.windup = enraged ? (int) Math.round(w * 0.84) : w;
			if (cx.position() == null) {
				valid = false;
				center = Vec3.ZERO;
				return;
			}
			this.center = groundAt(cx, cx.position());
			int tot = Math.max(LOCK + 4, BespokeFx.windup(rng, Math.max(windup - 6, LOCK + 4), 8, 0.25));
			this.left = tot;
			this.total = tot;
			sound.play(cx.eyePosition(), OPEN_PUSH);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			if (stage == 0) {
				double r = radius * k;
				drawDanger(cx, markPoints(center, r, left, total), left);
				if (left % 3 == 0) {
					BespokeFx.draw(level, Look.of("minecraft:bubble").spread(0.2, 0.15, 0.2).count(1),
						BespokeFx.ring(BespokeFx.up(center, 0.14), r * 0.7, 18, left * 0.1));
				}
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(level, "entity.elder_guardian.ambient", BespokeFx.up(center, 1.2), 1.9f, 1.3f);
				}
				if (left <= 1) {
					hitDisc(cx, center, r, 4.0 * k, center, damage, false, push, lift, edge);
					BespokeFx.flash(level, BespokeFx.up(center, 1.2), GLINT);
					blastDeep(cx, BespokeFx.up(center, 0.6), 3.0f, "minecraft:explosion");
					BespokeFx.stage(level, new KitCore.Shockwave(BespokeFx.up(center, 0.08), r + 1.6, 14,
						BespokeFx.dust(ABYSS, 1.8f)).trail(Look.of("minecraft:splash")));
					BespokeFx.stage(level, new KitCore.Column(BespokeFx.up(center, 0.05), 6.0 * k, 0.9 * k, 5, 8,
						Look.of("minecraft:bubble").spread(0.25, 0.4, 0.25)));
					BespokeFx.draw(level, Look.of("minecraft:splash").spread(0.3, 0.3, 0.3).count(2),
						BespokeFx.ring(BespokeFx.up(center, 0.4), r * 0.85, 22, 0.0));
					sound.play(BespokeFx.up(center, 1.0), PUSH_SCORE);
					stage = 1;
					left = 10;
				} else {
					left--;
				}
			} else if (stage == 1) {
				if (left <= 1) stage = 2;
				else left--;
			}
			sound.tick(level);
			return stage == 2;
		}
	}

	// ---- Deep Pressure ----

	private final class PressureMove implements Move, ValidCheck {
		final double k;
		final double radius;
		final double safeRadius;
		final double safeDistance;
		final float damage;
		final int windup;
		final Vec3 center;
		final Vec3 pocket;
		final Voices sound = new Voices();
		int stage;
		int left;
		int total;
		boolean warned;
		boolean valid = true;

		PressureMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.radius = cfg.d("deep_pressure", "radius", 11.5);
			this.safeRadius = cfg.d("deep_pressure", "safe_radius", 3.0);
			this.safeDistance = cfg.d("deep_pressure", "safe_distance", 5.5);
			this.damage = (float) cfg.d("deep_pressure", "damage", 12.0);
			int w = (int) Math.round(cfg.d("deep_pressure", "windup_seconds", 1.3) * 20.0);
			this.windup = enraged ? (int) Math.round(w * 0.84) : w;
			if (cx.position() == null) {
				valid = false;
				center = Vec3.ZERO;
				pocket = Vec3.ZERO;
				return;
			}
			this.center = groundAt(cx, cx.position());
			double angle = rng.unit() * Math.PI * 2.0;
			double reach = safeDistance * k;
			this.pocket = groundAt(cx, new Vec3(center.x + Math.cos(angle) * reach, center.y,
				center.z + Math.sin(angle) * reach));
			int tot = Math.max(LOCK + 4, BespokeFx.windup(rng, Math.max(windup - 6, LOCK + 4), 8, 0.25));
			this.left = tot;
			this.total = tot;
			sound.play(cx.eyePosition(), OPEN_PRESSURE);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		List<Vec3> pocketPoints() {
			return BespokeFx.ring(BespokeFx.up(pocket, 0.14), safeRadius * k, 24, 0.0);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			if (stage == 0) {
				double r = radius * k;
				double sr = safeRadius * k;
				drawDanger(cx, markPoints(center, r, left, total), left);
				BespokeFx.draw(level, Look.of("minecraft:nautilus").spread(0.05, 0.1, 0.05).count(1), pocketPoints());
				if (left % 4 == 0) {
					BespokeFx.draw(level, BespokeFx.dust(GLINT, 1.6f).spread(0.1, 0.15, 0.1).count(1),
						BespokeFx.ring(BespokeFx.up(pocket, 0.3), sr * 0.55, 14, left * 0.15));
				}
				if (left % 3 == 0) {
					BespokeFx.draw(level, Look.of("minecraft:bubble").spread(0.2, 0.15, 0.2).count(1),
						BespokeFx.ring(BespokeFx.up(center, 0.14), r * 0.72, 20, -left * 0.1));
				}
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(level, "item.goat_horn.sound.4", BespokeFx.up(center, 1.2), 1.9f, 1.1f);
				}
				if (left <= 1) {
					for (LivingEntity e : BespokeFx.within(cx, center, r, 4.2 * k)) {
						if (BespokeFx.flatDist(e.position(), pocket) <= sr) continue;
						BespokeFx.land(cx, e, center, damage, true, 0.7, 0.35);
					}
					BespokeFx.flash(level, BespokeFx.up(center, 1.2), GLINT);
					blastDeep(cx, BespokeFx.up(center, 0.6), 3.0f, "minecraft:explosion");
					BespokeFx.stage(level, new KitCore.Shockwave(BespokeFx.up(center, 0.08), r + 1.6, 16,
						BespokeFx.dust(ABYSS, 1.9f)).trail(Look.of("minecraft:splash")));
					for (Vec3 base : new Vec3[] {center, pocket}) {
						BespokeFx.stage(level, new KitCore.Column(BespokeFx.up(base, 0.05), 7.0 * k, 0.9 * k, 5, 8,
							Look.of("minecraft:bubble").spread(0.25, 0.4, 0.25)));
					}
					BespokeFx.puff(level, BespokeFx.dust(GLINT, 1.9f).spread(0.6, 0.5, 0.6).count(12),
						BespokeFx.up(pocket, 0.8));
					sound.play(BespokeFx.up(center, 1.0), CRUSH_SCORE);
					stage = 1;
					left = 10;
				} else {
					left--;
				}
			} else if (stage == 1) {
				if (left <= 1) stage = 2;
				else left--;
			}
			sound.tick(level);
			return stage == 2;
		}
	}

	// ---- Whirlpool ----

	private final class WhirlMove implements Move, ValidCheck {
		final double k;
		final double range;
		final double radius;
		final int fuse;
		final int duration;
		final int pulseEvery;
		final float pulseDamage;
		final double pull;
		final UUID focus;
		final Voices sound = new Voices();
		Vec3 center;
		int stage; // 0 mark, 1 whirl, 2 settle, 3 done
		int left;
		int total;
		int pulseIn;
		int tick;
		boolean warned;
		boolean valid = true;

		WhirlMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("whirlpool", "range", 40.0);
			this.radius = cfg.d("whirlpool", "radius", 5.7);
			int f = (int) Math.round(cfg.d("whirlpool", "fuse_seconds", 0.8) * 20.0);
			this.fuse = enraged ? (int) Math.round(f * 0.84) : f;
			this.duration = (int) Math.round(cfg.d("whirlpool", "duration_seconds", 3.0) * 20.0);
			this.pulseEvery = Math.max(6, (int) Math.round(cfg.d("whirlpool", "pulse_seconds", 0.8) * 20.0));
			this.pulseDamage = (float) cfg.d("whirlpool", "pulse_damage", 3.5);
			this.pull = cfg.d("whirlpool", "pull", 0.16);
			Vec3 target = aimAt(cx, focus, range * 1.5);
			if (target == null) {
				valid = false;
				center = Vec3.ZERO;
				return;
			}
			this.center = landing(cx, target);
			int tot = Math.max(LOCK + 4, BespokeFx.windup(rng, Math.max(fuse - 4, LOCK + 4), 6, 0.25));
			this.left = tot;
			this.total = tot;
		}

		@Override
		public boolean valid() {
			return valid;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			tick++;
			if (stage == 0) {
				double r = radius * k;
				if (left > LOCK) {
					Vec3 target = aimAt(cx, focus, range * 1.5);
					if (target != null) center = landing(cx, target);
				}
				drawDanger(cx, markPoints(center, r, left, total), left);
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(level, "block.bubble_column.whirlpool_inside", BespokeFx.up(center, 0.6), 1.8f, 1.3f);
				}
				if (left <= 1) {
					sound.play(cx.eyePosition(), OPEN_WHIRL);
					BespokeFx.stage(level, new KitCore.Vortex(BespokeFx.up(center, 0.3), r, 4.0 * k, duration, 7, true,
						BespokeFx.dust(ABYSS, 1.5f)));
					stage = 1;
					left = duration;
					pulseIn = 4;
				} else {
					left--;
				}
			} else if (stage == 1) {
				double r = radius * k;
				Vec3 ground = BespokeFx.up(center, 0.12);
				BespokeFx.draw(level, BespokeFx.dust(CURSE, 1.8f), BespokeFx.ring(ground, r, 26, 0.0));
				if (left % 2 == 0) {
					BespokeFx.draw(level, BespokeFx.dust(ABYSS, 1.4f),
						BespokeFx.ring(ground, r * 0.55, 14, left * 0.28));
				}
				if (pull > 0.0) {
					for (var p : cx.fighters(64.0)) {
						Vec3 at = p.position();
						double d = BespokeFx.flatDist(at, center);
						if (d > r || d < 0.4) continue;
						if (at.y < center.y - 1.5 || at.y > center.y + 4.5 * k) continue;
						double[] dir = BespokeFx.flatDir(at, center);
						double strength = pull * k;
						p.push(dir[0] * strength, 0.0, dir[1] * strength);
					}
				}
				pulseIn--;
				if (pulseIn <= 0) {
					pulseIn = pulseEvery;
					hitDisc(cx, center, r, 3.0 * k, center, pulseDamage, true, 0.0, 0.15, 0.8f);
					BespokeFx.draw(level, Look.of("minecraft:bubble").spread(0.25, 0.25, 0.25).count(2),
						BespokeFx.ring(BespokeFx.up(center, 0.4), r * 0.6, 14, 0.0));
					BespokeFx.puff(level, BespokeFx.dust(CURSE, 1.6f).spread(r * 0.4, 0.3, r * 0.4).count(10),
						BespokeFx.up(center, 0.6));
					sound.play(BespokeFx.up(center, 0.7), PULSE_WHIRL);
				}
				if (left <= 1) {
					stage = 2;
					left = 8;
				} else {
					left--;
				}
			} else if (stage == 2) {
				if (left <= 1) stage = 3;
				else left--;
			}
			sound.tick(level);
			return stage == 3;
		}
	}

	// ---- Sweeping Beam ----

	private final class SweepMove implements Move, ValidCheck {
		final double k;
		final double range;
		final double length;
		final double width;
		final double arc;
		final float damage;
		final float edge;
		final int charge;
		final int sweep;
		final Vec3 center;
		final UUID focus;
		final Set<UUID> struck = new HashSet<>();
		final Voices sound = new Voices();
		int stage; // 0 charge, 1 sweep, 2 settle, 3 done
		int left;
		int total;
		double[] base;
		boolean warned;
		boolean valid = true;

		SweepMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("sweeping_beam", "range", 40.0);
			this.length = cfg.d("sweeping_beam", "length", 17.0);
			this.width = cfg.d("sweeping_beam", "width", 1.4);
			this.arc = Math.toRadians(cfg.d("sweeping_beam", "arc_degrees", 165.0));
			this.damage = (float) cfg.d("sweeping_beam", "damage", 11.0);
			this.edge = (float) cfg.d("sweeping_beam", "edge_share", 0.6);
			int c = (int) Math.round(cfg.d("sweeping_beam", "charge_seconds", 0.5) * 20.0);
			int s = (int) Math.round(cfg.d("sweeping_beam", "sweep_seconds", 1.0) * 20.0);
			this.charge = enraged ? (int) Math.round(c * 0.85) : c;
			this.sweep = enraged ? (int) Math.round(s * 0.88) : s;
			Vec3 target = aimAt(cx, focus, range * 1.5);
			if (target == null) {
				valid = false;
				center = Vec3.ZERO;
				base = new double[] {0, 1};
				return;
			}
			Vec3 landing = landing(cx, target);
			this.center = groundAt(cx, cx.position());
			this.base = BespokeFx.flatDir(center, landing);
			int tot = Math.max(LOCK + 4, BespokeFx.windup(rng, Math.max(charge - 4, LOCK + 4), 6, 0.25));
			this.left = tot;
			this.total = tot;
			sound.play(cx.eyePosition(), OPEN_SWEEP);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		List<Vec3> sector(double[] base) {
			double len = length * k;
			double half = arc * 0.5;
			Vec3 ground = BespokeFx.up(center, 0.12);
			List<Vec3> points = new ArrayList<>(BespokeFx.arc(ground, len, base, arc, 16));
			for (double[] d : new double[][] {BespokeFx.turn(base, half), BespokeFx.turn(base, -half)}) {
				points.addAll(BespokeFx.line(ground, BespokeFx.ahead(ground, d, len), 10));
			}
			for (int i = 1; i < 5; i++) {
				double a = -half + arc * i / 5.0;
				double[] d = BespokeFx.turn(base, a);
				points.addAll(BespokeFx.line(BespokeFx.ahead(ground, d, 2.0), BespokeFx.ahead(ground, d, len), 5));
			}
			return points;
		}

		double[] rayDir(double[] base, double progress) {
			double half = arc * 0.5;
			double angle = -half + arc * Math.max(0.0, Math.min(1.0, progress));
			return BespokeFx.turn(base, angle);
		}

		void sectorSoft(BossContext cx, double[] base) {
			double len = length * k;
			double half = arc * 0.5;
			Vec3 ground = BespokeFx.up(center, 0.12);
			List<Vec3> points = new ArrayList<>(BespokeFx.arc(ground, len, base, arc, 12));
			for (double[] d : new double[][] {BespokeFx.turn(base, half), BespokeFx.turn(base, -half)}) {
				points.addAll(BespokeFx.line(ground, BespokeFx.ahead(ground, d, len), 8));
			}
			BespokeFx.draw(cx.level(), BespokeFx.dust(ABYSS, 1.1f), points);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			ServerLevel level = cx.level();
			if (stage == 0) {
				if (left > LOCK) {
					Vec3 target = aimAt(cx, focus, range * 1.5);
					if (target != null) base = BespokeFx.flatDir(center, landing(cx, target));
				}
				BespokeFx.draw(level, BespokeFx.dust(left <= LOCK ? CURSE : ABYSS, 1.35f), sector(base));
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(level, "entity.elder_guardian.curse", BespokeFx.up(center, 1.2), 1.9f, 1.4f);
				}
				if (left <= 1) {
					struck.clear();
					sound.play(cx.eyePosition(), SWEEP_SCORE);
					drawDanger(cx, sector(base), 1);
					stage = 1;
					left = sweep;
					total = sweep;
				} else {
					left--;
				}
			} else if (stage == 1) {
				double progress = Math.max(0.0, Math.min(1.0, 1.0 - left / (double) Math.max(1, total)));
				double[] dir = rayDir(base, progress);
				double len = length * k;
				double h = width * k;
				int n = (int) (len * 0.8) + 2;
				List<Vec3> ray = BespokeFx.line(BespokeFx.up(center, 0.25),
					BespokeFx.up(BespokeFx.ahead(center, dir, len), 0.25), n);
				BespokeFx.draw(level, Look.of("minecraft:bubble").spread(0.2, 0.3, 0.2).count(2), ray);
				BespokeFx.draw(level, BespokeFx.dust(GLINT, 1.8f), ray);
				sectorSoft(cx, base);
				for (LivingEntity e : BespokeFx.within(cx, center, len + h, 4.0 * k)) {
					if (struck.contains(e.getUUID())) continue;
					Vec3 at = e.position();
					if (!BespokeFx.onLane(center, dir, len, h, at)) continue;
					double d = BespokeFx.flatDist(at, center);
					float fall = (float) (1.0 - (1.0 - edge) * Math.min(1.0, d / len));
					if (BespokeFx.land(cx, e, center, damage * fall, true, 0.4, 0.3)) {
						struck.add(e.getUUID());
					}
				}
				if (left % 4 == 0) {
					Vec3 head = BespokeFx.ahead(center, dir, len * 0.85);
					BespokeFx.flash(level, BespokeFx.up(head, 0.8), GLINT);
				}
				if (left <= 1) {
					stage = 2;
					left = 10;
				} else {
					left--;
				}
			} else if (stage == 2) {
				if (left <= 1) stage = 3;
				else left--;
			}
			sound.tick(level);
			return stage == 3;
		}
	}

	// ---- Presence: Deep ----

	private final class Deep {
		final List<Prop> props = new ArrayList<>();
		final List<Prop> extra = new ArrayList<>();
		int owner;
		boolean ownerSet;
		boolean hot;
		double spin;
		int tick;
		double spread = 1.0;
		KitCore.Playing turnSound;

		int enrageTicks() {
			return 52;
		}

		Prop orb(BossContext cx, String item, Vec3 at, float scale, int glow) {
			return KitCore.Prop.spawnAt(cx.level(), "item:" + item, at, 0.0f, 0.0f, Pose.sized(scale),
				Style.glowing(glow).glide(2));
		}

		void ensure(BossContext cx) {
			if (!props.isEmpty() || tick % 10 != 0) return;
			Vec3 feet = cx.position();
			if (feet == null) return;
			int glow = hot ? 0xAA55FF : 0x33FFFF;
			String[] items = {"minecraft:heart_of_the_sea", "minecraft:prismarine_crystals",
				"minecraft:prismarine_crystals"};
			float[] scales = {1.4f, 1.0f, 1.0f};
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * Math.PI * 2.0;
				Vec3 at = new Vec3(feet.x + 2.4 * Math.cos(a), feet.y + 2.2, feet.z + 2.4 * Math.sin(a));
				Prop p = orb(cx, items[i], at, scales[i], glow);
				if (p != null) props.add(p);
			}
			spread = 1.0;
		}

		void place(BossContext cx, double radius, double lift) {
			Vec3 feet = cx.position();
			if (feet == null) return;
			int n = Math.max(1, props.size());
			for (int i = 0; i < props.size(); i++) {
				double a = spin + i / (double) n * Math.PI * 2.0;
				double bob = Math.sin(tick * 0.14 + i) * 0.15;
				Vec3 at = new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
					feet.z + radius * Math.sin(a));
				float yaw = BespokeFx.yawOf(new double[] {Math.cos(a), Math.sin(a)});
				props.get(i).glideAt(cx.level(), at, yaw, 0.0f, true);
			}
			int m = Math.max(1, extra.size());
			for (int i = 0; i < extra.size(); i++) {
				double a = -spin * 1.35 + i / (double) m * Math.PI * 2.0;
				Vec3 at = new Vec3(feet.x + radius * 1.6 * Math.cos(a), feet.y + lift * 0.8,
					feet.z + radius * 1.6 * Math.sin(a));
				extra.get(i).glideAt(cx.level(), at);
			}
		}

		void arrive(BossContext cx, Rng rng) {
			owner = cx.entity().getId();
			ownerSet = true;
			ensure(cx);
			tick = 1;
			Vec3 feet = cx.position();
			if (feet == null) return;
			Vec3 at = BespokeFx.up(feet, 0.1);
			BespokeFx.stage(cx.level(), KitCore.scoreEffect(BespokeFx.up(feet, 1.5), ARRIVE_SCORE));
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, 8.0, 18, BespokeFx.dust(ABYSS, 1.7f))
				.trail(Look.of("minecraft:bubble")));
			BespokeFx.stage(cx.level(), new KitCore.Column(at, 6.0, 0.9, 16, 26,
				Look.of("minecraft:bubble").spread(0.25, 0.4, 0.25)));
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(1.2, 0.6, 1.2).count(24),
				BespokeFx.up(feet, 1.0));
		}

		void tick(BossContext cx, boolean enraged, double size, Rng rng) {
			if (!ownerSet) {
				owner = cx.entity().getId();
				ownerSet = true;
			}
			pylons.tick(cx);
			if (enraged && !hot) {
				hot = true;
				for (Prop p : props) p.removeAt(cx.level());
				props.clear();
				tick = 0;
			}
			ensure(cx);
			tick++;
			spin += hot ? 0.2 : 0.1;
			if (tick % 2 == 0) {
				double radius = (enraged ? 2.8 : 2.4) * spread;
				place(cx, radius, 2.2);
			}
			if (tick % 4 == 0) {
				Vec3 feet = cx.position();
				if (feet != null) {
					BespokeFx.puff(cx.level(), Look.of("minecraft:bubble").spread(0.8, 0.5, 0.8).count(1),
						BespokeFx.up(feet, 1.4));
					if (rng.unit() < 0.3) {
						BespokeFx.puff(cx.level(), BespokeFx.dust(ABYSS, 1.2f).spread(0.7, 0.5, 0.7).count(1),
							BespokeFx.up(feet, 1.0));
					}
					if (pylons.count() > 0) {
						BespokeFx.puff(cx.level(), BespokeFx.dust(CURSE, 1.4f).spread(0.9, 0.8, 0.9).count(2),
							BespokeFx.up(feet, 1.8));
						if (rng.unit() < 0.4) {
							BespokeFx.puff(cx.level(), Look.of("minecraft:reverse_portal").spread(0.7, 0.7, 0.7)
								.count(2), BespokeFx.up(feet, 1.6));
						}
					}
				}
			}
		}

		void enrage(BossContext cx, int t, Rng rng) {
			ensure(cx);
			Vec3 feet = cx.position();
			if (feet == null) return;
			Vec3 at = BespokeFx.up(feet, 0.1);
			if (t == 0) {
				turnSound = new KitCore.Playing(TURN_SCORE);
				BespokeFx.stage(cx.level(), new KitCore.Vortex(feet, 10.0, 7.0, 46, 7, true,
					BespokeFx.dust(CURSE, 1.5f)));
			}
			if (turnSound != null && !turnSound.tick(cx.level(), BespokeFx.up(feet, 1.8))) turnSound = null;
			tick++;
			if (t < 40) spread = 1.0 + 2.0 * BespokeFx.easeOut(t / 30.0);
			else spread = 1.0 + 2.0 * (1.0 - BespokeFx.easeIn((t - 40) / 6.0));
			if (t % 2 == 0) place(cx, 2.4 * spread, 2.2 + 0.5 * (spread - 1.0));
			if (t == 40 && extra.isEmpty()) {
				hot = true;
				for (int i = 0; i < 3; i++) {
					double a = i / 3.0 * Math.PI * 2.0;
					Vec3 spot = new Vec3(feet.x + 3.4 * Math.cos(a), feet.y + 1.6, feet.z + 3.4 * Math.sin(a));
					Prop p = orb(cx, "minecraft:prismarine_crystals", spot, 0.9f, 0xAA55FF);
					if (p != null) extra.add(p);
				}
			}
			if (t == 44) {
				BespokeFx.flash(cx.level(), BespokeFx.up(feet, 1.8), GLINT);
				blastDeep(cx, BespokeFx.up(feet, 1.2), 6.0f, "minecraft:explosion_emitter");
				BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, 15.0, 18, BespokeFx.dust(ABYSS, 1.8f))
					.trail(Look.of("minecraft:bubble")));
				BespokeFx.stage(cx.level(), new KitCore.Column(at, 11.0, 1.0, 6, 16,
					Look.of("minecraft:bubble").spread(0.25, 0.45, 0.25)));
			}
		}

		void death(BossContext cx, boolean last, Rng rng) {
			Vec3 feet = cx.position();
			if (feet == null) return;
			Vec3 at = BespokeFx.up(feet, 0.1);
			for (Prop p : props) p.removeAt(cx.level());
			props.clear();
			for (Prop p : extra) p.removeAt(cx.level());
			extra.clear();
			pylons.clearBoss(cx);
			BespokeFx.stage(cx.level(), KitCore.scoreEffect(BespokeFx.up(feet, 1.6), DEATH_SCORE));
			BespokeFx.stage(cx.level(), new KitCore.Column(at, 10.0, 0.9, 18, 36,
				Look.of("minecraft:bubble").spread(0.25, 0.45, 0.25)));
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, last ? 14.0 : 7.0, 20,
				BespokeFx.dust(ABYSS, 1.8f)).trail(Look.of("minecraft:splash")));
			BespokeFx.blast(cx.level(), null, BespokeFx.up(feet, 1.4), last ? 6.0f : 3.0f, "minecraft:explosion",
				"minecraft:entity.elder_guardian.death",
				new Object[] {"minecraft:splash", 3}, new Object[] {"minecraft:bubble", 3},
				new Object[] {"minecraft:reverse_portal", 1});
			if (last) {
				KitCore.Debris.burstAt(cx.level(), "minecraft:prismarine_bricks", at, 7, 0.55, 0.28f, rng);
			}
		}

		void cleanUp(BossContext cx) {
			for (Prop p : props) p.removeAt(cx.level());
			props.clear();
			for (Prop p : extra) p.removeAt(cx.level());
			extra.clear();
			if (ownerSet) pylons.clearBoss(cx);
		}
	}

	// ---- death / cleanup ----

	private void die(BossContext cx, boolean rises) {
		if (dead) return;
		dead = true;
		state = STATE_DEAD;
		if (attack != null) {
			attack.cleanUp(cx);
			attack = null;
		}
		if (cx.entity() instanceof Mob m) pause(m, false);
		bar.removeAll();
		boolean last = !rises || lastPhase();
		if (deep != null) {
			deep.death(cx, last, rng);
			deep.cleanUp(cx);
			deep = null;
		}
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), cx.position(), def.speaker("Ancient Guardian"), def.deathLine, def.textColor, REACH);
		if (rises && !lastPhase()) {
			Phases.takeFair(cx.entity().getId());
			int next = phase + 1;
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			int jitter = (int) (rng.unit() * Math.max(0, Math.round(cfg.d("transition", "jitter_seconds", 2.0) * 20.0)));
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:elder_guardian",
				cx.position(), next, nextDef.delay + jitter);
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker("Ancient Guardian");
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.RisingTide();
			Phases.schedule(rise);
		}
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (dead) return;
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		die(cx, !lastPhase() && !hard);
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return lastPhase();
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
		if (cx.entity() instanceof Mob m) pause(m, false);
		bar.removeAll();
		if (deep != null) {
			deep.cleanUp(cx);
			deep = null;
		} else {
			pylons.clearBoss(cx);
		}
		Phases.guard(cx.entity().getId(), false);
		LivingEntity e = cx.entity();
		Phases.clearSize(e);
		e.setPermanentlyInvulnerable(false);
		e.removeEffect(MobEffects.WATER_BREATHING);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 0.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0.0);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, 0.0);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, 8.0);
	}
}
