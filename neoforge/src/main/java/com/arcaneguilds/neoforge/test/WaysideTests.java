package com.arcaneguilds.neoforge.test;

import com.arcaneguilds.quest.Wayfarer;
import com.arcaneguilds.quest.Waysides;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The places beside Fiore's roads and the people at them. */
@GameTestHolder("arcaneguilds")
@PrefixGameTestTemplate(false)
public class WaysideTests {
    private static BlockPos floor(ServerLevel level, int x0, int z0) {
        for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) for (int y = 58; y <= 60; y++)
            level.setBlock(new BlockPos(x0 + x, y, z0 + z), y == 60 ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
        return new BlockPos(x0, 61, z0);
    }

    private static Wayfarer who(ServerLevel level, BlockPos at, String role) {
        return level.getEntitiesOfClass(Wayfarer.class, new AABB(at).inflate(16), w -> w.role().equals(role)).stream().findFirst().orElse(null);
    }

    @GameTest(template = "empty", batch = "waysides")
    public static void everyPlaceStandsWhicheverWayItLooks(GameTestHelper h) {
        var level = h.getLevel();
        String[] biomes = {"hakobe_snowfields", "desierto", "crocus_fields", "tenrou_jungle"};
        for (var kind : Waysides.Kind.values()) for (int turn = 0; turn < 4; turn++) {
            var at = floor(level, 43000 + 60 * kind.ordinal(), 24008 + 60 * turn);
            h.assertTrue(Waysides.build(level, at, kind, biomes[turn], Blocks.GRASS_BLOCK.defaultBlockState(), turn, RandomSource.create(turn)), kind + " is built");
            var role = switch (kind) {
                case FARM -> "farmer";
                case INN -> "innkeeper";
                case CARAVAN -> "peddler";
                case WRECK -> "stranded";
                case SHRINE -> null;
            };
            var w = role == null ? null : who(level, at, role);
            h.assertTrue(role == null || w != null && level.noCollision(w) && level.canSeeSky(w.blockPosition().above(4)) | kind != Waysides.Kind.FARM, kind + " has its " + role + ", with room to stand");
            if (kind == Waysides.Kind.SHRINE) {
                BlockPos bell = null;
                for (var p : BlockPos.betweenClosed(at.offset(-7, 0, -7), at.offset(7, 6, 7))) if (level.getBlockState(p).is(Blocks.BELL)) bell = p.immutable();
                h.assertTrue(bell != null && level.getBlockState(bell.below()).is(Blocks.WAXED_CHISELED_COPPER), "the shrine has its bell");
                var p = MagicTrainingTests.survivalPlayer(h);
                h.assertTrue(Waysides.ring(p, bell), "it answers the first ring");
                h.assertTrue(!Waysides.ring(p, bell), "and no second one that day");
                p.discard();
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wayside_people")
    public static void peopleGiveOnceADay(GameTestHelper h) {
        var level = h.getLevel();
        var at = floor(level, 43600, 24008);
        Waysides.build(level, at, Waysides.Kind.FARM, "clover_hills", Blocks.GRASS_BLOCK.defaultBlockState(), 0, RandomSource.create(1));
        var p = MagicTrainingTests.survivalPlayer(h);
        var farmer = who(level, at, "farmer");
        p.teleportTo(level, farmer.getX() + 1, farmer.getY(), farmer.getZ(), 0, 0);
        farmer.interact(p, InteractionHand.MAIN_HAND);
        int first = p.getInventory().items.stream().mapToInt(s -> s.getCount()).sum();
        h.assertTrue(first > 0, "the farmer shares something");
        farmer.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getInventory().items.stream().mapToInt(s -> s.getCount()).sum() == first, "once a day");

        var inn = floor(level, 43660, 24008);
        Waysides.build(level, inn, Waysides.Kind.INN, "clover_hills", Blocks.GRASS_BLOCK.defaultBlockState(), 0, RandomSource.create(1));
        p.setHealth(1);
        who(level, inn, "innkeeper").interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getHealth() == p.getMaxHealth(), "a meal at the inn heals");
        var saved = new net.minecraft.nbt.CompoundTag();
        who(level, inn, "innkeeper").save(saved);
        h.assertTrue(saved.getString("role").equals("innkeeper"), "they are saved with the land");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "wayside_robbers", timeoutTicks = 600)
    public static void aRobbedTravellerThanksWhoeverBeatsTheRobbers(GameTestHelper h) {
        var level = h.getLevel();
        var land = net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(new BlockPos(43720, 0, 24008)), 3).toList();
        land.forEach(c -> level.setChunkForced(c.x, c.z, true));             // people of land that is put away are gone
        // Robbers who arrive on land that is still loading can't be found yet.
        h.startSequence().thenWaitUntil(() -> h.assertTrue(land.stream().allMatch(c -> level.areEntitiesLoaded(c.toLong())
                && level.isPositionEntityTicking(c.getWorldPosition())), "the land is loaded")).thenExecute(() -> {
            var at = floor(level, 43720, 24008);
            Waysides.build(level, at, Waysides.Kind.WRECK, "clover_hills", Blocks.GRASS_BLOCK.defaultBlockState(), 0, RandomSource.create(1));
            var p = MagicTrainingTests.survivalPlayer(h);
            var w = who(level, at, "stranded");
            p.teleportTo(level, w.getX() + 1, w.getY(), w.getZ(), 0, 0);
            w.interact(p, InteractionHand.MAIN_HAND);
            var robbers = level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(40, 12, 40));
            h.assertTrue(robbers.size() == 4, "four robbers come: " + robbers.size());
            h.assertTrue(p.getInventory().isEmpty(), "no thanks yet");
            robbers.forEach(m -> m.discard());
            h.runAfterDelay(30, () -> {
                h.assertTrue(!p.getInventory().isEmpty(), "thanks for the rescue");
                w.interact(p, InteractionHand.MAIN_HAND);
                h.assertTrue(level.getEntitiesOfClass(Monster.class, new AABB(at).inflate(40, 12, 40)).isEmpty(), "and no second fight that day");
                p.discard();
                land.forEach(c -> level.setChunkForced(c.x, c.z, false));
                h.succeed();
            });
        });
    }
}
