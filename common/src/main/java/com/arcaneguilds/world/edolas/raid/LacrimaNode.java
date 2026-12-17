package com.arcaneguilds.world.edolas.raid;

import com.arcaneguilds.world.edolas.lacrima.Charges;
import com.arcaneguilds.world.edolas.lacrima.EdolasRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * E4.2: a lacrima node, floating in the Black Sky. It's an entity, never a block: hit it {@link RaidRules#NODE_HITS}
 * times to break it, which tops up the lacrima item in your hand (or the emptiest one you carry) by
 * {@link RaidRules#NODE_CHARGES} and drops {@link RaidRules#NODE_SHARDS} Lacrima Shards to fuel the skiffs.
 */
public class LacrimaNode extends Entity {
    private int hits;

    public LacrimaNode(EntityType<? extends LacrimaNode> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level && tickCount % 10 == 0)
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.6, getZ(), 1, 0.3, 0.3, 0.3, 0.01);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !(source.getEntity() instanceof ServerPlayer p)) return false;
        hits++;
        var level = (ServerLevel) level();
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.5f, 0.8f + hits * 0.15f);
        if (hits < RaidRules.NODE_HITS) return true;
        mineBy(p);
        return true;
    }

    /** Breaks the node for {@code p}: recharge and shards. Public for tests. */
    public void mineBy(ServerPlayer p) {
        ItemStack target = p.getMainHandItem();
        if (!Charges.charged(target)) {
            target = ItemStack.EMPTY;
            float lowest = 2;
            for (ItemStack s : p.getInventory().items) {
                if (!Charges.charged(s)) continue;
                float f = Charges.get(s) / (float) Charges.max(s);
                if (f < lowest) {
                    lowest = f;
                    target = s;
                }
            }
        }
        if (!target.isEmpty()) {
            int before = Charges.get(target);
            Charges.set(target, RaidRules.recharged(before, Charges.max(target)), Charges.max(target));
            p.displayClientMessage(Component.literal("The node pours " + (Charges.get(target) - before) + " charges into your "
                    + target.getHoverName().getString() + ".").withStyle(ChatFormatting.AQUA), true);
        }
        spawnAtLocation(new ItemStack(EdolasRegistry.LACRIMA_SHARD.get(), RaidRules.NODE_SHARDS));
        var level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.5, getZ(), 24, 0.4, 0.4, 0.4, 0.15);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 2f, 0.7f);
        discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
