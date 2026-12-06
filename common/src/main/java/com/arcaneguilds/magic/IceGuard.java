package com.arcaneguilds.magic;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** An upright, twelve-petal shield in the caster's forward lane. Also used by the aim preview. */
public record IceGuard(Vec3 center, Vec3 normal, double radius) {
    public static final int PETALS = 12;
    public static final double HEIGHT = .8, VALLEY = .87;

    public static IceGuard aim(Player p, boolean wide) {
        Vec3 front = Vec3.directionFromRotation(0, p.getYRot());
        Vec3 center = p.position().add(0, 1.05, 0).add(front.scale(1.6));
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
        for (double radius = wide ? 1.3 : .8; radius >= .79; radius -= .5) {
            var bounds =
                    new AABB(
                                    center.add(side.scale(-radius)).add(0, -HEIGHT, 0),
                                    center.add(side.scale(radius)).add(0, HEIGHT, 0))
                            .inflate(.04);
            if (p.level().noCollision(bounds)) return new IceGuard(center, front, radius);
        }
        return null;
    }

    public static boolean contains(double horizontal, double vertical, double radius) {
        double x = horizontal / radius, y = vertical / HEIGHT;
        double angle = Math.atan2(y, x);
        if (angle < 0) angle += Math.PI * 2;
        double step = Math.PI / PETALS;
        int sector = (int) (angle / step);
        double a = angle - sector * step, b = step - a;
        double left = sector % 2 == 0 ? VALLEY : 1, right = sector % 2 == 0 ? 1 : VALLEY;
        double edge = Math.sin(step) / (Math.sin(b) / left + Math.sin(a) / right);
        return x * x + y * y <= edge * edge;
    }
}
