package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** A bandits' camp in the wilds: tents round a fire, a lookout, stolen goods, and the bandits. In a dark mages' biome some of them are mages. */
final class WildCamp {
    private WildCamp() {}

    private static final Block[] CLOTH = {Blocks.RED_WOOL, Blocks.BROWN_WOOL, Blocks.GREEN_WOOL, Blocks.GRAY_WOOL, Blocks.ORANGE_WOOL};

    /** Pitches one in the middle of a chunk, if the ground there is level. */
    static boolean pitch(WorldGenLevel level, ChunkPos c, WildLands.Country country, WildLandmark.@Nullable Footprint foot, RandomSource r) {
        var at = ground(level, c.getMiddleBlockPosition(0));
        if (foot != null && foot.near(at.getX(), at.getZ(), 20) || !WildProps.level(level, at, 5, 1) || !WildProps.level(level, at, 9, 2)) return false;
        // The ground: trodden, level, and with nothing growing on it.
        for (int dx = -11; dx <= 11; dx++)
            for (int dz = -11; dz <= 11; dz++) {
                double d = Math.hypot(dx, dz) + r.nextDouble();
                if (d > 11.5) continue;
                for (int y = 0; y < 8; y++) set(level, at.offset(dx, y, dz), Blocks.AIR.defaultBlockState());
                for (int y = -3; y < 0; y++) set(level, at.offset(dx, y, dz), y < -1 ? country.soil() : d < 6 || r.nextInt(3) == 0 ? Blocks.COARSE_DIRT.defaultBlockState() : country.ground()[0]);
            }
        put(level, at, Blocks.CAMPFIRE.defaultBlockState());
        for (var d : Direction.Plane.HORIZONTAL) if (r.nextInt(4) > 0) put(level, at.relative(d, 3).relative(d.getClockWise(), r.nextInt(2)), Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, d.getClockWise().getAxis()));
        // Three tents and, on the fourth side, a lookout.
        int turn = r.nextInt(4);
        var cloth = CLOTH[r.nextInt(CLOTH.length)];
        for (int i = 0; i < 3; i++) tent(level, at, Direction.from2DDataValue(turn + i), i == 1 ? cloth : Blocks.WHITE_WOOL, i == 1, r);
        lookout(level, at.relative(Direction.from2DDataValue(turn + 3), 8), cloth);
        // Stolen goods.
        var goods = at.offset(6, 0, 6);
        put(level, goods, Blocks.BARREL.defaultBlockState());
        put(level, goods.above(), Blocks.BARREL.defaultBlockState());
        put(level, goods.east(), Blocks.HAY_BLOCK.defaultBlockState());
        put(level, goods.south(), Blocks.BARREL.defaultBlockState());
        put(level, at.offset(-6, 0, 6), Blocks.HAY_BLOCK.defaultBlockState());
        put(level, at.offset(-6, 0, -6), Blocks.TARGET.defaultBlockState());
        put(level, at.offset(6, 0, -6), Blocks.SPRUCE_FENCE.defaultBlockState());
        put(level, at.offset(6, 1, -6), Blocks.LANTERN.defaultBlockState());

        int mages = country.name().equals("ashen_wastes") || country.name().equals("moonlit_glade") || country.name().equals("worth_woodsea") ? 2 : r.nextInt(4) == 0 ? 1 : 0;
        for (int i = 0, n = 4 + r.nextInt(3); i < n; i++) {
            double a = Math.PI * 2 * i / n + .4;
            var spot = at.offset((int) Math.round(Math.cos(a) * 4), 0, (int) Math.round(Math.sin(a) * 4));
            guard(level, i < mages ? WildMobs.DARK_MAGE.get() : WildMobs.BANDIT.get(), spot, i == n - 1, r);
        }
        return true;
    }

    private static void guard(WorldGenLevel level, EntityType<? extends Monster> type, BlockPos at, boolean chief, RandomSource r) {
        if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above())) return;
        var e = type.create(level.getLevel());
        if (e == null) return;
        e.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, r.nextInt(360), 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        if (chief && e instanceof WildBandit b) {
            b.become(WildBandit.Role.BRUTE);
            WildSize.set(b, 1.25);                                          // a head taller than the rest
        }
        e.restrictTo(at, 24);
        e.setPersistenceRequired();
        level.addFreshEntityWithPassengers(e);
    }

    /** One that keeps watch at a ruin. */
    static void guard(WorldGenLevel level, EntityType<?> type, BlockPos at, RandomSource r) {
        if (!level.isEmptyBlock(at) || !level.isEmptyBlock(at.above()) || !(type.create(level.getLevel()) instanceof Monster e)) return;
        e.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, r.nextInt(360), 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        e.restrictTo(at, 16);
        e.setPersistenceRequired();
        level.addFreshEntityWithPassengers(e);
    }

    /** A ridge tent of wool that opens towards the fire, two bedrolls wide. The chief's holds the chest. */
    private static void tent(WorldGenLevel level, BlockPos fire, Direction way, Block cloth, boolean chest, RandomSource r) {
        var side = way.getClockWise();
        var wool = cloth.defaultBlockState();
        for (int in = 5; in <= 10; in++)
            for (int s = -3; s <= 3; s++) {
                var p = fire.relative(way, in).relative(side, s);
                int high = 4 - Math.abs(s);                                 // 1 at the hem, 4 at the ridge
                if (Math.abs(s) == 3) put(level, p, wool);
                else {
                    put(level, p.above(high - 1), wool);
                    if (s == 0) put(level, p.above(high), wool);
                    if (Math.abs(s) == 2) put(level, p, wool);
                    if (in == 10) for (int y = 0; y < high; y++) put(level, p.above(y), wool);
                }
            }
        for (int y = 0; y < 3; y++) put(level, fire.relative(way, 5).above(y), Blocks.SPRUCE_FENCE.defaultBlockState());      // the pole
        for (int s = -1; s <= 1; s += 2) for (int in = 7; in <= 8; in++) put(level, fire.relative(way, in).relative(side, s), s < 0 ? Blocks.BROWN_CARPET.defaultBlockState() : Blocks.GRAY_CARPET.defaultBlockState());
        if (chest) {
            var p = fire.relative(way, 9);
            put(level, p, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, way.getOpposite()));
            RandomizableContainer.setBlockEntityLootTable(level, r, p, FindChests.RUIN);
        } else put(level, fire.relative(way, 9), Blocks.BARREL.defaultBlockState());
        put(level, fire.relative(way, 7).above(2), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    /** A platform on four legs with a rail and a cloth roof, and a ladder up through a trapdoor. */
    private static void lookout(WorldGenLevel level, BlockPos at, Block cloth) {
        for (int dx = -1; dx <= 1; dx += 2) for (int dz = -1; dz <= 1; dz += 2) for (int y = -2; y < 5; y++) put(level, at.offset(dx, y, dz), Blocks.SPRUCE_LOG.defaultBlockState());
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                put(level, at.offset(dx, 5, dz), Blocks.SPRUCE_PLANKS.defaultBlockState());
                put(level, at.offset(dx, 9, dz), cloth.defaultBlockState());
                if (Math.max(Math.abs(dx), Math.abs(dz)) < 2) put(level, at.offset(dx, 10, dz), cloth.defaultBlockState());
                else for (int y = 6; y < (Math.abs(dx) == 2 && Math.abs(dz) == 2 ? 9 : 7); y++) if (dx != -1 || dz != -2) rail(level, at.offset(dx, y, dz));
            }
        for (int y = 0; y < 5; y++) put(level, at.offset(-1, y, -2), Blocks.LADDER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        put(level, at.offset(-1, 5, -2), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
    }

    private static void rail(WorldGenLevel level, BlockPos p) {
        put(level, p, Blocks.SPRUCE_FENCE.defaultBlockState());
        level.getChunk(p).markPosForPostprocessing(p);                      // it joins its neighbours once they are all there
    }

    private static BlockPos ground(WorldGenLevel level, BlockPos p) {
        return level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, p);
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        if (QuestWorld.natural(level.getBlockState(p))) level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }
}
