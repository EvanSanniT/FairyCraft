package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArmourUpgrades.Family;
import com.arcaneguilds.quest.Pandemonium;
import com.arcaneguilds.quest.PandemoniumRules;
import com.arcaneguilds.quest.StoryBattleRules;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.BiConsumer;

/** The Pandemonium dungeon, played on a server. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class PandemoniumTests {
    private static ServerPlayer mage(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        level(p, 60);
        return p;
    }

    private static void level(ServerPlayer p, int level) {
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(level, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
    }

    private static List<Mob> foes(ServerLevel story, int slot) {
        return story.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0)).inflate(110), Mob::isAlive);
    }

    private static int materials(ServerPlayer p) {
        int n = 0;
        for (var f : Family.values()) n += p.getInventory().countItem(f.basic());
        return n;
    }

    /** Goes in, picks {@code n}, and beats each of them as it comes. */
    private static void beat(GameTestHelper h, ServerPlayer p, int n, BiConsumer<ServerLevel, Integer> then) {
        int slot = Pandemonium.enter(p);
        h.assertTrue(slot >= 0, "The castle lets a Level 60 mage in");
        var story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertTrue(StoryBattles.contains(p), "Still outside"))
                .thenWaitUntil(() -> h.assertTrue(Pandemonium.pick(p, n), "Not ready for a pick"))
                .thenExecute(() -> h.assertFalse(Pandemonium.pick(p, 1), "One round at a time"))
                .thenExecuteAfter(60, () -> h.assertTrue(!foes(story, slot).isEmpty(), "They come through the gates"))
                .thenWaitUntil(() -> {
                    var here = foes(story, slot);
                    h.assertTrue(here.size() <= PandemoniumRules.crowd(1) + 1, "Never too many at once: " + here.size());
                    p.setHealth(p.getMaxHealth());
                    for (var foe : here) {
                        foe.setHealth(.01f);
                        foe.invulnerableTime = 0;
                        foe.hurt(story.damageSources().playerAttack(p), 100000);
                    }
                    h.assertTrue(Pandemonium.between(p), "The round goes on");
                }).thenExecute(() -> then.accept(story, slot)).thenSucceed();
    }

    @GameTest(template = "empty", batch = "pandemonium", timeoutTicks = 12000)
    public static void theCastleIsShutForBeginners(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        level(p, PandemoniumRules.LEVEL - 1);
        h.assertTrue(Pandemonium.enter(p) < 0 && !Pandemonium.open(p), "Not before Level " + PandemoniumRules.LEVEL);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "pandemonium", timeoutTicks = 12000)
    public static void aRoundFillsThePotAndWalkingOutPays(GameTestHelper h) {
        var p = mage(h);
        beat(h, p, 40, (story, slot) -> {
            int safe = Pandemonium.pot(p)[0], bonus = Pandemonium.pot(p)[1];
            h.assertTrue(safe >= 40 && bonus >= Math.floor((safe - PandemoniumRules.GOLDEN) * (PandemoniumRules.times(40) - 1)), "Forty monsters and their bonus: " + safe + " + " + bonus);
            h.assertTrue(materials(p) == 0, "Nothing is paid yet");
            h.assertTrue(Pandemonium.walkOut(p), "Out with the pot");
            h.assertTrue(materials(p) == PandemoniumRules.materials(safe + bonus), "The pot's materials: " + materials(p));
            h.assertFalse(Pandemonium.walkOut(p) || Pandemonium.pick(p, 1), "Only once");
            StoryBattles.end(h.getLevel().getServer(), slot);
            h.assertFalse(StoryBattles.contains(p), "Home again");
        });
    }

    @GameTest(template = "empty", batch = "pandemonium", timeoutTicks = 12000)
    public static void fallingLosesTheBonusAlone(GameTestHelper h) {
        var p = mage(h);
        beat(h, p, 60, (story, slot) -> {
            int safe = Pandemonium.pot(p)[0];
            h.assertTrue(Pandemonium.pick(p, 1), "One more");
            p.setHealth(0);
            p.die(story.damageSources().generic());
            h.assertTrue(p.isAlive() && !StoryBattles.contains(p), "They wake up outside");
            h.assertTrue(materials(p) == PandemoniumRules.materials(safe), "Paid without the bonus: " + materials(p) + " for " + safe);
            StoryBattles.end(h.getLevel().getServer(), slot);
            h.assertTrue(foes(story, slot).isEmpty(), "Nothing stays behind");
        });
    }

    @GameTest(template = "empty", batch = "pandemonium", timeoutTicks = 12000)
    public static void allHundredAtOnceEarnTheirStyles(GameTestHelper h) {
        var p = mage(h);
        int slot = Pandemonium.enter(p);
        var story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertTrue(StoryBattles.contains(p) && Pandemonium.pick(p, 100), "Not ready"))
                .thenWaitUntil(() -> {
                    p.setHealth(p.getMaxHealth());
                    for (var foe : foes(story, slot)) {
                        foe.setHealth(.01f);
                        foe.invulnerableTime = 0;
                        foe.hurt(story.damageSources().playerAttack(p), 100000);
                    }
                    h.assertTrue(com.arcaneguilds.magic.cosmetic.Wardrobe.equip(p, "style_trail_blades"), "Not all beaten yet");
                }).thenExecute(() -> {
                    h.assertTrue(com.arcaneguilds.magic.cosmetic.Wardrobe.equip(p, "style_circle_castle"), "And the castle's circle");
                    h.assertTrue(materials(p) >= PandemoniumRules.materials(273 * 3), "Paid by itself: " + materials(p));
                    StoryBattles.end(h.getLevel().getServer(), slot);
                }).thenSucceed();
    }
}
