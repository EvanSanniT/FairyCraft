package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SideStoriesTests {
    @GameTest(template = "empty", batch = "side_stories")
    public static void sideStoriesCompleteWhereThePlayerStands(GameTestHelper h) {
        var level = h.getLevel();
        var p = MagicTrainingTests.survivalPlayer(h);
        var catalog = QuestCatalog.active();
        String[] firstQuests = {
                "side_false_dragon/rumors_at_the_inn",
                "side_starlight_clock/the_missing_hand",
                "side_eclipsed_gates/unsettled_stars",
                "side_sixfold_fracture/echoes_of_the_six"
        };
        String[] secondQuests = {
                "side_false_dragon/stolen_fire_shards",
                "side_starlight_clock/fragments_of_the_dial",
                "side_eclipsed_gates/shattered_sigils",
                "side_sixfold_fracture/broken_restraints"
        };
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));

        for (int i = 0; i < firstQuests.length; i++) {
            var q = catalog.quest(firstQuests[i]);
            h.assertTrue(q != null, "quest exists: " + firstQuests[i]);
            h.assertTrue(q.turnIn().isBlank(), "blank turn_in: " + firstQuests[i]);
            h.assertTrue(Quests.start(p, q), "starts quest: " + firstQuests[i]);
            h.assertTrue(Quests.active(p, q.id()), "quest active: " + firstQuests[i]);

            var task = q.tasks().get(0);
            for (int k = 0; k < task.need(); k++) {
                var foe = Quests.spawnFoe(level, task, q, p.getUUID(), at.offset(k - 1, 0, 0));
                h.assertTrue(foe != null, "spawned quest foe for " + firstQuests[i]);
                foe.hurt(p.damageSources().playerAttack(p), 100_000f);
                if (foe.isAlive()) foe.die(p.damageSources().playerAttack(p));
            }
            h.assertFalse(Quests.active(p, q.id()), "quest auto-completed in place: " + firstQuests[i]);
            h.assertTrue(Quests.done(p, q.id()), "quest recorded as done: " + firstQuests[i]);

            var next = catalog.quest(secondQuests[i]);
            h.assertTrue(next != null, "next quest exists: " + secondQuests[i]);
            h.assertTrue(Quests.start(p, next), "next quest can start after auto-complete: " + secondQuests[i]);
        }
        h.succeed();
    }
}
