package com.arcaneguilds.law.client;

import com.arcaneguilds.law.Law;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Who is wanted and who leads a guild, as this player sees it: over the heads and on the screen. */
public final class LawClient {
    private LawClient() {}

    private record Sign(boolean master, int council, int stars, boolean champion) {}

    private static final Map<Integer, Sign> SIGNS = new HashMap<>();
    /** Loaders that remember a player's name forget it here. */
    public static Consumer<Player> forgetName = p -> {};
    private static long changed;

    /** A rank_sync packet. */
    public static void receive(CompoundTag t) {
        var mc = Minecraft.getInstance();
        int id = t.getInt("owner");
        var is = new Sign(t.getBoolean("guild_master"), t.contains("council") ? t.getInt("council") : -1, t.getInt("stars"), t.getBoolean("champion"));
        var was = SIGNS.put(id, is);
        if (is.equals(was) || mc.level == null) return;
        if (mc.player != null && mc.player.getId() == id && was != null && is.stars != was.stars) changed = mc.level.getGameTime();
        if (mc.level.getEntity(id) instanceof Player p) forgetName.accept(p);
    }

    public static void clear() {
        SIGNS.clear();
    }

    /** The name over a player's head. */
    public static Component name(Player p, Component name) {
        var s = SIGNS.get(p.getId());
        return s == null || name == null ? name : Law.dress(name, s.master, s.council, s.stars, s.champion);
    }

    /** The wanted stars at the top right, under the effects. */
    public static void hud(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        var s = SIGNS.get(mc.player.getId());
        if (s == null || s.stars <= 0) return;
        boolean blink = mc.level.getGameTime() - changed < 60 && mc.level.getGameTime() / 5 % 2 == 0;
        int x = g.guiWidth() - 6 - 5 * 11, y = mc.player.getActiveEffects().isEmpty() ? 6 : 56;
        g.fill(x - 5, y - 4, g.guiWidth() - 3, y + 21, 0x90180c0c);
        g.drawString(mc.font, "WANTED", x + (55 - mc.font.width("WANTED")) / 2, y - 1, 0xffe8b0a0, false);
        for (int i = 0; i < 5; i++) star(g, x + i * 11, y + 9, i < s.stars && !blink ? 0xffffc832 : 0xff5a4038);
    }

    private static final int[][] STAR = {{4, 5}, {4, 5}, {3, 6}, {0, 9}, {1, 8}, {2, 7}, {2, 7}};

    /** A small five-pointed star, 9 pixels wide. */
    static void star(GuiGraphics g, int x, int y, int colour) {
        for (int row = 0; row < STAR.length; row++) g.fill(x + STAR[row][0], y + row, x + STAR[row][1], y + row + 1, colour);
        g.fill(x + 1, y + 7, x + 4, y + 8, colour);
        g.fill(x + 5, y + 7, x + 8, y + 8, colour);
        g.fill(x + 1, y + 8, x + 2, y + 9, colour);
        g.fill(x + 7, y + 8, x + 8, y + 9, colour);
    }
}
