import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Makes the eight pets with the kit of MakeCrates.java: models, textures and the pictures on the My Look page. The shapes
 * are those of docs/crates/preview.html, with crystals, yarn and the paper plane built from boxes. All art is made here by code.
 *
 *   javac -d build/art tools/art/crates/MakeCrates.java tools/art/crates/MakePets.java
 *   java -cp build/art MakePets [sheet.png]
 *
 * PetFx.java moves the bones by name.
 */
public class MakePets extends MakeCrates {
    static final String K = "#4a3b3a";

    static Model model(String name) {
        var m = new Model(name);
        m.folder = "pet";
        return m;
    }

    static Paint eye(Paint p, int x, int y) { return p.a(x, y, 2, 4, INK).a(x, y, 1, 1, "#ffffff"); }

    static void legs(Bone g, double[] xs, double[] zs, double y, double w, double h, String... c) {
        int i = 0;
        for (double z : zs) for (double x : xs) {
            g.bone("leg" + i, x, y, z).box(0, -h, 0, w, h, w, c[i % c.length]);
            i++;
        }
    }

    /** Eyelids over painted eyes, whose places are given in texels on a w by h face that starts at {@code base}. */
    static void lids(Bone par, int first, double w, double h, double base, double z, String c, double size, double[]... eyes) {
        for (int i = 0; i < eyes.length; i++)
            par.bone("lid" + (first + i), -w / 2 + (eyes[i][0] + 1) / 2, base + h - (eyes[i][1] + 2) / 2 - 1.05 * size, z + .12)
                    .box(0, 0, 0, 1.15 * size, 2.1 * size, .35, c, o().noink().all(p().a(0, (int) Math.round(4 * size) - 1, 5, 1, INK)));
    }

    static void lids(Bone par, double w, double h, double base, double z, String c, double[]... eyes) { lids(par, 0, w, h, base, z, c, 1, eyes); }

    static double[] at(double... v) { return v; }

    static Bone lit(Bone b) {
        b.glow = b.lined = true;
        return b;
    }

    static Model cat() {
        var m = model("cat");
        String W = "#fbf3e4", O = "#e2913e";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 4, -1, 6, 5, 11, W, o().top(p().a(0, 2, 6, 8, O).a(6, 12, 6, 6, K)).side(p().a(2, 0, 8, 6, O).a(13, 0, 6, 4, K)).back(p().a(0, 0, 6, 6, O)));
        legs(g, at(-1.9, 1.9), at(3, -5), 4.2, 2, 4.2, W, O, K, W);
        var h = g.bone("head", 0, 8, 5.5);
        h.box(0, -.5, 1.5, 8, 6.5, 6.5, W, o().front(eye(eye(p().a(0, 0, 6, 5, O).a(13, 0, 3, 4, K), 3, 5), 11, 5).a(7, 8, 2, 1, "#e8798f").a(6, 10, 1, 1, K).a(9, 10, 1, 1, K).a(7, 9, 2, 1, K))
                .top(p().a(0, 0, 6, 13, O).a(12, 0, 4, 9, K)).side(p().a(0, 0, 5, 6, O)));
        h.box(-2.6, 6, 1.5, 2.5, 2.5, 1.5, O, o().front(p().a(1, 2, 2, 3, "#f3b6a0")));
        h.box(2.6, 6, 1.5, 2.5, 2.5, 1.5, K, o().front(p().a(1, 2, 2, 3, "#c98f8f")));
        g.box(0, 6.2, 4.8, 6.8, 1.8, 3.2, "#3a72d8").box(0, 4.2, 6.6, 3, 2.2, .8, "#2f5fc0").box(0, 4.6, 7.4, 1.8, 1.8, 1.4, "#f0c040");
        var t1 = g.bone("tail1", 0, 8, -6.2, at(.9, 0, 0));
        t1.box(0, 0, 0, 1.5, 5, 1.5, O);
        t1.bone("tail2", 0, 4.8, 0, at(-1, 0, 0)).box(0, 0, 0, 1.5, 5, 1.5, W, o().all(p().a(0, 0, 4, 4, O)));
        lids(h, 8, 6.5, -.5, 4.75, W, at(3, 5), at(11, 5));
        var y = m.root.bone("yarn", 0, 2.6, 13);
        y.box(0, 0, 0, 5, 3, 3, "#d84b4b", o().mid().all(p().a(2, 0, 1, 6, "#a8322f").a(6, 0, 1, 6, "#a8322f"))).box(0, 0, 0, 3, 5, 3, "#d84b4b", o().mid().all(p().a(0, 3, 6, 1, "#a8322f").a(0, 7, 6, 1, "#a8322f")))
                .box(0, 0, 0, 3, 3, 5, "#e2605c", o().mid()).box(0, 0, 0, 4, 4, 4, "#d84b4b", o().mid().all(p().a(1, 1, 6, 1, "#f08a80").a(1, 4, 6, 1, "#a8322f")));
        return m;
    }

    static Model sprout() {
        var m = model("sprout");
        String c = "#c4935a", d = "#e8c691", stem = "#4e8a3a";
        var g = m.root.bone("g", 0, 0, 0);
        legs(g, at(-2.6, 2.6), at(0), 2.6, 2.5, 2.6, "#8a5f35");
        var b = g.bone("b", 0, 2.2, 0);
        b.box(0, 0, 0, 10, 8, 9, c, o().front(eye(eye(p().a(0, 9, 20, 7, d), 5, 5), 13, 5).a(8, 9, 4, 1, INK).a(7, 8, 1, 1, INK).a(12, 8, 1, 1, INK).a(2, 9, 3, 2, "#e8896f").a(15, 9, 3, 2, "#e8896f"))
                .side(p().a(0, 9, 18, 7, d)).back(p().a(0, 9, 20, 7, d))).box(0, 8, 0, 7, 1.5, 6, c);
        var s = b.bone("stem", 0, 9.4, 0);
        s.box(0, 0, 0, 1.5, 3.4, 1.5, stem);
        for (int q = -1; q <= 1; q += 2) {
            String green = q < 0 ? "#6cb84a" : "#8bd062";
            s.bone(q < 0 ? "leaf0" : "leaf1", 0, 3, 0, at(0, 0, -q * 1.05)).box(0, 0, 0, 3.5, 4.2, 1, green, o().front(p().a(3, 0, 1, 8, stem)).back(p().a(3, 0, 1, 8, stem))).box(0, 4.2, 0, 2, 2, 1, green);
        }
        var f = s.bone("flower", 0, 3.4, .4);
        for (int i = 0; i < 5; i++) f.box(Math.cos(i * 1.2566) * 2.3, Math.sin(i * 1.2566) * 2.3 + 1, i % 2 * .1, 2.5, 2.5, 1, "#f6a8c4", o().mid());
        f.box(0, 1, .5, 2, 2, 1.5, "#f0c040", o().mid());
        lids(b, 10, 8, 0, 4.5, c, at(5, 5), at(13, 5));
        return m;
    }

    static Model rabbit() {
        var m = model("rabbit");
        String c = "#cfe0f8", l = "#eaf2ff", pink = "#f3b6cb", gold = "#f0c040";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 2, -1.6, 6.5, 6.5, 8.5, c, o().top(p().a(4, 2, 5, 9, "#b4cbee"))).box(0, 5, -6.4, 3, 3, 2.5, "#ffffff");
        for (int q = -1; q <= 1; q += 2) {
            g.bone(q < 0 ? "foot0" : "foot1", q * 2.7, 0, -2.4).box(0, 0, 0, 2, 2, 6, "#b4cbee");
            g.box(q * 1.7, 0, 2.6, 1.5, 3.5, 1.5, l);
        }
        var h = g.bone("head", 0, 6.4, 3.4);
        h.box(0, 0, .6, 7, 6, 6, l, o().front(eye(eye(p(), 2, 5), 10, 5).a(6, 8, 2, 1, "#e8798f").a(6, 1, 3, 1, gold).a(5, 2, 2, 2, gold).a(6, 4, 3, 1, gold).a(1, 9, 2, 1, pink).a(11, 9, 2, 1, pink)));
        for (int q = -1; q <= 1; q += 2) h.bone(q < 0 ? "ear0" : "ear1", q * 1.8, 5.8, 0, at(0, 0, -q * .12)).box(0, 0, 0, 2, 7.5, 1, c, o().front(p().a(1, 2, 2, 11, pink)));
        lids(h, 7, 6, 0, 3.6, l, at(2, 5), at(10, 5));
        return m;
    }

    /** A crystal of boxes, shining and still outlined: a shaft, a shoulder and a point. */
    static void crystal(Bone par, String name, double x, double y, double z, double r, double h, String c, String pale, double[] rot) {
        var g = lit(par.bone(name, x, y, z, rot));
        double w = r * 1.75;
        var edge = o().all(p().a(1, 0, 1, (int) (h * 2), pale));
        g.box(0, 0, 0, w, h, w, c, edge).box(0, h, 0, w * .68, r * .9, w * .68, c, o().all(p().a(0, 0, 1, 9, pale))).box(0, h + r * .85, 0, w * .36, r * .6, w * .36, pale);
    }

    static Model snail() {
        var m = model("snail");
        String c = "#d9b8e6";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 0, -.5, 6, 2.5, 16, c, o().side(p().a(0, 3, 32, 2, "#c19ad2"))).box(0, 0, -9.4, 4, 1.5, 3, c);
        var n = g.bone("neck", 0, 1.6, 6);
        n.box(0, 0, 0, 5, 6.5, 4.5, c, o().front(p().a(2, 8, 1, 1, INK).a(3, 9, 4, 1, INK).a(7, 8, 1, 1, INK).a(0, 6, 2, 2, "#f0a0c4").a(8, 6, 2, 2, "#f0a0c4")));
        for (int q = -1; q <= 1; q += 2) {
            var a = n.bone(q < 0 ? "stalk0" : "stalk1", q * 1.5, 6.2, .4, at(.1, 0, -q * .16));
            a.box(0, 0, 0, 1, 3.4, 1, c).box(0, 3.2, .2, 2.5, 2.5, 2.5, "#ffffff", o().front(p().a(2, 1, 2, 3, INK)));
            lids(a, q < 0 ? 0 : 1, 2.5, 2.5, 3.2, 1.45, c, 1.1, at(2, .5));
        }
        var s = g.bone("shell", 0, 2.4, -2.2);
        s.box(0, 0, 0, 7, 2, 8, "#6a45ae");
        crystal(s, "crystal0", 0, 1, 0, 2.7, 8, "#c9b0f8", "#f0e8ff", null);
        crystal(s, "crystal1", -2.4, 1, 1, 2, 5, "#a884ec", "#d4c0fa", at(.12, 0, .5));
        crystal(s, "crystal2", 2.4, 1, .6, 2, 5.4, "#a884ec", "#d4c0fa", at(.1, 0, -.5));
        crystal(s, "crystal3", 0, 1, 3.2, 1.8, 3.8, "#e9deff", "#ffffff", at(.6, 0, 0));
        crystal(s, "crystal4", 0, 1, -3, 2, 4.6, "#8a63d2", "#c0a4f4", at(-.55, 0, 0));
        crystal(s, "crystal5", -2.2, .8, -2.6, 1.5, 3, "#8a63d2", "#c0a4f4", at(-.5, 0, .6));
        crystal(s, "crystal6", 2.3, .8, -2.4, 1.5, 3.2, "#c9b0f8", "#f0e8ff", at(-.4, 0, -.6));
        return m;
    }

    static Model fox() {
        var m = model("fox");
        String c = "#2f4a8c", l = "#3a5cab", w = "#f4f1e6", y = "#f2c84b";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 4.6, -1, 5.5, 5.5, 10.5, c, o().front(p().a(2, 3, 7, 8, w)).side(p().a(0, 8, 22, 3, "#263c74")));
        legs(g, at(-1.7, 1.7), at(2.8, -4.8), 5, 2, 5, "#1f2f5e");
        var h = g.bone("head", 0, 9, 4.8);
        h.box(0, 0, .8, 7.5, 6, 5.5, l, o().front(eye(eye(p(), 2, 4), 11, 4).a(0, 8, 5, 4, w).a(10, 8, 5, 4, w)).side(p().a(0, 8, 5, 4, w)))
                .box(0, .2, 4.4, 3, 2.5, 3, w, o().front(p().a(2, 0, 2, 2, INK)).top(p().a(1, 0, 4, 3, l)));
        for (int q = -1; q <= 1; q += 2) h.box(q * 2.6, 5.8, .4, 2.2, 3.5, 1.5, y, o().front(p().a(1, 2, 2, 5, INK)));
        var t0 = g.bone("tail0", 0, 9, -5.8, at(-.9, 0, 0));
        t0.box(0, 0, 0, 2.5, 5.4, 2.5, c);
        var t1 = t0.bone("tail1", 0, 4.8, 0, at(1.5, 0, 0));
        t1.box(0, 0, 0, 3, 5.4, 3, l);
        lit(t1.bone("tail2", 0, 4.8, 0, at(-1.5, 0, 0))).box(0, 0, 0, 2.7, 5.6, 2.7, y, o().all(p().a(0, 0, 6, 1, "#fff0a8").a(0, 9, 6, 2, "#d99a2a")));
        lids(h, 7.5, 6, 0, 3.55, l, at(2, 4), at(11, 4));
        return m;
    }

    static Model owl() {
        var m = model("owl");
        String c = "#fbf4df", e = "#e9d9b2", n = "#9a8860", red = "#c0392b", beak = "#e2a23e";
        var b = m.root.bone("g", 0, 0, 0).bone("b", 0, 5, 0);
        var front = p();
        for (int y = 12; y < 20; y += 3) front.a(2, y, 4, 1, n).a(12, y, 4, 1, n);
        front.a(7, 11, 4, 2, e).a(6, 13, 6, 3, e).a(5, 16, 8, 6, e);
        b.box(0, 0, 0, 9, 11, 6.5, c, o().front(front).side(p().a(2, 8, 8, 1, n).a(2, 11, 7, 1, n).a(2, 14, 8, 1, n).a(2, 17, 5, 1, n)).back(p().a(3, 5, 12, 1, n).a(3, 8, 10, 1, n).a(3, 11, 12, 1, n).a(3, 14, 9, 1, n)));
        for (int q = -1; q <= 1; q += 2) {
            b.box(q * 3.6, 10.4, 0, 2.5, 3, 4, c, o().r(0, 0, -q * .35));
            b.box(q * 2.3, 5.8, 3.4, 4, 4, 1, red, o().front(p().a(2, 2, 4, 4, "#ffffff").a(q < 0 ? 4 : 2, 3, 2, 3, INK)));
            b.box(q * 2, -1.2, 1, 2, 1.5, 2, beak);
        }
        b.box(0, 7.2, 3.6, 1, 1, 1, red).box(0, 4.6, 3.6, 1.5, 2, 1.5, beak);
        for (int q = -1; q <= 1; q += 2) {
            var a = b.bone(q < 0 ? "wing0" : "wing1", q * 4.5, 8.6, 0);
            var ink = p().a(1, 2, 10, 1, n).a(1, 5, 8, 1, n);
            a.box(q * 3.2, -4.6, 0, 6.5, 5, 1, e, o().front(ink).back(ink)).box(q * 6.4, -2.6, 0, 4, 3, 1, c);
        }
        for (int q = -1; q <= 1; q += 2) lids(b, q < 0 ? 0 : 1, 9, 11, 0, 3.95, "#f3e6c4", 1, at(q < 0 ? 4.4 : 11.6, 8));
        var page = b.bone("page", 0, 1.4, 6.4, at(-.75, 0, 0));
        var words = p().a(1, 2, 6, 1, n).a(1, 4, 5, 1, n).a(1, 6, 6, 1, n);
        for (int q = -1; q <= 1; q += 2) page.box(q * 2.1, 0, 0, 4, 4.5, .5, c, o().r(0, q * -.25, 0).all(words));
        var pl = m.root.bone("plane", 0, 9, 0);
        for (int q = -1; q <= 1; q += 2) for (int i = 0; i < 4; i++) pl.box(q * (.5 + i * .55), .3 + i * .12, 4.5 - i * 3.5, 1.2 + i * 1.1, .5, 3.6, q < 0 ? c : e);
        for (int i = 0; i < 3; i++) pl.box(0, -.6 - i * .7, 1.5 - i * 2, .5, 1 + i * .7, 5 - i * .6, e);
        return m;
    }

    static Model drake() {
        var m = model("drake");
        String c = "#d8483c", d = "#a82b26", y = "#f7e3b8", o = "#f0a030";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 2.4, -1, 7.5, 7, 8.5, c, o().front(p().a(3, 3, 9, 11, y).a(3, 6, 9, 1, "#d8b982").a(3, 9, 9, 1, "#d8b982")).side(p().a(0, 11, 18, 3, d)));
        legs(g, at(-2.6, 2.6), at(2, -4), 3, 3, 3, d);
        var h = g.bone("head", 0, 8.6, 3.4);
        h.box(0, 0, .8, 8.5, 7, 7, c, o().front(eye(eye(p(), 2, 4), 13, 4)).top(p().a(6, 2, 5, 10, d)))
                .box(0, .2, 5.4, 5.5, 3.5, 3, "#e8705e", o().front(p().a(2, 1, 2, 1, INK).a(7, 1, 2, 1, INK).a(1, 5, 9, 1, INK)));
        for (int q = -1; q <= 1; q += 2) h.bone(q < 0 ? "horn0" : "horn1", q * 2.6, 6.6, -.6, at(-.5, 0, -q * .25)).box(0, 0, 0, 1.5, 2.5, 1.5, y).box(0, 2.4, 0, 1, 1.5, 1, y);
        g.box(0, 9.2, -3.6, 1.5, 2, 2, o).box(0, 9.2, -.6, 1.5, 2, 2, o);
        for (int q = -1; q <= 1; q += 2) {
            var a = g.bone(q < 0 ? "wing0" : "wing1", q * 3.6, 8.6, -1.6);
            var ribs = p().a(q < 0 ? 9 : 0, 0, 1, 8, d).a(q < 0 ? 4 : 5, 0, 1, 8, d);
            a.box(q * 2.6, 0, 0, 5, 3.5, 1, o, o().front(ribs).back(ribs)).box(q * 2, 3.4, 0, 4, 1.5, 1.2, d).box(q * 5.6, 1, 0, 2, 2.5, 1, o);
        }
        var t1 = g.bone("tail1", 0, 4.6, -5, at(-1.7, 0, 0));
        t1.box(0, 0, 0, 3.5, 4.5, 3.5, c);
        var t2 = t1.bone("tail2", 0, 4.2, 0, at(.5, 0, 0));
        t2.box(0, 0, 0, 2.5, 4.5, 2.5, c);
        t2.bone("tail3", 0, 4.4, 0, at(.4, 0, 0)).box(0, 0, 0, 3.5, 3, 1.5, o).box(0, 2.6, 0, 2, 1.5, 1, o);
        lids(h, 8.5, 7, 0, 4.3, c, at(2, 4), at(13, 4));
        return m;
    }

    static Model jelly() {
        var m = model("jelly");
        String c = "#f0883a", y = "#e8bd45", pale = "#ffb45c";
        var b = m.root.bone("g", 0, 0, 0).bone("b", 0, 11, 0);
        var ribs = p();
        var front = p();
        for (int x = 0; x < 24; x += 6) { ribs.a(x, 0, 3, 18, pale); front.a(x, 0, 3, 18, pale); }
        front.a(6, 7, 3, 5, INK).a(15, 7, 3, 5, INK).a(6, 7, 1, 1, "#ffffff").a(15, 7, 1, 1, "#ffffff").a(10, 12, 4, 1, INK).a(9, 11, 1, 1, INK).a(14, 11, 1, 1, INK);
        b.box(0, 0, 0, 12, 9, 12, c, o().all(ribs).front(front)).box(0, 9, 0, 9, 2, 9, pale).box(0, 10.8, 0, 5, 1.5, 5, y).box(0, -1.2, 0, 13, 1.5, 13, y).box(0, 12.2, 0, 1, 2, 1, "#8c4a24");
        double[][] at = {{-4, -4}, {4, -4}, {-4, 4}, {4, 4}, {0, -4.4}, {0, 4.4}, {-4.4, 0}, {4.4, 0}};
        for (int i = 0; i < 8; i++) {
            var r = b.bone("ribbon" + i + "a", at[i][0], -1, at[i][1]);
            for (int j = 0; j < 4; j++) {
                r.box(0, -2.6, 0, 1.5, 2.6, .5, i % 2 > 0 ? "#e86ea0" : "#f2c84b");
                if (j < 3) r = r.bone("ribbon" + i + (char) ('b' + j), 0, -2.5, 0);
            }
        }
        for (int i = 0; i < 3; i++) lit(m.root.bone("mini" + i, 0, 14, 0)).box(0, 0, 0, 4, 4.5, 4, pale, o().all(p().a(1, 0, 1, 9, "#ffd9a0").a(5, 0, 1, 9, "#ffd9a0"))).box(0, 4.4, 0, 2.5, 1, 2.5, y).box(0, -.8, 0, 2.5, 1, 2.5, y);
        lids(b, 0, 12, 9, 0, 6, "#f79a48", 1.25, at(6.5, 7.5), at(15.5, 7.5));
        return m;
    }

    /** Bones that only show during a trick or an idle, so not in the pictures. */
    static boolean extra(Bone b) {
        for (var up = b; up != null; up = up.parent) if (up.name.matches("lid\\d|yarn|flower|page|plane|mini\\d")) return true;
        return false;
    }

    public static void main(String[] args) throws Exception {
        var all = new ArrayList<BufferedImage>();
        for (Supplier<Model> make : List.<Supplier<Model>>of(MakePets::cat, MakePets::sprout, MakePets::rabbit, MakePets::snail, MakePets::fox, MakePets::owl, MakePets::drake, MakePets::jelly)) {
            var m = make.get().pack();
            m.export();
            m.bones.removeIf(MakePets::extra);
            png(m.picture(48, -32, 14, 0, true), ASSETS.resolve("textures/gui/pet/" + m.name + ".png"));
            all.add(m.picture(400, -32, 14, 0, false));
        }
        if (args.length == 0) return;
        var sheet = new BufferedImage(1680, 840, BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        g.setColor(new Color(0x9db8a0));
        g.fillRect(0, 0, 1680, 840);
        for (int i = 0; i < 8; i++) g.drawImage(all.get(i), i % 4 * 420 + 10, i / 4 * 420 + 10, null);
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
