package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.SkyfinRay;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: a Skyfin Ray: a flat spotted body with head lobes and a dorsal ridge, wide manta wings in two joints and a
 * long barbed whip tail (see {@link EdolasMobMeshes#ray}).
 */
public class RayModel extends HierarchicalModel<SkyfinRay> {
    private final ModelPart root, wingL, wingR, tipL, tipR, tail, tail2;

    public RayModel(ModelPart root) {
        this.root = root;
        wingL = root.getChild("wing_l");
        wingR = root.getChild("wing_r");
        tipL = wingL.getChild("tip");
        tipR = wingR.getChild("tip");
        tail = root.getChild("tail");
        tail2 = tail.getChild("tail2");
    }

    public static LayerDefinition layer() {
        return EdolasMobMeshes.ray();
    }
    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SkyfinRay e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        float beat = Mth.sin(age * 0.12f);
        wingL.zRot = beat * 0.35f;
        wingR.zRot = -beat * 0.35f;
        tipL.zRot = Mth.sin(age * 0.12f - 0.9f) * 0.45f;
        tipR.zRot = -tipL.zRot;
        tail.yRot = Mth.sin(age * 0.07f) * 0.25f;
        tail.xRot = Mth.sin(age * 0.12f - 1.5f) * 0.15f;
        tail2.yRot = Mth.sin(age * 0.07f - 0.9f) * 0.35f;
    }
}
