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
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.phys.Vec3;

/** Rift Evoker: exact port of {@code rust/src/bosses/evoker/**} and its {@code common::mob} brain. */
public final class EvokerBoss implements BossBrain {
	private static final String NAME = "evoker";
	private static final double REACH = 40.0;
	private static final String VOICE = "minecraft:entity.evoker.ambient";
	private static final int FIRST_COOLDOWN = 40;
	private static final int LOCK = 8;
	private static final int JADE = 0x2FD3A0;
	private static final int BONE = 0xFFF2C2;
	private static final int ASH = 0x8A8F8C;
	private static final Look AIM = BespokeFx.dust(JADE, 1.5f);
	private static final Look LOCKED = BespokeFx.dust(BONE, 1.8f);

	private static final List<Phases.PhaseSpec> PHASE_SPECS = List.of(
		new Phases.PhaseSpec("phase_1", "Rift Evoker", "white", 25.0, null,
			"The word goes on|You have silenced me, but the word still speaks through my totem.",
			"", "", "dark_purple", 1.74,
			"I spoke a word the Rift answered, and I have not stopped."),
		new Phases.PhaseSpec("phase_2", "Rift Evoker", "purple", 75.0, 5.0,
			"The rite is over, and the silence is mine at last.",
			"The Rite Continues", "The totem holds the word", "dark_red", 1.74,
			"The Rift is still listening, and I will finish what I began."));

	private static final Note[] ARRIVE_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.ambient", 0.6f, 4.0f),
		BespokeFx.hit(0, "block.beacon.activate", 0.6f, 3.0f),
		BespokeFx.roll(4, "entity.evoker.cast_spell", 0.55f, 3.0f, 3, 5, 0.08f),
		BespokeFx.hit(24, "block.end_portal_frame.fill", 0.5f, 3.0f));
	private static final Note[] TURN_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_wololo", 0.5f, 4.5f),
		BespokeFx.roll(0, "block.respawn_anchor.charge", 0.5f, 3.0f, 5, 8, 0.12f),
		BespokeFx.hit(40, "entity.evoker.prepare_attack", 0.5f, 4.0f),
		BespokeFx.hit(44, "block.beacon.deactivate", 0.5f, 4.0f),
		BespokeFx.hit(46, "entity.evoker.cast_spell", 0.5f, 4.0f));
	private static final Note[] DEATH_SCORE = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.death", 0.5f, 4.0f),
		BespokeFx.hit(0, "block.beacon.deactivate", 0.5f, 4.0f),
		BespokeFx.roll(6, "entity.evoker.cast_spell", 0.6f, 2.5f, 4, 6, -0.06f),
		BespokeFx.hit(30, "item.totem.use", 0.6f, 3.0f));
	private static final Note[] OPEN_RUNES = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_attack", 0.5f, 4.0f),
		BespokeFx.hit(0, "entity.evoker.cast_spell", 0.55f, 3.0f),
		BespokeFx.roll(5, "entity.illusioner.cast_spell", 0.6f, 2.5f, 4, 6, 0.06f));
	private static final Note[] ERUPT_RUNES = BespokeFx.score(
		BespokeFx.hit(0, "block.conduit.activate", 0.7f, 3.0f),
		BespokeFx.hit(0, "entity.evoker.cast_spell", 0.52f, 3.5f),
		BespokeFx.hit(2, "block.respawn_anchor.deplete", 0.55f, 3.0f));
	private static final Note[] SILENCED_RUNES = BespokeFx.score(
		BespokeFx.hit(0, "block.beacon.deactivate", 0.6f, 3.0f),
		BespokeFx.hit(3, "entity.evoker.ambient", 0.65f, 3.0f));
	private static final Note[] OPEN_CHASE = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_attack", 0.55f, 4.0f),
		BespokeFx.roll(3, "block.bone_block.place", 0.75f, 3.0f, 4, 3, 0.07f));
	private static final Note[] ERUPT_CHASE = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker_fangs.attack", 0.5f, 3.5f),
		BespokeFx.hit(0, "block.bone_block.break", 0.7f, 2.5f),
		BespokeFx.hit(1, "block.stone.break", 0.85f, 2.0f));
	private static final Note[] OPEN_JAWS = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_summon", 0.55f, 3.5f),
		BespokeFx.hit(0, "entity.evoker.ambient", 0.6f, 3.0f),
		BespokeFx.roll(5, "block.bone_block.place", 0.7f, 2.8f, 4, 4, 0.08f));
	private static final Note[] CLOSE_JAWS = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_wololo", 0.5f, 3.5f),
		BespokeFx.hit(0, "entity.evoker_fangs.attack", 0.6f, 3.2f),
		BespokeFx.roll(3, "block.bone_block.break", 0.7f, 2.5f, 5, 4, 0.07f),
		BespokeFx.hit(12, "block.anvil.land", 0.6f, 3.0f));
	private static final Note[] OPEN_WOLOLO = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_wololo", 0.5f, 4.0f),
		BespokeFx.hit(0, "entity.evoker.cast_spell", 0.6f, 3.0f),
		BespokeFx.roll(8, "entity.illusioner.cast_spell", 0.6f, 2.5f, 3, 6, 0.06f));
	private static final Note[] RELEASE_WOLOLO = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_wololo", 0.55f, 4.5f),
		BespokeFx.hit(0, "block.beacon.activate", 0.5f, 4.0f),
		BespokeFx.hit(1, "entity.illusioner.cast_spell", 0.5f, 3.5f),
		BespokeFx.hit(3, "entity.evoker.cast_spell", 0.5f, 4.0f));
	private static final Note[] OPEN_RING = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_attack", 0.55f, 4.0f),
		BespokeFx.hit(0, "entity.evoker.cast_spell", 0.6f, 3.0f),
		BespokeFx.roll(6, "entity.evoker_fangs.attack", 0.6f, 2.5f, 3, 5, 0.06f));
	private static final Note[] ERUPT_RING = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker_fangs.attack", 0.5f, 4.0f),
		BespokeFx.hit(0, "block.bone_block.break", 0.65f, 3.0f),
		BespokeFx.hit(1, "entity.generic.explode", 0.85f, 2.0f));
	private static final Note[] OPEN_SPIRAL = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker.prepare_wololo", 0.45f, 4.5f),
		BespokeFx.hit(0, "entity.evoker.prepare_summon", 0.5f, 3.5f),
		BespokeFx.roll(6, "entity.evoker.cast_spell", 0.55f, 3.0f, 5, 5, 0.05f));
	private static final Note[] ERUPT_SPIRAL = BespokeFx.score(
		BespokeFx.hit(0, "entity.evoker_fangs.attack", 0.55f, 3.5f),
		BespokeFx.hit(0, "block.bone_block.break", 0.65f, 2.5f),
		BespokeFx.hit(2, "block.stone.break", 0.8f, 2.0f));

	private static final int STATE_IDLE = 0;
	private static final int STATE_RECOVERING = 1;
	private static final int STATE_ATTACKING = 2;
	private static final int STATE_ENRAGE = 3;
	private static final int STATE_DEAD = 4;

	private final Rng rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("Rift Evoker", BossEvent.BossBarColor.WHITE);
	private final BespokeFx.Cadence cadence = new BespokeFx.Cadence();
	private Halo halo;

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

	public EvokerBoss(LivingEntity entity) {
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
		double sizes = KitCore.scaleFor(new BespokeHost(cx), NAME, "phase_1", 1.74);
		return sizes / 1.74;
	}

	private double bulk(BossContext cx) {
		return scaled(cx);
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 40.0, false, false, 24.0, players, REACH);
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
		double[] hide = BespokeUtil.bossHide(NAME, cfg.d("body", "base_armor", 9.0),
			cfg.d("body", "base_toughness", 5.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR, hide[0]);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, hide[1]);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, cfg.d("body", "knockback_resistance", 0.5));
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("body", "melee_damage", 7.0));
	}

	private void dress(LivingEntity e) {
		ItemStack staff = new ItemStack(Items.BLAZE_ROD);
		staff.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Riftwood Staff"));
		try {
			var reg = e.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
			mut.set(reg.getOrThrow(Enchantments.UNBREAKING), 3);
			staff.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
		} catch (Throwable ignored) {
		}
		e.setItemSlot(EquipmentSlot.MAINHAND, staff);
		ItemStack totem = new ItemStack(Items.TOTEM_OF_UNDYING);
		totem.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("The Rite's Promise"));
		e.setItemSlot(EquipmentSlot.OFFHAND, totem);
	}

	private static void noGearDrops(BossContext cx, LivingEntity e) {
		CompoundTag nbt = new CompoundTag();
		ListTag armor = new ListTag();
		for (int i = 0; i < 4; i++) armor.add(FloatTag.valueOf(0.0f));
		ListTag hands = new ListTag();
		for (int i = 0; i < 2; i++) hands.add(FloatTag.valueOf(0.0f));
		nbt.put("ArmorDropChances", armor);
		nbt.put("HandDropChances", hands);
		Fx.mergeEntityNbt(cx.server(), e, nbt);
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
		dress(e);
		noGearDrops(cx, e);
		halo = new Halo();
		Phases.Phase def = currentPhase();
		if (saved == null) {
			BossUtil.say(cx.level(), e.position(), def.speaker("Rift Evoker"), def.riseLine, def.textColor, REACH);
		}
		if (saved == null || risingNow) halo.arrive(cx, rng);
		Phases.applyName(e, def);
		Phases.applySize(e, def);
		refreshHealth(cx, true);
		if (risingNow) {
			rising = true;
			riseTick = 0;
		} else {
			rising = false;
		}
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
			def.barColor == null ? BossEvent.BossBarColor.WHITE : def.barColor, !rising && def.barColor != null);
	}

	// ---- targeting ----

	private LivingEntity resolve(BossContext cx, UUID id) {
		if (id == null) return null;
		for (Player p : cx.level().players()) {
			if (p.getUUID().equals(id)) return p;
		}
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

	private static Vec3 landing(BossContext cx, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	private static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 ground = BespokeFx.up(at, 0.12);
		int n = Math.max(12, Math.min(52, (int) (radius * 8.0)));
		List<Vec3> points = new ArrayList<>(BespokeFx.ring(ground, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.22, radius * grow);
		points.addAll(BespokeFx.ring(ground, inner, (int) (n * grow) + 4, left * 0.15));
		return points;
	}

	private static List<Vec3> runePoints(Vec3 at, double radius, int left, int total) {
		List<Vec3> points = markPoints(at, radius, left, total);
		Vec3 ground = BespokeFx.up(at, 0.12);
		for (int i = 0; i < 4; i++) {
			double a = i * Math.PI / 2.0 + 0.4;
			points.add(new Vec3(ground.x + radius * 0.55 * Math.cos(a), ground.y,
				ground.z + radius * 0.55 * Math.sin(a)));
			points.add(new Vec3(ground.x + radius * 0.28 * Math.cos(a), ground.y,
				ground.z + radius * 0.28 * Math.sin(a)));
		}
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
			var box = new net.minecraft.world.phys.AABB(p.x - h, p.y - h, p.z - h,
				p.x + h, p.y + h, p.z + h);
			if (BossUtil.hasCollisions(cx.level(), box)) return false;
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

	private static List<Vec3> wedgePoints(Vec3 apex, double[] dir, double range, double half) {
		Vec3 ground = BespokeFx.up(apex, 0.12);
		List<Vec3> points = new ArrayList<>();
		for (double[] d : new double[][] {BespokeFx.turn(dir, half), BespokeFx.turn(dir, -half)}) {
			for (int j = 1; j <= 8; j++) {
				double r = range * j / 8.0;
				points.add(new Vec3(ground.x + d[0] * r, ground.y, ground.z + d[1] * r));
			}
		}
		for (double frac : new double[] {0.45, 0.72, 1.0}) {
			double r = range * frac;
			int n = 9;
			for (int j = 0; j < n; j++) {
				double a = -half + 2.0 * half * j / (n - 1.0);
				double[] d = BespokeFx.turn(dir, a);
				points.add(new Vec3(ground.x + d[0] * r, ground.y, ground.z + d[1] * r));
			}
		}
		return points;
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
		if (halo != null) halo.tick(cx, enraged, def.size, rng);
		updateBar(cx, def);
		e.setPermanentlyInvulnerable(attack != null && false);
		aggravate(cx);
		Phases.guard(e.getId(), !lastPhase());

		if (--refreshIn <= 0) {
			refreshIn = 20;
			attributes(cx, e);
			Phases.applyName(e, def);
			Phases.applySize(e, def);
			refreshHealth(cx, false);
		}

		if (!enraged && lastPhase() && fraction <= 0.5f && 5 < 6 && state != STATE_ENRAGE) {
			enraged = true;
			pause(mob, true);
			enrageTotal = halo != null ? halo.enrageTicks() : 54;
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
					if (stuck && attack != null) attack.cleanUp(cx);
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
					if (halo != null) halo.enrage(cx, enrageTotal - stateLeft, rng);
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
		if (phase == 0) {
			pool.add(0);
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
			case 0 -> new RuneMove(cx, rng, lastTarget, enraged, k);
			case 1 -> new ChaseMove(cx, rng, lastTarget, enraged, k);
			case 2 -> new JawsMove(cx, rng, lastTarget, enraged, k);
			case 3 -> new WololoMove(cx, rng, lastTarget, enraged, k);
			case 4 -> new RingMove(cx, rng, lastTarget, enraged, k);
			case 5 -> new SpiralMove(cx, rng, lastTarget, enraged, k);
			default -> null;
		};
		if (move != null && move instanceof InvalidCheck ic && !ic.valid()) move = null;
		if (cx.target() != null) lastTarget = cx.target().getUUID();
		if (move != null) lastAbility = pick;
		return move;
	}

	private interface InvalidCheck {
		boolean valid();
	}

	// ---- Spoken Runes ----

	private final class Rune {
		final Vec3 at;
		int left;
		int total;
		int holdTicks;
		int hold;
		boolean silenced;
		int fizzle;
		boolean warned;

		Rune(Vec3 at, int left, int holdTicks) {
			this.at = at;
			this.left = left;
			this.total = left;
			this.holdTicks = holdTicks;
		}
	}

	private final class RuneMove implements Move, InvalidCheck {
		final double k;
		final int range;
		final double radius;
		final float damage;
		final int holdTicks;
		final int fuse;
		final UUID focus;
		final List<Rune> runes = new ArrayList<>();
		final Voices sound = new Voices();
		int secondIn;
		boolean valid = true;

		RuneMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = 30;
			this.radius = cfg.d("spoken_runes", "radius", 2.1);
			this.damage = (float) cfg.d("spoken_runes", "damage", 11.0);
			this.holdTicks = Math.max(4, (int) Math.round(cfg.d("spoken_runes", "hold_seconds", 0.5) * 20.0));
			int useFuse = Math.max(LOCK + 6, (int) Math.round(cfg.d("spoken_runes", "fuse_seconds", 1.9) * 20.0));
			this.fuse = useFuse;
			double rngRange = cfg.d("spoken_runes", "range", 30.0);
			Vec3 target = aimAt(cx, focus, rngRange * 1.5);
			if (target == null) {
				valid = false;
				return;
			}
			Vec3 origin = cx.position();
			Vec3 tp = landing(cx, target);
			int count = Math.max(1, enraged ? cfg.i("spoken_runes", "runes_enraged", 5)
				: cfg.i("spoken_runes", "runes", 4));
			List<Vec3> spots = new ArrayList<>();
			spots.add(tp);
			for (int i = 1; i < count; i++) {
				Vec3 center = i % 2 == 0 ? origin : tp;
				double ring = (i % 2 == 0 ? 3.2 : 3.8) * k;
				Vec3 picked = tp;
				for (int attempt = 0; attempt < 7; attempt++) {
					double a = rng.range(0.0, Math.PI * 2.0);
					double r = rng.range(ring * 0.75, ring * 1.25);
					Vec3 raw = new Vec3(center.x + r * Math.cos(a), center.y, center.z + r * Math.sin(a));
					Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(raw, 1.5), 3.0, 7.0);
					Vec3 spot = g != null ? g : raw;
					boolean clear = true;
					for (Vec3 s : spots) {
						if (BespokeFx.flatDist(s, spot) < 2.6 * k) {
							clear = false;
							break;
						}
					}
					if (clear) {
						picked = spot;
						break;
					}
				}
				spots.add(picked);
			}
			for (int i = 0; i < spots.size(); i++) {
				int f = fuse + i * 5 + (int) (rng.unit() * 6.0);
				runes.add(new Rune(spots.get(i), f, holdTicks));
			}
			sound.play(cx.eyePosition(), OPEN_RUNES);
			secondIn = enraged ? -1 : -3;
		}

		@Override
		public boolean valid() {
			return valid;
		}

		Rune newRune(Vec3 at, int f) {
			return new Rune(at, f, holdTicks);
		}

		void erupt(BossContext cx, Vec3 at) {
			double r = radius * k;
			hitDisc(cx, at, r, 3.2 * k, at, damage, true, 0.4, 0.5, 0.5f);
			Vec3 ground = BespokeFx.up(at, 0.06);
			BespokeFx.flash(cx.level(), BespokeFx.up(at, 0.6), BONE);
			BespokeFx.blast(cx.level(), cx.entity(), BespokeFx.up(at, 0.4), 2.2f, "minecraft:explosion",
				"minecraft:block.conduit.activate",
				new Object[] {"minecraft:soul_fire_flame", 3}, new Object[] {"minecraft:enchant", 3},
				new Object[] {"minecraft:large_smoke", 1});
			BespokeFx.stage(cx.level(), new KitCore.Column(ground, 4.8 * k, 0.45 * k, 4, 7,
				Look.of("minecraft:soul_fire_flame").spread(0.1, 0.35, 0.1)));
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(ground, r + 1.8, 8, BespokeFx.dust(JADE, 1.8f))
				.trail(Look.of("minecraft:enchant")));
			sound.play(BespokeFx.up(at, 0.6), ERUPT_RUNES);
		}

		void silence(BossContext cx, Vec3 at) {
			double r = radius * k;
			BespokeFx.puff(cx.level(), Look.of("minecraft:large_smoke").spread(r * 0.4, 0.3, r * 0.4)
				.speed(0.04).count(16), BespokeFx.up(at, 0.3));
			BespokeFx.puff(cx.level(), Look.of("minecraft:poof").spread(r * 0.5, 0.2, r * 0.5)
				.speed(0.05).count(10), BespokeFx.up(at, 0.2));
			sound.play(BespokeFx.up(at, 0.4), SILENCED_RUNES);
		}

		void speakSecond(BossContext cx, Rng rng) {
			Vec3 target = aimAt(cx, focus, cfg.d("spoken_runes", "range", 30.0) * 1.5);
			if (target != null) runes.add(newRune(landing(cx, target), fuse + 6));
			Vec3 feet = cx.position();
			Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(feet, 0.6), 1.0, 4.0);
			runes.add(newRune(g != null ? g : feet, fuse));
			sound.play(cx.eyePosition(), OPEN_RUNES);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			double r = radius * k;
			List<Vec3> players = new ArrayList<>();
			for (var p : cx.fighters(64.0)) players.add(p.position());
			int i = 0;
			while (i < runes.size()) {
				Rune rune = runes.get(i);
				if (rune.silenced) {
					if (rune.fizzle > 0) {
						rune.fizzle--;
						double fade = rune.fizzle / 16.0;
						BespokeFx.draw(cx.level(), BespokeFx.dust(ASH, 1.2f),
							BespokeFx.ring(BespokeFx.up(rune.at, 0.12), r * (0.35 + 0.65 * fade), 14, 0.0));
						i++;
					} else {
						runes.remove(i);
					}
					continue;
				}
				boolean held = false;
				for (Vec3 p : players) {
					if (BespokeFx.flatDist(p, rune.at) <= r && Math.abs(p.y - rune.at.y) <= 2.5 * k) {
						held = true;
						break;
					}
				}
				if (held) {
					rune.hold++;
					if (rune.hold == 1) {
						BespokeFx.sound(cx.level(), "block.beacon.activate", BespokeFx.up(rune.at, 0.3), 0.9f, 1.8f);
					}
				} else {
					rune.hold = 0;
				}
				if (rune.hold >= rune.holdTicks) {
					runes.remove(i);
					// The silenced rune fades (Rust keeps it in place with fizzle 16).
					rune.silenced = true;
					rune.fizzle = 16;
					silence(cx, rune.at);
					runes.add(i, rune);
					i++;
					continue;
				}
				List<Vec3> points = runePoints(rune.at, r, rune.left, Math.max(1, rune.total));
				drawDanger(cx, points, rune.left);
				double hold = rune.hold / (double) Math.max(1, rune.holdTicks);
				if (hold > 0.0) {
					BespokeFx.draw(cx.level(), BespokeFx.dust(BONE, 2.0f),
						BespokeFx.ring(BespokeFx.up(rune.at, 0.15), r * (1.0 - 0.82 * hold), 16, 0.0));
				}
				if (!rune.warned && rune.left <= LOCK) {
					rune.warned = true;
					BespokeFx.sound(cx.level(), "entity.evoker.cast_spell", BespokeFx.up(rune.at, 0.5), 1.5f, 1.65f);
				}
				if (rune.left <= 1) {
					runes.remove(i);
					erupt(cx, rune.at);
				} else {
					rune.left--;
					i++;
				}
			}
			if (secondIn == -1 && runes.isEmpty()) secondIn = 12;
			if (secondIn > 0) secondIn--;
			else if (secondIn == 0) {
				secondIn = -2;
				speakSecond(cx, rng);
			}
			sound.tick(cx.level());
			return !(runes.isEmpty() && (secondIn == -3 || secondIn == -2));
		}
	}

	// ---- Fang Chase ----

	private final class ChaseMove implements Move, InvalidCheck {
		final double k;
		final float damage;
		final double radius;
		final int fangsCount;
		final double step;
		final boolean enraged;
		final UUID focus;
		final Voices sound = new Voices();
		Vec3 head;
		double[] dir;
		int placed;
		int nextIn;
		final List<double[]> fangs = new ArrayList<>(); // x,y,z,left
		boolean valid = true;

		ChaseMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.enraged = enraged;
			this.damage = (float) cfg.d("fang_chase", "damage", 11.0);
			this.radius = cfg.d("fang_chase", "radius", 2.1);
			this.step = cfg.d("fang_chase", "step_blocks", 1.7);
			String key = enraged ? "fangs_enraged" : "fangs";
			this.fangsCount = cfg.i("fang_chase", key, enraged ? 10 : 7);
			double range = cfg.d("fang_chase", "range", 30.0);
			Vec3 from = cx.position();
			Vec3 aim = aimAt(cx, focus, range * 1.5);
			if (aim == null) {
				valid = false;
				return;
			}
			this.dir = BespokeFx.flatDir(from, aim);
			Vec3 ahead = BespokeFx.ahead(from, dir, 1.2 * k);
			Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(ahead, 1.5), 3.0, 6.0);
			this.head = g != null ? g : ahead;
			sound.play(cx.eyePosition(), OPEN_CHASE);
			this.nextIn = BespokeFx.windup(rng, enraged ? 9 : 12, 8, 0.3);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void place(BossContext cx, Rng rng) {
			double range = cfg.d("fang_chase", "range", 30.0);
			Vec3 target = aimAt(cx, focus, range * 1.5);
			if (target != null) {
				double[] want = BespokeFx.flatDir(head, target);
				double dot = dir[0] * want[0] + dir[1] * want[1];
				double cross = dir[0] * want[1] - dir[1] * want[0];
				double angle = Math.atan2(cross, dot);
				double limit = enraged ? 0.40 + 0.06 : 0.40;
				dir = BespokeFx.turn(dir, Math.max(-limit, Math.min(limit, angle)));
			}
			Vec3 ahead = BespokeFx.ahead(head, dir, step * k);
			Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(ahead, 1.5), 2.5, 6.0);
			head = g != null ? g : ahead;
			fangs.add(new double[] {head.x, head.y, head.z, 12});
			placed++;
			nextIn = enraged ? 3 : 4;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (placed < fangsCount) {
				if (nextIn <= 0) place(cx, rng);
				else nextIn--;
			}
			double r = radius * k;
			int i = 0;
			while (i < fangs.size()) {
				double[] f = fangs.get(i);
				Vec3 at = new Vec3(f[0], f[1], f[2]);
				int left = (int) f[3];
				drawDanger(cx, markPoints(at, r, left, 12), left);
				if (left <= 1) {
					fangs.remove(i);
					Vec3 from = cx.position();
					hitDisc(cx, at, r, 2.8 * k, from, damage, false, 0.45, 0.55, 0.6f);
					BespokeFx.spikes(cx.level(), "minecraft:bone_block", List.of(at), (float) (2.4 * k),
						(float) (1.25 * k), 3, 8, 8, rng);
					BespokeFx.flash(cx.level(), BespokeFx.up(at, 0.5), BONE);
					sound.play(BespokeFx.up(at, 0.6), ERUPT_CHASE);
				} else {
					f[3] = left - 1;
					i++;
				}
			}
			sound.tick(cx.level());
			return placed >= fangsCount && fangs.isEmpty();
		}
	}

	// ---- Fang Jaws ----

	private final class JawsMove implements Move, InvalidCheck {
		final double k;
		final double range;
		final double length;
		final double half;
		final double wall;
		final float damage;
		final int windup;
		final int close;
		final UUID focus;
		final Voices sound = new Voices();
		int stage; // 0 aim, 1 close, 2 settle, 3 done
		int left;
		int total;
		Vec3 center;
		double[] axis;
		boolean warned;
		final Set<UUID> hit = new HashSet<>();
		boolean valid = true;

		JawsMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("fang_jaws", "range", 28.0);
			this.length = cfg.d("fang_jaws", "length", 12.0);
			this.half = cfg.d("fang_jaws", "half_width", 5.5);
			this.wall = cfg.d("fang_jaws", "wall_half", 1.05);
			this.damage = (float) cfg.d("fang_jaws", "damage", 13.0);
			int wind = (int) Math.round(cfg.d("fang_jaws", "windup_seconds", 1.15) * 20.0);
			int cl = (int) Math.round(cfg.d("fang_jaws", "close_seconds", 1.25) * 20.0);
			this.windup = enraged ? (int) Math.round(wind * 0.82) : wind;
			this.close = enraged ? (int) Math.round(cl * 0.85) : cl;
			Vec3 me = cx.position();
			Vec3 aim = aimAt(cx, focus, range * 1.5);
			if (aim == null) {
				valid = false;
				return;
			}
			this.center = landing(cx, aim);
			this.axis = BespokeFx.flatDir(me, center);
			int total = Math.max(LOCK + 4, BespokeFx.windup(rng, Math.max(this.windup - 6, LOCK + 4), 8, 0.25));
			this.left = total;
			this.total = total;
			sound.play(cx.eyePosition(), OPEN_JAWS);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		List<Vec3> corridor(Vec3 center, double[] axis) {
			double len = length * k;
			double h = half * k;
			Vec3 from = BespokeFx.up(BespokeFx.ahead(center, axis, -len / 2.0), 0.12);
			return BespokeFx.strip(from, axis, len, h, 14, 3);
		}

		Vec3 wallFrom(Vec3 center, double[] axis, double offset) {
			double len = length * k;
			double[] side = {-axis[1], axis[0]};
			Vec3 start = BespokeFx.up(BespokeFx.ahead(center, axis, -len / 2.0), 0.12);
			return BespokeFx.ahead(start, side, offset);
		}

		void burstSpikes(BossContext cx, Rng rng, Vec3 center, double[] axis, double offset) {
			double len = length * k;
			int n = Math.max(2, (int) Math.round(len / 2.2));
			Vec3 from = wallFrom(center, axis, offset);
			List<Vec3> points = new ArrayList<>();
			for (int i = 0; i < n; i++) {
				points.add(BespokeFx.ahead(from, axis, len * (i + 0.5) / n));
			}
			BespokeFx.spikes(cx.level(), "minecraft:bone_block", points, (float) (2.2 * k), (float) (0.9 * k),
				2, 8, 8, rng);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (stage == 0) {
				if (left > LOCK) {
					Vec3 target = aimAt(cx, focus, range * 1.5);
					if (target != null) {
						center = landing(cx, target);
						Vec3 me = cx.position();
						if (me != null) axis = BespokeFx.flatDir(me, center);
					}
				}
				drawDanger(cx, corridor(center, axis), left);
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(cx.level(), "entity.evoker.cast_spell", BespokeFx.up(center, 0.8), 1.6f, 1.5f);
				}
				if (left <= 1) {
					sound.play(BespokeFx.up(center, 0.8), CLOSE_JAWS);
					burstSpikes(cx, rng, center, axis, half * k);
					burstSpikes(cx, rng, center, axis, -half * k);
					stage = 1;
					left = close;
					total = close;
					hit.clear();
				} else {
					left--;
				}
			} else if (stage == 1) {
				double len = length * k;
				double h = half * k;
				double wWall = wall * k;
				double[] side = {-axis[1], axis[0]};
				double progress = 1.0 - Math.max(left - 1, 0) / (double) Math.max(1, total);
				double w = h * (1.0 - progress);
				List<Vec3> pts = new ArrayList<>();
				Vec3 fromLeft = wallFrom(center, axis, w);
				fromLeft = new Vec3(fromLeft.x, 0.12 + center.y, fromLeft.z);
				Vec3 fromRight = wallFrom(center, axis, -w);
				fromRight = new Vec3(fromRight.x, 0.12 + center.y, fromRight.z);
				pts.addAll(BespokeFx.strip(fromLeft, axis, len, wWall, 12, 3));
				pts.addAll(BespokeFx.strip(fromRight, axis, len, wWall, 12, 3));
				BespokeFx.draw(cx.level(), LOCKED, pts);
				if (left % 2 == 0) {
					for (double sign : new double[] {1.0, -1.0}) {
						Vec3 base = wallFrom(center, axis, sign * w);
						List<Vec3> line = BespokeFx.line(BespokeFx.up(base, 0.25),
							BespokeFx.up(BespokeFx.ahead(base, axis, len), 0.25), 8);
						BespokeFx.draw(cx.level(), BespokeFx.dust(0xFFF2C2, 1.3f).spread(0.12, 0.2, 0.12).count(1),
							line);
					}
				}
				double bound = Math.sqrt((len * len / 4.0) + Math.pow(h + wWall + 2.0, 2));
				Vec3 from = cx.position();
				for (LivingEntity e : BespokeFx.within(cx, center, bound, 3.4 * k)) {
					if (hit.contains(e.getUUID())) continue;
					Vec3 at = e.position();
					double rx = at.x - center.x, rz = at.z - center.z;
					double along = rx * axis[0] + rz * axis[1];
					double across = rx * side[0] + rz * side[1];
					if (Math.abs(along) > len / 2.0) continue;
					if (Math.abs(across - w) > wWall && Math.abs(across + w) > wWall) continue;
					boolean took = BespokeFx.land(cx, e, from, damage, false, 0.5, 0.35);
					hit.add(e.getUUID());
					if (took) {
						BespokeFx.puff(cx.level(), Look.of("minecraft:enchant").spread(0.3, 0.3, 0.3).count(6),
							BespokeFx.up(at, 1.0));
					}
				}
				if (left <= 1) {
					BespokeFx.flash(cx.level(), BespokeFx.up(center, 1.0), BONE);
					double len2 = length * k;
					int n = Math.max(3, (int) Math.round(len2 / 1.8));
					List<Vec3> meet = new ArrayList<>();
					for (int i = 0; i < n; i++) {
						double f = (i + 0.5) / n * len2;
						meet.add(BespokeFx.up(BespokeFx.ahead(center, axis, f - len2 / 2.0), 0.05));
					}
					BespokeFx.spikes(cx.level(), "minecraft:bone_block", meet, (float) (2.4 * k), (float) (1.0 * k),
						2, 8, 8, rng);
					BespokeFx.stage(cx.level(), new KitCore.Shockwave(BespokeFx.up(center, 0.08), h + 1.0, 9,
						BespokeFx.dust(JADE, 1.8f)).trail(Look.of("minecraft:enchant")));
					stage = 2;
					left = 8;
				} else {
					left--;
				}
			} else if (stage == 2) {
				if (left <= 1) stage = 3;
				else left--;
			}
			sound.tick(cx.level());
			return stage == 3;
		}
	}

	// ---- Wololo ----

	private final class WololoMove implements Move, InvalidCheck {
		final double k;
		final double range;
		final double halfAngle;
		final float damage;
		final float edge;
		final int windup;
		final int rollTicks;
		final UUID focus;
		final Voices sound = new Voices();
		int stage; // 0 aim, 1 roll, 2 done
		int left;
		int total;
		double[] dir;
		boolean warned;
		List<Boolean> mask = new ArrayList<>();
		int maskIn;
		boolean valid = true;

		WololoMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("wololo", "range", 12.5);
			this.halfAngle = Math.toRadians(cfg.d("wololo", "half_angle_degrees", 56.0));
			this.damage = (float) cfg.d("wololo", "damage", 10.5);
			this.edge = (float) cfg.d("wololo", "edge_share", 0.6);
			this.windup = Math.max(LOCK + 4, (int) Math.round(cfg.d("wololo", "windup_seconds", 1.2) * 20.0));
			this.rollTicks = Math.max(4, (int) Math.round(cfg.d("wololo", "roll_seconds", 0.4) * 20.0));
			Vec3 from = cx.position();
			Vec3 aim = aimAt(cx, focus, range * 2.0);
			if (aim == null) {
				valid = false;
				return;
			}
			this.dir = BespokeFx.flatDir(from, aim);
			int w = Math.max(LOCK + 2, BespokeFx.windup(rng, windup - 6, 8, 0.3));
			this.left = w;
			this.total = w;
			sound.play(cx.eyePosition(), OPEN_WOLOLO);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		void seedMask(BossContext cx, List<Vec3> points) {
			mask = new ArrayList<>();
			Vec3 mouth = cx.eyePosition();
			for (Vec3 p : points) mask.add(clearLine(cx, mouth, BespokeFx.up(p, 0.6)));
		}

		void speak(BossContext cx, double[] dir) {
			Vec3 origin = cx.position();
			Vec3 mouth = cx.eyePosition();
			double r = range * k;
			double cosHalf = Math.cos(halfAngle);
			List<LivingEntity> struck = new ArrayList<>();
			for (var p : cx.fighters(64.0)) {
				Vec3 at = p.position();
				double dx = at.x - origin.x, dz = at.z - origin.z;
				double d = Math.sqrt(dx * dx + dz * dz);
				if (d > r || d < 0.01) continue;
				if ((dx / d) * dir[0] + (dz / d) * dir[1] < cosHalf) continue;
				if (at.y < origin.y - 1.5 || at.y > origin.y + 3.2 * k) continue;
				Vec3 torso = new Vec3(at.x, at.y + 1.0, at.z);
				if (!clearLine(cx, mouth, torso)) continue;
				float fall = (float) (1.0 - (1.0 - edge) * (d / r));
				if (BespokeFx.land(cx, p, origin, damage * fall, true, 0.6, 0.4)) struck.add(p);
			}
			for (LivingEntity v : struck) {
				v.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, false, true, true));
			}
			Vec3 front = BespokeFx.ahead(origin, dir, r * 0.55);
			BespokeFx.flash(cx.level(), BespokeFx.up(front, 1.3), BONE);
			List<Vec3> frontArc = new ArrayList<>();
			for (int j = 0; j < 13; j++) {
				double a = -halfAngle + 2.0 * halfAngle * j / 12.0;
				double[] d = BespokeFx.turn(dir, a);
				frontArc.add(new Vec3(origin.x + d[0] * r * 0.55, origin.y + 1.3, origin.z + d[1] * r * 0.55));
			}
			BespokeFx.draw(cx.level(), Look.of("minecraft:enchant").spread(0.2, 0.3, 0.2).count(2), frontArc);
			BespokeFx.stage(cx.level(), new KitCore.Column(BespokeFx.up(front, 0.05), 3.5 * k, 0.8 * k, 5, 6,
				BespokeFx.dust(JADE, 1.8f).spread(0.3, 0.4, 0.3)));
			sound.play(mouth, RELEASE_WOLOLO);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (stage == 0) {
				Vec3 apex = cx.position();
				double r = range * k;
				if (left > LOCK) {
					Vec3 aim = aimAt(cx, focus, range * 2.0);
					if (aim != null) dir = BespokeFx.flatDir(apex, aim);
				}
				List<Vec3> points = wedgePoints(apex, dir, r, halfAngle);
				if (mask.size() != points.size() || maskIn <= 0) {
					seedMask(cx, points);
					maskIn = 2;
				} else {
					maskIn--;
				}
				List<Vec3> visible = new ArrayList<>();
				for (int i = 0; i < points.size(); i++) {
					if (i >= mask.size() || mask.get(i)) visible.add(points.get(i));
				}
				drawDanger(cx, visible, left);
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(cx.level(), "entity.evoker.cast_spell", BespokeFx.up(apex, 1.5 * k), 1.6f, 1.6f);
				}
				if (left <= 1) {
					speak(cx, dir);
					stage = 1;
					left = rollTicks;
					total = rollTicks;
				} else {
					left--;
				}
			} else if (stage == 1) {
				Vec3 apex = cx.position();
				double r = range * k;
				double progress = 1.0 - Math.max(left - 1, 0) / (double) Math.max(1, total);
				double radius = r * BespokeFx.easeOut(progress);
				List<Vec3> arc = new ArrayList<>();
				for (int j = 0; j < 11; j++) {
					double a = -halfAngle + 2.0 * halfAngle * j / 10.0;
					double[] d = BespokeFx.turn(dir, a);
					arc.add(new Vec3(apex.x + d[0] * radius, apex.y + 0.15, apex.z + d[1] * radius));
				}
				Vec3 mouth = cx.eyePosition();
				List<Vec3> shown = new ArrayList<>();
				for (Vec3 p : arc) {
					if (clearLine(cx, mouth, BespokeFx.up(p, 0.8))) shown.add(p);
				}
				BespokeFx.draw(cx.level(), BespokeFx.dust(0xFFF2C2, 1.9f), shown);
				if (left % 2 == 0) {
					List<Vec3> shouts = new ArrayList<>();
					for (int i = 0; i < shown.size(); i += 2) shouts.add(BespokeFx.up(shown.get(i), 0.6));
					BespokeFx.draw(cx.level(), Look.of("minecraft:enchant").spread(0.15, 0.3, 0.15).count(1), shouts);
				}
				if (left <= 1) stage = 2;
				else left--;
			}
			sound.tick(cx.level());
			return stage == 2;
		}
	}

	// ---- Fang Ring ----

	private final class RingMove implements Move, InvalidCheck {
		final double k;
		final double range;
		final double ringRadius;
		final double fangRadius;
		final int fangCount;
		final float damage;
		final UUID focus;
		final Voices sound = new Voices();
		Vec3 at;
		int left;
		int total;
		int wave = 1;
		final int waves;
		boolean warned;
		int doneIn;
		double spin;
		boolean valid = true;

		RingMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.focus = focus;
			this.range = cfg.d("fang_ring", "range", 28.0);
			this.ringRadius = cfg.d("fang_ring", "ring_radius", 3.5);
			this.fangRadius = cfg.d("fang_ring", "fang_radius", 1.55);
			this.fangCount = cfg.i("fang_ring", "fangs", 8);
			this.damage = (float) cfg.d("fang_ring", "damage", 12.0);
			this.waves = enraged ? 2 : 1;
			Vec3 target = aimAt(cx, focus, range * 1.5);
			if (target == null) {
				valid = false;
				return;
			}
			this.at = landing(cx, target);
			int w = (int) Math.round(cfg.d("fang_ring", "windup_seconds", 1.35) * 20.0);
			int total = BespokeFx.windup(rng, Math.max(w - 8, LOCK + 4), 10, 0.3);
			this.left = total;
			this.total = total;
			this.spin = rng.range(0.0, Math.PI * 2.0);
			sound.play(cx.eyePosition(), OPEN_RING);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		List<Vec3> fangSpots() {
			double ring = ringRadius * k;
			int n = Math.max(1, fangCount);
			List<Vec3> out = new ArrayList<>(n);
			for (int i = 0; i < n; i++) {
				double a = spin + i / (double) n * Math.PI * 2.0;
				out.add(new Vec3(at.x + ring * Math.cos(a), at.y, at.z + ring * Math.sin(a)));
			}
			return out;
		}

		void erupt(BossContext cx, Rng rng) {
			List<Vec3> spots = fangSpots();
			double radius = fangRadius * k;
			Vec3 from = cx.position();
			for (Vec3 spot : spots) {
				hitDisc(cx, spot, radius, 2.8 * k, from, damage, false, 0.45, 0.55, 0.65f);
			}
			BespokeFx.spikes(cx.level(), "minecraft:bone_block", spots, (float) (2.3 * k), (float) (1.1 * k), 3, 8, 8,
				rng);
			BespokeFx.flash(cx.level(), BespokeFx.up(at, 0.8), BONE);
			BespokeFx.puff(cx.level(), BespokeFx.dust(JADE, 1.7f).spread(2.4 * k, 0.3, 2.4 * k).count(14),
				BespokeFx.up(at, 0.4));
			sound.play(BespokeFx.up(at, 0.5), ERUPT_RING);
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (doneIn > 0) {
				doneIn--;
				if (doneIn == 0) {
					sound.tick(cx.level());
					return true;
				}
			}
			if (left > 0) {
				double radius = fangRadius * k;
				if (wave == 1 && left > LOCK) {
					Vec3 target = aimAt(cx, focus, range * 1.5);
					if (target != null) at = landing(cx, target);
				}
				for (Vec3 spot : fangSpots()) {
					drawDanger(cx, markPoints(spot, radius, left, total), left);
				}
				if (!warned && left <= LOCK) {
					warned = true;
					BespokeFx.sound(cx.level(), "entity.evoker.cast_spell", BespokeFx.up(at, 0.8), 1.6f, 1.45f);
				}
				left--;
				if (left <= 0) {
					erupt(cx, rng);
					if (wave < waves) {
						wave++;
						total = 12;
						left = 12;
						warned = false;
					} else {
						doneIn = 5;
					}
				}
			}
			sound.tick(cx.level());
			return false;
		}
	}

	// ---- Rite Unbound ----

	private final class SpiralMove implements Move, InvalidCheck {
		final double k;
		final double reach;
		final int pairs;
		final double fangRadius;
		final float damage;
		final double spin;
		final Voices sound = new Voices();
		double angle;
		int placed;
		int nextIn;
		final List<double[]> fangs = new ArrayList<>();
		boolean valid = true;

		SpiralMove(BossContext cx, Rng rng, UUID focus, boolean enraged, double k) {
			this.k = k;
			this.reach = cfg.d("rite_unbound", "reach", 10.5);
			this.pairs = cfg.i("rite_unbound", "pairs", 14);
			this.fangRadius = cfg.d("rite_unbound", "fang_radius", 1.65);
			this.damage = (float) cfg.d("rite_unbound", "damage", 11.0);
			this.spin = Math.toRadians(cfg.d("rite_unbound", "spin_degrees", 24.0));
			if (cx.position() == null) {
				valid = false;
				return;
			}
			this.angle = rng.range(0.0, Math.PI * 2.0);
			this.nextIn = BespokeFx.windup(rng, 14, 8, 0.25);
			sound.play(cx.eyePosition(), OPEN_SPIRAL);
		}

		@Override
		public boolean valid() {
			return valid;
		}

		Vec3 snap(BossContext cx, Vec3 spot) {
			Vec3 g = BossUtil.groundBelow(cx.level(), BespokeFx.up(spot, 1.5), 2.5, 6.0);
			return g != null ? g : spot;
		}

		void placePair(BossContext cx) {
			Vec3 feet = cx.position();
			if (feet == null) return;
			double total = Math.max(1, pairs);
			double inner = 1.5 * k;
			double outer = reach * k;
			double r = inner + (outer - inner) * (placed / total);
			angle += spin;
			for (int arm = 0; arm < 2; arm++) {
				double a = angle + arm * Math.PI;
				Vec3 spot = new Vec3(feet.x + r * Math.cos(a), feet.y, feet.z + r * Math.sin(a));
				Vec3 at = snap(cx, spot);
				fangs.add(new double[] {at.x, at.y, at.z, 12});
			}
			placed++;
			nextIn = 3;
		}

		@Override
		public boolean tick(BossContext cx, Rng rng) {
			if (placed < pairs) {
				if (nextIn <= 0) placePair(cx);
				else nextIn--;
			}
			double radius = fangRadius * k;
			int i = 0;
			while (i < fangs.size()) {
				double[] f = fangs.get(i);
				Vec3 at = new Vec3(f[0], f[1], f[2]);
				int left = (int) f[3];
				drawDanger(cx, markPoints(at, radius, left, 12), left);
				if (left <= 1) {
					fangs.remove(i);
					Vec3 from = cx.position();
					hitDisc(cx, at, radius, 2.8 * k, from, damage, false, 0.4, 0.5, 0.65f);
					BespokeFx.spikes(cx.level(), "minecraft:bone_block", List.of(at), (float) (2.2 * k),
						(float) (1.05 * k), 3, 7, 7, rng);
					BespokeFx.flash(cx.level(), BespokeFx.up(at, 0.5), BONE);
					sound.play(BespokeFx.up(at, 0.5), ERUPT_SPIRAL);
				} else {
					f[3] = left - 1;
					i++;
				}
			}
			sound.tick(cx.level());
			return placed >= pairs && fangs.isEmpty();
		}
	}

	// ---- Presence: Halo ----

	private final class Halo {
		Prop totem;
		final List<Prop> extra = new ArrayList<>();
		double spin;
		int tick;
		boolean hot;
		double spread = 1.0;
		KitCore.Playing turnSound;

		int enrageTicks() {
			return 54;
		}

		Prop totemProp(BossContext cx, Vec3 at, float scale, boolean hotGlow) {
			int glow = hotGlow ? 0xFFAA00 : 0x55FF88;
			return KitCore.Prop.spawnAt(cx.level(), "item:minecraft:totem_of_undying", at, 0.0f, 0.0f,
				Pose.sized(scale), Style.glowing(glow).glide(2));
		}

		void ensure(BossContext cx) {
			if (totem != null || tick % 10 != 0) return;
			Vec3 feet = cx.position();
			if (feet == null) return;
			double size = scaled(cx);
			Vec3 at = BespokeFx.up(feet, 1.8 * size);
			totem = totemProp(cx, at, (float) (1.1 * size), hot);
			spread = 1.0;
		}

		void place(BossContext cx, double radius, double lift) {
			Vec3 feet = cx.position();
			if (feet == null) return;
			double size = scaled(cx);
			int n = 1 + extra.size();
			for (int i = 0; i < n; i++) {
				double a = spin + i / (double) n * Math.PI * 2.0;
				double bob = Math.sin(tick * 0.15 + i) * 0.08 * size;
				Vec3 at = new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob, feet.z + radius * Math.sin(a));
				if (i == 0) {
					if (totem != null) totem.glideAt(cx.level(), at);
				} else if (i - 1 < extra.size()) {
					extra.get(i - 1).glideAt(cx.level(), at);
				}
			}
		}

		void arrive(BossContext cx, Rng rng) {
			ensure(cx);
			tick = 1;
			Vec3 feet = cx.position();
			if (feet == null) return;
			double size = scaled(cx);
			Vec3 at = BespokeFx.up(feet, 0.1);
			BespokeFx.stage(cx.level(), KitCore.scoreEffect(BespokeFx.up(feet, 1.4 * size), ARRIVE_SCORE));
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, 6.0 * size, 16, BespokeFx.dust(JADE, 1.7f))
				.trail(Look.of("minecraft:enchant")));
			BespokeFx.stage(cx.level(), new KitCore.Column(at, 3.6 * size, 0.6 * size, 10, 16,
				Look.of("minecraft:enchant").spread(0.2, 0.3, 0.2)));
		}

		void tick(BossContext cx, boolean enraged, double size, Rng rng) {
			ensure(cx);
			tick++;
			double speed = enraged ? 0.2 : 0.1;
			spin += speed;
			if (tick % 2 == 0) {
				double radius = (enraged ? 1.9 : 1.5) * size * spread;
				place(cx, radius, 1.8 * size);
			}
			if (tick % 4 == 0) {
				Vec3 feet = cx.position();
				if (feet != null) {
					Vec3 body = BespokeFx.up(feet, 1.0 * size);
					BespokeFx.puff(cx.level(), BespokeFx.dust(JADE, 1.2f)
						.spread(0.45 * size, 0.5, 0.45 * size).count(1), body);
					if (rng.unit() < 0.3) {
						BespokeFx.puff(cx.level(), Look.of("minecraft:enchant").spread(0.5, 0.6, 0.5).count(2),
							BespokeFx.up(body, 0.9 * size));
					}
				}
			}
		}

		void enrage(BossContext cx, int t, Rng rng) {
			ensure(cx);
			Vec3 feet = cx.position();
			if (feet == null) return;
			double size = scaled(cx);
			Vec3 at = BespokeFx.up(feet, 0.1);
			if (t == 0) {
				turnSound = new KitCore.Playing(TURN_SCORE);
				BespokeFx.stage(cx.level(), new KitCore.Vortex(feet, 8.0 * size, 5.0 * size, 40, 6, true,
					Look.of("minecraft:enchant")));
			}
			if (turnSound != null && !turnSound.tick(cx.level(), BespokeFx.up(feet, 1.2 * size))) {
				turnSound = null;
			}
			spin += 0.32;
			tick++;
			if (t < 42) {
				spread = 1.0 + 2.6 * BespokeFx.easeOut(t / 28.0);
			} else {
				spread = 1.0 + 2.6 * (1.0 - BespokeFx.easeIn((t - 42) / 6.0));
			}
			if (t % 2 == 0) place(cx, 1.5 * size * spread, 1.8 * size + 0.4 * (spread - 1.0));
			if (t % 3 == 0) {
				BespokeFx.puff(cx.level(), BespokeFx.dust(JADE, 1.5f)
					.spread(0.8 * spread, 0.6, 0.8 * spread).count(8), BespokeFx.up(feet, 1.6 * size));
			}
			if (t == 42 && extra.isEmpty()) {
				for (int i = 0; i < 3; i++) {
					double a = i / 3.0 * Math.PI * 2.0;
					Vec3 spot = new Vec3(feet.x + 2.0 * size * Math.cos(a), feet.y + 1.8 * size,
						feet.z + 2.0 * size * Math.sin(a));
					hot = true;
					Prop prop = totemProp(cx, spot, (float) (0.8 * size), true);
					if (prop != null) extra.add(prop);
				}
				place(cx, 1.9 * size, 1.8 * size);
			}
			if (t == 44) {
				BespokeFx.flash(cx.level(), BespokeFx.up(feet, 1.6 * size), BONE);
				BespokeFx.blast(cx.level(), cx.entity(), BespokeFx.up(feet, 1.0), 5.0f,
					"minecraft:explosion_emitter", "minecraft:item.mace.smash_ground",
					new Object[] {"minecraft:crit", 3}, new Object[] {"minecraft:enchanted_hit", 2},
					new Object[] {"minecraft:large_smoke", 1});
				BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, 12.0 * size, 16, BespokeFx.dust(JADE, 1.8f))
					.trail(Look.of("minecraft:enchant")));
				BespokeFx.stage(cx.level(), new KitCore.Column(at, 9.0 * size, 0.8 * size, 6, 14,
					Look.of("minecraft:soul_fire_flame").spread(0.2, 0.4, 0.2)));
			}
		}

		void death(BossContext cx, boolean last, Rng rng) {
			Vec3 feet = cx.position();
			if (feet == null) return;
			double size = scaled(cx);
			Vec3 at = BespokeFx.up(feet, 0.1);
			for (Prop prop : extra) {
				Vec3 from = prop.positionAt(cx.level());
				if (from != null) {
					Vec3 v = new Vec3(rng.range(-0.15, 0.15), 0.25, rng.range(-0.15, 0.15));
					KitCore.Debris.fling(new BespokeHost(cx), "minecraft:bone_block", from, v, at.y, 0.28f, rng);
				}
				prop.removeAt(cx.level());
			}
			extra.clear();
			if (totem != null) {
				totem.removeAt(cx.level());
				totem = null;
			}
			BespokeFx.stage(cx.level(), KitCore.scoreEffect(BespokeFx.up(feet, 1.5 * size), DEATH_SCORE));
			BespokeFx.stage(cx.level(), new KitCore.Column(at, 7.0 * size, 0.6 * size, 16, 30,
				Look.of("minecraft:enchant").spread(0.2, 0.4, 0.2)));
			BespokeFx.stage(cx.level(), new KitCore.Shockwave(at, (last ? 9.0 : 5.0) * size, 18,
				BespokeFx.dust(JADE, 1.8f)).trail(Look.of("minecraft:soul_fire_flame")));
			BespokeFx.blast(cx.level(), null, BespokeFx.up(feet, 1.0), last ? 4.5f : 2.5f, "minecraft:explosion",
				"minecraft:entity.evoker.death",
				new Object[] {"minecraft:enchanted_hit", 3}, new Object[] {"minecraft:crit", 2},
				new Object[] {"minecraft:large_smoke", 1});
			KitCore.Debris.burstAt(cx.level(), "minecraft:bone_block", at, last ? 6 : 3, 0.5, 0.28f, rng);
		}

		void cleanUp(BossContext cx) {
			if (totem != null) {
				totem.removeAt(cx.level());
				totem = null;
			}
			for (Prop p : extra) p.removeAt(cx.level());
			extra.clear();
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
		if (halo != null) {
			halo.death(cx, last, rng);
			halo.cleanUp(cx);
			halo = null;
		}
		Phases.Phase def = currentPhase();
		BossUtil.say(cx.level(), cx.position(), def.speaker("Rift Evoker"), def.deathLine, def.textColor, REACH);
		if (rises && !lastPhase()) {
			Phases.takeFair(cx.entity().getId());
			int next = phase + 1;
			Phases.Phase nextDef = PHASE_SPECS.get(next).load(NAME);
			int jitter = (int) (rng.unit() * Math.max(0, Math.round(cfg.d("transition", "jitter_seconds", 2.0) * 20.0)));
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), "minecraft:evoker", cx.position(), next,
				nextDef.delay + jitter);
			rise.title = nextDef.riseTitle;
			rise.subtitle = nextDef.riseSubtitle;
			rise.color = nextDef.textColor;
			rise.reach = REACH;
			rise.speaker = nextDef.speaker("Rift Evoker");
			rise.line = nextDef.riseLine;
			rise.prelude = new BespokePreludes.SecondWord();
			Phases.schedule(rise);
		}
	}

	@Override
	public void onDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		if (dead) return;
		String type = BossUtil.damageTypeId(source);
		boolean hard = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		boolean rises = !lastPhase() && !hard;
		die(cx, rises);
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
		if (halo != null) {
			halo.cleanUp(cx);
			halo = null;
		}
		Phases.guard(cx.entity().getId(), false);
		LivingEntity e = cx.entity();
		Phases.clearSize(e);
		e.setPermanentlyInvulnerable(false);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 0.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 0.0);
		BespokeUtil.setAttr(e, Attributes.KNOCKBACK_RESISTANCE, 0.0);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, 3.0);
	}
}
