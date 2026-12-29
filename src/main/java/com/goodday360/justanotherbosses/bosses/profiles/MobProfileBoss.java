package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import com.goodday360.justanotherbosses.api.BossBrain;
import com.goodday360.justanotherbosses.api.BossContext;
import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.HealthTracker;
import com.goodday360.justanotherbosses.core.Magic;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.WornArmor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.bosses.profiles.kits.Kit;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitAttack;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitHost;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitRegistry;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.ConfigManager;
import net.minecraft.resources.Identifier;

/** Generic profile boss: load, bar, scaling, phases, cadence, move runner and clean-up. */
final class MobProfileBoss implements BossBrain {
	private static final int RISE_TICKS = 60;
	private static final int REFILL_TICKS = 40;
	private static final int SHOCKWAVE_AT = 44;

	private enum State {
		RISING, IDLE, ATTACKING, RECOVER
	}

	private static final class PhaseData {
		String name = "";
		String barColor = "none";
		double healthPercent = 100.0;
		int delayTicks;
		double size = 1.0;
		String deathLine = "";
		String riseTitle = "";
		String riseSubtitle = "";
		String riseLine = "";
		String textColor = "red";
		BossEvent.BossBarColor color;
	}

	private final BossProfile profile;
	private boolean loaded;
	private State state = State.IDLE;
	private int stateTicks;
	private int cooldown = -1;
	private MoveRunner runner;
	private int attackTicks;
	private int lastMove = -1;
	private int chained;
	private int phase;
	private boolean enraged;
	private int aggroIn;
	private int settingsIn;
	private int auraIn;
	private int pollIn;
	private final Random rng;
	private ServerBossEvent bar;
	private final Set<UUID> barPlayers = new HashSet<>();
	private boolean pausedByUs;
	private boolean gravityChanged;
	private int tickCount;
	private boolean deadHandled;
	private boolean rising;
	private PhaseData phaseData;
	private WornArmor armor = new WornArmor();
	private WornArmor.Settings armorSettings = new WornArmor.Settings(0.0, 0, 0);
	private int phaseRefreshIn;
	private int sizeRefreshIn;

	private double origMaxHealth;
	private double origArmor;
	private double origToughness;
	private double origKnockback;
	private double origAttack;
	private int eyeWindow;
	private boolean watched;
	private HealthTracker.Scaling scaling;
	private Kit kit;
	private KitAttack kitAttack;
	private Rng kitRng;
	private BossContext kitCx;
	private final List<Integer> kitAdds = new ArrayList<>();
	private final Map<String, Boolean> kitFlags = new HashMap<>();
	private boolean kitCleaned;
	private boolean kitEnrageActive;
	private int kitEnrageLeft;
	private int kitEnrageTotal;
	private final KitHost kitHost = new KitHost() {
		@Override public BossContext cx() { return kitCx; }
		@Override public ServerLevel level() { return kitCx != null ? kitCx.level() : (entityLevel()); }
		@Override public LivingEntity entity() { return kitCx != null ? kitCx.entity() : null; }
		@Override public Mob mob() { return (kitCx != null && kitCx.entity() instanceof Mob m) ? m : null; }
		@Override public BossProfile profile() { return profile; }
		@Override public Rng rng() { return kitRng; }
		@Override public ProfileConfig.Values values() { return ProfileConfig.get(profile.name, kitCx != null ? kitCx.level() : null); }
		@Override public int phase() { return phase; }
		@Override public boolean enraged() { return enraged; }
		@Override public boolean attacking() { return state == State.ATTACKING; }
		@Override public int age() { return tickCount; }
		@Override public int tickCount() { return tickCount; }
		@Override public String dimension() { return kitCx != null ? BossUtil.dimensionId(kitCx.level()) : "minecraft:overworld"; }
		@Override public int spawnAdd(String kind, Vec3 at) {
			ServerLevel level = level();
			if (level == null) return -1;
			Entity e = Fx.summonHelper(level, kind, at, Fx.helperMob());
			if (e == null) return -1;
			e.addTag("just_another_bosses.helper");
			if (e instanceof Mob m) {
				m.setPersistenceRequired();
				if (kitCx != null && kitCx.target() != null) m.setTarget(kitCx.target());
			}
			kitAdds.add(e.getId());
			return e.getId();
		}
		@Override public List<Integer> adds() {
			List<Integer> live = new ArrayList<>();
			ServerLevel level = level();
			if (level != null) {
				for (int id : kitAdds) {
					Entity e = level.getEntity(id);
					if (e instanceof LivingEntity le && le.isAlive()) live.add(id);
				}
			}
			return live;
		}
		@Override public void forgetAdd(int id) {
			kitAdds.remove(Integer.valueOf(id));
			ServerLevel level = level();
			Entity e = level == null ? null : level.getEntity(id);
			if (e != null) Fx.discardHelper(level, e);
		}
		@Override public void discardAdds() {
			ServerLevel level = level();
			for (int id : new ArrayList<>(kitAdds)) {
				Entity e = level == null ? null : level.getEntity(id);
				if (e != null) Fx.discardHelper(level, e);
			}
			kitAdds.clear();
		}
		@Override public void face(Vec3 target) {
			if (kitCx == null || kitCx.entity() == null) return;
			Vec3 d = target.subtract(kitCx.entity().position());
			float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
			LivingEntity e = kitCx.entity();
			e.setYRot(yaw);
			e.setYHeadRot(yaw);
			e.setYBodyRot(yaw);
		}
		@Override public void setAiPaused(boolean paused) {
			if (kitCx != null && kitCx.entity() instanceof Mob m) setAi(m, paused);
		}
		@Override public void setEnraged(boolean value) { enraged = value; }
		@Override public void putFlag(String key, boolean value) { kitFlags.put(key, value); }
		@Override public boolean getFlag(String key, boolean def) { return kitFlags.getOrDefault(key, def); }
	};

	private ServerLevel entityLevel() {
		return kitCx != null ? kitCx.level()
			: (lastEntity != null && lastEntity.level() instanceof ServerLevel sl ? sl : null);
	}

	private LivingEntity lastEntity;

	MobProfileBoss(BossProfile profile, LivingEntity entity) {
		this.profile = profile;
		this.rng = new Random(entity.getUUID().getLeastSignificantBits() ^ 0x51ed2701L);
		this.cooldown = profile.firstCooldown;
		this.kit = KitRegistry.create(profile.name);
		this.kitRng = new Rng(entity.getId() ^ 0x51ed2701L);
	}

	@Override
	public void tick(BossContext cx) {
		LivingEntity entity = cx.entity();
		this.kitCx = cx;
		this.lastEntity = entity;
		if (!(entity instanceof Mob mob)) return;
		if (deadHandled) return;
		if (!entity.isAlive()) {
			deadHandled = true;
			removeBar();
			MoveRunnerState.cleanup(entity.getId());
			return;
		}
		tickCount++;
		if (!loaded) load(cx, mob);
		if (!loaded) return;

		Values values = ProfileConfig.get(profile.name, cx.level());
		Phases.guard(entity.getId(), phasesCount() > 1 && phase < phasesCount() - 1);
		if (phaseData == null) phaseData = loadPhase(cx, phase);
		if (--phaseRefreshIn <= 0) {
			phaseRefreshIn = 20;
			phaseData = loadPhase(cx, phase);
			refreshSettings(cx, entity, values);
			applyPhaseLook(entity, phaseData);
		}
		armor.tick(cx, armorSettings);
		if (scaling != null) scaling.tick(cx, phaseShare(cx));
		if (--sizeRefreshIn <= 0) {
			sizeRefreshIn = 20;
			applySize(entity, phaseData);
		}
		updateBar(cx, entity);
		MoveRunnerState.tick(entity.getId());

		// Nearest-player target upkeep so vanilla AI stays on a fighter.
		aggroIn--;
		if (aggroIn <= 0) {
			aggroIn = 15;
			List<ServerPlayer> fighters = cx.fighters(profile.reach);
			LivingEntity current = mob.getTarget();
			if (current == null || !current.isAlive() || current.distanceToSqr(entity) > profile.reach * profile.reach
					|| (current instanceof ServerPlayer sp && (sp.isCreative() || sp.isSpectator()))) {
				mob.setTarget(fighters.isEmpty() ? null : fighters.get(0));
			}
		}
		LivingEntity target = mob.getTarget();
		if (target != null && target.isAlive() && !rising && !kitHoldsFacing()) face(entity, target);

		// Ambient aura and trait visuals.
		if (profile.defuse) suppressCreeper(entity);
		if (profile.fireResistant) entity.setRemainingFireTicks(0);
		if (!rising && --auraIn <= 0) {
			auraIn = 5;
			if (kit == null) {
				String styleKey = profile.name;
				int color = enraged ? Magic.style(styleKey).edge() : Magic.style(styleKey).core();
				Vec3 pos = entity.position();
				int n = 10;
				for (int i = 0; i < n; i++) {
					double a = Math.PI * 2.0 * i / n + tickCount * 0.04;
					double r = Math.max(0.8, entity.getBbWidth() * 0.7);
					cx.level().sendParticles(ProfileFx.dust(color), pos.x + Math.cos(a) * r, pos.y + 0.4,
						pos.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
				}
				if ("creaking".equals(profile.trait) && phase == 0) updateWatcher(cx, entity);
			}
		}

		if (rising) {
			int riseTick = Math.max(0, RISE_TICKS - stateTicks);
			Vec3 pos = entity.position();
			double rad = Math.min(7.5, Magic.radius(profile.name));
			if (riseTick == 0) {
				Magic.draw(cx.level(), new Vec3(pos.x, pos.y + 0.06, pos.z), profile.name, rad, 0, RISE_TICKS);
				BossUtil.sound(cx.level(), profile.sound, entity.getEyePosition(), 5.0f, 0.8f);
				cx.level().sendParticles(ParticleTypes.SOUL, pos.x, entity.getEyeY(), pos.z, 60, 1.5, 1.5, 1.5, 0.1);
				cx.level().sendParticles(ParticleTypes.LARGE_SMOKE, pos.x, entity.getEyeY(), pos.z, 30, 1.0, 1.0, 1.0, 0.05);
				entity.setHealth(1.0f);
			}
			if (riseTick <= REFILL_TICKS) {
				float max = entity.getMaxHealth();
				float frac = Math.max(1.0f / Math.max(1.0f, max), riseTick / (float) REFILL_TICKS);
				entity.setHealth(Math.min(max, max * frac));
			}
			if (riseTick < SHOCKWAVE_AT) {
				double r = 6.0 * (1.0 - riseTick / (double) SHOCKWAVE_AT) + 0.5;
				ProfileFx.circle(cx.level(), pos, r, profile.colorLock);
				Magic.draw(cx.level(), new Vec3(pos.x, pos.y + 0.06, pos.z), profile.name, rad, riseTick, RISE_TICKS);
			} else if (riseTick == SHOCKWAVE_AT) {
				for (LivingEntity v : ProfileFx.victims(cx, new Vec3(pos.x, pos.y + 0.5, pos.z), 7.0)) {
					ProfileFx.push(v, pos, 1.6, 0.35);
				}
				BossUtil.sound(cx.level(), "minecraft:entity.warden.sonic_boom", entity.getEyePosition(), 4.0f, 0.7f);
				cx.level().sendParticles(ParticleTypes.SONIC_BOOM, pos.x, entity.getEyeY(), pos.z, 1, 0, 0, 0, 0);
			} else {
				double r2 = 1.5 + (riseTick - SHOCKWAVE_AT) * 1.2;
				ProfileFx.circle(cx.level(), pos, r2, profile.colorLock);
			}
			stateTicks--;
			if (stateTicks <= 0) {
				rising = false;
				state = State.IDLE;
				cooldown = Math.max(20, profile.firstCooldown / 2);
				setAi(mob, false);
				if (scaling != null) scaling.refresh();
				applyPhaseLook(entity, phaseData);
				if (kit != null && kit.enterOnRise()) kit.enter(kitHost, phase);
			}
			return;
		}

		if (kit != null) kit.tick(kitHost, phase, enraged, state == State.ATTACKING);

		// Below half of the last phase: the full kit and a short roar.
		float frac = entity.getMaxHealth() <= 0 ? 0 : entity.getHealth() / entity.getMaxHealth();
		if (!enraged && phase == phasesCount() - 1 && frac <= 0.5f
				&& (profile.halfPool.length > 0 && profile.halfPool.length < profile.moves.size())
				&& (kit == null || (!kit.variantBrain() && !kit.neutralBrain()))) {
			enraged = true;
			if (kit != null && kit.handlesEnrage()) {
				kit.enrageStart(kitHost);
				kitEnrageActive = true;
				kitEnrageLeft = Math.max(1, kit.enrageTicks(kitHost));
				kitEnrageTotal = kitEnrageLeft;
				setAi(mob, true);
			} else {
				state = State.RISING == state ? state : State.IDLE;
				stateTicks = 24;
				BossUtil.sound(cx.level(), profile.sound, entity.position(), 3.0f, 0.55f);
				cx.level().sendParticles(ProfileFx.dust(profile.colorLock), entity.getX(), entity.getEyeY(), entity.getZ(),
					30, 1.2, 1.0, 1.2, 0.05);
			}
		}
		if (kitEnrageActive) {
			kit.enrageTick(kitHost, kitEnrageTotal - kitEnrageLeft, kitEnrageTotal);
			kitEnrageLeft--;
			if (kitEnrageLeft <= 0) {
				kitEnrageActive = false;
				setAi(mob, false);
				state = State.RECOVER;
				stateTicks = Math.max(1, (int) Math.round(
					ProfileConfig.get(profile.name, cx.level()).ranged("boss.recovery_seconds", 1.5, 0.0, 30.0) * 20.0));
			}
			return;
		}

		if (eyeWindow > 0) eyeWindow--;

		switch (state) {
			case RISING -> {
				stateTicks--;
				Vec3 pos = entity.position();
				ProfileFx.circle(cx.level(), pos, 3.0 + (24 - stateTicks) * 0.25, profile.colorLock);
				if (stateTicks <= 0) {
					state = State.IDLE;
					cooldown = nextCooldown(values, frac);
				}
			}
			case IDLE -> {
				cooldown--;
				if (cooldown <= 0) {
					if (target == null || !target.isAlive()) {
						cooldown = 10;
						return;
					}
					if (kit != null) {
						KitAttack chosenAttack = kit.pick(kitHost, phase, enraged, frac);
						if (chosenAttack != null) {
							kitAttack = chosenAttack;
							attackTicks = 0;
							state = State.ATTACKING;
							setAi(mob, true);
						} else {
							cooldown = 20;
						}
						return;
					}
					Move chosen = chooseMove(cx, entity, frac, values);
					if (chosen != null) {
						runner = new MoveRunner(profile, cx, chosen);
						attackTicks = 0;
						state = State.ATTACKING;
						lastMove = profile.moves.indexOf(chosen);
						setAi(mob, true);
					} else {
						cooldown = 20;
					}
				} else {
					steerIdle(cx, entity, target);
				}
			}
			case ATTACKING -> {
				attackTicks++;
				if (target != null && target.isAlive() && !kitHoldsFacing()) face(entity, target);
				if (kit != null) {
					if (kitAttack == null) {
						finishAttack(cx, entity);
						return;
					}
					boolean done = kitAttack.tick(kitHost);
					if (done || attackTicks > 1200) {
						if (kitAttack != null) kitAttack.cleanUp(kitHost);
						finishAttack(cx, entity);
					}
					return;
				}
				if (runner == null) {
					finishAttack(cx, entity);
					return;
				}
				boolean done = runner.tick(cx);
				if (done || attackTicks > 1200) finishAttack(cx, entity);
			}
			case RECOVER -> {
				stateTicks--;
				if (stateTicks <= 0) {
					state = State.IDLE;
					cooldown = nextCooldown(values, frac);
				}
			}
		}
	}

	private PhaseData loadPhase(BossContext cx, int index) {
		Values v = ProfileConfig.get(profile.name, cx.level());
		Values b = ProfileConfig.bundled(profile.name);
		int i = Math.max(0, Math.min(index, Math.max(0, profile.phases.size() - 1)));
		PhaseSpec spec = i < profile.phases.size() ? profile.phases.get(i) : null;
		String key = "phase_" + (i + 1);
		PhaseData d = new PhaseData();
		boolean currentText = (int) v.number(key + ".text_revision", 0.0) >= 2;
		String defaultName = b.text(key + ".name", spec == null ? "" : spec.name());
		String defaultDeath = b.text(key + ".death_line", "");
		String defaultRiseTitle = b.text(key + ".rise_title", "");
		String defaultRiseSub = b.text(key + ".rise_subtitle", "");
		String defaultRiseLine = b.text(key + ".rise_line", "");
		d.name = currentText ? v.text(key + ".name", defaultName) : defaultName;
		d.deathLine = currentText ? v.text(key + ".death_line", defaultDeath) : defaultDeath;
		d.riseTitle = currentText ? v.text(key + ".rise_title", defaultRiseTitle) : defaultRiseTitle;
		d.riseSubtitle = currentText ? v.text(key + ".rise_subtitle", defaultRiseSub) : defaultRiseSub;
		d.riseLine = currentText ? v.text(key + ".rise_line", defaultRiseLine) : defaultRiseLine;
		d.textColor = v.text(key + ".text_color", b.text(key + ".text_color", "red"));
		String defaultBar = b.text(key + ".bar_color", spec == null ? "red" : spec.color());
		d.barColor = v.text(key + ".bar_color", defaultBar);
		BossEvent.BossBarColor parsed = Phases.parseColor(d.barColor);
		d.color = "none".equalsIgnoreCase(d.barColor.trim()) ? null : parsed;
		if (d.color == null && !"none".equalsIgnoreCase(d.barColor.trim())) d.color = Phases.parseColor(defaultBar);
		d.healthPercent = v.ranged(key + ".health_percent",
			spec == null ? 100.0 : spec.healthPercent(), 0.0, 100.0);
		double delaySec = v.ranged(key + ".delay_seconds",
			spec == null ? 0.0 : spec.delayTicks() / 20.0, 0.0, 600.0);
		d.delayTicks = (int) Math.round(delaySec * 20.0);
		d.size = sizeFor(cx, key, spec == null ? 1.0 : spec.size());
		return d;
	}

	private double sizeFor(BossContext cx, String phaseKey, double fallback) {
		Values sizes = ProfileConfig.get("sizes", cx.level());
		Values bundledSizes = ProfileConfig.bundled("sizes");
		boolean fresh = sizes.number("revision", 0.0) >= 1.0;
		double phase = fresh ? sizes.number("sizes." + profile.name + "." + phaseKey, -1.0) : -1.0;
		double boss = fresh ? sizes.number("sizes." + profile.name, -1.0) : -1.0;
		double fallbackValue = fresh ? -1.0 : bundledSizes.number("sizes." + profile.name, fallback);
		double value = phase > 0.0 ? phase : boss > 0.0 ? boss : fallbackValue > 0.0 ? fallbackValue : fallback;
		return Double.isFinite(value) ? Math.max(0.1, Math.min(20.0, value)) : fallback;
	}

	private double phaseShare(BossContext cx) {
		Values v = ProfileConfig.get(profile.name, cx.level());
		Values b = ProfileConfig.bundled(profile.name);
		double total = 0.0;
		double chosen = 1.0;
		for (int i = 0; i < phasesCount(); i++) {
			PhaseSpec spec = profile.phases.get(i);
			String key = "phase_" + (i + 1);
			double val = v.ranged(key + ".health_percent",
				b.number(key + ".health_percent", spec.healthPercent()), 0.0, 100.0);
			total += val;
			if (i == phase) chosen = val;
		}
		double share = total > 0.0 ? chosen / total : 1.0 / phasesCount();
		return Math.max(0.01, share);
	}

	private void refreshSettings(BossContext cx, LivingEntity entity, Values v) {
		double below = v.has("boss.armor_below_health")
			? v.ranged("boss.armor_below_health", 0.5, 0.0, 1.0) : 0.0;
		armorSettings = new WornArmor.Settings(below,
			v.ranged("boss.armor", 12.0, 0.0, 30.0),
			v.ranged("boss.armor_toughness", 6.0, 0.0, 20.0));
	}

	private void applyPhaseLook(LivingEntity entity, PhaseData data) {
		if (data.name != null && !data.name.isEmpty()) {
			entity.setCustomName(Component.literal(data.name));
			entity.setCustomNameVisible(true);
		}
		applySize(entity, data);
	}

	private void applySize(LivingEntity entity, PhaseData data) {
		Phases.Phase p = new Phases.Phase();
		p.size = data.size;
		Phases.applySize(entity, p);
	}

	private void load(BossContext cx, Mob mob) {
		LivingEntity entity = cx.entity();
		loaded = true;
		Values values = ProfileConfig.get(profile.name, cx.level());
		Integer saved = Phases.savedPhase(entity);
		phase = saved == null ? 0 : Math.max(0, Math.min(saved, phasesCount() - 1));
		if (saved == null) entity.addTag("just_another_bosses.phase_0");
		rising = Phases.takeRising(entity);
		mob.setPersistenceRequired();
		if (mob.getAttribute(Attributes.MAX_HEALTH) != null) {
			origMaxHealth = mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
		} else {
			origMaxHealth = entity.getMaxHealth();
		}
		origArmor = baseOf(entity, Attributes.ARMOR);
		origToughness = baseOf(entity, Attributes.ARMOR_TOUGHNESS);
		origKnockback = baseOf(entity, Attributes.KNOCKBACK_RESISTANCE);
		origAttack = baseOf(entity, Attributes.ATTACK_DAMAGE);
		applyAttributes(entity, values);
		phaseData = loadPhase(cx, phase);
		applyPhaseLook(entity, phaseData);
		phaseRefreshIn = 20;
		sizeRefreshIn = 20;
		refreshSettings(cx, entity, values);
		scaling = new HealthTracker.Scaling(profile.name, profile.reach, profile.healthScale);
		scaling.tick(cx, phaseShare(cx));
		String kind = profile.kind;
		if (kind.equals("minecraft:ghast") || kind.equals("minecraft:phantom") || kind.equals("minecraft:breeze")
				|| kind.equals("minecraft:vex") || kind.equals("minecraft:ender_dragon")) {
			entity.setNoGravity(true);
			gravityChanged = true;
		}
		if (profile.defuse) {
			setAi(mob, true);
			suppressCreeper(entity);
		}
		createOrUpdateBar(cx, entity);
		if (rising) {
			state = State.IDLE;
			stateTicks = RISE_TICKS;
			this.rising = true;
			entity.setHealth(1.0f);
			setAi(mob, true);
			BossUtil.sound(cx.level(), profile.sound, entity.position(), 4.0f, 0.6f);
		} else if (saved == null) {
			BossUtil.say(cx.level(), entity.position(), speaker(phaseData), phaseData.riseLine,
				phaseData.textColor, profile.reach);
			BossUtil.sound(cx.level(), profile.sound, entity.position(), 4.0f, 0.6f);
			cx.level().sendParticles(ProfileFx.dust(profile.colorLock), entity.getX(), entity.getEyeY(),
				entity.getZ(), 30, 1.2, 1.0, 1.2, 0.06);
		}
		Phases.guard(entity.getId(), phasesCount() > 1 && phase < phasesCount() - 1);
		if (kit != null) {
			kit.init(kitHost);
			kit.dress(kitHost);
			if (!rising && saved == null) kit.enter(kitHost, phase);
		}
	}

	private String speaker(PhaseData d) {
		return d.name == null || d.name.isEmpty() ? profile.title : d.name;
	}

	@Override
	public void onDeath(BossContext cx, DamageSource source) {
		if (deadHandled) return;
		deadHandled = true;
		this.kitCx = cx;
		LivingEntity entity = cx.entity();
		if (kit != null && !kitCleaned) {
			kitCleaned = true;
			if (kitAttack != null) {
				kitAttack.cleanUp(kitHost);
				kitAttack = null;
			}
			kit.death(kitHost, phase + 1 >= phasesCount());
			kit.clean(kitHost);
			discardKitAdds(cx.level());
		}
		PhaseData d = phaseData != null ? phaseData : loadPhase(cx, phase);
		BossUtil.say(cx.level(), entity.position(), speaker(d), d.deathLine, d.textColor, profile.reach);
		removeBar();
		runner = null;
		MoveRunnerState.cleanup(entity.getId());
		restoreAttributes(entity);
		armor.clear(entity);
		entity.removeEffect(MobEffects.FIRE_RESISTANCE);
		entity.removeEffect(MobEffects.WATER_BREATHING);
		entity.removeEffect(MobEffects.RESISTANCE);
		if (entity instanceof Mob mob) mob.setNoAi(false);
		if (gravityChanged) entity.setNoGravity(false);
		gravityChanged = false;
		String type = BossUtil.damageTypeId(source);
		boolean hardEnd = "minecraft:generic_kill".equals(type) || "minecraft:out_of_world".equals(type);
		if (!hardEnd && phase + 1 < phasesCount()) {
			Values values = ProfileConfig.get(profile.name, cx.level());
			Phases.takeFair(entity.getId());
			PhaseData next = loadPhase(cx, phase + 1);
			double jitterSec = values.ranged("transition.jitter_seconds", 2.0, 0.0, 600.0);
			int jitter = (int) Math.floor(rng.nextDouble() * jitterSec * 20.0);
			int nextPhase = phase + 1;
			Phases.Rise rise = new Phases.Rise(BossUtil.dimensionId(cx.level()), profile.kind, entity.position(), nextPhase,
				next.delayTicks + jitter);
			rise.title = next.riseTitle;
			rise.subtitle = next.riseSubtitle;
			rise.color = next.textColor;
			rise.reach = profile.reach;
			rise.speaker = speaker(next);
			rise.line = next.riseLine;
			Phases.Prelude customPrelude = null;
			if (kit != null) {
				try {
					customPrelude = kit.prelude(cx.level(), entity.position());
				} catch (Throwable ignored) {
				}
			}
			if (customPrelude != null) {
				rise.prelude = customPrelude;
			} else rise.prelude = new Phases.Prelude() {
				@Override
				public int ticks() {
					return 70;
				}

				@Override
				public void tick(ServerLevel level, Vec3 at, int t) {
					double p = Math.max(0.0, Math.min(1.0, t / 70.0));
					double rad = Math.min(7.5, Magic.radius(profile.name));
					Magic.draw(level, new Vec3(at.x, at.y + 0.05, at.z), profile.name, rad, t, 70);
					if (t % 4 == 0) {
						level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 0.8, at.z, 8,
							0.4 + 0.8 * (1.0 - p), 0.8, 0.4 + 0.8 * (1.0 - p), 0.05);
					}
					if (t == 0) BossUtil.sound(level, "minecraft:block.beacon.activate", at, 2.0f, 0.6f);
					if (t == 66) {
						level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
						Magic.castSound(level, at);
					}
				}
			};
			Phases.schedule(rise);
		}
	}

	@Override
	public boolean holdsDeath(BossContext cx, DamageSource source) {
		return false;
	}

	@Override
	public boolean isFinalPhase(BossContext cx) {
		return phase + 1 >= phasesCount();
	}

	@Override
	public double advancementReach(BossContext cx) {
		return profile.reach;
	}

	private void finishAttack(BossContext cx, LivingEntity entity) {
		runner = null;
		kitAttack = null;
		if (entity instanceof Mob mob) setAi(mob, !profile.defuse);
		Values values = ProfileConfig.get(profile.name, cx.level());
		int recovery = (int) Math.round(values.ranged("boss.recovery_seconds", 1.5, 0.0, 30.0) * 20.0);
		if (kit != null) {
			int override = kit.recoveryTicks(kitHost, phase);
			if (override >= 0) recovery = override;
			recovery = Math.max(1, recovery);
			state = State.RECOVER;
			stateTicks = recovery;
			return;
		}
		if ("vex".equals(profile.trait)) recovery = 14;
		if ("guardian".equals(profile.trait)) recovery = Math.max(recovery, 20);
		recovery = Math.max(6, recovery);
		state = State.RECOVER;
		stateTicks = recovery;
		if ("guardian".equals(profile.trait) || "vex".equals(profile.trait)) eyeWindow = recovery;
	}

	private Move chooseMove(BossContext cx, LivingEntity entity, float frac, Values values) {
		List<Integer> pool = new ArrayList<>();
		if (profile.phase1Pool.length > 0 && phasesCount() > 1 && phase == 0) {
			for (int i : profile.phase1Pool) if (i >= 0 && i < profile.moves.size()) pool.add(i);
		}
		if (pool.isEmpty()) {
			if (profile.halfPool.length > 0 && phase == 0 && frac > 0.5f) {
				for (int i : profile.halfPool) if (i >= 0 && i < profile.moves.size()) pool.add(i);
			} else {
				for (int i = 0; i < profile.moves.size(); i++) pool.add(i);
			}
		}
		if (pool.isEmpty()) return null;
		double total = 0;
		double[] weights = new double[pool.size()];
		for (int i = 0; i < pool.size(); i++) {
			Move m = profile.moves.get(pool.get(i));
			double w = values.ranged(m.section + ".weight", m.weight, 0.0, 100.0);
			if (pool.get(i) == lastMove && pool.size() > 1) w *= 0.35;
			weights[i] = Math.max(0.0, w);
			total += weights[i];
		}
		if (total <= 0.0) return null;
		double roll = rng.nextDouble() * total;
		for (int i = 0; i < pool.size(); i++) {
			roll -= weights[i];
			if (roll < 0.0) return profile.moves.get(pool.get(i));
		}
		return profile.moves.get(pool.get(pool.size() - 1));
	}

	private int nextCooldown(Values v, float frac) {
		int min = (int) Math.round(v.ranged("boss.min_cooldown_seconds", 1.5, 0.0, 120.0) * 20.0);
		int max = (int) Math.round(v.ranged("boss.max_cooldown_seconds", 6.0, 0.0, 120.0) * 20.0);
		double chainChance = v.ranged("boss.chain_chance", 0.35, 0.0, 1.0);
		int chainMax = (int) Math.round(v.ranged("boss.chain_max_seconds", 1.0, 0.0, 30.0) * 20.0);
		int maxChain = v.count("boss.max_chain", 2, 0, 10);
		if (chained < maxChain && rng.nextDouble() < chainChance) {
			chained++;
			return (int) Math.round(rng.nextDouble() * chainMax) + 5;
		}
		chained = 0;
		double lo = Math.min(min, max);
		double hi = Math.max(min, max);
		double p = (rng.nextDouble() + rng.nextDouble()) * 0.5;
		double rate = 1.0;
		if (v.has("boss.cadence_rate_above") || v.has("boss.cadence_rate_below")) {
			rate = frac > 0.5f ? v.ranged("boss.cadence_rate_above", 1.0, 0.1, 4.0)
				: v.ranged("boss.cadence_rate_below", 1.0, 0.1, 4.0);
		} else if (phasesCount() > 1 && phase == 0) {
			rate = v.ranged("boss.phase1_rate", 0.75, 0.1, 4.0);
		}
		if (enraged) rate = Math.max(rate, v.ranged("boss.enraged_rate", 1.25, 0.1, 4.0));
		if (kit != null) {
			double kr = kit.rate(phase, frac);
			if (kr >= 0) rate = kr;
		}
		rate *= 1.2; // common/tuning.rs CADENCE_RATE
		return Math.max(20, (int) Math.round((lo + (hi - lo) * p) / Math.max(0.01, rate)));
	}

	@Override
	public boolean shields(BossContext cx) {
		this.kitCx = cx;
		if (!loaded) return true;
		if (rising) return true;
		if (kit != null) {
			if (kit.shields(kitHost)) return true;
			return kitAttack != null && kitAttack.shields();
		}
		String trait = profile.trait;
		if ("guardian".equals(trait)) return state != State.ATTACKING && eyeWindow <= 0;
		if ("vex".equals(trait)) return state != State.ATTACKING || runner == null || !runner.swingWindow();
		return false;
	}

	@Override
	public boolean acceptsDamage(BossContext cx, DamageSource source) {
		if (kit == null) return true;
		this.kitCx = cx;
		return kit.acceptsDamage(kitHost, source);
	}

	@Override
	public void onDamagePost(BossContext cx, DamageSource source, float healthDamage) {
		if (kit == null) return;
		this.kitCx = cx;
		kit.onAttacked(kitHost, source);
		kit.onDamagePost(kitHost, source, healthDamage);
	}

	private void discardKitAdds(ServerLevel level) {
		for (int id : new ArrayList<>(kitAdds)) {
			Entity e = level == null ? null : level.getEntity(id);
			if (e != null) Fx.discardHelper(level, e);
		}
		kitAdds.clear();
	}

	@Override
	public void cleanUp(BossContext cx) {
		this.kitCx = cx;
		LivingEntity entity = cx.entity();
		if (kit != null && !kitCleaned) {
			kitCleaned = true;
			if (kitAttack != null) {
				kitAttack.cleanUp(kitHost);
				kitAttack = null;
			}
			kit.clean(kitHost);
		}
		discardKitAdds(cx.level());
		removeBar();
		MoveRunnerState.cleanup(entity.getId());
		HealthTracker.clear(entity.getId());
		restoreAttributes(entity);
		armor.clear(entity);
		entity.removeEffect(MobEffects.FIRE_RESISTANCE);
		entity.removeEffect(MobEffects.WATER_BREATHING);
		entity.removeEffect(MobEffects.RESISTANCE);
		if (entity instanceof Mob mob) mob.setNoAi(false);
		if (gravityChanged) entity.setNoGravity(false);
		pausedByUs = false;
		scaling = null;
	}

	private void restoreAttributes(LivingEntity entity) {
		if (!loaded) return;
		restoreAttribute(entity, Attributes.MAX_HEALTH, origMaxHealth);
		restoreAttribute(entity, Attributes.ARMOR, origArmor);
		restoreAttribute(entity, Attributes.ARMOR_TOUGHNESS, origToughness);
		restoreAttribute(entity, Attributes.KNOCKBACK_RESISTANCE, origKnockback);
		restoreAttribute(entity, Attributes.ATTACK_DAMAGE, origAttack);
	}

	private void removeBar() {
		if (bar != null) {
			bar.removeAllPlayers();
			bar.setVisible(false);
			bar = null;
		}
		barPlayers.clear();
	}

	private void createOrUpdateBar(BossContext cx, LivingEntity entity) {
		if (phaseData == null) phaseData = loadPhase(cx, phase);
		if (phaseData.color == null) {
			removeBar();
			return;
		}
		String name = phaseData.name == null || phaseData.name.isEmpty() ? "Boss" : phaseData.name;
		if (bar == null) {
			bar = new ServerBossEvent(UUID.randomUUID(), Component.literal(name), phaseData.color,
				BossEvent.BossBarOverlay.PROGRESS);
			bar.setProgress(1.0f);
			pollIn = 0;
		} else {
			bar.setName(Component.literal(name));
			bar.setColor(phaseData.color);
		}
		float frac = entity.getMaxHealth() <= 0 ? 0 : Math.max(0, Math.min(1, entity.getHealth() / entity.getMaxHealth()));
		bar.setProgress(frac);
	}

	private void updateBar(BossContext cx, LivingEntity entity) {
		if (bar == null) {
			if (phaseData != null && phaseData.color != null) createOrUpdateBar(cx, entity);
			return;
		}
		if (phaseData != null && phaseData.color == null) {
			removeBar();
			return;
		}
		float frac = entity.getMaxHealth() <= 0 ? 0 : Math.max(0, Math.min(1, entity.getHealth() / entity.getMaxHealth()));
		bar.setProgress(frac);
		pollIn--;
		if (pollIn > 0) return;
		pollIn = 10;
		Set<UUID> want = new HashSet<>();
		for (ServerPlayer sp : cx.level().players()) {
			if (sp.distanceToSqr(entity) <= 64.0 * 64.0) {
				want.add(sp.getUUID());
				if (barPlayers.add(sp.getUUID())) bar.addPlayer(sp);
			}
		}
		for (UUID id : new ArrayList<>(barPlayers)) {
			if (!want.contains(id)) {
				barPlayers.remove(id);
				for (ServerPlayer sp : cx.level().players()) if (sp.getUUID().equals(id)) bar.removePlayer(sp);
			}
		}
	}

	private void applyAttributes(LivingEntity entity, Values v) {
		double armorValue = v.ranged("boss.base_armor", v.ranged("body.base_armor", profile.baseArmor, 0.0, 60.0), 0, 60);
		double toughness = v.ranged("boss.base_toughness", v.ranged("body.base_toughness", profile.baseToughness, 0.0, 40.0), 0, 40);
		double knockback = v.ranged("boss.knockback_resistance", v.ranged("body.knockback_resistance", profile.knockback, 0.0, 1.0), 0, 1);
		double melee = v.ranged("body.melee_damage", v.ranged("boss.melee_damage", profile.meleeDamage, 0.0, 200.0), 0, 200);
		double[] hide = HealthTracker.bossHide(profile.name, armorValue, toughness);
		setBase(entity, Attributes.ARMOR, hide[0]);
		setBase(entity, Attributes.ARMOR_TOUGHNESS, hide[1]);
		setBase(entity, Attributes.KNOCKBACK_RESISTANCE, knockback);
		setBase(entity, Attributes.ATTACK_DAMAGE, melee);
		if (profile.fireResistant) {
			entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, Integer.MAX_VALUE, 0, false, false, false));
		}
		if (profile.kind.endsWith(":guardian") || profile.kind.endsWith(":elder_guardian")) {
			entity.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false, false));
		}
	}

	private void updateWatcher(BossContext cx, LivingEntity entity) {
		boolean seen = false;
		Vec3 eye = entity.getEyePosition();
		for (ServerPlayer sp : cx.level().players()) {
			if (sp.isCreative() || sp.isSpectator() || !sp.isAlive()) continue;
			if (sp.distanceToSqr(entity) > 24 * 24) continue;
			Vec3 to = eye.subtract(sp.getEyePosition());
			double len = to.length();
			if (len < 0.1) continue;
			Vec3 look = sp.getViewVector(1.0f);
			if (look.dot(to.scale(1.0 / len)) > Math.cos(Math.toRadians(25)) && entity.hasLineOfSight(sp)) {
				seen = true;
				break;
			}
		}
		watched = seen;
		if (seen) entity.removeEffect(MobEffects.RESISTANCE);
		else entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 1, false, false, false));
	}

	private void suppressCreeper(LivingEntity entity) {
		if (entity instanceof net.minecraft.world.entity.monster.Creeper creeper) creeper.setSwellDir(-1);
	}

	private void setAi(Mob mob, boolean paused) {
		if (paused) {
			if (!mob.isNoAi()) {
				mob.setNoAi(true);
				pausedByUs = true;
			}
		} else {
			if (pausedByUs || mob.isNoAi()) {
				mob.setNoAi(false);
				pausedByUs = false;
			}
		}
	}

	private void steerIdle(BossContext cx, LivingEntity entity, LivingEntity target) {
		if (target == null || !target.isAlive() || !(entity instanceof Mob mob)) return;
		Vec3 pos = entity.position();
		Vec3 tp = target.position();
		double dist = ProfileFx.dist2D(pos, tp);
		if (dist < 2.6) return;
		if (profile.defuse) setAi(mob, true);
		Vec3 dir = ProfileFx.flatDir(pos, tp);
		boolean flying = profile.kind.equals("minecraft:ghast") || profile.kind.equals("minecraft:phantom")
			|| profile.kind.equals("minecraft:breeze") || profile.kind.equals("minecraft:vex");
		if (flying) {
			Vec3 full = target.getEyePosition().subtract(entity.getEyePosition());
			double len = full.length();
			if (len > 0.1) {
				Vec3 n = full.scale(1.0 / len);
				entity.setDeltaMovement(n.x * 0.18, n.y * 0.12, n.z * 0.18);
			}
		} else if (entity.onGround() || profile.defuse) {
			double speed = profile.defuse ? 0.16 : 0.22;
			entity.setDeltaMovement(dir.x * speed, entity.getDeltaMovement().y, dir.z * speed);
		}
	}

	private void face(LivingEntity entity, LivingEntity target) {
		Vec3 d = target.position().subtract(entity.position());
		float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
		entity.setYRot(yaw);
		entity.setYHeadRot(yaw);
		entity.setYBodyRot(yaw);
	}

	private static double baseOf(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr) {
		AttributeInstance inst = entity.getAttribute(attr);
		return inst == null ? 0 : inst.getBaseValue();
	}

	private static void setBase(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
		AttributeInstance inst = entity.getAttribute(attr);
		if (inst != null) inst.setBaseValue(value);
	}

	private static void restoreAttribute(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attr, double value) {
		AttributeInstance inst = entity.getAttribute(attr);
		if (inst != null) inst.setBaseValue(value);
	}


	private boolean kitHoldsFacing() {
		return kit != null && kitCx != null && kit.holdsFacing(kitHost);
	}

	private int phasesCount() {
		return Math.max(1, profile.phases.size());
	}
}
