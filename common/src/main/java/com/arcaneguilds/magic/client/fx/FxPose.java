package com.arcaneguilds.magic.client.fx;

/**
 * Where one mesh instance sits: an origin relative to the camera, three unit axes and a scale per
 * axis. Mutable and reused so drawing allocates nothing per frame. A mirrored basis is allowed; the
 * emitter flips the winding to match, so back-face culling still keeps the outside.
 */
public final class FxPose {
    double ox, oy, oz;
    final double[] x = {1, 0, 0}, y = {0, 1, 0}, z = {0, 0, 1};
    double sx = 1, sy = 1, sz = 1;

    public FxPose origin(double ox, double oy, double oz) {
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        return this;
    }

    public FxPose axes(double[] right, double[] up, double[] forward) {
        System.arraycopy(right, 0, x, 0, 3);
        System.arraycopy(up, 0, y, 0, 3);
        System.arraycopy(forward, 0, z, 0, 3);
        return this;
    }

    public FxPose scale(double sx, double sy, double sz) {
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        return this;
    }

    public FxPose scale(double s) {
        return scale(s, s, s);
    }

    /**
     * Aims local +Z along {@code dir} with local +Y as close to world up as possible (right-handed).
     */
    public FxPose aim(double dx, double dy, double dz) {
        double l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-9) {
            dx = 0;
            dy = 0;
            dz = 1;
            l = 1;
        }
        z[0] = dx / l;
        z[1] = dy / l;
        z[2] = dz / l;
        // right = up x forward; fall back to +X when looking straight up or down.
        double rx = z[2], ry = 0, rz = -z[0];
        double rl = Math.sqrt(rx * rx + rz * rz);
        if (rl < 1e-6) {
            rx = 1;
            rz = 0;
            rl = 1;
        }
        x[0] = rx / rl;
        x[1] = ry;
        x[2] = rz / rl;
        y[0] = z[1] * x[2] - z[2] * x[1];
        y[1] = z[2] * x[0] - z[0] * x[2];
        y[2] = z[0] * x[1] - z[1] * x[0];
        return this;
    }

    /** Rolls the basis about its forward axis. */
    public FxPose roll(double radians) {
        double c = Math.cos(radians), s = Math.sin(radians);
        for (int i = 0; i < 3; i++) {
            double a = x[i], b = y[i];
            x[i] = a * c + b * s;
            y[i] = b * c - a * s;
        }
        return this;
    }

    public double distance() {
        return Math.sqrt(ox * ox + oy * oy + oz * oz);
    }

    boolean mirrored() {
        double det =
                x[0] * (y[1] * z[2] - y[2] * z[1])
                        - x[1] * (y[0] * z[2] - y[2] * z[0])
                        + x[2] * (y[0] * z[1] - y[1] * z[0]);
        return det * sx * sy * sz < 0;
    }

    /** Local point to camera-relative world space. */
    void point(float px, float py, float pz, double[] out) {
        double a = px * sx, b = py * sy, c = pz * sz;
        out[0] = ox + x[0] * a + y[0] * b + z[0] * c;
        out[1] = oy + x[1] * a + y[1] * b + z[1] * c;
        out[2] = oz + x[2] * a + y[2] * b + z[2] * c;
    }

    /** Local normal to world space (inverse transpose), normalised. */
    void normal(float nx, float ny, float nz, double[] out) {
        double a = nx / sx, b = ny / sy, c = nz / sz;
        double wx = x[0] * a + y[0] * b + z[0] * c;
        double wy = x[1] * a + y[1] * b + z[1] * c;
        double wz = x[2] * a + y[2] * b + z[2] * c;
        double l = Math.sqrt(wx * wx + wy * wy + wz * wz);
        if (l < 1e-12) l = 1;
        out[0] = wx / l;
        out[1] = wy / l;
        out[2] = wz / l;
    }
}
