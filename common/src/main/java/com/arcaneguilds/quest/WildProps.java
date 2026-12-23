package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What stands about in the wild biomes ({@link WildLands}): rocks, crystals, giant trees, buttes, floating isles, ribs of old
 * beasts, ruins and pools. Everything keeps within 15 blocks of its spot, because land is made one chunk (and its neighbours) at a time.
 */
final class WildProps {
    private WildProps() {}

    /** Things that need room round them. */
    static boolean big(WildLands.Prop prop) {
        return switch (prop.kind()) {
            case "giant", "butte", "isle", "ribs", "ruin", "pool", "arch" -> true;
            default -> false;
        };
    }

    static void place(WorldGenLevel level, WildLands.Prop prop, BlockPos at, RandomSource r) {
        double size = Mth.lerp(r.nextDouble(), prop.from(), prop.to());
        switch (prop.kind()) {
            case "boulder" -> blob(level, prop.blocks(), at.getX() + .5, at.getY() + size * .25, at.getZ() + .5, size, r);
            case "spike" -> {                                               // a leaning crystal or pillar, with a small one at its foot
                spike(level, prop.blocks(), at, size, r);
                spike(level, prop.blocks(), ground(level, at.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2)), size * .45, r);
            }
            case "snag" -> snag(level, prop.blocks(), at, size, r);
            case "arch" -> arch(level, prop.blocks(), at, size, r);
            case "cluster" -> {                                             // a fan of crystals round a tall one
                spike(level, prop.blocks(), at, size, r);
                for (int i = 0, n = 5 + r.nextInt(3); i < n; i++) {
                    double a = Math.PI * 2 * i / n + r.nextDouble() * .6, d = 2.5 + r.nextDouble() * 3;
                    spike(level, prop.blocks(), ground(level, at.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d))), size * (.3 + .35 * r.nextDouble()), a, .35 + r.nextDouble() * .3);
                }
            }
            case "giant" -> giant(level, prop.blocks(), at, size, r);
            case "butte" -> butte(level, prop.blocks(), at, size, r);
            case "isle" -> isle(level, prop.blocks(), at, size, r);
            case "ribs" -> ribs(level, prop.blocks()[0], at, size, r);
            case "ruin" -> ruin(level, prop.blocks(), at, size, r);
            case "pool" -> pool(level, prop.blocks(), at, size, r);
            case "log" -> log(level, prop.blocks(), at, size, r);
            case "meadow" -> meadow(level, prop.blocks(), at, size, r);
            case "tuft" -> set(level, at, prop.blocks()[r.nextInt(prop.blocks().length)]);
            default -> throw new IllegalArgumentException("no such thing in the wild: " + prop.kind());
        }
    }

    private static BlockPos ground(WorldGenLevel level, BlockPos p) {
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, p);
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        if (QuestWorld.natural(level.getBlockState(p))) level.setBlock(p, s, Block.UPDATE_CLIENTS);
    }

    /** Rock in layers: the same block all along one height, so it doesn't look like static. */
    private static BlockState layer(BlockState[] blocks, double y) {
        return blocks[Math.floorMod((int) Math.floor(y / 2.2), blocks.length)];
    }

    private static void blob(WorldGenLevel level, BlockState[] blocks, double x, double y, double z, double size, RandomSource r) {
        double a = 1 + r.nextDouble() * .4, b = 1 + r.nextDouble() * .4;
        int n = Mth.ceil(size * 1.4);
        for (var p : BlockPos.betweenClosed(BlockPos.containing(x - n, y - n, z - n), BlockPos.containing(x + n, y + n, z + n))) {
            double dx = (p.getX() + .5 - x) / a, dy = (p.getY() + .5 - y) * 1.2, dz = (p.getZ() + .5 - z) / b;
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) < size - r.nextDouble() * .5) set(level, p, layer(blocks, p.getY() + (p.getX() + p.getZ()) * .3));
        }
    }

    private static void spike(WorldGenLevel level, BlockState[] blocks, BlockPos at, double high, RandomSource r) {
        spike(level, blocks, at, high, r.nextDouble() * Math.PI * 2, r.nextDouble() * .3);
    }

    private static void spike(WorldGenLevel level, BlockState[] blocks, BlockPos at, double high, double a, double lean) {
        double thick = .7 + high * .13;
        for (int y = -3; y <= high; y++) {
            double q = thick * (1 - Math.max(0, y) / (high + 1)), x = at.getX() + .5 + Math.cos(a) * lean * y, z = at.getZ() + .5 + Math.sin(a) * lean * y;
            int n = Mth.ceil(q);
            for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++)
                if (Math.hypot(dx, dz) <= q) set(level, BlockPos.containing(x + dx, at.getY() + y, z + dz), layer(blocks, at.getY() + y));
        }
    }

    private static void snag(WorldGenLevel level, BlockState[] blocks, BlockPos at, double high, RandomSource r) {
        double a = r.nextDouble() * Math.PI * 2, lean = r.nextDouble() * .25;
        limb(level, blocks[0], at.getX() + .5, at.getY() - 1, at.getZ() + .5, a, lean, high + 1, Direction.Axis.Y);
        for (int i = 0, n = 3 + r.nextInt(3); i < n; i++) {
            double y = high * (.45 + .5 * i / n), b = a + 2.4 * i;
            limb(level, blocks[0], at.getX() + .5 + Math.cos(a) * lean * y, at.getY() + y, at.getZ() + .5 + Math.sin(a) * lean * y, b, 1.3, 2 + r.nextInt(2),
                    Math.abs(Math.cos(b)) > .7 ? Direction.Axis.X : Direction.Axis.Z);
        }
    }

    private static void limb(WorldGenLevel level, BlockState wood, double x, double y, double z, double a, double lean, double up, Direction.Axis axis) {
        var s = wood.hasProperty(RotatedPillarBlock.AXIS) ? wood.setValue(RotatedPillarBlock.AXIS, axis) : wood;
        for (double t = 0; t <= up; t += .4) set(level, BlockPos.containing(x + Math.cos(a) * lean * t, y + t, z + Math.sin(a) * lean * t), s);
    }

    private static void arch(WorldGenLevel level, BlockState[] blocks, BlockPos at, double size, RandomSource r) {
        double a = r.nextDouble() * Math.PI, end = r.nextInt(3) == 0 ? .72 : 1;      // some have fallen in
        for (double t = -.12; t <= 1.12 * end; t += .03) {
            double u = Math.cos(t * Math.PI) * size, y = at.getY() + Math.sin(t * Math.PI) * size * 1.15;
            double x = at.getX() + .5 + Math.cos(a) * u, z = at.getZ() + .5 + Math.sin(a) * u, q = 1.5 - .5 * Math.sin(Math.max(0, t) * Math.PI);
            for (var p : BlockPos.betweenClosed(BlockPos.containing(x - 1, y - 1, z - 1), BlockPos.containing(x + 1, y + 1, z + 1)))
                if (p.getCenter().distanceTo(new net.minecraft.world.phys.Vec3(x, y, z)) < q) set(level, p, layer(blocks, p.getY()));
        }
    }

    /** Whether the ground is level enough to stand something wide on. */
    static boolean level(WorldGenLevel level, BlockPos at, int reach, int step) {
        for (int dx = -reach; dx <= reach; dx += reach)
            for (int dz = -reach; dz <= reach; dz += reach) {
                var g = ground(level, at.offset(dx, 0, dz));
                if (Math.abs(g.getY() - at.getY()) > step || !level.getFluidState(g).isEmpty()) return false;
            }
        return true;
    }

    /** A tree as wide as a cottage, with roots, great boughs and layered crowns. Blocks: wood, leaves, and what glows or lies among them. */
    private static void giant(WorldGenLevel level, BlockState[] b, BlockPos at, double high, RandomSource r) {
        if (!level(level, at, 4, 4) || at.getY() + high + 8 > level.getMaxBuildHeight()) return;
        double thick = high * .085, bend = r.nextDouble() * Math.PI * 2;
        double x = at.getX() + .5, z = at.getZ() + .5;
        boolean fir = b[1].is(net.minecraft.world.level.block.Blocks.SPRUCE_LEAVES);
        for (int y = -4; y <= high; y++) {
            double t = Math.max(0, y) / high, q = Math.max(.8, thick * (1 - .62 * t) + (y < 5 ? (5 - y) * .22 : 0)), sway = Math.sin(t * 2.4) * high * .05;
            disc(level, b[0], x + Math.cos(bend) * sway, at.getY() + y, z + Math.sin(bend) * sway, q);
        }
        for (int i = 0; i < 6; i++) {                                       // roots
            double a = i * Math.PI / 3 + r.nextDouble() * .5, far = thick + 3 + r.nextInt(3);
            for (double d = thick * .6; d < far; d += .5) {
                var g = ground(level, BlockPos.containing(x + Math.cos(a) * d, at.getY(), z + Math.sin(a) * d));
                if (Math.abs(g.getY() - at.getY()) < 6) for (int y = -2; y < (far - d) * .6; y++) wood(level, b[0], g.above(y), Direction.Axis.Y);
            }
        }
        if (fir) {                                                          // skirts of needles, snow on top of each
            for (double y = high * .3; y <= high + 3; y += 3.2) {
                double q = (1 - (y - high * .3) / (high * .7 + 4)) * 9 + 1.6;
                for (int k = 0; k < 3; k++) leaves(level, b, x, at.getY() + y - k, z, q * (.55 + .22 * k), .7, r, k == 0);
            }
            return;
        }
        int boughs = 5 + r.nextInt(3);
        for (int i = 0; i < boughs; i++) {
            double t = .45 + .5 * i / boughs, a = bend + i * 2.4 + r.nextDouble() * .4, far = 9.5 * (1.15 - .55 * t), y = at.getY() + high * t, sway = Math.sin(t * 2.4) * high * .05;
            double bx = x + Math.cos(bend) * sway, bz = z + Math.sin(bend) * sway;
            for (double d = 0; d <= far; d += .4) {
                var p = BlockPos.containing(bx + Math.cos(a) * d, y + d * .45, bz + Math.sin(a) * d);
                var axis = Math.abs(Math.cos(a)) > .7 ? Direction.Axis.X : Direction.Axis.Z;
                wood(level, b[0], p, axis);
                if (d < far * .5) wood(level, b[0], p.above(), axis);
            }
            double q = Math.min(5.5, 14 - far) * (.8 + .25 * r.nextDouble());
            leaves(level, b, bx + Math.cos(a) * far, y + far * .45 + 1, bz + Math.sin(a) * far, q, .55, r, false);
        }
        double sway = Math.sin(2.4) * high * .05;
        leaves(level, b, x + Math.cos(bend) * sway, at.getY() + high + 2, z + Math.sin(bend) * sway, 7, .6, r, false);
    }

    private static void wood(WorldGenLevel level, BlockState wood, BlockPos p, Direction.Axis axis) {
        set(level, p, wood.hasProperty(RotatedPillarBlock.AXIS) ? wood.setValue(RotatedPillarBlock.AXIS, axis) : wood);
    }

    private static void disc(WorldGenLevel level, BlockState s, double x, double y, double z, double q) {
        int n = Mth.ceil(q);
        for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) if (Math.hypot(dx, dz) <= q) set(level, BlockPos.containing(x + dx, y, z + dz), s);
    }

    /** A cloud of leaves, flat underneath and thinning at the rim, with lights (the third block) hanging in it. */
    private static void leaves(WorldGenLevel level, BlockState[] b, double x, double y, double z, double q, double flat, RandomSource r, boolean capped) {
        int n = Mth.ceil(q);
        for (int dy = -Mth.ceil(q * flat * .5); dy <= q * flat; dy++)
            for (int dx = -n; dx <= n; dx++)
                for (int dz = -n; dz <= n; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz + Mth.square(dy / flat));
                    if (d > q - r.nextDouble() * 1.3) continue;
                    var p = BlockPos.containing(x + dx, y + dy, z + dz);
                    if (!level.isEmptyBlock(p)) continue;
                    boolean light = !capped && d > q * .4 && b[2].getLightEmission() > 0 && r.nextInt(90) == 0;
                    level.setBlock(p, light || capped && d > q * .8 && b[2].is(net.minecraft.tags.BlockTags.SNOW) ? b[2] : b[1], Block.UPDATE_CLIENTS);
                }
    }

    /** A sheer table of layered rock. Blocks: its top, then the layers. */
    private static void butte(WorldGenLevel level, BlockState[] b, BlockPos at, double size, RandomSource r) {
        double wide = size, deep = size * (.65 + .35 * r.nextDouble()), high = size * 1.4 + r.nextInt(9), turn = r.nextDouble() * Math.PI, cos = Math.cos(turn), sin = Math.sin(turn);
        double[] rough = new double[4];
        for (int i = 0; i < 4; i++) rough[i] = r.nextDouble() * 6.28;
        int n = Mth.ceil(Math.min(15, size * 1.25));
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++) {
                double u = (dx * cos + dz * sin) / wide, v = (dz * cos - dx * sin) / deep, a = Math.atan2(v, u);
                double d = Math.hypot(u, v) * (1 + .1 * Math.sin(3 * a + rough[0]) + .07 * Math.sin(7 * a + rough[1]) + .04 * Math.sin(13 * a + rough[2]));
                if (d > 1.15) continue;
                double top = d < .82 ? high + Math.sin(dx * .4 + rough[3]) : d < .95 ? high * .62 : d < 1.05 ? high * .3 : 2;   // it steps down in ledges
                var g = ground(level, at.offset(dx, 0, dz));
                int foot = Math.min(g.getY(), at.getY()) - 2;
                if (at.getY() - g.getY() > 9) continue;
                for (int y = foot; y <= at.getY() + top; y++) {
                    var p = new BlockPos(at.getX() + dx, y, at.getZ() + dz);
                    set(level, p, y + 1 > at.getY() + top ? b[0] : b[1 + Math.floorMod(Mth.floor((y + Math.sin(dx * .15 + dz * .1)) / 2.3), b.length - 1)]);
                }
            }
    }

    /** An isle hanging in the sky, green on top, with a shrub on it and its last block's lumps below. Blocks: top, rock, vein. */
    private static void isle(WorldGenLevel level, BlockState[] b, BlockPos at, double size, RandomSource r) {
        double y0 = at.getY() + 24 + r.nextInt(16), bend = r.nextDouble() * 6.28;
        if (y0 + 14 > level.getMaxBuildHeight()) return;
        int n = Mth.ceil(Math.min(15, size * 1.15));
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++) {
                double a = Math.atan2(dz, dx), d = Math.hypot(dx, dz) / size * (1 + .13 * Math.sin(3 * a + bend) + .06 * Math.sin(8 * a));
                if (d > 1) continue;
                double top = 1.8 * Math.sqrt(1 - d), down = size * 1.15 * Math.pow(1 - d, .75) * (.8 + .35 * Math.abs(Math.sin(dx * .9 + bend) * Math.cos(dz * .8)));
                for (int y = -(int) down; y <= top; y++)
                    set(level, BlockPos.containing(at.getX() + dx, y0 + y, at.getZ() + dz), y > top - 1 ? b[0] : (dx * 5 + dz * 3 + y * 7 & 15) == 3 ? b[2] : b[1]);
            }
        var top = ground(level, at);
        if (Math.abs(top.getY() - y0) > 5) return;
        var oak = net.minecraft.world.level.block.Blocks.OAK_LOG.defaultBlockState();
        var leaf = net.minecraft.world.level.block.Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
        leaves(level, new BlockState[]{oak, leaf, leaf}, at.getX(), top.getY() + 5, at.getZ(), size * .42, .65, r, false);
        for (int y = 0; y < 6; y++) level.setBlock(top.above(y), oak, Block.UPDATE_CLIENTS);
    }

    /** The ribs and spine of something that died here long ago. */
    private static void ribs(WorldGenLevel level, BlockState bone, BlockPos at, double size, RandomSource r) {
        if (!level(level, at, 9, 4)) return;
        double a = r.nextDouble() * Math.PI, cos = Math.cos(a), sin = Math.sin(a);
        for (int i = -4; i <= 4; i++) {
            double along = i * 2.7, q = size * (1 - .045 * i * i) * .8;
            boolean broken = r.nextInt(5) == 0;
            for (double t = -.15; t <= 1.15; t += .035) {
                if (broken && t > .3 && t < .75) continue;
                double u = Math.cos(t * Math.PI) * q * .85, y = Math.sin(t * Math.PI) * q * 1.25;
                if (Math.abs(along * cos - u * sin) > 15 || Math.abs(along * sin + u * cos) > 15) continue;
                var p = BlockPos.containing(at.getX() + .5 + along * cos - u * sin, at.getY() + y, at.getZ() + .5 + along * sin + u * cos);
                wood(level, bone, p, y > q ? Direction.Axis.X : Direction.Axis.Y);
                if (t > .3 && t < .7) wood(level, bone, p.above(), Direction.Axis.X);
            }
        }
        for (double d = -12; d <= 12; d += .5) {
            var p = BlockPos.containing(at.getX() + .5 + d * cos, at.getY() + size * (1 - .006 * d * d) + 1, at.getZ() + .5 + d * sin);
            wood(level, bone, p, Math.abs(cos) > .7 ? Direction.Axis.X : Direction.Axis.Z);
        }
    }

    /** What is left of a round tower, its fallen stones, and two pillars by the way in. */
    private static void ruin(WorldGenLevel level, BlockState[] b, BlockPos at, double size, RandomSource r) {
        if (!level(level, at, 6, 3)) return;
        double q = size * .6 + 1, lean = r.nextDouble() * 6.28;
        int n = Mth.ceil(q);
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++) {
                double d = Math.hypot(dx, dz), a = Math.atan2(dz, dx);
                if (d > q) continue;
                int high = d < q - 1.2 ? -1 : (int) (size * (1 + .55 * Math.cos(a - lean)) + r.nextInt(2));
                if (Math.abs(Mth.wrapDegrees(Math.toDegrees(a - lean - Math.PI))) < 24) high = -1;          // the doorway
                for (int y = -3; y <= high; y++) if (y < 3 || r.nextInt(14) > 0) set(level, at.offset(dx, y, dz), b[r.nextInt(b.length)]);
            }
        for (int i = 0; i < 9; i++) {
            double a = r.nextDouble() * 6.28, d = q + 2 + r.nextInt(5);
            set(level, ground(level, at.offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d))), b[r.nextInt(b.length)]);
        }
        for (int side = -1; side <= 1; side += 2) {
            double a = lean + Math.PI + side * .45;
            var g = ground(level, at.offset((int) (Math.cos(a) * (q + 4)), 0, (int) (Math.sin(a) * (q + 4))));
            for (int y = -1, high = 3 + r.nextInt(4); y < high; y++) set(level, g.above(y), b[0]);
        }
    }

    /** A still pool with a rim of stone. Blocks: the rim, and what lies in it here and there. */
    private static void pool(WorldGenLevel level, BlockState[] b, BlockPos at, double size, RandomSource r) {
        int n = Mth.ceil(size + 2);
        if (!level(level, at, n, 1)) return;
        double bend = r.nextDouble() * 6.28;
        int surface = at.getY() - 1;
        for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) if (ground(level, at.offset(dx, 0, dz)).getY() < surface) return;
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++) {
                double d = Math.hypot(dx, dz) * (1 + .13 * Math.sin(3 * Math.atan2(dz, dx) + bend)) - size;
                if (d > 1.6) continue;
                int deep = d > 0 ? 0 : 1 + (int) Math.min(2, -d * .8);
                for (int y = -deep - 1; y <= 3; y++) {
                    var p = new BlockPos(at.getX() + dx, surface + y, at.getZ() + dz);
                    if (d > 0 && y > 0) break;
                    set(level, p, y > 0 ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : d <= 0 && y > -deep ? net.minecraft.world.level.block.Blocks.WATER.defaultBlockState()
                            : b[r.nextInt(5) == 0 ? 1 : 0]);
                }
            }
    }

    /** A fallen trunk. Blocks: the wood, and what grows on it. */
    private static void log(WorldGenLevel level, BlockState[] b, BlockPos at, double size, RandomSource r) {
        boolean x = r.nextBoolean();
        var way = x ? Direction.EAST : Direction.SOUTH;
        for (int i = 0; i < size; i++)
            for (int side = 0; side < 2; side++) {
                var p = at.relative(way, i).relative(way.getClockWise(), side);
                if (Math.abs(ground(level, p).getY() - at.getY()) > 2) return;
                wood(level, b[0], p, way.getAxis());
                if (i > 0 && i < size - 1) wood(level, b[0], p.above(), way.getAxis());
                if (i > 1 && i < size - 2 && r.nextInt(3) == 0 && b[1].canSurvive(level, p.above(2))) set(level, p.above(2), b[1]);
            }
    }

    /** A drift of one kind of flower, as gardeners plant them. */
    private static void meadow(WorldGenLevel level, BlockState[] b, BlockPos at, double size, RandomSource r) {
        var flower = b[r.nextInt(b.length)];
        int n = Mth.ceil(size);
        for (int dx = -n; dx <= n; dx++)
            for (int dz = -n; dz <= n; dz++) {
                if (Math.hypot(dx, dz) > size || r.nextInt(100) > 62) continue;
                var p = ground(level, at.offset(dx, 0, dz));
                if (Math.abs(p.getY() - at.getY()) < 7 && level.isEmptyBlock(p) && flower.canSurvive(level, p)) level.setBlock(p, flower, Block.UPDATE_CLIENTS);
            }
    }
}
