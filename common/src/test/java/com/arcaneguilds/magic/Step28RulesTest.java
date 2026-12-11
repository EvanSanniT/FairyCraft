package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.arcaneguilds.magic.kit.KitCatalogNbt;
import com.arcaneguilds.magic.kit.KitRules;
import com.arcaneguilds.magic.kit.MagicRole;
import com.arcaneguilds.magic.kit.PowerConfig;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.magic.progress.StatWeights;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

/** Step 2.8: magic roles, five mastery stars and the x10 display scale. */
class Step28RulesTest {
    /** Evan's roles (Dec 9 19:46-19:48 UTC, with Ice-Make as attacker and Solid Script as support). */
    static final Map<String, MagicRole> ROLES = Map.ofEntries(
            Map.entry("fire", MagicRole.ATTACKER), Map.entry("sword_magic", MagicRole.ATTACKER),
            Map.entry("demon", MagicRole.ATTACKER), Map.entry("heavenly_body", MagicRole.ATTACKER),
            Map.entry("guns_magic", MagicRole.ATTACKER), Map.entry("gravity_sword", MagicRole.ATTACKER),
            Map.entry("ice_make", MagicRole.ATTACKER),
            Map.entry("earth", MagicRole.TANK), Map.entry("beast", MagicRole.TANK), Map.entry("titan", MagicRole.TANK),
            Map.entry("high_speed", MagicRole.SPEED), Map.entry("teleport", MagicRole.SPEED),
            Map.entry("wind", MagicRole.SPEED), Map.entry("lightning", MagicRole.SPEED),
            Map.entry("animal_soul", MagicRole.SPEED),
            Map.entry("water", MagicRole.CONTROL), Map.entry("script_magic", MagicRole.CONTROL),
            Map.entry("seith_magic", MagicRole.CONTROL), Map.entry("edolas_staves", MagicRole.CONTROL),
            Map.entry("sensory_link", MagicRole.SUPPORT), Map.entry("celestial_spirit", MagicRole.SUPPORT),
            Map.entry("card_magic", MagicRole.SUPPORT), Map.entry("solid_script", MagicRole.SUPPORT));

    @Test
    void everyMagicHasEvansRoleAndGrowsItsRoleStatFastest() {
        var schools = MagicKits.bundled().schools();
        assertEquals(23, schools.values().stream().filter(s -> !s.lostMagic()).count());
        for (var s : schools.values()) {
            if (s.lostMagic()) continue; // Lost role assignments are checked in Step31RulesTest.
            String slug = s.id().substring(s.id().indexOf(':') + 1);
            assertEquals(ROLES.get(slug), s.role(), slug + " role");
            assertEquals(List.of(), KitRules.validate(s, MagicKits.bundled().moves()), slug + " passes the kit rule");
        }
        for (MagicRole r : MagicRole.values()) {
            if (r == MagicRole.NONE) continue;
            assertTrue(schools.values().stream().anyMatch(s -> s.role() == r), r + " has at least one magic");
        }
    }

    @Test
    void anOffRoleTopStatIsFlagged() {
        // A "tank" whose fastest stat is Speed breaks the rule.
        var w = new StatWeights(new double[] {0.1, 0.1, 0.1, 0.1, 0.1, 0.1, 0.4});
        var s = new SchoolDef("arcaneguilds:test", SchoolDef.Path.CASTER, false, List.of(), false, List.of(), w,
                Map.of(), List.of(), MagicRole.TANK);
        assertTrue(KitRules.validate(s, Map.of()).stream().anyMatch(p -> p.startsWith("a tank should grow")));
        var fine = new SchoolDef("arcaneguilds:test", SchoolDef.Path.CASTER, false, List.of(), false, List.of(), w,
                Map.of(), List.of(), MagicRole.SPEED);
        assertTrue(KitRules.validate(fine, Map.of()).stream().noneMatch(p -> p.contains("should grow")));
    }

    @Test
    void roleEdgesStaySmallSoEveryMageCanHoldTheirOwn() {
        assertTrue(MagicRole.ATTACK_BONUS <= 1.10f + 1e-6);
        // Evan (Dec 11): tanks need strong defense; their edge is the one bigger than about 10%.
        assertTrue(MagicRole.TANK_TAKEN >= 0.75f - 1e-6);
        assertTrue(MagicRole.SPEED_BONUS <= 0.10 + 1e-9);
        assertTrue(MagicRole.CONTROL_SLOW_TICKS <= 20);
        assertTrue(MagicRole.SUPPORT_REGEN <= 1.25f + 1e-6);
        assertEquals(MagicRole.SUPPORT, MagicRole.of("Support"));
        assertEquals(MagicRole.NONE, MagicRole.of(null));
    }

    @Test
    void masteryHasFiveLevelsAndGrowthWaitsForTheSecond() {
        assertEquals(5, Mastery.MAX_LEVEL);
        assertEquals(128, Mastery.usesFor(MoveGrowth.GROW_AT), "Step 2.11: moves grow at Level 2 (128 uses)");
        assertEquals("Lv 5", Mastery.label(5));
    }

    @Test
    void numbersShowTenTimesBigger() {
        var p = MagicKits.bundledPower();
        assertEquals(10, p.displayScale());
        assertEquals(1000, p.shown(p.mageMaxHealth()), "100 HP reads 1,000");
        assertEquals(125, p.shown(12.5), "12.5 damage reads 125");
        assertEquals(1, PowerConfig.parse(JsonParser.parseString("{\"display_scale\": 0}").getAsJsonObject()).displayScale());
        assertEquals(100, PowerConfig.parse(JsonParser.parseString("{\"display_scale\": 100}").getAsJsonObject()).displayScale());
        var tag = KitCatalogNbt.write(MagicKits.bundled(), p, MagicKits.progression(), MagicKits.stats());
        assertEquals(10, KitCatalogNbt.readPower(tag).displayScale(), "the scale reaches clients");
        var roles = KitCatalogNbt.read(tag).schools();
        assertEquals(MagicRole.TANK, roles.get("arcaneguilds:earth").role(), "roles reach clients");
        assertNotNull(roles.get("arcaneguilds:solid_script"));
        assertNull(roles.get("arcaneguilds:nope"));
    }
}
