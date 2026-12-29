package com.goodday360.justanotherbosses.bosses.bespoke;

import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitCore.Look;
import com.goodday360.justanotherbosses.core.BossUtil;
import com.goodday360.justanotherbosses.core.Cine;
import com.goodday360.justanotherbosses.core.Fx;
import com.goodday360.justanotherbosses.core.Magic;
import com.goodday360.justanotherbosses.core.Rng;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Altar rites for the bespoke bosses, ported exactly from {@code common/altar.rs},
 * {@code common/rite.rs}, {@code common/mob/rite.rs} and {@code bosses/zombie/mod.rs}:
 * four-rotation altars, watched offerings, keystones, each boss's own {@code RiteShow}, the
 * shared 110-tick ritual, tags/drop chances, the Hollow Lord's flesh assembly and death burst,
 * and full cleanup.
 */
public final class BespokeRites {
	private BespokeRites() {
	}

	public static final String HOLLOW_TAG = "just_another_bosses.hollow_king";
	public static final String BONEWRIGHT_TAG = "just_another_bosses.bonewright";
	public static final String GREEDY_TAG = "just_another_bosses.zombie_villager";
	public static final String PILLAGER_TAG = "just_another_bosses.pillager";
	public static final String RAVAGER_TAG = "just_another_bosses.ravager";
	public static final String EVOKER_TAG = "just_another_bosses.rite_unspoken";
	public static final String RITE_TAG = "just_another_bosses.rite";

	private record Cell(int dx, int dz, net.minecraft.world.level.block.Block block) {
	}

	private record Altar(List<Cell> cells, String offering, int offeringCount, String keystone) {
	}

	private static Altar altar(String[] rows, List<Cell> cells, String offering, int count, String keystone) {
		return new Altar(cells, offering, count, keystone);
	}

	private static List<Cell> build(String[] rows, char[] chars, net.minecraft.world.level.block.Block[] blocks) {
		List<Cell> out = new ArrayList<>();
		int h = rows.length;
		for (int r = 0; r < h; r++) {
			String row = rows[r];
			int w = row.length();
			for (int c = 0; c < w; c++) {
				char ch = row.charAt(c);
				for (int k = 0; k < chars.length; k++) {
					if (ch == chars[k]) out.add(new Cell(c - w / 2, r - h / 2, blocks[k]));
				}
			}
		}
		return out;
	}

	private static final Altar HOLLOW_ALTAR = altar(new String[] {"SGS", "G@G", "SGS"}, List.of(
			new Cell(-1, -1, Blocks.SOUL_SAND), new Cell(0, -1, Blocks.GOLD_BLOCK), new Cell(1, -1, Blocks.SOUL_SAND),
			new Cell(-1, 0, Blocks.GOLD_BLOCK), new Cell(1, 0, Blocks.GOLD_BLOCK),
			new Cell(-1, 1, Blocks.SOUL_SAND), new Cell(0, 1, Blocks.GOLD_BLOCK), new Cell(1, 1, Blocks.SOUL_SAND)),
			"minecraft:rotten_flesh", 64, null);
	private static final Altar BONEWRIGHT_ALTAR = altar(
			new String[] {"B.B.B", ".D.D.", "B.@.B", ".D.D.", "B.B.B"},
			build(new String[] {"B.B.B", ".D.D.", "B.@.B", ".D.D.", "B.B.B"},
				new char[] {'B', 'D'},
				new net.minecraft.world.level.block.Block[] {Blocks.BONE_BLOCK, Blocks.DEEPSLATE_DIAMOND_ORE}),
			"minecraft:spectral_arrow", 16, null);
	private static final Altar EVOKER_ALTAR = altar(
			new String[] {"D.D.D", ".WWW.", "DW@WD", ".WWW.", "D.D.D"},
			build(new String[] {"D.D.D", ".WWW.", "DW@WD", ".WWW.", "D.D.D"},
				new char[] {'D', 'W'},
				new net.minecraft.world.level.block.Block[] {Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_PLANKS}),
			"minecraft:totem_of_undying", 1, null);
	private static final Altar PILLAGER_ALTAR = altar(
			new String[] {"..L..", ".C.C.", "L.@.L", ".C.C.", "..L.."},
			build(new String[] {"..L..", ".C.C.", "L.@.L", ".C.C.", "..L.."},
				new char[] {'L', 'C'},
				new net.minecraft.world.level.block.Block[] {Blocks.DARK_OAK_LOG, Blocks.COBBLESTONE}),
			"minecraft:goat_horn", 1, null);
	private static final Altar RAVAGER_ALTAR = altar(
			new String[] {".H.", "HLH", "H@H", "HLH", ".H."},
			build(new String[] {".H.", "HLH", "H@H", "HLH", ".H."},
				new char[] {'H', 'L'},
				new net.minecraft.world.level.block.Block[] {Blocks.HAY_BLOCK, Blocks.DARK_OAK_LOG}),
			"minecraft:saddle", 1, null);
	private static final Altar GREEDY_ALTAR = altar(
			new String[] {"P.P", "C@C", "PCP"},
			build(new String[] {"P.P", "C@C", "PCP"},
				new char[] {'P', 'C'},
				new net.minecraft.world.level.block.Block[] {Blocks.OAK_PLANKS, Blocks.COBBLESTONE}),
			null, 0, "minecraft:emerald_block");

	private record RiteSpec(String name, String kind, String marker, Altar altar, String icon, int glow,
			String sound, ShowFactory show, boolean mobRite) {
	}

	private interface ShowFactory {
		BespokeRiteShows.Show make(Vec3 center);
	}

	private static final RiteSpec BONEWRIGHT = new RiteSpec("skeleton", "minecraft:skeleton", BONEWRIGHT_TAG,
		BONEWRIGHT_ALTAR, "minecraft:bow", 0xE8E4D8, "minecraft:entity.skeleton.ambient",
		BespokeRiteShows.QuiverFills::new, false);
	private static final RiteSpec EVOKER = new RiteSpec("evoker", "minecraft:evoker", EVOKER_TAG,
		EVOKER_ALTAR, "minecraft:totem_of_undying", 0x55FF88, "minecraft:entity.evoker.ambient",
		BespokeRiteShows.UnspokenRite::new, true);
	private static final RiteSpec PILLAGER = new RiteSpec("pillager", "minecraft:pillager", PILLAGER_TAG,
		PILLAGER_ALTAR, "minecraft:crossbow", 0x9B2D2D, "minecraft:event.raid.horn",
		BespokeRiteShows.RaidAnswers::new, false);
	private static final RiteSpec RAVAGER = new RiteSpec("ravager", "minecraft:ravager", RAVAGER_TAG,
		RAVAGER_ALTAR, "minecraft:saddle", 0x6B4A2E, "minecraft:entity.ravager.roar",
		BespokeRiteShows.UnyokedBreaksFree::new, false);
	private static final RiteSpec GREEDY = new RiteSpec("zombie_villager", "minecraft:villager", GREEDY_TAG,
		GREEDY_ALTAR, "minecraft:emerald", 0x50A060, "minecraft:entity.villager.ambient",
		BespokeRiteShows.StallRises::new, false);
	private static final List<RiteSpec> COMMON = List.of(BONEWRIGHT, EVOKER, PILLAGER, RAVAGER, GREEDY);

	private static final class Drop {
		final ServerLevel level;
		final int entityId;
		int ticks = 600;
		final String offering;

		Drop(ServerLevel level, int entityId, String offering) {
			this.level = level;
			this.entityId = entityId;
			this.offering = offering;
		}
	}

	private static final class Ritual {
		final ServerLevel level;
		final String dimension;
		final BlockPos at;
		final RiteSpec rite;
		int tick;
		final BespokeRiteShows.Show show;
		final List<Integer> pieces = new ArrayList<>();

		Ritual(ServerLevel level, String dimension, BlockPos at, RiteSpec rite,
				BespokeRiteShows.Show show, List<Integer> pieces) {
			this.level = level;
			this.dimension = dimension;
			this.at = at;
			this.rite = rite;
			this.show = show;
			this.pieces.addAll(pieces);
		}
	}

	private static final List<Drop> DROPS = new ArrayList<>();
	private static final List<Drop> HOLLOW_DROPS = new ArrayList<>();
	private static final List<Ritual> RITUALS = new ArrayList<>();
	private static final int MAX_DROPS = 48;
	private static final int MAX_RITUALS = 12;
	private static final int RITUAL_TICKS = 110;
	private static final int PIECES = 16;
	private static final AtomicLong SHOW_SEED = new AtomicLong(0x51E04A17L);
	private static long hollowSpawnedCount;

	private static int limit(int value, int lo, int hi) {
		return Math.max(lo, Math.min(hi, value));
	}

	private static int rotatedX(int dx, int dz, int turn) {
		return switch (turn % 4) {
			case 0 -> dx;
			case 1 -> -dz;
			case 2 -> -dx;
			default -> dz;
		};
	}

	private static int rotatedZ(int dx, int dz, int turn) {
		return switch (turn % 4) {
			case 0 -> dz;
			case 1 -> dx;
			case 2 -> -dz;
			default -> -dx;
		};
	}

	private static boolean blockIs(ServerLevel level, BlockPos pos, net.minecraft.world.level.block.Block block) {
		return level.getBlockState(pos).is(block);
	}

	private static int found(ServerLevel level, BlockPos center, Altar altar) {
		if (altar.keystone() != null) {
			Identifier ks = BossUtil.id(altar.keystone());
			if (ks == null) return -1;
			var holder = BuiltInRegistries.BLOCK.getOptional(ks).orElse(null);
			if (holder == null || !level.getBlockState(center).is(holder)) return -1;
		}
		for (int turn = 0; turn < 4; turn++) {
			boolean ok = true;
			for (Cell cell : altar.cells()) {
				BlockPos pos = center.offset(rotatedX(cell.dx, cell.dz, turn), 0, rotatedZ(cell.dx, cell.dz, turn));
				if (!blockIs(level, pos, cell.block())) {
					ok = false;
					break;
				}
			}
			if (ok) return turn;
		}
		return -1;
	}

	private static void consumeAltar(ServerLevel level, BlockPos center, Altar altar, int turn) {
		for (Cell cell : altar.cells()) {
			BlockPos pos = center.offset(rotatedX(cell.dx, cell.dz, turn), 0, rotatedZ(cell.dx, cell.dz, turn));
			if (level.getBlockState(pos).is(cell.block())) level.destroyBlock(pos, false);
		}
		if (altar.keystone() != null) {
			Identifier ks = BossUtil.id(altar.keystone());
			if (ks != null) {
				var holder = BuiltInRegistries.BLOCK.getOptional(ks).orElse(null);
				if (holder != null && level.getBlockState(center).is(holder)) level.destroyBlock(center, false);
			}
		}
	}

	private static int offeringCount(RiteSpec rite) {
		if (rite.mobRite()) return rite.altar().offeringCount();
		BespokeConfig cfg = new BespokeConfig(rite.name());
		return limit(cfg.i("rite", "offerings", rite.altar().offeringCount()), 1, 256);
	}

	private static Item itemFor(String id) {
		Identifier rid = BossUtil.id(id);
		if (rid == null) return null;
		return BuiltInRegistries.ITEM.getOptional(rid).orElse(null);
	}

	private static ItemEntity[] offeringAt(ServerLevel level, BlockPos at, String itemId, int needed) {
		Item wanted = itemFor(itemId);
		if (wanted == null) return null;
		AABB box = new AABB(at.getX() - 0.6, at.getY() - 0.6, at.getZ() - 0.6,
			at.getX() + 1.6, at.getY() + 1.6, at.getZ() + 1.6);
		List<ItemEntity> near = level.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive);
		int total = 0;
		List<ItemEntity> used = new ArrayList<>();
		int scanned = 0;
		for (ItemEntity e : near) {
			if (scanned++ >= 32 || total >= needed) break;
			ItemStack stack = e.getItem();
			if (stack.getCount() > 0 && stack.is(wanted)) {
				total += stack.getCount();
				used.add(e);
			}
		}
		if (total < needed) return null;
		return used.toArray(new ItemEntity[0]);
	}

	/** Ticks pending rites, watched drops and the Hollow Lord's flesh shows for {@code level}. */
	public static void tick(ServerLevel level) {
		if (level == null) return;
		tickHollowOfferings(level);
		tickRituals(level);
		tickDrops(level);
		BespokeRiteShows.tickHollow(level);
		BespokeDeathFx.tick(level);
		EnderDragonBoss.tickFinales(level);
	}

	private static void tickHollowOfferings(ServerLevel level) {
		if (!HOLLOW_DROPS.isEmpty()) {
			List<Drop> keep = new ArrayList<>();
			List<Drop> watching = new ArrayList<>(HOLLOW_DROPS);
			HOLLOW_DROPS.clear();
			for (Drop drop : watching) {
				if (drop.level != level) {
					keep.add(drop);
					continue;
				}
				drop.ticks--;
				if (drop.ticks <= 0) continue;
				Entity e = level.getEntity(drop.entityId);
				if (!(e instanceof ItemEntity item)) continue;
				BlockPos pos = item.blockPosition();
				int y = item.position().y < pos.getY() ? pos.getY() - 1 : pos.getY();
				// Rust uses the item's floor position directly.
				BlockPos at = new BlockPos((int) Math.floor(item.getX()), (int) Math.floor(item.getY()),
					(int) Math.floor(item.getZ()));
				int turn = found(level, at, HOLLOW_ALTAR);
				if (turn >= 0) {
					Item wanted = itemFor("minecraft:rotten_flesh");
					AABB box = new AABB(at.getX() - 0.5, at.getY() - 0.5, at.getZ() - 0.5,
						at.getX() + 1.5, at.getY() + 1.5, at.getZ() + 1.5);
					int total = 0;
					List<ItemEntity> flesh = new ArrayList<>();
					for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive)) {
						if (wanted != null && it.getItem().is(wanted)) {
							total += it.getItem().getCount();
							flesh.add(it);
						}
					}
					if (total >= HOLLOW_ALTAR.offeringCount()) {
						for (ItemEntity f : flesh) f.discard();
						consumeAltar(level, at, HOLLOW_ALTAR, turn);
						Vec3 center = new Vec3(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5);
						BespokeRiteShows.startHollowSpawn(level, center);
						hollowSpawnedCount++;
						continue;
					}
				}
				keep.add(drop);
			}
			HOLLOW_DROPS.addAll(keep);
		}
	}

	private static void tickDrops(ServerLevel level) {
		if (DROPS.isEmpty()) return;
		List<Drop> keep = new ArrayList<>();
		List<Drop> watching = new ArrayList<>(DROPS);
		DROPS.clear();
		for (Drop drop : watching) {
			if (drop.level != level) {
				keep.add(drop);
				continue;
			}
			drop.ticks--;
			if (drop.ticks <= 0) continue;
			if (drop.ticks % 2 == 0) {
				keep.add(drop);
				continue;
			}
			Entity e = level.getEntity(drop.entityId);
			if (!(e instanceof ItemEntity item)) continue;
			BlockPos at = item.blockPosition();
			boolean started = false;
			for (RiteSpec rite : COMMON) {
				if (rite.altar().offering() == null || !rite.altar().offering().equals(drop.offering)) continue;
				int turn = found(level, at, rite.altar());
				if (turn < 0) continue;
				int need = offeringCount(rite);
				ItemEntity[] items = offeringAt(level, at, drop.offering, need);
				if (items == null) continue;
				if (RITUALS.size() >= MAX_RITUALS) continue;
				consumeAltar(level, at, rite.altar(), turn);
				for (ItemEntity used : items) used.discard();
				start(level, at, rite);
				started = true;
				break;
			}
			if (!started) keep.add(drop);
		}
		DROPS.addAll(keep);
	}

	public static boolean onItem(ServerLevel level, ItemEntity item) {
		if (level == null || item == null || !item.isAlive()) return false;
		ItemStack stack = item.getItem();
		if (stack.isEmpty()) return false;
		Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
		if (itemId == null) return false;
		String id = itemId.toString();
		if ("minecraft:rotten_flesh".equals(id)) {
			boolean present = false;
			for (Drop d : HOLLOW_DROPS) {
				if (d.level == level && d.entityId == item.getId()) {
					present = true;
					break;
				}
			}
			if (!present) HOLLOW_DROPS.add(new Drop(level, item.getId(), id));
			return false;
		}
		boolean watched = false;
		for (RiteSpec rite : COMMON) {
			if (rite.altar().offering() != null && rite.altar().offering().equals(id)) {
				watched = true;
				break;
			}
		}
		if (!watched) return false;
		if (DROPS.size() >= MAX_DROPS) return false;
		for (Drop d : DROPS) {
			if (d.level == level && d.entityId == item.getId()) return false;
		}
		DROPS.add(new Drop(level, item.getId(), id));
		return false;
	}

	private static void start(ServerLevel level, BlockPos at, RiteSpec rite) {
		String dimension = BossUtil.dimensionId(level);
		double centerY = at.getY() + (rite.mobRite() ? 0.6 : 0.5);
		Vec3 center = new Vec3(at.getX() + 0.5, centerY, at.getZ() + 0.5);
		Vec3 ground = new Vec3(center.x, at.getY() + 0.05, center.z);
		String styleKey = rite.name();
		double radius = Magic.radius(styleKey);
		BespokeRiteShows.Show show = rite.show() == null ? null : rite.show().make(center);
		int length = show == null ? RITUAL_TICKS : Math.max(1, show.length());
		Cine.play(dimension, new BespokeMagic.MagicCircle(ground, styleKey, length).withSound().sized(radius));
		Cine.play(dimension, new BespokeMagic.Sigil(ground, styleKey, length, radius));
		if (show != null) {
			RITUALS.add(new Ritual(level, dimension, at, rite, show, List.of()));
			return;
		}
		List<Integer> pieces = new ArrayList<>();
		for (int piece = 0; piece < PIECES; piece++) {
			Vec3 here = startAt(center, piece);
			CompoundTag nbt = Fx.itemDisplay(rite.icon(), 1.1f, rite.glow(), 4);
			Entity e = Fx.summonHelper(level, "minecraft:item_display", here, nbt);
			if (e != null) pieces.add(e.getId());
		}
		KitCore.sound(level, rite.sound(), center, 5.0f, 0.6f);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 50, 1.6, 1.6, 1.6, 0.08);
		level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z, 40, 1.2, 1.2, 1.2, 0.06);
		RITUALS.add(new Ritual(level, dimension, at, rite, null, pieces));
	}

	private static Vec3 startAt(Vec3 center, int piece) {
		double angle = piece / (double) PIECES * Math.PI * 2.0 + 0.5;
		double radius = 3.2 + (piece % 4) * 0.35;
		return new Vec3(center.x + Math.cos(angle) * radius,
			center.y - 1.0 + (piece % 5) * 0.5,
			center.z + Math.sin(angle) * radius);
	}

	private static Vec3 bodyAt(Vec3 center, int piece) {
		double[][] body = {
			{0.0, 3.4, 0.0}, {0.0, 2.2, 0.0}, {-1.0, 2.2, 0.0},
			{1.0, 2.2, 0.0}, {-0.5, 0.9, 0.0}, {0.5, 0.9, 0.0}
		};
		double[] p = body[piece % body.length];
		return new Vec3(center.x + p[0], center.y + p[1], center.z + p[2]);
	}

	private static void tickRituals(ServerLevel level) {
		if (RITUALS.isEmpty()) return;
		List<Ritual> keep = new ArrayList<>();
		List<Ritual> running = new ArrayList<>(RITUALS);
		RITUALS.clear();
		for (Ritual ritual : running) {
			if (ritual.level != level) {
				keep.add(ritual);
				continue;
			}
			if (ritual.show != null) {
				Vec3 center = new Vec3(ritual.at.getX() + 0.5,
					ritual.at.getY() + (ritual.rite.mobRite() ? 0.6 : 0.5), ritual.at.getZ() + 0.5);
				if (ritual.tick < ritual.show.length()) {
					Rng rng = new Rng(SHOW_SEED.getAndAdd(0x9E3779B9L));
					try {
						ritual.show.tick(level, ritual.dimension, ritual.tick, rng);
					} catch (Throwable ignored) {
					}
					ritual.tick++;
					keep.add(ritual);
					continue;
				}
				Vec3 feet = ritual.rite.mobRite()
					? new Vec3(center.x, center.y - 0.6, center.z) : center;
				BespokeMagic.castSound(level, feet);
				Entity boss = summon(level, ritual.rite.kind(), feet, List.of(ritual.rite.marker(), RITE_TAG));
				Rng rng = new Rng(SHOW_SEED.getAndAdd(0x9E3779B9L));
				try {
					ritual.show.finale(level, ritual.dimension, boss, rng);
				} catch (Throwable ignored) {
				}
				ritual.show.cleanUp(level);
				continue;
			}
			ritual.tick++;
			Vec3 center = new Vec3(ritual.at.getX() + 0.5, ritual.at.getY() + 0.5,
				ritual.at.getZ() + 0.5);
			double p = Math.min(1.0, ritual.tick / (double) RITUAL_TICKS);
			double pull = p * p;
			for (int piece = 0; piece < ritual.pieces.size(); piece++) {
				Entity display = level.getEntity(ritual.pieces.get(piece));
				if (display == null) continue;
				Vec3 start = startAt(center, piece);
				Vec3 target = bodyAt(center, piece);
				double wobble = (1.0 - pull) * 0.5;
				double angle = piece / (double) PIECES * Math.PI * 2.0 + ritual.tick * 0.24;
				Vec3 at = new Vec3(
					start.x + (target.x - start.x) * pull + Math.cos(angle) * wobble,
					start.y + (target.y - start.y) * pull,
					start.z + (target.z - start.z) * pull + Math.sin(angle) * wobble);
				display.setYRot(ritual.tick * 22.0f + piece * 31.0f);
				display.setXRot(0f);
				display.teleportTo(at.x, at.y, at.z);
			}
			if (ritual.tick % 3 == 0) {
				level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z, 5, 1.6, 1.2, 1.6, 0.03);
			}
			if (ritual.tick % 10 == 0) {
				List<Vec3> ring = KitCore.ring(new Vec3(center.x, center.y + 0.2, center.z),
					3.5 * (1.0 - pull * 0.7), 12, ritual.tick * 0.2);
				KitCore.drawAt(level, Look.of("minecraft:sculk_soul"), ring);
			}
			if (ritual.tick % 20 == 0 && ritual.tick < RITUAL_TICKS - 10) {
				Vec3 top = new Vec3(center.x, center.y + 16.0, center.z);
				Vec3 bottom = new Vec3(center.x, center.y + 0.3, center.z);
				KitCore.drawAt(level, Look.of("minecraft:electric_spark"), KitCore.line(top, bottom, 28));
				level.sendParticles(ParticleTypes.LARGE_SMOKE, bottom.x, bottom.y, bottom.z,
					20, 0.8, 0.8, 0.8, 0.05);
				KitCore.sound(level, "minecraft:entity.lightning_bolt.thunder", center, 4.0f, 0.7f);
			}
			if (ritual.tick >= RITUAL_TICKS) {
				Vec3 feet = new Vec3(center.x, ritual.at.getY() + 1.0, center.z);
				BespokeMagic.castSound(level, feet);
				summon(level, ritual.rite.kind(), feet, List.of(ritual.rite.marker()));
				for (int id : ritual.pieces) {
					Entity e = level.getEntity(id);
					if (e != null) Fx.discardHelper(level, e);
				}
				KitCore.sound(level, ritual.rite.sound(), center, 5.0f, 0.5f);
				level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 80, 2.2, 2.2, 2.2, 0.1);
				level.sendParticles(ParticleTypes.SOUL, center.x, center.y, center.z, 50, 1.8, 1.8, 1.8, 0.1);
				level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, 1.0, 1.0, 1.0, 0.0);
				continue;
			}
			keep.add(ritual);
		}
		RITUALS.addAll(keep);
	}

	private static Entity summon(ServerLevel level, String kind, Vec3 at, List<String> tags) {
		Identifier id = BossUtil.id(kind);
		if (id == null) return null;
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
		if (type == null) return null;
		CompoundTag nbt = new CompoundTag();
		nbt.putBoolean("PersistenceRequired", true);
		ListTag list = new ListTag();
		for (String tag : tags) list.add(StringTag.valueOf(tag));
		nbt.put("Tags", list);
		Entity e = Fx.summon(level, kind, at, nbt);
		if (e instanceof LivingEntity living) {
			if (living instanceof Mob mob) {
				for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
						EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND}) {
					try {
						mob.setDropChance(slot, 0.0f);
					} catch (Throwable ignored) {
					}
				}
			}
		}
		return e;
	}

	/** A player placed a block after the rest is laid: an emerald block wakes the Greedy Villager. */
	public static boolean placeKeystone(ServerLevel level, BlockPos pos) {
		if (level == null || pos == null) return false;
		if (RITUALS.size() >= MAX_RITUALS) return false;
		String blockId = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
		for (RiteSpec rite : COMMON) {
			if (rite.altar().keystone() == null || !rite.altar().keystone().equals(blockId)) continue;
			int turn = found(level, pos, rite.altar());
			if (turn < 0) continue;
			consumeAltar(level, pos, rite.altar(), turn);
			start(level, pos, rite);
			return true;
		}
		return false;
	}

	/** Removes every tagged helper on server stop and clears pending rituals/drops. */
	public static void cleanupAll(ServerLevel level) {
		if (level != null) {
			AABB box = new AABB(-3.0e7, -2000, -3.0e7, 3.0e7, 2000, 3.0e7);
			for (Entity e : level.getEntities((Entity) null, box,
					en -> en.entityTags().contains(BespokeUtil.HELPER_TAG)
						|| en.entityTags().contains(BespokeUtil.FX_TAG))) {
				e.discard();
			}
		}
		List<Ritual> running = new ArrayList<>(RITUALS);
		RITUALS.clear();
		for (Ritual ritual : running) {
			if (level != null && ritual.level != level) {
				RITUALS.add(ritual);
				continue;
			}
			if (ritual.show != null) {
				try {
					ritual.show.cleanUp(level != null ? level : ritual.level);
				} catch (Throwable ignored) {
				}
			}
			for (int id : ritual.pieces) {
				ServerLevel lv = level != null ? level : ritual.level;
				Entity e = lv == null ? null : lv.getEntity(id);
				if (e != null) e.discard();
			}
		}
		if (level == null) {
			HOLLOW_DROPS.clear();
			DROPS.clear();
			BespokeRiteShows.cleanHollow();
			BespokeDeathFx.cleanAll();
			EnderDragonBoss.clearFinales();
		} else {
			HOLLOW_DROPS.removeIf(d -> d.level == level);
			DROPS.removeIf(d -> d.level == level);
		}
	}

	/** Convenience: creates a marked boss directly (used by commands/tests and engine hooks). */
	public static LivingEntity summonMarked(ServerLevel level,
			EntityType<? extends Mob> type, Vec3 pos, String tag) {
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		if (mob == null) return null;
		mob.addTag(tag);
		mob.setPos(pos.x, pos.y, pos.z);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}
}
