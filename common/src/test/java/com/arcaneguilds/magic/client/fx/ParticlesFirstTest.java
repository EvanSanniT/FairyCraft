package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.kit.SlayerLookTable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 22): Slayer looks are made of particles; bare solid 3D shapes look tacky. This keeps it that way. */
class ParticlesFirstTest {
    private static final class Counter implements FxTarget {
        int solid, flames;

        @Override public MeshFx.Sink solid() { return (x, y, z, c, u, v, l) -> solid++; }
        @Override public MeshFx.Sink translucent() { return (x, y, z, c, u, v, l) -> flames++; }
        @Override public MeshFx.Sink ink() { return (x, y, z, c, u, v, l) -> { }; }
        @Override public MeshFx.Sink glow() { return (x, y, z, c, u, v, l) -> { }; }
        @Override public int light() { return MeshFx.FULL_BRIGHT; }
    }

    @Test
    void everySlayerLookIsMostlyParticles() {
        var frame = new MoveShapes.Frame().set(3, -1, 4, new double[] {-1, 0, 0}, new double[] {0, 1, 0},
                new double[] {0, 0, 1});
        for (var look : SlayerLookTable.LOOKS.values()) {
            var seen = new Counter();
            for (int tick = 2; tick < 16; tick += 2)
                SpellMotions.draw(seen, frame, look, false, 7, 3, tick, 18, 0x80A0FF, false, false);
            assertTrue(seen.flames > 0, look.id() + " draws no particles");
            boolean hard = look.style().contains("ice") || look.style().startsWith("iron") || look.kind().equals("flask");
            if (!hard) assertEquals(0, seen.solid, look.id() + " draws bare solid shapes");
            assertTrue(seen.flames > seen.solid, look.id() + " is more model than particles");
        }
    }

    /**
     * Evan (Dec 22): every spell has to feel like its own element. Water, wind and fire are the element itself, running;
     * every other school keeps its solid shapes, with only its own kind of loose bits round them.
     */
    @Test
    void otherSchoolsFeelLikeTheirElement() {
        var frame = new MoveShapes.Frame().set(3, -1, 4, new double[] {-1, 0, 0}, new double[] {0, 1, 0},
                new double[] {0, 0, 1});
        for (var look : com.arcaneguilds.magic.kit.SpellLookTables.ALL.values()) {
            if (look.school().endsWith("_slayer")) continue;
            var feel = ElementFeel.of(look.school(), look.style());
            assertNotEquals(ElementFeel.Feel.NONE, feel, look.id() + " has no element feel");
            Counter seen = new Counter(), cheap = new Counter();
            int most = 0;
            for (int tick = 2; tick < 16; tick += 2) {
                int before = seen.solid + seen.flames;
                SpellMotions.draw(seen, frame, look, false, 7, 3, tick, 18, 0x80A0FF, false, false);
                most = Math.max(most, seen.solid + seen.flames - before);
                SpellMotions.draw(cheap, frame, look, false, 7, 3, tick, 18, 0x80A0FF, true, false);
            }
            assertTrue(seen.flames > 0, look.id() + " has nothing of its element round it");
            boolean fog = java.util.Set.of("breath", "cloud", "cloudshot").contains(look.kind());
            if (!fog && !feel.flows()) assertTrue(seen.solid > 0, look.id() + " has no solid shape");
            assertTrue(most <= MAX_VERTICES, look.id() + " draws " + most + " vertices in one frame");
            assertTrue(cheap.solid + cheap.flames <= seen.solid + seen.flames, look.id() + " costs more on low effects: " + (cheap.solid + cheap.flames) + " against " + (seen.solid + seen.flames));
        }
    }

    /** Well under the biggest Slayer looks (about 36,000), so the element touches stay inside the frame budget. */
    private static final int MAX_VERTICES = 25000;
}
