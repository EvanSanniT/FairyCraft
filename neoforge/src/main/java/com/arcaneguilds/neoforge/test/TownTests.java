package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.quest.Festival;
import com.arcaneguilds.quest.QuestWorld;
import com.arcaneguilds.quest.Quests;
import com.arcaneguilds.quest.TownAttack;
import com.arcaneguilds.quest.TownLife;
import com.arcaneguilds.quest.Townsperson;
import com.arcaneguilds.quest.WorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;

/** The people, festivals and attacks of Fiore's towns. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class TownTests {
    private static final int R = 36;

    /** A paved square with a few houses, known as the given town. Each test has its own spot, and one batch each: only one thing goes on at a time. */
    private static BlockPos town(GameTestHelper h, String id, int x0) {
        var level = h.getLevel();
        var at = new BlockPos(x0, 81, 26008);
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) level.setBlock(at.offset(x, -1, z), Blocks.STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int cx = at.getX() - R >> 4; cx <= at.getX() + R >> 4; cx++) for (int cz = at.getZ() - R >> 4; cz <= at.getZ() + R >> 4; cz++) level.setChunkForced(cx, cz, true);
        for (int i = 0; i < 4; i++) for (var p : BlockPos.betweenClosed(at.offset(i < 2 ? -24 : 18, 0, i % 2 == 0 ? -24 : 18), at.offset(i < 2 ? -18 : 24, 6, i % 2 == 0 ? -18 : 24)))
            level.setBlock(p, Blocks.OAK_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
        int n = TownLife.streetsAt(level, id, at, new int[]{at.getX() - R, 70, at.getZ() - R, at.getX() + R, 110, at.getZ() + R});
        h.assertTrue(n > 2000, "the town has streets: " + n);
        return at;
    }

    private static ServerPlayer mage(GameTestHelper h, BlockPos at) {
        ServerPlayer p = MagicTrainingTests.survivalPlayer(h);
        p.teleportTo(h.getLevel(), at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        return p;
    }

    private static List<Townsperson> people(ServerLevel level, BlockPos at) {
        return level.getEntitiesOfClass(Townsperson.class, new AABB(at).inflate(R + 4));
    }

    private static int food(ServerPlayer p) {
        int n = 0;
        for (var s : p.getInventory().items) if (s.has(net.minecraft.core.component.DataComponents.FOOD)) n += s.getCount();
        return n;
    }

    @GameTest(template = "empty", batch = "town_people", timeoutTicks = 400)
    public static void townsHavePeopleWhoAnswer(GameTestHelper h) {
        var level = h.getLevel();
        var at = town(h, "clover_valley", 43000);
        var p = mage(h, at);
        h.runAfterDelay(200, () -> {
            var people = people(level, at);
            h.assertTrue(people.size() >= 4 && people.size() <= 26, "people are out: " + people.size());
            var who = people.getFirst();
            who.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(!who.says().isEmpty(), "they answer");
            who.hurt(p.damageSources().playerAttack(p), 1000);
            h.assertTrue(who.isAlive() && who.getHealth() == who.getMaxHealth(), "nobody can hurt them");
            h.assertTrue(TownLife.refusal(p) != null, "/town has nowhere to go");
            p.teleportTo(level, at.getX() + 400, at.getY(), at.getZ(), 0, 0);
        });
        h.runAfterDelay(250, () -> {
            h.assertTrue(TownLife.peopleIn("clover_valley") == 0, "they go home when nobody is near");
            TownLife.forget(level.getServer(), "clover_valley");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "town_festival", timeoutTicks = 500)
    public static void aFestivalFeedsAndPaysAndLeavesNothing(GameTestHelper h) {
        var level = h.getLevel();
        var at = town(h, "akane_resort", 43200);
        var before = new HashMap<BlockPos, BlockState>();
        for (var b : BlockPos.betweenClosed(at.offset(-R, -1, -R), at.offset(R, 9, R))) before.put(b.immutable(), level.getBlockState(b));
        var p = mage(h, at.offset(6, 0, 0));
        h.assertTrue(TownLife.start(level.getServer(), "akane_resort", false), "it starts");
        h.assertFalse(TownLife.start(level.getServer(), "akane_resort", true), "one thing at a time");
        long[] pay = new long[2];
        h.runAfterDelay(60, () -> {
            h.assertTrue(Festival.things() > 80, "it is decorated: " + Festival.things());
            var people = people(level, at);
            h.assertTrue(people.stream().filter(w -> w.mood() == Townsperson.Mood.DANCE).count() >= 8, "people dance");
            for (int twice = 0; twice < 2; twice++) for (var w : people) w.interact(p, InteractionHand.MAIN_HAND);
            h.assertTrue(food(p) >= 2 && food(p) <= 8, "each stall feeds a player once: " + food(p));
            pay[0] = Jewels.balance(p);
            h.assertTrue(Festival.wishesLeft(p).size() == 8, "eight wish lanterns: " + Festival.wishesLeft(p).size());
        });
        for (int i = 0; i < 8; i++) h.runAfterDelay(62 + 12 * i, () -> {
            var next = Festival.wishesLeft(p).getFirst();
            p.teleportTo(level, next.getX() + .5, next.getY(), next.getZ() + .5, 0, 0);
        });
        h.runAfterDelay(165, () -> {
            h.assertTrue(Festival.wishesLeft(p).isEmpty(), "all found");
            pay[1] = Jewels.balance(p);
            h.assertTrue(pay[1] > pay[0], "the lanterns pay");
            var g = Festival.gallery();
            p.teleportTo(level, g.getX() + .5, g.getY(), g.getZ() + .5, 0, 0);
        });
        for (int i = 0; i < 6; i++) h.runAfterDelay(190 + 22 * i, () -> {
            for (var o : Festival.ogresOut()) o.hurt(p.damageSources().playerAttack(p), 1);
        });
        h.runAfterDelay(325, () -> {
            h.assertTrue(Jewels.balance(p) > pay[1], "the gallery pays");
            TownLife.stop(level.getServer());
        });
        h.runAfterDelay(328, () -> {
            h.assertTrue(level.getEntitiesOfClass(Display.class, new AABB(at).inflate(R + 10)).isEmpty(), "nothing is left");
            for (var e : before.entrySet()) h.assertTrue(level.getBlockState(e.getKey()) == e.getValue(), "no block changed");
            TownLife.forget(level.getServer(), "akane_resort");
            p.discard();
            h.succeed();
        });
    }

    /** One bought in the gem shop: its games pay nothing, and the gems come back if it is cut short. */
    @GameTest(template = "empty", batch = "town_bought_festival", timeoutTicks = 400)
    public static void aBoughtFestivalPaysNothingAndIsRefundedIfCutShort(GameTestHelper h) {
        var level = h.getLevel();
        var server = level.getServer();
        var at = town(h, "akane_resort", 43600);
        var p = mage(h, at.offset(6, 0, 0));
        com.arcaneguilds.gem.Gems.give(server, p.getUUID(), 1200, "", "test");
        com.arcaneguilds.gem.Gems.act(p, "buy|festival|1200");
        h.assertTrue(com.arcaneguilds.gem.Gems.balance(server, p.getUUID()) == 700, "paid once it starts");
        com.arcaneguilds.gem.Gems.act(p, "buy|festival|700");
        h.assertTrue(com.arcaneguilds.gem.Gems.balance(server, p.getUUID()) == 700, "not a second one now");
        long[] jewel = {0};
        h.runAfterDelay(60, () -> {
            jewel[0] = Jewels.balance(p);
            h.assertTrue(Festival.wishesLeft(p).size() == 8, "a whole festival: " + Festival.wishesLeft(p).size());
        });
        for (int i = 0; i < 8; i++) h.runAfterDelay(62 + 12 * i, () -> {
            var next = Festival.wishesLeft(p).getFirst();
            p.teleportTo(level, next.getX() + .5, next.getY(), next.getZ() + .5, 0, 0);
        });
        h.runAfterDelay(165, () -> {
            h.assertTrue(Festival.wishesLeft(p).isEmpty() && Jewels.balance(p) == jewel[0], "all found, for fun");
            TownLife.stop(server);
            h.assertTrue(com.arcaneguilds.gem.Gems.balance(server, p.getUUID()) == 1200, "cut short: the gems are back");
            com.arcaneguilds.gem.Gems.act(p, "buy|festival|1200");
            h.assertTrue(com.arcaneguilds.gem.Gems.balance(server, p.getUUID()) == 700, "and so is the turn");
            TownLife.stop(server);
            TownLife.forget(server, "akane_resort");
            p.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "town_attack", timeoutTicks = 900)
    public static void aTownIsSavedByThoseWhoFight(GameTestHelper h) {
        var level = h.getLevel();
        var at = town(h, "oshibana_station", 43400);
        h.assertTrue(TownLife.start(level.getServer(), "oshibana_station", true), "it starts");
        int[] seen = {0};
        ServerPlayer[] who = {null};
        h.runAfterDelay(30, () -> {
            h.assertTrue(TownAttack.raiders().isEmpty(), "it waits for the first mage");
            who[0] = mage(h, at);
            who[0].setInvulnerable(true);
        });
        for (int i = 0; i < 40; i++) h.runAfterDelay(45 + 10 * i, () -> {
            for (var m : TownAttack.raiders()) {
                if (!m.isAlive()) continue;
                seen[0]++;
                m.hurt(who[0].damageSources().playerAttack(who[0]), 5);
                m.kill();
            }
        });
        h.runAfterDelay(460, () -> {
            h.assertTrue(seen[0] >= 16, "four waves and a captain came: " + seen[0]);
            h.assertTrue(TownAttack.raiders().isEmpty() && Quests.flag(who[0], "title:Defender of Oshibana"), "the town is saved, and says who did it");
            h.assertTrue(people(level, at).stream().anyMatch(w -> w.mood() == Townsperson.Mood.DANCE), "people come out to cheer");
            TownLife.forget(level.getServer(), "oshibana_station");
            who[0].discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = "town_lost", timeoutTicks = 900)
    public static void raidersNobodyFightsTakeTheSquare(GameTestHelper h) {
        var level = h.getLevel();
        var at = town(h, "sun_village", 43600);
        var p = mage(h, at.offset(2, 0, 2));
        h.assertTrue(TownLife.start(level.getServer(), "sun_village", true), "it starts");
        h.runAfterDelay(40, () -> {
            h.assertTrue(!TownAttack.raiders().isEmpty(), "raiders come: they were met at once");
            p.teleportTo(level, at.getX() + 80, at.getY() + 30, at.getZ(), 0, 0);    // still in reach of the town, but out of theirs
            p.setNoGravity(true);
            p.setInvulnerable(true);
            for (var m : TownAttack.raiders()) m.setTarget(null);
        });
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() > 60 && TownAttack.hope() < 99, "the town's hope goes down: " + TownAttack.hope());
            TownLife.forget(level.getServer(), "sun_village");
            h.assertTrue(TownAttack.raiders().isEmpty(), "and the raiders leave when it ends");
            p.discard();
        });
    }

    @GameTest(template = "empty", batch = "town_calm")
    public static void theCityAndItsVillageStayCalm(GameTestHelper h) {
        var level = h.getLevel();
        h.assertFalse(TownLife.towns().contains("city"), "the city people join in is no town for this");
        h.assertFalse(TownLife.start(level.getServer(), "quest_village", true), "nobody attacks the Quest Village");
        QuestWorld.hub(true);
        try {
            h.assertTrue(QuestWorld.calm(level, new BlockPos(0, 64, 0)) && QuestWorld.calm(level, new BlockPos(200, 64, -150)), "the city is calm");
            h.assertFalse(QuestWorld.calm(level, new BlockPos(700, 64, 0)), "the country isn't");
            var p = mage(h, new BlockPos(20, 64, 20));
            h.assertFalse(WorldEvents.start(level.getServer(), WorldEvents.Kind.DARK_GUILD_RAID, p), "no world event starts at the spawn");
            p.discard();
        } finally {
            QuestWorld.hub(false);
        }
        h.succeed();
    }
}
