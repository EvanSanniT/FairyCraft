package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

class MeshFxTest {
    private static final Path PREVIEW = Path.of("build", "fx-preview");
    private static final Path MODELS = Path.of("src", "main", "resources", "assets", "arcaneguilds", "vfx_models");

    static FxMesh[] primitives() {
        return new FxMesh[] {
            Primitives.lance(1.7, .18, 6, .22),
            Primitives.crystal(1, .2, 6),
            Primitives.blade(1.2, .22, .05),
            Primitives.sphere(.3, 0),
            Primitives.sphere(.3, 1),
            Primitives.sphere(.3, 2),
            Primitives.ring(1, .06, 24, 4),
            Primitives.slab(1, 1, .2),
            Primitives.wall(3, 2, .9, 5, 7),
            Primitives.petal(1.4, .46, .06),
            Primitives.prism(4, .2),
            new FxMesh.Plate().set(new double[] {0, 0, 0}, new double[] {1, 0, 0}, new double[] {1, 1, 0}, new double[] {0, 1, 0}, .02)
        };
    }

    @Test
    void everyPrimitiveIsAClosedConsistentlyWoundShell() {
        for (FxMesh m : primitives()) {
            // Each edge a->b of a closed, consistently wound mesh is matched by exactly one b->a.
            Map<Long, Integer> edges = new HashMap<>();
            for (int[] f : m.faces)
                for (int k = 0; k < f.length; k++) {
                    long e = (long) f[k] << 32 | f[(k + 1) % f.length];
                    edges.merge(e, 1, Integer::sum);
                }
            for (var e : edges.entrySet()) {
                long a = e.getKey() >>> 32, b = e.getKey() & 0xffffffffL;
                assertEquals(1, e.getValue(), "edge used twice in one direction");
                assertEquals(1, edges.getOrDefault(b << 32 | a, 0), "open or flipped edge " + a + "-" + b);
            }
        }
    }

    @Test
    void facesPointOutwardAndShapesStayInTheFaceBudget() {
        for (FxMesh m : primitives()) {
            assertTrue(m.faceCount() <= FxModel.MAX_FACES);
            double cx = 0, cy = 0, cz = 0;
            int n = m.vertexCount();
            for (int v = 0; v < n; v++) {
                cx += m.pos[v * 3] / n;
                cy += m.pos[v * 3 + 1] / n;
                cz += m.pos[v * 3 + 2] / n;
            }
            if (m.faceCount() == 96 || m.faceCount() == 5 * 13) continue; // ring and wall are not convex
            for (int f = 0; f < m.faces.length; f++) {
                double fx = 0, fy = 0, fz = 0;
                for (int v : m.faces[f]) {
                    fx += m.pos[v * 3];
                    fy += m.pos[v * 3 + 1];
                    fz += m.pos[v * 3 + 2];
                }
                int k = m.faces[f].length;
                double d = (fx / k - cx) * m.faceNormal[f * 3] + (fy / k - cy) * m.faceNormal[f * 3 + 1] + (fz / k - cz) * m.faceNormal[f * 3 + 2];
                assertTrue(d > -1e-6, "inward face " + f);
            }
        }
    }

    @Test
    void everyModelFileParsesWithinBudget() throws IOException {
        try (Stream<Path> files = Files.list(MODELS)) {
            var list = files.filter(p -> p.toString().endsWith(".json")).toList();
            assertFalse(list.isEmpty());
            for (Path p : list) {
                try (var in = Files.newBufferedReader(p)) {
                    FxModel model = FxModel.parse(in);
                    assertTrue(model.faces() <= FxModel.MAX_FACES, p + " has too many faces");
                }
            }
        }
    }

    @Test
    void tilesNeverSampleTheirNeighbours() {
        for (var t : Materials.Tile.values()) {
            float u0 = t.u(0), u1 = t.u(1), v0 = t.v(0), v1 = t.v(1);
            int col = t.ordinal() % 8, row = t.ordinal() / 8;
            assertTrue(u0 > col / 8f && u1 < (col + 1) / 8f);
            assertTrue(v0 > row / 4f && v1 < (row + 1) / 4f);
        }
    }

    static FxModel lance() throws IOException {
        try (var in = new InputStreamReader(
                MeshFxTest.class.getResourceAsStream("/assets/arcaneguilds/vfx_models/ice_lance.json"),
                StandardCharsets.UTF_8)) {
            return FxModel.parse(in);
        }
    }

    /** Side view of a lance flying across the screen at {@code distance} blocks. */
    static SoftRaster renderLance(double distance, boolean mirrored) throws IOException {
        var raster = new SoftRaster(640, 360, 70, 0, 0, 1);
        var pose = new FxPose().origin(0, 0, distance).aim(1, 0.12, 0.3);
        if (mirrored) pose.axes(new double[] {-pose.x[0], -pose.x[1], -pose.x[2]}, pose.y.clone(), pose.z.clone());
        lance().draw(pose, raster);
        return raster.flush();
    }

    @Test
    void iceLanceHasTwoTonesAnUnbrokenOutlineAndAFullBrightCore() throws IOException {
        Files.createDirectories(PREVIEW);
        for (double distance : new double[] {3, 10, 15}) {
            var r = renderLance(distance, false);
            ImageIO.write(r.image(), "png", PREVIEW.resolve("ice_lance_" + (int) distance + "m.png").toFile());
            assertTrue(r.count(SoftRaster.BODY) > 0, "lance body visible at " + distance);
            assertTrue(r.count(SoftRaster.INK) > 0, "ink outline visible at " + distance);
            assertEquals(2, r.bodyTones().size(), "two cel tones at " + distance);
            assertEquals(0, r.outlineGaps(), "outline unbroken at " + distance);
            boolean core = false;
            for (int i = 0; i < r.rgb.length; i++) {
                int c = r.rgb[i];
                if (r.glowed[i] && ((c >> 16) & 255) > 225 && ((c >> 8) & 255) > 240 && (c & 255) > 245) core = true;
            }
            assertTrue(core, "full-bright core at " + distance);
        }
    }

    @Test
    void aMirroredBasisStillDrawsTheOutsideOfTheShape() throws IOException {
        var plain = renderLance(3, false);
        var mirrored = renderLance(3, true);
        assertTrue(mirrored.count(SoftRaster.BODY) > plain.count(SoftRaster.BODY) * 0.9);
        assertEquals(0, mirrored.outlineGaps());
    }

    @Test
    void celTonesSplitOnTheKeyLight() {
        double[] l = new double[3];
        // A shape 5 blocks in front of the camera: top and the side facing the viewer are lit.
        MeshFx.keyLight(new FxPose().origin(0, 0, 5), l);
        assertTrue(MeshFx.lit(0, 1, 0, l));
        assertFalse(MeshFx.lit(0, -1, 0, l));
        assertTrue(MeshFx.lit(0, 0, -1, l));
        assertFalse(MeshFx.lit(0, 0, 1, l));
    }

    @Test
    void outlineStaysReadableFarAway() {
        var near = new FxPose().origin(0, 0, 3);
        var far = new FxPose().origin(0, 0, 30);
        assertEquals(.028f, MeshFx.outlineWidth(.028f, near), 1e-6);
        assertEquals(.028f * 30 / 4.5f, MeshFx.outlineWidth(.028f, far), 1e-5);
    }

    @Test
    void shapeGalleryPreview() throws IOException {
        // Every primitive in every material, for a quick visual review in build/fx-preview.
        Files.createDirectories(PREVIEW);
        var r = new SoftRaster(960, 540, 70, 0, -0.25, 1);
        var pose = new FxPose();
        FxMesh[] shapes = primitives();
        for (int i = 0; i < shapes.length - 1; i++) {
            var mat = Materials.ALL[i % Materials.ALL.length];
            double x = (i % 6 - 2.5) * 1.3, y = i < 6 ? 0.9 : -0.9;
            pose.origin(x, y, 6).aim(0.35, 0.5, -1).roll(0.3);
            MeshFx.body(shapes[i], pose, mat, r.light, mat.translucent() ? r.translucent() : r.solid());
            MeshFx.outline(shapes[i], pose, MeshFx.outlineWidth(mat.outline(), pose), Materials.INK, r.ink());
        }
        r.flush();
        ImageIO.write(r.image(), "png", PREVIEW.resolve("shape_gallery.png").toFile());
        assertTrue(r.count(SoftRaster.BODY) > 0);
    }
}
