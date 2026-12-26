package com.arcaneguilds.moderation;

import com.arcaneguilds.core.platform.Permissions;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.BlockEvent;
import dev.architectury.event.events.common.ChatEvent;
import dev.architectury.event.events.common.CommandPerformEvent;
import dev.architectury.event.events.common.CommandRegistrationEvent;
import dev.architectury.event.events.common.ExplosionEvent;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registers moderation, the block log and automatic backups. Called right after LandHooks, so the block log only sees
 * breaks, places and explosions that protection let through, and a mute stops chat before anything else reads it.
 */
public final class ModerationHooks {
    private ModerationHooks() {}

    public static void init() {
        CommandRegistrationEvent.EVENT.register((d, context, selection) -> {
            Moderation.commands(d);
            var staff = Commands.literal("staff").requires(Permissions.require(Permissions.STAFF));
            Moderation.staffCommands(staff);
            staff.then(com.arcaneguilds.core.command.ModCommands.staffGuild());
            BlockLog.staffCommands(staff);
            AutoBackup.staffCommands(staff);
            d.register(staff);                         // joins StaffCommands' /staff
        });

        ChatEvent.RECEIVED.register((player, component) ->
                player != null && Moderation.blocksChat(player) ? EventResult.interruptFalse() : EventResult.pass());
        CommandPerformEvent.EVENT.register(event -> {
            var source = event.getResults().getContext().getSource();
            return source.getEntity() instanceof ServerPlayer p && Moderation.blocksCommand(p, event.getResults().getReader().getString())
                    ? EventResult.interruptFalse() : EventResult.pass();
        });

        BlockEvent.BREAK.register((level, pos, state, p, xp) ->
                BlockLog.broke(level, pos, state, p) ? EventResult.interruptFalse() : EventResult.pass());
        BlockEvent.PLACE.register((level, pos, state, entity) -> {
            if (level instanceof net.minecraft.world.level.Level l) BlockLog.placed(l, pos, state, entity);
            return EventResult.pass();
        });
        ExplosionEvent.DETONATE.register((level, explosion, entities) -> BlockLog.exploded(level, explosion));
        InteractionEvent.RIGHT_CLICK_BLOCK.register((p, hand, pos, face) -> {
            BlockLog.clicked(p, pos, face);
            return EventResult.pass();
        });
        InteractionEvent.RIGHT_CLICK_ITEM.register((p, hand) -> {
            BlockLog.used(p, hand);
            return dev.architectury.event.CompoundEventResult.pass();
        });
        InteractionEvent.LEFT_CLICK_BLOCK.register((p, hand, pos, face) ->
                !p.level().isClientSide && BlockLog.hit(p, pos) ? EventResult.interruptFalse() : EventResult.pass());

        PlayerEvent.PLAYER_QUIT.register(p -> {
            BlockLog.quit(p);
        });
        PlayerEvent.PLAYER_JOIN.register(Moderation::joined);
        PlayerEvent.OPEN_MENU.register(BlockLog::opened);
        PlayerEvent.CLOSE_MENU.register(BlockLog::closed);
        TickEvent.SERVER_POST.register(server -> {
            BlockLog.tick(server);
            AutoBackup.tick(server);
        });
        LifecycleEvent.SERVER_STARTED.register(server -> {
            Moderation.started(server);
            BlockLog.started(server);
            AutoBackup.started(server);
        });
        LifecycleEvent.SERVER_STOPPING.register(BlockLog::stopping);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            Moderation.reset();
            BlockLog.reset();
            AutoBackup.reset();
        });
    }
}
