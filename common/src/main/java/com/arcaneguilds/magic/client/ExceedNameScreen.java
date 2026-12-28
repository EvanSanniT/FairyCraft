package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.cosmetic.ExceedLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Where a player names their Exceed or their pet. */
final class ExceedNameScreen extends Screen {
    private static final int W = 220, H = 92;
    private final Screen back;
    private final String own, given;
    private final java.util.function.Consumer<String> save;
    private EditBox box;
    private int x, y;

    ExceedNameScreen(Screen back, String own) {
        this(back, Component.literal("Name your Exstallian"), own, ExceedClient.own().name(), name -> ClientPayloads.intent("exceed_look", "name=" + name));
    }

    /** {@code own}: what it is called without a name. {@code given}: the name it has now, or "". */
    ExceedNameScreen(Screen back, Component title, String own, String given, java.util.function.Consumer<String> save) {
        super(title);
        this.back = back;
        this.own = own;
        this.given = given;
        this.save = save;
    }

    @Override
    protected void init() {
        x = (width - W) / 2;
        y = (height - H) / 2;
        String before = box == null ? given : box.getValue();
        box = new EditBox(font, x + 12, y + 26, W - 24, 18, title);
        box.setMaxLength(ExceedLook.MAX_NAME);
        box.setHint(Component.literal(own));
        box.setValue(before);
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(new PlayerMenuScreen.ParchmentButton(x + W - 72, y + H - 24, 60, 18, "Cancel", false, this::onClose));
        addRenderableWidget(new PlayerMenuScreen.ParchmentButton(x + W - 138, y + H - 24, 62, 18, "Save", true, this::save));
    }

    private void save() {
        String name = box.getValue().strip();
        if (!name.isEmpty() && ExceedLook.cleanName(name).isEmpty()) return;
        save.accept(name);
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        return super.keyPressed(key, scan, mods);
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
        renderTransparentBackground(g);
        g.fill(x, y, x + W, y + H, PlayerMenuScreen.FRAME);
        g.fill(x + 1, y + 1, x + W - 1, y + H - 1, PlayerMenuScreen.SHEET);
        g.drawString(font, title, x + 12, y + 10, PlayerMenuScreen.INK, false);
        g.drawString(font, MenuLayout.fit("Everyone near you can read it.", W - 24, font::width), x + 12, y + 50, PlayerMenuScreen.MUTED, false);
        for (var child : children()) if (child instanceof Renderable r) r.render(g, mx, my, partial);
    }
}
