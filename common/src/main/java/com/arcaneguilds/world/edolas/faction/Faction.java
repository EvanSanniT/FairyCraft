package com.arcaneguilds.world.edolas.faction;

import java.util.Locale;

/** E3.1: the three Edolas factions a player can stand well or badly with. */
public enum Faction {
    ROYAL_ARMY("Royal Army", 0xE0B040),
    FAIRY_TAIL("Edolas Fairy Tail", 0xE05A8A),
    EXCEEDS("Exstallians of Extalia", 0x7FC8F0);

    public final String title;
    public final int colour;

    Faction(String title, int colour) {
        this.title = title;
        this.colour = colour;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The faction this one can't be close to at the same time, if any. */
    public Faction rival() {
        return switch (this) {
            case ROYAL_ARMY -> FAIRY_TAIL;
            case FAIRY_TAIL -> ROYAL_ARMY;
            case EXCEEDS -> null;
        };
    }

    public static Faction byId(String id) {
        for (Faction f : values()) if (f.id().equals(id)) return f;
        return null;
    }
}
