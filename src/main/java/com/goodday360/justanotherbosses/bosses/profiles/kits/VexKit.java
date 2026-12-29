package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** The Unbidden Vex (rust/src/bosses/vex): solid swing windows and its five moves. */
public final class VexKit implements Kit {
	static final int BLUE = 0x8FB4FF;
	static final int AMBER = 0xFFE27A;
	static final int GHOST = 0x4C6BAA;
	static final int SOLID = 0xFFD75A;
	static final int LOCK = 7;
	static final KitCore.Palette PALETTE = new KitCore.Palette(KitCore.Look.dust(BLUE, 1.5f),
		KitCore.Look.dust(AMBER, 1.8f), LOCK);

	static final KitCore.Note[] ARRIVAL = KitCore.score(
		KitCore.hit(0, "entity.vex.ambient", 0.65f, 4.0f),
		KitCore.hit(0, "entity.vex.charge", 0.7f, 3.0f),
		KitCore.roll(5, "entity.vex.ambient", 0.85f, 2.5f, 3, 5, 0.07f),
		KitCore.hit(24, "entity.vex.attack", 0.8f, 3.5f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.vex.death", 0.6f, 4.5f),
		KitCore.hit(0, "entity.vex.hurt", 0.7f, 4.0f),
		KitCore.roll(4, "entity.vex.ambient", 0.9f, 2.5f, 3, 5, -0.08f),
		KitCore.hit(22, "block.glass.break", 0.75f, 3.0f));

	static final KitCore.Note[] SLASH_IN = KitCore.score(
		KitCore.hit(0, "entity.vex.ambient", 1.25f, 3.0f),
		KitCore.hit(0, "entity.enderman.teleport", 0.85f, 2.5f));
	static final KitCore.Note[] SLASH_CUT = KitCore.score(
		KitCore.hit(0, "entity.vex.attack", 0.65f, 4.0f),
		KitCore.hit(0, "entity.player.attack.sweep", 1.1f, 3.5f),
		KitCore.hit(1, "entity.vex.charge", 0.9f, 2.5f));

	static final KitCore.Note[] ECHO_IN = KitCore.score(
		KitCore.hit(0, "entity.vex.charge", 0.7f, 3.2f),
		KitCore.hit(2, "entity.enderman.teleport", 0.8f, 3.5f),
		KitCore.roll(4, "entity.vex.ambient", 0.9f, 2.6f, 3, 5, 0.06f));
	static final KitCore.Note[] ECHO_SWEEP = KitCore.score(
		KitCore.hit(0, "entity.vex.attack", 0.65f, 3.8f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.8f, 3.6f),
		KitCore.hit(1, "entity.vex.hurt", 0.6f, 3.0f));
	static final KitCore.Note[] ECHO_SHATTER = KitCore.score(
		KitCore.hit(0, "entity.vex.hurt", 0.75f, 4.2f),
		KitCore.hit(0, "block.glass.break", 0.65f, 3.4f),
		KitCore.hit(2, "entity.vex.ambient", 0.8f, 3.8f));

	static final KitCore.Note[] GRUDGE_OPEN = KitCore.score(
		KitCore.hit(0, "entity.vex.ambient", 0.7f, 4.0f),
		KitCore.hit(0, "entity.vex.charge", 0.8f, 3.0f),
		KitCore.hit(2, "block.soul_sand.break", 0.7f, 2.5f));
	static final KitCore.Note[] GRUDGE_WRENCH = KitCore.score(
		KitCore.hit(0, "entity.vex.charge", 0.6f, 4.0f),
		KitCore.hit(1, "entity.vex.ambient", 1.2f, 3.0f));
	static final KitCore.Note[] GRUDGE_RELEASED = KitCore.score(
		KitCore.hit(0, "block.glass.break", 0.8f, 3.5f),
		KitCore.hit(0, "entity.vex.hurt", 0.9f, 3.0f),
		KitCore.hit(2, "block.beacon.deactivate", 0.8f, 2.5f));
	static final KitCore.Note[] GRUDGE_PULSE = KitCore.score(
		KitCore.hit(0, "entity.vex.attack", 1.1f, 3.5f),
		KitCore.hit(0, "block.soul_sand.break", 0.8f, 2.5f));
	static final KitCore.Note[] GRUDGE_COLLECT = KitCore.score(
		KitCore.hit(0, "entity.vex.attack", 0.6f, 4.5f),
		KitCore.hit(0, "entity.generic.explode", 0.55f, 4.0f),
		KitCore.hit(2, "block.soul_sand.break", 0.5f, 3.5f));

	static final KitCore.Note[] WAIL_WIND = KitCore.score(
		KitCore.hit(0, "entity.vex.charge", 0.55f, 4.5f),
		KitCore.hit(0, "entity.vex.ambient", 0.6f, 3.0f),
		KitCore.roll(5, "entity.vex.ambient", 0.85f, 2.8f, 3, 5, 0.06f));
	static final KitCore.Note[] WAIL_BAND = KitCore.score(
		KitCore.hit(0, "entity.vex.attack", 0.6f, 4.5f),
		KitCore.hit(0, "entity.vex.charge", 0.8f, 3.0f),
		KitCore.hit(1, "block.soul_sand.break", 0.8f, 2.5f));
	static final KitCore.Note[] WAIL_BROKEN = KitCore.score(
		KitCore.hit(0, "entity.vex.hurt", 0.9f, 3.5f),
		KitCore.hit(0, "block.beacon.deactivate", 0.8f, 3.0f),
		KitCore.hit(3, "entity.vex.ambient", 1.1f, 2.5f));

	static final KitCore.Note[] BLADE_CAST = KitCore.score(
		KitCore.hit(0, "entity.vex.charge", 0.7f, 3.5f),
		KitCore.hit(0, "entity.vex.ambient", 0.9f, 2.5f));
	static final KitCore.Note[] BLADE_THROW = KitCore.score(
		KitCore.hit(0, "item.trident.throw", 0.8f, 3.0f),
		KitCore.hit(0, "entity.vex.attack", 0.85f, 3.0f));
	static final KitCore.Note[] BLADE_HIT = KitCore.score(
		KitCore.hit(0, "entity.vex.attack", 0.7f, 3.5f),
		KitCore.hit(0, "item.trident.hit_ground", 0.8f, 2.5f),
		KitCore.hit(1, "entity.player.attack.sweep", 0.95f, 2.5f));

	/** Shared per-fight tangibility flag. */
	static final class Solid {
		boolean on;
	}

	final Solid tangible = new Solid();
	private LivingEntity lastTarget;
	private int lastMove = -1;
	private int auraIn;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public void dress(KitHost h) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.set(DataComponents.CUSTOM_NAME, Component.literal("The Grudge"));
		sword.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		h.entity().setItemSlot(EquipmentSlot.MAINHAND, sword);
	}

	@Override
	public void enter(KitHost h, int phase) {
		Vec3 feet = h.entity().position();
		double k = KitCore.scaleFor(h, "vex", "phase_1", 3.0) / 3.0;
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.2 * k), ARRIVAL));
		KitCore.stage(h, new KitCore.Shockwave(at, 4.6 * k, 14, KitCore.Look.dust(BLUE, 1.7f))
			.trail(KitCore.Look.of("minecraft:large_smoke")));
		KitCore.stage(h, new KitCore.Column(at, 3.2 * k, 0.5 * k, 12, 18,
			KitCore.Look.of("minecraft:enchanted_hit").spread(0.15, 0.35, 0.15)));
		KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6 * k, 0.5 * k, 0.6 * k).count(20),
			KitCore.up(feet, 0.8 * k), true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		auraIn--;
		if (auraIn <= 0) {
			auraIn = 5;
			Vec3 feet = h.entity().position();
			double k = KitCore.scaleFor(h, "vex", "phase_1", 3.0) / 3.0;
			boolean ghost = !tangible.on;
			KitCore.Look look = ghost ? KitCore.Look.dust(BLUE, 1.1f) : KitCore.Look.dust(SOLID, 1.2f);
			KitCore.puff(h, look.spread(0.4 * k, 0.5 * k, 0.4 * k).speed(0.02).count(1),
				KitCore.up(feet, 1.1 * k), false);
			if (ghost && h.rng().unit() < 0.4) {
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.25 * k, 0.3 * k, 0.25 * k).count(1),
					KitCore.up(feet, 0.8 * k), false);
			}
		}
	}

	@Override
	public boolean shields(KitHost h) {
		return !tangible.on;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.45;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean lowFlag, float frac) {
		LivingEntity target = KitCore.pickTarget(h, 32.0, lastTarget);
		if (target == null) return null;
		lastTarget = target;
		tangible.on = false;
		boolean low = phase > 0;
		int[][] options = phase == 0
			? new int[][] {{0, 0}, {3, 0}, {4, 0}}
			: new int[][] {{0, 0}, {1, 0}, {2, 0}, {3, 0}, {4, 0}};
		double[] weights;
		if (phase == 0) {
			weights = new double[] {1.2, 0.8, 1.0};
		} else {
			weights = new double[] {1.2, 1.0, 0.9, low ? 1.15 : 0.7, 1.0};
		}
		if (lastMove >= 0) {
			for (int i = 0; i < options.length; i++) if (options[i][0] == lastMove) weights[i] *= 0.25;
		}
		double totalW = 0;
		for (double w : weights) totalW += w;
		double roll = h.rng().unit() * totalW;
		int move = options[options.length - 1][0];
		for (int i = 0; i < options.length; i++) {
			roll -= weights[i];
			if (roll < 0) {
				move = options[i][0];
				break;
			}
		}
		double k = KitCore.scaleFor(h, "vex", "phase_1", 3.0) / 3.0;
		KitAttack attack = switch (move) {
			case 0 -> PhaseSlash.start(h, h.rng(), target, low, k, tangible);
			case 1 -> SpectralEchoes.start(h, h.rng(), target, low, k, tangible);
			case 2 -> LatchedGrudge.start(h, h.rng(), target, low, k, tangible);
			case 3 -> Wail.start(h, h.rng(), target, low, k, tangible);
			default -> GrudgeBlades.start(h, h.rng(), target, low, k, tangible);
		};
		if (attack != null) lastMove = move;
		return attack;
	}

	@Override
	public void death(KitHost h, boolean last) {
		tangible.on = false;
		Vec3 feet = h.entity().position();
		double k = KitCore.scaleFor(h, "vex", "phase_1", 3.0) / 3.0;
		Vec3 at = KitCore.up(feet, 0.1);
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(feet, 1.0 * k), DEATH));
		KitCore.stage(h, new KitCore.Column(at, 4.0 * k, 0.6 * k, 16, 28,
			KitCore.Look.of("minecraft:large_smoke").spread(0.2, 0.4, 0.2)));
		KitCore.stage(h, new KitCore.Shockwave(at, 5.5 * k, 18, KitCore.Look.dust(BLUE, 1.8f))
			.trail(KitCore.Look.of("minecraft:enchanted_hit")));
		KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.7 * k, 0.7 * k, 0.7 * k).count(24),
			KitCore.up(feet, 1.0 * k), true);
	}

	@Override
	public void clean(KitHost h) {
		tangible.on = false;
	}

	// ---- Shared ----

	static void solid(KitHost h, double k, int tick) {
		Vec3 feet = h.entity().position();
		List<Vec3> ring = KitCore.ring(KitCore.up(feet, 0.15), 1.15 * k, 14, tick * 0.2);
		KitCore.draw(h, KitCore.Look.dust(SOLID, 1.7f), ring, true);
		KitCore.puff(h, KitCore.Look.tinted("minecraft:enchanted_hit", SOLID).spread(0.5 * k, 0.7 * k, 0.5 * k)
			.count(2), KitCore.up(feet, 1.2 * k), true);
	}

	static boolean struck(KitHost h, float startHealth) {
		return h.entity().getHealth() < startHealth - 0.001f;
	}

	static void settleFog(KitHost h, double k, int left) {
		if (left % 3 == 0) {
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.3 * k, 0.2 * k, 0.3 * k).count(1),
				h.entity().getEyePosition(), false);
		}
	}

	// ---- Phase Slash ----
	static final class PhaseSlash implements KitAttack {
		record Settings(double range, double radius, float damage, float edge, int cuts, int prep, int window,
			double offset) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Solid tangible;
		int cutsLeft;
		int tick;
		int phase; // 0 prep, 1 window, 2 settle, 3 done
		int left;
		double angle;
		int total;
		Vec3 spot;
		boolean warned;
		int settleLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static PhaseSlash start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Solid tangible) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			String key = enraged ? "phase_slash.cuts_enraged" : "phase_slash.cuts";
			PhaseSlash a = new PhaseSlash();
			a.s = new Settings(v.ranged("phase_slash.range", 32.0, 6.0, 48.0),
				v.ranged("phase_slash.radius", 2.9, 1.0, 8.0),
				(float) v.ranged("phase_slash.damage", 12.0, 0.0, 1000.0),
				(float) v.ranged("phase_slash.edge_share", 0.7, 0.0, 1.0),
				(int) v.ranged(key, enraged ? 3.0 : 2.0, 1.0, 6.0),
				(int) v.ranged("phase_slash.prep_ticks", 6.0, 2.0, 40.0),
				(int) v.ranged("phase_slash.window_ticks", 14.0, LOCK + 2.0, 60.0),
				v.ranged("phase_slash.offset", 1.5, 0.5, 5.0));
			if (KitCore.aimAt(h, focus, a.s.range * 1.5) == null) return null;
			a.k = k;
			a.focus = focus;
			a.tangible = tangible;
			a.cutsLeft = a.s.cuts;
			a.left = Math.max(2, KitCore.windup(rng, a.s.prep, 4, 0.25));
			a.angle = rng.range(0.0, KitCore.TAU);
			a.phase = 0;
			return a;
		}

		Vec3 findSpot(KitHost h, double angle) {
			Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
			if (target == null) return null;
			Vec3 center = KitCore.landing(h, target);
			double[] d = {Math.cos(angle), Math.sin(angle)};
			Vec3 raw = KitCore.ahead(center, d, s.offset * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.5), 2.5, 6.0);
			return g != null ? g : raw;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			switch (phase) {
				case 0 -> {
					Vec3 sp = findSpot(h, angle);
					if (sp != null) {
						List<Vec3> ring = KitCore.ring(KitCore.up(sp, 0.12), 0.6 * k, 12, tick * 0.1);
						KitCore.draw(h, KitCore.Look.dust(GHOST, 1.4f), ring, true);
					}
					if (left <= 1) {
						Vec3 sp2 = findSpot(h, angle);
						if (sp2 == null) {
							tangible.on = false;
							phase = 3;
							break;
						}
						Vec3 from = h.entity().position();
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4 * k, 0.5 * k, 0.4 * k)
							.speed(0.05).count(12), KitCore.up(from, 0.9 * k), true);
						h.entity().teleportTo(sp2.x, sp2.y + 0.35 * k, sp2.z);
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4 * k, 0.5 * k, 0.4 * k)
							.speed(0.05).count(12), KitCore.up(sp2, 0.9 * k), true);
						tangible.on = true;
						voices.play(h.entity().getEyePosition(), SLASH_IN);
						spot = sp2;
						left = s.window;
						total = s.window;
						warned = false;
						phase = 1;
					} else {
						left--;
					}
				}
				case 1 -> {
					solid(h, k, tick);
					double radius = s.radius * k;
					PALETTE.draw(h, KitCore.markPoints(spot, radius, left, total), left);
					if (!warned && left <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "entity.vex.charge", KitCore.up(spot, 0.9 * k), 1.7f, 1.5f);
					}
					if (left <= 1) {
						KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.5, 0.4);
						KitCore.hitDisc(h, spot, radius, 2.8 * k, spot, blow, s.edge);
						KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", SOLID), KitCore.up(spot, 0.9 * k), true);
						KitCore.puff(h, KitCore.Look.dust(SOLID, 1.7f).spread(radius * 0.45, 0.4, radius * 0.45)
							.count(14), KitCore.up(spot, 0.5), true);
						KitCore.stage(h, new KitCore.Shockwave(KitCore.up(spot, 0.08), radius + 1.4, 8,
							KitCore.Look.dust(BLUE, 1.7f)).trail(KitCore.Look.of("minecraft:large_smoke")));
						voices.play(KitCore.up(spot, 0.7 * k), SLASH_CUT);
						tangible.on = false;
						cutsLeft--;
						if (cutsLeft > 0) {
							left = KitCore.windup(rng, 4 + s.prep / 2, 4, 0.25);
							angle = rng.range(0.0, KitCore.TAU);
							phase = 0;
						} else {
							settleLeft = 10;
							phase = 2;
						}
					} else {
						left--;
					}
				}
				case 2 -> {
					settleFog(h, k, settleLeft);
					if (settleLeft <= 1) phase = 3;
					else settleLeft--;
				}
				default -> {
				}
			}
			voices.tick(h.level());
			return phase == 3;
		}

		@Override
		public void cleanUp(KitHost h) {
			tangible.on = false;
		}
	}

	// ---- Spectral Echoes ----
	static final class SpectralEchoes implements KitAttack {
		record Settings(double range, double arm, double half, float damage, int arms, int prep, int window) {
		}

		Settings s;
		double k;
		Solid tangible;
		Vec3 center;
		double[] base;
		float startHealth;
		int tick;
		int left;
		boolean warned, opened;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static SpectralEchoes start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Solid tangible) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			String key = enraged ? "spectral_echoes.arms_enraged" : "spectral_echoes.arms";
			SpectralEchoes a = new SpectralEchoes();
			a.s = new Settings(v.ranged("spectral_echoes.range", 32.0, 6.0, 48.0),
				v.ranged("spectral_echoes.arm", 5.5, 2.0, 12.0),
				v.ranged("spectral_echoes.half_width", 1.15, 0.3, 4.0),
				(float) v.ranged("spectral_echoes.damage", 10.0, 0.0, 1000.0),
				(int) v.ranged(key, enraged ? 3.0 : 2.0, 1.0, 4.0),
				(int) v.ranged("spectral_echoes.prep_ticks", 10.0, 2.0, 40.0),
				(int) v.ranged("spectral_echoes.window_ticks", 14.0, LOCK + 2.0, 60.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			a.k = k;
			a.tangible = tangible;
			a.center = KitCore.landing(h, target0);
			a.base = KitCore.flatDir(h.entity().position(), a.center);
			a.startHealth = h.entity().getHealth();
			a.left = a.s.prep + a.s.window;
			return a;
		}

		double[] axis(int arm) {
			double angle = arm == 0 ? 0.0 : arm == 1 ? Math.PI / 2 : Math.PI / 4;
			return KitCore.turn(base, angle);
		}

		Object[] armGeometry(int arm) {
			double[] d = axis(arm);
			double len = s.arm * 2.0 * k;
			Vec3 start = KitCore.ahead(center, d, -s.arm * k);
			return new Object[] {KitCore.up(start, 0.12), d, len};
		}

		void drawArms(KitHost h, int left, double half) {
			for (int arm = 0; arm < s.arms; arm++) {
				Object[] geo = armGeometry(arm);
				PALETTE.draw(h, KitCore.strip((Vec3) geo[0], (double[]) geo[1], (Double) geo[2], half, 12, 3), left);
			}
		}

		void sweep(KitHost h) {
			double half = s.half * k;
			KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.5, 0.4);
			for (int arm = 0; arm < s.arms; arm++) {
				Object[] geo = armGeometry(arm);
				Vec3 st = (Vec3) geo[0];
				double[] dir = (double[]) geo[1];
				double len = (Double) geo[2];
				KitCore.lane(h, st, dir, len, half, 3.0 * k, blow);
				Vec3 mid = KitCore.ahead(st, dir, len * 0.5);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", SOLID), KitCore.up(mid, 0.8 * k), true);
				KitCore.puff(h, KitCore.Look.dust(BLUE, 1.5f).spread(half, 0.3, half).count(8),
					KitCore.up(mid, 0.4), true);
			}
			voices.play(KitCore.up(center, 0.8 * k), ECHO_SWEEP);
			tangible.on = false;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (settleLeft >= 0) {
				settleFog(h, k, settleLeft);
				if (settleLeft <= 1) done = true;
				else settleLeft--;
				voices.tick(h.level());
				return done;
			}
			double half = s.half * k;
			drawArms(h, left, half);
			if (left <= s.window) {
				if (!opened) {
					opened = true;
					tangible.on = true;
					voices.play(h.entity().getEyePosition(), ECHO_IN);
				}
				solid(h, k, tick);
				if (!warned && left <= LOCK) {
					warned = true;
					KitCore.sound(h.level(), "entity.vex.charge", KitCore.up(center, 0.8 * k), 1.7f, 1.5f);
				}
				if (struck(h, startHealth)) {
					tangible.on = false;
					voices.play(KitCore.up(center, 0.9 * k), ECHO_SHATTER);
					KitCore.puff(h, KitCore.Look.dust(SOLID, 1.7f)
						.spread(s.arm * 0.5 * k, 0.6, s.arm * 0.5 * k).count(18),
						KitCore.up(center, 0.6 * k), true);
					settleLeft = 8;
				} else if (left <= 1) {
					sweep(h);
					settleLeft = 8;
				} else {
					left--;
				}
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			tangible.on = false;
		}
	}

	// ---- Latched Grudge ----
	static final class LatchedGrudge implements KitAttack {
		record Settings(double range, int latch, int pulseEvery, double pulseRadius, float pulseDamage, int slow,
			double finalRadius, float finalDamage, int windows, int windowTicks, int windowEvery, int firstWindow) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Solid tangible;
		int tick;
		int left, pulseIn, nextWindow, windowsLeft, windowLeft;
		float windowStart;
		int settleLeft = -1;
		boolean done;
		final KitCore.Voices voices = new KitCore.Voices();

		static LatchedGrudge start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Solid tangible) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			String key = enraged ? "latched_grudge.windows_enraged" : "latched_grudge.windows";
			LatchedGrudge a = new LatchedGrudge();
			a.s = new Settings(v.ranged("latched_grudge.range", 32.0, 6.0, 48.0),
				Math.max(20, (int) Math.round(v.ranged("latched_grudge.latch_seconds", 4.0, 0.05, 30.0) * 20.0)),
				Math.max(6, (int) Math.round(v.ranged("latched_grudge.pulse_seconds", 0.8, 0.05, 30.0) * 20.0)),
				v.ranged("latched_grudge.pulse_radius", 2.2, 0.6, 6.0),
				(float) v.ranged("latched_grudge.pulse_damage", 3.0, 0.0, 1000.0),
				(int) Math.round(v.ranged("latched_grudge.slow_seconds", 2.0, 0.05, 30.0) * 20.0),
				v.ranged("latched_grudge.final_radius", 3.4, 1.0, 8.0),
				(float) v.ranged("latched_grudge.final_damage", 11.0, 0.0, 1000.0),
				(int) v.ranged(key, enraged ? 3.0 : 2.0, 0.0, 6.0),
				(int) v.ranged("latched_grudge.window_ticks", 14.0, LOCK + 2.0, 60.0),
				(int) v.ranged("latched_grudge.window_every_ticks", 22.0, 10.0, 80.0),
				(int) v.ranged("latched_grudge.first_window_ticks", 18.0, 4.0, 80.0));
			Vec3 target = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target == null) return null;
			Vec3 land = KitCore.landing(h, target);
			Vec3 from = h.entity().position();
			double[] dir = KitCore.flatDir(land, from);
			double ang = rng.range(1.0, 1.4) * (rng.unit() < 0.5 ? 1.0 : -1.0);
			double[] side = KitCore.turn(dir, ang);
			Vec3 raw = KitCore.ahead(land, side, 2.4 * k);
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(raw, 1.0), 2.0, 6.0);
			Vec3 spot = g != null ? g : raw;
			h.entity().teleportTo(spot.x, spot.y + 0.35 * k, spot.z);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.4 * k, 0.5 * k, 0.4 * k)
				.speed(0.05).count(14), KitCore.up(spot, 0.8 * k), true);
			a.k = k;
			a.focus = focus;
			a.tangible = tangible;
			a.voices.play(h.entity().getEyePosition(), GRUDGE_OPEN);
			int need = a.s.firstWindow + (Math.max(1, a.s.windows) - 1) * a.s.windowEvery + a.s.windowTicks + 6;
			int base = a.s.latch + (int) (rng.unit() * 8.0);
			int total = Math.max(base, need);
			a.left = total;
			a.pulseIn = a.s.pulseEvery;
			a.nextWindow = a.s.firstWindow;
			a.windowsLeft = a.s.windows;
			a.windowLeft = 0;
			a.windowStart = 0;
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (settleLeft >= 0) {
				settleFog(h, k, settleLeft);
				if (settleLeft <= 1) done = true;
				else settleLeft--;
				voices.tick(h.level());
				return done;
			}
			Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
			if (target == null) {
				tangible.on = false;
				settleLeft = 6;
				voices.tick(h.level());
				return false;
			}
			Vec3 ground = KitCore.landing(h, target);
			boolean inWindow = windowLeft > 0;
			if (inWindow) {
				solid(h, k, tick);
				if (struck(h, windowStart)) {
					tangible.on = false;
					KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.6 * k, 0.6 * k, 0.6 * k)
						.speed(0.06).count(18), KitCore.up(ground, 1.0), true);
					KitCore.puff(h, KitCore.Look.dust(SOLID, 1.8f).spread(0.7, 0.5, 0.7).count(14),
						KitCore.up(ground, 0.9), true);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(ground, 0.08), 3.0 * k, 8,
						KitCore.Look.dust(AMBER, 1.7f)));
					voices.play(KitCore.up(ground, 0.8), GRUDGE_RELEASED);
					tangible.on = false;
					settleLeft = 10;
					voices.tick(h.level());
					return false;
				}
				windowLeft--;
				if (windowLeft == 0) tangible.on = false;
			} else if (windowsLeft > 0 && nextWindow <= 0) {
				windowLeft = s.windowTicks;
				windowsLeft--;
				nextWindow = s.windowEvery;
				windowStart = h.entity().getHealth();
				tangible.on = true;
				voices.play(h.entity().getEyePosition(), GRUDGE_WRENCH);
			}
			if (!inWindow && windowLeft == 0) nextWindow--;
			double pulseRadius = s.pulseRadius * k;
			double finalRadius = s.finalRadius * k;
			List<Vec3> outer = KitCore.ring(KitCore.up(ground, 0.1), finalRadius, 26, 0.0);
			KitCore.draw(h, KitCore.Look.dust(GHOST, 1.4f), outer, true);
			PALETTE.draw(h, KitCore.markPoints(ground, pulseRadius, Math.max(1, pulseIn), Math.max(1, s.pulseEvery)),
				Math.max(1, pulseIn));
			pulseIn--;
			if (left <= 1) {
				tangible.on = false;
				KitCore.Blow blow = new KitCore.Blow(s.finalDamage, true).push(0.4, 0.35);
				KitCore.hitDisc(h, ground, finalRadius, 3.2 * k, ground, blow, 0.4f);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", AMBER), KitCore.up(ground, 0.9), true);
				KitCore.blast(h, KitCore.up(ground, 0.4), new KitCore.Blast(2.8f, "minecraft:explosion",
					"minecraft:entity.vex.attack", new Object[] {"minecraft:soul", 3},
					new Object[] {"minecraft:large_smoke", 2}, new Object[] {"minecraft:crit", 1}));
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(ground, 0.08), finalRadius + 1.6, 9,
					KitCore.Look.dust(BLUE, 1.7f)).trail(KitCore.Look.of("minecraft:soul")));
				KitCore.stage(h, new KitCore.Column(KitCore.up(ground, 0.05), 4.5 * k, 0.5 * k, 4, 6,
					KitCore.Look.of("minecraft:soul").spread(0.15, 0.35, 0.15)));
				voices.play(KitCore.up(ground, 0.6), GRUDGE_COLLECT);
				settleLeft = 10;
			} else if (pulseIn <= 0) {
				pulseIn = s.pulseEvery;
				KitCore.Blow blow = new KitCore.Blow(s.pulseDamage, true).push(0.0, 0.15);
				List<LivingEntity> struckHit = KitCore.hitDisc(h, ground, pulseRadius, 3.0 * k, ground, blow, 0.8f);
				for (LivingEntity e : struckHit) KitCore.applyEffect(e, "minecraft:slowness", s.slow, 0);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:enchanted_hit", BLUE)
					.spread(pulseRadius * 0.5, 0.3, pulseRadius * 0.5).count(10),
					KitCore.up(ground, 0.6), true);
				voices.play(KitCore.up(ground, 0.6), GRUDGE_PULSE);
				left--;
			} else {
				left--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			tangible.on = false;
		}
	}

	// ---- Wail ----
	static final class Wail implements KitAttack {
		record Settings(double range, double inner, double spacing, double half, int bands, float damage, int windup,
			int stagger) {
		}

		Settings s;
		double k;
		Solid tangible;
		Vec3 center;
		int tick;
		int left;
		float startHealth;
		int phase; // 0 wind 1 burst 2 settle 3 done
		int burstLeft, fired, nextIn;
		int settleLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static Wail start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Solid tangible) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			String key = enraged ? "wail.bands_enraged" : "wail.bands";
			Wail a = new Wail();
			a.s = new Settings(v.ranged("wail.range", 32.0, 6.0, 48.0),
				v.ranged("wail.inner", 2.2, 1.0, 8.0),
				v.ranged("wail.spacing", 2.6, 1.5, 6.0),
				v.ranged("wail.band_half", 0.8, 0.2, 2.0),
				(int) v.ranged(key, enraged ? 4.0 : 3.0, 1.0, 8.0),
				(float) v.ranged("wail.damage", 9.0, 0.0, 1000.0),
				(int) v.ranged("wail.windup_ticks", 17.0, LOCK + 4.0, 80.0),
				(int) v.ranged("wail.stagger_ticks", 8.0, 4.0, 40.0));
			a.k = k;
			a.tangible = tangible;
			a.center = KitCore.aimGround(h, h.entity().position());
			a.left = Math.max(LOCK + 4, KitCore.windup(rng, a.s.windup - 4, 6, 0.25));
			a.startHealth = h.entity().getHealth();
			a.voices.play(h.entity().getEyePosition(), WAIL_WIND);
			tangible.on = true;
			return a;
		}

		double[] bandRadii(int i) {
			double c = (s.inner + i * s.spacing) * k;
			double half = s.half * k;
			return new double[] {c - half, c + half};
		}

		List<Vec3> ring(double radius) {
			int n = Math.max(10, Math.min(26, (int) (radius * 5.0)));
			return KitCore.ring(KitCore.up(center, 0.12), radius, n, 0.0);
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			switch (phase) {
				case 0 -> {
					if (struck(h, startHealth)) {
						tangible.on = false;
						KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.5 * k, 0.5 * k, 0.5 * k)
							.speed(0.05).count(14), KitCore.up(center, 0.9 * k), true);
						voices.play(KitCore.up(center, 0.8), WAIL_BROKEN);
						settleLeft = 12;
						phase = 2;
					} else {
						solid(h, k, tick);
						for (int i = 0; i < s.bands; i++) {
							double[] r = bandRadii(i);
							KitCore.draw(h, KitCore.Look.dust(BLUE, 1.4f), ring(r[0]), true);
							KitCore.draw(h, KitCore.Look.dust(BLUE, 1.4f), ring(r[1]), true);
						}
						if (left <= 1) {
							tangible.on = false;
							burstLeft = s.stagger * (s.bands - 1) + 6;
							fired = 0;
							nextIn = 0;
							phase = 1;
						} else {
							left--;
						}
					}
				}
				case 1 -> {
					if (nextIn > 0) nextIn--;
					for (int i = fired; i < s.bands; i++) {
						int remaining = nextIn + (i - fired) * s.stagger;
						double[] r = bandRadii(i);
						PALETTE.draw(h, ring(r[0]), remaining);
						PALETTE.draw(h, ring(r[1]), remaining);
					}
					if (nextIn <= 0 && fired < s.bands) {
						double[] r = bandRadii(fired);
						KitCore.Blow blow = new KitCore.Blow(s.damage, true).push(0.0, 0.35);
						KitCore.band(h, center, r[0], r[1], 3.2 * k, blow);
						for (double rr : r) {
							KitCore.draw(h, KitCore.Look.dust(SOLID, 1.8f), ring(rr), true);
						}
						double mid = (r[0] + r[1]) * 0.5;
						int n = Math.max(10, Math.min(24, (int) (mid * 4.0)));
						List<Vec3> puffs = KitCore.ring(KitCore.up(center, 0.3), mid, n, tick * 0.1);
						KitCore.draw(h, KitCore.Look.of("minecraft:soul").spread(0.2, 0.3, 0.2).count(1), puffs, true);
						voices.play(KitCore.up(center, 0.8), WAIL_BAND);
						fired++;
						nextIn = s.stagger;
					}
					if (fired >= s.bands && burstLeft <= 1) {
						settleLeft = 8;
						phase = 2;
					} else {
						burstLeft--;
					}
				}
				case 2 -> {
					settleFog(h, k, settleLeft);
					if (settleLeft <= 1) phase = 3;
					else settleLeft--;
				}
				default -> {
				}
			}
			voices.tick(h.level());
			return phase == 3;
		}

		@Override
		public void cleanUp(KitHost h) {
			tangible.on = false;
		}
	}

	// ---- Grudge Blades ----
	static final class GrudgeBlades implements KitAttack {
		record Settings(double range, int blades, double radius, float damage, float edge, int cast, int gap,
			int flight) {
		}

		record Flight(KitCore.Prop prop, Vec3 from, Vec3 at, int left, int total, int markTotal) {
		}

		Settings s;
		double k;
		LivingEntity focus;
		Solid tangible;
		int remaining;
		final List<Flight> flights = new ArrayList<>();
		int tick;
		int phase; // 0 cast,1 gap,2 settle,3 done
		int left;
		Vec3 at;
		int markTotal;
		boolean warned;
		int gapLeft, settleLeft;
		final KitCore.Voices voices = new KitCore.Voices();

		static GrudgeBlades start(KitHost h, Rng rng, LivingEntity focus, boolean enraged, double k, Solid tangible) {
			com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values v = h.values();
			String key = enraged ? "grudge_blades.blades_enraged" : "grudge_blades.blades";
			GrudgeBlades a = new GrudgeBlades();
			a.s = new Settings(v.ranged("grudge_blades.range", 32.0, 6.0, 48.0),
				(int) v.ranged(key, enraged ? 4.0 : 3.0, 1.0, 8.0),
				v.ranged("grudge_blades.radius", 2.5, 0.8, 6.0),
				(float) v.ranged("grudge_blades.damage", 10.0, 0.0, 1000.0),
				(float) v.ranged("grudge_blades.edge_share", 0.6, 0.0, 1.0),
				(int) v.ranged("grudge_blades.cast_ticks", 10.0, LOCK + 2.0, 60.0),
				(int) v.ranged("grudge_blades.gap_ticks", 3.0, 1.0, 20.0),
				(int) v.ranged("grudge_blades.flight_ticks", 12.0, LOCK + 2.0, 60.0));
			Vec3 target0 = KitCore.aimAt(h, focus, a.s.range * 1.5);
			if (target0 == null) return null;
			a.at = KitCore.landing(h, target0);
			int cast = Math.max(LOCK + 3, KitCore.windup(rng, a.s.cast - 2, 4, 0.25));
			a.k = k;
			a.focus = focus;
			a.tangible = tangible;
			a.remaining = a.s.blades;
			a.voices.play(h.entity().getEyePosition(), BLADE_CAST);
			tangible.on = true;
			a.left = cast;
			a.markTotal = cast + a.s.flight;
			a.phase = 0;
			return a;
		}

		void launch(KitHost h, Vec3 targetAt, int mt) {
			Vec3 eyes = h.entity().getEyePosition();
			double[] dir = KitCore.flatDir(eyes, targetAt);
			Vec3 hand = KitCore.ahead(KitCore.up(eyes, -0.1 * k), dir, 0.5 * k);
			KitCore.Prop prop = KitCore.spawnItem(h, "minecraft:iron_sword", hand, 0f, 0f,
				KitCore.Pose.sized((float) (1.1 * k)).turned(KitCore.quat(0f, 0f, 1f, (float) (-Math.PI / 4))),
				KitCore.Style.glowing(BLUE).glide(2));
			voices.play(hand, BLADE_THROW);
			flights.add(new Flight(prop, hand, targetAt, s.flight, s.flight, mt));
			tangible.on = false;
			remaining--;
		}

		void nextCast(KitHost h, Rng rng) {
			Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
			if (target == null) {
				phase = 3;
				return;
			}
			at = KitCore.landing(h, target);
			int cast = Math.max(LOCK + 3, KitCore.windup(rng, 5, 4, 0.25));
			voices.play(h.entity().getEyePosition(), BLADE_CAST);
			tangible.on = true;
			left = cast;
			markTotal = cast + s.flight;
			warned = false;
			phase = 0;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			double radius = s.radius * k;
			int i = 0;
			while (i < flights.size()) {
				Flight f = flights.get(i);
				Vec3 fat = f.at();
				if (f.left() > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
					if (target != null) fat = KitCore.landing(h, target);
				}
				double progress = 1.0 - Math.max(0, f.left() - 1) / (double) Math.max(1, f.total());
				Vec3 pos = f.from().add(KitCore.up(fat, 0.35).subtract(f.from()).scale(progress));
				pos = pos.add(0, Math.sin(progress * Math.PI) * 2.0 * k, 0);
				if (f.prop() != null) f.prop().glide(h, pos);
				if (f.left() % 2 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:enchanted_hit").spread(0.1, 0.1, 0.1).count(1), pos, false);
				}
				PALETTE.draw(h, KitCore.markPoints(fat, radius, f.left(), f.markTotal()), f.left());
				if (f.left() == LOCK) {
					KitCore.sound(h.level(), "entity.vex.charge", KitCore.up(fat, 0.8), 1.6f, 1.5f);
				}
				if (f.left() <= 1) {
					if (f.prop() != null) f.prop().remove(h);
					Vec3 from = h.entity().position();
					KitCore.Blow blow = new KitCore.Blow(s.damage, false).push(0.4, 0.4);
					KitCore.hitDisc(h, fat, radius, 3.0 * k, from, blow, s.edge);
					KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", SOLID), KitCore.up(fat, 0.7), true);
					KitCore.puff(h, KitCore.Look.dust(BLUE, 1.5f).spread(radius * 0.45, 0.35, radius * 0.45).count(12),
						KitCore.up(fat, 0.4), true);
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.3, 0.3).count(6),
						KitCore.up(fat, 0.6), true);
					KitCore.stage(h, new KitCore.Shockwave(KitCore.up(fat, 0.08), radius + 1.2, 7,
						KitCore.Look.dust(BLUE, 1.6f)));
					voices.play(KitCore.up(fat, 0.6), BLADE_HIT);
					flights.remove(i);
				} else {
					flights.set(i, new Flight(f.prop(), f.from(), fat, f.left() - 1, f.total(), f.markTotal()));
					i++;
				}
			}
			switch (phase) {
				case 0 -> {
					if (left + s.flight > LOCK) {
						Vec3 target = KitCore.aimAt(h, focus, s.range * 1.5);
						if (target != null) at = KitCore.landing(h, target);
					}
					PALETTE.draw(h, KitCore.markPoints(at, radius, left + s.flight, markTotal), left + s.flight);
					solid(h, k, tick);
					if (!warned && left + s.flight <= LOCK) {
						warned = true;
						KitCore.sound(h.level(), "entity.vex.charge", KitCore.up(at, 0.8), 1.6f, 1.5f);
					}
					if (left <= 1) {
						launch(h, at, markTotal);
						if (remaining > 0) {
							gapLeft = s.gap;
							phase = 1;
						} else {
							settleLeft = 4;
							phase = 2;
						}
					} else {
						left--;
					}
				}
				case 1 -> {
					if (gapLeft <= 1) {
						if (remaining > 0) nextCast(h, rng);
						else {
							settleLeft = 4;
							phase = 2;
						}
					} else {
						gapLeft--;
					}
				}
				case 2 -> {
					if (settleLeft <= 1 && flights.isEmpty()) phase = 3;
					else if (settleLeft > 1) settleLeft--;
				}
				default -> {
				}
			}
			voices.tick(h.level());
			return phase == 3 && flights.isEmpty();
		}

		@Override
		public void cleanUp(KitHost h) {
			tangible.on = false;
			for (Flight f : flights) if (f.prop() != null) f.prop().remove(h);
			flights.clear();
		}
	}

	@Override
	public com.goodday360.justanotherbosses.core.Phases.Prelude prelude(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.vexPrelude();
	}

	@Override
	public KitRite riteShow(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
		return KitRites.vexRite();
	}

}
