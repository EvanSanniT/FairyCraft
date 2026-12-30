package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.QuestCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checks scoped resident texture mappings, fallback safety, and unresolved quest skin resources. */
class StoryVisualReviewTest {
    private static boolean hasQuestTexture(String key) {
        return StoryVisualReviewTest.class.getResource("/assets/arcaneguilds/textures/entity/quest/" + key + ".png") != null;
    }

    @Test
    void scopedPersonTexturesExistAndAreValidKeys() {
        var residents = QuestCatalog.bundled().npcs();
        for (var entry : QuestNpcRenderer.PERSON_TEXTURES.entrySet()) {
            assertTrue(residents.containsKey(entry.getKey()), "Mapped person must exist: " + entry.getKey());
            assertTrue(entry.getValue().matches("[a-z0-9_]+"), "Valid texture key: " + entry.getValue());
            assertTrue(hasQuestTexture(entry.getValue()), "Missing texture PNG for: " + entry.getValue());
        }
        // Shared bases must never be globally redirected for one person.
        assertFalse(QuestNpcRenderer.PERSON_TEXTURES.containsKey("guild_master"));
        assertFalse(QuestNpcRenderer.PERSON_TEXTURES.containsKey("black_market_broker"));
        assertEquals("guild_master", QuestNpcRenderer.resolveTextureKey("guild_master", "guild_master"));
        assertEquals("ogre_collector", QuestNpcRenderer.resolveTextureKey("black_market_broker", "ogre_collector"));
        assertEquals("townsfolk", QuestNpcRenderer.resolveTextureKey("worried_boy", "townsfolk"));
        assertEquals("guild_mage", QuestNpcRenderer.resolveTextureKey("guide_tenrou", "guild_mage"));
        // Old-save NBT entities carrying a shared base still receive their scoped personal texture.
        assertEquals("s_class_trial_proctor", QuestNpcRenderer.resolveTextureKey("s_class_trial_proctor", "guild_master"));
        assertEquals("celestial_mage_ally", QuestNpcRenderer.resolveTextureKey("celestial_mage_ally", "guild_mage"));
        assertEquals("author_son", QuestNpcRenderer.resolveTextureKey("author_son", "townsfolk"));
    }

    @Test
    void invalidOrUnknownLookFallsBackSafely() {
        assertEquals("guild_mage", QuestNpcRenderer.resolveTextureKey("unknown_npc", null));
        assertEquals("guild_mage", QuestNpcRenderer.resolveTextureKey("unknown_npc", ""));
        assertEquals("guild_mage", QuestNpcRenderer.resolveTextureKey("unknown_npc", "../bad"));
        assertEquals("custom_skin", QuestNpcRenderer.resolveTextureKey("unknown_npc", "custom_skin"));
    }

    @Test
    void allResidentsAndStoryMagesResolveToExistingTextures() {
        var cat = QuestCatalog.bundled();
        for (var npc : cat.npcs().values()) {
            String key = QuestNpcRenderer.resolveTextureKey(npc.id(), npc.look());
            assertTrue(hasQuestTexture(key), "Missing NPC texture " + key + " for " + npc.id());
        }
        for (var q : cat.quests().values()) {
            var ch = cat.chapter(q.chapter());
            if (ch == null || ch.kind() != QuestCatalog.Kind.STORY) continue;
            for (var t : q.tasks()) {
                if (t.type() != QuestCatalog.TaskType.DEFEAT) continue;
                if (t.target().equals("arcaneguilds:story_mage")) {
                    assertNotNull(t.look());
                    assertTrue(hasQuestTexture(t.look()), "Missing story_mage texture " + t.look() + " in " + q.id());
                } else if (t.target().equals("arcaneguilds:story_beast")) {
                    String path = "/assets/arcaneguilds/textures/entity/" + (t.look().equals("dorma_anim") ? "" : "story/") + t.look();
                    assertNotNull(StoryVisualReviewTest.class.getResource(path + ".png"), "Missing beast PNG " + path);
                    assertNotNull(StoryVisualReviewTest.class.getResource(path + "_glow.png"), "Missing beast glow " + path);
                }
            }
        }
    }

    @Test
    void skinPackManifestParsesValidEntriesAndPrefersExactEncounterNames() {
        var json = com.google.gson.JsonParser.parseString("""
                {
                  "residents": {
                    "guild_master": { "texture": "makarov", "slim": false, "hide_layer": true, "hide_extra": true, "scale": 0.58 },
                    "too_tiny": { "texture": "tiny", "slim": false, "scale": 0.05 },
                    "bad_key": { "texture": "../escape", "slim": false }
                  },
                  "fighters": {
                    "fire_element_mage": { "texture": "totomaru", "slim": true }
                  },
                  "encounters": {
                    "Memory of the Flame": { "texture": "custom_flame", "slim": false, "hide_extra": true }
                  }
                }
                """).getAsJsonObject();
        try {
            var r = StorySkinPack.parseSection(json, "residents", true);
            var f = StorySkinPack.parseSection(json, "fighters", false);
            var enc = StorySkinPack.parseSection(json, "encounters", false);
            assertEquals(2, r.size());
            assertEquals("makarov", r.get("guild_master").texture());
            assertEquals(0.58f, r.get("guild_master").scale(), 0.001f);
            assertEquals(0.45f, r.get("too_tiny").scale(), 0.001f);
            assertFalse(r.containsKey("bad_key"));
            StorySkinPack.setForTests(r, f, enc);
            assertTrue(StorySkinPack.hideResidentLayer("guild_master"));
            assertTrue(StorySkinPack.hideResidentExtra("guild_master"));
            assertFalse(StorySkinPack.hideResidentLayer("unmapped_npc"));
            assertEquals("totomaru", StorySkinPack.fighter("Fire Element Mage", "fire_element_mage").texture());
            assertTrue(StorySkinPack.fighter("Fire Element Mage", "fire_element_mage").slim());
            assertEquals("custom_flame", StorySkinPack.fighter("Memory of the Flame", "fire_element_mage").texture());
            assertTrue(StorySkinPack.hideFighterExtra("Memory of the Flame", "fire_element_mage"));
        } finally {
            StorySkinPack.clear();
        }
    }
}
