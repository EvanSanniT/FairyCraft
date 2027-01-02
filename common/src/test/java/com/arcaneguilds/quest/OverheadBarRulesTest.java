package com.arcaneguilds.quest;

import net.minecraft.world.BossEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OverheadBarRulesTest {
    @Test
    void aBarNamesItsBossAndNoOtherBarDoes() {
        for (int id : new int[] {0, 1, 4711, Integer.MAX_VALUE}) assertEquals(id, OverheadBarRules.entity(OverheadBarRules.id(id)));
        assertEquals(-1, OverheadBarRules.entity(UUID.randomUUID()));
        assertEquals(-1, OverheadBarRules.entity(new UUID(0, 12)));
    }

    @Test
    void theBarIsReadableAndNeverFillsTheView() {
        // Seen at 70 degrees on a 1080p screen: 771 pixels to a radian.
        for (double far = 3; far <= 26; far += .5) {
            double pixels = OverheadBarRules.WIDTH * OverheadBarRules.scale(far, 2) / far * 771;
            assertTrue(pixels >= 200 && pixels <= 400, far + " blocks: " + pixels + " pixels wide");
        }
        assertTrue(OverheadBarRules.scale(60, 2) < OverheadBarRules.scale(60, 12), "a giant's bar is still readable from afar");
    }

    @Test
    void everyColourAndNotchOfTheGameIsKnown() {
        var seen = new java.util.HashSet<Integer>();
        for (var c : BossEvent.BossBarColor.values()) assertTrue(seen.add(OverheadBarRules.colour(c.name())), c + " has its own colour");
        for (var o : BossEvent.BossBarOverlay.values())
            assertEquals(o == BossEvent.BossBarOverlay.PROGRESS ? 1 : Integer.parseInt(o.name().substring(8)), OverheadBarRules.notches(o.name()));
        assertEquals(1, OverheadBarRules.nameScale(80));
        assertEquals(.5f, OverheadBarRules.nameScale(300));
    }
}
