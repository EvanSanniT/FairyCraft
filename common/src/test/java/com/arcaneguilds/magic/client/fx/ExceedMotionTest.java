package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.client.fx.ExceedMotion.Act;
import com.arcaneguilds.magic.client.fx.ExceedMotion.Input;
import com.arcaneguilds.magic.cosmetic.ExceedLook;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageTypeSpecifier;
import javax.imageio.metadata.IIOMetadataNode;
import org.junit.jupiter.api.Test;

/** What the Exceeds do while their Slayer stands, walks, flies and fights (Brad, Dec 27 2026). */
class ExceedMotionTest {
    private static final String[] SHOWS = {"idle", "signature", "wash", "stretch", "wave", "dance", "walk", "run", "circle", "sit", "doze", "cheer",
            "flinch", "carry", "climb", "dive", "bank", "glide", "rush", "summon", "land", "tap"};

    private static Input standing() {
        var in = new Input();
        in.ground = true;
        return in;
    }

    private static Input walking() {
        var in = standing();
        in.speed = .216;
        return in;
    }

    private static double[] numbers(ExceedMotion m) {
        return new double[] {m.x, m.y, m.z, m.pitch, m.roll, m.headPitch, m.headYaw, m.headRoll, m.armPitch[0], m.armPitch[1], m.armSpread[0],
                m.armSpread[1], m.legPitch[0], m.legPitch[1], m.legSpread[0], m.legSpread[1], m.earOut[0], m.earOut[1], m.earBack[0], m.earBack[1],
                m.tailLift, m.wingOpen, m.wingSize, m.wingSweep};
    }

    @Test
    void standingStillItKeepsDoingOtherThings() {
        for (String slug : ExceedShapes.SLUGS) {
            var m = new ExceedMotion(slug.hashCode() & 0xFFF);
            var in = standing();
            Set<Act> seen = EnumSet.noneOf(Act.class);
            boolean circled = false;
            int longest = 0, nothing = 0;
            for (int now = 0; now < ExceedMotion.DOZE_AFTER; now++) {
                m.step(slug, in, now);
                seen.add(m.act());
                circled |= m.circling();
                nothing = m.act() == Act.NONE && !m.circling() ? nothing + 1 : 0;
                longest = Math.max(longest, nothing);
            }
            assertTrue(seen.size() >= 5, slug + " only did " + seen);
            assertTrue(circled, slug + " never flew round its Slayer");
            assertTrue(longest <= 200, slug + " did nothing for " + longest + " ticks");
        }
    }

    @Test
    void onTheWayItRunsThenFliesRoundItsSlayerAndLands() {
        for (String slug : ExceedShapes.SLUGS) {
            var m = new ExceedMotion(slug.hashCode() & 0xFFF);
            var in = walking();
            int runs = 0, laps = 0;
            boolean was = false, allRound = false;
            double front = 0, left = 0;
            for (int now = 0; now < 1200; now++) {
                m.step(slug, in, now);
                if (m.circling()) {
                    front = Math.max(front, m.z);
                    left = Math.min(left, m.x);
                }
                if (m.circling() && !was) laps++;
                if (was && !m.circling()) allRound = front > 1 && left < -1;
                was = m.circling();
                if (m.grounded()) runs++;
            }
            assertTrue(laps >= 3, slug + " took off " + laps + " times in a minute");
            assertTrue(allRound, slug + " goes all the way round");
            assertTrue(runs > 400, slug + " runs on the ground too: " + runs);
        }
    }

    @Test
    void itSitsDownAndFallsAsleepAndWakes() {
        var m = new ExceedMotion(1);
        var in = standing();
        int now = 0;
        for (; now < ExceedMotion.DOZE_AFTER + 200; now++) m.step("happy", in, now);
        assertTrue(m.grounded() && m.doze() > .9 && m.eyes < .05, "asleep on the ground");
        for (int end = now + 40; now < end; now++) m.step("happy", walking(), now);
        assertTrue(m.doze() < .2 && m.eyes > .3, "awake again");
    }

    @Test
    void itAnswersItsSlayer() {
        var m = new ExceedMotion(1);
        var in = standing();
        m.step("volt", in, 0);
        m.cheer(1);
        assertEquals(Act.CHEER, m.act());
        for (int now = 1; now < 30; now++) m.step("volt", in, now);
        m.cheer(30);
        assertNotEquals(Act.CHEER, m.act(), "not at every spell");
        m.flinch(31);
        assertEquals(Act.FLINCH, m.act());
        for (int now = 31; now < 50; now++) m.step("volt", in, now);
        in.carry = in.flying = true;
        in.ground = false;
        m.step("volt", in, 50);
        assertEquals(Act.SUMMON, m.act());
        for (int now = 51; now < 80; now++) m.step("volt", in, now);
        assertTrue(m.carry > .99 && Math.abs(m.x) < .01, "behind its shoulders");
        m.tap(80);
        assertEquals(Act.TAP, m.act());
        for (int now = 80; now < 110; now++) {
            if (now % 4 == 0) m.rushStep(now);
            m.step("volt", in, now);
        }
        assertTrue(m.rush > .95);
        for (int now = 110; now < 140; now++) m.step("volt", in, now);
        assertTrue(m.rush < .05, "the rush ends");
    }

    @Test
    void nothingJumps() {
        for (String slug : ExceedShapes.SLUGS) {
            var m = new ExceedMotion(5);
            double[] old = null;
            for (int f = 0; f < 4 * 2600; f++) {
                double now = f / 4.0;
                var in = now < 700 || now > 2200 ? standing() : walking();
                if (now > 1500 && now < 1900) {
                    in.carry = in.flying = true;
                    in.ground = false;
                    in.speed = .8;
                }
                m.step(slug, in, now);
                double[] is = numbers(m);
                for (int i = 0; old != null && i < is.length; i++) {
                    assertTrue(Double.isFinite(is[i]));
                    assertTrue(Math.abs(is[i] - old[i]) < .45, slug + " part " + i + " jumps by " + (is[i] - old[i]) + " at " + now + " in " + m.act());
                }
                old = is;
            }
        }
    }

    @Test
    void reducedMotionHasNoSpinsAndNoCircling() {
        var m = new ExceedMotion(1);
        for (int now = 0; now < 1000; now++) {
            var in = walking();
            in.calm = true;
            in.carry = now % 300 > 200;
            m.step("lector", in, now);
            if (now % 50 == 0) m.tap(now);
            assertFalse(m.circling());
            assertEquals(0, Math.abs(m.flip) + Math.abs(m.spin) + Math.abs(m.tumble));
        }
    }

    // ---- Pictures in build/fx-preview: a sheet per movement, and with FC_EXCEED_GIFS=1 a moving one ----

    private static final Path PREVIEW = Path.of("build", "fx-preview");
    private static final double[] UP = {0, 1, 0};

    /** The seven in a row, each beside a plain stand-in for its Slayer. */
    private static BufferedImage picture(String what, double age, int w, int h, boolean back) {
        var out = new SoftRaster(w, h, 20, 0, -.02, 1);
        for (int k = 0; k < ExceedShapes.SLUGS.length; k++) {
            double s = back ? 1 : -1;
            var at = new MoveShapes.Frame().set((k - 3) * 1.85, -1.4, 7.5, new double[] {-s, 0, 0}, UP, new double[] {0, 0, s});
            var m = new ExceedMotion(k);
            m.show(ExceedShapes.SLUGS[k], what, age);
            ExceedShapes.draw(out, at, ExceedShapes.SLUGS[k], ExceedLook.DEFAULT, m, age, MeshFx.FULL_BRIGHT);
            block(out, at, 0, .38, 0, .46, .75, .23, 0x4A5068);
            block(out, at, 0, 1.12, 0, .5, .72, .25, 0x6A7390);
            block(out, at, 0, 1.73, 0, .46, .46, .46, 0xC9A488);
        }
        return out.flush().image();
    }

    private static void block(SoftRaster out, MoveShapes.Frame at, double x, double y, double z, double w, double h, double d, int rgb) {
        double[] p = at.at(x, y, z, new double[3]);
        var pose = new FxPose().origin(p[0], p[1], p[2]).axes(at.r, at.u, at.f).scale(w, h, d);
        MeshFx.body(Primitives.slab(1, 1, 1), pose, Materials.IRON.tile(), Materials.argb(1f, rgb), Materials.argb(1f, Materials.darken(rgb, .6f)),
                MeshFx.FULL_BRIGHT, out.solid());
    }

    private static double lasts(String what) {
        for (var a : Act.values()) if (a.name().equalsIgnoreCase(what)) return a.ticks;
        return what.equals("circle") ? 60 : what.equals("doze") ? 130 : 40;
    }

    private static boolean behind(String what) {
        return Set.of("carry", "climb", "dive", "bank", "glide", "rush", "tap", "summon").contains(what);
    }

    @Test
    void everyMovementLooksDifferent() throws Exception {
        Files.createDirectories(PREVIEW);
        var seen = new HashSet<Integer>();
        for (String what : SHOWS) {
            int w = 1700, h = 340;
            var sheet = new BufferedImage(w, h * 4, BufferedImage.TYPE_INT_RGB);
            for (int i = 0; i < 4; i++) sheet.createGraphics().drawImage(picture(what, lasts(what) * (.12 + .25 * i), w, h, behind(what)), 0, h * i, null);
            assertTrue(seen.add(java.util.Arrays.hashCode(sheet.getRGB(0, 0, w, h * 4, null, 0, w))), what + " looks like another");
            ImageIO.write(sheet, "png", PREVIEW.resolve("exceed-" + what + ".png").toFile());
            if ("1".equals(System.getenv("FC_EXCEED_GIFS"))) gif(what);
        }
    }

    private static void gif(String what) throws Exception {
        var writer = ImageIO.getImageWritersByFormatName("gif").next();
        try (var file = ImageIO.createImageOutputStream(PREVIEW.resolve("exceed-" + what + ".gif").toFile())) {
            writer.setOutput(file);
            writer.prepareWriteSequence(null);
            var meta = writer.getDefaultImageMetadata(ImageTypeSpecifier.createFromBufferedImageType(BufferedImage.TYPE_INT_RGB), null);
            var root = (IIOMetadataNode) meta.getAsTree(meta.getNativeMetadataFormatName());
            var control = (IIOMetadataNode) root.getElementsByTagName("GraphicControlExtension").item(0);
            control.setAttribute("delayTime", "5");
            var loop = new IIOMetadataNode("ApplicationExtension");
            loop.setAttribute("applicationID", "NETSCAPE");
            loop.setAttribute("authenticationCode", "2.0");
            loop.setUserObject(new byte[] {1, 0, 0});
            var all = new IIOMetadataNode("ApplicationExtensions");
            all.appendChild(loop);
            root.appendChild(all);
            meta.setFromTree(meta.getNativeMetadataFormatName(), root);
            for (double age = 0; age < lasts(what); age++) writer.writeToSequence(new IIOImage(picture(what, age, 1700, 340, behind(what)), null, meta), null);
            writer.endWriteSequence();
        }
        writer.dispose();
    }
}
