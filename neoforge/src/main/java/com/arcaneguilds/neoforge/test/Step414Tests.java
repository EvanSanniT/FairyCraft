package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.14: story arcs 12-14 start by talking to their quest givers once the prior arc is done. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step414Tests {
    private static void completeBefore(GameTestHelper h, net.minecraft.server.level.ServerPlayer p, int order) {
        var catalog = QuestCatalog.active();
        for (var c : catalog.story()) {
            if (c.order() < order) Step44Tests.finishChapter(h, p, c.id());
        }
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc12StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(54, 0, 3);
        PlayerStore.INSTANCE.setMagic(p, magic);
        completeBefore(h, p, 12);
        Quests.talk(p, "seven_years_caretaker");
        h.assertTrue(Quests.active(p, "x791/seven_years_gone"),
                "Talking to the Seven-Years Caretaker starts x791/seven_years_gone");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc13StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(94, 0, 3);
        PlayerStore.INSTANCE.setMagic(p, magic);
        completeBefore(h, p, 13);
        Quests.talk(p, "games_herald");
        h.assertTrue(Quests.active(p, "grand_magic_games/the_flower_capital"),
                "Talking to the Games Herald starts grand_magic_games/the_flower_capital");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void arc14StartsByTalking(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(73, 0, 4);
        PlayerStore.INSTANCE.setMagic(p, magic);
        completeBefore(h, p, 14);
        Quests.talk(p, "forest_saint");
        h.assertTrue(Quests.active(p, "sun_village/the_saints_request"),
                "Talking to the Forest Saint starts sun_village/the_saints_request");
        h.succeed();
    }
}
