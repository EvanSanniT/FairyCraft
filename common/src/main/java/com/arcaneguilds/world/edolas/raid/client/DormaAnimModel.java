package com.arcaneguilds.world.edolas.raid.client;

import com.arcaneguilds.world.edolas.raid.DormaAnim;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * E4.2: the Dorma Anim, an original lacrima war-machine on four pillar legs: a plated box body with a glowing core
 * on its chest, a twin cannon on its back, a long neck and an angular visored head with swept horns, folded
 * mechanical wings (spread in the Black Sky) and a bladed tail. Every cube maps into one flat zone of
 * {@code dorma_anim.png} (tools/art/edolas/make_raid.py): hull (0,0), dark metal (64,0), gold (0,64), glow (64,64),
 * crimson (64,96). The renderer scales it up.
 */
public class DormaAnimModel extends HierarchicalModel<DormaAnim> {
    // Zone origins.
    private static final int HU = 0, HV = 0, DU = 64, DV = 0, GU = 0, GV = 64, LU = 64, LV = 64, CU = 64, CV = 96;

    private final ModelPart root, body, neck, head, wingL, wingR, tail, tailTip, cannon;
    private final ModelPart[] legs = new ModelPart[4];

    public DormaAnimModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        wingL = body.getChild("wing_l");
        wingR = body.getChild("wing_r");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tip");
        cannon = body.getChild("cannon");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(HU, HV).addBox(-6, -5, -9, 12, 10, 18)
                .texOffs(DU, DV).addBox(-2, -7, -7, 4, 2, 14)
                .texOffs(GU, GV).addBox(-6.5F, -4, -9.6F, 13, 8, 1)
                .texOffs(LU, LV).addBox(-1.5F, -1.5F, -10.2F, 3, 3, 1)
                .texOffs(CU, CV).addBox(-6.3F, 2, -8, 1, 3, 14)
                .texOffs(CU, CV).addBox(5.3F, 2, -8, 1, 3, 14), PartPose.offset(0, 7, 0));
        body.addOrReplaceChild("cannon", CubeListBuilder.create()
                .texOffs(GU, GV + 20).addBox(-4, -2, -2, 8, 3, 5)
                .texOffs(DU, DV + 20).addBox(-3, -3.5F, -14, 2, 2, 12)
                .texOffs(DU, DV + 20).addBox(1, -3.5F, -14, 2, 2, 12)
                .texOffs(LU, LV + 10).addBox(-3, -3.5F, -14.3F, 2, 2, 1)
                .texOffs(LU, LV + 10).addBox(1, -3.5F, -14.3F, 2, 2, 1), PartPose.offset(0, -6, 3));
        var neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(HU, HV + 30).addBox(-2.5F, -2.5F, -8, 5, 5, 8)
                .texOffs(GU + 30, GV).addBox(-3, -3, -7, 6, 1, 2)
                .texOffs(GU + 30, GV).addBox(-3, -3, -3, 6, 1, 2), PartPose.offsetAndRotation(0, -2, -9, 0.55F, 0, 0));
        var head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(HU + 28, HV + 30).addBox(-3.5F, -3, -7, 7, 5, 7)
                .texOffs(DU, DV + 36).addBox(-3, 1.5F, -6.5F, 6, 2, 6)
                .texOffs(LU, LV + 20).addBox(-3.6F, -1.5F, -7.2F, 7.2F, 1, 1)
                .texOffs(CU, CV + 12).addBox(-1, -4, -6, 2, 1, 6), PartPose.offsetAndRotation(0, 0, -8, -0.55F, 0, 0));
        head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(GU, GV + 34).addBox(-0.5F, -0.5F, 0, 1, 1, 6),
                PartPose.offsetAndRotation(3, -2.5F, -2, 0.45F, 0.35F, 0));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(GU, GV + 34).addBox(-0.5F, -0.5F, 0, 1, 1, 6),
                PartPose.offsetAndRotation(-3, -2.5F, -2, 0.45F, -0.35F, 0));
        body.addOrReplaceChild("wing_l", CubeListBuilder.create()
                .texOffs(HU, HV + 46).addBox(0, -1, 0, 1, 8, 13)
                .texOffs(GU + 30, GV + 10).addBox(0, -1.5F, 0, 1, 1, 13), PartPose.offsetAndRotation(6, -4, -4, 0, 0, -0.25F));
        body.addOrReplaceChild("wing_r", CubeListBuilder.create()
                .texOffs(HU, HV + 46).addBox(-1, -1, 0, 1, 8, 13)
                .texOffs(GU + 30, GV + 10).addBox(-1, -1.5F, 0, 1, 1, 13), PartPose.offsetAndRotation(-6, -4, -4, 0, 0, 0.25F));
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(HU + 32, HV + 46).addBox(-1.5F, -1.5F, 0, 3, 3, 10), PartPose.offsetAndRotation(0, -2, 9, -0.25F, 0, 0));
        tail.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(DU + 30, DV + 40).addBox(-1, -1, 0, 2, 2, 8)
                .texOffs(GU + 30, GV + 30).addBox(-0.5F, -3, 4, 1, 6, 5), PartPose.offsetAndRotation(0, 0, 10, 0.2F, 0, 0));
        float[][] at = {{4.5F, -6}, {-4.5F, -6}, {4.5F, 6}, {-4.5F, 6}};
        for (int i = 0; i < 4; i++)
            r.addOrReplaceChild("leg" + i, CubeListBuilder.create()
                    .texOffs(DU, DV + 50).addBox(-2, 0, -2, 4, 11, 4)
                    .texOffs(GU + 30, GV + 44).addBox(-2.5F, 10, -3, 5, 3, 5)
                    .texOffs(GU + 30, GV + 54).addBox(-2.3F, 3, -2.3F, 4.6F, 2, 4.6F), PartPose.offset(at[i][0], 11, at[i][1]));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(DormaAnim e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        root().getAllParts().forEach(ModelPart::resetPose);
        float swing = Math.min(limbAmount, 1);
        for (int i = 0; i < 4; i++) {
            float phase = (i == 0 || i == 3) ? 0 : Mth.PI;
            legs[i].xRot = Mth.cos(limbSwing * 0.45F + phase) * 0.5F * swing;
        }
        body.y += Mth.sin(age * 0.08F) * 0.3F;
        neck.yRot = headYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.3F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F;
        tail.yRot = Mth.sin(age * 0.06F) * 0.25F;
        tailTip.yRot = Mth.sin(age * 0.06F - 0.8F) * 0.35F;
        cannon.xRot = -0.08F + Mth.sin(age * 0.05F) * 0.04F;
        if (e.blackSky()) {
            // Wings spread and beat; legs tuck up under it.
            float beat = Mth.sin(age * 0.25F) * 0.35F;
            wingL.zRot = -1.35F + beat;
            wingR.zRot = 1.35F - beat;
            for (ModelPart leg : legs) leg.xRot = 0.6F;
        }
    }
}
