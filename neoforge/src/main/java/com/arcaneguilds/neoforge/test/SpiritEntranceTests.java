package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.world.spirit.SpiritEntrance;
import com.arcaneguilds.world.spirit.SpiritWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Gate of Keys: it stands, holds strangers back, and lets key magic and the quest line through. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class SpiritEntranceTests {
    private static ServerPlayer at(GameTestHelper h, School school, BlockPos ring) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(school, 0);
        p.teleportTo(h.getLevel(), ring.getX() + .5, ring.getY(), ring.getZ() + .9, 180, 0);
        return p;
    }

    @GameTest(template = "empty", batch = "spirit_entrance", timeoutTicks = 200)
    public static void theGateOfKeysKnowsWhoMayPass(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos ring = h.absolutePos(new BlockPos(1, 1, 1)).above(120);                // in the clear, over every other test
        h.assertTrue(SpiritEntrance.set(level, ring), "the gate is raised");
        h.assertTrue(level.getBlockState(ring.above(4)).is(ModRegistry.STAR_VEIL.get()), "its veil hangs in the ring");
        h.assertFalse(level.getBlockState(ring.below()).isAir(), "over a floor");
        h.assertTrue(SpiritEntrance.protects(level, ring.below(), at(h, School.SWORD_MAGIC, ring)), "nobody takes it apart");

        var stranger = at(h, School.SWORD_MAGIC, ring);
        h.assertFalse(SpiritEntrance.pass(stranger, ring, false), "a sword mage is held back");
        h.assertFalse(SpiritWorld.contains(stranger), "and stays here");
        h.assertFalse(SpiritEntrance.inOpening(ring, stranger.position()), "set down before the veil");

        var story = at(h, School.SWORD_MAGIC, ring);
        Quests.start(story, QuestCatalog.active().quest(SpiritEntrance.LINES.getFirst()));
        h.assertTrue(SpiritEntrance.pass(story, ring, false) && SpiritWorld.contains(story), "the quest line opens it");
        SpiritWorld.leave(story);
        h.assertTrue(story.level() == level && !SpiritEntrance.inOpening(ring, story.position()), "and they come home before the gate, not inside it");

        var keys = at(h, School.CELESTIAL_SPIRIT, ring);
        h.assertTrue(SpiritEntrance.pass(keys, ring, false) && SpiritWorld.contains(keys), "and so does Celestial Spirit magic");
        SpiritWorld.leave(keys);

        SpiritEntrance.clear(level.getServer());
        h.assertTrue(SpiritEntrance.at(level.getServer()) == null, "staff can turn it off");
        h.succeed();
    }
}
