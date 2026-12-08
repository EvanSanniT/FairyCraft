package com.arcaneguilds.magic.kit;

/** How a move reaches its targets on the server. Every shape is drawn with the look-update toolkit. */
public enum MoveShape {
    /** Projectile or hitscan at one target, lock-on aware. */
    BOLT,
    /** Melee-range empowered hit on one target. */
    STRIKE,
    /** Breath or roar. */
    CONE,
    /** A line of a given width and length. */
    LANE,
    /** A sphere around the caster or an impact point. */
    BURST,
    /** Several projectiles in a spread. */
    RAIN,
    /** A magic wall shape with a server hitbox. Never places blocks (AGENTS.md rule 10). */
    WALL,
    /** A frontal guard that absorbs hits or damage. */
    SHIELD,
    /** A self buff: damage reduction or reflect for a while. */
    ARMOR,
    /** A short-lived entity that attacks, then despawns. */
    SUMMON;

    public boolean defensive() {
        return this == WALL || this == SHIELD || this == ARMOR;
    }
}
