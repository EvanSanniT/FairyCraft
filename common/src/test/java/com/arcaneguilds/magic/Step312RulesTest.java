package com.arcaneguilds.magic;

import com.arcaneguilds.magic.balance.BalanceBands;
import com.arcaneguilds.magic.kit.RaidDef;
import com.arcaneguilds.magic.progress.PersonalBests;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class Step312RulesTest {
    @Test
    void allBundledRaidsParseWithKnownSchoolsAndMeetTheBand() throws IOException {
        var raids = UnisonRaids.bundled();
        assertEquals(7, raids.size());
        var expected = Set.of("raid_holy_shadow", "raid_fire_ice", "raid_water_ice", "raid_tidal_star",
                "raid_twin_sky", "raid_iron_fire", "raid_generic");
        assertEquals(expected, raids.stream().map(r -> r.id().substring("arcaneguilds:".length())).collect(Collectors.toSet()));
        var bands = BalanceBands.bundled();
        var band = bands.band("raid.attack");
        assertNotNull(band);
        assertEquals(bands.band("pool", "attack").mid() * 2.5, band.mid(), 1e-6);
        for (var raid : raids) {
            if (!raid.generic()) {
                for (String school : raid.first()) assertNotNull(School.find(school));
                for (String school : raid.second()) assertNotNull(School.find(school));
            }
            assertTrue(band.contains(raid.powerScore()), () -> raid.id() + ": " + raid.powerScore());
            System.out.printf(java.util.Locale.ROOT, "%s %.3f%n", raid.id(), raid.powerScore());
        }
    }

    @Test
    void alternateSchoolsMatchEitherOrderAndFallbackIsLast() {
        var raids = UnisonRaids.bundled();
        for (School fire : new School[]{School.FIRE, School.FIRE_DRAGON_SLAYER}) {
            for (School ice : new School[]{School.ICE_MAKE, School.ICE_DEVIL_SLAYER}) {
                assertEquals("arcaneguilds:raid_fire_ice", UnisonRaids.match(raids, fire.id, ice.id).id());
                assertEquals("arcaneguilds:raid_fire_ice", UnisonRaids.match(raids, ice.id, fire.id).id());
            }
        }
        assertEquals(RaidDef.GENERIC, UnisonRaids.match(raids, School.ICE_MAKE.id, School.ICE_MAKE.id).id());
    }

    @Test
    void recordsPreserveTheFirstPartnerAndDateThroughUpdatesAndSerialization() {
        String id = "arcaneguilds:raid_fire_ice";
        var first = MagicData.Records.EMPTY.discoverRaid(id, School.FIRE.id, "2026-12-14");
        assertSame(first, first.discoverRaid(id, School.FIRE_DRAGON_SLAYER.id, "2026-12-15"));
        var best = PersonalBests.offer(first, PersonalBests.Kind.BIGGEST_HIT, 19).records();
        var encoded = MagicData.Records.CODEC.encodeStart(JsonOps.INSTANCE, best).result().orElseThrow();
        var decoded = MagicData.Records.CODEC.parse(JsonOps.INSTANCE, encoded).result().orElseThrow();
        assertEquals(first.raids(), decoded.raids());
        assertEquals(first.raidDetails(), decoded.raidDetails());
    }
}
