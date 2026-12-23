package com.arcaneguilds.quest.client;

import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.quest.StoryWarp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Renders a {@link StoryWarp} only for players who can use it:
 * <ul>
 *   <li>Mode 0: hidden (renders nothing).</li>
 *   <li>Mode 1: bright cyan/gold rotating cel-shaded magic rings with ink outline (live story fight).</li>
 *   <li>Mode 2: dimmer violet/amber rings (boss/miniboss rematch).</li>
 * </ul>
 */
public class StoryWarpRenderer extends EntityRenderer<StoryWarp> {
    private static final FxMesh OUTER_RING = Primitives.ring(1.15, 0.11, 16, 6);
    private static final FxMesh INNER_RING = Primitives.ring(0.72, 0.08, 12, 6);
    private static final FxMesh CORE = Primitives.sphere(0.24, 1);

    public StoryWarpRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(StoryWarp entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    @Override
    public void render(StoryWarp warp, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        int mode = ClientPayloads.storyWarpMode(warp.placeId());
        if (mode == 0) return;

        float time = warp.tickCount + partial;
        boolean rematch = mode == 2;
        float bob = (float) Math.sin(time * 0.08f) * 0.08f;
        float cy = 1.35f + bob;
        double camYaw = Math.toRadians(-this.entityRenderDispatcher.camera.getYRot());

        Materials.Material outerMat = new Materials.Material("warp_outer", Materials.Tile.ICE,
                rematch ? 0x9068C8 : 0x5CE8FF, rematch ? 0x4A2E7A : 0x1F80B8,
                rematch ? 0xC6A2F0 : 0xE7FAFF, rematch ? 0.65f : 0.92f, 0.028f);
        Materials.Material innerMat = new Materials.Material("warp_inner", Materials.Tile.LIGHTNING,
                rematch ? 0xC89B42 : 0xFFE680, rematch ? 0x7A541C : 0xD9A620,
                0xFFF7D6, rematch ? 0.62f : 0.92f, 0.022f);
        Materials.Material coreMat = new Materials.Material("warp_core", Materials.Tile.WHITE,
                rematch ? 0xC6A2F0 : 0xE7FAFF, rematch ? 0x7B55B8 : 0x7CCBFF,
                0xFFFFFF, rematch ? 0.55f : 0.90f, 0.02f);

        double spin1 = time * (rematch ? 1.2 : 2.8);
        double spin2 = -time * (rematch ? 2.4 : 5.2);
        float camYawDeg = -this.entityRenderDispatcher.camera.getYRot();
        float scale = rematch ? 0.8f : 1.0f;

        pose.pushPose();
        pose.translate(0.0, cy, 0.0);
        VertexConsumer bodyBuf = buffers.getBuffer(rematch ? FxRenderTypes.TRANSLUCENT_WORLD : FxRenderTypes.CEL);
        VertexConsumer inkBuf = buffers.getBuffer(FxRenderTypes.INK);
        FxPose origin = new FxPose().origin(0, 0, 0);

        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(camYawDeg));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90f));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) spin1));
        var m1 = pose.last().pose();
        MeshFx.body(OUTER_RING, origin, outerMat, MeshFx.FULL_BRIGHT,
                (x, y, z, argb, u, v, l) -> bodyBuf.addVertex(m1, x, y, z)
                        .setColor((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                        .setUv(u, v).setLight(l));
        MeshFx.outline(OUTER_RING, origin, outerMat.outline(), Materials.INK,
                (x, y, z, argb, u, v, l) -> inkBuf.addVertex(m1, x, y, z)
                        .setColor((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                        .setUv(u, v).setLight(l));
        pose.popPose();

        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(camYawDeg));
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90f));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) spin2));
        var m2 = pose.last().pose();
        MeshFx.body(INNER_RING, origin, innerMat, MeshFx.FULL_BRIGHT,
                (x, y, z, argb, u, v, l) -> bodyBuf.addVertex(m2, x, y, z)
                        .setColor((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                        .setUv(u, v).setLight(l));
        MeshFx.outline(INNER_RING, origin, innerMat.outline(), Materials.INK,
                (x, y, z, argb, u, v, l) -> inkBuf.addVertex(m2, x, y, z)
                        .setColor((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                        .setUv(u, v).setLight(l));
        pose.popPose();

        var m3 = pose.last().pose();
        MeshFx.body(CORE, new FxPose().origin(0, 0, 0).scale(scale), coreMat, MeshFx.FULL_BRIGHT,
                (x, y, z, argb, u, v, l) -> bodyBuf.addVertex(m3, x, y, z)
                        .setColor((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                        .setUv(u, v).setLight(l));
        pose.popPose();

        pose.pushPose();
        Component label = Component.literal(rematch ? "Rematch · Right-Click" : "Story Battle · Right-Click")
                .withStyle(s -> s.withColor(rematch ? 0xC6A2F0 : 0x7CE8FF).withBold(!rematch));
        renderLabel(pose, buffers, label, cy + 1.45f, light);
        pose.popPose();
    }

    private void renderLabel(PoseStack pose, MultiBufferSource buffers, Component text, float y, int light) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(0.0, y, 0.0);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.scale(0.025f, -0.025f, 0.025f);
        float x = -font.width(text) / 2.0f;
        int bg = (int) (Minecraft.getInstance().options.getBackgroundOpacity(0.35f) * 255.0f) << 24;
        font.drawInBatch(text, x, 0, 0xFFFFFFFF, false, pose.last().pose(), buffers,
                Font.DisplayMode.NORMAL, bg, light);
        pose.popPose();
    }
}
