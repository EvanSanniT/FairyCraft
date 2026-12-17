package com.arcaneguilds.world.tartaros;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.world.BuildLayout;

/** Tartaros's fixed builds (the Cube), from {@code data/arcaneguilds/tartaros/layout.json}. */
public final class TartarosBuilds {
    private TartarosBuilds() {}

    public static final BuildLayout BUILDS = new BuildLayout(ArcaneGuilds.id("tartaros/layout.json"));
}
