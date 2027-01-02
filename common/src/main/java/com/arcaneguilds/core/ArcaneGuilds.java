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
        com.arcaneguilds.land.LandHooks.init();   // first, so a duellist's death is called off before other handlers
        com.arcaneguilds.moderation.ModerationHooks.init();   // after land protection: logs only what it let through
        com.arcaneguilds.quest.StoryBattles.init(); // Part 1: private story battle copies in arcaneguilds:story
        com.arcaneguilds.quest.Trials.init();     // step 4.14: solo mastery trials (also intercepts lethal blows)
        dev.architectury.event.events.common.InteractionEvent.RIGHT_CLICK_ITEM.register(
                com.arcaneguilds.magic.SlayerPassives::useItem);
        dev.architectury.event.events.common.InteractionEvent.RIGHT_CLICK_ITEM.register(
                com.arcaneguilds.world.edolas.parkour.Parkour::useItem);
        ChatEvent.RECEIVED.register((player, component) ->
                player != null && com.arcaneguilds.magic.SpiritCompanions.relayHorologiumChat(player, component)
                        ? EventResult.interruptFalse()
                        : EventResult.pass());
        ModRegistry.register();
        ModNetwork.register();
        com.arcaneguilds.magic.MagicKits.init();
        com.arcaneguilds.magic.MoveGrowth.init();
        com.arcaneguilds.magic.LostHooks.init();
        com.arcaneguilds.magic.ArmourFinds.init();
        com.arcaneguilds.magic.PoolScrolls.init();
        com.arcaneguilds.magic.ItemFinds.init();  // step 4.9: magic item satchels in structure chests
        com.arcaneguilds.crate.Crates.init();
        com.arcaneguilds.pet.Pets.init();
        com.arcaneguilds.pet.MysteryEggs.init();
        com.arcaneguilds.magic.cosmetic.GrowingLooks.init();
        com.arcaneguilds.curse.Curses.init();
        com.arcaneguilds.magic.cosmetic.Entrances.init();
        com.arcaneguilds.gem.Gems.init();
        NightSight.init();
        com.arcaneguilds.quest.Quests.init();
        com.arcaneguilds.quest.Bestiary.init();
        com.arcaneguilds.quest.WhileAway.init();
        com.arcaneguilds.quest.LivingTowns.init();
        com.arcaneguilds.civic.Civic.init();
        com.arcaneguilds.law.Law.init();
        com.arcaneguilds.guild.Wars.init();
        com.arcaneguilds.guild.GuildGoals.init();
        com.arcaneguilds.guild.Joining.init();
        com.arcaneguilds.world.edolas.wanted.WantedRegistry.attributes();
        com.arcaneguilds.world.edolas.mobs.MobsRegistry.attributes();
        com.arcaneguilds.quest.WildMobs.attributes();
        com.arcaneguilds.world.edolas.counterpart.CounterpartRegistry.attributes();
        com.arcaneguilds.world.edolas.boss.BossRegistry.attributes();
        com.arcaneguilds.world.edolas.raid.RaidRegistry.attributes();
        CommandRegistrationEvent.EVENT.register(
                (dispatcher, context, selection) -> {
                    ModCommands.register(dispatcher);
                    Bellwake.commands(dispatcher);
                    com.arcaneguilds.world.edolas.EdolasSpawn.commands(dispatcher);
                    com.arcaneguilds.world.edolas.parkour.Parkour.playerCommands(dispatcher);
                    com.arcaneguilds.world.edolas.counterpart.CounterpartQuest.playerCommands(dispatcher);
                    com.arcaneguilds.world.edolas.journey.Journey.playerCommands(dispatcher);
                    com.arcaneguilds.world.edolas.city.RoyalCity.playerCommands(dispatcher);
                    com.arcaneguilds.world.spirit.SpiritWorld.commands(dispatcher);
                    com.arcaneguilds.world.tartaros.Tartaros.commands(dispatcher);
                    com.arcaneguilds.world.bank.SkyBank.commands(dispatcher);
                    com.arcaneguilds.core.launch.Firsts.commands(dispatcher);
                    com.arcaneguilds.core.launch.WeeklyBounty.commands(dispatcher);
                    com.arcaneguilds.core.launch.Welcome.commands(dispatcher);
                    com.arcaneguilds.quest.QuestCommands.register(dispatcher);
                    com.arcaneguilds.staff.StaffCommands.register(dispatcher);
                    com.arcaneguilds.quest.Trials.commands(dispatcher);
                    com.arcaneguilds.auction.AuctionHouse.commands(dispatcher);
                    com.arcaneguilds.crate.CrateCommands.register(dispatcher);
                    com.arcaneguilds.pet.PetCommands.register(dispatcher);
                    com.arcaneguilds.gem.GemCommands.register(dispatcher);
                });
        PlayerEvent.PLAYER_JOIN.register(CommonEvents::login);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.core.network.Handshake::join);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.world.tartaros.CubeRuns::joined);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.core.launch.Welcome::login);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.quest.GuildBoard::gift);
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.auction.AuctionHouse::login);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.core.network.Handshake::quit);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.tartaros.Tartaros::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.spirit.ZodiacIsles::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.spirit.SilverGarden::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.spirit.GateRitual::forget);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.world.bank.SkyBank::quit);
        PlayerEvent.PLAYER_QUIT.register(com.arcaneguilds.auction.AuctionHouse::quit);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.bank.SkyBank::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.SlowBuild::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.quest.WildMobs::tick);
        // the Sky Bank: no hostile mobs spawn on its island
        EntityEvent.LIVING_CHECK_SPAWN.register((entity, level, x, y, z, type, spawner) ->
                type != net.minecraft.world.entity.MobSpawnType.COMMAND && type != net.minecraft.world.entity.MobSpawnType.SPAWN_EGG
                        && com.arcaneguilds.world.bank.SkyBank.blocksSpawn(entity, level, x, y, z)
                        ? EventResult.interruptFalse() : EventResult.pass());
        // its tellers open Jewel Economy's bank; without that mod they say why nothing opens
        dev.architectury.event.events.common.InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) ->
                player instanceof ServerPlayer sp && com.arcaneguilds.world.bank.SkyBank.interact(sp, entity)
                        ? EventResult.interruptFalse() : EventResult.pass());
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
            com.arcaneguilds.world.spirit.SpiritEntrance.reset();
            com.arcaneguilds.world.bank.SkyBank.reset();
            com.arcaneguilds.world.SlowBuild.reset();
            com.arcaneguilds.core.network.Handshake.clear();
            com.arcaneguilds.quest.QuestScenes.clear();
            com.arcaneguilds.world.edolas.EdolasSpawn.reset();
            com.arcaneguilds.world.edolas.parkour.Parkour.reset();
            com.arcaneguilds.world.edolas.sky.SkyIslands.reset();
            com.arcaneguilds.world.edolas.sky.RoyalAirship.reset();
            com.arcaneguilds.world.edolas.journey.Journey.reset();
            com.arcaneguilds.world.edolas.boss.FairyHunterBoss.reset();
            com.arcaneguilds.world.edolas.raid.Raid.reset();
            com.arcaneguilds.world.edolas.rift.AnimaRift.reset();
            com.arcaneguilds.world.edolas.finale.Finale.reset();
            com.arcaneguilds.world.edolas.city.RoyalCity.reset();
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
                    com.arcaneguilds.world.edolas.EdolasSpawn.quit(p);
                    com.arcaneguilds.world.edolas.wanted.Wanted.removeBar(p);
                    com.arcaneguilds.world.edolas.wanted.Wanted.logout(p);
                });
        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.world.edolas.wanted.Wanted::login);
        // The extra per-player data (gate unlock, quest steps, hall respawn, faction reputation) lives on the entity,
        // and neither loader carries it over when a player respawns, so copy it to the new player ourselves.
        PlayerEvent.PLAYER_CLONE.register((oldPlayer, newPlayer, wonGame) -> {
            var from = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(oldPlayer);
            var to = com.arcaneguilds.core.platform.PlayerStore.INSTANCE.extra(newPlayer);
            for (String key : from.getAllKeys()) if (!to.contains(key)) to.put(key, from.get(key).copy());
        });
        com.arcaneguilds.magic.gear.GearSlots.onChange = p -> {
            ModNetwork.sync(p);
            ModNetwork.broadcastRank(p, false);  // carries the cosmetics other players draw
        };
        PlayerEvent.PLAYER_RESPAWN.register(
                (p, end, reason) -> {
                    com.arcaneguilds.world.edolas.EdolasSpawn.respawned(p, end);
                    com.arcaneguilds.world.edolas.arms.Legendaries.respawned(p);  // E3.3: soulbound items come back
                    PracticeArena.leave(p);
                    com.arcaneguilds.magic.gear.GearSlots.load(p);  // Dec 20: the gear columns stay on death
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
                        com.arcaneguilds.magic.Nature.tick(mage);
                    }
                });
        TickEvent.SERVER_POST.register(Casting::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.magic.Nature::tickFires);
        TickEvent.SERVER_POST.register(com.arcaneguilds.magic.UnisonRaids::tick);
        TickEvent.SERVER_POST.register(PracticeArena::tick);
        TickEvent.SERVER_POST.register(DefenseRequests::tick);
        TickEvent.SERVER_POST.register(Bellwake::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.EdolasSpawn::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.parkour.Parkour::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.AnimaGate::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.GateQuest::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.lacrima.MagicReserves::tick);
        LifecycleEvent.SERVER_STARTED.register(com.arcaneguilds.world.edolas.lacrima.MagicReserves::loadRates);
        // E2.2: the moving guild hall.
        LifecycleEvent.SERVER_STARTED.register(com.arcaneguilds.world.edolas.hall.GuildHall::loadLayout);
        // E3.1: factions.
        LifecycleEvent.SERVER_STARTED.register(com.arcaneguilds.world.edolas.faction.Factions::loadRequests);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.faction.Factions::tick);
        // E3.2: the Wanted level.
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.wanted.Wanted::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.arms.Arms::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.mobs.EdolasMobs::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.hall.GuildHall::tick);
        // E3.5: Extalia and the sky.
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.sky.SkyIslands::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.sky.RoyalAirship::tick);
        // E3.6: Edolas counterparts.
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.counterpart.CounterpartQuest::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.boss.Bosses::tick);  // E3.7
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.raid.Raid::tick);  // E4.2
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.rift.AnimaRift::tick);  // E4.3
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.finale.Finale::tick);  // E4.4
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.journey.Journey::tick);  // E3.8
        LifecycleEvent.SERVER_STARTED.register(com.arcaneguilds.world.edolas.counterpart.CounterpartQuest::loadTraits);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.hall.GuildHall::playerTick);
        // E2.3: mining Lacrima Ore restores the Magic Reserves (not in creative). Silk Touch takes the ore itself, which
        // counts when it is mined for good; or one ore, placed and picked up again, would fill them.
        dev.architectury.event.events.common.BlockEvent.BREAK.register((level, pos, state, player, xp) -> {
            if (state.is(com.arcaneguilds.world.edolas.lacrima.EdolasRegistry.LACRIMA_ORE.get()) && !player.isCreative()
                    && net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(player.registryAccess()
                            .registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                            .getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), player.getMainHandItem()) == 0) {
                com.arcaneguilds.world.edolas.lacrima.MagicReserves.get(player.server).oreMined(player.server);
                com.arcaneguilds.world.edolas.faction.Factions.oreMined(player, pos);  // E3.1
            }
            return dev.architectury.event.EventResult.pass();
        });
        // E1.6: talking to the Masked Wanderer (a villager) never opens trading. Entity tags exist only on the
        // server, so the client passes the click through and the server handles it.
        // E3.1: a barkeep left behind by the moving hall is turned away when its chunk loads.
        EntityEvent.ADD.register((entity, level) -> com.arcaneguilds.world.edolas.faction.Factions.keepOut(entity)
                ? dev.architectury.event.EventResult.interruptFalse() : dev.architectury.event.EventResult.pass());
        com.arcaneguilds.land.WeaponsMarket.init();
        com.arcaneguilds.land.TradeShops.init();
        dev.architectury.event.events.common.InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) ->
                player instanceof ServerPlayer sp ? com.arcaneguilds.land.TradeShops.interact(sp, entity, hand)
                        : dev.architectury.event.EventResult.pass());
        // E3.1: faction traders and the black market dealer set each player's prices, or refuse them.
        dev.architectury.event.events.common.InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) ->
                player instanceof ServerPlayer sp ? com.arcaneguilds.world.edolas.faction.Factions.interact(sp, entity, hand)
                        : dev.architectury.event.EventResult.pass());
        dev.architectury.event.events.common.InteractionEvent.INTERACT_ENTITY.register((player, entity, hand) -> {
            if (!entity.getTags().contains(com.arcaneguilds.world.edolas.GateQuest.WANDERER))
                return dev.architectury.event.EventResult.pass();
            if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player instanceof ServerPlayer sp)
                com.arcaneguilds.world.edolas.GateQuest.talk(sp, entity);
            return dev.architectury.event.EventResult.interruptFalse();
        });
        EntityEvent.LIVING_HURT.register((entity, source, amount) ->
                com.arcaneguilds.world.edolas.parkour.Parkour.spares(entity, source)
                        ? dev.architectury.event.EventResult.interruptFalse() : dev.architectury.event.EventResult.pass());
        EntityEvent.LIVING_HURT.register((entity, source, amount) -> {
            com.arcaneguilds.magic.Casting.onHeldHit(entity, source);
            com.arcaneguilds.world.edolas.EdolasSpawn.hurt(entity, source);
            com.arcaneguilds.world.edolas.counterpart.CounterpartQuest.reflect(entity, source, amount);
            if (entity instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier soldier)
                com.arcaneguilds.world.edolas.wanted.Wanted.soldierHurt(soldier, source);
            else if (source.getEntity() instanceof ServerPlayer by)
                com.arcaneguilds.world.edolas.wanted.Wanted.struck(by, entity);
            return dev.architectury.event.EventResult.pass();
        });
        // Edolas's traders can't be hurt, so hitting one never reaches LIVING_HURT.
        dev.architectury.event.events.common.PlayerEvent.ATTACK_ENTITY.register((player, level, target, hand, hit) -> {
            com.arcaneguilds.world.edolas.wanted.Wanted.struck(player, target);
            return dev.architectury.event.EventResult.pass();
        });
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.SpiritWorld::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.tartaros.Tartaros::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.tartaros.GateBosses::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.city.RoyalCity::tick);  // E2.1: raises the Royal City
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.city.RoyalCityResidents::tick);  // E2.1 Phase C: guards, dealer, quartermaster
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.edolas.city.RoyalCityAmbience::tick);  // E2.1 Phase D: fountains, hum, bells
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.ZodiacIsles::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.StarClimb::tick);
        LifecycleEvent.SERVER_STOPPING.register(com.arcaneguilds.world.spirit.StarClimb::stopping);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.SilverGarden::tick);
        TickEvent.SERVER_POST.register(com.arcaneguilds.world.spirit.GateRitual::tick);
        com.arcaneguilds.magic.progress.Progression.xpBoost = com.arcaneguilds.world.spirit.SilverGarden::xpBoost;
        LifecycleEvent.SERVER_STOPPING.register(
                server -> {
                    server.getPlayerList().getPlayers().forEach(p -> com.arcaneguilds.magic.PowerUps.stop(p, false));
                    DefenseRequests.stop(server);
                    PracticeArena.clearAll();
                    com.arcaneguilds.world.edolas.wanted.Wanted.reset();
                    com.arcaneguilds.world.edolas.arms.Arms.reset();
                });
        EntityEvent.LIVING_DEATH.register(
                (entity, source) -> {
                    com.arcaneguilds.world.edolas.EdolasSpawn.died(entity);
                    if (entity instanceof ServerPlayer raider) com.arcaneguilds.world.tartaros.CubeRuns.died(raider);
                    com.arcaneguilds.gem.Wayfarer.died(entity);
                    // E3.2: arrests (before the death drops) and soldiers killed.
                    if (entity instanceof ServerPlayer arrested)
                        com.arcaneguilds.world.edolas.wanted.Wanted.died(arrested, source);
                    if (entity instanceof ServerPlayer bound)
                        com.arcaneguilds.world.edolas.arms.Legendaries.died(bound);  // E3.3: soulbound, never dropped
                    if (entity instanceof com.arcaneguilds.world.edolas.wanted.RoyalSoldier soldier)
                        com.arcaneguilds.world.edolas.wanted.Wanted.soldierKilled(soldier, source);
                    com.arcaneguilds.world.edolas.GateQuest.died(entity, source);
                    com.arcaneguilds.core.launch.WeeklyBounty.died(entity, source);
                    com.arcaneguilds.law.Law.died(entity, source);                  // before the bounties: they make a kill lawful
                    com.arcaneguilds.bounty.Bounties.died(entity, source);           // player bounties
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
                    if (source != null && source.getEntity() instanceof ServerPlayer slayer) {
                        com.arcaneguilds.magic.ArsenalRules.onMobDefeated(slayer, entity);
                        com.arcaneguilds.magic.ItemFinds.onKill(slayer, entity);  // step 4.9 satchel drops
                        com.arcaneguilds.world.edolas.faction.Factions.mobDefeated(slayer, entity);  // E3.1 bounties
                    }
                    Bellwake.death(entity);
                    return EventResult.pass();
                });
        InteractionEvent.RIGHT_CLICK_BLOCK.register(
                (p, hand, pos, face) ->
                        p instanceof ServerPlayer mage && (Bellwake.interact(mage, hand, pos)
                                || (hand == net.minecraft.world.InteractionHand.MAIN_HAND
                                        && com.arcaneguilds.world.edolas.hall.GuildHall.useHearth(mage, pos)))
                                ? EventResult.interruptTrue()
                                : EventResult.pass());
        BlockEvent.BREAK.register(
                (world, pos, state, p, xp) ->
                        (!p.isCreative() && (Bellwake.inTown(world, pos) || PracticeArena.inArena(world, pos)
                                || com.arcaneguilds.world.edolas.hall.GuildHall.protects(world, pos)))
                                        || com.arcaneguilds.world.spirit.SpiritWorld.protects(world, p)
                                        || com.arcaneguilds.world.spirit.SpiritEntrance.protects(world, pos, p)
                                        || com.arcaneguilds.world.tartaros.Tartaros.protects(world, p)
                                        || com.arcaneguilds.world.bank.SkyBank.protects(world, pos, p)
                                        || com.arcaneguilds.world.edolas.city.RoyalCity.protects(world, pos, p)
                                ? EventResult.interruptFalse()
                                : EventResult.pass());
        BlockEvent.PLACE.register(
                (world, pos, state, entity) ->
                        (entity instanceof ServerPlayer p
                                                && !p.isCreative()
                                                && (Bellwake.inTown(world, pos) || PracticeArena.inArena(world, pos)
                                                        || com.arcaneguilds.world.edolas.hall.GuildHall.protects(world, pos)))
                                        || (entity != null && (com.arcaneguilds.world.spirit.SpiritWorld.protects(world, entity)
                                                || com.arcaneguilds.world.spirit.SpiritEntrance.protects(world, pos, entity)
                                                || com.arcaneguilds.world.tartaros.Tartaros.protects(world, entity)))
                                        || (entity instanceof net.minecraft.world.entity.player.Player pl
                                                && com.arcaneguilds.world.bank.SkyBank.protects(world, pos, pl))
                                        || (entity != null && com.arcaneguilds.world.edolas.city.RoyalCity.protects(world, pos, entity))
                                ? EventResult.interruptFalse()
                                : EventResult.pass());
        ExplosionEvent.DETONATE.register(
                (level, explosion, entities) -> {
                    if (level.dimension() == Bellwake.SEA)
                        explosion.getToBlow().removeIf(pos -> Bellwake.inTown(level, pos));
                    if (com.arcaneguilds.world.tartaros.Tartaros.shieldsBlocks(level)) explosion.getToBlow().clear();
                    explosion.getToBlow().removeIf(pos -> com.arcaneguilds.world.bank.SkyBank.inside(level, pos));
                    explosion.getToBlow().removeIf(pos -> com.arcaneguilds.world.spirit.SpiritEntrance.inside(level, pos));
                    explosion.getToBlow().removeIf(pos -> com.arcaneguilds.world.edolas.city.RoyalCity.inside(level, pos));
                    explosion.getToBlow().removeIf(pos -> com.arcaneguilds.world.edolas.hall.GuildHall.protects(level, pos)
                            || PracticeArena.inArena(level, pos));
                });
    }

    public static boolean blocksDamage(LivingEntity target, DamageSource source) {
        // duellists hurt each other even when guild mates; zones, the PvP setting and parties are in Land
        boolean duel = target instanceof net.minecraft.server.level.ServerPlayer v
                && source.getEntity() instanceof net.minecraft.server.level.ServerPlayer a
                && com.arcaneguilds.land.Duels.state(a, v) > 0;
        return com.arcaneguilds.world.spirit.SpiritWorld.blocksDamage(target, source)
                || (!duel && CommonEvents.friendlyFire(target, source.getEntity()))
                || com.arcaneguilds.land.Land.blocksDamage(target, source)
                || DefenseRequests.blocksDamage(source.getEntity(), target)
                || WardenWard.blocksDamage(target, source)
                || com.arcaneguilds.magic.SlayerPassives.vanilla(target, source)
                || com.arcaneguilds.magic.Nature.shrugsOff(target, source)
                || com.arcaneguilds.magic.SpiritCompanions.blocksDamage(target, source);
    }
}
