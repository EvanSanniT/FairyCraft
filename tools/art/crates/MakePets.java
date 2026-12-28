import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Makes the eight pets of the gem shop, the eight of the Mystery Egg and the egg with the kit of MakeCrates.java: models, textures and the pictures on the My Look page. The shapes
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

    // ---------------------------------------------------------------- the pets of the Mystery Egg

    static Model pup() {
        var m = model("pup");
        String c = "#8d6f58", l = "#d9bf9c", iron = "#9aa4b2", dark = "#5d6675", red = "#c8433a";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 3.6, -1, 6, 5.5, 9.5, c, o().front(p().a(2, 4, 8, 7, l)).side(p().a(0, 8, 19, 3, l)));
        legs(g, at(-1.9, 1.9), at(2.4, -4.4), 3.8, 2.4, 3.8, l, l, c, c);
        g.box(0, 8.8, -.6, 6.6, 1, 6, iron, o().top(p().a(1, 1, 1, 1, dark).a(11, 1, 1, 1, dark).a(1, 10, 1, 1, dark).a(11, 10, 1, 1, dark)));
        g.box(0, 6.6, 3.9, 6.6, 1.6, 1.6, red).box(0, 5.4, 4.9, 1.6, 1.6, .8, "#f0c040");
        var h = g.bone("head", 0, 7.6, 4.4);
        h.box(0, 0, 1, 7.5, 6.5, 6, c, o().front(eye(eye(p().a(5, 0, 5, 13, l), 2, 4), 11, 4)))
                .box(0, .2, 4.8, 3.6, 2.6, 2.4, l, o().front(p().a(2, 0, 3, 2, INK).a(3, 3, 1, 2, INK)));
        h.box(0, 5.4, .6, 8.1, 2, 6.6, iron, o().front(p().a(7, 0, 2, 4, dark)).top(p().a(7, 0, 2, 13, dark)));
        for (int q = -1; q <= 1; q += 2) h.bone(q < 0 ? "ear0" : "ear1", q * 3.6, 6, .2, at(0, 0, -q * 2.5)).box(0, 0, 0, 1.4, 4, 2.6, "#6b5140");
        var t = g.bone("tail1", 0, 8, -5.4, at(-.7, 0, 0));
        t.box(0, 0, 0, 1.6, 4.2, 1.6, c).box(0, 4, 0, 1.4, 1.4, 1.4, l);
        lids(h, 7.5, 6.5, 0, 4, c, at(2, 4), at(11, 4));
        return m;
    }

    static Model golem() {
        var m = model("golem");
        String c = "#9b9488", d = "#746e66", moss = "#7da352", glow = "#7fe0f0";
        var g = m.root.bone("g", 0, 0, 0);
        for (int q = -1; q <= 1; q += 2) g.bone(q < 0 ? "leg0" : "leg1", q * 2.2, 3, 0).box(0, -3, 0, 3, 3.4, 3.4, d);
        var b = g.bone("b", 0, 3, 0);
        b.box(0, 0, 0, 9, 7, 6.5, c, o().front(p().a(0, 11, 4, 3, d).a(13, 1, 4, 2, d)).side(p().a(2, 3, 5, 2, d)).back(p().a(3, 5, 7, 3, d)).top(p().a(0, 0, 8, 7, moss).a(8, 0, 5, 4, moss)));
        lit(b.bone("core", 0, 2.2, 3.2)).box(0, 0, 0, 2.6, 2.6, .8, glow, o().all(p().a(1, 1, 2, 2, "#ffffff")));
        var h = b.bone("head", 0, 7, .6);
        h.box(0, 0, 0, 6, 4.6, 5.4, c, o().front(p().a(1, 1, 10, 1, d)).top(p().a(0, 4, 7, 6, moss)));
        lit(h.bone("eyes", 0, 1.8, 2.7)).box(-1.5, 0, 0, 1.3, 1.3, .5, glow).box(1.5, 0, 0, 1.3, 1.3, .5, glow);
        var s = h.bone("sprig", 1.2, 4.4, -.4);
        s.box(0, 0, 0, .8, 2, .8, "#4e8a3a").box(-.9, 1.6, 0, 2, 1, 1, moss).box(.9, 2, 0, 2, 1, 1, "#97c066");
        for (int q = -1; q <= 1; q += 2) {
            var a = b.bone(q < 0 ? "arm0" : "arm1", q * 5.4, 6, 0);
            a.box(q * .5, -4, 0, 2.6, 4.6, 3, d).box(q * .7, -7.4, 0, 3.6, 3.8, 4, c, o().top(p().a(0, 0, 4, 3, moss)));
        }
        for (int i = 0; i < 2; i++) h.bone("lid" + i, i == 0 ? -1.5 : 1.5, 1.7, 3).box(0, 0, 0, 1.6, 1.6, .35, d, o().noink());
        return m;
    }

    static Model mimic() {
        var m = model("mimic");
        String wood = "#a4622f", dark = "#6f3f1d", gold = "#e8bd45", tongue = "#e0607a", tooth = "#fff8e4";
        var g = m.root.bone("g", 0, 0, 0);
        legs(g, at(-3, 3), at(2, -2), 1.8, 1.8, 1.8, dark);
        var b = g.bone("b", 0, 1.6, 0);
        var planks = p();
        for (int y = 3; y < 10; y += 3) planks.a(0, y, 22, 1, dark);
        b.box(0, 0, 0, 10, 5, 7.5, wood, o().all(planks).top(p().a(1, 1, 18, 13, "#3a1c22")));
        for (int q = -1; q <= 1; q += 2) b.box(q * 4.6, -.1, 0, 1.4, 5.3, 7.9, gold);
        for (int i = 0; i < 4; i++) b.box(-3 + i * 2, 4.9, 3.3, 1, 1.2, .7, tooth);
        b.bone("tongue", 0, 4.9, 1.5).box(0, 0, 1.6, 3.4, .8, 5, tongue, o().top(p().a(3, 0, 1, 10, "#b8425c"))).box(0, -2.4, 3.9, 3.4, 2.8, .8, tongue, o().front(p().a(3, 0, 1, 5, "#b8425c")));
        var l = b.bone("lid", 0, 5.4, -3.6, at(-.35, 0, 0));
        l.box(0, 0, 3.6, 10, 3.2, 7.5, wood, o().all(p().a(0, 3, 22, 1, dark)).front(eye(eye(p(), 5, 1), 13, 1))).box(0, 3, 3.6, 8.4, 1.2, 6, wood);
        for (int q = -1; q <= 1; q += 2) l.box(q * 4.6, -.1, 3.6, 1.4, 3.5, 7.9, gold);
        for (int i = 0; i < 3; i++) l.box(-2 + i * 2, -1.1, 6.9, 1, 1.2, .7, tooth);
        l.box(0, 0, 7.4, 1.8, 1.8, .8, gold);
        for (int i = 0; i < 3; i++) b.bone("coin" + i, 0, 5, 0).box(0, 0, 0, 2, 2, .6, "#ffd75a", o().mid().all(p().a(1, 1, 1, 2, "#c98f1e")));
        lids(l, 10, 3.2, 0, 7.35, wood, at(5, 1), at(13, 1));
        return m;
    }

    static Model lamb() {
        var m = model("lamb");
        String w = "#f7fbff", s = "#d5e6f6", face = "#5b6a86", gold = "#f0c040";
        var b = m.root.bone("g", 0, 0, 0).bone("b", 0, 4.4, 0);
        b.box(0, 0, -.6, 8, 6, 9, w, o().side(p().a(0, 9, 18, 3, s)).front(p().a(0, 9, 16, 3, s)).back(p().a(0, 9, 16, 3, s)));
        double[][] puffs = {{-3.4, 3.4, 2}, {3.4, 3.4, 2}, {-3.4, 3, -3}, {3.4, 3, -3}, {0, 4.6, -.4}, {-4, .8, -.6}, {4, .8, -.6}, {0, 1.6, -5}};
        for (int i = 0; i < puffs.length; i++) b.box(puffs[i][0], puffs[i][1], puffs[i][2], 3.8, 3.4, 4.2, i % 2 == 0 ? w : "#eaf4fd");
        for (int i = 0; i < 4; i++) b.bone("leg" + i, i % 2 == 0 ? -2.2 : 2.2, .4, i < 2 ? 2 : -3).box(0, -2.8, 0, 1.6, 3, 1.6, face);
        var h = b.bone("head", 0, 4, 4.4);
        h.box(0, -1.4, 1.2, 5.5, 5.5, 4, face, o().front(p().a(1, 4, 3, 4, "#ffffff").a(2, 5, 2, 3, INK).a(7, 4, 3, 4, "#ffffff").a(7, 5, 2, 3, INK).a(5, 8, 1, 1, "#f3b6cb").a(1, 8, 2, 1, "#c98fae").a(8, 8, 2, 1, "#c98fae")))
                .box(0, 3, 1, 6.4, 2.6, 4.8, w).box(-1.6, 4.8, 1.2, 2.6, 1.6, 3, w).box(1.6, 5, .8, 2.6, 1.6, 3, "#eaf4fd");
        for (int q = -1; q <= 1; q += 2) h.bone(q < 0 ? "ear0" : "ear1", q * 2.8, 2.6, .8, at(0, 0, -q * 1.9)).box(0, 0, 0, 1.6, 3, 1, face);
        h.box(0, -2.4, 1.6, 2, 2, 2, gold);
        lids(h, 5.5, 5.5, -1.4, 3.2, face, at(1.4, 4.4), at(7, 4.4));
        return m;
    }

    static Model turtle() {
        var m = model("turtle");
        String skin = "#6fc3b0", sd = "#4a9c8c", shell = "#2f6fa8", rim = "#e9dcb0", light = "#58a7d6";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 1.2, -.4, 8.6, 2, 9.4, rim);
        var top = p().a(5, 5, 7, 7, light).a(1, 1, 3, 5, light).a(13, 1, 3, 5, light).a(1, 12, 3, 4, light).a(13, 12, 3, 4, light);
        var s = g.bone("shell", 0, 3, -.4);
        s.box(0, 0, 0, 8, 2.6, 8.6, shell, o().side(p().a(2, 1, 4, 3, light).a(10, 1, 4, 3, light)).top(top)).box(0, 2.4, 0, 5.6, 1.8, 6, shell, o().top(p().a(3, 3, 5, 6, light)));
        s.box(-1.4, 4, .6, 1.4, 1.6, 1.4, "#f58fa5").box(-1.4, 5.4, .6, 2.4, 1, 1.2, "#ffb3c2").box(1.6, 4, -1.2, 1.6, 1.2, 1.6, "#f6d36a");
        for (int i = 0; i < 4; i++) g.bone("leg" + i, i % 2 == 0 ? -3.8 : 3.8, 1.8, i < 2 ? 3 : -3.4).box(i % 2 == 0 ? -.8 : .8, -1.8, 0, 3, 1.6, 2.4, skin, o().top(p().a(1, 1, 2, 2, sd)));
        var h = g.bone("head", 0, 2.6, 4.2);
        h.box(0, -.4, 1.8, 5, 4.6, 4.4, skin, o().front(eye(eye(p().a(4, 7, 2, 1, INK).a(1, 6, 2, 1, "#f3a5ae").a(8, 6, 1, 1, "#f3a5ae"), 1, 2), 7, 2)).top(p().a(3, 2, 4, 4, sd)));
        g.bone("tail1", 0, 2, -5, at(-1.9, 0, 0)).box(0, 0, 0, 1.4, 2.4, 1, skin);
        var b = lit(m.root.bone("bubble", 0, 0, 0));
        b.box(0, 0, 0, 3.4, 3.4, 3.4, "#bfeaff", o().mid().all(p().a(1, 1, 2, 1, "#ffffff").a(1, 2, 1, 1, "#ffffff")));
        lids(h, 5, 4.6, -.4, 4, skin, at(1, 2), at(7, 2));
        return m;
    }

    static Model penguin() {
        var m = model("penguin");
        String c = "#2f3c58", w = "#f6f3ea", beak = "#f0a030", bag = "#b0713a", red = "#c8433a";
        var g = m.root.bone("g", 0, 0, 0);
        for (int q = -1; q <= 1; q += 2) g.bone(q < 0 ? "leg0" : "leg1", q * 1.9, 1, .4).box(0, -1, .5, 2.6, 1.1, 3.6, beak);
        var b = g.bone("b", 0, .9, 0);
        b.box(0, 0, 0, 7.4, 7.4, 6, c, o().front(p().a(2, 1, 11, 13, w)));
        b.box(0, 6.6, 0, 7.9, 1.6, 6.6, red).box(2.2, 4.2, 3.4, 1.8, 3, .8, red);
        var bg = b.bone("bag", -3.9, 1, -.2);
        bg.box(-1, 0, 0, 2.2, 3.6, 4.4, bag, o().side(p().a(0, 0, 9, 3, "#8a5528").a(4, 3, 1, 2, "#f0c040")));
        b.box(0, 3.4, 0, 7.7, 1, 6.3, "#8a5528", o().r(0, 0, -.5).noink());
        var h = b.bone("head", 0, 7.8, 0);
        h.box(0, 0, .3, 7, 6, 6, c, o().front(eye(eye(p().a(1, 3, 12, 8, w).a(6, 2, 2, 3, c), 3, 5), 9, 5).a(1, 9, 2, 1, "#f3b6a0").a(11, 9, 2, 1, "#f3b6a0")))
                .box(0, 1.4, 3.8, 2.6, 1.5, 1.8, beak);
        h.box(0, 5.8, .1, 6, 1.8, 5.4, "#3a6fc4", o().front(p().a(5, 0, 2, 3, "#f0c040"))).box(0, 5.6, 3.4, 5, .8, 1.8, "#2b549a");
        for (int q = -1; q <= 1; q += 2) b.bone(q < 0 ? "wing0" : "wing1", q * 3.7, 6.4, 0, at(0, 0, q * .15)).box(q * .5, -5, 0, 1, 5.2, 3, c);
        var letter = m.root.bone("letter", 0, 8, 7);
        letter.box(0, 0, 0, 4, 2.8, .5, "#fffaf0", o().mid().front(p().a(3, 2, 2, 2, red)));
        lids(h, 7, 6, 0, 3.3, w, at(3, 5), at(9, 5));
        return m;
    }

    static Model bat() {
        var m = model("bat");
        String c = "#4b3a78", l = "#6a54a4", in = "#e59ac0", star = "#ffe38a";
        var b = m.root.bone("g", 0, 0, 0).bone("b", 0, 7, 0);
        b.box(0, 0, 0, 7.5, 7, 6, c, o().front(eye(eye(p().a(3, 8, 9, 6, l).a(6, 7, 3, 1, INK).a(5, 8, 1, 2, "#ffffff").a(9, 8, 1, 2, "#ffffff"), 2, 3), 11, 3)).back(p().a(4, 4, 2, 2, star).a(9, 7, 1, 1, star).a(6, 10, 1, 1, star)).top(p().a(3, 5, 1, 1, star).a(10, 8, 1, 1, star)));
        for (int q = -1; q <= 1; q += 2) {
            b.bone(q < 0 ? "ear0" : "ear1", q * 2.4, 6.6, 0, at(0, 0, -q * .25)).box(0, 0, 0, 2.6, 4, 1.4, c, o().front(p().a(1, 3, 3, 5, in)));
            b.box(q * 1.6, -1.2, 0, 1.2, 1.4, 1.6, l);
            var a = b.bone(q < 0 ? "wing0" : "wing1", q * 3.6, 5, -.6);
            var bones = p().a(q < 0 ? 5 : 4, 0, 1, 10, c);
            a.box(q * 2.4, -3.6, 0, 5, 5, .8, l, o().front(bones).back(bones));
            a.bone(q < 0 ? "tip0" : "tip1", q * 4.8, 0, 0).box(q * 2.2, -2.6, 0, 4.6, 4, .7, l, o().front(bones).back(bones)).box(q * .2, 1.2, 0, 1, 1.4, 1, "#f1e6c8");
        }
        var s = lit(b.bone("moon", 0, 12, 0));
        s.box(0, 0, 0, 1.4, 4, 1.2, star).box(1.1, 3.2, 0, 1.6, 1.4, 1.2, star).box(1.1, -.6, 0, 1.6, 1.4, 1.2, star);
        lids(b, 7.5, 7, 0, 3, c, at(2, 3), at(11, 3));
        return m;
    }

    static Model chicken() {
        var m = model("chicken");
        String w = "#fbf8ef", s = "#e4dccb", red = "#d2382f", beak = "#f0b03a";
        var g = m.root.bone("g", 0, 0, 0);
        for (int q = -1; q <= 1; q += 2) g.bone(q < 0 ? "leg0" : "leg1", q * 1.5, 3, 0).box(0, -3, 0, 1, 3.2, 1, beak).box(0, -3, .8, 2, .7, 2.4, beak);
        var b = g.bone("b", 0, 2.8, 0);
        b.box(0, 0, -.6, 6, 5.6, 7.5, w, o().side(p().a(0, 8, 15, 3, s)).front(p().a(0, 9, 12, 2, s)));
        var h = b.bone("head", 0, 4.4, 2.8);
        h.box(0, 0, .4, 4.4, 5.4, 4, w, o().front(p().a(1, 3, 2, 3, INK).a(1, 3, 1, 1, "#ffffff").a(6, 3, 2, 3, INK).a(6, 3, 1, 1, "#ffffff")))
                .box(0, 1.8, 2.9, 2.4, 1.3, 1.8, beak).box(0, .4, 2.7, 1.4, 1.6, .8, red);
        for (int i = 0; i < 3; i++) h.box(0, 5.2, 1.6 - i * 1.3, 1, i == 1 ? 2 : 1.4, 1.2, red);
        for (int q = -1; q <= 1; q += 2) b.bone(q < 0 ? "wing0" : "wing1", q * 3, 4.6, -.4).box(q * .5, -3.4, 0, 1, 3.6, 5, s);
        var t = b.bone("tail1", 0, 4.6, -4, at(-.7, 0, 0));
        t.box(0, 0, 0, 3.6, 3.6, 1.2, w).box(0, 3, 0, 2.2, 1.6, 1.2, s);
        lit(m.root.bone("crown", 0, 0, 0)).box(0, 0, 0, 3.6, 1, 3.4, "#ffd75a", o().mid()).box(-1.4, .9, 1.2, .9, 1.2, .9, "#ffd75a").box(1.4, .9, 1.2, .9, 1.2, .9, "#ffd75a").box(0, .9, 1.2, .9, 1.7, .9, "#ffd75a");
        lids(h, 4.4, 5.4, 0, 2.4, w, at(1, 3), at(6, 3));
        return m;
    }

    /** The Mystery Egg itself, for the moment it hatches: a bowl and a cap that part along a jagged crack. */
    static Model egg() {
        var m = model("egg");
        String c = "#f3e6cf", spot = "#8e6fd0", spot2 = "#4fb6a8", in = "#fffaf0";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 0, 0, 5, 1.2, 5, c).box(0, 1, 0, 7.6, 5.2, 7.6, c, o().all(p().a(2, 3, 4, 3, spot).a(9, 5, 3, 3, spot2)).top(p().a(1, 1, 13, 13, in)));
        for (int i = 0; i < 4; i++) g.box(-2.85 + i * 1.9, 6, 3.3, 1, .9, 1, c).box(-2.85 + i * 1.9, 6, -3.3, 1, .9, 1, c);
        var cap = m.root.bone("cap", 0, 6.15, 0);
        cap.box(0, 0, 0, 7.8, 2.6, 7.8, c, o().all(p().a(8, 0, 4, 3, spot))).box(0, 2.4, 0, 6, 1.8, 6, c, o().all(p().a(2, 1, 3, 2, spot2))).box(0, 4, 0, 3.6, 1, 3.6, c, o().top(p().a(2, 2, 3, 3, spot)));
        return m;
    }

    /** Bones that only show during a trick or an idle, so not in the pictures. */
    static boolean extra(Bone b) {
        for (var up = b; up != null; up = up.parent) if (up.name.matches("lid\\d|yarn|flower|page|plane|mini\\d|coin\\d|bubble|letter|crown")) return true;
        return false;
    }

    public static void main(String[] args) throws Exception {
        var all = new ArrayList<BufferedImage>();
        for (Supplier<Model> make : List.<Supplier<Model>>of(MakePets::cat, MakePets::sprout, MakePets::rabbit, MakePets::snail, MakePets::fox, MakePets::owl, MakePets::drake, MakePets::jelly,
                MakePets::pup, MakePets::golem, MakePets::mimic, MakePets::lamb, MakePets::turtle, MakePets::penguin, MakePets::bat, MakePets::chicken, MakePets::egg)) {
            var m = make.get().pack();
            m.export();
            if (m.name.equals("egg")) {
                png(m.picture(32, -28, 14, 12, true), ASSETS.resolve("textures/item/mystery_egg.png"));
                all.add(m.picture(400, -32, 14, 0, false));
                continue;
            }
            m.bones.removeIf(MakePets::extra);
            png(m.picture(48, -32, 14, 0, true), ASSETS.resolve("textures/gui/pet/" + m.name + ".png"));
            all.add(m.picture(400, -32, 14, 0, false));
        }
        if (args.length == 0) return;
        var sheet = new BufferedImage(1680, 2100, BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        g.setColor(new Color(0x9db8a0));
        g.fillRect(0, 0, 1680, 2100);
        for (int i = 0; i < all.size(); i++) g.drawImage(all.get(i), i % 4 * 420 + 10, i / 4 * 420 + 10, null);
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
