package com.arcaneguilds.law;

import com.arcaneguilds.bounty.BountyData;
import com.arcaneguilds.core.command.ModCommands;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandRules.ZoneType;
import com.arcaneguilds.land.Parties;
import com.arcaneguilds.law.LawRules.Crime;
import com.arcaneguilds.quest.QuestFoes;
import com.arcaneguilds.quest.QuestWorld;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The law of Fiore (Evan, Dec 25 2026): crimes put a bounty on a mage's head, more each time; good deeds make a name for
 * them and their guild. Duels, PvP zones, fighting back and bringing down the wanted are never crimes. The bounty goes when
 * the {@link Hunters Rune Knights} or another player bring the mage down, or when they pay; whoever can't pay goes into debt,
 * and every Jewel they earn goes to the Council until that is settled.
 */
public final class Law {
    private Law() {}

    private static final int RED = 0xE0503C;

    private record Pair(UUID by, UUID on) {}

    /** When somebody last hit somebody, when that last happened without a reason, and when it last counted as a crime. */
    private static final Map<Pair, Long> HIT = new HashMap<>(), UNPROVOKED = new HashMap<>(), COUNTED = new HashMap<>();
    /** Who struck at townspeople, and when. */
    private static final Map<UUID, Long> TOWN = new HashMap<>();

    public static void init() {
        EntityEvent.LIVING_HURT.register((victim, source, amount) -> {
            if (!Hunters.allowed(victim, source)) return EventResult.interruptFalse();
            hurt(victim, source, amount);
            return EventResult.pass();
        });
        TickEvent.SERVER_POST.register(server -> {
            Hunters.tick(server);
            if (server.getTickCount() % 100 == 0) {
                for (var p : server.getPlayerList().getPlayers()) settle(p);
                CouncilSeats.tick(server);
                long now = server.getTickCount();
                for (var m : java.util.List.of(HIT, UNPROVOKED, COUNTED)) m.values().removeIf(t -> now - t > LawRules.DEFENCE);
                TOWN.values().removeIf(t -> now - t > LawRules.DEFENCE);
            }
        });
        PlayerEvent.PLAYER_JOIN.register(p -> {
            Dark.check(p);
            var f = file(p);
            if (f.debt > 0) p.sendSystemMessage(red("You owe the Magic Council " + Jewels.amount(f.debt) + ". What you earn goes there first."));
            if (f.stars() > 0) p.sendSystemMessage(red("You are wanted: " + LawRules.label(f.stars()) + " (" + Jewels.amount(f.bounty) + "). /reputation shows what to do about it."));
        });
        PlayerEvent.PLAYER_QUIT.register(Hunters::quit);
        LifecycleEvent.SERVER_STOPPED.register(s -> {
            Hunters.reset();
            CouncilSeats.forget();
            for (var m : java.util.List.of(HIT, UNPROVOKED, COUNTED)) m.clear();
            TOWN.clear();
        });
        CommandRegistrationEvent.EVENT.register((d, context, selection) -> {
            LawCommands.register(d);
            Dark.commands(d);
        });
    }

    // ---- files ----

    public static LawData.File file(ServerPlayer p) {
        var f = LawData.get(p.server).file(p.getUUID());
        f.name = p.getGameProfile().getName();
        return f;
    }

    public static int stars(ServerPlayer p) {
        return file(p).stars();
    }

    static MutableComponent red(String s) {
        return Component.literal(s).withStyle(st -> st.withColor(RED));
    }

    /** Shows everybody a changed name: stars, the Guild Master's title. */
    static void changed(ServerPlayer p) {
        PlayerStore.INSTANCE.refreshName(p);
        ModNetwork.broadcastRank(p, false);
        LawPage.refresh(p);
    }

    // ---- good deeds ----

    /** Something good a mage did: it counts for them and their guild. */
    public static void good(ServerPlayer p, String deed, int points) {
        if (points <= 0) return;
        var data = LawData.get(p.server);
        var f = file(p);
        var was = LawRules.name(f.reputation);
        data.deed(f, deed, points, System.currentTimeMillis());
        var is = LawRules.name(f.reputation);
        if (is != was) p.sendSystemMessage(Component.literal("Word gets around: people now call you " + is.title + ".").withStyle(ChatFormatting.GOLD));
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g != null && !g.dark) guild(p.server, g, points);                // nobody fears a dark guild for its good deeds
    }

    /** Changes a guild's reputation, and tells its members when it rises to a new rank. */
    public static void guild(MinecraftServer server, GuildData.Guild g, int points) {
        if (g == null || points == 0) return;
        var was = LawRules.guildRank(g.standing());
        GuildData.get(server).addReputation(g, points);
        var is = LawRules.guildRank(g.standing());
        if (is.ordinal() <= was.ordinal()) return;
        for (UUID id : g.members) {
            var m = server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            m.sendSystemMessage(Component.literal(g.name + " is now a " + is.title(g.dark) + ": " + is.perks() + ".").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            m.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, .8f, 1);
        }
    }

    // ---- crimes ----

    /** Puts a crime on somebody's record and its price on their head. */
    public static void crime(ServerPlayer p, Crime c, String whom) {
        var data = LawData.get(p.server);
        var f = file(p);
        long now = System.currentTimeMillis();
        int before = f.stars();
        long price = data.crime(f, c, now);
        data.deed(f, c.title, LawRules.shame(c), now);
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g != null) guild(p.server, g, (g.dark ? -1 : 1) * LawRules.shame(c) / 2);
        int after = f.stars();
        Council.leave(p, true);
        p.sendSystemMessage(red("Crime: " + c.what + (whom.isEmpty() ? "" : " (" + whom + ")") + ". Bounty +" + Jewels.amount(price) + ", now "
                + Jewels.amount(f.bounty) + (after > 0 ? " " + LawRules.label(after) : "") + "."));
        p.playNotifySound(SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, .8f, .7f);
        if (after > before) {
            if (before == 0) p.sendSystemMessage(red("Rune Knights will come for you outside the city. /reputation shows how to get rid of a bounty.").withStyle(ChatFormatting.BOLD));
            if (after >= 3) p.server.getPlayerList().broadcastSystemMessage(red("[Magic Council] " + p.getGameProfile().getName() + " is wanted "
                    + LawRules.label(after) + ". Whoever brings them down collects " + Jewels.amount(f.bounty) + "."), false);
        }
        changed(p);
    }

    private static boolean since(Map<Pair, Long> of, UUID by, UUID on, long now, int ticks) {
        Long t = of.get(new Pair(by, on));
        return t != null && now - t <= ticks;
    }

    /** Whether {@code v}, or anybody at {@code a}'s side, was hit first: then hitting back is no crime. */
    private static boolean defending(ServerPlayer a, ServerPlayer v, long now) {
        if (since(HIT, v.getUUID(), a.getUUID(), now, LawRules.DEFENCE)) return true;
        var guilds = GuildData.get(a.server);
        for (var m : a.server.getPlayerList().getPlayers())
            if (m != a && m != v && (Parties.same(a, m) || guilds.sameGuild(a.getUUID(), m.getUUID()))
                    && since(UNPROVOKED, v.getUUID(), m.getUUID(), now, LawRules.DEFENCE)) return true;
        return false;
    }

    /** Whether the law has nothing to say about {@code a} fighting {@code v} here. */
    static boolean lawful(ServerPlayer a, ServerPlayer v) {
        return a == v || a.isCreative() || v.isCreative() || Duels.inDuel(a) || Duels.inDuel(v) || Land.zoneType(v) == ZoneType.PVP
                || file(v).bounty > 0 || Dark.fair(a, v) || com.arcaneguilds.guild.Wars.enemies(a, v) || com.arcaneguilds.bounty.Bounties.due(a, v) >= LawRules.HIRED;
    }

    private static void hurt(LivingEntity victim, DamageSource source, float amount) {
        if (!(victim instanceof ServerPlayer v) || source == null || amount <= 0) return;
        var a = QuestFoes.player(source.getEntity());
        if (a == null || a == v || !Land.pvp(a, v)) return;
        long now = v.server.getTickCount();
        var pair = new Pair(a.getUUID(), v.getUUID());
        boolean again = since(HIT, a.getUUID(), v.getUUID(), now, LawRules.DEFENCE);
        boolean fair = lawful(a, v) || defending(a, v, now);
        HIT.put(pair, now);
        if (fair) return;
        UNPROVOKED.put(pair, now);
        if (!again) {                                                        // a stray spell is no crime yet
            a.displayClientMessage(red("Careful: attacking somebody who isn't fighting is a crime."), true);
            return;
        }
        if (since(COUNTED, a.getUUID(), v.getUUID(), now, LawRules.BLOW)) return;
        COUNTED.put(pair, now);
        crime(a, Crime.ASSAULT, v.getGameProfile().getName());
    }

    /** Somebody struck at one of the townspeople: the first blow is a warning, the next a crime. */
    public static void townsfolk(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        long now = p.server.getTickCount();
        Long last = TOWN.get(p.getUUID());
        if (last == null || now - last > 200) {
            if (last == null || now - last > 10) p.displayClientMessage(red("Leave them alone! Do that again and it is a crime."), true);
            TOWN.put(p.getUUID(), now);
        } else if (now - last > 10) {                                        // not the same swing
            TOWN.put(p.getUUID(), now - 200);
            crime(p, Crime.TOWNSFOLK, "");
        }
    }

    // ---- deaths ----

    /** Hooked to LIVING_DEATH: an arrest, a bounty earned, or a murder. */
    public static void died(LivingEntity victim, DamageSource source) {
        if (victim instanceof RuneKnight k) {
            Hunters.beaten(k);
            return;
        }
        if (!(victim instanceof ServerPlayer v)) return;
        if (source != null && source.getEntity() instanceof RuneKnight k && v.getUUID().equals(k.quarry())) {
            arrested(v);
            return;
        }
        var a = source == null ? null : QuestFoes.player(source.getEntity());
        if (a == null && v.getKillCredit() instanceof ServerPlayer p) a = p;
        if (a == null || a == v) return;
        if (file(v).bounty > 0) {
            if (!GuildData.get(v.server).sameGuild(a.getUUID(), v.getUUID()) && !Parties.same(a, v)) brought(a, v);
            return;
        }
        long now = v.server.getTickCount();
        boolean officer = Council.member(v), provoked = !since(UNPROVOKED, a.getUUID(), v.getUUID(), now, LawRules.DEFENCE) || since(HIT, v.getUUID(), a.getUUID(), now, LawRules.DEFENCE);
        if (lawful(a, v) || provoked && !(officer && stars(a) > 0)) return;       // the wanted may not defend themselves against the Council
        var magic = PlayerStore.INSTANCE.magic(v);
        crime(a, officer ? Crime.OFFICER : magic.prestige() == 0 && magic.level() < LawRules.NEW_LEVEL ? Crime.NEWCOMER : Crime.KILLING, v.getGameProfile().getName());
    }

    /** The Rune Knights brought somebody in: a fine, and some peace. The bounty stays until a player collects it or it is paid. */
    static void arrested(ServerPlayer p) {
        var f = file(p);
        long fine = LawRules.fine(f.bounty);
        Hunters.mislead(p, LawRules.RELEASED);
        long paid = collect(p, fine, "FairyCraft: the Magic Council's fine");
        p.sendSystemMessage(red("The Rune Knights brought you in. Fine: " + Jewels.amount(fine) + (paid < fine ? "; you had " + Jewels.amount(paid)
                + ", so you owe the Council " + Jewels.amount(f.debt) : "") + ". They leave you alone for " + LawRules.RELEASED / 1200 + " minutes, but the bounty of " + Jewels.amount(f.bounty) + " stays: whoever brings you down collects it. /reputation"));
    }

    /** One player brought another down: the bounty goes from the one to the other, and what isn't there now follows as it is earned. */
    private static void brought(ServerPlayer hunter, ServerPlayer p) {
        var f = file(p);
        long bounty = f.bounty;
        clear(p);
        long paid = collect(p, bounty, "FairyCraft: your bounty");
        if (paid < bounty) f.owed.merge(hunter.getUUID(), bounty - paid, Long::sum);
        Jewels.pay(hunter, paid, "FairyCraft: bounty on " + p.getGameProfile().getName());
        hunter.sendSystemMessage(Component.literal("Bounty collected: " + Jewels.amount(paid) + (paid < bounty ? ". " + p.getGameProfile().getName() + " owes you the other "
                + Jewels.amount(bounty - paid) + " and pays as they earn" : "") + ".").withStyle(ChatFormatting.GREEN));
        long now = System.currentTimeMillis();
        f.caught.values().removeIf(at -> now - at >= LawRules.DAY);
        if (f.caught.putIfAbsent(hunter.getUUID(), now) == null) {           // two friends can't make each other's names by taking turns
            good(hunter, "Brought down an outlaw", 10 + 5 * LawRules.stars(bounty));
            Council.trust(hunter, CouncilRules.arrest(LawRules.stars(bounty)), p.getGameProfile().getName() + " is behind bars.");
        } else hunter.sendSystemMessage(Component.literal("You brought them in today already, so it does nothing for your name.").withStyle(ChatFormatting.GRAY));
        p.sendSystemMessage(red(hunter.getGameProfile().getName() + " brought you down. The bounty cost you " + Jewels.amount(paid)
                + (paid < bounty ? "; you owe them the other " + Jewels.amount(bounty - paid) : "") + ". Nobody is after you now."));
        p.server.getPlayerList().broadcastSystemMessage(red("[Magic Council] " + hunter.getGameProfile().getName() + " brought down " + p.getGameProfile().getName()
                + " " + LawRules.label(LawRules.stars(bounty)) + " and collected the bounty of " + Jewels.amount(bounty) + "."), false);
    }

    /** Pays the whole bounty; what is wrong, or null when it is done. */
    static Component payOff(ServerPlayer p) {
        var f = file(p);
        if (f.bounty <= 0) return Component.literal("There is no bounty on you.");
        if (QuestWorld.fiore() && !QuestWorld.calm(p.serverLevel(), p.blockPosition())) return Component.literal("Bounties are paid in the city, where everybody starts.");
        if (Jewels.balance(p) < f.bounty || !Jewels.charge(p, f.bounty, "FairyCraft: your bounty"))
            return Component.literal("Your bounty is " + Jewels.amount(f.bounty) + "; you have " + Jewels.amount(Jewels.balance(p)) + ".");
        p.sendSystemMessage(Component.literal("You paid the Council " + Jewels.amount(f.bounty) + ". Nobody is after you now.").withStyle(ChatFormatting.GREEN));
        clear(p);
        return null;
    }

    /** Takes the bounty off somebody and calls the knights back. */
    static void clear(ServerPlayer p) {
        var f = file(p);
        f.bounty = 0;
        LawData.get(p.server).setDirty();
        Hunters.callOff(p.getUUID());
        changed(p);
    }

    // ---- debts ----

    /** Takes what the player has of an amount; the rest is debt. Returns what was there. */
    static long collect(ServerPlayer p, long amount, String why) {
        long paid = Math.min(amount, Math.max(0, Jewels.balance(p)));
        if (paid > 0 && !Jewels.charge(p, paid, why)) paid = 0;
        if (paid < amount) {
            file(p).debt += amount - paid;
            LawData.get(p.server).setDirty();
        }
        ModNetwork.sync(p);
        return paid;
    }

    /** Whoever is in debt pays with whatever they earn. */
    public static void settle(ServerPlayer p) {
        var f = file(p);
        if (f.debt <= 0) return;
        long part = Math.min(f.debt, Jewels.balance(p));
        if (part <= 0 || !Jewels.charge(p, part, "FairyCraft: debt to the Magic Council")) return;
        f.debt -= part;
        long left = part;
        for (var e : java.util.List.copyOf(f.owed.entrySet())) {                // whoever brought them down comes before the Council
            long share = Math.min(left, e.getValue());
            if (share <= 0) break;
            Jewels.pay(p.server, e.getKey(), share, "FairyCraft: bounty on " + p.getGameProfile().getName());
            left -= share;
            if (share < e.getValue()) f.owed.put(e.getKey(), e.getValue() - share);
            else f.owed.remove(e.getKey());
        }
        LawData.get(p.server).setDirty();
        ModNetwork.sync(p);
        p.sendSystemMessage(f.debt > 0 ? red("The Magic Council took " + Jewels.amount(part) + ". You still owe " + Jewels.amount(f.debt) + ".")
                : Component.literal("The Magic Council took " + Jewels.amount(part) + ". Your debt is settled.").withStyle(ChatFormatting.GREEN));
    }

    // ---- names ----

    /** "Guild Master" before a name, scales for an officer of the Council, and the stars of the wanted behind it. */
    public static Component dress(Component name, boolean master, int council, int stars) {
        if (!master && stars <= 0 && council < 0) return name;
        var out = Component.empty();
        if (council >= 0) out.append(Council.blue(master ? "⚖ " : "⚖ " + CouncilSeats.word(council) + " "));
        if (master) out.append(Component.literal("Guild Master ").withStyle(s -> s.withColor(0xF0C04A)));
        out.append(name);
        if (stars > 0) out.append(Component.literal(" " + "★".repeat(Math.min(5, stars))).withStyle(s -> s.withColor(RED)));
        return out;
    }

    /** The same with the month's duel Champion in gold and bold in front. */
    public static Component dress(Component name, boolean master, int council, int stars, boolean champion) {
        var out = dress(name, master, council, stars);
        return champion ? Component.empty().append(com.arcaneguilds.land.DuelChampions.title()).append(" ").append(out) : out;
    }

    public static boolean master(ServerPlayer p) {
        var g = GuildData.get(p.server).of(p.getUUID());
        return g != null && g.leader.equals(p.getUUID());
    }

    /** Tells somebody who just became a Guild Master what comes with it. */
    public static void crowned(ServerPlayer p) {
        p.sendSystemMessage(Component.literal("You are a Guild Master now. The Guild Master's Coat, Crown and golden aura are on your My Look page, "
                + "and you and guildmates close to you deal " + Math.round((LawRules.MASTER_BOOST - 1) * 100) + "% more spell damage.")
                .withStyle(ChatFormatting.GOLD));
    }

    /** A Guild Master and the guildmates near them hit a little harder with magic. Never in a duel. */
    public static float masterBoost(ServerPlayer p) {
        if (p.server == null || com.arcaneguilds.land.Duels.inDuel(p)) return 1;
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g == null) return 1;
        var master = g.leader.equals(p.getUUID()) ? p : p.server.getPlayerList().getPlayer(g.leader);
        boolean near = master != null && master.isAlive() && !master.isSpectator() && master.level() == p.level()
                && master.distanceToSqr(p) <= LawRules.MASTER_REACH * LawRules.MASTER_REACH;
        return near ? LawRules.MASTER_BOOST : 1;
    }

    static MutableComponent guildTag(GuildData.Guild g) {
        return ModCommands.tag(g);
    }
}
