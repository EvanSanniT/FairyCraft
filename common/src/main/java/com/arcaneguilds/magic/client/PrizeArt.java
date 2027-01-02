package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.land.Jewels;
import com.arcaneguilds.magic.kit.ArsenalEntry;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A crate's prize as the server names it ({@code item} or {@code look}, {@code count}, {@code rarity}): its name, colour and picture. */
public final class PrizeArt {
    private PrizeArt() {}

    private static final ResourceLocation JEWEL = ArcaneGuilds.id("textures/gui/crate/jewel.png");

    private static boolean jewel(CompoundTag prize) {
        return prize.getString("item").equals("jewel");
    }

    public static ItemStack stack(CompoundTag prize) {
        var id = ResourceLocation.tryParse(prize.getString("item"));
        return id == null || jewel(prize) || prize.contains("look") ? ItemStack.EMPTY
                : new ItemStack(BuiltInRegistries.ITEM.get(id), Math.max(1, prize.getInt("count")));
    }

    public static Component name(CompoundTag prize) {
        if (prize.contains("look")) return Component.translatable("cosmetic.arcaneguilds." + prize.getString("look"));
        if (jewel(prize)) return Component.literal(Jewels.amount(prize.getInt("count")));
        var name = stack(prize).getHoverName();
        int n = prize.getInt("count");
        return n > 1 ? Component.literal(n + "x ").append(name) : name;
    }

    public static ArsenalEntry.Rarity rarity(CompoundTag prize) {
        return rarity(prize.getInt("rarity"));
    }

    public static ArsenalEntry.Rarity rarity(int rarity) {
        var all = ArsenalEntry.Rarity.values();
        return all[Math.clamp(rarity, 0, all.length - 1)];
    }

    /** The rarity's colour, bright enough to read on the world. */
    public static int colour(CompoundTag prize) {
        return switch (rarity(prize)) {
            case COMMON -> 0xE6E2D8;
            case UNCOMMON -> 0x8CE070;
            case RARE -> 0x7FB4FF;
            case EPIC -> 0xD79AFF;
            case LEGENDARY -> 0xFFC94A;
        };
    }

    /** One block big round the origin, its front towards +z and y up. */
    static void draw(PoseStack stack, MultiBufferSource buffers, CompoundTag prize) {
        stack.pushPose();
        if (prize.contains("look")) {
            stack.scale(1, -1, -1);
            stack.mulPose(Axis.YP.rotationDegrees(-22));
            ShowPieceWorn.alone(stack, buffers, LightTexture.FULL_BRIGHT, prize.getString("look"));
        } else if (jewel(prize)) {
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(JEWEL));
            var pose = stack.last();
            for (int[] c : new int[][]{{0, 0}, {1, 0}, {1, 1}, {0, 1}})
                out.addVertex(pose, c[0] - .5f, c[1] - .5f, 0).setColor(-1).setUv(c[0], 1 - c[1]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        } else {
            var mc = Minecraft.getInstance();
            mc.getItemRenderer().renderStatic(stack(prize), ItemDisplayContext.GUI, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, stack, buffers, mc.level, 0);
        }
        stack.popPose();
    }

    /** In a menu, 16 pixels big. */
    public static void icon(GuiGraphics g, CompoundTag prize, int x, int y) {
        if (jewel(prize)) {
            g.blit(JEWEL, x, y, 16, 16, 0, 0, 32, 32, 32, 32);
            return;
        }
        if (!prize.contains("look")) {
            g.renderItem(stack(prize), x, y);
            return;
        }
        g.flush();
        var stack = g.pose();
        stack.pushPose();
        stack.translate(x + 8, y + 8, 100);
        stack.scale(16, -16, 16);
        Lighting.setupForEntityInInventory();
        draw(stack, g.bufferSource(), prize);
        g.flush();
        Lighting.setupFor3DItems();
        stack.popPose();
    }
}
