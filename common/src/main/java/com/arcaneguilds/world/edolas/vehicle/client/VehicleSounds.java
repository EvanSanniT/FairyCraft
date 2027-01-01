package com.arcaneguilds.world.edolas.vehicle.client;

import com.arcaneguilds.world.edolas.vehicle.LacrimaVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.HashMap;
import java.util.Map;

/**
 * The sound of a running vehicle: an idle loop and a driving loop that follow it, one fading into the other and both
 * rising in pitch as it speeds up. Starting, stopping and running dry are single sounds from the server
 * ({@link LacrimaVehicle#sound}). Everyone near hears it through their own client.
 */
public final class VehicleSounds {
    private VehicleSounds() {}

    /** How near a vehicle must be for its loops to play; they can't be heard beyond 16 blocks. */
    private static final double EARSHOT = 24;
    private static final Map<LacrimaVehicle, Loop[]> PLAYING = new HashMap<>();

    /** Gives every running vehicle in earshot its loops. A few times a second is enough. */
    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.player.tickCount % 4 != 0) return;
        var sounds = mc.getSoundManager();
        // The game can drop a loop by itself (a resource reload, every channel in use): then both start again.
        PLAYING.values().removeIf(pair -> {
            if (sounds.isActive(pair[0]) && sounds.isActive(pair[1])) return false;
            for (var loop : pair) loop.end();
            return true;
        });
        for (var vehicle : mc.level.getEntitiesOfClass(LacrimaVehicle.class, mc.player.getBoundingBox().inflate(EARSHOT))) {
            if (!vehicle.running() || PLAYING.containsKey(vehicle)) continue;
            var pair = new Loop[] {new Loop(vehicle, false), new Loop(vehicle, true)};
            PLAYING.put(vehicle, pair);
            for (var loop : pair) sounds.play(loop);
        }
    }

    /** The share of the sound that is the driving loop at {@code pace}, 0 (standing) to 1 (top speed). */
    static float drive(float pace) {
        return Mth.clamp((pace - 0.05f) / 0.3f, 0, 1);
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private static final float IDLE = 0.45f, DRIVE = 0.7f;
        private final LacrimaVehicle vehicle;
        private final boolean driving;
        private float pace, swell;

        Loop(LacrimaVehicle vehicle, boolean driving) {
            super(LacrimaVehicle.sound(vehicle.frame.id + (driving ? ".drive" : ".idle")), SoundSource.NEUTRAL, RandomSource.create());
            this.vehicle = vehicle;
            this.driving = driving;
            looping = true;
            delay = 0;
            volume = 0;
            attenuation = SoundInstance.Attenuation.LINEAR;
            follow();
        }

        private void end() {
            stop();
        }

        private void follow() {
            x = vehicle.getX();
            y = vehicle.getY() + 0.5;
            z = vehicle.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            var mc = Minecraft.getInstance();
            boolean on = vehicle.running() && !vehicle.isRemoved() && vehicle.level() == mc.level
                    && mc.player != null && vehicle.distanceToSqr(mc.player) < 4 * EARSHOT * EARSHOT;
            // It swells in under the starting sound and dies away quickly under the stopping one.
            swell = Mth.clamp(swell + (on ? 0.06f : -0.2f), 0, 1);
            if (!on && swell <= 0) {
                stop();
                return;
            }
            follow();
            double moved = Math.sqrt(Mth.square(vehicle.getX() - vehicle.xo) + Mth.square(vehicle.getY() - vehicle.yo) + Mth.square(vehicle.getZ() - vehicle.zo));
            float now = (float) Mth.clamp(moved / Math.max(0.2, vehicle.topSpeed()), 0, 1.3);
            pace += (now - pace) * 0.12f;
            float share = drive(pace);
            volume = swell * (driving ? DRIVE * share : IDLE * (1 - share));
            pitch = driving ? 0.7f + 0.45f * pace : 0.95f + 0.5f * pace;
        }
    }
}
