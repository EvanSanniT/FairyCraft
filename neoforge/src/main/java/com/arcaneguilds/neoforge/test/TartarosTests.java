package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosRules;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step T1.1: the Tartaros dimension, its entry rule, the Cube build and the void's mercy. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class TartarosTests {
    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static ServerPlayer veteran(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.SWORD_MAGIC, 0);
        Progression.setPrestige(p, TartarosRules.MIN_PRESTIGE);
        return p;
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 200)
    public static void veteranMageEntersAndLeaves(GameTestHelper h) {
        var p = veteran(h);
        var from = p.position();
        h.assertTrue(p.server.getLevel(Tartaros.LEVEL) != null, "the Tartaros level must load; levels: " + p.server.levelKeys());
        h.assertTrue(Tartaros.refusal(p) == null, "refusal: " + Tartaros.refusal(p));
        run(p, "tartaros enter");
        h.assertTrue(Tartaros.contains(p), "/tartaros enter must take a Prestige " + TartarosRules.MIN_PRESTIGE + " mage in");
        h.assertFalse(p.serverLevel().getBlockState(Tartaros.ARRIVAL.below()).isAir(), "the ledge must be under the arrival point");

        h.assertFalse(com.arcaneguilds.core.ArcaneGuilds.blocksDamage(p, p.damageSources().generic()),
                "damage is real in Tartaros (no peace rule like the Spirit World's)");

        h.runAfterDelay(5, () -> {
            run(p, "tartaros leave");
            h.assertFalse(Tartaros.contains(p), "/tartaros leave must take the player back");
            h.assertTrue(p.position().distanceTo(from) < 1, "back where the player came from");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 100)
    public static void weakMagesAreTurnedAway(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        h.assertTrue(TartarosRules.NO_MAGIC.equals(Tartaros.refusal(p)), "no magic, no entry: " + Tartaros.refusal(p));
        PlayerStore.INSTANCE.magic(p).bind(School.SWORD_MAGIC, 0);
        Progression.setPrestige(p, TartarosRules.MIN_PRESTIGE - 1);
        h.assertTrue(TartarosRules.tooWeak(TartarosRules.MIN_PRESTIGE - 1).equals(Tartaros.refusal(p)), "too weak: " + Tartaros.refusal(p));
        run(p, "tartaros enter");
        h.assertFalse(Tartaros.contains(p), "the refusal must stop the trip");
        var server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tartaros close");
        try {
            var v = veteran(h);
            h.assertTrue(TartarosRules.CLOSED.equals(Tartaros.refusal(v)), "sealed Cube refuses players");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tartaros send " + p.getGameProfile().getName());
            h.assertTrue(Tartaros.contains(p), "staff can send anyone, even when sealed");
            Tartaros.leave(p);
        } finally {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "tartaros open");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 200)
    public static void theCubeIsBuiltAndProtected(GameTestHelper h) {
        var p = veteran(h);
        Tartaros.enter(p);
        var level = p.serverLevel();
        BlockPos seal = Tartaros.spot(p.server, "seal"), gate = Tartaros.spot(p.server, "gate");
        h.assertFalse(seal.equals(Tartaros.ARRIVAL), "the layout must name the seal");
        h.assertFalse(level.getBlockState(seal).isAir(), "the Gate Hall floor must be placed");
        h.assertFalse(level.getBlockState(gate.below()).isAir(), "the gate threshold must be placed");
        h.assertTrue(Tartaros.protects(level, p), "survival players can't change the Cube");
        h.assertTrue(level.getBlockState(Tartaros.ARRIVAL.below()).getBlock() != Blocks.AIR, "ledge");
        Tartaros.leave(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 200)
    public static void everyFloorIsBuiltAndNamed(GameTestHelper h) {
        var p = veteran(h);
        Tartaros.enter(p);
        var level = p.serverLevel();
        h.assertTrue(Tartaros.floorOf(p.server, p) == -1, "the ledge is outside the Cube");
        for (int i = 0; i < TartarosRules.FLOOR_NAMES.size(); i++) {
            BlockPos at = Tartaros.spot(p.server, "floor_" + i);
            h.assertFalse(at.equals(Tartaros.ARRIVAL) && i > 0, "the layout names floor " + i);
            h.assertFalse(level.getBlockState(at.below()).isAir(), "floor " + i + " has a floor at " + at.below());
            h.assertTrue(level.getBlockState(at).isAir() || !level.getBlockState(at).isCollisionShapeFullBlock(level, at),
                    "room to stand on floor " + i);
            p.teleportTo(level, at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
            h.assertTrue(Tartaros.floorOf(p.server, p) == i, "floor " + i + " is recognised, got " + Tartaros.floorOf(p.server, p));
        }
        // the stair tower reaches the roof: the top landing is solid next to the roof door
        BlockPos tower = Tartaros.spot(p.server, "tower");
        h.assertFalse(level.getBlockState(tower.below()).isAir(), "the tower's ground landing");
        Tartaros.leave(p);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 200)
    public static void fallingPlayersAreDraggedBack(GameTestHelper h) {
        var p = veteran(h);
        Tartaros.enter(p);
        p.teleportTo(p.serverLevel(), 60.5, 20, 60.5, 0, 0);
        h.runAfterDelay(15, () -> {
            h.assertTrue(Tartaros.contains(p), "still in Tartaros");
            h.assertTrue(p.position().distanceTo(Tartaros.ARRIVAL.getCenter()) < 2, "dragged back to the ledge, at " + p.position());
            h.assertTrue(p.getHealth() > 0 && p.getHealth() < p.getMaxHealth(), "hurt but alive: " + p.getHealth());
            Tartaros.leave(p);
            h.succeed();
        });
    }

    /** Puts a player in the middle of cloud {@code index}, wherever it has drifted to. */
    private static void stepInto(ServerPlayer p, int index) {
        var cloud = com.arcaneguilds.world.tartaros.BarrierClouds.all(p.server, p.serverLevel().getGameTime()).get(index);
        p.teleportTo(p.serverLevel(), cloud.x(), cloud.y() - 1, cloud.z(), 0, 0);
        p.setNoGravity(true);
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 200)
    public static void barrierParticlesDrainAndSicken(GameTestHelper h) {
        var p = veteran(h);
        Tartaros.enter(p);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.regen(magic.maxMana());
        float full = magic.mana();
        stepInto(p, 0);
        h.runAfterDelay(30, () -> {
            stepInto(p, 0);
            h.assertTrue(magic.mana() < full - 1, "the cloud drains Ethernano: " + magic.mana() + " of " + full);
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.POISON), "the cloud sickens");
            p.setShiftKeyDown(true);
        });
        h.runAfterDelay(110, () -> {
            h.assertFalse(com.arcaneguilds.world.tartaros.BarrierClouds.cleared(0, p.serverLevel().getGameTime()),
                    "only a Dragon Slayer can breathe a cloud in");
            p.setNoGravity(false);
            p.setShiftKeyDown(false);
            Tartaros.leave(p);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "tartaros", timeoutTicks = 200)
    public static void aDragonSlayerBreathesInACloud(GameTestHelper h) {
        var p = MagicTrainingTests.survivalPlayer(h);
        var magic = PlayerStore.INSTANCE.magic(p);
        magic.bind(School.SWORD_MAGIC, 0);
        com.arcaneguilds.magic.LostMagic.switchSchool(magic, School.LIGHTNING_DRAGON_SLAYER); // Dragon Slayer magic is Lost Magic
        Progression.setPrestige(p, TartarosRules.MIN_PRESTIGE);
        Tartaros.enter(p);
        magic.regen(magic.maxMana());
        stepInto(p, 2);
        p.setShiftKeyDown(true);
        h.runAfterDelay(20, () -> stepInto(p, 2));
        h.runAfterDelay(40, () -> stepInto(p, 2));
        h.runAfterDelay(80, () -> {
            long now = p.serverLevel().getGameTime();
            try {
                h.assertTrue(com.arcaneguilds.world.tartaros.BarrierClouds.cleared(2, now), "three seconds of breathing clears the cloud; shift=" + p.isShiftKeyDown() + " mana=" + magic.mana() + " school=" + magic.schoolId() + " at " + p.position() + " cloud " + com.arcaneguilds.world.tartaros.BarrierClouds.all(p.server, now).get(2));
                h.assertTrue(magic.mana() < 1, "it costs every drop of Ethernano: " + magic.mana());
                h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.CONFUSION), "and a hard sickness");
                var cloud = com.arcaneguilds.world.tartaros.BarrierClouds.all(p.server, now).get(2);
                h.assertTrue(com.arcaneguilds.world.tartaros.BarrierClouds.cloudAt(
                        java.util.List.of(cloud), now, cloud.x(), cloud.y(), cloud.z()) == null, "the cleared cloud is harmless");
            } finally {
                com.arcaneguilds.world.tartaros.BarrierClouds.restore();
                p.setNoGravity(false);
                p.setShiftKeyDown(false);
                Tartaros.leave(p);
            }
            h.succeed();
        });
    }
}
