package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.14: story arc 12 (X791) starts by talking to the Seven-Years Caretaker after Tenrou. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step414Tests {
    @GameTest(template = "empty", batch = "quests")
    public static void arc12StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(54, 0, 3);
        PlayerStore.INSTANCE.setMagic(p, magic);
        var catalog = QuestCatalog.active();
        for (var c : catalog.story()) {
            if (c.order() < 12) Step44Tests.finishChapter(h, p, c.id());
        }
        Quests.talk(p, "seven_years_caretaker");
        h.assertTrue(Quests.active(p, "x791/seven_years_gone"),
                "rating=" + Quests.rating(p)
                        + " npc=" + (catalog.npcs().get("seven_years_caretaker") != null)
                        + " quest=" + (catalog.quest("x791/seven_years_gone") != null)
                        + " tenrouDone=" + Quests.done(p, "tenrou/seven_years_asleep")
                        + " active=" + PlayerStore.INSTANCE.extra(p).getCompound(Quests.SAVE).getCompound("active").getAllKeys());
        h.succeed();
    }
}
