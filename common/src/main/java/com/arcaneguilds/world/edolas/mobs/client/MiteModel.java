package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.LacrimaMite;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: a Lacrima Mite: a plated dark bug with red clustered eyes, mandibles and antennae, lacrima crystals grown
 * through its back and six jointed, scuttling legs (see {@link EdolasMobMeshes#mite}).
 */
public class MiteModel extends HierarchicalModel<LacrimaMite> {
    private final ModelPart root;
    private final ModelPart[] legs = new ModelPart[6];

    public MiteModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 6; i++) legs[i] = root.getChild("leg" + i);
    }

    public static LayerDefinition layer() {
        return EdolasMobMeshes.mite();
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
