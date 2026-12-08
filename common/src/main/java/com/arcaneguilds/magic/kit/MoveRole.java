package com.arcaneguilds.magic.kit;

/** What a move is for. Slot 1 is always single-target; slot 2 is AoE or defensive (plan section 4.2). */
public enum MoveRole {
    SINGLE_TARGET,
    AOE,
    DEFENSIVE
}
