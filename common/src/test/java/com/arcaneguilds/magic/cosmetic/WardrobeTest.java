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
        assertEquals(17, Wardrobe.byCategory(Wardrobe.Category.MARK_SPOT).size());
        assertEquals(4, Wardrobe.byCategory(Wardrobe.Category.MARK_MOTIF).size());
        assertEquals(9, Wardrobe.byCategory(Wardrobe.Category.MARK_COLOUR).size());
        assertEquals(17, Wardrobe.byCategory(Wardrobe.Category.CAPE).size());
        assertEquals(14, Wardrobe.byCategory(Wardrobe.Category.OUTFIT).size());
        assertEquals(10, Wardrobe.byCategory(Wardrobe.Category.ACCESSORY).size());
        assertEquals(9, Wardrobe.byCategory(Wardrobe.Category.AURA_COLOUR).size());
        assertEquals(6, Wardrobe.byCategory(Wardrobe.Category.SPELL_TINT).size());
        assertEquals(10, Wardrobe.byCategory(Wardrobe.Category.STYLE_COLOUR).size());
        assertEquals(9, Wardrobe.byCategory(Wardrobe.Category.STYLE_CIRCLE).size());
        assertEquals(11, Wardrobe.byCategory(Wardrobe.Category.STYLE_TRAIL).size());
        assertEquals(9, Wardrobe.byCategory(Wardrobe.Category.STYLE_BURST).size());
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
        for (var q : quests.ordered()) {
            for (String qid : q.questIds()) {
                var quest = quests.quest(qid);
                assertNotNull(quest, qid);
                for (String cos : quest.reward().cosmetics()) {
                    assertNotNull(Wardrobe.get(cos), "unknown quest cosmetic reward " + cos + " in " + quest.id());
                }
            }
        }
    }

    /** Items from the show: each is a reward of the quest it names, and says what it does. */
    @Test
    void showPiecesOnlyComeFromTheCrate() throws Exception {
        var lang = JsonParser.parseReader(new InputStreamReader(
                WardrobeTest.class.getResourceAsStream("/assets/arcaneguilds/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        for (var quest : QuestCatalog.bundled().quests().values())
            for (String id : quest.reward().cosmetics())
                assertFalse(ShowPieces.is(id), quest.id() + " gives " + id);
        for (var piece : ShowPieces.ALL.values()) {
            assertTrue(lang.has("cosmetic.arcaneguilds." + piece.id() + ".effect"), piece.id() + " doesn't say what it does");
            assertEquals(piece.title(), lang.get("cosmetic.arcaneguilds." + piece.id()).getAsString());
            assertEquals(ShowPieces.HINT, lang.get("cosmetic.arcaneguilds." + piece.id() + ".hint").getAsString());
        }
    }

    @Test
    void everyRequipArmourHasModelTexturesAndColours() {
        var catalog = com.arcaneguilds.magic.MagicKits.bundled();
        var swordMagic = catalog.schools().get("arcaneguilds:sword_magic");
        assertNotNull(swordMagic, "sword_magic bundled");
        var armours = swordMagic.arsenal().stream()
                .filter(e -> e.id().startsWith("arcaneguilds:armor_"))
                .toList();
        assertEquals(19, armours.size(), "all 19 Requip armours present");
        for (var entry : armours) {
            assertTrue(com.arcaneguilds.magic.client.RequipModels.has(entry.id()),
                    "missing 3D body for " + entry.id());
            assertTrue(com.arcaneguilds.magic.client.RequipModels.COLOURS.containsKey(entry.id()),
                    "missing swap palette for " + entry.id());
            String slug = entry.id().substring(entry.id().indexOf(':') + 1);
            String entRes = "/assets/arcaneguilds/textures/entity/voxel/requip/" + slug + ".png";
            String guiRes = "/assets/arcaneguilds/textures/gui/requip/" + slug + ".png";
            assertNotNull(WardrobeTest.class.getResource(entRes), "missing entity texture: " + entRes);
            assertNotNull(WardrobeTest.class.getResource(guiRes), "missing gui icon: " + guiRes);
        }
    }
}
