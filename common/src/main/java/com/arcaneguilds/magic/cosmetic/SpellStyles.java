package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.magic.cosmetic.Wardrobe.Category;
import com.arcaneguilds.quest.BossRematchRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Spell styles (Evan, Dec 27: coloured spells, "but I feel like we can be more creative"): how a mage's own spells look,
 * in four parts that mix freely. The colour, the magic circle, what trails behind a spell, and the burst when it finishes
 * a foe. Every one is earned with a feat, none is sold, and none changes what a spell does. A few colours react to what
 * happens to their mage. Black is left out: black flames belong to the God Slayers.
 */
public final class SpellStyles {
    private SpellStyles() {}

    /** What a mage has to do, counted from the day the styles came. */
    public enum Feat {
        FINISHED("Finish %d monsters with your magic"),
        NIGHT("Finish %d monsters with your magic at night"),
        PARTS("Break %d boss parts"),
        REMATCHES("Win %d boss rematches"),
        NIGHTMARES("Win %d Nightmare rematches"),
        TWISTS("Win rematches under %d different twists"),
        CLUTCH("Win %d rematches with less than a fifth of your health left"),
        CANNONS("Stop the Jupiter cannon at Phantom Lord"),
        FIVES("Upgrade %d pieces of armour to +5"),
        TENS("Upgrade %d pieces of armour to +10"),
        CLASHES("Win %d spell clashes"),
        DUELS("Win %d duels"),
        PANDEMONIUM("Beat all hundred monsters of Pandemonium"),
        HUNDRED("Beat all hundred monsters of Pandemonium in a single round"),
        LABYRINTH("Reach the end of the Sky Labyrinth %d times"),
        FLAWLESS("Beat all eight rooms of one Sky Labyrinth run"),
        HATCHED("Hatch a Mystery Egg");

        private final String tells;

        Feat(String tells) {
            this.tells = tells;
        }

        String hint(int need) {
            return String.format(Locale.ROOT, tells, need).replace(" 1 boss rematches", " a boss rematch")
                    .replace(" 1 Nightmare rematches", " a Nightmare rematch").replace(" 1 pieces of armour", " a piece of armour")
                    .replace(" 1 rematches", " a rematch").replace(" 1 spell clashes", " a spell clash")
                    .replace(" 1 times", "");
        }

        String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** How a colour behaves. */
    public enum Mood {
        STILL,
        /** Hotter and brighter the less health its mage has left. */
        HEALTH,
        /** Silver by day, deep blue full of stars at night. */
        NIGHT,
        /** Through all the colours. */
        RAINBOW
    }

    /** One part of a style. Colours use all three shades; the others show {@code mid} on their picture. */
    public record Style(String id, Category category, String title, Feat feat, int need, int light, int mid, int dark, Mood mood) {
        public String hint() {
            return feat.hint(need);
        }

        /** Its name without the kind: "petals" for "style_trail_petals". */
        public String shape() {
            return id.substring(id.indexOf('_', "style_".length()) + 1);
        }
    }

    private static final Map<String, Style> STYLES = new LinkedHashMap<>();

    static {
        colour("sakura", "Sakura Pink", Feat.FINISHED, 25, 0xFFF0F6, 0xFF7DB4, 0x8E2B62, Mood.STILL);
        colour("sea_glass", "Sea Glass", Feat.PARTS, 5, 0xEFFFF8, 0x4FE0BE, 0x146A6C, Mood.STILL);
        colour("royal_violet", "Royal Violet", Feat.REMATCHES, 3, 0xF6E9FF, 0xA85BFF, 0x40157E, Mood.STILL);
        colour("sunset", "Sunset", Feat.REMATCHES, 10, 0xFFE58F, 0xFF5C6E, 0x5B2A9C, Mood.STILL);
        colour("moonlight", "Moonlight", Feat.DUELS, 5, 0xFFFFFF, 0xC4D4F2, 0x5A6A98, Mood.STILL);
        colour("gold_leaf", "Gold Leaf", Feat.TENS, 1, 0xFFFBE0, 0xFFC42E, 0x8A5206, Mood.STILL);
        colour("blood_moon", "Blood Moon", Feat.NIGHTMARES, 3, 0xFFD3BE, 0xE8203A, 0x5A0A1E, Mood.STILL);
        colour("last_stand", "Last Stand", Feat.CLUTCH, 3, 0xE4F4FF, 0x4E9BE8, 0x1E3E78, Mood.HEALTH);
        colour("starlight", "Starlight", Feat.NIGHT, 150, 0xFFFFFF, 0xC9CEE8, 0x6C7298, Mood.NIGHT);
        colour("seven_lacrima", "Seven Lacrima", Feat.TWISTS, 8, 0xFFFFFF, 0xFF5050, 0x7A1E50, Mood.RAINBOW);

        circle("clockwork", "Clockwork", Feat.FIVES, 4);
        circle("moons", "Phases of the Moon", Feat.NIGHT, 50);
        circle("rose_window", "Rose Window", Feat.REMATCHES, 5);
        circle("star_map", "Star Map", Feat.PARTS, 25);
        circle("dragon_eye", "Dragon's Eye", Feat.NIGHTMARES, 1);
        circle("crystal", "Crystal", Feat.FINISHED, 50);
        circle("score", "Written Music", Feat.CLASHES, 10);
        circle("castle", "Castle Gate", Feat.PANDEMONIUM, 1);
        circle("maze", "The Maze", Feat.LABYRINTH, 1);

        trail("petals", "Petals", Feat.FINISHED, 100, 0xFFA6CC);
        trail("snow", "Snowfall", Feat.REMATCHES, 1, 0xE8F8FF);
        trail("bubbles", "Bubbles", Feat.PARTS, 10, 0xA8E8FF);
        trail("notes", "Melody", Feat.CLASHES, 3, 0xFFE27A);
        trail("moonlets", "Little Moons", Feat.NIGHT, 25, 0xFFF3B0);
        trail("stardust", "Stardust", Feat.DUELS, 2, 0xFFF0A0);
        trail("hearts", "Hearts", Feat.CLUTCH, 1, 0xFF6E92);
        trail("butterflies", "Butterflies", Feat.REMATCHES, 15, 0x9FD0FF);
        trail("coins", "Pocket Change", Feat.TENS, 4, 0xFFCB3C);
        trail("blades", "Falling Swords", Feat.HUNDRED, 1, 0xDCE6F4);
        trail("clouds", "Little Clouds", Feat.FLAWLESS, 1, 0xF4F8FF);

        burst("confetti", "Confetti", Feat.FINISHED, 10, 0xFF7A5C);
        burst("fireworks", "Fireworks", Feat.FINISHED, 250, 0xFFC94A);
        burst("petal_storm", "Petal Storm", Feat.FINISHED, 600, 0xFFA6CC);
        burst("feathers", "Pillow Fight", Feat.TWISTS, 4, 0xFFF8EC);
        burst("ice_bloom", "Ice Bloom", Feat.PARTS, 15, 0xA8E6FF);
        burst("jupiter", "Jupiter", Feat.CANNONS, 1, 0xB77BFF);
        burst("night_moths", "Night Butterflies", Feat.NIGHT, 100, 0x8C9CFF);
        burst("thunderclap", "Thunderclap", Feat.REMATCHES, 20, 0xFFE95C);
        burst("jackpot", "Jackpot", Feat.FIVES, 8, 0xFFCB3C);

        // grand entrances: what a mage arrives with after a warp (EntranceFx)
        entrance("circle", "Through the Circle", Feat.REMATCHES, 2, 0x8FC8FF);
        entrance("blossom", "Blossom Wind", Feat.FINISHED, 150, 0xFFA6CC);
        entrance("lightning", "Bolt from the Blue", Feat.CLASHES, 5, 0xFFE95C);
        entrance("glacier", "Out of the Ice", Feat.PARTS, 20, 0x8FD6F8);
        entrance("hatchling", "Hatched", Feat.HATCHED, 1, 0xFFE9A0);
        entrance("riches", "Making It Rain", Feat.TENS, 2, 0xFFCB3C);
        entrance("star", "Fallen Star", Feat.NIGHTMARES, 2, 0xFFD88A);
        entrance("front_door", "The Front Door", Feat.LABYRINTH, 2, 0xC98A5A);
    }

    private static void entrance(String id, String title, Feat feat, int need, int rgb) {
        add("style_entrance_" + id, Category.STYLE_ENTRANCE, title, feat, need, 0xFFFFFF, rgb, 0x2E2842, Mood.STILL);
    }

    private static void colour(String id, String title, Feat feat, int need, int light, int mid, int dark, Mood mood) {
        add("style_colour_" + id, Category.STYLE_COLOUR, title, feat, need, light, mid, dark, mood);
    }

    private static void circle(String id, String title, Feat feat, int need) {
        add("style_circle_" + id, Category.STYLE_CIRCLE, title, feat, need, 0xFFFFFF, 0xCFD6EC, 0x2E2842, Mood.STILL);
    }

    private static void trail(String id, String title, Feat feat, int need, int rgb) {
        add("style_trail_" + id, Category.STYLE_TRAIL, title, feat, need, 0xFFFFFF, rgb, 0x2E2842, Mood.STILL);
    }

    private static void burst(String id, String title, Feat feat, int need, int rgb) {
        add("style_burst_" + id, Category.STYLE_BURST, title, feat, need, 0xFFFFFF, rgb, 0x2E2842, Mood.STILL);
    }

    private static void add(String id, Category category, String title, Feat feat, int need, int light, int mid, int dark, Mood mood) {
        STYLES.put(id, new Style(id, category, title, feat, need, light, mid, dark, mood));
    }

    public static Collection<Style> all() {
        return STYLES.values();
    }

    /** The style with this id, or null for none. */
    public static Style get(String id) {
        return id == null || id.isEmpty() ? null : STYLES.get(id);
    }

    /** The circles in the order they are on the sheet (tools/art/fx/make_style_seals.py). */
    public static final List<String> CIRCLES = STYLES.values().stream().filter(s -> s.category == Category.STYLE_CIRCLE).map(Style::shape).toList();

    /** What a mage picked; "" for a part left as their school has it. */
    public record Picks(String colour, String circle, String trail, String burst, String entrance) {
        public static final Picks NONE = new Picks("", "", "", "");

        public Picks(String colour, String circle, String trail, String burst) {
            this(colour, circle, trail, burst, "");
        }


        public boolean plain() {
            return equals(NONE);
        }

        String save() {
            return plain() ? "" : String.join(",", colour, circle, trail, burst, entrance);
        }

        /** What {@link #save} wrote. Anything that isn't a style of that kind is left out. */
        static Picks read(String saved) {
            if (saved.isEmpty()) return NONE;
            String[] s = saved.split(",", -1);
            // four from before there were entrances
            return s.length < 4 ? NONE : new Picks(clean(s[0], Category.STYLE_COLOUR), clean(s[1], Category.STYLE_CIRCLE),
                    clean(s[2], Category.STYLE_TRAIL), clean(s[3], Category.STYLE_BURST), s.length < 5 ? "" : clean(s[4], Category.STYLE_ENTRANCE));
        }

        private static String clean(String id, Category category) {
            var style = get(id);
            return style == null || style.category != category ? "" : id;
        }

        /** The same with this style on, or off if it was on. */
        Picks toggle(Style s) {
            return switch (s.category) {
                case STYLE_COLOUR -> new Picks(s.id.equals(colour) ? "" : s.id, circle, trail, burst, entrance);
                case STYLE_CIRCLE -> new Picks(colour, s.id.equals(circle) ? "" : s.id, trail, burst, entrance);
                case STYLE_TRAIL -> new Picks(colour, circle, s.id.equals(trail) ? "" : s.id, burst, entrance);
                case STYLE_BURST -> new Picks(colour, circle, trail, s.id.equals(burst) ? "" : s.id, entrance);
                case STYLE_ENTRANCE -> new Picks(colour, circle, trail, burst, s.id.equals(entrance) ? "" : s.id);
                default -> this;
            };
        }
    }

    // ------------------------------------------------------------------ feats

    private static final String FEATS = "feats", TWISTS = "twists";

    /** How often {@code player} has done this. */
    public static int done(ServerPlayer player, Feat feat) {
        return Wardrobe.savedTag(player).getCompound(FEATS).getInt(feat.key());
    }

    /** {@code player} did it once more. */
    public static void did(ServerPlayer player, Feat feat) {
        if (player == null) return;
        reached(player, feat, done(player, feat) + 1);
    }

    /** {@code player} beat a rematch: at this level, under these twists, with this share of their health left. */
    public static void rematch(ServerPlayer player, int level, float health) {
        did(player, Feat.REMATCHES);
        if (level >= BossRematchRules.NIGHTMARE) did(player, Feat.NIGHTMARES);
        if (player.isAlive() && health < .2f) did(player, Feat.CLUTCH);
    }

    /** {@code player} won under these twists; each kind counts once. */
    public static void twists(ServerPlayer player, Collection<? extends Enum<?>> twists) {
        var tag = Wardrobe.savedTag(player);
        var seen = new ArrayList<>(List.of(tag.getString(TWISTS).split(",")));
        seen.remove("");
        int before = seen.size();
        for (var t : twists) if (!seen.contains(t.name())) seen.add(t.name());
        if (seen.size() == before) return;
        tag.putString(TWISTS, String.join(",", seen));
        Wardrobe.writeTag(player, tag);
        reached(player, Feat.TWISTS, seen.size());
    }

    private static void reached(ServerPlayer player, Feat feat, int now) {
        var tag = Wardrobe.savedTag(player);
        var feats = tag.getCompound(FEATS);
        feats.putInt(feat.key(), now);
        tag.put(FEATS, feats);
        Wardrobe.writeTag(player, tag);
        for (var s : STYLES.values()) if (s.feat == feat && now >= s.need) Wardrobe.grant(player, s.id);
    }

    static void writeState(ServerPlayer player, CompoundTag wardrobe) {
        wardrobe.put(FEATS, Wardrobe.savedTag(player).getCompound(FEATS));
    }

    /** How far a mage is, from what {@link #writeState} sent. */
    public static int progress(CompoundTag wardrobe, Style style) {
        return Math.min(style.need, wardrobe.getCompound(FEATS).getInt(style.feat.key()));
    }
}
