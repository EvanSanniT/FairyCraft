package com.arcaneguilds.gem;

import com.arcaneguilds.pet.PetKind;

/** What the gem shop sells. Prices are in gems: 100 for a dollar (docs/crates/DESIGN.md, section 4b). */
public enum GemGood {
    FESTIVAL(500, null),
    CAT(500, PetKind.CAT), SPROUT(500, PetKind.SPROUT), RABBIT(600, PetKind.RABBIT), SNAIL(600, PetKind.SNAIL),
    FOX(700, PetKind.FOX), OWL(700, PetKind.OWL), DRAKE(800, PetKind.DRAKE), JELLY(800, PetKind.JELLY),
    HOME(300, null),
    WELCOME(500, null), MUSIC(750, null),
    LACRIMA(1000, null);

    public final int price;
    /** The pet this is, or null. */
    public final PetKind pet;

    GemGood(int price, PetKind pet) {
        this.price = price;
        this.pet = pet;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    public String key() {
        return pet == null ? "gem.arcaneguilds.good." + id() : pet.key();
    }

    /** The heading it stands under in the shop. */
    public String section() {
        return pet != null ? "pets" : switch (this) {
            case FESTIVAL -> "everyone";
            case WELCOME, MUSIC -> "guild";
            default -> "you";
        };
    }

    public static GemGood of(String id) {
        for (var g : values()) if (g.id().equals(id)) return g;
        return null;
    }
}
