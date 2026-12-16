package com.arcaneguilds.core;

import com.arcaneguilds.core.command.ModCommands;
import com.arcaneguilds.core.event.CommonEvents;
import com.arcaneguilds.core.network.ModNetwork;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.guild.DefenseRequests;
import com.arcaneguilds.guild.Requests;
import com.arcaneguilds.magic.Casting;
import com.arcaneguilds.magic.Power;
import com.arcaneguilds.magic.PracticeArena;
import com.arcaneguilds.port.Bellwake;
import com.arcaneguilds.port.WardenWard;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.*;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class ArcaneGuilds {
    private ArcaneGuilds() {}

    public static final String MODID = "arcaneguilds";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static void init() {
        dev.architectury.event.events.common.InteractionEvent.RIGHT_CLICK_ITEM.register(
                com.arcaneguilds.magic.SlayerPassives::useItem);
        ModRegistry.register();
        ModNetwork.register();
        com.arcaneguilds.magic.MagicKits.init();
        com.arcaneguilds.magic.MoveGrowth.init();
        com.arcaneguilds.magic.LostHooks.init();
        CommandRegistrationEvent.EVENT.register(
                (dispatcher, context, selection) -> {
                    ModCommands.register(dispatcher);
                    Bellwake.commands(dispatcher);
                    com.arcaneguilds.world.spirit.SpiritWorld.commands(dispatcher);
                    com.arcaneguilds.world.tartaros.Tartaros.commands(dispatcher);
                });
        PlayerEvent.PLAYER_JOIN.register(CommonEvents::login);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.core.network.Handshake::join);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.world.tartaros.CubeRuns::joined);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.core.network.Handshake::quit);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.tartaros.Tartaros::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.spirit.ZodiacIsles::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.spirit.SilverGarden::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.spirit.GateRitual::forget);
        TickEvent.SERVER_POST.register(com.arcaneguilds.core.network.Handshake::tick);
        LifecycleEvent.SERVER_STARTING.register(com.arcaneguilds.core.config.ServerSettings::load);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            com.arcaneguilds.core.config.ServerSettings.reset();
            com.arcaneguilds.world.spirit.SpiritBuilds.reset();
            com.arcaneguilds.world.tartaros.TartarosBuilds.BUILDS.reset();
            com.arcaneguilds.world.tartaros.Tartaros.reset();
            com.arcaneguilds.world.spirit.ZodiacIsles.reset();
            com.arcaneguilds.world.spirit.SilverGarden.reset();
            com.arcaneguilds.world.spirit.GateRitual.reset();
            com.arcaneguilds.core.network.Handshake.clear();
            Casting.reset();
            com.arcaneguilds.magic.UnisonRaids.reset();
            com.arcaneguilds.magic.progress.Progression.reset();
            com.arcaneguilds.magic.progress.PersonalBests.reset();
            com.arcaneguilds.magic.LoadoutRules.reset();
            com.arcaneguilds.magic.progress.Mastery.reset();
            PracticeArena.resetStats();
        });
        PlayerEvent.PLAYER_QUIT.register(
                p -> {
                    PracticeArena.leave(p);
                    com.arcaneguilds.magic.PowerUps.stop(p, false);
                    Casting.clear(p);
                    Requests.forget(p.getUUID());
                });
        PlayerEvent.PLAYER_RESPAWN.register(
                (p, end, reason) -> {
                    PracticeArena.leave(p);
                    Power.syncAttributes(p);
                    ModNetwork.sync(p);
                    ModNetwork.broadcastRank(p, false);
                });
        PlayerEvent.CHANGE_DIMENSION.register(
                (p, from, to) -> {
                    PracticeArena.onDimensionChange(p);
                    Casting.clear(p);
                    Power.syncAttributes(p);
                    ModNetwork.sync(p);
                    ModNetwork.broadcastRank(p, false);
                });
        TickEvent.PLAYER_POST.register(
                p -> {
                    if (p instanceof ServerPlayer mage) {
                        CommonEvents.tick(mage);
                        com.arcaneguilds.magic.SlayerPassives.tick(mage);
                    }
                });
        TickEvent.SERVER_POST.register(Casting::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.magic.UnisonRaids::tick);
        TickEvent.SERVER_POST.register(PracticeArena::tick);
        TickEvent.SERVER_POST.register(DefenseRequests::tick);
        TickEvent.SERVER_POST.register(Bellwake::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.SpiritWorld::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.tartaros.Tartaros::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.tartaros.GateBosses::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.ZodiacIsles::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.SilverGarden::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.GateRitual::tick);
        com.arcaneguilds.magic.progress.Progression.xpBoost = com.arcaneguilds.world.spirit.SilverGarden::xpBoost;
        LifecycleEvent.SERVER_STOPPING.register(
                server -> {
                    server.getPlayerList().getPlayers().forEach(p -> com.arcaneguilds.magic.PowerUps.stop(p, false));
                    DefenseRequests.stop(server);
                    PracticeArena.clearAll();
                });
        EntityEvent.LIVING_DEATH.register(
                (entity, source) -> {
                    if (entity instanceof ServerPlayer p) {
                        PracticeArena.stripPracticeItems(p);
                        com.arcaneguilds.magic.PowerUps.stop(p, false);
                        Casting.clear(p);
                    }
                    if (source != null
                            && source.getEntity() instanceof ServerPlayer killer
                            && (Casting.isSpellHit(source)
                                    // Form melee (Lizardman, Iron Bull, Satan Soul...) is a Transformation mage's magic.
                                    || (source.is(net.minecraft.world.damagesource.DamageTypes.PLAYER_ATTACK)
                                            && Casting.hasForm(killer)))) {
                        com.arcaneguilds.magic.progress.Progression.awardMobKill(killer, entity);
                    }
                    // Step 2.9: a soul (or other Arsenal entry) whose source mob this was.
                    if (source != null && source.getEntity() instanceof ServerPlayer slayer)
                        com.arcaneguilds.magic.ArsenalRules.onMobDefeated(slayer, entity);
                    Bellwake.death(entity);
                    return EventResult.pass();
                });
        InteractionEvent.RIGHT_CLICK_BLOCK.register(
                (p, hand, pos, face) ->
                        p instanceof ServerPlayer mage && Bellwake.interact(mage, hand, pos)
                                ? EventResult.interruptTrue()
                                : EventResult.pass());
        BlockEvent.BREAK.register(
                (world, pos, state, p, xp) ->
                        (!p.isCreative() && (Bellwake.inTown(world, pos) || PracticeArena.inArena(world, pos)))
                                        || com.arcaneguilds.world.spirit.SpiritWorld.protects(world, p)
                                        || com.arcaneguilds.world.tartaros.Tartaros.protects(world, p)
                                ? EventResult.interruptFalse()
                                : EventResult.pass());
        BlockEvent.PLACE.register(
                (world, pos, state, entity) ->
                        (entity instanceof ServerPlayer p
                                                && !p.isCreative()
                                                && (Bellwake.inTown(world, pos) || PracticeArena.inArena(world, pos)))
                                        || (entity != null && (com.arcaneguilds.world.spirit.SpiritWorld.protects(world, entity)
                                                || com.arcaneguilds.world.tartaros.Tartaros.protects(world, entity)))
                                ? EventResult.interruptFalse()
                                : EventResult.pass());
        ExplosionEvent.DETONATE.register(
                (level, explosion, entities) -> {
                    if (level.dimension() == Bellwake.SEA)
                        explosion.getToBlow().removeIf(pos -> Bellwake.inTown(level, pos));
                    if (com.arcaneguilds.world.tartaros.Tartaros.shieldsBlocks(level)) explosion.getToBlow().clear();
                });
    }

    public static boolean blocksDamage(LivingEntity target, DamageSource source) {
        return com.arcaneguilds.world.spirit.SpiritWorld.blocksDamage(target, source)
                || CommonEvents.friendlyFire(target, source.getEntity())
                || DefenseRequests.blocksDamage(source.getEntity(), target)
                || WardenWard.blocksDamage(target, source)
                || com.arcaneguilds.magic.SlayerPassives.vanilla(target, source);
    }
}
