package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.Exceeds;
import com.arcaneguilds.magic.TravelModes;
import com.arcaneguilds.magic.client.fx.ExceedShapes;
import com.arcaneguilds.magic.cosmetic.ExceedLook;
import com.arcaneguilds.magic.cosmetic.GuildMark;
import com.arcaneguilds.magic.cosmetic.Wardrobe;
import com.arcaneguilds.magic.cosmetic.Wardrobe.Category;
import com.arcaneguilds.magic.cosmetic.Wardrobe.Entry;
import com.arcaneguilds.magic.cosmetic.Wardrobe.Part;
import com.arcaneguilds.magic.kit.ArmourCatalog.Slot;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The My Look page of the player menu (Evan, Dec 24: putting on cosmetics was "too complicated"). Your character on
 * the left, turned by dragging, and pictures on the right: one click wears a thing, a second click takes it off.
 * Every part has a Show/Hide switch that keeps what you picked, and one button hides or shows everything.
 */
final class LookTab {
    private LookTab() {}

    interface ClickSink {
        void add(int x, int y, int w, int h, Runnable action);
    }

    private static final int INK = PlayerMenuScreen.INK, MUTED = PlayerMenuScreen.MUTED, FRAME = PlayerMenuScreen.FRAME,
            STRIP = PlayerMenuScreen.STRIP, ROW = PlayerMenuScreen.ROW, SHEET = PlayerMenuScreen.SHEET,
            HOVER = 0xffffebbc, WORN = 0xfffce4ac, LOCKED = 0xffd7c6a4, ON = 0xffb8d8a8, OFF = 0xffd9b3a0;

    enum Section {
        MARK("Mark", Part.MARK),
        CAPES("Capes", Part.CAPE),
        OUTFITS("Outfits", Part.OUTFIT),
        ACCESSORIES("Extras", Part.ACCESSORY),
        ARMOUR("Armour", Part.ARMOUR),
        AURAS("Auras", null),
        SPELLS("Spells", null),
        PETS("Pets", null),
        EXCEED("Exstallian", null);

        final String label;
        final Part part;

        Section(String label, Part part) {
            this.label = label;
            this.part = part;
        }
    }

    static Section section = Section.MARK;
    private static ExceedPart part = ExceedPart.COAT;

    /** A part of an Exceed: what can be picked for it, and which colour is its own. Either can be missing. */
    private enum ExceedPart {
        COAT("Coat", null, ExceedLook.Tint.COAT), BELLY("Belly", null, ExceedLook.Tint.BELLY), EYES("Eyes", null, ExceedLook.Tint.EYES),
        PATTERN("Pattern", ExceedLook.Slot.PATTERN, ExceedLook.Tint.MARKING), WINGS("Wings", ExceedLook.Slot.WINGS, ExceedLook.Tint.WINGS),
        CLOTHES("Clothes", ExceedLook.Slot.OUTFIT, ExceedLook.Tint.CLOTHES), HAT("Hat", ExceedLook.Slot.HAT, ExceedLook.Tint.CLOTHES),
        FACE("Face", ExceedLook.Slot.FACE, null), NECK("Neck", ExceedLook.Slot.NECK, ExceedLook.Tint.CLOTHES);

        final String title;
        final ExceedLook.Slot slot;
        final ExceedLook.Tint tint;

        ExceedPart(String title, ExceedLook.Slot slot, ExceedLook.Tint tint) {
            this.title = title;
            this.slot = slot;
            this.tint = tint;
        }
    }

    /** The Exceed of the player's magic, or null: only Dragon Slayers have one. */
    private static Exceeds.ExceedDef exceed() {
        return Exceeds.forSchool(ClientPayloads.state.getString("school"));
    }
    static int scroll, maxScroll;
    /** How far the character has been turned, in degrees. */
    static float turn = -30;
    private static int modelX0, modelY0, modelX1, modelY1;

    // What one frame of drawing needs.
    private static GuiGraphics g;
    private static Font font;
    private static ClickSink clicks;
    private static int mx, my, accent, clipTop, clipBottom;
    private static Component tip;

    /** Turns the character so that this place on the body can be seen. */
    static void face(String spot) {
        turn = facing(spot);
    }

    static float facing(String spot) {
        var side = GuildMark.face(spot);
        return side == GuildMark.Face.RIGHT ? -70 : side == GuildMark.Face.LEFT ? 70 : side == GuildMark.Face.BACK ? 170 : -15;
    }

    static boolean overModel(double x, double y) {
        return x >= modelX0 && x < modelX1 && y >= modelY0 && y < modelY1;
    }

    static Component draw(GuiGraphics graphics, Font f, int x0, int top, int x1, int bottom, int mouseX, int mouseY,
                          int accentColour, int prestige, Runnable openDrawing, ClickSink sink) {
        g = graphics;
        font = f;
        clicks = sink;
        mx = mouseX;
        my = mouseY;
        accent = accentColour;
        tip = null;
        clipTop = Integer.MIN_VALUE;
        clipBottom = Integer.MAX_VALUE;

        var exceed = exceed();
        if (exceed == null && section == Section.EXCEED) section = Section.MARK;
        boolean companion = section == Section.EXCEED;
        var pet = section == Section.PETS ? petShown() : null;

        // Left: the character, and one button for everything.
        int modelW = Math.clamp((x1 - x0) / 4, 64, 112);
        modelX0 = x0;
        modelY0 = top;
        modelX1 = x0 + modelW;
        modelY1 = bottom - 19;
        g.fill(modelX0, modelY0, modelX1, modelY1, FRAME);
        g.fill(modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 1, SHEET);
        if (companion) ExceedClient.portrait(g, modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 11, turn, exceed.slug(), ExceedClient.own());
        else if (pet != null) PetFx.portrait(g, modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 11, turn, pet);
        else if (section == Section.SPELLS) StylePreview.draw(g, modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 1, WardrobeClient.picks().style());
        else character(modelX0 + 1, modelY0 + 1, modelX1 - 1, modelY1 - 11, turn, WardrobeClient.localLook());
        if (section != Section.SPELLS) centred("Drag to turn", modelX0, modelX1, modelY1 - 11, MUTED);
        boolean none = WardrobeClient.allHidden();
        boolean away = ClientPayloads.state.getBoolean("exceed_hidden");
        if (companion) button(x0, bottom - 16, modelW, 16, away ? "Show it" : "Hide it", away ? OFF : ROW,
                away ? "Let it hover beside you again." : "It still carries you when you fly.", () -> ClientPayloads.intent("exceed_toggle", ""));
        else if (section == Section.PETS) button(x0, bottom - 16, modelW, 16, PetFx.others() ? "Others: shown" : "Others: hidden", PetFx.others() ? ROW : OFF,
                "Whether you see other players' pets. It changes only your own screen.", () -> PetFx.setOthers(!PetFx.others()));
        else if (section == Section.SPELLS) button(x0, bottom - 16, modelW, 16, StyleFx.others() ? "Others: shown" : "Others: hidden", StyleFx.others() ? ROW : OFF,
                "Whether you see other players' spell styles. It changes only your own screen.", () -> StyleFx.setOthers(!StyleFx.others()));
        else button(x0, bottom - 16, modelW, 16, none ? "Show all" : "Hide all", none ? OFF : ROW,
                none ? "Show everything you picked again." : "Hide every part of your look. Your picks are kept.",
                () -> ClientPayloads.intent("look_hide", "all"));

        // Right: the parts, as tabs.
        int left = x0 + modelW + 6, room = x1 - left;
        g.fill(left - 2, top, x1, bottom, FRAME);
        g.fill(left - 1, top + 1, x1 - 1, bottom - 1, SHEET);
        left += 4;
        room -= 10;
        // Every tab gets its name's width and an equal share of what is left over; two rows where one is too narrow.
        var tabs = java.util.Arrays.stream(Section.values()).filter(t -> t != Section.EXCEED || exceed != null).toList();
        int need = tabs.size() * 8;
        for (Section s : tabs) need += font.width(s.label);
        int rows = need > room ? 2 : 1, each = (tabs.size() + rows - 1) / rows;
        for (int row = 0; row < rows; row++) {
            var line = tabs.subList(row * each, Math.min(tabs.size(), (row + 1) * each));
            int spare = room, bx = left, by = top + 4 + row * 16;
            for (Section s : line) spare -= font.width(s.label);
            int[] share = MenuLayout.tabWidths(spare, line.size());
            for (int i = 0; i < line.size(); i++) {
                Section s = line.get(i);
                int width = font.width(s.label) + share[i];
                button(bx, by, width - 2, 15, s.label, s == section ? 0xffe0b96d : ROW, null, () -> {
                    section = s;
                    scroll = 0;
                    if (s == Section.MARK) face(WardrobeClient.picks().markSpot());
                    else turn = s == Section.CAPES ? 150 : -25;
                });
                if (s == section) g.fill(bx + 1, by + 13, bx + width - 3, by + 14, accent);
                bx += width;
            }
        }

        int y = top + 7 + rows * 16;
        g.drawString(font, MenuLayout.fit(hint(), room - 62, font::width), left, y + 3, MUTED, false);
        if (section.part != null) {
            boolean shown = section == Section.ARMOUR ? WardrobeClient.armourShowing() : !WardrobeClient.hides(section.part);
            button(left + room - 56, y, 54, 13, shown ? "Shown" : "Hidden", shown ? ON : OFF,
                    shown ? "Click to hide it. Your pick is kept." : "Click to show it again.",
                    () -> ClientPayloads.intent("look_hide", section.part.name().toLowerCase(java.util.Locale.ROOT)));
        }

        clipTop = y + 16;
        clipBottom = bottom - 3;
        g.enableScissor(left - 2, clipTop, x1 - 2, clipBottom);
        int start = clipTop - scroll, end;
        var picks = WardrobeClient.picks();
        end = switch (section) {
            case MARK -> mark(left, start, room, picks, openDrawing);
            case CAPES -> cards(left, start, room, Category.CAPE, picks.cape(), prestige);
            case OUTFITS -> cards(left, start, room, Category.OUTFIT, picks.outfit(), prestige);
            case ACCESSORIES -> cards(left, start, room, Category.ACCESSORY, picks.accessory(), prestige);
            case ARMOUR -> armour(left, start, room);
            case AURAS -> {
                int next = heading(left, start, "Power-up aura");
                yield cards(left, next, room, Category.AURA_COLOUR, picks.auraColour(), prestige);
            }
            case SPELLS -> {
                var style = picks.style();
                int next = heading(left, start, "Colour");
                next = cards(left, next, room, Category.STYLE_COLOUR, style.colour(), prestige);
                next = heading(left, next + 2, "Magic circle");
                next = cards(left, next, room, Category.STYLE_CIRCLE, style.circle(), prestige);
                next = heading(left, next + 2, "Trail");
                next = cards(left, next, room, Category.STYLE_TRAIL, style.trail(), prestige);
                next = heading(left, next + 2, "Finishing burst");
                next = cards(left, next, room, Category.STYLE_BURST, style.burst(), prestige);
                next = heading(left, next + 2, "Grand entrance, when you arrive from a warp");
                next = cards(left, next, room, Category.STYLE_ENTRANCE, style.entrance(), prestige);
                next = heading(left, next + 2, "Gentle tint");
                yield cards(left, next, room, Category.SPELL_TINT, picks.spellTint(), prestige);
            }
            case EXCEED -> exceed(left, start, room, exceed, prestige);
            case PETS -> pets(left, start, room);
        };
        g.disableScissor();
        maxScroll = Math.max(0, end + scroll - clipBottom);
        scroll = Math.clamp(scroll, 0, maxScroll);
        if (maxScroll > 0) {
            int track = clipBottom - clipTop, bar = Math.max(12, track * track / (track + maxScroll));
            int by = clipTop + (track - bar) * scroll / maxScroll;
            g.fill(x1 - 4, clipTop, x1 - 2, clipBottom, STRIP);
            g.fill(x1 - 4, by, x1 - 2, by + bar, FRAME);
        }
        return tip;
    }

    private static String hint() {
        return switch (section) {
            case MARK -> WardrobeClient.guild().isEmpty() ? "Join a guild to wear its mark." : WardrobeClient.guild();
            case ARMOUR -> "What others see you wear.";
            case EXCEED -> "Changes how it looks, not what it can do.";
            case PETS -> "Click one to call it. Pets only look nice.";
            case SPELLS -> "Mix the four parts. Looks only.";
            default -> "Click to wear, click again to take off.";
        };
    }

    // ---------------------------------------------------------------- the pages

    private static int mark(int left, int y, int room, Wardrobe.Look picks, Runnable openDrawing) {
        y = heading(left, y, "Our mark");
        int ink = Wardrobe.resolveMarkColour(picks);
        box(left, y, 38, 38, pale(ink) ? 0xff614732 : SHEET, false);
        icon(GuildMarkArt.of(picks).texture(), left + 3, y + 3, 32, 32, ink);
        if (WardrobeClient.leader()) {
            boolean blocked = WardrobeClient.markBlocked();
            button(left + 45, y + 11, Math.min(120, room - 47), 16, blocked ? "Mark blocked" : "Change our mark", blocked ? LOCKED : ON,
                    blocked ? "Staff took your guild's mark away. Ask them before making a new one."
                            : "You lead the guild, so you pick or draw the mark that every member wears.",
                    blocked ? () -> {} : openDrawing);
        } else g.drawString(font, MenuLayout.fit(WardrobeClient.guild().isEmpty() ? "You wear it once you join a guild." : "Your guild's leader picks it.",
                room - 47, font::width), left + 45, y + 15, MUTED, false);
        y = heading(left, y + 42, "Where it goes");
        int cols = Math.max(1, room / 31), i = 0;
        for (Entry e : Wardrobe.byCategory(Category.MARK_SPOT)) {
            if (e.id().equals("hidden")) continue;
            tile(left + i % cols * 31, y + i / cols * 31, e, e.id().equals(picks.markSpot()), ArcaneGuilds.id(e.iconTexture()), 24,
                    -1, () -> {
                        WardrobeClient.equip(e.id());
                        face(e.id());
                    });
            i++;
        }
        y = heading(left, y + (i + cols - 1) / cols * 31 + 1, "Size and place");
        String[] sizes = {"S", "M", "L"};
        for (int s = 0; s < 3; s++) {
            int size = s;
            button(left + s * 21, y, 19, 16, sizes[s], picks.markSize() == s ? 0xffe0b96d : ROW, null,
                    () -> place(size, picks.markDx(), picks.markDy()));
        }
        String[] arrows = {"\u2190", "\u2192", "\u2191", "\u2193"};
        int[][] by = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int a = 0; a < 4; a++) {
            int dx = picks.markDx() + by[a][0], dy = picks.markDy() + by[a][1];
            button(left + 72 + a * 21, y, 19, 16, arrows[a], ROW, "Move the mark a little, as someone looking at you sees it.",
                    () -> place(picks.markSize(), dx, dy));
        }
        button(left + 162, y, 50, 16, "Middle", ROW, "Put the mark back in the middle of its place.",
                () -> place(picks.markSize(), 0, 0));
        y = heading(left, y + 20, "Ink");
        i = 0;
        for (Entry e : Wardrobe.byCategory(Category.MARK_COLOUR)) {
            tile(left + i % cols * 31, y + i / cols * 31, e, e.id().equals(picks.markColour()), ArcaneGuilds.id(e.iconTexture()), 24,
                    e.id().equals("mark_guild") && picks.guildColourArgb() != 0 ? picks.guildColourArgb() : -1,
                    () -> WardrobeClient.equip(e.id()));
            i++;
        }
        return y + (i + cols - 1) / cols * 31 + 2;
    }

    private static void place(int size, int dx, int dy) {
        ClientPayloads.intent("mark_place", size + "," + GuildMark.clampNudge(dx) + "," + GuildMark.clampNudge(dy));
    }

    /** Pictures with names, two or three in a row. */
    private static int cards(int left, int y, int room, Category category, String worn, int prestige) {
        List<Entry> entries = Wardrobe.byCategory(category);
        int cols = Math.max(1, room / 108), w = room / cols;
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            int cx = left + i % cols * w, cy = y + i / cols * 31;
            boolean locked = !WardrobeClient.hasUnlocked(e.id()) || prestige < e.minPrestige();
            boolean on = e.id().equals(worn), hover = hover(cx, cy, w - 3, 28);
            box(cx, cy, w - 3, 28, on ? WORN : locked ? LOCKED : hover ? HOVER : ROW, on);
            icon(ArcaneGuilds.id(WardrobeClient.icon(e)), cx + 3, cy + 2, 24, 24, locked ? 0x70FFFFFF : -1);
            var lines = MenuLayout.wrap(name(e), w - 34, font::width);
            int shown = Math.min(2, lines.size());
            for (int l = 0; l < shown; l++)
                g.drawString(font, MenuLayout.fit(l == 0 ? lines.get(0) : String.join(" ", lines.subList(1, lines.size())),
                                w - 34, font::width), cx + 30,
                        cy + (shown == 1 ? 10 : 5 + l * 10), locked ? MUTED : INK, false);
            if (hover) tip = tooltip(e, locked, on);
            if (!locked) click(cx, cy, w - 3, 28, () -> WardrobeClient.equip(e.id()));
        }
        return y + (entries.size() + cols - 1) / cols * 31;
    }

    private static net.minecraft.nbt.CompoundTag petState() {
        return ClientPayloads.state.getCompound("pets");
    }

    /** The pet in the picture: the one that is out, else the first. */
    private static com.arcaneguilds.pet.PetKind petShown() {
        var out = com.arcaneguilds.pet.PetKind.of(petState().getString("out"));
        return out == null ? com.arcaneguilds.pet.PetKind.CAT : out;
    }

    private static int pets(int left, int y, int room) {
        var state = petState();
        String mode = state.getString("egg_mode");
        int third = room / 3;
        for (int i = 0; i < 3; i++) {
            String option = switch (i) { case 1 -> "auto"; case 2 -> "off"; default -> "ask"; };
            String key = "pet.arcaneguilds.eggs.";
            button(left + i * third, y, third - 3, 15, Component.translatable(key + "button." + option).getString(),
                    mode.equals(option) ? ON : ROW, Component.translatable(key + option).getString(),
                    () -> ClientPayloads.intent("pet", "eggs|" + option));
        }
        y += 18;
        if (state.getBoolean("egg_offer")) {
            button(left, y, room / 2 - 3, 15, "Take egg", ON, "Accept your waiting Mystery Egg.",
                    () -> ClientPayloads.intent("pet", "eggs|take"));
            button(left + room / 2, y, room / 2 - 3, 15, "Skip egg", ROW, "Decline this egg only.",
                    () -> ClientPayloads.intent("pet", "eggs|skip"));
            y += 18;
        }
        var owned = new java.util.HashSet<String>();
        for (var id : state.getList("owned", net.minecraft.nbt.Tag.TAG_STRING)) owned.add(id.getAsString());
        String out = state.getString("out"), given = state.getString("name");
        var kinds = com.arcaneguilds.pet.PetKind.values();
        int cols = Math.max(1, room / 108), w = room / cols;
        for (int i = 0; i < kinds.length; i++) {
            var kind = kinds[i];
            int cx = left + i % cols * w, cy = y + i / cols * 31;
            boolean mine = owned.contains(kind.id()), on = kind.id().equals(out), hover = hover(cx, cy, w - 3, 28);
            String name = Component.translatable(kind.key()).getString();
            box(cx, cy, w - 3, 28, on ? WORN : !mine ? LOCKED : hover ? HOVER : ROW, on);
            icon(ArcaneGuilds.id("textures/gui/pet/" + kind.id() + ".png"), cx + 3, cy + 2, 24, 24, mine ? -1 : 0x70FFFFFF);
            g.drawString(font, MenuLayout.fit(name, w - 34, font::width), cx + 30, cy + 10, mine ? INK : MUTED, false);
            if (hover) tip = Component.literal(name + "\n").append(Component.translatable(kind.key() + ".about")).append("\n")
                    .append(Component.translatable(!mine && kind.hatches() ? kind.key() + ".clue" : "pet.arcaneguilds." + (!mine ? "locked" : on ? "put_away" : "call_it")));
            if (mine) click(cx, cy, w - 3, 28, () -> ClientPayloads.intent("pet", on ? "away" : "out|" + kind.id()));
        }
        y += (kinds.length + cols - 1) / cols * 31 + 2;
        var kind = com.arcaneguilds.pet.PetKind.of(out);
        if (kind != null) {
            String own = Component.translatable(kind.key()).getString();
            g.drawString(font, MenuLayout.fit(given.isEmpty() ? own : given, room - 70, font::width), left, y + 5, INK, false);
            var mc = Minecraft.getInstance();
            button(left + room - 64, y + 1, 60, 15, "Rename", ON, "Everyone near you can read its name. Leave it empty for no name tag.",
                    () -> mc.setScreen(new ExceedNameScreen(mc.screen, Component.translatable("pet.arcaneguilds.name_it"), own, given, name -> ClientPayloads.intent("pet", "name|" + name))));
            y += 20;
        }
        for (String line : MenuLayout.wrap(Component.translatable("pet.arcaneguilds.page").getString(), room - 6, font::width)) {
            g.drawString(font, line, left, y + 3, MUTED, false);
            y += 10;
        }
        return y + 6;
    }

    /** Name, colours and clothes of a Dragon Slayer's Exceed (Evan, Dec 25). */
    private static int exceed(int left, int y, int room, Exceeds.ExceedDef exceed, int prestige) {
        ExceedLook look = ExceedClient.own();
        boolean open = prestige >= TravelModes.UNLOCK_PRESTIGE;
        g.drawString(font, MenuLayout.fit(look.nameOr(exceed.name()), room - 130, font::width), left, y + 5, INK, false);
        var mc = Minecraft.getInstance();
        button(left + room - 124, y + 1, 60, 15, "Rename", open ? ON : LOCKED, "Everyone near you can read its name.",
                open ? () -> mc.setScreen(new ExceedNameScreen(mc.screen, exceed.name())) : () -> {});
        button(left + room - 60, y + 1, 58, 15, "As it came", ROW, "Gives it back its own colours and clothes. It keeps its name.",
                () -> wish("reset", "all"));
        y += 20;
        if (!open) {
            for (String line : MenuLayout.wrap(exceed.name() + " joins you at Prestige II. You can change how it looks from then on.", room - 6, font::width)) {
                g.drawString(font, line, left, y, MUTED, false);
                y += 10;
            }
            return y + 4;
        }

        // One part at a time, so that everything there is to pick for it fits on the page without scrolling.
        int[] widths = MenuLayout.tabWidths(room - 2, 5);
        for (var p : ExceedPart.values()) {
            int col = p.ordinal() % 5, bx = left;
            for (int k = 0; k < col; k++) bx += widths[k];
            button(bx, y + p.ordinal() / 5 * 17, widths[col] - 2, 15, p.title, p == part ? 0xffe0b96d : ROW, null, () -> {
                part = p;
                scroll = 0;
            });
        }
        y += 36;
        if (part.slot != null) {
            var slot = part.slot;
            String now = ExceedShapes.changes(exceed.slug(), look, slot, look.pick(slot)) ? look.pick(slot) : ExceedLook.OWN;
            int cols = Math.max(1, room / 104), w = room / cols, i = 0;
            for (var c : slot.choices) {
                // "No hat" for an Exceed without one would be a click that does nothing (Evan, Dec 27: "it stayed the same").
                if (!c.id().equals(ExceedLook.OWN) && !ExceedShapes.changes(exceed.slug(), look, slot, c.id())) continue;
                int cx = left + i % cols * w, cy = y + i / cols * 18;
                boolean locked = prestige < c.prestige(), on = now.equals(c.id());
                box(cx, cy, w - 3, 16, on ? WORN : locked ? LOCKED : hover(cx, cy, w - 3, 16) ? HOVER : ROW, on);
                // What is still closed says so in the list: a grey row that ignores a click looks broken.
                String opens = locked ? com.arcaneguilds.magic.progress.MageRank.prestigeRoman(c.prestige()) : "";
                g.drawString(font, MenuLayout.fit(c.title(), w - 13 - (locked ? font.width(opens) + 4 : 0), font::width), cx + 5, cy + 4, locked ? MUTED : INK, false);
                if (locked) g.drawString(font, opens, cx + w - 8 - font.width(opens), cy + 4, MUTED, false);
                if (locked && hover(cx, cy, w - 3, 16)) tip = Component.literal("Opens at Prestige " + opens);
                if (!locked) click(cx, cy, w - 3, 16, () -> wish(slot.key(), c.id()));
                i++;
            }
            y += (i + cols - 1) / cols * 18 + 4;
        }
        if (part.tint == null) return y;
        var tint = part.tint;
        int step = (room - 2) / 15 >= ExceedLook.COLOURS.size() ? 15 : 16, cols = Math.max(1, (room - 2) / step);
        for (int i = 0; i < ExceedLook.COLOURS.size(); i++) {
            var c = ExceedLook.COLOURS.get(i);
            int cx = left + i % cols * step, cy = y + i / cols * 16, pick = i;
            box(cx, cy, 14, 14, i == 0 ? SHEET : 0xff000000 | c.rgb(), look.tint(tint) == i);
            if (i == 0) g.drawString(font, "x", cx + 4, cy + 3, INK, false);
            if (hover(cx, cy, 14, 14)) tip = Component.literal(c.title());
            click(cx, cy, 14, 14, () -> wish(tint.key(), String.valueOf(pick)));
        }
        return y + (ExceedLook.COLOURS.size() + cols - 1) / cols * 16 + 4;
    }

    private static void wish(String key, String value) {
        ClientPayloads.intent("exceed_look", key + "=" + value);
    }

    private static int armour(int left, int y, int room) {
        var state = ClientPayloads.state.getCompound("armour");
        var player = Minecraft.getInstance().player;
        for (Slot slot : Slot.values()) {
            var seen = player == null ? net.minecraft.world.item.ItemStack.EMPTY : GearLook.look(player.getId(), slot);
            boolean worn = !state.getCompound(slot.id()).getString("equipped").isEmpty();
            boolean shown = state.getCompound(slot.id()).getBoolean("shown");
            box(left, y, room - 3, 24, ROW, false);
            if (!seen.isEmpty()) g.renderItem(seen, left + 4, y + 4);
            String text = Component.translatable("gear.arcaneguilds.slot." + slot.id()).getString() + ": "
                    + (seen.isEmpty() ? "nothing on show" : seen.getHoverName().getString());
            g.drawString(font, MenuLayout.fit(text, room - 100, font::width), left + 26, y + 8, INK, false);
            if (worn) button(left + room - 70, y + 4, 62, 16, shown ? "Shown" : "Hidden", shown ? ON : OFF,
                    "Whether your FairyCraft armour shows here. A cosmetic piece goes over it.",
                    () -> ClientPayloads.intent("gear_show", slot.id()));
            y += 27;
        }
        for (String line : MenuLayout.wrap("To look like you wear another piece, put it in the gold slots next to your "
                + "inventory (E). It changes nothing about how strong you are.", room - 6, font::width)) {
            g.drawString(font, line, left, y + 3, MUTED, false);
            y += 10;
        }
        return y + 6;
    }

    // ---------------------------------------------------------------- pieces

    static String name(Entry e) {
        return Component.translatableWithFallback(e.translationKey(), e.title()).getString();
    }

    private static Component tooltip(Entry e, boolean locked, boolean on) {
        String effect = Component.translatableWithFallback(e.translationKey() + ".effect", "").getString();
        String hint = Component.translatableWithFallback(e.hintKey(), e.sourceHint()).getString();
        boolean free = e.id().endsWith("_default") || e.id().equals("tint_natural");
        var style = com.arcaneguilds.magic.cosmetic.SpellStyles.get(e.id());
        if (style != null && locked) {
            hint += ".";
            if (style.need() > 1) hint += "\nYou have " + WardrobeClient.progress(style) + " of " + style.need() + ".";
        }
        var grows = com.arcaneguilds.magic.cosmetic.GrowingLooks.of(e.id());
        if (grows != null) {
            int n = WardrobeClient.grown(grows), next = grows.next(n);
            effect += "\nStage " + grows.stage(n) + " of " + com.arcaneguilds.magic.cosmetic.GrowingLooks.STAGES + (next == 0 ? ", fully grown: " + n + " " + grows.what : ": " + n + " of " + next + " " + grows.what) + ".";
        }
        return Component.literal(name(e) + "\n" + (effect.isEmpty() ? "" : effect + "\n")
                + (locked ? "Locked. How to get it: " + hint : free ? hint : on ? "Click to take it off." : "Click to wear it."));
    }

    private static int heading(int left, int y, String text) {
        g.drawString(font, text, left, y + 1, INK, false);
        return y + 12;
    }

    private static void tile(int x, int y, Entry e, boolean on, ResourceLocation icon, int size, int colour, Runnable action) {
        boolean hover = hover(x, y, 28, 28);
        box(x, y, 28, 28, on ? WORN : hover ? HOVER : ROW, on);
        icon(icon, x + 2, y + 2, 24, size, colour);
        if (hover) tip = Component.literal(name(e) + "\n" + Component.translatable(e.hintKey()).getString());
        click(x, y, 28, 28, action);
    }

    private static void box(int x, int y, int w, int h, int fill, boolean on) {
        g.fill(x, y, x + w, y + h, on ? accent : FRAME);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, on ? accent : fill);
        g.fill(x + (on ? 2 : 1), y + (on ? 2 : 1), x + w - (on ? 2 : 1), y + h - (on ? 2 : 1), fill);
    }

    private static void icon(ResourceLocation id, int x, int y, int drawn, int size, int argb) {
        icon(g, id, x, y, drawn, size, argb);
    }

    /** Whether an ink is too light to see on the parchment, so its picture needs a dark sheet. */
    static boolean pale(int argb) {
        return (argb >> 16 & 255) * 3 + (argb >> 8 & 255) * 6 + (argb & 255) > 1650;
    }

    static void icon(GuiGraphics g, ResourceLocation id, int x, int y, int drawn, int size, int argb) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.setColor((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24) / 255f);
        g.blit(id, x, y, drawn, drawn, 0, 0, size, size, size, size);
        g.setColor(1, 1, 1, 1);
    }

    private static void button(int x, int y, int w, int h, String label, int fill, String about, Runnable action) {
        boolean hover = hover(x, y, w, h);
        g.fill(x, y, x + w, y + h, FRAME);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, hover ? HOVER : fill);
        String text = MenuLayout.fit(label, w - 4, font::width);
        g.drawString(font, text, x + (w - font.width(text) + 1) / 2, y + (h - 8) / 2 + (h % 2), INK, false);
        if (hover && about != null) tip = Component.literal(about);
        click(x, y, w, h, action);
    }

    private static void centred(String text, int x0, int x1, int y, int colour) {
        String fitted = MenuLayout.fit(text, x1 - x0 - 6, font::width);
        g.drawString(font, fitted, (x0 + x1 - font.width(fitted)) / 2, y, colour, false);
    }

    private static boolean hover(int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= Math.max(y, clipTop) && my < Math.min(y + h, clipBottom);
    }

    private static void click(int x, int y, int w, int h, Runnable action) {
        int y0 = Math.max(y, clipTop), y1 = Math.min(y + h, clipBottom);
        if (y1 > y0) clicks.add(x, y0, w, y1 - y0, action);
    }

    /** The player standing still, turned by {@code turn} degrees, wearing {@code look}. */
    static void character(GuiGraphics g, int x0, int y0, int x1, int y1, float turn, Wardrobe.Look look) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        float body = p.yBodyRot, bodyO = p.yBodyRotO, yaw = p.getYRot(), pitch = p.getXRot(), pitchO = p.xRotO, head = p.yHeadRot, headO = p.yHeadRotO;
        float facing = 180 + turn;
        p.yBodyRot = p.yBodyRotO = p.yHeadRot = p.yHeadRotO = facing;
        p.setYRot(facing);
        p.setXRot(0);
        p.xRotO = 0;
        float scale = Math.min((y1 - y0) / 2.35f, (x1 - x0) / 1.25f);
        g.enableScissor(x0, y0, x1, y1);
        PlayerFormLayer.preview(look, () -> InventoryScreen.renderEntityInInventory(g, (x0 + x1) / 2f, (y0 + y1) / 2f, scale,
                new Vector3f(0, p.getBbHeight() / 2 + .06f, 0), new Quaternionf().rotateZ((float) Math.PI).rotateX(.09f), null, p));
        g.disableScissor();
        p.yBodyRot = body;
        p.yBodyRotO = bodyO;
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.xRotO = pitchO;
        p.yHeadRot = head;
        p.yHeadRotO = headO;
    }

    private static void character(int x0, int y0, int x1, int y1, float turn, Wardrobe.Look look) {
        character(g, x0, y0, x1, y1, turn, look);
    }
}
