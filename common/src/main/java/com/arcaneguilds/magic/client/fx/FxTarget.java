package com.arcaneguilds.magic.client.fx;

/** The four passes a spell shape draws into, in this order: solid, translucent, ink, glow. */
public interface FxTarget {
    MeshFx.Sink solid();

    MeshFx.Sink translucent();

    MeshFx.Sink ink();

    MeshFx.Sink glow();

    /** Packed lightmap value for lit (non-glow) bodies at the shape being drawn. */
    int light();
}
