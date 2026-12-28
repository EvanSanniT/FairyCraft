package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.cosmetic.GuildMark;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import java.util.ArrayDeque;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Where a guild's leader picks an emblem or draws the mark all members wear (Evan, Dec 24). Left button draws, right button erases. */
final class GuildMarkScreen extends Screen {
    private static final int N = GuildMark.SIZE, UNDO = 60;

    private final Screen back;
    private final boolean[] cells;
    private final ArrayDeque<boolean[]> undo = new ArrayDeque<>();
    private String art;
    private boolean mirror = true;
    private int x, y, w, h, cell, gridX, gridY, sideX;
    /** The button being held over the grid, or -1, and the last cell it touched. */
    private int held = -1, lastX, lastY;
    private boolean turning;
    private float turn = LookTab.facing(WardrobeClient.picks().markSpot());

    GuildMarkScreen(Screen back) {
        super(Component.literal("Our guild's mark"));
        this.back = back;
        art = WardrobeClient.picks().markArt();
        String emblem = GuildMark.emblem(art);
        cells = emblem == null ? GuildMark.decode(art) : GuildMarkArt.cells(emblem);
    }

    @Override
    protected void init() {
        var f = MenuLayout.frame(width, height);
        x = f.x();
        y = f.y();
        w = f.w();
        h = f.h();
        cell = Math.max(3, Math.min((h - 58) / N, (w - 176) / N));
        gridX = x + 12;
        gridY = y + 28;
        sideX = gridX + cell * N + 10;
        int bx = sideX, by = gridY, bw = 58;
        button(bx, by, bw, mirror ? "\u2714 Mirror" : "Mirror", mirror, () -> {
            mirror = !mirror;
            rebuildWidgets();
        });
        button(bx, by + 18, bw, "Undo", false, this::undo);
        button(bx, by + 36, bw, "Clear", false, () -> replace(new boolean[N * N]));
        addRenderableWidget(new PlayerMenuScreen.ParchmentButton(x + w - 70, y + h - 23, 60, 18, "Cancel", false, this::onClose));
        addRenderableWidget(new PlayerMenuScreen.ParchmentButton(x + w - 176, y + h - 23, 102, 18, "Save for the guild", true, this::save));
    }

    private void button(int bx, int by, int bw, String label, boolean on, Runnable action) {
        addRenderableWidget(new PlayerMenuScreen.ParchmentButton(bx, by, bw, 15, label, on, action));
    }

    private void save() {
        ClientPayloads.intent("mark_draw", art);
        onClose();
    }

    private void remember() {
        undo.push(cells.clone());
        if (undo.size() > UNDO) undo.removeLast();
    }

    private void replace(boolean[] with) {
        if (Arrays.equals(with, cells)) return;
        remember();
        System.arraycopy(with, 0, cells, 0, cells.length);
        art = GuildMark.encode(cells);
    }

    /** Wears an emblem as it is; the first stroke on it makes it a drawing. */
    private void pick(String emblem) {
        replace(GuildMarkArt.cells(emblem));
        art = "@" + emblem;
    }

    /** The emblem under the mouse, or null. They stand three in a row under the buttons. */
    private String emblemAt(double mx, double my) {
        int col = Math.floorDiv((int) mx - sideX, 20), row = Math.floorDiv((int) my - gridY - 57, 20), i = row * 3 + col;
        return col < 0 || col > 2 || row < 0 || i >= GuildMark.EMBLEMS.size() ? null : GuildMark.EMBLEMS.get(i);
    }

    private void undo() {
        if (undo.isEmpty()) return;
        System.arraycopy(undo.pop(), 0, cells, 0, cells.length);
        art = GuildMark.encode(cells);
    }

    private void set(int cx, int cy, boolean ink) {
        if (cx < 0 || cy < 0 || cx >= N || cy >= N) return;
        cells[cy * N + cx] = ink;
        if (mirror) cells[cy * N + N - 1 - cx] = ink;
    }

    /** Every cell between the last one and this one, so a quick stroke has no gaps. */
    private void stroke(int cx, int cy) {
        int steps = Math.max(Math.abs(cx - lastX), Math.abs(cy - lastY));
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : i / (double) steps;
            set((int) Math.round(lastX + (cx - lastX) * t), (int) Math.round(lastY + (cy - lastY) * t),
                    held == GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        lastX = cx;
        lastY = cy;
        art = GuildMark.encode(cells);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int cx = Math.floorDiv((int) mx - gridX, cell), cy = Math.floorDiv((int) my - gridY, cell);
        if (button <= 1 && cx >= 0 && cy >= 0 && cx < N && cy < N) {
            remember();
            held = button;
            lastX = cx;
            lastY = cy;
            stroke(cx, cy);
            return true;
        }
        String emblem = emblemAt(mx, my);
        if (button == 0 && emblem != null) {
            pick(emblem);
            return true;
        }
        if (super.mouseClicked(mx, my, button)) return true;
        turning = button == 0 && mx > sideX + 62;
        return turning;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (held >= 0) {
            stroke(Math.floorDiv((int) mx - gridX, cell), Math.floorDiv((int) my - gridY, cell));
            return true;
        }
        if (turning) {
            turn += (float) dx * 1.6f;
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        held = -1;
        turning = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_Z && hasControlDown()) {
            undo();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.blit(com.arcaneguilds.core.ArcaneGuilds.id("textures/gui/magnolia.png"), x, y, w, h, 0, 0, 480, 256, 480, 256);
        g.drawString(font, MenuLayout.fit("Guild mark · " + WardrobeClient.guild(), w - 24, font::width), x + 12, y + 9, 0xffffe3ac, true);
        var picks = WardrobeClient.picks();
        int ink = 0xFF000000 | Wardrobe.resolveMarkColour(picks);
        boolean pale = LookTab.pale(ink);
        int size = cell * N;
        String emblem = GuildMark.emblem(art);
        g.fill(gridX - 1, gridY - 1, gridX + size + 1, gridY + size + 1, PlayerMenuScreen.FRAME);
        for (int i = 0; i < cells.length; i++) {
            int cx = gridX + i % N * cell, cy = gridY + i / N * cell;
            g.fill(cx, cy, cx + cell, cy + cell, cells[i] && emblem == null ? ink : (i % N / 4 + i / N / 4) % 2 == 0 ? pale ? 0xff6b5038 : 0xfff4e4c2 : pale ? 0xff614732 : 0xffecd8b0);
        }
        g.fill(gridX + size / 2, gridY, gridX + size / 2 + 1, gridY + size, 0x40603a20);
        if (emblem != null) LookTab.icon(g, GuildMarkArt.of(art).texture(), gridX, gridY, size, size, ink);
        int hx = Math.floorDiv(mx - gridX, cell), hy = Math.floorDiv(my - gridY, cell);
        if (hx >= 0 && hy >= 0 && hx < N && hy < N)
            g.renderOutline(gridX + hx * cell, gridY + hy * cell, cell, cell, pale ? 0xfffff4dc : 0xff2a1d15);

        for (int i = 0; i < GuildMark.EMBLEMS.size(); i++) {
            String e = GuildMark.EMBLEMS.get(i);
            int ex = sideX + i % 3 * 20, ey = gridY + 57 + i / 3 * 20;
            boolean on = art.equals("@" + e), over = e.equals(emblemAt(mx, my));
            g.fill(ex, ey, ex + 18, ey + 18, on ? 0xff7a1f1f : PlayerMenuScreen.FRAME);
            g.fill(ex + 1, ey + 1, ex + 17, ey + 17, pale ? on || over ? 0xff8a6a4a : 0xff614732 : on || over ? 0xffffe9b8 : PlayerMenuScreen.SHEET);
            LookTab.icon(g, GuildMarkArt.of("@" + e).texture(), ex + 1, ey + 1, 16, 16, ink);
        }

        // The mark on your own body, where you wear it.
        int px0 = sideX + 64, px1 = x + w - 12, py1 = y + h - 32;
        if (px1 - px0 > 40) {
            g.fill(px0, gridY, px1, py1, PlayerMenuScreen.FRAME);
            g.fill(px0 + 1, gridY + 1, px1 - 1, py1 - 1, PlayerMenuScreen.SHEET);
            var look = new Wardrobe.Look(picks.markSpot(), "crest_guild", picks.markColour(), "", "", "", "aura_default",
                    "tint_natural", picks.guildColourArgb(), GuildMark.clean(art), picks.markSize(), picks.markDx(), picks.markDy(), picks.style());
            LookTab.character(g, px0 + 1, gridY + 1, px1 - 1, py1 - 1, turn, look);
        }
        g.drawString(font, MenuLayout.fit("Pick an emblem or draw: left button draws, right erases.", w - 200, font::width), x + 12, y + h - 25,
                PlayerMenuScreen.INK, false);
        for (var child : children()) if (child instanceof Renderable r) r.render(g, mx, my, partial);
    }
}
