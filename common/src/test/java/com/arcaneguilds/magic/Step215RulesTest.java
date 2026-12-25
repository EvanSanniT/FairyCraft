package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.KnownFxPresets;
import com.arcaneguilds.magic.kit.MoveDef;

import org.junit.jupiter.api.Test;

import java.util.HashSet;

/**
 * Step 2.15 (Evan's pick 1 after step 2.13): every full-form spell and every item spell has its own
 * look, not one borrowed from another move (Darkness Wave used to draw Lyon's ice dragon).
 */
class Step215RulesTest {
    @Test
    void everyFormAndItemSpellHasItsOwnLook() {
        int count = 0;
        var presets = new HashSet<String>();
        for (MoveDef m : MagicKits.bundled().moves().values()) {
            if (!m.behavior().flag("form_only", false)) continue;
            count++;
            String preset = m.fx().preset();
            // Two starters had their own look before they had these ids.
            String own = switch (m.id()) {
                case "arcaneguilds:five_layered_sacred_song" -> "arcaneguilds:sacred_song";
                case "arcaneguilds:undrawn_slice_kata" -> "arcaneguilds:slice_kata";
                default -> m.id();
            };
            assertEquals(own, preset, m.id() + " draws its own look (preset id = move id)");
            assertTrue(KnownFxPresets.isKnown(preset), preset + " is a registered look");
            assertTrue(presets.add(preset), preset + " is used by one spell only");
        }
        assertEquals(29 + 77 + 36 + 96 + 36 + 112 + 96 + 8 + 360 + 4 * 32 + 63, count, "16 + 192 full-form spells (including Darkness & Astral Body), 15 + 77 + 36 + 36 + 112 item/soul-partial spells, the six right-click Weapon Arts and 360 step 4.9 school item spells and the 32 spells each of Guns, Cards, Requip and Celestial and 63 of swords, dolls and staves moved onto their items");
    }
}
