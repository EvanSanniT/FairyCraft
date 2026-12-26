package com.arcaneguilds.land;

import com.arcaneguilds.magic.MagicKits;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The character merchants' shop files (Brad, Dec 26 2026): eight sell their own magic, five sell a tavern dish. */
class CharacterShopsTest {
    private static JsonObject shop(String name) {
        var in = CharacterShopsTest.class.getResourceAsStream("/data/arcaneguilds/jewel_shops/" + name + ".json");
        assertNotNull(in, "no shop file for " + name);
        var shop = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        // Jenny is also one of the hub's shopkeepers: naming a keeper here would replace what she sells there.
        assertFalse(shop.has("keeper"), name + " must be chosen by tag only");
        return shop;
    }

    @Test
    void eightSellTheItemsOfTheirMagic() {
        Map.of("erza_scarlet", "sword_magic", "lucy_heartfilia", "celestial_spirit", "loke", "celestial_spirit",
                "cana_alberona", "card_magic", "alzack_connell", "guns_magic", "bisca_connell", "guns_magic",
                "bickslow", "seith_magic", "mystogan", "edolas_staves").forEach((name, school) -> {
            var shop = shop(name);
            assertEquals("arcaneguilds:" + school, shop.get("holder_items").getAsString(), name);
            assertFalse(HolderShop.stock(MagicKits.active().schools().get("arcaneguilds:" + school), 0).isEmpty(), name + " has nothing to sell");
            assertTrue(shop.has("entries"), name + ": the shop reader needs a list, even an empty one");
        });
    }

    @Test
    void fiveSellADishAtTheDraftPrice() {
        Map.of("happy", "happys_harbor_platter 4000", "jenny_realight", "blue_pegasus_truffle_pasta 3000",
                "mavis_vermillion", "tenrou_forest_stew 2500", "panther_lily", "blacksmiths_beef_pie 4000",
                "carla", "galuna_moonlit_sushi 3000").forEach((name, dish) -> {
            var entries = shop(name).getAsJsonArray("entries");
            assertEquals(1, entries.size(), name);
            var e = entries.get(0).getAsJsonObject();
            assertEquals("fioreliving:" + dish, e.getAsJsonObject("item").get("id").getAsString() + " " + e.get("price").getAsLong(), name);
        });
    }
}
