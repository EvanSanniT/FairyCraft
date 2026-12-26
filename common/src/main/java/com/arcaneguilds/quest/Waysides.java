package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.land.Jewels;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What waits beside Fiore's {@link Roads}, and here and there in the wilds: farms, inns, travellers' camps, broken-down
 * carts and small shrines, each in the wood and stone of its country, with people ({@link Wayfarer}) who have something
 * for everyone once a day. A roadside shrine gives a short blessing, a little Jewel or a rest, and never Lost Magic:
 * that is only for the hidden heavenly shrines, which look quite different.
 */
public final class Waysides {
    private Waysides() {}

    public enum Kind {
        FARM(18, 13), INN(16, 12), CARAVAN(13, 10), SHRINE(10, 7), WRECK(7, 5);

        /** How far its middle is from the middle of the road, and how far it reaches. */
        final int off, reach;

        Kind(int off, int reach) {
            this.off = off;
            this.reach = reach;
        }

        /** What comes after what along a road. */
        static final Kind[] ORDER = {FARM, SHRINE, WRECK, CARAVAN, FARM, INN, SHRINE, CARAVAN, WRECK};
    }

    /** How likely a chunk of our biomes in the wilds, where there are no roads, tries for one. */
    private static final double ALONE = .004;
    /** Jewel comes from this many shrines a day at the most. */
    private static final int JEWEL_SHRINES = 5;

    /** What a country builds with. */
    private record Style(Block planks, Block log, Block stairs, Block slab, Block fence, Block gate, Block trap, Block door, Block wall, Block stone, Block stoneStairs, Block roof, Block roofSlab, Block cloth, Block crop, Block flower) {}

    private static Style style(String biome) {
        return switch (biome) {
            case "hakobe_snowfields" -> new Style(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_FENCE_GATE, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_DOOR, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.LIGHT_BLUE_WOOL, Blocks.BEETROOTS, Blocks.BLUE_ORCHID);
            case "desierto" -> new Style(Blocks.ACACIA_PLANKS, Blocks.STRIPPED_ACACIA_LOG, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.ACACIA_FENCE, Blocks.ACACIA_FENCE_GATE, Blocks.ACACIA_TRAPDOOR, Blocks.ACACIA_DOOR, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.WAXED_CUT_COPPER_STAIRS, Blocks.WAXED_CUT_COPPER_SLAB, Blocks.ORANGE_WOOL, Blocks.WHEAT, Blocks.ORANGE_TULIP);
            case "clover_canyonlands" -> new Style(Blocks.ACACIA_PLANKS, Blocks.ACACIA_LOG, Blocks.ACACIA_STAIRS, Blocks.ACACIA_SLAB, Blocks.ACACIA_FENCE, Blocks.ACACIA_FENCE_GATE, Blocks.ACACIA_TRAPDOOR, Blocks.ACACIA_DOOR, Blocks.WHITE_TERRACOTTA, Blocks.CUT_RED_SANDSTONE, Blocks.RED_SANDSTONE_STAIRS, Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_SLAB, Blocks.YELLOW_WOOL, Blocks.POTATOES, Blocks.POPPY);
            case "ashen_wastes" -> new Style(Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_FENCE_GATE, Blocks.DARK_OAK_TRAPDOOR, Blocks.DARK_OAK_DOOR, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.RED_WOOL, Blocks.POTATOES, Blocks.RED_TULIP);
            case "lacrima_vale", "moonlit_glade" -> new Style(Blocks.CHERRY_PLANKS, Blocks.DARK_OAK_LOG, Blocks.CHERRY_STAIRS, Blocks.CHERRY_SLAB, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_FENCE_GATE, Blocks.CHERRY_TRAPDOOR, Blocks.CHERRY_DOOR, Blocks.CALCITE, Blocks.TUFF_BRICKS, Blocks.TUFF_BRICK_STAIRS, Blocks.PRISMARINE_BRICK_STAIRS, Blocks.PRISMARINE_BRICK_SLAB, Blocks.PURPLE_WOOL, Blocks.CARROTS, Blocks.ALLIUM);
            case "crocus_fields" -> new Style(Blocks.BIRCH_PLANKS, Blocks.OAK_LOG, Blocks.BIRCH_STAIRS, Blocks.BIRCH_SLAB, Blocks.BIRCH_FENCE, Blocks.BIRCH_FENCE_GATE, Blocks.BIRCH_TRAPDOOR, Blocks.BIRCH_DOOR, Blocks.WHITE_TERRACOTTA, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.PINK_WOOL, Blocks.WHEAT, Blocks.PINK_TULIP);
            case "tenrou_jungle" -> new Style(Blocks.JUNGLE_PLANKS, Blocks.JUNGLE_LOG, Blocks.JUNGLE_STAIRS, Blocks.JUNGLE_SLAB, Blocks.JUNGLE_FENCE, Blocks.JUNGLE_FENCE_GATE, Blocks.JUNGLE_TRAPDOOR, Blocks.JUNGLE_DOOR, Blocks.BAMBOO_MOSAIC, Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.BAMBOO_STAIRS, Blocks.BAMBOO_SLAB, Blocks.LIME_WOOL, Blocks.CARROTS, Blocks.OXEYE_DAISY);
            case "worth_woodsea", "oshibana_woods" -> new Style(Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_FENCE_GATE, Blocks.SPRUCE_TRAPDOOR, Blocks.SPRUCE_DOOR, Blocks.PACKED_MUD, Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.GREEN_WOOL, Blocks.BEETROOTS, Blocks.LILY_OF_THE_VALLEY);
            default -> new Style(Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_FENCE, Blocks.OAK_FENCE_GATE, Blocks.OAK_TRAPDOOR, Blocks.OAK_DOOR, Blocks.WHITE_TERRACOTTA, Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.RED_WOOL, Blocks.WHEAT, Blocks.CORNFLOWER);
        };
    }

    /** Builds what belongs in a chunk, if the ground suits. */
    static boolean place(WorldGenLevel level, ChunkPos c, WildLands.Country country, WildLandmark.@Nullable Footprint foot, RandomSource r, boolean fiore) {
        if (fiore) {
            boolean any = false;
            for (var s : Roads.stops(c)) any |= at(level, new BlockPos(s.x(), 0, s.z()), s.kind(), country, foot, s.turn(), r);
            return any;
        }
        return r.nextDouble() < ALONE && at(level, c.getMiddleBlockPosition(0), Kind.values()[r.nextInt(Kind.values().length)], country, foot, r.nextInt(4), r);
    }

    /** Beside a road: where it was planned or a few steps on, wherever the ground is most even; on steep land something smaller. */
    private static boolean at(WorldGenLevel level, BlockPos spot, Kind kind, WildLands.Country country, WildLandmark.@Nullable Footprint foot, int turn, RandomSource r) {
        if (foot != null && foot.near(spot.getX(), spot.getZ(), kind.reach + 6) || WildLands.villageNear(level, new ChunkPos(spot))) return false;
        for (var k : kind.reach > Kind.CARAVAN.reach ? new Kind[]{kind, Kind.CARAVAN, Kind.SHRINE} : new Kind[]{kind, Kind.SHRINE, Kind.WRECK}) {
            BlockPos best = null;
            int most = k == Kind.WRECK ? 2 : STEEP, least = most + 1, x0 = spot.getX() & ~15, z0 = spot.getZ() & ~15;
            for (int dx = -12; dx <= 12; dx += 4) for (int dz = -12; dz <= 12; dz += 4) {
                int x = spot.getX() + dx, z = spot.getZ() + dz;
                if (x < x0 || x > x0 + 15 || z < z0 || z > z0 + 15 || (dx != 0 || dz != 0) && Roads.near(x + .5, z + .5, Math.min(16, k.reach + 3)) != null) continue;
                var land = even(level, x, z, k.reach - 1);
                if (land == null) continue;
                int steep = land.steep, score = steep * 4 + (Math.abs(dx) + Math.abs(dz)) / 8;
                if (steep <= most && score < least * 4) {
                    least = Math.max(1, steep);
                    best = new BlockPos(x, land.y, z);
                }
            }
            if (best != null) return build(level, best, k, country.name(), country.ground()[0], turn, r);
        }
        return false;
    }

    /** How far the ground may lie above or under a place's floor before it is dug away or filled up. */
    private static final int STEEP = 7;

    /** The middling height of some ground, and how far any of it is above or under that. */
    private record Even(int y, int steep) {}

    /** The ground about a spot; null over water. */
    private static @Nullable Even even(WorldGenLevel level, int x, int z, int reach) {
        var all = new int[25];
        for (int i = 0; i < 25; i++) {
            var g = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, new BlockPos(x + (i % 5 - 2) * reach / 2, 0, z + (i / 5 - 2) * reach / 2));
            if (!level.getFluidState(g).isEmpty()) return null;
            all[i] = g.getY();
        }
        java.util.Arrays.sort(all);
        return new Even(all[12], Math.max(all[23] - all[12], all[12] - all[1]));    // but for the odd boulder or hole
    }

    /** Builds one here. {@code turn}: quarter turns from facing north. False: the ground is too uneven, or under water. */
    public static boolean build(WorldGenLevel level, BlockPos at, Kind kind, String biome, BlockState ground, int turn, RandomSource r) {
        var land = even(level, at.getX(), at.getZ(), kind.reach - 1);
        if (land == null || land.steep > STEEP) return false;
        var b = new Builder(level, at, style(biome), ground, Rotation.values()[turn & 3], r);
        switch (kind) {
            case FARM -> b.farm();
            case INN -> b.inn();
            case CARAVAN -> b.caravan();
            case SHRINE -> b.shrine();
            case WRECK -> b.wreck();
        }
        return true;
    }

    /** Works in its own directions: the road is to the north (z below 0). */
    private static final class Builder {
        final WorldGenLevel level;
        final BlockPos at;
        final Style s;
        final BlockState ground;
        final Rotation turn;
        final RandomSource r;

        Builder(WorldGenLevel level, BlockPos at, Style s, BlockState ground, Rotation turn, RandomSource r) {
            this.level = level;
            this.at = at;
            this.s = s;
            this.ground = ground;
            this.turn = turn;
            this.r = r;
        }

        /** A farmhouse, a field with a ditch and a scarecrow, a pen with animals, a well. */
        void farm() {
            pad(12, 12);
            house(-11, 0, 7, 8);
            for (int x = 0; x <= 11; x++)
                for (int z = 1; z <= 11; z++) {
                    boolean edge = x == 0 || x == 11 || z == 1 || z == 11;
                    if (edge) {
                        if (z == 1 && x == 3) put(x, 0, z, s.gate.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH));
                        else put(x, 0, z, s.fence.defaultBlockState());
                    } else if (z == 6) {
                        put(x, -1, z, Blocks.WATER.defaultBlockState());
                        put(x, -2, z, s.stone.defaultBlockState());
                    } else {
                        put(x, -1, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                        put(x, 0, z, crop(z < 6 ? s.crop : s.crop == Blocks.WHEAT ? Blocks.CARROTS : Blocks.WHEAT));
                    }
                }
            put(6, -1, 4, ground);                                           // the scarecrow
            put(6, 0, 4, s.fence.defaultBlockState());
            put(6, 1, 4, Blocks.HAY_BLOCK.defaultBlockState());
            put(5, 1, 4, s.fence.defaultBlockState());
            put(7, 1, 4, s.fence.defaultBlockState());
            put(6, 2, 4, Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
            for (int x = 2; x <= 11; x++) for (int z = -9; z <= -3; z++) if (x == 2 || x == 11 || z == -9 || z == -3)
                put(x, 0, z, x == 2 && z == -6 ? s.gate.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.WEST) : s.fence.defaultBlockState());
            put(9, 0, -4, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
            put(10, 0, -4, Blocks.HAY_BLOCK.defaultBlockState());
            var beast = switch (r.nextInt(4)) {
                case 0 -> EntityType.COW;
                case 1 -> EntityType.PIG;
                case 2 -> EntityType.GOAT;
                default -> EntityType.SHEEP;
            };
            for (int i = 0; i < 3; i++) animal(5 + 2 * i, -7 + i % 2 * 2, beast);
            for (int i = 0; i < 2; i++) animal(-3 + i * 2, -3, EntityType.CHICKEN);
            well(-7, -7);
            for (int[] q : new int[][]{{-11, 0, -2}, {-10, 0, -2}, {-11, 0, -3}, {-11, 1, -2}, {-10, 0, -3}}) put(q[0], q[1], q[2], Blocks.HAY_BLOCK.defaultBlockState());
            lamp(-2, -9);
            path(-7, -1, -2, -10);
            person("farmer", "town_farmer", -3, -1);
        }

        /** A small house of one room, its door to the north: from x, z, so wide and so deep. The ridge runs from front to back. */
        private void house(int x0, int z0, int wide, int deep) {
            int x1 = x0 + wide - 1, z1 = z0 + deep - 1, mid = x0 + wide / 2;
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean side = x == x0 || x == x1, end = z == z0 || z == z1;
                    put(x, -1, z, side || end ? s.stone.defaultBlockState() : s.planks.defaultBlockState());
                    int top = 4 + (end ? Math.min(x - x0, x1 - x) : 0);
                    if (side || end) for (int y = 0; y < top; y++)
                        put(x, y, z, side && end ? s.log.defaultBlockState() : y == 0 ? s.stone.defaultBlockState() : y == 3 && !side ? s.planks.defaultBlockState() : s.wall.defaultBlockState());
                }
            for (int z = z0 - 1; z <= z1 + 1; z++) for (int i = 0; i <= wide / 2 + 1; i++) {
                int y = 3 + i;
                if (x0 - 1 + i == mid) put(mid, y, z, s.roofSlab.defaultBlockState());
                else {
                    put(x0 - 1 + i, y, z, stairs(s.roof, Direction.EAST));
                    put(x1 + 1 - i, y, z, stairs(s.roof, Direction.WEST));
                }
            }
            door(mid, z0);
            for (int z : new int[]{z0 + 2, z1 - 2}) for (int x : new int[]{x0, x1}) glass(x, 1, z);
            for (int x : new int[]{x0 + 1, x1 - 1}) glass(x, 1, z1);
            put(mid, 5, z0, Blocks.GLASS.defaultBlockState());
            lantern(mid, 3, z0 - 1, false);
            bed(x0 + 1, z1 - 1, Direction.SOUTH, s.cloth);
            put(x1 - 1, 0, z1 - 1, Blocks.CRAFTING_TABLE.defaultBlockState());
            put(x1 - 1, 0, z1 - 2, Blocks.SMOKER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.WEST));
            put(x1 - 1, 0, z0 + 1, Blocks.BARREL.defaultBlockState());
            put(mid, 3, z0 + deep / 2, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            lantern(mid, 2, z0 + deep / 2, true);
        }

        /** Two floors, the upper one of timber and wider, under a steep roof; tables outside and in, beds above, smoke from the chimney. */
        void inn() {
            pad(11, 11);
            for (int x = -7; x <= 7; x++)
                for (int z = 0; z <= 9; z++) {
                    boolean side = Math.abs(x) == 7, end = z == 0 || z == 9;
                    put(x, -1, z, s.stone.defaultBlockState());
                    if (!side && !end) put(x, -1, z, s.planks.defaultBlockState());
                    if (side || end) for (int y = 0; y < 4; y++) put(x, y, z, side && end || end && Math.abs(x) == 3 ? s.log.defaultBlockState() : s.stone.defaultBlockState());
                }
            for (int x = -8; x <= 8; x++)
                for (int z = -1; z <= 10; z++) {
                    boolean side = Math.abs(x) == 8, end = z == -1 || z == 10;
                    if (!(x >= 4 && x <= 6 && z >= 3 && z <= 8)) put(x, 4, z, side || end ? s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, end ? Direction.Axis.X : Direction.Axis.Z) : s.planks.defaultBlockState());
                    if (side || end) for (int y = 5; y < 8; y++) put(x, y, z, (end ? Math.abs(x) % 4 == 0 : z % 4 == 3 || z == 10) || side && end ? s.log.defaultBlockState() : s.wall.defaultBlockState());
                    if (side) for (int y = 8; y < 8 + Math.min(z + 1, 10 - z); y++) put(x, y, z, z == 4 || z == 5 ? s.log.defaultBlockState() : s.wall.defaultBlockState());
                }
            for (int x = -9; x <= 9; x++) for (int i = 0; i <= 6; i++) {
                put(x, 7 + i, -2 + i, stairs(s.roof, Direction.SOUTH));
                put(x, 7 + i, 11 - i, stairs(s.roof, Direction.NORTH));
                if (i == 6) for (int z = 4; z <= 5; z++) put(x, 14, z, s.roofSlab.defaultBlockState());
            }
            for (int d = -1; d <= 1; d += 2) {                               // two gables over the front
                int c = d * 4;
                for (int x = -1; x <= 1; x++) for (int y = 8; y < 11 - Math.abs(x); y++) for (int z = -1; z <= 1; z++) put(c + x, y, z, z == -1 ? x == 0 && y < 10 ? Blocks.GLASS.defaultBlockState() : s.wall.defaultBlockState() : Blocks.AIR.defaultBlockState());
                for (int z = -2; z <= 2; z++) {
                    put(c - 2, 9, z, stairs(s.roof, Direction.EAST));
                    put(c + 2, 9, z, stairs(s.roof, Direction.WEST));
                    put(c - 1, 10, z, stairs(s.roof, Direction.EAST));
                    put(c + 1, 10, z, stairs(s.roof, Direction.WEST));
                    put(c, 11, z, s.roofSlab.defaultBlockState());
                }
            }
            for (int x : new int[]{-5, 5}) for (int k = -1; k <= 0; k++) glass(x + k, 1, 0);
            for (int x : new int[]{-6, -2, 2, 6}) glass(x, 6, -1);
            for (int x : new int[]{-6, -2, 2, 6}) glass(x, 6, 10);
            for (int z : new int[]{1, 5}) for (int x : new int[]{-8, 8}) glass(x, 6, z);
            for (int x : new int[]{-5, 0}) glass(x, 1, 9);
            door(0, 0);
            for (int x = -2; x <= 2; x += 4) lantern(x, 3, -1, true);
            // The chimney, with a fire that smokes.
            for (int y = 0; y < 16; y++) put(-7, y, 5, s.stone.defaultBlockState());
            put(-7, 16, 5, Blocks.CAMPFIRE.defaultBlockState());
            put(-6, 0, 5, Blocks.CAMPFIRE.defaultBlockState());
            for (int z = 4; z <= 6; z += 2) for (int y = 0; y < 3; y++) put(-6, y, z, s.stone.defaultBlockState());
            for (int z = 4; z <= 6; z++) put(-6, 3, z, s.stone.defaultBlockState());
            // The bar and the tables.
            for (int x = 1; x <= 3; x++) put(x, 0, 7, s.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            put(1, 0, 8, Blocks.BARREL.defaultBlockState());
            put(2, 1, 8, Blocks.BARREL.defaultBlockState());
            put(2, 0, 8, Blocks.BARREL.defaultBlockState());
            for (int[] t : new int[][]{{-3, 2}, {-3, 7}, {3, 2}}) table(t[0], t[1]);
            lantern(-3, 3, 4, true);
            lantern(2, 3, 5, true);
            // The stair, and the rooms above.
            for (int i = 0; i < 5; i++) {
                put(5, i, 3 + i, stairs(s.stairs, Direction.SOUTH));
                put(6, i, 3 + i, stairs(s.stairs, Direction.SOUTH));
                for (int y = 0; y < i; y++) {
                    put(5, y, 3 + i, s.planks.defaultBlockState());
                    put(6, y, 3 + i, s.planks.defaultBlockState());
                }
            }
            for (int z = 3; z <= 8; z++) put(4, 5, z, s.fence.defaultBlockState());
            for (int x : new int[]{-7, -4, -1}) {
                bed(x, 8, Direction.SOUTH, s.cloth);
                put(x + 1, 5, 9, Blocks.BARREL.defaultBlockState());
            }
            lantern(-3, 8, 4, false);
            put(-3, 7, 4, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            // Outside: tables under a cloth, a rail for horses.
            for (int d = -1; d <= 1; d += 2) {
                int x = d * 6;
                table(x, -5);
                for (int y = 1; y < 3; y++) put(x, y, -5, s.fence.defaultBlockState());
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) put(x + dx, 3, -5 + dz, (dx + dz & 1) == 0 ? s.cloth.defaultBlockState() : Blocks.WHITE_WOOL.defaultBlockState());
            }
            for (int z = -3; z <= 1; z++) put(10, 0, z, s.fence.defaultBlockState());
            put(10, 0, 2, Blocks.HAY_BLOCK.defaultBlockState());
            animal(9, -8, EntityType.HORSE);
            lamp(-3, -9);
            lamp(3, -9);
            path(0, -1, 0, -11);
            person("innkeeper", "shirotsume_innkeeper", 2, -3);
            person("traveller", traveller(), -3, -4);
        }

        /** Two covered wagons round a fire, a stall with goods, and those who travel with them. */
        void caravan() {
            pad(9, 9);
            wagon(-6, 2, s.cloth);
            wagon(5, 3, Blocks.WHITE_WOOL);
            put(0, 0, 1, Blocks.CAMPFIRE.defaultBlockState());
            put(-2, 0, 1, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            put(2, 0, 1, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
            put(0, 0, 3, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            for (int x = -2; x <= 2; x++) put(x, 0, -5, x % 2 == 0 ? Blocks.BARREL.defaultBlockState() : s.slab.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
            for (int x = -3; x <= 3; x += 6) for (int y = 0; y < 3; y++) put(x, y, -5, s.fence.defaultBlockState());
            for (int x = -3; x <= 3; x++) for (int z = -6; z <= -4; z++) put(x, z == -6 ? 2 : 3, z, z == -6 && x % 2 != 0 ? Blocks.AIR.defaultBlockState() : (x & 1) == 0 ? s.cloth.defaultBlockState() : Blocks.WHITE_WOOL.defaultBlockState());
            put(-2, 1, -5, Blocks.POTTED_CORNFLOWER.defaultBlockState());
            put(2, 1, -5, Blocks.DECORATED_POT.defaultBlockState());
            lantern(0, 2, -4, true);
            put(3, 0, 6, Blocks.BARREL.defaultBlockState());
            put(3, 1, 6, Blocks.BARREL.defaultBlockState());
            put(2, 0, 7, Blocks.HAY_BLOCK.defaultBlockState());
            put(-2, 0, 6, carpet());
            put(-1, 0, 6, carpet());
            animal(-3, 7, r.nextBoolean() ? EntityType.LLAMA : EntityType.DONKEY);
            animal(0, 7, EntityType.HORSE);
            person("peddler", "town_merchant", 0, -3);
            person("traveller", traveller(), -1, 2);
        }

        private BlockState carpet() {
            return Blocks.BROWN_CARPET.defaultBlockState();
        }

        /** A covered wagon that points north: the middle of its bed at x, z. */
        private void wagon(int x, int z, Block cloth) {
            for (int dz = -3; dz <= 3; dz++) for (int dx = -1; dx <= 1; dx++) {
                put(x + dx, 1, z + dz, s.slab.defaultBlockState());
                if (dz > -3) {
                    if (dx != 0) for (int y = 2; y < 4; y++) put(x + dx * (y == 2 ? 2 : 2), y, z + dz, cloth.defaultBlockState());
                    put(x + dx, 4, z + dz, cloth.defaultBlockState());
                }
            }
            for (int dz = -2; dz <= 2; dz += 4) for (int d = -1; d <= 1; d += 2) {
                put(x + d, 0, z + dz, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                for (int y = 0; y < 2; y++) put(x + 2 * d, y, z + dz, s.trap.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, d > 0 ? Direction.EAST : Direction.WEST));
            }
            put(x, 0, z - 4, s.fence.defaultBlockState());
            put(x, 0, z - 5, s.fence.defaultBlockState());
            put(x, 2, z + 2, Blocks.CHEST.defaultBlockState());
            put(x - 1, 2, z + 1, Blocks.BARREL.defaultBlockState());
            lantern(x, 3, z - 1, true);
        }

        /** A gate, a few steps, and a bell under a little roof. Nothing like a heavenly shrine. */
        void shrine() {
            pad(6, 6);
            for (int d = -1; d <= 1; d += 2) {
                put(2 * d, 0, -5, s.stone.defaultBlockState());
                for (int y = 1; y < 5; y++) put(2 * d, y, -5, s.log.defaultBlockState());
                put(d, 4, -5, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                put(3 * d, 5, -5, stairs(s.roof, d > 0 ? Direction.WEST : Direction.EAST));
                for (int x = 1; x <= 2; x++) put(x * d, 5, -5, s.roofSlab.defaultBlockState());
                lantern(d, 3, -5, true);
                lamp(4 * d, -1);
                for (int z = 0; z <= 4; z += 2) put(4 * d, 0, z, s.flower.defaultBlockState());
            }
            put(0, 4, -5, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            put(0, 5, -5, s.roofSlab.defaultBlockState());
            for (int x = -2; x <= 2; x++) for (int z = 0; z <= 4; z++) {
                boolean side = Math.abs(x) == 2, end = z == 0 || z == 4;
                put(x, 0, z, side && end ? s.stone.defaultBlockState() : end ? stairs(s.stoneStairs, z == 0 ? Direction.SOUTH : Direction.NORTH) : side ? stairs(s.stoneStairs, x < 0 ? Direction.EAST : Direction.WEST) : s.stone.defaultBlockState());
                put(x, -1, z, s.stone.defaultBlockState());
                if (side && end) {
                    for (int y = 1; y < 4; y++) put(x, y, z, s.fence.defaultBlockState());
                    put(x, 4, z, s.log.defaultBlockState());
                }
            }
            for (int i = 0; i < 4; i++) for (int k = -3 + i; k <= 3 - i; k++) {
                put(k, 4 + i, -1 + i, stairs(s.roof, Direction.SOUTH));
                put(k, 4 + i, 5 - i, stairs(s.roof, Direction.NORTH));
                put(-3 + i, 4 + i, 2 + k, Math.abs(k) == 3 - i ? s.roofSlab.defaultBlockState() : stairs(s.roof, Direction.EAST));
                put(3 - i, 4 + i, 2 + k, Math.abs(k) == 3 - i ? s.roofSlab.defaultBlockState() : stairs(s.roof, Direction.WEST));
            }
            put(0, 8, 2, Blocks.LIGHTNING_ROD.defaultBlockState());
            put(0, 1, 2, SACRED.defaultBlockState());
            put(0, 2, 2, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, Direction.NORTH));
            for (int d = -1; d <= 1; d += 2) put(d, 1, 3, Blocks.WHITE_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
            path(0, -1, 0, -6);
            if (r.nextInt(2) == 0) person("pilgrim", r.nextBoolean() ? "village_elder" : "town_grandmother", -1, -3);
        }

        /** A cart that lost a wheel, its load all over the grass, and somebody who could do with help. */
        void wreck() {
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) open(x, z, 0);
            for (int dz = -2; dz <= 2; dz++) for (int dx = -1; dx <= 1; dx++) put(dx, dx < 0 ? 0 : 1, dz, s.slab.defaultBlockState().setValue(SlabBlock.TYPE, dx == 0 ? SlabType.BOTTOM : dx < 0 ? SlabType.TOP : SlabType.TOP));
            for (int z = -1; z <= 1; z += 2) {
                put(1, 0, z, s.log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                put(2, 0, z, s.trap.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
            }
            put(-3, 0, 2, s.trap.defaultBlockState());                       // the wheel
            put(1, 2, 1, Blocks.BARREL.defaultBlockState());
            put(1, 2, 0, s.cloth.defaultBlockState());
            put(-3, 0, -1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
            put(-2, 0, 3, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            put(3, 0, 3, Blocks.MELON.defaultBlockState());
            put(-4, 0, 1, Blocks.PUMPKIN.defaultBlockState());
            put(0, 0, -3, s.fence.defaultBlockState());
            person("stranded", traveller(), -2, -3);
        }

        // ---- the parts ----

        private String traveller() {
            var looks = new String[]{"sailor", "town_student", "town_guest", "town_miner", "townsfolk", "town_islander", "acalypha_porter", "town_baker"};
            return looks[r.nextInt(looks.length)];
        }

        private BlockPos spot(int x, int y, int z) {
            return at.offset(new BlockPos(x, y, z).rotate(turn));
        }

        private void put(int x, int y, int z, BlockState b) {
            var p = spot(x, y, z);
            if (level.getBlockState(p).is(Blocks.BEDROCK)) return;
            level.setBlock(p, b.rotate(turn), Block.UPDATE_CLIENTS);
            if (b.getBlock() instanceof FenceBlock || b.getBlock() instanceof StairBlock || b.getBlock() == Blocks.GLASS_PANE) level.getChunk(p).markPosForPostprocessing(p);
        }

        /** Level ground with round corners, and nothing on it. Round it the land rises or falls a step for a block, so nothing stands in a pit or on a pillar. */
        private void pad(int rx, int rz) {
            for (int x = -rx - BANK; x <= rx + BANK; x++) for (int z = -rz - BANK; z <= rz + BANK; z++) {
                int out = Math.max(Math.abs(x) - rx, Math.abs(z) - rz);
                if (Math.abs(x) >= rx && Math.abs(z) >= rz) out = Math.abs(x) - rx + Math.abs(z) - rz + 1;
                if (out > 0) {
                    bank(x, z, out);
                    continue;
                }
                open(x, z, 0);
                fill(x, z, -1);
            }
        }

        private static final int BANK = 4;

        /** Ground from a height down to whatever is firm. */
        private void fill(int x, int z, int top) {
            put(x, top, z, ground);
            for (int y = top - 1; y >= top - 12 && !level.getBlockState(spot(x, y, z)).isSolid(); y--) put(x, y, z, Blocks.DIRT.defaultBlockState());
        }

        private void bank(int x, int z, int out) {
            var p = spot(x, 0, z);
            if (out > BANK || Roads.near(p.getX() + .5, p.getZ() + .5, Roads.HALF + 1) != null) return;
            int is = level.getHeight(Heightmap.Types.OCEAN_FLOOR, p.getX(), p.getZ()) - at.getY() - 1, most = -1 + 2 * out, least = -1 - 2 * out;
            if (is > most) {
                open(x, z, most + 1);
                put(x, most, z, ground);
            } else if (is < least) fill(x, z, least);
        }

        /** Nothing left standing over a column from a height on. */
        private void open(int x, int z, int from) {
            var p = spot(x, 0, z);
            int top = Math.min(40, level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()) - at.getY());
            for (int y = from; y < top; y++) if (!level.isEmptyBlock(spot(x, y, z))) put(x, y, z, Blocks.AIR.defaultBlockState());
        }

        private static BlockState stairs(Block of, Direction up) {
            return of.defaultBlockState().setValue(StairBlock.FACING, up);
        }

        private BlockState crop(Block of) {
            var c = (CropBlock) of;
            return c.getStateForAge(Math.max(0, c.getMaxAge() - r.nextInt(3)));
        }

        private void glass(int x, int y, int z) {
            put(x, y, z, Blocks.GLASS_PANE.defaultBlockState());
        }

        private void door(int x, int z) {
            var d = s.door.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH);
            put(x, 0, z, d);
            put(x, 1, z, d.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }

        /** Its pillow at x, z, and its foot the other way. */
        private void bed(int x, int z, Direction head, Block cloth) {
            int y = level.getBlockState(spot(x, 4, z)).isAir() || !level.getBlockState(spot(x, 5, z)).isAir() ? 0 : 5;
            var b = (cloth == Blocks.RED_WOOL ? Blocks.RED_BED : cloth == Blocks.LIGHT_BLUE_WOOL ? Blocks.LIGHT_BLUE_BED : cloth == Blocks.PURPLE_WOOL ? Blocks.PURPLE_BED : cloth == Blocks.PINK_WOOL ? Blocks.PINK_BED
                    : cloth == Blocks.GREEN_WOOL ? Blocks.GREEN_BED : Blocks.ORANGE_BED).defaultBlockState().setValue(BedBlock.FACING, head);
            put(x, y, z, b.setValue(BedBlock.PART, BedPart.HEAD));
            put(x - head.getStepX(), y, z - head.getStepZ(), b.setValue(BedBlock.PART, BedPart.FOOT));
        }

        private void lantern(int x, int y, int z, boolean hangs) {
            put(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, hangs));
        }

        private void lamp(int x, int z) {
            put(x, 0, z, s.fence.defaultBlockState());
            put(x, 1, z, s.fence.defaultBlockState());
            lantern(x, 2, z, false);
        }

        private void table(int x, int z) {
            put(x, 0, z, s.fence.defaultBlockState());
            put(x, 1, z, Blocks.WHITE_CARPET.defaultBlockState());
            put(x - 1, 0, z, stairs(s.stairs, Direction.WEST));
            put(x + 1, 0, z, stairs(s.stairs, Direction.EAST));
        }

        private void well(int x, int z) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                boolean mid = dx == 0 && dz == 0, corner = dx != 0 && dz != 0;
                for (int y = -3; y < 1; y++) put(x + dx, y, z + dz, mid ? y == 0 ? Blocks.AIR.defaultBlockState() : y == -3 ? s.stone.defaultBlockState() : Blocks.WATER.defaultBlockState() : s.stone.defaultBlockState());
                if (corner) for (int y = 1; y < 3; y++) put(x + dx, y, z + dz, s.fence.defaultBlockState());
                put(x + dx, 3, z + dz, corner || mid ? s.planks.defaultBlockState() : s.slab.defaultBlockState());
            }
            put(x, 2, z, Blocks.CHAIN.defaultBlockState());
        }

        private void path(int x0, int z0, int x1, int z1) {
            for (int z = Math.max(z0, z1); z >= Math.min(z0, z1); z--) {
                int x = z0 == z1 ? x0 : x0 + (x1 - x0) * (z0 - z) / Math.max(1, z0 - z1);
                for (int d = 0; d < 2; d++) if (level.isEmptyBlock(spot(x + d, 0, z))) put(x + d, -1, z, Blocks.DIRT_PATH.defaultBlockState());
            }
        }

        private void animal(int x, int z, EntityType<? extends Mob> type) {
            var e = type.create(level.getLevel());
            if (e != null) bring(e, x, z);
        }

        private void person(String role, String look, int x, int z) {
            var e = ModRegistry.WAYFARER.get().create(level.getLevel());
            if (e == null) return;
            e.settle(role, look, spot(x, 0, z));
            bring(e, x, z);
        }

        private void bring(Mob e, int x, int z) {
            var p = spot(x, 0, z);
            for (int up = 0; up < 3 && !level.isEmptyBlock(p); up++) p = p.above();
            e.moveTo(p.getX() + .5, p.getY(), p.getZ() + .5, r.nextInt(360), 0);
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
            e.setPersistenceRequired();
            level.addFreshEntityWithPassengers(e);
        }
    }

    // ---- the roadside shrine ----

    /** What the bell of a roadside shrine stands on. */
    static final Block SACRED = Blocks.WAXED_CHISELED_COPPER;

    static void init() {
        dev.architectury.event.events.common.TickEvent.SERVER_POST.register(Wayfarer::tick);
        dev.architectury.event.events.common.LifecycleEvent.SERVER_STOPPED.register(s -> Wayfarer.forget());
        InteractionEvent.RIGHT_CLICK_BLOCK.register((p, hand, pos, face) -> {
            if (hand == InteractionHand.MAIN_HAND && p instanceof ServerPlayer sp && !p.isSpectator() && p.level().getBlockState(pos).is(Blocks.BELL) && p.level().getBlockState(pos.below()).is(SACRED)) ring(sp, pos);
            return EventResult.pass();                                       // and the bell rings
        });
    }

    /** Somebody rings the bell of a roadside shrine: once a day each gives them something small. */
    public static boolean ring(ServerPlayer p, BlockPos pos) {
        var level = p.serverLevel();
        if (!today(p, pos)) {
            p.displayClientMessage(Component.literal("You have rung this bell today. Come back tomorrow.").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 2.6, p.getZ(), 40, .8, .3, .8, .02);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + .8, pos.getZ() + .5, 14, .4, .4, .4, 0);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.4f, .8f);
        int gift = level.getRandom().nextInt(3);
        if (gift == 1 && Data.get(level).shrines(p, false) >= JEWEL_SHRINES) gift = 0;
        String text;
        if (gift == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 20 * 180, 0, true, true));
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 0, true, true));
            text = "Safe travels: your step is lighter for a while.";
        } else if (gift == 1) {
            Data.get(level).shrines(p, true);
            int jewel = 500 + 100 * level.getRandom().nextInt(11);
            Jewels.pay(p, jewel, "FairyCraft: roadside shrine");
            text = "Somebody left " + Jewels.amount(jewel) + " for the next traveller.";
        } else {
            rest(p);
            text = "You rest a moment and feel like new.";
        }
        p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.GOLD));
        return true;
    }

    /** Health, food and Mana, all full. */
    static void rest(ServerPlayer p) {
        p.setHealth(p.getMaxHealth());
        p.getFoodData().eat(20, 1);
        var d = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p);
        if (d != null) d.regen(d.maxMana());
    }

    /** Whether somebody comes to a place for the first time today; from then on they have. */
    static boolean today(ServerPlayer p, BlockPos place) {
        var d = Data.get(p.serverLevel());
        d.setDirty();
        return d.of(p).places.add(place.asLong());
    }

    static long day() {
        return System.currentTimeMillis() / 86_400_000L;
    }

    /** Where each player was today. Yesterday's are forgotten. */
    private static final class Data extends SavedData {
        private static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);
        private final Map<UUID, Visits> visits = new HashMap<>();

        private static final class Visits {
            long day;
            int jewel;
            final Set<Long> places = new HashSet<>();
        }

        static Data get(ServerLevel level) {
            return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_waysides");
        }

        Visits of(ServerPlayer p) {
            visits.values().removeIf(v -> v.day != day());
            return visits.computeIfAbsent(p.getUUID(), k -> {
                var v = new Visits();
                v.day = day();
                return v;
            });
        }

        int shrines(ServerPlayer p, boolean one) {
            setDirty();
            return one ? ++of(p).jewel : of(p).jewel;
        }

        static Data load(CompoundTag tag, HolderLookup.Provider registries) {
            var d = new Data();
            for (String k : tag.getAllKeys()) {
                var t = tag.getCompound(k);
                var v = new Visits();
                v.day = t.getLong("day");
                v.jewel = t.getInt("jewel");
                for (long l : t.getLongArray("places")) v.places.add(l);
                d.visits.put(UUID.fromString(k), v);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            visits.forEach((id, v) -> {
                var t = new CompoundTag();
                t.putLong("day", v.day);
                t.putInt("jewel", v.jewel);
                t.putLongArray("places", v.places.stream().mapToLong(Long::longValue).toArray());
                tag.put(id.toString(), t);
            });
            return tag;
        }
    }
}
