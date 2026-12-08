package com.arcaneguilds.magic.behavior;

import com.arcaneguilds.magic.kit.Elements;

/**
 * Pure server-side math shared across data-driven spell behaviors and tested without Minecraft.
 */
public final class BehaviorMath {
    private BehaviorMath() {}

    /** Cosine threshold for 30° opposite directions (head-on SpellShot struggle). */
    public static final double HEAD_ON_COS = -Math.cos(Math.toRadians(30.0));

    /** Yaw spread angle in radians for bolt {@code index} out of {@code count}. */
    public static double spreadAngleRad(int index, int count, double spreadRad) {
        if (count <= 1 || spreadRad == 0) return 0;
        return (index - (count - 1) * 0.5) * spreadRad;
    }

    /** True when offset {@code d} from origin lies within {@code range} and {@code halfAngleDeg} of {@code look}. */
    public static boolean inCone(
            double dx, double dy, double dz,
            double lx, double ly, double lz,
            double range, double halfAngleDeg) {
        double dSq = dx * dx + dy * dy + dz * dz;
        if (dSq > range * range) return false;
        if (dSq < 1e-8) return true;
        double lSq = lx * lx + ly * ly + lz * lz;
        if (lSq < 1e-8) return false;
        double dot = (dx * lx + dy * ly + dz * lz) / Math.sqrt(dSq * lSq);
        return dot >= Math.cos(Math.toRadians(Math.clamp(halfAngleDeg, 0.1, 180.0)));
    }

    /** Distance to dash forward toward a foe at {@code targetDist}, or full {@code maxRange} if none. */
    public static double dashReach(boolean hasTarget, double targetDist, double maxRange, double stopOffset) {
        if (!hasTarget) return Math.max(0, maxRange);
        return Math.clamp(targetDist - stopOffset, 0, maxRange);
    }

    /** Equal per-wave damage for {@code rain} casts across {@code waves}. */
    public static double splitWaveDamage(double totalDamage, int waves) {
        return totalDamage / Math.max(1, waves);
    }

    /** True when two velocity directions meet within 30° of head-on opposite. */
    public static boolean isHeadOn(
            double ax, double ay, double az,
            double bx, double by, double bz) {
        double la = Math.sqrt(ax * ax + ay * ay + az * az);
        double lb = Math.sqrt(bx * bx + by * by + bz * bz);
        if (la < 1e-6 || lb < 1e-6) return false;
        double dot = (ax * bx + ay * by + az * bz) / (la * lb);
        return dot <= HEAD_ON_COS + 1e-6;
    }

    /** Element-aware clash outcome delegating to {@link Elements#resolveClash}. */
    public static Elements.ClashOutcome resolveStruggle(float powerA, String elemA, float powerB, String elemB) {
        return Elements.resolveClash(powerA, elemA, powerB, elemB);
    }

    /** Shared damage forwarded across a sensory link ({@code ratio} defaults to 0.5). */
    public static float linkedDamage(float incomingDamage, double ratio) {
        if (incomingDamage <= 0 || ratio <= 0) return 0f;
        return (float) (incomingDamage * Math.min(1.0, ratio));
    }
}
