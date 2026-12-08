package com.arcaneguilds.magic.behavior;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.kit.KnownBehaviors;

import org.junit.jupiter.api.Test;

class BehaviorMathTest {
    @Test
    void registryCoversAllKnownBehaviors() {
        assertEquals(KnownBehaviors.ALL, BehaviorRegistry.all().keySet(),
                "Every ID in KnownBehaviors must have a registered server SpellBehavior");
        for (String id : KnownBehaviors.ALL) {
            var b = BehaviorRegistry.get(id);
            assertNotNull(b);
            assertEquals(id, b.id());
        }
    }

    @Test
    void spreadAnglesAreSymmetric() {
        assertEquals(0.0, BehaviorMath.spreadAngleRad(0, 1, 0.2), 1e-6);
        assertEquals(-0.21, BehaviorMath.spreadAngleRad(0, 5, 0.105), 1e-6);
        assertEquals(0.0, BehaviorMath.spreadAngleRad(2, 5, 0.105), 1e-6);
        assertEquals(0.21, BehaviorMath.spreadAngleRad(4, 5, 0.105), 1e-6);
    }

    @Test
    void coneFilteringChecksRangeAndHalfAngle() {
        assertTrue(BehaviorMath.inCone(0, 0, 5, 0, 0, 1, 8, 30));
        assertTrue(BehaviorMath.inCone(2, 0, 5, 0, 0, 1, 8, 30)); // atan2(2, 5) ~= 21.8 deg
        assertFalse(BehaviorMath.inCone(4, 0, 4, 0, 0, 1, 8, 30)); // 45 deg > 30 deg
        assertFalse(BehaviorMath.inCone(0, 0, 9, 0, 0, 1, 8, 30)); // 9 > 8 range
        assertFalse(BehaviorMath.inCone(0, 0, -2, 0, 0, 1, 8, 30)); // behind caster
    }

    @Test
    void dashAndWaveDamageMath() {
        assertEquals(14.0, BehaviorMath.dashReach(false, 0, 14, 1.3), 1e-6);
        assertEquals(8.7, BehaviorMath.dashReach(true, 10, 14, 1.3), 1e-6);
        assertEquals(0.0, BehaviorMath.dashReach(true, 1.0, 14, 1.3), 1e-6);
        assertEquals(2.0, BehaviorMath.splitWaveDamage(6.0, 3), 1e-6);
    }

    @Test
    void headOnStruggleThresholdIsThirtyDegrees() {
        assertTrue(BehaviorMath.isHeadOn(0, 0, 1, 0, 0, -1));
        assertTrue(BehaviorMath.isHeadOn(0, 0, 1, 0.3, 0, -1)); // ~16.7 deg from opposite
        assertFalse(BehaviorMath.isHeadOn(0, 0, 1, 1, 0, -1)); // 45 deg from opposite > 30
        assertFalse(BehaviorMath.isHeadOn(0, 0, 1, 0, 0, 1)); // same direction
    }

    @Test
    void struggleResolutionRespectsElementsAndLinkedDamage() {
        var boost = BehaviorMath.resolveStruggle(12f, "fire", 6f, "fire");
        assertEquals(6f, boost.remainingA(), 1e-4f);
        assertEquals(0f, boost.remainingB(), 1e-4f);
        assertEquals(3.0f, BehaviorMath.linkedDamage(6.0f, 0.5), 1e-4f);
    }
}
