package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.MoveDef;

/** Sample points for the bench renderer derived from {@link FxPresets} durations and offsets. */
final class BenchTimeline {
    private BenchTimeline() {}

    static int duration(MoveDef m) {
        return FxPresets.get(m).duration();
    }

    static int sample(MoveDef move, int beat) {
        int tell = move.windupTicks();
        return switch (beat) {
            case 0 -> 0;
            case 1 -> tell - 1;
            case 2 -> tell + 1;
            case 3 -> tell + impactOffset(move);
            case 4 -> tell + duration(move);
            default -> throw new IllegalArgumentException("Unknown capture beat " + beat);
        };
    }

    private static int impactOffset(MoveDef move) {
        return FxPresets.get(move).impactOffset();
    }
}
