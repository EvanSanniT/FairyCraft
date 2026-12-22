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

    /** Evan (Dec 22): particles are for Slayer magic. Any other school only gets them when its element is smoke or fire. */
    @Test
    void otherSchoolsOnlyUseParticlesWhereTheSpellNeedsThem() {
        var solidStuff = java.util.Set.of("fur", "feather", "scale", "shell", "stone", "bone", "brass", "water", "spirit", "iron");
        var frame = new MoveShapes.Frame().set(3, -1, 4, new double[] {-1, 0, 0}, new double[] {0, 1, 0},
                new double[] {0, 0, 1});
        for (var look : com.arcaneguilds.magic.kit.SpellLookTables.ALL.values()) {
            if (look.school().endsWith("_slayer")) continue;
            var seen = new Counter();
            for (int tick = 2; tick < 16; tick += 2)
                SpellMotions.draw(seen, frame, look, false, 7, 3, tick, 18, 0x80A0FF, false, false);
            boolean fog = java.util.Set.of("breath", "cloud", "cloudshot", "gate").contains(look.kind());
            if (!fog) assertTrue(seen.solid > 0, look.id() + " has no solid shape");
            if (!fog && solidStuff.contains(look.style())) assertEquals(0, seen.flames, look.id() + " draws particles it does not need");
        }
    }
}
