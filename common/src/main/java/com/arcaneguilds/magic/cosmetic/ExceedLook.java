package com.arcaneguilds.magic.cosmetic;

import com.arcaneguilds.magic.Exceeds;
import com.arcaneguilds.magic.TravelModes;
import java.util.List;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

/**
 * How a Dragon Slayer's Exceed looks (Evan, Dec 25: "Customize exceed" and "Exceed cosmetics"): its name, colours,
 * coat pattern, wings and clothes. An empty name, colour 0 and the choice {@code own} all mean "as it came". Looks
 * only: nothing here changes a stat.
 */
public record ExceedLook(String name, int coat, int belly, int eyes, int clothes, int marking, int wingColour,
                         String pattern, String wings, String hat, String face, String neck, String outfit) {
    public static final String OWN = "own", NONE = "none";
    public static final int MAX_NAME = 16;
    public static final ExceedLook DEFAULT = new ExceedLook("", 0, 0, 0, 0, 0, 0, OWN, OWN, OWN, OWN, OWN, OWN);

    /** One thing to pick, and the prestige it opens at. Exceeds themselves come at Prestige II. */
    public record Choice(String id, String title, int prestige) {}

    /** What can be coloured. */
    public enum Tint {
        COAT("Coat"), BELLY("Belly"), EYES("Eyes"), MARKING("Pattern"), CLOTHES("Clothes"), WINGS("Wings");

        public final String title;

        Tint(String title) {
            this.title = title;
        }

        public String key() {
            return "tint_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /** What can be picked from a list. */
    public enum Slot {
        PATTERN("Coat pattern", c(OWN, "Plain", 2), c("stripes", "Tabby stripes", 2), c("spots", "Spots", 2),
                c("patches", "Patches", 2), c("socks", "Socks", 2), c("mask", "Dark face", 2), c("blaze", "Blaze", 2),
                c("half", "Two halves", 3), c("star", "Star mark", 4)),
        WINGS("Wings", c(OWN, "Feathers", 2), c("butterfly", "Butterfly", 2), c("dragonfly", "Dragonfly", 3),
                c("dragon", "Dragon", 4), c("grand", "Grand feathers", 5)),
        HAT("Hat", c(OWN, "Its own", 2), c(NONE, "No hat", 2), c("straw", "Straw hat", 2), c("beanie", "Beanie", 2),
                c("bow", "Bow", 2), c("goggles", "Goggles", 2), c("flowers", "Flower crown", 2),
                c("wizard", "Wizard hat", 3), c("top_hat", "Top hat", 3), c("horns", "Dragon horns", 4),
                c("crown", "Crown", 4), c("halo", "Halo", 5)),
        FACE("Face", c(OWN, "Nothing", 2), c("glasses", "Glasses", 2), c("shades", "Dark glasses", 2),
                c("eye_patch", "Eye patch", 3), c("monocle", "Monocle", 3)),
        NECK("Neck", c(OWN, "Nothing", 2), c("scarf", "Scarf", 2), c("bell", "Bell", 2), c("bow_tie", "Bow tie", 2),
                c("medal", "Medal", 4)),
        OUTFIT("Clothes", c(OWN, "Its own", 2), c(NONE, "No clothes", 2), c("pack", "Travel pack", 2),
                c("waistcoat", "Waistcoat", 2), c("fish", "Fish on its back", 2), c("frog", "Frog suit", 3), c("bunny", "Bunny suit", 2),
                c("armour", "Armour", 3), c("sword", "Little sword", 4), c("mantle", "Royal mantle", 5));

        public final String title;
        public final List<Choice> choices;

        Slot(String title, Choice... choices) {
            this.title = title;
            this.choices = List.of(choices);
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The choice called {@code id}, or null. */
        public Choice choice(String id) {
            for (Choice c : choices) if (c.id().equals(id)) return c;
            return null;
        }
    }

    private static Choice c(String id, String title, int prestige) {
        return new Choice(id, title, prestige);
    }

    public record Colour(String title, int rgb) {}

    /** The colours of every part; 0 keeps the Exceed's own. Append only: looks are saved by number. */
    public static final List<Colour> COLOURS = List.of(new Colour("Its own", 0),
            new Colour("Snow", 0xFBF8F2), new Colour("Cream", 0xF3E2BE), new Colour("Silver", 0xB4BBC8),
            new Colour("Slate", 0x5E6776), new Colour("Midnight", 0x2A2C38), new Colour("Chestnut", 0x7A4A2E),
            new Colour("Caramel", 0xC98C4E), new Colour("Ginger", 0xEE8E3A), new Colour("Sunny", 0xF6CC48),
            new Colour("Lime", 0xA6D84C), new Colour("Leaf", 0x4CA858), new Colour("Teal", 0x2FA7A0),
            new Colour("Sky", 0x5CA8EE), new Colour("Royal blue", 0x3558C4), new Colour("Violet", 0x7E48C4),
            new Colour("Lilac", 0xC3A2EA), new Colour("Blossom", 0xF29CC0), new Colour("Rose", 0xD8487C),
            new Colour("Crimson", 0xB52C38), new Colour("Gold", 0xDCA62E));

    public int tint(Tint tint) {
        return switch (tint) {
            case COAT -> coat;
            case BELLY -> belly;
            case EYES -> eyes;
            case MARKING -> marking;
            case CLOTHES -> clothes;
            case WINGS -> wingColour;
        };
    }

    public String pick(Slot slot) {
        return switch (slot) {
            case PATTERN -> pattern;
            case WINGS -> wings;
            case HAT -> hat;
            case FACE -> face;
            case NECK -> neck;
            case OUTFIT -> outfit;
        };
    }

    /** The picked colour of a part, or {@code own} while it keeps its own. */
    public int rgb(Tint tint, int own) {
        int i = tint(tint);
        return i <= 0 || i >= COLOURS.size() ? own : COLOURS.get(i).rgb();
    }

    public ExceedLook with(Tint tint, int colour) {
        CompoundTag t = toTag();
        t.putInt(tint.key(), colour);
        return fromTag(t);
    }

    public ExceedLook with(Slot slot, String id) {
        CompoundTag t = toTag();
        t.putString(slot.key(), id);
        return fromTag(t);
    }

    /**
     * This look with something on that shows a colour picked just now: a pattern colour on a plain coat, or a clothes
     * colour on an Exceed without clothes that take one, changed nothing to see (Evan, Dec 26: "aren't working").
     */
    public ExceedLook showing(String wish, boolean ownClothes) {
        if (wish.startsWith(Tint.MARKING.key() + "=") && marking != 0 && pattern.equals(OWN)) return with(Slot.PATTERN, "stripes");
        boolean bare = outfit.equals(NONE) || outfit.equals(OWN) && !ownClothes;
        if (wish.startsWith(Tint.CLOTHES.key() + "=") && clothes != 0 && bare && (hat.equals(OWN) || hat.equals(NONE) || hat.equals("halo"))) return with(Slot.OUTFIT, "waistcoat");
        return this;
    }

    public ExceedLook named(String name) {
        return new ExceedLook(cleanName(name), coat, belly, eyes, clothes, marking, wingColour, pattern, wings, hat, face, neck, outfit);
    }

    /** What to call an Exceed that came as {@code own}. */
    public String nameOr(String own) {
        return name.isEmpty() ? own : name;
    }

    /**
     * A name that is safe to show everyone: letters (any language), digits, single spaces, {@code ' - .}, at most
     * {@link #MAX_NAME} characters and at least one letter. Anything else is dropped; "" when nothing is left.
     */
    public static String cleanName(String raw) {
        if (raw == null) return "";
        var out = new StringBuilder();
        boolean letter = false;
        for (int i = 0; i < raw.length() && out.length() < MAX_NAME; i++) {
            char ch = raw.charAt(i);
            if (Character.isLetter(ch)) letter = true;
            else if (ch == ' ' ? out.isEmpty() || out.charAt(out.length() - 1) == ' ' : !(ch >= '0' && ch <= '9') && "'-.".indexOf(ch) < 0) continue;
            out.append(ch);
        }
        return letter ? out.toString().strip() : "";
    }

    public CompoundTag toTag() {
        var t = new CompoundTag();
        if (!name.isEmpty()) t.putString("name", name);
        for (Tint tint : Tint.values()) if (tint(tint) != 0) t.putInt(tint.key(), tint(tint));
        for (Slot slot : Slot.values()) if (!pick(slot).equals(OWN)) t.putString(slot.key(), pick(slot));
        return t;
    }

    /** Reads a saved or sent look; anything unknown becomes the Exceed's own. */
    public static ExceedLook fromTag(CompoundTag t) {
        if (t == null || t.isEmpty()) return DEFAULT;
        return new ExceedLook(cleanName(t.getString("name")), colour(t, Tint.COAT), colour(t, Tint.BELLY), colour(t, Tint.EYES),
                colour(t, Tint.CLOTHES), colour(t, Tint.MARKING), colour(t, Tint.WINGS), choice(t, Slot.PATTERN),
                choice(t, Slot.WINGS), choice(t, Slot.HAT), choice(t, Slot.FACE), choice(t, Slot.NECK), choice(t, Slot.OUTFIT));
    }

    private static int colour(CompoundTag t, Tint tint) {
        int i = t.getInt(tint.key());
        return i < 0 || i >= COLOURS.size() ? 0 : i;
    }

    private static String choice(CompoundTag t, Slot slot) {
        String id = t.getString(slot.key());
        return slot.choice(id) == null ? OWN : id;
    }

    /**
     * This look after a player's wish such as {@code hat=straw}, {@code tint_coat=5}, {@code name=Momo} or
     * {@code reset=all}, or null when the wish makes no sense or isn't open at {@code prestige}.
     */
    public ExceedLook wish(String raw, int prestige) {
        int at = raw == null ? -1 : raw.indexOf('=');
        if (at < 0 || prestige < TravelModes.UNLOCK_PRESTIGE) return null;
        String key = raw.substring(0, at), value = raw.substring(at + 1);
        if (key.equals("name")) return value.isEmpty() || !cleanName(value).isEmpty() ? named(value) : null;
        if (key.equals("reset")) return DEFAULT.named(name);
        for (Slot slot : Slot.values()) {
            if (!slot.key().equals(key)) continue;
            Choice c = slot.choice(value);
            return c == null || prestige < c.prestige() ? null : with(slot, value);
        }
        for (Tint tint : Tint.values()) {
            if (!tint.key().equals(key)) continue;
            try {
                int i = Integer.parseInt(value);
                return i < 0 || i >= COLOURS.size() ? null : with(tint, i);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /** Whether this magic comes with an Exceed at all (Evan, Dec 25: only Dragon Slayers). */
    public static boolean has(String schoolId) {
        return Exceeds.forSchool(schoolId) != null;
    }
}
