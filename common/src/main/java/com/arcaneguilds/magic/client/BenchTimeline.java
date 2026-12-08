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
            case IRON_ROCK_SPIKES -> com.arcaneguilds.magic.SpellGeometry.SPIKES_TICKS;
            case PURPLE_RAIN -> com.arcaneguilds.magic.SpellGeometry.RAIN_TICKS;
            case STORM_SHRED -> 21;
            case TORNADO_SHOT -> com.arcaneguilds.magic.SpellGeometry.TORNADO_TICKS + 3;
            case HOMING_SHOT -> com.arcaneguilds.magic.SpellGeometry.HOMING_TICKS + 3;
            case WATER_LOCK -> com.arcaneguilds.magic.Casting.WATER_LOCK_TICKS;
            case PURPLE_NET -> com.arcaneguilds.magic.Casting.NET_TICKS;
            case STORM_MAIL -> com.arcaneguilds.magic.Casting.MAIL_TICKS;
            case THUNDER_PALACE -> com.arcaneguilds.magic.Casting.PALACE_DELAY + 12;
            case IRON_ROCK_WALL -> com.arcaneguilds.magic.Casting.ROCK_WALL_TICKS;
            case BLACK_WING_MOON_FLASH -> 14;
            case BEAST_SOUL_LIZARDMAN -> 120;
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
