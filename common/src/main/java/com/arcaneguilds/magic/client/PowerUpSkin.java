package com.arcaneguilds.magic.client;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.magic.client.fx.Materials;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/**
 * Round 3 of the power-up looks (Evan, Dec 13: "better but I'm not content with it"). The body itself changes
 * instead of a glowing box round each limb: marks painted onto the skin (Dragon Force scales, Demonization's devil
 * marks, White Drive's light veins, Shadow Drive's shadow streaks, God Slayer black bands) and an energy aura that
 * wraps the whole body and flows up over it in the power-up's colour. Both are drawn on copies of the
 * player model posed like the mage, so they follow every limb. All textures are original
 * (tools/art/fx/make_powerup_skins.py).
 */
final class PowerUpSkin {
    private PowerUpSkin() {}

    private static final ResourceLocation SWIRL = tex("swirl"), SCALES = tex("dragon_scales"),
            DEVIL = tex("devil_marks"), LIGHT = tex("light_veins"), SHADOW = tex("shadow_veins"), GOD = tex("god_marks"),
            SEALS = tex("second_origin_seals");

    /**
     * Marks sit just over the skin's outer jacket layer (0.25); the aura hugs the body just outside it. A second,
     * wider shell read as a glass box round the mage on the bench, so there is one.
     */
    private static final float MARKS = .27f, AURA = .4f;
    private static PlayerModel<AbstractClientPlayer> marksWide, marksSlim, auraWide, auraSlim;

    private static ResourceLocation tex(String name) {
        return ArcaneGuilds.id("textures/entity/powerup/" + name + ".png");
    }

    private static PlayerModel<AbstractClientPlayer> model(float grow, boolean slim) {
        var root = LayerDefinition.create(PlayerModel.createMesh(new CubeDeformation(grow), slim), 64, 64).bakeRoot();
        var model = new PlayerModel<AbstractClientPlayer>(root, slim);
        // Only the base body: the outer skin layers would double every face.
        model.hat.visible = false;
        model.jacket.visible = false;
        model.leftSleeve.visible = false;
        model.rightSleeve.visible = false;
        model.leftPants.visible = false;
        model.rightPants.visible = false;
        return model;
    }

    private static PlayerModel<AbstractClientPlayer> posed(PlayerModel<AbstractClientPlayer> parent,
                                                          AbstractClientPlayer player, int which) {
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        if (marksWide == null) {
            marksWide = model(MARKS, false);
            marksSlim = model(MARKS, true);
            auraWide = model(AURA, false);
            auraSlim = model(AURA, true);
        }
        var model = which == 0 ? (slim ? marksSlim : marksWide) : slim ? auraSlim : auraWide;
        parent.copyPropertiesTo(model);
        return model;
    }

    /**
     * Draws the skin marks and the aura for a held power-up. {@code erupt} is ticks since the eruption began: the
     * marks spread in over its first second and the aura flares while it lasts.
     */
    static void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       PlayerModel<AbstractClientPlayer> parent, String preset, String school, int tint, float time,
                       double erupt) {
        float grow = (float) Math.min(1, Math.max(0, erupt / 16.0));
        float flare = erupt >= 0 && erupt < 30 ? (float) (1 - erupt / 30.0) : 0;
        int core = Materials.lighten(tint, .55f);
        ResourceLocation marks;
        int markColour, auraColour;
        boolean glowingMarks = false;
        switch (preset) {
            case "arcaneguilds:dragon_force", "arcaneguilds:fire_dragon_king_mode", "arcaneguilds:lightning_flame_mode",
                    "arcaneguilds:iron_shadow_mode", "arcaneguilds:white_shadow_mode" -> {
                marks = SCALES;
                markColour = Materials.lighten(tint, .08f);
                auraColour = core;
            }
            case "arcaneguilds:white_drive" -> {
                marks = LIGHT;
                markColour = 0xFFE9A6;
                glowingMarks = true;
                auraColour = 0xFFF6D8;
            }
            case "arcaneguilds:shadow_drive" -> {
                marks = SHADOW;
                markColour = 0xFFFFFF;
                auraColour = Materials.lighten(tint, .2f);
            }
            case "arcaneguilds:demonization" -> {
                marks = DEVIL;
                markColour = 0xFFFFFF;
                auraColour = 0xCFF4FF;
            }
            case "arcaneguilds:god_slayer_state" -> {
                marks = GOD;
                markColour = 0xFFFFFF;
                // God Slayers burn black: a dim aura in the element's colour, so the dark marks and flames lead.
                auraColour = Materials.darken(tint, .25f);
            }
            default -> {
                marks = null;
                markColour = 0xFFFFFF;
                auraColour = core;
            }
        }
        if (marks != null && grow > 0) {
            var model = posed(parent, player, 0);
            var buffer = buffers.getBuffer(glowingMarks ? RenderType.eyes(marks) : RenderType.entityTranslucent(marks));
            int colour = argb(glowingMarks ? 1 : grow, glowingMarks ? scale(markColour, grow) : markColour);
            model.renderToBuffer(stack, buffer, glowingMarks ? LightTexture.FULL_BRIGHT : light,
                    OverlayTexture.NO_OVERLAY, colour);
        }
        if (com.arcaneguilds.magic.client.fx.DragonForms.is(preset)) return; // no shell round a Dragon Slayer: DragonForms draws the flames
        // The aura: energy streaks flowing up over the body, flaring in the eruption.
        float pulse = (float) (.85 + .15 * Math.sin(time * .21));
        float strength = Math.min(1, (.45f + .5f * flare) * pulse * Math.max(grow, .4f));
        var model = posed(parent, player, 1);
        model.renderToBuffer(stack, buffers.getBuffer(RenderType.energySwirl(SWIRL, time * .006f % 1, -time * .03f % 1)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb(1, scale(auraColour, strength)));
    }

    /**
     * Step 4.8: glowing seal marks in the school's colour over the body, during the Second Origin release and a
     * prestiged mage's power-ups. {@code strength} 0..1 fades them in and out.
     */
    static void renderSeals(PoseStack stack, MultiBufferSource buffers, AbstractClientPlayer player,
                            PlayerModel<AbstractClientPlayer> parent, int colour, float strength) {
        if (strength <= 0) return;
        var model = posed(parent, player, 0);
        model.renderToBuffer(stack, buffers.getBuffer(RenderType.eyes(SEALS)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, argb(1, scale(Materials.lighten(colour, .25f), Math.min(1, strength))));
    }

    /** Additive layers fade by darkening the colour. */
    private static int scale(int rgb, float k) {
        int r = (int) (((rgb >> 16) & 255) * k), g = (int) (((rgb >> 8) & 255) * k), b = (int) ((rgb & 255) * k);
        return r << 16 | g << 8 | b;
    }

    private static int argb(float alpha, int rgb) {
        return Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24 | (rgb & 0xFFFFFF);
    }
}
