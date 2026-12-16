package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.client.fx.ExceedShapes;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/** Step 3.12c unit rules: 7 Dragon Slayers have Exceed companions instead of TravelModes, with unique slugs and taps. */
class Step312cRulesTest {
    private static final List<School> SLAYERS = List.of(
            School.FIRE_DRAGON_SLAYER,
            School.IRON_DRAGON_SLAYER,
            School.SKY_DRAGON_SLAYER,
            School.LIGHTNING_DRAGON_SLAYER,
            School.WHITE_DRAGON_SLAYER,
            School.SHADOW_DRAGON_SLAYER,
            School.POISON_DRAGON_SLAYER);

    @Test
    void everyDragonSlayerHasExceedAndNoTravelMode() {
        assertEquals(7, Exceeds.ALL.size());
        var slugs = new HashSet<String>();
        for (School s : SLAYERS) {
            assertNull(TravelModes.modeFor(s.id), s.id + " must not have a TravelModes form");
            var ex = Exceeds.forSchool(s.id);
            assertNotNull(ex, s.id + " must have an Exceed");
            assertFalse(ex.name().isEmpty());
            assertFalse(ex.tapName().isEmpty());
            assertTrue(slugs.add(ex.slug()), "Duplicate slug: " + ex.slug());
        }
        assertEquals(new HashSet<>(Arrays.asList(ExceedShapes.SLUGS)), slugs,
                "ExceedShapes.SLUGS matches Exceeds.ALL slugs");
    }

    @Test
    void nonDragonSlayersHaveNoExceed() {
        var catalog = MagicKits.bundled();
        for (var schoolId : catalog.schools().keySet()) {
            School s = School.find(schoolId);
            if (s != null && !SLAYERS.contains(s)) {
                assertNull(Exceeds.forSchool(schoolId), schoolId + " must not have an Exceed");
            }
        }
    }

    @Test
    void lostSavePreservesHideExceedDefaultFalse() {
        var empty = MagicData.Lost.EMPTY;
        assertFalse(empty.hideExceed());
        var hidden = empty.withHideExceed(true);
        assertTrue(hidden.hideExceed());
        assertFalse(hidden.withHideExceed(false).hideExceed());
    }
}
