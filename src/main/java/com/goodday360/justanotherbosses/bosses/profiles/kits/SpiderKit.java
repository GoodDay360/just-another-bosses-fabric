package com.goodday360.justanotherbosses.bosses.profiles.kits;

import com.goodday360.justanotherbosses.bosses.profiles.ProfileConfig.Values;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Phases;
import com.goodday360.justanotherbosses.core.Rng;
import com.goodday360.justanotherbosses.core.Strikes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The Silk Widow (rust/src/bosses/spider): web anchors/bridges and five silk moves. */
public final class SpiderKit implements Kit {
	static final double REACH = 42.0;
	static final int AIM_RGB = 0xCFE8DC;
	static final int LOCKED_RGB = 0x9CFF7A;
	static final int LOCK = 7;
	static final int STRAND_HEIGHT = 5;
	static final double RING_RADIUS = 7.5;
	static final double STRAND_LIFT = 4.6;
	static final KitCore.Look AIM = KitCore.Look.dust(AIM_RGB, 1.5f);
	static final KitCore.Look LOCKED = KitCore.Look.dust(LOCKED_RGB, 1.9f);
	static final KitCore.Palette PALETTE = new KitCore.Palette(AIM, LOCKED, LOCK);
	static final KitCore.Blast TURN_BLAST = new KitCore.Blast(4.5f, "minecraft:explosion_emitter",
		"minecraft:entity.spider.hiss", new Object[] {"minecraft:poof", 5}, new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast DEATH_BLAST = new KitCore.Blast(3.5f, "minecraft:explosion",
		"minecraft:block.cobweb.break", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:large_smoke", 2});
	static final KitCore.Blast DROP_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion",
		"minecraft:item.mace.smash_ground", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast SNARE_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.cobweb.place", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast LASH_BLAST = new KitCore.Blast(3.0f, "minecraft:explosion",
		"minecraft:block.cobweb.place", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast HATCH_BLAST = new KitCore.Blast(2.4f, "minecraft:explosion",
		"minecraft:entity.spider.death", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:cobweb", 2});
	static final KitCore.Blast SNAP_BLAST = new KitCore.Blast(4.0f, "minecraft:explosion_emitter",
		"minecraft:block.cobweb.break", new Object[] {"minecraft:poof", 4}, new Object[] {"minecraft:cobweb", 2});

	static final KitCore.Note[] ARRIVE = KitCore.score(
		KitCore.hit(0, "entity.spider.ambient", 0.5f, 4.5f),
		KitCore.hit(0, "block.cobweb.place", 0.55f, 4.0f),
		KitCore.roll(4, "entity.spider.step", 0.5f, 3.0f, 5, 3, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 4.0f));
	static final KitCore.Note[] TURN = KitCore.score(
		KitCore.hit(0, "entity.spider.hurt", 0.5f, 5.0f),
		KitCore.hit(0, "entity.spider.death", 0.8f, 4.0f),
		KitCore.roll(0, "block.cobweb.place", 0.55f, 3.5f, 6, 3, 0.08f),
		KitCore.hit(20, "item.goat_horn.sound.7", 0.5f, 5.0f),
		KitCore.hit(24, "entity.generic.explode", 0.6f, 4.0f));
	static final KitCore.Note[] DEATH = KitCore.score(
		KitCore.hit(0, "entity.spider.death", 0.5f, 5.0f),
		KitCore.hit(0, "block.cobweb.break", 0.55f, 4.5f),
		KitCore.roll(2, "entity.spider.step", 0.5f, 3.5f, 4, 3, -0.03f),
		KitCore.hit(20, "item.goat_horn.sound.3", 0.6f, 4.0f));
	static final KitCore.Note[] CLIMB = KitCore.score(
		KitCore.hit(0, "entity.spider.hiss", 0.55f, 4.0f),
		KitCore.roll(0, "entity.spider.step", 0.5f, 3.0f, 5, 3, 0.08f),
		KitCore.roll(4, "block.cobweb.place", 0.65f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(14, "item.goat_horn.sound.2", 0.55f, 3.5f));
	static final KitCore.Note[] WALK = KitCore.score(
		KitCore.hit(0, "entity.spider.ambient", 0.6f, 3.5f),
		KitCore.roll(4, "entity.spider.step", 0.55f, 3.0f, 4, 6, 0.05f));
	static final KitCore.Note[] FALL = KitCore.score(
		KitCore.hit(0, "block.cobweb.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.spider.hurt", 0.5f, 4.5f),
		KitCore.hit(1, "block.stone.place", 0.6f, 4.0f),
		KitCore.hit(2, "item.mace.smash_ground", 0.6f, 4.0f));
	static final KitCore.Note[] DROP = KitCore.score(
		KitCore.hit(0, "entity.spider.hiss", 0.5f, 5.0f),
		KitCore.hit(0, "entity.arrow.shoot", 0.6f, 4.0f),
		KitCore.hit(1, "block.cobweb.break", 0.5f, 4.0f),
		KitCore.hit(2, "item.mace.smash_ground", 0.6f, 4.0f));
	static final KitCore.Note[] SNARE_SPIT = KitCore.score(
		KitCore.hit(0, "entity.spider.hiss", 0.6f, 4.0f),
		KitCore.hit(0, "block.cobweb.place", 0.85f, 3.0f),
		KitCore.roll(4, "block.tripwire.attach", 0.7f, 2.5f, 3, 3, 0.08f),
		KitCore.hit(12, "entity.spider.ambient", 0.6f, 3.5f));
	static final KitCore.Note[] SNARE_BURST = KitCore.score(
		KitCore.hit(0, "block.cobweb.place", 0.55f, 4.5f),
		KitCore.hit(1, "block.cobweb.break", 0.8f, 3.5f),
		KitCore.hit(2, "entity.spider.step", 0.5f, 3.5f));
	static final KitCore.Note[] SNARE_SNAP = KitCore.score(
		KitCore.hit(0, "block.tripwire.click_on", 0.55f, 4.0f),
		KitCore.hit(0, "block.cobweb.place", 0.5f, 4.0f),
		KitCore.hit(1, "entity.spider.hiss", 0.75f, 3.5f));
	static final KitCore.Note[] REEL_CALL = KitCore.score(
		KitCore.hit(0, "entity.spider.step", 0.5f, 4.0f),
		KitCore.hit(0, "entity.spider.ambient", 0.55f, 3.5f),
		KitCore.roll(4, "entity.spider.step", 0.5f, 3.0f, 4, 3, 0.1f),
		KitCore.hit(10, "entity.spider.hiss", 0.65f, 3.5f));
	static final KitCore.Note[] REEL_WHIP = KitCore.score(
		KitCore.hit(0, "block.cobweb.place", 0.6f, 4.5f),
		KitCore.hit(0, "entity.spider.hiss", 0.8f, 3.5f),
		KitCore.hit(1, "entity.player.attack.sweep", 0.55f, 4.0f));
	static final KitCore.Note[] BROOD_CALL = KitCore.score(
		KitCore.hit(0, "entity.spider.death", 0.8f, 4.0f),
		KitCore.hit(0, "entity.spider.hiss", 0.9f, 3.5f),
		KitCore.roll(4, "block.cobweb.place", 0.8f, 3.0f, 4, 3, 0.08f),
		KitCore.hit(12, "item.goat_horn.sound.4", 0.55f, 3.5f));
	static final KitCore.Note[] BROOD_HATCH = KitCore.score(
		KitCore.hit(0, "entity.spider.death", 0.55f, 4.5f),
		KitCore.hit(1, "block.cobweb.break", 0.6f, 4.0f),
		KitCore.hit(2, "entity.spider.hiss", 0.8f, 4.0f),
		KitCore.hit(4, "entity.cave_spider.ambient", 0.7f, 3.5f));
	static final KitCore.Note[] BURST_CALL = KitCore.score(
		KitCore.hit(0, "entity.spider.hiss", 0.5f, 4.0f),
		KitCore.roll(0, "block.cobweb.place", 0.6f, 3.5f, 5, 3, 0.1f),
		KitCore.hit(14, "item.goat_horn.sound.1", 0.55f, 3.5f));
	static final KitCore.Note[] BURST_SNAP = KitCore.score(
		KitCore.hit(0, "block.cobweb.break", 0.5f, 5.0f),
		KitCore.hit(0, "entity.generic.explode", 0.65f, 4.0f),
		KitCore.roll(1, "entity.spider.step", 0.5f, 4.0f, 4, 2, 0.08f));

	static final class Anchor {
		Vec3 at;
		int id = -1;
		KitCore.Prop prop;
		boolean alive;
		int respawn;
	}
	static final class WebAdd {
		int id, ticks;
	}
	static final class Mark {
		Vec3 at;
		double radius;
		int left, total;
		Mark(Vec3 at, double radius, int left) {
			this.at = at; this.radius = radius; this.left = left; this.total = left;
		}
	}

	private final List<Anchor> anchors = new ArrayList<>();
	private final List<WebAdd> webAdds = new ArrayList<>();
	private final List<KitCore.Prop> pieces = new ArrayList<>();
	private boolean webStarted, enraged;
	private double spin;
	private int tick, turnT;
	private KitCore.Playing turnSound, introSound;
	private int[] perchSupport;
	private Vec3 perchAt;
	private boolean perchCut;
	private LivingEntity lastTarget;
	private int lastAbility = -1;

	@Override
	public boolean neutralBrain() {
		return true;
	}

	@Override
	public double rate(int phase, float frac) {
		boolean enr = phase > 0 || frac <= 0.5f;
		return enr ? 1.35 : 0.95;
	}

	static Vec3 ground(KitHost h, Vec3 at) {
		Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(at, 1.0), 3.0, 8.0);
		return g != null ? g : at;
	}

	static Vec3 strandTop(Vec3 at) {
		return KitCore.up(at, STRAND_LIFT + 0.4);
	}

	static List<Vec3> strandPoints(Vec3 a, Vec3 b, int n) {
		List<Vec3> out = new ArrayList<>();
		for (int i = 0; i <= n; i++) {
			double t = i / (double) Math.max(1, n);
			Vec3 p = a.add(b.subtract(a).scale(t));
			out.add(new Vec3(p.x, p.y - Math.sin(t * Math.PI) * 0.7, p.z));
		}
		return out;
	}

	static List<Vec3> circlePoints(Vec3 at, double radius, int left, int total) {
		Vec3 g = KitCore.up(at, 0.12);
		int n = Math.max(12, Math.min(48, (int) (radius * 7.0)));
		List<Vec3> pts = new ArrayList<>(KitCore.ring(g, radius, n, 0.0));
		double grow = 1.0 - Math.max(0, left - 1) / (double) Math.max(1, total);
		double inner = Math.max(0.25, radius * grow);
		pts.addAll(KitCore.ring(g, inner, (int) (n * grow) + 4, left * 0.12));
		return out(pts);
	}
	private static List<Vec3> out(List<Vec3> p) { return p; }

	static List<Mark> tickMarks(KitHost h, List<Mark> marks) {
		List<Mark> landed = new ArrayList<>();
		for (Mark m : marks) {
			PALETTE.draw(h, circlePoints(m.at, m.radius, Math.max(1, m.left), Math.max(1, m.total)), m.left);
			if (m.left <= 1) landed.add(m);
			else m.left--;
		}
		marks.removeAll(landed);
		return landed;
	}

	private static Entity spawnHitbox(KitHost h, Vec3 at, float width, float height) {
		CompoundTag nbt = new CompoundTag();
		nbt.putFloat("width", width);
		nbt.putFloat("height", height);
		nbt.putByte("response", (byte) 1);
		ListTag tags = new ListTag();
		tags.add(StringTag.valueOf(Fx.FX_TAG));
		nbt.put("Tags", tags);
		return Fx.summonHelper(h.level(), "minecraft:interaction", at, nbt);
	}

	private void spawnAnchor(KitHost h, Anchor a) {
		a.prop = KitCore.spawnBlock(h, "minecraft:cobweb", KitCore.up(a.at, 2.2), 0f, 0f,
			KitCore.Pose.blockCentred(1.0f, 5.2f, 1.0f), KitCore.Style.glowing(AIM_RGB).glide(2));
		Entity e = spawnHitbox(h, a.at, 1.9f, 2.6f);
		a.id = e == null ? -1 : e.getId();
		if (a.id >= 0) Strikes.watch(a.id);
		a.alive = true;
		a.respawn = 0;
		Vec3 top = strandTop(a.at);
		KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.5f).spread(0.3, 1.6, 0.3).count(12),
			KitCore.up(a.at, 1.6), true);
		KitCore.sound(h.level(), "block.cobweb.place", top, 2.2f, 0.8f);
	}

	private void breakAnchor(KitHost h, Anchor a) {
		if (a.prop != null) { a.prop.remove(h); a.prop = null; }
		if (a.id >= 0) {
			Strikes.forget(a.id);
			Entity e = h.level().getEntity(a.id);
			if (e != null) Fx.discardHelper(h.level(), e);
			a.id = -1;
		}
		a.alive = false;
		a.respawn = 110;
		Vec3 at = KitCore.up(a.at, 1.8);
		KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.8f).spread(0.6, 1.6, 0.6).speed(0.18).count(22), at, true);
		KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.5, 1.4, 0.5).count(8), at, true);
		KitCore.sound(h.level(), "block.cobweb.break", at, 2.6f, 1.05f);
		KitCore.sound(h.level(), "item.trident.throw", at, 1.4f, 0.6f);
	}

	private void ensureWeb(KitHost h) {
		if (webStarted) return;
		webStarted = true;
		Vec3 center = h.entity().position();
		double phase = Math.sin(h.entity().getId() * 0.7) * 0.9;
		for (int i = 0; i < 3; i++) {
			double a = phase + i / 3.0 * KitCore.TAU;
			Vec3 spot = new Vec3(center.x + RING_RADIUS * Math.cos(a), center.y, center.z + RING_RADIUS * Math.sin(a));
			Vec3 g = BossUtil.groundBelow(h.level(), new Vec3(spot.x, spot.y + 2.0, spot.z), 4.0, 9.0);
			if (g == null || Math.abs(g.y - center.y) > 4.0) g = center;
			Anchor an = new Anchor();
			an.at = g;
			spawnAnchor(h, an);
			anchors.add(an);
		}
	}

	void clearPerch() {
		perchSupport = null;
		perchAt = null;
		perchCut = false;
	}

	void setPerch(int a, int b, Vec3 at) {
		perchSupport = new int[] {a, b};
		perchAt = at;
		perchCut = false;
	}

	private void tickWeb(KitHost h) {
		List<Integer> cut = new ArrayList<>();
		for (int i = 0; i < anchors.size(); i++) {
			Anchor a = anchors.get(i);
			if (a.alive) {
				if (a.id >= 0 && Strikes.take(a.id)) {
					breakAnchor(h, a);
					cut.add(i);
				}
			} else {
				a.respawn--;
				if (a.respawn <= 0) spawnAnchor(h, a);
			}
		}
		for (int i : cut) {
			if (perchSupport != null && (perchSupport[0] == i || perchSupport[1] == i)) perchCut = true;
		}
		for (WebAdd w : new ArrayList<>(webAdds)) {
			w.ticks--;
			boolean alive = w.ticks > 0 && KitCore.isAlive(h, w.id);
			if (!alive) {
				Entity e = h.level().getEntity(w.id);
				if (e != null) {
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.3, 0.3).count(6),
						KitCore.up(e.position(), 0.4), false);
					h.forgetAdd(w.id);
				}
				webAdds.remove(w);
			}
		}
		List<int[]> aliveIdx = new ArrayList<>();
		for (int i = 0; i < anchors.size(); i++) if (anchors.get(i).alive) aliveIdx.add(new int[] {i});
		if (tick % 4 == 0) {
			for (int i = 0; i < aliveIdx.size(); i++) {
				for (int j = i + 1; j < aliveIdx.size(); j++) {
					Vec3 a = strandTop(anchors.get(aliveIdx.get(i)[0]).at);
					Vec3 b = strandTop(anchors.get(aliveIdx.get(j)[0]).at);
					KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 0.9f), strandPoints(a, b, 10), false);
				}
			}
		}
		if (perchSupport != null && perchAt != null && tick % 2 == 0) {
			for (int idx : perchSupport) {
				Anchor a = anchors.get(idx);
				if (a.alive) {
					KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.4f), strandPoints(perchAt, strandTop(a.at), 8), true);
					KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.6f),
						KitCore.ring(KitCore.up(a.at, 0.2), 1.5, 12, tick * 0.2), true);
				}
			}
		}
	}

	private void ensurePieces(KitHost h) {
		if (!pieces.isEmpty() || tick % 20 != 0) return;
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		for (int i = 0; i < 3; i++) {
			double r = width * 0.42;
			double a = i / 3.0 * KitCore.TAU;
			Vec3 at = new Vec3(eyes.x + r * Math.cos(a), eyes.y + height * 0.35, eyes.z + r * Math.sin(a));
			KitCore.Prop p = KitCore.spawnItem(h, "minecraft:fermented_spider_eye", at, 0f, 0f,
				KitCore.Pose.sized(1.6f), KitCore.Style.glowing(enraged ? LOCKED_RGB : AIM_RGB).glide(3));
			if (p != null) pieces.add(p);
		}
	}

	private void placePieces(KitHost h) {
		Vec3 eyes = h.entity().getEyePosition();
		double width = h.entity().getBbWidth(), height = h.entity().getBbHeight();
		double radius = width * 0.55, lift = height * 0.6;
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			double a = spin + i / (double) n * KitCore.TAU;
			double bob = Math.sin(tick * 0.12 + i * 1.6) * 0.12;
			pieces.get(i).glide(h, new Vec3(eyes.x + radius * Math.cos(a), eyes.y + lift + bob,
				eyes.z + radius * Math.sin(a)));
		}
	}

	@Override
	public void enter(KitHost h, int phase) {
		ensureWeb(h);
		introSound = new KitCore.Playing(ARRIVE);
		ensurePieces(h);
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		KitCore.stage(h, new KitCore.Shockwave(g, 8.0, 14, KitCore.Look.dust(AIM_RGB, 1.4f))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 9.0, 0.9, 8, 12,
			KitCore.Look.dust(AIM_RGB, 1.2f).spread(0.3, 0.4, 0.3).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 8.0, 7.0, 4, 50,
			KitCore.Look.of("minecraft:poof").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.8), DEATH_BLAST);
	}

	@Override
	public void tick(KitHost h, int phase, boolean enragedFlag, boolean attacking) {
		tick++;
		float frac = h.entity().getMaxHealth() <= 0 ? 0 : h.entity().getHealth() / h.entity().getMaxHealth();
		boolean enr = phase > 0 || frac <= 0.5f;
		if (h.enraged() != enr) h.setEnraged(enr);
		ensureWeb(h);
		tickWeb(h);
		ensurePieces(h);
		spin += enr ? 0.2 : 0.1;
		if (tick % 2 == 0) placePieces(h);
		Vec3 eyes = h.entity().getEyePosition();
		if (introSound != null && !introSound.tick(h.level(), eyes)) introSound = null;
		if (turnSound != null && !turnSound.tick(h.level(), eyes)) turnSound = null;
		if (tick % 3 == 0) {
			Vec3 at = h.entity().position();
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.1f).spread(0.9, 0.1, 0.9).count(3),
				KitCore.up(at, 0.15), false);
			KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.5, 0.7, 0.5).count(2), eyes, false);
			if (enr) KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.3f).spread(0.6, 0.9, 0.6).count(3), eyes, false);
		}
		if (!enraged && enr) {
			enraged = true;
			turnT = 28;
			turnSound = new KitCore.Playing(TURN);
			Vec3 g = ground(h, h.entity().position());
			KitCore.stage(h, new KitCore.Vortex(KitCore.up(g, 0.2), 8.0, 4.5, 26, 6, true,
				KitCore.Look.dust(LOCKED_RGB, 1.4f).count(2)));
		}
		if (turnT > 0) {
			turnT--;
			Vec3 g = ground(h, h.entity().position());
			if (turnT % 3 == 0) {
				double k = turnT / 28.0;
				KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.5f),
					KitCore.ring(KitCore.up(g, 0.2), 7.0 * k + 0.6, 24, turnT * 0.2), true);
			}
			if (turnT == 14) {
				KitCore.stage(h, new KitCore.Shockwave(g, 8.5, 12, KitCore.Look.dust(LOCKED_RGB, 1.5f))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.blast(h, KitCore.up(g, 0.8), TURN_BLAST);
			}
		}
	}

	@Override
	public void death(KitHost h, boolean last) {
		Vec3 at = h.entity().position();
		Vec3 g = ground(h, at);
		int n = Math.max(1, pieces.size());
		for (int i = 0; i < pieces.size(); i++) {
			KitCore.Prop p = pieces.get(i);
			Vec3 from = p.position(h);
			if (from != null) {
				double a = i / (double) n * KitCore.TAU;
				KitCore.Debris.fling(h, "minecraft:cobweb", from, new Vec3(Math.cos(a) * 0.12, 0.24, Math.sin(a) * 0.12),
					g.y, 0.3f, h.rng());
			}
			p.remove(h);
		}
		pieces.clear();
		KitCore.stage(h, KitCore.scoreEffect(KitCore.up(g, 1.0), DEATH));
		KitCore.stage(h, new KitCore.Shockwave(g, 8.0, 14, KitCore.Look.dust(AIM_RGB, 1.4f))
			.trail(KitCore.Look.of("minecraft:poof")));
		KitCore.stage(h, new KitCore.Column(g, 12.0, 0.9, 10, 14,
			KitCore.Look.dust(AIM_RGB, 1.3f).spread(0.3, 0.4, 0.3).count(3)));
		KitCore.stage(h, new KitCore.Rain(KitCore.up(g, 0.0), 8.0, 8.0, 6, 70,
			KitCore.Look.of("minecraft:poof").count(2)));
		KitCore.blast(h, KitCore.up(g, 0.8), DEATH_BLAST);
	}

	@Override
	public void clean(KitHost h) {
		KitCore.Prop.removeAll(h, pieces);
		for (Anchor a : anchors) {
			if (a.prop != null) a.prop.remove(h);
			if (a.id >= 0) {
				Strikes.forget(a.id);
				Entity e = h.level().getEntity(a.id);
				if (e != null) Fx.discardHelper(h.level(), e);
			}
		}
		anchors.clear();
		for (WebAdd w : new ArrayList<>(webAdds)) h.forgetAdd(w.id);
		webAdds.clear();
		clearPerch();
		webStarted = false;
		enraged = false;
		turnT = 0;
		turnSound = null;
		introSound = null;
		tick = 0;
		spin = 0;
	}

	@Override
	public KitAttack pick(KitHost h, int phase, boolean enragedFlag, float frac) {
		LivingEntity target = h.cx().target();
		if (target == null || !target.isAlive()) {
			List<ServerPlayer> fighters = h.cx().fighters(h.profile().reach);
			target = fighters.isEmpty() ? null : fighters.get(0);
			if (target != null && h.mob() != null) h.mob().setTarget(target);
		}
		if (target == null) return null;
		boolean enr = phase > 0 || frac <= 0.5f;
		List<Integer> pool = new ArrayList<>();
		if (phase == 0 && h.profile().phase1Pool.length > 0) {
			for (int i : h.profile().phase1Pool) pool.add(i);
		} else if (phase == 0 && frac > 0.5f && h.profile().halfPool.length > 0) {
			for (int i : h.profile().halfPool) pool.add(i);
		} else {
			for (int i = 0; i < 5; i++) pool.add(i);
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
		LivingEntity focus = lastTarget != null && lastTarget.isAlive() ? lastTarget : target;
		KitAttack attack = switch (index) {
			case 0 -> WebLine.start(this, h, h.rng(), focus, enr);
			case 1 -> WebSnare.start(this, h, h.rng(), focus, enr);
			case 2 -> SilkReel.start(this, h, h.rng(), focus, enr);
			case 3 -> BroodSac.start(this, h, h.rng(), focus, enr);
			case 4 -> WebBurst.start(this, h, h.rng(), enr);
			default -> null;
		};
		lastTarget = target;
		if (attack != null) lastAbility = index;
		return attack;
	}

	static final class WebLine implements KitAttack {
		final SpiderKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 top0, top1, perch, strikeAt, leapFrom;
		LivingEntity focus;
		double radius, range;
		float damage;
		int left, total, perchLeft, strikeLeft, leapLeft, leapTotal, tail, tick, mode; // climb,perch,stagger,leap,tail
		boolean locked;

		private WebLine(SpiderKit kit) { this.kit = kit; }

		static WebLine start(SpiderKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			List<int[]> alive = new ArrayList<>();
			for (int i = 0; i < kit.anchors.size(); i++) if (kit.anchors.get(i).alive) alive.add(new int[] {i});
			if (alive.size() < 2) return null;
			double range = v.ranged("web_line.range", 40.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, range);
			if (target == null) return null;
			int bi = -1, bj = -1;
			double best = Double.MAX_VALUE;
			for (int i = 0; i < alive.size(); i++) {
				for (int j = i + 1; j < alive.size(); j++) {
					Vec3 ta = strandTop(kit.anchors.get(alive.get(i)[0]).at);
					Vec3 tb = strandTop(kit.anchors.get(alive.get(j)[0]).at);
					Vec3 mid = ta.add(tb).scale(0.5);
					double d = KitCore.flatDist(mid, target);
					if (d < best) {
						best = d;
						bi = alive.get(i)[0];
						bj = alive.get(j)[0];
					}
				}
			}
			if (bi < 0) return null;
			WebLine a = new WebLine(kit);
			a.focus = focus;
			a.top0 = strandTop(kit.anchors.get(bi).at);
			a.top1 = strandTop(kit.anchors.get(bj).at);
			a.perch = a.top0.add(a.top1).scale(0.5);
			a.perch = new Vec3(a.perch.x, a.perch.y - 0.65, a.perch.z);
			a.left = KitCore.windup(rng, 22, 6, 0.2) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("web_line.radius", 5.4, 1.5, 10.0);
			a.damage = (float) v.ranged("web_line.damage", 18.0, 0.0, 1000.0);
			a.range = range;
			a.perchLeft = 72 + (int) (rng.unit() * 10.0);
			a.strikeAt = ground(h, target);
			a.leapFrom = a.perch;
			a.leapTotal = 12;
			a.tail = 6;
			kit.setPerch(bi, bj, a.perch);
			a.voices.play(h.entity().getEyePosition(), CLIMB);
			return a;
		}

		void dropOff(KitHost h) {
			Vec3 g = BossUtil.groundBelow(h.level(), perch, 8.0, 20.0);
			if (g == null) g = perch;
			Vec3 from = h.entity().position();
			h.entity().teleportTo(g.x, g.y, g.z);
			Vec3 at = KitCore.up(g, 0.6);
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.8f).spread(0.8, 0.6, 0.8).speed(0.15).count(24), at, true);
			KitCore.puff(h, KitCore.Look.of("minecraft:large_smoke").spread(0.7, 0.4, 0.7).count(14), at, true);
			KitCore.stage(h, new KitCore.Shockwave(g, 4.5, 8, KitCore.Look.dust(AIM_RGB, 1.3f))
				.trail(KitCore.Look.of("minecraft:poof")));
			KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.4f), KitCore.line(from, KitCore.up(g, 0.3), 12), true);
			KitCore.sound(h.level(), "entity.spider.hurt", at, 3.0f, 0.6f);
			KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(g, 0.2), 3.0f, 0.55f);
			voices.play(at, FALL);
			mode = 2;
			perchLeft = 60;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			if (mode == 0) {
				Vec3 from = h.entity().position();
				List<Vec3> pts = new ArrayList<>(KitCore.line(KitCore.up(from, 1.0), top0, 9));
				pts.addAll(KitCore.line(KitCore.up(from, 1.0), top1, 9));
				pts.addAll(KitCore.line(top0, top1, 12));
				pts.addAll(KitCore.ring(KitCore.up(perch, 0.2), 1.4, 14, left * 0.12));
				PALETTE.draw(h, pts, left);
				if (left % 3 == 0) {
					double k = 1.0 - left / (double) Math.max(1, total);
					Vec3 up = KitCore.up(from, 1.0).add(perch.subtract(KitCore.up(from, 1.0)).scale(k));
					KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.4f).spread(0.4, 0.4, 0.4).count(5), up, true);
				}
				if (left == LOCK && !locked) {
					locked = true;
					KitCore.sound(h.level(), "block.cobweb.place", perch, 2.6f, 1.2f);
				}
				left--;
				if (left == 0) {
					h.entity().teleportTo(perch.x, perch.y, perch.z);
					KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.7f).spread(0.6, 0.4, 0.6).count(16), perch, true);
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.6, 0.3, 0.6).count(8), perch, true);
					voices.play(perch, WALK);
					mode = 1;
				}
			} else if (mode == 1) {
				if (kit.perchCut) {
					kit.clearPerch();
					dropOff(h);
					voices.tick(h.level());
					return false;
				}
				perchLeft--;
				if (perchLeft == 26) {
					strikeLeft = 26;
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) strikeAt = ground(h, target);
				}
				if (strikeLeft > 0) {
					if (strikeLeft > LOCK) {
						Vec3 target = KitCore.aimAt(h, focus, range);
						if (target != null) strikeAt = ground(h, target);
					}
					PALETTE.draw(h, circlePoints(strikeAt, radius, strikeLeft, 26), strikeLeft);
					if (strikeLeft == LOCK) KitCore.sound(h.level(), "entity.spider.hiss", perch, 3.0f, 1.1f);
					strikeLeft--;
				}
				if (perchLeft < 26 && tick % 3 == 0) {
					KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.2f),
						KitCore.helix(KitCore.up(perch, 0.4), 1.4, 2.4, 2.0, tick * 0.3, 14), false);
				}
				if (perchLeft <= 0) {
					kit.clearPerch();
					leapFrom = h.entity().position();
					leapLeft = 12;
					leapTotal = 12;
					voices.play(perch, DROP);
					mode = 3;
				}
			} else if (mode == 2) {
				if (tick % 4 == 0) {
					Vec3 eyes = h.entity().getEyePosition();
					KitCore.draw(h, KitCore.Look.of("minecraft:poof"),
						KitCore.ring(KitCore.up(eyes, 0.9), 0.7, 6, tick * 0.25), true);
				}
				perchLeft--;
				if (perchLeft <= 0) { voices.tick(h.level()); return true; }
			} else if (mode == 3) {
				leapLeft--;
				double p = 1.0 - Math.max(0, leapLeft) / (double) leapTotal;
				Vec3 at = leapFrom.add(strikeAt.subtract(leapFrom).scale(p));
				at = new Vec3(at.x, at.y + Math.sin(p * Math.PI) * 1.2, at.z);
				h.entity().teleportTo(at.x, at.y, at.z);
				if (tick % 2 == 0) {
					KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.4f).spread(0.3, 0.3, 0.3).count(5), at, true);
				}
				if (leapLeft <= 0) {
					h.entity().teleportTo(strikeAt.x, strikeAt.y, strikeAt.z);
					KitCore.Blow blow = new KitCore.Blow(damage, false).push(0.7, 0.4);
					KitCore.disc(h, strikeAt, radius, 3.5, blow, 0.6f);
					List<Vec3> ring = KitCore.ring(KitCore.up(strikeAt, 0.0), radius * 0.62, 9, 0.0);
					KitCore.Spikes.erupt(h, "minecraft:white_wool", ring, 1.6f, 0.6f, 2, 12, 8, rng);
					KitCore.stage(h, new KitCore.Shockwave(strikeAt, radius + 2.0, 9, KitCore.Look.dust(LOCKED_RGB, 1.5f))
						.trail(KitCore.Look.of("minecraft:poof")));
					KitCore.blast(h, KitCore.up(strikeAt, 0.8), DROP_BLAST);
					KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.8f).spread(0.9, 0.3, 0.9).speed(0.15).count(22),
						KitCore.up(strikeAt, 0.5), true);
					KitCore.sound(h.level(), "item.mace.smash_ground", KitCore.up(strikeAt, 0.4), 3.2f, 0.6f);
					mode = 4;
				}
			} else {
				tail--;
				if (tail <= 0) { voices.tick(h.level()); return true; }
			}
			voices.tick(h.level());
			return false;
		}

		@Override
		public void cleanUp(KitHost h) {
			kit.clearPerch();
		}
	}

	static final class WebSnare implements KitAttack {
		final SpiderKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Snare {
			Vec3 at; double radius; Mark mark; boolean burst, snapped; int tightLeft, tightTotal, linger;
		}
		final List<Snare> snares = new ArrayList<>();
		float damage;
		int rootTicks, tick;

		private WebSnare(SpiderKit kit) { this.kit = kit; }

		static WebSnare start(SpiderKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			double range = v.ranged("web_snare.range", 32.0, 4.0, 64.0);
			double radius = v.ranged("web_snare.radius", 5.8, 1.5, 10.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			WebSnare a = new WebSnare(kit);
			List<Vec3> spots = new ArrayList<>();
			spots.add(ground(h, first));
			if (enraged) {
				Vec3 other = null;
				for (ServerPlayer p : h.cx().fighters(range)) {
					if (KitCore.flatDist(p.position(), first) > radius * 1.6) { other = p.position(); break; }
				}
				if (other == null) {
					double ang = rng.unit() * KitCore.TAU;
					other = new Vec3(first.x + 7.5 * Math.cos(ang), first.y, first.z + 7.5 * Math.sin(ang));
				}
				spots.add(ground(h, other));
			}
			int tight = (int) Math.round(v.ranged("web_snare.tighten_seconds", 0.8, 0.2, 4.0) * 20.0);
			a.damage = (float) v.ranged("web_snare.damage", 10.0, 0.0, 1000.0);
			a.rootTicks = (int) Math.round(v.ranged("web_snare.root_seconds", 1.3, 0.2, 5.0) * 20.0);
			for (int i = 0; i < spots.size(); i++) {
				Snare s = new Snare();
				s.at = spots.get(i); s.radius = radius;
				s.mark = new Mark(s.at, radius, KitCore.windup(rng, 16, 6, 0.2) + LOCK + i * 10);
				s.tightTotal = Math.max(4, tight);
				a.snares.add(s);
				a.voices.play(s.at, SNARE_SPIT);
			}
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			List<Snare> bursts = new ArrayList<>();
			for (Snare s : snares) {
				if (!s.burst) {
					List<Mark> one = new ArrayList<>();
					one.add(s.mark);
					List<Mark> landed = tickMarks(h, one);
					if (!one.isEmpty()) s.mark = one.get(0);
					if (!landed.isEmpty()) bursts.add(s);
				} else if (!s.snapped) {
					double k = 1.0 - s.tightLeft / (double) Math.max(1, s.tightTotal);
					List<Vec3> pts = new ArrayList<>(KitCore.ring(KitCore.up(s.at, 0.1), s.radius, 26, 0.0));
					pts.addAll(KitCore.ring(KitCore.up(s.at, 0.1), s.radius * Math.max(0.08, 1.0 - k * 0.92), 20, s.tightLeft * 0.1));
					PALETTE.draw(h, pts, s.tightLeft);
					if (s.tightLeft % 3 == 0) {
						double a = rng.unit() * KitCore.TAU;
						double r = s.radius * (1.0 - k);
						KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.1f).spread(0.2, 0.05, 0.2).count(3),
							new Vec3(s.at.x + r * Math.cos(a), s.at.y + 0.15, s.at.z + r * Math.sin(a)), false);
					}
					s.tightLeft--;
					if (s.tightLeft <= 0) {
						s.snapped = true;
						s.linger = 26;
						for (LivingEntity e : KitCore.within(h, s.at, s.radius, 3.0)) {
							KitCore.applyEffect(e, "minecraft:slowness", rootTicks, 5);
						}
						KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.7f).spread(s.radius * 0.55, 0.3, s.radius * 0.55).count(22),
							KitCore.up(s.at, 0.4), true);
						KitCore.stage(h, new KitCore.Shockwave(s.at, s.radius + 1.0, 8, KitCore.Look.dust(LOCKED_RGB, 1.3f))
							.trail(KitCore.Look.of("minecraft:poof")));
						KitCore.sound(h.level(), "block.cobweb.place", KitCore.up(s.at, 0.3), 3.0f, 0.6f);
						voices.play(s.at, SNARE_SNAP);
					}
				} else if (s.linger > 0) {
					if (s.linger % 5 == 0) {
						KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.1f),
							KitCore.ring(KitCore.up(s.at, 0.12), s.radius, 22, s.linger * 0.15), false);
					}
					s.linger--;
				}
			}
			for (Snare s : bursts) {
				KitCore.Blow blow = new KitCore.Blow(damage, true).push(0.2, 0.1);
				KitCore.disc(h, s.at, s.radius, 3.0, blow, 0.5f);
				KitCore.blast(h, KitCore.up(s.at, 0.8), SNARE_BLAST);
				KitCore.stage(h, new KitCore.Shockwave(s.at, s.radius + 1.2, 8, KitCore.Look.dust(AIM_RGB, 1.4f))
					.trail(KitCore.Look.of("minecraft:poof")));
				KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.6f).spread(s.radius * 0.5, 0.4, s.radius * 0.5).count(18),
					KitCore.up(s.at, 0.5), true);
				KitCore.sound(h.level(), "block.cobweb.place", KitCore.up(s.at, 0.4), 2.8f, 0.75f);
				voices.play(s.at, SNARE_BURST);
				s.burst = true;
				s.tightLeft = s.tightTotal;
			}
			voices.tick(h.level());
			for (Snare s : snares) if (!s.snapped || s.linger > 0) return false;
			return true;
		}
	}

	static final class SilkReel implements KitAttack {
		final SpiderKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static List<Vec3> arcPoints(Vec3 apex, double[] dir, double reach, double half, double close) {
			List<Vec3> pts = new ArrayList<>(KitCore.wedge(KitCore.up(apex, 0.12), dir, reach, half * 2.0, 30));
			if (close < 0.999) {
				pts.addAll(KitCore.arc(KitCore.up(apex, 0.12), reach * Math.max(0.08, Math.min(1.0, close)), dir, half * 2.0, 12));
			}
			return pts;
		}
		LivingEntity focus;
		Vec3 apex;
		double[] dir;
		double range, reach, half, pull;
		float damage;
		int left, total, lashesLeft, tail = 5;
		boolean locked;
		final List<Integer> struck = new ArrayList<>();

		private SilkReel(SpiderKit kit) { this.kit = kit; }

		static SilkReel start(SpiderKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			Values v = h.values();
			SilkReel a = new SilkReel(kit);
			a.focus = focus;
			a.range = v.ranged("silk_reel.range", 30.0, 4.0, 64.0);
			Vec3 target = KitCore.aimAt(h, focus, a.range);
			if (target == null) return null;
			a.apex = ground(h, h.entity().position());
			a.dir = KitCore.flatDir(a.apex, target);
			a.left = KitCore.windup(rng, 16, 5, 0.3) + LOCK;
			a.total = a.left;
			a.reach = v.ranged("silk_reel.radius", 5.4, 1.5, 10.0);
			a.half = Math.toRadians(v.ranged("silk_reel.angle", 150.0, 40.0, 200.0)) * 0.5;
			a.damage = (float) v.ranged("silk_reel.damage", 16.0, 0.0, 1000.0);
			a.pull = v.ranged("silk_reel.pull", 0.65, 0.0, 3.0);
			a.lashesLeft = enraged ? 2 : 1;
			a.voices.play(h.entity().getEyePosition(), REEL_CALL);
			return a;
		}

		void lash(KitHost h) {
			double cosHalf = Math.cos(half);
			KitCore.Blow blow = new KitCore.Blow(damage, false);
			for (LivingEntity e : KitCore.within(h, apex, reach, 3.0)) {
				Vec3 at = e.position();
				double dx = at.x - apex.x, dz = at.z - apex.z;
				double d = Math.sqrt(dx * dx + dz * dz);
				boolean inArc = d < 0.7 || (dx * dir[0] + dz * dir[1]) / Math.max(0.01, d) >= cosHalf;
				if (d > reach || !inArc) continue;
				if (!struck.contains(e.getId())) struck.add(e.getId());
				if (KitCore.land(h, e, apex, blow)) {
					double[] to = KitCore.flatDir(at, apex);
					e.push(to[0] * pull, 0.15, to[1] * pull);
				}
			}
			KitCore.draw(h, KitCore.Look.dust(LOCKED_RGB, 1.7f), arcPoints(apex, dir, reach, half, 1.0), true);
			Vec3 mid = KitCore.up(KitCore.ahead(apex, dir, reach * 0.6), 0.6);
			KitCore.blast(h, mid, LASH_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(apex, reach, 8, KitCore.Look.dust(AIM_RGB, 1.4f))
				.trail(KitCore.Look.of("minecraft:poof")));
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.6f).spread(reach * 0.3, 0.25, reach * 0.3).count(16),
				KitCore.up(KitCore.ahead(apex, dir, reach * 0.6), 0.5), true);
			KitCore.sound(h.level(), "block.cobweb.place", KitCore.up(apex, 0.8), 3.0f, 0.7f);
			voices.play(KitCore.up(apex, 0.8), REEL_WHIP);
		}

		@Override
		public boolean tick(KitHost h) {
			Rng rng = h.rng();
			if (left > 0) {
				apex = ground(h, h.entity().position());
				if (left > LOCK) {
					Vec3 target = KitCore.aimAt(h, focus, range);
					if (target != null) dir = KitCore.flatDir(apex, target);
				}
				double close = 1.0 - left / (double) Math.max(1, total);
				PALETTE.draw(h, arcPoints(apex, dir, reach, half, close), left);
				if (left == LOCK && !locked) {
					locked = true;
					h.entity().setYRot(KitCore.yawOf(dir));
					KitCore.sound(h.level(), "entity.spider.hiss", KitCore.up(apex, 0.8), 2.6f, 1.15f);
				}
				left--;
				if (left == 0) {
					lash(h);
					if (lashesLeft > 1) {
						lashesLeft--;
						struck.clear();
						Vec3 target = KitCore.aimAt(h, focus, range);
						if (target != null) dir = KitCore.flatDir(apex, target);
						left = KitCore.windup(rng, 9, 4, 0.25) + LOCK;
						total = left;
						locked = false;
					} else tail = 5;
				}
			} else tail--;
			voices.tick(h.level());
			return left <= 0 && tail <= 0;
		}
	}

	static final class BroodSac implements KitAttack {
		final SpiderKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		static final class Sac {
			Vec3 at, start; double radius; Mark mark; KitCore.Prop prop;
			int age; boolean hatched; int linger;
		}
		final List<Sac> sacs = new ArrayList<>();
		int spiderTicks, tick;

		private BroodSac(SpiderKit kit) { this.kit = kit; }

		static BroodSac start(SpiderKit kit, KitHost h, Rng rng, LivingEntity focus, boolean enraged) {
			if (!enraged) return null;
			Values v = h.values();
			double range = v.ranged("brood_sac.range", 30.0, 4.0, 64.0);
			double radius = v.ranged("brood_sac.radius", 3.8, 1.0, 8.0);
			int count = (int) v.ranged("brood_sac.count", 3.0, 1.0, 5.0);
			int hatch = (int) Math.round(v.ranged("brood_sac.hatch_seconds", 0.7, 0.2, 4.0) * 20.0);
			Vec3 first = KitCore.aimAt(h, focus, range);
			if (first == null) return null;
			BroodSac a = new BroodSac(kit);
			Vec3 start = h.entity().getEyePosition();
			List<Vec3> spots = new ArrayList<>();
			spots.add(ground(h, first));
			for (int i = 1; i < count; i++) {
				Vec3 other = null;
				for (ServerPlayer p : h.cx().fighters(range)) {
					boolean ok = true;
					for (Vec3 s : spots) if (KitCore.flatDist(s, p.position()) <= radius * 1.5) { ok = false; break; }
					if (ok) { other = p.position(); break; }
				}
				if (other == null) {
					double ang = rng.unit() * KitCore.TAU;
					other = new Vec3(first.x + 4.5 * Math.cos(ang), first.y, first.z + 4.5 * Math.sin(ang));
				}
				spots.add(ground(h, other));
			}
			a.spiderTicks = (int) Math.round(v.ranged("brood_sac.spider_seconds", 15.0, 2.0, 60.0) * 20.0);
			a.voices.play(start, BROOD_CALL);
			for (int i = 0; i < spots.size(); i++) {
				Sac s = new Sac();
				s.at = spots.get(i); s.radius = radius; s.start = start;
				s.mark = new Mark(s.at, radius, 10 + hatch + LOCK + i * 8);
				s.prop = KitCore.spawnBlock(h, "minecraft:white_wool", start, 0f, 0f,
					KitCore.Pose.blockCentred(0.7f, 0.7f, 0.7f), KitCore.Style.glowing(LOCKED_RGB).glide(2));
				a.sacs.add(s);
			}
			return a;
		}

		void hatch(KitHost h, Rng rng, Sac s) {
			s.hatched = true;
			s.linger = 8;
			if (s.prop != null) { s.prop.remove(h); s.prop = null; }
			KitCore.blast(h, KitCore.up(s.at, 0.6), HATCH_BLAST);
			KitCore.stage(h, new KitCore.Shockwave(s.at, s.radius + 1.5, 8, KitCore.Look.dust(LOCKED_RGB, 1.4f))
				.trail(KitCore.Look.of("minecraft:poof")));
			KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.6f).spread(s.radius * 0.5, 0.3, s.radius * 0.5).count(16),
				KitCore.up(s.at, 0.4), true);
			KitCore.sound(h.level(), "entity.spider.hiss", KitCore.up(s.at, 0.5), 2.6f, 0.75f);
			voices.play(s.at, BROOD_HATCH);
			int cap = (int) h.values().ranged("brood_sac.max_adds", 6.0, 0.0, 16.0);
			int room = Math.max(0, cap - kit.webAdds.size());
			for (int k = 0; k < 2 && room > 0; k++) {
				double a = k / 2.0 * KitCore.TAU + rng.unit() * 0.6;
				Vec3 spot = new Vec3(s.at.x + 1.2 * Math.cos(a), s.at.y, s.at.z + 1.2 * Math.sin(a));
				Vec3 g = BossUtil.groundBelow(h.level(), KitCore.up(spot, 1.5), 2.5, 5.0);
				if (g == null) continue;
				int id = h.spawnAdd("minecraft:cave_spider", g);
				if (id >= 0) {
					Entity e = h.level().getEntity(id);
					if (e != null) e.setGlowingTag(true);
					WebAdd wa = new WebAdd();
					wa.id = id;
					wa.ticks = spiderTicks;
					kit.webAdds.add(wa);
					room--;
					KitCore.puff(h, KitCore.Look.of("minecraft:poof").spread(0.3, 0.3, 0.3).count(8),
						KitCore.up(g, 0.4), true);
				}
			}
		}

		@Override
		public boolean tick(KitHost h) {
			tick++;
			Rng rng = h.rng();
			List<Sac> hatches = new ArrayList<>();
			for (Sac s : sacs) {
				if (s.hatched) {
					if (s.linger > 0) s.linger--;
					continue;
				}
				s.age++;
				Vec3 at = s.at;
				if (s.age <= 10) {
					double k = Math.max(0.0, Math.min(1.0, s.age / 10.0));
					Vec3 pos = s.start.add(KitCore.up(at, 0.35).subtract(s.start).scale(k));
					pos = new Vec3(pos.x, pos.y + Math.sin(k * Math.PI) * 2.5, pos.z);
					if (s.prop != null) s.prop.glide(h, pos);
				} else if (s.prop != null) {
					s.prop.glide(h, KitCore.up(at, 0.35));
					if (s.age % 4 == 0) {
						float pulse = 0.72f + 0.12f * (float) Math.sin(s.age * 0.9);
						s.prop.poseDirect(h.level(), KitCore.Pose.blockCentred(pulse, pulse, pulse), 4);
					}
					if (s.age % 3 == 0) {
						KitCore.puff(h, KitCore.Look.dust(LOCKED_RGB, 1.2f).spread(0.25, 0.25, 0.25).count(3),
							KitCore.up(at, 0.7), false);
					}
				}
				List<Mark> one = new ArrayList<>();
				one.add(s.mark);
				List<Mark> landed = tickMarks(h, one);
				if (!one.isEmpty()) s.mark = one.get(0);
				if (!landed.isEmpty()) hatches.add(s);
			}
			for (Sac s : hatches) hatch(h, rng, s);
			voices.tick(h.level());
			for (Sac s : sacs) if (!s.hatched || s.linger > 0) return false;
			return true;
		}

		@Override
		public void cleanUp(KitHost h) {
			for (Sac s : sacs) if (s.prop != null) s.prop.remove(h);
		}
	}

	static final class WebBurst implements KitAttack {
		final SpiderKit kit;
		final KitCore.Voices voices = new KitCore.Voices();
		Vec3 center;
		int left, total, tail = 5;
		double radius;
		float damage;
		boolean locked, done;

		private WebBurst(SpiderKit kit) { this.kit = kit; }

		static WebBurst start(SpiderKit kit, KitHost h, Rng rng, boolean enraged) {
			if (!enraged) return null;
			Values v = h.values();
			WebBurst a = new WebBurst(kit);
			a.center = ground(h, h.entity().position());
			a.left = KitCore.windup(rng, 15, 6, 0.25) + LOCK;
			a.total = a.left;
			a.radius = v.ranged("web_burst.radius", 9.4, 2.0, 14.0);
			a.damage = (float) v.ranged("web_burst.damage", 13.0, 0.0, 1000.0);
			a.voices.play(KitCore.up(a.center, 0.5), BURST_CALL);
			return a;
		}

		@Override
		public boolean tick(KitHost h) {
			if (!done) {
				if (left > 0) {
					center = ground(h, h.entity().position());
					PALETTE.draw(h, circlePoints(center, radius, left, total), left);
					if (left % 3 == 0) {
						double a = left * 0.4;
						for (int k = 0; k < 6; k++) {
							double[] dir = new double[] {Math.cos(a + k * 1.047), Math.sin(a + k * 1.047)};
							Vec3 from = KitCore.up(center, 0.25);
							Vec3 to = KitCore.ahead(from, dir, radius * 0.8);
							KitCore.draw(h, KitCore.Look.dust(AIM_RGB, 1.1f), KitCore.line(from, to, 8), false);
						}
					}
					if (left == LOCK && !locked) {
						locked = true;
						KitCore.sound(h.level(), "entity.spider.hiss", KitCore.up(center, 0.5), 2.8f, 1.2f);
					}
					left--;
					if (left == 0) {
						done = true;
						tail = 5;
						KitCore.Blow blow = new KitCore.Blow(damage, false).push(1.2, 0.4);
						KitCore.disc(h, center, radius, 3.5, blow, 0.65f);
						List<Vec3> ring = KitCore.ring(KitCore.up(center, 0.0), radius * 0.7, 10, 0.0);
						KitCore.Spikes.erupt(h, "minecraft:white_wool", ring, 1.8f, 0.6f, 2, 12, 8, h.rng());
						KitCore.stage(h, new KitCore.Shockwave(center, radius + 2.0, 9, KitCore.Look.dust(LOCKED_RGB, 1.5f))
							.trail(KitCore.Look.of("minecraft:poof")));
						KitCore.blast(h, KitCore.up(center, 0.8), SNAP_BLAST);
						KitCore.puff(h, KitCore.Look.dust(AIM_RGB, 1.8f).spread(radius * 0.5, 0.4, radius * 0.5).count(26),
							KitCore.up(center, 0.5), true);
						KitCore.sound(h.level(), "block.cobweb.break", KitCore.up(center, 0.5), 3.2f, 0.6f);
						voices.play(KitCore.up(center, 0.5), BURST_SNAP);
					}
				}
			} else tail--;
			voices.tick(h.level());
			return done && tail <= 0;
		}
	}

	@Override
	public Phases.Prelude prelude(ServerLevel level, Vec3 at) {
		return KitRites.spiderPrelude();
	}

	@Override
	public KitRite riteShow(ServerLevel level, Vec3 at) {
		return KitRites.spiderRite();
	}
}
