import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.Locale;

/**
 * Generates original SVGs (tools/art/circles/), 3-beat Ledger strips (textures/gui/*.png), and
 * 32x32 Holder item sprites + models for Step 1.4 without external Python dependencies.
 */
public class generate_step14 {
    static final Path ROOT = Path.of("").toAbsolutePath();
    static final Path ASSETS = ROOT.resolve("common/src/main/resources/assets/arcaneguilds");
    static final Path CIRCLES = ROOT.resolve("tools/art/circles");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(CIRCLES);
        Files.createDirectories(ASSETS.resolve("textures/gui"));
        Files.createDirectories(ASSETS.resolve("textures/item"));
        Files.createDirectories(ASSETS.resolve("models/item"));

        writeCircles();
        writeLedgerStrips();
        writeItems();
        System.out.println("Generated Step 1.4 SVGs, Ledger strips, and Holder item assets.");
    }

    static void writeCircles() throws IOException {
        writeCircle("celestial_spirit", "#f4d03f", "#fff8e1", 6, "star");
        writeCircle("solid_script", "#5dade2", "#ffffff", 4, "glyph");
        writeCircle("script_magic", "#8e44ad", "#e8d7ff", 6, "rune");
        writeCircle("animal_soul", "#f5b7b1", "#ffffff", 6, "claw");
        writeCircle("seith_magic", "#1abc9c", "#d4ffe9", 5, "totem");
        writeCircle("edolas_staves", "#9b59b6", "#f2f3f4", 5, "layer");
        writeCircle("dynamic_ice_make", "#a9cce3", "#f0fbff", 6, "wing");
        writeCircle("gravity_sword", "#7d3c98", "#f5eef8", 4, "blade");
        writeCircle("heavenly_body", "#d6eaf8", "#f7dc6f", 7, "dipper");
    }

    static void writeCircle(String id, String pri, String core, int folds, String motif) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"240\" height=\"240\" viewBox=\"0 0 240 240\">")
          .append("<g fill=\"none\" stroke-linejoin=\"round\" stroke-linecap=\"round\">\n");
        sb.append(String.format(Locale.ROOT, "<circle cx=\"120\" cy=\"120\" r=\"102\" stroke=\"%s\" stroke-width=\"3.2\"/>\n", pri));
        sb.append(String.format(Locale.ROOT, "<circle cx=\"120\" cy=\"120\" r=\"72\" stroke=\"%s\" stroke-width=\"1.8\"/>\n", core));
        for (int i = 0; i < folds; i++) {
            double deg = i * 360.0 / folds;
            sb.append(String.format(Locale.ROOT, "<g transform=\"rotate(%.1f 120 120)\">\n", deg));
            sb.append(String.format(Locale.ROOT, "<path d=\"M125,24 A96,96 0 0 1 205,92\" stroke=\"%s\" stroke-width=\"3.2\"/>\n", pri));
            sb.append(String.format(Locale.ROOT, "<path d=\"M120,48 L138,76 L120,90 L102,76 Z\" stroke=\"%s\" stroke-width=\"2.4\"/>\n",
                    i % 2 == 0 ? core : pri));
            if (motif.equals("star") || motif.equals("dipper") || motif.equals("layer")) {
                sb.append(String.format(Locale.ROOT, "<circle cx=\"120\" cy=\"28\" r=\"3.2\" fill=\"%s\"/>\n", core));
            } else if (motif.equals("glyph") || motif.equals("rune")) {
                sb.append(String.format(Locale.ROOT, "<path d=\"M112,26 H128 M120,26 V42 M112,35 H126\" stroke=\"%s\" stroke-width=\"2.6\"/>\n", core));
            } else if (motif.equals("blade") || motif.equals("claw")) {
                sb.append(String.format(Locale.ROOT, "<path d=\"M120,16 L126,50 L120,44 L114,50 Z\" stroke=\"%s\" stroke-width=\"2\"/>\n", core));
            } else {
                sb.append(String.format(Locale.ROOT, "<path d=\"M106,36 Q120,18 134,36\" stroke=\"%s\" stroke-width=\"2.4\"/>\n", core));
            }
            sb.append("</g>\n");
        }
        sb.append("</g></svg>\n");
        Files.writeString(CIRCLES.resolve(id + ".svg"), sb.toString());
    }

    static void writeLedgerStrips() throws IOException {
        String[] ids = {"celestial_spirit", "solid_script", "script_magic", "animal_soul", "seith_magic",
                "edolas_staves", "dynamic_ice_make", "gravity_sword", "heavenly_body"};
        Color[] cols = {
            c(0xd4a428), c(0x4c95c8), c(0x884ca6), c(0xd98784), c(0x1f9e86),
            c(0x7c5ca1), c(0x78a5c4), c(0x633380), c(0x4d77b3)
        };
        Color ink = c(0x514439), lite = c(0xf6e4bd);
        for (int n = 0; n < ids.length; n++) {
            BufferedImage sheet = new BufferedImage(144, 34, BufferedImage.TYPE_INT_RGB);
            Graphics2D sg = sheet.createGraphics();
            for (int beat = 0; beat < 3; beat++) {
                BufferedImage im = new BufferedImage(48, 34, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = im.createGraphics();
                g.setColor(c(0xf1ddbb));
                g.fillRect(0, 0, 48, 34);
                g.setColor(c(0xbba27e));
                g.drawRect(0, 0, 47, 33);
                g.setColor(c(0xbfab8f));
                g.drawLine(3, 28, 45, 28);
                g.setColor(c(0xcbbb9d));
                g.fillOval(4, 26, 14, 3);
                // Stick-silhouette mage
                g.setColor(c(0xb38a66));
                g.fillRect(7, 12, 5, 5);
                g.setColor(ink);
                g.drawRect(7, 12, 5, 5);
                g.setColor(c(0x846e5f));
                g.fillRect(7, 18, 6, 6);
                g.setColor(ink);
                g.drawRect(7, 18, 6, 6);
                g.drawLine(8, 24, 7, 27);
                g.drawLine(12, 24, 14, 27);
                g.drawLine(12, 18, 16, 19 - beat);

                Color col = cols[n];
                int x = 18 + beat * 5;
                switch (n) {
                    case 0 -> { // Celestial Spirit: gold star gate -> Leo / Aquarius wave
                        g.setColor(col);
                        g.drawOval(16, 8, 9, 16);
                        g.setColor(lite);
                        g.drawLine(20, 12, 20, 20);
                        if (beat >= 1) {
                            g.setColor(beat == 1 ? col : c(0x3faaff));
                            g.fillOval(22 + beat * 4, 12, 8, 8);
                        }
                    }
                    case 1 -> { // Solid Script: glowing letters -> barrier / flame word
                        g.setColor(col);
                        for (int j = 0; j <= beat; j++) g.drawRect(19 + j * 6, 12, 4, 7);
                        if (beat == 2) {
                            g.setColor(c(0xe67e22));
                            g.fillRect(34, 11, 8, 9);
                        }
                    }
                    case 2 -> { // Script Magic: purple rune + reflect pane
                        g.setColor(col);
                        g.drawArc(20, 9, 12, 16, 260, 200);
                        if (beat >= 1) {
                            g.drawRect(24, 11, 8, 12);
                            g.setColor(lite);
                            g.drawLine(26, 14, 30, 20);
                        }
                    }
                    case 3 -> { // Animal Soul: pink claws + penguin slam ring
                        g.setColor(col);
                        for (int k = 0; k < 3; k++) g.drawLine(18 + beat * 4, 11 + k * 4, 27 + beat * 4, 14 + k * 4);
                        if (beat == 2) g.drawOval(24, 22, 16, 5);
                    }
                    case 4 -> { // Seith Magic: stacked dolls -> crescent beam
                        g.setColor(ink);
                        for (int d = 0; d < 3; d++) g.fillRect(19, 10 + d * 5, 4, 4);
                        g.setColor(col);
                        for (int d = 0; d < 3; d++) g.drawRect(19, 10 + d * 5, 4, 4);
                        if (beat >= 1) g.drawArc(22 + beat * 4, 9, 10, 14, 290, 140);
                    }
                    case 5 -> { // Edolas Staves: 5 circles stacked + vertical beam
                        g.setColor(col);
                        for (int l = 0; l < 3 + beat; l++) g.drawLine(24, 5 + l * 4, 36, 5 + l * 4);
                        if (beat == 2) {
                            g.setColor(lite);
                            g.fillRect(28, 6, 4, 21);
                        }
                    }
                    case 6 -> { // Dynamic Ice-Make: curved eagles / dragon arc
                        g.setColor(col);
                        for (int b = 0; b <= beat; b++) {
                            g.drawArc(18 + b * 6, 10 + b * 2, 9, 7, 20, 160);
                            g.drawArc(23 + b * 6, 10 + b * 2, 9, 7, 20, 160);
                        }
                    }
                    case 7 -> { // Gravity Sword: crisp purple slash arc & downward press
                        g.setColor(col);
                        g.drawArc(16, 9, 20, 16, 300, 140);
                        if (beat == 2) g.drawOval(21, 21, 16, 5);
                    }
                    case 8 -> { // Heavenly Body: dark star orb / 7 sky stars striking down
                        g.setColor(ink);
                        g.fillOval(25, 6, 7, 7);
                        g.setColor(lite);
                        g.drawOval(25, 6, 7, 7);
                        if (beat >= 1) {
                            g.setColor(col);
                            for (int st = 0; st < 3; st++) g.drawLine(24 + st * 5, 8, 22 + st * 5, 25);
                        }
                    }
                }
                g.dispose();
                sg.drawImage(im, beat * 48, 0, null);
            }
            sg.dispose();
            ImageIO.write(sheet, "png", ASSETS.resolve("textures/gui/" + ids[n] + ".png").toFile());
        }
    }

    static void writeItems() throws IOException {
        String[] items = {"celestial_key_leo", "celestial_key_aquarius", "seith_dolls",
                "edolas_staff_bundle", "archenemy_sword"};
        for (String item : items) {
            BufferedImage im = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = im.createGraphics();
            switch (item) {
                case "celestial_key_leo", "celestial_key_aquarius" -> {
                    boolean leo = item.endsWith("leo");
                    Color rim = leo ? c(0xc7921e) : c(0x2878b5), fill = leo ? c(0xf7dc6f) : c(0xf4d03f);
                    Color gem = leo ? c(0xfff8e1) : c(0x5dade2);
                    g.setColor(fill);
                    g.fillOval(17, 4, 10, 10);
                    g.setColor(rim);
                    g.drawOval(17, 4, 10, 10);
                    g.setColor(gem);
                    g.fillOval(20, 7, 4, 4);
                    g.setStroke(new BasicStroke(2.5f));
                    g.setColor(fill);
                    g.drawLine(19, 13, 6, 26);
                    g.setColor(rim);
                    g.drawLine(6, 26, 10, 29);
                    g.drawLine(9, 23, 13, 26);
                }
                case "seith_dolls" -> {
                    for (int i = 0; i < 2; i++) {
                        int x = 6 + i * 11, y = 7 + i * 4;
                        g.setColor(c(0x4a3525));
                        g.fillRoundRect(x, y, 10, 16, 3, 3);
                        g.setColor(c(0x1f1410));
                        g.drawRoundRect(x, y, 10, 16, 3, 3);
                        g.setColor(c(0x1abc9c));
                        g.fillRect(x + 2, y + 4, 2, 2);
                        g.fillRect(x + 6, y + 4, 2, 2);
                        g.setColor(c(0xd4ffe9));
                        g.drawLine(x + 2, y + 10, x + 8, y + 10);
                    }
                }
                case "edolas_staff_bundle" -> {
                    Color[] cols = {c(0x9b59b6), c(0xc0392b), c(0xd4ac0d), c(0x2e86c1)};
                    g.setStroke(new BasicStroke(2f));
                    for (int i = 0; i < 4; i++) {
                        g.setColor(cols[i]);
                        g.drawLine(5 + i * 3, 27, 21 + i * 2, 4);
                        g.setColor(c(0xf2f3f4));
                        g.fillOval(19 + i * 2, 3, 4, 4);
                    }
                    g.setColor(c(0xd2b48c));
                    g.fillRect(10, 14, 12, 5);
                }
                case "archenemy_sword" -> {
                    g.setStroke(new BasicStroke(3.2f));
                    g.setColor(c(0x2e1740));
                    g.drawLine(5, 27, 27, 5);
                    g.setStroke(new BasicStroke(1.6f));
                    g.setColor(c(0xf4d03f));
                    g.drawLine(8, 24, 11, 27);
                    g.setColor(c(0x9b59b6));
                    g.drawLine(14, 18, 25, 7);
                }
            }
            g.dispose();
            ImageIO.write(im, "png", ASSETS.resolve("textures/item/" + item + ".png").toFile());
            String json = "{\n  \"parent\": \"minecraft:item/handheld\",\n  \"textures\": {\n    \"layer0\": \"arcaneguilds:item/" + item + "\"\n  }\n}\n";
            Files.writeString(ASSETS.resolve("models/item/" + item + ".json"), json);
        }
    }

    static Color c(int rgb) { return new Color(rgb); }
}
