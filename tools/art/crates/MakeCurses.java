import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.imageio.ImageIO;

/**
 * Makes the six cursed treasures (docs/magic/cursed-treasures.md) with the kit of MakeCrates.java: the model that hovers by
 * whoever wears one, and the item picture. All art is made here by code.
 *
 *   javac -d build/art tools/art/crates/MakeCrates.java tools/art/crates/MakeCurses.java
 *   java -cp build/art MakeCurses [sheet.png]
 *
 * Then run python3 tools/art/settle.py, so that no two faces of a model flicker through each other.
 */
public class MakeCurses extends MakeCrates {
    static final String GOLD = "#e8bd45", DEEP = "#b8862a", HEX = "#b06cf0", WHITE = "#fff8ec";

    static Model model(String name) {
        var m = new Model(name);
        m.folder = "curse";
        return m;
    }

    static Bone lit(Bone b) {
        b.glow = b.lined = true;
        return b;
    }

    /** A pair of eyes that look at you. */
    static void eyes(Bone g, double y, double z, double apart, double size) {
        for (int s = -1; s <= 1; s += 2) g.box(s * apart, y, z, size, size, .6, WHITE, o().front(p().a(1, 1, 2, 2, INK)));
    }

    static Model sword() {
        var m = model("sword");
        String steel = "#c3ccdc", dark = "#8791a8";
        var g = m.root.bone("g", 0, 1, 0, new double[]{0, 0, -.5});
        g.box(0, 0, 0, 2.4, 2, 2.4, HEX).box(0, 1.8, 0, 1.8, 3.4, 1.8, "#5a3348").box(0, 5, 0, 9, 1.8, 3, GOLD, o().all(p().a(0, 2, 18, 1, DEEP)));
        g.box(-4.6, 5.8, 0, 1.6, 2.2, 2.4, GOLD).box(4.6, 5.8, 0, 1.6, 2.2, 2.4, GOLD);
        g.box(0, 6.6, 0, 6, 6.4, 2.2, steel, o().front(p().a(1, 6, 10, 5, "#7a2036").a(2, 6, 2, 1, WHITE).a(5, 6, 2, 1, WHITE).a(8, 6, 2, 1, WHITE).a(4, 9, 4, 2, "#f07a8c")));
        eyes(g, 10.4, 1.2, 1.5, 1.9);
        g.box(0, 13, 0, 5, 3, 1.8, steel, o().front(p().a(4, 0, 2, 6, dark))).box(0, 16, 0, 3.4, 1.8, 1.6, steel).box(0, 17.8, 0, 1.6, 1.4, 1.4, WHITE);
        return m;
    }

    static Model gloves() {
        var m = model("gloves");
        String wool = "#4f9c4a", cuff = "#e8bd45";
        for (int s = -1; s <= 1; s += 2) {
            var g = m.root.bone(s < 0 ? "left" : "right", s * 4, 2, 0, new double[]{0, 0, s * .18});
            g.box(0, 0, 0, 5, 2, 4, cuff, o().all(p().a(0, 1, 10, 1, DEEP))).box(0, 2, 0, 5.4, 4.4, 3.6, wool, o().front(p().a(3, 2, 4, 5, "#ffe48a").a(4, 3, 2, 3, DEEP)));
            for (int i = 0; i < 3; i++) g.box(-1.8 + i * 1.8, 6.4, .5, 1.5, i == 1 ? 3.2 : 2.6, 1.8, wool);
            g.box(-s * 3.2, 3.2, .4, 1.6, 2.6, 1.8, wool);
        }
        var c = lit(m.root.bone("coin", 0, 10.6, .8, new double[]{0, .3, 0}));
        c.box(0, 0, 0, 3.6, 3.6, 1, GOLD, o().front(p().a(2, 1, 3, 5, "#fff0b0"))).box(0, .5, 0, 4.4, 2.6, .9, GOLD);
        return m;
    }

    static Model spoon() {
        var m = model("spoon");
        String silver = "#d6dbe6", dark = "#98a1b4";
        var g = m.root.bone("g", 0, 1, 0, new double[]{0, 0, .45});
        g.box(0, 0, 0, 2.6, 2.4, 1.4, silver, o().front(p().a(1, 1, 3, 2, HEX))).box(0, 2.2, 0, 1.5, 6.4, 1.2, silver, o().front(p().a(0, 4, 1, 6, dark)));
        g.box(0, 8.4, 0, 5, 1.4, 2, silver).box(0, 9.6, 0, 7, 5.6, 2.2, silver, o().front(p().a(1, 5, 12, 5, "#7a2036").a(2, 5, 2, 2, WHITE).a(6, 5, 2, 2, WHITE).a(10, 5, 2, 2, WHITE).a(4, 8, 6, 2, "#f07a8c"))).box(0, 15, 0, 5, 1.2, 2, silver);
        eyes(g, 13, 1.2, 1.6, 1.6);
        g.box(2.6, 7, 1.2, 1, 2, .8, "#8fd0f0");
        return m;
    }

    static Model crown() {
        var m = model("crown");
        String red = "#d8374f", feather = "#fff4e0";
        var g = m.root;
        for (int s = -1; s <= 1; s += 2) g.box(s * 4.2, 1, 0, 1.4, 2.8, 9.8, GOLD, o().side(p().a(0, 4, 20, 1, DEEP))).box(0, 1, s * 4.2, 9.8, 2.8, 1.4, GOLD, o().all(p().a(0, 4, 20, 1, DEEP)));
        for (int i = 0; i < 4; i++) g.box(0, 3.6, 3.6 - i * 2.4, 1.8, i == 1 ? 5 : i == 2 ? 4.2 : 3, 2.2, red);
        eyes(g, 3.6, 4.4, 2.6, 1.8);
        lit(g.bone("beak", 0, 2, 5)).box(0, 0, 0, 2.4, 1.4, 2.4, "#ffb03a").box(0, -.9, -.2, 1.8, .9, 1.8, "#e08a2a");
        g.box(0, -.4, 4.8, 1.4, 1.6, 1, red);
        for (int i = -1; i <= 1; i++) g.bone("tail" + (i + 1), i * 2, 3, -4.6, new double[]{-.4, 0, -i * .3}).box(0, 0, 0, 1.8, 5.6 - Math.abs(i), 1, i == 0 ? "#4a9c8a" : feather);
        return m;
    }

    static Model coin() {
        var m = model("coin");
        var g = m.root.bone("g", 0, 2, 0, new double[]{0, .25, 0});
        g.box(0, 0, 0, 7, 11, 2, GOLD).box(0, 2, 0, 11, 7, 2, GOLD).box(0, 1, 0, 9.4, 9, 1.98, GOLD);
        g.box(-2.3, 1.6, .5, 4.4, 7.8, 1.7, "#fff0b0", o().front(p().a(2, 4, 2, 3, INK).a(2, 10, 6, 1, INK).a(1, 9, 1, 1, INK)));
        g.box(2.3, 1.6, .5, 4.4, 7.8, 1.7, "#8a5fb0", o().front(p().a(4, 4, 2, 3, WHITE).a(1, 10, 6, 1, WHITE).a(7, 11, 1, 1, WHITE)));
        lit(g.bone("spark", 0, 11.6, 0)).box(0, 0, 0, 1.4, 1.4, 1.4, HEX);
        return m;
    }

    static Model boots() {
        var m = model("boots");
        String green = "#6cb84a", dark = "#4a8a34", belly = "#e0ecb0";
        for (int s = -1; s <= 1; s += 2) {
            var g = m.root.bone(s < 0 ? "left" : "right", s * 3.4, 0, 0, new double[]{0, s * .15, 0});
            g.box(0, 0, 1, 5, 1, 9, dark).box(0, 1, 1, 4.6, 3, 8, green, o().front(p().a(1, 2, 7, 1, INK).a(1, 4, 7, 2, belly))).box(0, 4, -1.2, 4.4, 5, 3.8, green, o().side(p().a(2, 3, 2, 2, dark)));
            g.box(0, 9, -1.2, 5.2, 1.4, 4.6, GOLD);
            for (int e = -1; e <= 1; e += 2) g.box(e * 1.3, 4, 3.4, 1.9, 2, 1.9, green, o().front(p().a(1, 1, 2, 2, INK))).box(e * 2.2, 0, 5.8, 1.4, .8, 1.8, belly);
        }
        return m;
    }

    public static void main(String[] args) throws Exception {
        var all = new ArrayList<BufferedImage>();
        for (Supplier<Model> make : List.<Supplier<Model>>of(MakeCurses::sword, MakeCurses::gloves, MakeCurses::spoon, MakeCurses::crown, MakeCurses::coin, MakeCurses::boots)) {
            var m = make.get().pack();
            m.export();
            png(m.picture(32, -20, 12, 0, true), ASSETS.resolve("textures/item/curse_" + m.name + ".png"));
            write(ASSETS.resolve("models/item/curse_" + m.name + ".json"), "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"arcaneguilds:item/curse_" + m.name + "\"\n  }\n}\n");
            all.add(m.picture(320, -20, 14, 0, false));
        }
        if (args.length == 0) return;
        var sheet = new BufferedImage(1020, 680, BufferedImage.TYPE_INT_RGB);
        var g = sheet.createGraphics();
        g.setColor(new Color(0x7d98a8));
        g.fillRect(0, 0, 1020, 680);
        for (int i = 0; i < all.size(); i++) g.drawImage(all.get(i), i % 3 * 340 + 10, i / 3 * 340 + 10, null);
        ImageIO.write(sheet, "png", new File(args[0]));
    }
}
