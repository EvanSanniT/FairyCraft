package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.Stat;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

public final class ClientPayloads {
    record TrackedRank(boolean chosen, int level, MageRank rank, int prestige, long popUntil) {}
    record DummyDps(int entityId, double dps, float lastHit, long expiresAt) {}

    static CompoundTag state = new CompoundTag();
    static long syncedAt;
    static boolean open;
    private static long sequence;
    private static final Map<Integer, TrackedRank> RANKS = new HashMap<>();
    private static DummyDps dummyDps;
    private static long ownRankPopUntil;
    private static MageRank ownRankPopRank = MageRank.D;

    static void intent(String action, String school) {
        dev.architectury.networking.NetworkManager.sendToServer(
                new ModNetwork.Intent(action, school, state.getInt("revision"), ++sequence));
    }

    public static void sync(CompoundTag t) {
        var mc = Minecraft.getInstance();
        state = t;
        syncedAt = mc.level == null ? 0 : mc.level.getGameTime();
        if (t.getBoolean("open")) open = true;
        if (mc.screen instanceof MagicChoiceScreen screen)
            screen.ack(t.getBoolean("enrollment_reply"));
    }

    public static void effect(CompoundTag t) {
        String phase = t.getString("phase");
        if (phase.equals("rank_sync")) {
            receiveRankSync(t);
            return;
        }
        if (phase.equals("dummy_dps")) {
            receiveDummyDps(t);
            return;
        }
        LedgerEffects.receive(t);
    }

    private static void receiveRankSync(CompoundTag t) {
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        int id = t.getInt("owner");
        boolean chosen = t.getBoolean("chosen");
        if (!chosen) {
            RANKS.remove(id);
            return;
        }
        int lv = Math.max(1, t.getInt("level"));
        MageRank[] vals = MageRank.values();
        int ord = Math.clamp(t.getInt("rank"), 0, vals.length - 1);
        MageRank rank = vals[ord];
        int prestige = Math.max(0, t.getInt("prestige"));
        boolean pop = t.getBoolean("pop");
        long popUntil = pop ? now + 100L : 0L;
        TrackedRank prev = RANKS.get(id);
        if (!pop && prev != null && prev.popUntil > now) popUntil = prev.popUntil;
        RANKS.put(id, new TrackedRank(true, lv, rank, prestige, popUntil));
        if (pop && mc.player != null && mc.player.getId() == id) markOwnRankPop(now + 100L, rank);
    }

    private static void receiveDummyDps(CompoundTag t) {
        var mc = Minecraft.getInstance();
        long now = mc.level == null ? 0 : mc.level.getGameTime();
        dummyDps = new DummyDps(t.getInt("owner"), t.getDouble("dps"), t.getFloat("last_hit"), now + 120L);
    }

    static void markOwnRankPop(long until, MageRank rank) {
        ownRankPopUntil = until;
        ownRankPopRank = rank;
    }

    static long ownRankPopUntil() {
        return ownRankPopUntil;
    }

    static MageRank ownRankPopRank() {
        return ownRankPopRank;
    }

    static TrackedRank trackedRank(int entityId) {
        return RANKS.get(entityId);
    }

    static DummyDps dummyDps(long now) {
        return dummyDps != null && now <= dummyDps.expiresAt ? dummyDps : null;
    }

    static void setBenchRank(int entityId, int level, MageRank rank, int prestige, long popUntil) {
        if (rank == null) RANKS.remove(entityId);
        else RANKS.put(entityId, new TrackedRank(true, level, rank, prestige, popUntil));
    }

    static void clearBenchRanks() {
        RANKS.clear();
        dummyDps = null;
        ownRankPopUntil = 0;
    }

    public static boolean isLocalPlayer(Player player) {
        return player != null && Minecraft.getInstance().player == player;
    }

    public static int syncedStat(Stat stat) {
        if (stat == null || state == null) return 0;
        if (!state.contains("stats", CompoundTag.TAG_COMPOUND)) return 0;
        return Math.max(0, state.getCompound("stats").getInt(stat.id));
    }

    public static void catalog(CompoundTag t) {
        com.arcaneguilds.magic.MagicKits.setClientCatalog(com.arcaneguilds.magic.kit.KitCatalogNbt.read(t));
        com.arcaneguilds.magic.MagicKits.setClientPower(com.arcaneguilds.magic.kit.KitCatalogNbt.readPower(t));
        com.arcaneguilds.magic.MagicKits.setClientProgression(com.arcaneguilds.magic.kit.KitCatalogNbt.readProgression(t));
        com.arcaneguilds.magic.MagicKits.setClientStats(com.arcaneguilds.magic.kit.KitCatalogNbt.readStats(t));
    }

    static void clear() {
        state = new CompoundTag();
        open = false;
        sequence = 0;
        clearBenchRanks();
        LedgerEffects.clear();
        com.arcaneguilds.magic.MagicKits.setClientCatalog(null);
        com.arcaneguilds.magic.MagicKits.setClientPower(null);
        com.arcaneguilds.magic.MagicKits.setClientProgression(null);
        com.arcaneguilds.magic.MagicKits.setClientStats(null);
    }
}
