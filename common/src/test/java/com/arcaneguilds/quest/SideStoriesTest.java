package com.arcaneguilds.quest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Verifies the four original-named side stories finish where the player stands and follow catalog rules. */
class SideStoriesTest {
    private static final List<String> CHAPTERS = List.of(
            "side_false_dragon",
            "side_starlight_clock",
            "side_eclipsed_gates",
            "side_sixfold_fracture");

    private static final Pattern SERIES_NAMES = Pattern.compile(
            "\\b(Daphne|Dragonoid|Zentopia|Michelle|Imitatia|Hisui|Jade|Brain|Zero|Oraci[oó]n|Cobra|Racer|Hoteye|Midnight|Angel"
                    + "|Natsu|Erza|Lucy|Gray|Gajeel|Juvia|Mirajane|Elfman|Laxus|Jellal|Wendy|Happy|Carla|Loke|Aquarius|Gemini)\\b");

    @Test
    void allFourSideStoriesFinishInPlaceAndUseOriginalNames() {
        var catalog = QuestCatalog.bundled();
        assertEquals(List.of(), catalog.errors());

        Path res = Path.of("src/main/resources");
        if (!Files.exists(res.resolve("assets/arcaneguilds"))) res = Path.of("common").resolve(res);

        for (String cid : CHAPTERS) {
            var ch = catalog.chapter(cid);
            assertNotNull(ch, "missing chapter " + cid);
            assertEquals(QuestCatalog.Kind.SIDE, ch.kind(), cid + " must be a side chapter");
            var quests = catalog.quests(ch);
            int expected = cid.equals("side_sixfold_fracture") ? 4 : 5;
            assertEquals(expected, quests.size(), cid + " should match beta plan quest count");

            boolean hasBoss = false;
            for (var q : quests) {
                assertTrue(q.turnIn().isBlank(), q.id() + " must finish where the player stands (blank turn_in)");
                assertTrue(catalog.npcs().containsKey(q.giver()), q.id() + " giver must exist");
                assertEquals("", Quests.targetPlace(q, -1), q.id() + " has no turn-in waypoint");
                assertFalse(SERIES_NAMES.matcher(q.title() + " " + q.summary() + " " + q.startText() + " " + q.doneText()).find(),
                        q.id() + " contains a series name");

                var activeLog = new CompoundTag();
                var active = new CompoundTag();
                active.putIntArray(q.id(), q.tasks().stream().mapToInt(QuestCatalog.Task::need).toArray());
                activeLog.put("active", active);
                assertFalse(Quests.marks(catalog, activeLog).contains(""), "blank turn_in must never write empty mark key");

                for (var t : q.tasks()) {
                    assertFalse(SERIES_NAMES.matcher(t.name() + " " + t.text()).find(), q.id() + " task contains a series name");
                    if (t.type() == QuestCatalog.TaskType.DEFEAT) {
                        assertFalse(t.look().isBlank(), q.id() + " defeat task needs a custom look");
                        assertFalse(t.style().isBlank(), q.id() + " defeat task needs a BossSpells style");
                        assertFalse(BossSpells.spellsFor(t.style()).isEmpty(), q.id() + " style has spells");
                        if ("arcaneguilds:story_mage".equals(t.target())) {
                            assertTrue(Files.exists(res.resolve("assets/arcaneguilds/textures/entity/quest/" + t.look() + ".png")),
                                    q.id() + " missing quest skin " + t.look());
                        }
                        if (t.role() == QuestCatalog.Role.BOSS) hasBoss = true;
                    }
                }
            }
            assertTrue(hasBoss, cid + " finale must have a boss");
        }
    }
}
