package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.StarDress;

/** Which Star Dress a player has on, for {@link RequipWorn} and the aura. */
final class StarDressFx {
    private StarDressFx() {}

    private static int benchId = -1;
    private static String benchDress = "";

    /** The id of the Star Dress this player wears ("arcaneguilds:star_dress_leo"), or "". */
    static String worn(int playerId) {
        if (playerId == benchId) return benchDress;
        var held = LedgerEffects.powerUpAttachment(playerId);
        return held != null && StarDress.is(held.move.id()) ? held.move.id() : "";
    }

    /** Bench: dress this entity ("" takes the outfit off). */
    static void bench(int playerId, String dress) {
        benchId = dress.isEmpty() ? -1 : playerId;
        benchDress = dress;
    }
}
