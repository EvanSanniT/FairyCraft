package com.arcaneguilds.pet;

/** When pets hide and how they come back: plain Java, so JUnit can check it without the game. */
public final class PetRules {
    private PetRules() {}

    /** A pet stays away this long after the duel or the PvP zone, so walking along a border doesn't make it flicker. */
    public static final int BACK_TICKS = 60;
    /** One trick for each pet in this many ticks, whoever asks. */
    public static final int TRICK_WAIT = 100;
    public static final int MAX_NAME = 20;

    /** Remembers when fighting last hid a pet. */
    public static final class Hiding {
        private long last = Long.MIN_VALUE;

        /** Whether the pet is hidden at {@code now}. {@code fighting}: its owner is in a duel or a PvP zone. */
        public boolean hidden(boolean fighting, long now) {
            if (fighting) last = now;
            return last != Long.MIN_VALUE && now >= last && now - last < BACK_TICKS;
        }
    }

    /**
     * A name safe to show everyone: letters of any language, digits, single spaces and {@code ' - .}, with at least one
     * letter. Anything else is dropped; "" when nothing is left.
     */
    public static String cleanName(String raw) {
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
}
