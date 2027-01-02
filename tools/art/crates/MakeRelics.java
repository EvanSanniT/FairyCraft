import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Makes the ten numbered relics (docs/magic/relics.md) with the kit of MakeCrates.java: the model that floats over whoever
 * shows one off, and the item picture. All art is made here by code.
 *
 *   javac -d build/art tools/art/crates/MakeCrates.java tools/art/crates/MakeRelics.java
 *   java -cp build/art MakeRelics [sheet.png]
 *
 * Then run python3 tools/art/settle.py, so that no two faces of a model flicker through each other.
 */
public class MakeRelics extends MakeCrates {
    static final String GOLD = "#e8bd45", DEEP = "#b8862a", PALE = "#ffe48a";

    static Model model(String name) {
        var m = new Model(name);
        m.folder = "relic";
        return m;
    }

    static Bone lit(Bone b) {
        b.glow = b.lined = true;
        return b;
    }

    static Model crown() {
        var m = model("crown");
        var g = m.root;
        String bone = "#efe4cc", dark = "#5b2f4a", ruby = "#d8374f";
        for (int s = -1; s <= 1; s += 2) {
            g.box(s * 4.5, 2, 0, 1.5, 3, 10.5, GOLD, o().side(p().a(0, 5, 22, 1, DEEP)));
            g.box(0, 2, s * 4.5, 10.5, 3, 1.5, GOLD, o().all(p().a(0, 5, 22, 1, DEEP)));
        }
        g.box(0, 2.4, 0, 8, 2, 8, dark);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && z == 0) continue;
            boolean tall = x == 0 || z == 0;
            g.box(x * 4.5, 5, z * 4.5, 1.8, tall ? 3 : 2, 1.8, GOLD).box(x * 4.5, tall ? 8 : 7, z * 4.5, 1.2, tall ? 2.6 : 1.8, 1.2, bone);
        }
        lit(g.bone("gem", 0, 2.6, 5.3)).box(0, 0, 0, 2.6, 2, .8, ruby, o().all(p().a(1, 1, 2, 1, "#ff9aa6")));
        return m;
    }

    static Model compass() {
        var m = model("compass");
        var g = m.root.bone("g", 0, 7, 0, new double[]{1.2, 0, 0});
        g.box(0, -1, 0, 11, 2, 8, DEEP).box(0, -1.04, 0, 8, 2, 11, DEEP).box(0, 0, 0, 10, 1.2, 7, GOLD).box(0, .04, 0, 7, 1.2, 10, GOLD);
        g.box(0, 1, 0, 8, .6, 6, "#f4ecd8", o().top(p().a(7, 1, 2, 2, "#3a2f4a").a(7, 9, 2, 2, "#3a2f4a").a(1, 5, 2, 2, "#3a2f4a").a(13, 5, 2, 2, "#3a2f4a"))).box(0, .95, 0, 6, .6, 8, "#f4ecd8");
        var n = lit(g.bone("needle", 0, 1.8, 0, new double[]{0, .7, 0}));
        n.box(0, 0, 2, 1.2, .8, 4, "#e0485a").box(0, 0, -2, 1.2, .8, 4, "#6fc6f0").box(0, 0, 0, 1.8, 1.2, 1.8, PALE);
        g.box(0, -.8, -6.4, 2.4, 1.6, 2, GOLD).box(0, -.5, -8, 1.2, 1.2, 1.6, DEEP);
        return m;
    }

    static Model tooth() {
        var m = model("tooth");
        String ice = "#bfe6fa", white = "#f6f2e6", root = "#d8c69c";
        var g = m.root;
        g.box(0, 6, 0, 7, 5, 6, white, o().front(p().a(2, 2, 3, 3, "#6b5a3c").a(3, 5, 1, 2, "#6b5a3c")));
        g.box(-2, 11, 0, 2.6, 1.6, 4.6, white).box(2, 11, 0, 2.6, 1.6, 4.6, white);
        g.box(-2, 1.6, 0, 2.4, 4.6, 3.6, root).box(2, 2.6, 0, 2.4, 3.6, 3.6, root);
        g.box(0, 7.6, 0, 7.6, 1.6, 6.6, "#c8433a").box(3.4, 9, 2.8, 2, 2.6, 1, "#e0605a").box(4.6, 9.2, 2.6, 2, 1.4, 1, "#c8433a");
        lit(g.bone("ice", -3.2, 10, 1.6, new double[]{0, 0, .5})).box(0, 0, 0, 1.8, 4, 1.8, ice).box(0, 3.8, 0, 1, 1.6, 1, "#ffffff");
        lit(g.bone("ice2", 2.8, 10.6, -2, new double[]{-.3, 0, -.5})).box(0, 0, 0, 1.6, 3, 1.6, ice);
        return m;
    }

    static Model flute() {
        var m = model("flute");
        String wood = "#6b4a3a", dark = "#3a2630", skull = "#e9dfc8";
        var g = m.root.bone("g", 0, 7, 0, new double[]{0, 0, .75});
        g.box(0, -7, 0, 2.6, 11, 2.6, wood, o().front(p().a(2, 4, 2, 2, dark).a(2, 8, 2, 2, dark).a(2, 12, 2, 2, dark).a(2, 16, 2, 2, dark)));
        g.box(0, -7.4, 0, 3.4, 1.4, 3.4, GOLD).box(0, 0, 0, 3.2, 1, 3.2, GOLD);
        g.box(0, 4, 0, 5, 4.4, 4.6, skull, o().front(p().a(1, 2, 3, 3, dark).a(6, 2, 3, 3, dark).a(4, 6, 2, 1, dark))).box(0, 3, .4, 3.4, 1.4, 3.4, skull, o().front(p().a(1, 0, 1, 2, dark).a(3, 0, 1, 2, dark).a(5, 0, 1, 2, dark)));
        lit(g.bone("eyes", 0, 6.2, 2.2)).box(-1.4, 0, 0, .8, .8, .5, "#c07af0").box(1.4, 0, 0, .8, .8, .5, "#c07af0");
        g.box(0, -3.4, 0, 3.2, 2.2, 3.2, "#c9a0dc", o().all(p().a(0, 1, 8, 1, "#8f62b8")));
        return m;
    }

    static Model bolt() {
        var m = model("bolt");
        String iron = "#8c95a6", dark = "#5a6274";
        var g = m.root.bone("g", 0, 7, 0, new double[]{0, 0, -.45});
        g.box(0, 2, 0, 8, 3.6, 5, iron, o().front(p().a(3, 2, 10, 2, dark))).box(0, 2, 0, 5, 3.6, 8, iron).box(0, 5.4, 0, 4, .8, 4, dark);
        for (int i = 0; i < 4; i++) g.box(0, 1 - i * 2, 0, i % 2 == 0 ? 4 : 3.4, 1.4, i % 2 == 0 ? 4 : 3.4, i % 2 == 0 ? iron : dark);
        g.box(0, -6.6, 0, 3, 1.6, 3, "#3c3440");
        lit(g.bone("glow", 0, -5.2, 0)).box(0, -1, 0, 3.6, 1, 3.6, "#ff9a4a", o().all(p().a(1, 0, 2, 1, "#ffe08a")));
        lit(g.bone("rune", 0, 2.8, 4)).box(0, 0, 0, 2, 2, .6, "#7fd0ff");
        return m;
    }

    static Model bell() {
        var m = model("bell");
        String brass = "#5fa08c", light = "#8cc9b0";
        var g = m.root.bone("g", 0, 0, 0);
        g.box(0, 3, 0, 10, 1.8, 10, brass).box(0, 4.6, 0, 8, 4, 8, brass, o().all(p().a(2, 2, 3, 5, light).a(9, 0, 4, 2, light))).box(0, 8.4, 0, 6, 2.4, 6, light, o().all(p().a(1, 2, 4, 2, brass)));
        g.box(0, 10.6, 0, 1.4, 2, 3.4, GOLD);
        g.bone("clapper", 0, 3.4, 0).box(0, -1.8, 0, 2.4, 2.4, 2.4, GOLD);
        g.box(-4, 5, 3.4, 2, 2, 1.6, "#f0899a").box(-4.4, 6.8, 3.4, 3, 1, 1.4, "#ffb0bc").box(3.6, 4.6, 3.8, 2.2, 1.6, 1.2, "#f6e2b0").box(3, 9, -2.6, 1.2, 3, 1.2, "#4f9c4a");
        return m;
    }

    static Model boot() {
        var m = model("boot");
        var g = m.root;
        g.box(0, 1, 1.2, 5, 3.4, 9, GOLD, o().side(p().a(0, 5, 18, 2, DEEP))).box(0, 4, -1.4, 5, 6, 4.4, GOLD, o().front(p().a(3, 2, 4, 1, "#7a4a20").a(3, 5, 4, 1, "#7a4a20").a(3, 8, 4, 1, "#7a4a20")));
        g.box(0, 9.6, -1.4, 6, 1.8, 5.4, PALE).box(0, 0, 1.2, 5.6, 1.2, 9.6, "#7a4a20").box(0, 2.4, 5.4, 3.6, 1.8, 1.4, PALE);
        var f = g.bone("fish", 0, 11, -1.4, new double[]{0, 0, .2});
        f.box(0, 0, 0, 2.6, 3.6, 2, "#5aa9e0", o().front(p().a(1, 2, 1, 2, INK).a(3, 2, 1, 2, INK))).box(0, 3.4, 0, 1.4, 1, 1.2, "#3d86c4");
        return m;
    }

    static Model moon() {
        var m = model("moon");
        String glass = "#8fb6e0", cork = "#a8763c";
        var g = m.root;
        g.box(0, 1, 0, 8, 1.4, 8, "#5f86bc").box(0, 2.2, 0, 9, 1, 9, "#6f97cc");
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) g.box(x * 4, 3, z * 4, 1, 5, 1, glass);
        g.box(0, 7.8, 0, 9, 1.4, 9, glass).box(0, 9, 0, 5, 1.6, 5, glass).box(0, 10.4, 0, 3.6, 2, 3.6, cork).box(0, 9.6, 0, 5.4, .8, 5.4, GOLD);
        var c = lit(g.bone("crescent", -.6, 5.4, 0));
        c.box(0, -2.2, 0, 1.8, 4.4, 1.6, "#ffe9a0").box(1.4, 1.2, 0, 2, 1.4, 1.6, "#fff4cc").box(1.4, -2.6, 0, 2, 1.4, 1.6, "#fff4cc");
        lit(g.bone("spark", 2, 5.4, 1.8)).box(0, 0, 0, .8, .8, .8, "#ffffff");
        return m;
    }

    static Model stamp() {
        var m = model("stamp");
        String wood = "#8a4f2c", red = "#c8433a";
        var g = m.root;
        g.box(0, 1, 0, 9, 1, 9, red, o().all(p().a(0, 1, 20, 1, "#8f2a28"))).box(0, 2, 0, 9.6, 2.4, 9.6, wood, o().all(p().a(0, 2, 20, 1, "#6b3a1e"))).box(0, 4.4, 0, 6, 1, 6, GOLD);
        g.box(0, 5.2, 0, 3, 3.6, 3, wood).box(0, 8.6, 0, 5, 3.2, 5, wood, o().all(p().a(1, 1, 3, 2, "#b5733f"))).box(0, 11.6, 0, 3, .8, 3, GOLD);
        lit(g.bone("mark", 0, 2.6, 4.9)).box(0, 0, 0, 1, 1.4, .5, PALE).box(-1.6, 0, 0, 1, .8, .5, PALE).box(1.6, 0, 0, 1, .8, .5, PALE);
        return m;
    }

    static Model star() {
        var m = model("star");
        String c = "#ffd35c", hot = "#fff3c0", crack = "#d8733a";
        var g = lit(m.root.bone("g", 0, 7, 0));
        g.box(0, -2.4, 0, 5, 5, 3.4, c, o().front(p().a(1, 2, 2, 3, INK).a(7, 2, 2, 3, INK).a(4, 6, 2, 1, crack).a(6, 7, 3, 1, crack)));
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5;
            var arm = lit(g.bone("arm" + i, -Math.sin(a) * 2.2, Math.cos(a) * 2.2 , 0, new double[]{0, 0, a}));
            arm.box(0, 0, 0, 3.4, 2, 2.8, c).box(0, 1.8, 0, 2, 1.8, 2, hot);
        }
        g.box(1.6, 1.4, 1.9, 2.6, 1, .6, "#f0b0a0", o().r(0, 0, .6)).box(1.6, 1.4, 1.9, 2.6, 1, .7, "#f6cfc0", o().r(0, 0, -.6));
        return m;
    }

    public static void main(String[] args) throws Exception {
        var all = new ArrayList<BufferedImage>();
        for (Supplier<Model> make : List.<Supplier<Model>>of(MakeRelics::crown, MakeRelics::compass, MakeRelics::tooth, MakeRelics::flute, MakeRelics::bolt,
                MakeRelics::bell, MakeRelics::boot, MakeRelics::moon, MakeRelics::stamp, MakeRelics::star)) {
            var m = make.get().pack();
            m.export();
            png(m.picture(32, -28, 14, 0, true), ASSETS.resolve("textures/item/relic_" + m.name + ".png"));
            write(ASSETS.resolve("models/item/relic_" + m.name + ".json"), "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"arcaneguilds:item/relic_" + m.name + "\"\n  }\n}\n");
            all.add(m.picture(320, -28, 16, 0, false));
        }
        if (args.length == 0) return;
        var sheet = new BufferedImage(1700, 680, BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        g.setColor(new Color(0x7d98a8));
        g.fillRect(0, 0, 1700, 680);
        for (int i = 0; i < all.size(); i++) g.drawImage(all.get(i), i % 5 * 340 + 10, i / 5 * 340 + 10, null);
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
