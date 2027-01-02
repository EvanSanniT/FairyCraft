package com.arcaneguilds.magic.client;

import com.arcaneguilds.crate.CrateBlock;
import com.arcaneguilds.crate.CrateBlockEntity;
import com.arcaneguilds.crate.CrateKind;
import com.arcaneguilds.magic.client.fx.Materials;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws a crate in 3D with its ink line, moves it while it opens ({@link CrateFx}), and shows the prizes to whoever opened it. */
final class CrateRenderer implements BlockEntityRenderer<CrateBlockEntity> {
    static final RenderType HULL = RenderType.entitySolid(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    static final double INKED = 32;
    private static final double NAMED = 10;
    static final float LINE = .016f;
    private static final float STEP = .62f;

    CrateRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CrateBlockEntity crate, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        var kind = crate.kind();
        var pos = crate.getBlockPos();
        var state = crate.getBlockState();
        if (!(state.getBlock() instanceof CrateBlock)) return;
        CrateFx.seen(pos, kind);
        var o = CrateFx.at(pos);
        double far = Math.sqrt(pos.distToCenterSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()));
        boolean ink = far < INKED;
        var model = VoxelModel.get("crate", kind.id());
        if (model == null) return;
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);

        stack.pushPose();
        stack.translate(.5, 1.5, .5);
        stack.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(CrateBlock.FACING).toYRot()));
        stack.scale(-1, -1, 1);
        model.reset();
        pose(model, kind, o == null ? 0 : o.lid(partialTick), CrateFx.clock(partialTick));
        model.draw(stack, buffers.getBuffer(model.type(1)), light, -1, false);
        if (ink) model.ink(stack, buffers.getBuffer(HULL), LINE);
        if (o != null) key(stack, buffers, light, kind, o.age(partialTick), ink);
        stack.popPose();

        if (o != null && o.mine) prizes(stack, buffers, o, partialTick);
        else if (o == null && far < NAMED) label(stack, buffers, Component.translatable("block.arcaneguilds.crate_" + kind.id()),
                CrateFx.top(kind) + .1, .016f, CrateFx.glow(kind), Mth.clamp((NAMED - far) / 2, 0, 1));
    }

    /** {@code a}: 0 shut to 1 open. */
    private static void pose(VoxelModel m, CrateKind kind, float a, float clock) {
        double first = Math.min(1, a * 3), rest = Math.max(0, a - .3) / .7;
        switch (kind) {
            case VOTE -> {
                m.move("ballot", 0, Math.min(1, a * 3.2) * 7, 0);
                var ballot = m.bones.get("ballot");
                if (ballot != null) ballot.visible = a < .32;
                m.move("tick", 0, 0, -first * .5);
                m.turn("lid", -rest * 1.25, 0, 0);
            }
            case HARVEST -> {
                m.turn("lid", -a * 1.9, 0, 0);
                for (String side : new String[]{"lantern_l", "lantern_r"}) m.turn(side, 0, 0, LedgerEffects.low() ? 0 : Math.sin(clock * .07) * .09);
            }
            case RARE -> m.turn("lid", -a * 1.75, 0, 0);
            case EPIC -> {
                m.turn("lid", -a * 1.6, 0, 0);
                if (!LedgerEffects.low()) for (int i = 0; i < 4; i++) m.turn("flag" + i, 0, Math.sin(clock * .15 + i) * .25, 0);
            }
            case LEGENDARY -> {
                // the eye opens before the lid does
                m.move("lid_up", 0, -first * 2.2, 0);
                m.move("lid_down", 0, first * 1.7, 0);
                m.turn("lid", -rest * 1.6, 0, 0);
            }
            case COSMETIC -> {
                m.turn("door_l", 0, a * 2, 0);
                m.turn("door_r", 0, -a * 2, 0);
            }
        }
    }

    /** The key flies in to the front, turns once and stays in the lock until the lid is up. */
    private static void key(PoseStack stack, MultiBufferSource buffers, int light, CrateKind kind, float age, boolean ink) {
        var key = VoxelModel.get("crate", "key_" + kind.id());
        float size = 1 - CrateFx.ease((age - CrateFx.LID - 2) / 6);
        if (key == null || size <= .01f) return;
        float in = CrateFx.ease(age / CrateFx.TURN), turn = CrateFx.ease((age - CrateFx.TURN) / (CrateFx.LID - CrateFx.TURN));
        key.reset();
        stack.pushPose();
        // model units: 16 to a block, y down, the front is -z
        stack.translate(0, (15 - (1 - in) * 9) / 16, (-13 - (1 - in) * 16) / 16);
        stack.mulPose(Axis.XP.rotationDegrees(90 * in));
        stack.mulPose(Axis.YP.rotationDegrees(180 + 90 * turn + 220 * (1 - in)));
        stack.scale(size, size, size);
        stack.translate(0, -1.5, 0);
        key.draw(stack, buffers.getBuffer(key.type(1)), LightTexture.FULL_BRIGHT, -1, false);
        if (ink) key.ink(stack, buffers.getBuffer(HULL), LINE);
        stack.popPose();
    }

    /** Only for whoever opened it: the prizes that drift past, then the one that was won. */
    private static void prizes(PoseStack stack, MultiBufferSource buffers, CrateFx.Opening o, float partial) {
        float age = o.age(partial);
        if (age < CrateFx.REEL || age >= CrateFx.END) return;
        boolean low = LedgerEffects.low();
        float away = 1 - CrateFx.ease((age - CrateFx.SHUT) / (CrateFx.END - CrateFx.SHUT));
        double top = CrateFx.top(o.kind);
        stack.pushPose();
        stack.translate(.5, top, .5);
        stack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        if (age < CrateFx.PRIZE && !low) {
            float place = o.place(partial), rise = CrateFx.ease((age - CrateFx.REEL) / 8);
            for (int i = Math.max(0, (int) place - 2); i <= Math.min(o.reel.size() - 1, (int) place + 3); i++) {
                float u = i - place, size = (1 - Math.abs(u) / 2.6f) * rise;
                if (size <= .02f) continue;
                stack.pushPose();
                stack.translate(u * STEP, -(1 - rise) * .9 - u * u * .05, -Math.abs(u) * .1);
                stack.scale(size * .5f, size * .5f, size * .5f);
                PrizeArt.draw(stack, buffers, o.reel.get(i));
                stack.popPose();
            }
        } else {
            float grown = low ? CrateFx.ease((age - CrateFx.REEL) / 6) : 1;
            float size = (.5f + .32f * CrateFx.ease((age - CrateFx.PRIZE) / 8)) * grown * away;
            if (size > .01f) {
                stack.scale(size, size, size);
                PrizeArt.draw(stack, buffers, o.won);
            }
        }
        stack.popPose();
        if (age >= CrateFx.reveal()) label(stack, buffers, PrizeArt.name(o.won), top + .68, .018f, PrizeArt.colour(o.won), away);
    }

    private static void label(PoseStack stack, MultiBufferSource buffers, Component text, double up, float size, int rgb, double alpha) {
        var mc = Minecraft.getInstance();
        int a = (int) (255 * alpha);
        if (a < 8 || mc.options.hideGui) return;
        stack.pushPose();
        stack.translate(.5, up, .5);
        stack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        stack.scale(size, -size, size);
        mc.font.drawInBatch8xOutline(text.getVisualOrderText(), -mc.font.width(text) / 2f, -9, a << 24 | rgb & 0xFFFFFF, a << 24 | Materials.INK & 0xFFFFFF,
                stack.last().pose(), buffers, LightTexture.FULL_BRIGHT);
        stack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(CrateBlockEntity crate) {
        return true;
    }

    @Override
    public boolean shouldRender(CrateBlockEntity crate, Vec3 camera) {
        return crate.getBlockPos().distToCenterSqr(camera) < 64 * 64;
    }

    /** NeoForge asks for this before drawing; Fabric doesn't have it. The prizes float above and beside the block. */
    public AABB getRenderBoundingBox(BlockEntity crate) {
        return new AABB(crate.getBlockPos()).inflate(1.6, 0, 1.6).expandTowards(0, 2.6, 0);
    }
}
