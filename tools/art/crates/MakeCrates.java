import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;
import javax.imageio.ImageIO;

/**
 * Makes every crate, its podium, key and fragment: the 3D models (read by VoxelModel.java, in the format of tools/art/voxel/voxkit.py),
 * their textures, and the item pictures. The shapes are those of docs/crates/preview.html. All art is made here by code.
 *
 *   java tools/art/crates/MakeCrates.java [sheet.png]
 *
 * Shapes are written as in the preview: 16 units to a block, y up, the front towards +z, a box by the centre of its foot.
 *
 * Then run python3 tools/art/settle.py, so that no two faces of a model flicker through each other.
 */
public class MakeCrates {
    static final Path ASSETS = Path.of("common/src/main/resources/assets/arcaneguilds");
    static final String INK = "#1c1626";
    static final int D = 2;                                              // texels per unit

    // ---------------------------------------------------------------- the kit

    static final class Look {
        String pat = "";
        List<int[]> pAll = List.of(), pFront = List.of(), pBack = List.of(), pSide = List.of(), pTop = List.of();
        List<String> cAll = List.of(), cFront = List.of(), cBack = List.of(), cSide = List.of(), cTop = List.of();
        double[] r;
        boolean glow, mid, noink;

        Look r(double x, double y, double z) { r = new double[]{x, y, z}; return this; }
        Look glow() { glow = true; return this; }
        Look mid() { mid = true; return this; }
        Look noink() { noink = true; return this; }
        Look pat(String p) { pat = p; return this; }
        Look all(Paint p) { pAll = p.at; cAll = p.c; return this; }
        Look front(Paint p) { pFront = p.at; cFront = p.c; return this; }
        Look back(Paint p) { pBack = p.at; cBack = p.c; return this; }
        Look top(Paint p) { pTop = p.at; cTop = p.c; return this; }
        Look side(Paint p) { pSide = p.at; cSide = p.c; return this; }
    }

    /** Rectangles painted on a face, in texels from its top left. */
    static final class Paint {
        final List<int[]> at = new ArrayList<>();
        final List<String> c = new ArrayList<>();
        Paint a(int x, int y, int w, int h, String colour) { at.add(new int[]{x, y, w, h}); c.add(colour); return this; }
    }

    static Look o() { return new Look(); }
    static Paint p() { return new Paint(); }

    static final class Box {
        double x, y, z, w, h, d;
        String colour;
        Look look;
        int u, v;
    }

    static final class Bone {
        String name;
        Bone parent;
        double[] at;
        double[][] rot;
        /** {@code lined}: glows and still gets its ink line. */
        boolean glow, lined;
        final List<Box> boxes = new ArrayList<>();
        Model model;

        Bone bone(String name, double x, double y, double z) { return bone(name, x, y, z, null); }

        Bone bone(String name, double x, double y, double z, double[] r) {
            var b = new Bone();
            b.name = name;
            b.parent = this;
            b.at = new double[]{x, y, z};
            b.rot = euler(r);
            b.model = model;
            model.bones.add(b);
            return b;
        }

        Bone box(double x, double y, double z, double w, double h, double d, String c) { return box(x, y, z, w, h, d, c, o()); }

        /** Returns the bone the box hangs on: one of its own when it is turned or glows. */
        Bone box(double x, double y, double z, double w, double h, double d, String c, Look l) {
            if (l.r != null || l.glow && !glow) {
                var b = bone(name + "_" + ++model.n, x, y, z, l.r);
                b.glow = l.glow;
                b.add(0, 0, 0, w, h, d, c, l);
                return b;
            }
            add(x, y, z, w, h, d, c, l);
            return this;
        }

        private void add(double x, double y, double z, double w, double h, double d, String c, Look l) {
            var b = new Box();
            b.w = half(w);
            b.h = half(h);
            b.d = half(d);
            b.x = x - b.w / 2;
            b.y = l.mid ? y - b.h / 2 : y;
            b.z = z - b.d / 2;
            b.colour = c;
            b.look = l;
            boxes.add(b);
        }
    }

    static double half(double v) { return Math.max(.5, Math.round(v * 2) / 2.0); }

    static double[][] euler(double[] r) {
        if (r == null) return null;
        double a = Math.cos(r[0]), b = Math.sin(r[0]), c = Math.cos(r[1]), d = Math.sin(r[1]), e = Math.cos(r[2]), f = Math.sin(r[2]);
        return mul(mul(new double[][]{{1, 0, 0}, {0, a, -b}, {0, b, a}}, new double[][]{{c, 0, d}, {0, 1, 0}, {-d, 0, c}}),
                new double[][]{{e, -f, 0}, {f, e, 0}, {0, 0, 1}});
    }

    static double[][] mul(double[][] a, double[][] b) {
        var m = new double[3][3];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) for (int k = 0; k < 3; k++) m[i][j] += a[i][k] * b[k][j];
        return m;
    }

    static double[] mul(double[][] m, double[] v) {
        if (m == null) return v;
        var o = new double[3];
        for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) o[i] += m[i][k] * v[k];
        return o;
    }

    static final class Model {
        final String name;
        final List<Bone> bones = new ArrayList<>();
        final Bone root = new Bone();
        String folder = "crate";
        int n, size;
        BufferedImage img;

        Model(String name) {
            this.name = name;
            root.name = "body";
            root.at = new double[3];
            root.model = this;
            bones.add(root);
        }

        /** Faces as {u, v, w, h} in texels: top, bottom, right, front, left, back (as the game reads them). */
        static int[][] faces(Box b) {
            int w = (int) (b.w * D), h = (int) (b.h * D), d = (int) (b.d * D), u = b.u * D, v = b.v * D;
            return new int[][]{{u + d, v, w, d}, {u + d + w, v, w, d}, {u, v + d, d, h}, {u + d, v + d, w, h}, {u + d + w, v + d, d, h}, {u + 2 * d + w, v + d, w, h}};
        }

        Model pack() {
            var all = new ArrayList<Box>();
            for (var b : bones) all.addAll(b.boxes);
            all.sort(Comparator.comparingDouble(b -> -(b.h + b.d)));
            next:
            for (size = 32; ; size *= 2) {
                int x = 0, y = 0, row = 0;
                for (var b : all) {
                    int w = (int) Math.ceil(2 * (b.w + b.d)), h = (int) Math.ceil(b.h + b.d);
                    if (x + w > size) { x = 0; y += row; row = 0; }
                    if (y + h > size || w > size) continue next;
                    b.u = x;
                    b.v = y;
                    x += w;
                    row = Math.max(row, h);
                }
                break;
            }
            img = new BufferedImage(size * D, size * D, BufferedImage.TYPE_INT_ARGB);
            int k = 0;
            for (var b : all) {
                var rnd = new Random(name.hashCode() * 31L + k++);
                var f = faces(b);
                for (int i = 0; i < 6; i++) paint(b, f[i], i, rnd);
            }
            return this;
        }

        private void paint(Box b, int[] f, int face, Random rnd) {
            var l = b.look;
            for (int y = 0; y < f[3]; y++) for (int x = 0; x < f[2]; x++) img.setRGB(f[0] + x, f[1] + y, shade(b.colour, l, face, x, y, f[2], f[3], rnd.nextDouble()));
            var at = face == 0 && !l.pTop.isEmpty() ? l.pTop : face == 3 && !l.pFront.isEmpty() ? l.pFront : face == 5 && !l.pBack.isEmpty() ? l.pBack : (face == 2 || face == 4) && !l.pSide.isEmpty() ? l.pSide : l.pAll;
            var c = at == l.pTop ? l.cTop : at == l.pFront ? l.cFront : at == l.pBack ? l.cBack : at == l.pSide ? l.cSide : l.cAll;
            if (at.isEmpty()) return;
            for (int i = 0; i < at.size(); i++) {
                int[] r = at.get(i);
                for (int y = Math.max(0, r[1]); y < Math.min(f[3], r[1] + r[3]); y++) for (int x = Math.max(0, r[0]); x < Math.min(f[2], r[0] + r[2]); x++)
                    img.setRGB(f[0] + x, f[1] + y, shade(c.get(i), l.glow ? l : o(), face, x, y, f[2], f[3], .5));
            }
        }

        void export() throws Exception {
            var s = new StringBuilder("{\"size\":" + size + ",\"scale\":1,\"hover\":0,\"bones\":[");
            boolean first = true;
            for (var b : bones) {
                if (!first) s.append(',');
                first = false;
                // half a turn about x takes the preview's space (y up, front +z) to the game's (y down, front -z, feet at 24)
                s.append("{\"n\":\"").append(b.name).append("\",\"o\":[").append(num(b.at[0])).append(',').append(num((b.parent == null ? 24 : 0) - b.at[1])).append(',').append(num(-b.at[2])).append(']');
                if (b.parent != null) s.append(",\"p\":\"").append(b.parent.name).append('"');
                if (b.rot != null) {
                    var m = new double[3][3];
                    for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) m[i][j] = b.rot[i][j] * ((i == 0) == (j == 0) ? 1 : -1);
                    double ry = Math.asin(-Math.clamp(m[2][0], -1, 1)), rx = Math.atan2(m[2][1], m[2][2]), rz = Math.atan2(m[1][0], m[0][0]);
                    s.append(",\"r\":[").append(num(Math.toDegrees(rx))).append(',').append(num(Math.toDegrees(ry))).append(',').append(num(Math.toDegrees(rz))).append(']');
                }
                if (b.glow) s.append(b.lined ? ",\"g\":2" : ",\"g\":1");
                if (!b.boxes.isEmpty()) {
                    s.append(",\"c\":[");
                    for (int i = 0; i < b.boxes.size(); i++) {
                        var x = b.boxes.get(i);
                        if (i > 0) s.append(',');
                        s.append('[').append(num(x.x)).append(',').append(num(-x.y - x.h)).append(',').append(num(-x.z - x.d)).append(',').append(num(x.w)).append(',').append(num(x.h))
                                .append(',').append(num(x.d)).append(',').append(x.u).append(',').append(x.v).append(",0").append(x.look.noink ? ",1]" : "]");
                    }
                    s.append(']');
                }
                s.append('}');
            }
            write(ASSETS.resolve("voxel/" + folder + "/" + name + ".json"), s + "]}\n");
            png(img, ASSETS.resolve("textures/entity/voxel/" + folder + "/" + name + ".png"));
        }

        // ------------------------------------------------------------ pictures

        /** Draws the model from the front quarter, fitted to the picture, with an ink edge. */
        BufferedImage picture(int px, double yaw, double pitch, double roll, boolean edge) {
            int ss = 6, margin = edge ? 1 : 0;
            var cam = mul(euler(new double[]{0, 0, Math.toRadians(roll)}), mul(euler(new double[]{Math.toRadians(pitch), 0, 0}), euler(new double[]{0, Math.toRadians(yaw), 0})));
            var quads = new ArrayList<double[][]>();
            var tex = new ArrayList<int[]>();
            var light = new ArrayList<Double>();
            for (var b : bones) for (var x : b.boxes) {
                double x0 = x.x, x1 = x.x + x.w, y0 = x.y, y1 = x.y + x.h, z0 = x.z, z1 = x.z + x.d;
                double[][][] f = {{{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}}, {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}},
                        {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}}, {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}},
                        {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}}, {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}}};
                double[] sh = {1, .55, .74, .92, .74, .7};
                var uv = faces(x);
                for (int i = 0; i < 6; i++) {
                    var q = new double[4][];
                    for (int c = 0; c < 4; c++) {
                        double[] v = f[i][c];
                        for (var up = b; up != null; up = up.parent) {
                            v = mul(up.rot, v);
                            v = new double[]{v[0] + up.at[0], v[1] + up.at[1], v[2] + up.at[2]};
                        }
                        q[c] = mul(cam, v);
                    }
                    quads.add(q);
                    tex.add(uv[i]);
                    light.add(b.glow ? 1 : sh[i]);
                }
            }
            double l = 1e9, r = -1e9, lo = 1e9, hi = -1e9;
            for (var q : quads) for (var c : q) { l = Math.min(l, c[0]); r = Math.max(r, c[0]); lo = Math.min(lo, c[1]); hi = Math.max(hi, c[1]); }
            int N = px * ss;
            double k = (px - 2 * margin) * ss / Math.max(r - l, hi - lo), cx = (l + r) / 2, cy = (lo + hi) / 2;
            var big = new int[N * N];
            var depth = new double[N * N];
            java.util.Arrays.fill(depth, -1e9);
            for (int i = 0; i < quads.size(); i++) {
                var q = quads.get(i);
                var t = tex.get(i);
                double[] sx = new double[4], sy = new double[4];
                for (int c = 0; c < 4; c++) { sx[c] = N / 2.0 + (q[c][0] - cx) * k; sy[c] = N / 2.0 - (q[c][1] - cy) * k; }
                double ax = sx[1] - sx[0], ay = sy[1] - sy[0], bx = sx[3] - sx[0], by = sy[3] - sy[0], det = ax * by - ay * bx;
                if (det < 1e-6) continue;                                // seen from behind
                double minx = 1e9, maxx = -1e9, miny = 1e9, maxy = -1e9;
                for (int c = 0; c < 4; c++) { minx = Math.min(minx, sx[c]); maxx = Math.max(maxx, sx[c]); miny = Math.min(miny, sy[c]); maxy = Math.max(maxy, sy[c]); }
                for (int y = Math.max(0, (int) miny); y <= Math.min(N - 1, (int) maxy); y++) for (int x = Math.max(0, (int) minx); x <= Math.min(N - 1, (int) maxx); x++) {
                    double dx = x + .5 - sx[0], dy = y + .5 - sy[0], a = (dx * by - dy * bx) / det, b = (ax * dy - ay * dx) / det;
                    if (a < 0 || a >= 1 || b < 0 || b >= 1) continue;
                    double z = q[0][2] + a * (q[1][2] - q[0][2]) + b * (q[3][2] - q[0][2]);
                    if (z <= depth[y * N + x]) continue;
                    depth[y * N + x] = z;
                    int c = img.getRGB(t[0] + Math.min(t[2] - 1, (int) (a * t[2])), t[1] + Math.min(t[3] - 1, (int) (b * t[3])));
                    double s = light.get(i);
                    big[y * N + x] = 0xff000000 | (int) ((c >> 16 & 255) * s) << 16 | (int) ((c >> 8 & 255) * s) << 8 | (int) ((c & 255) * s);
                }
            }
            var out = new BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < px; y++) for (int x = 0; x < px; x++) {
                int n = 0, R = 0, G = 0, B = 0;
                for (int j = 0; j < ss; j++) for (int i = 0; i < ss; i++) {
                    int c = big[(y * ss + j) * N + x * ss + i];
                    if (c == 0) continue;
                    n++;
                    R += c >> 16 & 255;
                    G += c >> 8 & 255;
                    B += c & 255;
                }
                if (n * 5 >= ss * ss * 2) out.setRGB(x, y, 0xff000000 | R / n << 16 | G / n << 8 | B / n);
            }
            return edge ? edge(out) : out;
        }
    }

    static BufferedImage edge(BufferedImage in) {
        int n = in.getWidth();
        var out = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int c = in.getRGB(x, y);
            if (c >>> 24 != 0) out.setRGB(x, y, c);
            else for (int[] q : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int a = x + q[0], b = y + q[1];
                if (a >= 0 && b >= 0 && a < n && b < n && in.getRGB(a, b) >>> 24 != 0) out.setRGB(x, y, Color.decode(INK).getRGB());
            }
        }
        return out;
    }

    /** Cel shading: a lit top, a darker foot, violet shadows, and the grain of what it is made of. */
    static int shade(String hex, Look l, int face, int x, int y, int w, int h, double n) {
        double light = face == 0 ? 1.06 : face == 1 ? .74 : 1.05 - .18 * y / Math.max(1, h - 1);
        if (l.glow) light = 1;
        boolean edge = x == 0 || x == w - 1 || y == 0 || y == h - 1;
        switch (l.pat) {
            case "wood" -> light += (y % 6 == 5 && face > 1 ? -.16 : 0) + (n - .5) * .08;
            case "stone" -> light += (n - .5) * .13;
            case "gold" -> light += ((x + y) % 7 == 0 ? .16 : 0) - (edge ? .12 : 0);
            case "scale" -> light += (n - .5) * .06;
            default -> light += n > .85 ? .05 : n < .12 ? -.05 : 0;
        }
        var c = Color.decode(hex);
        float[] a = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        double k = Math.max(0, 1 - light), up = Math.max(0, light - 1);
        int rgb = Color.HSBtoRGB(a[0], (float) Math.clamp(a[1] * (1 + .25 * k - .9 * up), 0, 1), (float) Math.clamp(a[2] * light, 0, 1));
        int r = (int) ((rgb >> 16 & 255) * (1 - .1 * k)), g = (int) ((rgb >> 8 & 255) * (1 - .16 * k)), b = (int) Math.min(255, (rgb & 255) * (1 - .1 * k) + 14 * k);
        return 0xff000000 | r << 16 | g << 8 | b;
    }

    static String num(double v) {
        double r = Math.round(v * 1000) / 1000.0;
        return r == Math.rint(r) ? Long.toString((long) r) : String.format(Locale.ROOT, "%.3f", r).replaceAll("0+$", "");
    }

    static void write(Path at, String text) throws Exception {
        Files.createDirectories(at.getParent());
        Files.write(at, text.getBytes(StandardCharsets.UTF_8));
    }

    static void png(BufferedImage img, Path at) throws Exception {
        Files.createDirectories(at.getParent());
        ImageIO.write(img, "png", at.toFile());
    }

    // ---------------------------------------------------------------- the crates

    static Model vote() {
        var m = new Model("vote");
        var g = m.root;
        String c = "#1f8f86", d = "#14605c", w = "#fff8e6", y = "#f0c040", k = "#7a4a2a";
        g.box(0, 0, 0, 16, 1.8, 13, d);
        g.box(0, 1.8, 0, 14, 9, 11, c, o().side(p().a(0, 2, 22, 1, d).a(0, 15, 22, 1, d)).back(p().a(0, 2, 28, 1, d).a(0, 15, 28, 1, d)));
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 6.8, 1.8, z * 5.3, 1.7, 9, 1.7, y, o().pat("gold"));
        var ck = p();
        for (int i = 0; i < 4; i++) ck.a(2 + i, 7 + i, 1, 3, c);
        for (int i = 0; i < 8; i++) ck.a(6 + i, 9 - i, 1, 3, c);
        g.bone("tick", 0, 2.7, 5.7).box(0, 0, 0, 8, 7.4, .8, w, o().front(ck));
        g.box(0, 10.4, 0, 12, .5, 9, "#0d3835", o().noink());
        var l = g.bone("lid", 0, 10.9, -5.6);
        l.box(0, 0, 5.6, 16, 2, 13, c);
        l.box(0, 2, 5.6, 12, 1.5, 9, d);
        l.box(0, 3.1, 5.6, 8.6, .5, 2.4, INK, o().noink());
        l.box(0, 3.4, 4, 9.6, .9, 1, y);
        l.box(0, 3.4, 7.2, 9.6, .9, 1, y);
        for (int x : new int[]{-1, 1}) l.box(x * 4.8, 3.4, 5.6, 1, .9, 4, y);
        l.bone("ballot", 0, 3.2, 5.6).box(0, 0, 0, 6, 7, .6, w, o().front(p().a(2, 2, 8, 1, "#b9ad92").a(2, 4, 6, 1, "#b9ad92").a(3, 8, 2, 2, c).a(5, 9, 2, 2, c).a(7, 7, 2, 2, c).a(8, 6, 2, 2, c)));
        for (int x : new int[]{-1, 1}) g.box(x * 8.6, 0, -6.4, 1.5, 29, 1.5, k, o().pat("wood"));
        g.box(0, 18.4, -6.4, 16, 9.6, 1.1, "#a8733f", o().front(p().a(0, 0, 32, 2, k).a(0, 17, 32, 2, k)));
        g.box(0, 28, -6.2, 20, 1.8, 3, d);
        g.box(0, 29.8, -6.2, 13, 1.4, 2.2, c);
        double[][] notes = {{-5.2, 20, 4}, {0, 19.6, 4.4}, {5.2, 20.4, 4}};
        String[] paper = {"#fff8e6", "#ffe3a0", "#d9f2ee"};
        for (int i = 0; i < 3; i++) {
            var n = g.bone("note" + i, notes[i][0], notes[i][1], -5.6, new double[]{0, 0, (i - 1) * .06});
            n.box(0, 0, 0, notes[i][2], 6, .4, paper[i], o().front(p().a(1, 3, 5, 1, "#8f7a5a").a(1, 5, 6, 1, "#8f7a5a").a(1, 7, 4, 1, "#8f7a5a")));
            n.box(0, 5, .4, 1, 1, .6, "#d84b4b", o().noink());
        }
        return m;
    }

    static Paint stripes(boolean bars) {
        var st = p();
        for (int x = 0; x < 30; x += 8) st.a(x, 0, 4, 26, "#f4e4ba");
        return bars ? st.a(0, 5, 28, 1, "#8a4a22").a(0, 11, 28, 1, "#8a4a22") : st;
    }

    static Model harvest() {
        var m = new Model("harvest");
        var g = m.root;
        String c = "#e2712e", k = "#8a4a22", y = "#e8bd45";
        g.box(0, 1, 0, 14, 9, 12, c, o().all(stripes(true)));
        g.box(0, 0, 0, 15, 1.6, 13, k, o().pat("wood"));
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 7, 0, z * 6, 1.8, 10.4, 1.8, k, o().pat("wood"));
        g.box(0, 9.6, 0, 12.4, .5, 10.4, "#3a2030", o().noink());
        var l = g.bone("lid", 0, 10, -6);
        l.box(0, 0, 6, 15, 2, 13, c, o().all(stripes(false)));
        l.box(0, 2, 6, 12, 2, 10, c, o().all(stripes(false)));
        l.box(0, 4, 6, 8, 1.4, 6, k, o().pat("wood"));
        l.box(0, -1.6, 12.8, 3, 3.4, 1.2, y, o().front(p().a(2, 2, 2, 3, INK)));
        for (int x : new int[]{-1, 1}) {
            g.box(x * 9.5, 0, -5, 1.4, 23, 1.4, k, o().pat("wood"));
            var a = g.bone(x < 0 ? "lantern_l" : "lantern_r", x * 9.5, 20.6, -3.4);
            a.box(0, 0, 0, 1, 1, 3.6, k);
            a.box(0, -5, 1.6, 3.6, 4.4, 3.6, x < 0 ? "#ffb45c" : "#f07a9a", o().glow());
            a.box(0, -.9, 1.6, 2.4, .9, 2.4, y);
        }
        String[] flags = {"#d84b4b", "#f0c040", "#4aa3c4", "#6cb84a", "#e86ea0"};
        for (int i = 0; i < 5; i++) {
            double t = (i + .5) / 5 * 2 - 1, fy = 20 + t * t * 2.4;
            for (int s = 0; s < 3; s++) g.box(t * 8.6, fy - 1.2 - s, -5, 3 - s, 1, .5, flags[i], o().noink());
        }
        for (int i = 0; i < 6; i++) {
            double t = (i + .5) / 6 * 2 - 1;
            g.box(t * 9, 20 + t * t * 2.3, -5, 3.4, .5, .6, "#f4e4ba", o().noink().r(0, 0, t * .5));
        }
        return m;
    }

    static Model rare() {
        var m = new Model("rare");
        var g = m.root;
        String c = "#c9d2de", d = "#93a2b8", b = "#3a6fc4", q = "#cfe8ff";
        var br = p().a(0, 6, 28, 1, d).a(0, 13, 28, 1, d).a(8, 0, 1, 6, d).a(19, 0, 1, 6, d).a(13, 7, 1, 6, d).a(5, 14, 1, 6, d).a(22, 14, 1, 6, d);
        g.box(0, 0, 0, 15.4, 2, 13.4, d, o().pat("stone"));
        g.box(0, 2, 0, 14, 8, 12, c, o().pat("stone").all(br));
        g.box(0, 3.4, 6.2, 4.4, 5, .8, b, o().front(p().a(3, 2, 3, 1, q).a(2, 3, 2, 4, q).a(3, 7, 3, 1, q)));
        for (int x : new int[]{-1, 1}) g.box(x * 7, 1.6, 5.8, 1.8, 8.6, 1.8, b);
        g.box(0, 9.6, 0, 12, .5, 10, "#15204a", o().noink());
        var l = g.bone("lid", 0, 10, -6);
        l.box(0, 0, 6, 15, 2.4, 13, c, o().pat("stone").all(br));
        l.box(0, 2.4, 6, 13, 1.8, 9.4, c, o().pat("stone"));
        l.box(0, 4, 6, 10, 1.2, 6, d, o().pat("stone"));
        var n = l.bone("moon", 0, 12, 6, new double[]{0, 0, .62});
        for (int i = 0; i <= 14; i++) {
            double a = .62 + i / 14.0 * 5.04, t = Math.pow(Math.sin((i + .6) / 15.2 * Math.PI), 1.3), r = 6.9 - t * 2;
            n.box(Math.cos(a) * r, Math.sin(a) * r, 0, .7 + t * 4.4, 2.3, 2.2, i % 3 > 0 ? q : "#ffffff", o().mid().r(0, 0, a).glow());
        }
        for (double[] e : new double[][]{{-5.6, 3.4}, {-2.8, 1.8}, {4, 2.6}, {6.4, 1.6}}) l.box(e[0], -e[1] + .4, 12.7, 1.4, e[1] + 1, .8, q, o().glow());
        return m;
    }

    static Model epic() {
        var m = new Model("epic");
        var g = m.root;
        String c = "#7b35b0", d = "#55207f", y = "#e8bd45";
        var ar = p();
        for (int x = 3; x < 28; x += 8) ar.a(x, 5, 5, 11, d).a(x + 1, 4, 3, 1, d).a(x, 16, 5, 1, y);
        g.box(0, 0, 0, 17, 2, 15, y, o().pat("gold"));
        g.box(0, 2, 0, 14.6, 8.4, 12.6, c, o().all(ar));
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 7.2, 2, z * 6.2, 2.4, 8.6, 2.4, y, o().all(p().a(1, 0, 1, 18, "#c4952c").a(3, 0, 1, 18, "#c4952c")));
        g.box(0, 10, 0, 12.6, .5, 10.6, "#2a0f42", o().noink());
        var l = g.bone("lid", 0, 10.6, -6.4);
        l.box(0, 0, 6.4, 17, 1.8, 15, y, o().pat("gold"));
        l.box(0, 1.8, 6.4, 13.6, 2.2, 11.6, c);
        l.box(0, 4, 6.4, 10, 1.6, 8, y, o().pat("gold"));
        l.box(0, 5.6, 6.4, 6, 1, 4.6, d);
        var cup = l.bone("cup", 0, 6.6, 6.4);
        cup.box(0, 0, 0, 3.4, 1, 3.4, y);
        cup.box(0, 1, 0, 1.3, 1.6, 1.3, y);
        cup.box(0, 2.6, 0, 4.6, 4, 4, y, o().front(p().a(2, 2, 2, 4, "#fff2b0")));
        for (int q : new int[]{-1, 1}) {
            cup.box(q * 3.2, 3.4, 0, 1, 2.6, 1, y);
            cup.box(q * 2.7, 5.6, 0, 1.6, .9, 1, y);
        }
        int n = 0;
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
            g.box(x * 7.6, 10, z * 6.6, 1, 14, 1, "#8c6a2a");
            var q = g.bone("flag" + n++, x * 7.6, 20, z * 6.6);
            String f = x * z > 0 ? "#8a3fc0" : "#d84b7a";
            q.box(x * 2.8, 0, 0, 5, 3.6, .6, f);
            q.box(x * 5.8, .8, 0, 1.6, 2, .6, f);
        }
        for (int q : new int[]{-1, 1}) for (int i = 0; i < 5; i++) {
            double a = -1.25 + i * .52;
            g.box(q * Math.cos(a) * 3.1, 6.1 + Math.sin(a) * 3.1, 6.7, 1, 2, .8, y, o().mid().r(0, 0, q * (a - .35)));
        }
        return m;
    }

    static Model legendary() {
        var m = new Model("legendary");
        var g = m.root;
        String c = "#4a2320", d = "#2c1412", y = "#d49a1a", e = "#ff8a2a";
        var sc = p();
        for (int r = 0; r < 9; r++) for (int x = r % 2 * 3; x < 32; x += 6) sc.a(x, r * 3, 5, 1, "#74382e").a(x, r * 3 + 1, 1, 1, "#74382e");
        g.box(0, 1.6, 0, 14.6, 9, 12.6, c, o().pat("scale").all(sc));
        g.box(0, 0, 0, 12, 2, 10, d);
        g.box(0, 10.3, 0, 12.6, .5, 10.6, "#ff9a3a", o().noink().glow());
        for (int x : new int[]{-1, 1}) g.box(x * 7.2, 1.4, 0, 1.2, 9.4, 3, y, o().pat("gold"));
        var l = g.bone("lid", 0, 10.8, -6.4);
        l.box(0, 0, 6.4, 15.6, 2.6, 13.6, c, o().pat("scale").all(sc));
        l.box(0, 2.6, 6.4, 13, 2.4, 10.4, c, o().pat("scale").all(sc));
        l.box(0, 5, 6.4, 9, 1.4, 6.4, d);
        for (int i = 0; i < 4; i++) l.box(0, 6 + (i == 1 || i == 2 ? .4 : 0), 2 + i * 2.8, 1.6, 2.6 - (i % 3 > 0 ? 0 : .8), 1.8, y, o().r(-.25, 0, 0));
        for (int q : new int[]{-1, 1}) {
            var h = l.bone(q < 0 ? "horn_l" : "horn_r", q * 6, 4, 3, new double[]{-.7, 0, -q * .55});
            h.box(0, 0, 0, 2.8, 4.4, 2.8, y);
            var t = h.bone(q < 0 ? "horn_l2" : "horn_r2", 0, 4.2, 0, new double[]{.5, 0, q * .35});
            t.box(0, 0, 0, 2, 4, 2, y);
            t.box(0, 4, 0, 1.1, 2.4, 1.1, "#fff0c0");
        }
        var ey = g.bone("eye", 0, 7.2, 6.6);
        ey.box(0, -3, 0, 8, 6, 1.2, d);
        ey.box(0, -2, .4, 6, 4, 1.2, e, o().front(p().a(5, 0, 2, 8, INK).a(1, 1, 2, 2, "#ffd36b")).glow());
        ey.bone("lid_up", 0, 0, 1).box(0, 0, 0, 6.4, 2.3, 1, "#6a332b");
        ey.bone("lid_down", 0, -2.3, 1).box(0, 0, 0, 6.4, 2.4, 1, "#5a2a24");
        int n = 0;
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
            var a = g.bone("claw" + n, x * 9.6, 0, z * 7.6, new double[]{0, Math.atan2(-x, -z) + Math.PI, 0});
            a.box(0, 0, 0, 3.4, 3, 4.6, d);
            var b = a.bone("claw" + n + "b", 0, 2.6, .6, new double[]{-.25, 0, 0});
            b.box(0, 0, 0, 2.8, 4.8, 2.8, c, o().pat("scale"));
            var k = b.bone("claw" + n + "c", 0, 4.6, 0, new double[]{-.7, 0, 0});
            k.box(0, 0, 0, 2.2, 3.4, 2.2, c, o().pat("scale"));
            k.bone("claw" + n++ + "d", 0, 3.2, 0, new double[]{-.6, 0, 0}).box(0, 0, 0, 1.5, 3, 1.5, "#f3e2b4");
        }
        return m;
    }

    static Model cosmetic() {
        var m = new Model("cosmetic");
        var g = m.root;
        String c = "#e86ea0", d = "#b84a7a", w = "#fffdf4", y = "#e8bd45";
        g.box(0, 0, 0, 16, 1.8, 11, d);
        g.box(0, 1.8, -4.4, 15, 20, 1.4, d);
        for (int x : new int[]{-1, 1}) g.box(x * 6.9, 1.8, -.4, 1.4, 20, 8.6, c, o().side(p().a(3, 8, 5, 5, "#f0c040").a(10, 20, 5, 4, "#4aa3c4").a(4, 28, 6, 4, w)));
        g.box(0, 21.8, -.4, 16, 2, 11, c, o().front(p().a(0, 1, 32, 1, w)));
        g.box(0, 1.8, 0, 13, 1, 8, w);
        g.box(0, 18.6, -.4, 12.6, .8, .8, y);
        for (int q : new int[]{-1, 1}) {
            var a = g.bone(q < 0 ? "door_l" : "door_r", q * 7.5, 1.8, 4.4);
            var f = p().a(1, 1, 13, 1, w).a(1, 38, 13, 1, w).a(1, 1, 1, 38, w).a(13, 1, 1, 38, w);
            if (q < 0) f.a(4, 6, 6, 6, "#f0c040").a(5, 7, 4, 4, "#fff2b0").a(4, 24, 7, 5, "#6cb84a").a(5, 25, 5, 1, w);
            else f.a(4, 14, 7, 6, "#4aa3c4").a(6, 15, 3, 3, w).a(5, 28, 5, 5, "#d84b4b");
            a.box(-q * 3.7, 0, .6, 7.4, 20, 1.4, c, o().front(f).back(p().a(2, 2, 10, 36, "#f6b6ce")));
            a.box(-q * 6.6, 9, 1.8, 1, 3, 1, y);
        }
        // the round mirror: rows of boxes, each as wide as the circle there
        var r = g.bone("mirror", 0, 28.2, -.4);
        for (int i = -4; i <= 4; i++) {
            double t = Math.sqrt(4.7 * 4.7 - i * i * .98);
            r.box(0, i * .98, 0, 2 * t, 1, 1.4, y, o().mid());
        }
        for (int i = -3; i <= 3; i++) {
            double t = Math.sqrt(3.6 * 3.6 - i * i * .98);
            r.box(0, i * .98, .8, 2 * t, 1, .6, "#cdeeff", o().mid().glow().noink());
        }
        r.box(-1, .7, 1.3, 2.4, .7, .4, "#ffffff", o().noink().glow().r(0, 0, .7));
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 7.3, 0, z * 4.8, 2, 2.6, 2, y);
        g.box(-3.4, 10, -.5, 5, 8.4, 1.4, "#8ac4e8");
        g.box(2.8, 9, -.5, 5, 9.4, 1.4, "#4c3a6e", o().all(p().a(2, 3, 1, 1, y).a(6, 9, 1, 1, y).a(3, 13, 1, 1, y)));
        g.box(0, 3, 0, 6, 2.4, 4.6, "#8a5a34");
        return m;
    }

    // ---------------------------------------------------------------- the podiums

    /** A podium for each chest, a full block high: two steps, a body and a top the chest stands on, dressed like the chest. */
    static Model podium(String id) {
        var m = new Model("podium_" + id);
        var g = m.root;
        switch (id) {
            case "vote" -> {
                String c = "#1f8f86", d = "#14605c", w = "#fff8e6", y = "#f0c040";
                g.box(0, 0, 0, 18, 2, 18, d);
                g.box(0, 2, 0, 16, 1.5, 16, c);
                g.box(0, 3.5, 0, 13, 9, 13, c, o().all(p().a(0, 1, 26, 1, d).a(0, 16, 26, 1, d)));
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 6.4, 3.5, z * 6.4, 1.8, 9, 1.8, y, o().pat("gold"));
                var ck = p().a(0, 0, 14, 1, "#b9ad92").a(0, 13, 14, 1, "#b9ad92");
                for (int i = 0; i < 3; i++) ck.a(3 + i, 6 + i, 1, 3, c);
                for (int i = 0; i < 6; i++) ck.a(6 + i, 8 - i, 1, 3, c);
                sides(g, 6.6, (b, i) -> b.box(0, 4.5, 0, 7, 7, .8, w, o().front(ck)));
                g.box(0, 12.5, 0, 16, 1.5, 16, d);
                g.box(0, 14, 0, 18, 2, 18, c, o().top(p().a(2, 2, 32, 32, d).a(3, 3, 30, 30, c)));
            }
            case "harvest" -> {
                String c = "#e2712e", k = "#8a4a22", y = "#e8bd45";
                g.box(0, 0, 0, 19, 2, 17, k, o().pat("wood"));
                g.box(0, 2, 0, 15, 11, 13, c, o().all(stripes(true)));
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 7.4, 2, z * 6.4, 2, 11, 2, k, o().pat("wood"));
                // a round of the festival's flags under the top, and a gold sun on each side
                String[] flags = {"#d84b4b", "#f0c040", "#4aa3c4", "#6cb84a", "#e86ea0"};
                sides(g, 6.9, (b, i) -> {
                    for (int q = 0; q < 5; q++) for (int s = 0; s < 3; s++) b.box((q - 2) * 2.5, 11.8 - s, .2, 2 - s * .5, 1, .5, flags[(q + i) % 5], o().noink());
                    b.box(0, 4, 0, 4, 4, 1, y, o().front(p().a(3, 3, 2, 2, "#fff2b0")));
                    b.box(0, 3, 0, 1, 6, .8, y);
                    b.box(0, 5.5, 0, 6, 1, .8, y);
                });
                g.box(0, 13, 0, 17, 1, 15, "#f4e4ba");
                g.box(0, 14, 0, 21, 2, 17, k, o().pat("wood"));
            }
            case "rare" -> {
                String c = "#c9d2de", d = "#93a2b8", b0 = "#3a6fc4", q = "#cfe8ff";
                var br = p().a(0, 6, 28, 1, d).a(0, 13, 28, 1, d).a(8, 0, 1, 6, d).a(19, 0, 1, 6, d).a(13, 7, 1, 6, d).a(5, 14, 1, 6, d).a(22, 14, 1, 6, d);
                g.box(0, 0, 0, 18, 2, 18, d, o().pat("stone"));
                g.box(0, 2, 0, 16, 1.5, 16, c, o().pat("stone"));
                g.box(0, 3.5, 0, 13, 9.5, 13, c, o().pat("stone").all(br));
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 6.4, 3.5, z * 6.4, 1.8, 9.5, 1.8, b0);
                // a small crescent of the same moon on each side
                sides(g, 6.6, (b, i) -> {
                    b.box(0, 4.5, 0, 7, 7, .6, b0);
                    for (int s = 0; s <= 8; s++) {
                        double a = .7 + s / 8.0 * 4.9, t = Math.sin((s + .6) / 9.2 * Math.PI);
                        b.box(Math.cos(a) * (2.5 - t * .6), 8 + Math.sin(a) * (2.5 - t * .6), .5, .6 + t * 1.2, 1.3, .6, q, o().mid().r(0, 0, a).glow().noink());
                    }
                });
                g.box(0, 13, 0, 15, 1, 15, d, o().pat("stone"));
                g.box(0, 14, 0, 18, 2, 18, c, o().pat("stone").top(p().a(2, 2, 32, 1, b0).a(2, 33, 32, 1, b0).a(2, 2, 1, 32, b0).a(33, 2, 1, 32, b0)));
                for (double[] e : new double[][]{{-7, 3.4}, {-4.4, 1.8}, {5, 2.6}, {7.4, 1.6}}) g.box(e[0], 14.4 - e[1], 8.7, 1.4, e[1] + 1, .8, q, o().glow());
            }
            case "epic" -> {
                String c = "#7b35b0", d = "#55207f", y = "#e8bd45";
                var ar = p();
                for (int x = 2; x < 26; x += 8) ar.a(x, 4, 5, 12, d).a(x + 1, 3, 3, 1, d).a(x, 16, 5, 1, y);
                g.box(0, 0, 0, 20, 2, 18, y, o().pat("gold"));
                g.box(0, 2, 0, 17, 1.5, 15, d);
                g.box(0, 3.5, 0, 14, 9, 12, c, o().all(ar));
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 7, 3.5, z * 6, 2.4, 9, 2.4, y, o().all(p().a(1, 0, 1, 18, "#c4952c").a(3, 0, 1, 18, "#c4952c")));
                // the winners' laurel, front and back
                for (int s : new int[]{-1, 1}) for (int q : new int[]{-1, 1}) for (int i = 0; i < 5; i++) {
                    double a = -1.25 + i * .52;
                    g.box(q * Math.cos(a) * 3, 8 + Math.sin(a) * 3, s * 6.3, 1, 2, .8, y, o().mid().r(0, 0, q * (a - .35)));
                }
                g.box(0, 12.5, 0, 17, 1.5, 15, d);
                g.box(0, 14, 0, 20, 2, 18, y, o().pat("gold").top(p().a(3, 3, 34, 30, c).a(5, 5, 30, 26, d)));
            }
            case "legendary" -> {
                String c = "#4a2320", d = "#2c1412", y = "#d49a1a", e = "#ff8a2a";
                var sc = p();
                for (int r = 0; r < 9; r++) for (int x = r % 2 * 3; x < 36; x += 6) sc.a(x, r * 3, 5, 1, "#74382e").a(x, r * 3 + 1, 1, 1, "#74382e");
                g.box(0, 0, 0, 22, 2, 19, d, o().pat("stone"));
                g.box(0, 2, 0, 18, 1.5, 15, c, o().pat("scale"));
                g.box(0, 3.5, 0, 15, 9, 12.5, c, o().pat("scale").all(sc));
                // cracks of ember between the scales, and a claw of gold at each corner
                sides(g, 6.4, (b, i) -> {
                    double out = i % 2 == 0 ? 0 : 1.2;
                    b.box(0, 4.5, out, 1, 6, .6, e, o().glow().noink());
                    b.box(-1.5, 8.5, out, 3, 1, .6, e, o().glow().noink());
                    b.box(1.8, 6, out, 3, 1, .6, e, o().glow().noink());
                });
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
                    var a = g.bone("claw" + x + z, x * 7.8, 3, z * 6.6, new double[]{z * -.12, 0, x * .12});
                    a.box(0, 0, 0, 2.6, 9, 2.6, y, o().pat("gold"));
                    a.box(0, -1.2, 0, 1.8, 1.6, 1.8, "#f3e2b4");
                }
                g.box(0, 12.5, 0, 18, 1.5, 15, y, o().pat("gold"));
                g.box(0, 14, 0, 24, 2, 21, d, o().pat("stone").top(p().a(3, 3, 42, 1, "#74382e").a(3, 38, 42, 1, "#74382e").a(3, 3, 1, 36, "#74382e").a(44, 3, 1, 36, "#74382e")));
            }
            default -> {
                String c = "#e86ea0", d = "#b84a7a", w = "#fffdf4", y = "#e8bd45";
                g.box(0, 0, 0, 18, 2, 15, d);
                for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) g.box(x * 8.2, 0, z * 6.7, 2.4, 3, 2.4, y);
                var f = p().a(1, 1, 26, 1, w).a(1, 19, 26, 1, w).a(1, 1, 1, 19, w).a(26, 1, 1, 19, w).a(4, 5, 5, 5, "#f0c040").a(12, 11, 5, 4, "#4aa3c4").a(19, 5, 5, 5, "#d84b4b");
                var side = p().a(1, 1, 20, 1, w).a(1, 19, 20, 1, w).a(4, 6, 6, 5, "#6cb84a").a(12, 11, 6, 4, w);
                g.box(0, 2, 0, 14, 10.5, 11, c, o().front(f).back(f).side(side));
                // the trunk's round mirror, small, on the front and the back
                for (int s : new int[]{-1, 1}) for (int i = -2; i <= 2; i++) {
                    g.box(0, 7.3 + i * .98, s * 5.7, 2 * Math.sqrt(2.7 * 2.7 - i * i * .98), 1, .8, y, o().mid());
                    if (i > -2 && i < 2) g.box(0, 7.3 + i * .98, s * 6.1, 2 * Math.sqrt(1.9 * 1.9 - i * i * .98), 1, .6, "#cdeeff", o().mid().glow().noink());
                }
                g.box(0, 12.5, 0, 16, 1.5, 13, w);
                g.box(0, 14, 0, 18, 2, 15, c, o().all(p().a(0, 1, 36, 1, w)).top(p().a(2, 2, 32, 26, "#f6b6ce")));
            }
        }
        return m;
    }

    /** The same thing on all four sides, {@code out} from the middle: front, right, back, left. */
    static void sides(Bone g, double out, java.util.function.BiConsumer<Bone, Integer> draw) {
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            draw.accept(g.bone("side" + i, Math.sin(a) * out, 0, Math.cos(a) * out, new double[]{0, a, 0}), i);
        }
    }

    // ---------------------------------------------------------------- the keys and their pieces

    record KeyLook(String metal, String collar, String ribbon, Consumer<Bone> emblem) {}

    static KeyLook keyLook(String id) {
        String m = "#cfe8ff";
        return switch (id) {
            case "vote" -> new KeyLook("#e2c07a", "#1f8f86", "#1f8f86", e -> {
                for (double[] q : new double[][]{{-1.3, 0}, {-.6, -.8}, {.2, -.2}, {1, .8}, {1.7, 1.6}}) e.box(q[0], q[1], 0, 1.1, 1.1, 1.1, "#fff8e6", o().mid().noink());
            });
            case "harvest" -> new KeyLook("#c98a3a", "#8a4a22", "#e2712e", e -> e.box(0, -1.3, 0, 2.2, 2.6, 1.2, "#ffb45c", o().glow()));
            case "rare" -> new KeyLook("#b9c6da", "#3a6fc4", "#3a6fc4", e -> {
                for (double[] q : new double[][]{{-1, 0, 1.2, 3}, {.1, 1.3, 1.6, 1}, {.1, -1.3, 1.6, 1}}) e.box(q[0] + .3, q[1], 0, q[2], q[3], 1.1, m, o().mid().glow());
            });
            case "epic" -> new KeyLook("#e8bd45", "#8a3fc0", "#8a3fc0", e -> {
                for (int q : new int[]{-1, 1}) for (int i = 0; i < 3; i++) e.box(q * (.7 + i * .35), -1.3 + i * 1.1, 0, .9, 1, 1, "#7ccf5a", o().mid().r(0, 0, -q * .6).noink());
            });
            case "legendary" -> new KeyLook("#5a2a24", "#d49a1a", "#d49a1a", e -> e.box(0, -1.4, 0, 3.2, 2.8, 1.2, "#ff8a2a", o().front(p().a(2, 0, 2, 6, INK)).glow()));
            default -> new KeyLook("#f3c6d6", "#e8bd45", "#e86ea0", e -> {
                e.box(0, -1.2, 0, 3.2, 2.4, 1.2, "#3a3040", o().front(p().a(2, 1, 2, 3, "#cdeeff")));
                e.box(-.8, 1.2, 0, 1, .6, 1, "#d84b4b", o().noink());
            });
        };
    }

    static Model key(String id) {
        var m = new Model("key_" + id);
        var g = m.root;
        var k = keyLook(id);
        g.box(0, -7, 0, 1.7, 8, 1.7, k.metal);
        g.box(2, -7, 0, 2.4, 1.5, 1.5, k.metal);
        g.box(1.7, -4.6, 0, 1.8, 1.3, 1.5, k.metal);
        g.box(0, .6, 0, 3, 1.2, 2.4, k.collar);
        for (int q : new int[]{-1, 1}) g.box(q * 3, 2.6, 0, 1.6, 4.2, 1.7, k.metal);
        g.box(0, 1.6, 0, 4.8, 1.5, 1.7, k.metal);
        g.box(0, 6.4, 0, 4.8, 1.5, 1.7, k.metal);
        k.emblem.accept(g.bone("emblem", 0, 4.7, .2));
        g.box(-1.2, -3.4, 1, 1.3, 4.2, .5, k.ribbon, o().r(0, 0, -.35));
        g.box(1.2, -3, 1, 1.3, 3.8, .5, k.ribbon, o().r(0, 0, .35));
        g.box(0, .2, 1.2, 2.4, 1.3, .8, k.ribbon);
        return m;
    }

    /** A broken piece: half the bow, the collar and a stump of the shaft, still tied with its ribbon. */
    static Model fragment(String id) {
        var m = new Model("fragment_" + id);
        var g = m.root;
        var k = keyLook(id);
        g.box(0, -1.4, 0, 1.7, 2.2, 1.7, k.metal);
        g.box(-.5, -2.2, 0, .8, 1, 1.5, k.metal);
        g.box(0, .6, 0, 3, 1.2, 2.4, k.collar);
        g.box(-.6, 1.6, 0, 3.6, 1.5, 1.7, k.metal);
        g.box(-3, 2.6, 0, 1.6, 4.2, 1.7, k.metal);
        g.box(-1.6, 6.4, 0, 2, 1.5, 1.7, k.metal);
        g.box(-.4, 6.4, 0, .8, .8, 1.5, k.metal);
        g.box(1.6, 2.4, 0, .8, 1.4, 1.5, k.metal);
        g.box(-.7, 3.6, .2, 1.5, 2, 1.2, id.equals("legendary") ? "#ff8a2a" : id.equals("rare") ? "#cfe8ff" : id.equals("epic") ? "#7ccf5a" : "#3a3040");
        g.box(-1.2, -3, 1, 1.3, 3.8, .5, k.ribbon, o().r(0, 0, -.35));
        g.box(1.2, -2.6, 1, 1.3, 3.4, .5, k.ribbon, o().r(0, 0, .35));
        g.box(0, .2, 1.2, 2.4, 1.3, .8, k.ribbon);
        return m;
    }

    // ---------------------------------------------------------------- writing it all

    static final String[] ALL = {"vote", "harvest", "rare", "epic", "legendary", "cosmetic"};

    public static void main(String[] args) throws Exception {
        var crates = List.of(vote(), harvest(), rare(), epic(), legendary(), cosmetic());
        var keys = new ArrayList<Model>();
        var podiums = new ArrayList<Model>();
        var pictures = new ArrayList<BufferedImage>();
        for (int i = 0; i < 6; i++) {
            String id = ALL[i];
            var crate = crates.get(i).pack();
            crate.export();
            var key = key(id).pack();
            key.export();
            keys.add(key);
            item("crate_" + id, crate.picture(32, -28, 14, 0, true), "generated", pictures);
            item("crate_key_" + id, key.picture(32, -16, 0, 135, true), "handheld", pictures);
            if (i > 1) item("key_fragment_" + id, fragment(id).pack().picture(32, -16, 0, -24, true), "generated", pictures);
            var podium = podium(id).pack();
            podium.export();
            podiums.add(podium);
            item("crate_podium_" + id, podium.picture(32, -28, 14, 0, true), "generated", pictures);
            for (String b : List.of("crate_", "crate_podium_")) {
                write(ASSETS.resolve("blockstates/" + b + id + ".json"), "{\n  \"variants\": {\n    \"\": { \"model\": \"arcaneguilds:block/" + b + id + "\" }\n  }\n}\n");
                write(ASSETS.resolve("models/block/" + b + id + ".json"), "{\n  \"textures\": {\n    \"particle\": \"arcaneguilds:item/" + b + id + "\"\n  }\n}\n");
            }
        }
        png(jewel(), ASSETS.resolve("textures/gui/crate/jewel.png"));
        if (args.length == 0) return;
        int S = 420;
        var sheet = new BufferedImage(S * 4, S * 5 + 240, BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        g.setColor(new Color(0x9db8a0));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int i = 0; i < 6; i++) {
            g.drawImage(crates.get(i).picture(S - 20, -28, 14, 0, false), i % 4 * S + 10, i / 4 * S + 10, null);
            g.drawImage(keys.get(i).picture(S / 2 - 20, -20, 0, 0, false), (i + 4) % 8 * S / 2 + (i < 4 ? 0 : 0), (i < 4 ? S : 2 * S) + 10, null);
        }
        for (int i = 0; i < 6; i++) g.drawImage(podiums.get(i).picture(S - 20, -28, 14, 0, false), i % 4 * S + 10, (3 + i / 4) * S + 10, null);
        for (int i = 0; i < pictures.size(); i++) g.drawImage(pictures.get(i), i % 16 * 100 + 10, 5 * S + 10 + i / 16 * 100, 96, 96, null);
        ImageIO.write(sheet, "png", new File(args[0]));
    }

    /** Two coins of the realm, for a prize of Jewel: 16 pixels a side, drawn twice as big. */
    static BufferedImage jewel() {
        String[] rows = {
            "................", "......iiiii.....", "....iiyyyyyii...", "...iywwyyyyyoi..", "...iwyyiiiyyoi..", "..iywyyyiyyyyoi.",
            "..iywyyyiyyyyoi.", "..iyyyiyiyyyyoi.", "..iyyyiiiyyyooi.", "...iyyyyyyyyoi..", "...iyyyyyyyooi..", "..iiiiyyyooiii..",
            ".iwyyyiiiiiyyoi.", ".iywwyyyyyyyyoi.", "..iiooooooooii..", "....iiiiiiii...."};
        var img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) img.setRGB(x, y, switch (rows[y / 2].charAt(x / 2)) {
            case 'i' -> 0xFF1C1626;
            case 'w' -> 0xFFFFF3B8;
            case 'y' -> 0xFFF7C93E;
            case 'o' -> 0xFFC98A24;
            default -> 0;
        });
        return img;
    }

    static void item(String id, BufferedImage img, String parent, List<BufferedImage> pictures) throws Exception {
        png(img, ASSETS.resolve("textures/item/" + id + ".png"));
        write(ASSETS.resolve("models/item/" + id + ".json"), "{\n  \"parent\": \"minecraft:item/" + parent + "\",\n  \"textures\": {\n    \"layer0\": \"arcaneguilds:item/" + id + "\"\n  }\n}\n");
        pictures.add(img);
    }
}
