package com.arcaneguilds.moderation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The plain rules behind moderation and the block log: how long a mute or ban lasts, how a block change is written
 * as one line of the log and read back, and which changes a rollback undoes. Plain Java, no game classes, so it is
 * unit-tested on its own.
 */
public final class ModerationRules {
    private ModerationRules() {}

    public static final long MINUTE = 60_000L, HOUR = 60 * MINUTE, DAY = 24 * HOUR;
    /** The longest mute or temporary ban; longer ones are a vanilla {@code /ban}. */
    public static final long MAX_TIME = 365 * DAY;
    /** How far back lookups and rollbacks may reach; older log files are deleted at startup. */
    public static final int KEEP_DAYS = 14;
    /** A player may file one report this often. */
    public static final long REPORT_COOLDOWN = MINUTE;
    /** Open reports kept; the oldest go first. */
    public static final int MAX_REPORTS = 200;

    /**
     * "30m", "2h", "1d", "1w" or a bare number of minutes. Returns milliseconds, or -1 if it can't be read or is not
     * between one minute and a year.
     */
    public static long parseDuration(String text) {
        if (text == null) return -1;
        String s = text.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return -1;
        long unit = MINUTE;
        char last = s.charAt(s.length() - 1);
        if (Character.isLetter(last)) {
            unit = switch (last) {
                case 's' -> 1000L;
                case 'm' -> MINUTE;
                case 'h' -> HOUR;
                case 'd' -> DAY;
                case 'w' -> 7 * DAY;
                default -> -1;
            };
            if (unit < 0) return -1;
            s = s.substring(0, s.length() - 1);
        }
        long n;
        try {
            n = Long.parseLong(s);
        } catch (NumberFormatException e) {
            return -1;
        }
        if (n <= 0 || n > MAX_TIME / unit) return -1;
        long ms = n * unit;
        return ms < MINUTE ? -1 : ms;
    }

    /** "2 days 3 hours", "45 minutes", "under a minute". */
    public static String describe(long ms) {
        if (ms < MINUTE) return "under a minute";
        long d = ms / DAY, h = ms % DAY / HOUR, m = ms % HOUR / MINUTE;
        var parts = new ArrayList<String>();
        if (d > 0) parts.add(plural(d, "day"));
        if (h > 0) parts.add(plural(h, "hour"));
        if (m > 0 && d == 0) parts.add(plural(m, "minute"));
        return String.join(" ", parts);
    }

    private static String plural(long n, String word) {
        return n + " " + word + (n == 1 ? "" : "s");
    }

    // ---- the block log ----

    /** What happened to a block. */
    public enum Action {
        BREAK, PLACE, EXPLODE,
        /** Items taken out of, or put into, a chest or the like; {@code oldData} lists them. */
        TAKE, ADD;

        public String verb() {
            return switch (this) {
                case BREAK -> "broke";
                case PLACE -> "placed";
                case EXPLODE -> "blew up";
                case TAKE -> "took from";
                case ADD -> "put into";
            };
        }
    }

    /**
     * One change to one block: who, when, where, and the block before and after, as Minecraft writes block states
     * ({@code minecraft:chest[facing=north]}). {@code oldData} is the block entity before (a chest's contents) in
     * SNBT, or empty.
     */
    public record Change(long time, UUID who, String name, String dim, int x, int y, int z, Action action,
                         String oldState, String newState, String oldData) {
        public String line() {
            return String.join("\t", Long.toString(time), who.toString(), esc(name), esc(dim), Integer.toString(x),
                    Integer.toString(y), Integer.toString(z), action.name(), esc(oldState), esc(newState), esc(oldData));
        }

        /** Null for a line that can't be read (a half-written last line after a crash, say). */
        public static Change parse(String line) {
            String[] f = line.split("\t", -1);
            if (f.length != 11) return null;
            try {
                return new Change(Long.parseLong(f[0]), UUID.fromString(f[1]), unesc(f[2]), unesc(f[3]),
                        Integer.parseInt(f[4]), Integer.parseInt(f[5]), Integer.parseInt(f[6]), Action.valueOf(f[7]),
                        unesc(f[8]), unesc(f[9]), unesc(f[10]));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        public boolean at(String d, int bx, int by, int bz) {
            return x == bx && y == by && z == bz && dim.equals(d);
        }

        public boolean near(String d, int cx, int cy, int cz, int radius) {
            return dim.equals(d) && Math.abs(x - cx) <= radius && Math.abs(y - cy) <= radius && Math.abs(z - cz) <= radius;
        }
    }

    static String esc(String s) {
        if (s == null) return "";
        var b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> b.append("\\\\");
                case '\t' -> b.append("\\t");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    static String unesc(String s) {
        if (s.indexOf('\\') < 0) return s;
        var b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                b.append(switch (n) {
                    case 't' -> '\t';
                    case 'n' -> '\n';
                    case 'r' -> '\r';
                    default -> n;
                });
            } else b.append(c);
        }
        return b.toString();
    }

    /**
     * The changes a rollback undoes, newest first, so a block broken, placed and broken again ends as it first was:
     * one player's changes since {@code since}, and only within {@code radius} blocks of the centre when a radius is
     * given (radius below 0 means everywhere).
     */
    public static List<Change> toUndo(List<Change> log, UUID who, long since, String dim, int cx, int cy, int cz, int radius) {
        var out = new ArrayList<Change>();
        for (Change c : log) {
            if (!c.who().equals(who) || c.time() < since) continue;
            if (radius >= 0 && !c.near(dim, cx, cy, cz, radius)) continue;
            out.add(c);
        }
        java.util.Collections.reverse(out);                 // two changes in the same millisecond: the later one first too
        out.sort((a, b) -> Long.compare(b.time(), a.time()));
        return out;
    }

    /** The day a log file covers, as its name: 2026-12-24.log (UTC). */
    public static String fileName(long time) {
        return java.time.Instant.ofEpochMilli(time).atZone(java.time.ZoneOffset.UTC).toLocalDate() + ".log";
    }

    /** True for a log file older than {@link #KEEP_DAYS} days, by its name. */
    public static boolean expired(String fileName, long now) {
        if (!fileName.endsWith(".log")) return false;
        try {
            var day = java.time.LocalDate.parse(fileName.substring(0, fileName.length() - 4));
            var today = java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneOffset.UTC).toLocalDate();
            return day.isBefore(today.minusDays(KEEP_DAYS));
        } catch (java.time.format.DateTimeParseException e) {
            return false;
        }
    }

    /** The log files that can hold changes since {@code since}, oldest first. */
    public static List<String> filesSince(long since, long now) {
        var out = new ArrayList<String>();
        var day = java.time.Instant.ofEpochMilli(Math.max(since, now - KEEP_DAYS * DAY)).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        var last = java.time.Instant.ofEpochMilli(now).atZone(java.time.ZoneOffset.UTC).toLocalDate();
        for (; !day.isAfter(last); day = day.plusDays(1)) out.add(day + ".log");
        return out;
    }

    // ---- automatic backups ----

    /** The first automatic backup after a start waits at least this long, so players can get in first. */
    public static final long FIRST_BACKUP = 10 * MINUTE;

    /** When the next automatic backup is due: {@code hours} after the newest one, or after now with none. */
    public static long nextBackup(long newest, int hours, long now) {
        long due = (newest <= 0 || newest > now ? now : newest) + hours * HOUR;
        return Math.max(due, now + FIRST_BACKUP);
    }

    /** Backups to delete so that only the newest {@code keep} stay, given names that sort by time. */
    public static List<String> oldBackups(List<String> names, int keep) {
        var sorted = new ArrayList<>(names);
        sorted.sort(null);
        return sorted.size() <= keep ? List.of() : List.copyOf(sorted.subList(0, sorted.size() - keep));
    }
}
