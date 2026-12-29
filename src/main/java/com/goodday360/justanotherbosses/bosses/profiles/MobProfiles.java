package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.List;
import java.util.Map;
import static com.goodday360.justanotherbosses.bosses.profiles.Move.of;

/** Natural-promotable / rite-summoned hostile mob boss profiles. */
final class MobProfiles {
	private MobProfiles() {
	}

	static List<BossProfile> all() {
		return List.of(blaze(), bogged(), breeze(), creaking(), creeper(), elderGuardian(), endermite(), evoker(),
				ghast(), guardian(), hoglin(), husk(), magmaCube(), parched(), phantom());
	}

	private static BossProfile blaze() {
		return BossProfile.builder("minecraft:blaze", "blaze", "Cinder Blaze")
				.marker("just_another_bosses.cinder_sovereign")
				.phases(PhaseSpec.of("Cinder Blaze", "yellow", 35), PhaseSpec.of("Cinder Blaze: The Unquenched", "red", 65, 7))
				.reach(40).firstCooldown(40).health(25).body(3, 1, 9, 0.4).fireResistant()
				.sound("minecraft:entity.blaze.hurt").colors(0xffaa00, 0xffffff)
				.altar(AltarSpec.offering("minecraft:fire_charge", 4, Map.of('M', "minecraft:magma_block"),
						"MMMMM", "M...M", "M.@.M", "M...M", "MMMMM"))
				.move(of("cinder_rods", Shape.MARK).damage(14).radius(2.1).count(3).windup(26).interval(8)
						.blockable().weight(1.1))
				.move(of("ember_lattice", Shape.LINE).damage(10.5).radius(22).width(1.15).count(2).interval(14)
						.windup(32).soul().weight(1.1))
				.move(of("flare_step", Shape.BLINK).damage(11).radius(4.4).windup(26).soul().weight(1.0))
				.move(of("sunfall", Shape.NOVA).damage(12).radius(11.5).windup(40).soul().weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile bogged() {
		return BossProfile.builder("minecraft:bogged", "bogged", "Bogged Archer")
				.marker("just_another_bosses.mirebound")
				.phases(PhaseSpec.of("Bogged Archer", "green", 35), PhaseSpec.of("Bogged Archer: The Sunken Oath", "purple", 65, 7))
				.reach(40).firstCooldown(45).health(30).body(2, 2, 7, 0.1)
				.sound("minecraft:entity.bogged.hurt").colors(0x6b8f3a, 0xf0e68c)
				.altar(AltarSpec.offering("minecraft:tipped_arrow", 4,
						Map.of('R', "minecraft:mangrove_roots", 'M', "minecraft:mud"),
						".R.R.", "RMMMR", ".M@M.", "RMMMR", ".R.R."))
				.move(of("fen_rain", Shape.VOLLEY).damage(11).radius(2.25).count(5).windup(28).interval(6)
						.blockable().weight(1.1))
				.move(of("rootsnare", Shape.LINE).damage(9).radius(18).width(1.3).count(3).windup(28).blockable()
						.effect("minecraft:slowness", 40, 2).weight(1.0))
				.move(of("spore_bloom", Shape.NOVA).damage(10.5).radius(5).windup(34).soul().weight(0.95))
				.move(of("drowning_shot", Shape.LINE).damage(16).radius(28).width(1.65).windup(34).blockable().weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile breeze() {
		return BossProfile.builder("minecraft:breeze", "breeze", "Gale Breeze")
				.marker("just_another_bosses.hollow_gale")
				.phases(PhaseSpec.of("Gale Breeze", "white", 35), PhaseSpec.of("Gale Breeze: The Endless Gale", "purple", 65, 6)
						.withSize(1.8))
				.reach(40).firstCooldown(40).health(16).body(3, 1, 6, 0.0)
				.sound("minecraft:entity.breeze.hurt").colors(0x87ceeb, 0x8a2be2)
				.altar(AltarSpec.offering("minecraft:breeze_rod", 3,
						Map.of('T', "minecraft:tuff_bricks", 'C', "minecraft:chiseled_tuff_bricks"),
						"..T..", ".CTC.", "TT@TT", ".CTC.", "..T.."))
				.move(of("cyclone_lanes", Shape.LINE).damage(9).radius(19).width(4.1).count(2).interval(12).windup(30)
						.blockable().launch(0.35).weight(1.1))
				.move(of("downburst", Shape.NOVA).damage(11.5).radius(3.3).windup(24).blockable().weight(1.0))
				.move(of("gale_crescents", Shape.CONE).damage(10.5).radius(18).angle(86).windup(24).weight(1.0))
				.move(of("eye_of_the_storm", Shape.NOVA).damage(15).radius(7.5).windup(40).blockable().pull(0.6).weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile creaking() {
		return BossProfile.builder("minecraft:creaking", "creaking", "Pale Creaking")
				.marker("just_another_bosses.heartless_wood")
				.phases(PhaseSpec.of("Pale Creaking", "white", 25), PhaseSpec.of("Pale Creaking", "red", 75, 6))
				.reach(40).firstCooldown(45).health(900).body(7, 4, 9, 0.6)
				.spawn(0.5, false)
				.sound("minecraft:entity.creaking.hurt").colors(0xd8cbb0, 0xff7a00)
				.altar(AltarSpec.keystone("minecraft:creaking_heart",
						Map.of('L', "minecraft:pale_oak_log", 'P', "minecraft:pale_moss_block"),
						"L...L", ".PPP.", ".P@P.", ".PPP.", "L...L"))
				.move(of("stillness_advance", Shape.LINE).damage(14).radius(12.5).width(1.65).windup(24).blockable().weight(1.1))
				.move(of("root_snare", Shape.MARK).damage(10).radius(4).count(3).windup(26).blockable()
						.effect("minecraft:slowness", 40, 2).weight(1.0))
				.move(of("trunk_slam", Shape.LINE).damage(16).radius(16).width(1.5).windup(26).blockable().weight(1.0))
				.move(of("pale_grove", Shape.MARK).damage(12).radius(3).count(12).windup(32).blockable().weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.trait("creaking")
				.build();
	}

	private static BossProfile creeper() {
		return BossProfile.builder("minecraft:creeper", "creeper", "Fuse Creeper")
				.marker("just_another_bosses.last_fuse")
				.phases(PhaseSpec.of("Fuse Creeper", "green", 35), PhaseSpec.of("Fuse Creeper: Fuse Unbound", "red", 65, 7))
				.reach(40).firstCooldown(45).health(25).body(2, 1, 7, 0.3).defuse()
				.sound("minecraft:entity.creeper.primed").colors(0x66ff66, 0xffffff)
				.altar(AltarSpec.keystone("minecraft:tnt", Map.of('M', "minecraft:mossy_cobblestone"),
						"M...M", ".M.M.", "..@..", ".M.M.", "M...M"))
				.move(of("fuse", Shape.NOVA).damage(16).radius(7.5).windup(30).blockable().weight(1.1))
				.move(of("chain_blast", Shape.CHAIN).damage(11).radius(2.2).count(4).windup(28).interval(5).weight(1.0))
				.move(of("shrapnel_bloom", Shape.CONE).damage(13).radius(13.5).angle(49).windup(26).weight(1.0))
				.move(of("last_fuse", Shape.MARK).damage(10).radius(2.7).count(3).windup(34).interval(6)
						.soul().damage2(16).radius2(8.5).weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile elderGuardian() {
		return BossProfile.builder("minecraft:elder_guardian", "elder_guardian", "Ancient Guardian")
				.marker("just_another_bosses.tyrant_of_the_deep")
				.phases(PhaseSpec.of("Ancient Guardian", "blue", 25), PhaseSpec.of("Ancient Guardian", "red", 75, 5))
				.reach(40).firstCooldown(45).health(12).body(11, 5, 11, 0.8)
				.spawn(0.5, false)
				.sound("minecraft:entity.elder_guardian.hurt").colors(0x1e90ff, 0x8a2be2)
				.move(of("hall_curse", Shape.MARK).damage(10).radius(3.2).count(4).windup(40).soul()
						.effect("minecraft:darkness", 80, 0).weight(1.1))
				.move(of("beam_cross", Shape.CROSS).damage(12).radius(3.2).width(1.4).windup(26).soul().weight(1.1))
				.move(of("tide_push", Shape.NOVA).damage(11).radius(11).windup(24).blockable().launch(0.45).weight(1.0))
				.move(of("deep_pressure", Shape.NOVA).damage(12).radius(11.5).windup(34).soul().weight(1.0))
				.move(of("whirlpool", Shape.POOL).damage(3.5).radius(5.7).windup(20).linger(60).pulse(16).soul()
						.pull(0.6).weight(0.9))
				.move(of("sweeping_beam", Shape.CONE).damage(11).radius(17).angle(165).windup(30).soul().weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile endermite() {
		return BossProfile.builder("minecraft:endermite", "endermite", "Pearl Endermite")
				.marker("just_another_bosses.pearls_debt")
				.phases(PhaseSpec.of("Pearl Endermite", "purple", 35), PhaseSpec.of("Pearl Endermite: The Opened Door", "red", 65, 6))
				.reach(40).firstCooldown(40).health(60).body(4, 1, 7, 0.2)
				.sound("minecraft:entity.endermite.hurt").colors(0x40e0d0, 0x98ff98)
				.altar(AltarSpec.offering("minecraft:ender_pearl", 4,
						Map.of('C', "minecraft:chiseled_stone_bricks", 'O', "minecraft:obsidian"),
						"COC", "O@O", "COC"))
				.move(of("gate_rush", Shape.BLINK).damage(11).radius(2.8).count(3).windup(24).blockable().weight(1.1))
				.move(of("blink_bite", Shape.LINE).damage(14).radius(12).width(1.05).windup(20).blockable().weight(1.0))
				.move(of("debt_mark", Shape.MARK).damage(10).radius(3.5).windup(24).soul()
						.effect("minecraft:slowness", 70, 2).weight(1.0))
				.move(of("orbit_spin", Shape.CONE).damage(11).radius(5.5).angle(360).windup(22).blockable().weight(0.95))
				.move(of("burrow_bite", Shape.AMBUSH).damage(13).radius(3.0).windup(24).blockable().weight(0.95))
				.pool(0, 1).halfPool(0, 1, 3)
				.build();
	}

	private static BossProfile evoker() {
		return BossProfile.builder("minecraft:evoker", "evoker", "Rift Evoker")
				.marker("just_another_bosses.rite_unspoken")
				.phases(PhaseSpec.of("Rift Evoker", "white", 25), PhaseSpec.of("Rift Evoker", "purple", 75, 5))
				.reach(40).firstCooldown(40).health(40).body(9, 5, 7, 0.5)
				.spawn(0.4, false)
				.sound("minecraft:entity.evoker.hurt").colors(0x00a86b, 0xf5f5dc)
				.altar(AltarSpec.offering("minecraft:totem_of_undying", 1,
						Map.of('D', "minecraft:dark_oak_log", 'W', "minecraft:dark_oak_planks"),
						"D.D.D", ".WWW.", "DW@WD", ".WWW.", "D.D.D"))
				.move(of("spoken_runes", Shape.MARK).damage(11).radius(2.1).count(4).windup(30).interval(7)
						.soul().weight(1.1))
				.move(of("fang_chase", Shape.LINE).damage(11).radius(14).width(1.3).count(2).interval(5)
						.windup(26).blockable().weight(1.0))
				.move(of("fang_jaws", Shape.LINE).damage(13).radius(12).width(1.05).windup(28).blockable().weight(1.0))
				.move(of("wololo", Shape.CONE).damage(10.5).radius(12.5).angle(112).windup(28).soul()
						.effect("minecraft:nausea", 80, 0).weight(1.0))
				.move(of("fang_ring", Shape.MARK).damage(12).radius(1.55).count(8).windup(26).blockable().weight(0.95))
				.move(of("rite_unbound", Shape.SPOKES).damage(11).radius(10.5).width(0.9).count(2).windup(30)
						.blockable().weight(0.9))
				.pool(0).halfPool(0, 1, 2, 3, 4)
				.build();
	}

	private static BossProfile ghast() {
		return BossProfile.builder("minecraft:ghast", "ghast", "Wailing Ghast")
				.marker("just_another_bosses.weeping_sky")
				.phases(PhaseSpec.of("Wailing Ghast", "white", 35), PhaseSpec.of("Wailing Ghast: The Endless Cry", "purple", 65, 7))
				.reach(48).firstCooldown(45).health(50).body(2, 1, 0, 0.0).fireResistant()
				.sound("minecraft:entity.ghast.hurt").colors(0x6ca6cd, 0xffffff)
				.altar(AltarSpec.keystone("minecraft:crying_obsidian",
						Map.of('S', "minecraft:soul_soil", 'B', "minecraft:bone_block"),
						"B.S.B", ".SSS.", "SS@SS", ".SSS.", "B.S.B"))
				.move(of("wail_echo", Shape.MARK).damage(10.5).radius(4).count(3).windup(30).interval(8).soul().weight(1.1))
				.move(of("sorrow_rain", Shape.VOLLEY).damage(10).radius(3.3).count(5).windup(28).interval(5).soul().weight(1.0))
				.move(of("mourning_pull", Shape.PULL).damage(12).radius(6.8).windup(30).soul().pull(1.0).weight(0.95))
				.move(of("grounded_wail", Shape.NOVA).damage(12).radius(12).windup(42).soul().weight(0.9))
				.move(of("sorrow_bloom", Shape.MARK).damage(8).radius(4).count(4).windup(32).interval(6).soul().weight(0.95))
				.pool(0, 1).halfPool(0, 1, 4)
				.build();
	}

	private static BossProfile guardian() {
		return BossProfile.builder("minecraft:guardian", "guardian", "Tide Guardian")
				.marker("just_another_bosses.drowned_watch")
				.phases(PhaseSpec.of("Tide Guardian", "blue", 35), PhaseSpec.of("Tide Guardian: The Unblinking Eye", "red", 65, 6))
				.reach(40).firstCooldown(40).health(16).body(5, 3, 9, 0.6)
				.sound("minecraft:entity.guardian.hurt").colors(0x20b2aa, 0xff7f50)
				.altar(AltarSpec.keystone("minecraft:sea_lantern",
						Map.of('P', "minecraft:prismarine_bricks", 'D', "minecraft:dark_prismarine"),
						"DPD", "P@P", "DPD"))
				.move(of("watchful_beam", Shape.CONE).damage(12).radius(16.5).angle(128).windup(30).soul().weight(1.1))
				.move(of("blinding_flash", Shape.CONE).damage(9).radius(9.5).angle(96).windup(22).soul()
						.effect("minecraft:blindness", 60, 0).weight(1.0))
				.move(of("tail_sweep", Shape.CONE).damage(12).radius(7).angle(220).windup(26).blockable().weight(1.0))
				.move(of("spike_ring", Shape.RING).damage(11.5).radius(5.2).radius2(3.0).windup(24).blockable()
						.launch(0.3).weight(1.0))
				.move(of("retreat", Shape.BLINK).damage(0).radius(3.0).windup(14).weight(0.8))
				.pool(0, 1).halfPool(0, 1, 3)
				.trait("guardian")
				.build();
	}

	private static BossProfile hoglin() {
		return BossProfile.builder("minecraft:hoglin", "hoglin", "Crimson Hoglin")
				.marker("just_another_bosses.blooded_herd")
				.phases(PhaseSpec.of("Crimson Hoglin", "red", 35), PhaseSpec.of("Crimson Hoglin: The Blooded Herd", "purple", 65, 7))
				.reach(40).firstCooldown(42).health(12).body(9, 5, 11, 0.9).fireResistant()
				.sound("minecraft:entity.hoglin.hurt").colors(0xc04040, 0xffe4e1)
				.altar(AltarSpec.keystone("minecraft:shroomlight",
						Map.of('C', "minecraft:crimson_stem", 'N', "minecraft:nether_wart_block"),
						"C.C", "NNN", "N@N", "NNN", "C.C"))
				.move(of("tusks_shove", Shape.CONE).damage(10).radius(4.0).angle(137).windup(16).blockable()
						.launch(0.3).weight(1.1))
				.move(of("stampede_run", Shape.LINE).damage(15).radius(14).width(1.4).windup(28).blockable()
						.launch(0.3).weight(1.1))
				.move(of("herd_gore", Shape.SPOKES).damage(16).radius(10).width(0.9).count(3).windup(24)
						.blockable().weight(1.0))
				.move(of("toss", Shape.CONE).damage(12).radius(3.5).angle(80).windup(22).blockable()
						.launch(1.0).weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile husk() {
		return BossProfile.builder("minecraft:husk", "husk", "Dune Husk")
				.marker("just_another_bosses.thirst_that_remains")
				.phases(PhaseSpec.of("Dune Husk", "yellow", 35), PhaseSpec.of("Dune Husk: The Thirst", "red", 65, 7))
				.reach(40).firstCooldown(40).health(25).body(4, 2, 10, 0.4).undead()
				.sound("minecraft:entity.husk.hurt").colors(0xcc7722, 0xfff8dc)
				.altar(AltarSpec.offering("minecraft:name_tag", 1, Map.of('S', "minecraft:chiseled_sandstone"),
						"..S..", ".S.S.", "S.@.S", ".S.S.", "..S.."))
				.move(of("dry_cleave", Shape.CONE).damage(13).radius(5.5).angle(160).windup(16).blockable().weight(1.1))
				.move(of("withering_grip", Shape.LINE).damage(12).radius(9).width(0.9).windup(20).blockable()
						.pull(0.5).weight(1.0))
				.move(of("sand_shroud", Shape.NOVA).damage(13).radius(4.5).windup(26).blockable()
						.effect("minecraft:slowness", 40, 1).weight(1.0))
				.move(of("sand_tomb", Shape.MARK).damage(12).radius(3.0).count(3).windup(28).blockable()
						.effect("minecraft:slowness", 50, 1).weight(0.95))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile magmaCube() {
		return BossProfile.builder("minecraft:magma_cube", "magma_cube", "Molten Cube")
				.marker("just_another_bosses.molten_heart")
				.phases(PhaseSpec.of("Molten Cube", "red", 35), PhaseSpec.of("Molten Cube: The Kept Soul", "yellow", 65, 7))
				.reach(40).firstCooldown(40).health(120).body(5, 3, 9, 0.5).fireResistant()
				.sound("minecraft:entity.magma_cube.hurt").colors(0xffbf00, 0xff4500)
				.altar(AltarSpec.offering("minecraft:magma_cream", 6,
						Map.of('B', "minecraft:basalt", 'K', "minecraft:blackstone"),
						"KBK", "B@B", "KBK"))
				.move(of("bounce", Shape.LEAP).damage(15).radius(5.8).windup(28).blockable().weight(1.1))
				.move(of("molten_core", Shape.RING).damage(12).radius(8.2).radius2(2.7).windup(24).soul().weight(1.1))
				.move(of("eruption", Shape.CHAIN).damage(11).radius(3.0).count(4).windup(26).interval(5).soul().weight(1.0))
				.move(of("lava_pool", Shape.POOL).damage(7.5).radius(5.7).windup(24).linger(84).pulse(10).soul().weight(1.0))
				.move(of("cinder_buds", Shape.SUMMON).damage(9).radius(3.2).count(2).summon("minecraft:magma_cube", 1)
						.windup(26).soul().weight(0.9))
				.pool(0, 1).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile parched() {
		return BossProfile.builder("minecraft:parched", "parched", "Desert Parched")
				.marker("just_another_bosses.suns_debt")
				.phases(PhaseSpec.of("Desert Parched", "yellow", 35), PhaseSpec.of("Desert Parched: The Dry Answer", "red", 65, 7))
				.reach(40).firstCooldown(40).health(25).body(4, 2, 7, 0.1).fireResistant().undead()
				.sound("minecraft:entity.parched.hurt").colors(0xffd700, 0xdc143c)
				.altar(AltarSpec.offering("minecraft:skull_pottery_sherd", 1,
						Map.of('B', "minecraft:bone_block", 'S', "minecraft:smooth_sandstone"),
						".B.", "SSS", "S@S", "SSS", ".B."))
				.move(of("debt_mark", Shape.MARK).damage(10).radius(3.0).windup(26).blockable().weight(1.1))
				.move(of("sun_sweep", Shape.MARK).damage(9).radius(2.8).count(5).windup(26).interval(5).soul().weight(0.95))
				.move(of("bone_shards", Shape.SPOKES).damage(12).radius(17).width(0.95).count(3).windup(24)
						.blockable().weight(1.0))
				.move(of("mirage", Shape.BLINK).damage(9).radius(4.4).windup(22).soul()
						.effect("minecraft:blindness", 50, 0).weight(0.95))
				.move(of("withering_volley", Shape.VOLLEY).damage(10).radius(2.8).count(3).windup(24).interval(6)
						.blockable().effect("minecraft:wither", 70, 0).weight(1.0))
				.move(of("arrow_hail", Shape.VOLLEY).damage(10).radius(2.15).count(6).windup(24).interval(4)
						.blockable().weight(0.95))
				.pool(0, 2).halfPool(0, 2, 4)
				.build();
	}

	private static BossProfile phantom() {
		return BossProfile.builder("minecraft:phantom", "phantom", "Night Phantom")
				.marker("just_another_bosses.wings_in_the_dark")
				.phases(PhaseSpec.of("Night Phantom", "blue", 35), PhaseSpec.of("Night Phantom: The Sleepless Sky", "purple", 65, 6))
				.reach(40).firstCooldown(40).health(25).body(4, 1, 8, 0.3).fireResistant()
				.sound("minecraft:entity.phantom.hurt").colors(0x9370db, 0xf8f8ff)
				.altar(AltarSpec.offering("minecraft:phantom_membrane", 4, Map.of('W', "minecraft:black_wool"),
						"..W..", "..W..", "WW@WW", "..W..", "..W.."))
				.move(of("shadow_dive", Shape.LEAP).damage(15).radius(3.8).windup(26).blockable().weight(1.1))
				.move(of("sleepless_stare", Shape.NOVA).damage(11).radius(14).windup(32).soul()
						.effect("minecraft:blindness", 80, 0).weight(0.95))
				.move(of("night_echo", Shape.MARK).damage(11.5).radius(3.0).count(3).windup(24).interval(5)
						.blockable().weight(1.0))
				.move(of("perch", Shape.MARK).damage(10).radius(3.8).windup(28).blockable().weight(1.0))
				.move(of("wing_gale", Shape.RING).damage(12).radius(7.2).radius2(2.6).windup(24).blockable().weight(1.0))
				.pool(0, 3).halfPool(0, 1, 3)
				.build();
	}
}
