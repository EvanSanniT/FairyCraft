package com.arcaneguilds.magic.kit;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class KitRulesTest {
    private static final String S = "test:school";

    private static final BehaviorDef DEF_BEHAVIOR = BehaviorDef.of(KnownBehaviors.PROJECTILE);
    private static final MoveDef.Fx DEF_FX = new MoveDef.Fx("arcaneguilds:ice_lance", "ice_make", null, null, false, null);

    private static MoveDef move(String id, int slot, MoveRole role, MoveShape shape, int maxTargets, double radius) {
        return new MoveDef(id, S, slot, role, shape, false, 4, 16, 20, 9, 12, radius, maxTargets, List.of(),
                false, null, id, DEF_BEHAVIOR, DEF_FX, "ice", "magic", false);
    }

    private static final MoveDef BOLT = move("test:bolt", 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, 1, 0);
    private static final MoveDef BURST = move("test:burst", 2, MoveRole.AOE, MoveShape.BURST, 6, 3);
    private static final MoveDef WALL = move("test:wall", 2, MoveRole.DEFENSIVE, MoveShape.WALL, 1, 0);

    private static Map<String, MoveDef> all(MoveDef... ms) {
        Map<String, MoveDef> out = new HashMap<>();
        for (var m : ms) out.put(m.id(), m);
        return out;
    }

    private static SchoolDef caster(String... ids) {
        return new SchoolDef(S, SchoolDef.Path.CASTER, false, List.of(ids), false);
    }

    @Test
    void singleTargetPlusAoePasses() {
        assertEquals(List.of(), KitRules.validate(caster("test:bolt", "test:burst"), all(BOLT, BURST)));
    }

    @Test
    void singleTargetPlusDefensivePasses() {
        assertEquals(List.of(), KitRules.validate(caster("test:bolt", "test:wall"), all(BOLT, WALL)));
    }

    @Test
    void starterCooldownOverOneSecondFails() {
        var slow = new MoveDef("test:bolt", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 21, 9, 12, 0, 1,
                List.of(), false, null, "test:bolt", DEF_BEHAVIOR, DEF_FX, "ice", "magic", false);
        var problems = KitRules.validate(caster("test:bolt", "test:burst"), all(slow, BURST));
        assertEquals(1, problems.size(), problems.toString());
        assertTrue(problems.get(0).contains("20 ticks"), problems.toString());
    }

    @Test
    void oneMoveFails() {
        assertFalse(KitRules.validate(caster("test:bolt"), all(BOLT)).isEmpty());
    }

    @Test
    void threeMovesFail() {
        assertFalse(KitRules.validate(caster("test:bolt", "test:burst", "test:wall"), all(BOLT, BURST, WALL)).isEmpty());
    }

    @Test
    void twoAoeMovesFail() {
        var first = move("test:burst1", 1, MoveRole.AOE, MoveShape.BURST, 6, 3);
        assertFalse(KitRules.validate(caster("test:burst1", "test:burst"), all(first, BURST)).isEmpty());
    }

    @Test
    void defensiveInSlotOneFails() {
        var guard = move("test:guard", 1, MoveRole.DEFENSIVE, MoveShape.SHIELD, 1, 0);
        assertFalse(KitRules.validate(caster("test:guard", "test:burst"), all(guard, BURST)).isEmpty());
    }

    @Test
    void aoeNeedsThreeTargetsAndAnArea() {
        var narrow = move("test:narrow", 2, MoveRole.AOE, MoveShape.BURST, 2, 3);
        var flat = move("test:flat", 2, MoveRole.AOE, MoveShape.BURST, 6, 0);
        assertFalse(KitRules.validate(caster("test:bolt", "test:narrow"), all(BOLT, narrow)).isEmpty());
        assertFalse(KitRules.validate(caster("test:bolt", "test:flat"), all(BOLT, flat)).isEmpty());
    }

    @Test
    void holderMovesNeedAnItemAndCasterMovesMustNot() {
        var holder = new SchoolDef(S, SchoolDef.Path.HOLDER, false, List.of("test:bolt", "test:burst"), false);
        assertFalse(KitRules.validate(holder, all(BOLT, BURST)).isEmpty());
        var itemBolt = new MoveDef("test:bolt", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 20, 9,
                12, 0, 1, List.of("test:deck"), false, null, "x", DEF_BEHAVIOR, DEF_FX, "ice", "magic", false);
        assertFalse(KitRules.validate(caster("test:bolt", "test:burst"), all(itemBolt, BURST)).isEmpty());
    }

    @Test
    void transformationMovesNeedAForm() {
        var form = new SchoolDef(S, SchoolDef.Path.TRANSFORMATION, false, List.of("test:bolt", "test:burst"), false);
        assertFalse(KitRules.validate(form, all(BOLT, BURST)).isEmpty());
    }

    @Test
    void aBrokenSchoolIsDisabledNotFatal() {
        var good = caster("test:bolt", "test:burst");
        var bad = new SchoolDef("test:bad", SchoolDef.Path.CASTER, false, List.of("test:bolt"), false);
        var legacy = new SchoolDef("test:old", SchoolDef.Path.CASTER, false, List.of("test:bolt"), true);
        var c = new KitCatalog(all(BOLT, BURST), Map.of(S, good, "test:bad", bad, "test:old", legacy), List.of());
        assertTrue(c.isEnabled(S));
        assertFalse(c.isEnabled("test:bad"));
        assertTrue(c.isEnabled("test:old"), "legacy kits stay playable until step 1.3");
        assertFalse(c.problems().isEmpty());
        assertFalse(c.warnings().isEmpty());
        assertEquals(BOLT, c.starter(S, 1));
        assertEquals(BURST, c.starter(S, 2));
        assertNull(c.starter("test:bad", 1));
    }

    /** The shipped data: every file parses, and every school is enabled with a valid two-move kit. */
    @Test
    void shippedSchoolsLoad() throws IOException {
        Path root = Path.of("src/main/resources/data/arcaneguilds/magic");
        if (!Files.isDirectory(root)) root = Path.of("common").resolve(root);
        Map<String, MoveDef> moves = new HashMap<>();
        Map<String, SchoolDef> schools = new HashMap<>();
        List<String> errors = new ArrayList<>();
        try (var files = Files.list(root.resolve("moves"))) {
            for (var f : files.toList()) {
                String id = "arcaneguilds:" + f.getFileName().toString().replace(".json", "");
                moves.put(id, KitJson.move(id, JsonParser.parseString(Files.readString(f)).getAsJsonObject()));
            }
        }
        try (var files = Files.list(root.resolve("schools"))) {
            for (var f : files.toList()) {
                String id = "arcaneguilds:" + f.getFileName().toString().replace(".json", "");
                schools.put(id, KitJson.school(id, JsonParser.parseString(Files.readString(f)).getAsJsonObject()));
            }
        }
        // Step 1.3: every school has its two-move kit and passes the rule; no legacy kits are left.
        // Dec 8: pool moves (Ice-Make's Lance and Snow Dragon) are known moves but not starters.
        // Step 3.10: 16 souls for each Take Over magic (48 total); partial spells are drawn-soul item spells.
        var souls = schools.values().stream().flatMap(s -> s.arsenal().stream()).filter(e -> !e.fullForm().isEmpty()).toList();
        assertEquals(48, souls.size(), "step 3.10: sixteen Common to Legendary souls for each Take Over magic");
        int soulSpells = souls.stream().mapToInt(e -> e.moves().size()).sum();
        assertEquals(0, soulSpells, "step 3.10: soul partial spells are drawn-soul item spells, not pool moves");
        int soulFullSpells = souls.stream().mapToInt(e -> e.fullMoves().size()).sum();
        assertEquals(4 * 48, soulFullSpells, "every soul's full form holds 4 spells (Evan, Dec 14)");
        int pool = schools.values().stream().mapToInt(s -> s.poolMoves().size()).sum() - soulSpells - soulFullSpells;
        assertEquals(18 * schools.size() + 324 + 60 + 18, pool, "step 2.7: every school has two pool moves (Evan, Dec 11: Fire has three since Purple Rain moved later, Demon one since its partial Satan Soul spell went), plus 8 each from pool waves A and B and 324 Step 4.9 item spells (the other 36 are on the swords, dolls and staves) 60 Part 8 spells and 18 step B4 spells");
        int full = schools.values().stream().mapToInt(s -> s.fullForms().size()).sum();
        assertEquals(5, full, "Satan Soul, Beast Soul, Harpy, Dark Écriture: Darkness, and Astral Body");
        int movement = schools.values().stream().mapToInt(s -> s.movementMoves().size()).sum();
        assertEquals(2 * schools.size(), movement, "step 3.12b: 2 movement spells per school across all 38 schools");
        long formOnly = moves.values().stream().filter(m -> m.behavior().flag("form_only", false)).count();
        long itemSpells = moves.values().stream().filter(m -> m.behavior().flag("item", false)).count();
        long arts = moves.values().stream().filter(m -> m.behavior().flag("weapon_art", false)).count();
        assertEquals(6, arts, "step 3.8b adds a default Weapon Art per kind");
        // Holder items: a school that lives on its items has its starters and pool spells on them, so they count twice.
        long onItems = schools.values().stream().filter(SchoolDef::itemsOnly)
                .flatMap(s -> java.util.stream.Stream.concat(s.starterMoves().stream(), s.poolMoves().stream()))
                .filter(id -> moves.get(id).behavior().flag("item", false)).count();
        assertEquals(4 * 32 + 63, onItems, "Guns, Cards, Requip and Celestial: 2 starters and 30 pool spells each; swords 20, dolls 23, staves 20");
        assertEquals(15 + 77 + 36 + 36 + 112 + 360 + onItems, itemSpells - arts, "the spells above, step 2.14 (15), 3.9a (77), 3.9b (36), converted 3.9c soul partials (36) 3.10 Common/Uncommon item + soul partial spells (112), and Step 4.9 item spells (360)");
        assertEquals(16 + itemSpells + soulFullSpells, formOnly, "step 2.13 + 3.12b: 16 school full-form spells + 192 soul full-form spells + item/soul-partial spells + weapon arts");
        long published = schools.values().stream().filter(s -> !s.wip()).count();
        assertEquals(4 * published + 16 * published + full + formOnly - onItems + movement + 2 * souls.size() + soulSpells + 12 + 60 + 18, moves.size(),
                "two starters per school plus pool moves, full forms, full-form spells, movement spells and the 12 dual-mode spells (step 4.2), 60 Part 8 spells, 16 Wave A and B moves per school, no strays");
        assertEquals(7, schools.values().stream().filter(s -> s.path() == SchoolDef.Path.MISC).count(), "seven Misc schools");
        assertFalse(schools.containsKey("arcaneguilds:dynamic_ice_make"), "Dynamic Ice-Make merged into Ice-Make");
        var c = new KitCatalog(moves, schools, errors);
        assertEquals(List.of(), c.problems());
        assertEquals(List.of(), c.warnings());
        assertEquals(schools.size(), c.enabled().size());
        for (var s : schools.values()) {
            assertFalse(s.legacyKit(), s.id() + " is still a legacy kit");
            assertEquals(List.of(), KitRules.validate(s, moves), s.id());
            if (s.wip() && s.lostMagic()) continue;
            for (int slot = 1; slot <= 2; slot++) {
                var m = moves.get(s.starterMoves().get(slot - 1));
                assertNotNull(m, s.id() + " slot " + slot);
                assertEquals(s.id(), m.school(), m.id());
                assertEquals(slot, m.slot(), m.id());
            }
        }
        assertEquals(List.of(), KitRules.validate(schools.get("arcaneguilds:guns_magic"), moves));
        var rainFx = moves.get("arcaneguilds:purple_rain").fx();
        assertEquals(0xB04BFF, rainFx.tint());
        assertFalse(rainFx.rainbow());
        var netFx = moves.get("arcaneguilds:purple_net").fx();
        // Evan, Dec 11: the net burns in normal fire colours; only Purple Rain stays purple.
        assertEquals(0xFF7A1E, netFx.tint());
        assertEquals(0xFFC24A, netFx.ringTint());
    }

    @Test
    void moveFxParsesTintsAndRainbow() {
        var base = """
                {"school":"%s","slot":1,"role":"single_target","shape":"bolt",
                 "cost":16,"cooldown_ticks":20,"damage":5,"range":20,"max_targets":1,
                 "fx":{"tint":"#FF5522","ring_tint":"#22AAFF"}}
                """.formatted(S);
        var m = KitJson.move("test:tint", JsonParser.parseString(base).getAsJsonObject());
        assertEquals(0xFF5522, m.fx().tint());
        assertEquals(0x22AAFF, m.fx().ringTint());
        assertFalse(m.fx().rainbow());

        var rainbow = KitJson.move("test:rainbow", JsonParser.parseString(
                base.replace("#FF5522", "rainbow")).getAsJsonObject());
        assertTrue(rainbow.fx().rainbow());
        assertNotEquals(rainbow.fx().resolvedTint(0, 0), rainbow.fx().resolvedTint(8, 0));

        assertThrows(IllegalArgumentException.class, () -> KitJson.move("test:bad_tint",
                JsonParser.parseString(base.replace("#FF5522", "#ZZZZZZ")).getAsJsonObject()));
    }

    @Test
    void unknownBehaviorOrFxPresetFailsKitRules() {
        var badBehavior = new MoveDef("test:bolt", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 20, 9, 12,
                0, 1, List.of(), false, null, "b", BehaviorDef.of("arcaneguilds:not_real"), DEF_FX, "ice", "magic", false);
        assertTrue(KitRules.validate(caster("test:bolt", "test:burst"), all(badBehavior, BURST))
                .stream().anyMatch(p -> p.contains("unknown behavior")));

        var badPreset = new MoveDef("test:bolt", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 20, 9, 12,
                0, 1, List.of(), false, null, "b", DEF_BEHAVIOR,
                new MoveDef.Fx("arcaneguilds:nope", "ice_make", null, null, false, null), "ice", "magic", false);
        assertTrue(KitRules.validate(caster("test:bolt", "test:burst"), all(badPreset, BURST))
                .stream().anyMatch(p -> p.contains("unknown fx preset")));

        var badElement = new MoveDef("test:bolt", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 20, 9, 12,
                0, 1, List.of(), false, null, "b", DEF_BEHAVIOR, DEF_FX, "plasma", "magic", false);
        assertTrue(KitRules.validate(caster("test:bolt", "test:burst"), all(badElement, BURST))
                .stream().anyMatch(p -> p.contains("unknown element")));
    }

    @Test
    void rainbowSignatureRulesAllowOneSignaturePerSchoolOnly() {
        var rainbowFx = new MoveDef.Fx("arcaneguilds:ice_lance", "ice_make", null, null, true, null);
        var nonSigRainbow = new MoveDef("test:bolt", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 20, 9, 12,
                0, 1, List.of(), false, null, "b", DEF_BEHAVIOR, rainbowFx, "fire", "magic", false);
        assertTrue(KitRules.validate(caster("test:bolt", "test:burst"), all(nonSigRainbow, BURST))
                .stream().anyMatch(p -> p.contains("signature")));

        var sig1 = new MoveDef("test:sig1", S, 1, MoveRole.SINGLE_TARGET, MoveShape.BOLT, false, 4, 16, 20, 9, 12,
                0, 1, List.of(), false, null, "s1", DEF_BEHAVIOR, rainbowFx, "fire", "magic", true);
        var sig2 = new MoveDef("test:sig2", S, 2, MoveRole.AOE, MoveShape.BURST, false, 4, 16, 20, 9, 12,
                3, 6, List.of(), false, null, "s2", DEF_BEHAVIOR, rainbowFx, "fire", "magic", true);
        var oneRainbow = new SchoolDef(S, SchoolDef.Path.CASTER, false, List.of("test:sig1", "test:burst"), false);
        assertEquals(List.of(), KitRules.validate(oneRainbow, all(sig1, BURST)));

        var twoRainbow = new SchoolDef(S, SchoolDef.Path.CASTER, false, List.of("test:bolt", "test:burst"), false,
                List.of("test:sig1", "test:sig2"));
        assertTrue(KitRules.validate(twoRainbow, all(BOLT, BURST, sig1, sig2))
                .stream().anyMatch(p -> p.contains("rainbow moves")));
    }
}
