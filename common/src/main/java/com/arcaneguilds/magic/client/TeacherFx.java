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
            ROBE = Primitives.prism(8, .35), TRI = triangle(), HEAD = skull(), FEATHER = feather();

    /** Unit membrane: a thin triangle prism on (0,0), (1,0), (0,1), thickness along z. */
    private static FxMesh triangle() {
        var b = new FxMesh.Builder();
        int a0 = b.vertex(0, 0, .5), a1 = b.vertex(1, 0, .5), a2 = b.vertex(0, 1, .5);
        int b0 = b.vertex(0, 0, -.5), b1 = b.vertex(1, 0, -.5), b2 = b.vertex(0, 1, -.5);
        b.face(a0, a1, a2).face(b0, b2, b1).face(a0, b0, b1).face(a0, b1, a1).face(a1, b1, b2).face(a1, b2, a2)
                .face(a2, b2, b0).face(a2, b0, a0);
        return b.build();
    }

    /** Dragon skull pointing along +z: wide brow and cheeks at the back, a long tapering snout to the nose. */
    private static FxMesh skull() {
        var b = new FxMesh.Builder();
        double[][] v = {{-.44, .36, -.45}, {.44, .36, -.45}, {-.4, -.24, -.45}, {.4, -.24, -.45},
                {-.42, .42, .15}, {.42, .42, .15}, {-.38, -.2, .2}, {.38, -.2, .2},
                {-.2, .16, 1.15}, {.2, .16, 1.15}, {-.2, -.12, 1.1}, {.2, -.12, 1.1}, {0, .02, 1.32}, {0, .1, -.6}};
        int[] id = new int[v.length];
        for (int i = 0; i < v.length; i++) id[i] = b.vertex(v[i][0], v[i][1], v[i][2]);
        int[][] f = {{13, 1, 0}, {13, 0, 2}, {13, 2, 3}, {13, 3, 1}, {0, 1, 5}, {0, 5, 4}, {2, 6, 7}, {2, 7, 3},
                {0, 4, 6}, {0, 6, 2}, {1, 3, 7}, {1, 7, 5}, {4, 5, 9}, {4, 9, 8}, {6, 10, 11}, {6, 11, 7},
                {4, 8, 10}, {4, 10, 6}, {5, 7, 11}, {5, 11, 9}, {8, 9, 12}, {10, 12, 11}, {8, 12, 10}, {9, 11, 12}};
        for (int[] t : f) b.face(id[t[0]], id[t[1]], id[t[2]]);
        return b.build();
    }

    /** A flat feather along +z with a rounded tip. */
    private static FxMesh feather() {
        var b = new FxMesh.Builder();
        double[][] v = {{0, 0, 0}, {-.5, 0, .35}, {-.45, 0, .8}, {0, 0, 1}, {.45, 0, .8}, {.5, 0, .35}};
        int[] top = new int[6], bot = new int[6];
        for (int i = 0; i < 6; i++) {
            top[i] = b.vertex(v[i][0], .5, v[i][2]);
            bot[i] = b.vertex(v[i][0], -.5, v[i][2]);
        }
        for (int i = 1; i < 5; i++) b.face(top[0], top[i], top[i + 1]).face(bot[0], bot[i + 1], bot[i]);
        for (int i = 0; i < 6; i++) {
            int j = (i + 1) % 6;
            b.face(top[i], bot[i], bot[j]).face(top[i], bot[j], top[j]);
        }
        return b.build();
    }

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
            if (e instanceof com.arcaneguilds.world.spirit.ZodiacHost h && !h.isInvisible()) {
                Vec3 at = h.getPosition(partial);
                if (!FxBudget.inRange(at.distanceTo(camera))) continue;
                canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                        net.minecraft.core.BlockPos.containing(at.add(0, 1, 0)))));
                FEET = at.subtract(camera);
                YAW = Mth.rotLerp(partial, h.yHeadRotO, h.yHeadRot);      // it turns to face whoever it watches
                host(canvas, now + h.getId() * 13, h.sign());
                continue;
            }
            if (e instanceof com.arcaneguilds.world.tartaros.GateDemon d && !d.isInvisible() && d.isAlive()) {
                Vec3 at = d.getPosition(partial);
                if (!FxBudget.inRange(at.distanceTo(camera))) continue;
                canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                        net.minecraft.core.BlockPos.containing(at.add(0, 1, 0)))));
                FEET = at.subtract(camera);
                YAW = Mth.rotLerp(partial, d.yBodyRotO, d.yBodyRot);
                demon(canvas, now + d.getId() * 11, d.kind(), d.marking(), d.enragedPose(), d.hurtTime > 0);
                continue;
            }
            if (!(e instanceof LostTeacher t) || t.isInvisible()) continue;
            Vec3 feet = t.getPosition(partial);
            if (!FxBudget.inRange(feet.distanceTo(camera))) continue;
            canvas.light(FxCanvas.magicLight(net.minecraft.client.renderer.LevelRenderer.getLightColor(level,
                    net.minecraft.core.BlockPos.containing(feet.add(0, 1, 0)))));
            FEET = feet.subtract(camera);
            YAW = Mth.lerp(partial, t.yBodyRotO, t.yBodyRot);
            Material m = material(t.element(), t.kind());
            double age = now + t.getId() * 17;
            switch (t.kind()) {
                case "shrine" -> keeper(canvas, m, age, t);
                case "mirror" -> mirror(canvas, m, age, t);
                default -> dragon(canvas, m, age, t);
            }
            if (t.duelling()) {
                FR.at(0, .05, 0, A);
                Impacts.ring(A[0], A[1], A[2], (t.kind().equals("dragon") ? 6 : 3.2) + .2 * Math.sin(age * .2), .25, m.lit(), .6f, canvas.glow());
            }
        }
        leaves.removeIf(l -> now - l.start > LEAVE_TICKS);
        for (Leave l : leaves) streak(canvas, l, camera, now - l.start);
    }

    // ---- Dragons (step 3.2 look pass 2: after the show's dragons, our own low-poly models) ----

    /** Per-dragon look: body, its shade, belly, wing membrane, horns/claws, eyes; style 0 bat wings, 1 iron plates, 2 feathers. */
    private record Look(int body, int shade, int belly, int membrane, int horn, int eye, Materials.Tile tile, int style,
                        double scale) {}

    private static final Map<String, Look> LOOKS = Map.of(
            // Igneel: red scales, cream belly and jaw, big orange-red bat wings, ivory horns swept back.
            "fire", new Look(0xC8321E, 0x7A1A10, 0xF2D7A6, 0xE8743A, 0xEDE3C8, 0xFFD25A, Materials.Tile.EARTH, 0, 1.55),
            // Metalicana: steel plates everywhere, wings of overlapping iron, blade horns.
            "iron", new Look(0x8E949C, 0x4B5058, 0x6E737B, 0x767C86, 0xC9CED6, 0xE8452C, Materials.Tile.IRON, 1, 1.55),
            // Grandeeney: white and feathered, soft face, sky-blue and pink feather tips.
            "sky", new Look(0xF4F4F0, 0xB9C9D6, 0xF4D9E4, 0xEAF6FB, 0x9FD8EE, 0x6EC6E8, Materials.Tile.FUR, 2, 1.45),
            // Weisslogia: ivory, slim, pale gold membranes and gold horns.
            "white", new Look(0xEEE9D8, 0xA9A08A, 0xFFF8E6, 0xF7E7A6, 0xE2B84A, 0xFFF4B0, Materials.Tile.EARTH, 0, 1.5),
            // Skiadrum: near-black with violet membranes and glowing violet eyes.
            "shadow", new Look(0x2B2238, 0x120D18, 0x4B3A6B, 0x4B3A6B, 0x8E7AB8, 0xC77BFF, Materials.Tile.DEMON, 0, 1.55),
            // Original: storm-yellow with navy membranes.
            "lightning", new Look(0xF2C833, 0x9C7A12, 0xFFF1B0, 0x2F3556, 0x2F3556, 0x9FE8FF, Materials.Tile.LIGHTNING, 0, 1.5),
            // Original: toxic green with purple membranes.
            "poison", new Look(0x6FA83A, 0x3A5A1E, 0xC9E3A0, 0x7B3FA0, 0x4B2366, 0xD6FF5A, Materials.Tile.EARTH, 0, 1.5));

    private static final Map<String, Material[]> PALETTES = new HashMap<>();
    private static double S = 1, YAW;
    private static Vec3 FEET = Vec3.ZERO;

    private static Material[] palette(String element, Look l) {
        return PALETTES.computeIfAbsent(element, k -> new Material[] {
                new Material("dragon_body_" + k, l.style() == 1 ? Materials.Tile.PLATES : l.style() == 2 ? Materials.Tile.FEATHERS
                        : Materials.Tile.SCALES, l.body(), l.shade(), 0xFFF4D0, 1f, .03f),
                new Material("dragon_belly_" + k, Materials.Tile.BELLY, l.belly(), Materials.darken(l.belly(), .7f), 0xFFF4D0, 1f, .03f),
                new Material("dragon_wing_" + k, l.style() == 2 ? Materials.Tile.FEATHERS : l.style() == 1 ? Materials.Tile.PLATES : Materials.Tile.MEMBRANE,
                        l.membrane(), Materials.darken(l.membrane(), .62f), 0xFFF4D0, 1f, .02f),
                new Material("dragon_horn_" + k, l.style() == 1 ? Materials.Tile.STEEL : Materials.Tile.WHITE, l.horn(),
                        Materials.darken(l.horn(), .6f), 0xFFFFFF, 1f, .025f)});
    }

    private static final double[] P = new double[3], Q = new double[3], W = new double[3];

    private static void dragon(FxCanvas c, Material unused, double age, LostTeacher t) {
        Look l = LOOKS.getOrDefault(t.element(), LOOKS.get("fire"));
        Material[] pal = palette(t.element(), l);
        Material body = pal[0], belly = pal[1], wing = pal[2], horn = pal[3];
        boolean sleep = t.asleep(), duel = t.duelling();
        S = l.scale();
        frame(FEET, YAW, S);
        double breathe = .05 * Math.sin(age * .07), low = sleep ? -.25 : 0;
        // Haunches, torso rising to a deep chest, cream belly plates down the front.
        blob(c, body, 0, 1.25 + low, -.7, 1.05, .95, 1.15, 0, .2, 1);
        cap(c, body, 0, 1.5 + low, -.4, 0, 2.9 + low + breathe, .35, .95);
        blob(c, body, 0, 3.05 + low + breathe, .45, .9, .85, .8, 0, 0, 1);
        blob(c, belly, 0, 2.2 + low, .66, .62, 1.15, .34, 0, .2, 1);
        // Neck to head: raised and looking down at you, or laid on the floor asleep.
        double[][] neck = sleep
                ? new double[][] {{0, 2.9, .55}, {0, 2.5, 1.2}, {0, 1.7, 1.75}, {0, 1.0, 2.25}, {0, .7, 2.8}}
                : new double[][] {{0, 3.35, .55}, {0, 3.95, .85}, {0, 4.45, 1.2}, {0, 4.8, 1.65}, {0, 4.95 + breathe, 2.1}};
        double[] nr = {.52, .46, .4, .36};
        for (int k = 0; k + 1 < neck.length; k++) {
            cap(c, body, neck[k][0], neck[k][1], neck[k][2], neck[k + 1][0], neck[k + 1][1], neck[k + 1][2], nr[k]);
            dorsal(c, l, horn, body, neck[k], neck[k + 1], .45 - k * .05, age);
        }
        double[] h = neck[neck.length - 1];
        boolean igneel = t.element().equals("fire");
        // Igneel talks: the jaw works and his throat glows with fire.
        double talk = igneel && !sleep && !duel ? .06 * Math.max(0, Math.sin(age * .3)) : 0;
        head(c, l, body, belly, horn, h, sleep ? new double[] {0, -.15, 1} : new double[] {0, -.3, 1},
                duel ? .35 : sleep ? .02 : .12 + talk, !sleep, age);
        if (igneel) igneel(c, l, pal, neck, low, breathe, sleep, age);
        // Forelegs planted in front, hind legs folded under the haunches, claws.
        for (int side = -1; side <= 1; side += 2) {
            cap(c, body, side * .7, 2.85 + low, .55, side * .95, 2.0 + low, .95, .32);
            cap(c, body, side * .95, 2.0 + low, .95, side * .85, .45, 1.25, .26);
            blob(c, body, side * .85, .2, 1.45, .32, .18, .42, 0, 0, 1);
            claws(c, horn, side * .85, .15, 1.8, 0);
            blob(c, body, side * 1.0, 1.15 + low, -.35, .58, .82, 1.0, 0, .35, 1);
            cap(c, body, side * 1.05, .75, .15, side * 1.05, .25, .6, .32);
            blob(c, body, side * 1.05, .15, .85, .36, .16, .55, 0, 0, 1);
            claws(c, horn, side * 1.05, .1, 1.3, 0);
            wing(c, l, body, wing, horn, side, sleep ? 0 : duel ? 1 : .75, sleep ? 0 : Math.sin(age * (duel ? .32 : .07)), age);
        }
        // A long tail curling round beside the body, with a spade at the end.
        double sway = Math.sin(age * .05) * .25;
        double[][] tail = {{0, 1.0, -1.6}, {.3 + sway * .3, .6, -2.5}, {.9 + sway * .5, .35, -3.2}, {1.8 + sway, .25, -3.6},
                {2.7 + sway, .2, -3.45}, {3.4 + sway, .18, -2.95}};
        double[] tr = {.62, .5, .4, .3, .21, .14};
        for (int k = 0; k + 1 < tail.length; k++) {
            cap(c, body, tail[k][0], tail[k][1], tail[k][2], tail[k + 1][0], tail[k + 1][1], tail[k + 1][2], tr[k]);
            dorsal(c, l, horn, body, tail[k], tail[k + 1], .35 - k * .05, age);
        }
        var end = tail[tail.length - 1];
        spike(c, horn, end[0], end[1], end[2], .6, .1, .8, .9, .22);
        dorsal(c, l, horn, body, new double[] {0, 3.2, .2}, new double[] {0, 1.9, -1.2}, .55, age);
        // Lair marks (rumour b): scorch, frost or static on the floor, visual only.
        for (int k = 0; k < 5; k++) {
            double a = k * 1.3 + t.getId(), r = 5 + (k % 2) * 3;
            FR.at(Math.cos(a) * r, .03, Math.sin(a) * r, A);
            Impacts.ring(A[0], A[1], A[2], (.6 + .25 * k) * S, .45 * S, Materials.darken(l.body(), .4f), .5f, c.glow());
        }
    }

    /** Igneel's own details: dark-tipped scales, the old scar across his chest, and fire glowing in his throat. */
    private static void igneel(FxCanvas c, Look l, Material[] pal, double[][] neck, double low, double breathe, boolean sleep,
                               double age) {
        Material tips = PALETTES.computeIfAbsent("fire_tips", k -> new Material[] {new Material("igneel_tips",
                Materials.Tile.SCALES, 0x5A0E08, 0x2A0604, 0xFFF4D0, 1f, .03f)})[0];
        Material scar = PALETTES.computeIfAbsent("fire_scar", k -> new Material[] {new Material("igneel_scar",
                Materials.Tile.WHITE, 0xF6E2C4, 0xC9A98A, 0xFFF4D0, 1f, .015f)})[0];
        // Dark scale tips on the shoulders, elbows, haunches and down the jaw line.
        for (int side = -1; side <= 1; side += 2) {
            for (int k = 0; k < 3; k++) {
                spike(c, tips, side * (.85 + k * .08), 3.1 + low - k * .2, .25 - k * .15, side * .6, 1, -.6, .4 - k * .06, .09);
                spike(c, tips, side * 1.05, 2.05 + low - k * .12, .95 - k * .12, side * .8, .3, -.9, .32, .07);
                spike(c, tips, side * (1.35 + k * .05), 1.5 + low - k * .18, -.5 - k * .2, side, .5, -.5, .36, .08);
            }
        }
        // The scar: a pale slash across the chest, from his right shoulder down to the belly.
        cap(c, scar, -.55, 3.35 + low + breathe, 1.08, .45, 2.65 + low + breathe, 1.12, .055);
        cap(c, scar, -.2, 3.15 + low + breathe, 1.12, .15, 3.25 + low + breathe, 1.15, .04);
        if (sleep) return;
        // Fire in the throat, breathing with him.
        float pulse = (float) (.45 + .35 * Math.max(0, Math.sin(age * .3)));
        for (int k = 1; k < neck.length - 1; k++) {
            FR.at(neck[k][0], neck[k][1] - .05, neck[k][2] + .32, A);
            POSE.origin(A[0], A[1], A[2]).scale((.22 - k * .02) * S);
            MeshFx.glow(BALL, POSE, Materials.argb(pulse * (.5f + k * .12f), 0xFF8A2A), c.glow());
        }
    }

    /** A wedge skull with a long snout, an opening lower jaw, swept horns and glowing eyes. */
    private static void head(FxCanvas c, Look l, Material body, Material belly, Material horn, double[] h, double[] dir,
                             double open, boolean eyes, double age) {
        FR.at(h[0], h[1], h[2], A);
        FR.dir(dir[0], dir[1], dir[2], D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(S * (l.style() == 2 ? .9 : 1));
        MeshFx.body(HEAD, POSE, body, c.light(), c.solid());
        MeshFx.outline(HEAD, POSE, MeshFx.outlineWidth(body.outline(), POSE), Materials.INK, c.ink());
        double dy = dir[1], dz = dir[2];
        // Lower jaw: cream underside for Igneel-like dragons.
        blob(c, l.style() == 1 ? body : belly, h[0], h[1] - .3 - open, h[2] + .55 * dz, .3, .09, .6, 0, dy - open, dz);
        if (open > .1) {
            FR.at(h[0], h[1] - .18 - open / 2, h[2] + .75 * dz, A);
            POSE.origin(A[0], A[1], A[2]).scale(.16 * S);
            MeshFx.glow(BALL, POSE, Materials.argb(.85f, l.eye()), c.glow());
        }
        for (int side = -1; side <= 1; side += 2) {
            if (l.style() == 2) {
                // Grandeeney's feather crest instead of horns.
                for (int k = 0; k < 3; k++)
                    feather(c, horn, h[0] + side * (.2 + k * .08), h[1] + .3, h[2] - .2 - k * .15,
                            side * .5, .7 - k * .15, -1, .9 - k * .15, .3);
            } else {
                double len = l.style() == 1 ? 1.1 : 1.35;
                spike(c, horn, h[0] + side * .28, h[1] + .3, h[2] - .25, side * .35, .38, -1, len, .13);
                spike(c, horn, h[0] + side * .38, h[1] - .05, h[2] - .1, side, -.2, -.6, .5, .08);
            }
            if (eyes) {
                FR.at(h[0] + side * .3, h[1] + .14, h[2] + .32, A);
                POSE.origin(A[0], A[1], A[2]).scale(.07 * S);
                MeshFx.glow(BALL, POSE, Materials.argb(1f, l.eye()), c.glow());
            }
        }
    }

    /** One wing: arm bones, finger bones, membranes (or iron plates, or feathers), folded to spread, with a flap. */
    private static void wing(FxCanvas c, Look l, Material body, Material wing, Material horn, int side, double spread,
                             double flap, double age) {
        double[][] open = {{.6, 3.35, -.15}, {2.0, 4.9, -1.0}, {3.6, 5.9, -.7}, {6.2, 5.0, -.2}, {6.0, 3.0, -1.0},
                {4.8, 1.5, -1.8}, {3.0, 1.0, -2.2}, {.7, 2.2, -1.1}};
        double[][] fold = {{.6, 3.35, -.15}, {1.1, 4.0, -1.2}, {1.5, 4.9, -2.0}, {1.4, 4.2, -3.2}, {1.2, 3.0, -3.0},
                {1.0, 2.2, -2.6}, {.9, 1.8, -2.0}, {.7, 2.2, -1.1}};
        double[][] pt = new double[8][3];
        double ang = flap * .35 * spread;
        for (int i = 0; i < 8; i++) {
            for (int k = 0; k < 3; k++) pt[i][k] = fold[i][k] + (open[i][k] - fold[i][k]) * spread;
            // Flap: swing round the shoulder.
            double rx = pt[i][0] - .6, ry = pt[i][1] - 3.35;
            pt[i][0] = side * (.6 + rx * Math.cos(ang) - ry * Math.sin(ang));
            pt[i][1] = 3.35 + rx * Math.sin(ang) + ry * Math.cos(ang);
        }
        double[] root = pt[0], elbow = pt[1], wrist = pt[2], trail = pt[7];
        cap(c, body, root, elbow, .17);
        cap(c, body, elbow, wrist, .14);
        for (int f = 3; f <= 6; f++) cap(c, body, wrist, pt[f], .07);
        spike(c, horn, wrist[0], wrist[1], wrist[2], side * .3, 1, .4, .45, .08);
        int[][] tris = {{2, 3, 4}, {2, 4, 5}, {2, 5, 6}, {2, 6, 7}, {1, 2, 7}, {0, 1, 7}};
        for (int[] tri : tris) membrane(c, wing, pt[tri[0]], pt[tri[1]], pt[tri[2]], l.style() == 1 ? .1 : .05);
        if (l.style() == 1) {
            // Metalicana: iron plates along the wing edge.
            for (int f = 3; f <= 6; f++)
                for (int k = 1; k <= 2; k++) {
                    double u = k / 3.0;
                    spike(c, horn, wrist[0] + (pt[f][0] - wrist[0]) * u, wrist[1] + (pt[f][1] - wrist[1]) * u,
                            wrist[2] + (pt[f][2] - wrist[2]) * u, pt[f][0] - wrist[0], pt[f][1] - wrist[1], pt[f][2] - wrist[2], .7, .16);
                }
        } else if (l.style() == 2) {
            // Grandeeney: long feathers fanning off every finger and the trailing edge.
            for (int f = 3; f <= 7; f++)
                for (int k = 0; k < 3; k++) {
                    double u = .45 + k * .27;
                    double[] from = f == 7 ? root : wrist;
                    double px = from[0] + (pt[f][0] - from[0]) * u, py = from[1] + (pt[f][1] - from[1]) * u,
                            pz = from[2] + (pt[f][2] - from[2]) * u;
                    feather(c, k == 2 ? horn : wing, px, py, pz, pt[f][0] - from[0], pt[f][1] - from[1] - .6,
                            pt[f][2] - from[2] - .3, 1.3 - k * .2, .42);
                }
        }
    }

    /** A thin double-sided triangle between three rig points (a wing membrane). */
    private static void membrane(FxCanvas c, Material m, double[] a, double[] b, double[] d, double thick) {
        FR.at(a[0], a[1], a[2], P);
        FR.at(b[0], b[1], b[2], Q);
        FR.at(d[0], d[1], d[2], W);
        double[] u = {Q[0] - P[0], Q[1] - P[1], Q[2] - P[2]}, v = {W[0] - P[0], W[1] - P[1], W[2] - P[2]};
        double[] n = {u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]};
        double nl = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
        if (nl < 1e-6) return;
        for (int i = 0; i < 3; i++) n[i] *= thick * S / nl;
        POSE.origin(P[0], P[1], P[2]).axes(u, v, n).scale(1);
        MeshFx.body(TRI, POSE, m, c.light(), c.solid());
    }

    /** Back ridge spikes (or iron plates) along a chain segment. */
    private static void dorsal(FxCanvas c, Look l, Material horn, Material body, double[] a, double[] b, double size, double age) {
        if (size <= .05) return;
        double mx = (a[0] + b[0]) / 2, my = (a[1] + b[1]) / 2, mz = (a[2] + b[2]) / 2;
        double up = .35 + size * .4;
        if (l.style() == 1) spike(c, horn, mx, my + up * .8, mz, 0, 1, -.9, size * 1.2, size * .4);
        else if (l.style() == 2) feather(c, horn, mx, my + up * .7, mz, 0, 1, -1.2, size * 1.6, .25);
        else spike(c, horn, mx, my + up * .8, mz, 0, 1, -.7, size * 1.1, size * .28);
    }

    private static void claws(FxCanvas c, Material horn, double x, double y, double z, double turn) {
        for (int k = -1; k <= 1; k++) spike(c, horn, x + k * .14, y, z, k * .2, -.25, 1, .32, .06);
    }

    // ---- God Slayer shrine keeper: a robed priest spirit with a rune halo and black God Slayer flame ----

    private static void keeper(FxCanvas c, Material m, double age, LostTeacher t) {
        S = 1.25;
        frame(FEET, YAW, S);
        double hover = .35 + .1 * Math.sin(age * .06);
        Material robe = robe(), gold = Materials.CELESTIAL;
        int el = colour(t.element());
        // Long robe, shoulder mantle, hood and a shadowed face with bright eyes.
        FR.at(0, .1 + hover, 0, A);
        FR.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.62 * S, .62 * S, 2.1 * S);
        MeshFx.body(ROBE, POSE, robe, c.light(), c.solid());
        MeshFx.outline(ROBE, POSE, MeshFx.outlineWidth(robe.outline(), POSE), Materials.INK, c.ink());
        Impacts.ring(A[0], A[1] + .05, A[2], .6 * S, .08 * S, gold.lit(), .9f, c.glow());
        blob(c, robe, 0, 2.05 + hover, 0, .55, .3, .4, 0, 0, 1);
        blob(c, mat(t.element()), 0, 1.55 + hover, .22, .14, .55, .06, 0, 0, 1);
        spike(c, robe, 0, 2.2 + hover, -.05, 0, 1, -.15, .85, .32);
        blob(c, mat("shadow"), 0, 2.4 + hover, .08, .2, .22, .18, 0, 0, 1);
        for (int side = -1; side <= 1; side += 2) {
            cap(c, robe, side * .45, 2.0 + hover, 0, side * .55, 1.3 + hover, .3, .16);
            FR.at(side * .08, 2.45 + hover, .25, A);
            POSE.origin(A[0], A[1], A[2]).scale(.045 * S);
            MeshFx.glow(BALL, POSE, Materials.argb(1f, el), c.glow());
        }
        // Staff with an element orb.
        cap(c, gold, .62, .2 + hover, .35, .62, 2.9 + hover, .35, .05);
        FR.at(.62, 3.05 + hover, .35, A);
        POSE.origin(A[0], A[1], A[2]).scale(.16 * S);
        MeshFx.glow(BALL, POSE, Materials.argb(.95f, el), c.glow());
        // The rune halo behind the head, turning, and a second ring at the feet.
        FR.at(0, 2.5 + hover, -.25, A);
        FR.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.75 * S).roll(age * .02);
        MeshFx.glow(RING, POSE, Materials.argb(.95f, gold.lit()), c.glow());
        POSE.scale(.55 * S);
        MeshFx.glow(RING, POSE, Materials.argb(.8f, el), c.glow());
        // Black God Slayer flame motes with element-coloured edges, orbiting.
        for (int k = 0; k < 6; k++) {
            double a = age * .05 + k * Math.PI / 3, r = 1.1 + .15 * Math.sin(age * .1 + k);
            FR.at(Math.cos(a) * r, .8 + hover + .5 * Math.sin(age * .08 + k * 1.7), Math.sin(a) * r, A);
            POSE.origin(A[0], A[1], A[2]).scale(.15 * S);
            MeshFx.body(BALL, POSE, mat("god_black"), c.light(), c.solid());
            POSE.scale(.2 * S);
            MeshFx.glow(BALL, POSE, Materials.argb(.45f, el), c.glow());
        }
    }

    // ---- Zodiac hosts (step S1.4): a tall robed figure of starlight in its sign's colour ----

    private static final Material[] HOST_ROBES = new Material[com.arcaneguilds.world.spirit.ZodiacHost.ROLES];

    private static Material hostRobe(int sign) {
        if (HOST_ROBES[sign] == null) {
            int c = com.arcaneguilds.world.spirit.ZodiacHost.colour(sign);
            int robe = Materials.darken(c, .55f);
            HOST_ROBES[sign] = new Material("zodiac_robe_" + sign, Materials.Tile.CARD, robe, Materials.darken(robe, .55f),
                    0xFFFFFF, 1f, .03f);
        }
        return HOST_ROBES[sign];
    }

    private static void host(FxCanvas c, double age, int sign) {
        S = 1.15;
        frame(FEET, YAW, S);
        int col = com.arcaneguilds.world.spirit.ZodiacHost.colour(sign);
        Material robe = hostRobe(sign), gold = Materials.CELESTIAL;
        double hover = .1 + .06 * Math.sin(age * .05);
        // the robe, a pale mantle over the shoulders, a deep hood with a face of starlight
        FR.at(0, .05 + hover, 0, A);
        FR.dir(0, 1, 0, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.55 * S, .55 * S, 1.95 * S);
        MeshFx.body(ROBE, POSE, robe, c.light(), c.solid());
        MeshFx.outline(ROBE, POSE, MeshFx.outlineWidth(robe.outline(), POSE), Materials.INK, c.ink());
        blob(c, robe(), 0, 1.85 + hover, 0, .5, .24, .36, 0, 0, 1);
        blob(c, robe, 0, 2.2 + hover, -.03, .24, .27, .24, 0, 0, 1);
        FR.at(0, 2.18 + hover, .16, A);
        POSE.origin(A[0], A[1], A[2]).scale(.15 * S);
        MeshFx.glow(BALL, POSE, Materials.argb(.95f, 0xFFF6DA), c.glow());
        for (int side = -1; side <= 1; side += 2) {
            cap(c, robe, side * .42, 1.82 + hover, 0, side * .5, 1.2 + hover, .25, .13);
            FR.at(side * .5, 1.12 + hover, .28, A);
            POSE.origin(A[0], A[1], A[2]).scale(.07 * S);
            MeshFx.glow(BALL, POSE, Materials.argb(.9f, col), c.glow());
        }
        // a gold sash and hem
        FR.at(0, 1.25 + hover, 0, A);
        Impacts.ring(A[0], A[1], A[2], .42 * S, .05 * S, gold.lit(), .9f, c.glow());
        FR.at(0, .12 + hover, 0, A);
        Impacts.ring(A[0], A[1], A[2], .62 * S, .07 * S, col, .8f, c.glow());
        // a halo of twelve beads behind the head, its own sign's bead the brightest
        FR.at(0, 2.3 + hover, -.3, A);
        FR.dir(0, 0, 1, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.62 * S).roll(age * .01);
        MeshFx.glow(RING, POSE, Materials.argb(.9f, gold.lit()), c.glow());
        for (int k = 0; k < 12; k++) {
            double a = k * Math.PI / 6 + age * .01;
            FR.at(Math.cos(a) * .62, 2.3 + hover + Math.sin(a) * .62, -.3, A);
            POSE.origin(A[0], A[1], A[2]).scale((k == sign ? .085 : .045) * S);
            MeshFx.glow(BALL, POSE, Materials.argb(k == sign ? 1f : .7f, k == sign ? col : 0xFFE6B0), c.glow());
        }
        // stars circling slowly at the feet
        for (int k = 0; k < 5; k++) {
            double a = age * .03 + k * Math.PI * 2 / 5, r = .95;
            FR.at(Math.cos(a) * r, .35 + hover + .25 * Math.sin(age * .07 + k), Math.sin(a) * r, A);
            POSE.origin(A[0], A[1], A[2]).scale(.06 * S);
            MeshFx.glow(BALL, POSE, Materials.argb(.85f, k % 2 == 0 ? col : 0xFFF2C8), c.glow());
        }
    }

    // ---- Tartaros gate demons (step T1.4): our own figures, one silhouette per keeper ----

    private static final Material[] DEMON_SKIN = new Material[com.arcaneguilds.world.tartaros.GateBossRules.KINDS];
    private static final int[] DEMON_BODY = {0x2B1A14, 0x1F2A3A, 0xD8D0BC, 0x14302C, 0x3A3A46, 0x2A0A10};

    private static Material demonSkin(int kind) {
        if (DEMON_SKIN[kind] == null) {
            int b = DEMON_BODY[kind];
            DEMON_SKIN[kind] = new Material("gate_demon_" + kind, kind == 2 ? Materials.Tile.CARD : Materials.Tile.DEMON, b,
                    Materials.darken(b, .5f), 0xFFFFFF, 1f, .02f);
        }
        return DEMON_SKIN[kind];
    }

    /**
     * A gate demon: a hunched horned body with glowing eyes, and each keeper's own mark: orbs of fire for the Bomb
     * Demon, a crackling crest for the Storm Demon, great pale wings for the Winged Demon, a hood and a glowing maw for
     * the Soul-Eater, six bladed arms for the Many-Armed Demon, and a crown, mantle and long horns for the King. It
     * rears up while marking a Curse, and its glow turns hot when enraged.
     */
    private static void demon(FxCanvas c, double age, int kind, boolean marking, boolean enraged, boolean hurt) {
        boolean king = kind == com.arcaneguilds.world.tartaros.GateBossRules.KING;
        S = king ? 1.9 : 1.5;
        frame(FEET, YAW, S);
        Material skin = demonSkin(kind), horn = mat("god_black");
        int glow = com.arcaneguilds.world.tartaros.GateBossRules.COLOURS[kind];
        int eye = enraged ? 0xFF2A1A : glow;
        double breathe = .03 * Math.sin(age * .08), rear = marking ? .18 : 0, lean = marking ? -.05 : .18;
        float hot = hurt ? 1f : enraged ? .95f : .8f;
        // legs, hips, a hunched chest and head
        for (int side = -1; side <= 1; side += 2) {
            cap(c, skin, side * .28, .95, 0, side * .32, .5, .12, .16);
            cap(c, skin, side * .32, .5, .12, side * .3, .05, -.02, .13);
            spike(c, horn, side * .3, .08, .05, 0, -.2, 1, .28, .07);
        }
        blob(c, skin, 0, 1.05, 0, .38, .22, .3, 0, 0, 1);
        blob(c, skin, 0, 1.55 + breathe + rear, lean * .5, .55, .48, .4, 0, .3, lean);
        double hy = 2.05 + breathe + rear * 1.4, hz = .22 + lean;
        blob(c, skin, 0, hy, hz, .26, .24, .28, 0, 0, 1);
        for (int side = -1; side <= 1; side += 2) {              // horns and eyes
            double len = king ? .95 : kind == 1 ? .4 : .6;
            spike(c, horn, side * .16, hy + .14, hz - .05, side * .55, .8, -.35, len, .09);
            FR.at(side * .1, hy + .03, hz + .25, A);
            POSE.origin(A[0], A[1], A[2]).scale(.055 * S);
            MeshFx.glow(BALL, POSE, Materials.argb(1f, eye), c.glow());
        }
        // arms: two, or six for the Many-Armed Demon
        int pairs = kind == com.arcaneguilds.world.tartaros.GateBossRules.ARMS ? 3 : 1;
        for (int k = 0; k < pairs; k++) {
            double y0 = 1.75 - k * .28, swing = Math.sin(age * .1 + k * 1.3) * .25 + (marking ? .5 : 0);
            for (int side = -1; side <= 1; side += 2) {
                double ex = side * (.75 + k * .1), ey = y0 - .35 + swing * .3, ez = .25 + swing * .4;
                double hx = side * (.85 + k * .12), hy2 = y0 - .9 + swing, hz2 = .5 + swing * .5;
                cap(c, skin, side * .48, y0, 0, ex, ey, ez, .12);
                cap(c, skin, ex, ey, ez, hx, hy2, hz2, .1);
                if (pairs > 1) spike(c, horn, hx, hy2, hz2, side * .2, -.3, 1, .7, .06);       // a blade in each hand
                else spike(c, horn, hx, hy2, hz2, 0, -1, .4, .25, .05);                         // claws
            }
        }
        switch (kind) {
            case 0 -> {                                           // seams of fire in a cracked hide, orbs wheeling round it
                for (int k = 0; k < 7; k++) {
                    double a = k * 2.4, y = 1.25 + (k % 4) * .16 + breathe + rear * (k % 3) * .3;
                    FR.at(Math.sin(a) * .34, y, .3 + lean * .5 + Math.cos(a) * .06, A);
                    POSE.origin(A[0], A[1], A[2]).scale(.07 * S, .03 * S, .07 * S);
                    MeshFx.glow(BALL, POSE, Materials.argb(hot, 0xFF8A2A), c.glow());
                }
                if (marking) {                                    // a great bomb swelling over its head
                    FR.at(0, hy + .9 + .1 * Math.sin(age * .3), hz - .2, A);
                    POSE.origin(A[0], A[1], A[2]).scale((.34 + .05 * Math.sin(age * .6)) * S);
                    MeshFx.glow(BALL, POSE, Materials.argb(.95f, 0xFFD27A), c.glow());
                }
                for (int k = 0; k < 4; k++) {
                    double a = age * .09 + k * Math.PI / 2, r = marking ? 1.3 : 1;
                    FR.at(Math.cos(a) * r, 1.3 + .3 * Math.sin(age * .13 + k), Math.sin(a) * r + .2, A);
                    POSE.origin(A[0], A[1], A[2]).scale((marking ? .2 : .14) * S);
                    MeshFx.glow(BALL, POSE, Materials.argb(hot, k % 2 == 0 ? 0xFFB347 : 0xFF5A1F), c.glow());
                }
            }
            case 1 -> {                                           // a crest of crackling spikes and a storm ring
                for (int k = -2; k <= 2; k++) spike(c, horn, k * .1, hy + .2, hz - .1 - Math.abs(k) * .04, k * .15, 1, -.4, .45, .05);
                FR.at(0, hy + .7, hz - .2, A);
                Impacts.ring(A[0], A[1], A[2], (.7 + .1 * Math.sin(age * .5)) * S, .04 * S, glow, hot, c.glow());
                for (int k = 0; k < 3; k++) {
                    double a = age * .7 + k * 2.1;
                    FR.at(Math.cos(a) * .7, hy + .7 + .1 * Math.sin(age * 1.3 + k), hz - .2 + Math.sin(a) * .7, A);
                    POSE.origin(A[0], A[1], A[2]).scale(.07 * S);
                    MeshFx.glow(BALL, POSE, Materials.argb(1f, 0xE9FBFF), c.glow());
                }
            }
            case 2 -> {                                           // great pale wings, beating
                double beat = Math.sin(age * (marking ? .3 : .1)) * .35;
                for (int side = -1; side <= 1; side += 2)
                    for (int f = 0; f < 6; f++) {
                        double spread = f * .22 + beat;
                        feather(c, skin, side * .35, 1.8, -.3, side * Math.cos(spread), Math.sin(spread) + .2, -.3, 1.6 - f * .12, .3);
                    }
            }
            case 3 -> {                                           // a hood, a glowing maw, shades circling
                blob(c, horn, 0, hy + .06, hz - .05, .32, .3, .32, 0, 0, 1);
                FR.at(0, 1.55 + rear, .35 + lean, A);
                POSE.origin(A[0], A[1], A[2]).scale((marking ? .32 : .22) * S);
                MeshFx.glow(BALL, POSE, Materials.argb(hot, glow), c.glow());
                for (int k = 0; k < 5; k++) {
                    double a = age * .05 + k * Math.PI * 2 / 5, r = 1.2;
                    FR.at(Math.cos(a) * r, 1 + .4 * Math.sin(age * .07 + k), Math.sin(a) * r, A);
                    POSE.origin(A[0], A[1], A[2]).scale(.11 * S);
                    MeshFx.glow(BALL, POSE, Materials.argb(.6f, glow), c.glow());
                }
            }
            case 4 -> {                                           // a ring of iron at the waist
                FR.at(0, 1.15, 0, A);
                Impacts.ring(A[0], A[1], A[2], .5 * S, .06 * S, 0x8C8C9C, .9f, c.glow());
            }
            default -> {                                          // the King: a mantle, a spiked crown, a burning ring
                FR.at(0, .1, -.1, A);
                FR.dir(0, 1, 0, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.62 * S, .5 * S, 1.75 * S);
                MeshFx.body(ROBE, POSE, skin, c.light(), c.solid());
                MeshFx.outline(ROBE, POSE, MeshFx.outlineWidth(skin.outline(), POSE), Materials.INK, c.ink());
                for (int k = 0; k < 7; k++) {
                    double a = k * Math.PI * 2 / 7;
                    spike(c, horn, Math.cos(a) * .2, hy + .2, hz + Math.sin(a) * .2, Math.cos(a) * .2, 1, Math.sin(a) * .2, .3, .04);
                }
                FR.at(0, hy + .55, hz - .4, A);
                FR.dir(0, 0, 1, D);
                POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(.75 * S).roll(age * .02);
                MeshFx.glow(RING, POSE, Materials.argb(hot, glow), c.glow());
            }
        }
        // a curse sigil on the floor while it marks one
        if (marking) {
            FR.at(0, .06, 0, A);
            Impacts.ring(A[0], A[1], A[2], (1.2 + .15 * Math.sin(age * .4)) * S, .07 * S, eye, .85f, c.glow());
        }
    }

    // ---- Tartaros mirror demon: drawn as your own shadowed body (MirrorDemonRenderer); this adds the demon ----

    private static void mirror(FxCanvas c, Material m, double age, LostTeacher t) {
        // The demon grows with a copied Giant or form (its scale attribute), so its extras grow too.
        S = t.getScale();
        frame(FEET, YAW, S);
        int phase = t.mirrorPhase();
        boolean devil = phase == 2;
        for (int side = -1; side <= 1; side += 2) {
            spike(c, mat("shadow"), side * .2, 1.9, .05, side * .7, .55, -.6, .32, .06);
            FR.at(side * .1, 1.66, .27, A);
            POSE.origin(A[0], A[1], A[2]).scale(.035 * S);
            // Evan (Dec 12): the cracked mask shows one of your father's own eyes; the Devil Slayer's are ice.
            int eye = devil ? 0x9FE8FF : phase == 1 && side > 0 ? 0xE8F2FF : 0xFF2A3A;
            MeshFx.glow(BALL, POSE, Materials.argb(1f, eye), c.glow());
        }
        if (phase >= 1) maskCrack(c);
        if (devil) devilMarks(c, age);
        // Cold dark curse marks swirling up the body; ice motes once he is a Devil Slayer.
        for (int k = 0; k < (devil ? 8 : 5); k++) {
            double a = age * (devil ? .14 : .09) + k * (devil ? .79 : 1.25), y = (age * .04 + k * .37) % 2.0;
            FR.at(Math.cos(a) * .5, y, Math.sin(a) * .5, A);
            POSE.origin(A[0], A[1], A[2]).scale((devil ? .055 : .07) * S);
            MeshFx.glow(BALL, POSE, Materials.argb((float) (.7 * (1 - y / 2)), devil ? 0xBFE6FF : 0x6A2A9A), c.glow());
        }
        FR.at(0, .05, 0, A);
        Impacts.ring(A[0], A[1], A[2], (devil ? 1.5 : 1.1) * S + .1 * Math.sin(age * .1), .4, colour("ice"),
                devil ? .6f : .35f, c.glow());
    }

    /** Pale cracks across the mask's face (rig units: the head is 1.5 to 2.0 up, its front at z .25). */
    private static void maskCrack(FxCanvas c) {
        Material crack = mat("crack");
        double z = .262;
        cap(c, crack, .02, 1.93, z, -.05, 1.82, z, .012);
        cap(c, crack, -.05, 1.82, z, .03, 1.73, z, .012);
        cap(c, crack, .03, 1.73, z, -.02, 1.6, z, .011);
        cap(c, crack, -.05, 1.82, z, -.17, 1.78, z, .01);
        cap(c, crack, .03, 1.73, z, .16, 1.7, z, .01);
    }

    /**
     * Evan (Dec 12): the Ice Devil Slayer's black marks, flowing from the left side of the face down the chest and
     * left arm, with a slow pulse of cold light between them.
     */
    private static void devilMarks(FxCanvas c, double age) {
        com.arcaneguilds.magic.client.fx.Step37Shapes.devilMarks(c, FR, null, S, age);
    }

    // ---- small helpers (rig units, scaled by S) ----

    private static final Map<String, Material> SOLIDS = new HashMap<>();

    private static Material mat(String key) {
        return SOLIDS.computeIfAbsent(key, k -> switch (k) {
            case "god_black" -> new Material("god_black", Materials.Tile.DEMON, 0x15111C, 0x050308, 0xFFFFFF, 1f, .02f);
            case "shadow" -> new Material("teacher_shadow", Materials.Tile.DEMON, 0x2A2233, 0x0E0A12, 0xFFFFFF, 1f, .03f);
            case "crack" -> new Material("mirror_crack", Materials.Tile.WHITE, 0xE8F2FF, 0xA9B8CC, 0xFFFFFF, 1f, .015f);
            default -> new Material("teacher_" + k, Materials.Tile.WIND, colour(k), Materials.darken(colour(k), .6f), 0xFFFFFF, 1f, .02f);
        });
    }

    private static Material robe() {
        return SOLIDS.computeIfAbsent("robe", k -> new Material("keeper_robe", Materials.Tile.CARD, 0xF2EFE6, 0xB8AE98, 0xFFFFFF, 1f, .03f));
    }

    /** An ellipsoid at rig point (x, y, z) with radii (rx, ry, rz), its z axis along (dx, dy, dz). */
    private static void blob(FxCanvas c, Material m, double x, double y, double z, double rx, double ry, double rz,
                             double dx, double dy, double dz) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(rx * S, ry * S, rz * S);
        MeshFx.body(BALL, POSE, m, c.light(), c.solid());
        MeshFx.outline(BALL, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    private static void cap(FxCanvas c, Material m, double[] a, double[] b, double r) {
        cap(c, m, a[0], a[1], a[2], b[0], b[1], b[2], r);
    }

    /** A rounded limb between two rig points. */
    private static void cap(FxCanvas c, Material m, double ax, double ay, double az, double bx, double by, double bz, double r) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        blob(c, m, (ax + bx) / 2, (ay + by) / 2, (az + bz) / 2, r, r, len / 2 + r * .45, dx, dy, dz);
    }

    /** A horn, claw or plate: a crystal from rig point (x, y, z) along (dx, dy, dz). */
    private static void spike(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                              double len, double r) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(r * S / .3, r * S / .3, len * S);
        MeshFx.body(HORN, POSE, m, c.light(), c.solid());
        MeshFx.outline(HORN, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
    }

    /** A flat feather from rig point (x, y, z) along (dx, dy, dz). */
    private static void feather(FxCanvas c, Material m, double x, double y, double z, double dx, double dy, double dz,
                                double len, double width) {
        FR.at(x, y, z, A);
        FR.dir(dx, dy, dz, D);
        POSE.origin(A[0], A[1], A[2]).aim(D[0], D[1], D[2]).scale(width * S, .05 * S, len * S);
        MeshFx.body(FEATHER, POSE, m, c.light(), c.solid());
        MeshFx.outline(FEATHER, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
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
