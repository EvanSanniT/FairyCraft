package com.arcaneguilds.magic.progress;

/**
 * Mage guild ranks D through S mapped strictly from run level (1–100), plus canonical badge
 * colors and prestige Roman numerals.
 */
public enum MageRank {
    D("D", "D-Class Mage", 1, 49, 0xFFB8B2A6),
    C("C", "C-Class Mage", 50, 59, 0xFF66D18F),
    B("B", "B-Class Mage", 60, 69, 0xFF5CA8FF),
    A("A", "A-Class Mage", 70, 84, 0xFFD074FF),
    S("S", "S-Class Mage", 85, 100, 0xFFFFC94A);

    public static final int PRESTIGE_COLOR = 0xFFFFD447;
    /** Evan (Dec 13): each prestige makes your spells hit harder, +12% a prestige (+60% at Prestige V). */
    public static final float PRESTIGE_DAMAGE = 0.12f;

    /** The spell damage multiplier for a prestige: 1.0 at none, 1.6 at Prestige V. */
    public static float prestigeDamage(int prestige) {
        return 1f + PRESTIGE_DAMAGE * Math.max(0, prestige);
    }
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V"};

    public final String letter;
    public final String title;
    public final int minLevel;
    public final int maxLevel;
    public final int color;

    /** "an S-Class Mage", "a B-Class Mage": the title after "is now". */
    public String aTitle() {
        return ("ASF".contains(letter) ? "an " : "a ") + title;
    }

    MageRank(String letter, String title, int minLevel, int maxLevel, int color) {
        this.letter = letter;
        this.title = title;
        this.minLevel = minLevel;
        this.maxLevel = maxLevel;
        this.color = color;
    }

    public static MageRank forLevel(int level) {
        if (level >= S.minLevel) return S;
        if (level >= A.minLevel) return A;
        if (level >= B.minLevel) return B;
        if (level >= C.minLevel) return C;
        return D;
    }

    public static String prestigeRoman(int prestige) {
        if (prestige <= 0) return "";
        if (prestige < ROMAN.length) return ROMAN[prestige];
        return Integer.toString(prestige);
    }

    public static String formatLabel(int level, int prestige) {
        MageRank rank = forLevel(level);
        String roman = prestigeRoman(prestige);
        return "Lv " + level + " · " + rank.letter + (roman.isEmpty() ? "" : " " + roman);
    }
}
