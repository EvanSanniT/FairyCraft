package com.arcaneguilds.crate;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

/** A crate to place. Only operators can: a player who somehow gets one can't put it down. */
public final class CrateItem extends BlockItem {
    public CrateItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult place(BlockPlaceContext ctx) {
        var p = ctx.getPlayer();
        if (p != null && p.hasPermissions(2)) return super.place(ctx);
        if (p instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("crate.arcaneguilds.staff_only").withStyle(ChatFormatting.RED), true);
            sp.inventoryMenu.sendAllDataToRemote();
        }
        return InteractionResult.FAIL;
    }
}
