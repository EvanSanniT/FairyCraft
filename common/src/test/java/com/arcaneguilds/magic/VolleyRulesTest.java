package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A single-target volley fires its shots in the same tick. Without {@code reset_immunity}, Minecraft's
 * half-second hit immunity blocks every shot after the first, so Quick Draw's second bullet did nothing.
 */
class VolleyRulesTest {
    @Test
    void singleTargetVolleysLandEveryShot() throws Exception {
        List<String> bad = new ArrayList<>();
        for (MoveDef m : MagicKits.bundled().moves().values()) {
            var b = m.behavior();
            if (!b.type().equals(KnownBehaviors.PROJECTILE) || m.role() != MoveRole.SINGLE_TARGET) continue;
            if (b.integer("count", 1) <= 1 || b.flag("homing", false)) continue;
            if (!b.flag("reset_immunity", false) || b.integer("max_hits_per_target", 0) <= 0) bad.add(m.id());
        }
        assertTrue(bad.isEmpty(), () -> "Single-target volleys need reset_immunity and max_hits_per_target: " + bad);
    }
}
