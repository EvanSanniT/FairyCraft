package com.arcaneguilds.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

public class ShapedIceBlock extends HalfTransparentBlock {
   public static final MapCodec<ShapedIceBlock> CODEC = simpleCodec(ShapedIceBlock::new);

   public ShapedIceBlock(Properties properties) {
      super(properties);
   }

   @Override
   protected MapCodec<? extends HalfTransparentBlock> codec() {
      return CODEC;
   }

   @Override
   protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
      level.removeBlock(pos, false);
      level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.4F, 1.6F);
   }
}
