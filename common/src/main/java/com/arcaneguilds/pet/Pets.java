package com.arcaneguilds.pet;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.land.Duels;
import com.arcaneguilds.land.Land;
import com.arcaneguilds.land.LandData;
import com.arcaneguilds.land.LandRules.ZoneType;
import com.mojang.logging.LogUtils;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Pets: who has them, which one is out, and when it is hidden. The server only says "this player's cat is out"; every
 * game walks and draws it by itself (PetFx), so a pet is no entity and can't be hit, block anything or set off a plate.
 */
public final class Pets {
    private Pets() {}

    /** The phase of the message that plays a pet's trick. */
    public static final String TRICK = "pet_trick";
    /** Pets keep out of PvP zones this close to their owner, in blocks. */
    private static final int BORDER = 24;
    /** A fight is over this many ticks after the last blow. */
    private static final int FIGHT_TICKS = 100;

    private static final class Live {
        final PetRules.Hiding hiding = new PetRules.Hiding();
        CompoundTag shown = new CompoundTag();
        long trick = Long.MIN_VALUE / 2;
    }

    private static final Map<UUID, Live> LIVE = new HashMap<>();

    public static void init() {
        TickEvent.SERVER_POST.register(s -> s.getPlayerList().getPlayers().forEach(Pets::tick));
        dev.architectury.event.events.common.PlayerEvent.PLAYER_QUIT.register(p -> LIVE.remove(p.getUUID()));
        LifecycleEvent.SERVER_STOPPED.register(s -> LIVE.clear());
    }

    private static void tick(ServerPlayer p) {
        var live = LIVE.computeIfAbsent(p.getUUID(), id -> new Live());
        var now = look(p, live);
        if (now.equals(live.shown)) return;
        live.shown = now;
        ModNetwork.broadcastRank(p, false);
    }

    private static CompoundTag look(ServerPlayer p, Live live) {
        var t = new CompoundTag();
        var mine = PetData.get(p.server).of(p.getUUID());
        // asked every tick, even with no pet out: calling one the moment after a duel must not get round the wait
        boolean hidden = live.hiding.hidden(Duels.inDuel(p) || Land.zoneType(p) == ZoneType.PVP, p.server.getTickCount());
        if (mine.out.isEmpty() || !mine.owned.contains(mine.out) || PetKind.of(mine.out) == null) return t;
        if (hidden || p.isSpectator() || p.isInvisible() || p.isDeadOrDying()) return t;
        t.putString("pet", mine.out);
        t.putString("name", mine.names.getOrDefault(mine.out, ""));
        if (fighting(p)) t.putBoolean("fight", true);
        var zones = new ListTag();
        String dim = p.level().dimension().location().toString();
        for (var z : LandData.get(p.server).zones()) {
            if (z.type() != ZoneType.PVP || !z.box().dim().equals(dim)) continue;
            var b = z.box();
            if (p.getX() < b.minX() - BORDER || p.getX() > b.maxX() + 1 + BORDER || p.getZ() < b.minZ() - BORDER || p.getZ() > b.maxZ() + 1 + BORDER) continue;
            zones.add(new net.minecraft.nbt.IntArrayTag(new int[]{b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ()}));
        }
        if (!zones.isEmpty()) t.put("keep_out", zones);
        return t;
    }

    static boolean fighting(ServerPlayer p) {
        return p.getLastHurtMob() != null && p.tickCount - p.getLastHurtMobTimestamp() < FIGHT_TICKS
                || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < FIGHT_TICKS;
    }

    /** What everybody near may see: empty while the pet is away or hidden. */
    public static CompoundTag shown(ServerPlayer p) {
        var live = LIVE.get(p.getUUID());
        return live == null ? new CompoundTag() : live.shown.copy();
    }

    /** What the My Look page needs. */
    public static void writeState(ServerPlayer p, CompoundTag out) {
        var mine = PetData.get(p.server).of(p.getUUID());
        var t = new CompoundTag();
        var owned = new ListTag();
        for (String id : mine.owned) owned.add(StringTag.valueOf(id));
        t.put("owned", owned);
        t.putString("out", mine.out);
        t.putString("name", mine.names.getOrDefault(mine.out, ""));
        EggOffers.write(p, t);
        out.put("pets", t);
    }

    public static boolean owns(MinecraftServer server, UUID who, PetKind kind) {
        return PetData.get(server).of(who).owned.contains(kind.id());
    }

    /** Gives a pet, also to somebody who is offline. False if they had it already. */
    public static boolean give(MinecraftServer server, UUID who, PetKind kind) {
        if (owns(server, who, kind)) return false;
        PetData.get(server).edit(who).owned.add(kind.id());
        changed(server, who);
        return true;
    }

    public static boolean take(MinecraftServer server, UUID who, PetKind kind) {
        if (!owns(server, who, kind)) return false;
        var mine = PetData.get(server).edit(who);
        mine.owned.remove(kind.id());
        if (mine.out.equals(kind.id())) mine.out = "";
        changed(server, who);
        return true;
    }

    /** Calls this pet, or puts it away with null. False if they don't have it. */
    public static boolean call(ServerPlayer p, PetKind kind) {
        if (kind != null && !owns(p.server, p.getUUID(), kind)) return false;
        PetData.get(p.server).edit(p.getUUID()).out = kind == null ? "" : kind.id();
        changed(p.server, p.getUUID());
        return true;
    }

    /** Names the pet that is out; "" takes the name away. False, with the reason in chat, when that isn't possible. */
    public static boolean name(ServerPlayer p, String raw) {
        var mine = PetData.get(p.server).of(p.getUUID());
        var kind = PetKind.of(mine.out);
        String name = PetRules.cleanName(raw), why = null;
        if (kind == null) why = "none_out";
        else if (mine.noNames && !name.isEmpty()) why = "names_off";
        else if (name.isEmpty() && !raw.isBlank()) why = "bad_name";
        else if (!name.isEmpty() && com.arcaneguilds.moderation.Moderation.mute(p.server, p.getUUID()) != null) why = "muted";
        if (why != null) {
            p.sendSystemMessage(Component.translatable("pet.arcaneguilds.cmd." + why));
            return false;
        }
        var names = PetData.get(p.server).edit(p.getUUID()).names;
        if (name.isEmpty()) names.remove(kind.id());
        else names.put(kind.id(), name);
        LogUtils.getLogger().info("{} named their {} \"{}\"", p.getScoreboardName(), kind.title, name);
        changed(p.server, p.getUUID());
        return true;
    }

    /** Staff take away every pet name this player wrote, and with {@code block} also stop new ones. */
    static void clearNames(MinecraftServer server, UUID who, boolean block) {
        var mine = PetData.get(server).edit(who);
        mine.names.clear();
        mine.noNames |= block;
        changed(server, who);
    }

    private static void changed(MinecraftServer server, UUID who) {
        var p = server.getPlayerList().getPlayer(who);
        if (p == null) return;
        tick(p);
        ModNetwork.sync(p);
    }

    /** From the My Look page and the game: {@code out|cat}, {@code away}, {@code name|Biscuit} or {@code trick|<owner's entity id>}. */
    public static void act(ServerPlayer p, String wish) {
        var w = wish.split("\\|", 2);
        String what = w.length > 1 ? w[1] : "";
        switch (w[0]) {
            case "out" -> {
                var kind = PetKind.of(what);
                if (kind != null) call(p, kind);
            }
            case "eggs" -> EggOffers.act(p, what);
            case "away" -> call(p, null);
            case "name" -> name(p, what);
            case "trick" -> {
                try {
                    if (p.level().getEntity(Integer.parseInt(what)) instanceof ServerPlayer owner) trick(p, owner);
                } catch (NumberFormatException ignored) {}
            }
            default -> {}
        }
    }

    /** {@code asker} asked {@code owner}'s pet for its trick. */
    public static boolean trick(ServerPlayer asker, ServerPlayer owner) {
        var live = LIVE.get(owner.getUUID());
        long now = owner.server.getTickCount();
        if (live == null || !live.shown.contains("pet") || asker.distanceToSqr(owner) > 24 * 24 || now - live.trick < PetRules.TRICK_WAIT) return false;
        live.trick = now;
        var t = new CompoundTag();
        t.putString("phase", TRICK);
        t.putInt("owner", owner.getId());
        for (var viewer : owner.serverLevel().players()) if (viewer.distanceToSqr(owner) < 64 * 64) ModNetwork.sendEffect(viewer, t.copy());
        return true;
    }
}
