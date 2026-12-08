package com.arcaneguilds.magic.kit;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.Move;
import com.arcaneguilds.magic.School;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Generates the dev-only starter balance sheet across all 40 Phase 1 moves and flags any move more
 * than 15% off the median of its role (look-update.md section 4.4 / 9).
 */
class StarterBalanceSheetTest {
    private static final double MAX_MEDIAN_DRIFT = 0.15;

    /**
     * Explicit design outliers allowed outside ±15% of role median with gameplay rationale (e.g.
     * integer half-heart rounding 5/7 vs median 6 = ±16.7%, heavy CC pins, or once-per-form bursts).
     */
    private static final Map<String, String> DOCUMENTED_OUTLIERS = Map.ofEntries(
            Map.entry("arcaneguilds:soul_extinctor", "once-per-form finisher (dmg/cost)"),
            Map.entry("arcaneguilds:iron_rock_spikes", "long immobilize CC trade-off (dmg/DPS)"),
            Map.entry("arcaneguilds:black_wing_moon_flash", "melee dash risk bonus (7 dmg = +16.7%)"),
            Map.entry("arcaneguilds:homing_shot", "auto-lock range surcharge (cost +22.2%, DPS -17.6%)"),
            Map.entry("arcaneguilds:yuri_lightning_magic", "5 dmg integer rounding vs median 6 (-16.7%)"),
            Map.entry("arcaneguilds:storm_shred", "5 total dmg integer rounding vs median 6 (-16.7%)"),
            Map.entry("arcaneguilds:water_slicer", "5 dmg (-16.7%), fast lane cost (15 = -25.0%)"),
            Map.entry("arcaneguilds:purple_net", "5 dmg DoT/slow integer rounding (-16.7%)"),
            Map.entry("arcaneguilds:tornado_shot", "5 dmg line knockback integer rounding (-16.7%)"),
            Map.entry("arcaneguilds:open_gate_aquarius", "5 dmg knockback wave, 10t tell (-16.7% dmg)"),
            Map.entry("arcaneguilds:gravity_change", "5 dmg + Slowness II (-16.7% dmg)"),
            Map.entry("arcaneguilds:heavens_wheel_blumenblatt", "7 dmg blitz melee risk (+16.7% dmg)"),
            Map.entry("arcaneguilds:thunderbolts_fate", "7 dmg AoE (+16.7% dmg)"),
            Map.entry("arcaneguilds:thunder_palace", "4t tell + 15t warning detonation (+30.0% raw recast DPS)"),
            Map.entry("arcaneguilds:animal_soul_penguin", "6t tell + 8t hop slam exposure (+20.0% raw recast DPS)"),
            Map.entry("arcaneguilds:satan_soul", "flight form entry surcharge (cost +22.2%)"));

    private record Entry(
            MoveDef def,
            Move enumMove,
            double effectiveDamage,
            double cycleSeconds,
            double dps,
            double dmgPerCost,
            int hitsToDefeatPlayer) {}

    @Test
    void shippedMovesMatchEnumAndWriteBalanceSheet() throws IOException {
        Path root = Path.of("src/main/resources/data/arcaneguilds/magic");
        if (!Files.isDirectory(root)) root = Path.of("common").resolve(root);
        Map<String, MoveDef> defs = new HashMap<>();
        try (var files = Files.list(root.resolve("moves"))) {
            for (var f : files.toList()) {
                String id = "arcaneguilds:" + f.getFileName().toString().replace(".json", "");
                defs.put(id, KitJson.move(id, JsonParser.parseString(Files.readString(f)).getAsJsonObject()));
            }
        }
        assertEquals(19, School.values().length, "expected 19 Phase 1 starter schools (Dynamic Ice-Make merged into Ice-Make, Dec 8)");
        assertEquals(40, Move.values().length, "expected 40 built-in moves (38 starters + Ice-Make pool: Lance, Snow Dragon)");
        assertEquals(40, defs.size(), "expected 40 move JSON files");

        List<Entry> entries = new ArrayList<>();
        Map<MoveRole, List<Entry>> byRole = new EnumMap<>(MoveRole.class);
        for (MoveRole r : MoveRole.values()) byRole.put(r, new ArrayList<>());

        for (Move m : Move.values()) {
            MoveDef d = defs.get(m.id);
            assertNotNull(d, "missing JSON for " + m.id);
            assertEquals(m.cost, d.cost(), "cost mismatch for " + m.id);
            assertEquals(m.cooldown, d.cooldownTicks(), "cooldown mismatch for " + m.id);
            assertEquals(m.tell, d.windupTicks(), "windup mismatch for " + m.id);
            assertEquals(m.range, (int) Math.round(d.range()), "range mismatch for " + m.id);
            assertEquals(m.damage, (int) Math.round(d.damage()), "damage mismatch for " + m.id);
            assertTrue(d.cooldownTicks() <= 20, "starter cooldown > 20t for " + m.id);

            double effDmg = effectiveDamage(m);
            double cycle = Math.max(0.5, (d.windupTicks() + d.cooldownTicks()) / 20.0);
            double dps = effDmg / cycle;
            double dpc = d.cost() > 0 ? effDmg / d.cost() : 0;
            int hits = effDmg > 0 ? (int) Math.ceil(20.0 / effDmg) : 0;
            Entry e = new Entry(d, m, effDmg, cycle, dps, dpc, hits);
            entries.add(e);
            byRole.get(d.role()).add(e);
        }

        Map<MoveRole, double[]> medians = new EnumMap<>(MoveRole.class);
        for (MoveRole role : MoveRole.values()) {
            var list = byRole.get(role);
            medians.put(role, new double[] {
                    median(list.stream().mapToDouble(Entry::effectiveDamage).toArray()),
                    median(list.stream().mapToDouble(e -> e.def.cost()).toArray()),
                    median(list.stream().mapToDouble(Entry::dps).toArray())
            });
        }

        List<String> unreviewed = new ArrayList<>();
        StringBuilder sheet = new StringBuilder();
        sheet.append("# Starter Move Balance Sheet (40 Phase 1 Moves)\n\n");
        for (MoveRole role : MoveRole.values()) {
            double[] m = medians.get(role);
            sheet.append(String.format(Locale.ROOT,
                    "## %s (%d moves) — medians: effDmg=%.2f, cost=%.1f, dps=%.2f\n\n",
                    role, byRole.get(role).size(), m[0], m[1], m[2]));
            sheet.append("| Move | School | Eff Dmg | Cost | CD | Windup | Range | Radius | DPS | Dmg/Cost | Hits(20HP) | Drift (Dmg / Cost / DPS) | Status |\n");
            sheet.append("| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- | --- |\n");
            byRole.get(role).stream()
                    .sorted(Comparator.comparing(e -> e.def.id()))
                    .forEach(e -> {
                        double dDmg = drift(e.effectiveDamage, m[0]);
                        double dCost = drift(e.def.cost(), m[1]);
                        double dDps = drift(e.dps, m[2]);
                        boolean off = Math.abs(dDmg) > MAX_MEDIAN_DRIFT
                                || Math.abs(dCost) > MAX_MEDIAN_DRIFT
                                || Math.abs(dDps) > MAX_MEDIAN_DRIFT;
                        String status = !off
                                ? "OK"
                                : DOCUMENTED_OUTLIERS.containsKey(e.def.id())
                                        ? "FLAG (" + DOCUMENTED_OUTLIERS.get(e.def.id()) + ")"
                                        : "UNREVIEWED OUTLIER";
                        if (off && !DOCUMENTED_OUTLIERS.containsKey(e.def.id())) {
                            unreviewed.add(e.def.id()
                                    + String.format(Locale.ROOT, " (%s: dmg %+.1f%%, cost %+.1f%%, dps %+.1f%%)",
                                    role, dDmg * 100, dCost * 100, dDps * 100));
                        }
                        sheet.append(String.format(Locale.ROOT,
                                "| %s | %s | %.0f | %d | %dt | %dt | %.0f | %.1f | %.2f | %.2f | %d | %+.1f%% / %+.1f%% / %+.1f%% | %s |\n",
                                e.def.title(),
                                e.def.school().replace("arcaneguilds:", ""),
                                e.effectiveDamage,
                                e.def.cost(),
                                e.def.cooldownTicks(),
                                e.def.windupTicks(),
                                e.def.range(),
                                e.def.radius(),
                                e.dps,
                                e.dmgPerCost,
                                e.hitsToDefeatPlayer,
                                dDmg * 100,
                                dCost * 100,
                                dDps * 100,
                                status));
                    });
            sheet.append('\n');
        }

        Path report = Path.of("build/reports/starter-balance-sheet.md");
        if (!Files.isDirectory(Path.of("build"))) report = Path.of("common/build/reports/starter-balance-sheet.md");
        Files.createDirectories(report.getParent());
        Files.writeString(report, sheet.toString());
        assertTrue(Files.size(report) > 500, "balance sheet was not written");

        // Verify all 18 Step 1.4 new moves remain tightly within ±15% on cost and no unexpected outliers exist.
        Set<String> step14Costs = Set.of(
                "arcaneguilds:open_gate_leo", "arcaneguilds:open_gate_aquarius",
                "arcaneguilds:solid_script_fire", "arcaneguilds:solid_script_guard",
                "arcaneguilds:dark_ecriture_pain", "arcaneguilds:dark_ecriture_reflection",
                "arcaneguilds:animal_soul_cat", "arcaneguilds:animal_soul_penguin",
                "arcaneguilds:line_formation", "arcaneguilds:x_formation",
                "arcaneguilds:ground_shattering_wave", "arcaneguilds:five_layered_sacred_song",
                "arcaneguilds:ice_make_eagle", "arcaneguilds:ice_make_snow_dragon",
                "arcaneguilds:undrawn_slice_kata", "arcaneguilds:gravity_change",
                "arcaneguilds:altairis", "arcaneguilds:grand_chariot");
        for (Entry e : entries) {
            if (!step14Costs.contains(e.enumMove.id)) continue;
            double costDrift = Math.abs(drift(e.def.cost(), medians.get(e.def.role())[1]));
            assertTrue(costDrift <= MAX_MEDIAN_DRIFT,
                    "Step 1.4 cost >15% off role median for " + e.enumMove.id + ": " + costDrift);
        }

        assertTrue(unreviewed.isEmpty(),
                "Unreviewed balance outliers >15% of role median: " + String.join("; ", unreviewed));
    }

    private static double effectiveDamage(Move m) {
        return switch (m) {
            case WATER_LOCK, PURPLE_RAIN, DARK_ECRITURE_PAIN, ANIMAL_SOUL_CAT -> m.damage * 3.0;
            case STORM_SHRED -> m.damage + 2.0;
            default -> m.damage;
        };
    }

    private static double drift(double value, double median) {
        return median == 0 ? 0 : (value - median) / median;
    }

    private static double median(double[] values) {
        java.util.Arrays.sort(values);
        int n = values.length;
        if (n == 0) return 0;
        return n % 2 == 1 ? values[n / 2] : (values[n / 2 - 1] + values[n / 2]) * 0.5;
    }
}
