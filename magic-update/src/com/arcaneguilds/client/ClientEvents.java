package com.arcaneguilds.client;

import com.arcaneguilds.ArcaneGuilds;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.MageLevel;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.network.ModNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

public final class ClientEvents {
    public static final String CATEGORY = "key.categories.arcaneguilds";
    public static final KeyMapping HARBOR_CAST = new KeyMapping("key.arcaneguilds.harbor_cast",
        InputConstants.Type.KEYSYM, 86, CATEGORY);
    public static final KeyMapping CAST_PRIMARY = new KeyMapping("key.arcaneguilds.cast_primary",
        InputConstants.Type.KEYSYM, 90, CATEGORY);
    public static final KeyMapping CAST_SECONDARY = new KeyMapping("key.arcaneguilds.cast_secondary",
        InputConstants.Type.KEYSYM, 88, CATEGORY);
    private static final Component MANA = Component.translatable("hud.arcaneguilds.mana");
    private static final Component POWER = Component.translatable("hud.arcaneguilds.damage");
    private static final Component JEWEL = Component.translatable("hud.arcaneguilds.jewel");
    private static final Element[] ELEMENTS = Element.values();
    private static final MagicType[] TYPES = MagicType.values();

    private ClientEvents() {}

    private static void renderStats(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        var stats = ClientPayloads.stats();
        if (client.options.hideGui || client.player == null || stats == null || client.getDebugOverlay().showDebugScreen()) {
            return;
        }
        MageLevel level = new MageLevel(stats.training());
        MagicType type = TYPES[Math.clamp(stats.magicType(), 0, TYPES.length - 1)];
        Element element = ELEMENTS[Math.clamp(stats.element(), 0, ELEMENTS.length - 1)];
        Component identity = type == MagicType.NONE ? Component.translatable(type.translationKey())
            : Component.translatable("hud.arcaneguilds.label", Component.translatable(element.translationKey()),
                Component.translatable(type.translationKey()));
        Component heading = Component.translatable("hud.arcaneguilds.level", level.level());
        boolean atCap = level.training() == MageLevel.MAX_TRAINING;
        Component progress = atCap ? Component.translatable("hud.arcaneguilds.max_level")
            : Component.translatable("hud.arcaneguilds.xp", level.training() % MageLevel.POINTS_PER_LEVEL, MageLevel.POINTS_PER_LEVEL);
        Component mana = Component.literal((int) stats.mana() + "/" + (int) stats.maxMana());
        Component power = Component.literal(Integer.toString(level.power()));
        Component jewel = Component.literal(Integer.toString(stats.jewel()));

        Font font = client.font;
        int width = Math.max(100, font.width(identity));
        width = Math.max(width, font.width(heading) + 12 + font.width(progress));
        width = Math.max(width, font.width(MANA) + 12 + font.width(mana));
        width = Math.max(width, font.width(POWER) + 12 + font.width(power));
        width = Math.max(width, font.width(JEWEL) + 12 + font.width(jewel));
        int x = 6;
        int y = Math.max(6, graphics.guiHeight() / 4 - 34);
        int left = x + 6;
        int right = left + width;
        int accent = 0xFF000000 | element.rgb;

        graphics.fill(x, y, right + 5, y + 73, 0x62101A26);
        graphics.fill(x, y, x + 1, y + 73, accent);
        graphics.drawString(font, identity, left, y + 5, 0xFFFFFFFF, true);
        row(graphics, font, left, right, y + 17, heading, progress, 0xFFF2F4FA);
        bar(graphics, left, right, y + 28, atCap ? 1f : (level.training() % MageLevel.POINTS_PER_LEVEL)
            / (float) MageLevel.POINTS_PER_LEVEL, accent);
        row(graphics, font, left, right, y + 35, MANA, mana, 0xFFBFE6FF);
        bar(graphics, left, right, y + 45, stats.maxMana() > 0 ? stats.mana() / stats.maxMana() : 0, 0xFF67CFFF);
        row(graphics, font, left, right, y + 51, POWER, power, 0xFFFFFFFF);
        row(graphics, font, left, right, y + 62, JEWEL, jewel, 0xFFFFDA84);
    }

    private static void row(GuiGraphics g, Font font, int left, int right, int y, Component label,
                            Component value, int color) {
        g.drawString(font, label, left, y, 0xFFE5EBF1, true);
        g.drawString(font, value, right - font.width(value), y, color, true);
    }

    private static void bar(GuiGraphics g, int left, int right, int y, float fraction, int color) {
        g.fill(left, y, right, y + 2, 0x80485460);
        g.fill(left, y, left + Math.round((right - left) * Math.clamp(fraction, 0f, 1f)), y + 2, color);
    }

    @EventBusSubscriber(modid = "arcaneguilds", value = Dist.CLIENT)
    public static final class GameBus {
        private static boolean holdingWall;

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            if (Minecraft.getInstance().player == null) {
                return;
            }
            while (HARBOR_CAST.consumeClick()) {
                if (Minecraft.getInstance().player.level().dimension() == com.arcaneguilds.port.Bellwake.SEA)
                    ModNetwork.harborFromClient();
            }
            while (CAST_PRIMARY.consumeClick()) {
                ModNetwork.castFromClient(0);
            }
            while (CAST_SECONDARY.consumeClick()) {
                if (!holdingWall) {
                    ModNetwork.castFromClient(1);
                    var stats = ClientPayloads.stats();
                    holdingWall = stats != null && stats.element() == Element.ICE.ordinal();
                }
            }
            if (holdingWall && (!CAST_SECONDARY.isDown() || Minecraft.getInstance().screen != null)) {
                ModNetwork.endWallHold(Minecraft.getInstance().screen != null);
                holdingWall = false;
            }
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            holdingWall = false;
            ClientPayloads.clear();
        }
    }

    @EventBusSubscriber(modid = "arcaneguilds", value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(HARBOR_CAST);
            event.register(CAST_PRIMARY);
            event.register(CAST_SECONDARY);
        }

        @SubscribeEvent
        public static void hud(RegisterGuiLayersEvent event) {
            event.registerAboveAll(ArcaneGuilds.id("mana"), (graphics, delta) -> renderStats(graphics));
        }
    }
}
