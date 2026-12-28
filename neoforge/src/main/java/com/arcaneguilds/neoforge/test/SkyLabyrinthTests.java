package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.ArmourUpgrades.Family;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.quest.SkyLabyrinth;
import com.arcaneguilds.quest.SkyLabyrinthRules;
import com.arcaneguilds.quest.SkyLabyrinthRules.Room;
import com.arcaneguilds.quest.StoryBattleRules;
import com.arcaneguilds.quest.StoryBattles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Sky Labyrinth on a real server: its doors, every kind of room, going home, falling, and what a whole run earns. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public final class SkyLabyrinthTests {
    private SkyLabyrinthTests() {}

    private static ServerPlayer mage(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        level(p, 60);
        return p;
    }

    private static void level(ServerPlayer p, int level) {
        var m = PlayerStore.INSTANCE.magic(p);
        m.setProgress(level, 0, 0);
        PlayerStore.INSTANCE.setMagic(p, m);
    }

    private static int materials(ServerPlayer p) {
        int n = 0;
        for (var f : Family.values()) n += p.getInventory().countItem(f.basic());
        return n;
    }

    /** Puts {@code p} on a spot of the arena, and lets them stand there. */
    private static void put(ServerPlayer p, int slot, double x, double y, double z) {
        p.teleportTo(StoryBattleRules.originX(slot) + x + .5, StoryBattleRules.BASE_Y + y, z + .5);
        p.setOnGround(true);
    }

    /** Plays the room {@code p} is in for one tick, as a mage who knows how. */
    private static void play(ServerPlayer p, ServerLevel story, int slot, Room room) {
        switch (room) {
            case GUARDS, BEAST, KEEPER -> {
                for (var foe : story.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(StoryBattleRules.originX(slot) + 48, StoryBattleRules.BASE_Y + 20, 48)).inflate(60), Mob::isAlive)) {
                    foe.setHealth(.01f);
                    foe.invulnerableTime = 0;
                    foe.hurt(story.damageSources().playerAttack(p), 100000);
                }
            }
            case RACE -> put(p, slot, 80, 29, 20);
            case CLIMB -> put(p, slot, 82, 55, 48);
            case SECRET -> put(p, slot, 48, 21, 82);
            case FALLING -> {
                // onto any piece that is still there
                for (int i = 0; i < 361; i++) {
                    int x = 7 + i % 19, z = 39 + i / 19;
                    var state = story.getBlockState(new BlockPos(StoryBattleRules.originX(slot) + x, StoryBattleRules.BASE_Y + 30, z));
                    if (state.isAir() || state.is(net.minecraft.world.level.block.Blocks.ORANGE_CONCRETE)) continue;
                    put(p, slot, x, 31, z);
                    return;
                }
            }
            case RUNES -> {
                var left = SkyLabyrinth.runesLeft(p);
                if (!left.isEmpty() && p.tickCount % 2 == 0) put(p, slot, 48 + (left.getFirst() % 3 - 1) * 6, 21, 16 + (left.getFirst() / 3 - 1) * 6);
                else put(p, slot, 45, 21, 13);
            }
        }
    }

    @GameTest(template = "empty", batch = "sky_labyrinth", timeoutTicks = 12000)
    public static void itIsShutForBeginners(GameTestHelper h) {
        var p = Step43Tests.mage(h);
        level(p, SkyLabyrinthRules.LEVEL - 1);
        h.assertTrue(SkyLabyrinth.enter(p) < 0 && !SkyLabyrinth.open(p), "Not before Level " + SkyLabyrinthRules.LEVEL);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "sky_labyrinth", timeoutTicks = 12000)
    public static void aWholeRunThroughEveryRoom(GameTestHelper h) {
        var p = mage(h);
        int slot = SkyLabyrinth.enter(p);
        h.assertTrue(slot >= 0, "Let in");
        var story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        var order = new Room[] {Room.GUARDS, Room.RACE, Room.RUNES, Room.FALLING, Room.CLIMB, Room.SECRET, Room.BEAST, Room.KEEPER};
        double gravity = p.getAttributeValue(Attributes.GRAVITY);
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.pot(p).length > 0, "Not in the hall yet"))
                .thenExecute(() -> h.assertTrue(SkyLabyrinth.test(p, order[0], 1) && !SkyLabyrinth.magicSleeps(p), "Into the first room, with magic"))
                .thenWaitUntil(() -> {
                    p.setHealth(p.getMaxHealth());
                    int[] pot = SkyLabyrinth.pot(p);
                    var room = SkyLabyrinth.room(p);
                    if (pot.length > 0 && pot[0] < order.length) {
                        h.assertTrue(pot[0] == pot[1], "A room was lost: " + (pot[0] == 0 ? "?" : order[pot[0] - 1]));
                        if (room == null) SkyLabyrinth.test(p, order[pot[0]], 1);
                        else {
                            h.assertTrue(SkyLabyrinth.magicSleeps(p) == (room == Room.RACE || room == Room.RUNES || room == Room.FALLING || room == Room.CLIMB), "Magic in " + room);
                            h.assertTrue(p.getAttributeValue(Attributes.GRAVITY) < gravity == (room == Room.CLIMB), "Light only in the climb: " + room);
                            if (room == order[pot[0]]) play(p, story, slot, room);
                        }
                    }
                    h.assertTrue(Wardrobe.equip(p, "style_circle_maze"), "Not through yet: " + room);
                }).thenExecute(() -> {
                    h.assertTrue(Wardrobe.equip(p, "style_trail_clouds"), "Every room was beaten");
                    h.assertTrue(materials(p) >= 16, "Two behind each door and those of the pot: " + materials(p));
                    StoryBattles.end(h.getLevel().getServer(), slot);
                    h.assertFalse(StoryBattles.contains(p) || SkyLabyrinth.magicSleeps(p), "Home again");
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "sky_labyrinth", timeoutTicks = 12000)
    public static void aDoorTheWayHomeAndALostRoom(GameTestHelper h) {
        var p = mage(h);
        int slot = SkyLabyrinth.enter(p);
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.pot(p).length > 0, "Not in the hall yet"))
                .thenExecute(() -> put(p, slot, 48, 21, 38))
                .thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.room(p) != null, "The middle door leads somewhere"))
                .thenExecute(() -> SkyLabyrinth.test(p, Room.FALLING, 1))
                .thenExecuteAfter(60, () -> put(p, slot, 16, 20, 48))
                .thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.pot(p)[0] == 1 && SkyLabyrinth.pot(p)[1] == 0, "A fall loses the room and nothing else"))
                .thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.room(p) == null, "Back in the hall"))
                .thenExecute(() -> SkyLabyrinth.test(p, Room.SECRET, 1))
                .thenExecuteAfter(50, () -> put(p, slot, 48, 21, 82))
                .thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.pot(p)[1] == 1 && SkyLabyrinth.room(p) == null, "The treasure is in the pot"))
                .thenWaitUntil(() -> {
                    int points = SkyLabyrinth.pot(p)[2], parts = SkyLabyrinth.pot(p)[3];
                    put(p, slot, 48, 21, 58);
                    h.assertTrue(materials(p) == parts + SkyLabyrinthRules.materials(points), "Paid on the way home: " + materials(p) + " of " + parts + " and " + points);
                }).thenExecute(() -> {
                    h.assertFalse(Wardrobe.equip(p, "style_circle_maze"), "That was not the end of it");
                    StoryBattles.end(h.getLevel().getServer(), slot);
                }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "sky_labyrinth", timeoutTicks = 12000)
    public static void aBeatenMageKeepsHalf(GameTestHelper h) {
        var p = mage(h);
        int slot = SkyLabyrinth.enter(p);
        var story = h.getLevel().getServer().getLevel(StoryBattles.LEVEL);
        h.startSequence().thenIdle(2).thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.pot(p).length > 0, "Not in the hall yet"))
                .thenExecute(() -> SkyLabyrinth.test(p, Room.SECRET, 3))
                .thenExecuteAfter(50, () -> put(p, slot, 48, 21, 82))
                .thenWaitUntil(() -> h.assertTrue(SkyLabyrinth.pot(p)[1] == 1 && SkyLabyrinth.room(p) == null, "The treasure is in the pot"))
                .thenExecute(() -> SkyLabyrinth.test(p, Room.CLIMB, 1))
                .thenExecuteAfter(5, () -> {
                    int[] pot = SkyLabyrinth.pot(p);
                    p.setHealth(0);
                    p.die(story.damageSources().generic());
                    h.assertTrue(p.isAlive() && !StoryBattles.contains(p), "They wake up outside");
                    h.assertTrue(materials(p) == pot[3] / 2 + SkyLabyrinthRules.materials(pot[2] / 2), "Half of " + pot[3] + " and " + pot[2] + ": " + materials(p));
                    h.assertTrue(Math.abs(p.getAttributeValue(Attributes.GRAVITY) - .08) < 1e-6, "As heavy as before");
                    StoryBattles.end(h.getLevel().getServer(), slot);
                }).thenSucceed();
    }
}
