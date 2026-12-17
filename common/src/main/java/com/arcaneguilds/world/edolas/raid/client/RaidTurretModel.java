package com.arcaneguilds.world.edolas.raid.client;

import com.arcaneguilds.world.edolas.raid.RaidTurret;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

/**
 * E4.2: a hangar turret: a plated drum on a gold-ringed base, a gunner's seat, and a turning head with a long
 * lacrima barrel. Uses the Dorma Anim atlas (the same flat zones).
 */
public class RaidTurretModel extends HierarchicalModel<RaidTurret> {
    private final ModelPart root, head;

    public RaidTurretModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        r.addOrReplaceChild("base", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-7, -4, -7, 14, 4, 14)
                .texOffs(0, 64).addBox(-7.5F, -5, -7.5F, 15, 1, 15)
                .texOffs(0, 0).addBox(-5, -12, -5, 10, 7, 10)
                .texOffs(64, 96).addBox(-4, -13, 2, 8, 1, 4), PartPose.offset(0, 24, 0));
        var head = r.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-4, -5, -4, 8, 5, 8)
                .texOffs(64, 20).addBox(-1.5F, -4, -20, 3, 3, 16)
                .texOffs(0, 94).addBox(-2, -4.5F, -8, 4, 4, 2)
                .texOffs(64, 74).addBox(-1.5F, -4, -20.3F, 3, 3, 1), PartPose.offset(0, 11, -3));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RaidTurret e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        head.xRot = -0.05F;
    }
}
