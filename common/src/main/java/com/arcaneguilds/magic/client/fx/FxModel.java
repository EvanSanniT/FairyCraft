package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.Materials.Material;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A spell shape made of primitive parts, read from {@code assets/arcaneguilds/vfx_models/*.json}.
 *
 * <pre>{"parts": [
 *   {"shape": "lance", "length": 1.7, "radius": 0.18, "material": "ice"},
 *   {"shape": "lance", "length": 0.9, "radius": 0.07, "material": "ice", "kind": "glow",
 *    "offset": [0, 0, -0.35]}]}</pre>
 *
 * Part keys: {@code shape} and its size parameters (see {@link Primitives#byName}), {@code material},
 * {@code kind} ({@code cel}, default, or {@code glow}), {@code offset} [x, y, z],
 * {@code rotate} [pitch, yaw, roll] in degrees, {@code scale}, {@code outline} width (0 for none),
 * {@code color} "#RRGGBB" for glow parts, {@code alpha}.
 */
public final class FxModel {
    /** Faces per shape, from the performance budget. */
    public static final int MAX_FACES = 400;

    public enum Kind {
        CEL,
        GLOW
    }

    public record Part(
            FxMesh mesh,
            Material material,
            Kind kind,
            double[] offset,
            double[][] rotation,
            double scale,
            float outline,
            int glowArgb) {}

    private final List<Part> parts;
    private final FxPose scratch = new FxPose();

    public FxModel(List<Part> parts) {
        this.parts = List.copyOf(parts);
        if (faces() > MAX_FACES)
            throw new IllegalArgumentException("Spell shape has " + faces() + " faces, over " + MAX_FACES);
    }

    public List<Part> parts() {
        return parts;
    }

    public int faces() {
        int n = 0;
        for (Part p : parts) n += p.mesh.faceCount();
        return n;
    }

    /** Draws every part relative to {@code pose}. Render thread only. */
    public void draw(FxPose pose, FxTarget target) {
        for (Part part : parts) {
            child(pose, part, scratch);
            if (part.kind == Kind.GLOW) {
                MeshFx.glow(part.mesh, scratch, part.glowArgb, target.glow());
                continue;
            }
            MeshFx.Sink body = part.material.translucent() ? target.translucent() : target.solid();
            MeshFx.body(part.mesh, scratch, part.material, target.light(), body);
            MeshFx.outline(
                    part.mesh, scratch, MeshFx.outlineWidth(part.outline, scratch), Materials.INK, target.ink());
        }
    }

    private static final double[] CHILD = new double[3];

    static void child(FxPose parent, Part part, FxPose out) {
        double[] o = part.offset;
        double[] w = CHILD;
        parent.point((float) o[0], (float) o[1], (float) o[2], w);
        out.origin(w[0], w[1], w[2]);
        double[][] r = part.rotation;
        for (int c = 0; c < 3; c++) {
            double[] axis = c == 0 ? out.x : c == 1 ? out.y : out.z;
            for (int i = 0; i < 3; i++)
                axis[i] = parent.x[i] * r[0][c] + parent.y[i] * r[1][c] + parent.z[i] * r[2][c];
        }
        out.scale(parent.sx * part.scale, parent.sy * part.scale, parent.sz * part.scale);
    }

    /** Rotation matrix for yaw (Y), then pitch (X), then roll (Z), in degrees. */
    static double[][] rotation(double pitch, double yaw, double roll) {
        double p = Math.toRadians(pitch), y = Math.toRadians(yaw), r = Math.toRadians(roll);
        double cp = Math.cos(p), sp = Math.sin(p), cy = Math.cos(y), sy = Math.sin(y);
        double cr = Math.cos(r), sr = Math.sin(r);
        double[][] ry = {{cy, 0, sy}, {0, 1, 0}, {-sy, 0, cy}};
        double[][] rx = {{1, 0, 0}, {0, cp, -sp}, {0, sp, cp}};
        double[][] rz = {{cr, -sr, 0}, {sr, cr, 0}, {0, 0, 1}};
        return mul(mul(ry, rx), rz);
    }

    private static double[][] mul(double[][] a, double[][] b) {
        double[][] c = new double[3][3];
        for (int i = 0; i < 3; i++)
            for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) c[i][j] += a[i][k] * b[k][j];
        return c;
    }

    public static FxModel parse(Reader json) {
        JsonObject root = JsonParser.parseReader(json).getAsJsonObject();
        List<Part> parts = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("parts")) parts.add(part(e.getAsJsonObject()));
        return new FxModel(parts);
    }

    private static Part part(JsonObject o) {
        String shape = o.get("shape").getAsString();
        FxMesh mesh =
                Primitives.byName(
                        shape, (key, fallback) -> o.has(key) ? o.get(key).getAsDouble() : fallback);
        Material mat = Materials.byId(o.has("material") ? o.get("material").getAsString() : "ice");
        if (o.has("alpha")) {
            float a = o.get("alpha").getAsFloat();
            mat = new Material(mat.id(), mat.tile(), mat.lit(), mat.shade(), mat.glow(), a, mat.outline());
        }
        Kind kind = Kind.valueOf((o.has("kind") ? o.get("kind").getAsString() : "cel").toUpperCase(Locale.ROOT));
        double[] offset = vec(o.getAsJsonArray("offset"));
        double[] rot = vec(o.getAsJsonArray("rotate"));
        double scale = o.has("scale") ? o.get("scale").getAsDouble() : 1;
        float outline = o.has("outline") ? o.get("outline").getAsFloat() : mat.outline();
        int glowRgb = o.has("color") ? Integer.parseInt(o.get("color").getAsString().replace("#", ""), 16) : mat.glow();
        float glowAlpha = o.has("alpha") ? o.get("alpha").getAsFloat() : 0.9f;
        return new Part(
                mesh, mat, kind, offset, rotation(rot[0], rot[1], rot[2]), scale, outline,
                Materials.argb(glowAlpha, glowRgb));
    }

    private static double[] vec(JsonArray a) {
        if (a == null) return new double[3];
        return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
    }
}
