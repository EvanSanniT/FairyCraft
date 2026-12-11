package com.arcaneguilds.magic;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/**
 * A magic wall in the caster's forward lane: an upright pane {@code 2 * radius} wide and
 * {@code 2 * HEIGHT} tall. Ice-Make: Shield sets the size every defensive wall uses (Evan,
 * 2026-12-09, three sizes since 2026-12-11): a tap makes the small wall, a short hold the medium
 * one, a full hold the large one, and all are 2 blocks tall
 * and solid. Floating walls (ice, Reflection, X Formation) hover with their bottom 0.25 above the
 * feet; grounded walls (Iron Rock Wall, Solid Script: Guard) stand on the floor. Not blocks: a
 * magic shape with a server hitbox (magic never changes terrain). Also used by the aim preview.
 */
public record IceGuard(Vec3 center, Vec3 normal, double radius) {
    /** Half the wall's height; the centre sits LIFT above the feet, so the bottom floats at 0.25. */
    public static final double HEIGHT = 1.0, LIFT = 1.25, REACH = 1.8;
    /** Half widths: a tap makes the small wall, a short hold the medium one, a full hold the large one. */
    public static final double WIDE = 1.6, MEDIUM = 1.3, NARROW = 1.0;
    /** Wall sizes, smallest first. */
    public static final int SMALL = 0, MEDIUM_SIZE = 1, LARGE = 2;
    /** Hold the cast at least this many ticks for the medium wall, and CHARGE_TICKS for the large one. */
    public static final int MEDIUM_CHARGE_TICKS = 5, CHARGE_TICKS = 9;
    /**
     * How long every wall and shield stands (Evan, 2026-12-11: defensive shields last 3 s at most, by
     * size: small 1 s, medium 2 s, large 3 s). Sizeless defensives (Storm Mail, Iron Hide) last
     * {@link #SIZELESS_LIFE_TICKS}, the 3 s cap.
     */
    public static final int SMALL_LIFE_TICKS = 20, MEDIUM_LIFE_TICKS = 40, LARGE_LIFE_TICKS = 60,
            SIZELESS_LIFE_TICKS = 60;
    /** Older names: a tapped wall is the small one, a held wall the large one. */
    public static final int TAP_LIFE_TICKS = SMALL_LIFE_TICKS, HELD_LIFE_TICKS = LARGE_LIFE_TICKS;

    /** The wall size a cast held for {@code heldTicks} makes. */
    public static int size(double heldTicks) {
        return heldTicks >= CHARGE_TICKS ? LARGE : heldTicks >= MEDIUM_CHARGE_TICKS ? MEDIUM_SIZE : SMALL;
    }

    /** The life of a wall of this size. */
    public static int lifeTicks(int size) {
        return size >= LARGE ? LARGE_LIFE_TICKS : size == MEDIUM_SIZE ? MEDIUM_LIFE_TICKS : SMALL_LIFE_TICKS;
    }

    /** The half width of a wall of this size. */
    public static double halfWidth(int size) {
        return size >= LARGE ? WIDE : size == MEDIUM_SIZE ? MEDIUM : NARROW;
    }

    /** The size a wall of this half width counts as (a cramped hold falls back to a smaller wall). */
    public static int sizeOf(double halfWidth) {
        return halfWidth >= WIDE - .01 ? LARGE : halfWidth >= MEDIUM - .01 ? MEDIUM_SIZE : SMALL;
    }

    /** The life of a tapped ({@code false}, small) or fully held ({@code true}, large) wall. */
    public static int lifeTicks(boolean wide) {
        return lifeTicks(wide ? LARGE : SMALL);
    }

    /** The half width for a tapped ({@code false}) or fully held ({@code true}) wall cast. */
    public static double halfWidth(boolean wide) {
        return halfWidth(wide ? LARGE : SMALL);
    }

    /** Whether a cast held for {@code heldTicks} makes the large wall. */
    public static boolean wide(double heldTicks) {
        return size(heldTicks) == LARGE;
    }

    public static IceGuard aim(Player p, boolean wide) {
        return aim(p, wide ? LARGE : SMALL, false);
    }

    public static IceGuard aim(Player p, boolean wide, boolean grounded) {
        return aim(p, wide ? LARGE : SMALL, grounded);
    }

    public static IceGuard aim(Player p, int size) {
        return aim(p, size, false);
    }

    /**
     * Where a wall would stand, or null when there is no room even for the narrow one. A held cast
     * that has no room for its size falls back to a smaller one.
     */
    public static IceGuard aim(Player p, int size, boolean grounded) {
        Vec3 front = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 center = grounded ? groundCenter(p, front) : p.position().add(0, LIFT, 0).add(front.scale(REACH));
        Vec3 side = new Vec3(-front.z, 0, front.x);
        Vec3 eye = p.getEyePosition();
        if (p.level()
                        .clip(
                                new ClipContext(
                                        eye,
                                        center,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        p))
                        .getLocation()
                        .distanceTo(center)
                > .05) return null;
        for (int s = Math.min(size, LARGE); s >= SMALL; s--) {
            double radius = halfWidth(s);
            var bounds =
                    new AABB(
                                    center.add(side.scale(-radius)).add(0, -HEIGHT, 0),
                                    center.add(side.scale(radius)).add(0, HEIGHT, 0))
                            .inflate(.04);
            if (p.level().noCollision(bounds)) return new IceGuard(center, front, radius);
        }
        return null;
    }

    /** A grounded wall's centre: on the floor REACH ahead (searched a little up and down). */
    private static Vec3 groundCenter(Player p, Vec3 front) {
        Vec3 at = p.position().add(front.scale(REACH)).add(0, 1.2, 0);
        var hit = p.level().clip(new ClipContext(at, at.add(0, -6, 0), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, p));
        Vec3 base = hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : at;
        if (base.y < p.getY() - 2.5) base = new Vec3(base.x, p.getY(), base.z);
        // A hair above the floor, so the room check does not count the floor itself.
        return base.add(0, HEIGHT + .05, 0);
    }

    /** Whether a point on the wall's plane (offsets from the centre) is inside the pane. */
    public static boolean contains(double horizontal, double vertical, double radius) {
        return Math.abs(horizontal) <= radius && Math.abs(vertical) <= HEIGHT;
    }
}
