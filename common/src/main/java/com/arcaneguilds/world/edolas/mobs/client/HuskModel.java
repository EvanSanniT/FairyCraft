package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.DrainedHusk;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** E3.4: a Drained Husk: a gaunt grey figure with dead, dull crystals jutting from its head, back and shoulder. 64×64. */
public class HuskModel extends HumanoidModel<DrainedHusk> {
    public HuskModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition layer() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var r = mesh.getRoot();
        r.getChild("head").addOrReplaceChild("crystals", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-3, -11, -1, 2, 3, 2)
                .texOffs(8, 32).addBox(1, -10, 0, 1, 2, 1), PartPose.ZERO);
        r.getChild("body").addOrReplaceChild("crystals", CubeListBuilder.create()
                .texOffs(12, 32).addBox(-2, 1, 2, 3, 5, 3)
                .texOffs(24, 32).addBox(1.5f, 5, 2, 2, 3, 2), PartPose.ZERO);
        r.getChild("right_arm").addOrReplaceChild("crystal", CubeListBuilder.create()
                .texOffs(32, 32).addBox(-3, -4.5f, -1, 2, 3, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(DrainedHusk e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbAmount * 0.7f, age, headYaw, headPitch);
        AnimationUtils.animateZombieArms(leftArm, rightArm, e.isAggressive(), attackTime, age);
    }
}
