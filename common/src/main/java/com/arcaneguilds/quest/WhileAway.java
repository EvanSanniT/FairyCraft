package com.arcaneguilds.quest;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.UnisonRaids;
import com.arcaneguilds.magic.progress.Progression;
import dev.architectury.event.events.common.PlayerEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a player earned but wasn't there to get: a share of an event they fought in, of a friend's quest they helped
 * with, or the Mana of a Unison Raid that broke off. It waits, saved with the world, and arrives when they log in.
 */
public final class WhileAway extends SavedData {
    private static final Factory<WhileAway> FACTORY = new Factory<>(WhileAway::new, WhileAway::load, null);
    /** No more than this waits for one player; the oldest goes first. */
    static final int MOST = 60;

    /** {@code friendly}: it is help with a friend's quest, which pays for so many a day. {@code mana} is a Unison Raid's. */
    public record Due(String what, int jewel, long xp, boolean friendly, float mana) {}

    private final Map<UUID, List<Due>> due = new HashMap<>();

    private static WhileAway get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "arcaneguilds_while_away");
    }

    public static void init() {
        PlayerEvent.PLAYER_JOIN.register(WhileAway::arrive);
    }

    public static void keep(MinecraftServer server, UUID who, Due what) {
        var data = get(server);
        var list = data.due.computeIfAbsent(who, id -> new ArrayList<>());
        list.add(what);
        while (list.size() > MOST) list.removeFirst();
        data.setDirty();
    }

    /** Hands over everything that waited. */
    public static void arrive(ServerPlayer p) {
        var data = get(p.server);
        var list = data.due.remove(p.getUUID());
        if (list == null) return;
        data.setDirty();
        for (var d : list) {
            if (d.mana > 0) UnisonRaids.giveBack(p, d.mana);
            if (d.friendly && !FriendHelp.today(p)) continue;
            if (d.jewel <= 0 && d.xp <= 0) continue;
            int xp = Progression.addXp(p, d.xp);
            com.arcaneguilds.curse.Curses.earn(p, d.jewel, "FairyCraft: " + d.what);
            p.sendSystemMessage(Component.translatable("quest.arcaneguilds.while_away", d.what, Jewels.amount(d.jewel), xp).withStyle(ChatFormatting.GOLD));
        }
        PlayerStore.INSTANCE.setMagic(p, PlayerStore.INSTANCE.magic(p));
        com.arcaneguilds.core.network.ModNetwork.sync(p);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        var all = new ListTag();
        due.forEach((id, list) -> list.forEach(d -> {
            var t = new CompoundTag();
            t.putUUID("id", id);
            t.putString("what", d.what);
            t.putInt("jewel", d.jewel);
            t.putLong("xp", d.xp);
            t.putBoolean("friendly", d.friendly);
            t.putFloat("mana", d.mana);
            all.add(t);
        }));
        tag.put("due", all);
        return tag;
    }

    static WhileAway load(CompoundTag tag, HolderLookup.Provider lookup) {
        var out = new WhileAway();
        for (Tag x : tag.getList("due", Tag.TAG_COMPOUND)) {
            var t = (CompoundTag) x;
            if (t.hasUUID("id")) out.due.computeIfAbsent(t.getUUID("id"), id -> new ArrayList<>())
                    .add(new Due(t.getString("what"), t.getInt("jewel"), t.getLong("xp"), t.getBoolean("friendly"), t.getFloat("mana")));
        }
        return out;
    }
}
