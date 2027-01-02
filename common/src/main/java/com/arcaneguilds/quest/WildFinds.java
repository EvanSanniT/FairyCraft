package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Things to find in the wild biomes: ruins of four kinds with a chest that waits for everyone ({@link FindChests}), and
 * dungeons under a broken gate, whose guards come back and whose Keeper leaves a key to the vault behind it. Each is
 * built of the stone of its biome. Everything keeps within 23 blocks of its spot, because land is made one chunk
 * (and its neighbours) at a time.
 */
public final class WildFinds {
    private WildFinds() {}

    public enum Kind { TOWER, SHRINE, HALL, COURT, DUNGEON }

    /** How likely a chunk of our biomes tries for a ruin, and for a dungeon. Uneven ground turns many down. */
    private static final double RUIN = .02, DUNGEON = .005;

    /** What a biome builds with (nothing worth mining it for), who guards it, and what its Keeper is called. */
    private record Style(Block wall, Block worn, Block floor, Block trim, Block pillar, Block stairs, Block light, String guard, String brute, String keeper, String name) {}

    private static Style style(String biome) {
        return switch (biome) {
            case "hakobe_snowfields" -> new Style(Blocks.STONE_BRICKS, Blocks.PACKED_ICE, Blocks.POLISHED_ANDESITE, Blocks.BLUE_ICE, Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.SOUL_LANTERN, "goblin", "vulcan", "golem", "Keeper of the Ice Vault");
            case "desierto" -> new Style(Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.BLUE_GLAZED_TERRACOTTA, Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.LANTERN, "lizardman", "rollidillo", "sand_beast", "Keeper of the Buried Vault");
            case "clover_canyonlands" -> new Style(Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.CUT_RED_SANDSTONE, Blocks.WAXED_CUT_COPPER, Blocks.CHISELED_RED_SANDSTONE, Blocks.RED_SANDSTONE_STAIRS, Blocks.LANTERN, "bandit", "sand_beast", "golem", "Keeper of the Red Vault");
            case "ashen_wastes" -> new Style(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BASALT, Blocks.MAGMA_BLOCK, Blocks.POLISHED_BASALT, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, Blocks.LANTERN, "dark_mage", "golem", "wyvern", "Keeper of the Cinder Vault");
            case "lacrima_vale" -> new Style(Blocks.CALCITE, Blocks.TUFF_BRICKS, Blocks.POLISHED_TUFF, Blocks.AMETHYST_BLOCK, Blocks.QUARTZ_PILLAR, Blocks.TUFF_BRICK_STAIRS, Blocks.SEA_LANTERN, "goblin", "golem", "golem", "Keeper of the Crystal Vault");
            case "moonlit_glade" -> new Style(Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE, Blocks.AMETHYST_BLOCK, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_BRICK_STAIRS, Blocks.SOUL_LANTERN, "dark_mage", "weretiger", "weretiger", "Keeper of the Moon Vault");
            case "crocus_fields" -> new Style(Blocks.QUARTZ_BRICKS, Blocks.CALCITE, Blocks.SMOOTH_QUARTZ, Blocks.PINK_GLAZED_TERRACOTTA, Blocks.QUARTZ_PILLAR, Blocks.QUARTZ_STAIRS, Blocks.LANTERN, "bandit", "harpy", "golem", "Keeper of the Garden Vault");
            case "tenrou_jungle" -> new Style(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_COBBLESTONE, Blocks.STONE_BRICKS, Blocks.WAXED_WEATHERED_CUT_COPPER, Blocks.CHISELED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.LANTERN, "lizardman", "rollidillo", "doscadon", "Keeper of the Sunken Vault");
            case "worth_woodsea" -> new Style(Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.POLISHED_DIORITE, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.CHISELED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.SOUL_LANTERN, "dark_mage", "vulcan", "golem", "Keeper of the Rooted Vault");
            default -> new Style(Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.BLUE_GLAZED_TERRACOTTA, Blocks.CHISELED_STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.LANTERN, "bandit", "weretiger", "golem", "Keeper of the Forgotten Vault");
        };
    }

    /** Builds something in the middle of a chunk, once in a while and if the ground suits. */
    static boolean place(WorldGenLevel level, ChunkPos c, WildLands.Country country, WildLandmark.@Nullable Footprint foot, RandomSource r) {
        double dice = r.nextDouble();
        if (dice > RUIN + DUNGEON) return false;
        var at = ground(level, c.getMiddleBlockPosition(0));
        if (foot != null && foot.near(at.getX(), at.getZ(), 26) || WildLands.villageNear(level, c)) return false;
        var kind = dice < DUNGEON ? Kind.DUNGEON : Kind.values()[r.nextInt(4)];
        return build(level, at, kind, country.name(), r);
    }

    /** Builds one here. False: the ground is too uneven, or under water. */
    public static boolean build(WorldGenLevel level, BlockPos at, Kind kind, String biome, RandomSource r) {
        var b = new Builder(level, at, style(biome), r);
        if (kind == Kind.DUNGEON) return b.dungeon();
        if (!WildProps.level(level, at, 4, 1) || !WildProps.level(level, at, 8, 3)) return false;
        switch (kind) {
            case TOWER -> b.tower();
            case SHRINE -> b.shrine();
            case HALL -> b.hall();
            default -> b.court();
        }
        return true;
    }

    private static BlockPos ground(WorldGenLevel level, BlockPos p) {
        return level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, p);
    }

    private static final class Builder {
        final WorldGenLevel level;
        final BlockPos at;
        final Style s;
        final RandomSource r;

        Builder(WorldGenLevel level, BlockPos at, Style s, RandomSource r) {
            this.level = level;
            this.at = at;
            this.s = s;
            this.r = r;
        }

        // ---- the ruins ----

        /** A round watchtower, its top broken off along a slant. The chest is on the upper floor. */
        void tower() {
            int high = 13 + r.nextInt(4);
            double turn = r.nextDouble() * Math.PI * 2;
            for (int x = -6; x <= 6; x++)
                for (int z = -6; z <= 6; z++) {
                    double d = Math.hypot(x, z);
                    if (d > 6.3) continue;
                    double top = high - 4.5 * (1 + Math.cos(Math.atan2(z, x) - turn)) * d / 6 + r.nextInt(2);
                    base(x, z, s.wall, 4);
                    for (int y = 0; y <= high + 1; y++) {
                        boolean wall = d > 4.7, door = z < 0 && Math.abs(x) <= 1 && y < 4 && wall, slit = wall && (y % 6 == 3) && (x == 0 || z == 0) && !door;
                        if (wall && d <= 5.8 && y <= top && !door && !slit) put(x, y, z, old());
                        else if (!wall && (y == 0 || y == 7) && !(y == 7 && x == 3 && z == 0)) put(x, y - (y == 0 ? 1 : 0), z, s.floor.defaultBlockState());
                        else if (wall && d > 5.8 && y == 0 && !door) put(x, 0, z, s.stairs.defaultBlockState().setValue(StairBlock.FACING, inward(x, z)));
                        else air(x, y, z);
                    }
                }
            for (int y = 0; y <= 7; y++) {
                put(4, y, 0, s.wall.defaultBlockState());
                put(3, y, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
            }
            hang(0, 6, 0);
            chest(-2, 8, 0, Direction.EAST, FindChests.RUIN);
            rubble(8, 7);
            guards(1 + r.nextInt(2), 2, "rune_sentry");
        }

        /** A round dais with a magic circle in its floor and broken pillars round it. The chest stands on the altar. */
        void shrine() {
            for (int x = -9; x <= 9; x++)
                for (int z = -9; z <= 9; z++) {
                    double d = Math.hypot(x, z);
                    if (d > 9.3) continue;
                    clear(x, z, 11);
                    if (d > 8.3) {
                        put(x, 0, z, s.stairs.defaultBlockState().setValue(StairBlock.FACING, inward(x, z)));
                        base(x, z, s.wall, 4);
                        continue;
                    }
                    base(x, z, s.wall, 4);
                    boolean ring = Math.abs(d - 6) < .55 || Math.abs(d - 3) < .5;
                    double a = Math.toDegrees(Math.atan2(z, x)) + 360;
                    boolean ray = d > 3 && d < 6 && Math.min(a % 60, 60 - a % 60) * d < 30;                       // a six-pointed star between two rings
                    put(x, 0, z, ring || ray ? s.trim.defaultBlockState() : s.floor.defaultBlockState());
                }
            int[] tops = new int[8];
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * i / 4 + Math.PI / 8;
                int x = (int) Math.round(Math.cos(a) * 7), z = (int) Math.round(Math.sin(a) * 7);
                tops[i] = r.nextInt(4) == 0 ? 2 + r.nextInt(3) : 7;
                for (int y = 1; y <= tops[i]; y++) put(x, y, z, s.pillar.defaultBlockState());
                if (tops[i] == 7) put(x, 8, z, old());
            }
            for (int i = 0; i < 8; i++) if (tops[i] == 7 && tops[(i + 1) % 8] == 7)                               // two whole pillars still carry their lintel
                for (int k = 0; k <= 12; k++) {
                    double a = Math.PI * (i + k / 12.0) / 4 + Math.PI / 8;
                    put((int) Math.round(Math.cos(a) * 7), 8, (int) Math.round(Math.sin(a) * 7), old());
                }
            put(0, 1, 0, s.trim.defaultBlockState());
            for (var d : Direction.Plane.HORIZONTAL) put(d.getStepX(), 1, d.getStepZ(), s.stairs.defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()));
            chest(0, 2, 0, Direction.NORTH, FindChests.RUIN);
            for (int i = 0; i < 4; i++) stand(i < 2 ? -4 : 4, 1, i % 2 == 0 ? -4 : 4);
            guards(2, 4, "rune_sentry");
        }

        /** What is left of a guild's hall: walls with tall windows, rows of pillars, a dais at the far end with the chest. */
        void hall() {
            for (int x = -7; x <= 7; x++)
                for (int z = -10; z <= 10; z++) {
                    clear(x, z, 12);
                    base(x, z, s.wall, 5);
                    put(x, -1, z, x == 0 || Math.abs(x) == 1 && z > 5 ? Blocks.RED_CONCRETE.defaultBlockState() : r.nextInt(9) == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : s.floor.defaultBlockState());
                    boolean side = Math.abs(x) == 7, end = Math.abs(z) == 10;
                    if (!side && !end) continue;
                    double top = 5 + 3.5 * Math.sin(x * .5 + z * .37 + at.getX()) + (z > 0 ? 2.5 : 0) + r.nextInt(2);
                    int along = side ? Math.floorMod(z + 10, 5) : Math.floorMod(x + 7, 7);
                    boolean window = side && (along == 2 || along == 3), door = z == -10 && Math.abs(x) <= 1;
                    for (int y = 0; y < Math.min(top, 10); y++) if (!(window && y >= 2 && y <= 5) && !(door && y < 5)) put(x, y, z, side && along == 0 ? s.pillar.defaultBlockState() : old());
                }
            for (int z = -6; z <= 4; z += 5) for (int x = -4; x <= 4; x += 8) {
                int top = r.nextInt(3) == 0 ? 2 + r.nextInt(2) : 7;
                for (int y = 0; y < top; y++) put(x, y, z, s.pillar.defaultBlockState());
                if (top == 7) for (int k = 1; k <= 2; k++) put(x - Integer.signum(x) * k, 7, z, old());
                if (top == 7) put(x, 7, z, old());
            }
            for (int x = -4; x <= 4; x++) for (int z = 7; z <= 9; z++) put(x, 0, z, z == 7 ? s.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH) : s.floor.defaultBlockState());
            for (int y = 1; y < 7; y++) for (int x = -1; x <= 1; x++) put(x, y, 10, y == 6 && x != 0 ? old() : (x == 0 && y > 2 ? s.trim : s.wall).defaultBlockState());
            chest(0, 1, 9, Direction.NORTH, FindChests.RUIN);
            stand(-3, 1, 9);
            stand(3, 1, 9);
            rubble(5, 5);
            guards(3, 4, "hollow_mail");
        }

        /** A sunken court with a pool, a broken statue and steps down on two sides. The chest is behind the statue. */
        void court() {
            for (int x = -8; x <= 8; x++)
                for (int z = -8; z <= 8; z++) {
                    int d = Math.max(Math.abs(x), Math.abs(z)), deep = d >= 8 ? 0 : 4;
                    clear(x, z, 8);
                    if (deep == 0) {
                        base(x, z, s.wall, 6);
                        put(x, -1, z, s.wall.defaultBlockState());
                        if (Math.abs(x) > 2 && r.nextInt(4) > 0) put(x, 0, z, old());
                        continue;
                    }
                    for (int y = -4; y < 0; y++) air(x, y, z);
                    boolean pool = Math.hypot(x, z) < 3.6;
                    put(x, -5, z, pool ? Blocks.WATER.defaultBlockState() : Math.hypot(x, z) < 4.6 ? s.trim.defaultBlockState() : s.floor.defaultBlockState());
                    put(x, -6, z, pool ? s.floor.defaultBlockState() : s.wall.defaultBlockState());
                    if (pool) put(x, -7, z, s.wall.defaultBlockState());
                    if (Math.abs(x) <= 2 && Math.abs(z) >= 4) {                                                // the steps
                        int up = Math.abs(z) - 4;
                        for (int y = 0; y < up; y++) put(x, -4 + y, z, s.wall.defaultBlockState());
                        put(x, -4 + up, z, s.stairs.defaultBlockState().setValue(StairBlock.FACING, z > 0 ? Direction.SOUTH : Direction.NORTH));
                    }
                }
            for (int y = -5; y < 0; y++) put(0, y, 0, y < -3 ? s.trim.defaultBlockState() : s.pillar.defaultBlockState());
            put(-1, -2, 0, s.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            for (int i = 0; i < 4; i++) for (int y = -4; y < 2 + r.nextInt(3); y++) put(i < 2 ? -6 : 6, y, i % 2 == 0 ? -6 : 6, s.pillar.defaultBlockState());
            chest(6, -4, 0, Direction.WEST, FindChests.RUIN);
            stand(6, -4, 3);
            stand(-6, -4, 0);
            guards(2, 6, "hollow_mail");
        }

        // ---- the dungeon ----

        /** How deep below its gate the halls lie. */
        private static final int DEEP = 17;

        boolean dungeon() {
            int gate = ground(level, at.offset(0, 0, -21)).getY() - at.getY();
            for (int x = -22; x <= 22; x += 11) for (int z = -22; z <= 22; z += 11) {
                var g = ground(level, at.offset(x, 0, z));
                if (g.getY() - at.getY() < gate - 5 || !level.getFluidState(g).isEmpty()) return false;
            }
            int y = gate - DEEP;
            if (at.getY() + y < level.getMinBuildHeight() + 12 || !WildProps.level(level, at.offset(0, gate, -21), 2, 2)) return false;
            // the halls: a great one, a guard room on either side, and the vault behind it
            room(-7, y, -4, 7, 11, 7);
            room(-20, y, -2, -11, 9, 5);
            room(11, y, -2, 20, 9, 5);
            room(-6, y, 15, 6, 22, 6);
            passage(-11, y, 3, -7, 4);
            passage(7, y, 3, 11, 4);
            for (int z = 11; z <= 15; z++) for (int x = -2; x <= 2; x++) for (int h = -1; h <= 4; h++) put(x, y + h, z, Math.abs(x) == 2 || h < 0 || h == 4 ? old() : Blocks.AIR.defaultBlockState());
            // the great hall: a magic circle, four pillars, a lamp on each
            for (int x = -6; x <= 6; x++) for (int z = -3; z <= 10; z++) {
                double d = Math.hypot(x, z - 3.5);
                if (Math.abs(d - 4.5) < .6 || Math.abs(d - 2) < .5) put(x, y - 1, z, s.trim.defaultBlockState());
            }
            for (int x = -5; x <= 5; x += 10) for (int z = -1; z <= 8; z += 9) {
                for (int h = 0; h < 7; h++) put(x, y + h, z, s.pillar.defaultBlockState());
                put(x - Integer.signum(x), y + 5, z, s.wall.defaultBlockState());
                hang(x - Integer.signum(x), y + 4, z);
            }
            spawner(0, y, 3, s.guard, "", 3, 1);
            sentry(-5, y, 3);
            sentry(5, y, 3);
            // the guard rooms: the brutes' den, and a store with a chest
            spawner(-16, y, 3, s.brute, "", 2, 1);
            hang(-13, y + 4, 0);
            hang(-13, y + 4, 7);
            for (int z = -1; z <= 8; z += 9) for (int x = -19; x <= -17; x++) put(x, y, z, Blocks.BONE_BLOCK.defaultBlockState());
            spawner(16, y, 0, r.nextBoolean() ? "hollow_mail" : s.guard, "", 2, 1);
            hang(13, y + 4, 0);
            hang(13, y + 4, 7);
            for (int z = 4; z <= 8; z++) if (z != 6) for (int h = 0; h < 3; h++) put(19, y + h, z, (r.nextInt(3) == 0 ? Blocks.BARREL : Blocks.BOOKSHELF).defaultBlockState());
            chest(19, y, 6, Direction.WEST, FindChests.RUIN);
            // the vault and its Keeper
            spawner(0, y, 17, s.keeper, s.name, 1, 0);
            for (int x = -5; x <= 5; x += 10) {
                hang(x, y + 5, 16);
                hang(x, y + 5, 21);
                for (int h = 0; h < 3; h++) put(x, y + h, 21, s.pillar.defaultBlockState());
            }
            for (int x = -2; x <= 2; x++) put(x, y - 1, 21, s.trim.defaultBlockState());
            vault(0, y, 21);
            // the way down, open to the sky at its top
            for (int i = 0; i <= DEEP; i++) {
                int z = -21 + i, step = gate - i;
                for (int x = -2; x <= 2; x++) {
                    boolean side = Math.abs(x) == 2;
                    for (int h = -2; h <= 5; h++) {
                        if (h == 5 && i < 5) continue;                       // no roof over the first steps
                        var b = side || h == 5 || h < -1 ? old() : h == -1 ? s.stairs.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH) : Blocks.AIR.defaultBlockState();
                        if (side && i < 5 && h > 1) continue;
                        put(x, step + h, z, b);
                    }
                }
                if (i % 5 == 4) hang(0, step + 4, z);
            }
            gate(gate);
            return true;
        }

        /** Two great broken posts and what is left of the arch between them, so the stair is seen from afar. */
        private void gate(int y) {
            for (int side = -1; side <= 1; side += 2) {
                int top = side < 0 ? 9 : 6 + r.nextInt(4);
                for (int x = 3; x <= 4; x++) for (int z = -22; z <= -21; z++) for (int h = -4; h < top; h++) put(side * x, y + h, z, h % 4 == 3 ? s.trim.defaultBlockState() : old());
            }
            for (int x = -4; x <= 1; x++) for (int z = -22; z <= -21; z++) put(x, y + 9, z, old());
            put(-3, y + 10, -22, s.light instanceof LanternBlock ? s.light.defaultBlockState() : Blocks.LANTERN.defaultBlockState());
            for (int x = -3; x <= 3; x++) for (int z = -23; z <= -22; z++) if (Math.abs(x) < 3) put(x, y - 1, z, s.floor.defaultBlockState());
        }

        /** A room: its walls are on the given lines, {@code high} blocks of air from its floor up. */
        private void room(int x0, int y, int z0, int x1, int z1, int high) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int h = -1; h <= high; h++) {
                boolean wall = x == x0 || x == x1 || z == z0 || z == z1 || h == high;
                boolean corner = (x == x0 || x == x1) && Math.floorMod(z - z0, 4) == 0 || (z == z0 || z == z1) && Math.floorMod(x - x0, 4) == 0;
                put(x, y + h, z, h < 0 ? s.floor.defaultBlockState() : !wall ? Blocks.AIR.defaultBlockState() : corner && h < high ? s.pillar.defaultBlockState()
                        : h == 3 && !(x == x0 && z == z0) ? s.trim.defaultBlockState() : old());                   // a band of colour runs round every hall
            }
        }

        private void passage(int x0, int y, int z, int x1, int high) {
            for (int x = x0; x <= x1; x++) for (int w = -2; w <= 2; w++) for (int h = -1; h <= high; h++)
                put(x, y + h, z + w, Math.abs(w) == 2 || h < 0 || h == high ? old() : Blocks.AIR.defaultBlockState());
        }

        /** Minecraft's trial spawner: more guards for more players, and half an hour's rest once they are beaten. */
        private void spawner(int x, int y, int z, String mob, String name, int count, int each) {
            boolean keeper = !name.isEmpty();
            var entity = new CompoundTag();
            entity.putString("id", "arcaneguilds:" + mob);
            if (keeper) {
                entity.putString("CustomName", "{\"text\":\"" + name + "\",\"color\":\"gold\"}");
                entity.putFloat("Health", 1000);
                var all = new ListTag();
                all.add(attribute("minecraft:generic.max_health", 1000));
                all.add(attribute("minecraft:generic.scale", mob.equals("weretiger") ? 1.7 : 1.35));
                all.add(attribute("minecraft:generic.attack_damage", 14));
                entity.put("attributes", all);
            }
            var data = new CompoundTag();
            data.put("entity", entity);
            var one = new CompoundTag();
            one.put("data", data);
            one.putInt("weight", 1);
            var mobs = new ListTag();
            mobs.add(one);
            var config = new CompoundTag();
            config.putInt("spawn_range", keeper ? 2 : 4);
            config.putFloat("total_mobs", count);
            config.putFloat("simultaneous_mobs", Math.min(2, count));
            config.putFloat("total_mobs_added_per_player", each);
            config.putFloat("simultaneous_mobs_added_per_player", each);
            config.putInt("ticks_between_spawn", 40);
            config.put("spawn_potentials", mobs);
            var loot = new CompoundTag();
            loot.putString("data", (keeper ? FindChests.KEY : net.minecraft.world.level.storage.loot.BuiltInLootTables.SPAWNER_TRIAL_CHAMBER_CONSUMABLES).location().toString());
            loot.putInt("weight", 1);
            var eject = new ListTag();
            eject.add(loot);
            config.put("loot_tables_to_eject", eject);
            var tag = new CompoundTag();
            tag.put("normal_config", config);
            tag.put("ominous_config", config.copy());
            tag.putInt("required_player_range", keeper ? 7 : 11);
            entity(x, y, z, Blocks.TRIAL_SPAWNER.defaultBlockState(), tag);
        }

        private static CompoundTag attribute(String id, double base) {
            var t = new CompoundTag();
            t.putString("id", id);
            t.putDouble("base", base);
            return t;
        }

        /** Minecraft's vault: every player may open it once, with the key the Keeper leaves. */
        private void vault(int x, int y, int z) {
            var config = new CompoundTag();
            config.putString("loot_table", FindChests.DUNGEON.location().toString());
            config.put("key_item", new ItemStack(Items.TRIAL_KEY).save(level.registryAccess()));
            var tag = new CompoundTag();
            tag.put("config", config);
            entity(x, y, z, Blocks.VAULT.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), tag);
        }

        private void entity(int x, int y, int z, BlockState state, CompoundTag tag) {
            put(x, y, z, state);
            var be = level.getBlockEntity(at.offset(x, y, z));
            if (be != null) {
                be.loadWithComponents(tag, level.registryAccess());
                be.setChanged();
            }
        }

        // ---- the parts ----

        private void put(int x, int y, int z, BlockState b) {
            var p = at.offset(x, y, z);
            if (level.getBlockState(p).is(Blocks.BEDROCK)) return;
            level.setBlock(p, b, Block.UPDATE_CLIENTS);
            if (b.getBlock() instanceof StairBlock) level.getChunk(p).markPosForPostprocessing(p);
        }

        private void air(int x, int y, int z) {
            put(x, y, z, Blocks.AIR.defaultBlockState());
        }

        private void clear(int x, int z, int high) {
            for (int y = 0; y < high; y++) if (!level.isEmptyBlock(at.offset(x, y, z))) air(x, y, z);
        }

        /** Walls and floors stand on something: a footing down to solid ground. */
        private void base(int x, int z, Block of, int deep) {
            for (int y = -1; y >= -deep; y--) put(x, y, z, of.defaultBlockState());
        }

        /** The wall's stone, here and there worn. */
        private BlockState old() {
            return (r.nextInt(4) == 0 ? s.worn : s.wall).defaultBlockState();
        }

        private static Direction inward(int x, int z) {
            return Math.abs(x) > Math.abs(z) ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
        }

        private void hang(int x, int y, int z) {
            put(x, y, z, s.light instanceof LanternBlock ? s.light.defaultBlockState().setValue(LanternBlock.HANGING, true) : s.light.defaultBlockState());
        }

        private void stand(int x, int y, int z) {
            put(x, y, z, s.wall.defaultBlockState());
            put(x, y + 1, z, s.light.defaultBlockState());
        }

        private void chest(int x, int y, int z, Direction face, ResourceKey<LootTable> table) {
            put(x, y, z, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face));
            RandomizableContainer.setBlockEntityLootTable(level, r, at.offset(x, y, z), table);
        }

        /** Fallen stones round about. */
        private void rubble(int count, int far) {
            for (int i = 0; i < count; i++) {
                double a = r.nextDouble() * Math.PI * 2, d = far + r.nextDouble() * 5;
                var g = ground(level, at.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)));
                if (Math.abs(g.getY() - at.getY()) > 4 || !QuestWorld.natural(level.getBlockState(g.below()))) continue;
                level.setBlock(g, old(), Block.UPDATE_CLIENTS);
                if (r.nextInt(3) == 0) level.setBlock(g.above(), old(), Block.UPDATE_CLIENTS);
            }
        }

        private void sentry(int x, int y, int z) {
            WildCamp.guard(level, WildMobs.beast(WildBeast.Kind.RUNE_SENTRY), at.offset(x, y, z), r);
        }

        /** {@code old}: what the place itself may have left to keep watch, one time in three, in place of the last guard. */
        private void guards(int count, int far, String old) {
            for (int i = 0; i < count; i++) {
                double a = Math.PI * 2 * i / count + .8;
                var spot = at.offset(Mth.floor(Math.cos(a) * far), 0, Mth.floor(Math.sin(a) * far));
                for (int up = 0; up < 4 && !level.isEmptyBlock(spot); up++) spot = spot.above();
                for (int down = 0; down < 6 && level.isEmptyBlock(spot.below()); down++) spot = spot.below();
                var type = EntityType.byString("arcaneguilds:" + (i == count - 1 && r.nextInt(3) == 0 ? old : i == 0 && r.nextInt(3) == 0 ? s.brute : s.guard)).orElse(null);
                if (type != null) WildCamp.guard(level, type, spot, r);
            }
        }
    }
}
