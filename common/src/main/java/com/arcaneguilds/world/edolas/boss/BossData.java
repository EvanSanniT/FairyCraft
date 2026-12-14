package com.arcaneguilds.world.edolas.boss;

import com.arcaneguilds.world.edolas.boss.BossRules.Boss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** E3.7: per captain, the arena anchor staff set (if any), the live boss, and when it may wake again. */
public class BossData extends SavedData {
    static final String NAME = "arcaneguilds_edolas_bosses";

    public static final class Slot {
        /** Set by staff with {@code /edolas boss anchor}; otherwise the arena's default spot is used. */
        public @Nullable BlockPos anchor;
        public @Nullable UUID alive;
        /** Overworld game time before which it won't wake (after a defeat). */
        public long readyAt;
        public int defeats;
    }

    private final Map<Boss, Slot> slots = new EnumMap<>(Boss.class);

    public static BossData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(BossData::new, BossData::load, null), NAME);
    }

    public Slot slot(Boss b) {
        return slots.computeIfAbsent(b, k -> new Slot());
    }

    static BossData load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new BossData();
        for (Boss b : Boss.values()) {
            if (!tag.contains(b.id)) continue;
            var c = tag.getCompound(b.id);
            var s = d.slot(b);
            s.anchor = NbtUtils.readBlockPos(c, "anchor").orElse(null);
            s.alive = c.hasUUID("alive") ? c.getUUID("alive") : null;
            s.readyAt = c.getLong("ready_at");
            s.defeats = c.getInt("defeats");
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        for (var e : slots.entrySet()) {
            var s = e.getValue();
            var c = new CompoundTag();
            if (s.anchor != null) c.put("anchor", NbtUtils.writeBlockPos(s.anchor));
            if (s.alive != null) c.putUUID("alive", s.alive);
            c.putLong("ready_at", s.readyAt);
            c.putInt("defeats", s.defeats);
            tag.put(e.getKey().id, c);
        }
        return tag;
    }
}
