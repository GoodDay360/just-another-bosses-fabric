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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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

/** The Hollow Lord / Lord of Echoes: court duel, echoes, cleave, scepter, pull and falling sun. */
public final class ZombieBoss implements BossBrain {
	private static final String NAME = "zombie";
	private static final double REACH = 40.0;
	private static final String PHASE_TAG = "just_another_bosses.hollow_phase";
	private static final int FIRST_COOLDOWN = 60;

	private final Random rng;
	private final BespokeConfig cfg = new BespokeConfig(NAME);
	private final BespokeUtil.Bar bar = new BespokeUtil.Bar("The Hollow Lord", BossEvent.BossBarColor.RED);
	private final Set<UUID> helpers = new HashSet<>();
	private final List<UUID> courtiers = new ArrayList<>();
	private final List<Echo> echoes = new ArrayList<>();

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
	private int mimicsLeft;
	private boolean fallDone;
	private float lastHealth = -1;
	private boolean armorEquipped;
	private final float[] pieceWear = new float[4];
	private Move attack;
	private double origScale = 1;
	private double origArmor;
	private double origToughness;
	private int targetClock;

	public ZombieBoss(LivingEntity entity) {
		this.rng = new Random(entity.getUUID().getMostSignificantBits() ^ entity.getId());
	}

	private double bulk(BossContext cx) {
		return Math.max(0.6, Math.min(4.0, cx.entity().getBbHeight() / 1.95));
	}

	private interface Move {
		boolean tick(BossContext cx, ZombieBoss boss, Random rng);

		default boolean shields() {
			return false;
		}

		default void cleanUp(BossContext cx, ZombieBoss boss) {
		}
	}

	private static final class Echo {
		final boolean cleave;
		final Vec3 origin;
		final Vec3 dir;
		final double reach;
		final double halfAngle;
		final float damage;
		int delay = 10;
		int wind = 12;
		final int totalWind = 12;

		Echo(boolean cleave, Vec3 origin, Vec3 dir, double reach, double halfAngle, float damage) {
			this.cleave = cleave;
			this.origin = origin;
			this.dir = dir;
			this.reach = reach;
			this.halfAngle = halfAngle;
			this.damage = damage;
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
		e.setRemainingFireTicks(0);
		if (e.tickCount % 20 == 0) e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, false, false, false));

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
		if (e.getHealth() / e.getMaxHealth() <= 0.08 && phase == 0 && !invulnerable) {
			beginRise(cx, mob);
			return;
		}
		if (--sizeIn <= 0) {
			sizeIn = 20;
			refreshHealth(cx, false);
		}
		wearArmor(cx, e);
		tickEchoes(cx);
		tickCourtiers(cx);

		// Sovereign's Fall once per phase at half health.
		if (!fallDone && attack == null && rising < 0 && e.getHealth() / e.getMaxHealth() <= 0.5) {
			fallDone = true;
			attack = new FallMove(cx, cfg, bulk(cx));
			pause(mob, true);
			lastMove = 4;
		}

		if (attack != null) {
			pause(mob, true);
			if (attack.tick(cx, this, rng)) {
				Move done = attack;
				attack = null;
				done.cleanUp(cx, this);
				recover = ticks(cfg, "boss", "recovery_seconds", 1.2);
			}
		} else if (recover > 0) {
			pause(mob, true);
			recover--;
			if (recover <= 0) cooldown = cadenceNext();
		} else {
			pause(mob, false);
			if (--targetClock <= 0) {
				targetClock = 10;
				LivingEntity t = BespokeUtil.nearestTarget(cx, REACH);
				if (t != null && mob.getTarget() != t) mob.setTarget(t);
			}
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
		origToughness = BespokeUtil.attr(e, Attributes.ARMOR_TOUGHNESS, 0);
		phase = e.entityTags().contains(PHASE_TAG + "_1") ? 1 : 0;
		BespokeUtil.setScale(e, 2.31);
		BespokeUtil.setAttr(e, Attributes.ATTACK_DAMAGE, cfg.d("boss", "melee_damage", 18.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR, cfg.d("boss", "base_armor", 8.0));
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, cfg.d("boss", "base_toughness", 3.0));
		refreshHealth(cx, true);
		mob.setPersistenceRequired();
		mob.setNoAi(false);
		aiPaused = false;
		equipGear(e);
		if (phase == 1) e.addTag(PHASE_TAG + "_1");
		if (phase == 0 && !e.entityTags().contains("just_another_bosses.hollow_greeted")) {
			e.addTag("just_another_bosses.hollow_greeted");
			BespokeUtil.chat(cx, REACH, "Still on Watch|The Rift will not let me rest, so I keep my watch. You will not pass it either.");
		}
		fallDone = false;
	}

	private void equipGear(LivingEntity e) {
		if (armorEquipped) return;
		armorEquipped = true;
		Item[] armor = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
		EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
		for (int i = 0; i < 4; i++) {
			if (e.getItemBySlot(slots[i]).isEmpty()) {
				ItemStack stack = BespokeUtil.agedArmor(armor[i], rng, false);
				pieceWear[i] = stack.getDamageValue();
				e.setItemSlot(slots[i], stack);
			}
		}
		if (e.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
			ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
			sword.setDamageValue((int) Math.round(sword.getMaxDamage() * 0.8));
			e.setItemSlot(EquipmentSlot.MAINHAND, sword);
		}
	}

	private static String[] BREAK_LINES = {
			"The helm is gone. A dead man's face looks back at you.",
			"The chestplate breaks. There is no heart beneath it.",
			"The greaves split. It keeps standing.",
			"The boots crumble. It has stood in this tomb for centuries."
	};

	private void wearArmor(BossContext cx, LivingEntity e) {
		float h = e.getHealth();
		if (lastHealth < 0) lastHealth = h;
		if (h < lastHealth - 0.25f) {
			float lost = lastHealth - h;
			EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
			for (int i = 0; i < 4; i++) {
				ItemStack piece = e.getItemBySlot(slots[i]);
				if (piece.isEmpty()) continue;
				int dmg = 4 + (int) Math.min(8, lost);
				piece.hurtAndBreak(dmg, e, slots[i]);
				if (piece.isEmpty()) {
					BespokeUtil.chat(cx, REACH, BREAK_LINES[i]);
				}
			}
		}
		lastHealth = h;
	}

	private double phaseShare() {
		return phase == 0 ? 0.35 : 0.65;
	}

	private double phaseMax(BossContext cx) {
		int players = Math.max(1, BespokeUtil.aliveFighters(cx, REACH));
		double total = BespokeUtil.healthScaleTotal(cfg, 25.0, false, true, 20.0, players, REACH);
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

	private static int ticks(BespokeConfig cfg, String section, String key, double def) {
		return Math.max(1, (int) Math.round(cfg.d(section, key, def) * 20.0));
	}

	private BespokeUtil.CadenceState cadenceState;

	private int cadenceNext() {
		BespokeUtil.Cadence c = new BespokeUtil.Cadence(cadenceState == null ? 0 : cadenceState.chained());
		cadenceState = c.next(rng, cfg, 1.0);
		return cadenceState.ticks();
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

	private void beginRise(BossContext cx, Mob mob) {
		rising = 0;
		attack = null;
		recover = 0;
		pause(mob, true);
		setInvulnerable(cx, true);
		LivingEntity e = cx.entity();
		e.setHealth(Math.max(1f, (float) (e.getMaxHealth() * 0.08)));
		bar.hide(cx);
		BespokeUtil.chat(cx, REACH, "The Rift is quiet|I can rest now. Let no one wake me again.");
		BespokeUtil.sound(cx.level(), e, SoundEvents.ZOMBIE_DEATH, 4f, 0.5f);
	}

	private void riseTick(BossContext cx, Mob mob) {
		ServerLevel level = cx.level();
		LivingEntity e = cx.entity();
		int t = rising++;
		int delay = ticks(cfg, "phase_2", "delay_seconds", 7.0);
		if (t == 0) {
			BespokeUtil.chat(cx, REACH, "The Rift Opens|The Lord of Echoes");
			BespokeUtil.chat(cx, REACH, "The Rift tears wider for its lord. Every voice he ever kept answers it now.");
		}
		if (t < delay) {
			if (t % 10 == 0) BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + 1, e.getZ(), 8, 1.2, 1.0, 1.2, 0.03);
			return;
		}
		int rt = t - delay;
		BespokeUtil.ring(level, e.position(), 4.0, 36, 0x6E3FB5, false);
		BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1, e.getZ(), 4, 1.2, 1.5, 1.2, 0.04);
		if (rt >= 40) {
			rising = -1;
			phase = 1;
			e.addTag(PHASE_TAG + "_1");
			setInvulnerable(cx, false);
			refreshHealth(cx, true);
			pause(mob, false);
			lastHealth = -1;
			fallDone = false;
			cooldown = FIRST_COOLDOWN;
			BespokeUtil.sound(level, e, SoundEvents.ZOMBIE_AMBIENT, 4f, 0.5f);
			BespokeUtil.sound(level, e, SoundEvents.WITHER_SPAWN, 3f, 0.8f);
			BespokeUtil.particles(level, ParticleTypes.EXPLOSION, e.getX(), e.getY() + 1, e.getZ(), 2, 0.5, 0.5, 0.5, 0);
		}
	}

	private void died(BossContext cx) {
		dead = true;
		if (attack != null) {
			attack.cleanUp(cx, this);
			attack = null;
		}
		cleanHelpers(cx);
		bar.removeAll();
		BespokeUtil.chat(cx, REACH, phase == 0 ? "The Rift is quiet|I can rest now. Let no one wake me again." : "The court falls silent|Then let the Rift keep what is left of me.");
	}

	private void tickCourtiers(BossContext cx) {
		courtiers.removeIf(id -> {
			Entity en = find(cx.level(), id, cx.position());
			if (en == null || !en.isAlive()) {
				if (en != null) en.discard();
				return true;
			}
			return false;
		});
		if (mimicsLeft <= 0 && echoes.isEmpty()) {
			for (UUID id : courtiers) {
				Entity en = find(cx.level(), id, cx.position());
				if (en != null) en.discard();
			}
			courtiers.clear();
		}
	}

	private void tickEchoes(BossContext cx) {
		ServerLevel level = cx.level();
		List<Echo> done = new ArrayList<>();
		for (Echo echo : echoes) {
			if (echo.delay > 0) {
				echo.delay--;
				continue;
			}
			echo.wind--;
			boolean locked = echo.wind <= 7;
			if (echo.cleave) {
				BespokeUtil.arc(level, echo.origin, echo.dir.x, echo.dir.z, echo.reach, echo.halfAngle, 0x3FD6C8, locked);
			} else {
				BespokeUtil.disc(level, echo.origin, echo.reach, 0x3FD6C8, locked);
			}
			if (echo.wind <= 0) {
				done.add(echo);
				if (echo.cleave) {
					double base = Math.atan2(echo.dir.z, echo.dir.x);
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						Vec3 rel = v.position().subtract(echo.origin);
						double d = rel.horizontalDistance();
						if (d <= echo.reach && Math.abs(v.getY() - echo.origin.y) <= 3.5 && d > 0.05) {
							double ang = Math.atan2(rel.z, rel.x);
							double diff = Math.abs(Math.atan2(Math.sin(ang - base), Math.cos(ang - base)));
							if (diff <= echo.halfAngle) {
								BespokeUtil.physical(cx, v, echo.damage, echo.origin, 0.8, 0.3, true);
							}
						}
					}
				} else {
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						double d = v.position().subtract(echo.origin).horizontalDistance();
						if (d <= echo.reach && Math.abs(v.getY() - echo.origin.y) <= 3.5) {
							BespokeUtil.physical(cx, v, echo.damage, echo.origin, 0.6, 0.3, true);
						}
					}
				}
				BespokeUtil.sound(level, echo.origin.x, echo.origin.y, echo.origin.z, SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 1.2f);
			}
		}
		echoes.removeAll(done);
	}

	private void queueEcho(boolean cleave, Vec3 dir) {
		if (mimicsLeft <= 0 || courtiers.isEmpty()) return;
		mimicsLeft--;
		double reach = cleave ? cfg.d("audience", "echo_cleave_radius", 2.2) * 1.3 : cfg.d("audience", "echo_scepter_radius", 2.4) * 1.3;
		float damage = (float) (cleave ? cfg.d("audience", "echo_cleave_damage", 10.5) : cfg.d("audience", "echo_scepter_damage", 10.5));
		for (UUID id : courtiers) {
			// Courtiers are invisible positions tracked as armor stands; echo at their approximate position.
			Vec3 at = courtierPos(id);
			Vec3 d = dir;
			if (!cleave && at != null) d = new Vec3(1, 0, 0);
			if (at == null) at = Vec3.ZERO;
			echoes.add(new Echo(cleave, at, d, reach, (float) cfg.d("audience", "echo_cleave_half_angle", 1.25), damage));
		}
	}

	private final java.util.Map<UUID, Vec3> courtierPositions = new java.util.HashMap<>();

	private Vec3 courtierPos(Vec3 fallback) {
		return fallback;
	}

	private Vec3 courtierPos(UUID id) {
		return courtierPositions.get(id);
	}

	private Move chooseAttack(BossContext cx, LivingEntity e) {
		double frac = e.getHealth() / e.getMaxHealth();
		boolean enraged = frac <= cfg.d("boss", "enrage_below_health", 0.5);
		List<Integer> moves = new ArrayList<>();
		List<Double> weights = new ArrayList<>();
		moves.add(0); weights.add(1.0); // Cleave
		moves.add(1); weights.add(1.0); // Scepter
		if (courtiers.isEmpty() && mimicsLeft <= 0) { moves.add(2); weights.add(0.8); } // Audience
		if (phase == 1) { moves.add(3); weights.add(1.0); } // Soul Pull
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
				case 0 -> new CleaveMove(cx, cfg, rng, bulk(cx), enraged);
				case 1 -> new ScepterMove(cx, cfg, bulk(cx), enraged);
				case 2 -> new AudienceMove(cfg, cx);
				case 3 -> new PullMove(cx, cfg, bulk(cx));
				default -> null;
			};
			boolean valid = true;
			if (kind == 2) valid = courtiers.isEmpty() && mimicsLeft <= 0;
			if (kind == 3) valid = BespokeUtil.nearestTarget(cx, 16) != null;
			if (m != null && valid) {
				lastMove = kind;
				playCue(cx, kind);
				return m;
			}
		}
		return null;
	}

	private void playCue(BossContext cx, int kind) {
		LivingEntity e = cx.entity();
		ServerLevel level = cx.level();
		switch (kind) {
			case 0 -> {
				BespokeUtil.sound(level, e, SoundEvents.ZOMBIE_AMBIENT, 3f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.PHANTOM_FLAP, 2f, 0.6f);
			}
			case 1 -> {
				BespokeUtil.sound(level, e, SoundEvents.ZOMBIE_AMBIENT, 3f, 0.7f);
				BespokeUtil.sound(level, e, SoundEvents.ANVIL_LAND, 2f, 0.7f);
			}
			case 2 -> {
				BespokeUtil.sound(level, e, SoundEvents.ZOMBIE_AMBIENT, 3f, 0.5f);
				BespokeUtil.sound(level, e, SoundEvents.CONDUIT_AMBIENT, 2f, 0.8f);
			}
			case 3 -> {
				BespokeUtil.sound(level, e, SoundEvents.ZOMBIE_AMBIENT, 3f, 0.6f);
				BespokeUtil.sound(level, e, SoundEvents.WITHER_HURT, 2f, 0.6f);
			}
		}
	}

	private void updateBar(BossContext cx) {
		LivingEntity e = cx.entity();
		String name = phase == 0 ? "The Hollow Lord" : "The Lord of Echoes";
		BossEvent.BossBarColor col = phase == 0 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE;
		bar.show(cx, e.getHealth(), e.getMaxHealth(), name, col, rising < 0);
	}

	private void cleanHelpers(BossContext cx) {
		for (UUID id : helpers) {
			Entity en = find(cx.level(), id, cx.position());
			if (en != null) en.discard();
		}
		helpers.clear();
		courtiers.clear();
		courtierPositions.clear();
		echoes.clear();
	}

	private static Entity find(ServerLevel level, UUID id, Vec3 around) {
		if (around == null) around = Vec3.ZERO;
		var box = new net.minecraft.world.phys.AABB(around.x - 64, around.y - 32, around.z - 64, around.x + 64, around.y + 48, around.z + 64);
		for (Entity en : level.getEntities((Entity) null, box, en -> en.getUUID().equals(id))) return en;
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
		if (e instanceof Mob m) m.setNoAi(false);
		BespokeUtil.setScale(e, origScale);
		BespokeUtil.setAttr(e, Attributes.ARMOR, origArmor);
		BespokeUtil.setAttr(e, Attributes.ARMOR_TOUGHNESS, origToughness);
		e.removeEffect(MobEffects.FIRE_RESISTANCE);
	}

	@Override
	public boolean shields(BossContext cx) {
		return rising >= 0 || (attack != null && attack.shields());
	}

	private final class CleaveMove implements Move {
		final float damage;
		final float secondDamage;
		final double reach, halfAngle;
		final double secondReach, secondHalfAngle;
		final double k;
		final boolean enraged;
		final int secondBeat;
		int wind;
		int beat = -1;
		int step; // 0 wind, 1 hit? 2 second beat, 3 settle
		int firstHits;
		Vec3 dir = new Vec3(1, 0, 0);
		int settle;

		CleaveMove(BossContext cx, BespokeConfig cfg, Random rng, double k, boolean enraged) {
			this.k = k;
			this.enraged = enraged;
			this.damage = (float) cfg.d("hollow_cleave", "damage", 17.0);
			this.secondDamage = (float) cfg.d("hollow_cleave", "second_damage", 14.0);
			this.reach = cfg.d("hollow_cleave", "reach", 2.6) * k;
			this.halfAngle = cfg.d("hollow_cleave", "half_angle", 1.31);
			this.secondReach = cfg.d("hollow_cleave", "second_reach", 3.1) * k;
			this.secondHalfAngle = cfg.d("hollow_cleave", "second_half_angle", 1.48);
			this.secondBeat = cfg.i("hollow_cleave", "second_beat_ticks", 12);
			this.wind = cfg.i("hollow_cleave", "wind_up_ticks", 18) + rng.nextInt(Math.max(1, cfg.i("hollow_cleave", "wind_up_jitter", 8) + 1));
			aim(cx);
		}

		private void aim(BossContext cx) {
			LivingEntity t = BespokeUtil.nearestTarget(cx, 16);
			Vec3 from = cx.position();
			if (t != null) {
				Vec3 d = t.position().subtract(from).multiply(1, 0, 1);
				if (d.lengthSqr() > 0.01) dir = d.normalize();
			}
		}

		@Override
		public boolean tick(BossContext cx, ZombieBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			Vec3 c = e.position();
			if (step == 0) {
				if (wind > 7) aim(cx);
				boolean locked = wind <= 7;
				BespokeUtil.arc(level, c, dir.x, dir.z, reach, halfAngle, 0x6E3FB5, locked);
				wind--;
				if (wind <= 0) {
					firstHits = hitArc(cx, c, dir, reach, halfAngle, damage);
					boss.queueEcho(true, dir);
					BespokeUtil.sound(level, e, SoundEvents.PLAYER_ATTACK_SWEEP, 3f, 0.6f);
					if (enraged) {
						step = 2;
						beat = secondBeat;
					} else {
						step = 3;
						settle = 13;
					}
				}
				return false;
			}
			if (step == 2) {
				aim(cx);
				BespokeUtil.arc(level, c, dir.x, dir.z, secondReach, secondHalfAngle, 0x6E3FB5, beat <= 7);
				beat--;
				if (beat <= 0) {
					hitArc(cx, c, dir, secondReach, secondHalfAngle, secondDamage);
					boss.queueEcho(true, dir);
					BespokeUtil.sound(level, e, SoundEvents.PLAYER_ATTACK_SWEEP, 3f, 0.5f);
					step = 3;
					settle = 13;
				}
				return false;
			}
			return --settle <= 0;
		}

		private int hitArc(BossContext cx, Vec3 c, Vec3 dir, double radius, double halfAngle, float dmg) {
			double base = Math.atan2(dir.z, dir.x);
			int hit = 0;
			for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
				Vec3 rel = v.position().subtract(c);
				double d = rel.horizontalDistance();
				if (d > radius || Math.abs(v.getY() - c.y) > 3.0 * k) continue;
				double ang = Math.atan2(rel.z, rel.x);
				double diff = Math.abs(Math.atan2(Math.sin(ang - base), Math.cos(ang - base)));
				if (diff <= halfAngle) {
					BespokeUtil.physical(cx, v, dmg, c, 1.2, 0.35, true);
					hit++;
				}
			}
			return hit;
		}
	}

	private final class ScepterMove implements Move {
		final float damage, secondDamage;
		final double start, end, band, secondStart, secondEnd, k;
		final int ringTicks;
		final boolean enraged;
		int wind;
		int step;
		int t;
		int secondBeat = 10;
		int settle = 13;
		int ring = 0;
		final Set<UUID> hitThisRing = new HashSet<>();

		ScepterMove(BossContext cx, BespokeConfig cfg, double k, boolean enraged) {
			this.k = k;
			this.enraged = enraged;
			this.damage = (float) cfg.d("hollow_scepter", "damage", 18.0);
			this.secondDamage = (float) cfg.d("hollow_scepter", "second_damage", 14.0);
			this.start = cfg.d("hollow_scepter", "ring_start", 0.6) * k;
			this.end = cfg.d("hollow_scepter", "ring_end", 3.25) * k;
			this.band = cfg.d("hollow_scepter", "ring_band", 0.5) * k;
			this.ringTicks = cfg.i("hollow_scepter", "ring_ticks", 16);
			this.secondStart = cfg.d("hollow_scepter", "second_start", 1.6) * k;
			this.secondEnd = cfg.d("hollow_scepter", "second_end", 3.9) * k;
			this.wind = 22;
		}

		@Override
		public boolean tick(BossContext cx, ZombieBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			Vec3 c = e.position();
			if (step == 0) {
				boolean locked = wind <= 7;
				BespokeUtil.ring(level, c, start, 20, 0x6E3FB5, locked);
				BespokeUtil.ring(level, c, end, 32, 0x6E3FB5, locked);
				wind--;
				if (wind <= 0) {
					step = 1;
					t = 0;
					ring = 0;
					hitThisRing.clear();
				}
				return false;
			}
			if (step == 1) {
				double s = ring == 0 ? start : secondStart;
				double en = ring == 0 ? end : secondEnd;
				double p = Math.min(1.0, t / (double) Math.max(1, ringTicks));
				double r = s + (en - s) * p;
				BespokeUtil.ring(level, c, Math.max(0.1, r - band * 0.5), 28, 0x6E3FB5, true);
				BespokeUtil.ring(level, c, r + band * 0.5, 36, 0x6E3FB5, true);
				float dmg = ring == 0 ? damage : secondDamage;
				for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
					if (hitThisRing.contains(v.getUUID())) continue;
					double d = v.position().subtract(c).horizontalDistance();
					if (Math.abs(v.getY() - c.y) <= 3.0 * k && Math.abs(d - r) <= band * 0.5 + 0.2) {
						hitThisRing.add(v.getUUID());
						BespokeUtil.physical(cx, v, dmg, c, 0.6, 0.3, true);
					}
				}
				t++;
				if (t % 4 == 0) BespokeUtil.sound(level, c.x, c.y, c.z, SoundEvents.BELL_RESONATE, 2f, 0.7f);
				if (t >= ringTicks) {
					if (ring == 0) boss.queueEcho(false, new Vec3(1, 0, 0));
					if (ring == 0 && enraged) {
						step = 2;
						secondBeat = 10;
					} else {
						step = 3;
						settle = 13;
					}
				}
				return false;
			}
			if (step == 2) {
				BespokeUtil.ring(level, c, secondStart, 24, 0x6E3FB5, secondBeat <= 7);
				BespokeUtil.ring(level, c, secondEnd, 36, 0x6E3FB5, secondBeat <= 7);
				secondBeat--;
				if (secondBeat <= 0) {
					ring = 1;
					t = 0;
					hitThisRing.clear();
					step = 1;
				}
				return false;
			}
			return --settle <= 0;
		}
	}

	private final class AudienceMove implements Move {
		final int channel;
		final float startHealth;
		final int courtiersCount;
		int tick;
		int lastHealthTick = 0;

		AudienceMove(BespokeConfig cfg, BossContext cx) {
			this.channel = Math.max(10, cfg.i("audience", "channel_ticks", 40));
			this.startHealth = cx.entity().getHealth();
			int c = Math.max(1, cfg.i("audience", "courtiers", 2));
			this.courtiersCount = c + (phase == 1 ? 1 : 0);
		}

		@Override
		public boolean tick(BossContext cx, ZombieBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			tick++;
			if (e.getHealth() < startHealth - 0.2f) {
				BespokeUtil.chat(cx, REACH, "The court shatters.");
				BespokeUtil.sound(level, e, SoundEvents.ITEM_BREAK, 3f, 0.7f);
				return true;
			}
			Vec3 c = e.position().add(0, 2.0, 0);
			BespokeUtil.ring(level, c, 3.0 + (tick % 20) * 0.05, 32, 0x3FD6C8, tick + 7 >= channel);
			BespokeUtil.particles(level, ParticleTypes.SOUL, e.getX(), e.getY() + 2, e.getZ(), 3, 1.0, 1.0, 1.0, 0.03);
			if (tick >= channel) {
				mimicsLeft = cfg.i("audience", "mimics", 3) + (phase == 1 ? 1 : 0);
				for (int i = 0; i < courtiersCount; i++) {
					double a = i * Math.PI * 2 / courtiersCount + 0.4;
					Vec3 at = e.position().add(Math.cos(a) * 3.0, 0.5, Math.sin(a) * 3.0);
					ArmorStand stand = (ArmorStand) EntityTypes.ARMOR_STAND.create(level, net.minecraft.world.entity.EntitySpawnReason.MOB_SUMMONED);
					if (stand == null) continue;
					BespokeUtil.tagHelper(stand);
					stand.setPos(at.x, at.y, at.z);
					stand.setNoGravity(true);
					stand.setGlowingTag(true);
					stand.setCustomName(net.minecraft.network.chat.Component.literal("\u2727 Echo of the Court"));
					stand.setCustomNameVisible(false);
					stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
					stand.setPermanentlyInvulnerable(true);
					level.addFreshEntity(stand);
					boss.helpers.add(stand.getUUID());
					boss.courtiers.add(stand.getUUID());
					boss.courtierPositions.put(stand.getUUID(), at);
				}
				BespokeUtil.sound(level, e, SoundEvents.CONDUIT_ACTIVATE, 3f, 0.8f);
				BespokeUtil.particles(level, ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 2, e.getZ(), 30, 1.2, 1.5, 1.2, 0.05);
				return true;
			}
			return false;
		}
	}

	private final class PullMove implements Move {
		final float burst;
		final double pullRadius, burstRadius, yank, k;
		final int burstWind;
		final List<UUID> yanked = new ArrayList<>();
		int step;
		int wind = 24;
		int afterYank = 0;
		int leave = 10;

		PullMove(BossContext cx, BespokeConfig cfg, double k) {
			this.k = k;
			this.burst = (float) cfg.d("soul_pull", "burst_damage", 14.0);
			this.pullRadius = cfg.d("soul_pull", "pull_radius", 5.25) * k;
			this.burstRadius = cfg.d("soul_pull", "burst_radius", 2.5) * k;
			this.yank = cfg.d("soul_pull", "yank", 1.9);
			this.burstWind = cfg.i("soul_pull", "burst_wind_ticks", 11);
		}

		@Override
		public boolean tick(BossContext cx, ZombieBoss boss, Random rng) {
			ServerLevel level = cx.level();
			LivingEntity e = cx.entity();
			Vec3 c = e.position();
			if (step == 0) {
				boolean locked = wind <= 7;
				BespokeUtil.disc(level, c, pullRadius, 0x6E3FB5, locked);
				wind--;
				if (wind <= 0) {
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						double d = v.position().subtract(c).horizontalDistance();
						if (d <= pullRadius && v.hasLineOfSight(e)) {
							Vec3 dir = c.subtract(v.position()).multiply(1, 0, 1);
							if (dir.lengthSqr() < 0.01) dir = new Vec3(0, 0, 1);
							dir = dir.normalize().scale(yank);
							v.setDeltaMovement(v.getDeltaMovement().add(dir.x * 0.5, 0.1, dir.z * 0.5));
							yanked.add(v.getUUID());
						}
					}
					BespokeUtil.sound(level, e, SoundEvents.WITHER_SHOOT, 3f, 0.7f);
					step = 1;
					afterYank = burstWind;
				}
				return false;
			}
			if (step == 1) {
				BespokeUtil.disc(level, c, burstRadius, 0x6E3FB5, true);
				for (UUID id : yanked) {
					for (ServerPlayer p : cx.fighters(REACH)) {
						if (p.getUUID().equals(id)) {
							Vec3 dir = c.subtract(p.position()).multiply(1, 0, 1);
							if (dir.lengthSqr() > 0.01) dir = dir.normalize().scale(0.22);
							p.setDeltaMovement(p.getDeltaMovement().add(dir.x, 0.02, dir.z));
						}
					}
				}
				afterYank--;
				if (afterYank <= 0) {
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						double d = v.position().subtract(c).horizontalDistance();
						if (d <= burstRadius && Math.abs(v.getY() - c.y) <= 3.5) {
							BespokeUtil.soul(cx, v, burst, c, 1.0, 0.3, false);
						}
					}
					BespokeUtil.particles(level, ParticleTypes.EXPLOSION, c.x, c.y + 1, c.z, 1, 0, 0, 0, 0);
					BespokeUtil.sound(level, e, SoundEvents.GENERIC_EXPLODE, 2.5f, 0.7f);
					step = 2;
					leave = 10;
				}
				return false;
			}
			return --leave <= 0;
		}
	}

	private final class FallMove implements Move {
		final float damage, edge;
		final double radius, k;
		final int rise, fall;
		Vec3 spot;
		int tick;
		int settle;

		FallMove(BossContext cx, BespokeConfig cfg, double k) {
			this.k = k;
			this.damage = (float) cfg.d("sovereign_fall", "damage", 15.0);
			this.edge = (float) cfg.d("sovereign_fall", "edge_share", 0.45);
			this.radius = cfg.d("sovereign_fall", "radius", 4.0) * k;
			this.rise = Math.max(4, cfg.i("sovereign_fall", "rise_ticks", 22));
			this.fall = Math.max(6, cfg.i("sovereign_fall", "fall_ticks", 38));
			LivingEntity t = BespokeUtil.nearestTarget(cx, 30);
			Vec3 at = t != null ? t.position() : cx.position();
			this.spot = BespokeUtil.groundBelow(cx.level(), at, 2, 16);
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.ZOMBIE_AMBIENT, 3f, 0.5f);
			BespokeUtil.sound(cx.level(), cx.entity(), SoundEvents.ENDER_DRAGON_GROWL, 2f, 0.6f);
		}

		@Override
		public boolean tick(BossContext cx, ZombieBoss boss, Random rng) {
			ServerLevel level = cx.level();
			tick++;
			if (tick <= rise) {
				double p = tick / (double) rise;
				double height = 6.5 * 1.3;
				BespokeUtil.disc(level, spot, radius, 0x6E3FB5, false);
				BespokeUtil.particles(level, ParticleTypes.SOUL, spot.x, spot.y + height * p, spot.z, 15, 1.2, 0.4, 1.2, 0.04);
				BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, spot.x, spot.y + height * p, spot.z, 4, 0.4, 0.4, 0.4, 0.03);
				if (tick % 6 == 0) BespokeUtil.sound(level, spot.x, spot.y + 2, spot.z, SoundEvents.WARDEN_HEARTBEAT, 2f, 0.7f);
				return false;
			}
			int ft = tick - rise;
			if (ft <= fall) {
				double p = ft / (double) fall;
				double height = 6.5 * 1.3 * (1.0 - p);
				BespokeUtil.disc(level, spot, radius, 0x6E3FB5, true);
				BespokeUtil.particles(level, ParticleTypes.SOUL_FIRE_FLAME, spot.x, spot.y + Math.max(0.2, height), spot.z, 12, 0.8, 0.6, 0.8, 0.06);
				if (ft == fall) {
					for (LivingEntity v : BespokeUtil.victims(cx, REACH, true)) {
						double d = v.position().subtract(spot).horizontalDistance();
						if (d <= radius && Math.abs(v.getY() - spot.y) <= 4.5) {
							float share = (float) (1.0 - (1.0 - edge) * Math.min(1.0, d / radius));
							BespokeUtil.soul(cx, v, damage * share, spot, 1.2, 0.6, false);
						}
					}
					BespokeUtil.particles(level, ParticleTypes.EXPLOSION_EMITTER, spot.x, spot.y + 0.5, spot.z, 1, 0, 0, 0, 0);
					BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.GENERIC_EXPLODE, 4f, 0.6f);
					BespokeUtil.sound(level, spot.x, spot.y, spot.z, SoundEvents.WARDEN_SONIC_BOOM, 3f, 0.6f);
					settle = 16;
				}
				return false;
			}
			return --settle <= 0;
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, net.minecraft.world.damagesource.DamageSource source) {
		return phase == 0 && rising < 0;
	}
}
