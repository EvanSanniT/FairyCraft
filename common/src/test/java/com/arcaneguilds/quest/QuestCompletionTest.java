package com.arcaneguilds.quest;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;

import static org.junit.jupiter.api.Assertions.*;

class QuestCompletionTest {
    @Test void chapterAndQuestRequirementsCanBeSatisfiedTogether() {
        var catalog = QuestCatalog.bundled();
        assertEquals(java.util.List.of(), catalog.errors());
        var pending = new LinkedHashMap<>(catalog.quests());
        var log = new CompoundTag();
        var done = new CompoundTag();
        log.put("done", done);
        while (!pending.isEmpty()) {
            int before = pending.size();
            var iterator = pending.values().iterator();
            while (iterator.hasNext()) {
                var q = iterator.next();
                if (!Quests.available(log, catalog, q)) continue;
                var progress = new int[q.tasks().size()];
                for (int i = 0; i < progress.length; i++) {
                    assertEquals(i, Quests.current(q, progress), q.id());
                    progress[i] = q.tasks().get(i).need();
                }
                assertEquals(-1, Quests.current(q, progress), q.id());
                done.putLong(q.id(), 1);
                iterator.remove();
            }
            assertTrue(pending.size() < before, () -> "Unreachable quests " + pending.keySet());
        }
    }

    @Test void allResidentsHaveSkinsAndLocalCraftObjectivesHaveRecipes() {
        var catalog = QuestCatalog.bundled();
        Path root = Path.of("src/main/resources");
        if (!Files.exists(root.resolve("assets/arcaneguilds"))) root = Path.of("common").resolve(root);
        for (var n : catalog.npcs().values())
            assertTrue(Files.exists(root.resolve("assets/arcaneguilds/textures/entity/quest/" + n.look() + ".png")), n.id());
        for (var q : catalog.quests().values()) for (var t : q.tasks()) {
            if (t.type() == QuestCatalog.TaskType.FIND && t.target().startsWith("land:"))
                assertTrue(Files.exists(root.resolve("data/arcaneguilds/worldgen/biome/" + t.target().substring(5) + ".json")), q.id());
            if (t.type() == QuestCatalog.TaskType.CRAFT && t.target().startsWith("arcaneguilds:"))
                assertTrue(Files.exists(root.resolve("data/arcaneguilds/recipe/" + t.target().split(":")[1] + ".json")), q.id());
        }
    }
}
