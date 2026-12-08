package com.arcaneguilds.magic.client.fx;

/**
 * L6 hero slice: the three moves rebuilt to final quality, one per kind of move. Ice-Make: Shield
 * (defensive) is a floating ice wall that forms, bobs, shimmers, cracks after a hit and
 * shatters; Purple Rain (single target) is a stream of violet fireballs with gold cores and
 * flickering flame tongues; Soul Extinctor (beam and blast) is a black orb with a violet rim, a
 * black-cored beam and a dome blast. Pure geometry: positions are relative to the camera.
 */
public final class HeroShapes {
    private HeroShapes() {}

    private static final FxPose POSE = new FxPose();

    /** Ease-out-back from 0 to 1 over {@code ticks}: the snap of a shape forming. */
    public static double snap(double age, double ticks) {
        double u = Math.clamp(age / ticks, 0, 1) - 1;
        return 1 + 2.7 * u * u * u + 1.7 * u * u;
    }

    // ---- Ice-Make: Shield ----

    /** Shield ink cracks: dark, thin. */
    public static final int CRACK = 0xFF1B2E44;
    /** Crystals along the wall's top and bottom edges. */
    public static final int EDGE_CRYSTALS = 8;
    /** Vertical facets the pane is cut into. */
    public static final int FACETS = 5;

    // A fixed pseudo-random number in [0, 1) for (index, salt): the wall looks the same every frame.
    private static double hash(int i, int salt) {
        long h = (i * 31L + salt) * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return ((h >>> 11) & 0xFFFFF) / (double) 0x100000;
    }

    /**
     * The floating ice wall in the plane spanned by {@code right} and {@code up}, facing {@code fwd}:
     * {@code 2 * halfWidth} wide and {@code 2 * halfHeight} tall around the origin. A thick clear pane
     * with facet lines, jagged crystals along the top and icicles hanging from the bottom, bobbing
     * gently in the air. {@code age} in ticks since it formed; {@code cracks} = hits taken. A shimmer
     * sweeps across every 12 ticks.
     */
    public static void iceWall(FxTarget out, double ox, double oy, double oz, double[] right, double[] up,
                               double[] fwd, double halfWidth, double halfHeight, double age, int cracks, int light) {
        double open = snap(age, 4);
        if (open <= 0.01) return;
        Materials.Material mat = Materials.ICE_GLASS;
        double bob = .05 * Math.sin(age * .22);
        ox += up[0] * bob;
        oy += up[1] * bob;
        oz += up[2] * bob;
        double hw = halfWidth * (.35 + .65 * open), hh = halfHeight * open;
        // The pane: clear ice cut into vertical facets, each turned a little so the cel light gives
        // alternating tones, with ink lines between them.
        FxMesh slab = Primitives.slab(1, 1, 1);
        double fw = hw * 2 / FACETS;
        for (int i = 0; i < FACETS; i++) {
            double rnd = hash(i, 1);
            double yaw = (i % 2 == 0 ? .24 : -.2) + (rnd - .5) * .1;
            double c = Math.cos(yaw), sn = Math.sin(yaw);
            for (int k = 0; k < 3; k++) {
                ER[k] = right[k] * c + fwd[k] * sn;
                EF[k] = fwd[k] * c - right[k] * sn;
            }
            double x = -hw + fw * (i + .5), h = hh * 2 * (.94 + .1 * hash(i, 2)), dy = (hash(i, 3) - .5) * .08;
            POSE.origin(ox + right[0] * x + up[0] * dy, oy + right[1] * x + up[1] * dy,
                    oz + right[2] * x + up[2] * dy).axes(ER, up, EF).scale(fw * 1.06, h, .16);
            MeshFx.body(slab, POSE, mat.tile(), Materials.argb(.6f, i % 2 == 0 ? 0xB4F0FF : 0x8FE0F5),
                    Materials.argb(.7f, mat.shade()), light, out.translucent());
            MeshFx.outline(slab, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
        }
        double front = .11;
        // Shimmer: a bright band sliding across the face.
        double sweep = ((age % 12) / 12) * 2.6 - 1.3;
        if (Math.abs(sweep) < 1) {
            double sx = sweep * hw;
            line(out, ox, oy, oz, right, up, fwd, sx - .2 * hw, -hh * .95, sx + .2 * hw, hh * .95, front + .02,
                    .22 * hw, 0xE7FAFF, out.glow(), (float) (.3 * (1 - Math.abs(sweep))));
        }
        // Crystals: tall jagged points leaning every way along the top, icicles hanging below and
        // one jutting out from each side.
        FxMesh spike = Primitives.crystal(1, .5, 6);
        for (int i = 0; i < EDGE_CRYSTALS; i++) {
            double x = (-1 + (i + .2 + .6 * hash(i, 4)) * 2.0 / EDGE_CRYSTALS) * hw;
            double r = hash(i, 5);
            double top = (.3 + .65 * r) * open * Math.min(1, hh + .2);
            double w = .2 + .18 * hash(i, 6);
            double lean = (hash(i, 7) - .5) * .7 + x / Math.max(hw, .1) * .25;
            edge(out, mat, spike, ox, oy, oz, right, up, fwd, x, hh * .9, 1, lean, w, top, light);
            double drip = (.15 + .35 * hash(i, 8)) * open;
            if (hash(i, 9) > .25)
                edge(out, mat, spike, ox, oy, oz, right, up, fwd, x * .95, -hh * .9, -1, (hash(i, 10) - .5) * .2,
                        w * .7, drip, light);
        }
        for (int side = -1; side <= 1; side += 2)
            edge(out, mat, spike, ox, oy, oz, right, up, fwd, side * hw * .92, hh * (.2 + .3 * hash(side + 5, 11)),
                    1, side * (1.05 + .2 * hash(side + 5, 12)), .26, .45 * open, light);
        if (cracks > 0) {
            for (int c = 0; c < Math.min(cracks, 4) * 2; c++) crack(out, ox, oy, oz, right, up, fwd, hw, hh, c);
        }
    }

    private static final double[] EU = new double[3], EF = new double[3], ER = new double[3];

    // One crystal standing on (dir = 1) or hanging from (dir = -1) the pane edge at x along right.
    private static void edge(FxTarget out, Materials.Material mat, FxMesh spike, double ox, double oy, double oz,
                             double[] right, double[] up, double[] fwd, double x, double y, int dir, double lean,
                             double w, double len, int light) {
        if (len < .02) return;
        double c = Math.cos(lean), sn = Math.sin(lean);
        for (int k = 0; k < 3; k++) {
            EF[k] = (up[k] * c + right[k] * sn) * dir; // crystal axis (+Z of the mesh), leaning in the plane
            EU[k] = fwd[k];
            ER[k] = (right[k] * c - up[k] * sn) * dir;
        }
        POSE.origin(ox + right[0] * x + up[0] * y, oy + right[1] * x + up[1] * y, oz + right[2] * x + up[2] * y)
                .axes(ER, EU, EF).scale(w, w * .6, len);
        int lit = Materials.argb(mat.alpha(), dir > 0 ? 0x9FE6FA : mat.lit());
        MeshFx.body(spike, POSE, mat.tile(), lit, Materials.argb(mat.alpha(), mat.shade()), light, out.translucent());
        MeshFx.outline(spike, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
    }

    private static final double[] LA = new double[3], LB = new double[3];

    // A straight band on the pane face from (x0, y0) to (x1, y1), in the wall's own plane.
    private static void line(FxTarget out, double ox, double oy, double oz, double[] right, double[] up,
                             double[] fwd, double x0, double y0, double x1, double y1, double front, double width,
                             int rgb, MeshFx.Sink sink, float alpha) {
        for (int k = 0; k < 3; k++) {
            LA[k] = right[k] * x0 + up[k] * y0 + fwd[k] * front;
            LB[k] = right[k] * x1 + up[k] * y1 + fwd[k] * front;
        }
        Trails.beam(ox + LA[0], oy + LA[1], oz + LA[2], ox + LB[0], oy + LB[1], oz + LB[2], width,
                (Math.round(alpha * 255) << 24) | rgb, sink);
    }

    // A jagged dark crack running out from a point on the face; same crack for the same index.
    private static void crack(FxTarget out, double ox, double oy, double oz, double[] right, double[] up,
                              double[] fwd, double hw, double hh, int index) {
        long h = (index + 1) * 0x9E3779B97F4A7C15L;
        h ^= h >>> 29;
        double x = (((h >>> 8) % 1000) / 1000.0 - .5) * hw * 1.2, y = (((h >>> 20) % 1000) / 1000.0 - .5) * hh;
        double angle = ((h >>> 32) % 628) / 100.0;
        for (int seg = 0; seg < 5; seg++) {
            h ^= h << 13;
            h ^= h >>> 7;
            h ^= h << 17;
            angle += (((h >>> 40) % 100) / 100.0 - .5) * 1.1;
            double step = .28, nx = Math.clamp(x + Math.cos(angle) * step, -hw, hw),
                    ny = Math.clamp(y + Math.sin(angle) * step, -hh, hh);
            line(out, ox, oy, oz, right, up, fwd, x, y, nx, ny, .105, .035, CRACK & 0xFFFFFF, out.translucent(), 1);
            x = nx;
            y = ny;
        }
    }

    // ---- Purple Rain ----

    /**
     * The volley rains down: each bolt leaves the hand, climbs and dives onto its target along a
     * parabola. {@code lag} in [0, 0.25) holds a bolt back a little so the five read as separate
     * shots; every bolt still lands by the end of the strike. Returns s, the bolt's own progress.
     */
    public static double rainProgress(double u, double lag) {
        return Math.clamp((u - lag) / (1 - lag), 0, 1);
    }

    /** Arc height for a bolt flying {@code len} blocks; {@code vary} in [0, 1) per bolt. */
    public static double rainLift(double len, double vary) {
        return Math.min(2.4, .2 * len + .4) * (.6 + .8 * vary);
    }

    /** Sideways splay at the middle of the flight, in blocks; {@code vary} in [0, 1) per bolt. */
    public static double rainSplay(double len, double vary) {
        return Math.min(1.1, .1 * len + .2) * (vary * 2 - 1);
    }

    /** The point at progress {@code s} from a to b, {@code lift} above the chord at the middle; and its unit heading. */
    public static void rainArc(double ax, double ay, double az, double bx, double by, double bz, double lift, double s,
                               double[] pos, double[] dir) {
        rainArc(ax, ay, az, bx, by, bz, lift, 0, s, pos, dir);
    }

    /**
     * As above, also bowing {@code splay} blocks sideways at the middle, so a volley fans out like a
     * shower and closes back onto its targets.
     */
    public static void rainArc(double ax, double ay, double az, double bx, double by, double bz, double lift,
                               double splay, double s, double[] pos, double[] dir) {
        double h = 4 * s * (1 - s), dh = 4 * (1 - 2 * s);
        // Horizontal side axis of the chord.
        double cx = bz - az, cz = -(bx - ax), cl = Math.sqrt(cx * cx + cz * cz);
        if (cl < 1e-9) {
            cx = 1;
            cz = 0;
            cl = 1;
        }
        cx /= cl;
        cz /= cl;
        pos[0] = ax + (bx - ax) * s + cx * splay * h;
        pos[1] = ay + (by - ay) * s + lift * h;
        pos[2] = az + (bz - az) * s + cz * splay * h;
        if (dir == null) return;
        double dx = bx - ax + cx * splay * dh, dy = by - ay + lift * dh, dz = bz - az + cz * splay * dh,
                l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-9) {
            dir[0] = 0;
            dir[1] = 0;
            dir[2] = 1;
            return;
        }
        dir[0] = dx / l;
        dir[1] = dy / l;
        dir[2] = dz / l;
    }

    private static final double[] RAIN_TRAIL = new double[Trails.TRAIL_POINTS * 3], RP = new double[3];

    /**
     * A whole Purple Rain bolt at progress {@code s} along its arc: the fireball plus a violet flame
     * ribbon and a thin gold core ribbon that follow the curve behind it.
     */
    public static void rainBolt(FxTarget out, double ax, double ay, double az, double bx, double by, double bz,
                                double lift, double splay, double s, double age, long seed, int light) {
        rainBolt(out, ax, ay, az, bx, by, bz, lift, splay, s, age, seed, light, 0xB04BFF);
    }

    public static void rainBolt(FxTarget out, double ax, double ay, double az, double bx, double by, double bz,
                                double lift, double splay, double s, double age, long seed, int light, int tintRgb) {
        if (s <= 0 || s >= 1) return;
        double len = Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az)) + lift;
        double back = Math.min(s, 2.2 / Math.max(len, .5));
        int n = Trails.TRAIL_POINTS;
        for (int i = 0; i < n; i++) {
            rainArc(ax, ay, az, bx, by, bz, lift, splay, s - back * i / (n - 1), RP, null);
            RAIN_TRAIL[i * 3] = RP[0];
            RAIN_TRAIL[i * 3 + 1] = RP[1];
            RAIN_TRAIL[i * 3 + 2] = RP[2];
        }
        Trails.ribbon(RAIN_TRAIL, n, .42, tintRgb, .85f, out.glow());
        Trails.ribbon(RAIN_TRAIL, n, .12, 0xFFD087, .95f, out.glow());
        rainArc(ax, ay, az, bx, by, bz, lift, splay, s, RP, BOLT_DIR);
        purpleBolt(out, RP[0], RP[1], RP[2], BOLT_DIR, age, seed, light, tintRgb);
    }

    private static final double[] BOLT_DIR = new double[3];

    public static void purpleBolt(FxTarget out, double hx, double hy, double hz, double[] dir, double age, long seed,
                                  int light) {
        purpleBolt(out, hx, hy, hz, dir, age, seed, light, 0xB04BFF);
    }

    /**
     * One flame bolt, stretched along unit {@code dir}: an outlined cel body with a white-hot
     * centre in a gold core, and five flickering flame tongues streaming back.
     */
    public static void purpleBolt(FxTarget out, double hx, double hy, double hz, double[] dir, double age, long seed,
                                  int light, int tintRgb) {
        boolean custom = tintRgb != 0xB04BFF;
        Materials.Material mat = custom
                ? Materials.PURPLE_FLAME.tinted(0xFF000000 | tintRgb)
                : Materials.PURPLE_FLAME;
        int rim = custom ? tintRgb : 0xC77BFF;
        int mid = custom ? tintRgb : 0xDC77F0;
        FxMesh ball = Primitives.sphere(1, 1);
        double pulse = 1 + .08 * Math.sin(age * 2.3 + seed);
        POSE.origin(hx, hy, hz).aim(dir[0], dir[1], dir[2]).scale(.26 * pulse, .26 * pulse, .32 * pulse);
        MeshFx.body(ball, POSE, mat, light, out.solid());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(mat.outline(), POSE), Materials.INK, out.ink());
        POSE.origin(hx + dir[0] * .06, hy + dir[1] * .06, hz + dir[2] * .06).scale(.16);
        MeshFx.glow(ball, POSE, Materials.argb(1, 0xFFD087), out.glow());
        POSE.scale(.08);
        MeshFx.glow(ball, POSE, Materials.argb(1, 0xFFFBEA), out.glow());
        POSE.origin(hx, hy, hz).scale(.42 * pulse);
        MeshFx.glow(ball, POSE, Materials.argb(.14f, rim), out.glow());
        FxMesh tongue = Primitives.lance(1, .5, 5, .25);
        for (int i = 0; i < 5; i++) {
            double a = seed * .7 + i * 1.26 + age * .9;
            double len = (i % 2 == 0 ? .8 : .55) + .22 * Math.sin(age * 3.1 + i * 1.7 + seed);
            double r = i % 2 == 0 ? .11 : .15;
            double ox = Math.cos(a) * r, oy = Math.sin(a) * r;
            POSE.origin(hx, hy, hz).aim(-dir[0], -dir[1], -dir[2]).roll(a);
            double px = POSE.x[0] * ox + POSE.y[0] * oy, py = POSE.x[1] * ox + POSE.y[1] * oy,
                    pz = POSE.x[2] * ox + POSE.y[2] * oy;
            double w = i % 2 == 0 ? .2 : .14;
            POSE.origin(hx + px, hy + py, hz + pz).scale(w, w, len);
            int lit = i == 0 ? 0xFFD087 : i % 2 == 0 ? mid : mat.lit();
            MeshFx.body(tongue, POSE, mat.tile(), Materials.argb(1, lit), Materials.argb(1, mat.shade()), light,
                    out.solid());
            MeshFx.outline(tongue, POSE, MeshFx.outlineWidth(mat.outline() * .8f, POSE), Materials.INK, out.ink());
        }
    }

    // ---- Soul Extinctor ----

    public static final int DEMON_CORE = 0xFF1A0E24, DEMON_CORE_SHADE = 0xFF0B0610, DEMON_RIM = 0xC77BFF;

    /** The black orb with a violet rim growing between the hands; {@code radius} in blocks. */
    public static void demonOrb(FxTarget out, double cx, double cy, double cz, double radius, double age, int light) {
        if (radius <= 0.01) return;
        FxMesh ball = Primitives.sphere(1, 2);
        POSE.origin(cx, cy, cz).aim(0, 0, 1).roll(age * .2).scale(radius);
        MeshFx.body(ball, POSE, Materials.Tile.DEMON, DEMON_CORE, DEMON_CORE_SHADE, light, out.solid());
        MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.03f, POSE), Materials.INK, out.ink());
        double flicker = .55 + .15 * Math.sin(age * 1.9);
        POSE.scale(radius * 1.28);
        MeshFx.glow(ball, POSE, Materials.argb((float) flicker, DEMON_RIM), out.glow());
        POSE.scale(radius * 1.6);
        MeshFx.glow(ball, POSE, Materials.argb((float) (flicker * .3), 0x9046BC), out.glow());
    }

    private static final double[] DIR = new double[3];

    /** The beam: a black cel core rod inside violet glow layers, thinning as it ends. */
    public static void demonBeam(FxTarget out, double ax, double ay, double az, double bx, double by, double bz,
                                 double age, double life, int light) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < .05) return;
        double fade = Math.clamp(1 - age / life, 0, 1);
        double w = .22 * (.4 + .6 * fade);
        DIR[0] = dx / len;
        DIR[1] = dy / len;
        DIR[2] = dz / len;
        POSE.origin(ax, ay, az).aim(DIR[0], DIR[1], DIR[2]).scale(w * .5, w * .5, len);
        FxMesh rod = Primitives.prism(6, 1);
        MeshFx.body(rod, POSE, Materials.Tile.DEMON, DEMON_CORE, DEMON_CORE_SHADE, light, out.solid());
        MeshFx.outline(rod, POSE, MeshFx.outlineWidth(.02f, POSE), Materials.INK, out.ink());
        Trails.layeredBeam(ax, ay, az, bx, by, bz, w, DEMON_RIM, 0x9046BC, false, 0,
                Math.max(2, (int) Math.min(16, len * 2)), out.glow());
    }

    public static final int DOME_TICKS = 16;

    /**
     * The dome blast at the beam's end: a dark core inside a smoky violet shell with a bright violet
     * rim and an ink line. The shell is translucent and writes depth, so nothing additive washes
     * it out to white against a day sky; it swells, holds, then collapses into the core.
     */
    public static void dome(FxTarget out, double cx, double cy, double cz, double maxRadius, double age, int light) {
        if (age < 0 || age >= DOME_TICKS) return;
        double grow = 1 - Math.pow(1 - Math.min(1, age / 6), 3);
        double collapse = age < 11 ? 1 : Math.max(0, 1 - (age - 11) / 5);
        double shell = maxRadius * grow * (.25 + .75 * collapse);
        double core = maxRadius * .5 * Math.min(1, age / 3) * (age < 9 ? 1 : Math.max(0, 1 - (age - 9) / 7));
        FxMesh ball = Primitives.sphere(1, 2);
        if (core > .02) {
            POSE.origin(cx, cy, cz).aim(0, 0, 1).roll(age * .15).scale(core, core * .85, core);
            MeshFx.body(ball, POSE, Materials.Tile.DEMON, DEMON_CORE, DEMON_CORE_SHADE, light, out.solid());
            MeshFx.outline(ball, POSE, MeshFx.outlineWidth(.035f, POSE), Materials.INK, out.ink());
        }
        if (shell < .05) return;
        float a = (float) (.62 * collapse + .2);
        POSE.origin(cx, cy, cz).aim(0, 0, 1).scale(shell, shell * .8, shell);
        MeshFx.body(ball, POSE, Materials.Tile.WHITE, Materials.argb(a * .75f, 0x7A35B0),
                Materials.argb(a, 0x25093A), MeshFx.FULL_BRIGHT, out.translucent());
        float rim = MeshFx.outlineWidth(.07f, POSE);
        MeshFx.outline(ball, POSE, rim, 0xFF000000 | DEMON_RIM, out.ink());
        MeshFx.outline(ball, POSE, rim + MeshFx.outlineWidth(.045f, POSE), Materials.INK, out.ink());
    }
}
