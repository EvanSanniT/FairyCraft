package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import com.arcaneguilds.world.edolas.arms.ArmsRegistry;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.raid.DormaAnim;
import com.arcaneguilds.world.edolas.raid.Raid;
import com.arcaneguilds.world.edolas.raid.RaidData;
import com.arcaneguilds.world.edolas.raid.RaidRegistry;
import com.arcaneguilds.world.edolas.raid.RaidRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;

/** E4.2: the Dorma Anim raid: slayer-only damage, the shield and turrets, the Black Sky, starting, and the weekly claim. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class RaidTests {
    static DormaAnim boss(GameTestHelper h) {
        var d = RaidRegistry.DORMA_ANIM.get().create(h.getLevel());
        var at = h.absolutePos(new BlockPos(2, 1, 2));
        d.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        d.start(at, RaidRules.MIN_PLAYERS);
        d.setNoAi(true);
        h.getLevel().addFreshEntity(d);
        return d;
    }

    static ServerPlayer slayer(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        com.arcaneguilds.magic.LostMagic.switchSchool(PlayerStore.INSTANCE.magic(p), School.FIRE_DRAGON_SLAYER);
        return p;
    }

    @GameTest(template = "empty", batch = "raid-damage")
    public static void onlySlayerDamageAndOnlyWithoutTheShield(GameTestHelper h) {
        var level = h.getLevel();
        var d = boss(h);
        var mage = MagicTrainingTests.survivalPlayer(h);
        var slayer = slayer(h);
        var turret = RaidRegistry.TURRET.get().create(level);
        try {
            float full = d.getHealth();
            h.assertFalse(d.hurt(level.damageSources().playerAttack(mage), 50), "a non-slayer's blow glances off");
            h.assertFalse(d.hurt(level.damageSources().generic(), 50), "and so does anything else");
            h.assertTrue(d.getHealth() == full, "no harm done");
            d.raiseShield();
            h.assertFalse(d.hurt(level.damageSources().playerAttack(slayer), 50), "the shield stops even a slayer");
            turret.moveTo(d.getX() + 10, d.getY(), d.getZ(), 0, 0);
            level.addFreshEntity(turret);
            for (int i = 0; i < RaidRules.shieldHits(RaidRules.MIN_PLAYERS); i++) turret.fireAt(level, d);
            h.assertFalse(d.shielded(), "turret fire breaks the shield");
            h.assertTrue(d.hurt(level.damageSources().playerAttack(slayer), 50) && d.getHealth() < full, "then a slayer's blow lands");
        } finally {
            d.discard();
            turret.discard();
            level.getServer().getPlayerList().remove(mage);
            level.getServer().getPlayerList().remove(slayer);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "raid-black-sky")
    public static void theBlackSkyDrainsAndNodesRecharge(GameTestHelper h) {
        var level = h.getLevel();
        var d = boss(h);
        var p = MagicTrainingTests.survivalPlayer(h);
        var node = RaidRegistry.NODE.get().create(level);
        try {
            p.teleportTo(level, d.getX() + 4, d.getY(), d.getZ(), 0, 0);
            var blade = new ItemStack(ArmsRegistry.item(Kind.SEALED_FLAME_BLADE).get());
            Charges.set(blade, 10, 24);
            p.setItemInHand(InteractionHand.MAIN_HAND, blade);
            d.setHealth(d.getMaxHealth() * 0.4f);
            h.assertTrue(d.phase() == RaidRules.Phase.BLACK_SKY, "below half health is the Black Sky");
            d.drain(level);
            h.assertTrue(Charges.get(p.getMainHandItem()) == 10 - RaidRules.DRAIN, "the drain takes charges from what they carry");
            node.moveTo(p.getX(), p.getY() + 1, p.getZ(), 0, 0);
            level.addFreshEntity(node);
            for (int i = 0; i < RaidRules.NODE_HITS; i++) node.hurt(level.damageSources().playerAttack(p), 1);
            h.assertTrue(node.isRemoved(), "a few hits break a node");
            h.assertTrue(Charges.get(p.getMainHandItem()) == 10 - RaidRules.DRAIN + RaidRules.NODE_CHARGES, "and it recharges the held item");
            var shards = level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4),
                    e -> e.getItem().is(EdolasRegistry.LACRIMA_SHARD.get()));
            h.assertTrue(!shards.isEmpty(), "and drops shards for the skiffs");
            shards.forEach(ItemEntity::discard);
        } finally {
            d.discard();
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "raid-start")
    public static void itNeedsTenRaidersUnlessForced(GameTestHelper h) {
        var level = h.getLevel();
        MagicTrainingTests.clearStrays(h);   // earlier tests' players would count as raiders
        var at = h.absolutePos(new BlockPos(2, 1, 2));
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            p.teleportTo(level, at.getX(), at.getY(), at.getZ(), 0, 0);
            var why = new ArrayList<String>();
            h.assertTrue(Raid.start(level, at, false, why) == null && !why.isEmpty(), "one raider isn't enough: " + why);
            var d = Raid.start(level, at, true, why);
            h.assertTrue(d != null && Raid.boss(level) == d, "staff can force it");
            var props = level.getEntities((net.minecraft.world.entity.Entity) null, d.getBoundingBox().inflate(40),
                    e -> e.getTags().contains("arcaneguilds.raid_prop"));
            h.assertTrue(props.size() == RaidRules.TURRETS + 4, "turrets and skiffs are set out (" + props.size() + ")");
            Raid.stop(level);
            h.assertTrue(d.isRemoved() && props.stream().allMatch(e -> e.isRemoved()), "stopping clears it all away");
        } finally {
            Raid.stop(level);
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "raid-reward")
    public static void rewardsOnceAWeek(GameTestHelper h) {
        var level = h.getLevel();
        var data = RaidData.get(level.getServer());
        var p = MagicTrainingTests.survivalPlayer(h);
        try {
            long week = RaidRules.week(System.currentTimeMillis());
            var cache = ModRegistry.ARMOUR_CACHES.get(Rarity.EPIC).get();
            h.assertTrue(Raid.claim(p, data, week), "the first kill of the week pays");
            for (var piece : RaidRegistry.set())
                h.assertTrue(p.getInventory().countItem(piece.get()) == 1, "with the Kingslayer armour");
            h.assertTrue(p.getInventory().countItem(cache) == 1, "and one Epic armour cache");
            h.assertTrue(Raid.hasTitle(p), "and the Kingslayer title");
            var team = level.getScoreboard().getPlayersTeam(p.getScoreboardName());
            h.assertTrue(team != null && team.getPlayerPrefix().getString().startsWith(RaidRules.TITLE), "shown before their name");
            h.assertFalse(Raid.claim(p, data, week), "a second kill that week pays nothing");
            h.assertTrue(p.getInventory().countItem(RaidRegistry.HELM.get()) == 1, "no second set");
            h.assertTrue(p.getInventory().countItem(cache) == 1, "no second cache");
            h.assertTrue(Raid.claim(p, data, week + 1), "the next week pays again");
            h.assertTrue(p.getInventory().countItem(cache) == 2, "the next week also awards a cache");
        } finally {
            data.claimed.remove(p.getUUID());
            data.setDirty();
            level.getScoreboard().removePlayerFromTeam(p.getScoreboardName());
            level.getServer().getPlayerList().remove(p);
        }
        h.succeed();
    }
}
