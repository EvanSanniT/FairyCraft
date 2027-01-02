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

    /** GameTests run without Jewel Economy: they can stand in a plain map for its bank. Null in play. */
    private static java.util.Map<UUID, Long> testBank;

    /** Uses {@code ledger} as everyone's bank (GameTests), or the real money again with null. */
    public static void useTestBank(java.util.Map<UUID, Long> ledger) {
        testBank = ledger;
    }

    private static boolean looked;
    private static Method getM, takeM, giveM, billsM, takeBillsM;
    private static Object bankW, purseW;

    private static synchronized boolean economy() {
        if (testBank != null) return true;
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
                    Class<?> cash = Class.forName("dev.jeweleconomy.cash.Cash", true, Jewels.class.getClassLoader());
                    billsM = cash.getMethod("countBills", net.minecraft.world.entity.player.Inventory.class);
                    takeBillsM = cash.getMethod("takeAllBills", net.minecraft.world.entity.player.Inventory.class);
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

    /** "50,000 Jewel", for reward lines. */
    public static String amount(long n) {
        return String.format(java.util.Locale.ROOT, "%,d Jewel", n);
    }

    /** What the Jewel bills in a player's bag are worth. */
    public static long bills(ServerPlayer p) {
        if (!economy() || billsM == null) return 0;
        try {
            return (long) billsM.invoke(null, p.getInventory());
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /** Puts every bill a player carries into their purse. */
    public static void depositBills(ServerPlayer p, String reason) {
        if (bills(p) <= 0) return;
        try {
            long value = (long) takeBillsM.invoke(null, p.getInventory());
            call(giveM, p.server, p.getUUID(), purseW, value, "bills: " + reason);
        } catch (ReflectiveOperationException e) {
            com.mojang.logging.LogUtils.getLogger().warn("Couldn't pay in the bills of {}", p.getGameProfile().getName(), e);
        }
    }

    /** {@link #balance(MinecraftServer, UUID)} for a player who is here. */
    public static long balance(ServerPlayer p) {
        return economy() ? balance(p.server, p.getUUID()) : PlayerStore.INSTANCE.magic(p).jewel();
    }

    /** What a player can spend: bank plus purse, or their FairyCraft wallet (0 if offline and no Jewel Economy). */
    public static long balance(MinecraftServer server, UUID id) {
        if (testBank != null) return testBank.getOrDefault(id, 0L);
        if (economy()) return get(server, id, bankW) + get(server, id, purseW);
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        return p == null ? 0 : PlayerStore.INSTANCE.magic(p).jewel();
    }

    /** {@link #charge(MinecraftServer, UUID, long, String)} for a player who is here. */
    public static boolean charge(ServerPlayer p, long amount, String reason) {
        if (economy()) return charge(p.server, p.getUUID(), amount, reason);
        var magic = PlayerStore.INSTANCE.magic(p);
        if (!magic.spendJewel(amount)) return false;
        PlayerStore.INSTANCE.setMagic(p, magic);
        return true;
    }

    /** Takes {@code amount} if the player has it all (bank first, then purse). False, and nothing taken, if not. */
    public static boolean charge(MinecraftServer server, UUID id, long amount, String reason) {
        if (amount <= 0) return amount == 0;
        if (testBank != null) {
            if (balance(server, id) < amount) return false;
            testBank.merge(id, -amount, Long::sum);
            return true;
        }
        if (economy()) {
            long bank = get(server, id, bankW), purse = get(server, id, purseW);
            if (bank + purse < amount) return false;
            long fromBank = Math.min(bank, amount);
            if (fromBank > 0 && !call(takeM, server, id, bankW, fromBank, reason)) return false;
            long rest = amount - fromBank;
            if (rest > 0 && !call(takeM, server, id, purseW, rest, reason)) {
                if (fromBank > 0 && !call(giveM, server, id, bankW, fromBank, reason + " (undone)"))
                    LandData.get(server).owe(id, fromBank);          // nothing was bought, so this must not be lost: it is paid at the next login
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

    /** Pays a player who is here: into their Jewel Economy bank, or the FairyCraft wallet without that mod. */
    public static void pay(ServerPlayer p, long amount, String reason) {
        if (amount <= 0) return;
        if (economy()) pay(p.server, p.getUUID(), amount, reason);
        else {
            var magic = PlayerStore.INSTANCE.magic(p);
            magic.earnJewel((int) Math.min(Integer.MAX_VALUE, amount));
            PlayerStore.INSTANCE.setMagic(p, magic);
        }
        ModNetwork.sync(p);
    }

    /** Pays {@code amount} to a player's bank (or wallet). Money for someone offline without Jewel Economy waits. */
    public static void pay(MinecraftServer server, UUID id, long amount, String reason) {
        if (amount <= 0) return;
        if (testBank != null) {
            testBank.merge(id, amount, Long::sum);
            return;
        }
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

    /**
     * Quests, jobs and armour used FairyCraft's own wallet before they moved to Jewel Economy. Whatever is left in it
     * goes to the player's bank, one for one, so nobody loses Jewels they can no longer spend.
     */
    public static void moveWallet(ServerPlayer p) {
        if (!economy()) return;
        var magic = PlayerStore.INSTANCE.magic(p);
        int left = magic.jewel();
        if (left <= 0 || !magic.spendJewel(left)) return;
        PlayerStore.INSTANCE.setMagic(p, magic);
        pay(p.server, p.getUUID(), left, "FairyCraft: old mage wallet");
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Your old mage wallet (" + amount(left)
                + ") was moved to your bank.").withStyle(net.minecraft.ChatFormatting.GOLD));
    }

    /** Pays out anything owed to a player who just logged in. */
    public static void login(ServerPlayer p) {
        moveWallet(p);
        long owed = LandData.get(p.server).takeOwed(p.getUUID());
        if (owed > 0) {
            pay(p.server, p.getUUID(), owed, "FairyCraft: owed while offline");
            p.sendSystemMessage(net.minecraft.network.chat.Component.literal("You were paid " + LandRules.jewels(owed)
                    + " that came in while you were away.").withStyle(net.minecraft.ChatFormatting.GOLD));
        }
    }
}
