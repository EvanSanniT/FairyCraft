package com.arcaneguilds.core;

import dev.architectury.event.events.common.TickEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Nobody is ever left in the dark (Evan, Dec 26 2026): every player sees at night and underground, always, without an icon or particles. */
public final class NightSight {
    private NightSight() {}

    public static void init() {
        TickEvent.SERVER_POST.register(server -> {
            if (server.getTickCount() % 10 == 0) for (var p : server.getPlayerList().getPlayers()) give(p);
        });
    }

    /** Again after milk, a death or a potion that ran out. */
    static void give(ServerPlayer p) {
        var sight = p.getEffect(MobEffects.NIGHT_VISION);
        if (p.isAlive() && (sight == null || !sight.isInfiniteDuration()))
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, MobEffectInstance.INFINITE_DURATION, 0, true, false, false));
    }
}
