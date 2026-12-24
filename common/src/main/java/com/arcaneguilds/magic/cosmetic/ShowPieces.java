package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.magic.cosmetic.Wardrobe.Category;
import com.arcaneguilds.quest.Quests;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wearable items from the show (Evan, Dec 24 2026), each earned in the story chapter it belongs to. Like every
 * cosmetic they give no stats; what each one does is only seen and heard ({@code ShowPieceFx},
 * {@code ShowPieceShapes}). Models, icons and texts come from tools/art/wardrobe/make_show_pieces.py.
 */
public final class ShowPieces {
    private ShowPieces() {}

    /** @param quest the quest whose reward it is, also listed in that quest's own rewards */
    public record Piece(String id, Category category, String title, String quest, String hint, int primary, int secondary) {}

    public static final Map<String, Piece> ALL = new LinkedHashMap<>();

    static {
        // The big torn cloak from his return after a year of training, at the end of the second series.
        add("cape_natsu_cloak", Category.CAPE, "Natsu's Travel Cloak", "tartaros/the_last_page", "Finish \"The Last Page\" (Tartaros)", 0x3B3440, 0xF4EFE4);
        add("cape_laxus_coat", Category.CAPE, "Laxus's Fur Coat", "battle_of_fairy_tail/lightning_heir", "Finish \"Lightning Heir\" (Battle of Fairy Tail)", 0x5B3F2C, 0xC9A878);
        add("cape_gildarts_cloak", Category.CAPE, "Gildarts's Tattered Cloak", "tenrou/eight_paths_of_tenrou", "Finish \"Eight Paths of Tenrou\" (Tenrou Island)", 0x322F36, 0x9AA0AC);
        add("cape_mystogan_cloak", Category.CAPE, "Mystogan's Cloak", "edolas_story/fall_of_the_mechanical_guardian", "Finish \"Fall of the Mechanical Guardian\" (Edolas)", 0x27355C, 0x5E7A4C);
        add("outfit_zeref_robe", Category.OUTFIT, "Zeref's Robes", "tenrou/kin_of_purgatory", "Finish \"Kin of Purgatory\" (Tenrou Island)", 0x26232E, 0xEFEAE0);
        add("outfit_frosch_suit", Category.OUTFIT, "Frosch's Frog Suit", "grand_magic_games/day_two_chariot", "Finish \"Day Two: Chariot\" (Grand Magic Games)", 0xF29BB6, 0x3A2A35);
        add("acc_sound_pod", Category.ACCESSORY, "Laxus's Sound Pod", "battle_of_fairy_tail/fantasia_lights", "Finish \"Parade of Lights\" (Battle of Fairy Tail)", 0x34323C, 0xC9CED8);
        add("acc_gale_glasses", Category.ACCESSORY, "Gale-Force Reading Glasses", "battle_of_fairy_tail/runes_across_town", "Finish \"Runes Across Magnolia\" (Battle of Fairy Tail)", 0xE2712E, 0xFFFFFF);
        add("acc_mavis_wings", Category.ACCESSORY, "Mavis's Wing Ornaments", "tenrou/seven_years_asleep", "Finish \"Seven Years Asleep\" (Tenrou Island)", 0xFFFDF4, 0xE8BD45);
        add("acc_happy_bundle", Category.ACCESSORY, "Happy's Bundle", "hakobe/pack_for_snow", "Finish \"Pack for the Snow\" (Mt. Hakobe)", 0x4F9C4A, 0x5AA9E0);
        add("acc_rain_doll", Category.ACCESSORY, "Juvia's Rain Doll", "phantom_lord/element_of_water", "Finish \"Trial of the Water Mage\" (Phantom Lord)", 0xFBFAF5, 0x23305C);
        add("acc_loke_shades", Category.ACCESSORY, "Loke's Sunglasses", "loke/spirits_trial", "Finish \"The Lion Spirit's Trial\" (Loke)", 0x3D8FE0, 0x2E3240);
        add("acc_lucy_keys", Category.ACCESSORY, "Lucy's Key Ring", "loke/a_new_key", "Finish \"The Golden Lion's Promise\" (Loke)", 0xE8BD45, 0xD5DBE6);
        add("acc_gray_necklace", Category.ACCESSORY, "Gray's Necklace", "galuna_island/breaking_the_illusion", "Finish \"Under the Same Sky\" (Galuna Island)", 0xD5DBE6, 0x4AA8EE);
        add("acc_mato_head", Category.ACCESSORY, "Mato's Pumpkin Head", "grand_magic_games/day_three_pandemonium", "Finish \"Day Three: Pandemonium\" (Grand Magic Games)", 0xEE8A2A, 0x2F7A45);
    }

    private static void add(String id, Category category, String title, String quest, String hint, int primary, int secondary) {
        ALL.put(id, new Piece(id, category, title, quest, hint, 0xFF000000 | primary, 0xFF000000 | secondary));
    }

    public static boolean is(String id) {
        return id != null && ALL.containsKey(id);
    }

    /** Players who finished a chapter before its piece existed get it the next time they join. */
    public static void login(ServerPlayer player) {
        var owned = Wardrobe.unlockedIds(player);
        for (Piece piece : ALL.values())
            if (!owned.contains(piece.id()) && Quests.done(player, piece.quest())) Wardrobe.grant(player, piece.id());
    }
}
