package com.arcaneguilds.quest.client;

/** Dress by occupation. The same resident keeps their tools when appearing in another chapter. */
final class StoryOutfits {
    private StoryOutfits() {}

    static String resident(String id) {
        return switch (id) {
            case "guide_battle_of_fairy_tail" -> "plumed_helm,tabard";
            case "guide_daybreak", "author_son", "worried_archivist" -> "book";
            case "guide_edolas_story", "council_records_keeper" -> "book,white_cape";
            case "guide_eisenwald", "council_jailer" -> "helm,glaive";
            case "guide_galuna_island", "island_boatman", "margaret_gondolier" -> "staff,sash";
            case "guide_grand_magic_games", "carnival_barker" -> "hat,sash";
            case "guide_hakobe", "mountain_cave_hermit" -> "staff,pack";
            case "guide_loke" -> "halo,book";
            case "celestial_mage_ally" -> "book";
            case "guide_oracion_seis" -> "hood,pack";
            case "guild_scout" -> "sword";
            case "guide_phantom_lord", "guild_bounty_warden" -> "shoulder,sword";
            case "guide_sun_village", "caravan_ghost" -> "cape,pack";
            case "guide_tartaros", "council_clerk" -> "tabard,book";
            case "guide_tenrou" -> "shoulder,white_cape";
            case "s_class_trial_proctor" -> "trial_shoulder,white_cape";
            case "guide_tower_of_heaven", "road_warden" -> "helm,sword,tabard";
            case "guide_x791", "old_hall_sweeper" -> "sash,staff";
            case "lacrima_smith", "lacrima_vale_foreman", "margaret_stonecarver" -> "hammer,pack";
            case "acalypha_porter", "walking_city_salvager", "reformed_debt_collector",
                    "guild_quartermaster", "acalypha_trader", "anima_survivor", "worried_boy" -> "pack";
            case "oak_lumberjack" -> "axe,pack";
            case "oak_castle_watchman" -> "helm,shoulder,glaive";
            case "council_watcher", "face_canyon_sentinel" -> "glaive";
            case "crocus_palace_guard", "council_usher" -> "plumed_helm,glaive";
            case "dragon_grave_watcher", "black_market_broker" -> "hood";
            case "resort_captive", "airship_deserter" -> "";
            case "lost_exceed_scout" -> "wings";
            case "guild_trainer", "trial_master", "ogre_collector" -> "shoulder,sash";
            case "guild_alliance_envoy", "guild_master_envoy", "games_herald" -> "white_cape";
            case "forest_saint", "galuna_village_chief", "spirit_world_herald", "sunken_shrine_priestess",
                    "moon_shrine_novice", "malba_sun_priest" -> "halo,staff";
            case "swamp_hag_of_the_reeds", "freesia_perfumer" -> "hat,staff";
            case "theatre_owner", "onibus_playwright" -> "hat,book";
            case "station_conductor", "railford_signal_keeper" -> "book";
            case "job_board_clerk", "magnolia_town_planner", "duel_reporter", "labyrinth_cartographer",
                    "clover_hall_steward", "gate_clocksmith", "last_council_survivor" -> "book,sash";
            case "harbour_lamplighter", "hakobe_hut_keeper", "wyvern_ranch_keeper", "cube_shore_exorcist" -> "staff,pack";
            default -> "";
        };
    }

    static String fighter(String look, String gear) {
        if (!gear.isBlank()) return gear;
        return switch (look) {
            case "ogre_collector" -> "shoulder,sash";
            case "rival_duelist" -> "sword,sash";
            case "eisenwald_grunt" -> "shoulder";
            case "dream_sleeper" -> "hood";
            default -> "";
        };
    }
}
