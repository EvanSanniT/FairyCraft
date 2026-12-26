package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A layer that names a sound the game doesn't have plays nothing, and only the log says so. */
class SoundsExistTest {
    private static final String ASSETS = "/assets/arcaneguilds/";

    @BeforeAll
    static void registries() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static InputStreamReader open(String file) {
        var in = SoundsExistTest.class.getResourceAsStream(ASSETS + file);
        assertNotNull(in, file);
        return new InputStreamReader(in, StandardCharsets.UTF_8);
    }

    private static boolean missing(ResourceLocation id, com.google.gson.JsonObject ours) {
        return switch (id.getNamespace()) {
            case "minecraft" -> !BuiltInRegistries.SOUND_EVENT.containsKey(id);
            case "arcaneguilds" -> !ours.has(id.getPath());
            default -> false;
        };
    }

    @Test
    void everySoundLayerIsARealSound() throws Exception {
        com.google.gson.JsonObject ours;
        try (var in = open("sounds.json")) {
            ours = JsonParser.parseReader(in).getAsJsonObject();
        }
        var wrong = new TreeSet<String>();
        for (var e : ours.entrySet()) for (var s : e.getValue().getAsJsonObject().getAsJsonArray("sounds"))
            if (s.isJsonObject() && s.getAsJsonObject().has("type") && s.getAsJsonObject().get("type").getAsString().equals("event")
                    && missing(ResourceLocation.parse(s.getAsJsonObject().get("name").getAsString()), ours))
                wrong.add(e.getKey() + ": " + s.getAsJsonObject().get("name").getAsString());
        for (var f : SoundStacks.class.getDeclaredFields()) {
            if (!java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
            f.setAccessible(true);
            Object v = f.get(null);
            if (v instanceof List<?> layers) check(f.getName(), layers, ours, wrong);
            else if (v instanceof Map<?, ?> all) all.forEach((k, beats) -> {
                if (beats instanceof Map<?, ?> m) m.values().forEach(l -> check(k.toString(), (List<?>) l, ours, wrong));
            });
        }
        assertTrue(wrong.isEmpty(), "no such sound: " + wrong);
    }

    private static void check(String where, List<?> layers, com.google.gson.JsonObject ours, TreeSet<String> wrong) {
        for (Object o : layers) if (o instanceof SoundStacks.Layer l && missing(l.sound(), ours)) wrong.add(where + ": " + l.sound());
    }

    @Test
    void everySoundHasASubtitleWithText() throws Exception {
        try (var in = open("sounds.json"); var text = open("lang/en_us.json")) {
            var lang = JsonParser.parseReader(text).getAsJsonObject();
            for (var e : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                var sub = e.getValue().getAsJsonObject().get("subtitle");
                assertNotNull(sub, e.getKey() + " has no subtitle");
                assertTrue(lang.has(sub.getAsString()), sub + " has no text");
            }
        }
    }

    /** With a key twice the game uses the last one, and an edit to the first does nothing. */
    @Test
    void theLanguageFileNamesEachKeyOnce() throws Exception {
        var seen = new HashSet<String>();
        var twice = new TreeSet<String>();
        try (var in = new JsonReader(open("lang/en_us.json"))) {
            in.beginObject();
            while (in.hasNext()) {
                String key = in.nextName();
                if (!seen.add(key)) twice.add(key);
                in.skipValue();
            }
        }
        assertTrue(twice.isEmpty(), "twice: " + twice);
    }
}
