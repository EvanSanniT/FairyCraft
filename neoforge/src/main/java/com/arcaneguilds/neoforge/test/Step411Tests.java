package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step 4.11: quest directions (marks over givers, the HUD arrow's target). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class Step411Tests {
    @GameTest(template = "empty", batch = "quests")
    public static void questGiversAreMarkedForThePlayer(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var t = new CompoundTag();
        Quests.writeHud(p, t);
        h.assertTrue(t.getCompound("quest_marks").getInt("worried_boy") == 1, "A giver with a new quest shows \"!\"");
        Quests.talk(p, "worried_boy");
        t = new CompoundTag();
        Quests.writeHud(p, t);
        h.assertTrue(t.getCompound("quest_marks").getInt("guild_master") == 2, "The next step's person shows \"?\"");
        h.assertTrue(t.getCompound("quest_marks").getInt("worried_boy") == 0, "The boy has nothing more to offer yet");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "quests")
    public static void theTrackedQuestPointsAtTheNextPerson(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var at = h.absolutePos(new BlockPos(1, 2, 1)).offset(40, 0, 25);
        QuestPlaces.of(h.getLevel().getServer()).noteNpc("guild_master", h.getLevel(), at);
        Quests.talk(p, "worried_boy");
        Quests.track(p, "hakobe/a_worried_son");
        var t = new CompoundTag();
        Quests.writeHud(p, t);
        var q = t.getCompound("quest");
        h.assertTrue(q.contains("tx"), "The HUD gets a place to point at");
        h.assertTrue(q.getInt("tx") == at.getX() && q.getInt("tz") == at.getZ(), "It's where the Guild Master stands");
        h.succeed();
    }
}
