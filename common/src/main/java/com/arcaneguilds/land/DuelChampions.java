package com.arcaneguilds.land;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.gem.Gems;
import com.arcaneguilds.land.ChampionRules.Tally;
import com.arcaneguilds.quest.Quests;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The monthly duel Champion ({@link ChampionRules}). Rounds from a sign-up sheet and Magic Cup fights count. When the month
 * turns (or at the next start, if the server was off) the best one gets 500 gems and wears a gold "Champion" before their
 * name until the next Champion is crowned. They needn't be online: the gems wait for them.
 */
public final class DuelChampions extends SavedData {
    private static final Factory<DuelChampions> FACTORY = new Factory<>(DuelChampions::new, DuelChampions::load, null);

    private static Long testTime;

    /** The month being counted, its players, the Champion with the month they won, and whether they have been told. */
    private String month = "", crowned = "";
    private final Map<UUID, Tally> tallies = new HashMap<>();
    private UUID champion;
    private boolean told = true;

    /** GameTests stand at another time (milliseconds); null goes back to the real one. */
    public static void useTestTime(Long millis) {
        testTime = millis;
    }

    private static long time() {
        return testTime != null ? testTime : System.currentTimeMillis();
    }

    private static DuelChampions get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_duel_champions");
    }

    static DuelChampions load(CompoundTag tag, HolderLookup.Provider lookup) {
        var d = new DuelChampions();
        d.month = tag.getString("month");
        d.crowned = tag.getString("crowned");
        if (tag.hasUUID("champion")) d.champion = tag.getUUID("champion");
        d.told = !tag.contains("told") || tag.getBoolean("told");
        for (Tag t : tag.getList("players", Tag.TAG_COMPOUND)) {
            var one = (CompoundTag) t;
            if (one.hasUUID("id")) d.tallies.put(one.getUUID("id"),
                    new Tally(one.getUUID("id"), one.getInt("wins"), one.getInt("losses"), one.getLong("last")));
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putString("month", month);
        tag.putString("crowned", crowned);
        if (champion != null) tag.putUUID("champion", champion);
        tag.putBoolean("told", told);
        var list = new ListTag();
        for (var t : tallies.values()) {
            var one = new CompoundTag();
            one.putUUID("id", t.who());
            one.putInt("wins", t.wins());
            one.putInt("losses", t.losses());
            one.putLong("last", t.last());
            list.add(one);
        }
        tag.put("players", list);
        return tag;
    }

    // ---- counting ----

    /** A tournament duel was won in the arena. */
    public static void won(MinecraftServer server, UUID winner, UUID loser) {
        turn(server);
        var d = get(server);
        d.tallies.merge(winner, new Tally(winner, 1, 0, time()), (was, one) -> new Tally(winner, was.wins() + 1, was.losses(), one.last()));
        d.tallies.merge(loser, new Tally(loser, 0, 1, 0), (was, one) -> new Tally(loser, was.wins(), was.losses() + 1, was.last()));
        d.setDirty();
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 == 0) turn(server);
    }

    /** Crowns last month's best once the month is over. */
    private static void turn(MinecraftServer server) {
        var d = get(server);
        String is = ChampionRules.month(time());
        if (is.compareTo(d.month) <= 0) return;             // a clock set back crowns nobody twice
        String was = d.month;
        var best = ChampionRules.ranking(d.tallies.values());
        d.month = is;
        d.tallies.clear();
        d.setDirty();
        if (!best.isEmpty()) crown(server, d, best.getFirst(), was);
    }

    private static void crown(MinecraftServer server, DuelChampions d, Tally best, String month) {
        UUID before = d.champion;
        d.champion = best.who();
        d.crowned = month;
        d.told = false;
        server.getPlayerList().broadcastSystemMessage(text("crowned", Parties.name(server, best.who()), title(), name(month), best.wins(), ChampionRules.GEMS)
                .withStyle(ChatFormatting.YELLOW), false);
        Gems.give(server, best.who(), ChampionRules.GEMS, "duel-champion-" + month, "Duel Champion of " + month);
        for (UUID id : before == null || before.equals(d.champion) ? List.of(d.champion) : List.of(before, d.champion)) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p == null) continue;
            PlayerStore.INSTANCE.refreshName(p);
            ModNetwork.broadcastRank(p, false);
            greet(p);
        }
    }

    /** Tells the Champion, now or when they next log in, and adds the month to their list of titles. */
    static void greet(ServerPlayer p) {
        var d = get(p.server);
        if (d.told || !p.getUUID().equals(d.champion)) return;
        d.told = true;
        d.setDirty();
        Quests.grantTitle(p, "Duel Champion, " + english(d.crowned));
        p.sendSystemMessage(text("you", name(d.crowned), ChampionRules.GEMS, title()).withStyle(ChatFormatting.YELLOW));
    }

    /** Tournament duels this player has won this month. */
    public static int wins(MinecraftServer server, UUID who) {
        var t = get(server).tallies.get(who);
        return t == null ? 0 : t.wins();
    }

    // ---- showing ----

    public static boolean is(ServerPlayer p) {
        return p.server != null && p.getUUID().equals(get(p.server).champion);
    }

    /** "Champion", gold and bold. */
    public static MutableComponent title() {
        return text("title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
    }

    /** The Champion, and this month's five best. */
    static int show(CommandSourceStack src) {
        var server = src.getServer();
        turn(server);
        var d = get(server);
        src.sendSuccess(() -> d.champion == null ? text("nobody").withStyle(ChatFormatting.GRAY)
                : text("now", title(), Parties.name(server, d.champion), name(d.crowned)).withStyle(ChatFormatting.YELLOW), false);
        var best = ChampionRules.ranking(d.tallies.values());
        src.sendSuccess(() -> text(best.isEmpty() ? "empty" : "month", name(d.month), ChampionRules.GEMS).withStyle(ChatFormatting.YELLOW), false);
        for (int i = 0; i < Math.min(5, best.size()); i++) {
            var t = best.get(i);
            int place = i + 1;
            src.sendSuccess(() -> text("place", place, Parties.name(server, t.who()), t.wins(), t.losses()), false);
        }
        return 1;
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("duelevent.arcaneguilds.champion." + key, args);
    }

    private static Component name(String month) {
        var m = YearMonth.parse(month);
        return text("date", text("month_" + m.getMonthValue()), String.valueOf(m.getYear()));
    }

    private static String english(String month) {
        var m = YearMonth.parse(month);
        return m.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + m.getYear();
    }
}
