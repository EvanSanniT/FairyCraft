package com.arcaneguilds.pet;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/** What warms a Mystery Egg and what comes out of it: plain Java, so JUnit can check it without the game. */
public final class EggRules {
    private EggRules() {}

    /** What its carrier did, and the pet that likes it. The numbers are the warmth one of them gives. */
    public enum Deed {
        /** A monster beaten by day, indoors or underground. */
        FIGHT(PetKind.PUP, 6),
        /** A monster beaten at night under the open sky. */
        NIGHT(PetKind.BAT, 9),
        /** A boss, in the wild, a story or a rematch. */
        BOSS(PetKind.GOLEM, 120),
        /** A visit to Pandemonium or the Sky Labyrinth that ended well. */
        DUNGEON(PetKind.MIMIC, 200),
        /** Sixty-four blocks of land that weren't walked, flown or driven over lately. */
        TRAVEL(PetKind.LAMB, 10),
        /** The same, swimming or in a boat. */
        SWIM(PetKind.TURTLE, 25),
        /** A fish on the hook. */
        FISH(PetKind.TURTLE, 40),
        /** A finished quest. */
        QUEST(PetKind.PENGUIN, 80);

        public final PetKind pet;
        public final int warmth;

        Deed(PetKind pet, int warmth) {
            this.pet = pet;
            this.warmth = warmth;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** This much warmth and it hatches: an hour or two of play. */
    public static final int HATCH = 1000;
    /** Whatever its carrier did, now and then it is a chicken (Evan, Dec 27: "like 2%"). */
    public static final double CHICKEN = .02;
    /** Paid when its carrier has every pet it could hatch into. */
    public static final int NOBODY_NEW = 15_000;

    /** Chances to find an egg; each eligible miss contributes to the next roll, so bad luck ends. */
    public static final double FROM_BOSS = .005, FROM_DUNGEON = .02, FROM_TREASURE = .01, FROM_VAULT = .05;

    public static final long FIND_INTERVAL = 4L * 60 * 60 * 20;

    public static double afterMiss(double missed, double base) {
        return Math.min(2, missed + base / 4);
    }

    public static int total(Map<Deed, Integer> warmth) {
        return warmth.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** How it feels in the hand, 0 (cold) to 3 (about to hatch). */
    public static int stage(int total) {
        return total <= 0 ? 0 : Math.min(3, 1 + total * 3 / HATCH);
    }

    /** What its carrier did most, by pet, or null for a cold egg. */
    public static PetKind likes(Map<Deed, Integer> warmth, Set<PetKind> without) {
        var each = new EnumMap<PetKind, Integer>(PetKind.class);
        warmth.forEach((d, n) -> {
            if (n > 0 && !without.contains(d.pet)) each.merge(d.pet, n, Integer::sum);
        });
        return each.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
    }

    /**
     * Who hatches: rarely the chicken, else the pet for what its carrier did most among those they don't have yet, else any
     * other they lack. Null when there is nobody new. {@code roll} is 0 to 1.
     */
    public static PetKind hatch(Map<Deed, Integer> warmth, Set<PetKind> owned, double roll) {
        if (roll < CHICKEN && !owned.contains(PetKind.CHICKEN)) return PetKind.CHICKEN;
        var kind = likes(warmth, owned);
        if (kind != null) return kind;
        for (var d : Deed.values()) if (!owned.contains(d.pet)) return d.pet;
        return null;
    }

    /** The chance of a search after {@code misses} worth of chances came to nothing. */
    public static double chance(double base, double missed) {
        // A slower start than a linear bonus. Previously banked guaranteed finds remain guaranteed.
        double progress = Math.clamp(missed / 2, 0, 1);
        return Math.min(1, base + progress * progress);
    }
}
