package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.registry.ModRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** The Wayfarer's Lacrima floating at its owner's left shoulder while it works, so everyone can see whether it does. */
final class WayfarerFx {
    private WayfarerFx() {}

    private static final double RANGE = 32;
    private static final Set<Integer> LIT = new HashSet<>();
    private static int ticks;
    private static ItemStack stack;

    static void receive(int owner, boolean lit) {
        if (lit) LIT.add(owner);
        else LIT.remove(owner);
    }

    static void tick(Minecraft mc) {
        ticks++;
        if (mc.level == null) LIT.clear();
    }

    static boolean idle() {
        return LIT.isEmpty();
    }

    static void render(PoseStack pose, Vec3 camera, float partial) {
        if (LIT.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (stack == null) stack = new ItemStack(ModRegistry.WAYFARERS_LACRIMA.get());
        var buffers = mc.renderBuffers().bufferSource();
        for (int id : LIT) {
            if (!(mc.level.getEntity(id) instanceof Player p) || p.isInvisible() || p.isSpectator()) continue;
            if (p == mc.player && mc.options.getCameraType().isFirstPerson()) continue;
            double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot)), t = LedgerEffects.low() ? 0 : (ticks + partial) / 20.0;
            Vec3 at = p.getPosition(partial).add(Math.cos(yaw) * .62, p.getBbHeight() * .92 + Math.sin(t * 1.8) * .05, Math.sin(yaw) * .62).subtract(camera);
            if (at.length() > RANGE) continue;
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotation((float) (t * .9)));
            pose.scale(.42f, .42f, .42f);
            mc.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers, mc.level, id);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
