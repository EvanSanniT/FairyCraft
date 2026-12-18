package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.DrainedHusk;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: a Drained Husk: a gaunt grey figure in a ragged hood and tattered cloak, its jaw hanging slack, with dead,
 * dull lacrima crystals grown through its head, back and shoulder (see {@link EdolasMobMeshes#husk}).
 */
public class HuskModel extends HumanoidModel<DrainedHusk> {
    private final ModelPart cloak, jaw;

    public HuskModel(ModelPart root) {
        super(root);
        cloak = body.getChild("cloak");
        jaw = head.getChild("jaw");
    }

    public static LayerDefinition layer() {
        return EdolasMobMeshes.husk();
    }

    @Override
    public void setupAnim(DrainedHusk e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbAmount * 0.7f, age, headYaw, headPitch);
        AnimationUtils.animateZombieArms(leftArm, rightArm, e.isAggressive(), attackTime, age);
        head.zRot = 0.12f;  // a tired tilt
        cloak.xRot = 0.08f + Math.min(1, limbAmount) * 0.4f;
        jaw.xRot = 0.25f + Mth.sin(age * 0.05f) * 0.08f;
    }
}
