package com.arcaneguilds.world.edolas.mobs;

/** E3.4: the spawner's numbers, free of game classes so they can be unit-tested. */
public final class MobRules {
    /** Ore mined in the 3×3 chunks around a spot before it counts as mined out. */
    public static final int MINED_OUT = 12;

    private MobRules() {}

    /** For a player sent to defeat monsters: how many husks are about at once, and the chance per spawner pass that one comes. */
    public static final int JOB_HUSKS = 4;
    public static final double JOB_CHANCE = 0.8;

    /** How many Drained Husks a mined-out spot holds at once: 1 with full reserves, up to 5 as they empty. */
    public static int huskCap(double reservesPercent) {
        double p = Math.max(0, Math.min(100, reservesPercent));
        return 1 + (int) Math.floor((100 - p) / 25);
    }

    /** Chance per spawner pass (every 10 s) that a husk rises: 25% at full reserves, rising to 75% when empty. */
    public static double huskChance(double reservesPercent) {
        double p = Math.max(0, Math.min(100, reservesPercent));
        return 0.25 + 0.5 * (1 - p / 100);
    }

    public static boolean minedOut(int minedAround) {
        return minedAround >= MINED_OUT;
    }
}
