package com.arcaneguilds.land;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.BetPool.Side;
import com.arcaneguilds.law.Hunters;
import com.arcaneguilds.magic.EvenLevel;
import com.arcaneguilds.magic.FairDuel;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.moderation.Moderation;
import com.arcaneguilds.quest.Arena;
import com.arcaneguilds.quest.QuestPlaces;
import com.arcaneguilds.world.edolas.EdolasSpawn;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Staff-run duels the crowd can bet on, one at a time ({@code /duelevent}, {@code /bet}). Staff name two fighters, both
 * accept, everyone has a minute to bet, then they duel on fair terms like the Magic Cup's. {@link BetPool} works out the
 * payouts. Every stake sits in {@link LandData}'s escrow from the moment it is taken, so a crash pays it back at the next
 * start. A draw, a void, or a fighter gone before the bell returns every bet in full.
 *
 * <p>With a sign-up sheet ({@code /duelevent signup}), players type "event join" in chat instead and {@code /duelround}
 * draws two of them at random, up to {@link SignUpRules#MAX_ROUNDS} times. Both fight on a lent, equal level
 * ({@link EvenLevel}) in the closed arena, after two minutes to choose their moves; bets are open for those two minutes.
 */
public final class DuelEvents {
    private DuelEvents() {}

    /** Seconds the fighters have to answer, betting stays open, and a fighter who can't start is waited for. */
    static final int ANSWER_SECONDS = 60, BETTING_SECONDS = 60, WAIT_SECONDS = 60;
    static final long DEFAULT_MIN = 100, DEFAULT_MAX = 100_000;
    /** Blocks from the fight that see its bar; bettors see it anywhere. */
    private static final double WATCH_RANGE = 64;

    /** The level everyone fights at in a sign-up round: rank S, Prestige II. */
    static final FairDuel.Terms ROUND_TERMS = new FairDuel.Terms(100, 2);

    /** The names on the sheet, the ones who have had their fight, and the rounds fought. */
    private static final class Sheet {
        final LinkedHashSet<UUID> names = new LinkedHashSet<>();
        final HashSet<UUID> fought = new HashSet<>();
        int done;
    }

    private static Sheet sheet;

    private enum Phase { ASKING, BETTING, CALLED, FIGHTING }

    private static final class Event {
        final UUID a, b;
        final String an, bn;
        final long min, max;
        final BetPool pool;
        final boolean bets;
        final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        final HashSet<UUID> accepted = new HashSet<>();
        Phase phase;
        /** The tick this phase ends, and the one the fight's countdown began. */
        long until, began;
        /** The sign-up sheet's round, or 0 for two fighters staff named. */
        final int round;

        Event(ServerPlayer a, ServerPlayer b, long min, long max, int cut, int round) {
            this.round = round;
            this.a = a.getUUID();
            this.b = b.getUUID();
            this.an = a.getGameProfile().getName();
            this.bn = b.getGameProfile().getName();
            this.min = min;
            this.max = max;
            bets = LandData.get(a.server).duelBets();
            pool = new BetPool(this.a, this.b, cut, min, max);
            phase = round > 0 ? Phase.BETTING : Phase.ASKING;
            until = a.server.getTickCount() + (round > 0 ? SignUpRules.SETUP_SECONDS : ANSWER_SECONDS) * 20L;
        }

        boolean fighter(UUID id) {
            return id.equals(a) || id.equals(b);
        }

        String name(Side side) {
            return side == Side.A ? an : bn;
        }
    }

    private static Event now;

    // ---- words ----

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable("duelevent.arcaneguilds." + key, args);
    }

    private static void say(MinecraftServer s, Component line) {
        s.getPlayerList().broadcastSystemMessage(text("tag").withStyle(ChatFormatting.GOLD).append(line), false);
    }

    private static void tell(MinecraftServer s, UUID id, Component line) {
        ServerPlayer p = s.getPlayerList().getPlayer(id);
        if (p != null) p.sendSystemMessage(line);
    }

    private static MutableComponent button(String key, String command, ClickEvent.Action action, ChatFormatting colour, Object... args) {
        return text(key, args).withStyle(s -> s.withColor(colour).withBold(true).withClickEvent(new ClickEvent(action, command)));
    }

    private static String odds(BetPool pool, Side side) {
        double o = pool.odds(side);
        return o == 0 ? "-" : String.format(Locale.ROOT, "x%.2f", o);
    }

    private static Component book(Event e) {
        if (!e.bets) return text("book.plain", e.an, e.bn);
        return text("book", e.an, LandRules.jewels(e.pool.total(Side.A)), odds(e.pool, Side.A),
                e.bn, LandRules.jewels(e.pool.total(Side.B)), odds(e.pool, Side.B));
    }

    private static int no(CommandSourceStack src, Component why) {
        src.sendFailure(why);
        return 0;
    }

    // ---- before the fight ----

    /** Why this player can't fight right now, to follow their name, or null. */
    private static Component unready(ServerPlayer p) {
        String no = Arena.refusal(p);
        if (no != null) return Component.literal(no);
        if (EdolasSpawn.combatLeft(p) > 0) return text("unready.combat");
        if (!Hunters.after(p.getUUID()).isEmpty()) return text("unready.hunted");
        return null;
    }

    private enum Spot { HERE, ARENA, NOWHERE }

    /** Where they fight: the PvP zone both stand in, else the Magic Cup's arena, else where they stand if that is close. */
    private static Spot spot(ServerPlayer a, ServerPlayer b) {
        boolean close = a.level() == b.level() && a.distanceTo(b) <= DuelRules.START_RANGE;
        if (close && Land.zoneType(a) == LandRules.ZoneType.PVP && Land.zoneType(b) == LandRules.ZoneType.PVP) return Spot.HERE;
        if (QuestPlaces.of(a.server).get(Arena.PLACE) != null) return Spot.ARENA;
        return close ? Spot.HERE : Spot.NOWHERE;
    }

    private static int start(CommandSourceStack src, ServerPlayer a, ServerPlayer b, long min, long max) {
        if (now != null) return no(src, text("busy"));
        if (a == b) return no(src, text("same"));
        if (max < min) return no(src, text("limits"));
        for (ServerPlayer p : List.of(a, b)) {
            Component why = unready(p);
            if (why != null) return no(src, text("unready", p.getGameProfile().getName(), why));
        }
        if (spot(a, b) == Spot.NOWHERE) return no(src, text("nowhere", (int) DuelRules.START_RANGE));
        MinecraftServer s = src.getServer();
        Event e = now = new Event(a, b, min, max, LandData.get(s).duelCut(), 0);
        for (UUID id : List.of(e.a, e.b))
            tell(s, id, text(bets(s) ? "asked" : "asked.plain", id.equals(e.a) ? e.bn : e.an, ANSWER_SECONDS).withStyle(ChatFormatting.GOLD)
                    .append(button("accept", "/duelevent accept", ClickEvent.Action.RUN_COMMAND, ChatFormatting.GREEN)).append(" ")
                    .append(button("decline", "/duelevent decline", ClickEvent.Action.RUN_COMMAND, ChatFormatting.RED)));
        src.sendSuccess(() -> text(e.bets ? "asking" : "asking.plain", e.an, e.bn), true);
        return 1;
    }

    // ---- the sign-up sheet ----

    private static int signUp(CommandSourceStack src) {
        if (sheet != null) return no(src, text("sheet.already"));
        if (QuestPlaces.of(src.getServer()).get(Arena.PLACE) == null) return no(src, text("sheet.no_arena"));
        sheet = new Sheet();
        MinecraftServer s = src.getServer();
        say(s, text("sheet.open", SignUpRules.JOIN).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        say(s, rules().withStyle(ChatFormatting.YELLOW));
        return 1;
    }

    private static MutableComponent rules() {
        return text("sheet.rules", SignUpRules.MAX_ROUNDS, MageRank.prestigeRoman(ROUND_TERMS.prestige()),
                MageRank.forLevel(ROUND_TERMS.level()).letter, ROUND_TERMS.level(), SignUpRules.SETUP_SECONDS / 60, SignUpRules.LEAVE);
    }

    /** Public chat: "event join" and "event leave" while a sheet is open. The line itself still shows. */
    public static void heard(ServerPlayer p, String line) {
        if (p == null || sheet == null) return;
        String said = SignUpRules.said(line);
        if (!said.equals(SignUpRules.JOIN) && !said.equals(SignUpRules.LEAVE)) return;
        if (Moderation.mute(p.server, p.getUUID()) != null) return;
        p.server.execute(() -> {
            if (said.equals(SignUpRules.JOIN)) join(p);
            else leave(p);
        });
    }

    /** {@code /event join} and {@code /event leave}, for those who expect a command. */
    private static int typed(ServerPlayer p, boolean in) {
        if (sheet == null) {
            p.sendSystemMessage(text("sheet.not_open").withStyle(ChatFormatting.RED));
            return 0;
        }
        if (in) join(p);
        else leave(p);
        return 1;
    }

    private static void join(ServerPlayer p) {
        if (sheet == null) return;
        UUID id = p.getUUID();
        String why = sheet.fought.contains(id) ? "sheet.fought" : sheet.names.contains(id) ? "sheet.on"
                : !PlayerStore.INSTANCE.magic(p).hasChosen() ? "sheet.no_magic" : null;
        if (why != null) {
            p.sendSystemMessage(text(why).withStyle(ChatFormatting.RED));
            return;
        }
        sheet.names.add(id);
        say(p.server, text("sheet.joined", p.getGameProfile().getName(), sheet.names.size()).withStyle(ChatFormatting.GREEN));
        p.sendSystemMessage(rules().withStyle(ChatFormatting.YELLOW));
    }

    private static void leave(ServerPlayer p) {
        if (sheet == null) return;
        if (now != null && now.round > 0 && now.fighter(p.getUUID())) {
            p.sendSystemMessage(text("sheet.drawn_already").withStyle(ChatFormatting.RED));
        } else if (sheet.names.remove(p.getUUID())) {
            say(p.server, text("sheet.left", p.getGameProfile().getName(), sheet.names.size()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static int round(CommandSourceStack src, int n) {
        if (sheet == null) return no(src, text("sheet.none"));
        if (now != null || Arena.busy()) return no(src, text("sheet.busy"));
        if (n != sheet.done + 1) return no(src, text("sheet.which", sheet.done + 1));
        MinecraftServer s = src.getServer();
        var ready = new ArrayList<ServerPlayer>();
        for (UUID id : sheet.names) {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p == null) continue;
            Component why = unready(p);
            if (why == null) ready.add(p);
            else src.sendSystemMessage(text("unready", p.getGameProfile().getName(), why).withStyle(ChatFormatting.GRAY));
        }
        if (ready.size() < 2) return no(src, text("sheet.few", ready.size()));
        Collections.shuffle(ready);
        ServerPlayer a = ready.get(0), b = ready.get(1);
        Event e = now = new Event(a, b, DEFAULT_MIN, DEFAULT_MAX, LandData.get(s).duelCut(), n);
        for (ServerPlayer p : List.of(a, b)) {
            EvenLevel.lend(p, ROUND_TERMS);
            p.sendSystemMessage(text("sheet.drawn", p == a ? e.bn : e.an, MageRank.prestigeRoman(ROUND_TERMS.prestige()),
                    MageRank.forLevel(ROUND_TERMS.level()).letter, SignUpRules.SETUP_SECONDS / 60, Component.keybind("key.arcaneguilds.ledger"))
                    .withStyle(ChatFormatting.GOLD));
        }
        if (!e.bets) say(s, text("sheet.round.plain", n, e.an, e.bn, SignUpRules.SETUP_SECONDS / 60).withStyle(ChatFormatting.YELLOW));
        else say(s, text("sheet.round", n, e.an, e.bn, SignUpRules.SETUP_SECONDS / 60, LandRules.jewels(e.min), LandRules.jewels(e.max))
                .withStyle(ChatFormatting.YELLOW).append(betButton(e.an)).append(" ").append(betButton(e.bn)));
        bar(s, e);
        return 1;
    }

    /** True for the two drawn for a round until it starts: they may change moves anywhere, and nobody can fight them yet. */
    public static boolean settingUp(ServerPlayer p) {
        return now != null && now.round > 0 && now.phase != Phase.FIGHTING && now.fighter(p.getUUID());
    }

    /** A round was fought to an end: its two are done, and the event ends when no full pair or no round is left. */
    private static void fought(MinecraftServer s, Event e) {
        if (sheet == null || e.round == 0) return;
        sheet.done = e.round;
        for (UUID id : List.of(e.a, e.b)) {
            sheet.names.remove(id);
            sheet.fought.add(id);
        }
        if (SignUpRules.over(sheet.done, sheet.names.size())) {
            say(s, text("sheet.over", sheet.done).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            sheet = null;
        } else say(s, text("sheet.next", sheet.done + 1, sheet.names.size(), SignUpRules.JOIN).withStyle(ChatFormatting.YELLOW));
    }

    private static void giveBack(MinecraftServer s, Event e) {
        for (UUID id : List.of(e.a, e.b)) {
            ServerPlayer p = s.getPlayerList().getPlayer(id);
            if (p != null) EvenLevel.giveBack(p);
        }
    }

    // ---- answers ----

    private static int accept(CommandSourceStack src, ServerPlayer p) {
        Event e = now;
        if (e == null || e.phase != Phase.ASKING || !e.fighter(p.getUUID()) || !e.accepted.add(p.getUUID()))
            return no(src, text("nothing_to_answer"));
        if (e.accepted.size() < 2) {
            src.sendSuccess(() -> text("accepted"), false);
            return 1;
        }
        e.phase = Phase.BETTING;
        e.until = p.server.getTickCount() + BETTING_SECONDS * 20L;
        if (!e.bets) say(p.server, text("open.plain", e.an, e.bn, BETTING_SECONDS).withStyle(ChatFormatting.YELLOW));
        else say(p.server, text("open", e.an, e.bn, BETTING_SECONDS, LandRules.jewels(e.min), LandRules.jewels(e.max)).withStyle(ChatFormatting.YELLOW)
                .append(betButton(e.an)).append(" ").append(betButton(e.bn)));
        bar(p.server, e);
        return 1;
    }

    private static boolean bets(MinecraftServer s) {
        return LandData.get(s).duelBets();
    }

    private static Component betButton(String fighter) {
        return button("bet_on", "/bet " + fighter + " ", ClickEvent.Action.SUGGEST_COMMAND, ChatFormatting.GREEN, fighter);
    }

    /** A fighter says no, which they may until the fight begins. */
    private static int decline(CommandSourceStack src, ServerPlayer p) {
        if (now == null || now.phase == Phase.FIGHTING || !now.fighter(p.getUUID())) return no(src, text("nothing_to_answer"));
        if (now.round > 0 && sheet != null) sheet.names.remove(p.getUUID());
        callOff(p.server, text("off.declined", p.getGameProfile().getName()));
        return 1;
    }

    /** Ends betting early. */
    private static int fight(CommandSourceStack src) {
        if (now == null || now.phase != Phase.BETTING) return no(src, text("not_betting"));
        if (now.round > 0) return no(src, text("sheet.setup_runs", SignUpRules.SETUP_SECONDS / 60));
        closeBook(src.getServer(), now);
        return 1;
    }

    private static int voided(CommandSourceStack src) {
        Event e = now;
        if (e == null && sheet != null) {
            sheet = null;
            say(src.getServer(), text("sheet.closed").withStyle(ChatFormatting.YELLOW));
            return 1;
        }
        if (e == null) return no(src, text("none"));
        boolean fighting = e.phase == Phase.FIGHTING;
        callOff(src.getServer(), text("off.void"));
        if (fighting) {
            ServerPlayer p = src.getServer().getPlayerList().getPlayer(e.a);
            if (p != null) Duels.callOff(p);
        }
        return 1;
    }

    // ---- betting ----

    /** The one of the two this player may not bet against: a guild or party mate. */
    private static boolean mates(MinecraftServer s, UUID bettor, UUID fighter) {
        var party = Parties.of(bettor);
        return GuildData.get(s).sameGuild(bettor, fighter) || party != null && party == Parties.of(fighter);
    }

    private static int bet(CommandSourceStack src, ServerPlayer p, String on, long amount) {
        Event e = now;
        if (!(e == null ? bets(p.server) : e.bets)) return no(src, text("bets_off"));
        if (e == null || e.phase == Phase.ASKING) return no(src, text("none"));
        Side side = on.equalsIgnoreCase(e.an) ? Side.A : on.equalsIgnoreCase(e.bn) ? Side.B : null;
        if (side == null) return no(src, text("who", e.an, e.bn));
        if (p.isCreative() || p.isSpectator()) return no(src, text("creative"));
        MinecraftServer s = p.server;
        UUID id = p.getUUID(), backed = side == Side.A ? e.a : e.b, other = side == Side.A ? e.b : e.a;
        String why = e.pool.refusal(id, side, amount, Jewels.balance(s, id));
        if (why != null) return no(src, Component.literal(why));
        if (!id.equals(backed) && mates(s, id, other) && !mates(s, id, backed)) return no(src, text("mate", e.name(side == Side.A ? Side.B : Side.A)));
        if (!Jewels.charge(s, id, amount, "FairyCraft: bet on " + e.name(side))) return no(src, text("unpaid"));
        LandData.get(s).hold(id, amount);
        e.pool.place(id, side, amount);
        src.sendSuccess(() -> text("placed", LandRules.jewels(e.pool.staked(id)), e.name(side), odds(e.pool, side)).withStyle(ChatFormatting.GOLD), false);
        bar(s, e);
        return 1;
    }

    private static int status(CommandSourceStack src) {
        Event e = now;
        Sheet names = sheet;
        if (names != null) src.sendSuccess(() -> text("sheet.status", names.names.size(), names.done + 1, SignUpRules.JOIN).withStyle(ChatFormatting.GOLD), false);
        if (e == null) return names != null ? 1 : no(src, text(bets(src.getServer()) ? "none" : "none.plain"));
        src.sendSuccess(() -> text("phase." + e.phase.name().toLowerCase(Locale.ROOT) + (e.bets || e.phase == Phase.ASKING || e.phase == Phase.FIGHTING ? "" : ".plain"), e.an, e.bn).withStyle(ChatFormatting.GOLD), false);
        if (e.phase == Phase.ASKING || !e.bets) return 1;
        src.sendSuccess(() -> book(e), false);
        ServerPlayer p = src.getPlayer();
        if (p != null && e.pool.sideOf(p.getUUID()) != null)
            src.sendSuccess(() -> text("yours", LandRules.jewels(e.pool.staked(p.getUUID())), e.name(e.pool.sideOf(p.getUUID()))), false);
        return 1;
    }

    private static void closeBook(MinecraftServer s, Event e) {
        e.pool.close();
        e.phase = Phase.CALLED;
        e.until = s.getTickCount() + WAIT_SECONDS * 20L;
        if (e.bets) say(s, text("closed", LandRules.jewels(e.pool.total())).withStyle(ChatFormatting.YELLOW));
        if (!begin(s, e))
            for (UUID id : List.of(e.a, e.b)) tell(s, id, text("waiting", WAIT_SECONDS).withStyle(ChatFormatting.RED));
    }

    // ---- the fight and after ----

    private static boolean begin(MinecraftServer s, Event e) {
        ServerPlayer a = s.getPlayerList().getPlayer(e.a), b = s.getPlayerList().getPlayer(e.b);
        if (a == null || b == null || unready(a) != null || unready(b) != null) return false;
        Consumer<UUID> after = winner -> finish(s, e, winner);
        boolean on = e.round > 0 ? Arena.bout(a, b, ROUND_TERMS, after) : switch (spot(a, b)) {
            case HERE -> Duels.match(a, b, a.position().add(b.position()).scale(0.5), after);
            case ARENA -> Arena.bout(a, b, after);
            case NOWHERE -> false;
        };
        if (!on) return false;
        e.phase = Phase.FIGHTING;
        e.began = s.getTickCount();
        if (e.round > 0) for (ServerPlayer p : List.of(a, b)) EvenLevel.fresh(p);
        for (ServerPlayer p : List.of(a, b)) p.sendSystemMessage(text("rules", (int) DuelRules.ARENA_RADIUS).withStyle(ChatFormatting.GOLD));
        bar(s, e);
        return true;
    }

    /** The duel is over: {@code winner} is null for a draw. */
    private static void finish(MinecraftServer s, Event e, UUID winner) {
        if (now != e) return;                                        // voided
        settle(s, e, winner);
        giveBack(s, e);
        if (s.getTickCount() - e.began > DuelRules.COUNTDOWN_SECONDS * 20L) {
            if (winner != null && e.round > 0) DuelChampions.won(s, winner, winner.equals(e.a) ? e.b : e.a);
            fought(s, e);
        }
    }

    private static void settle(MinecraftServer s, Event e, UUID winner) {
        if (winner == null) {
            callOff(s, text("off.draw", e.an, e.bn));
            return;
        }
        Side side = winner.equals(e.a) ? Side.A : Side.B, lost = side == Side.A ? Side.B : Side.A;
        if (s.getTickCount() - e.began <= DuelRules.COUNTDOWN_SECONDS * 20L) {
            callOff(s, text("off.bell", e.name(lost)));
            return;
        }
        now = null;
        e.bar.removeAllPlayers();
        say(s, text("won", e.name(side), e.name(lost)).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        LandData d = LandData.get(s);
        int[] w = d.record(winner), l = d.record(side == Side.A ? e.b : e.a);
        say(s, text("records", e.name(side), w[0], w[1], w[2], e.name(lost), l[0], l[1], l[2]).withStyle(ChatFormatting.GRAY));
        if (e.pool.total() == 0) return;
        var paid = e.pool.settle(side);
        pay(s, e, paid);
        if (paid.refunded()) {
            say(s, text("nobody", e.name(side)).withStyle(ChatFormatting.YELLOW));
            return;
        }
        say(s, text("pot", LandRules.jewels(e.pool.total()), LandRules.jewels(paid.house())).withStyle(ChatFormatting.YELLOW));
        paid.payouts().entrySet().stream()
                .sorted(java.util.Comparator.comparingLong(x -> e.pool.staked(x.getKey()) - x.getValue())).limit(3)
                .forEach(x -> say(s, text("winner", Parties.name(s, x.getKey()), LandRules.jewels(x.getValue()), LandRules.jewels(e.pool.staked(x.getKey())))));
    }

    /** Ends the event without a winner: everybody gets their bet back, with no cut. */
    private static void callOff(MinecraftServer s, Component why) {
        Event e = now;
        now = null;
        giveBack(s, e);
        e.bar.removeAllPlayers();
        pay(s, e, e.pool.refund());
        var line = why.copy().withStyle(ChatFormatting.YELLOW);
        if (e.phase == Phase.ASKING) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (e.fighter(p.getUUID()) || p.hasPermissions(2)) p.sendSystemMessage(line);     // nobody else has heard of it yet
        } else say(s, e.pool.total() > 0 ? line.append(" ").append(text("returned")) : line);
    }

    private static void pay(MinecraftServer s, Event e, BetPool.Settlement paid) {
        LandData d = LandData.get(s);
        for (var b : e.pool.bets()) d.release(b.bettor(), b.amount());
        paid.payouts().forEach((id, amount) ->
                Jewels.pay(s, id, amount, paid.refunded() ? "FairyCraft: bet returned" : "FairyCraft: bet won"));
        for (var b : new java.util.LinkedHashSet<>(e.pool.bets().stream().map(BetPool.Bet::bettor).toList())) {
            Long amount = paid.payouts().get(b);
            tell(s, b, amount == null ? text("you.lost", LandRules.jewels(e.pool.staked(b))).withStyle(ChatFormatting.GRAY)
                    : text(paid.refunded() ? "you.returned" : "you.won", LandRules.jewels(amount)).withStyle(ChatFormatting.GREEN));
        }
    }

    /** The bar: the book and the time left, for everyone while betting is open, then for the crowd and the bettors. */
    private static void bar(MinecraftServer s, Event e) {
        long left = e.phase == Phase.FIGHTING
                ? e.began + (DuelRules.COUNTDOWN_SECONDS + DuelRules.TIME_LIMIT_SECONDS) * 20L - s.getTickCount() : e.until - s.getTickCount();
        int whole = e.phase == Phase.FIGHTING ? DuelRules.COUNTDOWN_SECONDS + DuelRules.TIME_LIMIT_SECONDS
                : e.phase != Phase.BETTING ? WAIT_SECONDS : e.round > 0 ? SignUpRules.SETUP_SECONDS : BETTING_SECONDS;
        e.bar.setName(book(e));
        e.bar.setProgress(Math.max(0, Math.min(1, left / (whole * 20f))));
        ServerPlayer a = s.getPlayerList().getPlayer(e.a);
        var want = new HashSet<ServerPlayer>();
        for (ServerPlayer p : s.getPlayerList().getPlayers())
            if (e.phase != Phase.FIGHTING || e.pool.sideOf(p.getUUID()) != null
                    || a != null && a.level() == p.level() && a.distanceTo(p) <= WATCH_RANGE) want.add(p);
        for (ServerPlayer p : List.copyOf(e.bar.getPlayers())) if (!want.contains(p)) e.bar.removePlayer(p);
        want.forEach(e.bar::addPlayer);
    }

    static void tick(MinecraftServer s) {
        Event e = now;
        if (e == null || s.getTickCount() % 20 != 0) return;
        long left = e.until - s.getTickCount();
        switch (e.phase) {
            case ASKING -> {
                if (left <= 0) callOff(s, text("off.no_answer", e.an, e.bn));
                return;
            }
            case BETTING -> {
                if (left <= 0) closeBook(s, e);
                else if (left > 180 && left <= 200) say(s, text(e.bets ? "last_call" : "last_call.plain").withStyle(ChatFormatting.YELLOW));
                if (e.round > 0 && now == e && e.phase == Phase.BETTING && (left > 1180 && left <= 1200 || left > 380 && left <= 400))
                    for (UUID id : List.of(e.a, e.b)) tell(s, id, text("sheet.time", left > 400 ? 60 : 20).withStyle(ChatFormatting.GOLD));
            }
            case CALLED -> {
                if (!begin(s, e) && left <= 0) callOff(s, text("off.stuck", e.an, e.bn));
            }
            case FIGHTING -> {}
        }
        if (now == e) bar(s, e);
    }

    /** After {@link Duels#quit}, which ends a fight that has begun. */
    static void quit(ServerPlayer p) {
        if (sheet != null) sheet.names.remove(p.getUUID());
        EvenLevel.giveBack(p);                                       // before they are saved
        Event e = now;
        if (e == null) return;
        if (e.fighter(p.getUUID()) && e.phase != Phase.FIGHTING) callOff(p.server, text("off.left", p.getGameProfile().getName()));
        else e.bar.removePlayer(p);
    }

    /** Server stop, before {@link Duels#stopping}: every bet goes back. */
    public static void stopping(MinecraftServer s) {
        sheet = null;
        if (now != null) callOff(s, text("off.stopping"));
    }

    static void reset() {
        now = null;
        sheet = null;
    }

    // ---- commands ----

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("bet").executes(c -> status(c.getSource()))
                .then(Commands.argument("fighter", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(now == null ? List.<String>of() : List.of(now.an, now.bn), b))
                        .then(Commands.argument("amount", LongArgumentType.longArg(1, DuelRules.MAX_WAGER))
                                .executes(c -> bet(c.getSource(), c.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(c, "fighter"), LongArgumentType.getLong(c, "amount"))))));
        d.register(Commands.literal("duelround").requires(s -> s.hasPermission(2))
                .then(Commands.argument("round", IntegerArgumentType.integer(1, SignUpRules.MAX_ROUNDS))
                        .executes(c -> round(c.getSource(), IntegerArgumentType.getInteger(c, "round")))));
        d.register(Commands.literal("event")
                .then(Commands.literal("join").executes(c -> typed(c.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("leave").executes(c -> typed(c.getSource().getPlayerOrException(), false))));
        d.register(Commands.literal("duelevent").executes(c -> status(c.getSource()))
                .then(Commands.literal("accept").executes(c -> accept(c.getSource(), c.getSource().getPlayerOrException())))
                .then(Commands.literal("decline").executes(c -> decline(c.getSource(), c.getSource().getPlayerOrException())))
                .then(Commands.literal("start").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("fighter_a", EntityArgument.player())
                                .then(Commands.argument("fighter_b", EntityArgument.player())
                                        .executes(c -> start(c, DEFAULT_MIN, DEFAULT_MAX))
                                        .then(Commands.argument("min", LongArgumentType.longArg(1, DuelRules.MAX_WAGER))
                                                .executes(c -> start(c, LongArgumentType.getLong(c, "min"),
                                                        Math.max(DEFAULT_MAX, LongArgumentType.getLong(c, "min"))))
                                                .then(Commands.argument("max", LongArgumentType.longArg(1, DuelRules.MAX_WAGER))
                                                        .executes(c -> start(c, LongArgumentType.getLong(c, "min"), LongArgumentType.getLong(c, "max"))))))))
                .then(Commands.literal("champion").executes(c -> DuelChampions.show(c.getSource())))
                .then(Commands.literal("signup").requires(s -> s.hasPermission(2)).executes(c -> signUp(c.getSource())))
                .then(Commands.literal("fight").requires(s -> s.hasPermission(2)).executes(c -> fight(c.getSource())))
                .then(Commands.literal("void").requires(s -> s.hasPermission(2)).executes(c -> voided(c.getSource())))
                .then(Commands.literal("bets").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("on").executes(c -> bets(c.getSource(), true)))
                        .then(Commands.literal("off").executes(c -> bets(c.getSource(), false))))
                .then(Commands.literal("cut").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 50)).executes(c -> {
                            int cut = IntegerArgumentType.getInteger(c, "percent");
                            LandData.get(c.getSource().getServer()).setDuelCut(cut);
                            c.getSource().sendSuccess(() -> text("cut", cut), true);
                            return 1;
                        }))));
    }

    private static int bets(CommandSourceStack src, boolean on) {
        LandData.get(src.getServer()).setDuelBets(on);
        src.sendSuccess(() -> text(on ? "bets_on" : "bets_now_off"), true);
        return 1;
    }

    private static int start(CommandContext<CommandSourceStack> c, long min, long max) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return start(c.getSource(), EntityArgument.getPlayer(c, "fighter_a"), EntityArgument.getPlayer(c, "fighter_b"), min, max);
    }
}
