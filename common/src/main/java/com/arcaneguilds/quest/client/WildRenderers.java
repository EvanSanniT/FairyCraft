package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.WildBandit;
import com.arcaneguilds.quest.WildMobs;
import com.arcaneguilds.quest.WildMage;
import com.arcaneguilds.quest.WildVulcan;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Monster;

/** Draws the folk of the wilds on the models in {@link WildMeshes}. */
public final class WildRenderers {
    private WildRenderers() {}

    static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/wild/" + name + ".png");
    }

    public static void register() {
        EntityRendererRegistry.register(WildMobs.BANDIT, ctx -> new HumanoidMobRenderer<WildBandit, Folk<WildBandit>>(ctx, new Folk<>(WildMeshes.folk().bakeRoot()), .5f) {
            @Override
            public ResourceLocation getTextureLocation(WildBandit e) {
                return tex("bandit_" + e.role().name().toLowerCase(java.util.Locale.ROOT));
            }

            @Override
            protected void scale(WildBandit e, PoseStack pose, float partial) {
                if (e.role() == WildBandit.Role.BRUTE) pose.scale(1.18f, 1.15f, 1.18f);
            }
        });
        EntityRendererRegistry.register(WildMobs.DARK_MAGE, ctx -> new HumanoidMobRenderer<WildMage, Folk<WildMage>>(ctx, new Folk<>(WildMeshes.folk().bakeRoot()), .5f) {
            @Override
            public ResourceLocation getTextureLocation(WildMage e) {
                return tex(e.element() == WildMage.Element.SHADOW ? "dark_mage" : "dark_mage_" + e.element().name().toLowerCase(java.util.Locale.ROOT));
            }
        });
        EntityRendererRegistry.register(WildMobs.VULCAN, ctx -> new MobRenderer<WildVulcan, Vulcan>(ctx, new Vulcan(WildMeshes.vulcan().bakeRoot()), 1) {
            @Override
            public ResourceLocation getTextureLocation(WildVulcan e) {
                return tex("vulcan_" + e.coat());
            }
        });
        BeastRenderers.register();
    }

    /** One figure for all of them: each look shows only its own kit (HIDDEN in make_wild_mobs.py lists the same parts). */
    private static final class Folk<T extends Monster> extends HumanoidModel<T> {
        private final ModelPart hood, scarf, band, horns, vest, skirt, cloak, pad;

        Folk(ModelPart root) {
            super(root);
            hood = head.getChild("hood");
            scarf = head.getChild("scarf");
            band = head.getChild("band");
            horns = head.getChild("horns");
            vest = body.getChild("vest");
            skirt = body.getChild("skirt");
            cloak = body.getChild("cloak");
            pad = rightArm.getChild("pad");
            hat.visible = false;
        }

        @Override
        public void setupAnim(T e, float swing, float amount, float age, float yaw, float pitch) {
            var role = e instanceof WildBandit b ? b.role() : null;
            boolean bow = role == WildBandit.Role.ARCHER && e.isAggressive() && e.isUsingItem();
            rightArmPose = bow ? ArmPose.BOW_AND_ARROW : e.getMainHandItem().isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
            leftArmPose = bow ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
            super.setupAnim(e, swing, amount, age, yaw, pitch);
            hood.visible = role == null || role == WildBandit.Role.ARCHER;
            cloak.visible = hood.visible;
            scarf.visible = band.visible = role == WildBandit.Role.RAIDER;
            horns.visible = pad.visible = role == WildBandit.Role.BRUTE;
            vest.visible = role != WildBandit.Role.BRUTE;
            skirt.visible = role == null || role == WildBandit.Role.BRUTE;
            cloak.xRot = .08f + Math.min(1, amount) * .5f;
            if (e instanceof WildMage m && m.casting()) {
                rightArm.xRot = -1.55f + head.xRot + Mth.sin(age * .5f) * .05f;
                rightArm.yRot = -.1f + head.yRot;
                leftArm.xRot = -.6f;
                leftArm.zRot = -.5f;
            }
        }
    }

    /** Goes on its feet and knuckles, and swings both long arms to strike. */
    private static final class Vulcan extends HierarchicalModel<WildVulcan> {
        private final ModelPart root, head, body, armL, armR, legL, legR;

        Vulcan(ModelPart root) {
            this.root = root;
            head = root.getChild("head");
            body = root.getChild("body");
            armL = root.getChild("arm_l");
            armR = root.getChild("arm_r");
            legL = root.getChild("leg_l");
            legR = root.getChild("leg_r");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(WildVulcan e, float swing, float amount, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            float step = Math.min(1, amount), hit = Mth.sin(attackTime * Mth.PI), breath = Mth.sin(age * .08f);
            head.yRot = yaw * Mth.DEG_TO_RAD * .8f;
            head.xRot = pitch * Mth.DEG_TO_RAD - hit * .25f;
            body.xRot += breath * .02f + step * .12f;
            legL.xRot = Mth.cos(swing * .55f) * 1.1f * step;
            legR.xRot = -legL.xRot;
            armL.xRot = -Mth.cos(swing * .55f) * .9f * step - .1f - hit * 2.1f + breath * .04f;
            armR.xRot = Mth.cos(swing * .55f) * .9f * step - .1f - hit * 2.1f - breath * .04f;
            armL.zRot = -.12f - breath * .03f;
            armR.zRot = .12f + breath * .03f;
            if (!e.onGround()) {                                            // in the air: arms up and wide
                armL.xRot = armR.xRot = -2.2f;
                armL.zRot = -.5f;
                armR.zRot = .5f;
            }
        }
    }
}
