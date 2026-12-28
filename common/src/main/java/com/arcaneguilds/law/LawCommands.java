package com.arcaneguilds.law;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.law.LawRules.Crime;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.stream.Stream;

/** {@code /reputation [player or guild]}, {@code /reputation pay}, and what staff can set. */
final class LawCommands {
    private LawCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        Council.commands(d);
        d.register(Commands.literal("reputation")
                .executes(c -> {
                    LawPage.open(c.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("pay").executes(c -> {
                    var no = Law.payOff(c.getSource().getPlayerOrException());
                    if (no != null) c.getSource().sendFailure(no);
                    return no == null ? 1 : 0;
                }))
                .then(Commands.literal("edolas").executes(c -> {
                    com.arcaneguilds.world.edolas.faction.Factions.show(c.getSource(), c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("wanted").executes(c -> {
                    com.arcaneguilds.world.edolas.wanted.Wanted.show(c.getSource(), c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("staff").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            var p = EntityArgument.getPlayer(c, "player");
                            var f = Law.file(p);
                            f.debt = 0;
                            f.owed.clear();                 // or a later debt would first pay the hunter of this one
                            f.crimes.clear();
                            Law.clear(p);
                            c.getSource().sendSuccess(() -> Component.literal("Cleared the bounty, the debt and the record of " + f.name + "."), true);
                            return 1;
                        })))
                        .then(Commands.literal("add").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("points", IntegerArgumentType.integer(-20_000, 20_000)).executes(c -> {
                                    var p = EntityArgument.getPlayer(c, "player");
                                    LawData.get(p.server).deed(Law.file(p), "Set by staff", IntegerArgumentType.getInteger(c, "points"), System.currentTimeMillis());
                                    Law.changed(p);
                                    c.getSource().sendSuccess(() -> Component.literal(Law.file(p).name + "'s reputation is now " + Law.file(p).reputation + "."), true);
                                    return 1;
                                }))))
                        .then(Commands.literal("guild").then(Commands.argument("name", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name), b))
                                .then(Commands.argument("points", IntegerArgumentType.integer(-50_000, 50_000)).executes(c -> {
                                    var g = GuildData.get(c.getSource().getServer()).byName(StringArgumentType.getString(c, "name"));
                                    if (g == null) {
                                        c.getSource().sendFailure(Component.literal("There is no guild called " + StringArgumentType.getString(c, "name") + "."));
                                        return 0;
                                    }
                                    Law.guild(c.getSource().getServer(), g, IntegerArgumentType.getInteger(c, "points"));
                                    c.getSource().sendSuccess(() -> Component.literal(g.name + (g.dark ? "'s infamy is now " : "'s reputation is now ") + g.standing() + "."), true);
                                    return 1;
                                }))))
                        .then(Commands.literal("bounty").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("jewel", LongArgumentType.longArg(0, 100_000_000)).executes(c -> {
                                    var p = EntityArgument.getPlayer(c, "player");
                                    Law.file(p).bounty = LongArgumentType.getLong(c, "jewel");
                                    LawData.get(p.server).setDirty();
                                    Law.changed(p);
                                    c.getSource().sendSuccess(() -> Component.literal("The law's bounty on " + Law.file(p).name + " is now " + Jewels.amount(Law.file(p).bounty) + "."), true);
                                    return 1;
                                }))))
                        .then(Commands.literal("crime").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("crime", StringArgumentType.word())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Crime.values()).map(x -> x.name().toLowerCase(java.util.Locale.ROOT)), b))
                                        .executes(c -> {
                                            String want = StringArgumentType.getString(c, "crime");
                                            var crime = Arrays.stream(Crime.values()).filter(x -> x.name().equalsIgnoreCase(want)).findFirst().orElse(null);
                                            if (crime == null) {
                                                c.getSource().sendFailure(Component.literal("There is no crime called " + want + ". Pick one of: "
                                                        + String.join(", ", Arrays.stream(Crime.values()).map(x -> x.name().toLowerCase(java.util.Locale.ROOT)).toList()) + "."));
                                                return 0;
                                            }
                                            Law.crime(EntityArgument.getPlayer(c, "player"), crime, "");
                                            return 1;
                                        }))))
                        .then(Commands.literal("hunt").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            if (Hunters.hurry(EntityArgument.getPlayer(c, "player"))) return 1;
                            c.getSource().sendFailure(Component.literal("The Rune Knights can't come: no stars, or the player is in the city, busy with something, or on a train."));
                            return 0;
                        }))))
                .then(Commands.argument("who", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Stream.concat(
                                c.getSource().getServer().getPlayerList().getPlayers().stream().map(p -> p.getGameProfile().getName()),
                                GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name)), b))
                        .executes(c -> about(c.getSource(), StringArgumentType.getString(c, "who")))));
    }

    private static int about(CommandSourceStack src, String who) {
        int found = 0;
        var g = GuildData.get(src.getServer()).byName(who);
        if (g != null) {
            var rank = LawRules.guildRank(g.standing());
            src.sendSuccess(() -> Law.guildTag(g).append(Component.literal(" " + rank.title(g.dark) + (g.dark ? ", infamy " : ", reputation ") + String.format(java.util.Locale.ROOT, "%,d", g.standing())
                    + (rank.next() == null ? "" : " (" + rank.next().title(g.dark) + " at " + String.format(java.util.Locale.ROOT, "%,d", rank.next().from) + ")")).withStyle(ChatFormatting.GOLD)), false);
            found++;
        }
        for (var f : LawData.get(src.getServer()).all()) if (f.name.equalsIgnoreCase(who)) {
            var name = LawRules.name(f.reputation);
            src.sendSuccess(() -> Component.literal(f.name + ": ").append(Component.literal(name.title).withStyle(s -> s.withColor(name.colour)))
                    .append(Component.literal(", reputation " + String.format(java.util.Locale.ROOT, "%,d", f.reputation)))
                    .append(f.bounty > 0 ? Law.red(". Wanted " + LawRules.label(f.stars()) + " for " + Jewels.amount(f.bounty)) : Component.empty()), false);
            found++;
            break;
        }
        if (found == 0) src.sendFailure(Component.literal("There is no mage or guild called " + who + " here."));
        return found;
    }
}
