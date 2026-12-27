package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.cosmetic.ExceedLook;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Evan (Dec 27): "I picked one and it stayed the same". Everything on the Exceed page has to change what one sees. */
class ExceedChoicesTest {
    private static final class Sum implements FxTarget {
        long sum = 7;

        private MeshFx.Sink sink() {
            return (x, y, z, c, u, v, l) -> sum = ((sum * 31 + Float.floatToIntBits(x)) * 31 + Float.floatToIntBits(y)) * 31 + Float.floatToIntBits(z) + 17L * c;
        }

        @Override public MeshFx.Sink solid() { return sink(); }
        @Override public MeshFx.Sink translucent() { return sink(); }
        @Override public MeshFx.Sink ink() { return sink(); }
        @Override public MeshFx.Sink glow() { return sink(); }
        @Override public int light() { return MeshFx.FULL_BRIGHT; }
    }

    private static long picture(String slug, ExceedLook look) {
        var out = new Sum();
        var stand = new MoveShapes.Frame().set(0, -1, 6, new double[] {-1, 0, 0}, new double[] {0, 1, 0}, new double[] {0, 0, 1});
        ExceedShapes.portrait(out, stand, slug, look, 10, MeshFx.FULL_BRIGHT);
        return out.sum;
    }

    /** The same as the server does with a click on the page. */
    private static ExceedLook click(String slug, ExceedLook look, String wish) {
        return look.wish(wish, 5).showing(wish, Set.of("carla", "pantherlily", "lector").contains(slug));
    }

    @Test
    void everyClickChangesTheExceed() {
        List<String> same = new ArrayList<>();
        for (String slug : ExceedShapes.SLUGS) for (String on : new String[] {"", "outfit=frog", "outfit=bunny", "outfit=none", "outfit=mantle", "hat=wizard"}) {
            ExceedLook look = on.isEmpty() ? ExceedLook.DEFAULT : ExceedLook.DEFAULT.wish(on, 5);
            long before = picture(slug, look);
            for (var slot : ExceedLook.Slot.values()) for (var c : slot.choices) {
                if (c.id().equals(look.pick(slot)) || !c.id().equals(ExceedLook.OWN) && !ExceedShapes.changes(slug, look, slot, c.id())) continue;
                if (c.id().equals(ExceedLook.OWN) && !ExceedShapes.changes(slug, look, slot, look.pick(slot))) continue;
                String wish = slot.key() + "=" + c.id();
                if (picture(slug, click(slug, look, wish)) == before) same.add(slug + " [" + on + "] " + wish);
            }
            for (var tint : ExceedLook.Tint.values()) {
                int seen = 0;
                for (int i = 1; i < ExceedLook.COLOURS.size(); i++) if (picture(slug, click(slug, look, tint.key() + "=" + i)) != before) seen++;
                if (seen < ExceedLook.COLOURS.size() - 2) same.add(slug + " [" + on + "] " + tint.key() + " " + seen);       // one may be its own colour
            }
        }
        assertTrue(same.isEmpty(), "clicks that change nothing: " + same);
    }

    @Test
    void whatItWearsAnywayIsNotOffered() {
        assertFalse(ExceedShapes.changes("happy", ExceedLook.DEFAULT, ExceedLook.Slot.OUTFIT, "pack"));
        assertFalse(ExceedShapes.changes("happy", ExceedLook.DEFAULT, ExceedLook.Slot.HAT, "none"));
        assertTrue(ExceedShapes.changes("happy", ExceedLook.DEFAULT, ExceedLook.Slot.OUTFIT, "none"));
        assertTrue(ExceedShapes.changes("carla", ExceedLook.DEFAULT, ExceedLook.Slot.OUTFIT, "pack"));
        assertTrue(ExceedShapes.changes("carla", ExceedLook.DEFAULT, ExceedLook.Slot.HAT, "none"), "Carla's bow comes off");
    }
}
