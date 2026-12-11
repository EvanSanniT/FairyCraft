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
}
