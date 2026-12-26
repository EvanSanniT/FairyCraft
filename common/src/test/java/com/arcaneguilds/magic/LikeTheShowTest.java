package com.arcaneguilds.magic;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tables that give spells their conjured objects and mages their casting bodies name only things that exist. */
class LikeTheShowTest {
    private static final Path RES = Path.of("src/main/resources");
    private static final Path CLIENT = Path.of("src/main/java/com/arcaneguilds/magic/client");

    private static void move(String name) {
        assertTrue(Files.exists(RES.resolve("data/arcaneguilds/magic/moves/" + name + ".json")), "no such spell: " + name);
    }

    private static void model(String group, String name) throws IOException {
        Path json = RES.resolve("assets/arcaneguilds/voxel/" + group + "/" + name + ".json");
        assertTrue(Files.exists(json), "no such model: " + group + "/" + name);
        assertTrue(Files.exists(RES.resolve("assets/arcaneguilds/textures/entity/voxel/" + group + "/" + name + ".png")), name);
        assertTrue(!JsonParser.parseString(Files.readString(json)).getAsJsonObject().getAsJsonArray("bones").isEmpty(), name);
    }

    @Test
    void everyConjuredObjectExists() throws IOException {
        String table = Files.readString(CLIENT.resolve("ConjureFx.java")).split("LINES = \"\"\"")[1].split("\"\"\"")[0];
        for (String line : table.lines().map(String::trim).filter(l -> !l.isEmpty()).toList()) {
            var f = line.split("\\s+");
            move(f[0]);
            if (!f[1].startsWith("own_")) model("conjure", f[1]);
            if (f[2].equals("form")) assertTrue(java.util.Set.of("line", "vee", "cross", "star", "ring").contains(f[5]), line);
            else if (f.length > 5) model("conjure", f[5]);
        }
    }

    /** Evan (Dec 25): so does every magic item of the other schools, in the hand or worn, with a menu picture of its own. */
    @Test
    void everyMagicItemHasAModelAndAPicture() throws IOException {
        int n = 0;
        try (var schools = Files.list(RES.resolve("data/arcaneguilds/magic/schools"))) {
            for (var file : schools.toList()) {
                var def = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (!def.has("arsenal")) continue;
                for (var e : def.getAsJsonArray("arsenal")) {
                    var item = e.getAsJsonObject();
                    if (!item.has("kind") || !item.get("kind").getAsString().equals("magic_item")) continue;
                    String name = item.get("id").getAsString().replace("arcaneguilds:", "");
                    model("held", name);
                    assertTrue(Files.exists(RES.resolve("assets/arcaneguilds/textures/gui/items/" + name + ".png")), name);
                    n++;
                }
            }
        }
        assertTrue(n >= 135, "items: " + n);
    }

    /** Evan (Dec 25): every Holder item looks like itself in the hand; Requip armours bring their own weapon. */
    @Test
    void everyHolderItemHasAHandModel() throws IOException {
        int n = 0;
        for (String school : new String[] {"guns_magic", "card_magic", "celestial_spirit", "gravity_sword", "seith_magic", "edolas_staves"}) {
            var def = JsonParser.parseString(Files.readString(RES.resolve("data/arcaneguilds/magic/schools/" + school + ".json"))).getAsJsonObject();
            for (var item : def.getAsJsonArray("arsenal")) {
                model("held", item.getAsJsonObject().get("id").getAsString().replace("arcaneguilds:", ""));
                n++;
            }
        }
        assertTrue(n >= 97, "items: " + n);
    }

    @Test
    void everyCastingBodyExists() throws IOException {
        String code = Files.readString(CLIENT.resolve("CastWorn.java"));
        var bodies = Pattern.compile("Map\\.entry\\(\"(\\w+)\", new Body\\(\"(\\w+)\"").matcher(code);
        int n = 0;
        while (bodies.find()) {
            move(bodies.group(1));
            model("cast", bodies.group(2));
            n++;
        }
        assertTrue(n >= 14);
    }

    @Test
    void everyGiftBelongsToASchoolAndFitsTheMenu() throws IOException {
        // Read as text: the class itself needs a running game for its attributes.
        String code = Files.readString(Path.of("src/main/java/com/arcaneguilds/magic/Nature.java"));
        var gifts = Pattern.compile("Map\\.entry\\(\"(\\w+)\", of\\(\"([^\"]+)\"").matcher(code);
        int n = 0;
        while (gifts.find()) {
            assertTrue(Files.exists(RES.resolve("data/arcaneguilds/magic/schools/" + gifts.group(1) + ".json")), gifts.group(1));
            assertTrue(gifts.group(2).length() < 90, gifts.group(1));
            n++;
        }
        assertTrue(n >= 17);
    }
}
