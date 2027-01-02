package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.QuestProbe;
import com.arcaneguilds.quest.Quests;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The province stories, their two kinds of scene, what exploring pays, and what Lost Magic trials hunt. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class ContentPassTests {
    @GameTest(template = "empty", batch = "content_1", timeoutTicks = 2400)
    public static void theCaptiveComesHome(GameTestHelper h) {
        CouncilTests.play(h, "rescue", 11, p -> QuestProbe.side(p, "land_oshibana_woods/the_night_mail", "rescue"));
    }

    @GameTest(template = "empty", batch = "content_1", timeoutTicks = 2400)
    public static void theGroundIsHeld(GameTestHelper h) {
        CouncilTests.play(h, "hold", 12, p -> QuestProbe.side(p, "land_oshibana_woods/hold_the_crossing", "hold"));
    }

    @GameTest(template = "empty", batch = "content_1", timeoutTicks = 2400)
    public static void theBeastsAreTurnedBack(GameTestHelper h) {
        CouncilTests.play(h, "horde", 13, p -> QuestProbe.side(p, "land_clover_hills/the_drum_below", "horde"));
    }

    /** Every foe of every side, daily and weekly quest rises with its name, and every reward is a real item. */
    @GameTest(template = "empty", batch = "content_2", timeoutTicks = 400)
    public static void everyFoeAndRewardIsReal(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var at = h.absolutePos(new BlockPos(3, 2, 3));
        for (var q : QuestCatalog.active().quests().values()) {
            for (var i : q.reward().items()) h.assertTrue(BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(i.id())), q.id() + " gives " + i.id());
            if (q.chapter().equals("contracts")) continue;
            for (var t : q.tasks()) {
                if (t.type() != QuestCatalog.TaskType.DEFEAT) continue;
                var foe = Quests.spawnFoe(h.getLevel(), t, q, p.getUUID(), at);
                h.assertTrue(foe != null && (t.name().isBlank() || foe.getName().getString().equals(t.name())), "a foe for " + q.id() + ": " + t);
                foe.discard();
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "content_2")
    public static void aPlaceIsDiscoveredOnce(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        int before = PlayerStore.INSTANCE.magic(p).jewel();
        QuestProbe.discover(p, "worth_woodsea");
        int paid = PlayerStore.INSTANCE.magic(p).jewel();
        h.assertTrue(paid > before, "the first visit pays");
        QuestProbe.discover(p, "worth_woodsea");
        QuestProbe.discover(p, "quest_village");
        h.assertTrue(PlayerStore.INSTANCE.magic(p).jewel() == paid, "the second doesn't, nor does where everybody begins");
        for (String land : new String[]{"desierto", "east_forest", "moonlit_glade", "clover_hills"}) QuestProbe.discover(p, "land:" + land);
        h.assertTrue(p.getInventory().countItem(ModRegistry.TREASURE_MAP.get()) == 1, "five places earn a treasure map");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "content_2")
    public static void theTrialsHuntTheWorldsOwnBeasts(GameTestHelper h) {
        for (String[] t : new String[][]{{"trial_time", "golem"}, {"trial_crash", "ogre"}, {"trial_memory", "bandit"}, {"trial_embodiment", "harpy"}, {"prey_wings", "wyvern"}}) {
            var tag = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("arcaneguilds", t[0]));
            h.assertTrue(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("arcaneguilds", t[1])).is(tag), t[1] + " counts for " + t[0]);
        }
        h.succeed();
    }
}
