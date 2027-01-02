package com.arcaneguilds.pet;

/** The eight pets of the gem shop (docs/crates/DESIGN.md, section 4b) and the eight that hatch from a Mystery Egg
 * (docs/magic/mystery-egg.md). They only look nice: no fighting, carrying or blocking. */
public enum PetKind {
    CAT("Harbour Cat", 0xF0A050),
    SPROUT("Sproutling", 0x8BD062),
    RABBIT("Moon Rabbit", 0xA8E4FF),
    SNAIL("Crystal Snail", 0xC9B0F8),
    FOX("Storm Fox", 0xFFE45E),
    OWL("Paper Owl", 0xFBF4DF),
    DRAKE("Ember Drake", 0xFF9A50),
    JELLY("Lantern Jelly", 0xFFC46B),
    PUP("Scrap Pup", 0xC79A6F),
    GOLEM("Pebble Golem", 0x7FE0F0),
    MIMIC("Pocket Mimic", 0xE8BD45),
    LAMB("Cloud Lamb", 0xDCEBFA),
    TURTLE("Tide Turtle", 0x6FC3B0),
    PENGUIN("Errand Penguin", 0x7FA8F0),
    BAT("Midnight Bat", 0x9B82E0),
    CHICKEN("Ordinary Chicken", 0xFFF1C2);

    public final String title;
    /** The colour of its name and of its puff of light. */
    public final int colour;

    PetKind(String title, int colour) {
        this.title = title;
        this.colour = colour;
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** "pet.arcaneguilds.cat"; ".about" says what it does. */
    public String key() {
        return "pet.arcaneguilds." + id();
    }

    /** Floats instead of walking. */
    public boolean floats() {
        return this == OWL || this == JELLY || this == LAMB || this == BAT;
    }

    /** Comes out of a Mystery Egg and can't be bought. */
    public boolean hatches() {
        return ordinal() >= PUP.ordinal();
    }

    /** The pet with this id, or null. */
    public static PetKind of(String id) {
        for (var k : values()) if (k.id().equals(id)) return k;
        return null;
    }
}
