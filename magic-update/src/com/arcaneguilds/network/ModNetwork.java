package com.arcaneguilds.network;

import com.arcaneguilds.ArcaneGuilds;
import com.arcaneguilds.client.ClientPayloads;
import com.arcaneguilds.magic.Element;
import com.arcaneguilds.magic.IceWallCharge;
import com.arcaneguilds.magic.MagicData;
import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.magic.Spells;
import com.arcaneguilds.registry.ModRegistry;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class ModNetwork {
    private ModNetwork() {}

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("7");
        registrar.playToClient(OpenChoice.TYPE, OpenChoice.CODEC,
            (msg, ctx) -> ctx.enqueueWork(ClientPayloads::openChoice));
        registrar.playToClient(SyncMagic.TYPE, SyncMagic.CODEC,
            (msg, ctx) -> ctx.enqueueWork(() -> ClientPayloads.sync(msg)));
        registrar.playToServer(ChooseMagic.TYPE, ChooseMagic.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                handleChoose(player, msg);
            }
        }));
        registrar.playToServer(EndWallHold.TYPE, EndWallHold.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                if (msg.cancel()) IceWallCharge.cancelKey(player);
                else IceWallCharge.release(player, false);
            }
        }));
        registrar.playToServer(HarborCast.TYPE, HarborCast.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) com.arcaneguilds.port.HarborMagic.cast(player);
        }));
        registrar.playToServer(CastSpell.TYPE, CastSpell.CODEC, (msg, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player) {
                Spells.cast(player, msg.slot());
            }
        }));
    }

    private static void handleChoose(ServerPlayer player, ChooseMagic msg) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (data.hasChosen() || msg.magicType() < 0 || msg.magicType() >= MagicType.values().length
            || msg.element() < 0 || msg.element() >= Element.values().length) {
            return;
        }
        MagicType type = MagicType.values()[msg.magicType()];
        Element element = Element.values()[msg.element()];
        if (type == MagicType.NONE || element == Element.NONE) {
            return;
        }
        data.choose(type, element);
        player.setData(ModRegistry.MAGIC, data);
        if (type == MagicType.HOLDER) {
            var staff = new ItemStack(ModRegistry.staffFor(element));
            if (!player.getInventory().add(staff)) {
                player.drop(staff, false);
            }
        }
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.chosen",
            Component.translatable(type.translationKey()), Component.translatable(element.translationKey())
                .withStyle(element.chatColor)).withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(Component.translatable(type == MagicType.HOLDER
            ? "message.arcaneguilds.howto.holder" : "message.arcaneguilds.howto.caster").withStyle(ChatFormatting.GRAY));
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        if (canReceive(player, SyncMagic.TYPE)) {
            PacketDistributor.sendToPlayer(player, SyncMagic.from(player.getData(ModRegistry.MAGIC)));
        }
    }

    public static void openChoiceScreen(ServerPlayer player) {
        if (canReceive(player, OpenChoice.TYPE)) {
            PacketDistributor.sendToPlayer(player, new OpenChoice());
        }
    }

    private static boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection != null && player.connection.hasChannel(type);
    }

    public static void castFromClient(int slot) {
        PacketDistributor.sendToServer(new CastSpell(slot));
    }

    public static void chooseFromClient(MagicType type, Element element) {
        PacketDistributor.sendToServer(new ChooseMagic(type.ordinal(), element.ordinal()));
    }

    public record OpenChoice() implements CustomPacketPayload {
        public static final Type<OpenChoice> TYPE = new Type<>(ArcaneGuilds.id("open_choice"));
        public static final StreamCodec<ByteBuf, OpenChoice> CODEC = StreamCodec.unit(new OpenChoice());
        public Type<OpenChoice> type() { return TYPE; }
    }

    public record SyncMagic(int magicType, int element, float mana, float maxMana, int training, int jewel)
        implements CustomPacketPayload {
        public static final Type<SyncMagic> TYPE = new Type<>(ArcaneGuilds.id("sync_magic"));
        public static final StreamCodec<ByteBuf, SyncMagic> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SyncMagic::magicType, ByteBufCodecs.VAR_INT, SyncMagic::element,
            ByteBufCodecs.FLOAT, SyncMagic::mana, ByteBufCodecs.FLOAT, SyncMagic::maxMana,
            ByteBufCodecs.VAR_INT, SyncMagic::training, ByteBufCodecs.VAR_INT, SyncMagic::jewel, SyncMagic::new);
        public static SyncMagic from(MagicData data) {
            return new SyncMagic(data.type().ordinal(), data.element().ordinal(), data.mana(), data.maxMana(),
                data.mageLevel().training(), data.jewel());
        }
        public Type<SyncMagic> type() { return TYPE; }
    }

    public record ChooseMagic(int magicType, int element) implements CustomPacketPayload {
        public static final Type<ChooseMagic> TYPE = new Type<>(ArcaneGuilds.id("choose_magic"));
        public static final StreamCodec<ByteBuf, ChooseMagic> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ChooseMagic::magicType, ByteBufCodecs.VAR_INT, ChooseMagic::element, ChooseMagic::new);
        public Type<ChooseMagic> type() { return TYPE; }
    }

    public static void endWallHold(boolean cancel) {
        PacketDistributor.sendToServer(new EndWallHold(cancel));
    }

    public record EndWallHold(boolean cancel) implements CustomPacketPayload {
        public static final Type<EndWallHold> TYPE = new Type<>(ArcaneGuilds.id("end_wall_hold"));
        public static final StreamCodec<ByteBuf, EndWallHold> CODEC = ByteBufCodecs.BOOL.map(EndWallHold::new, EndWallHold::cancel);
        public Type<EndWallHold> type() { return TYPE; }
    }

    public static void harborFromClient() { PacketDistributor.sendToServer(new HarborCast()); }

    public record HarborCast() implements CustomPacketPayload {
        public static final Type<HarborCast> TYPE = new Type<>(ArcaneGuilds.id("harbor_cast"));
        public static final StreamCodec<ByteBuf, HarborCast> CODEC = StreamCodec.unit(new HarborCast());
        public Type<HarborCast> type() { return TYPE; }
    }

    public record CastSpell(int slot) implements CustomPacketPayload {
        public static final Type<CastSpell> TYPE = new Type<>(ArcaneGuilds.id("cast_spell"));
        public static final StreamCodec<ByteBuf, CastSpell> CODEC = ByteBufCodecs.VAR_INT.map(CastSpell::new, CastSpell::slot);
        public Type<CastSpell> type() { return TYPE; }
    }
}
