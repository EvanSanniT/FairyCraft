package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.LostTeacher;
import com.arcaneguilds.magic.client.fx.FxBudget;
import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Impacts;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.MoveShapes;
import com.arcaneguilds.magic.client.fx.Primitives;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Step 3.2: the Lost Magic teachers' bodies (cel-shaded low-poly, ink outline, element tint), the scorch marks
 * around a dragon's lair (rumour, visual only: no blocks), the duel ring, and the take-off streak everyone
 * within 256 blocks sees when a teacher leaves. Drawn in the world fx pass; the entities use a no-op renderer.
 */
public final class TeacherFx {
    private TeacherFx() {}

    private record Leave(Vec3 from, int colour, String kind, long start) {}

    private static final List<Leave> leaves = new ArrayList<>();
    private static final Map<String, Material> materials = new HashMap<>();
    private static final int LEAVE_TICKS = 80;

    private static final FxPose POSE = new FxPose();
    private static final MoveShapes.Frame FR = new MoveShapes.Frame();
    private static final double[] R = new double[3], U = {0, 1, 0}, F = new double[3], A = new double[3], D = new double[3];
    private static final FxMesh BALL = Primitives.sphere(1, 1), SLAB = Primitives.slab(1, 1, 1),
            HORN = Primitives.crystal(1, .3, 5), WING = Primitives.petal(1, .55, .06), RING = Primitives.ring(1, .05, 28, 4),
            ROBE = Primitives.prism(6, .45);

    static int colour(String element) {
        return PlayerMenuScreen.elementColour(element);
    }

    private static Material material(String element, String kind) {
        return materials.computeIfAbsent(kind + element, k -> {
            int c = kind.equals("mirror") ? 0x2A2233 : colour(element);
            var tile = switch (element) {
                case "iron" -> Materials.Tile.IRON;
                case "fire" -> Materials.Tile.FLAME;
                case "shadow" -> Materials.Tile.DEMON;
                case "lightning" -> Materials.Tile.LIGHTNING;
                case "sky" -> Materials.Tile.WIND;
                default -> kind.equals("mirror") ? Materials.Tile.DEMON : Materials.Tile.EARTH;
            };
            return new Material("teacher_" + k, tile, c, Materials.darken(c, 0.55f), 0xFFF4D0, 1f, .03f);
        });
    }

    public static void leave(double x, double y, double z, String element, String kind) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        leaves.add(new Leave(new Vec3(x, y, z), colour(element), kind, mc.level.getGameTime()));
    }

    static void render(FxCanvas canvas, Vec3 camera, float partial) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        double now = level.getGameTime() + partial;
        for (var e : level.entitiesForRendering()) {
            if (!(e instanceof LostTeacher t) || t.isInvisible()) continue;
            Vec3 feet = t.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                    net.minecraft.core.BlockPos.containing(feet.add(0, 1, 0)))));
            frame(feet.subtract(camera), Mth.lerp(partial, t.yBodyRotO, t.yBodyRot), 1);
            Material m = material(t.element(), t.kind());
            double age = now + t.getId() * 17;
            switch (t.kind()) {
                case "shrine" -> keeper(canvas, m, age, t);
                case "mirror" -> mirror(canvas, m, age, t);
                default -> dragon(canvas, m, age, t);
            }
            if (t.duelling()) {
                FR.at(0, .05, 0, A);
                Impacts.ring(A[0], A[1], A[2], 3.2 + .2 * Math.sin(age * .2), .2, m.lit(), .6f, canvas.glow());
            }
        }
        leaves.removeIf(l -> now - l.start > LEAVE_TICKS);
        for (Leave l : leaves) streak(canvas, l, camera, now - l.start);
    }

    private static void dragon(FxCanvas c, Material m, double age, LostTeacher t) {
        boolean sleep = t.asleep();
        double low = sleep ? -.35 : 0, breathe = .04 * Math.sin(age * .08);
        part(c, m, BALL, 0, 1.3 + low + breathe, 0, 0, 0, 1, .95, .8, 1.45);
        // Neck and head: head rests on the floor while asleep.
        double hy = sleep ? .55 : 2.35 + breathe, hz = sleep ? 1.9 : 1.75;
        part(c, m, BALL, 0, (1.5 + low + hy) / 2 + .1, 1.25, 0, hy - 1.4, .9, .38, .38, .75);
        part(c, m, BALL, 0, hy, hz, 0, 0, 1, .42, .36, .62);
        for (int side = -1; side <= 1; side += 2) {
            part(c, m, HORN, side * .22, hy + .25, hz - .3, side * .3, 1, -.8, .5, .5, .5);
            // Legs.
            part(c, m, SLAB, side * .6, .45 + low / 2, .75, 0, 1, 0, .32, .9 + low, .32);
            part(c, m, SLAB, side * .6, .45 + low / 2, -.75, 0, 1, 0, .32, .9 + low, .32);
            // Wings: folded while asleep, slow beats when awake, fast in a duel.
            double beat = sleep ? -.6 : Math.sin(age * (t.duelling() ? .45 : .1)) * .6;
            double span = sleep ? 1.3 : 2.4;
            part(c, m, WING, side * .7, 1.9 + low, 0, side * 1, .5 + beat, -.35, span, span, 1);
            if (!sleep) {
                FR.at(side * .17, hy + .08, hz + .5, A);
                POSE.origin(A[0], A[1], A[2]).scale(.06);
                MeshFx.glow(BALL, POSE, Materials.argb(1f, 0xFFF4B0), c.glow());
            }
        }
        // Tail, swaying.
        double sway = Math.sin(age * .07) * .35;
        part(c, m, BALL, sway * .3, 1.1 + low, -1.45, 0, 0, 1, .45, .42, .7);
        part(c, m, BALL, sway * .7, .85 + low, -2.15, 0, 0, 1, .32, .3, .6);
        part(c, m, HORN, sway, .65 + low, -2.7, sway, 0, -1, .6, .6, .6);
        // Rumour (b): scorch / frost / static marks around the lair, visual only.
        for (int k = 0; k < 4; k++) {
            double a = k * 1.7 + t.getId(), r = 3.5 + (k % 2) * 2.5;
            FR.at(Math.cos(a) * r, .03, Math.sin(a) * r, A);
            Impacts.ring(A[0], A[1], A[2], .7 + .2 * k, .5, Materials.darken(m.lit(), .45f), .55f, c.glow());
        }
    }

    private static void keeper(FxCanvas c, Material m, double age, LostTeacher t) {
        double hover = .25 + .08 * Math.sin(age * .06);
        part(c, m, ROBE, 0, .9 + hover, 0, 0, 1, 0, .45, 1.5, .45);
        part(c, m, BALL, 0, 1.95 + hover, 0, 0, 0, 1, .24, .26, .24);
        FR.at(0, 2.45 + hover, 0, A);
        FR.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.38);
        MeshFx.glow(RING, POSE, Materials.argb(.9f, m.lit()), c.glow());
        for (int k = 0; k < 3; k++) {
            double a = age * .04 + k * Math.PI * 2 / 3;
            FR.at(Math.cos(a) * .9, 1.3 + hover + .2 * Math.sin(age * .1 + k), Math.sin(a) * .9, A);
            POSE.origin(A[0], A[1], A[2]).scale(.1);
            MeshFx.glow(BALL, POSE, Materials.argb(.8f, m.glow()), c.glow());
        }
    }

    private static void mirror(FxCanvas c, Material m, double age, LostTeacher t) {
        part(c, m, SLAB, 0, 1.05, 0, 0, 1, 0, .55, .75, .3);
        part(c, m, BALL, 0, 1.62, 0, 0, 0, 1, .26, .27, .26);
        for (int side = -1; side <= 1; side += 2) {
            part(c, m, SLAB, side * .15, .35, 0, 0, 1, 0, .2, .7, .22);
            part(c, m, SLAB, side * .38, 1.05, 0, 0, 1, 0, .17, .7, .17);
            part(c, m, HORN, side * .14, 1.85, -.02, side * .4, 1, -.2, .35, .35, .35);
            FR.at(side * .09, 1.65, .24, A);
            POSE.origin(A[0], A[1], A[2]).scale(.04);
            MeshFx.glow(BALL, POSE, Materials.argb(1f, 0xFF3344), c.glow());
        }
        // A cold mist ring: the Ice Devil's demon.
        FR.at(0, .05, 0, A);
        Impacts.ring(A[0], A[1], A[2], 1.1 + .1 * Math.sin(age * .1), .4, colour("ice"), .35f, c.glow());
    }

    /** Take-off: a bright head climbing away with a fading trail. */
    private static void streak(FxCanvas c, Leave l, Vec3 camera, double age) {
        double u = Math.clamp(age / LEAVE_TICKS, 0, 1);
        Vec3 dir = new Vec3(.35, 1, .2).normalize();
        double dist = 90 * u * u + 4 * u;
        Vec3 head = l.from.add(dir.scale(dist)).subtract(camera);
        Vec3 tail = l.from.add(dir.scale(Math.max(0, dist - 18))).subtract(camera);
        float fade = (float) (1 - u * .7);
        Vec3 mid = head.add(tail).scale(.5), d = head.subtract(tail);
        if (d.length() > 1e-3) {
            POSE.origin(mid.x, mid.y, mid.z).aim(d.x, d.y, d.z).scale(.45, .45, d.length());
            MeshFx.glow(SLAB, POSE, Materials.argb(.55f * fade, l.colour), c.glow());
        }
        POSE.origin(head.x, head.y, head.z).scale(l.kind.equals("dragon") ? 1.4 : .8);
        MeshFx.glow(BALL, POSE, Materials.argb(fade, l.colour), c.glow());
        if (age < Impacts.RING_TICKS) {
            Vec3 at = l.from.subtract(camera);
            Impacts.ring(at.x, at.y - 1, at.z, Impacts.ringRadius(age, 6), .5, l.colour, Impacts.ringAlpha(age), c.glow());
        }
    }

    /** A body part at local (x, y, z), pointing along local (dx, dy, dz), scaled (sx, sy, sz), inked. */
    private static void part(FxCanvas c, Material m, FxMesh mesh, double x, double y, double z,
                             double dx, double dy, double dz, double sx, double sy, double sz) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(sx, sy, sz);
        MeshFx.body(mesh, POSE, m, c.light(), c.solid());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static void frame(Vec3 at, double yawDeg, double s) {
        double yaw = Math.toRadians(yawDeg);
        F[0] = -Math.sin(yaw) * s;
        F[1] = 0;
        F[2] = Math.cos(yaw) * s;
        R[0] = -Math.cos(yaw) * s;
        R[1] = 0;
        R[2] = -Math.sin(yaw) * s;
        U[1] = s;
        FR.set(at.x, at.y, at.z, R, U, F);
    }
}
