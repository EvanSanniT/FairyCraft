package com.arcaneguilds.law;

import com.arcaneguilds.bounty.BountyData;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.guild.GuildData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** What the Reputation page shows: a mage's own name and record, their guild's, the top guilds and the most wanted. */
public final class LawPage {
    private LawPage() {}

    public static final String PHASE = "reputation";
    static final int LIST = 8;

    /** Opens the page for a player. */
    public static void open(ServerPlayer p) {
        send(p, true);
    }

    /** Sends a change to a player's open page. */
    static void refresh(ServerPlayer p) {
        send(p, false);
    }

    private static void send(ServerPlayer p, boolean open) {
        var t = page(p);
        t.putString("phase", PHASE);
        t.putBoolean("open", open);
        ModNetwork.sendEffect(p, t);
    }

    /** What a player on the page asked for. */
    public static void act(ServerPlayer p, String what) {
        switch (what) {
            case "open" -> open(p);
            case "pay" -> {
                var no = Law.payOff(p);
                if (no != null) p.sendSystemMessage(no.copy().withStyle(net.minecraft.ChatFormatting.RED));
                refresh(p);
            }
            default -> {}
        }
    }

    static CompoundTag page(ServerPlayer p) {
        var out = new CompoundTag();
        var f = Law.file(p);
        long now = System.currentTimeMillis();
        out.putString("name", f.name);
        out.putInt("reputation", f.reputation);
        out.putString("council", Council.standing(p));
        out.putLong("bounty", f.bounty);
        out.putLong("fine", LawRules.fine(f.bounty));
        out.putLong("placed", BountyData.get(p.server).total(p.getUUID()));
        out.putLong("debt", f.debt);
        var deeds = new ListTag();
        for (var d : f.deeds()) {
            var t = new CompoundTag();
            t.putString("text", d.text());
            t.putInt("points", d.points());
            t.putLong("ago", Math.max(0, now - d.at()) / 60_000);
            deeds.add(t);
        }
        out.put("deeds", deeds);
        var g = GuildData.get(p.server).of(p.getUUID());
        if (g != null) out.put("guild", guild(p.server, g));
        var guilds = new ListTag();
        for (var x : topGuilds(p.server)) guilds.add(guild(p.server, x));
        out.put("guilds", guilds);
        var wanted = new ListTag();
        for (var w : mostWanted(p.server, LIST)) {
            var t = new CompoundTag();
            t.putString("name", w.name);
            t.putLong("bounty", w.law + w.placed);
            t.putInt("stars", LawRules.stars(w.law));
            wanted.add(t);
        }
        out.put("wanted", wanted);
        return out;
    }

    private static CompoundTag guild(MinecraftServer server, GuildData.Guild g) {
        var t = new CompoundTag();
        t.putString("name", g.name);
        t.putInt("reputation", g.standing());
        t.putBoolean("dark", g.dark);
        t.putInt("members", g.members.size());
        t.putInt("colour", g.color.getColor() == null ? 0xFFFFFF : g.color.getColor());
        t.putString("master", LawData.get(server).file(g.leader).name);
        return t;
    }

    static List<GuildData.Guild> topGuilds(MinecraftServer server) {
        return GuildData.get(server).all().stream().sorted(Comparator.comparingInt((GuildData.Guild g) -> -g.standing()).thenComparing(g -> g.name)).limit(LIST).toList();
    }

    /** Somebody with a price on their head: the law's, and what players put up. */
    public record Wanted(UUID id, String name, long law, long placed) {}

    public static List<Wanted> mostWanted(MinecraftServer server, int most) {
        var law = LawData.get(server);
        var placed = BountyData.get(server);
        var ids = new java.util.LinkedHashSet<UUID>();
        for (var f : law.wanted()) ids.add(f.id);
        ids.addAll(placed.wanted());
        return ids.stream().map(id -> {
            var f = law.file(id);
            return new Wanted(id, f.name.isEmpty() ? placed.name(id) : f.name, f.bounty, placed.total(id));
        }).sorted(Comparator.comparingLong((Wanted w) -> -w.law - w.placed).thenComparing(Wanted::name)).limit(most).toList();
    }
}
