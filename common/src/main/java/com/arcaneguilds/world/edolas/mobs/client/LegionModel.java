package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.Legion;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/**
 * E3.4: the Legion: a long-bodied beast on four short legs, with a raised neck, a horned head, two pairs of
 * jointed wings and a finned tail. Texture 128×64 ({@code tools/art/edolas/make_mobs.py} paints the same boxes).
 */
public class LegionModel extends HierarchicalModel<Legion> {
    private final ModelPart root, body, neck, head, tail1, tail2;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart wingL, wingR, tipL, tipR, backL, backR, backTipL, backTipR;

    public LegionModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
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
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5, -4, -11, 10, 8, 22), PartPose.offset(0, 10, 0));
        var neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(0, 30).addBox(-3, -3, -10, 6, 6, 10),
                PartPose.offsetAndRotation(0, -1, -10, -0.55f, 0, 0));
        neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(32, 30).addBox(-4, -4, -8, 8, 7, 8)
                        .texOffs(76, 0).addBox(-2.5f, -1, -13, 5, 4, 5)
                        .texOffs(96, 0).addBox(-3.5f, -8, -3, 1, 4, 1)
                        .texOffs(96, 0).mirror().addBox(2.5f, -8, -3, 1, 4, 1),
                PartPose.offsetAndRotation(0, 0, -10, 0.55f, 0, 0));
        var tail1 = body.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(0, 46).addBox(-2.5f, -2, 0, 5, 4, 10),
                PartPose.offsetAndRotation(0, -1, 11, -0.15f, 0, 0));
        tail1.addOrReplaceChild("tail2", CubeListBuilder.create()
                        .texOffs(30, 46).addBox(-1.5f, -1.5f, 0, 3, 3, 10)
                        .texOffs(64, 48).addBox(-4, -0.5f, 6, 8, 1, 5),
                PartPose.offset(0, 0, 10));
        float[][] legAt = {{-3.5f, -7}, {3.5f, -7}, {-3.5f, 7}, {3.5f, 7}};
        for (int i = 0; i < 4; i++)
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(64, 0).addBox(-1.5f, 0, -1.5f, 3, 10, 3),
                    PartPose.offset(legAt[i][0], 14, legAt[i][1]));
        wing(body, "wing_l", 1, -4, 14, 10, 12, 8, 64, 13, 64, 24);
        wing(body, "wing_r", -1, -4, 14, 10, 12, 8, 64, 13, 64, 24);
        wing(body, "back_l", 1, 5, 10, 7, 9, 6, 64, 33, 64, 41);
        wing(body, "back_r", -1, 5, 10, 7, 9, 6, 64, 33, 64, 41);
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A jointed wing on side {@code s} (1 left, -1 right): an inner plate and a tip plate. */
    private static void wing(net.minecraft.client.model.geom.builders.PartDefinition body, String name, int s, float z,
                             int w, int d, int tw, int td, int u, int v, int tu, int tv) {
        var inner = CubeListBuilder.create().texOffs(u, v);
        var tip = CubeListBuilder.create().texOffs(tu, tv);
        if (s < 0) {
            inner.mirror().addBox(-w, -0.5f, -d / 2f, w, 1, d);
            tip.mirror().addBox(-tw, -0.5f, -td / 2f, tw, 1, td);
        } else {
            inner.addBox(0, -0.5f, -d / 2f, w, 1, d);
            tip.addBox(0, -0.5f, -td / 2f, tw, 1, td);
        }
        var part = body.addOrReplaceChild(name, inner, PartPose.offset(s * 5, -3.5f, z));
        part.addOrReplaceChild("tip", tip, PartPose.offset(s * w, 0, 0));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Legion e, float limbSwing, float limbAmount, float age, float headYaw, float headPitch) {
        boolean flying = e.flying();
        head.yRot = headYaw * Mth.DEG_TO_RAD * 0.5f;
        neck.yRot = headYaw * Mth.DEG_TO_RAD * 0.3f;
        head.xRot = 0.55f + headPitch * Mth.DEG_TO_RAD * 0.5f;
        float beat = flying ? Mth.sin(age * 0.45f) : Mth.sin(age * 0.08f) * 0.15f;
        float rest = flying ? 0 : 1.05f;  // folded along the back on the ground
        wingL.zRot = -rest + beat * 0.85f;
        wingR.zRot = rest - beat * 0.85f;
        tipL.zRot = flying ? Math.max(0, beat) * 0.5f - 0.1f : 1.9f;
        tipR.zRot = -tipL.zRot;
        float back = flying ? Mth.sin(age * 0.45f - 0.8f) : Mth.sin(age * 0.08f + 1) * 0.15f;
        backL.zRot = -rest + back * 0.7f;
        backR.zRot = rest - back * 0.7f;
        backTipL.zRot = flying ? 0 : 1.9f;
        backTipR.zRot = -backTipL.zRot;
        tail1.yRot = Mth.sin(age * 0.1f) * 0.2f;
        tail2.yRot = Mth.sin(age * 0.1f - 0.7f) * 0.3f;
        tail1.xRot = flying ? 0.05f : -0.15f;
        for (int i = 0; i < 4; i++) {
            legs[i].xRot = flying ? 0.9f : Mth.cos(limbSwing * 0.6662f + (i % 3 == 0 ? 0 : Mth.PI)) * 1.1f * limbAmount;
        }
        body.xRot = flying ? -e.getXRot() * Mth.DEG_TO_RAD * 0.5f : 0;
    }
}
