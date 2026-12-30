package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.QuestNpc;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * Step 4.3: a quest giver on the player model, in the outfit its {@code look} names (textures/entity/quest/).
 * Step 4.11: a gold "!" over its title when it offers you a quest, a "?" when it waits for you.
 */
public class QuestNpcRenderer extends HumanoidMobRenderer<QuestNpc, PlayerModel<QuestNpc>> {
    public QuestNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        addLayer(new ResidentLayer(this));
        addLayer(new StoryMageRenderer.ExtraLayer<>(this, n -> StoryOutfits.resident(n.person())));
    }

    @Override
    public ResourceLocation getTextureLocation(QuestNpc npc) {
        String look = npc.look();
        if (look == null || look.isBlank() || !look.matches("[a-z0-9_]+")) look = "guild_mage";
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/" + look + ".png");
    }

    @Override
    protected void renderNameTag(QuestNpc npc, Component name, PoseStack pose, MultiBufferSource buffers, int light,
                                 float partial) {
        super.renderNameTag(npc, name, pose, buffers, light, partial);
        int mark = com.arcaneguilds.magic.client.ClientPayloads.questMark(npc.person());
        if (mark == 0) return;
        pose.pushPose();
        pose.translate(0, 0.32, 0);
        super.renderNameTag(npc, Component.literal(mark == 2 ? "?" : "!")
                .withStyle(s -> s.withColor(mark == 2 ? 0x9fe0ff : 0xffc23a).withBold(true)), pose, buffers, light, partial);
        pose.popPose();
    }
}
