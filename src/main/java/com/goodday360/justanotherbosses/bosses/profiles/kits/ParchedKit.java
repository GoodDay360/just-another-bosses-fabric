package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Desert Parched (rust/src/bosses/parched): The Debt, sun sweep, shards, mirage, volley, hail. */
public final class ParchedKit implements Kit {
	static final int GOLD = 0xFFCC33;
	static final int CRIMSON = 0xE0452B;
	static final int DUE = 0xFFE27A;
	static final int LOCK = 8;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(GOLD, 1.5f),
		KitCore.Look.dust(CRIMSON, 1.8f), LOCK);

	static final KitCore.Blast SUN_BLAST = new KitCore.Blast(2.6f, "minecraft:explosion", "minecraft:entity.blaze.shoot",
		new Object[] {"minecraft:flame", 3}, new Object[] {"minecraft:smoke", 2},
		new Object[] {"minecraft:white_ash", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.parched.ambient", 0.55f, 4.5f),
		KitCore.hit(0, "entity.skeleton.shoot", 0.6f, 3.5f),
		KitCore.roll(4, "block.sand.break", 0.6f, 3.0f, 3, 5, 0.05f),
		KitCore.hit(26, "entity.parched.hurt", 0.65f, 3.5f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.parched.hurt", 0.5f, 5.0f),
		KitCore.roll(0, "block.respawn_anchor.charge", 0.55f, 3.0f, 4, 7, 0.1f),
		KitCore.roll(4, "block.sand.break", 0.55f, 3.0f, 4, 7, 0.08f),
		KitCore.hit(44, "entity.blaze.shoot", 0.5f, 4.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.parched.death", 0.5f, 5.0f),
		KitCore.hit(0, "entity.skeleton.death", 0.7f, 4.0f),
		KitCore.roll(4, "block.sand.break", 0.6f, 3.0f, 4, 5, -0.05f),
		KitCore.hit(26, "block.glass.break", 0.8f, 3.0f));

	static final KitCore.Note[] DEBT_OPEN = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.55f, 4.5f),
		KitCore.hit(0, "entity.parched.ambient", 0.6f, 3.0f),
		KitCore.roll(3, "block.sand.break", 0.7f, 2.5f, 2, 4, 0.06f));
	static final KitCore.Note[] DEBT_SNAP = KitCore.score(
		KitCore.hit(0, "block.sand.break", 0.6f, 4.0f),
		KitCore.hit(0, "entity.parched.ambient", 1.1f, 3.0f),
		KitCore.hit(2, "block.respawn_anchor.charge", 0.7f, 2.5f));
	static final KitCore.Note[] DEBT_DUE = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.5f, 4.5f),
		KitCore.hit(0, "entity.arrow.shoot", 0.5f, 4.0f),
		KitCore.roll(3, "entity.parched.ambient", 0.7f, 3.0f, 3, 4, 0.06f));

	static final KitCore.Note[] SUN_OPEN = KitCore.score(
		KitCore.hit(0, "entity.parched.ambient", 0.55f, 4.5f),
		KitCore.hit(0, "entity.blaze.shoot", 0.7f, 3.0f),
		KitCore.roll(4, "block.fire.ambient", 0.7f, 2.8f, 3, 5, 0.06f));
	static final KitCore.Note[] SUN_BURST = KitCore.score(
		KitCore.hit(0, "entity.blaze.shoot", 0.5f, 4.0f),
		KitCore.hit(0, "block.fire.ambient", 0.8f, 3.0f),
		KitCore.hit(1, "entity.generic.explode", 0.85f, 2.5f));

	static final KitCore.Note[] SHARD_OPEN = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.6f, 4.0f),
		KitCore.hit(0, "entity.parched.ambient", 0.7f, 3.0f),
		KitCore.roll(4, "entity.arrow.shoot", 0.6f, 2.5f, 2, 4, 0.08f));
	static final KitCore.Note[] SHARD_FIRE = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.5f, 4.5f),
		KitCore.hit(0, "entity.arrow.shoot", 0.5f, 4.0f),
		KitCore.hit(0, "entity.parched.hurt", 0.8f, 3.0f));

	static final KitCore.Note[] MIRAGE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.parched.ambient", 0.7f, 4.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.8f, 3.0f),
		KitCore.hit(1, "block.sand.break", 0.7f, 3.0f));
	static final KitCore.Note[] MIRAGE_FLASH = KitCore.score(
		KitCore.hit(0, "entity.generic.explode", 0.85f, 4.0f),
		KitCore.hit(0, "entity.parched.hurt", 0.7f, 3.5f),
		KitCore.hit(1, "block.glass.break", 0.9f, 3.0f));

	static final KitCore.Note[] VOLLEY_OPEN = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.55f, 4.5f),
		KitCore.hit(0, "entity.parched.ambient", 0.65f, 3.0f),
		KitCore.roll(4, "entity.arrow.shoot", 0.6f, 2.5f, 2, 4, 0.08f));
	static final KitCore.Note[] VOLLEY_THROW = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.5f, 4.5f),
		KitCore.hit(0, "entity.arrow.shoot", 0.55f, 3.5f));
	static final KitCore.Note[] VOLLEY_HIT = KitCore.score(
		KitCore.hit(0, "entity.arrow.hit_player", 0.65f, 4.0f),
		KitCore.hit(0, "entity.parched.hurt", 0.8f, 3.0f),
		KitCore.hit(1, "block.sand.break", 0.8f, 2.5f));

	static final KitCore.Note[] HAIL_OPEN = KitCore.score(
		KitCore.hit(0, "entity.skeleton.shoot", 0.5f, 4.5f),
		KitCore.hit(0, "entity.parched.ambient", 0.6f, 3.0f),
		KitCore.roll(4, "entity.arrow.shoot", 0.6f, 2.5f, 3, 4, 0.07f));
	static final KitCore.Note[] HAIL_BURST = KitCore.score(
		KitCore.hit(0, "entity.arrow.shoot", 0.5f, 5.0f),
		KitCore.hit(0, "entity.skeleton.shoot", 0.8f, 3.5f),
		KitCore.roll(2, "entity.arrow.hit_player", 0.7f, 3.5f, 3, 3, 0.08f));

	// ---- Presence: the bones that circle it ----
	private final List<KitCore.Prop> props = new ArrayList<>();
	private final List<KitCore.Prop> extra = new ArrayList<>();
	private double spin;
	private int presentTick;
	private boolean hot;
	private double spread = 1.0;
	private KitCore.Playing turnSound;

	private int lastAbility = -1;
	private LivingEntity lastTarget;

	@Override
	public boolean handlesEnrage() {
		return true;
	}

	@Override
	public int enrageTicks(KitHost h) {
		return 48;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		ItemStack helm = new ItemStack(Items.GOLDEN_HELMET);
		helm.set(DataComponents.CUSTOM_NAME, Component.literal("Crown of Dust"));
		helm.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(EquipmentSlot.HEAD, helm);
		ItemStack bow = new ItemStack(Items.BOW);
		bow.set(DataComponents.CUSTOM_NAME, Component.literal("The Dry Answer"));
		bow.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(EquipmentSlot.MAINHAND, bow);
	}

	private void ensureProps(KitHost h) {
		if (!props.isEmpty() || presentTick % 10 != 0) return;
		Vec3 feet = h.entity().position();
		int glow = hot ? 0xFF6600 : 0xFFDD88;
		for (int i = 0; i < 3; i++) {
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(feet.x + 1.7 * Math.cos(a), feet.y + 1.4, feet.z + 1.7 * Math.sin(a));
			KitCore.Prop prop = bone(h, at, 1.05f, glow);
			if (prop != null) props.add(prop);
		}
		spread = 1.0;
	}

	private static KitCore.Prop bone(KitHost h, Vec3 at, float scale, int glow) {
		return KitCore.spawnItem(h, "minecraft:bone", at, 0f, 0f, KitCore.Pose.sized(scale),
			KitCore.Style.glowing(glow).glide(2));
	}

	private void placeProps(KitHost h, double radius, double lift) {
		Vec3 feet = h.entity().position();
		int n = Math.max(1, props.size());
		for (int i = 0; i < props.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(presentTick * 0.16 + i) * 0.1;
			props.get(i).glide(h, new Vec3(feet.x + radius * Math.cos(a), feet.y + lift + bob,
				feet.z + radius * Math.sin(a)), (float) Math.toDegrees(a) + 90.0f, 0.0f, true);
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
		if (phase > 0) hot = false;
		ensureProps(h);
		presentTick = 1;
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.3), ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 5.2, 14, KitCore.Look.dust(GOLD, 1.7f))
			.trail(KitCore.Look.of("minecraft:smoke")));
		KitCore.stage(h, new KitCore.Column(at, 3.8, 0.5, 12, 20,
			KitCore.Look.of("minecraft:white_ash").spread(0.2, 0.35, 0.2)));
		KitCore.puff(h, KitCore.Look.block("minecraft:sand").spread(0.6, 0.3, 0.6).speed(0.1).count(16),
			KitCore.up(feet, 0.3), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		if (enraged && !hot) {
			hot = true;
			for (KitCore.Prop p : props) p.remove(h);
			props.clear();
			presentTick = 0;
		}
		ensureProps(h);
		presentTick++;
		spin += hot ? 0.22 : 0.1;
		if (presentTick % 2 == 0) {
			double radius = (enraged ? 2.0 : 1.7) * spread;
			placeProps(h, radius, 1.4);
		}
		if (presentTick % 4 == 0) {
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.dust(GOLD, 1.1f).spread(0.45, 0.3, 0.45).count(1),
				KitCore.up(feet, 0.6), false);
			if (h.rng().unit() < 0.35) {
				KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.35, 0.3, 0.35).count(1),
					KitCore.up(feet, 0.5), false);
			}
		}
	}

	@Override
	public void enrageTick(KitHost h, int t, int total) {
		ensureProps(h);
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		if (t == 0) {
			turnSound = new KitCore.Playing(TURN);
			KitCore.stage(h, new KitCore.Vortex(feet, 8.0, 4.5, 42, 6, true, KitCore.Look.of("minecraft:smoke")));
		}
		if (turnSound != null && !turnSound.tick(h.level(), KitCore.up(feet, 1.2))) turnSound = null;
		presentTick++;
		if (t < 38) spread = 1.0 + 2.2 * KitCore.easeOut(t / 28.0);
		else spread = 1.0 + 2.2 * (1.0 - KitCore.easeIn((t - 38) / 6.0));
		if (t % 2 == 0) placeProps(h, 1.7 * spread, 1.4 + 0.4 * (spread - 1.0));
		if (t == 38 && extra.isEmpty()) {
			hot = true;
			for (int i = 0; i < 3; i++) {
				double a = i / 3.0 * KitCore.TAU;
				Vec3 spot = new Vec3(feet.x + 2.8 * Math.cos(a), feet.y + 1.1, feet.z + 2.8 * Math.sin(a));
				KitCore.Prop prop = bone(h, spot, 0.85f, 0xFF6600);
				if (prop != null) extra.add(prop);
			}
		}
		if (t == 42) {
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", DUE), KitCore.up(feet, 1.3), true);
			KitCore.blast(h, KitCore.up(feet, 0.9), new KitCore.Blast(5.5f, "minecraft:explosion_emitter",
				"minecraft:entity.blaze.shoot", new Object[] {"minecraft:flame", 3},
				new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:white_ash", 2}));
			KitCore.stage(h, new KitCore.Shockwave(at, 12.0, 16, KitCore.Look.dust(GOLD, 1.8f))
				.trail(KitCore.Look.of("minecraft:smoke")));
			KitCore.stage(h, new KitCore.Column(at, 9.0, 0.7, 6, 14,
				KitCore.Look.of("minecraft:white_ash").spread(0.2, 0.4, 0.2)));
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.Prop.removeAll(h, props);
		KitCore.Prop.removeAll(h, extra);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.3), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 8.0, 0.6, 18, 32,
			KitCore.Look.of("minecraft:white_ash").spread(0.2, 0.45, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, last ? 10.0 : 5.0, 18, KitCore.Look.dust(GOLD, 1.8f))
			.trail(KitCore.Look.of("minecraft:smoke")));
		KitCore.blast(h, KitCore.up(feet, 1.1), new KitCore.Blast(last ? 5.0f : 2.5f, "minecraft:explosion",
			"minecraft:entity.parched.death", new Object[] {"minecraft:flame", 3},
			new Object[] {"minecraft:smoke", 2}, new Object[] {"minecraft:white_ash", 2}));
		if (last) {
			KitCore.Debris.burst(h, "minecraft:smooth_sandstone", at, 6, 0.5, 0.2f, h.rng());
		}
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, props);
		KitCore.Prop.removeAll(h, extra);
	}

	// ---- Brain ----

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enragedFlag, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<net.minecraft.server.level.ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null && h.cx().fighters(h.profile().reach).isEmpty()) return null;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0) {
			pool.add(0);
			pool.add(2);
		} else if (frac > 0.5f) {
			pool.add(0);
			pool.add(2);
			pool.add(4);
		} else {
			for (int i = 0; i < 6; i++) pool.add(i);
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
		double k = KitCore.scaleFor(h, "parched", "phase_1", 1.51) / 1.51;
		boolean enraged = h.enraged();
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> DebtMark.start(h, h.rng(), focus, enraged, k);
			case 1 -> SunSweep.start(h, h.rng(), focus, enraged, k);
			case 2 -> BoneShards.start(h, h.rng(), focus, enraged, k);
			case 3 -> Mirage.start(h, h.rng(), focus, enraged, k);
			case 4 -> WitheringVolley.start(h, h.rng(), focus, enraged, k);
			case 5 -> ArrowHail.start(h, h.rng(), focus, enraged, k);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	// ---- Attacks ----

	static final class DebtMark implements KitAttack {
		record Arrow(KitCore.Prop prop, Vec3 pos, int left) {
		}

		record SunMark(Vec3 at, int left, int total, boolean warned) {
		}

		// settings
		double range, sigilRadius, arrowCost, speed;
		int sigil, debtTicks, maxArrows, life;
		float arrowDamage, reflect;
		double k;
		LivingEntity focus;
		final KitCore.Voices voices = new KitCore.Voices();
		int state; // 0 sigil,1 channel,2 collect,3 settle,4 done
		Vec3 at;
		int left, total;
		boolean warned;
		int markedId = -1;
		float lastHealth;
		float debtAmount;
		final List<Arrow> arrows = new ArrayList<>();
		int settleLeft;
		int collectLeft;

		static DebtMark start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			DebtMark a = new DebtMark();
			a.k = k;
			a.range = v.ranged("debt_mark.range", 44.0, 8.0, 64.0);
			a.sigil = (int) Math.round(v.ranged("debt_mark.sigil_seconds", 0.8, 0.1, 30.0) * 20.0);
			a.sigilRadius = v.ranged("debt_mark.sigil_radius", 3.0, 1.0, 8.0);
			a.debtTicks = (int) Math.round(v.ranged("debt_mark.debt_seconds", 3.6, 0.1, 30.0) * 20.0);
			a.arrowCost = v.ranged("debt_mark.arrow_cost", 0.25, 0.01, 10.0);
			String maxKey = enraged ? "debt_mark.max_arrows_enraged" : "debt_mark.max_arrows";
			a.maxArrows = (int) v.ranged(maxKey, enraged ? 8.0 : 6.0, 1.0, 16.0);
			a.arrowDamage = (float) v.ranged("debt_mark.arrow_damage", 4.0, 0.0, 1000.0);
			a.reflect = (float) v.ranged("debt_mark.reflect_damage", 4.0, 0.0, 1000.0);
			a.speed = v.ranged("debt_mark.arrow_speed", 0.42, 0.1, 2.0);
			a.life = (int) v.ranged("debt_mark.arrow_life_ticks", 55.0, 10.0, 200.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target == null) return null;
			a.at = KitCore.landing(h, target);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.sigil - 4, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			a.focus = focus;
			a.state = 0;
			a.voices.play(h.entity().getEyePosition(), DEBT_OPEN);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			switch (state) {
				case 0 -> tickSigil(h);
				case 1 -> tickChannel(h);
				case 2 -> tickCollect(h);
				case 3 -> {
					if (settleLeft <= 1) state = 4;
					else settleLeft--;
				}
				default -> {
				}
			}
			voices.tick(h.level());
			return state == 4;
		}

		private void tickSigil(KitHost h) {
			double radius = sigilRadius * k;
			if (left > LOCK) {
				Vec3 target = KitCore.aimAt(h, focus, range * 1.5);
				if (target != null) at = KitCore.landing(h, target);
			}
			List<Vec3> points = KitCore.markPoints(at, radius, left, total);
			PALETTE.draw(h, points, left);
			if (!warned && left <= LOCK) {
				warned = true;
				KitCore.sound(h.level(), "entity.skeleton.shoot", KitCore.up(at, 0.8), 1.8f, 1.3f);
			}
			if (left <= 1) {
				LivingEntity marked = null;
				for (Player p : h.cx().fighters(64.0)) {
					Vec3 pos = p.position();
					if (KitCore.flatDist(pos, at) <= radius && Math.abs(pos.y - at.y) <= 2.5 * k) {
						marked = p;
						if (p == focus) break;
					}
				}
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", DUE), KitCore.up(at, 0.7), true);
				KitCore.puff(h, KitCore.Look.dust(DUE, 1.7f).spread(radius * 0.4, 0.3, radius * 0.4).count(12),
					KitCore.up(at, 0.4), true);
				if (marked != null) {
					voices.play(KitCore.up(at, 0.6), DEBT_SNAP);
					lastHealth = h.entity().getHealth();
					markedId = marked.getId();
					debtAmount = 0;
					left = debtTicks;
					state = 1;
				} else {
					settleLeft = 4;
					state = 3;
				}
			} else {
				left--;
			}
		}

		private void tickChannel(KitHost h) {
			LivingEntity prey = entity(h, markedId);
			if (prey == null || !prey.isAlive()) {
				settleLeft = 6;
				state = 3;
				return;
			}
			float health = h.entity().getHealth();
			if (health < lastHealth) debtAmount += lastHealth - health;
			lastHealth = health;
			Vec3 pos = prey.position();
			Vec3 ground = KitCore.landing(h, pos);
			double radius = 1.8 * k;
			List<Vec3> ring = KitCore.ring(KitCore.up(ground, 0.13), radius, 22, left * 0.05);
			KitCore.draw(h, KitCore.Look.dust(DUE, 1.6f), ring, true);
			double frac = Math.max(0.0, Math.min(1.0, debtAmount / (float) (arrowCost * maxArrows)));
			if (frac > 0.02) {
				List<Vec3> inner = KitCore.ring(KitCore.up(ground, 0.14), radius * frac, 16, -left * 0.08);
				KitCore.draw(h, KitCore.Look.dust(CRIMSON, 1.7f), inner, true);
			}
			if (left % 3 == 0) {
				KitCore.puff(h, KitCore.Look.tinted("minecraft:enchant", DUE).spread(0.5, 0.5, 0.5).count(2),
					KitCore.up(ground, 1.0), false);
			}
			if (left <= 1) {
				int count = debtAmount <= 0 ? 0 : Math.max(1, Math.min(maxArrows,
					(int) Math.ceil(debtAmount / arrowCost)));
				Vec3 eyes = h.entity().getEyePosition();
				for (int i = 0; i < count; i++) {
					double a = i / (double) Math.max(1, count) * KitCore.TAU;
					Vec3 arrowPos = new Vec3(eyes.x + 0.5 * Math.cos(a), eyes.y + 0.4, eyes.z + 0.5 * Math.sin(a));
					KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:arrow", arrowPos, 0f, 0f,
						KitCore.Pose.sized(1.2f * (float) k), KitCore.Style.glowing(DUE).glide(2));
					arrows.add(new Arrow(prop, arrowPos, life));
				}
				if (count > 0) voices.play(eyes, DEBT_DUE);
				else KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.3, 0.3, 0.3).count(6), eyes, true);
				if (arrows.isEmpty()) {
					settleLeft = 4;
					state = 3;
				} else {
					collectLeft = life;
					state = 2;
				}
			} else {
				left--;
			}
		}

		private void tickCollect(KitHost h) {
			Vec3 origin = h.entity().position();
			LivingEntity target = entity(h, markedId);
			int i = 0;
			while (i < arrows.size()) {
				Arrow a = arrows.get(i);
				boolean keep = false;
				if (target != null && target.isAlive()) {
					Vec3 goal = target.position().add(0, 1.0, 0);
					Vec3 delta = goal.subtract(a.pos());
					double d = delta.length();
					if (d <= 0.9) {
						if (KitCore.shieldBlocks(target, origin)) {
							KitCore.sound(h.level(), "item.shield.block", goal, 1.6f, 1.5f);
							BossUtil.physical(h.level(), h.entity(), reflect, target, h.entity());
							KitCore.puff(h, KitCore.Look.dust(GOLD, 1.8f).spread(0.4, 0.4, 0.4).count(10), goal, true);
						} else {
							BossUtil.physical(h.level(), target, arrowDamage, h.entity(), h.entity());
							KitCore.puff(h, KitCore.Look.dust(CRIMSON, 1.6f).spread(0.35, 0.35, 0.35).count(8), goal, true);
							KitCore.sound(h.level(), "entity.arrow.hit_player", goal, 1.6f, 1.0f);
						}
						keep = false;
					} else {
						Vec3 ndir = delta.scale(1.0 / d);
						Vec3 npos = a.pos().add(ndir.scale(speed * k));
						if (a.prop() != null) {
							a.prop().glide(h, npos, KitCore.yawOf(new double[] {ndir.x, ndir.z}), 0.0f, true);
						}
						int nleft = a.left() - 1;
						if (nleft > 0) {
							arrows.set(i, new Arrow(a.prop(), npos, nleft));
							keep = true;
						}
					}
				}
				if (keep) {
					i++;
				} else {
					Arrow removed = arrows.remove(i);
					if (removed.prop() != null) removed.prop().remove(h);
				}
			}
			if (arrows.isEmpty() || collectLeft <= 1 || target == null || !target.isAlive()) {
				for (Arrow a : arrows) if (a.prop() != null) a.prop().remove(h);
				arrows.clear();
				settleLeft = 6;
				state = 3;
			} else {
				collectLeft--;
			}
		}

		private static LivingEntity entity(KitHost h, int id) {
			net.minecraft.world.entity.Entity e = h.level().getEntity(id);
			return e instanceof LivingEntity le ? le : null;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Arrow a : arrows) if (a.prop() != null) a.prop().remove(h);
			arrows.clear();
		}
	}

	static final class SunSweep implements KitAttack {
		record SunMark(Vec3 at, int left, int total, boolean warned) {
		}

		record Settings(double range, double arcRadius, double arc, int marks, double radius, float damage,
			float edge, int windup, int stagger) {
		}

		Settings s;
		double k;
		Vec3 center;
		final List<SunMark> marks = new ArrayList<>();
		final KitCore.Voices voices = new KitCore.Voices();
		int settleLeft = -1;
		boolean done;

		static SunSweep start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			String mk = enraged ? "sun_sweep.marks_enraged" : "sun_sweep.marks";
			SunSweep a = new SunSweep();
			a.s = new Settings(v.ranged("sun_sweep.range", 44.0, 8.0, 64.0),
				v.ranged("sun_sweep.arc_radius", 10.0, 3.0, 20.0),
				Math.toRadians(v.ranged("sun_sweep.arc_degrees", 125.0, 20.0, 300.0)),
				(int) v.ranged(mk, enraged ? 6.0 : 5.0, 1.0, 12.0),
				v.ranged("sun_sweep.radius", 2.8, 0.8, 8.0),
				(float) v.ranged("sun_sweep.damage", 9.0, 0.0, 1000.0),
				(float) v.ranged("sun_sweep.edge_share", 0.7, 0.0, 1.0),
				(int) Math.round(v.ranged("sun_sweep.windup_seconds", 0.7, 0.1, 10.0) * 20.0),
				(int) v.ranged("sun_sweep.stagger_ticks", 5.0, 1.0, 30.0));
			a.k = k;
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = KitCore.landing(h, target0);
			a.center = KitCore.aimGround(h, h.entity().position());
			double[] base = KitCore.flatDir(a.center, target);
			double half = a.s.arc * 0.5;
			int n = Math.max(1, a.s.marks);
			double r = a.s.arcRadius * k;
			int lead = Math.max(a.s.windup - 4, LOCK + 4);
			for (int i = 0; i < n; i++) {
				double ang = n == 1 ? 0.0 : -half + a.s.arc * i / (n - 1.0);
				double[] d = KitCore.turn(base, ang);
				Vec3 raw = KitCore.ahead(a.center, d, r);
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.5), 2.5, 7.0);
				Vec3 at = g != null ? g : raw;
				int totalM = lead + i * a.s.stagger;
				a.marks.add(new SunMark(at, totalM, totalM, false));
			}
			a.voices.play(h.entity().getEyePosition(), SUN_OPEN);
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
			int i = 0;
			while (i < marks.size()) {
				SunMark m = marks.get(i);
				if (m.left() > 0) {
					List<Vec3> points = KitCore.markPoints(m.at(), radius, m.left(), m.total());
					PALETTE.draw(h, points, m.left());
					if (!m.warned() && m.left() <= LOCK) {
						marks.set(i, new SunMark(m.at(), m.left(), m.total(), true));
						KitCore.sound(h.level(), "entity.blaze.shoot", KitCore.up(m.at(), 0.7), 1.6f, 1.4f);
					}
					if (m.left() <= 1) {
						KitCore.Blow blow = new KitCore.Blow(s.damage, true).push(0.3, 0.35);
						KitCore.hitDisc(h, m.at(), radius, 3.2 * k, m.at(), blow, s.edge);
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", CRIMSON), KitCore.up(m.at(), 0.7), true);
						KitCore.blast(h, KitCore.up(m.at(), 0.4), SUN_BLAST);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(m.at(), 0.08), radius + 1.4, 8,
							KitCore.Look.dust(GOLD, 1.7f)).trail(KitCore.Look.of("minecraft:smoke")));
						KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(radius * 0.45, 0.3, radius * 0.45)
							.count(12), KitCore.up(m.at(), 0.4), true);
						voices.play(KitCore.up(m.at(), 0.6), SUN_BURST);
						marks.remove(i);
						continue;
					}
					marks.set(i, new SunMark(m.at(), m.left() - 1, m.total(), m.warned()));
				}
				i++;
			}
			if (marks.isEmpty()) settleLeft = 6;
			voices.tick(h.level());
			return false;
		}
	}

	static final class BoneShards implements KitAttack {
		record Settings(double range, double length, double half, double spread, float damage, int windup) {
		}

		Settings s;
		double k;
		Vec3 start;
		LivingEntity focus;
		double[] base;
		int left, total;
		boolean warned;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static BoneShards start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int wind = (int) Math.round(v.ranged("bone_shards.windup_seconds", 0.95, 0.2, 10.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.84);
			BoneShards a = new BoneShards();
			a.s = new Settings(v.ranged("bone_shards.range", 44.0, 8.0, 64.0),
				v.ranged("bone_shards.length", 17.0, 4.0, 32.0),
				v.ranged("bone_shards.half_width", 0.95, 0.2, 3.0),
				Math.toRadians(v.ranged("bone_shards.spread_degrees", 17.0, 2.0, 45.0)),
				(float) v.ranged("bone_shards.damage", 12.0, 0.0, 1000.0), wind);
			a.k = k;
			Vec3 target = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target == null) return null;
			a.start = KitCore.aimGround(h, h.entity().position());
			a.base = KitCore.flatDir(a.start, KitCore.landing(h, target));
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.windup - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			a.focus = focus;
			a.voices.play(h.entity().getEyePosition(), SHARD_OPEN);
			return a;
		}

		double[][] lanes(double[] b) {
			return new double[][] {KitCore.turn(b, -s.spread), b, KitCore.turn(b, s.spread)};
		}

		List<Vec3> strips(double[] b, int left, int total) {
			double len = s.length * k, half = s.half * k;
			Vec3 ground = KitCore.up(start, 0.12);
			List<Vec3> points = new ArrayList<>();
			for (double[] dir : lanes(b)) points.addAll(KitCore.strip(ground, dir, len, half, 13, 3));
			double grow = Math.max(0.05, Math.min(1.0, 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total)));
			points.addAll(KitCore.line(ground, KitCore.up(KitCore.ahead(start, b, len * grow), 0.12), 9));
			return points;
		}

		@Override
		public boolean tick(KitHost h) {
			if (settleLeft >= 0) {
				if (settleLeft <= 1) done = true;
				else settleLeft--;
				voices.tick(h.level());
				return done;
			}
			if (left > LOCK) {
				Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
				if (target != null) base = KitCore.flatDir(start, KitCore.landing(h, target));
			}
			PALETTE.draw(h, strips(base, left, total), left);
			if (!warned && left <= LOCK) {
				warned = true;
				KitCore.sound(h.level(), "entity.skeleton.shoot", KitCore.up(start, 1.2), 1.9f, 1.3f);
			}
			if (left <= 1) {
				double len = s.length * k, half = s.half * k;
				double[][] lanes = lanes(base);
				for (Player p : h.cx().fighters(64.0)) {
					Vec3 at = p.position();
					double d = KitCore.flatDist(at, start);
					if (d > len || at.y < start.y - 2.0 || at.y > start.y + 3.5 * k) continue;
					boolean on = false;
					for (double[] dir : lanes) {
						if (KitCore.onLane(start, dir, len, half, at)) {
							on = true;
							break;
						}
					}
					if (on) {
						KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.5, 0.4);
						KitCore.land(h, p, start, blow);
					}
				}
				Vec3 origin = KitCore.up(start, 1.1 * k);
				for (double[] dir : lanes) {
					List<Vec3> ray = KitCore.line(origin, KitCore.up(KitCore.ahead(start, dir, len), 0.6), 9);
					KitCore.draw(h, KitCore.Look.dust(CRIMSON, 1.8f), ray, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.15, 0.15, 0.15).count(2), origin, true);
				}
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", CRIMSON), origin, true);
				voices.play(origin, SHARD_FIRE);
				settleLeft = 7;
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	static final class Mirage implements KitAttack {
		record Settings(double range, double radius, float damage, float edge, int blind, int fuse, double distance) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Vec3 old, dest;
		int left, total;
		boolean warned;
		boolean hidden;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static Mirage start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int fuse = (int) Math.round(v.ranged("mirage.fuse_seconds", 0.85, 0.1, 20.0) * 20.0);
			Mirage a = new Mirage();
			int blind = (int) Math.round(v.ranged("mirage.blind_seconds", 2.5, 0.1, 20.0) * 20.0);
			a.s = new Settings(v.ranged("mirage.range", 44.0, 8.0, 64.0),
				v.ranged("mirage.radius", 4.4, 1.0, 10.0),
				(float) v.ranged("mirage.damage", 9.0, 0.0, 1000.0),
				(float) v.ranged("mirage.edge_share", 0.5, 0.0, 1.0),
				blind, enraged ? (int) Math.round(fuse * 0.85) : fuse,
				v.ranged("mirage.distance", 8.0, 2.0, 16.0));
			a.k = k;
			Vec3 target = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target == null) return null;
			Vec3 tland = KitCore.landing(h, target);
			a.old = KitCore.aimGround(h, h.entity().position());
			double[] away = KitCore.flatDir(tland, a.old);
			double ang = rng.range(0.4, 0.9) * (rng.unit() < 0.5 ? 1.0 : -1.0);
			double[] side = KitCore.turn(away, ang);
			Vec3 raw = KitCore.ahead(a.old, side, a.s.distance * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 2.0), 3.0, 10.0);
			a.dest = g != null ? g : new Vec3(raw.x, a.old.y, raw.z);
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.fuse - 4, LOCK + 4), 6, 0.25), LOCK + 4);
			a.left = a.total;
			a.focus = focus;
			a.voices.play(h.entity().getEyePosition(), MIRAGE_OPEN);
			h.entity().setInvisible(true);
			a.hidden = true;
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5 * k, 0.6 * k, 0.5 * k)
				.speed(0.05).count(14), KitCore.up(a.old, 1.0 * k), true);
			KitCore.puff(h, KitCore.Look.dust(DUE, 1.5f).spread(0.5 * k, 0.6 * k, 0.5 * k).count(10),
				KitCore.up(a.old, 1.0 * k), true);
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
			PALETTE.draw(h, KitCore.markPoints(old, radius, left, total), left);
			if (left % 3 == 0) {
				KitCore.puff(h, KitCore.Look.of("minecraft:flame").spread(radius * 0.35, 0.1, radius * 0.35).count(3),
					KitCore.up(old, 0.2), false);
			}
			if (!warned && left <= LOCK) {
				warned = true;
				KitCore.sound(h.level(), "entity.parched.ambient", KitCore.up(old, 0.9), 1.9f, 1.3f);
			}
			if (left <= 1) {
				KitCore.Blow blow = new KitCore.Blow(s.damage, true).push(0.3, 0.3);
				List<LivingEntity> struck = KitCore.hitDisc(h, old, radius, 3.4 * k, old, blow, s.edge);
				for (LivingEntity e : struck) KitCore.applyEffect(e, "minecraft:blindness", s.blind, 0);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", DUE), KitCore.up(old, 1.0), true);
				KitCore.blast(h, KitCore.up(old, 0.5), SUN_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(old, 0.08), radius + 1.6, 9,
					KitCore.Look.dust(CRIMSON, 1.7f)).trail(KitCore.Look.of("minecraft:smoke")));
				KitCore.stage(h, new KitCore.Column(KitCore.up(old, 0.05), 4.0 * k, 0.45 * k, 4, 5,
					KitCore.Look.of("minecraft:white_ash").spread(0.12, 0.3, 0.12)));
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(radius * 0.5, 0.5, radius * 0.5)
					.speed(0.05).count(18), KitCore.up(old, 0.5), true);
				voices.play(KitCore.up(old, 0.8), MIRAGE_FLASH);
				h.entity().setInvisible(false);
				hidden = false;
				h.entity().teleportTo(dest.x, dest.y + 0.05, dest.z);
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4 * k, 0.5 * k, 0.4 * k)
					.speed(0.05).count(10), KitCore.up(dest, 1.0 * k), true);
				settleLeft = 7;
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (hidden) {
				h.entity().setInvisible(false);
				hidden = false;
			}
		}
	}

	static final class WitheringVolley implements KitAttack {
		record Aim(Vec3 at, int left, int total, boolean warned) {
		}

		record Flight(KitCore.Prop prop, Vec3 from, Vec3 at, int left, int total, int markTotal) {
		}

		record Settings(double range, double radius, float damage, float edge, int wither, int arrows, int flight,
			int interval) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		int remaining, gap;
		Aim aim;
		final List<Flight> flights = new ArrayList<>();
		final KitCore.Voices voices = new KitCore.Voices();

		static WitheringVolley start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			int wither = (int) Math.round(v.ranged("withering_volley.wither_seconds", 3.5, 0.05, 20.0) * 20.0);
			String key = enraged ? "withering_volley.arrows_enraged" : "withering_volley.arrows";
			int flight = (int) v.ranged("withering_volley.flight_ticks", 11.0, LOCK + 2.0, 40.0);
			WitheringVolley a = new WitheringVolley();
			a.s = new Settings(v.ranged("withering_volley.range", 44.0, 8.0, 64.0),
				v.ranged("withering_volley.radius", 2.8, 0.8, 8.0),
				(float) v.ranged("withering_volley.damage", 10.0, 0.0, 1000.0),
				(float) v.ranged("withering_volley.edge_share", 0.5, 0.0, 1.0),
				wither, (int) v.ranged(key, enraged ? 4.0 : 3.0, 1.0, 8.0), flight,
				(int) v.ranged("withering_volley.interval_ticks", 3.0, 1.0, 20.0));
			Vec3 target = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target == null) return null;
			Vec3 at = KitCore.landing(h, target);
			int left = Math.max(8, KitCore.windup(rng, 12, 5, 0.2));
			a.k = k;
			a.focus = focus;
			a.remaining = a.s.arrows;
			a.gap = 0;
			a.aim = new Aim(at, left, left + a.s.flight, false);
			a.remaining--;
			a.voices.play(h.entity().getEyePosition(), VOLLEY_OPEN);
			return a;
		}

		private void beginAim(KitHost h, Rng rng) {
			Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
			if (target == null) return;
			Vec3 at = KitCore.landing(h, target);
			int left = Math.max(6, KitCore.windup(rng, 9, 5, 0.25));
			aim = new Aim(at, left, left + s.flight, false);
			remaining--;
		}

		private void launch(KitHost h, Aim a) {
			Vec3 eyes = h.entity().getEyePosition();
			KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:arrow", eyes, 0f, 0f,
				KitCore.Pose.sized(1.2f * (float) k), KitCore.Style.glowing(0xFFDD88).glide(2));
			voices.play(eyes, VOLLEY_THROW);
			flights.add(new Flight(prop, eyes, a.at(), s.flight, s.flight, Math.max(a.total(), s.flight)));
			gap = s.interval;
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (aim == null && remaining > 0) {
				if (gap > 0) gap--;
				else beginAim(h, rng);
			}
			double radius = s.radius * k;
			if (aim != null) {
				int toImpact = aim.left() + s.flight;
				if (toImpact > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
					if (target != null) aim = new Aim(KitCore.landing(h, target), aim.left(), aim.total(), aim.warned());
				}
				PALETTE.draw(h, KitCore.markPoints(aim.at(), radius, toImpact, aim.total()), toImpact);
				if (!aim.warned() && toImpact <= LOCK) {
					aim = new Aim(aim.at(), aim.left(), aim.total(), true);
					KitCore.sound(h.level(), "entity.skeleton.shoot", KitCore.up(aim.at(), 0.8), 1.7f, 1.4f);
				}
				if (aim.left() <= 1) {
					Aim fired = aim;
					aim = null;
					launch(h, fired);
				} else {
					aim = new Aim(aim.at(), aim.left() - 1, aim.total(), aim.warned());
				}
			}
			int i = 0;
			while (i < flights.size()) {
				Flight f = flights.get(i);
				Vec3 at = f.at();
				if (f.left() > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
					if (target != null) at = KitCore.landing(h, target);
				}
				double progress = 1.0 - Math.max(0, f.left() - 1) / (double) Math.max(1, f.total());
				Vec3 pos = f.from().add(KitCore.up(at, 0.3).subtract(f.from()).scale(progress));
				pos = pos.add(0, Math.sin(progress * Math.PI) * 1.8 * k, 0);
				if (f.prop() != null) f.prop().glide(h, pos);
				PALETTE.draw(h, KitCore.markPoints(at, radius, f.left(), f.markTotal()), f.left());
				if (f.left() <= 1) {
					if (f.prop() != null) f.prop().remove(h);
					Vec3 from = h.entity().position();
					KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.4, 0.3);
					List<LivingEntity> struck = KitCore.hitDisc(h, at, radius, 3.2 * k, from, blow, s.edge);
					for (LivingEntity e : struck) KitCore.applyEffect(e, "minecraft:wither", s.wither, 0);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", CRIMSON), KitCore.up(at, 0.6), true);
					KitCore.puff(h, KitCore.Look.dust(CRIMSON, 1.6f).spread(radius * 0.45, 0.35, radius * 0.45)
						.count(10), KitCore.up(at, 0.4), true);
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(radius * 0.45, 0.35, radius * 0.45)
						.count(10), KitCore.up(at, 0.4), true);
					voices.play(KitCore.up(at, 0.6), VOLLEY_HIT);
					flights.remove(i);
				} else {
					flights.set(i, new Flight(f.prop(), f.from(), at, f.left() - 1, f.total(), f.markTotal()));
					i++;
				}
			}
			voices.tick(h.level());
			boolean waiting = remaining > 0 || aim != null || gap > 0;
			return !waiting && flights.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Flight f : flights) if (f.prop() != null) f.prop().remove(h);
			flights.clear();
		}
	}

	static final class ArrowHail implements KitAttack {
		record Settings(double range, int arrows, double scatter, double spacing, double radius, float damage,
			float edge, int windup) {
		}

		Settings s;
		double k;
		final List<Vec3> spots = new ArrayList<>();
		int left, total;
		boolean warned;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static ArrowHail start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			String key = enraged ? "arrow_hail.arrows_enraged" : "arrow_hail.arrows";
			int wind = (int) Math.round(v.ranged("arrow_hail.windup_seconds", 1.15, 0.2, 10.0) * 20.0);
			if (enraged) wind = (int) Math.round(wind * 0.85);
			ArrowHail a = new ArrowHail();
			a.s = new Settings(v.ranged("arrow_hail.range", 44.0, 8.0, 64.0),
				(int) v.ranged(key, enraged ? 8.0 : 6.0, 1.0, 16.0),
				v.ranged("arrow_hail.scatter", 6.5, 1.0, 12.0),
				v.ranged("arrow_hail.min_spacing", 1.7, 0.5, 6.0),
				v.ranged("arrow_hail.radius", 2.15, 0.6, 6.0),
				(float) v.ranged("arrow_hail.damage", 10.0, 0.0, 1000.0),
				(float) v.ranged("arrow_hail.edge_share", 0.6, 0.0, 1.0), wind);
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			Vec3 target = KitCore.landing(h, target0);
			a.k = k;
			a.spots.add(target);
			double scatter = a.s.scatter * k;
			double spacing = a.s.spacing * k;
			for (int i = 1; i < Math.max(1, a.s.arrows); i++) {
				Vec3 picked = target;
				for (int attempt = 0; attempt < 8; attempt++) {
					double r = rng.range(0.0, scatter);
					double ang = rng.range(0.0, KitCore.TAU);
					Vec3 raw = new Vec3(target.x + r * Math.cos(ang), target.y, target.z + r * Math.sin(ang));
					Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.5), 2.5, 6.0);
					Vec3 spot = g != null ? g : raw;
					boolean ok = true;
					for (Vec3 sp : a.spots) if (KitCore.flatDist(sp, spot) < spacing) {
						ok = false;
						break;
					}
					if (ok) {
						picked = spot;
						break;
					}
				}
				a.spots.add(picked);
			}
			a.total = Math.max(KitCore.windup(rng, Math.max(a.s.windup - 6, LOCK + 4), 8, 0.25), LOCK + 4);
			a.left = a.total;
			a.voices.play(h.entity().getEyePosition(), HAIL_OPEN);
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
			for (Vec3 spot : spots) PALETTE.draw(h, KitCore.markPoints(spot, radius, left, total), left);
			if (!warned && left <= LOCK) {
				warned = true;
				Vec3 first = spots.get(0);
				KitCore.sound(h.level(), "entity.skeleton.shoot", KitCore.up(first, 0.8), 1.8f, 1.4f);
			}
			if (left <= 1) {
				KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.3, 0.4);
				for (Vec3 spot : spots) {
					KitCore.hitDisc(h, spot, radius, 3.4 * k, KitCore.up(spot, 10.0), blow, s.edge);
					List<Vec3> streak = KitCore.line(KitCore.up(spot, 1.0), KitCore.up(spot, 9.0), 9);
					KitCore.draw(h, KitCore.Look.dust(CRIMSON, 1.6f), streak, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(radius * 0.45, 0.3, radius * 0.45)
						.count(6), KitCore.up(spot, 0.4), true);
				}
				Vec3 first = spots.get(0);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", DUE), KitCore.up(first, 0.8), true);
				KitCore.blast(h, KitCore.up(first, 0.4), SUN_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(first, 0.08), radius * 2.4, 9,
					KitCore.Look.dust(GOLD, 1.6f)));
				voices.play(KitCore.up(first, 0.8), HAIL_BURST);
				settleLeft = 7;
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.parchedPrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.parchedRite();
	}

}
