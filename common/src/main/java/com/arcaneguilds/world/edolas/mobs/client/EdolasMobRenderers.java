package com.arcaneguilds.world.edolas.mobs.client;

import com.arcaneguilds.world.edolas.mobs.DrainedHusk;
import com.arcaneguilds.world.edolas.mobs.ExceedCitizen;
import com.arcaneguilds.world.edolas.mobs.LacrimaMite;
import com.arcaneguilds.world.edolas.mobs.Legion;
import com.arcaneguilds.world.edolas.mobs.MobsRegistry;
import com.arcaneguilds.world.edolas.mobs.SkyfinRay;
import com.arcaneguilds.world.edolas.wanted.RoyalSoldier;
import com.arcaneguilds.world.edolas.wanted.WantedRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.architectury.registry.client.level.entity.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** E3.4: renderers for Edolas's creatures and the Royal Army, each on its own model and texture. */
public final class EdolasMobRenderers {
    private EdolasMobRenderers() {}

    static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath("arcaneguilds", "textures/entity/" + name + ".png");
    }

    public static void register() {
        EntityRendererRegistry.register(MobsRegistry.LEGION, ctx -> new MobRenderer<Legion, LegionModel>(ctx, new LegionModel(LegionModel.layer().bakeRoot()), 1.1f) {
            @Override
            public ResourceLocation getTextureLocation(Legion e) {
                return tex(e.tamed() ? "legion_tamed" : "legion");
            }
        });
        EntityRendererRegistry.register(MobsRegistry.EXCEED_CITIZEN, ctx -> new MobRenderer<ExceedCitizen, ExceedModel>(ctx, new ExceedModel(ExceedModel.layer().bakeRoot()), 0.35f) {
            @Override
            public ResourceLocation getTextureLocation(ExceedCitizen e) {
                return tex("exceed_" + e.coat());
            }
        });
        EntityRendererRegistry.register(MobsRegistry.LACRIMA_MITE, ctx -> new MobRenderer<LacrimaMite, MiteModel>(ctx, new MiteModel(MiteModel.layer().bakeRoot()), 0.3f) {
            @Override
            public ResourceLocation getTextureLocation(LacrimaMite e) {
                return tex("lacrima_mite");
            }
        });
        EntityRendererRegistry.register(MobsRegistry.SKYFIN_RAY, ctx -> new MobRenderer<SkyfinRay, RayModel>(ctx, new RayModel(RayModel.layer().bakeRoot()), 0) {
            @Override
            public ResourceLocation getTextureLocation(SkyfinRay e) {
                return tex("skyfin_ray");
            }

            @Override
            protected void scale(SkyfinRay e, PoseStack pose, float partial) {
                pose.scale(1.6f, 1.6f, 1.6f);
            }
        });
        EntityRendererRegistry.register(MobsRegistry.DRAINED_HUSK, ctx -> new HumanoidMobRenderer<DrainedHusk, HuskModel>(ctx, new HuskModel(HuskModel.layer().bakeRoot()), 0.5f) {
            @Override
            public ResourceLocation getTextureLocation(DrainedHusk e) {
                return tex("drained_husk");
            }
        });
        for (var type : java.util.List.of(WantedRegistry.ROYAL_SOLDIER, WantedRegistry.FAIRY_HUNTER, WantedRegistry.ROYAL_LANCER))
            EntityRendererRegistry.register(type, EdolasMobRenderers::army);
        EntityRendererRegistry.register(WantedRegistry.ROYAL_RIFLEMAN, ctx -> army(ctx));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static <T extends RoyalSoldier> net.minecraft.client.renderer.entity.EntityRenderer<T> army(EntityRendererProvider.Context ctx) {
        return (net.minecraft.client.renderer.entity.EntityRenderer) new HumanoidMobRenderer<RoyalSoldier, ArmyModel>(ctx, new ArmyModel(ArmyModel.layer().bakeRoot()), 0.5f) {
            @Override
            public ResourceLocation getTextureLocation(RoyalSoldier e) {
                return tex(switch (e.rank()) {
                    case HUNTER -> "fairy_hunter";
                    case LANCER -> "royal_lancer";
                    case RIFLEMAN -> "royal_rifleman";
                    default -> "royal_soldier";
                });
            }
        };
    }
}
