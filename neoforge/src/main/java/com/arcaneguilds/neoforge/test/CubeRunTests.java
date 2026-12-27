package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.edolas.EdolasSpawn;
import com.arcaneguilds.world.tartaros.ClimbRules;
import com.arcaneguilds.world.tartaros.CubeRunRules;
import com.arcaneguilds.world.tartaros.CubeRuns;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosBuilds;
import com.arcaneguilds.world.tartaros.TartarosRules;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Step T1.8: Cube runs: parties get their own copy of the Cube, with their own keepers, freed when they're done. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CubeRunTests {
    private static ServerPlayer veteran(GameTestHelper h, double dx) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.SWORD_MAGIC, 0);
        Progression.setPrestige(p, TartarosRules.MIN_PRESTIGE);
        var at = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        p.teleportTo(h.getLevel(), at.getX() + dx, at.getY(), at.getZ() + .5, 0, 0);
        return p;
    }

    private static void clear(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) CubeRuns.end(server, k);
        GateBosses.reset();
        var level = server.getLevel(Tartaros.LEVEL);
        if (level != null) for (var p : java.util.List.copyOf(level.players())) Tartaros.leave(p);
    }

    @GameTest(template = "empty", batch = "cube_runs_spawn", timeoutTicks = 400)
    public static void spawnLeavesTheCubeAndKeepsYourPlace(GameTestHelper h) {
        clear(h);
        var p = veteran(h, .5);
        int k = CubeRuns.start(p);
        h.assertTrue(k >= 1 && Tartaros.contains(p), "the player is on a run");
        p.hasChangedDimension();
        h.assertTrue(EdolasSpawn.refusal(p) != null, "/home still doesn't work from the Cube");
        var foe = net.minecraft.world.entity.EntityType.ZOMBIE.create(p.serverLevel());
        EdolasSpawn.hurt(p, p.damageSources().mobAttack(foe));
        String why = EdolasSpawn.spawnRefusal(p);
        h.assertTrue(why != null && why.contains("fight"), "/spawn is no way out of a fight: " + why);
        h.assertTrue(EdolasSpawn.spawn(p) == 0, "and does nothing");
        EdolasSpawn.clearTimers(p);
        h.assertTrue(EdolasSpawn.spawn(p) == 1, "/spawn starts in the Cube: " + EdolasSpawn.spawnRefusal(p));
        h.succeedWhen(() -> {
            h.assertTrue(p.level() == p.server.overworld(), "the player is out of the Cube");
            var to = EdolasSpawn.destination(p.server);
            h.assertTrue(p.position().distanceTo(to.getBottomCenter()) < 3, "at spawn: " + p.position());
            p.hasChangedDimension();
            h.assertTrue(CubeRuns.rejoin(p) && Tartaros.instanceOf(p) == k, "and may go back into the same run");
            clear(h);
        });
    }

    @GameTest(template = "empty", batch = "cube_runs_1", timeoutTicks = 400)
    public static void twoPartiesClimbTheirOwnCubes(GameTestHelper h) {
        clear(h);
        var a = veteran(h, .5);
        var friend = veteran(h, 2.5);
        var b = veteran(h, 40);
        var stranger = veteran(h, 60);
        int ka = CubeRuns.start(a);
        h.assertTrue(ka >= 1, "a leader claims a copy of the Cube");
        h.assertTrue(Tartaros.contains(a) && Tartaros.instanceOf(a) == ka, "and goes in at once, to their copy");
        h.assertTrue(a.position().distanceTo(Tartaros.arrival(ka).getBottomCenter()) < 1.5, "on its ledge: " + a.position());
        h.assertFalse(a.serverLevel().getBlockState(Tartaros.arrival(ka).below()).isAir(), "the copy is built");
        h.assertFalse(Tartaros.contains(friend), "invited players choose for themselves");
        h.assertTrue(CubeRuns.join(friend, a) && Tartaros.instanceOf(friend) == ka, "the friend nearby was invited and joins");
        h.assertFalse(CubeRuns.join(stranger, a), "a stranger far off wasn't invited");
        int kb = CubeRuns.start(b);
        h.assertTrue(kb >= 1 && kb != ka, "a second party gets another copy: " + ka + " / " + kb);
        a.hasChangedDimension();
        b.hasChangedDimension();
        var centreA = GateBosses.centre(a.server, GateBossRules.STORM, ka);
        a.teleportTo(a.serverLevel(), centreA.getX() + 4.5, centreA.getY() - 1, centreA.getZ() + 4.5, 0, 0);
        h.runAfterDelay(30, () -> {
            h.assertTrue(GateBosses.active(ka, GateBossRules.STORM) == null,
                    "in a run, walking into a chamber wakes nothing: the party's climb raises its own demons");
            h.assertTrue(GateBosses.active(kb, GateBossRules.STORM) == null, "not in party B's");
            h.assertTrue(GateBosses.active(GateBossRules.STORM) == null, "nor in the shared Cube");
            h.assertTrue(Tartaros.floorOf(a.server, a) == 2, "floors are named in a copy too: " + Tartaros.floorOf(a.server, a));
            h.assertTrue(CubeRuns.end(a.server, ka), "staff can end a run");
            h.assertFalse(Tartaros.contains(a) || Tartaros.contains(friend), "its party goes home");
            for (int kind = 0; kind < GateBossRules.KINDS; kind++)
                h.assertTrue(GateBosses.active(ka, kind) == null, "and its demons sleep");
            h.assertTrue(Tartaros.instanceOf(b) == kb, "the other party climbs on");
            clear(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "cube_runs_2", timeoutTicks = 400)
    public static void anEmptyRunEndsAndFreesItsCopy(GameTestHelper h) {
        clear(h);
        CubeRuns.grace = 100;                         // five minutes in the game
        var a = veteran(h, .5);
        int k = CubeRuns.start(a);
        h.assertTrue(k >= 1, "the run starts");
        Tartaros.leave(a);
        h.assertTrue(CubeRuns.claimed(k), "the run waits a while for its party");
        h.runAfterDelay(40, () -> {
            h.assertTrue(CubeRuns.rejoin(a) && Tartaros.instanceOf(a) == k, "a member can go back in");
            Tartaros.leave(a);
        });
        h.runAfterDelay(250, () -> {
            CubeRuns.grace = CubeRunRules.EMPTY_GRACE_TICKS;
            h.assertTrue(!CubeRuns.claimed(k), "an empty run ends");
            int again = CubeRuns.start(a);
            h.assertTrue(again == k, "and its copy is free for the next party: " + again);
            clear(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "cube_runs_3", timeoutTicks = 200)
    public static void aPlayerWhoseRunIsGoneWakesInTheSharedCube(GameTestHelper h) {
        clear(h);
        var a = veteran(h, .5);
        var b = veteran(h, 30);
        int k = CubeRuns.start(a);
        h.assertTrue(k >= 1, "the run starts");
        CubeRuns.joined(a);
        h.assertTrue(Tartaros.instanceOf(a) == k, "a member logging in stays in their own run");
        // b turns up in that copy without being on the run (as after a restart that forgot it)
        Tartaros.enter(b, k);
        CubeRuns.joined(b);
        h.assertTrue(Tartaros.contains(b) && Tartaros.instanceOf(b) == 0, "a stranger in a party's copy is moved to the shared Cube");
        h.assertTrue(b.position().distanceTo(Tartaros.arrival(0).getBottomCenter()) < 1.5, "onto its ledge");
        clear(h);
        h.succeed();
    }

    private static net.minecraft.core.BlockPos spot(ServerPlayer p, String name, int run) {
        return TartarosBuilds.BUILDS.layout(p.server).spot(name).offset(CubeRunRules.offsetX(run), 0, 0);
    }

    @GameTest(template = "empty", batch = "cube_runs_4", timeoutTicks = 1200)
    public static void theClimbRaisesEachFloorsDemonsAndLiftsTheParty(GameTestHelper h) {
        clear(h);
        var a = veteran(h, .5);
        var friend = veteran(h, 2.5);
        int k = CubeRuns.start(a);
        h.assertTrue(k >= 1 && CubeRuns.join(friend, a), "a party of two starts a run");
        for (var p : java.util.List.of(a, friend)) {
            p.hasChangedDimension();
            p.getAbilities().invulnerable = true;      // the test is about the climb, not surviving the Curses
        }
        h.assertTrue(GateBosses.active(k, GateBossRules.BOMB) == null, "nothing wakes while the party is on the ledge");
        var hall = spot(a, "arena_0_entry", k);
        a.teleportTo(a.serverLevel(), hall.getX() + .5, hall.getY(), hall.getZ() + .5, 0, 0);   // the friend stays on the ledge
        int rise = ClimbRules.RISE_TICKS + 40, lift = ClimbRules.LIFT_TICKS + 40;
        h.runAfterDelay(rise, () -> {
            var d = GateBosses.active(k, GateBossRules.BOMB);
            h.assertTrue(d != null, "stepping into the Gate Hall raises its first demon by itself");
            h.assertTrue(d.home().equals(spot(a, "arena_0", k)), "on the hall's arena: " + d.home());
            h.assertTrue(Math.abs(d.fullHealth() - GateBossRules.health(GateBossRules.BOMB, 2)) < 1, "as strong as the party is big");
            d.kill();
        });
        h.runAfterDelay(2 * rise, () -> {
            h.assertTrue(Tartaros.floorOf(a.server, a) == 0, "no lift between two demons of one floor");
            var d = GateBosses.active(k, GateBossRules.STORM);
            h.assertTrue(d != null, "the floor's second demon rises after the first falls");
            d.kill();
        });
        h.runAfterDelay(2 * rise + lift - 20, () -> {
            var up = spot(a, "arena_1_entry", k);
            for (var p : java.util.List.of(a, friend)) {
                h.assertTrue(Tartaros.floorOf(p.server, p) == 1, "the whole party is lifted to the Rebirth Hall: " + p.position());
                h.assertTrue(p.position().distanceTo(up.getBottomCenter()) < 1.5, "onto the arena's landing");
            }
        });
        h.runAfterDelay(2 * rise + lift + ClimbRules.ARRIVE_TICKS + 20, () -> {
            h.assertTrue(GateBosses.active(k, GateBossRules.WINGED) != null, "and the next floor's demon rises");
            h.assertTrue(GateBosses.active(k, GateBossRules.BOMB) == null, "the fallen don't come back mid-climb");
            for (var p : java.util.List.of(a, friend)) p.getAbilities().invulnerable = false;
            clear(h);
            h.succeed();
        });
    }
}
