package com.arcaneguilds.core.guide;

import static org.junit.jupiter.api.Assertions.*;

import com.arcaneguilds.law.LawRules;
import com.arcaneguilds.auction.AuctionRules;
import com.arcaneguilds.core.launch.LaunchRules;
import com.arcaneguilds.land.LandRules;
import com.arcaneguilds.magic.ChainTracker;
import com.arcaneguilds.magic.LoadoutRules;
import com.arcaneguilds.magic.PowerUps;
import com.arcaneguilds.magic.ReactionTracker;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.balance.FairFights;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Mastery;
import com.arcaneguilds.quest.CupRules;
import com.arcaneguilds.quest.Party;
import com.arcaneguilds.quest.PlayerRequests;
import com.arcaneguilds.quest.QuestRating;
import com.arcaneguilds.quest.SaintRules;
import com.arcaneguilds.quest.WorldGuideTest;
import com.arcaneguilds.world.tartaros.TartarosRules;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The Guidebook and the wiki tell players the numbers the game really uses, and nothing in them is left unfilled. */
class GuidebookTest {
    private static final Guidebook BOOK = Guidebook.get();

    private static JsonObject json(String path) throws Exception {
        try (var in = GuidebookTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static String percent(double share) {
        return "" + Math.round(share * 100);
    }

    private static String number(long n) {
        return String.format(Locale.ROOT, "%,d", n);
    }

    @Test
    void everyFactMatchesTheCode() throws Exception {
        var progression = json("/data/arcaneguilds/magic/progression.json");
        var stats = json("/data/arcaneguilds/magic/stats.json");
        var code = new HashMap<String, String>();
        code.put("labyrinth_level", "" + com.arcaneguilds.quest.SkyLabyrinthRules.LEVEL);
        code.put("labyrinth_rooms", "" + com.arcaneguilds.quest.SkyLabyrinthRules.ROOMS);
        code.put("pandemonium_level", "" + com.arcaneguilds.quest.PandemoniumRules.LEVEL);
        code.put("pandemonium_most", "" + (int) com.arcaneguilds.quest.PandemoniumRules.MOST);
        code.put("level_c", "" + MageRank.C.minLevel);
        code.put("level_b", "" + MageRank.B.minLevel);
        code.put("level_a", "" + MageRank.A.minLevel);
        code.put("level_s", "" + MageRank.S.minLevel);
        code.put("level_max", progression.get("max_level").getAsString());
        code.put("prestige_max", MageRank.prestigeRoman(progression.get("prestige_max").getAsInt()));
        code.put("prestige_damage", "" + Math.round(MageRank.PRESTIGE_DAMAGE * 100));
        code.put("move_level_max", "" + Mastery.MAX_LEVEL);
        code.put("form_prestige", MageRank.prestigeRoman(TravelModes.UNLOCK_PRESTIGE));
        code.put("stats_prestige", MageRank.prestigeRoman(stats.get("manual_prestige").getAsInt()));
        code.put("chain_seconds", "" + ChainTracker.WINDOW_TICKS / 20);
        code.put("chain_bonus", "" + Math.round((ChainTracker.BONUS - 1) * 100));
        code.put("opening_movement", percent(FairFights.openingDamage(FairFights.Opening.MOVEMENT) - 1));
        code.put("opening_control", percent(FairFights.openingDamage(FairFights.Opening.CONTROL) - 1));
        code.put("opening_seconds", "" + FairFights.openingTicks() / 20);
        code.put("combo_seconds", "" + ReactionTracker.WINDOW_TICKS / 20);
        code.put("combo_bonus", percent(ReactionTracker.COMBO_BONUS));
        code.put("reaction_bonus", percent(ReactionTracker.REACTION_BONUS));
        code.put("quest_min", number(QuestRating.PAY_MIN));
        code.put("quest_max", number(QuestRating.PAY_MAX));
        code.put("party_quest", "" + Party.QUEST_MAX);
        code.put("party_max", "" + LandRules.MAX_PARTY);
        code.put("party_range", "" + (int) Party.RANGE);
        code.put("founding_guilds", "" + LaunchRules.FOUNDING_GUILDS);
        code.put("guild_max", "" + LandRules.MAX_MEMBERS);
        code.put("land_first", number(LandRules.BASE_PRICE));
        code.put("land_step", number(LandRules.STEP_PRICE));
        code.put("tartaros_prestige", com.arcaneguilds.magic.progress.MageRank.prestigeRoman(TartarosRules.MIN_PRESTIGE));
        code.put("auction_listings", "" + AuctionRules.MAX_LISTINGS);
        code.put("crate_fragments", "" + com.arcaneguilds.crate.CrateRules.FRAGMENTS);
        code.put("auction_top", "" + AuctionRules.TOP_LISTINGS);
        code.put("auction_hours", "" + AuctionRules.DURATION / AuctionRules.HOUR);
        code.put("request_days", "" + PlayerRequests.DAYS);
        code.put("saint_seats", "" + SaintRules.SEATS);
        code.put("lacrima_range", "" + LoadoutRules.LACRIMA_RANGE);
        code.put("powerup_wait", "" + PowerUps.COOLDOWN / 20);
        code.put("carry_items", "" + com.arcaneguilds.magic.HolderItems.CARRY);
        code.put("item_common", number(com.arcaneguilds.land.HolderShop.price(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.COMMON)));
        code.put("item_uncommon", number(com.arcaneguilds.land.HolderShop.price(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.UNCOMMON)));
        code.put("item_rare", number(com.arcaneguilds.land.HolderShop.price(com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.RARE)));
        code.put("scroll_worth", number(com.arcaneguilds.magic.HolderItems.SCROLL_WORTH));
        code.put("cup_min", "" + CupRules.MIN);
        code.put("cup_max", "" + CupRules.MAX);
        code.put("crime_hit", number(LawRules.Crime.ASSAULT.price));
        code.put("crime_knight", number(LawRules.Crime.KNIGHT.price));
        code.put("crime_town", number(LawRules.Crime.TOWNSFOLK.price));
        code.put("crime_kill", number(LawRules.Crime.KILLING.price));
        code.put("crime_new", number(LawRules.Crime.NEWCOMER.price));
        code.put("crime_hired", number(LawRules.HIRED));
        code.put("new_level", "" + LawRules.NEW_LEVEL);
        code.put("knight_fine", "" + Math.round(LawRules.KNIGHT_FINE * 100));
        code.put("crime_dark", number(LawRules.Crime.DARK_JOB.price));
        code.put("dark_level", "" + com.arcaneguilds.law.DarkRules.LEVEL);
        code.put("dark_quests", "" + com.arcaneguilds.law.DarkRules.QUESTS);
        code.put("dark_tribute", number(com.arcaneguilds.law.DarkRules.TRIBUTE));
        code.put("dark_unseen", "" + com.arcaneguilds.law.DarkRules.UNSEEN);
        code.put("dark_serious", "" + com.arcaneguilds.law.DarkRules.from(1));
        code.put("dark_grand", "" + com.arcaneguilds.law.DarkRules.from(2));
        code.put("dark_misled", "" + com.arcaneguilds.law.DarkRules.MISLED / 1200);
        code.put("war_grace", "" + com.arcaneguilds.guild.WarRules.GRACE / 60_000);
        code.put("crime_officer", number(LawRules.Crime.OFFICER.price));
        code.put("master_boost", "" + Math.round((LawRules.MASTER_BOOST - 1) * 100));
        code.put("master_reach", "" + (int) LawRules.MASTER_REACH);
        code.put("upgrade_max", "" + com.arcaneguilds.magic.ArmourUpgrades.MAX);
        code.put("upgrade_power", "" + com.arcaneguilds.magic.ArmourUpgrades.POWER_AT);
        code.putAll(WorldGuideTest.facts());
        assertEquals(new java.util.TreeMap<>(code), new java.util.TreeMap<>(BOOK.facts()),
                "guidebook/en_us.json 'facts' must match the code");
    }

    private static List<List<String>> table(String chapter, String title) {
        return BOOK.chapter(chapter).pages().stream().filter(p -> p.title().equals(title)).findFirst().orElseThrow().table().rows();
    }

    @Test
    void theLawsTablesMatchTheCode() {
        var names = new ArrayList<List<String>>();
        for (var n : LawRules.Name.values()) names.addFirst(List.of(n.title, number(n == LawRules.Name.UNKNOWN ? 0 : n.from)));
        assertEquals(names, table("law", "Your name"));
        var stars = new ArrayList<List<String>>();
        for (long bounty : LawRules.STARS) stars.add(List.of("" + LawRules.stars(bounty), number(bounty)));
        assertEquals(stars, table("law", "Stars and Rune Knights"));
        var council = new ArrayList<List<String>>();
        for (var r : com.arcaneguilds.law.CouncilRules.Rank.values()) council.add(List.of(r.title, "" + r.trust));
        assertEquals(council, table("law", "Serving the Magic Council"));
        var guilds = new ArrayList<List<String>>();
        for (var r : LawRules.GuildRank.values()) if (r.from > 0)
            guilds.add(List.of(r.title(false), number(r.from), "+" + r.xpPercent() + "%", r.land() + " chunks"));
        assertEquals(guilds, table("guilds", "Your guild's name"));
    }

    /** Every piece of text on a page, tables and keys included. */
    private static Map<String, List<String>> texts() {
        var out = new HashMap<String, List<String>>();
        for (var c : BOOK.chapters()) {
            var all = new ArrayList<String>();
            all.add(c.summary());
            for (var p : c.pages()) {
                all.add(p.title());
                all.addAll(p.lines());
                p.keys().forEach(all::addAll);
                if (p.table() != null) p.table().rows().forEach(all::addAll);
            }
            out.put(c.id(), all);
        }
        return out;
    }

    @Test
    void factsKeysAndCommandsAreAllFilled() throws Exception {
        var lang = json("/assets/arcaneguilds/lang/en_us.json");
        var key = Pattern.compile("\\{key:([a-z_]+)}");
        var vanilla = java.util.Set.of("sneak", "jump", "use", "attack");
        texts().forEach((chapter, lines) -> lines.forEach(line -> {
            assertFalse(BOOK.fill(line).contains("{fact"), chapter + " names an unknown fact: " + line);
            assertEquals(0, line.chars().filter(ch -> ch == '`').count() % 2, chapter + " has an open backtick: " + line);
            var m = key.matcher(line);
            while (m.find())
                assertTrue(vanilla.contains(m.group(1)) || lang.has("key.arcaneguilds." + m.group(1)),
                        chapter + " names an unknown key: " + line);
        }));
    }

    @Test
    void pagesAreWellFormed() throws Exception {
        var lang = json("/assets/arcaneguilds/lang/en_us.json");
        var ids = new HashSet<String>();
        for (var c : BOOK.chapters()) {
            assertTrue(ids.add(c.id()), "Two chapters called " + c.id());
            assertFalse(c.pages().isEmpty(), c.id() + " has pages");
            for (var p : c.pages()) {
                p.keys().forEach(row -> assertEquals(2, row.size(), c.id() + " key rows are a key and what it does"));
                if (p.table() != null) p.table().rows().forEach(row ->
                        assertEquals(p.table().head().size(), row.size(), c.id() + ", " + p.title() + ": " + row));
                p.commands().forEach(b -> assertTrue(b.command().startsWith("/"), b.command()));
            }
        }
        for (var goal : Goals.ALL) {
            assertTrue(ids.contains(goal.chapter()), goal.id() + " opens a missing chapter");
            assertTrue(lang.has("guide.arcaneguilds.goal." + goal.id()), goal.id() + " has no text");
        }
    }
}
