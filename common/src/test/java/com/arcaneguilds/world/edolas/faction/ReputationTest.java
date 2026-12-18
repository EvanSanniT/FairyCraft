package com.arcaneguilds.world.edolas.faction;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReputationTest {
    @Test
    void tiersFollowThresholds() {
        assertEquals(Standing.HOSTILE, Standing.of(Reputation.MIN));
        assertEquals(Standing.HOSTILE, Standing.of(-3001));
        assertEquals(Standing.UNFRIENDLY, Standing.of(-3000));
        assertEquals(Standing.UNFRIENDLY, Standing.of(-501));
        assertEquals(Standing.NEUTRAL, Standing.of(0));
        assertEquals(Standing.NEUTRAL, Standing.of(999));
        assertEquals(Standing.FRIENDLY, Standing.of(1000));
        assertEquals(Standing.HONOURED, Standing.of(4000));
        assertEquals(Standing.EXALTED, Standing.of(10000));
        assertEquals(Standing.EXALTED, Standing.of(Reputation.MAX));
        assertEquals(-1, Standing.EXALTED.nextFloor());
        assertEquals(1000, Standing.NEUTRAL.nextFloor());
    }

    @Test
    void startsNeutralAndClamps() {
        var r = new Reputation();
        for (Faction f : Faction.values()) assertEquals(Standing.NEUTRAL, r.standing(f));
        assertEquals(Reputation.MAX, r.add(Faction.EXCEEDS, 50_000).after());
        assertEquals(Reputation.MIN, r.add(Faction.EXCEEDS, -900_000).after());
        assertEquals(Reputation.MIN, r.add(Faction.EXCEEDS, Integer.MIN_VALUE).after());
    }

    @Test
    void royalArmyAndFairyTailAreExclusiveAboveFriendly() {
        var r = new Reputation();
        r.add(Faction.ROYAL_ARMY, 5000);                       // Honoured with the Army
        var c = r.add(Faction.FAIRY_TAIL, 6000);
        assertTrue(c.capped());
        assertEquals(Standing.HONOURED.floor - 1, c.after());   // stops just short of Honoured
        assertEquals(Standing.FRIENDLY, r.standing(Faction.FAIRY_TAIL));
        // Losses still apply while capped.
        assertEquals(Standing.HONOURED.floor - 101, r.add(Faction.FAIRY_TAIL, -100).after());
        // Once the Army drops below Honoured, the guild can climb again.
        r.add(Faction.ROYAL_ARMY, -2000);
        assertFalse(r.add(Faction.FAIRY_TAIL, 3000).capped());
        assertEquals(Standing.HONOURED, r.standing(Faction.FAIRY_TAIL));
        // Now the Army is the one held back.
        assertEquals(Standing.HONOURED.floor - 1, r.add(Faction.ROYAL_ARMY, 9000).after());
        // The Exceeds are never capped.
        assertFalse(r.add(Faction.EXCEEDS, 11000).capped());
    }

    @Test
    void capNeverPullsAValueDown() {
        var r = new Reputation();
        r.set(Faction.ROYAL_ARMY, 9000);
        r.set(Faction.FAIRY_TAIL, 5000);   // staff override: both Honoured
        var c = r.add(Faction.FAIRY_TAIL, 10);
        assertEquals(5000, c.after());
        assertTrue(c.capped());
    }

    @Test
    void saveAndLoadRoundTrip() {
        var r = new Reputation();
        r.add(Faction.ROYAL_ARMY, -3500);
        r.add(Faction.EXCEEDS, 4200);
        var back = Reputation.load(r.save());
        for (Faction f : Faction.values()) assertEquals(r.get(f), back.get(f));
        assertEquals(Standing.HOSTILE, back.standing(Faction.ROYAL_ARMY));
    }

    @Test
    void discounts() {
        assertEquals(0, Reputation.blackMarketDiscount(Standing.NEUTRAL));
        assertEquals(10, Reputation.blackMarketDiscount(Standing.FRIENDLY));
        assertEquals(30, Reputation.blackMarketDiscount(Standing.EXALTED));
        assertEquals(36, Reputation.discounted(40, 10));
        assertEquals(1, Reputation.discounted(1, 30));     // never free
        assertEquals(3, Reputation.discounted(4, 30));
        assertEquals(10, Reputation.discounted(12, 20));
    }

    @Test
    void requestsFileMatchesDefaultsAndCycles() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/data/arcaneguilds/edolas/faction_requests.json"));
        assertEquals(FactionRequest.DEFAULT, FactionRequest.parse(json));
        for (Faction f : Faction.values()) assertFalse(FactionRequest.of(FactionRequest.DEFAULT, f).isEmpty(), f.id());
        var list = FactionRequest.of(FactionRequest.DEFAULT, Faction.ROYAL_ARMY);
        assertEquals(list.get(0), FactionRequest.next(FactionRequest.DEFAULT, Faction.ROYAL_ARMY, ""));
        assertEquals(list.get(1), FactionRequest.next(FactionRequest.DEFAULT, Faction.ROYAL_ARMY, list.get(0).id()));
        assertEquals(list.get(0), FactionRequest.next(FactionRequest.DEFAULT, Faction.ROYAL_ARMY, list.get(list.size() - 1).id()));
    }

    @Test
    void badRequestEntriesAreSkipped() {
        var parsed = FactionRequest.parse("""
                {"requests": [
                  {"id": "ok", "faction": "exceeds", "goal": "mine_ore", "count": 3, "rep": 50},
                  {"id": "no_item", "faction": "exceeds", "goal": "deliver", "count": 3, "rep": 50},
                  {"id": "who", "faction": "pirates", "goal": "mine_ore", "rep": 50},
                  {"id": "greedy", "faction": "exceeds", "goal": "mine_ore", "rep": 99999}
                ]}""");
        assertEquals(1, parsed.size());
        assertEquals("ok", parsed.get(0).id());
        assertEquals(FactionRequest.DEFAULT, FactionRequest.parse("not json"));
    }
}
