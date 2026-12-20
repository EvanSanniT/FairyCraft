"""Armour set looks (Evan, Dec 20: every set looks different, shown on the body in 3D if the player wants).

family: plate | robe | coat | leather (the 3D shape and the icon shapes)
mat:    plate | scale | crystal | cloth | leather (the surface pattern)
colours: base, trim, accent (emblem), fur
"""
SETS = [
    # town sets (shops, story arcs)
    ("guild_uniform",              "coat",    "cloth",   0x3E6FB0, 0xE8E2D0, 0xE25A5A, 0xCFC6B0),
    ("rune_knight_armour",         "plate",   "plate",   0xC9CED6, 0x2E4A8C, 0xE8C14A, 0xD8D8D8),
    ("phantom_lord_gear",          "coat",    "cloth",   0x2B2F3A, 0x6B8FA8, 0x9FD3E8, 0x55606E),
    ("council_robes",              "robe",    "cloth",   0xEDE6D6, 0xC9A54A, 0x6A3E9E, 0xF4F0E6),
    ("allied_forces_gear",         "coat",    "cloth",   0x5E6B3E, 0xB9A06A, 0xE8E2D0, 0x8A8A6A),
    ("royal_army_plate",           "plate",   "plate",   0x8C93A3, 0xB8463E, 0xE3C45A, 0xA0A0A8),
    ("grimoire_heart_robes",       "robe",    "cloth",   0x3A2E44, 0xA33A3A, 0xE0C060, 0x5A4A60),
    ("twilight_ogre_leathers",     "leather", "leather", 0x6E4B30, 0xA88A5C, 0xC0503A, 0x8C7A66),
    ("sabertooth_uniform",         "coat",    "cloth",   0xE6E1D3, 0x2D2D33, 0xD9A93A, 0xF0ECE0),
    ("sun_village_giant_furs",     "leather", "leather", 0x8A6A44, 0xC9B48A, 0xD9822B, 0xE8DCC6),
    ("tartaros_gear",              "plate",   "plate",   0x2A2430, 0x8A2A3A, 0xC04CC0, 0x4A3A50),
    # world sets (chests, drops, quest caches)
    ("hargeon_port_leathers",      "leather", "leather", 0x8A5A36, 0x3D5E7A, 0xE8D8B0, 0xCBB89A),
    ("onibus_travellers_coat",     "coat",    "cloth",   0x7A6A50, 0x4A3A2A, 0xC9A86A, 0xA89878),
    ("clover_town_mage_garb",      "robe",    "cloth",   0x4E8A4A, 0xE0D7A8, 0xF0E070, 0x7AAA6A),
    ("lamia_scale_coat",           "coat",    "scale",   0x3D7F7A, 0xC9B05A, 0xE6E0D0, 0x6AA8A0),
    ("blue_pegasus_suit",          "coat",    "cloth",   0x2C3E70, 0xE8E8F0, 0x8FC8F0, 0x4A5E90),
    ("rune_knight_captains_plate", "plate",   "plate",   0xD8DCE4, 0x26407E, 0xF0CE4A, 0xE8E8EE),
    ("galuna_moonstone_mail",      "plate",   "scale",   0x6E6AA8, 0xD8D6F0, 0xB04A6A, 0x9A96C8),
    ("fiore_wanderers_cloak",      "robe",    "cloth",   0x7A6248, 0xB7A07A, 0x4A7A5A, 0x9A8468),
    ("mermaid_heel_kimono",        "robe",    "cloth",   0xD8789A, 0xF2E2C4, 0x3A6A9A, 0xE8A0B8),
    ("quatro_cerberus_vest",       "leather", "leather", 0x5A4A3A, 0xC46A2A, 0xE8D07A, 0xA89070),
    ("lacrima_crystal_plate",      "plate",   "crystal", 0x6FC8E6, 0xE8F6FF, 0x3A7ACA, 0xA8E0F0),
    ("era_council_warden_plate",   "plate",   "plate",   0xE8E2CC, 0x3E3A5A, 0xC9A54A, 0xF0ECDC),
    ("crocus_watch_leathers",      "leather", "leather", 0xA0704A, 0xD9C27A, 0x9A2E2E, 0xD8C8A8),
    ("crocus_royal_guard_armour",  "plate",   "plate",   0xB8BCC8, 0xC9A54A, 0x9A2E3E, 0xD0D0D8),
    ("raven_tail_cloak",           "robe",    "cloth",   0x24222C, 0x6A3A8A, 0xC0C0D0, 0x3A3644),
    ("ethernano_woven_robe",       "robe",    "crystal", 0x5ACBB8, 0xEAF6F0, 0xF0D060, 0x8AE0D0),
    ("sun_palace_regalia",         "robe",    "cloth",   0xF0C04A, 0xFFF2C0, 0xC0402A, 0xF8D880),
    ("bosco_mercenary_gear",       "leather", "leather", 0x6A5A48, 0x9A9AA0, 0xB03030, 0x8A7A6A),
    ("crime_sorciere_mantle",      "robe",    "cloth",   0x5A2A6A, 0xD9C27A, 0xE8E8F0, 0x7A4A8A),
    ("tenrou_pilgrims_robe",       "robe",    "cloth",   0xE6D6B0, 0x6A8A4A, 0xC04A3A, 0xF0E6CC),
    ("dragon_bone_mail",           "plate",   "scale",   0xE8DEC4, 0x6A5A48, 0xC04A2A, 0xF0E8D8),
    ("magic_council_ethernano_plate", "plate", "crystal", 0xEEF0F6, 0x6A4AAE, 0x5AC8E0, 0xF8F8FC),
    ("caracole_isle_divers_suit",  "leather", "leather", 0x2E6A8A, 0xE8C04A, 0xF0F0F0, 0x4A8AA8),
    ("pergrande_knight_plate",     "plate",   "plate",   0x9AA4B0, 0x3A6A3A, 0xE8D07A, 0xB8C0C8),
    ("seven_kin_battle_garb",      "coat",    "cloth",   0x8A2A2A, 0xE8C86A, 0x2A2A30, 0xAA4A4A),
    ("etherious_hide_armour",      "leather", "scale",   0x3A2A3A, 0xA02A4A, 0xE05AE0, 0x5A3A5A),
    ("abyss_palace_relic_mail",    "plate",   "scale",   0x2A3A5A, 0xC9A54A, 0x8AE0F0, 0x4A5A7A),
    ("bellwake_dockhand_coat",     "coat",    "cloth",   0x4A5A6A, 0xC8B08A, 0xE8E2D0, 0x6A7A8A),
    ("worth_woodsea_ranger_garb",  "leather", "leather", 0x4A6A3A, 0x8A6A3A, 0xD9C27A, 0x7A8A5A),
    ("dragon_scale_mail",          "plate",   "scale",   0xA83A2A, 0xE8C04A, 0xF0E0A0, 0xC85A4A),
    ("face_lacrima_plate",         "plate",   "crystal", 0xA6E8F8, 0x3A4A6A, 0xFFFFFF, 0xD0F4FC),
    ("black_dragon_scale_mail",    "plate",   "scale",   0x1E1E26, 0x7A2A2A, 0xE04A2A, 0x3A3A46),
]
