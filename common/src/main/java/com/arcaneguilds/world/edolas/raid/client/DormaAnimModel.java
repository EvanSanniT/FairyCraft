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
 * E4.2: the Dorma Anim, an original lacrima war-machine that stands upright like a knight: two armoured legs, a
 * plated torso with a glowing cockpit canopy in its chest (the pilot rides inside), a clawed left arm and a cannon
 * right arm, gold pauldrons, a dragon's head with a glowing visor and swept horns, folded mechanical wings (spread
 * in the Black Sky) and a heavy tail. Every cube maps into one flat zone of {@code dorma_anim.png}
 * (tools/art/edolas/make_raid.py): hull (0,0), dark metal (64,0), gold (0,64), glow (64,64), crimson (64,96).
 * The renderer scales it up.
 */
public class DormaAnimModel extends HierarchicalModel<DormaAnim> {
    private final ModelPart root, body, head, armL, armR, legL, legR, wingL, wingR, tail;

    public DormaAnimModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = body.getChild("head");
        armL = body.getChild("arm_l");
        armR = body.getChild("arm_r");
        wingL = body.getChild("wing_l");
        wingR = body.getChild("wing_r");
        tail = body.getChild("tail");
        legL = root.getChild("leg_l");
        legR = root.getChild("leg_r");
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        var body = r.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(64, 14).addBox(-5, -3, -3, 10, 3, 6)          // pelvis
                .texOffs(0, 0).addBox(-6.5F, -15, -4, 13, 12, 8)       // torso
                .texOffs(0, 76).addBox(-7, -14, -4.6F, 14, 4, 1)       // gold chest band
                .texOffs(64, 64).addBox(-3, -10.5F, -4.8F, 6, 5, 1)    // cockpit canopy
                .texOffs(64, 96).addBox(-5, 0, -3.4F, 10, 6, 1),       // crimson tabard
                PartPose.offset(0, 12, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-3.5F, -6, -5, 7, 6, 8)
                .texOffs(30, 22).addBox(-2.5F, -4.5F, -10, 5, 4, 5)    // snout
                .texOffs(64, 40).addBox(-2.3F, -1, -9.5F, 4.6F, 1.5F, 4.5F)  // jaw
                .texOffs(64, 72).addBox(-3.6F, -4, -5.3F, 7.2F, 1, 1), // visor
                PartPose.offset(0, -15, -1));
        head.addOrReplaceChild("horn_l", CubeListBuilder.create().texOffs(0, 94).addBox(-0.5F, -0.5F, 0, 1, 1, 6),
                PartPose.offsetAndRotation(3, -5.5F, -1, 0.5F, 0.35F, 0));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create().texOffs(0, 94).addBox(-0.5F, -0.5F, 0, 1, 1, 6),
                PartPose.offsetAndRotation(-3, -5.5F, -1, 0.5F, -0.35F, 0));
        body.addOrReplaceChild("arm_l", CubeListBuilder.create()
                .texOffs(0, 84).addBox(-1, -2.5F, -2.5F, 5, 3, 5)      // pauldron
                .texOffs(64, 24).addBox(0, -1, -2, 4, 12, 4)
                .texOffs(30, 84).addBox(-0.2F, 10, -2.2F, 4.4F, 2, 4.4F), // claw
                PartPose.offset(6.5F, -13, 0));
        body.addOrReplaceChild("arm_r", CubeListBuilder.create()
                .texOffs(0, 84).addBox(-4, -2.5F, -2.5F, 5, 3, 5)
                .texOffs(64, 24).addBox(-4, -1, -2, 4, 8, 4)
                .texOffs(84, 24).addBox(-3.5F, 6, -2, 3, 3, 10)        // cannon barrel
                .texOffs(80, 64).addBox(-3.5F, 6, 7.6F, 3, 3, 1),      // its muzzle glow
                PartPose.offsetAndRotation(-6.5F, -13, 0, 0, 0, 0));
        body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 38).addBox(0, -2, 0, 1, 14, 10),
                PartPose.offsetAndRotation(4, -13, 3, 0.15F, 0.35F, -0.15F));
        body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(0, 38).addBox(-1, -2, 0, 1, 14, 10),
                PartPose.offsetAndRotation(-4, -13, 3, 0.15F, -0.35F, 0.15F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(24, 38).addBox(-1.5F, -1.5F, 0, 3, 3, 12)
                .texOffs(30, 94).addBox(-0.5F, -3, 8, 1, 6, 5), PartPose.offsetAndRotation(0, -1, 3, -0.7F, 0, 0));
        for (int side = -1; side <= 1; side += 2)
            r.addOrReplaceChild(side < 0 ? "leg_r" : "leg_l", CubeListBuilder.create()
                    .texOffs(64, 0).addBox(-2.5F, 0, -2.5F, 5, 7, 5)
                    .texOffs(44, 40).addBox(-2, 6, -2, 4, 6, 4)
                    .texOffs(0, 64).addBox(-3, 10, -4, 6, 2, 7), PartPose.offset(side * 3.5F, 12, 0));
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
        legL.xRot = Mth.cos(limbSwing * 0.5F) * 0.55F * swing;
        legR.xRot = Mth.cos(limbSwing * 0.5F + Mth.PI) * 0.55F * swing;
        armL.xRot = Mth.cos(limbSwing * 0.5F + Mth.PI) * 0.35F * swing + Mth.sin(age * 0.07F) * 0.04F;
        armR.xRot = -0.9F + Mth.sin(age * 0.05F) * 0.05F;  // the cannon arm stays levelled
        body.y += Mth.sin(age * 0.08F) * 0.25F;
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        tail.yRot = Mth.sin(age * 0.06F) * 0.25F;
        if (e.blackSky()) {
            // Wings spread and beat; legs hang.
            float beat = Mth.sin(age * 0.25F) * 0.35F;
            wingL.yRot = 1.2F + beat;
            wingR.yRot = -1.2F - beat;
            legL.xRot = 0.25F;
            legR.xRot = 0.1F;
        }
    }
}
