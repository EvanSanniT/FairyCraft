package com.arcaneguilds.guild;

import com.arcaneguilds.core.command.ModCommands;
import com.arcaneguilds.land.GuildClaims;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * How somebody new gets into a guild without knowing anybody (launch audit, Jan 2 2027): an open guild takes everyone,
 * any other can be asked. The Guild Master answers now or when they are back, and the answer finds the asker the same way.
 */
public final class Joining {
    private Joining() {}

    /** How long a request waits for an answer, and how many a guild keeps. */
    static final long WAIT = 7 * 24 * 60 * 60_000L;
    static final int MOST = 30;

    /** Somebody who would like to join; {@code yes} once the Guild Master has let them in and they only have to click. */
    record Ask(String name, long at, boolean yes) {}

    /** Kept with each guild. */
    public static final class Door {
        /** Whether anybody may walk in. */
        public boolean open;
        /** Who was sent away: an open door isn't open for them, but an invitation or a yes still is. */
        final java.util.Set<UUID> out = new java.util.HashSet<>();
        final Map<UUID, Ask> asks = new LinkedHashMap<>();

        /** Everybody whose request still counts. */
        Map<UUID, Ask> asks() {
            long now = System.currentTimeMillis();
            asks.values().removeIf(a -> now - a.at > WAIT);
            return asks;
        }

        CompoundTag save() {
            var t = new CompoundTag();
            t.putBoolean("open", open);
            var list = new ListTag();
            asks().forEach((id, a) -> {
                var o = new CompoundTag();
                o.putUUID("id", id);
                o.putString("name", a.name);
                o.putLong("at", a.at);
                o.putBoolean("yes", a.yes);
                list.add(o);
            });
            t.put("asks", list);
            var gone = new ListTag();
            for (var id : out) gone.add(net.minecraft.nbt.NbtUtils.createUUID(id));
            t.put("out", gone);
            return t;
        }

        void load(CompoundTag t) {
            open = t.getBoolean("open");
            for (Tag x : t.getList("out", Tag.TAG_INT_ARRAY)) out.add(net.minecraft.nbt.NbtUtils.loadUUID(x));
            for (Tag x : t.getList("asks", Tag.TAG_COMPOUND)) {
                var o = (CompoundTag) x;
                if (o.hasUUID("id")) asks.put(o.getUUID("id"), new Ask(o.getString("name"), o.getLong("at"), o.getBoolean("yes")));
            }
        }
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("message.arcaneguilds.guild." + key, args);
    }

    public static MutableComponent button(String key, String command, ChatFormatting colour) {
        return text(key).withStyle(s -> s.withColor(colour).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
    }

    public static void init() {
        PlayerEvent.PLAYER_JOIN.register(p -> {
            var data = GuildData.get(p.server);
            var mine = data.of(p.getUUID());
            if (mine != null) {
                if (mine.leader.equals(p.getUUID())) waiting(p, mine);
                return;
            }
            for (var g : data.all()) {
                var a = g.door.asks().get(p.getUUID());
                if (a != null && a.yes) welcome(p, g);
            }
        });
    }

    /** Whether this player may join right away. */
    public static boolean may(GuildData.Guild g, UUID who) {
        var a = g.door.asks().get(who);
        return g.door.open && !g.door.out.contains(who) || g.invited(who) || a != null && a.yes;
    }

    /** Somebody joined a guild: nobody has to answer their other requests any more. */
    public static void joined(GuildData data, UUID who) {
        for (var g : data.all()) g.door.asks.remove(who);
    }

    /** Somebody was removed from a guild. */
    public static void sentAway(GuildData.Guild g, UUID who) {
        g.door.out.add(who);
    }

    /** What stands behind a guild in {@code /guild list} for somebody who is in none. */
    public static Component offer(GuildData.Guild g, ServerPlayer p) {
        if (GuildClaims.memberCapRefusal(g) != null) return text("full").withStyle(ChatFormatting.DARK_GRAY);
        if (may(g, p.getUUID())) return button("click_join", "/guild join " + g.name, ChatFormatting.GREEN);
        if (g.door.asks().containsKey(p.getUUID())) return text("asked_already").withStyle(ChatFormatting.DARK_GRAY);
        return button("click_ask", "/guild ask " + g.name, ChatFormatting.AQUA);
    }

    /** Null when the request is on its way, else what is in the way. */
    public static @Nullable Component ask(ServerPlayer p, String name) {
        var data = GuildData.get(p.server);
        var g = data.byName(name);
        if (g == null) return text("no_such");
        if (data.of(p.getUUID()) != null) return text("already_in");
        var council = com.arcaneguilds.law.Council.noGuild(p);
        if (council != null) return council;
        if (may(g, p.getUUID())) {
            welcome(p, g);
            return null;
        }
        if (GuildClaims.memberCapRefusal(g) != null) return Component.literal(GuildClaims.memberCapRefusal(g));
        if (g.door.asks().containsKey(p.getUUID())) return text("ask_twice", g.name);
        if (g.door.asks().size() >= MOST) return text("ask_many", g.name);
        g.door.asks.put(p.getUUID(), new Ask(p.getGameProfile().getName(), System.currentTimeMillis(), false));
        data.changed();
        var master = p.server.getPlayerList().getPlayer(g.leader);
        p.sendSystemMessage(text(master == null ? "ask_sent_away" : "ask_sent", ModCommands.tag(g)).withStyle(ChatFormatting.GREEN));
        if (master != null) line(master, p.getGameProfile().getName());
        return null;
    }

    private static void line(ServerPlayer master, String name) {
        master.sendSystemMessage(text("asks", Component.literal(name).withStyle(ChatFormatting.YELLOW)).append(" ")
                .append(button("click_yes", "/guild accept " + name, ChatFormatting.GREEN)).append(" ")
                .append(button("click_no", "/guild refuse " + name, ChatFormatting.RED)));
    }

    /** Shows the Guild Master who is waiting; false when nobody is. */
    private static boolean waiting(ServerPlayer p, GuildData.Guild g) {
        var names = g.door.asks().values().stream().filter(a -> !a.yes).map(Ask::name).toList();
        names.forEach(n -> line(p, n));
        return !names.isEmpty();
    }

    private static void welcome(ServerPlayer p, GuildData.Guild g) {
        p.sendSystemMessage(text("let_in", ModCommands.tag(g)).append(" ").append(button("click_join", "/guild join " + g.name, ChatFormatting.GREEN)));
    }

    /** The Guild Master answers a request. Null when done, else what is in the way. */
    public static @Nullable Component answer(ServerPlayer p, String name, boolean yes) {
        var data = GuildData.get(p.server);
        var g = data.of(p.getUUID());
        if (g == null) return text("not_in");
        if (!g.leader.equals(p.getUUID())) return text("not_leader");
        var who = g.door.asks().entrySet().stream().filter(e -> !e.getValue().yes && e.getValue().name.equalsIgnoreCase(name)).map(Map.Entry::getKey).findFirst().orElse(null);
        if (who == null) return text("nobody_asks", name);
        if (yes && GuildClaims.memberCapRefusal(g) != null) return Component.literal(GuildClaims.memberCapRefusal(g));
        var ask = g.door.asks.remove(who);
        data.changed();
        var there = p.server.getPlayerList().getPlayer(who);
        if (!yes) {
            p.sendSystemMessage(text("refused", ask.name).withStyle(ChatFormatting.GRAY));
            if (there != null) there.sendSystemMessage(text("refused_you", ModCommands.tag(g)).withStyle(ChatFormatting.GRAY));
            return null;
        }
        // They still say yes themselves: a week later they may have thought better of it.
        g.door.asks.put(who, new Ask(ask.name, System.currentTimeMillis(), true));
        p.sendSystemMessage(text(there == null ? "accepted_away" : "accepted", ask.name).withStyle(ChatFormatting.GREEN));
        if (there != null) welcome(there, g);
        return null;
    }

    private static @Nullable Component open(ServerPlayer p, boolean open) {
        var data = GuildData.get(p.server);
        var g = data.of(p.getUUID());
        if (g == null) return text("not_in");
        if (!g.leader.equals(p.getUUID())) return text("not_leader");
        g.door.open = open;
        data.changed();
        p.sendSystemMessage(text(open ? "now_open" : "now_closed", ModCommands.tag(g)).withStyle(ChatFormatting.GREEN));
        return null;
    }

    private interface Deed {
        @Nullable Component go(ServerPlayer p, String name);
    }

    private static int done(CommandSourceStack src, @Nullable Component no) {
        if (no != null) src.sendFailure(no);
        return no == null ? 1 : 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> named(String word, java.util.function.Function<ServerPlayer, Stream<String>> names, Deed deed) {
        return Commands.literal(word).then(Commands.argument("name", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(c.getSource().getPlayer() == null ? Stream.<String>empty() : names.apply(c.getSource().getPlayer()), b))
                .executes(c -> done(c.getSource(), deed.go(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name")))));
    }

    private static Stream<String> askers(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        return g == null ? Stream.empty() : g.door.asks().values().stream().filter(a -> !a.yes).map(Ask::name);
    }

    /** {@code /guild open | close | ask | asks | accept | refuse}. */
    public static void commands(LiteralArgumentBuilder<CommandSourceStack> guild) {
        guild.then(named("ask", p -> GuildData.get(p.server).all().stream().map(g -> g.name), Joining::ask))
                .then(named("accept", Joining::askers, (p, name) -> answer(p, name, true)))
                .then(named("refuse", Joining::askers, (p, name) -> answer(p, name, false)))
                .then(Commands.literal("asks").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    var g = GuildData.get(p.server).of(p.getUUID());
                    if (g == null) return done(c.getSource(), text("not_in"));
                    if (!g.leader.equals(p.getUUID())) return done(c.getSource(), text("not_leader"));
                    if (!waiting(p, g)) p.sendSystemMessage(text("asks_none").withStyle(ChatFormatting.GRAY));
                    return 1;
                }))
                .then(Commands.literal("open").executes(c -> done(c.getSource(), open(c.getSource().getPlayerOrException(), true))))
                .then(Commands.literal("close").executes(c -> done(c.getSource(), open(c.getSource().getPlayerOrException(), false))));
    }
}
