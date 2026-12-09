package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SchoolMenu;
import com.arcaneguilds.magic.kit.KnownBehaviors;
import com.arcaneguilds.magic.kit.MoveDef;
import com.arcaneguilds.magic.progress.MageRank;
import com.arcaneguilds.magic.progress.PersonalBests;
import com.arcaneguilds.magic.progress.Stat;
import com.arcaneguilds.magic.progress.Stats;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Step 2.5: the player menu on K, in the spirit of Dragon Block C (Evan, Dec 8). A mage's magic is
 * fixed after the first pick, so after it K opens this menu instead of the Ledger. Five tabs; parts
 * that later steps fill say so. Parchment and ink like the Ledger: no drop shadow under dark ink,
 * every string measured (see {@link MenuLayout}).
 */
public final class PlayerMenuScreen extends Screen {
    public enum Tab {
        CHARACTER("Character"),
        TECHNIQUES("Techniques"),
        FORMS("Forms"),
        ARSENAL("Arsenal"),
        RECORDS("Records");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    static final int INK = 0xff2a1d15, MUTED = 0xff6b4a2e, ACCENT = 0xff8a412e,
            FRAME = 0xff8a6a44, SHEET = 0xfff4e4c2, STRIP = 0xffdcbd84, ROW = 0xffeed7af;

    private Tab tab = Tab.CHARACTER;
    /** The magic's own colour, for stripes and chips (never for text). */
    private int accent = ACCENT;
    private record Click(int x, int y, int w, int h, Runnable action) {}
    private final List<Click> clicks = new ArrayList<>();
    private int x, y, w, h;
    private boolean compact;

    public PlayerMenuScreen() {
        super(Component.literal("Mage Record"));
    }

    /** Look-dev bench only: opens straight at one tab. */
    static PlayerMenuScreen benchPreview(Tab tab) {
        var s = new PlayerMenuScreen();
        s.tab = tab;
        return s;
    }

    private static CompoundTag state() {
        return ClientPayloads.state;
    }

    private School school() {
        return School.find(state().getString("school"));
    }

    @Override
    protected void init() {
        var f = MenuLayout.frame(width, height);
        x = f.x();
        y = f.y();
        w = f.w();
        h = f.h();
        compact = f.compact();
        accent = accentFor(school());
        // Ask for fresh numbers (records change on hits without a sync of their own).
        if (!AutoBench.running()) ClientPayloads.intent("state", "");
        Tab[] tabs = Tab.values();
        int[] widths = MenuLayout.tabWidths(w - 20, tabs.length);
        int tx = x + 10;
        for (int i = 0; i < tabs.length; i++) {
            Tab t = tabs[i];
            addRenderableWidget(new ParchmentButton(tx, y + 26, widths[i], 18,
                    (t == tab ? "• " : "") + t.label, t == tab, accent, () -> {
                        tab = t;
                        rebuildWidgets();
                    }));
            tx += widths[i];
        }
        addRenderableWidget(new ParchmentButton(x + w - 70, y + h - 23, 60, 18, "Close", false, this::onClose));
        if (tab == Tab.CHARACTER && state().getInt("pending") != 0) {
            addRenderableWidget(new ParchmentButton(x + 10, y + h - 23, 84, 18, "Claim gear", false,
                    () -> ClientPayloads.intent("claim", "")));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.blit(ArcaneGuilds.id("textures/gui/magnolia.png"), x, y, w, h, 0, 0, 480, 256, 480, 256);
        var school = school();
        clicks.clear();
        accent = accentFor(school);
        String title = school == null ? "Mage Record" : "Mage Record · " + school.title().getString();
        title = MenuLayout.fit(title, w - 24, font::width);
        g.drawString(font, title, x + 12, y + 9, 0xffffe3ac, true);
        if (school != null) {
            // "Caster · Gray Fullbuster & Lyon Vastia" on the right of the title bar.
            int roomRight = w - 24 - font.width(title) - 12;
            String who = MenuLayout.fit(SchoolMenu.pathLabel(school) + " · " + school.character, roomRight, font::width);
            if (!who.isEmpty()) g.drawString(font, who, x + w - 12 - font.width(who), y + 9, 0xffe6cf9f, true);
        }
        int top = y + 48, bottom = y + h - 29;
        g.fill(x + 8, bottom + 1, x + w - 8, bottom + 2, FRAME);
        Component tooltip = null;
        if (school == null) {
            panel(g, x + 8, top, x + w - 8, bottom - 3, null);
            centred(g, "Pick your magic first: sign the Magnolia Guild Ledger.", (top + bottom) / 2 - 4, INK);
        } else {
            tooltip = switch (tab) {
                case CHARACTER -> character(g, school, top, bottom - 3, mx, my);
                case TECHNIQUES -> techniques(g, school, top, bottom - 3, mx, my);
                case FORMS -> forms(g, school, top, bottom - 3, mx, my);
                case ARSENAL -> arsenal(g, school, top, bottom - 3);
                case RECORDS -> records(g, top, bottom - 3);
            };
        }
        // Screen.render would paint a background over the paper; draw only the widgets.
        for (var child : children()) if (child instanceof Renderable r) r.render(g, mx, my, partial);
        if (tooltip != null) g.renderTooltip(font, tooltip, mx, my);
    }

    // ---------------------------------------------------------------- tabs

    private Component character(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        var s = state();
        int lv = Math.max(1, s.getInt("level"));
        int prestige = Math.max(0, s.getInt("prestige"));
        MageRank rank = MageRank.forLevel(lv);
        int modelW = compact ? 0 : 92;
        if (modelW > 0) {
            panel(g, x + 8, top, x + 8 + modelW, bottom, null);
            if (minecraft != null && minecraft.player != null) {
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 12, top + 6, x + 4 + modelW, bottom - 18,
                        Math.max(20, (bottom - top) / 3), 0.0625f, mx, my, minecraft.player);
                String name = MenuLayout.fit(minecraft.player.getGameProfile().getName(), modelW - 8, font::width);
                g.drawString(font, name, x + 8 + (modelW - font.width(name)) / 2, bottom - 13, INK, false);
            }
        }
        int px0 = x + 8 + (modelW > 0 ? modelW + 4 : 0), px1 = x + w - 8;
        panel(g, px0, top, px1, bottom, null);
        int left = px0 + 8, room = px1 - 8 - left;
        // Rank seal chip, then "Lv 63 · B II", the rank title and the XP bar.
        g.fill(left, top + 6, left + 12, top + 18, INK);
        g.fill(left + 1, top + 7, left + 11, top + 17, rank.color);
        g.drawString(font, rank.letter, left + 6 - font.width(rank.letter) / 2, top + 8, INK, false);
        String label = MageRank.formatLabel(lv, prestige) + "   " + rank.title;
        g.drawString(font, MenuLayout.fit(label, room - 16, font::width), left + 16, top + 8, INK, false);
        float xpFrac = Math.clamp(s.getFloat("xp_frac"), 0f, 1f);
        g.fill(left, top + 21, left + room, top + 24, 0xffc9ad7c);
        g.fill(left, top + 21, left + (int) (room * xpFrac), top + 24, rank.color);
        int chartR = compact || room < 230 ? 0 : 30;
        int statRoom = chartR > 0 ? room - (chartR * 2 + 26) : room;
        int colW = MenuLayout.statColumn(statRoom, 10, 40);
        Component tip = null;
        Stat[] all = Stat.values();
        int sy0 = top + 30;
        for (int i = 0; i < all.length; i++) {
            int col = i & 1, row = i >> 1;
            int sx = left + col * (colW + 10), sy = sy0 + row * 12;
            int val = ClientPayloads.syncedStat(all[i]);
            boolean hover = mx >= sx && mx < sx + colW && my >= sy - 1 && my < sy + 10;
            if (hover) {
                g.fill(sx - 1, sy - 1, sx + colW, sy + 10, 0x40ffffff);
                tip = Component.literal(Stats.describe(all[i], val));
            }
            statDot(g, sx, sy + 1, all[i].color);
            String num = Integer.toString(val);
            String name = MenuLayout.fit(all[i].title, colW - 12 - font.width(num) - 4, font::width);
            g.drawString(font, name, sx + 9, sy, INK, false);
            g.drawString(font, num, sx + colW - font.width(num), sy, INK, false);
        }
        if (chartR > 0) {
            int cx = left + room - chartR - 10, cy = sy0 + chartR + 4;
            StatShapeWidget.render(g, font, cx, cy, chartR, school.id, Stats.weightsFor(school), mx, my, tip == null);
        }
        int y2 = sy0 + 4 * 12 + 6;
        String hp = minecraft != null && minecraft.player != null
                ? "Health " + Math.round(minecraft.player.getHealth()) + " / " + Math.round(minecraft.player.getMaxHealth())
                : "";
        String mana = "Ethernano " + (int) s.getFloat("mana") + " / " + (int) s.getFloat("max");
        String clashes = "Clashes won " + s.getInt("clashes_won");
        for (String line : new String[] {hp, mana, clashes}) {
            if (line.isEmpty() || y2 + 9 > bottom - 4) continue;
            g.drawString(font, MenuLayout.fit(line, room, font::width), left, y2, MUTED, false);
            y2 += 11;
        }
        return tip;
    }

    private Component techniques(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, school.title().getString() + " starter moves");
        int left = x + 16, room = w - 32;
        Component tip = null;
        int cy = top2;
        for (var m : school.starterDefs()) {
            if (cy + 30 > bottom - 14) break;
            boolean hover = mx >= left && mx < left + room && my >= cy && my < cy + 28;
            g.fill(left, cy, left + room, cy + 28, FRAME);
            g.fill(left + 1, cy + 1, left + room - 1, cy + 27, hover ? 0xffffebbc : ROW);
            g.fill(left + 2, cy + 2, left + 4, cy + 26, accent);
            String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
            String role = MagicChoiceScreen.role(m);
            g.drawString(font, MenuLayout.fit(name, room - 16 - font.width(role) - 8, font::width), left + 8, cy + 4, INK, false);
            g.drawString(font, role, left + room - 6 - font.width(role), cy + 4, MUTED, false);
            String meta = meta(m);
            g.drawString(font, MenuLayout.fit(meta, room - 14, font::width), left + 8, cy + 16, MUTED, false);
            if (hover) tip = Component.literal(name + ": " + meta);
            cy += 32;
        }
        var def = MagicKits.active().schools().get(school.id);
        int pool = def == null ? 0 : def.poolMoves().size();
        // Never name the future pool before it can be learned (Evan, Dec 6): only how many there are.
        String more = pool > 0
                ? pool + " more moves to learn. Learning arrives in step 2.7, the 4-move loadout in 2.6."
                : "More moves to learn arrive in step 2.7, the 4-move loadout in 2.6.";
        for (String line : MenuLayout.wrap(more, room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy + 2, MUTED, false);
            cy += 10;
        }
        return tip;
    }

    private Component forms(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, school.title().getString() + " forms");
        int left = x + 16, room = w - 32, cy = top2;
        var catalog = MagicKits.active();
        // Equipped transformation, as the server last sent it (falls back to the starter form).
        String equippedId = state().getCompound("forms").getString("equipped");
        List<MoveDef> held = new ArrayList<>(), attacks = new ArrayList<>();
        for (var m : school.starterDefs()) {
            if (FormSlots.isHeldForm(m)) held.add(m);
            else if (KnownBehaviors.FORM.equals(m.behavior().type())) attacks.add(m);
        }
        int slot = FormSlots.transformationSlot(catalog, school);
        List<MoveDef> options = new ArrayList<>();
        if (slot > 0) options.add(catalog.starter(school.id, slot));
        var unlocked = state().getCompound("forms").getList("unlocked", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < unlocked.size(); i++) {
            MoveDef m = catalog.move(unlocked.getString(i));
            if (FormSlots.isHeldForm(m) && school.id.equals(m.school()) && !options.contains(m) && !held.contains(m)) options.add(m);
        }
        if (equippedId.isEmpty() && !options.isEmpty()) equippedId = options.getFirst().id();
        Component tip = null;
        if (!options.isEmpty()) {
            g.drawString(font, MenuLayout.fit("Transformation · one equipped at a time", room, font::width), left, cy, MUTED, false);
            cy += 11;
            for (var m : options) {
                if (cy + 24 > bottom - 4) break;
                boolean on = m.id().equals(equippedId);
                formCard(g, m, left, cy, room, on ? "Equipped" : "Equip", on, mx, my,
                        on ? null : () -> ClientPayloads.intent("equip_form", m.id()));
                cy += 27;
            }
        }
        // Held forms that are not the transformation slot (Beast's Iron Bull) and attack-only forms stay moves.
        List<MoveDef> moveForms = new ArrayList<>(attacks);
        for (var m : held) if (!options.contains(m)) moveForms.add(m);
        for (var m : moveForms) {
            if (cy + 24 > bottom - 4) break;
            formCard(g, m, left, cy, room, "In its slot", false, mx, my, null);
            cy += 27;
        }
        var full = SchoolMenu.fullForms(school);
        int prestige = Math.max(0, state().getInt("prestige"));
        if (!full.isEmpty() && cy + 20 <= bottom - 4) {
            cy += 2;
            g.drawString(font, MenuLayout.fit("Full transformations · unlocked by Prestige, each earned in its story quest later",
                    room, font::width), left, cy, MUTED, false);
            cy += 11;
            int cols = room >= 300 && full.size() > 3 ? 2 : 1, gap = 8;
            int colW = (room - gap * (cols - 1)) / cols;
            for (int i = 0; i < full.size(); i++) {
                int col = i % cols, rowY = cy + (i / cols) * 12;
                if (rowY + 10 > bottom - 3) break;
                var f = full.get(i);
                int fx0 = left + col * (colW + gap);
                boolean reached = prestige >= f.prestige();
                String req = "Prestige " + MageRank.prestigeRoman(f.prestige());
                int chipW = font.width(req) + 6;
                g.fill(fx0, rowY - 1, fx0 + colW, rowY + 10, reached ? 0x40dcbd84 : 0x26000000);
                lockIcon(g, fx0 + 1, rowY, reached);
                g.drawString(font, MenuLayout.fit(f.name(), colW - chipW - 14, font::width), fx0 + 10, rowY + 1,
                        reached ? INK : MUTED, false);
                g.fill(fx0 + colW - chipW, rowY - 1, fx0 + colW, rowY + 10, reached ? accent : 0xffb8a07a);
                g.drawString(font, req, fx0 + colW - chipW + 3, rowY + 1, reached ? 0xfffff3d6 : INK, false);
            }
        } else if (full.isEmpty() && options.isEmpty() && moveForms.isEmpty()) {
            for (String line : MenuLayout.wrap(school.title().getString()
                    + " has no transformations. Prestige I still unlocks your aura.", room, font::width)) {
                if (cy + 9 > bottom - 4) break;
                g.drawString(font, line, left, cy + 2, MUTED, false);
                cy += 10;
            }
        } else if (full.isEmpty() && cy + 9 <= bottom - 4) {
            g.drawString(font, MenuLayout.fit("No full transformation for this magic. Prestige I unlocks your aura.",
                    room, font::width), left, cy + 2, MUTED, false);
        }
        return tip;
    }

    /** A form card with a right-hand button (or a plain label when {@code action} is null). */
    private void formCard(GuiGraphics g, MoveDef m, int left, int cy, int room, String button, boolean selected,
            int mx, int my, Runnable action) {
        g.fill(left, cy, left + room, cy + 24, FRAME);
        g.fill(left + 1, cy + 1, left + room - 1, cy + 23, selected ? 0xfffbe7bd : ROW);
        g.fill(left + 2, cy + 2, left + 4, cy + 22, accent);
        String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
        boolean held = FormSlots.isHeldForm(m);
        double drain = held ? m.behavior().num("drain_per_sec", com.arcaneguilds.magic.Casting.FORM_DRAIN) : 0;
        String kind = held ? "Partial form · drains " + PersonalBests.format(drain) + " Ethernano/s"
                : "Attack form · a strike, not a held form";
        int bw = font.width(button) + 14, bx = left + room - bw - 4, by = cy + 4;
        g.drawString(font, MenuLayout.fit(name, bx - left - 12, font::width), left + 8, cy + 3, INK, false);
        g.drawString(font, MenuLayout.fit(kind, bx - left - 12, font::width), left + 8, cy + 13, MUTED, false);
        if (action == null && !selected) {
            g.drawString(font, button, left + room - 6 - font.width(button), cy + 8, MUTED, false);
            return;
        }
        boolean hover = action != null && mx >= bx && mx < bx + bw && my >= by && my < by + 16;
        g.fill(bx, by, bx + bw, by + 16, hover ? 0xff844922 : 0xff795c40);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + 14, selected ? 0xffe0b96d : hover ? 0xffffebbc : 0xffeed7af);
        g.fill(bx + 2, by + 2, bx + 4, by + 13, selected ? accent : 0xffb68a54);
        g.drawString(font, button, bx + 8, by + 4, INK, false);
        if (action != null) clicks.add(new Click(bx, by, bw, 16, action));
    }

    /** A tiny padlock, open when the Prestige is reached. */
    private void lockIcon(GuiGraphics g, int x0, int y0, boolean open) {
        int c = open ? accent : MUTED;
        g.fill(x0 + 1, y0 + 4, x0 + 7, y0 + 9, c);
        g.fill(x0 + 2, y0 + 1, x0 + 3, y0 + 4, c);
        g.fill(x0 + (open ? 6 : 5), y0 + 1, x0 + (open ? 7 : 6), y0 + (open ? 2 : 4), c);
        g.fill(x0 + 2, y0, x0 + (open ? 7 : 6), y0 + 1, c);
    }

    private Component arsenal(GuiGraphics g, School school, int top, int bottom) {
        var a = SchoolMenu.arsenal(school);
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, a.name());
        int left = x + 16, room = w - 32, cy = top2;
        String[][] rows = {{"Collect", a.collects()}, {"Gives", a.gives()}};
        int labelW = Math.max(font.width("Collect"), font.width("Gives")) + 8;
        for (String[] row : rows) {
            var lines = MenuLayout.wrap(row[1], room - labelW, font::width);
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, row[0], left, cy, MUTED, false);
            for (String line : lines) {
                if (cy + 9 > bottom - 4) break;
                g.drawString(font, line, left + labelW, cy, INK, false);
                cy += 10;
            }
            cy += 3;
        }
        // Empty slots the Arsenal will fill; capacity grows with rank from step 2.7.
        int size = 20, gap = 4, n = Math.max(1, Math.min(12, (room + gap) / (size + gap)));
        if (cy + size + 14 <= bottom - 4) {
            cy += 2;
            for (int i = 0; i < n; i++) {
                int sx = left + i * (size + gap);
                g.fill(sx, cy, sx + size, cy + size, FRAME);
                g.fill(sx + 1, cy + 1, sx + size - 1, cy + size - 1, 0xffe9d3a6);
                g.fill(sx + 1, cy + size - 3, sx + size - 1, cy + size - 1, i == 0 ? accent : 0xffd7bd8c);
                g.drawString(font, "?", sx + (size - font.width("?")) / 2, cy + 6, 0xffb8a07a, false);
            }
            cy += size + 6;
        }
        String when = "Your " + a.name() + " opens in step " + a.step() + "; where items drop comes with the content phase.";
        for (String line : MenuLayout.wrap(when, room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy, MUTED, false);
            cy += 10;
        }
        return null;
    }

    private Component records(GuiGraphics g, int top, int bottom) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Personal bests");
        var r = state().getCompound("records");
        var s = state();
        String[][] rows = {
            {PersonalBests.Kind.BIGGEST_HIT.label, PersonalBests.format(r.getFloat("biggest_hit"))},
            {PersonalBests.Kind.STRONGEST_STRUGGLE.label, PersonalBests.format(r.getFloat("strongest_struggle"))},
            {PersonalBests.Kind.CLASHES_MINUTE.label, Integer.toString(r.getInt("most_clashes_minute"))},
            {PersonalBests.Kind.BOSSES.label, Integer.toString(r.getInt("bosses_defeated"))},
            {PersonalBests.Kind.HIGHEST_LEVEL.label, Integer.toString(Math.max(Math.max(1, r.getInt("highest_level")), s.getInt("level")))},
            {"Clashes won", Integer.toString(s.getInt("clashes_won"))},
        };
        int left = x + 16, room = w - 32, cy = top2;
        for (int i = 0; i < rows.length; i++) {
            if (cy + 12 > bottom - 24) break;
            if ((i & 1) == 0) g.fill(left - 2, cy - 2, left + room + 2, cy + 10, 0x30dcbd84);
            String val = rows[i][1];
            g.drawString(font, MenuLayout.fit(rows[i][0], room - font.width(val) - 10, font::width), left, cy, INK, false);
            g.drawString(font, val, left + room - font.width(val), cy, INK, false);
            cy += 13;
        }
        String later = "Combinations found arrive in step 2.12, Unison Raids in 2.13.";
        for (String line : MenuLayout.wrap(later, room, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy + 4, MUTED, false);
            cy += 10;
        }
        return null;
    }

    /** "14 dmg · 8 Ethernano · 1 s cooldown"; forms say "Form" instead of a damage number. */
    static String meta(MoveDef m) {
        boolean form = KnownBehaviors.FORM.equals(m.behavior().type()) && m.damage() <= 0;
        String head = form ? "Form" : MagicChoiceScreen.moveDamageLabel(m);
        int cd = m.cooldownTicks();
        String tail = cd <= 0 ? "no cooldown" : PersonalBests.format(cd / 20.0) + " s cooldown";
        return head + " · " + m.cost() + " Ethernano · " + tail;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (var c : clicks) {
                if (mx >= c.x() && mx < c.x() + c.w() && my >= c.y() && my < c.y() + c.h()) {
                    c.action().run();
                    playClick();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void playClick() {
        if (minecraft != null)
            minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0f));
    }

    /** The magic's darker edge colour, so stripes read on parchment; the Ledger's red when unknown. */
    static int accentFor(School school) {
        if (school == null) return ACCENT;
        var fx = MagicFx.school(school.id);
        return fx == null ? ACCENT : 0xff000000 | (fx.edge & 0xffffff);
    }

    // ---------------------------------------------------------------- drawing helpers

    /** A framed sheet; returns the top of its body (under an optional header strip). */
    private int panel(GuiGraphics g, int x0, int y0, int x1, int y1, String header) {
        g.fill(x0, y0, x1, y1, FRAME);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, SHEET);
        if (header == null) return y0 + 6;
        g.fill(x0 + 1, y0 + 1, x1 - 1, y0 + 13, STRIP);
        g.fill(x0 + 1, y0 + 13, x1 - 1, y0 + 14, FRAME);
        g.drawString(font, MenuLayout.fit(header, x1 - x0 - 12, font::width), x0 + 6, y0 + 4, INK, false);
        return y0 + 18;
    }

    private void centred(GuiGraphics g, String text, int cy, int color) {
        var lines = MenuLayout.wrap(text, w - 40, font::width);
        int yy = cy - (lines.size() - 1) * 5;
        for (String line : lines) {
            g.drawString(font, line, x + (w - font.width(line)) / 2, yy, color, false);
            yy += 10;
        }
    }

    /** The coloured stat pip used next to dark-ink stat names (Evan, Dec 9: readable labels). */
    static void statDot(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 6, y + 6, INK);
        g.fill(x + 1, y + 1, x + 5, y + 5, color | 0xff000000);
    }

    /** The Ledger's parchment button, shared look. */
    static final class ParchmentButton extends Button {
        private final boolean selected;
        private final int stripe;

        ParchmentButton(int x, int y, int w, int h, String label, boolean selected, Runnable action) {
            this(x, y, w, h, label, selected, ACCENT, action);
        }

        ParchmentButton(int x, int y, int w, int h, String label, boolean selected, int stripe, Runnable action) {
            super(x, y, w, h, Component.literal(label), b -> action.run(), DEFAULT_NARRATION);
            this.selected = selected;
            this.stripe = stripe;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            boolean focus = isHoveredOrFocused();
            var font = net.minecraft.client.Minecraft.getInstance().font;
            g.fill(x, y, x + w, y + h, focus ? 0xff844922 : 0xff795c40);
            g.fill(x + 1, y + 1, x + w - 1, y + h - 2, selected ? 0xffe0b96d : focus ? 0xffffebbc : 0xffeed7af);
            g.fill(x + 2, y + 2, x + 4, y + h - 3, selected ? stripe : 0xffb68a54);
            String text = MenuLayout.fit(getMessage().getString(), w - 10, font::width);
            g.drawString(font, text, x + 4 + (w - 4 - font.width(text)) / 2, y + (h - 8) / 2, INK, false);
        }
    }
}
