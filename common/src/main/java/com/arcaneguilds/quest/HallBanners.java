package com.arcaneguilds.quest;

import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Our own crests on the flags and banners of the hub map's seven guild halls ({@code /fc quest setup banners}). Nothing
 * else about the halls changes, and nothing happens until staff ask for it. Each block is only swapped if the map has
 * the one we expect there, so what builders have changed since stays, and the undo gives back exactly what was there.
 */
public final class HallBanners {
    private static final String FILE = "/data/arcaneguilds/hub/hall_banners.json";

    /** One block of a banner: what the map has there, and what our crest needs. */
    public record Change(String hall, BlockPos pos, Block old, Block ours) {}

    /** {@code changed} now, {@code already} as asked, {@code kept} because something else stands there. */
    public record Result(int changed, int already, int kept) {}

    private HallBanners() {}

    public static List<Change> changes() {
        var out = new ArrayList<Change>();
        try (var in = new InputStreamReader(HallBanners.class.getResourceAsStream(FILE), StandardCharsets.UTF_8)) {
            for (var hall : JsonParser.parseReader(in).getAsJsonObject().entrySet())
                for (var e : hall.getValue().getAsJsonObject().entrySet()) {
                    String[] swap = e.getKey().split(">");
                    var at = e.getValue().getAsJsonArray();
                    for (int i = 0; i < at.size(); i += 3)
                        out.add(new Change(hall.getKey(), new BlockPos(at.get(i).getAsInt(), at.get(i + 1).getAsInt(), at.get(i + 2).getAsInt()),
                                block(swap[0]), block(swap[1])));
                }
        } catch (IOException e) {
            throw new IllegalStateException("Can't read " + FILE, e);
        }
        return out;
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.withDefaultNamespace(id))
                .orElseThrow(() -> new IllegalStateException("No such block in " + FILE + ": " + id));
    }

    /** Hangs our banners, or with {@code undo} the map's own again. {@code by} moves it all, for tests. */
    public static Result hang(ServerLevel level, BlockPos by, boolean undo) {
        int changed = 0, already = 0, kept = 0;
        for (var c : changes()) {
            var pos = c.pos.offset(by);
            Block from = undo ? c.ours : c.old, to = undo ? c.old : c.ours;
            var now = level.getBlockState(pos);
            if (now.is(to)) already++;
            else if (!now.is(from)) kept++;
            else {
                level.setBlock(pos, to.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                changed++;
            }
        }
        return new Result(changed, already, kept);
    }
}
