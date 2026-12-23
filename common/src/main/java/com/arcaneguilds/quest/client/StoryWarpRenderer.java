package com.arcaneguilds.quest.client;

import com.arcaneguilds.magic.client.ClientPayloads;
import com.arcaneguilds.magic.client.fx.FxMesh;
import com.arcaneguilds.magic.client.fx.FxPose;
import com.arcaneguilds.magic.client.fx.FxRenderTypes;
import com.arcaneguilds.magic.client.fx.Materials;
import com.arcaneguilds.magic.client.fx.MeshFx;
import com.arcaneguilds.magic.client.fx.Primitives;
import com.arcaneguilds.magic.client.fx.SchoolFx;
import com.arcaneguilds.magic.client.fx.Seals;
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
 *   <li>Mode 1: a doorway of night in a turning gold rim behind a magic circle (live story fight).</li>
 *   <li>Mode 2: a smaller violet one (boss/miniboss rematch).</li>
 * </ul>
 */
public class StoryWarpRenderer extends EntityRenderer<StoryWarp> {
    private static final FxMesh RIM = Primitives.ring(1, .07, 24, 6), PANE = Primitives.prism(24, 1);
    private static final Materials.Material
            GOLD = new Materials.Material("warp_rim", Materials.Tile.WHITE, 0xFFD85A, 0xC08A22, 0xFFF7D6, 1f, .03f),
            VIOLET = new Materials.Material("warp_rim_rematch", Materials.Tile.WHITE, 0xB48AF0, 0x6A46A8, 0xE6D4FF, 1f, .03f),
            NIGHT = new Materials.Material("warp_pane", Materials.Tile.WHITE, 0x1B2A66, 0x131C46, 0x5CE8FF, .82f, .02f),
            DUSK = new Materials.Material("warp_pane_rematch", Materials.Tile.WHITE, 0x34205C, 0x22143E, 0xC6A2F0, .7f, .02f);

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
        var school = rematch ? SchoolFx.DEMON : SchoolFx.CELESTIAL_SPIRIT;
        double r = rematch ? 1.2 : 1.6, cy = r + .35 + Math.sin(time * .08) * .06;
        var camera = this.entityRenderDispatcher.camera.getPosition().subtract(warp.getPosition(partial));
        double flat = Math.max(.01, Math.hypot(camera.x, camera.z));
        double[] toward = {camera.x / flat, 0, camera.z / flat}, up = {0, 1, 0}, ahead = {0, 0, 1};
        float turn = (float) Math.toDegrees(Math.atan2(toward[0], toward[2]));

        // The doorway: a dark pane in a turning gold rim, with the seal in front of it and one more on the ground.
        pose.pushPose();
        pose.translate(0, cy, 0);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(turn));
        var pane = new org.joml.Matrix4f(pose.last().pose());
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(time * 1.6f));
        var rim = new org.joml.Matrix4f(pose.last().pose());
        pose.popPose();
        var world = pose.last().pose();
        FxPose ring = new FxPose().origin(0, 0, 0).scale(r), glass = new FxPose().origin(0, 0, -.06).scale(r * .97, r * .97, .05);

        // One buffer at a time: asking for the next one ends the last, and writing on after that crashes the game.
        MeshFx.body(RIM, ring, rematch ? VIOLET : GOLD, MeshFx.FULL_BRIGHT, into(buffers.getBuffer(FxRenderTypes.CEL), rim));
        MeshFx.outline(RIM, ring, GOLD.outline(), Materials.INK, into(buffers.getBuffer(FxRenderTypes.INK), rim));
        MeshFx.body(PANE, glass, rematch ? DUSK : NIGHT, MeshFx.FULL_BRIGHT, into(buffers.getBuffer(FxRenderTypes.TRANSLUCENT_WORLD), pane));
        for (boolean glow : new boolean[]{false, true}) {
            var out = into(buffers.getBuffer(glow ? FxRenderTypes.SEAL_GLOW : FxRenderTypes.SEAL), world);
            MeshFx.Sink none = (x, y, z, argb, u, v, l) -> {};
            Seals.draw(school, toward[0] * .12, cy, toward[2] * .12, toward, up, r * .98, time + 20, Seals.Mode.CAST, glow ? none : out, glow ? out : none);
            Seals.draw(school, 0, .04, 0, up, ahead, r * 1.25, time + 20, Seals.Mode.CAST, glow ? none : out, glow ? out : none);
        }

        pose.pushPose();
        Component label = Component.literal(rematch ? "Rematch · Right-Click" : "Story Battle · Right-Click")
                .withStyle(s -> s.withColor(rematch ? 0xC6A2F0 : 0x7CE8FF).withBold(!rematch));
        renderLabel(pose, buffers, label, (float) (cy + r + .35), MeshFx.FULL_BRIGHT);
        pose.popPose();
    }

    private static MeshFx.Sink into(VertexConsumer buffer, org.joml.Matrix4f at) {
        return (x, y, z, argb, u, v, l) -> buffer.addVertex(at, x, y, z)
                .setColor((argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF)
                .setUv(u, v).setLight(l);
    }

    private void renderLabel(PoseStack pose, MultiBufferSource buffers, Component text, float y, int light) {
        Font font = Minecraft.getInstance().font;
        pose.pushPose();
        pose.translate(0.0, y, 0.0);
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.scale(0.025f, -0.025f, 0.025f);
        float x = -font.width(text) / 2.0f;
        int colour = text.getStyle().getColor() == null ? 0xFFFFFF : text.getStyle().getColor().getValue();
        font.drawInBatch8xOutline(text.getVisualOrderText(), x, 0, 0xFF000000 | colour, 0xFF1A1426, pose.last().pose(), buffers, light);
        pose.popPose();
    }
}
