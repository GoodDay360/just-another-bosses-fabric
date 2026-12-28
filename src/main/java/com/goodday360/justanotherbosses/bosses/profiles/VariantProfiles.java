package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.List;
import java.util.Map;
import static com.goodday360.justanotherbosses.bosses.profiles.Move.of;

/** Rite-summoned hostile-mob boss variants (piglin_brute, pillager, ravager, ...). */
final class VariantProfiles {
	private VariantProfiles() {
	}

	static List<BossProfile> all() {
		return List.of(piglinBrute(), pillager(), ravager(), silverfish(), slime(), stray(), vex(), vindicator(),
				witch(), witherSkeleton(), zoglin());
	}

	private static BossProfile piglinBrute() {
		return BossProfile.builder("minecraft:piglin_brute", "piglin_brute", "The Gilded Warden")
				.marker("just_another_bosses.piglin_brute")
				.phases(PhaseSpec.of("The Gilded Warden", "yellow", 25), PhaseSpec.of("The Gilded Warden", "red", 75, 6))
				.reach(42).firstCooldown(40).health(16).body(17, 5, 13, 0.8).fireResistant()
				.sound("minecraft:entity.piglin_brute.hurt").colors(0xcd7f32, 0xfff8dc)
				.altar(AltarSpec.offering("minecraft:golden_helmet", 1,
						Map.of('G', "minecraft:gilded_blackstone", 'P', "minecraft:polished_blackstone_bricks"),
						"G...G", ".PPP.", ".P@P.", ".PPP.", "G...G"))
				.move(of("axe_cyclone", Shape.NOVA).damage(12).radius(5.6).count(3).pulses(3).interval(8).windup(20)
						.blockable().weight(1.1))
				.move(of("golden_hook", Shape.LINE).damage(11).radius(12).width(1.5).windup(20).blockable().pull(1.0).weight(1.0))
				.move(of("crown_guard", Shape.RING).damage(9).radius(6.0).radius2(2.3).windup(18).blockable().weight(1.0))
				.move(of("reforge", Shape.NOVA).damage(0).radius(3.0).windup(40).weight(0.8))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile pillager() {
		return BossProfile.builder("minecraft:pillager", "pillager", "The Raid Captain")
				.marker("just_another_bosses.pillager")
				.phases(PhaseSpec.of("The Raid Captain", "red", 35), PhaseSpec.of("The Raid Unending", "yellow", 65, 7))
				.reach(42).firstCooldown(35).health(21).body(11, 4, 8, 0.5)
				.sound("minecraft:entity.pillager.hurt").colors(0xb22222, 0xffd700)
				.altar(AltarSpec.offering("minecraft:goat_horn", 1,
						Map.of('L', "minecraft:dark_oak_log", 'C', "minecraft:cobblestone"),
						"..L..", ".C.C.", "L.@.L", ".C.C.", "..L.."))
				.move(of("raider_volley", Shape.VOLLEY).damage(10).radius(2.5).count(4).windup(24).interval(5)
						.blockable().weight(1.1))
				.move(of("raiders_mark", Shape.MARK).damage(15).radius(3.2).windup(28).blockable().weight(1.1))
				.move(of("barrage", Shape.SPOKES).damage(8).radius(16).width(1.2).count(6).windup(26).blockable().weight(1.0))
				.move(of("powder_keg", Shape.POOL).damage(9).radius(5.0).windup(24).linger(70).pulse(30).soul().weight(1.0))
				.move(of("smoke_step", Shape.BLINK).damage(0).radius(4.0).windup(10).weight(0.9))
				.move(of("horn_call", Shape.SUMMON).damage(0).radius(4.0).count(1).summon("minecraft:pillager", 2)
						.windup(40).weight(0.9))
				.pool(0, 1, 5).halfPool(0, 1, 2, 3, 4)
				.build();
	}

	private static BossProfile ravager() {
		return BossProfile.builder("minecraft:ravager", "ravager", "The Unyoked Ravager")
				.marker("just_another_bosses.ravager")
				.phases(PhaseSpec.of("The Unyoked Ravager", "red", 25), PhaseSpec.of("The Unyoked Ravager", "purple", 75, 6))
				.reach(42).firstCooldown(40).health(8.5).body(13, 6, 13, 0.9)
				.sound("minecraft:entity.ravager.hurt").colors(0x8b7355, 0xe8dcc0)
				.altar(AltarSpec.offering("minecraft:saddle", 1,
						Map.of('H', "minecraft:hay_block", 'L', "minecraft:dark_oak_log"),
						".H.", "HLH", "H@H", "HLH", ".H."))
				.move(of("gore", Shape.LINE).damage(16).radius(14).width(1.1).windup(20).blockable().weight(1.1))
				.move(of("rampage_stomp", Shape.MARK).damage(16).radius(2.4).count(5).windup(24).blockable()
						.launch(0.3).weight(1.1))
				.move(of("horn_sweep", Shape.CONE).damage(16).radius(9).angle(160).windup(24).blockable().weight(1.0))
				.move(of("roar", Shape.NOVA).damage(11).radius(10).windup(22).blockable().weight(1.0))
				.move(of("unstoppable_charge", Shape.LINE).damage(20).radius(20).width(2.0).windup(32).blockable().weight(1.0))
				.pool(0, 1).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile silverfish() {
		return BossProfile.builder("minecraft:silverfish", "silverfish", "The Infested Nest")
				.marker("just_another_bosses.silverfish")
				.phases(PhaseSpec.of("The Infested Nest", "white", 35), PhaseSpec.of("The Swarming Nest", "red", 65, 7))
				.reach(40).firstCooldown(32).health(50).body(6, 3, 9, 0.2)
				.sound("minecraft:entity.silverfish.hurt").colors(0x9e9e9e, 0xb7410e)
				.altar(AltarSpec.keystone("minecraft:chiseled_stone_bricks",
						Map.of('C', "minecraft:cracked_stone_bricks", 'M', "minecraft:mossy_stone_bricks"),
						"CMC", "M@M", "CMC"))
				.move(of("stone_hide", Shape.NOVA).damage(0).radius(3.0).windup(30).weight(1.0))
				.move(of("crumble", Shape.MARK).damage(12).radius(4.0).count(2).windup(28).interval(12).weight(1.1))
				.move(of("skitter", Shape.LINE).damage(11).radius(7.0).width(1.3).windup(20).blockable().weight(1.0))
				.move(of("gnaw", Shape.NOVA).damage(9).radius(4.2).pulses(3).interval(8).windup(18).blockable().weight(1.0))
				.move(of("swarm", Shape.SUMMON).damage(0).radius(5.0).count(5).summon("minecraft:silverfish", 1)
						.windup(26).weight(0.9))
				.pool(0, 1, 3).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile slime() {
		return BossProfile.builder("minecraft:slime", "slime", "The Devouring Slime")
				.marker("just_another_bosses.slime")
				.phases(PhaseSpec.of("The Devouring Slime", "green", 35), PhaseSpec.of("The Bottomless Hunger", "yellow", 65, 7))
				.reach(40).firstCooldown(32).health(20).body(4, 2, 8, 0.4)
				.sound("minecraft:entity.slime.squish").colors(0x98ff98, 0x00ff00)
				.altar(AltarSpec.keystone("minecraft:slime_block",
						Map.of('M', "minecraft:mud", 'B', "minecraft:bone_block"),
						"..M..", ".MBM.", "MB@BM", ".MBM.", "..M.."))
				.move(of("body_slam", Shape.LEAP).damage(16).radius(5.4).windup(28).blockable().weight(1.1))
				.move(of("absorb_pull", Shape.PULL).damage(0).radius(11).windup(20).soul().pull(1.0).weight(1.0))
				.move(of("mire", Shape.POOL).damage(8).radius(5.5).windup(24).linger(100).pulse(40).soul()
						.effect("minecraft:slowness", 100, 1).weight(1.1))
				.move(of("slime_wave", Shape.CONE).damage(12).radius(5.5).angle(150).windup(22).blockable().weight(1.0))
				.move(of("split", Shape.SUMMON).damage(0).radius(4).count(3).summon("minecraft:slime", 1)
						.windup(26).weight(0.9))
				.pool(0, 1, 2).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile stray() {
		return BossProfile.builder("minecraft:stray", "stray", "The Rimebound Archer")
				.marker("just_another_bosses.stray")
				.phases(PhaseSpec.of("The Rimebound Archer", "blue", 35), PhaseSpec.of("The Rimebound Sentinel", "white", 65, 7))
				.reach(40).firstCooldown(35).health(20).body(9, 3, 8, 0.3)
				.sound("minecraft:entity.stray.hurt").colors(0x4682b4, 0xf0f8ff)
				.altar(AltarSpec.keystone("minecraft:blue_ice",
						Map.of('S', "minecraft:snow_block", 'P', "minecraft:packed_ice"),
						"SSS", "P.P", "P@P", "P.P", "SSS"))
				.move(of("frost_shot", Shape.LINE).damage(14).radius(16).width(1.5).windup(22).blockable()
						.effect("minecraft:slowness", 40, 0).weight(1.1))
				.move(of("ice_bloom", Shape.MARK).damage(12).radius(2.2).count(4).windup(24).blockable()
						.effect("minecraft:slowness", 40, 0).weight(1.0))
				.move(of("rime_field", Shape.POOL).damage(9).radius(5.5).windup(24).linger(90).pulse(30).soul()
						.effect("minecraft:slowness", 60, 1).weight(1.0))
				.move(of("glacial_snap", Shape.NOVA).damage(10).radius(8).windup(22).blockable().launch(0.35).weight(1.0))
				.move(of("long_watch", Shape.SUMMON).damage(0).radius(4).count(2).summon("minecraft:stray", 1)
						.windup(26).weight(0.9))
				.pool(0, 1, 2).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile vex() {
		return BossProfile.builder("minecraft:vex", "vex", "The Unbidden Vex")
				.marker("just_another_bosses.vex")
				.phases(PhaseSpec.of("The Unbidden Vex", "white", 35), PhaseSpec.of("The Grudge Unbound", "yellow", 65, 7))
				.reach(40).firstCooldown(30).health(26).body(5, 2, 9, 0.2)
				.sound("minecraft:entity.vex.hurt").colors(0x6495ed, 0xffbf00)
				.altar(AltarSpec.offering("minecraft:iron_sword", 1,
						Map.of('L', "minecraft:soul_lantern", 'P', "minecraft:dark_oak_planks"),
						"L.P.L", ".....", "P.@.P", ".....", "L.P.L"))
				.move(of("phase_slash", Shape.BLINK).damage(12).radius(2.9).windup(16).blockable().weight(1.1))
				.move(of("spectral_echoes", Shape.SPOKES).damage(10).radius(8).width(1.1).count(3).windup(20)
						.blockable().weight(1.0))
				.move(of("latched_grudge", Shape.POOL).damage(3).radius(2.2).windup(18).linger(64).pulse(16).soul()
						.effect("minecraft:slowness", 40, 0).weight(1.0))
				.move(of("wail", Shape.NOVA).damage(9).radius(5).pulses(3).interval(8).windup(30).soul().weight(1.0))
				.move(of("grudge_blades", Shape.MARK).damage(10).radius(2.5).count(3).windup(22).blockable().weight(1.0))
				.pool(0, 3, 4).halfPool(0, 1, 3, 4)
				.trait("vex")
				.build();
	}

	private static BossProfile vindicator() {
		return BossProfile.builder("minecraft:vindicator", "vindicator", "The Last Vindicator")
				.marker("just_another_bosses.vindicator")
				.phases(PhaseSpec.of("The Last Vindicator", "red", 35), PhaseSpec.of("The Final Verdict", "yellow", 65, 7))
				.reach(40).firstCooldown(32).health(25).body(16, 5, 12, 0.5)
				.sound("minecraft:entity.vindicator.hurt").colors(0x8b0000, 0xffd700)
				.altar(AltarSpec.offering("minecraft:writable_book", 1,
						Map.of('C', "minecraft:cobblestone", 'P', "minecraft:dark_oak_planks"),
						"CPC", "P@P", "CPC"))
				.move(of("cleave", Shape.CONE).damage(14).radius(6).angle(132).windup(16).blockable().weight(1.1))
				.move(of("named_mark", Shape.MARK).damage(17).radius(3.0).windup(26).blockable().weight(1.0))
				.move(of("axe_throw", Shape.LINE).damage(15).radius(18).width(1.2).count(2).interval(12).windup(22)
						.blockable().weight(1.0))
				.move(of("executioners_stance", Shape.NOVA).damage(16).radius(5.0).windup(18).blockable().weight(0.9))
				.move(of("the_sentence", Shape.NOVA).damage(9).radius(8.0).windup(40).soul().weight(0.85))
				.pool(0, 1, 2).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile witch() {
		return BossProfile.builder("minecraft:witch", "witch", "The Coven Matriarch")
				.marker("just_another_bosses.witch")
				.phases(PhaseSpec.of("The Coven Matriarch", "purple", 35), PhaseSpec.of("The Unending Brew", "green", 65, 7))
				.reach(40).firstCooldown(30).health(16).body(7, 3, 6, 0.3)
				.sound("minecraft:entity.witch.hurt").colors(0x8a2be2, 0x7fff00)
				.altar(AltarSpec.keystone("minecraft:cauldron",
						Map.of('N', "minecraft:nether_wart_block", 'S', "minecraft:spruce_planks"),
						"..N..", ".SSS.", "NS@SN", ".SSS.", "..N.."))
				.move(of("cauldron_hex", Shape.POOL).damage(11).radius(5.2).windup(40).soul()
						.effect("minecraft:poison", 120, 1).weight(1.1))
				.move(of("bottle_toss", Shape.VOLLEY).damage(8).radius(2.8).count(3).windup(24).interval(5)
						.soul().effect("minecraft:slowness", 60, 0).weight(1.1))
				.move(of("vanish", Shape.BLINK).damage(8).radius(3.0).windup(16).soul().weight(1.0))
				.move(of("coven_circle", Shape.MARK).damage(6).radius(2.5).count(3).windup(24).interval(12)
						.soul().weight(1.0))
				.pool(0, 1, 2).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile witherSkeleton() {
		return BossProfile.builder("minecraft:wither_skeleton", "wither_skeleton", "The Cinder Knight")
				.marker("just_another_bosses.wither_skeleton")
				.phases(PhaseSpec.of("The Cinder Knight", "white", 35), PhaseSpec.of("The Oath Unbroken", "red", 65, 7))
				.reach(40).firstCooldown(30).health(25).body(13, 4, 12, 0.6).undead().fireResistant()
				.sound("minecraft:entity.wither_skeleton.hurt").colors(0x7fff00, 0xf0fff0)
				.altar(AltarSpec.offering("minecraft:wither_skeleton_skull", 1,
						Map.of('B', "minecraft:blackstone", 'N', "minecraft:nether_bricks", 'S', "minecraft:soul_sand"),
						"BNB", "S.S", "S@S", "S.S", "BNB"))
				.move(of("oath_line", Shape.POOL).damage(5).radius(2.5).windup(24).linger(240).pulse(12).soul().weight(1.1))
				.move(of("cinder_wave", Shape.LINE).damage(11).radius(7).width(1.2).windup(22).soul().weight(1.1))
				.move(of("gate_slam", Shape.NOVA).damage(16).radius(5.0).windup(22).blockable().weight(1.0))
				.move(of("black_flame", Shape.MARK).damage(11).radius(2.2).count(3).windup(24).interval(6).soul().weight(1.0))
				.pool(0, 1, 2).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile zoglin() {
		return BossProfile.builder("minecraft:zoglin", "zoglin", "The Fearless Zoglin")
				.marker("just_another_bosses.zoglin")
				.phases(PhaseSpec.of("The Fearless Zoglin", "red", 25), PhaseSpec.of("The Fearless Zoglin", "red", 75, 5))
				.reach(42).firstCooldown(28).health(18).body(11, 5, 12, 0.9).fireResistant().undead()
				.sound("minecraft:entity.zoglin.hurt").colors(0xff8c00, 0xffdab9)
				.altar(AltarSpec.offering("minecraft:warped_fungus", 4, Map.of('C', "minecraft:crimson_stem"),
						".C.C.", "C...C", "..@..", "C...C", ".C.C."))
				.move(of("fearless_charge", Shape.LINE).damage(15).radius(16).width(1.4).windup(24).blockable().weight(1.2))
				.move(of("tusks", Shape.CONE).damage(13).radius(4).angle(114).windup(16).blockable().weight(1.1))
				.move(of("trample", Shape.MARK).damage(13).radius(3.5).count(3).windup(24).interval(6).blockable().weight(1.0))
				.move(of("wall_bounce", Shape.LINE).damage(14).radius(14).width(1.3).count(2).interval(10).windup(26)
						.blockable().weight(1.0))
				.pool(0, 1, 2).halfPool(0, 1, 2)
				.build();
	}
}
