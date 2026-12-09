package com.arcaneguilds.magic.progress;

import java.util.Locale;

/** The seven mage stats introduced in Step 2.4. */
public enum Stat {
    STRENGTH("strength", "Strength", "STR", 0xffe06d53),
    HEALTH("health", "Health", "HP", 0xffe05a6d),
    DEFENSE("defense", "Defense", "DEF", 0xff7da6d9),
    // Shown as Mana (Evan, Dec 9); the id stays "ethernano" so saves and commands keep working.
    ETHERNANO("ethernano", "Mana", "MNA", 0xff6fc4d7),
    MAGIC_POWER("magic_power", "Magic Power", "MAG", 0xffc686ff),
    FOCUS("focus", "Focus", "FOC", 0xffebcc6e),
    SPEED("speed", "Speed", "SPD", 0xff72d99b);

    public final String id;
    public final String title;
    public final String shortName;
    public final int color;

    Stat(String id, String title, String shortName, int color) {
        this.id = id;
        this.title = title;
        this.shortName = shortName;
        this.color = color;
    }

    public static Stat byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        for (Stat s : values()) {
            if (s.id.equals(clean) || s.shortName.toLowerCase(Locale.ROOT).equals(clean)
                    || s.name().toLowerCase(Locale.ROOT).equals(clean)
                    || (s == ETHERNANO && (clean.equals("mana") || clean.equals("eth")))) {
                return s;
            }
        }
        return null;
    }
}
