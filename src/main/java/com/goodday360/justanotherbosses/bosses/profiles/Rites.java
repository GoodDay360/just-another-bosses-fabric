package com.goodday360.justanotherbosses.bosses.profiles;

import com.goodday360.justanotherbosses.core.Magic;
import com.goodday360.justanotherbosses.bosses.profiles.kits.Kit;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitRegistry;
import com.goodday360.justanotherbosses.bosses.profiles.kits.KitRite;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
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

/**
 * Altar matching, offering/keystone triggers and the rite's summoning show, ported from
 * {@code common/altar.rs}, {@code common/rite.rs} and {@code common/mob/rite.rs}.
 */
final class Rites {
	private record Pending(ServerLevel level, Vec3 at, BlockPos center, BossProfile profile, int delay,
			int total, KitRite show) {
	}

	private static final class Drop {
		final int entityId;
		final String dimension;
		int ticks = 600;

		Drop(int entityId, String dimension) {
			this.entityId = entityId;
			this.dimension = dimension;
		}
	}

	private static final int WATCH_TICKS = 600;
	private static final int MAX_DROPS = 48;
	private static final int MAX_RITUALS = 12;
	private static final int RITUAL_TICKS = 110;

	private static final List<Pending> PENDING = new ArrayList<>();
	private static final List<Drop> DROPS = new ArrayList<>();

	private Rites() {
	}

	static void onItem(ServerLevel level, ItemEntity item) {
		if (level == null || item == null || item.isRemoved()) return;
		ItemStack stack = item.getItem();
		if (stack.isEmpty()) return;
		String offering = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		boolean any = false;
		for (BossProfile profile : BossesProfiles.allProfiles()) {
			AltarSpec altar = profile.altar;
			if (altar != null && altar.offering() && offering.equals(altar.triggerItem())) {
				any = true;
				break;
			}
		}
		if (!any) return;
		String dim = com.goodday360.justanotherbosses.core.BossUtil.dimensionId(level);
		for (Drop drop : DROPS) {
			if (drop.entityId == item.getId() && drop.dimension.equals(dim)) return;
		}
		if (DROPS.size() >= MAX_DROPS) return;
		// The join hook fires before the item is in the section manager; only try now if the
		// level already resolves it (all offering scans read the level's entity list).
		if (level.getEntity(item.getId()) == item) {
			if (tryItem(level, item, dim)) return;
		}
		DROPS.add(new Drop(item.getId(), dim));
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

	private static boolean tryItem(ServerLevel level, ItemEntity item, String dimension) {
		ItemStack stack = item.getItem();
		if (stack.isEmpty()) return false;
		String offering = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		BlockPos pos = item.blockPosition();
		for (BossProfile profile : BossesProfiles.allProfiles()) {
			AltarSpec altar = profile.altar;
			if (altar == null || !altar.offering() || !offering.equals(altar.triggerItem())) continue;
			List<BlockPos> cells = match(level, pos, altar);
			if (cells == null) continue;
			int need = offeringCount(profile, altar.triggerCount(), level);
			List<ItemEntity> found = offeringAt(level, pos, item.getItem().getItem(), need);
			int total = 0;
			for (ItemEntity e : found) total += e.getItem().getCount();
			if (total < need) continue;
			if (PENDING.size() >= MAX_RITUALS) continue;
			for (ItemEntity e : found) e.discard();
			consumeAltar(level, pos, cells, altar, false);
			triggerWithAlarm(level, pos, profile, true);
			return true;
		}
		return false;
	}

	private static int offeringCount(BossProfile profile, int fallback, ServerLevel level) {
		return ProfileConfig.get(profile.name, level).count("rite.offerings", fallback, 1, 256);
	}

	private static List<ItemEntity> offeringAt(ServerLevel level, BlockPos center, Item wanted, int needed) {
		List<ItemEntity> out = new ArrayList<>();
		AABB box = new AABB(center.getX() - 0.6, center.getY() - 0.6, center.getZ() - 0.6,
			center.getX() + 1.6, center.getY() + 1.6, center.getZ() + 1.6);
		int total = 0;
		int scanned = 0;
		for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box,
				en -> en.isAlive() && en.getItem().getItem() == wanted)) {
			if (scanned++ >= 32 || total >= needed) break;
			total += e.getItem().getCount();
			out.add(e);
		}
		return out;
	}

	private static void trigger(ServerLevel level, BlockPos center, BossProfile profile,
			List<BlockPos> cells, boolean keystone) {
		boolean already = false;
		for (Pending p : PENDING) {
			if (p.center().equals(center) && p.profile() == profile) {
				already = true;
				break;
			}
		}
		if (already || PENDING.size() >= MAX_RITUALS) return;
		consumeAltar(level, center, cells, profile.altar, true);
		triggerWithAlarm(level, center, profile, false);
	}

	private static void triggerWithAlarm(ServerLevel level, BlockPos center, BossProfile profile,
			boolean alreadyConsumedOffering) {
		Vec3 at = new Vec3(center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5);
		Vec3 ground = new Vec3(at.x, center.getY() + 0.05, at.z);
		KitRite show = null;
		try {
			Kit kit = KitRegistry.create(profile.name);
			if (kit != null) show = kit.riteShow(level, at);
		} catch (Throwable ignored) {
		}
		int total = show == null ? RITUAL_TICKS : Math.max(1, show.length()) + 1;
		Magic.draw(level, ground, profile.name, Math.min(7.5, Magic.radius(profile.name)), 0, total);
		Magic.openSound(level, ground);
		PENDING.add(new Pending(level, at, center, profile, total, total, show));
	}

	private static void consumeAltar(ServerLevel level, BlockPos center, List<BlockPos> cells,
			AltarSpec altar, boolean includeKeystone) {
		for (BlockPos cell : cells) {
			if (!level.getBlockState(cell).isAir()) level.destroyBlock(cell, false);
		}
		if (includeKeystone && altar.keystone() != null) {
			Block want = block(altar.keystone());
			if (want != null && level.getBlockState(center).is(want)) level.destroyBlock(center, false);
		}
	}

	static void tick(MinecraftServer server) {
		if (server == null) return;
		tickPending();
		tickDrops(server);
	}

	private static void tickPending() {
		if (PENDING.isEmpty()) return;
		List<Pending> copy = new ArrayList<>(PENDING);
		PENDING.clear();
		for (Pending p : copy) {
			ServerLevel level = p.level();
			if (level == null || level.getServer() == null) continue;
			int left = p.delay() - 1;
			Vec3 at = p.at();
			double t = 1.0 - (double) Math.max(0, left) / Math.max(1, p.total());
			if (p.show() != null && left > 0) {
				int st = p.total() - 1 - left;
				if (st >= 0 && st < p.show().length()) {
					try {
						p.show().tick(level, com.goodday360.justanotherbosses.core.BossUtil.dimensionId(level), at, st);
					} catch (Throwable ignored) {
					}
				}
			}
			double radius = Math.min(7.5, Magic.radius(p.profile().name));
			Vec3 ground = new Vec3(at.x, p.center().getY() + 0.05, at.z);
			Magic.draw(level, ground, p.profile().name, radius, p.total() - 1 - left, p.total());
			if (left % 20 == 0) {
				level.sendParticles(ParticleTypes.PORTAL, at.x, at.y + 0.6, at.z, 10, 0.4, 0.6, 0.4, 0.05);
				Magic.openSound(level, at);
			}
			if (left > 0) {
				PENDING.add(new Pending(p.level(), p.at(), p.center(), p.profile(), left, p.total(), p.show()));
				continue;
			}
			if (!spawn(level, at, p.profile())) {
				PENDING.add(new Pending(p.level(), p.at(), p.center(), p.profile(), 20, p.total(), p.show()));
			} else if (p.show() != null) {
				try {
					p.show().finale(level, com.goodday360.justanotherbosses.core.BossUtil.dimensionId(level), at);
				} catch (Throwable ignored) {
				}
				try {
					p.show().cleanUp(level);
				} catch (Throwable ignored) {
				}
			}
		}
	}

	private static void tickDrops(MinecraftServer server) {
		if (DROPS.isEmpty()) return;
		List<Drop> watching = new ArrayList<>(DROPS);
		DROPS.clear();
		for (Drop drop : watching) {
			drop.ticks--;
			if (drop.ticks <= 0) continue;
			if (drop.ticks % 2 == 0) {
				DROPS.add(drop);
				continue;
			}
			ServerLevel level = com.goodday360.justanotherbosses.core.BossUtil.levelByDimension(server, drop.dimension);
			if (level == null) continue;
			Entity found = level.getEntity(drop.entityId);
			if (!(found instanceof ItemEntity item) || !item.isAlive()) continue;
			if (!tryItem(level, item, drop.dimension)) DROPS.add(drop);
		}
		if (DROPS.size() > MAX_DROPS) DROPS.subList(MAX_DROPS, DROPS.size()).clear();
	}

	private static boolean spawn(ServerLevel level, Vec3 at, BossProfile profile) {
		Identifier id = com.goodday360.justanotherbosses.core.BossUtil.id(profile.kind);
		if (id == null) return false;
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
		if (type == null) return false;
		Entity entity = type.create(level, EntitySpawnReason.MOB_SUMMONED);
		if (entity == null) return false;
		entity.setPos(at.x, at.y, at.z);
		entity.addTag(profile.marker);
		if (BossesProfiles.isDelegatedToBespoke(profile.kind)) {
			String tag = BossesProfiles.bespokeTag(profile.kind);
			if (tag != null && !tag.equals(profile.marker)) entity.addTag(tag);
		}
		entity.addTag("just_another_bosses.rite");
		if (entity instanceof Mob mob) mob.setPersistenceRequired();
		boolean added = level.addFreshEntity(entity);
		if (added) {
			Vec3 ground = new Vec3(at.x, at.y - 0.45, at.z);
			Magic.castSound(level, ground);
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.8, at.z, 1, 0, 0, 0, 0);
			level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.5, at.z, 60, 1.0, 1.4, 1.0, 0.08);
		}
		return added;
	}

	static void forget() {
		for (Pending p : PENDING) {
			if (p.show() != null) {
				try {
					p.show().cleanUp(p.level());
				} catch (Throwable ignored) {
				}
			}
		}
		PENDING.clear();
		DROPS.clear();
	}

	private static Block block(String id) {
		Identifier key = com.goodday360.justanotherbosses.core.BossUtil.id(id);
		return key == null ? null : BuiltInRegistries.BLOCK.getOptional(key).orElse(null);
	}

	/** Checks the altar around {@code center}; returns its pattern cells, or null. */
	static List<BlockPos> match(ServerLevel level, BlockPos center, AltarSpec altar) {
		if (level == null || center == null || altar == null) return null;
		if (altar.keystone() != null) {
			Block key = block(altar.keystone());
			if (key == null || !level.getBlockState(center).is(key)) return null;
		}
		String[] rows = altar.rows();
		if (rows == null || rows.length == 0) return null;
		int height = rows.length;
		int width = rows[0].length();
		int midRow = height / 2;
		int midCol = width / 2;
		for (int rot = 0; rot < 4; rot++) {
			List<BlockPos> cells = new ArrayList<>();
			boolean ok = true;
			for (int r = 0; r < height && ok; r++) {
				String row = rows[r];
				for (int c = 0; c < row.length(); c++) {
					char ch = row.charAt(c);
					if (ch == '.' || ch == '@') continue;
					int dx = c - midCol;
					int dz = r - midRow;
					for (int k = 0; k < rot; k++) {
						int nx = -dz;
						int nz = dx;
						dx = nx;
						dz = nz;
					}
					String wantId = altar.key().get(ch);
					if (wantId == null) {
						ok = false;
						break;
					}
					Block want = block(wantId);
					BlockPos pos = center.offset(dx, 0, dz);
					if (want == null || !level.getBlockState(pos).is(want)) {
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
