package com.arcaneguilds.magic.kit;

import java.util.Set;

/**
 * Authoritative set of registered client FX preset IDs for {@link KitRules} validation (pure
 * common data, zero client imports). Client renderers bind one visual definition per preset ID.
 */
public final class KnownFxPresets {
    private KnownFxPresets() {}

    public static final Set<String> ALL = Set.of(
            // Phase 1 Ice-Make, Water, Fire, Wind, Lightning, Earth
            "arcaneguilds:ice_lance",
            "arcaneguilds:ice_shield",
            "arcaneguilds:ice_eagle",
            "arcaneguilds:snow_dragon",
            "arcaneguilds:water_lock",
            "arcaneguilds:water_slicer",
            "arcaneguilds:purple_rain",
            "arcaneguilds:purple_net",
            "arcaneguilds:storm_shred",
            "arcaneguilds:storm_mail",
            "arcaneguilds:lightning_bolt",
            "arcaneguilds:thunder_palace",
            "arcaneguilds:iron_rock_spikes",
            "arcaneguilds:iron_rock_wall",
            // Holder & Take Over
            "arcaneguilds:moon_flash",
            "arcaneguilds:blumenblatt",
            "arcaneguilds:explosion_cards",
            "arcaneguilds:thunderbolts_fate",
            "arcaneguilds:homing_shot",
            "arcaneguilds:tornado_shot",
            "arcaneguilds:beast_arm",
            "arcaneguilds:lizardman",
            "arcaneguilds:satan_soul",
            "arcaneguilds:soul_extinctor",
            "arcaneguilds:open_gate_leo",
            "arcaneguilds:open_gate_aquarius",
            "arcaneguilds:solid_script_fire",
            "arcaneguilds:solid_script_guard",
            "arcaneguilds:dark_ecriture_pain",
            "arcaneguilds:dark_ecriture_reflection",
            "arcaneguilds:animal_soul_cat",
            "arcaneguilds:animal_soul_penguin",
            "arcaneguilds:line_formation",
            "arcaneguilds:x_formation",
            "arcaneguilds:ground_shattering_wave",
            "arcaneguilds:sacred_song",
            "arcaneguilds:slice_kata",
            "arcaneguilds:gravity_change",
            "arcaneguilds:altairis",
            "arcaneguilds:grand_chariot",
            // Step 2.1 Misc Magics
            "arcaneguilds:falcon_heavenward",
            "arcaneguilds:high_speed_rush",
            "arcaneguilds:direct_line",
            "arcaneguilds:direct_line_rescue",
            "arcaneguilds:giant_fist",
            "arcaneguilds:giant_stomp",
            "arcaneguilds:maguilty_sodom",
            "arcaneguilds:maguilty_rays");

    public static boolean isKnown(String id) {
        return id != null && ALL.contains(id);
    }
}
