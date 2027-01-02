package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.world.tartaros.ClimbRules;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.world.tartaros.CubeClimb;
import com.arcaneguilds.world.tartaros.CubeGather;
import com.arcaneguilds.world.tartaros.CubeRunRules;
import com.arcaneguilds.world.tartaros.CubeRuns;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.arcaneguilds.world.tartaros.GateSpoils;
import com.arcaneguilds.world.tartaros.GuardRules;
import com.arcaneguilds.world.tartaros.Tartaros;
import com.arcaneguilds.world.tartaros.TartarosBuilds;
import com.arcaneguilds.world.tartaros.TartarosRules;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Step T1.9: Tartaros as a party raid: going in together, signatures, soldiers, falling and coming back, even drops. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class CubeRaidTests {
    private static ServerPlayer raider(GameTestHelper h, double dx) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).bind(School.SWORD_MAGIC, 0);
        Progression.setPrestige(p, TartarosRules.MIN_PRESTIGE);
        var at = h.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        p.teleportTo(h.getLevel(), at.getX() + dx, at.getY(), at.getZ() + .5, 0, 0);
        return p;
    }

    private static void run(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(), cmd);
    }

    private static void party(ServerPlayer a, ServerPlayer b) {
        run(a, "party invite " + b.getGameProfile().getName());
        run(b, "party join " + a.getGameProfile().getName());
    }

    private static void clear(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (int k = 1; k <= CubeRunRules.MAX_RUNS; k++) CubeRuns.end(server, k);
        GateBosses.reset();
        var level = server.getLevel(Tartaros.LEVEL);
        if (level != null) for (var p : List.copyOf(level.players())) Tartaros.leave(p);
    }

    /** Everything a player holds, by item id. */
    private static Map<String, Integer> items(ServerPlayer p) {
        Map<String, Integer> out = new TreeMap<>();
        for (ItemStack s : p.getInventory().items)
            if (!s.isEmpty()) out.merge(s.getItem().toString(), s.getCount(), Integer::sum);
        return out;
    }

    private static void toHall(ServerPlayer p, int run) {
        var at = TartarosBuilds.BUILDS.layout(p.server).spot("arena_0_entry").offset(CubeRunRules.offsetX(run), 0, 0);
        p.teleportTo(p.serverLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
    }

    @GameTest(template = "empty", batch = "cube_raid_1", timeoutTicks = 500)
    public static void aPartyGoesInTogether(GameTestHelper h) {
        clear(h);
        var a = raider(h, .5);
        var b = raider(h, 90);
        var weak = raider(h, 60);
        var late = raider(h, 30);
        Progression.setPrestige(weak, TartarosRules.MIN_PRESTIGE - 1);
        party(a, b);
        party(a, weak);
        party(a, late);
        run(a, "tartaros enter");
        h.assertFalse(Tartaros.contains(a), "the caller waits for the party");
        h.assertTrue(CubeGather.waiting(a) && CubeGather.waiting(b) && !CubeGather.waiting(weak), "everyone who may go is asked");
        run(b, "tartaros enter");
        h.runAfterDelay(30, () -> {
            h.assertFalse(Tartaros.contains(a) || Tartaros.contains(b), "someone isn't ready yet");
            run(a, "tartaros enter");
        });
        TestWait.until(h, 150, 100, () -> Tartaros.contains(b), () -> {
            h.assertTrue(Tartaros.contains(a) && Tartaros.contains(b), "both are taken in at once");
            h.assertTrue(Tartaros.instanceOf(a) == Tartaros.instanceOf(b) && Tartaros.instanceOf(a) > 0, "into the party's own copy");
            h.assertFalse(Tartaros.contains(late) || Tartaros.contains(weak), "nobody who didn't press ready");
            run(late, "tartaros enter");
            h.assertTrue(Tartaros.contains(late) && Tartaros.instanceOf(late) == Tartaros.instanceOf(a), "a late mate is taken to the party");
            for (var p : List.of(a, b, weak, late)) run(p, "party leave");
            clear(h);
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "cube_raid_2", timeoutTicks = 700)
    public static void everyoneGetsTheSameDropsAndTheFallenMayComeBack(GameTestHelper h) {
        clear(h);
        var a = raider(h, .5);
        var b = raider(h, 2.5);
        var c = raider(h, 3.5);
        int k = CubeRuns.start(a);
        h.assertTrue(k >= 1 && CubeRuns.join(b, a) && CubeRuns.join(c, a), "a party of three");
        for (var p : List.of(a, b, c)) {
            p.hasChangedDimension();
            p.getAbilities().invulnerable = true;
        }
        toHall(a, k);
        toHall(b, k);                                   // c waits on the ledge: a member all the same
        TestWait.until(h, ClimbRules.RISE_TICKS + 20, 100, () -> GateBosses.active(k, GateBossRules.BOMB) != null, () -> {
            var d = GateBosses.active(k, GateBossRules.BOMB);
            h.assertTrue(d != null, "the first demon rises after the countdown");
            Map<String, Integer> before = items(a);
            b.getAbilities().invulnerable = false;
            b.kill();
            h.assertFalse(b.isAlive(), "one member falls");
            d.kill();
            var got = items(a);
            h.assertTrue(got.equals(before), "Opening gate pays currency and XP, gear comes at milestones");
            h.assertTrue(got.equals(items(c)), "and the same in everyone's: " + got + " / " + items(c));
            h.assertTrue(GateSpoils.owed(b) == 1, "the fallen member is owed theirs");
            h.assertTrue(GateBossRules.hasSeal(GateBosses.seals(c), GateBossRules.BOMB), "seals too");
            var back = b.server.getPlayerList().respawn(b, false, Entity.RemovalReason.KILLED);
            back.connection.player = back;               // the packet handler does this after a real respawn
            h.assertFalse(Tartaros.contains(back), "they wake at home");
            TestWait.until(h, 60, 100, () -> GateSpoils.owed(back) == 0, () -> {
                h.assertFalse(Tartaros.contains(back), "dying is a way out: nothing pulls them back");
                run(back, "tartaros enter");
                h.assertTrue(Tartaros.contains(back) && Tartaros.instanceOf(back) == k, "/tartaros enter takes them back to the party");
                h.assertTrue(GateSpoils.owed(back) == 0, "and their share is paid");
                for (var e : got.entrySet())
                    h.assertTrue(items(back).getOrDefault(e.getKey(), 0) >= e.getValue(), "the same share: " + items(back) + " / " + got);
                for (var p : List.of(a, c)) p.getAbilities().invulnerable = false;
                clear(h);
                h.succeed();
            });
        });
    }

    /** The King's weekly crate fragments, and those for finishing the climb, go to the fallen too, and only once a week. */
    @GameTest(template = "empty", batch = "cube_raid_5", timeoutTicks = 500)
    public static void theKingsFragmentsGoToTheWholeParty(GameTestHelper h) {
        clear(h);
        var a = raider(h, .5);
        var b = raider(h, 2.5);
        int k = CubeRuns.start(a);
        h.assertTrue(k >= 1 && CubeRuns.join(b, a), "a party of two");
        for (var p : List.of(a, b)) {
            p.hasChangedDimension();
            p.getAbilities().invulnerable = true;
        }
        CubeClimb.toTheKing(a.server, k);
        TestWait.until(h, 15, 100, () -> GateBosses.active(k, GateBossRules.KING) != null, () -> {
            b.getAbilities().invulnerable = false;
            b.kill();
            GateBosses.active(k, GateBossRules.KING).kill();
            fragments(h, a, "the member still standing");
            h.assertTrue(GateSpoils.owed(b) == 1, "the fallen member is owed theirs");
            var back = b.server.getPlayerList().respawn(b, false, Entity.RemovalReason.KILLED);
            back.connection.player = back;               // the packet handler does this after a real respawn
            TestWait.until(h, 15, 100, () -> GateSpoils.owed(back) == 0, () -> {
                fragments(h, back, "the fallen member");
                h.assertFalse(Crates.weekly(a, "underworld_king", CrateKind.LEGENDARY, 3)
                        || Crates.weekly(back, "tartaros", CrateKind.COSMETIC, 6), "once a week");
                a.getAbilities().invulnerable = false;
                clear(h);
                h.succeed();
            });
        });
    }

    private static void fragments(GameTestHelper h, ServerPlayer p, String who) {
        h.assertTrue(Crates.fragments(p, CrateKind.LEGENDARY) == 3 && Crates.fragments(p, CrateKind.COSMETIC) == 6,
                who + " gets 3 and 6 fragments: " + Crates.fragments(p, CrateKind.LEGENDARY) + ", " + Crates.fragments(p, CrateKind.COSMETIC));
    }

    @GameTest(template = "empty", batch = "cube_raid_3", timeoutTicks = 400)
    public static void aSignatureIsDeadlyButLeavesSafeGround(GameTestHelper h) {
        clear(h);
        var in = raider(h, .5);
        var out = raider(h, 2.5);
        for (var p : List.of(in, out)) {
            Tartaros.enter(p);
            p.hasChangedDimension();
        }
        var level = in.serverLevel();
        var centre = GateBosses.centre(in.server, GateBossRules.FROST);
        in.teleportTo(level, centre.getX() + 4.5, centre.getY() - 1, centre.getZ() + .5, 0, 0);
        out.teleportTo(level, centre.getX() + 4.5, centre.getY() - 1, centre.getZ() + .5, 0, 0);
        var d = GateBosses.spawn(level, GateBossRules.FROST, centre, 2, GateBosses.arena(level, GateBossRules.FROST, centre));
        d.fightAlone();
        h.runAfterDelay(GateBossTests.SETTLE, () -> {
            int ticks = d.castSignatureNow(), cast = d.tickCount;
            h.assertTrue(ticks >= 60, "three seconds to read it at least: " + ticks);
            var light = d.markCentres().get(0);
            in.teleportTo(level, light.x, light.y, light.z, 0, 0);
            out.teleportTo(level, centre.getX() + .5, centre.getY(), centre.getZ() + .5, 0, 0);      // no light stands in the middle
            h.assertTrue(!d.inMarks(in.getX(), in.getZ()) && d.inMarks(out.getX(), out.getZ()), "one in the light, one not");
            for (var p : List.of(in, out)) p.setHealth(p.getMaxHealth());
            TestWait.until(h, ticks + 3, 200, () -> out.getHealth() < out.getMaxHealth(), () -> {
                h.assertTrue(in.getHealth() == in.getMaxHealth(), "the light is safe: " + in.getHealth());
                h.assertTrue(out.isAlive() && out.getHealth() < out.getMaxHealth() * .4, "outside it most of a life is gone: "
                        + out.getHealth() + "/" + out.getMaxHealth() + ", " + (d.tickCount - cast) + " of the demon's ticks after a warning of " + ticks);
                clear(h);
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty", batch = "cube_raid_4", timeoutTicks = 300)
    public static void soldiersComeAndTheirCaptainWardsTheDemon(GameTestHelper h) {
        clear(h);
        var a = raider(h, .5);
        var b = raider(h, 2.5);
        for (var p : List.of(a, b)) {
            Tartaros.enter(p);
            p.hasChangedDimension();
            p.getAbilities().invulnerable = true;
        }
        var level = a.serverLevel();
        var centre = GateBosses.centre(a.server, GateBossRules.THORN);
        for (var p : List.of(a, b)) p.teleportTo(level, centre.getX() + 4.5, centre.getY() - 1, centre.getZ() + 2.5, 0, 0);
        var d = GateBosses.spawn(level, GateBossRules.THORN, centre, 2, GateBosses.arena(level, GateBossRules.THORN, centre));
        h.runAfterDelay(5, () -> {
            var source = level.damageSources().indirectMagic(a, a);
            float full = d.getHealth();
            d.hurt(source, 100);
            float plain = full - d.getHealth();
            full = d.getHealth();
            d.hurt(level.damageSources().indirectMagic(b, b), 100);
            h.assertTrue(full - d.getHealth() > plain * .8, "two mages' blows in the same moment both count: " + plain + " / " + (full - d.getHealth()));
            d.callGuards(level, GateBosses.arena(level, GateBossRules.THORN, centre), true);
            h.assertTrue(d.guards().size() == GuardRules.wave(2) + 1, "a wave and its Captain: " + d.guards().size());
            h.assertTrue(d.warded(), "the Captain wards the demon");
            for (var g : d.guards())
                h.assertTrue(level.noCollision(g) && GateBosses.active(GateBossRules.THORN) == d, "each stands in the open: " + g.position());
            var captain = d.guards().stream().filter(g -> g.captain()).findFirst().orElseThrow();
            h.assertTrue(captain.getCustomName().getString().equals("Briar Captain"), "titled, not named");
            h.runAfterDelay(20, () -> {
                float was = d.getHealth();
                d.hurt(source, 100);
                float warded = was - d.getHealth();
                h.assertTrue(warded > 0 && warded < plain * .4, "warded, it takes a share of a blow: " + plain + " / " + warded);
                captain.kill();
                h.assertFalse(d.warded(), "the ward breaks with its Captain");
                var left = d.guards();
                d.discard();
                h.runAfterDelay(5, () -> {
                    for (var g : left) h.assertTrue(g.isRemoved() || !g.isAlive(), "its soldiers crumble with it");
                    for (var p : List.of(a, b)) p.getAbilities().invulnerable = false;
                    clear(h);
                    h.succeed();
                });
            });
        });
    }
}
