package com.arcaneguilds.fabric;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.magic.MagicData;

import net.fabricmc.fabric.api.attachment.v1.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class FabricStore implements PlayerStore {
    private static final AttachmentType<MagicData> MAGIC =
            AttachmentRegistry.create(
                    ArcaneGuilds.id("magic"),
                    b -> b.initializer(MagicData::new).persistent(MagicData.CODEC).copyOnDeath());
    private static final AttachmentType<CompoundTag> EXTRA =
            AttachmentRegistry.create(
                    ArcaneGuilds.id("entity_data"),
                    b -> b.initializer(CompoundTag::new).persistent(CompoundTag.CODEC));

    /** Loading this class registers both codecs before the first saved entity is read. */
    static void register() {}

    public MagicData magic(ServerPlayer p) {
        return p.getAttachedOrCreate(MAGIC);
    }

    public void setMagic(ServerPlayer p, MagicData d) {
        p.setAttached(MAGIC, d);
    }

    public CompoundTag extra(Entity e) {
        return e.getAttachedOrCreate(EXTRA);
    }

    public void refreshName(ServerPlayer p) {
        p.server
                .getPlayerList()
                .broadcastAll(
                        new ClientboundPlayerInfoUpdatePacket(
                                ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME, p));
    }

    public static void readLegacy(Entity entity, CompoundTag data) {
        var saved = data.getCompound("neoforge:attachments");
        if (entity instanceof ServerPlayer p
                && !p.hasAttached(MAGIC)
                && saved.contains("arcaneguilds:magic", 10))
            MagicData.CODEC
                    .parse(NbtOps.INSTANCE, saved.getCompound("arcaneguilds:magic"))
                    .resultOrPartial(com.mojang.logging.LogUtils.getLogger()::warn)
                    .ifPresent(m -> p.setAttached(MAGIC, m));
        if (!entity.hasAttached(EXTRA) && data.contains("NeoForgeData", 10)) {
            var old = data.getCompound("NeoForgeData");
            var port = new CompoundTag();
            for (String key :
                    java.util.List.of(
                            "arcaneguilds.harbor_return",
                            "ward",
                            "port",
                            "routeStep",
                            "wardReady",
                            "fractureUntil",
                            "primer")) if (old.contains(key)) port.put(key, old.get(key).copy());
            if (!port.isEmpty()) entity.setAttached(EXTRA, port);
        }
    }
}
