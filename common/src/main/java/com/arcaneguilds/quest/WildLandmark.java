package com.arcaneguilds.quest;

import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * A quest landmark that the world makes by itself, as Minecraft makes villages. {@link WildLands} decides which one goes
 * where. {@code /locate structure arcaneguilds:hakobe} finds one.
 */
public final class WildLandmark extends Structure {
    public static final MapCodec<WildLandmark> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("site").forGetter(WildLandmark::site)).apply(i, WildLandmark::new));

    private final String site;

    private WildLandmark(StructureSettings settings, String site) {
        super(settings);
        this.site = site;
    }

    String site() {
        return site;
    }

    @Override
    public StructureType<?> type() {
        return ModRegistry.WILD_LANDMARK.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var s = WildLands.starting(c.chunkGenerator(), c.chunkPos());
        var stand = s != null ? s : WildLands.byHand(c.chunkGenerator(), c.chunkPos(), site);
        if (stand == null || !stand.site().name().equals(site)) return Optional.empty();
        return Optional.of(new GenerationStub(stand.at(), b -> b.addPiece(new Piece(stand))));
    }

    // ---- its blocks ----

    /** The blocks of the landmarks being made right now. A few are enough: land is made one place at a time. */
    private static final Map<String, QuestWorld.States> BLOCKS = new LinkedHashMap<>(8, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, QuestWorld.States> eldest) {
            return size() > 3;
        }
    };
    private static final Map<String, boolean[]> COLUMNS = new java.util.concurrent.ConcurrentHashMap<>();

    static String file(String site, boolean sea) {
        return sea ? site : "wild/" + site;
    }

    private static @Nullable QuestWorld.States blocks(ServerLevel level, String site, boolean sea) {
        synchronized (BLOCKS) {
            return BLOCKS.computeIfAbsent(file(site, sea), f -> QuestWorld.States.read(level, f));
        }
    }

    /** The columns a landmark stands on, so nothing grows into it. */
    record Footprint(int x, int z, int width, int depth, boolean[] columns) {
        /** Whether any of it is within {@code margin} blocks of a column. */
        boolean near(int px, int pz, int margin) {
            for (int dx = Math.max(0, px - x - margin); dx <= Math.min(width - 1, px - x + margin); dx++)
                for (int dz = Math.max(0, pz - z - margin); dz <= Math.min(depth - 1, pz - z + margin); dz++) if (columns[dx + dz * width]) return true;
            return false;
        }
    }

    static Footprint footprint(ServerLevel level, WildLands.Stand s) {
        int[] o = s.site().origin(), size = s.site().size();
        var columns = COLUMNS.computeIfAbsent(file(s.site().name(), s.sea()), f -> {
            var out = new boolean[size[0] * size[2]];
            var b = blocks(level, s.site().name(), s.sea());
            if (b != null) for (int i = 0; i < b.cells.length; i++) if (b.cells[i] != 0) out[i % out.length] = true;
            return out;
        });
        return new Footprint(s.at().getX() + o[0], s.at().getZ() + o[2], size[0], size[2], columns);
    }

    /** The whole landmark. The world asks for it one chunk at a time. */
    public static final class Piece extends StructurePiece {
        private final String site;
        private final BlockPos at;
        private final boolean sea;

        /** On dry land the box starts at the ground, because Minecraft levels the land to a structure's lowest block. */
        private static BoundingBox box(WildLands.Stand s) {
            int[] b = s.box();
            return new BoundingBox(b[0], s.sea() ? b[1] : s.at().getY() + 1, b[2], b[3], b[4], b[5]);
        }

        Piece(WildLands.Stand s) {
            super(ModRegistry.WILD_LANDMARK_PIECE.get(), 0, box(s));
            site = s.site().name();
            at = s.at();
            sea = s.sea();
        }

        public Piece(CompoundTag tag) {
            super(ModRegistry.WILD_LANDMARK_PIECE.get(), tag);
            site = tag.getString("site");
            at = BlockPos.of(tag.getLong("at"));
            sea = tag.getBoolean("sea");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            tag.putString("site", site);
            tag.putLong("at", at.asLong());
            tag.putBoolean("sea", sea);
        }

        @Nullable WildLands.Stand stand(ServerLevel level) {
            return WildLands.stand(level.getChunkSource().getGenerator(), site, at);
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox area, ChunkPos chunk, BlockPos pivot) {
            var b = blocks(level.getLevel(), site, sea);
            var stand = stand(level.getLevel());
            if (b == null || stand == null) return;
            int x0 = at.getX() + b.origin[0], y0 = at.getY() + b.origin[1], z0 = at.getZ() + b.origin[2];
            int fromX = Math.max(area.minX(), x0), toX = Math.min(area.maxX(), x0 + b.size[0] - 1);
            int fromZ = Math.max(area.minZ(), z0), toZ = Math.min(area.maxZ(), z0 + b.size[2] - 1);
            var p = new BlockPos.MutableBlockPos();
            for (int y = Math.max(y0, level.getMinBuildHeight() + 5); y < y0 + b.size[1]; y++)
                for (int z = fromZ; z <= toZ; z++)
                    for (int x = fromX; x <= toX; x++) {
                        var s = b.state((x - x0) + ((z - z0) + (y - y0) * b.size[2]) * b.size[0]);
                        if (s == null || level.getBlockState(p.set(x, y, z)) == s) continue;
                        level.setBlock(p, s, Block.UPDATE_CLIENTS);
                        // fences, panes, walls and stair corners join up once the chunks round them are there
                        if (s.getBlock() instanceof CrossCollisionBlock || s.getBlock() instanceof WallBlock || s.getBlock() instanceof StairBlock)
                            level.getChunk(p).markPosForPostprocessing(p);
                    }
            stand.site().places().forEach((id, q) -> {
                var spot = at.offset(q[0], q[1], q[2]);
                if (id.startsWith(FindChests.LANDMARK_SPOT) && area.isInside(spot)) FindChests.placeLandmark(level, spot, level.getRandom());
            });
            stand.site().people().forEach((id, q) -> {
                var spot = at.offset(q[0], q[1], q[2]);
                var npc = QuestCatalog.active().npcs().get(id);
                var e = npc == null || !area.isInside(spot) ? null : ModRegistry.QUEST_NPC.get().create(level.getLevel());
                if (e == null) return;
                e.moveTo(spot.getX() + .5, spot.getY(), spot.getZ() + .5, q[3], 0);
                e.setYHeadRot(q[3]);
                e.setYBodyRot(q[3]);
                e.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.STRUCTURE, null);
                e.setPerson(npc);
                e.setWild();
                level.addFreshEntityWithPassengers(e);
            });
        }
    }
}
