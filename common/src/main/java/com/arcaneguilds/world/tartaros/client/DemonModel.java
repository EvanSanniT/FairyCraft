package com.arcaneguilds.world.tartaros.client;

import com.arcaneguilds.world.tartaros.GateBossRules;
import com.arcaneguilds.world.tartaros.GateDemon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * Tartaros T1.4, blocky pass: one gate demon as a box model (shapes from {@link DemonShapes}). Shared bones are
 * animated here: legs stride, arms sway and rise while it marks a Curse, the head follows its target, and each
 * keeper's own parts move (tails sway, wings beat, capes and shrouds stir, skulls circle, a grimoire floats).
 */
public final class DemonModel extends EntityModel<GateDemon> {
    private final int kind;
    private final ModelPart root;
    private final ModelPart head, legL, legR, tail, wingL, wingR, cape, shroud, orbit, hover;
    private final List<ModelPart> left = new ArrayList<>(), right = new ArrayList<>();
    private final List<ModelPart> rising = new ArrayList<>();

    public DemonModel(int kind) {
        super(RenderType::entityCutoutNoCull);
        this.kind = kind;
        this.root = DemonShapes.layer(kind).bakeRoot();
        head = part("head");
        legL = part("leg_l");
        legR = part("leg_r");
        tail = part("tail");
        wingL = part("wing_l");
        wingR = part("wing_r");
        cape = part("cape");
        shroud = part("shroud");
        orbit = part("orbit");
        hover = part("hover");
        for (int k = 0; root.hasChild("arm_l" + k); k++) {
            left.add(root.getChild("arm_l" + k));
            right.add(root.getChild("arm_r" + k));
        }
        // the parts above the hips lift as it breathes and rears up
        for (ModelPart p : new ModelPart[] {part("body"), head, tail, wingL, wingR, cape, shroud})
            if (p != null) rising.add(p);
        rising.addAll(left);
        rising.addAll(right);
    }

    private ModelPart part(String name) {
        return root.hasChild(name) ? root.getChild(name) : null;
    }

    @Override
    public void setupAnim(GateDemon d, float stride, float speed, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean marking = d.marking();
        float lift = Mth.sin(age * .08f) * .35f + (marking ? -1.2f : 0);
        for (ModelPart p : rising) p.y += lift;
        if (head != null) {
            head.yRot = Mth.clamp(headYaw, -60, 60) * Mth.DEG_TO_RAD;
            head.xRot = headPitch * Mth.DEG_TO_RAD + (marking ? -.25f : 0);
        }
        float walk = Mth.cos(stride * .6662f) * 1.1f * speed;
        if (legL != null) legL.xRot = walk;
        if (legR != null) legR.xRot = -walk;
        for (int k = 0; k < left.size(); k++) {
            float sway = Mth.sin(age * .1f + k * 1.3f) * .12f;
            float rest = kind == GateBossRules.NECRO ? -.12f : -.35f + k * .15f;
            float spread = .22f + k * .18f;
            for (int side = 0; side < 2; side++) {
                ModelPart arm = side == 0 ? left.get(k) : right.get(k);
                float s = side == 0 ? -1 : 1;                 // the left arm swings out with -z, the right with +z
                if (marking && !(kind == GateBossRules.NECRO && side == 1)) {
                    arm.xRot = -2.3f + k * .45f + sway * .5f;
                    arm.zRot = -s * (.75f + k * .2f);         // raised, the outward turn flips sign
                } else {
                    arm.xRot = rest + sway * (side == 0 ? 1 : -1) - walk * .6f * (side == 0 ? 1 : -1);
                    arm.zRot = s * spread;
                }
            }
        }
        if (tail != null) {
            tail.yRot = Mth.sin(age * .07f) * .3f;
            tail.xRot = Mth.sin(age * .05f) * .06f;
        }
        if (wingL != null) {
            float beat = Mth.sin(age * (marking ? .32f : .1f)) * (marking ? .45f : .28f);
            wingL.zRot = -beat;
            wingR.zRot = beat;
            wingL.yRot = .25f;
            wingR.yRot = -.25f;
        }
        if (cape != null) cape.xRot = .08f + Mth.sin(age * .06f) * .05f + speed * .4f;
        if (shroud != null) shroud.xRot = .06f + Mth.sin(age * .06f) * .06f + speed * .3f;
        if (orbit != null) orbit.yRot = age * .04f;
        if (hover != null) hover.y += Mth.sin(age * .07f) * .9f;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        root.render(pose, buffer, light, overlay, colour);
    }
}
