package com.arcaneguilds.magic.client.fx;

import java.util.Arrays;

/**
 * An immutable low-poly mesh in local units. Faces are triangles or quads, wound counter-clockwise
 * when seen from outside. Vertices are shared between faces, so the per-vertex smooth normals give
 * the inverted-hull outline a closed shell with no gaps at hard edges.
 *
 * <p>Plain Java on purpose: the geometry, cel tones and outline are unit-tested without a game.
 */
public final class FxMesh {
    final float[] pos;
    final int[][] faces;
    final float[] faceNormal;
    final float[] smooth;
    /** Per vertex: how much further the hull must move so every adjacent face plane moves by 1. */
    final float[] miter;
    final float[][] faceUv;

    private FxMesh(float[] pos, int[][] faces) {
        this.pos = pos;
        this.faces = faces;
        faceNormal = new float[faces.length * 3];
        smooth = new float[pos.length];
        miter = new float[pos.length / 3];
        faceUv = new float[faces.length][];
        recompute();
    }

    public int vertexCount() {
        return pos.length / 3;
    }

    public int faceCount() {
        return faces.length;
    }

    /** Recomputes normals and UVs after the positions changed (used by {@link Plate}). */
    void recompute() {
        Arrays.fill(smooth, 0);
        for (int f = 0; f < faces.length; f++) {
            int[] face = faces[f];
            // Newell's method: robust for quads that are not perfectly planar.
            double nx = 0, ny = 0, nz = 0;
            for (int k = 0; k < face.length; k++) {
                int a = face[k] * 3, b = face[(k + 1) % face.length] * 3;
                nx += (pos[a + 1] - pos[b + 1]) * (pos[a + 2] + pos[b + 2]);
                ny += (pos[a + 2] - pos[b + 2]) * (pos[a] + pos[b]);
                nz += (pos[a] - pos[b]) * (pos[a + 1] + pos[b + 1]);
            }
            double area = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (area > 1e-12) {
                // Area-weighted accumulation into the shared vertices.
                for (int v : face) {
                    smooth[v * 3] += (float) nx;
                    smooth[v * 3 + 1] += (float) ny;
                    smooth[v * 3 + 2] += (float) nz;
                }
                nx /= area;
                ny /= area;
                nz /= area;
            }
            faceNormal[f * 3] = (float) nx;
            faceNormal[f * 3 + 1] = (float) ny;
            faceNormal[f * 3 + 2] = (float) nz;
            faceUv[f] = planarUv(face, nx, ny, nz, faceUv[f]);
        }
        for (int v = 0; v < smooth.length; v += 3) {
            double l =
                    Math.sqrt(
                            smooth[v] * smooth[v]
                                    + smooth[v + 1] * smooth[v + 1]
                                    + smooth[v + 2] * smooth[v + 2]);
            if (l > 1e-12) {
                smooth[v] /= l;
                smooth[v + 1] /= l;
                smooth[v + 2] /= l;
            }
        }
        // Miter: at sharp tips the averaged normal leans away from the side faces, so push further
        // (up to 3x) to keep the outline as thick there as along the sides.
        Arrays.fill(miter, 1f);
        float[] least = new float[miter.length];
        Arrays.fill(least, 1f);
        for (int f = 0; f < faces.length; f++)
            for (int v : faces[f]) {
                float d =
                        smooth[v * 3] * faceNormal[f * 3]
                                + smooth[v * 3 + 1] * faceNormal[f * 3 + 1]
                                + smooth[v * 3 + 2] * faceNormal[f * 3 + 2];
                least[v] = Math.min(least[v], d);
            }
        for (int v = 0; v < miter.length; v++) miter[v] = 1f / Math.max(1f / 3f, least[v]);
    }

    /** Projects a face onto its own plane and stretches it over one texture tile, 0..1. */
    private float[] planarUv(int[] face, double nx, double ny, double nz, float[] out) {
        if (out == null || out.length != face.length * 2) out = new float[face.length * 2];
        int a = face[0] * 3, b = face[1] * 3;
        double tx = pos[b] - pos[a], ty = pos[b + 1] - pos[a + 1], tz = pos[b + 2] - pos[a + 2];
        double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (tl < 1e-9) {
            tx = 1;
            ty = 0;
            tz = 0;
            tl = 1;
        }
        tx /= tl;
        ty /= tl;
        tz /= tl;
        double bx = ny * tz - nz * ty, by = nz * tx - nx * tz, bz = nx * ty - ny * tx;
        double minU = Double.MAX_VALUE, maxU = -Double.MAX_VALUE;
        double minV = Double.MAX_VALUE, maxV = -Double.MAX_VALUE;
        for (int k = 0; k < face.length; k++) {
            int p = face[k] * 3;
            double u = pos[p] * tx + pos[p + 1] * ty + pos[p + 2] * tz;
            double v = pos[p] * bx + pos[p + 1] * by + pos[p + 2] * bz;
            out[k * 2] = (float) u;
            out[k * 2 + 1] = (float) v;
            minU = Math.min(minU, u);
            maxU = Math.max(maxU, u);
            minV = Math.min(minV, v);
            maxV = Math.max(maxV, v);
        }
        double su = Math.max(1e-9, maxU - minU), sv = Math.max(1e-9, maxV - minV);
        for (int k = 0; k < face.length; k++) {
            out[k * 2] = (float) ((out[k * 2] - minU) / su);
            out[k * 2 + 1] = (float) ((out[k * 2 + 1] - minV) / sv);
        }
        return out;
    }

    /** Builds a mesh. Call {@link #group()} between separate solids so each is oriented alone. */
    public static final class Builder {
        private float[] pos = new float[48];
        private int count;
        private int[][] faces = new int[16][];
        private int faceCount;
        private int groupVertex, groupFace;
        private final java.util.List<int[]> groups = new java.util.ArrayList<>();

        public int vertex(double x, double y, double z) {
            if ((count + 1) * 3 > pos.length) pos = Arrays.copyOf(pos, pos.length * 2);
            pos[count * 3] = (float) x;
            pos[count * 3 + 1] = (float) y;
            pos[count * 3 + 2] = (float) z;
            return count++;
        }

        public Builder face(int... v) {
            if (v.length < 3 || v.length > 4)
                throw new IllegalArgumentException("Faces are triangles or quads");
            if (faceCount == faces.length) faces = Arrays.copyOf(faces, faces.length * 2);
            faces[faceCount++] = v.clone();
            return this;
        }

        /** Ends the current solid. Faces of a closed solid are turned to face away from its centre. */
        public Builder group() {
            if (faceCount > groupFace) groups.add(new int[] {groupVertex, count, groupFace, faceCount});
            groupVertex = count;
            groupFace = faceCount;
            return this;
        }

        /** Builds without changing the winding (for open shapes such as plates and petals). */
        public FxMesh buildAsIs() {
            return new FxMesh(Arrays.copyOf(pos, count * 3), Arrays.copyOf(faces, faceCount));
        }

        /** Builds and makes every face of each solid wind outwards from that solid's centroid. */
        public FxMesh build() {
            group();
            for (int[] g : groups) {
                double cx = 0, cy = 0, cz = 0;
                for (int v = g[0]; v < g[1]; v++) {
                    cx += pos[v * 3];
                    cy += pos[v * 3 + 1];
                    cz += pos[v * 3 + 2];
                }
                int n = Math.max(1, g[1] - g[0]);
                cx /= n;
                cy /= n;
                cz /= n;
                for (int f = g[2]; f < g[3]; f++) orient(faces[f], cx, cy, cz);
            }
            return buildAsIs();
        }

        private void orient(int[] face, double cx, double cy, double cz) {
            double fx = 0, fy = 0, fz = 0, nx = 0, ny = 0, nz = 0;
            for (int k = 0; k < face.length; k++) {
                int a = face[k] * 3, b = face[(k + 1) % face.length] * 3;
                fx += pos[a];
                fy += pos[a + 1];
                fz += pos[a + 2];
                nx += (pos[a + 1] - pos[b + 1]) * (pos[a + 2] + pos[b + 2]);
                ny += (pos[a + 2] - pos[b + 2]) * (pos[a] + pos[b]);
                nz += (pos[a] - pos[b]) * (pos[a + 1] + pos[b + 1]);
            }
            fx = fx / face.length - cx;
            fy = fy / face.length - cy;
            fz = fz / face.length - cz;
            if (fx * nx + fy * ny + fz * nz < 0) {
                for (int i = 0, j = face.length - 1; i < j; i++, j--) {
                    int t = face[i];
                    face[i] = face[j];
                    face[j] = t;
                }
            }
        }
    }

    /**
     * A thin two-sided slab between four corners whose positions change every frame (legacy flat
     * quads such as card faces and shield petals). One instance is reused on the render thread.
     */
    public static final class Plate {
        final FxMesh mesh;

        public Plate() {
            var b = new Builder();
            for (int i = 0; i < 8; i++) b.vertex(i & 1, (i >> 1) & 1, i >> 2);
            // 0-3 front corners, 4-7 back corners; winding fixed in set().
            b.face(0, 1, 2, 3).face(7, 6, 5, 4);
            b.face(0, 4, 5, 1).face(1, 5, 6, 2).face(2, 6, 7, 3).face(3, 7, 4, 0);
            mesh = b.buildAsIs();
        }

        /** Corners a-d in order around the plate, given as xyz arrays in local units. */
        public FxMesh set(double[] a, double[] b, double[] c, double[] d, double thickness) {
            double[][] q = {a, b, c, d};
            // Plate normal from the corner order, so the front face winds counter-clockwise.
            double ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
            double vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
            double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
            double l = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-12) {
                nx = 0;
                ny = 0;
                nz = 1;
                l = 1;
            }
            double h = thickness / 2 / l;
            for (int i = 0; i < 4; i++) {
                for (int k = 0; k < 3; k++) {
                    double n = k == 0 ? nx : k == 1 ? ny : nz;
                    mesh.pos[i * 3 + k] = (float) (q[i][k] + n * h);
                    mesh.pos[(i + 4) * 3 + k] = (float) (q[i][k] - n * h);
                }
            }
            mesh.recompute();
            return mesh;
        }
    }
}
