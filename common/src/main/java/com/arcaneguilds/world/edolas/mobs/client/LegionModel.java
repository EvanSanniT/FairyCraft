package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.Legion;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: the Legion: a long, smooth-coated beast on four clawed legs, with a raised neck, a flat angular head with
 * round beady eyes and two great swept-back horns, two pairs of jointed wings and a long whip tail ending in a fin.
 * Tamed ones wear the Royal Army's saddle and bridle. Geometry and texture come from {@link EdolasMobMeshes#legion}.
 */
public class LegionModel extends HierarchicalModel<Legion> {
    private final ModelPart root, body, neck, head, tail1, tail2, tail3, saddle;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart wingL, wingR, tipL, tipR, backL, backR, backTipL, backTipR;

    public LegionModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
        saddle = body.getChild("saddle");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
        wingL = body.getChild("wing_l");
        wingR = body.getChild("wing_r");
        tipL = wingL.getChild("tip");
        tipR = wingR.getChild("tip");
        backL = body.getChild("back_l");
        backR = body.getChild("back_r");
        backTipL = backL.getChild("tip");
        backTipR = backR.getChild("tip");
    }

    public static LayerDefinition layer() {
        return EdolasMobMeshes.legion();
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Legion e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        boolean flying = e.flying();
        saddle.visible = e.tamed();
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.5f;
        neck.yRot = headYaw * Mth.DEG_TO_RAD * 0.3f;
        head.xRot = 0.55f + headPitch * Mth.DEG_TO_RAD * 0.5f;
        neck.xRot = -0.5f + (flying ? 0.25f : Mth.sin(age * 0.06f) * 0.04f);
        if (flying) {  // spread and beating, the back pair a beat behind
            float beat = Mth.sin(age * 0.45f);
            float back = Mth.sin(age * 0.45f - 0.8f);
            wingL.yRot = wingR.yRot = backL.yRot = backR.yRot = 0;
            wingL.zRot = beat * 0.85f;
            wingR.zRot = -wingL.zRot;
            tipL.zRot = Math.max(0, beat) * 0.5f - 0.1f;
            tipR.zRot = -tipL.zRot;
            backL.zRot = back * 0.7f;
            backR.zRot = -backL.zRot;
            backTipL.zRot = backTipR.zRot = 0;
        } else {  // folded: swept back along the flanks, breathing slightly
            float breathe = Mth.sin(age * 0.08f) * 0.04f;
            wingL.yRot = -1.25f;
            wingR.yRot = 1.25f;
            wingL.zRot = 0.2f + breathe;
            wingR.zRot = -wingL.zRot;
            backL.yRot = -1.35f;
            backR.yRot = 1.35f;
            backL.zRot = 0.15f + breathe;
            backR.zRot = -backL.zRot;
            tipL.zRot = tipR.zRot = backTipL.zRot = backTipR.zRot = 0;
        }
        tail1.yRot = Mth.sin(age * 0.1f) * 0.18f;
        tail2.yRot = Mth.sin(age * 0.1f - 0.7f) * 0.26f;
        tail3.yRot = Mth.sin(age * 0.1f - 1.4f) * 0.34f;
        tail1.xRot = flying ? 0.05f : -0.12f;
        tail2.xRot = flying ? 0 : 0.12f;
        for (int i = 0; i < 4; i++) {
            legs[i].xRot = flying ? 0.9f : Mth.cos(limbSwing * 0.6662f + (i % 3 == 0 ? 0 : Mth.PI)) * 1.1f * limbAmount;
        }
        body.xRot = flying ? -e.getXRot() * Mth.DEG_TO_RAD * 0.5f : 0;
    }
}
