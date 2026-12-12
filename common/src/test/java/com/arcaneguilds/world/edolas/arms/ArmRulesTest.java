package com.arcaneguilds.world.edolas.arms;

import com.arcaneguilds.world.edolas.arms.ArmRules.Form;
import com.arcaneguilds.world.edolas.arms.ArmRules.Kind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArmRulesTest {
    @Test
    void legendariesPayTheirMultiple() {
        assertEquals(2, Kind.SEALED_FLAME_BLADE.cost());
        assertEquals(3, Kind.AIR_SHATTER_CANNON.cost());
        assertEquals(6, Kind.TEN_FORM_SPEAR.cost(), "3x");
        assertEquals(2, Kind.SHIFTING_GREATSWORD.cost(), "2x");
        assertEquals(2, Kind.CONDUCTORS_BATON.cost(), "2x");
        assertEquals(2, Kind.ROSE_SWORD.cost(), "2x");
        for (Kind k : Kind.values()) {
            assertEquals(k.legendary ? (k == Kind.TEN_FORM_SPEAR ? 3 : 2) : 1, k.multiplier, k.id);
            assertEquals(k, Kind.byId(k.id));
        }
        assertTrue(Kind.SEALED_FLAME_BLADE.illegal() && Kind.AIR_SHATTER_CANNON.illegal());
    }

    @Test
    void spearFormsCycleAndTheUltimateCostsDouble() {
        assertEquals(Form.ICE, Form.FIRE.next());
        assertEquals(Form.FIRE, Form.ULTIMATE.next());
        assertEquals(6, ArmRules.cost(Kind.TEN_FORM_SPEAR, Form.ICE));
        assertEquals(12, ArmRules.cost(Kind.TEN_FORM_SPEAR, Form.ULTIMATE));
        assertEquals(2, ArmRules.cost(Kind.ROSE_SWORD, Form.ULTIMATE), "form only matters for the spear");
        assertEquals(Form.FIRE, Form.of("nonsense"));
        assertEquals(Form.ANTI_MAGIC, Form.of("anti_magic"));
    }

    @Test
    void chargedAttacksNeedAFullSecond() {
        assertFalse(ArmRules.charged(19));
        assertTrue(ArmRules.charged(20));
    }

    @Test
    void greatswordReachGrowsWithTheCombo() {
        assertEquals(1, ArmRules.combo(0, Long.MIN_VALUE / 2, 100));
        assertEquals(2, ArmRules.combo(1, 100, 140), "within the window");
        assertEquals(1, ArmRules.combo(5, 100, 141), "too slow: starts over");
        assertEquals(0, ArmRules.reach(1));
        assertEquals(0.5, ArmRules.reach(2));
        assertEquals(3.0, ArmRules.reach(7));
        assertEquals(3.0, ArmRules.reach(50), "capped");
    }

    @Test
    void roseSoftensUpToThreeStacks() {
        assertEquals(0, ArmRules.nextStack(-1));
        assertEquals(2, ArmRules.nextStack(1));
        assertEquals(2, ArmRules.nextStack(2), "capped at three stacks");
        assertEquals(12, ArmRules.armourCut(2));
    }
}
