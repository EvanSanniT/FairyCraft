package com.arcaneguilds.magic.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Keeps the game's own messages from filling the chat. One that says the same as a message of the last half minute takes
 * that one's place, with how often it came: "(×3)". So does one that only moves a count on ("3 of 8"). What players write
 * is left alone, and so is the answer to a command. The log file still has every line. The loaders' ChatQuietMixin calls this.
 */
public final class QuietChat {
    private QuietChat() {}

    private static final QuietLog LOG = new QuietLog();

    /** The line to show instead of {@code line}; the one it replaces is gone from {@code all} (newest first). */
    public static Component add(ChatComponent chat, List<GuiMessage> all, Component line, GuiMessageTag tag) {
        if (tag == null || !"System".equals(tag.logTag())) return line;
        var mc = Minecraft.getInstance();
        int now = mc.gui.getGuiTicks();
        // With the chat open somebody may be reading back: nothing moves under them.
        var old = mc.screen instanceof ChatScreen ? null : LOG.repeated(line.getString(), now);
        Component show = line;
        int count = 1;
        if (old != null && all.removeIf(m -> m.content() == old.shown())) {
            count = old.text().equals(line.getString()) ? old.count() + 1 : 1;
            if (count > 1) show = Component.empty().append(line).append(Component.literal(" (×" + count + ")").withStyle(ChatFormatting.GRAY));
            chat.rescaleChat();
        }
        LOG.add(line.getString(), show, count, now);
        return show;
    }

    /** Something was typed: a command's answer is shown in full, as often as it is asked for. */
    public static void typed(String text) {
        if (text.startsWith("/")) LOG.asked(Minecraft.getInstance().gui.getGuiTicks());
    }
}
