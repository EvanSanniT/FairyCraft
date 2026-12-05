package com.arcaneguilds.port;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class WardenWard {
    private WardenWard() {}

    private static boolean participant(ServerPlayer player, LivingEntity target) {
        var g = Bellwake.guild(player);
        return Bellwake.enlisted(player, g)
                && g.port.hasUUID("actor")
                && g.port.getUUID("actor").equals(target.getUUID());
    }

    /** Return true when the ward intercepted the hit. Every role can erode it. */
    public static boolean intercept(ServerPlayer player, LivingEntity target) {
        if (!target.getTags().contains(Bellwake.BOSS)) return false;
        if (!participant(player, target)) return true;
        var state = target.getPersistentData();
        int ward = state.getInt("ward");
        if (ward <= 0) return false;
        long now = player.server.overworld().getGameTime();
        boolean combo =
                now < state.getLong("fractureUntil")
                        && state.hasUUID("primer")
                        && !player.getUUID().equals(state.getUUID("primer"));
        if (!combo && now < state.getLong("wardReady")) return true;
        state.putUUID("primer", player.getUUID());
        state.putLong("fractureUntil", now + 60);
        player.serverLevel()
                .sendParticles(
                        ParticleTypes.SNOWFLAKE,
                        target.getX(),
                        target.getEyeY(),
                        target.getZ(),
                        34,
                        0.5,
                        0.7,
                        0.5,
                        0.05);
        int left = combo ? 0 : ward - 1;
        state.putInt("ward", left);
        state.putLong("wardReady", now + 16);
        target.setCustomName(
                Component.literal(
                        left == 0
                                ? "Undertow Warden • exposed"
                                : "Undertow Warden • cracked " + left + "/6"));
        if (left == 0) {
            player.serverLevel()
                    .sendParticles(
                            ParticleTypes.CRIT,
                            target.getX(),
                            target.getEyeY(),
                            target.getZ(),
                            60,
                            0.8,
                            0.8,
                            0.8,
                            0.16);
            player.serverLevel()
                    .playSound(
                            null,
                            target.blockPosition(),
                            SoundEvents.GLASS_BREAK,
                            SoundSource.HOSTILE,
                            1.3f,
                            0.68f);
        }
        var g = Bellwake.guild(player);
        for (var ally : player.serverLevel().players())
            if (Bellwake.enlisted(ally, g))
                ally.displayClientMessage(
                        Component.literal(
                                left == 0
                                        ? (combo
                                                ? "Crew hit! Shield shattered."
                                                : "Shield worn through!")
                                        : "Fracture! Another crewmate can shatter the ward."),
                        true);
        return true;
    }

    static void showWard(LivingEntity boss, net.minecraft.server.level.ServerLevel level) {
        var state = boss.getPersistentData();
        int ward = state.getInt("ward");
        if (ward <= 0) return;
        boolean cracked =
                state.getLong("fractureUntil") > level.getServer().overworld().getGameTime();
        boss.setCustomName(
                Component.literal(
                        "Undertow Warden • " + (cracked ? "cracked " : "ward ") + ward + "/6"));
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3 + boss.tickCount * 0.08;
            level.sendParticles(
                    cracked ? ParticleTypes.SNOWFLAKE : ParticleTypes.ENCHANT,
                    boss.getX() + Math.cos(angle),
                    boss.getY(0.6),
                    boss.getZ() + Math.sin(angle),
                    1,
                    0,
                    0.1,
                    0,
                    0);
        }
    }

    @SubscribeEvent
    public static void damage(LivingIncomingDamageEvent event) {
        var target = event.getEntity();
        if (target.getTags().contains(Bellwake.BOSS)) {
            if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                    || intercept(player, target)) event.setCanceled(true);
        } else if (event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker.getTags().contains(Bellwake.BOSS)
                && (!(target instanceof ServerPlayer p) || !participant(p, attacker)))
            event.setCanceled(true);
    }
}
