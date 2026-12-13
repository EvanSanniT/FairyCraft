package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.SkyfinRay;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** E3.4: a Skyfin Ray: a flat diamond body with wide, slow-beating wings in two joints and a long whip tail. 64×64. */
public class RayModel extends HierarchicalModel<SkyfinRay> {
    private final ModelPart root, wingL, wingR, tipL, tipR, tail;

    public RayModel(ModelPart root) {
        this.root = root;
        wingL = root.getChild("wing_l");
        wingR = root.getChild("wing_r");
        tipL = wingL.getChild("tip");
        tipR = wingR.getChild("tip");
        tail = root.getChild("tail");
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6, -1, -6, 12, 2, 12)
                        .texOffs(40, 14).addBox(-4, -0.5f, -9, 2, 1, 3)
                        .texOffs(40, 14).mirror().addBox(2, -0.5f, -9, 2, 1, 3),
                PartPose.offset(0, 18, 0));
        var wl = r.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 14).addBox(0, -0.5f, -5, 9, 1, 10), PartPose.offset(6, 18, 0));
        wl.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 25).addBox(0, -0.5f, -3, 7, 1, 6), PartPose.offset(9, 0, 0));
        var wr = r.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(0, 14).mirror().addBox(-9, -0.5f, -5, 9, 1, 10), PartPose.offset(-6, 18, 0));
        wr.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 25).mirror().addBox(-7, -0.5f, -3, 7, 1, 6), PartPose.offset(-9, 0, 0));
        r.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 32).addBox(-0.5f, -0.5f, 0, 1, 1, 14), PartPose.offset(0, 18, 6));
        return LayerDefinition.create(mesh, 64, 64);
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
    }
}
