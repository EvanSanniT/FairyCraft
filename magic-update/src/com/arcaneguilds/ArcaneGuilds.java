package com.arcaneguilds;

import com.arcaneguilds.registry.ModRegistry;
import com.arcaneguilds.magic.CastCircles;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod("arcaneguilds")
public class ArcaneGuilds {
   public static final String MODID = "arcaneguilds";

   public ArcaneGuilds(IEventBus modBus, ModContainer container) {
      ModRegistry.register(modBus);
      CastCircles.register(modBus);
   }

   public static ResourceLocation id(String path) {
      return ResourceLocation.fromNamespaceAndPath("arcaneguilds", path);
   }
}
