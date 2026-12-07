package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.*;
import com.mojang.blaze3d.platform.InputConstants;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;

public final class ClientEvents {
    // Step 1.2 controls: Z = slot 1 (single-target), X = slot 2 (AoE or defensive), V = leave form.
    public static final KeyMapping CAST = key("cast", 90),
            CAST_2 = key("cast_slot_2", 88),
            EXIT = key("exit_form", 86),
            LEDGER = key("ledger", 75);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping(
                "key.arcaneguilds." + name,
                InputConstants.Type.KEYSYM,
                code,
                "key.categories.arcaneguilds");
    }

    static String glyph(KeyMapping key) {
        return key.getTranslatedKeyMessage().getString();
    }

    static boolean held;
    /** The cast key being held (1 or 2), or 0. One cast at a time; the server also spaces casts. */
    private static int heldSlot;

    public static void tick(Minecraft mc) {

        if (mc.player == null) return;
        LedgerEffects.tick();
        LedgerEffects.tickParticles(mc);
        LookBench.tick(mc);
        WingsClient.tick(mc);
        if (ClientPayloads.open
                && mc.player.tickCount > 24
                && mc.player.isAlive()
                && mc.screen == null
                && !mc.player.isUsingItem()) {
            ClientPayloads.open = false;
            mc.setScreen(new MagicChoiceScreen());
        }
        while (LEDGER.consumeClick()) if (mc.screen == null) mc.setScreen(new MagicChoiceScreen());
        while (CAST.consumeClick())
            if (mc.screen == null && heldSlot == 0) {
                ClientPayloads.intent("start1", "");
                heldSlot = 1;
            }
        while (CAST_2.consumeClick())
            if (mc.screen == null && heldSlot == 0) {
                ClientPayloads.intent("start2", "");
                heldSlot = 2;
            }
        KeyMapping heldKey = heldSlot == 1 ? CAST : CAST_2;
        if (heldSlot != 0 && (!heldKey.isDown() || mc.screen != null)) {
            ClientPayloads.intent(mc.screen == null ? "release" + heldSlot : "cancel", "");
            heldSlot = 0;
        }
        held = heldSlot != 0;
        while (EXIT.consumeClick()) if (mc.screen == null) ClientPayloads.intent("exit", "");
    }

    public static void logout() {
        LookBench.reset();
        held = false;
        heldSlot = 0;
        ClientPayloads.clear();
    }

    public static void init() {
        LookBench.init();
        AutoBench.init();
        MagicFx.init();
        WingsClient.init();
        dev.architectury.registry.ReloadListenerRegistry.register(
                net.minecraft.server.packs.PackType.CLIENT_RESOURCES,
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener)
                        manager -> com.arcaneguilds.magic.client.fx.FxModels.clear());
        // The ice wall's solid columns are invisible: the client draws the ice from the guard message.
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.ICE_WALL,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        dev.architectury.registry.client.level.entity.EntityRendererRegistry.register(
                com.arcaneguilds.core.registry.ModRegistry.ROCK_WALL,
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        KeyMappingRegistry.register(CAST);
        KeyMappingRegistry.register(CAST_2);
        KeyMappingRegistry.register(EXIT);
        KeyMappingRegistry.register(LEDGER);
        ClientTickEvent.CLIENT_POST.register(ClientEvents::tick);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(p -> logout());
        ClientGuiEvent.RENDER_HUD.register((g, dt) -> draw(g));
    }

    static void draw(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        var s = ClientPayloads.state;
        if (mc.player == null
                || mc.options.hideGui
                || mc.getDebugOverlay().showDebugScreen()
                || mc.screen instanceof MagicChoiceScreen
                || s.isEmpty()) return;
        var school = School.find(s.getString("school"));
        var lvl = new MageLevel(s.getInt("training"));
        String action = "Open Ledger [" + glyph(LEDGER) + "]";
        long since = mc.level.getGameTime() - ClientPayloads.syncedAt;
        Move[] slots = new Move[2];
        int[] cds = new int[2], totals = new int[2], costs = new int[2];
        boolean[] usable = new boolean[2];
        String[] keys = {glyph(CAST), glyph(CAST_2)};
        boolean inForm = LedgerEffects.hasForm(mc.player.getId(), Move.SATAN_SOUL);
        if (school != null) {
            StringBuilder line = new StringBuilder();
            for (int i = 0; i < 2; i++) {
                slots[i] = Move.byId(s.getString("slot" + (i + 1)));
                if (slots[i] == null) continue;
                cds[i] = (int) Math.max(0, s.getInt("cd" + (i + 1)) - since);
                totals[i] = s.getInt("cdt" + (i + 1));
                costs[i] = s.getInt("cost" + (i + 1));
                usable[i] = s.getFloat("mana") >= costs[i]
                        && (slots[i] != Move.SOUL_EXTINCTOR || inForm && !s.getBoolean("spent"))
                        && (slots[i] != Move.SATAN_SOUL || !inForm)
                        && (slots[i] != Move.BEAST_ARM_IRON_BULL && slots[i] != Move.BEAST_SOUL_LIZARDMAN
                                || !LedgerEffects.hasForm(mc.player.getId(), slots[i]));
                if (line.length() > 0) line.append("  ");
                line.append(slots[i].display().getString()).append(" [").append(keys[i]).append("]");
            }
            // A legacy one-move school (until step 1.3) fires its move from either key.
            if (s.getBoolean("either") && slots[0] != null)
                line = new StringBuilder(slots[0].display().getString() + " [" + keys[0] + "/" + keys[1] + "]");
            if (line.length() > 0) action = line.toString();
        }
        int cd = Math.max(cds[0], cds[1]);
        var f = mc.font;
        int w = Math.max(124, f.width(action) + 12), x = 6, y = g.guiHeight() / 4;
        // The spell slots, cooldowns and Ethernano bar sit right of the hotbar (SpellHud).
        SpellHud.draw(g, school, slots, cds, totals, costs, usable, s.getFloat("mana"), s.getFloat("max"), keys);
        g.fill(x, y, x + w, y + 61, 0x76221918);
        g.fill(x, y, x + 2, y + 61, 0xffbe9553);
        g.drawString(
                f,
                school == null ? "Unbound mage" : school.title().getString(),
                x + 6,
                y + 4,
                0xfff5ddaf);
        g.drawString(
                f,
                "Lv "
                        + lvl.level()
                        + "   Power "
                        + lvl.power()
                        + "   "
                        + s.getInt("jewel")
                        + " Jewel",
                x + 6,
                y + 16,
                0xffeeeeee);
        g.drawString(
                f,
                "Ethernano " + (int) s.getFloat("mana") + "/" + (int) s.getFloat("max"),
                x + 6,
                y + 28,
                0xffa6e5ec);
        g.fill(x + 6, y + 38, x + w - 6, y + 40, 0x90454950);
        g.fill(
                x + 6,
                y + 38,
                x + 6 + (int) ((w - 12) * s.getFloat("mana") / s.getFloat("max")),
                y + 40,
                0xff6fc4d7);
        g.drawString(f, action, x + 6, y + 43, 0xfff3e8cc);
        if (cd > 0
                && !(school == School.DEMON
                        && LedgerEffects.hasForm(mc.player.getId(), Move.SATAN_SOUL)))
            g.drawString(f, "Recovering " + ((cd + 19) / 20) + "s", x + 6, y + 53, 0xffebba87);
    }
}
