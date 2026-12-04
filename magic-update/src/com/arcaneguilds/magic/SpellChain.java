package com.arcaneguilds.magic;

import com.arcaneguilds.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

enum SpellChain {
    RIMELOCK("rimelock", "soaked_until", "ice_combo_ready", Element.ICE),
    CINDERLIFT("cinderlift", "windborne_until", "fire_combo_ready", Element.FIRE);

    private static final int WINDOW = 60;
    private static final int LOCKOUT = 80;
    private final String id;
    private final String expiresKey;
    private final String readyKey;
    private final String primerKey;
    private final Element finisher;

    SpellChain(String id, String expiresKey, String readyKey, Element finisher) {
        this.id = id;
        this.expiresKey = "arcaneguilds." + expiresKey;
        this.readyKey = "arcaneguilds." + readyKey;
        this.primerKey = "arcaneguilds." + id + "_primer";
        this.finisher = finisher;
    }

    void prime(ServerPlayer mage, LivingEntity target) {
        if (!target.isAlive()) return;
        var state = target.getPersistentData();
        long now = Spells.clock(mage);
        if (state.getLong(readyKey) > now) return;
        state.putLong(expiresKey, now + WINDOW);
        state.putUUID(primerKey, mage.getUUID());
        var level = mage.serverLevel();
        level.sendParticles(this == RIMELOCK ? ParticleTypes.FALLING_WATER : ParticleTypes.CLOUD,
            target.getX(), target.getEyeY(), target.getZ(), 8, 0.28, 0.16, 0.28, 0.015);
        var cue = Component.translatable("chain.arcaneguilds." + id + ".ready", target.getDisplayName())
            .withStyle(finisher.chatColor);
        mage.displayClientMessage(cue, true);
        for (ServerPlayer ally : level.getEntitiesOfClass(ServerPlayer.class, target.getBoundingBox().inflate(24))) {
            if (ally != mage && !ally.isSpectator() && ally.getData(ModRegistry.MAGIC).element() == finisher
                && ally.hasLineOfSight(target) && Spells.isEnemy(level, ally, target)) {
                ally.displayClientMessage(cue, true);
            }
        }
    }

    boolean finish(ServerPlayer mage, LivingEntity target) {
        var state = target.getPersistentData();
        long now = Spells.clock(mage);
        if (state.getLong(expiresKey) <= now || state.getLong(readyKey) > now) return false;
        state.remove(expiresKey);
        state.putLong(readyKey, now + LOCKOUT);
        var cue = Component.translatable("chain.arcaneguilds." + id + ".landed", target.getDisplayName())
            .withStyle(ChatFormatting.GOLD);
        mage.displayClientMessage(cue, true);
        if (state.hasUUID(primerKey)) {
            ServerPlayer primer = mage.server.getPlayerList().getPlayer(state.getUUID(primerKey));
            if (primer != null && primer != mage && primer.serverLevel() == mage.serverLevel()) {
                primer.displayClientMessage(cue, true);
            }
            state.remove(primerKey);
        }
        var level = mage.serverLevel();
        level.sendParticles(this == RIMELOCK ? ParticleTypes.SNOWFLAKE : ParticleTypes.FLAME,
            target.getX(), target.getEyeY(), target.getZ(), 16, 0.32, 0.38, 0.32, 0.06);
        level.playSound(null, target.blockPosition(), this == RIMELOCK ? SoundEvents.GLASS_BREAK : SoundEvents.FIRECHARGE_USE,
            SoundSource.PLAYERS, 0.65f, this == RIMELOCK ? 1.55f : 0.68f);
        return true;
    }
}
