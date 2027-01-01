package com.arcaneguilds.quest;

import com.arcaneguilds.world.DayCycle;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LivingTownsTest {
    @Test void marketHoursRespectBrightmarchClockAndFestival() {
        assertEquals(LivingTowns.Shift.MARKET, LivingTowns.shift(0));
        assertEquals(LivingTowns.Shift.ERRANDS, LivingTowns.shift(5500));
        assertEquals(LivingTowns.Shift.SUPPER, LivingTowns.shift(10500));
        assertEquals(LivingTowns.Shift.REST, LivingTowns.shift(DayCycle.NIGHT_START));
        assertEquals(LivingTowns.Shift.MARKET, LivingTowns.shift(DayCycle.NIGHT_END));
        assertEquals(0, LivingTowns.marketChance(15000, "town_farmer", false));
        assertTrue(LivingTowns.marketChance(15000, "town_farmer", true) > 0);
    }

    @Test void noSaleToAnotherPlayerAtANewPriceOrAfterExpiry() {
        var buyer = UUID.randomUUID();
        var quote = new LivingTowns.Quote(buyer, 1, 1000, 200);
        assertTrue(quote.valid(buyer, 1, 1000, 199));
        assertFalse(quote.valid(UUID.randomUUID(), 1, 1000, 199));
        assertFalse(quote.valid(buyer, 2, 1000, 199));
        assertFalse(quote.valid(buyer, 1, 900, 199));
        assertFalse(quote.valid(buyer, 1, 1000, 200));
        assertNotEquals(LivingTowns.stock("sun_village", 0), LivingTowns.stock("sun_village", 24000));
    }

    @Test void wantedStatusOverridesFame() {
        assertEquals("hero", LivingTowns.greeting(2500, 0, false));
        assertEquals("wanted", LivingTowns.greeting(2500, 1, false));
        assertEquals("warning", LivingTowns.greeting(2500, 1, true));
        assertEquals("", LivingTowns.greeting(0, 0, false));
        assertEquals("wary", LivingTowns.greeting(-300, 0, false));
    }

    @Test void everyRegionHasBothAFrontAndAClearWindow() {
        for (String id : "ashen_wastes clover_canyonlands clover_hills crocus_fields desierto east_forest hakobe_snowfields lacrima_vale moonlit_glade oshibana_woods tenrou_jungle worth_woodsea".split(" ")) {
            boolean front = false, clear = false;
            for (int t = 0; t < 6000; t += 100) {
                assertEquals(LivingTowns.forecast("land:" + id, t), LivingTowns.forecast("arcaneguilds:" + id, t));
                if (LivingTowns.weather(id, t) == LivingTowns.Front.CLEAR) clear = true;
                else front = true;
            }
            assertTrue(front && clear, id);
        }
        assertEquals("Clear", LivingTowns.forecast("minecraft:plains", 0));
    }
}
