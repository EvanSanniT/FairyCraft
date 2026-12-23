package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateBosses;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/**
 * Step 4.15: the Ten Wizard Saints ({@link SaintRules}). {@code /saints} opens the Saints' Register; {@code /saints claim}
 * takes the best empty seat; {@code /saints challenge <seat>} calls out its holder, who has a week to answer with
 * {@code /saints accept}. The duel is held in the town arena ({@link Arena}). The winner takes the seat; a draw keeps it.
 * A challenger who already holds a lower seat swaps with the loser.
 */
public final class Saints {
    private Saints() {}

    static final class Seat {
        UUID holder, challenger;
        String name = "", challengerName = "";
        long since, rests, deadline;
        int overlap, seen;      // minutes, while a challenge stands
    }

    static void init() {
        PlayerEvent.PLAYER_JOIN.register(p -> {
            var d = Data.get(p.server);
            retitle(p, d);
            for (int i = 1; i <= SaintRules.SEATS; i++) {
                var s = d.seats[i];
                if (s.challenger != null && p.getUUID().equals(s.holder)) p.sendSystemMessage(callOut(i, s));
            }
        });
    }

    /** The seat a mage holds, or 0. */
    public static int seatOf(MinecraftServer server, UUID id) {
        return Data.get(server).seatOf(id);
    }

    private static String ineligible(ServerPlayer p) {
        return SaintRules.ineligible(PlayerStore.INSTANCE.magic(p).prestige(),
                GateBossRules.hasSeal(GateBosses.seals(p), GateBossRules.KING));
    }

    /** Null when they took a seat, else why not. */
    public static String claim(ServerPlayer p) {
        var d = Data.get(p.server);
        String no = ineligible(p);
        if (no != null) return no;
        if (d.seatOf(p.getUUID()) > 0) return "You already hold seat " + d.seatOf(p.getUUID()) + ".";
        for (int i = 1; i <= SaintRules.SEATS; i++) {
            if (d.seats[i].holder != null) continue;
            d.sit(i, p.getUUID(), p.getGameProfile().getName());
            retitle(p, d);
            say(p.server, p.getGameProfile().getName() + " signs the Saints' Register and takes seat " + i + ", "
                    + SaintRules.title(i) + ".");
            return null;
        }
        return "Every seat is taken. /saints challenge <seat> calls out its holder.";
    }

    /** Null when the challenge stands, else why not. */
    public static String challenge(ServerPlayer p, int seat) {
        var d = Data.get(p.server);
        String no = ineligible(p);
        if (no != null) return no;
        boolean out = false;
        for (int i = 1; i <= SaintRules.SEATS; i++) out |= p.getUUID().equals(d.seats[i].challenger);
        var s = seat >= 1 && seat <= SaintRules.SEATS ? d.seats[seat] : new Seat();
        no = SaintRules.challengeRefusal(seat, d.seatOf(p.getUUID()), s.holder != null, s.challenger != null, out, s.rests, Quests.today());
        if (no != null) return no;
        s.challenger = p.getUUID();
        s.challengerName = p.getGameProfile().getName();
        s.deadline = Quests.today() + SaintRules.DAYS;
        s.overlap = s.seen = 0;
        d.setDirty();
        say(p.server, s.challengerName + " challenges " + s.name + " for seat " + seat + " of the Ten Wizard Saints.");
        var holder = p.server.getPlayerList().getPlayer(s.holder);
        if (holder != null) holder.sendSystemMessage(callOut(seat, s));
        return null;
    }

    private static Component callOut(int seat, Seat s) {
        return Component.literal(s.challengerName + " wants your seat (" + seat + "). Answer within " + SaintRules.DAYS
                + " days, or it may pass to them. ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("[Fight now]").withStyle(st -> st.withColor(ChatFormatting.GREEN).withBold(true)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/saints accept"))));
    }

    /** The holder answers: null when the duel begins, else why it can't yet. */
    public static String accept(ServerPlayer holder) {
        var server = holder.server;
        int seat = seatOf(server, holder.getUUID());
        var s = seat == 0 ? null : Data.get(server).seats[seat];
        if (s == null || s.challenger == null) return "Nobody has challenged you.";
        var other = server.getPlayerList().getPlayer(s.challenger);
        if (other == null) return s.challengerName + " isn't online right now.";
        if (QuestPlaces.of(server).get(Arena.PLACE) == null) return "The arena isn't set up yet. Staff: /fc quest place cup_arena 24";
        if (Arena.busy()) return "The arena is in use. Try again after this fight.";
        if (Arena.refusal(holder) != null) return "You can't fight now: a mage who " + Arena.refusal(holder) + " can't be brought in.";
        if (Arena.refusal(other) != null) return s.challengerName + " " + Arena.refusal(other) + ".";
        UUID challenger = s.challenger;
        say(server, s.name + " and " + s.challengerName + " fight for seat " + seat + "!");
        return Arena.bout(holder, other, winner -> settle(server, seat, challenger, winner)) ? null : "The duel couldn't start. Try again.";
    }

    /** The duel is over; {@code winner} is null for a draw, which keeps the seat. */
    static void settle(MinecraftServer server, int seat, UUID challenger, UUID winner) {
        var d = Data.get(server);
        var s = d.seats[seat];
        if (!challenger.equals(s.challenger)) return;            // resigned or cleared meanwhile
        boolean takes = challenger.equals(winner);
        String name = s.challengerName, old = s.name;
        if (takes) d.pass(seat);
        else d.clearChallenge(s);
        d.seats[seat].rests = Quests.today() + SaintRules.REST_DAYS;
        d.setDirty();
        say(server, takes ? name + " takes seat " + seat + " of the Ten Wizard Saints from " + old + "!"
                : old + " keeps seat " + seat + " of the Ten Wizard Saints.");
        for (var p : server.getPlayerList().getPlayers()) retitle(p, d);
    }

    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 1200 != 600) return;
        var d = Data.get(server);
        long today = Quests.today();
        for (int i = 1; i <= SaintRules.SEATS; i++) {
            var s = d.seats[i];
            if (s.challenger == null) continue;
            boolean h = server.getPlayerList().getPlayer(s.holder) != null, c = server.getPlayerList().getPlayer(s.challenger) != null;
            if (h) s.seen++;
            if (h && c) s.overlap++;
            if (h || c) d.setDirty();
            if (today <= s.deadline || Arena.busy()) continue;
            if (SaintRules.passes(s.overlap, s.seen)) settle(server, i, s.challenger, s.challenger);
            else {
                say(server, s.challengerName + "'s challenge for seat " + i + " has lapsed.");
                d.clearChallenge(s);
            }
        }
    }

    /** Makes a mage's Saint title match their seat. */
    private static void retitle(ServerPlayer p, Data d) {
        int seat = d.seatOf(p.getUUID());
        for (String t : new String[]{SaintRules.title(1), SaintRules.title(SaintRules.SEATS)})
            if (seat > 0 && SaintRules.title(seat).equals(t)) Quests.grantTitle(p, t);
            else Quests.revokeTitle(p, t);
    }

    private static void say(MinecraftServer server, String line) {
        server.getPlayerList().broadcastSystemMessage(Component.literal("[Saints' Register] ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(line).withStyle(ChatFormatting.YELLOW)), false);
    }

    private static int show(CommandSourceStack src) {
        var d = Data.get(src.getServer());
        src.sendSuccess(() -> Component.literal("The Ten Wizard Saints").withStyle(ChatFormatting.GOLD), false);
        for (int i = 1; i <= SaintRules.SEATS; i++) {
            var s = d.seats[i];
            String line = i + ". " + (s.holder == null ? "(empty)" : s.name + ", " + SaintRules.title(i))
                    + (s.challenger == null ? "" : ", challenged by " + s.challengerName);
            src.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }

    private static int answer(CommandSourceStack src, String no) {
        if (no == null) return 1;
        src.sendFailure(Component.literal(no));
        return 0;
    }

    static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("saints").executes(c -> show(c.getSource()))
                .then(Commands.literal("claim").executes(c -> answer(c.getSource(), claim(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("challenge").then(Commands.argument("seat", IntegerArgumentType.integer(1, SaintRules.SEATS))
                        .executes(c -> answer(c.getSource(), challenge(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "seat"))))))
                .then(Commands.literal("accept").executes(c -> answer(c.getSource(), accept(c.getSource().getPlayerOrException()))))
                .then(Commands.literal("resign").executes(c -> {
                    var p = c.getSource().getPlayerOrException();
                    int seat = seatOf(p.server, p.getUUID());
                    if (seat == 0) return answer(c.getSource(), "You hold no seat.");
                    if (Arena.busy()) return answer(c.getSource(), "Wait until the fight in the arena is over.");
                    empty(p.server, seat);
                    say(p.server, p.getGameProfile().getName() + " gives up seat " + seat + ".");
                    return 1;
                }))
                .then(Commands.literal("remove").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("seat", IntegerArgumentType.integer(1, SaintRules.SEATS)).executes(c -> {
                            int seat = IntegerArgumentType.getInteger(c, "seat");
                            empty(c.getSource().getServer(), seat);
                            c.getSource().sendSuccess(() -> Component.literal("Seat " + seat + " is empty."), true);
                            return 1;
                        }))));
    }

    /** Empties a seat; a challenger who was waiting for it takes it. */
    public static void empty(MinecraftServer server, int seat) {
        var d = Data.get(server);
        if (d.seats[seat].challenger != null) {
            d.seats[seat].holder = null;       // they left it: they don't get the challenger's old seat in return
            d.seats[seat].name = "";
            d.pass(seat);
        } else d.seats[seat] = new Seat();
        d.setDirty();
        for (var p : server.getPlayerList().getPlayers()) retitle(p, d);
    }

    static final class Data extends SavedData {
        final Seat[] seats = new Seat[SaintRules.SEATS + 1];
        static final Factory<Data> FACTORY = new Factory<>(Data::new, Data::load, null);

        Data() {
            for (int i = 0; i < seats.length; i++) seats[i] = new Seat();
        }

        static Data get(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_saints");
        }

        int seatOf(UUID id) {
            for (int i = 1; i < seats.length; i++) if (id != null && id.equals(seats[i].holder)) return i;
            return 0;
        }

        void sit(int seat, UUID id, String name) {
            var s = seats[seat] = new Seat();
            s.holder = id;
            s.name = name;
            s.since = Quests.today();
            setDirty();
        }

        /** The challenger takes the seat; if they held a lower one, the old holder moves there. */
        void pass(int seat) {
            var s = seats[seat];
            UUID in = s.challenger, out = s.holder;
            String inName = s.challengerName, outName = s.name;
            int lower = seatOf(in);
            sit(seat, in, inName);
            if (lower > 0) {
                var l = seats[lower];
                l.holder = out;                    // a challenge for the lower seat still stands, now against them
                l.name = outName;
                l.since = Quests.today();
                l.overlap = l.seen = 0;
                if (out == null || out.equals(l.challenger)) clearChallenge(l);
            }
            setDirty();
        }

        void clearChallenge(Seat s) {
            s.challenger = null;
            s.challengerName = "";
            s.overlap = s.seen = 0;
            setDirty();
        }

        static Data load(CompoundTag tag, HolderLookup.Provider lookup) {
            var d = new Data();
            for (int i = 1; i < d.seats.length; i++) {
                var t = tag.getCompound("seat" + i);
                var s = d.seats[i];
                if (t.hasUUID("holder")) s.holder = t.getUUID("holder");
                if (t.hasUUID("challenger")) s.challenger = t.getUUID("challenger");
                s.name = t.getString("name");
                s.challengerName = t.getString("challenger_name");
                s.since = t.getLong("since");
                s.rests = t.getLong("rests");
                s.deadline = t.getLong("deadline");
                s.overlap = t.getInt("overlap");
                s.seen = t.getInt("seen");
            }
            return d;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            for (int i = 1; i < seats.length; i++) {
                var s = seats[i];
                var t = new CompoundTag();
                if (s.holder != null) t.putUUID("holder", s.holder);
                if (s.challenger != null) t.putUUID("challenger", s.challenger);
                t.putString("name", s.name);
                t.putString("challenger_name", s.challengerName);
                t.putLong("since", s.since);
                t.putLong("rests", s.rests);
                t.putLong("deadline", s.deadline);
                t.putInt("overlap", s.overlap);
                t.putInt("seen", s.seen);
                tag.put("seat" + i, t);
            }
            return tag;
        }
    }
}
