package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.world.spirit.ZodiacRules;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The Starlight bodies of the Spirit World's Keepers. Spirits summoned by magic have bodies of their own (SpiritFx). */
class StarlightFxTest {
    private static final List<String> SIXTEEN = List.of("leo", "aries", "aquarius", "gemini", "capricorn", "taurus",
            "cancer", "virgo", "libra", "scorpio", "sagittarius", "pisces", "lyra", "horologium", "pyxis", "ophiuchus");

    /** Records every solid vertex, and counts the other passes. */
    private static final class Rec implements FxTarget {
        final List<double[]> solid = new ArrayList<>();
        int translucent, ink, glow;
        public MeshFx.Sink solid() { return (x, y, z, c, u, v, l) -> solid.add(new double[] {x, y, z, c}); }
        public MeshFx.Sink translucent() { return (x, y, z, c, u, v, l) -> translucent++; }
        public MeshFx.Sink ink() { return (x, y, z, c, u, v, l) -> ink++; }
        public MeshFx.Sink glow() { return (x, y, z, c, u, v, l) -> glow++; }
        public int light() { return MeshFx.FULL_BRIGHT; }
    }

    private static Rec draw(String spirit, double walkPos, double walk, float alpha, boolean hurt) {
        var r = new Rec();
        StarlightFx.draw(r, 0, 0, 5, 0, 0, StarlightFx.id(spirit), 0, true, walkPos, walk, alpha, hurt);
        return r;
    }

    private static String shape(Rec r) {
        return r.solid.stream().map(p -> String.format("%.3f,%.3f,%.3f", p[0], p[1], p[2])).collect(Collectors.joining(";"));
    }

    @Test
    void everyZodiacSignAndTheFourSilverSpiritsHaveABody() {
        for (String s : SIXTEEN) {
            assertTrue(StarlightFx.id(s) >= 0, s);
            assertFalse(draw(s, 0, 0, 1, false).solid.isEmpty(), s);
        }
        for (String s : ZodiacRules.IDS) assertTrue(StarlightFx.id(s) >= 0, "Keeper " + s);
        assertEquals(-1, StarlightFx.id("plue"), "spirits outside the kit keep their own bodies");
    }

    @Test
    void walkingSwingsTheLegsAndStandingDoesNot() {
        for (String s : List.of("leo", "aries", "scorpio", "pyxis", "horologium")) {
            assertNotEquals(shape(draw(s, 0, 0, 1, false)), shape(draw(s, 0, 1, 1, false)), s);
            assertEquals(shape(draw(s, 0, 0, 1, false)), shape(draw(s, 3, 0, 1, false)), s);
        }
    }

    @Test
    void fadingUsesTheTranslucentPassAndHurtFlushesRed() {
        var faded = draw("leo", 0, 0, .4f, false);
        assertTrue(faded.solid.isEmpty() && faded.translucent > 0 && faded.ink == 0);
        var gone = draw("leo", 0, 0, 0, false);
        assertTrue(gone.solid.isEmpty() && gone.translucent == 0);
        var calm = draw("leo", 0, 0, 1, false);
        var hit = draw("leo", 0, 0, 1, true);
        assertEquals(shape(calm), shape(hit));
        double before = calm.solid.stream().mapToInt(p -> (int) p[3] >> 16 & 255).average().orElse(0);
        double after = hit.solid.stream().mapToInt(p -> (int) p[3] >> 16 & 255).average().orElse(0);
        assertTrue(after > before, before + " -> " + after);
    }
}
