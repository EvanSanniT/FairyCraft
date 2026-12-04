package com.arcaneguilds.magic;

import com.arcaneguilds.guild.GuildData;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class Waylight {
    public static final int MANA = 28;
    public static final int COOLDOWN = 800;
    private static final int DURATION = 160;
    private static final int RANGE = 12;
    private static final Map<ServerPlayer, Visit> VISITS = new HashMap<>();

    private Waylight() {}

    public static boolean summon(ServerPlayer player) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (!player.isAlive() || player.isSpectator() || !player.getMainHandItem().is(ModRegistry.SILVER_STAR_KEY.get())
            || data.type() != MagicType.HOLDER || !data.hasSilverContract()) {
            Spells.message(player, "message.arcaneguilds.silver.needs_pact");
            return false;
        }
        long now = Spells.clock(player);
        long remaining = data.silverCooldownLeft(now);
        if (remaining > 0 || VISITS.containsKey(player)) {
            Spells.message(player, "message.arcaneguilds.silver.cooldown", (remaining + 19) / 20);
            return false;
        }
        if (!player.isCreative() && !data.trySpend(MANA)) {
            Spells.message(player, "message.arcaneguilds.no_mana");
            return false;
        }
        ServerLevel level = player.serverLevel();
        data.startSilverCooldown(now, COOLDOWN);
        player.setData(ModRegistry.MAGIC, data);
        VISITS.put(player, new Visit(level, now, now + DURATION));
        GuildData guilds = GuildData.get(player.server);
        for (ServerPlayer ally : level.players()) {
            if (ally.isAlive() && !ally.isSpectator() && ally.distanceToSqr(player) <= RANGE * RANGE
                && (ally == player || guilds.sameGuild(player.getUUID(), ally.getUUID()))) {
                ally.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, false, false));
            }
        }
        pulse(player);
        ModNetwork.sync(player);
        Spells.message(player, "message.arcaneguilds.silver.summoned");
        return true;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Visit visit = VISITS.get(player);
        if (visit == null) {
            return;
        }
        long now = Spells.clock(player);
        if (!player.isAlive() || player.isSpectator() || player.serverLevel() != visit.level() || now >= visit.expires()
            || player.getData(ModRegistry.MAGIC).type() != MagicType.HOLDER) {
            VISITS.remove(player);
            return;
        }
        long elapsed = now - visit.started();
        if (elapsed % 4 == 0) {
            double angle = elapsed * 0.15;
            Vec3 spark = player.position().add(Math.cos(angle) * 0.85, 1.5, Math.sin(angle) * 0.85);
            visit.level().sendParticles(ParticleTypes.END_ROD, spark.x, spark.y, spark.z, 2, 0.08, 0.1, 0.08, 0.015);
        }
        if (elapsed > 0 && elapsed % 20 == 0) {
            pulse(player);
        }
    }

    private static void pulse(ServerPlayer player) {
        player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(RANGE),
            mob -> mob instanceof Enemy && mob.isAlive() && mob.distanceToSqr(player) <= RANGE * RANGE && player.hasLineOfSight(mob))
            .stream().sorted(Comparator.comparingDouble(player::distanceToSqr)).limit(8)
            .forEach(mob -> mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 30, 0, false, false)));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        VISITS.remove(event.getEntity());
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        VISITS.remove(event.getEntity());
    }

    @SubscribeEvent
    public static void onStop(ServerStoppingEvent event) {
        VISITS.keySet().removeIf(player -> player.server == event.getServer());
    }

    private record Visit(ServerLevel level, long started, long expires) {}
}
