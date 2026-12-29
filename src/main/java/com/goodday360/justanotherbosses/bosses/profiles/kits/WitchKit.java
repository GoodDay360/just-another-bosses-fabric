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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Coven Matriarch (rust/src/bosses/witch): The Brew, Bottle Toss, Coven Circle, Vanish. */
public final class WitchKit implements Kit {
	static final double REACH = 36.0;
	static final int VIOLET = 0x9B30FF;
	static final int ACID = 0xE6FF8A;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(VIOLET, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(ACID, 1.8f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast HEX_BLAST = new KitCore.Blast(3.0f, "minecraft:witch",
		"minecraft:entity.splash_potion.break", new Object[] {"minecraft:witch", 3},
		new Object[] {"minecraft:splash", 2}, new Object[] {"minecraft:large_smoke", 1});
	static final KitCore.Blast SPLASH_BLAST = new KitCore.Blast(2.2f, "minecraft:splash",
		"minecraft:entity.splash_potion.break", new Object[] {"minecraft:splash", 3},
		new Object[] {"minecraft:witch", 2}, new Object[] {"minecraft:large_smoke", 1});

	static final KitCore.Note[] ARRIVAL = KitCore.score(
		KitCore.hit(0, "entity.witch.ambient", 0.55f, 4.0f),
		KitCore.hit(4, "block.brewing_stand.brew", 0.55f, 3.5f),
		KitCore.roll(8, "block.brewing_stand.brew", 0.5f, 2.5f, 6, 5, 0.07f),
		KitCore.hit(34, "entity.witch.ambient", 0.7f, 3.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.witch.death", 0.5f, 4.0f),
		KitCore.hit(0, "block.brewing_stand.brew", 0.5f, 4.0f),
		KitCore.roll(4, "entity.splash_potion.break", 0.6f, 2.5f, 4, 5, 0.08f),
		KitCore.hit(24, "entity.generic.extinguish_fire", 0.5f, 3.0f));
	static final KitCore.Note[] BREW_OPEN = KitCore.score(
		KitCore.hit(0, "entity.witch.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "block.brewing_stand.brew", 0.55f, 3.5f),
		KitCore.roll(6, "block.brewing_stand.brew", 0.5f, 2.8f, 6, 6, 0.05f));
	static final KitCore.Note[] BREW_SPOIL = KitCore.score(
		KitCore.hit(0, "block.brewing_stand.brew", 0.5f, 4.0f),
		KitCore.hit(1, "entity.generic.extinguish_fire", 0.55f, 3.5f),
		KitCore.hit(2, "block.glass.break", 0.7f, 2.5f),
		KitCore.hit(5, "entity.witch.ambient", 0.5f, 3.0f));
	static final KitCore.Note[] BREW_LAUNCH = KitCore.score(
		KitCore.hit(0, "entity.witch.throw", 0.55f, 3.5f),
		KitCore.hit(0, "item.bottle.fill", 0.7f, 2.5f));
	static final KitCore.Note[] BREW_CURSE = KitCore.score(
		KitCore.hit(0, "entity.splash_potion.break", 0.5f, 4.5f),
		KitCore.hit(2, "entity.witch.ambient", 0.55f, 3.5f),
		KitCore.roll(4, "block.brewing_stand.brew", 0.5f, 2.5f, 4, 4, -0.04f));
	static final KitCore.Note[] TOSS_OPEN = KitCore.score(
		KitCore.hit(0, "entity.witch.throw", 0.65f, 3.5f),
		KitCore.hit(0, "entity.witch.ambient", 0.8f, 2.5f),
		KitCore.roll(4, "item.bottle.fill", 0.7f, 2.0f, 2, 4, 0.15f));
	static final KitCore.Note[] TOSS_THROW = KitCore.score(
		KitCore.hit(0, "entity.splash_potion.throw", 0.7f, 3.0f),
		KitCore.hit(0, "entity.witch.ambient", 1.1f, 2.0f));
	static final KitCore.Note[] TOSS_BREAK = KitCore.score(
		KitCore.hit(0, "entity.splash_potion.break", 0.55f, 3.5f),
		KitCore.hit(0, "block.glass.break", 0.85f, 2.5f),
		KitCore.hit(2, "entity.witch.ambient", 1.15f, 2.0f));
	static final KitCore.Note[] TOSS_PULSE = KitCore.score(
		KitCore.hit(0, "block.brewing_stand.brew", 1.35f, 2.2f),
		KitCore.hit(1, "entity.witch.ambient", 1.5f, 1.4f));
	static final KitCore.Note[] CIRCLE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.witch.ambient", 0.55f, 4.0f),
		KitCore.hit(0, "block.respawn_anchor.charge", 0.5f, 3.0f),
		KitCore.roll(4, "block.brewing_stand.brew", 0.5f, 2.8f, 5, 5, 0.06f));
	static final KitCore.Note[] CIRCLE_PULSE = KitCore.score(
		KitCore.hit(0, "block.brewing_stand.brew", 0.5f, 4.0f),
		KitCore.hit(0, "entity.witch.ambient", 0.7f, 3.0f),
		KitCore.hit(3, "entity.generic.extinguish_fire", 0.6f, 2.5f));
	static final KitCore.Note[] VANISH = KitCore.score(
		KitCore.hit(0, "entity.witch.ambient", 0.75f, 3.5f),
		KitCore.hit(0, "entity.enderman.teleport", 0.8f, 2.0f),
		KitCore.roll(4, "entity.witch.ambient", 0.9f, 2.0f, 2, 3, 0.2f));
	static final KitCore.Note[] APPEAR = KitCore.score(
		KitCore.hit(0, "entity.enderman.teleport", 0.6f, 3.5f),
		KitCore.hit(0, "entity.witch.ambient", 1.1f, 3.0f),
		KitCore.hit(6, "entity.splash_potion.throw", 0.65f, 3.0f));
	static final KitCore.Note[] IMPACT = KitCore.score(
		KitCore.hit(0, "entity.splash_potion.break", 0.6f, 3.5f),
		KitCore.hit(1, "entity.witch.ambient", 1.2f, 2.5f));

	private int circleIn, auraIn, lastMove = -1;
	private float lastHealth, brewCredit;
	private LivingEntity lastTarget;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.45;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.MAINHAND, Items.SPLASH_POTION, "The Unbound Brew");
		equip(e, EquipmentSlot.OFFHAND, Items.POTION, "Last Measure");
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	static double scaled(KitHost h) {
		return KitCore.scaleFor(h, "witch", "phase_1", 1.54) / 1.54;
	}

	static Vec3 landing(KitHost h, Vec3 target) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(target, 0.5), 2.0, 6.0);
		return g != null ? g : target;
	}

	static void danger(KitHost h, List<Vec3> pts, int left) {
		PALETTE.draw(h, pts, left);
	}

	static List<Vec3> markPoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(56, (int) (radius * 8.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(KitCore.ring(g, inner, (int) (n * grow) + 4, left * 0.15));
		return pts;
	}

	static KitCore.Prop flaskProp(KitHost h, Vec3 at, float scale) {
		return KitCore.spawnItem(h, "minecraft:splash_potion", at, 0f, 0f, KitCore.Pose.sized(scale),
			KitCore.Style.glowing(VIOLET).glide(2));
	}

	static void hex(List<LivingEntity> victims, String effect, int ticks, int amp) {
		for (LivingEntity e : victims) KitCore.applyEffect(e, effect, Math.max(1, ticks), amp);
	}

	void brewHeal(KitHost h, float amount) {
		if (amount <= 0) return;
		if (h.entity().getHealth() < h.entity().getMaxHealth()) {
			h.entity().heal(amount);
			brewCredit += amount;
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		Vec3 feet = h.entity().position();
		double k = scaled(h);
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.4 * k), ARRIVAL));
		KitCore.stage(h, new KitCore.Column(at, 3.4 * k, 0.8 * k, 14, 24,
			KitCore.Look.of("minecraft:witch").spread(0.15, 0.35, 0.15)));
		KitCore.stage(h, new KitCore.Shockwave(at, 5.2 * k, 18, KitCore.Look.dust(VIOLET, 1.6f))
			.trail(KitCore.Look.of("minecraft:large_smoke")));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.8 * k, 0.4, 0.8 * k).count(24),
			KitCore.up(feet, 0.5), true);
		KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.6, 0.3, 0.6).count(16),
			KitCore.up(feet, 0.9), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		float health = h.entity().getHealth();
		if (lastHealth > 0 && health > lastHealth + brewCredit + 0.05f) {
			float cap = h.entity().getMaxHealth();
			h.entity().setHealth(Math.min(cap, lastHealth + brewCredit));
			KitCore.removeEffect(h.entity(), "minecraft:instant_health");
			KitCore.removeEffect(h.entity(), "minecraft:regeneration");
		}
		brewCredit = 0;
		lastHealth = h.entity().getHealth();
		if (circleIn > 0) circleIn--;
		auraIn--;
		if (auraIn <= 0) {
			auraIn = 4;
			double k = scaled(h);
			Vec3 feet = h.entity().position();
			KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.45 * k, 0.25 * k, 0.45 * k)
				.speed(0.02).count(2), KitCore.up(feet, 0.4 * k), false);
			if (h.rng().unit() < 0.3) {
				KitCore.puff(h, KitCore.Look.tinted("minecraft:entity_effect", VIOLET).spread(0.25, 0.25, 0.25).count(1),
					h.entity().getEyePosition(), false);
			}
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 feet = h.entity().position();
		double k = scaled(h);
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.2), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 4.0 * k, 0.9 * k, 18, 30,
			KitCore.Look.of("minecraft:witch").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.5 * k, 20, KitCore.Look.dust(VIOLET, 1.8f))
			.trail(KitCore.Look.of("minecraft:splash")));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(1.0 * k, 0.5, 1.0 * k).count(30),
			KitCore.up(feet, 0.7), true);
	}

	@Override
	public void clean(KitHost h) {
		lastHealth = 0;
		brewCredit = 0;
		circleIn = 0;
		auraIn = 0;
		lastMove = -1;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		boolean low = phase > 0;
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(low ? 1.5 : 1.25);
		moves.add(1); weights.add(1.0);
		moves.add(3); weights.add(low ? 0.95 : 0.7);
		if (phase > 0 && circleIn <= 0) {
			moves.add(2); weights.add(low ? 1.1 : 0.85);
		}
		for (int i = 0; i < moves.size(); i++) if (moves.get(i) == lastMove) weights.set(i, weights.get(i) * 0.25);
		double total = 0;
		for (double w : weights) total += w;
		double roll = h.rng().unit() * total;
		int choice = moves.get(moves.size() - 1);
		for (int i = 0; i < moves.size(); i++) {
			roll -= weights.get(i);
			if (roll < 0) { choice = moves.get(i); break; }
		}
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		double k = scaled(h);
		KitAttack attack = switch (choice) {
			case 0 -> Brew.start(this, h, h.rng(), focus, low, k);
			case 1 -> BottleToss.start(this, h, h.rng(), focus, low, k);
			case 2 -> {
				KitAttack c = CovenCircle.start(this, h, h.rng(), focus, low, k);
				if (c != null) circleIn = 360;
				yield c;
			}
			default -> Vanish.start(this, h, h.rng(), focus, k);
		};
		lastTarget = target;
		if (attack != null) lastMove = choice;
		return attack;
	}

	static final class Brew implements KitAttack {
		final WitchKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		Vec3 at, cauldronAt, flightFrom;
		KitCore.Prop cauldron, flask;
		double k, radius;
		float damage, edge, startHealth;
		int channel, flight, curse, left, total, flightLeft, markTotal, mode, subLeft, tick;
		// mode 0 channel,1 flight,2 spoil,3 settle
		boolean warned;

		private Brew(WitchKit kit) { this.kit = kit; }

		static Brew start(WitchKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			Vec3 feet = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, 60.0);
			if (aim == null) return null;
			Brew a = new Brew(kit);
			a.focus = focus; a.k = k;
			a.radius = v.ranged("cauldron_hex.radius", 5.2, 1.5, 12.0) * k;
			a.damage = (float) v.ranged("cauldron_hex.damage", 11.0, 0.0, 1000.0);
			a.edge = (float) v.ranged("cauldron_hex.edge_share", 0.4, 0.0, 1.0);
			int ch = (int) Math.round(v.ranged("cauldron_hex.channel_seconds", 2.0, 0.1, 30.0) * 20.0);
			a.channel = enraged ? (int) Math.round(ch * 0.78) : ch;
			a.flight = Math.max(4, (int) Math.round(v.ranged("cauldron_hex.flight_seconds", 0.6, 0.1, 30.0) * 20.0));
			a.curse = (int) Math.round(v.ranged("cauldron_hex.curse_seconds", 6.0, 0.1, 30.0) * 20.0);
			a.at = landing(h, aim);
			a.total = Math.max(LOCK + 4, KitCore.windup(rng, Math.max(a.channel - 8, 10), 9, 0.3));
			a.left = a.total;
			a.markTotal = a.total + a.flight;
			double[] dir = KitCore.flatDir(feet, aim);
			Vec3 ahead = KitCore.ahead(feet, dir, 0.85 * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(ahead, 0.8), 2.0, 6.0);
			a.cauldronAt = g != null ? g : feet;
			a.cauldron = KitCore.spawnBlock(h, "minecraft:cauldron", a.cauldronAt, 0f, 0f,
				KitCore.Pose.block((float) k, 1.0f, (float) k), KitCore.Style.glowing(VIOLET).glide(2));
			a.startHealth = h.entity().getHealth();
			a.voices.play(KitCore.up(a.cauldronAt, 1.1), BREW_OPEN);
			return a;
		}

		void spoil(KitHost h) {
			Vec3 at = KitCore.up(cauldronAt, 1.0);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7, 0.5, 0.7).speed(0.05).count(30), at, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:splash").spread(0.6, 0.4, 0.6).speed(0.1).count(20), at, true);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:entity_effect", VIOLET).spread(0.5, 0.5, 0.5).count(10), at, true);
			if (cauldron != null) { cauldron.remove(h); cauldron = null; }
			voices.play(at, BREW_SPOIL);
			mode = 2; subLeft = 26;
		}

		void launch(KitHost h) {
			flightFrom = KitCore.up(cauldronAt, 1.0);
			if (cauldron != null) { cauldron.remove(h); cauldron = null; }
			flask = flaskProp(h, flightFrom, (float) (1.15 * k));
			voices.play(flightFrom, BREW_LAUNCH);
			KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.3, 0.3, 0.3).count(12), flightFrom, true);
			mode = 1; flightLeft = flight;
		}

		void burst(KitHost h, Rng rng) {
			double rad = radius;
			KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.5, 0.4);
			List<LivingEntity> struck = KitCore.disc(h, at, rad, 3.2 * k, blow, edge);
			hex(struck, "minecraft:poison", curse, 1);
			hex(struck, "minecraft:slowness", curse, 0);
			hex(struck, "minecraft:weakness", curse, 0);
			KitCore.blast(h, KitCore.up(at, 0.4), HEX_BLAST);
			KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(rad * 0.45, 0.4, rad * 0.45).speed(0.08).count(30),
				KitCore.up(at, 0.5), true);
			KitCore.stage(h, new KitCore.Shockwave(at, rad + 2.0, 12, KitCore.Look.dust(VIOLET, 1.8f))
				.trail(KitCore.Look.of("minecraft:witch")));
			KitCore.stage(h, new KitCore.Column(at, 4.2 * k, 0.6 * k, 5, 6,
				KitCore.Look.of("minecraft:witch").spread(0.15, 0.35, 0.15)));
			voices.play(KitCore.up(at, 0.8), BREW_CURSE);
			mode = 3; subLeft = 8;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (mode == 0) {
				float health = h.entity().getHealth();
				if (health < startHealth - 0.001f) {
					spoil(h);
				} else {
					int toImpact = left + flight;
					if (toImpact > LOCK) {
						Vec3 aim = KitCore.aimAt(h, focus, 70.0);
						if (aim != null) at = landing(h, aim);
					}
					danger(h, markPoints(at, radius, toImpact, markTotal), toImpact);
					double rise = 1.0 - left / (double) Math.max(1, total);
					Vec3 rim = KitCore.up(cauldronAt, 1.05);
					if (left % 3 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.25 * k, 0.1, 0.25 * k)
							.speed(0.04).count(2), rim, false);
						KitCore.puff(h, KitCore.Look.dust(VIOLET, 1.4f).spread(0.3 * k, 0.25, 0.3 * k)
							.speed(0.03).count(2), KitCore.up(rim, 0.4 + 1.6 * rise * k), false);
					}
					if (left % 10 == 0) {
						kit.brewHeal(h, (float) (1.4 * k));
						KitCore.puff(h, KitCore.Look.of("minecraft:totem_of_undying").spread(0.3 * k, 0.3, 0.3 * k)
							.speed(0.04).count(4), rim, true);
					}
					if (!warned && toImpact <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "block.brewing_stand.brew", rim, 1.6f, 1.7f);
					}
					if (left <= 1) launch(h);
					else left--;
				}
			} else if (mode == 1) {
				if (flightLeft > LOCK) {
					Vec3 aim = KitCore.aimAt(h, focus, 70.0);
					if (aim != null) at = landing(h, aim);
				}
				if (flightLeft == LOCK) {
					KitCore.sound(h.level(), "block.brewing_stand.brew", KitCore.up(cauldronAt, 1.1), 1.6f, 1.7f);
				}
				double progress = 1.0 - Math.max(0, flightLeft - 1) / (double) Math.max(1, flight);
				Vec3 pos = flightFrom.add(KitCore.up(at, 0.25).subtract(flightFrom).scale(progress));
				pos = new Vec3(pos.x, pos.y + Math.sin(progress * Math.PI) * 2.4 * k, pos.z);
				if (flask != null) flask.glide(h, pos);
				if (flightLeft % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.12, 0.12, 0.12).count(2), pos, true);
				}
				danger(h, markPoints(at, radius, flightLeft, markTotal), flightLeft);
				if (flightLeft <= 1) {
					if (flask != null) { flask.remove(h); flask = null; }
					burst(h, rng);
				} else flightLeft--;
			} else if (mode == 2) {
				if (subLeft % 3 == 0) {
					Vec3 eyes = h.entity().getEyePosition();
					List<Vec3> ring = KitCore.ring(KitCore.up(eyes, 0.25 * k), 0.55 * k, 6, subLeft * 0.35);
					KitCore.draw(h, KitCore.Look.tinted("minecraft:entity_effect", VIOLET).sized(1.4f), ring, true);
				}
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			} else if (mode == 3) {
				if (subLeft % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.4, 0.2, 0.4).count(2),
						KitCore.up(at, 0.6), false);
				}
				if (subLeft <= 1) mode = 4;
				else subLeft--;
			}
			voices.tick(h.level());
			return mode == 4;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (cauldron != null) { cauldron.remove(h); cauldron = null; }
			if (flask != null) { flask.remove(h); flask = null; }
		}
	}

	static final class BottleToss implements KitAttack {
		final WitchKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Aim { Vec3 at; int left, total; boolean warned; }
		static final class Flight { KitCore.Prop prop; Vec3 from, prev, to; int left, total, markTotal, age; }
		static final class Pool { Vec3 at; int left, pulseIn; double radius; }
		LivingEntity focus;
		double k, range, radius, poolRadius, damage, poolDamage;
		int remaining, gap, flasks, flight, poolTicks, pulseEvery;
		Aim aim;
		final List<Flight> flights = new ArrayList<>();
		final List<Pool> pools = new ArrayList<>();
		boolean opened;

		private BottleToss(WitchKit kit) { this.kit = kit; }

		static BottleToss start(WitchKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			BottleToss a = new BottleToss(kit);
			a.focus = focus; a.k = k;
			a.range = v.ranged("bottle_toss.range", 28.0, 6.0, 64.0);
			if (KitCore.aimAt(h, focus, a.range * 1.5) == null) return null;
			a.flasks = (int) v.ranged(enraged ? "bottle_toss.flasks_enraged" : "bottle_toss.flasks", enraged ? 4.0 : 3.0, 1.0, 8.0);
			a.remaining = a.flasks;
			a.radius = v.ranged("bottle_toss.radius", 2.8, 0.8, 8.0);
			a.damage = v.ranged("bottle_toss.damage", 8.0, 0.0, 1000.0);
			a.poolTicks = (int) Math.round(v.ranged("bottle_toss.pool_seconds", 2.4, 0.1, 30.0) * 20.0);
			a.poolRadius = v.ranged("bottle_toss.pool_radius", 2.8, 0.8, 8.0);
			a.pulseEvery = Math.max(4, (int) Math.round(v.ranged("bottle_toss.pulse_seconds", 0.6, 0.1, 30.0) * 20.0));
			a.poolDamage = v.ranged("bottle_toss.pool_damage", 3.0, 0.0, 1000.0);
			a.flight = Math.max(LOCK + 4, (int) Math.round(v.ranged("bottle_toss.flight_seconds", 0.7, 0.1, 30.0) * 20.0));
			return a;
		}

		void beginAim(KitHost h, Rng rng) {
			Vec3 tgt = KitCore.aimAt(h, focus, range * 1.5);
			if (tgt == null) return;
			Aim a = new Aim();
			a.at = landing(h, tgt);
			a.left = Math.max(6, KitCore.windup(rng, flasks > 3 ? 7 : 9, 5, 0.25));
			a.total = a.left + flight;
			aim = a;
			remaining--;
			if (!opened) {
				opened = true;
				voices.play(h.entity().getEyePosition(), TOSS_OPEN);
			}
		}

		void launch(KitHost h, Aim a) {
			Vec3 eyes = h.entity().getEyePosition();
			double[] dir = KitCore.flatDir(eyes, a.at);
			Vec3 hand = KitCore.ahead(KitCore.up(eyes, -0.2 * k), dir, 0.6 * k);
			Flight f = new Flight();
			f.prop = flaskProp(h, hand, (float) (1.05 * k));
			f.from = hand; f.prev = hand; f.to = a.at;
			f.left = flight; f.total = flight; f.markTotal = Math.max(a.total, flight);
			flights.add(f);
			voices.play(hand, TOSS_THROW);
			gap = flasks > 3 ? 3 : 5;
		}

		static boolean blocked(KitHost h, Vec3 at) {
			double r = 0.14;
			return BossUtil.hasCollisions(h.level(), new AABB(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r));
		}

		void shatter(KitHost h, Flight f) {
			if (f.prop != null) { f.prop.remove(h); f.prop = null; }
			Vec3 at = f.to;
			double rad = radius * k;
			KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(0.4, 0.3);
			List<LivingEntity> struck = KitCore.disc(h, at, rad, 3.0 * k, blow, 0.5f);
			hex(struck, "minecraft:slowness", 40, 0);
			KitCore.blast(h, KitCore.up(at, 0.4), SPLASH_BLAST);
			KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(rad * 0.5, 0.35, rad * 0.5).speed(0.06).count(24),
				KitCore.up(at, 0.5), true);
			voices.play(KitCore.up(at, 0.6), TOSS_BREAK);
			Pool p = new Pool();
			p.at = at; p.left = poolTicks; p.pulseIn = pulseEvery; p.radius = poolRadius * k;
			pools.add(p);
		}

		void tickPools(KitHost h) {
			for (int i = 0; i < pools.size(); ) {
				Pool p = pools.get(i);
				Vec3 g = KitCore.up(p.at, 0.12);
				KitCore.draw(h, KitCore.Look.dust(VIOLET, 1.6f), KitCore.ring(g, p.radius, 26, 0.0), true);
				if (p.left % 4 == 0) {
					KitCore.draw(h, KitCore.Look.of("minecraft:witch").spread(0.15, 0.1, 0.15).count(1),
						KitCore.ring(g, p.radius * 0.55, 8, p.left * 0.2), false);
				}
				p.left--; p.pulseIn--;
				boolean pulse = false;
				if (p.pulseIn <= 0) { p.pulseIn = pulseEvery; pulse = true; }
				if (pulse) {
					KitCore.Blow blow = new KitCore.Blow((float) poolDamage, true).push(0.0, 0.15);
					List<LivingEntity> struck = KitCore.disc(h, p.at, p.radius, 2.6 * k, blow, 0.8f);
					hex(struck, "minecraft:slowness", 40, 0);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:entity_effect", VIOLET)
						.spread(p.radius * 0.45, 0.25, p.radius * 0.45).count(10), KitCore.up(p.at, 0.5), true);
					voices.play(KitCore.up(p.at, 0.5), TOSS_PULSE);
				}
				if (p.left <= 0) pools.remove(i); else i++;
			}
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (aim == null && remaining > 0) {
				if (gap > 0) gap--; else beginAim(h, rng);
			}
			Aim fire = null;
			if (aim != null) {
				int toImpact = aim.left + flight;
				if (toImpact > LOCK) {
					Vec3 tgt = KitCore.aimAt(h, focus, range * 1.5);
					if (tgt != null) aim.at = landing(h, tgt);
				}
				danger(h, markPoints(aim.at, radius * k, toImpact, aim.total), toImpact);
				if (!aim.warned && toImpact <= LOCK) {
					aim.warned = true;
					KitCore.sound(h.level(), "item.bottle.fill", KitCore.up(aim.at, 0.8), 1.2f, 1.8f);
				}
				if (aim.left <= 1) { fire = aim; aim = null; }
				else aim.left--;
			}
			if (fire != null) launch(h, fire);
			for (int i = 0; i < flights.size(); ) {
				Flight f = flights.get(i);
				f.age++;
				if (f.left > LOCK) {
					Vec3 tgt = KitCore.aimAt(h, focus, range * 1.5);
					if (tgt != null) f.to = landing(h, tgt);
				}
				double progress = 1.0 - Math.max(0, f.left - 1) / (double) Math.max(1, f.total);
				Vec3 at = f.from.add(KitCore.up(f.to, 0.25).subtract(f.from).scale(progress));
				at = new Vec3(at.x, at.y + Math.sin(progress * Math.PI) * 3.0 * k, at.z);
				Vec3 cover = null;
				if (f.age > 2 && f.left > 0) {
					Vec3 mid = f.prev.add(at).scale(0.5);
					if (blocked(h, at)) cover = at;
					else if (blocked(h, mid)) cover = mid;
				}
				if (cover != null) {
					Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(cover, 0.4), 1.5, 2.0);
					f.to = g != null ? g : new Vec3(cover.x, cover.y - 0.2, cover.z);
					shatter(h, f);
					flights.remove(i);
				} else {
					if (f.prop != null) f.prop.glide(h, at);
					f.prev = at;
					if (f.left % 2 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.1, 0.1, 0.1).count(1), at, false);
					}
					danger(h, markPoints(f.to, radius * k, f.left, f.markTotal), f.left);
					if (f.left <= 1) {
						shatter(h, f);
						flights.remove(i);
					} else { f.left--; i++; }
				}
			}
			tickPools(h);
			voices.tick(h.level());
			boolean waiting = remaining > 0 || aim != null || !flights.isEmpty();
			return !waiting && pools.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Flight f : flights) if (f.prop != null) f.prop.remove(h);
			flights.clear();
		}
	}

	static final class CovenCircle implements KitAttack {
		final WitchKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3[] corners = new Vec3[3];
		Vec3 centroid;
		final List<KitCore.Prop> stands = new ArrayList<>();
		double k, low, high, radius, damage;
		int charge, pulses, pulseEvery, left, total, leftPulses, pulseIn, nextStand, mode, tick, sinkLeft;
		boolean warned, raised;
		double[] centerAim;

		private CovenCircle(WitchKit kit) { this.kit = kit; }

		static CovenCircle start(WitchKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k) {
			Values v = h.values();
			double range = v.ranged("coven_circle.range", 28.0, 6.0, 64.0);
			Vec3 aim = KitCore.aimAt(h, focus, range * 1.5);
			if (aim == null) return null;
			CovenCircle a = new CovenCircle(kit);
			a.k = k;
			Vec3 center = landing(h, aim);
			a.radius = v.ranged("coven_circle.radius", 5.6, 2.0, 12.0) * k;
			double turn = rng.range(0.0, KitCore.TAU);
			for (int i = 0; i < 3; i++) {
				double ang = turn + i / 3.0 * KitCore.TAU;
				Vec3 spot = new Vec3(center.x + a.radius * Math.cos(ang), center.y, center.z + a.radius * Math.sin(ang));
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 1.5), 3.0, 8.0);
				a.corners[i] = g != null ? g : spot;
			}
			a.centroid = new Vec3((a.corners[0].x + a.corners[1].x + a.corners[2].x) / 3.0,
				(a.corners[0].y + a.corners[1].y + a.corners[2].y) / 3.0,
				(a.corners[0].z + a.corners[1].z + a.corners[2].z) / 3.0);
			double minY = Double.POSITIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
			for (Vec3 c : a.corners) { minY = Math.min(minY, c.y); maxY = Math.max(maxY, c.y); }
			a.low = minY - 0.5;
			a.high = maxY + 3.5 * k;
			KitCore.Pose tiny = KitCore.Pose.block(0.05f, 0.05f, 0.05f);
			for (Vec3 c : a.corners) {
				KitCore.Prop p = KitCore.spawnBlock(h, "minecraft:brewing_stand", c, 0f, 0f, tiny,
					KitCore.Style.glowing(VIOLET).glide(2));
				if (p != null) a.stands.add(p);
			}
			int ch = Math.max(LOCK + 2, (int) Math.round(v.ranged("coven_circle.charge_seconds", 1.4, 0.1, 30.0) * 20.0));
			a.charge = enraged ? (int) Math.round(ch * 0.78) : ch;
			a.pulses = (int) v.ranged("coven_circle.pulses", 3.0, 1.0, 8.0) + (enraged ? 1 : 0);
			a.pulseEvery = Math.max(6, (int) Math.round(v.ranged("coven_circle.pulse_seconds", 0.6, 0.1, 30.0) * 20.0));
			a.damage = v.ranged("coven_circle.damage", 6.0, 0.0, 1000.0);
			a.total = KitCore.windup(rng, Math.max(a.charge - 6, LOCK + 2), 6, 0.3);
			a.left = a.total;
			a.voices.play(KitCore.up(a.centroid, 1.0 * k), CIRCLE_OPEN);
			return a;
		}

		static boolean insideTriangle(Vec3 p, Vec3 a, Vec3 b, Vec3 c) {
			double d1 = (b.x - a.x) * (p.z - a.z) - (b.z - a.z) * (p.x - a.x);
			double d2 = (c.x - b.x) * (p.z - b.z) - (c.z - b.z) * (p.x - b.x);
			double d3 = (a.x - c.x) * (p.z - c.z) - (a.z - c.z) * (p.x - c.x);
			boolean neg = d1 < -1e-6 || d2 < -1e-6 || d3 < -1e-6;
			boolean pos = d1 > 1e-6 || d2 > 1e-6 || d3 > 1e-6;
			return !(neg && pos);
		}

		List<Vec3> outline(double zoom) {
			Vec3 a = centroid.add(corners[0].subtract(centroid).scale(zoom));
			Vec3 b = centroid.add(corners[1].subtract(centroid).scale(zoom));
			Vec3 c = centroid.add(corners[2].subtract(centroid).scale(zoom));
			List<Vec3> pts = new ArrayList<>();
			Vec3[] fs = {a, b, c, a};
			for (int i = 0; i < 3; i++) {
				Vec3 from = fs[i], to = fs[i + 1];
				int n = Math.max(4, Math.min(20, (int) (KitCore.flatDist(from, to) * 2.2)));
				List<Vec3> seg = KitCore.line(KitCore.up(from, 0.12), KitCore.up(to, 0.12), n);
				if (!pts.isEmpty() && !seg.isEmpty()) seg.remove(0);
				pts.addAll(seg);
			}
			return pts;
		}

		void pulse(KitHost h, int stand) {
			Vec3 a = corners[0], b = corners[1], c = corners[2];
			Vec3 center = new Vec3(centroid.x, low, centroid.z);
			double rad = Math.max(KitCore.flatDist(a, b), Math.max(KitCore.flatDist(b, c), KitCore.flatDist(c, a))) + 0.5;
			double height = Math.max(1.0, high - low);
			KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(0.35, 0.35);
			List<LivingEntity> struck = new ArrayList<>();
			for (LivingEntity e : KitCore.within(h, center, rad, height)) {
				Vec3 at = e.position();
				if (insideTriangle(at, a, b, c) && KitCore.land(h, e, centroid, blow)) struck.add(e);
			}
			hex(struck, "minecraft:slowness", 50, 0);
			hex(struck, "minecraft:poison", 36, 0);
			Vec3 corner = corners[stand % 3];
			Vec3 ground = KitCore.up(corner, 0.1);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", ACID), KitCore.up(corner, 1.2), true);
			KitCore.stage(h, new KitCore.Column(ground, 4.0 * k, 0.6 * k, 3, 6,
				KitCore.Look.of("minecraft:witch").spread(0.15, 0.35, 0.15)));
			KitCore.stage(h, new KitCore.Shockwave(ground, 2.4 * k, 9, KitCore.Look.dust(VIOLET, 1.6f)));
			KitCore.draw(h, KitCore.Look.dust(ACID, 1.8f), outline(1.0), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.5, 0.2, 0.5).count(16),
				KitCore.up(corner, 1.0), true);
			voices.play(KitCore.up(corner, 1.1), CIRCLE_PULSE);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!raised && tick >= 2 && !stands.isEmpty()) {
				raised = true;
				KitCore.Pose pose = KitCore.Pose.block(1.0f, 1.1f, 1.0f);
				for (KitCore.Prop p : stands) p.poseDirect(h.level(), pose, 12);
			}
			if (mode == 0) {
				double zoom = 1.0 - left / (double) Math.max(1, total);
				List<Vec3> pts = new ArrayList<>(outline(1.0));
				if (zoom > 0.02) pts.addAll(outline(zoom));
				danger(h, pts, left);
				if (left % 3 == 0) {
					for (Vec3 c : corners) {
						KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.25, 0.15, 0.25).speed(0.03).count(2),
							KitCore.up(c, 1.3 * k), false);
					}
				}
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "block.respawn_anchor.set_spawn", KitCore.up(centroid, 0.8), 1.8f, 0.9f);
				}
				if (left <= 1) {
					mode = 1;
					leftPulses = Math.max(1, pulses);
					pulseIn = 0;
					nextStand = 0;
				} else left--;
			} else if (mode == 1) {
				KitCore.draw(h, KitCore.Look.dust(ACID, 1.8f), outline(1.0), true);
				if (pulseIn > 0) pulseIn--;
				else {
					pulse(h, nextStand);
					if (leftPulses <= 1) { mode = 2; sinkLeft = 16; }
					else {
						leftPulses--;
						pulseIn = pulseEvery;
						nextStand++;
					}
				}
			} else if (mode == 2) {
				if (sinkLeft == 16) {
					KitCore.Pose sink = KitCore.Pose.block(0.02f, 0.02f, 0.02f);
					for (KitCore.Prop p : stands) p.poseDirect(h.level(), sink, 12);
				}
				if (sinkLeft % 3 == 0) {
					for (Vec3 c : corners) {
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.2, 0.2).speed(0.02).count(2),
							KitCore.up(c, 0.5), false);
					}
				}
				if (sinkLeft <= 1) {
					for (KitCore.Prop p : stands) p.remove(h);
					stands.clear();
					mode = 3;
				} else sinkLeft--;
			}
			voices.tick(h.level());
			return mode == 3;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (KitCore.Prop p : stands) p.remove(h);
			stands.clear();
		}
	}

	static final class Vanish implements KitAttack {
		final WitchKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 mark, dest, marker, flaskFrom;
		KitCore.Prop flask;
		double k, radius, damage, range, distance;
		int poof, delay, markLeft, markTotal, left, mode, tick;
		boolean warned;

		private Vanish(WitchKit kit) { this.kit = kit; }

		static Vanish start(WitchKit kit, KitHost h, Rng rng, LivingEntity focus, double k) {
			Values v = h.values();
			Vanish a = new Vanish(kit);
			a.k = k;
			Vec3 from = h.entity().position();
			a.range = v.ranged("vanish.range", 30.0, 6.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range * 1.5);
			if (target == null) return null;
			a.mark = landing(h, target);
			a.distance = v.ranged("vanish.distance", 8.0, 2.0, 30.0);
			a.poof = Math.max(2, (int) Math.round(v.ranged("vanish.seconds", 0.45, 0.1, 10.0) * 20.0));
			a.radius = v.ranged("vanish.flask_radius", 3.0, 1.0, 8.0);
			a.damage = v.ranged("vanish.flask_damage", 8.0, 0.0, 1000.0);
			a.delay = Math.max(LOCK + 4, (int) Math.round(v.ranged("vanish.delay_seconds", 1.0, 0.1, 10.0) * 20.0));
			double[] dir = KitCore.flatDir(a.mark, from);
			double swing = rng.range(0.9, 1.25) * (rng.unit() < 0.5 ? 1.0 : -1.0);
			double[] side = KitCore.turn(dir, swing);
			Vec3 spot = KitCore.ahead(a.mark, side, a.distance * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 2.0), 3.0, 10.0);
			a.dest = g != null ? g : spot;
			a.markTotal = a.poof + a.delay;
			a.marker = a.mark;
			a.markLeft = a.markTotal;
			a.left = a.poof;
			a.voices.play(h.entity().getEyePosition(), VANISH);
			return a;
		}

		void stepOut(KitHost h) {
			voices.play(h.entity().getEyePosition(), APPEAR);
			h.entity().teleportTo(dest.x, dest.y, dest.z);
			Vec3 eyes = h.entity().getEyePosition();
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7, 0.9, 0.7).speed(0.05).count(30), eyes, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.5, 0.6, 0.5).count(16), eyes, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7, 0.9, 0.7).speed(0.05).count(30),
				KitCore.up(marker, 0.3), true);
			double[] dir = KitCore.flatDir(eyes, mark);
			flaskFrom = KitCore.ahead(KitCore.up(eyes, -0.2 * k), dir, 0.6 * k);
			flask = flaskProp(h, flaskFrom, (float) (1.05 * k));
			mode = 1; left = delay;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (mode == 0) {
				danger(h, markPoints(mark, radius * k, markLeft, markTotal), markLeft);
				if (!warned && markLeft <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "item.bottle.fill", KitCore.up(mark, 0.8), 1.2f, 1.8f);
				}
				markLeft--;
				if (left <= 1) stepOut(h);
				else left--;
			} else {
				if (left == LOCK && !warned) {
					warned = true;
					KitCore.sound(h.level(), "item.bottle.fill", KitCore.up(mark, 0.8), 1.2f, 1.8f);
				}
				double progress = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, delay);
				Vec3 at = flaskFrom.add(KitCore.up(mark, 0.25).subtract(flaskFrom).scale(progress));
				at = new Vec3(at.x, at.y + Math.sin(progress * Math.PI) * 2.4 * k, at.z);
				if (flask != null) flask.glide(h, at);
				if (left % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(0.12, 0.12, 0.12).count(1), at, true);
				}
				danger(h, markPoints(mark, radius * k, left, markTotal), left);
				if (left <= 1) {
					if (flask != null) { flask.remove(h); flask = null; }
					double rad = radius * k;
					KitCore.Blow blow = new KitCore.Blow((float) damage, true).push(0.4, 0.3);
					List<LivingEntity> struck = KitCore.disc(h, mark, rad, 3.0 * k, blow, 0.4f);
					hex(struck, "minecraft:slowness", 50, 0);
					KitCore.blast(h, KitCore.up(mark, 0.4), SPLASH_BLAST);
					KitCore.puff(h, KitCore.Look.of("minecraft:witch").spread(rad * 0.5, 0.35, rad * 0.5).speed(0.06).count(22),
						KitCore.up(mark, 0.5), true);
					voices.play(KitCore.up(mark, 0.6), IMPACT);
					mode = 2;
				} else left--;
			}
			voices.tick(h.level());
			return mode == 2;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (flask != null) { flask.remove(h); flask = null; }
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.witchPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.witchRite();
	}
}
