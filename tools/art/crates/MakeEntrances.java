import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Makes the things some grand entrances need (docs/magic/grand-entrances.md) with the kit of MakeCrates.java: a door that
 * stands alone, a giant egg in two halves and a cluster of ice. All art is made here by code.
 *
 *   javac -d build/art tools/art/crates/MakeCrates.java tools/art/crates/MakeEntrances.java
 *   java -cp build/art MakeEntrances [sheet.png]
 */
public class MakeEntrances extends MakeCrates {
    static final String GOLD = "#e8bd45", DEEP = "#b8862a";

    static Model model(String name) {
        var m = new Model(name);
        m.folder = "entrance";
        return m;
    }

    static Model door() {
        var m = model("door");
        String stone = "#8f8698", dark = "#6d6478", wood = "#a4643a", plank = "#7d4826";
        var g = m.root;
        g.box(0, 0, 0, 20, 1.4, 5, dark);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 5; i++) g.box(s * 7.6, 1.4 + i * 3.4, 0, i % 2 == 0 ? 3 : 2.6, 3.4, i % 2 == 0 ? 3.4 : 3, i % 2 == 0 ? stone : dark);
            g.box(s * 7.6, 18.4, 0, 3.6, 1.4, 4, GOLD);
            var leaf = m.root.bone(s < 0 ? "left" : "right", s * 6.1, 1.4, 0);
            leaf.box(-s * 3, 0, 0, 6, 17, 1.2, wood, o().front(p().a(2, 0, 1, 34, plank).a(6, 0, 1, 34, plank).a(9, 0, 1, 34, plank)));
            leaf.box(-s * 3, 3, 0, 6.1, 1, 1.6, GOLD).box(-s * 3, 12.6, 0, 6.1, 1, 1.6, GOLD).box(-s * 5, 8, .9, 1.2, 1.2, 1, DEEP);
        }
        g.box(0, 18.4, 0, 12.6, 2.4, 3.4, stone).box(0, 20.8, 0, 8, 2, 3, dark).box(0, 22.8, 0, 4, 1.6, 2.6, GOLD);
        g.box(0, 19, 1.8, 3, 3, .8, "#d8374f", o().front(p().a(2, 2, 2, 2, "#ffe48a")));
        return m;
    }

    static Model egg() {
        var m = model("egg");
        String shell = "#f6ecd6", spot = "#7fc4b0", light = "#fffaf0";
        var low = m.root.bone("low", 0, 0, 0);
        low.box(0, 0, 0, 8, 1.6, 8, shell).box(0, 1.6, 0, 12, 3, 12, shell, o().all(p().a(3, 1, 4, 4, spot).a(16, 2, 3, 3, spot))).box(0, 4.6, 0, 14, 4, 14, shell, o().all(p().a(8, 2, 5, 5, spot).a(21, 1, 4, 4, spot)));
        for (int i = 0; i < 4; i++) low.box(i % 2 == 0 ? -4.6 + i * 3 : 5.6, 8.6, i < 2 ? 5.6 : -5.6, 3, 1.6, 2, shell).box(i < 2 ? -5.6 : 5.6, 8.6, i % 2 == 0 ? -2.6 : 2.6, 2, 1.4, 2.6, shell);
        var top = m.root.bone("top", 0, 8.6, 0);
        top.box(0, 0, 0, 13.4, 4, 13.4, shell, o().all(p().a(4, 1, 4, 4, spot).a(18, 3, 4, 4, spot))).box(0, 4, 0, 10.6, 3.4, 10.6, shell, o().all(p().a(9, 2, 4, 4, spot))).box(0, 7.4, 0, 7, 2.2, 7, light).box(0, 9.6, 0, 3.4, 1, 3.4, light);
        return m;
    }

    static Model ice() {
        var m = model("ice");
        String[] ice = {"#8fd6f8", "#b8e8ff", "#6fbdf0"};
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI * 2 / 8, far = i == 8 ? 0 : 5.4 + i % 2 * 1.6, high = i == 8 ? 6 : 10 + (i * 5) % 7;
            var b = m.root.bone("c" + i, Math.sin(a) * far, 0, Math.cos(a) * far, new double[]{Math.cos(a) * (i == 8 ? 0 : .34), 0, -Math.sin(a) * (i == 8 ? 0 : .34)});
            b.glow = b.lined = true;
            b.box(0, 0, 0, 3.6, high * .55, 3.6, ice[i % 3]).box(0, high * .55, 0, 2.6, high * .3, 2.6, ice[(i + 1) % 3]).box(0, high * .85, 0, 1.4, high * .22, 1.4, "#ffffff");
        }
        return m;
    }

    public static void main(String[] args) throws Exception {
        var all = new ArrayList<BufferedImage>();
        for (Supplier<Model> make : List.<Supplier<Model>>of(MakeEntrances::door, MakeEntrances::egg, MakeEntrances::ice)) {
            var m = make.get().pack();
            m.export();
            all.add(m.picture(320, -22, 14, 0, false));
        }
        if (args.length == 0) return;
        var sheet = new BufferedImage(1020, 340, BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        g.setColor(new Color(0x7d98a8));
        g.fillRect(0, 0, 1020, 340);
        for (int i = 0; i < all.size(); i++) g.drawImage(all.get(i), i * 340 + 10, 10, null);
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
