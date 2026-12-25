package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.gear.GearSlots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.Slot;

/**
 * The panel on the right of the survival inventory that holds the two gear columns (Evan, Dec 20): FairyCraft armour
 * on the left, cosmetics on the right, lined up with the vanilla armour slots.
 */
public final class GearPanel {
    private GearPanel() {}

    static final int X0 = GearSlots.COLUMN_X - 6, Y0 = 2, X1 = GearSlots.COLUMN_X + 36 + 4, Y1 = GearSlots.COLUMN_Y + 72 + 6, B0 = Y1 + 2, B1 = B0 + 16;

    public static void draw(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        button(g, left, top, mouseX, mouseY);
        int x0 = left + X0, y0 = top + Y0, x1 = left + X1, y1 = top + Y1;
        g.fill(x0, y0, x1, y1, 0xFF000000);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFFC6C6C6);
        g.fill(x0 + 1, y0 + 1, x1 - 2, y0 + 2, 0xFFFFFFFF);
        g.fill(x0 + 1, y0 + 1, x0 + 2, y1 - 2, 0xFFFFFFFF);
        g.fill(x0 + 2, y1 - 2, x1 - 1, y1 - 1, 0xFF555555);
        g.fill(x1 - 2, y0 + 2, x1 - 1, y1 - 1, 0xFF555555);
        for (int i = 0; i < GearSlots.SIZE; i++) {
            int sx = left + GearSlots.COLUMN_X + (i / GearSlots.COSMETIC) * 18 - 1;
            int sy = top + GearSlots.COLUMN_Y + (i % GearSlots.COSMETIC) * 18 - 1;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            g.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
            g.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
            g.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
            g.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            // A thin rune-blue edge marks the FairyCraft armour column, gold marks cosmetics.
            int mark = i < GearSlots.COSMETIC ? 0xFF4A8BD6 : 0xFFE0B040;
            g.fill(sx + 1, sy + 16, sx + 17, sy + 17, mark);
        }
    }

    public static boolean inside(double mouseX, double mouseY, int left, int top) {
        return mouseX >= left + X0 && mouseX < left + X1 && mouseY >= top + Y0 && mouseY < top + B1;
    }

    /** The My Look button under the slots. */
    private static boolean overButton(double mouseX, double mouseY, int left, int top) {
        return mouseX >= left + X0 && mouseX < left + X1 && mouseY >= top + B0 && mouseY < top + B1;
    }

    /** Opens the My Look page if its button was clicked. */
    public static boolean clicked(double mouseX, double mouseY, int button, int left, int top) {
        if (button != 0 || !overButton(mouseX, mouseY, left, top)) return false;
        var mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
        mc.setScreen(PlayerMenuScreen.openLook(mc.screen));
        return true;
    }

    private static void button(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        int x0 = left + X0, x1 = left + X1, y0 = top + B0, y1 = top + B1;
        var font = Minecraft.getInstance().font;
        g.fill(x0, y0, x1, y1, overButton(mouseX, mouseY, left, top) ? 0xFFFFFFFF : 0xFF000000);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, 0xFF6B5BA8);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 2, 0xFF9A8CD6);
        g.fill(x0 + 1, y1 - 2, x1 - 1, y1 - 1, 0xFF463A78);
        String text = Component.translatable("gear.arcaneguilds.my_look").getString();
        g.drawCenteredString(font, text, (x0 + x1) / 2, y0 + 4, 0xFFFFFFFF);
    }

    /** Names an empty gear slot on hover, so players can tell the two columns apart. */
    public static void tooltip(GuiGraphics g, Font font, Slot hovered, int mouseX, int mouseY) {
        if (!(hovered instanceof GearSlots.GearSlot slot) || slot.hasItem()) return;
        g.renderTooltip(font, Component.translatable(slot.cosmetic()
                ? "gear.arcaneguilds.cosmetic_slot" : "gear.arcaneguilds.armour_slot"), mouseX, mouseY);
    }
}
