package com.arcaneguilds.magic.kit;

import java.util.List;
import java.util.Locale;

/**
 * Step 2.7: one thing a magic can collect on its Arsenal shelf (a key, an armour, a soul, a card...), as
 * listed in its school JSON under {@code "arsenal"}. What each entry does in play arrives with its
 * magic's own step (2.8 keys and armours); 2.7 builds the shelf, rarity and capacity.
 */
public record ArsenalEntry(String id, String title, Rarity rarity, String source, String form, List<String> moves,
                           String fullForm, List<String> fullMoves, String sourceMob, String icon, Weapon weapon,
                           String kind) {
    public ArsenalEntry(String id, String title, Rarity rarity, String source, String form, List<String> moves,
                        String fullForm, List<String> fullMoves, String sourceMob, String icon, Weapon weapon) {
        this(id, title, rarity, source, form, moves, fullForm, fullMoves, sourceMob, icon, weapon, "");
    }

    public ArsenalEntry(String id, String title, Rarity rarity, String source, String form, List<String> moves,
                        String fullForm, List<String> fullMoves, String sourceMob, String icon) {
        this(id, title, rarity, source, form, moves, fullForm, fullMoves, sourceMob, icon, null, "");
    }

    public enum Kind {
        SWORD, SPEAR, AXE, HAMMER, PISTOL, RIFLE, CARD;

        public String id() { return name().toLowerCase(Locale.ROOT); }
        public boolean ranged() { return gun() || this == CARD; }
        public boolean gun() { return this == PISTOL || this == RIFLE; }

        public String school() {
            if (this == CARD) return "arcaneguilds:card_magic";
            return gun() ? "arcaneguilds:guns_magic" : "arcaneguilds:sword_magic";
        }

        public static Kind parse(String id) { return valueOf(id.toUpperCase(Locale.ROOT)); }
    }

    public record Weapon(Kind kind, String art, String signature) {
        public Weapon {
            java.util.Objects.requireNonNull(kind);
            art = art == null ? "" : art;
            signature = signature == null ? "" : signature;
        }
    }

    /** Step 2.7 shape: a shelf entry with no moves. */
    public ArsenalEntry(String id, String title, Rarity rarity, String source) {
        this(id, title, rarity, source, "", List.of(), "", List.of(), "", "");
    }

    /** Step 2.9 shape: no shelf picture. */
    public ArsenalEntry(String id, String title, Rarity rarity, String source, String form, List<String> moves,
                        String fullForm, List<String> fullMoves, String sourceMob) {
        this(id, title, rarity, source, form, moves, fullForm, fullMoves, sourceMob, "");
    }

    /** Step 2.9: true when owning this entry teaches moves or a form (a Take Over soul, a card, a weapon). */
    public boolean teaches() {
        return !form.isEmpty() || !moves.isEmpty() || !fullForm.isEmpty() || !fullMoves.isEmpty();
    }

    /** Step 3.10: true when this Arsenal entry is a Take Over soul with partial and full forms. */
    public boolean isSoul() {
        return !fullForm.isEmpty();
    }

    public enum Rarity {
        COMMON("Common", 0xFF8C8C8C),
        UNCOMMON("Uncommon", 0xFF4E9A3A),
        RARE("Rare", 0xFF3A6FC4),
        EPIC("Epic", 0xFF8A3FC0),
        LEGENDARY("Legendary", 0xFFD49A1A);

        public final String label;
        public final int color;

        Rarity(String label, int color) {
            this.label = label;
            this.color = color;
        }

        public static Rarity parse(String s) {
            if (s == null || s.isBlank()) return COMMON;
            return valueOf(s.trim().toUpperCase(Locale.ROOT));
        }
    }

    public ArsenalEntry {
        title = title == null || title.isBlank() ? id : title;
        rarity = rarity == null ? Rarity.COMMON : rarity;
        source = source == null ? "" : source;
        // Step 2.9 (Evan, Dec 9): souls, cards and weapons bring their own moves. "form" is a held form
        // (partial transformation), "moves" its spells; "full_form" and "full_moves" open at Prestige I.
        // "source_mob" (an entity id or #tag) is the mini or legendary boss whose defeat grants it.
        form = form == null ? "" : form;
        moves = moves == null ? List.of() : List.copyOf(moves);
        fullForm = fullForm == null ? "" : fullForm;
        fullMoves = fullMoves == null ? List.of() : List.copyOf(fullMoves);
        sourceMob = sourceMob == null ? "" : sourceMob;
        // Step 2.14 (Evan's pick 3): "icon" is an item id drawn on the Arsenal shelf in place of initials.
        icon = icon == null ? "" : icon;
        // Step 3.10: sorting/display kind (Requip/Guns reuse weapon.kind, Cards by suit, keys/souls by family).
        kind = (kind == null || kind.isBlank()) ? (weapon != null ? weapon.kind().id() : "")
                : kind.trim().toLowerCase(Locale.ROOT);
    }
}
