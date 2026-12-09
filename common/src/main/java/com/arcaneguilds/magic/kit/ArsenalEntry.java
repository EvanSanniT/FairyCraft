package com.arcaneguilds.magic.kit;

import java.util.Locale;

/**
 * Step 2.7: one thing a magic can collect on its Arsenal shelf (a key, an armour, a soul, a card...), as
 * listed in its school JSON under {@code "arsenal"}. What each entry does in play arrives with its
 * magic's own step (2.8 keys and armours); 2.7 builds the shelf, rarity and capacity.
 */
public record ArsenalEntry(String id, String title, Rarity rarity, String source) {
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
    }
}
