package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Bonewright / The Bonewright Ascendant: endless quiver, volleys, shots and wheel. */
public final class SkeletonBoss implements BossBrain {
	private static final String NAME = "skeleton";
	private static final double REACH = 40.0;
	private static final String PHASE_TAG = "just_another_bosses.bonewright_phase";
	private static final int FIRST_COOLDOWN = 50;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Bonewright", BossEvent.BossBarColor.WHITE);
	private final Set<UUID> helpers = new HashSet<>();
	private final List<Stuck> stuck = new ArrayList<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int rising = -1;
	private int lastMove = -1;
	private int sizeIn;
	private boolean invulnerable;
	private boolean aiPaused;
	private float lastHealth = -1;
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origTough;
	private double origAttack;

	public SkeletonBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private static final class Stuck {
		final UUID id;
		final Vec3 pos;
		int ticks;
		final int total;

		Stuck(UUID id, Vec3 pos, int ticks) {
			this.id = id;
			this.pos = pos;
			this.ticks = ticks;
			this.total = ticks;
		}
	}

	private interface Move {
		boolean tick(BossContext cx, SkeletonBoss boss, Random rng);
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

		if (rising >= 0) {
			pause(mob, true);
			riseTick(cx, mob);
			updateBar(cx);
			return;
		}
		if (e.getHealth() <= 0) {
			if (phase == 0) {
				beginRise(cx, mob);
				return;
			}
			died(cx);
			return;
		}
		if (phase == 0 && !invulnerable && e.getHealth() <= e.getMaxHealth() * 0.08) {
			beginRise(cx, mob);
			return;
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		wearArmor(cx, e);
		tickStuck(cx);

		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				attack = null;
				recover = (int) Math.round(cfg.d("boss", "recovery_seconds", 1.6) * 20);
			}
		} else if (recover > 0) {
			pause(mob, true);
			recover--;
			if (recover <= 0) cooldown = cadenceNext();
		} else {
			pause(mob, false);
			if (cooldown > 0) cooldown--;
			else {
				attack = chooseAttack(cx, e);
				if (attack == null) cooldown = 20;
			}
		}
		updateBar(cx);
	}

	private void load(BossContext cx, Mob mob) {
		loaded = true;
		cx.entity().setPermanentlyInvulnerable(false);
		LivingEntity e = cx.entity();
		origScale = BespokeUtil.attr(e, Attributes.SCALE, 1);
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 2);
		origTough = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		origAttack = BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 4);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		BespokeUtil.setScale(e, 2.11);
		BespokeUtil.setAttr(e, Attributes.ARMOR, cfg.d("boss", "base_armor", 8.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, cfg.d("boss", "base_toughness", 3.0));
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		equip(e);
		if (phase == 1) e.addTag(PHASE_TAG + "_1");
		if (phase == 0 && !e.entityTags().contains("just_another_bosses.bonewright_greeted")) {
			e.addTag("just_another_bosses.bonewright_greeted");
			BespokeUtil.chat(cx, REACH, "Still on Watch|The Rift will not let me rest, so I keep my watch. You will not pass it either.");
		}
	}

	private void equip(LivingEntity e) {
		Item[] armor = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			if (e.getItemBySlot(slots[i]).isEmpty()) e.setItemSlot(slots[i], BespokeUtil.agedArmor(armor[i], rng, false));
		}
		if (e.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) e.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
	}

	private float[][] worn = new float[4][0];

	private void wearArmor(BossContext cx, LivingEntity e) {
		float h = e.getHealth();
		if (lastHealth < 0) lastHealth = h;
		if (h < lastHealth - 0.25f) {
			float lost = lastHealth - h;
			EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
			String[] lines = {
					"The helm breaks. It was borrowed from another dead man.",
					"The chestplate splits. There is no heart left to wound.",
					"The leggings fail. The dead do not need them to stand guard.",
					"The boots crumble. I will not leave my post."
			};
			for (int i = 0; i < 4; i++) {
				ItemStack piece = e.getItemBySlot(slots[i]);
				if (piece.isEmpty()) continue;
				piece.hurtAndBreak(4 + (int) Math.min(8, lost), e, slots[i]);
				if (piece.isEmpty()) BespokeUtil.chat(cx, REACH, lines[i]);
			}
		}
		lastHealth = h;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 25.0, false, true, 20.0, players, REACH);
		return Math.max(20.0, total * (phase == 0 ? 0.35 : 0.65));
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

	private void pause(Mob mob, boolean paused) {
		if (aiPaused == paused) return;
		aiPaused = paused;
		mob.setNoAi(paused);
	}

	private void setInvulnerable(BossContext cx, boolean v) {
		invulnerable = v;
		cx.entity().setPermanentlyInvulnerable(v);
	}

	private BespokeUtil.CadenceState cadenceState;

	private int cadenceNext() {
		double rate = phase == 1 ? 1.0 + cfg.d("boss", "phase_2_attack_rate", 25.0) / 100.0 : 1.0;
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		cadenceState = c.next(rng, cfg, rate);
		return cadenceState.ticks();
	}

	private void beginRise(BossContext cx, Mob mob) {
		rising = 0;
		attack = null;
		recover = 0;
		pause(mob, true);
		setInvulnerable(cx, true);
		LivingEntity e = cx.entity();
		e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.08)));
		bar.hide(cx);
		BespokeUtil.chat(cx, REACH, "The Watch Ends|The bow is still. I can put it down at last.");
		BespokeUtil.sound(cx.level(), e, SoundEvents.SKELETON_DEATH, 4f, 0.6f);
	}

	private void riseTick(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = rising++;
		int delay = 140;
		if (t == 0) {
			BespokeUtil.chat(cx, REACH, "The Rift Opens|The Bonewright Ascendant");
			BespokeUtil.chat(cx, REACH, "The Rift splits wide, and every arrow of every watch it ever kept answers the call.");
		}
		if (t < delay) {
			if (t % 12 == 0) BespokeUtil.particles(level, ParticleTypes.CRIT, e.getX(), e.getY() + 1, e.getZ(), 10, 1.2, 1.2, 1.2, 0.04);
			return;
		}
		int rt = t - delay;
		BespokeUtil.ring(level, e.position(), 4.0, 36, 0xE8E4D8, false);
		BespokeUtil.particles(level, ParticleTypes.CRIT, e.getX(), e.getY() + 1, e.getZ(), 4, 1.2, 1.5, 1.2, 0.05);
		if (rt >= 40) {
			rising = -1;
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			lastHealth = -1;
			cooldown = FIRST_COOLDOWN;
			BespokeUtil.sound(level, e, SoundEvents.SKELETON_AMBIENT, 4f, 0.6f);
			BespokeUtil.sound(level, e, SoundEvents.WITHER_SPAWN, 3f, 0.8f);
			BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 2, 0.5, 0.5, 0.5, 0);
		}
	}

	private void died(BossContext cx) {
		dead = true;
		cleanStuck(cx);
		bar.removeAll();
		BespokeUtil.chat(cx, REACH, phase == 0 ? "The Watch Ends|The bow is still. I can put it down at last." : "The Watch Is Kept|Then let the quiver empty. I have held the line long enough.");
		LivingEntity e = cx.entity();
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		String name = phase == 0 ? "The Bonewright" : "The Bonewright Ascendant";
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.YELLOW;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), name, col, rising < 0);
	}

	private int maxArrows() {
		int base = cfg.i("endless_quiver", "max_arrows", 10);
		return phase == 1 ? base + 4 : base;
	}

	private int refireTicks() {
		int t = (int) Math.round(cfg.d("endless_quiver", "refire_seconds", 2.8) * 20);
		return phase == 1 ? (int) Math.round(t * 0.75) : t;
	}

	private void spawnStuck(BossContext cx, Vec3 pos) {
		if (stuck.size() >= maxArrows()) return;
		ServerLevel level = cx.level();
		ArmorStand stand = (ArmorStand) EntityTypes.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
		if (stand == null) return;
		BespokeUtil.tagHelper(stand);
		stand.setPos(pos.x, pos.y, pos.z);
		stand.setNoGravity(true);
		stand.setGlowingTag(true);
		stand.setCustomName(net.minecraft.network.chat.Component.literal("\u2192 Stuck Arrow"));
		stand.setCustomNameVisible(true);
		stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.ARROW));
		BespokeUtil.setMaxHealth(stand, 1.0);
		stand.setHealth(1.0f);
		level.addFreshEntity(stand);
		helpers.add(stand.getUUID());
		stuck.add(new Stuck(stand.getUUID(), pos.add(0, 0.6, 0), refireTicks()));
		BespokeUtil.sound(level, pos.x, pos.y, pos.z, SoundEvents.ARROW_HIT, 1.5f, 0.8f);
	}

	private void tickStuck(BossContext cx) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		Iterator<Stuck> it = stuck.iterator();
		while (it.hasNext()) {
			Stuck s = it.next();
			Entity en = find(level, s.id, e.position());
			if (en == null || !en.isAlive()) {
				if (en != null) en.discard();
				helpers.remove(s.id);
				it.remove();
				continue;
			}
			s.ticks--;
			// Track nearest player in range.
			ServerPlayer nearest = null;
			double best = cfg.d("endless_quiver", "refire_range", 10.0) * cfg.d("endless_quiver", "refire_range", 10.0);
			for (ServerPlayer p : cx.fighters(40)) {
				double d = p.distanceToSqr(s.pos.x, p.getY(), s.pos.z);
				if (p.getY() - s.pos.y < 8 && p.getY() - s.pos.y > -4 && d < best) {
					best = d;
					nearest = p;
				}
			}
			int wind = Math.max(1, cfg.i("endless_quiver", "refire_wind_ticks", 12));
			boolean locked = s.ticks <= wind;
			if (locked && nearest != null) {
				Vec3 dir = new Vec3(nearest.getX() - s.pos.x, 0, nearest.getZ() - s.pos.z);
				double len = Math.sqrt(best);
				if (len > 0.01) {
					dir = dir.scale(1 / len);
					double clear = BespokeUtil.clearDistance(level, s.pos, dir, Math.max(len + 2, 8));
					double showLen = Math.min(showLen(len + 2, cfg.d("endless_quiver", "refire_range", 10.0)), clear);
					BespokeUtil.strip(level, still(s.pos), dir, showLen, 0.45, 0x88BBFF, s.ticks <= 4);
				}
			}
			if (s.ticks <= 0) {
				if (nearest != null) {
					Vec3 dir = new Vec3(nearest.getX() - s.pos.x, 0, nearest.getZ() - s.pos.z);
					double len = dir.length();
					if (len > 0.01) {
						dir = dir.scale(1 / len);
						double range = cfg.d("endless_quiver", "refire_range", 10.0);
						double clear = BespokeUtil.clearDistance(level, s.pos, dir, range + 2);
						double laneLen = Math.min(range + 2, clear);
						Vec3 perp = new Vec3(-dir.z, 0, dir.x);
						float dmg = (float) cfg.d("endless_quiver", "refire_damage", 12.0);
						for (LivingEntity v : BespokeUtil.victims(cx, 40, true)) {
							Vec3 rel = v.position().subtract(s.pos);
							double along = rel.x * dir.x + rel.z * dir.z;
							double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
							if (along >= 0 && along <= laneLen && side <= 0.55 && Math.abs(v.getY() - s.pos.y) <= 3.5) {
								BespokeUtil.physical(cx, v, dmg, s.pos, 0.4, 0.15, true);
							}
						}
						BespokeUtil.sound(level, s.pos.x, s.pos.y, s.pos.z, SoundEvents.SKELETON_SHOOT, 2f, 1.1f);
						BespokeUtil.particles(level, ParticleTypes.CRIT, s.pos.x + dir.x * laneLen * 0.5, s.pos.y + 0.5, s.pos.z + dir.z * laneLen * 0.5, 12, 0.5, 0.2, 0.5, 0.05);
					}
				}
				if (en != null) en.discard();
				helpers.remove(s.id);
				it.remove();
			}
		}
	}

	private double showLen(double len, double range) {
		return Math.min(len, range);
	}

	private Vec3 still(Vec3 p) {
		return new Vec3(p.x, p.y - 0.5, p.z);
	}

	private void cleanStuck(BossContext cx) {
		for (UUID id : new ArrayList<>(helpers)) {
			Entity en = find(cx.level(), id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
		stuck.clear();
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(1.0); // volley
		moves.add(1); weights.add(1.0); // bone shot
		moves.add(2); weights.add(0.9); // knockback shot
		if (phase == 1) { moves.add(3); weights.add(1.0); } // wheel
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
				case 0 -> new VolleyMove(cx, cfg, rng, bulk(cx), this);
				case 1 -> new ShotMove(cx, cfg, bulk(cx), false, this);
				case 2 -> new ShotMove(cx, cfg, bulk(cx), true, this);
				default -> new WheelMove(cx, cfg, rng, bulk(cx), e.getHealth() / e.getMaxHealth() <= 0.5, this);
			};
			lastMove = kind;
			BespokeUtil.sound(cx.level(), e, kind == 0 ? SoundEvents.SKELETON_AMBIENT : SoundEvents.SKELETON_SHOOT, 2.5f, 0.7f);
			return m;
		}
		return null;
	}

	private static Entity find(ServerLevel level, UUID id, Vec3 around) {
		if (around == null) around = Vec3.ZERO;
		var box = new net.minecraft.world.phys.AABB(around.x - 64, around.y - 32, around.z - 64, around.x + 64, around.y + 48, around.z + 64);
		for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
		return null;
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
		cleanStuck(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising >= 0;
	}

	private static final class VolleyMove implements Move {
		final double k;
		final SkeletonBoss bossRef;
		final List<Vec3> marks = new ArrayList<>();
		final List<Integer> landAt = new ArrayList<>();
		final Set<Integer> landed = new HashSet<>();
		final List<Boolean> hitMark = new ArrayList<>();
		final int wind;
		final int fall;
		final float damage;
		final double radius;
		int tick;

		VolleyMove(BossContext cx, BespokeConfig cfg, Random rng, double k, SkeletonBoss boss) {
			this.k = k;
			this.bossRef = boss;
			this.damage = (float) cfg.d("stuck_volley", "damage", 12.0);
			this.radius = cfg.d("stuck_volley", "mark_radius", 1.0) * k;
			this.fall = cfg.i("stuck_volley", "fall_ticks", 10);
			this.wind = cfg.i("stuck_volley", "wind_up_ticks", 18) + rng.nextInt(Math.max(1, cfg.i("stuck_volley", "wind_up_jitter", 6) + 1));
			LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
			if (t == null) t = cx.entity();
			int markCount = clamp(cfg.i("stuck_volley", "marks", 5), 1, 9);
			double spread = cfg.d("stuck_volley", "spread", 2.0) * k;
			for (int i = 0; i < markCount; i++) {
				double a = i * Math.PI * 2 / markCount + rng.nextDouble() * 0.4;
				double r = i == 0 ? 0 : spread * (0.55 + rng.nextDouble() * 0.45);
				Vec3 at = BespokeUtil.groundBelow(cx.level(), t.position().add(Math.cos(a) * r, 0, Math.sin(a) * r), 3, 16);
				marks.add(at);
				landAt.add(wind + i * 5 + fall);
				hitMark.add(false);
			}
		}

		@Override
		public boolean tick(BossContext cx, SkeletonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			int t = tick;
			for (int i = 0; i < marks.size(); i++) {
				Vec3 m = marks.get(i);
				boolean falling = t >= wind + i * 5;
				boolean locked = t >= wind + i * 5 - 5;
				if (!landed.contains(i)) {
					BespokeUtil.disc(level, m, radius, 0x9AA8B8, locked);
					if (falling) {
						double p = (t - (wind + i * 5)) / (double) Math.max(1, fall);
						BespokeUtil.particles(level, ParticleTypes.CRIT, m.x, m.y + 12 * (1 - p), m.z, 3, 0.2, 0.3, 0.2, 0.02);
					}
					if (t >= landAt.get(i)) {
						landed.add(i);
						boolean any = false;
						for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
							double d = v.position().subtract(m).horizontalDistance();
							if (d <= radius + 0.35 && Math.abs(v.getY() - m.y) <= 3.0) {
								BespokeUtil.physical(cx, v, damage, m.add(0, 12, 0), 0.2, 0.1, true);
								any = true;
							}
						}
						if (!any) boss.spawnStuck(cx, m);
						BespokeUtil.sound(level, m.x, m.y, m.z, SoundEvents.ARROW_HIT, 2f, 0.9f);
						BespokeUtil.particles(level, ParticleTypes.CRIT, m.x, m.y + 0.5, m.z, 12, 0.5, 0.3, 0.5, 0.05);
					}
				}
			}
			tick++;
			return tick > landAt.get(landAt.size() - 1) + 12;
		}
	}

	private static final class ShotMove implements Move {
		final boolean knock;
		final double length, halfWidth, k;
		final float damage;
		final double push, lift;
		final int wind;
		final int flight;
		final SkeletonBoss bossRef;
		int tick;
		Vec3 dir = new Vec3(1, 0, 0);
		Vec3 from;
		int firedAt = -1;
		boolean hitAny;
		boolean fired;

		ShotMove(BossContext cx, BespokeConfig cfg, double k, boolean knock, SkeletonBoss boss) {
			this.knock = knock;
			this.k = k;
			this.bossRef = boss;
			this.damage = (float) cfg.d("bone_shot", "damage", 18.0);
			this.wind = knock ? cfg.i("knockback_shot", "wind_up_ticks", 14) + 0 : cfg.i("bone_shot", "wind_up_ticks", 18);
			this.flight = cfg.i("bone_shot", "flight_ticks", 3);
			this.length = (knock ? cfg.d("knockback_shot", "length", 11.25) : cfg.d("bone_shot", "length", 6.25)) * k;
			this.halfWidth = (knock ? cfg.d("knockback_shot", "half_width", 0.70) : cfg.d("bone_shot", "half_width", 0.40)) * k;
			this.push = knock ? cfg.d("knockback_shot", "push", 3.4) : 0.3;
			this.lift = knock ? cfg.d("knockback_shot", "lift", 0.8) : 0.1;
			from = cx.position();
			aim(cx);
		}

		private void aim(BossContext cx) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
			if (t != null) {
				Vec3 d = t.position().subtract(cx.position()).multiply(1, 0, 1);
				if (d.lengthSqr() > 0.01) dir = d.normalize();
			}
		}

		@Override
		public boolean tick(BossContext cx, SkeletonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			from = cx.position();
			if (!fired) {
				if (tick < wind - 6) aim(cx);
				boolean locked = tick >= wind - 6;
				BespokeUtil.strip(level, from, dir, length, halfWidth, 0x9AA8B8, locked);
				tick++;
				if (tick >= wind) {
					fired = true;
					firedAt = tick;
					// Check hit along the lane, trimmed by cover.
					double clear = BespokeUtil.clearDistance(level, from, dir, length);
					double laneLen = Math.min(length, clear);
					Vec3 perp = new Vec3(-dir.z, 0, dir.x);
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						Vec3 rel = v.position().subtract(from);
						double along = rel.x * dir.x + rel.z * dir.z;
						double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
						double dy = v.getY() - from.y;
						if (along >= 0 && along <= laneLen && side <= halfWidth + 0.35 && dy >= -1.5 && dy <= 5.0) {
							BespokeUtil.physical(cx, v, damage, from, push, lift, true);
							hitAny = true;
						}
					}
					BespokeUtil.sound(level, from.x, from.y + 1, from.z, SoundEvents.SKELETON_SHOOT, 2.5f, knock ? 0.7f : 1.2f);
					if (!hitAny) {
						Vec3 miss = from.add(dir.x * laneLen, 0, dir.z * laneLen);
						miss = BespokeUtil.groundBelow(level, miss, 2, 12);
						boss.spawnStuck(cx, miss);
					}
				}
				return false;
			}
			// flight visual
			double p = (tick - firedAt) / (double) Math.max(1, flight);
			Vec3 at = from.add(dir.x * length * p, 0.9, dir.z * length * p);
			BespokeUtil.particles(level, ParticleTypes.CRIT, at.x, at.y, at.z, 4, 0.1, 0.1, 0.1, 0.02);
			tick++;
			return tick >= firedAt + flight + 2;
		}
	}

	private static final class WheelMove implements Move {
		final double k;
		final SkeletonBoss bossRef;
		final boolean enraged;
		final int spokes;
		final double radius, halfWidth;
		final float dmg1, dmg2;
		final int wind;
		final double angle0;
		int tick;
		int phaseStep; // 0 wind, 1 after first, 2 second wind? simplified beat
		int beat;

		WheelMove(BossContext cx, BespokeConfig cfg, Random rng, double k, boolean enraged, SkeletonBoss boss) {
			this.k = k;
			this.bossRef = boss;
			this.enraged = enraged;
			this.spokes = clamp(cfg.i("wheel", "spokes", 8) + (enraged ? 2 : 0), 4, 16);
			this.radius = cfg.d("wheel", "radius", 4.25) * k;
			this.halfWidth = cfg.d("wheel", "half_width", 0.43) * k;
			this.dmg1 = (float) cfg.d("wheel", "damage", 13.0);
			this.dmg2 = (float) cfg.d("wheel", "second_damage", 11.0);
			this.wind = cfg.i("wheel", "wind_up_ticks", 22) + rng.nextInt(Math.max(1, cfg.i("wheel", "wind_up_jitter", 6) + 1));
			this.angle0 = rng.nextDouble() * Math.PI * 2;
			this.beat = cfg.i("wheel", "second_beat_ticks", 12);
		}

		@Override
		public boolean tick(BossContext cx, SkeletonBoss boss, Random rng) {
			ServerLevel level = cx.level();
			Vec3 c = cx.position();
			if (phaseStep == 0) {
				boolean locked = tick >= wind - 6;
				for (int i = 0; i < spokes; i++) {
					double a = angle0 + i * Math.PI * 2 / spokes;
					drawSpoke(level, c, a, 0x9AA8B8, locked);
				}
				tick++;
				if (tick >= wind) {
					fire(cx, c, angle0, dmg1);
					phaseStep = 1;
					beat = 12;
				}
				return false;
			}
			if (phaseStep == 1) {
				// telegraph second rotated turn
				for (int i = 0; i < spokes; i++) {
					double a = angle0 + i * Math.PI * 2 / spokes + Math.PI / spokes;
					drawSpoke(level, c, a, 0x9AA8B8, beat <= 4);
				}
				beat--;
				if (beat <= 0) {
					fire(cx, c, angle0 + Math.PI / spokes, dmg2);
					phaseStep = 2;
					beat = 8;
				}
				return false;
			}
			return --beat <= 0;
		}

		private void drawSpoke(ServerLevel level, Vec3 c, double a, int rgb, boolean locked) {
			Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
			double clear = BespokeUtil.clearDistance(level, c, dir, Math.floor(radius) + 0.5);
			double len = Math.min(radius, clear);
			BespokeUtil.strip(level, c, dir, len, halfWidth, rgb, locked);
		}

		private void fire(BossContext cx, Vec3 c, double offset, float dmg) {
			ServerLevel level = cx.level();
			for (int i = 0; i < spokes; i++) {
				double a = angle0 + i * Math.PI * 2 / spokes + offset;
				Vec3 dir = new Vec3(Math.cos(a), 0, Math.sin(a));
				Vec3 perp = new Vec3(-dir.z, 0, dir.x);
				double clear = BespokeUtil.clearDistance(level, c, dir, radius + 0.5);
				double len = Math.min(radius, clear);
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					Vec3 rel = v.position().subtract(c);
					double along = rel.x * dir.x + rel.z * dir.z;
					double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
					if (along >= 0 && along <= len && side <= halfWidth + 0.35 && Math.abs(v.getY() - c.y) <= 3.5) {
						BespokeUtil.physical(cx, v, dmg, c, 0.5, 0.2, true);
					}
				}
			}
			BespokeUtil.sound(level, c.x, c.y + 1, c.z, SoundEvents.SKELETON_SHOOT, 2.5f, 0.8f);
		}
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && rising < 0;
	}
}
