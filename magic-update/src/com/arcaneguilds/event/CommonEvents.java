package com.arcaneguilds.event;

import com.arcaneguilds.command.ModCommands;
import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.NameFormat;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.TabListNameFormat;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

@EventBusSubscriber(modid = "arcaneguilds")
public final class CommonEvents {
   private static final float CASTER_REGEN = 3.0F;
   private static final float HOLDER_REGEN = 2.5F;

   private CommonEvents() {
   }

   @SubscribeEvent
   public static void onCommands(RegisterCommandsEvent event) {
      ModCommands.register(event.getDispatcher());
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ModNetwork.sync(p);
         if (!((MagicData)p.getData(ModRegistry.MAGIC)).hasChosen()) {
            ModNetwork.openChoiceScreen(p);
         }

         p.refreshDisplayName();
         p.refreshTabListName();
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      Requests.forget(event.getEntity().getUUID());
   }

   @SubscribeEvent
   public static void onRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ModNetwork.sync(p);
      }
   }

   @SubscribeEvent
   public static void onDimensionChange(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer p) {
         ModNetwork.sync(p);
      }
   }

   @SubscribeEvent
   public static void onTick(Post event) {
      if (event.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0) {
         MagicData d = (MagicData)p.getData(ModRegistry.MAGIC);
         if (d.hasChosen() && !(d.mana() >= d.maxMana())) {
            d.regen(d.type() == MagicType.HOLDER ? HOLDER_REGEN : CASTER_REGEN);
            ModNetwork.sync(p);
         }
      }
   }

   @SubscribeEvent
   public static void onNameFormat(NameFormat event) {
      if (!event.getEntity().level().isClientSide() && event.getEntity().getServer() != null) {
         GuildData.Guild g = GuildData.get(event.getEntity().getServer()).of(event.getEntity().getUUID());
         if (g != null) {
            event.setDisplayname(ModCommands.tag(g).append(" ").append(event.getDisplayname()));
         }
      }
   }

   @SubscribeEvent
   public static void onTabName(TabListNameFormat event) {
      if (event.getEntity().getServer() != null) {
         GuildData.Guild g = GuildData.get(event.getEntity().getServer()).of(event.getEntity().getUUID());
         if (g != null) {
            Component base = (Component)(event.getDisplayName() != null
               ? event.getDisplayName()
               : Component.literal(event.getEntity().getGameProfile().getName()));
            event.setDisplayName(ModCommands.tag(g).append(" ").append(base));
         }
      }
   }

   @SubscribeEvent
   public static void onDamage(LivingIncomingDamageEvent event) {
      if (event.getEntity() instanceof ServerPlayer victim) {
         if (event.getSource().getEntity() instanceof ServerPlayer attacker && attacker != victim) {
            if (GuildData.get(victim.server).sameGuild(victim.getUUID(), attacker.getUUID())) {
               event.setCanceled(true);
            }
         }
      }
   }
}
