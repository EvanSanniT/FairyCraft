package com.arcaneguilds.land;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
 * {@code /party}: small groups (up to {@link LandRules#MAX_PARTY}) for taking on challenges together, apart from
 * guilds. Party mates can't hurt each other outside a duel, magic treats them as allies, and a Tartaros Cube run
 * started by a party member invites the whole party wherever they are. Parties last until the server restarts.
 */
public final class Parties {
    private Parties() {}

    public static final class Party {
        UUID leader;
        final Set<UUID> members = new LinkedHashSet<>();
        final Map<UUID, Long> invites = new HashMap<>();

        public UUID leader() {
            return leader;
        }

        public Set<UUID> members() {
            return members;
        }
    }

    private static final Map<UUID, Party> BY_PLAYER = new HashMap<>();

    public static Party of(UUID id) {
        return BY_PLAYER.get(id);
    }

    public static Party of(ServerPlayer p) {
        return of(p.getUUID());
    }

    public static boolean same(ServerPlayer a, ServerPlayer b) {
        Party p = of(a);
        return p != null && a != b && p == of(b);
    }

    /** Online party mates of a player, not counting them. */
    public static List<ServerPlayer> mates(ServerPlayer p) {
        List<ServerPlayer> out = new ArrayList<>();
        Party party = of(p);
        if (party == null) return out;
        for (UUID m : party.members) {
            if (m.equals(p.getUUID())) continue;
            ServerPlayer o = p.server.getPlayerList().getPlayer(m);
            if (o != null) out.add(o);
        }
        return out;
    }

    static void tell(MinecraftServer server, Party party, Component msg) {
        for (UUID m : party.members) {
            ServerPlayer o = server.getPlayerList().getPlayer(m);
            if (o != null) o.sendSystemMessage(msg);
        }
    }

    static MutableComponent line(String s) {
        return Component.literal(s).withStyle(ChatFormatting.AQUA);
    }

    static String name(MinecraftServer server, UUID id) {
        ServerPlayer o = server.getPlayerList().getPlayer(id);
        if (o != null) return o.getGameProfile().getName();
        var cached = server.getProfileCache() == null ? null : server.getProfileCache().get(id).orElse(null);
        return cached == null ? id.toString().substring(0, 8) : cached.getName();
    }

    // ---- actions ----

    static int create(ServerPlayer p) {
        if (of(p) != null) {
            p.sendSystemMessage(Component.literal("You're already in a party. /party leave first.").withStyle(ChatFormatting.RED));
            return 0;
        }
        Party party = new Party();
        party.leader = p.getUUID();
        party.members.add(p.getUUID());
        BY_PLAYER.put(p.getUUID(), party);
        p.sendSystemMessage(line("Squad created. Invite friends with /squad invite <player>."));
        return 1;
    }

    static int invite(ServerPlayer p, ServerPlayer who) {
        Party party = of(p);
        String no = LandRules.partyInviteRefusal(party != null, party != null && party.leader.equals(p.getUUID()),
                party == null ? 1 : party.members.size(), of(who) != null, p == who);
        if (no != null) {
            p.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return 0;
        }
        if (party == null) {
            create(p);
            party = of(p);
        }
        party.invites.put(who.getUUID(), p.server.getTickCount() + LandRules.PARTY_INVITE_SECONDS * 20L);
        String cmd = "/party join " + p.getGameProfile().getName();
        who.sendSystemMessage(line(p.getGameProfile().getName() + " invites you to their party. ")
                .append(GuildClaims.button("[Join]", cmd, ChatFormatting.GREEN)));
        p.sendSystemMessage(line("Invited " + who.getGameProfile().getName() + " (" + LandRules.PARTY_INVITE_SECONDS + "s to answer)."));
        return 1;
    }

    static int join(ServerPlayer p, ServerPlayer leader) {
        Party party = of(leader);
        if (of(p) != null) {
            p.sendSystemMessage(Component.literal("You're already in a party.").withStyle(ChatFormatting.RED));
            return 0;
        }
        Long until = party == null ? null : party.invites.get(p.getUUID());
        if (until == null || until < p.server.getTickCount()) {
            p.sendSystemMessage(Component.literal("That party hasn't invited you, or the invitation ran out.").withStyle(ChatFormatting.RED));
            return 0;
        }
        if (party.members.size() >= LandRules.MAX_PARTY) {
            p.sendSystemMessage(Component.literal("That party is full.").withStyle(ChatFormatting.RED));
            return 0;
        }
        party.invites.remove(p.getUUID());
        party.members.add(p.getUUID());
        BY_PLAYER.put(p.getUUID(), party);
        tell(p.server, party, line(p.getGameProfile().getName() + " joined the party (" + party.members.size() + "/" + LandRules.MAX_PARTY + ")."));
        return 1;
    }

    static void remove(MinecraftServer server, Party party, UUID id, String why) {
        party.members.remove(id);
        BY_PLAYER.remove(id);
        if (party.members.isEmpty()) return;
        if (party.leader.equals(id)) party.leader = pickLeader(server, party);
        tell(server, party, line(why + " " + name(server, party.leader) + " leads the party."));
    }

    static UUID pickLeader(MinecraftServer server, Party party) {
        for (UUID m : party.members) if (server.getPlayerList().getPlayer(m) != null) return m;
        return party.members.iterator().next();
    }

    static int leave(ServerPlayer p) {
        Party party = of(p);
        if (party == null) {
            p.sendSystemMessage(Component.literal("You're not in a party.").withStyle(ChatFormatting.RED));
            return 0;
        }
        remove(p.server, party, p.getUUID(), p.getGameProfile().getName() + " left the party.");
        p.sendSystemMessage(line("You left the party."));
        return 1;
    }

    static int kick(ServerPlayer p, String target) {
        Party party = of(p);
        if (party == null || !party.leader.equals(p.getUUID())) {
            p.sendSystemMessage(Component.literal("Only the party leader can remove members.").withStyle(ChatFormatting.RED));
            return 0;
        }
        for (UUID m : party.members)
            if (!m.equals(p.getUUID()) && name(p.server, m).equalsIgnoreCase(target)) {
                ServerPlayer o = p.server.getPlayerList().getPlayer(m);
                if (o != null) o.sendSystemMessage(line("You were removed from the party."));
                remove(p.server, party, m, name(p.server, m) + " was removed from the party.");
                return 1;
            }
        p.sendSystemMessage(Component.literal("No party member called " + target + ".").withStyle(ChatFormatting.RED));
        return 0;
    }

    static int promote(ServerPlayer p, ServerPlayer who) {
        Party party = of(p);
        if (party == null || !party.leader.equals(p.getUUID()) || of(who) != party || who == p) {
            p.sendSystemMessage(Component.literal("Only the leader can hand the party to another member.").withStyle(ChatFormatting.RED));
            return 0;
        }
        party.leader = who.getUUID();
        tell(p.server, party, line(who.getGameProfile().getName() + " now leads the party."));
        return 1;
    }

    static int disband(ServerPlayer p) {
        Party party = of(p);
        if (party == null || !party.leader.equals(p.getUUID())) {
            p.sendSystemMessage(Component.literal("Only the party leader can disband it.").withStyle(ChatFormatting.RED));
            return 0;
        }
        tell(p.server, party, line("The party was disbanded."));
        for (UUID m : party.members) BY_PLAYER.remove(m);
        party.members.clear();
        return 1;
    }

    static int list(ServerPlayer p) {
        Party party = of(p);
        if (party == null) {
            p.sendSystemMessage(line("You're not in a party. /party create, or /party invite <player> to start one."));
            return 0;
        }
        p.sendSystemMessage(line("Party (" + party.members.size() + "/" + LandRules.MAX_PARTY + "):"));
        for (UUID m : party.members) {
            ServerPlayer o = p.server.getPlayerList().getPlayer(m);
            String status = o == null ? "offline"
                    : Math.round(o.getHealth()) + "/" + Math.round(o.getMaxHealth()) + " HP, "
                    + o.level().dimension().location().getPath().replace('_', ' ');
            p.sendSystemMessage(Component.literal(" " + (m.equals(party.leader) ? "\u2605 " : "  ") + name(p.server, m) + " (" + status + ")")
                    .withStyle(o == null ? ChatFormatting.GRAY : ChatFormatting.WHITE));
        }
        return party.members.size();
    }

    static int chat(ServerPlayer p, String msg) {
        Party party = of(p);
        if (party == null) {
            p.sendSystemMessage(Component.literal("You're not in a party.").withStyle(ChatFormatting.RED));
            return 0;
        }
        tell(p.server, party, Component.literal("[Party] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(p.getGameProfile().getName() + ": " + msg).withStyle(ChatFormatting.WHITE)));
        return 1;
    }

    /** A leader who logs out hands the party to someone online. */
    public static void quit(ServerPlayer p) {
        Party party = of(p);
        if (party == null || !party.leader.equals(p.getUUID())) return;
        for (UUID m : party.members)
            if (!m.equals(p.getUUID()) && p.server.getPlayerList().getPlayer(m) != null) {
                party.leader = m;
                tell(p.server, party, line(p.getGameProfile().getName() + " logged out; " + name(p.server, m) + " leads the party."));
                return;
            }
    }

    public static void reset() {
        BY_PLAYER.clear();
    }

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        for (String root : java.util.List.of("party", "squad")) d.register(Commands.literal(root)
                .executes(c -> list(c.getSource().getPlayerOrException()))
                .then(Commands.literal("create").executes(c -> create(c.getSource().getPlayerOrException())))
                .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> invite(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("join").then(Commands.argument("leader", EntityArgument.player())
                        .executes(c -> join(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "leader")))))
                .then(Commands.literal("leave").executes(c -> leave(c.getSource().getPlayerOrException())))
                .then(Commands.literal("kick").then(Commands.argument("player", StringArgumentType.word())
                        .executes(c -> kick(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "player")))))
                .then(Commands.literal("leader").then(Commands.argument("player", EntityArgument.player())
                        .executes(c -> promote(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("warp").executes(c -> PartyWarp.warp(c.getSource().getPlayerOrException())))
                .then(Commands.literal("disband").executes(c -> disband(c.getSource().getPlayerOrException())))
                .then(Commands.literal("chat").then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(c -> chat(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "message"))))));
    }
}
