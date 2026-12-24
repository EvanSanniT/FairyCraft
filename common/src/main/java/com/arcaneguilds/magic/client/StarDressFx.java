package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.StarDress;

/** Which Star Dress a player has on, for {@link RequipWorn} and the aura. */
final class StarDressFx {
    private StarDressFx() {}

    private static final java.util.Map<Integer, String> BENCH = new java.util.HashMap<>();

    /** The id of the Star Dress this player wears ("arcaneguilds:star_dress_leo"), or "". */
    static String worn(int playerId) {
        String b = BENCH.get(playerId);
        if (b != null) return b;
        var held = LedgerEffects.powerUpAttachment(playerId);
        return held != null && StarDress.is(held.move.id()) ? held.move.id() : "";
    }

    /** Bench: dress this entity ("" takes the outfit off). */
    static void bench(int playerId, String dress) {
        if (dress == null || dress.isEmpty()) BENCH.remove(playerId);
        else BENCH.put(playerId, dress);
    }

    static void clearBench() {
        BENCH.clear();
    }
}
