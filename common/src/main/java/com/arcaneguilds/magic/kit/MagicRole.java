package com.arcaneguilds.magic.kit;

import java.util.Locale;
import java.util.Set;

import com.arcaneguilds.magic.progress.Stat;

/**
 * Step 2.8: what each magic leans towards in a fight (Evan, Dec 9). Every mage can still win a duel: the
 * starter damage band is the same for all roles, and each role's edge is small (about 10%).
 * School JSON: {@code "role": "attacker" | "tank" | "speed" | "control" | "support"}.
 */
public enum MagicRole {
    NONE("None", 0xB0B0B0, "", Set.of()),
    ATTACKER("Attacker", 0xE0533A, "Hits harder: spells deal 10% more damage.",
            Set.of(Stat.MAGIC_POWER, Stat.STRENGTH)),
    TANK("Tank", 0x8A6E4B, "Hard to bring down: takes 10% less damage.",
            Set.of(Stat.HEALTH, Stat.DEFENSE)),
    SPEED("Speed", 0xF2B233, "Fast on their feet: moves 10% faster.",
            Set.of(Stat.SPEED)),
    CONTROL("Control", 0x3FA7D6, "Locks enemies down: every spell hit slows for half a second.",
            Set.of(Stat.FOCUS, Stat.ETHERNANO, Stat.MAGIC_POWER)),
    SUPPORT("Support", 0x6CC04A, "Keeps going: Mana comes back 25% faster.",
            Set.of(Stat.ETHERNANO, Stat.FOCUS));

    /** Attacker spell damage bonus. */
    public static final float ATTACK_BONUS = 1.10f;
    /** Tank damage taken. */
    public static final float TANK_TAKEN = 0.90f;
    /** Speed role movement bonus (added to the Speed stat bonus). */
    public static final double SPEED_BONUS = 0.10;
    /** Control: Slowness I on every spell hit, in ticks. */
    public static final int CONTROL_SLOW_TICKS = 10;
    /** Support Mana regeneration multiplier. */
    public static final float SUPPORT_REGEN = 1.25f;

    public final String label;
    public final int colour;
    public final String edge;
    /** The stats this role grows fastest; a school's top stat weight must be one of these. */
    public final Set<Stat> leadStats;

    MagicRole(String label, int colour, String edge, Set<Stat> leadStats) {
        this.label = label;
        this.colour = colour;
        this.edge = edge;
        this.leadStats = leadStats;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static MagicRole of(String raw) {
        if (raw == null || raw.isBlank()) return NONE;
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown role \"" + raw + "\"");
        }
    }
}
