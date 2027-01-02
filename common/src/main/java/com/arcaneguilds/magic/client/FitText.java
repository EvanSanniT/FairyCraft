package com.arcaneguilds.magic.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Lines that fit their place without losing words. */
final class FitText {
    private FitText() {}

    /** Draws a line a little smaller when it is too long, and only then cuts it with an ellipsis. */
    static void line(GuiGraphics g, Font font, String text, int x, int y, int room, int colour) {
        int wide = font.width(text);
        float k = wide <= room ? 1 : Math.max(.75f, room / (float) wide);
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1 - k), 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, MenuLayout.fit(text, (int) Math.ceil(room / k), font::width), 0, 0, colour, false);
        g.pose().popPose();
    }
}
