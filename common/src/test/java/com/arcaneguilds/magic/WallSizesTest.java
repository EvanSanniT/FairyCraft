package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

/**
 * Every defensive wall or shield uses Ice-Make: Shield's size (Evan, 2026-12-09): narrow on a
 * tap, wide when held, 2 tall. These checks keep a new or edited wall move from drifting.
 */
class WallSizesTest {
    private static final Set<String> WALLS = Set.of(
            "arcaneguilds:ice_make_shield", "arcaneguilds:iron_rock_wall", "arcaneguilds:solid_script_guard",
            "arcaneguilds:dark_ecriture_reflection", "arcaneguilds:x_formation",
            "arcaneguilds:wool_wall", "arcaneguilds:tower_of_dingir",
            // Step 3.9a item spells
            "arcaneguilds:adamantine_barrier", "arcaneguilds:card_woman_wall", "arcaneguilds:ataraxia_stillness",
            "arcaneguilds:nakagami_robe_guard", "arcaneguilds:sea_empress_undertow_guard",
            // Step 3.9b key spells
            "arcaneguilds:gemini_copy", "arcaneguilds:horologium_shelter",
            // Step 3.9c soul spells
            "arcaneguilds:alegria_mirth_shield", "arcaneguilds:gargoyle_full_statue_guard", "arcaneguilds:rhino_full_iron_hide_wall",
            "arcaneguilds:owl_full_wise_ward", "arcaneguilds:frog_full_lily_pad", "arcaneguilds:turtle_full_fortress",
            // Step 3.10 item and soul spells
            "arcaneguilds:bison_full_iron_coat", "arcaneguilds:card_mist_veil", "arcaneguilds:columba_gentle_ward",
            "arcaneguilds:crab_full_shell_ward", "arcaneguilds:croc_full_thick_scales", "arcaneguilds:cygnus_feather_shield",
            "arcaneguilds:deer_full_calm_coat", "arcaneguilds:ghoul_full_grave_guard", "arcaneguilds:goat_full_wool_guard",
            "arcaneguilds:mephit_full_brimstone_guard", "arcaneguilds:perseus_mirror_shield", "arcaneguilds:sculptor_stone_guard",
            "arcaneguilds:sprite_full_shadow_ward", "arcaneguilds:thousand_arms_multi_guard", "arcaneguilds:wind_god_gale_ward",
            "arcaneguilds:item_earth_tablet_bulwark", "arcaneguilds:item_seith_magic_marionette_screen",
            "arcaneguilds:pool_b_ice_make_cocoon", "arcaneguilds:pool_b_solid_script_bastion",
            "arcaneguilds:pool_b_wind_wall", "arcaneguilds:sky_gods_tempest_wall",
            "arcaneguilds:pool_p8_ice_make_wall", "arcaneguilds:pool_p8_ice_make_rampart",
            "arcaneguilds:pool_p8_requip_pavise", "arcaneguilds:pool_b_arc_of_time_unspent_hour",
            // Phase 4 spell audit
            "arcaneguilds:arc_shield", "arcaneguilds:card_magic_shield_card", "arcaneguilds:demon_wall",
            "arcaneguilds:giant_body_wall", "arcaneguilds:shadow_dragons_shade_wall", "arcaneguilds:wool_shield",
            "arcaneguilds:pool_b_abyssal_counter", "arcaneguilds:pool_b_arc_of_embodiment_phantom_keep",
            "arcaneguilds:pool_b_basalt_enclosure",
            // Phase 4 Part 4 fair-fights
            "arcaneguilds:pool_b_firebreak_guard", "arcaneguilds:pool_b_giant_knee_guard");

    private static boolean isWall(MoveDef m) {
        String type = m.behavior().type();
        return KnownBehaviors.WALL.equals(type) || KnownBehaviors.SHIELD.equals(type);
    }

    @Test
    void theIceShieldSizesAreTheReference() {
        assertEquals(2.0, 2 * IceGuard.halfWidth(false), 1e-9, "tap: 2 wide");
        assertEquals(3.2, 2 * IceGuard.halfWidth(true), 1e-9, "hold: 3.2 wide");
        assertEquals(2.0, 2 * IceGuard.HEIGHT, 1e-9, "2 tall");
        assertEquals(2.6, 2 * IceGuard.halfWidth(IceGuard.MEDIUM_SIZE), 1e-9, "short hold: 2.6 wide");
        assertFalse(IceGuard.wide(IceGuard.CHARGE_TICKS - 1));
        assertTrue(IceGuard.wide(IceGuard.CHARGE_TICKS));
        assertEquals(IceGuard.SMALL, IceGuard.size(IceGuard.MEDIUM_CHARGE_TICKS - 1));
        assertEquals(IceGuard.MEDIUM_SIZE, IceGuard.size(IceGuard.MEDIUM_CHARGE_TICKS));
        assertEquals(IceGuard.LARGE, IceGuard.size(IceGuard.CHARGE_TICKS));
        for (int size = IceGuard.SMALL; size <= IceGuard.LARGE; size++)
            assertEquals(size, IceGuard.sizeOf(IceGuard.halfWidth(size)));
        assertEquals(IceGuard.REACH, Casting.ROCK_REACH, 1e-9, "grounded walls stand as far out as the ice");
        assertEquals(IceGuard.HEIGHT, Casting.ROCK_HALF_HEIGHT, 1e-9, "grounded walls are as tall as the ice");
    }

    @Test
    void everyWallMoveIsListedAndHoldsForTheWideWall() {
        var found = new TreeSet<String>();
        for (MoveDef m : MagicKits.bundled().moves().values()) {
            if (!isWall(m)) continue;
            found.add(m.id());
            assertTrue(m.charge(), m.id() + " is a hold-to-widen (charge) cast like Ice-Make: Shield");
            assertTrue(m.windupTicks() > IceGuard.CHARGE_TICKS, m.id() + " can be held long enough to widen");
            assertEquals(IceGuard.WIDE, m.radius(), 1e-9, m.id() + " lists the wide half width as its radius");
            assertFalse(m.behavior().params().containsKey("reach") || m.behavior().params().containsKey("half_height"),
                    m.id() + " must not set its own wall size");
            assertFalse(m.behavior().params().containsKey("life_ticks"),
                    m.id() + " must not set its own life: walls last 1/2/3 s by size (IceGuard.lifeTicks)");
        }
        assertEquals(new TreeSet<>(WALLS), found, "defensive walls");
    }

    @Test
    void defensivesLastOneToThreeSecondsBySize() {
        // Evan, 2026-12-11: defensive shields last 3 s at most, by size: small 1 s, medium 2 s, large 3 s.
        assertEquals(20, IceGuard.lifeTicks(IceGuard.SMALL), "small wall: 1 s");
        assertEquals(40, IceGuard.lifeTicks(IceGuard.MEDIUM_SIZE), "medium wall: 2 s");
        assertEquals(60, IceGuard.lifeTicks(IceGuard.LARGE), "large wall: 3 s");
        assertEquals(20, IceGuard.lifeTicks(false), "tapped wall: 1 s");
        assertEquals(60, IceGuard.lifeTicks(true), "fully held wall: 3 s");
        assertEquals(60, IceGuard.SIZELESS_LIFE_TICKS, "sizeless defensives: 3 s");
        assertEquals(IceGuard.SIZELESS_LIFE_TICKS,
                MagicKits.def("arcaneguilds:storm_mail").behavior().integer("duration_ticks", 0), "Storm Mail: 3 s");
        assertEquals(IceGuard.SIZELESS_LIFE_TICKS, Casting.MAIL_TICKS, "Storm Mail's look lasts as long as it does");
        assertEquals(5, MagicKits.def("arcaneguilds:beast_soul_iron_hide").behavior().integer("plates", 0),
                "Iron Hide: 5 circling plates");
        assertEquals(IceGuard.SIZELESS_LIFE_TICKS,
                MagicKits.def("arcaneguilds:beast_soul_iron_hide").behavior().integer("duration_ticks", 0),
                "Iron Hide: 3 s");
        assertTrue(Casting.ROCK_WALL_TICKS <= IceGuard.HELD_LIFE_TICKS
                && Casting.SCRIPT_GUARD_TICKS <= IceGuard.HELD_LIFE_TICKS, "wall looks fit the 3 s life");
    }

    @Test
    void focusCannotCutTheHoldBelowTheWideThreshold() {
        // A held cast auto-releases at the end of its wind-up, so even the fastest wind-up must
        // still reach the wide wall.
        var cfg = com.arcaneguilds.magic.progress.StatsConfig.DEFAULT;
        for (String id : WALLS) {
            int fastest = com.arcaneguilds.magic.progress.Stats.windupTicks(MagicKits.def(id).windupTicks(), 1000, cfg);
            assertTrue(IceGuard.wide(fastest), id + " still widens at maximum Focus (" + fastest + " ticks)");
        }
    }
}
