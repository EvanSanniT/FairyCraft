package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.SpellReach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SpellReachTest {
    @Test
    void everyMoveReachesNoFartherThanItsKindAllows() {
        var catalog = MagicKits.bundled();
        List<String> far = new ArrayList<>();
        for (var m : catalog.moves().values())
            if (m.range() > SpellReach.maxReach(m) + 1e-9)
                far.add(m.id() + " reaches " + m.range() + " (max " + SpellReach.maxReach(m) + ")");
        assertTrue(far.isEmpty(), () -> "Spells reaching past the reach rule:\n" + String.join("\n", far));
    }

    @Test
    void aquariusLandsCloseAndBigBlastsReachLessThanSmallOnes() {
        var moves = MagicKits.bundled().moves();
        var aquarius = moves.get("arcaneguilds:open_gate_aquarius");
        assertTrue(SpellReach.aimedArea(aquarius));
        assertTrue(aquarius.range() <= 12, "Aquarius's wave lands near Lucy, not across the field");
        assertTrue(SpellReach.maxReach(moves.get("arcaneguilds:grand_chariot"))
                < SpellReach.maxReach(moves.get("arcaneguilds:the_prayers_fountain")));
        assertEquals(SpellReach.RIFLE_MAX, SpellReach.maxReach(moves.get("arcaneguilds:target_lock")));
        assertEquals(SpellReach.GUN_MAX, SpellReach.maxReach(moves.get("arcaneguilds:homing_shot")));
        assertEquals(SpellReach.SHOT_MAX, SpellReach.maxReach(moves.get("arcaneguilds:ice_make_eagle")));
    }

    @Test
    void holdsStopAtSixteenBlocksAndSlayerRoarsAndWingsReachFarther() {
        var moves = MagicKits.bundled().moves();
        for (var m : moves.values())
            if (SpellReach.longHold(m)) assertTrue(m.range() <= SpellReach.HOLD_MAX, m.id() + " holds from " + m.range());
        assertTrue(SpellReach.longHold(moves.get("arcaneguilds:water_lock")));
        assertTrue(SpellReach.longHold(moves.get("arcaneguilds:iron_rock_spikes")));
        assertFalse(SpellReach.longHold(moves.get("arcaneguilds:sleep_magic")), "a slow is not a hold");
        for (var id : List.of("fire", "sky", "iron", "lightning", "poison", "shadow"))
            assertEquals(16, moves.get("arcaneguilds:" + id + "_dragons_roar").range(), id);
        for (var id : List.of("fire_dragons", "sky_dragons", "white_shadow_dragons"))
            assertEquals(10, moves.get("arcaneguilds:" + id + (id.startsWith("white") ? "_twilight_wing" : "_wing_attack")).range(), id);
    }
}
