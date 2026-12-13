package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: the Royal Army's own shape: the humanoid frame plus a helm crest, pauldrons, a tabard and a short cape.
 * Riflemen raise their rifle to the shoulder and lancers couch the lance while they have a target. 64×64.
 */
public class ArmyModel extends HumanoidModel<RoyalSoldier> {
    public ArmyModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition layer() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var r = mesh.getRoot();
        r.getChild("head").addOrReplaceChild("crest", CubeListBuilder.create().texOffs(0, 32).addBox(-0.5f, -12, -3, 1, 4, 7), PartPose.ZERO);
        var body = r.getChild("body");
        body.addOrReplaceChild("tabard", CubeListBuilder.create().texOffs(16, 32).addBox(-3.5f, 1, -2.6f, 7, 14, 1), PartPose.ZERO);
        body.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(34, 32).addBox(-4, 0, 2.1f, 8, 16, 1), PartPose.ZERO);
        r.getChild("right_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(0, 48).addBox(-3.5f, -2.6f, -2.5f, 5, 3, 5), PartPose.ZERO);
        r.getChild("left_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(20, 48).addBox(-1.5f, -2.6f, -2.5f, 5, 3, 5), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(RoyalSoldier e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbAmount, age, headYaw, headPitch);
        if (!e.isAggressive()) return;
        switch (e.rank()) {
            case RIFLEMAN -> {
                rightArm.xRot = -Mth.HALF_PI + head.xRot;
                rightArm.yRot = -0.1f + head.yRot;
                leftArm.xRot = -Mth.HALF_PI + head.xRot;
                leftArm.yRot = 0.55f + head.yRot;
            }
            case LANCER -> {
                rightArm.xRot = -1.1f + Mth.sin(attackTime * Mth.PI) * -0.6f;
                rightArm.yRot = 0.2f;
            }
            default -> {}
        }
    }
}
