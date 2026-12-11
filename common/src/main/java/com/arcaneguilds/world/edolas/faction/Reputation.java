package com.arcaneguilds.world.edolas.faction;

import net.minecraft.nbt.CompoundTag;

import java.util.EnumMap;
import java.util.Map;

/**
 * E3.1: one player's reputation with each faction. Pure rules, no world access, so it can be unit-tested.
 * The Royal Army and Edolas Fairy Tail are mutually exclusive above Friendly: while one is Honoured or better,
 * gains with the other stop just short of Honoured.
 */
public final class Reputation {
    public static final int MIN = -6000, MAX = 12000;

    /** What a change did. {@code capped} means the rival faction held it below Honoured. */
    public record Change(Faction faction, int before, int after, boolean capped) {
        public Standing from() {
            return Standing.of(before);
        }

        public Standing to() {
            return Standing.of(after);
        }

        public boolean tierChanged() {
            return from() != to();
        }

        public int delta() {
            return after - before;
        }
    }

    private final Map<Faction, Integer> values = new EnumMap<>(Faction.class);

    public int get(Faction f) {
        return values.getOrDefault(f, 0);
    }

    public Standing standing(Faction f) {
        return Standing.of(get(f));
    }

    /** The highest this faction can reach right now. */
    public int ceiling(Faction f) {
        Faction rival = f.rival();
        if (rival != null && standing(rival).atLeast(Standing.HONOURED)) return Standing.HONOURED.floor - 1;
        return MAX;
    }

    public Change add(Faction f, int delta) {
        int before = get(f);
        long target = (long) before + delta;
        boolean capped = false;
        if (delta > 0) {
            int ceiling = ceiling(f);
            if (target > ceiling) {
                // Never pull an existing value down because of the cap.
                capped = ceiling < MAX;
                target = Math.max(before, ceiling);
            }
        }
        int after = (int) Math.max(MIN, Math.min(MAX, target));
        values.put(f, after);
        return new Change(f, before, after, capped && after < before + delta);
    }

    /** Staff override: sets a value directly (still within MIN–MAX, ignoring the rival cap). */
    public Change set(Faction f, int value) {
        int before = get(f);
        int after = Math.max(MIN, Math.min(MAX, value));
        values.put(f, after);
        return new Change(f, before, after, false);
    }

    public CompoundTag save() {
        var tag = new CompoundTag();
        for (var e : values.entrySet()) tag.putInt(e.getKey().id(), e.getValue());
        return tag;
    }

    public static Reputation load(CompoundTag tag) {
        var r = new Reputation();
        for (Faction f : Faction.values()) if (tag.contains(f.id())) r.set(f, tag.getInt(f.id()));
        return r;
    }

    /** Black-market price cut for a Fairy Tail standing, in percent. */
    public static int blackMarketDiscount(Standing fairyTail) {
        return switch (fairyTail) {
            case FRIENDLY -> 10;
            case HONOURED -> 20;
            case EXALTED -> 30;
            default -> 0;
        };
    }

    /** Quartermaster and envoy price cut for their own faction's standing, in percent. */
    public static int vendorDiscount(Standing s) {
        return switch (s) {
            case HONOURED -> 10;
            case EXALTED -> 20;
            default -> 0;
        };
    }

    /** Price after a percent discount, never below 1. */
    public static int discounted(int price, int percent) {
        return Math.max(1, price - Math.round(price * percent / 100f));
    }
}
