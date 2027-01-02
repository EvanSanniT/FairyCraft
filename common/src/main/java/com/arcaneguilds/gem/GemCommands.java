package com.arcaneguilds.gem;

import com.arcaneguilds.core.platform.Permissions;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.moderation.Moderation;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.stream.Stream;

/** {@code /shop}, {@code /gems}, {@code /home} and {@code /guildhall}. */
public final class GemCommands {
    private GemCommands() {}

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d HH:mm").withZone(ZoneOffset.UTC);
    private static final SuggestionProvider<CommandSourceStack> HOMES = (c, b) -> SharedSuggestionProvider.suggest(
            c.getSource().getPlayer() == null ? java.util.Set.<String>of() : GemData.get(c.getSource().getServer()).of(c.getSource().getPlayer().getUUID()).homes.keySet(), b);

    private static int lacrima(CommandSourceStack src, boolean on) {
        var d = GemData.get(src.getServer());
        d.sellsLacrima = on;
        d.setDirty();
        src.sendSuccess(() -> Gems.text(on ? "cmd.lacrima_on" : "cmd.lacrima_off"), true);
        return 1;
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("shop").executes(c -> show(c.getSource().getPlayerOrException())));
        // gems are money: only the console (and the web store through it) and full operators
        d.register(Commands.literal("gems")
                .executes(c -> show(c.getSource().getPlayerOrException()))
                .then(Commands.literal("history").executes(c -> log(c.getSource(), c.getSource().getPlayerOrException().getGameProfile())))
                .then(Commands.literal("give").requires(s -> s.hasPermission(4)).then(Moderation.playerArg()
                        .then(Commands.argument("gems", IntegerArgumentType.integer(1, GemRules.MOST)).executes(c -> give(c, ""))
                                .then(Commands.argument("order", StringArgumentType.word()).executes(c -> give(c, StringArgumentType.getString(c, "order")))))))
                .then(Commands.literal("take").requires(s -> s.hasPermission(4)).then(Moderation.playerArg()
                        .then(Commands.argument("gems", IntegerArgumentType.integer(1, GemRules.MOST)).executes(GemCommands::take))))
                .then(Commands.literal("refund").requires(s -> s.hasPermission(4))
                        .then(Commands.argument("order", StringArgumentType.word()).executes(GemCommands::refund)))
                .then(Commands.literal("log").requires(s -> s.hasPermission(4)).then(Moderation.playerArg().executes(c -> {
                    var who = who(c);
                    return who == null ? 0 : log(c.getSource(), who);
                })))
                .then(Commands.literal("lacrima").requires(s -> s.hasPermission(4))
                        .then(Commands.literal("on").executes(c -> lacrima(c.getSource(), true)))
                        .then(Commands.literal("off").executes(c -> lacrima(c.getSource(), false))))
                .then(Commands.literal("reload").requires(s -> s.hasPermission(4)).executes(c -> {
                    if (!StoreLink.load()) {
                        c.getSource().sendFailure(Gems.text("cmd.store_bad", StoreLink.FILE));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> StoreLink.url().isEmpty() ? Gems.text("cmd.store_none") : Gems.text("cmd.store", StoreLink.url()), true);
                    return 1;
                })));

        d.register(Commands.literal("home").executes(c -> Homes.list(c.getSource().getPlayerOrException()))
                .then(Commands.argument("home", StringArgumentType.word()).suggests(HOMES)
                        .executes(c -> Homes.go(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "home")))));
        d.register(Commands.literal("sethome").executes(c -> Homes.set(c.getSource().getPlayerOrException(), "home"))
                .then(Commands.argument("home", StringArgumentType.word()).suggests(HOMES)
                        .executes(c -> Homes.set(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "home")))));
        d.register(Commands.literal("delhome")
                .then(Commands.argument("home", StringArgumentType.word()).suggests(HOMES)
                        .executes(c -> Homes.delete(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "home")))));

        d.register(Commands.literal("guildhall").executes(c -> GuildPerks.status(c.getSource().getPlayerOrException()))
                .then(Commands.literal("welcome").then(Commands.argument("text", StringArgumentType.greedyString())
                        .executes(c -> GuildPerks.welcome(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "text")))))
                .then(Commands.literal("music").then(Commands.argument("song", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("off"), GuildPerks.SONGS.stream()), b))
                        .executes(c -> GuildPerks.music(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "song")))))
                .then(Commands.literal("clear").requires(Permissions.require(Permissions.STAFF))
                        .then(Commands.argument("guild", StringArgumentType.greedyString()).executes(c -> {
                            var g = GuildData.get(c.getSource().getServer()).byName(StringArgumentType.getString(c, "guild"));
                            if (g == null) {
                                c.getSource().sendFailure(Gems.text("hall.unknown"));
                                return 0;
                            }
                            g.welcome = "";
                            GuildData.get(c.getSource().getServer()).setDirty();
                            c.getSource().sendSuccess(() -> Gems.text("hall.cleared", g.name), true);
                            return 1;
                        }))));
    }

    private static int show(ServerPlayer p) {
        Gems.show(p);
        return 1;
    }

    /** By account id, with or without dashes, or by name for whoever has been here before. */
    static GameProfile find(MinecraftServer server, String said) {
        String id = said.replace("-", "");
        if (id.matches("[0-9a-fA-F]{32}")) {
            var uuid = new UUID(Long.parseUnsignedLong(id.substring(0, 16), 16), Long.parseUnsignedLong(id.substring(16), 16));
            var online = server.getPlayerList().getPlayer(uuid);
            return online != null ? online.getGameProfile() : new GameProfile(uuid, said);
        }
        return Moderation.known(server, said);
    }

    private static GameProfile who(CommandContext<CommandSourceStack> c) {
        String said = StringArgumentType.getString(c, "player");
        var who = find(c.getSource().getServer(), said);
        if (who == null) fail(c, Gems.text("cmd.unknown", said));
        return who;
    }

    /** Also in the log: a web store shows its owner nothing of what a command answers. */
    private static int fail(CommandContext<CommandSourceStack> c, Component why) {
        LogUtils.getLogger().warn("Gems: \"{}\" did nothing: {}", c.getInput(), why.getString());
        c.getSource().sendFailure(why);
        return 0;
    }

    private static int give(CommandContext<CommandSourceStack> c, String order) {
        var who = who(c);
        if (who == null) return 0;
        int gems = IntegerArgumentType.getInteger(c, "gems");
        String why = order.isEmpty() ? "From " + c.getSource().getTextName() : "Web store, order " + order;
        if (!Gems.give(c.getSource().getServer(), who.getId(), gems, order, why)) return fail(c, Gems.text("cmd.again", order));
        c.getSource().sendSuccess(() -> Gems.text("cmd.gave", gems, who.getName(), Gems.balance(c.getSource().getServer(), who.getId())), true);
        return gems;
    }

    private static int take(CommandContext<CommandSourceStack> c) {
        var who = who(c);
        if (who == null) return 0;
        int gems = IntegerArgumentType.getInteger(c, "gems");
        Gems.take(c.getSource().getServer(), who.getId(), gems, "Taken by " + c.getSource().getTextName());
        c.getSource().sendSuccess(() -> Gems.text("cmd.took", gems, who.getName(), Gems.balance(c.getSource().getServer(), who.getId())), true);
        return gems;
    }

    private static int refund(CommandContext<CommandSourceStack> c) {
        String order = StringArgumentType.getString(c, "order");
        var o = Gems.refund(c.getSource().getServer(), order);
        if (o == null) return fail(c, Gems.text("cmd.no_order", order));
        c.getSource().sendSuccess(() -> Gems.text("cmd.refunded", order, o.gems(), Gems.balance(c.getSource().getServer(), o.who())), true);
        return 1;
    }

    private static int log(CommandSourceStack to, GameProfile who) {
        var me = GemData.get(to.getServer()).of(who.getId());
        to.sendSuccess(() -> Gems.text("cmd.log", who.getName(), me.gems).withColor(Gems.COLOUR), false);
        // a player sees the last twenty; the console sees all that are kept
        for (var e : me.log.subList(0, to.getEntity() == null ? me.log.size() : Math.min(20, me.log.size())))
            to.sendSuccess(() -> Component.literal(WHEN.format(Instant.ofEpochMilli(e.at())) + " UTC  ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal((e.change() > 0 ? "+" : "") + e.change()).withStyle(e.change() > 0 ? ChatFormatting.GREEN : ChatFormatting.RED))
                    .append(Component.literal("  " + e.why()).withStyle(ChatFormatting.WHITE)), false);
        return me.log.size();
    }
}
