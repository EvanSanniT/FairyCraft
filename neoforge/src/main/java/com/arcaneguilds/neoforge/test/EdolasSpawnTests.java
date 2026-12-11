package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.EdolasData;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** E1.5: /spawn from Edolas, and respawning in Edolas after a death there. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class EdolasSpawnTests {
    /** New players ignore damage for their first 60 ticks (vanilla spawn protection). */
    private static final int PROTECTED = 65;
    private static ServerPlayer inEdolas(GameTestHelper h, double x) {
        var p = MagicTrainingTests.survivalPlayer(h);
        p.setNoGravity(true);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        h.assertTrue(edolas != null, "Edolas must be loaded");
        p.teleportTo(edolas, x, 315, 0.5, 0, 0);
        // A real client confirms the move; until then the player is immune to damage.
        p.hasChangedDimension();
        EdolasSpawn.clearTimers(p);
        return p;
    }

    private static boolean in(ServerPlayer p, net.minecraft.resources.ResourceKey<Level> level) {
        return p.level().dimension() == level;
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void spawnTakesYouToTheOverworldSpawn(GameTestHelper h) {
        var p = inEdolas(h, 100.5);
        h.assertTrue(EdolasSpawn.spawn(p) == 1, "/spawn starts in Edolas");
        h.assertTrue(EdolasSpawn.warmingUp(p), "with a warm-up");
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS / 2, () -> h.assertTrue(in(p, Edolas.LEVEL), "still in Edolas halfway through"));
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 5, () -> {
            h.assertTrue(in(p, Level.OVERWORLD), "after 5s the player is in the Overworld");
            var to = EdolasSpawn.destination(p.server);
            h.assertTrue(p.blockPosition().distManhattan(to) <= 1, "at the world spawn " + to + ", was " + p.blockPosition());
            h.assertTrue(EdolasSpawn.refusal(p) != null, "/spawn is refused outside Edolas");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void movingCancelsTheWarmup(GameTestHelper h) {
        var p = inEdolas(h, 200.5);
        EdolasSpawn.spawn(p);
        h.runAfterDelay(20, () -> p.teleportTo(p.serverLevel(), 202.5, 315, 0.5, 0, 0));
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 10, () -> {
            h.assertTrue(in(p, Edolas.LEVEL), "a player who moved stays in Edolas");
            h.assertFalse(EdolasSpawn.warmingUp(p), "and the warm-up is over");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void beingHurtCancelsTheWarmup(GameTestHelper h) {
        var p = inEdolas(h, 300.5);
        h.runAfterDelay(PROTECTED, () -> {
            EdolasSpawn.spawn(p);
            h.assertTrue(p.hurt(p.damageSources().fall(), 1), "the player takes the damage");
            h.assertFalse(EdolasSpawn.warmingUp(p), "being hurt cancels the warm-up");
        });
        h.runAfterDelay(PROTECTED + EdolasSpawn.WARMUP_TICKS + 10, () -> {
            h.assertTrue(in(p, Edolas.LEVEL), "a hurt player stays in Edolas");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 120)
    public static void fightingBlocksSpawn(GameTestHelper h) {
        var p = inEdolas(h, 400.5);
        h.runAfterDelay(PROTECTED, () -> fight(h, p));
    }

    private static void fight(GameTestHelper h, ServerPlayer p) {
        var zombie = EntityType.ZOMBIE.create(p.serverLevel());
        zombie.moveTo(p.getX() + 1, p.getY(), p.getZ());
        p.serverLevel().addFreshEntity(zombie);
        p.hurt(p.damageSources().mobAttack(zombie), 1);
        String why = EdolasSpawn.refusal(p);
        h.assertTrue(why != null && why.contains("fight"), "blocked in combat, was: " + why);
        h.assertTrue(EdolasSpawn.spawn(p) == 0, "/spawn does nothing");
        zombie.discard();
        EdolasSpawn.clearTimers(p);
        h.assertTrue(EdolasSpawn.refusal(p) == null, "allowed once the fight is forgotten");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void spawnHasACooldown(GameTestHelper h) {
        var p = inEdolas(h, 500.5);
        EdolasSpawn.spawn(p);
        h.runAfterDelay(EdolasSpawn.WARMUP_TICKS + 5, () -> {
            p.teleportTo(p.server.getLevel(Edolas.LEVEL), 500.5, 315, 0.5, 0, 0);
            String why = EdolasSpawn.refusal(p);
            h.assertTrue(why != null && why.contains("recharging"), "60s cooldown, was: " + why);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "edolas-spawn", timeoutTicks = 200)
    public static void deathInEdolasRespawnsAtTheArrivalPoint(GameTestHelper h) {
        var p = inEdolas(h, 600.5);
        var edolas = p.server.getLevel(Edolas.LEVEL);
        var arrival = EdolasData.get(p.server).arrival(edolas);
        h.assertTrue(arrival.getY() < Edolas.ISLAND_BAND_BOTTOM, "arrival is on the mainland, was " + arrival);
        p.kill();
        h.assertTrue(p.isDeadOrDying(), "the player died");
        var back = p.server.getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        // The packet handler does this itself after a real respawn (player = respawn(...)).
        back.connection.player = back;
        h.runAfterDelay(5, () -> {
            h.assertTrue(in(back, Edolas.LEVEL), "respawned in Edolas, not the Overworld (now in "
                    + back.level().dimension().location() + ", same object: " + (back == p) + ")");
            h.assertTrue(back.blockPosition().distManhattan(arrival) <= 1, "at the arrival point " + arrival + ", was " + back.blockPosition());
            h.succeed();
        });
    }
}
