package com.arcaneguilds.world.spirit;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.BuildLayout;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * S1.2: the Spirit World's builds (the Gate Plaza and the Hall of the King), made by
 * {@code tools/art/spirit/make_spirit.py}; {@code data/arcaneguilds/spirit/layout.json} says where each goes and
 * names its spots (arrival, gate, door, altar, throne). Placed by {@link SpiritWorld#ensurePlaza}.
 */
public final class SpiritBuilds {
    private SpiritBuilds() {}

    public static final BuildLayout BUILDS = new BuildLayout(ArcaneGuilds.id("spirit/layout.json"));

    public static BuildLayout.Layout parse(String json) {
        return BuildLayout.parse(json);
    }

    public static BuildLayout.Layout layout(MinecraftServer server) {
        return BUILDS.layout(server);
    }

    public static void reset() {
        BUILDS.reset();
    }

    public static int placeAll(ServerLevel level) {
        return BUILDS.placeAll(level);
    }
}
