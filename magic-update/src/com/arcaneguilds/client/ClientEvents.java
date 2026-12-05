package com.arcaneguilds.client;

import com.arcaneguilds.ArcaneGuilds;
import com.arcaneguilds.magic.*;
import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

public final class ClientEvents {
    public static final KeyMapping CAST = key("cast", 90),
            EXIT = key("exit_form", 88),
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

    @EventBusSubscriber(modid = "arcaneguilds", value = Dist.CLIENT)
    public static class GameBus {
        static boolean held;

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post e) {
            var mc = Minecraft.getInstance();
            if (mc.player == null) return;
            LedgerEffects.tick();
            if (ClientPayloads.open
                    && mc.player.tickCount > 24
                    && mc.player.isAlive()
                    && mc.screen == null
                    && !mc.player.isUsingItem()) {
                ClientPayloads.open = false;
                mc.setScreen(new MagicChoiceScreen());
            }
            while (LEDGER.consumeClick())
                if (mc.screen == null) mc.setScreen(new MagicChoiceScreen());
            while (CAST.consumeClick())
                if (mc.screen == null) {
                    ClientPayloads.intent("start", "");
                    held = true;
                }
            if (held && (!CAST.isDown() || mc.screen != null)) {
                ClientPayloads.intent(mc.screen == null ? "release" : "cancel", "");
                held = false;
            }
            while (EXIT.consumeClick()) if (mc.screen == null) ClientPayloads.intent("exit", "");
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
            held = false;
            ClientPayloads.clear();
        }
    }

    @EventBusSubscriber(
            modid = "arcaneguilds",
            value = Dist.CLIENT,
            bus = EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(CAST);
            e.register(EXIT);
            e.register(LEDGER);
        }

        @SubscribeEvent
        public static void hud(RegisterGuiLayersEvent e) {
            e.registerAboveAll(ArcaneGuilds.id("ledger_hud"), (g, dt) -> draw(g));
        }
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
        if (school != null) {
            var m = school.moves.getFirst();
            if (school == School.GUNS_MAGIC
                    && mc.player
                            .getMainHandItem()
                            .is(
                                    com.arcaneguilds.registry.ModRegistry.FOCI
                                            .get("bisca_focus")
                                            .get())) m = Move.HOMING_SHOT;
            if (school == School.DEMON && LedgerEffects.hasForm(mc.player.getId(), Move.SATAN_SOUL))
                m = Move.SOUL_EXTINCTOR;
            action =
                    (s.getBoolean("spent") && m == Move.SOUL_EXTINCTOR
                                    ? "Leave Satan Soul"
                                    : m.display().getString())
                            + " ["
                            + glyph(CAST)
                            + "]";
        }
        var f = mc.font;
        int w = Math.max(124, f.width(action) + 12), x = 6, y = g.guiHeight() / 4;
        int cd =
                (int)
                        Math.max(
                                0,
                                s.getInt("cooldown")
                                        - (mc.level.getGameTime() - ClientPayloads.syncedAt));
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
