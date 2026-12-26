package com.arcaneguilds.crate;

import com.mojang.logging.LogUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What the crates remember, saved with the world: prizes waiting to be collected, the last openings and weekly rewards. */
public final class CrateData extends SavedData {
    private static final String FILE = "arcaneguilds_crates";
    private static final Factory<CrateData> FACTORY = new Factory<>(CrateData::new, CrateData::load, null);

    /** One opening. {@code at} is in epoch milliseconds. */
    public record Opening(long at, String crate, String prize) {}

    private static final class Person {
        final List<ItemStack> waiting = new ArrayList<>();
        /** Items that can't be read (their mod was removed): kept as they were, in case it comes back. */
        final List<CompoundTag> unreadable = new ArrayList<>();
        final List<Opening> log = new ArrayList<>();
        /** The week each once-a-week reward was last paid. */
        final Map<String, Long> weekly = new HashMap<>();
        VoteRules.State votes = VoteRules.State.NONE;
    }

    private final Map<UUID, Person> people = new HashMap<>();

    public static CrateData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    private Person person(UUID id) {
        return people.computeIfAbsent(id, k -> new Person());
    }

    /** Keeps a stack for this player until they collect it. */
    public void keep(UUID id, ItemStack stack) {
        if (stack.isEmpty()) return;
        var waiting = person(id).waiting;
        var rest = stack.copy();
        for (var w : waiting) {
            if (!ItemStack.isSameItemSameComponents(w, rest)) continue;
            int move = Math.min(rest.getCount(), w.getMaxStackSize() - w.getCount());
            if (move <= 0) continue;
            w.grow(move);
            rest.shrink(move);
        }
        while (!rest.isEmpty()) waiting.add(rest.split(rest.getMaxStackSize()));
        setDirty();
    }

    /** Copies of what is waiting for this player. */
    public List<ItemStack> waiting(UUID id) {
        var p = people.get(id);
        return p == null ? List.of() : p.waiting.stream().map(ItemStack::copy).toList();
    }

    /** Takes everything that waits; whatever doesn't fit has to be {@link #keep kept} again. */
    public List<ItemStack> take(UUID id) {
        var p = people.get(id);
        if (p == null || p.waiting.isEmpty()) return List.of();
        var out = List.copyOf(p.waiting);
        p.waiting.clear();
        setDirty();
        return out;
    }

    public void log(UUID id, Opening o) {
        var log = person(id).log;
        log.addFirst(o);
        while (log.size() > CrateRules.LOG_SIZE) log.removeLast();
        setDirty();
    }

    /** The last openings, newest first. */
    public List<Opening> log(UUID id) {
        var p = people.get(id);
        return p == null ? List.of() : List.copyOf(p.log);
    }

    /** True the first time this is asked in a week, for rewards paid once a week. */
    public boolean firstThisWeek(UUID id, String reward, long week) {
        Long last = person(id).weekly.put(reward, week);
        if (last != null && last == week) return false;
        setDirty();
        return true;
    }

    public VoteRules.State votes(UUID id) {
        var p = people.get(id);
        return p == null ? VoteRules.State.NONE : p.votes;
    }

    public void votes(UUID id, VoteRules.State state) {
        person(id).votes = state;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new ListTag();
        people.forEach((id, p) -> {
            var e = new CompoundTag();
            e.putUUID("id", id);
            var waiting = new ListTag();
            for (var s : p.waiting) waiting.add(s.save(registries));
            for (var u : p.unreadable) waiting.add(u.copy());
            e.put("waiting", waiting);
            var log = new ListTag();
            for (var o : p.log) {
                var t = new CompoundTag();
                t.putLong("at", o.at);
                t.putString("crate", o.crate);
                t.putString("prize", o.prize);
                log.add(t);
            }
            e.put("log", log);
            var weekly = new CompoundTag();
            p.weekly.forEach(weekly::putLong);
            e.put("weekly", weekly);
            if (p.votes.streak() > 0) {
                var votes = new CompoundTag();
                votes.putLong("day", p.votes.day());
                votes.putInt("streak", p.votes.streak());
                votes.putInt("count", p.votes.count());
                votes.putString("sites", String.join("\n", p.votes.sites()));
                e.put("votes", votes);
            }
            list.add(e);
        });
        tag.put("people", list);
        return tag;
    }

    public static CrateData load(CompoundTag tag, HolderLookup.Provider registries) {
        var d = new CrateData();
        for (Tag t : tag.getList("people", Tag.TAG_COMPOUND)) {
            var e = (CompoundTag) t;
            if (!e.hasUUID("id")) continue;
            var p = d.person(e.getUUID("id"));
            for (Tag w : e.getList("waiting", Tag.TAG_COMPOUND)) {
                var stack = ItemStack.parse(registries, w).orElse(ItemStack.EMPTY);
                if (!stack.isEmpty()) {
                    p.waiting.add(stack);
                    continue;
                }
                LogUtils.getLogger().warn("A crate prize waiting for {} can't be read; it is kept but not shown", e.getUUID("id"));
                p.unreadable.add((CompoundTag) w.copy());
            }
            for (Tag l : e.getList("log", Tag.TAG_COMPOUND)) {
                var o = (CompoundTag) l;
                p.log.add(new Opening(o.getLong("at"), o.getString("crate"), o.getString("prize")));
            }
            var weekly = e.getCompound("weekly");
            for (String k : weekly.getAllKeys()) p.weekly.put(k, weekly.getLong(k));
            if (e.contains("votes")) {
                var votes = e.getCompound("votes");
                p.votes = new VoteRules.State(votes.getLong("day"), votes.getInt("streak"), votes.getInt("count"),
                        votes.getString("sites").lines().collect(java.util.stream.Collectors.toSet()));
            }
        }
        return d;
    }
}
