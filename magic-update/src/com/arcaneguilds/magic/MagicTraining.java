package com.arcaneguilds.magic;

import com.arcaneguilds.registry.ModRegistry;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "arcaneguilds")
public final class MagicTraining {
    private static final Map<ServerPlayer, PendingCast> PENDING = new WeakHashMap<>();

    private MagicTraining() {}

    static boolean hasPendingCast(ServerPlayer player) {
        return PENDING.containsKey(player);
    }

    static void beginCast(ServerPlayer player, MagicData data, int slot, int ticks) {
        PENDING.put(player, new PendingCast(slot, data.element(), player.serverLevel(),
            player.position(), Spells.clock(player) + ticks));
        Spells.message(player, "message.arcaneguilds.training.charging", Component.translatable(Spells.kitKey(data, slot)));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        IceWallCharge.tick(player);
        SpellSeals.tick(player);
        PendingCast pending = PENDING.get(player);
        if (pending == null) {
            return;
        }
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (!player.isAlive() || player.isSpectator() || player.serverLevel() != pending.level()
            || data.element() != pending.element() || data.type() != MagicType.HOLDER
            || !Spells.hasFocus(player, pending.element()) || player.isUsingItem()
            || player.position().distanceToSqr(pending.origin()) > 2.25) {
            PENDING.remove(player);
            Spells.message(player, "message.arcaneguilds.training.interrupted");
        } else if (Spells.clock(player) >= pending.finishAt()) {
            PENDING.remove(player);
            Spells.finish(player, pending.slot());
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PENDING.remove(player);
            IceWallCharge.clear(player);
            SpellSeals.clear(player);
        }
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("magictraining").executes(context ->
            showTraining(context.getSource().getPlayerOrException())));
    }

    private static int showTraining(ServerPlayer player) {
        MagicData data = player.getData(ModRegistry.MAGIC);
        if (!data.hasChosen()) {
            player.sendSystemMessage(Component.translatable("message.arcaneguilds.magic.not_chosen"));
            return 0;
        }
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.training.title",
            Component.translatable(data.element().translationKey()),
            Component.translatable(data.type().translationKey())).withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.translatable(data.element().translationKey() + ".seal.help")
            .withStyle(data.element().chatColor));
        for (int slot = 0; slot < 2; slot++) {
            int tier = data.tier(slot);
            int next = tier == 0 ? MagicData.ADEPT_XP : MagicData.MASTER_XP;
            String key = Spells.kitKey(data, slot);
            player.sendSystemMessage(Component.translatable("message.arcaneguilds.training.progress",
                Component.translatable(key), rank(tier), data.experience(slot), next).withStyle(ChatFormatting.AQUA));
            player.sendSystemMessage(Component.translatable(key + ".desc").withStyle(ChatFormatting.GRAY));
            player.sendSystemMessage(SpellSpec.of(data.type(), data.element(), slot).timing().copy().withStyle(ChatFormatting.GRAY));
        }
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.training.howto").withStyle(ChatFormatting.GRAY));
        return 1;
    }

    public static void rewardRequest(ServerPlayer player, MagicData data) {
        if (!data.hasChosen() || player.isCreative() || player.isSpectator()) {
            return;
        }
        for (int slot = 0; slot < 2; slot++) {
            int oldTier = data.tier(slot);
            if (data.study(slot)) {
                announceUpgrade(player, data, slot, oldTier);
            }
        }
    }

    static void announceUpgrade(ServerPlayer player, MagicData data, int slot, int oldTier) {
        if (data.tier(slot) > oldTier) {
            player.sendSystemMessage(Component.translatable("message.arcaneguilds.training.upgrade",
                Component.translatable(Spells.kitKey(data, slot)), rank(data.tier(slot))).withStyle(ChatFormatting.GREEN));
        }
    }

    private static Component rank(int tier) {
        return Component.translatable("magic.arcaneguilds.rank." + tier);
    }

    private record PendingCast(int slot, Element element, ServerLevel level, Vec3 origin, long finishAt) {}
}
