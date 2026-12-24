package com.arcaneguilds.land;

import com.arcaneguilds.magic.kit.ArmourCatalog;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import com.arcaneguilds.magic.kit.ArmourCatalog.TownSet;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Evan (Dec 24): armour is sold at the weapons market, expensive, and the price is justified by what you get. */
class WeaponsMarketTest {
    private static Map<String, Long> prices() {
        var prices = new HashMap<String, Long>();
        var shop = JsonParser.parseReader(new InputStreamReader(WeaponsMarketTest.class.getResourceAsStream(
                "/data/arcaneguilds/jewel_shops/weapons_market.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        for (var e : shop.getAsJsonArray("entries")) {
            var item = e.getAsJsonObject().getAsJsonObject("item");
            String id = item.get("id").getAsString();
            if (!id.startsWith("arcaneguilds:fairy_armour_")) continue;
            String set = item.getAsJsonObject("components").getAsJsonObject("minecraft:custom_data").get("set").getAsString();
            assertNull(prices.put(set + "/" + id.substring("arcaneguilds:fairy_armour_".length()),
                    e.getAsJsonObject().get("price").getAsLong()), "sold twice: " + set);
        }
        return prices;
    }

    private static int rank(TownSet s) {
        return s.rarity() == null ? 0 : s.rarity().ordinal();
    }

    @Test
    void everySetIsSoldAndTheTownsAskTheSame() {
        var prices = prices();
        int sets = 0;
        for (var set : ArmourCatalog.bundled().town().values()) {
            if (set.shop() && set.price() == 0) continue;  // the free Guild Uniform
            sets++;
            for (Slot slot : Slot.values()) {
                Long price = prices.get(set.id() + "/" + slot.id());
                assertNotNull(price, set.id() + " " + slot.id() + " is not sold");
                assertTrue(price > 0);
                if (set.shop()) assertEquals(set.price(slot), price, set.id() + " costs something else in town");
            }
        }
        assertEquals(sets * 4, prices.size(), "the market sells armour that does not exist");
    }

    /** Never pay more for a set that is no rarer and protects less. */
    @Test
    void betterOrRarerNeverCostsLess() {
        var prices = prices();
        var sets = ArmourCatalog.bundled().town().values().stream().filter(s -> !s.shop() || s.price() > 0).toList();
        for (var a : sets)
            for (var b : sets)
                if (rank(a) >= rank(b) && a.defense() >= b.defense() && a.toughness() >= b.toughness())
                    for (Slot slot : Slot.values())
                        assertTrue(prices.get(a.id() + "/" + slot.id()) >= prices.get(b.id() + "/" + slot.id()),
                                a.id() + " is cheaper than " + b.id());
    }
}
