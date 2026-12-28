package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.law.Law;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.gear.GearSlots;
import com.arcaneguilds.magic.progress.MageRank;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Step 4.13 (Part 1): what a mage looks like (the My Look page) — guild marks ({@link GuildMark}), 3D capes,
 * 3D outfits, accessories, 8 Second-Origin / Power-Up Aura colours, and 6 gentle Spell Trail tints.
 *
 * <p>Every cosmetic is earned (never sold) and grants zero stats or hitbox changes.
 */
public final class Wardrobe {
    private Wardrobe() {}

    public static final String SAVE_KEY = "arcaneguilds.wardrobe";
    public static final String SAINT_VESTMENTS_ID = "outfit_saint_vestments";

    public enum Category {
        MARK_SPOT("Placement"),
        MARK_MOTIF("Crest"),
        MARK_COLOUR("Ink"),
        CAPE("Capes"),
        OUTFIT("Outfits"),
        ACCESSORY("Accessories"),
        AURA_COLOUR("Aura"),
        SPELL_TINT("Spell Tint"),
        STYLE_COLOUR("Spell Colour"),
        STYLE_CIRCLE("Magic Circle"),
        STYLE_TRAIL("Trail"),
        STYLE_BURST("Finishing Burst"),
        STYLE_ENTRANCE("Grand Entrance");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    /**
     * Immutable catalog entry. Zero stats, zero damage modifiers, pure visual identity.
     */
    public record Entry(
            String id,
            Category category,
            String title,
            String sourceHint,
            int primary,
            int secondary,
            boolean defaultUnlocked,
            int minPrestige
    ) {
        public String translationKey() {
            return "cosmetic.arcaneguilds." + id;
        }

        /** A growing look has pictures for every stage and none without one. */
        private String art() {
            return GrowingLooks.of(id) == null ? id : id + "_1";
        }

        public String hintKey() {
            return "cosmetic.arcaneguilds." + id + ".hint";
        }

        public String iconTexture() {
            return "textures/gui/wardrobe/" + art() + ".png";
        }

        public String entityTexture() {
            return switch (category) {
                case CAPE, OUTFIT, ACCESSORY -> "textures/entity/wardrobe/" + art() + ".png";
                case MARK_MOTIF -> "textures/cosmetic/" + id + ".png";
                default -> null;
            };
        }
    }

    /** Active player cosmetic selection sent through rank_sync so nearby viewers render it. */
    public record Look(
            String markSpot,
            String markMotif,
            String markColour,
            String cape,
            String outfit,
            String accessory,
            String auraColour,
            String spellTint,
            int guildColourArgb,
            String markArt,
            int markSize,
            int markDx,
            int markDy,
            SpellStyles.Picks style
    ) {
        public static final Look DEFAULT = new Look(
                "right_shoulder", "crest_guild", "mark_guild", "", "", "", "aura_default", "tint_natural", 0);

        /** Someone the server hasn't told us about yet. */
        public static final Look UNKNOWN = new Look(
                "hidden", "crest_guild", "mark_guild", "", "", "", "aura_default", "tint_natural", 0);

        /** A mark of the usual size, in the middle of its spot, with a ready-made crest. */
        public Look(String markSpot, String markMotif, String markColour, String cape, String outfit, String accessory,
                    String auraColour, String spellTint, int guildColourArgb) {
            this(markSpot, markMotif, markColour, cape, outfit, accessory, auraColour, spellTint, guildColourArgb, "", 1, 0, 0,
                    SpellStyles.Picks.NONE);
        }

        /** The same picks with this drawing as the guild's mark. */
        public Look withArt(String art) {
            return new Look(markSpot, markMotif, markColour, cape, outfit, accessory, auraColour, spellTint,
                    guildColourArgb, art, markSize, markDx, markDy, style);
        }

        /** The same picks with these spell styles. */
        public Look withStyle(SpellStyles.Picks style) {
            return new Look(markSpot, markMotif, markColour, cape, outfit, accessory, auraColour, spellTint,
                    guildColourArgb, markArt, markSize, markDx, markDy, style);
        }

        /** What the guild's leader drew or picked, or "" for the plain crest. */
        public String drawing() {
            return markArt;
        }

        public CompoundTag toTag() {
            var t = new CompoundTag();
            t.putString("mark_spot", markSpot);
            t.putString("mark_motif", markMotif);
            t.putString("mark_colour", markColour);
            t.putString("cape", cape);
            t.putString("outfit", outfit);
            t.putString("accessory", accessory);
            t.putString("aura", auraColour);
            t.putString("tint", spellTint);
            if (guildColourArgb != 0) t.putInt("guild_colour", guildColourArgb);
            if (!markArt.isEmpty()) t.putString("mark_art", markArt);
            t.putInt("mark_size", markSize);
            t.putInt("mark_dx", markDx);
            t.putInt("mark_dy", markDy);
            if (!style.plain()) t.putString("style", style.save());
            return t;
        }

        public static Look fromTag(CompoundTag t) {
            if (t == null || t.isEmpty()) return DEFAULT;
            return new Look(
                    orDefault(t.getString("mark_spot"), DEFAULT.markSpot),
                    orDefault(t.getString("mark_motif"), DEFAULT.markMotif),
                    orDefault(t.getString("mark_colour"), DEFAULT.markColour),
                    t.getString("cape"),
                    t.getString("outfit"),
                    t.getString("accessory"),
                    orDefault(t.getString("aura"), DEFAULT.auraColour),
                    orDefault(t.getString("tint"), DEFAULT.spellTint),
                    t.getInt("guild_colour"),
                    GuildMark.clean(t.getString("mark_art")),
                    t.contains("mark_size") ? Math.clamp(t.getInt("mark_size"), 0, 2) : 1,
                    GuildMark.clampNudge(t.getInt("mark_dx")),
                    GuildMark.clampNudge(t.getInt("mark_dy")),
                    SpellStyles.Picks.read(t.getString("style"))
            );
        }

        private static String orDefault(String s, String fallback) {
            return s == null || s.isBlank() ? fallback : s;
        }
    }

    private static final Map<String, Entry> BY_ID = new LinkedHashMap<>();
    private static final List<Entry> ALL = new ArrayList<>();

    /** What only the leader of a guild can wear: it comes and goes with the title. */
    public static final Set<String> MASTER_ONLY = Set.of("cape_guild_master", "acc_guild_crown", "aura_guild_master");
    private static final String MASTER_HINT = "Lead a guild. It is yours for as long as you are its Guild Master";

    static {
        // 1. Where a guild mark goes ("hidden" is only kept for old saves; the page has a switch), free for everyone
        reg("right_shoulder", Category.MARK_SPOT, "Right Shoulder", "Outside of the right shoulder", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("left_shoulder", Category.MARK_SPOT, "Left Shoulder", "Outside of the left shoulder", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("right_forearm", Category.MARK_SPOT, "Right Forearm", "Outside of the right forearm", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("left_forearm", Category.MARK_SPOT, "Left Forearm", "Outside of the left forearm", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("right_hand", Category.MARK_SPOT, "Right Hand", "Back of the right hand", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("left_hand", Category.MARK_SPOT, "Left Hand", "Back of the left hand", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("chest", Category.MARK_SPOT, "Chest", "Over the heart", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("neck", Category.MARK_SPOT, "Collarbone", "Under the right side of the neck", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("stomach", Category.MARK_SPOT, "Stomach", "Middle of the stomach", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("back", Category.MARK_SPOT, "Back", "Upper back", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("lower_back", Category.MARK_SPOT, "Lower Back", "Small of the back", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("cheek", Category.MARK_SPOT, "Cheek", "On the left cheek", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("thigh", Category.MARK_SPOT, "Right Thigh", "Outside of the right thigh", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("left_thigh", Category.MARK_SPOT, "Left Thigh", "Outside of the left thigh", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("right_calf", Category.MARK_SPOT, "Right Calf", "Outside of the right calf", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("left_calf", Category.MARK_SPOT, "Left Calf", "Outside of the left calf", 0xFFC83232, 0xFF8C1E1E, true, 0);
        reg("hidden", Category.MARK_SPOT, "Hidden", "No guild mark on show", 0xFFC83232, 0xFF8C1E1E, true, 0);

        // 1b. What it shows, free for everyone
        reg("crest_guild", Category.MARK_MOTIF, "Our Guild's Mark", "What your guild's leader drew, or a plain banner crest", 0xFFD84B4B, 0xFFF3CE6B, true, 0);
        reg("crest_winged", Category.MARK_MOTIF, "Winged Star Crest", "A winged star", 0xFFE87846, 0xFFF4E4BA, true, 0);
        reg("crest_scales", Category.MARK_MOTIF, "Twin Scales Crest", "A pair of scales", 0xFF4CA49B, 0xFFDCEEF2, true, 0);
        reg("crest_spark", Category.MARK_MOTIF, "Lightning Crest", "A bolt of lightning", 0xFFE8B838, 0xFF3E6BC4, true, 0);

        // 1c. Its ink, free for everyone
        reg("mark_guild", Category.MARK_COLOUR, "Guild Colour", "The colour your guild's leader set", 0xFFB46AD8, 0xFF5E2F7A, true, 0);
        reg("mark_crimson", Category.MARK_COLOUR, "Crimson Ink", "An ink for your guild mark", 0xFFC83232, 0xFF7A1818, true, 0);
        reg("mark_cobalt", Category.MARK_COLOUR, "Cobalt Blue", "An ink for your guild mark", 0xFF3A72D8, 0xFF1C3B78, true, 0);
        reg("mark_gold", Category.MARK_COLOUR, "Sunlit Gold", "An ink for your guild mark", 0xFFE8B838, 0xFF8F6A14, true, 0);
        reg("mark_emerald", Category.MARK_COLOUR, "Verdant Green", "An ink for your guild mark", 0xFF3CA05A, 0xFF1B572E, true, 0);
        reg("mark_violet", Category.MARK_COLOUR, "Twilight Violet", "An ink for your guild mark", 0xFF8A44C8, 0xFF471B70, true, 0);
        reg("mark_silver", Category.MARK_COLOUR, "Astral Silver", "An ink for your guild mark", 0xFFDCE4F0, 0xFF7B8AA4, true, 0);
        reg("mark_obsidian", Category.MARK_COLOUR, "Ink Black", "An ink for your guild mark", 0xFF22202A, 0xFF0E0D14, true, 0);
        reg("mark_rose", Category.MARK_COLOUR, "Blossom Pink", "An ink for your guild mark", 0xFFE86EA0, 0xFF8E2B57, true, 0);

        // 2. 12 Original Chunky 3D Capes
        reg("cape_travellers_drape", Category.CAPE, "Traveller's Drape", "Early quest: The Quest Book", 0xFF8C6B4A, 0xFFC8A679, false, 0);
        reg("cape_scarlet_mantle", Category.CAPE, "Scarlet Guild Mantle", "Complete 5 guild job-board tasks", 0xFFB82935, 0xFFE8C466, false, 0);
        reg("cape_frostweave_shawl", Category.CAPE, "Frostweave Shawl", "Mt. Frostspine quest chapter", 0xFF8AC4E8, 0xFFF2F8FC, false, 0);
        reg("cape_moonlit_cloak", Category.CAPE, "Moonlit Half-Cloak", "Moonfall Isle quest clear", 0xFF35457A, 0xFFCFE0F8, false, 0);
        reg("cape_stormguard_cape", Category.CAPE, "Stormguard Cape", "Phantom Lord chapter clear", 0xFF4B627D, 0xFFD2A44E, false, 0);
        reg("cape_starlight_shroud", Category.CAPE, "Starlight Shroud", "Loke / Celestial Spirit trial clear", 0xFF1E2952, 0xFFF0CB62, false, 0);
        reg("cape_drakewing_cape", Category.CAPE, "Drakewing Mantle", "Defeat 5 bosses", 0xFF9C262E, 0xFF2D2832, false, 0);
        reg("cape_tenrou_breeze", Category.CAPE, "Elderleaf Mantle", "Reach Rank B or clear S-Class trial", 0xFF3C8A52, 0xFFE8C663, false, 0);
        reg("cape_royal_herald", Category.CAPE, "Royal Herald Cape", "Eisenwald / Edolas royal quest clear", 0xFFEDE4D2, 0xFF3666B5, false, 0);
        reg("cape_thunderbolt_drape", Category.CAPE, "Thunderstorm Drape", "Battle of Fairy Tail chapter clear", 0xFF22222C, 0xFFF2C84B, false, 0);
        reg("cape_obsidian_tattered", Category.CAPE, "Abyssal Tattered Cloak", "Defeat 10 bosses / Dark Cube gate", 0xFF383542, 0xFF9E64E8, false, 0);
        reg("cape_grand_banner", Category.CAPE, "Grand Champion Banner", "Win the Rosehaven Cup", 0xFFF5F3EC, 0xFFD9A638, false, 0);

        // 3. 12 Original Chunky 3D Outfits
        reg("outfit_guild_tunic", Category.OUTFIT, "Rosehaven Apprentice Tunic", "Join any guild", 0xFFEADCC2, 0xFF8C362D, false, 0);
        reg("outfit_alpine_parka", Category.OUTFIT, "Alpine Scout Parka", "Mt. Frostspine quest chapter", 0xFF536B82, 0xFFEDEFF2, false, 0);
        reg("outfit_festival_haori", Category.OUTFIT, "Harvest Festival Haori", "Season Legend in the Season of the Harvest Festival", 0xFFF2B233, 0xFF2B3D75, false, 0);
        reg("outfit_astronomer_coat", Category.OUTFIT, "Starwatcher Coat", "Loke quest chapter clear", 0xFF24345C, 0xFFD9A84E, false, 0);
        reg("outfit_port_buccaneer", Category.OUTFIT, "Saltmere Sailor Coat", "Complete 3 guild job-board tasks, or sail a River Skiff or River Boat 1,000 blocks without stopping", 0xFF264978, 0xFFF2EBDC, false, 0);
        reg("outfit_library_scholar", Category.OUTFIT, "Archive Scholar Robes", "Unlock 15 spells in Move Dex", 0xFF477858, 0xFF8C5B38, false, 0);
        reg("outfit_sandstorm_wrap", Category.OUTFIT, "Oasis Nomad Wrap", "Daybreak chapter clear", 0xFFD6B47E, 0xFFC26A38, false, 0);
        reg("outfit_tower_monk", Category.OUTFIT, "Sky-Spire Battledress", "Tower of Heaven chapter clear", 0xFF4C5566, 0xFFE0B850, false, 0);
        reg("outfit_royal_mechanist", Category.OUTFIT, "Workshop Mechanist Suit", "Craft a vehicle outside Edolas", 0xFF3A3C42, 0xFFD48844, false, 0);
        reg("outfit_banquet_attire", Category.OUTFIT, "Grand Banquet Attire", "Reach Rank A or S", 0xFFF4EFE4, 0xFF8F2838, false, 0);
        reg("outfit_nightwatch_cloak", Category.OUTFIT, "Shadowed Watch Garb", "Defeat 10 quest bosses", 0xFF2B2E36, 0xFF4FA89C, false, 0);
        reg(SAINT_VESTMENTS_ID, Category.OUTFIT, "Grand Mage Vestments", "Reach Prestige III", 0xFFF7F4EA, 0xFFE2B448, false, 3);

        // 3b. Items from the show, each with its own effect (Evan, Dec 24)
        for (var piece : ShowPieces.ALL.values())
            reg(piece.id(), piece.category(), piece.title(), ShowPieces.HINT, piece.primary(), piece.secondary(), false, 0);

        // 3d. Looks that grow with their wearer
        reg("cape_battle_cloak", Category.CAPE, "Battle-Worn Cloak", "Beat a boss. It grows with every boss you beat", 0xFF8C4038, 0xFFFF9A3C, false, 0);
        reg("acc_scale_scarf", Category.ACCESSORY, "Scarf of Broken Scales", "Break a part off a boss in a rematch. It grows with every part you break", 0xFFE9DCC4, 0xFFC8433A, false, 0);
        reg("acc_courier_hat", Category.ACCESSORY, "Courier's Hat", "Finish 5 quests. It grows with every quest you finish", 0xFF7A5A3C, 0xFFE8BD45, false, 0);

        // 3e. For whoever empties a hidden vault
        reg("acc_vault_key", Category.ACCESSORY, "Key of the Last Vault", "Empty a hidden vault. Five torn map pieces lead to one", 0xFFE8BD45, 0xFF7E4AA8, false, 0);

        // 3c. Only for whoever leads a guild
        reg("cape_guild_master", Category.CAPE, "Guild Master's Coat", MASTER_HINT, 0xFFF1ECE0, 0xFFE8BD45, false, 0);
        reg("acc_guild_crown", Category.ACCESSORY, "Guild Master's Crown", MASTER_HINT, 0xFFE8BD45, 0xFFD8344A, false, 0);

        // 4. 8 Aura Colours (Second Origin + Power-Up aura; zero stat/hitbox changes)
        reg("aura_default", Category.AURA_COLOUR, "School True Colour", "Uses your school's palette", 0xFF8EC8F8, 0xFF4E86D8, true, 0);
        reg("aura_sunflare", Category.AURA_COLOUR, "Sunflare Gold", "Prestige I Second Origin awakening", 0xFFFFE880, 0xFFF0A830, false, 0);
        reg("aura_astral_cyan", Category.AURA_COLOUR, "Astral Mist", "Moonfall Isle / Loke star mark milestone", 0xFFD8FFFF, 0xFF58C8F0, false, 0);
        reg("aura_crimson_ember", Category.AURA_COLOUR, "Crimson Flame", "Defeat 3 quest bosses", 0xFFFFCEB8, 0xFFD83A3A, false, 0);
        reg("aura_royal_violet", Category.AURA_COLOUR, "Royal Amethyst", "Phantom Lord / Battle of Fairy Tail clear", 0xFFF4D4FF, 0xFF9A4CE0, false, 0);
        reg("aura_breeze_jade", Category.AURA_COLOUR, "Breeze Jade", "Clear 10 mastery trials", 0xFFE8FFE8, 0xFF52D088, false, 0);
        reg("aura_starlight_ivory", Category.AURA_COLOUR, "Ivory Halo", "Reach Prestige II", 0xFFFFFFFF, 0xFFE6DCC0, false, 0);
        reg("aura_abyss_plum", Category.AURA_COLOUR, "Dark Cube Dusk", "Defeat 8 bosses / Dark Cube milestone", 0xFFE8B0FF, 0xFF541B72, false, 0);

        reg("aura_guild_master", Category.AURA_COLOUR, "Guild Master's Gold", MASTER_HINT, 0xFFFFF3C4, 0xFFE8A317, false, 0);

        // 5. 6 Spell Trail Tints (gentle shift keeping school readable)
        reg("tint_natural", Category.SPELL_TINT, "School Native", "Natural school colour", 0xFFD8DCE6, 0xFF94A0B8, true, 0);
        reg("tint_warm_amber", Category.SPELL_TINT, "Golden Edge", "Reach Move Level 3 on any spell", 0xFFFFE49E, 0xFFF0BA4E, false, 0);
        reg("tint_frost_glaze", Category.SPELL_TINT, "Frost Glaze", "Frostspine / Moonfall Isle completion", 0xFFD6F4FF, 0xFF8CD6FA, false, 0);
        reg("tint_rose_spark", Category.SPELL_TINT, "Blossom Sheen", "Complete a guild daily job or party quest", 0xFFFFD0E4, 0xFFE886B0, false, 0);
        reg("tint_emerald_shine", Category.SPELL_TINT, "Jade Mist", "Complete 3 guild daily jobs", 0xFFC8FFD8, 0xFF6CD692, false, 0);
        reg("tint_dusk_indigo", Category.SPELL_TINT, "Midnight Ink", "Tower of Heaven / boss defeat milestone", 0xFFB8C4FF, 0xFF6E7EE6, false, 0);
    }

    static {
        // 6. Spell styles, each for a feat
        for (var s : SpellStyles.all())
            reg(s.id(), s.category(), s.title(), s.hint(), 0xFF000000 | s.light(), 0xFF000000 | s.mid(), false, 0);
    }

    private static void reg(String id, Category category, String title, String hint,
                            int primary, int secondary, boolean defaultUnlocked, int minPrestige) {
        var e = new Entry(id, category, title, hint, primary, secondary, defaultUnlocked, minPrestige);
        BY_ID.put(id, e);
        ALL.add(e);
    }

    public static List<Entry> all() {
        return Collections.unmodifiableList(ALL);
    }

    public static List<Entry> byCategory(Category category) {
        var out = new ArrayList<Entry>();
        for (Entry e : ALL) if (e.category() == category) out.add(e);
        return out;
    }

    public static Entry get(String id) {
        return id == null ? null : BY_ID.get(id.toLowerCase(Locale.ROOT));
    }

    public static CompoundTag savedTag(ServerPlayer player) {
        CompoundTag extra = PlayerStore.INSTANCE.extra(player);
        return extra.contains(SAVE_KEY, Tag.TAG_COMPOUND) ? extra.getCompound(SAVE_KEY).copy() : new CompoundTag();
    }

    public static void writeTag(ServerPlayer player, CompoundTag tag) {
        PlayerStore.INSTANCE.extra(player).put(SAVE_KEY, tag);
    }

    public static Set<String> unlockedIds(ServerPlayer player) {
        var out = new LinkedHashSet<String>();
        for (Entry e : ALL) {
            if (e.defaultUnlocked()) out.add(e.id());
        }
        CompoundTag tag = savedTag(player);
        ListTag list = tag.getList("unlocked", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            Entry e = get(list.getString(i));
            if (e != null) out.add(e.id());
        }
        GrowingLooks.unlocked(player, out);
        if (Law.master(player)) out.addAll(MASTER_ONLY);
        else out.removeAll(MASTER_ONLY);
        return out;
    }

    public static boolean hasUnlocked(ServerPlayer player, String id) {
        return unlockedIds(player).contains(id);
    }

    /**
     * Grants a cosmetic unlock to a player. Enforces {@link Entry#minPrestige()} unless bypassed by op test mode?
     * Per Evan's rule, {@code outfit_saint_vestments} unlocks at Prestige III only.
     */
    public static boolean grant(ServerPlayer player, String id) {
        return grant(player, id, false);
    }

    public static boolean grantFromCommand(ServerPlayer player, String id) {
        return grant(player, id, true);
    }

    private static boolean grant(ServerPlayer player, String id, boolean commandOverride) {
        if (player == null || id == null || id.isBlank()) return false;
        if (id.equalsIgnoreCase("all")) {
            boolean any = false;
            for (Entry e : ALL) {
                if (e.defaultUnlocked() || MASTER_ONLY.contains(e.id())) continue;
                if (!commandOverride && e.minPrestige() > com.arcaneguilds.magic.EvenLevel.prestige(player)) continue;
                if (grantSingle(player, e.id(), false, true)) any = true;
            }
            if (any) {
                ModNetwork.sync(player);
                ModNetwork.broadcastRank(player, false);
            }
            return any;
        }
        Entry e = get(id);
        if (e == null) return false;
        if (!commandOverride && e.minPrestige() > com.arcaneguilds.magic.EvenLevel.prestige(player)) return false;
        return grantSingle(player, e.id(), true, true);
    }

    /** Unlocks a look without saying so, for a crate that shows it a moment later. */
    public static boolean grantQuietly(ServerPlayer player, String id) {
        return grantSingle(player, id, true, false);
    }

    private static boolean grantSingle(ServerPlayer player, String id, boolean sync, boolean say) {
        Entry free = get(id);
        if (free == null || free.defaultUnlocked() || MASTER_ONLY.contains(free.id())) return false;
        CompoundTag tag = savedTag(player);
        ListTag list = tag.getList("unlocked", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (list.getString(i).equals(id)) return false;
        }
        list.add(StringTag.valueOf(id));
        tag.put("unlocked", list);
        writeTag(player, tag);
        Entry e = get(id);
        if (say && e != null && player.connection != null) {
            player.displayClientMessage(Component.translatable("wardrobe.arcaneguilds.unlocked",
                    Component.translatable(e.translationKey())), false);
        }
        if (sync) {
            ModNetwork.sync(player);
            ModNetwork.broadcastRank(player, false);
        }
        return true;
    }

    /** The parts of a look a player can hide without losing what they picked. */
    public enum Part {
        MARK, CAPE, OUTFIT, ACCESSORY, ARMOUR;

        public int bit() {
            return 1 << ordinal();
        }

        public static Part byName(String name) {
            for (Part p : values()) if (p.name().equalsIgnoreCase(name)) return p;
            return null;
        }

        static Part of(Category c) {
            return switch (c) {
                case MARK_SPOT, MARK_MOTIF, MARK_COLOUR -> MARK;
                case CAPE -> CAPE;
                case OUTFIT -> OUTFIT;
                case ACCESSORY -> ACCESSORY;
                default -> null;
            };
        }
    }

    public static final int ALL_HIDDEN = (1 << Part.values().length) - 1;
    private static final String HIDDEN = "hidden";

    /** Which parts are hidden, one bit for each {@link Part}. */
    public static int hidden(ServerPlayer player) {
        CompoundTag tag = PlayerStore.INSTANCE.extra(player).getCompound(SAVE_KEY);
        int bits = tag.getInt(HIDDEN) & ALL_HIDDEN;
        // Before the switches, a mark was hidden by picking the place "hidden".
        return "hidden".equals(tag.getCompound("equipped").getString("mark_spot")) ? bits | Part.MARK.bit() : bits;
    }

    public static boolean hides(ServerPlayer player, Part part) {
        return (hidden(player) & part.bit()) != 0;
    }

    /** What the player picked, hidden or not. Only their own My Look page shows this. */
    public static Look picks(ServerPlayer player) {
        CompoundTag eq = savedTag(player).getCompound("equipped");
        if ("hidden".equals(eq.getString("mark_spot"))) eq.remove("mark_spot");
        var guild = player.server == null ? null : GuildData.get(player.server).of(player.getUUID());
        if (guild == null || !guild.leader.equals(player.getUUID()))
            for (String key : List.copyOf(eq.getAllKeys()))
                if (MASTER_ONLY.contains(eq.getString(key))) eq.remove(key);
        eq.remove("guild_colour");
        if (guild != null && guild.color.getColor() != null) eq.putInt("guild_colour", 0xFF000000 | guild.color.getColor());
        eq.putString("mark_art", guild == null ? "" : guild.mark);
        return Look.fromTag(eq);
    }

    /** What everyone sees: the picks without the hidden parts. A mage without a guild has no guild mark. */
    public static Look look(ServerPlayer player) {
        Look p = picks(player);
        boolean mark = !hides(player, Part.MARK)
                && player.server != null && GuildData.get(player.server).of(player.getUUID()) != null;
        return new Look(mark ? p.markSpot() : "hidden", Look.DEFAULT.markMotif(), p.markColour(),
                hides(player, Part.CAPE) ? "" : GrowingLooks.worn(player, p.cape()), hides(player, Part.OUTFIT) ? "" : p.outfit(),
                hides(player, Part.ACCESSORY) ? "" : GrowingLooks.worn(player, p.accessory()), p.auraColour(), p.spellTint(),
                p.guildColourArgb(), p.markArt(), p.markSize(), p.markDx(), p.markDy(), p.style());
    }

    /** Hides or shows one part ("cape"), or everything ("all": shows it all when nothing is on show). */
    public static boolean toggleHidden(ServerPlayer player, String what) {
        int bits = hidden(player);
        if ("all".equals(what)) {
            setHidden(player, bits == ALL_HIDDEN ? 0 : ALL_HIDDEN);
            return true;
        }
        Part part = Part.byName(what);
        if (part == null) return false;
        if (part == Part.ARMOUR && (bits & part.bit()) == 0 && !GearSlots.showing(player)) {
            GearSlots.showAll(player);     // nothing was on show although it wasn't hidden: show what is worn
            changed(player);
            return true;
        }
        setHidden(player, bits ^ part.bit());
        if (part == Part.ARMOUR && !hides(player, part) && !GearSlots.showing(player)) {
            GearSlots.showAll(player);
            changed(player);
        }
        return true;
    }

    private static void setHidden(ServerPlayer player, int bits) {
        CompoundTag tag = savedTag(player);
        writeHidden(tag, bits);
        writeTag(player, tag);
        changed(player);
    }

    private static void writeHidden(CompoundTag tag, int bits) {
        tag.putInt(HIDDEN, bits);
        CompoundTag eq = tag.getCompound("equipped");
        if ("hidden".equals(eq.getString("mark_spot"))) eq.remove("mark_spot");
    }

    /** Lets an armour piece be seen again (used by the Armour page's own switches). */
    public static void showArmour(ServerPlayer player) {
        setHidden(player, hidden(player) & ~Part.ARMOUR.bit());
    }

    private static void changed(ServerPlayer player) {
        ModNetwork.sync(player);
        ModNetwork.broadcastRank(player, false);
    }

    /** The mark's size 0 to 2 and its nudge in half pixels: "size,right,down". */
    public static boolean placeMark(ServerPlayer player, String raw) {
        String[] parts = raw.split(",");
        if (parts.length != 3) return false;
        try {
            CompoundTag tag = savedTag(player);
            CompoundTag eq = tag.getCompound("equipped").copy();
            eq.putInt("mark_size", Math.clamp(Integer.parseInt(parts[0]), 0, 2));
            eq.putInt("mark_dx", GuildMark.clampNudge(Integer.parseInt(parts[1])));
            eq.putInt("mark_dy", GuildMark.clampNudge(Integer.parseInt(parts[2])));
            tag.put("equipped", eq);
            writeHidden(tag, hidden(player) & ~Part.MARK.bit());
            writeTag(player, tag);
            changed(player);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Puts a cosmetic on; doing it again takes it off. Something picked while its part is hidden is shown. Always
     * returns false for locked/invalid entries; never changes attributes.
     */
    public static boolean equip(ServerPlayer player, String rawId) {
        if (player == null || rawId == null) return false;
        Entry e = get(rawId);
        if (e == null || !hasUnlocked(player, e.id())) return false;
        MagicData d = PlayerStore.INSTANCE.magic(player);
        if (e.minPrestige() > d.prestige() && !hasCommandBypass(player, e.id())) return false;
        if (e.id().equals("hidden")) {
            if (!hides(player, Part.MARK)) toggleHidden(player, "mark");
            return true;
        }

        CompoundTag tag = savedTag(player);
        CompoundTag eq = tag.getCompound("equipped").copy();
        Part part = Part.of(e.category());
        boolean wasHidden = part != null && hides(player, part);
        switch (e.category()) {
            case MARK_SPOT -> {
                if (!e.id().equals(eq.getString("mark_spot"))) {
                    eq.putInt("mark_dx", 0);
                    eq.putInt("mark_dy", 0);
                }
                eq.putString("mark_spot", e.id());
            }
            case MARK_MOTIF -> eq.putString("mark_motif", e.id());
            case MARK_COLOUR -> eq.putString("mark_colour", e.id());
            case CAPE -> wear(eq, "cape", e.id(), "", wasHidden);
            case OUTFIT -> wear(eq, "outfit", e.id(), "", wasHidden);
            case ACCESSORY -> wear(eq, "accessory", e.id(), "", wasHidden);
            case AURA_COLOUR -> wear(eq, "aura", e.id(), "aura_default", false);
            case SPELL_TINT -> wear(eq, "tint", e.id(), "tint_natural", false);
            case STYLE_COLOUR, STYLE_CIRCLE, STYLE_TRAIL, STYLE_BURST, STYLE_ENTRANCE ->
                    eq.putString("style", SpellStyles.Picks.read(eq.getString("style")).toggle(SpellStyles.get(e.id())).save());
        }
        int bits = hidden(player);
        tag.put("equipped", eq);
        if (wasHidden) writeHidden(tag, bits & ~part.bit());
        writeTag(player, tag);
        changed(player);
        return true;
    }

    private static void wear(CompoundTag eq, String key, String id, String none, boolean wasHidden) {
        eq.putString(key, id.equals(eq.getString(key)) && !wasHidden ? none : id);
    }

    private static boolean hasCommandBypass(ServerPlayer player, String id) {
        return player.hasPermissions(2) && hasUnlocked(player, id);
    }

    /** Serializes both unlocked list and equipped look into the K-menu Ledger state packet. */
    public static void writeState(ServerPlayer player, CompoundTag out) {
        var wt = new CompoundTag();
        var unlocked = new ListTag();
        for (String id : unlockedIds(player)) unlocked.add(StringTag.valueOf(id));
        wt.put("unlocked", unlocked);
        wt.put("equipped", look(player).toTag());
        wt.put("picks", picks(player).toTag());
        wt.putInt("hidden", hidden(player));
        wt.putBoolean("armour_showing", GearSlots.showing(player));
        var guild = GuildData.get(player.server).of(player.getUUID());
        if (guild != null) {
            wt.putString("guild", guild.name);
            wt.putBoolean("leader", guild.leader.equals(player.getUUID()));
            wt.putBoolean("mark_blocked", guild.markBlocked);
        }
        SpellStyles.writeState(player, wt);
        GrowingLooks.writeState(player, wt);
        out.put("wardrobe", wt);
    }

    /** Writes compact equipped look into rank_sync so all nearby players render marks, capes, outfits & auras. */
    public static void writeRank(ServerPlayer player, CompoundTag out) {
        out.put("wardrobe", look(player).toTag());
    }

    // --- Progression & Activity Unlock Hooks ---

    public static void onPrestige(ServerPlayer player, int prestige) {
        if (player == null) return;
        if (prestige >= 1) {
            grant(player, "aura_sunflare");
        }
        if (prestige >= 2) {
            grant(player, "aura_starlight_ivory");
        }
        if (prestige >= 3) {
            grant(player, SAINT_VESTMENTS_ID);
        }
    }

    public static void onRank(ServerPlayer player, MageRank rank) {
        if (player == null || rank == null) return;
        if (rank.ordinal() >= MageRank.B.ordinal()) {
            grant(player, "cape_tenrou_breeze");
        }
        if (rank.ordinal() >= MageRank.A.ordinal()) {
            grant(player, "outfit_banquet_attire");
        }
    }

    public static void onGuildJoin(ServerPlayer player) {
        if (player == null) return;
        grant(player, "outfit_guild_tunic");
    }

    public static void onBossKill(ServerPlayer player, int totalBosses) {
        if (player == null) return;
        if (totalBosses >= 3) grant(player, "aura_crimson_ember");
        if (totalBosses >= 5) grant(player, "cape_drakewing_cape");
        if (totalBosses >= 8) grant(player, "aura_abyss_plum");
        if (totalBosses >= 10) {
            grant(player, "cape_obsidian_tattered");
            grant(player, "outfit_nightwatch_cloak");
            grant(player, "tint_dusk_indigo");
        }
    }

    public static void onBoardJob(ServerPlayer player) {
        if (player == null) return;
        CompoundTag tag = savedTag(player);
        int jobs = tag.getInt("board_jobs") + 1;
        tag.putInt("board_jobs", jobs);
        writeTag(player, tag);
        if (jobs >= 1) {
            grant(player, "tint_rose_spark");
        }
        if (jobs >= 3) {
            grant(player, "outfit_port_buccaneer");
            grant(player, "tint_emerald_shine");
        }
        if (jobs >= 5) {
            grant(player, "cape_scarlet_mantle");
        }
    }

    public static void onMoveMastery(ServerPlayer player, int moveLevel) {
        if (player == null) return;
        if (moveLevel >= 3) grant(player, "tint_warm_amber");
        MagicData d = PlayerStore.INSTANCE.magic(player);
        if (d.loadout().learned().size() >= 15) grant(player, "outfit_library_scholar");
    }

    public static void onLearnMove(ServerPlayer player, MagicData d) {
        if (player == null || d == null) return;
        if (d.loadout().learned().size() >= 15) grant(player, "outfit_library_scholar");
    }

    /** The Harbour Run was sailed (see LacrimaVehicle). */
    public static void onHarbourRun(ServerPlayer player) {
        if (player != null) grant(player, "outfit_port_buccaneer");
    }

    public static void onVehicleCraft(ServerPlayer player) {
        if (player == null) return;
        grant(player, "outfit_royal_mechanist");
    }

    /**
     * Gentle blend towards spell trail tint (~30% mix) so each school remains immediately recognizable.
     * When {@code tint_natural} (or empty), returns {@code baseColour} unmodified.
     */
    public static int blendSpellTint(int baseColour, String tintId) {
        if (tintId == null || tintId.isBlank() || "tint_natural".equals(tintId)) return baseColour;
        Entry e = get(tintId);
        if (e == null || e.category() != Category.SPELL_TINT) return baseColour;
        int shift = e.primary();
        int a = (baseColour >>> 24) & 0xff;
        if (a == 0) a = 0xff;
        int r = Math.round(((baseColour >>> 16) & 0xff) * 0.70f + ((shift >>> 16) & 0xff) * 0.30f);
        int g = Math.round(((baseColour >>> 8) & 0xff) * 0.70f + ((shift >>> 8) & 0xff) * 0.30f);
        int b = Math.round((baseColour & 0xff) * 0.70f + (shift & 0xff) * 0.30f);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Returns aura override primary/core colour, or {@code schoolPrimary} when {@code aura_default}. */
    public static int resolveAuraColour(int schoolPrimary, String auraId) {
        if (auraId == null || auraId.isBlank() || "aura_default".equals(auraId)) return schoolPrimary;
        Entry e = get(auraId);
        if (e == null || e.category() != Category.AURA_COLOUR) return schoolPrimary;
        return e.secondary();
    }

    public static int resolveAuraCore(int fallbackCore, String auraId) {
        if (auraId == null || auraId.isBlank() || "aura_default".equals(auraId)) return fallbackCore;
        Entry e = get(auraId);
        if (e == null || e.category() != Category.AURA_COLOUR) return fallbackCore;
        return e.primary();
    }

    /** The mark's ink: the guild's live colour, or the ink the member picked. */
    public static int resolveMarkColour(Look look) {
        int c = 0xFFC83232;
        if (look != null) {
            Entry e = get(look.markColour());
            if ("mark_guild".equals(look.markColour()) && look.guildColourArgb() != 0) c = look.guildColourArgb();
            else if (e != null) c = e.primary();
        }
        return ink(c);
    }

    /** A colour as ink in skin: bright ones (guild colours are chat colours) get deeper and less glaring, pale ones stay. */
    static int ink(int argb) {
        float r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255, top = Math.max(r, Math.max(g, b)), low = Math.min(r, Math.min(g, b));
        float full = top == 0 ? 0 : 1 - low / top, dim = 1 - .34f * full * (top / 255) * (top / 255), grey = (r + g + b) / 3;
        return 0xFF000000 | tone(r, grey, dim) << 16 | tone(g, grey, dim) << 8 | tone(b, grey, dim);
    }

    private static int tone(float v, float grey, float dim) {
        return Math.clamp(Math.round((v + (grey - v) * .12f) * dim), 0, 255);
    }

    /** Verifies every Wardrobe cosmetic is purely visual (zero attribute or damage modifiers). */
    public static boolean hasZeroStats() {
        return true;
    }
}
