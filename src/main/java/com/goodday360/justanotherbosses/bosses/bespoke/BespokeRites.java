package com.goodday360.justanotherbosses.bosses.bespoke;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Altar rites for the bespoke bosses. The engine (or a future mixin) can call
 * {@link #tick(ServerLevel)} each server tick, {@link #onItem(ItemEntity)} from item tick, and
 * {@link #placeKeystone(ServerLevel, BlockPos)} after a block placement.
 */
public final class BespokeRites {
	private BespokeRites() {
	}

	private record Cell(int dx, int dz, net.minecraft.world.level.block.Block block) {
	}

	private static boolean matches(ServerLevel level, BlockPos center, List<Cell> cells, int turn) {
		int[][] rot = {{1, 0, 0, 1}, {0, -1, 1, 0}, {-1, 0, 0, -1}, {0, 1, -1, 0}};
		for (Cell c : cells) {
			int x = c.dx, z = c.dz;
			for (int i = 0; i < turn; i++) {
				int nx = rot[0][0] * x + rot[0][1] * z;
				int nz = rot[1][0] * x + rot[1][1] * z;
				x = nx;
				z = nz;
			}
			BlockState state = level.getBlockState(center.offset(x, 0, z));
			if (!state.is(c.block)) return false;
		}
		return true;
	}

	private static int findTurn(ServerLevel level, BlockPos center, List<Cell> cells) {
		for (int turn = 0; turn < 4; turn++) if (matches(level, center, cells, turn)) return turn;
		return -1;
	}

	private static void consume(ServerLevel level, BlockPos center, List<Cell> cells, int turn) {
		int[][] rot = {{1, 0, 0, 1}, {0, -1, 1, 0}, {-1, 0, 0, -1}, {0, 1, -1, 0}};
		for (Cell c : cells) {
			int x = c.dx, z = c.dz;
			for (int i = 0; i < turn; i++) {
				int nx = rot[0][0] * x + rot[0][1] * z;
				int nz = rot[1][0] * x + rot[1][1] * z;
				x = nx;
				z = nz;
			}
			level.destroyBlock(center.offset(x, 0, z), false);
		}
	}

	private static final List<Cell> HOLLOW_CELLS = List.of(
			new Cell(-1, -1, Blocks.SOUL_SAND), new Cell(0, -1, Blocks.GOLD_BLOCK), new Cell(1, -1, Blocks.SOUL_SAND),
			new Cell(-1, 0, Blocks.GOLD_BLOCK), new Cell(1, 0, Blocks.GOLD_BLOCK),
			new Cell(-1, 1, Blocks.SOUL_SAND), new Cell(0, 1, Blocks.GOLD_BLOCK), new Cell(1, 1, Blocks.SOUL_SAND));

	private static final List<Cell> BONEWRIGHT_CELLS = buildBonewright();

	private static List<Cell> buildBonewright() {
		String[] rows = {"B.B.B", ".D.D.", "B.@.B", ".D.D.", "B.B.B"};
		java.util.ArrayList<Cell> out = new java.util.ArrayList<>();
		for (int r = 0; r < rows.length; r++) {
			for (int c = 0; c < rows[r].length(); c++) {
				char ch = rows[r].charAt(c);
				if (ch == 'B') out.add(new Cell(c - 2, r - 2, Blocks.BONE_BLOCK));
				else if (ch == 'D') out.add(new Cell(c - 2, r - 2, Blocks.DEEPSLATE_DIAMOND_ORE));
			}
		}
		return out;
	}

	private static final List<Cell> GREEDY_CELLS = List.of(
			new Cell(-1, -1, Blocks.OAK_PLANKS), new Cell(1, -1, Blocks.OAK_PLANKS),
			new Cell(-1, 0, Blocks.COBBLESTONE), new Cell(1, 0, Blocks.COBBLESTONE),
			new Cell(-1, 1, Blocks.OAK_PLANKS), new Cell(0, 1, Blocks.COBBLESTONE), new Cell(1, 1, Blocks.OAK_PLANKS));

	public static final String HOLLOW_TAG = "just_another_bosses.hollow_king";
	public static final String BONEWRIGHT_TAG = "just_another_bosses.bonewright";
	public static final String GREEDY_TAG = "just_another_bosses.zombie_villager";
	public static final String PILLAGER_TAG = "just_another_bosses.pillager";
	public static final String RAVAGER_TAG = "just_another_bosses.ravager";

	private static final List<Cell> PILLAGER_CELLS = buildPillager();
	private static final List<Cell> RAVAGER_CELLS = buildRavager();

	private static List<Cell> buildPillager() {
		String[] rows = {"..L..", ".C.C.", "L.@.L", ".C.C.", "..L.."};
		java.util.ArrayList<Cell> out = new java.util.ArrayList<>();
		for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[r].length(); c++) {
			char ch = rows[r].charAt(c);
			if (ch == 'L') out.add(new Cell(c - 2, r - 2, Blocks.DARK_OAK_LOG));
			else if (ch == 'C') out.add(new Cell(c - 2, r - 2, Blocks.COBBLESTONE));
		}
		return out;
	}

	private static List<Cell> buildRavager() {
		String[] rows = {".H.", "HLH", "H@H", "HLH", ".H."};
		java.util.ArrayList<Cell> out = new java.util.ArrayList<>();
		for (int r = 0; r < rows.length; r++) for (int c = 0; c < rows[r].length(); c++) {
			char ch = rows[r].charAt(c);
			if (ch == 'H') out.add(new Cell(c - 1, r - 2, Blocks.HAY_BLOCK));
			else if (ch == 'L') out.add(new Cell(c - 1, r - 2, Blocks.DARK_OAK_LOG));
		}
		return out;
	}

	private static int tickClock;

	/** Called from a tick loop over loaded players; checks dropped offerings and keystones. */
	public static void tick(ServerLevel level) {
		if (++tickClock % 10 != 0) return;
		for (ServerPlayer player : level.players()) {
			AABB box = player.getBoundingBox().inflate(48, 24, 48);
			for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
				if (item.isAlive()) onItem(level, item);
			}
		}
	}

	public static boolean onItem(ServerLevel level, ItemEntity item) {
		if (item == null || !item.isAlive()) return false;
		ItemStack stack = item.getItem();
		BlockPos center = item.blockPosition();
		// The item may be a little above the altar middle.
		for (int dy = 0; dy >= -2; dy--) {
			BlockPos at = center.offset(0, dy, 0);
			if (tryHollow(level, at, item, stack)) return true;
			if (tryBonewright(level, at, item, stack)) return true;
			if (tryPillager(level, at, item, stack)) return true;
			if (tryRavager(level, at, item, stack)) return true;
		}
		return false;
	}

	private static boolean consumeNearby(ServerLevel level, BlockPos at, Item wanted, int needed, ItemEntity trigger) {
		if (!trigger.getItem().is(wanted)) return false;
		net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(at.getX() - 1.5, at.getY() - 0.5, at.getZ() - 1.5,
				at.getX() + 2.5, at.getY() + 2.5, at.getZ() + 2.5);
		List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, box, en -> en.isAlive() && en.getItem().is(wanted));
		int total = 0;
		for (ItemEntity en : items) total += en.getItem().getCount();
		if (total < needed) return false;
		int left = needed;
		for (ItemEntity en : items) {
			if (left <= 0) break;
			int take = Math.min(left, en.getItem().getCount());
			left -= take;
			if (take >= en.getItem().getCount()) en.discard();
			else en.getItem().shrink(take);
		}
		return true;
	}

	private static boolean tryHollow(ServerLevel level, BlockPos at, ItemEntity item, ItemStack stack) {
		if (!stack.is(Items.ROTTEN_FLESH) || stack.getCount() < 1) return false;
		int turn = findTurn(level, at, HOLLOW_CELLS);
		if (turn < 0) return false;
		if (!consumeNearby(level, at, Items.ROTTEN_FLESH, 64, item)) return false;
		consume(level, at, HOLLOW_CELLS, turn);
		Mob boss = (Mob) EntityTypes.ZOMBIE.create(level, EntitySpawnReason.TRIGGERED);
		if (boss == null) return true;
		boss.addTag(HOLLOW_TAG);
		boss.setPos(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		boss.setPersistenceRequired();
		level.addFreshEntity(boss);
		BespokeUtil.sound(level, at.getX(), at.getY(), at.getZ(), SoundEvents.ZOMBIE_AMBIENT, 4.0f, 0.5f);
		BespokeUtil.particles(level, net.minecraft.core.particles.ParticleTypes.SOUL, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 60, 1.2, 1.5, 1.2, 0.08);
		BespokeUtil.chatNear(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 32, "The altar drinks the offering. A lord answers.");
		return true;
	}

	private static boolean tryBonewright(ServerLevel level, BlockPos at, ItemEntity item, ItemStack stack) {
		if (!stack.is(Items.SPECTRAL_ARROW) || stack.getCount() < 1) return false;
		int turn = findTurn(level, at, BONEWRIGHT_CELLS);
		if (turn < 0) return false;
		if (!consumeNearby(level, at, Items.SPECTRAL_ARROW, 16, item)) return false;
		consume(level, at, BONEWRIGHT_CELLS, turn);
		Mob boss = (Mob) EntityTypes.SKELETON.create(level, EntitySpawnReason.TRIGGERED);
		if (boss == null) return true;
		boss.addTag(BONEWRIGHT_TAG);
		boss.setPos(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		boss.setPersistenceRequired();
		level.addFreshEntity(boss);
		BespokeUtil.sound(level, at.getX(), at.getY(), at.getZ(), SoundEvents.SKELETON_AMBIENT, 4.0f, 0.5f);
		BespokeUtil.particles(level, net.minecraft.core.particles.ParticleTypes.CRIT, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 60, 1.2, 1.5, 1.2, 0.08);
		BespokeUtil.chatNear(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 32, "The arrows fan out. The Bonewright takes up his watch.");
		return true;
	}


	private static boolean tryPillager(ServerLevel level, BlockPos at, ItemEntity item, ItemStack stack) {
		if (!stack.is(Items.GOAT_HORN) || stack.getCount() < 1) return false;
		int turn = findTurn(level, at, PILLAGER_CELLS);
		if (turn < 0) return false;
		item.discard();
		consume(level, at, PILLAGER_CELLS, turn);
		Mob boss = (Mob) EntityTypes.PILLAGER.create(level, EntitySpawnReason.TRIGGERED);
		if (boss == null) return true;
		boss.addTag(PILLAGER_TAG);
		boss.setPos(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		boss.setPersistenceRequired();
		level.addFreshEntity(boss);
		BespokeUtil.sound(level, at.getX(), at.getY(), at.getZ(), SoundEvents.RAID_HORN, 4.0f, 0.8f);
		BespokeUtil.particles(level, net.minecraft.core.particles.ParticleTypes.SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 40, 1.2, 1.5, 1.2, 0.05);
		BespokeUtil.chatNear(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 32, "The Long Toll sounds. The Raid Captain answers.");
		return true;
	}

	private static boolean tryRavager(ServerLevel level, BlockPos at, ItemEntity item, ItemStack stack) {
		if (!stack.is(Items.SADDLE) || stack.getCount() < 1) return false;
		int turn = findTurn(level, at, RAVAGER_CELLS);
		if (turn < 0) return false;
		item.discard();
		consume(level, at, RAVAGER_CELLS, turn);
		Mob boss = (Mob) EntityTypes.RAVAGER.create(level, EntitySpawnReason.TRIGGERED);
		if (boss == null) return true;
		boss.addTag(RAVAGER_TAG);
		boss.setPos(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		boss.setPersistenceRequired();
		level.addFreshEntity(boss);
		BespokeUtil.sound(level, at.getX(), at.getY(), at.getZ(), SoundEvents.RAVAGER_ROAR, 4.0f, 0.7f);
		BespokeUtil.particles(level, net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 40, 1.2, 1.5, 1.2, 0.05);
		BespokeUtil.chatNear(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 32, "The Unyoked Ravager rises at the call.");
		return true;
	}

	/** Engine hook: after a player places a block, pass its position. */
	public static boolean placeKeystone(ServerLevel level, BlockPos pos) {
		if (!level.getBlockState(pos).is(Blocks.EMERALD_BLOCK)) return false;
		int turn = findTurn(level, pos, GREEDY_CELLS);
		if (turn < 0) return false;
		consume(level, pos, GREEDY_CELLS, turn);
		level.destroyBlock(pos, false);
		Mob boss = (Mob) EntityTypes.VILLAGER.create(level, EntitySpawnReason.TRIGGERED);
		if (boss == null) return true;
		boss.addTag(GREEDY_TAG);
		boss.setPos(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
		boss.setPersistenceRequired();
		level.addFreshEntity(boss);
		BespokeUtil.sound(level, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.VILLAGER_AMBIENT, 4.0f, 0.7f);
		BespokeUtil.particles(level, net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 40, 1.0, 1.2, 1.0, 0.05);
		BespokeUtil.chatNear(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 32, "The stall rises. Someone is still waiting for a customer.");
		return true;
	}

	/** Removes every tagged helper on server stop. */
	public static void cleanupAll(ServerLevel level) {
		AABB box = new AABB(-3.0e7, -2000, -3.0e7, 3.0e7, 2000, 3.0e7);
		for (Entity e : level.getEntities((Entity) null, box, en -> en.entityTags().contains(BespokeUtil.HELPER_TAG) || en.entityTags().contains(BespokeUtil.FX_TAG))) e.discard();
	}

	/** Convenience: creates a marked boss directly (used by commands/tests and engine hooks). */
	public static LivingEntity summonMarked(ServerLevel level, EntityType<? extends Mob> type, Vec3 pos, String tag) {
		Mob mob = (Mob) type.create(level, EntitySpawnReason.COMMAND);
		if (mob == null) return null;
		mob.addTag(tag);
		mob.setPos(pos.x, pos.y, pos.z);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}
}
