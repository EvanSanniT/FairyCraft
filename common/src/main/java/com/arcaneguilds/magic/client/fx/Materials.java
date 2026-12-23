package com.arcaneguilds.magic.client.fx;

import java.util.Locale;

/**
 * One material per element, like Maker magic: a move picks a shape plus a material. Colours follow
 * the school palettes in the visual style guide (section 3). Each material samples one original
 * 16x16 tile of {@code textures/fx/materials.png} (drawn by tools/art/fx/make_materials.py).
 */
public final class Materials {
    private Materials() {}

    /** Dark ink used for every outline, the same as the particle sprites. */
    public static final int INK = 0xFF16121F;

    /** Tiles of the material sheet, in sheet order (8 per row). */
    public enum Tile {
        WHITE, FLARE, ICE, WATER, FLAME, WIND, LIGHTNING, EARTH, STEEL, CARD, GUN, FUR, IRON, DEMON, RUNE,
        /** Step 3.2 dragon skins. */
        SCALES, MEMBRANE, FEATHERS, PLATES, BELLY,
        /** Tartaros T1.4 gate demon skins (tools/art/tartaros/make_demon_skins.py). */
        HIDE, CHITIN, EMBER, STORMHIDE, BONE, SHROUD, SINEW, FILIGREE,
        /** Spirit World host cloth and skin (tools/art/spirit/make_host_skins.py). The sheet is now full. */
        BROCADE, SILK, FLEECE, PORCELAIN;

        public static final int COLUMNS = 8, ROWS = 4, SIZE = 16;
        // Half a texel inside the tile so nearest sampling never bleeds into the neighbour.
        private static final float INSET = 0.5f;

        public float u(float local) {
            int col = ordinal() % COLUMNS;
            return (col * SIZE + INSET + local * (SIZE - 2 * INSET)) / (COLUMNS * SIZE);
        }

        public float v(float local) {
            int row = ordinal() / COLUMNS;
            return (row * SIZE + INSET + local * (SIZE - 2 * INSET)) / (ROWS * SIZE);
        }
    }

    /**
     * @param lit colour of faces turned to the light (RGB)
     * @param shade colour of faces turned away (RGB)
     * @param glow core colour for full-bright glow parts (RGB)
     * @param alpha body opacity, 1 for solid shapes; below 1 draws translucent (shields, walls)
     * @param outline default ink outline width in blocks at close range
     */
    public record Material(String id, Tile tile, int lit, int shade, int glow, float alpha, float outline) {
        public boolean translucent() {
            return alpha < 0.999f;
        }

        public int litArgb() {
            return argb(alpha, lit);
        }

        public int shadeArgb() {
            return argb(alpha, shade);
        }

        /** A copy tinted to a legacy part colour: lit = colour, shade = darker colour. */
        public Material tinted(int argb) {
            int rgb = argb & 0xFFFFFF;
            float a = ((argb >>> 24) & 0xFF) / 255f;
            return new Material(id, tile, rgb, darken(rgb, 0.58f), glow, Math.min(alpha, a), outline);
        }
    }

    public static final Material ICE = new Material("ice", Tile.ICE, 0xBDEFFF, 0x4BA8D8, 0xE7FAFF, 1f, .028f);
    public static final Material ICE_GLASS = new Material("ice_glass", Tile.ICE, 0x9AE8F7, 0x4FA9D2, 0xE7FAFF, .82f, .024f);
    public static final Material WATER = new Material("water", Tile.WATER, 0x7CCBFF, 0x2A6FC2, 0xAAFCF0, .9f, .024f);
    public static final Material PURPLE_FLAME = new Material("purple_flame", Tile.FLAME, 0xC77BFF, 0x6E2AB4, 0xFFDD92, 1f, .03f);
    public static final Material WIND = new Material("wind", Tile.WIND, 0xC4EBCC, 0x5FAE79, 0xE0FFAF, .88f, .02f);
    public static final Material LIGHTNING = new Material("lightning", Tile.LIGHTNING, 0xFFE680, 0xD9A620, 0xFFF09B, 1f, .022f);
    public static final Material EARTH = new Material("earth", Tile.EARTH, 0xC8925A, 0x75502F, 0xFFC861, 1f, .035f);
    public static final Material STEEL = new Material("steel", Tile.STEEL, 0xE6ECF4, 0x8794AA, 0xFFFFFF, 1f, .024f);
    public static final Material CARD = new Material("card", Tile.CARD, 0xFFF3C4, 0xC9A86A, 0xFFF3C4, 1f, .018f);
    public static final Material GUN = new Material("gun", Tile.GUN, 0xFFCF7A, 0xB97A22, 0xFFF7D6, 1f, .022f);
    public static final Material BEAST = new Material("beast", Tile.FUR, 0xA98C80, 0x65493F, 0xFFE0B2, 1f, .03f);
    public static final Material IRON = new Material("iron", Tile.IRON, 0xA7A9B8, 0x5C5E6E, 0xDED5AA, 1f, .03f);
    public static final Material DEMON = new Material("demon", Tile.DEMON, 0x9046BC, 0x3E1158, 0xF8C8FF, 1f, .03f);
    public static final Material RUNE = new Material("rune", Tile.RUNE, 0xE8D7FF, 0x8E44AD, 0xE8D7FF, 1f, .02f);
    /** Beast Soul: Lizardman's green-brown scales (step 1.3), on the earth texture. */
    public static final Material LIZARD = new Material("lizard", Tile.EARTH, 0x8FAE55, 0x4A6B2D, 0xD8E8A0, 1f, .016f);
    /** Step 1.4 starter school materials (palette tones from visual-style-guide section 3). */
    public static final Material CELESTIAL = new Material("celestial", Tile.FLARE, 0xF4D03F, 0x1F3A93, 0xFFF8E1, 1f, .022f);
    public static final Material SCRIPT_BLUE = new Material("script_blue", Tile.RUNE, 0x5DADE2, 0x1B2631, 0xFFFFFF, .92f, .02f);
    public static final Material ANIMAL = new Material("animal", Tile.FUR, 0xF5B7B1, 0x6E2C00, 0xFFFFFF, 1f, .022f);
    public static final Material PENGUIN = new Material("penguin", Tile.FUR, 0x2C3E50, 0x141B24, 0xFFFFFF, 1f, .024f);
    public static final Material SEITH = new Material("seith", Tile.DEMON, 0x1ABC9C, 0x0B3D2E, 0xD4FFE9, 1f, .022f);
    public static final Material EDOLAS = new Material("edolas", Tile.RUNE, 0x9B59B6, 0x3D4652, 0xF2F3F4, 1f, .022f);
    public static final Material LYON_ICE = new Material("lyon_ice", Tile.ICE, 0xA9CCE3, 0x2E4053, 0xF0FBFF, .9f, .024f);
    public static final Material GRAVITY = new Material("gravity", Tile.DEMON, 0x7D3C98, 0x160926, 0xF5EEF8, 1f, .024f);
    public static final Material STAR = new Material("star", Tile.FLARE, 0xD6EAF8, 0x1B3568, 0xFFFFFF, 1f, .022f);
    /** Step 2.1 four Misc magics. */
    public static final Material HIGH_SPEED = new Material("high_speed", Tile.WIND, 0x2ECC71, 0x168A4A, 0xE8FFF8, .88f, .02f);
    public static final Material TELEPORT = new Material("teleport", Tile.FLARE, 0x5DADE2, 0x1F5D99, 0xEBF5FB, .85f, .02f);
    public static final Material TITAN = new Material("titan", Tile.IRON, 0xE67E22, 0x7E3A10, 0xFEF9E7, 1f, .035f);
    public static final Material SENSORY_TEAL = new Material("sensory_teal", Tile.DEMON, 0x16A085, 0x0B5345, 0xE8FFFF, .95f, .022f);
    public static final Material SENSORY_RAY = new Material("sensory_ray", Tile.FLARE, 0xFFF176, 0xD4AC0D, 0xFFFFE0, .95f, .022f);
    /** Step 2.12 (Evan's pick 1): Beast Soul's warm tawny fur, lighter than the grey-brown Beast Arm fur. */
    public static final Material BEAST_SOUL = new Material("beast_soul", Tile.FUR, 0xD9A066, 0x9A6234, 0xFFE8C4, 1f, .03f);
    /** Step 2.13: pale bone for Beast Soul's horns, so they don't read as Satan Soul's dark ones. */
    public static final Material BONE = new Material("bone", Tile.IRON, 0xF2EAD8, 0xC2AE8A, 0xFFFFF4, 1f, .03f);

    public static final Material[] ALL = {
        ICE, ICE_GLASS, WATER, PURPLE_FLAME, WIND, LIGHTNING, EARTH, STEEL, CARD, GUN, BEAST, IRON, DEMON, RUNE,
        LIZARD, CELESTIAL, SCRIPT_BLUE, ANIMAL, PENGUIN, SEITH, EDOLAS, LYON_ICE, GRAVITY, STAR,
        HIGH_SPEED, TELEPORT, TITAN, SENSORY_TEAL, SENSORY_RAY, BEAST_SOUL, BONE
    };

    public static Material byId(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        for (Material m : ALL) if (m.id.equals(key)) return m;
        throw new IllegalArgumentException("Unknown spell material " + id);
    }

    public static int argb(float alpha, int rgb) {
        return (Math.round(Math.clamp(alpha, 0f, 1f) * 255) << 24) | (rgb & 0xFFFFFF);
    }

    public static int darken(int rgb, float k) {
        // k may be above 1 (the bright tones of a tinted puff): stop at full, or the channels spill into each other.
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * k)), g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * k)),
                b = Math.min(255, (int) ((rgb & 0xFF) * k));
        return (r << 16) | (g << 8) | b;
    }

    /** Moves {@code rgb} a fraction {@code t} of the way to white. */
    public static int lighten(int rgb, float t) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        return ((r + (int) ((255 - r) * t)) << 16) | ((g + (int) ((255 - g) * t)) << 8) | (b + (int) ((255 - b) * t));
    }
}
