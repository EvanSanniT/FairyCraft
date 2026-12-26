package com.arcaneguilds.guild;

import java.util.List;
import java.util.Locale;

/** Which names a guild can't have. Everybody sees a guild's name in chat, above heads and on land, so it is checked first. */
public final class GuildNames {
    private GuildNames() {}

    /** Never part of a name, wherever they stand in it. */
    private static final List<String> ANYWHERE = List.of("nigger", "nigga", "faggot", "fuck", "cunt", "hitler", "nazi", "retard",
            "whore", "porn", "hentai", "pedo", "rapist", "kike", "tranny", "bitch", "penis", "vagina", "dildo", "slut", "holocaust", "killyourself",
            "asshole", "pussy", "jizz", "shit", "swastika", "terrorist");
    /** Too short to look for inside other words: only when they are a whole word of the name. */
    private static final List<String> WORDS = List.of("fag", "ass", "cum", "cock", "dick", "rape", "sex", "tits", "anal", "nig", "coon", "spic", "chink", "gook", "kys", "isis", "dyke", "kkk");
    /** Names that would pass for staff or for the Council. */
    private static final List<String> RESERVED = List.of("admin", "staff", "moderator", "server", "owner", "magiccouncil", "council", "runeknights");

    /** Why nobody may found a guild of this name, or null. */
    public static String refusal(String name) {
        String plain = plain(name);
        if (RESERVED.contains(plain)) return "That name belongs to the server. Pick another.";
        // The English town every name filter trips over.
        boolean bad = ANYWHERE.stream().anyMatch(plain.replace("scunthorpe", "")::contains);
        for (String word : name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").split("_")) bad |= WORDS.contains(plain(word));
        return bad || WORDS.contains(plain) ? "Pick another name. Everybody on the server will see it." : null;
    }

    /** Small letters only: digits that stand in for letters are read as those letters, and repeats of three or more as one. */
    static String plain(String name) {
        var b = new StringBuilder();
        for (char c : name.toLowerCase(Locale.ROOT).toCharArray()) {
            char l = switch (c) {
                case '0' -> 'o';
                case '1' -> 'i';
                case '3' -> 'e';
                case '4' -> 'a';
                case '5' -> 's';
                case '7' -> 't';
                case '8' -> 'b';
                case '9' -> 'g';
                default -> c;
            };
            if (l >= 'a' && l <= 'z') b.append(l);
        }
        String s = b.toString();
        return s.equals("kkk") ? s : s.replaceAll("(.)\\1{2,}", "$1");
    }
}
