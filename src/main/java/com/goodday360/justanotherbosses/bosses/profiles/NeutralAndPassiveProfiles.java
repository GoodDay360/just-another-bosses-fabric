package com.goodday360.justanotherbosses.bosses.profiles;

import java.util.List;
import java.util.Map;
import static com.goodday360.justanotherbosses.bosses.profiles.Move.of;

/** Rite-summoned neutral and passive boss profiles (iron_golem, enderman, ...). */
final class NeutralAndPassiveProfiles {
	private NeutralAndPassiveProfiles() {
	}

	static List<BossProfile> all() {
		return List.of(ironGolem(), enderman(), spider(), caveSpider(), drowned(), wolf(),
				piglin(), zombifiedPiglin(), polarBear(), snowGolem(), copperGolem(), sniffer());
	}

	private static BossProfile ironGolem() {
		return BossProfile.builder("minecraft:iron_golem", "iron_golem", "The Iron Warden")
				.marker("just_another_bosses.iron_oath")
				.phases(PhaseSpec.of("The Iron Warden", "yellow", 25), PhaseSpec.of("Forged Anew", "red", 75, 4))
				.reach(44).firstCooldown(46).health(8).body(14, 8, 12, 1.0)
				.sound("minecraft:entity.iron_golem.hurt").colors(0x8c8c8c, 0xdcdcdc)
				.altar(AltarSpec.keystone("minecraft:carved_pumpkin",
						Map.of('I', "minecraft:iron_block", 'M', "minecraft:mossy_cobblestone"),
						"MIM", "I@I", "MIM"))
				.move(of("fist_slam", Shape.CONE).damage(17).radius(7.5).angle(80).windup(16).blockable().weight(1.1))
				.move(of("plate_break", Shape.MARK).damage(14).radius(6.9).count(1).windup(26).soul().weight(1.1))
				.move(of("shield_wall", Shape.RING).damage(11).radius(7.5).radius2(2.75).windup(20).blockable().weight(1.0))
				.move(of("vine_grasp", Shape.LINE).damage(13).radius(12).width(1.2).windup(22).blockable().pull(0.5)
						.effect("minecraft:slowness", 60, 1).weight(1.0))
				.pool(0, 1).halfPool(0, 1, 2)
				.fireResistant()
				.build();
	}

	private static BossProfile enderman() {
		return BossProfile.builder("minecraft:enderman", "enderman", "The Rift Seer")
				.marker("just_another_bosses.long_look")
				.phases(PhaseSpec.of("The Rift Seer", "purple", 35), PhaseSpec.of("The Unblinking Eye", "red", 65, 7))
				.reach(46).firstCooldown(46).health(12).body(6, 2, 9, 0.3)
				.sound("minecraft:entity.enderman.hurt").colors(0x8a2be2, 0xffb6c1)
				.altar(AltarSpec.offering("minecraft:ender_eye", 3, Map.of('O', "minecraft:obsidian"),
						"O.O.O", ".....", "O.@.O", ".....", "O.O.O"))
				.move(of("staring_tether", Shape.MARK).damage(12).radius(3.8).windup(42).soul()
						.effect("minecraft:blindness", 100, 0).weight(1.15))
				.move(of("blink_strike", Shape.BLINK).damage(14).radius(2.8).windup(18).blockable().weight(1.0))
				.move(of("pillar_take", Shape.MARK).damage(13).radius(2.4).count(3).windup(24).weight(0.95))
				.move(of("rift_step", Shape.CROSS).damage(11).radius(3.0).width(1.2).windup(22).soul().weight(0.9))
				.move(of("rift_bloom", Shape.MARK).damage(12).radius(2.0).count(6).windup(26).soul().weight(0.85))
				.pool(0, 1, 2).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile spider() {
		return BossProfile.builder("minecraft:spider", "spider", "The Silk Widow")
				.marker("just_another_bosses.the_widow")
				.phases(PhaseSpec.of("The Silk Widow", "red", 35), PhaseSpec.of("The Soul-Weaver", "purple", 65, 7))
				.reach(42).firstCooldown(46).health(30).body(4, 1, 8, 0.2)
				.sound("minecraft:entity.spider.hurt").colors(0xf0f0ff, 0x88ff88)
				.altar(AltarSpec.offering("minecraft:spider_eye", 4, Map.of('W', "minecraft:cobweb"),
						"W...W", ".W.W.", "..@..", ".W.W.", "W...W"))
				.move(of("web_line", Shape.LINE).damage(18).radius(14).width(1.2).windup(26).blockable().weight(1.1))
				.move(of("web_snare", Shape.POOL).damage(10).radius(5.8).windup(23).linger(20).soul()
						.effect("minecraft:slowness", 40, 3).weight(1.0))
				.move(of("silk_reel", Shape.CONE).damage(16).radius(8).angle(150).windup(22).blockable().pull(0.6).weight(1.0))
				.move(of("brood_sac", Shape.SUMMON).damage(0).radius(3.8).count(3).summon("minecraft:cave_spider", 2)
						.windup(26).soul().weight(1.1))
				.move(of("web_burst", Shape.NOVA).damage(13).radius(9.4).windup(20).blockable().weight(1.1))
				.pool(0, 1, 2).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile caveSpider() {
		return BossProfile.builder("minecraft:cave_spider", "cave_spider", "The Deep Stalker")
				.marker("just_another_bosses.deep_brood")
				.phases(PhaseSpec.of("The Deep Stalker", "green", 35), PhaseSpec.of("The Brood-Mother Below", "yellow", 65, 7))
				.reach(40).firstCooldown(46).health(40).body(4, 1, 9, 0.1)
				.sound("minecraft:entity.spider.hurt").colors(0x008b8b, 0x7fff00)
				.altar(AltarSpec.offering("minecraft:fermented_spider_eye", 3,
						Map.of('F', "minecraft:oak_fence", 'P', "minecraft:oak_planks"),
						"FPF", "...", ".@.", "...", "FPF"))
				.move(of("venom_bite", Shape.CONE).damage(15).radius(6).angle(120).windup(16).blockable()
						.effect("minecraft:poison", 60, 1).weight(1.0))
				.move(of("venom_spray", Shape.CONE).damage(10).radius(10).angle(58).windup(23).soul()
						.effect("minecraft:poison", 80, 1).weight(1.1))
				.move(of("ceiling_drop", Shape.AMBUSH).damage(16).radius(4.25).windup(24).blockable().weight(1.0))
				.move(of("egg_sacs", Shape.MARK).damage(8).radius(3.75).count(3).windup(50).interval(8).soul()
						.summon("minecraft:cave_spider", 1).weight(1.1))
				.move(of("toxic_veil", Shape.POOL).damage(9).radius(5.25).windup(27).linger(64).pulse(16).soul()
						.effect("minecraft:poison", 40, 1).weight(1.0))
				.pool(0, 1, 2).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile drowned() {
		return BossProfile.builder("minecraft:drowned", "drowned", "The Drowned Captain")
				.marker("just_another_bosses.drowned_admiral")
				.phases(PhaseSpec.of("The Drowned Captain", "blue", 35), PhaseSpec.of("Admiral of the Sunken Fleet", "red", 65, 7))
				.reach(44).firstCooldown(46).health(24).body(8, 3, 10, 0.3).undead()
				.sound("minecraft:entity.drowned.hurt").colors(0x2e8b57, 0xd4af37)
				.altar(AltarSpec.offering("minecraft:heart_of_the_sea", 1, Map.of('S', "minecraft:spruce_planks"),
						".S.", "S.S", "S@S", "S.S", ".S."))
				.move(of("anchor_toss", Shape.MARK).damage(10).radius(3.0).windup(23).blockable().pull(0.4).weight(1.15))
				.move(of("undertow_pull", Shape.CONE).damage(10).radius(11).angle(115).windup(18).soul().pull(0.8).weight(1.0))
				.move(of("trident_return", Shape.LINE).damage(15).radius(16).width(1.1).count(2).interval(14)
						.windup(16).blockable().weight(1.05))
				.move(of("bilge_burst", Shape.NOVA).damage(12).radius(5.6).windup(16).soul().weight(0.9))
				.move(of("barnacle_mines", Shape.MARK).damage(13).radius(2.9).count(3).windup(16).soul().weight(0.95))
				.pool(0, 1, 2).halfPool(0, 2)
				.build();
	}

	private static BossProfile wolf() {
		return BossProfile.builder("minecraft:wolf", "wolf", "The Grey Alpha")
				.marker("just_another_bosses.grey_hunt")
				.phases(PhaseSpec.of("The Grey Alpha", "white", 35), PhaseSpec.of("The Unending Hunt", "red", 65, 7))
				.reach(40).firstCooldown(46).health(60).body(2, 0, 10, 0.5)
				.sound("minecraft:entity.wolf.hurt").colors(0xdcdcdc, 0xff8c00)
				.altar(AltarSpec.offering("minecraft:rabbit_foot", 2, Map.of('S', "minecraft:snow_block", 'B', "minecraft:bone_block"),
						"S.S.S", ".BBB.", "SB@BS", ".BBB.", "S.S.S"))
				.move(of("pack_circle", Shape.CROSS).damage(12).radius(6.5).width(1.2).count(1).windup(38).weight(1.3))
				.move(of("savage_bite", Shape.CONE).damage(14).radius(5.25).angle(115).windup(16).blockable().weight(1.0))
				.move(of("alpha_howl", Shape.NOVA).damage(12).radius(8.8).windup(24).summon("minecraft:wolf", 2).weight(0.9))
				.move(of("pounce", Shape.LEAP).damage(16).radius(3.6).windup(22).blockable().weight(1.1))
				.move(of("frenzy", Shape.NOVA).damage(11).radius(8.0).windup(25).weight(1.0))
				.pool(0, 1, 2).halfPool(0, 1, 2, 3)
				.fireResistant()
				.build();
	}

	private static BossProfile piglin() {
		return BossProfile.builder("minecraft:piglin", "piglin", "The Hoardkeeper")
				.marker("just_another_bosses.the_gilded")
				.phases(PhaseSpec.of("The Hoardkeeper", "yellow", 35), PhaseSpec.of("The Gilded Sovereign", "red", 65, 7))
				.reach(40).firstCooldown(50).health(25).body(3, 3, 11, 0.4)
				.sound("minecraft:entity.piglin.hurt").colors(0xffd700, 0xfff8dc)
				.altar(AltarSpec.keystone("minecraft:gold_block",
						Map.of('R', "minecraft:nether_gold_ore", 'B', "minecraft:polished_blackstone_bricks"),
						"RBR", "B@B", "RBR"))
				.move(of("coin_toll", Shape.MARK).damage(13).radius(2.6).windup(22).blockable().weight(1.1))
				.move(of("golden_lanes", Shape.CONE).damage(14).radius(8).angle(70).width(0.6).windup(20).blockable().weight(1.0))
				.move(of("gilded_cage", Shape.RING).damage(13).radius(2.9).radius2(0.5).windup(21).blockable().weight(1.0))
				.move(of("debt_chain", Shape.LINE).damage(13).radius(12).width(1.0).windup(16).blockable().pull(0.8)
						.effect("minecraft:slowness", 60, 1).weight(0.9))
				.pool(0, 2).halfPool(0, 1, 2)
				.fireResistant()
				.build();
	}

	private static BossProfile zombifiedPiglin() {
		return BossProfile.builder("minecraft:zombified_piglin", "zombified_piglin", "The Wrathful Dead")
				.marker("just_another_bosses.the_unquiet")
				.phases(PhaseSpec.of("The Wrathful Dead", "red", 35), PhaseSpec.of("The Unquenched Wrath", "yellow", 65, 7))
				.reach(40).firstCooldown(50).health(25).body(3, 3, 11.5, 0.6).undead().fireResistant()
				.sound("minecraft:entity.zombified_piglin.hurt").colors(0xb22222, 0xffe4e1)
				.altar(AltarSpec.offering("minecraft:golden_sword", 1, Map.of('N', "minecraft:red_nether_bricks"),
						"..N..", ".N.N.", "N.@.N", ".N.N.", "..N.."))
				.move(of("reaping_arc", Shape.CONE).damage(15.5).radius(6).angle(100).windup(16).blockable().weight(1.1))
				.move(of("butchers_haunt", Shape.MARK).damage(10.5).radius(3).count(3).windup(21).interval(7).weight(1.0))
				.move(of("grave_miasma", Shape.POOL).damage(9.5).radius(2.8).windup(18).linger(48).pulse(12).soul()
						.effect("minecraft:wither", 60, 0).weight(1.1))
				.move(of("wrath_unbound", Shape.NOVA).damage(14.5).radius(3.0).windup(16).soul().weight(1.0))
				.pool(0, 2).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile polarBear() {
		return BossProfile.builder("minecraft:polar_bear", "polar_bear", "The Glacier Bear")
				.marker("just_another_bosses.the_long_cold")
				.phases(PhaseSpec.of("The Glacier Bear", "blue", 25), PhaseSpec.of("The Glacier Bear", "blue", 75, 9))
				.reach(42).firstCooldown(50).health(30).body(5, 4, 11.5, 0.7)
				.sound("minecraft:entity.polar_bear.hurt").colors(0xe0ffff, 0x00bfff)
				.altar(AltarSpec.offering("minecraft:salmon", 8, Map.of('S', "minecraft:snow_block", 'P', "minecraft:packed_ice"),
						"S.P.S", "..P..", "PP@PP", "..P..", "S.P.S"))
				.move(of("snow_quake", Shape.NOVA).damage(13.5).radius(8.5).windup(20).blockable().launch(0.35).weight(1.1))
				.move(of("ice_charge", Shape.LINE).damage(16).radius(16).width(1.3).windup(26).blockable().weight(1.1))
				.move(of("blizzard_aura", Shape.RING).damage(7.5).radius(11).radius2(0.5).windup(28).soul()
						.effect("minecraft:slowness", 60, 2).weight(0.95))
				.move(of("ice_armor", Shape.NOVA).damage(11).radius(5.0).windup(30).blockable().effect("minecraft:slowness", 80, 2).weight(0.9))
				.move(of("hibernate", Shape.MARK).damage(6).radius(8.0).windup(28).soul().weight(1.0))
				.pool(0, 1).halfPool(0, 1, 2)
				.build();
	}

	private static BossProfile snowGolem() {
		return BossProfile.builder("minecraft:snow_golem", "snow_golem", "The Snow Guardian")
				.marker("just_another_bosses.snowbound_sentinel")
				.phases(PhaseSpec.of("The Snow Guardian", "white", 35), PhaseSpec.of("The Ever-Winter Warden", "blue", 65, 7))
				.reach(38).firstCooldown(50).health(100).body(3, 2, 8.5, 0.3)
				.sound("minecraft:entity.snow_golem.hurt").colors(0xf0ffff, 0x6495ed)
				.altar(AltarSpec.keystone("minecraft:iron_door", Map.of('S', "minecraft:snow_block"),
						"SSS", "S@S", "SSS"))
				.move(of("whiteout", Shape.CONE).damage(9.5).radius(7.0).angle(120).windup(20).blockable()
						.effect("minecraft:blindness", 120, 0).weight(1.0))
				.move(of("snowball_volley", Shape.VOLLEY).damage(7.5).radius(2.1).count(6).windup(24).blockable().weight(1.1))
				.move(of("ice_lance", Shape.LINE).damage(12.5).radius(14).width(1.0).windup(18).weight(1.0))
				.move(of("avalanche", Shape.RING).damage(13).radius(7.8).radius2(2.8).windup(30).blockable().weight(1.0))
				.move(of("snowbound_sentinels", Shape.MARK).damage(9.5).radius(3.1).count(3).windup(20).weight(0.95))
				.pool(1, 2).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile copperGolem() {
		return BossProfile.builder("minecraft:copper_golem", "copper_golem", "The Copper Timekeeper")
				.marker("just_another_bosses.the_hourkeeper")
				.phases(PhaseSpec.of("The Copper Timekeeper", "yellow", 35), PhaseSpec.of("The Final Hour", "white", 65, 7))
				.reach(38).firstCooldown(50).health(35).body(7, 4, 9.5, 0.5)
				.sound("minecraft:entity.copper_golem.hurt").colors(0xb87333, 0xffd700)
				.altar(AltarSpec.keystone("minecraft:bell",
						Map.of('G', "minecraft:waxed_copper_grate", 'C', "minecraft:waxed_cut_copper"),
						"GCG", "C@C", "GCG"))
				.move(of("bell_toll", Shape.NOVA).damage(12.5).radius(7.8).windup(18).pulses(3).interval(8).blockable().weight(1.1))
				.move(of("rod_grid", Shape.MARK).damage(8.5).radius(2.0).count(4).windup(18).soul().weight(1.0))
				.move(of("arc_discharge", Shape.NOVA).damage(10.5).radius(6.2).windup(16).pulses(2).interval(12).soul().weight(1.0))
				.move(of("magnet_pull", Shape.PULL).damage(0).radius(9.5).windup(18).soul().pull(1.0).weight(0.95))
				.move(of("hour_hand", Shape.CONE).damage(12.5).radius(8.0).angle(180).windup(24).blockable().weight(1.0))
				.pool(0, 1).halfPool(0, 1, 2, 3)
				.build();
	}

	private static BossProfile sniffer() {
		return BossProfile.builder("minecraft:sniffer", "sniffer", "The Rootkeeper")
				.marker("just_another_bosses.the_first_root")
				.phases(PhaseSpec.of("The Rootkeeper", "green", 35), PhaseSpec.of("The First Root", "yellow", 65, 7))
				.reach(42).firstCooldown(55).health(32).body(6, 4, 12.5, 0.8)
				.sound("minecraft:entity.sniffer.hurt").colors(0x8b7355, 0x7cfc00)
				.altar(AltarSpec.offering("minecraft:sniffer_egg", 1, Map.of('R', "minecraft:rooted_dirt", 'M', "minecraft:moss_block"),
						"M.R.M", "..R..", "RR@RR", "..R..", "M.R.M"))
				.move(of("root_eruption", Shape.VOLLEY).damage(12.5).radius(3.0).count(3).windup(24).blockable().weight(1.0))
				.move(of("ancient_stomp", Shape.NOVA).damage(13.5).radius(6.8).windup(20).blockable().launch(0.25).weight(1.1))
				.move(of("burrow_dig", Shape.MARK).damage(13).radius(4.2).windup(26).blockable().weight(1.1))
				.move(of("seed_pods", Shape.VOLLEY).damage(9.5).radius(2.8).count(4).windup(19).interval(6).soul().weight(0.95))
				.move(of("primordial_wave", Shape.CONE).damage(9.5).radius(10).angle(120).windup(24).soul().weight(0.95))
				.pool(0, 2).halfPool(0, 1, 2)
				.build();
	}
}
