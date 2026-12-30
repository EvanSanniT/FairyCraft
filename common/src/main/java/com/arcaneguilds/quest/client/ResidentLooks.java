package com.arcaneguilds.quest.client;

import java.util.Map;

import static com.arcaneguilds.quest.client.ResidentLooks.Hair.*;
import static com.arcaneguilds.quest.client.ResidentLooks.Dress.*;

/** Original head and costume layers keyed by the person, never by a translated title or shared base skin. */
record ResidentLooks(Hair hair, int colour, Dress dress, int cloth) {
    enum Hair { CROP, SWEEP, BOB, BRAID, BUN, MANE, BEARD, CREST, CAP, WRAP, GOGGLES, SPECS }
    enum Dress { COAT, SCARF, APRON, MANTLE, VEST, STOLE, STRAP, MEDAL, KEY, CLOCK, LEAVES, RAGS }

    private static Map.Entry<String, ResidentLooks> look(String id, Hair hair, int colour, Dress dress, int cloth) {
        return Map.entry(id, new ResidentLooks(hair, colour, dress, cloth));
    }

    static final Map<String, ResidentLooks> ALL = Map.ofEntries(
        // Story cast. The workers at the landmarks keep the same design when they appear in side stories.
        look("worried_boy", CROP, 0x603C32, SCARF, 0xBC3C39),
        look("guild_master", BEARD, 0xE4D2B8, MANTLE, 0x403462),
        look("hakobe_hut_keeper", CAP, 0x604037, SCARF, 0x365B73),
        look("author_son", SPECS, 0x633529, COAT, 0x23535B),
        look("mansion_maid", BUN, 0x473C52, APRON, 0xF4ECE1),
        look("station_conductor", CAP, 0x403238, COAT, 0x23395C),
        look("railford_signal_keeper", GOGGLES, 0xA5502E, STRAP, 0x92472B),
        look("guild_master_envoy", SWEEP, 0xCBB487, MEDAL, 0x334877),
        look("island_boatman", WRAP, 0x402E2A, VEST, 0x2B797F),
        look("galuna_village_chief", BEARD, 0xC3B7BF, STOLE, 0x614278),
        look("guild_scout", BRAID, 0x944B35, STRAP, 0x80542B),
        look("celestial_mage_ally", BOB, 0x794334, KEY, 0x274473),
        look("spirit_world_herald", MANE, 0xE2DAB9, STOLE, 0x605295),
        look("council_watcher", SWEEP, 0x283449, MANTLE, 0x355B8C),
        look("resort_captive", MANE, 0x784F3C, RAGS, 0x8D7560),
        look("town_festival_steward", BUN, 0x533047, MEDAL, 0xAC3651),
        look("guild_alliance_envoy", BRAID, 0x49382D, MEDAL, 0x397664),
        look("walking_city_salvager", GOGGLES, 0x935334, APRON, 0x5B4336),
        look("anima_survivor", CROP, 0x454565, RAGS, 0x35678E),
        look("s_class_trial_proctor", CREST, 0x995936, MEDAL, 0x873B42),
        look("seven_years_caretaker", BUN, 0xB8A99A, APRON, 0x718369),
        look("reformed_debt_collector", SWEEP, 0x4F3232, VEST, 0x603855),
        look("games_herald", CREST, 0x644562, COAT, 0x9C3045),
        look("gate_clocksmith", SPECS, 0x90909F, CLOCK, 0x66417F),
        look("labyrinth_cartographer", BRAID, 0xB76636, STRAP, 0x614129),
        look("flame_altar_apprentice", CREST, 0x743E32, STOLE, 0xBD461D),
        look("forest_saint", BEARD, 0xADBE96, LEAVES, 0x27624A),
        look("cube_shore_exorcist", WRAP, 0x3D354D, STOLE, 0x524366),
        look("face_canyon_sentinel", BOB, 0x372A47, MANTLE, 0x7D335F),
        look("last_council_survivor", SWEEP, 0xA6A2B5, RAGS, 0x475677),
        // Story Quarter guides.
        look("guide_battle_of_fairy_tail", CROP, 0x4F3531, MEDAL, 0xB74728),
        look("guide_daybreak", SPECS, 0xA16C45, VEST, 0x6B3540),
        look("guide_edolas_story", GOGGLES, 0x405470, CLOCK, 0x2E7783),
        look("guide_eisenwald", CROP, 0x3B2C26, COAT, 0x485765),
        look("guide_galuna_island", WRAP, 0x33263B, STRAP, 0x526590),
        look("guide_grand_magic_games", BOB, 0xB46D3A, VEST, 0x8C293C),
        look("guide_hakobe", SWEEP, 0x977354, SCARF, 0x467795),
        look("guide_loke", BRAID, 0x493D75, KEY, 0x653D82),
        look("guide_oracion_seis", CROP, 0x3D3027, STRAP, 0x43653C),
        look("guide_phantom_lord", CREST, 0x242D3C, SCARF, 0x514579),
        look("guide_sun_village", MANE, 0x62352B, SCARF, 0xB95327),
        look("guide_tartaros", SPECS, 0xB7AD98, MEDAL, 0x545281),
        look("guide_tenrou", SWEEP, 0x5C3730, LEAVES, 0x428352),
        look("guide_tower_of_heaven", CROP, 0x47343F, STRAP, 0x416C82),
        look("guide_x791", BEARD, 0xB09D8C, VEST, 0x6C5141),
        // Towns, side stories and repeatable work.
        look("acalypha_porter", WRAP, 0x63392B, STRAP, 0xA55532),
        look("acalypha_trader", BUN, 0x683D35, COAT, 0x3F6971),
        look("airship_deserter", GOGGLES, 0x423A30, RAGS, 0x685340),
        look("balsam_rice_farmer", WRAP, 0x564239, VEST, 0x75864C),
        look("balsam_tea_master", BUN, 0x43383C, STOLE, 0x437456),
        look("black_market_broker", SWEEP, 0x302833, COAT, 0x5D3149),
        look("caravan_ghost", MANE, 0xACC5BC, RAGS, 0x708C95),
        look("carnival_barker", CROP, 0xAC4834, COAT, 0x982D59),
        look("clover_beekeeper", CAP, 0x674B33, APRON, 0xD6A64B),
        look("clover_hall_steward", SPECS, 0x57422E, MEDAL, 0x377459),
        look("council_clerk", BOB, 0x503C44, VEST, 0x36527F),
        look("council_jailer", CROP, 0x372A2B, KEY, 0x435067),
        look("council_records_keeper", SPECS, 0xD0BB91, COAT, 0x314A74),
        look("council_usher", CROP, 0x463639, MEDAL, 0x345C87),
        look("crocus_gardener", BRAID, 0xAE683E, LEAVES, 0x437D45),
        look("crocus_palace_guard", CROP, 0x53454B, MANTLE, 0x893147),
        look("dragon_grave_watcher", BEARD, 0x85767B, STOLE, 0x5E556F),
        look("duel_reporter", CAP, 0x58432E, VEST, 0x357174),
        look("freesia_flower_picker", BOB, 0xD28B54, LEAVES, 0x659653),
        look("freesia_perfumer", MANE, 0x674259, STOLE, 0xAE5482),
        look("guild_barkeep", BUN, 0x912F3E, APRON, 0xE8D2A7),
        look("guild_bounty_warden", BEARD, 0x684533, STRAP, 0x70402A),
        look("guild_quartermaster", SPECS, 0x503D34, VEST, 0x795031),
        look("guild_trainer", CREST, 0x60302E, STRAP, 0xA74130),
        look("harbour_lamplighter", CAP, 0x7F6441, COAT, 0x37586A),
        look("hosenka_bath_keeper", BUN, 0x453040, APRON, 0x74B1B1),
        look("hosenka_lantern_maker", WRAP, 0x524253, APRON, 0x994336),
        look("job_board_clerk", SPECS, 0x9B593D, VEST, 0x3C5C83),
        look("lacrima_smith", GOGGLES, 0x563932, APRON, 0x653C2D),
        look("lacrima_vale_foreman", CAP, 0x757069, STRAP, 0xA2602E),
        look("lost_exceed_scout", CROP, 0xDEC68C, SCARF, 0x327DB1),
        look("magnolia_town_planner", SPECS, 0x593248, COAT, 0x526348),
        look("malba_sand_sailor", WRAP, 0x503126, SCARF, 0xAF6236),
        look("malba_sun_priest", MANE, 0xDAAD72, STOLE, 0xC5792D),
        look("margaret_gondolier", CAP, 0x493438, VEST, 0x336384),
        look("margaret_stonecarver", WRAP, 0x59433A, APRON, 0x746F64),
        look("moon_shrine_novice", BRAID, 0x373657, STOLE, 0x605C9D),
        look("mountain_cave_hermit", BEARD, 0xC6B294, SCARF, 0x73533D),
        look("oak_castle_watchman", CROP, 0x573E34, MANTLE, 0x44634B),
        look("oak_lumberjack", BEARD, 0x963F25, VEST, 0x874937),
        look("old_hall_sweeper", BUN, 0xA99D90, APRON, 0x716052),
        look("onibus_playwright", SWEEP, 0x764635, COAT, 0x743867),
        look("onibus_stagehand", GOGGLES, 0x302A36, STRAP, 0x4F4661),
        look("road_warden", CROP, 0x534436, MEDAL, 0x4E5E74),
        look("shirotsume_innkeeper", BUN, 0x5A302A, APRON, 0xB28153),
        look("shirotsume_skater", BOB, 0x51385D, SCARF, 0x68A8CF),
        look("sunken_shrine_priestess", BRAID, 0x43577D, STOLE, 0x287984),
        look("swamp_hag_of_the_reeds", MANE, 0x657B48, LEAVES, 0x3A5837),
        look("theatre_owner", BEARD, 0x554843, COAT, 0x792F44),
        look("trial_master", CREST, 0xC1AD8B, MEDAL, 0x723E35),
        look("worried_archivist", SPECS, 0x4C434A, VEST, 0x715087),
        look("wyvern_ranch_keeper", GOGGLES, 0xB26732, STRAP, 0x7B5034)
    );
}
