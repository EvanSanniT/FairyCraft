package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.Move;

/** Sample points for the 0.8.1 renderer. Linger deliberately includes the first expired frame. */
final class BenchTimeline {
    private BenchTimeline() {}

    static int duration(Move m) {
        return switch (m) {
            case ICE_MAKE_SHIELD -> 45;
            case SATAN_SOUL -> 140;
            case BEAST_ARM_IRON_BULL -> 120;
            case IRON_ROCK_SPIKES -> 16;
            case PURPLE_RAIN -> 9;
            case STORM_SHRED -> 21;
            case TORNADO_SHOT -> 11;
            case HOMING_SHOT -> 13;
            default -> 10;
        };
    }

    static int sample(Move move, int beat) {
        return switch (beat) {
            case 0 -> 0;
            case 1 -> move.tell - 1;
            case 2 -> move.tell + 1;
            case 3 -> move.tell + duration(move) - 2;
            case 4 -> move.tell + duration(move);
            default -> throw new IllegalArgumentException("Unknown capture beat " + beat);
        };
    }
}
