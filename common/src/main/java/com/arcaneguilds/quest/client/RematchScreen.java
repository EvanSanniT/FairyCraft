package com.arcaneguilds.quest.client;

import com.arcaneguilds.magic.client.ClientPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * Part 2B: boss rematch picker window opened when right-clicking a dimmer mode-2 {@link com.arcaneguilds.quest.StoryWarp}.
 */
public class RematchScreen extends Screen {
    private static final int FRAME = 0xff5a4630, SHEET = 0xfff0e4c8, INK = 0xff2b2016, MUTED = 0xff6e5a44,
            ACCENT = 0xff7b4cb8;

    private final CompoundTag data;
    private int selectedBoss;
    private Component hint;

    public RematchScreen(CompoundTag data) {
        super(Component.literal(data.getString("title") + ": rematch"));
        this.data = data.copy();
    }

    public static void open(CompoundTag data) {
        Minecraft.getInstance().setScreen(new RematchScreen(data));
    }

    @Override
    protected void init() {
        rebuildButtons();
    }

    private void rebuildButtons() {
        clearWidgets();
        int panelW = 316, panelH = 250;
        int x0 = (width - panelW) / 2, y0 = (height - panelH) / 2;

        ListTag bosses = data.getList("bosses", Tag.TAG_COMPOUND);
        if (bosses.isEmpty()) return;
        selectedBoss = Math.clamp(selectedBoss, 0, bosses.size() - 1);
        CompoundTag boss = bosses.getCompound(selectedBoss);
        String questId = boss.getString("id");

        if (bosses.size() > 1) {
            addRenderableWidget(Button.builder(Component.literal("<"), b -> {
                selectedBoss = (selectedBoss - 1 + bosses.size()) % bosses.size();
                rebuildButtons();
            }).bounds(x0 + panelW - 52, y0 + 10, 18, 16).build());
            addRenderableWidget(Button.builder(Component.literal(">"), b -> {
                selectedBoss = (selectedBoss + 1) % bosses.size();
                rebuildButtons();
            }).bounds(x0 + panelW - 30, y0 + 10, 18, 16).build());
        }

        ListTag levels = boss.getList("levels", Tag.TAG_COMPOUND);
        int cardW = 94, gap = 6;
        int startX = x0 + (panelW - (cardW * levels.size() + gap * (levels.size() - 1))) / 2;
        for (int i = 0; i < levels.size(); i++) {
            var lv = levels.getCompound(i);
            int id = lv.getInt("id");
            boolean open = lv.getBoolean("unlocked");
            String btnLabel = open ? "Fight " + lv.getString("name") : "Locked";
            var btn = Button.builder(Component.literal(btnLabel), b -> {
                ClientPayloads.intent("rematch_start", questId + "|" + id);
                onClose();
            }).bounds(startX + i * (cardW + gap), y0 + 194, cardW, 20).build();
            btn.active = open;
            addRenderableWidget(btn);
        }

        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
                .bounds(x0 + panelW / 2 - 36, y0 + panelH - 28, 72, 18).build());
    }

    /** The sheet is part of the background: {@code Screen.render} blurs everything that was drawn before it. */
    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
        super.renderBackground(g, mx, my, partialTick);
        hint = null;
        int panelW = 316, panelH = 250;
        int x0 = (width - panelW) / 2, y0 = (height - panelH) / 2;

        g.fill(x0 - 2, y0 - 2, x0 + panelW + 2, y0 + panelH + 2, FRAME);
        g.fill(x0, y0, x0 + panelW, y0 + panelH, SHEET);
        g.fill(x0, y0, x0 + panelW, y0 + 3, ACCENT);

        g.drawString(font, title.getString(), x0 + 12, y0 + 12, INK, false);

        ListTag bosses = data.getList("bosses", Tag.TAG_COMPOUND);
        if (!bosses.isEmpty()) {
            var boss = bosses.getCompound(Math.clamp(selectedBoss, 0, bosses.size() - 1));
            int best = boss.getInt("best");
            String bestText = best == 0 ? "None yet" : switch (best) {
                case 1 -> "Normal";
                case 2 -> "Hard";
                case 3 -> "Nightmare";
                default -> "";
            };
            g.drawString(font, boss.getString("title") + "  ·  Rating " + boss.getInt("rating"),
                    x0 + 12, y0 + 32, ACCENT, false);
            g.drawString(font, "Best beaten: " + bestText
                            + (boss.getBoolean("daily_ready") ? "  ·  Daily full reward ready" : "  ·  Daily reward claimed"),
                    x0 + 12, y0 + 44, MUTED, false);

            ListTag twists = boss.getList("twists", Tag.TAG_COMPOUND);
            boolean loot = boss.contains("basic");
            if (loot) {
                g.drawString(font, "Break its " + boss.getString("parts") + " for materials.", x0 + 12, y0 + 58, INK, false);
                g.drawString(font, "This time:", x0 + 12, y0 + 72, MUTED, false);
                for (int i = 0; i < twists.size(); i++) {
                    var t = twists.getCompound(i);
                    int tx = x0 + 68, ty = y0 + 72 + i * 11;
                    g.drawString(font, t.getString("title"), tx, ty, ACCENT, false);
                    if (mx >= tx && mx < tx + font.width(t.getString("title")) && my >= ty && my < ty + 10) hint = Component.literal(t.getString("tells"));
                    else if (twists.size() <= 2) {
                        int room = panelW - 68 - font.width(t.getString("title")) - 16;
                        String tells = t.getString("tells");
                        if (font.width(tells) <= room) g.drawString(font, tells, tx + font.width(t.getString("title")) + 6, ty, MUTED, false);
                    }
                }
            }
            ListTag levels = boss.getList("levels", Tag.TAG_COMPOUND);
            int cardW = 94, gap = 6;
            int startX = x0 + (panelW - (cardW * levels.size() + gap * (levels.size() - 1))) / 2;
            for (int i = 0; i < levels.size(); i++) {
                var lv = levels.getCompound(i);
                int cx = startX + i * (cardW + gap);
                int cy = y0 + 104;
                boolean open = lv.getBoolean("unlocked");
                g.fill(cx, cy, cx + cardW, cy + 86, open ? 0xff4a3927 : 0xff7a7165);
                g.fill(cx + 1, cy + 1, cx + cardW - 1, cy + 85, open ? 0xfffaf3e0 : 0xffded7c8);
                g.drawString(font, lv.getString("name"), cx + 8, cy + 8, open ? INK : MUTED, false);
                g.drawString(font, String.format(Locale.ROOT, "Health x%.1f", lv.getDouble("hp_mult")), cx + 8, cy + 22, MUTED, false);
                g.drawString(font, String.format(Locale.ROOT, "Damage x%.2f", lv.getDouble("dmg_mult")), cx + 8, cy + 33, MUTED, false);
                int extra = lv.getInt("extra_patterns");
                if (loot) g.drawString(font, Component.translatable(boss.getString("basic")).getString() + " x" + lv.getInt("pay"), cx + 8, cy + 44, 0xff2f6a3a, false);
                else g.drawString(font, extra == 0 ? "Usual attacks" : extra + (extra == 1 ? " new attack" : " new attacks"), cx + 8, cy + 44, MUTED, false);
                if (loot && mx >= cx && mx < cx + cardW && my >= cy && my < cy + 86) hint = Component.literal(lv.getInt("core") + "% chance of a ")
                        .append(Component.translatable(boss.getString("core"))).append(" for winning, and more from its parts.");
                String first = lv.getString("first_reward");
                if (!first.isBlank()) {
                    int line = 0;
                    for (var part : font.split(net.minecraft.network.chat.Component.literal(first), cardW - 12))
                        if (line < 3) g.drawString(font, part, cx + 8, cy + 54 + 9 * line++, 0xff7a5008, false);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        super.render(g, mx, my, partialTick);
        if (hint != null) g.renderTooltip(font, font.split(hint, 190), mx, my);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
