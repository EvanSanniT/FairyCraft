package com.arcaneguilds.land;

import dev.architectury.event.CompoundEventResult;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.ChatEvent;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.ExplosionEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;

import net.minecraft.world.entity.MobSpawnType;

/** Registers protected land, guild claims, parties and duels with the game. Called first in mod init. */
public final class LandHooks {
    private LandHooks() {}

    public static void init() {
        Land.PROTECTED_CHUNKS.add(com.arcaneguilds.world.bank.SkyBank::touchesChunk);

        // a duellist's death is called off before any other death handler sees it
        EntityEvent.LIVING_DEATH.register((entity, source) ->
                Duels.intercept(entity, source) ? EventResult.interruptFalse() : EventResult.pass());

        CommandRegistrationEvent.EVENT.register((d, context, selection) -> {
            com.arcaneguilds.magic.cosmetic.ExceedLooks.register(d);
            Land.commands(d);
            GuildClaims.commands(d);
            Parties.commands(d);
            Duels.commands(d);
            DuelEvents.commands(d);
        });

        ChatEvent.RECEIVED.register((p, line) -> {
            DuelEvents.heard(p, line.getString());
            return EventResult.pass();
        });
        com.arcaneguilds.magic.LoadoutRules.registerSwapArea(DuelEvents::settingUp);

        BlockEvent.BREAK.register((level, pos, state, p, xp) ->
                Land.blocksBreak(level, pos, p) ? EventResult.interruptFalse() : EventResult.pass());
        BlockEvent.PLACE.register((level, pos, state, entity) ->
                level instanceof net.minecraft.world.level.Level l && Land.blocksPlace(l, pos, entity)
                        ? EventResult.interruptFalse() : EventResult.pass());
        InteractionEvent.RIGHT_CLICK_BLOCK.register((p, hand, pos, face) ->
                Land.blocksUse(p, hand, pos) ? EventResult.interruptFalse() : EventResult.pass());
        InteractionEvent.RIGHT_CLICK_ITEM.register((p, hand) ->
                Land.blocksItem(p, hand) ? CompoundEventResult.interruptFalse(p.getItemInHand(hand)) : CompoundEventResult.pass());
        InteractionEvent.INTERACT_ENTITY.register((p, entity, hand) ->
                Land.blocksMeddling(p, entity) ? EventResult.interruptFalse() : EventResult.pass());
        InteractionEvent.FARMLAND_TRAMPLE.register((level, pos, state, distance, entity) ->
                Land.blocksTrample(level, pos, entity) ? EventResult.interruptFalse() : EventResult.pass());
        PlayerEvent.ATTACK_ENTITY.register((p, level, target, hand, hit) ->
                Land.blocksAttack(p, target) ? EventResult.interruptFalse() : EventResult.pass());
        EntityEvent.LIVING_CHECK_SPAWN.register((entity, level, x, y, z, type, spawner) ->
                type != MobSpawnType.COMMAND && type != MobSpawnType.SPAWN_EGG && type != MobSpawnType.BUCKET
                        && Land.blocksSpawn(entity, level, x, y, z) ? EventResult.interruptFalse() : EventResult.pass());
        ExplosionEvent.DETONATE.register((level, explosion, entities) -> Land.explosion(level, explosion));

        PlayerEvent.PLAYER_JOIN.register(com.arcaneguilds.magic.EvenLevel::giveBack);     // a crash mid-round
        PlayerEvent.PLAYER_JOIN.register(Land::login);
        PlayerEvent.PLAYER_JOIN.register(DuelChampions::greet);
        PlayerEvent.PLAYER_QUIT.register(p -> {
            Duels.quit(p);
            DuelEvents.quit(p);
            Parties.quit(p);
            GuildClaims.quit(p);
            Land.quit(p);
        });
        TickEvent.SERVER_POST.register(server -> {
            Land.tick(server);
            Duels.tick(server);
            DuelEvents.tick(server);
            DuelChampions.tick(server);
        });
        LifecycleEvent.SERVER_STARTED.register(Duels::started);
        LifecycleEvent.SERVER_STOPPING.register(DuelEvents::stopping);     // before the duel under it ends as a draw
        LifecycleEvent.SERVER_STOPPING.register(Duels::stopping);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            Duels.reset();
            DuelEvents.reset();
            Parties.reset();
            GuildClaims.reset();
            Land.reset();
        });
    }
}
