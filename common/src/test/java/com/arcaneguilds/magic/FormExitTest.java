package com.arcaneguilds.magic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 11): casting a spell that isn't your partial form's own takes you out of that form. */
class FormExitTest {
    @Test
    void onlyTheFormsOwnSpellsKeepAPartialFormUp() {
        var moves = MagicKits.bundled().moves();
        var satan = moves.get("arcaneguilds:satan_soul");
        var bull = moves.get("arcaneguilds:beast_arm_iron_bull");
        assertFalse(FormSlots.leavesForm(satan, moves.get("arcaneguilds:soul_extinctor")), "Soul Extinctor needs Satan Soul");
        assertFalse(FormSlots.leavesForm(satan, satan), "recasting the form lets go through FormBehavior");
        assertTrue(FormSlots.leavesForm(bull, moves.get("arcaneguilds:ice_make_eagle")), "another magic's spell");
        assertFalse(FormSlots.leavesForm(bull, moves.get("arcaneguilds:beast_arm_black_bull")), "Iron Bull's own spell");
        assertFalse(FormSlots.leavesForm(bull, moves.get("arcaneguilds:beast_soul_lizardman")), "a form swap, not an exit");
        assertFalse(FormSlots.leavesForm(moves.get("arcaneguilds:satan_soul_full"), moves.get("arcaneguilds:ice_make_eagle")),
                "a full form's bar is its own loadout");
    }
}
