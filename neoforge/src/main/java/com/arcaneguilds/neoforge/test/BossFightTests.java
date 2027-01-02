package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArmourUpgrades;
import com.arcaneguilds.magic.ArmourUpgrades.Family;
import com.arcaneguilds.magic.ArmourUpgrades.Power;
import com.arcaneguilds.magic.gear.FairyArmourItem;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.quest.BossFights;
import com.arcaneguilds.quest.BossParts;
import com.arcaneguilds.quest.BossRematches;
import com.arcaneguilds.quest.BossTwists;
import com.arcaneguilds.quest.QuestCatalog;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.StoryBattleRules;
import com.arcaneguilds.quest.StoryBattles;
import com.arcaneguilds.quest.StoryBeast;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.BiConsumer;

/** Boss parts, rematch twists, the Jupiter cannon and armour upgrades (Dec 27). */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class BossFightTests {
    private static void done(ServerPlayer p, String quest) {
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.setProgress(60, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, magic);
        var q = QuestCatalog.active().quest(quest);
        for (var req : q.requires()) {
            var rq = QuestCatalog.active().quest(req);
            Quests.start(p, rq);
            Quests.forceComplete(p, rq);
        }
        Quests.start(p, q);
        Quests.forceComplete(p, q);
    }

    private static List<Mob> foes(ServerLevel story, int slot) {
        return story.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(StoryBattleRules.originX(slot), StoryBattleRules.BASE_Y, 0)).inflate(110), Mob::isAlive);
    }

    private static void rematch(GameTestHelper h, ServerPlayer p, String quest, List<BossTwists> twists, BiConsumer<ServerLevel, Integer> then) {
        done(p, quest);
        BossFights.set(p, quest, twists);
        int slot = BossRematches.start(p, quest, 1);
        h.assertTrue(slot >= 0, "The rematch starts");
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertFalse(StoryBattles.preparing(), "The arena is still going up"))
                .thenExecuteAfter(75, () -> then.accept(h.getLevel().getServer().getLevel(StoryBattles.LEVEL), slot));
    }

    private static int count(ServerPlayer p, Family f, boolean core) {
        return p.getInventory().countItem(core ? f.core() : f.basic());
    }

    /** Stands where the part is in plain sight and looks at it. */
    private static void face(ServerPlayer p, Mob boss, String quest, int part) {
        var at = BossParts.of(quest).parts().get(part).at(boss.position(), boss.getBbWidth(), boss.getBbHeight(), boss.yBodyRot);
        var out = at.subtract(boss.position()).multiply(1, 0, 1).normalize().scale(3);
        p.teleportTo(p.serverLevel(), at.x + out.x, boss.getY(), at.z + out.z, 0, 0);
        p.lookAt(EntityAnchorArgument.Anchor.EYES, at);
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void aPartBreaksWhereYouAimAndDropsItsMaterial(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        String quest = "hakobe/the_ape_king";
        rematch(h, p, quest, List.of(BossTwists.FEATHERWEIGHT, BossTwists.GLASS), (story, slot) -> {
            var boss = foes(story, slot).get(0);
            boss.setNoAi(true);
            h.assertTrue(p.getAttributeValue(Attributes.GRAVITY) < .05, "Featherweight makes everybody light");
            double hits = boss.getAttributeValue(Attributes.ATTACK_DAMAGE);
            h.onEachTick(() -> {
                if (!StoryBattles.contains(p) || BossFights.broken(boss, 0) || !boss.isAlive()) return;
                boss.setHealth(Math.max(boss.getHealth(), boss.getMaxHealth() * .4f));
                face(p, boss, quest, 0);
                boss.invulnerableTime = 0;
                boss.hurt(story.damageSources().playerAttack(p), 400);
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(BossFights.broken(boss, 0), "The fist breaks"))
                    .thenExecute(() -> {
                        h.assertFalse(BossFights.broken(boss, 1), "Nobody aimed at the crown");
                        h.assertTrue(count(p, Family.HIDE, false) == 1, "Its material is in the bag");
                        h.assertTrue(boss.getAttributeValue(Attributes.ATTACK_DAMAGE) < hits, "The boss hits less hard");
                        boss.setHealth(.01f);
                        boss.invulnerableTime = 0;
                        boss.hurt(story.damageSources().playerAttack(p), 10000);
                        h.assertTrue(!boss.isAlive(), "The boss falls");
                        h.assertTrue(count(p, Family.HIDE, false) == 1 + 1 + 3, "The win pays for its level and its twists: " + count(p, Family.HIDE, false));
                        StoryBattles.end(h.getLevel().getServer(), slot);
                        h.assertTrue(p.getAttributeValue(Attributes.GRAVITY) > .07, "and the lightness goes with the fight");
                    }).thenSucceed();
        });
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void breakingItsCoresStopsTheJupiterCannon(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        rematch(h, p, "phantom_lord/phantom_lord_master", List.of(BossTwists.FROZEN_FLOOR, BossTwists.THIRST), (story, slot) -> {
            var all = foes(story, slot);
            h.assertTrue(all.size() == 1 && all.get(0).getName().getString().equals("Phantom Lord Master"), "The rematch is against the master: " + all);
            var boss = all.get(0);
            boss.setNoAi(true);
            boss.setHealth(boss.getMaxHealth() * .5f);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(BossFights.charging(boss), "The cannon charges")).thenExecuteAfter(2, () -> {
                var by = story.damageSources().playerAttack(p);
                var cores = foes(story, slot).stream().filter(m -> m instanceof StoryBeast).toList();
                h.assertTrue(cores.size() == 3, "It has three cores: " + cores.size());
                for (var core : cores) for (int i = 0; i < 4; i++) {
                    h.assertTrue(core.isAlive(), "A core stands four hits, however hard");
                    core.invulnerableTime = 0;
                    core.hurt(by, 100000);
                }
            }).thenExecuteAfter(3, () -> {
                h.assertFalse(BossFights.charging(boss), "The cannon stops");
                h.assertTrue(boss.isAlive() && boss.getHealth() / boss.getMaxHealth() < .42f, "and hurts its master");
                h.assertTrue(count(p, Family.STEEL, true) == 1 && count(p, Family.STEEL, false) == 2, "and pays");
                StoryBattles.end(h.getLevel().getServer(), slot);
                h.assertTrue(foes(story, slot).isEmpty(), "Nothing stays behind");
            }).thenSucceed();
        });
    }

    @GameTest(template = "empty", batch = "story-battles", timeoutTicks = 12000)
    public static void theCannonHurtsButNeverKills(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        rematch(h, p, "phantom_lord/phantom_lord_master", List.of(BossTwists.FROZEN_FLOOR, BossTwists.THIRST), (story, slot) -> {
            var boss = foes(story, slot).get(0);
            boss.setNoAi(true);
            boss.setHealth(boss.getMaxHealth() * .5f);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(BossFights.charging(boss), "The cannon charges"))
                    .thenExecute(() -> p.setHealth(p.getMaxHealth() * .3f))
                    .thenWaitUntil(() -> h.assertFalse(BossFights.charging(boss), "It isn't full yet"))
                    .thenExecute(() -> {
                        h.assertTrue(p.isAlive() && StoryBattles.contains(p) && p.getHealth() <= 1.5f, "The beam leaves the last bit of health: " + p.getHealth());
                        StoryBattles.end(h.getLevel().getServer(), slot);
                    }).thenSucceed();
        });
    }

    @GameTest(template = "empty")
    public static void armourGoesToTenAndCarriesAPower(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        var gear = GearSlots.ready(p);
        gear.setItem(Slot.CHEST.ordinal(), FairyArmourItem.stack(Slot.CHEST, "arcaneguilds:guild_uniform"));
        h.assertFalse(ArmourUpgrades.upgrade(p, "chest"), "Nothing is free");
        for (var item : List.of(Family.THREAD.basic(), Family.THREAD.core(), EdolasRegistry.LACRIMA_SHARD.get()))
            for (int i = 0; i < 3; i++) p.getInventory().add(new ItemStack(item, 64));
        com.arcaneguilds.land.Jewels.pay(p, 200_000, "test");
        h.assertFalse(ArmourUpgrades.pick(p, "chest|fury"), "A power needs +5");
        for (int i = 1; i <= 10; i++) {
            h.assertTrue(ArmourUpgrades.upgrade(p, "chest"), "Level " + i);
            var piece = GearSlots.armour(p, Slot.CHEST);
            h.assertTrue(ArmourUpgrades.level(piece) == i && FairyArmourItem.setOf(piece).endsWith("guild_uniform"), "It is +" + i);
            if (i == 5) h.assertTrue(ArmourUpgrades.pick(p, "chest|guard") && ArmourUpgrades.pick(p, "chest|fury"), "The power can be changed");
        }
        h.assertFalse(ArmourUpgrades.upgrade(p, "chest"), "+10 is the most");
        h.assertTrue(count(p, Family.THREAD, false) == 3 * 64 - 65 && count(p, Family.THREAD, true) == 3 * 64 - 9, "It cost what it says");
        h.assertTrue(ArmourUpgrades.power(GearSlots.armour(p, Slot.CHEST)) == Power.FURY, "and keeps its power");
        h.assertTrue(GearSlots.armour(p, Slot.CHEST).getHoverName().getString().endsWith("+10"), "Its name says so");
        h.succeed();
    }
}
