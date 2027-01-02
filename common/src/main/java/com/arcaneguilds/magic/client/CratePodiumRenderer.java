package com.arcaneguilds.magic.client;

import com.arcaneguilds.crate.CratePodiumBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Draws a crate's podium in 3D with the crate's ink line. */
final class CratePodiumRenderer implements BlockEntityRenderer<CratePodiumBlock.Podium> {
    /** The same ink line as the crates', as thick and seen from as far. */
    private static final double INKED = 32;
    private static final float LINE = .016f;

    CratePodiumRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CratePodiumBlock.Podium podium, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        var state = podium.getBlockState();
        if (!(state.getBlock() instanceof CratePodiumBlock block)) return;
        var model = VoxelModel.get("crate", "podium_" + block.kind.id());
        if (model == null) return;
        stack.pushPose();
        // a hair under a block high, so the top never flickers through the foot of the crate on it
        stack.scale(1, .998f, 1);
        stack.translate(.5, 1.5, .5);
        stack.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(CratePodiumBlock.FACING).toYRot()));
        stack.scale(-1, -1, 1);
        model.reset();
        model.draw(stack, buffers.getBuffer(model.type(1)), light, -1, false);
        if (podium.getBlockPos().distToCenterSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < INKED * INKED)
            model.ink(stack, buffers.getBuffer(CrateRenderer.HULL), LINE);
        stack.popPose();
    }

    /** NeoForge asks for this before drawing; Fabric doesn't have it. The foot and the top stand out of the block. */
    public AABB getRenderBoundingBox(BlockEntity podium) {
        return new AABB(podium.getBlockPos()).inflate(.4, 0, .4);
    }
}
