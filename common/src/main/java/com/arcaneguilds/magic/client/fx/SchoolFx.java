package com.arcaneguilds.magic.client.fx;

import com.arcaneguilds.magic.client.fx.FxParticles.Sprite;

import java.util.Locale;

/**
 * Per-school look: palette (visual style guide section 3), seal (row of
 * {@code textures/fx/seals.png}, drawn by tools/art/fx/make_seals.py) and particle sprites.
 * Covers all 20 Phase 1 schools, including the 9 that have no moves yet.
 */
public enum SchoolFx {
    ICE_MAKE(0xE7FAFF, 0x65DAFF, 0x1B5E8C, Sprite.FLAKE, Sprite.GLINT, Sprite.SHARD),
    WATER(0xAAFCF0, 0x3FAAFF, 0x14407A, Sprite.DROP, Sprite.GLINT, Sprite.PUFF),
    FIRE(0xFFE08A, 0xFF6A1A, 0x7A1E06, Sprite.FLAME, Sprite.EMBER), // normal fire (Evan, Dec 11); Purple Rain keeps its own purple tint
    WIND(0xE0FFAF, 0x79D995, 0x2C6B45, Sprite.STREAK, Sprite.PUFF, Sprite.GLINT),
    LIGHTNING(0xFFF09B, 0xFFD43B, 0xBCA0FF, Sprite.SPARK, Sprite.GLINT),
    EARTH(0xFFE8A0, 0xDF9650, 0x5B3A1E, Sprite.CHIP, Sprite.PUFF, Sprite.SPARK),
    SWORD_MAGIC(0xFFFFFF, 0xC9D3E0, 0xC0392B, Sprite.GLINT, Sprite.STAR),
    CARD_MAGIC(0xFFF3C4, 0xE74C3C, 0x2E86DE, Sprite.CARD, Sprite.GLINT),
    GUNS_MAGIC(0xFFF7D6, 0xF5B041, 0x4A3B2A, Sprite.SPARK, Sprite.RING),
    BEAST(0xFFE0B2, 0x8D6E63, 0x3E2723, Sprite.PUFF, Sprite.CHIP),
    DEMON(0xF8C8FF, 0x6A1B9A, 0x1A0526, Sprite.WISP, Sprite.STAR),
    CELESTIAL_SPIRIT(0xFFF8E1, 0xF4D03F, 0x1F3A93, Sprite.STAR, Sprite.GLINT),
    SOLID_SCRIPT(0xFFFFFF, 0x5DADE2, 0x1B2631, Sprite.RUNE, Sprite.GLINT),
    SCRIPT_MAGIC(0xE8D7FF, 0x8E44AD, 0x1B1036, Sprite.RUNE, Sprite.STAR),
    ANIMAL_SOUL(0xFFFFFF, 0xF5B7B1, 0x6E2C00, Sprite.GLINT, Sprite.PUFF),
    SEITH_MAGIC(0xD4FFE9, 0x1ABC9C, 0x0B3D2E, Sprite.WISP, Sprite.EMBER),
    EDOLAS_STAVES(0xF2F3F4, 0x9B59B6, 0x17202A, Sprite.RUNE, Sprite.PUFF),
    DYNAMIC_ICE_MAKE(0xF0FBFF, 0xA9CCE3, 0x2E4053, Sprite.FLAKE, Sprite.SHARD),
    GRAVITY_SWORD(0xF5EEF8, 0x7D3C98, 0x0B0B1A, Sprite.STAR, Sprite.RING),
    HEAVENLY_BODY(0xFFFFFF, 0xD6EAF8, 0x0B1A3A, Sprite.STAR, Sprite.GLINT),
    HIGH_SPEED(0xE8FFF8, 0x2ECC71, 0x1E8449, Sprite.STREAK, Sprite.GLINT),
    TELEPORT(0xEBF5FB, 0x3498DB, 0x1B2631, Sprite.GLINT, Sprite.RING),
    TITAN(0xFEF9E7, 0xD35400, 0x512E15, Sprite.CHIP, Sprite.PUFF),
    SENSORY_LINK(0xE8FFFF, 0x16A085, 0x8E44AD, Sprite.WISP, Sprite.STAR);

    public final int core, primary, edge;
    private final Sprite[] sprites;

    SchoolFx(int core, int primary, int edge, Sprite... sprites) {
        this.core = core;
        this.primary = primary;
        this.edge = edge;
        this.sprites = sprites;
    }

    /** The k-th particle sprite of this school (wraps). */
    public Sprite sprite(int k) {
        return sprites[Math.floorMod(k, sprites.length)];
    }

    public int spriteCount() {
        return sprites.length;
    }

    /** Particle tint: core for glowing sprites, primary otherwise, with a little edge colour. */
    public int tint(Sprite s, int k) {
        if (s.glow) return core;
        return k % 4 == 3 ? edge : primary;
    }

    /**
     * Schools whose particles and palette are borrowed but whose magic circle is their own, then the
     * Fire mages' coloured fires: the rows after this enum's on the sheet, in make_seals.py's order.
     */
    private static final java.util.List<String> OWN_SEALS = java.util.List.of(
            "fire_dragon_slayer", "iron_dragon_slayer", "sky_dragon_slayer", "lightning_dragon_slayer",
            "shadow_dragon_slayer", "white_dragon_slayer", "poison_dragon_slayer", "fire_god_slayer",
            "lightning_god_slayer", "sky_god_slayer", "ice_devil_slayer", "arc_of_time", "arc_of_embodiment",
            "memory_make", "crash", "purple_fire", "blue_fire", "yellow_fire");

    /** Rows of seals on the sheet. */
    public static int seals() {
        return values().length + OWN_SEALS.size();
    }

    /** The sheet row of a spell's magic circle: the school's own if it has one, else {@code look}'s. */
    public static int seal(String school, int tint, SchoolFx look) {
        String key = school == null ? "" : school.substring(school.indexOf(':') + 1);
        int own = OWN_SEALS.indexOf(key.equals("fire") ? colouredFire(tint) : key);
        return own < 0 ? look.ordinal() : values().length + own;
    }

    /** Purple, blue and yellow fires are cast from circles of that colour, every other fire from an orange one. */
    private static String colouredFire(int tint) {
        int r = tint >> 16 & 255, g = tint >> 8 & 255, b = tint & 255;
        if (b > 200 && b > g + 60) return r > g ? "purple_fire" : "blue_fire";
        return r > 200 && g > 190 && b < 100 ? "yellow_fire" : "fire";
    }

    /** By school id such as {@code arcaneguilds:ice_make} or {@code ice_make}; null if unknown. */
    public static SchoolFx of(String id) {
        String key = id.substring(id.indexOf(':') + 1).toUpperCase(Locale.ROOT);
        for (SchoolFx s : values()) if (s.name().equals(key)) return s;
        return null;
    }
}
