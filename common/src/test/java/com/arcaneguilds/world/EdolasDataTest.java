package com.arcaneguilds.world;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.world.edolas.Edolas;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Step E1.1: the Edolas dimension data agrees with itself and with {@link Edolas}. */
class EdolasDataTest {
    private static final Path ROOT = root();
    private static final int SKY = 0xB5E853;

    private static Path root() {
        Path p = Path.of("src/main/resources/data/arcaneguilds");
        return Files.isDirectory(p) ? p : Path.of("common").resolve(p);
    }

    private static JsonObject read(String rel) throws IOException {
        return JsonParser.parseString(Files.readString(ROOT.resolve(rel))).getAsJsonObject();
    }

    @Test
    void theDimensionUsesItsOwnTypeAndSettings() throws IOException {
        var dim = read("dimension/edolas.json");
        assertEquals("arcaneguilds:edolas", dim.get("type").getAsString());
        var gen = dim.getAsJsonObject("generator");
        assertEquals("arcaneguilds:edolas", gen.get("settings").getAsString());
        assertTrue(Files.exists(ROOT.resolve("dimension_type/edolas.json")));
        assertTrue(Files.exists(ROOT.resolve("worldgen/noise_settings/edolas.json")));
        assertEquals("edolas", Edolas.LEVEL.location().getPath());
        assertEquals("arcaneguilds", Edolas.LEVEL.location().getNamespace());
    }

    @Test
    void bedsAndAnchorsDoNotWorkAndThereAreNoRaids() throws IOException {
        var type = read("dimension_type/edolas.json");
        assertFalse(type.get("bed_works").getAsBoolean(), "players respawn at the guild hall, not a bed");
        assertFalse(type.get("respawn_anchor_works").getAsBoolean());
        assertFalse(type.get("has_raids").getAsBoolean());
        assertTrue(type.get("has_skylight").getAsBoolean());
    }

    @Test
    void everyListedBiomeExistsAndFallenIslesIsNeverGenerated() throws IOException {
        Set<String> listed = new HashSet<>();
        for (JsonElement e : read("dimension/edolas.json").getAsJsonObject("generator")
                .getAsJsonObject("biome_source").getAsJsonArray("biomes")) {
            listed.add(e.getAsJsonObject().get("biome").getAsString());
        }
        Set<String> keys = Set.of(Edolas.SYCCA_COAST, Edolas.ROYAL_PLAINS, Edolas.HOLLOW_WOODS,
                Edolas.LACRIMA_HIGHLANDS, Edolas.SKY_ISLES).stream()
                .map(k -> k.location().toString()).collect(Collectors.toSet());
        assertEquals(keys, listed);
        assertFalse(listed.contains(Edolas.FALLEN_ISLES.location().toString()));
        for (String id : listed) assertTrue(Files.exists(ROOT.resolve("worldgen/biome/" + id.split(":")[1] + ".json")), id);
        assertTrue(Files.exists(ROOT.resolve("worldgen/biome/fallen_isles.json")));
    }

    @Test
    void everyBiomeHasTheLimeSky() throws IOException {
        for (String name : new String[]{"sycca_coast", "royal_plains", "hollow_woods", "lacrima_highlands",
                "sky_isles", "fallen_isles"}) {
            var effects = read("worldgen/biome/" + name + ".json").getAsJsonObject("effects");
            assertEquals(SKY, effects.get("sky_color").getAsInt(), name);
        }
    }

    /** Edolas has its own monsters ({@code EdolasMobs}); Minecraft's stay out. */
    @Test
    void noMinecraftMonstersInTheBiomes() throws IOException {
        for (String name : new String[]{"sycca_coast", "royal_plains", "hollow_woods", "lacrima_highlands",
                "sky_isles", "fallen_isles"})
            assertTrue(read("worldgen/biome/" + name + ".json").getAsJsonObject("spawners").getAsJsonArray("monster").isEmpty(), name);
    }

    @Test
    void onlySkyIslesSitsInTheIslandBand() throws IOException {
        for (JsonElement e : read("dimension/edolas.json").getAsJsonObject("generator")
                .getAsJsonObject("biome_source").getAsJsonArray("biomes")) {
            var entry = e.getAsJsonObject();
            double depth = entry.getAsJsonObject("parameters").get("depth").getAsDouble();
            if (entry.get("biome").getAsString().equals(Edolas.SKY_ISLES.location().toString())) {
                assertTrue(depth < -0.5, "sky_isles is chosen high up");
            } else {
                assertEquals(0.0, depth, 1e-9, "surface biomes sit at depth 0");
            }
        }
        // The biome-depth gradient runs 1.5 at y -64 to -1.5 at y 320; the boundary is halfway to the sky point.
        double boundary = -0.75 / 2;
        double y = -64 + (1.5 - boundary) / 3.0 * 384;
        assertTrue(y > 160 && y < Edolas.ISLAND_BAND_BOTTOM, "the sky biome starts just under the islands, y=" + y);
    }

    @Test
    void noVanillaOreVeinsBecauseEdolasOreIsLacrima() throws IOException {
        assertFalse(read("worldgen/noise_settings/edolas.json").get("ore_veins_enabled").getAsBoolean());
    }
}
