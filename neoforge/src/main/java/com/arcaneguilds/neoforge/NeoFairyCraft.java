package com.arcaneguilds.neoforge;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.event.CommonEvents;
import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.PracticeArena;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@Mod(ArcaneGuilds.MODID)
@EventBusSubscriber(modid = ArcaneGuilds.MODID)
public final class NeoFairyCraft {
    public NeoFairyCraft(IEventBus bus) {
        NeoStore.ATTACHMENTS.register(bus);
        com.arcaneguilds.core.config.ServerSettings.magicPvPRule =
                net.minecraft.world.level.GameRules.register(
                        com.arcaneguilds.core.config.ServerSettings.MAGIC_PVP_RULE,
                        net.minecraft.world.level.GameRules.Category.PLAYER,
                        net.minecraft.world.level.GameRules.BooleanValue.create(true));
        ArcaneGuilds.init();
    }

    /** Our command permission nodes, for LuckPerms or any other permission handler. */
    @SubscribeEvent
    public static void permissionNodes(net.neoforged.neoforge.server.permission.events.PermissionGatherEvent.Nodes e) {
        NeoPermissions.gather(e);
    }

    @SubscribeEvent
    public static void pre(EntityTickEvent.Pre e) {
        Casting.entityTick(e.getEntity());
    }

    @SubscribeEvent
    public static void post(EntityTickEvent.Post e) {
        Casting.holdPinned(e.getEntity());
    }

    @SubscribeEvent
    public static void incoming(LivingIncomingDamageEvent e) {
        if (ArcaneGuilds.blocksDamage(e.getEntity(), e.getSource())) e.setCanceled(true);
        else e.setAmount(Casting.punch(e.getEntity(), e.getSource(), e.getAmount()));
    }

    /** Monsters take and break no blocks on locked land. */
    /**
     * Architectury 13.0.11 passes a refused spawn on as "not cancelled" here (its handler runs before this one), so no
     * LIVING_CHECK_SPAWN listener ever kept a monster out on NeoForge. Fabric has it right.
     */
    @SubscribeEvent
    public static void refusedSpawn(net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent e) {
        if (dev.architectury.event.events.common.EntityEvent.LIVING_CHECK_SPAWN.invoker().canSpawn(e.getEntity(), e.getLevel(),
                e.getX(), e.getY(), e.getZ(), e.getSpawnType(), null).isFalse()) e.setSpawnCancelled(true);
    }

    @SubscribeEvent
    public static void griefing(net.neoforged.neoforge.event.entity.EntityMobGriefingEvent e) {
        if (com.arcaneguilds.land.Land.blocksGriefing(e.getEntity())) e.setCanGrief(false);
    }

    /** After every other login, because FTB Essentials reads a player's homes in its own. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void homesFromFtb(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) com.arcaneguilds.neoforge.compat.FtbEssentials.bringHomes(p);
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking e) {
        if (e.getEntity() instanceof ServerPlayer viewer && e.getTarget() instanceof ServerPlayer p)
            Casting.track(viewer, p);
    }

    @SubscribeEvent
    public static void load(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() && (DefenseRequests.encounterMob(e.getEntity()) || PracticeArena.isDummy(e.getEntity())))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public static void drops(LivingDropsEvent e) {
        if (DefenseRequests.encounterMob(e.getEntity()) || PracticeArena.isDummy(e.getEntity()))
            e.setCanceled(true);
    }

    @SubscribeEvent
    public static void xp(LivingExperienceDropEvent e) {
        if (DefenseRequests.encounterMob(e.getEntity()) || PracticeArena.isDummy(e.getEntity()))
            e.setDroppedExperience(0);
    }

    @SubscribeEvent
    public static void name(PlayerEvent.NameFormat e) {
        if (e.getEntity() instanceof ServerPlayer p)
            e.setDisplayname(CommonEvents.displayName(p, e.getDisplayname()));
        else if (e.getEntity().level().isClientSide)
            e.setDisplayname(com.arcaneguilds.law.client.LawClient.name(e.getEntity(), e.getDisplayname()));
    }

    @SubscribeEvent
    public static void tab(PlayerEvent.TabListNameFormat e) {
        if (e.getEntity() instanceof ServerPlayer p)
            e.setDisplayName(CommonEvents.displayName(p, e.getDisplayName()));
    }
}
