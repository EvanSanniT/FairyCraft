package com.arcaneguilds.core.config;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The server owner's settings from {@code config/arcaneguilds-server.toml}: magic PvP, an on/off
 * flag per school, and cooldown and damage multipliers. Reads the small TOML subset this file uses
 * (comments, {@code key = value}, a {@code [schools]} table); unknown keys are ignored and bad
 * values fall back to the defaults, so a typo never stops the server. Plain Java, no game classes.
 */
public record ServerConfig(boolean magicPvP, double cooldownMultiplier, double damageMultiplier,
                           Map<String, Boolean> schools) {
    public static final String FILE = "arcaneguilds-server.toml";
    public static final double MIN_MULTIPLIER = 0.1, MAX_MULTIPLIER = 10;

    public ServerConfig {
        schools = Map.copyOf(schools);
    }

    public static ServerConfig defaults(Collection<String> schoolIds) {
        var on = new LinkedHashMap<String, Boolean>();
        for (String id : schoolIds) on.put(id, true);
        return new ServerConfig(true, 1, 1, on);
    }

    /** A school not listed in the file is on. */
    public boolean schoolEnabled(String id) {
        return schools.getOrDefault(id, true);
    }

    public static ServerConfig parse(String text, Collection<String> schoolIds, List<String> warnings) {
        var d = defaults(schoolIds);
        boolean pvp = d.magicPvP;
        double cooldown = d.cooldownMultiplier, damage = d.damageMultiplier;
        var schools = new LinkedHashMap<>(d.schools);
        String table = "";
        int n = 0;
        for (String raw : text.split("\\R")) {
            n++;
            String line = stripComment(raw).trim();
            if (line.isEmpty()) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                table = line.substring(1, line.length() - 1).trim();
                continue;
            }
            int eq = line.indexOf('=');
            if (eq < 0) {
                warnings.add("line " + n + ": expected key = value");
                continue;
            }
            String key = unquote(line.substring(0, eq).trim());
            String value = unquote(line.substring(eq + 1).trim());
            try {
                if (table.equals("schools")) {
                    if (!schoolIds.contains(key)) warnings.add("line " + n + ": unknown school " + key);
                    else schools.put(key, bool(value));
                } else if (table.isEmpty()) {
                    switch (key) {
                        case "magicPvP" -> pvp = bool(value);
                        case "cooldownMultiplier" -> cooldown = multiplier(value);
                        case "damageMultiplier" -> damage = multiplier(value);
                        default -> warnings.add("line " + n + ": unknown setting " + key);
                    }
                }
            } catch (IllegalArgumentException e) {
                warnings.add("line " + n + ": " + e.getMessage() + ", keeping the default");
            }
        }
        return new ServerConfig(pvp, cooldown, damage, schools);
    }

    public String write() {
        var s = new StringBuilder();
        s.append("# FairyCraft server settings. Restart the server after editing.\n");
        s.append("# Magic never breaks or places blocks, so there is no griefing setting.\n\n");
        s.append("# Magic can hit players. Also needs pvp=true in server.properties and the\n");
        s.append("# game rule arcaneguildsMagicPvP (on by default, change with /gamerule).\n");
        s.append("magicPvP = ").append(magicPvP).append("\n\n");
        s.append("# Every move's cooldown and damage are multiplied by these (")
                .append(fmt(MIN_MULTIPLIER)).append(" to ").append(fmt(MAX_MULTIPLIER)).append(").\n");
        s.append("cooldownMultiplier = ").append(fmt(cooldownMultiplier)).append("\n");
        s.append("damageMultiplier = ").append(fmt(damageMultiplier)).append("\n\n");
        s.append("# Set a school to false to stop players picking or casting it.\n");
        s.append("[schools]\n");
        for (var e : schools.entrySet()) s.append(e.getKey()).append(" = ").append(e.getValue()).append("\n");
        return s.toString();
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') quoted = !quoted;
            else if (c == '#' && !quoted) return line.substring(0, i);
        }
        return line;
    }

    private static String unquote(String s) {
        return s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"") ? s.substring(1, s.length() - 1) : s;
    }

    private static boolean bool(String v) {
        return switch (v.toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("'" + v + "' is not true or false");
        };
    }

    private static double multiplier(String v) {
        double x;
        try {
            x = Double.parseDouble(v);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + v + "' is not a number");
        }
        if (!(x >= MIN_MULTIPLIER && x <= MAX_MULTIPLIER))
            throw new IllegalArgumentException(v + " is outside " + fmt(MIN_MULTIPLIER) + " to " + fmt(MAX_MULTIPLIER));
        return x;
    }

    private static String fmt(double x) {
        return x == Math.rint(x) ? String.format(Locale.ROOT, "%.1f", x) : Double.toString(x);
    }
}
