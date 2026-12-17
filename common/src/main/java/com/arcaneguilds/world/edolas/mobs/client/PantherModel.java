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
 * The Panther Captain as what he is: an Exceed in his tall battle form. A humanoid frame (so he holds his
 * greatsword like any armed mob) with a cat's head, pointed ears and a muzzle, a long tail, brass-trimmed
 * pauldrons and a belt. Texture: {@code panther_captain_exceed.png} (tools/art/edolas/make_panther.py).
 */
public class PantherModel extends HumanoidModel<RoyalSoldier> {
    private final ModelPart tail;

    public PantherModel(ModelPart root) {
        super(root);
        tail = body.getChild("tail");
    }

    public static LayerDefinition layer() {
        var mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var r = mesh.getRoot();
        var head = r.getChild("head");
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(32, 0).addBox(-1, -3, 0, 2, 3, 1),
                PartPose.offsetAndRotation(2.5F, -8, -1, 0, 0, 0.25F));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(32, 0).addBox(-1, -3, 0, 2, 3, 1),
                PartPose.offsetAndRotation(-2.5F, -8, -1, 0, 0, -0.25F));
        head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(40, 0).addBox(-2, -3, -6, 4, 3, 2), PartPose.ZERO);
        // No hat overlay: the hat region holds the ears and muzzle.
        r.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        var body = r.getChild("body");
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 32).addBox(-1, -1, 0, 2, 2, 12),
                PartPose.offsetAndRotation(0, 11, 2, -0.9F, 0, 0));
        body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(16, 48).addBox(-4, 0, -2, 8, 4, 4,
                new CubeDeformation(0.3F)), PartPose.offset(0, 10, 0));
        r.getChild("right_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(32, 32)
                .addBox(-3.5F, -3, -2.5F, 5, 3, 5), PartPose.ZERO);
        r.getChild("left_arm").addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(32, 32).mirror()
                .addBox(-1.5F, -3, -2.5F, 5, 3, 5), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(RoyalSoldier e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        super.setupAnim(e, limbSwing, limbAmount, age, headYaw, headPitch);
        tail.yRot = Mth.sin(age * 0.1F) * 0.35F;
        tail.xRot = -0.9F + Mth.sin(age * 0.07F) * 0.1F + Math.min(1, limbAmount) * 0.3F;
    }
}
