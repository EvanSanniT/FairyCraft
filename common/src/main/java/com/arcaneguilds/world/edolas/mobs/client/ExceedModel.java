package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: an Exceed citizen: a small upright cat with a big head, big round eyes, pointed ears, a long tail and white
 * feathered wings, dressed by coat: a tunic and satchel (coat 0), an Extalian guard's uniform with cap and apron
 * (coat 1), or a dress and scarf (coat 2). Geometry and texture come from {@link EdolasMobMeshes#exceed}.
 */
public class ExceedModel extends HierarchicalModel<ExceedCitizen> {
    private final ModelPart root, head, legL, legR, armL, armR, tail, tailTip, wingL, wingR, hat, apron, scarf, satchel;

    public ExceedModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
        armL = root.getChild("arm_l");
        armR = root.getChild("arm_r");
        tail = root.getChild("tail");
        tailTip = tail.getChild("tip");
        wingL = root.getChild("wing_l");
        wingR = root.getChild("wing_r");
        hat = head.getChild("hat");
        var body = root.getChild("body");
        apron = body.getChild("apron");
        scarf = body.getChild("scarf");
        satchel = body.getChild("satchel");
    }

    public static LayerDefinition layer() {
        return EdolasMobMeshes.exceed();
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ExceedCitizen e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        int coat = e.coat();
        satchel.visible = coat == 0;
        hat.visible = apron.visible = coat == 1;
        scarf.visible = coat == 2;
        head.yRot = headYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.zRot = Mth.sin(age * 0.05f) * 0.04f;
        float walk = Mth.cos(limbSwing * 0.9f) * 1.2f * limbAmount;
        legL.xRot = walk;
        legR.xRot = -walk;
        armL.xRot = -walk * 0.8f;
        armR.xRot = walk * 0.8f;
        tail.yRot = Mth.sin(age * 0.12f) * 0.45f;
        tailTip.yRot = Mth.sin(age * 0.12f - 0.8f) * 0.5f;
        float flutter = Mth.sin(age * 0.25f) * 0.25f;
        wingL.yRot = -0.6f + flutter;
        wingR.yRot = 0.6f - flutter;
    }
}
