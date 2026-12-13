package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** E3.4: an Exceed citizen: a small upright cat with a big head, pointed ears, a long tail and small white wings. 64×32. */
public class ExceedModel extends HierarchicalModel<ExceedCitizen> {
    private final ModelPart root, head, legL, legR, armL, armR, tail, wingL, wingR;

    public ExceedModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
        armL = root.getChild("arm_l");
        armR = root.getChild("arm_r");
        tail = root.getChild("tail");
        wingL = root.getChild("wing_l");
        wingR = root.getChild("wing_r");
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 14).addBox(-3, -6, -2, 6, 6, 4), PartPose.offset(0, 20, 0));
        r.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4, -7, -3.5f, 8, 7, 7)
                        .texOffs(30, 0).addBox(-3.5f, -9, -1, 2, 2, 1)
                        .texOffs(30, 0).mirror().addBox(1.5f, -9, -1, 2, 2, 1),
                PartPose.offset(0, 14, 0));
        r.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(40, 4).addBox(-1, 0, -1, 2, 4, 2), PartPose.offset(1.5f, 20, 0));
        r.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(40, 4).mirror().addBox(-1, 0, -1, 2, 4, 2), PartPose.offset(-1.5f, 20, 0));
        r.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(30, 4).addBox(0, 0, -1, 2, 4, 2), PartPose.offset(3, 14.5f, 0));
        r.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(30, 4).mirror().addBox(-2, 0, -1, 2, 4, 2), PartPose.offset(-3, 14.5f, 0));
        r.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(20, 14).addBox(-0.5f, -0.5f, 0, 1, 1, 6),
                PartPose.offsetAndRotation(0, 19, 2, 0.7f, 0, 0));
        r.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(36, 14).addBox(0, -3, 0, 6, 5, 1),
                PartPose.offsetAndRotation(1, 15.5f, 2, 0, -0.6f, 0));
        r.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(36, 14).mirror().addBox(-6, -3, 0, 6, 5, 1),
                PartPose.offsetAndRotation(-1, 15.5f, 2, 0, 0.6f, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ExceedCitizen e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float walk = Mth.cos(limbSwing * 0.9f) * 1.2f * limbAmount;
        legL.xRot = walk;
        legR.xRot = -walk;
        armL.xRot = -walk * 0.8f;
        armR.xRot = walk * 0.8f;
        tail.yRot = Mth.sin(age * 0.12f) * 0.45f;
        float flutter = Mth.sin(age * 0.25f) * 0.25f;
        wingL.yRot = -0.6f + flutter;
        wingR.yRot = 0.6f - flutter;
    }
}
