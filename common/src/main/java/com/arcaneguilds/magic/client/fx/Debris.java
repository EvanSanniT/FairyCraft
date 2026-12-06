package com.arcaneguilds.magic.client.fx;

/**
 * Chunky debris from heavy hits: small outlined cel crystals in the move's material that fly out,
 * tumble, bounce once or twice on the ground and shrink away. A fixed pool of {@link #CAP}; when it
 * is full the oldest chunk is reused. Client only, never collides with anything but its ground height.
 */
public final class Debris {
    public static final int CAP = 48;
    private static final double GRAVITY = .045, DRAG = .96, BOUNCE = .35;

    private final int cap;
    private final double[] x, y, z, px, py, pz, vx, vy, vz, floor, spin, angle, ax, ay, az, size;
    private final int[] age, life;
    private final Materials.Material[] material;
    private int count, next;
    private long seed = 0x2545F4914F6CDD1DL;

    public Debris() {
        this(CAP);
    }

    public Debris(int cap) {
        this.cap = cap;
        x = new double[cap];
        y = new double[cap];
        z = new double[cap];
        px = new double[cap];
        py = new double[cap];
        pz = new double[cap];
        vx = new double[cap];
        vy = new double[cap];
        vz = new double[cap];
        floor = new double[cap];
        spin = new double[cap];
        angle = new double[cap];
        ax = new double[cap];
        ay = new double[cap];
        az = new double[cap];
        size = new double[cap];
        age = new int[cap];
        life = new int[cap];
        material = new Materials.Material[cap];
    }

    private double rnd() {
        seed ^= seed << 13;
        seed ^= seed >>> 7;
        seed ^= seed << 17;
        return (seed >>> 11) * 0x1.0p-53;
    }

    public int live() {
        return count;
    }

    public void clear() {
        count = 0;
        next = 0;
    }

    /** Throws {@code n} chunks up and out from {@code (ox, oy, oz)}; they land at {@code ground}. */
    public void burst(Materials.Material mat, int n, double ox, double oy, double oz, double ground, double strength) {
        for (int k = 0; k < n; k++) {
            int i = count < cap ? count++ : next;
            next = (i + 1) % cap;
            double a = rnd() * Math.PI * 2, out = (.08 + rnd() * .1) * strength;
            x[i] = px[i] = ox;
            y[i] = py[i] = oy;
            z[i] = pz[i] = oz;
            vx[i] = Math.cos(a) * out;
            vz[i] = Math.sin(a) * out;
            vy[i] = (.18 + rnd() * .2) * strength;
            floor[i] = ground;
            spin[i] = (rnd() - .5) * .9;
            angle[i] = rnd() * Math.PI * 2;
            double bx = rnd() - .5, by = rnd() - .5, bz = rnd() - .5, bl = Math.sqrt(bx * bx + by * by + bz * bz) + 1e-9;
            ax[i] = bx / bl;
            ay[i] = by / bl;
            az[i] = bz / bl;
            size[i] = .12 + rnd() * .12;
            age[i] = 0;
            life[i] = 22 + (int) (rnd() * 12);
            material[i] = mat;
        }
    }

    public void tick() {
        for (int i = 0; i < count; ) {
            if (++age[i] >= life[i]) {
                count--;
                copy(count, i);
                if (next > count) next = 0;
                continue;
            }
            px[i] = x[i];
            py[i] = y[i];
            pz[i] = z[i];
            vy[i] -= GRAVITY;
            vx[i] *= DRAG;
            vz[i] *= DRAG;
            x[i] += vx[i];
            y[i] += vy[i];
            z[i] += vz[i];
            double bottom = floor[i] + size[i] * .4;
            if (y[i] < bottom) {
                y[i] = bottom;
                vy[i] = Math.abs(vy[i]) > .06 ? -vy[i] * BOUNCE : 0;
                vx[i] *= .6;
                vz[i] *= .6;
                spin[i] *= .5;
            }
            angle[i] += spin[i];
            i++;
        }
    }

    private void copy(int from, int to) {
        x[to] = x[from];
        y[to] = y[from];
        z[to] = z[from];
        px[to] = px[from];
        py[to] = py[from];
        pz[to] = pz[from];
        vx[to] = vx[from];
        vy[to] = vy[from];
        vz[to] = vz[from];
        floor[to] = floor[from];
        spin[to] = spin[from];
        angle[to] = angle[from];
        ax[to] = ax[from];
        ay[to] = ay[from];
        az[to] = az[from];
        size[to] = size[from];
        age[to] = age[from];
        life[to] = life[from];
        material[to] = material[from];
    }

    /** Lowest point any chunk has reached (for tests). */
    public double lowest() {
        double m = Double.MAX_VALUE;
        for (int i = 0; i < count; i++) m = Math.min(m, y[i] - size[i] * .4 - floor[i]);
        return m;
    }

    private final FxPose pose = new FxPose();
    private final double[] r = new double[3], u = new double[3], f = new double[3];

    /** Draws every chunk as an outlined cel crystal into {@code target}. */
    public void draw(double cx, double cy, double cz, float partial, java.util.function.IntUnaryOperator light, FxTarget target) {
        FxMesh mesh = Primitives.crystal(1, .55, 5);
        for (int i = 0; i < count; i++) {
            double t = (age[i] + partial) / life[i];
            double s = size[i] * (t < .7 ? 1 : Math.max(0, 1 - (t - .7) / .3));
            if (s <= .01) continue;
            double wx = px[i] + (x[i] - px[i]) * partial, wy = py[i] + (y[i] - py[i]) * partial,
                    wz = pz[i] + (z[i] - pz[i]) * partial;
            rotate(ax[i], ay[i], az[i], angle[i] + spin[i] * partial);
            // The crystal's base is at local z=0: shift back half its length so it spins about its middle.
            pose.origin(wx - cx - f[0] * s * .5, wy - cy - f[1] * s * .5, wz - cz - f[2] * s * .5).axes(r, u, f).scale(s);
            Materials.Material m = material[i];
            MeshFx.body(mesh, pose, m, light.applyAsInt(i), m.translucent() ? target.translucent() : target.solid());
            MeshFx.outline(mesh, pose, MeshFx.outlineWidth(m.outline() * .8f, pose), Materials.INK, target.ink());
        }
    }

    /** Builds an orthonormal basis rotated by {@code a} about the unit axis {@code (kx, ky, kz)}. */
    private void rotate(double kx, double ky, double kz, double a) {
        double c = Math.cos(a), s = Math.sin(a), t = 1 - c;
        r[0] = t * kx * kx + c;
        r[1] = t * kx * ky + s * kz;
        r[2] = t * kx * kz - s * ky;
        u[0] = t * kx * ky - s * kz;
        u[1] = t * ky * ky + c;
        u[2] = t * ky * kz + s * kx;
        f[0] = t * kx * kz + s * ky;
        f[1] = t * ky * kz - s * kx;
        f[2] = t * kz * kz + c;
    }

    public double x(int i) { return x[i]; }
    public double y(int i) { return y[i]; }
    public double z(int i) { return z[i]; }
}
