package com.arcaneguilds.core.network;

import com.arcaneguilds.core.ArcaneGuilds;
import com.arcaneguilds.core.platform.PlayerStore;
import com.arcaneguilds.core.registry.ModRegistry;
import com.arcaneguilds.magic.*;
import com.arcaneguilds.magic.client.ClientPayloads;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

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

    public static void register() {
        if (Platform.getEnvironment() == Env.CLIENT) {
            NetworkManager.registerReceiver(
                    NetworkManager.s2c(),
                    State.TYPE,
                    State.CODEC,
                    (m, c) -> c.queue(() -> ClientPayloads.sync(m.tag)));
            NetworkManager.registerReceiver(
                    NetworkManager.s2c(),
                    Effect.TYPE,
                    Effect.CODEC,
                    (m, c) -> c.queue(() -> ClientPayloads.effect(m.tag)));
        } else {
            NetworkManager.registerS2CPayloadType(State.TYPE, State.CODEC);
            NetworkManager.registerS2CPayloadType(Effect.TYPE, Effect.CODEC);
        }
        NetworkManager.registerReceiver(
                NetworkManager.c2s(),
                Intent.TYPE,
                Intent.CODEC,
                (m, c) ->
                        c.queue(
                                () -> {
                                    if (!(c.getPlayer() instanceof ServerPlayer p)) return;
                                    if (m.sequence <= receipts.getOrDefault(p, 0L)) return;
                                    receipts.put(p, m.sequence);
                                    var d = PlayerStore.INSTANCE.magic(p);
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
        var d = PlayerStore.INSTANCE.magic(p);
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
                && tag.getInt("revision") == PlayerStore.INSTANCE.magic(p).revision;
    }

    public static void recover(ServerPlayer p) {
        var d = PlayerStore.INSTANCE.magic(p);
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
        if (p.connection == null || !NetworkManager.canPlayerReceive(p, State.TYPE)) return;
        var d = PlayerStore.INSTANCE.magic(p);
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
        NetworkManager.sendToPlayer(p, new State(t));
    }
}
