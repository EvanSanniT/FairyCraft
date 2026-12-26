package com.arcaneguilds.guild;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuildNamesTest {
    @Test
    void ordinaryNamesPass() {
        for (String name : new String[]{"Fairy_Tail", "BlueFlame", "Bass_Hunters", "Classic", "Essex", "Dickens", "Scunthorpers", "Grape", "Analysts", "Cocktail", "Assassins", "Sabertooth", "Night_Raid", "Moonlit"})
            assertNull(GuildNames.refusal(name), name);
    }

    @Test
    void insultsAndDisguisesDont() {
        for (String name : new String[]{"FuckYou", "f_u_c_k", "Sh1tLords", "fuuuuck", "N4zi", "big_ass", "BigDick", "KKK"})
            assertNotNull(GuildNames.refusal(name), name);
    }

    @Test
    void nobodyPosesAsTheServer() {
        for (String name : new String[]{"Admin", "STAFF", "MagicCouncil", "Magic_Council", "Rune_Knights"})
            assertNotNull(GuildNames.refusal(name), name);
    }
}
