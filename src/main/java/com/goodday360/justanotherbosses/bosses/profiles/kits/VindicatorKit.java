package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The Last Vindicator (rust/src/bosses/vindicator): List/execution, cleave, mark, axe, stance, sentence. */
public final class VindicatorKit implements Kit {
	static final double REACH = 30.0;
	static final int AIM_RGB = 0x8E1B1B;
	static final int LOCKED_RGB = 0xFFE7C2;
	static final int GLOW = 0xB01818;
	static final int LOCK = 7;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.3f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.6f);
	static final KitCore.Blast DROP_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:cobweb", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.ambient", 0.6f, 4.0f),
		KitCore.hit(2, "block.bell.resonate", 0.55f, 4.0f),
		KitCore.roll(6, "item.armor.equip_iron", 0.65f, 2.0f, 3, 4, 0.05f));
	static final KitCore.Note[] TURN_SCORE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.celebrate", 0.55f, 4.0f),
		KitCore.hit(0, "item.goat_horn.sound.0", 0.55f, 4.0f),
		KitCore.roll(3, "block.anvil.land", 0.6f, 2.5f, 3, 7, 0.07f),
		KitCore.roll(14, "entity.vindicator.ambient", 0.6f, 3.0f, 3, 8, -0.04f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.vindicator.death", 0.6f, 4.0f),
		KitCore.hit(1, "block.anvil.land", 0.5f, 3.0f),
		KitCore.roll(4, "item.armor.equip_iron", 0.6f, 2.0f, 3, 6, -0.06f));
	static final KitCore.Note[] MARK_CUE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.celebrate", 0.6f, 3.5f),
		KitCore.hit(0, "item.book.page_turn", 0.5f, 2.0f),
		KitCore.hit(4, "block.bell.resonate", 0.55f, 3.5f),
		KitCore.roll(8, "item.armor.equip_iron", 0.7f, 1.2f, 2, 6, 0.05f));
	static final KitCore.Note[] BRAND = KitCore.score(
		KitCore.hit(0, "block.bell.use", 0.5f, 4.0f),
		KitCore.hit(0, "entity.vindicator.ambient", 0.55f, 3.5f),
		KitCore.roll(3, "block.amethyst_block.chime", 0.7f, 2.0f, 3, 4, 0.08f));
	static final KitCore.Note[] CLEAVE_CUE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.ambient", 0.6f, 3.5f),
		KitCore.hit(0, "block.anvil.place", 0.6f, 2.5f),
		KitCore.roll(4, "item.armor.equip_iron", 0.7f, 1.5f, 2, 6, 0.06f));
	static final KitCore.Note[] CUT = KitCore.score(
		KitCore.hit(0, "entity.vindicator.attack", 0.6f, 2.5f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.65f, 2.5f));
	static final KitCore.Note[] VERDICT_RAISE = KitCore.score(
		KitCore.hit(0, "block.bell.resonate", 0.5f, 4.0f),
		KitCore.roll(2, "item.trident.riptide_1", 0.6f, 2.0f, 4, 6, 0.1f),
		KitCore.hit(10, "item.goat_horn.sound.0", 0.5f, 4.0f));
	static final KitCore.Note[] VERDICT_DROP = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.5f, 4.0f),
		KitCore.hit(0, "entity.vindicator.celebrate", 0.5f, 3.5f),
		KitCore.roll(2, "block.stone.break", 0.6f, 2.0f, 3, 3, -0.05f));
	static final KitCore.Note[] STUCK = KitCore.score(
		KitCore.hit(0, "block.anvil.land", 0.5f, 2.5f),
		KitCore.hit(1, "item.trident.hit_ground", 0.5f, 2.0f));
	static final KitCore.Note[] REBOUND = KitCore.score(
		KitCore.hit(0, "item.shield.block", 1.0f, 2.5f),
		KitCore.hit(0, "block.anvil.use", 0.6f, 2.0f));
	static final KitCore.Note[] AXE_CUE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "item.trident.throw", 0.6f, 3.0f),
		KitCore.roll(3, "block.chain.break", 0.8f, 1.5f, 2, 4, 0.06f));
	static final KitCore.Note[] AXE_RELEASE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.attack", 0.65f, 3.0f),
		KitCore.hit(0, "item.trident.throw", 0.75f, 3.0f));
	static final KitCore.Note[] AXE_BOUNCE = KitCore.score(
		KitCore.hit(0, "block.anvil.land", 0.6f, 2.5f),
		KitCore.hit(0, "item.trident.hit_ground", 0.55f, 2.0f));
	static final KitCore.Note[] AXE_CATCH = KitCore.score(
		KitCore.hit(0, "item.armor.equip_iron", 0.8f, 2.0f),
		KitCore.hit(0, "entity.player.attack.sweep", 0.9f, 1.5f));
	static final KitCore.Note[] STANCE_CUE = KitCore.score(
		KitCore.hit(0, "entity.vindicator.ambient", 0.55f, 3.5f),
		KitCore.hit(0, "block.bell.resonate", 0.6f, 3.5f),
		KitCore.roll(4, "item.armor.equip_iron", 0.65f, 1.8f, 3, 5, 0.05f),
		KitCore.roll(8, "block.anvil.place", 0.7f, 1.2f, 2, 6, 0.08f));
	static final KitCore.Note[] COUNTER_SNAP = KitCore.score(
		KitCore.hit(0, "item.shield.block", 1.1f, 3.0f),
		KitCore.hit(0, "entity.vindicator.celebrate", 0.7f, 3.0f));
	static final KitCore.Note[] COUNTER_CUT = KitCore.score(
		KitCore.hit(0, "entity.player.attack.sweep", 0.55f, 3.5f),
		KitCore.hit(0, "entity.vindicator.attack", 0.55f, 3.5f),
		KitCore.hit(1, "item.mace.smash_ground", 0.6f, 2.5f));
	static final KitCore.Note[] REBUKE_RAISE = KitCore.score(
		KitCore.hit(0, "item.goat_horn.sound.1", 0.55f, 4.0f),
		KitCore.roll(2, "entity.vindicator.attack", 0.7f, 2.5f, 3, 4, 0.06f));
	static final KitCore.Note[] REBUKE_CUT = KitCore.score(
		KitCore.hit(0, "item.mace.smash_ground_heavy", 0.6f, 3.5f),
		KitCore.hit(0, "entity.vindicator.attack", 0.6f, 3.0f));

	private KitCore.Prop brand;
	private boolean turned, sentenceDue, takenHit;
	private int sentencePhase = -1, listTarget = -1, listLeft, frame, lastMove = -1;
	private float lastHealth;
	private LivingEntity lastTarget;

	@Override
	public boolean variantBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		if (phase == 0) return 0.75;
		return frac > 0.5f ? 1.0 : 1.35;
	}

	@Override
	public void dress(KitHost h) {
		LivingEntity e = h.entity();
		equip(e, EquipmentSlot.HEAD, Items.IRON_HELMET, "Household Helm");
		equip(e, EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, "Household Plate");
		equip(e, EquipmentSlot.LEGS, Items.IRON_LEGGINGS, "Household Greaves");
		equip(e, EquipmentSlot.FEET, Items.IRON_BOOTS, "Household Boots");
		equip(e, EquipmentSlot.MAINHAND, Items.IRON_AXE, "The Verdict");
	}

	private static void equip(LivingEntity e, EquipmentSlot slot, Item item, String name) {
		ItemStack stack = new ItemStack(item);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		e.setItemSlot(slot, stack);
	}

	static double bulk(KitHost h) {
		return Math.max(0.6, Math.min(4.0, h.entity().getBbHeight() / 1.95));
	}

	static void danger(KitHost h, List<Vec3> pts, boolean locked) {
		KitCore.draw(h, locked ? LOCKED : AIM, pts, true);
	}

	static List<Vec3> arcPoints(Vec3 center, double[] dir, double radius, double halfAngle) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.wedge(g, dir, radius, halfAngle * 2.0, 30));
		pts.addAll(KitCore.arc(g, radius * 0.58, dir, halfAngle * 2.0, 12));
		return pts;
	}

	static List<Vec3> lanePoints(Vec3 center, double[] dir, double length, double half) {
		Vec3 from = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.strip(from, dir, length, half, 10, 3));
		Vec3 mid = KitCore.ahead(from, dir, length * 0.5);
		Vec3 side = new Vec3(-dir[1] * half, 0.0, dir[0] * half);
		pts.addAll(KitCore.line(mid.add(side), mid.subtract(side), 5));
		return pts;
	}

	static List<Vec3> discPoints(Vec3 center, double radius) {
		Vec3 g = KitCore.up(center, 0.12);
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, 30, 0.0));
		pts.addAll(KitCore.ring(g, radius * 0.55, 16, 0.0));
		return pts;
	}

	static boolean[] arcHit(KitHost h, Vec3 center, double[] dir, double radius, double halfAngle, double height, KitCore.Blow blow) {
		double cos = Math.cos(halfAngle);
		boolean landed = false, blocked = false;
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			Vec3 at = e.position();
			double[] to = KitCore.flatDir(center, at);
			if (to[0] * dir[0] + to[1] * dir[1] < cos) continue;
			boolean guard = KitCore.shieldBlocks(e, center);
			boolean took = KitCore.land(h, e, center, blow);
			if (guard) blocked = true;
			if (took) { landed = true; hitSparks(h, at); }
		}
		return new boolean[] {landed, blocked};
	}

	static boolean[] discHit(KitHost h, Vec3 center, double radius, double height, KitCore.Blow blow) {
		boolean landed = false, blocked = false;
		for (LivingEntity e : KitCore.within(h, center, radius, height)) {
			boolean guard = KitCore.shieldBlocks(e, center);
			boolean took = KitCore.land(h, e, center, blow);
			if (guard) blocked = true;
			if (took) { landed = true; hitSparks(h, e.position()); }
		}
		return new boolean[] {landed, blocked};
	}

	static boolean[] laneHit(KitHost h, Vec3 from, double[] dir, double length, double half, double height, KitCore.Blow blow) {
		Vec3 mid = KitCore.ahead(from, dir, length / 2.0);
		boolean landed = false, blocked = false;
		for (LivingEntity e : KitCore.within(h, mid, length / 2.0 + half, height)) {
			Vec3 at = e.position();
			if (!KitCore.onLane(from, dir, length, half, at) || at.y < from.y - 1.0 || at.y > from.y + height) continue;
			boolean guard = KitCore.shieldBlocks(e, from);
			boolean took = KitCore.land(h, e, from, blow);
			if (guard) blocked = true;
			if (took) { landed = true; hitSparks(h, at); }
		}
		return new boolean[] {landed, blocked};
	}

	static void hitSparks(KitHost h, Vec3 at) {
		Vec3 mid = KitCore.up(at, 1.1);
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.35, 0.45, 0.35).speed(0.25).count(8), mid, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:sweep_attack").spread(0.3, 0.2, 0.3).speed(0.1).count(1), mid, true);
	}

	@Override
	public void enter(KitHost h, int phase) {
		Vec3 at = h.entity().position();
		Vec3 eyes = h.entity().getEyePosition();
		KitCore.stage(h, KitCore.scoreEffect(eyes, ARRIVE));
		KitCore.stage(h, new KitCore.Shockwave(at, 6.5, 14, AIM));
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(1.0, 1.4, 1.0).speed(0.1).count(24), eyes, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.8, 1.2, 0.8).speed(0.05).count(14), eyes, true);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enraged, boolean attacking) {
		frame++;
		float health = h.entity().getHealth();
		if (lastHealth > 0 && health < lastHealth - 0.001f) takenHit = true;
		lastHealth = health;
		if (!turned && phase > 0) {
			turned = true;
			Vec3 at = h.entity().position();
			KitCore.stage(h, KitCore.scoreEffect(at, TURN_SCORE));
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(at, 0.8), 5.0, 4.0, 34, 6, true, AIM));
			KitCore.stage(h, new KitCore.Shockwave(at, 8.0, 16, LOCKED));
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.8, 1.2, 0.8).speed(0.1).count(26),
				KitCore.up(at, 1.6), true);
		}
		float frac = h.entity().getMaxHealth() <= 0 ? 1 : health / h.entity().getMaxHealth();
		if (sentencePhase != phase && frac <= 0.62f) sentenceDue = true;
		LivingEntity named = null;
		if (listTarget >= 0) {
			Entity e = h.level().getEntity(listTarget);
			if (e instanceof LivingEntity le && le.isAlive()) {
				Vec3 at = le.position();
				double dist = at.distanceTo(h.entity().position());
				if (listLeft > 1 && dist <= REACH * 1.6) {
					listLeft--;
					named = le;
				} else listTarget = -1;
			} else listTarget = -1;
		}
		if (named != null) brandTick(h, named);
		else if (brand != null) {
			brand.remove(h);
			brand = null;
		}
	}

	private void brandTick(KitHost h, LivingEntity target) {
		Vec3 at = target.position();
		Vec3 head = new Vec3(at.x, at.y + target.getBbHeight() + 0.35, at.z);
		if (brand == null) {
			KitCore.Pose pose = KitCore.Pose.sized(1.4f)
				.turned(KitCore.quat(0.0f, 1.0f, 0.0f, frame * 0.1f));
			brand = KitCore.spawnItem(h, "minecraft:name_tag", head, 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(3));
		}
		if (frame % 2 == 0) {
			if (brand != null) {
				double bob = Math.sin(frame * 0.14) * 0.08;
				brand.glide(h, KitCore.up(head, bob));
			}
			KitCore.draw(h, AIM, KitCore.ring(KitCore.up(at, 0.12), 1.1, 14, frame * 0.08), true);
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 center = KitCore.up(at, 1.8);
		KitCore.stage(h, KitCore.scoreEffect(center, DEATH));
		KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(1.2, 1.4, 1.2).speed(0.12).count(30), center, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(1.0, 1.2, 1.0).speed(0.06).count(18), center, true);
	}

	@Override
	public void clean(KitHost h) {
		if (brand != null) {
			brand.remove(h);
			brand = null;
		}
		listTarget = -1;
		listLeft = 0;
		takenHit = false;
		turned = false;
		sentenceDue = false;
		sentencePhase = -1;
		lastHealth = 0;
		lastMove = -1;
		frame = 0;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enraged, float frac) {
		if (sentenceDue) {
			sentenceDue = false;
			sentencePhase = phase;
			lastMove = 5;
			KitAttack s = Sentence.start(h, h.rng());
			if (s != null) return s;
		}
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		LivingEntity named = null;
		if (listTarget >= 0) {
			Entity e = h.level().getEntity(listTarget);
			if (e instanceof LivingEntity le && le.isAlive()
					&& le.position().distanceTo(h.entity().position()) <= REACH) named = le;
			else listTarget = -1;
		}
		if (named != null) {
			lastMove = 0;
			KitAttack a = VerdictCleave.start(this, h, h.rng(), named, true);
			if (a != null) { lastTarget = target; return a; }
		}
		boolean low = phase > 0;
		int[] idx = phase > 0 && low ? new int[] {0, 1, 2, 3} : new int[] {0, 1, 2};
		double[] weights = low ? new double[] {1.0, 1.35, 0.9, 1.15} : new double[] {1.0, 1.35, 0.9};
		for (int i = 0; i < idx.length; i++) if (idx[i] == lastMove) weights[i] *= 0.35;
		double total = 0;
		for (double w : weights) total += w;
		double roll = h.rng().unit() * total;
		int choice = idx[idx.length - 1];
		for (int i = 0; i < idx.length; i++) {
			roll -= weights[i];
			if (roll < 0) { choice = idx[i]; break; }
		}
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (choice) {
			case 1 -> NamedMark.start(this, h, h.rng(), focus);
			case 2 -> AxeThrow.start(this, h, h.rng(), focus);
			case 3 -> Stance.start(this, h, h.rng(), focus);
			default -> VerdictCleave.start(this, h, h.rng(), focus, false);
		};
		if (attack == null && choice == 1) {
			choice = 0;
			attack = VerdictCleave.start(this, h, h.rng(), focus, false);
		}
		lastTarget = target;
		if (attack != null) lastMove = choice;
		return attack;
	}

	static final class NamedMark implements KitAttack {
		final VindicatorKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity target;
		KitCore.Prop prop;
		double k;
		int left, listTicks, tick;

		private NamedMark(VindicatorKit kit) { this.kit = kit; }

		static NamedMark start(VindicatorKit kit, KitHost h, Rng rng, LivingEntity target) {
			if (target == null || !target.isAlive()) return null;
			NamedMark a = new NamedMark(kit);
			a.target = target;
			a.k = bulk(h);
			Vec3 me = h.entity().position();
			a.left = KitCore.windup(rng, 18, 6, 0.25);
			a.listTicks = (int) Math.round(h.values().ranged("named_mark.list_seconds", 14.0, 3.0, 60.0) * 20.0);
			KitCore.Pose pose = KitCore.Pose.sized((float) (0.9 * a.k))
				.turned(KitCore.quat(0.0f, 1.0f, 0.0f, 0.7f));
			a.prop = KitCore.spawnItem(h, "minecraft:iron_axe", KitCore.up(me, 2.0 * a.k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(3));
			a.voices.play(KitCore.up(me, 1.6 * a.k), MARK_CUE);
			return a;
		}

		void finish(KitHost h) {
			kit.listTarget = target.getId();
			kit.listLeft = listTicks;
			Vec3 at = target.position();
			Vec3 chest = KitCore.up(at, 1.0);
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", GLOW), chest, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.5, 0.8, 0.5).speed(0.08).count(14), chest, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:soul").spread(0.3, 0.6, 0.3).speed(0.02).count(10), chest, true);
			voices.play(at, BRAND);
			if (target instanceof ServerPlayer player) {
				player.sendSystemMessage(Component.literal("Your name is on the List.").withStyle(ChatFormatting.DARK_RED));
				BossUtil.actionBar(player, "On the List - the execution is coming.", "dark_red");
			}
			if (prop != null) { prop.remove(h); prop = null; }
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			if (!target.isAlive()) return true;
			Vec3 tp = target.position();
			Vec3 me = h.entity().position();
			boolean locked = left <= LOCK;
			Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(tp, 0.6), 2.0, 6.0);
			if (g == null) g = tp;
			g = KitCore.up(g, 0.12);
			int n = 15;
			List<Vec3> pts = new ArrayList<>(KitCore.ring(g, 1.5, n, 0.0));
			pts.addAll(KitCore.ring(g, 0.35, 6, tick * 0.2));
			danger(h, pts, locked);
			if (prop != null) {
				double[] dir = KitCore.flatDir(me, tp);
				float yaw = KitCore.yawOf(dir);
				Vec3 at = KitCore.up(me, 2.0 * k + Math.sin(tick * 0.08) * 0.08);
				prop.glide(h, at, yaw, 55.0f, true);
			}
			if (left == LOCK) {
				KitCore.sound(h.level(), "block.amethyst_block.chime", g, 2.0f, 0.6f);
			}
			voices.tick(h.level());
			if (left <= 1) {
				finish(h);
				return true;
			}
			left--;
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}
	}

	static final class VerdictCleave implements KitAttack {
		final VindicatorKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		KitCore.Prop prop;
		double k, sweep;
		float damage, overhead, verdict;
		boolean execution, propGrown;
		int beat, mode, left, total, kind; // kind 0 arc,1 overhead,2 verdict; mode 0 wind,1 stagger,2 leave
		double[] dir = new double[] {0.0, 1.0};

		private VerdictCleave(VindicatorKit kit) { this.kit = kit; }

		static VerdictCleave start(VindicatorKit kit, KitHost h, Rng rng, LivingEntity focus, boolean execution) {
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			Values v = h.values();
			VerdictCleave a = new VerdictCleave(kit);
			a.focus = focus;
			a.k = bulk(h);
			a.execution = execution;
			a.damage = (float) v.ranged("cleave.damage", 14.0, 0.0, 1000.0);
			a.overhead = (float) v.ranged("cleave.overhead_damage", 15.0, 0.0, 1000.0);
			a.verdict = (float) v.ranged("cleave.verdict_damage", 17.0, 0.0, 1000.0);
			a.dir = KitCore.flatDir(me, aim);
			a.left = KitCore.windup(rng, 10, 5, 0.25);
			a.total = a.left;
			a.sweep = rng.unit() < 0.5 ? 1.0 : -1.0;
			a.kind = 0;
			a.voices.play(KitCore.up(me, 1.4 * a.k), CLEAVE_CUE);
			return a;
		}

		void wind(KitHost h, int wind, int kind) {
			wind = Math.max(2, wind);
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
			dir = aim != null ? KitCore.flatDir(me, aim) : new double[] {0.0, 1.0};
			mode = 0;
			left = wind;
			total = wind;
			this.kind = kind;
		}

		void afterRegular(KitHost h, Rng rng) {
			if (beat == 1) {
				int wind = rng.unit() < 0.3 ? KitCore.windup(rng, 14, 5, 0.0) : KitCore.windup(rng, 7, 4, 0.0);
				wind(h, wind, 0);
			} else if (beat == 2) {
				if (rng.unit() < 0.3) {
					int wind = KitCore.windup(rng, 13, 5, 0.3);
					wind(h, wind, 1);
				} else { mode = 2; left = 6; }
			} else { mode = 2; left = 6; }
		}

		void spawnAxe(KitHost h) {
			Vec3 me = h.entity().position();
			KitCore.Pose pose = KitCore.Pose.sized((float) k)
				.turned(KitCore.quat(0.0f, 1.0f, 0.0f, 0.6f));
			prop = KitCore.spawnItem(h, "minecraft:iron_axe", KitCore.up(me, 2.3 * k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(3));
			propGrown = false;
		}

		void cut(KitHost h, Rng rng, Vec3 me, int kind, double[] dir) {
			double height = 3.2 * k;
			if (kind == 0) {
				double radius = 2.9 * k;
				KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(0.8, 0.3);
				arcHit(h, me, dir, radius, 1.15, height, blow);
				KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 0.9 * k), radius * 0.92, dir, sweep * 2.1,
					6, AIM, 2));
				voices.play(KitCore.up(me, 1.3 * k), CUT);
			} else if (kind == 1) {
				double len = 3.0 * k, half = 0.6 * k;
				KitCore.Blow blow = new KitCore.Blow(overhead, false).push(0.95, 0.35);
				laneHit(h, me, dir, len, half, height, blow);
				Vec3 start = KitCore.ahead(me, dir, 0.5 * k);
				Vec3 end = KitCore.ahead(me, dir, len);
				KitCore.draw(h, KitCore.Look.of("minecraft:sweep_attack").spread(0.35, 0.1, 0.35).count(2),
					KitCore.line(KitCore.up(start, 0.15), KitCore.up(end, 0.15), 12), true);
				KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(half, 0.15, half).speed(0.06).count(8),
					KitCore.up(end, 0.3), true);
				voices.play(KitCore.up(me, 1.3 * k), CUT);
			} else {
				double len = 5.0 * k, half = 0.75 * k;
				KitCore.Blow blow = new KitCore.Blow(verdict, false).push(1.3, 0.5);
				boolean[] res = laneHit(h, me, dir, len, half, height, blow);
				boolean landed = res[0], blocked = res[1];
				Vec3 start = KitCore.ahead(me, dir, 0.5 * k);
				Vec3 end = KitCore.ahead(me, dir, len);
				List<Vec3> crack = new ArrayList<>();
				int n = 18;
				for (int i = 0; i < n; i++) {
					Vec3 q = KitCore.up(start.add(end).scale(0.5), 0.12);
					double f = i / (double) (n - 1);
					Vec3 along = start.add(end.subtract(start).scale(f));
					double jitter = (rng.unit() - 0.5) * 0.5;
					crack.add(new Vec3(along.x + jitter, along.y + 0.12, along.z + rng.range(-0.25, 0.25)));
				}
				KitCore.draw(h, KitCore.Look.of("minecraft:crit").spread(0.35, 0.1, 0.35).count(2), crack, true);
				KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(half + 0.4, 0.3, half + 0.4)
					.speed(0.08).count(14), KitCore.up(end, 0.4), true);
				KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFE7C2), KitCore.up(end, 0.3), true);
				voices.play(me, VERDICT_DROP);
				if (prop != null) prop.glide(h, KitCore.up(KitCore.ahead(me, dir, 1.4 * k), 0.5 * k), 90f, 30f, true);
				kit.listTarget = -1;
				if (landed) { mode = 2; left = 10; }
				else {
					int total = blocked ? 70 : 52;
					voices.play(KitCore.up(me, 1.3 * k), blocked ? REBOUND : STUCK);
					if (prop != null) {
						KitCore.Pose pose = KitCore.Pose.sized((float) (1.5 * k))
							.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.55f));
						prop.poseDirect(h.level(), pose, 6);
					}
					mode = 1; left = total; this.total = total;
				}
				return;
			}
			beat++;
			sweep = -sweep;
			if (execution) {
				if (beat == 1) wind(h, KitCore.windup(rng, 8, 3, 0.3), 0);
				else if (beat == 2) {
					voices.play(KitCore.up(me, 1.5 * k), VERDICT_RAISE);
					spawnAxe(h);
					wind(h, KitCore.windup(rng, 19, 6, 0.35), 2);
				} else { mode = 2; left = 8; }
			} else afterRegular(h, rng);
		}

		void removeProp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			Vec3 me = h.entity().position();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				List<Vec3> pts = kind == 0 ? arcPoints(me, dir, 2.9 * k, 1.15)
					: kind == 1 ? lanePoints(me, dir, 3.0 * k, 0.6 * k)
					: lanePoints(me, dir, 5.0 * k, 0.75 * k);
				danger(h, pts, locked);
				if (kind == 2) {
					if (prop != null) prop.glide(h, KitCore.up(me, 2.3 * k));
					if (locked && !propGrown) {
						propGrown = true;
						if (prop != null) {
							KitCore.Pose pose = KitCore.Pose.sized((float) (1.45 * k))
								.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.5f));
							prop.poseDirect(h.level(), pose, 6);
						}
					}
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "block.bell.use", KitCore.up(me, 1.2 * k), 1.5f,
						kind == 2 ? 0.6f : 0.9f);
				}
				if (left <= 1) cut(h, rng, me, kind, dir);
				else left--;
			} else if (mode == 1) {
				if (left == total - 1 && total == 70) {
					KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.5, 0.4, 0.5).speed(0.15).count(10),
						KitCore.up(me, 1.0 * k), true);
				}
				if (left % 7 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.5, 0.25, 0.5).speed(0.02).count(3),
						KitCore.up(me, 0.4 * k), false);
				}
				if (left <= 1) { removeProp(h); mode = 2; left = 6; }
				else left--;
			} else {
				if (left <= 1) {
					removeProp(h);
					voices.tick(h.level());
					return true;
				}
				left--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			removeProp(h);
		}
	}

	static final class AxeThrow implements KitAttack {
		final VindicatorKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Seg { Vec3 from; double[] dir; double len; }
		LivingEntity focus;
		KitCore.Prop prop;
		List<Seg> segs = new ArrayList<>();
		double k, chestY, damage, along;
		int bounces, left, total, mode, segIndex, retLeft, tick;
		Vec3 pos, retFrom;
		final List<Integer> hitIds = new ArrayList<>();

		private AxeThrow(VindicatorKit kit) { this.kit = kit; }

		static AxeThrow start(VindicatorKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Vec3 me = h.entity().position();
			Vec3 aim = KitCore.aimAt(h, focus, REACH);
			if (aim == null) return null;
			Values v = h.values();
			AxeThrow a = new AxeThrow(kit);
			a.focus = focus;
			a.k = bulk(h);
			a.damage = (float) v.ranged("axe_throw.damage", 15.0, 0.0, 1000.0);
			a.bounces = (int) Math.round(v.ranged("axe_throw.bounces", 2.0, 0.0, 5.0));
			a.chestY = me.y + 1.15 * a.k;
			Vec3 from = new Vec3(me.x, a.chestY, me.z);
			double[] dir = KitCore.flatDir(me, aim);
			a.segs = trace(h, from, dir, 9.0 * a.k, a.bounces, a.k);
			if (a.segs.isEmpty()) return null;
			a.pos = from;
			a.left = KitCore.windup(rng, 12, 5, 0.25);
			a.total = a.left;
			KitCore.Pose pose = KitCore.Pose.sized((float) a.k)
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, -0.7f));
			a.prop = KitCore.spawnItem(h, "minecraft:iron_axe", KitCore.up(me, 1.6 * a.k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(2));
			a.voices.play(KitCore.up(me, 1.3 * a.k), AXE_CUE);
			return a;
		}

		static List<Seg> trace(KitHost h, Vec3 from, double[] dir0, double maxLen, int maxBounces, double k) {
			double step = 0.35, half = 0.28, band = 0.55 * Math.max(0.8, k);
			double y = from.y;
			List<Seg> out = new ArrayList<>();
			Vec3 pos = from, segFrom = from;
			double[] dir = dir0.clone();
			double segLen = 0.0, travelled = 0.0;
			int bounces = 0;
			while (travelled + step <= maxLen) {
				double nx = pos.x + dir[0] * step;
				double nz = pos.z + dir[1] * step;
				AABB box = new AABB(nx - half, y - band, nz - half, nx + half, y + band, nz + half);
				boolean solid = BossUtil.hasCollisions(h.level(), box);
				if (!solid) {
					pos = new Vec3(nx, y, nz);
					segLen += step;
					travelled += step;
				} else {
					if (segLen > 0.05) {
						Seg s = new Seg(); s.from = segFrom; s.dir = dir; s.len = segLen; out.add(s);
					}
					if (bounces >= maxBounces) break;
					AABB bx = new AABB(nx - half, y - band, pos.z - half, nx + half, y + band, pos.z + half);
					AABB bz = new AABB(pos.x - half, y - band, nz - half, pos.x + half, y + band, nz + half);
					boolean blockedX = BossUtil.hasCollisions(h.level(), bx);
					boolean blockedZ = BossUtil.hasCollisions(h.level(), bz);
					double fx, fz;
					if (blockedX && !blockedZ) { fx = -dir[0]; fz = dir[1]; }
					else if (!blockedX && blockedZ) { fx = dir[0]; fz = -dir[1]; }
					else { fx = -dir[0]; fz = -dir[1]; }
					dir = new double[] {fx, fz};
					bounces++;
					segFrom = pos;
					segLen = 0.0;
				}
			}
			if (segLen > 0.05) {
				Seg s = new Seg(); s.from = segFrom; s.dir = dir; s.len = segLen; out.add(s);
			}
			return out;
		}

		static Vec3 segPoint(Seg s, double d) {
			return new Vec3(s.from.x + s.dir[0] * d, s.from.y, s.from.z + s.dir[1] * d);
		}

		List<Vec3> pathPoints(KitHost h, Vec3 me, List<Seg> segs) {
			double half = 0.75 * k;
			List<Vec3> pts = new ArrayList<>();
			for (int i = 0; i < segs.size(); i++) {
				Seg s = segs.get(i);
				Vec3 ground = new Vec3(s.from.x, me.y, s.from.z);
				pts.addAll(lanePoints(ground, s.dir, s.len, half));
				if (i > 0) pts.addAll(KitCore.ring(KitCore.up(ground, 0.12), 0.7 * k, 10, 0.0));
			}
			return pts;
		}

		void cutThrough(KitHost h, Seg seg, Vec3 a, Vec3 b) {
			double radius = 0.75 * k, height = 3.0 * k;
			double len = KitCore.flatDist(a, b);
			int steps = Math.max(1, (int) Math.ceil(len / Math.max(0.2, 0.35 * k)));
			KitCore.Blow blow = new KitCore.Blow((float) damage, false).push(0.8, 0.3);
			List<LivingEntity> victims = new ArrayList<>();
			for (int i = 0; i <= steps; i++) {
				Vec3 at = a.add(b.subtract(a).scale(i / (double) steps));
				for (LivingEntity e : KitCore.within(h, at, radius, height)) {
					if (!hitIds.contains(e.getId()) && !victims.contains(e)) victims.add(e);
				}
			}
			for (LivingEntity e : victims) {
				hitIds.add(e.getId());
				KitCore.land(h, e, seg.from, blow);
				hitSparks(h, e.position());
			}
		}

		boolean flyStep(KitHost h) {
			double remaining = 0.9;
			int segIndex = this.segIndex;
			double along = this.along;
			while (remaining > 0 && segIndex < segs.size()) {
				Seg seg = segs.get(segIndex);
				double room = Math.max(0.0, seg.len - along);
				double take = Math.min(remaining, room);
				Vec3 a = segPoint(seg, along);
				Vec3 b = segPoint(seg, along + take);
				cutThrough(h, seg, a, b);
				pos = b;
				along += take;
				remaining -= take;
				if (along >= seg.len - 1e-6) {
					segIndex++;
					along = 0;
					if (segIndex < segs.size()) {
						voices.play(pos, AXE_BOUNCE);
						KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.3, 0.3).speed(0.1).count(8), pos, true);
					}
				}
			}
			this.segIndex = segIndex;
			this.along = along;
			return segIndex >= segs.size();
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Vec3 me = h.entity().position();
			Rng rng = h.rng();
			if (mode == 0) {
				boolean locked = left <= LOCK;
				if (!locked && tick % 2 == 0) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) {
						double[] dir = KitCore.flatDir(me, aim);
						Vec3 from = new Vec3(me.x, chestY, me.z);
						List<Seg> ns = trace(h, from, dir, 9.0 * k, bounces, k);
						if (!ns.isEmpty()) segs = ns;
					}
				}
				danger(h, pathPoints(h, me, segs), locked);
				if (prop != null) {
					double[] dir = segs.isEmpty() ? new double[] {0.0, 1.0} : segs.get(0).dir;
					Vec3 at = new Vec3(me.x + dir[0] * 0.9 * k, me.y + 1.6 * k, me.z + dir[1] * 0.9 * k);
					prop.glide(h, at, KitCore.yawOf(dir), 20f, true);
				}
				if (left == LOCK) {
					KitCore.sound(h.level(), "block.anvil.place", KitCore.up(me, 1.2 * k), 1.8f, 0.55f);
				}
				if (left <= 1) {
					voices.play(KitCore.up(me, 1.3 * k), AXE_RELEASE);
					pos = segs.get(0).from;
					mode = 1; segIndex = 0; along = 0.0;
				} else left--;
			} else if (mode == 1) {
				double half = 0.75 * k;
				List<Vec3> pts = new ArrayList<>();
				for (int i = segIndex; i < segs.size(); i++) {
					Seg s = segs.get(i);
					double start = i == segIndex ? along : 0.0;
					if (start >= s.len) continue;
					Vec3 from = segPoint(s, start);
					Vec3 ground = new Vec3(from.x, me.y, from.z);
					pts.addAll(lanePoints(ground, s.dir, s.len - start, half));
				}
				KitCore.draw(h, LOCKED, pts, true);
				if (prop != null && segIndex < segs.size()) {
					prop.glide(h, pos, KitCore.yawOf(segs.get(segIndex).dir), 90f, true);
				}
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.15, 0.15, 0.15).count(2), pos, true);
				if (flyStep(h)) { mode = 2; retLeft = 9; retFrom = pos; }
			} else {
				if (retLeft <= 1) {
					if (prop != null) { prop.remove(h); prop = null; }
					voices.play(KitCore.up(me, 1.2 * k), AXE_CATCH);
					voices.tick(h.level());
					return true;
				}
				double kt = 1.0 - (retLeft - 1) / 8.0;
				Vec3 hand = new Vec3(me.x, me.y + 1.3 * k, me.z);
				Vec3 at = retFrom.add(hand.subtract(retFrom).scale(KitCore.ease(kt)));
				if (prop != null) prop.glide(h, at, tick * 40.0f, 0f, true);
				retLeft--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}
	}

	static final class Stance implements KitAttack {
		final VindicatorKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		LivingEntity focus;
		KitCore.Prop prop;
		double k;
		float counter, rebuke;
		int guard, left, mode; // 0 guard,1 counterwind,2 rebukewind,3 stagger,4 recover
		double[] dir = new double[] {0.0, 1.0};

		private Stance(VindicatorKit kit) { this.kit = kit; }

		static Stance start(VindicatorKit kit, KitHost h, Rng rng, LivingEntity focus) {
			Values v = h.values();
			Stance a = new Stance(kit);
			Vec3 me = h.entity().position();
			a.focus = focus;
			a.k = bulk(h);
			Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
			if (aim != null) a.dir = KitCore.flatDir(me, aim);
			a.counter = (float) v.ranged("stance.counter_damage", 16.0, 0.0, 1000.0);
			a.rebuke = (float) v.ranged("stance.rebuke_damage", 15.0, 0.0, 1000.0);
			a.guard = (int) v.ranged("stance.guard_ticks", 40.0, 10.0, 200.0) + (int) (rng.unit() * 8.0);
			KitCore.Pose pose = KitCore.Pose.sized((float) (1.15 * a.k))
				.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.95f));
			a.prop = KitCore.spawnItem(h, "minecraft:iron_axe", KitCore.up(me, 1.85 * a.k), 0f, 0f, pose,
				KitCore.Style.glowing(GLOW).glide(3));
			a.left = a.guard;
			kit.takenHit = false;
			a.voices.play(KitCore.up(me, 1.8 * a.k), STANCE_CUE);
			return a;
		}

		void removeProp(KitHost h) {
			if (prop != null) { prop.remove(h); prop = null; }
		}

		void counterCut(KitHost h, Vec3 me) {
			double radius = 3.0 * k;
			KitCore.Blow blow = new KitCore.Blow(counter, false).push(1.2, 0.45);
			discHit(h, me, radius, 3.2 * k, blow);
			KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 0.9 * k), radius * 0.95,
				new double[] {1.0, 0.0}, KitCore.TAU * 0.97, 7, LOCKED, 2));
			KitCore.puff(h, KitCore.Look.tinted("minecraft:flash", 0xFFE7C2), KitCore.up(me, 1.2 * k), true);
			KitCore.puff(h, KitCore.Look.of("minecraft:sweep_attack").spread(radius * 0.6, 0.3, radius * 0.6)
				.speed(0.1).count(16), KitCore.up(me, 1.0), true);
			voices.play(KitCore.up(me, 1.2 * k), COUNTER_CUT);
		}

		void rebukeCut(KitHost h, Vec3 me, double[] dir) {
			double len = 3.2 * k, half = 0.65 * k;
			KitCore.Blow blow = new KitCore.Blow(rebuke, false).push(1.1, 0.4);
			laneHit(h, me, dir, len, half, 3.2 * k, blow);
			KitCore.stage(h, new KitCore.Slash(KitCore.up(me, 0.9 * k), len * 0.95, dir, 0.8, 6, LOCKED, 3));
			Vec3 end = KitCore.ahead(me, dir, len);
			KitCore.puff(h, KitCore.Look.block("minecraft:stone").spread(half, 0.15, half).speed(0.08).count(10),
				KitCore.up(end, 0.3), true);
			voices.play(KitCore.up(me, 1.2 * k), REBUKE_CUT);
			if (prop != null) {
				prop.glide(h, KitCore.up(KitCore.ahead(me, dir, 1.3 * k), 0.5 * k), 90f, 30f, true);
				KitCore.Pose pose = KitCore.Pose.sized((float) (1.5 * k))
					.turned(KitCore.quat(0.0f, 0.0f, 1.0f, 0.5f));
				prop.poseDirect(h.level(), pose, 6);
			}
		}

		@Override
		public boolean tick(KitHost h) {
			Vec3 me = h.entity().position();
			Rng rng = h.rng();
			if (mode == 0) {
				KitCore.draw(h, AIM, KitCore.ring(KitCore.up(me, 0.15), 1.5 * k, 22, left * 0.0 + (guard - left) * 0.1), true);
				if (prop != null) {
					double bob = Math.sin((guard - left) * 0.2) * 0.06;
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					double[] d = aim != null ? KitCore.flatDir(me, aim) : new double[] {0.0, 1.0};
					prop.glide(h, KitCore.up(me, 1.85 * k + bob), KitCore.yawOf(d), 0f, true);
				}
				if (kit.takenHit) {
					kit.takenHit = false;
					voices.play(KitCore.up(me, 1.5 * k), COUNTER_SNAP);
					mode = 1; left = LOCK + 2;
				} else if (left <= 1) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					dir = aim != null ? KitCore.flatDir(me, aim) : new double[] {0.0, 1.0};
					voices.play(KitCore.up(me, 1.5 * k), REBUKE_RAISE);
					left = KitCore.windup(rng, 9, 4, 0.2);
					mode = 2;
				} else {
					if (left % 12 == 0) {
						KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.4, 0.3, 0.4).count(2),
							KitCore.up(me, 1.9 * k), false);
						KitCore.sound(h.level(), "block.bell.resonate", KitCore.up(me, 1.9 * k), 0.9f, 1.4f);
					}
					left--;
				}
			} else if (mode == 1) {
				double radius = 3.0 * k;
				danger(h, discPoints(me, radius), left <= LOCK);
				if (left == LOCK) KitCore.sound(h.level(), "block.anvil.place", KitCore.up(me, 1.0 * k), 2.0f, 0.5f);
				if (left <= 1) { counterCut(h, me); mode = 4; left = 14; }
				else left--;
			} else if (mode == 2) {
				if (left > LOCK) {
					Vec3 aim = KitCore.aimAt(h, focus, REACH * 1.5);
					if (aim != null) dir = KitCore.flatDir(me, aim);
				}
				danger(h, lanePoints(me, dir, 3.2 * k, 0.65 * k), left <= LOCK);
				if (left == LOCK) KitCore.sound(h.level(), "block.bell.use", KitCore.up(me, 1.2 * k), 1.5f, 0.6f);
				if (left <= 1) {
					rebukeCut(h, me, dir);
					voices.play(KitCore.up(me, 1.2 * k), STUCK);
					mode = 3; left = 38;
				} else left--;
			} else if (mode == 3) {
				if (left % 8 == 0) {
					KitCore.puff(h, KitCore.Look.of("minecraft:smoke").spread(0.6, 0.25, 0.6).speed(0.02).count(3),
						KitCore.up(me, 0.4 * k), false);
				}
				if (left <= 1) { removeProp(h); voices.tick(h.level()); return true; }
				left--;
			} else {
				if (left <= 1) { removeProp(h); voices.tick(h.level()); return true; }
				left--;
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			removeProp(h);
		}
	}

	static final class Sentence implements KitAttack {
		static final class Writ {
			Vec3 at;
			KitCore.Prop prop;
			int hitbox = -1;
			boolean broken;
		}
		final List<Writ> writs = new ArrayList<>();
		int reel = -1, frame;

		static Sentence start(KitHost h, Rng rng) {
			Vec3 boss = h.entity().position();
			Sentence a = new Sentence();
			double turn = rng.unit();
			for (int i = 0; i < 3; i++) {
				double ang = turn + i / 3.0 * KitCore.TAU;
				Vec3 foot = new Vec3(boss.x + Math.cos(ang) * 4.3, boss.y, boss.z + Math.sin(ang) * 4.3);
				Vec3 at = KitCore.up(foot, 1.35);
				Writ w = new Writ();
				w.at = at;
				KitCore.Pose pose = KitCore.Pose.sized(1.25f)
					.turned(KitCore.quat(0.0f, 1.0f, 0.0f, (float) ang));
				w.prop = KitCore.spawnItem(h, "minecraft:paper", at, 0f, 0f, pose,
					KitCore.Style.glowing(0xA84030).glide(4));
				Entity e = spawnHitbox(h, KitCore.up(at, -0.5), 1.0f, 1.0f);
				w.hitbox = e == null ? -1 : e.getId();
				if (w.hitbox >= 0) Strikes.watch(w.hitbox);
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.3, 0.5, 0.3).speed(0.04).count(10), at, true);
				a.writs.add(w);
			}
			KitCore.sound(h.level(), "block.bell.resonate", KitCore.up(boss, 1.6), 4.0f, 0.6f);
			KitCore.stage(h, new KitCore.Shockwave(KitCore.up(boss, 0.06), 6.0, 20, AIM));
			return a;
		}

		static Entity spawnHitbox(KitHost h, Vec3 at, float width, float height) {
			CompoundTag nbt = new CompoundTag();
			nbt.putFloat("width", width);
			nbt.putFloat("height", height);
			nbt.putByte("response", (byte) 1);
			ListTag tags = new ListTag();
			tags.add(StringTag.valueOf(Fx.FX_TAG));
			nbt.put("Tags", tags);
			return Fx.summonHelper(h.level(), "minecraft:interaction", at, nbt);
		}

		boolean intact() {
			for (Writ w : writs) if (!w.broken) return true;
			return false;
		}

		void dropWrit(KitHost h, Writ w) {
			if (w.prop != null) { w.prop.remove(h); w.prop = null; }
			if (w.hitbox >= 0) {
				Strikes.forget(w.hitbox);
				Entity e = h.level().getEntity(w.hitbox);
				if (e != null) Fx.discardHelper(h.level(), e);
				w.hitbox = -1;
			}
			w.broken = true;
		}

		void clearAll(KitHost h) {
			for (Writ w : writs) if (!w.broken) dropWrit(h, w);
		}

		@Override
		public boolean shields() {
			return reel < 0 && intact();
		}

		@Override
		public boolean tick(KitHost h) {
			frame++;
			if (reel >= 0) {
				reel--;
				if (reel <= 0) return true;
				if (frame % 4 == 0) {
					KitCore.puff(h, KitCore.Look.dust(0xFFE2C8, 1.4f).spread(0.7, 0.9, 0.7).speed(0.05).count(5),
						KitCore.up(h.entity().position(), 1.8), true);
				}
				return false;
			}
			for (Writ w : writs) {
				if (w.broken || w.hitbox < 0) continue;
				if (!Strikes.take(w.hitbox)) continue;
				dropWrit(h, w);
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(0.7, 0.8, 0.7).speed(0.1).count(16), w.at, true);
				KitCore.puff(h, KitCore.Look.dust(0xFFE2C8, 1.5f).spread(0.7, 0.8, 0.7).count(14), w.at, true);
				KitCore.sound(h.level(), "block.bell.resonate", w.at, 3.5f, 1.25f);
			}
			if (!intact()) {
				reel = 64;
				Vec3 at = h.entity().position();
				KitCore.sound(h.level(), "block.anvil.land", KitCore.up(at, 1.4), 4.5f, 0.55f);
				KitCore.puff(h, KitCore.Look.dust(0xA84030, 1.6f).spread(1.2, 1.4, 1.2).speed(0.1).count(26),
					KitCore.up(at, 1.6), true);
				return false;
			}
			if (frame >= 320) {
				clearAll(h);
				reel = 15;
				Vec3 at = h.entity().position();
				KitCore.Blow blow = new KitCore.Blow(9.0f, true);
				boolean[] res = discHit(h, at, 8.0, 4.0, blow);
				float max = h.entity().getMaxHealth();
				h.entity().heal(max * 0.12f);
				KitCore.applyEffect(h.entity(), "minecraft:speed", 120, 1);
				Vec3 burst = KitCore.up(at, 1.4);
				KitCore.puff(h, KitCore.Look.of("minecraft:crit").spread(1.3, 1.3, 1.3).speed(0.16).count(36), burst, true);
				KitCore.puff(h, KitCore.Look.dust(0xFFE2C8, 1.7f).spread(1.4, 1.3, 1.4).count(32), burst, true);
				KitCore.puff(h, KitCore.Look.dust(0xA84030, 1.6f).spread(1.4, 1.3, 1.4).count(28), burst, true);
				KitCore.stage(h, new KitCore.Shockwave(KitCore.up(at, 0.1), 8.0, 22, KitCore.Look.dust(0xFFE2C8, 1.5f)));
				KitCore.sound(h.level(), "entity.vindicator.celebrate", burst, 4.5f, 0.7f);
				if (res[0]) KitCore.sound(h.level(), "block.anvil.land", burst, 4.0f, 0.6f);
				return false;
			}
			Vec3 boss = h.entity().position();
			if (frame + 30 >= 320 && frame % 5 == 0) {
				double k = (320 - frame) / 30.0;
				KitCore.draw(h, KitCore.Look.dust(0xFFE2C8, 1.5f),
					KitCore.ring(KitCore.up(boss, 0.12), 8.0 * k, 36, frame * 0.12), true);
				KitCore.sound(h.level(), "block.bell.resonate", KitCore.up(boss, 1.5), 3.0f, 0.9f);
			}
			KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.2f),
				KitCore.ring(KitCore.up(boss, 0.06), 4.3, 24, frame * 0.04), true);
			for (Writ w : writs) {
				if (w.broken) continue;
				if (frame % 2 == 0 && w.prop != null) {
					double bob = Math.sin(frame * 0.16 + w.at.x) * 0.08;
					w.prop.glide(h, KitCore.up(w.at, bob), frame * 8.0f, 0f, true);
					KitCore.draw(h, KitCore.Look.dust(0xA84030, 1.3f),
						KitCore.ring(KitCore.up(w.at, -1.35 + 0.12), 1.05, 16, frame * 0.06), true);
				}
			}
			if (frame % 20 == 0) {
				KitCore.sound(h.level(), "block.bell.resonate", boss, 2.5f, 0.45f);
			}
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			clearAll(h);
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.vindicatorPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.vindicatorRite();
	}
}
