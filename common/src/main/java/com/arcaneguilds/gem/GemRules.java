package com.arcaneguilds.gem;

/** The numbers of the gem shop, with no game around them. */
public final class GemRules {
    private GemRules() {}

    /** No single delivery is bigger, so a slip in the web store can't hand out millions. */
    public static final int MOST = 100_000;
    /** Between two festivals bought with gems, in milliseconds. */
    public static final long FESTIVAL_WAIT = 2 * 60 * 60_000L;
    public static final int EXTRA_HOMES = 3, WELCOME_LENGTH = 80, HISTORY = 100;
    /** The lacrima stays dark this long after a blow to or from a player; its healing waits this long after any fight. */
    public static final int PVP_TICKS = 15 * 20, FIGHT_TICKS = 10 * 20;
    /** Wayfarer's Lacrima (Brad, Dec 25 2026): Mana also during fights, Health only between them. */
    public static final float MANA = 1.25f, HUNGER = .75f, HEALTH = .5f;
    public static final double FALL = -.3, BREATH = 1;

    /** Homes a mage has by rank alone: 2 at D, 5 from A on. */
    public static int homes(int rank) {
        return Math.clamp(2 + rank, 2, 5);
    }

    /** Minutes until the next festival can be bought, rounded up; 0 when it can be now. */
    public static int festivalWait(long lastBought, long now) {
        long left = lastBought + FESTIVAL_WAIT - now;
        // a clock that was set back must not shut the festivals for longer than the wait itself
        return left <= 0 || left > FESTIVAL_WAIT ? 0 : (int) ((left + 59_999) / 60_000);
    }

    /** Health a tick that a well-fed player gets back by itself, as in vanilla. */
    public static float naturalHealing(int food, float saturation) {
        return food >= 20 && saturation > 0 ? Math.min(saturation, 6) / 60 : food >= 18 ? 1 / 80f : 0;
    }

    /** The exhaustion left after the lacrima saved some of what this tick added. */
    public static float exhaustion(float before, float after) {
        return after <= before ? after : before + (after - before) * HUNGER;
    }

    /** A home's name: 1 to 16 letters, digits, - or _, in small letters; "" when it is no name. */
    public static String homeName(String raw) {
        String name = raw.strip().toLowerCase(java.util.Locale.ROOT);
        return name.matches("[a-z0-9_-]{1,16}") ? name : "";
    }

    /** A home's name made from one that another mod allowed, and that isn't taken yet: "My Base!" becomes "my_base". */
    public static String freeHomeName(String raw, java.util.Set<String> taken) {
        String base = raw.strip().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_-]+", "_").replaceAll("^_+|_+$", "");
        if (base.isEmpty()) base = "home";
        String name = base.substring(0, Math.min(16, base.length()));
        for (int n = 2; taken.contains(name); n++) name = base.substring(0, Math.min(15 - String.valueOf(n).length(), base.length())) + "_" + n;
        return name;
    }

    /** One line safe to show everyone: no formatting codes or control characters. */
    public static String line(String raw) {
        var out = new StringBuilder();
        for (int i = 0; i < raw.length() && out.length() < WELCOME_LENGTH; i++) {
            char c = raw.charAt(i);
            if (c == '§') i++;
            else if (c >= ' ' && c != 127 && !Character.isSurrogate(c) && Character.getType(c) != Character.FORMAT) out.append(c);
        }
        return out.toString().strip();
    }
}
