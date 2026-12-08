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
            case ICE_MAKE_LANCE, EXPLOSION_CARDS -> 10;
            case OPEN_GATE_LEO -> 12;
            case OPEN_GATE_AQUARIUS -> 22;
            case SOLID_SCRIPT_FIRE, LINE_FORMATION, ICE_MAKE_EAGLE, ALTAIRIS -> 10;
            case SOLID_SCRIPT_GUARD -> com.arcaneguilds.magic.Casting.SCRIPT_GUARD_TICKS;
            case DARK_ECRITURE_PAIN -> com.arcaneguilds.magic.Casting.PAIN_TICKS;
            case DARK_ECRITURE_REFLECTION -> com.arcaneguilds.magic.Casting.REFLECT_TICKS;
            case ANIMAL_SOUL_CAT -> 12;
            case ANIMAL_SOUL_PENGUIN -> com.arcaneguilds.magic.Casting.PENGUIN_DELAY + 12;
            case X_FORMATION -> com.arcaneguilds.magic.Casting.X_FORMATION_TICKS;
            case GROUND_SHATTERING_WAVE -> 14;
            case FIVE_LAYERED_SACRED_SONG -> 16;
            case ICE_MAKE_SNOW_DRAGON -> 16;
            case UNDRAWN_SLICE_KATA -> 12;
            case GRAVITY_CHANGE -> com.arcaneguilds.magic.Casting.GRAVITY_TICKS;
            case GRAND_CHARIOT -> com.arcaneguilds.magic.Casting.CHARIOT_DELAY + 14;
            default -> 10;
        };
    }

    static int sample(Move move, int beat) {
        return switch (beat) {
            case 0 -> 0;
            case 1 -> move.tell - 1;
            case 2 -> move.tell + 1;
            case 3 -> move.tell + impactOffset(move);
            case 4 -> move.tell + duration(move);
            default -> throw new IllegalArgumentException("Unknown capture beat " + beat);
        };
    }

    /** Peak/impact tick before long or delayed effects start fading or sinking away. */
    private static int impactOffset(Move move) {
        return switch (move) {
            case THUNDER_PALACE -> com.arcaneguilds.magic.Casting.PALACE_DELAY + 1;
            case PURPLE_NET -> 16;
            case STORM_MAIL -> 20;
            case IRON_ROCK_WALL -> 104;
            case WATER_LOCK -> 24;
            case BLACK_WING_MOON_FLASH -> 6;
            case SOLID_SCRIPT_GUARD -> 20;
            case DARK_ECRITURE_PAIN -> 16;
            case DARK_ECRITURE_REFLECTION -> 14;
            case X_FORMATION -> 20;
            case GRAVITY_CHANGE -> 16;
            case ANIMAL_SOUL_PENGUIN -> com.arcaneguilds.magic.Casting.PENGUIN_DELAY + 2;
            case GRAND_CHARIOT -> com.arcaneguilds.magic.Casting.CHARIOT_DELAY + 2;
            case OPEN_GATE_AQUARIUS -> 10;
            default -> duration(move) - 2;
        };
    }
}
