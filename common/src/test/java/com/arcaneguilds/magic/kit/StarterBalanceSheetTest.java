package com.arcaneguilds.magic.kit;

import static org.junit.jupiter.api.Assertions.*;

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
 * Generates the starter balance sheet across all shipped moves in {@code magic/moves/*.json} and
 * flags any move more than 15% off the median of its role.
 */
class StarterBalanceSheetTest {
    private static final double MAX_MEDIAN_DRIFT = 0.15;

    private static final Map<String, String> DOCUMENTED_OUTLIERS = Map.ofEntries(
            Map.entry("arcaneguilds:soul_extinctor", "finisher with a mini Satan Soul (14 dmg = +16.7%), 2 s cooldown (Evan, Dec 11)"),
            Map.entry("arcaneguilds:iron_rock_spikes", "long immobilize CC trade-off (10 dmg = -16.7%, low DPS)"),
            Map.entry("arcaneguilds:black_wing_moon_flash", "melee dash risk bonus (14 dmg = +16.7%), 1.5 s cooldown (Evan, Dec 11: Requip too strong)"),
            Map.entry("arcaneguilds:homing_shot", "auto-lock range trade-off (long cooldown/windup DPS -16.7%)"),
            Map.entry("arcaneguilds:yuri_lightning_magic", "10 dmg fast-cast / AoE chain trade-off (-16.7%)"),
            Map.entry("arcaneguilds:storm_shred", "10 total dmg (6 + 4 follow-up, -16.7%)"),
            Map.entry("arcaneguilds:water_slicer", "10 dmg fast lane wave (-16.7%)"),
            Map.entry("arcaneguilds:purple_net", "10 dmg slow/net wave (-16.7%)"),
            Map.entry("arcaneguilds:tornado_shot", "10 dmg line knockback wave (-16.7%)"),
            Map.entry("arcaneguilds:open_gate_aquarius", "10 dmg knockback wave, 10t tell (-16.7% dmg)"),
            Map.entry("arcaneguilds:gravity_change", "10 dmg + Slowness II (-16.7% dmg)"),
            Map.entry("arcaneguilds:heavens_wheel_blumenblatt", "14 dmg ranged sword sweep, 2 s cooldown (+16.7% dmg)"),
            Map.entry("arcaneguilds:thunderbolts_fate", "14 dmg AoE (+16.7% dmg)"),
            Map.entry("arcaneguilds:evil_explosion", "14 dmg AoE, a starter since the partial Satan Soul spell went (Evan, Dec 11; +16.7% dmg)"),
            Map.entry("arcaneguilds:thunder_palace", "4t tell + 15t warning detonation (+30.0% raw recast DPS)"),
            Map.entry("arcaneguilds:direct_line", "hard to aim at: 2 s cooldown (Evan, Dec 11)"),
            Map.entry("arcaneguilds:direct_line_rescue", "hard to aim at: 2 s cooldown (Evan, Dec 11)"),
            Map.entry("arcaneguilds:animal_soul_penguin", "6t tell + 8t hop slam exposure (+20.0% raw recast DPS)"));

    private record Entry(
            MoveDef def,
            double effectiveDamage,
            double cycleSeconds,
            double dps,
            double dmgPerCost,
            int hitsToDefeatPlayer) {}

    @Test
    void shippedMovesMeetBalanceSheetTargets() throws IOException {
        Path root = Path.of("src/main/resources/data/arcaneguilds/magic");
        if (!Files.isDirectory(root)) root = Path.of("common").resolve(root);
        Map<String, MoveDef> defs = new HashMap<>();
        try (var files = Files.list(root.resolve("moves"))) {
            for (var f : files.toList()) {
                String id = "arcaneguilds:" + f.getFileName().toString().replace(".json", "");
                defs.put(id, KitJson.move(id, JsonParser.parseString(Files.readString(f)).getAsJsonObject()));
            }
        }
        assertEquals(23, java.util.Arrays.stream(School.values()).filter(s -> !s.lostMagic).count(), "expected 23 Phase 1 + Step 2.1 starter schools");
        defs.values().removeIf(move -> {
            School school = School.find(move.school());
            return school != null && school.lostMagic;
        });
        assertEquals(124 + 77 + 36 + 180 + 256 + 46 + 10 + 23 * 16 + 15 * 12 + 60 + 18, defs.size(),
                "118 existing non-Lost moves, 6 Weapon Arts, 77 step 3.9a, 36 step 3.9b, 180 step 3.9c, 256 step 3.10, 46 movement + 10 full-form step 3.12b moves, 16 Wave A and B moves per school, and 180 Step 4.9 item spells plus 60 Part 8 and 18 power balance step B4");
        // Step 2.7: this sheet covers starters only; pool moves have their own wave targets.
        java.util.Set<String> starterIds = new java.util.HashSet<>();
        try (var files = Files.list(root.resolve("schools"))) {
            for (var f : files.toList())
                JsonParser.parseString(Files.readString(f)).getAsJsonObject().getAsJsonArray("starter_moves")
                        .forEach(el -> starterIds.add(el.getAsString()));
        }
        // Lance and Snow Dragon were on the sheet before 2.7 (they used to be starters), so the role medians stay the same.
        starterIds.add("arcaneguilds:ice_make_lance");
        starterIds.add("arcaneguilds:ice_make_snow_dragon");
        defs.keySet().retainAll(starterIds);
        assertEquals(48, defs.size(), "46 starter moves plus Lance and Snow Dragon");

        for (School school : School.values()) {
            if (school.lostMagic) continue;
            String slug = school.id.substring(school.id.indexOf(':') + 1);
            Path schoolPath = root.resolve("schools").resolve(slug + ".json");
            assertTrue(Files.isRegularFile(schoolPath), "missing school JSON " + schoolPath);
            var json = JsonParser.parseString(Files.readString(schoolPath)).getAsJsonObject();
            assertTrue(json.has("stat_weights"), "missing stat_weights in " + school.id);
            SchoolDef sd = KitJson.school(school.id, json);
            assertEquals(1.0, sd.statWeights().sum(), 1e-6,
                    "stat_weights must sum to 1.0 in " + school.id);
            assertTrue(sd.statWeights().max() <= 0.4 + 1e-9,
                    "no stat weight may exceed 0.4 in " + school.id + " (got " + sd.statWeights().max() + ")");
        }

        List<Entry> entries = new ArrayList<>();
        Map<MoveRole, List<Entry>> byRole = new EnumMap<>(MoveRole.class);
        for (MoveRole r : MoveRole.values()) byRole.put(r, new ArrayList<>());

        for (MoveDef d : defs.values()) {
            int maxCd = d.behavior().flag("long_cooldown", false) ? KitRules.MAX_LONG_STARTER_COOLDOWN : 20;
            assertTrue(d.cooldownTicks() <= maxCd, "starter cooldown > " + maxCd + "t for " + d.id());
            assertTrue(d.cost() >= 8 && d.cost() <= 10,
                    "rescaled move cost outside 8..10 for " + d.id() + ": " + d.cost());
            double effDmg = effectiveDamage(d);
            if (effDmg > 0) {
                assertTrue(effDmg >= 10.0 && effDmg <= 14.0,
                        "rescaled effective damage outside 10..14 for " + d.id() + ": " + effDmg);
            }
            double cycle = Math.max(0.5, (d.windupTicks() + d.cooldownTicks()) / 20.0);
            double dps = effDmg / cycle;
            double dpc = d.cost() > 0 ? effDmg / d.cost() : 0;
            int hits = effDmg > 0 ? (int) Math.ceil(PowerConfig.DEFAULT.mageMaxHealth() / effDmg) : 0;
            Entry e = new Entry(d, effDmg, cycle, dps, dpc, hits);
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
        sheet.append("# Starter Move Balance Sheet (" + defs.size() + " Moves)\n\n");
        for (MoveRole role : MoveRole.values()) {
            double[] m = medians.get(role);
            sheet.append(String.format(Locale.ROOT,
                    "## %s (%d moves) — medians: effDmg=%.2f, cost=%.1f, dps=%.2f\n\n",
                    role, byRole.get(role).size(), m[0], m[1], m[2]));
            sheet.append("| Move | School | Eff Dmg | Cost | CD | Windup | Range | Radius | DPS | Dmg/Cost | Hits(100HP) | Drift (Dmg / Cost / DPS) | Status |\n");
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
            if (!step14Costs.contains(e.def.id())) continue;
            double costDrift = Math.abs(drift(e.def.cost(), medians.get(e.def.role())[1]));
            assertTrue(costDrift <= MAX_MEDIAN_DRIFT,
                    "Step 1.4 cost >15% off role median for " + e.def.id() + ": " + costDrift);
        }

        assertTrue(unreviewed.isEmpty(),
                "Unreviewed balance outliers >15% of role median: " + String.join("; ", unreviewed));
    }

    private static double effectiveDamage(MoveDef d) {
        BehaviorDef b = d.behavior();
        return switch (b.type()) {
            case KnownBehaviors.BIND -> {
                int dur = Math.max(1, b.integer("duration_ticks", 20));
                int interval = Math.max(1, b.integer("interval_ticks", 20));
                int ticks = (dur - 1) / interval + 1;
                yield d.damage() * ticks;
            }
            case KnownBehaviors.PROJECTILE -> {
                int hits = b.integer("max_hits_per_target", 0);
                yield hits > 0 ? d.damage() * hits : d.damage();
            }
            case KnownBehaviors.FORM -> {
                int hits = b.integer("combo_hits", 1);
                yield d.damage() * Math.max(1, hits);
            }
            case KnownBehaviors.LANE -> d.damage() + b.num("follow_up_damage", 0);
            default -> d.damage();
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
