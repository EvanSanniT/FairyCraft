package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.DuelChampions;
import com.arcaneguilds.land.DuelEvents;
import com.arcaneguilds.land.DuelRules;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.magic.EvenLevel;
import com.arcaneguilds.magic.FairDuel;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.progress.Progression;
import com.arcaneguilds.magic.progress.Stat;

import dev.architectury.event.events.common.ChatEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/** The duel event's sign-up sheet: random pairs, a lent even level, and a closed arena that leaves the map as it was. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class DuelSignUpTests {
    private static final int R = 8, SETUP = 120 * 20;

    private static void staff(GameTestHelper h, String cmd) {
        var s = h.getLevel().getServer();
        s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), cmd);
    }

    private static void chat(ServerPlayer p, String line) {
        ChatEvent.RECEIVED.invoker().received(p, Component.literal(line));
    }

    private static ServerPlayer mage(GameTestHelper h, BlockPos at, int level, int prestige) {
        var p = MagicTrainingTests.survivalPlayer(h);
        PlayerStore.INSTANCE.magic(p).rebind(School.FIRE);
        Progression.setPrestige(p, prestige);
        Progression.setLevel(p, level);
        p.teleportTo(h.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        return p;
    }

    private static int level(ServerPlayer p) {
        return PlayerStore.INSTANCE.magic(p).level();
    }

    private static int prestige(ServerPlayer p) {
        return PlayerStore.INSTANCE.magic(p).prestige();
    }

    /** A floor in the sky with a gate, a locker room and an outer doorway on its east and west side. */
    private static BlockPos arena(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos mid = h.absolutePos(new BlockPos(1, 90, 1));
        for (int x = -26; x <= 26; x++)
            for (int z = -26; z <= 26; z++) {
                int out = Math.abs(x);
                l.setBlock(mid.offset(x, -1, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (out <= R || out > R + 14 || Math.abs(z) > 5) continue;
                boolean room = out >= R + 5 && out <= R + 11;
                for (int y = 0; y < 5; y++)
                    if (Math.abs(z) > (room ? 4 : 1) || y >= (room ? 4 : 3))
                        l.setBlock(mid.offset(x, y, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        l.setBlock(mid.offset(R + 12, 2, 0), Blocks.LIGHT.defaultBlockState(), Block.UPDATE_CLIENTS);
        var p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(l, mid.getX() + .5, mid.getY(), mid.getZ() + .5, 0, 0);
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2), "fc quest place cup_arena " + R);
        p.server.getPlayerList().remove(p);
        return mid;
    }

    private static void clean(GameTestHelper h, BlockPos mid) {
        staff(h, "fc quest unplace cup_arena");
        for (BlockPos at : BlockPos.betweenClosed(mid.offset(-26, -1, -26), mid.offset(26, 5, 26)))
            h.getLevel().setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }

    @GameTest(template = "empty", batch = "duel_sign_up_1", timeoutTicks = 3200)
    public static void threeNamesMakeOneRoundInTheClosedArena(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos mid = arena(h);
        var all = List.of(mage(h, mid.offset(0, 0, 14), 5, 0), mage(h, mid.offset(1, 0, 14), 60, 4), mage(h, mid.offset(2, 0, 14), 90, 1));
        int[] levels = {5, 60, 90}, prestiges = {0, 4, 1};
        chat(all.get(0), "event join");
        staff(h, "duelround 1");
        h.assertFalse(DuelEvents.settingUp(all.get(0)), "nothing happens without a sheet");
        staff(h, "duelevent signup");
        chat(all.get(0), "event join");
        chat(all.get(0), "event join");
        staff(h, "duelround 1");
        h.assertFalse(EvenLevel.lent(all.get(0)), "one name is no round, even typed twice");
        chat(all.get(1), "Event Join!");
        chat(all.get(2), "event join");
        staff(h, "duelround 2");
        h.assertFalse(all.stream().anyMatch(DuelEvents::settingUp), "rounds go in order");
        staff(h, "duelround 1");
        var two = all.stream().filter(DuelEvents::settingUp).toList();
        h.assertTrue(two.size() == 2, "two are drawn, was " + two.size());
        ServerPlayer a = two.get(0), b = two.get(1);
        ServerPlayer odd = all.stream().filter(p -> !two.contains(p)).findFirst().orElseThrow();
        for (ServerPlayer p : two) {
            h.assertTrue(level(p) == 100 && prestige(p) == 2, "Prestige II, rank S, was " + prestige(p) + "/" + level(p));
            h.assertTrue(LoadoutRules.canSwap(p) && LoadoutRules.slots(PlayerStore.INSTANCE.magic(p)) == 4, "four moves, changed anywhere");
        }
        for (Stat s : Stat.values())
            h.assertTrue(PlayerStore.INSTANCE.magic(a).stat(s) == PlayerStore.INSTANCE.magic(b).stat(s), "even " + s);
        h.assertTrue(a.getMaxHealth() == b.getMaxHealth() && PlayerStore.INSTANCE.magic(a).maxMana() == PlayerStore.INSTANCE.magic(b).maxMana(),
                "the same health and Mana");
        h.assertTrue(!EvenLevel.lent(odd) && !LoadoutRules.canSwap(odd), "the third is left alone");
        h.assertFalse(Land.pvp(a, odd) || Progression.prestigeUp(a), "a lent level can't be used on others or cashed in");
        staff(h, "duelevent fight");
        Vec3 home = a.position();
        h.runAfterDelay(SETUP - 60, () -> h.assertFalse(Duels.inDuel(a), "two full minutes to set up"));
        h.runAfterDelay(SETUP + 40, () -> {
            h.assertTrue(Duels.inDuel(a) && Duels.fairTerms(a, b).equals(new FairDuel.Terms(100, 2)), "the round starts by itself");
            for (ServerPlayer p : two) h.assertTrue(p.position().distanceTo(mid.getBottomCenter().add(p.getX() < mid.getX() ? -R - 8 : R + 8, 0, 0)) < 1,
                    "each in a locker room, was " + p.position());
            h.assertTrue(a.distanceTo(b) > 2 * R, "one on each side");
            for (int side : new int[] {-1, 1}) for (int z = -1; z <= 1; z++) for (int y = 0; y < 3; y++)
                h.assertTrue(l.getBlockState(mid.offset(side * (R + 12), y, z)).is(Blocks.IRON_BARS), "bars behind them");
            h.assertTrue(l.getBlockState(mid.offset(R + 3, 0, 0)).isAir(), "the way into the arena is open");
            h.assertTrue(l.getBlockState(mid.above(20)).is(Blocks.BARRIER) && l.getBlockState(mid.offset(R, 12, 0)).is(Blocks.BARRIER), "a roof over it");
            odd.teleportTo(mid.getX() + .5, mid.getY(), mid.getZ() + 2.5);
        });
        h.runAfterDelay(SETUP + 55, () -> h.assertTrue(odd.position().distanceTo(mid.getBottomCenter()) > R + 5, "anyone else is put out, was " + odd.position()));
        h.runAfterDelay(SETUP + 60 + DuelRules.COUNTDOWN_SECONDS * 20, () -> {
            h.assertTrue(Duels.state(a, b) == 1, "fighting");
            Progression.addXp(a, 10);
            h.assertTrue(Duels.intercept(b, b.damageSources().playerAttack(a)), "b is beaten");
            h.assertTrue(DuelChampions.wins(l.getServer(), a.getUUID()) == 1 && DuelChampions.wins(l.getServer(), b.getUUID()) == 0,
                    "the round counts for the month's Champion");
            for (int i = 0; i < 3; i++) h.assertTrue(level(all.get(i)) == levels[i] && prestige(all.get(i)) == prestiges[i],
                    "their own level is back, was " + prestige(all.get(i)) + "/" + level(all.get(i)));
            staff(h, "duelround 2");
            h.assertFalse(all.stream().anyMatch(EvenLevel::lent), "one name is left over, so the event is over");
            chat(a, "event join");
            staff(h, "duelround 1");
            h.assertFalse(DuelEvents.settingUp(odd), "and the sheet is closed");
        });
        h.runAfterDelay(SETUP + 60 + DuelRules.COUNTDOWN_SECONDS * 20 + 110, () -> {
            h.assertTrue(a.position().distanceTo(home) < 2, "sent back, was " + a.position());
            h.assertTrue(l.getBlockState(mid.above(20)).isAir() && l.getBlockState(mid.offset(-R - 12, 0, 0)).isAir()
                    && l.getBlockState(mid.offset(R + 12, 2, 0)).is(Blocks.LIGHT), "the map is as it was");
            clean(h, mid);
            h.succeed();
        });
    }

    /** Backing out, logging out, a void and a crash all give the lent level back, stats and moves included. */
    @GameTest(template = "empty", batch = "duel_sign_up_2", timeoutTicks = 200)
    public static void theLentLevelAlwaysComesBack(GameTestHelper h) {
        BlockPos mid = arena(h);
        var a = mage(h, mid.offset(0, 0, 14), 30, 3);
        var b = mage(h, mid.offset(2, 0, 14), 7, 0);
        var da = PlayerStore.INSTANCE.magic(a);
        var points = Stat.values()[0];
        da.setStat(points, da.stat(points) + 3);
        da.setManualStats(true, 11);
        int had = da.stat(points);
        long xp = da.xp();
        var moves = da.loadout();
        Runnable draw = () -> {
            for (var p : List.of(a, b)) chat(p, "event join");
            staff(h, "duelround 1");
            h.assertTrue(EvenLevel.lent(a) && EvenLevel.lent(b) && !da.isManualStats(), "drawn and evened out");
        };
        Runnable back = () -> {
            h.assertTrue(!EvenLevel.lent(a) && !EvenLevel.lent(b) && level(a) == 30 && prestige(a) == 3 && level(b) == 7, "levels are back");
            h.assertTrue(da.xp() == xp && da.isManualStats() && da.unspentPoints() == 11 && da.stat(points) == had, "and own stat points and XP");
            h.assertTrue(da.loadout().equals(moves), "and moves");
        };
        staff(h, "duelevent signup");
        draw.run();
        da.setLoadout(da.loadout().withSlots(List.of("arcaneguilds:other")));
        b.server.getCommands().performPrefixedCommand(b.createCommandSourceStack().withPermission(0), "duelevent decline");
        back.run();
        draw.run();
        staff(h, "duelevent void");
        back.run();
        draw.run();
        DuelEvents.stopping(a.server);
        back.run();
        EvenLevel.lend(a, new FairDuel.Terms(100, 2));       // as the save holds it after a crash
        Progression.addXp(a, 1);
        h.assertTrue(level(a) == 100, "lent");
        dev.architectury.event.events.common.PlayerEvent.PLAYER_JOIN.invoker().join(a);
        h.assertTrue(level(a) == 30 && da.xp() == xp + 1, "given back at login, with the XP earned meanwhile, was " + (da.xp() - xp));
        staff(h, "duelevent signup");
        for (var p : List.of(a, b)) chat(p, "event join");
        staff(h, "duelround 1");
        a.server.getPlayerList().remove(b);
        h.assertTrue(level(b) == 7 && level(a) == 30, "a log-out gives both back");
        staff(h, "duelevent void");
        clean(h, mid);
        h.succeed();
    }
}
