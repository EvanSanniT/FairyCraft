package com.arcaneguilds.bounty;

import net.minecraft.server.MinecraftServer;

import java.lang.reflect.Method;
import java.util.UUID;

/**
 * Jewel Economy's bank, reached by reflection so FairyCraft needs no compile-time dependency on it. Bounties move money
 * only between banks, so they work for offline players too.
 */
public final class JewelBank {
    private JewelBank() {}

    public static final String MOD_ID = "jeweleconomy";

    /** GameTests run without Jewel Economy: they can stand in a plain map for the bank. Null in play. */
    private static java.util.Map<UUID, Long> testBank;

    /** Uses {@code ledger} as everyone's bank (GameTests), or the real one again with null. */
    public static void useTestBank(java.util.Map<UUID, Long> ledger) {
        testBank = ledger;
    }

    private static boolean looked;
    private static Method getM, takeM, giveM;
    private static Object bank;

    private static synchronized boolean ready() {
        if (!looked) {
            looked = true;
            try {
                if (dev.architectury.platform.Platform.isModLoaded(MOD_ID)) {
                    ClassLoader cl = JewelBank.class.getClassLoader();
                    Class<?> eco = Class.forName("dev.jeweleconomy.economy.Economy", true, cl);
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    Class<? extends Enum> where = (Class<? extends Enum>) Class.forName("dev.jeweleconomy.economy.Economy$Where", true, cl);
                    bank = Enum.valueOf(where, "BANK");
                    getM = eco.getMethod("get", MinecraftServer.class, UUID.class, where);
                    takeM = eco.getMethod("take", MinecraftServer.class, UUID.class, where, long.class, String.class);
                    giveM = eco.getMethod("give", MinecraftServer.class, UUID.class, where, long.class, String.class);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                com.mojang.logging.LogUtils.getLogger().warn("Jewel Economy is installed but its bank API wasn't found; bounties are off", e);
                getM = null;
            }
        }
        return getM != null;
    }

    /** True when Jewel Economy's bank is there to pay bounties from. */
    public static boolean available() {
        return testBank != null || ready();
    }

    public static long balance(MinecraftServer server, UUID id) {
        if (testBank != null) return testBank.getOrDefault(id, 0L);
        if (!ready()) return 0;
        try {
            return (long) getM.invoke(null, server, id, bank);
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /** Takes {@code amount} from the bank if it is all there. False, and nothing taken, if not. */
    public static boolean take(MinecraftServer server, UUID id, long amount, String reason) {
        if (amount <= 0) return false;
        if (testBank != null) {
            long has = testBank.getOrDefault(id, 0L);
            if (has < amount) return false;
            testBank.put(id, has - amount);
            return true;
        }
        return ready() && balance(server, id) >= amount && call(takeM, server, id, amount, reason);
    }

    /** Pays {@code amount} into the bank. */
    public static boolean give(MinecraftServer server, UUID id, long amount, String reason) {
        if (amount <= 0) return false;
        if (testBank != null) {
            testBank.merge(id, amount, Long::sum);
            return true;
        }
        return ready() && call(giveM, server, id, amount, reason);
    }

    private static boolean call(Method m, MinecraftServer server, UUID id, long amount, String reason) {
        try {
            return (boolean) m.invoke(null, server, id, bank, amount, reason);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
