package com.arcaneguilds.magic;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every Take Over soul has a body of its own and a fighting style of its own. */
class TakeOverTest {
    private static final Path RES = Path.of("src/main/resources");
    private static final Path MOVES = RES.resolve("data/arcaneguilds/magic/moves");
    private static final Path BODIES = RES.resolve("assets/arcaneguilds/voxel/take_over");

    private static List<String> forms(String ending) throws IOException {
        var out = new ArrayList<String>();
        for (String school : new String[] {"beast", "demon", "animal_soul"}) {
            var arsenal = read(RES.resolve("data/arcaneguilds/magic/schools/" + school + ".json")).getAsJsonArray("arsenal");
            for (var e : arsenal) out.add(e.getAsJsonObject().get(ending).getAsString().replace("arcaneguilds:", ""));
        }
        return out;
    }

    private static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }

    @Test
    void everySoulHasABodyWithTheJointsAPlayerHas() throws IOException {
        for (String form : forms("full_form")) {
            String soul = form.replace("_full", "");
            Path body = BODIES.resolve(soul + ".json");
            assertTrue(Files.exists(body), soul);
            assertTrue(Files.exists(RES.resolve("assets/arcaneguilds/textures/entity/voxel/take_over/" + soul + ".png")), soul);
            var names = new HashSet<String>();
            for (var b : read(body).getAsJsonArray("bones")) names.add(b.getAsJsonObject().get("n").getAsString());
            assertTrue(names.containsAll(List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg")), soul);
        }
    }

    @Test
    void noTwoSoulsOfOneMagicFightAlike() throws IOException {
        for (String school : new String[] {"beast", "demon", "animal_soul"}) {
            var seen = new HashMap<String, String>();
            for (var e : read(RES.resolve("data/arcaneguilds/magic/schools/" + school + ".json")).getAsJsonArray("arsenal")) {
                String form = e.getAsJsonObject().get("full_form").getAsString().replace("arcaneguilds:", "");
                var b = read(MOVES.resolve(form + ".json")).getAsJsonObject("behavior");
                assertTrue(b.has("strike"), form);
                var style = new StringBuilder();
                for (String key : new String[] {"strike", "swift", "leap", "steady", "swims", "night", "fireproof", "fly", "scale"})
                    style.append(b.get(key)).append('|');
                String twin = seen.put(style.toString(), form);
                assertEquals(null, twin, form + " fights exactly like " + twin);
            }
        }
    }

    @Test
    void bodyGiftsStaySmall() throws IOException {
        for (String form : forms("full_form")) {
            var b = read(MOVES.resolve(form + ".json")).getAsJsonObject("behavior");
            assertTrue(!b.has("swift") || b.get("swift").getAsDouble() <= .25, form);
            assertTrue(!b.has("leap") || b.get("leap").getAsDouble() <= .2, form);
            assertTrue(!b.has("scale") || b.get("scale").getAsDouble() <= 1.2, form);
        }
        for (String form : forms("form"))
            assertFalse(read(MOVES.resolve(form + ".json")).getAsJsonObject("behavior").has("swift"), form + " is only an arm");
    }
}
