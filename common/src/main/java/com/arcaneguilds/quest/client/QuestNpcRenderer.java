package com.arcaneguilds.quest.client;

import com.arcaneguilds.quest.QuestNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Step 4.3: a quest giver on the player model, in the outfit its {@code look} names (textures/entity/quest/). */
public class QuestNpcRenderer extends HumanoidMobRenderer<QuestNpc, PlayerModel<QuestNpc>> {
    public QuestNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(QuestNpc npc) {
        String look = npc.look();
        if (look == null || look.isBlank() || !look.matches("[a-z0-9_]+")) look = "guild_mage";
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/" + look + ".png");
    }
}
