package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.kit.ArsenalEntry.Kind;
import net.minecraft.world.phys.Vec3;

/** Meshes for drawn Arsenal weapons, their trails, and their short impact effects. */
public final class Step38bShapes {
    private static final FxPose POSE = new FxPose();
    private static final FxMesh BLADE = Primitives.lance(1, .32, 5, .2);
    private static final FxMesh PLATE = Primitives.slab(1, 1, 1);
    private static final FxMesh EDGE = Primitives.crescent(.62, 1.12, .27, .12, 12);
    private static final FxMesh RUNE = Primitives.ring(1, .055, 24, 3);
    private static final double TAU = Math.PI * 2;

    private Step38bShapes() {}

    public static void weapon(FxCanvas canvas, Kind kind, Vec3 hand, Vec3 direction, int tint, double scale) {
        Vec3 dir = direction.normalize();
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        double handle = switch (kind) {
            case SWORD -> .28;
            case SPEAR -> .95;
            case AXE -> .63;
            case HAMMER -> .53;
            case PISTOL -> .24;
            case RIFLE -> .54;
        };
        int metal = Materials.lighten(tint, .48f);
        place(hand, dir, .1 * scale, .08 * scale, handle * scale);
        solid(canvas, PLATE, Materials.IRON, 0x38303D, 0x17141D, 1);
        Vec3 tip = hand.add(dir.scale(handle * .57 * scale));
        switch (kind) {
            case SWORD, SPEAR -> {
                double width = kind == Kind.SWORD ? .15 : .105;
                double length = kind == Kind.SWORD ? .94 : .53;
                place(tip, dir, width * scale, .077 * scale, length * scale);
                solid(canvas, BLADE, Materials.STEEL, metal, Materials.darken(tint, .64f), 1);
                place(tip, dir, .25 * scale, .05 * scale, .085 * scale);
                solid(canvas, PLATE, Materials.STEEL, tint, 0x3A3244, 1);
            }
            case AXE -> {
                place(tip, dir, .45 * scale, .32 * scale, .29 * scale);
                solid(canvas, EDGE, Materials.STEEL, metal, Materials.darken(tint, .6f), 1);
            }
            case HAMMER -> {
                place(tip, dir, .47 * scale, .31 * scale, .28 * scale);
                solid(canvas, PLATE, Materials.IRON, metal, Materials.darken(tint, .55f), 1);
                POSE.scale(.48 * scale, .055 * scale, .295 * scale);
                glow(canvas, PLATE, tint, .48f);
            }
            case PISTOL, RIFLE -> {
                double barrel = kind == Kind.PISTOL ? .44 : .89;
                place(tip, dir, .14 * scale, .13 * scale, barrel * scale);
                solid(canvas, PLATE, Materials.GUN, metal, 0x30263A, 1);
                POSE.scale(.146 * scale, .045 * scale, barrel * .68 * scale);
                glow(canvas, PLATE, tint, .6f);
            }
        }
    }

    public static void swing(FxCanvas canvas, Kind kind, Vec3 at, Vec3 direction, double progress, int tint) {
        double u = Math.clamp(progress, 0, 1);
        float opacity = (float) Math.sin(Math.PI * (.15 + .85 * u));
        Vec3 flat = new Vec3(direction.x, 0, direction.z).normalize();
        if (flat.lengthSqr() < .01) flat = new Vec3(0, 0, 1);
        boolean vertical = kind == Kind.HAMMER || kind == Kind.AXE;
        double angle = (u - .48) * (kind == Kind.SPEAR ? .7 : 2.6);
        Vec3 moving = vertical ? flat.scale(Math.cos(angle)).add(0, -Math.sin(angle), 0) : flat.yRot((float) angle);
        Vec3 pivot = at.add(flat.z * .29, -.29, -flat.x * .29);
        weapon(canvas, kind, pivot, moving, tint, 1);
        Vec3 arc = pivot.add(moving.scale(kind == Kind.SPEAR ? 1.02 : .71));
        place(arc, moving, kind == Kind.SPEAR ? .2 : .96, vertical ? .77 : .46, .7);
        POSE.roll(vertical ? 1.26 : .23);
        solid(canvas, EDGE, Materials.STEEL, Materials.lighten(tint, .4f), tint, opacity * .66f);
        POSE.scale(.81, .19, .66);
        glow(canvas, EDGE, tint, opacity * .67f);
    }

    public static void muzzle(FxCanvas canvas, Kind kind, Vec3 hand, Vec3 direction, double progress, int tint) {
        Vec3 aim = direction.normalize();
        Vec3 origin = hand.add(aim.z * .25, -.25, -aim.x * .25);
        weapon(canvas, kind, origin, aim.add(0, .07 * (1 - progress), 0), tint, 1);
        var point = origin.add(aim.scale(kind == Kind.RIFLE ? .95 : .58));
        place(point, aim, .28 + .27 * progress, .28 + .27 * progress, .07);
        POSE.roll(progress * 2.6);
        glow(canvas, RUNE, tint, (float) (1 - progress));
        POSE.scale(.19, .19, .23);
        glow(canvas, BLADE, 0xFFF4CB, (float) (1 - progress));
    }

    public static void trace(FxCanvas canvas, Vec3 a, Vec3 b, int tint, boolean jagged, long step) {
        Trails.layeredBeam(a.x, a.y, a.z, b.x, b.y, b.z, .037, Materials.lighten(tint, .63f),
                tint, jagged, step, 4, canvas.glow());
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

    public static void impact(FxCanvas canvas, Vec3 at, String element, int tint, double progress,
                              boolean pop, boolean low) {
        double u = Math.clamp(progress, 0, 1);
        float alpha = (float) (1 - u);
        int count = low ? 2 : pop ? 6 : 4;
        String palette = element.equals("none") ? pop ? "gold" : "iron" : element;
        for (int i = 0; i < count; i++) {
            double angle = TAU * i / count + .7, distance = (.17 + u * .62) * (pop ? 1.25 : 1);
            Step33Shapes.risingPuff(canvas, palette, tint, pop, at.x + Math.cos(angle) * distance,
                    at.y + u * .71 + i % 2 * .15, at.z + Math.sin(angle) * distance,
                    (.18 + .1 * Math.sin(Math.PI * u)) * (pop ? 1.35 : 1), angle * .19, alpha);
        }
        if (pop) {
            place(at.add(0, -.19, 0), new Vec3(0, 1, 0), .22 + u * .95, .22 + u * .95, .045);
            glow(canvas, RUNE, tint, alpha * .64f);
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
}
