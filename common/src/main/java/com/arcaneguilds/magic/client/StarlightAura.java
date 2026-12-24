package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.fx.StarlightModels;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * The Starlight aura round each Spirit World keeper (PR 185's CelestialAura, moved onto the effects pass): a seal
 * turning on the ground, a constellation halo behind the shoulders, and up to ten sparkles drifting up. Far away
 * (18 blocks) or with particles turned down, only the halo and two stars stay; it fades out from 24 to 32 blocks.
 * The sprites are textures/spirit_aura/&lt;sign&gt;.png (tools/art/starlight/art.cjs). HostFx queues the keepers
 * while the canvas draws; {@link #render} draws them after the canvas closes, like {@link PowerUpAura}.
 */
final class StarlightAura {
    private StarlightAura() {}

    private record Queued(Vec3 feet, int id, float age, int seed, float alpha) {}

    private static final List<Queued> QUEUE = new ArrayList<>();
    private static final RenderType[] LAYERS = new RenderType[StarlightModels.IDS.length];
    // Height and spread of each Lineup 1 body, in blocks (CelestialAura.HEIGHT and SPAN).
    private static final float[] HEIGHT = {2.129f, 2.002f, 1.438f, 2.191f, 2.191f, 1.065f, 2.191f, 2.002f, 1.377f,
            2.191f, 2.191f, 1.502f, 2.128f, 2.002f, .752f, 1.876f};
    private static final float[] SPAN = {2.129f, 2.002f, 1.438f, 2.191f, 2.191f, 1.350f, 2.191f, 2.002f, 1.377f,
            2.191f, 2.191f, 1.502f, 2.128f, 2.002f, .798f, 1.876f};

    /** Queues a keeper's aura: feet relative to the camera, Lineup 1 model id, age in ticks, a per-entity seed. */
    static void queue(Vec3 feet, int id, double age, int seed) {
        queue(feet, id, age, seed, 1f);
    }

    /** The same, faded by {@code alpha} as a summoned spirit comes and goes. */
    static void queue(Vec3 feet, int id, double age, int seed, float alpha) {
        if (id >= 0 && id < LAYERS.length && feet.lengthSqr() < 1024)
            QUEUE.add(new Queued(feet, id, (float) age, seed, alpha));
    }

    private static RenderType layer(int id) {
        if (LAYERS[id] == null) {
            ResourceLocation tex = ArcaneGuilds.id("textures/spirit_aura/" + StarlightModels.IDS[id] + ".png");
            LAYERS[id] = RenderType.entityTranslucentEmissive(tex, false);
        }
        return LAYERS[id];
    }

    static void render(PoseStack pose) {
        if (QUEUE.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) {
            QUEUE.clear();
            return;
        }
        var camera = mc.gameRenderer.getMainCamera();
        float yaw = camera.getYRot(), pitch = camera.getXRot();
        boolean reduced = mc.options.particles().get() != ParticleStatus.ALL;
        var buffers = mc.renderBuffers().bufferSource();
        for (Queued q : QUEUE) {
            pose.pushPose();
            pose.translate(q.feet().x, q.feet().y, q.feet().z);
            emit(pose, buffers.getBuffer(layer(q.id())), q.id(), q.age(), q.seed(), yaw, pitch, q.feet().lengthSqr(),
                    0, reduced, q.alpha());
            pose.popPose();
        }
        QUEUE.clear();
        buffers.endBatch();
    }

    private static void emit(PoseStack ps, VertexConsumer v, int i, float age, int seed, float yaw, float pitch,
                             double d2, float flash, boolean reduced, float alpha) {
        float h = HEIGHT[i], r = SPAN[i], t = age * .05f + (seed & 255) * .43f;
        float fade = alpha * Math.clamp((float) ((1024 - d2) / 448), 0f, 1f);
        float pulse = Math.clamp(flash, 0f, 1f), wave = (float) Math.sin(t * 2);
        boolean near = !reduced && d2 < 324;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-yaw));
        // The seal on the ground.
        ps.pushPose();
        ps.translate(0, .024, 0);
        ps.mulPose(Axis.XP.rotationDegrees(90));
        ps.mulPose(Axis.ZP.rotationDegrees(16 * t));
        if (near) quad(ps, v, r * (1.12f + .14f * pulse), fade * (.69f + .21f * pulse), 256, 0, 256);
        ps.popPose();
        // The constellation halo behind the shoulders.
        ps.pushPose();
        ps.translate(0, h * .555f + .018f * wave, -r * .42f);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        quad(ps, v, r * (1.51f + .09f * pulse), fade * (.72f + .09f * wave + .18f * pulse), 0, 0, 256);
        ps.popPose();
        // Sparkles rising round the body, kept out of the face.
        int count = near ? 10 : 2;
        for (int j = 0; j < count; j++) {
            double phase = t * .95 + j * 2.39996;
            double f = t * .22 + j * .381966;
            f -= Math.floor(f);
            double x = Math.cos(phase) * r * (.57 + .04 * Math.sin(phase * 2));
            double z = Math.sin(phase) * r * .41;
            if (Math.abs(x) < r * .36 && z > 0 && f > .4) continue;
            ps.pushPose();
            ps.translate(x, h * (.06 + f * 1.1), z);
            ps.mulPose(Axis.XP.rotationDegrees(pitch));
            quad(ps, v, r * (.105f + .048f * (float) Math.sin(phase * 3) + .07f * pulse), fade * (float) Math.sin(f * Math.PI),
                    j % 3 == 0 ? 128 : 0, 256, 128);
            ps.popPose();
        }
        ps.popPose();
    }

    private static void quad(PoseStack ps, VertexConsumer v, float size, float alpha, int u, int w, int length) {
        int a = Math.clamp(Math.round(alpha * 255), 0, 255);
        float b = size * .5f;
        if (a < 3) return;
        var p = ps.last();
        vertex(v, p, -b, b, u, w, a);
        vertex(v, p, -b, -b, u, w + length, a);
        vertex(v, p, b, -b, u + length, w + length, a);
        vertex(v, p, b, b, u + length, w, a);
    }

    private static void vertex(VertexConsumer v, PoseStack.Pose p, float x, float y, int u, int w, int a) {
        v.addVertex(p, x, y, 0).setColor(255, 255, 255, a).setUv(u / 512f, w / 512f)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(p, 0, 0, 1);
    }
}
