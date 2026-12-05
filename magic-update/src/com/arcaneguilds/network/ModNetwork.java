package com.arcaneguilds.network;

import com.arcaneguilds.ArcaneGuilds;
import com.arcaneguilds.client.ClientPayloads;
import com.arcaneguilds.magic.*;
import com.arcaneguilds.registry.ModRegistry;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class ModNetwork {
    private ModNetwork() {}

    private static final java.util.Map<ServerPlayer, Long> receipts = new java.util.WeakHashMap<>();

    public record Intent(String action, String school, int revision, long sequence)
            implements CustomPacketPayload {
        static final Type<Intent> TYPE = new Type<>(ArcaneGuilds.id("ledger_intent"));
        static final StreamCodec<ByteBuf, Intent> CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.stringUtf8(12),
                        Intent::action,
                        ByteBufCodecs.stringUtf8(64),
                        Intent::school,
                        ByteBufCodecs.VAR_INT,
                        Intent::revision,
                        ByteBufCodecs.VAR_LONG,
                        Intent::sequence,
                        Intent::new);

        public Type<Intent> type() {
            return TYPE;
        }
    }

    public record State(CompoundTag tag) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(ArcaneGuilds.id("ledger_state"));
        static final StreamCodec<ByteBuf, State> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(State::new, State::tag);

        public Type<State> type() {
            return TYPE;
        }
    }

    public record Effect(CompoundTag tag) implements CustomPacketPayload {
        public static final Type<Effect> TYPE = new Type<>(ArcaneGuilds.id("cast_effect"));
        static final StreamCodec<ByteBuf, Effect> CODEC =
                ByteBufCodecs.COMPOUND_TAG.map(Effect::new, Effect::tag);

        public Type<Effect> type() {
            return TYPE;
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("8");
        r.playToClient(
                State.TYPE, State.CODEC, (m, c) -> c.enqueueWork(() -> ClientPayloads.sync(m.tag)));
        r.playToClient(
                Effect.TYPE,
                Effect.CODEC,
                (m, c) -> c.enqueueWork(() -> ClientPayloads.effect(m.tag)));
        r.playToServer(
                Intent.TYPE,
                Intent.CODEC,
                (m, c) ->
                        c.enqueueWork(
                                () -> {
                                    if (!(c.player() instanceof ServerPlayer p)) return;
                                    if (m.sequence <= receipts.getOrDefault(p, 0L)) return;
                                    receipts.put(p, m.sequence);
                                    var d = p.getData(ModRegistry.MAGIC);
                                    switch (m.action) {
                                        case "bind" -> {
                                            if (!p.isSpectator()
                                                    && p.isAlive()
                                                    && d.bind(School.find(m.school), m.revision))
                                                claim(p);
                                            else send(p, false, true);
                                        }
                                        case "state" -> send(p, false, true);
                                        case "claim" -> claim(p);
                                        case "start", "release", "cancel", "exit" -> {
                                            if (m.revision == d.revision)
                                                Casting.input(p, m.action);
                                        }
                                    }
                                }));
    }

    public static void claim(ServerPlayer p) {
        var d = p.getData(ModRegistry.MAGIC);
        if (d.hasChosen())
            for (int i = 0; i < d.school.moves.size(); i++) {
                if ((d.pending & (1 << i)) == 0 || p.getInventory().getFreeSlot() < 0) continue;
                var stack = new ItemStack(ModRegistry.FOCI.get(d.school.moves.get(i).focus).get());
                var tag = new CompoundTag();
                tag.putUUID("owner", p.getUUID());
                tag.putInt("revision", d.revision);
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                if (p.getInventory().add(stack)) d.pending &= ~(1 << i);
            }
        sync(p);
    }

    public static boolean owns(ServerPlayer p, Move m) {
        if (m.focus.isEmpty()) return true;
        var stack = p.getMainHandItem();
        if (!stack.is(ModRegistry.FOCI.get(m.focus).get())) return false;
        var tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.hasUUID("owner")
                && p.getUUID().equals(tag.getUUID("owner"))
                && tag.getInt("revision") == p.getData(ModRegistry.MAGIC).revision;
    }

    public static void recover(ServerPlayer p) {
        var d = p.getData(ModRegistry.MAGIC);
        if (d.focusMask() == 0) return;
        d.revision++;
        d.pending = d.focusMask();
        claim(p);
    }

    public static void sync(ServerPlayer p) {
        send(p, false, false);
    }

    public static void openChoiceScreen(ServerPlayer p) {
        send(p, true, false);
    }

    private static void send(ServerPlayer p, boolean open, boolean reply) {
        if (p.connection == null || !p.connection.hasChannel(State.TYPE)) return;
        var d = p.getData(ModRegistry.MAGIC);
        var t = new CompoundTag();
        t.putString("school", d.schoolId());
        t.putInt("revision", d.revision);
        t.putInt("pending", d.pending);
        t.putFloat("mana", d.mana());
        t.putFloat("max", d.maxMana());
        t.putInt("training", d.training);
        t.putInt("jewel", d.jewel());
        t.putInt(
                "cooldown",
                (int) Math.clamp(d.ready - p.server.overworld().getGameTime(), 0L, 1000L));
        t.putBoolean("spent", Casting.finisherSpent(p));
        t.putBoolean("open", open);
        t.putBoolean("enrollment_reply", reply);
        PacketDistributor.sendToPlayer(p, new State(t));
    }
}
