package com.arcaneguilds.world.edolas.vehicle.client;

import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import com.arcaneguilds.world.edolas.vehicle.VehicleFrame;
import com.arcaneguilds.world.edolas.vehicle.VehiclePart;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * E2.4: draws a vehicle from its generated model ({@link VehicleModels}). Wheels turn with distance, propellers spin
 * while the engine runs, engine parts appear once one is fitted, and lacrima parts glow while there's fuel. The body leans into turns, lifts
 * its nose and shivers with the engine; a car's wheels stay on the ground and its front ones steer.
 */
public class VehicleRenderer extends EntityRenderer<LacrimaVehicle> {
    private final VehicleFrame frame;
    private final ModelPart root;
    private final String[] parts;
    private final ResourceLocation texture;

    public VehicleRenderer(EntityRendererProvider.Context ctx, VehicleFrame frame) {
        super(ctx);
        this.frame = frame;
        this.root = VehicleModels.of(frame).bakeRoot();
        this.parts = VehicleModels.parts(frame);
        this.texture = ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/vehicle/" + frame.id + ".png");
        this.shadowRadius = frame.width * 0.5f;
    }

    @Override
    public void render(LacrimaVehicle vehicle, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        boolean car = frame.medium == VehicleFrame.Medium.LAND && frame != VehicleFrame.MAGIC_BIKE;
        if (car) pose.pushPose();                // its wheels are drawn from here, without the sway
        float lean = Mth.lerp(partial, vehicle.leanO, vehicle.lean), nose = Mth.lerp(partial, vehicle.noseO, vehicle.nose);
        sway(vehicle, pose, lean, nose, vehicle.tickCount + partial);
        toModel(pose);
        boolean engine = !vehicle.engine().isEmpty();
        boolean running = vehicle.powered();
        float wheel = Mth.lerp(partial, vehicle.spinO, vehicle.spin);
        float prop = running && vehicle.isVehicle() ? (vehicle.tickCount + partial) * 0.9F : 0;
        var buffer = buffers.getBuffer(RenderType.entityCutout(texture));
        for (String name : parts) {
            if (car && name.startsWith("wheel")) continue;
            boolean engineOnly = name.startsWith("engine") || name.startsWith("prop");
            if (engineOnly && !engine) continue;
            if (name.equals("upgrade_armour") && !vehicle.fitted(VehiclePart.ARMOUR)) continue;
            if (name.equals("upgrade_cannon") && !vehicle.fitted(VehiclePart.CANNON)) continue;
            if (name.equals("upgrade_boost") && !vehicle.fitted(VehiclePart.BOOST)) continue;
            ModelPart part = root.getChild(name);
            if (name.startsWith("wheel")) part.xRot = -wheel;
            if (name.startsWith("prop")) part.zRot = prop;
            int lit = (running && name.contains("glow")) || (vehicle.boosting() && name.equals("upgrade_boost"))
                    ? LightTexture.FULL_BRIGHT : light;
            part.render(pose, buffer, lit, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        if (car) {
            toModel(pose);
            for (String name : parts) {
                if (!name.startsWith("wheel")) continue;
                ModelPart part = root.getChild(name);
                part.xRot = -wheel;
                part.yRot = name.startsWith("wheel_front") ? lean * STEER : 0;
                part.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
            }
            pose.popPose();
        }
        super.render(vehicle, yaw, partial, pose, buffers, light);
    }

    /** How far a car's front wheels turn, in radians. */
    private static final float STEER = 0.35F;

    private static void toModel(PoseStack pose) {
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
    }

    /** Small angles only: the riders sit still, so the seat must not swing away from them. */
    private void sway(LacrimaVehicle vehicle, PoseStack pose, float lean, float nose, float time) {
        float roll, pitch, lift = 0, pivot = 0.6F;
        switch (frame.medium) {
            case LAND -> {
                boolean bike = frame == VehicleFrame.MAGIC_BIKE;
                roll = lean * (bike ? 9 : -2.5F);       // a bike leans in, a car's body is thrown outwards
                pitch = nose * (bike ? 1 : 1.5F);
                if (bike) pivot = 0;
                if (vehicle.running()) lift = Mth.sin(time * 2.2F) * 0.006F;
            }
            case WATER -> {
                roll = lean * 5 + Mth.sin(time * 0.09F);
                pitch = nose * 4 + Mth.sin(time * 0.07F) * 0.7F;
                lift = Mth.sin(time * 0.08F) * 0.02F;
            }
            case AIR -> {
                roll = lean * (frame == VehicleFrame.SKY_SKIFF ? 6 : 4);
                pitch = nose * 6;
                if (vehicle.running()) lift = Mth.sin(time * 0.06F) * 0.03F;
            }
            default -> {
                roll = lean * 7;
                pitch = nose * 7;
            }
        }
        pose.translate(0, pivot + lift, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-roll));
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(0, -pivot, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(LacrimaVehicle vehicle) {
        return texture;
    }
}
