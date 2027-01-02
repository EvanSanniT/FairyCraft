package com.arcaneguilds.land;

import com.arcaneguilds.land.LandRules.Box;
import com.arcaneguilds.land.LandRules.Zone;
import com.arcaneguilds.land.LandRules.ZoneType;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Saved with the Overworld as {@code arcaneguilds_land}: staff zones, the PvP setting, guild claims (Overworld
 * chunks), land held by disbanded guilds, members' last-seen times, money owed to offline players, Jewels held in
 * escrow by duels in progress, and duel records.
 */
public final class LandData extends SavedData {
    static final SavedData.Factory<LandData> FACTORY = new SavedData.Factory<>(LandData::new, LandData::load, null);

    public static LandData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_land");
    }

    final Map<String, Zone> zones = new LinkedHashMap<>();
    boolean pvpOutsideZones = true;

    /** Claimed Overworld chunk -> guild key (lower-case name). */
    final Map<Long, String> claims = new HashMap<>();
    /** Guild key -> display name, for every guild or disbanded guild that holds land. */
    final Map<String, String> names = new HashMap<>();
    /** Keys of disbanded guilds whose land is held for staff review (still protected, can't grow). */
    final Map<String, Long> abandoned = new HashMap<>();
    int wildMin, wildMax, buffer = LandRules.DEFAULT_BUFFER;

    final Map<UUID, Long> lastSeen = new HashMap<>();
    final Map<UUID, Long> owed = new HashMap<>();
    /** Jewels a duel in progress holds, per player; paid back at the next start if the server stopped mid-duel. */
    final Map<UUID, Long> escrow = new HashMap<>();
    /** Percent of the bets on a duel event that the house keeps. */
    private int duelCut = 5;
    /** Whether the crowd may bet on duel events. Off by itself: Minecraft's usage guidelines advise against gambling, in-game money included. */
    private boolean duelBets;
    /** Wins, losses, draws per player. */
    final Map<UUID, int[]> record = new HashMap<>();

    // ---- zones ----

    public Collection<Zone> zones() {
        return zones.values();
    }

    public Zone zone(String name) {
        return zones.get(name.toLowerCase(Locale.ROOT));
    }

    public void putZone(Zone z) {
        zones.put(z.name().toLowerCase(Locale.ROOT), z);
        setDirty();
    }

    public boolean removeZone(String name) {
        boolean had = zones.remove(name.toLowerCase(Locale.ROOT)) != null;
        if (had) setDirty();
        return had;
    }

    public boolean pvpOutsideZones() {
        return pvpOutsideZones;
    }

    public void setPvpOutsideZones(boolean on) {
        pvpOutsideZones = on;
        setDirty();
    }

    // ---- claims ----

    public String owner(long chunk) {
        return claims.get(chunk);
    }

    public Set<Long> estate(String guildKey) {
        Set<Long> out = new HashSet<>();
        for (var e : claims.entrySet()) if (e.getValue().equals(guildKey)) out.add(e.getKey());
        return out;
    }

    public void claim(long chunk, String guildKey, String display) {
        claims.put(chunk, guildKey);
        names.put(guildKey, display);
        setDirty();
    }

    public void unclaim(long chunk) {
        String g = claims.remove(chunk);
        if (g != null && !claims.containsValue(g)) {
            names.remove(g);
            abandoned.remove(g);
        }
        setDirty();
    }

    /** Releases every chunk a guild (or disbanded guild) holds. Returns how many. */
    public int release(String guildKey) {
        int n = 0;
        for (var it = claims.entrySet().iterator(); it.hasNext(); )
            if (it.next().getValue().equals(guildKey)) {
                it.remove();
                n++;
            }
        names.remove(guildKey);
        abandoned.remove(guildKey);
        setDirty();
        return n;
    }

    public String displayName(String guildKey) {
        return names.getOrDefault(guildKey, guildKey);
    }

    public boolean isAbandoned(String guildKey) {
        return abandoned.containsKey(guildKey);
    }

    /** A guild disbanded: its land stays protected under its old name for staff review. */
    public void abandon(String guildKey, long when) {
        if (!claims.containsValue(guildKey)) return;
        // rename the key so a new guild of the same name doesn't inherit the land
        String held = guildKey + "#" + when;
        for (var e : claims.entrySet()) if (e.getValue().equals(guildKey)) e.setValue(held);
        names.put(held, names.getOrDefault(guildKey, guildKey));
        names.remove(guildKey);
        abandoned.put(held, when);
        setDirty();
    }

    /** A guild got another name: its land goes with it. */
    public void rename(String from, String to, String display) {
        if (!claims.containsValue(from)) return;
        claims.replaceAll((chunk, key) -> key.equals(from) ? to : key);
        names.remove(from);
        names.put(to, display);
        setDirty();
    }

    public Map<String, Long> abandoned() {
        return abandoned;
    }

    /** Every guild key that holds land, abandoned or not. */
    public Set<String> holders() {
        return new HashSet<>(claims.values());
    }

    public void setWild(int min, int max) {
        wildMin = Math.max(0, min);
        wildMax = Math.max(0, max);
        setDirty();
    }

    public void setBuffer(int chunks) {
        buffer = Math.max(0, Math.min(8, chunks));
        setDirty();
    }

    // ---- players ----

    public void seen(UUID id, long when) {
        lastSeen.put(id, when);
        setDirty();
    }

    public long lastSeen(UUID id) {
        return lastSeen.getOrDefault(id, 0L);
    }

    void owe(UUID id, long amount) {
        owed.merge(id, amount, Long::sum);
        setDirty();
    }

    long takeOwed(UUID id) {
        Long v = owed.remove(id);
        if (v != null) setDirty();
        return v == null ? 0 : v;
    }

    void hold(UUID id, long amount) {
        if (amount <= 0) return;
        escrow.merge(id, amount, Long::sum);
        setDirty();
    }

    void release(UUID id, long amount) {
        if (amount <= 0) return;
        escrow.computeIfPresent(id, (k, v) -> v - amount <= 0 ? null : v - amount);
        setDirty();
    }

    /** Duel stakes left from a server that stopped mid-duel: returned and cleared. */
    Map<UUID, Long> takeEscrow() {
        Map<UUID, Long> out = new HashMap<>(escrow);
        escrow.clear();
        if (!out.isEmpty()) setDirty();
        return out;
    }

    boolean duelBets() {
        return duelBets;
    }

    void setDuelBets(boolean on) {
        duelBets = on;
        setDirty();
    }

    int duelCut() {
        return duelCut;
    }

    void setDuelCut(int percent) {
        duelCut = Math.max(0, Math.min(50, percent));
        setDirty();
    }

    public int[] record(UUID id) {
        return record.getOrDefault(id, new int[3]).clone();
    }

    void addResult(UUID id, int index) {
        record.computeIfAbsent(id, k -> new int[3])[index]++;
        setDirty();
    }

    // ---- saving ----

    static LandData load(CompoundTag tag, HolderLookup.Provider lookup) {
        LandData d = new LandData();
        for (Tag t : tag.getList("zones", Tag.TAG_COMPOUND)) {
            CompoundTag z = (CompoundTag) t;
            ZoneType type = ZoneType.parse(z.getString("type"));
            if (type == null) continue;
            int[] b = z.getIntArray("box");
            if (b.length != 6) continue;
            d.zones.put(z.getString("name").toLowerCase(Locale.ROOT), new Zone(z.getString("name"), type,
                    new Box(z.getString("dim"), b[0], b[1], b[2], b[3], b[4], b[5])));
        }
        d.pvpOutsideZones = !tag.contains("pvp_outside") || tag.getBoolean("pvp_outside");
        CompoundTag claims = tag.getCompound("claims");
        for (String g : claims.getAllKeys()) for (long k : claims.getLongArray(g)) d.claims.put(k, g);
        CompoundTag names = tag.getCompound("names");
        for (String g : names.getAllKeys()) d.names.put(g, names.getString(g));
        CompoundTag ab = tag.getCompound("abandoned");
        for (String g : ab.getAllKeys()) d.abandoned.put(g, ab.getLong(g));
        d.wildMin = tag.getInt("wild_min");
        d.wildMax = tag.getInt("wild_max");
        d.buffer = tag.contains("buffer") ? tag.getInt("buffer") : LandRules.DEFAULT_BUFFER;
        readLongs(tag.getCompound("seen"), d.lastSeen);
        readLongs(tag.getCompound("owed"), d.owed);
        readLongs(tag.getCompound("escrow"), d.escrow);
        d.duelBets = tag.getBoolean("duel_bets");
        if (tag.contains("duel_cut")) d.duelCut = tag.getInt("duel_cut");
        CompoundTag rec = tag.getCompound("record");
        for (String k : rec.getAllKeys()) {
            int[] r = rec.getIntArray(k);
            if (r.length == 3) try {
                d.record.put(UUID.fromString(k), r);
            } catch (IllegalArgumentException ignored) {}
        }
        return d;
    }

    private static void readLongs(CompoundTag t, Map<UUID, Long> into) {
        for (String k : t.getAllKeys()) try {
            into.put(UUID.fromString(k), t.getLong(k));
        } catch (IllegalArgumentException ignored) {}
    }

    private static CompoundTag writeLongs(Map<UUID, Long> from) {
        CompoundTag t = new CompoundTag();
        from.forEach((k, v) -> t.putLong(k.toString(), v));
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        ListTag zl = new ListTag();
        for (Zone z : zones.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("name", z.name());
            t.putString("type", z.type().id());
            t.putString("dim", z.box().dim());
            Box b = z.box();
            t.putIntArray("box", new int[] {b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()});
            zl.add(t);
        }
        tag.put("zones", zl);
        tag.putBoolean("pvp_outside", pvpOutsideZones);
        Map<String, java.util.List<Long>> by = new HashMap<>();
        claims.forEach((k, g) -> by.computeIfAbsent(g, x -> new java.util.ArrayList<>()).add(k));
        CompoundTag ct = new CompoundTag();
        by.forEach((g, ks) -> ct.putLongArray(g, ks.stream().mapToLong(Long::longValue).toArray()));
        tag.put("claims", ct);
        CompoundTag nt = new CompoundTag();
        names.forEach(nt::putString);
        tag.put("names", nt);
        CompoundTag at = new CompoundTag();
        abandoned.forEach(at::putLong);
        tag.put("abandoned", at);
        tag.putInt("wild_min", wildMin);
        tag.putInt("wild_max", wildMax);
        tag.putInt("buffer", buffer);
        tag.putInt("duel_cut", duelCut);
        tag.putBoolean("duel_bets", duelBets);
        tag.put("seen", writeLongs(lastSeen));
        tag.put("owed", writeLongs(owed));
        tag.put("escrow", writeLongs(escrow));
        CompoundTag rt = new CompoundTag();
        record.forEach((k, v) -> rt.putIntArray(k.toString(), v));
        tag.put("record", rt);
        return tag;
    }
}
