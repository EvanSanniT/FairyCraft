package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.DuelEvents;
import com.arcaneguilds.land.DuelRules;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.LandData;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.UUID;

/** Duel events: every bet is paid out or returned, once, however the event ends. Each has its own batch: only one runs at a time. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class DuelEventTests {
    private static final int BELL = DuelRules.COUNTDOWN_SECONDS * 20 + 15;

    private static void type(ServerPlayer p, String cmd) {
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(0), cmd);
    }

    private static void staff(GameTestHelper h, String cmd) {
        var s = h.getLevel().getServer();
        s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), cmd);
    }

    private static String name(ServerPlayer p) {
        return p.getGameProfile().getName();
    }

    /** A player in the test's room with 10,000 J. */
    private static ServerPlayer rich(GameTestHelper h, HashMap<UUID, Long> bank, int x) {
        staff(h, "duelevent bets on");
        var p = MagicTrainingTests.survivalPlayer(h);
        BlockPos at = h.absolutePos(new BlockPos(x, 1, 1));
        p.teleportTo(h.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        bank.put(p.getUUID(), 10_000L);
        return p;
    }

    private static void open(GameTestHelper h, ServerPlayer a, ServerPlayer b) {
        staff(h, "duelevent start " + name(a) + " " + name(b) + " 100 5000");
        type(a, "duelevent accept");
        type(b, "duelevent accept");
    }

    /** What the save holds for this player. */
    private static long held(ServerPlayer p) {
        return LandData.get(p.server).save(new CompoundTag(), p.registryAccess()).getCompound("escrow").getLong(p.getUUID().toString());
    }

    private static void has(GameTestHelper h, HashMap<UUID, Long> bank, ServerPlayer p, long want, String what) {
        h.assertTrue(bank.get(p.getUUID()) == want, what + ": has " + bank.get(p.getUUID()) + ", not " + want);
    }

    @GameTest(template = "empty", batch = "duel_event_1", timeoutTicks = 300)
    public static void theCrowdIsPaidByTheLosers(GameTestHelper h) {
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        var server = h.getLevel().getServer();
        var a = rich(h, bank, 0);
        var b = rich(h, bank, 2);
        var x = rich(h, bank, 1);
        var y = rich(h, bank, 1);
        var mate = rich(h, bank, 1);
        var gd = GuildData.get(server);
        var guild = gd.create("Crowd" + System.nanoTime() % 100000, a.getUUID());
        gd.addMember(guild, mate.getUUID());

        type(x, "duelevent start " + name(a) + " " + name(b));
        type(a, "duelevent accept");
        type(b, "duelevent accept");
        type(x, "bet " + name(a) + " 1000");
        has(h, bank, x, 10_000, "players can't open an event");
        staff(h, "duelevent start " + name(a) + " " + name(b) + " 100 5000");
        type(a, "duelevent accept");
        type(x, "bet " + name(a) + " 1000");
        has(h, bank, x, 10_000, "no bets until both accept");
        type(b, "duelevent accept");

        type(x, "bet " + name(a) + " 1000");
        type(x, "bet " + name(a) + " 1000");
        has(h, bank, x, 8_000, "a second bet adds to the first");
        h.assertTrue(held(x) == 2_000, "and both are in the save, was " + held(x));
        type(x, "bet " + name(b) + " 1000");
        type(x, "bet " + name(a) + " 3001");
        type(x, "bet " + name(a) + " 99");
        has(h, bank, x, 8_000, "no switching sides, no going over the most or under the least");
        type(a, "bet " + name(b) + " 1000");
        type(mate, "bet " + name(b) + " 1000");
        has(h, bank, a, 10_000, "fighters can't bet against themselves");
        has(h, bank, mate, 10_000, "nor can their guild mates");
        type(mate, "bet " + name(a) + " 2000");
        has(h, bank, mate, 8_000, "but they can back them");
        y.setGameMode(GameType.CREATIVE);
        type(y, "bet " + name(b) + " 4000");
        has(h, bank, y, 10_000, "nobody bets from creative");
        y.setGameMode(GameType.SURVIVAL);
        type(y, "bet " + name(b) + " 4000");
        staff(h, "duelevent fight");
        type(y, "bet " + name(b) + " 1000");
        has(h, bank, y, 6_000, "betting closes when the fight starts");
        h.assertTrue(Duels.inDuel(a) && Duels.fairTerms(a, b) != null, "a fair duel");
        h.runAfterDelay(BELL, () -> {
            try {
                h.assertTrue(Duels.intercept(b, b.damageSources().playerAttack(a)), "b is beaten");
                has(h, bank, x, 11_800, "half of 8,000 less 5%");
                has(h, bank, mate, 11_800, "the same for the other half");
                has(h, bank, y, 6_000, "the loser is out their bet");
                h.assertTrue(held(x) + held(y) + held(mate) == 0, "nothing left in the save to pay twice");
                h.assertTrue(LandData.get(server).record(a.getUUID())[0] == 1, "a win on the record");
                h.succeed();
            } finally {
                gd.disband(guild);
                Jewels.useTestBank(null);
            }
        });
    }

    /** Betting is off unless staff turn it on: the duel itself goes on without it. */
    @GameTest(template = "empty", batch = "duel_event_0", timeoutTicks = 100)
    public static void nobodyBetsWhereBetsAreOff(GameTestHelper h) {
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        var a = rich(h, bank, 0);
        var b = rich(h, bank, 2);
        var x = rich(h, bank, 1);
        staff(h, "duelevent bets off");
        open(h, a, b);
        type(x, "bet " + name(a) + " 1000");
        has(h, bank, x, 10_000, "no bet is taken");
        staff(h, "duelevent void");
        Jewels.useTestBank(null);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "duel_event_2", timeoutTicks = 400)
    public static void everyOtherEndingReturnsTheBets(GameTestHelper h) {
        var bank = new HashMap<UUID, Long>();
        Jewels.useTestBank(bank);
        var server = h.getLevel().getServer();
        var a = rich(h, bank, 0);
        var b = rich(h, bank, 2);
        var x = rich(h, bank, 1);
        Runnable bet = () -> {
            open(h, a, b);
            type(x, "bet " + name(a) + " 1000");
            has(h, bank, x, 9_000, "the bet is taken");
        };
        bet.run();
        type(b, "duelevent decline");
        has(h, bank, x, 10_000, "a fighter backs out");
        bet.run();
        DuelEvents.stopping(server);
        has(h, bank, x, 10_000, "the server stops");
        bet.run();
        staff(h, "duelevent fight");
        type(b, "duel cancel");
        has(h, bank, x, 10_000, "a fighter gives up before the bell");
        bet.run();
        staff(h, "duelevent fight");
        Duels.callOff(a);
        has(h, bank, x, 10_000, "a draw");
        bet.run();
        staff(h, "duelevent fight");
        h.runAfterDelay(BELL, () -> {
            h.assertTrue(Duels.state(a, b) == 1, "fighting");
            staff(h, "duelevent void");
            h.assertFalse(Duels.inDuel(a), "a void ends the fight");
            has(h, bank, x, 10_000, "and returns the bets");
            bet.run();
            staff(h, "duelevent fight");
        });
        h.runAfterDelay(BELL * 2, () -> {
            try {
                type(a, "duel cancel");
                has(h, bank, x, 10_000, "nobody backed the winner");
                bet.run();
                server.getPlayerList().remove(b);
                has(h, bank, x, 10_000, "a fighter logs out while betting is open");
                h.assertTrue(held(x) == 0, "nothing left in the save");
                h.succeed();
            } finally {
                Jewels.useTestBank(null);
            }
        });
    }

    /** With nobody to start it, betting closes by itself. Fighters far apart are brought to the arena and sent back. */
    @GameTest(template = "empty", batch = "duel_event_3", timeoutTicks = 1700)
    public static void itStartsByItselfInTheArena(GameTestHelper h) {
        var bank = new HashMap<UUID, Long>();
        var a = rich(h, bank, 0);
        var b = rich(h, bank, 2);
        var far = a.position().add(60, 0, 0);
        b.teleportTo(far.x, far.y, far.z);
        staff(h, "duelevent start " + name(a) + " " + name(b));
        type(a, "duelevent accept");
        type(b, "duelevent decline");
        a.server.getCommands().performPrefixedCommand(a.createCommandSourceStack().withPermission(2), "fc quest place cup_arena 24");
        open(h, a, b);
        h.runAfterDelay(1100, () -> h.assertFalse(Duels.inDuel(a), "a minute to bet"));
        h.runAfterDelay(1240, () -> {
            h.assertTrue(Duels.inDuel(a) && Duels.inDuel(b) && a.distanceTo(b) < 20, "then they are brought together");
            staff(h, "duelevent void");
        });
        h.runAfterDelay(1400, () -> {
            staff(h, "fc quest unplace cup_arena");
            h.assertTrue(b.position().distanceTo(far) < 2, "and sent back, was " + b.position());
            h.succeed();
        });
    }
}
