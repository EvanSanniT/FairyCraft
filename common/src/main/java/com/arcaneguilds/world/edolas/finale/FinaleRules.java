package com.arcaneguilds.world.edolas.finale;

import java.util.ArrayList;
import java.util.List;

/**
 * E4.4: the numbers behind the finale, Reverse Anima. Pure, so JUnit can check them.
 * <ul>
 *   <li><b>Trigger:</b> the Magic Reserves running dry (or a date staff schedule). At {@link #WARN_PERCENT} the
 *   server is told it's about a day away; at 0 (or the date) staff are told it's ready. It never runs by itself:
 *   staff run it and confirm.</li>
 *   <li><b>The world script</b> (staff-run, not magic): the Lacrima Isle and the farm isle fall and leave craters on
 *   the mainland below; Extalia is left in ruins in the sky; the Exceed move to a village in the Overworld.</li>
 *   <li><b>Drained relics:</b> every lacrima item keeps its name and becomes cosmetic.</li>
 * </ul>
 */
public final class FinaleRules {
    private FinaleRules() {}

    public static final double WARN_PERCENT = 5;
    /** Seconds staff have to confirm after {@code /edolas finale run}. */
    public static final int CONFIRM_SECONDS = 60;
    /** World columns the script works through each tick: few while the isles fall (every block goes), more for the ruin. */
    public static final int FALL_COLUMNS = 24, RUIN_COLUMNS = 64;
    /** How far above an isle's top the script clears (its buildings, trees and crystal). */
    public static final int CLEAR_ABOVE = 48;
    /** Huts in the Exceed Village, their ring radius, and the most Exceed that settle there. */
    public static final int HUTS = 6, HUT_RING = 20, MIN_SETTLERS = 8, MAX_SETTLERS = 16;

    public enum Action { NONE, WARN, READY }

    /** What the reserves call for, given what has been done already. */
    public static Action trigger(double percent, boolean warned, boolean ready) {
        if (percent <= 0 && !ready) return Action.READY;
        if (percent <= WARN_PERCENT && !warned) return Action.WARN;
        return Action.NONE;
    }

    /** What happens to a block of Extalia as it falls to ruin. */
    public enum Ruin { KEEP, REMOVE, CRACK, MOSS, SCORCH, COARSE }

    /** Kinds of block the ruin treats differently. */
    public enum Kind { BRICK, GLASS, WOOD, CLOTH, LEAVES, GRASS, OTHER }

    /** The ruin of a block of {@code kind}, for a roll in [0, 1) (seeded per position, so a rerun matches). */
    public static Ruin ruin(Kind kind, double roll) {
        return ruin(kind, roll, false);
    }

    /**
     * The same, where {@code scarred} marks a burnt patch of ground (patches are a few blocks across, so the
     * scorch reads as fire damage rather than speckle).
     */
    public static Ruin ruin(Kind kind, double roll, boolean scarred) {
        return switch (kind) {
            case BRICK -> roll < 0.45 ? Ruin.CRACK : roll < 0.65 ? Ruin.MOSS : roll < 0.75 ? Ruin.REMOVE : Ruin.KEEP;
            case GLASS -> Ruin.REMOVE;
            case WOOD -> roll < 0.3 ? Ruin.REMOVE : roll < 0.45 ? Ruin.SCORCH : Ruin.KEEP;
            case CLOTH -> roll < 0.5 ? Ruin.REMOVE : Ruin.KEEP;
            case LEAVES -> roll < 0.6 ? Ruin.REMOVE : Ruin.KEEP;
            case GRASS -> scarred ? (roll < 0.55 ? Ruin.COARSE : roll < 0.8 ? Ruin.SCORCH : Ruin.KEEP) : roll < 0.06 ? Ruin.COARSE : Ruin.KEEP;
            case OTHER -> scarred && roll < 0.15 ? Ruin.SCORCH : Ruin.KEEP;
        };
    }

    /** Share of the ground in burnt patches. */
    public static final double SCAR_SHARE = 0.22;

    /**
     * Whether a 4-block cell of building has caved in, for the cell's roll and how high it stands above the isle's
     * surface: walls near the ground mostly stand, roofs and towers mostly fall.
     */
    public static boolean collapsed(double cellRoll, int above) {
        double chance = 0.15 + 0.035 * Math.max(0, Math.min(above, 14));
        return cellRoll < chance;
    }

    /** A crater's depth at distance share {@code t} (0 centre, 1 rim) for an isle of {@code radius}; 0 outside. */
    public static int craterDepth(double t, int radius) {
        if (t >= 1) return 0;
        double deepest = Math.max(4, radius / 4.0);
        return (int) Math.round(deepest * (1 - t * t));
    }

    /** A per-position roll in [0, 1), the same every time for the same position and salt. */
    public static double roll(int x, int y, int z, long salt) {
        long h = x * 73856093L ^ y * 19349663L ^ z * 83492791L ^ salt * 0x9E3779B97F4A7C15L;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) * 0x1.0p-53;
    }

    /** Offsets (x, z) of the village's huts around its plaza. */
    public static List<int[]> huts() {
        var out = new ArrayList<int[]>();
        for (int i = 0; i < HUTS; i++) {
            double a = 2 * Math.PI * i / HUTS + Math.PI / HUTS;
            out.add(new int[]{(int) Math.round(Math.cos(a) * HUT_RING), (int) Math.round(Math.sin(a) * HUT_RING)});
        }
        return out;
    }

    /** Exceed who settle in the village for {@code moved} taken from Edolas. */
    public static int settlers(int moved) {
        return Math.clamp(moved, MIN_SETTLERS, MAX_SETTLERS);
    }
}
