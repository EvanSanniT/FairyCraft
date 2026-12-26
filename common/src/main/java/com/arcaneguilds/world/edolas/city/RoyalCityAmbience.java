package com.arcaneguilds.world.edolas.city;

import com.arcaneguilds.world.edolas.Edolas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * E2.1 Phase D: the Royal City's sounds ({@link RoyalCityRules#AMBIENTS}): the plaza's ring fountain and the park's,
 * the Works' lacrima hum and its charging pad, water dripping in the black market's vault; and the palace bell,
 * tolling three times from the spire at dawn and at dusk. Played as ordinary block sounds at their spots, so only
 * players in earshot hear them, and only while someone is near the city.
 */
public final class RoyalCityAmbience {
    private RoyalCityAmbience() {}

    /** The day time of the last tick: days run slower than the server, so a toll's moment can last two ticks. */
    private static long lastDayTime = -1;

    public static void tick(MinecraftServer server) {
        if (RoyalCityData.get(server).state != RoyalCityData.State.BUILT) return;
        ServerLevel level = server.getLevel(Edolas.LEVEL);
        BlockPos centre = RoyalCity.spot(server, "plaza");
        if (level == null || centre == null) return;
        long tick = server.getTickCount();
        long dayTime = level.getDayTime();
        boolean bell = dayTime != lastDayTime && RoyalCityRules.bellTolls(dayTime);
        lastDayTime = dayTime;
        if (!bell && tick % 5 != 0) return;
        boolean near = !level.getPlayers(p -> !p.isSpectator()
                && p.blockPosition().distSqr(centre) < (double) RoyalCityRules.POST_WATCH * RoyalCityRules.POST_WATCH).isEmpty();
        if (!near) return;
        if (bell) {
            Integer top = RoyalCity.topY(server);
            BlockPos palace = RoyalCity.spot(server, "palace");
            if (palace != null) play(level, BlockPos.containing(palace.getX(), top == null ? palace.getY() + 40 : top - 8, palace.getZ()),
                    RoyalCityRules.BELL, 6.0F, 0.7F);
        }
        var r = level.random;
        for (var a : RoyalCityRules.AMBIENTS) {
            if (tick % a.every() != 0) continue;
            BlockPos at = RoyalCity.spot(server, a.spot());
            if (at == null || !level.isLoaded(at)) continue;
            double angle = r.nextDouble() * Math.PI * 2, d = r.nextDouble() * a.spread();
            play(level, BlockPos.containing(at.getX() + Math.cos(angle) * d, at.getY() + r.nextInt(a.up() + 1), at.getZ() + Math.sin(angle) * d),
                    a.sound(), a.volume(), a.pitch() * (0.9F + r.nextFloat() * 0.2F));
        }
    }

    private static void play(ServerLevel level, BlockPos at, String id, float volume, float pitch) {
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.parse(id));
        if (sound != null) level.playSound(null, at, sound, SoundSource.AMBIENT, volume, pitch);
    }
}
