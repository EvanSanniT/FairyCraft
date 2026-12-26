package com.arcaneguilds.law;

import com.arcaneguilds.core.command.ModCommands;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.quest.DarkJobs;
import com.arcaneguilds.quest.GuildBoard;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.quest.Quests;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Dark guilds (Evan, Dec 25 2026): a Guild Master can turn their back on the Magic Council. The guild then goes by its infamy
 * instead of its reputation, finds dark jobs on its board, may trade with the {@link Broker} and is fair game for the
 * Council's officers. A last job for the Guild Master leads back to the law.
 */
public final class Dark {
    private Dark() {}

    public static MutableComponent purple(String s) {
        return Component.literal(s).withStyle(st -> st.withColor(0xB070E0));
    }

    public static boolean member(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        return g != null && g.dark;
    }

    /** Officers and dark guilds fight each other as they like, and so do two dark guilds. */
    static boolean fair(ServerPlayer a, ServerPlayer v) {
        return member(v) && (Council.member(a) || member(a));
    }

    // ---- jobs ----

    /** Whether a job hangs on the board for somebody. */
    public static boolean offered(ServerPlayer p, String id) {
        var g = GuildData.get(p.server).of(p.getUUID());
        return g != null && g.dark && DarkJobs.offered(id, DarkRules.jobs(g.infamy), g.leader.equals(p.getUUID()), Quests.rating(p));
    }

    /** Why somebody can't take a job, or null. */
    public static @Nullable String refusal(ServerPlayer p, String id) {
        if (!offered(p, id)) return "This job isn't for you.";
        if (DarkJobs.tier(id) != DarkJobs.REDEMPTION) return null;
        var f = Law.file(p);
        return f.bounty > 0 || f.debt > 0 ? "The Council talks to nobody with a bounty or a debt. Settle that first." : null;
    }

    /** A job that paid {@code pay} is done, or the way back. */
    public static void done(ServerPlayer p, int tier, boolean clean, int pay) {
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g == null || !g.dark) return;
        if (tier == DarkJobs.REDEMPTION) {
            if (g.leader.equals(p.getUUID())) lawful(p.server, g);
            return;
        }
        int bonus = DarkRules.bonus(pay, clean);
        if (bonus > 0) {
            Jewels.pay(p, bonus, "FairyCraft: dark job unseen");
            p.sendSystemMessage(purple("Nobody can prove a thing: +" + Jewels.amount(bonus) + "."));
        }
        int points = DarkRules.infamy(tier, clean);
        p.sendSystemMessage(purple("[" + g.name + "] " + (clean ? "Nobody saw your face." : "They saw your face.") + " Infamy +" + points + "."));
        Law.guild(p.server, g, points);
        if (!clean) Law.crime(p, Crime.DARK_JOB, "");                          // Evan: the jobs themselves don't touch a mage's reputation
    }

    /** Whoever left a dark guild leaves its jobs. */
    public static void check(ServerPlayer p) {
        if (!member(p)) GuildBoard.dropDark(p);
    }

    // ---- from one side to the other ----

    /** Why a Guild Master can't take the guild over to the dark side now, or null. */
    static @Nullable String refusal(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g == null) return "You aren't in a guild.";
        if (!g.leader.equals(p.getUUID())) return "Only the Guild Master decides that.";
        if (g.dark) return g.name + " is a dark guild already. The way back is on your quest board, among the dark jobs.";
        long wait = g.lawfulSince + DarkRules.BACK - System.currentTimeMillis();
        return g.lawfulSince > 0 && wait > 0 ? "Your guild has only just come back to the law. Ask again in " + Math.max(1, Math.round(wait / (double) LawRules.DAY)) + " days." : null;
    }

    /** One thing a mage has to show before they can lead a dark guild. */
    record Proof(String text, boolean there) {}

    static List<Proof> proofs(ServerPlayer p) {
        long jewel = Jewels.balance(p);
        int quests = Quests.finished(p);
        return List.of(
                new Proof("Be a C-Class mage: level " + DarkRules.LEVEL + ", or any Prestige", DarkRules.strong(Quests.rating(p))),
                new Proof("Finish " + DarkRules.QUESTS + " quests, you have " + quests, quests >= DarkRules.QUESTS),
                new Proof("Pay " + Jewels.amount(DarkRules.TRIBUTE) + " to the underworld, you have " + Jewels.amount(jewel), jewel >= DarkRules.TRIBUTE));
    }

    /** The list of proofs with what is still missing, or null when everything is there. */
    public static @Nullable Component missing(ServerPlayer p) {
        var proofs = proofs(p);
        return proofs.stream().allMatch(Proof::there) ? null : list(purple("The underworld doesn't trust you with a dark guild yet:"), proofs);
    }

    private static MutableComponent list(MutableComponent head, List<Proof> proofs) {
        for (var x : proofs) head.append(Component.literal("\n - " + x.text + (x.there ? ": done" : ": missing")).withStyle(x.there ? ChatFormatting.GREEN : ChatFormatting.RED));
        return head;
    }

    /** Null when it is done, else what is in the way. */
    public static @Nullable Component turn(ServerPlayer p) {
        String no = refusal(p);
        if (no != null) return Component.literal(no);
        var missing = missing(p);
        if (missing != null) return missing;
        if (!Jewels.charge(p, DarkRules.TRIBUTE, "FairyCraft: dark guild")) return Component.literal("You don't have " + Jewels.amount(DarkRules.TRIBUTE) + ".");
        var g = GuildData.get(p.server).of(p.getUUID());
        dark(p.server, g);
        var market = Broker.where(p);
        p.sendSystemMessage(purple("Your quest board has dark jobs now. Do them unseen and nobody can prove a thing." + (market == null ? "" : " The Black Market Broker trades with you " + market + ".")));
        return null;
    }

    static void dark(MinecraftServer server, GuildData.Guild g) {
        g.dark = true;
        g.infamy = 0;
        GuildData.get(server).changed();
        var law = LawData.get(server);
        for (var id : g.members) {                                           // nobody serves both
            var m = server.getPlayerList().getPlayer(id);
            if (m != null) Council.leave(m, false);
            else law.file(id).trust = -1;
        }
        law.setDirty();
        tell(server, g, purple("[Magic Council] " + g.name + " has turned its back on the law. It is a dark guild from now on.").withStyle(ChatFormatting.BOLD), true);
    }

    static void lawful(MinecraftServer server, GuildData.Guild g) {
        g.dark = false;
        g.infamy = 0;
        g.lawfulSince = System.currentTimeMillis();
        GuildData.get(server).changed();
        tell(server, g, Council.blue("[Magic Council] " + g.name + " has paid its debt and is a lawful guild again. Its old name counts once more."), false);
    }

    private static void tell(MinecraftServer server, GuildData.Guild g, Component news, boolean bad) {
        server.getPlayerList().broadcastSystemMessage(news, false);
        for (var id : g.members) {
            var m = server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            m.playNotifySound(bad ? SoundEvents.WITHER_SPAWN : SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .5f, bad ? .7f : 1);
            check(m);
            PlayerStore.INSTANCE.refreshName(m);
            ModNetwork.sync(m);
            Law.changed(m);
        }
    }

    // ---- commands ----

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("guild")
                .then(Commands.literal("dark").executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            String no = refusal(p);
                            if (no != null) {
                                c.getSource().sendFailure(Component.literal(no));
                                return 0;
                            }
                            var missing = missing(p);
                            if (missing != null) {
                                c.getSource().sendFailure(missing);
                                return 0;
                            }
                            p.sendSystemMessage(purple("Make your guild a dark guild?").withStyle(ChatFormatting.BOLD));
                            for (String s : List.of("It costs you " + Jewels.amount(DarkRules.TRIBUTE) + ".", "You get dark jobs on your board and the black market. A job nobody saw pays " + DarkRules.UNSEEN + "% more.", "Your guild starts with no infamy. Its reputation waits until you come back.",
                                    "Members leave the Magic Council, and its officers may attack any of you.", "Your board only has jobs for villains. They don't hurt your reputation, but whoever is seen at one gets a bounty.",
                                    "There is a way back, but it is a hard fight."))
                                p.sendSystemMessage(Component.literal(" - " + s).withStyle(ChatFormatting.GRAY));
                            p.sendSystemMessage(Council.click("/guild dark confirm"));
                            return 1;
                        })
                        .then(Commands.literal("confirm").executes(c -> {
                            var no = turn(c.getSource().getPlayerOrException());
                            if (no != null) c.getSource().sendFailure(no);
                            return no == null ? 1 : 0;
                        })))
                .then(Commands.literal("market").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    String where = Broker.trades(p) ? Broker.where(p) : null;
                    c.getSource().sendSuccess(() -> purple(where == null ? "Black market? Never heard of it." : "The Black Market Broker trades " + where + "."), false);
                    return where == null ? 0 : 1;
                }))
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("dark").then(Commands.argument("guild", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name), b))
                                .then(Commands.argument("dark", BoolArgumentType.bool()).executes(c -> {
                                    var server = c.getSource().getServer();
                                    var g = GuildData.get(server).byName(StringArgumentType.getString(c, "guild"));
                                    if (g == null || g.dark == BoolArgumentType.getBool(c, "dark")) {
                                        c.getSource().sendFailure(Component.literal(g == null
                                                ? "There is no guild called " + StringArgumentType.getString(c, "guild") + "."
                                                : g.name + " is already " + (g.dark ? "a dark guild." : "lawful.")));
                                        return 0;
                                    }
                                    if (g.dark) lawful(server, g);
                                    else dark(server, g);
                                    c.getSource().sendSuccess(() -> ModCommands.tag(g).append(g.dark ? " is a dark guild now." : " is lawful now."), true);
                                    return 1;
                                }))))));
    }

    /** Where somebody of the quest world stands, in words, or null. */
    static @Nullable String place(ServerPlayer p, String npc) {
        var at = QuestPlaces.of(p.server).nearest(npc, p);
        return at == null ? null : "at " + at.pos().getX() + ", " + at.pos().getY() + ", " + at.pos().getZ();
    }
}
