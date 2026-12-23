package com.arcaneguilds.quest;

import com.arcaneguilds.core.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/**
 * Maps story bosses, minibosses and styles to 2-4 real {@code arcaneguilds} spells so enemies fight with our
 * own spell looks ({@code SpellMotions}, {@code ElementFeel}, {@code Step33Shapes}, Slayer particle-first FX).
 * Never invents moves, never changes terrain, and keeps all damage inside the quest's rating.
 */
public final class BossSpells {
    private BossSpells() {}

    private static final Map<String, List<String>> BY_STYLE = Map.ofEntries(
            Map.entry("vulcan", List.of("arcaneguilds:frost_slip", "arcaneguilds:boulder_throw")),
            Map.entry("wolves", List.of("arcaneguilds:adamantine_shield_bash", "arcaneguilds:anchor_kata")),
            Map.entry("burrow", List.of("arcaneguilds:boulder_throw", "arcaneguilds:earthshaker_bound")),
            Map.entry("ribbons", List.of("arcaneguilds:crumble", "arcaneguilds:dark_ecriture_absolute_shadow")),
            Map.entry("wind_mail", List.of("arcaneguilds:emera_baram", "arcaneguilds:cyclone_snare", "arcaneguilds:downdraft")),
            Map.entry("rat", List.of("arcaneguilds:direct_line_ambush", "arcaneguilds:high_speed_afterimage")),
            Map.entry("ice", List.of("arcaneguilds:ice_make_battle_axe", "arcaneguilds:ice_make_cold_excalibur", "arcaneguilds:frost_slip")),
            Map.entry("time", List.of("arcaneguilds:arc_of_time_age", "arcaneguilds:arc_of_time_rewind_strike", "arcaneguilds:arc_of_time_decay")),
            Map.entry("shades", List.of("arcaneguilds:dark_ecriture_absolute_shadow", "arcaneguilds:crumble")),
            Map.entry("iron_dragon", List.of("arcaneguilds:iron_dragons_club", "arcaneguilds:iron_dragons_drill", "arcaneguilds:iron_dragons_chain")),
            Map.entry("holy", List.of("arcaneguilds:altairis", "arcaneguilds:comet_veil", "arcaneguilds:holy_ray")),
            Map.entry("runes", List.of("arcaneguilds:dark_ecriture_absolute_shadow", "arcaneguilds:dark_ecriture_death")),
            Map.entry("brawler", List.of("arcaneguilds:iron_rock_fist", "arcaneguilds:giant_clap")),
            Map.entry("hair", List.of("arcaneguilds:ember_whip", "arcaneguilds:fire_blast")),
            Map.entry("white_dragon", List.of("arcaneguilds:holy_ray", "arcaneguilds:holy_nova", "arcaneguilds:gleam_step")),
            Map.entry("shadow_dragon", List.of("arcaneguilds:item_shadow_dragon_slayer_blackwing_slice", "arcaneguilds:item_shadow_dragon_slayer_clasp_ambush", "arcaneguilds:item_shadow_dragon_slayer_dusk_bind")),
            Map.entry("sniper", List.of("arcaneguilds:brass_revolver_quick_six", "arcaneguilds:buckshot_pistol_spray")),
            Map.entry("crash", List.of("arcaneguilds:crash", "arcaneguilds:crash_breaker", "arcaneguilds:crash_collapse")),
            Map.entry("black_flame", List.of("arcaneguilds:fire_gods_bellow", "arcaneguilds:fire_gods_ash_rain", "arcaneguilds:black_ash_step")),
            Map.entry("water", List.of("arcaneguilds:item_water_backwater_catch", "arcaneguilds:item_water_breakwater_ring", "arcaneguilds:item_water_cloudburst_needles")),
            Map.entry("fire", List.of("arcaneguilds:fire_blast", "arcaneguilds:blue_fire", "arcaneguilds:ember_whip")),
            Map.entry("earth", List.of("arcaneguilds:boulder_throw", "arcaneguilds:iron_rock_fist", "arcaneguilds:iron_rock_powder_explosion")),
            Map.entry("wind", List.of("arcaneguilds:emera_baram", "arcaneguilds:cyclone_snare", "arcaneguilds:downdraft")),
            Map.entry("lightning", List.of("arcaneguilds:bolt_spear", "arcaneguilds:arc_shield", "arcaneguilds:black_lightning_ball")),
            Map.entry("sword", List.of("arcaneguilds:armadura_fairy_blade_rain", "arcaneguilds:adamantine_shield_bash", "arcaneguilds:anchor_kata")),
            Map.entry("cards", List.of("arcaneguilds:card_call_card", "arcaneguilds:card_cinder_burst")),
            Map.entry("ice_demon", List.of("arcaneguilds:ice_devils_black_ice_lance", "arcaneguilds:ice_devils_cold_grip", "arcaneguilds:glittering_ice")),
            Map.entry("dark_demon", List.of("arcaneguilds:abyss_flare", "arcaneguilds:abyssal_wingburst", "arcaneguilds:dark_ecriture_death")),
            Map.entry("dragon", List.of("arcaneguilds:crimson_lotus_exploding_flame_blade", "arcaneguilds:crimson_lotus_fire_dragons_fist", "arcaneguilds:holy_nova")),
            Map.entry("spirit", List.of("arcaneguilds:holy_ray", "arcaneguilds:holy_nova", "arcaneguilds:andromeda_star_chains")),
            Map.entry("poison", List.of("arcaneguilds:item_poison_dragon_slayer_coiled_venom", "arcaneguilds:item_poison_dragon_slayer_corrosive_coil")),
            Map.entry("speed", List.of("arcaneguilds:high_speed_afterimage", "arcaneguilds:falcon_heavenward"))
    );

    private static final List<String> DEFAULT_SPELLS = List.of("arcaneguilds:fire_blast", "arcaneguilds:bolt_spear");

    /** Picks one real spell id for this mob's style (rotating cleanly so bosses vary between casts). */
    public static String pickSpell(Mob mob, String style, int castIndex) {
        List<String> pool = BY_STYLE.getOrDefault(style == null ? "" : style, DEFAULT_SPELLS);
        return pool.get(Math.floorMod(castIndex, pool.size()));
    }

    /** Returns the full spell list assigned to a style (used by tests and verification). */
    public static List<String> spellsFor(String style) {
        return BY_STYLE.getOrDefault(style == null ? "" : style, DEFAULT_SPELLS);
    }

    /** Broadcasts a real spell FX beat ({@code "windup"}, {@code "release"}, or {@code "impact"}) using our own FX kit. */
    public static void broadcast(ServerLevel level, Mob mob, String moveId, String phase, Vec3 from, Vec3 to,
                                 int ticks, double size) {
        if (level == null || mob == null || moveId == null || moveId.isBlank()) return;
        var t = new CompoundTag();
        t.putString("move", moveId);
        t.putString("phase", phase);
        t.putInt("owner", mob.getId());
        t.putLong("stamp", level.getGameTime());
        t.putInt("ticks", ticks);
        t.putDouble("size", size);
        t.putDouble("x", from.x);
        t.putDouble("y", from.y);
        t.putDouble("z", from.z);
        t.putDouble("u", to.x);
        t.putDouble("v", to.y);
        t.putDouble("w", to.z);
        ModNetwork.broadcastEffect(level, from, t);
    }
}
