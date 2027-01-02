package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.Armour;
import com.arcaneguilds.magic.FormSlots;
import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.School;
import com.arcaneguilds.magic.SchoolMenu;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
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
        ARMOUR("Armour"),
        LOOK("My Look"),
        QUESTS("Quests"),
        RECORDS("Records"),
        GUIDE("Guide");

        final String label;

        Tab(String label) {
            this.label = label;
        }
    }

    static final int INK = 0xff2a1d15, MUTED = 0xff6b4a2e, ACCENT = 0xff8a412e,
            FRAME = 0xff8a6a44, SHEET = 0xfff4e4c2, STRIP = 0xffdcbd84, ROW = 0xffeed7af;

    private Tab tab = Tab.CHARACTER;
    private Screen previousScreen;
    private Slot armourSlot = Slot.HEAD;
    private int armourScroll, armourMaxScroll;
    private boolean armourUpgrade;
    /** The magic's own colour, for stripes and chips (never for text). */
    private int accent = ACCENT;
    private record Click(int x, int y, int w, int h, Runnable action) {}
    /** The prestige button asks for a second click before it resets your level. */
    private boolean prestigeConfirm;
    private boolean powerUpPage = true;
    private int powerUpScroll, powerUpRows, powerUpVisible;
    private int formsScroll, formsMaxScroll;
    private int recordsScroll, recordsMaxScroll;
    private int chipOffset;
    /** Dragging on the My Look page turns the character. */
    private boolean turning;

    private final List<Click> clicks = new ArrayList<>();
    private int x, y, w, h;
    private boolean compact;

    static PlayerMenuScreen openQuests() {
        var screen = new PlayerMenuScreen();
        screen.tab = Tab.QUESTS;
        return screen;
    }

    public PlayerMenuScreen() {
        super(Component.literal("Mage Record"));
    }

    /** The Armour page at one slot, with its upgrade open or not (the bench). */
    static PlayerMenuScreen openArmour(Slot slot, boolean upgrade) {
        var screen = openArmour((Screen) null);
        screen.armourSlot = slot;
        screen.armourUpgrade = upgrade;
        return screen;
    }

    static PlayerMenuScreen openArmour(Screen previousScreen) {
        var screen = new PlayerMenuScreen();
        screen.tab = Tab.ARMOUR;
        screen.previousScreen = previousScreen;
        return screen;
    }

    /** The My Look page, from the button in the inventory. */
    public static PlayerMenuScreen openLook(Screen previousScreen) {
        var screen = new PlayerMenuScreen();
        screen.tab = Tab.LOOK;
        if (LookTab.section == LookTab.Section.MARK) LookTab.face(WardrobeClient.picks().markSpot());
        screen.previousScreen = previousScreen;
        return screen;
    }

    @Override
    public void onClose() {
        if (previousScreen != null) minecraft.setScreen(previousScreen);
        else super.onClose();
    }

    static PlayerMenuScreen openGuide() {
        var screen = new PlayerMenuScreen();
        screen.tab = Tab.GUIDE;
        return screen;
    }

    /** Look-dev bench only: opens straight at one tab. */
    static PlayerMenuScreen benchPreview(Tab tab) {
        return benchPreview(tab, "");
    }

    /** Step 2.9 bench: the Techniques tab already on a form's loadout. */
    static PlayerMenuScreen benchPreview(Tab tab, String formId) {
        var s = new PlayerMenuScreen();
        s.tab = tab;
        s.editForm = formId == null ? "" : formId;
        if (tab == Tab.QUESTS) QuestBook.benchSample();
        if (tab == Tab.GUIDE) GuideTab.benchSample(formId);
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
        Tab[] tabs = school() == null ? new Tab[]{Tab.ARMOUR, Tab.LOOK, Tab.GUIDE} : Tab.values();
        // Step 4.3: the Quest Book asks for fresh pages each time it opens.
        if (tab == Tab.QUESTS && !AutoBench.running()) ClientPayloads.intent("quest_book", "");
        if (tab == Tab.GUIDE && !AutoBench.running()) ClientPayloads.intent("guide_goals", "");
        boolean twoRows = tabs.length > 5;
        int row1Count = twoRows ? (tabs.length + 1) / 2 : tabs.length;
        int rowH = twoRows ? 15 : 18;
        int row1Y = twoRows ? y + 23 : y + 26;
        int[] w1 = MenuLayout.tabWidths(w - 20, row1Count);
        int tx = x + 10;
        for (int i = 0; i < row1Count; i++) {
            Tab t = tabs[i];
            addRenderableWidget(new ParchmentButton(tx, row1Y, w1[i], rowH,
                    (t == tab ? "• " : "") + (t == Tab.ARMOUR ? gear("tab").getString() : t.label), t == tab, accent, () -> {
                        tab = t;
                        rebuildWidgets();
                    }));
            tx += w1[i];
        }
        if (twoRows) {
            int row2Count = tabs.length - row1Count;
            int[] w2 = MenuLayout.tabWidths(w - 20, row2Count);
            tx = x + 10;
            for (int i = 0; i < row2Count; i++) {
                Tab t = tabs[row1Count + i];
                addRenderableWidget(new ParchmentButton(tx, y + 39, w2[i], rowH,
                        (t == tab ? "• " : "") + (t == Tab.ARMOUR ? gear("tab").getString() : t.label), t == tab, accent, () -> {
                            tab = t;
                            rebuildWidgets();
                        }));
                tx += w2[i];
            }
        }
        addRenderableWidget(new ParchmentButton(x + w - 70, y + h - 23, 60, 18, "Close", false, this::onClose));
        if (tab == Tab.CHARACTER) {
            // The same setting as /fc effects, where players on slower computers can find it.
            var level = MagicFx.level();
            String label = Component.translatable("arcaneguilds.effects.set",
                    Component.translatable("arcaneguilds.effects." + level.name().toLowerCase(java.util.Locale.ROOT))).getString();
            int bw = Math.min(font.width(label) + 16, w - 178);
            var b = new ParchmentButton(x + w - 74 - bw, y + h - 23, bw, 18, label, false, () -> {
                MagicFx.set(level.next());
                rebuildWidgets();
            });
            b.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("arcaneguilds.effects.tip")));
            addRenderableWidget(b);
        }
        if (tab == Tab.TECHNIQUES && school() != null) {
            // Step 2.6: save needs the guild hall (a Loadout Lacrima); practice works anywhere.
            int bx = x + 10;
            // Step 2.13: while practising, the middle button ends the practice instead.
            boolean practising = state().getBoolean("practice");
            String[] labels = {"Save loadout", practising ? "End practice" : "Practice", "Clear slot"};
            Runnable[] actions = {this::saveLoadout, practising ? this::endPractice : this::practiceLoadout,
                    this::clearPickedSlot};
            for (int i = 0; i < labels.length; i++) {
                int bw = Math.min(font.width(labels[i]) + 16, (w - 100) / 3);
                var b = new ParchmentButton(bx, y + h - 23, bw, 18, labels[i], false, accent, actions[i]);
                b.active = i == 0 ? canSwap() : i != 1 || editForm.isEmpty() || itemsOnly() || practising;
                addRenderableWidget(b);
                bx += bw + 4;
            }
        }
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
            // "Caster · Beasts and walls of ice" on the right of the title bar.
            int roomRight = w - 24 - font.width(title) - 12;
            String who = MenuLayout.fit(SchoolMenu.pathLabel(school) + " · " + school.style, roomRight, font::width);
            if (!who.isEmpty()) g.drawString(font, who, x + w - 12 - font.width(who), y + 9, 0xffe6cf9f, true);
        }
        int top = (school == null ? 3 : Tab.values().length) > 5 ? y + 57 : y + 48, bottom = y + h - 29;
        g.fill(x + 8, bottom + 1, x + w - 8, bottom + 2, FRAME);
        Component tooltip = null;
        java.util.List<Component> questTip = null;
        var offered = School.find(state().getString("lost_offer"));
        if (tab == Tab.CHARACTER && offered != null && minecraft.level != null
                && minecraft.level.getGameTime() < state().getLong("lost_expires")) {
            drawOffer(g, offered, top, bottom);
        } else if (tab == Tab.ARMOUR) {
            tooltip = armour(g, top, bottom - 3, mx, my);
        } else if (tab == Tab.LOOK) {
            tooltip = LookTab.draw(g, font, x + 8, top, x + w - 8, bottom - 3, mx, my, accent,
                    state().getInt("prestige"), () -> minecraft.setScreen(new GuildMarkScreen(this)), (wx, wy, ww, wh, wa) -> clicks.add(new Click(wx, wy, ww, wh, wa)));
        } else if (tab == Tab.QUESTS) {
            questTip = QuestBook.draw(g, font, x + 8, top, x + w - 8, bottom - 3, mx, my, accent,
                    (qx, qy, qw, qh, qa) -> clicks.add(new Click(qx, qy, qw, qh, qa)));
        } else if (tab == Tab.GUIDE) {
            GuideTab.draw(g, font, x + 8, top, x + w - 8, bottom - 3, mx, my, accent,
                    (gx, gy, gw, gh, ga) -> clicks.add(new Click(gx, gy, gw, gh, ga)));
        } else if (school == null) {
            panel(g, x + 8, top, x + w - 8, bottom - 3, null);
            centred(g, "Pick your magic first: sign the Rosehaven Guild Ledger.", (top + bottom) / 2 - 4, INK);
        } else {
            tooltip = switch (tab) {
                case CHARACTER -> character(g, school, top, bottom - 3, mx, my);
                case TECHNIQUES -> techniques(g, school, top, bottom - 3, mx, my);
                case FORMS -> forms(g, school, top, bottom - 3, mx, my);
                case ARSENAL -> arsenal(g, school, top, bottom - 3, mx, my);
                case ARMOUR, LOOK, QUESTS, GUIDE -> null;
                case RECORDS -> records(g, top, bottom - 3);
            };
        }
        // Screen.render would paint a background over the paper; draw only the widgets.
        for (var child : children()) if (child instanceof Renderable r) r.render(g, mx, my, partial);
        if (questTip != null) g.renderComponentTooltip(font, questTip, mx, my);
        if (tooltip != null) {
            if (tab == Tab.CHARACTER || tab == Tab.ARMOUR || tab == Tab.LOOK || tab == Tab.ARSENAL || tab == Tab.FORMS && powerUpPage)
                g.renderTooltip(font, font.split(tooltip, Math.max(100, Math.min(220, width - 40))), mx, my);
            else g.renderTooltip(font, tooltip, mx, my);
        }
    }

    // ---------------------------------------------------------------- tabs

    private void drawOffer(GuiGraphics g, School offer, int top, int bottom) {
        int left = x + 15;
        panel(g, left - 7, top, x + w - 8, bottom, null);
        g.drawString(font, Component.translatable("lost.arcaneguilds.card", offer.title()), left, top + 7, INK, false);
        var warning = Component.translatable("lost.arcaneguilds.warning");
        g.drawWordWrap(font, warning, left, top + 23, w - 36, INK);
        boolean confirm = state().getBoolean("lost_confirm");
        // Preview (3.1 rec 1): element colour, role and the two spells you would start with.
        int py = top + 30 + font.wordWrapHeight(warning, w - 36);
        String element = state().getString("lost_element");
        int tint = elementColour(element);
        g.fill(left, py + 1, left + 8, py + 9, 0xff000000 | tint);
        g.drawString(font, Component.translatable("lost.arcaneguilds.preview",
                Component.translatable("lost.arcaneguilds.element." + element),
                Component.translatable("lost.arcaneguilds.role." + state().getString("lost_role"))), left + 12, py + 1, INK, false);
        py += 13;
        var moves = state().getList("lost_moves", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < moves.size() && py + 20 < bottom - 19; i++) {
            String key = "lost.arcaneguilds.move." + moves.getString(i).substring(moves.getString(i).indexOf(':') + 1);
            g.drawString(font, Component.translatable(key), left + 4, py, INK, false);
            g.drawString(font, MenuLayout.fit(Component.translatable(key + ".desc").getString(), w - 44, font::width),
                    left + 12, py + 10, 0xff6b5a45, false);
            py += 22;
        }
        int by = Math.min(bottom - 19, py + 4);
        int bw = offerButton(g, left, by, confirm ? "confirm" : "switch",
                () -> ClientPayloads.intent(confirm ? "lost_accept" : "lost_review", offer.id));
        offerButton(g, left + bw + 6, by, "decline", () -> ClientPayloads.intent("lost_decline", offer.id));
    }

    static int elementColour(String element) {
        return switch (element) {
            case "fire" -> 0xE8542C; case "iron" -> 0x8A8F98; case "wind", "sky" -> 0x7FD9C8; case "lightning" -> 0xF2D23C;
            case "light", "white" -> 0xF4F1D0; case "dark", "shadow" -> 0x4B3A6B; case "poison" -> 0x7BC043; case "ice" -> 0x8FD3F5;
            case "time" -> 0xC9A2E8; case "arcane" -> 0x8E5BB5; default -> 0xB9A27A;
        };
    }

    private int offerButton(GuiGraphics g, int left, int y, String key, Runnable action) {
        var label = Component.translatable("lost.arcaneguilds." + key);
        int width = font.width(label) + 12;
        g.fill(left, y, left + width, y + 16, FRAME);
        g.fill(left + 1, y + 1, left + width - 1, y + 15, ROW);
        g.drawString(font, label, left + 6, y + 4, INK, false);
        clicks.add(new Click(left, y, width, 16, action));
        return width;
    }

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
        String fame = "Reputation";
        int fw = font.width(fame) + 10, fx = left + room - fw;
        boolean overFame = mx >= fx && mx < fx + fw && my >= top + 4 && my < top + 18;
        g.fill(fx, top + 4, fx + fw, top + 18, FRAME);
        g.fill(fx + 1, top + 5, fx + fw - 1, top + 17, overFame ? 0xffe8c66a : ROW);
        g.drawString(font, fame, fx + 5, top + 7, INK, false);
        clicks.add(new Click(fx, top + 4, fw, 14, () -> ClientPayloads.intent("reputation", "open")));
        g.drawString(font, MenuLayout.fit(label, room - 20 - fw, font::width), left + 16, top + 8, INK, false);
        // Evan (Dec 13): prestige makes spells hit harder; hovering the rank line says by how much.
        boolean overLabel = prestige > 0 && mx >= left && mx < fx && my >= top + 5 && my < top + 19;
        float xpFrac = Math.clamp(s.getFloat("xp_frac"), 0f, 1f);
        g.fill(left, top + 21, left + room, top + 24, 0xffc9ad7c);
        g.fill(left, top + 21, left + (int) (room * xpFrac), top + 24, rank.color);
        // Step 2.17 (Evan's pick 3): how far to the next level and the next rank, on the bar's hover and as a line.
        String xpLine = xpToGo(s, lv);
        boolean overBar = !xpLine.isEmpty() && mx >= left && mx < left + room && my >= top + 19 && my < top + 27;
        int chartR = compact || room < 230 ? 0 : 30;
        int statRoom = chartR > 0 ? room - (chartR * 2 + 26) : room;
        int colW = MenuLayout.statColumn(statRoom, 10, 40);
        Component tip = null;
        if (overLabel) tip = Component.translatable("menu.arcaneguilds.prestige_damage", MageRank.prestigeRoman(prestige),
                Math.round((MageRank.prestigeDamage(prestige) - 1) * 100));
        Stat[] all = Stat.values();
        int unspent = s.getInt("unspent_points");
        boolean spendable = s.getBoolean("manual_stats") && unspent > 0;
        int sy0 = top + 30;
        for (int i = 0; i < all.length; i++) {
            int col = i & 1, row = i >> 1;
            int sx = left + col * (colW + 10), sy = sy0 + row * 12;
            int val = ClientPayloads.syncedStat(all[i]);
            boolean hover = mx >= sx && mx < sx + colW && my >= sy - 1 && my < sy + 10;
            if (hover) {
                g.fill(sx - 1, sy - 1, sx + colW, sy + 10, 0x40ffffff);
                tip = Component.literal(Stats.describe(all[i], val, prestige, school.id) + "\nNext point: "
                        + com.arcaneguilds.magic.progress.StatPower.next(all[i], val, school.id, Stats.config()));
            }
            statDot(g, sx, sy + 1, all[i].color);
            String num = Integer.toString(val);
            String name = MenuLayout.fit(all[i].title, colW - 12 - font.width(num) - 4, font::width);
            g.drawString(font, name, sx + 9, sy, INK, false);
            g.drawString(font, num, sx + colW - font.width(num), sy, INK, false);
            // Evan (Dec 18): from Prestige III you place your own points; a + sits by each stat while you have some.
            if (spendable) {
                int bx = sx + colW + 1;
                boolean overPlus = mx >= bx && mx < bx + 8 && my >= sy - 1 && my < sy + 9;
                g.fill(bx, sy - 1, bx + 8, sy + 9, overPlus ? 0xff3a7d3a : 0xff5a9a5a);
                g.drawString(font, "+", bx + 2, sy, 0xffffffff, false);
                Stat st = all[i];
                clicks.add(new Click(bx, sy - 1, 8, 10, () -> ClientPayloads.intent("stat_add", st.name())));
            }
        }
        int chartEnd = 0;         // the lines beside the chart, its labels included, are shorter
        if (chartR > 0) {
            // Evan (Dec 9): the STR label sat on the XP bar; the chart starts lower.
            int cx = left + room - chartR - 10, cy = sy0 + chartR + 12;
            StatShapeWidget.render(g, font, cx, cy, chartR, school.id, Stats.weightsFor(school), mx, my, tip == null);
            chartEnd = cy + chartR + 14;
        }
        int y2 = sy0 + 4 * 12 + 6;
        String hp = minecraft != null && minecraft.player != null
                ? "Health " + com.arcaneguilds.magic.Power.shown(Math.ceil(ClientPayloads.shownHealth(minecraft.player.getHealth())))
                        + " / " + com.arcaneguilds.magic.Power.shown(ClientPayloads.shownHealth(minecraft.player.getMaxHealth()))
                : "";
        String mana = "Mana " + com.arcaneguilds.magic.Power.shown((int) s.getFloat("mana"))
                + " / " + com.arcaneguilds.magic.Power.shown((int) s.getFloat("max"));
        String clashes = "Clashes won " + s.getInt("clashes_won");
        // Step 2.8: the magic's role and its small edge, in the role colour.
        var role = com.arcaneguilds.magic.MagicKits.role(school.id);
        if (role != com.arcaneguilds.magic.kit.MagicRole.NONE && y2 + 20 <= bottom - 4) {
            // Keep clear of the stat chart on the right (it reaches below the stat rows): label, then its edge.
            statDot(g, left, y2 + 1, 0xff000000 | role.colour);
            g.drawString(font, role.label, left + 9, y2, INK, false);
            y2 += 10;
            // Beside the chart a long edge keeps its numbers: "spells deal 10% more damage."
            String edge = role.edge;
            if (font.width(edge) > statRoom - 9 && edge.contains(": ")) edge = edge.substring(edge.indexOf(": ") + 2);
            g.drawString(font, MenuLayout.fit(edge, statRoom - 9, font::width), left + 9, y2, MUTED, false);
            y2 += 11;
        }
        // Dec 25: what this magic does for its mage outside of spells.
        String nature = com.arcaneguilds.magic.Nature.text(school.id);
        if (!nature.isEmpty())
            for (var part : font.split(Component.literal(nature), statRoom)) {
                if (y2 + 9 > bottom - 4) break;
                g.drawString(font, part, left, y2, INK, false);
                y2 += 10;
            }
        String points = s.getBoolean("manual_stats")
                ? (unspent > 0 ? unspent + " stat point" + (unspent == 1 ? "" : "s") + " to place: press +" : "")
                : prestige < 3 ? "Stats grow by themselves until Prestige III" : "";
        // Evan (Dec 18): at level 100 you can prestige here (the Phase 4 S-Class trial quests take this over later).
        if (lv >= 100 && prestige < 5 && y2 + 18 <= bottom - 4) {
            String pl = prestigeConfirm ? "Click again: back to Lv 1 at Prestige " + MageRank.prestigeRoman(prestige + 1)
                    : "Prestige to " + MageRank.prestigeRoman(prestige + 1);
            int bw = Math.min(room, font.width(pl) + 12);
            g.fill(left, y2, left + bw, y2 + 16, FRAME);
            g.fill(left + 1, y2 + 1, left + bw - 1, y2 + 15, prestigeConfirm ? 0xffe8c66a : ROW);
            g.drawString(font, MenuLayout.fit(pl, bw - 12, font::width), left + 6, y2 + 4, INK, false);
            clicks.add(new Click(left, y2, bw, 16, () -> {
                if (prestigeConfirm) ClientPayloads.intent("prestige_up", "");
                prestigeConfirm = !prestigeConfirm;
            }));
            y2 += 20;
        }
        for (String line : new String[] {points, hp, mana, xpLine, clashes}) {
            if (line.isEmpty() || y2 + 9 > bottom - 4) continue;
            int lineRoom = y2 < chartEnd ? statRoom : room;
            if (line.startsWith("You place") && font.width(line) > lineRoom) line = "Place stats at Prestige III";
            g.drawString(font, MenuLayout.fit(line, lineRoom, font::width), left, y2, MUTED, false);
            y2 += 11;
        }
        return overBar && tip == null ? Component.literal(xpLine) : tip;
    }

    /** "766 XP to Lv 13 · Rank C at Lv 50 (12,034 XP)", or "" at the top level. */
    static String xpToGo(net.minecraft.nbt.CompoundTag s, int lv) {
        long next = s.getLong("xp_to_next");
        if (next <= 0 && s.getInt("next_rank_level") <= 0) return "";
        var fmt = java.text.NumberFormat.getIntegerInstance(java.util.Locale.ROOT);
        String line = fmt.format(next) + " XP to Lv " + (lv + 1);
        int rankLv = s.getInt("next_rank_level");
        if (rankLv > lv + 1)
            line += " · Rank " + s.getString("next_rank") + " at Lv " + rankLv + " (" + fmt.format(s.getLong("xp_to_rank")) + " XP)";
        else if (rankLv == lv + 1)
            line += " (Rank " + s.getString("next_rank") + ")";
        return line;
    }

    // ---------------------------------------------------------------- Techniques: the loadout (step 2.6)

    /** The loadout being edited: slot ids (null = empty), kept across tab switches until saved. */
    private final String[] draft = new String[4];
    private boolean draftDirty;
    /** A move card picked to drop into a slot, or a filled slot picked to clear or replace. */
    private String pickedMove;
    private int pickedSlot = -1;
    private int cardScroll;
    private int cardRowsShown, cardRowsTotal;
    /** Step 2.9: whose loadout the tab edits: "" = the normal one, else a held form's move id. */
    private String editForm = "";

    /** Step 2.9: the held forms that have their own loadout, in the order the Forms tab lists them. */
    private List<String> loadoutForms() {
        var out = new ArrayList<String>();
        var per = loadoutTag().getCompound("forms");
        if (itemsOnly()) {
            for (String id : list(state().getCompound("arsenal"), "carried")) if (per.contains(id)) out.add(id);
            return out;
        }
        for (String id : list(state().getCompound("forms"), "options")) if (per.contains(id)) out.add(id);
        for (String id : per.getAllKeys()) if (!out.contains(id)) out.add(id);
        return out;
    }

    /** Holder items: every spell of this magic sits on an item, so there is no normal loadout. */
    /** Shelf room that comes with the starting items (Holder items). */
    private int startRoom() {
        return com.arcaneguilds.magic.ArsenalRules.startRoom(MagicKits.active(), state().getString("school"));
    }

    private boolean itemsOnly() {
        var def = MagicKits.active().schools().get(state().getString("school"));
        return def != null && def.itemsOnly();
    }

    /** Step 2.14: true when the tab edits an Arsenal item's loadout rather than a form's. */
    private boolean editingItem() {
        return !editForm.isEmpty() && formLoadout().getBoolean("item");
    }

    /** The name of the form or item whose loadout the tab edits, or null for the normal one. */
    private String editName() {
        if (editForm.isEmpty()) return null;
        if (editingItem()) return formLoadout().getString("title");
        MoveDef f = MagicKits.def(editForm);
        return f == null ? editForm : name(f);
    }

    private CompoundTag formLoadout() {
        return loadoutTag().getCompound("forms").getCompound(editForm);
    }

    /** Slots the player fills: every one (step 2.10: forms go on V, never in a slot). */
    private int editableSlots() {
        return allowedSlots();
    }

    private void switchLoadout(String formId) {
        editForm = formId;
        draftDirty = false;
        pickedMove = null;
        pickedSlot = -1;
        cardScroll = 0;
        rebuildWidgets();
    }

    private static String name(MoveDef m) {
        return Component.translatableWithFallback(m.translationKey(), m.title()).getString();
    }

    /** Step 2.9: the held form a form-only move belongs to (its display name), or null. */
    private String formOf(MoveDef m) {
        if (!com.arcaneguilds.magic.LoadoutRules.isFormOnly(m)) return null;
        if (com.arcaneguilds.magic.ItemKits.isItemSpell(m)) {
            // Step 2.14: an item's own spell only works with that item in hand.
            String title = loadoutTag().getCompound("forms").getCompound(m.form()).getString("title");
            return title.isEmpty() ? "its item" : title;
        }
        for (String id : loadoutForms()) {
            MoveDef f = MagicKits.def(id);
            if (f != null && com.arcaneguilds.magic.LoadoutRules.belongsTo(m, f)) return name(f);
        }
        return "its transformation";
    }

    /** An owned item's spell can sit in any loadout: casting it calls that armour, weapon or gate for the spell. */
    private boolean quickDraw(MoveDef m) {
        if (!com.arcaneguilds.magic.ItemKits.isItemSpell(m)) return false;
        var owner = com.arcaneguilds.magic.ItemKits.owner(MagicKits.active(), m);
        return owner != null && !owner.isSoul() && loadoutTag().getCompound("forms").contains(m.form());
    }

    private CompoundTag loadoutTag() {
        return state().getCompound("loadout");
    }

    private static List<String> list(CompoundTag t, String key) {
        var out = new ArrayList<String>();
        var l = t.getList(key, net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < l.size(); i++) out.add(l.getString(i));
        return out;
    }

    private int allowedSlots() {
        int n = loadoutTag().getInt("slots");
        return n <= 0 ? 2 : Math.min(4, n);
    }

    private boolean canSwap() {
        return loadoutTag().getBoolean("can_swap");
    }

    /** Reloads the draft from what the server says the mage carries, unless the player is mid-edit. */
    private void syncDraft() {
        if (!editForm.isEmpty() && !loadoutTag().getCompound("forms").contains(editForm)) editForm = "";
        if (itemsOnly() && !loadoutForms().contains(editForm)) {
            var carried = loadoutForms();
            String inHand = state().getString("item");
            editForm = carried.contains(inHand) ? inHand : carried.isEmpty() ? "" : carried.getFirst();
            draftDirty = false;
        }
        if (draftDirty) return;
        if (!editForm.isEmpty()) {
            var inForm = list(formLoadout(), "active");
            for (int i = 0; i < 4; i++) draft[i] = i < inForm.size() ? inForm.get(i) : null;
            return;
        }
        var active = list(loadoutTag(), "active");
        if (active.isEmpty())
            for (int i = 1; i <= 4; i++) {
                String id = state().getString("slot" + i);
                if (!id.isEmpty()) active.add(id);
            }
        for (int i = 0; i < 4; i++) draft[i] = i < active.size() ? active.get(i) : null;
    }

    private List<String> draftIds() {
        var out = new ArrayList<String>();
        for (int i = 0; i < editableSlots(); i++) if (draft[i] != null && !out.contains(draft[i])) out.add(draft[i]);
        return out;
    }

    /** Client-side check before sending (the server checks again). */
    private String draftProblem() {
        var ids = draftIds();
        int sig = 0, others = 0;
        for (String id : ids) {
            MoveDef m = MagicKits.def(id);
            if (m != null && m.signature()) sig++;
            if (m != null && itemsOnly() && !com.arcaneguilds.magic.ItemKits.belongsTo(m, editForm)) others++;
            if (m != null && editForm.isEmpty() && formOf(m) != null && !quickDraw(m))
                return name(m) + " only works in " + formOf(m) + ". Put it in that form's loadout.";
        }
        var item = others == 0 ? null : MagicKits.active().schools().get(state().getString("school")).arsenalEntry(editForm);
        int draws = item == null ? others : com.arcaneguilds.magic.HolderItems.quickDrawRoom(MagicKits.active(), item);
        if (others > draws) return com.arcaneguilds.magic.HolderItems.tooManyQuickDraws(draws);
        return sig > 1 ? "Only one signature move at a time." : null;
    }

    private void putInSlot(int slot, String id) {
        for (int i = 0; i < 4; i++) if (id.equals(draft[i])) draft[i] = null;
        draft[slot] = id;
        draftDirty = true;
    }

    private void saveLoadout() {
        if (!canSwap() || draftProblem() != null) return;
        if (editForm.isEmpty()) ClientPayloads.intent("loadout_set", String.join(",", draftIds()));
        else ClientPayloads.intent("form_loadout_set", editForm + "|" + String.join(",", draftIds()));
        draftDirty = false;
        pickedMove = null;
        pickedSlot = -1;
    }

    private void practiceLoadout() {
        if (!editForm.isEmpty() && !itemsOnly() || draftProblem() != null) return;
        ClientPayloads.intent("practice_loadout", (itemsOnly() ? editForm + "|" : "") + String.join(",", draftIds()));
        onClose();
    }

    private void endPractice() {
        ClientPayloads.intent("leave_try", "");
        onClose();
    }

    private void clearPickedSlot() {
        if (pickedSlot < 0) return;
        draft[pickedSlot] = null;
        draftDirty = true;
        pickedSlot = -1;
    }

    private Component techniques(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        syncDraft();
        int allowed = allowedSlots();
        int editable = editableSlots();
        // Step 2.9 (Evan, Dec 9): each transformation has its own loadout. Chips on the header pick which.
        var formIds = loadoutForms();
        var chips = new ArrayList<String>();
        if (!formIds.isEmpty()) {
            if (!itemsOnly()) chips.add("");
            chips.addAll(formIds);
        }
        int chipsW = 0;
        for (String c : chips) chipsW += chipLabelWidth(c) + 2;
        String editing = editName();
        String header = editing == null ? school.title().getString() + " loadout · " + allowed + (allowed == 1 ? " slot" : " slots")
                : (editingItem() ? "With " : "In ") + editing + " · " + allowed + (allowed == 1 ? " slot" : " slots");
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, MenuLayout.fit(header, w - 28 - Math.min(chipsW, w - 160), font::width));
        if (!chips.isEmpty()) {
            int maxChipsW = Math.max(80, w - 160);
            if (chipsW <= maxChipsW) {
                int cx = x + w - 10 - chipsW;
                for (String c : chips) {
                    int cw0 = chipLabelWidth(c);
                    boolean on = c.equals(editForm);
                    boolean hover = mx >= cx && mx < cx + cw0 && my >= top + 2 && my < top + 12;
                    g.fill(cx, top + 2, cx + cw0, top + 12, on ? accent : FRAME);
                    g.fill(cx + 1, top + 3, cx + cw0 - 1, top + 11, on ? 0xfffbe7bd : hover ? 0xffffebbc : ROW);
                    g.drawString(font, chipLabel(c), cx + 4, top + 3, INK, false);
                    final String id = c;
                    if (!on) clicks.add(new Click(cx, top + 2, cw0, 10, () -> switchLoadout(id)));
                    cx += cw0 + 2;
                }
            } else {
                // Scrollable header strip when a mage collects many souls/weapons/keys.
                chipOffset = Math.clamp(chipOffset, 0, Math.max(0, chips.size() - 1));
                int arrowW = 12;
                int rightEdge = x + w - 10;
                int avail = maxChipsW - (arrowW + 2) * 2;
                int end = chipOffset;
                int used = 0;
                while (end < chips.size()) {
                    int cw0 = chipLabelWidth(chips.get(end)) + 2;
                    if (end > chipOffset && used + cw0 > avail) break;
                    used += cw0;
                    end++;
                }
                int lx = rightEdge - (arrowW + 2) * 2 - used;
                boolean canLeft = chipOffset > 0;
                boolean canRight = end < chips.size();
                drawChipArrow(g, lx, top + 2, arrowW, "<", canLeft, mx, my, () -> chipOffset = Math.max(0, chipOffset - 1));
                int cx = lx + arrowW + 2;
                for (int i = chipOffset; i < end; i++) {
                    String c = chips.get(i);
                    int cw0 = chipLabelWidth(c);
                    boolean on = c.equals(editForm);
                    boolean hover = mx >= cx && mx < cx + cw0 && my >= top + 2 && my < top + 12;
                    g.fill(cx, top + 2, cx + cw0, top + 12, on ? accent : FRAME);
                    g.fill(cx + 1, top + 3, cx + cw0 - 1, top + 11, on ? 0xfffbe7bd : hover ? 0xffffebbc : ROW);
                    g.drawString(font, chipLabel(c), cx + 4, top + 3, INK, false);
                    final String id = c;
                    if (!on) clicks.add(new Click(cx, top + 2, cw0, 10, () -> switchLoadout(id)));
                    cx += cw0 + 2;
                }
                drawChipArrow(g, rightEdge - arrowW, top + 2, arrowW, ">", canRight, mx, my,
                        () -> chipOffset = Math.min(chips.size() - 1, chipOffset + 1));
            }
        }
        int left = x + 16, room = w - 32;
        Component tip = null;
        boolean swap = canSwap();
        // 1. The slot strip.
        int gap = 4, sh = compact ? 20 : 24;
        int sw = Math.min(110, (room - gap * 3) / 4);
        for (int i = 0; i < 4; i++) {
            int sx = left + i * (sw + gap), sy = top2;
            boolean locked = i >= allowed;
            boolean picked = i == pickedSlot;
            boolean hover = mx >= sx && mx < sx + sw && my >= sy && my < sy + sh;
            g.fill(sx, sy, sx + sw, sy + sh, picked ? accent : FRAME);
            g.fill(sx + 1, sy + 1, sx + sw - 1, sy + sh - 1, locked ? 0xffd9c49c : hover ? 0xffffebbc : picked ? 0xfffbe7bd : ROW);
            String num = Integer.toString(i + 1);
            g.drawString(font, num, sx + 4, sy + 3, MUTED, false);
            if (locked) {
                lockIcon(g, sx + sw / 2 - 4, sy + (sh - 10) / 2, false);
                String need = "Rank " + com.arcaneguilds.magic.LoadoutRules.rankFor(i + 1);
                g.drawString(font, MenuLayout.fit(need, sw - 26, font::width), sx + sw / 2 + 6, sy + (sh - 8) / 2, MUTED, false);
                continue;
            }
            MoveDef m = draft[i] == null ? null : MagicKits.def(draft[i]);
            if (m == null) {
                g.drawString(font, MenuLayout.fit("Empty", sw - 14, font::width), sx + 12, sy + (sh - 8) / 2, 0xff786040, false);
            } else {
                g.fill(sx + 1, sy + sh - 3, sx + sw - 1, sy + sh - 1, accent);
                String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
                g.drawString(font, MenuLayout.fit(name, sw - 16, font::width), sx + 14, sy + (compact ? 6 : 4), INK, false);
                if (!compact)
                    g.drawString(font, MenuLayout.fit(MagicChoiceScreen.role(m), sw - 16, font::width), sx + 14, sy + 13, MUTED, false);
                if (hover) tip = Component.literal(name + ": " + meta(m));
            }
            final int slot = i;
            clicks.add(new Click(sx, sy, sw, sh, () -> {
                if (pickedMove != null) {
                    putInSlot(slot, pickedMove);
                    pickedMove = null;
                } else pickedSlot = pickedSlot == slot ? -1 : slot;
            }));
        }
        int cy = top2 + sh + 4;
        // 2. Presets: load or save (saving needs the guild hall too).
        var presets = loadoutTag().getList("presets", net.minecraft.nbt.Tag.TAG_LIST);
        int px = left;
        if (editing != null) {
            g.drawString(font, MenuLayout.fit(editingItem()
                    ? "Casts while you hold " + editing + " (" + ClientEvents.glyph(ClientEvents.ITEM)
                            + (itemsOnly() ? " swaps items). Spells of other items fit too."
                                    : " swaps items). Spells of your other items call them for the cast.")
                    : "Casts while you are in " + editing
                            + " (" + ClientEvents.glyph(ClientEvents.EXIT) + " transforms or lets go). Its own moves only work here.", room, font::width), px, cy + 2, MUTED, false);
        } else {
            g.drawString(font, "Presets", px, cy + 2, MUTED, false);
            px += font.width("Presets") + 6;
        }
        for (int pass = 0; pass < (editing == null ? 2 : 0); pass++) {
            String label = pass == 0 ? "Load" : "Save to";
            g.drawString(font, label, px, cy + 2, MUTED, false);
            px += font.width(label) + 3;
            for (int i = 0; i < 3; i++) {
                String roman = MageRank.prestigeRoman(i + 1);
                boolean filled = i < presets.size() && !presets.getList(i).isEmpty();
                boolean enabled = swap && (pass == 1 || filled);
                int bw = font.width(roman) + 8;
                boolean hover = enabled && mx >= px && mx < px + bw && my >= cy && my < cy + 11;
                g.fill(px, cy, px + bw, cy + 11, enabled ? (hover ? 0xff844922 : FRAME) : 0xffb8a07a);
                g.fill(px + 1, cy + 1, px + bw - 1, cy + 10, enabled ? (hover ? 0xffffebbc : ROW) : 0xffe2cfa8);
                g.drawString(font, roman, px + 4, cy + 2, enabled ? INK : 0xff786040, false);
                if (enabled) {
                    final int idx = i;
                    final boolean save = pass == 1;
                    clicks.add(new Click(px, cy, bw, 11, () -> {
                        ClientPayloads.intent(save ? "preset_save" : "preset_load", Integer.toString(idx));
                        if (!save) draftDirty = false;
                    }));
                }
                px += bw + 2;
            }
            px += 8;
        }
        cy += 15;
        if (editing == null || itemsOnly()) {
            var dodgeMoves = com.arcaneguilds.magic.MovementSpells.forSchool(MagicKits.active(), school.id);
            if (!dodgeMoves.isEmpty()) {
                int lv = Math.max(1, state().getInt("level"));
                int prestige = Math.max(0, state().getInt("prestige"));
                boolean cOpen = com.arcaneguilds.magic.MovementSpells.unlockedRankC(lv, prestige);
                int dh = 16, dgap = 4;
                int dw = (room - dgap) / 2;
                for (int i = 0; i < Math.min(2, dodgeMoves.size()); i++) {
                    MoveDef dm = dodgeMoves.get(i);
                    boolean rankC = com.arcaneguilds.magic.MovementSpells.isRankC(dm);
                    boolean unlocked = !rankC || cOpen;
                    // C casts the best dodge unlocked: the Rank C one replaces the Level 1 one once it opens.
                    boolean selected = unlocked && (rankC || !cOpen || dodgeMoves.size() < 2);
                    int dx = left + i * (dw + dgap);
                    boolean hover = mx >= dx && mx < dx + dw && my >= cy && my < cy + dh;
                    g.fill(dx, cy, dx + dw, cy + dh, selected ? accent : unlocked ? FRAME : 0xffb8a07a);
                    g.fill(dx + 1, cy + 1, dx + dw - 1, cy + dh - 1,
                            !unlocked ? 0xffd9c49c : selected ? 0xfffbe7bd : hover ? 0xffffebbc : ROW);
                    String rankTag = rankC ? "Rank C" : "Lv 1";
                    String keyHint = ClientEvents.glyph(ClientEvents.DODGE);
                    String label = "[" + keyHint + "] "
                            + Component.translatableWithFallback(dm.translationKey(), dm.title()).getString();
                    int tagW = font.width(rankTag) + 6;
                    if (!unlocked) {
                        lockIcon(g, dx + 4, cy + 3, false);
                        g.drawString(font, MenuLayout.fit(label, dw - tagW - 18, font::width), dx + 15, cy + 4, MUTED, false);
                        g.drawString(font, rankTag, dx + dw - tagW, cy + 4, MUTED, false);
                        if (hover) tip = Component.literal("At Rank C your dodge becomes " + dm.title());
                    } else {
                        g.drawString(font, MenuLayout.fit(label, dw - tagW - 8, font::width), dx + 5, cy + 4, INK, false);
                        g.drawString(font, rankTag, dx + dw - tagW, cy + 4, selected ? accent : MUTED, false);
                        if (hover) tip = Component.literal(dm.title() + " · " + meta(dm));
                    }
                }
                cy += dh + 4;
            }
        }
        // 3. Known moves (starters + learned), 2 columns, scroll with the wheel.
        var known = list(loadoutTag(), "known");
        if (known.isEmpty()) for (var m : school.starterDefs()) known.add(m.id());
        // Step 2.10: full forms never take a slot (they live on V and in the Forms tab), so no card for them here.
        var cardIds = new ArrayList<String>();
        for (String id : editing == null ? known : list(formLoadout(), "choices")) {
            MoveDef km = MagicKits.def(id);
            if (km != null && !FormSlots.isFullForm(km)) cardIds.add(id);
        }
        var powerLines = (editing == null ? state() : formLoadout()).getCompound("move_power");
        int cols = compact ? 1 : 2, cgap = 6, ch = powerLines.isEmpty() ? 24 : 34;
        int cw = (room - cgap * (cols - 1)) / cols;
        int hintH = 11;
        int rowsRoom = Math.max(1, (bottom - 4 - hintH - cy + 3) / (ch + 3));
        cardRowsTotal = (cardIds.size() + cols - 1) / cols;
        cardRowsShown = rowsRoom;
        cardScroll = Math.clamp(cardScroll, 0, Math.max(0, cardRowsTotal - rowsRoom));
        for (int i = cardScroll * cols; i < cardIds.size(); i++) {
            int row = i / cols - cardScroll, col = i % cols;
            if (row >= rowsRoom) break;
            MoveDef m = MagicKits.def(cardIds.get(i));
            if (m == null) continue;
            int kx = left + col * (cw + cgap), ky = cy + row * (ch + 3);
            int inSlot = -1;
            for (int sIdx = 0; sIdx < editable; sIdx++) if (m.id().equals(draft[sIdx])) inSlot = sIdx;
            String onlyIn = formOf(m);
            boolean picked = m.id().equals(pickedMove);
            boolean hover = mx >= kx && mx < kx + cw && my >= ky && my < ky + ch;
            g.fill(kx, ky, kx + cw, ky + ch, picked ? accent : FRAME);
            g.fill(kx + 1, ky + 1, kx + cw - 1, ky + ch - 1, picked ? 0xfffbe7bd : hover ? 0xffffebbc : ROW);
            g.fill(kx + 2, ky + 2, kx + 4, ky + ch - 2, accent);
            String name = Component.translatableWithFallback(m.translationKey(), m.title()).getString();
            String badge = inSlot >= 0 ? "Slot " + (inSlot + 1) : onlyIn != null ? quickDraw(m) ? MenuLayout.fit(onlyIn, cw / 2, font::width) : "Form only"
                    : m.signature() ? "Signature" : MagicChoiceScreen.role(m);
            g.drawString(font, MenuLayout.fit(name, cw - 16 - font.width(badge) - 6, font::width), kx + 8, ky + 3, INK, false);
            g.drawString(font, badge, kx + cw - 5 - font.width(badge), ky + 3, inSlot >= 0 ? accent : MUTED, false);
            // Step 2.11 mastery: the move's level (1-5), the cost it lowers, and uses to the next level in the tooltip.
            int uses = state().getCompound("uses").getInt(m.id());
            int level = com.arcaneguilds.magic.progress.Mastery.level(uses);
            String line = meta(m, com.arcaneguilds.magic.progress.Mastery.cost(m.cost(), level), level);
            String marks = com.arcaneguilds.magic.progress.Mastery.label(level);
            g.drawString(font, marks, kx + 8, ky + 13,
                    level >= com.arcaneguilds.magic.progress.Mastery.MAX_LEVEL ? 0xff7a5008 : level > 1 ? accent : MUTED, false);
            int starW = font.width(marks) + 4;
            // Step 2.8 (Evan's pick 5): the move this one grows into, with a bar to the growing star.
            String child = growChild(m, known);
            int arrowW = 0;
            if (child != null) {
                String arrow = "→ " + child;
                arrow = MenuLayout.fit(arrow, Math.max(30, (cw - 14 - starW) / 2), font::width);
                arrowW = font.width(arrow) + 6;
                g.drawString(font, arrow, kx + cw - 5 - font.width(arrow), ky + 13, accent, false);
                int need = com.arcaneguilds.magic.progress.Mastery.usesFor(
                        com.arcaneguilds.magic.MoveGrowth.growsAt(MagicKits.active(), m.id()));
                int bx0 = kx + 8, bx1 = kx + cw - 5;
                g.fill(bx0, ky + ch - 3, bx1, ky + ch - 2, 0xffc9ad7c);
                g.fill(bx0, ky + ch - 3, bx0 + (int) ((bx1 - bx0) * Math.min(1.0, uses / (double) need)), ky + ch - 2, accent);
            }
            FitText.line(g, font, line, kx + 8 + starW, ky + 13, cw - 14 - starW - arrowW, MUTED);
            String power = powerLines.getString(m.id());
            if (!power.isEmpty()) {
                g.drawString(font, MenuLayout.fit(power, cw - 16, font::width), kx + 8, ky + 23, MUTED, false);
            }
            int next = com.arcaneguilds.magic.progress.Mastery.toNext(uses);
            String grow = growHint(m, uses, child);
            if (hover) tip = Component.literal(name + ": " + line + " · " + uses + (uses == 1 ? " use" : " uses")
                    + (next > 0 ? ", " + next + " to Lv " + (level + 1) + com.arcaneguilds.magic.progress.Mastery.nextLevelGain(m, level) : ", fully mastered") + (grow.isEmpty() ? "" : " · " + grow)
                    + (m.damage() > 0 && com.arcaneguilds.magic.Power.config().monsterBonus() > 1 ? " · Ordinary monsters and the practice dummy take "
                            + Math.round(com.arcaneguilds.magic.Power.config().monsterBonus()) + " times the damage shown here" : "")
                    + (onlyIn == null ? "" : " · Only works in " + onlyIn)
                    + (power.isEmpty() ? "" : " · " + power));
            final String id = m.id();
            if (editing == null && onlyIn != null) continue; // set it in its form's loadout
            clicks.add(new Click(kx, ky, cw, ch, () -> {
                if (pickedSlot >= 0) {
                    putInSlot(pickedSlot, id);
                    pickedSlot = -1;
                } else pickedMove = id.equals(pickedMove) ? null : id;
            }));
        }
        if (cardRowsTotal > rowsRoom) {
            String more = "Scroll for more (" + (cardScroll + 1) + "/" + (cardRowsTotal - rowsRoom + 1) + ")";
            g.drawString(font, more, left + room - font.width(more), bottom - 3 - hintH + 2, MUTED, false);
        }
        // 4. One hint line: a problem, where to swap, or how many moves are left to learn.
        String problem = draftProblem();
        var def = MagicKits.active().schools().get(school.id);
        int pool = def == null ? 0 : (int) def.poolMoves().stream().filter(id -> {
            MoveDef km = MagicKits.def(id);
            return km != null && !com.arcaneguilds.magic.LoadoutRules.isFormOnly(km);
        }).count();
        int learnedPool = Math.max(0, (int) known.stream().filter(id -> {
            MoveDef km = MagicKits.def(id);
            return km != null && !com.arcaneguilds.magic.LoadoutRules.isFormOnly(km);
        }).count() - school.starterDefs().size());
        String hint = problem != null ? problem
                : !swap ? "Change moves at a Loadout Lacrima, such as the one in your guild hall. Practice works anywhere."
                : pickedMove != null ? "Now click a slot for it."
                : pickedSlot >= 0 ? "Click a move for slot " + (pickedSlot + 1) + ", or Clear slot."
                : draftDirty ? "Not saved yet: press Save loadout."
                // Never name the future pool (Evan, Dec 6): only how many moves are left to learn.
                : itemsOnly() ? nextOpening(editForm) : learnLine(pool - learnedPool);
        int room2 = cardRowsTotal > rowsRoom ? room - font.width("Scroll for more (9/9)") - 8 : room;
        FitText.line(g, font, hint, left, bottom - 3 - hintH + 2, room2, problem != null ? 0xffa02a2a : MUTED);
        return tip;
    }

    /** Holder items: what the item in the tab opens next, and how. */
    private String nextOpening(String item) {
        var def = MagicKits.active().schools().get(state().getString("school"));
        var entry = def == null ? null : def.arsenalEntry(item);
        if (entry == null) return "Draw an item to cast: every spell of this magic sits on one.";
        var spells = com.arcaneguilds.magic.ItemKits.spells(MagicKits.active(), entry);
        var known = list(loadoutTag(), "known");
        for (int i = 0; i < spells.size(); i++) if (!known.contains(spells.get(i).id()))
            return name(spells.get(i)) + " opens at item level " + com.arcaneguilds.magic.HolderItems.opensAt(i)
                    + ", or sooner with a Spell Scroll.";
        return "Every spell of this item is open.";
    }

    private void drawChipArrow(GuiGraphics g, int ax, int ay, int aw, String glyph, boolean enabled, int mx, int my, Runnable action) {
        boolean hover = enabled && mx >= ax && mx < ax + aw && my >= ay && my < ay + 10;
        g.fill(ax, ay, ax + aw, ay + 10, enabled ? FRAME : 0xffb8a07a);
        g.fill(ax + 1, ay + 1, ax + aw - 1, ay + 9, enabled ? (hover ? 0xffffebbc : ROW) : 0xffe2cfa8);
        g.drawString(font, glyph, ax + (aw - font.width(glyph)) / 2, ay + 1, enabled ? INK : 0xff786040, false);
        if (enabled) clicks.add(new Click(ax, ay, aw, 10, action));
    }

    /** Step 2.9: a loadout chip's label: "Normal" or the form's name. */
    private String chipLabel(String formId) {
        if (formId.isEmpty()) return "Normal";
        var per = loadoutTag().getCompound("forms").getCompound(formId);
        if (per.getBoolean("item")) return MenuLayout.fit(per.getString("title"), 70, font::width);
        MoveDef f = MagicKits.def(formId);
        return f == null ? formId : MenuLayout.fit(name(f), 70, font::width);
    }

    private int chipLabelWidth(String formId) {
        return font.width(chipLabel(formId)) + 8;
    }

    /** Step 2.8: the not-yet-learned move that {@code m} grows into (its display name), or null. */
    private static String growChild(MoveDef m, List<String> known) {
        var catalog = MagicKits.active();
        if (com.arcaneguilds.magic.MoveGrowth.growsAt(catalog, m.id()) <= 0) return null;
        for (String c : com.arcaneguilds.magic.MoveGrowth.children(catalog, m.id())) {
            if (known.contains(c)) continue;
            MoveDef cd = MagicKits.def(c);
            if (cd != null) return Component.translatableWithFallback(cd.translationKey(), cd.title()).getString();
        }
        return null;
    }

    /** "Grows into Lance at Lv 2 (50 uses to go)" for the tooltip, or "" when nothing is left to grow. */
    private static String growHint(MoveDef m, int uses, String child) {
        if (child == null) return "";
        int at = com.arcaneguilds.magic.MoveGrowth.growsAt(MagicKits.active(), m.id());
        int left = Math.max(0, com.arcaneguilds.magic.progress.Mastery.usesFor(at) - uses);
        return "Grows into " + child + " at " + com.arcaneguilds.magic.progress.Mastery.label(at)
                + (left > 0 ? " (" + left + (left == 1 ? " use" : " uses") + " to go)" : "");
    }

    static String learnLine(int left) {
        return left <= 0 ? "Every move of this magic learned." : left == 1 ? "1 more move to learn." : left + " more moves to learn.";
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == Tab.ARMOUR && armourMaxScroll > 0) {
            armourScroll = Math.clamp(armourScroll - (int) Math.signum(sy), 0, armourMaxScroll);
            return true;
        }
        if (tab == Tab.LOOK && LookTab.maxScroll > 0) {
            LookTab.scroll = Math.clamp(LookTab.scroll - (int) Math.signum(sy) * 20, 0, LookTab.maxScroll);
            return true;
        }
        if (tab == Tab.QUESTS) {
            QuestBook.listScroll = Math.max(0, QuestBook.listScroll - (int) Math.signum(sy));
            return true;
        }
        if (tab == Tab.GUIDE) return GuideTab.scrolled(mx, sy);
        if (tab == Tab.RECORDS && recordsMaxScroll > 0) {
            recordsScroll = Math.clamp(recordsScroll - (int) Math.signum(sy) * 20, 0, recordsMaxScroll);
            return true;
        }
        if (tab == Tab.TECHNIQUES && cardRowsTotal > cardRowsShown) {
            cardScroll = Math.clamp(cardScroll - (int) Math.signum(sy), 0, cardRowsTotal - cardRowsShown);
            return true;
        }
        if (tab == Tab.FORMS && powerUpPage && powerUpRows > powerUpVisible) {
            powerUpScroll = Math.clamp(powerUpScroll - (int) Math.signum(sy), 0, powerUpRows - powerUpVisible);
            return true;
        }
        if (tab == Tab.FORMS && formsMaxScroll > 0) {
            formsScroll = Math.clamp(formsScroll - (int) Math.signum(sy) * 18, 0, formsMaxScroll);
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private Component forms(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, school.title().getString() + " forms");
        int left = x + 16, room = w - 32, cy = top2;
        var catalog = MagicKits.active();
        var powers = catalog.powerUps().entrySet().stream().filter(e -> e.getValue().matches(school.id)).toList();
        powerUpRows = 0;
        if (!powers.isEmpty()) {
            var page = Component.translatable(powerUpPage ? "powerup.arcaneguilds.forms_page" : "powerup.arcaneguilds.menu");
            int width = font.width(page) + 10;
            int bx = left + room - width;
            g.fill(bx, top + 2, bx + width, top + 13, ROW);
            g.drawString(font, page, bx + 5, top + 4, INK, false);
            clicks.add(new Click(bx, top + 2, width, 11, () -> powerUpPage = !powerUpPage));
            if (powerUpPage) return powerUpCards(g, school, powers, left, cy, room, bottom, mx, my);
        }
        // Equipped transformation, as the server last sent it (falls back to the starter form).
        String equippedId = state().getCompound("forms").getString("equipped");
        List<MoveDef> held = new ArrayList<>(), attacks = new ArrayList<>();
        for (var m : school.starterDefs()) {
            if (FormSlots.isHeldForm(m)) held.add(m);
            else if (KnownBehaviors.FORM.equals(m.behavior().type())) attacks.add(m);
        }
        List<MoveDef> options = new ArrayList<>();
        // Step 2.6: the server sends the choices for the loadout the mage carries now.
        var serverOptions = state().getCompound("forms").getList("options", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < serverOptions.size(); i++) {
            MoveDef m = catalog.move(serverOptions.getString(i));
            if (m != null && !options.contains(m)) options.add(m);
        }
        if (equippedId.isEmpty() && !options.isEmpty()) equippedId = options.getFirst().id();
        Component tip = null;
        var full = SchoolMenu.fullForms(school);
        var schoolDef = catalog.schools().get(school.id);
        var collectedSouls = new ArrayList<com.arcaneguilds.magic.kit.ArsenalEntry>();
        var soulFullFormIds = new java.util.HashSet<String>();
        if (schoolDef != null) {
            for (String id : list(state().getCompound("arsenal"), "entries")) {
                var e = schoolDef.arsenalEntry(id);
                if (e != null && e.isSoul()) {
                    collectedSouls.add(e);
                    soulFullFormIds.add(e.fullForm());
                }
            }
        }
        var baseOptions = options.stream().filter(m -> !soulFullFormIds.contains(m.id())).toList();
        int viewTop = top2;
        int viewBottom = bottom - 4;
        formsMaxScroll = 0;
        cy = viewTop - formsScroll;
        g.enableScissor(x + 10, viewTop, x + w - 10, viewBottom);
        // Step 4.2 (Evan, Dec 18: "every transformation besides the movement forms needs to be H"): pick the
        // partial form H takes, or let H take the full form.
        String hold = state().getCompound("forms").getString("hold");
        var holdOptions = state().getCompound("forms").getList("hold_options", net.minecraft.nbt.Tag.TAG_STRING);
        if (!holdOptions.isEmpty()) {
            String formKey = ClientEvents.glyph(ClientEvents.EXIT);
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Partial transformation · pick one, " + formKey + " transforms, "
                        + formKey + " again lets go", room, font::width), left, cy, MUTED, false);
            cy += 11;
            for (int i = 0; i < holdOptions.size(); i++) {
                MoveDef m = catalog.move(holdOptions.getString(i));
                if (m == null) continue;
                boolean on = m.id().equals(hold);
                if (cy + 24 > viewTop && cy < viewBottom)
                    formCard(g, m, left, cy, room, on ? "On " + formKey : "Put on " + formKey, on, mx, my,
                            on ? null : () -> ClientPayloads.intent("hold_form", m.id()));
                cy += 27;
            }
            if (!baseOptions.isEmpty()) {
                boolean fullOn = FormSlots.FULL_PICK.equals(hold);
                String line = fullOn ? formKey + " takes your full transformation" : "Use " + formKey + " for the full transformation instead";
                if (cy + 10 > viewTop && cy < viewBottom) {
                    int lw = font.width(line) + 8;
                    g.fill(left, cy - 1, left + lw, cy + 10, fullOn ? accent : ROW);
                    g.drawString(font, line, left + 4, cy + 1, INK, false);
                    if (!fullOn && my >= viewTop && my < viewBottom)
                        clicks.add(new Click(left, cy - 1, lw, 11, () -> ClientPayloads.intent("hold_form", FormSlots.FULL_PICK)));
                }
                cy += 14;
            }
        }
        if (!baseOptions.isEmpty()) {
            // Step 2.10 (Evan, Dec 9): a full transformation never takes a spell slot. Equip one; V takes it.
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Full transformation · equip one, " + ClientEvents.glyph(ClientEvents.EXIT) + " transforms or lets go",
                        room, font::width), left, cy, MUTED, false);
            cy += 11;
            for (var m : baseOptions) {
                boolean on = m.id().equals(equippedId);
                if (cy + 24 > viewTop && cy < viewBottom) {
                    formCard(g, m, left, cy, room, on ? "Equipped" : "Equip", on, mx, my,
                            on ? null : () -> ClientPayloads.intent("equip_form", m.id()));
                }
                cy += 27;
                // Step 2.13 (Evan's pick 5): the form's own spells, up to four chips.
                if (cy + 10 > viewTop && cy < viewBottom) {
                    var own = com.arcaneguilds.magic.LoadoutRules.formSpells(catalog, m);
                    int n = com.arcaneguilds.magic.LoadoutRules.FULL_FORM_SPELLS, gap = 3;
                    int chipW = (room - 8 - gap * (n - 1)) / n;
                    for (int k = 0; k < n; k++) {
                        int cx0 = left + 8 + k * (chipW + gap);
                        if (k >= own.size()) break;
                        g.fill(cx0, cy - 1, cx0 + chipW, cy + 10, accent);
                        g.fill(cx0 + 1, cy, cx0 + chipW - 1, cy + 9, 0xfffbe7bd);
                        String label = name(own.get(k));
                        g.drawString(font, MenuLayout.fit(label, chipW - 6, font::width), cx0 + 3, cy + 1, INK, false);
                        if (my >= viewTop && my < viewBottom && mx >= cx0 && mx < cx0 + chipW && my >= cy - 1 && my < cy + 10)
                            tip = Component.literal(name(own.get(k)) + ": only casts in " + FormSlots.shortName(m));
                    }
                }
                cy += 13;
                if (on) {
                    if (cy + 10 > viewTop && cy < viewBottom) {
                        var spells = new ArrayList<String>();
                        for (String id : list(loadoutTag().getCompound("forms").getCompound(m.id()), "active")) {
                            MoveDef sm = MagicKits.def(id);
                            if (sm != null) spells.add(name(sm));
                        }
                        String line = "Its loadout: " + (spells.isEmpty() ? "your normal moves" : String.join(", ", spells))
                                + " · change it in Techniques";
                        g.drawString(font, MenuLayout.fit(line, room - 10, font::width), left + 8, cy - 1, INK, false);
                    }
                    cy += 11;
                }
            }
        } else if (!full.isEmpty() && collectedSouls.isEmpty()) {
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Full transformation · opens at Prestige I, then " + ClientEvents.glyph(ClientEvents.EXIT) + " transforms",
                        room, font::width), left, cy, MUTED, false);
            cy += 12;
        }
        // Step 3.10: collected Take Over souls show both their partial (G) and full (V) spells.
        if (!collectedSouls.isEmpty()) {
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Collected souls · " + ClientEvents.glyph(ClientEvents.ITEM)
                        + " draws partial, " + ClientEvents.glyph(ClientEvents.EXIT) + " enters full form",
                        room, font::width), left, cy, MUTED, false);
            cy += 11;
            int prestige = Math.max(0, state().getInt("prestige"));
            for (var soul : collectedSouls) {
                MoveDef fullMove = catalog.move(soul.fullForm());
                if (fullMove == null) continue;
                boolean canEquip = options.contains(fullMove);
                boolean on = canEquip && fullMove.id().equals(equippedId);
                if (cy + 24 > viewTop && cy < viewBottom) {
                    String btn = canEquip ? (on ? "Equipped" : "Equip")
                            : "Prestige " + MageRank.prestigeRoman(FormSlots.prestigeFor(fullMove));
                    formCard(g, fullMove, left, cy, room, btn, on, mx, my,
                            canEquip && !on ? () -> ClientPayloads.intent("equip_form", fullMove.id()) : null);
                }
                cy += 27;
                var partialSpells = com.arcaneguilds.magic.ItemKits.spells(catalog, soul);
                if (!partialSpells.isEmpty()) {
                    if (cy + 11 > viewTop && cy < viewBottom) {
                        g.drawString(font, "Partial", left + 8, cy + 1, MUTED, false);
                        int labelOff = font.width("Partial") + 14;
                        int gap = 3, n = partialSpells.size();
                        int chipW = Math.min(120, Math.max(40, (room - labelOff - gap * (n - 1)) / n));
                        for (int k = 0; k < n; k++) {
                            int cx0 = left + labelOff + k * (chipW + gap);
                            var pm = partialSpells.get(k);
                            g.fill(cx0, cy - 1, cx0 + chipW, cy + 10, FRAME);
                            g.fill(cx0 + 1, cy, cx0 + chipW - 1, cy + 9, ROW);
                            g.drawString(font, MenuLayout.fit(name(pm), chipW - 6, font::width), cx0 + 3, cy + 1, INK, false);
                            if (my >= viewTop && my < viewBottom && mx >= cx0 && mx < cx0 + chipW && my >= cy - 1 && my < cy + 10)
                                tip = Component.literal(name(pm) + ": casts with " + soul.title() + " drawn ("
                                        + ClientEvents.glyph(ClientEvents.ITEM) + ")");
                        }
                    }
                    cy += 12;
                }
                var own = com.arcaneguilds.magic.LoadoutRules.formSpells(catalog, fullMove);
                if (cy + 11 > viewTop && cy < viewBottom) {
                    g.drawString(font, "Full", left + 8, cy + 1, MUTED, false);
                    int labelOff = font.width("Partial") + 14;
                    int n = com.arcaneguilds.magic.LoadoutRules.FULL_FORM_SPELLS, gap = 3;
                    int chipW = Math.max(30, (room - labelOff - gap * (n - 1)) / n);
                    for (int k = 0; k < n; k++) {
                        int cx0 = left + labelOff + k * (chipW + gap);
                        if (k >= own.size()) break;
                        g.fill(cx0, cy - 1, cx0 + chipW, cy + 10, accent);
                        g.fill(cx0 + 1, cy, cx0 + chipW - 1, cy + 9, 0xfffbe7bd);
                        String label = name(own.get(k));
                        g.drawString(font, MenuLayout.fit(label, chipW - 6, font::width), cx0 + 3, cy + 1, INK, false);
                        if (my >= viewTop && my < viewBottom && mx >= cx0 && mx < cx0 + chipW && my >= cy - 1 && my < cy + 10)
                            tip = Component.literal(name(own.get(k)) + ": casts in " + FormSlots.shortName(fullMove));
                    }
                }
                cy += 13;
                if (on) {
                    if (cy + 10 > viewTop && cy < viewBottom) {
                        var spells = new ArrayList<String>();
                        for (String id : list(loadoutTag().getCompound("forms").getCompound(fullMove.id()), "active")) {
                            MoveDef sm = MagicKits.def(id);
                            if (sm != null) spells.add(name(sm));
                        }
                        String line = "Its loadout: " + (spells.isEmpty() ? "your normal moves" : String.join(", ", spells))
                                + " · change it in Techniques";
                        g.drawString(font, MenuLayout.fit(line, room - 10, font::width), left + 8, cy - 1, INK, false);
                    }
                    cy += 11;
                }
                if (prestige == 0) cy += 1;
            }
        }
        // Partial forms (Iron Bull, Satan Soul) and attack forms (Cat, Penguin) are spells in your slots.
        List<MoveDef> moveForms = new ArrayList<>(held);
        moveForms.addAll(attacks);
        if (!moveForms.isEmpty()) {
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Partial forms · spells, cast from your slots", room, font::width),
                        left, cy, MUTED, false);
            cy += 11;
        }
        for (var m : moveForms) {
            if (cy + 24 > viewTop && cy < viewBottom) formCard(g, m, left, cy, room, "Spell slot", false, mx, my, null);
            cy += 27;
        }
        int prestige = Math.max(0, state().getInt("prestige"));
        // Step 4.8: the Second Origin card, with the aura's Show / Hide toggle.
        {
            boolean open = state().getBoolean("second_origin");
            boolean auraHidden = state().getBoolean("aura_hidden");
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Second Origin · released at Prestige I", room, font::width),
                        left, cy, MUTED, false);
            cy += 11;
            if (cy + 26 > viewTop && cy < viewBottom) {
                g.fill(left, cy, left + room, cy + 24, FRAME);
                g.fill(left + 1, cy + 1, left + room - 1, cy + 23, ROW);
                g.fill(left + 1, cy + 1, left + 3, cy + 23, 0xffffd36b);
                int bx = left + room - 4;
                if (open) {
                    String btn = auraHidden ? "Show aura" : "Hide aura";
                    int bw = font.width(btn) + 14;
                    bx = left + room - bw - 4;
                    int by = cy + 4;
                    g.fill(bx, by, bx + bw, by + 16, auraHidden ? 0xffe0c090 : 0xffb8d8a8);
                    g.drawString(font, btn, bx + 7, by + 4, INK, false);
                    if (my >= viewTop && my < viewBottom)
                        clicks.add(new Click(bx, by, bw, 16, () -> ClientPayloads.intent("aura_toggle", "")));
                }
                String title = open ? "Second Origin · Released" : "Second Origin · Prestige I";
                String detail = open ? "+25% max Mana and regen · aura in combat" + (auraHidden ? " (hidden)" : "")
                        : "Reach Prestige I to release it: +25% max Mana and regen, and an aura";
                g.drawString(font, MenuLayout.fit(title, bx - left - 10, font::width), left + 7, cy + 3,
                        open ? INK : MUTED, false);
                g.drawString(font, MenuLayout.fit(detail, bx - left - 10, font::width), left + 7, cy + 13, MUTED, false);
            }
            cy += 28;
        }
        // Step 4.8b: Celestial spirit companions (one from Prestige I, two from Prestige III).
        if (school == School.CELESTIAL_SPIRIT) {
            int slots = state().getInt("spirit_slots");
            boolean out = state().getBoolean("spirit_out");
            var picks = state().getList("spirit_picked", net.minecraft.nbt.Tag.TAG_STRING);
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit(com.arcaneguilds.core.KeyText.local("Celestial spirits · draw a key with {key:swap_item} in battle and its spirit fights for you"),
                        room, font::width), left, cy, MUTED, false);
            cy += 11;
            int rows = Math.max(1, slots);
            for (int slot = 0; slot < rows; slot++) {
                if (cy + 26 > viewTop && cy < viewBottom) {
                    g.fill(left, cy, left + room, cy + 24, FRAME);
                    g.fill(left + 1, cy + 1, left + room - 1, cy + 23, ROW);
                    g.fill(left + 1, cy + 1, left + 3, cy + 23, 0xfff4d03f);
                    int bx = left + room - 4;
                    String key = slot < picks.size() ? picks.getString(slot) : "";
                    String name = key.isEmpty() ? (slot == 0 ? "No gate open" : "Second spirit · draw another key")
                            : spiritName(key) + (key.endsWith(":key_leo") ? " · opens his own gate" : "");
                    String detail = slots == 0 ? "Reach Prestige I to walk with a spirit (two at Prestige III)"
                            : key.isEmpty() ? com.arcaneguilds.core.KeyText.local("{key:swap_item} draws your next key; past the last, it puts them away")
                            : (out ? "Fighting beside you · Mana each second" : "Resting in the Spirit World")
                            + " · knocked out = 60 s rest";
                    g.drawString(font, MenuLayout.fit(name, bx - left - 10, font::width), left + 7, cy + 3,
                            slots > 0 ? INK : MUTED, false);
                    g.drawString(font, MenuLayout.fit(detail, bx - left - 10, font::width), left + 7, cy + 13, MUTED, false);
                }
                cy += 28;
            }
        }
        var exceed = com.arcaneguilds.magic.Exceeds.forSchool(school.id);
        // Playtest 0.9.7: "Lightning doesn't have a movement form", "we can't get into Meteor". It has a line here now,
        // with a lock until it opens.
        var travel = exceed != null ? null : com.arcaneguilds.magic.TravelModes.modeFor(school.id);
        if (travel != null) {
            boolean open = prestige >= com.arcaneguilds.magic.TravelModes.UNLOCK_PRESTIGE;
            String key = ClientEvents.glyph(ClientEvents.TRAVEL);
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Movement form · " + key + (travel.kind().held()
                        ? " starts it, " + key + " again stops" : " uses it"), room, font::width), left, cy, MUTED, false);
            cy += 11;
            if (cy + 10 > viewTop && cy < viewBottom) {
                String req = open ? "Ready" : "Prestige " + MageRank.prestigeRoman(com.arcaneguilds.magic.TravelModes.UNLOCK_PRESTIGE);
                int chipW = font.width(req) + 6;
                g.fill(left, cy - 1, left + room, cy + 10, open ? 0x40dcbd84 : 0x26000000);
                lockIcon(g, left + 1, cy, open);
                g.drawString(font, MenuLayout.fit(travel.title(), room - chipW - 14, font::width), left + 10, cy + 1,
                        open ? INK : MUTED, false);
                g.fill(left + room - chipW, cy - 1, left + room, cy + 10, open ? accent : 0xffb8a07a);
                g.drawString(font, req, left + room - chipW + 3, cy + 1, open ? 0xfffff3d6 : INK, false);
            }
            cy += 14;
        }
        if (exceed != null) {
            boolean exceedOpen = prestige >= com.arcaneguilds.magic.TravelModes.UNLOCK_PRESTIGE;
            boolean hidden = state().getBoolean("exceed_hidden");
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Exstallian companion · " + ClientEvents.formKey()
                        + " flies with Aera (Prestige II), " + ClientEvents.glyph(ClientEvents.DODGE) + " uses tap while carried",
                        room, font::width), left, cy, MUTED, false);
            cy += 11;
            if (cy + 26 > viewTop && cy < viewBottom) {
                g.fill(left, cy, left + room, cy + 24, FRAME);
                g.fill(left + 1, cy + 1, left + room - 1, cy + 23, ROW);
                g.fill(left + 1, cy + 1, left + 3, cy + 23, 0xff000000 | exceed.primaryRgb());
                String btn = hidden ? "Show" : "Hide";
                int bw = font.width(btn) + 14, bx = left + room - bw - 4, by = cy + 4;
                g.fill(bx, by, bx + bw, by + 16, hidden ? 0xffe0c090 : 0xffb8d8a8);
                g.drawString(font, btn, bx + 7, by + 4, INK, false);
                if (my >= viewTop && my < viewBottom) {
                    clicks.add(new Click(bx, by, bw, 16, () -> ClientPayloads.intent("exceed_toggle", "")));
                }
                String title = ExceedClient.own().nameOr(exceed.name()) + (exceedOpen ? " · Ready" : " · Prestige II");
                String detail = "Tap (" + ClientEvents.glyph(ClientEvents.DODGE) + "): " + exceed.tapName()
                        + (hidden ? " · Companion hidden" : "");
                g.drawString(font, MenuLayout.fit(title, bx - left - 10, font::width), left + 7, cy + 3,
                        exceedOpen ? INK : MUTED, false);
                g.drawString(font, MenuLayout.fit(detail, bx - left - 10, font::width), left + 7, cy + 13, MUTED, false);
            }
            cy += 28;
        }
        if (!full.isEmpty()) {
            cy += 2;
            if (cy + 10 > viewTop && cy < viewBottom)
                g.drawString(font, MenuLayout.fit("Full transformations · unlocked by Prestige",
                        room, font::width), left, cy, MUTED, false);
            cy += 11;
            int cols = room >= 300 && full.size() > 3 ? 2 : 1, gap = 8;
            int colW = (room - gap * (cols - 1)) / cols;
            for (int i = 0; i < full.size(); i++) {
                int col = i % cols, rowY = cy + (i / cols) * 12;
                if (rowY + 10 > viewTop && rowY < viewBottom) {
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
            }
            cy += ((full.size() + cols - 1) / cols) * 12;
        } else if (full.isEmpty() && options.isEmpty() && collectedSouls.isEmpty() && moveForms.isEmpty() && exceed == null) {
            for (String line : MenuLayout.wrap(school.title().getString()
                    + " has no transformations. Prestige I still unlocks your aura.", room, font::width)) {
                if (cy + 9 > viewTop && cy < viewBottom)
                    g.drawString(font, line, left, cy + 2, MUTED, false);
                cy += 10;
            }
        } else if (full.isEmpty() && collectedSouls.isEmpty() && exceed == null && cy + 9 > viewTop && cy < viewBottom) {
            g.drawString(font, MenuLayout.fit("No full transformation for this magic. Prestige I unlocks your aura.",
                    room, font::width), left, cy + 2, MUTED, false);
        }
        g.disableScissor();
        int totalH = (cy + formsScroll) - viewTop;
        formsMaxScroll = Math.max(0, totalH - (viewBottom - viewTop));
        formsScroll = Math.clamp(formsScroll, 0, formsMaxScroll);
        return tip;
    }

    private Component powerUpCards(GuiGraphics g, School school,
                                    List<java.util.Map.Entry<String, com.arcaneguilds.magic.kit.PowerUpDef>> powers,
                                    int x0, int y0, int room, int bottom, int mx, int my) {
        var st = state();
        var learned = new java.util.ArrayList<String>();
        var learnedTag = st.getList("powerup_learned", net.minecraft.nbt.Tag.TAG_STRING);
        for (int i = 0; i < learnedTag.size(); i++) learned.add(learnedTag.getString(i));
        boolean dresses = school == School.CELESTIAL_SPIRIT;
        var hint = Component.translatable(dresses ? "powerup.arcaneguilds.star_dress.hint" : "powerup.arcaneguilds.menu_hint", ClientEvents.glyph(ClientEvents.EXIT));
        g.drawString(font, MenuLayout.fit(hint.getString(), room, font::width), x0, y0, MUTED, false);
        y0 += 11;
        if (!dresses) {
            // Evan's pick 4 (Dec 13, round 2): when the once-a-day low-health feast is back.
            long feastLeft = minecraft == null || minecraft.level == null ? 0
                    : st.getLong("powerup_feast") - minecraft.level.getGameTime();
            var feast = feastLeft <= 0 ? Component.translatable("powerup.arcaneguilds.feast_ready")
                    : Component.translatable("powerup.arcaneguilds.feast_wait",
                            String.format(java.util.Locale.ROOT, "%dm %02ds", feastLeft / 1200, feastLeft / 20 % 60));
            g.drawString(font, MenuLayout.fit(feast.getString(), room, font::width), x0, y0,
                    feastLeft <= 0 ? 0xff3f6a1c : MUTED, false);
            y0 += 13;
        }
        int rowHeight = 43;
        powerUpRows = powers.size();
        powerUpVisible = Math.max(1, (bottom - y0 - 3) / rowHeight);
        powerUpScroll = Math.clamp(powerUpScroll, 0, Math.max(0, powerUpRows - powerUpVisible));
        Component tip = null;
        for (int i = powerUpScroll; i < Math.min(powerUpRows, powerUpScroll + powerUpVisible); i++) {
            var entry = powers.get(i);
            var id = entry.getKey();
            var def = entry.getValue();
            int y = y0 + (i - powerUpScroll) * rowHeight;
            int generation = st.getInt("slayer_generation");
            var lock = com.arcaneguilds.magic.PowerUps.lockReason(def, id, school.id, generation, st.getInt("level"),
                    Math.max(0, st.getInt("prestige")), learned);
            if (lock == null) lock = com.arcaneguilds.magic.StarDress.missing(id, list(st, "star_signs"));
            boolean equipped = id.equals(st.getString("powerup_equipped"));
            boolean selectable = lock == null && !equipped && st.getString("powerup_active").isEmpty();
            int tint = lock == null ? 0xff000000 | PowerUpVisuals.tint(def, school.id) : 0xff817a72;
            g.fill(x0, y, x0 + room, y + 40, lock == null ? ROW : 0x44a09080);
            g.fill(x0, y, x0 + 2, y + 40, tint);
            g.renderItem(PowerUpVisuals.icon(def), x0 + 5, y + 3);
            if (lock != null) g.fill(x0 + 5, y + 3, x0 + 21, y + 19, 0x80676565);
            int textX = x0 + 25;
            var name = PowerUpVisuals.title(id, def);
            var chip = lock != null ? Component.translatable("powerup.arcaneguilds.locked")
                    : Component.translatable(equipped ? "powerup.arcaneguilds.equipped" : "powerup.arcaneguilds.equip");
            int chipWidth = font.width(chip) + 12;
            int chipX = x0 + room - chipWidth - 4;
            g.fill(chipX, y + 3, chipX + chipWidth, y + 16, selectable ? 0xffe7bf74 : 0xffb8aa94);
            g.drawString(font, chip, chipX + 6, y + 6, selectable ? INK : MUTED, false);
            g.drawString(font, MenuLayout.fit(name.getString(), chipX - textX - 4, font::width),
                    textX, y + 4, lock == null ? INK : MUTED, false);
            var rank = def.minimumRank(generation);
            var drain = new java.text.DecimalFormat("0.#").format(def.drainPerSec());
            var resource = def.unlock().prestige() > 0
                    ? Component.translatable("powerup.arcaneguilds.cost_prestige",
                            com.arcaneguilds.magic.progress.MageRank.prestigeRoman(def.unlock().prestige()), def.startCost(), drain)
                    : def.unlock().level() > 0
                    ? Component.translatable("powerup.arcaneguilds.cost_level", def.minimumLevel(generation), def.startCost(), drain)
                    : Component.translatable("powerup.arcaneguilds.cost", rank.letter, def.startCost(), drain);
            g.drawString(font, MenuLayout.fit(resource.getString(), room - 29, font::width), textX, y + 15, MUTED, false);
            var effects = PowerUpVisuals.effects(def);
            var line = lock != null ? lock.getString() : effects.stream().map(Component::getString)
                    .collect(java.util.stream.Collectors.joining(" · "));
            g.drawString(font, MenuLayout.fit(line, room - 29, font::width), textX, y + 26, lock == null ? INK : MUTED, false);
            if (selectable) clicks.add(new Click(chipX, y + 3, chipWidth, 13,
                    () -> ClientPayloads.intent("powerup_equip", id)));
            if (mx >= x0 && mx < x0 + room && my >= y && my < y + 40 && font.width(line) > room - 29) {
                tip = Component.literal(line);
            }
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
        var formRole = com.arcaneguilds.magic.kit.MagicRole.of(m.behavior().text("role", null));
        String kind = FormSlots.isFullForm(m) ? "Full form · drains " + com.arcaneguilds.magic.Power.shown(drain) + " Mana/s"
                        + (formRole == com.arcaneguilds.magic.kit.MagicRole.NONE ? "" : " · " + formRole.label)
                : held ? "Partial form · drains " + com.arcaneguilds.magic.Power.shown(drain) + " Mana/s"
                : "Attack form · a strike, not a held form";
        int bw = font.width(button) + 14, bx = left + room - bw - 4, by = cy + 4;
        // Evan (Dec 24): every Take Over shows its creature, and what it does that the others don't.
        var creature = TakeOverWorn.card(m);
        var traits = com.arcaneguilds.magic.TakeOver.traits(m);
        if (creature != null && !traits.isEmpty()) kind = String.join(", ", traits);
        int textX = left + (creature == null ? 8 : 32);
        if (creature != null) TakeOverWorn.preview(g, left + 5, cy + 1, left + 29, cy + 23, creature, .88f);
        g.drawString(font, MenuLayout.fit(name, bx - textX - 4, font::width), textX, cy + 3, INK, false);
        g.drawString(font, MenuLayout.fit(kind, bx - textX - 4, font::width), textX, cy + 13, MUTED, false);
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

    private static Component gear(String key, Object... args) {
        return Component.translatable("armour.arcaneguilds." + key, args);
    }

    private Component armour(GuiGraphics g, int top, int bottom, int mx, int my) {
        var armour = state().getCompound("armour");
        String requip = armour.getString("requip");
        boolean mayEquip = requip.isEmpty() && armour.getBoolean("manage");
        int cy = panel(g, x + 8, top, x + w - 8, bottom, gear("heading", armour.getInt("defense"),
                PersonalBests.format(armour.getDouble("toughness"))).getString());
        int left = x + 15, room = w - 30;
        int slotWidth = room / Slot.values().length;
        Component tip = null;
        for (Slot slot : Slot.values()) {
            var row = armour.getCompound(slot.id());
            int sx = left + slot.ordinal() * slotWidth;
            boolean selected = slot == armourSlot;
            boolean hover = inside(mx, my, sx, cy, slotWidth - 3, 26);
            g.fill(sx, cy, sx + slotWidth - 3, cy + 26, selected ? accent : FRAME);
            g.fill(sx + 1, cy + 1, sx + slotWidth - 4, cy + 25, hover ? 0xffffebbc : selected ? STRIP : ROW);
            var label = gear("slot." + slot.id());
            String id = requip.isEmpty() ? row.getString("equipped") : requip;
            var title = id.isEmpty() ? gear("empty") : Armour.title(id);
            g.drawString(font, MenuLayout.fit(label.getString(), slotWidth - 12, font::width), sx + 4, cy + 4, INK, false);
            g.drawString(font, MenuLayout.fit(title.getString(), slotWidth - 12, font::width), sx + 4, cy + 15, MUTED, false);
            clicks.add(new Click(sx, cy, slotWidth - 3, 26, () -> {
                armourSlot = slot;
                armourScroll = 0;
            }));
            if (hover) tip = title.copy().append("\n").append(gear("piece", row.getInt("defense"),
                    PersonalBests.format(row.getDouble("toughness"))));
        }
        cy += 31;
        armourMaxScroll = 0;
        // Evan (Dec 20): FairyCraft armour can be shown on the body in its own 3D look (cosmetics still win).
        {
            boolean shown = armour.getCompound(armourSlot.id()).getBoolean("shown");
            Component label = gear("show." + (shown ? "on" : "off"), gear("slot." + armourSlot.id()));
            int bw = Math.min(room, font.width(label) + 12);
            boolean hover = inside(mx, my, left, cy, bw, 14);
            g.fill(left, cy, left + bw, cy + 14, hover ? 0xffffebbc : shown ? 0xffb8d8a8 : ROW);
            drawArmourText(g, label, left + 6, cy + 3, bw - 8, INK);
            String slotId = armourSlot.id();
            clicks.add(new Click(left, cy, bw, 14, () -> ClientPayloads.intent("gear_show", slotId)));
            if (hover) tip = gear("show.tip");
            var worn = armour.getCompound(armourSlot.id());
            if (worn.getString("equipped").isEmpty()) armourUpgrade = false;
            if (!worn.getString("equipped").isEmpty() && requip.isEmpty()) {
                String text = armourUpgrade ? "Back" : worn.getInt("up") == 0 ? "Upgrade" : "Upgrade +" + worn.getInt("up");
                smallButton(g, left + bw + 5, cy, font.width(text) + 14, text, true, mx, my, () -> armourUpgrade = !armourUpgrade);
            }
            String all = "Upgrades: " + com.arcaneguilds.magic.ArmourUpgrades.percent(armour.getInt("levels")) + "% less from monsters";
            if (armour.getInt("levels") > 0 && bw + 90 + font.width(all) < room)
                g.drawString(font, all, left + room - font.width(all), cy + 3, MUTED, false);
            cy += 18;
        }
        if (requip.isEmpty() && armourUpgrade) {
            var up = armourUpgrade(g, armour, left, cy, room, bottom, mx, my);
            return up == null ? tip : up;
        }
        if (!requip.isEmpty()) {
            int previewW = 64;
            int previewH = Math.min(62, Math.max(44, bottom - cy - 4));
            int px0 = left + room - previewW, py0 = cy;
            g.fill(px0, py0, left + room, py0 + previewH, FRAME);
            g.fill(px0 + 1, py0 + 1, left + room - 1, py0 + previewH - 1, ROW);
            RequipWorn.renderGuiPreview(g, px0, py0, left + room, py0 + previewH, requip);
            var title = gear("requipped", Armour.title(requip));
            var bonus = gear("bonus." + armour.getString("bonus"));
            int availW = Math.max(60, room - previewW - 8);
            int textW = Math.min(availW, Math.max(140, room * 45 / 100));
            drawArmourText(g, title, left, cy, availW, MUTED);
            int by = cy + 12;
            int hitW = Math.min(availW, font.width(title));
            for (String line : MenuLayout.wrap(bonus.getString(), textW, font::width)) {
                if (by + 9 > bottom - 4) break;
                g.drawString(font, line, left, by, INK, false);
                hitW = Math.max(hitW, font.width(line));
                by += 10;
            }
            if (inside(mx, my, left, cy, hitW, Math.max(24, by - cy))) tip = title.copy().append("\n").append(bonus);
            return tip;
        }

        var row = armour.getCompound(armourSlot.id());
        String equipped = row.getString("equipped");
        var choices = row.getList("choices", net.minecraft.nbt.Tag.TAG_COMPOUND);
        int visible = Math.max(0, (bottom - cy - 4) / 15);
        armourMaxScroll = Math.max(0, choices.size() + 1 - visible);
        armourScroll = Math.min(armourScroll, armourMaxScroll);
        for (int index = armourScroll; index < Math.min(choices.size() + 1, armourScroll + visible); index++) {
            var offer = index == 0 ? new CompoundTag() : choices.getCompound(index - 1);
            String id = offer.getString("id");
            boolean owned = id.isEmpty() || offer.getBoolean("owned");
            boolean active = id.equals(equipped);
            boolean eligible = offer.getInt("rating") <= armour.getInt("rating");
            int price = offer.getInt("price");
            boolean town = armour.getBoolean("town");
            boolean enabled = mayEquip && !active && eligible && (owned || town && state().getLong("jewel") >= price);
            Component title = id.isEmpty() ? gear("empty") : Armour.title(id);
            Component action = active ? gear("equipped") : !eligible ? gear("rating", offer.getInt("rating"))
                    : owned ? gear("equip") : town ? gear("buy", String.format(java.util.Locale.ROOT, "%,d", price)) : gear("town");
            // Step 4.7 (Evan, Dec 19): found and quest gear shows its rarity.
            String rarityName = offer.getString("rarity");
            var rarity = rarityName.isEmpty() ? null : com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.parse(rarityName);
            if (rarity != null) title = title.copy().withColor(rarity.color);
            int actionWidth = Math.min(room / 2, font.width(action) + 10);
            boolean hover = inside(mx, my, left, cy, room, 14);
            g.fill(left, cy, left + room, cy + 14, active ? STRIP : hover ? 0xffffebbc : ROW);
            if (enabled) g.fill(left + room - actionWidth, cy, left + room, cy + 14, STRIP);
            drawArmourText(g, title, left + 4, cy + 3, room - actionWidth - 7, INK);
            drawArmourText(g, action, left + room - actionWidth + 4, cy + 3, actionWidth - 7, MUTED);
            if (hover) tip = title.copy().append("\n").append(gear("piece", offer.getInt("defense"),
                    PersonalBests.format(offer.getDouble("toughness")))).append("\n")
                    .append(rarity == null ? action : gear("found_gear", rarity.label).copy().append(" · ").append(action));
            if (enabled) {
                String payload = armourSlot.id() + "," + id;
                clicks.add(new Click(left, cy, room, 14, () -> ClientPayloads.intent(
                        owned ? "armour_equip" : "armour_buy", payload)));
            }
            cy += 15;
        }
        return tip;
    }

    /** One worn piece: its level, what the next one costs, and from +5 its power. */
    private Component armourUpgrade(GuiGraphics g, CompoundTag armour, int left, int cy, int room, int bottom, int mx, int my) {
        var row = armour.getCompound(armourSlot.id());
        String set = row.getString("equipped"), slot = armourSlot.id();
        int level = row.getInt("up");
        var family = com.arcaneguilds.magic.ArmourUpgrades.family(set);
        Component tip = null;
        var cost = row.getIntArray("cost");
        if (cost.length == 4) {
            var have = armour.getCompound("materials");
            var wallet = state().getCompound("upgrades");
            var items = List.of(family.basic(), family.core(), com.arcaneguilds.world.edolas.lacrima.EdolasRegistry.LACRIMA_SHARD.get());
            int[] owned = {have.getInt(family.ids()[0]), have.getInt(family.ids()[1]), wallet.getInt("shards")};
            boolean can = true;
            int cx = left;
            for (int i = 0; i < 3; i++) {
                if (cost[i] == 0) continue;
                boolean enough = owned[i] >= cost[i];
                can &= enough;
                String text = owned[i] + "/" + cost[i];
                g.renderItem(new net.minecraft.world.item.ItemStack(items.get(i)), cx, cy);
                g.drawString(font, text, cx + 18, cy + 5, enough ? 0xff2f6a3a : 0xffa02c1c, false);
                if (inside(mx, my, cx, cy, 20 + font.width(text), 16)) {
                    var where = items.get(i).getDescription().copy();
                    tip = i == 2 ? where : where.append("\n").append(Component.translatable(
                            "item.arcaneguilds.boss_material." + family.name().toLowerCase(java.util.Locale.ROOT) + ".from"));
                }
                cx += 25 + font.width(text);
            }
            if (cost[3] > 0) {
                boolean enough = wallet.getLong("jewel") >= cost[3];
                can &= enough;
                g.drawString(font, String.format(java.util.Locale.ROOT, "%,d J", cost[3]), cx, cy + 5, enough ? 0xff2f6a3a : 0xffa02c1c, false);
            }
            if (minecraft != null && minecraft.player != null && minecraft.player.getAbilities().instabuild) can = true;
            String label = "Upgrade to +" + (level + 1);
            int bw = font.width(label) + 14;
            smallButton(g, left + room - bw, cy + 2, bw, label, can, mx, my, () -> ClientPayloads.intent("armour_up", slot));
            if (inside(mx, my, left + room - bw, cy + 2, bw, 13)) tip = Component.literal(level + 1 == 5 ? "A new look, and a power of your choice."
                    : level + 1 == 10 ? "An aura, and twice the power." : "Less damage from monsters. An upgrade never fails.");
            cy += 20;
        } else {
            g.drawString(font, Armour.title(set).copy().append(" +" + level + " is as strong as it gets."), left, cy + 2, INK, false);
            cy += 16;
        }
        if (level < 5) {
            if (cy + 9 < bottom - 3) drawArmourText(g, Component.literal("+5 gives it a new look and a power, +10 an aura."), left, cy, room, MUTED);
            return tip;
        }
        // the three powers side by side, and what the picked (or pointed at) one does
        var powers = com.arcaneguilds.magic.ArmourUpgrades.Power.values();
        var shown = com.arcaneguilds.magic.ArmourUpgrades.Power.parse(row.getString("power"));
        int wide = (room - 8) / powers.length;
        for (int i = 0; i < powers.length; i++) {
            var power = powers[i];
            int bx = left + i * (wide + 4);
            boolean on = power.id().equals(row.getString("power")), hover = inside(mx, my, bx, cy, wide, 13);
            g.fill(bx, cy, bx + wide, cy + 13, on ? accent : FRAME);
            g.fill(bx + 1, cy + 1, bx + wide - 1, cy + 12, on ? STRIP : hover ? 0xffffebbc : ROW);
            g.fill(bx + 1, cy + 1, bx + 5, cy + 12, 0xff000000 | power.color);
            g.drawString(font, power.title, bx + 9, cy + 3, INK, false);
            if (hover) {
                shown = power;
                tip = Component.literal(power.tells(com.arcaneguilds.magic.ArmourUpgrades.points(level))
                        + "\nPieces with the same power add up. Only against monsters. Change it whenever you like.");
            }
            if (!on) clicks.add(new Click(bx, cy, wide, 13, () -> ClientPayloads.intent("armour_power", slot + "|" + power.id())));
        }
        cy += 16;
        String about = shown == null ? "Pick a power for this piece." : shown.tells(com.arcaneguilds.magic.ArmourUpgrades.points(level));
        for (String line : MenuLayout.wrap(about, room, font::width)) {
            if (cy + 9 > bottom - 2) break;
            g.drawString(font, line, left, cy, MUTED, false);
            cy += 10;
        }
        return tip;
    }

    private void drawArmourText(GuiGraphics g, Component text, int x, int y, int room, int color) {
        g.drawString(font, MenuLayout.fit(text.getString(), room, font::width), x, y, color, false);
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private Component arsenal(GuiGraphics g, School school, int top, int bottom, int mx, int my) {
        var a = SchoolMenu.arsenal(school);
        var tag = state().getCompound("arsenal");
        int capacity = Math.clamp(tag.getInt("capacity"), 0, com.arcaneguilds.magic.ArsenalRules.MAX + startRoom());
        var ids = list(tag, "entries");
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, a.name() + " · " + ids.size() + " / " + capacity);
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
        // Step 2.7 shelf: collected entries framed in their rarity colour, empty slots up to the rank's
        // capacity, padlocks (with the rank that opens them) up to 16.
        var def = MagicKits.active().schools().get(school.id);
        var entries = new ArrayList<com.arcaneguilds.magic.kit.ArsenalEntry>();
        if (def != null) for (String id : ids) {
            var e = def.arsenalEntry(id);
            if (e != null) entries.add(e);
        }
        for (var e : entries) if (e.id().equals(openItem)) return itemPage(g, e, top, bottom, mx, my);
        boolean itemsOnly = def != null && def.itemsOnly();
        var carried = list(tag, "carried");
        if (itemsOnly) {
            if (shopPage) return shop(g, def, tag, ids, capacity, top, bottom, mx, my);
            smallButton(g, x + w - 8 - 44, top + 2, 38, "Shop", true, mx, my, () -> {
                shopPage = true;
                ClientPayloads.intent("state", "");   // are we beside Ingrid right now?
            });
        }
        entries.sort(java.util.Comparator
                .comparingInt((com.arcaneguilds.magic.kit.ArsenalEntry e) -> -e.rarity().ordinal())
                .thenComparing(com.arcaneguilds.magic.kit.ArsenalEntry::kind)
                .thenComparing(com.arcaneguilds.magic.kit.ArsenalEntry::title));
        Component tip = null;
        String hoverKey = "";
        int max = Math.max(com.arcaneguilds.magic.ArsenalRules.MAX + startRoom(), entries.size());
        int size = compact ? 18 : 22, gap = 4;
        int perRow = Math.max(1, Math.min(8, (room + gap) / (size + gap)));
        int rowsNeeded = (max + perRow - 1) / perRow;
        cy += 2;
        for (int i = 0; i < max; i++) {
            int row = i / perRow, col = i % perRow;
            int sx = left + col * (size + gap), sy = cy + row * (size + gap);
            if (sy + size > bottom - 14) break;
            boolean hover = mx >= sx && mx < sx + size && my >= sy && my < sy + size;
            var e = i < entries.size() ? entries.get(i) : null;
            if (e != null) {
                g.fill(sx, sy, sx + size, sy + size, e.rarity().color);
                g.fill(sx + 2, sy + 2, sx + size - 2, sy + size - 2, hover ? 0xffffebbc : 0xfff4e4c2);
                var icon = shelfIcon(e);
                var picture = ItemPictures.of(e.id());
                if (picture != null) g.blit(picture, sx + 2, sy + 2, size - 4, size - 4, 0, 0, 24, 24, 24, 24);
                else if (!icon.isEmpty()) g.renderItem(icon, sx + (size - 16) / 2, sy + (size - 16) / 2);
                else {
                    String initials = initials(e.title());
                    g.drawString(font, initials, sx + (size - font.width(initials)) / 2, sy + (size - 8) / 2, INK, false);
                }
                if (hover && e.id().contains(":key_")) hoverKey = e.id();
                // Step 2.14: an item with spells says which, and how to draw it.
                var spells = com.arcaneguilds.magic.ItemKits.spells(MagicKits.active(), e);
                if (!spells.isEmpty()) g.fill(sx + size - 5, sy + 1, sx + size - 1, sy + 5, accent);
                var up = com.arcaneguilds.magic.ItemUpgrades.read(state(), e.id());
                if (up.level() > 0) g.drawString(font, "+" + up.level(), sx + (carried.contains(e.id()) ? 11 : 3), sy + 3, 0xff7a5008, false);
                int place = carried.indexOf(e.id());
                if (place >= 0) {
                    g.fill(sx + 1, sy + 1, sx + 9, sy + 11, accent);
                    g.drawString(font, Integer.toString(place + 1), sx + 2, sy + 2, 0xfffff4dc, false);
                }
                if (e.weapon() != null || !spells.isEmpty() && !e.isSoul())
                    clicks.add(new Click(sx, sy, size, size, () -> openItem = e.id()));
                String weaponLevel = "";
                if (e.weapon() != null || !spells.isEmpty() && itemsOnly()) {
                    int lv = com.arcaneguilds.magic.progress.Mastery.level(state().getCompound("weapon_hits").getInt(e.id()));
                    String badge = Integer.toString(lv);
                    if (lv > 1) g.drawString(font, badge, sx + size - font.width(badge) - 2, sy + size - 9, INK, false);
                    weaponLevel = " · " + Component.translatable("weapon.arcaneguilds.level", lv).getString();
                }
                if (hover) {
                    var detail = Component.literal(e.title() + " · " + e.rarity().label
                            + (e.kind().isEmpty() ? "" : " · " + e.kind()) + weaponLevel);
                    var weapon = state().getCompound("weapon_stats").getCompound(e.id());
                    if (!weapon.isEmpty()) {
                        detail.append("\n").append(Component.translatable("weapon.arcaneguilds.stats",
                                com.arcaneguilds.magic.Power.shown(weapon.getDouble("damage")),
                                PersonalBests.format(weapon.getDouble("rate")),
                                PersonalBests.format(weapon.getDouble("reach"))));
                        if (!weapon.getString("perk").equals("none")) detail.append("\n").append(
                                Component.translatable("weapon.arcaneguilds.perk." + weapon.getString("perk")));
                    }
                    if (!e.source().isEmpty()) detail.append("\n" + e.source());
                    if (!spells.isEmpty()) detail.append("\n" + String.join(", ",
                            spells.stream().map(PlayerMenuScreen::name).toList()));
                    detail.append("\n").append(Component.translatable("weapon.arcaneguilds.draw",
                            ClientEvents.glyph(ClientEvents.ITEM)));
                    if (itemsOnly) detail.append(place >= 0 ? "\nYou carry it, place " + (place + 1) + "." : "\nNot carried.");
                    if (!e.isSoul()) detail.append(itemsOnly ? "\nClick to look at it, carry it or upgrade it."
                            : "\nClick to look at it and upgrade it.");
                    tip = detail;
                }
            } else if (i < capacity) {
                g.fill(sx, sy, sx + size, sy + size, FRAME);
                g.fill(sx + 1, sy + 1, sx + size - 1, sy + size - 1, 0xffe9d3a6);
                g.drawString(font, "?", sx + (size - font.width("?")) / 2, sy + (size - 8) / 2, 0xffb8a07a, false);
            } else {
                g.fill(sx, sy, sx + size, sy + size, 0xffb8a07a);
                g.fill(sx + 1, sy + 1, sx + size - 1, sy + size - 1, 0xffd9c49c);
                lockIcon(g, sx + size / 2 - 4, sy + 2, false);
                String r = com.arcaneguilds.magic.ArsenalRules.rankFor(i + 1 - startRoom());
                g.drawString(font, r, sx + (size - font.width(r)) / 2, sy + size - 9, MUTED, false);
                if (hover) tip = Component.literal("Opens at rank " + r);
            }
        }
        cy += rowsNeeded * (size + gap) + 2;
        // A one-line legend of the rarities, then where entries come from.
        int lx = left;
        for (var r : com.arcaneguilds.magic.kit.ArsenalEntry.Rarity.values()) {
            if (cy + 9 > bottom - 4) break;
            int lw = font.width(r.label);
            if (lx + 10 + lw > left + room) break;
            g.fill(lx, cy + 1, lx + 7, cy + 8, r.color);
            g.drawString(font, r.label, lx + 9, cy, MUTED, false);
            lx += 9 + lw + 8;
        }
        cy += 12;
        boolean anyItem = false;
        if (def != null) for (String id : ids) {
            var e = def.arsenalEntry(id);
            if (e != null && !com.arcaneguilds.magic.ItemKits.spells(MagicKits.active(), e).isEmpty()) anyItem = true;
        }
        String when = ids.isEmpty() ? "Nothing collected yet. " + (itemsOnly ? "Find items by exploring and in quests, or buy them in town."
                        : school.path == School.Path.TRANSFORMATION ? "Defeat monsters to take their souls."
                        : "Entries come from bosses, loot caches and quests.")
                : itemsOnly ? "You carry the numbered items: " + ClientEvents.glyph(ClientEvents.ITEM) + " draws the next one, Shift + "
                        + ClientEvents.glyph(ClientEvents.ITEM) + " the one before. Find more by exploring and in quests, or buy them from Ingrid."
                : anyItem ? "Marked items carry their own spells: press " + ClientEvents.glyph(ClientEvents.ITEM)
                        + " to draw one, and set its loadout in Techniques."
                : "Point at an entry to see what it is and where it comes from.";
        String drawnReq = "";
        if (def != null && School.SWORD_MAGIC.id.equals(school.id)) {
            String itemId = state().getString("item");
            String armReq = state().getCompound("armour").getString("requip");
            if (RequipModels.has(itemId)) drawnReq = itemId;
            else if (RequipModels.has(armReq)) drawnReq = armReq;
        }
        int textRoom = (drawnReq.isEmpty() && hoverKey.isEmpty()) ? room : Math.max(80, room - 64);
        if (!hoverKey.isEmpty()) {
            int pw = 56, ph = Math.min(48, Math.max(32, bottom - cy + 8));
            int px0 = left + room - pw, py0 = Math.max(top2, Math.min(cy - 8, bottom - ph - 3));
            g.fill(px0, py0, left + room, py0 + ph, FRAME);
            g.fill(px0 + 1, py0 + 1, left + room - 1, py0 + ph - 1, ROW);
            RequipWorn.renderSpiritPreview(g, px0, py0, left + room, py0 + ph,
                    com.arcaneguilds.magic.SpiritCompanion.spirit(hoverKey));
        } else if (!drawnReq.isEmpty()) {
            int pw = 56, ph = Math.min(48, Math.max(32, bottom - cy + 8));
            int px0 = left + room - pw, py0 = Math.max(top2, Math.min(cy - 8, bottom - ph - 3));
            g.fill(px0, py0, left + room, py0 + ph, FRAME);
            g.fill(px0 + 1, py0 + 1, left + room - 1, py0 + ph - 1, ROW);
            RequipWorn.renderGuiPreview(g, px0, py0, left + room, py0 + ph, drawnReq);
            if (cy + 9 <= bottom - 4) {
                g.drawString(font, MenuLayout.fit("Drawn: " + Armour.title(drawnReq).getString(), textRoom, font::width),
                        left, cy, accent, false);
                cy += 11;
            }
        }
        // On a short page the full hint would stop mid-sentence: say the keys only.
        if (itemsOnly && !ids.isEmpty() && cy + 10 * MenuLayout.wrap(when, textRoom, font::width).size() > bottom - 3)
            when = ClientEvents.glyph(ClientEvents.ITEM) + " draws the next item, Shift + " + ClientEvents.glyph(ClientEvents.ITEM) + " the one before.";
        for (String line : MenuLayout.wrap(when, textRoom, font::width)) {
            if (cy + 9 > bottom - 4) break;
            g.drawString(font, line, left, cy, MUTED, false);
            cy += 10;
        }
        return tip;
    }

    /** Holder items: the Arsenal tab shows Ingrid's stock instead of the shelf. */
    private boolean shopPage;

    /** Evan (Dec 24): Common and Uncommon items of the player's own magic, and one Rare a day, at the weapons market. */
    private Component shop(GuiGraphics g, com.arcaneguilds.magic.kit.SchoolDef def, CompoundTag tag, List<String> owned,
                           int capacity, int top, int bottom, int mx, int my) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Ingrid's weapons market");
        smallButton(g, x + w - 8 - 44, top + 2, 38, "Back", true, mx, my, () -> shopPage = false);
        int left = x + 16, room = w - 32, cy = top2;
        boolean open = tag.getBoolean("shop_open"), full = owned.size() >= capacity;
        long jewel = state().getLong("jewel");
        String line = !open ? "Buy these from Ingrid at the weapons market in the city. You have " + com.arcaneguilds.land.Jewels.amount(jewel) + "."
                : full ? "Your Arsenal is full. It grows with your rank."
                : "You have " + com.arcaneguilds.land.Jewels.amount(jewel) + ". The Rare one changes every day.";
        g.drawString(font, MenuLayout.fit(line, room, font::width), left, cy, open && full ? 0xffa02a2a : MUTED, false);
        cy += 13;
        Component tip = null;
        var stock = list(tag, "stock").stream().map(def::arsenalEntry).filter(java.util.Objects::nonNull).toList();
        int cols = compact ? 1 : 2, gap = 6, cw = (room - gap * (cols - 1)) / cols;
        int rows = (stock.size() + cols - 1) / cols;
        int rh = Math.clamp((bottom - 4 - cy) / Math.max(1, rows), 16, 25);
        for (int i = 0; i < stock.size(); i++) {
            var e = stock.get(i);
            int sx = left + i % cols * (cw + gap), sy = cy + i / cols * rh;
            if (sy + rh - 2 > bottom - 3) break;
            int price = com.arcaneguilds.land.HolderShop.price(e.rarity());
            boolean mine = owned.contains(e.id()), can = open && !mine && !full && jewel >= price;
            g.fill(sx, sy, sx + cw, sy + rh - 2, e.rarity().color);
            g.fill(sx + 2, sy + 1, sx + cw - 1, sy + rh - 3, ROW);
            var icon = shelfIcon(e);
            var picture = ItemPictures.of(e.id());
            int side = Math.min(18, rh - 4);
            if (picture != null) g.blit(picture, sx + 2, sy + (rh - 2 - side) / 2, side, side, 0, 0, 24, 24, 24, 24);
            else if (!icon.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(sx + 4, sy + (rh - 2 - 14) / 2f, 0);
                g.pose().scale(.875f, .875f, 1);
                g.renderItem(icon, 0, 0);
                g.pose().popPose();
            }
            int bw = 34, tx = sx + 21, tw = cw - 21 - bw - 8;
            String cost = mine ? "On your shelf" : com.arcaneguilds.land.Jewels.amount(price);
            if (rh >= 22) {
                g.drawString(font, MenuLayout.fit(e.title(), tw, font::width), tx, sy + 3, INK, false);
                g.drawString(font, MenuLayout.fit(e.rarity().label + " · " + cost, tw, font::width), tx, sy + 13, MUTED, false);
            } else g.drawString(font, MenuLayout.fit(e.title() + " · " + cost, tw, font::width), tx, sy + (rh - 10) / 2, INK, false);
            smallButton(g, sx + cw - bw - 4, sy + (rh - 2 - 13) / 2, bw, mine ? "Yours" : "Buy", can, mx, my,
                    () -> ClientPayloads.intent("item_buy", e.id()));
            if (inside(mx, my, sx, sy, cw - bw - 6, rh - 2)) tip = Component.literal(e.title() + " · " + e.rarity().label
                    + (e.source().isEmpty() ? "" : "\n" + e.source()) + "\n" + String.join(", ",
                    com.arcaneguilds.magic.ItemKits.spells(MagicKits.active(), e).stream().map(PlayerMenuScreen::name).toList()));
        }
        return tip;
    }

    /** The item whose page is open in the Arsenal tab ("" = the shelf). */
    private String openItem = "";

    /**
     * Evan (Dec 24): one sword, gun, card or key up close: its armour or spirit, what it can do, and its upgrades,
     * which never run out and lean one of three ways.
     */
    private Component itemPage(GuiGraphics g, com.arcaneguilds.magic.kit.ArsenalEntry e, int top, int bottom, int mx, int my) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, e.title());
        int left = x + 16, room = w - 32, cy = top2;
        Component tip = null;
        smallButton(g, x + w - 8 - 44, top + 2, 38, "Back", true, mx, my, () -> openItem = "");
        var carried = list(state().getCompound("arsenal"), "carried");
        int picW = Math.min(92, room / 3), picH = Math.max(40, Math.min(128, bottom - cy - (carried.isEmpty() ? 6 : 32)));
        if (!carried.isEmpty()) {
            // Holder items: which of the four carried places it takes; an item already there trades places.
            int by = cy + picH + 3, n = com.arcaneguilds.magic.HolderItems.CARRY, bw = (picW - (n - 1) * 2) / n;
            int at = carried.indexOf(e.id());
            g.drawString(font, MenuLayout.fit(at < 0 ? "Carry it as" : "Carried as", picW, font::width), left, by, MUTED, false);
            for (int i = 0; i < n; i++) {
                final int place = i;
                int bx = left + i * (bw + 2);
                smallButton(g, bx, by + 10, bw, Integer.toString(i + 1), i != at && i <= carried.size() - (at < 0 ? 0 : 1), mx, my,
                        () -> ClientPayloads.intent("item_carry", place + "|" + e.id()));
                if (inside(mx, my, bx, by + 10, bw, 13)) tip = Component.literal(i == at ? "It is here now."
                        : i < carried.size() ? "Takes the place of " + itemTitle(carried.get(i)) + "." : "An empty place.");
            }
        }
        g.fill(left, cy, left + picW, cy + picH, e.rarity().color);
        g.fill(left + 1, cy + 1, left + picW - 1, cy + picH - 1, ROW);
        String slug = e.id().substring(e.id().indexOf(':') + 1);
        if (slug.startsWith("key_")) RequipWorn.renderSpiritPreview(g, left, cy, left + picW, cy + picH,
                com.arcaneguilds.magic.SpiritCompanion.spirit(e.id()));
        else if (RequipModels.has(e.id())) RequipWorn.renderGuiPreview(g, left, cy, left + picW, cy + picH, e.id());
        else if (e.fullForm() != null && MagicKits.def(e.fullForm()) != null && TakeOverWorn.card(MagicKits.def(e.fullForm())) != null)
            TakeOverWorn.preview(g, left, cy, left + picW, cy + picH, TakeOverWorn.card(MagicKits.def(e.fullForm())), .85f);
        else {
            var icon = shelfIcon(e);
            var picture = ItemPictures.of(e.id());
            if (picture != null) g.blit(picture, left + picW / 2 - 24, cy + picH / 2 - 24, 48, 48, 0, 0, 24, 24, 24, 24);
            else if (!icon.isEmpty()) {
                g.pose().pushPose();
                g.pose().translate(left + picW / 2f - 24, cy + picH / 2f - 24, 0);
                g.pose().scale(3, 3, 1);
                g.renderItem(icon, 0, 0);
                g.pose().popPose();
            }
        }
        int tx = left + picW + 8, tw = room - picW - 8;
        var state = state();
        var up = com.arcaneguilds.magic.ItemUpgrades.read(state, e.id());
        boolean key = slug.startsWith("key_");
        g.drawString(font, MenuLayout.fit(e.rarity().label + " · upgrade +" + up.level(), tw, font::width), tx, cy, accent, false);
        cy += 12;
        var weapon = state.getCompound("weapon_stats").getCompound(e.id());
        if (!weapon.isEmpty()) {
            g.drawString(font, MenuLayout.fit(Component.translatable("weapon.arcaneguilds.stats",
                    com.arcaneguilds.magic.Power.shown(weapon.getDouble("damage") * up.damage(false)),
                    PersonalBests.format(weapon.getDouble("rate") * up.pace()),
                    PersonalBests.format(weapon.getDouble("reach"))).getString(), tw, font::width), tx, cy, INK, false);
            cy += 11;
        }
        var spells = com.arcaneguilds.magic.ItemKits.spells(MagicKits.active(), e);
        var known = list(loadoutTag(), "known");
        for (int i = 0; i < spells.size(); i++) {
            if (cy + 9 > bottom - 58) break;
            var m = spells.get(i);
            boolean closed = !carried.isEmpty() && !known.contains(m.id());
            String text = closed ? name(m) + ": opens at item level " + com.arcaneguilds.magic.HolderItems.opensAt(i)
                    : name(m) + ": " + meta(m);
            g.drawString(font, MenuLayout.fit(text, tw, font::width), tx, cy, closed ? MUTED : INK, false);
            if (closed && inside(mx, my, tx, cy, tw, 10)) tip = Component.literal(meta(m) + "\nOpens as you use this item, or sooner with a Spell Scroll.");
            cy += 10;
        }
        cy += 3;
        g.drawString(font, MenuLayout.fit("Upgrades make it", tw, font::width), tx, cy, MUTED, false);
        cy += 10;
        int bx = tx;
        for (var path : com.arcaneguilds.magic.ItemUpgrades.Path.values()) {
            String label = Character.toUpperCase(path.id().charAt(0)) + path.id().substring(1);
            int bw = Math.min((tw - 8) / 3, font.width(label) + 12);
            boolean on = up.path() == path, hover = mx >= bx && mx < bx + bw && my >= cy && my < cy + 13;
            g.fill(bx, cy, bx + bw, cy + 13, on ? accent : FRAME);
            g.fill(bx + 1, cy + 1, bx + bw - 1, cy + 12, on ? 0xfffbe7bd : hover ? 0xffffebbc : ROW);
            g.drawString(font, MenuLayout.fit(label, bw - 4, font::width), bx + (bw - Math.min(bw - 4, font.width(label))) / 2, cy + 3, INK, false);
            if (hover) tip = Component.literal(leanTip(path, key) + "\nChange it whenever you like. The levels stay.");
            if (!on) clicks.add(new Click(bx, cy, bw, 13, () -> ClientPayloads.intent("item_lean", e.id() + "|" + path.id())));
            bx += bw + 4;
        }
        cy += 17;
        for (String line : MenuLayout.wrap(leanNow(up, key), tw, font::width)) {
            if (cy + 9 > bottom - 26) break;
            g.drawString(font, line, tx, cy, MUTED, false);
            cy += 10;
        }
        cy = Math.min(cy + 2, bottom - 19);
        var wallet = state.getCompound("upgrades");
        int shards = com.arcaneguilds.magic.ItemUpgrades.shards(up.level());
        long jewel = wallet.getBoolean("bank") ? com.arcaneguilds.magic.ItemUpgrades.jewel(up.level()) : 0;
        boolean creative = minecraft != null && minecraft.player != null && minecraft.player.getAbilities().instabuild;
        boolean can = creative || wallet.getInt("shards") >= shards && wallet.getLong("jewel") >= jewel;
        String label = "Upgrade to +" + (up.level() + 1);
        int bw = font.width(label) + 14;
        smallButton(g, tx, cy, bw, label, can, mx, my, () -> ClientPayloads.intent("item_upgrade", e.id()));
        String cost = shards + " Lacrima Shards (you have " + wallet.getInt("shards") + ")" + (jewel > 0 ? ", " + jewel + " Jewel" : "");
        g.drawString(font, MenuLayout.fit(cost, tw - bw - 6, font::width), tx + bw + 6, cy + 3, can ? INK : MUTED, false);
        if (mx >= tx + bw && mx < tx + tw && my >= cy && my < cy + 13) tip = Component.literal(cost);
        return tip;
    }

    private String itemTitle(String id) {
        var def = MagicKits.active().schools().get(state().getString("school"));
        var e = def == null ? null : def.arsenalEntry(id);
        return e == null ? id : e.title();
    }

    private void smallButton(GuiGraphics g, int bx, int by, int bw, String label, boolean enabled, int mx, int my, Runnable action) {
        boolean hover = enabled && mx >= bx && mx < bx + bw && my >= by && my < by + 13;
        g.fill(bx, by, bx + bw, by + 13, enabled ? hover ? 0xff844922 : FRAME : 0xffb8a07a);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + 12, enabled ? hover ? 0xffffebbc : 0xffe7bf74 : 0xffe2cfa8);
        g.drawString(font, label, bx + (bw - font.width(label)) / 2, by + 3, enabled ? INK : 0xff786040, false);
        if (enabled) clicks.add(new Click(bx, by, bw, 13, action));
    }

    private static String leanTip(com.arcaneguilds.magic.ItemUpgrades.Path path, boolean key) {
        return switch (path) {
            case FASTER -> key ? "Its spirit strikes more often and its spells come back sooner."
                    : "It swings or shoots faster and its spells come back sooner.";
            case STRONGER -> key ? "Its spirit and its spells hit harder." : "Its hits and its spells do more damage.";
            case TOUGHER -> key ? "Its spirit has more health and you take less damage while you hold it."
                    : "You take less damage while you hold or wear it.";
        };
    }

    private static String leanNow(com.arcaneguilds.magic.ItemUpgrades.Upgrade up, boolean key) {
        if (up.level() == 0) return leanTip(up.path(), key);
        String now = switch (up.path()) {
            case FASTER -> percent(up.pace() - 1) + " faster, " + percent(up.damage(false) - 1) + " more damage";
            case STRONGER -> percent(up.damage(false) - 1) + " more damage";
            case TOUGHER -> percent(1 - up.taken(false)) + " less damage taken, " + percent(up.damage(false) - 1) + " more damage";
        };
        return "Now: " + now + (key ? ", spirit health +" + percent(up.spiritHealth() - 1) : "")
                + ". Against other mages it counts for less.";
    }

    private static String percent(double share) {
        double v = share * 100;
        return (v < 10 ? PersonalBests.format(Math.round(v * 10) / 10.0) : Long.toString(Math.round(v))) + "%";
    }

    /** Step 2.14 (Evan's pick 3): the item an Arsenal entry shows on the shelf, or empty for initials. */
    private static net.minecraft.world.item.ItemStack shelfIcon(com.arcaneguilds.magic.kit.ArsenalEntry e) {
        if (e.icon().isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY;
        var id = net.minecraft.resources.ResourceLocation.tryParse(e.icon());
        if (id == null || !net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id))
            return net.minecraft.world.item.ItemStack.EMPTY;
        return new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id));
    }

    /** "Snow Tiger" -> "ST", "Ape" -> "Ap". */
    static String initials(String title) {
        var words = title.trim().split("[\\s:-]+");
        if (words.length >= 2) return ("" + words[0].charAt(0) + words[1].charAt(0)).toUpperCase(java.util.Locale.ROOT);
        String w = words.length == 0 ? "?" : words[0];
        return w.length() <= 2 ? w : w.substring(0, 2);
    }

    private Component records(GuiGraphics g, int top, int bottom) {
        int top2 = panel(g, x + 8, top, x + w - 8, bottom, "Personal bests");
        var r = state().getCompound("records");
        var s = state();
        String[][] rows = {
            {PersonalBests.Kind.BIGGEST_HIT.label, com.arcaneguilds.magic.Power.shown(r.getFloat("biggest_hit"))},
            {PersonalBests.Kind.STRONGEST_STRUGGLE.label, PersonalBests.format(r.getFloat("strongest_struggle"))},
            {PersonalBests.Kind.CLASHES_MINUTE.label, Integer.toString(r.getInt("most_clashes_minute"))},
            {PersonalBests.Kind.BOSSES.label, Integer.toString(r.getInt("bosses_defeated"))},
            {PersonalBests.Kind.HIGHEST_LEVEL.label, Integer.toString(Math.max(Math.max(1, r.getInt("highest_level")), s.getInt("level")))},
            {"Clashes won", Integer.toString(s.getInt("clashes_won"))},
        };
        int left = x + 16, room = w - 32;
        int fullHeight = rows.length * 13 + UnisonRecords.height();
        recordsMaxScroll = Math.max(0, fullHeight - (bottom - top2 - 5));
        recordsScroll = Math.clamp(recordsScroll, 0, recordsMaxScroll);
        int cy = top2 - recordsScroll;
        g.enableScissor(left - 3, top2, left + room + 3, bottom - 5);
        for (int i = 0; i < rows.length; i++) {
            if ((i & 1) == 0) g.fill(left - 2, cy - 2, left + room + 2, cy + 10, 0x30dcbd84);
            String val = rows[i][1];
            g.drawString(font, MenuLayout.fit(rows[i][0], room - font.width(val) - 10, font::width), left, cy, INK, false);
            g.drawString(font, val, left + room - font.width(val), cy, INK, false);
            cy += 13;
        }
        UnisonRecords.draw(g, font, r.getCompound("raids"), s.getLong("unison_ready"), left, cy, room, INK, MUTED);
        g.disableScissor();
        return null;
    }

    /** "14 dmg · 8 Mana · 1 s cooldown"; forms say "Form" instead of a damage number. */
    static String meta(MoveDef m) {
        return meta(m, m.cost(), 1);
    }

    static String meta(MoveDef m, int cost) {
        return meta(m, cost, 1);
    }

    static String meta(MoveDef m, int cost, int level) {
        boolean form = KnownBehaviors.FORM.equals(m.behavior().type()) && m.damage() <= 0;
        String head = form ? "Form" : MagicChoiceScreen.moveDamageLabel(m);
        // Step 2.16: a rookie cooldown shows until the move reaches Level 3.
        // The real wait, with the spell's category and your own progress counted in.
        int cd = com.arcaneguilds.magic.balance.FairFights.grownCooldown(m,
                com.arcaneguilds.magic.progress.Mastery.cooldownTicks(m, level),
                ClientPayloads.state.getInt("prestige"), Math.max(1, ClientPayloads.state.getInt("level")),
                com.arcaneguilds.magic.progress.StatPower.haste(
                        ClientPayloads.syncedStat(com.arcaneguilds.magic.progress.Stat.SPEED), m.school()));
        String tail = cd <= 0 ? "no cooldown" : PersonalBests.format(cd / 20.0) + " s cooldown";
        return head + " · " + com.arcaneguilds.magic.Power.shown(cost) + " Mana · " + tail;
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
        turning = button == 0 && tab == Tab.LOOK && LookTab.overModel(mx, my);
        return turning || super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!turning) return super.mouseDragged(mx, my, button, dx, dy);
        LookTab.turn += (float) dx * 1.6f;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        turning = false;
        return super.mouseReleased(mx, my, button);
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

    /** "arcaneguilds:key_canis_minor" -> "Canis Minor" (step 4.8b). */
    private static String spiritName(String key) {
        String slug = key.substring(key.indexOf(':') + 1).replaceFirst("^key_", "");
        var out = new StringBuilder();
        for (String w : slug.split("_")) {
            if (w.isEmpty()) continue;
            if (out.length() > 0) out.append(' ');
            out.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
        }
        return out.toString();
    }

}
