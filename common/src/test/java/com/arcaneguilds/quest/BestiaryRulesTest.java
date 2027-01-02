package com.arcaneguilds.quest;

import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class BestiaryRulesTest {
    @Test void progressIsPerSpeciesAndSurvivesSaveCopy() {
        var log = new CompoundTag();
        assertFalse(BestiaryRules.record(log, "unknown", true, true));
        assertTrue(log.isEmpty());
        var unseen = BestiaryRules.book(log).getList("entries", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals("???", unseen.getString("name"));
        assertFalse(unseen.contains("hint"));
        assertTrue(BestiaryRules.record(log, "golem", false, false));
        assertFalse(BestiaryRules.record(log, "golem", false, false));
        assertEquals(0, log.getInt("golem"));
        BestiaryRules.record(log, "golem", true, true);
        var saved = log.copy();
        var row = BestiaryRules.book(saved).getList("entries", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals("Golem", row.getString("name"));
        assertTrue(row.contains("hint"));
        assertFalse(row.contains("drops"));
        BestiaryRules.record(saved, "golem", true, false);
        BestiaryRules.record(saved, "golem", true, false);
        var book = BestiaryRules.book(saved);
        assertEquals(1, book.getInt("seen"));
        assertEquals(1, book.getInt("mastered"));
        assertEquals(1, book.getInt("bosses"));
        assertEquals("Diamond 1%", book.getList("entries", Tag.TAG_COMPOUND).getCompound(0).getString("drops"));
        assertEquals(1, log.getInt("golem"));
    }

    @Test void advertisedRatesMatchBundledLoot() throws Exception {
        var ids = new HashSet<String>();
        for (var species : BestiaryRules.ALL) {
            assertTrue(ids.add(species.id()));
            String path = "/data/arcaneguilds/loot_table/entities/" + species.id() + ".json";
            try (var in = new InputStreamReader(getClass().getResourceAsStream(path), StandardCharsets.UTF_8)) {
                var entries = JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("pools")
                        .get(0).getAsJsonObject().getAsJsonArray("entries");
                int sum = 0, weight = 0;
                for (var el : entries) {
                    var entry = el.getAsJsonObject();
                    int w = entry.get("weight").getAsInt();
                    sum += w;
                    if (entry.has("name") && entry.get("name").getAsString().replace("disc_fragment_5", "disc_fragment")
                            .endsWith(":" + species.drop().toLowerCase(Locale.ROOT).replace(' ', '_'))) weight += w;
                }
                assertEquals(sum * species.perThousand(), weight * 1000, path);
            }
        }
        assertEquals(33, ids.size());
    }
}
