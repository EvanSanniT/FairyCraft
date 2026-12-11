package com.arcaneguilds.world.edolas;

import com.arcaneguilds.core.ArcaneGuilds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/**
 * Edolas, the second dimension (docs/terraforming/edolas/PLAN.md, step E1.1). The dimension, its type, noise
 * settings and biomes are data under {@code data/arcaneguilds/}, written by {@code tools/worldgen/edolas_worldgen.py}.
 * This class only names them so code (travel, magic rules, tests) can refer to them.
 */
public final class Edolas {
    private Edolas() {}

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ArcaneGuilds.id("edolas"));

    /** Generated biomes, plus {@link #FALLEN_ISLES}, which only the E4 finale places. */
    public static final ResourceKey<Biome> SYCCA_COAST = biome("sycca_coast");
    public static final ResourceKey<Biome> ROYAL_PLAINS = biome("royal_plains");
    public static final ResourceKey<Biome> HOLLOW_WOODS = biome("hollow_woods");
    public static final ResourceKey<Biome> LACRIMA_HIGHLANDS = biome("lacrima_highlands");
    public static final ResourceKey<Biome> SKY_ISLES = biome("sky_isles");
    public static final ResourceKey<Biome> FALLEN_ISLES = biome("fallen_isles");

    /** The floating-island band: always air below the first and above the second (see the generator). */
    public static final int ISLAND_BAND_BOTTOM = 180;
    public static final int ISLAND_BAND_TOP = 300;

    private static ResourceKey<Biome> biome(String name) {
        return ResourceKey.create(Registries.BIOME, ArcaneGuilds.id(name));
    }

    /** Whether an entity is in Edolas. */
    public static boolean contains(net.minecraft.world.entity.Entity e) {
        return e.level().dimension() == LEVEL;
    }
}
