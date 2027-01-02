package com.arcaneguilds.crate;

import com.arcaneguilds.core.platform.Permissions;
import com.arcaneguilds.moderation.Moderation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;

/** {@code /crate}: a player's keys, odds and waiting prizes; for staff, giving crates, keys and fragments. */
public final class CrateCommands {
    private CrateCommands() {}

    private static final SimpleCommandExceptionType NO_CRATE = new SimpleCommandExceptionType(Component.translatable("crate.arcaneguilds.cmd.unknown"));
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("MMM d HH:mm").withZone(ZoneOffset.UTC);

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var staff = Permissions.require(Permissions.STAFF);
        dispatcher.register(Commands.literal("vote").executes(c -> Votes.show(c.getSource().getPlayerOrException())));
        dispatcher.register(Commands.literal("crate")
                .executes(c -> mine(c.getSource().getPlayerOrException()))
                .then(Commands.literal("odds").then(crateArg(false).executes(c -> {
                    Crates.show(c.getSource().getPlayerOrException(), crate(c), null);
                    return 1;
                })))
                .then(Commands.literal("claim").executes(c -> Crates.claim(c.getSource().getPlayerOrException())))
                .then(Commands.literal("give").requires(staff).then(Moderation.playerArg().then(crateArg(false).executes(c -> {
                    var kind = crate(c);
                    return each(c, "crate.arcaneguilds.cmd.gave", 1, Component.translatable("block.arcaneguilds.crate_" + kind.id()),
                            who -> Crates.hand(c.getSource().getServer(), who, new ItemStack(CrateRegistry.ITEMS.get(kind).get())));
                }))))
                .then(Commands.literal("podium").requires(staff).then(Moderation.playerArg().then(crateArg(false).executes(c -> {
                    var kind = crate(c);
                    return each(c, "crate.arcaneguilds.cmd.gave", 1, Component.translatable("block.arcaneguilds.crate_podium_" + kind.id()),
                            who -> Crates.hand(c.getSource().getServer(), who, new ItemStack(CrateRegistry.PODIUM_ITEMS.get(kind).get())));
                }))))
                .then(Commands.literal("key").requires(staff).then(Moderation.playerArg().then(crateArg(false)
                        .executes(c -> keys(c, 1))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 640)).executes(c -> keys(c, IntegerArgumentType.getInteger(c, "count")))))))
                .then(Commands.literal("fragment").requires(staff).then(Moderation.playerArg().then(crateArg(true)
                        .executes(c -> fragments(c, 1))
                        .then(Commands.argument("count", IntegerArgumentType.integer(1, 640)).executes(c -> fragments(c, IntegerArgumentType.getInteger(c, "count")))))))
                .then(Commands.literal("log").requires(staff).then(Moderation.playerArg().executes(CrateCommands::log)))
                // only the console (level 4, and nobody typing): not an operator in game, a command block or a datapack
                .then(Commands.literal("vote").requires(s -> s.getEntity() == null && s.hasPermission(4)).then(Moderation.playerArg()
                        .executes(c -> vote(c, ""))
                        .then(Commands.argument("site", StringArgumentType.greedyString()).executes(c -> vote(c, StringArgumentType.getString(c, "site"))))))
                .then(Commands.literal("reload").requires(staff).executes(CrateCommands::reload)));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> crateArg(boolean fragments) {
        return Commands.argument("crate", StringArgumentType.word()).suggests((c, b) ->
                SharedSuggestionProvider.suggest(Arrays.stream(CrateKind.values()).filter(k -> k.fragments || !fragments).map(CrateKind::id), b));
    }

    private static CrateKind crate(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var kind = CrateKind.of(StringArgumentType.getString(c, "crate"));
        if (kind == null) throw NO_CRATE.create();
        return kind;
    }

    private static int mine(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("crate.arcaneguilds.cmd.title").withStyle(s -> s.withColor(Crates.GOLD).withBold(true)));
        for (var kind : CrateKind.values()) {
            var line = Component.translatable("block.arcaneguilds.crate_" + kind.id()).withColor(brighter(kind.colour))
                    .append(Component.literal(": ").append(Component.translatable("crate.arcaneguilds.cmd.keys", Crates.keys(p, kind))).withStyle(ChatFormatting.WHITE));
            if (kind.fragments) line.append(Component.literal(", ").append(Component.translatable("crate.arcaneguilds.cmd.fragments",
                    Crates.fragments(p, kind), CrateRules.FRAGMENTS)).withStyle(ChatFormatting.WHITE));
            p.sendSystemMessage(line);
            for (int i = 0; i < kind.earn.size(); i++)
                p.sendSystemMessage(Component.literal("  ").append(Component.translatable("crate.arcaneguilds.earn." + kind.id() + "." + i)).withStyle(ChatFormatting.GRAY));
        }
        int waiting = CrateData.get(p.server).waiting(p.getUUID()).stream().mapToInt(ItemStack::getCount).sum();
        if (waiting > 0) Crates.tell(p, Component.translatable("crate.arcaneguilds.claim.login", waiting));
        return 1;
    }

    /** Dark crate colours, light enough to read in chat. */
    static int brighter(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        return (r + (255 - r) / 3) << 16 | (g + (255 - g) / 3) << 8 | b + (255 - b) / 3;
    }

    private static int keys(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
        var kind = crate(c);
        return each(c, "crate.arcaneguilds.cmd.gave", n, Crates.keyName(kind), who -> Crates.giveKeys(c.getSource().getServer(), who, kind, n));
    }

    private static int fragments(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
        var kind = crate(c);
        if (!kind.fragments) {
            c.getSource().sendFailure(Component.translatable("crate.arcaneguilds.cmd.no_fragments", Component.translatable("block.arcaneguilds.crate_" + kind.id())));
            return 0;
        }
        return each(c, "crate.arcaneguilds.cmd.gave", n, Crates.fragmentName(kind), who -> Crates.giveFragments(c.getSource().getServer(), who, kind, n, false));
    }

    private static int each(CommandContext<CommandSourceStack> c, String said, int n, Component what, java.util.function.Consumer<java.util.UUID> give) throws CommandSyntaxException {
        int done = 0;
        for (var who : Moderation.players(c)) {
            give.accept(who.getId());
            c.getSource().sendSuccess(() -> Component.translatable(said, n, what, who.getName()), true);
            done++;
        }
        return done;
    }

    private static int log(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int n = 0;
        for (var who : Moderation.players(c)) {
            var log = CrateData.get(c.getSource().getServer()).log(who.getId());
            c.getSource().sendSuccess(() -> Component.translatable(log.isEmpty() ? "crate.arcaneguilds.cmd.log_none" : "crate.arcaneguilds.cmd.log", who.getName()).withColor(Crates.GOLD), false);
            for (var o : log) {
                var kind = CrateKind.of(o.crate());
                c.getSource().sendSuccess(() -> Component.literal(WHEN.format(Instant.ofEpochMilli(o.at())) + " UTC  ").withStyle(ChatFormatting.GRAY)
                        .append(Component.literal((kind == null ? o.crate() : kind.title) + ": " + o.prize()).withStyle(ChatFormatting.WHITE)), false);
                n++;
            }
        }
        return n;
    }

    /** What a vote listener runs. A vote that doesn't count says why in the log, so the setup can be checked. */
    private static int vote(CommandContext<CommandSourceStack> c, String said) {
        var server = c.getSource().getServer();
        String name = StringArgumentType.getString(c, "player"), why = null;
        var site = said.isEmpty() ? null : VoteSites.find(said);
        var who = Moderation.known(server, name);
        if (VoteSites.all().isEmpty()) why = "cmd.vote_closed";
        else if (!said.isEmpty() && site == null) why = "cmd.vote_site";
        else if (who == null) why = "cmd.vote_player";
        else if (!Votes.receive(server, who, site == null ? "" : site.name(), Votes.today())) why = "cmd.vote_again";
        if (why == null) return 1;
        var text = Component.translatable("crate.arcaneguilds." + why, name, said);
        com.mojang.logging.LogUtils.getLogger().warn("Vote not counted: {}", text.getString());
        c.getSource().sendFailure(text);
        return 0;
    }

    private static int reload(CommandContext<CommandSourceStack> c) {
        CrateTables.load(c.getSource().getServer().getResourceManager());
        VoteSites.load();
        for (String w : VoteSites.problems()) c.getSource().sendFailure(Component.literal(VoteSites.FILE + ": " + w));
        var wrong = CrateTables.problems();
        if (wrong.isEmpty() && VoteSites.problems().isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable("crate.arcaneguilds.cmd.reloaded").withColor(Crates.GOLD), true);
            return 1;
        }
        wrong.forEach((kind, list) -> {
            c.getSource().sendFailure(Component.translatable("crate.arcaneguilds.cmd.shut", Component.translatable("block.arcaneguilds.crate_" + kind.id())));
            for (String line : list) c.getSource().sendFailure(Component.literal("  " + line));
        });
        return 0;
    }
}
