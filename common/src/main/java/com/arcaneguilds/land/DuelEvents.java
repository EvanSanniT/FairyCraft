package com.arcaneguilds.land;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.BetPool.Side;
import com.arcaneguilds.law.Hunters;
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

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Staff-run duels the crowd can bet on, one at a time ({@code /duelevent}, {@code /bet}). Staff name two fighters, both
 * accept, everyone has a minute to bet, then they duel on fair terms like the Magic Cup's. {@link BetPool} works out the
 * payouts. Every stake sits in {@link LandData}'s escrow from the moment it is taken, so a crash pays it back at the next
 * start. A draw, a void, or a fighter gone before the bell returns every bet in full.
 */
public final class DuelEvents {
    private DuelEvents() {}

    /** Seconds the fighters have to answer, betting stays open, and a fighter who can't start is waited for. */
    static final int ANSWER_SECONDS = 60, BETTING_SECONDS = 60, WAIT_SECONDS = 60;
    static final long DEFAULT_MIN = 100, DEFAULT_MAX = 100_000;
    /** Blocks from the fight that see its bar; bettors see it anywhere. */
    private static final double WATCH_RANGE = 64;

    private enum Phase { ASKING, BETTING, CALLED, FIGHTING }

    private static final class Event {
        final UUID a, b;
        final String an, bn;
        final long min, max;
        final BetPool pool;
        final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        final HashSet<UUID> accepted = new HashSet<>();
        Phase phase = Phase.ASKING;
        /** The tick this phase ends, and the one the fight's countdown began. */
        long until, began;

        Event(ServerPlayer a, ServerPlayer b, long min, long max, int cut) {
            this.a = a.getUUID();
            this.b = b.getUUID();
            this.an = a.getGameProfile().getName();
            this.bn = b.getGameProfile().getName();
            this.min = min;
            this.max = max;
            pool = new BetPool(this.a, this.b, cut, min, max);
            until = a.server.getTickCount() + ANSWER_SECONDS * 20L;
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
        Event e = now = new Event(a, b, min, max, LandData.get(s).duelCut());
        for (UUID id : List.of(e.a, e.b))
            tell(s, id, text("asked", id.equals(e.a) ? e.bn : e.an, ANSWER_SECONDS).withStyle(ChatFormatting.GOLD)
                    .append(button("accept", "/duelevent accept", ClickEvent.Action.RUN_COMMAND, ChatFormatting.GREEN)).append(" ")
                    .append(button("decline", "/duelevent decline", ClickEvent.Action.RUN_COMMAND, ChatFormatting.RED)));
        src.sendSuccess(() -> text("asking", e.an, e.bn), true);
        return 1;
    }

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
        say(p.server, text("open", e.an, e.bn, BETTING_SECONDS, LandRules.jewels(e.min), LandRules.jewels(e.max)).withStyle(ChatFormatting.YELLOW)
                .append(betButton(e.an)).append(" ").append(betButton(e.bn)));
        bar(p.server, e);
        return 1;
    }

    private static Component betButton(String fighter) {
        return button("bet_on", "/bet " + fighter + " ", ClickEvent.Action.SUGGEST_COMMAND, ChatFormatting.GREEN, fighter);
    }

    /** A fighter says no, which they may until the fight begins. */
    private static int decline(CommandSourceStack src, ServerPlayer p) {
        if (now == null || now.phase == Phase.FIGHTING || !now.fighter(p.getUUID())) return no(src, text("nothing_to_answer"));
        callOff(p.server, text("off.declined", p.getGameProfile().getName()));
        return 1;
    }

    /** Ends betting early. */
    private static int fight(CommandSourceStack src) {
        if (now == null || now.phase != Phase.BETTING) return no(src, text("not_betting"));
        closeBook(src.getServer(), now);
        return 1;
    }

    private static int voided(CommandSourceStack src) {
        Event e = now;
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
        if (e == null) return no(src, text("none"));
        src.sendSuccess(() -> text("phase." + e.phase.name().toLowerCase(Locale.ROOT), e.an, e.bn).withStyle(ChatFormatting.GOLD), false);
        if (e.phase == Phase.ASKING) return 1;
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
        say(s, text("closed", LandRules.jewels(e.pool.total())).withStyle(ChatFormatting.YELLOW));
        if (!begin(s, e))
            for (UUID id : List.of(e.a, e.b)) tell(s, id, text("waiting", WAIT_SECONDS).withStyle(ChatFormatting.RED));
    }

    // ---- the fight and after ----

    private static boolean begin(MinecraftServer s, Event e) {
        ServerPlayer a = s.getPlayerList().getPlayer(e.a), b = s.getPlayerList().getPlayer(e.b);
        if (a == null || b == null || unready(a) != null || unready(b) != null) return false;
        Consumer<UUID> after = winner -> finish(s, e, winner);
        boolean on = switch (spot(a, b)) {
            case HERE -> Duels.match(a, b, a.position().add(b.position()).scale(0.5), after);
            case ARENA -> Arena.bout(a, b, after);
            case NOWHERE -> false;
        };
        if (!on) return false;
        e.phase = Phase.FIGHTING;
        e.began = s.getTickCount();
        for (ServerPlayer p : List.of(a, b)) p.sendSystemMessage(text("rules", (int) DuelRules.ARENA_RADIUS).withStyle(ChatFormatting.GOLD));
        bar(s, e);
        return true;
    }

    /** The duel is over: {@code winner} is null for a draw. */
    private static void finish(MinecraftServer s, Event e, UUID winner) {
        if (now != e) return;                                        // voided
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
                : e.phase == Phase.BETTING ? BETTING_SECONDS : WAIT_SECONDS;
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
                else if (left > 180 && left <= 200) say(s, text("last_call").withStyle(ChatFormatting.YELLOW));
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
        Event e = now;
        if (e == null) return;
        if (e.fighter(p.getUUID()) && e.phase != Phase.FIGHTING) callOff(p.server, text("off.left", p.getGameProfile().getName()));
        else e.bar.removePlayer(p);
    }

    /** Server stop, before {@link Duels#stopping}: every bet goes back. */
    public static void stopping(MinecraftServer s) {
        if (now != null) callOff(s, text("off.stopping"));
    }

    static void reset() {
        now = null;
    }

    // ---- commands ----

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("bet").executes(c -> status(c.getSource()))
                .then(Commands.argument("fighter", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(now == null ? List.<String>of() : List.of(now.an, now.bn), b))
                        .then(Commands.argument("amount", LongArgumentType.longArg(1, DuelRules.MAX_WAGER))
                                .executes(c -> bet(c.getSource(), c.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(c, "fighter"), LongArgumentType.getLong(c, "amount"))))));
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
                .then(Commands.literal("fight").requires(s -> s.hasPermission(2)).executes(c -> fight(c.getSource())))
                .then(Commands.literal("void").requires(s -> s.hasPermission(2)).executes(c -> voided(c.getSource())))
                .then(Commands.literal("cut").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 50)).executes(c -> {
                            int cut = IntegerArgumentType.getInteger(c, "percent");
                            LandData.get(c.getSource().getServer()).setDuelCut(cut);
                            c.getSource().sendSuccess(() -> text("cut", cut), true);
                            return 1;
                        }))));
    }

    private static int start(CommandContext<CommandSourceStack> c, long min, long max) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        return start(c.getSource(), EntityArgument.getPlayer(c, "fighter_a"), EntityArgument.getPlayer(c, "fighter_b"), min, max);
    }
}
