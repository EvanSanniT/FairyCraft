package com.arcaneguilds.guild;

import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.quest.QuestFoes;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.saveddata.SavedData;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Guild wars (Evan, Dec 25 2026). One Guild Master declares, the other accepts, and from then on the two guilds may fight each
 * other anywhere but in safe zones, and break, rob and burn each other's land, until one of them surrenders, the other
 * has {@link WarRules#WIN} kills, or both make peace.
 * Nothing in a war is a crime. Everybody else's land, the city and Fiore stay as protected as ever. A guild has one war at a time.
 */
public final class Wars extends SavedData {
    private static final String FILE = "arcaneguilds_wars";
    private static final Factory<Wars> FACTORY = new Factory<>(Wars::new, Wars::load, null);

    /** A war between two guilds, by their keys: {@code a} declared it. */
    public static final class War {
        String a, b;                                                           // change only when a guild is renamed
        final long since;
        int killsA, killsB;
        long seenA, seenB;
        /** What each Guild Master put in, and who they were: it goes back to them when nobody wins. */
        long stake;
        @Nullable UUID payerA, payerB;
        /** When each fell last; not saved. */
        private final Map<UUID, Long> fell = new HashMap<>();

        War(String a, String b, long since) {
            this.a = a;
            this.b = b;
            this.since = seenA = seenB = since;
        }

        boolean has(String key) {
            return a.equals(key) || b.equals(key);
        }

        String other(String key) {
            return a.equals(key) ? b : a;
        }

        public int kills(String key) {
            return a.equals(key) ? killsA : killsB;
        }

        long seen(String key) {
            return a.equals(key) ? seenA : seenB;
        }
    }

    /** What one guild asked of another: a war, or peace. */
    private record Offer(String from, String to, boolean peace, long at, long stake) {}

    private static LongSupplier clock = System::currentTimeMillis;

    /** Another clock for tests, or the real one again with null. */
    public static void useTestClock(@Nullable LongSupplier test) {
        clock = test == null ? System::currentTimeMillis : test;
    }

    private final List<War> wars = new ArrayList<>();
    /** When a guild last beat another: "winner|loser". */
    private final Map<String, Long> victories = new HashMap<>();
    private final List<Offer> offers = new ArrayList<>();                      // gone after a restart

    public static Wars get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    /** A guild got another name: its war, its challenges and its victories go with it. */
    public void rename(String from, String to) {
        for (var w : wars) {
            if (w.a.equals(from)) w.a = to;
            if (w.b.equals(from)) w.b = to;
        }
        offers.removeIf(o -> o.from.equals(from) || o.to.equals(from));
        for (var e : Map.copyOf(victories).entrySet()) {
            String[] k = e.getKey().split("\\|", 2);
            if (k.length < 2 || !k[0].equals(from) && !k[1].equals(from)) continue;
            victories.remove(e.getKey());
            victories.put((k[0].equals(from) ? to : k[0]) + "|" + (k[1].equals(from) ? to : k[1]), e.getValue());
        }
        setDirty();
    }

    // ---- who fights whom ----

    public @Nullable War of(@Nullable String key) {
        if (key == null || wars.isEmpty()) return null;
        for (var w : wars) if (w.has(key)) return w;
        return null;
    }

    private static @Nullable String key(ServerPlayer p) {
        return Land.guildKey(GuildData.get(p.server).of(p.getUUID()));
    }

    /** Whether these two are on the two sides of a war. */
    public static boolean enemies(ServerPlayer a, ServerPlayer b) {
        var data = get(a.server);
        if (data.wars.isEmpty()) return false;
        String ka = key(a), kb = key(b);
        var w = data.of(ka);
        return w != null && kb != null && !ka.equals(kb) && w.has(kb);
    }

    /** Whether somebody is at war with the guild that owns some land. */
    public static boolean atWar(ServerPlayer p, String owner) {
        var data = get(p.server);
        if (data.wars.isEmpty()) return false;
        String mine = key(p);
        var w = data.of(mine);
        return w != null && !mine.equals(owner) && w.has(owner);
    }

    /**
     * Whether somebody may break, build, rob and set off TNT on a guild's land: at war with it, and its people are about to defend it. Not in a duel:
     * nobody could stop them there.
     */
    public static boolean raids(ServerPlayer p, String owner) {
        return atWar(p, owner) && !com.arcaneguilds.land.Duels.inDuel(p) && open(p.server, owner);
    }

    private static boolean open(MinecraftServer server, String key) {
        var w = get(server).of(key);
        return w != null && WarRules.open(online(server, key), w.seen(key), System.currentTimeMillis());
    }

    private static boolean online(MinecraftServer server, String key) {
        var g = GuildData.get(server).byName(key);
        if (g != null) for (var id : g.members) if (server.getPlayerList().getPlayer(id) != null) return true;
        return false;
    }

    // ---- declaring, accepting, ending ----

    private static @Nullable String notMaster(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        return g == null ? "You aren't in a guild." : !g.leader.equals(p.getUUID()) ? "Only the Guild Master decides about war and peace." : null;
    }

    private @Nullable Offer offer(@Nullable String from, String to, boolean peace) {
        long now = System.currentTimeMillis();
        offers.removeIf(o -> now - o.at > WarRules.OFFER);
        for (var o : offers) if (o.to.equals(to) && o.peace == peace && (from == null || o.from.equals(from))) return o;
        return null;
    }

    /** One guild challenges another. Null when the challenge stands, else what is in the way. */
    public static @Nullable String declare(ServerPlayer p, String name) {
        return declare(p, name, 0);
    }

    /** The same, with {@code stake} Jewel from each Guild Master for the winner. It is taken when the war begins. */
    public static @Nullable String declare(ServerPlayer p, String name, long stake) {
        String no = notMaster(p);
        if (no != null) return no;
        var guilds = GuildData.get(p.server);
        var mine = guilds.of(p.getUUID());
        var other = guilds.byName(name);
        if (other == null) return "There is no guild called " + name + ".";
        if (other == mine) return "Nobody wins a war against themselves.";
        var data = get(p.server);
        String me = Land.guildKey(mine), them = Land.guildKey(other);
        if (data.of(me) != null) return "One war at a time: " + mine.name + " is still at war.";
        if (data.of(them) != null) return other.name + " is at war with somebody else already.";
        var theirs = data.offer(them, me, false);                                     // they asked first
        if (theirs != null) return theirs.stake == stake ? accept(p, other.name) : other.name + " has challenged you already, for " + Jewels.amount(theirs.stake) + " each. /war accept or /war decline.";
        if (data.offer(me, them, false) != null) return other.name + " hasn't answered your challenge yet.";
        var master = p.server.getPlayerList().getPlayer(other.leader);
        if (master == null) return "The Guild Master of " + other.name + " isn't online to accept.";
        if (stake > 0 && Jewels.balance(p) < stake) return "You need " + Jewels.amount(stake) + " for the pot. To fight for your names alone: /war declare " + other.name + " 0";
        data.offers.add(new Offer(me, them, false, System.currentTimeMillis(), stake));
        tell(p.server, mine, red("[War] " + mine.name + " has challenged " + other.name + ". Their Guild Master has 10 minutes to accept."), null);
        tell(p.server, other, red("[War] " + mine.name + " challenges " + other.name + " to a guild war!").withStyle(ChatFormatting.BOLD), SoundEvents.RAID_HORN.value());
        master.sendSystemMessage(Component.literal("If you accept, both guilds may fight each other, and break and rob each other's land, until one side surrenders or the other has " + WarRules.WIN + " kills. "
                + (stake > 0 ? "Each Guild Master puts " + Jewels.amount(stake) + " in the pot, and the winner takes it all. " : "")).withStyle(ChatFormatting.GRAY)
                .append(click("Accept", "/war accept")).append(" ").append(click("Decline", "/war decline")));
        return null;
    }

    public static @Nullable String accept(ServerPlayer p, @Nullable String name) {
        String no = notMaster(p);
        if (no != null) return no;
        var guilds = GuildData.get(p.server);
        var mine = guilds.of(p.getUUID());
        var data = get(p.server);
        String me = Land.guildKey(mine);
        var o = data.offer(name == null ? null : name.toLowerCase(java.util.Locale.ROOT), me, false);
        var other = o == null ? null : guilds.byName(o.from);
        if (other == null) return "Nobody has challenged your guild.";
        if (data.of(me) != null || data.of(o.from) != null) return "One of the two guilds is at war already.";
        if (o.stake > 0) {
            if (!Jewels.charge(p, o.stake, "FairyCraft: war pot")) return "You need " + Jewels.amount(o.stake) + " for the pot.";
            if (!Jewels.charge(p.server, other.leader, o.stake, "FairyCraft: war pot")) {
                Jewels.pay(p.server, p.getUUID(), o.stake, "FairyCraft: war pot back");
                return "The Guild Master of " + other.name + " can't pay their half of the pot any more.";
            }
        }
        data.offers.removeIf(x -> x.to.equals(me) || x.from.equals(me) || x.to.equals(o.from) || x.from.equals(o.from));
        var war = new War(o.from, me, System.currentTimeMillis());
        war.stake = o.stake;
        war.payerA = other.leader;
        war.payerB = p.getUUID();
        data.wars.add(war);
        data.setDirty();
        p.server.getPlayerList().broadcastSystemMessage(red("⚔ GUILD WAR ⚔ " + other.name + " and " + mine.name + " are at war until one surrenders or the other has " + WarRules.WIN + " kills!" + (o.stake > 0 ? " The winner takes " + Jewels.amount(2 * o.stake) + "." : "")).withStyle(ChatFormatting.BOLD), false);
        for (var g : List.of(mine, other)) {
            var foe = g == mine ? other : mine;
            tell(p.server, g, Component.literal("You may fight members of " + foe.name + " everywhere but in safe zones, and break, build and open chests on their land while one of them is online. /war shows how it stands.").withStyle(ChatFormatting.GRAY), SoundEvents.WITHER_SPAWN);
        }
        return null;
    }

    public static @Nullable String decline(ServerPlayer p) {
        String no = notMaster(p);
        if (no != null) return no;
        var data = get(p.server);
        var mine = GuildData.get(p.server).of(p.getUUID());
        var o = data.offer(null, Land.guildKey(mine), false);
        if (o == null) return "Nobody has challenged your guild.";
        data.offers.remove(o);
        var other = GuildData.get(p.server).byName(o.from);
        for (var g : new GuildData.Guild[]{mine, other}) if (g != null) tell(p.server, g, Component.literal("[War] " + mine.name + " declined the challenge. There is no war.").withStyle(ChatFormatting.GRAY), null);
        return null;
    }

    /** One side claims defeat. */
    public static @Nullable String surrender(ServerPlayer p) {
        String no = notMaster(p);
        if (no != null) return no;
        String me = key(p);
        var w = get(p.server).of(me);
        if (w == null) return "Your guild isn't at war.";
        end(p.server, w, w.other(me), "has surrendered to");
        return null;
    }

    /** Both sides agree to stop: the first asks, the second makes it so. */
    public static @Nullable String peace(ServerPlayer p) {
        String no = notMaster(p);
        if (no != null) return no;
        String me = key(p);
        var data = get(p.server);
        var w = data.of(me);
        if (w == null) return "Your guild isn't at war.";
        String them = w.other(me);
        if (data.offer(them, me, true) != null) {
            end(p.server, w, null, "");
            return null;
        }
        if (data.offer(me, them, true) != null) return "They haven't answered yet.";
        data.offers.add(new Offer(me, them, true, System.currentTimeMillis(), 0));
        var guilds = GuildData.get(p.server);
        var mine = guilds.byName(me);
        var other = guilds.byName(them);
        tell(p.server, mine, Component.literal("[War] You offered peace. The other Guild Master has 10 minutes to agree.").withStyle(ChatFormatting.GRAY), null);
        if (other != null) {
            tell(p.server, other, red("[War] " + mine.name + " offers peace, without a winner."), SoundEvents.NOTE_BLOCK_BELL.value());
            var master = p.server.getPlayerList().getPlayer(other.leader);
            if (master != null) master.sendSystemMessage(click("Make peace", "/war peace"));
        }
        return null;
    }

    /** It is over; {@code winner} is null when both agreed to stop. */
    private static void end(MinecraftServer server, War w, @Nullable String winner, String how) {
        var data = get(server);
        data.wars.remove(w);
        data.offers.removeIf(o -> w.has(o.from) || w.has(o.to));
        data.setDirty();
        var guilds = GuildData.get(server);
        pot(server, w, winner == null ? null : guilds.byName(winner));
        if (winner == null) {
            server.getPlayerList().broadcastSystemMessage(Component.literal("⚔ " + name(server, w.a) + " and " + name(server, w.b) + " have made peace.").withStyle(ChatFormatting.GREEN), false);
            return;
        }
        String loser = w.other(winner);
        long now = System.currentTimeMillis();
        boolean counts = WarRules.counts(now - w.since, now - data.victories.getOrDefault(winner + "|" + loser, 0L));
        server.getPlayerList().broadcastSystemMessage(red("⚔ " + name(server, loser) + " " + how + " " + name(server, winner) + ". The war is over! ").withStyle(ChatFormatting.BOLD)
                .append(Component.literal(w.kills(winner) + " to " + w.kills(loser)).withStyle(ChatFormatting.GOLD)), false);
        var won = guilds.byName(winner);
        var lost = guilds.byName(loser);
        if (won != null) {
            tell(server, won, Component.literal("Victory!" + (counts ? " " + won.name + "'s name grows by " + WarRules.glory(w.kills(winner)) + "." : " It was too short, or too soon after the last one, to make a name.")).withStyle(ChatFormatting.GOLD), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
            if (counts) guilds.addReputation(won, WarRules.glory(w.kills(winner)));
        }
        if (lost != null) {
            tell(server, lost, Component.literal("The war is lost. Your land is protected again.").withStyle(ChatFormatting.GRAY), null);
            if (counts) guilds.addReputation(lost, WarRules.SHAME);
        }
        if (counts) data.victories.put(winner + "|" + loser, now);
    }

    /** The pot goes to the winner's Guild Master, or back to those who paid. */
    private static void pot(MinecraftServer server, War w, @Nullable GuildData.Guild won) {
        long stake = w.stake;
        w.stake = 0;
        if (stake <= 0) return;
        if (won != null) {
            Jewels.pay(server, won.leader, 2 * stake, "FairyCraft: war pot");
            tell(server, won, Component.literal("The pot of " + Jewels.amount(2 * stake) + " goes to your Guild Master.").withStyle(ChatFormatting.GOLD), null);
            return;
        }
        for (var id : new UUID[]{w.payerA, w.payerB}) if (id != null) {
            Jewels.pay(server, id, stake, "FairyCraft: war pot back");
            var m = server.getPlayerList().getPlayer(id);
            if (m != null) m.sendSystemMessage(Component.literal("Your half of the war pot is back: " + Jewels.amount(stake) + ".").withStyle(ChatFormatting.GOLD));
        }
    }

    private static String name(MinecraftServer server, String key) {
        var g = GuildData.get(server).byName(key);
        return g == null ? key : g.name;
    }

    // ---- while it lasts ----

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            decide(server);
            if (server.getTickCount() % 100 == 0) tick(server, System.currentTimeMillis());
        });
        EntityEvent.LIVING_DEATH.register((victim, source) -> {
            if (victim instanceof ServerPlayer v) {
                var a = source == null ? null : QuestFoes.player(source.getEntity());
                if (a == null && v.getKillCredit() instanceof ServerPlayer p) a = p;
                if (a != null && a != v) died(a, v);
            }
            return EventResult.pass();
        });
        PlayerEvent.PLAYER_JOIN.register(p -> {
            var w = get(p.server).of(key(p));
            if (w != null) p.sendSystemMessage(red("⚔ Your guild is at war with " + name(p.server, w.other(key(p))) + ". ").append(click("How it stands", "/war")));
        });
        LifecycleEvent.SERVER_STOPPING.register(s -> tick(s, System.currentTimeMillis()));
    }

    /** The first with enough kills has won. Not in the kill itself: the law still has to see that it was part of a war. */
    private static void decide(MinecraftServer server) {
        var data = get(server);
        if (data.wars.isEmpty()) return;
        for (var w : List.copyOf(data.wars)) if (Math.max(w.killsA, w.killsB) >= WarRules.WIN)
            end(server, w, w.killsA >= w.killsB ? w.a : w.b, "has fallen " + WarRules.WIN + " times and lost to");
    }

    /** Notes who has people about; a guild that is gone, or stays away for days, has lost. */
    static void tick(MinecraftServer server, long now) {
        var data = get(server);
        for (var w : List.copyOf(data.wars)) {
            for (String key : List.of(w.a, w.b)) {
                if (GuildData.get(server).byName(key) == null) {
                    end(server, w, w.other(key), "is no more and has lost to");
                    break;
                }
                if (online(server, key)) {
                    if (key.equals(w.a)) w.seenA = now;
                    else w.seenB = now;
                    data.setDirty();
                } else if (now - w.seen(key) > WarRules.ABSENT) {
                    end(server, w, w.other(key), "hasn't been seen for days and has lost to");
                    break;
                }
            }
        }
    }

    private static void died(ServerPlayer a, ServerPlayer v) {
        if (!enemies(a, v)) return;
        String mine = key(a), theirs = key(v);
        var w = get(a.server).of(mine);
        long now = clock.getAsLong();
        Long last = w.fell.get(v.getUUID());
        if (last != null && now - last < WarRules.SAME_FOE) {
            a.sendSystemMessage(Component.literal("[War] " + v.getGameProfile().getName() + " fell only a moment ago, so this one doesn't count.").withStyle(ChatFormatting.GRAY));
            return;
        }
        w.fell.put(v.getUUID(), now);
        if (w.a.equals(mine)) w.killsA++;
        else w.killsB++;
        get(a.server).setDirty();
        var line = red("[War] " + a.getGameProfile().getName() + " struck down " + v.getGameProfile().getName() + ". " + name(a.server, mine) + " " + w.kills(mine) + " : " + w.kills(theirs) + " " + name(a.server, theirs) + ". " + WarRules.WIN + " wins.");
        for (String k : List.of(mine, theirs)) tell(a.server, GuildData.get(a.server).byName(k), line, null);
    }

    private static MutableComponent red(String s) {
        return Component.literal(s).withStyle(st -> st.withColor(0xE05040));
    }

    private static MutableComponent click(String label, String command) {
        return Component.literal("[" + label + "]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    private static void tell(MinecraftServer server, @Nullable GuildData.Guild g, Component line, @Nullable SoundEvent sound) {
        if (g == null) return;
        for (var id : g.members) {
            var m = server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            m.sendSystemMessage(line);
            if (sound != null) m.playNotifySound(sound, SoundSource.PLAYERS, .6f, 1);
        }
    }

    /** How a player's own war stands, and every other one. */
    private static void show(CommandSourceStack src) {
        var server = src.getServer();
        var data = get(server);
        var p = src.getPlayer();
        String mine = p == null ? null : key(p);
        var w = data.of(mine);
        if (w != null) {
            String foe = w.other(mine);
            src.sendSystemMessage(red("⚔ " + name(server, mine) + " " + w.kills(mine) + " : " + w.kills(foe) + " " + name(server, foe)).withStyle(ChatFormatting.BOLD));
            src.sendSystemMessage(Component.literal(open(server, foe) ? "Their land is open to you." : "None of them has been online for 10 minutes, so their land is protected until one comes back.")
                    .append(" The first guild with " + WarRules.WIN + " kills wins" + (w.stake > 0 ? " " + Jewels.amount(2 * w.stake) : "") + ".").withStyle(ChatFormatting.GRAY));
            if (notMaster(p) == null) src.sendSystemMessage(click("Offer peace", "/war peace").append(" ").append(click("Surrender", "/war surrender")));
        } else if (mine != null && data.offer(null, mine, false) != null) {
            src.sendSystemMessage(red(name(server, Objects.requireNonNull(data.offer(null, mine, false)).from) + " challenges your guild. ").append(click("Accept", "/war accept")).append(" ").append(click("Decline", "/war decline")));
        } else src.sendSystemMessage(Component.literal("Your guild is at peace. A Guild Master declares war with /war declare <guild>; it starts when the other one accepts.").withStyle(ChatFormatting.GRAY));
        for (var o : data.wars) if (o != w) src.sendSystemMessage(Component.literal("⚔ " + name(server, o.a) + " " + o.killsA + " : " + o.killsB + " " + name(server, o.b)).withStyle(ChatFormatting.GRAY));
    }

    // ---- commands ----

    private interface Deed {
        @Nullable String go(ServerPlayer p);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> say(String word, Deed deed) {
        return Commands.literal(word).executes(c -> done(c.getSource(), deed.go(c.getSource().getPlayerOrException())));
    }

    private static int done(CommandSourceStack src, @Nullable String no) {
        if (no != null) src.sendFailure(Component.literal(no));
        return no == null ? 1 : 0;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> tree() {
        return Commands.literal("war")
                .executes(c -> {
                    show(c.getSource());
                    return 1;
                })
                .then(Commands.literal("declare").then(Commands.argument("guild", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GuildData.get(c.getSource().getServer()).all().stream().map(g -> g.name), b))
                        .executes(c -> done(c.getSource(), declare(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "guild"), WarRules.POT)))
                        .then(Commands.argument("jewel", com.mojang.brigadier.arguments.LongArgumentType.longArg(0, WarRules.MOST_POT))
                                .executes(c -> done(c.getSource(), declare(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "guild"),
                                        com.mojang.brigadier.arguments.LongArgumentType.getLong(c, "jewel")))))))
                .then(say("accept", p -> accept(p, null)))
                .then(say("decline", Wars::decline))
                .then(say("peace", Wars::peace))
                .then(Commands.literal("surrender").executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            String no = notMaster(p);
                            if (no == null && get(p.server).of(key(p)) == null) no = "Your guild isn't at war.";
                            if (no == null) p.sendSystemMessage(red("Claim defeat? The other guild wins the war. ").append(click("Yes, surrender", "/war surrender confirm")));
                            return done(c.getSource(), no);
                        })
                        .then(say("confirm", Wars::surrender)))
                .then(Commands.literal("staff").requires(s -> s.hasPermission(2)).then(Commands.literal("end").then(Commands.argument("guild", StringArgumentType.word()).executes(c -> {
                    var server = c.getSource().getServer();
                    var w = get(server).of(StringArgumentType.getString(c, "guild").toLowerCase(java.util.Locale.ROOT));
                    if (w == null) return done(c.getSource(), "That guild isn't at war.");
                    end(server, w, null, "");
                    return 1;
                }))));
    }

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(tree());
    }

    // ---- saving ----

    @Override
    public CompoundTag save(CompoundTag tag, Provider registries) {
        var list = new ListTag();
        for (var w : wars) {
            var t = new CompoundTag();
            t.putString("a", w.a);
            t.putString("b", w.b);
            t.putLong("since", w.since);
            t.putInt("kills_a", w.killsA);
            t.putInt("kills_b", w.killsB);
            t.putLong("seen_a", w.seenA);
            t.putLong("seen_b", w.seenB);
            t.putLong("stake", w.stake);
            if (w.payerA != null) t.putUUID("payer_a", w.payerA);
            if (w.payerB != null) t.putUUID("payer_b", w.payerB);
            list.add(t);
        }
        tag.put("wars", list);
        var won = new CompoundTag();
        victories.forEach(won::putLong);
        tag.put("victories", won);
        return tag;
    }

    static Wars load(CompoundTag tag, Provider registries) {
        var out = new Wars();
        for (var e : tag.getList("wars", Tag.TAG_COMPOUND)) {
            var t = (CompoundTag) e;
            var w = new War(t.getString("a"), t.getString("b"), t.getLong("since"));
            w.killsA = t.getInt("kills_a");
            w.killsB = t.getInt("kills_b");
            w.seenA = t.getLong("seen_a");
            w.seenB = t.getLong("seen_b");
            w.stake = t.getLong("stake");
            if (t.hasUUID("payer_a")) w.payerA = t.getUUID("payer_a");
            if (t.hasUUID("payer_b")) w.payerB = t.getUUID("payer_b");
            out.wars.add(w);
        }
        var won = tag.getCompound("victories");
        for (String k : won.getAllKeys()) out.victories.put(k, won.getLong(k));
        return out;
    }
}
