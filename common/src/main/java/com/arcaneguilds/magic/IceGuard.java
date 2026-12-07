package com.arcaneguilds.magic;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/**
 * A floating ice wall in the caster's forward lane: an upright pane {@code 2 * radius} wide and
 * {@code 2 * HEIGHT} tall whose bottom hovers above the ground. Not blocks: a magic shape with a
 * server hitbox (magic never changes terrain). Also used by the aim preview.
 */
public record IceGuard(Vec3 center, Vec3 normal, double radius) {
    /** Half the wall's height; the centre sits LIFT above the feet, so the bottom floats at 0.25. */
    public static final double HEIGHT = 1.0, LIFT = 1.25, REACH = 1.8;
    /** Half widths: a held cast makes the wide wall, a tap the narrow one. */
    public static final double WIDE = 1.6, NARROW = 1.0;

    public static IceGuard aim(Player p, boolean wide) {
        Vec3 front = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 center = p.position().add(0, LIFT, 0).add(front.scale(REACH));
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
        for (double radius = wide ? WIDE : NARROW; radius >= NARROW - .01; radius -= WIDE - NARROW) {
            var bounds =
                    new AABB(
                                    center.add(side.scale(-radius)).add(0, -HEIGHT, 0),
                                    center.add(side.scale(radius)).add(0, HEIGHT, 0))
                            .inflate(.04);
            if (p.level().noCollision(bounds)) return new IceGuard(center, front, radius);
        }
        return null;
    }

    /** Whether a point on the wall's plane (offsets from the centre) is inside the pane. */
    public static boolean contains(double horizontal, double vertical, double radius) {
        return Math.abs(horizontal) <= radius && Math.abs(vertical) <= HEIGHT;
    }
}
