package com.arcaneguilds.magic;

import com.arcaneguilds.magic.kit.Elements;
import com.arcaneguilds.magic.kit.KitCatalogNbt;
import com.arcaneguilds.magic.kit.KitJson;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.kit.SchoolDef;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Step 3.11: chain timing, named chain callouts, and element reactions. */
class Step311RulesTest {
    @BeforeEach
    void resetTrackers() {
        ChainTracker.reset();
        ReactionTracker.reset();
    }

    @Test
    void elementsReactionsCoverEveryPairInBothOrders() {
        assertEquals(6, Elements.Reaction.values().length);
        int directedCount = Elements.REACTIONS.values().stream().mapToInt(m -> m.size()).sum();
        assertEquals(16, directedCount, "Exactly 8 element pairs x 2 orders = 16 entries in Elements.REACTIONS");

        Object[][] pairs = {
                {"fire", "wind", Elements.Reaction.FIRESTORM},
                {"water", "lightning", Elements.Reaction.SHOCK},
                {"ice", "water", Elements.Reaction.FREEZE},
                {"fire", "ice", Elements.Reaction.STEAM},
                {"light", "dark", Elements.Reaction.ECLIPSE}
        };
        var seen = EnumSet.noneOf(Elements.Reaction.class);
        for (Object[] row : pairs) {
            String a = (String) row[0], b = (String) row[1];
            Elements.Reaction expected = (Elements.Reaction) row[2];
            assertEquals(expected, Elements.reaction(a, b), a + " + " + b);
            assertEquals(expected, Elements.reaction(b, a), b + " + " + a);
            seen.add(expected);
        }
        assertEquals(5, seen.size());
        assertEquals(Elements.Reaction.SHOCK, Elements.reaction("iron", "lightning"));
        assertEquals(Elements.Reaction.FIRESTORM, Elements.reaction("poison", "fire"));
        assertEquals(Elements.Reaction.ECLIPSE, Elements.reaction("celestial", "dark"));

        assertNull(Elements.reaction("fire", "fire"));
        assertNull(Elements.reaction("earth", "wind"));
        assertNull(Elements.reaction("none", "fire"));
        assertNull(Elements.reaction(null, "wind"));
    }

    @Test
    void schoolDefChainNameParsesAndDefaultsToChain() {
        var catalog = MagicKits.bundled();
        for (SchoolDef s : catalog.schools().values()) {
            assertNotNull(s.chainName());
            assertFalse(s.chainName().isBlank(), s.id() + " chainName");
        }
        String rawJson = """
                {
                  "path": "caster",
                  "role": "control",
                  "chain_name": "Ice-Make Combo!",
                  "starter_moves": ["arcaneguilds:ice_make_lance", "arcaneguilds:ice_make_shield"],
                  "pool_moves": []
                }
                """;
        SchoolDef parsed = KitJson.school("arcaneguilds:ice_make", JsonParser.parseString(rawJson).getAsJsonObject());
        assertEquals("Ice-Make Combo!", parsed.chainName());

        SchoolDef fallback = new SchoolDef("arcaneguilds:test", SchoolDef.Path.CASTER, false, java.util.List.of(), false);
        assertEquals("Chain!", fallback.chainName());

        var synced = KitCatalogNbt.read(KitCatalogNbt.write(catalog));
        for (SchoolDef s : catalog.schools().values()) {
            assertEquals(s.chainName(), synced.schools().get(s.id()).chainName(), s.id() + " NBT chain_name");
        }
    }

    @Test
    void chainTrackerEnforcesThreeDistinctMovesWithinEightyTicks() {
        UUID player = UUID.randomUUID();

        // Multi-target single cast (same castStamp) counts once at 1.
        assertFalse(ChainTracker.wouldComplete(player, "m1", 10, 100));
        var r1 = ChainTracker.recordHit(player, "m1", 10, 100);
        assertEquals(1, r1.count());
        assertFalse(r1.completed());
        assertTrue(r1.changed());

        var r1SecondMob = ChainTracker.recordHit(player, "m1", 10, 100);
        assertEquals(1, r1SecondMob.count());
        assertFalse(r1SecondMob.changed());

        // Same move re-cast repeatedly does not advance or complete a chain.
        ChainTracker.recordHit(player, "m1", 30, 130);
        var rSame3 = ChainTracker.recordHit(player, "m1", 50, 150);
        assertEquals(1, rSame3.count());
        assertFalse(rSame3.completed());

        // 2nd distinct move advances to 2; 3rd distinct move completes at 80 ticks and resets.
        var r2 = ChainTracker.recordHit(player, "m2", 40, 140);
        assertEquals(2, r2.count());
        assertTrue(ChainTracker.wouldComplete(player, "m3", 80, 180));
        var r3 = ChainTracker.recordHit(player, "m3", 80, 180);
        assertTrue(r3.completed());
        assertEquals(0, r3.count());
        assertEquals(0, ChainTracker.snapshot(player, 80).count());

        // Second target of that same 3rd cast must not immediately restart a new chain at 1.
        assertFalse(ChainTracker.wouldComplete(player, "m3", 80, 180));
        var r3Extra = ChainTracker.recordHit(player, "m3", 80, 180);
        assertEquals(0, r3Extra.count());
        assertFalse(r3Extra.completed());

        // Gap > 80 ticks expires the chain before the 3rd hit.
        ChainTracker.recordHit(player, "m1", 200, 200);
        ChainTracker.recordHit(player, "m2", 220, 220);
        assertEquals(2, ChainTracker.snapshot(player, 300).count());
        assertEquals(0, ChainTracker.snapshot(player, 301).count());
        assertFalse(ChainTracker.wouldComplete(player, "m3", 301, 301));
        var resetStart = ChainTracker.recordHit(player, "m3", 301, 301);
        assertFalse(resetStart.completed());
        assertEquals(1, resetStart.count());
    }

    @Test
    void chainCountsSchoolMovesButExcludesWeaponArts() {
        var catalog = MagicKits.bundled();
        var data = new MagicData();
        assertTrue(data.bind(School.SWORD_MAGIC, 0));

        MoveDef starter = catalog.move("arcaneguilds:black_wing_moon_flash");
        MoveDef itemSpell = catalog.move("arcaneguilds:trinity_sword");
        MoveDef weaponArt = catalog.move("arcaneguilds:weapon_dash_slash");
        MoveDef otherSchool = catalog.move("arcaneguilds:fire_blast");

        assertTrue(ChainTracker.counts(data, starter, catalog.schools()::get));
        assertTrue(ChainTracker.counts(data, itemSpell, catalog.schools()::get));
        assertFalse(ChainTracker.counts(data, weaponArt, catalog.schools()::get));
        assertFalse(ChainTracker.counts(data, otherSchool, catalog.schools()::get));

        var lost = new MagicData();
        lost.rebind(School.FIRE_DRAGON_SLAYER);
        assertTrue(ChainTracker.counts(lost, catalog.move("arcaneguilds:fire_dragons_roar"), catalog.schools()::get));
    }

    @Test
    void combosNeedTwoMagesWithinTheWindow() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID();
        var st = new ReactionTracker.TargetState();

        // Nobody combines with themselves, and a mark fades after the window.
        assertNull(ReactionTracker.onHit(st, a, "s:fire", "fire", 0, null));
        assertNull(ReactionTracker.onHit(st, a, "s:fire", "wind", 5, null));
        assertNull(ReactionTracker.onHit(st, b, "s:wind", "wind", 6 + ReactionTracker.WINDOW_TICKS, null));

        // Against a player, two mages who aren't on one side never combine.
        var player = new ReactionTracker.TargetState();
        assertNull(ReactionTracker.onHit(player, a, "s:fire", "fire", 10, (x, y) -> false));
        assertNull(ReactionTracker.onHit(player, b, "s:wind", "wind", 15, (x, y) -> false));

        // Inside the window they do, and the target then rests for a moment.
        var st2 = new ReactionTracker.TargetState();
        assertNull(ReactionTracker.onHit(st2, a, "s:fire", "fire", 10, null));
        long hit = 10 + ReactionTracker.WINDOW_TICKS;
        assertEquals(Elements.Reaction.FIRESTORM, ReactionTracker.onHit(st2, b, "s:wind", "wind", hit, null).reaction());
        assertNull(ReactionTracker.onHit(st2, a, "s:white", "light", hit + 10, null));
        assertNull(ReactionTracker.onHit(st2, b, "s:shadow", "dark", hit + 20, null));
        long after = hit + ReactionTracker.COOLDOWN_TICKS;
        assertNull(ReactionTracker.onHit(st2, a, "s:white", "light", after, null));
        assertEquals(Elements.Reaction.ECLIPSE,
                ReactionTracker.onHit(st2, b, "s:shadow", "dark", after + 10, null).reaction());
    }

    @Test
    void anyTwoDifferentSchoolsComboButFittingElementsDoMore() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID();
        var st = new ReactionTracker.TargetState();
        assertNull(ReactionTracker.onHit(st, a, "s:water", "water", 0, null));

        // The same school again only refreshes its own mark.
        assertNull(ReactionTracker.peek(st, b, "s:water", "water", 5, null));
        // Another school always combines; elements that fit react instead, whoever hit last.
        var combo = ReactionTracker.peek(st, b, "s:earth", "earth", 5, null);
        assertEquals(Elements.Reaction.COMBO, combo.reaction());
        assertNull(ReactionTracker.onHit(st, c, "s:water", "none", 6, null));
        var shock = ReactionTracker.peek(st, b, "s:lightning", "lightning", 7, null);
        assertEquals(Elements.Reaction.SHOCK, shock.reaction());
        assertTrue(ReactionTracker.bonus(shock) > ReactionTracker.bonus(combo) && ReactionTracker.bonus(combo) > 0);
        assertEquals(0, ReactionTracker.bonus(null));

        // Looking changes nothing: the real hit still finds the mark, once.
        assertEquals(Elements.Reaction.SHOCK,
                ReactionTracker.onHit(st, b, "s:lightning", "lightning", 8, null).reaction());
        assertNull(ReactionTracker.peek(st, a, "s:water", "water", 9, null));
    }
}
