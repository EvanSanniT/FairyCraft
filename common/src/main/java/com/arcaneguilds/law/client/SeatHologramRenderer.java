package com.arcaneguilds.law.client;

import com.arcaneguilds.law.SeatHologram;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.SkullBlockEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** A see-through blue picture of a seat's owner in their own skin, larger than life, standing in a cone of light over the chair. */
public class SeatHologramRenderer extends EntityRenderer<SeatHologram> {
    private static final Map<UUID, CompletableFuture<Optional<GameProfile>>> PROFILES = new HashMap<>();

    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** How big the picture is, and how high over the floor its feet are: above the seat of the chair. */
    private static final float SIZE = 1.8f, FEET = 1.15f;

    private final PlayerModel<Player> wide, slim;

    public SeatHologramRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public void render(SeatHologram h, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (h.here()) return;
        boolean free = h.owner() == null;
        var skin = free ? null : skin(h.owner());
        var model = !free && skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
        float t = h.tickCount + partial + h.seat() * 37, breath = (float) Math.sin(t * .06) * .03f;
        float flicker = (float) Math.sin(t * 1.7) > .97f ? .55f : 1 - .07f * (float) (1 - Math.sin(t * .35));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - h.getYRot()));
        pose.translate(0, 0, -.25);                                           // in front of the chair's back
        beam(pose, buffers.getBuffer(RenderType.dragonRays()), flicker * (free ? .5f : 1));
        pose.translate(0, FEET + 1.5f * SIZE + breath, 0);
        pose.scale(-SIZE, -SIZE, SIZE);
        stand(model, t);
        // A free seat shows a plain shape of light; an owner their own skin, washed in blue.
        var texture = free ? WHITE : skin.texture();
        int colour = free ? (int) (70 * flicker) << 24 | 0x58B4FF : (int) (245 * flicker) << 24 | 0xD0F0FF;
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(texture)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
        if (!free) model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, (int) (35 * flicker) << 24 | 0x58B4FF);
        pose.popPose();
        super.render(h, yaw, partial, pose, buffers, light);
    }

    /** The light the picture is made of: a cone that opens upwards from the chair and fades out. */
    private static void beam(PoseStack pose, VertexConsumer out, float strength) {
        var at = pose.last().pose();
        int sides = 12, low = (int) (120 * strength);
        for (int i = 0; i < sides; i++) {
            double a = Math.PI * 2 * i / sides, b = Math.PI * 2 * (i + 1) / sides;
            float ax = (float) Math.cos(a), az = (float) Math.sin(a), bx = (float) Math.cos(b), bz = (float) Math.sin(b);
            float y0 = FEET - .45f, y1 = FEET + 2.4f;
            out.addVertex(at, ax * .12f, y0, az * .12f).setColor(80, 180, 255, low);
            out.addVertex(at, ax * .95f, y1, az * .95f).setColor(80, 180, 255, 0);
            out.addVertex(at, bx * .95f, y1, bz * .95f).setColor(80, 180, 255, 0);
            out.addVertex(at, bx * .95f, y1, bz * .95f).setColor(80, 180, 255, 0);
            out.addVertex(at, bx * .12f, y0, bz * .12f).setColor(80, 180, 255, low);
            out.addVertex(at, ax * .12f, y0, az * .12f).setColor(80, 180, 255, low);
        }
    }

    /** Upright with folded hands, looking slowly over the hall. */
    private static void stand(PlayerModel<Player> m, float t) {
        m.setAllVisible(true);
        m.head.xRot = .06f + (float) Math.sin(t * .031) * .05f;
        m.head.yRot = (float) Math.sin(t * .017) * .3f;
        m.hat.copyFrom(m.head);
        m.rightArm.xRot = m.leftArm.xRot = -.55f;
        m.rightArm.yRot = -.45f;
        m.leftArm.yRot = .45f;
        m.rightArm.zRot = m.leftArm.zRot = 0;
        m.rightLeg.xRot = m.leftLeg.xRot = m.rightLeg.yRot = m.leftLeg.yRot = 0;
        m.rightLeg.zRot = .03f;
        m.leftLeg.zRot = -.03f;
        m.rightSleeve.copyFrom(m.rightArm);
        m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg);
        m.leftPants.copyFrom(m.leftLeg);
        m.jacket.copyFrom(m.body);
    }

    /** The owner's skin from the player list, or asked for once like a player head's when they are offline. */
    private static PlayerSkin skin(UUID id) {
        var mc = Minecraft.getInstance();
        var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
        if (info != null) return info.getSkin();
        var profile = PROFILES.computeIfAbsent(id, SkullBlockEntity::fetchGameProfile).getNow(Optional.empty());
        return profile.map(p -> mc.getSkinManager().getInsecureSkin(p)).orElseGet(() -> DefaultPlayerSkin.get(id));
    }

    @Override
    public ResourceLocation getTextureLocation(SeatHologram h) {
        return h.owner() == null ? DefaultPlayerSkin.getDefaultTexture() : skin(h.owner()).texture();
    }
}
