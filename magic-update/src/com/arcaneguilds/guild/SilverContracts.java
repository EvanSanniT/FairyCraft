package com.arcaneguilds.guild;

import com.arcaneguilds.magic.MagicType;
import com.arcaneguilds.network.ModNetwork;
import com.arcaneguilds.registry.ModRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class SilverContracts {
    public static final int PRICE = 12;

    private SilverContracts() {}

    public static void showOffer(ServerPlayer player) {
        var data = player.getData(ModRegistry.MAGIC);
        if (data.type() != MagicType.HOLDER) {
            return;
        }
        if (!data.hasCompletedDefense()) {
            player.sendSystemMessage(Component.translatable("message.arcaneguilds.silver.locked").withStyle(ChatFormatting.GRAY));
            return;
        }
        String label = data.hasSilverContract() ? "replacement" : "sign";
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.silver." + label, PRICE).withStyle(style ->
            style.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/guild silverkey"))));
    }

    public static Component buy(ServerPlayer player) {
        if (Requests.openBoard(player) == null) {
            return Component.translatable("message.arcaneguilds.board.too_far");
        }
        var data = player.getData(ModRegistry.MAGIC);
        if (GuildData.get(player.server).of(player.getUUID()) == null || player.isSpectator()
            || data.type() != MagicType.HOLDER || !data.hasCompletedDefense()) {
            return Component.translatable("message.arcaneguilds.silver.locked");
        }
        var key = new ItemStack(ModRegistry.SILVER_STAR_KEY.get());
        if (player.getInventory().contains(key)) {
            return Component.translatable("message.arcaneguilds.silver.already");
        }
        if (player.getInventory().getFreeSlot() == -1) {
            return Component.translatable("message.arcaneguilds.silver.no_space");
        }
        if (!data.trySpendJewel(PRICE)) {
            return Component.translatable("message.arcaneguilds.silver.need_jewel", PRICE);
        }
        if (!player.getInventory().add(key)) {
            data.earnJewel(PRICE);
            return Component.translatable("message.arcaneguilds.silver.no_space");
        }
        data.signSilverContract();
        player.setData(ModRegistry.MAGIC, data);
        ModNetwork.sync(player);
        player.sendSystemMessage(Component.translatable("message.arcaneguilds.silver.signed").withStyle(ChatFormatting.AQUA));
        return null;
    }
}
