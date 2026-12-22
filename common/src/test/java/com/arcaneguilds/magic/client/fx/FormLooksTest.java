package com.arcaneguilds.magic.client.fx;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 22): movement forms and transformations get the same care as the spells, each with its own feel. */
class FormLooksTest {
    /** The most one form may add to a frame; twenty mages can be in one at once. */
    private static final int MAX_VERTICES = 16_000;

    private static final class Counter implements FxTarget {
        int count;
        final double[] far = {0};

        private MeshFx.Sink sink() {
            return (x, y, z, c, u, v, l) -> {
                assertTrue(Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z), "a point is not a number");
                far[0] = Math.max(far[0], Math.hypot(x, z - 6));
                count++;
            };
        }

        @Override public MeshFx.Sink solid() { return sink(); }
        @Override public MeshFx.Sink translucent() { return sink(); }
        @Override public MeshFx.Sink ink() { return sink(); }
        @Override public MeshFx.Sink glow() { return sink(); }
        @Override public int light() { return MeshFx.FULL_BRIGHT; }
    }

    private static MoveShapes.Frame frame() {
        return new MoveShapes.Frame().set(0, -1, 6, new double[] {-1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1});
    }

    @Test
    void everyMovementFormDrawsAndStaysCheap() {
        for (String kind : FormShapes.HELD)
            for (double moving : new double[] {0, 1})
                for (int tick = 1; tick < 80; tick += 7) {
                    Counter full = new Counter(), low = new Counter(), first = new Counter();
                    FormShapes.held(full, frame(), kind, tick, moving, false, false);
                    FormShapes.held(low, frame(), kind, tick, moving, true, false);
                    FormShapes.held(first, frame(), kind, tick, moving, false, true);
                    assertTrue(full.count > 0, kind + " draws nothing at " + tick);
                    assertTrue(full.count <= MAX_VERTICES, kind + " draws " + full.count + " vertices");
                    assertTrue(low.count <= full.count, kind + " costs more on low effects");
                    assertTrue(first.count <= full.count, kind + " hides more of the mage's own view");
                    assertTrue(full.far[0] < 7, kind + " reaches " + full.far[0] + " blocks from the mage");
                }
    }

    @Test
    void everyTapDrawsUntilItEnds() {
        for (String kind : FormShapes.TAPS) {
            for (double age = .5; age < 11; age += 1.5) {
                var seen = new Counter();
                FormShapes.tap(seen, frame(), kind, 5, 0, age, 14, 7, false);
                assertTrue(seen.count > 0, kind + " draws nothing at " + age);
                assertTrue(seen.count <= MAX_VERTICES, kind + " draws " + seen.count + " vertices");
            }
            var over = new Counter();
            FormShapes.tap(over, frame(), kind, 5, 0, 14, 14, 7, false);
            assertEquals(0, over.count, kind + " is still there after it ended");
            FormShapes.tap(new Counter(), frame(), kind, 0, 3, 4, 14, 7, false); // straight up
        }
    }

    /** The movement spells share five moves, so what they leave behind has to be the school's own. */
    @Test
    void everySchoolDodgesInItsOwnElement() {
        String[] schools = {"fire", "water", "wind", "ice_make", "lightning", "earth", "gravity_sword", "heavenly_body", "card_magic",
                "solid_script", "script_magic", "seith_magic", "sensory_link", "guns_magic", "crash", "arc_of_embodiment", "edolas_staves",
                "memory_make", "arc_of_time", "teleport", "high_speed", "animal_soul", "demon", "titan", "celestial_spirit",
                "fire_dragon_slayer", "sky_god_slayer", "iron_dragon_slayer", "ice_devil_slayer", "white_dragon_slayer"};
        for (String school : schools)
            for (String kind : new String[] {"dash", "blink", "slide", "glide", "back"})
                for (double age = 1; age < 11; age += 2) {
                    String what = school + " " + kind + " at " + age;
                    Counter full = new Counter(), low = new Counter(), first = new Counter();
                    DodgeShapes.draw(full, frame(), "arcaneguilds:" + school, kind, 0x7FB0E0, 5, age, 12, 7, false, false);
                    DodgeShapes.draw(low, frame(), "arcaneguilds:" + school, kind, 0x7FB0E0, 5, age, 12, 7, true, false);
                    DodgeShapes.draw(first, frame(), "arcaneguilds:" + school, kind, 0x7FB0E0, 5, age, 12, 7, false, true);
                    assertTrue(full.count > 0, what + " draws nothing");
                    assertTrue(full.count <= MAX_VERTICES, what + " draws " + full.count + " vertices");
                    assertTrue(low.count <= full.count, what + " costs more on low effects");
                    if (age < 7) assertTrue(first.count > 0, what + " can't be seen by the mage");
                }
    }

    @Test
    void everyCreatureBringsItsElementAndItsOwnBurst() {
        for (String slug : SoulShapes.SLUGS) assertNotNull(FormAura.of(SoulShapes.PREFIX + slug), slug + " has no feel");
        for (var life : FormAura.LIVES.values())
            assertTrue(SpellMotions.GROUND.contains(life.burst()), life.slug() + ": " + life.burst() + " does not stand round the mage");
        long souls = Arrays.stream(SoulShapes.SLUGS).map(FormAura.LIVES::get)
                .map(l -> l.style() + l.feel() + l.tint() + l.burst() + l.count() + l.scale()).distinct().count();
        assertEquals(SoulShapes.SLUGS.length, souls, "two creatures change in the same way");
        for (String slug : SoulShapes.SLUGS)
            for (String look : new String[] {SoulShapes.PREFIX + slug, SoulShapes.PREFIX + slug + SoulShapes.PARTIAL}) {
                boolean partial = SoulShapes.partial(look);
                for (int tick = 12; tick < 60; tick += 9) {
                    Counter full = new Counter(), low = new Counter();
                    FormAura.draw(full, frame(), look, tick, tick % 2, partial, false);
                    FormAura.draw(low, frame(), look, tick, tick % 2, partial, true);
                    assertTrue(full.count > 0, look + " has nothing of the creature round it");
                    assertTrue(full.count <= MAX_VERTICES / 2, look + " draws " + full.count + " vertices all the time");
                    assertTrue(low.count <= full.count, look + " costs more on low effects");
                }
                var burst = new Counter();
                assertTrue(FormAura.burst(burst, frame(), look, 8, 20, false));
                assertTrue(burst.count > 0, look + " changes without a burst");
            }
        assertFalse(FormAura.burst(new Counter(), frame(), "arcaneguilds:fire_ball", 8, 20, false));
    }
}
