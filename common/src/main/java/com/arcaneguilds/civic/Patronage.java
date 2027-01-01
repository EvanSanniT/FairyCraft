package com.arcaneguilds.civic;

import net.minecraft.nbt.CompoundTag;

/** Stored inside the guild's persistent compound so renames and leadership changes preserve funds. */
final class Patronage {
    static final long CAP = 100_000_000L, COST = 25_000L;
    private static final String KEY = "civic_v1";

    static long balance(CompoundTag guild) {
        return guild.getCompound(KEY).getLong("fund");
    }

    static boolean canDonate(long balance, long amount) {
        return amount > 0 && amount <= CAP && balance >= 0 && balance <= CAP - amount;
    }

    static void donate(CompoundTag guild, long amount) {
        if (!canDonate(balance(guild), amount)) throw new IllegalArgumentException();
        var t = guild.getCompound(KEY);
        t.putLong("fund", balance(guild) + amount);
        guild.put(KEY, t);
    }

    static int points(CompoundTag guild, long week, String region) {
        var t = guild.getCompound(KEY);
        return week == t.getLong("week") ? t.getCompound("sites").getInt(region) : 0;
    }

    static boolean sponsor(CompoundTag guild, long week, String region) {
        if (region.isBlank() || balance(guild) < COST || points(guild, week, region) >= 10) return false;
        var t = guild.getCompound(KEY);
        var sites = week == t.getLong("week") ? t.getCompound("sites") : new CompoundTag();
        sites.putInt(region, sites.getInt(region) + 1);
        t.put("sites", sites);
        t.putLong("week", week);
        t.putLong("fund", balance(guild) - COST);
        guild.put(KEY, t);
        return true;
    }
}
