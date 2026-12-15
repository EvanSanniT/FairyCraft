package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.PowerScore;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.progress.MageRank;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Step 3.13 (Balance pass): guards movement-form parity, prestige +12%, power-up 9 Mana/s drain,
 * Water Lock / Teleport cooldown invariants, 1st-gen Dragon Slayer scoring, and area volley rules.
 */
class Step313RulesTest {
    @Test
    void movementFormsFollowParityAndLightningStartsFromFourteenManaAndTwoPointFiveSeconds() {
        var lightning = TravelModes.MODES.get("arcaneguilds:lightning");
        var blink = TravelModes.MODES.get("arcaneguilds:teleport");
        var star = TravelModes.MODES.get("arcaneguilds:celestial_spirit");
        assertNotNull(lightning);
        assertTrue(lightning.cost() >= 14, "Lightning Travel costs at least 14 Mana");
        assertTrue(lightning.cooldownTicks() >= 50, "Lightning Travel cooldown is at least 2.5 s");
        assertEquals(12, blink.cost(), 1e-6);
        assertEquals(40, blink.cooldownTicks(), "Teleport: Blink keeps 2 s cooldown");
        assertEquals(40, star.cooldownTicks(), "Star Step matches the 2 s blink floor");

        var highSpeed = TravelModes.MODES.get("arcaneguilds:high_speed");
        var water = TravelModes.MODES.get("arcaneguilds:water");
        var ice = TravelModes.MODES.get("arcaneguilds:ice_make");
        var flight = TravelModes.MODES.get("arcaneguilds:sword_magic");
        var meteor = TravelModes.MODES.get("arcaneguilds:heavenly_body");
        assertTrue(water.startDistance() > 0 && water.fullDistance() < highSpeed.fullDistance());
        assertTrue(ice.startDistance() > 0 && ice.fullDistance() < highSpeed.fullDistance());
        assertTrue(flight.startDistance() < highSpeed.startDistance() && flight.fullDistance() < highSpeed.fullDistance());
        assertTrue(meteor.startDistance() < highSpeed.startDistance() && meteor.fullDistance() < highSpeed.fullDistance());
        assertTrue(meteor.drainPerSec() > highSpeed.drainPerSec(), "Meteor pays more drain for hovering");
    }

    @Test
    void fullPowerUpsKeepFlatNineDrainAndPrestigeStaysTwelvePercentPerTier() {
        var powerups = MagicKits.bundled().powerUps();
        for (String id : List.of("arcaneguilds:dragon_force", "arcaneguilds:god_slayer_state",
                "arcaneguilds:demonization", "arcaneguilds:fire_dragon_king_mode")) {
            assertEquals(9.0f, powerups.get(id).drainPerSec(), 1e-6, id + " keeps flat 9 Mana/s drain");
        }
        assertEquals(0.12f, MageRank.PRESTIGE_DAMAGE, 1e-6);
        for (int p = 0; p <= 5; p++) {
            assertEquals(1.0f + 0.12f * p, MageRank.prestigeDamage(p), 1e-6);
        }
    }

    @Test
    void waterLockTeleportCooldownsAreaVolleysAndFirstGenScoringHold() throws IOException {
        var catalog = MagicKits.bundled();
        var lock = catalog.move("arcaneguilds:water_lock");
        assertTrue(lock.behavior().flag("cooldown_until_end", false));
        assertEquals(60, lock.behavior().integer("duration_ticks", 0));
        assertEquals(100, lock.behavior().integer("cooldown_after_end_ticks", 0));

        for (String tp : List.of("arcaneguilds:direct_line", "arcaneguilds:direct_line_rescue",
                "arcaneguilds:direct_line_drop", "arcaneguilds:direct_line_recall")) {
            assertEquals(40, catalog.move(tp).cooldownTicks(), tp + " keeps 2 s cooldown");
        }

        for (String volley : List.of("arcaneguilds:revolvers_ricochet", "arcaneguilds:card_storm",
                "arcaneguilds:heavens_wheel_circle_sword", "arcaneguilds:heavens_wheel_sword_storm")) {
            assertFalse(catalog.move(volley).behavior().flag("reset_immunity", false),
                    volley + " lands 1 hit per target like in game");
        }

        var fireDragon = catalog.schools().get(School.FIRE_DRAGON_SLAYER.id);
        var ironFist = catalog.move("arcaneguilds:fire_dragons_iron_fist");
        double raw = PowerScore.score(ironFist, null, catalog.moves());
        double gen1 = PowerScore.score(ironFist, fireDragon, catalog.moves());
        assertEquals(raw * 1.1, gen1, 1e-9, "1st-gen Dragon Slayer +10% counts in PowerScore");

        var bands = BalanceBands.bundled();
        for (String tier : List.of("lost_starter", "lost_pool")) {
            assertNotNull(bands.band(BalanceBands.key(tier, "attack")), tier + ".attack");
            assertNotNull(bands.band(BalanceBands.key(tier, "defense")), tier + ".defense");
        }
        assertNotNull(bands.band("weapon_art.attack"));
        assertTrue(bands.band("item_legendary.attack").mid() > bands.band("item_epic.attack").mid());
        assertEquals(ArsenalEntry.Rarity.values().length, 5);
    }
}
