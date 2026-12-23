package com.arcaneguilds.quest;

import com.arcaneguilds.magic.MagicKits;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Section 3: verifies every story defeat step has a custom look/model, skin PNG, and real BossSpells move ids. */
class StoryShowLookTest {
    @Test
    void everyStoryDefeatHasCustomLookOrModelAndNoBossIsVanilla() {
        var catalog = QuestCatalog.bundled();
        var missing = new ArrayList<String>();
        int count = 0;
        for (var c : catalog.story()) {
            for (var q : catalog.quests(c)) {
                for (var t : q.tasks()) {
                    if (t.type() != QuestCatalog.TaskType.DEFEAT) continue;
                    count++;
                    boolean okEntity = "arcaneguilds:story_mage".equals(t.target())
                            || "arcaneguilds:story_beast".equals(t.target());
                    if (!okEntity || t.look().isBlank()) {
                        missing.add(q.id() + " / " + t.name() + " (target=" + t.target() + ", look=" + t.look() + ")");
                    }
                    if ("arcaneguilds:story_mage".equals(t.target())) {
                        Path tex = Path.of("src/main/resources/assets/arcaneguilds/textures/entity/quest/" + t.look() + ".png");
                        if (!Files.exists(tex)) tex = Path.of("common/" + tex);
                        if (!Files.exists(tex)) missing.add("missing skin png: " + t.look());
                    }
                }
            }
        }
        assertTrue(count >= 80, "Expected all story defeat steps, found " + count);
        assertTrue(missing.isEmpty(), "Story defeat steps missing custom look/model: " + missing);
    }

    @Test
    void everyBossSpellExistsInMagicKits() {
        var kits = MagicKits.bundled();
        var missing = new ArrayList<String>();
        for (var style : List.of("vulcan", "wolves", "burrow", "ribbons", "wind_mail", "rat", "ice", "time",
                "shades", "iron_dragon", "holy", "runes", "brawler", "hair", "white_dragon", "shadow_dragon",
                "sniper", "crash", "black_flame", "water", "fire", "earth", "wind", "lightning", "sword",
                "cards", "ice_demon", "dark_demon", "dragon", "spirit", "poison", "speed")) {
            var spells = BossSpells.spellsFor(style);
            assertTrue(spells.size() >= 2 && spells.size() <= 4, "Style " + style + " must have 2-4 spells");
            for (String id : spells) {
                if (!kits.moves().containsKey(id)) missing.add(style + " -> " + id);
            }
        }
        assertTrue(missing.isEmpty(), "BossSpells references missing move ids: " + missing);
    }
}
