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
            "arcaneguilds:wool_wall"); // step 2.14: Aries's key

    private static boolean isWall(MoveDef m) {
        String type = m.behavior().type();
        return KnownBehaviors.WALL.equals(type) || KnownBehaviors.SHIELD.equals(type);
    }

    @Test
    void theIceShieldSizesAreTheReference() {
        assertEquals(2.0, 2 * IceGuard.halfWidth(false), 1e-9, "tap: 2 wide");
        assertEquals(3.2, 2 * IceGuard.halfWidth(true), 1e-9, "hold: 3.2 wide");
        assertEquals(2.0, 2 * IceGuard.HEIGHT, 1e-9, "2 tall");
        assertFalse(IceGuard.wide(IceGuard.CHARGE_TICKS - 1));
        assertTrue(IceGuard.wide(IceGuard.CHARGE_TICKS));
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
                    m.id() + " must not set its own life: walls last 2 s tapped / 4 s held (IceGuard.lifeTicks)");
        }
        assertEquals(new TreeSet<>(WALLS), found, "defensive walls");
    }

    @Test
    void defensivesLastTwoToFourSeconds() {
        // Evan, 2026-12-10: shields and defensive spells last 2-4 s (tap 2 s, held 4 s, sizeless 3 s).
        assertEquals(40, IceGuard.lifeTicks(false), "tapped wall: 2 s");
        assertEquals(80, IceGuard.lifeTicks(true), "held wall: 4 s");
        assertEquals(60, IceGuard.SIZELESS_LIFE_TICKS, "sizeless defensives: 3 s");
        assertEquals(IceGuard.SIZELESS_LIFE_TICKS,
                MagicKits.def("arcaneguilds:storm_mail").behavior().integer("duration_ticks", 0), "Storm Mail: 3 s");
        assertEquals(IceGuard.SIZELESS_LIFE_TICKS, Casting.MAIL_TICKS, "Storm Mail's look lasts as long as it does");
        assertTrue(MagicKits.def("arcaneguilds:beast_soul_iron_hide").behavior().text("self_effects", "")
                .contains("resistance:" + IceGuard.SIZELESS_LIFE_TICKS + ":"), "Iron Hide: 3 s");
        assertTrue(Casting.ROCK_WALL_TICKS <= IceGuard.HELD_LIFE_TICKS
                && Casting.SCRIPT_GUARD_TICKS <= IceGuard.HELD_LIFE_TICKS, "wall looks fit the 4 s life");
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
