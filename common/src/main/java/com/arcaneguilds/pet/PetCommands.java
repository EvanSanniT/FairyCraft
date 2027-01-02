package com.arcaneguilds.pet;

import com.arcaneguilds.core.launch.Welcome;
import com.arcaneguilds.core.platform.Permissions;
import com.arcaneguilds.crate.Crates;
import com.arcaneguilds.moderation.Moderation;
import com.mojang.brigadier.CommandDispatcher;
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

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** {@code /pet} for players, and the staff commands behind it. */
public final class PetCommands {
    private PetCommands() {}

    private static final SimpleCommandExceptionType NO_PET = new SimpleCommandExceptionType(Component.translatable("pet.arcaneguilds.cmd.unknown"));

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        var staff = Permissions.require(Permissions.STAFF);
        var eggs = Commands.literal("eggs").executes(c -> {
            EggOffers.show(c.getSource().getPlayerOrException());
            return 1;
        });
        for (String option : List.of("ask", "auto", "off", "take", "skip"))
            eggs.then(Commands.literal(option).executes(c -> EggOffers.act(c.getSource().getPlayerOrException(), option)));
        d.register(Commands.literal("pet").executes(c -> list(c.getSource().getPlayerOrException()))
                .then(eggs)
                .then(Commands.literal("out").then(pet(false).executes(PetCommands::out)))
                .then(Commands.literal("away").executes(c -> {
                    Pets.call(c.getSource().getPlayerOrException(), null);
                    return 1;
                }))
                .then(Commands.literal("name").then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(c -> Pets.name(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "name")) ? 1 : 0)))
                .then(Commands.literal("give").requires(staff).then(Moderation.playerArg().then(pet(true).executes(c -> staff(c, true)))))
                .then(Commands.literal("take").requires(staff).then(Moderation.playerArg().then(pet(true).executes(c -> staff(c, false))))));
    }

    /** {@code /staff names pet}. */
    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> staffNames() {
        return Commands.literal("pet").then(Moderation.playerArg()
                .then(Commands.literal("clear").executes(c -> names(c, false, "names_cleared")))
                .then(Commands.literal("block").executes(c -> names(c, true, "names_blocked")))
                .then(Commands.literal("allow").executes(c -> names(c, false, "names_allowed"))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> pet(boolean all) {
        return Commands.argument("pet", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(
                Stream.concat(all ? Stream.of("all") : Stream.empty(), Arrays.stream(PetKind.values()).map(PetKind::id)), b));
    }

    private static List<PetKind> pets(CommandContext<CommandSourceStack> c, boolean all) throws CommandSyntaxException {
        String said = StringArgumentType.getString(c, "pet");
        if (all && said.equals("all")) return List.of(PetKind.values());
        var kind = PetKind.of(said);
        if (kind == null) throw NO_PET.create();
        return List.of(kind);
    }

    private static int list(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("pet.arcaneguilds.cmd.title").withStyle(s -> s.withColor(Crates.GOLD).withBold(true)));
        String out = PetData.get(p.server).of(p.getUUID()).out;
        int n = 0;
        for (var kind : PetKind.values()) {
            boolean mine = Pets.owns(p.server, p.getUUID(), kind);
            var line = Component.literal("  ").append(Component.translatable(kind.key()).withStyle(s -> mine ? s.withColor(kind.colour) : s.withColor(ChatFormatting.DARK_GRAY)));
            if (mine) {
                n++;
                line.append(" ").append(out.equals(kind.id()) ? Welcome.button(Component.translatable("pet.arcaneguilds.cmd.away"), "/pet away")
                        : Welcome.button(Component.translatable("pet.arcaneguilds.cmd.call"), "/pet out " + kind.id()));
            }
            p.sendSystemMessage(line);
        }
        p.sendSystemMessage(Component.translatable(n == 0 ? "pet.arcaneguilds.cmd.none" : "pet.arcaneguilds.cmd.hint").withStyle(ChatFormatting.GRAY));
        EggOffers.show(p);
        return n;
    }

    private static int out(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var kind = pets(c, false).getFirst();
        if (Pets.call(c.getSource().getPlayerOrException(), kind)) return 1;
        c.getSource().sendFailure(Component.translatable("pet.arcaneguilds.cmd.not_yours", Component.translatable(kind.key())));
        return 0;
    }

    private static int staff(CommandContext<CommandSourceStack> c, boolean give) throws CommandSyntaxException {
        var server = c.getSource().getServer();
        int n = 0;
        for (var who : Moderation.players(c)) for (var kind : pets(c, true)) {
            boolean done = give ? Pets.give(server, who.getId(), kind) : Pets.take(server, who.getId(), kind);
            if (!done) continue;
            n++;
            c.getSource().sendSuccess(() -> Component.translatable("pet.arcaneguilds.cmd." + (give ? "gave" : "took"), who.getName(), Component.translatable(kind.key())), true);
            var p = give ? server.getPlayerList().getPlayer(who.getId()) : null;
            if (p != null) p.sendSystemMessage(Component.translatable("pet.arcaneguilds.got", Component.translatable(kind.key()).withColor(kind.colour)).withColor(Crates.GOLD)
                    .append(" ").append(Welcome.button(Component.translatable("pet.arcaneguilds.cmd.call"), "/pet out " + kind.id())));
        }
        if (n == 0) c.getSource().sendFailure(Component.translatable("pet.arcaneguilds.cmd." + (give ? "had" : "had_not")));
        return n;
    }

    private static int names(CommandContext<CommandSourceStack> c, boolean block, String said) throws CommandSyntaxException {
        int n = 0;
        for (var who : Moderation.players(c)) {
            if (said.equals("names_allowed")) PetData.get(c.getSource().getServer()).edit(who.getId()).noNames = false;
            else Pets.clearNames(c.getSource().getServer(), who.getId(), block);
            c.getSource().sendSuccess(() -> Component.translatable("pet.arcaneguilds.cmd." + said, who.getName()), true);
            n++;
        }
        return n;
    }
}
