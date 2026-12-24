package com.arcaneguilds.magic.client;

import com.arcaneguilds.magic.kit.PowerUpDef;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * Evan's pick 3 (Dec 13, round 2): a held power-up hums, so you can hear someone powered up behind you. A looping
 * hum follows the mage while their power-up track lasts, pitched by family (low god-fire, cold devil, bright
 * light, deep shadow), with an element accent every second or so (LedgerEffects calls {@link #accent}). Client
 * only; everyone near hears it through their own client.
 */
final class PowerUpSound extends AbstractTickableSoundInstance {
    private static final Map<Integer, PowerUpSound> PLAYING = new HashMap<>();
    private static final SoundEvent HUM = SoundEvent.createVariableRangeEvent(
            ResourceLocation.withDefaultNamespace("block.beacon.ambient"));

    private final Entity owner;
    private int age;

    private PowerUpSound(Entity owner, float pitch) {
        super(HUM, SoundSource.PLAYERS, RandomSource.create());
        this.owner = owner;
        this.looping = true;
        this.delay = 0;
        this.volume = .01f;
        this.pitch = pitch;
        this.attenuation = SoundInstance.Attenuation.LINEAR;
        this.x = owner.getX();
        this.y = owner.getY() + 1;
        this.z = owner.getZ();
    }

    /** Starts the hum for {@code owner} unless it is already playing. */
    static void ensure(Entity owner, PowerUpDef def, String school) {
        var playing = PLAYING.get(owner.getId());
        if (playing != null && !playing.isStopped()) return;
        var sound = new PowerUpSound(owner, pitch(def, school));
        PLAYING.put(owner.getId(), sound);
        Minecraft.getInstance().getSoundManager().play(sound);
    }

    static float pitch(PowerUpDef def, String school) {
        String preset = def.fx().preset();
        if (preset.endsWith("white_drive")) return 1.45f;
        if (preset.endsWith("shadow_drive")) return .5f;
        if (preset.endsWith("star_dress")) return 1.6f;
        return switch (def.family()) {
            case "devil" -> 1.2f;
            case "god" -> .55f;
            default -> .75f;
        };
    }

    /** A short element accent over the hum, about once a second: crackle, chime, hiss, frost or thunder. */
    static void accent(Entity owner, String preset, String school, long now) {
        if (now % 23 != owner.getId() % 23) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        String id;
        float pitch;
        if (preset.endsWith("white_drive")) { id = "block.amethyst_block.chime"; pitch = 1.3f; }
        else if (preset.endsWith("shadow_drive")) { id = "block.sculk.spread"; pitch = .6f; }
        else if (preset.endsWith("demonization")) { id = "block.powder_snow.step"; pitch = .7f; }
        else if (school.endsWith("lightning_god_slayer")) { id = "entity.lightning_bolt.impact"; pitch = 1.6f; }
        else if (school.endsWith("sky_god_slayer")) { id = "entity.breeze.wind_burst"; pitch = .8f; }
        else if (preset.endsWith("star_dress")) { id = "block.amethyst_block.chime"; pitch = 1.1f; }
        else { id = "block.fire.ambient"; pitch = preset.endsWith("god_slayer_state") ? .6f : 1f; }
        level.playLocalSound(owner.getX(), owner.getY() + 1, owner.getZ(),
                SoundEvent.createVariableRangeEvent(ResourceLocation.withDefaultNamespace(id)), SoundSource.PLAYERS,
                id.startsWith("entity.lightning") ? .3f : .5f, pitch, false);
    }

    @Override
    public void tick() {
        age++;
        if (owner.isRemoved() || LedgerEffects.powerUpAttachment(owner.getId()) == null) {
            PLAYING.remove(owner.getId(), this);
            stop();
            return;
        }
        x = owner.getX();
        y = owner.getY() + 1;
        z = owner.getZ();
        // Swells in over half a second rather than starting at full volume.
        volume = Math.min(.55f, age / 10f * .55f);
    }
}
