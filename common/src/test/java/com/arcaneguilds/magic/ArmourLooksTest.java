package com.arcaneguilds.magic;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Evan (Dec 20): every FairyCraft armour set looks different: its own 3D texture and four icons. */
class ArmourLooksTest {
    @Test
    void everySetHasItsOwnLook() throws Exception {
        var in = getClass().getResourceAsStream("/data/arcaneguilds/magic/armour.json");
        assertNotNull(in, "armour.json");
        var root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        for (String list : new String[]{"town_sets", "world_sets"}) {
            for (var e : root.getAsJsonArray(list)) {
                String id = e.getAsJsonObject().get("id").getAsString();
                String slug = id.substring(id.indexOf(':') + 1);
                assertNotNull(getClass().getResource("/assets/arcaneguilds/textures/entity/armour/" + slug + ".png"),
                        "3D texture for " + id + " (run tools/art/armour/make_set_armour.py)");
                for (String slot : new String[]{"head", "chest", "legs", "feet"})
                    assertNotNull(getClass().getResource("/assets/arcaneguilds/textures/item/armour/" + slug + "_" + slot + ".png"),
                            slot + " icon for " + id);
            }
        }
    }
}
