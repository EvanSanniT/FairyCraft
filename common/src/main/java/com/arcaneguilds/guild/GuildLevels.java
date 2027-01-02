package com.arcaneguilds.guild;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * What Guild XP is good for (Evan, Jan 2 2027; before, it was only counted). Members earn it with magic jobs, quests and
 * weekly goals, and it is never lost. Each level makes quests teach a little more, every second one lets the guild hold
 * more land, and weekly goals pay more. Nothing here makes anybody stronger in a fight.
 */
public final class GuildLevels {
    private GuildLevels() {}

    public static final int MAX = 20;
    /** Guild XP for a member's quest. */
    public static final long QUEST = 10;
    private static final int STEP = 150;

    /** All the Guild XP a level takes: 0, 300, 900, 1,800, ... */
    public static long from(int level) {
        long n = Math.clamp(level, 1, MAX) - 1;
        return STEP * n * (n + 1);
    }

    public static int level(long xp) {
        int l = 1;
        while (l < MAX && xp >= from(l + 1)) l++;
        return l;
    }

    /** How much more XP quests other than the story give, on top of what the guild's name adds. */
    public static int xpPercent(long xp) {
        return level(xp) / 2;
    }

    /** Chunks it may hold beyond its members and its name. */
    public static int land(long xp) {
        return level(xp) / 2;
    }

    /** How much more weekly goals pay, in percent. */
    public static int goalPercent(long xp) {
        return 5 * (level(xp) - 1);
    }

    public static String perks(long xp) {
        int l = level(xp);
        if (l == 1) return "nothing yet";
        return "+" + xpPercent(xp) + "% XP from quests, +" + land(xp) + (land(xp) == 1 ? " chunk" : " chunks") + " of land, +" + goalPercent(xp) + "% from weekly goals";
    }

    public static String line(GuildData.Guild g) {
        int l = level(g.guildXp);
        return "Guild level " + l + (l == MAX ? " (the highest)" : String.format(java.util.Locale.ROOT, " (%,d of %,d Guild XP)", g.guildXp, from(l + 1))) + ": " + perks(g.guildXp);
    }

    /** A guild learned something; its members hear of a new level. */
    public static void earn(MinecraftServer server, GuildData.Guild g, long xp) {
        if (g == null || xp <= 0) return;
        int before = level(g.guildXp);
        GuildData.get(server).addGuildXp(g, xp);
        int now = level(g.guildXp);
        if (now <= before) return;
        for (var id : g.members) {
            var m = server.getPlayerList().getPlayer(id);
            if (m == null) continue;
            m.sendSystemMessage(Component.literal(g.name + " is now a level " + now + " guild! ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(perks(g.guildXp)).withStyle(st -> st.withBold(false).withColor(ChatFormatting.YELLOW))));
            m.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, .8f);
        }
    }
}
