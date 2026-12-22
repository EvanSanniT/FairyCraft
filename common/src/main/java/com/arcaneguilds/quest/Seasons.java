package com.arcaneguilds.quest;

import com.arcaneguilds.core.launch.WeeklyBounty;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.mojang.brigadier.CommandDispatcher;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Step 4.14: seasons ({@link SeasonRules}). Quests, world events and the Magnolia Magic Cup give Season Marks; each of
 * five tiers pays once a season. {@code /season} shows this week's theme, the season and your marks;
 * {@code /season top} its ten best. Marks live with the world and start over with each season; what was earned stays.
 */
public final class Seasons {
    private Seasons() {}

    private static Long testWeek;

    /** GameTests stand in another week; null goes back to the real one. */
    public static void useTestWeek(Long week) {
        testWeek = week;
    }

    public static long week() {
        return testWeek != null ? testWeek : WeeklyBounty.thisWeek();
    }

    public static SeasonRules.Theme theme() {
        return SeasonRules.theme(week());
    }

    static void init() {
        PlayerEvent.PLAYER_JOIN.register(p -> {
            var t = theme();
            p.sendSystemMessage(Component.literal(t.title + ": ").withStyle(ChatFormatting.GOLD)
                    .append(Component.literal(t.news + ". /season shows your Season Marks.").withStyle(ChatFormatting.GRAY)));
        });
    }

    public static int marks(ServerPlayer p) {
        var m = Data.get(p.server).fresh().players.get(p.getUUID());
        return m == null ? 0 : m.marks;
    }

    /** Adds Season Marks and pays every tier they reach. */
    public static void add(ServerPlayer p, int marks) {
        if (marks <= 0) return;
        var d = Data.get(p.server).fresh();
        var m = d.players.computeIfAbsent(p.getUUID(), id -> new Marks());
        m.name = p.getGameProfile().getName();
        m.marks += marks;
        int from = m.paid, to = SeasonRules.tier(m.marks);
        m.paid = Math.max(from, to);
        d.setDirty();
        for (int tier = from; tier < to; tier++) pay(p, tier, d.season);
    }

    /** Tier rewards. Items follow the player's own magic, like every cache and satchel. */
    private static void pay(ServerPlayer p, int tier, int season) {
        long unit = WorldEvents.jewel(Quests.rating(p));
        String got = switch (tier) {
            case 0 -> {
                Jewels.pay(p.server, p.getUUID(), unit * 2, "FairyCraft: season tier");
                yield unit * 2 + " Jewel";
            }
            case 1 -> {
                com.arcaneguilds.magic.Armour.grantReward(p, Rarity.RARE);
                yield "a Rare Armour Cache";
            }
            case 2 -> {
                com.arcaneguilds.magic.ItemFinds.grantReward(p, Rarity.RARE);
                Jewels.pay(p.server, p.getUUID(), unit * 4, "FairyCraft: season tier");
                yield "a Rare Magic Item Satchel and " + unit * 4 + " Jewel";
            }
            case 3 -> {
                com.arcaneguilds.magic.Armour.grantReward(p, Rarity.EPIC);
                Quests.scroll(p, "pool");
                yield "an Epic Armour Cache and a Spell Scroll";
            }
            default -> {
                com.arcaneguilds.magic.ItemFinds.grantReward(p, Rarity.EPIC);
                Quests.grantTitle(p, "Season Legend");
                boolean harvest = Math.floorMod(season - 1, SeasonRules.SEASONS.size()) == 0;
                if (harvest) com.arcaneguilds.magic.cosmetic.Wardrobe.grant(p, "outfit_festival_haori");
                yield "an Epic Magic Item Satchel, the title Season Legend" + (harvest ? " and the Harvest Festival Haori" : "");
            }
        };
        p.sendSystemMessage(Component.literal(SeasonRules.seasonName(season) + ", tier " + SeasonRules.TIERS.get(tier) + ": ")
                .withStyle(ChatFormatting.GOLD).append(Component.literal("you earned " + got + ".").withStyle(ChatFormatting.YELLOW)));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .7f, 1.2f);
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("season").executes(c -> show(c.getSource()))
                .then(Commands.literal("top").executes(c -> top(c.getSource()))));
    }

    private static int show(CommandSourceStack src) {
        var t = theme();
        int season = SeasonRules.season(week());
        long day = java.time.LocalDate.now(java.time.ZoneOffset.UTC).toEpochDay();
        src.sendSuccess(() -> Component.literal(SeasonRules.seasonName(season) + " (" + SeasonRules.daysLeft(day) + " days left)")
                .withStyle(ChatFormatting.GOLD), false);
        src.sendSuccess(() -> Component.literal("This week is " + t.title + ": " + t.news + ".").withStyle(ChatFormatting.YELLOW), false);
        var p = src.getPlayer();
        if (p == null) return 1;
        int marks = marks(p), tier = SeasonRules.tier(marks), next = SeasonRules.nextAt(marks);
        src.sendSuccess(() -> Component.literal("Your Season Marks: " + marks + (tier > 0 ? ", tier " + SeasonRules.TIERS.get(tier - 1) : "")
                + (next > 0 ? ". " + (next - marks) + " more for " + SeasonRules.TIERS.get(tier) + "." : ". Every tier is yours.")), false);
        return 1;
    }

    private static int top(CommandSourceStack src) {
        var best = Data.get(src.getServer()).fresh().best(10);
        src.sendSuccess(() -> Component.literal(SeasonRules.seasonName(SeasonRules.season(week())) + ": most Season Marks")
                .withStyle(ChatFormatting.GOLD), false);
        if (best.isEmpty()) src.sendSuccess(() -> Component.literal("Nobody has any yet."), false);
        for (int i = 0; i < best.size(); i++) {
            String line = (i + 1) + ". " + best.get(i).name + ": " + best.get(i).marks;
            src.sendSuccess(() -> Component.literal(line), false);
        }
        return best.size();
    }

    static final class Marks {
        String name = "";
        int marks, paid;
    }

    static final class Data extends SavedData {
        int season = Integer.MIN_VALUE;
        final Map<UUID, Marks> players = new HashMap<>();
        static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_season");
        }

        /** This data, emptied first if a new season has begun. */
        Data fresh() {
            int now = SeasonRules.season(week());
            if (season != now) {
                season = now;
                players.clear();
                setDirty();
            }
            return this;
        }

        List<Marks> best(int n) {
            var all = new ArrayList<>(players.values());
            all.sort(Comparator.comparingInt((Marks m) -> m.marks).reversed().thenComparing(m -> m.name));
            return all.subList(0, Math.min(n, all.size()));
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            d.season = tag.getInt("season");
            var list = tag.getCompound("players");
            for (String id : list.getAllKeys()) {
                var t = list.getCompound(id);
                var m = new Marks();
                m.name = t.getString("name");
                m.marks = t.getInt("marks");
                m.paid = t.getInt("paid");
                d.players.put(UUID.fromString(id), m);
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putInt("season", season);
            var list = new CompoundTag();
            players.forEach((id, m) -> {
                var t = new CompoundTag();
                t.putString("name", m.name);
                t.putInt("marks", m.marks);
                t.putInt("paid", m.paid);
                list.put(id.toString(), t);
            });
            tag.put("players", list);
            return tag;
        }
    }
}
