package com.arcaneguilds.world.edolas.finale;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.XBallItem;
import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.MagicReserves;
import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import com.arcaneguilds.world.edolas.raid.Raid;
import com.arcaneguilds.world.edolas.sky.SkyData;
import com.arcaneguilds.world.edolas.sky.SkyIslands;
import com.arcaneguilds.world.edolas.sky.SkyShape;
import com.arcaneguilds.world.edolas.vehicle.LacrimaEngineItem;
import com.arcaneguilds.world.edolas.finale.FinaleRules.Kind;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * E4.4: the finale, Reverse Anima. When the Magic Reserves run dry (or on a date staff pick) staff are told it's
 * ready; it never runs by itself. Staff run it with {@code /edolas finale run}, then {@code run confirm} within a
 * minute (after taking a backup: {@code server/README.md} has the restore steps).
 *
 * <p>It's a staff world script, worked through a few columns a tick so a live server keeps up:
 * <ol>
 *   <li>The Lacrima Isle and the farm isle fall: cleared from the sky, leaving craters and rubble on the land below.</li>
 *   <li>Extalia is left in ruins where it floats: glass gone, bricks cracked and mossy, timber and cloth half gone.</li>
 *   <li>The Exceed move to a village of round huts in the Overworld, at the spot staff set.</li>
 *   <li>Every lacrima relic is drained: it keeps its name, gains a line saying why, and does nothing.</li>
 * </ol>
 */
public final class Finale {
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    static final int SET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final String SETTLER_TAG = "arcaneguilds_exceed_settler";
    static final long TICKS_PER_HOUR = 20L * 60 * 60;

    private Finale() {}

    enum Stage { FALL, RUIN, VILLAGE, SETTLE, DONE }

    /** A run in progress: the isles to fell and ruin, walked column by column. */
    static final class Job {
        final ServerLevel edolas;
        final List<SkyIslands.Isle> isles;
        final @Nullable ServerPlayer by;
        Stage stage = Stage.FALL;
        int isle, dx, dz, moved;

        Job(ServerLevel edolas, List<SkyIslands.Isle> isles, @Nullable ServerPlayer by) {
            this.edolas = edolas;
            this.isles = isles;
            this.by = by;
            first();
        }

        /** Points at the first isle of the current stage's kind (falling isles, or Extalia). */
        void first() {
            while (isle < isles.size() && !wanted(isles.get(isle))) isle++;
            if (isle < isles.size()) {
                int r = reach(isles.get(isle));
                dx = -r;
                dz = -r;
            }
        }

        boolean wanted(SkyIslands.Isle i) {
            return stage == Stage.FALL ? i.kind() != SkyIslands.Kind.EXTALIA : i.kind() == SkyIslands.Kind.EXTALIA;
        }

        /** Works {@code budget} columns of the current stage. True when that stage is done. */
        boolean work(int budget) {
            while (budget-- > 0 && isle < isles.size()) {
                var i = isles.get(isle);
                if (stage == Stage.FALL) fall(edolas, i, dx, dz);
                else ruinColumn(edolas, i, dx, dz);
                int r = reach(i);
                if (++dx > r) {
                    dx = -r;
                    if (++dz > r) {
                        isle++;
                        first();
                    }
                }
            }
            return isle >= isles.size();
        }

        void next(Stage s) {
            stage = s;
            isle = 0;
            first();
        }
    }

    private static @Nullable Job job;
    private static long confirmBy = -1;
    private static @Nullable UUID confirmer;
    private static boolean loaded;

    static int reach(SkyIslands.Isle i) {
        // The rim rubble and crater run a little past the isle's own edge.
        return (int) Math.ceil(i.shape().radius() * 1.3) + 2;
    }

    public static boolean running() {
        return job != null;
    }

    /** Forgets cached state (server stop). */
    public static void reset() {
        job = null;
        confirmBy = -1;
        confirmer = null;
        loaded = false;
        Charges.setOver(false);
    }

    // ---- the clock ----

    public static void tick(MinecraftServer server) {
        var d = FinaleData.get(server);
        if (!loaded) {
            loaded = true;
            Charges.setOver(d.done);
        }
        if (job != null) {
            step(server, d);
            return;
        }
        if (server.getTickCount() % 100 != 0) return;
        if (d.done) {
            drainOnline(server);
            if (server.getTickCount() % 200 == 0) sendExceedAway(server);
            return;
        }
        long now = server.overworld().getGameTime();
        boolean dated = d.date >= 0;
        var act = dated
                ? (now >= d.date && !d.ready ? FinaleRules.Action.READY
                   : now >= d.date - 24 * TICKS_PER_HOUR && !d.warned ? FinaleRules.Action.WARN : FinaleRules.Action.NONE)
                : FinaleRules.trigger(MagicReserves.get(server).percent(), d.warned, d.ready);
        switch (act) {
            case WARN -> {
                d.warned = true;
                d.setDirty();
                everyone(server, Component.literal("[Edolas] The lacrima is almost gone. Within a day the Rift will turn back on itself, "
                        + "and Edolas will lose its magic for good.").withStyle(ChatFormatting.DARK_AQUA));
            }
            case READY -> {
                d.warned = true;
                d.ready = true;
                d.setDirty();
                staff(server, "[Edolas] The finale is ready. Take a backup, then /edolas finale run. It never starts on its own.");
            }
            case NONE -> {}
        }
    }

    private static void step(MinecraftServer server, FinaleData d) {
        var j = job;
        switch (j.stage) {
            case FALL -> {
                if (j.work(FinaleRules.FALL_COLUMNS)) {
                    everyone(server, Component.literal("[Edolas] The Lacrima Isle breaks from the sky and falls.").withStyle(ChatFormatting.AQUA));
                    j.next(Stage.RUIN);
                }
            }
            case RUIN -> {
                if (j.work(FinaleRules.RUIN_COLUMNS)) j.next(Stage.VILLAGE);
            }
            case VILLAGE -> {
                if (d.village != null) buildVillage(server.overworld(), d.village);
                else staff(server, "[Edolas] No village spot set (/edolas finale village), so the Exstallians won't settle. Set one and run /edolas finale settle.");
                j.stage = Stage.SETTLE;
            }
            case SETTLE -> {
                if (d.village != null) {
                    d.settled = settle(server.overworld(), d.village, FinaleRules.settlers(j.moved));
                    d.setDirty();
                }
                j.stage = Stage.DONE;
            }
            case DONE -> {
                job = null;
                d.done = true;
                d.ready = true;
                d.setDirty();
                MagicReserves.get(server).set(server, 0);
                Charges.setOver(true);
                drainOnline(server);
                everyone(server, Component.literal("[Edolas] The Rift has reversed. Edolas's magic is gone. Extalia stands in ruins, "
                        + "and the Exstallians have come to our world to start again.").withStyle(ChatFormatting.GOLD));
                LOG.info("[Finale] Done: {} Exstallians moved, {} settled at {}", j.moved, d.settled, d.village);
            }
        }
    }

    /** Starts the run. False (with the reasons) if it can't. */
    public static boolean start(MinecraftServer server, @Nullable ServerPlayer by, List<String> why) {
        var d = FinaleData.get(server);
        if (d.done) why.add("The finale has already run on this server.");
        if (job != null) why.add("It's already running.");
        ServerLevel edolas = server.getLevel(Edolas.LEVEL);
        if (edolas == null) why.add("Edolas isn't loaded.");
        var sky = SkyData.get(server);
        var meta = SkyIslands.meta(server);
        if (!sky.built || sky.extalia == null || meta == null) why.add("Extalia hasn't been raised (/edolas sky build).");
        if (!why.isEmpty()) return false;
        if (Raid.active()) Raid.stop(edolas);
        var j = new Job(edolas, SkyIslands.isles(meta, sky.extalia), by);
        j.moved = sendExceedAway(server);
        job = j;
        for (ServerPlayer p : edolas.players())
            edolas.playSound(null, p.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.AMBIENT, 0.6f, 0.5f);
        everyone(server, Component.literal("[Edolas] The Rift is reversing. The lacrima is draining out of Edolas.").withStyle(ChatFormatting.AQUA));
        LOG.info("[Finale] Started by {}", by == null ? "the server" : by.getGameProfile().getName());
        return true;
    }

    // ---- the falling isles ----

    /** Clears one column of a falling isle and leaves its crater (with rubble) on the land below. */
    static void fall(ServerLevel level, SkyIslands.Isle isle, int dx, int dz) {
        SkyShape s = isle.shape();
        BlockPos c = isle.centre();
        int x = c.getX() + dx, z = c.getZ() + dz;
        level.getChunk(x >> 4, z >> 4);
        var pos = new BlockPos.MutableBlockPos();
        int top = s.top(dx, dz);
        if (top != SkyShape.NONE) {
            int from = c.getY() + s.bottom(dx, dz) - 1, to = Math.min(level.getMaxBuildHeight() - 1, c.getY() + top + FinaleRules.CLEAR_ABOVE);
            for (int y = from; y <= to; y++) {
                pos.set(x, y, z);
                if (!level.getBlockState(pos).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), SET);
            }
        }
        crater(level, x, z, s.reach(dx, dz), s.radius(), isle.kind() == SkyIslands.Kind.LACRIMA);
    }

    /** The mark a fallen isle leaves at (x, z), {@code t} of the way out from its centre. */
    static void crater(ServerLevel level, int x, int z, double t, int radius, boolean crystal) {
        if (t >= 1.3) return;
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
        if (ground <= level.getMinBuildHeight() + 4) return;
        var pos = new BlockPos.MutableBlockPos(x, ground, z);
        int depth = FinaleRules.craterDepth(t, radius);
        for (int i = 0; i < depth; i++) {
            pos.setY(ground - i);
            if (!level.getBlockState(pos).hasBlockEntity()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), SET);
        }
        // Rubble: scattered through the bowl, heaped at the rim.
        double roll = FinaleRules.roll(x, 0, z, 41);
        double chance = t < 1 ? 0.18 : 0.35 * (1.3 - t) / 0.3;
        int floor = ground - depth;
        pos.setY(floor);
        if (depth > 0 && !level.getBlockState(pos).isAir() && roll < 0.45) level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), SET);
        if (roll >= chance) return;
        pos.setY(floor + 1);
        if (!level.getBlockState(pos).canBeReplaced()) return;
        level.setBlock(pos, rubble(roll / chance, crystal), SET);
        if (t >= 1 && roll < chance * 0.3) {
            pos.setY(floor + 2);
            if (level.getBlockState(pos).canBeReplaced()) level.setBlock(pos, Blocks.COBBLESTONE.defaultBlockState(), SET);
        }
    }

    static BlockState rubble(double r, boolean crystal) {
        if (crystal && r < 0.25) return Blocks.TINTED_GLASS.defaultBlockState();  // dead lacrima: dark, empty crystal
        if (r < 0.45) return Blocks.COBBLESTONE.defaultBlockState();
        if (r < 0.65) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        if (r < 0.85) return Blocks.GRAVEL.defaultBlockState();
        return Blocks.TUFF.defaultBlockState();
    }

    // ---- the ruin of Extalia ----

    static void ruinColumn(ServerLevel level, SkyIslands.Isle isle, int dx, int dz) {
        SkyShape s = isle.shape();
        if (s.top(dx, dz) == SkyShape.NONE && s.reach(dx, dz) > 1.15) return;
        BlockPos c = isle.centre();
        int x = c.getX() + dx, z = c.getZ() + dz;
        level.getChunk(x >> 4, z >> 4);
        var pos = new BlockPos.MutableBlockPos();
        int from = c.getY() - s.depth() - 4, to = Math.min(level.getMaxBuildHeight() - 1, c.getY() + FinaleRules.CLEAR_ABOVE);
        // Top down, so a caved-in roof is gone before the walls under it are looked at.
        for (int y = to; y >= from; y--) ruin(level, pos.set(x, y, z), c.getY());
    }

    /** Ruins one block (public so GameTests can ruin a small build). Containers and other block entities are kept. */
    public static void ruin(ServerLevel level, BlockPos pos) {
        ruin(level, pos, pos.getY());
    }

    /** Ruins one block of a build whose ground is at {@code groundY}. */
    public static void ruin(ServerLevel level, BlockPos pos, int groundY) {
        BlockState st = level.getBlockState(pos);
        if (st.isAir() || st.hasBlockEntity()) return;
        Kind kind = kind(st);
        int x = pos.getX(), y = pos.getY(), z = pos.getZ();
        boolean built = kind == Kind.BRICK || kind == Kind.WOOD || kind == Kind.CLOTH || kind == Kind.GLASS;
        // Whole cells of building cave in, more of them higher up.
        if (built && y > groundY && FinaleRules.collapsed(FinaleRules.roll(x >> 2, y >> 2, z >> 2, 13), y - groundY)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), SET);
            return;
        }
        boolean scarred = FinaleRules.roll(x >> 3, 0, z >> 3, 29) < FinaleRules.SCAR_SHARE;
        var r = FinaleRules.ruin(kind, FinaleRules.roll(x, y, z, 7), scarred);
        BlockState to = switch (r) {
            case KEEP -> null;
            case REMOVE -> Blocks.AIR.defaultBlockState();
            case CRACK -> cracked(st);
            case MOSS -> mossy(st);
            case COARSE -> Blocks.COARSE_DIRT.defaultBlockState();
            case SCORCH -> kind == Kind.GRASS ? Blocks.PODZOL.defaultBlockState()
                    : st.isCollisionShapeFullBlock(level, pos) ? Blocks.BLACKSTONE.defaultBlockState()
                    : kind == Kind.WOOD ? Blocks.AIR.defaultBlockState() : null;
        };
        if (to != null && to != st) level.setBlock(pos, to, SET);
    }

    static Kind kind(BlockState st) {
        if (st.is(Blocks.GRASS_BLOCK)) return Kind.GRASS;
        if (st.is(BlockTags.LEAVES)) return Kind.LEAVES;
        if (st.is(BlockTags.WOOL) || st.is(BlockTags.WOOL_CARPETS)) return Kind.CLOTH;
        if (st.is(BlockTags.PLANKS) || st.is(BlockTags.LOGS) || st.is(BlockTags.WOODEN_STAIRS) || st.is(BlockTags.WOODEN_SLABS)
                || st.is(BlockTags.WOODEN_FENCES) || st.is(BlockTags.WOODEN_DOORS) || st.is(BlockTags.WOODEN_TRAPDOORS)) return Kind.WOOD;
        String path = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
        if (path.contains("glass")) return Kind.GLASS;
        if (path.contains("brick") || path.contains("quartz") || path.contains("smooth_sandstone") || path.contains("cut_sandstone")
                || path.contains("polished") || path.contains("terracotta") || path.contains("concrete") || path.contains("_wall")
                || path.contains("gold_block") || path.contains("calcite")) return Kind.BRICK;
        return Kind.OTHER;
    }

    static @Nullable BlockState cracked(BlockState st) {
        if (st.is(Blocks.STONE_BRICKS)) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        if (st.is(Blocks.DEEPSLATE_BRICKS)) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        if (st.is(Blocks.POLISHED_BLACKSTONE_BRICKS)) return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        if (st.is(Blocks.NETHER_BRICKS)) return Blocks.CRACKED_NETHER_BRICKS.defaultBlockState();
        if (st.is(Blocks.SMOOTH_SANDSTONE) || st.is(Blocks.CUT_SANDSTONE)) return Blocks.SANDSTONE.defaultBlockState();
        if (st.is(Blocks.QUARTZ_BLOCK) || st.is(Blocks.QUARTZ_BRICKS)) return Blocks.CALCITE.defaultBlockState();
        return null;
    }

    static @Nullable BlockState mossy(BlockState st) {
        if (st.is(Blocks.STONE_BRICKS)) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        if (st.is(Blocks.COBBLESTONE)) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        return cracked(st);
    }

    // ---- the Exceed ----

    /** Takes the Exceed out of loaded Edolas (they've left for Earth Land). Returns how many went. */
    static int sendExceedAway(MinecraftServer server) {
        ServerLevel edolas = server.getLevel(Edolas.LEVEL);
        if (edolas == null) return 0;
        var gone = edolas.getEntities(MobsRegistry.EXCEED_CITIZEN.get(), e -> true);
        gone.forEach(e -> e.discard());
        return gone.size();
    }

    /** Builds the Exceed Village around {@code centre} (on the ground there): a plaza and a ring of round huts. */
    public static int buildVillage(ServerLevel level, BlockPos centre) {
        level.getChunk(centre.getX() >> 4, centre.getZ() >> 4);
        int gy = surface(level, centre.getX(), centre.getZ());
        plaza(level, new BlockPos(centre.getX(), gy, centre.getZ()));
        int built = 0;
        for (int[] o : FinaleRules.huts()) {
            int x = centre.getX() + o[0], z = centre.getZ() + o[1];
            level.getChunk(x >> 4, z >> 4);
            var at = new BlockPos(x, surface(level, x, z), z);
            float facing = (float) Math.atan2(-o[1], -o[0]);
            if (house(level, at, facing, built % 2) == null) hut(level, at, facing);
            built++;
        }
        return built;
    }

    static int surface(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** A round plaza of path and sandstone with a little well in the middle; {@code at} is the first air block. */
    static void plaza(ServerLevel level, BlockPos at) {
        var pos = new BlockPos.MutableBlockPos();
        for (int dx = -6; dx <= 6; dx++)
            for (int dz = -6; dz <= 6; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 6.4) continue;
                pos.set(at.getX() + dx, at.getY() - 1, at.getZ() + dz);
                level.setBlock(pos, d > 5.4 || (d > 2.4 && d < 3.4) ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState(), SET);
                for (int y = 0; y < 4; y++) level.setBlock(pos.set(at.getX() + dx, at.getY() + y, at.getZ() + dz), Blocks.AIR.defaultBlockState(), SET);
            }
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                pos.set(at.getX() + dx, at.getY() - 1, at.getZ() + dz);
                boolean middle = dx == 0 && dz == 0;
                level.setBlock(pos, middle ? Blocks.WATER.defaultBlockState() : Blocks.CUT_SANDSTONE.defaultBlockState(), SET);
                if (!middle) level.setBlock(pos.move(0, 1, 0), Blocks.SANDSTONE_WALL.defaultBlockState(), SET);
            }
        level.setBlock(at.above(2), Blocks.LANTERN.defaultBlockState(), SET);
        level.setBlock(at.above(), Blocks.SANDSTONE_WALL.defaultBlockState(), SET);
    }

    /**
     * One Exceed house from Extalia's own templates ({@code extalia_house_0/1}), turned so its door faces
     * {@code facing} (radians, 0 = +x), standing on the ground at {@code at} (the first air block). Public for
     * GameTests. Returns the template's corner, or null if the template is missing.
     */
    public static @Nullable BlockPos house(ServerLevel level, BlockPos at, float facing, int variant) {
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/extalia_house_" + variant);
        var template = level.getServer().getStructureManager().get(id).orElse(null);
        if (template == null) return null;
        var size = template.getSize();
        // The templates' doors face north; turn that toward the plaza.
        double fx = Math.cos(facing), fz = Math.sin(facing);
        var rot = Math.abs(fx) >= Math.abs(fz)
                ? (fx > 0 ? net.minecraft.world.level.block.Rotation.CLOCKWISE_90 : net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90)
                : (fz > 0 ? net.minecraft.world.level.block.Rotation.CLOCKWISE_180 : net.minecraft.world.level.block.Rotation.NONE);
        var pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        BlockPos origin = at.offset(-pivot.getX(), -1, -pivot.getZ());  // ground_level 1: the plinth sits in the ground
        // Clear the ground's plants and fill under the footing so it never floats on a slope.
        var pos = new BlockPos.MutableBlockPos();
        for (int dx = 0; dx < size.getX(); dx++)
            for (int dz = 0; dz < size.getZ(); dz++) {
                int x = origin.getX() + dx, z = origin.getZ() + dz;
                for (int y = at.getY(); y < at.getY() + size.getY(); y++)
                    if (!level.getBlockState(pos.set(x, y, z)).isAir()) level.setBlock(pos, Blocks.AIR.defaultBlockState(), SET);
                for (int y = at.getY() - 2; y >= at.getY() - 6; y--) {
                    if (!level.getBlockState(pos.set(x, y, z)).canBeReplaced()) break;
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), SET);
                }
            }
        var settings = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation(rot).setRotationPivot(pivot);
        template.placeInWorld(level, origin, origin, settings, level.random, Block.UPDATE_CLIENTS);
        return origin;
    }

    /**
     * One round Exceed hut, the fallback when the house templates are missing (public for GameTests): white walls, a blue dome, a doorway facing {@code facing} (radians,
     * 0 = +x). {@code at} is the first air block above the ground at its centre. Returns the door's floor position.
     */
    public static BlockPos hut(ServerLevel level, BlockPos at, float facing) {
        var pos = new BlockPos.MutableBlockPos();
        int doorX = (int) Math.round(Math.cos(facing) * 3), doorZ = (int) Math.round(Math.sin(facing) * 3);
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                double d = Math.sqrt(dx * dx + dz * dz);
                if (d > 3.5) continue;
                int x = at.getX() + dx, z = at.getZ() + dz;
                // Footing down to the ground, then the floor.
                for (int y = at.getY() - 1; y >= at.getY() - 4; y--) {
                    if (!level.getBlockState(pos.set(x, y, z)).canBeReplaced()) break;
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), SET);
                }
                level.setBlock(pos.set(x, at.getY() - 1, z), d > 2.6 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.BIRCH_PLANKS.defaultBlockState(), SET);
                boolean wall = d > 2.5;
                boolean door = dx == doorX && dz == doorZ;
                for (int y = 0; y < 3; y++) {
                    pos.set(x, at.getY() + y, z);
                    BlockState st = !wall || (door && y < 2) ? Blocks.AIR.defaultBlockState()
                            : y == 1 && (dx == 0 || dz == 0) && !door ? Blocks.WHITE_STAINED_GLASS_PANE.defaultBlockState()
                            : y == 2 ? Blocks.RED_CONCRETE.defaultBlockState()  // the red band Extalia's houses wear
                            : Blocks.WHITE_CONCRETE.defaultBlockState();
                    level.setBlock(pos, st, SET);
                }
                // A low dome: stepped rings of blue with a gold-yellow finial.
                int roof = at.getY() + 3 + (d <= 1.0 ? 2 : d <= 2.3 ? 1 : 0);
                level.setBlock(pos.set(x, roof, z), d <= 1.0 && dx == 0 && dz == 0 ? Blocks.GOLD_BLOCK.defaultBlockState()
                        : d > 2.3 ? Blocks.CYAN_CONCRETE.defaultBlockState() : Blocks.LIGHT_BLUE_CONCRETE.defaultBlockState(), SET);
                if (d <= 2.3) for (int y = at.getY() + 3; y < roof; y++) level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), SET);
            }
        level.setBlock(at.offset(0, 2, 0), Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, false), SET);
        level.setBlock(at.offset(0, 1, 0), Blocks.BIRCH_FENCE.defaultBlockState(), SET);
        level.setBlock(at, Blocks.BIRCH_FENCE.defaultBlockState(), SET);
        return at.offset(doorX, 0, doorZ);
    }

    /** Settles {@code n} Exceed at the village plaza (public for GameTests). Returns how many were placed. */
    public static int settle(ServerLevel level, BlockPos centre, int n) {
        int gy = surface(level, centre.getX() + 4, centre.getZ());                 // beside the well, not on top of it
        int placed = 0;
        for (int i = 0; i < n; i++) {
            var e = MobsRegistry.EXCEED_CITIZEN.get().create(level);
            if (e == null) break;
            double a = 2 * Math.PI * i / n;
            double x = centre.getX() + 0.5 + Math.cos(a) * 4, z = centre.getZ() + 0.5 + Math.sin(a) * 4;
            e.moveTo(x, com.arcaneguilds.world.Ground.settle(level, BlockPos.containing(x, gy, z)).getY(), z, level.random.nextFloat() * 360, 0);
            e.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, gy, z)), MobSpawnType.STRUCTURE, null);
            e.setPersistenceRequired();
            e.addTag(SETTLER_TAG);
            if (level.addFreshEntity(e)) placed++;
        }
        return placed;
    }

    // ---- drained relics ----

    public static boolean relic(ItemStack s) {
        return !s.isEmpty() && (Charges.charged(s) || s.getItem() instanceof XBallItem || s.getItem() instanceof LacrimaEngineItem);
    }

    /** Drains every relic in a player's inventory and ender chest. Returns how many stacks changed. */
    public static int drain(ServerPlayer p) {
        int n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) n += drainOne(inv.getItem(i));
        var ender = p.getEnderChestInventory();
        for (int i = 0; i < ender.getContainerSize(); i++) n += drainOne(ender.getItem(i));
        n += drainOne(p.containerMenu.getCarried());
        return n;
    }

    private static int drainOne(ItemStack s) {
        if (!relic(s) || Charges.drained(s)) return 0;
        Charges.drain(s);
        return 1;
    }

    static void drainOnline(MinecraftServer server) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) drain(p);
    }

    // ---- messages ----

    private static void everyone(MinecraftServer server, Component msg) {
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(msg);
        LOG.info("[Finale] {}", msg.getString());
    }

    private static void staff(MinecraftServer server, String text) {
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            if (p.hasPermissions(2)) p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.YELLOW));
        LOG.info("[Finale] {}", text);
    }

    // ---- staff ----

    /** Staff: /edolas finale status|village [clear]|schedule <hours>|unschedule|dryrun|run [confirm]|settle. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("finale")
                .then(Commands.literal("status").executes(c -> {
                    var server = c.getSource().getServer();
                    var d = FinaleData.get(server);
                    long now = server.overworld().getGameTime();
                    String line = (d.done ? "Done" : job != null ? "Running (" + job.stage + ")" : d.ready ? "Ready to run" : d.warned ? "Warned" : "Waiting")
                            + String.format(java.util.Locale.ROOT, "; reserves %.1f%%", MagicReserves.get(server).percent())
                            + (d.date >= 0 ? "; scheduled in " + Math.max(0, (d.date - now) / (20 * 60)) + " min" : "")
                            + "; village " + (d.village == null ? "not set" : d.village.toShortString())
                            + (d.done ? "; " + d.settled + " Exstallians settled" : "");
                    c.getSource().sendSuccess(() -> Component.literal(line), false);
                    return 1;
                }))
                .then(Commands.literal("village").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (p.level().dimension() != Level.OVERWORLD) {
                        c.getSource().sendFailure(Component.literal("Stand in the Overworld where the village should go (clear of the hub)."));
                        return 0;
                    }
                    var d = FinaleData.get(c.getSource().getServer());
                    d.village = p.blockPosition();
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The Exstallian Village will be built at " + d.village.toShortString()
                            + ". It needs about 56x56 blocks of open ground."), true);
                    return 1;
                }).then(Commands.literal("clear").executes(c -> {
                    var d = FinaleData.get(c.getSource().getServer());
                    d.village = null;
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Village spot cleared."), true);
                    return 1;
                })))
                .then(Commands.literal("schedule").then(Commands.argument("hours", IntegerArgumentType.integer(1, 24 * 60)).executes(c -> {
                    var server = c.getSource().getServer();
                    var d = FinaleData.get(server);
                    int hours = IntegerArgumentType.getInteger(c, "hours");
                    d.date = server.overworld().getGameTime() + hours * TICKS_PER_HOUR;
                    d.warned = false;
                    d.ready = false;
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("The finale is set for " + hours + " hour(s) of server time from now. "
                            + "Everyone's told a day ahead; staff are told when it's ready. It still waits for /edolas finale run."), true);
                    return 1;
                })))
                .then(Commands.literal("unschedule").executes(c -> {
                    var d = FinaleData.get(c.getSource().getServer());
                    d.date = -1;
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Schedule cleared; the reserves decide again."), true);
                    return 1;
                }))
                .then(Commands.literal("dryrun").executes(c -> {
                    var server = c.getSource().getServer();
                    var why = new ArrayList<String>();
                    for (String l : dryRun(server, why)) c.getSource().sendSuccess(() -> Component.literal(l), false);
                    for (String w : why) c.getSource().sendFailure(Component.literal(w));
                    return why.isEmpty() ? 1 : 0;
                }))
                .then(Commands.literal("run").executes(c -> {
                    var src = c.getSource();
                    var why = new ArrayList<String>();
                    dryRun(src.getServer(), why);
                    if (!why.isEmpty()) {
                        for (String w : why) src.sendFailure(Component.literal(w));
                        return 0;
                    }
                    confirmBy = src.getServer().overworld().getGameTime() + FinaleRules.CONFIRM_SECONDS * 20L;
                    confirmer = src.getEntity() == null ? null : src.getEntity().getUUID();
                    src.sendSuccess(() -> Component.literal("This changes the world for good: the sky isles fall, Extalia is ruined and every "
                            + "lacrima item is drained. Take a backup first (server/README.md, Backups). Then type /edolas finale run confirm "
                            + "within " + FinaleRules.CONFIRM_SECONDS + " seconds.").withStyle(ChatFormatting.RED), false);
                    return 1;
                }).then(Commands.literal("confirm").executes(c -> {
                    var src = c.getSource();
                    long now = src.getServer().overworld().getGameTime();
                    UUID who = src.getEntity() == null ? null : src.getEntity().getUUID();
                    if (confirmBy < 0 || now > confirmBy || !java.util.Objects.equals(who, confirmer)) {
                        src.sendFailure(Component.literal("Run /edolas finale run first, then confirm within " + FinaleRules.CONFIRM_SECONDS + " seconds."));
                        return 0;
                    }
                    confirmBy = -1;
                    var why = new ArrayList<String>();
                    if (!start(src.getServer(), src.getPlayer(), why)) {
                        for (String w : why) src.sendFailure(Component.literal(w));
                        return 0;
                    }
                    src.sendSuccess(() -> Component.literal("The Rift is reversing."), true);
                    return 1;
                })))
                .then(Commands.literal("settle").executes(c -> {
                    var server = c.getSource().getServer();
                    var d = FinaleData.get(server);
                    if (!d.done || d.village == null) {
                        c.getSource().sendFailure(Component.literal("Only after the finale, with a village spot set."));
                        return 0;
                    }
                    buildVillage(server.overworld(), d.village);
                    d.settled += settle(server.overworld(), d.village, FinaleRules.MIN_SETTLERS);
                    d.setDirty();
                    c.getSource().sendSuccess(() -> Component.literal("Built the Exstallian Village at " + d.village.toShortString() + " and settled its Exstallians."), true);
                    return 1;
                }));
    }

    /** What a run would do, changing nothing. Problems that stop it go in {@code why}. */
    public static List<String> dryRun(MinecraftServer server, List<String> why) {
        var out = new ArrayList<String>();
        var d = FinaleData.get(server);
        if (d.done) why.add("The finale has already run on this server.");
        if (job != null) why.add("It's already running.");
        var sky = SkyData.get(server);
        var meta = SkyIslands.meta(server);
        if (!sky.built || sky.extalia == null || meta == null) {
            why.add("Extalia hasn't been raised (/edolas sky build).");
            return out;
        }
        if (server.getLevel(Edolas.LEVEL) == null) why.add("Edolas isn't loaded.");
        long columns = 0, ticks = 0;
        for (var i : SkyIslands.isles(meta, sky.extalia)) {
            int r = reach(i);
            long n = (long) (2 * r + 1) * (2 * r + 1);
            columns += n;
            ticks += n / (i.kind() == SkyIslands.Kind.EXTALIA ? FinaleRules.RUIN_COLUMNS : FinaleRules.FALL_COLUMNS);
            out.add(i.kind() + " at " + i.centre().toShortString() + (i.kind() == SkyIslands.Kind.EXTALIA ? ": ruined in place" : ": falls"));
        }
        out.add("About " + columns + " columns of world to work through: ~" + (ticks / 20) + " s");
        out.add("Exstallian Village: " + (d.village == null ? "NOT SET (/edolas finale village); the Exstallians won't settle" : d.village.toShortString()));
        int relics = 0;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (relic(p.getInventory().getItem(i))) relics++;
        }
        out.add(relics + " relic stack(s) on online players; the rest drain when used or when their owners log in");
        out.add(String.format(java.util.Locale.ROOT, "Reserves %.1f%%%s", MagicReserves.get(server).percent(),
                d.ready ? " (ready)" : " (not empty yet; staff may run it anyway)"));
        return out;
    }
}
