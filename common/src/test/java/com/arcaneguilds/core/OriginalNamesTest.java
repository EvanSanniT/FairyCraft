package com.arcaneguilds.core;

import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.cosmetic.ShowPieces;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Items, spells, cosmetics and schools carry our own names, never a series character's (Brad, Dec 26 2026). */
class OriginalNamesTest {
    private static final Pattern CHARACTERS = Pattern.compile("\\b(Natsu|Erza|Lucy|Fullbuster|Gray's|Gajeel|Juvia"
            + "|Mirajane|Lisanna|Elfman|Laxus|Mystogan|Jellal|Bisca|Alzack|Cana|Levy|Gildarts|Makarov|Mavis|Zeref"
            + "|Bickslow|Freed|Frosch|Loke|Macao|Erigor|Jura|Kagura|Meredy|Mest|Lyon|Yuri|Mato|Happy|Plue)\\b");

    @Test
    void thingsPlayersOwnHaveOurOwnNames() throws Exception {
        List<String> wrong = new ArrayList<>();
        try (var in = new InputStreamReader(getClass().getResourceAsStream("/assets/arcaneguilds/lang/en_us.json"), StandardCharsets.UTF_8)) {
            for (var e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                String key = e.getKey();
                boolean name = key.startsWith("item.") || key.startsWith("move.")
                        || key.startsWith("cosmetic.") && !key.endsWith(".hint");
                if (name && CHARACTERS.matcher(e.getValue().getAsString()).find()) wrong.add(key);
            }
        }
        for (var piece : ShowPieces.ALL.values()) if (CHARACTERS.matcher(piece.title()).find()) wrong.add(piece.id());
        for (School s : School.values()) {
            if (CHARACTERS.matcher(s.label + " " + s.style + " " + s.help).find()) wrong.add(s.id);
            String file = "/data/arcaneguilds/magic/schools/" + s.name().toLowerCase(Locale.ROOT) + ".json";
            try (var in = getClass().getResourceAsStream(file)) {
                if (in == null) continue;
                if (CHARACTERS.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8)).find()) wrong.add(file);
            }
        }
        assertEquals(List.of(), wrong, "Still named after a character");
    }

    @Test
    void tradersHaveOurOwnNames() throws Exception {
        var names = com.arcaneguilds.land.TraderNames.all();
        assertEquals(38, names.size());
        assertEquals(38, new java.util.HashSet<>(names.values()).size(), "two traders share a name");
        for (String name : names.values()) assertEquals(false, CHARACTERS.matcher(name).find() || names.containsKey(name), name);
        for (String shop : List.of("alzack_connell", "bickslow", "bisca_connell", "cana_alberona", "carla", "erza_scarlet", "happy", "jenny_realight",
                "loke", "lucy_heartfilia", "mavis_vermillion", "mystogan", "panther_lily", "yukino"))
            try (var in = new InputStreamReader(getClass().getResourceAsStream("/data/arcaneguilds/jewel_shops/" + shop + ".json"), StandardCharsets.UTF_8)) {
                String title = JsonParser.parseReader(in).getAsJsonObject().get("title").getAsString();
                assertEquals(true, names.containsValue(title), shop + " is still called " + title);
            }
    }
}
