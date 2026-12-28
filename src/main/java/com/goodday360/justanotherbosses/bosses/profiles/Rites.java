package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Altar matching, offering/keystone triggers and the rite's short summoning show. */
final class Rites {
	private record Pending(ServerLevel level, Vec3 at, BlockPos center, BossProfile profile, List<BlockPos> cells,
			int delay, int total) {
	}

	private static final List<Pending> PENDING = new ArrayList<>();

	private Rites() {
	}

	static void onItem(ServerLevel level, ItemEntity item) {
		if (level == null || item == null || item.isRemoved()) return;
		ItemStack stack = item.getItem();
		if (stack.isEmpty()) return;
		List<BossProfile> profiles = BossesProfiles.allProfiles();
		BlockPos base = item.blockPosition();
		for (BossProfile profile : profiles) {
			AltarSpec altar = profile.altar;
			if (altar == null || !altar.offering()) continue;
			Item want = BuiltInRegistries.ITEM.getValue(Identifier.parse(altar.triggerItem()));
			if (want == null || stack.getItem() != want) continue;
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					for (int dz = -1; dz <= 1; dz++) {
						BlockPos center = base.offset(dx, dy, dz);
						List<BlockPos> cells = match(level, center, altar);
						if (cells == null) continue;
						int have = countOffering(level, center, want);
						if (have < altar.triggerCount()) continue;
						if (consumeOffering(level, center, want, altar.triggerCount())) {
							trigger(level, center, profile, cells, false);
							return;
						}
					}
				}
			}
		}
	}

	static void onPlace(ServerLevel level, BlockPos pos, BlockState state) {
		if (level == null || pos == null || state == null) return;
		String placed = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString();
		for (BossProfile profile : BossesProfiles.allProfiles()) {
			AltarSpec altar = profile.altar;
			if (altar == null || altar.keystone() == null) continue;
			if (!altar.keystone().equals(placed)) continue;
			List<BlockPos> cells = match(level, pos, altar);
			if (cells == null) continue;
			trigger(level, pos, profile, cells, true);
			return;
		}
	}

	private static void trigger(ServerLevel level, BlockPos center, BossProfile profile, List<BlockPos> cells,
			boolean keystone) {
		for (Pending p : PENDING) {
			if (p.center().equals(center) && p.profile() == profile) return;
		}
		List<BlockPos> clear = new ArrayList<>(cells);
		if (keystone) clear.add(center);
		Vec3 at = new Vec3(center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5);
		int delay = 36;
		PENDING.add(new Pending(level, at, center, profile, clear, delay, delay));
		ProfileFx.sound(level, at.x, at.y, at.z, "minecraft:block.beacon.activate", 2.0f, 0.6f);
		ProfileFx.circle(level, new Vec3(at.x, center.getY(), at.z), 2.0, profile.colorLock);
	}

	static void tick(MinecraftServer server) {
		if (server == null || PENDING.isEmpty()) return;
		List<Pending> copy = new ArrayList<>(PENDING);
		PENDING.clear();
		for (Pending p : copy) {
			ServerLevel level = p.level();
			if (level == null || level.getServer() == null) continue;
			int left = p.delay() - 1;
			Vec3 at = p.at();
			double t = 1.0 - (double) Math.max(0, left) / Math.max(1, p.total());
			double radius = 0.6 + t * 2.6;
			ProfileFx.circle(level, new Vec3(at.x, p.center().getY() + 0.2, at.z), radius, p.profile().colorLock);
			if (left % 8 == 0) {
				level.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL, at.x, at.y + 0.6, at.z, 10, 0.4, 0.6, 0.4, 0.05);
				ProfileFx.sound(level, at.x, at.y, at.z, "minecraft:block.beacon.ambient", 1.2f, (float) (0.8 + t * 0.5));
			}
			if (left > 0) {
				PENDING.add(new Pending(p.level(), p.at(), p.center(), p.profile(), p.cells(), left, p.total()));
				continue;
			}
			for (BlockPos cell : p.cells()) {
				if (!level.getBlockState(cell).isAir()) level.destroyBlock(cell, false);
			}
			if (!spawn(level, at, p.profile())) {
				PENDING.add(new Pending(p.level(), p.at(), p.center(), p.profile(), p.cells(), 20, p.total()));
			}
		}
	}

	private static boolean spawn(ServerLevel level, Vec3 at, BossProfile profile) {
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(profile.kind));
		if (type == null) return false;
		Entity entity = type.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (entity == null) return false;
		entity.setPos(at.x, at.y, at.z);
		entity.addTag(profile.marker);
		if (BossesProfiles.isDelegatedToBespoke(profile.kind)) {
			String tag = BossesProfiles.bespokeTag(profile.kind);
			if (tag != null && !tag.equals(profile.marker)) entity.addTag(tag);
		} else {
			entity.addTag("just_another_bosses.phase_1");
		}
		entity.addTag("just_another_bosses.rite");
		if (entity instanceof Mob mob) mob.setPersistenceRequired();
		boolean added = level.addFreshEntity(entity);
		if (added) {
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.8, at.z, 1, 0, 0, 0, 0);
			ProfileFx.sound(level, at.x, at.y, at.z, "minecraft:entity.wither.spawn", 3.0f, 0.7f);
			ProfileFx.sound(level, at.x, at.y, at.z, profile.sound, 3.0f, 0.6f);
		}
		return added;
	}

	static void forget() {
		PENDING.clear();
	}

	static List<BlockPos> match(ServerLevel level, BlockPos center, AltarSpec altar) {
		String[] rows = altar.rows();
		if (rows == null || rows.length == 0) return null;
		int n = rows.length;
		int mid = n / 2;
		for (int rot = 0; rot < 4; rot++) {
			List<BlockPos> cells = new ArrayList<>();
			boolean ok = true;
			for (int r = 0; r < n && ok; r++) {
				String row = rows[r];
				for (int c = 0; c < row.length(); c++) {
					char ch = row.charAt(c);
					if (ch == '.' || ch == '@') continue;
					int dx = c - mid;
					int dz = r - mid;
					for (int k = 0; k < rot; k++) {
						int nx = -dz;
						int nz = dx;
						dx = nx;
						dz = nz;
					}
					String want = altar.key().get(ch);
					if (want == null) {
						ok = false;
						break;
					}
					Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(want));
					BlockPos pos = center.offset(dx, 0, dz);
					if (block == null || level.getBlockState(pos).getBlock() != block) {
						ok = false;
						break;
					}
					cells.add(pos);
				}
			}
			if (ok) return cells;
		}
		return null;
	}

	private static int countOffering(ServerLevel level, BlockPos center, Item item) {
		int total = 0;
		AABB box = new AABB(center).inflate(1.6, 1.5, 1.6);
		for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && e.getItem().getItem() == item)) {
			total += e.getItem().getCount();
		}
		return total;
	}

	private static boolean consumeOffering(ServerLevel level, BlockPos center, Item item, int count) {
		AABB box = new AABB(center).inflate(1.6, 1.5, 1.6);
		int left = count;
		for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && e.getItem().getItem() == item)) {
			if (left <= 0) break;
			ItemStack stack = e.getItem();
			int take = Math.min(left, stack.getCount());
			stack.shrink(take);
			left -= take;
			if (stack.isEmpty()) e.discard();
			else e.setItem(stack);
		}
		return left <= 0;
	}

	static List<String> allAltarNames() {
		List<String> out = new ArrayList<>();
		for (BossProfile p : BossesProfiles.allProfiles()) {
			if (p.altar != null) out.add(p.name);
		}
		return out;
	}

	static Map<Character, String> emptyKey() {
		return Map.of();
	}
}
