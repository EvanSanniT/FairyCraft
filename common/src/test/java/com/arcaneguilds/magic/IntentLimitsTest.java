package com.arcaneguilds.magic;

import com.arcaneguilds.core.network.ModNetwork;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** Evan's crash (Dec 11): an intent action longer than the codec allowed crashed the client on send. */
class IntentLimitsTest {
    @Test
    void everyIntentActionAndALoadoutPayloadFit() throws Exception {
        Path root = Path.of("src/main/java");
        if (!Files.isDirectory(root)) root = Path.of("common/src/main/java");
        var action = Pattern.compile("intent\\(\"([a-z_0-9]+)\"");
        try (Stream<Path> files = Files.walk(root)) {
            for (Path f : files.filter(x -> x.toString().endsWith(".java")).toList()) {
                var m = action.matcher(Files.readString(f));
                while (m.find())
                    assertTrue(m.group(1).length() <= ModNetwork.Intent.MAX_ACTION, m.group(1) + " in " + f);
            }
        }
        String four = String.join(",", java.util.Collections.nCopies(4, "arcaneguilds:heavens_wheel_pentagram_sword"));
        assertTrue(("arcaneguilds:beast_soul_full|" + four).length() <= ModNetwork.Intent.MAX_PAYLOAD);
    }
}
