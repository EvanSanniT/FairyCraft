package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

/** The Dragon Slayers' forms: whole from every side, both elements in a form of two, the face never hidden, not too heavy. */
class DragonFormsTest {
    private static final String[][] FORMS = {
            {"dragon_force", "fire_dragon_slayer"}, {"dragon_force", "lightning_dragon_slayer"}, {"dragon_force", "iron_dragon_slayer"},
            {"dragon_force", "sky_dragon_slayer"}, {"dragon_force", "poison_dragon_slayer"}, {"dragon_force", "white_dragon_slayer"},
            {"dragon_force", "shadow_dragon_slayer"}, {"white_drive", "white_dragon_slayer"}, {"shadow_drive", "shadow_dragon_slayer"},
            {"fire_dragon_king_mode", "fire_dragon_slayer"}, {"lightning_flame_mode", "fire_dragon_slayer"},
            {"iron_shadow_mode", "iron_dragon_slayer"}, {"white_shadow_mode", "shadow_dragon_slayer"}};

    /** Counts what is drawn, and how much of it lies between the eye and the mage's face. */
    private static final class Count implements FxTarget, MeshFx.Sink {
        int corners, onFace;
        double reach;
        final Set<Integer> colours = new HashSet<>();
        final double far;

        Count(double far) { this.far = far; }

        @Override
        public void vertex(float x, float y, float z, int argb, float u, float v, int light) {
            assertTrue(Float.isFinite(x + y + z), "a broken corner");
            corners++;
            colours.add(argb & 0xFFFFFF);
            reach = Math.max(reach, Math.hypot(x, z - far));
            // The eye looks along +z at the mage's head, 1.5 to 1.9 up.
            if (z < far - .2 && Math.abs(x) < .2 && y > 1.5 && y < 1.85) onFace++;
        }

        @Override public int light() { return MeshFx.FULL_BRIGHT; }
        @Override public MeshFx.Sink solid() { return this; }
        @Override public MeshFx.Sink translucent() { return this; }
        @Override public MeshFx.Sink ink() { return this; }
        @Override public MeshFx.Sink glow() { return this; }
    }

    private static float[] limbs() {
        float[] l = new float[MoveShapes.LIMB_FLOATS];
        l[MoveShapes.LEFT_ARM] = 5;
        l[MoveShapes.LEFT_ARM + 1] = 2;
        l[MoveShapes.RIGHT_ARM] = -5;
        l[MoveShapes.RIGHT_ARM + 1] = 2;
        return l;
    }

    private static Count draw(String[] form, double turn, double age, double erupt, boolean low, double wind) {
        var count = new Count(4);
        DragonForms.draw(count, new Matrix4f().translate(0, 0, 4).rotateY((float) turn), limbs(), "arcaneguilds:" + form[0], "arcaneguilds:" + form[1],
                age, erupt, 0, -wind, low);
        return count;
    }

    @Test
    void everyFormIsWholeFromEverySide() {
        for (var form : FORMS) for (int side = 0; side < 8; side++) {
            var c = draw(form, side * Math.PI / 4, 31 + side * 7, 1e9, false, 0);
            assertTrue(c.corners > 6000, form[0] + " " + form[1] + " is thin from side " + side + ": " + c.corners);
            assertTrue(c.reach < 3.6, form[0] + " reaches " + c.reach);
        }
    }

    @Test
    void theFaceStaysFree() {
        for (var form : FORMS) {
            int on = 0, all = 0;
            for (int age = 0; age < 120; age++) {
                // Turned to the eye: the body's own front.
                var c = draw(form, Math.PI, age * 1.7, 1e9, false, 0);
                on += c.onFace;
                all += c.corners;
            }
            assertTrue(on < all * .004, form[0] + " " + form[1] + " hides the face: " + on + " of " + all);
        }
    }

    @Test
    void twoElementsAlwaysShowBoth() {
        for (int i = 10; i < FORMS.length; i++) {
            var f = DragonForms.of("arcaneguilds:" + FORMS[i][0], "arcaneguilds:" + FORMS[i][1]);
            assertNotSame(f.first(), f.second());
            for (int side = 0; side < 8; side++) for (int age = 0; age < 60; age += 9) {
                var seen = draw(FORMS[i], side * Math.PI / 4, age, 1e9, false, 0).colours;
                for (var e : new DragonFlames.Element[] {f.first(), f.second()}) {
                    int own = 0;
                    for (int rgb : e.mid()) if (seen.contains(rgb)) own++;
                    assertTrue(own >= 4, FORMS[i][0] + " lost one of its elements from side " + side);
                }
            }
        }
    }

    @Test
    void aFormIsNotTooHeavy() {
        for (var form : FORMS) {
            int held = draw(form, .4, 50, 1e9, false, .2).corners / 4, far = draw(form, .4, 50, 1e9, true, .2).corners / 4, start = 0;
            for (int e = 0; e < DragonForms.ERUPT; e += 2) start = Math.max(start, draw(form, .4, 50 + e, e, false, 0).corners / 4);
            System.out.println("form " + form[0] + " " + form[1] + " quads held " + held + " low " + far + " starting " + start);
            assertTrue(far < held * .7, form[0] + " is as heavy with reduced motion: " + far + " of " + held);
            assertTrue(held < 16000, form[0] + " " + held);
            assertTrue(start < 42000, form[0] + " starts with " + start);
        }
    }

    @Test
    void flamesLoopWithoutAJump() {
        for (var kind : DragonFlames.Kind.values()) {
            if (kind == DragonFlames.Kind.BOLT) continue; // a bolt is meant to jump
            for (double t = .05; t < 1; t += .1) for (double y = -.8; y <= .8; y += .2)
                assertEquals(DragonFlames.tone(kind, t, y, 1, 0), DragonFlames.tone(kind, t, y, 1, 1 - 1e-9), 2, kind + " jumps at " + t + "," + y);
        }
    }

    @Test
    void otherPowerUpsAreLeftAlone() {
        for (String id : new String[] {"demonization", "god_slayer_state", "star_dress"}) assertFalse(DragonForms.is("arcaneguilds:" + id));
        for (String id : DragonForms.all()) assertTrue(DragonForms.is(id));
    }
}
