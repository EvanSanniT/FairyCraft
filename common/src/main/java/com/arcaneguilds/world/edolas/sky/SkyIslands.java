package com.arcaneguilds.world.edolas.sky;

import com.arcaneguilds.world.edolas.Edolas;
import com.arcaneguilds.world.edolas.faction.Faction;
import com.arcaneguilds.world.edolas.faction.FactionWorld;
import com.arcaneguilds.world.edolas.faction.Factions;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * E3.5: Extalia and the sky. Raises the Exceed island (palace, houses, puff trees), the Lacrima Isle with its great
 * crystal, and the exiled couple's farm isle, all from {@code data/arcaneguilds/edolas/sky.json} and the templates
 * made by {@code tools/art/edolas/make_extalia.py}.
 *
 * <p>Building is spread over ticks (a few hundred columns at a time), so a staff member can raise it on a live
 * server. Run {@code /edolas sky build} once: it goes over the Royal City if its box is set, else over you.
 */
public final class SkyIslands {
    /** Columns carved per tick; each column is up to ~80 blocks. */
    static final int COLUMNS_PER_TICK = 400;
    private static final Logger LOG = LoggerFactory.getLogger("ArcaneGuilds");
    static final int SET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    public static final String EXILE_TAG = "arcaneguilds_exile";

    private SkyIslands() {}

    public enum Kind { EXTALIA, LACRIMA, FARM }

    public record Isle(Kind kind, BlockPos centre, SkyShape shape) {}

    /** A build in progress: carve each isle column by column, then place the buildings. */
    static final class Job {
        final ServerLevel level;
        final JsonObject meta;
        final List<Isle> isles;
        final List<BlockPos> houses;
        final @Nullable ServerPlayer by;
        int isle, dx, dz;
        boolean carved;

        Job(ServerLevel level, JsonObject meta, List<Isle> isles, List<BlockPos> houses, @Nullable ServerPlayer by) {
            this.level = level;
            this.meta = meta;
            this.isles = isles;
            this.houses = houses;
            this.by = by;
            reset();
        }

        void reset() {
            if (isle < isles.size()) {
                int r = (int) Math.ceil(isles.get(isle).shape().radius() * 1.2) + 1;
                dx = -r;
                dz = -r;
            }
        }

        /** Carves up to {@code budget} columns. True when every isle is carved. */
        boolean carve(int budget) {
            while (budget-- > 0 && isle < isles.size()) {
                Isle i = isles.get(isle);
                int r = (int) Math.ceil(i.shape().radius() * 1.2) + 1;
                column(level, i, dx, dz, houses);
                if (++dx > r) {
                    dx = -r;
                    if (++dz > r) {
                        isle++;
                        reset();
                    }
                }
            }
            return isle >= isles.size();
        }
    }

    private static @Nullable Job job;

    // ---- meta ----

    public static @Nullable JsonObject meta(MinecraftServer server) {
        var id = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "edolas/sky.json");
        try (var in = server.getResourceManager().open(id); var reader = new InputStreamReader(in)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    static BlockPos vec(JsonObject o, String key) {
        var a = o.getAsJsonArray(key);
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    static Vec3 vecD(JsonObject o, String key) {
        var a = o.getAsJsonArray(key);
        return new Vec3(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble());
    }

    /** The isles in build order, for an Extalia centred (on its top surface) at {@code centre}. */
    public static List<Isle> isles(JsonObject meta, BlockPos centre) {
        var e = meta.getAsJsonObject("extalia");
        long seed = e.get("seed").getAsLong();
        var out = new ArrayList<Isle>();
        out.add(new Isle(Kind.EXTALIA, centre, SkyShape.of(e.get("radius").getAsInt(), e.get("depth").getAsInt(), seed)));
        var l = meta.getAsJsonObject("lacrima_isle");
        out.add(new Isle(Kind.LACRIMA, centre.offset(vec(l, "offset")), SkyShape.of(l.get("radius").getAsInt(), l.get("depth").getAsInt(), seed + 1)));
        var f = meta.getAsJsonObject("farm_isle");
        out.add(new Isle(Kind.FARM, centre.offset(vec(f, "offset")), SkyShape.of(f.get("radius").getAsInt(), f.get("depth").getAsInt(), seed + 2)));
        return out;
    }

    /** Where the round houses stand (their centres on the surface): two rings, skipping the four roads. */
    static List<BlockPos> houses(JsonObject meta, BlockPos centre) {
        var ring = meta.getAsJsonObject("house_ring");
        var out = new ArrayList<BlockPos>();
        ring(out, centre, ring.get("radius").getAsInt(), ring.get("count").getAsInt(), 0.5);
        ring(out, centre, ring.get("inner_radius").getAsInt(), ring.get("inner_count").getAsInt(), 0.0);
        return out;
    }

    private static void ring(List<BlockPos> out, BlockPos c, int r, int n, double phase) {
        for (int i = 0; i < n; i++) {
            double a = (i + phase) / n * Math.PI * 2;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            if (Math.abs(x) <= 8 || Math.abs(z) <= 8) continue;  // the roads run along the axes
            out.add(c.offset(x, 0, z));
        }
    }

    // ---- carving ----

    static boolean road(int dx, int dz) {
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 26) return false;
        return Math.abs(dx) <= 1 || Math.abs(dz) <= 1 || Math.abs(d - 65) < 1.3;
    }

    static boolean nearHouse(BlockPos at, List<BlockPos> houses, int range) {
        for (BlockPos h : houses) if (Math.abs(h.getX() - at.getX()) <= range && Math.abs(h.getZ() - at.getZ()) <= range) return true;
        return false;
    }

    static void column(ServerLevel level, Isle isle, int dx, int dz, List<BlockPos> houses) {
        var s = isle.shape();
        int top = s.top(dx, dz);
        if (top == SkyShape.NONE) return;
        int bottom = s.bottom(dx, dz);
        BlockPos c = isle.centre();
        var pos = new BlockPos.MutableBlockPos();
        int x = c.getX() + dx, z = c.getZ() + dz;
        for (int y = bottom; y <= top; y++) {
            pos.set(x, c.getY() + y, z);
            level.setBlock(pos, block(isle.kind(), s, dx, dz, y, top, bottom), SET);
        }
        // Surface dressing on Extalia and the farm: roads, flowers, the odd puff tree.
        if (isle.kind() == Kind.LACRIMA) return;
        pos.set(x, c.getY() + top, z);
        double d = Math.sqrt(dx * dx + dz * dz);
        if (isle.kind() == Kind.EXTALIA && road(dx, dz)) {
            level.setBlock(pos, (dx + dz) % 5 == 0 ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.DIRT_PATH.defaultBlockState(), SET);
            return;
        }
        boolean clear = isle.kind() == Kind.EXTALIA ? d > 28 && !nearHouse(pos, houses, 7) : d > 18;
        if (!clear) return;
        int pick = s.pick(dx, dz, 400);
        pos.move(0, 1, 0);
        if (pick < 18) level.setBlock(pos, FLOWERS[pick % FLOWERS.length].defaultBlockState(), SET);
        else if (pick < 40) level.setBlock(pos, Blocks.SHORT_GRASS.defaultBlockState(), SET);
        else if (pick == 399 && s.reach(dx, dz) < 0.8 && isle.kind() == Kind.EXTALIA) puffTree(level, pos.immutable(), s.pick(dz, dx, 3));
    }

    static final Block[] FLOWERS = {Blocks.PINK_TULIP, Blocks.ALLIUM, Blocks.BLUE_ORCHID, Blocks.AZURE_BLUET, Blocks.OXEYE_DAISY,
            Blocks.CORNFLOWER};

    static BlockState block(Kind kind, SkyShape s, int dx, int dz, int y, int top, int bottom) {
        int under = top - y;
        int pick = s.pick(dx * 3 + y, dz * 5 - y, 1000);
        if (kind == Kind.LACRIMA) {
            if (under == 0) return Blocks.CALCITE.defaultBlockState();
            if (pick < 25) return EdolasRegistry.LACRIMA_ORE.get().defaultBlockState();
            if (pick < 120) return Blocks.AMETHYST_BLOCK.defaultBlockState();
            return y - bottom < 4 ? Blocks.TUFF.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
        }
        if (under == 0) return Blocks.GRASS_BLOCK.defaultBlockState();
        if (under <= 3) return Blocks.DIRT.defaultBlockState();
        if (kind == Kind.EXTALIA && pick < 6) return EdolasRegistry.LACRIMA_ORE.get().defaultBlockState();
        if (y - bottom < 3) return pick < 500 ? Blocks.TUFF.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
        if (pick < 60) return Blocks.ANDESITE.defaultBlockState();
        if (pick < 90) return Blocks.CALCITE.defaultBlockState();
        return Blocks.STONE.defaultBlockState();
    }

    /** A round, soft tree: a pale trunk and a ball of blossom. */
    static void puffTree(ServerLevel level, BlockPos base, int variant) {
        BlockState log = Blocks.BIRCH_LOG.defaultBlockState();
        BlockState leaf = (variant == 0 ? Blocks.CHERRY_LEAVES : variant == 1 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES)
                .defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        int h = 4 + variant;
        for (int i = 0; i < h; i++) level.setBlock(base.above(i), log, SET);
        BlockPos c = base.above(h);
        for (int x = -3; x <= 3; x++)
            for (int y = -2; y <= 3; y++)
                for (int z = -3; z <= 3; z++) {
                    double d = x * x + y * y * 1.4 + z * z;
                    if (d <= 9.5 && level.getBlockState(c.offset(x, y, z)).isAir()) level.setBlock(c.offset(x, y, z), leaf, SET);
                }
    }

    // ---- buildings ----

    /** Places template {@code o} with its centre column over {@code at} (a surface block), turned by {@code rot}. */
    static @Nullable BlockPos place(ServerLevel level, JsonObject o, BlockPos at, Rotation rot) {
        var template = level.getServer().getStructureManager().get(ResourceLocation.parse(o.get("template").getAsString())).orElse(null);
        if (template == null) return null;
        var size = template.getSize();
        int ground = o.get("ground_level").getAsInt();
        var pivot = new BlockPos(size.getX() / 2, 0, size.getZ() / 2);
        BlockPos origin = at.offset(-pivot.getX(), -ground, -pivot.getZ());
        var settings = new StructurePlaceSettings().setRotation(rot).setRotationPivot(pivot);
        template.placeInWorld(level, origin, origin, settings, level.random, Block.UPDATE_CLIENTS);
        return origin;
    }

    /** The rotation that turns a north-facing door toward {@code dir}. */
    static Rotation facing(Direction dir) {
        return switch (dir) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    static void buildings(Job job) {
        ServerLevel level = job.level;
        var meta = job.meta;
        Isle ext = job.isles.get(0), lac = job.isles.get(1), farm = job.isles.get(2);
        var data = SkyData.get(level.getServer());
        RoyalAirship.reset();  // the route circles Extalia: work it out again around the new centre

        var palace = meta.getAsJsonObject("palace");
        BlockPos po = place(level, palace, ext.centre(), Rotation.NONE);
        if (po != null) {
            data.archive = po.offset(vec(palace, "archive"));
            data.throne = po.offset(vec(palace, "throne"));
        }
        var houseMeta = meta.getAsJsonArray("houses");
        for (int i = 0; i < job.houses.size(); i++) {
            BlockPos h = job.houses.get(i);
            int dx = ext.centre().getX() - h.getX(), dz = ext.centre().getZ() - h.getZ();
            Direction toCentre = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            int y = ext.centre().getY() + ext.shape().top(h.getX() - ext.centre().getX(), h.getZ() - ext.centre().getZ());
            place(level, houseMeta.get(i % houseMeta.size()).getAsJsonObject(), new BlockPos(h.getX(), y, h.getZ()), facing(toCentre));
        }
        place(level, meta.getAsJsonObject("crystal"), lac.centre(), Rotation.NONE);
        data.crystal = lac.centre().above(16);

        var farmMeta = meta.getAsJsonObject("farm");
        BlockPos fo = place(level, farmMeta, farm.centre(), Rotation.NONE);
        data.farm = farm.centre();
        if (fo != null) {
            spawnExile(level, Vec3.atLowerCornerOf(fo).add(vecD(farmMeta, "farmer")), ExileRules.FARMER, 1);
            spawnExile(level, Vec3.atLowerCornerOf(fo).add(vecD(farmMeta, "herbalist")), ExileRules.HERBALIST, 2);
        }
        data.extalia = ext.centre();
        data.built = true;
        data.nextFlight = -1;  // the first Royal transport lifts off a few minutes after the island stands
        RoyalAirship.reset();
        data.setDirty();

        var w = FactionWorld.get(level.getServer());
        w.extalia = ext.centre();
        w.extaliaRadius = ext.shape().radius() + 12;
        w.extaliaFloor = ext.centre().getY() - ext.shape().depth() - 16;
        w.setDirty();
    }

    static void spawnExile(ServerLevel level, Vec3 at, String title, int coat) {
        for (var old : level.getEntitiesOfClass(ExceedCitizen.class, new net.minecraft.world.phys.AABB(BlockPos.containing(at)).inflate(48),
                e -> e.getTags().contains(EXILE_TAG) && title.equals(e.exileTitle())))
            old.discard();
        var e = MobsRegistry.EXCEED_CITIZEN.get().create(level);
        if (e == null) return;
        e.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.STRUCTURE, null);
        e.makeExile(title, coat, BlockPos.containing(at));
        e.addTag(EXILE_TAG);
        level.addFreshEntity(e);
    }

    // ---- running a build ----

    /** Starts building with Extalia's top centre at {@code centre}. False if a build is running or data is missing. */
    public static boolean start(ServerLevel level, BlockPos centre, @Nullable ServerPlayer by) {
        if (job != null) return false;
        var meta = meta(level.getServer());
        if (meta == null) return false;
        centre = clearOfTerrain(level, meta, centre);
        job = new Job(level, meta, isles(meta, centre), houses(meta, centre), by);
        return true;
    }

    /** Head-room kept between the ground and the bottom of an isle, and the highest centre that still fits the tallest spire. */
    static final int CLEARANCE = 16, TOP_SPACE = 40;

    /**
     * Raises {@code centre} until every isle's underside clears the ground below it by {@link #CLEARANCE}, so Extalia
     * never ends up inside a mountain. Reads the ground from the world generator, so no chunks are generated.
     */
    static BlockPos clearOfTerrain(ServerLevel level, JsonObject meta, BlockPos centre) {
        var gen = level.getChunkSource().getGenerator();
        var random = level.getChunkSource().randomState();
        int need = centre.getY();
        for (var isle : isles(meta, centre)) {
            // Extalia's footprint includes the airship's ring around it.
            int r = isle.shape().radius() + (isle.kind() == Kind.EXTALIA ? AirshipRules.RING_OUT : 0) + 8, rise = isle.centre().getY() - centre.getY();
            int ground = level.getMinBuildHeight();
            for (int x = -r; x <= r; x += 12)
                for (int z = -r; z <= r; z += 12) {
                    if (x * x + z * z > r * r) continue;
                    ground = Math.max(ground, gen.getBaseHeight(isle.centre().getX() + x, isle.centre().getZ() + z,
                            net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG, level, random));
                }
            need = Math.max(need, ground + CLEARANCE + isle.shape().depth() - rise);
        }
        int top = level.getMaxBuildHeight() - TOP_SPACE;
        if (need > top) LOG.warn("Extalia at {} can't fully clear the ground below it (needs y {}, the most is {})", centre.toShortString(), need, top);
        return new BlockPos(centre.getX(), Math.min(need, top), centre.getZ());
    }

    /** Builds everything at once (GameTests and the bench). */
    public static boolean buildNow(ServerLevel level, BlockPos centre) {
        if (!start(level, centre, null)) return false;
        while (!job.carve(Integer.MAX_VALUE)) { /* carve all */ }
        finish();
        return true;
    }

    public static boolean building() {
        return job != null;
    }

    /** Where Extalia's centre goes by default: above the Royal City's box if set, else above {@code here}. */
    public static BlockPos defaultCentre(MinecraftServer server, BlockPos here) {
        var meta = meta(server);
        int height = meta == null ? 200 : meta.getAsJsonObject("extalia").get("height").getAsInt();
        // E2.1 Phase C: over a built Royal City, high enough that Extalia's underside clears the palace spire.
        var city = com.arcaneguilds.world.edolas.city.RoyalCity.spot(server, "plaza");
        Integer top = com.arcaneguilds.world.edolas.city.RoyalCity.topY(server);
        if (city != null && top != null) {
            int depth = meta == null ? 72 : meta.getAsJsonObject("extalia").get("depth").getAsInt();
            return new BlockPos(city.getX(), com.arcaneguilds.world.edolas.city.RoyalCityRules.extaliaHeight(height, depth, top,
                    com.arcaneguilds.world.edolas.city.RoyalCity.EXTALIA_CLEARANCE), city.getZ());
        }
        var w = FactionWorld.get(server);
        if (w.cityMin != null && w.cityMax != null)
            return new BlockPos((w.cityMin.getX() + w.cityMax.getX()) / 2, height, (w.cityMin.getZ() + w.cityMax.getZ()) / 2);
        return new BlockPos(here.getX(), height, here.getZ());
    }

    private static void finish() {
        var j = job;
        job = null;
        if (j == null) return;
        buildings(j);
        if (j.by != null && !j.by.hasDisconnected())
            j.by.sendSystemMessage(Component.literal("Extalia is raised. Its centre is at " + SkyData.get(j.level.getServer()).extalia.toShortString()
                    + "; the Lacrima Isle and the exiles' farm float nearby.").withStyle(ChatFormatting.AQUA));
    }

    public static void tick(MinecraftServer server) {
        if (job != null && job.carve(COLUMNS_PER_TICK)) finish();
        if (server.getTickCount() % 10 != 0) return;
        var data = SkyData.get(server);
        if (!data.built || data.quest.isEmpty()) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        if (level == null) return;
        for (ServerPlayer p : level.players()) check(p, data);
    }

    /** Moves {@code p}'s questline on if they stand at the crystal or the archive when they should. */
    public static void check(ServerPlayer p, SkyData data) {
        int stage = data.stage(p.getUUID());
        var level = p.serverLevel();
        if (stage == ExileRules.SEEK_CRYSTAL && data.crystal != null && near(p, data.crystal, 22, 40)) {
            data.setStage(p.getUUID(), ExileRules.crystalReached(stage));
            p.sendSystemMessage(Component.literal(ExileRules.CRYSTAL_TEXT).withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
            p.displayClientMessage(Component.literal(ExileRules.goal(ExileRules.CRYSTAL_SEEN)), true);
            level.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1, 0.7f);
        } else if (stage == ExileRules.SEEK_LEDGER && data.archive != null && near(p, data.archive, 3, 3)) {
            data.setStage(p.getUUID(), ExileRules.ledgerRead(stage));
            p.sendSystemMessage(Component.literal(ExileRules.LEDGER_TEXT).withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
            p.displayClientMessage(Component.literal(ExileRules.goal(ExileRules.LEDGER_READ)), true);
            level.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 1);
        }
    }

    static boolean near(ServerPlayer p, BlockPos at, double flat, double up) {
        double dx = p.getX() - (at.getX() + 0.5), dz = p.getZ() - (at.getZ() + 0.5);
        return dx * dx + dz * dz <= flat * flat && Math.abs(p.getY() - at.getY()) <= up;
    }

    /** An exile was clicked: they speak, and the quest moves on. */
    public static void talk(ServerPlayer p, ExceedCitizen exile) {
        var data = SkyData.get(p.server);
        var t = ExileRules.talk(data.stage(p.getUUID()));
        for (String line : t.lines())
            p.sendSystemMessage(Component.literal(exile.exileTitle() + ": ").withStyle(ChatFormatting.GREEN)
                    .append(Component.literal(line).withStyle(ChatFormatting.WHITE)));
        if (t.reward() && data.stage(p.getUUID()) != ExileRules.DONE) {
            Factions.change(p, Faction.EXCEEDS, ExileRules.REWARD_REP, "hearing the exiles out");
            var shards = new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), ExileRules.REWARD_SHARDS);
            if (!p.getInventory().add(shards)) p.drop(shards, false);
        }
        data.setStage(p.getUUID(), t.next());
        p.displayClientMessage(Component.literal(ExileRules.goal(t.next())), true);
    }

    /** Forgets a build in progress (server stop, tests). */
    public static void reset() {
        job = null;
    }

    // ---- commands ----

    /** Staff: /edolas sky build [here] | status | quest <stage>. */
    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("sky")
                .then(RoyalAirship.command())
                .then(Commands.literal("build")
                        .executes(c -> build(c.getSource(), false))
                        .then(Commands.literal("here").executes(c -> build(c.getSource(), true))))
                .then(Commands.literal("status").executes(c -> {
                    var d = SkyData.get(c.getSource().getServer());
                    String s = building() ? "Extalia is being raised..."
                            : d.built ? "Extalia stands at " + d.extalia.toShortString() + "; crystal near " + d.crystal.toShortString()
                            + "; farm isle at " + d.farm.toShortString() + "; archive at " + d.archive.toShortString() + "."
                            : "Extalia isn't built yet: /edolas sky build.";
                    c.getSource().sendSuccess(() -> Component.literal(s), false);
                    return 1;
                }))
                .then(Commands.literal("quest").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    int st = SkyData.get(p.server).stage(p.getUUID());
                    c.getSource().sendSuccess(() -> Component.literal("Exiles' questline, stage " + st + ": " + ExileRules.goal(st)), false);
                    return 1;
                }).then(Commands.argument("stage", com.mojang.brigadier.arguments.IntegerArgumentType.integer(ExileRules.NEW, ExileRules.DONE))
                        .executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            int st = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "stage");
                            SkyData.get(p.server).setStage(p.getUUID(), st);
                            c.getSource().sendSuccess(() -> Component.literal("Your exiles' questline is at stage " + st + ": " + ExileRules.goal(st)), true);
                            return 1;
                        })));
    }

    private static int build(CommandSourceStack src, boolean here) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var p = src.getPlayerOrException();
        if (!Edolas.contains(p)) {
            src.sendFailure(Component.literal("Stand in Edolas to raise Extalia."));
            return 0;
        }
        var meta = meta(src.getServer());
        if (meta == null) {
            src.sendFailure(Component.literal("The sky data (edolas/sky.json) is missing."));
            return 0;
        }
        BlockPos centre = here ? new BlockPos(p.getBlockX(), meta.getAsJsonObject("extalia").get("height").getAsInt(), p.getBlockZ())
                : defaultCentre(src.getServer(), p.blockPosition());
        if (!start(p.serverLevel(), centre, p)) {
            src.sendFailure(Component.literal("A build is already running."));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("Raising Extalia at " + centre.toShortString() + ". This takes a minute; you'll be told when it's done."), true);
        return 1;
    }
}
