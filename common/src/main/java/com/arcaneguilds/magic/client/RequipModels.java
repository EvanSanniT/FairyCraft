package com.arcaneguilds.magic.client;

import java.util.Map;

/** The Requip armours that have a body of their own ({@code voxel/requip}), with their two colours. */
public final class RequipModels {
    private RequipModels() {}

    public static boolean has(String armourId) {
        return COLOURS.containsKey(armourId);
    }

    /** Primary and accent RGB tints per Requip armour (used by swap flash & preview). */
    public static final Map<String, int[]> COLOURS = Map.ofEntries(
            Map.entry("arcaneguilds:armor_heavens_wheel", new int[] {0xCFD8E4, 0xEEF6FF}),
            Map.entry("arcaneguilds:armor_morning_star", new int[] {0xF5A52E, 0xFFE9B4}),
            Map.entry("arcaneguilds:armor_black_wing", new int[] {0x2A2733, 0xC9D2E0}),
            Map.entry("arcaneguilds:armor_flame_empress", new int[] {0xA3221E, 0xF0802C}),
            Map.entry("arcaneguilds:armor_sea_empress", new int[] {0x3FA89A, 0x8FE4DA}),
            Map.entry("arcaneguilds:armor_lightning_empress", new int[] {0xE9C04A, 0x8FC4F0}),
            Map.entry("arcaneguilds:armor_adamantine", new int[] {0x646E7C, 0x4890D0}),
            Map.entry("arcaneguilds:armor_purgatory", new int[] {0x2E2C38, 0x8A8CA6}),
            Map.entry("arcaneguilds:armor_ataraxia", new int[] {0xFBF6F2, 0xC8323A}),
            Map.entry("arcaneguilds:armor_nakagami", new int[] {0x2F56B8, 0xE9B93F}),
            Map.entry("arcaneguilds:armor_armadura_fairy", new int[] {0xF28AB8, 0xFFF4FA}),
            Map.entry("arcaneguilds:armor_heart_kreuz", new int[] {0xC9D1DC, 0x2F4C94}),
            Map.entry("arcaneguilds:armor_piercing", new int[] {0x8FB0A0, 0xD3DCE4}),
            Map.entry("arcaneguilds:armor_rabbit", new int[] {0xE8D5B8, 0xFFF5DF}),
            Map.entry("arcaneguilds:armor_giants", new int[] {0xD49B34, 0xFFE066}),
            Map.entry("arcaneguilds:armor_wind_god", new int[] {0xC89A34, 0xB0FFD8}),
            Map.entry("arcaneguilds:armor_robe_of_yuen", new int[] {0x7A3FA0, 0xF6B8CC}),
            Map.entry("arcaneguilds:armor_thousand_arms", new int[] {0xE9C25A, 0xC8323A}),
            Map.entry("arcaneguilds:armor_seduction", new int[] {0xA8243E, 0xFFA0C0}),
            Map.entry("arcaneguilds:clothing_clear_heart", new int[] {0xB3262B, 0xFFD86A})
    );
}
