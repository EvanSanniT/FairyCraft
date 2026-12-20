package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.quest.QuestCatalog;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WardrobeTest {
    @Test
    void everyCosmeticHasTextureAndLangKeys() throws Exception {
        var langStream = WardrobeTest.class.getResourceAsStream("/assets/arcaneguilds/lang/en_us.json");
        assertNotNull(langStream, "en_us.json present");
        var lang = JsonParser.parseReader(new InputStreamReader(langStream, StandardCharsets.UTF_8)).getAsJsonObject();

        var ids = new HashSet<String>();
        for (Wardrobe.Entry e : Wardrobe.all()) {
            assertTrue(ids.add(e.id()), "unique id: " + e.id());
            assertTrue(lang.has(e.translationKey()), "missing lang key: " + e.translationKey());
            assertTrue(lang.has(e.hintKey()), "missing hint lang key: " + e.hintKey());

            String iconRes = "/assets/arcaneguilds/" + e.iconTexture();
            assertNotNull(WardrobeTest.class.getResource(iconRes), "missing icon texture: " + iconRes);

            String ent = e.entityTexture();
            if (ent != null) {
                String entRes = "/assets/arcaneguilds/" + ent;
                assertNotNull(WardrobeTest.class.getResource(entRes), "missing entity texture: " + entRes);
            }
        }
        assertEquals(7, Wardrobe.byCategory(Wardrobe.Category.MARK_SPOT).size());
        assertEquals(4, Wardrobe.byCategory(Wardrobe.Category.MARK_MOTIF).size());
        assertEquals(8, Wardrobe.byCategory(Wardrobe.Category.MARK_COLOUR).size());
        assertEquals(12, Wardrobe.byCategory(Wardrobe.Category.CAPE).size());
        assertEquals(12, Wardrobe.byCategory(Wardrobe.Category.OUTFIT).size());
        assertEquals(8, Wardrobe.byCategory(Wardrobe.Category.AURA_COLOUR).size());
        assertEquals(6, Wardrobe.byCategory(Wardrobe.Category.SPELL_TINT).size());
    }

    @Test
    void approvedCatalogIdsAndRulesMatch() {
        assertNull(Wardrobe.get("aura_vermilion_jade"), "old id removed");
        assertNotNull(Wardrobe.get("aura_breeze_jade"), "Evan approved aura_breeze_jade");
        Wardrobe.Entry vestments = Wardrobe.get(Wardrobe.SAINT_VESTMENTS_ID);
        assertNotNull(vestments);
        assertEquals(3, vestments.minPrestige(), "Grand Mage Vestments requires Prestige III");
        assertTrue(Wardrobe.hasZeroStats());
    }

    @Test
    void questCatalogParsesCosmeticRewards() {
        var quests = QuestCatalog.bundled();
        var bookQuest = quests.quest("how_it_works/the_quest_book");
        assertNotNull(bookQuest);
        assertEquals(List.of("cape_travellers_drape"), bookQuest.reward().cosmetics());
        for (var ch : quests.ordered()) {
            for (String qid : ch.questIds()) {
                var q = quests.quest(qid);
                assertNotNull(q, qid);
                for (String cos : q.reward().cosmetics()) {
                    assertNotNull(Wardrobe.get(cos), "unknown quest cosmetic reward " + cos + " in " + q.id());
                }
            }
        }
    }
}
