package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.ItemUpgrades.Path;
import com.arcaneguilds.magic.ItemUpgrades.Upgrade;
import com.arcaneguilds.magic.progress.XpCurve;
import org.junit.jupiter.api.Test;

import java.util.List;

/** Dec 24 unit tests for ItemUpgrades, StarDress helpers, and ItemKits.quickDraw. */
class CelestialRequipRulesTest {
    private static MagicData mage(School s, int level) {
        var d = new MagicData();
        assertTrue(d.bind(s, 0));
        d.setProgress(level, XpCurve.xpForLevel(level, 0, MagicKits.progression()), 0);
        return d;
    }

    @Test
    void itemUpgradesPathsScaleCorrectlyPveAndPvp() {
        var stronger = new Upgrade(10, Path.STRONGER);
        assertEquals(1.30, stronger.damage(false), 1e-6);
        assertEquals(1.03, stronger.damage(true), 1e-6);
        assertEquals(1.0, stronger.pace(), 1e-6);
        assertEquals(1.0, stronger.taken(false), 1e-6);
        assertEquals(1.10, stronger.spiritHealth(), 1e-6);

        var faster = new Upgrade(10, Path.FASTER);
        assertEquals(1.12, faster.pace(), 1e-6);
        assertEquals(1.10, faster.damage(false), 1e-6);
        // PvP damage scales per hit so DPS matches the same PVP_LEVEL growth as stronger.
        assertEquals(1.03, faster.damage(true) * faster.pace(), 1e-6);
        assertEquals(18, faster.ticks(20));
        assertEquals(4, new Upgrade(500, Path.FASTER).ticks(20));
        assertEquals(2, new Upgrade(500, Path.FASTER).ticks(2));

        var tougher = new Upgrade(10, Path.TOUGHER);
        assertEquals(1.0 / 1.15, tougher.taken(false), 1e-6);
        assertEquals(1.0 / 1.03, tougher.taken(true), 1e-6);
        assertEquals(1.30, tougher.spiritHealth(), 1e-6);
        assertEquals(1.0, tougher.damage(true), 1e-6);
        assertEquals(1.10, tougher.damage(false), 1e-6);

        assertEquals(4, ItemUpgrades.shards(0));
        assertEquals(64, ItemUpgrades.shards(100));
        assertEquals(100L, ItemUpgrades.jewel(0));
        assertEquals(1100L, ItemUpgrades.jewel(10));
        assertEquals(Path.FASTER, Path.parse("faster"));
        assertEquals(Path.TOUGHER, Path.parse("tougher"));
        assertEquals(Path.STRONGER, Path.parse("unknown"));
    }

    @Test
    void starDressHelpersAndLockMessage() {
        assertTrue(StarDress.is("arcaneguilds:star_dress_leo"));
        assertFalse(StarDress.is("arcaneguilds:white_drive"));
        assertEquals("leo", StarDress.sign("arcaneguilds:star_dress_leo"));
        assertEquals("", StarDress.sign("arcaneguilds:white_drive"));
        assertEquals("arcaneguilds:star_dress_aries", StarDress.id("aries"));
        assertEquals("arcaneguilds:key_aries", StarDress.key("aries"));
        // The dress opens with the spell its key opens with, an attack for both, not the first by name.
        assertEquals("arcaneguilds:gemini_twin_strike", StarDress.spells("gemini").getFirst().id());
        assertEquals("arcaneguilds:libra_gravity_change", StarDress.spells("libra").getFirst().id());
        assertNull(StarDress.missing("arcaneguilds:white_drive", List.of()));
        assertNull(StarDress.missing("arcaneguilds:star_dress_leo", List.of("leo")));
        assertNotNull(StarDress.missing("arcaneguilds:star_dress_leo", List.of("taurus")));
    }

    @Test
    void quickDrawAllowsOwnedNonSoulsAndBlocksUnownedOrSouls() {
        var c = MagicKits.active();
        var requip = mage(School.SWORD_MAGIC, 100);
        var moon = c.move("arcaneguilds:black_wing_moon_flash");
        assertNotNull(moon);
        assertFalse(ItemKits.quickDraw(c, requip, moon), "Unowned armour cannot quick-draw");
        assertTrue(ArsenalRules.grant(c, requip, "arcaneguilds:armor_black_wing"));
        assertTrue(ItemKits.quickDraw(c, requip, moon), "Owned armour can quick-draw");

        var cel = mage(School.CELESTIAL_SPIRIT, 100);
        var arrows = c.move("arcaneguilds:sagittarius_arrow_barrage");
        assertNotNull(arrows);
        assertFalse(ItemKits.quickDraw(c, cel, arrows), "Unowned key cannot quick-draw");
        assertTrue(ArsenalRules.grant(c, cel, "arcaneguilds:key_sagittarius"));
        assertTrue(ItemKits.quickDraw(c, cel, arrows), "Owned key can quick-draw");

        var demon = mage(School.DEMON, 100);
        var bite = c.move("arcaneguilds:goblin_sneak_bite");
        assertNotNull(bite);
        assertTrue(ArsenalRules.grant(c, demon, "arcaneguilds:soul_goblin"));
        assertFalse(ItemKits.quickDraw(c, demon, bite), "Souls keep their partial-form rule");
    }
}
