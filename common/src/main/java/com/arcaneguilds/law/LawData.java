package com.arcaneguilds.law;

import com.arcaneguilds.law.LawRules.Crime;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The Magic Council's files, saved with the world: every mage's reputation, record, bounty and debt. */
public final class LawData extends SavedData {
    private static final String FILE = "arcaneguilds_law";
    private static final Factory<LawData> FACTORY = new Factory<>(LawData::new, LawData::load, null);
    /** 1: crimes cost a fifth less than they did at first (Dec 26 2026). */
    private static final int PRICES = 1;
    /** How many of the latest deeds are kept. */
    static final int DEEDS = 8;

    /** Something that changed a mage's reputation, and when. */
    public record Deed(String text, int points, long at) {}

    /** What the Council knows about one mage. */
    public static final class File {
        public final UUID id;
        public String name = "";
        public int reputation;
        /** The law's bounty on them, and what they still owe the Council. */
        public long bounty, debt;
        /** The part of the debt that belongs to those who brought them down: they are paid first. */
        final Map<UUID, Long> owed = new java.util.LinkedHashMap<>();
        /** What the Magic Council thinks of one of its officers, or -1 for everybody else; and until when it won't have them. */
        public int trust = -1;
        long barred;
        /** When the black market last sold them papers, and what they bought from the stock of which day part. */
        long papers, stock;
        final java.util.Set<String> bought = new java.util.HashSet<>();
        final Map<Crime, Integer> crimes = new java.util.EnumMap<>(Crime.class);
        long lastCrime;
        /** Who brought them in, and when that last made the hunter's name. */
        final Map<UUID, Long> caught = new HashMap<>();
        final List<Deed> deeds = new ArrayList<>();

        File(UUID id) {
            this.id = id;
        }

        public int stars() {
            return LawRules.stars(bounty);
        }

        public int priors(Crime c, long now) {
            return LawRules.faded(crimes.getOrDefault(c, 0), lastCrime, now);
        }

        /** How often they did something, as far as the Council remembers. */
        public int crimesOf(Crime c) {
            return priors(c, System.currentTimeMillis());
        }

        public List<Deed> deeds() {
            return List.copyOf(deeds);
        }
    }

    private final Map<UUID, File> files = new HashMap<>();

    public static LawData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    /** Somebody's file, opened if there was none. */
    public File file(UUID id) {
        return files.computeIfAbsent(id, File::new);
    }

    public Collection<File> all() {
        return files.values();
    }

    /** Those with the biggest bounty first. */
    public List<File> wanted() {
        return files.values().stream().filter(f -> f.bounty > 0).sorted(Comparator.comparingLong((File f) -> -f.bounty).thenComparing(f -> f.name)).toList();
    }

    /** Puts a crime in somebody's file and its price on their head. Returns what it added. */
    long crime(File f, Crime c, long now) {
        for (var k : Crime.values()) f.crimes.computeIfPresent(k, (x, n) -> LawRules.faded(n, f.lastCrime, now));
        long price = LawRules.price(c, f.crimes.getOrDefault(c, 0));
        f.crimes.merge(c, 1, Integer::sum);
        f.lastCrime = now;
        f.bounty += price;
        setDirty();
        return price;
    }

    /** Changes a reputation and notes why; the same deed again within the hour is one line with its points added up. */
    void deed(File f, String text, int points, long now) {
        int was = f.reputation;
        f.reputation = Math.clamp((long) was + points, LawRules.WORST, LawRules.BEST);
        var last = f.deeds.isEmpty() ? null : f.deeds.getFirst();
        if (last != null && last.text.equals(text) && now - last.at < 60 * 60 * 1000L) f.deeds.set(0, new Deed(text, last.points + points, now));
        else f.deeds.addFirst(new Deed(text, points, now));
        while (f.deeds.size() > DEEDS) f.deeds.removeLast();
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        for (var f : files.values()) {
            var t = new CompoundTag();
            t.putUUID("id", f.id);
            t.putString("name", f.name);
            t.putInt("reputation", f.reputation);
            t.putLong("bounty", f.bounty);
            t.putLong("debt", f.debt);
            var owed = new CompoundTag();
            f.owed.forEach((who, much) -> owed.putLong(who.toString(), much));
            t.put("owed", owed);
            var caught = new CompoundTag();
            f.caught.forEach((who, at) -> caught.putLong(who.toString(), at));
            t.put("caught", caught);
            t.putInt("trust", f.trust);
            t.putLong("barred", f.barred);
            t.putLong("papers", f.papers);
            t.putLong("stock", f.stock);
            t.putString("bought", String.join(",", f.bought));
            t.putLong("last_crime", f.lastCrime);
            var crimes = new CompoundTag();
            f.crimes.forEach((c, n) -> crimes.putInt(c.name(), n));
            t.put("crimes", crimes);
            var deeds = new ListTag();
            for (var d : f.deeds) {
                var e = new CompoundTag();
                e.putString("text", d.text);
                e.putInt("points", d.points);
                e.putLong("at", d.at);
                deeds.add(e);
            }
            t.put("deeds", deeds);
            list.add(t);
        }
        tag.put("files", list);
        tag.putInt("prices", PRICES);
        return tag;
    }

    static LawData load(CompoundTag tag, HolderLookup.Provider registries) {
        var d = new LawData();
        for (var e : tag.getList("files", Tag.TAG_COMPOUND)) {
            var t = (CompoundTag) e;
            var f = d.file(t.getUUID("id"));
            f.name = t.getString("name");
            f.reputation = t.getInt("reputation");
            if (t.contains("trust")) f.trust = t.getInt("trust");
            f.barred = t.getLong("barred");
            for (String who : t.getCompound("caught").getAllKeys()) f.caught.put(UUID.fromString(who), t.getCompound("caught").getLong(who));
            f.papers = t.getLong("papers");
            f.stock = t.getLong("stock");
            if (!t.getString("bought").isEmpty()) f.bought.addAll(java.util.List.of(t.getString("bought").split(",")));
            f.bounty = t.getLong("bounty");
            f.debt = t.getLong("debt");
            if (tag.getInt("prices") < PRICES) {                                    // what was set at the old prices comes down with them
                f.bounty = f.bounty * 4 / 5;
                f.debt = f.debt * 4 / 5;
            }
            for (String who : t.getCompound("owed").getAllKeys()) f.owed.put(UUID.fromString(who), t.getCompound("owed").getLong(who));
            f.lastCrime = t.getLong("last_crime");
            var crimes = t.getCompound("crimes");
            for (var c : Crime.values()) if (crimes.contains(c.name())) f.crimes.put(c, crimes.getInt(c.name()));
            for (var x : t.getList("deeds", Tag.TAG_COMPOUND)) {
                var o = (CompoundTag) x;
                f.deeds.add(new Deed(o.getString("text"), o.getInt("points"), o.getLong("at")));
            }
        }
        return d;
    }
}
