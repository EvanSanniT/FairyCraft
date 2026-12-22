package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.PoolLadder;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.progress.Mastery;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/** tools/wiki/build_wiki.py works out each spell's numbers itself, so they must match what the game shows. */
class WikiTest {
    private static final Path SCRIPT = Path.of("tools/wiki/build_wiki.py");

    private static JsonObject wikiMoves() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        while (root != null && !Files.exists(root.resolve(SCRIPT))) root = root.getParent();
        assertNotNull(root, "Can't find " + SCRIPT);
        Path out = Files.createTempFile("wiki-moves", ".json");
        try {
            var process = new ProcessBuilder("python3", root.resolve(SCRIPT).toString(), "--moves")
                    .redirectOutput(out.toFile()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
            assertEquals(0, process.waitFor(), "build_wiki.py failed");
            return JsonParser.parseString(Files.readString(out)).getAsJsonObject();
        } catch (IOException e) {
            Assumptions.abort("python3 isn't installed here");
            return null;
        } finally {
            Files.deleteIfExists(out);
        }
    }

    @Test
    void everySpellOnTheWikiMatchesTheGame() throws Exception {
        var wiki = wikiMoves();
        var catalog = MagicKits.active();
        assertEquals(catalog.moves().size(), wiki.size(), "every spell is on the wiki");
        var wrong = new ArrayList<String>();
        for (var move : catalog.moves().values()) {
            var row = wiki.getAsJsonArray(move.id().substring(move.id().indexOf(':') + 1));
            var step = PoolLadder.stepFor(catalog.schools().get(move.school()), move.id());
            String game = MagicChoiceScreen.moveDamageLabel(move) + ", " + Power.shown(move.cost()).replace(",", "")
                    + " Mana, " + Mastery.cooldownTicks(move, 1) + " ticks, " + (step == null ? "" : step.label());
            String page = row == null ? "missing" : row.get(0).getAsString() + ", " + row.get(1).getAsInt() + " Mana, "
                    + row.get(2).getAsInt() + " ticks, " + row.get(3).getAsString();
            if (!game.equals(page)) wrong.add(move.id() + "\n  game: " + game + "\n  wiki: " + page);
        }
        assertTrue(wrong.isEmpty(), wrong.size() + " spells differ:\n" + String.join("\n", wrong.subList(0, Math.min(10, wrong.size()))));
    }
}
