package com.arcaneguilds.quest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.TreeMap;

/**
 * Step 4.3: named places quests point at ("hakobe_cave", "onibus_station"). The world builders (Brad, staff) set
 * them with {@code /fc quest place <id> [radius]} where they built the spot, so quest data never holds coordinates.
 * A quest whose place isn't set yet still works: reach tasks pass and foes gather around the player.
 */
public final class QuestPlaces extends SavedData {
    public record Place(ResourceKey<Level> dimension, BlockPos pos, int radius) {}

    private static final String FILE = "arcaneguilds_quest_places";
    private static final Factory<QuestPlaces> FACTORY = new Factory<>(QuestPlaces::new, QuestPlaces::load, null);

    private final Map<String, Place> places = new TreeMap<>();

    public static QuestPlaces of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public Place get(String id) {
        return id == null || id.isBlank() ? null : places.get(id);
    }

    /** Where the place is for this player: at the wild landmark they are at if it has one ({@link WildLands}), else where it was set, or the nearest of a person who stands in several spots. */
    public static Place near(ServerPlayer p, String id) {
        var wild = WildLands.place(p.serverLevel(), p.blockPosition(), id);
        if (wild != null) return wild;
        if (id != null && id.startsWith("land:")) return Provinces.middle(p.serverLevel(), id.substring(5));
        return id != null && id.startsWith(NPC) ? of(p.server).nearest(id.substring(NPC.length()), p) : of(p.server).get(id);
    }

    public Map<String, Place> all() {
        return java.util.Collections.unmodifiableMap(places);
    }

    public void set(String id, ServerPlayer at, int radius) {
        places.put(id, new Place(at.level().dimension(), at.blockPosition(), Math.max(2, radius)));
        setDirty();
    }

    /** Step 4.11: where quest givers stand, so quest directions can point at them ("npc:<person>"). */
    public static final String NPC = "npc:";

    /**
     * Marks one more of a person who already stands somewhere: {@code guild_trainer#2}. The training grounds have a
     * Guild Trainer at every stop, while the one in town stays the one quests name.
     */
    public static final String COPY = "#";

    /** "guild_trainer" for "guild_trainer#2". */
    static String person(String spot) {
        int at = spot.indexOf(COPY);
        return at < 0 ? spot : spot.substring(0, at);
    }

    /** Where this person stands, the nearest to {@code p} when there are several. Null when nobody placed them. */
    public Place nearest(String person, ServerPlayer p) {
        Place best = places.get(NPC + person);
        for (var e : places.entrySet()) {
            if (!e.getKey().startsWith(NPC + person + COPY)) continue;
            var o = e.getValue();
            if (best == null || o.dimension() == p.level().dimension() && (best.dimension() != o.dimension()
                    || o.pos().distSqr(p.blockPosition()) < best.pos().distSqr(p.blockPosition()))) best = o;
        }
        return best;
    }

    /** Sets a place from a build instead of from where a staff member stands ({@link QuestWorld}). */
    void set(String id, ResourceKey<Level> dimension, BlockPos pos, int radius) {
        places.put(id, new Place(dimension, pos.immutable(), Math.max(2, radius)));
        setDirty();
    }

    public void noteNpc(String person, ServerLevel level, BlockPos pos) {
        if (person == null || person.isBlank()) return;
        var old = places.get(NPC + person);
        if (old != null && old.dimension() == level.dimension() && old.pos().closerThan(pos, 2)) return;
        places.put(NPC + person, new Place(level.dimension(), pos, 3));
        setDirty();
    }

    /** The giver who stood at {@code pos} is gone for good. Another copy elsewhere notes itself again within seconds. */
    public void forgetNpc(String person, ServerLevel level, BlockPos pos) {
        var old = places.get(NPC + person);
        if (old != null && old.dimension() == level.dimension() && old.pos().closerThan(pos, 4)) remove(NPC + person);
    }

    public boolean remove(String id) {
        boolean had = places.remove(id) != null;
        if (had) setDirty();
        return had;
    }

    /** True when the player stands inside the place. */
    public static boolean inside(Place place, ServerPlayer p) {
        return place != null && p.level().dimension() == place.dimension()
                && p.blockPosition().distSqr(place.pos()) <= (double) place.radius() * place.radius();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        places.forEach((id, p) -> {
            var t = new CompoundTag();
            t.putString("dim", p.dimension().location().toString());
            t.putLong("pos", p.pos().asLong());
            t.putInt("r", p.radius());
            tag.put(id, t);
        });
        return tag;
    }

    static QuestPlaces load(CompoundTag tag, HolderLookup.Provider registries) {
        var out = new QuestPlaces();
        for (String id : tag.getAllKeys()) {
            var t = tag.getCompound(id);
            out.places.put(id, new Place(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))),
                    BlockPos.of(t.getLong("pos")), t.getInt("r")));
        }
        return out;
    }
}
