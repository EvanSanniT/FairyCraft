package com.arcaneguilds.neoforge;

import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicData;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.*;

import java.util.function.Supplier;

public final class NeoStore implements PlayerStore {
    static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, "arcaneguilds");
    private static final Supplier<AttachmentType<MagicData>> MAGIC =
            ATTACHMENTS.register(
                    "magic",
                    () ->
                            AttachmentType.builder(MagicData::new)
                                    .serialize(MagicData.CODEC)
                                    .copyOnDeath()
                                    .build());

    public MagicData magic(ServerPlayer p) {
        return p.getData(MAGIC);
    }

    public void setMagic(ServerPlayer p, MagicData d) {
        p.setData(MAGIC, d);
    }

    public CompoundTag extra(Entity e) {
        return e.getPersistentData();
    }

    public void refreshName(ServerPlayer p) {
        p.refreshDisplayName();
        p.refreshTabListName();
    }
}
