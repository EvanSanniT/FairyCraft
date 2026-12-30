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
    private final PlayerModel<QuestNpc> classicModel;
    private final PlayerModel<QuestNpc> slimModel;

    public QuestNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false), 0.5f);
        this.classicModel = this.model;
        this.slimModel = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        addLayer(new ResidentLayer(this));
        addLayer(new StoryMageRenderer.ExtraLayer<>(this,
                n -> StorySkinPack.hideResidentExtra(n.person()) ? "" : StoryOutfits.resident(n.person())));
    }

    @Override
    public void render(QuestNpc npc, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var pack = StorySkinPack.resident(npc.person());
        this.model = (pack != null && pack.slim()) ? slimModel : classicModel;
        super.render(npc, yaw, partial, pose, buffers, light);
    }

    @Override
    protected void scale(QuestNpc npc, PoseStack pose, float partial) {
        var pack = StorySkinPack.resident(npc.person());
        if (pack != null && pack.scale() != 1.0f) {
            float s = pack.scale();
            pose.scale(s, s, s);
        }
    }

    /** Personal base textures selected by stable person ID so shared skins and saved NBT looks stay intact. */
    static final java.util.Map<String, String> PERSON_TEXTURES = java.util.Map.of(
            "s_class_trial_proctor", "s_class_trial_proctor",
            "celestial_mage_ally", "celestial_mage_ally",
            "author_son", "author_son");

    /** Pure lookup used by renderer and unit tests; falls back to the saved {@code look} key for everyone else. */
    static String resolveTextureKey(String person, String look) {
        if (person != null) {
            String mapped = PERSON_TEXTURES.get(person);
            if (mapped != null) return mapped;
        }
        return (look == null || look.isBlank() || !look.matches("[a-z0-9_]+")) ? "guild_mage" : look;
    }

    @Override
    public ResourceLocation getTextureLocation(QuestNpc npc) {
        var pack = StorySkinPack.resident(npc.person());
        if (pack != null) return pack.location();
        String key = resolveTextureKey(npc.person(), npc.look());
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/quest/" + key + ".png");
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
