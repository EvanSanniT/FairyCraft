package com.arcaneguilds.crate;

import com.arcaneguilds.core.launch.Welcome;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;

/**
 * Voting for the server. A vote listener mod checks each vote and runs {@code /crate vote <player> [site]} from the
 * console; this counts it, gives the key and any streak fragments, and thanks the player (docs/crates/VOTING.md).
 */
public final class Votes {
    private Votes() {}

    /** Chat thanks somebody at most once a minute. */
    private static final int THANKS_TICKS = 1200;
    private static int nextThanks;

    static void start() {
        nextThanks = 0;
        VoteSites.load();
    }

    public static long today() {
        return LocalDate.now(ZoneOffset.UTC).toEpochDay();
    }

    /** One checked vote. Returns whether it counted; the player gets a locked key even while they are away. */
    public static boolean receive(MinecraftServer server, GameProfile who, String site, long day) {
        var data = CrateData.get(server);
        var result = VoteRules.vote(data.votes(who.getId()), day, site, VoteSites.all().size());
        if (!result.counted()) return false;
        data.votes(who.getId(), result.state());
        Crates.rewardKey(server, who.getId(), CrateKind.VOTE);
        var p = server.getPlayerList().getPlayer(who.getId());
        for (var b : result.bonuses()) {
            Crates.giveFragments(server, who.getId(), b.kind(), b.fragments(), true);
            if (p != null) Crates.tell(p, Component.translatable("crate.arcaneguilds.vote.bonus", result.state().streak(), b.fragments(), Crates.fragmentName(b.kind())));
        }
        thank(server, who);
        LogUtils.getLogger().info("Vote from {} counted: {} today, streak {}", who.getName(), result.state().count(), result.state().streak());
        return true;
    }

    private static void thank(MinecraftServer server, GameProfile who) {
        int now = server.getTickCount();
        if (now < nextThanks) return;
        nextThanks = now + THANKS_TICKS;
        server.getPlayerList().broadcastSystemMessage(Component.translatable("crate.arcaneguilds.vote.thanks", who.getName()).withColor(Crates.GOLD)
                .append(" ").append(Welcome.button(Component.translatable("crate.arcaneguilds.vote.button"), "/vote")), false);
    }

    /** {@code /vote}: the links, today's votes and the streak. */
    static int show(ServerPlayer p) {
        var sites = VoteSites.all();
        if (sites.isEmpty()) {
            p.sendSystemMessage(Component.translatable("crate.arcaneguilds.vote.closed").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        var state = CrateData.get(p.server).votes(p.getUUID());
        long today = today();
        int done = Math.min(state.on(today), sites.size()), streak = state.streakOn(today);
        p.sendSystemMessage(Component.translatable("crate.arcaneguilds.vote.title").withStyle(s -> s.withColor(Crates.GOLD).withBold(true)));
        p.sendSystemMessage(line("how"));
        for (var s : sites) {
            boolean voted = state.votedAt(s.name(), today);
            var link = Component.literal("[" + s.name() + "]").withStyle(t -> t.withColor(voted ? ChatFormatting.GREEN : ChatFormatting.AQUA)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, s.url()))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(s.url()))));
            p.sendSystemMessage(Component.literal("  ").append(link).append(voted ? Component.literal(" ✔ ").append(line("done")) : Component.empty()));
        }
        int left = 24 * 60 - LocalTime.now(ZoneOffset.UTC).toSecondOfDay() / 60;
        p.sendSystemMessage(line("today", done, sites.size(), left / 60, left % 60));
        p.sendSystemMessage(line(streak > 0 && done == 0 ? "streak_today" : "streak", streak));
        for (var b : VoteRules.BONUSES)
            p.sendSystemMessage(Component.literal("  ").append(line("next", VoteRules.nextDay(b, streak), b.fragments(), Crates.fragmentName(b.kind()))));
        return 1;
    }

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable("crate.arcaneguilds.vote." + key, args).withStyle(ChatFormatting.GRAY);
    }
}
