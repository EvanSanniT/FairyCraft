package com.arcaneguilds.quest;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Quest parties (Evan, Dec 19 2026): any quest, story included, can be done as a party of up to {@link #MAX} made
 * with {@code /party}. Members within {@link #RANGE} blocks, in the same world, share kill credit, and when one of
 * them finishes a quest every member there who is on it (or already finished it and came to help) finishes it too.
 * Nothing is split: each member is paid as if they had done it alone, by their own first-clear and repeat rules.
 * Parties live in memory and end when the server restarts.
 */
public final class Party {
    private Party() {}

    public static final int MAX = 4;
    public static final double RANGE = 64;
    static final int INVITE_TICKS = 20 * 60;

    private static final Map<UUID, Set<UUID>> parties = new HashMap<>();   // member -> the shared member set
    private static final Map<UUID, UUID> invites = new HashMap<>();        // invited -> inviter
    private static final Map<UUID, Long> inviteTime = new HashMap<>();

    /** Every member of {@code p}'s party (p first), or just p. */
    public static List<UUID> members(ServerPlayer p) {
        var set = parties.get(p.getUUID());
        var out = new ArrayList<UUID>();
        out.add(p.getUUID());
        if (set != null) for (UUID u : set) if (!u.equals(p.getUUID())) out.add(u);
        return out;
    }

    /** {@code p} and the online members within {@link #RANGE} blocks of them in the same world. */
    public static List<ServerPlayer> nearby(ServerPlayer p) {
        var out = new ArrayList<ServerPlayer>();
        out.add(p);
        var set = parties.get(p.getUUID());
        if (set == null || p.getServer() == null) return out;
        for (UUID u : set) {
            if (u.equals(p.getUUID())) continue;
            var other = p.getServer().getPlayerList().getPlayer(u);
            if (other != null && other.isAlive() && other.level() == p.level()
                    && other.distanceToSqr(p) <= RANGE * RANGE) out.add(other);
        }
        return out;
    }

    public static boolean together(ServerPlayer a, ServerPlayer b) {
        var set = parties.get(a.getUUID());
        return set != null && set.contains(b.getUUID());
    }

    /** Test and command helper: puts {@code b} in {@code a}'s party. False when full or b is in another party. */
    public static boolean join(ServerPlayer a, ServerPlayer b) {
        if (a == b || parties.containsKey(b.getUUID())) return false;
        var set = parties.computeIfAbsent(a.getUUID(), k -> {
            var s = new LinkedHashSet<UUID>();
            s.add(a.getUUID());
            return s;
        });
        if (set.size() >= MAX) return false;
        set.add(b.getUUID());
        parties.put(b.getUUID(), set);
        return true;
    }

    public static void leave(ServerPlayer p) {
        var set = parties.remove(p.getUUID());
        if (set == null) return;
        set.remove(p.getUUID());
        if (set.size() <= 1) for (UUID u : new ArrayList<>(set)) parties.remove(u);
        if (p.getServer() != null) for (UUID u : set) {
            var other = p.getServer().getPlayerList().getPlayer(u);
            if (other != null) other.sendSystemMessage(Component.literal(p.getScoreboardName()
                    + (set.size() <= 1 ? " left. Your party is over." : " left the party.")).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Server stop: parties are not saved. */
    public static void clear() {
        parties.clear();
        invites.clear();
        inviteTime.clear();
    }

    // ------------------------------------------------------------------ commands

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("party")
                .executes(Party::list)
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player())
                        .executes(Party::invite)))
                .then(Commands.literal("accept").executes(Party::accept))
                .then(Commands.literal("leave").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (!parties.containsKey(p.getUUID())) {
                        c.getSource().sendFailure(Component.literal("You aren't in a party."));
                        return 0;
                    }
                    leave(p);
                    c.getSource().sendSuccess(() -> Component.literal("You left the party."), false);
                    return 1;
                }))
                .then(Commands.literal("list").executes(Party::list)));
    }

    private static int list(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException();
        if (!parties.containsKey(p.getUUID())) {
            c.getSource().sendSuccess(() -> Component.literal("No party. /party invite <player> makes one (up to "
                    + MAX + "). Members within " + (int) RANGE + " blocks share quest credit and each get the full reward."), false);
            return 0;
        }
        var names = new ArrayList<String>();
        MinecraftServer server = c.getSource().getServer();
        for (UUID u : members(p)) {
            var other = server.getPlayerList().getPlayer(u);
            names.add(other == null ? "(away)" : other.getScoreboardName());
        }
        c.getSource().sendSuccess(() -> Component.literal("Party (" + names.size() + "/" + MAX + "): "
                + String.join(", ", names)), false);
        return names.size();
    }

    private static int invite(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException();
        var target = EntityArgument.getPlayer(c, "player");
        if (target == p) {
            c.getSource().sendFailure(Component.literal("You can't invite yourself."));
            return 0;
        }
        if (members(p).size() >= MAX) {
            c.getSource().sendFailure(Component.literal("Your party is full (" + MAX + ")."));
            return 0;
        }
        if (parties.containsKey(target.getUUID())) {
            c.getSource().sendFailure(Component.literal(target.getScoreboardName() + " is already in a party."));
            return 0;
        }
        invites.put(target.getUUID(), p.getUUID());
        inviteTime.put(target.getUUID(), p.serverLevel().getGameTime());
        target.sendSystemMessage(Component.literal(p.getScoreboardName() + " invites you to their party. ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal("[Accept]").withStyle(Style.EMPTY.withColor(ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/party accept")))));
        c.getSource().sendSuccess(() -> Component.literal("Invited " + target.getScoreboardName() + "."), false);
        return 1;
    }

    private static int accept(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        var p = c.getSource().getPlayerOrException();
        UUID from = invites.remove(p.getUUID());
        Long at = inviteTime.remove(p.getUUID());
        var inviter = from == null ? null : c.getSource().getServer().getPlayerList().getPlayer(from);
        if (inviter == null || at == null || p.serverLevel().getGameTime() - at > INVITE_TICKS) {
            c.getSource().sendFailure(Component.literal("No party invite waiting."));
            return 0;
        }
        if (!join(inviter, p)) {
            c.getSource().sendFailure(Component.literal("That party is full, or you're already in one."));
            return 0;
        }
        for (UUID u : members(p)) {
            var other = c.getSource().getServer().getPlayerList().getPlayer(u);
            if (other != null) other.sendSystemMessage(Component.literal(p.getScoreboardName()
                    + " joined the party (" + members(p).size() + "/" + MAX + ").").withStyle(ChatFormatting.GOLD));
        }
        return 1;
    }
}
