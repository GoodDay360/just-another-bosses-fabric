package com.goodday360.justanotherbosses.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The real advancement/compendium roster, copied from the Rust bosses modules. */
final class AdvancementData {
	private AdvancementData() {
	}


	private static Map<Character, String> keyMap(Object... pairs) {
		Map<Character, String> map = new LinkedHashMap<>();
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			map.put((Character) pairs[i], (String) pairs[i + 1]);
		}
		return map;
	}

	static List<Advancements.BossAdvancement> entries() {
		List<Advancements.BossAdvancement> list = new ArrayList<>();
		list.add(new Advancements.BossAdvancement(
			"blaze", "Cinder Blaze", "Put out the fire that stole from the Rift.",
			"minecraft:blaze_rod", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"MMMMM", "M...M", "M.@.M", "M...M", "MMMMM"}, keyMap('M', "minecraft:magma_block"), "minecraft:fire_charge", 4, null)));
		list.add(new Advancements.BossAdvancement(
			"bogged", "Bogged Archer", "Lay the fen's archer to rest",
			"minecraft:brown_mushroom", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {".R.R.", "RMMMR", ".M@M.", "RMMMR", ".R.R."}, keyMap('R', "minecraft:mangrove_roots", 'M', "minecraft:mud"), "minecraft:tipped_arrow", 4, null)));
		list.add(new Advancements.BossAdvancement(
			"breeze", "Gale Breeze", "Scatter the gale that will not settle",
			"minecraft:wind_charge", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..T..", ".CTC.", "TT@TT", ".CTC.", "..T.."}, keyMap('T', "minecraft:tuff_bricks", 'C', "minecraft:chiseled_tuff_bricks"), "minecraft:breeze_rod", 3, null)));
		list.add(new Advancements.BossAdvancement(
			"creaking", "Pale Creaking", "Fell the guardian of the pale garden.",
			"minecraft:resin_brick", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {"L...L", ".PPP.", ".P@P.", ".PPP.", "L...L"}, keyMap('L', "minecraft:pale_oak_log", 'P', "minecraft:pale_moss_block"), null, 0, "minecraft:creaking_heart")));
		list.add(new Advancements.BossAdvancement(
			"creeper", "Fuse Creeper", "End the creeper that chose its own end.",
			"minecraft:gunpowder", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"M...M", ".M.M.", "..@..", ".M.M.", "M...M"}, keyMap('M', "minecraft:mossy_cobblestone"), null, 0, "minecraft:tnt")));
		list.add(new Advancements.BossAdvancement(
			"elder_guardian", "Ancient Guardian", "Break the ancient guardian beneath the waves.",
			"minecraft:heart_of_the_sea", null, Advancements.Tier.MAJOR_BOSS,
			Advancements.Encounter.lingering("It keeps watch in an Ocean Monument")));
		list.add(new Advancements.BossAdvancement(
			"endermite", "Pearl Endermite", "Crush what the pearl let through",
			"minecraft:ender_pearl", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"COC", "O@O", "COC"}, keyMap('C', "minecraft:chiseled_stone_bricks", 'O', "minecraft:obsidian"), "minecraft:ender_pearl", 4, null)));
		list.add(new Advancements.BossAdvancement(
			"evoker", "Rift Evoker", "Silence the voice that speaks for the Rift.",
			"minecraft:totem_of_undying", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {"D.D.D", ".WWW.", "DW@WD", ".WWW.", "D.D.D"}, keyMap('D', "minecraft:dark_oak_log", 'W', "minecraft:dark_oak_planks"), "minecraft:totem_of_undying", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"ghast", "Wailing Ghast", "End the grief that haunts the Nether.",
			"minecraft:ghast_tear", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"B.S.B", ".SSS.", "SS@SS", ".SSS.", "B.S.B"}, keyMap('S', "minecraft:soul_soil", 'B', "minecraft:bone_block"), null, 0, "minecraft:crying_obsidian")));
		list.add(new Advancements.BossAdvancement(
			"guardian", "Tide Guardian", "End the watch kept beneath the tide.",
			"minecraft:prismarine_shard", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"DPD", "P@P", "DPD"}, keyMap('P', "minecraft:prismarine_bricks", 'D', "minecraft:dark_prismarine"), null, 0, "minecraft:sea_lantern")));
		list.add(new Advancements.BossAdvancement(
			"hoglin", "Crimson Hoglin", "Break the beast that leads the herd",
			"minecraft:crimson_fungus", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"C.C", "NNN", "N@N", "NNN", "C.C"}, keyMap('C', "minecraft:crimson_stem", 'N', "minecraft:nether_wart_block"), null, 0, "minecraft:shroomlight")));
		list.add(new Advancements.BossAdvancement(
			"husk", "Dune Husk", "Lay the desert's debt to rest",
			"minecraft:dead_bush", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..S..", ".S.S.", "S.@.S", ".S.S.", "..S.."}, keyMap('S', "minecraft:chiseled_sandstone"), "minecraft:name_tag", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"magma_cube", "Molten Cube", "Cool the fire beneath the world",
			"minecraft:magma_cream", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"KBK", "B@B", "KBK"}, keyMap('B', "minecraft:basalt", 'K', "minecraft:blackstone"), "minecraft:magma_cream", 6, null)));
		list.add(new Advancements.BossAdvancement(
			"parched", "Desert Parched", "Settle the debt the desert left behind.",
			"minecraft:bone", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {".B.", "SSS", "S@S", "SSS", ".B."}, keyMap('B', "minecraft:bone_block", 'S', "minecraft:smooth_sandstone"), "minecraft:skull_pottery_sherd", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"phantom", "Night Phantom", "Ground the phantom that hunts the sleepless.",
			"minecraft:phantom_membrane", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..W..", "..W..", "WW@WW", "..W..", "..W.."}, keyMap('W', "minecraft:black_wool"), "minecraft:phantom_membrane", 4, null)));
		list.add(new Advancements.BossAdvancement(
			"wither", "Devourer of Souls", "Set its stolen souls free",
			"minecraft:nether_star", "minecraft:wither_skeleton_skull", Advancements.Tier.MAJOR_BOSS,
			Advancements.Encounter.rite(new String[] {"minecraft:wither_skeleton_skull", "minecraft:wither_skeleton_skull", "minecraft:wither_skeleton_skull", "minecraft:soul_sand", "minecraft:soul_sand", "minecraft:soul_sand", null, "minecraft:soul_sand", null}, new String[] {"Build it upright", "Set the skulls last"}, null, 0)));
		list.add(new Advancements.BossAdvancement(
			"zombie", "Undead Lord", "Prove to the undead lord that you are worthy",
			"minecraft:zombie_head", "minecraft:zombie_head", Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.rite(new String[] {"minecraft:soul_sand", "minecraft:gold_block", "minecraft:soul_sand", "minecraft:gold_block", null, "minecraft:gold_block", "minecraft:soul_sand", "minecraft:gold_block", "minecraft:soul_sand"}, new String[] {"Lay it flat on the ground", "Drop 64 at the center (one by one is fine)"}, "minecraft:rotten_flesh", 64)));
		list.add(new Advancements.BossAdvancement(
			"bonewright", "The Last Archer", "Lay the Bonewright's bow to rest",
			"minecraft:bow", "minecraft:skeleton_skull", Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"B.B.B", ".D.D.", "B.@.B", ".D.D.", "B.B.B"}, keyMap('B', "minecraft:bone_block", 'D', "minecraft:deepslate_diamond_ore"), "minecraft:spectral_arrow", 16, null)));
		list.add(new Advancements.BossAdvancement(
			"warden", "What the Silence Hid", "Slay what the Deep Dark kept buried",
			"minecraft:echo_shard", null, Advancements.Tier.MAJOR_BOSS,
			Advancements.Encounter.lingering("The Corrupted lingers where the deep dark listens")));
		list.add(new Advancements.BossAdvancement(
			"piglin_brute", "The Gilded Warden", "Take the golden hall from its warden",
			"minecraft:golden_axe", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {"G...G", ".PPP.", ".P@P.", ".PPP.", "G...G"}, keyMap('G', "minecraft:gilded_blackstone", 'P', "minecraft:polished_blackstone_bricks"), "minecraft:golden_helmet", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"pillager", "The Raid Captain", "Break the captain who leads the raid",
			"minecraft:crossbow", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..L..", ".C.C.", "L.@.L", ".C.C.", "..L.."}, keyMap('L', "minecraft:dark_oak_log", 'C', "minecraft:cobblestone"), "minecraft:goat_horn", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"ravager", "The Unyoked Ravager", "Break the beast that broke its chains",
			"minecraft:saddle", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {".H.", "HLH", "H@H", "HLH", ".H."}, keyMap('H', "minecraft:hay_block", 'L', "minecraft:dark_oak_log"), "minecraft:saddle", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"silverfish", "The Infested Nest", "Wake what the stone was hiding",
			"minecraft:infested_stone_bricks", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"CMC", "M@M", "CMC"}, keyMap('C', "minecraft:cracked_stone_bricks", 'M', "minecraft:mossy_stone_bricks"), null, 0, "minecraft:chiseled_stone_bricks")));
		list.add(new Advancements.BossAdvancement(
			"slime", "The Devouring Slime", "Leave nothing of the slime behind",
			"minecraft:slime_ball", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..M..", ".MBM.", "MB@BM", ".MBM.", "..M.."}, keyMap('M', "minecraft:mud", 'B', "minecraft:bone_block"), null, 0, "minecraft:slime_block")));
		list.add(new Advancements.BossAdvancement(
			"stray", "The Rimebound Archer", "Release the archer from its watch",
			"minecraft:tipped_arrow", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"SSS", "P.P", "P@P", "P.P", "SSS"}, keyMap('S', "minecraft:snow_block", 'P', "minecraft:packed_ice"), null, 0, "minecraft:blue_ice")));
		list.add(new Advancements.BossAdvancement(
			"vex", "The Unbidden Vex", "Send it back where it came from",
			"minecraft:iron_sword", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"L.P.L", ".....", "P.@.P", ".....", "L.P.L"}, keyMap('L', "minecraft:soul_lantern", 'P', "minecraft:dark_oak_planks"), "minecraft:iron_sword", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"vindicator", "The Last Vindicator", "End the order that outlived its house",
			"minecraft:iron_axe", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"CPC", "P@P", "CPC"}, keyMap('C', "minecraft:cobblestone", 'P', "minecraft:dark_oak_planks"), "minecraft:writable_book", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"witch", "The Coven Matriarch", "Break the hex that outlived its maker",
			"minecraft:brewing_stand", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..N..", ".SSS.", "NS@SN", ".SSS.", "..N.."}, keyMap('N', "minecraft:nether_wart_block", 'S', "minecraft:spruce_planks"), null, 0, "minecraft:cauldron")));
		list.add(new Advancements.BossAdvancement(
			"wither_skeleton", "The Cinder Knight", "Release the knight from its oath",
			"minecraft:wither_skeleton_skull", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"BNB", "S.S", "S@S", "S.S", "BNB"}, keyMap('B', "minecraft:blackstone", 'N', "minecraft:nether_bricks", 'S', "minecraft:soul_sand"), "minecraft:wither_skeleton_skull", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"zoglin", "The Fearless Zoglin", "Put down what the Rift left unafraid",
			"minecraft:crimson_fungus", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {".C.C.", "C...C", "..@..", "C...C", ".C.C."}, keyMap('C', "minecraft:crimson_stem"), "minecraft:warped_fungus", 4, null)));
		list.add(new Advancements.BossAdvancement(
			"zombie_villager", "The Greedy Villager", "End what the rot kept standing",
			"minecraft:emerald", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"P.P", "C@C", "PCP"}, keyMap('P', "minecraft:oak_planks", 'C', "minecraft:cobblestone"), null, 0, "minecraft:emerald_block")));
		list.add(new Advancements.BossAdvancement(
			"iron_golem", "The Iron Warden", "Release the guardian from its oath",
			"minecraft:iron_block", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {"MIM", "I@I", "MIM"}, keyMap('I', "minecraft:iron_block", 'M', "minecraft:mossy_cobblestone"), null, 0, "minecraft:carved_pumpkin")));
		list.add(new Advancements.BossAdvancement(
			"enderman", "The Rift Seer", "Slay the seer that cannot look away",
			"minecraft:ender_eye", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"O.O.O", ".....", "O.@.O", ".....", "O.O.O"}, keyMap('O', "minecraft:obsidian"), "minecraft:ender_eye", 3, null)));
		list.add(new Advancements.BossAdvancement(
			"spider", "The Silk Widow", "Free the souls caught in her web",
			"minecraft:spider_eye", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"W...W", ".W.W.", "..@..", ".W.W.", "W...W"}, keyMap('W', "minecraft:cobweb"), "minecraft:spider_eye", 4, null)));
		list.add(new Advancements.BossAdvancement(
			"cave_spider", "The Deep Stalker", "Silence the spider in the deep shaft",
			"minecraft:fermented_spider_eye", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"FPF", "...", ".@.", "...", "FPF"}, keyMap('F', "minecraft:oak_fence", 'P', "minecraft:oak_planks"), "minecraft:fermented_spider_eye", 3, null)));
		list.add(new Advancements.BossAdvancement(
			"drowned", "The Drowned Captain", "Lay the captain of the wreck to rest",
			"minecraft:trident", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {".S.", "S.S", "S@S", "S.S", ".S."}, keyMap('S', "minecraft:spruce_planks"), "minecraft:heart_of_the_sea", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"wolf", "The Grey Alpha", "End the pack's endless hunt",
			"minecraft:bone", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"S.S.S", ".BBB.", "SB@BS", ".BBB.", "S.S.S"}, keyMap('S', "minecraft:snow_block", 'B', "minecraft:bone_block"), "minecraft:rabbit_foot", 2, null)));
		list.add(new Advancements.BossAdvancement(
			"piglin", "The Hoardkeeper", "Break the piglin that guards the vault",
			"minecraft:gold_block", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"RBR", "B@B", "RBR"}, keyMap('R', "minecraft:nether_gold_ore", 'B', "minecraft:polished_blackstone_bricks"), null, 0, "minecraft:gold_block")));
		list.add(new Advancements.BossAdvancement(
			"zombified_piglin", "The Wrathful Dead", "Lay the rage to rest",
			"minecraft:golden_sword", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"..N..", ".N.N.", "N.@.N", ".N.N.", "..N.."}, keyMap('N', "minecraft:red_nether_bricks"), "minecraft:golden_sword", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"polar_bear", "The Glacier Bear", "Break the winter that never ends",
			"minecraft:packed_ice", null, Advancements.Tier.MINI_BOSS,
			Advancements.Encounter.altar(new String[] {"S.P.S", "..P..", "PP@PP", "..P..", "S.P.S"}, keyMap('P', "minecraft:packed_ice", 'S', "minecraft:snow_block"), "minecraft:salmon", 8, null)));
		list.add(new Advancements.BossAdvancement(
			"snow_golem", "The Snow Guardian", "End the watch beneath the snow",
			"minecraft:carved_pumpkin", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"SSS", "S@S", "SSS"}, keyMap('S', "minecraft:snow_block"), null, 0, "minecraft:iron_door")));
		list.add(new Advancements.BossAdvancement(
			"copper_golem", "The Copper Timekeeper", "Stop the clock that will not end",
			"minecraft:lightning_rod", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"GCG", "C@C", "GCG"}, keyMap('G', "minecraft:waxed_copper_grate", 'C', "minecraft:waxed_cut_copper"), null, 0, "minecraft:bell")));
		list.add(new Advancements.BossAdvancement(
			"sniffer", "The Rootkeeper", "Put the buried keeper back to sleep",
			"minecraft:sniffer_egg", null, Advancements.Tier.MOB_BOSS,
			Advancements.Encounter.altar(new String[] {"M.R.M", "..R..", "RR@RR", "..R..", "M.R.M"}, keyMap('R', "minecraft:rooted_dirt", 'M', "minecraft:moss_block"), "minecraft:sniffer_egg", 1, null)));
		list.add(new Advancements.BossAdvancement(
			"ender_dragon", "The Last Flight", "Grant the last guardian its rest",
			"minecraft:dragon_head", "minecraft:dragon_head", Advancements.Tier.FINAL_BOSS,
			Advancements.Encounter.lingering("The Corrupted lingers beyond the sealed sky")));
		return list;
	}
}
