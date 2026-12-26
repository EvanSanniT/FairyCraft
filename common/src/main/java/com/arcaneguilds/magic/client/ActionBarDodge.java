package com.arcaneguilds.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * The message above the hotbar (trial, parkour and tutorial progress) sits in the middle, where the lower chat lines
 * reach it at the usual window and GUI sizes, and the two were drawn over each other. While chat lines show there, the
 * message moves right until it clears them, or above them where there is no room. The loaders' Gui mixins call this.
 */
public final class ActionBarDodge {
    private ActionBarDodge() {}

    /** Implemented by the chat (a mixin on each loader): the lines on screen now, new or not yet faded. */
    public interface ChatLines {
        int fairycraft$showing(int guiTick);
    }

    /** Chat's bottom edge, the message's centre line, and half its height with some air, all up from the screen's bottom. */
    static final int CHAT_BOTTOM = 40, TEXT = 68, HALF = 7;
    static final int GAP = 6;

    /**
     * How far to move the message, right (x) and down (y), in GUI pixels.
     *
     * @param chatRight  the chat's right edge
     * @param chatHeight how high its lines reach above {@link #CHAT_BOTTOM}; 0 with none showing
     */
    static int[] shift(int guiWidth, int textWidth, int chatRight, int chatHeight) {
        if (chatHeight <= TEXT - CHAT_BOTTOM - HALF) return new int[] {0, 0};
        int left = (guiWidth - textWidth) / 2, need = chatRight + GAP - left;
        if (need <= 0) return new int[] {0, 0};
        if (left + need + textWidth <= guiWidth - GAP) return new int[] {need, 0};
        return new int[] {0, -(CHAT_BOTTOM + chatHeight + HALF - TEXT)};
    }

    /** The shift for {@code text} now. */
    public static int[] shift(Component text) {
        var mc = Minecraft.getInstance();
        if (text == null || mc.options.hideGui || !(mc.gui.getChat() instanceof ChatLines lines)) return new int[] {0, 0};
        var chat = mc.gui.getChat();
        int showing = Math.min(lines.fairycraft$showing(mc.gui.getGuiTicks()), chat.getLinesPerPage());
        double line = 9 * (1 + mc.options.chatLineSpacing().get()) * chat.getScale();
        return shift(mc.getWindow().getGuiScaledWidth(), mc.font.width(text), chat.getWidth() + 12, (int) Math.ceil(showing * line));
    }
}
