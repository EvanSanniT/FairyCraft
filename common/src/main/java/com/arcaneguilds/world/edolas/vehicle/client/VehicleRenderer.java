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
 * while the engine runs, engine parts appear once one is fitted, and lacrima parts glow while there's fuel.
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
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        boolean engine = !vehicle.engine().isEmpty();
        boolean running = vehicle.powered();
        float wheel = Mth.lerp(partial, vehicle.spinO, vehicle.spin);
        float prop = running && vehicle.isVehicle() ? (vehicle.tickCount + partial) * 0.9F : 0;
        var buffer = buffers.getBuffer(RenderType.entityCutout(texture));
        for (String name : parts) {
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
        super.render(vehicle, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(LacrimaVehicle vehicle) {
        return texture;
    }
}
