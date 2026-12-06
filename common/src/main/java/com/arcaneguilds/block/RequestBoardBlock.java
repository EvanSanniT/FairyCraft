package com.arcaneguilds.block;

import com.arcaneguilds.guild.Requests;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class RequestBoardBlock extends Block {
   public static final MapCodec<RequestBoardBlock> CODEC = simpleCodec(RequestBoardBlock::new);

   public RequestBoardBlock(Properties properties) {
      super(properties);
   }

   @Override
   protected MapCodec<? extends Block> codec() {
      return CODEC;
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      if (!level.isClientSide() && player instanceof ServerPlayer sp) {
         Requests.showBoard(sp, pos);
      }

      return InteractionResult.sidedSuccess(level.isClientSide());
   }
}
