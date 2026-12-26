package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.magic.cosmetic.Wardrobe.Category;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wearable items from the show (Evan, Dec 24 2026). They only come from the Cosmetic Trunk
 * ({@link com.arcaneguilds.crate.Crates}): no quest or other reward may give one. Like every cosmetic they give no stats; what each one does is only seen and heard ({@code ShowPieceFx},
 * {@code ShowPieceShapes}). Models, icons and texts come from tools/art/wardrobe/make_show_pieces.py.
 */
public final class ShowPieces {
    private ShowPieces() {}

    public record Piece(String id, Category category, String title, int primary, int secondary) {}

    /** Where a player finds one, shown while it is locked. */
    public static final String HINT = "Found in the Cosmetic Trunk";

    public static final Map<String, Piece> ALL = new LinkedHashMap<>();

    static {
        // The big torn cloak from his return after a year of training, at the end of the second series.
        add("cape_natsu_cloak", Category.CAPE, "Natsu's Travel Cloak", 0x3B3440, 0xF4EFE4);
        add("cape_laxus_coat", Category.CAPE, "Laxus's Fur Coat", 0x5B3F2C, 0xC9A878);
        add("cape_gildarts_cloak", Category.CAPE, "Gildarts's Tattered Cloak", 0x322F36, 0x9AA0AC);
        add("cape_mystogan_cloak", Category.CAPE, "Mystogan's Cloak", 0x27355C, 0x5E7A4C);
        add("outfit_zeref_robe", Category.OUTFIT, "Zeref's Robes", 0x26232E, 0xEFEAE0);
        add("outfit_frosch_suit", Category.OUTFIT, "Frosch's Frog Suit", 0xF29BB6, 0x3A2A35);
        add("acc_sound_pod", Category.ACCESSORY, "Laxus's Sound Pod", 0x34323C, 0xC9CED8);
        add("acc_gale_glasses", Category.ACCESSORY, "Gale-Force Reading Glasses", 0xE2712E, 0xFFFFFF);
        add("acc_mavis_wings", Category.ACCESSORY, "Mavis's Wing Ornaments", 0xFFFDF4, 0xE8BD45);
        add("acc_happy_bundle", Category.ACCESSORY, "Happy's Bundle", 0x4F9C4A, 0x5AA9E0);
        add("acc_rain_doll", Category.ACCESSORY, "Juvia's Rain Doll", 0xFBFAF5, 0x23305C);
        add("acc_loke_shades", Category.ACCESSORY, "Loke's Sunglasses", 0x3D8FE0, 0x2E3240);
        add("acc_lucy_keys", Category.ACCESSORY, "Lucy's Key Ring", 0xE8BD45, 0xD5DBE6);
        add("acc_gray_necklace", Category.ACCESSORY, "Gray's Necklace", 0xD5DBE6, 0x4AA8EE);
        add("acc_mato_head", Category.ACCESSORY, "Mato's Pumpkin Head", 0xEE8A2A, 0x2F7A45);
    }

    private static void add(String id, Category category, String title, int primary, int secondary) {
        ALL.put(id, new Piece(id, category, title, 0xFF000000 | primary, 0xFF000000 | secondary));
    }

    public static boolean is(String id) {
        return id != null && ALL.containsKey(id);
    }
}
