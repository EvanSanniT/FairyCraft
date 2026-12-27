package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.kit.MoveDef;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 4.5 spell wheel. Unbound by default; bind it under Controls and hold it at a Loadout Lacrima: every move you
 * know sits on a ring. Point at one
 * and let go to put it in the picked slot (if it was already in another slot, the two trade places). Evan (Dec 19):
 * the wheel only works where the loadout can change anyway, at a Loadout Lacrima, so it's a faster picker, nothing
 * more. The server checks that again ({@code loadout_set}).
 */
public final class SpellWheelScreen extends Screen {
    private final List<String> known;
    private final List<String> active;
    private final int slot;
    private int hovered = -1;

    private SpellWheelScreen(List<String> known, List<String> active, int slot) {
        super(Component.literal("Spell wheel"));
        this.known = known;
        this.active = active;
        this.slot = slot;
    }

    /** Opens the wheel, or says why it can't. */
    static void open(Minecraft mc, int slot) {
        CompoundTag loadout = ClientPayloads.state.getCompound("loadout");
        if (!loadout.getBoolean("can_swap")) {
            mc.player.displayClientMessage(Component.literal("The spell wheel works at a Loadout Lacrima."), true);
            return;
        }
        var known = strings(loadout, "known");
        if (known.isEmpty()) return;
        int slots = Math.clamp(loadout.getInt("slots"), 1, 4);
        mc.setScreen(new SpellWheelScreen(known, strings(loadout, "active"), Math.clamp(slot, 0, slots - 1)));
    }

    private static List<String> strings(CompoundTag t, String key) {
        var out = new ArrayList<String>();
        var l = t.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < l.size(); i++) out.add(l.getString(i));
        return out;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        // Let go of the wheel key to choose.
        var key = InputConstants.getKey(ClientEvents.WHEEL.saveString());
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputConstants.Type.KEYSYM && !InputConstants.isKeyDown(window, key.getValue())) choose();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        choose();
        return true;
    }

    private void choose() {
        if (hovered >= 0 && hovered < known.size()) {
            String pick = known.get(hovered);
            if (!pick.equals(slot < active.size() ? active.get(slot) : ""))
                ClientPayloads.intent("loadout_set", String.join(",", com.arcaneguilds.magic.LoadoutRules.place(active, slot, pick)));
        }
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        int cx = width / 2, cy = height / 2, n = known.size();
        int radius = Math.max(60, Math.min(width, height) / 3);
        double dx = mx - cx, dy = my - cy;
        hovered = -1;
        if (dx * dx + dy * dy > 20 * 20) {
            double a = Math.atan2(dy, dx) + Math.PI / 2;
            if (a < 0) a += Math.PI * 2;
            hovered = (int) Math.round(a / (Math.PI * 2 / n)) % n;
        }
        g.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xffe8d8a8);
        g.drawCenteredString(font, "Slot " + (slot + 1), cx, cy + 6, 0xffe8d8a8);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * radius), y = cy + (int) (Math.sin(a) * radius);
            MoveDef m = MagicKits.def(known.get(i));
            String name = m == null ? known.get(i) : Component.translatableWithFallback(m.translationKey(), m.title()).getString();
            boolean on = i == hovered, carried = active.contains(known.get(i));
            int w = font.width(name) + 8;
            g.fill(x - w / 2, y - 7, x + w / 2, y + 7, on ? 0xe0f0c060 : 0xc0201810);
            // no shadow under the dark letters of the move pointed at: it smears them
            g.drawString(font, name, x - font.width(name) / 2, y - 4, on ? 0xff201810 : carried ? 0xff9fd8ff : 0xffe8e8e8, !on);
        }
        g.drawCenteredString(font, "Point at a move and let go. Blue moves are already in a slot.", cx, height - 24, 0xffb8b2a6);
    }
}
