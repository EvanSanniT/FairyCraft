package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.MagicKits;

import org.junit.jupiter.api.Test;

/** Step 2.12: full form names in the HUD title, the level-up flash and the next-level preview. */
class Step212HudTest {
    @Test
    void fullFormsShowShortNames() {
        assertEquals("Satan Soul", FormSlots.shortName(MagicKits.def("arcaneguilds:satan_soul_full")));
        assertEquals("Beast Soul", FormSlots.shortName(MagicKits.def("arcaneguilds:beast_soul_full")));
        assertEquals("", FormSlots.shortName(null));
    }

    @Test
    void theFlashFiresOnlyWhenTheSameMoveGainsALevel() {
        assertFalse(SpellHud.levelledUp(3, "arcaneguilds:a", 1), "First sight");
        assertFalse(SpellHud.levelledUp(3, "arcaneguilds:a", 1));
        assertTrue(SpellHud.levelledUp(3, "arcaneguilds:a", 2), "Level 1 -> 2");
        assertFalse(SpellHud.levelledUp(3, "arcaneguilds:b", 4), "A different move swapped in");
        assertFalse(SpellHud.levelledUp(3, "arcaneguilds:a", 2), "Swapped back");
    }

    @Test
    void theTooltipSaysWhatTheNextLevelGives() {
        var eagle = MagicKits.def("arcaneguilds:ice_make_eagle");
        String gain = com.arcaneguilds.magic.progress.Mastery.nextLevelGain(eagle, 1);
        assertTrue(gain.contains("Mana") && gain.contains("+5% damage"), gain);
        assertEquals("", com.arcaneguilds.magic.progress.Mastery.nextLevelGain(eagle, 5), "Nothing past Level 5");
    }
}
