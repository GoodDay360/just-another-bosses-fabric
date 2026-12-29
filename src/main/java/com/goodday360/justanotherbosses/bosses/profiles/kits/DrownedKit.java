package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Drowned Captain (rust/src/bosses/drowned): Anchor Chain, trident, bilge and mines. */
public final class DrownedKit implements Kit {
	static final int BRINE = 0x4FC27A;
	static final int BRASS = 0xFFC24A;
	static final int DEPTH = 0x2A6E64;
	static final int LOCK = 7;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(BRINE, 1.5f),
		KitCore.Look.dust(BRASS, 1.8f), LOCK);
	static final KitCore.Blast BRINE_BLAST = new KitCore.Blast(2.6f, "minecraft:explosion", "minecraft:entity.drowned.shoot",
		new Object[] {"minecraft:splash", 3}, new Object[] {"minecraft:bubble", 2},
		new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.drowned.ambient", 0.55f, 4.5f),
		KitCore.hit(0, "entity.drowned.shoot", 0.8f, 3.0f),
		KitCore.roll(4, "block.bubble_column.upwards_inside", 0.6f, 3.0f, 4, 5, 0.05f),
		KitCore.hit(26, "item.trident.riptide_2", 0.7f, 3.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.drowned.death", 0.5f, 5.0f),
		KitCore.hit(0, "item.trident.riptide_2", 0.6f, 4.0f),
		KitCore.roll(4, "block.bubble_column.upwards_inside", 0.6f, 3.0f, 4, 5, -0.06f),
		KitCore.hit(26, "block.glass.break", 0.8f, 3.0f));

	static final KitCore.Note[] ANCHOR_OPEN = KitCore.score(
		KitCore.hit(0, "item.trident.throw", 0.65f, 4.0f),
		KitCore.hit(0, "block.chain.place", 0.7f, 3.0f),
		KitCore.hit(2, "entity.drowned.ambient", 0.8f, 3.0f));
	static final KitCore.Note[] ANCHOR_HOOK = KitCore.score(
		KitCore.hit(0, "block.chain.place", 0.5f, 4.5f),
		KitCore.hit(0, "entity.drowned.shoot", 0.8f, 3.0f),
		KitCore.hit(2, "entity.drowned.ambient", 0.7f, 3.0f));
	static final KitCore.Note[] ANCHOR_SLAM = KitCore.score(
		KitCore.hit(0, "entity.generic.splash", 0.6f, 4.5f),
		KitCore.hit(0, "item.trident.hit_ground", 0.55f, 4.0f),
		KitCore.hit(0, "entity.drowned.hurt", 0.7f, 3.5f));
	static final KitCore.Note[] ANCHOR_SEVER = KitCore.score(
		KitCore.hit(0, "block.chain.break", 0.6f, 4.5f),
		KitCore.hit(0, "block.glass.break", 0.8f, 3.5f),
		KitCore.hit(2, "entity.drowned.hurt", 0.6f, 4.0f),
		KitCore.hit(4, "entity.drowned.ambient", 0.7f, 3.0f));

	static final KitCore.Note[] UNDERTOW_OPEN = KitCore.score(
		KitCore.hit(0, "entity.drowned.ambient_water", 0.6f, 4.0f),
		KitCore.hit(0, "block.bubble_column.upwards_inside", 0.7f, 3.0f),
		KitCore.roll(4, "entity.drowned.ambient", 0.8f, 2.5f, 2, 5, 0.06f));
	static final KitCore.Note[] UNDERTOW_SURGE = KitCore.score(
		KitCore.hit(0, "entity.generic.splash", 0.6f, 4.5f),
		KitCore.hit(0, "entity.drowned.shoot", 0.7f, 3.5f),
		KitCore.hit(1, "block.bubble_column.whirlpool_inside", 0.7f, 3.5f));

	static final KitCore.Note[] TRIDENT_OPEN = KitCore.score(
		KitCore.hit(0, "item.trident.throw", 0.55f, 4.0f),
		KitCore.hit(0, "entity.drowned.shoot", 0.8f, 3.0f),
		KitCore.hit(4, "item.trident.riptide_2", 0.8f, 2.5f));
	static final KitCore.Note[] TRIDENT_THROW = KitCore.score(
		KitCore.hit(0, "item.trident.throw", 0.5f, 4.5f),
		KitCore.hit(0, "entity.drowned.shoot", 0.7f, 3.5f));
	static final KitCore.Note[] TRIDENT_CALLBACK = KitCore.score(
		KitCore.hit(0, "item.trident.riptide_3", 0.7f, 4.5f),
		KitCore.hit(0, "item.trident.throw", 0.8f, 3.5f),
		KitCore.hit(1, "entity.drowned.ambient", 0.7f, 3.0f));

	static final KitCore.Note[] BILGE_OPEN = KitCore.score(
		KitCore.hit(0, "block.bubble_column.whirlpool_inside", 0.6f, 4.5f),
		KitCore.hit(0, "entity.drowned.ambient", 0.7f, 3.5f),
		KitCore.roll(4, "entity.drowned.ambient_water", 0.75f, 3.0f, 2, 5, 0.06f));
	static final KitCore.Note[] BILGE_BURST = KitCore.score(
		KitCore.hit(0, "entity.generic.splash", 0.5f, 5.0f),
		KitCore.hit(0, "entity.drowned.shoot", 0.7f, 4.0f),
		KitCore.hit(1, "entity.drowned.hurt", 0.8f, 3.5f));

	static final KitCore.Note[] MINES_OPEN = KitCore.score(
		KitCore.hit(0, "block.chain.place", 0.9f, 3.5f),
		KitCore.hit(0, "block.conduit.ambient", 0.6f, 3.0f),
		KitCore.hit(4, "entity.drowned.ambient", 0.8f, 3.0f));
	static final KitCore.Note[] MINES_ARM = KitCore.score(
		KitCore.hit(0, "block.chain.place", 1.4f, 2.5f),
		KitCore.hit(1, "entity.drowned.shoot", 1.2f, 2.5f));
	static final KitCore.Note[] MINES_BOOM = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.6f, 4.5f),
		KitCore.hit(0, "entity.drowned.shoot", 0.7f, 3.5f),
		KitCore.hit(1, "block.glass.break", 0.9f, 3.0f));

	private final List<KitCore.Prop> props = new ArrayList<>();
	private final List<KitCore.Prop> extra = new ArrayList<>();
	private double spin;
	private int wakeTick;
	private boolean hot;
	private double spread = 1.0;
	private LivingEntity lastTarget;

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public void dress(KitHost h) {
		ItemStack trident = new ItemStack(Items.TRIDENT);
		h.entity().setItemSlot(EquipmentSlot.MAINHAND, trident);
	}

	private static KitCore.Prop shell(KitHost h, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, "minecraft:nautilus_shell", at, 0f, 0f, KitCore.Pose.sized(scale),
			KitCore.Style.glowing(glow).glide(2));
	}

	private void ensure(KitHost h) {
		if (!props.isEmpty() || wakeTick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		int glow = hot ? 0xFF8A4A : 0x4FC27A;
		for (int i = 0; i < 2; i++) {
			double a = i * Math.PI + spin;
			Vec3 at = new Vec3(feet.x + 0.9 * Math.cos(a), feet.y + 1.6, feet.z + 0.9 * Math.sin(a));
			KitCore.Prop p = shell(h, at, 0.65f, glow);
			if (p != null) props.add(p);
		}
		spread = 1.0;
	}

	private void place(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, props.size());
		for (int i = 0; i < props.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(wakeTick * 0.16 + i) * 0.08;
			props.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)), KitCore.yawOf(new double[] {Math.cos(a), Math.sin(a)}), 0f, true);
		}
		int m = Math.max(1, extra.size());
		for (int i = 0; i < extra.size(); i++) {
			double a = -spin * 1.35 + i / (double) m * KitCore.TAU;
			extra.get(i).glide(h, new Vec3(feet.x + radius * 1.6 * Math.cos(a), feet.y + lift * 0.85,
				feet.z + radius * 1.6 * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensure(h);
		wakeTick = 1;
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.2), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 5.0, 14, KitCore.Look.dust(BRINE, 1.7f))
			.trail(KitCore.Look.of("minecraft:splash")));
		KitCore.stage(h, new KitCore.Column(at, 3.6, 0.5, 12, 20,
			KitCore.Look.of("minecraft:bubble").spread(0.15, 0.3, 0.15)));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6, 0.4, 0.6).count(18),
			KitCore.up(feet, 0.5), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		float frac = h.entity().getMaxHealth() <= 0 ? 1.0f : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		if (h.enraged() != enr) h.setEnraged(enr);
		if (enr && !hot) {
			hot = true;
			for (KitCore.Prop p : props) p.remove(h);
			props.clear();
			wakeTick = 0;
		}
		ensure(h);
		wakeTick++;
		spin += hot ? 0.24 : 0.12;
		if (wakeTick % 2 == 0) place(h, (enr ? 1.2 : 0.9) * spread, 1.6);
		if (wakeTick % 4 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.35, 0.25, 0.35).count(1),
				KitCore.up(feet, 0.4), false);
			if (h.rng().unit() < 0.3) {
				KitCore.puff(h, KitCore.Look.dust(BRINE, 1.1f).spread(0.3, 0.25, 0.3).count(1),
					KitCore.up(feet, 0.9), false);
			}
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.Prop.removeAll(h, props);
		KitCore.Prop.removeAll(h, extra);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.2), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 6.5, 0.6, 16, 28,
			KitCore.Look.of("minecraft:bubble").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 8.5 : 4.5, 16, KitCore.Look.dust(BRINE, 1.7f))
			.trail(KitCore.Look.of("minecraft:splash")));
		KitCore.blast(h, KitCore.up(feet, 0.9), new KitCore.Blast(last ? 4.0f : 2.2f, "minecraft:explosion",
			"minecraft:entity.drowned.death", new Object[] {"minecraft:splash", 3},
			new Object[] {"minecraft:bubble", 2}, new Object[] {"minecraft:large_smoke", 1}));
		if (last) KitCore.Debris.burst(h, "minecraft:prismarine_bricks", KitCore.up(feet, 0.5), 5, 0.45, 0.18f, h.rng());
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, props);
		KitCore.Prop.removeAll(h, extra);
	}

	@Override
	public int recoveryTicks(KitHost h, int phase) {
		return 1;
	}

	@Override
	public double rate(int phase, float frac) {
		return phase > 0 || frac <= 0.5f ? 1.3 : 1.0;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		boolean enr = phase > 0 || frac <= 0.5f;
		double[] weights = phase == 0
			? new double[] {1.15, 1.0, 1.05}
			: new double[] {1.15, 1.0, 1.05, 0.9, 0.95};
		int[] indices = phase == 0 ? new int[] {0, 1, 2} : new int[] {0, 1, 2, 3, 4};
		double total = 0;
		for (double w : weights) total += w;
		double pick = h.rng().unit() * total;
		int index = indices[indices.length - 1];
		for (int i = 0; i < indices.length; i++) {
			pick -= weights[i];
			if (pick < 0) {
				index = indices[i];
				break;
			}
		}
		double k = KitCore.scaleFor(h, "drowned", "phase_1", 1.54) / 1.54;
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : null;
		KitAttack attack = switch (index) {
			case 0 -> AnchorToss.start(h, h.rng(), focus, enr, k);
			case 1 -> UndertowPull.start(h, h.rng(), focus, enr, k);
			case 2 -> TridentReturn.start(h, h.rng(), focus, enr, k);
			case 3 -> BilgeBurst.start(h, h.rng(), focus, enr, k);
			case 4 -> BarnacleMines.start(h, h.rng(), focus, enr, k);
			default -> null;
		};
		lastTarget = KitCore.pickTarget(h, h.profile().reach, lastTarget);
		return attack;
	}

	static Vec3 groundAt(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 0.5), 2.0, 8.0);
		return g == null ? at : g;
	}

	static Vec3 landing(KitHost h, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
		return g == null ? target : g;
	}

	// ---- Anchor Toss ----
	static final class AnchorToss implements KitAttack {
		static final int SLAM_WARN = 18;
		record Settings(double range, double radius, float impactDamage, double slamRadius, float slamDamage, int haul,
			double pull, double pullStop, int stumble, int flight) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		int tick;
		int phase; // 0 aim,1 flight,2 haul,3 stumble,4 settle,5 done
		int left, total;
		Vec3 at, from;
		boolean warned;
		KitCore.Prop prop;
		int hookedId = -1;
		int hitId = -1;
		int settleLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static AnchorToss start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int haul = (int) Math.round(v.ranged("anchor_toss.haul_seconds", 2.8, 0.05, 30.0) * 20.0);
			int stumble = (int) Math.round(v.ranged("anchor_toss.stumble_seconds", 1.6, 0.05, 30.0) * 20.0);
			double pull = v.ranged("anchor_toss.pull", 0.26, 0.0, 1.0);
			AnchorToss a = new AnchorToss();
			a.s = new Settings(v.ranged("anchor_toss.range", 44.0, 8.0, 64.0),
				v.ranged("anchor_toss.radius", 3.0, 1.0, 8.0),
				(float) v.ranged("anchor_toss.impact_damage", 10.0, 0.0, 1000.0),
				v.ranged("anchor_toss.slam_radius", 3.5, 1.0, 8.0),
				(float) v.ranged("anchor_toss.slam_damage", 15.0, 0.0, 1000.0),
				enraged ? (int) Math.round(haul * 0.85) : haul,
				enraged ? pull * 1.25 : pull,
				v.ranged("anchor_toss.pull_stop", 1.9, 0.5, 6.0),
				stumble, (int) v.ranged("anchor_toss.flight_ticks", 8.0, 4.0, 30.0));
			Vec3 target = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target == null) return null;
			a.at = landing(h, target);
			a.total = Math.max(KitCore.windup(rng, 18, 8, 0.3), LOCK + 4);
			a.left = a.total;
			a.k = k;
			a.focus = focus;
			a.voices.play(h.entity().getEyePosition(), ANCHOR_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			switch (phase) {
				case 0 -> {
					double radius = s.radius * k;
					if (left > LOCK) {
						Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
						if (target != null) at = landing(h, target);
					}
					PALETTE.draw(h, KitCore.markPoints(at, radius, left, total), left);
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "item.trident.throw", KitCore.up(at, 0.8), 1.7f, 1.4f);
					}
					if (left <= 1) {
						from = KitCore.up(h.entity().getEyePosition(), 0.4);
						prop = KitCore.spawnBlock(h, "minecraft:lodestone", from, 0f, 0f,
							KitCore.Pose.block(0.7f, 0.7f, 0.7f), KitCore.Style.glowing(BRASS).glide(2));
						left = s.flight;
						total = s.flight;
						phase = 1;
					} else {
						left--;
					}
				}
				case 1 -> {
					double progress = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
					Vec3 pos = from.add(KitCore.up(at, 0.4).subtract(from).scale(progress));
					pos = pos.add(0, Math.sin(progress * Math.PI) * 2.2 * k, 0);
					if (prop != null) prop.glide(h, pos);
					double radius = s.radius * k;
					PALETTE.draw(h, KitCore.markPoints(at, radius, 1, 1), 1);
					if (left <= 1) {
						Vec3 captain = h.entity().position();
						KitCore.Blow blow = new KitCore.Blow(s.impactDamage, false).push(0.5, 0.3);
						List<LivingEntity> struck = KitCore.hitDisc(h, at, radius, 3.0 * k, captain, blow, 0.5f);
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", BRASS), KitCore.up(at, 0.6), true);
						KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(radius * 0.4, 0.3, radius * 0.4).count(12),
							KitCore.up(at, 0.4), true);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), radius + 1.2, 8,
							KitCore.Look.dust(BRINE, 1.6f)));
						LivingEntity hooked = null;
						for (LivingEntity e : struck) if (e == focus) hooked = e;
						if (hooked == null && !struck.isEmpty()) hooked = struck.get(0);
						if (hooked != null) {
							if (prop != null) prop.glide(h, KitCore.up(at, 0.35));
							hitId = spawnInteraction(h, KitCore.up(at, 0.55));
							if (hitId >= 0) Strikes.watch(hitId);
							voices.play(KitCore.up(at, 0.6), ANCHOR_HOOK);
							hookedId = hooked.getId();
							left = s.haul;
							warned = false;
							phase = 2;
						} else {
							if (prop != null) {
								prop.remove(h);
								prop = null;
							}
							settleLeft = 6;
							phase = 4;
						}
					} else {
						left--;
					}
				}
				case 2 -> {
					Vec3 anchorAt = KitCore.up(at, 0.35);
					if (hitId >= 0 && Strikes.take(hitId)) {
						Strikes.forget(hitId);
						discardInteraction(h, hitId);
						hitId = -1;
						if (prop != null) {
							prop.remove(h);
							prop = null;
						}
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5, 0.4, 0.5).speed(0.05).count(16),
							anchorAt, true);
						KitCore.puff(h, KitCore.Look.dust(BRASS, 1.8f).spread(0.4, 0.4, 0.4).count(12), anchorAt, true);
						voices.play(anchorAt, ANCHOR_SEVER);
						left = s.stumble;
						phase = 3;
						voices.tick(h.level());
						return false;
					}
					net.minecraft.world.entity.Entity preyEntity = h.level().getEntity(hookedId);
					LivingEntity prey = preyEntity instanceof LivingEntity le && le.isAlive() ? le : null;
					if (prey == null) {
						if (hitId >= 0) {
							Strikes.forget(hitId);
							discardInteraction(h, hitId);
							hitId = -1;
						}
						if (prop != null) {
							prop.remove(h);
							prop = null;
						}
						settleLeft = 6;
						phase = 4;
						voices.tick(h.level());
						return false;
					}
					Vec3 preyPos = prey.position();
					Vec3 captain = h.entity().position();
					double d = KitCore.flatDist(preyPos, captain);
					if (d > s.pullStop * k) {
						double[] dir = KitCore.flatDir(preyPos, captain);
						double f = s.pull * k;
						prey.push(dir[0] * f, 0.02, dir[1] * f);
					}
					if (tick % 2 == 0) {
						List<Vec3> taut = KitCore.line(anchorAt, KitCore.up(captain, 1.4 * k), 12);
						KitCore.draw(h, KitCore.Look.dust(BRASS, 1.45f), taut, true);
						KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.2, 0.2, 0.2).count(1),
							KitCore.up(preyPos, 0.8 * k), false);
					}
					if (left <= SLAM_WARN) {
						Vec3 ground = groundAt(h, captain);
						double radius = s.slamRadius * k;
						PALETTE.draw(h, KitCore.markPoints(ground, radius, left, SLAM_WARN), left);
						if (!warned && left <= LOCK) {
							warned = true;
							KitCore.sound(h.level(), "entity.drowned.shoot", KitCore.up(ground, 0.8), 1.8f, 1.3f);
						}
					}
					if (left <= 1) {
						Vec3 ground = groundAt(h, captain);
						double radius = s.slamRadius * k;
						KitCore.Blow blow = new KitCore.Blow(s.slamDamage, false).push(0.7, 0.4);
						KitCore.hitDisc(h, ground, radius, 3.5 * k, ground, blow, 0.5f);
						if (hitId >= 0) {
							Strikes.forget(hitId);
							discardInteraction(h, hitId);
							hitId = -1;
						}
						if (prop != null) {
							prop.remove(h);
							prop = null;
						}
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", BRASS), KitCore.up(ground, 0.8), true);
						KitCore.blast(h, KitCore.up(ground, 0.4), BRINE_BLAST);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(ground, 0.08), radius + 1.4, 9,
							KitCore.Look.dust(BRINE, 1.7f)).trail(KitCore.Look.of("minecraft:splash")));
						voices.play(KitCore.up(ground, 0.7), ANCHOR_SLAM);
						settleLeft = 9;
						phase = 4;
					} else {
						left--;
					}
				}
				case 3 -> {
					if (left % 3 == 0) {
						Vec3 feet = h.entity().position();
						List<Vec3> ring = KitCore.ring(KitCore.up(feet, 1.6 * k), 0.6 * k, 7, left * 0.3);
						KitCore.draw(h, KitCore.Look.tinted("minecraft:effect", BRINE).sized(1.4f), ring, true);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3 * k, 0.3 * k, 0.3 * k).count(1),
							KitCore.up(feet, 1.2 * k), false);
					}
					if (left <= 1) phase = 5;
					else left--;
				}
				case 4 -> {
					if (settleLeft % 3 == 0) {
						Vec3 feet = h.entity().position();
						KitCore.puff(h, KitCore.Look.of("minecraft:bubble").spread(0.3, 0.2, 0.3).count(1), feet, false);
					}
					if (settleLeft <= 1) phase = 5;
					else settleLeft--;
				}
				default -> {
				}
			}
			voices.tick(h.level());
			return phase == 5;
		}

		static int spawnInteraction(KitHost h, Vec3 at) {
			CompoundTag nbt = new CompoundTag();
			nbt.putFloat("width", 1.1f);
			nbt.putFloat("height", 1.1f);
			nbt.putByte("response", (byte) 1);
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			nbt.put("Tags", tags);
			net.minecraft.world.entity.Entity e = Fx.summonHelper(h.level(), "minecraft:interaction", at, nbt);
			return e == null ? -1 : e.getId();
		}

		static void discardInteraction(KitHost h, int id) {
			net.minecraft.world.entity.Entity e = h.level().getEntity(id);
			if (e != null) Fx.discardHelper(h.level(), e);
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) {
				prop.remove(h);
				prop = null;
			}
			if (hitId >= 0) {
				Strikes.forget(hitId);
				discardInteraction(h, hitId);
				hitId = -1;
			}
		}
	}

	// ---- Undertow Pull ----
	static final class UndertowPull implements KitAttack {
		record Settings(double range, double length, double half, float damage, float edge, int windup, double pull,
			double lift) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Vec3 center;
		double[] dir;
		int tick;
		int left, total;
		boolean warned;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static UndertowPull start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int windup = (int) Math.round(v.ranged("undertow_pull.windup_seconds", 0.9, 0.2, 10.0) * 20.0);
			if (enraged) windup = (int) Math.round(windup * 0.84);
			UndertowPull a = new UndertowPull();
			a.s = new Settings(v.ranged("undertow_pull.range", 44.0, 8.0, 64.0),
				v.ranged("undertow_pull.length", 11.0, 2.0, 20.0),
				Math.toRadians(v.ranged("undertow_pull.half_angle_degrees", 57.5, 10.0, 120.0)),
				(float) v.ranged("undertow_pull.damage", 10.0, 0.0, 1000.0),
				(float) v.ranged("undertow_pull.edge_share", 0.7, 0.0, 1.0), windup,
				v.ranged("undertow_pull.pull", 1.1, 0.0, 5.0),
				v.ranged("undertow_pull.lift", 0.25, 0.0, 2.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			Vec3 from = h.entity().position();
			a.center = groundAt(h, from);
			a.dir = KitCore.flatDir(a.center, target);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.windup - 6, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			a.k = k;
			a.focus = focus;
			a.voices.play(h.entity().getEyePosition(), UNDERTOW_OPEN);
			return a;
		}

		List<Vec3> cone(double[] dir, int left, int total) {
			double len = s.length * k;
			double half = s.half;
			Vec3 ground = KitCore.up(center, 0.12);
			List<Vec3> points = new ArrayList<>();
			for (double[] d : new double[][] {KitCore.turn(dir, half), KitCore.turn(dir, -half)}) {
				points.addAll(KitCore.line(ground, KitCore.ahead(ground, d, len), 8));
			}
			for (double frac : new double[] {0.5, 0.75, 1.0}) {
				double r = len * frac;
				for (int j = 0; j < 9; j++) {
					double a = -half + 2.0 * half * j / 8.0;
					points.add(KitCore.ahead(ground, KitCore.turn(dir, a), r));
				}
			}
			double grow = Math.max(0.05, Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			for (int j = 0; j < 9; j++) {
				double a = -half + 2.0 * half * j / 8.0;
				points.add(KitCore.ahead(ground, KitCore.turn(dir, a), len * 0.2 + len * 0.8 * grow));
			}
			return points;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (settleLeft >= 0) {
				if (settleLeft <= 1) done = true;
				else settleLeft--;
				voices.tick(h.level());
				return done;
			}
			if (left > LOCK) {
				Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
				if (target != null) dir = KitCore.flatDir(center, landing(h, target));
			}
			PALETTE.draw(h, cone(dir, left, total), left);
			if (!warned && left <= LOCK) {
				warned = true;
				KitCore.sound(h.level(), "entity.drowned.shoot", KitCore.up(center, 1.2), 1.8f, 1.3f);
			}
			if (left <= 1) {
				double len = s.length * k;
				double half = s.half;
				double cosHalf = Math.cos(half);
				for (LivingEntity e : KitCore.within(h, center, len, 4.0 * k)) {
					Vec3 at = e.position();
					double d = KitCore.flatDist(at, center);
					if (d > len || d < 0.15) continue;
					double[] bearing = KitCore.flatDir(center, at);
					if (bearing[0] * dir[0] + bearing[1] * dir[1] < cosHalf) continue;
					float fall = (float) (1.0 - (1.0 - s.edge) * (d / len));
					KitCore.Blow blow = new KitCore.Blow(s.damage * fall, true).push(0.0, 0.0);
					KitCore.land(h, e, center, blow);
					double[] to = KitCore.flatDir(at, center);
					double f = s.pull * (0.6 + 0.4 * (1.0 - d / len));
					e.push(to[0] * f, s.lift, to[1] * f);
				}
				List<Vec3> wash = new ArrayList<>();
				for (int j = 0; j < 9; j++) {
					double a = -half + 2.0 * half * j / 8.0;
					double[] d = KitCore.turn(dir, a);
					wash.addAll(KitCore.line(KitCore.up(KitCore.ahead(center, d, len), 0.3),
						KitCore.up(KitCore.ahead(center, d, 1.2), 0.3), 5));
				}
				KitCore.draw(h, KitCore.Look.of("minecraft:splash").spread(0.2, 0.25, 0.2).count(2), wash, true);
				KitCore.draw(h, KitCore.Look.dust(BRASS, 1.7f), cone(dir, 1, 1), true);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", BRASS), KitCore.up(center, 0.8), true);
				KitCore.blast(h, KitCore.up(KitCore.ahead(center, dir, len * 0.5), 0.4), BRINE_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), len, 10,
					KitCore.Look.dust(BRINE, 1.6f)).trail(KitCore.Look.of("minecraft:bubble")));
				voices.play(KitCore.up(center, 0.9), UNDERTOW_SURGE);
				settleLeft = 7;
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Trident Return ----
	static final class TridentReturn implements KitAttack {
		record Settings(double range, double length, double half, float outDamage, float returnDamage, int outWindup,
			int returnWindup, int flight, int throwCount) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		int throwsLeft;
		int tick;
		int phase; // 0 aim,1 out,2 backAim,3 back,4 settle,5 done
		int left, total;
		Vec3 start;
		double[] dir;
		boolean warned;
		KitCore.Prop prop;
		int settleLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static TridentReturn start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int outW = (int) Math.round(v.ranged("trident_return.out_windup_seconds", 0.8, 0.05, 20.0) * 20.0);
			String key = enraged ? "trident_return.throws_enraged" : "trident_return.throws";
			TridentReturn a = new TridentReturn();
			a.s = new Settings(v.ranged("trident_return.range", 44.0, 8.0, 64.0),
				v.ranged("trident_return.length", 16.0, 4.0, 32.0),
				v.ranged("trident_return.half_width", 0.81, 0.3, 4.0),
				(float) v.ranged("trident_return.out_damage", 11.0, 0.0, 1000.0),
				(float) v.ranged("trident_return.return_damage", 15.0, 0.0, 1000.0),
				enraged ? (int) Math.round(outW * 0.85) : outW,
				(int) Math.round(v.ranged("trident_return.return_windup_seconds", 0.7, 0.05, 20.0) * 20.0),
				(int) v.ranged("trident_return.flight_ticks", 8.0, 3.0, 30.0),
				(int) v.ranged(key, enraged ? 2.0 : 1.0, 1.0, 4.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			Vec3 from = h.entity().position();
			a.start = groundAt(h, from);
			a.dir = KitCore.flatDir(a.start, target);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.outWindup - 6, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			a.k = k;
			a.focus = focus;
			a.throwsLeft = a.s.throwCount();
			a.voices.play(h.entity().getEyePosition(), TRIDENT_OPEN);
			return a;
		}

		List<Vec3> strip(Vec3 from, double[] dir) {
			return KitCore.strip(KitCore.up(from, 0.12), dir, s.length * k, s.half * k, 14, 3);
		}

		Vec3 farEnd(Vec3 st, double[] dir) {
			return KitCore.ahead(st, dir, s.length * k);
		}

		KitCore.Prop tridentProp(KitHost h, Vec3 at) {
			return KitCore.spawnItem(h, "minecraft:trident", at, 0f, 0f,
				KitCore.Pose.sized(1.3f).turned(KitCore.quat(0f, 0f, 1f, (float) (Math.PI / 2.0))),
				KitCore.Style.glowing(BRASS).glide(2));
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			switch (phase) {
				case 0 -> {
					if (left > LOCK) {
						Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
						if (target != null) dir = KitCore.flatDir(start, landing(h, target));
					}
					PALETTE.draw(h, strip(start, dir), left);
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "entity.drowned.shoot", KitCore.up(start, 1.2), 1.8f, 1.4f);
					}
					if (left <= 1) {
						double len = s.length * k, half = s.half * k;
						KitCore.Blow blow = new KitCore.Blow(s.outDamage, false).push(0.4, 0.3);
						KitCore.lane(h, start, dir, len, half, 3.0 * k, blow);
						Vec3 from = KitCore.up(start, 1.1 * k);
						prop = tridentProp(h, from);
						voices.play(from, TRIDENT_THROW);
						left = s.flight;
						total = s.flight;
						phase = 1;
					} else {
						left--;
					}
				}
				case 1 -> {
					Vec3 far = farEnd(start, dir);
					double progress = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
					Vec3 pos = KitCore.up(start, 1.1 * k).add(KitCore.up(far, 1.0 * k).subtract(KitCore.up(start, 1.1 * k))
						.scale(progress));
					if (prop != null) prop.glide(h, pos, KitCore.yawOf(dir), 0f, true);
					if (left % 2 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.15, 0.15, 0.15).count(1), pos, false);
					}
					if (left <= 1) {
						int rw = Math.max(s.returnWindup, LOCK + 2);
						left = rw;
						total = rw;
						warned = false;
						phase = 2;
					} else {
						left--;
					}
				}
				case 2 -> {
					Vec3 far = farEnd(start, dir);
					double[] backDir = {-dir[0], -dir[1]};
					PALETTE.draw(h, strip(far, backDir), left);
					if (prop != null) prop.glide(h, KitCore.up(far, 1.0 * k), KitCore.yawOf(backDir), 0f, true);
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "item.trident.riptide_2", KitCore.up(far, 1.0), 1.8f, 1.3f);
					}
					if (left <= 1) {
						double len = s.length * k, half = s.half * k;
						KitCore.Blow blow = new KitCore.Blow(s.returnDamage, false).push(0.5, 0.35);
						KitCore.lane(h, far, backDir, len, half, 3.0 * k, blow);
						voices.play(KitCore.up(far, 1.0), TRIDENT_CALLBACK);
						left = s.flight;
						total = s.flight;
						phase = 3;
					} else {
						left--;
					}
				}
				case 3 -> {
					Vec3 far = farEnd(start, dir);
					double progress = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
					Vec3 captain = KitCore.up(groundAt(h, h.entity().position()), 1.1 * k);
					Vec3 pos = KitCore.up(far, 1.0 * k).add(captain.subtract(KitCore.up(far, 1.0 * k)).scale(progress));
					if (prop != null) prop.glide(h, pos, KitCore.yawOf(new double[] {-dir[0], -dir[1]}), 0f, true);
					if (left % 2 == 0) {
						KitCore.puff(h, KitCore.Look.dust(BRASS, 1.5f).spread(0.15, 0.15, 0.15).count(1), pos, false);
					}
					if (left <= 1) {
						if (prop != null) {
							prop.remove(h);
							prop = null;
						}
						throwsLeft--;
						if (throwsLeft > 0) {
							Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
							if (target == null) {
								phase = 5;
								voices.tick(h.level());
								return true;
							}
							start = groundAt(h, h.entity().position());
							dir = KitCore.flatDir(start, landing(h, target));
							total = Math.max(KitCore.windup(rng, 10, 6, 0.25), LOCK + 4);
							left = total;
							warned = false;
							phase = 0;
							voices.tick(h.level());
							return false;
						}
						settleLeft = 7;
						phase = 4;
					} else {
						left--;
					}
				}
				case 4 -> {
					if (settleLeft <= 1) phase = 5;
					else settleLeft--;
				}
				default -> {
				}
			}
			voices.tick(h.level());
			return phase == 5;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) {
				prop.remove(h);
				prop = null;
			}
		}
	}

	// ---- Bilge Burst ----
	static final class BilgeBurst implements KitAttack {
		record Settings(double radius, float damage, float edge, int windup, double push, double lift) {
		}

		Settings s;
		double k;
		Vec3 center;
		int left, total;
		boolean warned;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static BilgeBurst start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int windup = (int) Math.round(v.ranged("bilge_burst.windup_seconds", 0.8, 0.2, 10.0) * 20.0);
			if (enraged) windup = (int) Math.round(windup * 0.84);
			BilgeBurst a = new BilgeBurst();
			a.s = new Settings(v.ranged("bilge_burst.radius", 5.6, 1.5, 10.0),
				(float) v.ranged("bilge_burst.damage", 12.0, 0.0, 1000.0),
				(float) v.ranged("bilge_burst.edge_share", 0.5, 0.0, 1.0), windup,
				v.ranged("bilge_burst.push", 0.8, 0.0, 4.0),
				v.ranged("bilge_burst.lift", 0.3, 0.0, 3.0));
			a.center = groundAt(h, h.entity().position());
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.windup - 6, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			a.k = k;
			a.voices.play(h.entity().getEyePosition(), BILGE_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (settleLeft >= 0) {
				if (settleLeft <= 1) done = true;
				else settleLeft--;
				voices.tick(h.level());
				return done;
			}
			double radius = s.radius * k;
			PALETTE.draw(h, KitCore.markPoints(center, radius, left, total), left);
			if (left % 3 == 0) {
				List<Vec3> swirl = KitCore.ring(KitCore.up(center, 0.14), radius * 0.55, 14, left * 0.12);
				KitCore.draw(h, KitCore.Look.of("minecraft:bubble").spread(0.2, 0.1, 0.2).count(1), swirl, false);
			}
			if (!warned && left <= LOCK) {
				warned = true;
				KitCore.sound(h.level(), "entity.drowned.ambient", KitCore.up(center, 0.9), 1.8f, 1.4f);
			}
			if (left <= 1) {
				KitCore.Blow blow = new KitCore.Blow(s.damage, true).push(s.push, s.lift);
				KitCore.hitDisc(h, center, radius, 3.5 * k, center, blow, s.edge);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", BRINE), KitCore.up(center, 0.7), true);
				KitCore.blast(h, KitCore.up(center, 0.4), BRINE_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(center, 0.08), radius + 1.4, 10,
					KitCore.Look.dust(BRINE, 1.7f)).trail(KitCore.Look.of("minecraft:splash")));
				KitCore.draw(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3, 0.3, 0.3).count(2),
					KitCore.ring(KitCore.up(center, 0.4), radius * 0.65, 16, 0.0), true);
				voices.play(KitCore.up(center, 0.7), BILGE_BURST);
				settleLeft = 7;
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	// ---- Barnacle Mines ----
	static final class BarnacleMines implements KitAttack {
		record Settings(double range, int count, int arm, int armed, double trigger, double blast, float damage,
			float edge, double push, double lift) {
		}

		static final class Mine {
			Vec3 at;
			int state; // 0 arming, 1 armed
			int left;
			KitCore.Prop prop;
		}

		Settings s;
		double k;
		final List<Vec3> spots = new ArrayList<>();
		final List<Mine> mines = new ArrayList<>();
		int gap;
		int tick;
		final KitCore.Voices voices = new KitCore.Voices();

		static BarnacleMines start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int arm = (int) Math.round(v.ranged("barnacle_mines.arm_seconds", 0.8, 0.05, 20.0) * 20.0);
			if (enraged) arm = (int) Math.round(arm * 0.84);
			String key = enraged ? "barnacle_mines.mines_enraged" : "barnacle_mines.mines";
			BarnacleMines a = new BarnacleMines();
			a.s = new Settings(v.ranged("barnacle_mines.range", 44.0, 8.0, 64.0),
				(int) v.ranged(key, enraged ? 4.0 : 3.0, 1.0, 8.0),
				arm,
				(int) Math.round(v.ranged("barnacle_mines.armed_seconds", 4.0, 0.05, 20.0) * 20.0),
				v.ranged("barnacle_mines.trigger_radius", 1.9, 0.5, 5.0),
				v.ranged("barnacle_mines.blast_radius", 2.9, 1.0, 8.0),
				(float) v.ranged("barnacle_mines.damage", 13.0, 0.0, 1000.0),
				(float) v.ranged("barnacle_mines.edge_share", 0.5, 0.0, 1.0),
				v.ranged("barnacle_mines.push", 0.6, 0.0, 4.0),
				v.ranged("barnacle_mines.lift", 0.4, 0.0, 3.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = landing(h, target0);
			a.k = k;
			a.spots.add(target);
			double base = rng.range(0.0, KitCore.TAU);
			for (int i = 1; i < Math.max(1, a.s.count); i++) {
				double ang = base + i / (double) Math.max(1, a.s.count) * KitCore.TAU;
				double r = rng.range(2.8, 4.4) * k;
				Vec3 raw = new Vec3(target.x + r * Math.cos(ang), target.y, target.z + r * Math.sin(ang));
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.5), 2.5, 7.0);
				a.spots.add(g != null ? g : raw);
			}
			a.voices.play(h.entity().getEyePosition(), MINES_OPEN);
			return a;
		}

		void plant(KitHost h, Vec3 at) {
			Mine m = new Mine();
			m.at = at;
			m.prop = KitCore.spawnBlock(h, "minecraft:sea_lantern", KitCore.up(at, 0.35), 0f, 0f,
				KitCore.Pose.block(0.55f, 0.55f, 0.55f), KitCore.Style.glowing(BRASS).glide(2));
			KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.3, 0.2, 0.3).count(8),
				KitCore.up(at, 0.3), true);
			m.state = 0;
			m.left = s.arm;
			mines.add(m);
		}

		void detonate(KitHost h, Vec3 at, int index) {
			double radius = s.blast * k;
			KitCore.Blow blow = new KitCore.Blow(s.damage, true).push(s.push, s.lift);
			KitCore.hitDisc(h, at, radius, 3.2 * k, at, blow, s.edge);
			Mine m = mines.get(index);
			if (m.prop != null) m.prop.remove(h);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", BRINE), KitCore.up(at, 0.5), true);
			KitCore.blast(h, KitCore.up(at, 0.4), BRINE_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.08), radius + 1.4, 8,
				KitCore.Look.dust(BRINE, 1.7f)).trail(KitCore.Look.of("minecraft:splash")));
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(radius * 0.5, 0.4, radius * 0.5)
				.speed(0.05).count(18), KitCore.up(at, 0.5), true);
			voices.play(KitCore.up(at, 0.6), MINES_BOOM);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!spots.isEmpty()) {
				if (gap > 0) gap--;
				else {
					Vec3 spot = spots.remove(0);
					plant(h, spot);
					gap = 5;
				}
			}
			double trigger = s.trigger * k;
			double blast = s.blast * k;
			List<Vec3> players = new ArrayList<>();
			for (net.minecraft.server.level.ServerPlayer p : h.cx().fighters(64.0)) players.add(p.position());
			int i = 0;
			while (i < mines.size()) {
				Mine m = mines.get(i);
				Vec3 at = m.at;
				if (m.state == 0) {
					List<Vec3> outer = KitCore.ring(KitCore.up(at, 0.12), blast, 18, 0.0);
					KitCore.draw(h, KitCore.Look.dust(DEPTH, 1.3f), outer, true);
					int l = Math.max(1, m.left);
					PALETTE.draw(h, KitCore.markPoints(at, trigger, l, s.arm), l);
					if (m.left <= 1) {
						voices.play(h.entity().getEyePosition(), MINES_ARM);
						m.state = 1;
						m.left = s.armed;
					} else {
						m.left--;
					}
					i++;
				} else {
					PALETTE.draw(h, KitCore.markPoints(at, blast, 1, 1), 1);
					List<Vec3> inner = KitCore.ring(KitCore.up(at, 0.13), trigger, 14, tick * 0.15);
					PALETTE.draw(h, inner, 1);
					boolean tripped = false;
					for (Vec3 p : players) {
						if (KitCore.flatDist(p, at) <= trigger && Math.abs(p.y - at.y) <= 2.5 * k) {
							tripped = true;
							break;
						}
					}
					if (tripped) {
						detonate(h, at, i);
						mines.remove(i);
						continue;
					}
					if (m.left <= 1) {
						if (m.prop != null) m.prop.remove(h);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25, 0.2, 0.25).count(6),
							KitCore.up(at, 0.4), true);
						mines.remove(i);
						continue;
					}
					m.left--;
					i++;
				}
			}
			voices.tick(h.level());
			return spots.isEmpty() && mines.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Mine m : mines) if (m.prop != null) m.prop.remove(h);
			mines.clear();
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.drownedPrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.drownedRite();
	}

}
