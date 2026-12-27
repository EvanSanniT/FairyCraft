package com.arcaneguilds.land;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.DuelRules.End;
import com.arcaneguilds.magic.FairDuel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.LongArgumentType;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * {@code /duel <player> [wager]}: a one-on-one fight, for fun or for Jewels. Nobody dies: a blow that would kill
 * leaves the loser on half a heart. Duellists can hurt each other anywhere (even in safe zones and guild mates),
 * and nobody else can hurt them or be hurt by them until it ends. Stakes are held by the server from the moment
 * the duel is accepted and are kept in the save, so a crash pays them back at the next start.
 */
public final class Duels {
    private Duels() {}

    static final class Challenge {
        final UUID from, to;
        final long wager;
        final long until;
        final boolean fair;

        Challenge(UUID from, UUID to, long wager, long until, boolean fair) {
            this.fair = fair;
            this.from = from;
            this.to = to;
            this.wager = wager;
            this.until = until;
        }
    }

    static final class Fight {
        final UUID a, b;
        final long wager;
        final Vec3 centre;
        final String dim;
        final long start;     // tick the countdown began
        boolean live;
        /** The even level of a fair duel, or null when real levels count. */
        final FairDuel.Terms fair;
        /** Whether a win by this duellist goes on the record (not against someone far weaker). */
        final boolean aCounts, bCounts;
        /** What each had left before the duel healed them: a duel that is called off gives nobody free health. */
        float aHealth = Float.MAX_VALUE, bHealth = Float.MAX_VALUE;

        Fight(UUID a, UUID b, long wager, Vec3 centre, String dim, long start, FairDuel.Terms fair,
              boolean aCounts, boolean bCounts) {
            this.fair = fair;
            this.aCounts = aCounts;
            this.bCounts = bCounts;
            this.a = a;
            this.b = b;
            this.wager = wager;
            this.centre = centre;
            this.dim = dim;
            this.start = start;
        }

        UUID other(UUID id) {
            return id.equals(a) ? b : a;
        }
    }

    private static final Map<UUID, Challenge> OUT = new HashMap<>();      // by challenger
    private static final Map<UUID, Fight> FIGHTS = new HashMap<>();       // by each duellist
    private static final Map<UUID, Long> COOLDOWN = new HashMap<>();      // tick a player may duel again
    /** Step 4.14: who to tell when an arranged fight ends (the Magic Cup, the Saint seats). */
    private static final Map<Fight, java.util.function.Consumer<UUID>> AFTER = new java.util.IdentityHashMap<>();

    // ---- queries used by Land ----

    public static boolean inDuel(ServerPlayer p) {
        return FIGHTS.containsKey(p.getUUID());
    }

    /** 1 if the two are fighting each other (and the countdown is over), -1 if either is busy with another duel, 0 if neither. */
    public static int state(ServerPlayer x, ServerPlayer y) {
        Fight fx = FIGHTS.get(x.getUUID()), fy = FIGHTS.get(y.getUUID());
        if (fx == null && fy == null) return 0;
        if (fx != null && fx == fy) return fx.live ? 1 : -1;
        return -1;
    }

    /** The even level two duellists fight at, or null when they aren't in a fair duel with each other. */
    public static FairDuel.Terms fairTerms(ServerPlayer x, ServerPlayer y) {
        Fight f = FIGHTS.get(x.getUUID());
        return f != null && f == FIGHTS.get(y.getUUID()) ? f.fair : null;
    }

    /** The even level {@code p} fights at right now, or null outside a fair duel. */
    public static FairDuel.Terms fairTerms(ServerPlayer p) {
        Fight f = FIGHTS.get(p.getUUID());
        return f == null ? null : f.fair;
    }

    static int cooldown(MinecraftServer server, UUID id) {
        long t = COOLDOWN.getOrDefault(id, 0L) - server.getTickCount();
        return t <= 0 ? 0 : (int) ((t + 19) / 20);
    }

    static DuelRules.Challenge facts(ServerPlayer from, ServerPlayer to, long wager, boolean accepting) {
        MinecraftServer s = from.server;
        boolean same = from.level() == to.level();
        boolean fromBusy = FIGHTS.containsKey(from.getUUID()) || (!accepting && OUT.containsKey(from.getUUID()));
        boolean realm = from.level().dimension().location().getPath().equals("spirit_world");
        return new DuelRules.Challenge(from == to, s.getPlayerList().getPlayer(to.getUUID()) != null, same,
                same ? from.distanceTo(to) : Double.MAX_VALUE, fromBusy, FIGHTS.containsKey(to.getUUID()),
                from.isCreative() || from.isSpectator(), to.isCreative() || to.isSpectator(),
                cooldown(s, from.getUUID()), cooldown(s, to.getUUID()), wager,
                wager > 0 ? Jewels.balance(s, from.getUUID()) : 0, wager > 0 ? Jewels.balance(s, to.getUUID()) : 0, realm);
    }

    // ---- commands ----

    /** " Level 40 Wind mage, power 310: stronger than you." from {@code viewer}'s side; empty without magic. */
    private static String strength(ServerPlayer viewer, ServerPlayer other) {
        var mine = FairDuel.power(viewer);
        var theirs = FairDuel.power(other);
        if (mine == null || theirs == null) return "";
        return DuelRules.strength(other.getGameProfile().getName(), PlayerStore.INSTANCE.magic(other).level(),
                PlayerStore.INSTANCE.magic(other).prestige(), theirs.score(), mine.compare(theirs));
    }

    static int challenge(ServerPlayer from, ServerPlayer to, long wager, boolean fair) {
        String no = DuelRules.refusal(facts(from, to, wager, false));
        if (no == null) no = busy(from, to);
        if (no != null) {
            from.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return 0;
        }
        OUT.put(from.getUUID(), new Challenge(from.getUUID(), to.getUUID(), wager,
                from.server.getTickCount() + DuelRules.CHALLENGE_SECONDS * 20L, fair));
        String name = from.getGameProfile().getName();
        String stake = wager > 0 ? " for " + LandRules.jewels(wager) + " each (winner takes " + LandRules.jewels(DuelRules.pot(wager)) + ")" : " for fun";
        to.sendSystemMessage(Component.literal(name + " challenges you to a " + (fair ? "fair duel" : "duel") + stake + ". "
                        + (fair ? DuelRules.FAIR_NOTE : strength(to, from))).withStyle(ChatFormatting.GOLD)
                .append(GuildClaims.button("[Accept]", "/duel accept " + name, ChatFormatting.GREEN))
                .append(Component.literal(" "))
                .append(GuildClaims.button("[Decline]", "/duel decline " + name, ChatFormatting.RED)));
        from.sendSystemMessage(Component.literal("You challenged " + to.getGameProfile().getName() + stake + ". They have "
                + DuelRules.CHALLENGE_SECONDS + "s to answer. " + (fair ? DuelRules.FAIR_NOTE : strength(from, to))).withStyle(ChatFormatting.GOLD));
        return 1;
    }

    static Challenge challengeTo(ServerPlayer to, ServerPlayer from) {
        if (from != null) {
            Challenge c = OUT.get(from.getUUID());
            return c != null && c.to.equals(to.getUUID()) ? c : null;
        }
        Challenge newest = null;
        for (Challenge c : OUT.values()) if (c.to.equals(to.getUUID()) && (newest == null || c.until > newest.until)) newest = c;
        return newest;
    }

    static int accept(ServerPlayer to, ServerPlayer fromArg) {
        MinecraftServer s = to.server;
        Challenge c = challengeTo(to, fromArg);
        if (c == null || c.until < s.getTickCount()) {
            if (c != null) OUT.remove(c.from);
            to.sendSystemMessage(Component.literal("No duel challenge to accept.").withStyle(ChatFormatting.RED));
            return 0;
        }
        ServerPlayer from = s.getPlayerList().getPlayer(c.from);
        if (from == null) {
            OUT.remove(c.from);
            to.sendSystemMessage(Component.literal("That player isn't online any more.").withStyle(ChatFormatting.RED));
            return 0;
        }
        String no = DuelRules.refusal(facts(from, to, c.wager, true));
        if (no == null) no = busy(from, to);
        if (no != null) {
            to.sendSystemMessage(Component.literal(no).withStyle(ChatFormatting.RED));
            return 0;
        }
        OUT.remove(c.from);
        OUT.remove(to.getUUID());                 // any challenge the accepter had out is dropped
        LandData d = LandData.get(s);
        if (c.wager > 0) {
            if (!Jewels.charge(s, from.getUUID(), c.wager, "FairyCraft: duel stake")) {
                to.sendSystemMessage(Component.literal("The challenger couldn't pay the stake.").withStyle(ChatFormatting.RED));
                return 0;
            }
            d.hold(from.getUUID(), c.wager);
            if (!Jewels.charge(s, to.getUUID(), c.wager, "FairyCraft: duel stake")) {
                d.release(from.getUUID(), c.wager);
                Jewels.pay(s, from.getUUID(), c.wager, "FairyCraft: duel stake returned");
                to.sendSystemMessage(Component.literal("You couldn't pay the stake.").withStyle(ChatFormatting.RED));
                return 0;
            }
            d.hold(to.getUUID(), c.wager);
        }
        Vec3 centre = from.position().add(to.position()).scale(0.5);
        Fight f = new Fight(from.getUUID(), to.getUUID(), c.wager, centre, Land.dim(from.level()), s.getTickCount(),
                c.fair ? FairDuel.terms(from, to) : null,
                c.fair || !FairDuel.farAbove(from, to), c.fair || !FairDuel.farAbove(to, from));
        FIGHTS.put(f.a, f);
        FIGHTS.put(f.b, f);
        f.aHealth = from.getHealth();
        f.bHealth = to.getHealth();
        for (ServerPlayer p : List.of(from, to)) {
            p.setHealth(p.getMaxHealth());
            p.clearFire();
            p.sendSystemMessage(Component.literal("Duel accepted" + (c.wager > 0 ? " (" + LandRules.jewels(DuelRules.pot(c.wager)) + " pot)" : "")
                    + ". Stay within " + (int) DuelRules.ARENA_RADIUS + " blocks. The first blow that would kill wins it; nobody dies.")
                    .withStyle(ChatFormatting.GOLD));
        }
        return 1;
    }

    /**
     * Step 4.14: an arranged fight round {@code centre}, with no wager and no challenge, always on fair terms. {@code after} gets the winner
     * once it is over, or null for a draw; it isn't told when the server stops. False if either is already duelling.
     */
    public static boolean match(ServerPlayer a, ServerPlayer b, Vec3 centre, java.util.function.Consumer<UUID> after) {
        return match(a, b, centre, FairDuel.terms(a, b), after);
    }

    /** The same at a set level and prestige. */
    public static boolean match(ServerPlayer a, ServerPlayer b, Vec3 centre, FairDuel.Terms terms, java.util.function.Consumer<UUID> after) {
        if (a == b || inDuel(a) || inDuel(b) || a.level() != b.level()) return false;
        OUT.remove(a.getUUID());
        OUT.remove(b.getUUID());
        Fight f = new Fight(a.getUUID(), b.getUUID(), 0, centre, Land.dim(a.level()), a.server.getTickCount(),
                terms, true, true);
        FIGHTS.put(f.a, f);
        FIGHTS.put(f.b, f);
        AFTER.put(f, after);
        for (ServerPlayer p : List.of(a, b)) {
            p.setHealth(p.getMaxHealth());
            p.clearFire();
        }
        return true;
    }

    static int decline(ServerPlayer to, ServerPlayer fromArg) {
        Challenge c = challengeTo(to, fromArg);
        if (c == null) {
            to.sendSystemMessage(Component.literal("No duel challenge to decline.").withStyle(ChatFormatting.RED));
            return 0;
        }
        OUT.remove(c.from);
        ServerPlayer from = to.server.getPlayerList().getPlayer(c.from);
        if (from != null) from.sendSystemMessage(Component.literal(to.getGameProfile().getName() + " declined your duel.").withStyle(ChatFormatting.GRAY));
        to.sendSystemMessage(Component.literal("Declined.").withStyle(ChatFormatting.GRAY));
        return 1;
    }

    static int cancel(ServerPlayer p) {
        if (OUT.remove(p.getUUID()) != null) {
            p.sendSystemMessage(Component.literal("Challenge withdrawn.").withStyle(ChatFormatting.GRAY));
            return 1;
        }
        Fight f = FIGHTS.get(p.getUUID());
        if (f != null) {
            end(p.server, f, f.other(p.getUUID()), End.FORFEIT);
            return 1;
        }
        p.sendSystemMessage(Component.literal("You have no duel or challenge.").withStyle(ChatFormatting.RED));
        return 0;
    }

    static int stats(CommandSourceStack src, ServerPlayer who) {
        int[] r = LandData.get(src.getServer()).record(who.getUUID());
        src.sendSuccess(() -> Component.literal(who.getGameProfile().getName() + ": " + r[0] + " won, " + r[1] + " lost, " + r[2] + " drawn.")
                .withStyle(ChatFormatting.GOLD), false);
        return r[0];
    }

    // ---- the fight ----

    /**
     * EntityEvent.LIVING_DEATH, before anything else: a duellist's death is called off and the duel ends. The void
     * and /kill still kill (as a forfeit) so nobody is left falling forever.
     */
    public static boolean intercept(LivingEntity e, DamageSource source) {
        if (!(e instanceof ServerPlayer p)) return false;
        Fight f = FIGHTS.get(p.getUUID());
        if (f == null) return false;
        UUID winner = f.other(p.getUUID());
        if (source != null && source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            end(p.server, f, winner, End.FORFEIT);
            return false;
        }
        p.setHealth(1.0f);
        p.clearFire();
        p.removeAllEffects();
        end(p.server, f, f.live ? winner : null, f.live ? End.DEFEATED : End.DRAW);
        return true;
    }

    /** Step 4.6 (Evan, Dec 19): Iced Shell calls the duel off as a draw, since nobody wins that fight; stakes come back. */
    public static void callOff(ServerPlayer p) {
        Fight f = FIGHTS.get(p.getUUID());
        if (f != null) end(p.server, f, null, End.DRAW);
    }

    /** A duel is no way out of another fight: neither may have fought just now, or have Rune Knights after them. */
    private static String busy(ServerPlayer from, ServerPlayer to) {
        for (ServerPlayer p : List.of(from, to)) {
            boolean me = p == from;
            if (DuelEvents.settingUp(p)) return p.getGameProfile().getName() + " is about to fight in a duel event.";
            if (com.arcaneguilds.world.edolas.EdolasSpawn.combatLeft(p) > 0)
                return (me ? "The challenger is" : to.getGameProfile().getName() + " is") + " still in a fight. Duels start " + DuelRules.CALM_SECONDS + " seconds after one.";
            if (!com.arcaneguilds.law.Hunters.after(p.getUUID()).isEmpty())
                return (me ? "The challenger has" : to.getGameProfile().getName() + " has") + " Rune Knights after them. No duels until they are gone.";
        }
        return null;
    }

    private static void unheal(MinecraftServer s, UUID id, float before) {
        ServerPlayer p = s.getPlayerList().getPlayer(id);
        if (p != null && p.isAlive() && p.getHealth() > before) p.setHealth(Math.max(1, before));
    }

    static void end(MinecraftServer s, Fight f, UUID winner, End how) {
        if (FIGHTS.get(f.a) != f) return;
        FIGHTS.remove(f.a);
        FIGHTS.remove(f.b);
        long cool = s.getTickCount() + DuelRules.COOLDOWN_SECONDS * 20L;
        COOLDOWN.values().removeIf(at -> at < s.getTickCount());
        COOLDOWN.put(f.a, cool);
        COOLDOWN.put(f.b, cool);
        if (how != End.DEFEATED) {
            unheal(s, f.a, f.aHealth);
            unheal(s, f.b, f.bHealth);
        }
        LandData d = LandData.get(s);
        d.release(f.a, f.wager);
        d.release(f.b, f.wager);
        String an = Parties.name(s, f.a), bn = Parties.name(s, f.b);
        String line;
        if (winner == null || how == End.DRAW) {
            Jewels.pay(s, f.a, f.wager, "FairyCraft: duel draw, stake returned");
            Jewels.pay(s, f.b, f.wager, "FairyCraft: duel draw, stake returned");
            d.addResult(f.a, 2);
            d.addResult(f.b, 2);
            line = DuelRules.result(an, bn, End.DRAW, f.wager);
        } else {
            UUID loser = f.other(winner);
            Jewels.pay(s, winner, DuelRules.pot(f.wager), "FairyCraft: duel won");
            // Beating someone far weaker leaves both records alone; losing to them still counts.
            boolean counts = winner.equals(f.a) ? f.aCounts : f.bCounts;
            if (counts) {
                d.addResult(winner, 0);
                com.arcaneguilds.magic.cosmetic.SpellStyles.did(s.getPlayerList().getPlayer(winner), com.arcaneguilds.magic.cosmetic.SpellStyles.Feat.DUELS);
                d.addResult(loser, 1);
            }
            com.arcaneguilds.magic.progress.Leaderboards.get(s).invalidateCache();
            line = DuelRules.result(Parties.name(s, winner), Parties.name(s, loser), how, f.wager);
        }
        Component msg = Component.literal(line).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
        var level = s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION,
                net.minecraft.resources.ResourceLocation.parse(f.dim)));
        List<ServerPlayer> told = new ArrayList<>();
        if (level != null)
            for (ServerPlayer o : level.players())
                if (o.position().distanceTo(f.centre) <= 64) told.add(o);
        for (UUID id : List.of(f.a, f.b)) {
            ServerPlayer o = s.getPlayerList().getPlayer(id);
            if (o != null && !told.contains(o)) told.add(o);
        }
        for (ServerPlayer o : told) o.sendSystemMessage(msg);
        if (winner != null && how != End.DRAW) {
            ServerPlayer w = s.getPlayerList().getPlayer(winner);
            if (w != null) w.serverLevel().playSound(null, w.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
        }
        var after = AFTER.remove(f);
        if (after != null) after.accept(how == End.DRAW ? null : winner);
    }

    public static void tick(MinecraftServer s) {
        long now = s.getTickCount();
        if (now % 20 == 0) OUT.values().removeIf(c -> c.until < now);
        for (Fight f : new ArrayList<>(new java.util.LinkedHashSet<>(FIGHTS.values()))) {
            long t = now - f.start;
            if (!f.live) {
                if (t % 20 == 0) {
                    int left = DuelRules.COUNTDOWN_SECONDS - (int) (t / 20);
                    for (UUID id : List.of(f.a, f.b)) {
                        ServerPlayer p = s.getPlayerList().getPlayer(id);
                        if (p == null) continue;
                        p.connection.send(new ClientboundSetTitlesAnimationPacket(0, 20, 5));
                        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(DuelRules.countdown(left))
                                .withStyle(left <= 0 ? ChatFormatting.RED : ChatFormatting.GOLD, ChatFormatting.BOLD)));
                        p.serverLevel().playSound(null, p.blockPosition(), left <= 0 ? SoundEvents.RAID_HORN.value() : SoundEvents.NOTE_BLOCK_HAT.value(),
                                SoundSource.PLAYERS, left <= 0 ? 0.6f : 1f, 1f);
                    }
                    if (left <= 0) f.live = true;
                }
            } else if (t >= (DuelRules.COUNTDOWN_SECONDS + DuelRules.TIME_LIMIT_SECONDS) * 20L) {
                end(s, f, null, End.DRAW);
                continue;
            }
            if (f.fair != null)
                for (UUID id : List.of(f.a, f.b)) {
                    ServerPlayer p = s.getPlayerList().getPlayer(id);
                    if (p != null) FairDuel.capMana(p, f.fair);
                }
            if (t % 10 != 0) continue;
            for (UUID id : List.of(f.a, f.b)) {
                ServerPlayer p = s.getPlayerList().getPlayer(id);
                if (p == null || !Land.dim(p.level()).equals(f.dim)
                        || p.position().distanceTo(f.centre) > DuelRules.ARENA_RADIUS) {
                    end(s, f, f.other(id), End.FORFEIT);
                    break;
                }
            }
        }
    }

    public static void quit(ServerPlayer p) {
        OUT.remove(p.getUUID());
        Fight f = FIGHTS.get(p.getUUID());
        if (f != null) end(p.server, f, f.other(p.getUUID()), End.FORFEIT);
    }

    /** Server start: stakes left from a crash mid-duel go back to their owners. */
    public static void started(MinecraftServer s) {
        for (var e : LandData.get(s).takeEscrow().entrySet())
            Jewels.pay(s, e.getKey(), e.getValue(), "FairyCraft: duel stake returned after a restart");
    }

    /** Server stop: every duel is a draw and stakes go back. */
    public static void stopping(MinecraftServer s) {
        AFTER.clear();
        for (Fight f : new ArrayList<>(new java.util.LinkedHashSet<>(FIGHTS.values()))) end(s, f, null, End.DRAW);
        reset();
    }

    public static void reset() {
        OUT.clear();
        FIGHTS.clear();
        AFTER.clear();
        COOLDOWN.clear();
    }

    public static void commands(CommandDispatcher<CommandSourceStack> d) {
        d.register(tree("duel"));
    }

    static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> tree(String root) {
        return Commands.literal(root)
                .then(Commands.literal("accept")
                        .executes(c -> accept(c.getSource().getPlayerOrException(), null))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> accept(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("decline")
                        .executes(c -> decline(c.getSource().getPlayerOrException(), null))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> decline(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("cancel").executes(c -> cancel(c.getSource().getPlayerOrException())))
                .then(Commands.literal("stats")
                        .executes(c -> stats(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> stats(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("fair").then(target(true)))
                .then(target(false));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, ?> target(boolean fair) {
        return Commands.argument("player", EntityArgument.player())
                        .executes(c -> challenge(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"), 0, fair))
                        .then(Commands.argument("wager", LongArgumentType.longArg(1, DuelRules.MAX_WAGER))
                                .executes(c -> challenge(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "player"),
                                        LongArgumentType.getLong(c, "wager"), fair)));
    }
}
