package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.SpellReach;
import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class Step35RulesTest {
    private static final Map<String, School> WAVE = Map.of(
            "ice_devil_mirror", School.ICE_DEVIL_SLAYER,
            "sky_god_shrine", School.SKY_GOD_SLAYER,
            "lightning_god_shrine", School.LIGHTNING_GOD_SLAYER,
            "fire_god_shrine", School.FIRE_GOD_SLAYER);

    @Test
    void schoolsAreLostOnlyAndUseExistingTrialSources() {
        var catalog = MagicKits.bundled();
        for (var entry : WAVE.entrySet()) {
            var school = entry.getValue();
            var kit = catalog.enabled().get(school.id);
            assertNotNull(kit, school.id);
            assertTrue(school.lostMagic && kit.lostMagic() && !kit.wip());
            assertEquals(2, kit.starterMoves().size());
            assertEquals(18, PoolLadder.laddered(kit).size(), "2 original pool moves and 8 from each wave");
            assertEquals(List.of(), KitRules.validate(kit, catalog.moves()));
            var teacher = LostSources.get(entry.getKey());
            assertNotNull(teacher);
            assertSame(school, teacher.school());
            if (school == School.ICE_DEVIL_SLAYER) {
                assertEquals("mirror", teacher.kind());
                assertEquals("tartaros_reached", teacher.locked());
                assertEquals(Set.of("mirror"), teacher.routes().keySet());
            } else {
                assertEquals("shrine", teacher.kind());
            }
            for (var id : kit.starterMoves()) {
                assertTrue(catalog.move(id).cooldownTicks() <= 20, id);
            }
        }
    }

    @Test
    void allSchoolMovesUseInheritedPowerBandsAndReachCaps() throws IOException {
        var catalog = MagicKits.bundled();
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(catalog, bands).stream()
                .filter(row -> WAVE.values().stream().anyMatch(school -> school.id.equals(row.school())))
                .filter(row -> !row.tier().startsWith("item_")).toList();  // step 4.9 item spells use the item bands
        assertEquals(24 + 64, rows.size(), "plus 8 moves per school from each pool wave");
        for (var row : rows) {
            assertTrue(row.tier().equals("lost_starter") || row.tier().equals("lost_pool"));
            assertNotNull(bands.band(row.key()), "Dedicated Lost Magic band missing for " + row.key());
            assertEquals(bands.band(row.key()), row.band());
            assertTrue(row.band().contains(row.score()), () -> row.move() + " " + row.tooltip());
            var move = catalog.move(row.move());
            assertTrue(move.range() <= SpellReach.maxReach(move), row.move());
        }
        System.out.print(BalanceReport.csv(rows));
    }

    @Test
    void slayerBreathsUseTheClashCone() {
        var catalog = MagicKits.bundled();
        for (var id : List.of("ice_devils_rage", "sky_gods_bellow", "lightning_gods_bellow", "fire_gods_bellow")) {
            var breath = catalog.move("arcaneguilds:" + id);
            assertEquals(KnownBehaviors.CONE, breath.behavior().type());
            assertTrue(breath.behavior().flag("clash_roar", false));
            assertEquals("arcaneguilds:dragon_roar", breath.fx().preset());
        }
    }

    /** Evan (Dec 12): the father's second round uses the real Ice Devil Slayer kit, all four moves. */
    @Test
    void devilRoundUsesTheIceDevilKit() {
        var kit = MagicKits.bundled().enabled().get(School.ICE_DEVIL_SLAYER.id);
        var expected = new java.util.HashSet<>(kit.starterMoves());
        expected.addAll(kit.poolMoves().subList(0, 2));   // the kit as it was; pool wave A moves are learned later
        assertEquals(expected, Set.copyOf(MirrorDuel.DEVIL_MOVES));
        assertTrue(MirrorDuel.DEVIL_HEALTH > 0 && MirrorDuel.DEVIL_HEALTH <= 1);
        assertTrue(MirrorDuel.CRACKED_GAP < 1 && MirrorDuel.CRACKED_WINDUP < 1);
    }

    /** Evan (Dec 12, "as long as it's not too overpowered"): the armour's shock stays well under a starter hit. */
    @Test
    void armourShockStaysSmallAndHealIsTethered() {
        var catalog = MagicKits.bundled();
        var armour = catalog.move("arcaneguilds:lightning_gods_armour");
        double shock = armour.behavior().num("shock_melee", 0);
        assertTrue(shock > 0 && shock <= 4, "shock " + shock);
        assertEquals(0, armour.damage());
        assertTrue(catalog.move("arcaneguilds:god_slayer_heal").behavior().flag("tether", false));
    }

    @Test
    void copiedMovementFormsRunLikeTheStudents() {
        var run = TravelModes.MODES.get("arcaneguilds:high_speed");
        assertEquals(run.distance(.5), MirrorDuel.travelSpeed(run, .5), 1e-9);
        assertEquals(0, MirrorDuel.travelSpeed(TravelModes.MODES.get("arcaneguilds:fire"), .5), 1e-9);
    }
}
