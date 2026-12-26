package com.arcaneguilds.core.launch;

import com.arcaneguilds.staff.StaffSetups;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The Hall of Firsts (Evan, Dec 18 2026): the first player to reach a milestone is announced to the whole server and
 * written into the hall for good; {@code /firsts} shows it. The first {@link LaunchRules#FOUNDING_GUILDS} guilds
 * founded are the Founding Guilds. Creative and spectator players never claim a first, and staff can clear a wrong
 * one with {@code /firsts reset <key>}.
 */
public final class Firsts {
    private Firsts() {}

    /** True while a staff command changes a player: what staff hand out is no first. */
    public static boolean paused;

    /** Runs what staff do to a player: nothing it changes counts as a first. */
    public static void quietly(Runnable change) {
        boolean was = paused;
        paused = true;
        try {
            change.run();
        } finally {
            paused = was;
        }
    }

    public record Entry(String title, String who, String date) {}

    /** Claims a first for one player. Returns true if it was new. */
    public static boolean claim(ServerPlayer p, String key, String title) {
        if (p == null || p.isCreative() || p.isSpectator() || paused || StaffSetups.testing(p)) return false;
        return claim(p.server, key, title, p.getGameProfile().getName());
    }

    /** Claims a first for a group (a party that downed a boss); players in creative or spectator are left out. */
    public static boolean claimGroup(Collection<ServerPlayer> players, String key, String title) {
        List<String> names = new ArrayList<>();
        MinecraftServer server = null;
        for (ServerPlayer p : players) {
            if (p.isCreative() || p.isSpectator() || StaffSetups.testing(p)) continue;
            names.add(p.getGameProfile().getName());
            server = p.server;
        }
        if (server == null) return false;
        return claim(server, key, title, String.join(", ", names));
    }

    static boolean claim(MinecraftServer server, String key, String title, String who) {
        if (server == null || who.isEmpty()) return false;
        Data d = Data.get(server);
        if (d.firsts.containsKey(key)) return false;
        d.firsts.put(key, new Entry(title, who, LocalDate.now(ZoneOffset.UTC).toString()));
        d.setDirty();
        announce(server, LaunchRules.firstLine(who, title));
        return true;
    }

    /** Called when a guild is founded: the first four become Founding Guilds. */
    public static void guildFounded(MinecraftServer server, String guild) {
        Data d = Data.get(server);
        if (d.founders.contains(guild) || d.founders.size() >= LaunchRules.FOUNDING_GUILDS) return;
        d.founders.add(guild);
        d.setDirty();
        String line = LaunchRules.foundingLine(guild, d.founders.size());
        if (line != null && d.founders.size() > d.announced) {       // a place that came free again isn't news twice
            d.announced = d.founders.size();
            announce(server, line);
        }
    }

    /** Called when a guild ends: its founding place is open to the next guild. */
    public static void guildEnded(MinecraftServer server, String guild) {
        Data d = Data.get(server);
        if (d.founders.remove(guild)) d.setDirty();
    }

    /** Called when staff rename a guild: it keeps its founding place. */
    public static void guildRenamed(MinecraftServer server, String from, String to) {
        Data d = Data.get(server);
        int at = d.founders.indexOf(from);
        if (at < 0) return;
        d.founders.set(at, to);
        d.setDirty();
    }

    public static boolean isFounder(MinecraftServer server, String guild) {
        return Data.get(server).founders.contains(guild);
    }

    private static void announce(MinecraftServer server, String line) {
        server.getPlayerList().broadcastSystemMessage(
                Component.literal(line).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (ServerPlayer p : server.getPlayerList().getPlayers())
            p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                    SoundSource.PLAYERS, .6f, 1.2f);
    }

    public static void commands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("firsts")
                .executes(c -> show(c.getSource()))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("key", StringArgumentType.word()).executes(c -> {
                            String key = StringArgumentType.getString(c, "key");
                            Data d = Data.get(c.getSource().getServer());
                            boolean gone = d.firsts.remove(key) != null || d.founders.remove(key);
                            if (gone) d.setDirty();
                            c.getSource().sendSuccess(() -> Component.literal(gone ? "Cleared " + key + "."
                                    : "No first or founding guild called " + key + "."), true);
                            return gone ? 1 : 0;
                        }))));
    }

    private static int show(CommandSourceStack src) {
        Data d = Data.get(src.getServer());
        src.sendSuccess(() -> Component.literal("Hall of Firsts").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        if (d.firsts.isEmpty()) src.sendSuccess(() -> Component.literal(" Nobody yet. Be the first.")
                .withStyle(ChatFormatting.GRAY), false);
        d.firsts.forEach((key, e) -> src.sendSuccess(() -> Component.literal(" \u2605 " + e.who() + ": the first " + e.title()
                + " (" + e.date() + ")").withStyle(ChatFormatting.YELLOW), false));
        src.sendSuccess(() -> Component.literal("Founding Guilds (" + d.founders.size() + " of "
                + LaunchRules.FOUNDING_GUILDS + ")").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (int i = 0; i < d.founders.size(); i++) {
            String line = " " + (i + 1) + ". [" + d.founders.get(i) + "]";
            src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    public static final class Data extends SavedData {
        final Map<String, Entry> firsts = new LinkedHashMap<>();
        final List<String> founders = new ArrayList<>();
        /** The highest founding place announced so far. */
        int announced;

        static final SavedData.Factory<Data> FACTORY = new SavedData.Factory<>(Data::new, Data::load, null);

        public static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_firsts");
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            CompoundTag f = tag.getCompound("firsts");
            for (String key : f.getAllKeys()) {
                CompoundTag e = f.getCompound(key);
                d.firsts.put(key, new Entry(e.getString("title"), e.getString("who"), e.getString("date")));
            }
            for (Tag t : tag.getList("founders", Tag.TAG_STRING)) d.founders.add(t.getAsString());
            d.announced = Math.max(tag.getInt("announced"), d.founders.size());
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            CompoundTag f = new CompoundTag();
            firsts.forEach((key, e) -> {
                CompoundTag t = new CompoundTag();
                t.putString("title", e.title());
                t.putString("who", e.who());
                t.putString("date", e.date());
                f.put(key, t);
            });
            tag.put("firsts", f);
            ListTag list = new ListTag();
            for (String g : founders) list.add(StringTag.valueOf(g));
            tag.put("founders", list);
            tag.putInt("announced", announced);
            return tag;
        }
    }
}
