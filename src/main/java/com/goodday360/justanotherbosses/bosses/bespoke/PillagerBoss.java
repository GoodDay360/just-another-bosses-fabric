package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Raid Captain / The Raid Unending: horn, marks, volleys, barrage, powder keg, smoke step. */
public final class PillagerBoss implements BossBrain {
	private static final String NAME = "pillager";
	private static final double REACH = 40.0;
	private static final String PHASE_TAG = "just_another_bosses.pillager_phase";
	private static final int FIRST_COOLDOWN = 50;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Raid Captain", BossEvent.BossBarColor.RED);
	private final Set<UUID> helpers = new HashSet<>();

	private int phase;
	private boolean loaded;
	private boolean dead;
	private int cooldown = FIRST_COOLDOWN;
	private int recover;
	private int rising = -1;
	private int hornCooldown;
	private int lastMove = -1;
	private int sizeIn;
	private boolean invulnerable;
	private boolean aiPaused;
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origTough;
	private double origAttack;

	public PillagerBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private interface Move {
		boolean tick(BossContext cx, PillagerBoss boss, Random rng);
	}

	@Override
	public void tick(BossContext cx) {
		cfg.tick();
		if (dead) return;
		LivingEntity e = cx.entity();
		if (!(e instanceof Mob mob)) return;
		if (!loaded) load(cx, mob);
		ServerLevel level = cx.level();
		if (hornCooldown > 0) hornCooldown--;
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
		if (phase == 0 && e.getHealth() <= e.getMaxHealth() * 0.08) {
			beginRise(cx, mob);
			return;
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				attack = null;
				recover = Math.max(1, (int) Math.round(cfg.d("boss", "recovery_seconds", 1.2) * 20));
			}
		} else if (recover > 0) {
			pause(mob, true);
			recover--;
			if (recover <= 0) cooldown = cadenceNext();
		} else {
			pause(mob, false);
			if (cooldown > 0) cooldown--;
			else {
				if (BespokeUtil.nearestTarget(cx, REACH) != null) attack = chooseAttack(cx, e);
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
		origArmor = BespokeUtil.attr(e, Attributes.ARMOR, 0);
		origTough = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		origAttack = BespokeUtil.attr(e, Attributes.ATTACK_DAMAGE, 7);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		BespokeUtil.setScale(e, 1.95);
		BespokeUtil.setAttr(e, Attributes.ARMOR, 11.0);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, 4.0);
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		if (e.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) e.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
		if (e.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) e.setItemSlot(EquipmentSlot.HEAD, BespokeUtil.agedArmor(Items.LEATHER_HELMET, rng, false));
		if (e.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) e.setItemSlot(EquipmentSlot.CHEST, BespokeUtil.agedArmor(Items.LEATHER_CHESTPLATE, rng, false));
		if (phase == 1) e.addTag(PHASE_TAG + "_1");
		if (!e.entityTags().contains("just_another_bosses.pillager_greeted")) {
			e.addTag("just_another_bosses.pillager_greeted");
			BespokeUtil.chat(cx, REACH, "The Long Toll sounds. The raid is not over.");
		}
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 21.0, false, false, 24.0, players, REACH);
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
		BespokeUtil.chat(cx, REACH, "The Raid Captain drops his horn... and the raid answers.");
		BespokeUtil.sound(cx.level(), e, SoundEvents.PILLAGER_DEATH, 4f, 0.7f);
	}

	private void riseTick(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = rising++;
		if (t < 110) {
			if (t % 12 == 0) BespokeUtil.particles(level, ParticleTypes.SMOKE, e.getX(), e.getY() + 1, e.getZ(), 8, 1.0, 1.0, 1.0, 0.03);
			return;
		}
		int rt = t - 110;
		BespokeUtil.ring(level, e.position(), 4.0, 32, 0xC8A24A, false);
		if (rt >= 40) {
			rising = -1;
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			cooldown = FIRST_COOLDOWN;
			BespokeUtil.sound(level, e, SoundEvents.RAID_HORN, 4f, 0.7f);
			BespokeUtil.chat(cx, REACH, "The Raid Unending begins.");
		}
	}

	private void died(BossContext cx) {
		dead = true;
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, origAttack);
		BespokeUtil.chat(cx, REACH, "The horn falls silent.");
	}

	private void cleanHelpers(BossContext cx) {
		for (UUID id : new ArrayList<>(helpers)) {
			Entity en = find(cx.level(), id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
	}

	private static Entity find(ServerLevel level, UUID id, Vec3 around) {
		if (around == null) around = Vec3.ZERO;
		var box = new net.minecraft.world.phys.AABB(around.x - 64, around.y - 32, around.z - 64, around.x + 64, around.y + 48, around.z + 64);
		for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
		return null;
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		boolean enraged = e.getHealth() / e.getMaxHealth() <= 0.5;
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(1.1); // mark
		moves.add(1); weights.add(1.0); // volley
		if (hornCooldown <= 0) { moves.add(2); weights.add(1.0); }
		if (phase == 1) {
			moves.add(3); weights.add(1.0); // barrage
			moves.add(4); weights.add(1.0); // keg
			moves.add(5); weights.add(0.8); // smoke step
		}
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
				case 0 -> new MarkMove(cx, cfg, rng, enraged);
				case 1 -> new VolleyMove(cx, cfg, rng, enraged);
				case 2 -> new HornMove(cx, cfg, rng, enraged, this);
				case 3 -> new BarrageMove(cx, cfg, rng, enraged, this);
				case 4 -> new KegMove(cx, cfg, rng, enraged, this);
				default -> new SmokeStepMove(cx, cfg, rng, enraged);
			};
			if (kind == 2) hornCooldown = 16 * 20;
			lastMove = kind;
			playCue(cx, kind);
			return m;
		}
		return null;
	}

	private void playCue(BossContext cx, int kind) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		BespokeUtil.sound(level, e, SoundEvents.PILLAGER_AMBIENT, 2.5f, 0.8f);
		switch (kind) {
			case 0 -> BespokeUtil.sound(level, e, SoundEvents.CROSSBOW_LOADING_END, 2f, 0.8f);
			case 1 -> BespokeUtil.sound(level, e, SoundEvents.CROSSBOW_LOADING_MIDDLE, 2f, 0.8f);
			case 2 -> BespokeUtil.sound(level, e, SoundEvents.RAID_HORN, 3f, 0.8f);
			case 3 -> BespokeUtil.sound(level, e, SoundEvents.CROSSBOW_QUICK_CHARGE_3, 2.5f, 0.8f);
			case 4 -> BespokeUtil.sound(level, e, SoundEvents.TNT_PRIMED, 2.5f, 0.8f);
			default -> BespokeUtil.sound(level, e, SoundEvents.ENDERMAN_TELEPORT, 2.5f, 1.0f);
		}
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), phase == 0 ? "The Raid Captain" : "The Raid Unending", col, rising < 0);
	}

	@Override
	public void cleanUp(BossContext cx) {
		attack = null;
		cleanHelpers(cx);
		bar.removeAll();
		LivingEntity e = cx.entity();
		e.setPermanentlyInvulnerable(false);
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origTough);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, origAttack);
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising >= 0;
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && rising < 0;
	}

	private static final class MarkMove implements Move {
		final float damage = 15f;
		final double radius = 3.2;
		final boolean enraged;
		final int hold;
		Vec3 spot;
		int wind;
		int tick;
		int step;
		int settle;

		MarkMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged) {
			this.enraged = enraged;
			this.hold = rng.nextDouble() < 0.4 ? 10 + rng.nextInt(9) : 0;
			this.wind = 26 + hold;
			this.spot = ground(cx, Nearest(cx));
		}

		private static LivingEntity Nearest(BossContext cx) {
			return BespokeUtil.nearestTarget(cx, 40);
		}

		private static Vec3 ground(BossContext cx, LivingEntity t) {
			Vec3 at = t != null ? t.position() : cx.position();
			return BespokeUtil.groundBelow(cx.level(), at, 2, 16);
		}

		@Override
		public boolean tick(BossContext cx, PillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (step == 2) return --settle <= 0;
			boolean locked = tick >= wind - 8;
			if (!locked && hold == 0) {
				LivingEntity t = Nearest(cx);
				if (t != null) spot = ground(cx, t);
			}
			BespokeUtil.disc(level, spot, radius, 0xC8A24A, locked);
			BespokeUtil.particles(level, ParticleTypes.ENCHANTED_HIT, spot.x, spot.y + 0.6, spot.z, 2, 0.3, 0.4, 0.3, 0.01);
			if (tick == wind - 8) BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.CROSSBOW_HIT, 2f, 1.0f);
			tick++;
			if (tick >= wind) {
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					if (v.position().subtract(spot).horizontalDistance() <= radius && Math.abs(v.getY() - spot.y) <= 3.0) {
						BespokeUtil.physical(cx, v, damage, spot.add(0, 12, 0), 0.5, 0.2, true);
					}
				}
				BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.ARROW_HIT, 2.5f, 0.9f);
				BespokeUtil.particles(level, ParticleTypes.CRIT, spot.x, spot.y + 0.5, spot.z, 16, 0.6, 0.5, 0.6, 0.05);
				if (enraged && step == 0) {
					step = 1;
					tick = 0;
					wind = 22;
					LivingEntity t = Nearest(cx);
					spot = ground(cx, t);
					BespokeUtil.sound(level, cx.entity(), SoundEvents.CROSSBOW_LOADING_MIDDLE, 2f, 1.0f);
					return false;
				}
				step = 2;
				settle = 10;
			}
			return false;
		}
	}

	private static final class VolleyMove implements Move {
		final double radius = 2.5;
		final float damage = 10f;
		final List<Vec3> marks = new ArrayList<>();
		final List<Integer> landAt = new ArrayList<>();
		final Set<Integer> landed = new HashSet<>();
		int tick;

		VolleyMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
			Vec3 center = t != null ? t.position() : cx.position();
			int marksN = enraged ? 6 : 4;
			int waves = enraged ? 2 : 1;
			int n = marksN;
			int[] land = new int[waves * n];
			for (int w = 0; w < waves; w++) {
				for (int i = 0; i < n; i++) {
					double a = i * Math.PI * 2 / n + w * 0.5 + rng.nextDouble() * 0.3;
					double r = w == 0 && i == 0 ? 0 : 2.0 + rng.nextDouble() * 4.0;
					Vec3 at = BespokeUtil.groundBelow(cx.level(), center.add(Math.cos(a) * r, 0, Math.sin(a) * r), 2, 16);
					marks.add(at);
					landAt.add(22 + w * 22 + i * 5 + 10);
				}
			}
		}

		@Override
		public boolean tick(BossContext cx, PillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			for (int i = 0; i < marks.size(); i++) {
				if (landed.contains(i)) continue;
				Vec3 m = marks.get(i);
				int drop = landAt.get(i) - 10;
				boolean falling = tick >= drop;
				boolean locked = tick >= drop - 6;
				BespokeUtil.disc(level, m, radius, 0xC8A24A, locked);
				if (falling) {
					double p = Math.min(1.0, (tick - drop) / 10.0);
					BespokeUtil.particles(level, ParticleTypes.CRIT, m.x, m.y + 14 * (1 - p), m.z, 2, 0.2, 0.3, 0.2, 0.02);
				}
				if (tick >= landAt.get(i)) {
					landed.add(i);
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						if (v.position().subtract(m).horizontalDistance() <= radius && Math.abs(v.getY() - m.y) <= 3.0) {
							BespokeUtil.physical(cx, v, damage, m.add(0, 12, 0), 0.2, 0.1, true);
						}
					}
					BespokeUtil.sound(level, m.x, m.y, m.z, SoundEvents.ARROW_HIT, 2f, 0.9f);
					BespokeUtil.particles(level, ParticleTypes.CRIT, m.x, m.y + 0.4, m.z, 10, 0.5, 0.3, 0.5, 0.04);
				}
			}
			tick++;
			return landed.size() >= marks.size();
		}
	}

	private static final class HornMove implements Move {
		final int bearers;
		final int channel = 52;
		final List<UUID> ids = new ArrayList<>();
		final List<Vec3> spots = new ArrayList<>();
		int tick;
		boolean spawned;

		HornMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged, PillagerBoss boss) {
			bearers = enraged ? 2 : 1;
			Vec3 c = cx.position();
			for (int i = 0; i < bearers; i++) {
				double a = i * Math.PI * 2 / bearers + rng.nextDouble() * 0.5;
				Vec3 at = BespokeUtil.groundBelow(cx.level(), c.add(Math.cos(a) * 3.0, 0, Math.sin(a) * 3.0), 3, 12);
				spots.add(at);
			}
		}

		@Override
		public boolean tick(BossContext cx, PillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			if (tick < 22) {
				BespokeUtil.ring(level, cx.entity().position(), 2.0, 20, 0xC8A24A, tick >= 15);
				tick++;
				return false;
			}
			if (!spawned) {
				spawned = true;
				for (Vec3 at : spots) {
					Mob bearer = BespokeUtil.summonMob(level, EntityTypes.PILLAGER, at, boss.helpers);
					if (bearer == null) continue;
					bearer.setNoAi(true);
					bearer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOAT_HORN));
					bearer.setCustomName(net.minecraft.network.chat.Component.literal("Horn Bearer"));
					bearer.setCustomNameVisible(true);
					bearer.setGlowingTag(true);
					BespokeUtil.setMaxHealth(bearer, 20.0);
					bearer.setHealth(20.0f);
					ids.add(bearer.getUUID());
				}
				BespokeUtil.sound(level, cx.entity(), SoundEvents.RAID_HORN, 4f, 0.8f);
			}
			int alive = 0;
			for (UUID id : new ArrayList<>(ids)) {
				Entity en = find(level, id, cx.position());
				if (en instanceof LivingEntity le && le.isAlive()) {
					alive++;
					Vec3 p = le.position();
					BespokeUtil.ring(level, p, 2.0, 20, 0xC8A24A, channel - (tick - 22) <= 8);
					BespokeUtil.particles(level, ParticleTypes.ENCHANT, p.x, p.y + 1, p.z, 2, 0.3, 0.5, 0.3, 0.02);
				} else {
					if (en != null) en.discard();
					ids.remove(id);
					boss.helpers.remove(id);
				}
			}
			if (alive == 0) {
				BespokeUtil.chat(cx, REACH, "The horn call is broken.");
				return true;
			}
			int left = channel - (tick - 22);
			if (left <= 0) {
				int spawnedAdds = 0;
				for (UUID id : new ArrayList<>(ids)) {
					Entity en = find(level, id, cx.position());
					if (en != null) {
						en.discard();
						spawnedAdds++;
					}
					boss.helpers.remove(id);
				}
				ids.clear();
				int adds = Math.min(4, spawnedAdds * 2);
				for (int i = 0; i < adds; i++) {
					double a = rng.nextDouble() * Math.PI * 2;
					Vec3 at = BespokeUtil.groundBelow(level, cx.position().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5), 2, 12);
					Mob add = BespokeUtil.summonMob(level, EntityTypes.PILLAGER, at, boss.helpers);
					if (add != null) {
						add.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
						LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
						if (t != null) add.setTarget(t);
					}
				}
				BespokeUtil.sound(level, cx.entity(), SoundEvents.RAID_HORN, 4f, 1.0f);
				return true;
			}
			tick++;
			return false;
		}
	}

	private static final class BarrageMove implements Move {
		final List<Vec3> dirs = new ArrayList<>();
		final List<Integer> fireAt = new ArrayList<>();
		final List<Boolean> heavy = new ArrayList<>();
		final List<Boolean> fired = new ArrayList<>();
		final double halfWidth = 0.6;
		final int count;
		int tick;

		BarrageMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged, PillagerBoss boss) {
			count = enraged ? 8 : 6;
			int heavyN = enraged ? 2 : 1;
			for (int i = 0; i < count; i++) {
				LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
				Vec3 from = cx.position();
				Vec3 d = t != null ? t.position().subtract(from).multiply(1, 0, 1) : new Vec3(1, 0, 0);
				if (d.lengthSqr() < 0.01) d = new Vec3(1, 0, 0);
				dirs.add(d.normalize());
				fireAt.add(20 + i * 6);
				heavy.add(i >= count - heavyN);
				fired.add(false);
			}
		}

		@Override
		public boolean tick(BossContext cx, PillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			Vec3 from = cx.position();
			boolean any = false;
			for (int i = 0; i < count; i++) {
				if (fired.get(i)) continue;
				any = true;
				Vec3 dir = dirs.get(i);
				double w = heavy.get(i) ? 1.2 : halfWidth;
				boolean locked = tick >= fireAt.get(i) - 8;
				BespokeUtil.strip(level, from, dir, 26.0, w, 0xC8A24A, locked);
				if (tick >= fireAt.get(i)) {
					fired.set(i, true);
					Vec3 perp = new Vec3(-dir.z, 0, dir.x);
					float dmg = heavy.get(i) ? 12f : 8f;
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						Vec3 rel = v.position().subtract(from);
						double along = rel.x * dir.x + rel.z * dir.z;
						double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
						if (along >= 0 && along <= 26.0 && side <= w + 0.35 && Math.abs(v.getY() - from.y) <= 4.0) {
							BespokeUtil.physical(cx, v, dmg, from, heavy.get(i) ? 1.4 : 0.5, 0.2, true);
						}
					}
					BespokeUtil.sound(level, from.x, from.y + 1, from.z, SoundEvents.CROSSBOW_SHOOT, 2.5f, heavy.get(i) ? 0.7f : 1.0f);
				}
			}
			tick++;
			return !any;
		}
	}

	private static final class Keg {
		final Vec3 spot;
		final boolean heavy;
		int age;
		boolean burst;
		final int cloud = 70;
		int cloudAge;
		int pulse = 10;

		Keg(Vec3 spot, int offset, boolean heavy) {
			this.spot = spot;
			this.age = -10 - offset;
			this.heavy = heavy;
		}
	}

	private static final class KegMove implements Move {
		final List<Keg> kegs = new ArrayList<>();

		KegMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged, PillagerBoss boss) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
			Vec3 center = t != null ? t.position() : cx.position();
			int n = enraged ? 2 : 1;
			for (int i = 0; i < n; i++) {
				double a = i * Math.PI * 2 / n + rng.nextDouble() * 0.4;
				Vec3 at = BespokeUtil.groundBelow(cx.level(), center.add(Math.cos(a) * (i == 0 ? 0 : 4.0), 0, Math.sin(a) * (i == 0 ? 0 : 4.0)), 2, 12);
				kegs.add(new Keg(at, i * 22, i == 1));
			}
		}

		@Override
		public boolean tick(BossContext cx, PillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			boolean any = false;
			for (Keg k : kegs) {
				k.age++;
				if (k.age < 0) { any = true; continue; }
				if (!k.burst) {
					boolean fusing = k.age >= 10;
					boolean locked = k.age >= 10 + 20 - 8;
					BespokeUtil.disc(level, k.spot, 5.0, 0xC8A24A, locked);
					if (!fusing) {
						any = true;
						double p = k.age / 10.0;
						Vec3 at = k.spot.add(0, 3.5 * (1 - p), 0);
						BespokeUtil.particles(level, ParticleTypes.FLAME, at.x, at.y, at.z, 3, 0.2, 0.2, 0.2, 0.02);
					} else {
						any = true;
						BespokeUtil.particles(level, ParticleTypes.SMOKE, k.spot.x, k.spot.y + 0.4, k.spot.z, 2, 0.2, 0.3, 0.2, 0.02);
						if (k.age >= 10 + 20) {
							k.burst = true;
							for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
								double d = v.position().subtract(k.spot).horizontalDistance();
								if (d <= 5.0 && Math.abs(v.getY() - k.spot.y) <= 4.0) {
									BespokeUtil.soul(cx, v, k.heavy ? 11f : 9f, k.spot, 0.8, 0.3, false);
								}
							}
							BespokeUtil.sound(level, k.spot.x, k.spot.y, k.spot.z, SoundEvents.GENERIC_EXPLODE, 3f, 0.8f);
							BespokeUtil.particles(level, ParticleTypes.EXPLOSION, k.spot.x, k.spot.y + 0.5, k.spot.z, 1, 0, 0, 0, 0);
						}
					}
				} else {
					k.cloudAge++;
					if (k.cloudAge <= k.cloud) {
						any = true;
						BespokeUtil.disc(level, k.spot, 5.0, 0x6B4F3A, false);
						BespokeUtil.particles(level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, k.spot.x, k.spot.y + 0.5, k.spot.z, 3, 1.5, 0.5, 1.5, 0.02);
						if (--k.pulse <= 0) {
							k.pulse = 10;
							for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
								double d = v.position().subtract(k.spot).horizontalDistance();
								if (d <= 5.0 && Math.abs(v.getY() - k.spot.y) <= 4.0) {
									BespokeUtil.soul(cx, v, 3f, k.spot, 0.1, 0.0, false);
								}
							}
						}
					}
				}
			}
			return !any;
		}
	}

	private static final class SmokeStepMove implements Move {
		final boolean enraged;
		final Vec3 oldPos;
		Vec3 behind;
		int tick;
		boolean teleported;
		int shotAt = -1;
		boolean shotFired;
		UUID decoy;

		SmokeStepMove(BossContext cx, BespokeConfig cfg, Random rng, boolean enraged) {
			this.enraged = enraged;
			this.oldPos = cx.position();
			behind = oldPos;
		}

		@Override
		public boolean tick(BossContext cx, PillagerBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			tick++;
			if (!teleported) {
				BespokeUtil.ring(level, e.position(), 2.0, 24, 0xC8A24A, tick >= 8);
				BespokeUtil.particles(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, e.getX(), e.getY() + 0.5, e.getZ(), 4, 0.8, 0.8, 0.8, 0.03);
				if (tick >= 10) {
					teleported = true;
					LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
					if (t != null) {
						Vec3 look = t.getLookAngle().multiply(1, 0, 1);
						if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
						look = look.normalize();
						behind = BespokeUtil.groundBelow(level, t.position().subtract(look.scale(3.2)), 2, 12);
					} else behind = oldPos;
					e.setPos(behind.x, behind.y, behind.z);
					BespokeUtil.sound(level, e, SoundEvents.ENDERMAN_TELEPORT, 3f, 1.1f);
					BespokeUtil.particles(level, ParticleTypes.PORTAL, behind.x, behind.y + 1, behind.z, 30, 0.6, 0.9, 0.6, 0.1);
					BespokeUtil.particles(level, ParticleTypes.SMOKE, behind.x, behind.y + 0.5, behind.z, 20, 0.8, 0.8, 0.8, 0.03);
					if (enraged) {
						ArmorStand stand = (ArmorStand) EntityTypes.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
						if (stand != null) {
							BespokeUtil.tagHelper(stand);
							stand.setPos(oldPos.x, oldPos.y, oldPos.z);
							stand.setNoGravity(true);
							stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
							stand.setCustomName(net.minecraft.network.chat.Component.literal("Crossbow Decoy"));
							stand.setCustomNameVisible(true);
							level.addFreshEntity(stand);
							boss.helpers.add(stand.getUUID());
							decoy = stand.getUUID();
						}
						shotAt = tick + 8;
					}
				}
				return false;
			}
			if (shotAt > 0 && tick >= shotAt && !shotFired) {
				shotFired = true;
				LivingEntity t = BespokeUtil.nearestTarget(cx, 40);
				Vec3 dir = t != null ? t.position().subtract(oldPos).multiply(1, 0, 1) : new Vec3(1, 0, 0);
				if (dir.lengthSqr() < 0.01) dir = new Vec3(1, 0, 0);
				dir = dir.normalize();
				Vec3 perp = new Vec3(-dir.z, 0, dir.x);
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					Vec3 rel = v.position().subtract(oldPos);
					double along = rel.x * dir.x + rel.z * dir.z;
					double side = Math.abs(rel.x * perp.x + rel.z * perp.z);
					if (along >= 0 && along <= 18 && side <= 1.0 && Math.abs(v.getY() - oldPos.y) <= 4.0) {
						BespokeUtil.physical(cx, v, 6f, oldPos, 0.4, 0.15, true);
					}
				}
				BespokeUtil.strip(level, oldPos, dir, 18, 0.7, 0xC8A24A, true);
				BespokeUtil.sound(level, oldPos.x, oldPos.y, oldPos.z, SoundEvents.CROSSBOW_SHOOT, 2f, 1.1f);
				if (decoy != null) {
					Entity en = find(level, decoy, cx.position());
					if (en != null) en.discard();
					boss.helpers.remove(decoy);
				}
			}
			return tick >= (shotAt > 0 ? shotAt + 8 : 22);
		}
	}
}
