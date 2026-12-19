package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.balance.BalanceReport;
import com.arcaneguilds.magic.balance.PowerScore;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.arcaneguilds.magic.kit.BehaviorDef;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.MoveRole;
import com.arcaneguilds.magic.kit.MoveShape;
import com.arcaneguilds.magic.kit.SchoolDef;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Step30RulesTest {
    @Test
    void scoresKnownExamples() {
        MoveDef bolt = move("bolt", 12, 20, 0, 1, 6, 20, BehaviorDef.NONE);
        MoveDef bind = move("bind", 10, 0, 8, 40, 0, 0,
                BehaviorDef.of(KnownBehaviors.BIND, Map.of("slow_ticks", 40, "duration_ticks", 20, "form_only", true)));
        MoveDef blink = move("blink", 0, 0, 0, 0, 4, 20, BehaviorDef.of(KnownBehaviors.BLINK));
        assertEquals(3, PowerScore.score(bolt), 1e-9);
        assertEquals(84, PowerScore.score(bind), 1e-9);
        // A zero-damage move is worth a starter-sized hit (10) times its effects alone (blink 0.2).
        assertEquals(0.5, PowerScore.score(blink), 1e-9);
    }

    @Test
    void kindsSeparateAttacksDefensesAndTransformations() {
        var wall = move("wall", 0, 0, 1.6, 1, 8, 20, BehaviorDef.of(KnownBehaviors.WALL, Map.of("hits", 2)));
        var aura = move("aura", 0, 0, 0, 1, 9, 20, BehaviorDef.of(KnownBehaviors.AURA,
                Map.of("duration_ticks", 60, "spell_cut", 0.6)));
        var form = move("form", 0, 0, 0, 1, 10, 20, BehaviorDef.of(KnownBehaviors.FORM,
                Map.of("drain_per_sec", 4.0, "melee_cut", 0.5, "wings", true)));
        var fists = move("fists", 12, 0, 0, 1, 10, 20, BehaviorDef.of(KnownBehaviors.FORM, Map.of("melee_damage", 12.0)));
        assertEquals(PowerScore.Kind.DEFENSE, PowerScore.kind(wall));
        assertEquals(PowerScore.Kind.DEFENSE, PowerScore.kind(aura));
        assertEquals(PowerScore.Kind.TRANSFORM, PowerScore.kind(form));
        assertEquals(PowerScore.Kind.ATTACK, PowerScore.kind(fists));
        // Wall: 2 hits x 12 HP x size 1.6 x 1.5 = 57.6 protect, x0.55, / 8 Mana.
        assertEquals(57.6 * 0.55 / 8, PowerScore.score(wall), 1e-9);
        // Aura: 0.6 cut x 100 x 3 s / 10 = 18, but defensives start from 20.
        assertEquals(20 * 0.55 / 9, PowerScore.score(aura), 1e-9);
        // Form: (1 + 0.25 cut + 0.3 wings) x 15 / max(drain 4, cost 10).
        assertEquals(1.55 * 15 / 10, PowerScore.score(form), 1e-9);
        assertEquals(44, PowerScore.display(2.2));
    }

    @Test
    void volleysOnlyStackWhenImmunityResetsAndFinishersPayForTheirForm() {
        var plain = move("plain", 6, 0, 0, 1, 6, 20, BehaviorDef.of(KnownBehaviors.PROJECTILE, Map.of("count", 4)));
        var reset = move("reset", 6, 0, 0, 1, 6, 20, BehaviorDef.of(KnownBehaviors.PROJECTILE,
                Map.of("count", 4, "max_hits_per_target", 3, "reset_immunity", true)));
        assertEquals(1.0, PowerScore.score(plain), 1e-9);
        assertEquals(3.0, PowerScore.score(reset), 1e-9);

        var entry = new MoveDef("arcaneguilds:soul", "arcaneguilds:test", 2, MoveRole.DEFENSIVE, MoveShape.BOLT,
                false, 0, 10, 20, 0, 0, 0, 1, List.of(), false, "arcaneguilds:soul", "soul",
                BehaviorDef.of(KnownBehaviors.FORM, Map.of("drain_per_sec", 4.0)), MoveDef.Fx.NONE, "none", "magic", false);
        var finisher = new MoveDef("arcaneguilds:finisher", "arcaneguilds:test", 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT,
                false, 0, 8, 0, 14, 0, 0, 1, List.of(), false, "arcaneguilds:soul", "finisher",
                BehaviorDef.of(KnownBehaviors.FINISHER, Map.of("required_form", "arcaneguilds:soul")),
                MoveDef.Fx.NONE, "none", "magic", false);
        // Alone: 14 / (8 Mana x 0.5 s). With its form: 14 / ((8 + 10) Mana x 1 s).
        assertEquals(3.5, PowerScore.score(finisher), 1e-9);
        assertEquals(14.0 / 18, PowerScore.score(finisher, Map.of(entry.id(), entry, finisher.id(), finisher)), 1e-9);
    }

    @Test
    void tiersDistinguishLostMagicFormsAndItems() {
        var lost = new SchoolDef("arcaneguilds:test", SchoolDef.Path.CASTER, true,
                List.of("arcaneguilds:starter"), false);
        var starter = move("starter", 1, 0, 0, 1, 1, 20, BehaviorDef.NONE);
        var pool = move("pool", 1, 0, 0, 1, 1, 20, BehaviorDef.NONE);
        var form = move("form", 1, 0, 0, 1, 1, 20, BehaviorDef.of(KnownBehaviors.STRIKE, Map.of("form_only", true)));
        var rare = new ArsenalEntry("arcaneguilds:test_item", "", ArsenalEntry.Rarity.RARE, "");
        assertEquals("lost_starter", PowerScore.tier(starter, lost, null));
        assertEquals("lost_pool", PowerScore.tier(pool, lost, null));
        assertEquals("form", PowerScore.tier(form, lost, null));
        assertEquals("item_rare", PowerScore.tier(form, lost, rare));
        var full = move("full", 0, 0, 0, 1, 20, 20, BehaviorDef.of(KnownBehaviors.FORM, Map.of("full", true)));
        assertEquals("form", PowerScore.tier(full, lost, null));
    }

    @Test
    void calibrationSkipsKnownOutliersAndUsesEvenMedian() {
        var settings = BalanceBands.DEFAULT;
        var calibrated = BalanceReport.calibrate(List.of(sample("low", 2), sample("high", 6),
                sample("direct_line", 40), sample("homing_shot", 80)), settings);
        // Two usable samples are too few for starter.attack, so the kind-wide band answers.
        assertEquals(null, calibrated.band("starter.attack"));
        var band = calibrated.band("starter", "attack");
        assertEquals(4, band.mid(), 1e-9);
        assertEquals(3.4, band.lo(), 1e-9);
        assertEquals(4.6, band.hi(), 1e-9);
        assertEquals(5, calibrated.percentOff(4.2, "any.attack"), 1e-9);
        assertTrue(band.contains(4.2));
        assertFalse(band.contains(4.7));
        var mixed = BalanceReport.calibrate(List.of(sample("a", 1), sample("b", 2), sample("c", 3),
                pool("p1", 50), pool("p2", 60), pool("p3", 70), pool("p4", 80)), settings);
        assertEquals(2, mixed.band("starter.attack").mid(), 1e-9);
        assertEquals(50, mixed.band("any.attack").mid(), 1e-9);
        // A Lost Magic starter with no band of its own is measured against the normal starter band.
        assertEquals(mixed.band("starter.attack").mid(), mixed.band("lost_starter", "attack").mid(), 1e-9);
        var three = BalanceReport.calibrate(List.of(sample("a", 1), sample("b", 2), sample("c", 9)), settings);
        assertEquals(2, three.band("starter.attack").mid(), 1e-9);
        assertEquals("Power 42 · band 34-46 (+5%)",
                new BalanceReport.Row("example", "school", "starter", "attack", 2.1,
                        new BalanceBands.Band(2, 1.7, 2.3)).tooltip());
    }

    @Test
    void authoredMovesScoreAndPhaseThreeFitsTheCommittedBands() throws IOException {
        var catalog = MagicKits.bundled();
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(catalog, bands);
        assertFalse(rows.isEmpty(), "No move data found");
        assertEquals(catalog.moves().size(), rows.stream().filter(row -> !row.kind().equals("weapon")).map(BalanceReport.Row::move).distinct().count());
        System.out.print(BalanceReport.csv(rows));

        List<String> failures = new ArrayList<>();
        for (var row : rows) {
            assertTrue(Double.isFinite(row.score()) && row.score() > 0, row.move() + " must score above zero");
            if (row.band() != null && row.band().contains(row.score())) continue;
            // Evan (Dec 10 and Dec 15): Direct Line and Homing Shot stay nerfed on purpose (rookie balance,
            // step 2.16); balance.json "ignore" keeps them out of the bands, so don't pull them back up.
            if (bands.ignore().contains(row.move())) continue;
            failures.add(row.move() + " [" + row.key() + "] · " + row.tooltip());
        }
        var rarityProblems = BalanceReport.rarityOrderProblems(bands);
        assertTrue(rarityProblems.isEmpty(), () -> "Item rarity must climb: " + String.join("; ", rarityProblems));
        assertTrue(failures.isEmpty(), () -> "Moves outside their committed band:\n" + String.join("\n", failures));
    }

    @Test
    void itemRarityClimbsFromCommonToLegendary() throws IOException {
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(MagicKits.bundled(), bands);
        assertEquals(List.of(), BalanceReport.rarityOrderProblems(bands));
        double previousBand = 0;
        double previousMean = 0;
        for (var rarity : ArsenalEntry.Rarity.values()) {
            String tier = "item_" + rarity.name().toLowerCase(java.util.Locale.ROOT);
            var band = bands.band(BalanceBands.key(tier, "attack"));
            assertNotNull(band, "Missing explicit band for " + tier + ".attack");
            assertNotNull(bands.band(BalanceBands.key(tier, "defense")), "Missing explicit band for " + tier + ".defense");
            assertTrue(band.mid() > previousBand, tier + " attack band must beat the tier below it");
            previousBand = band.mid();
            double mean = rows.stream()
                    .filter(r -> r.tier().equals(tier) && r.kind().equals("attack"))
                    .mapToDouble(BalanceReport.Row::score).average().orElse(0);
            assertTrue(mean > previousMean, tier + " item attack mean " + mean + " must beat " + previousMean);
            previousMean = mean;
        }
    }

    @Test
    void weaponBandsRiseFromCommonToLegendary() throws IOException {
        var bands = BalanceBands.bundled();
        var rows = BalanceReport.rows(MagicKits.bundled(), bands);
        double previous = 0;
        for (var rarity : com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.values()) {
            String tier = "item_" + rarity.name().toLowerCase(java.util.Locale.ROOT);
            var band = bands.band(tier, "weapon");
            assertNotNull(band, tier);
            assertTrue(band.mid() > previous, tier + " must have a higher weapon score");
            previous = band.mid();
            for (var kind : ArsenalEntry.Kind.values()) {
                assertTrue(rows.stream().anyMatch(row -> row.tier().equals(tier) && row.kind().equals("weapon")
                        && row.move().equals("arcaneguilds:weapon_" + kind.id())), kind + " missing from " + tier);
            }
        }
    }

    private static BalanceReport.Row pool(String name, double score) {
        return new BalanceReport.Row("arcaneguilds:" + name, "arcaneguilds:test", "pool", "attack", score, null);
    }

    private static BalanceReport.Row sample(String name, double score) {
        return new BalanceReport.Row("arcaneguilds:" + name, "arcaneguilds:test", "starter", "attack", score, null);
    }

    private static MoveDef move(String name, double damage, double range, double radius, int targets,
                                int cost, int cooldown, BehaviorDef behavior) {
        return new MoveDef("arcaneguilds:" + name, "arcaneguilds:test", 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT,
                false, 0, cost, cooldown, damage, range, radius, targets, List.of(), false, null, name, behavior,
                MoveDef.Fx.NONE, "none", "magic", false);
    }
}
