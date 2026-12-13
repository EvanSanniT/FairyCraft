package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.LacrimaMite;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** E3.4: a Lacrima Mite: a flat dark bug with lacrima crystals grown through its back, on six scuttling legs. 64×32. */
public class MiteModel extends HierarchicalModel<LacrimaMite> {
    private final ModelPart root;
    private final ModelPart[] legs = new ModelPart[6];

    public MiteModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 6; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var r = mesh.getRoot();
        r.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3, -2, -4, 6, 3, 8)
                        .texOffs(42, 0).addBox(-1, -6, -2, 2, 4, 2)
                        .texOffs(50, 0).addBox(1, -5, 1, 1, 3, 1)
                        .texOffs(54, 0).addBox(-2, -4, 1, 1, 2, 1),
                PartPose.offset(0, 21, 0));
        r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(28, 0).addBox(-2, -1.5f, -3, 4, 3, 3), PartPose.offset(0, 21, -4));
        for (int i = 0; i < 6; i++) {
            int side = i < 3 ? 1 : -1;
            float z = -2.5f + (i % 3) * 2.5f;
            var leg = CubeListBuilder.create().texOffs(0, 12);
            if (side > 0) leg.addBox(0, -0.5f, -0.5f, 4, 1, 1);
            else leg.mirror().addBox(-4, -0.5f, -0.5f, 4, 1, 1);
            r.addOrReplaceChild("leg" + i, leg, PartPose.offsetAndRotation(side * 3, 21, z, 0, 0, side * 0.6f));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LacrimaMite e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        for (int i = 0; i < 6; i++) {
            int side = i < 3 ? 1 : -1;
            float phase = (i % 2 == 0 ? 0 : Mth.PI) + (i < 3 ? 0 : Mth.PI);
            legs[i].yRot = Mth.cos(limbSwing * 1.6f + phase) * 0.5f * limbAmount;
            legs[i].zRot = side * (0.6f + Math.abs(Mth.sin(limbSwing * 1.6f + phase)) * 0.3f * limbAmount);
        }
    }
}
