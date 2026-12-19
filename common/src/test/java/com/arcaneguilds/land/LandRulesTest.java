package com.arcaneguilds.land;

import com.arcaneguilds.land.LandRules.Box;
import com.arcaneguilds.land.LandRules.ClaimCheck;
import com.arcaneguilds.land.LandRules.Zone;
import com.arcaneguilds.land.LandRules.ZoneType;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LandRulesTest {
    static final String OW = "minecraft:overworld";

    @Test
    void allowanceFollowsTheLandPlan() {
        assertEquals(0, LandRules.allowance(0), "an empty guild gets nothing");
        assertEquals(4, LandRules.allowance(1));
        assertEquals(9, LandRules.allowance(2));
        assertEquals(16, LandRules.allowance(3));
        assertEquals(16, LandRules.allowance(5));
        int[] six = {18, 20, 22, 24, 26};
        for (int m = 6; m <= 10; m++) assertEquals(six[m - 6], LandRules.allowance(m));
        assertEquals(36, LandRules.allowance(15), "15 members can build 96 x 96");
        assertEquals(36, LandRules.allowance(40), "capped at 15 members");
    }

    @Test
    void pricesRiseGently() {
        assertEquals(1000, LandRules.price(1));
        assertEquals(1000, LandRules.price(4));
        assertEquals(1250, LandRules.price(5));
        assertEquals(4000, LandRules.totalPrice(4), "a new player's 5,000 J buys a solo estate");
        assertEquals(35_500, LandRules.totalPrice(16));
        assertEquals(168_000, LandRules.totalPrice(36));
        assertEquals(500, LandRules.refund(4), "half the last chunk's price");
        assertEquals(0, LandRules.refund(0));
    }

    @Test
    void chunkKeysRoundTripNegativeCoordinates() {
        for (int[] c : new int[][] {{0, 0}, {-1, -1}, {35, -40}, {-30000, 30000}}) {
            long k = LandRules.key(c[0], c[1]);
            assertEquals(c[0], LandRules.cx(k));
            assertEquals(c[1], LandRules.cz(k));
        }
    }

    @Test
    void estatesGrowByEdgesAndNeverSplit() {
        Set<Long> own = new HashSet<>(List.of(LandRules.key(0, 0), LandRules.key(1, 0), LandRules.key(2, 0)));
        assertTrue(LandRules.touches(own, 3, 0));
        assertTrue(LandRules.touches(own, 1, 1));
        assertFalse(LandRules.touches(own, 3, 1), "diagonal doesn't count");
        assertFalse(LandRules.staysConnected(own, LandRules.key(1, 0)), "the middle would split it");
        assertTrue(LandRules.staysConnected(own, LandRules.key(2, 0)));
        assertTrue(LandRules.staysConnected(Set.of(LandRules.key(5, 5)), LandRules.key(5, 5)));
    }

    static ClaimCheck ok() {
        return new ClaimCheck(true, true, true, null, false, false, false, false, false, 3, 2, true, 1000, 5000);
    }

    static ClaimCheck with(java.util.function.UnaryOperator<Object[]> f) {
        ClaimCheck c = ok();
        Object[] a = {c.inGuild(), c.leader(), c.overworld(), c.owner(), c.ownedByUs(), c.protectedLand(), c.nearOtherGuild(),
                c.mostlyWater(), c.outsideWild(), c.held(), c.members(), c.touchesEstate(), c.price(), c.balance()};
        a = f.apply(a);
        return new ClaimCheck((boolean) a[0], (boolean) a[1], (boolean) a[2], (String) a[3], (boolean) a[4], (boolean) a[5],
                (boolean) a[6], (boolean) a[7], (boolean) a[8], (int) a[9], (int) a[10], (boolean) a[11], (long) a[12], (long) a[13]);
    }

    @Test
    void claimsAreRefusedForEveryReason() {
        assertNull(LandRules.claimRefusal(ok()));
        assertNotNull(LandRules.claimRefusal(with(a -> { a[0] = false; return a; })), "not in a guild");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[1] = false; return a; })), "not the leader");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[2] = false; return a; })), "not the Overworld");
        assertTrue(LandRules.claimRefusal(with(a -> { a[3] = "Rivals"; return a; })).contains("Rivals"));
        assertNotNull(LandRules.claimRefusal(with(a -> { a[4] = true; return a; })), "already ours");
        assertTrue(LandRules.claimRefusal(with(a -> { a[5] = true; return a; })).contains("protected"), "never over protected land");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[6] = true; return a; })), "buffer");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[7] = true; return a; })), "water");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[8] = true; return a; })), "outside the wild range");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[9] = 9; return a; })), "a duo holds all 9");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[11] = false; return a; })), "must touch the estate");
        assertNull(LandRules.claimRefusal(with(a -> { a[9] = 0; a[11] = false; return a; })), "the first chunk needn't touch");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[13] = 999L; return a; })), "can't afford it");
        assertNotNull(LandRules.claimRefusal(with(a -> { a[10] = 0; return a; })), "empty guild");
    }

    @Test
    void unclaimRules() {
        assertNull(LandRules.unclaimRefusal(true, true, true, true));
        assertNotNull(LandRules.unclaimRefusal(true, false, true, true));
        assertNotNull(LandRules.unclaimRefusal(true, true, false, true));
        assertNotNull(LandRules.unclaimRefusal(true, true, true, false));
    }

    @Test
    void wildRange() {
        assertTrue(LandRules.inWild(5000, 0, 0, 0, 0, 0), "no limits by default");
        assertFalse(LandRules.inWild(500, 0, 0, 0, 1300, 6000), "inside the hub ring");
        assertTrue(LandRules.inWild(-2000, 1500, 0, 0, 1300, 6000));
        assertFalse(LandRules.inWild(7000, 0, 0, 0, 1300, 6000));
    }

    @Test
    void boxesAndChunks() {
        Box b = Box.of(OW, 10, 0, 10, -10, 100, -10);
        assertEquals(-10, b.minX());
        assertTrue(b.contains(OW, 0, 50, 0));
        assertFalse(b.contains("minecraft:the_nether", 0, 50, 0));
        assertFalse(b.contains(OW, 0, 101, 0));
        assertTrue(b.touchesChunk(OW, 0, 0, 0));
        assertTrue(b.touchesChunk(OW, -1, -1, 0));
        assertFalse(b.touchesChunk(OW, 1, 1, 0));
        assertTrue(b.touchesChunk(OW, 1, 1, 1), "within the pad");
    }

    @Test
    void safeBeatsPvpWhereZonesOverlap() {
        Zone town = new Zone("town", ZoneType.SAFE, Box.of(OW, -100, 0, -100, 100, 255, 100));
        Zone arena = new Zone("arena", ZoneType.PVP, Box.of(OW, -10, 0, -10, 10, 255, 10));
        Zone field = new Zone("field", ZoneType.PVP, Box.of(OW, 200, 0, 200, 400, 255, 400));
        Zone stand = new Zone("stand", ZoneType.SAFE, Box.of(OW, 300, 0, 300, 310, 255, 310));
        List<Zone> all = List.of(town, arena, field, stand);
        assertEquals(town, LandRules.zoneAt(all, OW, 0, 64, 0), "safe wins over the arena inside it");
        assertEquals(field, LandRules.zoneAt(all, OW, 250, 64, 250));
        assertEquals(stand, LandRules.zoneAt(all, OW, 305, 64, 305), "a safe stand in a PvP field");
        assertNull(LandRules.zoneAt(all, OW, 1000, 64, 1000));
    }

    @Test
    void whoMayHurtWhom() {
        assertTrue(LandRules.pvp(1, ZoneType.SAFE, ZoneType.SAFE, false, true), "duellists fight anywhere");
        assertFalse(LandRules.pvp(-1, ZoneType.PVP, ZoneType.PVP, true, false), "nobody joins someone else's duel");
        assertFalse(LandRules.pvp(0, ZoneType.PVP, ZoneType.PVP, true, true), "mates never");
        assertFalse(LandRules.pvp(0, null, ZoneType.SAFE, true, false), "the victim is safe");
        assertFalse(LandRules.pvp(0, ZoneType.SAFE, null, true, false), "no attacking from a safe zone");
        assertTrue(LandRules.pvp(0, null, ZoneType.PVP, false, false), "PvP zones work with PvP off outside");
        assertTrue(LandRules.pvp(0, null, null, true, false));
        assertFalse(LandRules.pvp(0, null, null, false, false));
    }

    @Test
    void namesAndLabels() {
        assertTrue(LandRules.validName("spawn"));
        assertTrue(LandRules.validName("Arena_1-East"));
        assertFalse(LandRules.validName("two words"));
        assertFalse(LandRules.validName(""));
        assertEquals("spawn (safe zone)", LandRules.areaLabel("spawn", ZoneType.SAFE, null, false));
        assertEquals("Fairy territory", LandRules.areaLabel(null, null, "Fairy", false));
        assertEquals("the wilderness", LandRules.areaLabel(null, null, null, false));
        assertEquals(ZoneType.PVP, ZoneType.parse("PvP"));
        assertNull(ZoneType.parse("war"));
    }

    @Test
    void partyInvites() {
        assertNull(LandRules.partyInviteRefusal(false, false, 1, false, false), "inviting starts a party");
        assertNotNull(LandRules.partyInviteRefusal(true, false, 2, false, false), "only the leader");
        assertNotNull(LandRules.partyInviteRefusal(true, true, LandRules.MAX_PARTY, false, false), "full");
        assertNotNull(LandRules.partyInviteRefusal(true, true, 2, true, false), "already in one");
        assertNotNull(LandRules.partyInviteRefusal(false, false, 1, false, true), "yourself");
    }
}
