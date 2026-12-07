package com.arcaneguilds.magic.client.fx;

/**
 * The passes spell visuals draw into. Order: solid, translucent, ink, decal, seal, particle, glow,
 * seal glow, particle glow.
 */
public interface FxTarget {
    MeshFx.Sink solid();

    MeshFx.Sink translucent();

    MeshFx.Sink ink();

    MeshFx.Sink glow();

    /** Seal layers (seal sheet), alpha-blended. */
    default MeshFx.Sink seal() {
        return translucent();
    }

    /** Faint additive copy of the seal layers. */
    default MeshFx.Sink sealGlow() {
        return glow();
    }

    /** Particle sprites (particle sheet), alpha-blended. */
    default MeshFx.Sink particle() {
        return translucent();
    }

    /** Glowing particle sprites, additive. */
    default MeshFx.Sink particleGlow() {
        return glow();
    }

    /** Ground marks (decal sheet), alpha-blended, world-lit. */
    default MeshFx.Sink decal() {
        return translucent();
    }

    /** Packed lightmap value for lit (non-glow) bodies at the shape being drawn. */
    int light();
}
