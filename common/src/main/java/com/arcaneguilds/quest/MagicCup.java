package com.arcaneguilds.quest;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.kit.ArsenalEntry.Rarity;
import com.arcaneguilds.quest.CupRules.Pair;
import com.mojang.brigadier.CommandDispatcher;
import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Step 4.14: the Magnolia Magic Cup, a knockout of one-on-one duels every Saturday, and a little one on two weekday evenings ({@link CupRules}). It runs itself on
 * a server whose arena is set ({@link Arena}); staff can open one at any time with {@code /cup open}. Mages join with
 * {@code /cup join}, are brought to the arena for each fight and sent back after it. A draw goes to whoever has more
 * health left. Someone who can't be brought in within a minute loses that round. A restart calls the cup off.
 */
public final class MagicCup {
    private MagicCup() {}

    private enum Phase { NONE, SIGN_UP, RUNNING }

    private static final int WAIT_TICKS = 20 * 60, BREAK_TICKS = 20 * 8;

    private static Phase phase = Phase.NONE;
    private static final Map<UUID, String> ENTRANTS = new LinkedHashMap<>();
    private static List<Pair> round = List.of();
    private static final List<UUID> WINNERS = new ArrayList<>();
    private static int fight, rating;
    private static long startsAt, nextFight, waitUntil;
    private static boolean fighting, little;
    private static UUID lastLoser;

    static void init() {
        LifecycleEvent.SERVER_STOPPED.register(s -> reset());
    }

    static void reset() {
        phase = Phase.NONE;
        ENTRANTS.clear();
        WINNERS.clear();
        round = List.of();
        fighting = false;
        little = false;
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.getTickCount();
        switch (phase) {
            case NONE -> {
                if (!server.isDedicatedServer()) return;
                long time = System.currentTimeMillis() / 1000, big = CupRules.secondsToStart(time), small = CupRules.secondsToLittle(time), left = Math.min(big, small);
                if (left > 0 && left <= CupRules.SIGN_UP_MINUTES * 60L && QuestPlaces.of(server).get(Arena.PLACE) != null)
                    open(server, left, small < big);
            }
            case SIGN_UP -> {
                long left = (startsAt - now) / 20;
                if (left <= 0) begin(server);
                else if (left == 300 || left == 60) invite(server, left);
            }
            case RUNNING -> run(server, now);
        }
    }

    /** Opens sign-up for {@code seconds}; false if a cup is already on or there is no arena. */
    public static boolean open(MinecraftServer server, long seconds) {
        return open(server, seconds, false);
    }

    /** {@code small}: a little cup, for fewer mages and smaller prizes. */
    public static boolean open(MinecraftServer server, long seconds, boolean small) {
        if (phase != Phase.NONE || QuestPlaces.of(server).get(Arena.PLACE) == null) return false;
        reset();
        little = small;
        phase = Phase.SIGN_UP;
        startsAt = server.getTickCount() + seconds * 20;
        invite(server, seconds);
        return true;
    }

    private static void invite(MinecraftServer server, long seconds) {
        say(server, Component.literal("The " + title() + " starts in " + (seconds >= 120 ? seconds / 60 + " minutes" : seconds + " seconds")
                + ". " + ENTRANTS.size() + " of " + CupRules.max(little) + " mages are in. ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal("[Join]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/cup join")))));
    }

    /** Null when they're in, else why not. */
    public static String join(ServerPlayer p) {
        if (phase != Phase.SIGN_UP) return phase == Phase.RUNNING ? "The Cup has already started." : "No Cup is open. " + next();
        if (!com.arcaneguilds.core.platform.PlayerStore.INSTANCE.magic(p).hasChosen()) return "Choose your magic first.";
        if (ENTRANTS.containsKey(p.getUUID())) return "You're already in.";
        if (ENTRANTS.size() >= CupRules.max(little)) return "The Cup is full.";
        ENTRANTS.put(p.getUUID(), p.getGameProfile().getName());
        return null;
    }

    static void begin(MinecraftServer server) {
        ENTRANTS.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        if (ENTRANTS.size() < CupRules.min(little)) {
            say(server, Component.literal("The " + title() + " is off this time: it needs " + CupRules.min(little) + " mages.")
                    .withStyle(ChatFormatting.GRAY));
            reset();
            return;
        }
        int sum = 0;
        for (UUID id : ENTRANTS.keySet()) sum += Quests.rating(server.getPlayerList().getPlayer(id));
        rating = sum / ENTRANTS.size();
        for (UUID id : ENTRANTS.keySet()) Seasons.add(server.getPlayerList().getPlayer(id), SeasonRules.CUP_ENTRY_MARKS);
        phase = Phase.RUNNING;
        startRound(server, CupRules.draw(List.copyOf(ENTRANTS.keySet()), new Random()));
    }

    private static void startRound(MinecraftServer server, List<Pair> pairs) {
        round = pairs;
        WINNERS.clear();
        fight = 0;
        nextFight = server.getTickCount() + BREAK_TICKS;
        waitUntil = 0;
        var names = new ArrayList<String>();
        for (var p : pairs) names.add(name(p.a()) + (p.b() == null ? " (straight through)" : " vs " + name(p.b())));
        say(server, Component.literal(CupRules.roundName(pairs.size()) + ": " + String.join(", ", names)).withStyle(ChatFormatting.YELLOW));
    }

    private static void run(MinecraftServer server, long now) {
        if (fighting || now < nextFight) return;
        if (fight >= round.size()) {
            if (WINNERS.size() == 1) crown(server, WINNERS.get(0));
            else startRound(server, CupRules.next(List.copyOf(WINNERS)));
            return;
        }
        var pair = round.get(fight);
        if (pair.b() == null) {
            won(server, pair.a(), null, false);
            return;
        }
        var a = server.getPlayerList().getPlayer(pair.a());
        var b = server.getPlayerList().getPlayer(pair.b());
        boolean okA = a != null && Arena.refusal(a) == null, okB = b != null && Arena.refusal(b) == null;
        if (okA && okB && !Arena.busy()) {
            say(server, Component.literal(name(pair.a()) + " vs " + name(pair.b()) + "!").withStyle(ChatFormatting.GOLD));
            var thisRound = round;
            fighting = Arena.bout(a, b, winner -> {
                if (round != thisRound) return;             // the Cup was called off during the fight
                fighting = false;
                for (var mage : new UUID[]{pair.a(), pair.b()}) {
                    var p = server.getPlayerList().getPlayer(mage);
                    if (p != null) com.arcaneguilds.crate.Crates.weekly(p, "cup", com.arcaneguilds.crate.CrateKind.EPIC, 6);
                }
                UUID w = winner;
                if (w == null) w = ahead(server, pair);
                com.arcaneguilds.land.DuelChampions.won(server, w, w.equals(pair.a()) ? pair.b() : pair.a());
                won(server, w, w.equals(pair.a()) ? pair.b() : pair.a(), true);
            });
            if (fighting) return;
        }
        if (waitUntil == 0) {
            waitUntil = now + WAIT_TICKS;
            for (var p : new ServerPlayer[]{a, b}) if (p != null && Arena.refusal(p) != null)
                p.sendSystemMessage(Component.literal("Your Cup fight is up, but you can't be brought in: a mage who "
                        + Arena.refusal(p) + " can't fight. You have a minute.").withStyle(ChatFormatting.RED));
        } else if (now >= waitUntil && !Arena.busy()) {
            // Whoever could have come goes through; if neither could, the draw decides.
            UUID w = okA || !okB ? pair.a() : pair.b();
            won(server, w, w.equals(pair.a()) ? pair.b() : pair.a(), true);
        }
    }

    private static UUID ahead(MinecraftServer server, Pair pair) {
        var a = server.getPlayerList().getPlayer(pair.a());
        var b = server.getPlayerList().getPlayer(pair.b());
        if (a == null || b == null) return a != null || b == null ? pair.a() : pair.b();
        return CupRules.firstAhead(a.getHealth(), a.getMaxHealth(), b.getHealth(), b.getMaxHealth(),
                a.getRandom().nextBoolean()) ? pair.a() : pair.b();
    }

    private static void won(MinecraftServer server, UUID winner, UUID loser, boolean tell) {
        WINNERS.add(winner);
        if (loser != null) lastLoser = loser;
        fight++;
        waitUntil = 0;
        nextFight = server.getTickCount() + BREAK_TICKS;
        if (tell && round.size() > 1)
            say(server, Component.literal(name(winner) + " goes through.").withStyle(ChatFormatting.YELLOW));
    }

    private static void crown(MinecraftServer server, UUID winner) {
        long prize = Math.round(WorldEvents.jewel(rating) * CupRules.PAY_PER_ENTRANT * ENTRANTS.size() * (little ? CupRules.LITTLE_PAY : 1));
        say(server, Component.literal(name(winner) + " wins the " + title() + "!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        Jewels.pay(server, winner, prize, "FairyCraft: Rosehaven Cup winner");
        if (lastLoser != null) Jewels.pay(server, lastLoser, prize / 3, "FairyCraft: Rosehaven Cup runner-up");
        com.arcaneguilds.crate.Crates.rewardKey(server, winner, little ? com.arcaneguilds.crate.CrateKind.RARE : com.arcaneguilds.crate.CrateKind.LEGENDARY);
        var p = server.getPlayerList().getPlayer(winner);
        if (p != null) {
            com.arcaneguilds.magic.ItemFinds.grantReward(p, little ? Rarity.RARE : Rarity.EPIC);
            if (!little) {
                com.arcaneguilds.magic.cosmetic.Wardrobe.grant(p, "cape_grand_banner");
                Quests.grantTitle(p, "Magic Cup Champion");
            }
            Seasons.add(p, little ? SeasonRules.CUP_WIN_MARKS / 2 : SeasonRules.CUP_WIN_MARKS);
            p.sendSystemMessage(Component.literal("Your prize: " + Jewels.amount(prize) + (little ? " and a Rare Magic Item Satchel." : ", an Epic Magic Item Satchel and the Grand Champion Banner cape."))
                    .withStyle(ChatFormatting.GOLD));
        }
        reset();
    }

    private static String title() {
        return little ? "Little Rosehaven Cup" : "Rosehaven Cup";
    }

    /** When the next two are. */
    private static String next() {
        long now = System.currentTimeMillis() / 1000;
        return "The next Little Cup is " + CupRules.when(CupRules.secondsToLittle(now)) + " and the big Saturday Cup " + CupRules.when(CupRules.secondsToStart(now)) + ".";
    }

    private static String name(UUID id) {
        return ENTRANTS.getOrDefault(id, "?");
    }

    private static void say(MinecraftServer server, Component line) {
        server.getPlayerList().broadcastSystemMessage(Component.literal("[Magic Cup] ").withStyle(ChatFormatting.GOLD).append(line), false);
    }

    static String status() {
        return switch (phase) {
            case NONE -> "No Cup right now. " + next() + " Joining opens " + CupRules.SIGN_UP_MINUTES + " minutes before.";
            case SIGN_UP -> "Sign-up is open: " + (ENTRANTS.isEmpty() ? "nobody yet" : String.join(", ", ENTRANTS.values())) + ".";
            case RUNNING -> CupRules.roundName(round.size()) + ", fight " + Math.min(fight + 1, round.size()) + " of " + round.size() + ".";
        };
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("cup").executes(c -> {
                    c.getSource().sendSuccess(() -> Component.literal(status()), false);
                    return 1;
                })
                .then(Commands.literal("join").executes(c -> {
                    String no = join(c.getSource().getPlayerOrException());
                    if (no != null) {
                        c.getSource().sendFailure(Component.literal(no));
                        return 0;
                    }
                    c.getSource().sendSuccess(() -> Component.literal("You're in the " + title() + ". You'll be brought to the arena when it's your fight."), false);
                    return 1;
                }))
                .then(Commands.literal("leave").executes(c -> {
                    boolean in = phase == Phase.SIGN_UP && ENTRANTS.remove(c.getSource().getPlayerOrException().getUUID()) != null;
                    c.getSource().sendSuccess(() -> Component.literal(in ? "You're out of the Cup." : "You can only leave before the Cup starts. In a fight, /duel cancel gives up."), false);
                    return in ? 1 : 0;
                }))
                .then(Commands.literal("open").requires(s -> s.hasPermission(2)).then(Commands.literal("little").executes(c -> {
                    boolean ok = open(c.getSource().getServer(), 300, true);
                    if (!ok) c.getSource().sendFailure(Component.literal("A Cup is already on, or the arena isn't set: /fc quest place cup_arena 24"));
                    return ok ? 1 : 0;
                })).executes(c -> {
                    boolean ok = open(c.getSource().getServer(), 300);
                    if (!ok) c.getSource().sendFailure(Component.literal("A Cup is already on, or the arena isn't set: /fc quest place cup_arena 24"));
                    return ok ? 1 : 0;
                }))
                .then(Commands.literal("start").requires(s -> s.hasPermission(2)).executes(c -> {
                    if (phase != Phase.SIGN_UP) {
                        c.getSource().sendFailure(Component.literal("Open a Cup first: /cup open"));
                        return 0;
                    }
                    begin(c.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("stop").requires(s -> s.hasPermission(2)).executes(c -> {
                    reset();
                    c.getSource().sendSuccess(() -> Component.literal("The Cup is called off."), true);
                    return 1;
                })));
    }
}
