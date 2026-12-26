package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.kit.ArsenalEntry.Kind;
import net.minecraft.world.phys.Vec3;

/**
 * Meshes for drawn Arsenal weapons, their trails, and their short impact effects.
 *
 * <p>Evan's look pass (Dec 14, ideas 1 to 6): light steel blades with a glowing rarity edge, wide white-hot slash
 * arcs with speed lines, the Roars' pixel sparks on every hit, a star flash at the muzzle with a straight tracer,
 * pixel flames flickering along Epic and Legendary blades, and Dash-Slash afterimages plus a Slam shockwave ring.
 */
public final class Step38bShapes {
    private static final FxPose POSE = new FxPose();
    private static final FxMesh BLADE = Primitives.lance(1, .32, 5, .2);
    private static final FxMesh PLATE = Primitives.slab(1, 1, 1);
    private static final FxMesh EDGE = Primitives.crescent(.62, 1.12, .27, .12, 12);
    private static final FxMesh RUNE = Primitives.ring(1, .055, 24, 3);
    private static final double TAU = Math.PI * 2;
    private static final int HOT = 0xFFFDF2, LEATHER = 0x5B4636, LEATHER_SHADE = 0x2B2019;
    private static final int ARC_POINTS = 12;
    private static final double[] ARC = new double[3 * (ARC_POINTS + 1)];

    private Step38bShapes() {}

    /** The Roar pixel palette that matches an Arsenal rarity colour (Legendary gold, Epic violet, Rare ice...). */
    public static String palette(int tint) {
        return switch (tint & 0xFFFFFF) {
            case 0xD49A1A -> "gold";
            case 0x8A3FC0 -> "dark";
            case 0x3A6FC4 -> "ice";
            case 0x4E9A3A -> "poison";
            default -> "iron";
        };
    }

    /** Epic and Legendary weapons flicker with pixel flames while drawn. */
    public static boolean flickers(int tint) {
        int rgb = tint & 0xFFFFFF;
        return rgb == 0xD49A1A || rgb == 0x8A3FC0;
    }

    public static void weapon(FxCanvas canvas, Kind kind, Vec3 hand, Vec3 direction, int tint, double scale) {
        weapon(canvas, kind, hand, direction, tint, scale, -1);
    }

    /** A drawn weapon. {@code age >= 0} lets Epic and Legendary blades flicker with pixel flames. */
    public static void weapon(FxCanvas canvas, Kind kind, Vec3 hand, Vec3 direction, int tint, double scale,
                              double age) {
        Vec3 dir = direction.normalize();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        if (kind == Kind.CARD) {
            card(canvas, hand.add(dir.scale(.12 * scale)), dir, tint, scale, -.25);
            return;
        }
        double handle = switch (kind) {
            case SWORD -> .28;
            case SPEAR -> .95;
            case AXE -> .63;
            case HAMMER -> .53;
            case PISTOL -> .24;
            case RIFLE -> .54;
            case CARD -> 0;
        };
        int edge = Materials.lighten(tint, .35f);
        place(hand, dir, .1 * scale, .08 * scale, handle * scale);
        solid(canvas, PLATE, Materials.IRON, kind.gun() ? 0x4A4E5C : LEATHER, kind.gun() ? 0x23252E : LEATHER_SHADE, 1);
        Vec3 tip = hand.add(dir.scale(handle * .57 * scale));
        double bladeLength = 0;
        switch (kind) {
            case SWORD, SPEAR -> {
                double width = kind == Kind.SWORD ? .15 : .105;
                bladeLength = (kind == Kind.SWORD ? .94 : .53) * scale;
                place(tip, dir, width * scale, .077 * scale, bladeLength);
                solid(canvas, BLADE, Materials.STEEL, 0xE6ECF4, 0x8794AA, 1);
                // The rarity edge: a glow shell just outside the blade.
                place(tip, dir, width * 1.35 * scale, .1 * scale, bladeLength * 1.03);
                glow(canvas, BLADE, edge, .5f);
                place(tip, dir, .27 * scale, .06 * scale, .085 * scale);
                solid(canvas, PLATE, Materials.STEEL, tint, Materials.darken(tint, .55f), 1);
            }
            case AXE -> {
                bladeLength = .3 * scale;
                place(tip, dir, .45 * scale, .32 * scale, .29 * scale);
                solid(canvas, EDGE, Materials.STEEL, 0xE6ECF4, 0x8794AA, 1);
                POSE.scale(.5 * scale, .36 * scale, .32 * scale);
                glow(canvas, EDGE, edge, .45f);
            }
            case HAMMER -> {
                bladeLength = .28 * scale;
                place(tip, dir, .47 * scale, .31 * scale, .28 * scale);
                solid(canvas, PLATE, Materials.IRON, 0xC9CED8, 0x6C7282, 1);
                POSE.scale(.51 * scale, .34 * scale, .31 * scale);
                glow(canvas, PLATE, edge, .4f);
            }
            case PISTOL, RIFLE -> {
                double barrel = kind == Kind.PISTOL ? .44 : .89;
                bladeLength = barrel * .5 * scale;
                place(tip, dir, .14 * scale, .13 * scale, barrel * scale);
                solid(canvas, PLATE, Materials.GUN, 0x6E7484, 0x30333D, 1);
                POSE.scale(.146 * scale, .045 * scale, barrel * .68 * scale);
                glow(canvas, PLATE, edge, .7f);
            }
        }
        if (age >= 0 && flickers(tint) && bladeLength > 0) {
            String fire = palette(tint);
            for (int i = 0; i < 4; i++) {
                double t = frac(age / 14 + i * .25);
                Vec3 at = tip.add(dir.scale(bladeLength * (.15 + .8 * ((i * .37) % 1))));
                Step33Shapes.risingPuff(canvas, fire, tint, i % 2 == 0, at.x, at.y + .06 + t * .32, at.z,
                        (.11 + .05 * Math.sin(Math.PI * t)) * scale, Math.PI, (float) (Math.sin(Math.PI * t) * .85));
            }
        }
    }

    public static void swing(FxCanvas canvas, Kind kind, Vec3 at, Vec3 direction, double progress, int tint) {
        swing(canvas, kind, at, direction, progress, tint, 1);
    }

    /** One swing: the weapon sweeping, a wide white-hot slash arc behind it and speed lines; arts pass size > 1. */
    public static void swing(FxCanvas canvas, Kind kind, Vec3 at, Vec3 direction, double progress, int tint,
                             double size) {
        double u = Math.clamp(progress, 0, 1);
        float opacity = (float) Math.sin(Math.PI * (.15 + .85 * u));
        Vec3 flat = new Vec3(direction.x, 0, direction.z).normalize();
        if (flat.lengthSqr() < .01) flat = new Vec3(0, 0, 1);
        boolean vertical = kind == Kind.HAMMER || kind == Kind.AXE;
        double sweep = kind == Kind.SPEAR ? .7 : 2.6;
        double angle = (u - .48) * sweep;
        Vec3 side = new Vec3(flat.z, 0, -flat.x);
        Vec3 pivot = at.add(side.scale(.29)).add(0, -.29, 0);
        Vec3 moving = sweepDir(flat, vertical, angle);
        weapon(canvas, kind, pivot, moving, tint, 1);
        int core = HOT, rim = Materials.lighten(tint, .25f);
        if (kind == Kind.SPEAR) {
            // A thrust: a straight streak out to the point with lines running beside it.
            double reach = (1.4 + 1.6 * Math.min(1, u * 1.6)) * size;
            Vec3 from = pivot.add(flat.scale(.4)), to = pivot.add(flat.scale(reach));
            Trails.layeredBeam(from.x, from.y, from.z, to.x, to.y, to.z, .07 * size, Materials.argb(opacity, core),
                    rim, false, 0, 4, canvas.glow());
            speedLines(canvas, from, to, side, opacity, rim, size);
            return;
        }
        double radius = (vertical ? 1.3 : 1.5) * size;
        double start = -.48 * sweep, span = Math.min(angle - start, 1.9);
        if (span <= .02) return;
        for (int k = 0; k <= ARC_POINTS; k++) {
            Vec3 p = pivot.add(sweepDir(flat, vertical, angle - span * k / ARC_POINTS).scale(radius));
            ARC[k * 3] = p.x;
            ARC[k * 3 + 1] = p.y;
            ARC[k * 3 + 2] = p.z;
        }
        Trails.ribbon(ARC, ARC_POINTS + 1, .62 * size, rim, opacity * .7f, canvas.glow());
        Trails.ribbon(ARC, ARC_POINTS + 1, .26 * size, core, opacity * .95f, canvas.glow());
        // Speed lines: short streaks just outside the arc, along the way the blade travels.
        Vec3 head = pivot.add(moving.scale(radius));
        Vec3 behind = pivot.add(sweepDir(flat, vertical, angle - Math.min(span, .6)).scale(radius));
        speedLines(canvas, behind, head, head.subtract(pivot).normalize(), opacity, rim, size);
    }

    private static Vec3 sweepDir(Vec3 flat, boolean vertical, double angle) {
        return vertical ? flat.scale(Math.cos(angle)).add(0, -Math.sin(angle), 0) : flat.yRot((float) angle);
    }

    private static void speedLines(FxCanvas canvas, Vec3 from, Vec3 to, Vec3 out, float opacity, int rim, double size) {
        for (int i = 0; i < 3; i++) {
            double off = (.22 + .16 * i) * size, trim = .12 * i;
            Vec3 a = from.add(out.scale(off)), b = to.add(out.scale(off));
            Vec3 d = b.subtract(a);
            a = a.add(d.scale(trim));
            Trails.beam(a.x, a.y, a.z, b.x, b.y, b.z, .035 * size, Materials.argb(opacity * (.75f - .2f * i), rim),
                    canvas.glow());
        }
    }

    /** A gun shot: the weapon kicks, a white star flashes at the muzzle with a small seal and one pixel puff. */
    public static void muzzle(FxCanvas canvas, Kind kind, Vec3 hand, Vec3 direction, double progress, int tint) {
        muzzle(canvas, kind, hand, direction, progress, tint, true);
    }

    /** {@code gun} false draws only the flash, for a gun that is already in the hand. */
    public static void muzzle(FxCanvas canvas, Kind kind, Vec3 hand, Vec3 direction, double progress, int tint, boolean gun) {
        Vec3 aim = direction.normalize();
        Vec3 origin = hand.add(aim.z * .25, -.25, -aim.x * .25);
        if (gun) weapon(canvas, kind, origin, aim.add(0, .07 * (1 - progress), 0), tint, 1);
        Vec3 point = origin.add(aim.scale(kind == Kind.RIFLE ? 1.0 : .62));
        float fade = (float) Math.clamp(1 - progress * 1.6, 0, 1);
        if (fade > 0) star(canvas, point, aim, (.28 + .12 * (kind == Kind.RIFLE ? 1 : 0)) * (1 + progress), fade,
                Materials.lighten(tint, .3f));
        place(point, aim, .13 + .1 * progress, .13 + .1 * progress, .05);
        POSE.roll(progress * 2.6);
        glow(canvas, RUNE, tint, (float) (1 - progress) * .7f);
        if (progress < .7) Step33Shapes.risingPuff(canvas, palette(tint), tint, true, point.x, point.y + progress * .3,
                point.z, .2 + .1 * progress, Math.PI, (float) (1 - progress));
    }

    private static void card(FxCanvas canvas, Vec3 point, Vec3 aim, int tint, double scale, double spin) {
        place(point, aim, .16 * scale, .035 * scale, .24 * scale);
        POSE.roll(spin);
        solid(canvas, PLATE, Materials.RUNE, Materials.lighten(tint, .62f), Materials.darken(tint, .5f), 1);
        POSE.scale(1.05, 1.1, 1.05);
        glow(canvas, PLATE, tint, .36f);
    }

    public static void cardRelease(FxCanvas canvas, Vec3 from, Vec3 direction, double progress, int tint) {
        var point = from.add(direction.scale(.35)).add(direction.z * .23, -.25, -direction.x * .23);
        place(point, direction, .22 + .1 * progress, .22 + .1 * progress, .04);
        POSE.roll(progress * 2);
        glow(canvas, RUNE, tint, (float) (1 - progress) * .8f);
    }

    public static void cardTrace(FxCanvas canvas, Vec3 from, Vec3 to, double progress, int tint, long tick) {
        var aim = to.subtract(from).normalize();
        if (aim.lengthSqr() < .01) return;
        card(canvas, from.lerp(to, progress), aim, tint, 1, (tick % 20 + progress) * 1.1);
        Trails.layeredBeam(from.x, from.y, from.z, to.x, to.y, to.z, .028, HOT,
                Materials.lighten(tint, .2f), false, 0, 2, canvas.glow());
    }

    /** A four-point flash facing along {@code aim}: a white core with a rarity-coloured halo. */
    private static void star(FxCanvas canvas, Vec3 at, Vec3 aim, double length, float alpha, int halo) {
        Vec3 up = Math.abs(aim.y) > .9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 r = aim.cross(up).normalize(), u = r.cross(aim).normalize();
        for (int i = 0; i < 4; i++) {
            double ang = i * Math.PI / 2 + .4;
            Vec3 spoke = r.scale(Math.cos(ang)).add(u.scale(Math.sin(ang)));
            Vec3 end = at.add(spoke.scale(length));
            Trails.beam(at.x, at.y, at.z, end.x, end.y, end.z, .12, Materials.argb(alpha * .6f, halo), canvas.glow());
            Trails.beam(at.x, at.y, at.z, end.x, end.y, end.z, .05, Materials.argb(alpha, HOT), canvas.glow());
        }
    }

    /** One tick of a travelling round: a straight bright tracer. */
    public static void trace(FxCanvas canvas, Vec3 a, Vec3 b, int tint, boolean jagged, long step) {
        Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, .055, HOT, Materials.lighten(tint, .2f), jagged, step, 4,
                canvas.glow());
    }

    public static void mark(FxCanvas canvas, Kind kind, Vec3 point, Vec3 facing, double progress, int tint) {
        if (facing.lengthSqr() < .001) facing = new Vec3(0, 0, 1);
        double pulse = .82 + .12 * Math.sin(progress * TAU * 2);
        place(point, facing, .31 * pulse, .29 * pulse, .065);
        POSE.roll(.8 + progress * .24);
        var mesh = kind.gun() ? BLADE : EDGE;
        solid(canvas, mesh, Materials.RUNE, tint, Materials.darken(tint, .45f), .69f);
        glow(canvas, mesh, Materials.lighten(tint, .54f), .62f);
    }

    /** A hit: the Roars' pixel sparks burst from the point, with a star flash; marks popping burst bigger. */
    public static void impact(FxCanvas canvas, Vec3 at, String element, int tint, double progress,
                              boolean pop, boolean low) {
        double u = Math.clamp(progress, 0, 1);
        float alpha = (float) (1 - u);
        int count = low ? 3 : pop ? 9 : 7;
        String palette = element.equals("none") || element.isEmpty() ? palette(tint) : element;
        for (int i = 0; i < count; i++) {
            double angle = TAU * i / count + .7, distance = (.15 + u * .75) * (pop ? 1.3 : 1);
            Step33Shapes.risingPuff(canvas, palette, tint, i % 3 == 0, at.x + Math.cos(angle) * distance,
                    at.y + u * .6 + (i % 2) * .18 - .1, at.z + Math.sin(angle) * distance,
                    (.26 + .14 * Math.sin(Math.PI * u)) * (pop ? 1.35 : 1), Math.PI + (angle - Math.PI) * .25, alpha);
        }
        if (u < .5) {
            Vec3 toCamera = at.scale(-1).normalize();
            star(canvas, at, toCamera, (pop ? .7 : .5) * (.6 + u), (float) (1 - u * 2), Materials.lighten(tint, .3f));
        }
        if (pop) {
            place(at.add(0, -.19, 0), new Vec3(0, 1, 0), .22 + u * .95, .22 + u * .95, .045);
            glow(canvas, RUNE, tint, alpha * .64f);
        }
    }

    /**
     * Dash-Slash and Lunge: a streak and fading afterimages of the mage from where the dash began ({@code from},
     * eye height) to where they are now ({@code to}, eye height).
     */
    public static void afterimages(FxCanvas canvas, Vec3 from, Vec3 to, int tint, double progress) {
        float fade = (float) Math.clamp(1 - progress, 0, 1);
        Vec3 d = to.subtract(from);
        if (d.lengthSqr() < .04 || fade <= 0) return;
        Vec3 dir = d.normalize();
        int rim = Materials.lighten(tint, .25f);
        Vec3 a = from.add(0, -.6, 0), b = to.add(0, -.6, 0);
        Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, .09, Materials.argb(fade, HOT), rim, false, 0, 6,
                canvas.glow());
        speedLines(canvas, a, b, new Vec3(0, 1, 0), fade * .8f, rim, 1.2);
        speedLines(canvas, a, b, new Vec3(0, -1, 0), fade * .6f, rim, 1);
        for (int i = 0; i < 4; i++) {
            double t = .15 + .2 * i;
            Vec3 ghost = from.add(d.scale(t));
            float alpha = fade * (.12f + .07f * i);
            // A body-sized glow silhouette: torso, head and legs as three slabs.
            POSE.origin(ghost.x, ghost.y - .85, ghost.z).aim(dir.x, 0, dir.z).scale(.5, .75, .25);
            glow(canvas, PLATE, rim, alpha);
            POSE.origin(ghost.x, ghost.y - .1, ghost.z).aim(dir.x, 0, dir.z).scale(.42, .42, .42);
            glow(canvas, PLATE, rim, alpha);
            POSE.origin(ghost.x, ghost.y - 1.45, ghost.z).aim(dir.x, 0, dir.z).scale(.45, .62, .22);
            glow(canvas, PLATE, rim, alpha * .8f);
        }
    }

    /** Slam: a shockwave ring racing out over the ground with pixel dust riding it. Visual only, no terrain. */
    public static void shockwave(FxCanvas canvas, Vec3 feet, int tint, double progress, boolean low) {
        double u = Math.clamp(progress, 0, 1);
        float fade = (float) (1 - u);
        double r = .6 + 2.8 * Math.sqrt(u);
        place(feet.add(0, .06, 0), new Vec3(0, 1, 0), r, r, .08);
        glow(canvas, RUNE, Materials.lighten(tint, .25f), fade * .85f);
        place(feet.add(0, .07, 0), new Vec3(0, 1, 0), r * .82, r * .82, .06);
        glow(canvas, RUNE, HOT, fade * .7f);
        int dust = low ? 6 : 12;
        for (int i = 0; i < dust; i++) {
            double ang = TAU * i / dust + .3;
            Step33Shapes.risingPuff(canvas, "iron", tint, i % 2 == 0, feet.x + Math.cos(ang) * r,
                    feet.y + .1 + u * .4, feet.z + Math.sin(ang) * r, .3 + .1 * Math.sin(Math.PI * u), Math.PI, fade);
        }
    }

    private static void place(Vec3 point, Vec3 direction, double x, double y, double z) {
        POSE.origin(point.x, point.y, point.z).aim(direction.x, direction.y, direction.z).scale(x, y, z);
    }

    private static void solid(FxCanvas canvas, FxMesh mesh, Materials.Material material, int rgb, int shade,
                              float alpha) {
        MeshFx.body(mesh, POSE, material.tile(), Materials.argb(alpha, rgb), Materials.argb(alpha, shade),
                canvas.light(), alpha > .97f ? canvas.solid() : canvas.translucent());
        MeshFx.outline(mesh, POSE, MeshFx.outlineWidth(.018f, POSE), Materials.argb(alpha, Materials.INK), canvas.ink());
    }

    private static void glow(FxCanvas canvas, FxMesh mesh, int color, float alpha) {
        MeshFx.glow(mesh, POSE, Materials.argb(alpha, color), canvas.glow());
    }

    private static double frac(double n) { return n - Math.floor(n); }
}
