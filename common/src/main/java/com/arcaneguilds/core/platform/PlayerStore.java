package com.arcaneguilds.core.platform;

import com.arcaneguilds.magic.MagicData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ServiceLoader;

public interface PlayerStore {
    PlayerStore INSTANCE =
            ServiceLoader.load(PlayerStore.class, PlayerStore.class.getClassLoader())
                    .findFirst()
                    .orElseThrow();

    MagicData magic(ServerPlayer player);

    void setMagic(ServerPlayer player, MagicData magic);

    CompoundTag extra(Entity entity);

    void refreshName(ServerPlayer player);
}
