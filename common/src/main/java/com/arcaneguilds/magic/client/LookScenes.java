package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.client.fx.FxCanvas;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxModels;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;

import net.minecraft.world.phys.Vec3;

/**
 * Look-update bench scenes that are not moves yet. LANCE is the L2 gate: three ice lances in flight
 * towards the 10-block dummy, as in the concept render. SHAPES shows every MeshFx primitive in a
 * material, plus the sample spell shapes, for review.
 */
final class LookScenes {
    private LookScenes() {}

    enum Scene {
        LANCE,
        SHAPES
    }

    private static final int LANCE_TICKS = 24, SHAPES_TICKS = 80;
    private static final FxPose POSE = new FxPose();

    static int duration(Scene scene) {
        return scene == Scene.LANCE ? LANCE_TICKS : SHAPES_TICKS;
    }

    /** Five evenly spaced beats across the scene. */
    static int sample(Scene scene, int beat) {
        return Math.round(beat * (duration(scene) - 1) / 4f);
    }

    /** {@code origin} is the bench caster's feet, relative to the camera. */
    static void draw(FxCanvas canvas, Scene scene, Vec3 origin, int age) {
        if (scene == Scene.LANCE) lances(canvas, origin, age);
        else shapes(canvas, origin, age);
    }

    // Hand of a caster facing +Z, and the chest of the 10-block dummy.
    private static final Vec3 HAND = new Vec3(-0.35, 1.35, 0.7), TARGET = new Vec3(0, 1.3, 10.5);
    private static final Vec3[] SPREAD = {new Vec3(0, .75, .25), new Vec3(0, .05, -.35), new Vec3(0, -.55, .5)};

    private static Vec3 lancePos(double u, int k) {
        double arc = Math.sin(Math.PI * Math.clamp(u, 0, 1));
        return HAND.lerp(TARGET, u).add(SPREAD[k].scale(arc));
    }

    private static void lances(FxCanvas canvas, Vec3 origin, int age) {
        var model = FxModels.get("ice_lance");
        for (int k = 0; k < 3; k++) {
            // Staggered launch, then flight to just short of the dummy.
            double u = Math.clamp((age - k * 1.5) / (LANCE_TICKS - 4.0), 0.05, 0.92);
            Vec3 a = lancePos(u, k), b = lancePos(u + 0.02, k), p = origin.add(a);
            POSE.origin(p.x, p.y, p.z).aim(b.x - a.x, b.y - a.y, b.z - a.z).scale(1).roll(0.4 * k);
            model.draw(POSE, canvas);
        }
    }

    private static void shapes(FxCanvas canvas, Vec3 origin, int age) {
        FxMesh[] row = {
            Primitives.lance(1.2, .16, 6, .22),
            Primitives.crystal(.9, .22, 6),
            Primitives.blade(1.1, .22, .05),
            Primitives.sphere(.3, 1),
            Primitives.ring(.4, .05, 24, 4),
            Primitives.slab(.6, .6, .2),
            Primitives.wall(1.2, .7, .5, 4, 3),
            Primitives.petal(.9, .36, .07)
        };
        double spin = age * Math.PI * 2 / SHAPES_TICKS;
        for (int i = 0; i < row.length; i++) {
            var mat = Materials.ALL[i % Materials.ALL.length];
            Vec3 p = origin.add((i - 3.5) * 0.85, 2.2, 4);
            POSE.origin(p.x, p.y, p.z).aim(Math.sin(spin + i), 0.4, -Math.cos(spin + i)).scale(1);
            MeshFx.body(row[i], POSE, mat, canvas.light(), mat.translucent() ? canvas.translucent() : canvas.solid());
            MeshFx.outline(row[i], POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, canvas.ink());
        }
        String[] models = {"ice_lance", "purple_rain_bolt", "demon_orb", "steel_blade", "iron_rock_wall"};
        for (int i = 0; i < models.length; i++) {
            Vec3 p = origin.add((i - 2) * 1.6, i == 4 ? 0 : 0.9, 4.5);
            POSE.origin(p.x, p.y, p.z).aim(i == 4 ? 0 : Math.sin(spin), 0, i == 4 ? -1 : -Math.cos(spin)).scale(i == 4 ? 0.5 : 1);
            FxModels.get(models[i]).draw(POSE, canvas);
        }
        // A six-petal shield, facing the caster.
        var petal = FxModels.get("ice_shield_petal");
        Vec3 c = origin.add(3.6, 1.4, 4.5);
        for (int k = 0; k < 6; k++) {
            POSE.origin(c.x, c.y, c.z).aim(0, 0, -1).roll(k * Math.PI / 3 + Math.PI / 6).scale(0.7);
            petal.draw(POSE, canvas);
        }
    }
}
