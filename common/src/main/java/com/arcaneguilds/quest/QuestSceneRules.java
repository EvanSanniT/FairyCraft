package com.arcaneguilds.quest;

/** The numbers behind {@link QuestScenes}. */
final class QuestSceneRules {
    private QuestSceneRules() {}

    /** How long the circle has to be held, and how long the evidence burns, in ticks. */
    static final int SEAL = 20 * 40, FIRE = 20 * 45;
    /** With this share of their health left, whoever is wanted alive gives up. */
    static final double GIVES_UP = .25;

    /** The lock of a vault: places for the needle, 0 to this. */
    static final int LOCK = 20;

    /** Where the needle is: to and fro, quicker with every tumbler. {@code age} is in ticks and moves on by {@link QuestScenes#STEP}. */
    static int needle(int tumbler, int age) {
        int n = age / QuestScenes.STEP * (tumbler >= 2 ? 2 : 1) % (2 * LOCK);
        return n <= LOCK ? n : 2 * LOCK - n;
    }

    /** How wide the light part of a tumbler is. */
    static int wide(int tumbler) {
        return Math.max(4, 6 - tumbler);
    }

    /** Where it begins: another place for every tumbler. */
    static int green(int lock, int tumbler) {
        return 2 + Math.floorMod(lock * 31 + tumbler * 7, LOCK - 2 - wide(tumbler));
    }

    /** Whether a click opens the tumbler. A needle that has only just left still counts: people see it a moment late. */
    static boolean opens(int lock, int tumbler, int age) {
        for (int late = 0; late <= QuestScenes.STEP; late += QuestScenes.STEP) {
            int at = needle(tumbler, Math.max(0, age - late)), from = green(lock, tumbler);
            if (at >= from && at < from + wide(tumbler)) return true;
        }
        return false;
    }

    /**
     * How much more a guard wonders about somebody in a step; at 100 they raise the alarm. {@code facing} is 1 when they look
     * straight at them. Magic gives anybody away.
     */
    static double notice(double far, double facing, boolean sees, boolean sneaking, boolean running, boolean magic) {
        if (!sees || far > 18) return 0;
        if (magic) return 60;
        double reach = sneaking ? 6 : running ? 15 : 10;
        if (facing < .25 && far > (running ? 7 : 2) || far > reach) return 0;
        double close = 1 - far / reach;
        return (sneaking ? 2 : running ? 9 : 5) * (.5 + close);
    }
}
