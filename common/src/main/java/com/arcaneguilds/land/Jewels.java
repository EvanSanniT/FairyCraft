package com.arcaneguilds.land;

import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.platform.PlayerStore;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Jewels for land, duels and bets. With Jewel Economy installed (the server's currency) money comes from and goes
 * to its accounts: payments take from the bank first, then the purse; winnings and refunds go to the bank. Without
 * it, FairyCraft's own Jewel wallet is used, which only works for players who are online; money owed to someone
 * offline waits in {@link LandData} until they log in.
 *
 * <p>Jewel Economy is reached by reflection so the common code needs no compile-time dependency on it.
 */
public final class Jewels {
    private Jewels() {}

    public static final String MOD_ID = "jeweleconomy";

    private static boolean looked;
    private static Method getM, takeM, giveM;
    private static Object bankW, purseW;

    private static synchronized boolean economy() {
        if (!looked) {
            looked = true;
            try {
                if (dev.architectury.platform.Platform.isModLoaded(MOD_ID)) {
                    Class<?> eco = Class.forName("dev.jeweleconomy.economy.Economy", true, Jewels.class.getClassLoader());
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    Class<? extends Enum> where = (Class<? extends Enum>) Class.forName("dev.jeweleconomy.economy.Economy$Where",
                            true, Jewels.class.getClassLoader());
                    bankW = Enum.valueOf(where, "BANK");
                    purseW = Enum.valueOf(where, "PURSE");
                    getM = eco.getMethod("get", MinecraftServer.class, UUID.class, where);
                    takeM = eco.getMethod("take", MinecraftServer.class, UUID.class, where, long.class, String.class);
                    giveM = eco.getMethod("give", MinecraftServer.class, UUID.class, where, long.class, String.class);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Jewel Economy is installed but its money API wasn't found; using FairyCraft's Jewel wallet", e);
                getM = null;
            }
        }
        return getM != null;
    }

    /** True when Jewel Economy holds the server's money. */
    public static boolean usingJewelEconomy() {
        return economy();
    }

    private static long get(MinecraftServer server, UUID id, Object where) {
        try {
            return (long) getM.invoke(null, server, id, where);
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    private static boolean call(Method m, MinecraftServer server, UUID id, Object where, long amount, String reason) {
        try {
            return (boolean) m.invoke(null, server, id, where, amount, reason);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    /** What a player can spend: bank plus purse, or their FairyCraft wallet (0 if offline and no Jewel Economy). */
    public static long balance(MinecraftServer server, UUID id) {
        if (economy()) return get(server, id, bankW) + get(server, id, purseW);
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        return p == null ? 0 : PlayerStore.INSTANCE.magic(p).jewel();
    }

    /** Takes {@code amount} if the player has it all (bank first, then purse). False, and nothing taken, if not. */
    public static boolean charge(MinecraftServer server, UUID id, long amount, String reason) {
        if (amount <= 0) return amount == 0;
        if (economy()) {
            long bank = get(server, id, bankW), purse = get(server, id, purseW);
            if (bank + purse < amount) return false;
            long fromBank = Math.min(bank, amount);
            if (fromBank > 0 && !call(takeM, server, id, bankW, fromBank, reason)) return false;
            long rest = amount - fromBank;
            if (rest > 0 && !call(takeM, server, id, purseW, rest, reason)) {
                if (fromBank > 0) call(giveM, server, id, bankW, fromBank, reason + " (undone)");
                return false;
            }
            return true;
        }
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p == null) return false;
        var magic = PlayerStore.INSTANCE.magic(p);
        if (!magic.spendJewel(amount)) return false;
        PlayerStore.INSTANCE.setMagic(p, magic);
        ModNetwork.sync(p);
        return true;
    }

    /** Pays {@code amount} to a player's bank (or wallet). Money for someone offline without Jewel Economy waits. */
    public static void pay(MinecraftServer server, UUID id, long amount, String reason) {
        if (amount <= 0) return;
        if (economy()) {
            if (call(giveM, server, id, bankW, amount, reason)) return;
        } else {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) {
                var magic = PlayerStore.INSTANCE.magic(p);
                long left = amount;
                while (left > 0) {                       // the wallet is an int
                    int part = (int) Math.min(Integer.MAX_VALUE - (long) magic.jewel(), left);
                    if (part <= 0) break;
                    magic.earnJewel(part);
                    left -= part;
                }
                PlayerStore.INSTANCE.setMagic(p, magic);
                ModNetwork.sync(p);
                if (left <= 0) return;
                amount = left;
            }
        }
        LandData.get(server).owe(id, amount);
    }

    /** Pays out anything owed to a player who just logged in. */
    public static void login(ServerPlayer p) {
        long owed = LandData.get(p.server).takeOwed(p.getUUID());
        if (owed > 0) {
            pay(p.server, p.getUUID(), owed, "FairyCraft: owed while offline");
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("You were paid " + LandRules.jewels(owed)
                    + " that came in while you were away.").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }
}
