package com.arcaneguilds.magic.progress;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.SecondOrigin;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.18 (Phase 4 Part 9a): Cached server leaderboards ({@code /fc top level|prestige|mastery|bosses|duels})
 * and persistent snapshots so offline players remain ranked. Duel records read directly from {@link LandData},
 * where Iced Shell fights end as draws before the caster falls (counting for nobody).
 */
public final class Leaderboards extends SavedData {
    private static final String FILE = "arcaneguilds_leaderboards";
    private static final Factory<Leaderboards> FACTORY = new Factory<>(Leaderboards::new, Leaderboards::load, null);
    public static final int TOP_LIMIT = 10;
    public static final long CACHE_TICKS = 1200L; // 60 s cache

    public enum Category {
        LEVEL("level", "Level"),
        PRESTIGE("prestige", "Prestige"),
        MASTERY("mastery", "Mastery Stars"),
        BOSSES("bosses", "Bosses Defeated"),
        DUELS("duels", "Duel Wins");

        public final String id;
        public final String label;

        Category(String id, String label) {
            this.id = id;
            this.label = label;
        }

        public static Category parse(String raw) {
            if (raw == null) return null;
            String k = raw.trim().toLowerCase(Locale.ROOT);
            for (Category c : values()) if (c.id.equals(k)) return c;
            return null;
        }
    }

    public record Snapshot(
            UUID id,
            String name,
            String school,
            int level,
            int prestige,
            boolean secondOrigin,
            int masteryStars,
            int bosses,
            int duelWins,
            int duelLosses,
            int duelDraws,
            List<String> topSpells
    ) {
        public long score(Category cat) {
            return switch (cat) {
                case LEVEL -> level;
                case PRESTIGE -> prestige;
                case MASTERY -> masteryStars;
                case BOSSES -> bosses;
                case DUELS -> duelWins;
            };
        }
    }

    private record Cached(long builtAt, List<Snapshot> entries) {}

    private final Map<UUID, Snapshot> snapshots = new HashMap<>();
    private final Map<Category, Cached> cache = new EnumMap<>(Category.class);

    public static Leaderboards get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public void invalidateCache() {
        cache.clear();
    }

    /** Pure-Java ranking helper (unit-tested): top {@value #TOP_LIMIT} sorted descending by category score, then name. */
    public static List<Snapshot> rank(Iterable<Snapshot> all, Category cat, int limit) {
        List<Snapshot> list = new ArrayList<>();
        for (Snapshot s : all) list.add(s);
        list.sort(Comparator.comparingLong((Snapshot s) -> s.score(cat)).reversed()
                .thenComparing(Comparator.comparingInt(Snapshot::prestige).reversed())
                .thenComparing(Snapshot::name, String.CASE_INSENSITIVE_ORDER));
        return list.size() > limit ? List.copyOf(list.subList(0, limit)) : List.copyOf(list);
    }

    /** Computes total mastery stars earned across all spells (levels above 1). */
    public static int masteryStars(MagicData d) {
        if (d == null) return 0;
        int stars = 0;
        var col = d.collection();
        for (var m : MagicKits.active().moves().values()) {
            int uses = col.uses(m.id());
            if (uses > 0) stars += Math.max(0, Mastery.level(uses) - 1);
        }
        return stars;
    }

    /** Returns up to 4 most-used spells formatted as {@code "Title (uses)"}. */
    public static List<String> topSpells(MagicData d) {
        if (d == null) return List.of();
        var col = d.collection();
        var entries = new ArrayList<Map.Entry<String, Integer>>();
        for (var m : MagicKits.active().moves().values()) {
            int uses = col.uses(m.id());
            if (uses > 0) entries.add(Map.entry(m.id(), uses));
        }
        entries.sort(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry::getKey));
        List<String> out = new ArrayList<>();
        for (int i = 0; i < Math.min(4, entries.size()); i++) {
            var e = entries.get(i);
            var def = MagicKits.def(e.getKey());
            String title = def != null ? def.title() : e.getKey();
            out.add(title + " (" + e.getValue() + ")");
        }
        return List.copyOf(out);
    }

    public Snapshot capture(ServerPlayer p) {
        MagicData d = PlayerStore.INSTANCE.magic(p);
        int[] duel = LandData.get(p.server).record(p.getUUID());
        Snapshot snap = new Snapshot(
                p.getUUID(),
                p.getGameProfile().getName(),
                d.hasChosen() ? d.schoolId() : "none",
                com.arcaneguilds.magic.EvenLevel.level(p),
                com.arcaneguilds.magic.EvenLevel.prestige(p),
                SecondOrigin.released(p),
                masteryStars(d),
                d.records().bossesDefeated(),
                duel[0],
                duel[1],
                duel[2],
                topSpells(d)
        );
        snapshots.put(p.getUUID(), snap);
        setDirty();
        return snap;
    }

    /** Returns the cached top-10 leaderboard for {@code cat} (refreshes online players when cache expires). */
    public List<Snapshot> top(MinecraftServer server, Category cat) {
        long now = server.overworld().getGameTime();
        Cached hit = cache.get(cat);
        if (hit != null && now - hit.builtAt() < CACHE_TICKS) return hit.entries();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) capture(p);
        // Also refresh duel records for offline snapshots so draws/forfeits reflect immediately.
        LandData land = LandData.get(server);
        for (UUID id : new ArrayList<>(snapshots.keySet())) {
            Snapshot prev = snapshots.get(id);
            int[] duel = land.record(id);
            if (duel[0] != prev.duelWins || duel[1] != prev.duelLosses || duel[2] != prev.duelDraws) {
                snapshots.put(id, new Snapshot(prev.id, prev.name, prev.school, prev.level, prev.prestige,
                        prev.secondOrigin, prev.masteryStars, prev.bosses, duel[0], duel[1], duel[2], prev.topSpells));
                setDirty();
            }
        }
        List<Snapshot> ranked = rank(snapshots.values(), cat, TOP_LIMIT);
        cache.put(cat, new Cached(now, ranked));
        return ranked;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Snapshot s : snapshots.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("id", s.id);
            t.putString("name", s.name);
            t.putString("school", s.school);
            t.putInt("level", s.level);
            t.putInt("prestige", s.prestige);
            t.putBoolean("second_origin", s.secondOrigin);
            t.putInt("mastery", s.masteryStars);
            t.putInt("bosses", s.bosses);
            t.putInt("duel_w", s.duelWins);
            t.putInt("duel_l", s.duelLosses);
            t.putInt("duel_d", s.duelDraws);
            ListTag spells = new ListTag();
            for (String sp : s.topSpells) spells.add(StringTag.valueOf(sp));
            t.put("top_spells", spells);
            list.add(t);
        }
        tag.put("players", list);
        return tag;
    }

    static Leaderboards load(CompoundTag tag, HolderLookup.Provider registries) {
        Leaderboards lb = new Leaderboards();
        for (Tag raw : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            List<String> spells = new ArrayList<>();
            for (Tag s : t.getList("top_spells", Tag.TAG_STRING)) spells.add(s.getAsString());
            UUID id = t.getUUID("id");
            lb.snapshots.put(id, new Snapshot(
                    id, t.getString("name"), t.getString("school"),
                    t.getInt("level"), t.getInt("prestige"), t.getBoolean("second_origin"),
                    t.getInt("mastery"), t.getInt("bosses"),
                    t.getInt("duel_w"), t.getInt("duel_l"), t.getInt("duel_d"),
                    List.copyOf(spells)
            ));
        }
        return lb;
    }
}
