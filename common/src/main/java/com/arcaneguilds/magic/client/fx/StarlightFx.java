package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.arcaneguilds.magic.client.fx.Materials.Tile;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws a Starlight Lineup 1 body ({@link StarlightModels}, from PR 185's tools/art/starlight kit) through the shared
 * effects canvas: every box of the Blockbench model becomes one cel-shaded slab in its swatch colour, with the ink
 * outline on the boxes big enough to carry one. The idle sway and the signature moves are CelestialPose's, applied
 * per part. Coordinates in: feet relative to the camera, and the yaw the body faces (Minecraft degrees).
 */
public final class StarlightFx {
    private StarlightFx() {}

    /** One part of a model: its pivot (model units) and its boxes, 6 numbers each, with their colours. */
    private record Part(String name, double px, double py, double pz, double[] box, Material[] mat) {}

    private static final Part[][] MODELS = new Part[StarlightModels.IDS.length][];
    private static final double[] HEIGHT = new double[StarlightModels.IDS.length];
    private static final Map<Integer, Material> MATS = new HashMap<>();
    private static final FxMesh CUBE = Primitives.slab(1, 1, 1);
    private static final FxPose POSE = new FxPose();
    /** Boxes thinner than this (model units) get no ink: eyes, pupils and gem glints stay crisp. */
    private static final double INK_MIN = 1.6;

    /** The model index for a Lineup 1 id such as "leo", or -1. */
    public static int id(String name) {
        for (int i = 0; i < StarlightModels.IDS.length; i++) if (StarlightModels.IDS[i].equals(name)) return i;
        return -1;
    }

    /** How tall the body stands, in blocks, from the feet to the top of its highest box. */
    public static double height(int id) {
        model(id);
        return HEIGHT[id];
    }

    private static Material mat(int rgb) {
        return MATS.computeIfAbsent(rgb, k -> new Material("starlight_" + Integer.toHexString(k), Tile.WHITE, k,
                Materials.darken(k, .72f), Materials.lighten(k, .4f), 1f, .016f));
    }

    private static Part[] model(int id) {
        if (MODELS[id] != null) return MODELS[id];
        String[] raw = StarlightModels.raw(id);
        Part[] parts = new Part[raw.length];
        double top = 24;
        for (int p = 0; p < raw.length; p++) {
            String[] f = raw[p].split("\\|");
            String[] piv = f[1].split(",");
            String[] boxes = f[2].split(";");
            double[] box = new double[boxes.length * 6];
            Material[] mats = new Material[boxes.length];
            double py = Double.parseDouble(piv[1]);
            for (int b = 0; b < boxes.length; b++) {
                String[] n = boxes[b].split(",");
                for (int k = 0; k < 6; k++) box[b * 6 + k] = Double.parseDouble(n[k]);
                mats[b] = mat(Integer.parseInt(n[6], 16));
                top = Math.min(top, py + box[b * 6 + 1]);
            }
            parts[p] = new Part(f[0], Double.parseDouble(piv[0]), py, Double.parseDouble(piv[2]), box, mats);
        }
        HEIGHT[id] = (24 - top) / 16;
        return MODELS[id] = parts;
    }

    // Per-part pose: rotations (radians, Minecraft's order Z then Y then X) and a pivot shift in model units.
    private static double xr, yr, zr, dx, dy, dz;
    private static final double[] M = new double[9], RIGHT = new double[3], UP = new double[3], FWD = new double[3],
            AX = new double[3], AY = new double[3], AZ = new double[3];

    /**
     * Draws model {@code id} standing at {@code (fx, fy, fz)}, turned to {@code yawDeg}. {@code age} is in ticks;
     * {@code cast} runs 0..1 through a signature move (0 at rest). {@code ink} is false far away to save the shells.
     */
    public static void draw(FxCanvas c, double fx, double fy, double fz, double yawDeg, double age, int id, double cast,
                            boolean ink) {
        if (id < 0 || id >= StarlightModels.IDS.length) return;
        Part[] parts = model(id);
        double yaw = Math.toRadians(yawDeg);
        // The host's own frame: right, up and forward in the world. Model +X is the body's left, -Z its front.
        RIGHT[0] = -Math.cos(yaw);
        RIGHT[1] = 0;
        RIGHT[2] = -Math.sin(yaw);
        UP[0] = 0;
        UP[1] = 1;
        UP[2] = 0;
        FWD[0] = -Math.sin(yaw);
        FWD[1] = 0;
        FWD[2] = Math.cos(yaw);
        double pulse = Math.sin(Math.PI * Math.max(0, Math.min(1, cast))), wave = Math.sin(age * .1);
        for (Part part : parts) {
            xr = yr = zr = dx = dy = dz = 0;
            pose(id, part.name(), age, pulse, wave);
            rotation(xr, yr, zr);
            double px = part.px() + dx, py = part.py() + dy, pz = part.pz() + dz;
            double[] b = part.box();
            for (int k = 0; k < part.mat().length; k++) {
                double w = b[k * 6 + 3], h = b[k * 6 + 4], d = b[k * 6 + 5];
                double cx = b[k * 6] + w / 2, cy = b[k * 6 + 1] + h / 2, cz = b[k * 6 + 2] + d / 2;
                // Centre in model space, then into the world (model units are 1/16 block, Y down, feet at 24).
                double mx = px + M[0] * cx + M[1] * cy + M[2] * cz;
                double my = py + M[3] * cx + M[4] * cy + M[5] * cz;
                double mz = pz + M[6] * cx + M[7] * cy + M[8] * cz;
                double ox = fx + world(0, -mx / 16, (24 - my) / 16, -mz / 16);
                double oy = fy + world(1, -mx / 16, (24 - my) / 16, -mz / 16);
                double oz = fz + world(2, -mx / 16, (24 - my) / 16, -mz / 16);
                axis(M[0], M[3], M[6], AX);
                axis(M[1], M[4], M[7], AY);
                axis(M[2], M[5], M[8], AZ);
                POSE.origin(ox, oy, oz).axes(AX, AY, AZ).scale(w / 16, h / 16, d / 16);
                Material m = part.mat()[k];
                MeshFx.body(CUBE, POSE, m, c.light(), c.solid());
                if (ink && Math.min(w, Math.min(h, d)) >= INK_MIN)
                    MeshFx.outline(CUBE, POSE, MeshFx.outlineWidth(m.outline(), POSE), Materials.INK, c.ink());
            }
        }
    }

    /** CelestialPose's signature moves and idle sway, part by part. */
    private static void pose(int id, String part, double age, double pulse, double wave) {
        switch (StarlightModels.IDS[id]) {
            case "leo" -> { if (part.equals("right_arm")) xr = -1.55 * pulse; }
            case "aquarius" -> { if (part.equals("urn")) xr = -.9 * pulse; }
            case "aries" -> { if (part.equals("bag")) zr = .1 * wave + .35 * pulse; }
            case "taurus" -> { if (part.equals("hammer") || part.equals("right_arm")) xr = -1.65 * pulse; }
            case "gemini" -> { if (part.equals("mirror")) yr = .25 * wave + 6.283 * pulse; }
            case "cancer" -> { if (part.equals("claw1")) xr = -.7 * pulse; }
            case "virgo" -> { if (part.equals("seed")) dy = -.5 * wave - 3 * pulse; }
            case "libra" -> {
                if (part.equals("scale-1")) dy = -wave * (1 - pulse);
                if (part.equals("scale1")) dy = wave * (1 - pulse);
            }
            case "scorpio" -> { if (part.equals("stinger")) { zr = .15 * wave; dy = 2 * pulse; } }
            case "sagittarius" -> { if (part.equals("bow")) dy = -2 * pulse; }
            case "capricorn" -> { if (part.equals("sextant")) zr = .12 * wave + .4 * pulse; }
            case "pisces" -> {
                int side = part.equals("fish1") ? 1 : part.equals("fish-1") ? -1 : 0;
                if (side != 0) { yr = age * .04; dy = side * wave; zr = .18 * pulse; }
            }
            case "ophiuchus" -> { if (part.equals("snake")) yr = .18 * wave + .85 * pulse; }
            case "lyra" -> { if (part.equals("lyre")) zr = .1 * wave + .24 * pulse; }
            case "pyxis" -> { if (part.equals("needle")) yr = age * .05 + 3.14 * pulse; }
            case "horologium" -> { if (part.equals("pendulum")) zr = .32 * wave * (1 - pulse); }
            default -> {}
        }
    }

    /** M = Rz(z) Ry(y) Rx(x), row-major, as ModelPart turns its boxes. */
    private static void rotation(double x, double y, double z) {
        double cx = Math.cos(x), sx = Math.sin(x), cy = Math.cos(y), sy = Math.sin(y), cz = Math.cos(z), sz = Math.sin(z);
        M[0] = cz * cy;
        M[1] = cz * sy * sx - sz * cx;
        M[2] = cz * sy * cx + sz * sx;
        M[3] = sz * cy;
        M[4] = sz * sy * sx + cz * cx;
        M[5] = sz * sy * cx - cz * sx;
        M[6] = -sy;
        M[7] = cy * sx;
        M[8] = cy * cx;
    }

    /** A model-space direction (Y down, -Z front) as a unit vector in the world. */
    private static void axis(double ax, double ay, double az, double[] out) {
        for (int i = 0; i < 3; i++) out[i] = world(i, -ax, -ay, -az);
    }

    private static double world(int i, double r, double u, double f) {
        return RIGHT[i] * r + UP[i] * u + FWD[i] * f;
    }
}
