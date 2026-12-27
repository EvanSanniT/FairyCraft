package com.arcaneguilds.law;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.law.CouncilRules.Rank;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.quest.GuildBoard;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import org.jetbrains.annotations.Nullable;

/**
 * The Magic Council's officers (Evan, Dec 25 2026): there is one Council, players join it at its hall with a clean name,
 * rise by doing missions and bringing in the wanted, and are out the moment they commit a crime.
 */
public final class Council {
    private Council() {}

    /** The clerk in the Council's hall. */
    public static final String CLERK = "council_clerk";
    private static final int BLUE = 0x7AB8F0;

    public static MutableComponent blue(String s) {
        return Component.literal(s).withStyle(st -> st.withColor(BLUE));
    }

    public static boolean member(ServerPlayer p) {
        return Law.file(p).trust >= 0;
    }

    /** An officer's rank, or null for everybody else. */
    public static @Nullable Rank rank(ServerPlayer p) {
        int trust = Law.file(p).trust;
        return trust < 0 ? null : CouncilRules.rank(trust);
    }

    /** Why somebody can't join, or null. */
    static @Nullable String refusal(ServerPlayer p) {
        var f = Law.file(p);
        int remembered = 0;
        for (var c : Crime.values()) remembered += f.crimesOf(c);
        var magic = PlayerStore.INSTANCE.magic(p);
        return CouncilRules.refuses(magic.prestige() == 0 && magic.level() < LawRules.NEW_LEVEL, f.bounty, f.debt, remembered, f.reputation, f.barred - System.currentTimeMillis());
    }

    /** An officer's rank and how far the next one is, or nothing for everybody else. */
    public static String standing(ServerPlayer p) {
        var rank = rank(p);
        int trust = Law.file(p).trust;
        String seat = CouncilSeats.standing(p);
        return rank == null ? "" : (seat == null ? rank.title : seat) + " · Trust " + trust + (rank.next() == null ? "" : "/" + rank.next().trust);
    }

    /** Null when it is done, else what is in the way. */
    public static @Nullable Component join(ServerPlayer p) {
        if (member(p)) return Component.literal("You already serve the Magic Council.");
        String no = refusal(p);
        if (no != null) return Component.literal(no);
        var g = com.arcaneguilds.guild.GuildData.get(p.server).of(p.getUUID());      // one side only (Evan, Dec 25 2026)
        if (g != null) return Component.literal(g.dark ? "Nobody from a dark guild takes this oath." : "You are in " + g.name + ". It is a guild or the Magic Council, not both: /guild leave comes first.");
        Law.file(p).trust = 0;
        LawData.get(p.server).setDirty();
        Law.changed(p);
        p.server.getPlayerList().broadcastSystemMessage(blue("[Magic Council] " + p.getGameProfile().getName() + " swore the oath and is now a " + Rank.RECRUIT.title + "."), false);
        p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1.2f);
        p.sendSystemMessage(blue("You carry a communication lacrima now: ").append(click("/council")).append(blue(" shows your missions, wherever you are. Commit a crime and you are out.")));
        return null;
    }

    /** Why an officer can't found or join a guild, or null: it is one side or the other. */
    public static @Nullable Component noGuild(ServerPlayer p) {
        return member(p) ? Component.literal("You serve the Magic Council. It is a guild or the Council, not both: /council leave comes first.") : null;
    }

    public static MutableComponent click(String command) {
        return Component.literal("[" + command + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Click to run " + command))));
    }

    /** {@code /council leave}: null when somebody gave their office back. */
    public static @Nullable Component resign(ServerPlayer p) {
        if (!member(p)) return Component.literal("You don't serve the Magic Council.");
        leave(p, false);
        p.sendSystemMessage(blue("You hand back your lacrima. The Council thanks you for your service."));
        return null;
    }

    static void leave(ServerPlayer p, boolean thrown) {
        var f = Law.file(p);
        if (f.trust < 0) return;
        f.trust = -1;
        if (thrown) f.barred = System.currentTimeMillis() + CouncilRules.OUT;
        LawData.get(p.server).setDirty();
        GuildBoard.dropMissions(p);
        if (thrown) {
            p.sendSystemMessage(Law.red("The Magic Council has thrown you out. Your missions and your rank are gone."));
            p.server.getPlayerList().broadcastSystemMessage(blue("[Magic Council] " + p.getGameProfile().getName() + " broke the law and is no longer one of us."), false);
        }
        Law.changed(p);
    }

    /** Trust for something done well. Tells the whole server about a new rank. */
    static void trust(ServerPlayer p, int points, String why) {
        var f = Law.file(p);
        if (f.trust < 0) return;
        var before = CouncilRules.rank(f.trust);
        f.trust += points;
        LawData.get(p.server).setDirty();
        var after = CouncilRules.rank(f.trust);
        var next = after.next();
        p.sendSystemMessage(blue("[Magic Council] " + why + " Trust +" + points + (next == null ? "." : ", " + f.trust + "/" + next.trust + " to " + next.title + ".")));
        if (after == before) return;
        p.server.getPlayerList().broadcastSystemMessage(blue("[Magic Council] " + p.getGameProfile().getName() + " is now a " + after.title + "!").withStyle(ChatFormatting.BOLD), false);
        p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1, 1);
        Law.changed(p);
    }

    /** A mission of the Council is done. */
    public static void done(ServerPlayer p, int tier, boolean clean) {
        trust(p, CouncilRules.mission(tier, clean), clean ? "Flawless work." : "It got done, but the report has some red ink.");
    }

    /** Somebody clicked the clerk in the hall. */
    public static void clerk(ServerPlayer p) {
        if (member(p)) {
            GuildBoard.openCouncil(p);
            return;
        }
        String no = Dark.member(p) ? "I know that mark. Leave before I ring the bell." : com.arcaneguilds.guild.GuildData.get(p.server).of(p.getUUID()) != null ? "Members of guilds can't serve the Council. Leave your guild first, then come back." : refusal(p);
        p.sendSystemMessage(blue("Council Clerk: ").append(Component.literal(no != null ? "\"" + no + "\"" : "\"The Magic Council needs good people: you solve cases, bring in the wanted and rise through the ranks. Break the law, and you are out.\" ").withStyle(ChatFormatting.WHITE))
                .append(no != null ? Component.empty() : click("/council join")));
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("council").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    if (member(p)) GuildBoard.openCouncil(p);
                    else p.sendSystemMessage(blue("You don't serve the Magic Council. Its hall is a street southeast of the plaza where everybody starts. ").append(click("/council join")));
                    return 1;
                })
                .then(Commands.literal("join").executes(c -> say(c.getSource(), join(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("leave").executes(c -> say(c.getSource(), resign(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("list").executes(c -> list(c.getSource())))
                .then(Commands.literal("staff").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("trust").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("trust", IntegerArgumentType.integer(-1, 10_000)).executes(c -> {
                                    var p = EntityArgument.getPlayer(c, "player");
                                    Law.file(p).trust = IntegerArgumentType.getInteger(c, "trust");
                                    Law.file(p).barred = 0;
                                    LawData.get(p.server).setDirty();
                                    Law.changed(p);
                                    var r = rank(p);
                                    c.getSource().sendSuccess(() -> Component.literal(p.getGameProfile().getName() + (r == null ? " doesn't serve the Council." : " is a " + r.title + " now.")), true);
                                    return 1;
                                }))))));
    }

    private static int say(CommandSourceStack src, @Nullable Component no) {
        if (no != null) src.sendFailure(no);
        return no == null ? 1 : 0;
    }

    private static String title(java.util.List<CouncilSeats.Holder> seats, LawData.File f) {
        for (int i = 0; i < seats.size(); i++) if (seats.get(i).id().equals(f.id)) return CouncilSeats.title(i);
        return CouncilRules.rank(f.trust).title;
    }

    private static int list(CommandSourceStack src) {
        MinecraftServer server = src.getServer();
        var all = LawData.get(server).all().stream().filter(f -> f.trust >= 0).sorted(java.util.Comparator.comparingInt((LawData.File f) -> -f.trust)).limit(20).toList();
        src.sendSuccess(() -> blue(all.isEmpty() ? "Nobody serves the Magic Council yet." : "The Magic Council:"), false);
        var seats = CouncilSeats.holders(server);
        for (var f : all) src.sendSuccess(() -> Component.literal(" " + title(seats, f) + " ").withStyle(s -> s.withColor(BLUE)).append(Component.literal(f.name).withStyle(ChatFormatting.WHITE)), false);
        return all.size();
    }
}
